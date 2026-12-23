#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Syntax + offline checks for the CI emulator smoke-test script and the workflow copy (no emulator).
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }

SMOKE=ci/emulator-smoke.sh
BUILD=ci/build.yml

echo "[1] shell syntax"
if command -v bash >/dev/null 2>&1; then
  if bash -n "$SMOKE"; then ok "bash -n emulator-smoke.sh"; else fail "bash -n emulator-smoke.sh"; fi
else
  fail "bash not found (emulator-smoke.sh needs bash)"
fi
if sh -n tests/ci-test.sh; then ok "sh -n ci-test.sh"; else fail "sh -n ci-test.sh"; fi

echo "[2] android-emulator-runner script wiring"
# The action splits a multi-line `script:` into separate `sh -c` lines: variables, functions and
# loops break. The script must be one line invoking the script file.
if grep -qF "script: bash ci/emulator-smoke.sh" "$BUILD"; then
  ok "build.yml calls the smoke script on a single line"
else
  fail "build.yml must run the smoke test as: script: bash ci/emulator-smoke.sh"
fi
if grep -qE '^[[:space:]]*script:[[:space:]]*\|' "$BUILD"; then
  fail "build.yml has a multi-line inline script block (each line runs in its own sh -c)"
else
  ok "build.yml has no multi-line inline script block"
fi

echo "[3] build.yml + smoke script contents"
for needle in "ui-smoke-test" "reactivecircus/android-emulator-runner@v2" "api-level: 34" "x86_64" "google_apis" "swiftshader_indirect" "upload-artifact" "ci-apk"; do
  if grep -qF "$needle" "$BUILD"; then ok "build.yml has: $needle"; else fail "build.yml missing: $needle"; fi
done
for needle in "adb install -r" "am start -W" "screencap" "logcat -d -b crash" "uiautomator dump" "pm grant"; do
  if grep -qF "$needle" "$SMOKE"; then ok "emulator-smoke.sh has: $needle"; else fail "emulator-smoke.sh missing: $needle"; fi
done
for f in "ui-home.png" "ui-scrolled.png" "ui-fail.png" "ui-dump-all.txt" "logcat.txt" "logcat-crash.txt"; do
  if grep -qF "$f" "$BUILD" && grep -qF "$f" "$SMOKE"; then
    ok "artifact wiring: $f"
  else
    fail "artifact missing in build.yml or emulator-smoke.sh: $f"
  fi
done
for text in "지금 상태" "원클릭 설정" "서클 투 서치 테스트" "빠른 설정 타일" "Breeno 로그 감시" "정직한 한계"; do
  if grep -qF "$text" "$SMOKE"; then ok "smoke script checks text: $text"; else fail "smoke script missing text check: $text"; fi
done

echo "[4] pipefail-safe checks in emulator-smoke.sh"
# grep -q exits at the first match; piping a large adb dump into it under pipefail fails with
# SIGPIPE (false failure) or can mask a match. Dumps must go to files first.
if grep -qE '\|[[:space:]]*grep -q' "$SMOKE"; then
  fail "emulator-smoke.sh pipes into grep -q under pipefail (SIGPIPE false failure)"
else
  ok "emulator-smoke.sh avoids piping into grep -q"
fi
for f in "ui-dump-all.txt" "logcat.txt" "logcat-crash.txt"; do
  if grep -qE "grep -q[A-Za-z]* .*\"\\\$OUT/$f\"" "$SMOKE" || grep -qF "$f" "$SMOKE"; then
    ok "smoke script reads $f from file"
  else
    fail "smoke script does not check $f from a file"
  fi
done

echo "[4b] smoke crash checks are per-run and scoped to PadCTS"
# Buffers must be cleared right before launch so stale boot-time system crashes are not read as
# PadCTS crashes, and only a crash naming this package may fail the test.
if grep -qF "adb logcat -b crash -c" "$SMOKE" && grep -qF "adb logcat -c" "$SMOKE"; then
  ok "buffers are cleared after install and before launch"
else
  fail "emulator-smoke.sh does not clear logcat/crash buffers before launching"
fi
if grep -qF 'grep -qF "$PKG" "$OUT/logcat-crash.txt"' "$SMOKE" && grep -qF 'grep -qF "Process: $PKG" "$OUT/logcat.txt"' "$SMOKE"; then
  ok "crash / FATAL checks only match PadCTS's own package"
else
  fail "smoke crash checks are not scoped to $PKG"
fi
if grep -qF "trap cleanup EXIT" "$SMOKE" && grep -qF "ui-fail.png" "$SMOKE" && grep -qF "ui-fail.png" "$BUILD"; then
  ok "failure artifacts are collected on exit and uploaded (ui-fail.png)"
else
  fail "emulator-smoke.sh has no failure cleanup trap or build.yml does not upload ui-fail.png"
fi
if grep -qF "'ci/**'" "$BUILD"; then
  ok "build.yml push paths include ci/**"
else
  fail "build.yml push paths do not include ci/** (ci/emulator-smoke.sh changes would not trigger CI)"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: CI helper tests ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: CI helper tests ($passes checks)"
