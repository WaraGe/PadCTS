#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Builds PadCTS with only the Android SDK command-line tools (aapt2, javac, d8, zipalign).
# No Gradle. JDK 17 + Android SDK 35 build-tools 35.0.0.
# Output: padcts-unsigned.apk
set -euo pipefail

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}"
tools="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/dex" "$work/gen" "$work/helper-classes" "$work/helper-dex"

# 1) Root-side helper dex (run by su via app_process; shipped as assets/padcts/trigger-helper.dex).
find helper -name '*.java' > "$work/helper-sources.txt"
javac -encoding UTF-8 --release 8 -cp "$jar" -d "$work/helper-classes" @"$work/helper-sources.txt"
"$tools/d8" --min-api 28 --lib "$jar" --output "$work/helper-dex" \
  $(find "$work/helper-classes" -name '*.class')

# 2) Stage assets: repository assets + the freshly built helper dex.
cp -r assets "$work/assets"
cp "$work/helper-dex/classes.dex" "$work/assets/padcts/trigger-helper.dex"
ls -l "$work/assets/padcts"

# 3) Resources + manifest, then app classes.
"$tools/aapt2" compile --dir res -o "$work/res.zip"
"$tools/aapt2" link -I "$jar" --java "$work/gen" --manifest AndroidManifest.xml -A "$work/assets" -o "$work/base.apk" "$work/res.zip"

find src -name '*.java' > "$work/sources.txt"
find "$work/gen" -name '*.java' >> "$work/sources.txt"
javac -encoding UTF-8 --release 8 -cp "$jar" -d "$work/classes" @"$work/sources.txt"

"$tools/d8" --min-api 28 --lib "$jar" --output "$work/dex" $(find "$work/classes" -name '*.class')

# 4) Put classes.dex into the APK, align, dump badging.
python3 - "$work/base.apk" "$work/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
PY

"$tools/zipalign" -f 4 "$work/base.apk" padcts-unsigned.apk
"$tools/aapt" dump badging padcts-unsigned.apk | head -c 1200 || true
echo
ls -l padcts-unsigned.apk
