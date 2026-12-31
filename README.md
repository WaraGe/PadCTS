<div align="center">

# PadCTS

**한국어** | [English](docs/README.en.md) | [中文](docs/README.zh.md) | [日本語](docs/README.ja.md) | [Русский](docs/README.ru.md) | [ไทย](docs/README.th.md)

**OPPO Pad Mini · OPD2515 · ColorOS 17**　[최신 배포 APK](https://github.com/WaraGe/PadCTS/releases/latest) · [상세 설치 가이드](GUIDE-v1.0.md) · [변경 이력](CHANGELOG.md)

**v2.0.0** · **최종 안정화 메이저 릴리스 — 새 기능 없이 전체 코드 감사·마감 4건(`WatcherService.lastEventText` 타입 안전 pref 읽기 · `LiquidGlassDrawable.uiPrefs` 방어 스냅샷 · `UpdateCenter.pendingApk` 설치 후 남은 대기 APK 정리 · `MainActivity` 알림 권한 요청 중 재생성 시 `notifRequestForWatch` 보존) + 858개 문자열×6개 언어·UI/UX 마감 재점검 + 문서 정리** — 중국롬 OPD2515 기준 마지막 안정화 릴리스이며, 글로벌롬에서도 기본 기능(빠른 설정 타일·홈 원탭 실행·앱 내 업데이트)을 그대로 쓸 수 있습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v2.0.0 릴리스 노트](docs/releases/v2.0.0.md).

> **글로벌롬 참고** · 이 릴리스는 중국롬 OPD2515(ColorOS 17) 기준의 마지막 안정화 릴리스입니다. 글로벌롬(OPD2516 등)에서는 Breeno 로그 감시 없이도 **기본 기능**(빠른 설정 타일 2종 — 서클 투 서치·제미나이, 홈 원탭 실행, 임시 루팅 `su` 호출, 앱 내 업데이트)을 그대로 사용할 수 있습니다.

**v1.3.26** · **저장 공간 정리 안내(`UpdateStorage` — 받아 둔 업데이트 파일과 오래된 `.idsig`/`.part` 잔존 용량을 십진 `KB`·`MB`로 보여 주고 원탭 정리 · NOFOLLOW·디렉터리 안전, NextStop v0.1.42·PadFont v1.3.23·PadGuard v0.3.15 패리티) + `[기록 요약]` 바로가기 최근 실패 우선·교대 배분(`UpdateHistory.SummaryShortcut`·`summaryFilterShortcuts`·`newestFailure`, 0건 분류 숨김) + 다운로드 기록 줄 HTTP 5xx 클래스 라벨 통일(`HTTP 503 (HTTP 5xx)`, `reasonLabel`) + 교차 패치·심층 감사(`DownloadHistory.normalizeFilter` 길이 상한·`showInstallBlockedDialog(reason, fileName)`·`pendingSizeBytes` NOFOLLOW))** — 오래된 업데이트 잔존 파일을 한 번에 정리하고, 기록 요약 바로가기는 더 최근 실패 쪽을 먼저 주거나 번갈아 배분하며, HTTP 5xx 실패는 `HTTP 503 (HTTP 5xx)`로 코드와 분류를 함께 보여 줍니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.26 릴리스 노트](docs/releases/v1.3.26.md).

**v1.3.25** · **TLS 전용 분류 칩·건수 분리(`UpdateHistory.FILTER_TLS`·`DownloadHistory.FILTER_TLS`, `failureCategory`·`failureClassOf`, `update_dl_class_tls`, 칩 `TLS 1`·건수 줄·`[기록 요약]` 바로가기, PayCal v0.6.9·SmoothOS v0.6.4 패리티) + 분류 칩 다시 탭 시 `전체` 해제·포커스/접근성 보강(`toggleSelection`, `pendingChipFocusTag`·`focusChipView`, 바로가기 버튼 `필터 적용: …` TalkBack 문구, SmoothOS v0.6.4·PadRemote v0.1.41 패리티) + 대기 APK minSdk·동일 versionCode 사전 안내·차단 시 `[설치]` 비활성·`[파일 지우기]` 안내(`pendingCompatNotice`, `InstallCheck.pendingBlock`, `update_install_blocked_btn`, `update_pending_delete_hint`) + 확인 실패 `그 밖의 실패` 전용 다음 행동(`update_next_other`, `categoryNextAction`, v1.3.24 후보 2) + 교차 패치·심층 감사(`installedVersionCodeCache`)** — TLS 실패가 자기 칩과 건수로 분리되고, 분류 칩을 다시 누르면 `전체`로 풀리며, 설치 불가능한 대기 APK는 미리 안내하고 `[설치]`를 잠급니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.25 릴리스 노트](docs/releases/v1.3.25.md).

**v1.3.24** · **확인 기록 6건 이상 기본 5건 접힘 + `[자세히 보기]`(`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`·`collapsible`·`visibleRecords`, PayCal v0.6.8·PadRemote v0.1.40·SmoothOS v0.6.2 패리티) + `[기록 요약]` 필터 상태 줄·분류 바로가기 버튼(최대 2개·전체 ≤6버튼, `UpdateHistory.filterShortcutLabel`·`DownloadHistory.filterShortcutLabel`·`DownloadHistory.visibleCategoryFilters`, `SUMMARY_MAX_FILTER_SHORTCUTS = 2`) + 모르는 다운로드 결과 코드 집계 일관성 + `[되돌리기]` 확인 창 화면 재생성 유지(`undoDialogKind`·`restoreUndoDialogAfterRecreate`·`canUndo`·`undoableCheckHistoryCount`·`dialogDismissHook`) + 교차 패치·심층 감사(`UpdateHistory.line` 상세 우선 분류)** — 확인 기록도 6건 이상이면 최신 5건만 접어 `[자세히 보기]`로 최대 10건을 펼치고, `[기록 요약]`에 1건 이상 있는 실패 분류 바로가기(`확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1`)가 붙습니다. 화면 재생성 뒤에도 `[되돌리기]` 확인 창이 남으며, 확인 기록 줄 라벨은 400자 상세를 먼저 보고 분류합니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.24 릴리스 노트](docs/releases/v1.3.24.md).

**v1.3.23** · **확인·다운로드 필터 pref 시작 시 1회 정리·이전(`isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`, `UpdateHistory.PREF_FILTER`·`DownloadHistory.PREF_FILTER`, `MainActivity.cleanUpdateFilterPrefs`) + HTTP 5xx·TLS 전용 라벨·다음 행동(`update_next_5xx`·`update_next_tls`·`update_dl_next_5xx`·`update_dl_next_tls`, `확인 실패 상세 · HTTP 5xx`·`다운로드 실패 상세 · HTTP 5xx`) + 400자 상세 분류(`UpdateHistory.classifyText`·`classifySource`, detail 우선 `failureCategory`·`nextAction`·`detailTitle`·`summaryLine`) + 다이얼로그 상자 바닥값(`NarrowLayout.dialogBoxCapPx`, `GlassDialogBox`) + `[진단 공유]` 머리말 `effectiveFilter` 정합 + 교차 패치·심층 감사)** — 손상·미지의 필터 값은 시작할 때 한 번 정리되고 앞뒤 공백이 붙은 유효 키는 정확한 키로 이전됩니다. HTTP 5xx·TLS 실패는 각자의 다음 행동 문장과 `HTTP 5xx` 상세 제목을 받고, 400자 상세로 분류해 카드 라벨 뒤쪽의 상태 코드도 놓치지 않으며, 다이얼로그는 짧은 화면·큰 글꼴에서도 하단 버튼을 지킵니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.23 릴리스 노트](docs/releases/v1.3.23.md).

**v1.3.22** · **확인 기록 실패 분류 필터 칩(`UpdateHistory.FILTER_HTTP_403`·`FILTER_HTTP_5XX`·`FILTER_TIMEOUT`·`FILTER_OFFLINE`·`FILTER_OTHER`, `failureCategory`, `visibleCategoryFilters`, `effectiveFilter`, 건수 배지) + 확인·다운로드 실패 분류 건수 요약(`categoryCountsLine`·`summaryCategoryLine`·`diagShareCheckLine`, `[진단 공유]` 머리말 확인 분류 → 다운로드 분류) + 지운 기록 1회 되돌리기(`UpdateCenter.undoClearCheckHistory`·`undoClearDownloadHistory`, `CHECK_HISTORY_LOCK`, `[되돌리기]` 확인 창) + 다운로드 기록 5건 접힘·`[자세히 보기]`(`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`, `update_dl_history_open`) + `[기록 요약]` 필터 상태·실패 분류 줄(4인자 `summaryDialogBody`) + 설치 직전 호환성 아카이브 1회 읽기 공유(`AppUpdater.InstallArchive`·`InstallArchiveCache`, `InstallCheck`, `UpdateCenter.pendingInstallArchive`) + 교차 패치·심층 감사)** — 확인 기록을 `전체 · 성공 · 실패` 3칩과 HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패 분류 칩으로 걸러 보고, 지운 기록은 확인 창의 `[되돌리기]`로 한 번만 되돌릴 수 있습니다. 다운로드 기록이 6건 이상이면 최신 5건으로 접히고, `[기록 요약]`에는 선택한 필터와 실패 분류 건수가 함께 나오며, 설치 직전 호환성 검사는 카드가 이미 읽은 아카이브 캐시를 재사용합니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.22 릴리스 노트](docs/releases/v1.3.22.md).

**v1.3.21** · **대기 APK 메타(`PendingMeta`) 캐시 + 서명 캐시와 1회 아카이브 읽기 공유(`AppUpdater.PendingMeta`·`PendingMetaCache`, `UpdateCenter.readPendingArchive`, 경로·크기·수정 시각 키) + 확인·다운로드 기록 한도 5/3 → 10건(`UpdateHistory`·`DownloadHistory` `MAX_RECORDS = 10`, `MAX_RAW_CHARS = 16384`, drop-oldest 가드, 기존 5/3건 호환) + 최근 4초 구간 평균 남은 시간(`UpdateProgress.EtaWindow`, 멈춤 시간 `nowElapsedMs` 반영, `UpdateCenter.downloadEtaWindow`) + `[진단 공유]` 머리말 실패 분류별 건수·성공률 추세 줄(`DownloadHistory.categoryCountsLine`, `UpdateHistory.diagShareDownloadLine`) + 요약 다이얼로그 스크롤 상한(`CappedScrollView`·`GlassDialogBox`, 화면 높이 85 %·최소 72 dp)** — 대기 APK의 서명 지문·일치 상태·버전 메타를 한 번의 아카이브 읽기로 함께 캐시하고, 확인·다운로드 기록을 10건까지 보관합니다. 다운로드 남은 시간은 최근 4초 구간 속도로 계산하며 멈춘 시간도 반영하고, `[진단 공유]` 머리말에는 다운로드 실패 분류별 건수와 성공률 추세가 붙으며, `[기록 요약]` 다이얼로그 본문은 85 % 높이 안에서 스크롤됩니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.21 릴리스 노트](docs/releases/v1.3.21.md).

**v1.3.20** · **HTTP 5xx·그 밖의 실패 다운로드 필터(`DownloadHistory.FILTER_HTTP_5XX`·`FILTER_OTHER`, 9개 칩, 모든 실패가 한 분류에 속함) + `effectiveFilter` 패리티(성공 칩 0건·기록 0건이면 복원 필터 유지, 실패 분류만 `전체`) + 요약 다이얼로그 성공률 추세 줄(`DownloadHistory.trendLine`·`UpdateHistory.checkTrendLine`, `성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`) + `[기록 요약]` 확인·다운로드 기록 지우기 바로가기(`showGlassDialog` 배열 오버로드, 기존 확인 창) + 대기 APK 서명 상태·지문 캐시(`AppUpdater.SignerCache`, `UpdateCenter.pendingSignerInfo`, 경로·크기·수정 시각 키)** — 다운로드 기록 필터에 `HTTP 5xx`·`그 밖의 실패` 칩이 추가되어 이제 모든 실패를 걸러 볼 수 있고, `[기록 요약]`에는 성공률 추세 줄과 `[확인 기록 지우기]`·`[다운로드 기록 지우기]` 바로가기가 붙습니다. 대기 APK의 서명 상태·지문은 파일 키 캐시로 한 번만 조회합니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.20 릴리스 노트](docs/releases/v1.3.20.md).

**v1.3.19** · **다운로드 기록 실패 분류별 필터 칩·건수 배지(`DownloadHistory.FILTER_*`·`failureClassOf`·`visibleFilters`·`effectiveFilter`, `전체 3 · 성공 1 · HTTP 403 1 · 시간 초과 1 · 체크섬 불일치 1 · 체크섬 파일 손상 1 · 저장 공간 부족 1`, 선택 필터 통계·건수 재계산, 0건 분류 칩 숨김·선택 칩 유지, 사라진 분류는 전체로 복귀) + 확인·다운로드 기록 통합 요약 다이얼로그(`UpdateHistory.summaryDialogBody`·`checkStatsLine`, `[기록 요약]`, 성공률·평균 ms·건수·최신 실패 분류, `[복사]`·`[공유]`·`[닫기]`) + 최근 실패만 `[다시 다운로드]`(`DownloadHistory.newestFailure`·`isNewestFailure`) + 대기 APK SHA-256 캐시 `AppUpdater.ShaMatchCache`(경로·크기·수정 시각·기대 해시 키, 매번 1.4 MB 재해시 방지) + 성공 상세 서명 키 줄(`DownloadHistory.signerLine`, `대기 APK 서명 키 · baebebd3…66fdff · 일치`) + 교차 패치·심층 감사(기록 비우기 시 필터 `전체` 초기화로 새 기록 숨김 방지, `pendingApk` SHA 검증, `sha256Hex`·`fileMatchesSha256`·`pendingSizeBytes`·`UpdateProvider.resolveApk` NOFOLLOW, 서명 상태·지문 1회 조회 재사용)** — 다운로드 기록을 `전체 · 성공 · HTTP 403 · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족` 칩으로 걸러 보고 건수 배지를 확인할 수 있으며, `[기록 요약]`은 확인·다운로드 기록의 성공률·평균 소요 ms·건수·최신 실패 분류를 한 화면에 모아 `[복사]`·`[공유]`할 수 있습니다. `[다시 다운로드]`는 가장 최근 실패에만 붙고, 대기 APK는 SHA-256 검증 결과를 캐시해 카드를 다시 그릴 때마다 1.4 MB를 재해시하지 않습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.19 릴리스 노트](docs/releases/v1.3.19.md).

**v1.3.18** · **평균 속도 남은 시간(`UpdateProgress.etaSeconds`·`etaText`·`progressBody`, `내려받는 중 45% · 626 KB / 1.39 MB · 남은 시간 약 3초`, `UpdateCenter.downloadStartedNanos`, 재시도 중 생략) + `.sha256` 자산 자체 손상 세분화(`AppUpdater.parseSha256Asset` `len65`·`name`·`two`·`empty`·`format` → `체크섬 파일 손상` 라벨·원인 줄·`update_sha_asset_failed`·`sha-asset:<원인>`, `체크섬 불일치`·`API 다이제스트 불일치`와 분리) + 다운로드 기록 결과별 건수(`DownloadHistory.countsLine` `성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1`, 12인자 `diagnostics` `다운로드 건수:`) + 기록 3건 이상 압축(`UpdateHistory.recordsCompressible`·`recordsSummary`·`recordsToggleLabel`·`recordsToggleA11y`, `update_records_open`, `[기록 펼치기]`/`[기록 접기]`) + `[파일 지우기]` 확인 창(`confirmDeletePendingApk`, 파일명·십진 크기·SHA-256 앞 12자) + 실패 상세 대기 파일 `[파일 지우기]`(4버튼 세로 열)·본문 선택 복사 + 교차 패치·심층 감사(빈 시각 TalkBack 문구 수정, 대기 APK NOFOLLOW 가드)** — 업데이트를 내려받는 동안 남은 시간이 `남은 시간 약 3초`처럼 붙고, 게시된 체크섬 파일이 손상된 경우는 `체크섬 파일 손상`으로 원인(65자 해시·서로 다른 해시 2개·파일명 속 해시·빈 파일·형식 오류)까지 알려 줍니다. 다운로드 기록에는 `성공 1 · 취소 1 · 실패 1` 건수 줄이 추가되고, 확인·다운로드 기록이 둘 다 3건 이상이면 한 줄 요약과 `[기록 펼치기]`로 접히며, `[파일 지우기]`는 파일명·크기·SHA-256 앞부분을 보여 주고 한 번 더 확인합니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.18 릴리스 노트](docs/releases/v1.3.18.md).

**v1.3.17** · **받아 둔 업데이트 파일 정리 + 다운로드 기록 상세 연동(`DownloadHistory.pendingSummary`·`detailOpenable`·`rowA11y`, `UpdateCenter.pendingSizeBytes`·`deletePendingApk`, 카드·성공 상세 `[파일 지우기]`, 심볼릭 링크는 링크만·디렉터리 보존) + 오류 라벨 명확화(`체크섬 불일치` vs `API 다이제스트 불일치`, 상세 SHA 앞 8자 요약, `shaWant`/`shaGot`) + chunked 진행 `내려받는 중 0 B`부터 십진 KB/MB + 교차 패치·감사(`wholeElapsed` 정수 리터럴·빈 시각 줄 차단)** — 다운로드 기록 상세에 대기 중인 업데이트 파일명·십진 크기·SHA-256 앞 12자가 표시되고 `[파일 지우기]`로 바로 정리할 수 있으며, 받아 둔 업데이트 카드에도 `[파일 지우기]` 버튼이 붙습니다. 해시 실패는 `체크섬 불일치`와 `API 다이제스트 불일치`로 나눠 안내하고, `Content-Length` 없는 다운로드는 시작부터 받은 크기를 십진 KB/MB로 보여 줍니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.17 릴리스 노트](docs/releases/v1.3.17.md).

**v1.3.16** · **다운로드 기록 성공률·평균 소요 한 줄(`DownloadHistory.statsLine`, `UpdateHistory.diagnostics` 11인자, `최근 3건 중 성공 1건 (33%) · 평균 447 ms`) + 실패 상세 `[복사]`·실패 줄 롱프레스 복사(`MainActivity.copyDownloadDetail`, `Views.detailRow` 5인자, `DownloadHistory.detailRowA11y`, 정직한 토스트) + 교차 패치·감사(`CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK`·`downloadWorker == Thread.currentThread()` finally 경합, 완료 직전 취소 굳음 방지, 공간 부족 제목 분류)** — `다운로드 기록 (최근 3건)` 제목 아래에 최근 3건의 성공률과 평균 소요 시간이 한 줄로 표시되고(`최근 3건 중 성공 1건 (33%) · 평균 447 ms`), 실패 상세 다이얼로그의 `[복사]`나 실패 줄 길게 누르기로 마스킹된 상세를 클립보드에 복사합니다. 진단 보고서에도 `다운로드 통계:` 줄이 들어갑니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.16 릴리스 노트](docs/releases/v1.3.16.md).

**v1.3.15** · **실패 다운로드 기록 줄 탭 상세 + `[다시 다운로드]`(`DownloadHistory.detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`, 48 dp `Views.detailRow`·TalkBack, 토큰 마스킹 사유 최대 200자·소요 ms·다음 행동, `[업데이트 설치]`와 같은 재확인→다운로드 `checkThenDownload` 경로) + 다운로드 소요 ms 단조 시계(`UpdateProgress.elapsedMs`, `"ms"` JSON, 기록 줄·진단 표시) + 진행률 TalkBack polite 라이브 리전(10% / 1 MB 낭독 경계, 재시도·취소 즉시 안내) + 감사(단일 `finishedAt` 시각 일치·손상 `ms` 0 처리·15 sp 1.15× 예산)** — `다운로드 기록 (최근 3건)`의 실패 줄을 누르면 마스킹된 전체 사유와 소요 시간(ms), 다음 행동을 다이얼로그로 보여 주고, 다시 시도할 수 있는 실패에는 `[다시 다운로드]`가 붙습니다. 기록 줄과 진단 보고서에는 `성공 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk`처럼 소요 시간이 표시되고, 다운로드 중 TalkBack은 10%(또는 1 MB) 단위로만 진행률을 읽습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.15 릴리스 노트](docs/releases/v1.3.15.md).

**v1.3.14** · **가로 진행 막대(`UpdateProgress.barState` 결정적 0~100·총량 미정이면 흐르는 막대, `Views.SliderTrack` 순수 단색 0% 그라데이션, 취소/완료/실패 시 숨김) + 다운로드 기록 3건(`DownloadHistory`, `다운로드 기록 (최근 3건)`·`[기록 비우기]`·진단 보고서 블록) + 사용자 UI 지시(아코디언 `?` 글자 → 원형 선형 `ⓘ` 아이콘·열림 시 `×`, 헤더 행 전체 탭) + 교차 패치(`Authorization: Bearer ghp_…` 이중 마스킹 `Bearer ***` 정규화, `DOWNLOAD.peek()` 메인 스레드 한정) + 감사(`startUpdateDownload()` 비행 먼저 시작 후 렌더로 취소 버튼·막대 즉시 표시, 늦은 취소 시 설치 미오픈(`CANCEL_TOO_LATE`))** — 업데이트 APK를 내려받는 동안 진행 줄 아래에 순수 단색 가로 막대가 0~100으로 차오르고(총량을 모르면 흐르는 막대), 취소·완료·실패 시 사라집니다. 업데이트 카드에는 최근 다운로드 3건(`성공 · 12-29 22:10 · PadCTS-1.3.14.apk` 등)과 `[기록 비우기]`가 추가되고, 아코디언 도움말은 맨 글자 `?` 대신 원형 `ⓘ` 아이콘으로 바뀌며 헤더 행 어디를 눌러도 펼쳐집니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.14 릴리스 노트](docs/releases/v1.3.14.md).

**v1.3.13** · **다운로드 진행률(%) 표시(`내려받는 중 45% · 626 KB / 1.39 MB`, 십진 단위, `Content-Length` 미제공 시 `내려받는 중 621 KB` 바이트만, 64 KB·퍼센트 스텝 스로틀, 재시도 시 `(0, -1)` 초기화) + 확인 기록 필터별 통계(`성공률 60% · 평균 5,005 ms`) + 진단 보고서 확장(`접힘 상태`·`마지막 다운로드 결과`) + 교차 패치(짧은 `X-Api-Key`/`X-Auth-Token` 값 마스킹, 빈 기록 렌더가 필터 pref를 지우지 않음) + 감사(취소 문구 유지·불변 진행 스냅샷·마지막 바이트 게시)** — 업데이트 APK를 내려받는 동안 진행 줄이 `내려받는 중 45% · 626 KB / 1.39 MB`처럼 바뀌고, `Content-Length`가 없으면 퍼센트 없이 받은 바이트만 보여 줍니다. 선택한 필터 칩 아래에는 그 필터의 `성공률 60% · 평균 5,005 ms` 한 줄이 추가되고, `[진단 복사]`/`[진단 공유]` 보고서에는 `접힘 상태`와 `마지막 다운로드 결과`가 함께 들어갑니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.13 릴리스 노트](docs/releases/v1.3.13.md).

**v1.3.12** · **업데이트 다운로드 재시도 3회(800/1,600 ms)·3분 예산·`[다운로드 취소]`·`다시 시도 1/2` + `.part` 안전 정리(심볼릭 링크/디렉터리 미추적·`Error` 때도 미잔존)·선언 `Content-Length` 64 MB 사전 거부·ENOSPC 즉시 중단 + 교차 패치(`[진단 공유]` 제목 `PadCTS v1.3.12 진단`·본문 머리말 `필터 선택: … · 요약: …`·공유 앱 없음 `공유 앱이 없어 복사했습니다`) + 감사(`storeVerifiedApk` 심볼릭 링크 차단·정리 범위 축소·pending prefs 가드)** — 업데이트 APK를 `.part`로 받아 최대 3회 시도(800 ms → 1,600 ms)하고 전체 3분 예산 안에서 멈추며, 재시도 중에는 `다시 시도 1/2`와 **[다운로드 취소]**가 나타납니다. 선언된 `Content-Length`가 64 MB를 넘으면 읽기 전에 거부하고, 짧게 끊긴 본문은 재시도하며, 저장 공간 부족(ENOSPC)은 즉시 멈춥니다. `[진단 공유]`는 제목과 머리말(`필터 선택: 전체 5 · 성공 3 · 실패 2`)을 붙여 보냅니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.12 릴리스 노트](docs/releases/v1.3.12.md).

**v1.3.11** · **최근 성공률 한 줄(`최근 5건 중 성공 3건 (60%)`) + 실패 기록 상세 다이얼로그(토큰 마스킹·실패별 다음 행동) + 확인 기록 접이식(`open.update_history`) + `timeout` 기록에 `(16초 예산)` 표시 + 교차 패치(조용한 자동 확인이 수동 확인 콜백을 가로채지 않음·확인/다운로드 작업 큐 거부와 메인 스레드 게시 실패 시 슬롯 리셋) + 감사(`MAX_RAW_CHARS = 8192`로 5건 왕복 보장·토큰 마스킹 멱등성)** — 확인 기록 아래에 최근 성공률 요약 1줄이 추가되고, 실패 줄을 누르면 토큰을 가린 실패 사유 전문(최대 400자)과 그 실패에 맞는 다음 행동을 다이얼로그로 보여 줍니다. 기록이 3건 이상이면 최근 1건만 보여 주고 [자세히 보기]/[접기]로 펼칩니다. 시간 초과로 끝난 확인은 `시간 초과 (16초 예산)`처럼 원인을 함께 표시합니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.11 릴리스 노트](docs/releases/v1.3.11.md).

**v1.3.10** · **확인 기록 소요 시간(ms) + 필터 칩 건수 배지(`전체 5` · `성공 3` · `실패 2`) + 교차 패치(업데이트 확인 16초 총 시간 예산 `UpdateCheck.TOTAL_MS = 16000`·홉별 남은 예산 축소·`setConnectTimeout(0)` 무한 대기 차단·`hopTimeout` 오버플로 방지·`httpStatus` 단어 경계·`isHostOnlyOffline` 구분자-only 오분류 방지) + 감사(UpdateCenter pref 쓰기 가드·묵은 기록 뒤 [다음 행동] 누락 수정)** — 업데이트 확인 기록마다 소요 시간(ms)이 저장되어 기록 줄(`성공 · 12-29 17:40 · 1,200 ms`)과 진단 보고서에 함께 표시되고, 전체/성공/실패 필터 칩은 건수를 붙여(`전체 5`·`성공 3`·`실패 2`) 보여 줍니다. 확인 한 번은 API 시도와 웹 폴백을 합쳐 16초 예산 안에서 끝나고, 예산이 다하면 연결을 열지 않고 멈춥니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.10 릴리스 노트](docs/releases/v1.3.10.md).

**v1.3.9** · **업데이트 확인 기록 5건 확장 + 전체/성공/실패 필터 칩 + [진단 복사]/[진단 공유] + 교차 패치(digest `sha256:`/64-hex 엄격 검증·`.sha256` 엄격 파서·릴리스 JSON 엄격 타입·아코디언 `open.*`/`help.*` 고아 pref 정리·저장된 최신 버전 검증) + 감사(FlowLayout UNSPECIFIED/RTL)** — 확인 기록이 최대 5건으로 늘고 전체/성공/실패 칩으로 걸러 볼 수 있으며, 기록이 0건이면 칩이 숨고 [기록 비우기] 때 전체로 돌아갑니다(선택은 회전·테마 전환에도 유지). 360 dp에서 넘치지 않는 칩은 줄을 바꿔 배치합니다. 업데이트 카드의 **[진단 복사]·[진단 공유]**는 앱 버전·마지막 확인·최신 버전·APK 크기·받아 둔 업데이트·서명 키 지문·확인 기록을 정제해 담은 보고서(2,000자 상한, 원본 로그 없음)를 클립보드나 OS 공유 시트(`ACTION_SEND`, 새 권한 0개, 실패 시 클립보드 폴백 토스트)로 보냅니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.9 릴리스 노트](docs/releases/v1.3.9.md).

**v1.3.8** · **최근 비교 요약 [공유] + 업데이트 확인 기록 실패별 다음 행동 안내·실패 사유 개수 요약 + 교차 패치(`startCheck` 실패 경로 prefs 쓰기 가드·`fallbackRelease` 정규 태그 일치·`UpdateHistory` 시각 상한 `MAX_AT_MS`·마지막 확인 실패 뒤 묵은 "최신 버전" 표시 방지) + 감사(diag·앱 pref 타입 안전 읽기·호출 워커 예외 안전)** — 최근 비교 기록의 **[요약 복사]** 옆에 **[공유]**가 생겨 같은 구조 요약(최신 5건, 원본 로그·화면 문구 미포함)을 OS 공유 시트(`ACTION_SEND text/plain`, 새 권한 0개)로 다른 앱에 보냅니다. 공유 화면을 열지 못하면 클립보드에 복사하고 결과를 토스트로 알립니다. 업데이트 카드의 확인 기록에는 **오프라인·HTTP 403·시간 초과** 실패별 한 줄 다음 행동 안내와 `성공 1 · 실패 2 · HTTP 403 ×1 …` 개수 요약 줄이 추가됐고, 마지막 확인이 실패하면 예전 최신 버전 정보로 "최신 버전입니다"라고 표시하지 않습니다. 자세한 변경은 [CHANGELOG.md](CHANGELOG.md)와 [v1.3.8 릴리스 노트](docs/releases/v1.3.8.md). v1.3.7의 최근 비교 5건 구조 요약 복사·Google 앱 동결 강조·확인 기록 3줄·[기록 비우기]·`releaseDownloadPath` 자산 바인딩, v1.3.6의 `not_open` 배터리 바로가기·히스토리 펼침·상태 줄, v1.3.5의 사유별 1탭 바로가기·최근 비교 기록 5건, v1.3.4의 `not_open` 분리·[주소 복사]·[공유], v1.3.3의 [다시 비교]·`DOWNLOAD_URL_MAX = 2048`, v1.3.2의 `mCurrentFocus` 우선 화면 판정·릴리스 노트 접기, v1.3.1의 경계 햅틱 수정·다운로드 URL 정책, v1.2.6의 전체 반투명 크리스탈 유리 탭 바와 v1.2.5의 UI/UX 개편도 그대로 유지합니다.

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
