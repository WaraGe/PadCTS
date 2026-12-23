#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# PadCTS Android emulator UI smoke test.
# Runs via reactivecircus/android-emulator-runner's `script: bash ci/emulator-smoke.sh`.
# (The action splits a multi-line `script:` into separate `sh -c` lines, so the test has to be a
# real script file and the action input must stay a single line.)
#
# What it proves on a real Android framework (no root / no `su` on the emulator):
#   1. MainActivity launches without a crash and renders its cards.
#   2. The Korean card text (STATUS / SETUP / TRIGGERS / GUIDE) reaches the accessibility tree.
#   3. The crash buffer stays empty and the app process is alive at the end.
# Artifacts (screenshots, UI dumps, logcat) are written to $PADCTS_UI_OUT (default: current dir).

set -euo pipefail

PKG="dev.warage.padcts"
ACTIVITY="$PKG/.MainActivity"
APK_DIR="${PADCTS_APK_DIR:-ci-apk}"
OUT="${PADCTS_UI_OUT:-.}"
mkdir -p "$OUT"

log() { echo "[smoke] $*"; }

APK=""
for f in "$APK_DIR"/*.apk; do
  [ -f "$f" ] || continue
  APK="$f"
  break
done
[ -n "$APK" ] || { log "no APK found under $APK_DIR"; exit 1; }

dump() {
  local dest="$1" i
  for i in 1 2 3 4 5; do
    adb shell rm -f /sdcard/window.xml >/dev/null 2>&1 || true
    adb shell uiautomator dump /sdcard/window.xml >/dev/null 2>&1 || true
    if adb pull /sdcard/window.xml "$dest" >/dev/null 2>&1 && [ -s "$dest" ]; then
      cat "$dest" >> "$OUT/ui-dump-all.txt"
      return 0
    fi
    sleep 2
  done
  log "could not dump UI hierarchy to $dest"
  return 1
}

log "installing $APK"
adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell am start -W -n "$ACTIVITY"
sleep 5
PID=$(adb shell pidof "$PKG" | tr -d '\r' || true)
log "MainActivity PID after 5s: $PID"
[ -n "$PID" ] || { log "app process is not alive after launch"; exit 1; }

# Real screenshot of the home screen (top cards).
adb exec-out screencap -p > "$OUT/ui-home.png"
[ -s "$OUT/ui-home.png" ] || { log "ui-home.png is empty"; exit 1; }

# Dump the uiautomator hierarchy while scrolling through every card and aggregate it.
: > "$OUT/ui-dump-all.txt"
dump "$OUT/ui-home.xml"
for i in 1 2 3 4 5 6; do
  adb shell input swipe 540 1900 540 600 250
  sleep 1
  dump "$OUT/ui-scroll-$i.xml"
done
adb exec-out screencap -p > "$OUT/ui-scrolled.png"
[ -s "$OUT/ui-scrolled.png" ] || { log "ui-scrolled.png is empty"; exit 1; }

# Korean card text must render cleanly in the hierarchy.
for text in "지금 상태" "원클릭 설정" "서클 투 서치 테스트" "빠른 설정 타일" "Breeno 로그 감시" "정직한 한계"; do
  if grep -qF "$text" "$OUT/ui-dump-all.txt"; then
    log "OK: $text"
  else
    log "MISSING in UI hierarchy: $text"
    exit 1
  fi
done

# No fatal crash: empty crash buffer, no FATAL EXCEPTION, process still alive.
# Dumps go to files first: piping a large adb dump into `grep -q` under `set -o pipefail` lets
# grep exit early, the writer hit SIGPIPE, and the pipeline report a false failure.
adb logcat -d -b crash > "$OUT/logcat-crash.txt" 2>/dev/null || true
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true
if [ -s "$OUT/logcat-crash.txt" ]; then
  log "crash buffer is not empty:"
  cat "$OUT/logcat-crash.txt"
  exit 1
fi
if grep -qF "FATAL EXCEPTION" "$OUT/logcat.txt"; then
  log "FATAL EXCEPTION found in logcat:"
  grep -n -A8 "FATAL EXCEPTION" "$OUT/logcat.txt" || true
  exit 1
fi
PID2=$(adb shell pidof "$PKG" | tr -d '\r' || true)
log "MainActivity PID at end: $PID2"
[ -n "$PID2" ] || { log "app process is not alive at the end"; exit 1; }
log "all emulator UI checks passed"
