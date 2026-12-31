<div align="center">

# PadCTS

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadCTS icon" style="border-radius:24px;">
</p>

**v2.0.0** · **Final stabilization major release — no new features: a full-audit polish in 4 fixes (`WatcherService.lastEventText` type-safe pref reads · `LiquidGlassDrawable.uiPrefs` guarded snapshot · `UpdateCenter.pendingApk` cleans the stale waiting APK after an install · `MainActivity` keeps `notifRequestForWatch` across recreation during the notification-permission request) + an 858-string × 6-language and UI/UX finishing re-check + docs tidy-up** — the last stabilization release for the China-ROM OPD2515; on the global ROM the basic features (Quick Settings tiles, one-tap launch from home, in-app update) keep working. Details in [CHANGELOG.md](../CHANGELOG.md) and the [v2.0.0 release notes](releases/v2.0.0.md).

> **Global ROM note** · This is the last stabilization release for the China ROM on OPD2515 (ColorOS 17). On the global ROM (OPD2516 and later) the **basic features** — the two Quick Settings tiles (Circle to Search · Gemini), one-tap launch from home, temporary-root `su` calls and the in-app update — keep working without the Breeno log watcher.

**v1.3.26** · **Storage cleanup caption (`UpdateStorage` — the waiting update file and stale `.idsig`/`.part` leftovers in decimal `KB`/`MB` with one-tap cleanup · NOFOLLOW · directory safe, NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity) + `[Records summary]` shortcuts recent-failure first and alternating (`UpdateHistory.SummaryShortcut` · `summaryFilterShortcuts` · `newestFailure`, zero-count classes hidden) + download record line HTTP 5xx class label pairing (`HTTP 503 (HTTP 5xx)`, `reasonLabel`) + cross-patch · deep audit (`DownloadHistory.normalizeFilter` length cap · `showInstallBlockedDialog(reason, fileName)` · `pendingSizeBytes` NOFOLLOW)** — stale update leftovers clean up in one tap, the records summary hands a single free shortcut to the newer failure and alternates two, and HTTP 5xx failures read `HTTP 503 (HTTP 5xx)`. Details in [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.26 release notes](releases/v1.3.26.md).

**v1.3.25** · **TLS-only failure class chip and counts (`UpdateHistory.FILTER_TLS` · `DownloadHistory.FILTER_TLS`, `failureCategory` · `failureClassOf`, `update_dl_class_tls`, `TLS 1` chip · class counts · summary shortcut, PayCal v0.6.9 · SmoothOS v0.6.4 parity) + tapping a selected class chip clears back to All with focus and TalkBack follow-up (`toggleSelection`, `pendingChipFocusTag` · `focusChipView`, shortcut descriptions `Apply filter: …`, SmoothOS v0.6.4 · PadRemote v0.1.41 parity) + advance notice for a waiting APK whose minSdk is newer or versionCode matches, with `[Install]` disabled and a `[Delete file]` hint (`pendingCompatNotice`, `InstallCheck.pendingBlock`, `update_install_blocked_btn`, `update_pending_delete_hint`) + dedicated next step for the remaining check failures (`update_next_other`, `categoryNextAction`, v1.3.24 candidate 2) + cross-patch · deep audit (`installedVersionCodeCache`)** — TLS failures get their own chip and counts, a class chip tapped again returns to All, and an un-installable waiting APK is flagged up front with `[Install]` locked. Details in [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.25 release notes](releases/v1.3.25.md).

**v1.3.24** · **Check history folds to the newest 5 rows when it holds 6 or more plus `[Show all]` (`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6` · `collapsible` · `visibleRecords`, PayCal v0.6.8 · PadRemote v0.1.40 · SmoothOS v0.6.2 parity) + `[Records summary]` filter state line and failure-class shortcut buttons (at most 2, whole column ≤ 6 buttons, `UpdateHistory.filterShortcutLabel` · `DownloadHistory.filterShortcutLabel` · `DownloadHistory.visibleCategoryFilters`, `SUMMARY_MAX_FILTER_SHORTCUTS = 2`) + unknown download result code counting consistency + `[Undo]` confirmation surviving screen recreation (`undoDialogKind` · `restoreUndoDialogAfterRecreate` · `canUndo` · `undoableCheckHistoryCount` · `dialogDismissHook`) + cross-patch · deep audit (`UpdateHistory.line` classifies from the stored 400-char detail first)** — the check history shows up to five rows in full and folds longer lists to the newest five with `[Show all]`, the summary dialog offers failure-class shortcuts such as `Check · HTTP 5xx 1` and `Download · HTTP 5xx 1` that turn the card filter on and expand the records, and the one-shot undo confirmation reappears after a screen recreation while its stash still applies. Details in [CHANGELOG.md](CHANGELOG.md) and the [v1.3.24 release notes](docs/releases/v1.3.24.md).

**v1.3.23** · **Filter preference clean-up once at start-up (`isValidFilter` · `sanitizeStoredFilter` · `migrateStoredFilter`, `UpdateHistory.PREF_FILTER` · `DownloadHistory.PREF_FILTER`, `MainActivity.cleanUpdateFilterPrefs`) + HTTP 5xx / TLS dedicated labels and next steps (`update_next_5xx` · `update_next_tls` · `update_dl_next_5xx` · `update_dl_next_tls`, `Check failure details · HTTP 5xx` · `Download failure details · HTTP 5xx`) + 400-character classification from the stored detail (`UpdateHistory.classifyText` · `classifySource`, detail-first `failureCategory` · `nextAction` · `detailTitle` · `summaryLine`) + dialog box cap floor (`NarrowLayout.dialogBoxCapPx`, `GlassDialogBox`) + `[Share diagnostics]` header `effectiveFilter` consistency + cross-patch · deep audit)** — A damaged or unknown saved filter is cleaned once at start-up and a padded valid key is migrated to the exact key. HTTP 5xx and TLS failures get their own next-step sentence and `HTTP 5xx` detail title, classification reads the 400-character stored detail so a status code past the card clip is not missed, and dialogs keep their bottom buttons on screen on short windows and large fonts. Details in [CHANGELOG.md](CHANGELOG.md) and the [v1.3.23 release notes](docs/releases/v1.3.23.md).

**v1.3.22** · **Check-history failure-class filter chips (`UpdateHistory.FILTER_HTTP_403` · `FILTER_HTTP_5XX` · `FILTER_TIMEOUT` · `FILTER_OFFLINE` · `FILTER_OTHER`, `failureCategory`, `visibleCategoryFilters`, `effectiveFilter`, count badges) + check / download failure-class counts (`categoryCountsLine` · `summaryCategoryLine` · `diagShareCheckLine`, `[Share diagnostics]` header check classes → download classes) + one-shot undo of cleared history (`UpdateCenter.undoClearCheckHistory` · `undoClearDownloadHistory`, `CHECK_HISTORY_LOCK`, `[Undo]` confirmation) + download history folds to its newest 5 rows (`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6`, `update_dl_history_open`) + `[Records summary]` filter-state and failure-class lines (4-arg `summaryDialogBody`) + pre-install compatibility reuses one cached archive read (`AppUpdater.InstallArchive` · `InstallArchiveCache`, `InstallCheck`, `UpdateCenter.pendingInstallArchive`) + cross-patch · deep audit)** — The check history can now be filtered by `HTTP 403`, `HTTP 5xx`, `Timeout`, `Offline` and `Other failures` chips beside the three basic chips, and a cleared history can be restored once from the `[Undo]` confirmation. A download history with more than five rows folds to its newest five, the `[Records summary]` dialog states the selected filter and failure classes, and the pre-install compatibility check reuses the archive cache the card already read. Details in [CHANGELOG.md](CHANGELOG.md) and the [v1.3.22 release notes](docs/releases/v1.3.22.md).

**v1.3.21** · **Pending APK metadata cache + shared single archive read with the signer cache (`AppUpdater.PendingMeta` · `PendingMetaCache`, `UpdateCenter.readPendingArchive`, path · size · mtime key) + check/download history window 5/3 → 10 records (`UpdateHistory` · `DownloadHistory` `MAX_RECORDS = 10`, `MAX_RAW_CHARS = 16384`, drop-oldest guard, old 5/3-record JSON compatible) + recent 4-second average remaining time (`UpdateProgress.EtaWindow`, stall time `nowElapsedMs`) + `[Share diagnostics]` header with failure-class counts and success-rate trend (`DownloadHistory.categoryCountsLine`, `UpdateHistory.diagShareDownloadLine`) + records-summary dialog scroll cap (`CappedScrollView` · `GlassDialogBox`, 85 % screen height · 72 dp minimum)** — the waiting APK's signer fingerprint, match state and version metadata are cached from one archive read, and both histories keep up to 10 records. The download remaining time now comes from the last 4 seconds of samples (stall time included), the shared diagnostics header carries the download failure-class counts and trend, and the records-summary dialog body scrolls inside an 85 % height cap. Details in [CHANGELOG.md](CHANGELOG.md) and the [v1.3.21 release notes](docs/releases/v1.3.21.md).

**v1.3.20** · **HTTP 5xx and other failure download filters (`DownloadHistory.FILTER_HTTP_5XX` · `FILTER_OTHER`, nine chips, every failure in exactly one class) + `effectiveFilter` parity (the OK chip with zero hits and a restored filter on an empty list stay, only a vanished failure class returns to All) + success-rate trend line in the records summary (`DownloadHistory.trendLine` · `UpdateHistory.checkTrendLine`, `Success trend · previous 2: 50% → latest: 100% (Up)`) + `[Records summary]` clear-check / clear-download shortcuts (`showGlassDialog` array overload, existing count confirmation) + pending APK signer state and fingerprint cache (`AppUpdater.SignerCache`, `UpdateCenter.pendingSignerInfo`, path · size · mtime key)** — The download history now has `HTTP 5xx` and `Other failures` chips so every failure can be filtered, and `[Records summary]` carries each side's success-rate trend plus `[Clear check records]` and `[Clear download records]` shortcuts. The waiting APK's signer state and fingerprint are read once and cached by file key. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.20 release notes](releases/v1.3.20.md).

**v1.3.19** · **Failure-class filter chips with count badges for the download history (`DownloadHistory.FILTER_*` · `failureClassOf` · `visibleFilters` · `effectiveFilter`, `All 3 · OK 1 · HTTP 403 1 · Timeout 1 · Checksum mismatch 1 · Checksum file damaged 1 · Not enough storage 1`, filter-aware stats and counts, zero-count classes hidden while the selected chip stays, a vanished class falls back to All) + unified check and download records summary dialog (`UpdateHistory.summaryDialogBody` · `checkStatsLine`, `[Records summary]` with success rate · average ms · counts · newest failure class and `[Copy]` · `[Share]` · `[Close]`) + `[Download again]` only on the newest failure (`DownloadHistory.newestFailure` / `isNewestFailure`) + pending APK SHA-256 cache `AppUpdater.ShaMatchCache` (path · size · mtime · expected digest key, no 1.4 MB re-hash on every redraw) + success-detail signing-key line (`DownloadHistory.signerLine`, `Pending APK signing key · baebebd3…66fdff · matches`) + cross-patch and audit (clearing the history resets the filter to All so new records are never hidden, `pendingApk` SHA verification, NOFOLLOW guards in `sha256Hex` / `fileMatchesSha256` / `pendingSizeBytes` / `UpdateProvider.resolveApk`, signer state and fingerprint read once per render)** — The download history can now be filtered by `All · OK · HTTP 403 · Timeout · Checksum mismatch · Checksum file damaged · Not enough storage` chips with count badges, and `[Records summary]` gathers the check and download success rates, average ms, counts and newest failure class in one screen with `[Copy]` and `[Share]`. `[Download again]` is offered only on the newest failure, and the waiting APK's SHA-256 result is cached so redrawing the card no longer re-hashes 1.4 MB each time. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.19 release notes](releases/v1.3.19.md).

**v1.3.18** · **Remaining time from the average speed (`UpdateProgress.etaSeconds` · `etaText` · `progressBody`, `Downloading 45% · 626 KB / 1.39 MB · about 3 s left`, `UpdateCenter.downloadStartedNanos`, omitted while retrying) + damaged `.sha256` asset causes (`AppUpdater.parseSha256Asset` `len65` · `name` · `two` · `empty` · `format` → `Checksum file damaged` label, cause line, `update_sha_asset_failed`, `sha-asset:<cause>`, separate from `Checksum mismatch` and `API digest mismatch`) + per-outcome download counts (`DownloadHistory.countsLine` `OK 1 · canceled 1 · failed 1 · Checksum file damaged ×1`, 12-argument `diagnostics` `Download counts:`) + record-area compression at 3+ records (`UpdateHistory.recordsCompressible` · `recordsSummary` · `recordsToggleLabel` · `recordsToggleA11y`, `update_records_open`, `[Show records]` / `[Collapse records]`) + `[Delete file]` confirmation (`confirmDeletePendingApk` with file name · decimal size · SHA-256 prefix) + failure detail cleanup of the waiting file (four stacked actions) and selectable detail text + cross-patch and audit (empty-time TalkBack text, NOFOLLOW pending-APK guards)** — While downloading, the progress line now adds the remaining time (`about 3 s left`), and a damaged published checksum file reports `Checksum file damaged` with its cause (65-character hex, two digests, digest in the file name, empty file, bad format). The download history adds an outcome count line (`OK 1 · canceled 1 · failed 1`), the check and download records fold into one summary with `[Show records]` once both hold 3+ entries, and `[Delete file]` shows the file name, size and SHA-256 prefix before deleting. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.18 release notes](releases/v1.3.18.md).

**v1.3.17** · **Pending update file cleanup + download history detail (`DownloadHistory.pendingSummary` · `detailOpenable` · `rowA11y`, `UpdateCenter.pendingSizeBytes` · `deletePendingApk`, `[Delete file]` on the card and success detail, symlink-only deletion, directory preserved) + clearer error labels (`Checksum mismatch` vs `API digest mismatch`, 8-hex SHA prefix summary, `shaWant`/`shaGot`) + chunked progress showing decimal received bytes from `0 B` instead of 0% + cross-patch and audit (strict integer `wholeElapsed` rejecting `1e3`, empty-time line guard)** — The download detail dialog now shows the waiting update file name, decimal size and SHA-256 prefix with a `[Delete file]` action, and the waiting-APK card has its own delete button. Hash failures name the checksum mismatch and the API digest disagreement separately. A chunked download (no Content-Length) shows the received size in decimal KB/MB from the start instead of an invented 0%. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.17 release notes](releases/v1.3.17.md).

**v1.3.16** · **One-line download history success rate and average elapsed (`DownloadHistory.statsLine`, 11-argument `UpdateHistory.diagnostics`, `Last 3 downloads: 1 succeeded (33%) · avg 447 ms`) + failure detail `[Copy]` and long-press copy on a failed row (`MainActivity.copyDownloadDetail`, 5-argument `Views.detailRow`, `DownloadHistory.detailRowA11y`, honest toasts) + cross-patch and audit (`CANCEL_LOCK` · `DOWNLOAD_HISTORY_LOCK` · `downloadWorker == Thread.currentThread()` finally race, no stuck cancel flag before delivery, space failure title)** — Under `Download history (last 3)` a single line shows the success rate and average elapsed time of the recent records, and `[Copy]` in the failure detail dialog or a long press on a failed row copies the masked detail to the clipboard. The diagnostics report also includes a `Download stats:` line. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.16 release notes](releases/v1.3.16.md).

**v1.3.15** · **Failed download-row tap detail + `[Download again]` (`DownloadHistory.detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`, 48 dp `Views.detailRow` · TalkBack, token-masked reason up to 200 chars, elapsed ms, next step, shared re-check → download `checkThenDownload` path) + monotonic download elapsed ms (`UpdateProgress.elapsedMs`, `"ms"` JSON, shown in record lines and diagnostics) + TalkBack polite live region for progress (10% / 1 MB announcement steps, immediate retry/cancel notice) + audit (single `finishedAt` timestamp, damaged `ms` reads as 0, 15 sp 1.15× budgets)** — Tapping a failed row in `Download history (last 3)` opens a dialog with the masked full reason, elapsed time in ms and the next step, with a `[Download again]` shortcut for retryable failures. Record lines and the diagnostics report show the elapsed time (`OK · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk`), and while downloading TalkBack reads progress only every 10% (or 1 MB). See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.15 release notes](releases/v1.3.15.md).

**v1.3.14** · **Horizontal progress bar (`UpdateProgress.barState` determinate 0..100 or a flowing bar when the total is unknown, solid single-colour `Views.SliderTrack` with 0% gradient, hidden on cancel/complete/failure) + last 3 download records (`DownloadHistory`, `Download history (last 3)` · `[Clear history]` · diagnostics block) + user UI directive (accordion `?` glyph → round outlined `ⓘ` icon, `×` when open, whole header row tappable) + cross-patch (`Authorization: Bearer ghp_…` double-mask normalised to `Bearer ***`, `DOWNLOAD.peek()` only on the main thread) + audit (`startUpdateDownload()` starts the flight before rendering so cancel and the bar appear at once; a too-late cancel never opens the installer (`CANCEL_TOO_LATE`))** — While the update APK downloads, a solid single-colour bar fills 0..100 under the progress row (it flows when the total is unknown) and disappears on cancel, completion or failure. The update card now lists the last three downloads (`OK · 12-29 22:10 · PadCTS-1.3.14.apk` …) with a `[Clear history]` button, and the accordion help uses a round `ⓘ` icon instead of a bare `?` with the whole header row tappable. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.14 release notes](releases/v1.3.14.md).

**v1.3.13** · **Download progress (%) (`Downloading 45% · 626 KB / 1.39 MB`, decimal units, bytes only `Downloading 621 KB` when Content-Length is missing, 64 KB + percent-step throttle, reset to `(0, -1)` on retry) + per-filter stats (`Success rate 60% · avg 5,005 ms`) + extended diagnostics report (`Collapse state` · `Last download result`) + cross-patch (short `X-Api-Key`/`X-Auth-Token` values masked, an empty-history render keeps the filter pref) + audit (cancel sentence preserved, immutable progress snapshot, final byte posted)** — While the update APK downloads, the progress row now reads `Downloading 45% · 626 KB / 1.39 MB`; without a Content-Length it shows the bytes received only, never an invented percentage. Under the selected filter chip a line with that filter's `Success rate 60% · avg 5,005 ms` appears, and the [Copy diagnostics]/[Share diagnostics] report now includes the `Collapse state` and the `Last download result`. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.13 release notes](releases/v1.3.13.md).

**v1.3.12** · **Update download retries (3 tries, 800/1,600 ms) with a 3-minute budget, [Cancel download] and `Retry 1/2` + safe `.part` cleanup (no symlink/directory following, never left even after an Error) + declared Content-Length over 64 MB refused before reading + immediate stop on ENOSPC + cross-patch ([Share diagnostics] subject `PadCTS v1.3.12 diagnostics`, body header `Selected filter: … · summary`, `No app to share with, copied instead`) + audit (storeVerifiedApk symlink block, narrower cleanup, pending prefs guard)** — the update APK downloads into `.part`, retries up to 3 times (800 ms → 1,600 ms) inside one 3-minute budget, and shows `Retry 1/2` with **[Cancel download]** while retrying. A declared Content-Length over 64 MB is refused before reading, a cut-short body is retried (`short read`), and a full volume (ENOSPC) stops at once. [Share diagnostics] now adds a subject and a header line (`Selected filter: All 5 · OK 3 · Failed 2`). See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.12 release notes](releases/v1.3.12.md).

**v1.3.11** · **One-line recent success rate (`Recent 5 checks: 3 succeeded (60%)`) + failure-detail dialog (token-masked full reason, per-failure next step) + collapsible check history (`open.update_history`) + `(16 s budget)` note on timeout records + cross-patch (a quiet auto check no longer steals the manual check callback; check/download queue rejection and main-thread post failure reset their slots) + audit (`MAX_RAW_CHARS = 8192` so five records round-trip; idempotent token masking)** — The check history now shows a one-line success rate, tapping a failed row opens a dialog with the token-masked full failure reason (up to 400 characters) and the next step for that failure, and three or more rows collapse to the newest one with a [Show all]/[Collapse] toggle. A timed-out check names its cause as `Timed out (16 s budget)`. See [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.11 release notes](releases/v1.3.11.md).

**v1.3.10** · **Per-check elapsed time (ms) + counted filter chips (`All 5` · `OK 3` · `Failed 2`) + cross-patch (16 s whole-check budget `UpdateCheck.TOTAL_MS = 16000`, per-hop remaining budget, no `setConnectTimeout(0)` infinite wait, overflow-safe `hopTimeout`, word-boundary `httpStatus`, host-only `isHostOnlyOffline`) + audit (UpdateCenter prefs write guards, next-step kept after a failed history write)** — Each update-check record now stores how long the check took in milliseconds and shows it on the record line (`OK · 12-29 17:40 · 1,200 ms`) and in the diagnostics report, and the All/OK/Failed chips carry their counts (`All 5` · `OK 3` · `Failed 2`). One check now finishes within a single 16-second budget covering the API attempt and the web fallback, and stops before opening a connection once the budget is spent. Details are in [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.10 release notes](releases/v1.3.10.md).

**v1.3.9** · **Five-entry update check history + All/OK/Failed filter chips + [Copy diagnostics]/[Share diagnostics] + cross-patch (strict digest `sha256:`/64-hex check, strict `.sha256` parser, strict release JSON types, accordion `open.*`/`help.*` orphan pref cleanup, stored latest-version validation) + audit (FlowLayout UNSPECIFIED/RTL)** — The check history keeps up to five results and can be filtered with All/OK/Failed chips; with no history the chips are hidden, clearing resets the filter to All, and the selection survives rotation and theme changes. Chips wrap onto a second line in a 360 dp window. **[Copy diagnostics] · [Share diagnostics]** on the update card build a cleaned report (app version, last check, latest version, APK size, downloaded update, signing-key fingerprint, check history; 2,000-character cap, no raw log) and copy it or hand it to the OS share sheet (`ACTION_SEND`, zero new permissions, clipboard fallback toast on failure). Details are in [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.9 release notes](releases/v1.3.9.md).

**v1.3.8** · **[Share] the recent comparison summary + per-failure next step and failure-reason count summary in the update check history + cross-patch (`startCheck` failure-path prefs write guard, `fallbackRelease` canonical-tag match, `UpdateHistory` time bound `MAX_AT_MS`, no stale "latest version" after a failed check) + audit (type-safe diag · app pref reads, exception-safe trigger worker)** — Beside **[Copy summary]** under the recent-comparison list, a new **[Share]** button hands the same structural summary (newest 5 records, no raw log or screen text) to another app through the OS share sheet (`ACTION_SEND text/plain`, zero new permissions). When the share sheet cannot be opened the summary is copied to the clipboard and the toast reports the result. The update card's check history now has a one-line next step for each common failure (**offline · HTTP 403 · timed out**) and a count summary line such as `OK 1 · Failed 2 · HTTP 403 ×1 …`, and a failed last check no longer prints "you're on the latest version" from an older successful one. Details are in [CHANGELOG.md](../CHANGELOG.md) and the [v1.3.8 release notes](releases/v1.3.8.md). Kept: v1.3.7 copy of the recent-comparison summary, Google-app-frozen emphasis, three-line check history, [Clear history] and `releaseDownloadPath` asset binding; v1.3.6 `not_open` battery shortcut, expandable history and status line; v1.3.5 one-tap shortcuts, 5-comparison history and update-card finish; v1.3.4 `not_open` split and copy/share buttons; v1.3.3 compare-again and `DOWNLOAD_URL_MAX = 2048`; v1.3.2 `mCurrentFocus`-first screen verdict and collapsible release notes; v1.3.1 boundary haptic fix and download URL policy; v1.2.6 crystal-glass tab bar and v1.2.5 UI/UX redesign.

Hold the gesture bar for Circle to Search or the power button for Gemini. To leave the buttons unchanged, use Quick Settings tiles. Only long presses need the Breeno log watcher. Temporary root is required.

## Requirements (official links)

| Item | Download / link · Notes |
| --- | --- |
| Google app<br>Required | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox)<br>Install and sign in. CTS and Gemini are launched through it. |
| Shizuku<br>Required | [GitHub latest](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)<br>Needed by Shark-en to gain root. |
| KernelSU<br>Required | [v3.3.1 pinned](https://github.com/tiann/KernelSU/releases/tag/v3.3.1)<br>⚠️ **Do not update to v3.3.2+** (kernel LKM mismatch can break Soft Reboot) |
| Shark-en (temporary root)<br>Required | [v2.6.1 pinned](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1)<br>Version verified in the DCInside guide: **v2.6.1 (pinned)** — 2.6.10 stalls at the tablet install step |
| PadCTS<br>Required | [Latest release](https://github.com/WaraGe/PadCTS/releases/latest)<br>This app |
| PadFont (companion app)<br>Optional | [Latest](https://github.com/WaraGe/PadFont/releases/latest)<br>For changing the system font |
| OPD2515_CST<br>Optional | [GitHub](https://github.com/JngVedere/OPD2515_CST)<br>Non-root alternative |
| Reference guide<br>— | [Original DCInside guide](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)<br>OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB<br>For PC setup | [Official Google platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip)<br>The one-click script downloads it automatically. |

## Manual install — step by step on the tablet

> A first-time user can follow this in order. The same content is in the **GUIDE · Beginner's full guide** card in the app, and the quick-link buttons open the official pages in your browser.

### Step 1 · Prepare
Settings → About tablet → tap Build number 7 times to enable Developer options, then turn on USB debugging (or Wireless debugging). Install the Google app and sign in.

### Step 2 · Install the apps
Install Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 and PadCTS. If a ColorOS security warning or slide verification appears, pass it on the tablet screen. **Do not install Zygisk Next · Vector · Ember.**

### Step 3 · Temporary root (Shark-en → KernelSU)
Start Shizuku, confirm Shark-en shows Shizuku connected (authorized), choose KernelSU as the Root manager and tap **[One-click root]**. When the log shows `DONE` and KernelSU manager is active, you are done. If it fails, **do not tap repeatedly in the same boot**: restart the tablet and try once more.

### Step 4 · Allow PadCTS as superuser
Allow PadCTS in the **[Superuser]** tab of the KernelSU manager. When the PadCTS STATUS card shows `Temporary root (su)` as **Allowed**, it is ready.

### Step 5 · PadCTS setup and test
In SETUP tap **[Set Google as default assistant]** and **[Turn on screen reading]**, and allow notifications. To use the bottom-bar and power-button long press, tap **[Disable Breeno]** and turn on the **Breeno log watcher** in TRIGGERS (optional). Check with **[Test Circle to Search]**, **[Test Gemini]** and the Quick Settings tiles ('Circle to Search (CTS)', 'Gemini').

### Step 6 · After a full reboot
Temporary root is lost on a full reboot. Apps and settings stay, so root again with Shark-en and allow PadCTS in KernelSU to use it right away. Use **Soft Reboot** instead of a normal reboot when applying settings.

## FAQ · Cautions

<div align="left">

- **Do not update KernelSU to v3.3.2 or newer.** Keep v3.3.1.
- **Breeno being off is normal.** Disable it; do not uninstall it. If it is "Absent (removed)", restore it with the commands above and then disable it.
- **If the bottom bar does nothing**, check that **Settings → System navigation → Gestures → "Touch and hold gesture guide bar to activate Breeno"** is ON. If off, no log appears even with `disabled-user`.
- **A full reboot turns off root and the log watcher.** Root again with Shark-en and turn the Breeno log watcher back on.
- **Hide from recents** — toggle it in the RECENTS card on the Settings tab.
- **If an update install is blocked**, tap `[Open settings]` in the UPDATE card and allow "Install unknown apps" for PadCTS. A SHA-256 mismatch stops the install and keeps no file.
- **Prefer not to root?** See [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).
- **Another watcher app (OpdCTS etc.)** at the same time can trigger the action twice. Keep only one watcher on.
- **The watcher and tiles work only while the screen is on and unlocked.**
- **If the watcher stops in the background**, check battery optimization / auto-launch for PadCTS. If the watcher keeps dropping out, also turn off **App Quick Freeze** for PadCTS under Settings → Battery. On devices where ColorOS freezes apps through `com.oplus.athena`, `adb shell pm disable-user --user 0 com.oplus.athena` disables it (RAM expansion and the recents close-all button stop working; undo with `adb shell pm enable com.oplus.athena`).

</div>

## Permissions · Security

<div align="left">

- Requests exactly **5 permissions**: three for the optional Breeno log watcher (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) and two for in-app updates (`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`INTERNET` is used only to check for and download app updates.** GUIDE links still open the external browser with `Intent.ACTION_VIEW`; the app downloads only the GitHub latest-release JSON and the APK / SHA-256 files. No `READ_LOGS`, `WRITE_SECURE_SETTINGS`, external storage or accessibility permission.
- **An update file is written only after its SHA-256 is verified**, into app-private `cache/updates/`; the non-exported `UpdateProvider` serves only `cache/updates/PadCTS-*.apk` read-only. Without the install permission it guides to Settings → Install unknown apps, then opens `ACTION_VIEW` once allowed.
- **`su` only · 0 hooks.** No Xposed, Vector, Zygisk or launcher hooks. Root is used only for `su -c` commands.
- Raw log text is never stored or sent anywhere; only structured event kinds are handled.

</div>

<details>
<summary>Setup · Windows</summary>

Connect the tablet to a PC **over USB**, turn on **USB debugging**, and run one of these one-liners.

**PowerShell 5.1+ (recommended)**

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

</div>

**Windows Command Prompt (CMD)**

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

</div>

What the script does:

<div align="left">

1. If `adb` is missing, downloads Google's official `platform-tools-latest-windows.zip` and extracts it to `%LOCALAPPDATA%\PadTools\platform-tools`.
2. Waits for a device with `adb devices` and explains the [Allow USB debugging] popup when it sees `unauthorized`.
3. Checks the **Google app** (`com.google.android.googlequicksearchbox`); if missing, opens the Play Store on the tablet (`market://details?id=…`) automatically and waits for the install.
4. Uses the GitHub REST API to download and `adb install -r` **KernelSU v3.3.1** (pinned tag), **latest Shizuku**, **Shark-en v2.6.1** (pinned tag) and **latest PadCTS** (prereleases included via `/releases?per_page=10`). Right before installing it prints a one-line note to pass any ColorOS security warning or slide verification on the tablet screen. Add `-InstallPadFont` to also install PadFont.
5. **Optional ADB settings** (asked with Y/N): Google assistant role (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + screen reading (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **Breeno disable** (`pm disable-user --user 0 com.heytap.speechassist` — never uninstalled, only if you want it), PadCTS **notification permission** (`POST_NOTIFICATIONS`) and **battery whitelist** (`deviceidle whitelist`). It never changes ColorOS system-wide optimization (`safecenter_system_optimization`).
6. Prints a **PASS / FAIL / SKIP / UNKNOWN summary table**: `ADB · Device connection · Google app · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google assistant role · Breeno disabled · Notifications / battery`.
7. Removes the temporary folder and prints the **4 steps you must tap on the tablet** yourself.

</div>

**Output language**: auto-detects the PC display language (`(Get-UICulture).TwoLetterISOLanguageName`) and speaks **한국어 · English · 中文 · 日本語 · Русский · ไทย** (anything else falls back to English). To force a language:

<div align="left">

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang en
```

</div>

**Options**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (run the optional settings without the first question) · `-SkipConfigure` · `-Yes` · `-DryRun` (print the plan only)

> ⚠️ **For Android security, the USB debugging allow popup, starting Shizuku, Shark-en [One-click root] and allowing KernelSU superuser must be tapped on the tablet yourself.** The script only automates installing the apps and the safe ADB settings you confirm.
> If you hit a signature conflict (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), uninstall the existing app (`adb uninstall <package>`) and run again. Its data will be removed.

### Simple Unix (macOS/Linux) script

`tools/setup-unix.sh` (needs curl, unzip and python3) runs the same flow from a terminal: `bash tools/setup-unix.sh --lang en` (or `curl -fsSL https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-unix.sh | bash -s -- --lang en`).

</details>

<details>
<summary>Build and tests</summary>

Android SDK (`platforms;android-35`, `build-tools;35.0.0`) and JDK 17 are all you need. No Gradle dependencies.

<div align="left">

```bash
# 1) tests: JVM (AppUpdater, Liquid Glass, 6 languages) + padcts.sh + CI helper + script checks + setup-unix flow
sh tests/run-tests.sh

# 2) APK build → padcts-unsigned.apk (builds the helper dex and embeds it as assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) sign (keystore is kept outside the repository)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

</div>

The emulator UI smoke test (`ci/emulator-smoke.sh`) runs on API 34, moves through the Home, Settings and Guide tabs and checks card text as **Korean|English** pairs.

</details>

## License

GPL-3.0-only. See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) for third-party notices.
UI design system inspired by [`wolfdate25/ember`](https://github.com/wolfdate25/ember); trigger/log facts from [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (its `scripts/adb_setup.ps1` inspired the optional-ADB/summary-table pattern).

<details>
<summary>More links</summary>

[`CHANGELOG.md`](../CHANGELOG.md)

</details>

</div>
