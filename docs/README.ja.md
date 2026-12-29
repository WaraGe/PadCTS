<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadCTS アイコン" style="border-radius:24px;">
</p>

**v1.3.3** · **呼び出しが実行されなかった失敗（クールダウン/ロック/画面オフ）後の再比較 + 2 回とも `no_focus` のときの試行回数 + AppUpdater の 2048 字 URL 上限・実 GitHub 302 `Location`・厳密なアセットホスト + タブバーのドラッグ開始二重ハプティクス修正 + 透明度ドラフト整理 + 監査修正 3 件** — 呼び出しが実行されなかった失敗（`cooldown`/`lock`/`screen_off`）のときだけ同じ練習内で **[もう一度比較]** を表示し、0.7 秒・1.4 秒の両プローブが `no_focus` なら試行回数（10 番目のフィールド `probeNoFocus`）を表示します。`AppUpdater` はすべての URL 検証に `DOWNLOAD_URL_MAX = 2048` を使い、実際の GitHub リリース 302 `Location`（約 941 字の署名クエリ）をライブ検証で通過させ、ダウンロードホストは `objects.githubusercontent.com`・`release-assets.githubusercontent.com` の完全一致のみ許可します。クリスタルガラスのタブバーはドラッグを開始する最初の MOVE で境界ティックを省略し（グラブ時の `CLOCK_TICK` と重ならない）、無限大座標も fail-closed で扱います。透明度 % のドラフトは空白を先に trim して 4 字で切り、`-0`/`-000` を拒否し、復元で適用コールバックを呼びません。監査修正として事前拒否の失敗が 2.5 秒クールダウンを始める問題、`Lang.format` の再置換、リリース確認例外時の失敗時刻記録を直しました。詳細: [CHANGELOG.md](../CHANGELOG.md)・[v1.3.3 リリースノート](releases/v1.3.3.md)。v1.3.2 の画面表示判定（`mCurrentFocus` 優先）・比較失敗理由コード（`cmp_fail_*`）・長いリリースノートの折りたたみ/展開・署名キー指紋（`baebebd3…66fdff`）、v1.3.1 のタブバー境界ハプティクス修正・比較の案内・ドラフト保持、v1.3.0 の判定トレーニング→実際の呼び出し比較・数値ドラフト保持もそのままです。v1.2.6 の全体半透明クリスタルガラス製タブバーと v1.2.5 の UI/UX 改版・段階的診断もそのままです。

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
