# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS アイコン" style="border-radius:24px;">

**一時 root（`su`）だけで OPPO Pad Mini（OPD2515 · ColorOS 17）でかこって検索（Circle to Search）と Gemini を起動する**軽量 Android アプリです。

- **Xposed・Vector・Zygisk・ランチャーフックは一切なし** — `system_server` に入るフック（Vector/Zygisk）はこのタブレットで `oplus.fg` `DeadObjectException` のソフトリブートクラッシュを起こしました。PadCTS はその系統のコードを完全に排しています。
- **最小権限** — `INTERNET`・`READ_LOGS`・`WRITE_SECURE_SETTINGS`・アクセシビリティ権限はありません。任意の Breeno ログ監視用に `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS` の3つのみ。root は `su -c` コマンドの実行にだけ使います。
- **クイック設定タイル2種** — `かこって検索 (CTS)`、`Gemini`。タップすると通知パネルが閉じてから起動します。
- **ワンクリック設定と純正復元** — Google をデフォルトのアシスタントに設定、画面読み取り（Assistant can see the screen）のオン/オフ、Breeno の無効化/再有効化、HeyTap アプリストアの読み取り専用チェック。初回変更前に `/data/adb/padcts/backup.env` へ原値をバックアップします。
- **任意の Breeno ログ監視（既定はオフ）** — `su` で `logcat -b system` を読み、下部バー長押し（Breeno 無効時）と電源ボタン長押しを検知して CTS / Gemini を起動します。**ADB `READ_LOGS` の再許可不要**、通知から一発でオフ。監視をオンにすると**常駐（ウォームアップ）ヘルパー**（`padcts.sh warm`、単一 `app_process`）が `IVoiceInteractionManagerService` バインダーを先に掴み、検知の瞬間にパイプ1行で呼び出します（監視オフ・世代交代時はパイプ EOF + `warm.pid` 検証でゴーストなく終了）。
- **最近のアプリから隠すトグル（既定はオフ）** — `ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents` でこの画面のタスクだけを最近のアプリから隠します。root・フックなしで、タイルのトランポリン（`TriggerActivity`）タスクは触りません。
- **アプリアイコン5種選択（v0.2.1）** — `ICON` カードで**アンバー・インディゴ・オーロラ・チタン・バイオレット**のどれかをタップすると、`PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)` で5つの `<activity-alias>` を切り替えます。選んだ別名を先に有効にし、残り4つを無効化し、選択値は `ui` SharedPreferences（`icon`）に保存します。
- **6言語対応（v0.2.2）** — アプリ UI 全体を **한국어 · English · 中文 · 日本語 · Русский · ไทย** で表示します。`LANGUAGE · 언어` カードに `自動（端末の言語）` と各言語の自言語名があります。自動は端末の言語に従い、`zh-CN`/`zh-TW`/`zh` は中国語に、**未対応の言語はすべて English にフォールバック**します。タップで SharedPreferences に保存し即時反映（`busy`/`triggering`/`watchBusy` ガード付き）。
- **インタラクティブ STATUS チェックリスト（v0.2）** — `N/7 準備完了` バッジと9項目（一時 root、通知の権限、Google アプリ、デフォルトのアシスタント、画面読み取り、Breeno、HeyTap アプリストア、Breeno ログ監視、高速呼び出し）。項目をタップするとその項目だけ再確認し、結果コールアウトと直し方（権限リクエスト、通知設定、アプリ詳細、Shark-en/KernelSU 案内）を表示します。
- **呼び出し時間 + 経路（v0.2）** — 結果コールアウト、トースト、最後の実行記録に実際の呼び出し時間と経路（`高速呼び出し` / `通常呼び出し` / `フォールバック`）を表示します（例: `Gemini 呼び出し完了 · 12ms (高速呼び出し)`）。

バージョン: **v0.2.8**（実機検証前のプレリリース · テーマ再切替中のコールアウト保持 + 監視停止リトライ判定の修正）

---

## 正直な限界

> **Vector フックなしでは、下部ジェスチャーバー長押しと電源ボタンのハードウェア横取りは OS が塞いでいるため、PadCTS はクイック設定タイル・ワンタップ・Breeno ログ監視で安全に代替します。**

- 本物の「ジェスチャーバー長押し」「電源ボタン横取り」フックは Vector/Zygisk が `system_server` / `com.android.launcher` 内で動く必要があります。PadCTS はその方式を使いません。
- 代わりに (1) クイック設定タイル、(2) アプリ内ワンタップテスト、(3) `su` ログ監視（Breeno 無効時に残るシステムログパターン）の3つの安全な経路を用意します。
- 🔴 **本ビルドは OPD2515 · ColorOS 17 の実機ではまだ確認していません。** 直接呼び出し（`showSessionFromSession`）とログパターンは [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) が OPD2515 で観察した方式に基づき、このアプリでの実際の動作は端末での確認が必要です。

---

## 使い方（3ステップ）

1. **Shark-en v2.6.1** で一時 root し、**KernelSU v3.3.1** で PadCTS の `su` リクエストを許可します。
2. **SETUP** で **[Google をデフォルトのアシスタントに設定]** → **[画面読み取りをオン]** を押します。ログ監視を使う場合は **[Breeno を無効にする]** も押します（初期値は自動バックアップ）。
3. **TRIGGERS** で **[かこって検索をテスト]**・**[Gemini をテスト]** を確認し、通知パネルの編集（鉛筆）で **「かこって検索 (CTS)」** と **「Gemini」** タイルを追加します。

> ⚠️ 監視とタイル実行は画面がオンでロック解除された状態でのみ動作します（ロック画面では先にロック解除を要求）。

### 画面構成

| カード | 内容 |
|---|---|
| Header | `PadCTS` · ダーク/ライトテーマ切替 · 状態を更新 |
| STATUS · 現在の状態 | `N/7 準備完了` バッジ · 項目をタップで即座に再確認 + 結果コールアウト + 直し方 |
| SETUP · ワンクリック設定と純正復元 | Google をデフォルトのアシスタントに設定 · 画面読み取りオン/オフ · Google アプリを有効にする（必要時） · Breeno 無効/再有効化 · 純正に復元 |
| TRIGGERS · ワンタップ実行 | かこって検索をテスト · Gemini をテスト（ステップ別ログ + **ms/経路コールアウト**） · クイック設定タイル追加案内 · Breeno ログ監視オン/オフ |
| RECENTS · 最近のアプリから隠す | 最近のアプリから隠すトグル（既定はオフ） · 案内 |
| ICON · アプリアイコン | 5種プレビュー（アンバー・インディゴ・オーロラ・チタン・バイオレット） · 選択枠/チェックバッジ · 反映遅延の案内 |
| LANGUAGE · 言語 | 自動（端末の言語） · 한국어 · English · 中文 · 日本語 · Русский · ไทย — タップで保存し即時反映 |
| GUIDE | Shark-en 一時 root の3ステップ · 正直な限界 · 実機検証前の案内 · 折りたたみ「知っておくと便利なこと」 |

---

## 仕組み

```
/data/adb/padcts/                    ← PadCTS 専用
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status（APK assets から配布）
  trigger-helper.dex                 ← su + app_process で動く小さな直接呼び出しヘルパー（ワンショット + 常駐 daemon プロトコル）
  backup.env                         ← 初回変更前の原値（0600）
  watch.pid                          ← ログ監視プロセスの PID
  warm.pid                           ← 常駐（ウォームアップ）ヘルパーの PID（cmdline 検証後にのみ信頼・終了）
```

### 1. かこって検索・Gemini のトリガー順序

すべてのステップは `su` で実行し、リクエストが受理された時点で止まります。

**ファストパス（v0.1.12）**: 監視がオンのとき、`WarmHelper` が持つ**常駐ヘルパー**（`padcts.sh warm` → `app_process --nice-name=padcts-warm TriggerHelper daemon`）が `IVoiceInteractionManagerService` のバインダーとメソッドをキャッシュ済みです。トリガー時にパイプへ1行（`gemini`/`cts`）書くだけで、キャッシュ済みバインダーから `showSessionFromSession` を即時呼び出しします — `su` フォーク・`app_process` コールドスタート・`status` スクリプト・バインダー検索なし。ヘルパーがいない（監視オフ）か無応答なら1回再起動して再試行し、それでも失敗すれば下のワンショット経路へフォールバックします。`DeadObjectException` ではヘルパー内で1回再バインドし1回再試行します。ワンタップボタンとタイルも生きているヘルパーを優先再利用します。

**ワンショットコールド経路（フォールバック、v0.1.11 と同じ）**:

| 順序 | かこって検索（CTS） | Gemini |
|---|---|---|
| 1 | `padcts.sh trigger cts` → `app_process` ヘルパーが `IVoiceInteractionManagerService.showSessionFromSession(null, {omni.entry_point=1, invocation_time_ms}, 7)` を呼ぶ | `padcts.sh trigger gemini` → CTS 引数なしの同じ呼び出し |
| 2 | `am start -n …AssistantHandoffActivity`（Google ハンドオフアクティビティ） | `am start -a ….action.CLASSIC_GSA_VOICE_SEARCH -p com.google.android.googlequicksearchbox` |
| 3 | `am start -a android.intent.action.ASSIST` | `am start -a android.intent.action.ASSIST` |
| 4 | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` | `am start` Gemini アプリ（`com.google.android.apps.bard`、インストール時） |
| 5 | — | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` |

- 直接呼び出しの `flags=7`・`omni.entry_point=1`、およびハンドオフ/音声検索/グローバル検索の Intent は `JngVedere/OPD2515_CST` の OPD2515 での観察に基づきます。
- **Lens / Search Live のディープリンクはこの ROM で勝手に閉じる**ため、フォールバックから意図的に外しています。
- 直接呼び出しは root（uid 0）の `app_process` で実行し、アプリの hidden API 制限を回避します（Xposed/Zygisk ではありません）。システムが拒否すれば即座に次のフォールバックへ進みます。

### 2. Breeno ログ監視（任意、既定はオフ）

```
su -c "sh /data/adb/padcts/padcts.sh watch"
  → logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
```

| ログ | 検知対象 | 実行 |
|---|---|---|
| `ActivityManager` W `Unable to start service Intent { …ACTIVATE_SPEECH_ASSIST… } … mCallingUid=<SystemUI/ランチャー UID> } U=0: not found` | 下部ジェスチャーバー長押し（Breeno 無効が必要） | かこって検索 |
| 同じ行、`mCallingUid=1000` | 3ボタンホーム長押し | かこって検索（電源長押しの尾行は1秒窓で無視） |
| `KEYLOG_SinglePowerKeyMonitor` `PowerKey:onLongPress` | 電源ボタン長押し | Gemini |
| `KEYLOG_PhoneWindowManagerExtImpl` `PowerKey: send base.powerPress…` / `onMultiPress … count:2` | 電源単押し/2回押し（重複除去用） | — |
| `UserAwareMgr` I `process killed: {pkgName='com.google.android.googlequicksearchbox'…` | 最近のアプリ整理で Google 終了 | 状態表示のみ（実行しない） |

- 元のログ内容は保存・外部送信しません。構造化されたイベント種別だけを扱います。通知の **[停止]** またはアプリボタンで `watch.pid` プロセスを即座に整理します。
- `watch.pid` は `/proc/<pid>/cmdline` が `logcat`（または `padcts.sh watch` シェル）か確認してからだけ監視中・終了対象とします（PID 再利用対策）。

### 3. バックアップ · 純正復元

- 初回変更前に `assistant`、`voice_interaction_service`、`assist_structure_enabled`、`assist_screenshot_enabled`、`breeno_state` を `backup.env`（0600、シングルクォート形式）に保存します。`backup.env.tmp` に書いて `mv -f` で原子的に置換し、既存のバックアップは上書きしません。
- **[純正に復元]** は `null` の値を削除、残りを保存値に戻し、状態を再読込して**すべてが一致したときだけ `backup.env` を削除**します。部分復元やタイムアウト時はバックアップを残すので再試行できます。

---

## ビルドとテスト

Android SDK（`platforms;android-35`、`build-tools;35.0.0`）と JDK 17 だけで足ります。Gradle 依存はありません。

```bash
# 1) テスト: JVM 803チェック + padcts.sh 80チェック + CI ヘルパー 38チェック
sh tests/run-tests.sh

# 2) APK ビルド → padcts-unsigned.apk（ヘルパー dex をビルドして assets/padcts/trigger-helper.dex に内蔵）
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 署名（キーストアはリポジトリ外に保管）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.3.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.2.apk
zipalign -c 4 PadCTS-0.2.2.apk
```

エミュレータ UI スモークテスト（`ci/emulator-smoke.sh`）は API 34 でカード文言を**韓国語|English** のペアで検査するため、エミュレータ既定の `en-US` でも韓国語ロケールでも通ります。

---

## 変更点（v0.2.3）

- パッチビルド: `dev.warage.padcts` v0.2.3（versionCode 17）、minSdk 28、targetSdk 35、権限3つのまま · フック0。
- **STATUS タップ結果のコールアウトが前の言語のまま残る問題**: `checkResult` は翻訳済み文字列を持つ `StatusCheck.Row` のため、言語を変えて再描画するだけではそのコールアウトだけ前の言語のままでした → `onLanguageChoice()` で同じ項目を `StatusCheck.evaluate(checkResult.item, status, checkEnv())` により現在の状態・現在の言語で再評価。
- **実行中の監視通知・チャンネル名が前の言語のまま残る問題**: `WatcherService.refreshNotification(Context)` を追加し、新しい言語で常駐通知を再投稿してチャンネル名・説明も更新（同じチャンネル ID の再呼び出しは名前と説明のみ更新）。`onLanguageChoice()` から呼び出し。
- **監視イベント記録を表示時に翻訳**: `KEY_LAST_EVENT` に翻訳文ではなく `Lang` キー（`watch_event_bar` / `watch_event_home` / `watch_event_power` / `watch_event_google_died`）を保存し、通知本文と `監視記録: …` キャプションで `Lang.t()` により翻訳。旧版が保存した文章はそのまま表示されます。
- **クイック設定タイルのラベルがアプリ言語に追従**: `Lang` に `tile_label_cts`・`tile_label_gemini` を追加し、`BaseLaunchTile.onStartListening()` が API 29+ で `tile.setLabel(Lang.t(labelKey()))` を呼び出し（API 28 はリソースラベルのまま）。
- テスト: JVM 803 → **815チェック**、`padcts.sh` 80、CI ヘルパー 38。

## 変更点（v0.2.2）

- **6言語対応ビルド**: `dev.warage.padcts` v0.2.2（versionCode 16）、minSdk 28、targetSdk 35、権限3つのまま · フック0。
- **純粋 Java の `Lang.java`**: `ko`/`en`/`zh`/`ja`/`ru`/`th` の翻訳テーブル（300キー超）と自動検出・手動優先ロジック。保存値なし/`system` なら端末言語に従い（`ko`/`en`/`zh`（`zh-CN`·`zh-TW` 含む）/`ja`/`ru`/`th` をマッチ）、**それ以外の言語（`fr`・`de`・`es`・`vi`・`ar` など）は必ず English にフォールバック**。`Languages.java` が `ui` SharedPreferences（`lang`）と端末言語を読んで `Lang.resolve` に渡します。
- **`LANGUAGE · 언어` カード**: `自動（端末の言語）` + `한국어`/`English`/`中文`/`日本語`/`Русский`/`ไทย` を自言語名で表示し、タップで保存 + 即時 `render()`（再生成なし）。`busy`/`triggering`/`watchBusy` ガード付き。
- **全 UI 文字列を翻訳**: MainActivity、StatusCheck、TriggerPlan/TriggerRunner、IconChoice/LauncherIcons、CtsRepository/RootRunner/RecentAppsHider、WatcherService の通知/停止アクション、クイック設定タイル副題/トースト、アクセシビリティ説明。欠落キー0・空文字0。
- **タイルラベルのリソース**: 既定の `res/values/strings.xml` を英語フォールバックにし、`values-ko`/`values-zh`/`values-ja`/`values-ru`/`values-th` にタイルラベルとチャンネル名の翻訳を追加。
- **GitHub ドキュメント**: 韓国語 README 上部の言語バー + 英語・中国語・日本語・ロシア語・タイ語の翻訳ドキュメント。
- テスト: JVM 693 → **803チェック**、`padcts.sh` 80、CI ヘルパー 38。エミュレータスモークは韓・英どちらの文言でも一致し、`LANGUAGE` カードと6つの自言語名も検査。

### 未検証の事項

- **実機動作は未確認**: `LANGUAGE` カードのタップによる即時切替、通知/タイル文言の言語反映、切替中の進行中タスク維持は OPD2515 での確認が必要です。
- **実機での言語切替**: OPD2515 · ColorOS 17 で言語を切り替えた直後に STATUS タップ結果のコールアウト・常駐監視通知・チャンネル名・クイック設定タイルラベルが新しい言語へ切り替わるか、通知の再投稿でフォアグラウンドサービス通知が保たれるかは実機確認前です（API 28 には `Tile.setLabel` がないため、タイルラベルは端末ロケールのリソースのままです）。
- **エミュレータ UI スモーク**: この環境には `/dev/kvm` がなくローカル実行不可（スクリプト・文言検証のみ）。CI API 34 スモークは韓国語・英語の両ロケールに対応しました。

---

## ライセンス

GPL-3.0-only。第三者の告知は [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) を参照してください。
UI デザインシステムは [`wolfdate25/ember`](https://github.com/wolfdate25/ember)、トリガー/ログの事実は [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) を参考にしています。
