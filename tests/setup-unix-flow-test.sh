#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# End-to-end flow tests for tools/setup-unix.sh with a fake adb, fake curl (served from the
# api.github.com response snapshots in tests/fixtures/github), a fake unzip and a fake clock
# (date/sleep), so every wait/retry branch runs in a fraction of a second without a device,
# network or a real 120-second wait.
set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 1
SH=tools/setup-unix.sh
FX="$ROOT/tests/fixtures/github"

passes=0
fails=0
ok() { passes=$((passes + 1)); echo "  ok: $1"; }
fail() { fails=$((fails + 1)); echo "  FAIL: $1" >&2; }

has() { # description, output, literal
  if printf '%s' "$2" | grep -qF -- "$3"; then ok "$1"; else fail "$1 (missing: $3)"; fi
}
hasnt() { # description, output, literal
  if printf '%s' "$2" | grep -qF -- "$3"; then fail "$1 (unexpected: $3)"; else ok "$1"; fi
}
has_count() { # description, output, literal, expected matching-line count
  c=$(printf '%s' "$2" | grep -cF -- "$3")
  if [ "$c" -eq "$4" ]; then ok "$1"; else fail "$1 (count $c, expected $4: $3)"; fi
}
file_has() { # description, file, literal
  if [ -f "$2" ] && grep -qF -- "$3" "$2"; then ok "$1"; else fail "$1 (missing in $2: $3)"; fi
}
file_lacks() { # description, file, literal
  if [ -f "$2" ] && grep -qF -- "$3" "$2"; then fail "$1 (unexpected in $2: $3)"; else ok "$1"; fi
}

WORK=$(mktemp -d 2>/dev/null) || WORK="/tmp/padcts-flow-$$"
trap 'rm -rf "$WORK"' EXIT
BIN="$WORK/bin"          # fake curl / unzip / date / sleep (no adb)
FAKEBIN="$WORK/fakebin"  # fake adb
mkdir -p "$BIN" "$FAKEBIN"

# ---- fake adb: state files under $FAKE_STATE ----
cat > "$FAKEBIN/adb" <<'ADB'
#!/bin/sh
ST="${FAKE_STATE:?}"
printf 'adb %s\n' "$*" >> "$ST/calls.log"
if [ "${1:-}" = "-s" ]; then printf '%s\n' "${2:-}" >> "$ST/serial.log"; shift 2; fi
cmd="${1:-}"; shift 2>/dev/null || true
case "$cmd" in
  devices)
    cat "$ST/devices.out" 2>/dev/null
    exit 0 ;;
  install)
    apk=""
    for a in "$@"; do apk="$a"; done
    base=$(basename "$apk")
    printf '%s\n' "$base" >> "$ST/install.log"
    if ls "$ST"/fail_* >/dev/null 2>&1; then
      for f in "$ST"/fail_*; do
        pat="${f##*/fail_}"
        case "$base" in
          *"$pat"*) printf 'adb: failed to install %s: Failure [%s]\n' "$apk" "$(cat "$f")" >&2; exit 1 ;;
        esac
      done
    fi
    printf 'Performing Streamed Install\nSuccess\n'
    exit 0 ;;
  shell)
    sub="${1:-}"; shift 2>/dev/null || true
    case "$sub" in
      pm)
        action="${1:-}"; shift 2>/dev/null || true
        case "$action" in
          list)
            dflag=0; last=""
            for a in "$@"; do
              [ "$a" = "-d" ] && dflag=1
              last="$a"
            done
            filter=""
            if [ "$last" != "0" ] && [ "$last" != "packages" ]; then filter="$last"; fi
            src="$ST/installed.txt"
            [ "$dflag" -eq 1 ] && src="$ST/disabled.txt"
            [ -f "$src" ] || exit 0
            while IFS= read -r p; do
              [ -n "$p" ] || continue
              case "$p" in
                *"$filter"*) printf 'package:%s\n' "$p" ;;
              esac
            done < "$src"
            exit 0 ;;
          enable)
            pkg=""; for a in "$@"; do case "$a" in --user|0) ;; *) pkg="$a" ;; esac; done
            grep -vx "$pkg" "$ST/disabled.txt" > "$ST/disabled.tmp" 2>/dev/null
            cat "$ST/disabled.tmp" > "$ST/disabled.txt" 2>/dev/null
            printf 'Package %s new state: enabled\n' "$pkg"
            exit 0 ;;
          disable-user)
            if [ -f "$ST/breeno_disable_fail" ]; then
              printf 'Exception occurred while executing pm disable-user: SecurityException\n' >&2
              exit 1
            fi
            pkg=""; for a in "$@"; do case "$a" in --user|0) ;; *) pkg="$a" ;; esac; done
            grep -qx "$pkg" "$ST/disabled.txt" 2>/dev/null || printf '%s\n' "$pkg" >> "$ST/disabled.txt"
            printf 'Package %s new state: disabled-user\n' "$pkg"
            exit 0 ;;
          grant)
            if [ -f "$ST/notif_grant_fail" ]; then exit 1; fi
            case "$*" in *POST_NOTIFICATIONS*) : > "$ST/notif_granted" ;; esac
            exit 0 ;;
        esac
        exit 0 ;;
      dumpsys)
        what="${1:-}"
        case "$what" in
          package)
            pkg="${2:-}"
            ver=""
            [ -f "$ST/versions.txt" ] && ver=$(awk -F= -v p="$pkg" '$1==p{v=$2} END{print v}' "$ST/versions.txt")
            printf 'Packages:\n  Package [%s]:\n    versionName=%s\n' "$pkg" "$ver"
            if [ "$pkg" = "dev.warage.padcts" ]; then
              if [ -f "$ST/notif_granted" ]; then
                printf '      android.permission.POST_NOTIFICATIONS: granted=true\n'
              else
                printf '      android.permission.POST_NOTIFICATIONS: granted=false\n'
              fi
            fi
            exit 0 ;;
          deviceidle)
            arg3="${3:-}"
            case "$arg3" in
              +*)
                pkg="${arg3#+}"
                grep -qx "$pkg" "$ST/whitelist.txt" 2>/dev/null || printf '%s\n' "$pkg" >> "$ST/whitelist.txt"
                exit 0 ;;
              *)
                if [ -f "$ST/whitelist.txt" ]; then
                  while IFS= read -r p; do [ -n "$p" ] && printf '  user,%s,10231\n' "$p"; done < "$ST/whitelist.txt"
                fi
                exit 0 ;;
            esac ;;
        esac
        exit 0 ;;
      cmd)
        grp="${1:-}"; act="${2:-}"
        case "$grp:$act" in
          role:add-role-holder)
            if [ -f "$ST/role_fail" ]; then
              printf 'Error: Failed to add role holder\n' >&2
              exit 1
            fi
            holder=""; for a in "$@"; do holder="$a"; done
            printf '%s\n' "$holder" > "$ST/role.txt"
            exit 0 ;;
          role:get-role-holders)
            cat "$ST/role.txt" 2>/dev/null
            exit 0 ;;
          appops:set)
            if [ -f "$ST/appops_fail" ]; then exit 1; fi
            last=""; for a in "$@"; do last="$a"; done
            [ "$last" = "allow" ] && : > "$ST/appops_allow"
            exit 0 ;;
          appops:get)
            if [ -f "$ST/appops_allow" ]; then printf 'READ_SCREEN_CONTEXT: allow\n'; else printf 'READ_SCREEN_CONTEXT: default\n'; fi
            exit 0 ;;
        esac
        exit 0 ;;
      settings)
        if [ "${1:-}" = "--user" ]; then shift 2; fi
        mode="${1:-}"; key="${3:-}"
        if [ "$mode" = "get" ] && [ "$key" = "assistant" ]; then cat "$ST/assistant.txt" 2>/dev/null; fi
        exit 0 ;;
      am)
        printf 'am %s\n' "$*" >> "$ST/am.log"
        exit 0 ;;
    esac
    exit 0 ;;
esac
exit 0
ADB
chmod +x "$FAKEBIN/adb"

# ---- fake curl: api.github.com -> fixtures, release downloads -> stub files ----
cat > "$BIN/curl" <<'CURL'
#!/bin/sh
out=""; url=""
while [ $# -gt 0 ]; do
  case "$1" in
    -o) out="$2"; shift 2 ;;
    -H|--retry) shift 2 ;;
    -*) shift ;;
    *) url="$1"; shift ;;
  esac
done
ST="${FAKE_STATE:?}"
printf '%s\n' "$url" >> "$ST/curl.log"
case "$url" in
  https://api.github.com/*)
    path="${url#https://api.github.com}"
    f=""
    case "$path" in
      /repos/tiann/KernelSU/releases/tags/v3.3.1) f="$FAKE_API/kernelsu-v3.3.1.json" ;;
      /repos/RikkaApps/Shizuku/releases*) f="$FAKE_API/shizuku-list.json" ;;
      /repos/kpgc10kai/Shark-en/releases/tags/v2.6.1) f="$FAKE_API/shark-en-v2.6.1.json" ;;
      /repos/kpgc10kai/Shark-en/releases*) f="$FAKE_API/shark-en-list.json" ;;
      /repos/WaraGe/PadFont/releases*) f="$FAKE_API/padfont-list.json" ;;
      /repos/WaraGe/PadCTS/releases*) f="$FAKE_API/padcts-list.json" ;;
    esac
    if [ -f "$ST/api_fail" ] || [ -z "$f" ] || [ ! -f "$f" ]; then
      printf 'curl: (22) The requested URL returned error: 404\n' >&2
      exit 22
    fi
    cat "$f"
    exit 0 ;;
  https://dl.google.com/*platform-tools-latest-linux.zip)
    if [ -f "$ST/pt_fail" ]; then
      printf 'curl: (22) The requested URL returned error: 502\n' >&2
      exit 22
    fi
    [ -n "$out" ] && printf 'PK-not-a-real-zip' > "$out"
    exit 0 ;;
  https://github.com/*/releases/download/*)
    name="${url##*/}"
    printf '%s\n' "$name" >> "$ST/downloads.log"
    if ls "$ST"/dlfail_* >/dev/null 2>&1; then
      for f in "$ST"/dlfail_*; do
        pat="${f##*/dlfail_}"
        case "$name" in
          *"$pat"*) printf 'curl: (22) The requested URL returned error: 404\n' >&2; exit 22 ;;
        esac
      done
    fi
    [ -n "$out" ] && printf 'FAKEAPK-%s' "$name" > "$out"
    exit 0 ;;
esac
exit 0
CURL
chmod +x "$BIN/curl"

# ---- fake unzip: creates <dest>/platform-tools/adb from the fake adb template ----
cat > "$BIN/unzip" <<'UNZIP'
#!/bin/sh
dest=""
while [ $# -gt 0 ]; do
  case "$1" in
    -d) dest="$2"; shift 2 ;;
    *) shift ;;
  esac
done
[ -n "$dest" ] || exit 1
mkdir -p "$dest/platform-tools" || exit 1
cp "${FAKE_ADB_SRC:?}" "$dest/platform-tools/adb" || exit 1
chmod +x "$dest/platform-tools/adb"
exit 0
UNZIP
chmod +x "$BIN/unzip"

# ---- fake clock: every `date +%s` advances by FAKE_CLOCK_STEP seconds; sleep is a no-op ----
cat > "$BIN/date" <<'DATE'
#!/bin/sh
ST="${FAKE_STATE:?}"
n=$(cat "$ST/clock" 2>/dev/null || echo 1000000)
printf '%s\n' $((n + ${FAKE_CLOCK_STEP:-30})) > "$ST/clock"
printf '%s\n' "$n"
DATE
cat > "$BIN/sleep" <<'SLEEP'
#!/bin/sh
exit 0
SLEEP
chmod +x "$BIN/date" "$BIN/sleep"

# ---- scenario helpers ----
new_state() {
  ST="$WORK/$1"
  rm -rf "$ST"
  mkdir -p "$ST/home" "$ST/xdg"
  : > "$ST/installed.txt"; : > "$ST/disabled.txt"; : > "$ST/versions.txt"
  : > "$ST/whitelist.txt"; : > "$ST/install.log"; : > "$ST/serial.log"
  : > "$ST/downloads.log"; : > "$ST/curl.log"; : > "$ST/calls.log"; : > "$ST/am.log"
  printf 'List of devices attached\n' > "$ST/devices.out"
  echo 1000000 > "$ST/clock"
  STDIN_FILE=""
  STEP=30
  USE_ADB=1
}

add_pkg() { printf '%s\n' "$1" >> "$ST/installed.txt"; }
set_ver() { printf '%s=%s\n' "$1" "$2" >> "$ST/versions.txt"; }

run_sh() { # args passed to setup-unix.sh; output on stdout (stderr merged)
  if [ "$USE_ADB" -eq 1 ]; then P="$BIN:$FAKEBIN:$PATH"; else P="$BIN:$PATH"; fi
  if [ -n "$STDIN_FILE" ]; then
    env -u LC_ALL -u LANGUAGE -u LANG PATH="$P" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
      FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP="$STEP" \
      bash "$SH" "$@" < "$STDIN_FILE" 2>&1
  else
    env -u LC_ALL -u LANGUAGE -u LANG PATH="$P" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
      FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP="$STEP" \
      bash "$SH" "$@" < /dev/null 2>&1
  fi
}

happy_state() { # google, KernelSU 3.3.1, Shizuku, Shark-en, PadCTS installed; assistant is Google
  printf 'List of devices attached\nR3CT123456\tdevice\n' > "$ST/devices.out"
  add_pkg com.google.android.googlequicksearchbox
  add_pkg com.heytap.speechassist
  add_pkg me.weishu.kernelsu
  add_pkg moe.shizuku.privileged.api
  add_pkg com.shark.kty
  add_pkg dev.warage.padcts
  set_ver me.weishu.kernelsu 3.3.1
  set_ver moe.shizuku.privileged.api 13.6.0
  set_ver com.shark.kty 2.6.1
  set_ver dev.warage.padcts 0.2.10
  printf 'com.google.android.googlequicksearchbox\n' > "$ST/role.txt"
}

echo "[1] adb missing -> official platform-tools download fails"
new_state s1
USE_ADB=0
: > "$ST/pt_fail"
OUT=$(run_sh --lang en --skip-configure)
has "tries the official Platform Tools zip for Linux" "$OUT" "ADB not found. Downloading the official Google Platform Tools (Linux)"
has "reports the failed download" "$OUT" "Could not download platform-tools: curl"
has "stops with adb_still_missing" "$OUT" "Stopped: adb was not found after extracting the archive."
has "summary: ADB FAIL" "$OUT" "[FAIL] ADB"
has "summary: PASS 0 / FAIL 1 / UNKNOWN 9" "$OUT" "Automated checks: PASS 0 · FAIL 1 · SKIP 0 · UNKNOWN 9"
hasnt "never runs adb install" "$OUT" "Installed "

echo "[2] adb missing -> platform-tools installed -> happy path (all PASS)"
new_state s2
USE_ADB=0
happy_state
OUT=$(run_sh --lang en --skip-configure)
has "downloads platform-tools into XDG_DATA_HOME/PadTools" "$OUT" "ADB not found. Downloading the official Google Platform Tools (Linux)"
has "uses the extracted adb" "$OUT" "Using device: R3CT123456"
file_has "KernelSU v3.3.1 tag APK installed" "$ST/install.log" "KernelSU_v3.3.1_32680-release.apk"
file_has "Shizuku latest stable APK installed" "$ST/install.log" "shizuku-v13.6.0.r1086.2650830c-release.apk"
file_has "Shark-en v2.6.1 tag APK installed (pinned, not 2.6.10)" "$ST/install.log" "Shark-en_2.6.1.apk"
file_lacks "Shark-en 2.6.10 APK never downloaded" "$ST/downloads.log" "Shark-en_2.6.10"
file_lacks "experimental preview APK never downloaded" "$ST/downloads.log" "preview"
file_has "Shark-en resolved through /releases/tags/v2.6.1" "$ST/curl.log" "/repos/kpgc10kai/Shark-en/releases/tags/v2.6.1"
has "ColorOS security/slide note printed before install" "$OUT" "If a ColorOS security warning or slide verification appears on the tablet screen during install, pass it on the screen."
file_has "PadCTS latest APK installed" "$ST/install.log" "PadCTS-0.2.10.apk"
has "shows the Google app OK" "$OUT" "The Google app is installed."
has "KernelSU 3.3.1 PASS row" "$OUT" "[PASS] KernelSU v3.3.1 - version 3.3.1"
has "Shark-en v2.6.1 PASS row" "$OUT" "[PASS] Shark-en v2.6.1 - version 2.6.1"
has "all automated checks passed" "$OUT" "All automated checks passed."
[ -x "$ST/xdg/PadTools/platform-tools/adb" ] && ok "extracted adb exists and is executable" || fail "extracted adb missing"
hasnt "no Play Store open when the Google app is present" "$ST/am.log" "market://"

echo "[3] no device connected -> 120s timeout"
new_state s3
add_pkg com.google.android.googlequicksearchbox
OUT=$(run_sh --lang en --skip-configure)
has "waits for a device once" "$OUT" "Waiting for a device..."
has "times out with device_none" "$OUT" "No authorized device found within 120 seconds."
has "summary: device FAIL" "$OUT" "[FAIL] Device connection"
has "summary: PASS 1 / FAIL 1 / UNKNOWN 8" "$OUT" "Automated checks: PASS 1 · FAIL 1 · SKIP 0 · UNKNOWN 8"
[ -s "$ST/install.log" ] && fail "installed something without a device" || ok "installs nothing without a device"

echo "[4] unauthorized device"
new_state s4
add_pkg com.google.android.googlequicksearchbox
printf 'List of devices attached\nR3CT123456\tunauthorized\n' > "$ST/devices.out"
OUT=$(run_sh --lang en --skip-configure)
has "explains the USB debugging popup" "$OUT" "Device found, but USB debugging is not authorized."
has "still waits until timeout" "$OUT" "No authorized device found within 120 seconds."
[ -s "$ST/install.log" ] && fail "installed on an unauthorized device" || ok "installs nothing while unauthorized"

echo "[5] offline device"
new_state s5
add_pkg com.google.android.googlequicksearchbox
printf 'List of devices attached\nR3CT123456\toffline\n' > "$ST/devices.out"
OUT=$(run_sh --lang en --skip-configure)
has "warns once about the offline device" "$OUT" "A device is offline. Reconnect the USB cable or toggle USB debugging on the tablet."
has "times out" "$OUT" "No authorized device found within 120 seconds."
[ -s "$ST/install.log" ] && fail "installed on an offline device" || ok "installs nothing on an offline device"

echo "[6] multiple devices without --serial -> device_multiple"
new_state s6
add_pkg com.google.android.googlequicksearchbox
printf 'List of devices attached\nDEV1\tdevice\nDEV2\tdevice\n' > "$ST/devices.out"
OUT=$(run_sh --lang en --skip-configure)
has "reports both devices" "$OUT" "Multiple devices connected (DEV1 DEV2"
has "tells the user to use --serial" "$OUT" "-Serial <id>"
has "stops with the multiple-device error" "$OUT" "Stopped: Multiple devices connected"
[ -s "$ST/install.log" ] && fail "installed with multiple devices and no --serial" || ok "installs nothing with an ambiguous device list"

echo "[7] multiple devices with --serial DEV2 -> only DEV2 is used"
new_state s7
happy_state
printf 'List of devices attached\nDEV1\tdevice\nDEV2\tdevice\n' > "$ST/devices.out"
OUT=$(run_sh --lang en --serial DEV2 --skip-configure)
has "uses the requested serial" "$OUT" "Using device: DEV2"
file_has "installs on DEV2" "$ST/install.log" "PadCTS-0.2.10.apk"
if [ -s "$ST/serial.log" ] && [ -z "$(grep -vx 'DEV2' "$ST/serial.log")" ]; then
  ok "every adb command after device selection was pinned with -s DEV2"
else
  fail "some adb commands were not pinned to DEV2: $(sort -u "$ST/serial.log" | tr '\n' ' ')"
fi

echo "[8] --serial DEV2 while only DEV1 is connected -> waits, never uses DEV1"
new_state s8
happy_state
printf 'List of devices attached\nDEV1\tdevice\n' > "$ST/devices.out"
OUT=$(run_sh --lang en --serial DEV2 --skip-configure)
has "times out instead of using another device" "$OUT" "No authorized device found within 120 seconds."
hasnt "does not report DEV1 as the device" "$OUT" "Using device: DEV1"
[ -s "$ST/install.log" ] && fail "installed on DEV1 although --serial DEV2 was requested" || ok "installs nothing on the wrong device"

echo "[9] Google app missing -> Play Store opened, retried 10 times, summary FAIL"
new_state s9
printf 'List of devices attached\nR3CT123456\tdevice\n' > "$ST/devices.out"
add_pkg com.heytap.speechassist
add_pkg me.weishu.kernelsu; set_ver me.weishu.kernelsu 3.3.1
OUT=$(run_sh --lang en --skip-configure)
has "warns that the Google app is missing" "$OUT" "The Google app is not installed. Opening the Play Store on the tablet..."
file_has "opens the Play Store deep link on the tablet" "$ST/am.log" "market://details?id=com.google.android.googlequicksearchbox"
has "gives up after 10 checks" "$OUT" "The Google app is still not installed after 10 checks."
has "summary: Google app FAIL" "$OUT" "[FAIL] Google app"
file_has "still installs the other APKs" "$ST/install.log" "PadCTS-0.2.10.apk"

echo "[10] Google app disabled -> pm enable -> PASS"
new_state s10
printf 'List of devices attached\nR3CT123456\tdevice\n' > "$ST/devices.out"
add_pkg com.google.android.googlequicksearchbox; printf '%s\n' com.google.android.googlequicksearchbox >> "$ST/disabled.txt"
add_pkg com.heytap.speechassist
add_pkg me.weishu.kernelsu; set_ver me.weishu.kernelsu 3.3.1
OUT=$(run_sh --lang en --skip-configure)
has "enables the disabled Google app" "$OUT" "The Google app is disabled. Enabling it..."
has "summary: Google app PASS" "$OUT" "[PASS] Google app - installed"
file_lacks "Google app no longer in the disabled list" "$ST/disabled.txt" "com.google.android.googlequicksearchbox"

echo "[11] KernelSU version 3.3.2 FAIL vs 3.3.1 PASS"
new_state s11
happy_state
sed -i 's/^me.weishu.kernelsu=.*/me.weishu.kernelsu=3.3.2/' "$ST/versions.txt"
OUT=$(run_sh --lang en --skip-configure)
has "flags KernelSU 3.3.2" "$OUT" "[FAIL] KernelSU v3.3.1 - installed 3.3.2, expected 3.3.1"
new_state s11b
happy_state
OUT=$(run_sh --lang en --skip-configure)
has "accepts KernelSU 3.3.1" "$OUT" "[PASS] KernelSU v3.3.1 - version 3.3.1"
new_state s11c
happy_state
sed -i 's/^me.weishu.kernelsu=.*/me.weishu.kernelsu=3.3.10/' "$ST/versions.txt"
OUT=$(run_sh --lang en --skip-configure)
has "flags KernelSU 3.3.10 (not 3.3.1)" "$OUT" "[FAIL] KernelSU v3.3.1 - installed 3.3.10, expected 3.3.1"

echo "[11d] Shark-en 2.6.10 already installed -> downgrade note, summary guides to 2.6.1"
new_state s11d
happy_state
sed -i 's/^com.shark.kty=.*/com.shark.kty=2.6.10/' "$ST/versions.txt"
printf 'INSTALL_FAILED_VERSION_DOWNGRADE\n' > "$ST/fail_Shark-en"
OUT=$(run_sh --lang en --skip-configure)
has "downgrade is explained as a skipped install" "$OUT" "A newer Shark-en v2.6.1 is already installed, so this install was skipped. The existing version stays (run adb uninstall com.shark.kty first and rerun if you want v2.6.1)."
has "summary flags Shark-en 2.6.10 against the required 2.6.1" "$OUT" "[FAIL] Shark-en v2.6.1 - installed 2.6.10, expected 2.6.1"
file_has "PadCTS still installs after the Shark-en downgrade skip" "$ST/install.log" "PadCTS-0.2.10.apk"
has "run completes with the summary table (not aborted)" "$OUT" "Automated checks: PASS"

echo "[12] adb install failures"
new_state s12
printf 'List of devices attached\nR3CT123456\tdevice\n' > "$ST/devices.out"
add_pkg com.google.android.googlequicksearchbox
printf 'INSTALL_FAILED_UPDATE_INCOMPATIBLE\n' > "$ST/fail_PadCTS-0.2.10.apk"
printf 'INSTALL_FAILED_INSUFFICIENT_STORAGE\n' > "$ST/fail_shizuku"
printf 'INSTALL_FAILED_NO_MATCHING_ABIS\n' > "$ST/fail_Shark-en"
OUT=$(run_sh --lang en --skip-configure)
has "signature conflict explains adb uninstall" "$OUT" "INSTALL_FAILED_UPDATE_INCOMPATIBLE (dev.warage.padcts): the installed app has a different signature. Uninstall it (adb uninstall dev.warage.padcts)"
has "insufficient storage is reported with the adb message" "$OUT" "Install failed for Shizuku:"
has "raw INSTALL_FAILED_INSUFFICIENT_STORAGE text is preserved" "$OUT" "INSTALL_FAILED_INSUFFICIENT_STORAGE"
has "raw INSTALL_FAILED_NO_MATCHING_ABIS text is preserved" "$OUT" "INSTALL_FAILED_NO_MATCHING_ABIS"
file_has "KernelSU APK install still succeeded" "$ST/install.log" "KernelSU_v3.3.1_32680-release.apk"
has "summary: PadCTS FAIL (not installed)" "$OUT" "[FAIL] PadCTS - not installed"
has "summary: Shizuku FAIL (not installed)" "$OUT" "[FAIL] Shizuku - not installed"
has "summary: KernelSU FAIL (fake adb does not add packages on install)" "$OUT" "[FAIL] KernelSU v3.3.1 - not installed"
has "summary counts: PASS 3 / FAIL 4 / SKIP 3" "$OUT" "Automated checks: PASS 3 · FAIL 4 · SKIP 3 · UNKNOWN 0"

echo "[13] optional ADB settings: Breeno Y/N, assistant role failure/success, notifications"
new_state s13
happy_state
printf 'com.heytap.speechassist/.core.SpeechService\n' > "$ST/role.txt"
: > "$ST/role_fail"
printf 'y\ny\ny\n' > "$ST/answers_y"
STDIN_FILE="$ST/answers_y"
OUT=$(run_sh --lang en --configure-assistant)
STDIN_FILE=""
has "assistant role failure is reported" "$OUT" "Could not apply the assistant role: Error: Failed to add role holder"
has "Breeno disable ran after Y" "$OUT" "Breeno disabled."
file_has "Breeno is in the disabled list (disable-user, never uninstalled)" "$ST/disabled.txt" "com.heytap.speechassist"
file_lacks "Breeno is never uninstalled" "$ST/calls.log" "pm uninstall"
has "notification permission + battery whitelist applied" "$OUT" "POST_NOTIFICATIONS granted and PadCTS added to the battery whitelist."
has "summary: assistant FAIL" "$OUT" "[FAIL] Google assistant role"
has "summary: Breeno PASS" "$OUT" "[PASS] Breeno disabled"
has "summary: notifications PASS" "$OUT" "[PASS] Notifications / battery"
has_count "permission hint is shown once when the assistant role fails" "$OUT" "Disable system optimization" 1
has "permission hint names the legacy switch" "$OUT" "Disable permission monitoring"
file_has "settings get secure assistant uses --user 0" "$ST/calls.log" "shell settings --user 0 get secure assistant"

new_state s13b
happy_state
printf 'y\nn\ny\n' > "$ST/answers_yn"
STDIN_FILE="$ST/answers_yn"
OUT=$(run_sh --lang en --configure-assistant)
STDIN_FILE=""
has "assistant role success is reported" "$OUT" "Google assistant role and screen reading applied."
has "summary: assistant PASS (Google holder)" "$OUT" "[PASS] Google assistant role - Google"
hasnt "Breeno stays enabled after N" "$OUT" "Breeno disabled."
has "summary: Breeno SKIP (declined)" "$OUT" "[SKIP] Breeno disabled - declined"
has_count "no permission hint when every permission step applied" "$OUT" "Disable system optimization" 0
file_has "settings put secure assist_structure_enabled uses --user 0" "$ST/calls.log" "shell settings --user 0 put secure assist_structure_enabled 1"
file_has "settings put secure assist_screenshot_enabled uses --user 0" "$ST/calls.log" "shell settings --user 0 put secure assist_screenshot_enabled 1"
file_has "appops set READ_SCREEN_CONTEXT keeps --user 0" "$ST/calls.log" "shell cmd appops set --user 0 com.google.android.googlequicksearchbox READ_SCREEN_CONTEXT allow"
file_has "appops get READ_SCREEN_CONTEXT is read back with --user 0" "$ST/calls.log" "shell cmd appops get --user 0 com.google.android.googlequicksearchbox READ_SCREEN_CONTEXT"

new_state s13c
happy_state
: > "$ST/appops_fail"
printf 'y\nn\ny\n' > "$ST/answers_ync"
STDIN_FILE="$ST/answers_ync"
OUT=$(run_sh --lang en --configure-assistant)
STDIN_FILE=""
has "role still succeeds when only appops fails" "$OUT" "Google assistant role and screen reading applied."
has_count "permission hint is shown once when appops did not apply" "$OUT" "Disable system optimization" 1
has "summary: assistant PASS even when appops failed" "$OUT" "[PASS] Google assistant role - Google"
has "summary: notifications still PASS" "$OUT" "[PASS] Notifications / battery"

new_state s13d
happy_state
: > "$ST/notif_grant_fail"
printf 'y\nn\ny\n' > "$ST/answers_yn2"
STDIN_FILE="$ST/answers_yn2"
OUT=$(run_sh --lang en --configure-assistant)
STDIN_FILE=""
has "notification permission failure is reported" "$OUT" "Applied only part of the notification/battery settings: POST_NOTIFICATIONS"
has_count "permission hint is shown once when POST_NOTIFICATIONS was not granted" "$OUT" "Disable system optimization" 1

echo "[14] six languages in the full flow"
new_state s14
happy_state
for pair in "ko|자동 점검: PASS" "en|Automated checks: PASS" "zh|自动检查：PASS" "ja|自動チェック: PASS" "ru|Автопроверка: PASS" "th|การตรวจอัตโนมัติ: PASS"; do
  lang=${pair%%|*}; needle=${pair#*|}
  OUT=$(run_sh --lang "$lang" --skip-configure)
  has "--lang $lang prints its localized summary" "$OUT" "$needle"
  file_has "--lang $lang installs PadCTS" "$ST/install.log" "PadCTS-0.2.10.apk"
  : > "$ST/install.log"; : > "$ST/downloads.log"
done
new_state s14b
happy_state
OUT=$(env -u LC_ALL -u LANGUAGE LANG=ko_KR.UTF-8 PATH="$BIN:$FAKEBIN:$PATH" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
  FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP=30 \
  bash "$SH" --skip-configure < /dev/null 2>&1)
has "LANG=ko_KR.UTF-8 auto-detects Korean in the full flow" "$OUT" "자동 점검: PASS"
new_state s14c
happy_state
OUT=$(env -u LC_ALL -u LANGUAGE LANG=fr_FR.UTF-8 PATH="$BIN:$FAKEBIN:$PATH" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
  FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP=30 \
  bash "$SH" --skip-configure < /dev/null 2>&1)
has "unsupported locale falls back to English in the full flow" "$OUT" "Automated checks: PASS"

echo "[15] script piped into bash (curl ... | bash -s -- ...) keeps every line"
new_state s15
happy_state
OUT=$(env -u LC_ALL -u LANGUAGE -u LANG PATH="$BIN:$FAKEBIN:$PATH" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
  FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP=30 \
  bash -s -- --lang en --skip-configure < "$SH" 2>&1)
has "piped run reaches the summary" "$OUT" "Setup summary"
has "piped run passes all checks" "$OUT" "All automated checks passed."
hasnt "piped run never hits an unbound variable" "$OUT" "unbound variable"
hasnt "piped run never hits a syntax error" "$OUT" "syntax error"
file_has "piped run installs PadCTS" "$ST/install.log" "PadCTS-0.2.10.apk"

new_state s15b
happy_state
OUT=$(env -u LC_ALL -u LANGUAGE -u LANG PATH="$BIN:$FAKEBIN:$PATH" HOME="$ST/home" XDG_DATA_HOME="$ST/xdg" \
  FAKE_STATE="$ST" FAKE_API="$FX" FAKE_ADB_SRC="$FAKEBIN/adb" FAKE_CLOCK_STEP=30 \
  bash -s -- --lang en --configure-assistant < "$SH" 2>&1)
has "piped run with interactive prompts (no tty) uses the defaults and still finishes" "$OUT" "Setup summary"
has "piped run with prompts applies the default assistant role" "$OUT" "Google assistant role and screen reading applied."
hasnt "piped prompts never hit an unbound variable" "$OUT" "unbound variable"

echo "[16] --lang / --serial without a value fail fast instead of looping"
new_state s16
if command -v timeout >/dev/null 2>&1; then TO="timeout 10"; else TO=""; fi
OUT=$($TO bash "$SH" --lang 2>&1 < /dev/null); RC=$?
if [ "$RC" -eq 2 ]; then ok "--lang without a value exits with code 2"; else fail "--lang without a value rc=$RC (expected 2)"; fi
has "--lang without a value explains the missing value" "$OUT" "Missing value for --lang"
OUT=$($TO bash "$SH" --serial 2>&1 < /dev/null); RC=$?
if [ "$RC" -eq 2 ]; then ok "--serial without a value exits with code 2"; else fail "--serial without a value rc=$RC (expected 2)"; fi
has "--serial without a value explains the missing value" "$OUT" "Missing value for --serial"
OUT=$($TO bash "$SH" --lang --yes 2>&1 < /dev/null); RC=$?
if [ "$RC" -eq 2 ]; then ok "--lang followed by another option exits with code 2"; else fail "--lang --yes rc=$RC (expected 2)"; fi
OUT=$($TO bash "$SH" --dry-run --lang en 2>&1 < /dev/null); RC=$?
if [ "$RC" -eq 0 ] && printf '%s' "$OUT" | grep -qF "Dry run: nothing will be downloaded or installed."; then
  ok "--lang=en value still parses normally (--dry-run)"
else
  fail "--dry-run --lang en rc=$RC"
fi

echo ""
if [ "$fails" -gt 0 ]; then
  echo "FAIL: setup-unix flow checks ($passes passed, $fails failed)" >&2
  exit 1
fi
echo "PASS: setup-unix flow checks ($passes checks)"
