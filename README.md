<div align="center">

# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

**OPPO Pad Mini · OPD2515 · ColorOS 17**　[최신 배포 APK](https://github.com/WaraGe/PadCTS/releases/latest) · [상세 설치 가이드](GUIDE-v1.0.md) · [변경 이력](CHANGELOG.md)

**v1.3.4** · **비교 실패 사유 `not_open` 분리("안 열림" vs "확인 불가") + 업데이트 카드 마무리([주소 복사]·[공유]·대기 APK SHA-256 접이식) + SmoothOS v0.4.3 교차 패치(경계 햅틱 시계 역행 가드·`#` 제거 선형화·설치 서명 지문 프로세스 캐시) + 감사 6건** — 화면이 "안 열림"으로 명확히 판정된 경우(`SCREEN_NOT_OPENED`)에도 `probe`("화면 포커스 확인 불가")로 나오던 사유 라벨을 **`not_open`**("사유: Google 화면이 열리지 않음") 코드·6개 언어 라벨로 분리해 확인 불가와 안 열림을 구분합니다(`probe`는 포커스를 못 읽은 `SCREEN_UNKNOWN` 전용, dumpsys 권한 거부는 `permission`). 업데이트 카드에는 **[릴리스 페이지 열기]** 옆 **[주소 복사]**·**[공유]** 버튼(같은 릴리스 페이지 검증을 다시 거침)과 `릴리스 페이지: <주소>` 줄을 더했고, 대기 APK의 64자 SHA-256은 기본 짧은 형식과 **[SHA-256 전문 보기]·[접기]** 토글(펼침 상태 유지)로 정리했습니다. 탭 바 경계 햅틱은 `TabBarMotion.boundaryHapticDue`로 45 ms 스로틀과 시계 역행 오버플로를 먼저 막고, `TabBarMotion` 기하 헬퍼 4곳에 NaN/±∞ fail-closed를 더했으며, 릴리스 노트 `#` 제거는 인덱스 한 번 스캔으로 선형화했고, 설치 서명 지문은 성공한 값을 프로세스 수명 동안 캐시합니다. 감사로 `UpdateCenter.pendingSha`의 64-hex 검증과 600 dp에서 3버튼 한 줄이 잘리던 배치(주소 복사·공유를 둘째 줄로)를 고쳤습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.4 릴리스 노트](docs/releases/v1.3.4.md). v1.3.3의 호출 미실행 실패 뒤 [다시 비교]·`no_focus` 시도 횟수·`DOWNLOAD_URL_MAX = 2048`·탭 바 드래그 시작 중복 햅틱 수정·투명도 초안 정리, v1.3.2의 `mCurrentFocus` 우선 화면 판정·비교 실패 코드·릴리스 노트 접기·서명 지문, v1.3.1의 경계 햅틱 수정·다운로드 URL 정책, v1.2.6의 전체 반투명 크리스탈 유리 탭 바와 v1.2.5의 UI/UX 개편도 그대로 유지합니다.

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
