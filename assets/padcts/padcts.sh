#!/system/bin/sh
# PadCTS: root-side helper for ColorOS 17 (OPD2515). SPDX-License-Identifier: GPL-3.0-only
#
# Deployed by the app to /data/adb/padcts/padcts.sh. Every command runs through `su`.
# Usage: padcts.sh status | trigger <cts|gemini> | watch | watch-stop | watch-status
#
# PADCTS_DIR exists so the desktop tests can point the script at a temporary directory.

set -eu

D=${PADCTS_DIR:-/data/adb/padcts}
DEX=$D/trigger-helper.dex
PIDFILE=$D/watch.pid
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
  _cmdline=$(tr '\000' ' ' < "/proc/$1/cmdline" 2>/dev/null || true)
  case "$_cmdline" in
    *logcat*|*padcts.sh*watch*) return 0 ;;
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
  else
    printf 'google_installed=0\n'
    printf 'google_enabled=0\n'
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
    if is_watcher_pid "$pid"; then
      printf 'watcher=running\n'
      printf 'watcher_pid=%s\n' "$pid"
    else
      printf 'watcher=stopped\n'
    fi
  else
    printf 'watcher=stopped\n'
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

cmd_watch_stop() {
  if [ -f "$PIDFILE" ]; then
    pid=$(cat "$PIDFILE" 2>/dev/null || true)
    if is_watcher_pid "$pid"; then
      kill "$pid" 2>/dev/null || true
    fi
    rm -f "$PIDFILE"
    printf 'watch-stopped pid=%s\n' "${pid:-none}"
  else
    printf 'watch-stopped pid=none\n'
  fi
}

cmd_watch_status() {
  if [ -f "$PIDFILE" ]; then
    pid=$(cat "$PIDFILE" 2>/dev/null || true)
    if is_watcher_pid "$pid"; then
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
  *)
    printf 'Unknown command: %s\nUsage: padcts.sh status | trigger <cts|gemini> | watch | watch-stop | watch-status\n' "$cmd" >&2
    exit 2
    ;;
esac
