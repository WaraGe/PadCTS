# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

**OPPO Pad Mini · OPD2515 · ColorOS 17**　[최신 배포 APK](https://github.com/WaraGe/PadCTS/releases/latest) · [상세 설치 가이드(v1.0)](GUIDE-v1.0.md) · [변경 이력](CHANGELOG.md)

하단 바를 길게 누르면 **서클 투 서치**, 전원 버튼을 길게 누르면 **Gemini**를 실행합니다. 빠른 설정 타일로도 실행할 수 있어요.

## 시작하기

1. Shizuku를 실행하고 Shark-en에서 KernelSU로 임시 루팅한 뒤 PadCTS에 슈퍼유저 권한을 허용하세요.
2. 앱의 원클릭 설정으로 Google을 기본 어시스턴트로 지정하고 화면 읽기를 허용하세요. Breeno는 삭제하지 말고 비활성화하세요.
3. 시스템 탐색 → 제스처에서 **제스처 가이드 바를 길게 눌러 Breeno 활성화**를 켜세요.
4. PadCTS에서 알림을 허용하고 **Breeno 로그 감시**를 켜세요. 타일만 쓰면 감시는 필요 없어요.

## 감시가 끊길 때

ColorOS의 앱 배터리 설정에서 PadCTS의 백그라운드 활동과 자동 실행을 허용하세요. v1.1.0에서는 로그 연결이 끊기면 최대 5회 재시도합니다. 강제 종료 후에는 앱을 다시 열고, 완전 재부팅 후에는 임시 루팅과 감시를 다시 켜세요.

설정 변경 전 값은 `/data/adb/padcts/backup.env`에 저장됩니다. 되돌리려면 앱에서 순정 복구를 선택하세요.

## 화면 조작

v1.1.0에서는 아래로 스크롤하면 하단 메뉴가 숨고 위로 스크롤하면 다시 나타납니다. 설정에서 라이트와 다크 테마를 전환할 수 있어요.
