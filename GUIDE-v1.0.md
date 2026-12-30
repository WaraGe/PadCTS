# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

<img src="docs/icon.png" width="108" align="right" alt="PadCTS 아이콘" style="border-radius:24px;">

OPPO Pad Mini (OPD2515 · ColorOS 17)에서 **임시 루팅(`su`)만으로 서클 투 서치(Circle to Search)와 제미나이를 실행하는** 경량 안드로이드 앱입니다.

- **Xposed · Vector · Zygisk · 런처 훅 전부 없음** — `system_server` 안에 들어가는 훅(Vector/Zygisk)은 이 태블릿에서 `oplus.fg` `DeadObjectException` 소프트 리부트 크래시를 일으켰습니다. PadCTS는 그 계열 코드를 완전히 배제했어요.
- **최소 권한 · 훅 0개** — 요청 권한은 정확히 5개: 선택형 Breeno 로그 감시용 3개(`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + 앱 내 업데이트용 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`). `READ_LOGS` · `WRITE_SECURE_SETTINGS` · 외부 저장소 · 접근성 권한은 없습니다. 루트는 오직 `su -c` 명령 실행에만 사용해요.
- **빠른 설정 타일 2종** — `서클 투 서치 (CTS)`, `제미나이`. 누르면 알림 패널이 접힌 뒤 실행됩니다.
- **원클릭 설정 & 순정 복구** — Google 기본 어시스턴트 지정, 화면 읽기(Assistant can see the screen), Breeno 비활성화/복원, HeyTap 앱스토어 보호 점검. 바꾸기 전 값은 `/data/adb/padcts/backup.env`에 자동 백업합니다.
- **선택형 Breeno 로그 감시 (기본 꺼짐)** — `su`로 `logcat -b system`을 읽어 하단 바 길게 누르기·전원 버튼 길게 누르기를 감지해 각각 CTS/제미나이를 실행합니다. **ADB `READ_LOGS` 재승인 불필요**, 알림에서 한 번에 끄기. 감시를 켜면 **상주(워밍업) 헬퍼**(`padcts.sh warm`, 단일 `app_process`)가 `IVoiceInteractionManagerService` 바인더를 미리 잡아 두어, 감지 순간 파이프 한 줄로 바로 호출합니다(감시 끄기·세대 교체 시 파이프 EOF + `warm.pid` 검증으로 고아 없이 종료).
- **최근 앱 숨기기 토글 (기본 꺼짐)** — `RECENTS` 카드에서 PadCTS 화면의 작업을 최근 앱(작업 전환) 목록에서 숨깁니다(`ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents`). 루트·훅 없이 이 화면의 작업에만 적용하고, 타일 트램폴린(`TriggerActivity`) 태스크는 건드리지 않습니다.
- **앱 아이콘 5종 선택 (v0.2.1)** — `ICON · 앱 아이콘` 카드의 미리보기 5종(**앰버**·**인디고**·**오로라**·**티타늄**·**바이올렛**) 중 하나를 누르면 `<activity-alias>` 5개를 `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)`으로 전환해 런처 아이콘을 바꿉니다. 선택한 별칭을 먼저 켜고 나머지 4개를 꺼서 아이콘이 사라지는 순간이 없고, 선택값은 `ui` SharedPreferences(`icon`)에 저장됩니다. 전환 중 `MainActivity` 작업(`taskId`)·타일·`TriggerActivity`·감시 서비스는 그대로 유지됩니다.
- **6개 언어 지원 (v0.2.2)** — 앱 UI 전체를 **한국어·English·中文·日本語·Русский·ไทย** 6개 언어로 제공합니다. `LANGUAGE · 언어` 카드에서 `자동 (기기 언어)` 또는 6개 언어를 각 언어명으로 골라 바로 바꿀 수 있고(`ui` SharedPreferences의 `lang` 키), 자동은 기기 로케일을 따르며 **미지원 언어는 English로 폴백**합니다(`zh-CN`/`zh-TW`는 모두 `zh`). 순수 Java `Lang.java`에 번역 테이블을 중앙화했고, 빠른 설정 타일 라벨(v0.2.3부터 앱 언어 반영)·알림·토스트까지 로컬라이즈됩니다. GitHub 문서도 5개 언어 번역을 추가했습니다.
- **Liquid Glass UI + 3탭 (v1.0.0)** — Morphe `2.8.0-dev.4` 스타일의 반투명 유리 표면(`LiquidGlassDrawable.java`: 상단→하단 sheen, 1dp 스펙큘러 그라데이션 테두리, 부드러운 외곽 그림자, 200ms 슬라이딩 선택 인디케이터, `onDraw` 무할당, API 28~35 안전 폴백)을 순수 Android API로 구현했습니다. 하단 **플로팅 캡슐 네비게이션 바**로 **홈(상태·실행) / 설정 / 가이드** 3탭을 나누고, 스크롤 하단에 캡슐 바 높이만큼 패딩을 확보했습니다.
- **감시 복구 · 하단 도크 블러/자동 숨김 (v1.1)** — Breeno 로그 감시가 예기치 않게 끊기면 1초→16초 간격으로 최대 5회 자동 재시도하고 화면을 켜면 대기 중인 재시도를 앞당깁니다. 하단 캡슐 바 뒤는 실제 블러(API 31+), 아래로 스크롤하면 숨고 위로 올리면 나타납니다. v1.1은 기존 `v1.0.0`·`v0.3.x`와 같은 원래 서명키로 서명했습니다.
- **긴급 수정: 100% 맑은 유리 · 투명도 슬라이더 2개 분리 · 라이트 모드 대비 (v1.2.1)** — 7겹 그림자·접촉 그림자가 유리 안쪽에 그려져 100% 투명도가 회색 판처럼 보이던 문제를 `clipOutPath` 바깥 클리핑으로 고쳤고, 100%에서는 카드·하단 바의 틴트·sheen·bounce·도크 블러가 모두 0이 되어 뒤 내용이 선명하게 비칩니다(테두리·내측 림·바깥 그림자만 유지). 설정 → LIQUID GLASS의 슬라이더를 **하단 바(독) 투명도**(캡슐·선택 알약·블러, 기본 50%)와 **카드 투명도**(카드, 기본 20%, 팝업 최대 50%)로 완전히 분리해 서로 영향을 주지 않으며, 드래그 중 해당 유리만 즉시 다시 그립니다. 라이트 모드의 `다크`/`라이트` 같은 비선택 선택 셀에 배경·테두리를 주고, 26dp 원형 손잡이·8dp 둥근 트랙·`XX%` 알약 배지로 슬라이더 UI를 다듬었으며, 하늘·라벤더빛 앰비언트 배경을 추가했습니다. 기존 `glass_pct` 100%는 하단 바에만 이전되고 카드는 읽기 좋은 기본값으로 시작합니다.
- **탭 바 경계 햅틱 수정 · AppUpdater 교차 패치 · 비교 안내 · 재구성 중 초안 보존 (v1.3.1)** — 크리스탈 탭 바가 같은 칸 안에서 드래그할 때도 경계 틱 햅틱을 울리던 `TabBarMotion.crossedBoundary` 버그를 floor가 바뀔 때만 울리도록 고쳤습니다. `AppUpdater`는 `isAllowedCheckUrl`이 이 저장소(`WaraGe/PadCTS`) 경로만 허용(점 세그먼트·비허용 문자·FORMAT·2048자 상한), `isAllowedTagLocation`이 protocol-relative `//evil`과 다른 저장소를 거부, 200 HTML 폴백은 `tagFromLatestPageBody`로 이 저장소 `/releases/tag/<유효 버전>`만 읽고, API 확인은 첫 홉까지 수동 5홉으로 검증합니다. 실제 호출 비교는 화면 프로브가 '확인 불가'에서도 재시도하고 실패/미확인 상태별 다음 확인 안내를 보여 주며, `onResume`에서 저장 기록을 다시 읽습니다. `render()` 중 포커스가 풀린 투명도 칸이 빈 칸 초안을 지우던 문제를 `rebuildingPage` 플래그로 막았습니다.
- **판정 연습 → 실제 호출 비교 · 업데이트 릴리스 노트/크기/대기 APK 메타 · 숫자 초안 보존 (v1.3.0)** — 판정 연습이 끝나면 수락된 하단 바·전원 판정 옆에 [이 판정으로 실제 호출해 보기](연습당 1회)가 생겨 실제 호출 뒤 포커스된 앱을 읽어 "입력 인식 → 호출 요청 → 화면 열림"을 진단 카드 한 화면에서 비교합니다(최근 1회 요약만 `ui` 프리퍼런스에 구조 값만 저장, 원본 로그·dumpsys 출력 미저장, 새 권한 0). 업데이트 카드에 `summarizeBody` 재사용 릴리스 노트 요약·최신 APK 크기(`MB` 표시, 십진 1,000,000 B = 1 MB)·대기 APK 버전/버전 코드/`minSdk`/크기를 표시합니다. 투명도 % 칸의 빈 칸·범위 밖 입력(예: 150)은 `onPause`·재생성·언어 전환 뒤에도 오류와 함께 복원되고 적용·저장되지 않으며, NumberPicker 내부 EditText가 포커스를 잃을 때 150을 100으로 조용히 바꾸던 경로를 막았습니다.
- **가로모드 정렬 · 큰 글꼴 줄바꿈 · 크리스탈 유리 알파 스케일링 · 업데이트 URL/리다이렉트 검증 · C.10 OTA 체크리스트 (v1.2.8)** — 페이지와 같은 960 dp 최대 폭·가운데 정렬 컨테이너로 상단 바를 맞춰 가로모드 왼쪽 정렬선을 통일하고(`NarrowLayout.contentLeftDp`), 아코디언 제목은 3줄·좁은 체크 행은 1.3× 초과에서 3줄·가로배치 언어/테마 셀은 2줄 줄바꿈으로 큰 글꼴에서도 잘리지 않게 했습니다. `?` 도움말 본문은 라이브 리전으로 두고 열 때 본문을 읽어 줍니다. `LiquidGlassDrawable.setAlpha()`가 반투명 알파를 덮어쓰던 버그를 `UiTokens.scaleAlpha` 배수 스케일로 고치고(그라데이션은 탭바 림/렌즈 4개만), `AppUpdater.isAllowedCheckUrl`·수동 리다이렉트 검증으로 API·폴백·`html_url`을 https GitHub 호스트로만 제한했습니다. `Diagnostics.tail(max ≤ 0)`·`summarizeBody` 원격 텍스트 정제·백슬래시 링크 거부를 추가하고, 홈 테스트 성공 시 "호출 요청 성공 ≠ 화면 열림" 안내와 GUIDE의 `OPD2515_17.0.2.300(CN01)`(C.10) OTA 재확인 체크리스트를 6개 언어로 넣었습니다. 상세는 [docs/releases/v1.2.8.md](docs/releases/v1.2.8.md).
- **상태 유지 · 큰 글꼴 히어로 자동 축소 · 경계 틱 햅틱 · 보안 변형 감사 (v1.2.7)** — `?` 도움말 열림 상태를 `help.<key>`에 저장해 회전·다크모드 전환·항목 재확인·언어 변경·재생성 뒤에도 그대로 복원하고, 순수 Java `ScrollAnchor`로 맨 위 섹션 인덱스+오프셋을 `onSaveInstanceState`에 저장해 화면 회전·행 높이 변화에도 보던 자리를 지킵니다. 34 sp 히어로는 `HeroFit`으로 시스템 글꼴 최대 1.3×(44.2 sp) 상한·28 sp 하한 안에서 자동 축소하며, TalkBack 순서(제목/펼치기 → `?` → 도움말 → 패널)를 명시하고 장식 뷰(구분선·스피너·로고)를 숨깁니다. v1.2.6 크리스탈 유리 탭바를 유지하며 드래그 경계 `CLOCK_TICK` 햅틱(45 ms 간격)과 선택 알약 알파 하한(라이트 0.10 / 다크 0.20)을 미세 조정했습니다. `Diagnostics` FORMAT 규칙·https 전용 안내 링크·GitHub 릴리스 호스트 전용 다운로드로 보안 변형 3곳을 닫았습니다. 상세는 [docs/releases/v1.2.7.md](docs/releases/v1.2.7.md).
- **전면 리디자인 + 전체 반투명 크리스탈 유리 (v1.2.6)** — Nothing OS · 애플 설정 스타일: 순수 `#FFFFFF`/`#000000` 배경 위 34 sp 상태 히어로(`정상 동작 중` / `확인 필요 N건` / `설정 필요`) + 1~2줄 요약 + 핵심 원탭 CTA 1개(`서클 투 서치 테스트`), 세부 상태·단계별 진단·동결 경고·FAQ·설정은 1 dp 구분선 행 + 접이식 아코디언(`자세히 보기`) / `?` 도움말로 수납(영문 오버라인·중첩 카드 제거, 기능 100% 유지). 하단 탭바의 불투명 반전 알약을 완전히 삭제하고 바깥 캡슐(라이트 흰빛 0.22~0.35 / 다크 0.08~0.14)과 선택 알약(라이트 잉크 0.09~0.14 / 다크 흰빛 0.18~0.26) 모두 선명한 반투명 크리스탈 유리(블러 0 %) + 1.5/1.25 dp 스펙큘러 림 + 상단 렌즈 하이라이트 + `1.07×` 확대·스프링 스냅·햅틱으로 통일했습니다. 공용 `RootRunner.failureDetail()` 진단 문자열 정제 누락도 수정했습니다. 상세는 [docs/releases/v1.2.6.md](docs/releases/v1.2.6.md).
- **UI/UX 개편 + 단계별 진단 (v1.2.5)** — 네이티브 `LiquidGlassTabBar`(드래그로 탭 이동·잡는 순간 1.07 확대·햅틱·탄성 스프링 스냅·바깥 28 dp − 패딩 4 dp = 안쪽 24 dp 동심원), 순수 `#FFFFFF`/`#000000` 단색 배경 위 낮은 알파 유리 + `1 dp` 헤어라인(배경·카드·다이얼로그 그라데이션 0%; 하단 캡슐 탭바만 12 dp 블러 제거·선명한 반투명 유리 + 아이폰 UIGlassEffect 스펙큘러 림/렌즈 하이라이트·반전 쨍한 선택 알약), `8/16/24 dp` 여백 스케일·48 dp 이상 터치 영역·버튼 사이 8 dp·왼쪽 시작선 통일·2 dp 라인 아이콘 1세트·강조색은 핵심 CTA 1곳만·SETTINGS 접이식 아코디언. 홈의 **진단(DIAGNOSIS)** 카드에서 타일과 하단 바 결과를 따로 답하면 읽기 전용 점검으로 우선순위별 원인(타일만 성공 → 제스처·Breeno 먼저, 둘 다 실패 → 공통 준비 항목 먼저)과 마지막 확인 시각을 정직하게 보여줍니다. Google 앱 동결(Frozen) 감지·제스처 바 숨김 주의·연속 테스트 2.5초 간격 안내 포함. 출처: `Kashifstar151/rn-liquid-glass-bottom-tabs`, `@leem0gi` 릴스 2개, `Andrea-lyz/ColorOS-Assistant-Restore`, `joeyandu/ColorGoogle`.
- **감시 정지가 멈춘(SIGSTOP·동결) 루트 logcat을 살려두던 문제 수정 (v1.2.4)** — `watch-stop`·`warm-stop`·`warm`이 검증된 watcher·warm pid를 기본 SIGTERM으로 종료해, 상태 `T`(SIGSTOP)나 cgroup freezer 동결(`do_freezer_trap`·`frozen 1`) 작업이 TERM을 처리하지 못한 채 `watch.pid`만 지워져 고아 루트 logcat으로 남던 문제를 `kill_hard`(SIGKILL)로 고쳤습니다.
- **슬라이더 트랙 8 dp 두께 수정 (v1.2.3)** — 플랫폼 SeekBar가 진행 드로어블에 26 dp(손잡이 높이)의 내용 영역 전체를 넘겨서 v1.2.1/v1.2.2의 커스텀 트랙이 8 dp가 아닌 손잡이만 한 26 dp 알약으로 그려지던 문제를 고쳤습니다. `GlassSliderTrack` 기하로 두께 8 dp·세로 가운데 정렬·반지름 4 dp·채움 스텁 8 dp를 그립니다.
- **팝업 투명도 완전 제외 · 깔끔한 뉴트럴 화이트/다크 배경 · UI 전수 점검 · 유휴 배터리 최적화 (v1.2.2)** — 업데이트 팝업·설치 권한 안내·서명 불일치 다이얼로그 등 모든 모달(`STYLE_DIALOG`)을 `dock_glass_pct`·`card_glass_pct` 두 슬라이더에서 완전히 제외하고 라이트/다크 모두에서 항상 고대비 불투명 표면(fill alpha 255 + 고정 옅은 광택 `DIALOG_GLOSS=0.30`)으로 고정했습니다(`DIALOG_PERCENT=0`, `previewTargets()`가 두 채널 모두 다이얼로그 false, `applyPercent()` 무시). v1.2.1의 색 그라데이션·라디얼 오브를 전부 제거해 라이트 `#F7F8FA→#F5F6F8`, 다크 `#101216→#0C0E12`의 순수 뉴트럴 2색 배경으로 바꿨습니다. 라이트/다크 × 6개 언어 × 360 dp~가로 전수 점검으로 선택 셀 비선택 테두리 대비(3.4:1)·선택 탭 알약 최소 채움 0.75·슬라이더 26 dp 손잡이 13 dp 오프셋·BACKGROUND 3버튼 세로 그룹·LANGUAGE 자동 셀 전체 폭·푸터–도크 여유 58 dp를 고쳤습니다. 도크 블러는 스냅샷 캐시 + dirty-only 재렌더(페이지 실제 드로우·애니메이션·변경 시에만, 100%·숨김 시 0), 1초 재연결 카운트다운은 화면이 보이고 실제 재연결 대기 중일 때만 돌며 텍스트가 바뀔 때만 갱신합니다.
- **좁은 창 6개 언어 레이아웃 (v1.1.8)** — 멀티윈도우/분할화면(360~480 dp)에서 5열 아이콘 라벨(태국어 "ไทเทเนียม" 96 dp, 러시아어 "Фиолетовый" 74 dp)·3열 언어 선택("English"/"Русский" 65 dp, 선택 배지 포함 87 dp)·STATUS 상태 pill(태국어 "กำลังเชื่อมต่อใหม่" 192 dp)·Liquid Glass 다이얼로그 버튼(러시아어 "Открыть настройки" 154 dp)·태국어 자동 언어 셀(294 dp)이 잘리거나 눌리던 문제를 고쳤습니다: 620 dp 미만 아이콘 3열(3+2, 라벨 최대 2줄), 410 dp 미만 언어 2열, 600 dp 미만 STATUS pill을 라벨 아래로(라벨 최대 2줄) 및 다이얼로그 버튼 세로 배치(서명 불일치 다이얼로그는 항상 세로), 탭 라벨 ellipsize 안전장치.
- **전달 직전 재생성 이어받기 · 확인/다운로드 큐 분리 (v1.1.7)** — `SingleFlight`로 다운로드·확인 결과가 메인 스레드에 전달되기 직전까지 콜백을 이어받을 수 있게 했고(그 창에서 재생성돼도 콜백 소실 없음), 업데이트 확인(`CHECK_NET`)과 다운로드(`NET`)가 각자의 단일 스레드 큐를 쓰도록 분리해 확인이 다운로드 뒤에 막히지 않습니다.
- **대기 APK 설정 정리 · 확인 중 재생성 이어받기 · 설치 인텐트 직접 실행 (v1.1.6)** — APK 파일이 사라진 대기 업데이트의 `pending_apk`/`pending_sha` 환경설정을 `AppUpdater.pendingState()` 판정으로 정리하고, 수동 업데이트 확인 중 화면이 재생성돼도 `UpdateCenter.adoptCheck()`로 busy 행·가드·결과를 이어받습니다. 다운로드 작업 전체를 `catch (Throwable)` + 단일 `deliver()`로 묶고 `storeVerifiedApk()`도 RuntimeException/Error에서 `.part`를 지웁니다. 설치 화면은 패키지 가시성에 걸리는 `resolveActivity()` 게이트 없이 `startActivity()`를 바로 실행하고 `ActivityNotFoundException`만 처리합니다.
- **업데이트 재생성 이어받기 · 알림 꺼짐 감시 정직 표시 · projection 위생 (v1.1.5)** — 업데이트 다운로드 중 화면이 재생성돼도 새 화면이 `UpdateCenter.adoptDownload()`로 완료 콜백을 이어받아 검증된 대기 APK와 설치 화면으로 바로 이어 가고, 테마 버튼은 업데이트 확인·다운로드 중에는 화면을 재생성하지 않습니다. 알림이 꺼진 채 감시를 켜면 TRIGGERS·STATUS가 상태 알림과 [끄기] 버튼이 보이지 않는다고 안내하고 앱 안 버튼을 가리킵니다. `UpdateProvider.query()`는 null·빈 열 이름을 걸러내고 `_data` 같은 알 수 없는 열은 null 값으로 돌려줍니다.
- **중복 전원 로그 꼬리 처리 · 동결 감시 정직 표시 · 원자적 업데이트 저장 (v1.1.4)** — 참고 앱(`OPD2515_CST`)과 같이, 디바운스로 거절된 중복 `onLongPress` 줄도 꼬리 시각을 갱신해 그 줄의 Breeno 꼬리가 1초 창 밖에서 HOME(서클 투 서치)으로 오발화하던 문제를 고쳤습니다. `padcts.sh status`/`watch-status`도 멈춘(`T`)·좀비(`Z`)·cgroup 동결(`do_freezer_trap`·`frozen 1`) 감시를 `watcher=stopped`로 정직하게 보고하며(Java `watchAliveScript`와 동일 규칙), 업데이트 APK는 `.part`에 다 쓴 뒤 원자적으로 바꾸고 옛 파일은 그다음에 지워 저장 공간 부족 등 실패 시에도 대기 APK를 잃지 않습니다. GUIDE FAQ에 ColorOS 앱 빠른 동결(App Quick Freeze · `com.oplus.athena`) 대처 한 줄을 추가했습니다.
- **상시 설치 버튼·실시간 카운트다운·생존 확인 강화 (v1.1.3)** — 새 버전을 이미 알고 있으면([나중에] 뒤에도) 업데이트 카드에 [업데이트 설치 (v…)] 버튼이 남아 한 번에 설치 화면까지 이어집니다. 재연결 중 남은 시간이 1초마다 줄어들고, 화면 꺼짐 재확인 때도 새 마감을 알립니다. 스톨 확인은 `/proc/<pid>/stat`의 마지막 `)` 뒤 상태 문자를 읽고(공백·괄호가 있는 프로세스 이름 필드 밀림 수정) cgroup 동결(`do_freezer_trap`·`cgroup.events frozen 1`)도 감지합니다. 서명 비교는 키 회전 lineage를 받아들입니다.
- **감시·업데이트 보완 (v1.1.2)** — `logcat -T 1`의 되감기 줄을 세션 출력 증명으로 세지 않고(5초 이내 실제 로그 줄만), 45초 이상 침묵하면 루트 생존 확인으로 동결·좀비 `logcat`을 감지해 `watch_reason_stalled`로 재연결합니다(살아 있는 조용한 감시는 확인 간격을 45→90→180→300초로 늘림). 웜 헬퍼 시작 실패는 60초 뒤에만 재시도합니다. 인앱 업데이트는 API 403이면 `github.com/releases/latest` 302 태그 폴백을 쓰고, `digest`와 `.sha256`이 모두 있으면 일치할 때만 설치합니다(서명 회전 대응 비교·`ClipData` 권한·설치 권한 왕복 상태 저장 포함).
- **브릿지 개편 · 아이콘 연동 · 자동 테마 (v1.1.1)** — 감시가 끊기면 1초→60초 백오프로 **포기하지 않고 계속 재연결**하고(화면이 꺼져 있으면 60초 재확인만, 화면 켜짐·잠금 해제 시 즉시 재연결), 재연결 상태를 알림·TRIGGERS·STATUS에 정직하게 표시합니다. 설정에서 고른 아이콘이 앱 상단 로고에도 적용되고, 테마에 **자동(시스템)**이 추가됐습니다. 앱 내 업데이트는 서명키가 다른 업데이트를 설치 전에 안내합니다.
- **앱 내 업데이트 (v1.0.0)** — 앱을 열면 하루 1회 GitHub 최신 릴리스를 조용히 확인하고, 새 버전이 있으면 Liquid Glass 팝업(`[나중에]` / `[업데이트]`)을 띄웁니다. APK와 SHA-256(API `digest` 또는 `.sha256` 자산)을 내려받아 **해시를 검증한 뒤에만** 앱 전용 `cache/updates/`에 저장하고, 설치 권한이 없으면 `설정 → 알 수 없는 앱 설치`로 안내한 뒤 허용되면 `ACTION_VIEW`로 설치 화면을 엽니다. 비공개 `UpdateProvider`가 `cache/updates/PadCTS-*.apk`만 읽기 전용으로 제공합니다.
- UI/UX는 Ember의 디자인 시스템(시맨틱 `op_*` 팔레트, **다크 기본 + 라이트 토글**, 둥근 카드 20dp, 상태 필, 콜아웃)을 계승했고, 아이콘은 PadFont와 쌍을 이루는 커스텀 아이콘(옵시디언 타일 + 앰버 끊긴 링 + 4각 별)에 4종 변형을 더했습니다.
- **인터랙티브 STATUS 체크리스트 (v0.2)** — STATUS 카드 상단에 `N/7 준비됨` 배지, 9개 항목(임시 루팅·알림 권한·Google 앱·기본 어시스턴트·화면 읽기·Breeno·HeyTap 앱스토어·Breeno 로그 감시·빠른 호출 `대기 중/꺼짐`)을 **탭하면 그 항목만 바로 재검사**(리플 + `확인 중…` + 결과 콜아웃). 부족한 항목은 고치는 방법으로 연결: 알림 권한은 탭 한 번으로 권한 요청 또는 앱 알림 설정(`ACTION_APP_NOTIFICATION_SETTINGS`) 이동, HeyTap 앱스토어는 앱 설정 열기, su 실패는 Shark-en/KernelSU 안내.
- **호출 소요 시간 + 경로 표시 (v0.2)** — 원탭 테스트·타일 결과 콜아웃과 마지막 실행 기록에 실제 호출 시간(ms)과 경로(`빠른 호출` / `기본 호출` / `폴백`)를 표시합니다(예: `제미나이 호출 완료 · 12ms (빠른 호출)`).

버전: **v1.3.23** (v1.3.23: 확인·다운로드 필터 pref 시작 시 1회 정리·이전(`isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`, `cleanUpdateFilterPrefs`) + HTTP 5xx·TLS 전용 라벨·다음 행동(`update_next_5xx`·`update_next_tls`·`update_dl_next_5xx`·`update_dl_next_tls`, `확인/다운로드 실패 상세 · HTTP 5xx`) + 400자 상세 분류(`classifyText`·`classifySource`, detail 우선) + 다이얼로그 상자 바닥값(`NarrowLayout.dialogBoxCapPx`, `GlassDialogBox`) + `[진단 공유]` 머리말 `effectiveFilter` 정합 + 교차 패치·심층 감사) · v1.3.22: 확인 기록 실패 분류 필터 칩(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패, `effectiveFilter`·`visibleCategoryFilters`) + 확인/다운로드 실패 분류 건수 요약(`categoryCountsLine`·`summaryCategoryLine`·`diagShareCheckLine`) + 지운 기록 1회 되돌리기(`undoClearCheckHistory`·`undoClearDownloadHistory`, `CHECK_HISTORY_LOCK`, `[되돌리기]` 확인 창) + 다운로드 기록 5건 접힘·`[자세히 보기]`(`COLLAPSED_VISIBLE_RECORDS = 5`) + `[기록 요약]` 필터 상태·실패 분류 줄(4인자 `summaryDialogBody`) + 설치 직전 호환성 아카이브 1회 읽기 공유(`InstallArchive`·`InstallArchiveCache`·`InstallCheck`) + 교차 패치·심층 감사) · v1.3.21: 대기 APK 메타 캐시(`AppUpdater.PendingMeta`·`PendingMetaCache`, `UpdateCenter.readPendingArchive` 한 번의 아카이브 읽기를 서명·메타 캐시가 공유) + 확인·다운로드 기록 한도 5/3 → 10건(`MAX_RECORDS = 10`, `MAX_RAW_CHARS = 16384`, drop-oldest 가드, 기존 5/3건 호환) + 최근 4초 구간 평균 남은 시간(`UpdateProgress.EtaWindow`, `nowElapsedMs` 멈춤 반영, `UpdateCenter.downloadEtaWindow`) + `[진단 공유]` 머리말 실패 분류별 건수·성공률 추세 줄(`DownloadHistory.categoryCountsLine`, `UpdateHistory.diagShareDownloadLine`, 5인자 `diagShareBody`) + 요약 다이얼로그 스크롤 상한(`NarrowLayout.dialogMaxHeightPx`/`dialogScrollMaxPx`, `CappedScrollView`·`GlassDialogBox`, 화면 높이 85 %·최소 72 dp) + 교차 패치·심층 감사) · v1.3.20: HTTP 5xx·그 밖의 실패 필터 추가(`DownloadHistory.FILTER_HTTP_5XX`·`FILTER_OTHER`, 9개 칩, 모든 실패가 한 분류에 속함) + `effectiveFilter` 패리티(성공 칩 0건·기록 0건이면 복원 필터 유지, 실패 분류만 `전체`) + 요약 다이얼로그 성공률 추세 줄(`DownloadHistory.trendLine`·`UpdateHistory.checkTrendLine`, `성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`) + `[기록 요약]` 확인·다운로드 기록 지우기 바로가기(중립 버튼 배열 `showGlassDialog`) + 대기 APK 서명 상태·지문 캐시(`AppUpdater.SignerCache`, `UpdateCenter.pendingSignerInfo`, 경로·크기·수정 시각 키) · v1.3.19: 실패 분류별 다운로드 필터 칩(`DownloadHistory.FILTER_*`·`failureClassOf`·`visibleFilters`·`effectiveFilter`, `전체 3 · 성공 1 · HTTP 403 1 · 시간 초과 1 · 체크섬 불일치 1 · 체크섬 파일 손상 1 · 저장 공간 부족 1`, 필터별 통계·건수, 사라진 분류는 `전체`) + 확인·다운로드 통합 요약 다이얼로그(`UpdateHistory.summaryDialogBody`·`checkStatsLine`, `[기록 요약]`, `[복사]`·`[공유]`) + 최근 실패만 `[다시 다운로드]`(`newestFailure`·`isNewestFailure`) + 대기 APK SHA-256 캐시(`AppUpdater.ShaMatchCache`, `UpdateCenter.pendingShaCache`, `pendingApk` SHA 검증) + 성공 상세 서명 키 줄(`DownloadHistory.signerLine`, 7인자 `detailMessage`) + 교차 패치·감사(기록 비우기 필터 `전체` 초기화, `sha256Hex`/`fileMatchesSha256`/`pendingSizeBytes`/`resolveApk` NOFOLLOW, 서명 조회 1회) · v1.3.18: 평균 속도 남은 시간(`UpdateProgress.etaSeconds`/`etaText`/`progressBody`, `UpdateCenter.downloadStartedNanos`, 재시도 중 생략) + `.sha256` 자산 자체 손상 원인 세분화(`AppUpdater.parseSha256Asset` `len65`/`name`/`two`/`empty`/`format` → `체크섬 파일 손상` 라벨·원인 줄·`update_sha_asset_failed`·`sha-asset:<원인>`) + 다운로드 기록 결과별 건수(`DownloadHistory.countsLine` `성공 1 · 취소 1 · 실패 1`, 12인자 `diagnostics` `다운로드 건수:`) + 기록 3건 이상 압축(`UpdateHistory.recordsCompressible`/`recordsSummary`/`recordsToggleLabel`/`recordsToggleA11y`, `update_records_open`, `[기록 펼치기]`/`[기록 접기]`) + `[파일 지우기]` 확인 창(`confirmDeletePendingApk`, 파일명·십진 크기·SHA-256 앞 12자) + 실패 상세 대기 파일 정리(4버튼 세로 열 `extraLabel2`)·본문 선택 복사 + 감사(빈 시각 TalkBack 문구, 대기 APK NOFOLLOW) · v1.3.17: 받아 둔 업데이트 파일 정리 + 다운로드 기록 상세 연동(`DownloadHistory.pendingSummary`·`detailOpenable`·`rowA11y`, `UpdateCenter.pendingSizeBytes`·`deletePendingApk`, 카드·성공 상세 `[파일 지우기]`) + 오류 라벨 명확화(`체크섬 불일치` vs `API 다이제스트 불일치`, `shaWant`/`shaGot` 앞 8자 요약, `update_digest_failed`) + chunked 진행을 `내려받는 중 0 B`부터 십진 KB/MB로 표시 + 교차 패치(`wholeElapsed` 정수 리터럴·빈 시각 줄 차단) + 감사 · v1.3.16: 다운로드 기록 성공률·평균 소요 한 줄(`DownloadHistory.statsLine`, `UpdateHistory.diagnostics` 11인자) + 실패 상세 `[복사]`·실패 줄 롱프레스 복사(`MainActivity.copyDownloadDetail`, `Views.detailRow` 5인자, `DownloadHistory.detailRowA11y`, 정직한 토스트) + 교차 패치·감사(`CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK`·`downloadWorker == Thread.currentThread()` finally 경합, 완료 직전 취소 굳음 방지, 공간 부족 제목 분류) · v1.3.15: 실패 다운로드 기록 줄 탭 상세 다이얼로그(`DownloadHistory.detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`, `Views.detailRow` 48 dp·TalkBack, `MainActivity.showDownloadHistoryDetail`/`startRedownload`/`checkThenDownload`) + `[다시 다운로드]` 바로가기(해시·오프라인·시간 초과·5xx/429/408·일반 실패, 세로 버튼 열) + 다운로드 소요 ms 단조 시계(`UpdateProgress.elapsedMs`·`DownloadHistory.Record#elapsedMs`·`"ms"` JSON·기록 줄/진단 표시) + 진행률 TalkBack polite 라이브 리전·10% / 1 MB 낭독 경계(`UpdateProgress.announceBucket`, `applyUpdateBusyText(boolean)`, 결과 콜아웃 라이브 리전) + 감사(단일 `finishedAt` 시각 일치, 손상 `ms` 0 처리, 라이브 리전, 15 sp 1.15× 예산) · v1.3.14: 가로 진행 막대(`UpdateProgress.barState` 결정적 0~100·총량 미정이면 흐르는 막대·취소/완료/실패 시 숨김, `Views.SliderTrack` 순수 단색 0% 그라데이션, `UpdateCenter.downloadProgressBarPercent`, `MainActivity.addUpdateProgressBar`/`applyUpdateProgressBar`) · 다운로드 기록 3건(`DownloadHistory` 신규·결과·시각·파일·사유·`download_history`, `다운로드 기록 (최근 3건)` + `[기록 비우기]` + 확인 다이얼로그, 진단 보고서 `다운로드 기록 (최근 3건):` 블록) · 사용자 UI 지시(아코디언 `?` 글자 → 24 dp 선형 원형 `ⓘ` `op_ic_info` 아이콘 `ImageButton` 48 dp·열림 시 `×` `op_ic_close` + `op_primary` + 단색 `op_primary_container` 원·TalkBack 설명 유지, 헤더 행 `header` 전체가 48 dp 클릭 대상·셰브론 비클릭) · 교차 패치(PadFont v1.3.11·PayCal v0.5.8 — `Authorization: Bearer ghp_…` 이중 마스킹 `Bearer ******` → `Bearer ***` 정규화·멱등, `DOWNLOAD.peek()` 메인 스레드 `Runnable` 안에서만) · 감사(`startUpdateDownload()` 비행 먼저 시작 후 렌더해 `[다운로드 취소]`·막대 즉시 표시, 늦은 취소(`DELIVERING`) 설치 미오픈(`UpdateProgress.cancelOutcome`/`CANCEL_TOO_LATE`·`update_download_cancel_late`), 늦은 진행/재시도 콜백 무시, 새 문자열 6개 360/600 dp 1.15× 예산·`ⓘ` 대비) · v1.3.13: 다운로드 진행률(%) 표시(`내려받는 중 45% · 626 KB / 1.39 MB`, 십진 `KB`/`MB`/`GB`/`TB`만, `Content-Length` 미제공 시 `내려받는 중 621 KB` 바이트만, `ProgressListener`·64 KB·퍼센트 스텝·마지막 바이트 스로틀, 재시도 시 `(0, -1)` 초기화, 진행 줄 `TextView`만 갱신) · 확인 기록 필터별 통계(`성공률 60% · 평균 5,005 ms`) + 진단 보고서 확장(`접힘 상태`·`마지막 다운로드 결과`, 10인자 `diagnostics`) · 교차 패치(PadFont v1.3.10·SmoothOS v0.5.2 — `AUTH_HEADER` `{1,}` 짧은 값 마스킹·빈 기록 렌더가 필터 pref를 지우지 않음) · 감사(취소 문구가 진행률/재렌더에 덮이던 경로 차단(`downloadCanceling`), 불변 `DownloadProgress` 스냅샷, `Content-Length` 없는 응답 마지막 바이트 게시, 진행 줄 1.15× 예산) · v1.3.12: 다운로드 재시도 3회(800/1,600 ms)·3분 예산·선언 `Content-Length` 64 MB 사전 거부·ENOSPC 즉시 중단·`short read` 재시도·`.part` 안전 정리(심볼릭 링크/디렉터리 미추적, `Error` 때도 미잔존)·`[다운로드 취소]`(`Thread.interrupt()`, 워커 finally 플래그 초기화)·`다시 시도 1/2` 표시 · `[진단 공유]` 제목(`PadCTS v1.3.12 진단`)·본문 머리말(`필터 선택: … · 요약: …`)·공유 앱 없음 `공유 앱이 없어 복사했습니다` · v1.3.11: 최근 성공률 한 줄(`최근 5건 중 성공 3건 (60%)`, 6개 언어) · 실패 줄 탭 상세 다이얼로그(토큰 마스킹된 실패 사유 전문 최대 400자·실패별 다음 행동, `Views.detailRow` 48 dp·TalkBack, 단일 `[닫기]` 글래스 다이얼로그) · 확인 기록 접이식(3건 이상 최근 1건 + `[자세히 보기]`/`[접기]`, `open.update_history`·`AccordionPrefs` 19번째) · `timeout` 기록에 `(16초 예산)` 표시(`UpdateCheck.TOTAL_MS`) · 교차 패치(PadFont v1.3.8·SmoothOS v0.5.0·PayCal v0.5.5 — 조용한 자동 확인이 수동 확인 콜백을 가로채지 않음, `execute()` 거부·`MAIN.post` 실패 시 `CHECK`/`DOWNLOAD` 슬롯 리셋) · 감사(`MAX_RAW_CHARS = 8192`로 5건 왕복 보장·토큰 마스킹 멱등성) · v1.3.10: 확인 기록 소요 시간(ms) 저장·표시(기록 줄 `성공 · 12-29 17:40 · 1,200 ms`·진단 보고서) + 필터 칩 건수 배지(`전체 5`·`성공 3`·`실패 2`, `UpdateHistory.count`/`chipLabel`) · 교차 패치(SmoothOS v0.4.8·PayCal v0.5.4·NextStop v0.1.29·PadRemote v0.1.26 — `UpdateCheck.TOTAL_MS = 16000` 총 예산·홉별 남은 예산 축소·`setConnectTimeout(0)` 무한 대기 차단·`hopTimeout` 오버플로 방지, `httpStatus` 단어 경계(`myhttp 500` 거부)·HTTP 우선 분류, `isHostOnlyOffline` 구분자-only 오분류 방지) · 감사(UpdateCenter pref 쓰기 가드·묵은 기록 뒤 [다음 행동] 누락 수정) · v1.3.9: 업데이트 확인 기록 최대 5건 확장 + 전체/성공/실패 필터 칩(0건이면 숨김·[기록 비우기] 시 전체 초기화·회전/테마 전환 유지, 360 dp 줄바꿈) + 업데이트 카드 [진단 복사]/[진단 공유](앱·마지막 확인·최신 버전·APK 크기·받아 둔 업데이트·서명 키 지문·확인 기록, 2,000자 상한, `ACTION_SEND` 새 권한 0개, 실패 시 클립보드 폴백 토스트) · 교차 패치(PadFont v1.3.7·PayCal v0.5.3·NextStop v0.1.28 — digest `sha256:`/64-hex 엄격 검증·`.sha256` 엄격 줄 파서·릴리스 JSON 엄격 타입·`MAX_DEPTH = 64` 확인·아코디언 `open.*`/`help.*` 고아/손상 pref 정리 `AccordionPrefs`·저장된 최신 버전 검증) · 감사(FlowLayout UNSPECIFIED 폭·RTL, 진단 보고서 값 정제) · v1.3.8: 최근 비교 요약 [공유](`cmp_hist_share_btn`, `ACTION_SEND text/plain`, 새 권한 0개, 공유 화면을 못 열면 클립보드 폴백 토스트) · 업데이트 확인 기록 실패별 한 줄 다음 행동 안내(오프라인·HTTP 403·시간 초과)와 실패 사유 개수 요약 한 줄(`UpdateHistory.summaryLine`) · 교차 패치(`startCheck` 실패 경로 prefs 쓰기 `RuntimeException` 가드·`fallbackRelease` 정규 태그 일치·`UpdateHistory.MAX_AT_MS` 시각 상한·마지막 확인 실패 뒤 묵은 "최신 버전" 표시 방지) · 감사(진단·트리거·아코디언 pref 타입 안전 읽기, `TriggerRunner` 콜백 보장, 공유 폴백 문구 정정) · v1.3.7: 최근 비교 5건 구조 요약 복사([요약 복사], 원본 로그·화면 문구 미포함, 성공/실패 토스트 구분) · [상태 다시 확인] 줄에 Google 앱 동결(`google_frozen`) 강조 표시(`⚠ Google 앱 동결 …`·경고 색·굵게) · 교차 패치(`releaseDownloadPath` 2세그먼트 자산 바인딩·`api.github.com` releases 한정, 업데이트 확인 기록 3줄 `UpdateHistory`·`[기록 비우기]` 확인 창·실패 사유 분류(`HTTP 403`·오프라인·시간 초과), 실제 302 서명 쿼리 통과) · 감사(`UpdateCenter` 전 경로 타입 안전 pref·오류 문구 정제·`MAX_TIME_MS` 시각 상한) · v1.3.6: `not_open`일 때 앱 빠른 동결 예외(배터리 최적화 설정) 바로 열기([배터리 최적화 설정 열기], 인텐트 예외 안전 처리) · 최근 비교 기록 항목을 눌러 그때의 사유 코드·입력 인식→호출 요청→화면 열림 단계별 판정 펼쳐 보기(원본 로그·화면 문구 미저장, 48 dp 터치·TalkBack 상태 설명) · [상태 다시 확인] 결과(준비 개수·요약)를 비교 요약 문장에 자동 반영·재생성 뒤에도 유지 · 교차 패치(`update_notes_version`/`update_sha_apk`로 버전·대기 APK가 바뀔 때 `update_notes_open`/`update_sha_open` 제거, `summarizeBody` 선형·`boundaryHapticDue` 시계 역행 가드 확인, 실제 302 943자 통과) · 감사 3건(비교/히스토리 기록 길이 상한으로 거대 pref 거절·타입 안전 pref 읽기·접근성) · v1.3.5: 비교 실패 사유별 1탭 바로가기([호출 설정 점검]→SETUP 펼침·스크롤, [상태 다시 확인], [잠시 후 다시 비교]) · 최근 비교 기록 5건 구조 히스토리(`practice_compare_history`) · 업데이트 카드·팝업 마감(자산 size 상한 검증·클립보드 null/예외 안전·`update_notes_open`/`update_sha_open` pref 위생) · SmoothOS v0.4.4 / PadGuard v0.2.9 / PadRemote v0.1.22 교차 패치(`Lang.f` 단일 패스·`Lang.row` O(1)·정확 자산 호스트·`releasePageUrl` 점 세그먼트 차단·`startCheck` 예외 기록·실제 302 943자 통과) · 감사 5건(패키지 왼쪽 경계·복사 토스트 정직성·빈 클립보드·자산 크기·토글 상태 누수) · v1.3.4: 비교 실패 사유 `not_open` 분리("안 열림"과 "확인 불가" 구분·6개 언어 라벨) · 업데이트 카드 마무리([주소 복사]·[공유]·릴리스 페이지 주소 줄·대기 APK SHA-256 접이식 토글 `update_sha_open`) · SmoothOS v0.4.3 교차 패치(`TabBarMotion.boundaryHapticDue` 시계 역행 가드·기하 헬퍼 4곳 비유한 가드·`summarizeBody` `#` 제거 선형화·`installedSignerFingerprint` 프로세스 캐시) · `pendingSha` 64-hex 검증 · 600dp 1.15× 버튼 2줄 배치 · v1.3.3: 호출이 실행되지 못한 쿨다운·잠금·화면 꺼짐 실패 뒤 [다시 비교] 재시도 · 두 프로브 모두 `no_focus`일 때 시도 횟수 캡션(10번째 필드) · `AppUpdater` `DOWNLOAD_URL_MAX = 2048`·실제 GitHub 302 `Location`(약 941자) 통과·정확 자산 호스트 allowlist · `LiquidGlassTabBar` 드래그 시작 이중 햅틱 방지(`wasDragging`)·무한대 방어 · `GlassOpacity.draftText` trim 후 4자 상한·`-0`/`-000` 거부 · 감사 3건(사전 거부 쿨다운 면제·`Lang.format` 단일 패스·확인 예외 시각 기록) · v1.3.2: 화면 열림 판정 `mCurrentFocus` 우선 규칙+가시 창·`:interactor` 보조 단서 결합+프로브 사유 코드 · 비교 실패 사유 코드(`cooldown`/`lock`/`permission` …) 9번째 필드 저장·사유 줄 표시 · 업데이트 카드 긴 릴리스 노트 접기/펼치기·서명 키 지문 요약(`baebebd3…66fdff`) · `AppUpdater` 다운로드 경로·`.sha256` `hasSafePath`/저장소 경로 제한·로컬 가짜 HTTP 서버 홉 차단 테스트 · v1.3.1: 탭 바 같은 칸 드래그 경계 햅틱 오작동 수정·`AppUpdater` 저장소 경로 제한/protocol-relative 차단/200 본문 태그 스캔/첫 홉 검증·릴리스 페이지 URL 제한·`formatBytes` 반올림 승격 · 연습→실제 호출 비교 프로브 UNKNOWN 재시도·상태별 다음 확인 안내(`cmp_tip_call`/`cmp_tip_screen`)·`onResume` 비교 기록 재읽기 · 페이지 재구성 중 빈 칸 초안 보존(`rebuildingPage`) · v1.3.0: 판정 연습 → 실제 호출 비교·업데이트 카드 요약·숫자 입력 초안 보존)

> 버전 규칙(v0.2부터): 뒷자리가 10을 넘으면 올림하고 끝 `.0`은 생략합니다. `v0.1.12`(versionCode 13) → `v0.2`(14) → `v0.2.1`(15) → `v0.2.2`(16) → `v0.2.3`(17) → `v0.2.4`(18) → `v0.2.5`(19) → `v0.2.6`(20) → `v0.2.7`(21) → `v0.2.8`(22) → `v0.2.9`(23) → `v0.2.10`(24) → **`v0.3`(25)** → **`v0.3.1`(26)** → **`v0.3.2`(27)** → **`v0.3.3`(28)** → **`v1.0.0`(29, 정식 출시)** → **`v1.1`(31, 서명키 복원)** → **`v1.1.1`(32, 브릿지 개편·자동 테마·인앱 아이콘)** → **`v1.1.2`(33, 403 폴백·침묵 스톨 감지·재시도 백오프)** → **`v1.1.3`(34, 상시 설치 버튼·실시간 카운트다운·watchAlive 필드 밀림 수정·cgroup 동결 감지)** → **`v1.1.4`(35, 중복 `onLongPress` 꼬리 오발화 수정·`padcts.sh` 동결 감시 정직 표시·업데이트 APK 원자적 저장·App Quick Freeze FAQ)** → **`v1.1.5`(36, 업데이트 다운로드 중 재생성 콜백 이어받기·알림 꺼짐 감시 정직 표시·`UpdateProvider` projection 위생·재생+중복 POWER 테스트)** → **`v1.1.6`(37, 대기 APK 설정 정리·확인 중 재생성 이어받기·비검사 예외 `.part` 정리·설치 인텐트 직접 실행)** → **`v1.1.7`(38, 전달 직전 재생성 경합 창 `SingleFlight`·확인/다운로드 큐 분리)** → **`v1.1.8`(39, 좁은 창 360~480 dp 6개 언어 레이아웃: 아이콘 3열·언어 2열·STATUS pill 아래 배치·다이얼로그 버튼 세로)**. → **`v1.2`(40, 백그라운드 설정 바로가기 · 실행 시 업데이트 팝업 ON/OFF · 고급 Liquid Glass 0~100% 투명도 슬라이더)** → **`v1.2.1`(41, 100% 맑은 유리 수정 · 하단 바/카드 투명도 분리 · 라이트 선택 버튼 대비 · 커스텀 슬라이더 · 앰비언트 배경)**. → **`v1.2.2`(42, 팝업 투명도 완전 제외 · 뉴트럴 화이트/다크 배경 · UI 디테일 전수 점검 · 도크 dirty-only·재연결 타이머 최적화)**. → **`v1.2.3`(43, 슬라이더 트랙 8 dp 두께 수정)**. → **`v1.2.4`(44, 멈춘·동결된 watcher·warm도 SIGKILL로 실제 종료)**. → **`v1.2.5`(45, UI/UX 개편: LiquidGlassTabBar·평평한 유리·순수 #FFFFFF/#000000 배경·8/16/24 여백·아코디언 설정 · 이슈 #1 단계별 진단 · Google 앱 동결 감지·2.5초 간격 · 엄격 파서·진단 정화)**. → **`v1.2.6`(46, 전면 리디자인·전체 반투명 크리스탈 유리 탭바·Nothing OS/애플 설정 스타일 히어로·구분선 아코디언·`?` 도움말·공용 실패 상세 정제)** → **`v1.2.7`(47, 상태 유지·큰 글꼴 히어로 자동 축소·TalkBack 순서·경계 틱 햅틱·보안 변형 감사)** → **`v1.2.8`(48, 가로모드 상단 바 960 dp 정렬·큰 글꼴 3줄/줄바꿈·`?` 도움말 라이브 리전·크리스탈 유리 `setAlpha` 알파 스케일·`html_url`/리다이렉트 검증·릴리스 노트 정제·C.10 OTA 체크리스트) → **`v1.2.9`(49, 판정 연습(읽기 전용)·릴리스 페이지 열기·설치 요약·숫자 입력 통일(피커·±1·키패드)·탭 바 교차 패치)* → **`v1.3.0`(50, 판정 연습→실제 호출 비교·업데이트 릴리스 노트/크기/대기 APK 메타·숫자 입력 초안 보존)* → **`v1.3.1`(51, 탭 바 경계 햅틱 수정·AppUpdater 저장소 경로/protocol-relative 차단·본문 태그 스캔·비교 안내 다듬기·재구성 중 초안 보존)**.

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
| 필요한 권한 | 5개 (감시 3 + 업데이트용 `INTERNET`·`REQUEST_INSTALL_PACKAGES`) · 훅 0개 | 다수 + 모듈 | 접근성·알림 등 |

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

## 실기기 필수 팁 (OPD2515 · ColorOS 17에서 확인)

> OPD2515 · ColorOS 17 실기기에서 **전원 버튼 길게 누르기(제미나이)** 와 **하단 바 길게 누르기(서클 투 서치)** 모두 성공 확인했습니다. 아래 두 가지를 먼저 확인하세요.

1. **Breeno(`com.heytap.speechassist`)가 "없음(삭제됨)"일 때 복구** — Breeno가 삭제되어 하단 바 감지가 안 되면 PC에서 아래 두 명령을 차례로 실행하세요. 먼저 시스템에 내장된 앱을 되살리고, 삭제하지 말고 비활성화만 합니다.

   ```sh
   adb shell cmd package install-existing com.heytap.speechassist
   adb shell pm disable-user --user 0 com.heytap.speechassist
   ```

2. **하단 바가 무반응이면 제스처 가이드 바 설정을 ON** — 태블릿 **설정 → 시스템 탐색 → 제스처 → "제스처 가이드 바를 길게 눌러 Breeno 활성화"** 를 켜야 해요. 이게 꺼져 있으면 Breeno가 비활성(`disabled-user`)이어도 로그가 찍히지 않아 하단 바가 무반응이에요.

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
- **Breeno가 꺼지는 건 정상이에요.** 하단 바 길게 누르기 감지 로그를 남기려면 Breeno를 비활성화해야 합니다. 삭제하지 말고 비활성화만 하세요. Breeno가 "없음(삭제됨)"이면 위 복구 명령으로 되살린 뒤 비활성화하세요.
- **하단 바가 무반응이면** 태블릿 **설정 → 시스템 탐색 → 제스처 → "제스처 가이드 바를 길게 눌러 Breeno 활성화"** 가 ON인지 확인하세요. 이게 꺼져 있으면 `disabled-user`여도 로그가 찍히지 않습니다.
- **완전 재부팅되면 루트와 로그 감시가 모두 꺼져요.** Shark-en으로 임시 루팅을 다시 잡고 PadCTS를 열어 Breeno 로그 감시를 다시 켜면 됩니다.
- **최근 앱에서 숨기기** — 설정 탭의 RECENTS 카드 토글을 켜세요. 이 화면 작업에만 적용되고 타일 동작은 그대로 유지돼요.
- **업데이트 설치가 막히면** 설정 탭 UPDATE 카드의 `[설정 열기]`로 PadCTS의 '알 수 없는 앱 설치'를 허용하세요. SHA-256이 일치하지 않으면 설치는 중단되고 파일은 저장되지 않습니다.
- **루팅 없이 쓰고 싶다면** 비루팅 대안 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)를 참고하세요.
- **다른 감시 앱(OpdCTS 등)과 동시에 켜면** 같은 동작이 두 번 실행될 수 있어요. 감시 앱은 하나만 켜세요.
- **감시·타일 실행은 화면이 켜져 있고 잠금이 해제된 상태에서만 동작해요.**
- **백그라운드에서 감시가 멈추면** 태블릿에서 PadCTS의 배터리 최적화·자동 실행을 확인하세요. 원클릭 스크립트는 ColorOS 시스템 전역 최적화 설정을 바꾸지 않습니다.
- **ColorOS 앱 빠른 동결(App Quick Freeze · `com.oplus.athena`)** — 백그라운드에서 감시가 자주 끊기면 설정 → 배터리에서 PadCTS의 앱 빠른 동결을 끄고 자동 실행·백그라운드 활동을 허용하세요. `com.oplus.athena`가 앱을 동결하는 기기라면 `adb shell pm disable-user --user 0 com.oplus.athena`로 끌 수 있지만, RAM 확장과 최근 앱 전체 닫기 기능이 함께 꺼질 수 있습니다(되돌리기: `adb shell pm enable com.oplus.athena`).

---

## 권한 · 보안

- **권한 5개만** 요청합니다: 감시용 3개(`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + 업데이트용 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`INTERNET` 권한은 앱 업데이트 확인·다운로드에만 씁니다.** GUIDE 링크는 지금처럼 `Intent.ACTION_VIEW`로 외부 브라우저를 열고, 앱은 GitHub 최신 릴리스 JSON과 APK·SHA-256 파일 외에는 아무것도 내려받지 않습니다. `READ_LOGS` · `WRITE_SECURE_SETTINGS` · 외부 저장소 · 접근성 권한도 없습니다.
- **업데이트 파일은 SHA-256을 검증한 뒤에만** 앱 전용 `cache/updates/`에 저장하고, 비공개 `UpdateProvider`(exported=false)가 `cache/updates/PadCTS-*.apk`만 읽기 전용으로 제공합니다. 설치 화면은 미허용 시 `설정 → 알 수 없는 앱 설치`로 안내하고, 허용되면 `ACTION_VIEW`로 엽니다.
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
- ✅ **OPD2515 · ColorOS 17 실기기 검증 완료** — 전원 버튼 길게 누르기(제미나이)와 하단 바 길게 누르기(서클 투 서치) 모두 성공 확인했습니다. 직접 호출(`showSessionFromSession`)과 로그 패턴은 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)가 OPD2515에서 관찰한 방식을 근거로 합니다.
- 실기기에서 확인된 필수 팁 2가지는 위 [실기기 필수 팁](#실기기-필수-팁-opd2515--coloros-17에서-확인)과 앱 안 GUIDE에 정리했습니다.

---

## 화면 구성

하단 **플로팅 Liquid Glass 캡슐 네비게이션 바**로 3탭을 옮겨 다닙니다(선택 인디케이터 200ms 슬라이드). 각 탭의 ScrollView 하단은 캡슐 바 높이만큼 패딩을 확보합니다.

| 탭 | 카드 | 내용 |
|---|---|---|
| 홈 | Header | `PadCTS` · 다크/라이트 테마 토글 · 상태 새로고침 |
| 홈 | STATUS · 지금 상태 | 상단 **`N/7 준비됨`** 배지 · 탭하면 항목별 즉시 재검사 + 결과 콜아웃 + 고치는 방법 안내 · 9개 항목(임시 루팅·알림 권한·Google 앱·기본 어시스턴트·화면 읽기·Breeno·HeyTap 앱스토어·Breeno 로그 감시·빠른 호출) |
| 홈 | TRIGGERS · 원탭 실행 | 서클 투 서치 테스트 · 제미나이 테스트(**ms·경로 콜아웃**) · 빠른 설정 타일 안내 · **Breeno 로그 감시 켜기/끄기** |
| 홈 | SETUP · 원클릭 설정 & 순정 복구 | Google 기본 어시스턴트 지정 · 화면 읽기 켜기/끄기 · Google 앱 사용 설정 · **Breeno 비활성화/다시 활성화** · 순정 복구 |
| 설정 | THEME · 테마 | 다크 / 라이트 선택(즉시 적용) |
| 설정 | LANGUAGE · 언어 | `자동 (기기 언어)` · 한국어 · English · 中文 · 日本語 · Русский · ไทย |
| 설정 | ICON · 앱 아이콘 | 미리보기 5종(앰버·인디고·오로라·티타늄·바이올렛) |
| 설정 | RECENTS · 최근 앱에서 숨기기 | 최근 앱 숨기기 토글(기본 꺼짐) |
| 설정 | UPDATE · 앱 업데이트 | `[업데이트 확인]` · 자동 하루 1회 · 마지막 확인 시각 · 새 버전 팝업(`[나중에]`/`[업데이트]`) · SHA-256 검증 · 설치 화면 열기 |
| 가이드 | GUIDE | 초보자 상세 설명서 · **실기기 필수 팁 2가지** · 링크 10개 · 6단계 · FAQ 8개 · PC(ADB) PowerShell/CMD 명령 + 복사 · 정직한 한계 |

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
# 1) 테스트: JVM (AppUpdater·LiquidGlass·6개 언어 포함) + padcts.sh + CI 도우미 + 스크립트 검사 + setup-unix flow (sh -n + 가짜 pm/settings/app_process/logcat 동작 테스트)
sh tests/run-tests.sh

# 2) APK 빌드 → padcts-unsigned.apk (헬퍼 dex를 빌드해 assets/padcts/trigger-helper.dex로 내장)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 서명 (키스토어는 저장소 밖에 보관)
apksigner sign --ks /workspace/padcts-keystore/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

### GitHub Actions (`ci/build.yml`)

`ci/build.yml`은 `.github/workflows/build.yml`로 복사해 쓰는 워크플로 사본입니다(GitHub 연결 앱 토큰에 `workflows` 권한이 없으면 GitHub 웹 UI에서 한 번 복사해 넣어 주세요).

- **test-and-build**: JVM/셸 테스트 → API 35 빌드 → 권한 최소성 검증(정확히 5개: 감시 3 + 업데이트 2) → (시크릿 있으면) 릴리스 서명 → 아티팩트 업로드
- **ui-smoke-test (Android Emulator)**: `reactivecircus/android-emulator-runner@v2` (API 34, `x86_64`, `google_apis`, `-no-window -no-audio -no-boot-anim -gpu swiftshader_indirect`)가 `script: bash ci/emulator-smoke.sh` 한 줄로 스모크 스크립트를 실행 → APK 설치 → 실행 직전 `logcat`/crash 버퍼 비움 → `MainActivity` 실행 → 5초 뒤 PID 생존 → 홈·설정·가이드 탭을 옮겨 다니며 `uiautomator` 덤프 병합해 카드 문구를 **한국어|English 쌍**으로 검증 → `ui-home.png`·`ui-scrolled.png` → **PadCTS(`dev.warage.padcts`) 패키지의** crash/FATAL만 실패로 판정 → 실패 시에도 `trap`으로 `logcat.txt`·`logcat-crash.txt`·`ui-fail.png` 수집 → 아티팩트 업로드

저장소 시크릿에 `PADCTS_KEYSTORE_BASE64`, `PADCTS_KEYSTORE_PASSWORD`, `PADCTS_KEY_ALIAS`, `PADCTS_KEY_PASSWORD`가 있으면 서명 APK까지 만듭니다(없으면 CI 스모크 테스트용 임시 키로 서명). **키스토어와 비밀번호는 절대 커밋하지 마세요.**

---

## 문제 해결

- **`su` 권한 필요** — Shark-en으로 임시 루팅 후 KernelSU 알림에서 PadCTS를 허용하세요. 앱을 다시 열면 상태가 새로고침됩니다.
- **타일을 눌러도 안 열림** — 화면 잠금을 해제한 상태인지, Google 앱이 사용 설정이고 기본 어시스턴트인지 STATUS에서 확인하세요. TRIGGERS의 테스트 버튼으로 각 단계 결과를 볼 수 있어요.
- **하단 바 감지가 안 됨** — Breeno가 **활성**이거나 **삭제**된 경우 실패 로그가 남지 않습니다. Breeno는 삭제하지 말고 비활성화하세요.
- **최근 앱 '모두 닫기' 직후 첫 호출이 비어 보임** — 참고 앱(OpdCTS)의 OPD2515 관찰에서 Google `:interactor`가 종료돼 첫 호출이 빈 화면일 수 있다고 기록되어 있습니다. 다시 누르면 정상 동작합니다.
- **다른 감시 앱과 함께 켜면 두 번 실행될 수 있음** — OpdCTS 등 다른 감시 앱의 감시/접근성 기능을 끄고 사용하세요.

---

## 변경점 (v1.3.23)

- 필터 pref 정리·이전: `UpdateHistory.isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`, `DownloadHistory.isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`, `PREF_FILTER`(`update_history_filter`·`download_history_filter`), `MAX_FILTER_CHARS = 16`, `MainActivity.cleanUpdateFilterPrefs()` — `onCreate`에서 한 번 실행해 손상·미지·길이 초과 값은 지우고, 앞뒤 공백이 붙은 유효 키(`" 5xx "`·`" http5xx "`)는 정확한 키로 이전합니다. 유효한 선택은 그대로 유지됩니다.
- HTTP 5xx·TLS 전용 라벨·다음 행동: `UpdateHistory.nextActionKey`(HTTP 5xx → `update_next_5xx`, TLS → `update_next_tls`), `DownloadHistory.nextAction`(HTTP 5xx → `update_dl_next_5xx`, TLS → `update_dl_next_tls`), `UpdateHistory.detailTitle`·`DownloadHistory.detailTitle`(5xx → `확인 실패 상세 · HTTP 5xx` / `다운로드 실패 상세 · HTTP 5xx`). 403·404·시간 초과·오프라인 문구는 그대로입니다.
- 400자 상세 분류: `UpdateHistory.classifyText`(`MAX_CLASSIFY_CHARS = 400`)·`classifySource` — `failureReasonKey`·`httpStatus`·`reasonLabel`(HTTP 코드)·`failureCategory(Record)`·`nextAction(Record)`·`detailTitle(Record)`·`summaryLine`이 120자 카드 라벨이 아니라 저장된 `detail`(최대 400자) 우선으로 분류합니다.
- 다이얼로그 상자 바닥값: `NarrowLayout.dialogBoxCapPx(measureCapPx, chromePx, scrollMaxPx)` = max(85 % 예산, 고정 크롬 + 스크롤 최대), `GlassDialogBox.onMeasure`가 `scroll.setMaxHeight(scrollMax)` 뒤 상자 상한을 `dialogBoxCapPx`로 넓힙니다 — `[기록 요약]`·다운로드 상세·설치 차단·업데이트 팝업 모두 같은 상자.
- `[진단 공유]` 머리말 정합: `shareUpdateDiagnostics`·`buildUpdateDiagnostics`가 `effectiveFilter`를 써서 사라진 분류 필터를 유령 선택으로 적지 않습니다.
- 감사: 분류 120자 클립 수정, `failureCategory`·`nextAction`·`detailTitle`의 detail 우선, `summaryLine`의 detail 우선·detail-only 기록 집계, 공유 유령 필터 수정, `dialogBoxCapPx` 통합.
- 버전/서명: `v1.3.23`(versionCode 73) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.23` · 권한 5개 · APK 1,435,876 bytes · 1,435.88 KB · 약 1.44 MB · SHA-256 `f3a4d30290dd743aa9f3863f87179f103ddcd7ce2c175c460674a97ca962716c`.

## 변경점 (v1.3.22)

- 확인 기록 실패 분류 필터 칩: `UpdateHistory.FILTER_HTTP_403`·`FILTER_HTTP_5XX`·`FILTER_TIMEOUT`·`FILTER_OFFLINE`·`FILTER_OTHER`, `failureCategory`(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패에 1:1), `visibleCategoryFilters`, `effectiveFilter`, `isHttp5xx`, `categoryCountsLine`, `summaryCategoryLine`, `diagShareCheckLine`. 카드에 기본 3칩 뒤로 기록이 있는 분류만 건수 배지와 함께 붙습니다.
- 기록 지우기 1회 되돌리기: `UpdateCenter.undoClearCheckHistory`·`undoClearDownloadHistory`, `CHECK_HISTORY_LOCK`(확인 워커 append·clear·undo 직렬화), `UpdateHistory.clearUndoTitle`/`clearUndoBody`/`undoDoneToast`, `DownloadHistory.clearUndoTitle`/`clearUndoBody`. 비운 직후 `[되돌리기]`/`[닫기]` 확인 창이 뜹니다.
- 다운로드 기록 10건 창 접기: `DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`·`collapsible`·`visibleRecords`·`toggleLabel`·`toggleA11y`, `update_dl_history_open`. 6건 이상이면 최신 5건 + `[자세히 보기]`/`[접기]`.
- `[기록 요약]` 4인자 `summaryDialogBody`: 각 기록의 `필터 선택: …` 상태 줄과 실패 분류 줄(`확인 실패 분류 · …`, `다운로드 실패 분류 · …`) 추가. `[진단 공유]` 머리말은 `확인 실패 분류: …` → `다운로드 실패 분류: …` 순서.
- 설치 호환성: `AppUpdater.InstallArchive`·`InstallArchiveCache`, `InstallCheck`, `UpdateCenter.pendingInstallArchive`, `MainActivity.installCompatibility` — 대기 APK 아카이브를 다시 읽지 않고 패키지 불일치·서명 불일치(v3 회전 계보 허용)·다운그레이드를 설치 전에 안내합니다.
- 감사: 정수 리터럴 시각만 허용(`wholeNumber`), 알 수 없는 결과 코드를 통계에서 제외, 0건 고아 칩 제거, `CHECK_HISTORY_LOCK` 경합 수정.
- 버전/서명: `v1.3.22`(versionCode 72) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.22` · 권한 5개 · APK 1,435,876 bytes · 1,435.88 KB · 약 1.44 MB · SHA-256 `52aa6980a253180ab4ca168019516ffc819c0e5754c5f81f53fc037868addb0c`.

## 변경점 (v1.3.21)

- 대기 APK 메타 캐시: `AppUpdater.PendingMeta`(minSdk·버전 코드·버전 이름·크기 정제)와 `AppUpdater.PendingMetaCache`(경로·크기·수정 시각 키, `matches`/`store`/`meta`/`clear`, `hits`/`misses`, 링크·디렉터리·0바이트 거부). `UpdateCenter.readPendingArchive`가 `getPackageArchiveInfo(..., GET_SIGNING_CERTIFICATES)` 한 번으로 서명 지문·일치 상태·메타를 함께 읽어 `pendingSignerInfo`와 `pendingMeta`가 나눠 씁니다. `pendingMetaCache`는 `PENDING_CLEAR`·손상 삭제·`deletePendingApk`·다운로드 성공 때 `pendingSignerCache`·`pendingShaCache`와 함께 비웁니다.
- 기록 한도 10건: `UpdateHistory.MAX_RECORDS = 10`·`DownloadHistory.MAX_RECORDS = 10`, `MAX_RAW_CHARS` 8192/4096 → 16384, `toJson` 한 곳 직렬화와 drop-oldest 가드(`while (json.length() > MAX_RAW_CHARS && all.size() > 1)`). 예전 5건/3건 JSON 그대로 호환.
- 최근 4초 창 남은 시간: `UpdateProgress.ETA_WINDOW_MS = 4,000`·`ETA_WINDOW_MAX_SAMPLES = 32`, `EtaWindow`(`reset`/`add`/`size`/`etaSeconds(total[, nowElapsedMs])`/`etaText`), `progressBody(done, total, EtaWindow[, nowElapsedMs])`. `UpdateCenter.downloadEtaWindow`가 시작·재시도·0 재시작 때 초기화, 진행마다 표본 추가, 현재 시도 경과 시간 전달. 멈춤 시간이 속도를 떨어뜨려 남은 시간이 늘어나고, 1시간 초과·진척 없음·1초 미만·chunked·완료는 생략.
- `[진단 공유]` 머리말: `DownloadHistory.categoryCountsLine`(HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패 건수, 실패 없으면 `실패 없음`), `UpdateHistory.diagShareDownloadLine`·5인자 `diagShareBody`가 둘째 줄에 `다운로드 실패 분류: … · 성공률 추세 · …`을 붙입니다. 새 문자열 `update_diag_dl_classes`·`update_dl_no_failures` 6개 언어.
- 요약 다이얼로그 스크롤 상한: `NarrowLayout.DIALOG_MAX_HEIGHT_PERCENT = 85`·`DIALOG_MIN_SCROLL_DP = 72`·`dialogMaxHeightPx`/`dialogScrollMaxPx`/`dialogVisibleScrollPx`, `MainActivity.CappedScrollView`·`GlassDialogBox`가 제목·버튼·패딩(스크롤 여백 포함) 먼저 잰 뒤 본문 스크롤 높이를 정합니다. 버튼 5개 이상 `[기록 요약]`이 짧은 화면·큰 글꼴에서도 버튼을 밀지 않습니다.
- 감사: ① `summaryLine` 10건 창 제한 ② `filter`·`count`·`toggleA11y`·`filterStateLine` 10건 제한 ③ `isNewestFailure` SHA 앞부분 비교 ④ `categoryCountsLine` 잘못된 항목만 있는 목록 `""` ⑤ `GlassDialogBox` chrome에 스크롤 여백 포함 ⑥ `noteDownloadRetry` 시계·창 초기화 ⑦ `progressBody`가 끝난·0바이트 전송에 남은 시간을 붙이지 않도록 생략.
- 버전/서명: `v1.3.21`(versionCode 71) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.21` · 권한 5개 · APK 1,427,684 bytes · 1,427.68 KB · 약 1.43 MB · SHA-256 `0ec39b4ab92f3a592f2261d822ab8cb0908c3983140df287762f64cd52082e4e`.

## 변경점 (v1.3.20)

- HTTP 5xx·그 밖의 실패 필터: `DownloadHistory.FILTER_HTTP_5XX`(`http5xx`)·`FILTER_OTHER`(`other`)·`FILTER_KEYS`(9개) — `failureClassOf`가 HTTP 500~599를 HTTP 5xx로, 나머지 분류 밖의 실패(오프라인·TLS·HTTP 403 아닌 4xx·알 수 없는 오류)를 그 밖의 실패로 보내 모든 실패가 정확히 한 칩에 속합니다. `filterLabel`·`filter`·`countFilter`·`chipLabel`·`visibleFilters`가 새 분류를 그대로 다룹니다.
- `effectiveFilter` 패리티(PadFont v1.3.17): 성공 칩은 0건이어도 선택을 유지하고, 기록이 0건이면 복원된 필터를 유지하며, 사라진 실패 분류만 `전체`로 돌아갑니다.
- 성공률 추세 줄(PayCal v0.6.4): `DownloadHistory.trendLine`(`성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`)·`UpdateHistory.checkTrendLine`(`확인 성공률 추세 · …`)을 `summaryDialogBody`가 통계 줄 바로 아래에 붙입니다. 기록 2건 미만이면 생략하고 방향 단어(상승·하락·유지)는 6개 언어로 번역합니다.
- `[기록 요약]` 지우기 바로가기: `showUpdateSummaryDialog`가 기록이 있는 쪽에만 `[확인 기록 지우기]`·`[다운로드 기록 지우기]`를 `[복사]`·`[공유]`와 같은 세로 버튼 열에 두고, 누르면 기존 건수 확인 창으로 이어집니다. `showGlassDialog`가 중립 버튼 배열(`String[] extraLabels`, `Runnable[] extraActions`)을 받는 오버로드를 갖습니다.
- 대기 APK 서명 상태·지문 캐시: `AppUpdater.SignerCache`(경로·크기·수정 시각 키, `hits`/`misses`, 링크·특수 파일 거부, 8…6 hex 모양 검증 `isShortFingerprint`), `UpdateCenter.pendingSignerInfo`가 캐시 미스에서 아카이브를 한 번만 읽어 지문과 일치 상태를 함께 돌려줍니다. 카드·다운로드 상세가 이 결과를 쓰고 `pendingShaCache`와 같은 시점에 캐시를 비웁니다.
- 버전/서명: `v1.3.20`(versionCode 70) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.20` · 권한 5개 · APK 1,423,588 bytes · 1,423.59 KB · 약 1.42 MB · SHA-256 `24846c669259a9cf4f6f9c6cc772476ac74b3d743e4ed299f4c41e0bec040040`.

## 변경점 (v1.3.19)

- 실패 분류 필터: `DownloadHistory.FILTER_ALL`/`FILTER_OK`/`FILTER_HTTP_403`/`FILTER_TIMEOUT`/`FILTER_CHECKSUM`/`FILTER_SHA_ASSET`/`FILTER_SPACE`, `failureClassOf`, `filter`/`countFilter`/`chipLabel`, `visibleFilters`(0건 분류 숨김·선택 칩 유지), `effectiveFilter`(사라진 분류는 `전체`), `filteredTitle`, `emptyFilterText`. 카드는 `Views.filterChip`으로 `전체 3 · 성공 1 · HTTP 403 1 · …` 칩을 그리고 선택 필터만으로 `statsLine`·`countsLine`을 다시 계산합니다.
- 기록 요약: `UpdateHistory.checkStatsLine`/`newestFailureLabel`/`summaryDialogBody`, `MainActivity.showUpdateSummaryDialog`/`shareSummaryText` — 확인·다운로드 기록의 성공률·평균 ms·건수·최신 실패 분류를 한 화면에 모아 `[복사]`·`[공유]`·`[닫기]`.
- 최근 실패만 `[다시 다운로드]`: `DownloadHistory.newestFailure`/`newestFailureLabel`/`isNewestFailure` — 지난 실패는 읽기 전용.
- 대기 APK SHA-256 캐시: `AppUpdater.ShaMatchCache`(경로·크기·수정 시각·기대 해시, `hits`/`misses`), `UpdateCenter.pendingShaCache`, `pendingApk` SHA 검증·손상 삭제, 성공·`PENDING_CLEAR`·삭제·불일치에 캐시 비움, `sha256Hex(File)`/`fileMatchesSha256`/`pendingSizeBytes`/`UpdateProvider.resolveApk` NOFOLLOW.
- 성공 상세 서명 키 줄: `DownloadHistory.signerLine`(8…6 hex 모양만)·7인자 `detailMessage`.
- 감사: 기록 비우기 시 `KEY_DOWNLOAD_HISTORY_FILTER`를 `FILTER_ALL`로 초기화, 사라진 분류 필터는 `전체`로 복귀, 카드의 대기 APK 서명 상태·지문을 `pendingSignerState`/`pendingSignerFp`로 1회만 조회.
- 버전/서명: `v1.3.19`(versionCode 69) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.19` · 권한 5개 · APK 1,419,492 bytes · 1,419.49 KB · 약 1.42 MB · SHA-256 `8af08e39670be33e1d236ffcdc284eda9f464da2fc6f6e3481c98ffe8d0c9c5d`.

## 변경점 (v1.3.18)

- 남은 시간: `UpdateProgress.etaSeconds(done, total, elapsedMs)`(평균 속도·올림 초·1초 미만/완료/크기 모름/1시간 초과 생략, `ETA_MIN_ELAPSED_MS` 1,000 ms·`ETA_MAX_SECONDS` 3,600), `etaText` `남은 시간 약 3초`, `progressBody` `45% · 626 KB / 1.39 MB · 남은 시간 약 3초`(chunked는 받은 크기만), `UpdateCenter.downloadStartedNanos`가 `resetDownloadProgress`·`noteDownloadProgress(done<=0)`에서 다시 시작하고 재시도 중에는 ETA 생략.
- 체크섬 파일 손상: `AppUpdater.parseSha256Asset`/`ShaAsset`(`len65`/`name`/`two`/`empty`/`format`), `SHA_ASSET = "sha-asset"`, `UpdateCenter` `update_sha_asset_failed` + `detail="sha-asset:<원인>"`(result `sha`), `UpdateHistory.failureReasonKey` `update_reason_sha_asset`(`체크섬 파일 손상`), `DownloadHistory.shaAssetCause`/`shaAssetSummaryLine`(`체크섬 파일 손상 · 원인: 65자 해시`), `nextAction` `update_dl_next_sha_asset`, `[다시 다운로드]` 가능.
- 다운로드 건수: `DownloadHistory.countsLine`(`성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1`), `UpdateHistory.diagnostics` 12인자(`다운로드 건수:` 줄), 카드 통계 줄 아래 캡션.
- 기록 압축: `UpdateHistory.recordsCompressible`/`recordsSummary`(`확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)`)/`recordsToggleLabel`/`recordsToggleA11y`, `MainActivity` `KEY_UPDATE_RECORDS_OPEN = "update_records_open"`, `[기록 펼치기]`/`[기록 접기]`, 진단 버튼은 압축 밖.
- 삭제 확인·실패 상세: `MainActivity.confirmDeletePendingApk`(대기 요약 + `지우면 [업데이트 설치]가 사라지고 다시 내려받아야 합니다.`), `showGlassDialog` 12인자(두 번째 보조 버튼 `extraLabel2`, 본문 선택 `setTextIsSelectable`), 실패 상세 대기 파일 `[파일 지우기]`(재시도 가능 시 4버튼 세로 열).
- 감사: 빈 시각 `detailA11y`/`detailRowA11y`/`rowA11y` 문구 수정, `UpdateCenter.pendingApk`/`pendingMeta`/`signerState`/`pendingSignerFingerprint`/`launchInstall` NOFOLLOW 가드, `wholeElapsed`·빈 시각 줄 가드 유지.
- 버전/서명: `v1.3.18`(versionCode 68) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.18` · 권한 5개 · APK 1,415,396 bytes · 1,415.40 KB · 약 1.42 MB · SHA-256 `51f8f8fdc4c25b499110e9da6a97a8d57d7d59ea7b5813dd17e3b74734d7bd05` · 테스트 JVM 2,417(+32, `thirtySeventhRound`) · 합계 2,705체크.

## 변경점 (v1.3.17)

- 받아 둔 업데이트 파일 정리: `DownloadHistory.pendingSummary`(파일명·십진 크기·SHA-256 앞 12자), `detailOpenable`·`rowA11y`, 5인자 `detailMessage`(성공 상세 + 대기 파일 블록), `UpdateCenter.pendingSizeBytes`·`deletePendingApk`(다운로드 중 거부·심볼릭 링크는 링크만·디렉터리 보존·pending prefs 정리·오래된 `PadCTS-*` 정리), `MainActivity.deletePendingApkNow`·카드 `[파일 지우기]`·성공 상세 `[복사]`/`[닫기]`/`[파일 지우기]` 3버튼.
- 오류 라벨: `UpdateHistory.failureReasonKey`/`reasonLabel`이 `체크섬 불일치`(`update_reason_checksum_mismatch`)와 `API 다이제스트 불일치`(`update_reason_digest_mismatch`)를 분리, `AppUpdater.Sha256MismatchException`·`DownloadResult#shaExpected/shaActual`, `DownloadHistory.Record#shaExpected/shaActual`(JSON `shaWant`/`shaGot`, 최대 16 hex)·`cleanSha`/`shaPrefix`/`shaSummaryLine`/`shaApiSummaryLine`, `update_digest_failed` 안내 분리.
- chunked 진행: `UpdateCenter.downloadProgressText`가 `Content-Length` 없을 때 `내려받는 중 0 B`부터 받은 크기를 십진 KB/MB로 표시(가짜 0% 없음), TalkBack 1 MB 버킷 유지.
- 교차 패치·감사: `DownloadHistory.wholeElapsed` 정수 리터럴 검증(`1e3` 거부), `DownloadHistory.line` 빈 시각 줄 차단, 빈 시각+소요 ms 깨진 줄·파일 해시 불일치 `failed` 기록·`digest-disagree` 문구 뭉침 수정, `ⓘ`/`×`·48 dp 헤더 행 유지.
- 라이브 검증(2026-12-30 00:01): 실제 GitHub 302 `Location` 945자 → 1,411,300 B를 264 ms에 내려받아 SHA 일치·재시도 0회·`intact=true`·`.part` 없음, 진행 23이벤트→TalkBack 버킷 11개, chunked 표시 `0 B`/`621 KB`/`1.41 MB`, 대기 요약 `받아 둔 업데이트 파일 · PadCTS-1.3.17.apk · 1.41 MB · SHA-256 02663184b663…`, 라벨 `체크섬 불일치`/`API 다이제스트 불일치`, 진단 보고서 432자.
- 동향(2026-12-29): `choksta/oppo-pad-mini-unlock-skill` `135c5f5`·`ByteJuno/OPPO-Pad-Mini-Root-Research` `ab70aca`·`JngVedere/Spectrum` `cfe6482` 변동 없음, `GuangYiDing/OPPO-Pad-Mini-macOS-Release` `02fefa3`(12-29)·여전히 `16.0.8.310` 다운그레이드 + 부트로더 언락 + KernelSU 3.3.0 전제, OPD2515 중국 최신 `OPD2515_17.0.2.300(CN01)` C.10 그대로, 훅 0개.
- 버전/서명: `v1.3.17`(versionCode 67) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.17` · 권한 5개 · APK 1,411,300 bytes · 1,411.30 KB · 약 1.41 MB · SHA-256 `02663184b6636ae59d1e5ccd256db20af7460a6650938bb47581cc9cda719132` · 테스트 JVM 2,385(+39, `thirtySixthRound`) · 합계 2,673체크.

## 변경점 (v1.3.16)

- 다운로드 통계: `DownloadHistory.statsLine`(최근 3건 성공률·평균 소요 ms, `최근 3건 중 성공 1건 (33%) · 평균 447 ms`, 소요 시간 없으면 rate-only), `UpdateHistory.diagnostics` 11인자(진단 보고서 `다운로드 통계:` 줄), `MainActivity.buildUpdateDiagnostics`·업데이트 카드 기록 제목 아래 캡션.
- 실패 상세 복사: `MainActivity.showDownloadHistoryDetail`(재시도 가능이면 `[다시 다운로드]`/`[복사]`/`[닫기]` 3버튼, 아니면 `[복사]`/`[닫기]`), `MainActivity.copyDownloadDetail`(빈 본문·클립보드 실패 정직 토스트), `Views.detailRow` 5인자 롱프레스, `DownloadHistory.detailRowA11y`(TalkBack 롱프레스 힌트), `DownloadHistory.detailTitle` 공간 부족 제목.
- 교차 패치·감사: `UpdateCenter` `CANCEL_LOCK`(`cancelDownload`/`cancelLocked`, `deliver`의 플래그 제거+`complete()`, `begin()`+초기화, 워커 시작), `DOWNLOAD_HISTORY_LOCK`(워커 append·`clearDownloadHistory`), 워커 `finally`는 `if (downloadWorker == self) downloadWorker = null;`만(오래된 워커 경합 수정).
- 라이브 검증(2026-12-29 23:29): 실제 GitHub 302 `Location` 943자 → 1,407,204 B를 252 ms에 내려받아 SHA 일치·재시도 0회·`intact=true`·`.part` 없음, 진행 23이벤트→TalkBack 버킷 11개, 다운로드 통계 `최근 3건 중 성공 1건 (33%) · 평균 189 ms`, 11인자 보고서 433자, `space` 제목 `다운로드 실패 상세 · 저장 공간 부족`, 복사 본문 139자 마스킹 유지.
- 버전/서명: `v1.3.16`(versionCode 66) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.16` · 권한 5개 · APK 1,407,204 bytes · 1,407.20 KB · 약 1.41 MB · SHA-256 `fb8d71f71ef9953502da1a2be53d37423754f9b7411a2aa24f085085b5504e4e` · 테스트 JVM 2,346(+29, `thirtyFifthRound`) · 합계 2,634체크.

## 변경점 (v1.3.15)

- 상세 다이얼로그: `DownloadHistory.isFailure`/`detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`(순수 Java, 마스킹된 전체 사유 최대 200자·소요 ms·시각·결과·다음 행동), `MainActivity.showDownloadHistoryDetail`(실패 행 `Views.detailRow` 48 dp·TalkBack, 재시도 가능 + 새 버전 알려짐이면 `[다시 다운로드]`+`[닫기]` 세로 열 `alwaysColumn`), `MainActivity.startRedownload`/`checkThenDownload`(`[업데이트 설치]`와 공유하는 재확인→다운로드 경로).
- 소요 시간: `UpdateProgress.elapsedMs(startNanos, endNanos)`(System.nanoTime 단조 시계, 0.5 ms 미만 1 ms, 상한 `DownloadHistory.MAX_ELAPSED_MS = 600,000`, 랩어라운드·음수 안전), `DownloadHistory.Record#elapsedMs`·`"ms"` JSON·6인자 `append`, 기록 줄/진단 보고서에 `성공 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk` 표시(기존 `update_last_dl_*` 문구 재사용).
- TalkBack: `UpdateProgress.announceBucket`(총량 있음 10% 0..10, 없음 1 MB 0..64), `UpdateCenter.downloadAnnounceBucket`, `MainActivity.applyUpdateBusyText(boolean force)`(화면 글자는 매 이벤트, `contentDescription`은 경계에서만; 재시도·취소는 force), 진행 줄·결과 콜아웃 polite 라이브 리전.
- 감사: 단일 `finishedAt`으로 last-download 키와 기록 시각 일치, 손상 `ms`(소수·문자열·불리언·범위 밖) 0 처리, 최악 3건 `MAX_RAW_CHARS = 4096` 왕복, `X-Api-Key: ab` → `X-Api-Key: ***` 마스킹, 새 문자열 9개×6개 언어 15 sp 1.15× 예산(버튼 1줄, 다음 행동 360 dp 4줄·520 dp 3줄).
- UI 유지: 원형 `ⓘ`/`×` 아이콘·48 dp 터치·아코디언 헤더 행 전체 탭·순수 `#FFFFFF`/`#000000` 배경·0% 그라데이션·0% 서리 블러 유지.
- 동향(2026-12-29): `choksta/oppo-pad-mini-unlock-skill` `135c5f5`·`ByteJuno/OPPO-Pad-Mini-Root-Research` `ab70aca`·`JngVedere/Spectrum` `cfe6482` 변동 없음, `GuangYiDing/OPPO-Pad-Mini-macOS-Release` `2cf10a0`(12-29)까지 진행·여전히 16.0.8.310 다운그레이드 + 부트로더 언락 + KernelSU 3.3.0 전제, OPD2515 중국 최신 `17.0.2.300(CN01)` C.10 그대로, 훅 0개.
- 버전/서명: `v1.3.15`(versionCode 65) · 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.15` · 권한 5개 · APK 1,403,108 bytes · 1,403.11 KB · 약 1.40 MB · SHA-256 `eb0f08fe190b4293705ebe4cd5100e17a76270cdab482816557d643e9b6de338` · 테스트 JVM 2,317(+37, `thirtyFourthRound`) · 합계 2,605체크.

## 변경점 (v1.3.14)

- 진행 막대: `UpdateProgress.barState`/`BAR_INDETERMINATE`/`BAR_HIDDEN`·`percent`, `UpdateCenter.downloadProgressBarPercent`, `MainActivity.updateProgressBar`/`addUpdateProgressBar`/`applyUpdateProgressBar`(기존 `Views.SliderTrack` 재사용·0% 그라데이션·TalkBack 제외), 취소/완료/실패 시 `GONE`.
- 다운로드 기록: `DownloadHistory`(순수 Java, `MAX_RECORDS = 3`, `MAX_RAW_CHARS = 4096`, `MAX_FILE_CHARS = 80`, `MAX_DETAIL_CHARS = 200`, `append`/`parse`/`line`), `UpdateCenter.KEY_DOWNLOAD_HISTORY`/`downloadHistory`/`clearDownloadHistory`(v1.3.13 단일 키 호환·함께 삭제), `UpdateHistory.diagnostics(…, List<String> downloadLines)`, `MainActivity.confirmClearDownloadHistory`, `Lang`(`update_dl_history_title`/`update_dl_history_clear_a11y`/`update_dl_history_clear_title`/`update_dl_history_clear_body`/`update_dl_history_cleared_toast`).
- 사용자 UI 지시: 아코디언 헤더의 `?` 글자 TextView 제거 → `ImageButton`(48 dp) + `op_ic_info`(24 dp 선형 원형 ⓘ) / 열림 시 `op_ic_close`(×) + `op_primary` + `op_primary_container` 단색 원(`helpToggleBackground`), TalkBack `contentDescription`·툴팁 유지. 헤더 행 `header`(48 dp, 클릭/포커스 가능, 리플·펼침/접힘 설명) 전체가 탭 대상, 셰브론 `setClickable(false)`·`setFocusable(false)`, 제목 자식 TalkBack 제외.
- 교차 패치(PadFont v1.3.11·PayCal v0.5.8): `UpdateHistory.AUTH_HEADER`/`BEARER` 이중 마스킹 정규화(`Bearer ******` → `Bearer ***`, 멱등) · `deliverRetry`/`deliverProgress`의 `DOWNLOAD.peek()`는 메인 스레드 `Runnable` 안에서만.
- 감사: `startUpdateDownload()` 비행 먼저 시작 → 렌더(`[다운로드 취소]`·막대 즉시 표시), `UpdateCenter.cancelDownload()` boolean·`isDelivering` false, `updateCancelRequested` + `UpdateProgress.cancelOutcome`/`CANCEL_TOO_LATE`로 늦은 취소 설치 미오픈·`update_download_cancel_late`, 늦은 진행/재시도 콜백 무시.
- 동향(2026-12-29): `choksta/oppo-pad-mini-unlock-skill` `135c5f5`·`ByteJuno/OPPO-Pad-Mini-Root-Research` `ab70aca`·`JngVedere/Spectrum` `cfe6482` 변동 없음, `OPD2515_CST` API 404, `GuangYiDing/OPPO-Pad-Mini-macOS-Release` `dfa089b`·`opd2515-ipados*` 새 활동은 16.0.8.310 다운그레이드+언락 전제, OPD2515 최신 `17.0.2.300(CN01)` C.10 · 현 `17.0.1.201(CN01)` 유지.

## 변경점 (v1.3.13)

- 진행률: `UpdateProgress`(`isDeterminate`/`percent`/`size`/`format`, 십진 `621 KB`·`1.39 MB`)·`AppUpdater.ProgressListener`/`shouldNotifyProgress`/`PROGRESS_MIN_STEP_BYTES = 65,536`·`downloadVerified(…, progress)`·`downloadWithRetries(…, progress, …)`·`downloadAttempt(…, progress)`, `UpdateCenter.downloadProgressText`/`noteDownloadProgress`/`noteDownloadRetry`/`resetDownloadProgress`/`deliverProgress`/`downloadCanceling`, `MainActivity.updateBusyView`/`applyUpdateBusyText`, `Lang`(`update_download_progress`/`update_download_retry_prefix`).
- 필터 통계·보고서: `UpdateHistory.filterStatsLine`/`collapseStateLine`/`lastDownloadLine`/`diagnostics(10인자)`, `UpdateCenter.lastDownload`/`LastDownload`/`KEY_LAST_DL_*`/`downloadResultCode`, `Lang`(`update_filter_stats`/`update_filter_stats_rate`/`update_collapse_*`/`update_last_dl_*`/`update_diag_last_download`/`update_diag_filter_stats`/`update_diag_collapse`).
- 교차 패치(PadFont v1.3.10·SmoothOS v0.5.2): `AUTH_HEADER` `{1,}` · 빈 기록 렌더가 필터 pref 삭제 안 함([기록 비우기]만 제거).
- 감사: `[다운로드 취소]` 취소 문구 유지(`downloadCanceling`·`cancelDownload()` 먼저), 불변 `DownloadProgress` 스냅샷, `Content-Length` 없는 응답의 마지막 바이트 게시, 360/600 dp 1.15× 진행 줄 예산.
- 동향(2026-12-29): `OPD2515_CST` `6df27c2`·`choksta/oppo-pad-mini-unlock-skill` `135c5f5`·`ByteJuno/OPPO-Pad-Mini-Root-Research` `ab70aca` 변동 없음, `JngVedere/Spectrum` `cfe6482`(12-29)만 활발하나 언락·다운그레이드 전제, OPD2515 최신 `17.0.2.300(CN01)` C.10 · 현 `17.0.1.201(CN01)` 유지.

## 변경점 (v1.3.12)

- 다운로드 재시도·취소·예산: `AppUpdater.DOWNLOAD_MAX_TRIES = 3`·`downloadRetryPauseMs`(800/1,600 ms)·`DOWNLOAD_TOTAL_MS = 180000`·`downloadVerified`/`downloadWithRetries`/`downloadAttempt`·`isSpaceFailure`/`isRetryableDownloadError`/`isInterruptError`·`parseContentLength`·`sha256Hex(File)`·`isIntactApk`·`MAX_APK_BYTES = 64 MB`, `UpdateCenter.cancelDownload`/`deliverRetry`, `MainActivity.downloadCallback`/`cancelUpdateDownload`, `Lang`(`update_download_retry`/`update_download_cancel_btn`/`update_download_canceling`/`update_download_canceled`/`update_download_space`).
- .part 안전 정리·감사: `.part`는 `CREATE_NEW`로 열고 심볼릭 링크·디렉터리는 따라가지 않으며 실패·`Error` 때도 남기지 않음. 정리 범위를 `PadCTS-*.apk`·`.apk.part`·`.apk.idsig`로 한정, pending prefs 쓰기 `RuntimeException` 가드, `MAX_APK_BYTES` 20 MB → 64 MB.
- 공유 템플릿(SmoothOS v0.5.1·PayCal v0.5.6·PadFont v1.3.9 교차 패치): `[진단 공유]` `EXTRA_SUBJECT` `PadCTS v1.3.12 진단`(`update_diag_subject`) + 본문 머리말(`update_diag_header`·`update_filter_state`·`UpdateHistory.filterStateLine`/`diagShareBody`) + 공유 앱 없음 `share_no_app_copied`(`공유 앱이 없어 복사했습니다`), 6개 언어.
- 동향(2026-12-29): `OPD2515_CST`·`oppo-pad-mini-unlock-skill` 변동 없음, `JngVedere/Spectrum`(12-29)·macOS/iPadOS 27 포트 활발하나 부트로더 언락·16.0.8.310 다운그레이드 전제, `17.0.2.300` 커널·ARB 미확인 → 현 `17.0.1.201(CN01)` 유지.

## 변경점 (v1.3.11)

- 성공률·실패 상세: `UpdateHistory.successRateLine`(`최근 {1}건 중 성공 {2}건 ({3}%)`, 6개 언어), `Record.detail`(JSON `"detail"`, 최대 400자)·`sanitizeDetail`·`maskTokens`(GitHub 토큰·`Authorization`/`X-Api-Key` 헤더·`Bearer`·URL `user:pass@`·비밀 쿼리 파라미터만 `***`, 멱등), `detailTitle`/`detailMessage`/`detailA11y`/`detailCloseLabel`, `Views.detailRow`, `MainActivity.showUpdateHistoryDetail`, 실패 줄 탭 상세 다이얼로그.
- 접이식·예산: `UpdateHistory.collapsible`(3건 이상)·`visibleRecords`·`toggleLabel`·`toggleA11y`, `open.update_history`(AccordionPrefs 등록), `timeoutBudgetLabel`(`시간 초과 (16초 예산)`·6개 언어 `update_reason_timeout_budget`).
- 교차 패치: 조용한 `checkQuiet`는 수동 확인 콜백을 가로채지 않음, `CHECK_NET.execute`/`NET.execute` 거부와 `MAIN.post` 실패 시 `CHECK.reset()`/`DOWNLOAD.reset()`으로 슬롯 해제.
- 감사: `MAX_RAW_CHARS = 8192`(최악 5건 왕복), 토큰 마스킹 멱등성 수정, 360/600 dp 1.15× 폭 예산·TalkBack.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` `2388dfb`·`coogle` v1.6.1·`OPD2515_CST` `6df27c2` 변동 없음(2026-12-29 재확인). OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며 `17.0.2.300` 커널·ARB 미확인 안내로 현 `17.0.1.201(CN01)` 유지.
- 자산: `PadCTS-1.3.11.apk` + `PadCTS-1.3.11.apk.sha256` · versionName `1.3.11` · versionCode `61`.
- 상세 릴리스 노트: [docs/releases/v1.3.11.md](docs/releases/v1.3.11.md).

## 변경점 (v1.3.10)

- 소요 시간·건수 배지: `UpdateHistory.Record.elapsedMs`(JSON `"ms"`, 정상 1..60,000만)·`cleanElapsed`/`elapsedText`/`count`/`chipLabel`, `UpdateCenter.startCheck`가 `System.nanoTime()`로 잰 확인 소요 ms를 기록, `UpdateHistory.line`과 `MainActivity.buildUpdateDiagnostics`가 기록 줄·진단 보고서에 표시. 필터 칩은 `전체 5`·`성공 3`·`실패 2`(6개 언어, TalkBack 선택 설명), 360 dp 1.15× 칩 폭 예산 확인.
- 교차 패치: `UpdateCheck`(TOTAL_MS 16000·`deadline`/`remainingMs`/`expired`/`hopTimeout`), `AppUpdater`가 확인 전체를 16초 마감 하나로 묶고 홉별 남은 예산·0이면 연결 전 `timeout`·`readText` 마감 확인, `UpdateHistory.httpStatus` 단어 경계·HTTP 우선 분류, `isHostOnlyOffline` GitHub 호스트 필수.
- 감사: `UpdateCenter` pref 쓰기 `RuntimeException` 가드, 마지막 확인 실패 뒤 기록 쓰기 실패 시에도 [다음 행동] 콜아웃 유지.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` `2388dfb`·`coogle` v1.6.1·`OPD2515_CST` `6df27c2` 변동 없음(2026-12-29 재확인). OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며 `17.0.2.300` 커널·ARB 미확인 안내로 현 `17.0.1.201(CN01)` 유지.
- 자산: `PadCTS-1.3.10.apk` + `PadCTS-1.3.10.apk.sha256` · versionName `1.3.10` · versionCode `60`.
- 상세 릴리스 노트: [docs/releases/v1.3.10.md](docs/releases/v1.3.10.md).

## 변경점 (v1.3.9)

- 확인 기록 확장·필터: `UpdateHistory.MAX_RECORDS = 5`, `FILTERS`(`all`/`success`/`failure`), `normalizeFilter`/`filterLabel`/`filter`/`emptyFilterText`. 업데이트 카드에 `Views.chipFlow` + `Views.filterChip` 칩(선택 `update_history_filter`를 ui pref에 저장해 회전·테마·언어 전환에도 유지, 기록 0건이면 칩 숨김과 pref 정리, `[기록 비우기]` 확인 시 전체로 초기화, 빈 필터 결과 안내).
- 진단 복사·공유: `UpdateHistory.diagnostics`/`cleanLine`/`clipReport`(각 값 200자·보고서 2,000자 상한, ANSI/제어/FORMAT 문자 제거, 5줄 상한) + `MainActivity.buildUpdateDiagnostics`/`copyUpdateDiagnostics`/`shareUpdateDiagnostics` + 카드의 전폭 버튼 열 `[진단 복사]`/`[진단 공유]`(`ACTION_SEND text/plain`, 새 권한 0개, 실패 시 클립보드 폴백 토스트, 복사 성공/실패 토스트 구분).
- 교차 패치: `AppUpdater.sha256Digest`(sha256: 또는 64-hex만 허용, sha512:/md5: 거부)를 `parseReleaseJson`과 `expectedSha`에 적용, `AppUpdater.parseSha256Text` 엄격 줄 파서(서로 다른 해시·박힌 해시·65-hex 줄 거부), `parseReleaseJson` 엄격 타입(tag_name 문자열+`isValidVersion`, name/body/html_url 문자열, prerelease/draft 실제 Boolean, assets 배열, 자산 name/url/digest 문자열·size ASCII 정수), `AccordionPrefs`(18개 아코디언 키 화이트리스트, `onCreate`의 `cleanOrphanAccordionPrefs`), `UpdateCenter.latestVersion` 저장 값 버전 검증.
- 감사: `Views.FlowLayout`의 UNSPECIFIED 폭 측정 0 되던 문제와 RTL 배치 수정, 진단 보고서 값 전부 정제.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` 17.0.1-reconnect.1·`coogle` v1.6.1·`OPD2515_CST` v0.6.0-beta2 변동 없음(2026-12-29 재확인). OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 자산: `PadCTS-1.3.9.apk` + `PadCTS-1.3.9.apk.sha256` · versionName `1.3.9` · versionCode `59`.
- 상세 릴리스 노트: [docs/releases/v1.3.9.md](docs/releases/v1.3.9.md).

## 변경점 (v1.3.8)

- 최근 비교 요약 [공유]: `Practice.historyExportText`의 같은 구조 요약(최신 5건, 2,000자 상한, 원본 로그·화면 문구 없음)을 `MainActivity.shareCompareHistorySummary`가 `Intent.ACTION_SEND`(`text/plain`, `Intent.createChooser`)로 보냅니다. 새 권한 0개, 기록 없음 `cmp_hist_share_empty`, 공유 화면 실패 시 클립보드 복사 + `share_unavailable_copied`/`share_unavailable_failed` 토스트. 릴리스 페이지 [공유] 폴백 토스트도 같은 문구로 정정.
- 확인 기록 실패별 다음 행동: `UpdateHistory.nextActionKey`/`nextAction` → 오프라인·HTTP 403·시간 초과에 한 줄 안내(`update_next_offline`/`update_next_http_403`/`update_next_timeout`), 카드에 경고 콜아웃(`update_next_title`).
- 실패 사유 개수 요약: `UpdateHistory.summaryLine` → `성공 {1} · 실패 {2}`(`update_hist_summary`) + 사유별 횟수(`HTTP 403 … ×1, 오프라인 ×1`) 한 줄.
- 교차 패치(NextStop v0.1.27 · PadRemote v0.1.25 · PayCal v0.5.2): `UpdateCenter.startCheck` 모든 prefs 쓰기 `RuntimeException` 가드(`CHECK.complete()` 보장·성공 경로 예외 시 `ok/release/newer` 초기화), `AppUpdater.canonicalReleaseTag`로 `fallbackRelease`가 다운로드 허용 규칙과 같은 정규 `v<버전>` 태그만 수용, `UpdateHistory.MAX_AT_MS`(= `MAX_TIME_MS`) 상한·`1e300` 거부, 마지막 확인 실패 시 묵은 최신 버전으로 "최신 버전입니다" 표시 방지(`cleanUpdateError`). 실제 GitHub 302 `Location` 통과 유지.
- 감사: `MainActivity` 진단·`notif.asked`·`last_trigger` prefs, `UpdateCenter.safe*Pref`/`MainActivity.safe*Pref`의 `getAll()` 스냅샷, `Views.sectionAccordion`(`prefBool`), `TriggerRunner` 워커(`last_trigger_ms` 방어적 읽기·`record()` 예외 가드), `WatcherService.isWanted`/`resumeAfterBootIfWanted` 타입 안전 읽기.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` 17.0.1-reconnect.1·`coogle` v1.6.1·`OPD2515_CST` v0.6.0-beta2 변동 없음(2026-12-29 재확인). OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 자산: `PadCTS-1.3.8.apk` + `PadCTS-1.3.8.apk.sha256` · versionName `1.3.8` · versionCode `58`.
- 상세 릴리스 노트: [docs/releases/v1.3.8.md](docs/releases/v1.3.8.md).

## 변경점 (v1.3.7)

- 최근 비교 5건 구조 요약 복사: `Practice.historyExportText`/`EXPORT_MAX_CHARS = 2000` — 제목(`cmp_export_title`) + 번호별 `historyLine` + `historyDetailLines`를 구조 `Compare` 값과 Lang 키만으로 조립(원본 로그·화면 문구·덤프 출력 없음), `MainActivity.copyCompareHistorySummary`가 `copyWithToast`로 성공(`cmp_hist_copied_toast`)·실패(`cmp_hist_copy_failed`) 토스트를 구분, 히스토리 아래 **[요약 복사]**(`cmp_hist_copy_btn`) 버튼.
- `[상태 다시 확인]` Google 앱 동결 강조: `StatusCheck.compareStatusFrozen`(su + `google_frozen=1`) → `compareStatusLine`이 `cmp_status_recheck_frozen`(⚠ Google 앱 동결 · …) 사용, `Views.emphasizeLastLine`이 본문 마지막 줄을 경고 색·굵게(Spannable) 표시.
- 교차 패치(SmoothOS v0.4.6 · PadRemote v0.1.24 · PadFont v1.3.5 · NextStop v0.1.26): `AppUpdater.releaseDownloadPath`로 github.com 릴리스 다운로드를 `<tag>/PadCTS-<ver>.apk[.sha256]` 두 세그먼트에 바인딩, `api.github.com` 다운로드는 이 저장소 `/releases` 경로만. 새 `UpdateHistory`(3줄·최대 3건·사유 120자·원본 4,096자)가 모든 확인 결과를 `check_history`에 기록하고 카드에 3줄(`update_history_title`·`update_hist_ok`/`update_hist_fail`)·**[기록 비우기]**(`update_history_clear_btn`, 건수 확인 창·토스트)를 표시. 실패 사유 분류: 오프라인·시간 초과·HTTP 403·기타 HTTP·TLS·응답 형식·요청 차단. 실제 GitHub 302 `Location`(~943자 서명 쿼리) 통과 유지.
- 감사: `UpdateCenter` 전 경로 `getAll()` `instanceof` 타입 안전 pref(`safeStringPref`/`safeBoolPref`/`safeLongPref`), 오류 문구 저장·표시 정제(`Diagnostics.clip(…, 220)`·`UpdateHistory.sanitizeError`), `Practice.Compare.decode` 시각 상한 `MAX_TIME_MS`(연도 3000)·`Practice.clock` 범위 밖 `--:--:--`, `UpdateHistory.parse`/`sanitizeError` 경계 검증, 새 버튼 360/600 dp 1.15× 예산.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` 17.0.1-reconnect.1·`coogle` v1.6.1·`OPD2515_CST` v0.6.0-beta2 변동 없음(2026-12-29 재확인). OPD2515 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며, 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 자산: `PadCTS-1.3.7.apk` + `PadCTS-1.3.7.apk.sha256` · versionName `1.3.7` · versionCode `57`.
- 상세 릴리스 노트: [docs/releases/v1.3.7.md](docs/releases/v1.3.7.md).

## 변경점 (v1.3.6)

- `not_open` 바로가기 세분화: 기존 [호출 설정 점검] 옆 **[배터리 최적화 설정 열기]**(`cmp_battery_btn`, `Practice.extraShortcutId`/`extraShortcutLabelKey`) — 시스템 `IGNORE_BATTERY_OPTIMIZATION_SETTINGS` 목록을 권한 추가 없이 열고, 인텐트 실패(`ActivityNotFoundException`·`SecurityException`·기타 `RuntimeException`) 시 앱 정보 화면·설명 토스트로 안전 폴백(`openCompareBatterySettings`).
- 최근 비교 기록 상세: `Practice.historyDetailLines` — 구조 `Compare` 값과 Lang 키만으로 입력 인식(시각·판정)·호출 요청(성공/실패·ms·경로)·화면 열림·저장된 사유 코드+사유·`no_focus` 시도 횟수를 조립. `Views.tapRow`(48 dp·포커스·리플·4줄·장식 chevron 숨김)로 5줄 항목을 눌러 펼치고 `a11y_expanded`/`a11y_collapsed` 상태 설명·polite 라이브 리전. 원본 로그·화면 문구 저장 없음 유지.
- `[상태 다시 확인]` 결과 자동 반영: `StatusCheck.compareStatusLine`(시각·`N/7 준비됨`·hero 요약) → `Practice.appendStatusLine`으로 비교 요약 문장에 추가. `practice_compare_status_at`/`practice_compare_status_key`로 현재 레코드에 묶어 저장하고 재생성 뒤 복원, 새 비교 시 제거.
- 교차 패치(PayCal v0.5.0 · NextStop v0.1.25 · PadRemote v0.1.23): `update_notes_version`·`update_sha_apk` 키로 버전/대기 APK가 바뀌면 열림 상태 제거(없으면 두 키 모두 정리), `summarizeBody` 선형·`boundaryHapticDue` `Long.MIN_VALUE`/역행 가드 확인, 실제 GitHub 302 `Location`(943자) 통과 유지.
- 감사: `Practice.MAX_ENCODED_LEN = 128`·`decodeHistory` 길이 상한으로 거대·손상 pref를 `split` 전에 거절, 업데이트 토글 pref를 `getAll()` `instanceof`로 타입 안전하게 읽기(`safeStringPref`/`safeBoolPref`/`safeLongPref`), 히스토리 펼침 인덱스 축소 시 보정·새 비교 시 초기화, 새 문자열 360 dp·1.15× 예산 확인.
- 동향: `ColorOS-Assistant-Restore` v1.0.8·`ColorGoogle` 17.0.1-reconnect.1·`coogle` v1.6.1·`OPD2515_CST` v0.6.0-beta2 변동 없음(2026-12-29 재확인). OPD2515 최신은 `OPD2515_17.0.2.300(CN01)`(C.10)이며, 커뮤니티는 17.0.2.300 커널·ARB와 임시 루팅 모듈 호환을 미확인으로 보므로 확인 전에는 업데이트하지 않도록 안내합니다(성욱님 기기 `17.0.1.201(CN01)` 유지).
- 자산: `PadCTS-1.3.6.apk` + `PadCTS-1.3.6.apk.sha256` · versionName `1.3.6` · versionCode `56`.
- 상세 릴리스 노트: [docs/releases/v1.3.6.md](docs/releases/v1.3.6.md).

## 변경점 (v1.3.5)

- 비교 실패 사유별 1탭 바로가기: `Practice.shortcutId`/`shortcutLabelKey` → `not_open`·`call`·`google`은 **[호출 설정 점검]**(`cmp_shortcut_setup`, SETUP 아코디언 펼침+`home.setup` 태그로 스크롤), `permission`·`probe`는 **[상태 다시 확인]**(`cmp_shortcut_status`), `cooldown`은 **[잠시 후 다시 비교]**(`cmp_shortcut_retry`, 2.5초 간격 끝까지 비활성), `lock`·`screen_off`는 **[다시 비교]**(`cmp_retry_btn`). 성공은 바로가기 없음.
- 최근 비교 기록: `Practice.HISTORY_MAX = 5`, `pushHistory`/`encodeHistory`/`decodeHistory`/`historyLine` — 구조 `Compare` 기록만 최신순 5건 `practice_compare_history`에 저장하고 카드에 `최근 비교 기록`으로 표시(원본 로그·화면 문구 미저장, `practice_compare` 하위 호환).
- 업데이트 카드·팝업 마감: `AppUpdater.isValidAssetSize`/`cleanAssetSize`(1…20,971,520 bytes만 허용), `Asset` 생성자·`UpdateCenter.latestApkSize` 정제, `copyToClipboard` null/빈/예외/ClipData null 안전 + 폴백 토스트 성공 확인 3곳, 새 버전 없으면 `update_notes_open`·대기 APK 없으면 `update_sha_open` 제거.
- 교차 패치(SmoothOS v0.4.4 · PadGuard v0.2.9 · PadRemote v0.1.22): 정확 자산 호스트 `objects.githubusercontent.com`·`release-assets.githubusercontent.com`, `DOWNLOAD_URL_MAX = 2048`, `releasePageUrl` `.`/`..`/`%2e%2e` 차단, `startCheck` 예외 시 실패 시각·`last_ok=false`, `Lang.f` 단일 패스·`Lang.row` LinkedHashMap O(1)·중복 키 0.
- 감사: `Practice.packageNamed` 왼쪽 패키지 경계(Google 패키지로 끝나는 다른 패키지·스푸핑 `:interactor` 거부), 복사 실패 토스트 정직성, 빈 클립보드 `true` 반환, 자산 크기 무검증, 토글 pref 누수.
- 동향: ColorOS 17 관련 4개 저장소 변동 없음(2026-12-29 재확인).
- 자산: `PadCTS-1.3.5.apk` + `PadCTS-1.3.5.apk.sha256` · versionName `1.3.5` · versionCode `55`.
- 상세 릴리스 노트: [docs/releases/v1.3.5.md](docs/releases/v1.3.5.md).

## 변경점 (v1.3.4)

- 비교 실패 사유 분리: `Practice.FAIL_NOT_OPEN`("not_open") — `SCREEN_NOT_OPENED`(다른 앱 포커스)는 "사유: Google 화면이 열리지 않음"(`cmp_fail_not_open`), `SCREEN_UNKNOWN`만 `probe`("화면 포커스 확인 불가"), dumpsys 권한 거부는 `permission` 우선. `not_open`은 [다시 비교] 대상 아님. 10필드 기록 `|not_open|0` 왕복·8/9필드 호환.
- 업데이트 카드 마무리(PayCal v0.4.8 교차 패치): `[릴리스 페이지 열기]` 옆 **[주소 복사]**·**[공유]**(`ACTION_SEND` 선택 창), 둘 다 `isAllowedReleasePageUrl` 재검증. 600 dp에서 `[릴리스 페이지 열기]`는 단독 줄, `[주소 복사]`·`[공유]`는 2-up 줄(글자 폭 약 216 dp). `릴리스 페이지: <주소>` 줄. 대기 APK의 64자 SHA-256은 기본 짧은 형식, **[SHA-256 전문 보기]/[SHA-256 접기]**(`update_sha_open`)로 펼침.
- 교차 패치(SmoothOS v0.4.3): `TabBarMotion.boundaryHapticDue`(45 ms 스로틀·`now < last` 선검사로 오버플로 차단)와 `slotWidth`·`slotCenter`·`indicatorLeft`·`indicatorWidth` 비유한 가드, `AppUpdater.summarizeBody` `#` 제거 선형화, `UpdateCenter.installedSignerFingerprint` 프로세스 캐시(성공 값만).
- 감사: `UpdateCenter.pendingSha` 64-hex 검증·소문자 정규화, 버튼 3-up 잘림 위험 제거.
- 동향: ColorOS 17 관련 4개 저장소 변동 없음(2026-12-29 재확인).
- 자산: `PadCTS-1.3.4.apk` + `PadCTS-1.3.4.apk.sha256` · versionName `1.3.4` · versionCode `54`.
- 상세 릴리스 노트: [docs/releases/v1.3.4.md](docs/releases/v1.3.4.md).

## 변경점 (v1.3.3)

- 비교 다시 해보기: `Practice.retryableFailCode`/`canRetryCompare` — `cooldown`·`lock`·`screen_off` 실패(호출 미실행)면 같은 연습에서 [다시 비교](`cmp_retry_btn`/`cmp_retry_caption`) 허용, 성공·`probe`·`permission`·`google`·`call`은 1회 유지.
- 두 프로브 모두 `no_focus`: `Practice.Compare` 10번째 필드 `probeNoFocus`(0~2) + `cmp_probe_tries` 시도 횟수 캡션(polite 라이브 리전), 8·9필드 기록 하위 호환.
- `AppUpdater`: `DOWNLOAD_URL_MAX = 2048` 상수화(실제 GitHub 302 `Location` 약 941자 서명 쿼리 통과·2048/2049 경계 테스트), `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치만 허용.
- `LiquidGlassTabBar`/`TabBarMotion`: 드래그 시작 첫 MOVE 경계 틱 생략(`wasDragging`), NaN·무한대 fail-closed, 같은 칸 무진동·45 ms 스로틀·다중 터치·바 밖 떼기 유지.
- `GlassOpacity`: `draftText` 공백 trim 후 4자 상한·`-0`/`-000`/`+5` 거부, 초안 복원은 `TextWatcher` 부착 전에 `setText`(콜백 미호출).
- 감사: 사전 거부 실패는 2.5초 쿨다운을 시작하지 않음(`Practice.startsCooldown`), `Lang.format` 단일 패스 치환, `UpdateCenter.startCheck` 예외 시 실패 시각·사유 기록.
- 동향: ColorOS 17 관련 4개 저장소 변동 없음(2026-12-29 재확인).
- 자산: `PadCTS-1.3.3.apk` + `PadCTS-1.3.3.apk.sha256` · versionName `1.3.3` · versionCode `53`.
- 상세 릴리스 노트: [docs/releases/v1.3.3.md](docs/releases/v1.3.3.md).

## 변경점 (v1.3.2)

- 화면 열림 판정: `Practice.screenProbe`가 `mCurrentFocus` → `mFocusedApp` → resumed activity 순서로 판정(`mFocusedApp`이 남아 있어도 실제 포커스 창이 다른 앱이면 `SCREEN_NOT_OPENED`), 포커스 줄을 못 읽을 때만 Google/Bard 가시 창 블록과 Google `:interactor` 프로세스가 **둘 다** 있을 때 `SCREEN_OPENED`, 한쪽만이면 `SCREEN_UNKNOWN`. 패키지 경계 검사, 프로브 사유 코드(`empty`/`permission`/`no_focus`), 프로브 스크립트에 `dumpsys window windows` 창 블록(≤12줄)·`ps -A` `:interactor`(≤2줄) 추가(읽기 전용).
- 비교 실패 사유: `Practice.Compare` 9번째 필드 `failCode`(코드만 저장, 로그·원문 미저장) + `TriggerOutcome.failCode`(`TriggerRunner`/`CtsRepository` 태그) + 카드 사유 줄(신규 7키 × 6개 언어), 8필드 이전 기록 하위 호환.
- 업데이트 카드: 긴 릴리스 노트 접기/펼치기(`update_notes_more`/`update_notes_less`, `ui` 프리퍼런스 `update_notes_open`) + 서명 키 지문 요약(`AppUpdater.shortFingerprint`·`UpdateCenter.installedSignerFingerprint`/`pendingSignerFingerprint`, `update_signer_fingerprint`/`update_pending_signer_fingerprint`).
- `AppUpdater`: `isAllowedDownloadUrl`에 `hasUrlSafeChars`·2048자·`hasSafePath`·저장소 경로 제한 적용, `.apk.sha256` 동반 자산 동일 정책, `downloadBytes(url, allowed)` 테스트 시드 + `MAX_REDIRECT_HOPS`, 로컬 가짜 HTTP 서버 홉 단위 차단 테스트.
- 동향: ColorOS 17 관련 4개 저장소 변동 없음, OPD2515 최신 `OPD2515_17.0.2.300(CN01)`(C.10).
- 자산: `PadCTS-1.3.2.apk` + `PadCTS-1.3.2.apk.sha256` · versionName `1.3.2` · versionCode `52`.
- 상세 릴리스 노트: [docs/releases/v1.3.2.md](docs/releases/v1.3.2.md).

## 변경점 (v1.3.1)

- 탭 바 경계 햅틱: `TabBarMotion.crossedBoundary`가 같은 칸 안 이동(floor 동일)에서 −1을 반환(칸이 바뀔 때만 경계 틱, 45 ms 스로틀 유지). `isTapWithin`·`ACTION_POINTER_UP`·`scaleRectInside`·NaN 방어 재확인.
- `AppUpdater`: `isAllowedCheckUrl` 저장소 경로 제한(+`hasSafePath`·`hasUrlSafeChars`·2048자), `isAllowedTagLocation` protocol-relative `//evil`/다른 저장소/잘못된 태그 거부(+`isValidVersion`), `tagFromLatestPageBody` 200 본문 스캔, `fetchLatestApi(url, allowed)` 첫 홉 포함 수동 5홉(`MAX_REDIRECT_HOPS`), `isAllowedReleasePageUrl`, `formatBytes` 999,999 B → `1.00 MB` 승격.
- 연습→실제 호출 비교: 프로브가 `SCREEN_UNKNOWN`도 재시도(`SCREEN_OPENED`일 때만 중단), `cmp_tip_call`/`cmp_tip_screen` 안내 2키 × 6개 언어, `onResume`에서 `practice_compare` 재읽기.
- 투명도 초안: `render()` 래퍼(`renderPage()`) + `rebuildingPage`로 페이지 재구성 중 포커스 이탈을 사용자 커밋으로 오인하지 않음.
- 동향: ColorOS 17 관련 4개 저장소 변동 없음, OPD2515 최신 `OPD2515_17.0.2.300(CN01)`(C.10).
- 자산: `PadCTS-1.3.1.apk` + `PadCTS-1.3.1.apk.sha256` · versionName `1.3.1` · versionCode `51`.
- 상세 릴리스 노트: [docs/releases/v1.3.1.md](docs/releases/v1.3.1.md).

## 변경점 (v1.3.0)

- 이슈 #1 3단계 — 판정 연습 → 실제 호출 비교: 연습 종료 후 수락된 최신 하단 바·전원 판정 옆 [이 판정으로 실제 호출해 보기](연습당 1회). 실제 TriggerRunner 호출(서클 투 서치/제미나이) 뒤 `dumpsys window`/`dumpsys activity activities`의 포커스·재개 앱을 0.7초·1.4초 두 번 읽어(`Practice.screenState`, `CtsRepository.probeScreenOpen`, `Commands.screenProbeScript`) "입력 인식 → 호출 요청 → 화면 열림"을 한 줄로 표시하고 최근 1회 요약만 `Practice.Compare`(숫자·구조 값)로 `ui` 프리퍼런스 `practice_compare`에 저장합니다(원본 로그·출력 저장 없음, 새 권한 0).
- 업데이트 카드 — 최신 릴리스 노트 요약(`AppUpdater.summarizeLine` → `summarizeBody` 재사용)·APK 크기(`AppUpdater.formatBytes`, 십진 KB/MB/GB/TB)·대기 APK 메타(버전·버전 코드·minSdk·크기, `UpdateCenter.pendingMeta`) 표시, 확인 성공 시 APK 자산 크기를 `latest_apk_size`에 저장.
- 숫자 입력 재점검 — 투명도 % 칸의 빈 칸·범위 밖 입력을 `GlassOpacity.Draft`로 보존해 `onPause`·재생성(`onSaveInstanceState`)·언어 전환·임의 재렌더 뒤에도 오류와 함께 다시 보여 주고 절대 적용·저장하지 않습니다. NumberPicker 내부 EditText의 포커스 이탈 검증을 감싸 150 → 100 조용한 클램프를 차단, 0/100 경계 스텝·피커 선택·IME 완료 시 초안 정리와 "050" → "50" 정규화.
- 동향 — Coogle v1.6.0(2026-12-22, 실시간 자막·圈定即搜 구현 재작성·일부 앱 WebView 흰 화면 수정)·v1.6.1(2026-12-26, Hey Google 권한·MediaTek 호환·실시간 자막 재시작 수정, 재서명으로 재설치 필요; ColorOS 17.0.2.301·Google 앱 17.86.10.ve.arm64), OPD2515_CST 최신은 여전히 0.6.0-beta2(2026-12-11), OPD2515 C.10(17.0.2.300 CN01) 최신·OPD2516 글로벌은 ColorOS 16 유지.
- 자산: `PadCTS-1.3.0.apk` + `PadCTS-1.3.0.apk.sha256` · versionName `1.3.0` · versionCode `50`.
- 상세 릴리스 노트: [docs/releases/v1.3.0.md](docs/releases/v1.3.0.md).

## 변경점 (v1.2.9)

- 이슈 #1 판정 연습 모드(읽기 전용): 홈 DIAGNOSIS 카드에서 30초 동안 `LogLineMatcher` 판정(하단 바·전원·중복 무시)만 표시, 실제 호출·warm 헬퍼·원본 로그 저장·새 권한 없음. 연습 중 감시를 잠시 멈추고 종료·화면 이탈·시간 초과 시 원래 감시로 복귀(`Practice`, `PracticeSession`, `WatcherService.pauseForPractice/resumeAfterPractice`, `padcts.sh practice/practice-stop`).
- 업데이트 카드 [릴리스 페이지 열기](`UpdateCenter.latestUrl` → `AppUpdater.releasePageUrl` → 검증 후 브라우저) + 대기 APK 설치 요약(짧은 SHA-256 + 서명 일치/불일치/확인 불가).
- PayCal v0.4.4 교차 패치: `isTapWithin` 바 밖 떼기 무시, `ACTION_POINTER_UP` 드래그 취소, `scaleRectInside` 1.07배 알약 캡슐 경계 자름, NaN 가드.
- 투명도 % 칸 통일: 숫자를 눌러 키패드 직접 입력, [−]/[+] 1% 스텝, [고르기] 0~100% NumberPicker 휠. 범위 밖 숫자는 "잘못된 값입니다 (허용 범위: 0~100%)." 안내 후 적용·저장하지 않음(내부 EditText·[확인] 모두 검증).
- 자산: `PadCTS-1.2.9.apk` + `PadCTS-1.2.9.apk.sha256` · versionName `1.2.9` · versionCode `49`.
- 상세 릴리스 노트: [docs/releases/v1.2.9.md](docs/releases/v1.2.9.md).

## 변경점 (v1.2.8)

- 가로모드 상단 바를 페이지와 같은 960 dp 최대 폭·가운데 정렬 정렬선으로 맞춤(`Views.clamped`, `NarrowLayout.contentLeftDp`: 1280 → 184 dp), 아코디언 제목 3줄·좁은 체크 행 3줄(1.3× 초과)·가로배치 언어/테마 셀 2줄 줄바꿈, `?` 도움말 라이브 리전·열림 안내.
- `LiquidGlassDrawable.setAlpha`가 캡슐·알약의 반투명 알파를 255로 덮어쓰던 버그 수정(`UiTokens.scaleAlpha` 배수 스케일, `setAlpha(255)` 복원).
- `AppUpdater.isAllowedCheckUrl`·수동 리다이렉트(최대 5홉)·`isAllowedTagLocation`·`html_url` 검증, `GuideLinks` 백슬래시 거부, `Diagnostics.tail(≤0)`·`summarizeBody` 정제·서로게이트 안전 절단.
- 이슈 #1 "호출 요청 성공 ≠ 화면 열림" 안내(`trigger_result_note`) + `OPD2515_17.0.2.300(CN01)`(C.10) OTA 체크리스트(`guide_ota_c10_note`) 6개 언어. 판정 연습 모드는 v1.2.9 후보.
- 자산: `PadCTS-1.2.8.apk` + `PadCTS-1.2.8.apk.sha256` · versionName `1.2.8` · versionCode `48`.
- 상세 릴리스 노트: [docs/releases/v1.2.8.md](docs/releases/v1.2.8.md).

## 변경점 (v1.2.7)

- `?` 도움말 열림 상태(`help.<key>`) 저장, 섹션 앵커 스크롤(`ScrollAnchor`·`anchorIndex`/`anchorOffset` Bundle 저장)로 회전·다크모드·재확인 뒤 상태 유지.
- `HeroFit` 히어로 자동 축소(28 sp 하한, 34 sp × 1.3 = 44.2 sp 상한), TalkBack 순서 명시, 장식 뷰 정리.
- v1.2.6 크리스탈 유리 탭바 유지 + 드래그 경계 `CLOCK_TICK` 햅틱(45 ms 제한) + 선택 알약 알파 하한 상향(라이트 26 / 다크 51).
- 보안 변형 감사: `Diagnostics` FORMAT 규칙·U+2028/2029·`clip(≤0)`, https 전용 `GuideLinks`, GitHub 릴리스 호스트 전용 `AppUpdater.isAllowedDownloadUrl`.
- 자산: `PadCTS-1.2.7.apk` + `PadCTS-1.2.7.apk.sha256` · versionName `1.2.7` · versionCode `47`.
- 상세 릴리스 노트: [docs/releases/v1.2.7.md](docs/releases/v1.2.7.md).

## 변경점 (v1.2.6)

- Nothing OS · 애플 설정 스타일 전면 리디자인 + 전체 반투명 크리스탈 유리 탭바, 공용 `RootRunner.failureDetail()` 정제 누락 수정, 참고 스킬 5종 점검.
- 자산: `PadCTS-1.2.6.apk` + `PadCTS-1.2.6.apk.sha256` · versionName `1.2.6` · versionCode `46`.
- 상세 릴리스 노트: [docs/releases/v1.2.6.md](docs/releases/v1.2.6.md).

## 변경점 (v1.2.5)

- **UI/UX 개편** — 네이티브 `LiquidGlassTabBar`(드래그 탭 이동·magnify on grab 1.05·스프링 스냅·28/24 dp 동심원), 평평한 Liquid Glass(그라데이션 0%, 저알파 단색 + 1 dp 헤어라인 + 1단계 그림자), 순수 `#FFFFFF`/`#000000` 단색 배경, `8/16/24 dp` 여백·48 dp 터치·버튼 8 dp 간격·왼쪽 시작선 통일·2 dp 라인 아이콘 세트·강조색 핵심 CTA 1곳·중첩 박스 제거·SETTINGS 아코디언.
- **단계별 진단 (이슈 #1)** — 타일/하단 바 답을 따로 받아 타일만 성공 시 제스처·Breeno 우선, 둘 다 실패 시 공통 준비 항목 우선. 읽기 전용 점검의 마지막 확인 시각·미확인/미설치/비활성 구분 표시.
- **자체 발굴** — Google 앱 시스템 동결(`google_frozen`) 감지·안내, 제스처 바 숨김 주의, 연속 테스트 2.5초 간격(안내 + `TriggerRunner` 쿨다운).
- **감사 수정** — `AppUpdater` 엄격 JSON 파서, `safeApkName` 강화·`UpdateProvider` 단일 규칙, `Diagnostics` 진단 문자열 정화(ANSI·제어·양방향·zero-width).
- 자산: `PadCTS-1.2.5.apk` + `PadCTS-1.2.5.apk.sha256` · versionName `1.2.5` · versionCode `45`.
- 상세 릴리스 노트: [docs/releases/v1.2.5.md](docs/releases/v1.2.5.md).

## 변경점 (v1.2.4)

- **멈춘·동결된 감시도 실제로 종료** — `padcts.sh`의 `watch-stop`·`warm-stop`·`warm`(이전 헬퍼 교체)이 cmdline 검증을 통과한 watcher·warm pid를 `kill -9`(`kill_hard`)로 종료합니다. SIGTERM은 SIGSTOP(상태 `T`)·cgroup freezer 동결(`wchan` `do_freezer_trap`·`cgroup.events` `frozen 1`) 작업에 전달되지 않아 `watch.pid`만 지워진 고아 루트 logcat이 남던 문제를 고쳤습니다.
- 자산: `PadCTS-1.2.4.apk` + `PadCTS-1.2.4.apk.sha256` · versionName `1.2.4` · versionCode `44`.
- 상세 릴리스 노트: [docs/releases/v1.2.4.md](docs/releases/v1.2.4.md).

## 변경점 (v1.2.3)

- **슬라이더 트랙 8 dp 두께 수정** — SeekBar 내용 영역(26 dp, 손잡이 높이) 전체를 채우던 `SliderTrack.draw`를 `GlassSliderTrack` 기하로 바꿔 두께 8 dp·세로 가운데 정렬·반지름 4 dp·채움 스텁 1두께(8 dp)로 그립니다. 0%/100% 손잡이 위치·썸 오프셋·패딩은 그대로.
- 자산: `PadCTS-1.2.3.apk` + `PadCTS-1.2.3.apk.sha256` · versionName `1.2.3` · versionCode `43`.
- 상세 릴리스 노트: [docs/releases/v1.2.3.md](docs/releases/v1.2.3.md).

## 변경점 (v1.2.2)

- **팝업·다이얼로그 투명도 완전 제외** — 업데이트 팝업·설치 권한 안내·서명 불일치 다이얼로그 등 모든 모달(`STYLE_DIALOG`)이 두 슬라이더에서 제외되어 항상 고대비 불투명(alpha 255, 고정 옅은 광택 0.30)입니다. `previewDockTransparency`/`previewCardTransparency` 모두 팝업 드로어블을 건드리지 않습니다.
- **순수 뉴트럴 배경** — 색 그라데이션·라디얼 오브 제거. 라이트 `#F7F8FA→#F5F6F8`, 다크 `#101216→#0C0E12`.
- **UI 전수 점검** — 선택 셀 테두리 대비 강화(라이트 `#74879D`·다크 `#5A6A80`), 선택 탭 알약 최소 0.75, 슬라이더 손잡이 `setThumbOffset(13dp)` 및 트랙 대비 강화, BACKGROUND 3버튼 그룹 정돈, LANGUAGE 자동 셀 전체 폭, 푸터·도크 58 dp 여유.
- **배터리 최적화** — 도크 블러 스냅샷 dirty-only 캐시(`Views.PageScrollView` draw 훅·`capturing` 루프 가드), 1초 재연결 카운트다운은 `resumed`이며 실제 재연결 중이고 콜아웃이 있을 때만 동작, `onPause`에서 정지, 텍스트 변경 시에만 `setText`.
- 자산: `PadCTS-1.2.2.apk` + `PadCTS-1.2.2.apk.sha256` · versionName `1.2.2` · versionCode `42`.
- 상세 릴리스 노트: [docs/releases/v1.2.2.md](docs/releases/v1.2.2.md).

## 변경점 (v1.2.1)

- **100% 맑은 유리 수정** — 앰비언트 그림자 7겹·접촉 그림자를 `canvas.clipOutPath(glassPath)`로 유리 바깥쪽에만 그립니다. 100%에서 fill alpha 0, sheen/bounce 0(그리기 생략), 하단 바 뒤 블러 0(`node.setRenderEffect(null)`, `Backdrop.onDraw` 조기 종료). 테두리·내측 림·은은한 바깥 그림자만 남습니다.
- **투명도 슬라이더 2개 분리** — `하단 바(독) 투명도`(기본 50%, `dock_glass_pct`)와 `카드 투명도`(기본 20%, `card_glass_pct`). 서로 독립 저장·미리보기(`previewDockTransparency` / `previewCardTransparency`). v1.2 `glass_pct`는 하단 바에만 마이그레이션, 카드는 기본값 유지.
- **라이트 모드 가독성** — 비선택 선택 셀(테마·언어·아이콘)에 `op_choice_fill` + 1dp `op_choice_stroke`, 선택 셀은 2dp `op_primary` 테두리. 라이트 모드 유리 테두리 대비 강화.
- **슬라이더 UI** — 26dp 원형 강조색 손잡이(대비 링 + 광택 점)와 8dp 둥근 트랙. 상단 좌측 라벨·상단 우측 `XX%` 알약 배지, 하단 좌측 `0% · 불투명`/하단 우측 `100% · 가장 투명`.
- **앰비언트 배경** — 라이트: 하늘·라벤더·실버 그라데이션 + 라디얼 오브 3개, 다크: 어두운 남색·보라·틸 오브. 스크롤 영역 투명.
- 자산: `PadCTS-1.2.1.apk` + `PadCTS-1.2.1.apk.sha256` · versionName `1.2.1` · versionCode `41`.
- 상세 릴리스 노트: [docs/releases/v1.2.1.md](docs/releases/v1.2.1.md).

## 변경점 (v1.2)

- **백그라운드 설정 바로가기** — 홈의 `BACKGROUND` 카드에서 배터리 최적화 제외 목록(`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`), ColorOS 자동 시작/백그라운드 활동 관리(후보 순차 시도 → 실패 시 앱 상세 정보 폴백 + 안내 토스트), 앱 상세 정보를 엽니다. 예외는 모두 잡아 크래시 없음, 권한 추가 없음(5개 유지).
- **실행 시 업데이트 팝업 + ON/OFF 토글** — 설정 → 앱 업데이트의 `실행 시 업데이트 알림 팝업` 스위치(기본 ON). ON이면 앱을 열 때 확인해 새 버전이 있으면 바로 팝업, OFF면 수동 `[업데이트 확인]`만. 2분 중복 방지 쿨다운, 오프라인/403 조용히 무시, `[나중에]` 24시간 스누즈 유지.
- **고급 Liquid Glass + 투명도 0~100% 슬라이더** — 설정 `LIQUID GLASS` 카드의 `SeekBar`(0%=불투명, 100%=가장 투명). 드래그 중 실시간 반영·자동 저장, 기존 프리셋(`clear`/`medium`/`dense`) 마이그레이션. 유리 질감(다층 그림자·이중 림·상단 시안·하단 바운스)과 카드/버튼/도크/푸터 여백 개선. `onDraw` 할당 0, API 28~35 안전.
- 자산: `PadCTS-1.2.apk` + `PadCTS-1.2.apk.sha256` · versionName `1.2` · versionCode `40`.
- 상세 릴리스 노트: [docs/releases/v1.2.md](docs/releases/v1.2.md).

## 변경점 (v1.1.8)

- **좁은 창 6개 언어 레이아웃** — 620 dp 미만 아이콘 3열(3+2, 라벨 최대 2줄·`ellipsize=END`), 410 dp 미만 언어 2열, 600 dp 미만 STATUS pill을 라벨 아래로(라벨 최대 2줄), 600 dp 미만 Liquid Glass 다이얼로그 버튼 세로 배치(서명 불일치 다이얼로그는 항상 세로), 언어 Auto 셀 2줄 허용, 하단 탭 라벨 ellipsize.
- 자산: `PadCTS-1.1.8.apk` + `PadCTS-1.1.8.apk.sha256` · versionName `1.1.8` · versionCode `39`.
- 상세 릴리스 노트: [docs/releases/v1.1.8.md](docs/releases/v1.1.8.md).

## 변경점 (v1.1.7)

- **전달 직전 재생성 경합 창 제거** — `UpdateCenter`의 다운로드/확인이 `SingleFlight` 슬롯을 메인 스레드 `take()`까지 유지해, 백그라운드 완료 후 전달 직전에 재생성돼도 새 화면이 결과를 이어받습니다.
- **확인·다운로드 큐 분리** — `CHECK_NET`(확인)과 `NET`(다운로드)을 분리해 확인이 다운로드 뒤에 대기하지 않습니다.
- 자산: `PadCTS-1.1.7.apk` + `PadCTS-1.1.7.apk.sha256` · versionName `1.1.7` · versionCode `38`.
- 상세 릴리스 노트: [docs/releases/v1.1.7.md](docs/releases/v1.1.7.md).

## 변경점 (v1.1.6)

- **사라진 대기 APK의 환경설정 정리** — `AppUpdater.pendingState()`가 NONE/USE/CLEAR를 판정, `UpdateCenter.pendingApk()`가 파일 없음·잘못된 이름·이미 설치·더 오래된 버전일 때 `pending_apk`·`pending_sha`를 모두 지웁니다.
- **업데이트 확인 중 화면 재생성** — 수동 확인이 진행 중일 때 화면이 재생성돼도 `UpdateCenter.isCheckInFlight()`/`adoptCheck()`로 busy 행·가드를 복원하고 대화상자·오류를 새 화면이 이어받습니다(조용한 자동 확인 `checkQuiet()`는 제외).
- **비검사 예외에서도 `.part` 정리·단일 `deliver()`** — `storeVerifiedApk()`가 RuntimeException/Error에서도 `.part`를 지우고, `downloadAndVerify()` 전체를 `catch (Throwable)`로 감싸 어느 경로에서도 한 번 `deliver()`합니다.
- **설치 화면 직접 실행** — `launchInstall()`이 `resolveActivity()` 게이트 없이 `startActivity()`를 실행하고 `ActivityNotFoundException`만 실패로 처리합니다.
- 자산: `PadCTS-1.1.6.apk` + `PadCTS-1.1.6.apk.sha256` · versionName `1.1.6` · versionCode `37`.

## 변경점 (v1.1.5)

- **다운로드 중 화면 재생성 시 완료 콜백 이어받기 (`UpdateCenter.adoptDownload`)** — `DownloadCallback`을 진행 중인 다운로드에 연결해 두고, 재생성된 화면의 `onCreate`가 `UpdateCenter.isDownloadInFlight()`일 때 "다운로드 중…" 행을 복원하고 콜백을 넘겨받습니다. 이전에는 이전 인스턴스의 콜백이 `alive()` 검사에서 버려져 검증된 대기 APK가 다음 수동 새로고침까지 보이지 않았습니다. 테마 버튼(상단·테마 카드)은 업데이트 확인·다운로드 중에는 화면을 재생성하지 않습니다.
- **알림이 꺼진 감시 상태 정직 표시** — 실행 중인 감시라도 `POST_NOTIFICATIONS` 거부(Android 13+)나 앱 알림 스위치 꺼짐이면 상태 알림과 [끄기] 버튼이 보이지 않습니다. `StatusCheck.evaluateWatch()`가 `notificationsOk(env)`가 거짓일 때 `sc_watch_on_no_notif_msg`·WARNING 톤으로, TRIGGERS 실행 콜아웃이 `watch_running_no_notif_body`·WARNING 톤으로 앱 안 [Breeno 로그 감시 끄기] 버튼을 안내합니다(6개 언어).
- **`UpdateProvider.query()` projection 위생 (`AppUpdater.sanitizeProjection`)** — null·빈 열 이름을 걸러내 `MatrixCursor`에 null 열 이름이 들어가지 않게 하고, `_data` 같은 알 수 없는 열은 요청대로 두고 값만 null로 돌려줍니다. null projection·사용 가능한 이름 없음은 `_display_name`·`_size`로 폴백합니다.
- **`logcat -T 1` 재생 줄 + 중복 `POWER` 조합 테스트 보강** — 재생 `POWER`가 꼬리 창·디바운스 슬롯을 오염시키지 않음, 재생 뒤 라이브 중복 `POWER`와 꼬리, 재생 `HOME` 꼬리, 워터마크 경계를 고정(동작 변경 없음).
- 자산: `PadCTS-1.1.5.apk` + `PadCTS-1.1.5.apk.sha256` · versionName `1.1.5` · versionCode `36`.

## 변경점 (v1.1.4)

- **중복 `onLongPress` 줄의 꼬리 시각 갱신 (`LogLineMatcher.Gate`)** — 전원 버튼 길게 누르기 로그는 2ms 뒤 같은 프레스의 호출자 1000 Breeno 줄(`POWER_TAIL` 1초 창)을 남깁니다. 디바운스(1.5초)로 거절되는 **중복** `onLongPress` 줄도 그 줄만의 꼬리를 가지므로, 이제 신선도 검사를 통과한 모든 `POWER` 줄에서 꼬리 시각을 갱신합니다(참고 `OPD2515_CST` `LogTrigger.Gate`와 동일). 이전에는 첫 줄만 꼬리를 갱신해, 0.9~1.499초 뒤 중복 줄의 꼬리가 1초 창 밖에서 `HOME`(서클 투 서치)으로 **오발화**해 같은 프레스에 제미나이와 CTS가 함께 실행될 수 있었습니다. 재생·오래된 `POWER` 줄은 여전히 꼬리 규칙 전에 거절되어 진짜 HOME 롱프레스를 가로채지 못합니다.
- **`padcts.sh status`/`watch-status`의 동결 감시 정직 표시** — `is_watcher_runnable()`을 추가해 `/proc/<pid>/stat`의 마지막 `)` 뒤 상태 문자(`T`/`t`/`Z`/`X`/빈 값), `wchan`의 `freez`(`do_freezer_trap`), `cgroup.events`의 `frozen 1`이면 `watcher=stopped`로 보고합니다(Java `Commands.watchAliveScript()`와 동일 규칙·`PADCTS_PROC`/`PADCTS_CGROUP` 테스트 이음새). `watch-stop`은 기존처럼 `is_watcher_pid()`로 신원을 확인해 동결된 감시도 정리합니다.
- **업데이트 APK 원자적 저장 (`AppUpdater.storeVerifiedApk`)** — SHA-256 검증을 마친 바이트를 `<name>.part`에 쓰고 fsync한 뒤 같은 파일시스템 rename으로 목적지를 원자적으로 교체하고, **옛 `PadCTS-*.apk`와 남은 `*.part` 정리는 그다음에** 합니다. `UpdateCenter`가 이 경로를 쓰며, 저장 공간 부족·I/O 오류로 새 파일 쓰기가 실패하면 이전에 검증된 대기 APK(설치 화면이 쓰려던 파일)를 그대로 두고 새 부분 파일만 지웁니다. 이전에는 옛 APK를 먼저 지우고 쓴 뒤 저장 실패 시 대기 APK를 잃었고 `*.part`가 남았습니다.
- **GUIDE FAQ 9 — ColorOS 앱 빠른 동결(App Quick Freeze · `com.oplus.athena`)** — 백그라운드 감시가 자주 끊기면 설정 → 배터리에서 PadCTS를 앱 빠른 동결에서 빼고 자동 실행·백그라운드 활동을 허용하도록 안내합니다. `adb shell pm disable-user --user 0 com.oplus.athena`(되돌리기 `pm enable`)와 RAM 확장·최근 앱 전체 닫기에 미치는 영향까지 적었습니다(6개 언어·GUIDE·README 5개 언어).
- 자산: `PadCTS-1.1.4.apk` + `PadCTS-1.1.4.apk.sha256` · versionName `1.1.4` · versionCode `35`.

## 변경점 (v1.1.3)

- **업데이트 카드 상시 [업데이트 설치] 버튼** — 새 버전을 이미 알고 있는데(팝업에서 [나중에]를 누른 경우 등) 내려받은 APK가 없는 상태에서도 업데이트 카드에 `[업데이트 설치 (v…)]` 버튼을 표시합니다(PadFont v1.1.1+ 동등). 누르면 최신 릴리스를 다시 확인해 바로 다운로드·SHA-256 대조·설치 화면으로 이어 갑니다.
- **재연결 카운트다운 실시간 갱신** — 재연결 중 콜아웃(`watch_reconnecting_body`)의 남은 초가 1초마다 줄어듭니다. 이전에는 서비스가 상태 변경을 알릴 때만 다시 그려져 60초 백오프 동안 “약 60초 후”가 그대로 남아 있었습니다. 화면이 꺼져 재확인을 미루는 경로에서도 새 마감을 브로드캐스트합니다.
- **생존 확인 `/proc/<pid>/stat` 필드 밀림 수정** — 상태 문자를 마지막 `)` 뒤에서 읽어, 프로세스 이름(comm)에 공백이나 닫는 괄호가 있어도 정지(`T`)·좀비(`Z`)를 정확히 판정합니다(이전 `cut -d' ' -f3`는 이런 이름에서 필드가 밀려 정지된 감시를 살아 있는 것으로 읽었습니다).
- **cgroup 동결 감지** — Android cached-apps freezer·ColorOS Hans가 cgroup으로 동결한 프로세스는 `/proc` 상태가 `T`가 아니라 `S`로 남습니다. `wchan`의 `do_freezer_trap` 또는 프로세스 cgroup의 `cgroup.events` `frozen 1`이면 침묵 정지로 판정해 재연결합니다(최신 커널에서 `wchan`이 `get_signal`인 경우까지 포함).
- **서명 회전(lineage) 부분집합 비교** — 설치된 앱 서명이 APK 서명 이력(`getSigningCertificateHistory()`)에 포함되면 호환으로 봅니다. 키 회전된 APK에서 “서명키가 달라 덮어쓸 수 없다”는 잘못된 경고를 표시하지 않습니다(PadFont v1.1.3과 동일 규칙).
- 자산: `PadCTS-1.1.3.apk` + `PadCTS-1.1.3.apk.sha256` · versionName `1.1.3` · versionCode `34`.

## 변경점 (v1.1.2)

- **인앱 업데이트 403 폴백** — GitHub REST API 실패(403 속도 제한·5xx·타임아웃) 시 `https://github.com/WaraGe/PadCTS/releases/latest`의 302 `Location`에서 태그를 읽어 자산 URL을 만드는 폴백을 씁니다. API `digest`와 `.sha256`이 둘 다 있으면 일치할 때만 설치하고, 서명 비교는 `hasMultipleSigners()`에 따라 `getApkContentsSigners()`/`getSigningCertificateHistory()`를 사용합니다(회전 대응). 설치 권한 설정 왕복 상태를 저장하고(재생성돼도 자동 설치 재개), `ClipData`로 읽기 권한을 전달하며, 설치 앱이 없으면 안내합니다. 업데이트 설치 뒤 남아 있던 “새 버전” 표시를 즉시 정리합니다.
- **감시 `-T 1` 되감기 줄 무시** — 세션 시작 때 버퍼에서 되감아 주는 오래된 줄은 출력 증명이 아닙니다(`WatchPolicy.outputProvesLive`, 5초 이내 실제 로그 줄만). 이전에는 이 한 줄로 모든 세션이 정상 판정돼 즉시 끊기는 세션에서 1초마다 `su`를 여는 폭주가 될 수 있었습니다.
- **침묵 스톨 워치독** — 화면이 켜져 있는데 45초 이상 침묵하면 `Commands.watchAliveScript()`로 `watch.pid`의 pid가 살아 있고 cmdline이 watcher이며 `/proc/<pid>/stat`이 `T`·`Z`·`X`가 아닌지 확인합니다. 아니면 `finishLoop`로 재연결하고 사유 `watch_reason_stalled`를 표시합니다. 살아 있으면 확인 간격을 45→90→180→300초로 늘립니다.
- **웜 헬퍼 재시도 백오프** — 시작 실패 뒤 5초마다 반복하지 않고 `WARM_RETRY_MS`(60초) 뒤에만 재시도합니다.
- 자산: `PadCTS-1.1.2.apk` + `PadCTS-1.1.2.apk.sha256` · versionName `1.1.2` · versionCode `33`.

## 변경점 (v1.1.1)

- **Breeno 로그 감시 브릿지 개편 (`JngVedere/OPD2515_CST` 비교)** — 5회 후 포기하던 재시도 한도를 제거하고, `WatchPolicy`가 1초→2초→4초→8초→16초→30초→60초 백오프(이후 60초 반복)로 **계속 재연결**합니다(정상 동작한 세션 뒤에는 다시 1초부터). 화면이 꺼졌거나 잠겨 있으면 `su`를 새로 띄우지 않고 60초마다 확인만 하다가 화면이 켜지거나 잠금이 풀리면 즉시 재연결합니다. 워치독이 읽기 스레드·`su` 프로세스·상주 웜 헬퍼를 확인하고, 알림·TRIGGERS·STATUS가 ‘재연결 중’·시도 횟수·마지막 원인을 정직하게 표시합니다. 완전 재부팅 뒤 임시 루팅이 복구되고 앱을 열면 꺼 두지 않은 감시가 자동으로 이어집니다. `su -c logcat` 구조(READ_LOGS 없음·LogcatManager 팝업 없음), 권한 5개, 훅 0개는 그대로입니다.
- **앱 내 업데이트 점검·수정** — 설치 화면을 열기 전에 설치된 앱과 받은 APK의 서명 인증서를 비교해 서명키가 다르면 ‘서명키가 달라 덮어쓸 수 없어요’와 앱 정보(제거) 안내를 띄웁니다. `[나중에]`는 같은 버전을 24시간만 미루게 바꾸고(이전에는 그 버전을 영구히 건너뜀), 실패한 확인은 15분 뒤 다시 시도하며, 이미 설치된 버전의 대기 APK는 정리합니다. GitHub API 버전 헤더를 추가했습니다.
- **인앱 아이콘 연동** — 설정에서 아이콘 5종 중 하나를 고르면 런처 아이콘과 함께 앱 상단 로고도 같은 디자인으로 즉시 바뀌며, 재실행·테마·언어 변경 뒤에도 유지됩니다.
- **테마 자동(시스템)** — 다크·라이트에 더해 **자동(시스템)**(`UI_MODE_NIGHT_MASK`)을 6개 언어로 추가했습니다. 시스템이 다크 모드로 바뀌면 `onConfigurationChanged`에서 화면·하단 도크·리퀴드 글래스·상태바 색이 즉시 따라 바뀝니다.
- 자산: `PadCTS-1.1.1.apk` + `PadCTS-1.1.1.apk.sha256` · versionName `1.1.1` · versionCode `32`.

## 변경점 (v1.1)

- **서명키 복원 — 원래 서명키로 다시 서명** — 2026-12-25 01:05(KST)에 다른 서명키로 올라갔던 `v1.0`을 대신해, 기존 `v1.0.0`·`v0.3.x`와 **같은 원래 서명키**(인증서 SHA-256 `baebebd3…66fdff`, CN=PadCTS Release)로 `v1.1`을 빌드·서명했습니다. `v1.0.0` 사용자는 덮어쓰기 업데이트가 되고, 새 서명키로 올라간 `v1.0` 설치자는 기존 앱을 삭제한 뒤 `v1.1`을 설치해야 합니다.
- **`v1.0` 개선사항 포함** — Breeno 로그 감시가 예기치 않게 끊기면 1초→16초 간격으로 최대 5회 자동 재시도하고, 화면을 켜면 대기 중인 재시도를 앞당깁니다(직접 끈 감시는 자동으로 다시 켜지 않음). 감시 서비스는 `START_STICKY`와 부팅 횟수(`watch_boot`) 확인으로 복구하고, 앱을 다시 열면 켜 두었던 감시를 자동으로 재시작합니다. 하단 캡슐 바 뒤 배경 블러(API 31+ `RenderEffect`, `GlassDock.java`)와 스크롤 자동 숨김, 다크/라이트 팔레트 정돈이 들어 있습니다.
- 자산: `PadCTS-1.1.apk` + `PadCTS-1.1.apk.sha256` · versionName `1.1` · versionCode `31`.

## 변경점 (v1.0.0)

- **🎉 PadCTS 정식 v1.0.0 출시** — OPD2515 · ColorOS 17 실기기에서 **전원 버튼 길게 누르기(제미나이)** 와 **하단 바 길게 누르기(서클 투 서치)** 모두 성공 확인.
- **Liquid Glass UI + 3탭** — 하단 플로팅 캡슐 네비게이션 바(**홈 · 설정 · 가이드**), 200ms 슬라이딩 선택 인디케이터, sheen·1dp 스펙큘러 그라데이션 테두리·부드러운 외곽 그림자(`LiquidGlassDrawable.java`, `onDraw` 무할당, API 28~35 안전 폴백). 카드와 업데이트 팝업에도 같은 유리 표면을 적용하고 기존 동작은 100% 보존했습니다.
- **앱 내 업데이트** — GitHub 최신 릴리스를 하루 1회 조용히 확인 → 새 버전 Liquid Glass 팝업(`[나중에]`/`[업데이트]`) → APK + SHA-256(API `digest` 또는 `.sha256`) 검증 → 비공개 `UpdateProvider`로 설치 화면(`ACTION_VIEW`) 열기. 미허용 시 `설정 → 알 수 없는 앱 설치`로 안내하고, 돌아오면 설치를 이어서 엽니다.
- **권한 5개로 정직하게 갱신** — 감시 3(`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + 업데이트 2(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) · `READ_LOGS`·`WRITE_SECURE_SETTINGS`·외부 저장소 없음 · 훅 0개.
- **실기기 필수 팁 2가지** — Breeno 복구 명령(`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`)과 **설정 → 시스템 탐색 → 제스처 → "제스처 가이드 바를 길게 눌러 Breeno 활성화" ON**을 GUIDE와 README에 반영.
- **문서 정리** — 길었던 과거 변경점(`v0.1.0` ~ `v0.3.3`)은 [`CHANGELOG.md`](CHANGELOG.md)로 분리했습니다.
- 자산: `PadCTS-1.0.0.apk` + `PadCTS-1.0.0.apk.sha256` · versionName `1.0.0` · versionCode `29`.

## 라이선스

GPL-3.0-only. 자세한 제3자 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)를 참고하세요.
