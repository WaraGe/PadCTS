# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

**OPPO Pad Mini · OPD2515 · ColorOS 17**　[최신 배포 APK](https://github.com/WaraGe/PadCTS/releases/latest) · [상세 설치 가이드](GUIDE-v1.0.md) · [변경 이력](CHANGELOG.md)

> **v1.2.4** · **감시 정지가 멈춘(동결) 루트 logcat을 살려두던 문제 수정** — `padcts.sh`의 `watch-stop`·`warm-stop`·`warm`(이전 헬퍼 교체)이 cmdline 검증을 통과한 watcher·warm pid를 기본 신호(SIGTERM)로 종료해, SIGSTOP으로 멈춘 작업(상태 `T`)이나 ColorOS Hans의 cgroup freezer에 멈춘 작업(`wchan` `do_freezer_trap`·`cgroup.events` `frozen 1`)이 신호를 처리할 수 없어 살아남았습니다. `watch-stop`이 `watch.pid`를 이미 지운 뒤라 그 루트 logcat은 찾을 수 없는 고아가 되어 앱의 파이프를 쥔 채 남았고 재연결이 새 감시를 그 옆에 띄웠습니다. 이제 검증된 watcher·warm pid는 `kill_hard`(SIGKILL — 멈춘·동결된 작업에도 즉시 전달)로 종료합니다. 서명키(`baebebd3…66fdff`)·권한 5개·훅 0개 유지.

> **v1.2.3** · **슬라이더 트랙 8 dp 두께 수정** — 플랫폼 SeekBar가 진행 드로어블에 손잡이 높이(26 dp)만 한 내용 영역 전체를 넘겨줘서, v1.2.1/v1.2.2의 커스텀 슬라이더 트랙이 "8 dp 둥근 트랙"이 아니라 26 dp 높이의 두툼한 두 색 알약(0~2% 채움 막대도 26 dp)으로 그려지던 문제를 고쳤습니다. 순수 Java `GlassSliderTrack` 기하로 트랙을 8 dp 두께·내용 영역 세로 가운데·반지름 4 dp·최소 채움 스텁 8 dp로 그립니다. 서명키(`baebebd3…66fdff`)·권한 5개·훅 0개 유지.

> **v1.2.2** · **팝업·다이얼로그 투명도 완전 제외 + 깔끔한 뉴트럴 화이트/다크 배경 + 배터리 최적화** — 업데이트 팝업·설치 권한·서명 불일치 등 모든 모달(`STYLE_DIALOG`)이 이제 `dock_glass_pct`·`card_glass_pct` 두 슬라이더에서 **완전히 제외**되어 라이트/다크 모두에서 항상 고대비 불투명 표면(fill alpha 255 + 고정 옅은 광택)입니다. v1.2.1의 색 그라데이션·라디얼 오브를 전부 지우고 라이트 `#F7F8FA→#F5F6F8` · 다크 `#101216→#0C0E12`의 순수 뉴트럴 배경으로 바꿨습니다. 선택 셀 테두리·선택 탭 알약·슬라이더 손잡이 오프셋·BACKGROUND 3버튼 그룹·LANGUAGE 자동 셀·푸터 여유를 6개 언어/라이트·다크로 전수 점검했고, 도크 블러를 dirty-only 캐시로 바꾸고 1초 재연결 카운트다운을 화면이 보일 때만 돌려 유휴 배터리 소모를 줄였습니다. 서명키·권한 5개·훅 0개 유지.

> **v1.2.1** · **긴급 수정** — 100% 투명도에서 카드·하단 도크가 회색 판처럼 뿌옇던 문제(유리 안쪽까지 칠해진 7겹 그림자 + 100%에서도 남던 틴트·sheen·도크 블러)를 고쳐 진짜 맑은 유리로 만들었습니다. 투명도 슬라이더를 **하단 바(독)**와 **카드** 2개로 완전히 분리(서로 영향 없음, 기본 카드 20%·하단 바 50%)하고, 라이트 모드 선택 버튼(`라이트`) 대비·커스텀 원형 슬라이더 손잡이·`XX%` 배지 잘림을 수정했습니다. 은은한 하늘·라벤더 앰비언트 배경 추가. 서명키·권한 5개·훅 0개 유지.

> **v1.2** · **백그라운드 설정 바로가기**(홈 BACKGROUND 카드: 배터리 최적화 제외·ColorOS 자동 시작·앱 정보, 권한 추가 없음) · **앱 실행 시 업데이트 팝업 + ON/OFF 토글**(기본 ON, 2분 중복 방지 쿨다운·24시간 [나중에] 스누즈 유지) · **고급 Liquid Glass + 투명도 0~100% 슬라이더**(실시간 반영·자동 저장, 다층 그림자·이중 림·상단 시안·하단 바운스) · 여백/타이포 정돈. 서명키는 같은 원래 키(`baebebd3…66fdff`), 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.

> **v1.1.8** · 좁은 창(멀티윈도우/분할화면 360~480 dp)에서 6개 언어 라벨이 잘리던 문제를 고쳤습니다: 5열 아이콘은 620 dp 미만에서 3열(3+2, 라벨 최대 2줄), 3열 언어 선택은 410 dp 미만에서 2열, STATUS 상태 pill은 600 dp 미만에서 라벨 아래로(라벨 최대 2줄), Liquid Glass 다이얼로그 버튼은 600 dp 미만에서 세로 배치(서명 불일치 다이얼로그는 항상 세로), 탭 라벨에는 ellipsize 안전장치를 더했습니다(현재는 모두 한 줄에 들어감). 서명키는 기존과 같은 원래 키(`baebebd3…66fdff`), 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.

> **v1.1.7** · 업데이트 다운로드·확인 결과가 메인 스레드에 전달되기 직전까지 슬롯을 유지하는 `SingleFlight` 핸드오버로, 백그라운드 작업이 끝난 직후 화면이 재생성돼도 새 화면이 결과를 이어받습니다(`UpdateCenter.deliver`/`startCheck`). 확인(`CHECK_NET`)과 다운로드(`NET`)가 각자의 단일 스레드 큐를 써서 확인이 다운로드 뒤에 막히지 않습니다. 서명키는 기존과 같은 원래 키(`baebebd3…66fdff`), 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.

> **v1.1.6** · APK 파일이 사라진 대기 업데이트의 `pending_apk`/`pending_sha` 환경설정을 정리하고(`AppUpdater.pendingState`), 업데이트 확인 중 화면이 재생성돼도 busy 행과 결과 대화상자를 새 화면이 이어받습니다(`UpdateCenter.adoptCheck`). 다운로드 작업 전체를 `catch (Throwable)`로 감싼 단일 `deliver()`로 묶어 in-flight가 영구히 남지 않게 했고, `.part`는 RuntimeException/Error에서도 지웁니다. 설치 화면은 패키지 가시성에 걸리는 `resolveActivity()` 게이트 대신 `startActivity()`를 바로 실행하고 `ActivityNotFoundException`만 처리합니다. 서명키는 기존 v1.1.5·v1.1.4·v1.1.3·v1.1.2·v1.1.1·v1.1·v1.0.0·v0.3.x와 같은 원래 키(`baebebd3…66fdff`)입니다.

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

1. Shizuku를 시작하고 Shark-en의 연결 요청을 허용합니다. Shark-en에서 `authorized`가 표시되는지 확인하세요.
2. **Root manager → KernelSU**를 선택하고 **One-click root**를 한 번 누릅니다. 로그에 `DONE`이 표시될 때까지 기다리세요.
3. KernelSU → **슈퍼유저**에서 PadCTS를 허용합니다.
4. PadCTS 홈에서 **다시 확인**을 누릅니다. ‘임시 루팅 (su)’ 항목이 연결되면 준비가 끝납니다.

PC로 여러 앱을 한 번에 설치하려면 [Windows 설치 명령과 단계별 안내](GUIDE-v1.0.md)를 참고하세요.

## Google 설정과 첫 실행

1. Google 앱이 설치되어 있고 사용 설정 상태인지 확인합니다.
2. PadCTS의 **SETUP**에서 **Google 기본 어시스턴트로 설정**과 **화면 읽기 켜기**를 차례로 누릅니다.
3. 홈에서 서클 투 서치와 Gemini를 각각 실행해 봅니다. 서클 투 서치가 열리면 화면의 글자나 이미지에 원을 그려 검색하세요.
4. 실행되지 않으면 홈의 상태 목록에서 Google 앱, 기본 어시스턴트, 화면 읽기 항목을 각각 눌러 다시 검사합니다.

### 빠른 설정 타일 추가

화면 위에서 내려 빠른 설정을 펼치고 **편집**을 누릅니다. **서클 투 서치 (CTS)**와 **제미나이**를 원하는 위치로 옮겨 저장하세요. 타일을 누르면 패널이 닫힌 뒤 선택한 기능이 열립니다. 여기까지만 사용하면 Breeno를 그대로 두어도 됩니다.

### 길게 누르기 설정

1. 태블릿 **설정 → 시스템 탐색 → 제스처**에서 **제스처 가이드 바를 길게 눌러 Breeno 활성화**를 켭니다.
2. PadCTS에서 **Breeno 비활성화**를 누릅니다. 제스처 설정은 켜 두고 Breeno 앱만 비활성화해야 PadCTS가 감지할 호출 기록이 남습니다.
3. PadCTS의 알림을 허용하고 **Breeno 로그 감시**를 켭니다. 감시 알림이 표시되는지 확인하세요.
4. 다른 앱을 열고 하단 바와 전원 버튼을 각각 길게 눌러 봅니다. 감시를 멈추려면 앱 또는 알림에서 **끄기**를 누르세요.

## 동작하지 않을 때

| 증상 | 확인할 내용 |
|---|---|
| 타일은 되는데 하단 바만 무반응 | 제스처 옵션이 켜져 있고 Breeno 상태가 ‘비활성화’인지 확인합니다. ‘없음’이면 아래 복구 절차를 따르세요. |
| 오래 잠근 뒤 감시가 멈춤 | ColorOS에서 PadCTS의 백그라운드 활동과 자동 실행을 허용하고, 설정 → 배터리의 앱 빠른 동결(App Quick Freeze)에서 빼세요(`com.oplus.athena` 비활성화는 RAM 확장·최근 앱 전체 닫기가 꺼질 수 있음). 앱을 다시 열어 감시 상태와 루트 권한을 확인하세요. |
| 전원을 껐다 켠 뒤 실행되지 않음 | 임시 루팅을 다시 활성화하고 KernelSU 권한을 확인한 뒤 감시를 켜세요. 앱을 재설치할 필요는 없습니다. |

**v1.1.8의 보완** · 좁은 창 예산은 순수 Java `NarrowLayout`에 모았습니다(`cardContentWidthDp`, `iconCellContentWidthDp`, `languageSelectedTextWidthDp`, `stackedCheckWordsWidthDp`, `dialogButtonTextBudgetDp`, `tabCellWidthDp`). 600 dp 넓은 화면 기준 5열 아이콘 셀은 라벨 폭이 93.6 dp로 태국어 "ไทเทเนียม"(96 dp)에 2.4 dp 모자라서 5열 기준을 620 dp로 잡았습니다. 아이콘 라벨은 2줄·`ellipsize=END`, STATUS 행은 라벨 2줄에 pill을 아래로, 언어 Auto 셀(태국어 "อัตโนมัติ (ภาษาของอุปกรณ์)" 294 dp)은 전체 폭 셀에서만 2줄을 허용합니다.

**v1.1.7의 보완** · `UpdateCenter.deliver()`/`startCheck()`는 이제 `SingleFlight`(`complete()` → 메인 스레드 `take()`)로 결과를 전달합니다. 이전처럼 백그라운드 완료 시점에 in-flight를 내려 버리면, 그 뒤 `MAIN.post()`가 실행되기 전에 재생성된 화면의 `adoptDownload()`/`adoptCheck()`가 거부되고 결과가 파괴된 화면으로 가 버립니다. 다운로드·확인이 같은 `NET` 큐를 공유해 확인이 다운로드 뒤에 대기하던 것도 `CHECK_NET` 분리로 없앴습니다.

**v1.1.6의 보완** · `UpdateCenter.pendingApk()`는 `cache/updates`의 APK가 사라졌거나 저장된 이름이 안전하지 않으면 이제 `pending_apk`·`pending_sha` 키를 모두 지웁니다(이전에는 이미 설치한 버전일 때만 지움). 수동 [업데이트 확인]/[업데이트 설치]가 진행 중일 때 화면이 재생성되면 `UpdateCenter`가 확인을 한 건만 유지하며 재생성된 화면이 `adoptCheck()`로 busy 행·가드를 복원하고 결과(대화상자·오류)를 이어받습니다(조용한 자동 확인은 `checkQuiet()`로 분리해 이어받지 않음). `AppUpdater.storeVerifiedApk()`는 `catch (RuntimeException | Error)`까지 넓혀 OOM·ROM 저장 래퍼 실패에서도 `.part`를 남기지 않고, `UpdateCenter.downloadAndVerify()`는 작업 전체를 `catch (Throwable)`로 감싸 정확히 한 번 `deliver()`합니다. `launchInstall()`은 Android 11+ 패키지 가시성 때문에 실제로 열 수 있는 설치 화면을 거부할 수 있던 `resolveActivity()` 게이트를 없애고 `startActivity()`를 직접 실행합니다.

**v1.1.5의 보완** · 업데이트 다운로드(`UpdateCenter.downloadAndVerify`)가 진행 중일 때 화면이 재생성되면(시스템 재생성·백그라운드 "활동 유지 안 함"·테마 전환) 이전 인스턴스의 콜백은 버려져 검증된 대기 APK가 다음 수동 새로고침까지 보이지 않았습니다. 이제 `UpdateCenter`가 진행 중 상태를 기억하고 `adoptDownload()`로 새 화면이 콜백을 이어받으며, `onCreate`가 "다운로드 중…" 행을 복원합니다. 테마 버튼(상단·테마 카드)은 업데이트 확인·다운로드 중에는 화면을 재생성하지 않습니다. 알림 권한이 꺼진 채 감시를 켜면(또는 앱 알림이 꺼져 있으면) 감시는 계속 실행되지만 상태 알림과 [끄기] 버튼이 보이지 않으므로, TRIGGERS 실행 콜아웃과 STATUS의 감시 행이 앱 안의 [Breeno 로그 감시 끄기] 버튼을 안내합니다(신규 문구 `watch_running_no_notif_body`·`sc_watch_on_no_notif_msg` 6개 언어). `AppUpdater.sanitizeProjection()`이 `UpdateProvider.query()`의 임의 projection에서 null·빈 열 이름을 걸러내고(null 이름의 `MatrixCursor` 크래시 방지) 알 수 없는 `_data` 등은 null 값으로 돌려줍니다. `logcat -T 1` 재생 줄과 중복 `POWER` 판정 조합(재생 POWER가 꼬리 창·디바운스 슬롯을 오염시키지 않음)을 단위 테스트로 고정했습니다.

**v1.1.4의 보완** · `LogLineMatcher.Gate`는 신선도 검사를 통과한 모든 `POWER` 줄(디바운스로 거절되는 중복 `onLongPress` 포함)에서 꼬리 시각을 갱신합니다. 이전에는 첫 줄만 갱신해 0.9~1.499초 뒤 중복 줄의 Breeno 꼬리가 1초 창 밖에서 HOME(서클 투 서치)으로 오발화했습니다. `padcts.sh status`·`watch-status`의 `is_watcher_runnable()`은 `/proc/<pid>/stat`(마지막 `)` 뒤 상태 문자)·`wchan`(`freez`)·`cgroup.events`(`frozen 1`)로 동결 감시를 `watcher=stopped`로 보고하며(Java `watchAliveScript`와 동일), `watch-stop`은 동결된 감시도 정리합니다. `AppUpdater.storeVerifiedApk`는 `.part` 기록·fsync → 원자적 rename → 옛 `PadCTS-*.apk`·`*.part` 정리 순으로 저장해 실패해도 이전 대기 APK를 지키고, GUIDE FAQ 9에 ColorOS App Quick Freeze(`com.oplus.athena`) 안내를 6개 언어로 넣었습니다.

**v1.1.3의 보완** · 새 버전을 이미 알고 있으면(팝업에서 [나중에]를 누른 뒤에도) 업데이트 카드에 **[업데이트 설치 (v…)]** 버튼이 상시 표시됩니다. 누르면 최신 릴리스를 다시 확인해 바로 다운로드·SHA-256 검증·설치 화면으로 이어 갑니다. 재연결 중 콜아웃의 남은 시간이 1초마다 줄어들고(이전에는 60초 백오프 동안 ‘약 60초’로 정지), 화면이 꺼져 재확인을 미룰 때도 새 마감을 알립니다. 침묵 스톨 확인은 `/proc/<pid>/stat`의 마지막 `)` 뒤에서 상태 문자를 읽고(공백·괄호가 있는 프로세스 이름에서 `cut -f3`가 필드를 잘못 읽던 문제 수정), cgroup 동결(`wchan do_freezer_trap` 또는 `cgroup.events frozen 1`)도 정지로 판정합니다. 서명 비교는 키 회전 lineage(설치된 앱 서명이 APK 서명 이력에 포함)를 받아들입니다.

**v1.1.2의 감시·업데이트 보완** · `logcat -T 1`이 세션 시작 때 되감아 주는 이전 로그 줄은 세션 출력 증명으로 세지 않습니다(5초 이내 실제 로그 줄만 인정). 화면이 켜져 있는데 45초 이상 침묵하면 `watch.pid`의 프로세스가 `T`(정지)·`Z`(좀비)가 아닌지 루트 확인을 돌려, 동결되거나 멈춘 감시 연결은 `finishLoop`로 끝내고 재연결합니다(살아 있으면 확인 간격을 45→90→180→300초로 늘림). 웜 헬퍼 시작 실패는 60초 뒤에만 재시도합니다. 인앱 업데이트는 API 403이면 `github.com/releases/latest` 리다이렉트 태그 폴백을 쓰고, `digest`와 `.sha256`이 모두 있으면 일치할 때만 설치하며, 설치 권한 설정을 다녀와도 액티비티가 재생성돼도 설치 화면을 이어서 엽니다.

**v1.1.1의 감시 복구** · 로그 연결이 예기치 않게 끊기면 1초→2초→4초→8초→16초→30초→60초 간격(이후 60초 반복)으로 **계속 다시 연결**합니다(기존 5회 후 포기 제거). 화면이 꺼져 있거나 잠겨 있으면 `su`를 새로 실행하지 않고 60초마다 확인만 하다가, 화면이 켜지거나 잠금이 풀리면 즉시 재연결합니다. 재연결 중에는 알림·TRIGGERS·STATUS가 ‘재연결 중’과 마지막 원인을 정직하게 보여 줍니다. 완전 재부팅 뒤 임시 루팅을 다시 켜고 앱을 열면 꺼 두지 않은 감시가 자동으로 이어집니다. 사용자가 직접 끈 감시는 자동으로 켜지지 않습니다.

<details>
<summary>Breeno가 ‘없음’으로 표시될 때 복구하기</summary>

PC에서 ADB 연결을 확인한 뒤 아래 명령을 순서대로 실행하세요. 첫 줄은 기기에 내장된 Breeno를 복원하고 두 번째 줄은 기본 사용자에서 비활성화합니다.

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

PadCTS에서 **다시 확인**을 누르고 제스처 옵션을 확인하세요.

</details>

## 원래 설정으로 돌아가기

먼저 로그 감시를 끄고 **순정 복구**를 선택하세요. 설정을 변경하기 전 값은 `/data/adb/padcts/backup.env`에 백업됩니다. 감시만 끄면 Google 기본 어시스턴트와 Breeno 설정은 그대로 남습니다.

## 화면과 업데이트

설정에서 테마(다크·라이트·**자동(시스템)**), **Liquid Glass 투명도(0~100% 슬라이더)**, 언어, 앱 아이콘을 바꿀 수 있습니다. 자동 테마는 태블릿의 다크 모드를 따라가고 시스템이 바뀌면 화면·도크·리퀴드 글래스 색상도 바로 따라 바뀝니다. 아이콘 5종 중 하나를 고르면 런처 아이콘과 함께 앱 상단 로고도 같은 디자인으로 즉시 바뀝니다. 하단 메뉴 뒤는 블러되고, 아래로 스크롤하면 숨고 위로 올리면 다시 나타납니다.

앱 내 업데이트는 앱을 열 때 새 버전을 확인해 **바로 팝업**으로 안내하며, `설정 → 앱 업데이트`의 **실행 시 업데이트 알림 팝업** 스위치(기본 ON)로 켜고 끌 수 있습니다. 끄면 `[업데이트 확인]` 버튼으로만 확인합니다. 서명키가 다른 업데이트(예: 새 키로 배포된 v1.0)는 설치 전에 ‘서명키가 달라 덮어쓸 수 없어요’라고 안내하고 앱 정보(제거) 화면을 엽니다. `[나중에]`는 같은 버전을 24시간만 미룹니다.

홈의 **BACKGROUND** 카드에서는 ColorOS가 Breeno 로그 감시를 끊지 않도록 배터리 최적화 제외 목록·자동 시작(백그라운드 활동 관리)·앱 상세 정보를 바로 열 수 있습니다(추가 권한 없음).

**설정 → 앱 업데이트 → 업데이트 확인**에서 새 정식 버전을 확인하세요. 위 다운로드 링크는 최신 정식 릴리스로 연결되며 개발 중인 기능은 배포 버전에 따라 다를 수 있습니다.
