<div align="center">

# PadCTS

**한국어** | [English](docs/README.en.md) | [简体中文](docs/README.zh-CN.md) | [繁體中文](docs/README.zh-TW.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="120" alt="PadCTS 아이콘">

**OPPO Pad Mini(OPD2515 · ColorOS 17)에서 임시 루팅(`su`)만으로 서클 투 서치와 제미나이를 실행하는 앱**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 최신 버전 내려받기 (PadCTS-2.0.2.apk)**](https://github.com/WaraGe/PadCTS/releases/latest) · [변경 이력 (Releases)](https://github.com/WaraGe/PadCTS/releases) · [상세 설치 가이드 (GUIDE-v1.0.md)](GUIDE-v1.0.md)

지금 버전은 **2.0.2** (versionCode 79) · 패키지 `dev.warage.padcts` · [상세 설치 가이드](GUIDE-v1.0.md)

</div>

---

<div align="center">

### 앱 아이콘 5종

앱 설정에서 고를 수 있는 런처 아이콘입니다(기본 **앰버** · 누르면 런처에 바로 반영).

<table>
  <tr>
    <td align="center"><img src="res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="앰버 아이콘"><br><sub><b>앰버</b> (기본)</sub></td>
    <td align="center"><img src="res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="인디고 아이콘"><br><sub><b>인디고</b></sub></td>
    <td align="center"><img src="res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="오로라 아이콘"><br><sub><b>오로라</b></sub></td>
    <td align="center"><img src="res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="티타늄 아이콘"><br><sub><b>티타늄</b></sub></td>
    <td align="center"><img src="res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="바이올렛 아이콘"><br><sub><b>바이올렛</b></sub></td>
  </tr>
</table>

</div>

---

## 주요 기능

| 기능 | 설명 |
|---|---|
| **빠른 설정 타일 2종** | `서클 투 서치 (CTS)`, `제미나이`. 누르면 알림 패널이 접힌 뒤 바로 실행됩니다. |
| **홈 원탭 실행** | 홈의 실행 버튼으로 서클 투 서치와 제미나이를 각각 테스트하고 실행합니다. |
| **길게 누르기(선택, 기본 꺼짐)** | 하단 제스처 바를 길게 누르면 서클 투 서치, 전원 버튼을 길게 누르면 제미나이를 실행합니다. 켤 때만 Breeno 로그 감시(포그라운드 서비스)가 동작하며 원본 로그는 저장·전송하지 않습니다. |
| **원클릭 설정과 순정 복구** | Google 기본 어시스턴트 지정, 화면 읽기 켜기, Breeno 비활성화/복원. 바꾸기 전 값은 `/data/adb/padcts/backup.env`에 자동 백업되고 **순정 복구**로 되돌립니다. |
| **편의 기능** | 최근 앱 목록에서 PadCTS 화면 숨기기 토글(기본 꺼짐), 앱 아이콘 5종(앰버·인디고·오로라·티타늄·바이올렛), 테마(자동/라이트/다크), 리퀴드 글래스 UI, 6개 언어(한국어·English·中文·日本語·Русский·ไทย), 앱 내 업데이트(GitHub Releases, SHA-256 검증). |
| **최소 권한 · 훅 0개** | Xposed·Vector·Zygisk·런처 훅 없이 `su -c` 명령만 사용합니다. |

## 지원 환경

| 항목 | 내용 |
|---|---|
| 기기 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01(중국롬) 기준 |
| 안드로이드 | Android 9.0 이상 (minSdk 28) |
| 준비물 | Google 앱 설치·로그인 필수 · 임시 루팅(Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**) |
| 권한 | 5개 (아래 접기 참고) |
| 글로벌롬 | 기본 기능(빠른 설정 타일 2종·홈 원탭 실행·su 호출·앱 내 업데이트)은 Breeno 로그 감시 없이 그대로 사용 가능 · 권한 부여가 실패하면 개발자 옵션의 '권한 모니터링 사용 안 함'(글로벌롬 ColorOS 16+: 'Disable system optimization', 영문 UI에서만 보일 수 있음)을 켜고 다시 실행 |

## 설치 및 사용법

1. [Releases](https://github.com/WaraGe/PadCTS/releases/latest)에서 `PadCTS-2.0.2.apk`를 받아 설치합니다. `.sha256`으로 무결성을 확인할 수 있습니다.
2. 임시 루팅을 준비합니다: Shizuku 시작 → Shark-en에서 **Root manager → KernelSU** 선택 후 **[One-click root]**(`DONE` 확인) → KernelSU **슈퍼유저**에서 PadCTS 허용 → PadCTS 홈에서 **다시 확인**.
3. PadCTS의 **SETUP**에서 **Google 기본 어시스턴트로 설정**과 **화면 읽기 켜기**를 차례로 누른 뒤, 홈에서 서클 투 서치와 제미나이를 각각 실행해 확인합니다.
4. 길게 누르기를 쓰려면: 태블릿 **설정 → 시스템 탐색 → 제스처**에서 ‘제스처 가이드 바를 길게 눌러 Breeno 활성화’를 켜고 → PadCTS에서 **Breeno 비활성화** → 알림을 허용하고 **Breeno 로그 감시**를 켭니다. 빠른 설정 타일만 쓸 거라면 4번은 필요 없습니다.

<details>
<summary><b>준비물과 처음 설치 (단계별)</b></summary>

| 준비물 | 역할 | 링크 |
|---|---|---|
| Google 앱 (필수) | CTS·제미나이 실행 | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Shark-en 연결 준비(무선 디버깅 또는 PC ADB) | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 임시 루팅 (**v2.6.1 고정** — 2.6.10은 태블릿 설치 단계에서 멈춤) | [릴리스](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadCTS에 슈퍼유저 권한 부여 (**v3.3.1 고정** — v3.3.2 이상 금지) | [릴리스](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont (선택) | 시스템 글꼴 변경 | [릴리스](https://github.com/WaraGe/PadFont/releases/latest) |

1. **설정 → 태블릿 정보 → 빌드 번호 7번**으로 개발자 옵션을 켜고 **USB(또는 무선) 디버깅**을 켭니다. Google 앱을 설치하고 로그인합니다.
2. Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS를 설치합니다. ColorOS 보안 경고나 밀어서 인증이 뜨면 태블릿 화면에서 통과합니다. **Zygisk Next · Vector · Ember는 설치하지 마세요.**
3. Shizuku를 시작하고 Shark-en에서 `authorized`를 확인한 뒤 Root manager를 **KernelSU**로 고르고 **[One-click root]** → `DONE`이 나오면 KernelSU 관리자가 활성화됩니다. 실패하면 같은 부팅에서 반복하지 말고 재부팅 후 한 번만 다시 시도합니다.
4. KernelSU **[슈퍼유저]**에서 PadCTS를 허용하고, PadCTS STATUS 카드의 ‘임시 루팅 (su)’가 **허용**이면 준비 완료입니다.
5. **SETUP**에서 **Google 기본 어시스턴트로 설정** → **화면 읽기 켜기** → 알림 허용. 길게 누르기를 쓰려면 **Breeno 비활성화** → TRIGGERS의 **Breeno 로그 감시** 켜기. **[서클 투 서치 테스트]**, **[제미나이 테스트]**, 빠른 설정 타일로 확인합니다.
6. 완전 재부팅 뒤에는 임시 루팅이 풀립니다. 앱과 설정은 남아 있으므로 Shark-en으로 다시 루팅하고 KernelSU에서 PadCTS를 허용하면 바로 쓸 수 있습니다.

PC에서 여러 앱을 한 번에 설치하려면 [GUIDE-v1.0.md](GUIDE-v1.0.md)의 Windows(Linux 포함) 설치 명령을 참고하세요. 같은 내용이 앱 안 **GUIDE** 카드에도 6개 언어로 들어 있습니다.

</details>

<details>
<summary><b>빠른 설정 타일 추가 · 길게 누르기 설정</b></summary>

**빠른 설정 타일** — 화면 위에서 내려 빠른 설정을 펼치고 **편집**을 누른 뒤 <strong>서클 투 서치 (CTS)</strong> 와 **제미나이**를 원하는 위치로 옮겨 저장합니다. 타일을 누르면 패널이 닫힌 뒤 선택한 기능이 열립니다. 여기까지만 사용하면 Breeno를 그대로 두어도 됩니다.

**길게 누르기**

1. 태블릿 **설정 → 시스템 탐색 → 제스처**에서 **제스처 가이드 바를 길게 눌러 Breeno 활성화**를 켭니다.
2. PadCTS에서 **Breeno 비활성화**를 누릅니다. 제스처 설정은 켜 두고 Breeno 앱만 비활성화해야 PadCTS가 감지할 호출 기록이 남습니다.
3. PadCTS의 알림을 허용하고 **Breeno 로그 감시**를 켭니다. 감시 알림이 표시되는지 확인합니다.
4. 다른 앱을 열고 하단 바와 전원 버튼을 각각 길게 눌러 봅니다. 감시를 멈추려면 앱 또는 알림에서 **끄기**를 누릅니다.

감시를 켜면 호출을 처리할 도우미를 미리 실행해 대기 시간을 줄입니다. 원본 로그는 저장하거나 전송하지 않습니다.

</details>

<details>
<summary><b>동작하지 않을 때 · 원래 설정으로 돌아가기</b></summary>

| 증상 | 확인할 내용 |
|---|---|
| 타일은 되는데 하단 바만 무반응 | 제스처 옵션이 켜져 있고 Breeno 상태가 ‘비활성화’인지 확인합니다. ‘없음’이면 아래 복구 절차를 따르세요. |
| 오래 잠근 뒤 감시가 멈춤 | ColorOS에서 PadCTS의 백그라운드 활동과 자동 실행을 허용하고, 설정 → 배터리의 앱 빠른 동결(App Quick Freeze)에서 빼세요. 앱을 다시 열어 감시 상태와 루트 권한을 확인합니다. |
| 전원을 껐다 켠 뒤 실행되지 않음 | 임시 루팅을 다시 활성화하고 KernelSU 권한을 확인한 뒤 감시를 켜세요. 앱을 재설치할 필요는 없습니다. |
| 업데이트 설치가 막힘 | UPDATE 카드의 `[설정 열기]`에서 PadCTS의 ‘알 수 없는 앱 설치’를 허용합니다. SHA-256이 다르면 설치를 멈추고 파일을 남기지 않습니다. |

**Breeno가 ‘없음’으로 표시될 때 복구하기** — PC에서 ADB 연결을 확인한 뒤 아래 명령을 순서대로 실행합니다. 첫 줄은 기기에 내장된 Breeno를 복원하고, 두 번째 줄은 기본 사용자에서 비활성화합니다.

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

실행 후 PadCTS에서 **다시 확인**을 누르고 제스처 옵션을 확인합니다.

**원래 설정으로 돌아가기** — 먼저 로그 감시를 끄고 **순정 복구**를 선택합니다. 변경 전 값은 `/data/adb/padcts/backup.env`에 백업됩니다. 감시만 끄면 Google 기본 어시스턴트와 Breeno 설정은 그대로 남습니다.

**알아 둘 점**

- KernelSU는 **v3.3.1을 유지**하세요(v3.3.2 이상은 소프트 리부팅이 깨질 수 있음). Breeno는 ‘비활성화’가 정상이며 삭제하지 마세요.
- 감시자와 타일은 화면이 켜져 있고 잠금이 해제된 동안 동작합니다. 다른 감시 앱(OpdCTS 등)을 함께 켜면 동작이 두 번 실행될 수 있으니 하나만 켜세요.
- 루팅 없이 쓰려면 비루팅 대안 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)를 참고하세요.

</details>

<details>
<summary><b>자주 묻는 질문</b></summary>

- **빠른 설정 타일만 쓸 건데 Breeno를 꺼야 하나요?** 아니요. 타일과 홈 원탭 실행만 쓰면 Breeno를 그대로 두어도 됩니다. 길게 누르기를 쓸 때만 Breeno 비활성화와 로그 감시가 필요합니다.
- **글로벌롬에서도 되나요?** 기본 기능(타일 2종·홈 원탭 실행·su 호출·앱 내 업데이트)은 글로벌롬에서도 그대로 쓸 수 있습니다. 다만 권한 부여가 실패하면 개발자 옵션의 '권한 모니터링 사용 안 함'을 켜세요. 글로벌롬 ColorOS 16.0.7+에서는 'Disable system optimization'으로 바뀌고 영문 UI에서만 보일 수 있으니, 시스템 언어를 English로 바꿔 찾아 켜고('Turn on anyway') 되돌리세요.
- **제스처 옵션을 끄면 어떻게 되나요?** PadCTS가 호출 기록을 감지하지 못해 길게 누르기가 동작하지 않습니다. 제스처 옵션은 켜 두고 Breeno 앱만 비활성화하세요.
- **Breeno를 삭제해도 되나요?** 아니요. ‘비활성화’ 상태가 정상이며 삭제하지 마세요. 상태가 ‘없음’이 되면 위 복구 명령으로 되돌립니다.
- **전원을 껐다 켠 뒤 동작하지 않아요.** 임시 루팅이 풀린 것입니다. Shark-en으로 다시 루팅하고 KernelSU에서 PadCTS를 허용하면 앱 재설치 없이 바로 쓸 수 있습니다.
- **다른 서클 투 서치 앱과 같이 켜도 되나요?** OpdCTS 같은 다른 감시 앱을 함께 켜면 동작이 두 번 실행될 수 있으니 하나만 켜세요.
- **루팅 없이 쓰고 싶어요.** 비루팅 대안 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)를 참고하세요.

</details>

<details>
<summary><b>권한 및 보안</b></summary>

- 요청 권한은 정확히 **5개** — 선택형 Breeno 로그 감시용 3개(`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`)와 앱 내 업데이트용 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`). `READ_LOGS`·`WRITE_SECURE_SETTINGS`·외부 저장소·접근성 권한은 없습니다.
- `INTERNET`은 앱 업데이트 확인·다운로드에만 사용합니다. 가이드 링크는 외부 브라우저로 열고, 앱은 GitHub 최신 릴리스 JSON과 APK·SHA-256 파일만 내려받습니다.
- 업데이트 파일은 SHA-256 검증을 통과한 뒤에만 앱 전용 `cache/updates/`에 저장하고, 비공개 `UpdateProvider`가 `cache/updates/PadCTS-*.apk`만 읽기 전용으로 제공합니다.
- `su`만 사용하고 훅은 0개입니다. 원본 로그 텍스트는 어디에도 저장·전송하지 않으며 구조화된 이벤트 종류만 다룹니다.

</details>

<details>
<summary><b>문서 · 라이선스</b></summary>

- [상세 설치 가이드 (GUIDE-v1.0.md)](GUIDE-v1.0.md) · [함께 쓰는 소프트웨어 (THIRD_PARTY_NOTICES.md)](THIRD_PARTY_NOTICES.md)
- 라이선스: **GPL-3.0-only** ([LICENSE](LICENSE))
- 중국롬 OPD2515(ColorOS 17) 기준이며, 글로벌롬에서는 기본 기능만 확인된 상태입니다. 글로벌롬 ColorOS 16+에서 권한 부여가 실패하면 개발자 옵션의 'Disable system optimization'(권한 모니터링 사용 안 함, 영문 UI에서만 보일 수 있음)을 켜고 다시 실행하세요.

</details>

## 변경 이력

전체 변경 이력은 **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)** 에서 볼 수 있습니다. 버전별 상세 노트는 `docs/releases/`에 있습니다.

## 라이선스

**GPL-3.0-only** · [LICENSE](LICENSE) · 함께 쓰는 소프트웨어 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini, ColorOS는 각 소유자의 상표이며 이 프로젝트는 해당 회사와 관계가 없습니다.
