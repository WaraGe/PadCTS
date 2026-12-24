# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="108" align="right" alt="PadCTS 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 서클 투 서치(Circle to Search)와 제미나이를 실행하는** 경량 안드로이드 앱입니다.

- **Xposed · Vector · Zygisk · 런처 훅 전부 없음** — `system_server` 안에 들어가는 훅(Vector/Zygisk)은 이 태블릿에서 `oplus.fg` `DeadObjectException` 소프트 리부트 크래시를 일으켰습니다. PadCTS는 그 계열 코드를 완전히 배제했어요.
- **최소 권한** — `INTERNET` · `READ_LOGS` · `WRITE_SECURE_SETTINGS` · 접근성 권한 없음. 선택형 Breeno 로그 감시용 `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS` 3개만 요청합니다. 루트는 오직 `su -c` 명령 실행에만 사용해요.
- **빠른 설정 타일 2종** — `서클 투 서치 (CTS)`, `제미나이`. 누르면 알림 패널이 접힌 뒤 실행됩니다.
- **원클릭 설정 & 순정 복구** — Google 기본 어시스턴트 지정, 화면 읽기(Assistant can see the screen), Breeno 비활성화/복원, HeyTap 앱스토어 보호 점검. 바꾸기 전 값은 `/data/adb/padcts/backup.env`에 자동 백업합니다.
- **선택형 Breeno 로그 감시 (기본 꺼짐)** — `su`로 `logcat -b system`을 읽어 하단 바 길게 누르기·전원 버튼 길게 누르기를 감지해 각각 CTS/제미나이를 실행합니다. **ADB `READ_LOGS` 재승인 불필요**, 알림에서 한 번에 끄기. 감시를 켜면 **상주(워밍업) 헬퍼**(`padcts.sh warm`, 단일 `app_process`)가 `IVoiceInteractionManagerService` 바인더를 미리 잡아 두어, 감지 순간 파이프 한 줄로 바로 호출합니다(감시 끄기·세대 교체 시 파이프 EOF + `warm.pid` 검증으로 고아 없이 종료).
- **최근 앱 숨기기 토글 (기본 꺼짐)** — `RECENTS` 카드에서 PadCTS 화면의 작업을 최근 앱(작업 전환) 목록에서 숨깁니다(`ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents`). 루트·훅 없이 이 화면의 작업에만 적용하고, 타일 트램폴린(`TriggerActivity`) 태스크는 건드리지 않습니다.
- **앱 아이콘 5종 선택 (v0.2.1)** — `ICON · 앱 아이콘` 카드의 미리보기 5종(**앰버**·**인디고**·**오로라**·**티타늄**·**바이올렛**) 중 하나를 누르면 `<activity-alias>` 5개를 `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)`으로 전환해 런처 아이콘을 바꿉니다. 선택한 별칭을 먼저 켜고 나머지 4개를 꺼서 아이콘이 사라지는 순간이 없고, 선택값은 `ui` SharedPreferences(`icon`)에 저장됩니다. 전환 중 `MainActivity` 작업(`taskId`)·타일·`TriggerActivity`·감시 서비스는 그대로 유지됩니다.
- **6개 언어 지원 (v0.2.2)** — 앱 UI 전체를 **한국어·English·中文·日本語·Русский·ไทย** 6개 언어로 제공합니다. `LANGUAGE · 언어` 카드에서 `자동 (기기 언어)` 또는 6개 언어를 각 언어명으로 골라 바로 바꿀 수 있고(`ui` SharedPreferences의 `lang` 키), 자동은 기기 로케일을 따르며 **미지원 언어는 English로 폴백**합니다(`zh-CN`/`zh-TW`는 모두 `zh`). 순수 Java `Lang.java`에 번역 테이블을 중앙화했고, 빠른 설정 타일 라벨(v0.2.3부터 앱 언어 반영)·알림·토스트까지 로컬라이즈됩니다. GitHub 문서도 5개 언어 번역을 추가했습니다.
- UI/UX는 Ember의 디자인 시스템(시맨틱 `op_*` 팔레트, **다크 기본 + 라이트 토글**, 둥근 카드 20dp, 상태 필, 콜아웃)을 계승했고, 아이콘은 PadFont와 쌍을 이루는 커스텀 아이콘(옵시디언 타일 + 앰버 끊긴 링 + 4각 별)에 4종 변형을 더했습니다.
- **인터랙티브 STATUS 체크리스트 (v0.2)** — STATUS 카드 상단에 `N/7 준비됨` 배지, 9개 항목(임시 루팅·알림 권한·Google 앱·기본 어시스턴트·화면 읽기·Breeno·HeyTap 앱스토어·Breeno 로그 감시·빠른 호출 `대기 중/꺼짐`)을 **탭하면 그 항목만 바로 재검사**(리플 + `확인 중…` + 결과 콜아웃). 부족한 항목은 고치는 방법으로 연결: 알림 권한은 탭 한 번으로 권한 요청 또는 앱 알림 설정(`ACTION_APP_NOTIFICATION_SETTINGS`) 이동, HeyTap 앱스토어는 앱 설정 열기, su 실패는 Shark-en/KernelSU 안내.
- **호출 소요 시간 + 경로 표시 (v0.2)** — 원탭 테스트·타일 결과 콜아웃과 마지막 실행 기록에 실제 호출 시간(ms)과 경로(`빠른 호출` / `기본 호출` / `폴백`)를 표시합니다(예: `제미나이 호출 완료 · 12ms (빠른 호출)`).

버전: **v0.3.3** (실기기 검증 전 prerelease · Shark-en을 디시 가이드 확인 버전 v2.6.1로 고정 · ColorOS 보안 경고/슬라이드 인증 안내 추가)

> 버전 규칙(v0.2부터): 뒷자리가 10을 넘으면 올림하고 끝 `.0`은 생략합니다. `v0.1.12`(versionCode 13) → `v0.2`(14) → `v0.2.1`(15) → `v0.2.2`(16) → `v0.2.3`(17) → `v0.2.4`(18) → `v0.2.5`(19) → `v0.2.6`(20) → `v0.2.7`(21) → `v0.2.8`(22) → `v0.2.9`(23) → `v0.2.10`(24) → **`v0.3`(25)** → **`v0.3.1`(26)** → **`v0.3.2`(27)** → **`v0.3.3`(28)**.

---

## Ember · OPD2515_CST와 뭐가 다른가요?

| | **PadCTS (이 앱)** | Ember (+ Zygisk Next · Vector) | OPD2515_CST (비루팅 대안) |
|---|---|---|---|
| 임시 루팅 필요 | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ 불필요 |
| system_server · 런처 훅 | **❌ 없음 (훅 0개)** | ✅ Zygisk Next · Vector · Ember 런처 훅 | ❌ 없음 (무선 디버깅·접근성) |
| 하단 바 길게 누르기 | Breeno 로그 감지 (Breeno 비활성화 필요) | 런처 훅으로 직접 가로채기 | 접근성 서비스 |
| 전원 버튼 길게 누르기 | 전원 로그 감지 | 런처 훅 | 접근성 서비스 |
| 크래시 위험 | 낮음 (`su` 전용, 훅 0개) | 이 태블릿에서 `system_server DeadObjectException` 소프트 리부팅 크래시 발생 | 낮음 |
| CTS · 제미나이 호출 | `su` → `showSessionFromSession` 직접 호출 + 상주 워밍업 헬퍼 | 훅 + Vector | 무선 디버깅·접근성 |
| 필요한 권한 | 3개 (알림·포그라운드 서비스) · `INTERNET` 없음 | 다수 + 모듈 | 접근성·알림 등 |

> Ember는 Zygisk Next · Vector · Ember 런처 훅을 `system_server`와 런처에 주입해 하단 바 길게 누르기를 가로채지만, 이 태블릿에서는 그 방식이 `system_server DeadObjectException(oplus.fg)` 소프트 리부팅 크래시를 일으켰습니다. **PadCTS는 그 계열 코드를 전부 빼고 `su`(KernelSU)와 안전한 Breeno/전원 버튼 로그 감지만으로 CTS와 제미나이를 직접 호출합니다.** 그래서 Ember 런처 훅 크래시 걱정을 줄일 수 있어요.
>
> **Zygisk Next · Vector · Ember 훅은 절대 필요 없습니다.** 디시 원문 가이드의 해당 설치 단계는 PadCTS에서 건너뜁니다.

---

## 준비물 (공식 링크)

| 준비물 | 필수 | 다운로드 / 링크 | 메모 |
|---|---|---|---|
| Google 앱 | ✅ | [Play 스토어](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | 설치 후 로그인. CTS·제미나이가 이 앱을 통해 호출됩니다. |
| Shizuku | ✅ | [GitHub 최신](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play 스토어](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Shark-en이 루트를 잡을 때 필요합니다. |
| KernelSU | ✅ | [v3.3.1 고정](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **v3.3.2 이상으로 업데이트 금지** (커널 LKM 버전 불일치로 소프트 리부팅 문제) |
| Shark-en (임시 루팅) | ✅ | [v2.6.1 고정](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 디시 원문 확인 버전 **v2.6.1 고정** — v2.6.10은 일부 태블릿 설치 단계에서 멈춤 |
| PadCTS | ✅ | [최신 릴리스](https://github.com/WaraGe/PadCTS/releases/latest) | 이 앱 |
| PadFont (짝꿍 앱) | 선택 | [최신](https://github.com/WaraGe/PadFont/releases/latest) | 폰트 변경이 필요할 때 |
| OPD2515_CST | 선택 | [GitHub](https://github.com/JngVedere/OPD2515_CST) | 루팅 없이 쓰고 싶을 때 비루팅 대안 |
| 참고 글 | — | [디시 원문 가이드](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN 기준 |
| Windows ADB | PC 설치 시 | [Google 공식 platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | 원클릭 스크립트가 자동으로 받아 줍니다. |

---

## 1분 설치: PC 원클릭 ADB (Windows)

태블릿을 **USB로 PC에 연결**하고 **USB 디버깅**을 켠 뒤, 아래 한 줄을 실행하세요.

**PowerShell 5.1+ (권장)**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**Windows 명령 프롬프트 (CMD)**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

스크립트가 하는 일:

1. `adb`가 없으면 Google 공식 `platform-tools-latest-windows.zip`을 `%LOCALAPPDATA%\PadTools\platform-tools`에 자동 다운로드·압축 해제합니다.
2. `adb devices`로 기기 연결을 기다리고, `unauthorized`면 태블릿의 [USB 디버깅 허용] 팝업을 안내합니다.
3. **Google 앱**(`com.google.android.googlequicksearchbox`)을 확인하고, 없으면 태블릿에서 Play 스토어(`market://details?id=…`)를 자동으로 열어 설치를 기다립니다.
4. GitHub REST API로 **KernelSU v3.3.1**(태그 고정) · **Shizuku 최신** · **Shark-en v2.6.1**(태그 고정) · **PadCTS 최신**(정식 릴리스 우선, 없으면 프리릴리스 최신 `/releases?per_page=10`) APK를 받아 `adb install -r`로 설치합니다. 설치 직전에 ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 그대로 통과하라는 안내를 1줄 출력합니다. `-InstallPadFont`를 주면 PadFont도 설치합니다.
5. **선택형 ADB 설정** — 확인(Y/N)을 거쳐 Google 어시스턴트 역할(`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`)·화면 읽기(`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **Breeno 비활성화**(`pm disable-user --user 0 com.heytap.speechassist` — 삭제 금지, 원할 때만), PadCTS **알림 권한**(`POST_NOTIFICATIONS`)·**배터리 화이트리스트**(`deviceidle whitelist`)를 적용합니다. 시스템 전역 최적화(`safecenter_system_optimization`) 설정은 바꾸지 않습니다.
6. 마지막에 **PASS / FAIL / SKIP / UNKNOWN 요약표**를 출력합니다: `ADB · 기기 연결 · Google 앱 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google 어시스턴트 역할 · Breeno 비활성화 · 알림 / 배터리`.
7. 임시 폴더를 정리하고, **태블릿에서 직접 눌러야 하는 4단계**를 안내합니다.

**출력 언어**: 기본은 PC 표시 언어(`(Get-UICulture).TwoLetterISOLanguageName`)를 자동 감지해 **한국어 · English · 中文 · 日本語 · Русский · ไทย**로 안내합니다(그 외 언어는 English). 언어를 고정하려면:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ko
```

**옵션**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant`(첫 확인 없이 선택 설정 진행) · `-SkipConfigure` · `-Yes` · `-DryRun`(다운로드·설치 없이 계획만 출력)

> ⚠️ **Android 보안상 USB 디버깅 허용 팝업, Shizuku 시작, Shark-en [One-click root], KernelSU 슈퍼유저 허용은 반드시 태블릿에서 직접 눌러야 합니다.** 스크립트는 앱 설치와 확인을 거친 안전한 ADB 설정까지만 자동으로 해 줍니다.
> 서명 충돌(`INSTALL_FAILED_UPDATE_INCOMPATIBLE`)이 나면 기존 앱을 삭제(`adb uninstall <패키지>`)한 뒤 다시 실행하세요. 그 앱의 데이터는 지워집니다.

### 간단한 Unix(macOS/Linux) 스크립트

`tools/setup-unix.sh`(curl·unzip·python3 필요)를 쓰면 터미널에서 같은 흐름을 실행할 수 있어요. 예: `bash tools/setup-unix.sh --lang ko` (또는 `curl -fsSL https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-unix.sh | bash -s -- --lang ko`)

---

## 수동 설치 — 태블릿에서 따라 하기

> 처음 보는 분도 이 순서대로 하면 됩니다. 앱 안 **GUIDE · 초보자 상세 설명서** 카드에도 같은 내용이 있고, 준비물 버튼을 누르면 브라우저로 공식 페이지가 열립니다.

### 1단계 · 준비
설정 → 태블릿 정보 → 빌드 번호를 7번 탭해 개발자 옵션을 켜고, 개발자 옵션에서 USB 디버깅(또는 무선 디버깅)을 켭니다. Google 앱을 설치하고 로그인해 둡니다.

### 2단계 · 앱 설치
Shizuku, KernelSU v3.3.1, Shark-en v2.6.1, PadCTS를 설치합니다. ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 그대로 통과해 주세요. **Zygisk Next · Vector · Ember는 설치하지 않습니다.**

### 3단계 · 임시 루팅 (Shark-en → KernelSU)
Shizuku를 켜고 Shark-en에서 Shizuku 연결(authorized)을 확인한 뒤 Root manager를 KernelSU로 고르고 **[One-click root]** 를 누릅니다. 로그에 `DONE`이 뜨고 KernelSU 매니저가 활성화되면 끝입니다. 실패하면 **같은 부팅에서 연타하지 말고**, 재부팅 후 한 번만 다시 시도하세요.

### 4단계 · PadCTS 슈퍼유저 허용
KernelSU 매니저의 **[슈퍼유저]** 탭에서 PadCTS를 허용합니다. PadCTS STATUS 카드에서 `임시 루팅 (su)`가 **허용됨**으로 바뀌면 준비된 거예요.

### 5단계 · PadCTS 설정과 동작 확인
SETUP에서 **[Google 기본 어시스턴트로 설정]** 과 **[화면 읽기 켜기]** 를 누르고 알림 권한을 허용합니다. 하단 바·전원 버튼 길게 누르기를 쓰려면 **[Breeno 비활성화]** 후 TRIGGERS에서 **Breeno 로그 감시**를 켭니다(선택). TRIGGERS의 **[서클 투 서치 테스트]** · **[제미나이 테스트]** 와 알림 패널의 빠른 설정 타일('서클 투 서치 (CTS)', '제미나이')로 동작을 확인하세요.

### 6단계 · 완전 재부팅 후 다시 켜기
임시 루팅이라 완전 재부팅하면 루트가 풀립니다. 앱과 설정은 그대로 남으니 Shark-en으로 임시 루팅만 다시 잡고 KernelSU에서 PadCTS를 허용하면 바로 다시 쓸 수 있습니다. 설정을 바꿀 때는 일반 재부팅 대신 **소프트 리부팅(Soft Reboot)** 을 쓰세요.

---

## 주의사항 · FAQ

- **KernelSU를 v3.3.2 이상으로 업데이트하지 마세요.** 커널 LKM 버전이 어긋나 소프트 리부팅이 안 될 수 있어 v3.3.1을 유지하는 걸 권장합니다.
- **Breeno가 꺼지는 건 정상이에요.** 하단 바 길게 누르기 감지 로그를 남기려면 Breeno를 비활성화해야 합니다. 삭제하지 말고 비활성화만 하세요.
- **완전 재부팅되면 루트와 로그 감시가 모두 꺼져요.** Shark-en으로 임시 루팅을 다시 잡고 PadCTS를 열어 Breeno 로그 감시를 다시 켜면 됩니다.
- **최근 앱에서 숨기기** — RECENTS 카드의 토글을 켜세요. 이 화면 작업에만 적용되고 타일 동작은 그대로 유지돼요.
- **루팅 없이 쓰고 싶다면** 비루팅 대안 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)를 참고하세요.
- **다른 감시 앱(OpdCTS 등)과 동시에 켜면** 같은 동작이 두 번 실행될 수 있어요. 감시 앱은 하나만 켜세요.
- **감시·타일 실행은 화면이 켜져 있고 잠금이 해제된 상태에서만 동작해요.**
- **백그라운드에서 감시가 멈추면** 태블릿에서 PadCTS의 배터리 최적화·자동 실행을 확인하세요. 원클릭 스크립트는 ColorOS 시스템 전역 최적화 설정을 바꾸지 않습니다.

---

## 권한 · 보안

- **권한 3개만** 요청합니다: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`.
- **`INTERNET` 권한 없음.** 앱 안 GUIDE의 링크·다운로드 버튼은 `Intent.ACTION_VIEW`로 외부 브라우저를 열 뿐, 앱이 직접 내려받지 않습니다. `READ_LOGS` · `WRITE_SECURE_SETTINGS` · 접근성 권한도 없습니다.
- **`su` 전용 · 훅 0개.** Xposed · Vector · Zygisk · 런처 훅을 전혀 쓰지 않습니다. 루트는 `su -c` 명령 실행에만 사용합니다.
- 어떤 로그 내용도 저장하거나 외부로 보내지 않습니다. 구조화된 이벤트 종류만 다룹니다.

---

## PadFont와 함께 쓰기

이 앱은 [PadFont](https://github.com/WaraGe/PadFont/releases/latest)와 짝을 이룹니다. 같은 `su`(KernelSU v3.3.1) 위에서 폰트는 PadFont, 서클 투 서치·제미나이는 PadCTS로 나눠 씁니다. 원클릭 스크립트에 `-InstallPadFont`를 주면 PadFont까지 함께 설치합니다.

---

## 정직한 한계

> **하단 제스처 바 길게 누르기·전원 버튼 하드웨어 가로채기는 Vector 훅 없이는 OS가 막아 두었으며, 빠른 설정 타일·원탭·Breeno 로그 감시로 안전하게 대체합니다.**

- 진짜 `제스처 바 길게 누르기` · `전원 버튼 길게 누르기 하드웨어 가로채기` 훅은 Vector/Zygisk가 `system_server`/`com.android.launcher` 안에서 동작해야 합니다. PadCTS는 그 방식을 쓰지 않습니다.
- 대신 (1) 빠른 설정 타일, (2) 앱 안 원탭 테스트, (3) `su` 로그 감시(Breeno가 비활성일 때 남는 시스템 로그 패턴) 세 가지 안전한 경로를 제공합니다.
- 🔴 **실기기(OPD2515 · ColorOS 17) 검증 전 빌드입니다.** 직접 호출(`showSessionFromSession`)과 로그 패턴은 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)가 OPD2515에서 관찰한 방식을 근거로 하며, 이 앱에서의 실제 동작은 기기에서 확인이 필요합니다.

---

## 화면 구성

| 카드 | 내용 |
|---|---|
| Header | `PadCTS` · 다크/라이트 테마 토글 · 상태 새로고침 |
| STATUS · 지금 상태 | 상단 **`N/7 준비됨`** 배지 · **탭하면 항목별 즉시 재검사 + 결과 콜아웃 + 고치는 방법 안내** · `임시 루팅 (su)` · `알림 권한`(허용됨/미허용/꺼짐 — 탭으로 권한 요청·알림 설정 이동) · `Google 앱`(사용 중/사용 중지됨/설치 안 됨) · `기본 어시스턴트`(Google/다른 앱/미설정) · `화면 읽기`(켜짐/꺼짐) · `Breeno`(비활성/활성/없음) · `HeyTap 앱스토어` · `Breeno 로그 감시`(실행 중/꺼짐) · `빠른 호출`(대기 중/꺼짐) |
| SETUP · 원클릭 설정 & 순정 복구 | Google 기본 어시스턴트로 설정 · 화면 읽기 켜기/끄기 · Google 앱 사용 설정(필요할 때만) · Breeno 비활성화/다시 활성화 · 순정 복구 |
| TRIGGERS · 원탭 실행 | 서클 투 서치 테스트 · 제미나이 테스트(단계별 결과 로그 + **호출 소요 ms·경로 콜아웃**) · 빠른 설정 타일 추가 안내 · Breeno 로그 감시 켜기/끄기 |
| RECENTS · 최근 앱에서 숨기기 | 최근 앱 숨기기(켜짐/꺼짐, 기본 꺼짐) · 최근 앱 숨기기 켜기/끄기 · 안내 문구 |
| ICON · 앱 아이콘 (v0.2.1) | 미리보기 5종(앰버·인디고·오로라·티타늄·바이올렛) 선택 · 선택됨 테두리/체크 배지 · 반영 지연 안내 |
| LANGUAGE · 언어 (v0.2.2) | `자동 (기기 언어)` · `한국어` · `English` · `中文` · `日本語` · `Русский` · `ไทย` — 탭 즉시 저장·적용(진행 중 작업 가드) |
| GUIDE | **초보자 상세 설명서**: 한눈에 보기 · Ember와의 핵심 차이 · 준비물 바로가기 버튼 10개(브라우저로 열기) · 단계별 가이드 6단계 · FAQ 8개 · PC(ADB) PowerShell/CMD 원클릭 명령어 + 복사 버튼 · 정직한 한계 · 실기기 검증 전 안내 · 접이식 "알아두면 좋은 점" |

---

## 동작 방식

```
/data/adb/padcts/                    ← PadCTS 전용 (Ember의 /data/adb/oppopilot/ 과 분리)
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status (앱 assets에서 배포)
  trigger-helper.dex                 ← su + app_process로 실행하는 작은 직접 호출 헬퍼 (원샷 + 상주 daemon 프로토콜)
  backup.env                         ← 첫 변경 전 순정 값 백업 (0600)
  watch.pid                          ← 로그 감시 프로세스 PID
  warm.pid                           ← 상주(워밍업) 헬퍼 PID (cmdline 검증 후에만 신뢰·종료)
```

### 1. 서클 투 서치 · 제미나이 트리거 순서

모든 단계는 `su`로 실행하고, 성공(요청 수락)하면 멈춥니다.

**패스트 패스 (v0.1.12)**: 감시가 켜져 있으면 `WarmHelper`가 들고 있는 **상주 헬퍼**(`padcts.sh warm` → `app_process --nice-name=padcts-warm TriggerHelper daemon`, 단일 프로세스)가
`IVoiceInteractionManagerService` 바인더와 메서드를 미리 캐시해 두었습니다. 트리거 순간 파이프에 한 줄(`gemini`/`cts`)만 쓰면
캐시된 바인더로 `showSessionFromSession`을 즉시 호출합니다 — `su` 포크 · `app_process` 콜드 스타트 · `status` 스크립트 · 바인더 조회 없음.
헬퍼가 없거나(감시 꺼짐) 무응답이면 1회 재시작 후 재시도하고, 그래도 안 되면 아래 원샷 경로로 폴백합니다.
바인더가 `DeadObjectException`을 던지면 헬퍼 안에서 1회 재바인딩·1회 재시도합니다. 원탭 버튼·빠른 설정 타일도 살아 있는 헬퍼를 우선 재사용합니다.
헬퍼 프로토콜(한 줄 stdin → 한 줄 stdout, 즉시 flush): `gemini` / `cts` / `ping`→`padcts-helper: pong` / `quit`→`padcts-helper: bye`, 빈 줄은 무응답, 그 밖은 usage, stdin EOF면 스스로 종료.

**원샷 콜드 경로 (폴백, v0.1.11과 동일)**:

| 순서 | 서클 투 서치 (CTS) | 제미나이 |
|---|---|---|
| 1 | `padcts.sh trigger cts` → `app_process` 헬퍼가 `IVoiceInteractionManagerService.showSessionFromSession(null, {omni.entry_point=1, invocation_time_ms}, 7)` 직접 호출 | `padcts.sh trigger gemini` → 같은 호출을 CTS 인자 없이 (`{invocation_time_ms}`) |
| 2 | `am start -n …AssistantHandoffActivity` (Google 핸드오프 액티비티) | `am start -a ….action.CLASSIC_GSA_VOICE_SEARCH -p com.google.android.googlequicksearchbox` |
| 3 | `am start -a android.intent.action.ASSIST` | `am start -a android.intent.action.ASSIST` |
| 4 | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` | `am start` Gemini 앱(`com.google.android.apps.bard`, 설치 시) |
| 5 | — | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` |

- 직접 호출의 `flags=7`(SHOW_WITH_ASSIST | SHOW_WITH_SCREENSHOT | SHOW_SOURCE_ASSIST_GESTURE)과 `omni.entry_point=1`이 CTS를 고르는 사실, 핸드오프/음성 검색/전역 검색 인텐트는 OPD2515 실기기에서 확인된 `JngVedere/OPD2515_CST` 기록을 근거로 합니다.
- **Lens · Search Live 딥링크는 이 ROM에서 스스로 닫혀서** 대체 경로에서 뺐습니다(참고 앱 실기기 관찰).
- 직접 호출은 root(uid 0) `app_process`에서 실행해 앱의 hidden API 제한을 우회합니다(Xposed/Zygisk 아님, 앱 안 코드 없음). 시스템이 거부하면 즉시 다음 대체 경로로 넘어갑니다.

### 2. Breeno 로그 감시 (선택, 기본 꺼짐)

```
su -c "sh /data/adb/padcts/padcts.sh watch"
  → logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
```

| 로그 | 감지 대상 | 실행 |
|---|---|---|
| `ActivityManager` W `Unable to start service Intent { …ACTIVATE_SPEECH_ASSIST… } … mCallingUid=<SystemUI/런처 UID> } U=0: not found` | 하단 제스처 바 길게 누르기 (Breeno 비활성 필요) | 서클 투 서치 |
| 같은 줄, `mCallingUid=1000` | 3버튼 홈 길게 누르기 | 서클 투 서치 (전원 길게 누르기의 꼬리 줄은 1초 창으로 무시) |
| `KEYLOG_SinglePowerKeyMonitor` `PowerKey:onLongPress` | 전원 버튼 길게 누르기 | 제미나이 |
| `KEYLOG_PhoneWindowManagerExtImpl` `PowerKey: send base.powerPress…` / `onMultiPress … count:2` | 전원 단일/두 번 (중복 제거용) | — |
| `UserAwareMgr` I `process killed: {pkgName='com.google.android.googlequicksearchbox'…:interactor…}` | 최근 앱 정리로 Google 종료 | 상태 표시만 (실행 안 함) |

- 감시를 켜면 같은 서비스의 `startLoop`가 `WATCH_STOP_LOCK` 안에서 `watch-stop` → (필요 시 배포) → `WarmHelper.start()` → logcat 순으로 시작합니다. 감시 끄기·서비스 종료·세대 교체 시 `WarmHelper.stop()`이 파이프를 닫아 헬퍼가 stdin EOF로 스스로 끝나고, `watch-stop`은 `warm.pid`(`/proc/<pid>/cmdline`이 `padcts-warm` 또는 `padcts.sh warm`인지 확인)도 함께 정리합니다. 앱 프로세스가 죽어도 파이프가 끊겨 고아로 남지 않습니다.
- 1.5초 디바운스, 2초 신선도, 세션 시작 워터마크, 전원 길게→홈 꼬리 1초 중복 제거 규칙을 순수 Java(`LogLineMatcher.Gate`)로 옮겼습니다.
- 원본 로그 내용은 저장하거나 외부로 보내지 않으며, 구조화된 이벤트 종류만 다룹니다. 알림의 **[끄기]** 또는 앱 버튼으로 `watch.pid` 프로세스를 즉시 정리합니다.
- `watch.pid`는 PID만 믿지 않고 `/proc/<pid>/cmdline`이 `logcat`(또는 `padcts.sh watch` 셸)인지 확인한 뒤에만 감시 중으로 보고·종료합니다(PID 재사용 대비). 감시 종료 사유에는 감시 프로세스 자신(`logcat:`·`su:`·`sh:` 등)의 오류만 기록합니다.

### 3. 백업 · 순정 복구

- 첫 변경 전에 `assistant`, `voice_interaction_service`, `assist_structure_enabled`, `assist_screenshot_enabled`, `breeno_state` 값을 `backup.env`(0600, single-quote 형식)에 저장합니다. `backup.env.tmp`에 쓴 뒤 `mv -f`로 원자적으로 교체하므로 쓰기 도중 끊겨도 기존 파일/새 파일 중 하나만 남습니다. 기존 백업은 덮어쓰지 않습니다.
- **[순정 복구]**는 `null`이었던 값은 `settings delete`, 값이 있던 항목은 `settings put`, Breeno는 저장된 상태(활성/비활성)로 되돌립니다. 복구 직후 상태를 다시 읽어 저장된 초기값과 **모두 일치할 때만** `backup.env`를 지우므로, 일부 값이 되돌아가지 않았거나 시간 초과로 끊긴 경우에는 백업이 남아 [순정 복구]를 다시 시도할 수 있습니다.

---

## 빌드 & 테스트

Android SDK(`platforms;android-35`, `build-tools;35.0.0`)와 JDK 17만 있으면 됩니다. Gradle 의존성은 없습니다.

```bash
# 1) 테스트: JVM 927체크 + padcts.sh 80체크 + CI 도우미 38체크 + 스크립트 검사 26체크 + setup-unix flow 107체크 (sh -n + 가짜 pm/settings/app_process/logcat 동작 테스트)
sh tests/run-tests.sh

# 2) APK 빌드 → padcts-unsigned.apk (헬퍼 dex를 빌드해 assets/padcts/trigger-helper.dex로 내장)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 서명 (키스토어는 저장소 밖에 보관)
apksigner sign --ks /workspace/padcts-keystore/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.3.3.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.3.3.apk
zipalign -c 4 PadCTS-0.3.3.apk
```

### GitHub Actions (`ci/build.yml`)

`ci/build.yml`은 `.github/workflows/build.yml`로 복사해 쓰는 워크플로 사본입니다(GitHub 연결 앱 토큰에 `workflows` 권한이 없으면 GitHub 웹 UI에서 한 번 복사해 넣어 주세요).

- **test-and-build**: JVM/셸 테스트 → API 35 빌드 → 권한 최소성 검증 → (시크릿 있으면) 릴리스 서명 → 아티팩트 업로드
- **ui-smoke-test (Android Emulator)**: `reactivecircus/android-emulator-runner@v2` (API 34, `x86_64`, `google_apis`, `-no-window -no-audio -no-boot-anim -gpu swiftshader_indirect`)가 `script: bash ci/emulator-smoke.sh` 한 줄로 스모크 스크립트를 실행(이 액션은 다중 줄 `script:`를 줄마다 별도 `sh -c`로 쪼개므로 파일로 분리) → APK 설치 → 실행 직전 `logcat`/crash 버퍼 비움 → `MainActivity` 실행 → 5초 뒤 PID 생존 → 스크롤하며 `uiautomator` 덤프 병합해 카드 문구를 **한국어|English 쌍**으로 검증(에뮬레이터 기본 `en-US`와 `ko` 로케일 모두 통과, `LANGUAGE`·6개 자기 언어명 포함) → `ui-home.png`·`ui-scrolled.png` → **PadCTS(`dev.warage.padcts`) 패키지의** crash/FATAL만 실패로 판정 → 실패 시에도 `trap`으로 `logcat.txt`·`logcat-crash.txt`·`ui-fail.png` 수집 → 아티팩트 업로드

저장소 시크릿에 `PADCTS_KEYSTORE_BASE64`, `PADCTS_KEYSTORE_PASSWORD`, `PADCTS_KEY_ALIAS`, `PADCTS_KEY_PASSWORD`가 있으면 서명 APK까지 만듭니다(없으면 CI 스모크 테스트용 임시 키로 서명). **키스토어와 비밀번호는 절대 커밋하지 마세요.**

---

## 문제 해결

- **`su` 권한 필요** — Shark-en으로 임시 루팅 후 KernelSU 알림에서 PadCTS를 허용하세요. 앱을 다시 열면 상태가 새로고침됩니다.
- **타일을 눌러도 안 열림** — 화면 잠금을 해제한 상태인지, Google 앱이 사용 설정이고 기본 어시스턴트인지 STATUS에서 확인하세요. TRIGGERS의 테스트 버튼으로 각 단계 결과를 볼 수 있어요.
- **하단 바 감지가 안 됨** — Breeno가 **활성**이거나 **삭제**된 경우 실패 로그가 남지 않습니다. Breeno는 삭제하지 말고 비활성화하세요.
- **최근 앱 '모두 닫기' 직후 첫 호출이 비어 보임** — 참고 앱(OpdCTS)의 OPD2515 관찰에서 Google `:interactor`가 종료돼 첫 호출이 빈 화면일 수 있다고 기록되어 있습니다. 다시 누르면 정상 동작합니다.
- **다른 감시 앱과 함께 켜면 두 번 실행될 수 있음** — OpdCTS 등 다른 감시 앱의 감시/접근성 기능을 끄고 사용하세요.

---

## 변경점 (v0.3.3)

- **Shark-en을 디시 원문 가이드 확인 버전 `v2.6.1`로 고정 — `tools/setup-windows.ps1`·`tools/setup-unix.sh`**: 최신 `Shark-en_2.6.10.apk`(41.1 MB)는 일부 태블릿의 설치 단계에서 멈춥니다. 두 스크립트 모두 GitHub `/releases/tags/v2.6.1` → `Shark-en_2.6.1.apk`(23,371,733 bytes)를 받도록 태그를 고정했습니다.
- **요약표 `Shark-en v2.6.1` + 버전 안내**: `item_sharken` 라벨을 6개 언어 `Shark-en v2.6.1`로 바꾸고, 설치된 `versionName`을 경계 정규식(`(?<![0-9])2\.6\.1(?![0-9])` / `(^|[^0-9])2\.6\.1($|[^0-9])`)으로 확인해 다른 버전이면 `installed X, expected 2.6.1`로 안내합니다. 이미 더 높은 버전(예: 2.6.10)이 설치된 기기에서는 `INSTALL_FAILED_VERSION_DOWNGRADE`를 `install_downgrade` 안내로 바꿔 기존 버전을 유지하고 다른 앱 설치는 계속 진행합니다.
- **`adb install` 직전 ColorOS 안내 1줄 추가(6개 언어)**: 「설치 중 ColorOS 보안 경고나 슬라이드 인증이 태블릿 화면에 뜨면 화면에서 통과해 주세요.」 문구(`install_coloros_note`)를 양쪽 스크립트가 출력합니다. `README.md` + 5개 언어 README에도 명시했습니다.
- **GUIDE 카드 링크**: `GuideLinks.SHARKEN_261` = `https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1`, 6개 언어 `guide_link_sharken` 라벨·`guide_p2_body`·`guide_ps_body`·`guide_ps_summary` 문구를 v2.6.1로 통일했습니다.
- 테스트: JVM 925 → **927체크**, `setup-unix-flow-test.sh` 100 → **107체크**(v2.6.1 태그 API 호출·`Shark-en_2.6.1.apk` 설치·ColorOS 안내·이미 2.6.10이 설치된 기기의 다운그레이드 안내와 요약표 안내), `setup-scripts-test.sh` 26체크 유지(태그 고정·버전 검사·안내 키 검사 추가).
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), Unix 스크립트는 가짜 `adb` 하네스 실행만, OPD2515 실기기 검증 전(v1.0.0 보류 유지).

## 변경점 (v0.3.2)

- **PowerShell에서 문자열 구분자로 취급되는 유니코드 둥근 따옴표 0개 정적 검사 추가 — `tests/setup-scripts-test.sh`**: PowerShell(5.1 포함)은 `“ ”`(U+201C·U+201D)를 큰따옴표 구분자로, `‘ ’ ‚ ‛`(U+2018~U+201B)를 작은따옴표 구분자로 취급하고, 전각 `＂`(U+FF02)·`＇`(U+FF07)도 위험합니다. 같은 날 PadFont 스크립트의 중국어 안내에서 `“ ”`가 문자열을 닫아 `ParserError`가 났던 사고를 막기 위해, `setup-windows.ps1`·`setup-unix.sh`에 `U+2018`~`U+201F`·`U+FF02`·`U+FF07`가 **0개**인지 검사하는 항목을 영구 추가했습니다. (`setup-windows.ps1`·`setup-unix.sh` 자체는 이미 0개 — 스크립트 코드 변경 없음)
- 테스트: `setup-scripts-test.sh` 26체크 유지(스크립트 정적 검사 블록에 유니코드 따옴표 0개 검사 편입), JVM 925·padcts.sh 80·CI 도우미 38·setup-unix flow 100체크 통과.
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), Unix 스크립트는 가짜 `adb` 하네스 실행만, OPD2515 실기기 검증 전(v1.0.0 보류 유지).

## 변경점 (v0.3.1)

- **KernelSU 버전 확인이 `3.3.10` 같은 버전을 `3.3.1`로 통과시키던 문제 수정 — `tools/setup-windows.ps1`·`tools/setup-unix.sh`**: 요약표의 KernelSU 행은 설치된 `versionName`을 정규식 `3\.3\.1`(경계 없음)로 비교하고 있어, `3.3.10`·`3.3.11` 같은 버전이 **문자열 일부로 일치해 PASS**로 표시됐습니다(`3.3.2`는 FAIL). PadFont 스크립트는 v0.2.6에서 이미 경계(`(?<![0-9])3\.3\.1(?![0-9])`)를 넣었지만 PadCTS 스크립트에는 빠져 있었습니다. → Windows 스크립트는 `(?<![0-9])3\.3\.1(?![0-9])`, Unix 스크립트는 POSIX ERE에 룩어라운드가 없으므로 `(^|[^0-9])3\.3\.1($|[^0-9])`로 수정했습니다. 이제 `3.3.1`만 PASS, 다른 버전은 FAIL(v3.3.1 권장 안내)로 표시됩니다.
- 테스트: JVM 924 → **925체크**(KernelSU 버전 경계 검사: Windows·Unix 정규식 및 기존 경계 없는 패턴 부재), `setup-unix-flow-test.sh` 99 → **100체크**(가짜 `adb` 하네스에 `3.3.10` FAIL 시나리오 추가), `setup-scripts-test.sh` 26·`padcts.sh` 80·CI 도우미 38체크 그대로.
- 알려진 미검증: Windows PowerShell 5.1/7.3+ 실제 실행(이 환경에 실행 가능한 `pwsh` 없음 → 정적 검증만), Unix 스크립트는 가짜 `adb` 하네스 실행만, OPD2515 실기기 검증 전(v1.0.0 보류 유지).

## 변경점 (v0.3)

- **원클릭 한 줄이 PowerShell에서 파싱되지 않던 문제 수정 — `tools/setup-windows.ps1` UTF-8 BOM 제거**: GitHub raw의 `.ps1`에 붙어 있던 UTF-8 BOM(`EF BB BF`)을 `irm https://raw.githubusercontent.com/... | iex`로 받으면 `Invoke-RestMethod`가 문자열 맨 앞에 `U+FEFF`를 그대로 남기고, `Invoke-Expression`이 스크립트를 파싱하지 못합니다(`Unexpected token` / `Unexpected attribute`). raw.githubusercontent.com은 `text/plain; charset=utf-8`로 응답하므로 BOM 없이도 6개 언어가 정상 디코딩됩니다. 파일은 이제 **UTF-8(BOM 없음)**입니다.
- **CMD 복사 버튼 안내 문구 분리(6개 언어)**: CMD 명령어를 복사했는데 "PowerShell 명령어를 클립보드에 복사했어요"라고 안내하던 토스트를 새 키 `guide_ps_copied_cmd_toast`(명령 프롬프트(CMD) 창에 붙여넣고 Enter)로 분리했습니다.
- **`setup-unix.sh` 옵션 값 누락 시 무한 루프 수정**: `--lang`/`--serial` 뒤에 값이 없으면 `shift 2`가 실패해 같은 인자를 무한히 다시 처리하던 문제 → 이제 오류 메시지를 출력하고 종료 코드 2로 즉시 끝냅니다(예: `--lang` 다음 값이 다른 옵션이면 오류).
- **`curl … | bash -s -- …`로 실행할 때 입력 프롬프트가 스크립트 줄을 먹던 문제 수정**: 스크립트가 stdin으로 들어오면(`BASH_SOURCE`가 비어 있음) `read`가 스크립트 본문의 다음 줄을 읽어 그 줄을 건너뛰고 `set -u` 오류로 멈출 수 있었습니다 → 새 `prompt_input` 헬퍼가 이 경우 `/dev/tty`에서 입력을 읽고, 터미널이 없으면 기본값으로 진행합니다(`bash tools/setup-unix.sh` 파일 실행은 기존처럼 stdin을 사용).
- **`-Serial`/`--serial`이 다른 기기로 폴백하지 않도록 수정 + `offline` 안내**: 지정한 시리얼이 없는데 한 대뿐이라는 이유로 다른 기기를 반환하던 문제(이후 `-s <지정 시리얼>` 명령이 모두 실패) → 지정한 기기가 `device` 상태일 때만 반환하고 아니면 계속 기다립니다. `adb devices`에 `offline` 기기가 보이면 한 번 안내(`device_offline`, 6개 언어)합니다.
- 테스트: JVM 919 → **924체크**, `setup-scripts-test.sh` 26체크, 신규 **`setup-unix-flow-test.sh` 99체크**(가짜 `adb`·GitHub API 스냅샷·가짜 `curl`/`unzip`/시계로 `setup-unix.sh` 전체 분기 실행), `padcts.sh` 80체크, CI 도우미 38체크.
- 알려진 미검증: Windows PowerShell 5.1·OPD2515 실기기 실제 실행은 여전히 확인 전(v1.0.0 보류 유지).

## 변경점 (v0.2.10)

- **Windows PowerShell 5.1에서 설치 스크립트가 중간에 멈추던 문제 수정 (`tools/setup-windows.ps1`)** — `$ErrorActionPreference = 'Stop'` 아래에서 `adb ... 2>&1`로 stderr를 리다이렉트하면 Windows PowerShell 5.1이 네이티브 명령 stderr를 ErrorRecord로 바꿔 첫 줄에서 스크립트를 종료합니다(`adb`는 데몬 시작·설치 실패 메시지를 stderr로 출력). `Invoke-Adb`가 adb 호출 주변에서만(함수 스코프) `$ErrorActionPreference`를 `'Continue'`로 낮추고 `ErrorRecord`를 원문 텍스트로 펼쳐 `Code`·`Text`로 돌려줍니다. PowerShell 7.2+는 영향 없습니다.
- **Shark-en에 실험용 프리릴리스 대신 정식 릴리스를 설치 (`setup-windows.ps1`·`setup-unix.sh`)** — GitHub `/releases?per_page=10` 목록에서 `draft`를 건너뛰고 **정식 릴리스(`prerelease = false`)를 먼저, `published_at` 최신순**으로 고릅니다. 정식 릴리스가 없는 저장소(PadCTS·PadFont — 프리릴리스만 게시)는 프리릴리스 중 최신을 고릅니다. 이전에는 목록 첫 줄이 최신 실험 빌드(`Shark-en_2.6.10-op15-…-preview`)여서 그것이 설치됐습니다.
- **Unix 스크립트 정리 (`tools/setup-unix.sh`)** — 메시지의 `adb.exe` → `adb`(macOS/Linux), 시작 시 `curl`·`python3` 사전 확인.
- 테스트: JVM 916 → **919체크**(정식 우선 선택·draft 제외, `Invoke-Adb` 로컬 Continue·`ErrorRecord`, unix 안정 우선 선택), `setup-scripts-test.sh` 25 → **26체크**(가짜 릴리스 JSON으로 Shark-en 정식 선택·PadCTS 프리릴리스 폴백·태그·draft·unsigned 검증).
- 알려진 미검증: OPD2515·Windows 실기기에서의 실제 실행은 여전히 확인 전입니다(v1.0.0 보류 유지).

## 변경점 (v0.2.9)

- **초보자 상세 설명서 + 원클릭 ADB** 빌드: `dev.warage.padcts` v0.2.9 (versionCode 23), minSdk 28, targetSdk 35, 권한 3개 그대로 · `su` 전용 · 훅 0개 · `INTERNET` 없음
- **앱 안 GUIDE 카드 전면 개편 (`MainActivity.buildGuideCard`)**: 한눈에 보기 · Ember와의 핵심 차이(훅 크래시 없는 이유) · `Zygisk Next · Vector · Ember 훅은 필요 없어요` 콜아웃 · **준비물 바로가기 버튼 10개**(Google 앱, Shizuku GitHub/Play, KernelSU v3.3.1, Shark-en, PadFont, OPD2515_CST, 디시 원문, GitHub README, PadCTS 최신 릴리스) · 단계별 초보자 가이드 6단계 · FAQ/주의사항 8개 · **PC(ADB) PowerShell 원클릭 명령어 + Windows CMD 명령어 + 복사 버튼 2개** · 언어 자동 감지 안내(`-Lang` 고정 예) · 정직한 한계. 모든 문구는 기존 6개 언어(`ko`/`en`/`zh`/`ja`/`ru`/`th`)로 번역했습니다.
- **링크·다운로드 버튼은 외부 브라우저로 엽니다 (`GuideLinks.java`, 순수 Java)**: `Intent.ACTION_VIEW`로 열고 `ActivityNotFoundException` 등 실패 시 URL을 클립보드에 복사 + 토스트(`guide_link_unavailable_toast`). **권한 3개 유지, `INTERNET` 권한 추가 없음** — 앱이 직접 내려받지 않고 브라우저에서 다운로드 페이지를 열어 줍니다.
- **Windows 원클릭 스크립트 (`tools/setup-windows.ps1`, UTF-8 BOM, PowerShell 5.1+)**: `irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex` (또는 CMD에서 `powershell -NoProfile -Command "irm … | iex"`). ADB가 없으면 Google 공식 `platform-tools-latest-windows.zip`을 `%LOCALAPPDATA%\PadTools\platform-tools`에 자동 설치 → `adb devices`로 기기 연결 대기(`unauthorized` 안내) → **Google 앱 확인, 없으면 태블릿에서 Play 스토어(`market://details?id=…`) 자동 열기** → GitHub REST API로 KernelSU v3.3.1(태그 고정) · Shizuku 최신 · Shark-en 최신 · PadCTS 최신(프리릴리스 포함 `/releases?per_page=5`) APK 다운로드·`adb install -r` → `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 안내.
- **선택형 ADB 설정(Y/N 확인)**: Google 어시스턴트 역할(`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + 화면 읽기(`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **Breeno 비활성화**(`pm disable-user --user 0 com.heytap.speechassist` — 삭제하지 않음, 원할 때만), PadCTS `POST_NOTIFICATIONS`·배터리 화이트리스트(`deviceidle whitelist`). `-ConfigureAssistant`·`-SkipConfigure`·`-Yes` 지원. 시스템 전역 최적화(`safecenter_system_optimization`)는 변경하지 않습니다.
- **최종 요약표**: `ADB · 기기 연결 · Google 앱 · KernelSU v3.3.1 · Shizuku · Shark-en · PadCTS · Google 어시스턴트 역할 · Breeno 비활성화 · 알림/배터리`를 **PASS / FAIL / SKIP / UNKNOWN**으로 출력. 옵션 `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-DryRun`.
- **스크립트 6개 언어 출력**: 실행 시 PC 표시 언어(`(Get-UICulture).TwoLetterISOLanguageName`)를 자동 감지해 한국어·English·中文·日本語·Русский·ไทย로 안내, 그 외는 English. `-Lang ko` 등으로 고정 가능. PowerShell 5.1에서 한글·중문·일문·러시아어·타국어가 깨지지 않도록 파일은 **UTF-8 with BOM**.
- **간단한 Unix 스크립트 (`tools/setup-unix.sh`)**: macOS/Linux용 같은 흐름(`--lang ko`, `--dry-run` 등), 6개 언어 출력.
- **README 전면 개편(6개 언어)**: 처음 보는 사람도 따라 할 수 있게 Ember·OPD2515_CST 비교표, 공식 링크 준비물 표, PowerShell·CMD 원클릭 명령어, 수동 6단계, FAQ, PadFont 연동, 권한 3개·훅 0개 보안 안내.
- 테스트: JVM 832 → **916체크**(가이드 키 6개 언어·`GuideLinks` URL/명령어·`MainActivity` 배선·`setup-windows.ps1` 옵션/URL/다국어/BOM/괄호 균형·README 6개 언어 검증 추가), `padcts.sh` 80체크, CI 도우미 38체크.
- 알려진 미검증: OPD2515 · Windows 실기기에서 GUIDE 버튼·브라우저 열기·클립보드 복사·`setup-windows.ps1` 실제 실행(ADB 설치·앱 설치·선택 설정·요약표)은 확인 전입니다.

## 변경점 (v0.2.8)

- **테마 재전환 중 STATUS 콜아웃 유지 + 감시 종료 재시도 판정 수정** 패치 빌드: `dev.warage.padcts` v0.2.8 (versionCode 22), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **상태 재읽기 도중 테마를 한 번 더 누르면 STATUS 콜아웃이 사라지던 문제**: v0.2.7은 콜아웃을 `checkResult.item`으로 저장했는데, 테마 전환 직후 상태 재읽기가 끝나기 전까지는 `checkResult`가 아직 null이고 항목 id는 `restoredCheckItem`에만 있었음 → 그 사이 테마를 다시 누르면 `checkResultItem=null`이 저장돼 콜아웃이 유실됐음 → `onSaveInstanceState`가 `restoredCheckItem`(대기 중 항목)을 우선 저장하도록 수정
- **감시 종료 정리의 재시도 판정이 `warm-stopped pid=none`에 오판하던 문제**: `padcts.sh watch-stop`은 항상 뒤에 `warm-stopped pid=…` 줄을 출력하는데, `WatcherService.stopWatcherIfOwner`가 합친 출력에서 `!out.contains("pid=none")`으로 판정해 상주(웜) 헬퍼가 없으면 **실제 감시를 종료한 뒤에도** 최대 4번 더 `su watch-stop`을 반복했음 → `Commands.watchStopKilledWatcher()`가 `watch-stopped pid=` 줄만 보고 판단(대기 중 pidfile을 잡기 위한 `pid=none` 재시도 자체는 유지)
- 테스트: JVM 826 → **832체크**(콜아웃 대기 항목 저장·`watchStopKilledWatcher` 4케이스·감시 정리 판정식·매니페스트 0.2.8/22), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 테마를 빠르게 두 번 전환했을 때 STATUS 콜아웃 유지, 감시 [끄기] 뒤 불필요한 `su watch-stop` 반복이 사라졌는지

## 변경점 (v0.2.7)

- **테마 전환 recreate에서 세션 상태 보존** 패치 빌드: `dev.warage.padcts` v0.2.7 (versionCode 21), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **테마 버튼(`recreate()`)이 STATUS 탭 콜아웃·호출 결과 헤드라인·ICON 안내를 지우던 문제**: `onSaveInstanceState`/상태 복원이 `notice`·`problem`·`triggerOutput`·`scrollY`만 저장해, STATUS 행을 눌러 나온 결과 콜아웃(`checkResult`)·방금 실행한 호출 결과 헤드라인(`triggerHeadline`/`triggerSucceeded`)·아이콘 전환 안내/오류(`iconNotice`/`iconProblem`)가 테마 전환 뒤 사라졌음 → `checkResultItem`(항목 id)을 저장하고 새 상태가 도착한 `render()`에서 `StatusCheck.evaluate(restoredCheckItem, status, checkEnv())`로 현재 상태·언어 기준 재평가, 나머지는 문자열/불리언 그대로 저장·복원(허용된 9개 항목 id만 `isCheckItem`으로 검증)
- **항목 재검사(`checkingItem`) 중 테마 전환이 진행 중 검사를 버리던 문제**: 테마 버튼 가드가 `busy || triggering || watchBusy`만 보고 `checkingItem`을 빠뜨려, STATUS 행 `확인 중…` 도중 테마를 누르면 `recreate()`로 인스턴스가 사라지고 워커 결과는 `alive()` 가드로 버려졌는데 `su` 명령은 계속 돌았음 → 가드에 `checkingItem != null` 추가(완료될 때까지 recreate 차단, PadFont `working()`과 동일)
- 테스트: JVM 824 → **826체크**(세션 상태 저장/복원·`restoredCheckItem` 재평가·`isCheckItem`·테마 가드 `checkingItem`·매니페스트 0.2.7/21), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 테마 전환 뒤 STATUS 콜아웃·호출 결과 헤드라인·아이콘 안내 유지 및 재검사 중 테마 전환 차단 동작

## 변경점 (v0.2.6)

- **스크롤 복원 적용 시점 수정** 패치 빌드: `dev.warage.padcts` v0.2.6 (versionCode 20), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **레이아웃 전 `post()`의 `scrollTo()`가 0으로 clamp되어 스크롤 복원이 무효였던 문제**: `ScrollView.scrollTo()`는 레이아웃된 높이(`getHeight()`·자식 높이) 안으로 값을 잘라 냄. 이미 attach된 화면에서 `render()`가 다시 돌 때(상태 새로고침 결과 도착, `onResume` 조용한 재확인, `LANGUAGE` 카드 전환, `ICON`·`RECENTS` 토글, 항목 재검사 등) `View.post()`는 다음 vsync traversal(measure/layout)보다 먼저 실행되고 새 `ScrollView`는 높이 0이라 `scrollTo(0, oldY)`가 `0`으로 clamp → 화면이 맨 위로 돌아갔음 → `oldY > 0`이면 새 `ScrollView`에 한 번짜리 `View.OnLayoutChangeListener`를 붙여 **첫 레이아웃 직후** `target.scrollTo(0, oldY)` 실행 후 리스너 제거(`onCreate()`/`recreate()` 경로도 첫 traversal 레이아웃 뒤 실행), 새 `render()`가 뷰를 교체했으면 `target != scroll` 가드로 무시
- 테스트: JVM 823 → **824체크**(`if (oldY > 0)`·`addOnLayoutChangeListener`·`new View.OnLayoutChangeListener()`·`removeOnLayoutChangeListener(this)`·`View.post(` 제거·매니페스트 0.2.6/20), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 테마 전환 뒤·상태 새로고침 재렌더 뒤 스크롤 위치 유지(최대치 보정 포함)

## 변경점 (v0.2.5)

- **테마 전환 시 스크롤 위치 유지** 패치 빌드: `dev.warage.padcts` v0.2.5 (versionCode 19), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **테마 버튼(`recreate()`) 뒤 스크롤이 맨 위로 돌아가던 문제**: `onCreate()` → 첫 `render()` 직후 `refreshStatus()`가 두 번째 `render()`를 동기 실행해 아직 레이아웃 전(높이 0)인 첫 `ScrollView`의 `getScrollY()`(0)를 읽었고 저장·복원 코드도 없었음 → `currentScrollY()`(레이아웃된 `ScrollView`는 라이브 오프셋, 그 전에는 `pendingScrollY`), `onSaveInstanceState`/상태 복원의 `scrollY`, `render()`의 `pendingScrollY = oldY` 유지와 `target == scroll` 가드(오래된 `post`가 새 `ScrollView`를 옮기지 않음) 추가 — PadFont v0.2.2와 같은 방식
- 테스트: JVM 820 → **823체크**(`currentScrollY()` 분기·`scrollY` 저장/복원·`render()` `pendingScrollY = oldY`·`target == scroll` 가드·테마 `recreate()` 경로·매니페스트 0.2.5/19), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 테마 전환 뒤 스크롤 위치 유지·최대치 보정 확인

## 변경점 (v0.2.4)

- **6개 언어 전환 잔여 수정** 패치 빌드: `dev.warage.padcts` v0.2.4 (versionCode 18), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **감시 종료 문구만 이전 언어로 남던 문제**: v0.2.3이 이벤트를 `Lang` 키로 저장하면서 `finishLoop()`의 `watch_finished`/`watch_finished_err`는 번역 문장을 그대로 저장하고 있었음 → `KEY_LAST_EVENT`에는 키만 저장하고 오류 상세는 `KEY_LAST_EVENT_ARG`(`watch_last_arg`)에 분리, `WatcherService.lastEventText(Context)`로 TRIGGERS 캡션·알림 모두 표시 시점 번역(이전 버전이 저장한 문장은 `Lang.t`가 그대로 반환)
- **자동(기기 언어) 모드에서 `onConfigurationChanged()`로 언어가 바뀔 때 재번역 누락**: v0.2.3의 재번역이 `onLanguageChoice()`에만 붙어 있어, 기기 언어가 바뀌면 STATUS 탭 결과 콜아웃·실행 중 감시 알림·채널 이름이 옛 언어로 남았음 → `relocalize()`(STATUS 결과 재평가 + `WatcherService.refreshNotification`)로 묶어 두 경로가 함께 사용하고, `Lang.language()`가 실제로 바뀐 경우에만 호출
- 테스트: JVM 815 → **820체크**(종료 키 저장·`lastEventText` 경유 표시·`relocalize()`·`onConfigurationChanged` 가드·`watch_finished`/`watch_finished_err` 언어별 해석·매니페스트 0.2.4/18), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 감시 종료 뒤 언어 전환·자동 모드 기기 언어 변경 반영 확인

## 변경점 (v0.2.3)

- **6개 언어 전환 마무리** 패치 빌드: `dev.warage.padcts` v0.2.3 (versionCode 17), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **STATUS 탭 결과 콜아웃이 이전 언어로 남던 문제**: `checkResult`(`StatusCheck.Row`)는 이미 번역된 문자열을 담고 있어 언어를 바꿔 `render()`만 하면 이 콜아웃만 옛 언어로 남았음 → `onLanguageChoice()`에서 같은 항목을 `StatusCheck.evaluate(checkResult.item, status, checkEnv())`로 현재 상태·현재 언어로 다시 평가
- **실행 중 감시 알림·채널 이름이 이전 언어로 남던 문제**: `WatcherService.refreshNotification(Context)` 추가(감시가 실행 중일 때만 알림을 같은 ID로 새 언어로 다시 올리고 `ensureChannel()`로 채널 이름·설명 갱신 — Android는 같은 채널 id 재호출로 이름·설명만 갱신). `onLanguageChoice()`에서 호출
- **감시 이벤트 기록의 표시 시점 번역**: `KEY_LAST_EVENT`에 번역 문장 대신 `Lang` 키(`watch_event_bar`/`watch_event_home`/`watch_event_power`/`watch_event_google_died`)를 저장하고 알림 본문·`감시 기록: …` 캡션에서 `Lang.t()`로 번역(이전 버전이 저장한 문장은 키가 아니므로 그대로 표시)
- **빠른 설정 타일 라벨이 앱 언어를 따름**: `Lang`에 `tile_label_cts`·`tile_label_gemini` 추가, `BaseLaunchTile.onStartListening()`이 API 29+에서 `tile.setLabel(Lang.t(labelKey()))`로 부제와 함께 앱 언어로 라벨 설정(API 28은 기존 리소스 라벨)
- 테스트: JVM 803 → **815체크**(타일 라벨 키·`setLabel` 배선·이벤트 키 저장/표시 시점 번역·`refreshNotification`/`ensureChannel`·`onLanguageChoice` 재평가/알림 갱신·매니페스트 0.2.3/17), `padcts.sh` 80체크, CI 도우미 38체크 그대로
- 알려진 미검증: OPD2515 실기기에서 언어 전환 직후 콜아웃·알림·채널 이름·타일 라벨 반영 확인

## 변경점 (v0.2.2)

- **6개 언어 지원 빌드**: `dev.warage.padcts` v0.2.2 (versionCode 16), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **순수 Java `Lang.java` (v0.2.2)**: `ko`·`en`·`zh`·`ja`·`ru`·`th` 6개 언어 번역 테이블(300여 키)과 자동 감지/수동 우선 로직. 저장값이 없거나 `system`이면 기기 로케일을 따르고 `ko`/`en`/`zh`(`zh-CN`·`zh-TW` 포함)/`ja`/`ru`/`th`만 매칭하며, **그 밖의 언어(`fr`·`de`·`es`·`vi`·`ar` 등)는 반드시 `en`으로 폴백**합니다. `Languages.java`가 `ui` SharedPreferences(`lang`)와 기기 로케일을 읽어 `Lang.resolve`에 전달합니다.
- **`LANGUAGE · 언어` 카드 (`MainActivity.buildLanguageCard` · `Views.langChoiceCell`)**: `자동 (기기 언어)` + `한국어`/`English`/`中文`/`日本語`/`Русский`/`ไทย`를 자기 언어명으로 표시하고, 탭하면 SharedPreferences 저장 + 즉시 `render()`(재생성 없음). `busy`/`triggering`/`watchBusy` 가드 준수. `attachBaseContext`·`onCreate`·`onConfigurationChanged`에서 언어를 적용합니다.
- **모든 UI 문자열 번역**: `MainActivity`(헤더·STATUS·SETUP·TRIGGERS·RECENTS·ICON·LANGUAGE·GUIDE·콜아웃·토스트), `StatusCheck`(9개 행·배지·필·탭 결과), `TriggerPlan`/`TriggerRunner`(ms·경로 헤드라인·단계 라벨·토스트), `IconChoice`/`LauncherIcons`(아이콘 5종 라벨·오류), `CtsRepository`/`RootRunner`/`RecentAppsHider`, `WatcherService`(알림 채널·본문·이벤트·**끄기**·종료), `BaseLaunchTile`/`TriggerActivity`(타일 부제·토스트), `Views`(접근성 설명). 빠진 키 0·빈 문자열 0.
- **타일 라벨 리소스**: 기본 `res/values/strings.xml`을 영어 폴백으로 두고 `values-ko`·`values-zh`·`values-ja`·`values-ru`·`values-th`에 타일 라벨(`서클 투 서치 (CTS)`/`제미나이` 등)와 채널 이름을 추가.
- **GitHub 다국어 문서**: `README.md` 상단 언어 바 + `docs/README.{en,zh,ja,ru,th}.md` (핵심 설명·`su` 전용·훅 0개·상주 워밍업 헬퍼·아이콘 5종·6개 언어·실기기 미검증 안내).
- **테스트**: JVM 693 → **803체크**(로케일 매핑·미지원→`en` 폴백·SharedPreferences 수동 선택 우선·6개 언어 키 누락 0/빈 문자열 0/자리표시자 일치·언어별 활성 전환·화면/서비스 배선·문자열 리소스·스모크 한/영 병기), `padcts.sh` 80체크, CI 도우미 38체크 그대로. `ci/emulator-smoke.sh`는 한국어|English 쌍과 `LANGUAGE`·6개 자기 언어명을 검사.
- 알려진 미검증: OPD2515 실기기에서의 언어 즉시 전환·알림/타일 문구 반영(타일 라벨은 시스템 로케일 리소스), 전환 중 작업 유지

## 변경점 (v0.2.1)

- 앱 아이콘 5종 선택 빌드: `dev.warage.padcts` v0.2.1 (versionCode 15), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **`<activity-alias>` 5종 (`IconChoice` · `LauncherIcons` · `AndroidManifest.xml`)**: `MainActivity`의 MAIN/LAUNCHER 필터를 제거하고 `.LauncherAmber`(기본 `enabled="true"`)·`.LauncherIndigo`·`.LauncherAurora`·`.LauncherTitanium`·`.LauncherViolet`(나머지 `enabled="false"`) 5개 별칭으로 분리. 앱 안에서 고른 아이콘의 별칭만 `PackageManager.setComponentEnabledSetting(..., COMPONENT_ENABLED_STATE_ENABLED/DISABLED, DONT_KILL_APP)`으로 켜고 나머지 4개를 꺼서 즉시 전환. 선택한 별칭을 먼저 켜고(실패 시 기존 아이콘 유지) 나머지를 끄며, 선택값은 `ui` SharedPreferences(`icon`)에 저장하고 시작 시 `LauncherIcons.sync()`가 어긋난 상태만 복구합니다. `recreate()`/`finish()` 없이 `DONT_KILL_APP`만 사용해 이 화면의 `taskId`(최근 앱 숨기기)·`TriggerActivity`·타일·감시 서비스가 유지됩니다.
- **`ICON · 앱 아이콘` 카드 (`MainActivity` · `Views.iconChoiceCell`)**: 5종 미리보기 썸네일(반올림 클립) + 한글 라벨(앰버·인디고·오로라·티타늄·바이올렛), 선택됨은 `op_primary_container` 배경 + 2dp `op_primary` 테두리 + 체크 배지, 리플 탭, 접근성 설명. 전환 결과 콜아웃(성공/실패)과 `일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.` 안내.
- **아이콘 리소스 (`tools/make_icon_variants.py`)**: 4개 추가 변형의 레거시/라운드/적응형 전경 PNG를 5개 밀도(`mipmap-*`)에 생성, 적응형 XML(`mipmap-anydpi-v26/ic_launcher_<id>.xml`, `_round.xml`) 및 `drawable-nodpi/ic_icon_preview_<id>.png` 5종 추가. PNG는 64색 팔레트로 정규화하고 모노크롬(테마 아이콘) 레이어는 공용 앰버 마스크를 공유해 리소스 증가를 약 1.2 MB(APK 585 KB → 1.17 MB)로 억제.
- 테스트: JVM 591 → **693체크**(아이콘 5종 정의/라벨/별칭명/유효성/전환 상태·순서, 매니페스트 별칭 5개·enabled 1개·MainActivity 필터 없음·아이콘/리소스 연결, `LauncherIcons`의 `DONT_KILL_APP`·켜기 우선·실패 처리·`sync`, 화면 배선과 `recreate()` 금지), `padcts.sh` 80체크, CI 도우미 38체크 그대로.
- 알려진 미검증: OPD2515 실기기에서의 아이콘 즉시 반영·ColorOS 런처 캐시·전환 중 태스크/타일/감시 유지

## 변경점 (v0.2)

- **인터랙티브 STATUS 체크리스트 + 호출 시간/경로 표시 빌드**: `dev.warage.padcts` v0.2 (versionCode 14), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개. (버전 규칙: 뒷자리 10 초과 시 올리고 끝 `.0` 생략 → `v0.1.12` 다음은 `v0.2`)
- **STATUS 카드 (`StatusCheck.java` · `Views.checkRow` · `MainActivity`)**: 상단에 `N/7 준비됨` 준비 배지(핵심 7항목: 임시 루팅·알림 권한·Google 앱·기본 어시스턴트·화면 읽기·Breeno·HeyTap 앱스토어, 선택 사항인 Breeno 로그 감시·빠른 호출은 제외). 9개 행 모두 리플이 있는 탭 가능 행으로 바꾸고, 탭하면 그 행에 스피너와 `확인 중…`을 띄운 뒤 그 항목만 다시 읽어 결과 콜아웃(성공/주의/위험)으로 보여 줍니다. 상태 스크립트에 `warm=running|stopped` 해석(`StatusParser.warmRunning`)을 추가해 **빠른 호출** 행에 `대기 중`/`꺼짐`을 표시합니다.
- **탭 → 바로 고치기**: `알림 권한`은 `checkSelfPermission(POST_NOTIFICATIONS)`와 `NotificationManager.areNotificationsEnabled()`를 실시간으로 읽어, 미허용이면 탭 한 번으로 시스템 권한 요청(Android 13+, 아직 거부 이력이 없거나 다시 물을 수 있을 때) 또는 이 앱 알림 설정 화면(`ACTION_APP_NOTIFICATION_SETTINGS`, 실패 시 앱 상세 설정)으로 이동합니다. 감시 시작 때의 권한 요청과 STATUS 행의 요청을 `notifRequestForWatch`로 구분해, 행에서 허용해도 감시가 저절로 시작되지 않습니다. `HeyTap 앱스토어`가 비활성이면 앱 설정 열기 버튼(`ACTION_APPLICATION_DETAILS_SETTINGS`)을, su 실패는 Shark-en v2.6.1·KernelSU v3.3.1 안내를, Google 앱·기본 어시스턴트·화면 읽기·Breeno는 SETUP의 해당 버튼 안내를 콜아웃으로 보여 줍니다.
- **busy 가드 (`StatusCheck.canTap`)**: `busy`(설정/복구) · `watchBusy` · `triggering` · 첫 상태 로딩 · 다른 행 재검사 중에는 탭을 무시해 단일 작업 스레드와 상태가 충돌하지 않습니다.
- **호출 소요 시간 + 경로 (`CtsRepository.TriggerOutcome.elapsedMs` · `TriggerPlan.outcomeHeadline/pathLabel` · `TriggerRunner`)**: `trigger()` 시작부터 결과까지 `System.nanoTime()`으로 측정해 결과 콜아웃·토스트·마지막 실행 기록에 `제미나이 호출 완료 · 12ms (빠른 호출)`처럼 표시합니다. 경로는 `warm`→`빠른 호출`, `direct`→`기본 호출`, 그 밖의 `am start`/`monkey`→`폴백`입니다.
- 테스트: JVM 492 → **591체크**(알림 권한 판정·권한 요청/설정 인텐트 매핑·항목별 탭 재검사 결과·busy 가드·빠른 호출 상태 표시·준비 배지 개수·호출 시간/경로 헤드라인·매니페스트 0.2/14 및 권한 정확히 3개 유지), `padcts.sh` 80체크, CI 도우미 38체크 그대로.
- 알려진 미검증: OPD2515 실기기에서의 탭 재검사·알림 설정 이동·실제 ms 수치(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.12)

- 반응속도 최적화 빌드: `dev.warage.padcts` v0.1.12 (versionCode 13), minSdk 28, targetSdk 35, 권한 3개 그대로 · 훅 0개
- **상주(워밍업) 루트 헬퍼 (`TriggerHelper daemon` · `HelperProtocol` · `WarmDispatcher`)**: 감시를 켤 때 `padcts.sh warm`으로 `app_process --nice-name=padcts-warm`를 한 번 띄워 `IVoiceInteractionManagerService` 바인더·메서드를 캐시. stdin 한 줄 명령 `gemini`/`cts` → 캐시된 바인더로 `showSessionFromSession` 즉시 호출(응답 한 줄 즉시 flush). `ping`→`pong`, `quit`→`bye` 후 종료, 빈 줄 무응답, 잘못된 명령 usage, EOF 자가 종료. `DeadObjectException`이면 1회 재바인딩+1회 재시도(`reason=dead_binder`), 원샷 `TriggerHelper cts|gemini`는 폴백으로 유지.
- **앱 패스트 패스 (`WarmClient` · `WarmHelper` · `CtsRepository.trigger`)**: 헬퍼가 살아 있으면 파이프 한 줄로 끝(타임아웃 900ms) — `su` 포크·`app_process` 콜드 스타트·`padcts.sh status`(10여 개 자식 프로세스)·바인더 조회 제거. 무응답/EOF면 연결 폐기 → 1회 재시작(ping 2.5s) 후 1회 재전송, 그래도 안 되면 기존 `padcts.sh trigger`→`am start` 폴백. 원탭 테스트 버튼·빠른 설정 타일도 헬퍼가 살아 있으면 우선 재사용하고 꺼져 있으면 기존 경로.
- **종료 안전성 (`WatcherService` · `padcts.sh`)**: 감시 시작 시 `WATCH_STOP_LOCK` 안에서 `watch-stop` → 배포 확인 → `WarmHelper.start()` → logcat, 시작 중 `stopping || gen != generation`이면 새 헬퍼 즉시 `stop()`, `onDestroy`에서 `WarmHelper.stop()`(파이프 EOF로 헬퍼 자가 종료). `watch-stop`이 `warm.pid`(=`/proc/<pid>/cmdline`의 `padcts-warm`/`padcts.sh warm` 검증, PID 재사용·유사 이름 프로세스 불신)까지 함께 정리. `padcts.sh`에 `warm`/`warm-stop`/`warm-status`, `status`에 `warm=running|stopped`·`warm_pid` 추가.
- 테스트: JVM 344 → **492체크**(프로토콜·바인더 캐시·`DeadObjectException` 재바인딩 1회 재시도·`serve` 루프·`WarmClient` 타임아웃/EOF/쓰기 실패·배선 소스 검사·매니페스트 0.1.12/13), `padcts.sh` 53 → **80체크**(warm 데몬·프로토콜·EOF/quit 종료·`watch-stop` 연동·PID 검증·이전 헬퍼 교체), CI 도우미 38체크 그대로.
- 알려진 미검증: OPD2515 실기기 동작·실제 ms 단축 수치 측정(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.11)

- 최근 앱 숨기기 토글 추가 빌드: `dev.warage.padcts` v0.1.11 (versionCode 12), minSdk 28, targetSdk 35
- **최근 앱(작업 전환)에서 숨기기 토글 (기본 꺼짐, `MainActivity`·`RecentAppsHider`·`RecentsHide`)**: `RECENTS` 카드에서 `ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents(boolean)`로 이 화면의 작업을 최근 앱 목록에서 숨기거나 다시 표시. 설정은 `ui` SharedPreferences의 `hide_from_recents` boolean(기본 `false`)에 저장하고, 토글 변경 즉시 + `onCreate()`/`onResume()`에 적용.
- **본 화면 작업만 대상 / 에지 케이스 방어**: `activity.getTaskId()`와 같은 작업에만 적용해 타일 트램폴린 `TriggerActivity` 태스크(`taskAffinity=""`, 매니페스트 `excludeFromRecents="true"`)를 건드리지 않음(토글을 꺼도 트램폴린이 최근 앱에 나타나지 않음). `getAppTasks()` null/RuntimeException, null `AppTask`, `TaskInfo` 없음, `baseActivity` null(→`baseIntent` 보완), `setExcludeFromRecents`의 `SecurityException`·RuntimeException, 잘못된 타입의 저장값까지 앱이 죽지 않고 카드 안내로 처리. 기존 `onBackPressed()`/테마 전환 가드와 무관하게 동작.
- 테스트: JVM 309 → **344체크**(저장/복원·기본 OFF·실패 경로, 태스크 선택·TriggerActivity 제외·중복 제거, 적용 시점·토글 저장→적용 순서·안내 문구·매니페스트 0.1.11/12), `padcts.sh` 53체크, CI 도우미 38체크 그대로. `ci/emulator-smoke.sh` 문구 검증에 "최근 앱에서 숨기기" 추가.
- 알려진 미검증: OPD2515 실기기 동작(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.10)

- 진행 중 작업 보호 빌드: `dev.warage.padcts` v0.1.10 (versionCode 11), minSdk 28, targetSdk 35
- **설정·복구·트리거·감시 전환 중 [뒤로가기]로 나갔다 다시 열면 같은 작업이 겹쳐 실행되던 문제 (`MainActivity`)**: PadCTS `MainActivity`에는 PadFont와 달리 루트 작업 중 뒤로가기 가드가 없어서, [순정 복구](최대 25초 `su` 스크립트)·설정 작업·트리거 계획·감시 켜기/끄기가 도는 동안 뒤로가기로 액티비티를 닫으면 `worker`는 계속 돌지만 결과는 `alive()` 가드에 버려지고, 다시 열면 새 인스턴스가 `busy/triggering/watchBusy=false`로 시작해 두 번째 작업을 겹쳐 실행하거나(트리거는 정적 `WORKER`에 뒤에 대기해 한 번 더 실행) 상태 카드가 실제와 어긋날 수 있었음 → `onBackPressed()`에서 `busy || triggering || watchBusy`인 동안 "작업이 진행 중이에요…" 토스트만 띄우고 화면에 머무름(Home은 그대로 동작).
- **트리거·감시 전환 직후 테마 버튼을 누르면 진행 중 작업의 결과·상태가 사라지던 문제 (`MainActivity`)**: 테마 버튼은 `busy`만 막고 `triggering`/`watchBusy`는 막지 않아, 트리거·감시 시작 직후 1~수 초 안에 테마를 바꾸면 `recreate()`로 옛 인스턴스가 파괴되어 결과 콜백과 지연 상태 재확인(900/2500ms)이 버려짐(새 화면은 `triggering/watchBusy=false`로 시작해 트리거 출력이 사라지고 감시가 켜졌는데도 "꺼짐"으로 보일 수 있음) → 테마 전환도 `busy || triggering || watchBusy`인 동안 멈춤.
- 테스트: JVM 307 → **309체크**(뒤로가기 busy/triggering/watchBusy 가드, 테마 전환 가드, 매니페스트 0.1.10/11 갱신), `padcts.sh` 53체크, CI 도우미 38체크 그대로.
- 알려진 미검증: OPD2515 실기기 동작(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.9)

- 구성 변경 생명주기 수정 빌드: `dev.warage.padcts` v0.1.9 (versionCode 10), minSdk 28, targetSdk 35
- **글꼴 크기·화면 배율·언어 변경으로 액티비티가 재생성되면 진행 중인 설정·트리거·감시 작업이 끊기던 문제 (`AndroidManifest.xml`)**: `configChanges`에 `fontScale|density|locale|layoutDirection`이 없어, 백그라운드에서 이 설정들을 바꾸면 액티비티가 파괴(`worker.shutdown()`, 실행 중인 `su` 작업은 계속 돌고 결과는 버려짐)되고 다시 열면 `busy=false`로 시작해 설정 작업을 겹쳐 실행하거나 감시 상태 표시가 실제 서비스와 어긋날 수 있었음 → 네 항목을 `configChanges`에 추가해 재생성 없이 `onConfigurationChanged()`→`render()`로 다시 그림(작업·상태 유지)
- **CI 스모크 실패 스크린샷(`ui-fail.png`)이 아티팩트에 올라가지 않던 문제 (`ci/build.yml`)**: 스크립트 `cleanup()`은 실패 시 `ui-fail.png`를 만들지만 `Upload UI smoke-test artifacts` path 목록에 빠져 있어 실패 화면만 유실됨 → `ui-fail.png` 추가, `tests/ci-test.sh`에서 업로드 목록 포함 검사
- 테스트: JVM 306 → **307체크**(매니페스트 0.1.9/10, `configChanges` 검사), `padcts.sh` 53체크, CI 도우미 37 → **38체크**(아티팩트 목록 검사에 `ui-fail.png` 추가)
- 알려진 미검증: OPD2515 실기기 동작(정식 `v1.0.0` 보류 사유)

## 변경점 (v0.1.8)

- **순정 복구가 일부만 적용돼도 초기값 백업(`backup.env`)을 지워 버리던 문제 (`Commands.restoreScript`·`CtsRepository.restoreStock`)**: 복구 스크립트가 `settings put`/`pm`/`settings delete`를 실행한 뒤 마지막에 `rm -f backup.env`까지 한 번에 지웠고, 스크립트에는 `set -e`가 없어 한 명령이 실패하거나 25초 시간 초과로 끊겨도 백업이 사라졌음. 게다가 앱은 값이 저장된 초기값과 달라도 "복구 명령을 실행했어요"라는 성공 콜아웃만 띄웠음 → 복구 스크립트는 값만 되돌리고, 앱이 상태를 다시 읽어 저장된 값과 **모두 일치할 때만** `Commands.removeBackupScript()`로 `backup.env`를 정리. 일치하지 않으면 문제 콜아웃으로 알리고 백업을 남겨 [순정 복구]를 다시 시도할 수 있게 함(이미 있던 `removeBackupScript()`를 실제로 사용).
- **su를 찾지 못할 때 상태 카드에 Java 오류 원문만 보이던 문제 (`MainActivity`)**: 루팅 전(su 바이너리 없음)에는 첫 배포가 실패해 `statusReadError`에 `준비 파일 배포 실패: Cannot run program "su" …`가 들어가고, 상태 카드의 "임시 루팅(su)이 필요해요" 콜아웃이 Shark-en 안내 대신 이 원문만 표시됐음 → 안내 문구("Shark-en v2.6.1로 임시 루팅하고 KernelSU v3.3.1에서 PadCTS의 su 요청을 허용하세요.")를 항상 먼저 보여 주고 오류 상세는 다음 줄에 덧붙임.
- 테스트: JVM 302 → **306체크**(복구 스크립트가 `backup.env`를 지우지 않음, `removeBackupScript()` 동작, `restoreStock`이 일치 확인 뒤에만 `removeBackupScript()` 호출, 부분 복구 시 문제 보고, Shark-en 안내 병기), `padcts.sh` 53체크, CI 도우미 37체크 그대로, `PadCTS v0.1.8` (versionCode 9).

## 변경점 (v0.1.7)

- **타일 실행 중 화면 회전·다크 모드 전환·글꼴 크기 변경 시 같은 동작이 두 번 실행되는 문제 (`TriggerActivity`)**: 타일이 여는 투명 트램폴린 액티비티에는 `configChanges`가 없고 `fired` 상태도 저장하지 않아, 트리거 계획(`su` 호출 여러 번, 수 초)이 진행되는 동안 구성 변경으로 액티비티가 재생성되면 새 인스턴스가 같은 인텐트로 처음부터 다시 `runTrigger()`를 실행했음 → `fired`를 `onSaveInstanceState`로 저장해 재생성된 인스턴스는 `onCreate`에서 바로 `finish()`하고 다시 실행하지 않음.
- **감시 시작 시 이전 결과·오류 콜아웃이 남던 문제 (`MainActivity`)**: `onWatchToggle(false)` 시작 경로가 `notice`/`problem`을 지우지 않아, 앞선 설정 작업의 완료 콜아웃이나 끄기 오류 콜아웃이 새 감시 시작 뒤에도 함께 보였음 → 시작 시도 전에 둘을 모두 비움.
- **첫 상태 읽기 실패 뒤 화면에 돌아와도 자동 재시도가 없던 문제 (`MainActivity`)**: `onResume()`의 조용한 재확인 조건이 `status != null`을 요구해, 첫 상태 읽기가 실패(`status == null`)한 뒤 앱으로 돌아오면 상태가 "확인 중…"에 머물렀음 → `statusLoading` 중이 아니면 `status == null`일 때도 `refreshStatusQuiet()`로 재시도.
- 테스트: JVM 299 → **302체크**(타일 트램폴린 `fired` 저장·재생성 시 재실행 금지, 시작 경로 콜아웃 초기화, `onResume` 조건), `padcts.sh` 53체크, CI 도우미 37체크 그대로, `PadCTS v0.1.7` (versionCode 8).

## 변경점 (v0.1.6)

- **하단 버전 표기가 v0.1.4에 머물러 있던 문제 (`MainActivity`)**: GUIDE 카드 아래 캡션은 `PadCTS v0.1.4 · …`처럼 손으로 적은 문자열이었고 v0.1.5 버전 범프가 이 문자열을 놓쳐, v0.1.5 APK 화면에는 여전히 `v0.1.4`가 표시됐음 → 이제 설치된 패키지의 `versionName`을 읽어 `versionLabel()`로 표시(`API 33+ PackageInfoFlags.of(0)` 분기)하므로 앞으로 버전을 올려도 표기가 어긋나지 않음. 회귀 테스트로 하드코딩 금지를 검사.
- **감시 끄기 작업이 예외로 죽으면 버튼이 영구 비활성 (`MainActivity`)**: `onWatchToggle(true)`의 작업 스레드가 `stopWatcherProcess()`·`readStatus()`에서 예외를 던지면 `watchBusy=false`로 돌아오지 못해 감시 버튼이 다시 활성화되지 않던 경로 → 작업 전체를 `try/catch (Throwable)`로 감싸 성공 시 상태 갱신, 실패 시 `감시를 끄는 중 오류: …` 표시와 함께 `watchBusy`를 항상 해제.
- 테스트: JVM 297 → **299체크**, `padcts.sh` 53체크, CI 도우미 37체크 그대로, `PadCTS v0.1.6` (versionCode 7).

## 변경점 (v0.1.5)

- **알림 [끄기]로 감시를 끈 뒤 화면의 [끄기] 버튼을 누르면 감시가 다시 켜지던 문제 (`MainActivity`)**: 버튼은 렌더링 시점의 `watcherRunning(status)`로 “끄기/켜기” 문구가 정해지는데, 클릭 핸들러 `onWatchToggle()`은 누른 순간 같은 조건을 다시 계산해 정지/시작을 갈랐음 → 알림 패널 [끄기]로 서비스가 멈춘 뒤(`running=false`) 화면에 남은 [끄기] 버튼을 누르면 시작 경로로 가서 감시가 되살아남(루트 `logcat` 루프가 EOF로 끝난 뒤에도 동일). 버튼이 렌더링된 동작을 그대로 전달(`() -> onWatchToggle(true/false)`)하고, `onWatchToggle(boolean stop)`은 [끄기]이면 살아 있는 상태와 무관하게 정지·`watch-stop` 정리·상태 재확인을 수행.
- **`onResume()` 상태 재확인 (`MainActivity`)**: 첫 실행 이후 `busy`/`triggering`/`watchBusy`가 아닐 때 화면으로 돌아오면 `refreshStatusQuiet()`로 상태를 다시 읽어, 알림 [끄기]·로그 루프 종료·프로세스 정리로 바뀐 감시 상태를 버튼·안내·상태 카드에 반영.
- **CI 스모크 신뢰성 (`ci/emulator-smoke.sh`·`ci/build.yml`)**: 설치 직후·실행 직전 `adb logcat -c`/`adb logcat -b crash -c`로 버퍼를 비우고, crash/FATAL 판정을 `dev.warage.padcts` 패키지를 가리키는 크래시만으로 한정(무관한 시스템 크래시로 실패하지 않음). 실패 시 `trap cleanup EXIT`로 `logcat.txt`·`logcat-crash.txt`·`ui-fail.png` 수집, `ci/build.yml` push 경로에 `ci/**` 추가.
- 테스트: JVM 294 → **297체크**, `padcts.sh` 53체크, CI 도우미 33 → **37체크**, `PadCTS v0.1.5` (versionCode 6).

## 변경점 (v0.1.4)

- **첫 배포 경합 (`Commands`·`CtsRepository`)**: `deployIfNeeded()`의 확인과 `deploy()`의 `cat > padcts.sh`/`trigger-helper.dex`(최종 경로 직접 덮어쓰기)가 직렬화되지 않아, 앱을 막 열어 상태 새로고침과 타일 트리거가 동시에 첫 배포를 하면 한쪽이 파일을 비운 사이 다른 쪽이 `sh padcts.sh status`를 실행할 수 있었음 → `.new`에 쓰고 `chmod` 후 `mv -f`로 원자적 교체, `DEPLOY_LOCK`으로 `deploy()`·`deployIfNeeded()` 직렬화.
- **감시 스레드가 예외로 죽으면 `running=true` 인 채 복구 불가 (`WatcherService`)**: `resolveIds()`·`handleEvent()`의 런타임 예외가 `finishLoop()`를 건너뛰면 `running=true`·알림·`watch_on=true`가 남고, 다시 [켜기]를 눌러도 `running` 때문에 새 감시가 시작되지 않았음 → 감시 스레드 전체를 `try/catch (Throwable)` + `finally`로 감싸 `!stopping && gen == generation`일 때만 `finishLoop()` 실행, 예외는 `lastError`("감시 처리 오류: …")로 기록.
- **이미 실행 중인 감시에 [켜기]가 다시 들어오면 알림이 "준비 중…"에 머묾**: `onStartCommand()`가 `running`일 때 `updateNotification(null)`로 마지막 이벤트 문구를 복구. `MainActivity.startWatch()`는 900ms 확인에서 아직 실행 중이 아니면 2500ms에 한 번 더 상태를 조용히 다시 읽음(`watch.pid`는 `su` 두 번 왕복 뒤에 쓰임).
- 테스트: JVM 288 → **294체크**, `padcts.sh` 53체크, CI 도우미 33체크, `PadCTS v0.1.4` (versionCode 5).

## 변경점 (v0.1.3)

- **빠른 끄기→켜기 시 새 감시가 이전 정리 스레드에 죽던 경합 (`WatcherService`)**: `WATCH_STOP_LOCK` + `generation`으로 `watch-stop` 재시도를 자기 세대에 묶음. 새 서비스가 시작(`running=true`, 새 세대)하면 이전 정리 스레드는 즉시 중지. `startLoop`는 이전 감시 정리와 새 `su logcat` 시작을 같은 잠금 안에서 수행. 고아 정리(`cleanOrphanWatcher`)는 `WatcherService.stopOrphanIfIdle(...)`로 직렬화하고 실제로 정리했을 때만 `watch_on`을 내림.
- **CI `ui-smoke-test` 실행 불가 수정 (`ci/build.yml` → `ci/emulator-smoke.sh`)**: android-emulator-runner는 다중 줄 `script:`를 줄마다 별도 `sh -c`로 실행해 변수·함수·`for`가 깨짐 → `script: bash ci/emulator-smoke.sh` 한 줄로 교체. `pipefail` 아래에서 큰 `dumpsys`/`logcat`을 파이프로 `grep -q`에 넘기지 않고 파일 저장 후 grep.
- 테스트: JVM 285 → **288체크**, `padcts.sh` 53체크, CI 도우미 신규 **33체크** (`tests/ci-test.sh`), `PadCTS v0.1.3` (versionCode 4).

## 변경점 (v0.1.2)

- **감시를 켜자마자 끄면 루트 `logcat`이 고아로 남던 문제 (`WatcherService`)**: 감시 스레드가 `su logcat`을 띄운 직후에도 `stopping`을 다시 확인해 이미 종료 중이면 그 프로세스를 죽이고 `watch-stop`으로 정리. `stopWatcherProcessWithRetry()`로 방금 시작한 감시 셸의 `watch.pid` 작성까지 200ms×5회 재시도해 확실히 종료. `proc`은 `volatile`.
- **서비스가 죽은 뒤 남은 pidfile을 "실행 중"으로 보여 주던 문제 (`MainActivity`)**: 이 프로세스의 `WatcherService.running`이 참일 때만 감시를 실행 중으로 취급(`watcherRunning`). 서비스가 없는 `watch.pid`는 고아로 보고 상태 읽기 스레드에서 `stopWatcherProcess()`로 정리(`cleanOrphanWatcher`).
- 테스트: JVM 280 → **285체크**, `padcts.sh` 53체크, `PadCTS v0.1.2` (versionCode 3).

## 변경점 (v0.1.1)

- **앱 종료 후 비동기 콜백 크래시 수정**: 종료된 Activity에서 작업 스레드에 다시 `submit`해 `RejectedExecutionException`이 나던 경로(트리거 완료 콜백, 감시 시작 900ms 뒤 새로고침, 작업 완료 콜백)를 `postUi`/`submitTask` 가드로 막았습니다. 감시 서비스 시작이 거부돼도 앱이 죽지 않고 이유를 표시합니다.
- **PID 재사용 안전 (`padcts.sh`)**: `watch.pid`의 PID가 실제 `logcat`/`padcts.sh watch` 프로세스인지 `/proc/<pid>/cmdline`으로 확인한 뒤에만 `watcher=running`으로 보고하고 종료합니다. 재사용된 PID는 죽이지 않고 오래된 pidfile만 지웁니다.
- **`backup.env` 원자적 쓰기**: `backup.env.tmp`(0600) → `mv -f` 교체, 빈 파일은 `backup=absent` 취급.
- **로그 감시 게이트 정확도**: 신선도·중복 검사를 통과하지 못한(재생·오래된) POWER 줄이 1초 꼬리 규칙의 기준 시각을 덮어써 정상 HOME 길게 누르기를 삼키던 문제를 수정. 감시 종료 사유에는 감시 프로세스 자신의 오류(`logcat:`·`su:`·`sh:`·`app_process:`·`padcts-helper:`)만 기록(`LogLineMatcher.processErrorLine`).
- 테스트: JVM 257 → **280체크**, `padcts.sh` 46 → **53체크**, `PadCTS v0.1.1` (versionCode 2).

## 변경점 (v0.1.0)

- 첫 공개 빌드: `dev.warage.padcts` v0.1.0 (versionCode 1), minSdk 28, targetSdk 35, **prerelease**
- `su` 전용(임시 루트) 구조 — Xposed/Vector/Zygisk/런처 훅 0, `INTERNET`/`READ_LOGS`/`WRITE_SECURE_SETTINGS`/접근성 권한 0
- 순수 Java 코어: `Commands`(셸 인용·패키지/컴포넌트/설정 키 검증), `BackupEnv`(backup.env 포맷·파싱·복구 스크립트), `StatusParser`, `LogLineMatcher`(Breeno/전원 로그 분류 + 디바운스 게이트), `TriggerPlan`(CTS/제미나이 대체 순서)
- `su` 헬퍼: `padcts.sh` (`status | trigger | watch | watch-stop`) + `trigger-helper.dex`(`app_process`로 `showSessionFromSession` 호출)
- 빠른 설정 타일 2종(`서클 투 서치 (CTS)`, `제미나이`) + 투명 트램폴린 `TriggerActivity`(패널 접힘 대기)
- Ember 스타일 UI: STATUS / SETUP / TRIGGERS / GUIDE, 다크 기본 + 라이트 토글, 커스텀 아이콘(적응형·모노크롬·mipmap 5종·docs/icon.png)
- 선택형 Breeno 로그 감시 포그라운드 서비스(기본 꺼짐, 알림 [끄기], `specialUse` 타입)
- 테스트: JVM 257체크 + `padcts.sh` 46체크, GitHub Actions CI + Android Emulator UI 스모크 테스트 워크플로(`ci/build.yml`)
- GPL-3.0-only, `wolfdate25/ember` UI·`JngVedere/OPD2515_CST` 참고 크레딧 포함

## 라이선스

GPL-3.0-only. 자세한 제3자 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)를 참고하세요.
