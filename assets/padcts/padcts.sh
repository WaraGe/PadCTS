#!/system/bin/sh
# PadCTS: root-side helper for ColorOS 17 (OPD2515). SPDX-License-Identifier: GPL-3.0-only
#
# Deployed by the app to /data/adb/padcts/padcts.sh. Every command runs through `su`.
# Usage: padcts.sh status | trigger <cts|gemini> | watch | watch-stop | watch-status
#               | practice | practice-stop | warm | warm-stop | warm-status
#
# `warm` is the resident (warm) helper daemon: the app holds its stdin/stdout pipes and sends one
# line per press (cts|gemini|ping|quit) to the app_process helper, which keeps the
# IVoiceInteractionManagerService binder bound instead of paying a cold start on every trigger.
#
# PADCTS_DIR exists so the desktop tests can point the script at a temporary directory.

set -eu

D=${PADCTS_DIR:-/data/adb/padcts}
# /proc and the cgroup v2 root exist so the desktop tests can supply a fake tree.
PROC=${PADCTS_PROC:-/proc}
CGROUP=${PADCTS_CGROUP:-/sys/fs/cgroup}
DEX=$D/trigger-helper.dex
PIDFILE=$D/watch.pid
WARMPID=$D/warm.pid
PRACTICE_PID=$D/practice.pid
HELPER_CLASS=dev.warage.padcts.helper.TriggerHelper
GOOGLE=com.google.android.googlequicksearchbox
BREENO=com.heytap.speechassist
MARKET=com.heytap.market

is_installed() { pm path "$1" >/dev/null 2>&1; }
is_disabled() { pm list packages -d 2>/dev/null | grep -q "^package:$1\$"; }

# A pid read from watch.pid is trusted only while its live process is actually the watcher: the
# logcat process (after `exec logcat`) or the padcts.sh watch shell just before that exec.
# Android recycles PIDs, so a stale pidfile that now belongs to an unrelated process must never be
# reported as running or killed.
is_watcher_pid() {
  case "$1" in ''|*[!0-9]*) return 1 ;; esac
  kill -0 "$1" 2>/dev/null || return 1
  _cmdline=$(tr '\000' ' ' < "$PROC/$1/cmdline" 2>/dev/null || true)
  case "$_cmdline" in
    *logcat*|*padcts.sh*watch*) return 0 ;;
  esac
  return 1
}

# v1.2.5: shared "cannot run" probe for a pid — SIGSTOP (state T/t), zombie (Z), dead (X/x), or
# parked by the ColorOS Hans / cached-apps cgroup freezer (wchan *freez*, cgroup.events frozen 1).
# Used by the watcher liveness test below and by the Google app freeze probe (google_frozen=).
proc_is_frozen() {
  _p=$1
  _st=$(cat "$PROC/$_p/stat" 2>/dev/null || true)
  # comm (field 2) may contain spaces or parentheses: take the state letter after the last ") ".
  _st=${_st##*) }
  _s=${_st%% *}
  case "$_s" in T|t|Z|X|x|'') return 0 ;; esac
  _w=$(cat "$PROC/$_p/wchan" 2>/dev/null || true)
  case "$_w" in *freez*) return 0 ;; esac
  _cg=$(sed -n 's/^0:://p' "$PROC/$_p/cgroup" 2>/dev/null | head -n 1)
  case "$_cg" in /*) ;; *) _cg= ;; esac
  case "$_cg" in *..*|*' '*) _cg= ;; esac
  if [ -n "$_cg" ] && grep -q '^frozen 1' "$CGROUP$_cg/cgroup.events" 2>/dev/null; then return 0; fi
  return 1
}

# v1.1.4: the watcher process can answer kill -0 and keep its watcher cmdline while it can no
# longer deliver a single log line: SIGSTOP (state T), a zombie (Z), or the ColorOS Hans /
# Android cached-apps cgroup freezer, whose frozen task still reads S with wchan do_freezer_trap
# or a cgroup.events "frozen 1". Commands.watchAliveScript() already reports those as dead; the
# root status script must agree instead of calling a frozen logcat "running".
is_watcher_runnable() {
  if proc_is_frozen "$1"; then return 1; fi
  return 0
}

# v1.2.5: probe whether the Google app process is frozen by the system. A system-frozen Google app
# is the common cause of "the call was dispatched but the screen shows nothing"
# (Andrea-lyz/ColorOS-Assistant-Restore). Prints google_frozen=1 (frozen/stopped), 0 (running and
# not frozen) or unknown (no Google process found / pgrep unavailable). PADCTS_GOOGLE_PIDS is a
# test seam so the desktop tests can point the probe at a fake /proc tree.
google_frozen_probe() {
  _pids=${PADCTS_GOOGLE_PIDS:-$(pgrep -f "$GOOGLE" 2>/dev/null || true)}
  _live=""
  for _p in $_pids; do
    case "$_p" in ''|*[!0-9]*) continue ;; esac
    [ -d "$PROC/$_p" ] || continue
    _live=1
    if proc_is_frozen "$_p"; then printf 'google_frozen=1\n'; return 0; fi
  done
  if [ -n "$_live" ]; then printf 'google_frozen=0\n'; else printf 'google_frozen=unknown\n'; fi
}

watcher_running() {
  is_watcher_pid "$1" && is_watcher_runnable "$1"
}

# v1.2.4: stops a pid that already passed the cmdline guard (is_watcher_pid / is_warm_pid) with
# SIGKILL, not the default SIGTERM. A stopped task (SIGSTOP, state T) or one parked by ColorOS
# Hans' cgroup freezer (state S, wchan do_freezer_trap / frozen 1 — the exact states
# is_watcher_runnable reports as "dead") never runs the signal handler that would act on TERM;
# the TERM just stays pending until SIGCONT. A plain `kill` therefore left the frozen root logcat
# alive while watch-stop already deleted its watch.pid (an unreachable orphan that can never be
# found by a later watch-stop, holding the app's pipe), and a new watcher started next to it.
# SIGKILL is fatal even to stopped and frozen tasks. Neither logcat nor the warm helper has
# anything to flush on exit.
kill_hard() {
  kill -9 "$1" 2>/dev/null || true
}

# Same PID-reuse guard for the resident warm helper: warm.pid is trusted only while its live
# process is the helper itself — the app_process nice-name after `exec` (padcts-warm), or the
# `padcts.sh warm` shell just before that exec. "padcts.sh warm-stop"/"warm-status" do not match
# (the pattern requires a space right after "warm").
is_warm_pid() {
  case "$1" in ''|*[!0-9]*) return 1 ;; esac
  kill -0 "$1" 2>/dev/null || return 1
  _cmdline=$(tr '\000' ' ' < "$PROC/$1/cmdline" 2>/dev/null || true)
  case "$_cmdline" in
    *padcts-warm*|*padcts.sh\ warm\ *) return 0 ;;
  esac
  return 1
}

print_setting() {
  v=$(settings get secure "$1" 2>/dev/null | tr -d '\r' | head -n 1 || true)
  [ -n "$v" ] || v=null
  printf '%s=%s\n' "$1" "$v"
}

cmd_status() {
  printf 'su=1\n'
  if is_installed "$GOOGLE"; then
    printf 'google_installed=1\n'
    if is_disabled "$GOOGLE"; then printf 'google_enabled=0\n'; else printf 'google_enabled=1\n'; fi
    google_frozen_probe
  else
    printf 'google_installed=0\n'
    printf 'google_enabled=0\n'
    printf 'google_frozen=unknown\n'
  fi
  print_setting assistant
  print_setting voice_interaction_service
  print_setting assist_structure_enabled
  print_setting assist_screenshot_enabled
  if is_installed "$BREENO"; then
    if is_disabled "$BREENO"; then printf 'breeno_state=disabled\n'; else printf 'breeno_state=enabled\n'; fi
  else
    printf 'breeno_state=absent\n'
  fi
  if is_installed "$MARKET"; then
    if is_disabled "$MARKET"; then printf 'market_state=disabled\n'; else printf 'market_state=enabled\n'; fi
  else
    printf 'market_state=absent\n'
  fi
  dis=$(pm list packages -d 2>/dev/null | grep -E '^package:(com\.google\.|com\.android\.vending)' | sed 's/^package://' | tr '\n' ',' | sed 's/,$//' || true)
  printf 'google_disabled=%s\n' "$dis"
  if [ -f "$PIDFILE" ]; then
    pid=$(cat "$PIDFILE" 2>/dev/null || true)
    if watcher_running "$pid"; then
      printf 'watcher=running\n'
      printf 'watcher_pid=%s\n' "$pid"
    else
      printf 'watcher=stopped\n'
    fi
  else
    printf 'watcher=stopped\n'
  fi
  if [ -f "$WARMPID" ]; then
    wpid=$(cat "$WARMPID" 2>/dev/null || true)
    if is_warm_pid "$wpid"; then
      printf 'warm=running\n'
      printf 'warm_pid=%s\n' "$wpid"
    else
      printf 'warm=stopped\n'
    fi
  else
    printf 'warm=stopped\n'
  fi
  # An empty or half-written backup.env is not a usable backup (writes are atomic: tmp + mv).
  if [ -s "$D/backup.env" ]; then printf 'backup=present\n'; else printf 'backup=absent\n'; fi
}

cmd_trigger() {
  kind=${1:-}
  locked=${2:-}
  case "$kind" in
    cts|gemini) ;;
    *) printf 'usage: padcts.sh trigger cts|gemini\n' >&2; return 64 ;;
  esac
  if [ ! -f "$DEX" ]; then
    printf 'padcts-helper: missing %s\n' "$DEX" >&2
    return 3
  fi
  export ANDROID_ROOT="${ANDROID_ROOT:-/system}"
  export ANDROID_DATA="${ANDROID_DATA:-/data}"
  if [ "$locked" = "locked" ]; then
    exec app_process -Djava.class.path="$DEX" /system/bin --nice-name=padcts-trigger "$HELPER_CLASS" "$kind" locked
  fi
  exec app_process -Djava.class.path="$DEX" /system/bin --nice-name=padcts-trigger "$HELPER_CLASS" "$kind"
}

cmd_watch() {
  mkdir -p "$D"
  printf '%s\n' "$$" > "$PIDFILE"
  exec logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
}

# v1.2.9: the read-only verdict practice reader. Same logcat filters as the watcher, but its
# own pidfile (practice.pid) so it never overwrites watch.pid and watch-stop never kills it.
# It only prints log lines to the app; nothing here starts a trigger or the warm helper.
is_practice_pid() {
  case "$1" in ''|*[!0-9]*) return 1 ;; esac
  kill -0 "$1" 2>/dev/null || return 1
  # Never touch the process the watcher pidfile names (a recycled pid must not hit the watcher).
  if [ -f "$PIDFILE" ] && [ "$(cat "$PIDFILE" 2>/dev/null || true)" = "$1" ]; then return 1; fi
  _cmdline=$(tr '\000' ' ' < "$PROC/$1/cmdline" 2>/dev/null || true)
  case "$_cmdline" in *logcat*ActivityManager:W*) return 0 ;; esac
  return 1
}

cmd_practice() {
  mkdir -p "$D"
  printf '%s\n' "$$" > "$PRACTICE_PID"
  exec logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
}

cmd_practice_stop() {
  pid=none
  if [ -f "$PRACTICE_PID" ]; then
    pid=$(cat "$PRACTICE_PID" 2>/dev/null || true)
    if is_practice_pid "$pid"; then
      kill_hard "$pid"
    fi
    rm -f "$PRACTICE_PID"
  fi
  printf 'practice-stopped pid=%s\n' "${pid:-none}"
}

cmd_watch_stop() {
  if [ -f "$PIDFILE" ]; then
    pid=$(cat "$PIDFILE" 2>/dev/null || true)
    if is_watcher_pid "$pid"; then
      kill_hard "$pid"
    fi
    rm -f "$PIDFILE"
    printf 'watch-stopped pid=%s\n' "${pid:-none}"
  else
    printf 'watch-stopped pid=none\n'
  fi
  # The watcher owns the resident warm helper: stopping the watcher stops it too (no orphan).
  cmd_warm_stop
}

# Starts (or replaces) the resident warm helper daemon. `exec` keeps $$ as the pid, so warm.pid
# names the live daemon (and its /proc cmdline becomes the padcts-warm nice-name) and the app's
# stdin/stdout pipes connect straight to the helper process.
cmd_warm() {
  if [ ! -f "$DEX" ]; then
    printf 'padcts-helper: missing %s\n' "$DEX" >&2
    return 3
  fi
  if [ -f "$WARMPID" ]; then
    old=$(cat "$WARMPID" 2>/dev/null || true)
    if is_warm_pid "$old"; then
      kill_hard "$old"
    fi
  fi
  export ANDROID_ROOT="${ANDROID_ROOT:-/system}"
  export ANDROID_DATA="${ANDROID_DATA:-/data}"
  printf '%s\n' "$$" > "$WARMPID"
  exec app_process -Djava.class.path="$DEX" /system/bin --nice-name=padcts-warm "$HELPER_CLASS" daemon
}

cmd_warm_stop() {
  if [ -f "$WARMPID" ]; then
    pid=$(cat "$WARMPID" 2>/dev/null || true)
    if is_warm_pid "$pid"; then
      kill_hard "$pid"
    fi
    rm -f "$WARMPID"
    printf 'warm-stopped pid=%s\n' "${pid:-none}"
  else
    printf 'warm-stopped pid=none\n'
  fi
}

cmd_warm_status() {
  if [ -f "$WARMPID" ]; then
    pid=$(cat "$WARMPID" 2>/dev/null || true)
    if is_warm_pid "$pid"; then
      printf 'warm=running\nwarm_pid=%s\n' "$pid"
      return 0
    fi
  fi
  printf 'warm=stopped\n'
}

cmd_watch_status() {
  if [ -f "$PIDFILE" ]; then
    pid=$(cat "$PIDFILE" 2>/dev/null || true)
    if watcher_running "$pid"; then
      printf 'watcher=running\nwatcher_pid=%s\n' "$pid"
      return 0
    fi
  fi
  printf 'watcher=stopped\n'
}

cmd=${1:-}
if [ "$#" -gt 0 ]; then shift; fi
case "$cmd" in
  status) cmd_status ;;
  trigger) cmd_trigger "$@" ;;
  watch) cmd_watch ;;
  watch-stop) cmd_watch_stop ;;
  watch-status) cmd_watch_status ;;
  practice) cmd_practice ;;
  practice-stop) cmd_practice_stop ;;
  warm) cmd_warm ;;
  warm-stop) cmd_warm_stop ;;
  warm-status) cmd_warm_status ;;
  *)
    printf 'Unknown command: %s\nUsage: padcts.sh status | trigger <cts|gemini> | watch | watch-stop | watch-status | practice | practice-stop | warm | warm-stop | warm-status\n' "$cmd" >&2
    exit 2
    ;;
esac
