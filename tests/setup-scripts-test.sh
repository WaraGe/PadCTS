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
  if python3 - "$PS" "$SH" <<'PY'
import re, sys
p = sys.argv[1]
b = open(p, 'rb').read()
# No UTF-8 BOM: the documented one-liners use irm <raw url> | iex, and Invoke-RestMethod keeps
# a leading BOM as U+FEFF at index 0, which makes Invoke-Expression fail to parse the script.
assert b[:3] != b'\xef\xbb\xbf', 'UTF-8 BOM breaks irm | iex (leading U+FEFF)'
t = b.decode('utf-8')
# PowerShell treats Unicode curly quotes (U+2018-U+201F, U+FF02, U+FF07) as string delimiters:
# a “ or ” inside a "..." string closes it and raises ParserError under irm | iex.
BAD_Q = set('\u2018\u2019\u201a\u201b\u201c\u201d\u201e\u201f\uff02\uff07')
bad_q = [n for n, line in enumerate(t.split('\n'), 1) if any(ch in BAD_Q for ch in line)]
assert not bad_q, 'Unicode curly quotes (PowerShell string delimiters) at lines %r' % bad_q
sh_t = open(sys.argv[2], encoding='utf-8').read()
bad_q_sh = [n for n, line in enumerate(sh_t.split('\n'), 1) if any(ch in BAD_Q for ch in line)]
assert not bad_q_sh, 'Unicode curly quotes in setup-unix.sh at lines %r' % bad_q_sh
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
            'market://details?id=', 'com.android.vending', 'releases?per_page=10', 'releases/tags/',
            'add-role-holder', 'android.app.role.ASSISTANT', 'disable-user', 'com.heytap.speechassist',
            'POST_NOTIFICATIONS', 'deviceidle', 'INSTALL_FAILED_UPDATE_INCOMPATIBLE', 'Format-Table',
            'item_adb', 'item_device', 'item_google', 'item_kernelsu', 'item_shizuku', 'item_sharken',
            'item_padcts', 'item_assistant', 'item_breeno', 'item_notif', 'Ask-YesNo', 'DryRun',
            'Find-ReleaseApkAsset', 'Sort-Object -Property published_at -Descending', 'prerelease',
            "$ErrorActionPreference = 'Continue'", 'ErrorRecord', 'install_coloros_note', 'install_downgrade',
            "Install-FromRelease 'Shark-en v2.6.1' 'kpgc10kai/Shark-en' 'v2.6.1'",
            "App-Row 'item_sharken' ([bool]$SkipShark) 'SkipShark' $SharkEnPkg '(?<![0-9])2\\.6\\.1(?![0-9])' '2.6.1'"]
for needle in required:
    assert needle in t, 'missing: ' + needle
# PowerShell 5.1 turns redirected native stderr into terminating errors under EAP=Stop:
# only Invoke-Adb may use 2>&1 in code, and it must relax the preference locally first.
code_lines = [ln for ln in t.split('\n') if not ln.lstrip().startswith('#')]
hits = sum(ln.count('2>&1') for ln in code_lines)
assert hits == 1, '2>&1 must only appear inside Invoke-Adb (%d found)' % hits
helper = t[t.index('function Invoke-Adb {'):t.index('function Test-Installed')]
assert '2>&1' in helper and "$ErrorActionPreference = 'Continue'" in helper, 'Invoke-Adb must relax EAP around adb'
assert 'Find-ReleaseApkAsset' in t
assert 'safecenter_system_optimization' not in t
assert 'pm uninstall' not in t
# Shark-en is pinned to the DCInside-guide version v2.6.1 (2.6.10 stalls at the tablet install step).
for lang in langs:
    assert blocks[lang].get('item_sharken') == 'Shark-en v2.6.1', 'item_sharken label for ' + lang
    assert blocks[lang].get('install_coloros_note'), 'ColorOS notice for ' + lang
    assert blocks[lang].get('install_downgrade'), 'downgrade notice for ' + lang
assert "Install-FromRelease 'Shark-en v2.6.1' 'kpgc10kai/Shark-en' 'v2.6.1'" in t
assert 'App-Row \'item_sharken\' ([bool]$SkipShark) \'SkipShark\' $SharkEnPkg \'(?<![0-9])2\\.6\\.1(?![0-9])\' \'2.6.1\'' in t
assert "Install-FromRelease 'Shark-en' 'kpgc10kai/Shark-en' ''" not in t
assert 'INSTALL_FAILED_VERSION_DOWNGRADE' in t
# setup-unix.sh pins Shark-en the same way and prints the same notices.
assert 'install_app "Shark-en v2.6.1" "kpgc10kai/Shark-en" "v2.6.1"' in sh_t
assert 'app_row item_sharken "$SKIP_SHARK" "skip-shark" "$SHARKEN_PKG" \'(^|[^0-9])2\\.6\\.1($|[^0-9])\' \'2.6.1\'' in sh_t
assert 'install_app "Shark-en" "kpgc10kai/Shark-en" ""' not in sh_t
assert 'install_coloros_note' in sh_t and 'install_downgrade' in sh_t
assert 'INSTALL_FAILED_VERSION_DOWNGRADE' in sh_t
for lang in langs:
    assert 'item_sharken) printf %s \'Shark-en v2.6.1\'' in sh_t, 'unix item_sharken label for ' + lang
# --Serial must not fall back to a different single device, and offline devices get a hint.
wd = t[t.index('function Wait-Device {'):t.index('function Ensure-Google {')]
assert 'if ($Serial) {' in wd and 'if ($devs -contains $Serial) { return $Serial }' in wd, 'Wait-Device must restrict to -Serial'
assert "elseif ($offline -gt 0)" in wd and "'device_offline'" in wd, 'Wait-Device must warn about offline devices'
for lang in ['ko', 'en', 'zh', 'ja', 'ru', 'th']:
    assert blocks[lang].get('device_offline'), 'missing device_offline for ' + lang
# v2.0.1: settings get/put carry --user 0, and a permission-monitoring hint exists in six languages.
for lang in langs:
    assert 'Disable system optimization' in blocks[lang].get('opt_perm_monitor_hint', ''), 'missing opt_perm_monitor_hint for ' + lang
    assert 'Disable system optimization' in sh_t.split(lang + ':opt_perm_monitor_hint) printf %s ', 1)[1][:400], 'unix opt_perm_monitor_hint for ' + lang
assert '권한 모니터링 사용 안 함' in blocks['ko']['opt_perm_monitor_hint']
assert 'Disable permission monitoring' in blocks['en']['opt_perm_monitor_hint']
assert "Invoke-Adb @('shell', 'settings', '--user', '0', 'put', 'secure', 'assist_structure_enabled', '1')" in t
assert "Invoke-Adb @('shell', 'settings', '--user', '0', 'put', 'secure', 'assist_screenshot_enabled', '1')" in t
assert "Invoke-Adb @('shell', 'settings', '--user', '0', 'get', 'secure', 'assistant')" in t
assert not re.search(r"'settings', '(put|get)', 'secure'", t), 'settings call without --user 0'
assert 'settings --user 0 put secure assist_structure_enabled 1' in sh_t
assert 'settings --user 0 put secure assist_screenshot_enabled 1' in sh_t
assert 'settings --user 0 get secure assistant' in sh_t
assert not re.search(r'settings (put|get) secure', sh_t), 'unix settings call without --user 0'
assert 'Show-PermHint' in t and 'perm_hint' in sh_t
print('ps-static-ok', len(keys), 'keys x', len(langs), 'languages')
PY
  then ok "setup-windows.ps1 static checks (no BOM, brackets, 6-language table, options, URLs, Wait-Device)"; else fail "setup-windows.ps1 static checks"; fi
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

echo "[3] release selection (stable preferred, prerelease fallback)"
if command -v python3 >/dev/null 2>&1; then
  if python3 - "$SH" <<'PY'
import json, re, subprocess, sys
src = open(sys.argv[1], encoding='utf-8').read()
m = re.search(r"release_apk\(\) \{.*?python3 -c '\n(.*?)\n'\n\}", src, re.S)
assert m, 'release_apk python block not found'
prog = m.group(1)
def pick(payload):
    p = subprocess.run(['python3', '-c', prog], input=json.dumps(payload), capture_output=True, text=True)
    return p.returncode, p.stdout.strip()
def rel(tag, pre, pub, assets, draft=False):
    return {"tag_name": tag, "prerelease": pre, "draft": draft, "published_at": pub,
            "assets": [{"name": n, "browser_download_url": "u-" + n} for n in assets]}
# Unpinned list logic (used for repos without a fixed tag): stable releases win over an
# experimental prerelease preview. Shark-en itself is now fetched by the pinned tag v2.6.1.
shark = [
    rel("exp-20625-90", True, "2026-12-24T06:35:28Z", ["Shark-en_2.6.10-op15-k61269-tracebuf-preview.apk"]),
    rel("Shark-en_2.6.9", False, "2026-12-23T01:21:06Z", ["SHA256SUMS", "Shark-en_2.6.9.apk"]),
    rel("Shark-en_2.6.10", False, "2026-12-23T15:38:15Z", ["SHA256SUMS", "Shark-en_2.6.10.apk.sha256.txt", "Shark-en_2.6.10.apk"]),
]
rc, out = pick(shark)
assert rc == 0 and out.endswith("Shark-en_2.6.10.apk\tu-Shark-en_2.6.10.apk"), (rc, out)
# PadCTS: only prereleases are published -> the newest prerelease by published_at.
padcts = [
    rel("v0.2.8", True, "2026-12-24T11:20:25Z", ["PadCTS-0.2.8.apk"]),
    rel("v0.2.9", True, "2026-12-24T12:00:20Z", ["PadCTS-0.2.9.apk"]),
]
rc, out = pick(padcts)
assert rc == 0 and out.startswith("v0.2.9\tPadCTS-0.2.9.apk"), (rc, out)
# Pinned tag arrives as a single release object.
rc, out = pick(rel("v3.3.1", False, "2026-12-01T00:00:00Z", ["KernelSU_v3.3.1_32680-release.apk"]))
assert rc == 0 and out.endswith("KernelSU_v3.3.1_32680-release.apk\tu-KernelSU_v3.3.1_32680-release.apk"), (rc, out)
# Draft releases and unsigned assets are skipped.
rc, out = pick([rel("v9", False, "2026-12-25T00:00:00Z", ["PadCTS-9.apk"], draft=True)] + padcts)
assert rc == 0 and out.startswith("v0.2.9\t"), (rc, out)
rc, out = pick([rel("x", False, "2026-12-24T00:00:00Z", ["app-unsigned.apk", "app.apk"])])
assert rc == 0 and out.endswith("app.apk\tu-app.apk"), (rc, out)
assert 'adb.exe' not in src, 'setup-unix.sh must not tell macOS/Linux users about adb.exe'
assert 'releases?per_page=10' in src, 'unix release list must ask for 10 releases'
# Real api.github.com responses (snapshot taken 2026-12-24 21:35 KST; trimmed to release metadata):
import os
fx = os.path.join('tests', 'fixtures', 'github')
def pick_file(name):
    with open(os.path.join(fx, name), encoding='utf-8') as fh:
        return pick(json.load(fh))
rc, out = pick_file('kernelsu-v3.3.1.json')
assert rc == 0 and out.startswith('v3.3.1\tKernelSU_v3.3.1_32680-release.apk'), (rc, out)
rc, out = pick_file('shizuku-list.json')
assert rc == 0 and out.startswith('v13.6.0\tshizuku-v13.6.0.r1086.2650830c-release.apk'), (rc, out)
rc, out = pick_file('shark-en-list.json')
assert rc == 0 and out.startswith('Shark-en_2.6.10\tShark-en_2.6.10.apk'), (rc, out)
rc, out = pick_file('shark-en-v2.6.1.json')
assert rc == 0 and out.startswith('v2.6.1\tShark-en_2.6.1.apk'), (rc, out)
rc, out = pick_file('padcts-list.json')
assert rc == 0 and out.startswith('v0.2.10\tPadCTS-0.2.10.apk'), (rc, out)
rc, out = pick_file('padfont-list.json')
assert rc == 0 and out.startswith('v0.2.5\tPadFont-0.2.5.apk'), (rc, out)
# The same list in reverse order still picks the newest published_at.
with open(os.path.join(fx, 'padcts-list.json'), encoding='utf-8') as fh:
    rc, out = pick(list(reversed(json.load(fh))))
assert rc == 0 and out.startswith('v0.2.10\tPadCTS-0.2.10.apk'), (rc, out)
print('release-selection-ok (synthetic + real API fixtures)')
PY
  then ok "release selection prefers stable, falls back to prerelease, skips draft/unsigned (real API fixtures too)"; else fail "release selection checks"; fi
else
  fail "python3 not found (release selection check)"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: setup scripts checks ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: setup scripts checks ($passes checks)"
