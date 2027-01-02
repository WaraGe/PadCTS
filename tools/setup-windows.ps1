# PadCTS Windows one-click setup (ADB)
# Usage (PowerShell 5.1+):
#   irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
# Usage (Windows CMD):
#   powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
# Options:
#   -Lang ko|en|zh|ja|ru|th   output language (default: PC UI locale, unsupported -> en)
#   -InstallPadFont           also install PadFont
#   -SkipKernelSU / -SkipShizuku / -SkipShark (Shark-en is pinned to v2.6.1)
#   -Serial <adb serial>      pick one device when several are connected
#   -ConfigureAssistant       run the optional ADB settings without the first question
#   -SkipConfigure            skip the optional ADB settings entirely
#   -Yes                      answer yes to the per-item confirmations (e.g. Breeno disable)
#   -DryRun                   print the plan only, without downloading or installing
# Pattern inspired by JngVedere/OPD2515_CST scripts/adb_setup.ps1 (GPL-3.0-only).
# This script only automates installing the apps and safe, reversible settings.
# It never changes ColorOS system-wide optimization settings and never uninstalls Breeno.

param(
  [string]$Lang = '',
  [switch]$InstallPadFont,
  [switch]$SkipKernelSU,
  [switch]$SkipShizuku,
  [switch]$SkipShark,
  [switch]$DryRun,
  [switch]$ConfigureAssistant,
  [switch]$SkipConfigure,
  [switch]$Yes,
  [string]$Serial = ''
)

$ErrorActionPreference = 'Stop'
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch { }

$ApiBase = 'https://api.github.com'
$Headers = @{ 'User-Agent' = 'PadCTS-Setup-Windows'; 'Accept' = 'application/vnd.github+json' }
$PlatformToolsZip = 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip'
$GooglePkg = 'com.google.android.googlequicksearchbox'
$BreenoPkg = 'com.heytap.speechassist'
$PadCtsPkg = 'dev.warage.padcts'
$PadFontPkg = 'dev.warage.padfont'
$KernelSuPkg = 'me.weishu.kernelsu'
$ShizukuPkg = 'moe.shizuku.privileged.api'
$SharkEnPkg = 'com.shark.kty'
$TempRoot = Join-Path $env:TEMP ('padcts-setup-' + [Guid]::NewGuid().ToString('N').Substring(0,8))
$Script:AdbPath = $null
$Script:AdbPrefix = @()
$Script:TempCreated = $false
$Script:DeviceOk = $false
$Script:Install = @{ kernelsu = 'PENDING'; shizuku = 'PENDING'; sharken = 'PENDING'; padcts = 'PENDING'; padfont = 'SKIP' }
$Script:Opt = @{ assistant = 'SKIP'; assistantDetail = ''; breeno = 'SKIP'; breenoDetail = ''; notif = 'SKIP'; notifDetail = '' }
$Script:PermHintShown = $false
$Script:Supported = @('ko', 'en', 'zh', 'ja', 'ru', 'th')
$Script:LangCode = 'en'

$L10N = @{
  'ko' = @{
    'title' = 'PadCTS Windows 원클릭 설치 (ADB)'
    'lang_note' = '출력 언어: 한국어  (-Lang ko|en|zh|ja|ru|th 로 변경 가능)'
    'dryrun_head' = '드라이런: 아무것도 다운로드하거나 설치하지 않습니다.'
    'dryrun_plan' = '예정된 작업'
    'dryrun_1' = '1. adb 찾기 (없으면 %LOCALAPPDATA%\PadTools\platform-tools 에 Google 공식 platform-tools 다운로드)'
    'dryrun_2' = '2. USB 디버깅이 허용된 기기 1대 연결 대기'
    'dryrun_3' = '3. Google 앱 확인 (없으면 태블릿에서 Play 스토어 자동 열기)'
    'dryrun_4' = '4. 다운로드·설치: {0}'
    'dryrun_5' = '5. 선택 사항(확인 후 적용): Google 어시스턴트 역할·화면 읽기, Breeno 비활성화, PadCTS 알림·배터리 화이트리스트'
    'dryrun_6' = '6. PASS/FAIL/SKIP/UNKNOWN 요약표 출력'
    'step_adb' = 'ADB 확인'
    'adb_using' = 'adb 사용: {0}'
    'adb_missing' = 'ADB가 없어 Google 공식 Platform Tools(Windows)를 내려받습니다...'
    'adb_downloading' = '다운로드: {0}'
    'adb_extract' = 'platform-tools 압축 해제: {0}'
    'adb_download_failed' = 'platform-tools를 내려받지 못했어요: {0}'
    'adb_extract_failed' = 'platform-tools 압축을 풀지 못했어요: {0}'
    'adb_still_missing' = '압축을 풀었는데도 adb.exe를 찾지 못했어요.'
    'step_device' = '연결된 Android 기기 확인'
    'device_waiting' = '기기를 기다리는 중... 태블릿을 USB로 연결하고 USB 디버깅을 켜세요.'
    'device_unauthorized' = '기기를 찾았지만 USB 디버깅이 허용되지 않았어요. 태블릿의 [USB 디버깅을 허용하시겠습니까?] 팝업에서 [허용]을 누르세요.'
    'device_offline' = '기기가 offline 상태예요. USB 케이블을 다시 연결하거나 태블릿에서 USB 디버깅을 껐다 켜 보세요.'
    'device_multiple' = '기기가 여러 대 연결되어 있어요 ({0}). -Serial <id> 로 지정하거나 다른 기기를 분리하세요.'
    'device_none' = '120초 안에 허용된 기기를 찾지 못했어요.'
    'device_using' = '사용 기기: {0}'
    'step_google' = 'Google 앱 확인'
    'google_missing' = 'Google 앱이 설치되어 있지 않아요. 태블릿에서 Play 스토어를 엽니다...'
    'google_prompt' = '태블릿에서 Google 앱을 설치한 뒤 여기서 Enter를 누르면 다시 확인합니다.'
    'google_retry_fail' = 'Google 앱을 {0}번 확인했지만 아직 설치되어 있지 않아요.'
    'google_enabling' = 'Google 앱이 사용 중지 상태라 다시 켭니다...'
    'google_enable_failed' = 'Google 앱을 사용 설정하지 못했어요: {0}'
    'google_ok' = 'Google 앱이 설치되어 있어요.'
    'step_download' = 'GitHub에서 {0} 내려받기'
    'downloading' = '다운로드: {0}'
    'api_failed' = 'GitHub API 요청 실패 ({0}): {1}'
    'no_apk' = '{0} ({1})에서 APK 파일을 찾지 못했어요.'
    'download_failed' = '{0} 다운로드 실패: {1}'
    'installing' = '{0} 설치 중 ({1}) ...'
    'install_ok' = '{0} 설치 완료.'
    'install_failed' = '{0} 설치 실패: {1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): 이미 설치된 앱의 서명이 달라요. 태블릿에서 기존 앱을 삭제(adb uninstall {0})한 뒤 스크립트를 다시 실행하세요. 그 앱의 데이터는 지워집니다.'
    'install_coloros_note' = '설치 중 ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 통과해 주세요.'
    'install_downgrade' = '이미 더 높은 버전의 {0}이(가) 설치되어 있어 이번에는 설치하지 않고 건너뛰었어요. 기존에 설치된 버전을 유지합니다(필요하면 adb uninstall {1} 후 다시 실행하세요).'
    'app_skipped' = '{0} 건너뜀 (-{1}).'
    'step_optional' = '선택 ADB 설정'
    'opt_ask_all' = '안전하고 되돌리기 쉬운 ADB 설정을 지금 적용할까요? (Google 어시스턴트 역할+화면 읽기, Breeno 비활성화, PadCTS 알림·배터리 화이트리스트) [y/N]'
    'opt_skip' = '선택 ADB 설정을 건너뜁니다.'
    'opt_skip_configure' = '선택 ADB 설정을 건너뜁니다 (-SkipConfigure).'
    'opt_ask_assistant' = 'Google을 기본 어시스턴트로 지정하고 화면 읽기를 켤까요? [Y/n]'
    'opt_assistant_done' = 'Google 어시스턴트 역할과 화면 읽기를 적용했어요.'
    'opt_assistant_fail' = '어시스턴트 역할을 적용하지 못했어요: {0}'
    'opt_ask_breeno' = 'Breeno를 비활성화할까요? 하단 바 길게 누르기 감지에 필요하며, 전원 버튼 길게 누르기는 Breeno 없이도 동작해요. 삭제하지 않고 비활성화만 합니다. [y/N]'
    'opt_breeno_done' = 'Breeno를 비활성화했어요.'
    'opt_breeno_already' = 'Breeno는 이미 비활성 상태예요.'
    'opt_breeno_absent' = '이 기기에는 Breeno가 설치되어 있지 않아요.'
    'opt_breeno_fail' = 'Breeno를 비활성화하지 못했어요: {0}'
    'opt_ask_notif' = 'PadCTS 알림 권한을 허용하고 배터리 화이트리스트에 추가할까요? [Y/n]'
    'opt_notif_done' = 'POST_NOTIFICATIONS 권한을 허용하고 PadCTS를 배터리 화이트리스트에 추가했어요.'
    'opt_notif_partial' = '알림·배터리 설정을 일부만 적용했어요: {0}'
    'opt_perm_monitor_hint' = '권한이 적용되지 않았어요. 개발자 옵션에서 ''권한 모니터링 사용 안 함''(글로벌롬 ColorOS 16+: ''Disable system optimization'', 영문 UI에서만 보일 수 있음)을 켜고 다시 실행하세요.'
    'opt_note_system' = '참고: 이 스크립트는 ColorOS 시스템 전역 최적화 설정은 바꾸지 않아요. 백그라운드에서 감시가 멈추면 태블릿에서 PadCTS의 배터리 최적화·자동 실행을 확인하세요.'
    'step_summary' = '설치 요약'
    'col_item' = '항목'
    'col_status' = '상태'
    'col_detail' = '내용'
    'item_adb' = 'ADB'
    'item_device' = '기기 연결'
    'item_google' = 'Google 앱'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'Google 어시스턴트 역할'
    'item_breeno' = 'Breeno 비활성화'
    'item_notif' = '알림 / 배터리'
    'detail_ok' = '정상'
    'detail_skipped_flag' = '건너뜀 (-{0})'
    'detail_skipped_configure' = '건너뜀 (-SkipConfigure)'
    'detail_not_installed' = '설치 안 됨'
    'detail_version' = '버전 {0}'
    'detail_wrong_version' = '설치됨 {0}, 필요 {1}'
    'detail_disabled' = '비활성'
    'detail_breeno_disabled' = '비활성'
    'detail_breeno_enabled' = '활성 (비활성 아님)'
    'detail_breeno_absent' = '설치 안 됨'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = '다른 앱: {0}'
    'detail_notif_ok' = '권한 허용 + 화이트리스트'
    'detail_notif_partial' = '일부만 적용 ({0})'
    'detail_unknown' = '확인 실패'
    'detail_declined' = '사용자가 건너뜀'
    'detail_device_ok' = '허용됨'
    'detail_google_ok' = '설치됨'
    'detail_google_disabled' = '사용 중지됨'
    'count_line' = '자동 점검: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = '자동 점검을 모두 통과했어요.'
    'some_attention' = '태블릿에서 손봐야 할 항목이 있어요 (위의 FAIL/UNKNOWN 참고).'
    'final_title' = 'PC 작업은 끝났어요. 이제 태블릿에서 직접 해 주세요:'
    'final_1' = '1. [USB 디버깅을 허용하시겠습니까?] 팝업이 뜨면 [허용]을 누르세요.'
    'final_2' = '2. Shizuku를 열어 시작하세요 (무선 디버깅 또는 USB 연결).'
    'final_3' = '3. Shark-en을 열어 Shizuku 연결(authorized)을 확인하고, Root manager를 KernelSU로 고른 뒤 [One-click root]를 누르세요.'
    'final_4' = '4. 루팅에 실패하면 같은 부팅에서 연타하지 말고, 재부팅 후 한 번만 다시 시도하세요.'
    'final_5' = '5. KernelSU 매니저 → [슈퍼유저] 탭 → PadCTS 허용.'
    'final_6' = '6. PadCTS 열기 → SETUP: Google 어시스턴트 지정·화면 읽기 켜기 → TRIGGERS에서 테스트.'
    'final_note' = 'KernelSU는 v3.3.1을 유지하세요(v3.3.2 이상 업데이트 금지). Zygisk Next · Vector · Ember는 필요 없어요.'
    'fatal_error' = '중단됨: {0}'
    'temp_cleanup' = '임시 폴더를 정리했어요: {0}'
  }
  'en' = @{
    'title' = 'PadCTS Windows one-click setup (ADB)'
    'lang_note' = 'Output language: English  (change with -Lang ko|en|zh|ja|ru|th)'
    'dryrun_head' = 'Dry run: nothing will be downloaded or installed.'
    'dryrun_plan' = 'Planned actions'
    'dryrun_1' = '1. Find adb (or download official Google platform-tools into %LOCALAPPDATA%\PadTools\platform-tools)'
    'dryrun_2' = '2. Wait for one authorized USB-debugging device'
    'dryrun_3' = '3. Check the Google app (opens the Play Store on the tablet if missing)'
    'dryrun_4' = '4. Download and install: {0}'
    'dryrun_5' = '5. Optional (with your confirmation): Google assistant role + screen reading, Breeno disable, PadCTS notification/battery whitelist'
    'dryrun_6' = '6. Print a PASS/FAIL/SKIP/UNKNOWN summary table'
    'step_adb' = 'Locating ADB'
    'adb_using' = 'Using adb: {0}'
    'adb_missing' = 'ADB not found. Downloading the official Google Platform Tools for Windows...'
    'adb_downloading' = 'Downloading {0}'
    'adb_extract' = 'Extracting platform-tools to {0}'
    'adb_download_failed' = 'Could not download platform-tools: {0}'
    'adb_extract_failed' = 'Could not extract platform-tools: {0}'
    'adb_still_missing' = 'adb.exe was not found after extracting the archive.'
    'step_device' = 'Checking the connected Android device'
    'device_waiting' = 'Waiting for a device... connect the tablet by USB and turn on USB debugging.'
    'device_unauthorized' = 'Device found, but USB debugging is not authorized. On the tablet tap [Allow] on the [Allow USB debugging?] popup.'
    'device_offline' = 'A device is offline. Reconnect the USB cable or toggle USB debugging on the tablet.'
    'device_multiple' = 'Multiple devices connected ({0}). Re-run with -Serial <id> or disconnect the others.'
    'device_none' = 'No authorized device found within 120 seconds.'
    'device_using' = 'Using device: {0}'
    'step_google' = 'Checking the Google app'
    'google_missing' = 'The Google app is not installed. Opening the Play Store on the tablet...'
    'google_prompt' = 'Install the Google app on the tablet, then press Enter here to check again.'
    'google_retry_fail' = 'The Google app is still not installed after {0} checks.'
    'google_enabling' = 'The Google app is disabled. Enabling it...'
    'google_enable_failed' = 'Could not enable the Google app: {0}'
    'google_ok' = 'The Google app is installed.'
    'step_download' = 'Downloading {0} from GitHub'
    'downloading' = 'Downloading {0} ...'
    'api_failed' = 'GitHub API request failed for {0}: {1}'
    'no_apk' = 'No APK asset found for {0} ({1}).'
    'download_failed' = 'Download failed for {0}: {1}'
    'installing' = 'Installing {0} ({1}) ...'
    'install_ok' = 'Installed {0}.'
    'install_failed' = 'Install failed for {0}: {1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): the installed app has a different signature. Uninstall it (adb uninstall {0}) and run the script again. Its data will be removed.'
    'install_coloros_note' = 'If a ColorOS security warning or slide verification appears on the tablet screen during install, pass it on the screen.'
    'install_downgrade' = 'A newer {0} is already installed, so this install was skipped. The existing version stays (run adb uninstall {1} first and rerun if you want v2.6.1).'
    'app_skipped' = 'Skipping {0} (-{1}).'
    'step_optional' = 'Optional ADB settings'
    'opt_ask_all' = 'Apply optional safe ADB settings now? (Google assistant role + screen reading, Breeno disable, PadCTS notification/battery whitelist) [y/N]'
    'opt_skip' = 'Skipping optional ADB settings.'
    'opt_skip_configure' = 'Skipping optional ADB settings (-SkipConfigure).'
    'opt_ask_assistant' = 'Set Google as the default assistant and enable screen reading? [Y/n]'
    'opt_assistant_done' = 'Google assistant role and screen reading applied.'
    'opt_assistant_fail' = 'Could not apply the assistant role: {0}'
    'opt_ask_breeno' = 'Disable Breeno? Needed for bottom-bar long-press detection (power-button long press works without it). Breeno is only disabled, never uninstalled. [y/N]'
    'opt_breeno_done' = 'Breeno disabled.'
    'opt_breeno_already' = 'Breeno is already disabled.'
    'opt_breeno_absent' = 'Breeno is not installed on this device.'
    'opt_breeno_fail' = 'Could not disable Breeno: {0}'
    'opt_ask_notif' = 'Grant PadCTS notification permission and add it to the battery whitelist? [Y/n]'
    'opt_notif_done' = 'POST_NOTIFICATIONS granted and PadCTS added to the battery whitelist.'
    'opt_notif_partial' = 'Applied only part of the notification/battery settings: {0}'
    'opt_perm_monitor_hint' = 'A permission was not applied. In Developer options turn on ''Disable permission monitoring'' (global ColorOS 16+: ''Disable system optimization'', may appear only in an English UI) and run the script again.'
    'opt_note_system' = 'Note: this script never changes ColorOS system-wide optimization settings. If the watcher stops in the background, check battery optimization / auto-launch for PadCTS on the tablet.'
    'step_summary' = 'Setup summary'
    'col_item' = 'Item'
    'col_status' = 'Status'
    'col_detail' = 'Detail'
    'item_adb' = 'ADB'
    'item_device' = 'Device connection'
    'item_google' = 'Google app'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'Google assistant role'
    'item_breeno' = 'Breeno disabled'
    'item_notif' = 'Notifications / battery'
    'detail_ok' = 'OK'
    'detail_skipped_flag' = 'skipped (-{0})'
    'detail_skipped_configure' = 'skipped (-SkipConfigure)'
    'detail_not_installed' = 'not installed'
    'detail_version' = 'version {0}'
    'detail_wrong_version' = 'installed {0}, expected {1}'
    'detail_disabled' = 'disabled'
    'detail_breeno_disabled' = 'disabled'
    'detail_breeno_enabled' = 'enabled'
    'detail_breeno_absent' = 'not installed'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = 'other: {0}'
    'detail_notif_ok' = 'granted + whitelisted'
    'detail_notif_partial' = 'partial ({0})'
    'detail_unknown' = 'check failed'
    'detail_declined' = 'declined'
    'detail_device_ok' = 'authorized'
    'detail_google_ok' = 'installed'
    'detail_google_disabled' = 'disabled'
    'count_line' = 'Automated checks: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = 'All automated checks passed.'
    'some_attention' = 'Some items need attention on the tablet (see FAIL/UNKNOWN above).'
    'final_title' = 'Done with the PC part. Finish these steps ON THE TABLET:'
    'final_1' = '1. If the [Allow USB debugging?] popup appears, tap [Allow].'
    'final_2' = '2. Open Shizuku and start it (Wireless debugging or the USB connection).'
    'final_3' = '3. Open Shark-en, confirm Shizuku shows authorized, choose KernelSU as Root manager and tap [One-click root].'
    'final_4' = '4. If rooting fails, do not tap repeatedly in the same boot: restart the tablet and try once more.'
    'final_5' = '5. KernelSU manager -> [Superuser] tab -> allow PadCTS.'
    'final_6' = '6. Open PadCTS -> SETUP: set Google assistant, turn on screen reading, then test in TRIGGERS.'
    'final_note' = 'Keep KernelSU v3.3.1 (do not update to v3.3.2+). Zygisk Next / Vector / Ember are NOT needed.'
    'fatal_error' = 'Stopped: {0}'
    'temp_cleanup' = 'Removed temporary folder {0}'
  }
  'zh' = @{
    'title' = 'PadCTS Windows 一键安装（ADB）'
    'lang_note' = '输出语言：中文（可用 -Lang ko|en|zh|ja|ru|th 更改）'
    'dryrun_head' = '试运行：不会下载或安装任何内容。'
    'dryrun_plan' = '计划执行的操作'
    'dryrun_1' = '1. 查找 adb（如缺失则下载 Google 官方 platform-tools 到 %LOCALAPPDATA%\PadTools\platform-tools）'
    'dryrun_2' = '2. 等待一台已授权 USB 调试的设备连接'
    'dryrun_3' = '3. 检查 Google 应用（缺失时在平板上打开 Play 商店）'
    'dryrun_4' = '4. 下载并安装：{0}'
    'dryrun_5' = '5. 可选项（经确认后应用）：Google 助理角色 + 屏幕读取、停用 Breeno、PadCTS 通知/电池白名单'
    'dryrun_6' = '6. 输出 PASS/FAIL/SKIP/UNKNOWN 汇总表'
    'step_adb' = '查找 ADB'
    'adb_using' = '使用 adb：{0}'
    'adb_missing' = '未找到 ADB，正在下载 Google 官方 Platform Tools（Windows）...'
    'adb_downloading' = '正在下载：{0}'
    'adb_extract' = '正在解压 platform-tools 到 {0}'
    'adb_download_failed' = '无法下载 platform-tools：{0}'
    'adb_extract_failed' = '无法解压 platform-tools：{0}'
    'adb_still_missing' = '解压后仍未找到 adb.exe。'
    'step_device' = '检查已连接的 Android 设备'
    'device_waiting' = '正在等待设备...请用 USB 连接平板并开启 USB 调试。'
    'device_unauthorized' = '已找到设备，但 USB 调试尚未授权。请在平板上的[允许 USB 调试吗？]弹窗中点按[允许]。'
    'device_offline' = '设备处于 offline 状态。请重新连接 USB 数据线，或在平板上关闭再打开 USB 调试。'
    'device_multiple' = '连接了多台设备（{0}）。请用 -Serial <id> 指定，或断开其他设备。'
    'device_none' = '120 秒内未找到已授权的设备。'
    'device_using' = '使用设备：{0}'
    'step_google' = '检查 Google 应用'
    'google_missing' = '未安装 Google 应用。正在平板上打开 Play 商店...'
    'google_prompt' = '请在平板上安装 Google 应用，然后在此按 Enter 重新检查。'
    'google_retry_fail' = '检查了 {0} 次，Google 应用仍未安装。'
    'google_enabling' = 'Google 应用已停用，正在重新启用...'
    'google_enable_failed' = '无法启用 Google 应用：{0}'
    'google_ok' = 'Google 应用已安装。'
    'step_download' = '从 GitHub 下载 {0}'
    'downloading' = '正在下载：{0}'
    'api_failed' = 'GitHub API 请求失败（{0}）：{1}'
    'no_apk' = '{0}（{1}）中未找到 APK 文件。'
    'download_failed' = '{0} 下载失败：{1}'
    'installing' = '正在安装 {0}（{1}）...'
    'install_ok' = '{0} 安装完成。'
    'install_failed' = '{0} 安装失败：{1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE（{0}）：已安装的应用签名不同。请在平板上卸载旧应用（adb uninstall {0}）后再次运行脚本。该应用的数据会被清除。'
    'install_coloros_note' = '安装过程中平板屏幕出现 ColorOS 安全警告或滑动验证时，请在屏幕上直接通过。'
    'install_downgrade' = '平板上已安装更高版本的 {0}，因此跳过本次安装，保留现有版本（如需 v2.6.1，请先 adb uninstall {1} 后重新运行）。'
    'app_skipped' = '跳过 {0}（-{1}）。'
    'step_optional' = '可选的 ADB 设置'
    'opt_ask_all' = '现在应用可选的安全 ADB 设置吗？（Google 助理角色 + 屏幕读取、停用 Breeno、PadCTS 通知/电池白名单）[y/N]'
    'opt_skip' = '跳过可选的 ADB 设置。'
    'opt_skip_configure' = '跳过可选的 ADB 设置（-SkipConfigure）。'
    'opt_ask_assistant' = '把 Google 设为默认助理并开启屏幕读取吗？[Y/n]'
    'opt_assistant_done' = '已应用 Google 助理角色和屏幕读取。'
    'opt_assistant_fail' = '无法应用助理角色：{0}'
    'opt_ask_breeno' = '停用 Breeno 吗？长按底部导航栏检测需要它（长按电源键无需 Breeno 也能工作）。只会停用，不会卸载。[y/N]'
    'opt_breeno_done' = '已停用 Breeno。'
    'opt_breeno_already' = 'Breeno 已处于停用状态。'
    'opt_breeno_absent' = '此设备未安装 Breeno。'
    'opt_breeno_fail' = '无法停用 Breeno：{0}'
    'opt_ask_notif' = '授予 PadCTS 通知权限并加入电池白名单吗？[Y/n]'
    'opt_notif_done' = '已授予 POST_NOTIFICATIONS 并将 PadCTS 加入电池白名单。'
    'opt_notif_partial' = '仅应用了部分通知/电池设置：{0}'
    'opt_perm_monitor_hint' = '权限未生效。请在开发者选项中开启「权限监控停用」（国际版 ColorOS 16+：''Disable system optimization''，可能仅在英文界面显示），然后重新运行脚本。'
    'opt_note_system' = '注意：本脚本不会更改 ColorOS 系统级优化设置。若监视在后台停止，请在平板上检查 PadCTS 的电池优化/自动启动。'
    'step_summary' = '安装汇总'
    'col_item' = '项目'
    'col_status' = '状态'
    'col_detail' = '详情'
    'item_adb' = 'ADB'
    'item_device' = '设备连接'
    'item_google' = 'Google 应用'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'Google 助理角色'
    'item_breeno' = 'Breeno 已停用'
    'item_notif' = '通知 / 电池'
    'detail_ok' = '正常'
    'detail_skipped_flag' = '已跳过（-{0}）'
    'detail_skipped_configure' = '已跳过（-SkipConfigure）'
    'detail_not_installed' = '未安装'
    'detail_version' = '版本 {0}'
    'detail_wrong_version' = '已安装 {0}，需要 {1}'
    'detail_disabled' = '已停用'
    'detail_breeno_disabled' = '已停用'
    'detail_breeno_enabled' = '已启用'
    'detail_breeno_absent' = '未安装'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = '其他应用：{0}'
    'detail_notif_ok' = '已授权 + 已加入白名单'
    'detail_notif_partial' = '部分应用（{0}）'
    'detail_unknown' = '检查失败'
    'detail_declined' = '用户已跳过'
    'detail_device_ok' = '已授权'
    'detail_google_ok' = '已安装'
    'detail_google_disabled' = '已停用'
    'count_line' = '自动检查：PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = '所有自动检查均已通过。'
    'some_attention' = '有些项目需要在平板上处理（见上方 FAIL/UNKNOWN）。'
    'final_title' = 'PC 部分已完成。请在平板上完成以下步骤：'
    'final_1' = '1. 若出现[允许 USB 调试吗？]弹窗，请点按[允许]。'
    'final_2' = '2. 打开 Shizuku 并启动（无线调试或 USB 连接）。'
    'final_3' = '3. 打开 Shark-en，确认 Shizuku 连接（authorized），把 Root manager 选为 KernelSU 并点按 [One-click root]。'
    'final_4' = '4. 若 root 失败，不要在同一次启动中反复点按，重启后只再试一次。'
    'final_5' = '5. KernelSU 管理器 → [超级用户] 选项卡 → 允许 PadCTS。'
    'final_6' = '6. 打开 PadCTS → SETUP：设置 Google 助理、开启屏幕读取，然后在 TRIGGERS 中测试。'
    'final_note' = '请保持 KernelSU v3.3.1（不要更新到 v3.3.2 以上）。不需要 Zygisk Next / Vector / Ember。'
    'fatal_error' = '已停止：{0}'
    'temp_cleanup' = '已清理临时文件夹：{0}'
  }
  'ja' = @{
    'title' = 'PadCTS Windows ワンクリック導入 (ADB)'
    'lang_note' = '出力言語: 日本語（-Lang ko|en|zh|ja|ru|th で変更できます）'
    'dryrun_head' = 'ドライラン: 何もダウンロード・インストールしません。'
    'dryrun_plan' = '予定される処理'
    'dryrun_1' = '1. adb を探す（なければ %LOCALAPPDATA%\PadTools\platform-tools に Google 公式 platform-tools をダウンロード）'
    'dryrun_2' = '2. USB デバッグが許可された端末1台の接続を待つ'
    'dryrun_3' = '3. Google アプリを確認（なければタブレットで Play ストアを自動で開く）'
    'dryrun_4' = '4. ダウンロード・インストール: {0}'
    'dryrun_5' = '5. 任意（確認後に適用）: Google アシスタントの役割 + 画面読み取り、Breeno 無効化、PadCTS の通知・バッテリー許可リスト'
    'dryrun_6' = '6. PASS/FAIL/SKIP/UNKNOWN のサマリー表を表示'
    'step_adb' = 'ADB の確認'
    'adb_using' = '使用する adb: {0}'
    'adb_missing' = 'ADB が見つからないため、Google 公式 Platform Tools（Windows）をダウンロードします...'
    'adb_downloading' = 'ダウンロード中: {0}'
    'adb_extract' = 'platform-tools を展開: {0}'
    'adb_download_failed' = 'platform-tools をダウンロードできませんでした: {0}'
    'adb_extract_failed' = 'platform-tools を展開できませんでした: {0}'
    'adb_still_missing' = '展開後も adb.exe が見つかりませんでした。'
    'step_device' = '接続された Android 端末の確認'
    'device_waiting' = '端末を待っています... タブレットを USB でつなぎ USB デバッグをオンにしてください。'
    'device_unauthorized' = '端末は見つかりましたが USB デバッグが許可されていません。タブレットの [USB デバッグを許可しますか？] ポップアップで [許可] を押してください。'
    'device_offline' = '端末が offline 状態です。USB ケーブルを差し直すか、タブレットで USB デバッグを入れ直してください。'
    'device_multiple' = '複数の端末が接続されています ({0})。-Serial <id> で指定するか、他の端末を外してください。'
    'device_none' = '120 秒以内に許可された端末が見つかりませんでした。'
    'device_using' = '使用する端末: {0}'
    'step_google' = 'Google アプリの確認'
    'google_missing' = 'Google アプリがインストールされていません。タブレットで Play ストアを開きます...'
    'google_prompt' = 'タブレットで Google アプリをインストールしてから、ここで Enter を押すと再確認します。'
    'google_retry_fail' = '{0} 回確認しましたが、Google アプリはまだインストールされていません。'
    'google_enabling' = 'Google アプリが無効になっているので有効にします...'
    'google_enable_failed' = 'Google アプリを有効にできませんでした: {0}'
    'google_ok' = 'Google アプリがインストールされています。'
    'step_download' = 'GitHub から {0} をダウンロード'
    'downloading' = 'ダウンロード中: {0}'
    'api_failed' = 'GitHub API リクエスト失敗 ({0}): {1}'
    'no_apk' = '{0} ({1}) に APK アセットが見つかりません。'
    'download_failed' = '{0} のダウンロードに失敗: {1}'
    'installing' = '{0} をインストール中 ({1}) ...'
    'install_ok' = '{0} をインストールしました。'
    'install_failed' = '{0} のインストールに失敗: {1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): 既存アプリの署名が異なります。タブレットで既存アプリをアンインストール (adb uninstall {0}) してから再実行してください。そのアプリのデータは消えます。'
    'install_coloros_note' = 'インストール中にタブレット画面へ ColorOS のセキュリティ警告やスライド認証が出たら、画面でそのまま通してください。'
    'install_downgrade' = 'より新しい {0} がすでにインストールされているため、今回はインストールせずスキップしました。既存のバージョンをそのまま使います（v2.6.1 にするには先に adb uninstall {1} してから再実行してください）。'
    'app_skipped' = '{0} をスキップ (-{1})。'
    'step_optional' = '任意の ADB 設定'
    'opt_ask_all' = '安全で元に戻しやすい ADB 設定を今適用しますか？ (Google アシスタントの役割 + 画面読み取り、Breeno 無効化、PadCTS の通知・バッテリー許可リスト) [y/N]'
    'opt_skip' = '任意の ADB 設定をスキップします。'
    'opt_skip_configure' = '任意の ADB 設定をスキップします (-SkipConfigure)。'
    'opt_ask_assistant' = 'Google をデフォルトのアシスタントに設定し、画面読み取りをオンにしますか？ [Y/n]'
    'opt_assistant_done' = 'Google アシスタントの役割と画面読み取りを適用しました。'
    'opt_assistant_fail' = 'アシスタントの役割を適用できませんでした: {0}'
    'opt_ask_breeno' = 'Breeno を無効にしますか？下部バー長押しの検知に必要です（電源ボタン長押しは Breeno なしでも動きます）。削除せず無効にするだけです。 [y/N]'
    'opt_breeno_done' = 'Breeno を無効にしました。'
    'opt_breeno_already' = 'Breeno はすでに無効です。'
    'opt_breeno_absent' = 'この端末には Breeno がインストールされていません。'
    'opt_breeno_fail' = 'Breeno を無効にできませんでした: {0}'
    'opt_ask_notif' = 'PadCTS の通知権限を許可し、バッテリー許可リストに追加しますか？ [Y/n]'
    'opt_notif_done' = 'POST_NOTIFICATIONS を許可し、PadCTS をバッテリー許可リストに追加しました。'
    'opt_notif_partial' = '通知・バッテリー設定の一部だけ適用しました: {0}'
    'opt_perm_monitor_hint' = '権限が適用されませんでした。開発者向けオプションで「権限モニタリングを使用しない」(グローバル版 ColorOS 16+：''Disable system optimization''、英語 UI でのみ表示される場合があります)をオンにして、もう一度実行してください。'
    'opt_note_system' = '注意: このスクリプトは ColorOS のシステム全体の最適化設定は変更しません。バックグラウンドで監視が止まる場合は、タブレットで PadCTS のバッテリー最適化・自動起動を確認してください。'
    'step_summary' = 'セットアップ結果'
    'col_item' = '項目'
    'col_status' = '状態'
    'col_detail' = '詳細'
    'item_adb' = 'ADB'
    'item_device' = '端末接続'
    'item_google' = 'Google アプリ'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'Google アシスタントの役割'
    'item_breeno' = 'Breeno 無効化'
    'item_notif' = '通知 / バッテリー'
    'detail_ok' = 'OK'
    'detail_skipped_flag' = 'スキップ (-{0})'
    'detail_skipped_configure' = 'スキップ (-SkipConfigure)'
    'detail_not_installed' = '未インストール'
    'detail_version' = 'バージョン {0}'
    'detail_wrong_version' = 'インストール済み {0}、必要 {1}'
    'detail_disabled' = '無効'
    'detail_breeno_disabled' = '無効'
    'detail_breeno_enabled' = '有効'
    'detail_breeno_absent' = '未インストール'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = '他のアプリ: {0}'
    'detail_notif_ok' = '許可済み + 許可リスト'
    'detail_notif_partial' = '一部のみ ({0})'
    'detail_unknown' = '確認失敗'
    'detail_declined' = 'ユーザーがスキップ'
    'detail_device_ok' = '許可済み'
    'detail_google_ok' = 'インストール済み'
    'detail_google_disabled' = '無効'
    'count_line' = '自動チェック: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = '自動チェックはすべて合格です。'
    'some_attention' = 'タブレットで対応が必要な項目があります（上の FAIL/UNKNOWN を参照）。'
    'final_title' = 'PC 側は完了です。ここからはタブレットで行ってください:'
    'final_1' = '1. [USB デバッグを許可しますか？] のポップアップが出たら [許可] を押します。'
    'final_2' = '2. Shizuku を開いて開始します（ワイヤレスデバッグまたは USB 接続）。'
    'final_3' = '3. Shark-en を開いて Shizuku 接続（authorized）を確認し、Root manager を KernelSU にして [One-click root] を押します。'
    'final_4' = '4. root に失敗したら同じ起動で連打せず、再起動してから一度だけやり直してください。'
    'final_5' = '5. KernelSU マネージャー → [スーパーユーザー] タブ → PadCTS を許可。'
    'final_6' = '6. PadCTS を開く → SETUP: Google アシスタント設定・画面読み取りをオン → TRIGGERS でテスト。'
    'final_note' = 'KernelSU は v3.3.1 のままにしてください（v3.3.2 以上へ更新しない）。Zygisk Next・Vector・Ember は不要です。'
    'fatal_error' = '中断しました: {0}'
    'temp_cleanup' = '一時フォルダーを削除しました: {0}'
  }
  'ru' = @{
    'title' = 'PadCTS: установка в один клик для Windows (ADB)'
    'lang_note' = 'Язык вывода: Русский (можно изменить через -Lang ko|en|zh|ja|ru|th)'
    'dryrun_head' = 'Пробный запуск: ничего не скачивается и не устанавливается.'
    'dryrun_plan' = 'Планируемые действия'
    'dryrun_1' = '1. Найти adb (или скачать официальные platform-tools Google в %LOCALAPPDATA%\PadTools\platform-tools)'
    'dryrun_2' = '2. Дождаться одного устройства с разрешённой отладкой по USB'
    'dryrun_3' = '3. Проверить приложение Google (если нет — открыть Play Store на планшете)'
    'dryrun_4' = '4. Скачать и установить: {0}'
    'dryrun_5' = '5. Необязательно (после подтверждения): роль ассистента Google + чтение экрана, отключение Breeno, уведомления/белый список батареи для PadCTS'
    'dryrun_6' = '6. Вывести сводную таблицу PASS/FAIL/SKIP/UNKNOWN'
    'step_adb' = 'Поиск ADB'
    'adb_using' = 'Используется adb: {0}'
    'adb_missing' = 'ADB не найден. Скачиваю официальные Platform Tools Google для Windows...'
    'adb_downloading' = 'Скачивание: {0}'
    'adb_extract' = 'Распаковка platform-tools в {0}'
    'adb_download_failed' = 'Не удалось скачать platform-tools: {0}'
    'adb_extract_failed' = 'Не удалось распаковать platform-tools: {0}'
    'adb_still_missing' = 'После распаковки adb.exe не найден.'
    'step_device' = 'Проверка подключённого устройства Android'
    'device_waiting' = 'Ожидание устройства... подключите планшет по USB и включите отладку по USB.'
    'device_unauthorized' = 'Устройство найдено, но отладка по USB не разрешена. На планшете нажмите [Разрешить] в окне [Разрешить отладку по USB?].'
    'device_offline' = 'Устройство в состоянии offline. Переподключите кабель USB или выключите и снова включите отладку по USB на планшете.'
    'device_multiple' = 'Подключено несколько устройств ({0}). Укажите -Serial <id> или отключите остальные.'
    'device_none' = 'Разрешённое устройство не найдено за 120 секунд.'
    'device_using' = 'Используемое устройство: {0}'
    'step_google' = 'Проверка приложения Google'
    'google_missing' = 'Приложение Google не установлено. Открываю Play Store на планшете...'
    'google_prompt' = 'Установите приложение Google на планшете, затем нажмите Enter здесь для повторной проверки.'
    'google_retry_fail' = 'После {0} проверок приложение Google так и не установлено.'
    'google_enabling' = 'Приложение Google отключено. Включаю его...'
    'google_enable_failed' = 'Не удалось включить приложение Google: {0}'
    'google_ok' = 'Приложение Google установлено.'
    'step_download' = 'Скачивание {0} с GitHub'
    'downloading' = 'Скачивание: {0} ...'
    'api_failed' = 'Ошибка запроса к GitHub API ({0}): {1}'
    'no_apk' = 'Не найден APK-файл для {0} ({1}).'
    'download_failed' = 'Не удалось скачать {0}: {1}'
    'installing' = 'Установка {0} ({1}) ...'
    'install_ok' = '{0} установлено.'
    'install_failed' = 'Не удалось установить {0}: {1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): у установленного приложения другая подпись. Удалите его (adb uninstall {0}) и запустите скрипт снова. Данные приложения будут удалены.'
    'install_coloros_note' = 'Если во время установки на экране планшета появится предупреждение безопасности ColorOS или проверка слайдером, пройдите её прямо на экране.'
    'install_downgrade' = 'На планшете уже установлена более новая версия {0}, поэтому установка пропущена и текущая версия сохранена (если нужна v2.6.1 — сначала adb uninstall {1}, затем запустите скрипт снова).'
    'app_skipped' = 'Пропуск {0} (-{1}).'
    'step_optional' = 'Необязательные настройки ADB'
    'opt_ask_all' = 'Применить сейчас необязательные безопасные настройки ADB? (роль ассистента Google + чтение экрана, отключение Breeno, уведомления/белый список батареи PadCTS) [y/N]'
    'opt_skip' = 'Пропускаю необязательные настройки ADB.'
    'opt_skip_configure' = 'Пропускаю необязательные настройки ADB (-SkipConfigure).'
    'opt_ask_assistant' = 'Назначить Google ассистентом по умолчанию и включить чтение экрана? [Y/n]'
    'opt_assistant_done' = 'Роль ассистента Google и чтение экрана применены.'
    'opt_assistant_fail' = 'Не удалось применить роль ассистента: {0}'
    'opt_ask_breeno' = 'Отключить Breeno? Нужно для обнаружения долгого нажатия нижней панели (долгое нажатие кнопки питания работает и без него). Breeno только отключается, не удаляется. [y/N]'
    'opt_breeno_done' = 'Breeno отключён.'
    'opt_breeno_already' = 'Breeno уже отключён.'
    'opt_breeno_absent' = 'Breeno не установлен на этом устройстве.'
    'opt_breeno_fail' = 'Не удалось отключить Breeno: {0}'
    'opt_ask_notif' = 'Выдать PadCTS разрешение на уведомления и добавить в белый список батареи? [Y/n]'
    'opt_notif_done' = 'POST_NOTIFICATIONS выдано, PadCTS добавлен в белый список батареи.'
    'opt_notif_partial' = 'Применена только часть настроек уведомлений/батареи: {0}'
    'opt_perm_monitor_hint' = 'Разрешение не применено. В параметрах разработчика включите «Отключить мониторинг разрешений» (глобальная ColorOS 16+: ''Disable system optimization'', может показываться только в английском интерфейсе) и запустите скрипт снова.'
    'opt_note_system' = 'Примечание: скрипт не меняет системные настройки оптимизации ColorOS. Если наблюдение останавливается в фоне, проверьте оптимизацию батареи и автозапуск PadCTS на планшете.'
    'step_summary' = 'Итоги настройки'
    'col_item' = 'Пункт'
    'col_status' = 'Статус'
    'col_detail' = 'Детали'
    'item_adb' = 'ADB'
    'item_device' = 'Подключение устройства'
    'item_google' = 'Приложение Google'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'Роль ассистента Google'
    'item_breeno' = 'Breeno отключён'
    'item_notif' = 'Уведомления / батарея'
    'detail_ok' = 'OK'
    'detail_skipped_flag' = 'пропущено (-{0})'
    'detail_skipped_configure' = 'пропущено (-SkipConfigure)'
    'detail_not_installed' = 'не установлено'
    'detail_version' = 'версия {0}'
    'detail_wrong_version' = 'установлено {0}, нужно {1}'
    'detail_disabled' = 'отключено'
    'detail_breeno_disabled' = 'отключён'
    'detail_breeno_enabled' = 'включён'
    'detail_breeno_absent' = 'не установлено'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = 'другое: {0}'
    'detail_notif_ok' = 'разрешено + белый список'
    'detail_notif_partial' = 'частично ({0})'
    'detail_unknown' = 'проверка не удалась'
    'detail_declined' = 'пропущено пользователем'
    'detail_device_ok' = 'разрешено'
    'detail_google_ok' = 'установлено'
    'detail_google_disabled' = 'отключено'
    'count_line' = 'Автопроверка: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = 'Все автоматические проверки пройдены.'
    'some_attention' = 'Некоторые пункты нужно поправить на планшете (см. FAIL/UNKNOWN выше).'
    'final_title' = 'С ПК всё готово. Осталось сделать на планшете:'
    'final_1' = '1. Если появится окно [Разрешить отладку по USB?], нажмите [Разрешить].'
    'final_2' = '2. Откройте Shizuku и запустите его (по беспроводной отладке или USB).'
    'final_3' = '3. Откройте Shark-en, убедитесь, что Shizuku authorized, выберите KernelSU как Root manager и нажмите [One-click root].'
    'final_4' = '4. Если root не удался, не жмите подряд в той же загрузке: перезагрузите планшет и попробуйте ещё раз один раз.'
    'final_5' = '5. Менеджер KernelSU -> вкладка [Суперпользователь] -> разрешить PadCTS.'
    'final_6' = '6. Откройте PadCTS -> SETUP: назначьте ассистента Google, включите чтение экрана, затем проверьте в TRIGGERS.'
    'final_note' = 'Оставьте KernelSU v3.3.1 (не обновляйте до v3.3.2+). Zygisk Next / Vector / Ember НЕ нужны.'
    'fatal_error' = 'Остановлено: {0}'
    'temp_cleanup' = 'Временная папка удалена: {0}'
  }
  'th' = @{
    'title' = 'ติดตั้ง PadCTS บน Windows ในคลิกเดียว (ADB)'
    'lang_note' = 'ภาษาที่แสดง: ไทย (เปลี่ยนได้ด้วย -Lang ko|en|zh|ja|ru|th)'
    'dryrun_head' = 'ทดลองรัน: จะไม่ดาวน์โหลดหรือติดตั้งอะไร'
    'dryrun_plan' = 'ขั้นตอนที่จะทำ'
    'dryrun_1' = '1. ค้นหา adb (หากไม่มีจะดาวน์โหลด platform-tools ทางการของ Google ไปที่ %LOCALAPPDATA%\PadTools\platform-tools)'
    'dryrun_2' = '2. รออุปกรณ์ที่อนุญาตการดีบัก USB หนึ่งเครื่อง'
    'dryrun_3' = '3. ตรวจสอบแอป Google (หากไม่มีจะเปิด Play Store บนแท็บเล็ตให้)'
    'dryrun_4' = '4. ดาวน์โหลดและติดตั้ง: {0}'
    'dryrun_5' = '5. ไม่บังคับ (หลังยืนยัน): บทบาทผู้ช่วย Google + การอ่านหน้าจอ, ปิดใช้งาน Breeno, การแจ้งเตือน/ไวต์ลิสต์แบตเตอรี่ของ PadCTS'
    'dryrun_6' = '6. แสดงตารางสรุป PASS/FAIL/SKIP/UNKNOWN'
    'step_adb' = 'ตรวจหา ADB'
    'adb_using' = 'ใช้ adb: {0}'
    'adb_missing' = 'ไม่พบ ADB กำลังดาวน์โหลด Platform Tools ทางการของ Google (Windows)...'
    'adb_downloading' = 'กำลังดาวน์โหลด: {0}'
    'adb_extract' = 'กำลังแตกไฟล์ platform-tools ไปที่ {0}'
    'adb_download_failed' = 'ดาวน์โหลด platform-tools ไม่สำเร็จ: {0}'
    'adb_extract_failed' = 'แตกไฟล์ platform-tools ไม่สำเร็จ: {0}'
    'adb_still_missing' = 'แตกไฟล์แล้วแต่ยังไม่พบ adb.exe'
    'step_device' = 'ตรวจสอบอุปกรณ์ Android ที่เชื่อมต่อ'
    'device_waiting' = 'กำลังรออุปกรณ์... เชื่อมต่อแท็บเล็ตด้วย USB และเปิดการดีบัก USB'
    'device_unauthorized' = 'พบอุปกรณ์แล้วแต่ยังไม่อนุญาตการดีบัก USB ให้แตะ [อนุญาต] ในหน้าต่าง [อนุญาตการดีบัก USB?] บนแท็บเล็ต'
    'device_offline' = 'อุปกรณ์อยู่ในสถานะ offline ให้เสียบสาย USB ใหม่ หรือปิด-เปิดการดีบัก USB บนแท็บเล็ต'
    'device_multiple' = 'เชื่อมต่ออุปกรณ์หลายเครื่อง ({0}) กรุณาระบุ -Serial <id> หรือถอดอุปกรณ์อื่นออก'
    'device_none' = 'ไม่พบอุปกรณ์ที่อนุญาตภายใน 120 วินาที'
    'device_using' = 'ใช้อุปกรณ์: {0}'
    'step_google' = 'ตรวจสอบแอป Google'
    'google_missing' = 'ยังไม่ได้ติดตั้งแอป Google กำลังเปิด Play Store บนแท็บเล็ต...'
    'google_prompt' = 'ติดตั้งแอป Google บนแท็บเล็ต แล้วกด Enter ที่นี่เพื่อตรวจสอบอีกครั้ง'
    'google_retry_fail' = 'ตรวจสอบแล้ว {0} ครั้งแต่ยังไม่ได้ติดตั้งแอป Google'
    'google_enabling' = 'แอป Google ถูกปิดใช้งานอยู่ กำลังเปิดใช้งานอีกครั้ง...'
    'google_enable_failed' = 'เปิดใช้งานแอป Google ไม่สำเร็จ: {0}'
    'google_ok' = 'ติดตั้งแอป Google แล้ว'
    'step_download' = 'กำลังดาวน์โหลด {0} จาก GitHub'
    'downloading' = 'กำลังดาวน์โหลด: {0}'
    'api_failed' = 'คำขอ GitHub API ล้มเหลว ({0}): {1}'
    'no_apk' = 'ไม่พบไฟล์ APK สำหรับ {0} ({1})'
    'download_failed' = 'ดาวน์โหลด {0} ไม่สำเร็จ: {1}'
    'installing' = 'กำลังติดตั้ง {0} ({1}) ...'
    'install_ok' = 'ติดตั้ง {0} เสร็จแล้ว'
    'install_failed' = 'ติดตั้ง {0} ไม่สำเร็จ: {1}'
    'install_incompatible' = 'INSTALL_FAILED_UPDATE_INCOMPATIBLE ({0}): แอปที่ติดตั้งอยู่มีลายเซ็นไม่ตรงกัน กรุณาถอนการติดตั้ง (adb uninstall {0}) แล้วรันสคริปต์อีกครั้ง ข้อมูลของแอปนั้นจะถูกลบ'
    'install_coloros_note' = 'ระหว่างติดตั้ง หากหน้าจอแท็บเล็ตแสดงคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อน ให้กดผ่านบนหน้าจอได้เลย'
    'install_downgrade' = 'มี {0} เวอร์ชันใหม่กว่าติดตั้งอยู่แล้ว จึงข้ามการติดตั้งครั้งนี้และใช้เวอร์ชันเดิมต่อ (หากต้องการ v2.6.1 ให้รัน adb uninstall {1} แล้วรันสคริปต์อีกครั้ง)'
    'app_skipped' = 'ข้าม {0} (-{1})'
    'step_optional' = 'การตั้งค่า ADB แบบเลือกได้'
    'opt_ask_all' = 'ใช้การตั้งค่า ADB ที่ปลอดภัยและย้อนกลับได้ตอนนี้ไหม (บทบาทผู้ช่วย Google + การอ่านหน้าจอ, ปิดใช้งาน Breeno, การแจ้งเตือน/ไวต์ลิสต์แบตเตอรี่ของ PadCTS) [y/N]'
    'opt_skip' = 'ข้ามการตั้งค่า ADB แบบเลือกได้'
    'opt_skip_configure' = 'ข้ามการตั้งค่า ADB แบบเลือกได้ (-SkipConfigure)'
    'opt_ask_assistant' = 'ตั้ง Google เป็นผู้ช่วยเริ่มต้นและเปิดการอ่านหน้าจอไหม [Y/n]'
    'opt_assistant_done' = 'ตั้งบทบาทผู้ช่วย Google และการอ่านหน้าจอแล้ว'
    'opt_assistant_fail' = 'ใช้บทบาทผู้ช่วยไม่สำเร็จ: {0}'
    'opt_ask_breeno' = 'ปิดใช้งาน Breeno ไหม จำเป็นสำหรับการตรวจจับการกดแถบด้านล่างค้าง (การกดปุ่มเปิดปิดค้างทำงานได้โดยไม่ต้องมี Breeno) จะปิดใช้งานเท่านั้นไม่ได้ถอนการติดตั้ง [y/N]'
    'opt_breeno_done' = 'ปิดใช้งาน Breeno แล้ว'
    'opt_breeno_already' = 'Breeno ถูกปิดใช้งานอยู่แล้ว'
    'opt_breeno_absent' = 'อุปกรณ์นี้ไม่ได้ติดตั้ง Breeno'
    'opt_breeno_fail' = 'ปิดใช้งาน Breeno ไม่สำเร็จ: {0}'
    'opt_ask_notif' = 'อนุญาตสิทธิ์การแจ้งเตือนของ PadCTS และเพิ่มในไวต์ลิสต์แบตเตอรี่ไหม [Y/n]'
    'opt_notif_done' = 'อนุญาต POST_NOTIFICATIONS และเพิ่ม PadCTS ในไวต์ลิสต์แบตเตอรี่แล้ว'
    'opt_notif_partial' = 'ใช้การตั้งค่าการแจ้งเตือน/แบตเตอรี่เพียงบางส่วน: {0}'
    'opt_perm_monitor_hint' = 'สิทธิ์ไม่ถูกนำไปใช้ เปิด ''ปิดการเฝ้าติดตามสิทธิ์'' ในตัวเลือกนักพัฒนา (ColorOS 16+ โกลบอล: ''Disable system optimization'' อาจแสดงเฉพาะ UI ภาษาอังกฤษ) แล้วรันสคริปต์อีกครั้ง'
    'opt_note_system' = 'หมายเหตุ: สคริปต์นี้ไม่เปลี่ยนการตั้งค่าการปรับแต่งระดับระบบของ ColorOS หากตัวเฝ้าดูหยุดในเบื้องหลัง ให้ตรวจสอบการปรับแบตเตอรี่/เปิดอัตโนมัติของ PadCTS บนแท็บเล็ต'
    'step_summary' = 'สรุปการตั้งค่า'
    'col_item' = 'รายการ'
    'col_status' = 'สถานะ'
    'col_detail' = 'รายละเอียด'
    'item_adb' = 'ADB'
    'item_device' = 'การเชื่อมต่ออุปกรณ์'
    'item_google' = 'แอป Google'
    'item_kernelsu' = 'KernelSU v3.3.1'
    'item_shizuku' = 'Shizuku'
    'item_sharken' = 'Shark-en v2.6.1'
    'item_padcts' = 'PadCTS'
    'item_assistant' = 'บทบาทผู้ช่วย Google'
    'item_breeno' = 'ปิดใช้งาน Breeno'
    'item_notif' = 'การแจ้งเตือน / แบตเตอรี่'
    'detail_ok' = 'ปกติ'
    'detail_skipped_flag' = 'ข้าม (-{0})'
    'detail_skipped_configure' = 'ข้าม (-SkipConfigure)'
    'detail_not_installed' = 'ยังไม่ได้ติดตั้ง'
    'detail_version' = 'เวอร์ชัน {0}'
    'detail_wrong_version' = 'ติดตั้งแล้ว {0} ต้องการ {1}'
    'detail_disabled' = 'ปิดใช้งาน'
    'detail_breeno_disabled' = 'ปิดใช้งาน'
    'detail_breeno_enabled' = 'เปิดใช้งานอยู่'
    'detail_breeno_absent' = 'ยังไม่ได้ติดตั้ง'
    'detail_assistant_google' = 'Google'
    'detail_assistant_other' = 'แอปอื่น: {0}'
    'detail_notif_ok' = 'อนุญาตแล้ว + อยู่ในไวต์ลิสต์'
    'detail_notif_partial' = 'บางส่วน ({0})'
    'detail_unknown' = 'ตรวจสอบไม่สำเร็จ'
    'detail_declined' = 'ผู้ใช้ข้าม'
    'detail_device_ok' = 'อนุญาตแล้ว'
    'detail_google_ok' = 'ติดตั้งแล้ว'
    'detail_google_disabled' = 'ถูกปิดใช้งาน'
    'count_line' = 'การตรวจอัตโนมัติ: PASS {0} · FAIL {1} · SKIP {2} · UNKNOWN {3}'
    'all_ok' = 'การตรวจอัตโนมัติผ่านทั้งหมด'
    'some_attention' = 'มีรายการที่ต้องดูแลบนแท็บเล็ต (ดู FAIL/UNKNOWN ด้านบน)'
    'final_title' = 'ส่วนของ PC เสร็จแล้ว ขั้นต่อไปทำให้เสร็จบนแท็บเล็ต:'
    'final_1' = '1. หากมีหน้าต่าง [อนุญาตการดีบัก USB?] ให้แตะ [อนุญาต]'
    'final_2' = '2. เปิด Shizuku แล้วเริ่มทำงาน (การดีบักไร้สายหรือการเชื่อมต่อ USB)'
    'final_3' = '3. เปิด Shark-en ตรวจว่า Shizuku แสดง authorized แล้วเลือก Root manager เป็น KernelSU และแตะ [One-click root]'
    'final_4' = '4. หากทำ root ไม่สำเร็จ อย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองใหม่อีกครั้งเดียว'
    'final_5' = '5. ตัวจัดการ KernelSU → แท็บ [ซูเปอร์ยูสเซอร์] → อนุญาต PadCTS'
    'final_6' = '6. เปิด PadCTS → SETUP: ตั้งผู้ช่วย Google เปิดการอ่านหน้าจอ แล้วทดสอบใน TRIGGERS'
    'final_note' = 'ให้ใช้ KernelSU v3.3.1 ต่อไป (อย่าอัปเดตเป็น v3.3.2 ขึ้นไป) ไม่ต้องใช้ Zygisk Next / Vector / Ember'
    'fatal_error' = 'หยุดแล้ว: {0}'
    'temp_cleanup' = 'ลบโฟลเดอร์ชั่วคราวแล้ว: {0}'
  }
}

function Resolve-LangCode([string]$value) {
  if (-not $value) { return '' }
  $v = $value.Trim().ToLowerInvariant().Replace('_', '-')
  $base = $v.Split('-')[0]
  if ($base -eq 'zh') { return 'zh' }
  if ($Script:Supported -contains $base) { return $base }
  return ''
}

if ($Lang -and $Lang.Trim()) {
  $picked = Resolve-LangCode $Lang
  if ($picked) { $Script:LangCode = $picked }
} else {
  $auto = ''
  try { $auto = (Get-UICulture).TwoLetterISOLanguageName } catch { }
  if (-not $auto) { try { $auto = $PSUICulture } catch { } }
  if (-not $auto) { try { $auto = [string]$env:LANG } catch { } }
  $picked = Resolve-LangCode $auto
  if ($picked) { $Script:LangCode = $picked }
}

function T([string]$key) {
  $table = $L10N[$Script:LangCode]
  if ($table -and $table.ContainsKey($key)) { return [string]$table[$key] }
  return [string]$L10N['en'][$key]
}

function F([string]$key, [object[]]$items) {
  return [string]::Format((T $key), $items)
}

function Say([string]$text) { Write-Host $text }
function StepText([string]$text) { Write-Host ''; Write-Host ('== ' + $text) -ForegroundColor Cyan }
function Step([string]$key) { StepText (T $key) }
function Info([string]$text) { Write-Host ('   ' + $text) }
function Warn([string]$text) { Write-Host ('!  ' + $text) -ForegroundColor Yellow }
function Err([string]$text) { Write-Host ('X  ' + $text) -ForegroundColor Red }

# One guidance line when pm grant / appops did not take effect. On a global ColorOS 16+ ROM the
# permission-monitoring switch is renamed 'Disable system optimization' and may only show in an
# English UI.
function Show-PermHint {
  if (-not $Script:PermHintShown) {
    $Script:PermHintShown = $true
    Warn (T 'opt_perm_monitor_hint')
  }
}

function Ask-YesNo([string]$key, [bool]$defaultYes) {
  if ($Yes) { return $true }
  $answer = ''
  try { $answer = [string](Read-Host ((T $key) + ' ')) } catch { $answer = '' }
  $a = $answer.Trim().ToLowerInvariant()
  if ($a -eq '') { return $defaultYes }
  if ($a -eq 'y' -or $a -eq 'yes') { return $true }
  if ($a -eq 'n' -or $a -eq 'no') { return $false }
  return $defaultYes
}

function Wait-Enter([string]$key) {
  try { Read-Host (T $key) | Out-Null } catch { Start-Sleep -Seconds 2 }
}

function Invoke-Adb {
  param([string[]]$CmdArgs)
  $all = @($Script:AdbPrefix) + $CmdArgs
  # Windows PowerShell 5.1 wraps a native command's stderr in ErrorRecords when it is redirected
  # with 2>&1, and under $ErrorActionPreference = 'Stop' the first stderr line ends the script
  # (adb writes its daemon-start and install-failure messages to stderr). Relax the preference
  # for this call only (function scope) and flatten the records back to plain text.
  $ErrorActionPreference = 'Continue'
  $raw = @(& $Script:AdbPath @all 2>&1)
  $code = $LASTEXITCODE
  $lines = @()
  foreach ($item in $raw) {
    if ($item -is [System.Management.Automation.ErrorRecord]) {
      $lines += [string]$item.Exception.Message
    } else {
      $lines += [string]$item
    }
  }
  return [PSCustomObject]@{ Code = $code; Text = (($lines -join "`n").Trim()) }
}

function Test-Installed([string]$pkg) {
  $r = Invoke-Adb @('shell', 'pm', 'list', 'packages', '--user', '0', $pkg)
  if ($r.Code -ne 0) { return $false }
  return (($r.Text -split "`r?`n") -contains ('package:' + $pkg))
}

function Test-Disabled([string]$pkg) {
  $r = Invoke-Adb @('shell', 'pm', 'list', 'packages', '-d', '--user', '0', $pkg)
  if ($r.Code -ne 0) { return $false }
  return (($r.Text -split "`r?`n") -contains ('package:' + $pkg))
}

function Get-VersionName([string]$pkg) {
  $r = Invoke-Adb @('shell', 'dumpsys', 'package', $pkg)
  if ($r.Text -match 'versionName=([^\s]+)') { return [string]$Matches[1] }
  return ''
}

function Get-AssistantHolder {
  $r = Invoke-Adb @('shell', 'cmd', 'role', 'get-role-holders', '--user', '0', 'android.app.role.ASSISTANT')
  if ($r.Code -eq 0 -and $r.Text -match 'com\.google\.android\.googlequicksearchbox') { return 'google' }
  $r2 = Invoke-Adb @('shell', 'settings', '--user', '0', 'get', 'secure', 'assistant')
  if ($r2.Code -eq 0 -and $r2.Text -match '^com\.google\.android\.googlequicksearchbox/') { return 'google' }
  $other = ''
  if ($r.Code -eq 0 -and $r.Text) { $other = ([string]$r.Text).Split("`n")[0].Trim() }
  if (-not $other -and $r2.Code -eq 0) { $other = ([string]$r2.Text).Trim() }
  if (-not $other) { return 'unknown' }
  return $other
}

function Test-NotifBattery {
  $notif = $false
  $batt = $false
  $r = Invoke-Adb @('shell', 'dumpsys', 'package', $PadCtsPkg)
  if ($r.Text -match 'android\.permission\.POST_NOTIFICATIONS:\s*granted=true') { $notif = $true }
  $r2 = Invoke-Adb @('shell', 'dumpsys', 'deviceidle', 'whitelist')
  if ($r2.Text -match 'dev\.warage\.padcts') { $batt = $true }
  return [PSCustomObject]@{ Notif = $notif; Batt = $batt }
}

function Find-Adb {
  $cmd = Get-Command adb.exe -ErrorAction SilentlyContinue
  if (-not $cmd) { $cmd = Get-Command adb -ErrorAction SilentlyContinue }
  if ($cmd) { return [string]$cmd.Source }
  $roots = @()
  if ($env:LOCALAPPDATA) { $roots += (Join-Path $env:LOCALAPPDATA 'PadTools\platform-tools') }
  $roots += 'C:\platform-tools'
  foreach ($r in $roots) {
    $p = Join-Path $r 'adb.exe'
    if (Test-Path -LiteralPath $p) { return $p }
  }
  return $null
}

function Download-File([string]$url, [string]$out) {
  Invoke-WebRequest -Uri $url -OutFile $out -UseBasicParsing -TimeoutSec 300
}

function Install-PlatformTools {
  Step 'step_adb'
  Info (T 'adb_missing')
  $base = ''
  if ($env:LOCALAPPDATA) { $base = Join-Path $env:LOCALAPPDATA 'PadTools' } else { $base = 'C:\PadTools' }
  try {
    if (-not (Test-Path -LiteralPath $base)) { New-Item -ItemType Directory -Path $base -Force | Out-Null }
    if (-not $Script:TempCreated) { New-Item -ItemType Directory -Path $TempRoot -Force | Out-Null; $Script:TempCreated = $true }
    $zip = Join-Path $TempRoot 'platform-tools-latest-windows.zip'
    Info (F 'adb_downloading' @($PlatformToolsZip))
    try { Download-File $PlatformToolsZip $zip }
    catch { throw (F 'adb_download_failed' @($_.Exception.Message)) }
    Info (F 'adb_extract' @($base))
    try { Expand-Archive -LiteralPath $zip -DestinationPath $base -Force }
    catch {
      if (-not (Test-Path -LiteralPath (Join-Path $base 'platform-tools\adb.exe'))) {
        throw (F 'adb_extract_failed' @($_.Exception.Message))
      }
    }
    $adb = Join-Path $base 'platform-tools\adb.exe'
    if (-not (Test-Path -LiteralPath $adb)) { throw (T 'adb_still_missing') }
    return $adb
  } catch {
    Err $_.Exception.Message
    return $null
  }
}

function Wait-Device {
  Step 'step_device'
  $deadline = (Get-Date).AddSeconds(120)
  $warnedUnauth = $false
  $warnedWait = $false
  $warnedOffline = $false
  while ((Get-Date) -lt $deadline) {
    $r = Invoke-Adb @('devices')
    $devs = @()
    $unauth = 0
    $offline = 0
    if ($r.Code -eq 0) {
      foreach ($line in ($r.Text -split "`r?`n")) {
        if ($line -match '^\s*(\S+)\s+device\s*$') { $devs += [string]$Matches[1] }
        elseif ($line -match '^\s*(\S+)\s+unauthorized\s*$') { $unauth++ }
        elseif ($line -match '^\s*(\S+)\s+offline\s*$') { $offline++ }
      }
    }
    if ($Serial) {
      # -Serial picks one device: never fall back to a different single device, or every later
      # adb -s <Serial> call would fail.
      if ($devs -contains $Serial) { return $Serial }
    } else {
      if ($devs.Count -eq 1) { return $devs[0] }
      if ($devs.Count -gt 1) { throw (F 'device_multiple' @(($devs -join ', '))) }
    }
    if ($unauth -gt 0) {
      if (-not $warnedUnauth) { Warn (T 'device_unauthorized'); $warnedUnauth = $true }
    } elseif ($offline -gt 0) {
      if (-not $warnedOffline) { Warn (T 'device_offline'); $warnedOffline = $true }
    } elseif (-not $warnedWait) {
      Info (T 'device_waiting')
      $warnedWait = $true
    }
    Start-Sleep -Seconds 3
  }
  throw (T 'device_none')
}

function Ensure-Google {
  Step 'step_google'
  $attempts = 0
  while (-not (Test-Installed $GooglePkg)) {
    $attempts++
    if ($attempts -gt 10) {
      Warn (F 'google_retry_fail' @(10))
      return $false
    }
    Warn (T 'google_missing')
    $null = Invoke-Adb @('shell', 'am', 'start', '--user', '0', '-a', 'android.intent.action.VIEW', '-d', ('market://details?id=' + $GooglePkg), '-p', 'com.android.vending')
    Wait-Enter 'google_prompt'
    Start-Sleep -Seconds 1
  }
  if (Test-Disabled $GooglePkg) {
    Info (T 'google_enabling')
    $e = Invoke-Adb @('shell', 'pm', 'enable', '--user', '0', $GooglePkg)
    if ($e.Code -ne 0 -or (Test-Disabled $GooglePkg)) {
      Warn (F 'google_enable_failed' @($e.Text))
    }
  }
  Info (T 'google_ok')
  return $true
}

function Find-ReleaseApkAsset([object[]]$releases) {
  # Prefer a published stable release (prerelease = false), newest first by published_at; only
  # fall back to prereleases when the repository publishes nothing but prereleases (WaraGe/PadCTS,
  # WaraGe/PadFont). Without this the newest experimental prerelease wins by list order — e.g.
  # Shark-en's "exp-…-preview" build instead of the stable Shark-en release.
  $usable = @($releases | Where-Object { $_ -and (-not $_.draft) -and $_.assets })
  $ordered = @($usable | Where-Object { -not $_.prerelease } | Sort-Object -Property published_at -Descending)
  $ordered += @($usable | Where-Object { $_.prerelease } | Sort-Object -Property published_at -Descending)
  foreach ($r in $ordered) {
    foreach ($a in @($r.assets)) {
      $n = [string]$a.name
      if ($n -match '(?i)\.apk$' -and $n -notmatch '(?i)unsigned') {
        return [PSCustomObject]@{ Tag = [string]$r.tag_name; Name = $n; Url = [string]$a.browser_download_url }
      }
    }
  }
  return $null
}

function Get-ReleaseApk([string]$repo, [string]$tag) {
  $url = ''
  if ($tag) { $url = $ApiBase + '/repos/' + $repo + '/releases/tags/' + $tag }
  else { $url = $ApiBase + '/repos/' + $repo + '/releases?per_page=10' }
  try {
    # Invoke-RestMethod in Windows PowerShell 5.1 can keep JSON arrays wrapped as a single
    # Object[] inside @(...), hiding .draft/.assets. Parse raw JSON and flatten explicitly.
    $resp = Invoke-WebRequest -Uri $url -Headers $Headers -UseBasicParsing -TimeoutSec 30
    $parsed = ConvertFrom-Json -InputObject ([string]$resp.Content)
    $rels = @()
    foreach ($item in $parsed) {
      if ($null -eq $item) { continue }
      if ($item -is [System.Array]) {
        foreach ($sub in $item) { if ($null -ne $sub) { $rels += $sub } }
      } else {
        $rels += $item
      }
    }
  } catch {
    throw (F 'api_failed' @($url, $_.Exception.Message))
  }
  $hit = Find-ReleaseApkAsset $rels
  if ($hit) { return $hit }
  $which = 'latest'
  if ($tag) { $which = $tag }
  throw (F 'no_apk' @($repo, $which))
}

function Install-Apk([string]$apkPath, [string]$label, [string]$pkg) {
  Info (F 'installing' @($label, (Split-Path $apkPath -Leaf)))
  $r = Invoke-Adb @('install', '-r', $apkPath)
  if ($r.Code -eq 0 -and $r.Text -notmatch '(?i)Failure') {
    Info (F 'install_ok' @($label))
    return $true
  }
  if ($r.Text -match 'INSTALL_FAILED_VERSION_DOWNGRADE') {
    Warn (F 'install_downgrade' @($label, $pkg))
  } elseif ($r.Text -match 'INSTALL_FAILED_UPDATE_INCOMPATIBLE') {
    Err (F 'install_incompatible' @($pkg))
  } else {
    Err (F 'install_failed' @($label, $r.Text))
  }
  return $false
}

function Install-FromRelease([string]$label, [string]$repo, [string]$tag, [string]$pkg, [string]$key) {
  StepText (F 'step_download' @($label))
  try {
    $rel = Get-ReleaseApk $repo $tag
    $dest = Join-Path $TempRoot $rel.Name
    Info (F 'downloading' @($rel.Name))
    try { Download-File $rel.Url $dest }
    catch { throw (F 'download_failed' @($rel.Name, $_.Exception.Message)) }
    $ok = Install-Apk $dest $label $pkg
    if ($ok) { $Script:Install[$key] = 'PASS' } else { $Script:Install[$key] = 'FAIL' }
  } catch {
    Err $_.Exception.Message
    $Script:Install[$key] = 'FAIL'
  }
}

function Configure-Optional {
  Step 'step_optional'
  if ($SkipConfigure) {
    Info (T 'opt_skip_configure')
    $Script:Opt.assistantDetail = T 'detail_skipped_configure'
    $Script:Opt.breenoDetail = T 'detail_skipped_configure'
    $Script:Opt.notifDetail = T 'detail_skipped_configure'
    return
  }
  $run = $false
  if ($ConfigureAssistant) {
    $run = $true
  } else {
    $run = Ask-YesNo 'opt_ask_all' $false
  }
  if (-not $run) {
    Info (T 'opt_skip')
    $Script:Opt.assistantDetail = T 'detail_declined'
    $Script:Opt.breenoDetail = T 'detail_declined'
    $Script:Opt.notifDetail = T 'detail_declined'
    Warn (T 'opt_note_system')
    return
  }

  if (Ask-YesNo 'opt_ask_assistant' $true) {
    $role = Invoke-Adb @('shell', 'cmd', 'role', 'add-role-holder', '--user', '0', 'android.app.role.ASSISTANT', $GooglePkg)
    $null = Invoke-Adb @('shell', 'settings', '--user', '0', 'put', 'secure', 'assist_structure_enabled', '1')
    $null = Invoke-Adb @('shell', 'settings', '--user', '0', 'put', 'secure', 'assist_screenshot_enabled', '1')
    $null = Invoke-Adb @('shell', 'cmd', 'appops', 'set', '--user', '0', $GooglePkg, 'READ_SCREEN_CONTEXT', 'allow')
    $screenOp = Invoke-Adb @('shell', 'cmd', 'appops', 'get', '--user', '0', $GooglePkg, 'READ_SCREEN_CONTEXT')
    if ($role.Code -eq 0) {
      $Script:Opt.assistant = 'PASS'
      Info (T 'opt_assistant_done')
      if ($screenOp.Code -ne 0 -or $screenOp.Text -notmatch 'READ_SCREEN_CONTEXT:\s*allow') { Show-PermHint }
    } else {
      $Script:Opt.assistant = 'FAIL'
      $Script:Opt.assistantDetail = (F 'opt_assistant_fail' @($role.Text))
      Err $Script:Opt.assistantDetail
      Show-PermHint
    }
  } else {
    $Script:Opt.assistantDetail = T 'detail_declined'
  }

  if (-not (Test-Installed $BreenoPkg)) {
    Info (T 'opt_breeno_absent')
    $Script:Opt.breeno = 'SKIP'
    $Script:Opt.breenoDetail = T 'detail_breeno_absent'
  } elseif (Test-Disabled $BreenoPkg) {
    $Script:Opt.breeno = 'PASS'
    $Script:Opt.breenoDetail = T 'opt_breeno_already'
    Info (T 'opt_breeno_already')
  } elseif (Ask-YesNo 'opt_ask_breeno' $false) {
    $d = Invoke-Adb @('shell', 'pm', 'disable-user', '--user', '0', $BreenoPkg)
    if ($d.Code -eq 0 -and (Test-Disabled $BreenoPkg)) {
      $Script:Opt.breeno = 'PASS'
      Info (T 'opt_breeno_done')
    } else {
      $Script:Opt.breeno = 'FAIL'
      $Script:Opt.breenoDetail = (F 'opt_breeno_fail' @($d.Text))
      Err $Script:Opt.breenoDetail
    }
  } else {
    $Script:Opt.breenoDetail = T 'detail_declined'
  }

  if (Ask-YesNo 'opt_ask_notif' $true) {
    $null = Invoke-Adb @('shell', 'pm', 'grant', '--user', '0', $PadCtsPkg, 'android.permission.POST_NOTIFICATIONS')
    $null = Invoke-Adb @('shell', 'dumpsys', 'deviceidle', 'whitelist', ('+' + $PadCtsPkg))
    $nb = Test-NotifBattery
    if ($nb.Notif -and $nb.Batt) {
      $Script:Opt.notif = 'PASS'
      Info (T 'opt_notif_done')
    } else {
      $Script:Opt.notif = 'FAIL'
      $missing = @()
      if (-not $nb.Notif) { $missing += 'POST_NOTIFICATIONS' }
      if (-not $nb.Batt) { $missing += 'deviceidle whitelist' }
      $Script:Opt.notifDetail = (F 'opt_notif_partial' @(($missing -join ', ')))
      Warn $Script:Opt.notifDetail
      if (-not $nb.Notif) { Show-PermHint }
    }
  } else {
    $Script:Opt.notifDetail = T 'detail_declined'
  }
  Warn (T 'opt_note_system')
}

function New-Row([string]$item, [string]$status, [string]$detail) {
  return [PSCustomObject]@{ Item = $item; Status = $status; Detail = $detail }
}

function App-Row([string]$itemKey, [bool]$skipped, [string]$flagName, [string]$pkg, [string]$regex, [string]$expected) {
  if ($skipped) { return New-Row (T $itemKey) 'SKIP' (F 'detail_skipped_flag' @('-' + $flagName)) }
  try {
    if (-not (Test-Installed $pkg)) { return New-Row (T $itemKey) 'FAIL' (T 'detail_not_installed') }
    $v = Get-VersionName $pkg
    if ($regex) {
      if (-not $v) { return New-Row (T $itemKey) 'UNKNOWN' (T 'detail_unknown') }
      if ($v -notmatch $regex) { return New-Row (T $itemKey) 'FAIL' (F 'detail_wrong_version' @($v, $expected)) }
    }
    if ($v) { return New-Row (T $itemKey) 'PASS' (F 'detail_version' @($v)) }
    return New-Row (T $itemKey) 'PASS' (T 'detail_ok')
  } catch {
    return New-Row (T $itemKey) 'UNKNOWN' (T 'detail_unknown')
  }
}

function Build-Summary {
  $rows = @()
  $adbOk = $false
  if ($Script:AdbPath) { $adbOk = (Test-Path -LiteralPath $Script:AdbPath) }
  if ($adbOk) { $rows += New-Row (T 'item_adb') 'PASS' (T 'detail_ok') }
  else { $rows += New-Row (T 'item_adb') 'FAIL' (T 'detail_unknown') }

  if (-not $adbOk -or -not $Script:DeviceOk) {
    if ($adbOk) { $rows += New-Row (T 'item_device') 'FAIL' (T 'detail_unknown') }
    else { $rows += New-Row (T 'item_device') 'UNKNOWN' (T 'detail_unknown') }
    foreach ($k in @('item_google', 'item_kernelsu', 'item_shizuku', 'item_sharken', 'item_padcts', 'item_assistant', 'item_breeno', 'item_notif')) {
      $rows += New-Row (T $k) 'UNKNOWN' (T 'detail_unknown')
    }
    return $rows
  }

  $rows += New-Row (T 'item_device') 'PASS' (T 'detail_device_ok')

  try {
    if (-not (Test-Installed $GooglePkg)) { $rows += New-Row (T 'item_google') 'FAIL' (T 'detail_not_installed') }
    elseif (Test-Disabled $GooglePkg) { $rows += New-Row (T 'item_google') 'FAIL' (T 'detail_google_disabled') }
    else { $rows += New-Row (T 'item_google') 'PASS' (T 'detail_google_ok') }
  } catch {
    $rows += New-Row (T 'item_google') 'UNKNOWN' (T 'detail_unknown')
  }

  $rows += App-Row 'item_kernelsu' ([bool]$SkipKernelSU) 'SkipKernelSU' $KernelSuPkg '(?<![0-9])3\.3\.1(?![0-9])' '3.3.1'
  $rows += App-Row 'item_shizuku' ([bool]$SkipShizuku) 'SkipShizuku' $ShizukuPkg '' ''
  $rows += App-Row 'item_sharken' ([bool]$SkipShark) 'SkipShark' $SharkEnPkg '(?<![0-9])2\.6\.1(?![0-9])' '2.6.1'
  $rows += App-Row 'item_padcts' $false '' $PadCtsPkg '' ''

  if ($Script:Opt.assistant -eq 'SKIP') {
    $d = $Script:Opt.assistantDetail
    if (-not $d) { $d = T 'detail_declined' }
    $rows += New-Row (T 'item_assistant') 'SKIP' $d
  } else {
    try {
      $who = Get-AssistantHolder
      if ($who -eq 'google') {
        $rows += New-Row (T 'item_assistant') 'PASS' (T 'detail_assistant_google')
      } elseif ($Script:Opt.assistant -eq 'FAIL') {
        $d = $Script:Opt.assistantDetail
        if (-not $d) { $d = T 'detail_unknown' }
        $rows += New-Row (T 'item_assistant') 'FAIL' $d
      } else {
        $rows += New-Row (T 'item_assistant') 'FAIL' (F 'detail_assistant_other' @($who))
      }
    } catch {
      $rows += New-Row (T 'item_assistant') 'UNKNOWN' (T 'detail_unknown')
    }
  }

  try {
    if (-not (Test-Installed $BreenoPkg)) {
      $rows += New-Row (T 'item_breeno') 'SKIP' (T 'detail_breeno_absent')
    } elseif (Test-Disabled $BreenoPkg) {
      $rows += New-Row (T 'item_breeno') 'PASS' (T 'detail_breeno_disabled')
    } elseif ($Script:Opt.breeno -eq 'SKIP') {
      $d = $Script:Opt.breenoDetail
      if (-not $d) { $d = T 'detail_declined' }
      $rows += New-Row (T 'item_breeno') 'SKIP' $d
    } elseif ($Script:Opt.breeno -eq 'FAIL') {
      $d = $Script:Opt.breenoDetail
      if (-not $d) { $d = T 'detail_unknown' }
      $rows += New-Row (T 'item_breeno') 'FAIL' $d
    } else {
      $rows += New-Row (T 'item_breeno') 'FAIL' (T 'detail_breeno_enabled')
    }
  } catch {
    $rows += New-Row (T 'item_breeno') 'UNKNOWN' (T 'detail_unknown')
  }

  if ($Script:Opt.notif -eq 'SKIP') {
    $d = $Script:Opt.notifDetail
    if (-not $d) { $d = T 'detail_declined' }
    $rows += New-Row (T 'item_notif') 'SKIP' $d
  } else {
    try {
      $nb = Test-NotifBattery
      if ($nb.Notif -and $nb.Batt) {
        $rows += New-Row (T 'item_notif') 'PASS' (T 'detail_notif_ok')
      } else {
        $d = $Script:Opt.notifDetail
        if (-not $d) {
          $missing = @()
          if (-not $nb.Notif) { $missing += 'POST_NOTIFICATIONS' }
          if (-not $nb.Batt) { $missing += 'deviceidle whitelist' }
          $d = F 'detail_notif_partial' @(($missing -join ', '))
        }
        $rows += New-Row (T 'item_notif') 'FAIL' $d
      }
    } catch {
      $rows += New-Row (T 'item_notif') 'UNKNOWN' (T 'detail_unknown')
    }
  }
  return $rows
}

function Show-Summary {
  Step 'step_summary'
  $rows = @(Build-Summary)
  $table = $rows | Format-Table -AutoSize -Property @{ Label = (T 'col_item'); Expression = { $_.Item } }, @{ Label = (T 'col_status'); Expression = { $_.Status } }, @{ Label = (T 'col_detail'); Expression = { $_.Detail } } | Out-String -Width 200
  Write-Host $table
  $p = @($rows | Where-Object { $_.Status -eq 'PASS' }).Count
  $f = @($rows | Where-Object { $_.Status -eq 'FAIL' }).Count
  $s = @($rows | Where-Object { $_.Status -eq 'SKIP' }).Count
  $u = @($rows | Where-Object { $_.Status -eq 'UNKNOWN' }).Count
  Info (F 'count_line' @($p, $f, $s, $u))
  if (($f + $u) -eq 0) { Info (T 'all_ok') } else { Warn (T 'some_attention') }
}

function Show-FinalSteps {
  StepText (T 'final_title')
  Info (T 'final_1')
  Info (T 'final_2')
  Info (T 'final_3')
  Info (T 'final_4')
  Info (T 'final_5')
  Info (T 'final_6')
  Warn (T 'final_note')
}

Write-Host ''
Write-Host ('=== ' + (T 'title') + ' ===') -ForegroundColor Cyan
Info (T 'lang_note')

if ($DryRun) {
  Warn (T 'dryrun_head')
  Step 'dryrun_plan'
  Info (T 'dryrun_1')
  Info (T 'dryrun_2')
  Info (T 'dryrun_3')
  $labels = @()
  if (-not $SkipKernelSU) { $labels += 'KernelSU v3.3.1' }
  if (-not $SkipShizuku) { $labels += 'Shizuku' }
  if (-not $SkipShark) { $labels += 'Shark-en v2.6.1' }
  $labels += 'PadCTS'
  if ($InstallPadFont) { $labels += 'PadFont' }
  Info (F 'dryrun_4' @(($labels -join ', ')))
  Info (T 'dryrun_5')
  Info (T 'dryrun_6')
} else {
  try {
    $Script:AdbPath = Find-Adb
    if ($Script:AdbPath) {
      Step 'step_adb'
      Info (F 'adb_using' @($Script:AdbPath))
    } else {
      $Script:AdbPath = Install-PlatformTools
    }

    if (-not $Script:AdbPath) {
      throw (T 'adb_still_missing')
    }

    $picked = Wait-Device
    if (-not $Serial) { $Serial = $picked }
    if ($Serial) { $Script:AdbPrefix = @('-s', $Serial) }
    $Script:DeviceOk = $true
    Info (F 'device_using' @($Serial))

    if (-not $Script:TempCreated) {
      New-Item -ItemType Directory -Path $TempRoot -Force | Out-Null
      $Script:TempCreated = $true
    }

    $googleOk = Ensure-Google

    Info (T 'install_coloros_note')

    if ($SkipKernelSU) {
      Info (F 'app_skipped' @('KernelSU v3.3.1', 'SkipKernelSU'))
    } else {
      Install-FromRelease 'KernelSU v3.3.1' 'tiann/KernelSU' 'v3.3.1' $KernelSuPkg 'kernelsu'
    }
    if ($SkipShizuku) {
      Info (F 'app_skipped' @('Shizuku', 'SkipShizuku'))
    } else {
      Install-FromRelease 'Shizuku' 'RikkaApps/Shizuku' '' $ShizukuPkg 'shizuku'
    }
    if ($SkipShark) {
      Info (F 'app_skipped' @('Shark-en v2.6.1', 'SkipShark'))
    } else {
      Install-FromRelease 'Shark-en v2.6.1' 'kpgc10kai/Shark-en' 'v2.6.1' $SharkEnPkg 'sharken'
    }
    Install-FromRelease 'PadCTS' 'WaraGe/PadCTS' '' $PadCtsPkg 'padcts'
    if ($InstallPadFont) {
      Install-FromRelease 'PadFont' 'WaraGe/PadFont' '' $PadFontPkg 'padfont'
    }

    Configure-Optional

    if (-not $googleOk) {
      Warn (T 'some_attention')
    }
  } catch {
    Err (F 'fatal_error' @($_.Exception.Message))
  } finally {
    Show-Summary
    if ($Script:DeviceOk) { Show-FinalSteps }
    if ($Script:TempCreated -and (Test-Path -LiteralPath $TempRoot)) {
      Remove-Item -LiteralPath $TempRoot -Recurse -Force -ErrorAction SilentlyContinue
      Info (F 'temp_cleanup' @($TempRoot))
    }
  }
}
