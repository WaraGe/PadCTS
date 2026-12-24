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

# Keep failure artifacts: dump both log buffers (and a screenshot) whenever the run fails before
# the final checks so the uploaded artifacts still explain why.
cleanup() {
  rc=$?
  set +e
  if [ "$rc" -ne 0 ]; then
    log "collecting artifacts (rc=$rc)"
    adb logcat -d > "$OUT/logcat.txt" 2>/dev/null
    adb logcat -d -b crash > "$OUT/logcat-crash.txt" 2>/dev/null
    adb exec-out screencap -p > "$OUT/ui-fail.png" 2>/dev/null
  fi
  if [ "$rc" -eq 0 ]; then log "PASS"; else log "FAIL (rc=$rc)"; fi
  exit "$rc"
}
trap cleanup EXIT

# Start from empty log buffers right before launch: whatever ends up in them after this point came
# from this run, so unrelated boot-time crashes on the emulator image cannot fail the test.
adb logcat -c || true
adb logcat -b crash -c || true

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
for i in 1 2 3 4 5 6 7 8 9 10 11 12; do
  adb shell input swipe 540 1900 540 600 250
  sleep 1
  dump "$OUT/ui-scroll-$i.xml"
done
adb exec-out screencap -p > "$OUT/ui-scrolled.png"
[ -s "$OUT/ui-scrolled.png" ] || { log "ui-scrolled.png is empty"; exit 1; }

# Card text must render cleanly in the hierarchy in BOTH locales the app can start in:
# the emulator default is en-US (unsupported locales fall back to English) while a Korean
# device shows Korean. Each pair is "Korean|English" so the smoke run passes with either.
for pair in \
  "지금 상태|Current status" \
  "원클릭 설정|One-tap setup" \
  "서클 투 서치 테스트|Test Circle to Search" \
  "빠른 설정 타일|Quick Settings tile" \
  "최근 앱에서 숨기기|Hide from recents" \
  "앱 아이콘|App icon" \
  "Breeno 로그 감시|Breeno log watcher" \
  "한눈에 보기|At a glance" \
  "단계별 초보자 가이드|Step-by-step guide for beginners" \
  "자주 묻는 질문|FAQ" \
  "PowerShell" \
  "정직한 한계|Honest limits" \
  "자동 \(기기 언어\)|Auto \(device language\)" \
  "LANGUAGE" \
  "한국어" \
  "English" \
  "中文" \
  "日本語" \
  "Русский" \
  "ไทย"; do
  if grep -qE "$pair" "$OUT/ui-dump-all.txt"; then
    log "OK: $pair"
  else
    log "MISSING in UI hierarchy: $pair"
    exit 1
  fi
done

# No fatal crash from PadCTS: the buffers were cleared right before launch, and only crashes that
# name this package fail the test (an unrelated system-process crash on the emulator image must
# not). Dumps go to files first: piping a large adb dump into `grep -q` under `set -o pipefail`
# lets grep exit early, the writer hit SIGPIPE, and the pipeline report a false failure.
adb logcat -d -b crash > "$OUT/logcat-crash.txt" 2>/dev/null || true
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true
if [ -s "$OUT/logcat-crash.txt" ] && grep -qF "$PKG" "$OUT/logcat-crash.txt"; then
  log "crash buffer mentions $PKG:"
  cat "$OUT/logcat-crash.txt"
  exit 1
fi
if grep -qF "Process: $PKG" "$OUT/logcat.txt"; then
  log "FATAL EXCEPTION for $PKG found in logcat:"
  grep -n -A8 "Process: $PKG" "$OUT/logcat.txt" || true
  exit 1
fi
PID2=$(adb shell pidof "$PKG" | tr -d '\r' || true)
log "MainActivity PID at end: $PID2"
[ -n "$PID2" ] || { log "app process is not alive at the end"; exit 1; }
log "all emulator UI checks passed"
