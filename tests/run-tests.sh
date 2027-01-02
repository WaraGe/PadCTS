#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Runs PadCTS's desktop tests: pure-Java core tests + padcts.sh syntax/behavior tests.
set -eu

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
JAVAC=${JAVAC:-javac}
JAVA=${JAVA:-java}

echo "== Compiling pure-Java core =="
rm -rf build/test-classes
mkdir -p build/test-classes
"$JAVAC" -encoding UTF-8 --release 8 -d build/test-classes \
  helper/dev/warage/padcts/helper/HelperProtocol.java \
  helper/dev/warage/padcts/helper/WarmDispatcher.java \
  src/dev/warage/padcts/RootRunner.java \
  src/dev/warage/padcts/Commands.java \
  src/dev/warage/padcts/BackupEnv.java \
  src/dev/warage/padcts/StatusParser.java \
  src/dev/warage/padcts/LogLineMatcher.java \
  src/dev/warage/padcts/Practice.java \
  src/dev/warage/padcts/TriggerPlan.java \
  src/dev/warage/padcts/RecentsHide.java \
  src/dev/warage/padcts/WarmClient.java \
  src/dev/warage/padcts/StatusCheck.java \
  src/dev/warage/padcts/WatchPolicy.java \
  src/dev/warage/padcts/ThemeMode.java \
  src/dev/warage/padcts/IconChoice.java \
  src/dev/warage/padcts/GuideLinks.java \
  src/dev/warage/padcts/AppUpdater.java \
  src/dev/warage/padcts/InstallCheck.java \
  src/dev/warage/padcts/UpdateProgress.java \
  src/dev/warage/padcts/UpdateCheck.java \
  src/dev/warage/padcts/UpdateHistory.java \
  src/dev/warage/padcts/DownloadHistory.java \
  src/dev/warage/padcts/UpdateStorage.java \
  src/dev/warage/padcts/AccordionPrefs.java \
  src/dev/warage/padcts/SingleFlight.java \
  src/dev/warage/padcts/NarrowLayout.java \
  src/dev/warage/padcts/GlassOpacity.java \
  src/dev/warage/padcts/UiTokens.java \
  src/dev/warage/padcts/HeroFit.java \
  src/dev/warage/padcts/ScrollAnchor.java \
  src/dev/warage/padcts/GlassSliderTrack.java \
  src/dev/warage/padcts/TabBarMotion.java \
  src/dev/warage/padcts/Spring.java \
  src/dev/warage/padcts/TabBarMath.java \
  src/dev/warage/padcts/PathDiagnosis.java \
  src/dev/warage/padcts/Diagnostics.java \
  src/dev/warage/padcts/UpdatePopup.java \
  src/dev/warage/padcts/BackgroundSettings.java \
  src/dev/warage/padcts/Lang.java \
  tests/dev/warage/padcts/PadCtsTest.java

echo "== Running JVM unit tests =="
"$JAVA" -cp build/test-classes dev.warage.padcts.PadCtsTest

echo "== Running padcts.sh tests =="
sh tests/padcts-sh-test.sh

echo "== Running CI helper tests =="
sh tests/ci-test.sh

echo "== Running setup script tests =="
sh tests/setup-scripts-test.sh

echo "== Running setup-unix flow tests (fake adb + real GitHub API fixtures) =="
sh tests/setup-unix-flow-test.sh

echo ""
echo "ALL TESTS PASSED"
