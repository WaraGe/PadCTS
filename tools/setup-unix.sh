#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# PadCTS one-click setup for macOS/Linux (ADB), 6-language output.
#
# Usage:
#   bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont]
#   (Shark-en is pinned to v2.6.1; the tablet may show a ColorOS security warning / slide verification)
#                            [--skip-kernelsu] [--skip-shizuku] [--skip-shark]
#                            [--serial ID] [--configure-assistant]
#                            [--skip-configure] [--yes] [--dry-run]
#   curl -fsSL https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-unix.sh | bash -s -- --lang ko
#
# Needs curl, unzip and python3 (to parse GitHub API responses).
# Pattern inspired by JngVedere/OPD2515_CST scripts/adb_setup.ps1 (GPL-3.0-only).
# Only installs the apps and safe, reversible ADB settings you confirm.
# Never uninstalls Breeno and never changes ColorOS system-wide optimization settings.
set -u

LANG_CODE="en"
LANG_ARG=""
INSTALL_PADFONT=0
SKIP_KERNELSU=0
SKIP_SHIZUKU=0
SKIP_SHARK=0
DRY_RUN=0
CONFIGURE_ASSISTANT=0
SKIP_CONFIGURE=0
ASSUME_YES=0
SERIAL=""

API_BASE="https://api.github.com"
GOOGLE_PKG="com.google.android.googlequicksearchbox"
BREENO_PKG="com.heytap.speechassist"
PADCTS_PKG="dev.warage.padcts"
PADFONT_PKG="dev.warage.padfont"
KERNELSU_PKG="me.weishu.kernelsu"
SHIZUKU_PKG="moe.shizuku.privileged.api"
SHARKEN_PKG="com.shark.kty"
ADB=""
DEVICE_OK=0
TMP_ROOT=""
TMP_CREATED=0
WAIT_ERR=""

OPT_ASSISTANT="SKIP"
OPT_ASSISTANT_DETAIL=""
OPT_BREENO="SKIP"
OPT_BREENO_DETAIL=""
OPT_NOTIF="SKIP"
OPT_NOTIF_DETAIL=""
PERM_HINT_SHOWN=0

msg() {
  case "${LANG_CODE:-en}:$1" in
    ko:title) printf %s 'PadCTS 원클릭 설치 (ADB)' ;;
    ko:lang_note) printf %s '출력 언어: 한국어  (--lang ko|en|zh|ja|ru|th 로 변경 가능)' ;;
    ko:dryrun_head) printf %s '드라이런: 아무것도 다운로드하거나 설치하지 않습니다.' ;;
    ko:dryrun_plan) printf %s '예정된 작업' ;;
    ko:dryrun_1) printf %s '1. adb 찾기 (없으면 ~/.local/share/PadTools/platform-tools 에 Google 공식 platform-tools 다운로드)' ;;
    ko:dryrun_2) printf %s '2. USB 디버깅이 허용된 기기 1대 연결 대기' ;;
    ko:dryrun_3) printf %s '3. Google 앱 확인 (없으면 태블릿에서 Play 스토어 자동 열기)' ;;
    ko:dryrun_4) printf %s '4. 다운로드·설치: {0}' ;;
    ko:dryrun_5) printf %s '5. 선택 사항(확인 후 적용): Google 어시스턴트 역할·화면 읽기, Breeno 비활성화, PadCTS 알림·배터리 화이트리스트' ;;
    ko:dryrun_6) printf %s '6. PASS/FAIL/SKIP/UNKNOWN 요약표 출력' ;;
    ko:step_adb) printf %s 'ADB 확인' ;;
    ko:adb_using) printf %s 'adb 사용: {0}' ;;
    ko:adb_missing) printf %s 'ADB가 없어 Google 공식 Platform Tools({0})를 내려받습니다...' ;;
    ko:adb_downloading) printf %s '다운로드: {0}' ;;
    ko:adb_extract) printf %s 'platform-tools 압축 해제: {0}' ;;
    ko:adb_download_failed) printf %s 'platform-tools를 내려받지 못했어요: {0}' ;;
    ko:adb_extract_failed) printf %s 'platform-tools 압축을 풀지 못했어요: {0}' ;;
    ko:adb_still_missing) printf %s '압축을 풀었는데도 adb를 찾지 못했어요.' ;;
    ko:step_device) printf %s '연결된 Android 기기 확인' ;;
    ko:device_waiting) printf %s '기기를 기다리는 중... 태블릿을 USB로 연결하고 USB 디버깅을 켜세요.' ;;
    ko:device_unauthorized) printf %s '기기를 찾았지만 USB 디버깅이 허용되지 않았어요. 태블릿의 [USB 디버깅을 허용하시겠습니까?] 팝업에서 [허용]을 누르세요.' ;;
    ko:device_offline) printf %s '기기가 offline 상태예요. USB 케이블을 다시 연결하거나 태블릿에서 USB 디버깅을 껐다 켜 보세요.' ;;
    ko:device_multiple) printf %s '기기가 여러 대 연결되어 있어요 ({0}). -Serial <id> 로 지정하거나 다른 기기를 분리하세요.' ;;
    ko:device_none) printf %s '120초 안에 허용된 기기를 찾지 못했어요.' ;;
    ko:device_using) printf %s '사용 기기: {0}' ;;
    ko:step_google) printf %s 'Google 앱 확인' ;;
    ko:google_missing) printf %s 'Google 앱이 설치되어 있지 않아요. 태블릿에서 Play 스토어를 엽니다...' ;;
    ko:google_prompt) printf %s '태블릿에서 Google 앱을 설치한 뒤 여기서 Enter를 누르면 다시 확인합니다.' ;;
    ko:google_retry_fail) printf %s 'Google 앱을 {0}번 확인했지만 아직 설치되어 있지 않아요.' ;;
    ko:google_enabling) printf %s 'Google 앱이 사용 중지 상태라 다시 켭니다...' ;;
    ko:google_enable_failed) printf %s 'Google 앱을 사용 설정하지 못했어요: {0}' ;;
    ko:google_ok) printf %s 'Google 앱이 설치되어 있어요.' ;;
    ko:step_download) printf %s 'GitHub에서 {0} 내려받기' ;;
    ko:downloading) printf %s '다운로드: {0}' ;;
    ko:api_failed) printf %s 'GitHub API 요청 실패 ({0}): {1}' ;;
    ko:no_apk) printf %s '{0} ({1})에서 APK 파일을 찾지 못했어요.' ;;
    ko:download_failed) printf %s '{0} 다운로드 실패: {1}' ;;
    ko:installing) printf %s '{0} 설치 중 ({1}) ...' ;;
    ko:install_ok) printf %s '{0} 설치 완료.' ;;
    ko:install_failed) printf %s '{0} 설치 실패: {1}' ;;
    ko:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): 이미 설치된 앱의 서명이 달라요. 태블릿에서 기존 앱을 삭제(adb uninstall {0})한 뒤 스크립트를 다시 실행하세요. 그 앱의 데이터는 지워집니다.' ;;
    ko:install_coloros_note) printf %s '설치 중 ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 통과해 주세요.' ;;
    ko:install_downgrade) printf %s '이미 더 높은 버전의 {0}이(가) 설치되어 있어 이번에는 설치하지 않고 건너뛰었어요. 기존에 설치된 버전을 유지합니다(필요하면 adb uninstall {1} 후 다시 실행하세요).' ;;
    ko:app_skipped) printf %s '{0} 건너뜀 (-{1}).' ;;
    ko:step_optional) printf %s '선택 ADB 설정' ;;
    ko:opt_ask_all) printf %s '안전하고 되돌리기 쉬운 ADB 설정을 지금 적용할까요? (Google 어시스턴트 역할+화면 읽기, Breeno 비활성화, PadCTS 알림·배터리 화이트리스트) [y/N]' ;;
    ko:opt_skip) printf %s '선택 ADB 설정을 건너뜁니다.' ;;
    ko:opt_skip_configure) printf %s '선택 ADB 설정을 건너뜁니다 (-SkipConfigure).' ;;
    ko:opt_ask_assistant) printf %s 'Google을 기본 어시스턴트로 지정하고 화면 읽기를 켤까요? [Y/n]' ;;
    ko:opt_assistant_done) printf %s 'Google 어시스턴트 역할과 화면 읽기를 적용했어요.' ;;
    ko:opt_assistant_fail) printf %s '어시스턴트 역할을 적용하지 못했어요: {0}' ;;
    ko:opt_ask_breeno) printf %s 'Breeno를 비활성화할까요? 하단 바 길게 누르기 감지에 필요하며, 전원 버튼 길게 누르기는 Breeno 없이도 동작해요. 삭제하지 않고 비활성화만 합니다. [y/N]' ;;
    ko:opt_breeno_done) printf %s 'Breeno를 비활성화했어요.' ;;
    ko:opt_breeno_already) printf %s 'Breeno는 이미 비활성 상태예요.' ;;
    ko:opt_breeno_absent) printf %s '이 기기에는 Breeno가 설치되어 있지 않아요.' ;;
    ko:opt_breeno_fail) printf %s 'Breeno를 비활성화하지 못했어요: {0}' ;;
    ko:opt_ask_notif) printf %s 'PadCTS 알림 권한을 허용하고 배터리 화이트리스트에 추가할까요? [Y/n]' ;;
    ko:opt_notif_done) printf %s 'POST_NOTIFICATIONS 권한을 허용하고 PadCTS를 배터리 화이트리스트에 추가했어요.' ;;
    ko:opt_notif_partial) printf %s '알림·배터리 설정을 일부만 적용했어요: {0}' ;;
    ko:opt_perm_monitor_hint) printf %s '권한이 적용되지 않았어요. 개발자 옵션에서 '\''권한 모니터링 사용 안 함'\''(글로벌롬 ColorOS 16+: '\''Disable system optimization'\'', 영문 UI에서만 보일 수 있음)을 켜고 다시 실행하세요.' ;;
    ko:opt_note_system) printf %s '참고: 이 스크립트는 ColorOS 시스템 전역 최적화 설정은 바꾸지 않아요. 백그라운드에서 감시가 멈추면 태블릿에서 PadCTS의 배터리 최적화·자동 실행을 확인하세요.' ;;
    ko:step_summary) printf %s '설치 요약' ;;
    ko:col_item) printf %s '항목' ;;
    ko:col_status) printf %s '상태' ;;
    ko:col_detail) printf %s '내용' ;;
    ko:item_adb) printf %s 'ADB' ;;
    ko:item_device) printf %s '기기 연결' ;;
    ko:item_google) printf %s 'Google 앱' ;;
    ko:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    ko:item_shizuku) printf %s 'Shizuku' ;;
    ko:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    ko:item_padcts) printf %s 'PadCTS' ;;
    ko:item_assistant) printf %s 'Google 어시스턴트 역할' ;;
    ko:item_breeno) printf %s 'Breeno 비활성화' ;;
    ko:item_notif) printf %s '알림 / 배터리' ;;
    ko:detail_ok) printf %s '정상' ;;
    ko:detail_skipped_flag) printf %s '건너뜀 (-{0})' ;;
    ko:detail_skipped_configure) printf %s '건너뜀 (-SkipConfigure)' ;;
    ko:detail_not_installed) printf %s '설치 안 됨' ;;
    ko:detail_version) printf %s '버전 {0}' ;;
    ko:detail_wrong_version) printf %s '설치됨 {0}, 필요 {1}' ;;
    ko:detail_disabled) printf %s '비활성' ;;
    ko:detail_breeno_disabled) printf %s '비활성' ;;
    ko:detail_breeno_enabled) printf %s '활성 (비활성 아님)' ;;
    ko:detail_breeno_absent) printf %s '설치 안 됨' ;;
    ko:detail_assistant_google) printf %s 'Google' ;;
    ko:detail_assistant_other) printf %s '다른 앱: {0}' ;;
    ko:detail_notif_ok) printf %s '권한 허용 + 화이트리스트' ;;
    ko:detail_notif_partial) printf %s '일부만 적용 ({0})' ;;
    ko:detail_unknown) printf %s '확인 실패' ;;
    ko:detail_declined) printf %s '사용자가 건너뜀' ;;
    ko:detail_device_ok) printf %s '허용됨' ;;
    ko:detail_google_ok) printf %s '설치됨' ;;
    ko:detail_google_disabled) printf %s '사용 중지됨' ;;
    ko:count_line) printf %s '자동 점검: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    ko:all_ok) printf %s '자동 점검을 모두 통과했어요.' ;;
    ko:some_attention) printf %s '태블릿에서 손봐야 할 항목이 있어요 (위의 FAIL/UNKNOWN 참고).' ;;
    ko:final_title) printf %s 'PC 작업은 끝났어요. 이제 태블릿에서 직접 해 주세요:' ;;
    ko:final_1) printf %s '1. [USB 디버깅을 허용하시겠습니까?] 팝업이 뜨면 [허용]을 누르세요.' ;;
    ko:final_2) printf %s '2. Shizuku를 열어 시작하세요 (무선 디버깅 또는 USB 연결).' ;;
    ko:final_3) printf %s '3. Shark-en을 열어 Shizuku 연결(authorized)을 확인하고, Root manager를 KernelSU로 고른 뒤 [One-click root]를 누르세요.' ;;
    ko:final_4) printf %s '4. 루팅에 실패하면 같은 부팅에서 연타하지 말고, 재부팅 후 한 번만 다시 시도하세요.' ;;
    ko:final_5) printf %s '5. KernelSU 매니저 → [슈퍼유저] 탭 → PadCTS 허용.' ;;
    ko:final_6) printf %s '6. PadCTS 열기 → SETUP: Google 어시스턴트 지정·화면 읽기 켜기 → TRIGGERS에서 테스트.' ;;
    ko:final_note) printf %s 'KernelSU는 v3.3.1을 유지하세요(v3.3.2 이상 업데이트 금지). Zygisk Next · Vector · Ember는 필요 없어요.' ;;
    ko:fatal_error) printf %s '중단됨: {0}' ;;
    ko:temp_cleanup) printf %s '임시 폴더를 정리했어요: {0}' ;;
    ko:adb_platform_unsupported) printf %s '이 스크립트는 Linux와 macOS용이에요. Windows에서는 tools/setup-windows.ps1을 쓰세요.' ;;
    ko:adb_need_tools) printf %s 'platform-tools를 받고 GitHub API를 읽으려면 curl, unzip, python3가 필요해요.' ;;
    ko:usage) printf %s '사용법: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    ko:step_summary_unix) printf %s '설치 요약' ;;
    ko:install_help) printf %s '태블릿을 USB로 연결하고 USB 디버깅을 켠 뒤 실행하세요.' ;;
    en:title) printf %s 'PadCTS one-click setup (ADB)' ;;
    en:lang_note) printf %s 'Output language: English  (change with --lang ko|en|zh|ja|ru|th)' ;;
    en:dryrun_head) printf %s 'Dry run: nothing will be downloaded or installed.' ;;
    en:dryrun_plan) printf %s 'Planned actions' ;;
    en:dryrun_1) printf %s '1. Find adb (or download official Google platform-tools into ~/.local/share/PadTools/platform-tools)' ;;
    en:dryrun_2) printf %s '2. Wait for one authorized USB-debugging device' ;;
    en:dryrun_3) printf %s '3. Check the Google app (opens the Play Store on the tablet if missing)' ;;
    en:dryrun_4) printf %s '4. Download and install: {0}' ;;
    en:dryrun_5) printf %s '5. Optional (with your confirmation): Google assistant role + screen reading, Breeno disable, PadCTS notification/battery whitelist' ;;
    en:dryrun_6) printf %s '6. Print a PASS/FAIL/SKIP/UNKNOWN summary table' ;;
    en:step_adb) printf %s 'Locating ADB' ;;
    en:adb_using) printf %s 'Using adb: {0}' ;;
    en:adb_missing) printf %s 'ADB not found. Downloading the official Google Platform Tools ({0})...' ;;
    en:adb_downloading) printf %s 'Downloading {0}' ;;
    en:adb_extract) printf %s 'Extracting platform-tools to {0}' ;;
    en:adb_download_failed) printf %s 'Could not download platform-tools: {0}' ;;
    en:adb_extract_failed) printf %s 'Could not extract platform-tools: {0}' ;;
    en:adb_still_missing) printf %s 'adb was not found after extracting the archive.' ;;
    en:step_device) printf %s 'Checking the connected Android device' ;;
    en:device_waiting) printf %s 'Waiting for a device... connect the tablet by USB and turn on USB debugging.' ;;
    en:device_unauthorized) printf %s 'Device found, but USB debugging is not authorized. On the tablet tap [Allow] on the [Allow USB debugging?] popup.' ;;
    en:device_offline) printf %s 'A device is offline. Reconnect the USB cable or toggle USB debugging on the tablet.' ;;
    en:device_multiple) printf %s 'Multiple devices connected ({0}). Re-run with -Serial <id> or disconnect the others.' ;;
    en:device_none) printf %s 'No authorized device found within 120 seconds.' ;;
    en:device_using) printf %s 'Using device: {0}' ;;
    en:step_google) printf %s 'Checking the Google app' ;;
    en:google_missing) printf %s 'The Google app is not installed. Opening the Play Store on the tablet...' ;;
    en:google_prompt) printf %s 'Install the Google app on the tablet, then press Enter here to check again.' ;;
    en:google_retry_fail) printf %s 'The Google app is still not installed after {0} checks.' ;;
    en:google_enabling) printf %s 'The Google app is disabled. Enabling it...' ;;
    en:google_enable_failed) printf %s 'Could not enable the Google app: {0}' ;;
    en:google_ok) printf %s 'The Google app is installed.' ;;
    en:step_download) printf %s 'Downloading {0} from GitHub' ;;
    en:downloading) printf %s 'Downloading {0} ...' ;;
    en:api_failed) printf %s 'GitHub API request failed for {0}: {1}' ;;
    en:no_apk) printf %s 'No APK asset found for {0} ({1}).' ;;
    en:download_failed) printf %s 'Download failed for {0}: {1}' ;;
    en:installing) printf %s 'Installing {0} ({1}) ...' ;;
    en:install_ok) printf %s 'Installed {0}.' ;;
    en:install_failed) printf %s 'Install failed for {0}: {1}' ;;
    en:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): the installed app has a different signature. Uninstall it (adb uninstall {0}) and run the script again. Its data will be removed.' ;;
    en:install_coloros_note) printf %s 'If a ColorOS security warning or slide verification appears on the tablet screen during install, pass it on the screen.' ;;
    en:install_downgrade) printf %s 'A newer {0} is already installed, so this install was skipped. The existing version stays (run adb uninstall {1} first and rerun if you want v2.6.1).' ;;
    en:app_skipped) printf %s 'Skipping {0} (-{1}).' ;;
    en:step_optional) printf %s 'Optional ADB settings' ;;
    en:opt_ask_all) printf %s 'Apply optional safe ADB settings now? (Google assistant role + screen reading, Breeno disable, PadCTS notification/battery whitelist) [y/N]' ;;
    en:opt_skip) printf %s 'Skipping optional ADB settings.' ;;
    en:opt_skip_configure) printf %s 'Skipping optional ADB settings (-SkipConfigure).' ;;
    en:opt_ask_assistant) printf %s 'Set Google as the default assistant and enable screen reading? [Y/n]' ;;
    en:opt_assistant_done) printf %s 'Google assistant role and screen reading applied.' ;;
    en:opt_assistant_fail) printf %s 'Could not apply the assistant role: {0}' ;;
    en:opt_ask_breeno) printf %s 'Disable Breeno? Needed for bottom-bar long-press detection (power-button long press works without it). Breeno is only disabled, never uninstalled. [y/N]' ;;
    en:opt_breeno_done) printf %s 'Breeno disabled.' ;;
    en:opt_breeno_already) printf %s 'Breeno is already disabled.' ;;
    en:opt_breeno_absent) printf %s 'Breeno is not installed on this device.' ;;
    en:opt_breeno_fail) printf %s 'Could not disable Breeno: {0}' ;;
    en:opt_ask_notif) printf %s 'Grant PadCTS notification permission and add it to the battery whitelist? [Y/n]' ;;
    en:opt_notif_done) printf %s 'POST_NOTIFICATIONS granted and PadCTS added to the battery whitelist.' ;;
    en:opt_notif_partial) printf %s 'Applied only part of the notification/battery settings: {0}' ;;
    en:opt_perm_monitor_hint) printf %s 'A permission was not applied. In Developer options turn on '\''Disable permission monitoring'\'' (global ColorOS 16+: '\''Disable system optimization'\'', may appear only in an English UI) and run the script again.' ;;
    en:opt_note_system) printf %s 'Note: this script never changes ColorOS system-wide optimization settings. If the watcher stops in the background, check battery optimization / auto-launch for PadCTS on the tablet.' ;;
    en:step_summary) printf %s 'Setup summary' ;;
    en:col_item) printf %s 'Item' ;;
    en:col_status) printf %s 'Status' ;;
    en:col_detail) printf %s 'Detail' ;;
    en:item_adb) printf %s 'ADB' ;;
    en:item_device) printf %s 'Device connection' ;;
    en:item_google) printf %s 'Google app' ;;
    en:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    en:item_shizuku) printf %s 'Shizuku' ;;
    en:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    en:item_padcts) printf %s 'PadCTS' ;;
    en:item_assistant) printf %s 'Google assistant role' ;;
    en:item_breeno) printf %s 'Breeno disabled' ;;
    en:item_notif) printf %s 'Notifications / battery' ;;
    en:detail_ok) printf %s 'OK' ;;
    en:detail_skipped_flag) printf %s 'skipped (-{0})' ;;
    en:detail_skipped_configure) printf %s 'skipped (-SkipConfigure)' ;;
    en:detail_not_installed) printf %s 'not installed' ;;
    en:detail_version) printf %s 'version {0}' ;;
    en:detail_wrong_version) printf %s 'installed {0}, expected {1}' ;;
    en:detail_disabled) printf %s 'disabled' ;;
    en:detail_breeno_disabled) printf %s 'disabled' ;;
    en:detail_breeno_enabled) printf %s 'enabled' ;;
    en:detail_breeno_absent) printf %s 'not installed' ;;
    en:detail_assistant_google) printf %s 'Google' ;;
    en:detail_assistant_other) printf %s 'other: {0}' ;;
    en:detail_notif_ok) printf %s 'granted + whitelisted' ;;
    en:detail_notif_partial) printf %s 'partial ({0})' ;;
    en:detail_unknown) printf %s 'check failed' ;;
    en:detail_declined) printf %s 'declined' ;;
    en:detail_device_ok) printf %s 'authorized' ;;
    en:detail_google_ok) printf %s 'installed' ;;
    en:detail_google_disabled) printf %s 'disabled' ;;
    en:count_line) printf %s 'Automated checks: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    en:all_ok) printf %s 'All automated checks passed.' ;;
    en:some_attention) printf %s 'Some items need attention on the tablet (see FAIL/UNKNOWN above).' ;;
    en:final_title) printf %s 'Done with the PC part. Finish these steps ON THE TABLET:' ;;
    en:final_1) printf %s '1. If the [Allow USB debugging?] popup appears, tap [Allow].' ;;
    en:final_2) printf %s '2. Open Shizuku and start it (Wireless debugging or the USB connection).' ;;
    en:final_3) printf %s '3. Open Shark-en, confirm Shizuku shows authorized, choose KernelSU as Root manager and tap [One-click root].' ;;
    en:final_4) printf %s '4. If rooting fails, do not tap repeatedly in the same boot: restart the tablet and try once more.' ;;
    en:final_5) printf %s '5. KernelSU manager -> [Superuser] tab -> allow PadCTS.' ;;
    en:final_6) printf %s '6. Open PadCTS -> SETUP: set Google assistant, turn on screen reading, then test in TRIGGERS.' ;;
    en:final_note) printf %s 'Keep KernelSU v3.3.1 (do not update to v3.3.2+). Zygisk Next / Vector / Ember are NOT needed.' ;;
    en:fatal_error) printf %s 'Stopped: {0}' ;;
    en:temp_cleanup) printf %s 'Removed temporary folder {0}' ;;
    en:adb_platform_unsupported) printf %s 'This script supports Linux and macOS only. On Windows use tools/setup-windows.ps1.' ;;
    en:adb_need_tools) printf %s 'curl, unzip and python3 are required to download platform-tools and read the GitHub API.' ;;
    en:usage) printf %s 'Usage: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    en:step_summary_unix) printf %s 'Setup summary' ;;
    en:install_help) printf %s 'Connect the tablet by USB and turn on USB debugging before running this.' ;;
    zh:title) printf %s 'PadCTS 一键安装（ADB）' ;;
    zh:lang_note) printf %s '输出语言：中文（可用 --lang ko|en|zh|ja|ru|th 更改）' ;;
    zh:dryrun_head) printf %s '试运行：不会下载或安装任何内容。' ;;
    zh:dryrun_plan) printf %s '计划执行的操作' ;;
    zh:dryrun_1) printf %s '1. 查找 adb（如缺失则下载 Google 官方 platform-tools 到 ~/.local/share/PadTools/platform-tools）' ;;
    zh:dryrun_2) printf %s '2. 等待一台已授权 USB 调试的设备连接' ;;
    zh:dryrun_3) printf %s '3. 检查 Google 应用（缺失时在平板上打开 Play 商店）' ;;
    zh:dryrun_4) printf %s '4. 下载并安装：{0}' ;;
    zh:dryrun_5) printf %s '5. 可选项（经确认后应用）：Google 助理角色 + 屏幕读取、停用 Breeno、PadCTS 通知/电池白名单' ;;
    zh:dryrun_6) printf %s '6. 输出 PASS/FAIL/SKIP/UNKNOWN 汇总表' ;;
    zh:step_adb) printf %s '查找 ADB' ;;
    zh:adb_using) printf %s '使用 adb：{0}' ;;
    zh:adb_missing) printf %s '未找到 ADB，正在下载 Google 官方 Platform Tools（{0}）...' ;;
    zh:adb_downloading) printf %s '正在下载：{0}' ;;
    zh:adb_extract) printf %s '正在解压 platform-tools 到 {0}' ;;
    zh:adb_download_failed) printf %s '无法下载 platform-tools：{0}' ;;
    zh:adb_extract_failed) printf %s '无法解压 platform-tools：{0}' ;;
    zh:adb_still_missing) printf %s '解压后仍未找到 adb。' ;;
    zh:step_device) printf %s '检查已连接的 Android 设备' ;;
    zh:device_waiting) printf %s '正在等待设备...请用 USB 连接平板并开启 USB 调试。' ;;
    zh:device_unauthorized) printf %s '已找到设备，但 USB 调试尚未授权。请在平板上的[允许 USB 调试吗？]弹窗中点按[允许]。' ;;
    zh:device_offline) printf %s '设备处于 offline 状态。请重新连接 USB 数据线，或在平板上关闭再打开 USB 调试。' ;;
    zh:device_multiple) printf %s '连接了多台设备（{0}）。请用 -Serial <id> 指定，或断开其他设备。' ;;
    zh:device_none) printf %s '120 秒内未找到已授权的设备。' ;;
    zh:device_using) printf %s '使用设备：{0}' ;;
    zh:step_google) printf %s '检查 Google 应用' ;;
    zh:google_missing) printf %s '未安装 Google 应用。正在平板上打开 Play 商店...' ;;
    zh:google_prompt) printf %s '请在平板上安装 Google 应用，然后在此按 Enter 重新检查。' ;;
    zh:google_retry_fail) printf %s '检查了 {0} 次，Google 应用仍未安装。' ;;
    zh:google_enabling) printf %s 'Google 应用已停用，正在重新启用...' ;;
    zh:google_enable_failed) printf %s '无法启用 Google 应用：{0}' ;;
    zh:google_ok) printf %s 'Google 应用已安装。' ;;
    zh:step_download) printf %s '从 GitHub 下载 {0}' ;;
    zh:downloading) printf %s '正在下载：{0}' ;;
    zh:api_failed) printf %s 'GitHub API 请求失败（{0}）：{1}' ;;
    zh:no_apk) printf %s '{0}（{1}）中未找到 APK 文件。' ;;
    zh:download_failed) printf %s '{0} 下载失败：{1}' ;;
    zh:installing) printf %s '正在安装 {0}（{1}）...' ;;
    zh:install_ok) printf %s '{0} 安装完成。' ;;
    zh:install_failed) printf %s '{0} 安装失败：{1}' ;;
    zh:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE（{0}）：已安装的应用签名不同。请在平板上卸载旧应用（adb uninstall {0}）后再次运行脚本。该应用的数据会被清除。' ;;
    zh:install_coloros_note) printf %s '安装过程中平板屏幕出现 ColorOS 安全警告或滑动验证时，请在屏幕上直接通过。' ;;
    zh:install_downgrade) printf %s '平板上已安装更高版本的 {0}，因此跳过本次安装，保留现有版本（如需 v2.6.1，请先 adb uninstall {1} 后重新运行）。' ;;
    zh:app_skipped) printf %s '跳过 {0}（-{1}）。' ;;
    zh:step_optional) printf %s '可选的 ADB 设置' ;;
    zh:opt_ask_all) printf %s '现在应用可选的安全 ADB 设置吗？（Google 助理角色 + 屏幕读取、停用 Breeno、PadCTS 通知/电池白名单）[y/N]' ;;
    zh:opt_skip) printf %s '跳过可选的 ADB 设置。' ;;
    zh:opt_skip_configure) printf %s '跳过可选的 ADB 设置（-SkipConfigure）。' ;;
    zh:opt_ask_assistant) printf %s '把 Google 设为默认助理并开启屏幕读取吗？[Y/n]' ;;
    zh:opt_assistant_done) printf %s '已应用 Google 助理角色和屏幕读取。' ;;
    zh:opt_assistant_fail) printf %s '无法应用助理角色：{0}' ;;
    zh:opt_ask_breeno) printf %s '停用 Breeno 吗？长按底部导航栏检测需要它（长按电源键无需 Breeno 也能工作）。只会停用，不会卸载。[y/N]' ;;
    zh:opt_breeno_done) printf %s '已停用 Breeno。' ;;
    zh:opt_breeno_already) printf %s 'Breeno 已处于停用状态。' ;;
    zh:opt_breeno_absent) printf %s '此设备未安装 Breeno。' ;;
    zh:opt_breeno_fail) printf %s '无法停用 Breeno：{0}' ;;
    zh:opt_ask_notif) printf %s '授予 PadCTS 通知权限并加入电池白名单吗？[Y/n]' ;;
    zh:opt_notif_done) printf %s '已授予 POST_NOTIFICATIONS 并将 PadCTS 加入电池白名单。' ;;
    zh:opt_notif_partial) printf %s '仅应用了部分通知/电池设置：{0}' ;;
    zh:opt_perm_monitor_hint) printf %s '权限未生效。请在开发者选项中开启「权限监控停用」（国际版 ColorOS 16+：'\''Disable system optimization'\''，可能仅在英文界面显示），然后重新运行脚本。' ;;
    zh:opt_note_system) printf %s '注意：本脚本不会更改 ColorOS 系统级优化设置。若监视在后台停止，请在平板上检查 PadCTS 的电池优化/自动启动。' ;;
    zh:step_summary) printf %s '安装汇总' ;;
    zh:col_item) printf %s '项目' ;;
    zh:col_status) printf %s '状态' ;;
    zh:col_detail) printf %s '详情' ;;
    zh:item_adb) printf %s 'ADB' ;;
    zh:item_device) printf %s '设备连接' ;;
    zh:item_google) printf %s 'Google 应用' ;;
    zh:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    zh:item_shizuku) printf %s 'Shizuku' ;;
    zh:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    zh:item_padcts) printf %s 'PadCTS' ;;
    zh:item_assistant) printf %s 'Google 助理角色' ;;
    zh:item_breeno) printf %s 'Breeno 已停用' ;;
    zh:item_notif) printf %s '通知 / 电池' ;;
    zh:detail_ok) printf %s '正常' ;;
    zh:detail_skipped_flag) printf %s '已跳过（-{0}）' ;;
    zh:detail_skipped_configure) printf %s '已跳过（-SkipConfigure）' ;;
    zh:detail_not_installed) printf %s '未安装' ;;
    zh:detail_version) printf %s '版本 {0}' ;;
    zh:detail_wrong_version) printf %s '已安装 {0}，需要 {1}' ;;
    zh:detail_disabled) printf %s '已停用' ;;
    zh:detail_breeno_disabled) printf %s '已停用' ;;
    zh:detail_breeno_enabled) printf %s '已启用' ;;
    zh:detail_breeno_absent) printf %s '未安装' ;;
    zh:detail_assistant_google) printf %s 'Google' ;;
    zh:detail_assistant_other) printf %s '其他应用：{0}' ;;
    zh:detail_notif_ok) printf %s '已授权 + 已加入白名单' ;;
    zh:detail_notif_partial) printf %s '部分应用（{0}）' ;;
    zh:detail_unknown) printf %s '检查失败' ;;
    zh:detail_declined) printf %s '用户已跳过' ;;
    zh:detail_device_ok) printf %s '已授权' ;;
    zh:detail_google_ok) printf %s '已安装' ;;
    zh:detail_google_disabled) printf %s '已停用' ;;
    zh:count_line) printf %s '自动检查：PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    zh:all_ok) printf %s '所有自动检查均已通过。' ;;
    zh:some_attention) printf %s '有些项目需要在平板上处理（见上方 FAIL/UNKNOWN）。' ;;
    zh:final_title) printf %s 'PC 部分已完成。请在平板上完成以下步骤：' ;;
    zh:final_1) printf %s '1. 若出现[允许 USB 调试吗？]弹窗，请点按[允许]。' ;;
    zh:final_2) printf %s '2. 打开 Shizuku 并启动（无线调试或 USB 连接）。' ;;
    zh:final_3) printf %s '3. 打开 Shark-en，确认 Shizuku 连接（authorized），把 Root manager 选为 KernelSU 并点按 [One-click root]。' ;;
    zh:final_4) printf %s '4. 若 root 失败，不要在同一次启动中反复点按，重启后只再试一次。' ;;
    zh:final_5) printf %s '5. KernelSU 管理器 → [超级用户] 选项卡 → 允许 PadCTS。' ;;
    zh:final_6) printf %s '6. 打开 PadCTS → SETUP：设置 Google 助理、开启屏幕读取，然后在 TRIGGERS 中测试。' ;;
    zh:final_note) printf %s '请保持 KernelSU v3.3.1（不要更新到 v3.3.2 以上）。不需要 Zygisk Next / Vector / Ember。' ;;
    zh:fatal_error) printf %s '已停止：{0}' ;;
    zh:temp_cleanup) printf %s '已清理临时文件夹：{0}' ;;
    zh:adb_platform_unsupported) printf %s '本脚本仅支持 Linux 和 macOS。Windows 请使用 tools/setup-windows.ps1。' ;;
    zh:adb_need_tools) printf %s '下载 platform-tools 并读取 GitHub API 需要 curl、unzip 和 python3。' ;;
    zh:usage) printf %s '用法：bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    zh:step_summary_unix) printf %s '安装汇总' ;;
    zh:install_help) printf %s '请先用 USB 连接平板并打开 USB 调试后再运行。' ;;
    ja:title) printf %s 'PadCTS ワンクリック導入 (ADB)' ;;
    ja:lang_note) printf %s '出力言語: 日本語（--lang ko|en|zh|ja|ru|th で変更できます）' ;;
    ja:dryrun_head) printf %s 'ドライラン: 何もダウンロード・インストールしません。' ;;
    ja:dryrun_plan) printf %s '予定される処理' ;;
    ja:dryrun_1) printf %s '1. adb を探す（なければ ~/.local/share/PadTools/platform-tools に Google 公式 platform-tools をダウンロード）' ;;
    ja:dryrun_2) printf %s '2. USB デバッグが許可された端末1台の接続を待つ' ;;
    ja:dryrun_3) printf %s '3. Google アプリを確認（なければタブレットで Play ストアを自動で開く）' ;;
    ja:dryrun_4) printf %s '4. ダウンロード・インストール: {0}' ;;
    ja:dryrun_5) printf %s '5. 任意（確認後に適用）: Google アシスタントの役割 + 画面読み取り、Breeno 無効化、PadCTS の通知・バッテリー許可リスト' ;;
    ja:dryrun_6) printf %s '6. PASS/FAIL/SKIP/UNKNOWN のサマリー表を表示' ;;
    ja:step_adb) printf %s 'ADB の確認' ;;
    ja:adb_using) printf %s '使用する adb: {0}' ;;
    ja:adb_missing) printf %s 'ADB が見つからないため、Google 公式 Platform Tools（{0}）をダウンロードします...' ;;
    ja:adb_downloading) printf %s 'ダウンロード中: {0}' ;;
    ja:adb_extract) printf %s 'platform-tools を展開: {0}' ;;
    ja:adb_download_failed) printf %s 'platform-tools をダウンロードできませんでした: {0}' ;;
    ja:adb_extract_failed) printf %s 'platform-tools を展開できませんでした: {0}' ;;
    ja:adb_still_missing) printf %s '展開後も adb が見つかりませんでした。' ;;
    ja:step_device) printf %s '接続された Android 端末の確認' ;;
    ja:device_waiting) printf %s '端末を待っています... タブレットを USB でつなぎ USB デバッグをオンにしてください。' ;;
    ja:device_unauthorized) printf %s '端末は見つかりましたが USB デバッグが許可されていません。タブレットの [USB デバッグを許可しますか？] ポップアップで [許可] を押してください。' ;;
    ja:device_offline) printf %s '端末が offline 状態です。USB ケーブルを差し直すか、タブレットで USB デバッグを入れ直してください。' ;;
    ja:device_multiple) printf %s '複数の端末が接続されています ({0})。-Serial <id> で指定するか、他の端末を外してください。' ;;
    ja:device_none) printf %s '120 秒以内に許可された端末が見つかりませんでした。' ;;
    ja:device_using) printf %s '使用する端末: {0}' ;;
    ja:step_google) printf %s 'Google アプリの確認' ;;
    ja:google_missing) printf %s 'Google アプリがインストールされていません。タブレットで Play ストアを開きます...' ;;
    ja:google_prompt) printf %s 'タブレットで Google アプリをインストールしてから、ここで Enter を押すと再確認します。' ;;
    ja:google_retry_fail) printf %s '{0} 回確認しましたが、Google アプリはまだインストールされていません。' ;;
    ja:google_enabling) printf %s 'Google アプリが無効になっているので有効にします...' ;;
    ja:google_enable_failed) printf %s 'Google アプリを有効にできませんでした: {0}' ;;
    ja:google_ok) printf %s 'Google アプリがインストールされています。' ;;
    ja:step_download) printf %s 'GitHub から {0} をダウンロード' ;;
    ja:downloading) printf %s 'ダウンロード中: {0}' ;;
    ja:api_failed) printf %s 'GitHub API リクエスト失敗 ({0}): {1}' ;;
    ja:no_apk) printf %s '{0} ({1}) に APK アセットが見つかりません。' ;;
    ja:download_failed) printf %s '{0} のダウンロードに失敗: {1}' ;;
    ja:installing) printf %s '{0} をインストール中 ({1}) ...' ;;
    ja:install_ok) printf %s '{0} をインストールしました。' ;;
    ja:install_failed) printf %s '{0} のインストールに失敗: {1}' ;;
    ja:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): 既存アプリの署名が異なります。タブレットで既存アプリをアンインストール (adb uninstall {0}) してから再実行してください。そのアプリのデータは消えます。' ;;
    ja:install_coloros_note) printf %s 'インストール中にタブレット画面へ ColorOS のセキュリティ警告やスライド認証が出たら、画面でそのまま通してください。' ;;
    ja:install_downgrade) printf %s 'より新しい {0} がすでにインストールされているため、今回はインストールせずスキップしました。既存のバージョンをそのまま使います（v2.6.1 にするには先に adb uninstall {1} してから再実行してください）。' ;;
    ja:app_skipped) printf %s '{0} をスキップ (-{1})。' ;;
    ja:step_optional) printf %s '任意の ADB 設定' ;;
    ja:opt_ask_all) printf %s '安全で元に戻しやすい ADB 設定を今適用しますか？ (Google アシスタントの役割 + 画面読み取り、Breeno 無効化、PadCTS の通知・バッテリー許可リスト) [y/N]' ;;
    ja:opt_skip) printf %s '任意の ADB 設定をスキップします。' ;;
    ja:opt_skip_configure) printf %s '任意の ADB 設定をスキップします (-SkipConfigure)。' ;;
    ja:opt_ask_assistant) printf %s 'Google をデフォルトのアシスタントに設定し、画面読み取りをオンにしますか？ [Y/n]' ;;
    ja:opt_assistant_done) printf %s 'Google アシスタントの役割と画面読み取りを適用しました。' ;;
    ja:opt_assistant_fail) printf %s 'アシスタントの役割を適用できませんでした: {0}' ;;
    ja:opt_ask_breeno) printf %s 'Breeno を無効にしますか？下部バー長押しの検知に必要です（電源ボタン長押しは Breeno なしでも動きます）。削除せず無効にするだけです。 [y/N]' ;;
    ja:opt_breeno_done) printf %s 'Breeno を無効にしました。' ;;
    ja:opt_breeno_already) printf %s 'Breeno はすでに無効です。' ;;
    ja:opt_breeno_absent) printf %s 'この端末には Breeno がインストールされていません。' ;;
    ja:opt_breeno_fail) printf %s 'Breeno を無効にできませんでした: {0}' ;;
    ja:opt_ask_notif) printf %s 'PadCTS の通知権限を許可し、バッテリー許可リストに追加しますか？ [Y/n]' ;;
    ja:opt_notif_done) printf %s 'POST_NOTIFICATIONS を許可し、PadCTS をバッテリー許可リストに追加しました。' ;;
    ja:opt_notif_partial) printf %s '通知・バッテリー設定の一部だけ適用しました: {0}' ;;
    ja:opt_perm_monitor_hint) printf %s '権限が適用されませんでした。開発者向けオプションで「権限モニタリングを使用しない」(グローバル版 ColorOS 16+：'\''Disable system optimization'\''、英語 UI でのみ表示される場合があります)をオンにして、もう一度実行してください。' ;;
    ja:opt_note_system) printf %s '注意: このスクリプトは ColorOS のシステム全体の最適化設定は変更しません。バックグラウンドで監視が止まる場合は、タブレットで PadCTS のバッテリー最適化・自動起動を確認してください。' ;;
    ja:step_summary) printf %s 'セットアップ結果' ;;
    ja:col_item) printf %s '項目' ;;
    ja:col_status) printf %s '状態' ;;
    ja:col_detail) printf %s '詳細' ;;
    ja:item_adb) printf %s 'ADB' ;;
    ja:item_device) printf %s '端末接続' ;;
    ja:item_google) printf %s 'Google アプリ' ;;
    ja:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    ja:item_shizuku) printf %s 'Shizuku' ;;
    ja:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    ja:item_padcts) printf %s 'PadCTS' ;;
    ja:item_assistant) printf %s 'Google アシスタントの役割' ;;
    ja:item_breeno) printf %s 'Breeno 無効化' ;;
    ja:item_notif) printf %s '通知 / バッテリー' ;;
    ja:detail_ok) printf %s 'OK' ;;
    ja:detail_skipped_flag) printf %s 'スキップ (-{0})' ;;
    ja:detail_skipped_configure) printf %s 'スキップ (-SkipConfigure)' ;;
    ja:detail_not_installed) printf %s '未インストール' ;;
    ja:detail_version) printf %s 'バージョン {0}' ;;
    ja:detail_wrong_version) printf %s 'インストール済み {0}、必要 {1}' ;;
    ja:detail_disabled) printf %s '無効' ;;
    ja:detail_breeno_disabled) printf %s '無効' ;;
    ja:detail_breeno_enabled) printf %s '有効' ;;
    ja:detail_breeno_absent) printf %s '未インストール' ;;
    ja:detail_assistant_google) printf %s 'Google' ;;
    ja:detail_assistant_other) printf %s '他のアプリ: {0}' ;;
    ja:detail_notif_ok) printf %s '許可済み + 許可リスト' ;;
    ja:detail_notif_partial) printf %s '一部のみ ({0})' ;;
    ja:detail_unknown) printf %s '確認失敗' ;;
    ja:detail_declined) printf %s 'ユーザーがスキップ' ;;
    ja:detail_device_ok) printf %s '許可済み' ;;
    ja:detail_google_ok) printf %s 'インストール済み' ;;
    ja:detail_google_disabled) printf %s '無効' ;;
    ja:count_line) printf %s '自動チェック: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    ja:all_ok) printf %s '自動チェックはすべて合格です。' ;;
    ja:some_attention) printf %s 'タブレットで対応が必要な項目があります（上の FAIL/UNKNOWN を参照）。' ;;
    ja:final_title) printf %s 'PC 側は完了です。ここからはタブレットで行ってください:' ;;
    ja:final_1) printf %s '1. [USB デバッグを許可しますか？] のポップアップが出たら [許可] を押します。' ;;
    ja:final_2) printf %s '2. Shizuku を開いて開始します（ワイヤレスデバッグまたは USB 接続）。' ;;
    ja:final_3) printf %s '3. Shark-en を開いて Shizuku 接続（authorized）を確認し、Root manager を KernelSU にして [One-click root] を押します。' ;;
    ja:final_4) printf %s '4. root に失敗したら同じ起動で連打せず、再起動してから一度だけやり直してください。' ;;
    ja:final_5) printf %s '5. KernelSU マネージャー → [スーパーユーザー] タブ → PadCTS を許可。' ;;
    ja:final_6) printf %s '6. PadCTS を開く → SETUP: Google アシスタント設定・画面読み取りをオン → TRIGGERS でテスト。' ;;
    ja:final_note) printf %s 'KernelSU は v3.3.1 のままにしてください（v3.3.2 以上へ更新しない）。Zygisk Next・Vector・Ember は不要です。' ;;
    ja:fatal_error) printf %s '中断しました: {0}' ;;
    ja:temp_cleanup) printf %s '一時フォルダーを削除しました: {0}' ;;
    ja:adb_platform_unsupported) printf %s 'このスクリプトは Linux と macOS 用です。Windows では tools/setup-windows.ps1 を使ってください。' ;;
    ja:adb_need_tools) printf %s 'platform-tools の取得と GitHub API の読み取りには curl・unzip・python3 が必要です。' ;;
    ja:usage) printf %s '使い方: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    ja:step_summary_unix) printf %s 'セットアップ結果' ;;
    ja:install_help) printf %s 'タブレットを USB でつなぎ USB デバッグをオンにしてから実行してください。' ;;
    ru:title) printf %s 'PadCTS: установка в один клик (ADB)' ;;
    ru:lang_note) printf %s 'Язык вывода: Русский (можно изменить через --lang ko|en|zh|ja|ru|th)' ;;
    ru:dryrun_head) printf %s 'Пробный запуск: ничего не скачивается и не устанавливается.' ;;
    ru:dryrun_plan) printf %s 'Планируемые действия' ;;
    ru:dryrun_1) printf %s '1. Найти adb (или скачать официальные platform-tools Google в ~/.local/share/PadTools/platform-tools)' ;;
    ru:dryrun_2) printf %s '2. Дождаться одного устройства с разрешённой отладкой по USB' ;;
    ru:dryrun_3) printf %s '3. Проверить приложение Google (если нет — открыть Play Store на планшете)' ;;
    ru:dryrun_4) printf %s '4. Скачать и установить: {0}' ;;
    ru:dryrun_5) printf %s '5. Необязательно (после подтверждения): роль ассистента Google + чтение экрана, отключение Breeno, уведомления/белый список батареи для PadCTS' ;;
    ru:dryrun_6) printf %s '6. Вывести сводную таблицу PASS/FAIL/SKIP/UNKNOWN' ;;
    ru:step_adb) printf %s 'Поиск ADB' ;;
    ru:adb_using) printf %s 'Используется adb: {0}' ;;
    ru:adb_missing) printf %s 'ADB не найден. Скачиваю официальные Platform Tools Google ({0})...' ;;
    ru:adb_downloading) printf %s 'Скачивание: {0}' ;;
    ru:adb_extract) printf %s 'Распаковка platform-tools в {0}' ;;
    ru:adb_download_failed) printf %s 'Не удалось скачать platform-tools: {0}' ;;
    ru:adb_extract_failed) printf %s 'Не удалось распаковать platform-tools: {0}' ;;
    ru:adb_still_missing) printf %s 'После распаковки adb не найден.' ;;
    ru:step_device) printf %s 'Проверка подключённого устройства Android' ;;
    ru:device_waiting) printf %s 'Ожидание устройства... подключите планшет по USB и включите отладку по USB.' ;;
    ru:device_unauthorized) printf %s 'Устройство найдено, но отладка по USB не разрешена. На планшете нажмите [Разрешить] в окне [Разрешить отладку по USB?].' ;;
    ru:device_offline) printf %s 'Устройство в состоянии offline. Переподключите кабель USB или выключите и снова включите отладку по USB на планшете.' ;;
    ru:device_multiple) printf %s 'Подключено несколько устройств ({0}). Укажите -Serial <id> или отключите остальные.' ;;
    ru:device_none) printf %s 'Разрешённое устройство не найдено за 120 секунд.' ;;
    ru:device_using) printf %s 'Используемое устройство: {0}' ;;
    ru:step_google) printf %s 'Проверка приложения Google' ;;
    ru:google_missing) printf %s 'Приложение Google не установлено. Открываю Play Store на планшете...' ;;
    ru:google_prompt) printf %s 'Установите приложение Google на планшете, затем нажмите Enter здесь для повторной проверки.' ;;
    ru:google_retry_fail) printf %s 'После {0} проверок приложение Google так и не установлено.' ;;
    ru:google_enabling) printf %s 'Приложение Google отключено. Включаю его...' ;;
    ru:google_enable_failed) printf %s 'Не удалось включить приложение Google: {0}' ;;
    ru:google_ok) printf %s 'Приложение Google установлено.' ;;
    ru:step_download) printf %s 'Скачивание {0} с GitHub' ;;
    ru:downloading) printf %s 'Скачивание: {0} ...' ;;
    ru:api_failed) printf %s 'Ошибка запроса к GitHub API ({0}): {1}' ;;
    ru:no_apk) printf %s 'Не найден APK-файл для {0} ({1}).' ;;
    ru:download_failed) printf %s 'Не удалось скачать {0}: {1}' ;;
    ru:installing) printf %s 'Установка {0} ({1}) ...' ;;
    ru:install_ok) printf %s '{0} установлено.' ;;
    ru:install_failed) printf %s 'Не удалось установить {0}: {1}' ;;
    ru:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): у установленного приложения другая подпись. Удалите его (adb uninstall {0}) и запустите скрипт снова. Данные приложения будут удалены.' ;;
    ru:install_coloros_note) printf %s 'Если во время установки на экране планшета появится предупреждение безопасности ColorOS или проверка слайдером, пройдите её прямо на экране.' ;;
    ru:install_downgrade) printf %s 'На планшете уже установлена более новая версия {0}, поэтому установка пропущена и текущая версия сохранена (если нужна v2.6.1 — сначала adb uninstall {1}, затем запустите скрипт снова).' ;;
    ru:app_skipped) printf %s 'Пропуск {0} (-{1}).' ;;
    ru:step_optional) printf %s 'Необязательные настройки ADB' ;;
    ru:opt_ask_all) printf %s 'Применить сейчас необязательные безопасные настройки ADB? (роль ассистента Google + чтение экрана, отключение Breeno, уведомления/белый список батареи PadCTS) [y/N]' ;;
    ru:opt_skip) printf %s 'Пропускаю необязательные настройки ADB.' ;;
    ru:opt_skip_configure) printf %s 'Пропускаю необязательные настройки ADB (-SkipConfigure).' ;;
    ru:opt_ask_assistant) printf %s 'Назначить Google ассистентом по умолчанию и включить чтение экрана? [Y/n]' ;;
    ru:opt_assistant_done) printf %s 'Роль ассистента Google и чтение экрана применены.' ;;
    ru:opt_assistant_fail) printf %s 'Не удалось применить роль ассистента: {0}' ;;
    ru:opt_ask_breeno) printf %s 'Отключить Breeno? Нужно для обнаружения долгого нажатия нижней панели (долгое нажатие кнопки питания работает и без него). Breeno только отключается, не удаляется. [y/N]' ;;
    ru:opt_breeno_done) printf %s 'Breeno отключён.' ;;
    ru:opt_breeno_already) printf %s 'Breeno уже отключён.' ;;
    ru:opt_breeno_absent) printf %s 'Breeno не установлен на этом устройстве.' ;;
    ru:opt_breeno_fail) printf %s 'Не удалось отключить Breeno: {0}' ;;
    ru:opt_ask_notif) printf %s 'Выдать PadCTS разрешение на уведомления и добавить в белый список батареи? [Y/n]' ;;
    ru:opt_notif_done) printf %s 'POST_NOTIFICATIONS выдано, PadCTS добавлен в белый список батареи.' ;;
    ru:opt_notif_partial) printf %s 'Применена только часть настроек уведомлений/батареи: {0}' ;;
    ru:opt_perm_monitor_hint) printf %s 'Разрешение не применено. В параметрах разработчика включите «Отключить мониторинг разрешений» (глобальная ColorOS 16+: '\''Disable system optimization'\'', может показываться только в английском интерфейсе) и запустите скрипт снова.' ;;
    ru:opt_note_system) printf %s 'Примечание: скрипт не меняет системные настройки оптимизации ColorOS. Если наблюдение останавливается в фоне, проверьте оптимизацию батареи и автозапуск PadCTS на планшете.' ;;
    ru:step_summary) printf %s 'Итоги настройки' ;;
    ru:col_item) printf %s 'Пункт' ;;
    ru:col_status) printf %s 'Статус' ;;
    ru:col_detail) printf %s 'Детали' ;;
    ru:item_adb) printf %s 'ADB' ;;
    ru:item_device) printf %s 'Подключение устройства' ;;
    ru:item_google) printf %s 'Приложение Google' ;;
    ru:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    ru:item_shizuku) printf %s 'Shizuku' ;;
    ru:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    ru:item_padcts) printf %s 'PadCTS' ;;
    ru:item_assistant) printf %s 'Роль ассистента Google' ;;
    ru:item_breeno) printf %s 'Breeno отключён' ;;
    ru:item_notif) printf %s 'Уведомления / батарея' ;;
    ru:detail_ok) printf %s 'OK' ;;
    ru:detail_skipped_flag) printf %s 'пропущено (-{0})' ;;
    ru:detail_skipped_configure) printf %s 'пропущено (-SkipConfigure)' ;;
    ru:detail_not_installed) printf %s 'не установлено' ;;
    ru:detail_version) printf %s 'версия {0}' ;;
    ru:detail_wrong_version) printf %s 'установлено {0}, нужно {1}' ;;
    ru:detail_disabled) printf %s 'отключено' ;;
    ru:detail_breeno_disabled) printf %s 'отключён' ;;
    ru:detail_breeno_enabled) printf %s 'включён' ;;
    ru:detail_breeno_absent) printf %s 'не установлено' ;;
    ru:detail_assistant_google) printf %s 'Google' ;;
    ru:detail_assistant_other) printf %s 'другое: {0}' ;;
    ru:detail_notif_ok) printf %s 'разрешено + белый список' ;;
    ru:detail_notif_partial) printf %s 'частично ({0})' ;;
    ru:detail_unknown) printf %s 'проверка не удалась' ;;
    ru:detail_declined) printf %s 'пропущено пользователем' ;;
    ru:detail_device_ok) printf %s 'разрешено' ;;
    ru:detail_google_ok) printf %s 'установлено' ;;
    ru:detail_google_disabled) printf %s 'отключено' ;;
    ru:count_line) printf %s 'Автопроверка: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    ru:all_ok) printf %s 'Все автоматические проверки пройдены.' ;;
    ru:some_attention) printf %s 'Некоторые пункты нужно поправить на планшете (см. FAIL/UNKNOWN выше).' ;;
    ru:final_title) printf %s 'С ПК всё готово. Осталось сделать на планшете:' ;;
    ru:final_1) printf %s '1. Если появится окно [Разрешить отладку по USB?], нажмите [Разрешить].' ;;
    ru:final_2) printf %s '2. Откройте Shizuku и запустите его (по беспроводной отладке или USB).' ;;
    ru:final_3) printf %s '3. Откройте Shark-en, убедитесь, что Shizuku authorized, выберите KernelSU как Root manager и нажмите [One-click root].' ;;
    ru:final_4) printf %s '4. Если root не удался, не жмите подряд в той же загрузке: перезагрузите планшет и попробуйте ещё раз один раз.' ;;
    ru:final_5) printf %s '5. Менеджер KernelSU -> вкладка [Суперпользователь] -> разрешить PadCTS.' ;;
    ru:final_6) printf %s '6. Откройте PadCTS -> SETUP: назначьте ассистента Google, включите чтение экрана, затем проверьте в TRIGGERS.' ;;
    ru:final_note) printf %s 'Оставьте KernelSU v3.3.1 (не обновляйте до v3.3.2+). Zygisk Next / Vector / Ember НЕ нужны.' ;;
    ru:fatal_error) printf %s 'Остановлено: {0}' ;;
    ru:temp_cleanup) printf %s 'Временная папка удалена: {0}' ;;
    ru:adb_platform_unsupported) printf %s 'Скрипт для Linux и macOS. В Windows используйте tools/setup-windows.ps1.' ;;
    ru:adb_need_tools) printf %s 'Для скачивания platform-tools и чтения GitHub API нужны curl, unzip и python3.' ;;
    ru:usage) printf %s 'Использование: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    ru:step_summary_unix) printf %s 'Итоги настройки' ;;
    ru:install_help) printf %s 'Подключите планшет по USB и включите отладку по USB перед запуском.' ;;
    th:title) printf %s 'ติดตั้ง PadCTS ในคลิกเดียว (ADB)' ;;
    th:lang_note) printf %s 'ภาษาที่แสดง: ไทย (เปลี่ยนได้ด้วย --lang ko|en|zh|ja|ru|th)' ;;
    th:dryrun_head) printf %s 'ทดลองรัน: จะไม่ดาวน์โหลดหรือติดตั้งอะไร' ;;
    th:dryrun_plan) printf %s 'ขั้นตอนที่จะทำ' ;;
    th:dryrun_1) printf %s '1. ค้นหา adb (หากไม่มีจะดาวน์โหลด platform-tools ทางการของ Google ไปที่ ~/.local/share/PadTools/platform-tools)' ;;
    th:dryrun_2) printf %s '2. รออุปกรณ์ที่อนุญาตการดีบัก USB หนึ่งเครื่อง' ;;
    th:dryrun_3) printf %s '3. ตรวจสอบแอป Google (หากไม่มีจะเปิด Play Store บนแท็บเล็ตให้)' ;;
    th:dryrun_4) printf %s '4. ดาวน์โหลดและติดตั้ง: {0}' ;;
    th:dryrun_5) printf %s '5. ไม่บังคับ (หลังยืนยัน): บทบาทผู้ช่วย Google + การอ่านหน้าจอ, ปิดใช้งาน Breeno, การแจ้งเตือน/ไวต์ลิสต์แบตเตอรี่ของ PadCTS' ;;
    th:dryrun_6) printf %s '6. แสดงตารางสรุป PASS/FAIL/SKIP/UNKNOWN' ;;
    th:step_adb) printf %s 'ตรวจหา ADB' ;;
    th:adb_using) printf %s 'ใช้ adb: {0}' ;;
    th:adb_missing) printf %s 'ไม่พบ ADB กำลังดาวน์โหลด Platform Tools ทางการของ Google ({0})...' ;;
    th:adb_downloading) printf %s 'กำลังดาวน์โหลด: {0}' ;;
    th:adb_extract) printf %s 'กำลังแตกไฟล์ platform-tools ไปที่ {0}' ;;
    th:adb_download_failed) printf %s 'ดาวน์โหลด platform-tools ไม่สำเร็จ: {0}' ;;
    th:adb_extract_failed) printf %s 'แตกไฟล์ platform-tools ไม่สำเร็จ: {0}' ;;
    th:adb_still_missing) printf %s 'แตกไฟล์แล้วแต่ยังไม่พบ adb' ;;
    th:step_device) printf %s 'ตรวจสอบอุปกรณ์ Android ที่เชื่อมต่อ' ;;
    th:device_waiting) printf %s 'กำลังรออุปกรณ์... เชื่อมต่อแท็บเล็ตด้วย USB และเปิดการดีบัก USB' ;;
    th:device_unauthorized) printf %s 'พบอุปกรณ์แล้วแต่ยังไม่อนุญาตการดีบัก USB ให้แตะ [อนุญาต] ในหน้าต่าง [อนุญาตการดีบัก USB?] บนแท็บเล็ต' ;;
    th:device_offline) printf %s 'อุปกรณ์อยู่ในสถานะ offline ให้เสียบสาย USB ใหม่ หรือปิด-เปิดการดีบัก USB บนแท็บเล็ต' ;;
    th:device_multiple) printf %s 'เชื่อมต่ออุปกรณ์หลายเครื่อง ({0}) กรุณาระบุ -Serial <id> หรือถอดอุปกรณ์อื่นออก' ;;
    th:device_none) printf %s 'ไม่พบอุปกรณ์ที่อนุญาตภายใน 120 วินาที' ;;
    th:device_using) printf %s 'ใช้อุปกรณ์: {0}' ;;
    th:step_google) printf %s 'ตรวจสอบแอป Google' ;;
    th:google_missing) printf %s 'ยังไม่ได้ติดตั้งแอป Google กำลังเปิด Play Store บนแท็บเล็ต...' ;;
    th:google_prompt) printf %s 'ติดตั้งแอป Google บนแท็บเล็ต แล้วกด Enter ที่นี่เพื่อตรวจสอบอีกครั้ง' ;;
    th:google_retry_fail) printf %s 'ตรวจสอบแล้ว {0} ครั้งแต่ยังไม่ได้ติดตั้งแอป Google' ;;
    th:google_enabling) printf %s 'แอป Google ถูกปิดใช้งานอยู่ กำลังเปิดใช้งานอีกครั้ง...' ;;
    th:google_enable_failed) printf %s 'เปิดใช้งานแอป Google ไม่สำเร็จ: {0}' ;;
    th:google_ok) printf %s 'ติดตั้งแอป Google แล้ว' ;;
    th:step_download) printf %s 'กำลังดาวน์โหลด {0} จาก GitHub' ;;
    th:downloading) printf %s 'กำลังดาวน์โหลด: {0}' ;;
    th:api_failed) printf %s 'คำขอ GitHub API ล้มเหลว ({0}): {1}' ;;
    th:no_apk) printf %s 'ไม่พบไฟล์ APK สำหรับ {0} ({1})' ;;
    th:download_failed) printf %s 'ดาวน์โหลด {0} ไม่สำเร็จ: {1}' ;;
    th:installing) printf %s 'กำลังติดตั้ง {0} ({1}) ...' ;;
    th:install_ok) printf %s 'ติดตั้ง {0} เสร็จแล้ว' ;;
    th:install_failed) printf %s 'ติดตั้ง {0} ไม่สำเร็จ: {1}' ;;
    th:install_incompatible) printf %s 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): แอปที่ติดตั้งอยู่มีลายเซ็นไม่ตรงกัน กรุณาถอนการติดตั้ง (adb uninstall {0}) แล้วรันสคริปต์อีกครั้ง ข้อมูลของแอปนั้นจะถูกลบ' ;;
    th:install_coloros_note) printf %s 'ระหว่างติดตั้ง หากหน้าจอแท็บเล็ตแสดงคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อน ให้กดผ่านบนหน้าจอได้เลย' ;;
    th:install_downgrade) printf %s 'มี {0} เวอร์ชันใหม่กว่าติดตั้งอยู่แล้ว จึงข้ามการติดตั้งครั้งนี้และใช้เวอร์ชันเดิมต่อ (หากต้องการ v2.6.1 ให้รัน adb uninstall {1} แล้วรันสคริปต์อีกครั้ง)' ;;
    th:app_skipped) printf %s 'ข้าม {0} (-{1})' ;;
    th:step_optional) printf %s 'การตั้งค่า ADB แบบเลือกได้' ;;
    th:opt_ask_all) printf %s 'ใช้การตั้งค่า ADB ที่ปลอดภัยและย้อนกลับได้ตอนนี้ไหม (บทบาทผู้ช่วย Google + การอ่านหน้าจอ, ปิดใช้งาน Breeno, การแจ้งเตือน/ไวต์ลิสต์แบตเตอรี่ของ PadCTS) [y/N]' ;;
    th:opt_skip) printf %s 'ข้ามการตั้งค่า ADB แบบเลือกได้' ;;
    th:opt_skip_configure) printf %s 'ข้ามการตั้งค่า ADB แบบเลือกได้ (-SkipConfigure)' ;;
    th:opt_ask_assistant) printf %s 'ตั้ง Google เป็นผู้ช่วยเริ่มต้นและเปิดการอ่านหน้าจอไหม [Y/n]' ;;
    th:opt_assistant_done) printf %s 'ตั้งบทบาทผู้ช่วย Google และการอ่านหน้าจอแล้ว' ;;
    th:opt_assistant_fail) printf %s 'ใช้บทบาทผู้ช่วยไม่สำเร็จ: {0}' ;;
    th:opt_ask_breeno) printf %s 'ปิดใช้งาน Breeno ไหม จำเป็นสำหรับการตรวจจับการกดแถบด้านล่างค้าง (การกดปุ่มเปิดปิดค้างทำงานได้โดยไม่ต้องมี Breeno) จะปิดใช้งานเท่านั้นไม่ได้ถอนการติดตั้ง [y/N]' ;;
    th:opt_breeno_done) printf %s 'ปิดใช้งาน Breeno แล้ว' ;;
    th:opt_breeno_already) printf %s 'Breeno ถูกปิดใช้งานอยู่แล้ว' ;;
    th:opt_breeno_absent) printf %s 'อุปกรณ์นี้ไม่ได้ติดตั้ง Breeno' ;;
    th:opt_breeno_fail) printf %s 'ปิดใช้งาน Breeno ไม่สำเร็จ: {0}' ;;
    th:opt_ask_notif) printf %s 'อนุญาตสิทธิ์การแจ้งเตือนของ PadCTS และเพิ่มในไวต์ลิสต์แบตเตอรี่ไหม [Y/n]' ;;
    th:opt_notif_done) printf %s 'อนุญาต POST_NOTIFICATIONS และเพิ่ม PadCTS ในไวต์ลิสต์แบตเตอรี่แล้ว' ;;
    th:opt_notif_partial) printf %s 'ใช้การตั้งค่าการแจ้งเตือน/แบตเตอรี่เพียงบางส่วน: {0}' ;;
    th:opt_perm_monitor_hint) printf %s 'สิทธิ์ไม่ถูกนำไปใช้ เปิด '\''ปิดการเฝ้าติดตามสิทธิ์'\'' ในตัวเลือกนักพัฒนา (ColorOS 16+ โกลบอล: '\''Disable system optimization'\'' อาจแสดงเฉพาะ UI ภาษาอังกฤษ) แล้วรันสคริปต์อีกครั้ง' ;;
    th:opt_note_system) printf %s 'หมายเหตุ: สคริปต์นี้ไม่เปลี่ยนการตั้งค่าการปรับแต่งระดับระบบของ ColorOS หากตัวเฝ้าดูหยุดในเบื้องหลัง ให้ตรวจสอบการปรับแบตเตอรี่/เปิดอัตโนมัติของ PadCTS บนแท็บเล็ต' ;;
    th:step_summary) printf %s 'สรุปการตั้งค่า' ;;
    th:col_item) printf %s 'รายการ' ;;
    th:col_status) printf %s 'สถานะ' ;;
    th:col_detail) printf %s 'รายละเอียด' ;;
    th:item_adb) printf %s 'ADB' ;;
    th:item_device) printf %s 'การเชื่อมต่ออุปกรณ์' ;;
    th:item_google) printf %s 'แอป Google' ;;
    th:item_kernelsu) printf %s 'KernelSU v3.3.1' ;;
    th:item_shizuku) printf %s 'Shizuku' ;;
    th:item_sharken) printf %s 'Shark-en v2.6.1' ;;
    th:item_padcts) printf %s 'PadCTS' ;;
    th:item_assistant) printf %s 'บทบาทผู้ช่วย Google' ;;
    th:item_breeno) printf %s 'ปิดใช้งาน Breeno' ;;
    th:item_notif) printf %s 'การแจ้งเตือน / แบตเตอรี่' ;;
    th:detail_ok) printf %s 'ปกติ' ;;
    th:detail_skipped_flag) printf %s 'ข้าม (-{0})' ;;
    th:detail_skipped_configure) printf %s 'ข้าม (-SkipConfigure)' ;;
    th:detail_not_installed) printf %s 'ยังไม่ได้ติดตั้ง' ;;
    th:detail_version) printf %s 'เวอร์ชัน {0}' ;;
    th:detail_wrong_version) printf %s 'ติดตั้งแล้ว {0} ต้องการ {1}' ;;
    th:detail_disabled) printf %s 'ปิดใช้งาน' ;;
    th:detail_breeno_disabled) printf %s 'ปิดใช้งาน' ;;
    th:detail_breeno_enabled) printf %s 'เปิดใช้งานอยู่' ;;
    th:detail_breeno_absent) printf %s 'ยังไม่ได้ติดตั้ง' ;;
    th:detail_assistant_google) printf %s 'Google' ;;
    th:detail_assistant_other) printf %s 'แอปอื่น: {0}' ;;
    th:detail_notif_ok) printf %s 'อนุญาตแล้ว + อยู่ในไวต์ลิสต์' ;;
    th:detail_notif_partial) printf %s 'บางส่วน ({0})' ;;
    th:detail_unknown) printf %s 'ตรวจสอบไม่สำเร็จ' ;;
    th:detail_declined) printf %s 'ผู้ใช้ข้าม' ;;
    th:detail_device_ok) printf %s 'อนุญาตแล้ว' ;;
    th:detail_google_ok) printf %s 'ติดตั้งแล้ว' ;;
    th:detail_google_disabled) printf %s 'ถูกปิดใช้งาน' ;;
    th:count_line) printf %s 'การตรวจอัตโนมัติ: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}' ;;
    th:all_ok) printf %s 'การตรวจอัตโนมัติผ่านทั้งหมด' ;;
    th:some_attention) printf %s 'มีรายการที่ต้องดูแลบนแท็บเล็ต (ดู FAIL/UNKNOWN ด้านบน)' ;;
    th:final_title) printf %s 'ส่วนของ PC เสร็จแล้ว ขั้นต่อไปทำให้เสร็จบนแท็บเล็ต:' ;;
    th:final_1) printf %s '1. หากมีหน้าต่าง [อนุญาตการดีบัก USB?] ให้แตะ [อนุญาต]' ;;
    th:final_2) printf %s '2. เปิด Shizuku แล้วเริ่มทำงาน (การดีบักไร้สายหรือการเชื่อมต่อ USB)' ;;
    th:final_3) printf %s '3. เปิด Shark-en ตรวจว่า Shizuku แสดง authorized แล้วเลือก Root manager เป็น KernelSU และแตะ [One-click root]' ;;
    th:final_4) printf %s '4. หากทำ root ไม่สำเร็จ อย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองใหม่อีกครั้งเดียว' ;;
    th:final_5) printf %s '5. ตัวจัดการ KernelSU → แท็บ [ซูเปอร์ยูสเซอร์] → อนุญาต PadCTS' ;;
    th:final_6) printf %s '6. เปิด PadCTS → SETUP: ตั้งผู้ช่วย Google เปิดการอ่านหน้าจอ แล้วทดสอบใน TRIGGERS' ;;
    th:final_note) printf %s 'ให้ใช้ KernelSU v3.3.1 ต่อไป (อย่าอัปเดตเป็น v3.3.2 ขึ้นไป) ไม่ต้องใช้ Zygisk Next / Vector / Ember' ;;
    th:fatal_error) printf %s 'หยุดแล้ว: {0}' ;;
    th:temp_cleanup) printf %s 'ลบโฟลเดอร์ชั่วคราวแล้ว: {0}' ;;
    th:adb_platform_unsupported) printf %s 'สคริปต์นี้สำหรับ Linux และ macOS เท่านั้น บน Windows ให้ใช้ tools/setup-windows.ps1' ;;
    th:adb_need_tools) printf %s 'ต้องมี curl, unzip และ python3 เพื่อดาวน์โหลด platform-tools และอ่าน GitHub API' ;;
    th:usage) printf %s 'วิธีใช้: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]' ;;
    th:step_summary_unix) printf %s 'สรุปการตั้งค่า' ;;
    th:install_help) printf %s 'เชื่อมต่อแท็บเล็ตด้วย USB และเปิดการดีบัก USB ก่อนรัน' ;;
  esac
}

fmt() {
  local key="$1"; shift
  local out i=0 a
  out=$(msg "$key")
  for a in "$@"; do
    out="${out//\{$i\}/$a}"
    i=$((i + 1))
  done
  printf '%s' "$out"
}

say() { printf '%s\n' "$1" >&2; }
step_text() { printf '\n== %s\n' "$1" >&2; }
step() { step_text "$(msg "$1")"; }
info() { printf '   %s\n' "$1" >&2; }
warn() { printf '!  %s\n' "$1" >&2; }
err() { printf 'X  %s\n' "$1" >&2; }

# Reads one line of user input. When the script itself is piped into bash
# (curl -fsSL ... | bash -s -- ...), stdin is the script text: a plain `read` would swallow
# script lines. In that case read from the terminal (/dev/tty); without a terminal return
# non-zero so the caller uses its default answer. When run as a file (bash tools/setup-unix.sh),
# stdin is the user's input as usual.
prompt_input() {
  local __line=""
  if [ -z "${BASH_SOURCE[0]:-}" ]; then
    if { IFS= read -r __line < /dev/tty; } 2>/dev/null; then printf '%s' "$__line"; return 0; fi
    return 1
  fi
  if ! IFS= read -r __line; then return 1; fi
  printf '%s' "$__line"
  return 0
}

cleanup() {
  if [ "$TMP_CREATED" -eq 1 ] && [ -n "$TMP_ROOT" ] && [ -d "$TMP_ROOT" ]; then
    rm -rf "$TMP_ROOT" 2>/dev/null || true
    info "$(fmt temp_cleanup "$TMP_ROOT")"
  fi
}
trap cleanup EXIT

resolve_lang() {
  local v base
  v=$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]' | tr '_' '-')
  base="${v%%-*}"
  case "$base" in
    ko|en|zh|ja|ru|th) printf '%s' "$base"; return 0 ;;
  esac
  return 1
}

while [ $# -gt 0 ]; do
  case "$1" in
    --lang|-l)
      if [ "$#" -lt 2 ] || [ -z "$2" ] || [ "${2#-}" != "$2" ]; then
        printf 'Missing value for %s (use --lang ko|en|zh|ja|ru|th)\n' "$1" >&2; exit 2
      fi
      LANG_ARG="$2"; shift 2 ;;
    --lang=*) LANG_ARG="${1#--lang=}"; shift ;;
    --install-padfont) INSTALL_PADFONT=1; shift ;;
    --skip-kernelsu) SKIP_KERNELSU=1; shift ;;
    --skip-shizuku) SKIP_SHIZUKU=1; shift ;;
    --skip-shark) SKIP_SHARK=1; shift ;;
    --serial)
      if [ "$#" -lt 2 ] || [ -z "$2" ] || [ "${2#-}" != "$2" ]; then
        printf 'Missing value for %s (use --serial <adb serial from "adb devices">)\n' "$1" >&2; exit 2
      fi
      SERIAL="$2"; shift 2 ;;
    --configure-assistant) CONFIGURE_ASSISTANT=1; shift ;;
    --skip-configure) SKIP_CONFIGURE=1; shift ;;
    --yes|-y) ASSUME_YES=1; shift ;;
    --dry-run) DRY_RUN=1; shift ;;
    --help|-h)
      # language is resolved below, print usage in English then exit
      printf '%s\n' "Usage: bash tools/setup-unix.sh [--lang ko|en|zh|ja|ru|th] [--install-padfont] [--skip-kernelsu] [--skip-shizuku] [--skip-shark] [--serial ID] [--configure-assistant] [--skip-configure] [--yes] [--dry-run]"
      exit 0 ;;
    *) printf 'Unknown option: %s\n' "$1" >&2; exit 2 ;;
  esac
done

if [ -n "$LANG_ARG" ]; then
  if picked=$(resolve_lang "$LANG_ARG"); then LANG_CODE="$picked"; fi
else
  auto="${LC_ALL:-${LANG:-${LANGUAGE:-}}}"
  if [ -n "$auto" ]; then
    if picked=$(resolve_lang "$auto"); then LANG_CODE="$picked"; fi
  fi
fi

find_adb() {
  if command -v adb >/dev/null 2>&1; then command -v adb; return 0; fi
  local p
  for p in "${XDG_DATA_HOME:-$HOME/.local/share}/PadTools/platform-tools/adb" \
           "$HOME/Library/Android/sdk/platform-tools/adb" \
           "/usr/local/bin/adb" "/opt/homebrew/bin/adb"; do
    if [ -x "$p" ]; then printf '%s' "$p"; return 0; fi
  done
  return 1
}

install_platform_tools() {
  local os url base zip t
  os=$(uname -s)
  case "$os" in
    Linux) url="https://dl.google.com/android/repository/platform-tools-latest-linux.zip"; os="Linux" ;;
    Darwin) url="https://dl.google.com/android/repository/platform-tools-latest-darwin.zip"; os="macOS" ;;
    *) err "$(msg adb_platform_unsupported)"; return 1 ;;
  esac
  for t in curl unzip python3; do
    if ! command -v "$t" >/dev/null 2>&1; then err "$(msg adb_need_tools)"; return 1; fi
  done
  step step_adb
  info "$(fmt adb_missing "$os")"
  base="${XDG_DATA_HOME:-$HOME/.local/share}/PadTools"
  mkdir -p "$base" "$TMP_ROOT" || return 1
  zip="$TMP_ROOT/platform-tools.zip"
  info "$(fmt adb_downloading "$url")"
  if ! curl -fL --retry 2 -o "$zip" "$url" >/dev/null 2>&1; then
    err "$(fmt adb_download_failed "curl")"; return 1
  fi
  info "$(fmt adb_extract "$base")"
  if ! unzip -q -o "$zip" -d "$base" >/dev/null 2>&1; then
    err "$(fmt adb_extract_failed "unzip")"; return 1
  fi
  ADB="$base/platform-tools/adb"
  if [ ! -x "$ADB" ]; then err "$(msg adb_still_missing)"; return 1; fi
  chmod +x "$ADB" 2>/dev/null || true
  return 0
}

adb_run() {
  if [ -n "$SERIAL" ]; then "$ADB" -s "$SERIAL" "$@"; else "$ADB" "$@"; fi
}

adb_text() {
  adb_run "$@" 2>&1 | tr -d '\r'
}

pkg_installed() {
  adb_text shell pm list packages --user 0 "$1" | grep -qx "package:$1"
}

pkg_disabled() {
  adb_text shell pm list packages -d --user 0 "$1" | grep -qx "package:$1"
}

version_name() {
  adb_text shell dumpsys package "$1" | sed -n 's/.*versionName=\([^ ]*\).*/\1/p' | head -n 1
}

wait_device() {
  local deadline warned_u warned_w warned_off out s st rest unauth offline count dev
  step step_device
  deadline=$(( $(date +%s) + 120 ))
  warned_u=0
  warned_w=0
  warned_off=0
  while [ "$(date +%s)" -lt "$deadline" ]; do
    out=$(adb_run devices 2>/dev/null | tr -d '\r') || out=""
    unauth=0
    offline=0
    dev=""
    count=0
    while IFS=$'\t' read -r s st rest; do
      [ -n "$s" ] || continue
      if [ "$st" = "device" ]; then
        count=$((count + 1))
        dev="$s"
      elif [ "$st" = "unauthorized" ]; then
        unauth=$((unauth + 1))
      elif [ "$st" = "offline" ]; then
        offline=$((offline + 1))
      fi
    done <<EOF
$out
EOF
    if [ -n "$SERIAL" ]; then
      # --serial picks one device: never fall back to a different single device, or every
      # later `adb -s <SERIAL>` call would fail.
      while IFS=$'\t' read -r s st rest; do
        if [ "$s" = "$SERIAL" ] && [ "$st" = "device" ]; then printf '%s' "$SERIAL"; return 0; fi
      done <<EOF
$out
EOF
    else
      if [ "$count" -eq 1 ]; then printf '%s' "$dev"; return 0; fi
      if [ "$count" -gt 1 ]; then
        WAIT_ERR="$(fmt device_multiple "$(printf '%s' "$out" | awk -F'\t' '$2=="device"{printf "%s ", $1}')")"
        err "$WAIT_ERR"
        return 1
      fi
    fi
    if [ "$unauth" -gt 0 ]; then
      if [ "$warned_u" -eq 0 ]; then warn "$(msg device_unauthorized)"; warned_u=1; fi
    elif [ "$offline" -gt 0 ]; then
      if [ "$warned_off" -eq 0 ]; then warn "$(msg device_offline)"; warned_off=1; fi
    elif [ "$warned_w" -eq 0 ]; then
      info "$(msg device_waiting)"; warned_w=1
    fi
    sleep 3
  done
  WAIT_ERR="$(msg device_none)"
  err "$WAIT_ERR"
  return 1
}

ensure_google() {
  local attempts
  attempts=0
  step step_google
  while ! pkg_installed "$GOOGLE_PKG"; do
    attempts=$((attempts + 1))
    if [ "$attempts" -gt 10 ]; then warn "$(fmt google_retry_fail 10)"; return 1; fi
    warn "$(msg google_missing)"
    adb_run shell am start --user 0 -a android.intent.action.VIEW -d "market://details?id=$GOOGLE_PKG" -p com.android.vending >/dev/null 2>&1 || true
    printf '%s ' "$(msg google_prompt)"
    if ! prompt_input >/dev/null; then sleep 2; fi
    sleep 1
  done
  if pkg_disabled "$GOOGLE_PKG"; then
    info "$(msg google_enabling)"
    adb_run shell pm enable --user 0 "$GOOGLE_PKG" >/dev/null 2>&1 || true
    if pkg_disabled "$GOOGLE_PKG"; then warn "$(fmt google_enable_failed "pm enable")"; fi
  fi
  info "$(msg google_ok)"
  return 0
}

api_json() {
  curl -fsSL -H "User-Agent: PadCTS-Setup-Unix" -H "Accept: application/vnd.github+json" "$1" 2>/dev/null
}

release_apk() {
  local repo="$1" tag="$2" url json
  if [ -n "$tag" ]; then
    url="$API_BASE/repos/$repo/releases/tags/$tag"
  else
    url="$API_BASE/repos/$repo/releases?per_page=10"
  fi
  if ! json=$(api_json "$url"); then return 2; fi
  printf '%s' "$json" | python3 -c '
import json, sys
try:
    data = json.load(sys.stdin)
except Exception:
    sys.exit(2)
rels = data if isinstance(data, list) else [data]

def apk_of(r):
    if not isinstance(r, dict) or r.get("draft"):
        return None
    for a in (r.get("assets") or []):
        n = str(a.get("name") or "")
        low = n.lower()
        if low.endswith(".apk") and "unsigned" not in low and a.get("browser_download_url"):
            return n, a.get("browser_download_url")
    return None

usable = [r for r in rels if apk_of(r)]
# Stable releases first, newest by published_at; prerelease-only repositories
# (WaraGe/PadCTS, WaraGe/PadFont) fall back to the newest prerelease. Otherwise the
# newest experimental prerelease (e.g. Shark-en "exp-...-preview") would be installed.
stable = sorted([r for r in usable if not r.get("prerelease")],
                key=lambda r: str(r.get("published_at") or ""), reverse=True)
pre = sorted([r for r in usable if r.get("prerelease")],
             key=lambda r: str(r.get("published_at") or ""), reverse=True)
for r in stable + pre:
    n, u = apk_of(r)
    sys.stdout.write("%s\t%s\t%s" % (r.get("tag_name") or "", n, u))
    sys.exit(0)
sys.exit(3)
'
}

install_app() {
  local label="$1" repo="$2" tag="$3" pkg="$4" meta rc tag_name name url dest out
  step_text "$(fmt step_download "$label")"
  meta=$(release_apk "$repo" "$tag")
  rc=$?
  if [ "$rc" -eq 2 ]; then err "$(fmt api_failed "$repo" "curl")"; return 1; fi
  if [ "$rc" -ne 0 ] || [ -z "$meta" ]; then
    err "$(fmt no_apk "$repo" "${tag:-latest}")"; return 1
  fi
  tag_name=$(printf '%s' "$meta" | cut -f1)
  name=$(printf '%s' "$meta" | cut -f2)
  url=$(printf '%s' "$meta" | cut -f3)
  dest="$TMP_ROOT/$name"
  info "$(fmt downloading "$name")"
  if ! curl -fL --retry 2 -o "$dest" "$url" >/dev/null 2>&1; then
    err "$(fmt download_failed "$name" "curl")"; return 1
  fi
  info "$(fmt installing "$label" "$name")"
  out=$(adb_run install -r "$dest" 2>&1 | tr -d '\r')
  if printf '%s' "$out" | grep -q "Success"; then
    info "$(fmt install_ok "$label")"
    return 0
  fi
  if printf '%s' "$out" | grep -q "INSTALL_FAILED_VERSION_DOWNGRADE"; then
    warn "$(fmt install_downgrade "$label" "$pkg")"
  elif printf '%s' "$out" | grep -q "INSTALL_FAILED_UPDATE_INCOMPATIBLE"; then
    err "$(fmt install_incompatible "$pkg")"
  else
    err "$(fmt install_failed "$label" "$out")"
  fi
  return 1
}

ask_yes_no() {
  local key="$1" def="$2" ans a
  if [ "$ASSUME_YES" -eq 1 ]; then return 0; fi
  printf '%s ' "$(msg "$key")"
  if ! ans=$(prompt_input); then ans=""; fi
  a=$(printf '%s' "$ans" | tr '[:upper:]' '[:lower:]' | sed 's/^ *//;s/ *$//')
  if [ -z "$a" ]; then
    if [ "$def" -eq 1 ]; then return 0; else return 1; fi
  fi
  case "$a" in
    y|yes) return 0 ;;
    n|no) return 1 ;;
    *) if [ "$def" -eq 1 ]; then return 0; else return 1; fi ;;
  esac
}

wait_enter() {
  printf '%s ' "$(msg "$1")"
  if ! prompt_input >/dev/null; then sleep 2; fi
}

# One guidance line when pm grant / appops did not take effect. On a global ColorOS 16+ ROM the
# permission-monitoring switch is renamed 'Disable system optimization' and may only show in an
# English UI.
perm_hint() {
  if [ "$PERM_HINT_SHOWN" -eq 0 ]; then
    PERM_HINT_SHOWN=1
    warn "$(msg opt_perm_monitor_hint)"
  fi
}

configure_optional() {
  local run=0 role d missing nb_notif nb_batt
  step step_optional
  if [ "$SKIP_CONFIGURE" -eq 1 ]; then
    info "$(msg opt_skip_configure)"
    OPT_ASSISTANT_DETAIL="$(msg detail_skipped_configure)"
    OPT_BREENO_DETAIL="$(msg detail_skipped_configure)"
    OPT_NOTIF_DETAIL="$(msg detail_skipped_configure)"
    return 0
  fi
  if [ "$CONFIGURE_ASSISTANT" -eq 1 ]; then run=1; else
    if ask_yes_no opt_ask_all 0; then run=1; fi
  fi
  if [ "$run" -ne 1 ]; then
    info "$(msg opt_skip)"
    OPT_ASSISTANT_DETAIL="$(msg detail_declined)"
    OPT_BREENO_DETAIL="$(msg detail_declined)"
    OPT_NOTIF_DETAIL="$(msg detail_declined)"
    warn "$(msg opt_note_system)"
    return 0
  fi

  if ask_yes_no opt_ask_assistant 1; then
    if role=$(adb_run shell cmd role add-role-holder --user 0 android.app.role.ASSISTANT "$GOOGLE_PKG" 2>&1); then
      role=$(printf '%s' "$role" | tr -d '\r')
      adb_run shell settings --user 0 put secure assist_structure_enabled 1 >/dev/null 2>&1 || true
      adb_run shell settings --user 0 put secure assist_screenshot_enabled 1 >/dev/null 2>&1 || true
      adb_run shell cmd appops set --user 0 "$GOOGLE_PKG" READ_SCREEN_CONTEXT allow >/dev/null 2>&1 || true
      OPT_ASSISTANT="PASS"
      info "$(msg opt_assistant_done)"
      if ! adb_text shell cmd appops get --user 0 "$GOOGLE_PKG" READ_SCREEN_CONTEXT | grep -q 'allow'; then
        perm_hint
      fi
    else
      role=$(printf '%s' "$role" | tr -d '\r')
      OPT_ASSISTANT="FAIL"
      OPT_ASSISTANT_DETAIL="$(fmt opt_assistant_fail "$role")"
      err "$OPT_ASSISTANT_DETAIL"
      perm_hint
    fi
  else
    OPT_ASSISTANT_DETAIL="$(msg detail_declined)"
  fi

  if ! pkg_installed "$BREENO_PKG"; then
    info "$(msg opt_breeno_absent)"
    OPT_BREENO="SKIP"
    OPT_BREENO_DETAIL="$(msg detail_breeno_absent)"
  elif pkg_disabled "$BREENO_PKG"; then
    OPT_BREENO="PASS"
    OPT_BREENO_DETAIL="$(msg opt_breeno_already)"
    info "$(msg opt_breeno_already)"
  elif ask_yes_no opt_ask_breeno 0; then
    d=$(adb_run shell pm disable-user --user 0 "$BREENO_PKG" 2>&1 | tr -d '\r')
    if pkg_disabled "$BREENO_PKG"; then
      OPT_BREENO="PASS"
      info "$(msg opt_breeno_done)"
    else
      OPT_BREENO="FAIL"
      OPT_BREENO_DETAIL="$(fmt opt_breeno_fail "$d")"
      err "$OPT_BREENO_DETAIL"
    fi
  else
    OPT_BREENO_DETAIL="$(msg detail_declined)"
  fi

  if ask_yes_no opt_ask_notif 1; then
    adb_run shell pm grant --user 0 "$PADCTS_PKG" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true
    adb_run shell dumpsys deviceidle whitelist +"$PADCTS_PKG" >/dev/null 2>&1 || true
    nb_notif=0
    nb_batt=0
    if adb_text shell dumpsys package "$PADCTS_PKG" | grep -q "android.permission.POST_NOTIFICATIONS: granted=true"; then nb_notif=1; fi
    if adb_text shell dumpsys deviceidle whitelist | grep -q "dev.warage.padcts"; then nb_batt=1; fi
    if [ "$nb_notif" -eq 1 ] && [ "$nb_batt" -eq 1 ]; then
      OPT_NOTIF="PASS"
      info "$(msg opt_notif_done)"
    else
      OPT_NOTIF="FAIL"
      missing=""
      if [ "$nb_notif" -eq 0 ]; then missing="POST_NOTIFICATIONS"; fi
      if [ "$nb_batt" -eq 0 ]; then
        if [ -n "$missing" ]; then missing="$missing, deviceidle whitelist"; else missing="deviceidle whitelist"; fi
      fi
      OPT_NOTIF_DETAIL="$(fmt opt_notif_partial "$missing")"
      warn "$OPT_NOTIF_DETAIL"
      if [ "$nb_notif" -eq 0 ]; then perm_hint; fi
    fi
  else
    OPT_NOTIF_DETAIL="$(msg detail_declined)"
  fi
  warn "$(msg opt_note_system)"
}

ROWS=""
add_row() { ROWS="$ROWS$1|$2|$3
"; }

app_row() {
  local item_key="$1" skipped="$2" flag="$3" pkg="$4" regex="$5" expected="$6" v
  if [ "$skipped" -eq 1 ]; then
    add_row "$(msg "$item_key")" "SKIP" "$(fmt detail_skipped_flag "$flag")"
    return 0
  fi
  if ! pkg_installed "$pkg"; then
    add_row "$(msg "$item_key")" "FAIL" "$(msg detail_not_installed)"
    return 0
  fi
  v=$(version_name "$pkg")
  if [ -n "$regex" ]; then
    if [ -z "$v" ]; then add_row "$(msg "$item_key")" "UNKNOWN" "$(msg detail_unknown)"; return 0; fi
    if ! printf '%s' "$v" | grep -Eq "$regex"; then
      add_row "$(msg "$item_key")" "FAIL" "$(fmt detail_wrong_version "$v" "$expected")"
      return 0
    fi
  fi
  if [ -n "$v" ]; then
    add_row "$(msg "$item_key")" "PASS" "$(fmt detail_version "$v")"
  else
    add_row "$(msg "$item_key")" "PASS" "$(msg detail_ok)"
  fi
}

show_summary() {
  local p=0 f=0 s=0 u=0 st item detail holder who nb_notif nb_batt missing d
  ROWS=""
  step step_summary
  if [ -n "$ADB" ] && [ -x "$ADB" ]; then
    add_row "$(msg item_adb)" "PASS" "$(msg detail_ok)"
  else
    add_row "$(msg item_adb)" "FAIL" "$(msg detail_unknown)"
  fi
  if [ -z "$ADB" ] || [ ! -x "$ADB" ]; then
    add_row "$(msg item_device)" "UNKNOWN" "$(msg detail_unknown)"
  elif [ "$DEVICE_OK" -ne 1 ]; then
    add_row "$(msg item_device)" "FAIL" "$(msg detail_unknown)"
  else
    add_row "$(msg item_device)" "PASS" "$(msg detail_device_ok)"
  fi
  if [ "$DEVICE_OK" -eq 1 ]; then
    if ! pkg_installed "$GOOGLE_PKG"; then
      add_row "$(msg item_google)" "FAIL" "$(msg detail_not_installed)"
    elif pkg_disabled "$GOOGLE_PKG"; then
      add_row "$(msg item_google)" "FAIL" "$(msg detail_google_disabled)"
    else
      add_row "$(msg item_google)" "PASS" "$(msg detail_google_ok)"
    fi
    app_row item_kernelsu "$SKIP_KERNELSU" "skip-kernelsu" "$KERNELSU_PKG" '(^|[^0-9])3\.3\.1($|[^0-9])' '3.3.1'
    app_row item_shizuku "$SKIP_SHIZUKU" "skip-shizuku" "$SHIZUKU_PKG" '' ''
    app_row item_sharken "$SKIP_SHARK" "skip-shark" "$SHARKEN_PKG" '(^|[^0-9])2\.6\.1($|[^0-9])' '2.6.1'
    app_row item_padcts 0 '' "$PADCTS_PKG" '' ''

    if [ "$OPT_ASSISTANT" = "SKIP" ]; then
      d="$OPT_ASSISTANT_DETAIL"; [ -n "$d" ] || d="$(msg detail_declined)"
      add_row "$(msg item_assistant)" "SKIP" "$d"
    else
      holder=$(adb_text shell cmd role get-role-holders --user 0 android.app.role.ASSISTANT)
      if printf '%s' "$holder" | grep -q "com.google.android.googlequicksearchbox"; then
        add_row "$(msg item_assistant)" "PASS" "$(msg detail_assistant_google)"
      else
        holder=$(adb_text shell settings --user 0 get secure assistant)
        if printf '%s' "$holder" | grep -q "^com.google.android.googlequicksearchbox/"; then
          add_row "$(msg item_assistant)" "PASS" "$(msg detail_assistant_google)"
        elif [ "$OPT_ASSISTANT" = "FAIL" ]; then
          d="$OPT_ASSISTANT_DETAIL"; [ -n "$d" ] || d="$(msg detail_unknown)"
          add_row "$(msg item_assistant)" "FAIL" "$d"
        else
          add_row "$(msg item_assistant)" "FAIL" "$(fmt detail_assistant_other "${holder:-unknown}")"
        fi
      fi
    fi

    if ! pkg_installed "$BREENO_PKG"; then
      add_row "$(msg item_breeno)" "SKIP" "$(msg detail_breeno_absent)"
    elif pkg_disabled "$BREENO_PKG"; then
      add_row "$(msg item_breeno)" "PASS" "$(msg detail_breeno_disabled)"
    elif [ "$OPT_BREENO" = "SKIP" ]; then
      d="$OPT_BREENO_DETAIL"; [ -n "$d" ] || d="$(msg detail_declined)"
      add_row "$(msg item_breeno)" "SKIP" "$d"
    elif [ "$OPT_BREENO" = "FAIL" ]; then
      d="$OPT_BREENO_DETAIL"; [ -n "$d" ] || d="$(msg detail_unknown)"
      add_row "$(msg item_breeno)" "FAIL" "$d"
    else
      add_row "$(msg item_breeno)" "FAIL" "$(msg detail_breeno_enabled)"
    fi

    if [ "$OPT_NOTIF" = "SKIP" ]; then
      d="$OPT_NOTIF_DETAIL"; [ -n "$d" ] || d="$(msg detail_declined)"
      add_row "$(msg item_notif)" "SKIP" "$d"
    else
      nb_notif=0
      nb_batt=0
      if adb_text shell dumpsys package "$PADCTS_PKG" | grep -q "android.permission.POST_NOTIFICATIONS: granted=true"; then nb_notif=1; fi
      if adb_text shell dumpsys deviceidle whitelist | grep -q "dev.warage.padcts"; then nb_batt=1; fi
      if [ "$nb_notif" -eq 1 ] && [ "$nb_batt" -eq 1 ]; then
        add_row "$(msg item_notif)" "PASS" "$(msg detail_notif_ok)"
      else
        d="$OPT_NOTIF_DETAIL"
        if [ -z "$d" ]; then
          missing=""
          if [ "$nb_notif" -eq 0 ]; then missing="POST_NOTIFICATIONS"; fi
          if [ "$nb_batt" -eq 0 ]; then
            if [ -n "$missing" ]; then missing="$missing, deviceidle whitelist"; else missing="deviceidle whitelist"; fi
          fi
          d="$(fmt detail_notif_partial "$missing")"
        fi
        add_row "$(msg item_notif)" "FAIL" "$d"
      fi
    fi
  else
    add_row "$(msg item_google)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_kernelsu)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_shizuku)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_sharken)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_padcts)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_assistant)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_breeno)" "UNKNOWN" "$(msg detail_unknown)"
    add_row "$(msg item_notif)" "UNKNOWN" "$(msg detail_unknown)"
  fi

  while IFS='|' read -r item st detail; do
    [ -n "$item" ] || continue
    printf '[%s] %s - %s\n' "$st" "$item" "$detail"
    case "$st" in
      PASS) p=$((p + 1)) ;;
      FAIL) f=$((f + 1)) ;;
      SKIP) s=$((s + 1)) ;;
      *) u=$((u + 1)) ;;
    esac
  done <<EOF
$ROWS
EOF
  info "$(fmt count_line "$p" "$f" "$s" "$u")"
  if [ $((f + u)) -eq 0 ]; then info "$(msg all_ok)"; else warn "$(msg some_attention)"; fi
}

show_final_steps() {
  step_text "$(msg final_title)"
  info "$(msg final_1)"
  info "$(msg final_2)"
  info "$(msg final_3)"
  info "$(msg final_4)"
  info "$(msg final_5)"
  info "$(msg final_6)"
  warn "$(msg final_note)"
}

printf '\n=== %s ===\n' "$(msg title)" >&2
info "$(msg lang_note)"

if [ "$DRY_RUN" -eq 1 ]; then
  warn "$(msg dryrun_head)"
  step dryrun_plan
  info "$(msg dryrun_1)"
  info "$(msg dryrun_2)"
  info "$(msg dryrun_3)"
  labels=""
  [ "$SKIP_KERNELSU" -eq 1 ] || labels="$labels, KernelSU v3.3.1"
  [ "$SKIP_SHIZUKU" -eq 1 ] || labels="$labels, Shizuku"
  [ "$SKIP_SHARK" -eq 1 ] || labels="$labels, Shark-en v2.6.1"
  labels="$labels, PadCTS"
  [ "$INSTALL_PADFONT" -eq 0 ] || labels="$labels, PadFont"
  info "$(fmt dryrun_4 "${labels#, }")"
  info "$(msg dryrun_5)"
  info "$(msg dryrun_6)"
  exit 0
fi

# Both are needed to read the GitHub release API (unzip is only needed when platform-tools
# has to be downloaded, checked in install_platform_tools).
for tool in curl python3; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    err "$(msg adb_need_tools)"
    exit 1
  fi
done

TMP_ROOT=$(mktemp -d 2>/dev/null) || TMP_ROOT="${TMPDIR:-/tmp}/padcts-setup-$$"
mkdir -p "$TMP_ROOT" 2>/dev/null || true
TMP_CREATED=1

FATAL=""
ADB=$(find_adb) || ADB=""
if [ -n "$ADB" ]; then
  step step_adb
  info "$(fmt adb_using "$ADB")"
else
  if install_platform_tools; then :; else FATAL="$(msg adb_still_missing)"; fi
fi

if [ -z "$FATAL" ] && [ -n "$ADB" ]; then
  # wait_device runs in this shell (not $(...)) so it can report why it stopped:
  # device_multiple or device_none. Only the chosen serial goes to stdout (device.serial).
  if wait_device > "$TMP_ROOT/device.serial"; then
    picked=$(cat "$TMP_ROOT/device.serial" 2>/dev/null)
    if [ -z "$SERIAL" ]; then SERIAL="$picked"; fi
    DEVICE_OK=1
    info "$(fmt device_using "$SERIAL")"
    ensure_google || true
    info "$(msg install_coloros_note)"
    if [ "$SKIP_KERNELSU" -eq 1 ]; then
      info "$(fmt app_skipped "KernelSU v3.3.1" "skip-kernelsu")"
    else
      install_app "KernelSU v3.3.1" "tiann/KernelSU" "v3.3.1" "$KERNELSU_PKG" || true
    fi
    if [ "$SKIP_SHIZUKU" -eq 1 ]; then
      info "$(fmt app_skipped "Shizuku" "skip-shizuku")"
    else
      install_app "Shizuku" "RikkaApps/Shizuku" "" "$SHIZUKU_PKG" || true
    fi
    if [ "$SKIP_SHARK" -eq 1 ]; then
      info "$(fmt app_skipped "Shark-en v2.6.1" "skip-shark")"
    else
      install_app "Shark-en v2.6.1" "kpgc10kai/Shark-en" "v2.6.1" "$SHARKEN_PKG" || true
    fi
    install_app "PadCTS" "WaraGe/PadCTS" "" "$PADCTS_PKG" || true
    if [ "$INSTALL_PADFONT" -eq 1 ]; then
      install_app "PadFont" "WaraGe/PadFont" "" "$PADFONT_PKG" || true
    fi
    configure_optional
  else
    FATAL="${WAIT_ERR:-$(msg device_none)}"
  fi
fi

if [ -n "$FATAL" ]; then err "$(fmt fatal_error "$FATAL")"; fi

show_summary
if [ "$DEVICE_OK" -eq 1 ]; then show_final_steps; fi
