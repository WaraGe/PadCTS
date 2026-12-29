#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Syntax (sh -n) and behavior tests for assets/padcts/padcts.sh using fake pm/settings/app_process/logcat.
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
SCRIPT="$ROOT/assets/padcts/padcts.sh"
FAKEBIN="$ROOT/tests/fixtures/bin"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }
contains() { case "$1" in *"$2"*) return 0 ;; *) return 1 ;; esac; }

D="$TMP/padcts"
mkdir -p "$D"
export PADCTS_DIR="$D"
PATH="$FAKEBIN:$PATH"
export PATH

run() {
  out=$(sh "$SCRIPT" "$@" 2>&1)
  rc=$?
}

echo "[1] sh -n syntax check"
if sh -n "$SCRIPT"; then ok "sh -n passes"; else fail "sh -n failed"; fi

echo "[2] status: google on, breeno disabled, market on, two google packages disabled"
FAKE_INSTALLED="com.google.android.googlequicksearchbox com.heytap.speechassist com.heytap.market" \
FAKE_DISABLED="com.heytap.speechassist com.google.android.gms com.android.vending" \
FAKE_SET_assistant="com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService" \
FAKE_SET_voice_interaction_service="null" \
FAKE_SET_assist_structure_enabled="1" \
FAKE_SET_assist_screenshot_enabled="0" run status
if [ "$rc" -eq 0 ]; then ok "status exit 0"; else fail "status rc=$rc out=$out"; fi
for line in \
  "su=1" \
  "google_installed=1" \
  "google_enabled=1" \
  "assistant=com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService" \
  "voice_interaction_service=null" \
  "assist_structure_enabled=1" \
  "assist_screenshot_enabled=0" \
  "breeno_state=disabled" \
  "market_state=enabled" \
  "google_disabled=com.google.android.gms,com.android.vending" \
  "watcher=stopped" \
  "backup=absent"; do
  if printf '%s\n' "$out" | grep -qxF "$line"; then ok "status line: $line"; else fail "missing status line: $line (got: $out)"; fi
done
if printf '%s\n' "$out" | grep -q 'watcher_pid'; then fail "watcher_pid should be absent when stopped"; else ok "no watcher_pid when stopped"; fi

echo "[3] status: google disabled, breeno enabled, backup present"
printf "# PadCTS assistant backup v1\nassistant='null'\n" > "$D/backup.env"
FAKE_INSTALLED="com.google.android.googlequicksearchbox com.heytap.speechassist com.heytap.market" \
FAKE_DISABLED="com.google.android.googlequicksearchbox" \
FAKE_SET_assistant="com.other.assistant/.S" \
FAKE_SET_voice_interaction_service="com.other.assistant/.S" \
FAKE_SET_assist_structure_enabled="null" \
FAKE_SET_assist_screenshot_enabled="null" run status
for line in "google_installed=1" "google_enabled=0" "assistant=com.other.assistant/.S" \
  "breeno_state=enabled" "market_state=enabled" "google_disabled=com.google.android.googlequicksearchbox" "backup=present"; do
  if printf '%s\n' "$out" | grep -qxF "$line"; then ok "status line: $line"; else fail "missing status line: $line (got: $out)"; fi
done
rm -f "$D/backup.env"

echo "[4] status: nothing installed"
FAKE_INSTALLED="" FAKE_DISABLED="" run status
for line in "google_installed=0" "google_enabled=0" "breeno_state=absent" "market_state=absent" "google_disabled=" "backup=absent"; do
  if printf '%s\n' "$out" | grep -qxF "$line"; then ok "status line: $line"; else fail "missing status line: $line (got: $out)"; fi
done

echo "[5] trigger cts invokes app_process helper"
printf 'DEX' > "$D/trigger-helper.dex"
run trigger cts
if [ "$rc" -eq 0 ] && contains "$out" "accepted=true"; then ok "trigger cts exit 0 + accepted"; else fail "trigger cts rc=$rc out=$out"; fi
if contains "$out" "APP_PROCESS: [-Djava.class.path=$D/trigger-helper.dex] [/system/bin] [--nice-name=padcts-trigger] [dev.warage.padcts.helper.TriggerHelper] [cts]"; then
  ok "trigger cts exact app_process arguments"
else
  fail "trigger cts args: $out"
fi

echo "[6] trigger gemini locked passes locked"
run trigger gemini locked
if [ "$rc" -eq 0 ] && contains "$out" "[dev.warage.padcts.helper.TriggerHelper] [gemini] [locked]"; then
  ok "trigger gemini locked args"
else
  fail "trigger gemini locked rc=$rc out=$out"
fi

echo "[7] trigger without dex fails with 3"
mv "$D/trigger-helper.dex" "$D/helper.bak"
run trigger cts
if [ "$rc" -eq 3 ] && contains "$out" "missing"; then ok "missing dex → rc 3"; else fail "missing dex rc=$rc out=$out"; fi
mv "$D/helper.bak" "$D/trigger-helper.dex"

echo "[8] trigger unknown kind exits 64"
run trigger bogus
if [ "$rc" -eq 64 ] && contains "$out" "usage"; then ok "unknown kind → rc 64"; else fail "unknown kind rc=$rc out=$out"; fi

echo "[9] watch starts logcat, writes pidfile, watch-status running, watch-stop kills"
rm -f "$D/watch.pid"
sh "$SCRIPT" watch > "$TMP/watch.out" 2>&1 &
WATCH_PID=$!
i=0
while [ ! -f "$D/watch.pid" ] && [ "$i" -lt 50 ]; do sleep 0.05; i=$((i + 1)); done
if [ -f "$D/watch.pid" ] && [ "$(cat "$D/watch.pid")" = "$WATCH_PID" ]; then ok "pidfile holds watcher pid"; else fail "pidfile: $(cat "$D/watch.pid" 2>/dev/null) vs $WATCH_PID"; fi
sleep 0.3
run watch-status
if [ "$rc" -eq 0 ] && contains "$out" "watcher=running" && contains "$out" "watcher_pid=$WATCH_PID"; then ok "watch-status running"; else fail "watch-status rc=$rc out=$out"; fi
run status
if contains "$out" "watcher=running"; then ok "status reports watcher running"; else fail "status watcher line: $out"; fi
if grep -q 'LOGCAT: \[-b\] \[system\] \[-T\] \[1\] \[-v\] \[threadtime\] \[-s\] \[ActivityManager:W\] \[KEYLOG_SinglePowerKeyMonitor:V\] \[KEYLOG_PhoneWindowManagerExtImpl:V\] \[UserAwareMgr:I\]' "$TMP/watch.out"; then
  ok "logcat invoked with system buffer + threadtime + exact tag filters"
else
  fail "logcat args: $(cat "$TMP/watch.out")"
fi
run watch-stop
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=$WATCH_PID"; then ok "watch-stop reports pid"; else fail "watch-stop rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$WATCH_PID" 2>/dev/null; then fail "watcher still alive after watch-stop"; kill -9 "$WATCH_PID" 2>/dev/null; else ok "watcher process terminated"; fi
if [ -f "$D/watch.pid" ]; then fail "pidfile left behind"; else ok "pidfile removed"; fi
run watch-status
if [ "$rc" -eq 0 ] && [ "$out" = "watcher=stopped" ]; then ok "watch-status stopped"; else fail "watch-status after stop rc=$rc out=$out"; fi

echo "[10] watch-stop when not running"
run watch-stop
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=none" && contains "$out" "warm-stopped pid=none"; then ok "watch-stop idle (also stops warm)"; else fail "watch-stop idle rc=$rc out=$out"; fi

echo "[11] stale pidfile (dead pid) reads as stopped"
echo "999999" > "$D/watch.pid"
run watch-status
if [ "$out" = "watcher=stopped" ]; then ok "dead pid → stopped"; else fail "dead pid out=$out"; fi
run status
if contains "$out" "watcher=stopped"; then ok "status dead pid → stopped"; else fail "status dead pid: $out"; fi
rm -f "$D/watch.pid"

echo "[11b] empty backup.env is not a usable backup"
: > "$D/backup.env"
FAKE_INSTALLED="" FAKE_DISABLED="" run status
if printf '%s\n' "$out" | grep -qxF "backup=absent"; then ok "empty backup.env → backup=absent"; else fail "empty backup.env: $out"; fi
printf "assistant='null'\n" > "$D/backup.env"
run status
if printf '%s\n' "$out" | grep -qxF "backup=present"; then ok "non-empty backup.env → backup=present"; else fail "non-empty backup.env: $out"; fi
rm -f "$D/backup.env"

echo "[11c] a recycled PID (live non-watcher process in watch.pid) is never trusted or killed"
sleep 30 &
OTHER_PID=$!
echo "$OTHER_PID" > "$D/watch.pid"
run watch-status
if [ "$out" = "watcher=stopped" ]; then ok "live non-watcher pid → stopped"; else fail "live non-watcher watch-status: $out"; fi
run status
if printf '%s\n' "$out" | grep -qxF "watcher=stopped"; then ok "status live non-watcher pid → stopped"; else fail "status live non-watcher pid: $out"; fi
run watch-stop
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=$OTHER_PID"; then ok "watch-stop reports stale pid"; else fail "watch-stop stale rc=$rc out=$out"; fi
sleep 0.2
if kill -0 "$OTHER_PID" 2>/dev/null; then ok "watch-stop did not kill an unrelated live process"; else fail "watch-stop killed the unrelated process $OTHER_PID"; fi
kill "$OTHER_PID" 2>/dev/null || true
wait "$OTHER_PID" 2>/dev/null || true
if [ -f "$D/watch.pid" ]; then fail "stale pidfile left behind"; else ok "stale pidfile removed"; fi

echo "[12] unknown command exits 2"
run bogus
if [ "$rc" -eq 2 ] && contains "$out" "Unknown command"; then ok "unknown command → rc 2"; else fail "unknown command rc=$rc out=$out"; fi

echo "[13] script isolation"
if grep -q '/data/adb/padcts' "$SCRIPT" && ! grep -q 'oppopilot' "$SCRIPT" && ! grep -qi 'xposed' "$SCRIPT" && ! grep -qi 'zygisk' "$SCRIPT"; then
  ok "isolated path, no hook references"
else
  fail "script isolation"
fi

echo "[14] warm: resident helper daemon protocol, pidfile, warm-status, warm-stop"
rm -f "$D/warm.pid" "$TMP/warm.in" "$TMP/warm.out"
mkfifo "$TMP/warm.in"
sh "$SCRIPT" warm < "$TMP/warm.in" > "$TMP/warm.out" 2>&1 &
WARM_PID=$!
exec 9> "$TMP/warm.in"
i=0
while [ ! -f "$D/warm.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
if [ -f "$D/warm.pid" ] && [ "$(cat "$D/warm.pid")" = "$WARM_PID" ]; then ok "warm.pid holds the helper pid"; else fail "warm pidfile: $(cat "$D/warm.pid" 2>/dev/null) vs $WARM_PID"; fi
printf 'ping\n' >&9
i=0
while ! grep -q 'padcts-helper: pong' "$TMP/warm.out" 2>/dev/null && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
if grep -q 'padcts-helper: pong' "$TMP/warm.out"; then ok "ping → pong over the pipe"; else fail "ping response: $(cat "$TMP/warm.out")"; fi
if grep -qF 'APP_PROCESS: [-Djava.class.path=' "$TMP/warm.out" && grep -qF '[--nice-name=padcts-warm]' "$TMP/warm.out" && grep -qF '[dev.warage.padcts.helper.TriggerHelper] [daemon]' "$TMP/warm.out"; then
  ok "warm launches the helper class in daemon mode under the padcts-warm nice-name"
else
  fail "warm app_process args: $(head -n 1 "$TMP/warm.out")"
fi
printf 'gemini\ncts\nbogus\n\ncts\n' >&9
i=0
while [ "$(grep -c 'padcts-helper:' "$TMP/warm.out")" -lt 5 ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
if grep -qxF 'padcts-helper: kind=gemini flags=7 accepted=true' "$TMP/warm.out" && grep -qxF 'padcts-helper: kind=cts flags=7 accepted=true' "$TMP/warm.out"; then
  ok "gemini/cts one-line commands answered on the same warm process"
else
  fail "warm command responses: $(cat "$TMP/warm.out")"
fi
if [ "$(grep -cxF 'padcts-helper: usage: cts|gemini|ping|quit' "$TMP/warm.out")" = "1" ] && [ "$(grep -c 'padcts-helper:' "$TMP/warm.out")" = "5" ]; then
  ok "invalid command → usage, blank line → no response"
else
  fail "warm invalid/blank handling: $(cat "$TMP/warm.out")"
fi
sleep 0.2
run warm-status
if [ "$rc" -eq 0 ] && contains "$out" "warm=running" && contains "$out" "warm_pid=$WARM_PID"; then ok "warm-status running"; else fail "warm-status rc=$rc out=$out"; fi
run status
if contains "$out" "warm=running" && contains "$out" "warm_pid=$WARM_PID"; then ok "status reports warm running"; else fail "status warm lines: $out"; fi
run warm-stop
if [ "$rc" -eq 0 ] && contains "$out" "warm-stopped pid=$WARM_PID"; then ok "warm-stop reports pid"; else fail "warm-stop rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$WARM_PID" 2>/dev/null; then fail "warm helper still alive after warm-stop"; kill -9 "$WARM_PID" 2>/dev/null; else ok "warm helper terminated by warm-stop"; fi
if [ -f "$D/warm.pid" ]; then fail "warm.pid left behind"; else ok "warm.pid removed"; fi
run warm-status
if [ "$rc" -eq 0 ] && [ "$out" = "warm=stopped" ]; then ok "warm-status stopped"; else fail "warm-status after stop rc=$rc out=$out"; fi
exec 9>&-

[ -p "$TMP/warm.in" ] && rm -f "$TMP/warm.in"

echo "[15] warm helper exits on stdin EOF and on quit (no orphan)"
mkfifo "$TMP/warm.in"
sh "$SCRIPT" warm < "$TMP/warm.in" > "$TMP/warm.out" 2>&1 &
WARM_PID2=$!
exec 9> "$TMP/warm.in"
i=0
while [ ! -f "$D/warm.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
sleep 0.2
exec 9>&-
i=0
while kill -0 "$WARM_PID2" 2>/dev/null && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
if kill -0 "$WARM_PID2" 2>/dev/null; then fail "warm helper survived stdin EOF"; kill -9 "$WARM_PID2" 2>/dev/null; else ok "warm helper exits when the app closes the pipe (EOF)"; fi
run warm-status
if [ "$out" = "warm=stopped" ]; then ok "stale warm.pid after EOF reads as stopped"; else fail "warm-status after EOF: $out"; fi
run warm-stop
if [ "$rc" -eq 0 ] && contains "$out" "warm-stopped pid=$WARM_PID2"; then ok "warm-stop clears the stale pidfile without killing anything else"; else fail "warm-stop stale rc=$rc out=$out"; fi
rm -f "$TMP/warm.in"
mkfifo "$TMP/warm.in"
sh "$SCRIPT" warm < "$TMP/warm.in" > "$TMP/warm.out" 2>&1 &
WARM_PID3=$!
exec 9> "$TMP/warm.in"
i=0
while [ ! -f "$D/warm.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
printf 'quit\n' >&9
i=0
while kill -0 "$WARM_PID3" 2>/dev/null && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
if grep -q 'padcts-helper: bye' "$TMP/warm.out" && ! kill -0 "$WARM_PID3" 2>/dev/null; then ok "quit → bye and the helper exits"; else fail "warm quit: $(cat "$TMP/warm.out")"; kill -9 "$WARM_PID3" 2>/dev/null; fi
exec 9>&-
rm -f "$TMP/warm.in" "$TMP/warm.out" "$D/warm.pid"

echo "[16] watch-stop also stops the resident warm helper (watcher owns it)"
mkfifo "$TMP/warm.in"
sh "$SCRIPT" warm < "$TMP/warm.in" > "$TMP/warm.out" 2>&1 &
WARM_PID4=$!
exec 9> "$TMP/warm.in"
i=0
while [ ! -f "$D/warm.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
sh "$SCRIPT" watch > "$TMP/watch.out" 2>&1 &
WATCH_PID2=$!
i=0
while [ ! -f "$D/watch.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
sleep 0.2
run watch-stop
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=$WATCH_PID2" && contains "$out" "warm-stopped pid=$WARM_PID4"; then
  ok "watch-stop stops both the watcher and the warm helper"
else
  fail "watch-stop both rc=$rc out=$out"
fi
sleep 0.3
if kill -0 "$WARM_PID4" 2>/dev/null; then fail "warm helper orphaned after watch-stop"; kill -9 "$WARM_PID4" 2>/dev/null; else ok "no warm helper orphan after watch-stop"; fi
if [ -f "$D/warm.pid" ] || [ -f "$D/watch.pid" ]; then fail "pidfiles left behind after watch-stop"; else ok "both pidfiles removed"; fi
exec 9>&-
rm -f "$TMP/warm.in" "$TMP/warm.out" "$TMP/watch.out"

echo "[17] warm.pid recycled PID and warm-stop lookalike processes are never trusted or killed"
sleep 30 &
OTHER_PID2=$!
echo "$OTHER_PID2" > "$D/warm.pid"
run warm-status
if [ "$out" = "warm=stopped" ]; then ok "live non-helper pid → warm=stopped"; else fail "warm-status non-helper: $out"; fi
run status
if printf '%s\n' "$out" | grep -qxF "warm=stopped"; then ok "status live non-helper warm pid → warm=stopped"; else fail "status warm non-helper: $out"; fi
sh -c 'sleep 30 # padcts.sh warm-stop' &
LOOKALIKE_PID=$!
sleep 0.1
echo "$LOOKALIKE_PID" > "$D/warm.pid"
run warm-status
if [ "$out" = "warm=stopped" ]; then ok "a process mentioning 'padcts.sh warm-stop' is not the warm helper"; else fail "warm-status lookalike: $out"; fi
run warm-stop
if [ "$rc" -eq 0 ] && contains "$out" "warm-stopped pid=$LOOKALIKE_PID"; then ok "warm-stop clears the stale pidfile"; else fail "warm-stop lookalike rc=$rc out=$out"; fi
sleep 0.2
if kill -0 "$OTHER_PID2" 2>/dev/null && kill -0 "$LOOKALIKE_PID" 2>/dev/null; then ok "warm-stop did not kill unrelated live processes"; else fail "warm-stop killed an unrelated process"; fi
kill "$OTHER_PID2" 2>/dev/null || true
kill "$LOOKALIKE_PID" 2>/dev/null || true
wait "$OTHER_PID2" 2>/dev/null || true
wait "$LOOKALIKE_PID" 2>/dev/null || true
if [ -f "$D/warm.pid" ]; then fail "stale warm.pid left behind"; else ok "stale warm.pid removed"; fi

echo "[18] warm without the helper dex fails with 3"
mv "$D/trigger-helper.dex" "$D/helper.bak"
run warm
if [ "$rc" -eq 3 ] && contains "$out" "missing"; then ok "warm missing dex → rc 3"; else fail "warm missing dex rc=$rc out=$out"; fi
mv "$D/helper.bak" "$D/trigger-helper.dex"

echo "[19] warm replaces a live leftover helper instead of leaving two"
mkfifo "$TMP/warm.in"
sh "$SCRIPT" warm < "$TMP/warm.in" > "$TMP/warm.out" 2>&1 &
OLD_WARM=$!
exec 9> "$TMP/warm.in"
i=0
while [ ! -f "$D/warm.pid" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
mkfifo "$TMP/warm2.in"
sh "$SCRIPT" warm < "$TMP/warm2.in" > "$TMP/warm2.out" 2>&1 &
NEW_WARM=$!
exec 8> "$TMP/warm2.in"
i=0
while [ "$(cat "$D/warm.pid" 2>/dev/null)" != "$NEW_WARM" ] && [ "$i" -lt 60 ]; do sleep 0.05; i=$((i + 1)); done
sleep 0.2
if ! kill -0 "$OLD_WARM" 2>/dev/null; then ok "old warm helper terminated when a new one starts"; else fail "old warm helper $OLD_WARM still alive"; kill -9 "$OLD_WARM" 2>/dev/null; fi
if [ "$(cat "$D/warm.pid")" = "$NEW_WARM" ] && kill -0 "$NEW_WARM" 2>/dev/null; then ok "warm.pid now names only the new helper"; else fail "warm.pid: $(cat "$D/warm.pid" 2>/dev/null) vs $NEW_WARM"; fi
exec 9>&- 8>&-
run warm-stop
sleep 0.2
kill -9 "$NEW_WARM" 2>/dev/null || true
rm -f "$TMP/warm.in" "$TMP/warm.out" "$TMP/warm2.in" "$TMP/warm2.out" "$D/warm.pid"

echo "[20] stopped / zombie / cgroup-frozen watcher is not reported as running (v1.1.4)"
FAKEPROC="$TMP/proc"
FAKECG="$TMP/cgroup"
mkdir -p "$FAKEPROC" "$FAKECG/user.slice/freeze" "$FAKECG/user.slice/normal"
sleep 30 &
FROZEN_PID=$!
mkdir -p "$FAKEPROC/$FROZEN_PID"
printf 'logcat\000-b\000system\000' > "$FAKEPROC/$FROZEN_PID/cmdline"
echo "$FROZEN_PID" > "$D/watch.pid"
fake_proc() { # pid comm state wchan cgroup-line
  printf '%s (%s) %s 1 1 1 0 -1 4194304 0 0 0 0 0 0 0 0 20 0 1 0 100 1000 1
' "$1" "$2" "$3" > "$FAKEPROC/$1/stat"
  printf '%s\n' "$4" > "$FAKEPROC/$1/wchan"
  printf '%s\n' "$5" > "$FAKEPROC/$1/cgroup"
}
printf 'populated 1\nfrozen 1\n' > "$FAKECG/user.slice/freeze/cgroup.events"
printf 'populated 1\nfrozen 0\n' > "$FAKECG/user.slice/normal/cgroup.events"
runp() { out=$(PADCTS_PROC="$FAKEPROC" PADCTS_CGROUP="$FAKECG" sh "$SCRIPT" "$@" 2>&1); rc=$?; }

fake_proc "$FROZEN_PID" logcat S 0 '0::/user.slice/normal'
runp watch-status
if printf '%s\n' "$out" | grep -qxF "watcher=running" && printf '%s\n' "$out" | grep -qxF "watcher_pid=$FROZEN_PID"; then ok "normal S-state watcher → running"; else fail "normal watcher: $out"; fi
runp status
if printf '%s\n' "$out" | grep -qxF "watcher=running" && printf '%s\n' "$out" | grep -qxF "watcher_pid=$FROZEN_PID"; then ok "status reports a runnable watcher running"; else fail "status normal watcher: $out"; fi

fake_proc "$FROZEN_PID" 'lg (x) y' S 0 '0::/user.slice/normal'
runp watch-status
if printf '%s\n' "$out" | grep -qxF "watcher=running"; then ok "comm with spaces and parentheses still parses the state letter"; else fail "comm parens watcher: $out"; fi

fake_proc "$FROZEN_PID" logcat S do_freezer_trap '0::/user.slice/normal'
runp watch-status
if [ "$out" = "watcher=stopped" ]; then ok "wchan do_freezer_trap → stopped"; else fail "wchan freeze watcher: $out"; fi
runp status
if printf '%s\n' "$out" | grep -qxF "watcher=stopped" && ! printf '%s\n' "$out" | grep -q 'watcher_pid'; then ok "status wchan frozen → stopped, no pid"; else fail "status wchan freeze: $out"; fi

fake_proc "$FROZEN_PID" logcat S get_signal '0::/user.slice/freeze'
runp watch-status
if [ "$out" = "watcher=stopped" ]; then ok "cgroup.events frozen 1 → stopped"; else fail "cgroup frozen watcher: $out"; fi

fake_proc "$FROZEN_PID" logcat S 0 '0::/user.slice/../user.slice/freeze'
runp watch-status
if printf '%s\n' "$out" | grep -qxF "watcher=running"; then ok "cgroup path with .. is ignored"; else fail "cgroup .. path: $out"; fi

fake_proc "$FROZEN_PID" logcat T 0 '0::/user.slice/normal'
runp watch-status
if [ "$out" = "watcher=stopped" ]; then ok "SIGSTOP state T → stopped"; else fail "state T watcher: $out"; fi

fake_proc "$FROZEN_PID" logcat Z 0 '0::/user.slice/normal'
runp watch-status
if [ "$out" = "watcher=stopped" ]; then ok "zombie state Z → stopped"; else fail "state Z watcher: $out"; fi

fake_proc "$FROZEN_PID" logcat S do_freezer_trap '0::/user.slice/normal'
runp watch-stop
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=$FROZEN_PID"; then ok "watch-stop still names and kills a frozen watcher pid"; else fail "watch-stop frozen rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$FROZEN_PID" 2>/dev/null; then fail "frozen watcher still alive after watch-stop"; kill -9 "$FROZEN_PID" 2>/dev/null; else ok "watch-stop killed the frozen-state watcher"; fi
rm -f "$D/watch.pid" "$FAKEPROC/$FROZEN_PID/cmdline" "$FAKEPROC/$FROZEN_PID/stat" "$FAKEPROC/$FROZEN_PID/wchan" "$FAKEPROC/$FROZEN_PID/cgroup"

echo "[21] a SIGSTOPped (state T) watcher / warm helper is really terminated by watch-stop / warm-stop (v1.2.4)"
# v1.2.4: watch-stop / warm-stop used the default SIGTERM. A task stopped by SIGSTOP (state T) or
# by the ColorOS Hans cgroup freezer never acts on TERM (it stays pending until SIGCONT), so the
# frozen root logcat survived watch-stop while its pidfile was already deleted — an unreachable
# orphan holding the app's pipe. SIGKILL kills stopped and frozen tasks too. Here the pid is a
# real SIGSTOPped process whose fake /proc cmdline names the watcher / warm helper.
FAKEPROC2="$TMP/proc2"
mkdir -p "$FAKEPROC2"
make_stopped() { # pid comm cmdline state
  mkdir -p "$FAKEPROC2/$1"
  printf '%s\000' "$3" > "$FAKEPROC2/$1/cmdline"
  printf '999 (%s) %s 1 1 1 0 -1 4194304 0 0 0 0 0 0 0 0 20 0 1 0 100 1000 1\n' "$2" "$4" > "$FAKEPROC2/$1/stat"
  printf '0\n' > "$FAKEPROC2/$1/wchan"
  printf '0::/user.slice/normal\n' > "$FAKEPROC2/$1/cgroup"
}
sleep 30 &
STOPPED_PID=$!
make_stopped "$STOPPED_PID" logcat 'logcat -b system' T
kill -STOP "$STOPPED_PID"
sleep 0.1
echo "$STOPPED_PID" > "$D/watch.pid"
out=$(PADCTS_PROC="$FAKEPROC2" PADCTS_CGROUP="$TMP/cgroup" sh "$SCRIPT" watch-stop 2>&1); rc=$?
if [ "$rc" -eq 0 ] && contains "$out" "watch-stopped pid=$STOPPED_PID"; then ok "watch-stop names the stopped (state T) watcher"; else fail "watch-stop stopped rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$STOPPED_PID" 2>/dev/null; then fail "SIGSTOPped watcher still alive after watch-stop (TERM stays pending while stopped)"; kill -9 "$STOPPED_PID" 2>/dev/null; else ok "SIGSTOPped watcher terminated by watch-stop (SIGKILL)"; fi
if [ -f "$D/watch.pid" ]; then fail "watch.pid left behind"; else ok "watch.pid removed after stopping a stopped watcher"; fi
wait "$STOPPED_PID" 2>/dev/null || true

sleep 30 &
STOPPED_WARM=$!
make_stopped "$STOPPED_WARM" padcts-warm 'padcts-warm' T
kill -STOP "$STOPPED_WARM"
sleep 0.1
echo "$STOPPED_WARM" > "$D/warm.pid"
out=$(PADCTS_PROC="$FAKEPROC2" PADCTS_CGROUP="$TMP/cgroup" sh "$SCRIPT" warm-stop 2>&1); rc=$?
if [ "$rc" -eq 0 ] && contains "$out" "warm-stopped pid=$STOPPED_WARM"; then ok "warm-stop names the stopped warm helper"; else fail "warm-stop stopped rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$STOPPED_WARM" 2>/dev/null; then fail "SIGSTOPped warm helper still alive after warm-stop"; kill -9 "$STOPPED_WARM" 2>/dev/null; else ok "SIGSTOPped warm helper terminated by warm-stop (SIGKILL)"; fi
if [ -f "$D/warm.pid" ]; then fail "warm.pid left behind"; else ok "warm.pid removed"; fi
wait "$STOPPED_WARM" 2>/dev/null || true
rm -rf "$FAKEPROC2"

if grep -q 'kill "\$pid"' "$SCRIPT" || grep -q 'kill "\$old"' "$SCRIPT"; then
  fail "padcts.sh still uses the default-signal kill on a watcher / warm pid"
else
  ok "padcts.sh stops validated watcher / warm pids with SIGKILL (kill_hard)"
fi
if grep -q '^kill_hard() {' "$SCRIPT" && grep -c 'kill_hard "\$' "$SCRIPT" | grep -qx '4'; then
  ok "watch-stop, practice-stop, warm-stop and warm replacement all go through kill_hard"
else
  fail "kill_hard helper or its four call sites missing"
fi

echo "[22] google app freeze probe: google_frozen=1/0/unknown (v1.2.5)"
FAKEPROC3="$TMP/proc3"
FAKECG3="$TMP/cgroup3"
mkdir -p "$FAKEPROC3" "$FAKECG3/user.slice/freeze" "$FAKECG3/user.slice/normal"
printf 'populated 1\nfrozen 1\n' > "$FAKECG3/user.slice/freeze/cgroup.events"
printf 'populated 1\nfrozen 0\n' > "$FAKECG3/user.slice/normal/cgroup.events"
GPROC=424242
mkdir -p "$FAKEPROC3/$GPROC"
printf 'com.google.android.googlequicksearchbox\000' > "$FAKEPROC3/$GPROC/cmdline"
fake_google() { # state wchan cgroup-line
  printf '%s (com.google.android.goog) %s 1 1 1 0 -1 4194304 0 0 0 0 0 0 0 0 20 0 1 0 100 1000 1\n' "$GPROC" "$1" > "$FAKEPROC3/$GPROC/stat"
  printf '%s\n' "$2" > "$FAKEPROC3/$GPROC/wchan"
  printf '%s\n' "$3" > "$FAKEPROC3/$GPROC/cgroup"
}
run_google_status() {
  out=$(PADCTS_PROC="$FAKEPROC3" PADCTS_CGROUP="$FAKECG3" PADCTS_GOOGLE_PIDS="$1" \
    FAKE_INSTALLED="com.google.android.googlequicksearchbox" FAKE_DISABLED="" \
    FAKE_SET_assistant="null" FAKE_SET_voice_interaction_service="null" \
    FAKE_SET_assist_structure_enabled="1" FAKE_SET_assist_screenshot_enabled="1" \
    sh "$SCRIPT" status 2>&1); rc=$?
}
fake_google S 0 '0::/user.slice/normal'
run_google_status "$GPROC"
if [ "$rc" -eq 0 ] && printf '%s\n' "$out" | grep -qxF "google_frozen=0"; then ok "running, unfrozen Google process → google_frozen=0"; else fail "google_frozen normal: rc=$rc out=$out"; fi
fake_google S get_signal '0::/user.slice/freeze'
run_google_status "$GPROC"
if printf '%s\n' "$out" | grep -qxF "google_frozen=1"; then ok "cgroup frozen 1 → google_frozen=1"; else fail "google_frozen cgroup: $out"; fi
fake_google S do_freezer_trap '0::/user.slice/normal'
run_google_status "$GPROC"
if printf '%s\n' "$out" | grep -qxF "google_frozen=1"; then ok "wchan do_freezer_trap → google_frozen=1"; else fail "google_frozen wchan: $out"; fi
fake_google T 0 '0::/user.slice/normal'
run_google_status "$GPROC"
if printf '%s\n' "$out" | grep -qxF "google_frozen=1"; then ok "SIGSTOP state T → google_frozen=1"; else fail "google_frozen state T: $out"; fi
fake_google S 0 '0::/user.slice/normal'
run_google_status "999999"
if printf '%s\n' "$out" | grep -qxF "google_frozen=unknown"; then ok "missing pid in PROC → google_frozen=unknown"; else fail "google_frozen missing pid: $out"; fi
out=$(PADCTS_PROC="$FAKEPROC3" PADCTS_CGROUP="$FAKECG3" PADCTS_GOOGLE_PIDS="" FAKE_INSTALLED="" FAKE_DISABLED="" \
  FAKE_SET_assistant="null" FAKE_SET_voice_interaction_service="null" \
  FAKE_SET_assist_structure_enabled="null" FAKE_SET_assist_screenshot_enabled="null" \
  sh "$SCRIPT" status 2>&1)
if printf '%s\n' "$out" | grep -qxF "google_frozen=unknown"; then ok "Google app not installed → google_frozen=unknown"; else fail "google_frozen not installed: $out"; fi
if grep -q "printf 'google_frozen=1" "$SCRIPT" && grep -q "printf 'google_frozen=0" "$SCRIPT" && grep -q "printf 'google_frozen=unknown" "$SCRIPT"; then
  ok "padcts.sh has all three google_frozen outputs"
else
  fail "google_frozen probe outputs missing"
fi
rm -rf "$FAKEPROC3" "$FAKECG3"

echo "[23] practice: own pidfile, same filters as the watcher, practice-stop kills it, never the watcher (v1.2.9)"
rm -f "$D/practice.pid" "$D/watch.pid"
sh "$SCRIPT" practice > "$TMP/practice.out" 2>&1 &
PRACTICE_PID=$!
i=0
while [ ! -f "$D/practice.pid" ] && [ "$i" -lt 50 ]; do sleep 0.05; i=$((i + 1)); done
if [ -f "$D/practice.pid" ] && [ "$(cat "$D/practice.pid")" = "$PRACTICE_PID" ]; then ok "practice.pid holds the practice pid"; else fail "practice.pid: $(cat "$D/practice.pid" 2>/dev/null) vs $PRACTICE_PID"; fi
if [ -f "$D/watch.pid" ]; then fail "practice wrote watch.pid"; else ok "practice never writes watch.pid"; fi
sleep 0.3
if grep -q 'LOGCAT: \[-b\] \[system\] \[-T\] \[1\] \[-v\] \[threadtime\] \[-s\] \[ActivityManager:W\] \[KEYLOG_SinglePowerKeyMonitor:V\] \[KEYLOG_PhoneWindowManagerExtImpl:V\] \[UserAwareMgr:I\]' "$TMP/practice.out"; then
  ok "practice logcat uses the same system buffer + threadtime + tag filters as the watcher"
else
  fail "practice logcat args: $(cat "$TMP/practice.out")"
fi
if grep -q 'APP_PROCESS' "$TMP/practice.out"; then fail "practice started the trigger helper"; else ok "practice never runs the trigger helper"; fi
run practice-stop
if [ "$rc" -eq 0 ] && contains "$out" "practice-stopped pid=$PRACTICE_PID"; then ok "practice-stop reports the pid"; else fail "practice-stop rc=$rc out=$out"; fi
sleep 0.3
if kill -0 "$PRACTICE_PID" 2>/dev/null; then fail "practice logcat still alive after practice-stop"; kill -9 "$PRACTICE_PID" 2>/dev/null; else ok "practice logcat terminated by practice-stop"; fi
if [ -f "$D/practice.pid" ]; then fail "practice.pid left behind"; else ok "practice.pid removed"; fi
run practice-stop
if [ "$rc" -eq 0 ] && contains "$out" "practice-stopped pid=none"; then ok "practice-stop idle reports none"; else fail "practice-stop idle rc=$rc out=$out"; fi
sleep 30 &
OTHERPID=$!
echo "$OTHERPID" > "$D/practice.pid"
run practice-stop
sleep 0.2
if kill -0 "$OTHERPID" 2>/dev/null; then ok "practice-stop did not kill an unrelated pid"; else fail "practice-stop killed unrelated $OTHERPID"; fi
kill -9 "$OTHERPID" 2>/dev/null
rm -f "$D/practice.pid"
sh "$SCRIPT" watch > "$TMP/watch2.out" 2>&1 &
W2=$!
i=0
while [ ! -f "$D/watch.pid" ] && [ "$i" -lt 50 ]; do sleep 0.05; i=$((i + 1)); done
echo "$W2" > "$D/practice.pid"
run practice-stop
sleep 0.2
if kill -0 "$W2" 2>/dev/null; then ok "practice-stop refuses to kill the pid watch.pid owns"; else fail "practice-stop killed the watcher"; fi
rm -f "$D/practice.pid"
run watch-stop
sleep 0.2
kill -9 "$W2" 2>/dev/null || true
sh "$SCRIPT" bogus >/dev/null 2>&1
if [ $? -ne 0 ]; then ok "unknown command still rejected"; else fail "unknown command accepted"; fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: padcts.sh tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: padcts.sh syntax + behavior tests ($passes checks)"
