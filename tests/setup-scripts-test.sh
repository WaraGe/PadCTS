#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Offline checks for tools/setup-windows.ps1 and tools/setup-unix.sh:
#  - UTF-8 BOM + PowerShell quote-aware bracket balance + 6-language message table parity
#  - bash -n, dry-run output in all six languages, PC locale auto-detection and English fallback
#  - required options, URLs and confirmation/summary strings
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 1

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }

PS=tools/setup-windows.ps1
SH=tools/setup-unix.sh

echo "[1] setup-windows.ps1 static checks"
if [ -f "$PS" ]; then ok "tools/setup-windows.ps1 exists"; else fail "tools/setup-windows.ps1 missing"; fi
if [ -f "$SH" ]; then ok "tools/setup-unix.sh exists"; else fail "tools/setup-unix.sh missing"; fi

if command -v python3 >/dev/null 2>&1; then
  if python3 - "$PS" <<'PY'
import re, sys
p = sys.argv[1]
b = open(p, 'rb').read()
assert b[:3] == b'\xef\xbb\xbf', 'missing UTF-8 BOM'
t = b[3:].decode('utf-8')
# quote-aware bracket balance (single-quoted PS strings, doubled '' escapes)
depth = {'{': 0, '(': 0, '[': 0}
i, n = 0, len(t)
while i < n:
    c = t[i]
    if c == "'":
        if i + 1 < n and t[i + 1] == "'":
            i += 2
            continue
        j = t.find("'", i + 1)
        assert j > 0, 'unclosed single quote at %d' % i
        i = j + 1
        continue
    if c == '#':
        j = t.find('\n', i)
        i = n if j < 0 else j + 1
        continue
    if c in depth:
        depth[c] += 1
    elif c == '}':
        depth['{'] -= 1
    elif c == ')':
        depth['('] -= 1
    elif c == ']':
        depth['['] -= 1
    assert depth['{'] >= 0 and depth['('] >= 0 and depth['['] >= 0, 'negative depth at %d' % i
    i += 1
assert depth == {'{': 0, '(': 0, '[': 0}, 'unbalanced: %r' % depth
assert not re.search(r'(?m)^\s*exit\b', t), 'script uses exit (would close the caller shell via iex)'
assert 'param(' in t
for opt in ['[string]$Lang', '[switch]$InstallPadFont', '[switch]$SkipKernelSU', '[switch]$SkipShizuku',
            '[switch]$SkipShark', '[switch]$DryRun', '[switch]$ConfigureAssistant', '[switch]$SkipConfigure',
            '[switch]$Yes', '[string]$Serial']:
    assert opt in t, 'missing option ' + opt
# message table: 6 languages x same keys x same {0}-style placeholders
head, sep, rest = t.partition('$L10N = @{')
assert sep, 'missing $L10N table'
table = rest.split('\n}', 1)[0]
langs = ['ko', 'en', 'zh', 'ja', 'ru', 'th']
blocks = {}
for lang in langs:
    m = re.search(r"(?m)^  '%s' = @\{\n(.*?)\n  \}$" % lang, table, re.S)
    assert m, 'missing language block ' + lang
    rows = dict(re.findall(r"(?m)^    '([a-z0-9_]+)' = '((?:[^']|'')*)'$", m.group(1)))
    blocks[lang] = rows
keys = set(blocks['ko'])
assert len(keys) >= 100, 'too few message keys: %d' % len(keys)
for lang in langs:
    assert set(blocks[lang]) == keys, 'key set mismatch for ' + lang
    for k, v in blocks[lang].items():
        assert v.strip(), 'empty message %s/%s' % (lang, k)
        ph = sorted(re.findall(r'\{\d+\}', v))
        ph_ko = sorted(re.findall(r'\{\d+\}', blocks['ko'][k]))
        assert ph == ph_ko, 'placeholder mismatch %s/%s' % (lang, k)
        assert v.count('{') == len(ph) and v.count('}') == len(ph), 'stray brace %s/%s' % (lang, k)
# non-ASCII text is present in all six blocks (so the BOM actually matters)
for lang in langs[1:]:
    assert any(ord(ch) > 127 for v in blocks[lang].values() for ch in v), 'no non-ASCII for ' + lang
required = ['Get-UICulture', 'TwoLetterISOLanguageName', 'platform-tools-latest-windows.zip',
            'market://details?id=', 'com.android.vending', 'releases?per_page=5', 'releases/tags/',
            'add-role-holder', 'android.app.role.ASSISTANT', 'disable-user', 'com.heytap.speechassist',
            'POST_NOTIFICATIONS', 'deviceidle', 'INSTALL_FAILED_UPDATE_INCOMPATIBLE', 'Format-Table',
            'item_adb', 'item_device', 'item_google', 'item_kernelsu', 'item_shizuku', 'item_sharken',
            'item_padcts', 'item_assistant', 'item_breeno', 'item_notif', 'Ask-YesNo', 'DryRun']
for needle in required:
    assert needle in t, 'missing: ' + needle
assert 'safecenter_system_optimization' not in t
assert 'pm uninstall' not in t
print('ps-static-ok', len(keys), 'keys x', len(langs), 'languages')
PY
  then ok "setup-windows.ps1 static checks (BOM, brackets, 6-language table, options, URLs)"; else fail "setup-windows.ps1 static checks"; fi
else
  fail "python3 not found (needed for the PowerShell static check)"
fi

echo "[2] setup-unix.sh syntax + dry-run in six languages"
if command -v bash >/dev/null 2>&1; then
  if bash -n "$SH"; then ok "bash -n setup-unix.sh"; else fail "bash -n setup-unix.sh"; fi
else
  fail "bash not found"
fi

if command -v bash >/dev/null 2>&1; then
  for pair in \
    "ko|드라이런" \
    "en|Dry run" \
    "zh|试运行" \
    "ja|ドライラン" \
    "ru|Пробный запуск" \
    "th|ทดลองรัน"; do
    lang=${pair%%|*}
    needle=${pair#*|}
    out=$(env -u LC_ALL -u LANGUAGE -u LANG bash "$SH" --dry-run --lang "$lang" 2>&1 || true)
    if printf '%s' "$out" | grep -qF "$needle"; then ok "dry-run --lang $lang prints: $needle"; else fail "dry-run --lang $lang missing: $needle"; fi
    if printf '%s' "$out" | grep -qF "PASS/FAIL/SKIP/UNKNOWN"; then ok "dry-run --lang $lang mentions the summary table"; else fail "dry-run --lang $lang missing summary mention"; fi
  done
  out=$(env -u LC_ALL -u LANGUAGE LANG=ja_JP.UTF-8 bash "$SH" --dry-run 2>&1 || true)
  if printf '%s' "$out" | grep -qF "ドライラン"; then ok "auto-detects the PC locale (LANG=ja_JP.UTF-8)"; else fail "auto-detect ja failed"; fi
  out=$(env -u LC_ALL -u LANGUAGE LANG=zh_CN.UTF-8 bash "$SH" --dry-run 2>&1 || true)
  if printf '%s' "$out" | grep -qF "试运行"; then ok "auto-detects zh_CN.UTF-8"; else fail "auto-detect zh failed"; fi
  out=$(env -u LC_ALL -u LANGUAGE LANG=fr_FR.UTF-8 bash "$SH" --dry-run 2>&1 || true)
  if printf '%s' "$out" | grep -qF "Dry run: nothing will be downloaded or installed."; then ok "unsupported locale falls back to English"; else fail "unsupported locale fallback failed"; fi
  out=$(env -u LC_ALL -u LANGUAGE -u LANG bash "$SH" --dry-run --lang ko-KR 2>&1 || true)
  if printf '%s' "$out" | grep -qF "드라이런"; then ok "--lang ko-KR normalizes to ko"; else fail "--lang ko-KR normalization failed"; fi
  out=$(env -u LC_ALL -u LANGUAGE -u LANG bash "$SH" --dry-run --lang fr 2>&1 || true)
  if printf '%s' "$out" | grep -qF "Dry run: nothing will be downloaded or installed."; then ok "unsupported --lang falls back to English"; else fail "unsupported --lang fallback failed"; fi
  out=$(bash "$SH" --help 2>&1 || true)
  if printf '%s' "$out" | grep -qF "Usage: bash tools/setup-unix.sh"; then ok "--help prints usage"; else fail "--help usage missing"; fi
  if bash "$SH" --bogus >/dev/null 2>&1; then fail "unknown option should exit non-zero"; else ok "unknown option exits non-zero"; fi
  out=$(env -u LC_ALL -u LANGUAGE -u LANG bash "$SH" --dry-run --lang en --install-padfont 2>&1 || true)
  if printf '%s' "$out" | grep -qF "PadFont"; then ok "--install-padfont shows PadFont in the plan"; else fail "--install-padfont missing from the plan"; fi
  out=$(env -u LC_ALL -u LANGUAGE -u LANG bash "$SH" --dry-run --lang en --skip-kernelsu --skip-shizuku --skip-shark 2>&1 || true)
  if printf '%s' "$out" | grep -qF "Download and install: PadCTS"; then ok "skip flags remove skipped apps from the plan"; else fail "skip flags did not change the plan"; fi
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: setup scripts checks ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: setup scripts checks ($passes checks)"
