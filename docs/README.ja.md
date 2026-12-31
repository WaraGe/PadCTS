<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadCTS アイコン" style="border-radius:24px;">
</p>

**v2.0.0** · **最終安定化メジャーリリース — 新機能は追加せず、全体監査と仕上げの 4 件（`WatcherService.lastEventText` の型安全な設定読み取り · `LiquidGlassDrawable.uiPrefs` の防御スナップショット · `UpdateCenter.pendingApk` インストール後に残った待機 APK の整理 · `MainActivity` 通知権限リクエスト中の再生成で `notifRequestForWatch` を保持）+ 858 文字列 × 6 言語と UI/UX の仕上げ再点検 + ドキュメント整理** — 中国版 OPD2515 向けの最後の安定化リリースです。グローバル ROM でも基本機能（クイック設定タイル・ホームからのワンタップ実行・アプリ内アップデート）はそのまま使えます。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v2.0.0 リリースノート](releases/v2.0.0.md)。

> **グローバル ROM の注意** · このリリースは中国版 OPD2515（ColorOS 17）基準の最後の安定化リリースです。グローバル ROM（OPD2516 など）では Breeno ログ監視なしでも**基本機能**（クイック設定タイル 2 種 — かこって検索・Gemini、ホームからのワンタップ実行、一時 root `su` 呼び出し、アプリ内アップデート）をそのまま使えます。

**v1.3.26** · **ストレージ整理の案内（`UpdateStorage` — ダウンロード済みアップデートファイルと古い `.idsig`/`.part` 残留を十進 `KB`/`MB` で表示しワンタップ整理 · NOFOLLOW · ディレクトリ安全、NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 パリティ）+ `[記録要約]` ショートカットの最新失敗優先・交互配分（`UpdateHistory.SummaryShortcut` · `summaryFilterShortcuts` · `newestFailure`、0 件分類は非表示）+ ダウンロード記録行の HTTP 5xx クラスラベル統一（`HTTP 503 (HTTP 5xx)`、`reasonLabel`）+ クロスパッチ · 深層監査（`DownloadHistory.normalizeFilter` 長さ上限 · `showInstallBlockedDialog(reason, fileName)` · `pendingSizeBytes` NOFOLLOW）** — 古い更新残留をワンタップで整理でき、記録要約は残り 1 枠をより新しい失敗に渡し 2 枠以上は交互に配分し、HTTP 5xx 失敗は `HTTP 503 (HTTP 5xx)` と表示されます。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v1.3.26 リリースノート](releases/v1.3.26.md)。

**v1.3.25** · **TLS 専用の失敗分類チップ・件数分離（`UpdateHistory.FILTER_TLS` · `DownloadHistory.FILTER_TLS`、`failureCategory` · `failureClassOf`、`update_dl_class_tls`、チップ `TLS 1` · 分類件数 · `[記録要約]` ショートカット、PayCal v0.6.9 · SmoothOS v0.6.4 パリティ）+ 分類チップを再タップすると `すべて` に解除しフォーカス/アクセシビリティを強化（`toggleSelection`、`pendingChipFocusTag` · `focusChipView`、ショートカットボタンの `フィルターを適用: …` TalkBack 文、SmoothOS v0.6.4 · PadRemote v0.1.41 パリティ）+ 待機 APK の minSdk/同じ versionCode を事前通知し、ブロック時は `[インストール]` を無効化して `[ファイルを削除]` を案内（`pendingCompatNotice`、`InstallCheck.pendingBlock`、`update_install_blocked_btn`、`update_pending_delete_hint`）+ その他の失敗専用の次の行動（`update_next_other`、`categoryNextAction`、v1.3.24 候補 2）+ クロスパッチ · 深層監査（`installedVersionCodeCache`）** — TLS の失敗が独自のチップと件数になり、分類チップの再タップで `すべて` に戻り、インストールできない待機 APK は事前に警告して `[インストール]` をロックします。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v1.3.25 リリースノート](releases/v1.3.25.md)。

**v1.3.24** · **確認履歴は 6 件以上で最新 5 件に折りたたみ + `[すべて表示]`（`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`·`collapsible`·`visibleRecords`、PayCal v0.6.8·PadRemote v0.1.40·SmoothOS v0.6.2 パリティ）+ `[記録の概要]` フィルター状態行と失敗分類ショートカット（最大 2 件・全体 ≤6 ボタン、`UpdateHistory.filterShortcutLabel`·`DownloadHistory.filterShortcutLabel`·`DownloadHistory.visibleCategoryFilters`、`SUMMARY_MAX_FILTER_SHORTCUTS = 2`）+ 未知のダウンロード結果コード集計の一貫性 + `[元に戻す]` 確認ダイアログの画面再生成維持（`undoDialogKind`·`restoreUndoDialogAfterRecreate`·`canUndo`·`undoableCheckHistoryCount`·`dialogDismissHook`）+ 交差パッチ・深層監査（`UpdateHistory.line` は 400 文字の詳細を優先して分類）** — 確認履歴も 5 件まではそのまま表示し、6 件以上で最新 5 件に折りたたんで `[すべて表示]` で最大 10 件を開けます。概要ダイアログには「確認 · HTTP 5xx 1」「ダウンロード · HTTP 5xx 1」のショートカットが付き、画面再生成後も元に戻す確認ダイアログが残ります。詳細は [CHANGELOG.md](CHANGELOG.md) と [v1.3.24 リリースノート](docs/releases/v1.3.24.md)。

**v1.3.23** · **起動時に一度だけフィルター設定を整理・移行（`isValidFilter` · `sanitizeStoredFilter` · `migrateStoredFilter`、`UpdateHistory.PREF_FILTER` · `DownloadHistory.PREF_FILTER`、`MainActivity.cleanUpdateFilterPrefs`）+ HTTP 5xx / TLS 専用ラベルと次の行動（`update_next_5xx` · `update_next_tls` · `update_dl_next_5xx` · `update_dl_next_tls`、`確認失敗の詳細 · HTTP 5xx` · `ダウンロード失敗の詳細 · HTTP 5xx`）+ 400 文字の保存詳細から分類（`UpdateHistory.classifyText` · `classifySource`、`failureCategory` · `nextAction` · `detailTitle` · `summaryLine` は詳細を優先）+ ダイアログの高さ下限（`NarrowLayout.dialogBoxCapPx`、`GlassDialogBox`）+ `[診断を共有]` ヘッダーの `effectiveFilter` 一致 + クロスパッチ · 深層監査）** — 破損・不明なフィルター値は起動時に一度整理され、前後に空白のある有効キーは正確なキーへ移行されます。HTTP 5xx と TLS の失敗には専用の次の行動と `HTTP 5xx` の詳細タイトルが付き、400 文字の詳細から分類するのでカードで切れた先の状態コードも見逃しません。ダイアログは低い画面や大きなフォントでも下部ボタンを保ちます。詳細は [CHANGELOG.md](CHANGELOG.md) と [v1.3.23 リリースノート](docs/releases/v1.3.23.md)。

**v1.3.22** · **確認履歴の失敗分類フィルターチップ（`UpdateHistory.FILTER_HTTP_403` · `FILTER_HTTP_5XX` · `FILTER_TIMEOUT` · `FILTER_OFFLINE` · `FILTER_OTHER`，`failureCategory` · `visibleCategoryFilters` · `effectiveFilter`，件数バッジ）+ 確認・ダウンロードの失敗分類件数（`categoryCountsLine` · `summaryCategoryLine` · `diagShareCheckLine`，`[診断を共有]` ヘッダーは確認分類 → ダウンロード分類の順）+ 消去した履歴の 1 回限りの元に戻す（`UpdateCenter.undoClearCheckHistory` · `undoClearDownloadHistory`，`CHECK_HISTORY_LOCK`，`[元に戻す]` 確認ダイアログ）+ ダウンロード履歴を最新 5 件に折りたたみ（`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6`，`update_dl_history_open`）+ `[記録の概要]` にフィルター状態・失敗分類の行（4 引数 `summaryDialogBody`）+ インストール前の互換性チェックがアーカイブ 1 回読み取りキャッシュを共有（`AppUpdater.InstallArchive` · `InstallArchiveCache`，`InstallCheck`，`UpdateCenter.pendingInstallArchive`）+ 相互パッチ・深層監査）** — 確認履歴は基本 3 チップに加えて HTTP 403・HTTP 5xx・タイムアウト・オフライン・その他の失敗で絞り込め、消去した履歴は `[元に戻す]` 確認ダイアログから一度だけ復元できます。ダウンロード履歴は 6 件以上で最新 5 件に折りたたまれ、`[記録の概要]` には選択中のフィルターと失敗分類の件数が並び、インストール前の互換性チェックはカードが読んだアーカイブキャッシュを再利用します。詳しくは [CHANGELOG.md](CHANGELOG.md) と [v1.3.22 リリースノート](docs/releases/v1.3.22.md)。

**v1.3.21** · **待機 APK メタデータキャッシュ + 署名キャッシュとアーカイブ 1 回読み取りを共有（`AppUpdater.PendingMeta` · `PendingMetaCache`、`UpdateCenter.readPendingArchive`、パス · サイズ · 更新日時キー）+ 確認・ダウンロード履歴の上限 5/3 → 10 件（`UpdateHistory` · `DownloadHistory` `MAX_RECORDS = 10`、`MAX_RAW_CHARS = 16384`、drop-oldest ガード、旧 5/3 件 JSON 互換）+ 直近 4 秒区間の平均残り時間（`UpdateProgress.EtaWindow`、停止時間 `nowElapsedMs` を反映）+ `[診断を共有]` ヘッダーの失敗分類別件数と成功率推移（`DownloadHistory.categoryCountsLine`、`UpdateHistory.diagShareDownloadLine`）+ 記録概要ダイアログのスクロール上限（`CappedScrollView` · `GlassDialogBox`、画面高さ 85 % · 最小 72 dp）** — 待機 APK の署名指紋・一致状態・バージョンメタを 1 回のアーカイブ読み取りでまとめてキャッシュし、確認・ダウンロード履歴を 10 件まで保持します。残り時間は直近 4 秒の速度から計算し停止時間も反映、共有ヘッダーにはダウンロード失敗分類と推移が付き、概要ダイアログ本文は 85 % の高さ内でスクロールします。詳細は [CHANGELOG.md](CHANGELOG.md) と [v1.3.21 リリースノート](docs/releases/v1.3.21.md)。

**v1.3.20** · **ダウンロード履歴に HTTP 5xx・その他の失敗フィルターを追加（`DownloadHistory.FILTER_HTTP_5XX` · `FILTER_OTHER`、9 個のチップ、すべての失敗が必ず 1 つの分類に入る）+ `effectiveFilter` の統一（成功チップが 0 件・履歴 0 件なら復元フィルターを維持し、消えた失敗分類だけ「すべて」に戻る）+ 記録概要の成功率推移行（`DownloadHistory.trendLine` · `UpdateHistory.checkTrendLine`、`成功率の推移 · 以前 2 件 50% → 最新 1 件 100%（上昇）`）+ `[記録の概要]` に確認・ダウンロード履歴の消去ショートカット（`showGlassDialog` 配列オーバーロード、既存の件数確認ダイアログ）+ 待機中 APK の署名状態・指紋キャッシュ（`AppUpdater.SignerCache`、`UpdateCenter.pendingSignerInfo`、パス・サイズ・更新時刻キー）** — ダウンロード履歴で `HTTP 5xx`・「その他の失敗」も絞り込めるようになり、`[記録の概要]` には成功率の推移と確認・ダウンロード履歴の消去ショートカットが付きます。待機中 APK の署名状態と指紋はファイルキーで 1 回だけ読み込みます。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.20 リリースノート](releases/v1.3.20.md)。

**v1.3.19** · **ダウンロード履歴の失敗分類フィルターチップと件数バッジ（`DownloadHistory.FILTER_*` · `failureClassOf` · `visibleFilters` · `effectiveFilter`、`すべて 3 · 成功 1 · HTTP 403 1 · タイムアウト 1 · チェックサム不一致 1 · チェックサムファイル破損 1 · 保存容量不足 1`、フィルター別に統計・件数を再計算、件数 0 の分類は非表示・選択中のチップは保持・消えた分類はすべてへ復帰）＋ 確認・ダウンロード記録の統合サマリーダイアログ（`UpdateHistory.summaryDialogBody` · `checkStatsLine`、`[記録の概要]`、成功率・平均 ms・件数・最新失敗分類、`[コピー]` · `[共有]` · `[閉じる]`）＋ 最新の失敗だけに `[再ダウンロード]`（`DownloadHistory.newestFailure` / `isNewestFailure`）＋ 待機中 APK の SHA-256 キャッシュ `AppUpdater.ShaMatchCache`（パス・サイズ・更新時刻・期待ハッシュをキーに、再描画ごとの 1.4 MB 再ハッシュを防止）＋ 成功詳細の署名キー行（`DownloadHistory.signerLine`、`待機中 APK の署名キー · baebebd3…66fdff · 一致`）＋ クロスパッチ・監査（履歴を消去するとフィルターをすべてに戻して新しい記録が隠れないように、`pendingApk` の SHA 検証、`sha256Hex` / `fileMatchesSha256` / `pendingSizeBytes` / `UpdateProvider.resolveApk` の NOFOLLOW ガード、署名状態・指紋を 1 回だけ取得して再利用）** — ダウンロード履歴を `すべて · 成功 · HTTP 403 · タイムアウト · チェックサム不一致 · チェックサムファイル破損 · 保存容量不足` のチップで絞り込め、件数バッジが付きます。`[記録の概要]` は確認・ダウンロード記録の成功率・平均 ms・件数・最新失敗分類を 1 画面にまとめ、`[コピー]`・`[共有]` できます。`[再ダウンロード]` は最新の失敗だけに付き、待機中 APK は SHA-256 検証結果をキャッシュしてカード再描画ごとの再ハッシュを避けます。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.19 リリースノート](releases/v1.3.19.md)。

**v1.3.18** · **平均速度から求める残り時間（`UpdateProgress.etaSeconds` · `etaText` · `progressBody`、`ダウンロード中 45% · 626 KB / 1.39 MB · 残り約 3 秒`、`UpdateCenter.downloadStartedNanos`、再試行中は省略）+ `.sha256` チェックサムファイル自体の破損原因の細分化（`AppUpdater.parseSha256Asset` `len65` · `name` · `two` · `empty` · `format` → `チェックサムファイル破損` ラベル・原因行・`update_sha_asset_failed`・`sha-asset:<原因>`、`チェックサム不一致`・`API ダイジェスト不一致` とは別）+ ダウンロード結果ごとの件数（`DownloadHistory.countsLine` `成功 1 · キャンセル 1 · 失敗 1 · チェックサムファイル破損 ×1`、12 引数 `diagnostics` `ダウンロード件数:`）+ 記録 3 件以上で折りたたみ（`UpdateHistory.recordsCompressible` · `recordsSummary` · `recordsToggleLabel` · `recordsToggleA11y`、`update_records_open`、`[記録を表示]` / `[記録を折りたたむ]`）+ `[ファイルを削除]` の確認画面（`confirmDeletePendingApk`、ファイル名・十進サイズ・SHA-256 先頭部）+ 失敗詳細での待機ファイル整理（ボタン 4 つを縦一列）と本文の選択コピー + クロスパッチ・監査（空の時刻の TalkBack 文、待機 APK の NOFOLLOW ガード）** — ダウンロード中は `残り約 3 秒` のように残り時間が付き、公開されたチェックサムファイル自体が壊れているときは `チェックサムファイル破損` と原因（65 桁の 16 進・異なるハッシュ 2 つ・ファイル名の中のハッシュ・空ファイル・形式エラー）を伝えます。ダウンロード履歴には `成功 1 · キャンセル 1 · 失敗 1` の件数行が追加され、確認履歴とダウンロード履歴が両方 3 件以上になると 1 行の概要と `[記録を表示]` に折りたたまれ、`[ファイルを削除]` はファイル名・サイズ・SHA-256 の先頭部を見せてから確認します。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.18 リリースノート](releases/v1.3.18.md)。

**v1.3.17** · **待機中のアップデートファイル整理 + ダウンロード履歴詳細の連動（`DownloadHistory.pendingSummary` · `detailOpenable` · `rowA11y`、`UpdateCenter.pendingSizeBytes` · `deletePendingApk`、カードと成功詳細の `[ファイルを削除]`、シンボリックリンクはリンクのみ・ディレクトリ保持）+ エラーラベルの明確化（`チェックサム不一致` と `API ダイジェスト不一致` を分離、SHA 先頭 8 桁の要約、`shaWant`/`shaGot`）+ chunked ダウンロードは `0 B` から十進 KB/MB を受信量表示 + クロスパッチ・監査（`wholeElapsed` 整数リテラル検証・空時刻行の遮断）** — ダウンロード詳細に待機中の更新ファイル名・十進サイズ・SHA-256 先頭 12 桁が表示され `[ファイルを削除]` を実行できます。カードにも削除ボタンが付きます。ハッシュ失敗はチェックサム不一致と API ダイジェスト不一致に分けて表示されます。Content-Length の無いダウンロードは最初から受信サイズを表示します。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.17 リリースノート](releases/v1.3.17.md)。

**v1.3.16** · **ダウンロード履歴の成功率・平均所要時間 1 行（`DownloadHistory.statsLine`、11 引数 `UpdateHistory.diagnostics`、`直近 3 件中 成功 1 件（33%）· 平均 447 ms`） + 失敗詳細の `[コピー]`・失敗行の長押しコピー（`MainActivity.copyDownloadDetail`、5 引数 `Views.detailRow`、`DownloadHistory.detailRowA11y`、正直なトースト） + クロスパッチ・監査（`CANCEL_LOCK` · `DOWNLOAD_HISTORY_LOCK` · `downloadWorker == Thread.currentThread()` の finally 競合、配信直前のキャンセル固着防止、容量不足タイトル分類）** — `ダウンロード履歴（直近 3 件）` の見出し下に成功率と平均所要時間の 1 行が表示され、失敗詳細ダイアログの `[コピー]` または失敗行の長押しでマスク済みの詳細をコピーできます。診断レポートにも `ダウンロード統計:` 行が入ります。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.16 リリースノート](releases/v1.3.16.md)。

**v1.3.15** · **失敗したダウンロード履歴行のタップ詳細 + `[再ダウンロード]`（`DownloadHistory.detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`、48 dp `Views.detailRow`・TalkBack、トークンマスク済み理由最大 200 字・所要 ms・次の行動、`[アップデートをインストール]` と共通の再確認→ダウンロード `checkThenDownload` 経路）+ ダウンロード所要 ms の単調時計（`UpdateProgress.elapsedMs`、`"ms"` JSON、履歴行・診断に表示）+ 進捗の TalkBack polite ライブリージョン（10% / 1 MB の読み上げ境界、再試行・キャンセルは即時通知）+ 監査（単一 `finishedAt` で時刻一致、破損した `ms` は 0、15 sp 1.15× 予算）** — `ダウンロード履歴（直近 3 件）` の失敗行をタップすると、マスク済みの理由全体・所要時間（ms）・次の行動をダイアログで表示し、再試行できる失敗には `[再ダウンロード]` が付きます。履歴行と診断レポートには `成功 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk` のように所要時間が表示され、ダウンロード中は TalkBack が 10%（または 1 MB）単位でのみ進捗を読み上げます。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.15 リリースノート](releases/v1.3.15.md)。

**v1.3.14** · **横型プログレスバー（`UpdateProgress.barState` 確定的 0..100・合計不明時は流れるバー、単色 `Views.SliderTrack`・グラデーション 0%、キャンセル/完了/失敗で非表示）+ ダウンロード履歴 3 件（`DownloadHistory`、`ダウンロード履歴（直近 3 件）`・`[履歴を消去]`・診断レポートのブロック）+ ユーザー UI 指示（アコーディオンの `?` 文字 → 円形線画の `ⓘ` アイコン、開くと `×`、ヘッダー行全体がタップ対象）+ 交差パッチ（`Authorization: Bearer ghp_…` の二重マスクを `Bearer ***` に正規化、`DOWNLOAD.peek()` はメインスレッドのみ）+ 監査（`startUpdateDownload()` は開始してから描画するためキャンセルボタンとバーが即表示、遅すぎたキャンセルはインストーラーを開かない（`CANCEL_TOO_LATE`））** — 更新 APK のダウンロード中、進行行の下に単色の横型バーが 0..100 で伸び（合計不明時は流れるバー）、キャンセル・完了・失敗で消えます。更新カードには直近のダウンロード 3 件（`成功 · 12-29 22:10 · PadCTS-1.3.14.apk` など）と `[履歴を消去]` が追加され、アコーディオンのヘルプは裸の `?` から円形 `ⓘ` アイコンになり、ヘッダー行のどこをタップしても開閉します。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.14 リリースノート](releases/v1.3.14.md)。

**v1.3.13** · **ダウンロード進捗（%）表示（`ダウンロード中 45% · 626 KB / 1.39 MB`、10 進単位、Content-Length が無いときは受信バイトのみ `ダウンロード中 621 KB`、64 KB・パーセント段階で間引き、再試行時は `(0, -1)` にリセット）+ フィルター別統計（`成功率 60% · 平均 5,005 ms`）+ 診断レポート拡張（`折りたたみ状態`・`最後のダウンロード結果`）+ 交差パッチ（短い `X-Api-Key`/`X-Auth-Token` の値も伏せる、空履歴の描画でフィルター pref を消さない）+ 監査（キャンセル文言を保持・不変の進捗スナップショット・最終バイトを必ず通知）** — 更新 APK のダウンロード中、進行行が `ダウンロード中 45% · 626 KB / 1.39 MB` のように変わります。Content-Length が無い場合はパーセントを出さず受信バイトのみ表示します。選択中のフィルターチップの下にそのフィルターの `成功率 60% · 平均 5,005 ms` が 1 行追加され、[診断をコピー]/[診断を共有] のレポートに `折りたたみ状態` と `最後のダウンロード結果` が入ります。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.13 リリースノート](releases/v1.3.13.md)。

**v1.3.12** · **更新ダウンロードの再試行 3 回（800/1,600 ms）・3 分予算・[ダウンロードをキャンセル]・`再試行 1/2` + `.part` の安全な整理（シンボリックリンク/ディレクトリを追わず、Error でも残さない）・申告 Content-Length が 64 MB を超えたら読み取り前に拒否・ENOSPC で即停止 + 交差パッチ（[診断を共有] 件名 `PadCTS v1.3.12 診断`、本文ヘッダー `選択フィルター: … · まとめ`、共有アプリ無し時 `共有できるアプリが無いためコピーしました`）+ 監査（storeVerifiedApk のシンボリックリンク遮断・整理範囲の限定・pending prefs ガード）** — 更新 APK は `.part` に受けて最大 3 回試行（800 ms → 1,600 ms）し、全体 3 分予算で止まります。再試行中は `再試行 1/2` と **[ダウンロードをキャンセル]** が表示されます。申告 Content-Length が 64 MB を超える場合は読み取り前に拒否し、途中で切れた本文は再試行、保存容量不足（ENOSPC）は即停止します。[診断を共有] は件名とヘッダー（`選択フィルター: すべて 5 · 成功 3 · 失敗 2`）を付けて送ります。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.12 リリースノート](releases/v1.3.12.md)。

**v1.3.11** · **直近の成功率 1 行（`直近 5 件中 成功 3 件（60%）`）+ 失敗詳細ダイアログ（トークンを伏せた失敗理由全文・失敗ごとの次の行動）+ 確認履歴の折りたたみ（`open.update_history`）+ `timeout` 記録に `（16秒予算）` を表示 + 相互パッチ（静かな自動確認が手動確認のコールバックを奪わない・確認/ダウンロードのキュー拒否やメインスレッド投稿失敗でスロットを解放）+ 監査（`MAX_RAW_CHARS = 8192` で 5 件の往復を保証・トークン除外の冪等性）** — 確認履歴の下に直近の成功率が 1 行で表示され、失敗行をタップするとトークンを伏せた失敗理由全文（最大 400 文字）と、その失敗に応じた次の行動をダイアログで示します。3 件以上ある履歴は最新 1 件に折りたたまれ、[すべて表示]/[折りたたむ] で開閉します。タイムアウトで終わった確認は `タイムアウト（16秒予算）` のように原因を添えて表示します。詳しくは [CHANGELOG.md](../CHANGELOG.md) と [v1.3.11 リリースノート](releases/v1.3.11.md)。

**v1.3.10** · **確認ごとの所要時間（ms）+ フィルターチップの件数バッジ（`全体 5`・`成功 3`・`失敗 2`）+ 相互パッチ（更新確認 16 秒の総時間予算 `UpdateCheck.TOTAL_MS = 16000`・ホップごとの残り予算・`setConnectTimeout(0)` の無限待ち防止・`hopTimeout` のオーバーフロー対策・`httpStatus` の単語境界・`isHostOnlyOffline` の区切り文字のみ誤判定防止）+ 監査（UpdateCenter の pref 書き込みガード・履歴書き込み失敗後も [次の行動] を表示）** — 更新確認の記録ごとに所要時間（ミリ秒）を保存し、記録行（`成功 · 12-29 17:40 · 1,200 ms`）と診断レポートに表示します。全体/成功/失敗チップには件数が付き（`全体 5`・`成功 3`・`失敗 2`）、確認 1 回は API と Web フォールバックを合わせて 16 秒の総予算内で終わり、予算を使い切ると接続を開かずに停止します。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v1.3.10 リリースノート](releases/v1.3.10.md)。

**v1.3.9** · **更新確認履歴を 5 件に拡張 + 全体/成功/失敗フィルターチップ + [診断をコピー]/[診断を共有] + 相互パッチ（digest の `sha256:`/64-hex 厳格検証、`.sha256` 厳格パーサー、リリース JSON の厳格な型、アコーディオン `open.*`/`help.*` の孤児 pref 整理、保存済み最新バージョンの検証）+ 監査（FlowLayout の UNSPECIFIED/RTL）** — 確認履歴は最大 5 件になり、全体/成功/失敗チップで絞り込めます。履歴が 0 件ならチップは非表示、[履歴を消去] で全体に戻り、選択は回転・テーマ切替後も保持されます。360 dp ではチップが折り返します。更新カードの **[診断をコピー]・[診断を共有]** は、アプリバージョン・最後の確認・最新バージョン・APK サイズ・ダウンロード済み更新・署名キー指紋・確認履歴を整えたレポート（2,000 字上限、元のログなし）を作り、クリップボードまたは OS 共有シート（`ACTION_SEND`、新規権限ゼロ、失敗時はクリップボードへフォールバック）に渡します。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v1.3.9 リリースノート](releases/v1.3.9.md)。

**v1.3.8** · **最近の比較要約の[共有] + 更新確認履歴の失敗別の次の行動案内と失敗理由の件数要約 + 相互パッチ（`startCheck` 失敗経路の prefs 書き込みガード、`fallbackRelease` の正規タグ一致、`UpdateHistory` の時刻上限 `MAX_AT_MS`、前回確認失敗後に古い "最新バージョン" を表示しない）+ 監査（診断・アプリ pref の型安全な読み取り、トリガーワーカーの例外安全）** — 最近の比較履歴の下の**[要約をコピー]**の隣に**[共有]**が追加され、同じ構造要約（最新 5 件、元のログ・画面文言なし）を OS の共有シート（`ACTION_SEND text/plain`、新規権限ゼロ）で他のアプリへ送れます。共有画面を開けない場合はクリップボードへコピーし、結果をトーストで知らせます。更新カードの確認履歴には**オフライン・HTTP 403・タイムアウト**の失敗ごとの一行の次の行動案内と、`成功 1 · 失敗 2 · HTTP 403 ×1 …` のような件数要約行が追加され、前回の確認が失敗したときは古い最新バージョン情報から「最新バージョンです」と表示しなくなりました。詳細は [CHANGELOG.md](../CHANGELOG.md) と [v1.3.8 リリースノート](releases/v1.3.8.md)。v1.3.7 の最近の比較要約コピー・Google アプリ凍結の強調・3 行の確認履歴・[履歴を消去]・`releaseDownloadPath` 資源バインド、v1.3.6 の `not_open` バッテリーショートカット・履歴の展開・状態行、v1.3.5 の理由別 1 タップショートカット・直近 5 件の比較履歴、v1.3.4 の `not_open` 分離・[アドレスをコピー]・[共有]、v1.3.3 の[もう一度比較]・`DOWNLOAD_URL_MAX = 2048`、v1.3.2 の `mCurrentFocus` 優先の画面判定・リリースノート折りたたみ、v1.3.1 の境界ハプティクス修正・ダウンロード URL ポリシー、v1.2.6 の全面半透明クリスタルガラスタブバーと v1.2.5 の UI/UX 改版もそのまま維持しています。

ジェスチャーバーの長押しで「かこって検索」、電源ボタンの長押しで Gemini を起動します。ボタンの動作を変えたくない場合はクイック設定タイルを使えます。Breeno ログの監視は長押し時のみ必要です。利用には一時的な root 権限が必要です。

## 準備物（公式リンク）

| 準備物 | ダウンロード / リンク · メモ |
| --- | --- |
| Google アプリ<br>必須 | [Play ストア](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox)<br>インストールしてログイン。CTS・Gemini はこのアプリを通して呼び出されます。 |
| Shizuku<br>必須 | [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play ストア](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)<br>Shark-en が root を取るときに必要です。 |
| KernelSU<br>必須 | [v3.3.1 固定](https://github.com/tiann/KernelSU/releases/tag/v3.3.1)<br>⚠️ **v3.3.2 以上へ更新しない**（カーネル LKM の不一致でソフトリブートが効かなくなることがある） |
| Shark-en（一時 root）<br>必須 | [v2.6.1 固定](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1)<br>ディシィ原典の確認バージョン **v2.6.1（固定）** — v2.6.10 はタブレットのインストールで止まります |
| PadCTS<br>必須 | [最新リリース](https://github.com/WaraGe/PadCTS/releases/latest)<br>このアプリ |
| PadFont（相棒アプリ）<br>任意 | [最新](https://github.com/WaraGe/PadFont/releases/latest)<br>フォント変更が必要なとき |
| OPD2515_CST<br>任意 | [GitHub](https://github.com/JngVedere/OPD2515_CST)<br>root なしの代替案 |
| 参考記事<br>— | [ディシィ原典ガイド](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)<br>OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB<br>PC での作業時 | [Google 公式 platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip)<br>ワンクリックスクリプトが自動で取得します。 |

## 手動インストール — タブレットで順番に

> 初めての人もこの順番で進められます。アプリ内の **GUIDE · 初心者向け詳しい説明書** カードにも同じ内容があり、準備物ボタンを押すとブラウザで公式ページが開きます。

### ステップ 1 · 準備
設定 → タブレット情報 → ビルド番号を 7 回タップして開発者向けオプションを有効にし、USB デバッグ（またはワイヤレスデバッグ）をオンにします。Google アプリをインストールしてログインしておきます。

### ステップ 2 · アプリのインストール
Shizuku、KernelSU v3.3.1、Shark-en v2.6.1、PadCTS をインストールします。タブレット画面に ColorOS のセキュリティ警告やスライド認証が出たら画面でそのまま通してください。**Zygisk Next・Vector・Ember はインストールしません。**

### ステップ 3 · 一時 root（Shark-en → KernelSU）
Shizuku を起動し、Shark-en で Shizuku 接続（authorized）を確認して Root manager を KernelSU にし、**[One-click root]** を押します。ログに `DONE` が出て KernelSU マネージャーが有効になれば完了です。失敗したら**同じ起動で連打せず**、再起動してから一度だけやり直してください。

### ステップ 4 · PadCTS のスーパーユーザー許可
KernelSU マネージャーの **[スーパーユーザー]** タブで PadCTS を許可します。PadCTS の STATUS カードで `一時 root（su）` が**許可済み**になれば準備完了です。

### ステップ 5 · PadCTS の設定と動作確認
SETUP で **[Google をデフォルトのアシスタントに設定]** と **[画面読み取りをオン]** を押し、通知権限を許可します。下部バー・電源ボタン長押しを使うには **[Breeno を無効にする]** の後、TRIGGERS で **Breeno ログ監視**をオンにします（任意）。TRIGGERS の **[かこって検索をテスト]**・**[Gemini をテスト]** とクイック設定タイル（'かこって検索 (CTS)'、'Gemini'）で動作を確認してください。

### ステップ 6 · 完全再起動後の復帰
一時 root なので完全再起動すると root が解除されます。アプリと設定は残るので、Shark-en で一時 root をやり直し KernelSU で PadCTS を許可すればすぐ使えます。設定を変えるときは通常再起動ではなく<strong>ソフトリブート（Soft Reboot）</strong>を使ってください。

## よくある質問・注意事項

<div align="left">

- **KernelSU を v3.3.2 以上に更新しないでください。** v3.3.1 を維持してください。
- **Breeno が無効なのは正常です。** 削除せず無効化だけに。Breeno が「なし（削除済み）」なら上のコマンドで復元してから無効化します。
- **下部バーが無反応なら** **設定 → システムナビゲーション → ジェスチャー → 「ジェスチャーガイドバーを長押しして Breeno を有効化」** が ON か確認してください。
- **完全再起動すると root と監視がオフになります。** Shark-en で再度 root して監視をオンに戻します。
- **最近のアプリから隠す** — 設定タブの RECENTS カードで切り替えます。
- **アップデートのインストールが止まったら** UPDATE カードの `[設定を開く]` から「不明なアプリのインストール」を許可してください。SHA-256 が不一致だと中止し、ファイルは残しません。
- **root なしで使いたい場合** [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。
- **他の監視アプリ（OpdCTS など）** と同時にオンにすると二重実行になります。1 つだけにしてください。
- **監視・タイル実行は画面がオンでロック解除されているときだけ動きます。**
- **バックグラウンドで監視が止まる場合** バッテリー最適化・自動起動を確認してください。 それでもよく止まる場合は 設定 → バッテリー で PadCTS の<strong>アプリクイックフリーズ（App Quick Freeze）</strong>をオフにしてください。ColorOS が `com.oplus.athena` でアプリを凍結している端末では `adb shell pm disable-user --user 0 com.oplus.athena` で無効にできます（RAM 拡張と最近のアプリの一括終了は使えなくなります。戻すには `adb shell pm enable com.oplus.athena`）。

</div>

## 権限・セキュリティ

<div align="left">

- 要求する権限はちょうど **5 つ**：任意の Breeno ログ監視用 3 つ（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ アプリ内アップデート用 2 つ（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。
- **`INTERNET` はアプリの更新確認・ダウンロードだけに使います。** GUIDE のリンクは従来どおり `Intent.ACTION_VIEW` で外部ブラウザを開きます。ダウンロードは GitHub 最新リリース JSON と APK・SHA-256 ファイルだけです。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・外部ストレージ・アクセシビリティ権限はありません。
- **更新ファイルは SHA-256 を検証してから**アプリ専用の `cache/updates/` へ保存し、非公開 `UpdateProvider`（exported=false）が `cache/updates/PadCTS-*.apk` のみ読み取り専用で提供します。未許可なら 設定 → 不明なアプリのインストール へ案内し、許可後に `ACTION_VIEW` で開きます。
- **`su` 専用 · フック 0。** root は `su -c` コマンド実行だけに使います。
- ログ本文は保存も外部送信もせず、構造化されたイベント種別だけを扱います。

</div>

<details>
<summary>設定 · Windows</summary>

タブレットを **USB で PC につなぎ**、**USB デバッグ**をオンにして、下のどちらか 1 行を実行してください。

**PowerShell 5.1+（推奨）**

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

</div>

**Windows コマンド プロンプト (CMD)**

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

</div>

スクリプトが行うこと:

<div align="left">

1. `adb` がなければ Google 公式の `platform-tools-latest-windows.zip` を `%LOCALAPPDATA%\PadTools\platform-tools` にダウンロード・展開します。
2. `adb devices` で端末の接続を待ち、`unauthorized` ならタブレットの [USB デバッグを許可] ポップアップを案内します。
3. **Google アプリ**（`com.google.android.googlequicksearchbox`）を確認し、なければタブレットで Play ストア（`market://details?id=…`）を自動で開いてインストールを待ちます。
4. GitHub REST API で **KernelSU v3.3.1**（タグ固定）· **Shizuku 最新** · **Shark-en v2.6.1**（タグ固定）· **PadCTS 最新**（プレリリース含む `/releases?per_page=10`）の APK を取得し `adb install -r` でインストールします。インストール直前に、タブレット画面に ColorOS のセキュリティ警告やスライド認証が出たら画面でそのまま通すよう 1 行案内します。`-InstallPadFont` で PadFont もインストールします。
5. **任意の ADB 設定**（Y/N 確認後）: Google アシスタントの役割（`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`）+ 画面読み取り（`assist_structure_enabled`、`assist_screenshot_enabled`、`READ_SCREEN_CONTEXT`）、**Breeno 無効化**（`pm disable-user --user 0 com.heytap.speechassist` — アンインストールはせず、希望時のみ）、PadCTS の**通知権限**（`POST_NOTIFICATIONS`）と**バッテリー許可リスト**（`deviceidle whitelist`）。ColorOS のシステム全体の最適化（`safecenter_system_optimization`）は変更しません。
6. 最後に **PASS / FAIL / SKIP / UNKNOWN のサマリー表**を表示します：`ADB · 端末接続 · Google アプリ · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google アシスタントの役割 · Breeno 無効化 · 通知 / バッテリー`。
7. 一時フォルダーを整理し、**タブレットで自分で押す 4 ステップ**を案内します。

</div>

**出力言語**: PC の表示言語（`(Get-UICulture).TwoLetterISOLanguageName`）を自動判定して **한국어 · English · 中文 · 日本語 · Русский · ไทย** で案内します（それ以外は English）。固定するには：

<div align="left">

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ja
```

</div>

**オプション**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant`（最初の質問を飛ばして任意設定へ）· `-SkipConfigure` · `-Yes` · `-DryRun`（ダウンロード・インストールせず計画だけ表示）

> ⚠️ **Android のセキュリティ上、USB デバッグ許可のポップアップ、Shizuku の開始、Shark-en [One-click root]、KernelSU スーパーユーザー許可は必ずタブレットで自分で押す必要があります。** スクリプトはアプリのインストールと確認済みの安全な ADB 設定までだけを自動化します。
> 署名の衝突（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）が出たら、既存アプリをアンインストール（`adb uninstall <パッケージ>`）してから再実行してください。そのアプリのデータは消えます。

### 簡単な Unix（macOS/Linux）スクリプト

`tools/setup-unix.sh`（curl・unzip・python3 が必要）で同じ流れをターミナルから実行できます：`bash tools/setup-unix.sh --lang ja`。

</details>

<details>
<summary>ビルドとテスト</summary>

Android SDK（`platforms;android-35`、`build-tools;35.0.0`）と JDK 17 だけで十分です。Gradle 依存はありません。

<div align="left">

```bash
# 1) テスト: JVM（AppUpdater・Liquid Glass・6 言語を含む）+ padcts.sh + CI ヘルパー + スクリプト検査 + setup-unix flow
sh tests/run-tests.sh

# 2) APK ビルド → padcts-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 署名（キーストアはリポジトリ外に保存）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

</div>

エミュレーター UI スモークテスト（`ci/emulator-smoke.sh`）は API 34 で実行し、ホーム・設定・ガイドのタブを移動しながらカード文言を **韓国語|英語** のペアで確認します。

</details>

## ライセンス

GPL-3.0-only。第三者の通知は [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照してください。
UI デザインは [`wolfdate25/ember`](https://github.com/wolfdate25/ember) を参考にし、トリガー/ログの事実は [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) に基づきます（同リポジトリの `scripts/adb_setup.ps1` が任意 ADB 設定とサマリー表の着想元です）。

<details>
<summary>関連リンク</summary>

[`CHANGELOG.md`](../CHANGELOG.md)

</details>

</div>
