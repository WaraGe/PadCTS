# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS アイコン" style="border-radius:24px;">

OPPO Pad Mini（OPD2515 · ColorOS 17）で**一時 root（`su`）だけでかこって検索と Gemini を起動する**軽量 Android アプリです。

- **Xposed・Vector・Zygisk・ランチャーフックなし** — `system_server` に入るフック（Vector/Zygisk）はこのタブレットで `oplus.fg` `DeadObjectException` のソフトリブートクラッシュを起こしました。PadCTS はその系統のコードを完全に排除しています。
- **最小権限 · フック 0** — 権限はちょうど 5 つ：任意の Breeno ログ監視用 3 つ（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ アプリ内アップデート用 2 つ（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・外部ストレージ・アクセシビリティ権限はありません。root は `su -c` コマンド実行だけに使います。
- **クイック設定タイル 2種** — `かこって検索 (CTS)` と `Gemini`。押すと通知パネルが閉じてから起動します。
- **ワンクリック設定と純正復元** — Google をデフォルトのアシスタントに設定、画面読み取り（Assistant can see the screen）のオン/オフ、Breeno の無効化/再有効化、HeyTap アプリストアの読み取り専用チェック。変更前に `/data/adb/padcts/backup.env` へバックアップします。
- **任意の Breeno ログ監視（既定オフ）** — `su` で `logcat -b system` を読み、下部バー長押し（Breeno 無効時）と電源ボタン長押しを検知して CTS / Gemini を起動します。監視中は**常駐ウォームアップヘルパー**が `IVoiceInteractionManagerService` を先にバインドします。
- **最近のアプリから隠すトグル（既定オフ）** — この画面のタスクだけを最近のアプリから隠します。root もフックも不要。
- **アプリアイコン 5種（v0.2.1）** — アンバー・インディゴ・オーロラ・チタン・バイオレットを `<activity-alias>` と `DONT_KILL_APP` で切り替え。
- **6言語対応（v0.2.2）** — 한국어 · English · 中文 · 日本語 · Русский · ไทย。端末の言語に自動で従い（`zh-CN`/`zh-TW` → 中国語）、その他は English にフォールバック。
- **インタラクティブ STATUS チェックリスト（v0.2）** — `N/7 準備完了` バッジ、タップできる 9 行、結果コールアウトと直し方。
- **アプリ内の詳しい初心者ガイド + ワンクリック ADB スクリプト（v0.2.9）** — GUIDE カードに概要、Ember との違い、10 個のショートカットボタン、6 ステップの初心者ガイド、FAQ、PC（ADB）PowerShell/CMD ワンクリックコマンドとコピーボタンを追加。`tools/setup-windows.ps1` は ADB（なければ）と必要な APK をインストールし、Google アプリを確認し、確認のうえ任意の安全な ADB 設定を適用し、PASS/FAIL/SKIP/UNKNOWN の結果表を表示します。

- **Liquid Glass UI + 3 タブ（v1.0.0）** — 純粋な Android API で半透明ガラス表面を実装（`LiquidGlassDrawable.java`：上→下のシーン、1dp スペキュラーグラデーション枠、柔らかい外側シャドウ、200ms スライド選択インジケーター、`onDraw` 割り当てゼロ、API 28~35 安全フォールバック）。下部の**フローティングカプセルナビゲーションバー**で **ホーム（状態・実行）/ 設定 / ガイド** の 3 タブに分け、スクロール下部にバーの高さ分の余白を確保しました。
- **アプリ内アップデート（v1.0.0）** — アプリ起動時に 1 日 1 回 GitHub の最新リリースを静かに確認し、新しければ Liquid Glass ポップアップ（`[あとで]` / `[更新する]`）を表示。APK と SHA-256（API `digest` または `.sha256` アセット）をダウンロードし、**ハッシュ検証後にのみ**アプリ専用の `cache/updates/` へ保存。未許可なら `設定 → 不明なアプリのインストール` へ案内し、許可後に `ACTION_VIEW` でインストール画面を開きます。非公開 `UpdateProvider` が `cache/updates/PadCTS-*.apk` のみ読み取り専用で提供します。
- **ブリッジ改修と正直な再接続（v1.1.1）** — Breeno ログ監視はもう諦めません。`su logcat` の接続が切れたら 1 秒→60 秒の上限付きバックオフで無限に再接続し、画面オフ・ロック中は `su` を起動せず 60 秒ごとの確認だけ、画面点灯・ロック解除で即再接続します。ウォッチドッグが読み取りスレッドと常駐ヘルパーを監視し、通知・TRIGGERS・STATUS は「再接続中」・回数・最後の原因を正直に表示。再起動後に一時 root が戻ってアプリを開くと、オフにしていない監視を自動で再開します。`su -c logcat` のまま、READ_LOGS なし・LogcatManager のポップアップなし・権限 5 つ・フック 0。
- **アプリ内アップデートの点検・修正（v1.1.1）** — インストール前にダウンロード APK とインストール済みアプリの署名証明書を比較し、署名キーが違うときは「上書きできない」と明示してアプリ情報（アンインストール）を開きます。[あとで] は 24 時間のスヌーズに変更（同じバージョンを永久に飛ばさない）、失敗した確認は 15 分後に再試行、古い待機 APK を整理。
- **アプリ内アイコン + 自動テーマ（v1.1.1）** — 上部ロゴが選んだランチャーアイコン（5 種）に追従。テーマに **自動（システム）**（`UI_MODE_NIGHT_MASK`）を追加し、システムのダークモード切替で画面・ドック・Liquid Glass の色が即座に変わります（6 言語）。
- **監視の復旧・下部ドックのブラー/自動非表示（v1.1）** — Breeno ログ監視が予期せず切れた場合、1 秒→16 秒間隔で最大 5 回自動再試行し、画面が点灯すると待機中の再試行を前倒しします（自分でオフにした監視は自動で戻りません）。下部カプセルバーの背景を実際にブラー（API 31+）し、下へスクロールすると隠れ、上へスクロールすると再表示されます。v1.1 は v1.0.0 · v0.3.x と同じ元の署名キーで署名：v1.0.0 は上書き更新でき、新しいキーで配布された v1.0 はアンインストールが必要です。
- **停止・凍結した root logcat が watch-stop 後も生き残る問題を修正 (v1.2.4)** — `padcts.sh` の `watch-stop`・`warm-stop`・`warm`（旧ヘルパーの置き換え）は、cmdline 検証を通った watcher/warm の pid を既定の SIGTERM で終了していました。しかし SIGSTOP で止まったタスク（状態 `T`）や ColorOS Hans の cgroup freezer で止まったタスク（`wchan` `do_freezer_trap`・`cgroup.events` `frozen 1`）は TERM を処理できず、シグナルは SIGCONT まで保留されたままです。そのため `watch-stop` がすでに `watch.pid` を消した後も root logcat が生き残り、二度と見つけられない孤児としてアプリのパイプを握り続け、再接続がその横に新しい監視を起動していました。検証済みの watcher/warm pid は今後 `kill_hard`（SIGKILL — 停止・凍結したタスクにも即座に届く）で終了します。logcat も熱ヘルパーも終了時にフラッシュするものはありません。SIGSTOP（状態 T）の watcher と warm ヘルパーが実際に終了することを 8 つの新しいチェックで確認しました（修正前のスクリプトでは 4 つが失敗）。
- **スライダーのトラックを 8 dp の設計厚で描画 (v1.2.3)** — プラットフォームの SeekBar は進行 Drawable に内容高さ全体を渡し、`AbsSeekBar.onMeasure` はそれを 26 dp のつまみ以上に保つため、v1.2.1/v1.2.2 の `SliderTrack` は 8 dp ではなく 26 dp の太い二色カプセル（低い割合の塗りも 26 dp）で描かれていました。純 Java の `GlassSliderTrack` で厚さ 8 dp・上下中央・半径 4 dp・最小の塗りは 1 厚み（8 dp）にしました。
- **ポップアップを透明度スライダーから完全除外 · クリーンなニュートラル白/ダーク背景 · バッテリーのアイドル最適化 (v1.2.2)** — すべてのモーダルダイアログ（起動時アップデートポップアップ、インストール権限の案内、署名不一致ダイアログ — すべて `STYLE_DIALOG`）は `dock_glass_pct`・`card_glass_pct` の両方から完全に除外され、ライト/ダークとも常に高コントラストの不透明ソリッド（塗り alpha 255 + 固定の控えめな光沢）で描かれます。v1.2.1 の色付きグラデーションとラジアルオーブは削除し、背景はライト `#F7F8FA→#F5F6F8`・ダーク `#101216→#0C0E12` のニュートラル 2 色にしました。ライト/ダーク × 6 言語 × 360 dp〜横向きの UI ディテール総点検：未選択セルの枠線を強化（≥3:1）、100% ドックでも選択ピルが読める、26 dp つまみに 13 dp オフセット、BACKGROUND の 3 ボタンをひとつのグループへ、LANGUAGE の自動セルを全幅に、フッターとドックの余白 58 dp。バッテリー：ドック背景ブラーはスナップショットをキャッシュし dirty なときだけ再描画（ページが実際に描画/アニメーション/変化したときのみ）、1 秒の再接続カウントダウンは画面が表示中で実際に再接続待ちのときだけ動作します。元の署名キー・権限 5 つ・フック 0 のまま。
- **緊急修正: 100% で本当にクリアなガラス · ドック/カード透明度の分離 · ライトモードのコントラスト (v1.2.1)** — 7 重のアンビエントシャドウとコンタクトシャドウを clipOutPath でガラスの外側だけに描くよう修正しました（v1.2 ではガラス内側にも描かれ、100% なのに不透明な灰色の板に見えていました）。100% ではカード/ドックの塗り alpha、上部シーン、下部バウンス、ドック背後のブラーがすべて 0 になり、くっきりした枠線・内側リムと柔らかな外側の影だけが残ります。設定 → LIQUID GLASS は独立した 2 本の 0〜100% スライダー — **下部バー（ドック）**（カプセル + 選択ピル + ブラー、既定 50%）と **カード**（既定 20%、ダイアログは上限 50%）— に分かれ、それぞれ自分の表面だけを即時再描画・保存します。未選択の選択セル（テーマ ダーク/ライト/自動、言語、アイコン）はライトモードでも塗りと枠線が見え、スライダーは独自の丸いアクセントつまみ + 8 dp の丸いトラック、右上の % バッジと 0%/100% の注記は 360 dp や横向きでも切れません。ガラスの後ろには淡い空色・ラベンダーのアンビエント背景を敷きました。旧 glass_pct はドックにだけ移行し、カードは読みやすい既定値のままです。元の署名キー・権限 5 つ・フック 0 のまま。
- **バックグラウンド設定ショートカット · 起動時アップデートポップアップの ON/OFF · 0〜100% Liquid Glass（v1.2）** — ホームに BACKGROUND カードを追加し、ColorOS のバッテリー最適化除外リスト（`IGNORE_BATTERY_OPTIMIZATION_SETTINGS`、権限追加なし）、ColorOS/OxygenOS の自動起動・バックグラウンド動作管理（既知の OPlus コンポーネントを順に試し、失敗はすべて捕捉してアプリ情報＋トーストにフォールバック）、アプリ情報を直接開けます。`PowerManager` でバッテリー最適化状態を正直に表示し、権限は 5 つのままです。設定 → アプリの更新に **起動時のアップデート通知ポップアップ** スイッチ（既定 ON）を追加：ON は起動時に静かに確認し新版本があればすぐポップアップ（2 分の重複防止クールダウン、失敗は 15 分後に再試行、同じ版の [あとで] は 24 時間スヌーズ、オフライン/403 は静かにスキップ）。OFF は手動の [アップデートを確認] のみ。設定に **LIQUID GLASS** カードと 0〜100% 透明度スライダーを追加（% をリアルタイム表示、ドラッグ中に即再描画・自動保存、旧プリセットを移行）。ガラスはアンビエント＋コンタクトシャドウ、3 段グラデーションの色味、多段の上部シーン、控えめな下部バウンス、1 dp グラデーションのスペキュラーボーダーと内側の細いリムに刷新し、カード・ボタン・ドック・フッターの余白も拡大。元の署名キー・権限 5 つ・フック 0 のままです。
- **狭いウィンドウ（360–480 dp）の 6 言語レイアウト（v1.1.8）** — マルチウィンドウ／分割画面では、5 列のアイコンセル（360 dp で約 54 dp、タイ語 "ไทเทเนียม" は 96 dp）、3 列の言語グリッド（選択中の "English"/"Русский" が 53 dp で省略）、STATUS の状態 pill（タイ語 "กำลังเชื่อมต่อใหม่" 約 192 dp がラベルを約 58 dp に圧迫）、Liquid Glass ダイアログのボタン（半幅 92 dp、ロシア語 "Открыть настройки" は 154 dp）、タイ語の自動セルが切れたり潰れたりしていました。`NarrowLayout` により、620 dp 未満はアイコン 3 列（3+2、空のスペーサー付き、ラベルは最大 2 行）、410 dp 未満は言語 2 列、600 dp 未満は STATUS の pill をラベルの下へ（最大 2 行）、ダイアログのボタンを全幅の縦並び（署名不一致ダイアログは常に縦並び）にし、タブラベルに省略記号の保険を付けました（現状はすべて収まります）。元の署名キー・権限 5 個・フック 0 は変更なしです。
- **メインスレッド配信直前までの引き継ぎ・確認／ダウンロードのキュー分離（v1.1.7）** — `SingleFlight` が結果をメインスレッドで受け取るまでスロットを引き継ぎ可能に保つため、バックグラウンド処理の完了直後に画面が再生成されても新しい画面がコールバックを引き継げます。更新確認（`CHECK_NET`）とダウンロード（`NET`）は別々の単一スレッドキューになり、確認がダウンロードの後で待たされることはなくなりました。
- **残った保留 APK 設定の整理・確認中の再生成引き継ぎ・インストール画面の直接起動（v1.1.6）** — キャッシュの APK ファイルが消えた（OS が `cache/updates` を整理・削除）場合や保存名が安全でない場合、`UpdateCenter.pendingApk()` は空文字を返すだけで `pending_apk`/`pending_sha` を残していました。`AppUpdater.pendingState()` が NONE/USE/CLEAR を判定し、CLEAR のとき両方のキーを削除します。手動の更新確認（または確認→インストール）中に画面が再生成されると busy 行・ガード・結果が失われていましたが、`UpdateCenter.adoptCheck()` と `MainActivity.handleAdoptedCheckResult()` で新しい画面が状態と結果（ダイアログ/エラー）を引き継ぎます（静かな自動確認 `checkQuiet` は引き継ぎません）。`storeVerifiedApk()` は RuntimeException/Error でも `.part` を削除し、`downloadAndVerify()` はバックグラウンド処理全体を 1 つの try で包み deliver() を一度だけ呼ぶので `downloadInFlight` が残り続けません。`launchInstall()` は `Intent.resolveActivity()`（Android 11+ のパッケージ可視性でフィルタされ、開けるインストール画面を拒否しうる）のゲートをやめ、直接 startActivity して `ActivityNotFoundException` を処理します。WatcherService の全行監査で変更点はありませんでした。
- **更新ダウンロード中の再生成引き継ぎ・通知オフ時の正直な表示・projection の整理（v1.1.5）** — 更新のダウンロード中に画面が再生成された場合（システムによる再生成、バックグラウンドの「アクティビティを保持しない」）、新しい画面が `UpdateCenter.adoptDownload` で完了コールバックを引き継ぎ、検証済みの待機 APK とインストール画面にすぐ進みます（手動更新を待ちません）。テーマボタンは更新の確認・ダウンロード中は画面を再生成しません。通知がオフ（Android 13+ で POST_NOTIFICATIONS を拒否、またはアプリの通知スイッチがオフ）のとき、実行中の監視は「実行中」のままですが、TRIGGERS と STATUS は状態通知と [停止] ボタンが表示されないことを伝え、アプリ内ボタンを案内します。`UpdateProvider.query()` は null・空白の列名を除き、`_data` などの未知の列は null 値で返すため、列名が null の MatrixCursor を作りません。
- **重複する電源キーログの末尾・凍結監視の正直な表示・更新 APK の原子的保存（v1.1.4）** — `LogLineMatcher.Gate` は鮮度検査を通ったすべての `POWER` 行（デバウンスで拒否される重複 `onLongPress` を含む）で 1 秒の末尾時刻を更新します（`OPD2515_CST` と同じ規則）。重複行の Breeno 末尾が初回から 1 秒を超えて HOME（かこって検索）を誤発火することがなくなりました。`padcts.sh status` / `watch-status` は停止（`T`）・ゾンビ（`Z`）・cgroup 凍結（`do_freezer_trap`、`cgroup.events frozen 1`）の監視を `watcher=stopped` と報告します（`watchAliveScript` と同一）。`watch-stop` は凍結した監視も整理します。検証済みの更新 APK は `.part` に書いて fsync・原子 rename した後にだけ古い `PadCTS-*.apk` と `*.part` を消すため、書き込みに失敗しても以前の待機 APK を失いません。GUIDE FAQ 9 に ColorOS のアプリクイックフリーズ（`com.oplus.athena`）のヒントを 6 言語で追加しました。
- **インストールボタン・再接続カウントダウン・watchAlive 強化（v1.1.3）** — 新しい版が既に分かっているときは UPDATE カードに [アップデートをインストール（v…）] ボタンを常に表示します（ポップアップで[あとで]を押しても [アップデートを確認] → ダイアログ → [更新する] の遠回りが不要。PadFont v1.1.1+ と同等）。押すと最新リリースを再確認してそのままダウンロード・SHA-256 検証・インストール画面へ進みます。再接続中の表示は残り秒数が 1 秒ごとに減るようになり（従来は 60 秒のバックオフ中ずっと「約 60 秒」のまま）、画面オフで再確認を延ばしたときも新しい期限を通知します。root 生存確認は `/proc/<pid>/stat` の最後の `)` の後から状態文字を読むようにし（旧 `cut -f3` はプロセス名に空白や括弧があるとずれました）、cgroup で凍結されたプロセス（`wchan do_freezer_trap` または `cgroup.events frozen 1`）もストールとして扱います。署名確認は鍵ローテーションの lineage（インストール済みの署名が APK の履歴に含まれる）を受け入れます。
- **アップデートのフォールバック + 沈黙ストール監視（v1.1.2）** — GitHub API が 403（レート制限）のときは `github.com/.../releases/latest` の 302 タグにフォールバックして資産 URL を組み立てます。API `digest` と `.sha256` が両方あれば一致したときだけインストールし、署名比較は鍵ローテーション対応の `getSigningCertificateHistory()` を使います。インストール画面は `ClipData` と「不明なアプリ」設定の往復状態保存を追加し、更新後の古い「新バージョン」表示はすぐに整理します。監視では `-T 1` が巻き戻す古い行をセッション証明として数えず（5 秒以内の新しい行だけ）、画面オンで 45 秒以上沈黙したら root 生存確認（`watch.pid` 生存・cmdline が logcat・`/proc` 状態が T/Z でない）で凍結・ゾンビを検出して再接続します（`watch_reason_stalled`）。ウォームヘルパーの起動失敗は 60 秒後にのみ再試行します。
バージョン: **v1.2.4** (v1.2.4: stopped/frozen watcher really killed by SIGKILL · v1.2.3: slider track painted at its 8 dp design thickness · v1.2.2: pop-ups excluded from sliders · neutral white/dark background · UI detail audit · idle battery fixes · v1.2.1（v1.2.1: 100% で本当にクリアなガラス · ドック/カード透明度の分離 · ライトモードのコントラスト · アンビエント背景 · v1.1.5 · v1.1.4 · v1.1.3 · v1.1.2 · v1.1.1 · v1.1 · v1.0.0 · v0.3.x と同じ元の署名キー · OPD2515 · ColorOS 17 実機検証済み · Liquid Glass UI + 3 タブ · アプリ内アップデート（ポップアップ・403 フォールバック・SHA-256 照合・署名確認・インストール・原子的保存）· 自動テーマ · アプリ内アイコン · 沈黙ストール監視（cgroup 凍結を含む）· リアルタイム再接続カウントダウン · 重複電源末尾の修正 · 凍結監視の正直な表示）

---

## Ember・OPD2515_CST との違い

| | **PadCTS（このアプリ）** | Ember（+ Zygisk Next · Vector） | OPD2515_CST（非 root） |
|---|---|---|---|
| 一時 root が必要 | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ 不要 |
| system_server / ランチャーフック | **❌ なし（フック 0）** | ✅ Zygisk Next · Vector · Ember ランチャーフック | ❌ なし（ワイヤレスデバッグ + アクセシビリティ） |
| 下部バー長押し | Breeno ログ検知（Breeno 無効化が必要） | ランチャーフックで直接横取り | アクセシビリティサービス |
| 電源ボタン長押し | 電源ログ検知 | ランチャーフック | アクセシビリティサービス |
| クラッシュの危険 | 低い（`su` 専用、フック 0） | このタブレットで `system_server DeadObjectException` のソフトリブートクラッシュを発生 | 低い |
| CTS / Gemini の呼び出し | `su` → `showSessionFromSession` 直接呼び出し + 常駐ウォームアップヘルパー | フック + Vector | ワイヤレスデバッグ + アクセシビリティ |
| 必要な権限 | 5 つ（監視 3 + 更新用 `INTERNET`·`REQUEST_INSTALL_PACKAGES`）· フック 0 | 多数 + モジュール | アクセシビリティ、通知ほか |

> Ember は Zygisk Next · Vector · Ember ランチャーフックを `system_server` とランチャーに入れて下部バー長押しを横取りしますが、このタブレットではその方式が `system_server DeadObjectException (oplus.fg)` のソフトリブートクラッシュを起こしました。**PadCTS はその系統のコードをすべて外し、`su`（KernelSU）と安全な Breeno・電源ボタンのログ検知だけで CTS と Gemini を直接呼び出します。** そのためランチャーフックのクラッシュの心配がずっと少なくなります。
>
> **Zygisk Next · Vector · Ember フックは一切不要です。** ディシィ原典ガイドの該当ステップは PadCTS では飛ばします。

---

## 準備物（公式リンク）

| 準備物 | 必須 | ダウンロード / リンク | メモ |
|---|---|---|---|
| Google アプリ | ✅ | [Play ストア](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | インストールしてログイン。CTS・Gemini はこのアプリを通して呼び出されます。 |
| Shizuku | ✅ | [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play ストア](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Shark-en が root を取るときに必要です。 |
| KernelSU | ✅ | [v3.3.1 固定](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **v3.3.2 以上へ更新しない**（カーネル LKM の不一致でソフトリブートが効かなくなることがある） |
| Shark-en（一時 root） | ✅ | [v2.6.1 固定](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | ディシィ原典の確認バージョン **v2.6.1（固定）** — v2.6.10 はタブレットのインストールで止まります |
| PadCTS | ✅ | [最新リリース](https://github.com/WaraGe/PadCTS/releases/latest) | このアプリ |
| PadFont（相棒アプリ） | 任意 | [最新](https://github.com/WaraGe/PadFont/releases/latest) | フォント変更が必要なとき |
| OPD2515_CST | 任意 | [GitHub](https://github.com/JngVedere/OPD2515_CST) | root なしの代替案 |
| 参考記事 | — | [ディシィ原典ガイド](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB | PC での作業時 | [Google 公式 platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | ワンクリックスクリプトが自動で取得します。 |

---

## 実機で確認した必須ヒント（OPD2515 · ColorOS 17）

> OPD2515 · ColorOS 17 の実機で、**電源ボタン長押し（Gemini）**と**下部バー長押し（かこって検索）**の両方が成功することを確認しました。

1. **Breeno（`com.heytap.speechassist`）が「なし（削除済み）」のときの復旧** — Breeno が削除されて下部バー検知が動かない場合、PC で次の 2 つのコマンドを順に実行します。まず内蔵アプリを復元し、削除せず無効化だけにします。

   ```sh
   adb shell cmd package install-existing com.heytap.speechassist
   adb shell pm disable-user --user 0 com.heytap.speechassist
   ```

2. **下部バーが無反応ならジェスチャーガイドバー設定を ON** — タブレットの **設定 → システムナビゲーション → ジェスチャー → 「ジェスチャーガイドバーを長押しして Breeno を有効化」**。オフだと Breeno が無効（`disabled-user`）でもログが出力されません。

---

## 1分セットアップ：PC ワンクリック ADB（Windows）

タブレットを **USB で PC につなぎ**、**USB デバッグ**をオンにして、下のどちらか 1 行を実行してください。

**PowerShell 5.1+（推奨）**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**Windows コマンド プロンプト (CMD)**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

スクリプトが行うこと:

1. `adb` がなければ Google 公式の `platform-tools-latest-windows.zip` を `%LOCALAPPDATA%\PadTools\platform-tools` にダウンロード・展開します。
2. `adb devices` で端末の接続を待ち、`unauthorized` ならタブレットの [USB デバッグを許可] ポップアップを案内します。
3. **Google アプリ**（`com.google.android.googlequicksearchbox`）を確認し、なければタブレットで Play ストア（`market://details?id=…`）を自動で開いてインストールを待ちます。
4. GitHub REST API で **KernelSU v3.3.1**（タグ固定）· **Shizuku 最新** · **Shark-en v2.6.1**（タグ固定）· **PadCTS 最新**（プレリリース含む `/releases?per_page=10`）の APK を取得し `adb install -r` でインストールします。インストール直前に、タブレット画面に ColorOS のセキュリティ警告やスライド認証が出たら画面でそのまま通すよう 1 行案内します。`-InstallPadFont` で PadFont もインストールします。
5. **任意の ADB 設定**（Y/N 確認後）: Google アシスタントの役割（`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`）+ 画面読み取り（`assist_structure_enabled`、`assist_screenshot_enabled`、`READ_SCREEN_CONTEXT`）、**Breeno 無効化**（`pm disable-user --user 0 com.heytap.speechassist` — アンインストールはせず、希望時のみ）、PadCTS の**通知権限**（`POST_NOTIFICATIONS`）と**バッテリー許可リスト**（`deviceidle whitelist`）。ColorOS のシステム全体の最適化（`safecenter_system_optimization`）は変更しません。
6. 最後に **PASS / FAIL / SKIP / UNKNOWN のサマリー表**を表示します：`ADB · 端末接続 · Google アプリ · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google アシスタントの役割 · Breeno 無効化 · 通知 / バッテリー`。
7. 一時フォルダーを整理し、**タブレットで自分で押す 4 ステップ**を案内します。

**出力言語**: PC の表示言語（`(Get-UICulture).TwoLetterISOLanguageName`）を自動判定して **한국어 · English · 中文 · 日本語 · Русский · ไทย** で案内します（それ以外は English）。固定するには：

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ja
```

**オプション**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant`（最初の質問を飛ばして任意設定へ）· `-SkipConfigure` · `-Yes` · `-DryRun`（ダウンロード・インストールせず計画だけ表示）

> ⚠️ **Android のセキュリティ上、USB デバッグ許可のポップアップ、Shizuku の開始、Shark-en [One-click root]、KernelSU スーパーユーザー許可は必ずタブレットで自分で押す必要があります。** スクリプトはアプリのインストールと確認済みの安全な ADB 設定までだけを自動化します。
> 署名の衝突（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）が出たら、既存アプリをアンインストール（`adb uninstall <パッケージ>`）してから再実行してください。そのアプリのデータは消えます。

### 簡単な Unix（macOS/Linux）スクリプト

`tools/setup-unix.sh`（curl・unzip・python3 が必要）で同じ流れをターミナルから実行できます：`bash tools/setup-unix.sh --lang ja`。

---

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
一時 root なので完全再起動すると root が解除されます。アプリと設定は残るので、Shark-en で一時 root をやり直し KernelSU で PadCTS を許可すればすぐ使えます。設定を変えるときは通常再起動ではなく**ソフトリブート（Soft Reboot）**を使ってください。

---

## よくある質問・注意事項

- **KernelSU を v3.3.2 以上に更新しないでください。** v3.3.1 を維持してください。
- **Breeno が無効なのは正常です。** 削除せず無効化だけに。Breeno が「なし（削除済み）」なら上のコマンドで復元してから無効化します。
- **下部バーが無反応なら** **設定 → システムナビゲーション → ジェスチャー → 「ジェスチャーガイドバーを長押しして Breeno を有効化」** が ON か確認してください。
- **完全再起動すると root と監視がオフになります。** Shark-en で再度 root して監視をオンに戻します。
- **最近のアプリから隠す** — 設定タブの RECENTS カードで切り替えます。
- **アップデートのインストールが止まったら** UPDATE カードの `[設定を開く]` から「不明なアプリのインストール」を許可してください。SHA-256 が不一致だと中止し、ファイルは残しません。
- **root なしで使いたい場合** [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。
- **他の監視アプリ（OpdCTS など）** と同時にオンにすると二重実行になります。1 つだけにしてください。
- **監視・タイル実行は画面がオンでロック解除されているときだけ動きます。**
- **バックグラウンドで監視が止まる場合** バッテリー最適化・自動起動を確認してください。 それでもよく止まる場合は 設定 → バッテリー で PadCTS の**アプリクイックフリーズ（App Quick Freeze）**をオフにしてください。ColorOS が `com.oplus.athena` でアプリを凍結している端末では `adb shell pm disable-user --user 0 com.oplus.athena` で無効にできます（RAM 拡張と最近のアプリの一括終了は使えなくなります。戻すには `adb shell pm enable com.oplus.athena`）。

---

## 権限・セキュリティ

- 要求する権限はちょうど **5 つ**：任意の Breeno ログ監視用 3 つ（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ アプリ内アップデート用 2 つ（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。
- **`INTERNET` はアプリの更新確認・ダウンロードだけに使います。** GUIDE のリンクは従来どおり `Intent.ACTION_VIEW` で外部ブラウザを開きます。ダウンロードは GitHub 最新リリース JSON と APK・SHA-256 ファイルだけです。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・外部ストレージ・アクセシビリティ権限はありません。
- **更新ファイルは SHA-256 を検証してから**アプリ専用の `cache/updates/` へ保存し、非公開 `UpdateProvider`（exported=false）が `cache/updates/PadCTS-*.apk` のみ読み取り専用で提供します。未許可なら 設定 → 不明なアプリのインストール へ案内し、許可後に `ACTION_VIEW` で開きます。
- **`su` 専用 · フック 0。** root は `su -c` コマンド実行だけに使います。
- ログ本文は保存も外部送信もせず、構造化されたイベント種別だけを扱います。

---

## PadFont と一緒に使う

このアプリは [PadFont](https://github.com/WaraGe/PadFont/releases/latest) と対になります。フォントは PadFont、かこって検索・Gemini は PadCTS と、同じ `su`（KernelSU v3.3.1）の上で役割を分けます。ワンクリックスクリプトに `-InstallPadFont` を付けると PadFont も入ります。

---

## 正直な限界

> **Vector フックなしでは OS が下部ジェスチャーバー長押しと電源ボタンの横取りを止めているため、PadCTS はクイック設定タイル・ワンタップ・Breeno ログ監視で安全に代替します。**

- 本物のフック横取りは Vector/Zygisk が `system_server` / `com.android.launcher` で動く必要があります。PadCTS はその方式を使いません。
- 代わりに (1) クイック設定タイル、(2) アプリ内ワンタップテスト、(3) `su` ログ監視の 3 つの安全な経路を提供します。
- ✅ **OPD2515 · ColorOS 17 の実機で検証済み** — 電源ボタン長押し（Gemini）と下部バー長押し（かこって検索）の両方が成功しました。直接呼び出し（`showSessionFromSession`）とログパターンは [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) の観察に基づきます。
- 実機で確認した必須ヒント 2 つは上のセクションとアプリ内 GUIDE にまとめています。

---

## 画面構成

下部の**フローティング Liquid Glass カプセルナビゲーションバー**で 3 タブを切り替えます（選択インジケーター 200ms スライド）。各タブの ScrollView 下部はバーの高さ分のパディングを確保します。

| タブ | カード | 内容 |
|---|---|---|
| ホーム | Header | `PadCTS` · ダーク/ライトテーマ切替 · 状態更新 |
| ホーム | STATUS · 現在の状態 | `N/7 準備完了` バッジ · タップで再確認 + コールアウト + 直し方 · 9 項目 |
| ホーム | TRIGGERS · ワンタップ実行 | かこって検索テスト · Gemini テスト（**ms・経路コールアウト**）· クイック設定タイル案内 · **Breeno ログ監視オン/オフ** |
| ホーム | SETUP · ワンクリック設定と純正復元 | Google をアシスタントに設定 · 画面読み取りオン/オフ · Google アプリ有効化 · **Breeno 無効化/再有効化** · 純正に復元 |
| 設定 | THEME · テーマ | ダーク / ライト（即時反映） |
| 設定 | LANGUAGE · 言語 | 自動（端末の言語）· 한국어 · English · 中文 · 日本語 · Русский · ไทย |
| 設定 | ICON · アプリアイコン | 5 種のプレビュー（アンバー・インディゴ・オーロラ・チタン・バイオレット） |
| 設定 | RECENTS · 最近のアプリから隠す | 最近のアプリから隠すトグル（既定オフ） |
| 設定 | UPDATE · アプリの更新 | `[アップデートを確認]` · 1 日 1 回の自動確認 · 最後の確認時刻 · 新バージョンのポップアップ（`[あとで]`/`[更新する]`）· SHA-256 検証 · インストール画面を開く |
| ガイド | GUIDE | 初心者向け詳しい説明書 · **実機で確認した必須ヒント 2 つ** · 10 個のリンク · 6 ステップ · FAQ 8 項目 · PC（ADB）PowerShell/CMD コマンド + コピー · 正直な限界 |

---

## 仕組み

```
/data/adb/padcts/                    ← PadCTS 専用
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status（APK assets から展開）
  trigger-helper.dex                 ← su + app_process で動く直接呼び出しヘルパー（ワンショット + 常駐デーモンプロトコル）
  backup.env                         ← 初回変更前の元の値（0600）
  watch.pid                          ← ログ監視プロセス PID
  warm.pid                           ← 常駐ウォームアップヘルパー PID（cmdline 検証後にのみ信頼・終了）
```

- **ファストパス（v0.1.12）**: 監視がオンの間、常駐ヘルパーが `IVoiceInteractionManagerService` バインダーをキャッシュ済み。パイプに 1 行（`gemini`/`cts`）書くだけで `showSessionFromSession` を即呼び出しします。ヘルパーが無い・無応答なら 1 回再起動して再試行し、ワンショットの `padcts.sh trigger` → `am start` にフォールバックします。
- 直接呼び出しの `flags=7`・`omni.entry_point=1` とハンドオフ/音声検索/グローバル検索インテントは `JngVedere/OPD2515_CST` の OPD2515 観察に基づきます。Lens / Search Live ディープリンクはこの ROM で勝手に閉じるため対象外です。
- **バックアップ・純正復元**: 初回変更前に元の値を `backup.env`（0600、`.tmp` → `mv -f` で原子的に置換）へ保存。`[純正に復元]` は再読み取りして全値が一致したときだけ `backup.env` を削除し、一部しか戻らなければバックアップを残して再試行できます。

---

## ビルドとテスト

Android SDK（`platforms;android-35`、`build-tools;35.0.0`）と JDK 17 だけで十分です。Gradle 依存はありません。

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

エミュレーター UI スモークテスト（`ci/emulator-smoke.sh`）は API 34 で実行し、ホーム・設定・ガイドのタブを移動しながらカード文言を **韓国語|英語** のペアで確認します。

---

## 変更点（v1.1.1）

- **JngVedere/OPD2515_CST と比較してブリッジを改修** — 5 回で諦める上限を撤去し、WatchPolicy が 1 秒→2 秒→4 秒→8 秒→16 秒→30 秒→60 秒のバックオフで無限に再接続（正常セッション後はリセット）。画面オフ・ロック中は `su` を起動せず 60 秒ごとの再確認＋点灯/ロック解除で即再起動。ウォッチドッグが読み取りスレッドと常駐ヘルパーを確認。通知・TRIGGERS・STATUS にオフ/開始中/実行中/再接続中を正直に表示。再起動後に root が戻れば保存した監視を再開。
- **アプリ内アップデート修正** — インストール前に署名証明書を比較して署名キー不一致を平易に案内（アプリ情報→アンインストール）、[あとで] を 24 時間スヌーズに、失敗した確認は 15 分後に再試行、古い待機 APK を整理、GitHub API バージョンヘッダー。
- **アプリ内アイコンと自動（システム）テーマ** — 上部ロゴが選択アイコンに追従。テーマはダーク / ライト / 自動（システム）の 6 言語対応。システムのダークモード切替で再生成なしに画面・ステータスバー・ドック・ガラスの色が更新されます。
- ファイル: `PadCTS-1.1.1.apk` + `PadCTS-1.1.1.apk.sha256` · versionName `1.1.1` · versionCode `32`。

## 変更点（v1.1）

- **署名キーを復元** — v1.1 は v1.0.0 · v0.3.x の元の PadCTS リリースキー（証明書 SHA-256 `baebebd3…66fdff`、CN=PadCTS Release）で再ビルド・署名しました。v1.0.0 のユーザーは上書き更新（アプリ内アップデートまたは `adb install -r`）できます。新しいキーで配布された v1.0（2026-12-25 01:05 KST）のインストール者はアプリを一度削除してから v1.1 をインストールしてください（アプリ内データは消去されます）。
- **v1.0 の改善を含む** — Breeno ログ監視が予期せず切れたら最大 5 回自動再試行（1 秒→16 秒）、画面点灯で待機中の再試行を前倒し。監視サービスは `START_STICKY` と起動回数（`watch_boot`）で復旧し、アプリを開き直すとオンにしていた監視を自動再開。下部ドックの背景ブラー（API 31+ `RenderEffect`）とスクロール自動非表示、ダーク/ライト配色の整理。
- ファイル: `PadCTS-1.1.apk` + `PadCTS-1.1.apk.sha256` · versionName `1.1` · versionCode `31`。

## 変更点（v1.0.0）

- **🎉 PadCTS v1.0.0 正式リリース** — OPD2515 · ColorOS 17 の実機で電源ボタン長押し（Gemini）・下部バー長押し（かこって検索）の両方が成功しました。
- **Liquid Glass UI + 3 タブ** — 下部フローティングカプセルナビゲーション（**ホーム · 設定 · ガイド**）、200ms スライド選択インジケーター、シーン・1dp スペキュラーグラデーション枠・柔らかい外側シャドウ（`LiquidGlassDrawable.java`、`onDraw` 割り当てゼロ、API 28~35 安全フォールバック）。カードと更新ポップアップにも同じガラス表面を使い、既存の動作は 100% 維持しています。
- **アプリ内アップデート** — GitHub 最新リリースを 1 日 1 回静かに確認 → 新バージョンの Liquid Glass ポップアップ（`[あとで]`/`[更新する]`）→ APK + SHA-256（API `digest` または `.sha256`）検証 → 非公開 `UpdateProvider` → インストール画面（`ACTION_VIEW`）。
- **権限を 5 つに正直に更新** — 監視 3（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ 更新 2（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）· `READ_LOGS` なし · `WRITE_SECURE_SETTINGS` なし · 外部ストレージなし · フック 0。
- **実機で確認した必須ヒント 2 つ** — Breeno 復旧コマンド（`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`）と **設定 → システムナビゲーション → ジェスチャー → 「ジェスチャーガイドバーを長押しして Breeno を有効化」ON**。
- **ドキュメント整理** — 長かった過去の変更点（`v0.1.0` ~ `v0.3.3`）は [`CHANGELOG.md`](../CHANGELOG.md) に分離しました。
- ファイル: `PadCTS-1.0.0.apk` + `PadCTS-1.0.0.apk.sha256` · versionName `1.0.0` · versionCode `29`。

## ライセンス

GPL-3.0-only。第三者の通知は [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照してください。
UI デザインは [`wolfdate25/ember`](https://github.com/wolfdate25/ember) を参考にし、トリガー/ログの事実は [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) に基づきます（同リポジトリの `scripts/adb_setup.ps1` が任意 ADB 設定とサマリー表の着想元です）。
