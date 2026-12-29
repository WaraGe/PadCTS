<div align="center">

# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

**OPPO Pad Mini · OPD2515 · ColorOS 17**　[최신 배포 APK](https://github.com/WaraGe/PadCTS/releases/latest) · [상세 설치 가이드](GUIDE-v1.0.md) · [변경 이력](CHANGELOG.md)

**v1.3.3** · **다시 비교(쿨다운·잠금·화면 꺼짐 실패 후 재시도) + 두 프로브 모두 `no_focus`일 때 시도 횟수 표시 + `AppUpdater` 2048자 상수·실제 GitHub 302 `Location` 통과·정확 자산 호스트 + 탭 바 드래그 시작 중복 햅틱 수정 + 투명도 초안 정리 + 감사 3건** — 호출이 실행되지 못한 실패(`cooldown`/`lock`/`screen_off`)에만 같은 판정 연습 안에서 **[다시 비교]** 버튼을 다시 보여 주고, 0.7초·1.4초 프로브가 모두 `no_focus`이면 "화면 포커스 확인 {1}회 시도" 문장을 표시합니다(10번째 필드 `probeNoFocus`). `AppUpdater`는 모든 URL 검증에 `DOWNLOAD_URL_MAX = 2048`을 쓰며 실제 GitHub 릴리스 302 `Location`(약 941자 서명 쿼리) 통과를 라이브 확인하고, 다운로드 호스트는 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치만 허용합니다. 크리스탈 유리 탭 바는 드래그를 시작하는 첫 MOVE의 경계 틱을 생략해 잡기 햅틱과 겹치던 이중 `CLOCK_TICK`을 막고, 무한대 좌표도 fail-closed로 처리합니다. 투명도 % 입력 초안은 공백을 먼저 trim해 4자로 자르고 `-0`/`-000`을 거부하며, 초안 복원은 적용 콜백을 호출하지 않습니다. 감사로 사전 거부 실패가 2.5초 쿨다운을 시작하던 문제, `Lang.format` 자리표시자 재치환, 릴리스 확인 예외 시 재시도 간격 미기록을 고쳤습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.3 릴리스 노트](docs/releases/v1.3.3.md). v1.3.2의 화면 열림 판정 `mCurrentFocus` 우선 규칙·비교 실패 사유 코드(`cmp_fail_*`)·긴 릴리스 노트 접기/펼치기·서명 키 지문 요약(`baebebd3…66fdff`)·다운로드 경로·`.sha256` 정책, v1.3.1의 탭 바 경계 햅틱 수정·비교 안내·초안 보존, v1.3.0의 판정 연습 → 실제 호출 비교·숫자 입력 초안 보존도 그대로 유지합니다. 또한 v1.2.6의 전체 반투명 크리스탈 유리 탭 바와 v1.2.5의 UI/UX 개편·단계별 진단도 그대로입니다.

하단 제스처 바를 길게 눌러 **서클 투 서치**를 열고, 전원 버튼을 길게 눌러 **Gemini**를 실행합니다. 버튼 동작을 바꾸고 싶지 않다면 빠른 설정 타일만 추가해도 됩니다.

## 어떤 방식으로 실행할까요?

| 실행 방법 | 사용할 때 | Breeno 로그 감시 |
|---|---|---|
| 홈의 실행 버튼 | Google 설정이 제대로 됐는지 처음 테스트할 때 | 불필요 |
| 빠른 설정 타일 | 다른 앱에서 알림창을 내려 직접 호출할 때 | 불필요 |
| 하단 바 또는 전원 버튼 길게 누르기 | 화면을 보면서 바로 검색하거나 질문할 때 | 필요 |

PadCTS는 임시 루팅 권한(`su`)으로 Google 어시스턴트를 호출합니다. 길게 누르기를 사용하면 포그라운드 서비스가 시스템 로그에서 Breeno 호출 시도와 전원 버튼 이벤트를 감지합니다. 감시 중에는 호출을 처리할 도우미를 미리 실행해 대기 시간을 줄입니다. 원본 로그는 저장하거나 전송하지 않습니다.

## 처음 설치할 때

[최신 릴리스](https://github.com/WaraGe/PadCTS/releases/latest)의 **Assets**에서 `.apk` 파일을 받아 설치하세요. `.sha256`은 다운로드한 파일의 무결성을 확인할 때 씁니다.

| 준비물 | 역할 |
|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 무선 디버깅 또는 PC의 ADB로 시작해 Shark-en 연결을 준비합니다. |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 태블릿을 완전히 재부팅하기 전까지 임시 루팅을 활성화합니다. |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadCTS에 슈퍼유저 권한을 부여합니다. 기존 기기 가이드에서 확인한 버전이며 다른 버전은 커널 모듈과 맞지 않을 수 있습니다. |

이미 임시 루팅을 마쳤다면 3번부터 진행하세요. PadCTS와 PadFont를 함께 쓰면 **앱별로 권한을 허용**해야 합니다.

<div align="left">

1. Shizuku를 시작하고 Shark-en의 연결 요청을 허용합니다. Shark-en에서 `authorized`가 표시되는지 확인하세요.
2. **Root manager → KernelSU**를 선택하고 **One-click root**를 한 번 누릅니다. 로그에 `DONE`이 표시될 때까지 기다리세요.
3. KernelSU → **슈퍼유저**에서 PadCTS를 허용합니다.
4. PadCTS 홈에서 **다시 확인**을 누릅니다. ‘임시 루팅 (su)’ 항목이 연결되면 준비가 끝납니다.

</div>

PC로 여러 앱을 한 번에 설치하려면 [Windows 설치 명령과 단계별 안내](GUIDE-v1.0.md)를 참고하세요.

## Google 설정과 첫 실행

<div align="left">

1. Google 앱이 설치되어 있고 사용 설정 상태인지 확인합니다.
2. PadCTS의 **SETUP**에서 **Google 기본 어시스턴트로 설정**과 **화면 읽기 켜기**를 차례로 누릅니다.
3. 홈에서 서클 투 서치와 Gemini를 각각 실행해 봅니다. 서클 투 서치가 열리면 화면의 글자나 이미지에 원을 그려 검색하세요.
4. 실행되지 않으면 홈의 상태 목록에서 Google 앱, 기본 어시스턴트, 화면 읽기 항목을 각각 눌러 다시 검사합니다.

</div>

### 빠른 설정 타일 추가

화면 위에서 내려 빠른 설정을 펼치고 **편집**을 누릅니다. <strong>서클 투 서치 (CTS)</strong>와 **제미나이**를 원하는 위치로 옮겨 저장하세요. 타일을 누르면 패널이 닫힌 뒤 선택한 기능이 열립니다. 여기까지만 사용하면 Breeno를 그대로 두어도 됩니다.

### 길게 누르기 설정

<div align="left">

1. 태블릿 **설정 → 시스템 탐색 → 제스처**에서 **제스처 가이드 바를 길게 눌러 Breeno 활성화**를 켭니다.
2. PadCTS에서 **Breeno 비활성화**를 누릅니다. 제스처 설정은 켜 두고 Breeno 앱만 비활성화해야 PadCTS가 감지할 호출 기록이 남습니다.
3. PadCTS의 알림을 허용하고 **Breeno 로그 감시**를 켭니다. 감시 알림이 표시되는지 확인하세요.
4. 다른 앱을 열고 하단 바와 전원 버튼을 각각 길게 눌러 봅니다. 감시를 멈추려면 앱 또는 알림에서 **끄기**를 누르세요.

</div>

## 동작하지 않을 때

| 증상 | 확인할 내용 |
|---|---|
| 타일은 되는데 하단 바만 무반응 | 제스처 옵션이 켜져 있고 Breeno 상태가 ‘비활성화’인지 확인합니다. ‘없음’이면 아래 복구 절차를 따르세요. |
| 오래 잠근 뒤 감시가 멈춤 | ColorOS에서 PadCTS의 백그라운드 활동과 자동 실행을 허용하고, 설정 → 배터리의 앱 빠른 동결(App Quick Freeze)에서 빼세요(`com.oplus.athena` 비활성화는 RAM 확장·최근 앱 전체 닫기가 꺼질 수 있음). 앱을 다시 열어 감시 상태와 루트 권한을 확인하세요. |
| 전원을 껐다 켠 뒤 실행되지 않음 | 임시 루팅을 다시 활성화하고 KernelSU 권한을 확인한 뒤 감시를 켜세요. 앱을 재설치할 필요는 없습니다. |

로그 연결이 끊기면 자동으로 다시 연결을 시도합니다. 감시가 계속 멈추면 아래 Breeno 복구 절차와 백그라운드 설정을 확인하세요.

<details>
<summary>Breeno가 ‘없음’으로 표시될 때 복구하기</summary>

PC에서 ADB 연결을 확인한 뒤 아래 명령을 순서대로 실행하세요. 첫 줄은 기기에 내장된 Breeno를 복원하고 두 번째 줄은 기본 사용자에서 비활성화합니다.

<div align="left">

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

</div>

PadCTS에서 **다시 확인**을 누르고 제스처 옵션을 확인하세요.

</details>

## 원래 설정으로 돌아가기

먼저 로그 감시를 끄고 **순정 복구**를 선택하세요. 설정을 변경하기 전 값은 `/data/adb/padcts/backup.env`에 백업됩니다. 감시만 끄면 Google 기본 어시스턴트와 Breeno 설정은 그대로 남습니다.

## 화면과 업데이트

<div align="left">

- 설정에서 시스템·라이트·다크 테마, 투명도, 언어와 앱 아이콘을 바꿀 수 있습니다.
- 길게 누르기가 자주 끊기면 홈의 **BACKGROUND** 카드에서 배터리 최적화와 자동 시작 설정을 확인하세요.
- **설정 → 앱 업데이트 → 업데이트 확인**에서 새 버전을 확인합니다. 같은 화면에서 실행 시 알림 팝업을 끌 수 있습니다.

</div>

</div>
