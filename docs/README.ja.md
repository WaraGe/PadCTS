# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS アイコン" style="border-radius:24px;">

OPPO Pad Mini（OPD2515 · ColorOS 17）で**一時 root（`su`）だけでかこって検索と Gemini を起動する**軽量 Android アプリです。

- **Xposed・Vector・Zygisk・ランチャーフックなし** — `system_server` に入るフック（Vector/Zygisk）はこのタブレットで `oplus.fg` `DeadObjectException` のソフトリブートクラッシュを起こしました。PadCTS はその系統のコードを完全に排除しています。
- **最小権限** — `INTERNET`・`READ_LOGS`・`WRITE_SECURE_SETTINGS`・アクセシビリティ権限はありません。任意の Breeno ログ監視用に 3 つのみ：`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`。root は `su -c` コマンド実行だけに使います。
- **クイック設定タイル 2種** — `かこって検索 (CTS)` と `Gemini`。押すと通知パネルが閉じてから起動します。
- **ワンクリック設定と純正復元** — Google をデフォルトのアシスタントに設定、画面読み取り（Assistant can see the screen）のオン/オフ、Breeno の無効化/再有効化、HeyTap アプリストアの読み取り専用チェック。変更前に `/data/adb/padcts/backup.env` へバックアップします。
- **任意の Breeno ログ監視（既定オフ）** — `su` で `logcat -b system` を読み、下部バー長押し（Breeno 無効時）と電源ボタン長押しを検知して CTS / Gemini を起動します。監視中は**常駐ウォームアップヘルパー**が `IVoiceInteractionManagerService` を先にバインドします。
- **最近のアプリから隠すトグル（既定オフ）** — この画面のタスクだけを最近のアプリから隠します。root もフックも不要。
- **アプリアイコン 5種（v0.2.1）** — アンバー・インディゴ・オーロラ・チタン・バイオレットを `<activity-alias>` と `DONT_KILL_APP` で切り替え。
- **6言語対応（v0.2.2）** — 한국어 · English · 中文 · 日本語 · Русский · ไทย。端末の言語に自動で従い（`zh-CN`/`zh-TW` → 中国語）、その他は English にフォールバック。
- **インタラクティブ STATUS チェックリスト（v0.2）** — `N/7 準備完了` バッジ、タップできる 9 行、結果コールアウトと直し方。
- **アプリ内の詳しい初心者ガイド + ワンクリック ADB スクリプト（v0.2.9）** — GUIDE カードに概要、Ember との違い、10 個のショートカットボタン、6 ステップの初心者ガイド、FAQ、PC（ADB）PowerShell/CMD ワンクリックコマンドとコピーボタンを追加。`tools/setup-windows.ps1` は ADB（なければ）と必要な APK をインストールし、Google アプリを確認し、確認のうえ任意の安全な ADB 設定を適用し、PASS/FAIL/SKIP/UNKNOWN の結果表を表示します。

バージョン: **v0.3.2**（実機検証前のプレリリース · セットアップスクリプトに PowerShell の文字列区切りとして扱われる曲がり引用符が 0 個であることを確認する静的チェックを追加）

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
| 必要な権限 | 3 つ（通知 / フォアグラウンドサービス）· `INTERNET` なし | 多数 + モジュール | アクセシビリティ、通知ほか |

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

- **KernelSU を v3.3.2 以上に更新しないでください。** カーネル LKM のバージョンが合わずソフトリブートが効かなくなることがあるため、v3.3.1 のままがおすすめです。
- **Breeno が無効になるのは正常です。** 下部バー長押しの検知ログを残すには Breeno を無効にする必要があります。削除せず無効にするだけにしてください。
- **完全再起動すると root もログ監視もオフになります。** Shark-en で一時 root をやり直し、PadCTS を開いて Breeno ログ監視を再度オンにします。
- **最近のアプリから隠す** — RECENTS カードのトグルをオンにします。この画面のタスクだけに適用され、タイルはそのまま動きます。
- **root なしで使いたい場合** — 非 root の代替 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。
- **他の監視アプリ（OpdCTS など）と同時にオンにすると** 同じ動作が二重に実行されることがあります。監視アプリは 1 つだけにしてください。
- **監視とタイルは画面がオンでロック解除された状態でのみ動作します。**
- **バックグラウンドで監視が止まる場合** は、タブレットで PadCTS のバッテリー最適化・自動起動を確認してください。ワンクリックスクリプトは ColorOS のシステム全体の最適化設定を変更しません。

---

## 権限・セキュリティ

- 要求する権限は **3 つだけ**: `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`。
- **`INTERNET` 権限なし。** GUIDE のリンクやダウンロードボタンは `Intent.ACTION_VIEW` で外部ブラウザを開くだけで、アプリ自身は何もダウンロードしません。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・アクセシビリティ権限もありません。
- **`su` 専用・フック 0。** Xposed・Vector・Zygisk・ランチャーフックは一切使いません。root は `su -c` コマンド実行だけに使います。
- ログの内容は保存も外部送信もせず、構造化されたイベント種別だけを扱います。

---

## PadFont と一緒に使う

このアプリは [PadFont](https://github.com/WaraGe/PadFont/releases/latest) と対になります。フォントは PadFont、かこって検索・Gemini は PadCTS と、同じ `su`（KernelSU v3.3.1）の上で役割を分けます。ワンクリックスクリプトに `-InstallPadFont` を付けると PadFont も入ります。

---

## 正直な限界

> **Vector フックなしでは下部ジェスチャーバー長押し・電源ボタンのハードウェア横取りは OS が塞いでいるため、クイック設定タイル・ワンタップ・Breeno ログ監視で安全に代替します。**

- 本当の「ジェスチャーバー長押し」「電源ボタンのハードウェア横取り」フックは Vector/Zygisk が `system_server` / `com.android.launcher` の中で動く必要があります。PadCTS はその方式を使いません。
- 代わりに (1) クイック設定タイル、(2) アプリ内ワンタップテスト、(3) `su` ログ監視（Breeno 無効時に残るシステムログパターン）の 3 つの安全な経路を提供します。
- 🔴 **実機（OPD2515 · ColorOS 17）検証前のビルドです。** 直接呼び出し（`showSessionFromSession`）とログパターンは [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) が OPD2515 で観察した方式に基づき、このアプリでの実際の動作は端末での確認が必要です。

---

## 画面構成

| カード | 内容 |
|---|---|
| Header | `PadCTS` · ダーク/ライトテーマ切替 · 状態更新 |
| STATUS · 現在の状態 | `N/7 準備完了` バッジ · タップで再確認 + コールアウト + 直し方 · 一時 root (su) · 通知権限 · Google アプリ · デフォルトアシスタント · 画面読み取り · Breeno · HeyTap アプリストア · Breeno ログ監視 · 高速呼び出し |
| SETUP · ワンクリック設定と純正復元 | Google をデフォルトのアシスタントに設定 · 画面読み取りオン/オフ · Google アプリを有効化（必要時）· Breeno 無効化/再有効化 · 純正に復元 |
| TRIGGERS · ワンタップ実行 | かこって検索をテスト · Gemini をテスト（段階ログ + **ms・経路コールアウト**）· クイック設定タイルの説明 · Breeno ログ監視オン/オフ |
| RECENTS · 最近のアプリから隠す | 最近のアプリから隠すトグル（既定オフ）· 説明 |
| ICON · アプリアイコン | 5 種プレビュー（アンバー・インディゴ・オーロラ・チタン・バイオレット）· 選択枠/チェックバッジ · ランチャー反映遅延の注記 |
| LANGUAGE · 言語 | 自動（端末の言語）· 한국어 · English · 中文 · 日本語 · Русский · ไทย — タップで保存・即適用 |
| GUIDE · 初心者向け詳しい説明書 | 概要 · Ember との決定的な違い · ショートカットボタン 10 個（ブラウザで開く）· 6 ステップガイド · FAQ 8 個 · PC（ADB）PowerShell/CMD ワンクリックコマンド + コピーボタン · 正直な限界 · 実機検証前の案内 · 折りたたみ「知っておくと便利なこと」 |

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

Android SDK（`platforms;android-35`、`build-tools;35.0.0`）と JDK 17 だけで足ります。Gradle 依存はありません。

```bash
# 1) テスト: JVM + padcts.sh 80 チェック + CI ヘルパー 38 チェック
sh tests/run-tests.sh

# 2) APK ビルド → padcts-unsigned.apk（ヘルパー dex をビルドして assets/padcts/trigger-helper.dex に同梱）
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 署名（キーストアはリポジトリ外に保管）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.10.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.10.apk
zipalign -c 4 PadCTS-0.2.10.apk
```

エミュレーター UI スモーク（`ci/emulator-smoke.sh`）は API 34 で動き、カード文言を **韓国語|英語** ペアで確認します（新しいガイド項目も含む）。

---

## 変更点（v0.3）

- **ワンライナー `irm ... | iex` の BOM 修正（`tools/setup-windows.ps1` を BOM なし UTF-8 に）**：`Invoke-RestMethod` は先頭の UTF-8 BOM を文字列先頭に `U+FEFF` として残し、`Invoke-Expression` がスクリプトを解析できません。`raw.githubusercontent.com` は `text/plain; charset=utf-8` で返すため、BOM がなくても 6 言語は正しくデコードされます。
- **CMD コピーの案内を分離（6 言語）**：CMD コピーボタンが「PowerShell コマンドをクリップボードにコピーしました」と表示していた問題を、新キー `guide_ps_copied_cmd_toast` に修正しました。
- **`setup-unix.sh` の修正**：`--lang`/`--serial` の値がない場合は無限ループせずエラー終了します。`curl | bash -s -- …` でスクリプト自体が標準入力のときは `/dev/tty` から入力を読むため、`read` がスクリプト行を消費しません。`--serial`/`-Serial` は別の 1 台にフォールバックせず、`offline` 端末には案内（`device_offline`）を出します。

## 変更点（v0.2.10）

- **Windows セットアップスクリプトが PowerShell 5.1 で途中終了する問題を修正（`tools/setup-windows.ps1`）**：`$ErrorActionPreference = 'Stop'` のまま `adb ... 2>&1` で stderr をリダイレクトすると、Windows PowerShell 5.1 はネイティブコマンドの stderr を ErrorRecord に変換し、最初の行でスクリプトを終了します（`adb` はデーモン起動・インストール失敗のメッセージを stderr に出します）。`Invoke-Adb` が adb 呼び出しの周囲だけ（関数スコープ）で `$ErrorActionPreference` を `'Continue'` に下げ、`ErrorRecord` を元のテキストに戻して返します。PowerShell 7.2+ は影響を受けません。
- **Shark-en は実験用プレリリースではなく正式版をインストール（`setup-windows.ps1`·`setup-unix.sh`）**：`/releases?per_page=10` の一覧から `draft` を除き、**`prerelease = false` の正式版を `published_at` の新しい順に優先**します。プレリリースしかないリポジトリ（PadCTS · PadFont）は最新のプレリリースにフォールバックします。以前は一覧先頭の実験ビルド `Shark-en_2.6.10-op15-…-preview` が選ばれていました。
- **Unix スクリプト整理（`tools/setup-unix.sh`）**：macOS/Linux 向けのメッセージを `adb.exe` → `adb` に修正し、開始前に `curl`·`python3` を確認。
- テスト: JVM 916 → **919 チェック**、`setup-scripts-test.sh` 25 → **26 チェック**。
- 未検証: OPD2515 · Windows 実機での実行は引き続き未確認（v1.0.0 は保留）。

## 変更点（v0.2.9）

- 初心者向け詳しい説明書 + ワンクリック ADB ビルド: `dev.warage.padcts` v0.2.9（versionCode 23）、minSdk 28、targetSdk 35、権限 3 つのまま · `su` 専用 · フック 0 · `INTERNET` なし。
- **GUIDE カードを全面刷新**（`MainActivity.buildGuideCard`、6 言語）: 概要 · Ember との決定的な違い · 「Zygisk Next・Vector・Ember フックは不要」コールアウト · **ショートカットボタン 10 個**（Google アプリ、Shizuku GitHub/Play、KernelSU v3.3.1、Shark-en、PadFont、OPD2515_CST、ディシィ原典、GitHub README、PadCTS 最新リリース）· **6 ステップ初心者ガイド** · **FAQ・注意 8 個** · **PC（ADB）PowerShell 1 行 + Windows CMD 1 行 + コピーボタン 2 個** · 言語自動判定の案内（`-Lang` 固定例）· 正直な限界。
- **リンクは外部ブラウザで開く**（`GuideLinks.java`、純粋 Java）: `Intent.ACTION_VIEW`、`ActivityNotFoundException` など失敗時は URL をクリップボードにコピーしてトースト。**`INTERNET` 権限は追加しません。**
- **`tools/setup-windows.ps1`**（UTF-8 BOM、PowerShell 5.1+）: `adb` が無ければ公式 platform-tools をダウンロード · 許可済み端末を待機 · **Google アプリ確認、無ければ Play ストアを自動で開く**（`market://details?id=…`）· GitHub REST API で KernelSU v3.3.1（タグ固定）、Shizuku 最新、Shark-en 最新、PadCTS 最新（プレリリース含む）をインストール · `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 案内 · **Y/N 確認付きの任意 ADB 設定**（アシスタントの役割、画面読み取り、`pm disable-user` による Breeno 無効化、PadCTS の `POST_NOTIFICATIONS` + バッテリー許可リスト。Breeno を削除せず、システム全体の最適化も変更しない）· 10 項目の **PASS/FAIL/SKIP/UNKNOWN サマリー表** · **6 言語出力**（`-Lang` または PC ロケール自動判定、他は English）· `-InstallPadFont`、`-SkipKernelSU`、`-SkipShizuku`、`-SkipShark`、`-Serial`、`-ConfigureAssistant`、`-SkipConfigure`、`-Yes`、`-DryRun`。
- **`tools/setup-unix.sh`**: macOS/Linux 向けに同じ流れ、6 言語出力。
- **README を 6 言語で全面改訂**: Ember/OPD2515_CST 比較表、準備物表、PowerShell/CMD 1 行、手動ステップ、FAQ、PadFont、権限・セキュリティ案内。
- テスト: JVM 832 → ガイドキー、`GuideLinks`、`MainActivity` 配線、セットアップスクリプト（BOM・オプション・URL・6 言語・括弧の均衡）、6 つの README の検証を追加。

### 既知の未検証項目

- 実機 OPD2515 · Windows PC での GUIDE ショートカットボタンとブラウザ起動、クリップボードコピー、`setup-windows.ps1` の実実行（ADB 導入・APK インストール・任意設定・サマリー表）は未確認です。
- この環境には `/dev/kvm` が無くエミュレーター UI スモークは実行できないため、シェル/静的チェックのみ実行しました。

---

## ライセンス

GPL-3.0-only。第三者の通知は [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照してください。
UI デザインは [`wolfdate25/ember`](https://github.com/wolfdate25/ember) を参考にし、トリガー/ログの事実は [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) に基づきます（同リポジトリの `scripts/adb_setup.ps1` が任意 ADB 設定とサマリー表の着想元です）。
