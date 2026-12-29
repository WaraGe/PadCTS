# PadCTS CHANGELOG

PadCTS의 버전별 변경 기록입니다. 최신 변경점 요약은 [README.md](README.md)에 있고, 아래에는 `v1.3.13`, `v1.3.12`, `v1.3.11`, `v1.3.10`, `v1.3.9`, `v1.3.8`, `v1.3.7`, `v1.3.6`, `v1.3.5`, `v1.3.4`, `v1.3.3`, `v1.3.2`, `v1.3.1`, `v1.3.0`, `v1.2.9`와 그 이전(`v1.2.8`, `v1.2.7`, `v1.2.6`, `v1.2.5`, `v1.2.4`, `v1.2.3`, `v1.2.2`, `v1.2.1`, `v1.2`, `v1.1.8` ~ `v1.0.0`, `v0.1.0` ~ `v0.3.3`) 기록이 있습니다.

## 변경점 (v1.3.13)

- **다운로드 진행률(%) 표시 (`UpdateProgress`, `AppUpdater.ProgressListener`/`shouldNotifyProgress`/`PROGRESS_MIN_STEP_BYTES`/`downloadVerified(…, progress)`/`downloadWithRetries(…, progress, …)`/`downloadAttempt(…, progress)`, `UpdateCenter.DownloadProgress`/`downloadProgressText`/`noteDownloadProgress`/`noteDownloadRetry`/`resetDownloadProgress`/`deliverProgress`, `MainActivity.downloadCallback`/`applyUpdateBusyText`/`updateBusyView`, `Lang`)** — 내려받는 동안 진행 줄이 `내려받는 중 45% · 626 KB / 1.39 MB`처럼 바뀝니다(십진 `KB`/`MB`/`GB`/`TB`만, `Content-Length` 미제공 시 `내려받는 중 621 KB` 바이트만). 첫 `(0, total)` 뒤 64 KB 스텝 + 정수 퍼센트 변경 + 마지막 바이트(100%)에만 게시하는 스로틀, 재시도 시작 시 `(0, -1)` 리셋(`다시 시도 1/2 · 내려받는 중 …`), 리스너 예외는 무시, 화면은 진행 줄 `TextView`만 갱신.
- **확인 기록 필터별 통계 + 진단 보고서 확장 (`UpdateHistory.filterStatsLine`/`collapseStateLine`/`lastDownloadLine`/`diagnostics(10인자)`, `UpdateCenter.lastDownload`/`LastDownload`/`KEY_LAST_DL_*`/`downloadResultCode`, `MainActivity.buildUpdateDiagnostics`, `Lang`)** — 선택한 필터 기준 `성공률 60% · 평균 5,005 ms` 한 줄을 필터 칩 아래 카드와 진단 보고서에 추가하고, 보고서에 `접힘 상태`(`접힘 · 1건 표시`/`펼침 · 5건 표시`/`전체 표시 · 2건`)와 `마지막 다운로드 결과`(`성공 · 12-29 21:40 · PadCTS-1.3.13.apk`/`취소`/`실패 · 저장 공간 부족`/`실패 · HTTP 503`)를 포함합니다.
- **교차 패치 (`PadFont v1.3.10` · `SmoothOS v0.5.2`)** — `UpdateHistory.AUTH_HEADER` 최소 길이 `{4,}` → `{1,}`(짧은 `X-Api-Key: ab`·`X-Auth-Token: z` 마스킹, 멱등성 유지) · 빈 기록 렌더가 저장된 필터 pref(`update_history_filter`)를 삭제하지 않고 명시적 `[기록 비우기]`만 제거 · 실제 GitHub 302 `Location`(서명 쿼리 945자 실측) 통과 라이브 검증 — 1,394,842 B를 309 ms에 내려받아 진행 이벤트 23개(64 KB 스텝)·SHA 일치·`.part` 없음 확인.
- **심층 감사 수정** — ① `[다운로드 취소]` 뒤 재렌더·늦은 진행 콜백이 마지막 퍼센트를 되살리던 경로 차단(`downloadCanceling` 우선·`cancelDownload()` 먼저 호출), ② 진행 바이트·총량·재시도를 불변 `DownloadProgress` 스냅샷 하나로 바꿔 섞인 상태 제거, ③ `Content-Length` 없는 응답의 마지막 바이트 누락 수정, ④ 1~3자 인증 헤더 값 마스킹 우회 수정, ⑤ 진행 줄 6개 언어 360/600 dp 1.15× 예산·`contentDescription`.
- **동향 (2026-12-29 재확인)** — `OPD2515_CST` `6df27c2`(12-11)·`choksta/oppo-pad-mini-unlock-skill` `135c5f5`(12-22)·`ByteJuno/OPPO-Pad-Mini-Root-Research` `ab70aca`(12-02) 변동 없음. `JngVedere/Spectrum`(root·Xposed 툴킷, 12-29 `cfe6482`)만 활발하나 부트로더 언락 + `16.0.8.310` 다운그레이드 전제, 공식 다운그레이드 채널은 닫힘. OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)` C.10 그대로 — `17.0.2.300` 커널·ARB 미확인으로 현 `17.0.1.201(CN01)` 유지 권장, 훅 0개 유지.
- 신규 UI 문자열 14개(`update_download_progress`, `update_download_retry_prefix`, `update_filter_stats`, `update_filter_stats_rate`, `update_collapse_flat`, `update_collapse_open`, `update_collapse_closed`, `update_last_dl_ok`, `update_last_dl_canceled`, `update_last_dl_space`, `update_last_dl_failed`, `update_diag_last_download`, `update_diag_filter_stats`, `update_diag_collapse`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.13.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.13` (`versionName="1.3.13"`, `versionCode="63"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.13` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,394,842 bytes · 1,394.84 KB · 약 1.39 MB · SHA-256 `6a901630aac3e92c5af7ff004eaf8df4287eb7686a9e3ab957bc2b32424fc88e`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,230(+40, 신규 `thirtySecondRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,518체크
- 릴리스 노트: [docs/releases/v1.3.13.md](docs/releases/v1.3.13.md)

## 변경점 (v1.3.12)

- **업데이트 다운로드 재시도·취소·3분 예산 (`AppUpdater.DOWNLOAD_MAX_TRIES`/`DOWNLOAD_RETRY_BASE_MS`/`DOWNLOAD_TOTAL_MS`/`DownloadResult`/`downloadVerified`/`downloadWithRetries`/`downloadAttempt`/`RetryListener`/`isSpaceFailure`/`isRetryableDownloadError`/`isInterruptError`/`parseContentLength`/`sha256Hex(File)`/`isIntactApk`, `UpdateCenter.cancelDownload`/`deliverRetry`, `MainActivity.downloadCallback`/`cancelUpdateDownload`, `Lang`)** — 업데이트 APK를 `cache/updates/PadCTS-<버전>.apk.part`로 받아 최대 3회 시도(실패 뒤 800 ms → 1,600 ms 백오프)하고, 전체 3분 예산(`DOWNLOAD_TOTAL_MS = 180000`) 안에서 홉·읽기마다 남은 예산으로 제한합니다. 선언된 `Content-Length`가 64 MB(`MAX_APK_BYTES = 64 MB`)를 넘으면 **읽기 전에** 거부하고, 선언 길이보다 짧게 끊긴 본문은 `short read N/M`으로 재시도하며, 저장 공간 부족(ENOSPC)은 첫 실패에서 즉시 멈춥니다. `.part`는 `CREATE_NEW`(배타 생성)로 열고 심볼릭 링크·디렉터리는 따라가지/건드리지 않으며 실패·`Error`(OOM) 때도 남기지 않습니다. `.part`의 SHA-256과 APK 구조(PK 매직 + 비어 있지 않은 `AndroidManifest.xml`·`classes.dex`)를 확인한 뒤에만 원자적 rename으로 바꾸고, 그 뒤에만 이전 `PadCTS-*.apk`·`.apk.part`·`.apk.idsig`를 정리합니다(다른 앱의 `*.part`는 보존). 재시도 중에는 카드에 `다시 시도 1/2`(6개 언어 `update_download_retry`)를 띄우고 `[다운로드 취소]`(`update_download_cancel_btn`, `Thread.interrupt()`, 워커 `finally`에서 `Thread.interrupted()` 초기화·이른 취소 플래그)로 즉시 멈출 수 있으며, 취소는 오류가 아닌 `update_download_canceled` 문구로, 저장 공간 부족은 `update_download_space`로 안내합니다. 기대 SHA-256은 APK를 받기 전에 API digest와 `.sha256` 자산을 대조해 정하므로 불일치는 다운로드 전에 멈춥니다.
- **교차 패치 (`SmoothOS v0.5.1` · `PayCal v0.5.6` · `PadFont v1.3.9`)** — `[진단 공유]`가 제목 `EXTRA_SUBJECT`(`PadCTS v1.3.12 진단`, `update_diag_subject`)와 본문 머리말(`PadCTS v1.3.12 업데이트 진단 · 필터 선택: 전체 5 · 성공 3 · 실패 2`, `diagShareBody`/`filterStateLine`/`update_diag_header`/`update_filter_state`)을 자동으로 붙이고, 공유 앱이 없을 때는 정확히 `공유 앱이 없어 복사했습니다`(`share_no_app_copied`, 6개 언어)로 안내합니다. `[진단 복사]`는 기존처럼 보고서 본문만 복사합니다. 실제 GitHub 302 `Location`(서명 쿼리 945자 실측) 통과 라이브 검증 유지.
- **심층 감사 수정** — ① `storeVerifiedApk`가 심볼릭 링크 `.part`를 따라가 다른 파일을 자르던 경로를 차단(링크·디렉터리 거부, `CREATE_NEW` + `NOFOLLOW` 확인, 심볼릭 캐시 디렉터리 거부), ② 이전에는 `cache/updates`의 모든 `*.part`를 지우던 정리를 이 앱의 `PadCTS-*.apk.part`로 한정하고 디렉터리·특수 파일은 건드리지 않음, ③ 실패한 시도·`Error` 뒤 `.part` 잔존 제거, ④ `UpdateCenter`의 pending prefs 쓰기를 `RuntimeException` 가드로 감싸 손상된 prefs가 검증된 다운로드를 실패로 바꾸지 않게 함, ⑤ `MAX_APK_BYTES` 20 MB → 64 MB(PadFont·PayCal·NextStop 정렬). 접근성: `[다운로드 취소]` contentDescription·360/600 dp 1.15× 라벨 예산·재시도 줄 2줄 예산.
- **동향 (2026-12-29 재확인)** — `OPD2515_CST` `6df27c2`(12-11)·`choksta/oppo-pad-mini-unlock-skill`(12-22) 변동 없음. 새로 `JngVedere/Spectrum`(root·Xposed 툴킷, 12-29 업데이트)·`GuangYiDing/OPPO-Pad-Mini-macOS-Release`(12-29)·OPD2515 iPadOS 27 포트 저장소들이 활발하지만 모두 부트로더 언락·ColorOS 16.0.8.310 강제 다운그레이드가 전제이고 `17.0.2.300`의 커널·ARB는 여전히 미확인입니다. OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)` C.10(2026-12-16, 2026-12-01 보안 패치) 그대로 — 현 `17.0.1.201(CN01)` 유지 권장(Xposed 계열 훅은 이전 `system_server` 크래시 이력이 있어 PadCTS는 계속 훅 0개).
- 신규 UI 문자열 9개(`update_download_retry`, `update_download_cancel_btn`, `update_download_canceling`, `update_download_canceled`, `update_download_space`, `update_diag_subject`, `update_diag_header`, `update_filter_state`, `share_no_app_copied`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.12.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.12` (`versionName="1.3.12"`, `versionCode="62"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.12` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,390,746 bytes · 1,390.75 KB · 약 1.39 MB · SHA-256 `caf6a9bf22e8d9ad860233f40645feb6bdbae94c44e82e4eab5d72a9f0adec14`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,190(+46, 신규 `thirtyFirstRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,478체크
- 릴리스 노트: [docs/releases/v1.3.12.md](docs/releases/v1.3.12.md)

## 변경점 (v1.3.11)

- **최근 성공률 한 줄 + 실패 기록 상세 보기 (`UpdateHistory.successRateLine`/`maskTokens`/`sanitizeDetail`/`detailTitle`/`detailMessage`/`detailA11y`, `Views.detailRow`, `MainActivity.showUpdateHistoryDetail`, `Lang`)** — 확인 기록 아래에 `최근 5건 중 성공 3건 (60%)` 요약 1줄을 추가했습니다(6개 언어 `update_hist_rate`, 360 dp 1.15× 2줄 예산). `UpdateHistory.Record`에 `detail`(JSON `"detail"`, 최대 400자, ANSI/제어/FORMAT 제거 + 토큰 마스킹)을 추가하고, 실패 줄을 탭하면 토큰 마스킹된 실패 사유 전문과 그 실패의 다음 행동(오프라인·HTTP 403·시간 초과)을 담은 단일 `[닫기]` 글래스 다이얼로그를 엽니다. 마스킹은 GitHub 토큰(`ghp_`·`github_pat_`…), `Authorization`/`X-Api-Key` 헤더, `Bearer`, URL `user:pass@`, 비밀 쿼리 파라미터(`token`·`sig`·`X-Amz-Signature`·`X-Amz-Credential`·`key`·`password`…) 값만 `***`로 바꾸고 비밀 아닌 파라미터는 유지하며 멱등입니다. 실패 줄은 48 dp 터치·TalkBack 설명(`detailA11y`)을 갖습니다.
- **확인 기록 접이식 + `(16초 예산)` 표시 (`UpdateHistory.collapsible`/`visibleRecords`/`toggleLabel`/`toggleA11y`/`timeoutBudgetLabel`, `AccordionPrefs.KEYS` 19번째 `update_history`, `MainActivity`, `Lang`)** — 보이는 기록이 3건 이상이면 최근 1건만 보여 주고 `[자세히 보기]`/`[접기]`로 펼치며, 펼침 상태는 `open.update_history`(ui prefs)에 저장됩니다. 전체 기록이 3건 미만이거나 [기록 비우기] 때 pref를 정리합니다. 시간 초과 기록의 사유는 `시간 초과 (16초 예산)`처럼 `UpdateCheck.TOTAL_MS`에서 읽은 16초 예산을 함께 표시합니다(6개 언어 `update_reason_timeout_budget`).
- **교차 패치 (`PadFont v1.3.8` · `SmoothOS v0.5.0` · `PayCal v0.5.5`)** — ① `UpdateCenter.startCheck`: 조용한 자동 확인(`adoptable=false`)이 수동 확인이 도는 중 도착해도 콜백을 가로채지 않고 건너뜁니다(수동 확인·재생성 화면만 `CHECK.adopt`, `checkAdoptable=true`). ② `CHECK_NET.execute`/`NET.execute` 거부(`RuntimeException`) 시 슬롯(`CHECK`/`DOWNLOAD`)을 리셋하고 메인 스레드로 실패를 전합니다. ③ 확인 워커와 `deliver()`의 `MAIN.post` 실패 시에도 슬롯을 리셋해 영구 잠금을 막습니다. ④ 실제 GitHub 302 `Location`(서명 쿼리 943자 실측) 통과 라이브 검증 유지.
- **심층 감사 수정** — ① `UpdateHistory.MAX_RAW_CHARS`를 4,096 → 8,192로 올려 `detail` 400자까지 담은 최악 5건도 왕복하게 함(4,096에서는 다음 확인이 옛 기록 4건을 버림), ② 토큰 마스킹 멱등성 수정(`Authorization: Bearer ***` 재정제 시 `Bearer`를 토큰으로 오인하던 이중 마스킹 제거), ③ 시간 초과 예산 라벨을 `UpdateCheck.TOTAL_MS / 1000`에서 계산, ④ 실패 줄 48 dp 터치·TalkBack·단일 `[닫기]` 다이얼로그·버튼/라인 폭 예산, ⑤ 필터 결과가 3건 미만일 때 토글 없이 두 번째 행이 숨겨지던 접힘 플래그 버그 수정(`!historyCollapsible || historyExpanded`).
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` v1.0.8(`a575ee8`), `ColorGoogle` `2388dfb`(12-08), `coogle` v1.6.1(`797856b`, 12-26), `OPD2515_CST` `6df27c2`(12-11) 변동 없음 · `choksta/oppo-pad-mini-unlock-skill`(`135c5f5`, 12-22)·`ByteJuno/OPPO-Pad-Mini-Root-Research`(`ab70aca`, 12-02) 공개됐으나 둘 다 `17.0.2.300` 커널·ARB 미확인으로 먼저 올리지 말라고 안내 · OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10, 2026-12-16, 2026-12-01 보안 패치) 그대로, 현 `17.0.1.201(CN01)` 유지 권장.
- 신규 UI 문자열 15개(`update_hist_rate`, `update_history_more`, `update_history_less`, `update_history_toggle_a11y`, `update_reason_timeout_budget`, `update_detail_title_fail`, `update_detail_title_plain`, `update_detail_time`, `update_detail_result`, `update_detail_reason`, `update_detail_no_reason`, `update_detail_unknown_time`, `update_detail_open_a11y`, `update_detail_open_a11y_next`, `update_detail_close`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.11.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.11` (`versionName="1.3.11"`, `versionCode="61"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.11` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,382,554 bytes · 1,382.55 KB · 약 1.38 MB · SHA-256 `7b3044e6546723ce54a4ae512b732d48431e86e6a11b7de82d92c6c396753335`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,144(+48, 신규 `thirtiethRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,432체크
- 릴리스 노트: [docs/releases/v1.3.11.md](docs/releases/v1.3.11.md)

## 변경점 (v1.3.10)

- **확인 기록 소요 시간(ms) + 필터 칩 건수 배지 (`UpdateHistory.Record.elapsedMs`/`cleanElapsed`/`elapsedText`/`count`/`chipLabel`, `UpdateCenter.startCheck`, `MainActivity`, `Lang`)** — 각 확인 기록이 `System.nanoTime()`로 잰 소요 시간을 밀리초로 저장(JSON `"ms"`, 정상 범위 `1..60,000`만, 옛 기록·손상 값은 0)하고, 기록 줄(`성공 · 12-29 17:40 · 1,200 ms`)과 진단 보고서(`마지막 확인` 줄·기록 줄)에 함께 표시합니다. 필터 칩은 `전체 5` · `성공 3` · `실패 2`처럼 건수를 붙이고(`chipLabel`, 6개 언어, TalkBack은 `"전체 5, 선택됨"`), 360 dp 1.15× 글꼴 예산을 테스트로 고정했습니다.
- **교차 패치 (`SmoothOS v0.4.8` · `PayCal v0.5.4` · `NextStop v0.1.29` · `PadRemote v0.1.26`)** — ① `UpdateCheck` 신설: 확인 한 번 전체의 **16초 총 시간 예산(`TOTAL_MS = 16000`)**·`deadline`/`remainingMs`/`expired`/`hopTimeout`. `AppUpdater.fetchLatestFromUrls`·`fetchLatestApi`·`fetchLatestTag`가 같은 마감을 넘겨 홉마다 남은 예산만큼만 기다리고, 예산이 0이면 연결 전에 `timeout`으로 멈춥니다(`setConnectTimeout(0)` 무한 대기 차단, `readText`가 읽기 사이 마감 확인). `hopTimeout`은 몫·나머지 올림으로 `Long.MAX_VALUE` 근처 덧셈 오버플로를 막습니다. ② `UpdateHistory.httpStatus`: 단어 경계 `HTTP 400~599`만 인정(`myhttp 500` 거부)하고 실패 분류는 HTTP를 오프라인·시간 초과보다 먼저 봅니다(`HTTP 403 / timed out` → HTTP 403). ③ `isHostOnlyOffline`: GitHub 호스트가 실제로 있을 때만 호스트-only DNS 실패를 오프라인으로 보고 `/ , ` 같은 구분자-only 문자열은 오프라인으로 분류하지 않습니다. ④ 실제 GitHub 302 `Location`(서명 쿼리 947자 실측) 통과 라이브 검증 유지.
- **심층 감사 수정** — ① `UpdateCenter` pref 쓰기 가드(`available` 정리·`setWaitingInstallPermission`·`snoozeVersion`·`setPopupEnabled`·`pendingApk` 정리·`clearCheckHistory`가 손상된 prefs에서 던져도 카드·워커가 살아남음), ② 마지막 확인 실패 뒤 기록 쓰기가 실패해 옛 성공 기록이 맨 앞에 있으면 [다음 행동]이 사라지던 문제를 마지막 오류로 한 번 더 계산해 수정, ③ 예외 경로를 포함한 elapsed ms 측정.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` v1.0.8(`a575ee8`), `ColorGoogle` 최신 커밋 `2388dfb`, `coogle` v1.6.1(`797856b`), `OPD2515_CST` 최신 커밋 `6df27c2` 변동 없음 · OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10, 2026-12-16, 2026-12-01 보안 패치) 그대로이며 커뮤니티 언락 가이드도 `17.0.2.300`의 커널·ARB 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 신규 UI 문자열 1개(`update_hist_elapsed` × 6개 언어) · `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.10.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.10` (`versionName="1.3.10"`, `versionCode="60"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.10` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,378,458 bytes · 1,378.46 KB · 약 1.38 MB · SHA-256 `5f014c3c58d5b81b6ccce2b1c5dc01d1d8c33348829b5a31fc8cf251f99d46b5`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,096(++36, 신규 `twentyNinthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,384체크
- 릴리스 노트: [docs/releases/v1.3.10.md](docs/releases/v1.3.10.md)

## 변경점 (v1.3.9)

- **업데이트 확인 기록 5건 확장 + `전체/성공/실패` 필터 칩 (`UpdateHistory.MAX_RECORDS = 5`/`FILTERS`/`normalizeFilter`/`filterLabel`/`filter`/`emptyFilterText`, `Views.chipFlow`/`filterChip`, `MainActivity`)** — 확인 기록을 최신 5건까지 보관하고, 카드의 기록 아래에 선택형 캡슐 칩 3개(`전체`·`성공`·`실패`, 48 dp 터치·8 dp 간격·선택 시 2 dp 강조 테두리)를 추가했습니다. 선택은 `ui` prefs `update_history_filter`에 저장되어 회전·테마·언어 전환에도 유지되고, **기록이 0건이면 칩을 숨기며 남은 pref도 정리**, **[기록 비우기]** 시 `전체`로 초기화합니다. 좁은 창(360–480 dp)에서는 `FlowLayout`으로 칩이 다음 줄로 흐릅니다. 고른 필터에 기록이 없으면 `update_filter_empty_ok`/`update_filter_empty_fail` 안내를 보여 주고, 요약 줄과 다음 행동 콜아웃은 저장된 전체 기록 기준을 유지합니다.
- **업데이트 카드 `[진단 복사]`/`[진단 공유]` (`UpdateHistory.diagnostics`/`cleanLine`/`clipReport`, `MainActivity.buildUpdateDiagnostics`/`copyUpdateDiagnostics`/`shareUpdateDiagnostics`, `Lang`)** — 앱 버전 · 마지막 확인(시각·성공/실패·분류 사유) · 최신 버전(새 버전 있음/최신) · APK 크기(십진 KB/MB) · 받아 둔 업데이트 · 설치 서명 키 지문 · 확인 기록 최대 5줄을 담은 보고서를 만듭니다. 각 값은 ANSI/제어/FORMAT 문자와 줄바꿈을 제거해 200자 이내로, 보고서 전체는 2,000자(서로게이트 안전)로 제한하며 원본 로그·dumpsys·화면 문구는 포함하지 않습니다. `[진단 복사]`는 복사 성공 여부에 따라 `update_diag_copied_toast`/`guide_ps_copy_failed` 토스트를 구분하고, `[진단 공유]`는 `ACTION_SEND`(`text/plain`, **새 권한 0개**, `update_diag_share_chooser`)로 보내며 공유 화면을 못 열면 같은 보고서를 클립보드에 복사하고 `share_unavailable_copied`/`share_unavailable_failed`로 결과를 알립니다. 두 버튼은 전폭 버튼 열(`Views.buttonColumn`)에 놓아 360/600 dp에서 긴 러시아어·태국어 라벨도 한 줄에 들어갑니다.
- **교차 패치 (`PadFont v1.3.7` · `PayCal v0.5.3` · `NextStop v0.1.28`)** — ① `AppUpdater.sha256Digest`: API asset `digest`는 `sha256:<64 hex>` 또는 맨 64-hex만 소문자 64-hex로 정규화하고 **`sha512:`/`md5:`/`sha1:` 등 다른 알고리즘은 거부**합니다(`parseReleaseJson`에서 빈 값으로 버림, `expectedSha`에서도 거부). ② `AppUpdater.parseSha256Text`: `.sha256` 자산을 정규식 "첫 64-hex 토큰" 대신 **엄격 줄 파서**로 읽어(`<hex>  <파일>`·`*<파일>`, CR/LF/U+2028/U+2029·BOM 처리) 서로 다른 해시·줄에 박힌 다른 해시·65-hex 깨진 줄을 거부합니다(`expectedSha`·`reconcileSha` 공용). ③ `AppUpdater.parseReleaseJson` 엄격 타입: `tag_name`은 문자열+`isValidVersion` 통과한 버전, `name`/`body`/`html_url`은 문자열 또는 null, `prerelease`/`draft`는 실제 JSON Boolean, `assets`는 배열, 자산 `name`/`browser_download_url`/`digest`는 문자열·`size`는 숫자 또는 ASCII 정수 문자열만 허용(타입이 틀린 자산은 버림). ④ JSON 파서 `MAX_DEPTH = 64` 확인(63중첩 통과·64중첩 거부·`StackOverflowError` 방어를 회귀 테스트로 고정). ⑤ `AccordionPrefs` + `MainActivity.cleanOrphanAccordionPrefs`: `sectionAccordion` 18개 섹션(홈 5·설정 6·가이드 7) 화이트리스트로 `open.*`/`help.*` 고아 키와 Boolean이 아닌 손상 키만 `onCreate`에서 정리(`lang`·테마·업데이트 pref는 불변). ⑥ `UpdateCenter.latestVersion`이 저장된 `latest_version`을 `AppUpdater.isValidVersion`으로 검증해 손상·변조 값을 빈 값으로 읽음. ⑦ 실제 GitHub 302 `Location`(943자) 통과·1,378,458 B 다운로드·API digest/`.sha256`/다운로드 SHA-256 일치를 라이브 확인.
- **심층 감사 수정 5건** — ① `Views.FlowLayout`의 `UNSPECIFIED` 폭 측정이 0으로 clamp되던 버그 수정 및 `LAYOUT_DIRECTION_RTL` 미러링, ② 진단 보고서 값 전부 `Diagnostics.clean`/`clip`로 정제(ANSI·제어·FORMAT·줄바꿈 제거), ③ 원격 릴리스 JSON의 비문자열 값 강제 변환 차단(위 엄격 타입), ④ `.sha256` 텍스트 파서 variant(첫 64-hex 추출)를 엄격 줄 파서로 봉쇄, ⑤ 아코디언 고아/손상 pref의 실제 정리 경로 추가. 접근성(칩 48 dp·선택 상태 설명·진단 버튼 설명·360/600 dp 1.15× 라벨 예산)을 테스트로 고정했습니다.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` v1.0.8(`a575ee8`), `ColorGoogle` 17.0.1-reconnect.1(`2388dfb`), `coogle` v1.6.1(`797856b`), `OPD2515_CST` v0.6.0-beta2(`6df27c2`) 새 커밋·릴리스 없음 · OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10, 2026-12-16, 2026-12-01 보안 패치) 그대로이며 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 신규 UI 문자열 21개(`update_filter_all`, `update_filter_empty_ok`, `update_filter_empty_fail`, `a11y_chip_selected`, `update_diag_copy_btn`, `update_diag_share_btn`, `update_diag_copy_a11y`, `update_diag_share_a11y`, `update_diag_copied_toast`, `update_diag_share_chooser`, `update_diag_title`, `update_diag_app`, `update_diag_last`, `update_diag_latest`, `update_diag_latest_newer`, `update_diag_latest_current`, `update_diag_apk_size`, `update_diag_pending`, `update_diag_signer`, `update_diag_history`, `update_diag_never_checked`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.9.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.9` (`versionName="1.3.9"`, `versionCode="59"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.9` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,378,458 bytes · 1,378.46 KB · 약 1.38 MB · SHA-256 `ad20a961ad6e535a60fa7a99b3334915f08704a394a6262c5e0d833f0a6f67eb`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,060(+49, 신규 `twentyEighthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,348체크
- 릴리스 노트: [docs/releases/v1.3.9.md](docs/releases/v1.3.9.md)

## 변경점 (v1.3.8)

- **최근 비교 요약 [공유] (`MainActivity.shareCompareHistorySummary`, `Lang`)** — 최근 비교 기록의 **[요약 복사]** 옆에 **[공유]**(`cmp_hist_share_btn`, 접근성 설명 `cmp_hist_share_a11y`) 버튼을 추가해, 같은 구조 요약(`Practice.historyExportText` — Compare 필드와 Lang 키만 사용, 최신 5건, 2,000자 상한, 원본 로그·화면 문구 없음)을 OS 공유 시트(`Intent.ACTION_SEND`, `text/plain`, `EXTRA_SUBJECT`/`EXTRA_TEXT`, `Intent.createChooser`)로 다른 앱에 보냅니다. **새 권한 0개**(권한 5개 유지). 공유할 기록이 없으면 `cmp_hist_share_empty` 토스트, 공유 화면을 열지 못하면(`RuntimeException`) 클립보드에 복사하고 `share_unavailable_copied`/`share_unavailable_failed` 토스트로 결과를 정직하게 알립니다. 릴리스 페이지 [공유]의 폴백 토스트도 "브라우저를 열 수 없어…" 대신 같은 공유 폴백 문구로 정정했습니다.
- **업데이트 확인 기록 실패별 다음 행동 안내 (`UpdateHistory.nextActionKey`/`nextAction`, `Lang`)** — 가장 최근 확인이 실패했을 때 그 사유에 맞는 한 줄 다음 행동을 경고 콜아웃(`update_next_title` = 다음 행동)으로 보여 줍니다: **오프라인**(`update_next_offline`: 인터넷 연결 확인 후 다시 확인) · **HTTP 403**(`update_next_http_403`: 15분 뒤 재확인 또는 릴리스 페이지에서 직접 받기) · **시간 초과**(`update_next_timeout`: 연결 확인 후 다시 확인). 그 밖의 사유·성공에는 붙이지 않습니다.
- **확인 기록 실패 사유 개수 요약 한 줄 (`UpdateHistory.summaryLine`, `Lang`)** — 확인 기록 3줄 위에 `성공 {1} · 실패 {2}`(`update_hist_summary`) + 실패 사유별 횟수(`HTTP 403 (한도 초과·접근 거부) ×2, 오프라인 ×1`)를 한 줄로 요약합니다(기록이 3건뿐이라 필터 칩 대신 한 줄 요약을 택해 360 dp에서 카드가 길어지지 않게 했습니다). 사유 라벨은 기존 `reasonLabel`을 재사용합니다.
- **교차 패치 (`NextStop v0.1.27` · `PadRemote v0.1.25` · `PayCal v0.5.2`)** — ① `UpdateCenter.startCheck`: 실패 경로·성공 경로·예외 경로의 모든 prefs 쓰기를 `try/catch (RuntimeException)`으로 감싸 손상된 prefs에서 쓰기가 던져도 `CHECK.complete()`가 항상 실행되게 했습니다(확인 슬롯 영구 잠금 방지). 성공 경로 도중 예외가 나면 `ok/release/newer`를 초기화해 `ok=true`와 오류가 섞인 결과를 넘기지 않습니다. ② `AppUpdater.canonicalReleaseTag` + `fallbackRelease`: `/releases/latest` 리다이렉트에서 읽은 태그가 정규 소문자 `v<버전>`이 아니면(`1.3.8`, `V1.3.8`, `vv1.3.8`, 잡문자 등) 릴리스를 만들지 않습니다 — 예전에는 다운로드 허용 규칙(`releaseDownloadPath`)이 거부할 URL을 만들어 "확인 성공 → 다운로드 실패"가 됐습니다. `releaseDownloadPath`도 같은 규칙을 공유합니다. ③ `UpdateHistory.MAX_AT_MS`(=`MAX_TIME_MS` 별칭) 상한을 명시하고 `"at":1e300`·`1e309`·거대 정수가 거절됨을 테스트로 고정했습니다. ④ 마지막 확인이 실패하면 예전에 성공해 남은 최신 버전 정보로 **"최신 버전입니다"**를 표시하지 않고 정제한 오류(`cleanUpdateError`, 빈 값은 `update_error_unknown`)를 먼저 보여 줍니다.
- **심층 감사 수정 5건** — ① `MainActivity` 생성·재개·렌더 경로의 진단 prefs(`diag_tile`·`diag_bar`·`diag_last_ms`·`practice_compare`·`practice_compare_history`), `notif.asked`, `last_trigger` 직접 typed 읽기를 `safeStringPref`/`safeLongPref`/`safeBoolPref`로 교체하고, 이 헬퍼들과 `UpdateCenter.safe*Pref`의 `getAll()` 호출도 `try/catch RuntimeException` 스냅샷으로 감쌌습니다(손상 prefs에서 `ClassCastException` 크래시 방지). ② `Views.sectionAccordion`이 렌더마다 읽는 `open.*`/`help.*` 불리언을 `prefBool`(타입 안전)로 교체. ③ `TriggerRunner.trigger` 워커의 `last_trigger_ms` 직접 `getLong`이 손상 값에서 `ClassCastException`을 내면 `MAIN.post` 콜백이 오지 않아 화면이 "실행 중"에 잠기던 문제 → 방어적 읽기 + `record()` 예외 가드로 콜백 보장. ④ `WatcherService.isWanted`/`resumeAfterBootIfWanted`의 `watch_on`·`watch_boot` 직접 읽기를 try/catch로 감싸 "원하지 않음"으로 처리. ⑤ 공유 폴백 토스트 문구 정정(위).
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` v1.0.8(`a575ee8`), `ColorGoogle` 17.0.1-reconnect.1(`2388dfb`), `coogle` v1.6.1(`797856b`), `OPD2515_CST` v0.6.0-beta2(`6df27c2`) 새 커밋·릴리스 없음 · OPD2515 중국 최신은 `OPD2515_17.0.2.300(CN01)`(C.10, 2026-12-16 공개, 2026-12-01 보안 패치) 그대로이며 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 신규 UI 문자열 13개(`cmp_hist_share_btn`, `cmp_hist_share_a11y`, `cmp_hist_share_chooser`, `cmp_hist_share_subject`, `cmp_hist_share_empty`, `share_unavailable_copied`, `share_unavailable_failed`, `update_hist_summary`, `update_next_title`, `update_next_offline`, `update_next_http_403`, `update_next_timeout`, `update_error_unknown`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.8.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.8` (`versionName="1.3.8"`, `versionCode="58"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.8` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,370,266 bytes · 1,370.27 KB · 약 1.37 MB · SHA-256 `e8038e3751cad17251471758ca28246d3670f191dde5f9544ba60231990c2835`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 2,011(+27, 신규 `twentySeventhRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,299체크
- 릴리스 노트: [docs/releases/v1.3.8.md](docs/releases/v1.3.8.md)

## 변경점 (v1.3.7)

- **최근 비교 5건 구조 요약 복사 (`Practice.historyExportText`/`EXPORT_MAX_CHARS`, `MainActivity.copyCompareHistorySummary`, `Lang`)** — 최근 비교 기록 아래 **[요약 복사]**(`cmp_hist_copy_btn`) 버튼을 추가해 최신순 최대 5건을 제목(`cmp_export_title`) + 번호별 `historyLine` + 단계별 `historyDetailLines`로 조립한 텍스트로 클립보드에 복사합니다. 구조 `Compare` 값과 Lang 키만 사용해 원본 로그·화면 문구·덤프 출력은 절대 포함하지 않으며 길이 상한(2,000자, 서로게이트 안전)을 둡니다. `copyWithToast`로 성공(`cmp_hist_copied_toast`)·실패(`cmp_hist_copy_failed`) 토스트를 구분합니다.
- **[상태 다시 확인] Google 앱 동결(`google_frozen`) 강조 (`StatusCheck.compareStatusFrozen`/`compareStatusLine`, `Views.emphasizeLastLine`, `MainActivity`)** — `su=1`·`google_frozen=1`이면 상태 다시 확인 줄이 `⚠ Google 앱 동결 · 상태 다시 확인 {시각}: {배지} · {요약}`(`cmp_status_recheck_frozen`) 형식이 되고, 카드 본문 마지막 줄을 `SpannableString` 경고 색(`op_warning`)·굵게 표시합니다(`ForegroundColorSpan` + `StyleSpan(BOLD)`).
- **교차 패치 (`SmoothOS v0.4.6` · `PadRemote v0.1.24` · `PadFont v1.3.5` · `NextStop v0.1.26`)** — ① `AppUpdater.releaseDownloadPath`: github.com 다운로드 경로를 `/WaraGe/PadCTS/releases/download/<tag>/<asset>` 정확히 두 세그먼트로 바인딩(소문자 `v<버전>` 태그 + 그 버전의 `PadCTS-<ver>.apk`/`.apk.sha256`만), `api.github.com` 다운로드는 이 저장소 `/releases` 엔드포인트만 허용. ② 새 순수-Java `UpdateHistory`(최대 3건·사유 120자·원본 4,096자·연도 3000 상한): 확인 결과마다 성공/실패·시각·정제 사유를 `check_history`에 기록, 업데이트 카드에 3줄 + `[기록 비우기]` 건수 확인 창(`update_history_*`), 실패 사유 분류 7종(오프라인·시간 초과·HTTP 403·기타 HTTP·TLS·응답 형식·요청 차단). ③ 실제 GitHub 302 `Location`(941자 서명 쿼리) 통과·1,366,170 bytes 다운로드·`.sha256`/API `digest` 일치를 라이브 검증(비인증 API 403 시 `/releases/latest` 302 폴백 경로 포함).
- **심층 감사 수정 4건** — ① `UpdateCenter`의 모든 pref 읽기를 `getAll()` `instanceof` 타입 안전 헬퍼(`safeStringPref`/`safeBoolPref`/`safeLongPref`)로 교체해 타입 불일치 `ClassCastException` 방지, ② 업데이트 오류 문구를 저장(`Diagnostics.clip(..., 220)`)·표시(`UpdateHistory.sanitizeError`)에서 정제, ③ `Practice.Compare.decode`에 시각 상한 `MAX_TIME_MS`(연도 3000) 적용·`Practice.clock` 범위 밖 `--:--:--`, ④ `UpdateHistory.parse`/`sanitizeError` 경계 검증·새 버튼 라벨 360/600 dp 1.15× 예산 확인.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` v1.0.8(`a575ee8`), `ColorGoogle` 17.0.1-reconnect.1(`2388dfb`), `coogle` v1.6.1(`797856b`), `OPD2515_CST` v0.6.0-beta2(`6df27c2`) 새 커밋·릴리스 없음 · OPD2515 최신 `OPD2515_17.0.2.300(CN01)`(C.10) · 임시 루팅 호환 미확인으로 현 `17.0.1.201(CN01)` 유지 안내.
- 신규 UI 문자열 23개(`cmp_hist_copy_btn`, `cmp_hist_copy_a11y`, `cmp_hist_copied_toast`, `cmp_hist_copy_failed`, `cmp_export_title`, `cmp_status_recheck_frozen`, `update_history_title`, `update_hist_ok`, `update_hist_fail`, `update_history_clear_btn`, `update_history_clear_a11y`, `update_history_clear_title`, `update_history_clear_body`, `update_history_clear_positive`, `update_history_clear_negative`, `update_history_cleared_toast`, `update_reason_offline`, `update_reason_timeout`, `update_reason_http_403`, `update_reason_http`, `update_reason_tls`, `update_reason_bad_response`, `update_reason_blocked`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.7.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.7` (`versionName="1.3.7"`, `versionCode="57"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.7` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,366,170 bytes · 1,366.17 KB · 약 1.37 MB · SHA-256 `1e5d92720d7da434112c608932aafbc60f6f5f94594cfc9f1d5b7a9c7905bc84`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,984(+28, 신규 `twentySixthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,272체크
- 릴리스 노트: [docs/releases/v1.3.7.md](docs/releases/v1.3.7.md)

## 변경점 (v1.3.6)

- **`not_open` 배터리 최적화(앱 빠른 동결 예외) 바로가기 (`Practice.SHORTCUT_BATTERY`/`extraShortcutId`/`extraShortcutLabelKey`, `MainActivity.openCompareBatterySettings`, `Lang`)** — Google 화면이 안 열린 `not_open` 결과에서 기존 [호출 설정 점검] 옆에 **[배터리 최적화 설정 열기]**(`cmp_battery_btn`)를 전용 줄로 추가했습니다. `BackgroundSettings.ACTION_BATTERY_OPTIMIZATION`(권한 불필요) 목록을 열고, 인텐트 실패(`ActivityNotFoundException`·`SecurityException`·`RuntimeException`) 시 앱 정보 화면·안내 토스트로 안전하게 폴백합니다. 사유 코드 없는 레거시 기록의 호출 성공·`SCREEN_NOT_OPENED`도 같은 버튼을 제공합니다.
- **최근 비교 기록 펼침 상세 (`Practice.historyDetailLines`, `Views.tapRow`, `MainActivity`)** — 최근 비교 기록 5줄을 누를 수 있는 48 dp 행으로 바꿔, 항목을 누르면 입력 인식(시각·판정)·호출 요청(성공/실패·ms·경로)·화면 열림·저장된 사유 코드+사유·`no_focus` 시도 횟수를 단계별로 펼쳐 보여 줍니다. 한 번에 한 항목만 펼치고(`practiceHistoryExpanded`), 목록 축소 시 보정, 새 비교 시 초기화합니다. 구조 `Compare` 값과 Lang 키만 사용하며 원본 로그·화면 문구·덤프 출력 저장은 그대로 금지입니다. TalkBack 상태 설명(`a11y_expanded`/`a11y_collapsed`)·polite 라이브 리전·장식 chevron 숨김을 적용했습니다.
- **[상태 다시 확인] 결과 자동 반영 (`StatusCheck.compareStatusLine`, `Practice.appendStatusLine`, `MainActivity`)** — 명시적 상태 재점검이 끝나면 `상태 다시 확인 <시각>: <N/7 준비됨> · <상태 요약>` 줄을 비교 요약 문장 아래에 자동으로 붙입니다. `practice_compare_status_at`·`practice_compare_status_key`로 현재 `Compare.encode()` 레코드와 묶어 저장해 재생성 뒤 복원하고, 새 비교·다른 레코드 로드 시 제거합니다. 상태 읽기 실패 시에는 줄을 붙이지 않습니다.
- **교차 패치 (`PayCal v0.5.0` · `NextStop v0.1.25` · `PadRemote v0.1.23`)** — `update_notes_version`·`update_sha_apk` 키를 추가: 새 버전이 없으면 두 토글의 열림 상태와 버전/APK 키를 `contains()`로 정리, 버전이 바뀌면 `update_notes_open` 제거 후 새 버전 기록(노트가 비어도 버전 기록), 대기 APK·64-hex SHA-256이 없거나 APK 파일명이 바뀌면 `update_sha_open` 제거·새 파일명 기록. `summarizeBody` `#` 제거 선형화(200,000개 hostile 본문)·`boundaryHapticDue` `Long.MIN_VALUE`/역행 오버플로 가드·실제 GitHub 302 `Location`(943자) 통과를 확인했습니다.
- **심층 감사 수정 5건** — ① `Practice.MAX_ENCODED_LEN = 128`·`decodeHistory` 전체 길이 상한으로 거대·손상 pref를 `split` 전에 거절, ② 업데이트 토글 pref를 `getAll()` `instanceof`로 읽는 `safeStringPref`/`safeBoolPref`/`safeLongPref`로 `ClassCastException` 방지, ③ 히스토리 행 48 dp 터치·포커스·TalkBack 상태·라이브 리전·4줄 줄바꿈, ④ 펼침 인덱스 축소 보정·새 비교 시 초기화, ⑤ `openCompareBatterySettings` 인텐트 예외 안전 폴백.
- **동향 (2026-12-29 재확인)** — `ColorOS-Assistant-Restore` `a575ee8`(v1.0.8), `ColorGoogle` `2388dfb`(17.0.1-reconnect.1), `coogle` `797856b`(v1.6.1), `OPD2515_CST` `6df27c2`(v0.6.0-beta2) 변동 없음 · `ember` v1.5.0(12-26) · OPD2515 최신 `OPD2515_17.0.2.300(CN01)`(C.10, 12-16 공개)이며 커뮤니티가 17.0.2.300 커널·ARB와 임시 루팅 호환을 미확인으로 보아 확인 전 업데이트 자제 안내를 GUIDE에 반영.
- 신규 UI 문자열 7개(`cmp_battery_btn`, `cmp_hist_detail_input`, `cmp_hist_detail_call`, `cmp_hist_detail_screen`, `cmp_hist_detail_reason`, `cmp_hist_reason_none`, `cmp_status_recheck`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.6.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.6` (`versionName="1.3.6"`, `versionCode="56"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.6` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,362,074 bytes · 약 1.36 MB · SHA-256 `c7f901a68655c8e3db16700edaf9527bfd72965bca135cecc3c4408270882135`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,956(+29, 신규 `twentyFifthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,244체크
- 릴리스 노트: [docs/releases/v1.3.6.md](docs/releases/v1.3.6.md)

## 변경점 (v1.3.5)

- **비교 실패 사유별 1탭 바로가기 (`Practice.shortcutId`/`shortcutId(Compare)`/`shortcutLabelKey`, `MainActivity.onCompareShortcut`, `Lang`)** — 비교가 실패한 결과 요약 아래에 사유에 맞는 버튼이 하나 붙습니다: `not_open`·`call`·`google` → **[호출 설정 점검]**(`cmp_shortcut_setup`, HOME의 SETUP 아코디언을 펼치고 `home.setup` 태그 블록으로 스크롤), `permission`·`probe` → **[상태 다시 확인]**(`cmp_shortcut_status`, 읽기 전용 상태 재점검), `cooldown` → **[잠시 후 다시 비교]**(`cmp_shortcut_retry`, 남은 2.5초 간격이 끝날 때까지 비활성·종료 시 자동 재렌더), `lock`·`screen_off` → **[다시 비교]**(`cmp_retry_btn`). 성공에는 바로가기 없음. v1.3.0~v1.3.1의 사유 코드 없는 기록은 호출 실패→호출 설정, 호출 성공·화면 미확인→상태 확인으로 안내합니다.
- **최근 비교 결과 히스토리 요약 (`Practice.HISTORY_MAX = 5`/`pushHistory`/`encodeHistory`/`decodeHistory`/`historyLine`, `MainActivity`)** — 비교가 끝날 때마다 diag prefs `practice_compare_history`에 최신순 최대 5건을 구조 기록(`Practice.Compare`의 숫자·코드·경로 id)만 저장하고, 진단 카드의 비교 요약 아래에 `최근 비교 기록`(`cmp_history_title`)과 한 줄 요약(`cmp_hist_line`, `cmp_hist_call_ok`/`cmp_hist_call_fail` + 기존 화면 상태 키)을 표시합니다. 원본 로그·화면 문구·dumpsys 출력은 저장하지 않으며, 최신 1건은 기존 `practice_compare`와 하위 호환이고, 배경 스레드 저장 시 저장 문자열에서 히스토리를 다시 읽어 목록을 공유하지 않습니다. 새 판정 연습을 시작해도 히스토리는 유지됩니다.
- **업데이트 카드·팝업 마감** — ① `AppUpdater.isValidAssetSize`/`cleanAssetSize`: 자산 `size`가 1…`MAX_APK_BYTES`(20,971,520 bytes)일 때만 허용하고 `Asset` 생성자에서 0·음수·`1e30`(→`Long.MAX_VALUE`)·상한 초과를 0(알 수 없음)으로 거부, `UpdateCenter.latestApkSize`도 저장 값을 같은 규칙으로 정제. ② `MainActivity.copyToClipboard`: null·빈 문자열을 먼저 거부하고 `ClipboardManager`/`ClipData` null·RuntimeException에서 `false` 반환, 브라우저·공유 창 폴백 3곳의 토스트가 복사 성공 여부에 따라 `guide_link_unavailable_toast`/`guide_ps_copy_failed`를 고름. ③ pref 위생: 새 버전이 없으면 `update_notes_open`을, 검증된 대기 APK·64-hex SHA-256이 없으면 `update_sha_open`을 지워 다음 릴리스가 접힌 상태로 시작.
- **교차 패치 (`SmoothOS v0.4.4` · `PadGuard v0.2.9` · `PadRemote v0.1.22`)** — `AppUpdater.isAllowedDownloadUrl`은 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치만 허용(`raw.`·`user-images.`·하위 도메인·`…evil.com` 거부)하고 `DOWNLOAD_URL_MAX = 2048` 상수를 유지, `releasePageUrl`/`isAllowedReleasePageUrl`은 `hasSafePath`로 `.`/`..`/`%2e%2e` 점 세그먼트를 거부하고 고정 최신 페이지로 폴백, `startCheck`는 예상 못 한 `Throwable`에서도 `last_check_ms`·`last_ok=false`·`last_error` 기록. `Lang.f` 단일 패스(`format(t(...), args)`)와 `Lang.row` `LinkedHashMap` O(1) 조회·중복 키 0·20,000회 호출 속도를 테스트로 확인. 실제 `v1.3.5` 자산 302 `Location`(943자 서명 쿼리) 라이브 통과 확인.
- **심층 감사 수정 5건** — ① `Practice.packageNamed` 왼쪽 경계 누락: 이름이 Google 패키지로 **끝나는** 다른 앱 패키지(`evilcom.google.android.googlequicksearchbox/.Main`)를 `SCREEN_OPENED`로 오인하던 문제(앞 문자도 구분자여야 통과, `:interactor` 스푸핑도 거부), ② 복사 실패를 성공으로 안내하던 폴백 토스트, ③ null/빈 클립보드 복사가 `true`를 반환하던 문제, ④ 원격 자산 크기 무검증(0·음수·`1e30`·상한 초과), ⑤ 새 버전/대기 APK가 없어도 남던 `update_notes_open`/`update_sha_open` 상태 누수.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` `a575ee8`(v1.0.8), `ColorGoogle` `2388dfb`(12-08), `coogle` `797856b`(v1.6.1, 12-26), `OPD2515_CST` `6df27c2`(12-11) 최신 커밋·릴리스 변동 없음.
- 신규 UI 문자열 7개(`cmp_shortcut_setup`, `cmp_shortcut_status`, `cmp_shortcut_retry`, `cmp_history_title`, `cmp_hist_line`, `cmp_hist_call_ok`, `cmp_hist_call_fail`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.5.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.5` (`versionName="1.3.5"`, `versionCode="55"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.5` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,357,978 bytes · 약 1.36 MB · SHA-256 `d84331892846c8e558f875fb9ab1b5eee85ba56dc8ac09f399cc6cd474a626eb`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,927(+41, 신규 `twentyFourthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,215체크
- 릴리스 노트: [docs/releases/v1.3.5.md](docs/releases/v1.3.5.md)

## 변경점 (v1.3.4)

- **비교 실패 사유 `not_open` 분리 (`Practice.FAIL_NOT_OPEN`, `failCodeForScreen`, `Lang`, `MainActivity`)** — 화면이 "안 열림"으로 명확히 판정된 `SCREEN_NOT_OPENED`가 `probe`("화면 포커스 확인 불가")로 저장되던 것을 `not_open` 코드와 6개 언어 라벨(`cmp_fail_not_open` — "사유: Google 화면이 열리지 않음")로 분리했습니다. `probe`는 포커스를 못 읽은 `SCREEN_UNKNOWN` 전용이고, dumpsys 권한 거부는 화면 상태와 무관하게 `permission`이 우선입니다. `not_open`은 호출이 실행된 결과라 [다시 비교] 대상이 아니며 10필드 기록 `|not_open|0`이 왕복하고 8·9필드 기록도 호환됩니다.
- **업데이트 카드 마무리 (PayCal v0.4.8 교차 패치)** — `[릴리스 페이지 열기]` 옆에 **[주소 복사]**·**[공유]**(`ACTION_SEND` 선택 창) 버튼을 추가했습니다. 둘 다 누를 때 `AppUpdater.isAllowedReleasePageUrl`을 다시 검증하고 공유 창을 못 열면 주소를 복사합니다. 600 dp에서 세 버튼을 한 줄에 넣으면 글자 폭이 약 130 dp로 줄어 1.15× 러시아어가 잘리므로 `[릴리스 페이지 열기]`는 자기 줄, `[주소 복사]`·`[공유]`는 둘째 줄(버튼당 약 216 dp)로 나눴습니다. 카드에 `릴리스 페이지: <주소>` 줄 추가. 대기 APK의 전체 64자 SHA-256은 기본 짧은 형식(`6a9e1decd4e6…`)으로 보이고 **[SHA-256 전문 보기] / [SHA-256 접기]** 토글(ui prefs `update_sha_open`)로 펼칩니다.
- **교차 패치 (`SmoothOS v0.4.3`)** — ① `TabBarMotion.boundaryHapticDue`: 경계 햅틱 45 ms 스로틀을 함수로 옮기고 `nowMs < lastTickMs` 선검사로 시계 역행·뺄셈 오버플로를 막음(`LiquidGlassTabBar.track`). ② `TabBarMotion`의 `slotWidth`·`slotCenter`·`indicatorLeft`·`indicatorWidth`에 NaN/±∞ fail-closed 가드 추가. ③ `AppUpdater.summarizeBody`의 `#` 제거를 인덱스 한 번 훑기로 선형화(200,000개 `#` 줄 O(n²) → 선형). ④ `UpdateCenter.installedSignerFingerprint`가 성공한 지문을 프로세스 수명 동안 캐시(실패·빈 값은 캐시 안 함). ⑤ `DOWNLOAD_URL_MAX = 2048`·정확 자산 호스트·`downloadBytes` 홉 정책 유지, 실제 v1.3.4 자산 302 `Location` 라이브 통과 확인.
- **심층 감사 수정 6건** — ① `SCREEN_NOT_OPENED`가 `probe`로 뭉뚱그려지던 문제, ② `summarizeBody` 이차 시간 `#` 제거, ③ `TabBarMotion` 기하 헬퍼 4곳의 비유한 입력, ④ `UpdateCenter.pendingSha`가 64-hex가 아닌 저장 값도 "SHA-256 일치"로 보여 주던 문제(`AppUpdater.isSha256Hex` 검증·소문자 정규화), ⑤ 경계 햅틱 시계 역행 오버플로, ⑥ 3버튼 한 줄의 600 dp·1.15× 잘림 위험.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` `a575ee8`(v1.0.8, 10-12), `ColorGoogle` `2388dfb`(12-08), `coogle` `797856b`(v1.6.1, 12-26), `OPD2515_CST` `6df27c2`(12-11) 최신 커밋·릴리스 변동 없음.
- 신규 UI 문자열 8개(`cmp_fail_not_open`, `update_sha_more`, `update_sha_less`, `update_copy_url_btn`, `update_share_btn`, `update_url_copied_toast`, `update_share_chooser`, `update_release_url`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.4.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.4` (`versionName="1.3.4"`, `versionCode="54"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.4` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,353,882 bytes · 약 1.35 MB · SHA-256 `3b02619b71343948afaf4c381b105be3a7c80afd60f9485a1d0ba9b9e7597c94`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,886(+31, 신규 `twentyThirdRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,174체크
- 릴리스 노트: [docs/releases/v1.3.4.md](docs/releases/v1.3.4.md)

## 변경점 (v1.3.3)

- **비교 다시 해보기 — 쿨다운·잠금·화면 꺼짐 실패 후 재시도 (`Practice.retryableFailCode`/`canRetryCompare`, `MainActivity`)** — 마지막 비교가 호출을 시도조차 못 한 이유(`cooldown`·`lock`·`screen_off`)로 실패했을 때만 같은 판정 연습 안에서 **[다시 비교]** 버튼(`cmp_retry_btn`/`cmp_retry_caption`)을 다시 보여 주고 재시도합니다. 성공·`probe`·`permission`·`google`·`call` 실패는 기존처럼 연습당 1회이며 새 연습이 리셋합니다.
- **두 프로브 모두 `no_focus`일 때 시도 횟수 표시 (`Practice.Compare.probeNoFocus`)** — 0.7초·1.4초 프로브가 모두 `SCREEN_UNKNOWN` + `no_focus`이면 10번째 필드에 횟수(0~2)만 저장하고 카드에 `cmp_probe_tries`("화면 포커스 확인 {1}회 시도 — 포커스 줄을 읽지 못했어요(no_focus)")를 polite 라이브 리전으로 표시합니다. 8·9필드 기록 하위 호환.
- **`AppUpdater` `DOWNLOAD_URL_MAX = 2048` + 정확 자산 호스트 (SmoothOS v0.4.2 교차 패치)** — 모든 URL 검증기가 2048자 상수를 사용하며 실제 GitHub 302 `Location`(약 941자 서명 쿼리) 통과·2048/2049 경계를 라이브·테스트로 고정합니다. 다운로드 호스트는 `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치만 허용(`raw.`/`evil.githubusercontent.com` 거부).
- **`LiquidGlassTabBar` 드래그 시작 이중 햅틱 방지 (`wasDragging`) + 무한대 방어 (PadFont v1.3.1 · NextStop v0.1.23 교차 패치)** — ACTION_DOWN의 잡기 `CLOCK_TICK` 직후 첫 MOVE가 드래그를 시작하며 경계 틱을 한 번 더 울리지 않게 첫 MOVE를 건너뛰고, 같은 칸 무진동(`crossedBoundary`)·45 ms 스로틀·다중 터치·바 밖 떼기 방어는 유지합니다. `TabBarMotion`의 모든 기하 규칙과 DOWN 좌표가 무한대를 fail-closed로 처리합니다.
- **숫자·투명도 칸 입력 초안 (`GlassOpacity.draftText`)** — 공백을 먼저 trim한 뒤 숫자·부호·`.`·`%`·공백만 남기고 4자(`DRAFT_MAX_TEXT`)로 자릅니다. `-0`·`-000`·`+5`는 `INPUT_NOT_NUMBER`로 거부되고, 초안 복원은 `TextWatcher` 부착 전에 `setText`되어 콜백을 호출하지 않음을 테스트로 고정했습니다.
- **심층 감사 수정 3건** — ① 사전 거부 실패(화면 꺼짐·잠금·su 없음·Google 불가)가 2.5초 쿨다운을 시작하던 문제(`Practice.startsCooldown`, `TriggerRunner.record`에서 성공/`call` 실패만 기록), ② `Lang.format`을 단일 패스 치환으로 바꿔 인자 값 속 `{2}` 같은 자리표시자가 재확장되던 템플릿 주입 수정, ③ `UpdateCenter.startCheck` 예외 경로에서도 `last_check`/`last_ok=false`/`last_error` 기록.
- **동향 (2026-12-29 재확인 — 변동 없음)** — `ColorOS-Assistant-Restore` `a575ee8`(10-12, v1.0.8), `ColorGoogle` `2388dfb`(12-08), `coogle` `797856b`(12-26, v1.6.1), `OPD2515_CST` `6df27c2`(12-11) 최신 커밋 변동 없음.
- 신규 UI 문자열 3개(`cmp_retry_btn`, `cmp_retry_caption`, `cmp_probe_tries`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.3.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.3` (`versionName="1.3.3"`, `versionCode="53"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.3` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,353,882 bytes · 약 1.35 MB · SHA-256 `6a9e1decd4e6862b2ec7e61c8ba9cc9deac621d6f5660cb546c3557ee5da12e2`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,855(신규 `twentySecondRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,143체크
- 릴리스 노트: [docs/releases/v1.3.3.md](docs/releases/v1.3.3.md)

## 변경점 (v1.3.2)

- **화면 열림 판정 정확도 보강 (`Practice.screenProbe`, `Commands.screenProbeScript`, `CtsRepository.probeScreen`, `MainActivity`)** — `Practice.screenState`의 단순 "어느 포커스 줄이든 Google/Gemini 패키지가 보이면 열림" 규칙을 **`mCurrentFocus` → `mFocusedApp` → resumed activity** 우선순위로 바꿨습니다. `mFocusedApp`이 뒤늦게 Google을 가리키고 있어도 실제 포커스 창이 다른 앱이면 `SCREEN_NOT_OPENED`로 정직하게 판정하고, 앞 신호가 `null`일 때만 다음 신호로 내려갑니다. 포커스 줄을 하나도 못 읽었을 때만 보조 단서 — **Google/Bard 창 블록의 가시 상태**(`isVisible=true`/`reportedVisible=true`/`mViewVisibility=0x0`)와 **Google `:interactor` 프로세스**(`ps -A`) — 가 **둘 다** 확인되면 열림으로 인정하고, 한쪽만이면 추측하지 않고 `SCREEN_UNKNOWN`으로 둡니다. 패키지 경계 검사로 `...googlequicksearchbox2/...` 같은 비슷한 이름을 오인하지 않으며, `Practice.ScreenProbe`가 `reason`(`""`/`empty`/`permission`/`no_focus`)도 돌려줍니다. 프로브 스크립트는 기존 grep 두 줄을 유지한 채 `dumpsys window windows` 창 블록(최대 12줄)과 `ps -A` `:interactor` 줄(최대 2줄)만 추가한 읽기 전용 명령입니다.
- **비교 실패 사유 코드 (`Practice.Compare.failCode`, `TriggerOutcome.failCode`, `TriggerRunner`, `CtsRepository`, `MainActivity`)** — 비교 기록에 9번째 필드 `failCode`(`cooldown`/`lock`/`screen_off`/`permission`/`google`/`call`/`probe`)를 더해 **코드만 저장**하고(현지화 로그·원본 출력 미저장), 호출 결과가 쿨다운·잠금·화면 꺼짐·su/준비 실패·Google 사용 불가·단계 실패를 코드로 태그합니다. 비교 요약 아래에 코드에 맞는 한 줄 사유를 표시하며, 신규 7키 × 6개 언어(`cmp_fail_*`). 이전 8필드 비교 기록도 그대로 디코드됩니다.
- **업데이트 카드 후속 (`AppUpdater.notesCollapsible`/`notesFull`/`shortFingerprint`, `UpdateCenter.installedSignerFingerprint`/`pendingSignerFingerprint`, `MainActivity`)** — 정리된 릴리스 노트가 접힌 요약(220자)보다 길면 **[릴리스 노트 더 보기] / [릴리스 노트 접기]** 버튼으로 여러 줄 전체 노트(최대 4,000자)를 펼쳐 볼 수 있고, 펼침 상태는 `ui` 프리퍼런스 `update_notes_open`에 저장합니다. 설치된 앱과 대기 APK의 서명 인증서 SHA-256을 앞 8자…뒤 6자(`baebebd3…66fdff`)로 요약한 지문 줄(`update_signer_fingerprint`, `update_pending_signer_fingerprint`)을 추가했습니다.
- **`AppUpdater` 다운로드 경로·`.sha256` 강화 + 로컬 가짜 HTTP 서버 홉 테스트 (SmoothOS v0.4.1 교차 패치)** — `isAllowedDownloadUrl`에 `hasUrlSafeChars`·2048자 상한·`hasSafePath`(점 세그먼트·`%`·`\`·공백 거부)와 이 저장소 경로 제한(`/WaraGe/PadCTS/releases/download/...`, `/repos/WaraGe/PadCTS/...`)을 적용하고 `.apk.sha256` 동반 자산도 같은 정책으로 받습니다. `downloadBytes(url, allowed)` 테스트 시드와 `MAX_REDIRECT_HOPS`를 도입하고, 로컬 가짜 HTTP 서버로 허용 홉·차단 홉(미요청 확인)·상대 경로 탈출·`file://`·순환 5홉·평문 http 무연결을 검증합니다.
- **해외 ColorOS 17 / 서클 투 서치 동향 (2026-12-29 재확인)** — `ColorOS-Assistant-Restore` v1.0.8(10-12), `ColorGoogle` 17.0.1-reconnect.1(12-08), `coogle` v1.6.1(12-26), `OPD2515_CST` 0.6.0-beta2(12-11) 모두 최신 커밋·릴리스 변동 없음(저장소 메타데이터만 갱신). OPD2515 최신 펌웨어는 `OPD2515_17.0.2.300(CN01)`(C.10, 12-01 보안 패치), 글로벌 OPD2516은 ColorOS 16 유지.
- 신규 UI 문자열 11개(`cmp_fail_*` 7, `update_notes_more`/`update_notes_less`, `update_signer_fingerprint`, `update_pending_signer_fingerprint`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.2.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.2` (`versionName="1.3.2"`, `versionCode="52"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.2` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,349,786 bytes · 약 1.35 MB · SHA-256 `088e91f4a533ec8748ce9b16a041aed7bbc218cc640e02376e3b8f98515e75ce`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,827(신규 `twentyFirstRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,115체크
- 릴리스 노트: [docs/releases/v1.3.2.md](docs/releases/v1.3.2.md)

## 변경점 (v1.3.1)

- **크리스탈 탭 바 경계 햅틱 오작동 수정 (`TabBarMotion.crossedBoundary`, `LiquidGlassTabBar`)** — 드래그 위치의 `floor`가 같은(같은 칸 안) 이동에서도 `Math.max(a, b)`를 경계로 반환해 한 칸 안에서 손가락만 움직여도 `CLOCK_TICK` 경계 틱이 울리던 버그를 고쳤습니다. 이제 **floor가 바뀔 때만** 경계를 반환하고 45 ms 스로틀은 유지합니다. `isTapWithin`·`ACTION_POINTER_UP`(2곳)·`scaleRectInside`·NaN 방어 재확인.
- **`AppUpdater` 교차 패치 — 저장소 경로 제한 · protocol-relative 차단 · 본문 태그 스캔 (PadFont v1.3.0 · PadRemote v0.1.20)** — `isAllowedCheckUrl`이 `https://api.github.com/repos/WaraGe/PadCTS/...`와 `https://github.com/WaraGe/PadCTS/...`만 허용(`hasSafePath` 점 세그먼트·비허용 문자 거부, `hasUrlSafeChars` 공백/제어/FORMAT 거부, 2048자 상한). `isAllowedTagLocation`은 root-relative `//evil`(protocol-relative)과 다른 저장소·잘못된 태그를 거부하고 이 저장소의 `/releases/tag/<유효 버전>`만 통과(`isValidVersion`). 200 HTML 폴백은 새 `tagFromLatestPageBody`로 이 저장소의 `/WaraGe/PadCTS/releases/tag/<tag>` 링크만 읽습니다. `fetchLatestApi`는 `MAX_REDIRECT_HOPS = 5` 동안 첫 URL까지 포함해 모든 홉을 정책 predicate로 검증합니다. `isAllowedReleasePageUrl`로 릴리스 페이지 열기도 github.com 이 저장소 `/releases/` 페이지만 받습니다. `formatBytes`는 `999,999 B`를 `1000.00 KB`로 표시하던 반올림 경계를 고쳐 `1.00 MB`로 승격합니다.
- **연습 → 실제 호출 비교 안내·UI 다듬기 (`MainActivity`, `Lang`)** — 0.7초·1.4초 화면 프로브가 `SCREEN_UNKNOWN`(확인 불가)에서도 재시도하고 `SCREEN_OPENED`일 때만 멈춥니다. 비교 요약 아래에 호출 실패(`cmp_tip_call`)·화면 미확인(`cmp_tip_screen`) 상태별 다음 확인 안내를 한 줄로 붙이고, `onResume`에서 저장된 비교 기록을 다시 읽어 화면 밖에서 끝난 비교도 반영합니다.
- **투명도 % 초안 보존 안정성 (`MainActivity`)** — `render()`가 페이지를 다시 만들며 포커스된 투명도 칸을 정리할 때 `clearFocus()`가 아직 창에 붙은 상태에서 리스너를 불러 빈 칸 초안이 마지막 적용 값으로 되돌아가던 문제를 `rebuildingPage` 플래그(`render()` 래퍼 → `renderPage()`)로 고쳤습니다. 실제 사용자 포커스 이탈·IME 완료·`onPause`·`recreate()`·언어 전환에서의 초안 복원은 그대로입니다.
- **해외 ColorOS 17 / 서클 투 서치 동향 (2026-12-29 재확인)** — `ColorOS-Assistant-Restore` v1.0.8(10-12), `ColorGoogle` 17.0.1-reconnect.1(12-08), `coogle` v1.6.1(12-26), `OPD2515_CST` 0.6.0-beta2(12-11) 모두 v1.3.0 확인 이후 변동 없음. OPD2515 최신 펌웨어는 `OPD2515_17.0.2.300(CN01)`(C.10, 12-01 보안 패치), 글로벌 OPD2516은 ColorOS 16 유지.
- 신규 UI 문자열 2개(`cmp_tip_call`, `cmp_tip_screen`) × 6개 언어(한국어·English·中文·日本語·Русский·ไทย), `README.md` + 5개 언어 README, `GUIDE-v1.0.md`, `docs/releases/v1.3.1.md` 갱신, `KB`/`MB`/`GB`/`TB`만 사용.
- 버전: `v1.3.1` (`versionName="1.3.1"`, `versionCode="51"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.1` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,345,690 bytes · 약 1.35 MB · SHA-256 `dc7f4b08cc7f1a51b34fe0cc70b2143de5ab301728f4f932098642703208fb42`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,781(신규 `twentiethRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,069체크
- 릴리스 노트: [docs/releases/v1.3.1.md](docs/releases/v1.3.1.md)

## 변경점 (v1.3.0)

- **이슈 #1 3단계 — 판정 연습 → 실제 호출 비교 (`Practice.Compare`, `Commands.screenProbeScript`, `CtsRepository.probeScreenOpen`, `MainActivity`)** — 판정 연습이 끝나면 연습에서 수락된 최신 하단 바/전원 판정 옆에 **[이 판정으로 실제 호출해 보기]**(연습당 1회) 버튼이 생깁니다. 누르면 `TriggerRunner`로 실제 서클 투 서치/제미나이를 한 번 호출하고, 0.7초·1.4초 뒤 두 번 `dumpsys window`/`dumpsys activity activities`의 포커스·재개 앱을 읽어 **입력 인식 → 호출 요청 → 화면 열림**을 진단 카드 한 줄(`cmp_summary`)로 비교합니다. 최근 1회 요약만 구조 값(`kind|gate|time|ok|via|elapsed|screen|at`)으로 `ui` 프리퍼런스 `practice_compare`에 저장하며 원본 로그·출력 텍스트는 저장하지 않고 새 권한도 없습니다. 화면을 나갔다 돌아와도 연습 종료 요약과 비교 버튼이 유지됩니다.
- **업데이트 카드 — 릴리스 노트 요약·APK 크기·대기 APK 메타 (`AppUpdater.summarizeLine`/`formatBytes`, `UpdateCenter.latestApkSize`/`PendingMeta`/`pendingMeta`, `MainActivity`)** — 새 버전이 있으면 최신 릴리스 노트 요약(`summarizeBody` 재사용, 줄은 ` · `로 결합, 서로게이트 안전 절단)과 APK 자산 크기(십진 `KB`/`MB`/`GB`/`TB`, 1,000,000 B = 1 MB)를 표시합니다. 확인 성공 시 `latest_apk_size`를 저장하고, 대기 APK는 `PackageManager.getPackageArchiveInfo`로 읽은 **버전·버전 코드·minSdk·크기**를 `update_pending_meta` 한 줄로 보여 줍니다.
- **숫자 입력 재점검 — 초안 보존과 NumberPicker 클램프 차단 (`GlassOpacity.Draft`, `MainActivity`)** — 투명도 % 두 칸의 빈 칸/범위 밖 입력(예: 150)을 `GlassOpacity.Draft`로 보존해 `onPause`·재생성(`onSaveInstanceState`의 `glassDraftDock`/`glassDraftCard`)·언어 전환·임의 재렌더 뒤에도 같은 글자와 (활성 언어로 다시 만든) 인라인 오류를 보여 주고, 유효한 0~100 값만 적용·저장합니다. NumberPicker 내부 EditText의 포커스 이탈 검증을 감싸 **150 → 100 조용한 클램프**를 막았고, 0/100 경계의 `−`/`+`·피커 선택·IME 완료에서 초안을 정리하며 "050" → "50"으로 정규화합니다.
- **해외 ColorOS 17 / 서클 투 서치 동향 (2026-12-29)** — `zopulus/coogle` v1.6.0(2026-12-22: 실시간 자막 지원, 圈定即搜 구현 재작성으로 일부 앱 WebView 흰 화면 수정)과 v1.6.1(2026-12-26: Hey Google 권한·MediaTek 호환·실시간 자막 재시작 수정, 재서명으로 재설치 필요; 테스트 ColorOS 17.0.2.301·Google 앱 17.86.10.ve.arm64). `JngVedere/OPD2515_CST` 최신은 여전히 0.6.0-beta2(2026-12-11)로 변동 없음. OPD2515 C.10(`OPD2515_17.0.2.300(CN01)`)이 최신이며 글로벌 OPD2516은 ColorOS 16 유지 — PadCTS의 `su logcat`·`showSessionFromSession omni.entry_point=1` 경로는 그대로 유효합니다.
- 버전: `v1.3.0` (`versionName="1.3.0"`, `versionCode="50"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.3.0` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,345,690 bytes · 약 1.35 MB · SHA-256 `5573b52432196f77f8054f2609c63e8c35113410a5abb4423dd578c61f33d4e8`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,749(신규 `nineteenthRound`) · `padcts.sh` 117 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 2,037체크
- 릴리스 노트: [docs/releases/v1.3.0.md](docs/releases/v1.3.0.md)

## 변경점 (v1.2.9)

- **이슈 #1 판정 연습 모드 (읽기 전용) (`Practice`, `PracticeSession`, `WatcherService`, `Commands`, `padcts.sh`)** — 홈 DIAGNOSIS 카드에 [판정 연습 시작 (30초)]를 추가했습니다. `LogLineMatcher.parse` + `Gate`와 같은 판정(하단 바 → 서클 투 서치, 전원 길게 → 제미나이, Google `:interactor` 종료, 전원 한 번/두 번 → 호출 없음, 중복·세션 전·오래된 줄 무시)만 6줄 목록에 보여 주고 **실제 호출(TriggerRunner)·warm 헬퍼·원본 로그 저장·새 권한은 없습니다**. 연습 중에는 켜져 있던 감시를 `WatcherService.pauseForPractice()`로 `watch_on` 설정을 지우지 않고 멈춘 뒤 시작하고, [연습 끝내기]·화면 이탈(`onPause`)·30초 시간 초과(`Practice.DURATION_MS`)에 `resumeAfterPractice()`로 원래 감시로 돌아갑니다. 연습 리더는 `padcts.sh practice`(전용 `practice.pid`, 감시와 같은 logcat 필터)이며 `practice-stop`이 cmdline 검증 후 SIGKILL로 정리하고 `watch.pid`의 감시 프로세스는 죽이지 않습니다.
- **업데이트 화면 — 검증된 릴리스 페이지 + 설치 요약 (`AppUpdater`, `UpdateCenter`, `MainActivity`)** — 업데이트 카드에 [릴리스 페이지 열기] 버튼을 추가했습니다. `UpdateCenter.latestUrl()`(v1.2.8의 `isWebUrl` + `isAllowedCheckUrl` 검증)을 `AppUpdater.releasePageUrl()`에 넘겨 검증된 `html_url` 또는 고정 `https://github.com/WaraGe/PadCTS/releases/latest`를 브라우저로 열고(열기 전 재검증, 실패 시 클립보드 복사 안내). 대기 APK는 `설치 요약: SHA-256 일치(앞 12자…) · 서명 일치/불일치/확인 불가` 한 줄(`AppUpdater.shortSha`·`signerSummaryKey`, `UpdateCenter.SIGNER_*` = `AppUpdater.SIGNER_*`)을 표시하며 전체 SHA-256 캡션은 유지합니다.
- **PayCal v0.4.4 교차 패치 — 크리스탈 탭 바 (`TabBarMotion`, `LiquidGlassTabBar`, `LiquidGlassDrawable`)** — `isTapWithin`으로 바 밖에서 뗀 탭·터치 슬롭 초과 탭 무시(`suppressTap`), `ACTION_POINTER_UP`에서 드래그 취소·현재 탭으로 스냅(다중 터치 시 남은 손가락 x로 튀던 문제), `scaleRectInside`로 1.07배 확대 알약을 캡슐 유리 안에 자름(`pillScratch`, 할당 없음), `rippleScale`/`positionAt`/`indexAt`/`snapTarget`·`setIndicatorPosition`/`setIndicatorScale`의 NaN 방어. `Diagnostics` FORMAT 규칙은 v1.2.7에서 이미 적용됨을 재확인.
- **날짜·시간·숫자 입력 통일 (`GlassOpacity`, `Views.numberPickerInput`, `MainActivity`)** — PadCTS의 숫자 칸은 투명도 2개(하단 바 %·카드 %)가 전부이며 둘 다 같은 컨트롤로 바꿨습니다: ① % 배지를 `EditText`(숫자 키패드, `TYPE_CLASS_NUMBER`, IME 완료)로 바꿔 **숫자를 누르면 키패드로 직접 편집**, ② 슬라이더 아래 `[−] [고르기] [+]` 행에서 **1%씩 스텝**(`GlassOpacity.step`, 0~100 정지), ③ [고르기]는 0~100 **NumberPicker 휠** 다이얼로그(순환 없음, 휠 숫자 키보드 편집 가능). 범위 밖 숫자(101·150·1000…)나 숫자가 아닌 입력은 조용히 자르지 않고 **"잘못된 값입니다 (허용 범위: 0~100%)."**(`num_invalid_range`, 6개 언어)를 인라인·토스트로 안내하며 **적용·저장하지 않습니다**(`GlassOpacity.validateInput` → `INPUT_OUT_OF_RANGE`/`INPUT_NOT_NUMBER`/`INPUT_EMPTY`). NumberPicker 내부 EditText와 [확인] 버튼 모두 검증합니다(`Views.numberPickerInput` + `showPickerValidation`).
- **해외 ColorOS 17/CTS 동향** — OPD2515_17.0.2.300(CN01) C.10(2026-12-01 보안 패치)은 Breeno·제스처 변경 없음, ColorOS 17.0.2 Breeno 음성 주문 확장, 글로벌 ColorOS 17.0.1.x에서 `READ_LOGS` 부여 불가 보고(SnapKeyMap 이슈 #78)로 `su logcat` 경로의 유효성 재확인, 글로벌 Pad Mini(OPD2516)는 여전히 ColorOS 16.
- 버전: `v1.2.9` (`versionName="1.2.9"`, `versionCode="49"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.9` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,337,498 bytes · 약 1.34 MB · SHA-256 `7d61d9eb5f2d4fddf2d4302e5eee47e708c298a7649754c563512b7f4f2866d8`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM **1,710**(신규 `eighteenthRound`) · `padcts.sh` **117** · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 **1,998체크**
- 릴리스 노트: [docs/releases/v1.2.9.md](docs/releases/v1.2.9.md)

## 변경점 (v1.2.8)

- **업데이트 `html_url`·리다이렉트 호스트 검증 (`AppUpdater`, `UpdateCenter`, `GuideLinks`)** — 순수 Java `AppUpdater.isAllowedCheckUrl`로 `https` + `api.github.com`/`github.com`만 허용(사용자 정보·비표준 포트·다른 스킴/호스트 거부)하고, `fetchLatestApi`가 `setInstanceFollowRedirects(true)` 대신 최대 5홉 수동 루프로 모든 홉을 검증합니다(`blocked redirect`/`too many redirects`). `fetchLatestTag`의 `Location`은 root-relative 또는 `https` GitHub `/releases/tag/`만 받도록 `isAllowedTagLocation`로 좁혔고, `parseReleaseJson`의 `html_url`은 `GuideLinks.isWebUrl`+`isAllowedCheckUrl`을 통과할 때만 보관하며 `UpdateCenter.latestUrl()`은 읽을 때 다시 검증합니다. `GuideLinks.isWebUrl`은 백슬래시 URL을 거부합니다.
- **진단·원격 텍스트 정제 변형 2곳 (`Diagnostics`, `AppUpdater.summarizeBody`)** — `Diagnostics.tail(raw, max ≤ 0)`이 전체 문자열을 돌려주던 v1.2.7 `clip` 수정의 형제 버그를 빈 문자열로 고쳤고, GitHub 릴리스 본문을 업데이트 다이얼로그에 넣기 전 `summarizeBody`가 줄마다 `Diagnostics.clean`(ANSI/VT escape·C0/C1·bidi/zero-width FORMAT·U+2028/2029)을 거치고 서로게이트 페어를 쪼개지 않도록 했습니다.
- **크리스탈 유리 `Drawable` 알파 스케일링 (`UiTokens`, `LiquidGlassDrawable`)** — `setAlpha()`가 `Paint.setAlpha()`로 캡슐·선택 알약의 반투명 알파를 255로 덮어쓰던 렌더링 버그를 고쳤습니다. 새 순수 Java `UiTokens.scaleAlpha`로 채움·헤어라인·그림자·스펙큘러 림·상단 렌즈 그라데이션 알파를 배수로 스케일하고 `setAlpha(255)`로 정확히 복원합니다. 그라데이션은 여전히 `buildCapsuleHighlights()` 안 4개·`setShader(null)` 4개뿐입니다.
- **가로모드 상단 바 정렬 · 큰 글꼴 줄바꿈 · `?` 도움말 접근성 (`Views`, `MainActivity`, `NarrowLayout`)** — 페이지처럼 상단 바도 960 dp 최대 폭·가운데 정렬(`Views.clamped()`, `NarrowLayout.contentLeftDp`: 1280 → 184 dp, 800 → 24 dp, 360 → 16 dp)로 맞춰 가로모드 왼쪽 정렬선을 통일했습니다. 아코디언 제목은 3줄 허용, 좁은 체크 행은 1.3× 초과에서 3줄, 가로배치 언어/테마 셀은 1.3× 초과에서 2줄 줄바꿈으로 바뀝니다. `?` 도움말 본문은 `ACCESSIBILITY_LIVE_REGION_POLITE` + 열 때 `announceForAccessibility(help)`로 읽어 줍니다.
- **이슈 #1 후속 + OPD2515 C.10 OTA 체크리스트 (6개 언어)** — 홈 테스트 성공 시 "호출 요청 성공 ≠ 화면 열림" 안내(`trigger_result_note`)를 표시하고, GUIDE 한계 카드에 C.10 OTA 뒤 Shark-en/KernelSU·Breeno 감시 재확인 한 줄(`guide_ota_c10_note`)을 추가했습니다. 판정 연습 모드는 v1.2.9 후보로 남겼습니다.
- **해외 ColorOS 17/CTS 동향** — `Andrea-lyz/ColorOS-Assistant-Restore` v1.0.8(ColorOS 17 PR #3 수정 흡수), `joeyandu/ColorGoogle` 17.0.1-rc/16.3.1-rc.3(Android 17 재연결 수정), `zopulus/coogle`, `MindTriggerAssist` 16.0.3.1 hotfix, OPD2515 C.10(17.0.2.300, Breeno·제스처 변경 없음)·글로벌 Pad Mini 미포함을 릴리스 노트에 정리했습니다.
- 버전: `v1.2.8` (`versionName="1.2.8"`, `versionCode="48"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.8` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,321,114 bytes · 약 1.26 MB · SHA-256 `90557ed6e34cdef2890dd7242aa4ee2df870de277c11fa750f15c66b30f1da5c`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM **1,657**(+31, 신규 `seventeenthRound`) · `padcts.sh` 106 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 **1,934체크**
- 릴리스 노트: [docs/releases/v1.2.8.md](docs/releases/v1.2.8.md)

## 변경점 (v1.2.7)

- **상태/설정 유지 (`Views`, `MainActivity`, `ScrollAnchor`)** — `?` 도움말 열림 상태를 `ui` SharedPreferences `help.<key>`에 저장해 회전·다크모드 전환·항목 탭 재확인·언어 변경·프로세스 재생성 뒤에도 `×` 아이콘과 도움말 본문이 그대로 복원됩니다(아코디언 `open.<key>` 유지). 픽셀 오프셋만 복원하던 스크롤은 순수 Java `ScrollAnchor`로 **맨 위에 보이는 섹션 인덱스 + 오프셋**을 `onSaveInstanceState`의 `anchorIndex`/`anchorOffset`에 저장·복원해, 화면 회전으로 줄바꿈이 바뀌거나 상태 9행 재확인으로 행 높이가 달라져도 보던 섹션이 화면 맨 위에 고정됩니다.
- **큰 글꼴 대응 히어로 자동 축소 (`HeroFit`, `Views`)** — 34 sp 히어로가 큰 글꼴(1.3~2.0×)·좁은 창에서 잘리거나 2줄을 넘지 않도록 `setAutoSizeTextTypeUniformWithConfiguration`으로 자동 축소합니다. 시스템 글꼴 배율은 최대 1.3×까지만 반영(상한 44.2 sp), 좁은 폭에서는 28 sp 하한까지 줄어들며, fontScale별 TextView SP 값(1× 28~34, 1.5× 19~29, 2× 14~22)을 `HeroFit`이 계산합니다. 6개 언어 히어로 모두 28 sp 하한에서 360 dp 2줄 예산 안에 들어옵니다.
- **TalkBack 포커스 순서·장식 뷰 정리 (`Views`, `MainActivity`)** — 아코디언 헤더에 ID와 `setAccessibilityTraversalAfter` 체인을 명시해 **제목/펼치기 → `?` → 도움말 본문 → 펼친 패널** 순서로 읽고, 패널에 `setAccessibilityPaneTitle(title)`을 지정했습니다. 페이지 구분선·체크 행 스피너 2곳·실행 중 스피너·상단 바 로고·chevron을 `IMPORTANT_FOR_ACCESSIBILITY_NO`로 정리했습니다.
- **크리스탈 유리 탭바 유지 + 경계 틱 햅틱·알약 알파 미세 정돈 (`UiTokens`, `TabBarMotion`, `LiquidGlassTabBar`)** — v1.2.6의 서리 블러 0 %·불투명 알약 0 %·전체 반투명 크리스탈 유리(1.5/1.25 dp 스펙큘러 림 + 상단 렌즈)·`1.07×` 확대·스프링 스냅을 유지합니다. 드래그 중 알약이 탭 슬롯 경계를 넘을 때마다 `CLOCK_TICK` 햅틱(`TabBarMotion.crossedBoundary`, 최소 45 ms 간격)을 추가하고, 선택 알약 알파 하한을 라이트 23→26(0.10)·다크 46→51(0.20)로 올려 대비를 소폭 보강했습니다(디자인 범위 유지, 단조 감소·4.5:1 이상).
- **참고 스킬 5종 심층 감사 — 보안 변형 3곳 수정** — `Diagnostics`가 보이지 않는 문자를 `Character.FORMAT`(Cf) 단일 규칙으로 제거하고 U+2028/U+2029를 공백으로 접으며 `clip(max ≤ 0)`은 빈 문자열을 반환합니다. `GuideLinks.isWebUrl`은 https 전용 + 공백·제어·format 문자 거부로 강화했고, `AppUpdater.downloadBytes`와 모든 리다이렉트 홉은 `isAllowedDownloadUrl`로 https GitHub 릴리스 호스트만 허용합니다.
- **해외 ColorOS/CTS 동향** — OPD2515 중국 `OPD2515_17.0.2.300(CN01)`(C.10, 2026-12-01 보안 패치)은 Breeno·제스처 변경 없이 AI 링크 방지 보호 등을 추가했습니다. 글로벌 ColorOS 17 12월 일정에 Pad 5·Pad 3가 올랐고 글로벌 Pad Mini(OPD2516)는 아직 목록 밖이며, 중국롬 서클 투 서치는 계속 Google 앱·기본 어시스턴트·화면 접근 의존이라 PadCTS 경로가 유효합니다(상세는 릴리스 노트).
- 버전: `v1.2.7` (`versionName="1.2.7"`, `versionCode="47"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.7` · 권한 5개(`READ_LOGS` 없음, 훅 0개) · APK 1,317,018 bytes · SHA-256 `b2427bf94bab961105292de0c18f513889d053859d13f5f9fe436f27fc74b37c`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,626(+신규 `sixteenthRound`) · `padcts.sh` 106 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 1,903체크.
- 릴리스 노트: [docs/releases/v1.2.7.md](docs/releases/v1.2.7.md)

## 변경점 (v1.2.6)

- **전체 다 선명한 반투명 크리스탈 유리 탭바 (`UiTokens`, `LiquidGlassDrawable`, `LiquidGlassTabBar`)** — v1.2.5의 불투명 반전 선택 알약(`0xF2E7EBF0` 다크 흰 크리스탈 / `0xE614202C` 라이트 잉크)을 **완전히 삭제**하고, PayCal v0.4.2와 같은 공식(`UiTokens.crystalCapsuleAlpha`·`crystalPillAlpha`, 블러 0 %)으로 통일했습니다. 바깥 캡슐은 라이트 흰빛 0.22~0.35 / 다크 흰빛 0.08~0.14, 선택 알약은 라이트 잉크 0.09~0.14 / 다크 흰빛 0.18~0.26의 **반투명 유리**이고, 바깥 28 dp − 패딩 4 dp = 안쪽 24 dp 동심원 알약, `1.5 dp`/`1.25 dp` 스펙큘러 림 + 상단 렌즈 하이라이트(하드웨어 가속일 때만 `UiTokens.crystalTier`), 선택 아이콘·글자는 라이트 `#111111` / 다크 `#FFFFFF`(비선택 muted), `1.07×` 확대·감쇠 스프링 스냅·햅틱을 유지합니다. `LinearGradient`는 여전히 `buildCapsuleHighlights()` 안 4개·`setShader(null)` 4개뿐입니다. 카드/다이얼로그 표면은 `#F5F6F8`/`#141414` 단색 + `#E8EAED`/`#262626` 1 dp 헤어라인으로 바꿔 카드 투명도 슬라이더가 실제 표면 단차를 조절합니다.
- **화면 구조 전면 리디자인 — Nothing OS · 애플 설정 스타일 (`MainActivity`, `Views`, `StatusCheck`)** — 중첩 카드 박스·영문 오버라인(`STATUS`, `DIAGNOSIS`, `TRIGGERS`, `SETUP`, `BACKGROUND`, `GUIDE`, `THEME`, `LIQUID GLASS`, `LANGUAGE`, `ICON`, `RECENTS`, `UPDATE`)·장황한 설명문을 100% 걷어 냈습니다. HOME은 순수 `#FFFFFF`/`#000000` 배경 위에 **34 sp 볼드 상태 히어로**(`정상 동작 중` / `확인 필요 N건` / `설정 필요` / `확인 중…`, 자간 −0.02em) + **1~2줄 요약**(`StatusCheck.heroTitle`·`heroSummary`·`needCount`: 핵심 7항목 중 미준비 개수 + Google 동결 1건) + **핵심 원탭 CTA 1개(`서클 투 서치 테스트` 56 dp 캡슐)**만 시원하게 배치했습니다. 세부 상태(9행 탭 재확인·동결 경고·루팅/읽기 실패·Google 비활성), 단계별 진단, 원탭 실행/감시, 배경 설정, 원클릭 설정/순정 복구는 **1 dp 구분선 행 + 접이식 아코디언(`자세히 보기`) / `?` 도움말(48×48 dp, 토글 시 `?`↔`×`, `a11y_help_show/hide` + tooltip)** 안으로 수납했고, 기능은 100% 보존합니다. SETTINGS 6개 섹션도 영문 오버라인 없는 구분선 아코디언(기존 `open.settings.*` 상태 호환)으로, GUIDE는 개요·팁·링크·단계·FAQ 1~11·PC ADB·주의/한계 7개 구분선 아코디언으로 재구성했습니다. `8/16/24 dp` 여백·16/24 dp 왼쪽 정렬선·48×48 dp 터치·버튼 간격 8 dp·동심원 모서리 24/16·2 dp 라인 아이콘 세트를 유지합니다.
- **참고 스킬 5종 점검·적용 (`reference-skills/README.md`)** — ① `ponytail`: 호출처를 모두 확인해 `Views.card`·`accordion`·`disclosure`·`overline`·`cardHeader*`를 삭제하고 공용 `sectionAccordion`/`hero`/`ctaButton`/`rowDivider` 하나로 통합, 비자명 로직(히어로 판정·정제)에 테스트 고정. ② `security-audit-skill`: v1.2.5에서 `CtsRepository`·`TriggerRunner`만 거치던 진단 문자열 정제가 **같은 근본 원인의 남은 엔트리 포인트 `RootRunner.failureDetail()`**(su stderr·launch 에러, `repo_*`·`tr_log_prepare_failed` 메시지로 UI·토스트·로그에 도달)에 빠져 있던 것을 발견해 `Diagnostics.clean` + 새 `Diagnostics.tail`(끝 300자 유지, 서로게이트 페어 보존) 경유로 수정하고 회귀 테스트를 추가했습니다. ③ `impeccable`: AI 슬롭(카드 속 카드·영문 오버라인·장식)·접근성(장식 구분선 `IMPORTANT_FOR_ACCESSIBILITY_NO`, 히어로 `LIVE_REGION_POLITE`, 48 dp `?` 버튼 설명/tooltip, `clip` 서로게이트 절단 방지)·6개 언어 오버플로를 점검·수정. ④ `taste-skill`: 문구 먼저→레이아웃(히어로 요약이 실제 첫 이슈 이름을 표시, 버튼과 결과를 인접 배치). ⑤ `ECC`: plan→test→implement→review→verify→remember→improve 순환과 회귀 테스트 고정.
- **6개 언어** — 신규 14키(`hero_checking`, `hero_ready`, `hero_need_root`, `hero_need_count`, `hero_need_generic`, `hero_summary_root`, `hero_summary_ready`, `hero_summary_issue`, `hero_summary_frozen`, `hero_summary_partial`, `status_details_row`, `a11y_help_show`, `a11y_help_hide`, `guide_help_title`)를 한국어·English·中文·日本語·Русский·ไทย로 추가했고, 34 sp 히어로·17 sp 아코디언 제목이 360 dp에서 2줄 안에 들어오도록 긴 태국어/러시아어 제목을 줄였습니다. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다(이진 단위 접두 표기 0건).
- 버전: `v1.2.6` (`versionName="1.2.6"`, `versionCode="46"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.6` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지 · APK 1,317,018 bytes · SHA-256 `35a952104bdddcff8377f2184595cb747ba22ae845d8a9971276bf395587f814`.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM **1,583**(+62: 신규 `fifteenthRound` — UiTokens 크리스탈 알파 범위/단조성/대비, `LiquidGlassDrawable` 계약, 리디자인 계약, `StatusCheck` 히어로 분기, `RootRunner.failureDetail` 정제, 6개 언어·폭 예산, 문서) · `padcts.sh` 106 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 **1,860체크**.
- 릴리스 노트: [docs/releases/v1.2.6.md](docs/releases/v1.2.6.md)

## 변경점 (v1.2.5)

- **UI/UX 개편 ① — 네이티브 리퀴드 글래스 플로팅 탭 바 (`LiquidGlassTabBar`, `TabBarMotion`)** — `Kashifstar151/rn-liquid-glass-bottom-tabs`의 핵심 원리(드래그로 탭 이동하는 droplet pill, 잡는 순간 확대, 통과하는 탭의 물결 flex, 스프링 스냅)를 외부 의존성·새 권한 없이 순수 Android Java로 구현했습니다. 바깥 캡슐 반지름 `28 dp` − 패딩 `4 dp` = 안쪽 선택 알약 `24 dp`의 동심원 공식(`TabBarMotion.innerRadius`)을 쓰고, 잡는 순간 알약·탭이 `1.05`(1.04~1.06 범위)로 커지며, 손을 떼면 감쇠 스프링(`springStep`, damping 16·stiffness 220·mass 0.8)으로 가장 가까운 탭(살짝 fling 편향)에 탄성 있게 스냅합니다. 탭은 탭(tap)으로도 바로 전환됩니다. 바 위 유리는 **그라데이션 0%** — 순수 `#FFFFFF`(라이트)/`#000000`(다크) 단색 위 낮은 알파 반투명 + `1 dp` 유리 헤어라인, 2겹 이내의 1단계 그림자만 그립니다.
- **UI/UX 개편 ② — `@leem0gi` UI/UX 공식 + 여백 5대 공식 (`Dg9pVx5TEpF`)** — ① 동심원 모서리(바깥 28 − 패딩 4 = 안쪽 24, 카드 24/버튼 16/셀 16) ② 그림자·엘리베이션 1~2단계 통일(유리 외곽 클리핑 2겹) ③ 강조색(`op_primary`)은 꼭 눌러야 하는 핵심 CTA 1곳만(OVERLINE·탭 선택·상태 배지·보조 버튼은 뉴트럴, UPDATE 카드의 설치는 설치 버튼이 있을 때만, TRIGGERS의 감시 시작은 tonal) ④ 아이콘 1세트 선 굵기 통일(`op_ic_*` 11종 전부 24 dp·`strokeWidth 2`·round cap/join 라인 세트) + 4 dp 그리드·타이포 위계 정리·중첩 박스 제거(카드 안 callout의 채움 박스·아이콘을 없애 평평한 텍스트 + 톤 색 제목으로 바꾸고 왼쪽 시작선에 맞춤). 여백은 `8/16/24 dp`만 사용(`SPACE_TIGHT / SPACE_BLOCK / SPACE_SECTION`) — 같은 묶음 8, 다른 묶음/섹션 16/24, 캡슐·칩 내부 4 dp만 미세 예외, 페이지 좌우 16(좁은)/24(넓은)와 카드 24 dp 패딩으로 왼쪽 시작선을 하나로 통일, 모든 버튼·셀 터치 영역 48×48 dp 이상, 인접 버튼 사이 최소 8 dp.
- **UI/UX 개편 ③ — 순수 `#FFFFFF`/`#000000` 단색 배경 + 평평한 유리 (`AmbientBackground`, `LiquidGlassDrawable`)** — v1.2.2의 2색 뉴트럴 그라데이션도 걷어내고 라이트 `#FFFFFF`·다크 `#000000` 단색 배경으로 만들었습니다. `LiquidGlassDrawable`은 배경·카드·다이얼로그에서 LinearGradient·sheen·bounce·그라데이션 테두리를 모두 삭제하고(그라데이션 0%) 단색 저알파 틴트(0%=불투명 255, 100%=alpha 0) + `1 dp` 헤어라인 + 바깥쪽에만 그리는 2겹 그림자로 단순화했습니다. 팝업 `STYLE_DIALOG` 불투명 고정, 도크/카드 투명도 슬라이더 분리·100% 맑은 유리 동작은 그대로입니다. 선택 알약은 (아래 개정에서 반전 크리스탈 알약으로 변경).
- **v1.2.5 개정 — 실기기 피드백 즉시 반영**: "블러 빼고 선명한 반투명 유리 + 쨍한 선택 알약 … 아이폰 유리 특유의 반짝이는 테두리/렌즈 느낌" — `GlassDock`의 12 dp `RenderEffect` 서리 블러·Backdrop 스냅샷을 완전히 제거하고(스크롤 자동 숨김만 유지), 캡슐 탭바 전용 스펙큘러 림(1.5 dp 흰빛 그라데이션)+상단 렌즈 하이라이트와 반전 고대비 선택 알약(라이트 잉크 알약+흰 라벨, 다크 흰 크리스탈 알약+잉크 라벨)을 추가했습니다. `LinearGradient`는 `buildCapsuleHighlights()`(STYLE_CAPSULE 전용)에만 존재하고 배경·카드·다이얼로그는 그라데이션 0%를 유지합니다. 드래그 확대 1.07(1.06~1.08)·`performHapticFeedback` 추가. 테스트도 "앱 배경/카드 그라데이션 0% + 탭바 림/렌즈만 허용"으로 명시적으로 갱신.
- **UI/UX 개편 ④ — SETTINGS 접이식 아코디언 (`Views.accordion`)** — 테마·Liquid Glass·언어·아이콘·최근 앱 숨기기·업데이트 6개 섹션을 모두 접힌 아코디언 카드(제목 + 한 줄 설명 + chevron)로 바꿔 한 화면에 들어오게 했습니다. 펼침 상태는 섹션별(`open.settings.<key>`)로 저장됩니다. 스크롤 하단 패딩 136 dp(바 64 + 여백 16 + 56 간격)·2.5초 재연결 타이머·도크 dirty-only 블러는 유지합니다.
- **이슈 #1 「타일은 되지만 하단 바가 반응하지 않을 때 단계별 진단」 (`PathDiagnosis`, HOME → DIAGNOSIS 카드)** — 타일과 하단 바를 **따로** 묻고(열림/안 열림/아직 안 해봄) 기존 상태 검사(`StatusCheck`·`StatusParser.Status`·`StatusCheck.Env`)에 연결합니다. **타일만 성공**이면 제스처 가이드 바 설정·Breeno 상태·감시·Google 동결을 먼저, **둘 다 실패**면 공통 준비 항목(임시 루팅→Google 앱→기본 어시스턴트→화면 읽기)부터, 하단 바만 성공이면 타일 추가 안내를 먼저 보여줍니다. 상태를 바꾸지 않는 **읽기 전용 점검**으로 마지막 확인 시각·결과·다음 확인 항목 하나를 표시하며, 미확인/미설치/비활성/확인 필요를 따로 표시합니다. 검사 권한이 없으면(루팅 없음) 정직하게 "검사 권한 없음"으로 안내합니다. GitHub 이슈 #1에는 댓글·클로즈하지 않았습니다.
- **자체 발굴 — Google 앱 시스템 동결(Frozen) 감지 · 제스처 바 숨김 주의 · 연속 테스트 2.5초 간격** — `padcts.sh status`가 `google_frozen=1/0/unknown`을 보고합니다(`proc_is_frozen` 공유 프로브: 상태 T/t/Z/X, `wchan *freez*`, `cgroup.events frozen 1`). 동결이면 STATUS·진단에 "호출 성공(dispatch ok)인데 화면 무반응" 경고와 배터리 → 앱 빠른 동결 예외 안내를 띄웁니다. 제스처 바를 숨기면 ColorOS가 그 영역의 길게 누르기까지 끄는 경우(Andrea-lyz/ColorOS-Assistant-Restore)와 연속 테스트 최소 2.5초 간격(joeyandu/ColorGoogle)을 진단 팁·TRIGGERS·GUIDE FAQ 10·11에 6개 언어로 넣었고, `TriggerRunner`가 2.5초 안의 중복 트리거를 정직하게 거절합니다(`TriggerPlan.MIN_TEST_INTERVAL_MS = 2500`).
- **심층 감사 + 버그 수정** — `AppUpdater` JSON 파서를 엄격하게(문서 끝 trailing garbage 거부, 중복 키·엉뚱한 숫자(`+1`, `01`, `1.`, `.5`)·`\u` 4자리 밖 escape·문자열 내부 제어문자 거부, 중첩 64 제한 + StackOverflowError 처리)하고, `isSafeApkName`은 버전 부분이 영숫자로 시작·끝나고 `..`를 포함하지 않으며 `new File(name).getName().equals(name)`일 때만 허용하도록 강화했습니다(`UpdateProvider.isSafeName`도 같은 단일 규칙 사용). `Diagnostics`가 trigger 로그·오류·토스트의 진단 문자열에서 ANSI/VT escape(고정점 루프로 중첩·깨진 escape까지), C0/C1 제어문자, 양방향 override·zero-width 문자를 제거해 마스킹·표시 우회를 막습니다. 360 dp 6개 언어 라벨 예산(카드 24 dp 패딩·48 dp 터치 영역 반영), 6개 언어 문구 누락 0.
- 버전: `v1.2.5` (`versionName="1.2.5"`, `versionCode="45"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.5` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` **ALL TESTS PASSED** — JVM 1,520(+108: 신규 `fourteenthRound`·스타일 갱신 체크, 기존 라운드 갱신) · `padcts.sh` 106(99 + google_frozen 7) · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107 — 합계 **1,797체크**.
- 출처: `Kashifstar151/rn-liquid-glass-bottom-tabs` (드래그 droplet·magnify on grab·spring), `@leem0gi` 릴스 2개(4대 UI/UX 공식·여백 5대 공식 `Dg9pVx5TEpF`), `Andrea-lyz/ColorOS-Assistant-Restore` (Google 앱 동결·제스처 바 숨김), `joeyandu/ColorGoogle` (연속 테스트 2.5초 간격).
- 릴리스 노트: [docs/releases/v1.2.5.md](docs/releases/v1.2.5.md)

## 변경점 (v1.2.4)

- **멈춘·동결된 루트 logcat·warm 헬퍼가 watch-stop 후에도 살아남던 문제 수정 (`padcts.sh`, `kill_hard`)** — `watch-stop`·`warm-stop`·`warm`(이전 헬퍼 교체)이 cmdline 검증(`is_watcher_pid`/`is_warm_pid`)을 통과한 pid를 기본 신호(SIGTERM)로 종료했습니다. 그런데 SIGSTOP으로 멈춘 작업(상태 `T`)이나 ColorOS Hans의 cgroup freezer에 멈춘 작업(`wchan` `do_freezer_trap`·`cgroup.events` `frozen 1` — 정확히 `is_watcher_runnable`이 "죽음"으로 판정하는 상태)은 TERM 핸들러를 실행할 수 없어 신호가 SIGCONT까지 대기만 하므로, `watch-stop`이 `watch.pid`를 지운 뒤에도 그 루트 logcat은 살아남아 다시는 찾을 수 없는 고아가 되어 앱의 파이프를 쥐고 있었고 재연결이 새 감시를 그 옆에 띄웠습니다. 이제 검증된 watcher·warm pid는 `kill_hard`(`kill -9`)로 종료합니다(SIGKILL은 멈춘·동결된 작업에도 전달되고, logcat과 warm 헬퍼는 종료 시 flush할 것이 없습니다).
- 버전: `v1.2.4` (`versionName="1.2.4"`, `versionCode="44"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.4` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,412(+13: 신규 `thirteenthRound` 13체크, 기존 라운드 갱신) · `padcts.sh` 91 → **99**(+8: SIGSTOP 상태 `T` watcher·warm 헬퍼가 `watch-stop`/`warm-stop`으로 실제 종료되는지, `kill_hard` 3곳 사용 — 수정 전 스크립트에서는 4체크 실패 재현) · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,682체크**).
- 릴리스 노트: [docs/releases/v1.2.4.md](docs/releases/v1.2.4.md)

## 변경점 (v1.2.3)

- **슬라이더 트랙이 26 dp 뚱뚱한 알약으로 그려지던 문제 수정 (`Views.SliderTrack`, `GlassSliderTrack`)** — 플랫폼 SeekBar는 진행 드로어블에 뷰의 내용 높이 전체를 넘겨주고 `AbsSeekBar.onMeasure`는 그 높이를 손잡이 높이(26 dp) 이상으로 유지합니다(상하 패딩 12 dp 포함 뷰 높이 50 dp). v1.2.1/v1.2.2 커스텀 트랙은 `bounds.top..bounds.bottom`을 그대로 채우고 반지름 `bounds.height()/2`(13 dp)로 칠해서, "8 dp 둥근 트랙"이 실제로는 손잡이와 같은 **26 dp 높이의 두툼한 두 색 알약**으로 그려졌고 0~2% 구간의 강조색 채움 막대도 26 dp(2 × 13 dp)로 튀었습니다. 순수 Java `GlassSliderTrack` 기하(두께 = 설계값 8 dp를 bounds 높이로 제한, 세로 가운데 정렬, 반지름 = 두께의 절반, 채움 시작 스텁·최소 폭 = 두께 1개)를 추가하고 `SliderTrack.draw`가 8 dp 트랙을 내용 영역 한가운데(손잡이 중심 13 dp)에 그립니다.
- 버전: `v1.2.3` (`versionName="1.2.3"`, `versionCode="43"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.3` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,399(+29, 신규 `twelfthRound` 24체크 및 기존 라운드 갱신) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,661체크**).
- 릴리스 노트: [docs/releases/v1.2.3.md](docs/releases/v1.2.3.md)

## 변경점 (v1.2.2)

- **모든 팝업·다이얼로그를 투명도 슬라이더에서 100% 제외 (`GlassOpacity`, `LiquidGlassDrawable`)** — 업데이트 팝업·설치 권한 안내·서명 불일치 다이얼로그 등 모든 모달(`STYLE_DIALOG`)이 이제 `dock_glass_pct`와 `card_glass_pct` **둘 다에서 완전히 제외**되고, 라이트/다크 모두에서 항상 고대비 불투명 표면(fill alpha **255**, 고정된 아주 옅은 광택 `DIALOG_GLOSS = 0.30`)으로 그려집니다. `DIALOG_PERCENT = 0`, `dialogPercent()`는 카드 값을 무시해 항상 0, `previewTargets()`는 두 채널 모두에서 다이얼로그를 `false`로 돌려주며, `previewDockTransparency()`/`previewCardTransparency()`는 팝업 드로어블을 건드리지 않고 `applyPercent()`도 다이얼로그를 무시합니다. 전용 단위 테스트 추가.
- **배경을 깔끔한 순수 뉴트럴 화이트/다크로 (`AmbientBackground`)** — v1.2.1의 색 그라데이션과 라디얼 오브 3개를 전부 제거하고 2색 뉴트럴 세로 그라데이션만 남겼습니다. 라이트 `#F7F8FA` → `#F5F6F8`, 다크 `#101216` → `#0C0E12`. 노란/파란/보라 오브·화려한 배경 없음, `draw()` 할당 0.
- **UI 디테일 전수 점검 (라이트/다크 × 6개 언어 × 360 dp ~ 가로)** — 하단 도크 선택 탭 알약 최소 채움 0.45→**0.75**(기본 알파 0x4D)로 100% 투명에서도 선택 탭이 뚜렷함; 선택 셀 비선택 테두리를 라이트 `#74879D`·다크 `#5A6A80`으로 강화(뉴트럴 배경 대비 3.4:1, 선택 테두리·체크 배지 4.5:1 이상); 슬라이더 손잡이 26dp에 `setThumbOffset(13dp)`를 명시해 0%/100% 잘림 방지 및 트랙 대비 강화(라이트 `#8C9DB1`·다크 `#55657A`); `BACKGROUND` 카드 3개 버튼을 하나의 세로 그룹(배터리 최적화 primary + 자동 시작·앱 정보 tonal, 3줄 줄바꿈)으로 정돈; `LANGUAGE` 자동 셀을 항상 전체 폭 세로 행으로 바꿔 600 dp 이상에서 태국어 라벨 잘림 수정; 푸터·도크 여유 58 dp(136 − 64 − 14) 검증.
- **배터리 최적화: 유휴 재렌더링·타이머 제거 (`GlassDock`, `Views.PageScrollView`, `MainActivity`)** — 도크 블러 백드롭이 스냅샷 `RenderNode`를 캐시하고 `dirty`일 때만 다시 캡처·블러합니다(페이지 `draw()` 훅·숨김 애니메이션·투명도/크기 변경 시에만 dirty, 100%에서 무시, 숨김 중 스냅샷 중단, `capturing` 루프 가드). 1초 재연결 카운트다운은 화면이 보이고(`onResume`~`onPause`) 실제 재연결 대기 중이며 재연결 콜아웃이 있을 때만 돌고, `onPause()`에서 즉시 멈추며 텍스트가 바뀔 때만 `setText()`합니다.
- 버전: `v1.2.2` (`versionName="1.2.2"`, `versionCode="42"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.2` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,370(+26, 신규 `eleventhRound` 및 기존 라운드 갱신) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,632체크**).
- 릴리스 노트: [docs/releases/v1.2.2.md](docs/releases/v1.2.2.md)

## 변경점 (v1.2.1)

- **긴급 수정: 100% 투명도가 불투명한 회색 판처럼 보이던 문제 (`LiquidGlassDrawable`)** — 7겹 앰비언트 그림자와 접촉 그림자가 유리 **안쪽까지** 칠해져 반투명/투명 유리 밑으로 회색이 비치던 근본 원인을 고쳤습니다. 이제 그림자는 `canvas.clipOutPath(glassPath)`로 유리 외곽 **바깥쪽에만** 그려집니다. 100%에서 카드·하단 도크의 `fill` alpha는 0, 상단 sheen·하단 bounce는 0으로 완전히 빠지고(`highlightScale(100)=0`, 0이면 sheen/bounce 드로우 생략), 하단 도크 뒤 블러(`GlassDock.Backdrop`, API 31+)도 도크 투명도에 비례해 0~12dp로 줄다가 100%에서 **아예 그리지 않습니다**(`GlassOpacity.backdropAlpha`, `node.setRenderEffect(null)`). 100%에서는 1dp 스페큘러 테두리·0.75dp 내측 림·은은한 바깥 그림자만 남아 뒤의 카드·글자·그라데이션이 뿌옇지 않고 선명하게 비칩니다. 선택 탭 인디케이터 알약도 투명도에 따라 맑아지고(최소 45% 농도) 테두리는 유지됩니다. 라이트 모드 유리 테두리 대비를 강화했습니다.
- **투명도 슬라이더 2개 완전 분리 (`GlassOpacity`, `dock_glass_pct` / `card_glass_pct`)** — `하단 바(독) 투명도`(하단 플로팅 캡슐 + 선택 알약 + 도크 블러)와 `카드 투명도`(카드 표면, 팝업은 카드 값을 따르되 최대 50%로 제한)를 각각 0~100%로 조절합니다. 드래그 중 `previewDockTransparency`는 캡슐만, `previewCardTransparency`는 카드/팝업만 즉시 재도장(`invalidateSelf`)하고 각각 따로 저장되어 서로 영향을 주지 않습니다. 기본값은 하단 바 50%, 카드 20%. v1.2의 단일 `glass_pct` 값은 **하단 바에만** 자연스럽게 이전되고(100%였던 사용자는 하단 바 100% 유지), 카드는 읽기 좋은 기본값 20%로 시작해 예전에 100%로 내렸을 때 카드가 사라지던 문제를 없앴습니다. v1.1 프리셋(`clear`/`medium`/`dense` → 83/50/22%)도 하단 바 마이그레이션에 유지됩니다.
- **라이트 모드 선택 버튼 대비 수정 (`Views.iconChoiceCell`, `Views.langChoiceCell`)** — 선택되지 않은 선택 셀(테마 `다크`/`라이트`, 언어, 아이콘)이 배경·테두리 없이 떠 있던 것을 `op_choice_fill` 배경 + 1dp `op_choice_stroke` 테두리로 바꿔 라이트·다크 모드 모두에서 버튼으로 또렷하게 보이게 했습니다. 선택 셀은 `op_primary_container` 배경 + 2dp `op_primary` 테두리 + `op_primary` 글자, 비선택 셀은 `op_text` 글자로 6개 언어 모두 대비를 확보했습니다.
- **LIQUID GLASS 슬라이더 UI 개선 (`Views.styleGlassSlider`, `sliderThumb`, `SliderTrack`)** — 기본 SeekBar thumb 대신 26dp 원형 강조색 손잡이(대비 링 + 광택 점)와 8dp 두께의 둥근 트랙(진행 채움 강조색)을 직접 그려 라이트 모드에서도 손잡이가 선명합니다. 각 섹션은 상단 좌측 라벨 + 상단 우측 `XX%` 알약 배지, 가운데 슬라이더(좌우 14dp 패딩으로 0%/100%에서 thumb 잘림 없음), 하단 좌측 `0% · 불투명` / 하단 우측 `100% · 가장 투명` 배치로 360dp~가로 모드에서도 잘리지 않습니다. 라벨은 최대 2줄, 배지는 한 줄 고정.
- **은은한 앰비언트 배경 (`AmbientBackground`)** — 라이트 모드는 하늘·라벤더·실버빛 세로 그라데이션과 3개의 부드러운 라디얼 오브, 다크 모드는 어두운 남색·보라·틸 오브를 배경에 깔아 100% 투명 유리 너머로 색감과 깊이가 비치게 했습니다. 스크롤 영역은 투명해져 카드·하단 도크 뒤로 배경이 그대로 보입니다(그리기 할당 0, 블러 API 미사용).
- 기타: `MainActivity` 상단/본문 배경을 `AmbientBackground`로 교체, `GlassDock` 스크롤 무효화는 API 31+ 백드롭 자식이 있을 때만 수행, 6개 언어 라벨·설명·접근성 문구 추가/갱신.
- 버전: `v1.2.1` (`versionName="1.2.1"`, `versionCode="41"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2.1` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,344(+34, 신규 `tenthRound` 및 `ninthRound` 갱신) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,606체크**).
- 릴리스 노트: [docs/releases/v1.2.1.md](docs/releases/v1.2.1.md)

## 변경점 (v1.2)

- **백그라운드 설정 바로가기 (PadCTS 전용, HOME 탭 `BACKGROUND` 카드)** — Breeno 로그 감시가 ColorOS에서 꺼지지 않도록 ① 배터리 최적화 제외 목록(`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, 추가 권한 없음 — `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`는 쓰지 않아 권한 5개 유지) ② ColorOS·OxygenOS 자동 시작/백그라운드 활동 관리(알려진 내부 액티비티를 최신 OPlus 패키지부터 순차 시도) ③ 앱 상세 정보를 여는 버튼을 추가했습니다. 후보마다 `ActivityNotFoundException`·`SecurityException`을 포함한 모든 `RuntimeException`을 잡아 실패하면 앱 상세 정보로 폴백하고 안내 토스트를 띄웁니다(크래시 금지). 배터리 최적화 상태는 `PowerManager.isIgnoringBatteryOptimizations()`로 읽어 정직하게 표시합니다. 후보 목록·검증은 순수 Java `BackgroundSettings`로 분리했습니다.
- **앱 실행 시 업데이트 팝업 + ON/OFF 토글 (`UpdatePopup`, `UpdateCenter`)** — SETTINGS → UPDATE 카드에 **`실행 시 업데이트 알림 팝업`** 스위치(기본 ON)를 추가했습니다. ON이면 앱을 열 때 GitHub 최신 릴리스를 조용히 확인하고 새 버전이 있으면 바로 Liquid Glass 팝업으로 안내합니다(짧은 중복 방지 쿨다운 **2분**, 실패 후 재시도 15분, 같은 버전 `[나중에]` **24시간 스누즈 유지**, 오프라인·403은 조용히 무시). OFF면 자동 확인·팝업 없이 `[업데이트 확인]` 버튼으로만 확인합니다. 수동 확인/`SingleFlight`/재생성 이어받기(`adoptCheck`·`adoptDownload`) 회귀 없음.
- **고급 Liquid Glass UI/UX + 투명도 0~100% 슬라이더 (`GlassOpacity`, `LiquidGlassDrawable`)** — SETTINGS에 **`LIQUID GLASS`** 카드를 추가하고 0~100% `SeekBar`로 카드·하단 캡슐 바·팝업 유리의 투명도를 1% 단위로 조절합니다(현재 % 실시간 표시, 드래그 중 모든 유리 표면 즉시 재도장, 자동 저장, 0%=완전 불투명·100%=가장 투명). 기존 프리셋 값(`clear`/`medium`/`dense`)은 83%/50%/22%로 자연스럽게 마이그레이션합니다. 유리 질감은 7겹 앰비언트 그림자 + 접촉 그림자, 3색 세로 그라데이션 틴트, 다단 스페큘러 상단 시안, 은은한 하단 바운스 하이라이트, 1dp 그라데이션 스페큘러 테두리 + 0.75dp 내측 림(inner rim)으로 고급화했고, 카드 패딩 20dp·모서리 22dp(팝업 30dp)·버튼 50dp/모서리 16dp·카드 간격 18dp·하단 도크 여백 14dp·페이지 하단 136dp·푸터 여백(14/26dp)·도크 블러 마스크 정렬로 간격과 위계를 정돈했습니다. `onDraw` 할당 0 유지, API 28~35 안전(블러 API 미사용).
- 버전: `v1.2` (`versionName="1.2"`, `versionCode="40"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.2` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,310(+60) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,572체크**).
- 릴리스 노트: [docs/releases/v1.2.md](docs/releases/v1.2.md)

## 변경점 (v1.1.8)

- **좁은 창(360~480 dp) 6개 언어 레이아웃 (`NarrowLayout`)** — 멀티윈도우/분할화면에서 6개 언어 라벨 예산을 전수 점검하고 실제로 잘리던 곳을 고쳤습니다(테스트로 먼저 재현).
  - **5열 아이콘 → 620 dp 미만 3열**: 360 dp 5열은 셀 라벨 폭 54.4 dp라 태국어 "ไทเทเนียม"(96 dp)·러시아어 "Фиолетовый"(74 dp)·일본어 "バイオレット"(72 dp)이 잘렸고, 600 dp 넓은 화면 5열도 93.6 dp로 96 dp에 2.4 dp 모자랐습니다(정확한 기준은 612 dp). `NarrowLayout.iconColumns()`가 620 dp 미만에서 3열(3+2, 빈 스페이서로 같은 셀 폭)을 쓰고 라벨은 최대 2줄 + `ellipsize=END`.
  - **3열 언어 선택 → 410 dp 미만 2열**: 360 dp 3열의 선택 셀은 체크 배지(22 dp)를 빼면 글자 폭 53.3 dp뿐이라 "English"·"Русский"(65.1 dp)이 `Englis…`로 잘렸습니다. `NarrowLayout.languageColumns()`가 410 dp 미만에서 2열(3행 × 2)을 씁니다. 전체 폭 Auto 셀은 태국어 "อัตโนมัติ (ภาษาของอุปกรณ์)"(294 dp)이 360 dp에서 한 줄(254 dp)을 넘어 2줄을 허용합니다.
  - **STATUS 상태 pill → 600 dp 미만 라벨 아래**: 오른쪽 pill(태국어 "กำลังเชื่อมต่อใหม่" 192 dp)이 360 dp에서 라벨 폭을 58 dp로 압박해 가장 긴 항목(태국어 "ตัวเฝ้าดูบันทึก Breeno" 211 dp)이 4줄로 찢어졌습니다. `Views.checkRow()`가 600 dp 미만에서 pill을 라벨 아래로 내리고 라벨을 최대 2줄로 감쌉니다.
  - **Liquid Glass 다이얼로그 버튼 → 600 dp 미만 세로**: 360 dp 다이얼로그(328 dp)의 반폭 버튼은 글자 폭 92 dp뿐이라 러시아어 "Открыть настройки"(154 dp)·태국어(150 dp)·영어(117 dp)가 두 줄로 접혔습니다. `Views.actions(box)`로 600 dp 미만 세로 배치, 서명 불일치 다이얼로그의 "앱 설정 열기" 버튼(134~346 dp)은 `Views.buttonColumn(box)`으로 항상 세로.
  - **하단 탭 라벨 ellipsize 안전장치**: 3열 캡슐은 360 dp에서 셀 104 dp이고 가장 긴 러시아어 "Руководство"(75 dp)가 들어가지만, 마지막 안전장치로 `ellipsize=END`를 더했습니다.
- **GUIDE 버전 규칙 사슬 갱신** — `GUIDE-v1.0.md`의 버전 규칙 목록이 `v1.1.6`에서 끊겨 있던 것을 `v1.1.7`·`v1.1.8`까지 이어 적었습니다.
- 버전: `v1.1.8` (`versionName="1.1.8"`, `versionCode="39"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.8` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,250(+32) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 **1,512체크**).
- 릴리스 노트: [docs/releases/v1.1.8.md](docs/releases/v1.1.8.md)

## 변경점 (v1.1.7)

- **`deliver()`·확인 결과 전달 직전 재생성 경합 창 (`SingleFlight`, `UpdateCenter`)** — 이전에는 백그라운드 작업이 끝난 자리에서 `downloadInFlight`/`checkInFlight`를 먼저 `false`로 내리고 나서 `MAIN.post()`로 콜백을 전달했습니다. 그 사이 화면이 재생성돼 `adoptDownload()`/`adoptCheck()`를 부르면 이미 `false`라 이어받지 못하고, 결과는 파괴된 이전 화면의 콜백으로 가 버렸습니다(테스트로 먼저 재현). 이제 `SingleFlight`(순수 Java, `IDLE → RUNNING → DELIVERING → IDLE`)가 백그라운드 완료 후 메인 스레드 `take()` 직전까지 슬롯을 열어 두어, 그 창에서 재생성된 화면도 콜백을 이어받아 결과를 받습니다. 다운로드가 중복 요청되면 두 번째 전송을 큐에 쌓지 않고 콜백만 넘겨받습니다.
- **업데이트 확인·다운로드가 같은 단일 스레드 큐를 공유 (`CHECK_NET` 분리)** — 확인은 `CHECK_NET`, 다운로드는 `NET`으로 각각 단일 스레드 큐를 나눴습니다. 다운로드가 진행 중일 때 들어온 확인 요청이 APK 전송이 끝날 때까지 대기하지 않게 했습니다.
- **감시자 7차 재점검 (변경 없음)**: `WatcherService`의 `ACTION_SCREEN_ON`/`ACTION_USER_PRESENT` 연타 — `wake` 수신기가 `pending`이 참일 때만 동작하고 `reconnect`가 `startLoop(++generation)` 전에 `pending = false`로 만들기 때문에 두 번째 브로드캐스트는 `su`를 다시 실행하지 않습니다. `WarmHelper`/`WarmClient`는 응답 지연 시 `REQUEST_TIMEOUT_MS`(900 ms)·`START_PING_TIMEOUT_MS`(2.5 s)에 맞춰 클라이언트를 poison하고 파이프를 닫아 늦게 도착한 응답이 다음 요청으로 읽히지 않습니다. `TriggerRunner`(단일 스레드), `LogLineMatcher.Gate`에서 새 결함 없음. 업스트림 `JngVedere/OPD2515_CST`(`6df27c2`) 변동 없음.
- 버전: `v1.1.7` (`versionName="1.1.7"`, `versionCode="38"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.7` · 권한 5개(`READ_LOGS` 없음, 훅 0개) 유지.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,218(+17) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,480체크).
- 릴리스 노트: [docs/releases/v1.1.7.md](docs/releases/v1.1.7.md)

## 변경점 (v1.1.6)

- **사라진 대기 APK의 환경설정 잔존 (`UpdateCenter.pendingApk`, `AppUpdater.pendingState`)** — `cache/updates`의 APK 파일이 사라졌거나(OS가 캐시 정리·파일 삭제) 저장된 이름이 안전한 이름이 아니면 `pendingApk()`는 `""`만 돌려주고 `pending_apk`/`pending_sha` 키를 그대로 남겼습니다(이미 설치한 버전일 때만 지움). 이제 `AppUpdater.pendingState(name, validName, fileExists, currentVersion)`이 `PENDING_NONE`/`PENDING_USE`/`PENDING_CLEAR`를 판정하고, `pendingApk()`가 CLEAR(파일 없음·잘못된 이름·이미 설치·더 오래된 버전)일 때 두 키를 모두 지웁니다. `pendingSha()`도 대기 APK가 실제로 사용 가능할 때만 값을 돌려줍니다.
- **업데이트 확인 중 화면 재생성 (`UpdateCenter.adoptCheck`, `MainActivity.handleAdoptedCheckResult`)** — 수동 [업데이트 확인]/[업데이트 설치]의 확인이 진행 중일 때 화면이 재생성되면 이전 인스턴스의 콜백이 `alive()`에서 버려져 대화상자·오류가 사라지고 `updateChecking`/`updateBusy` 가드도 초기화됐습니다(버튼이 다시 눌려 확인이 중복 실행될 수 있음). 이제 `UpdateCenter`가 확인을 한 건만 실행하고(실행 중 재진입 시 콜백 교체), 재생성된 화면이 `isCheckInFlight()`/`adoptCheck()`로 busy 행·가드를 복원하고 결과를 이어받습니다. 조용한 실행 시작 확인은 `checkQuiet()`로 분리해 재생성 화면이 이어받지 않습니다(busy 행 없음 유지).
- **저장 중 비검사 예외에도 `.part` 정리 (`AppUpdater.storeVerifiedApk`)** — `catch (IOException)`만 잡아 RuntimeException/Error(예: OOM·ROM 저장 래퍼)에서 `PadCTS-<버전>.apk.part`가 남았습니다. `try (FileOutputStream out = opener.open(tmp))` + `catch (IOException)`/`catch (RuntimeException | Error)`로 어느 실패에서도 `.part`를 지우고 다시 던집니다. 테스트 이음새 `StreamOpener` 추가(이전 catch로는 RuntimeException 뒤 `.part` 잔존·이전 검증 APK 유지 재현).
- **다운로드 작업 전체를 `catch (Throwable)` + 단일 `deliver()`로 (`UpdateCenter.downloadAndVerify`)** — 자산 선택·SHA 다운로드·저장 단계에서 비검사 예외가 나면 `deliver()`가 호출되지 않아 `downloadInFlight=true`가 영구히 남고(재생성 화면이 "다운로드 중…"에 갇히고 버튼 비활성) 되었습니다. 백그라운드 작업 전체를 한 `try`로 감싸 어느 경로에서도 정확히 한 번 `deliver()`합니다. 업데이트 확인도 `catch (Throwable)`로 감싸 실패로 보고하고 in-flight를 항상 해제합니다.
- **설치 화면을 `resolveActivity()`로 막던 게이트 제거 (`UpdateCenter.launchInstall`)** — Android 11+(targetSdk 35)에서 `Intent.resolveActivity()`는 패키지 가시성 필터를 받으므로 시스템 설치 프로그램이 보이지 않으면 `startActivity()`가 실제로 열 수 있어도 `null`을 돌려줄 수 있습니다(Android 문서 권장: 인텐트를 직접 실행하고 `ActivityNotFoundException` 처리). 이제 `startActivity(i)`를 바로 실행하고 `ActivityNotFoundException`/기타 RuntimeException만 실패로 보고합니다.
- **감사 결과 변경 없음**: `WatcherService` 전 라인(`startLoop`/`finishLoop`/`onDestroy`/`onStartCommand`/`START_STICKY` null 인텐트 복구, `WATCH_STOP_LOCK`+`generation`, 스톨 프로브, 웜 헬퍼 재시작, WakeLock 없음)에서 레이스·누수·NPE 없음. 업스트림 `JngVedere/OPD2515_CST`(`6df27c2`) 변동 없음.
- 버전: `v1.1.6` (`versionName="1.1.6"`, `versionCode="37"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.6`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,201(+24) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,463체크).

## 변경점 (v1.1.5)

- **다운로드 중 화면 재생성 시 완료 콜백 이어받기 (`UpdateCenter.adoptDownload`)** — `UpdateCenter`가 진행 중인 다운로드(+검증)의 콜백을 기억하고, 재생성된 화면의 `onCreate`가 `isDownloadInFlight()`를 보고 "다운로드 중…" 행을 복원하며 콜백을 넘겨받습니다. 다운로드가 끝나면 새 화면이 곧바로 검증된 대기 APK 카드와 설치 화면으로 이어 갑니다. 테마 버튼(상단·`onThemeModeChoice`·`onThemeChoice`)은 업데이트 확인·다운로드 중에는 `recreate()`하지 않습니다.
- **알림이 꺼진 감시 상태 정직 표시** — 실행 중인 감시라도 알림 권한(`POST_NOTIFICATIONS`)이나 앱 알림 스위치가 꺼져 있으면 상태 알림과 그 안의 [끄기] 버튼이 보이지 않습니다. TRIGGERS의 실행 콜아웃(`watch_running_no_notif_body`, WARNING 톤)과 STATUS 감시 행(`sc_watch_on_no_notif_msg`, WARNING 톤)이 앱 안 [Breeno 로그 감시 끄기] 버튼을 안내합니다(6개 언어). 알림이 정상일 때의 기존 문구·성공 톤은 유지합니다.
- **`UpdateProvider.query()` projection 위생 (`AppUpdater.sanitizeProjection`)** — 요청 projection에서 null·빈 열 이름을 걸러내 `MatrixCursor`가 null 열 이름으로 만들어지지 않게 하고(호출자의 `columnName.equals(...)` 크래시·프로세스 간 창 브리지 문제 예방), `_data` 같은 알 수 없는 열은 요청대로 열을 두고 값만 null로 돌려줍니다. null projection이나 사용 가능한 이름이 없으면 `_display_name`·`_size`(AndroidX FileProvider와 같은 두 열)로 폴백합니다.
- **`logcat -T 1` 재생 줄 + 중복 `POWER` 조합 테스트 보강** — 최근/오래된 재생 `POWER`, 재생 뒤 라이브 중복 `POWER`(+1.2초)와 꼬리 `HOME`(+2ms), 재생 `HOME` 꼬리, 워터마크 경계(`entry == watermark`)를 단위 테스트로 고정(동작 변경 없음).
- 버전: `v1.1.5` (`versionName="1.1.5"`, `versionCode="36"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.5`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,177(+32) · `padcts.sh` 91 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,439체크).

## 변경점 (v1.1.4)

- **중복 `onLongPress` 줄의 꼬리 시각 갱신 (`LogLineMatcher.Gate`)** — 신선도 검사를 통과한 모든 `POWER` 줄(디바운스로 거절되는 중복 포함)에서 `lastPower`를 갱신합니다(참고 `OPD2515_CST` `LogTrigger.Gate`와 동일). 이전에는 수락된 줄만 갱신해, 첫 줄 0.9~1.499초 뒤 중복 줄의 `POWER_TAIL`(1초) 꼬리가 창 밖에서 `HOME`(서클 투 서치)으로 **오발화**할 수 있었습니다. 재생·오래된 `POWER` 줄은 여전히 꼬리 규칙 전에 거절됩니다.
- **`padcts.sh` 동결 감시 정직 표시** — `is_watcher_runnable()`이 `/proc/<pid>/stat`의 마지막 `)` 뒤 상태 문자(`T`/`t`/`Z`/`X`/빈 값), `wchan`의 `freez`(`do_freezer_trap`), `cgroup.events`의 `frozen 1`이면 `watcher=stopped`로 보고합니다(`Commands.watchAliveScript()`와 동일 규칙, `PADCTS_PROC`/`PADCTS_CGROUP` 테스트 이음새). `watch-stop`은 `is_watcher_pid()`로 동결된 감시도 정리합니다.
- **업데이트 APK 원자적 저장 (`AppUpdater.storeVerifiedApk`)** — `.part` 기록·fsync → 같은 파일시스템 rename으로 원자적 교체 → 그다음에 옛 `PadCTS-*.apk`·`*.part` 정리. `UpdateCenter.downloadAndVerify`가 이 경로를 쓰며, 저장 실패 시 이전에 검증한 대기 APK를 그대로 두고 새 부분 파일만 지웁니다. `isSafeApkName`은 `UpdateProvider`와 같은 규칙입니다.
- **GUIDE FAQ 9 — ColorOS App Quick Freeze (`com.oplus.athena`)** — 6개 언어로 추가, GUIDE·README·docs/README 5개 언어 반영. 배터리 설정에서 PadCTS를 앱 빠른 동결에서 빼고 자동 실행·백그라운드 활동을 허용하며, `adb shell pm disable-user --user 0 com.oplus.athena`(되돌리기 `pm enable`)와 RAM 확장·최근 앱 전체 닫기 영향까지 안내합니다.
- 버전: `v1.1.4` (`versionName="1.1.4"`, `versionCode="35"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.4`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,145(+21) · `padcts.sh` 91(+11) · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,407체크).

## 변경점 (v1.1.3)

- **업데이트 카드 상시 [업데이트 설치] 버튼** — 새 버전을 이미 알고 있으면(`UpdateCenter.available`) 내려받은 APK가 없어도(팝업 [나중에] 뒤 등) 카드에 `[업데이트 설치 (v…)]` 버튼을 표시합니다(PadFont v1.1.1+와 동등). `onUpdateInstallClick()`이 최신 릴리스를 다시 확인해 바로 `startUpdateDownload()`로 다운로드·SHA-256 대조·설치 화면으로 이어 갑니다. 새 문구 `update_install_card_btn` 6개 언어.
- **재연결 카운트다운 실시간 갱신** — TRIGGERS·STATUS의 재연결 콜아웃이 1초마다 `nextRetryInSeconds()`를 다시 그립니다(`Views.calloutBody`·`reconnectTick`). 이전에는 상태 브로드캐스트 때만 그려져 60초 백오프 동안 “약 60초”가 정지해 있었습니다. 화면이 꺼져 재확인을 미루는 `reconnect` 경로도 새 마감을 `notifyState()`로 알립니다.
- **`Commands.watchAliveScript()` 필드 밀림 수정** — `/proc/<pid>/stat`의 상태 문자를 마지막 `)` 뒤에서 잘라 읽습니다. comm에 공백·닫는 괄호가 있으면 `cut -d' ' -f3`가 엉뚱한 토큰을 읽어 SIGSTOP된 감시를 생존으로 잘못 보고했습니다(실제 프로세스와 가짜 `/proc`로 재현·수정 확인).
- **cgroup 동결(cached-apps freezer · Hans) 감지** — 동결된 프로세스는 `/proc` 상태가 `S`로 남으므로 `wchan`이 `do_freezer_trap`이거나 프로세스 cgroup의 `cgroup.events`가 `frozen 1`이면 정지로 판정합니다(최신 커널의 `get_signal` wchan도 `cgroup.events`로 잡음).
- **서명 회전(lineage) 부분집합 비교** — `AppUpdater.signerSetCoveredBy()`를 추가해 설치된 앱 서명이 APK 서명 이력에 포함되면 호환으로 봅니다(`UpdateCenter.signerState`). PadFont v1.1.3 `InstallCheck.signersCoverInstalled()`와 동일 규칙.
- 버전: `v1.1.3` (`versionName="1.1.3"`, `versionCode="34"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.3`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,123(+24) · `padcts.sh` 80 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,374체크).

## 변경점 (v1.1.2)

- **인앱 업데이트 403 폴백** — GitHub REST API가 403(공용 IP 속도 제한)·5xx·타임아웃이면 `https://github.com/WaraGe/PadCTS/releases/latest`의 302 `Location`에서 최신 태그를 읽어 `PadCTS-<버전>.apk`·`.apk.sha256` URL을 구성하는 폴백(`fetchLatestFromUrls`·`fetchLatestTag`·`tagFromReleaseLocation`·`fallbackRelease`)으로 확인합니다(PadFont v1.1.1과 동등). 둘 다 실패하면 두 오류를 함께 표시합니다.
- **SHA-256 두 출처 대조** — API `digest`와 `.sha256` 자산을 둘 다 확인해 일치할 때만 설치합니다(`AppUpdater.reconcileSha`). 불일치면 `update_sha_failed`로 중단합니다.
- **설치 왕복·설치 화면 보강** — `waitingInstallPermission`을 환경설정(`KEY_WAIT_INSTALL`)에 저장해 설정 다녀오는 동안 재생성돼도 자동 설치를 이어가고(첫 `onResume` 포함), `ACTION_VIEW`에 `ClipData` 읽기 권한을 더하고 `resolveActivity`가 없으면 오류를 표시합니다. 서명 비교는 `hasMultipleSigners() ? getApkContentsSigners() : getSigningCertificateHistory()`(서명 회전 대응). 업데이트 설치 직후 `available()`이 남아 있던 “새 버전” 표시를 즉시 정리합니다.
- **감시 `-T 1` 되감기 줄 오판 수정** — `LogLineMatcher.lineTimeMillis`와 `WatchPolicy.outputProvesLive`(5초 이내)로 실제 살아 있는 로그 줄만 세션 출력 증명으로 인정합니다. 이전에는 `-T 1`이 되감아 준 버퍼의 오래된 줄 한 줄이 매 세션을 정상으로 만들어, 즉시 끊기는 세션에서 1초마다 `su`를 여는 폭주가 될 수 있었습니다.
- **침묵 스톨 워치독** — 45초 이상 침묵하면(화면 켜짐) `Commands.watchAliveScript()`의 루트 생존 확인(`watch.pid` 생존·cmdline이 watcher·`/proc/<pid>/stat`이 `T`/`Z`/`X` 아님 → `watch-alive=1/0`)을 돌려 동결·좀비 `logcat`을 감지하면 `finishLoop` 재연결로 이어 갑니다. 살아 있으면 확인 간격을 45→90→180→300초로 늘리고 새 로그 줄에서 45초로 초기화합니다. 사유 문구 `watch_reason_stalled` 6개 언어 추가.
- **웜 헬퍼 재시도 백오프** — 시작 실패 뒤 5초마다 `su`+`app_process`를 반복하던 것을 `WARM_RETRY_MS`(60초) 뒤 재시도로 바꿨습니다.
- 버전: `v1.1.2` (`versionName="1.1.2"`, `versionCode="33"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only · UA `PadCTS/1.1.2`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,099 · `padcts.sh` 80 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,350체크).

## 변경점 (v1.1.1)

- **Breeno 로그 감시 브릿지 개편 — `JngVedere/OPD2515_CST`(`LogSession`·재연결)·`WatchPolicy`** — 5회 후 포기하던 재시도 한도를 제거하고 1초→2초→4초→8초→16초→30초→60초 백오프(이후 60초 반복, 정상 세션 뒤 초기화)로 **무한 재연결**합니다. 화면 꺼짐·잠금 중에는 `su`를 새로 띄우지 않고 60초 재확인만 하며 `ACTION_SCREEN_ON`·`ACTION_USER_PRESENT`에 즉시 재연결합니다. 워치독으로 읽기 스레드·`su` 프로세스·상주 웜 헬퍼를 점검하고, 알림·TRIGGERS·STATUS가 ‘재연결 중’·시도 횟수·마지막 원인을 정직하게 표시합니다. 완전 재부팅 뒤 임시 루팅이 복구되면 앱을 열 때 꺼 두지 않은 감시를 자동 재개합니다. `su -c logcat`(READ_LOGS 없음, LogcatManager 팝업 없음)·권한 5개·훅 0개 유지.
- **앱 내 업데이트 점검·수정** — 설치 전 서명 인증서 비교(`GET_SIGNING_CERTIFICATES`)로 서명키 불일치를 미리 안내(앱 정보→제거, ‘그래도 설치 화면 열기’ 제공), `[나중에]`는 24시간 스누즈로 변경, 실패한 확인은 15분 뒤 재시도, 이미 설치된 버전의 대기 APK 정리, GitHub API 버전 헤더(`2022-11-28`), UA `PadCTS/1.1.1`.
- **인앱 아이콘 연동** — 설정에서 고른 아이콘 5종 중 하나가 상단 로고(`logoRes(iconChoice)`)에도 즉시 적용되고 재실행·테마·언어 변경 뒤에도 유지됩니다.
- **테마 자동(시스템)** — 다크·라이트·자동(시스템, `UI_MODE_NIGHT_MASK`) 3가지와 6개 언어 라벨·설명. 시스템 다크 모드 전환 시 화면·도크·리퀴드 글래스·상태바 색상이 즉시 따라 바뀝니다.
- 버전: `v1.1.1` (`versionName="1.1.1"`, `versionCode="32"`) · 서명: 원래 키 `baebebd3…66fdff` v3-only.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 1,067 · `padcts.sh` 80 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,318체크).

## 변경점 (v1.1)

- **서명키 복원 — 원래 서명키로 다시 서명** — 2026-12-25 01:05(KST)에 다른 서명키로 올라갔던 `v1.0`을 대신해, 기존 `v1.0.0`·`v0.3.x`와 **같은 원래 서명키**(인증서 SHA-256 `baebebd3…66fdff`, CN=PadCTS Release)로 `v1.1`을 빌드·서명했습니다. `v1.0.0` 사용자는 덮어쓰기 업데이트가 되고, 새 서명키로 올라간 `v1.0` 설치자는 기존 앱을 삭제한 뒤 `v1.1`을 설치해야 합니다.
- **`v1.0` 개선사항 포함 (그대로 유지)** — Breeno 로그 감시가 예기치 않게 끊기면 1초→16초 간격으로 최대 5회 자동 재시도하고, 화면을 켜면 대기 중인 재시도를 앞당깁니다. 사용자가 직접 끈 감시는 자동으로 다시 켜지지 않습니다. 감시 서비스는 `START_STICKY`와 부팅 횟수(`watch_boot`) 확인으로 복구하고, 앱을 다시 열면 켜 두었던 감시를 자동으로 재시작합니다.
- **하단 도크 배경 블러 · 스크롤 자동 숨김** — 하단 캡슐 내비게이션 뒤를 실제로 블러(`GlassDock.java`, API 31+ `RenderEffect`, 도크 자신은 캡처하지 않음)하고, 아래로 스크롤하면 도크가 숨고 위로 올리면 다시 나타납니다(접근성 터치 탐색 중에는 숨기지 않음).
- **팔레트 정돈** — 다크 배경을 순수 블랙(#000000) 계열, 라이트 배경을 순수 화이트(#FFFFFF) 계열로 조정하고 Liquid Glass 캡슐 투명도·테두리를 다듬었습니다.
- **버전**: `v1.1` (`versionName="1.1"`, `versionCode="31"`) · `AppUpdater` User-Agent `PadCTS/1.1`.
- 테스트: `sh tests/run-tests.sh` 전체 통과 — JVM 992 · `padcts.sh` 80 · CI 도우미 38 · setup 스크립트 26 · setup-unix flow 107체크(합계 1,243체크).

## 변경점 (v1.0.0)

- **🎉 PadCTS 정식 v1.0.0 출시** — OPD2515 · ColorOS 17 실기기에서 **전원 버튼 길게 누르기(제미나이)** 와 **하단 바 길게 누르기(서클 투 서치)** 모두 성공 확인했습니다. 실기기에서 확인된 필수 팁 2가지를 GUIDE에 추가했습니다: Breeno(`com.heytap.speechassist`)가 "없음(삭제됨)"일 때 복구 명령(`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`)과 **설정 → 시스템 탐색 → 제스처 → "제스처 가이드 바를 길게 눌러 Breeno 활성화" ON**.
- **Liquid Glass UI + 3탭 구성** — Morphe `2.8.0-dev.4` 스타일의 반투명 유리 표면(상단→하단 sheen, 1dp 스펙큘러 그라데이션 테두리, 부드러운 외곽 그림자, 200ms 슬라이딩 선택 인디케이터)을 순수 Android API로 구현(`LiquidGlassDrawable.java`, `onDraw` 무할당, API 28~35 안전 폴백). 하단 플로팅 캡슐 네비게이션 바의 **홈(상태·실행) / 설정 / 가이드** 3탭으로 화면을 정리하고, 스크롤 하단에 캡슐 바 높이만큼 패딩을 확보했습니다. 기존 동작(`WarmHelper` 상주 헬퍼, `WatcherService`, 빠른 설정 타일 2종, 최근 앱 숨기기, 아이콘 5종, 6개 언어)은 100% 보존합니다.
- **앱 내 업데이트** — `AppUpdater.java`가 GitHub 최신 릴리스(`/repos/WaraGe/PadCTS/releases/latest`, 8초 타임아웃, UA `PadCTS/1.0.0`)를 하루 1회 조용히 확인하고, 새 버전이 있으면 Liquid Glass 팝업(`[나중에]` / `[업데이트]`)을 띄웁니다. APK와 SHA-256(API `digest` 또는 `.sha256` 자산)을 내려받아 해시를 검증한 뒤에만 앱 전용 `cache/updates/`에 저장하고, 미허용 시 `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`로 안내한 뒤 허용되면 `ACTION_VIEW`로 설치 화면을 엽니다. 파일 제공은 비공개 `UpdateProvider`가 `cache/updates/PadCTS-*.apk`만 읽기 전용으로 제공합니다.
- **권한 정직 업데이트(총 5개)** — 감시용 3개(`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + 업데이트용 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`). `READ_LOGS` · `WRITE_SECURE_SETTINGS` · 외부 저장소 · 접근성 권한 0개, 훅 0개는 그대로입니다.
- **문서 정리** — 6개 언어 README를 v1.0.0 정식·실기기 검증 완료·필수 팁·권한 5개로 갱신하고, 길었던 과거 변경점(`v0.1.0` ~ `v0.3.3`)은 `CHANGELOG.md`로 분리했습니다.
- 버전: `v1.0.0` (`versionName="1.0.0"`, `versionCode="29"`).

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
