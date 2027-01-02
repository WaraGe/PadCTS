<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS アイコン">

**OPPO Pad Mini（OPD2515 · ColorOS 17）で一時 root（`su`）だけで Circle to Search と Gemini を起動するアプリ**

[**⬇ 最新版をダウンロード（PadCTS-2.0.1.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [変更履歴（Releases）](https://github.com/WaraGe/PadCTS/releases)

現在のバージョン **2.0.1**（versionCode 78） · パッケージ `dev.warage.padcts` · [詳しいインストールガイド](../GUIDE-v1.0.md)

</div>

---

## 主な機能

- **クイック設定タイル 2 種** — `Circle to Search (CTS)`、`Gemini`。押すとパネルが閉じてすぐ起動します。
- **ホームのワンタップ起動** — ホームのボタンで Circle to Search と Gemini をそれぞれテスト・実行します。
- **長押し（任意・既定 OFF）** — 下部ジェスチャーバーを長押しで Circle to Search、電源ボタンを長押しで Gemini を起動します。オンにしたときだけ Breeno ログ監視（フォアグラウンドサービス）が動き、元のログは保存も送信もしません。
- **ワンクリック設定と純正復元** — Google を既定のアシスタントに設定、画面読み取りをオン、Breeno の無効化/復元。変更前の値は `/data/adb/padcts/backup.env` に自動バックアップされ、**純正復元**で戻せます。
- **便利機能** — 最近使ったアプリから PadCTS を隠すトグル（既定 OFF）、アプリアイコン 5 種、6 言語（한국어·English·中文·日本語·Русский·ไทย）、アプリ内更新（GitHub Releases、SHA-256 検証）。
- **最小権限・フック 0 個** — Xposed・Vector・Zygisk・ランチャーフックなし。root は `su -c` コマンドのみに使用します。

## 対応環境

| 項目 | 内容 |
|---|---|
| 端末 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）基準 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | Google アプリのインストールとログインが必須 · 一時 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 権限 | 5 個（下の折りたたみを参照） |
| グローバル ROM | 基本機能（クイック設定タイル 2 種・ホームのワンタップ・su 呼び出し・アプリ内更新）は Breeno ログ監視なしでそのまま使えます。権限付与に失敗したら、開発者向けオプションで 'Disable system optimization'（権限モニタリングを使用しない、グローバル版 ColorOS 16+、英語 UI でのみ表示される場合があります）をオンにして再実行してください |

## インストールと使い方

1. [Releases](https://github.com/WaraGe/PadCTS/releases/latest) から `PadCTS-2.0.1.apk` をダウンロードしてインストールします。`.sha256` で整合性を確認できます。
2. 一時 root を準備します：Shizuku を開始 → Shark-en で **Root manager → KernelSU** を選んで **[One-click root]**（`DONE` を確認）→ KernelSU の**スーパーユーザー**で PadCTS を許可 → PadCTS ホームで**再確認**。
3. PadCTS の **SETUP** で **Google を既定のアシスタントに設定** と **画面読み取りをオン** を順に押し、ホームで Circle to Search と Gemini をそれぞれ実行して確認します。
4. 長押しを使う場合：タブレットの **設定 → システムナビゲーション → ジェスチャー** で「ジェスチャーガイドバーを長押しして Breeno を有効化」をオン → PadCTS で **Breeno を無効化** → 通知を許可して **Breeno ログ監視** をオンにします。クイック設定タイルだけなら 4 は不要です。

<details>
<summary><b>準備と初回インストール（手順）</b></summary>

| 準備 | 役割 | リンク |
|---|---|---|
| Google アプリ（必須） | CTS と Gemini の実行 | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Shark-en 接続の準備（ワイヤレスデバッグまたは PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 一時 root（**v2.6.1 固定** — 2.6.10 はタブレットのインストール段階で止まる） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadCTS にスーパーユーザー権限を付与（**v3.3.1 固定** — v3.3.2 以降は不可） | |
| PadFont（任意） | システムフォント変更 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. **設定 → タブレット情報 → ビルド番号を 7 回**で開発者向けオプションをオンにし、**USB（またはワイヤレス）デバッグ**をオンにします。Google アプリをインストールしてログインします。
2. Shizuku、KernelSU v3.3.1、Shark-en v2.6.1、PadCTS をインストールします。ColorOS のセキュリティ警告やスライド認証が出たらタブレット画面で通します。**Zygisk Next・Vector・Ember はインストールしないでください。**
3. Shizuku を開始し Shark-en で `authorized` を確認、Root manager を **KernelSU** にして **[One-click root]** → ログに `DONE` が出れば KernelSU マネージャーが有効になります。失敗したら同じ起動で繰り返さず、再起動してもう一度だけ試します。
4. KernelSU **[スーパーユーザー]** で PadCTS を許可し、PadCTS の STATUS カードの一時 root (su) が**許可**なら準備完了です。
5. **SETUP** で **Google を既定のアシスタントに設定** → **画面読み取りをオン** → 通知を許可。長押しを使うなら **Breeno を無効化** → TRIGGERS の **Breeno ログ監視** をオン。**[Circle to Search をテスト]**、**[Gemini をテスト]**、クイック設定タイルで確認します。
6. 完全再起動後は一時 root が外れます。アプリと設定は残るので、Shark-en で再度 root し KernelSU で PadCTS を許可すればすぐ使えます。

PC から複数のアプリをまとめて入れる場合は [GUIDE-v1.0.md](../GUIDE-v1.0.md) の Windows（Linux 含む）コマンドを参照してください。同じ内容がアプリ内 **GUIDE** カードにも 6 言語で入っています。

</details>

<details>
<summary><b>クイック設定タイルの追加・長押しの設定</b></summary>

**クイック設定タイル** — 画面上部からクイック設定を開いて **編集** を押し、**Circle to Search (CTS)** と **Gemini** を好きな位置へ移して保存します。タイルを押すとパネルが閉じて選んだ機能が開きます。ここまでで Breeno はそのままでも構いません。

**長押し**

1. タブレットの **設定 → システムナビゲーション → ジェスチャー** で **ジェスチャーガイドバーを長押しして Breeno を有効化** をオンにします。
2. PadCTS で **Breeno を無効化** を押します。ジェスチャー設定はオンにしたまま Breeno アプリだけを無効化すると、PadCTS が検知する呼び出しログが残ります。
3. PadCTS の通知を許可し **Breeno ログ監視** をオンにします。監視通知が出るか確認します。
4. 他のアプリを開き、下部バーと電源ボタンをそれぞれ長押しします。監視を止めるにはアプリまたは通知で **オフ** を押します。

監視をオンにすると呼び出しを処理するヘルパーを先に起動して待ち時間を短くします。元のログは保存も送信もしません。

</details>

<details>
<summary><b>動かないとき・元の設定に戻す</b></summary>

| 症状 | 確認する内容 |
|---|---|
| タイルは動くが下部バーだけ無反応 | ジェスチャーオプションがオンで Breeno の状態が「無効」か確認します。「なし」なら下の復旧手順へ。 |
| 長くスリープさせると監視が止まる | ColorOS で PadCTS のバックグラウンド動作と自動起動を許可し、設定 → バッテリーのアプリクイックフリーズ(App Quick Freeze)から除外します。アプリを開き直して監視状態と root 権限を確認します。 |
| 電源を入れ直すと動かない | 一時 root を再度有効にし KernelSU 権限を確認してから監視をオンにします。再インストールは不要です。 |
| 更新のインストールが止まる | UPDATE カードの `[設定を開く]` から PadCTS の「不明なアプリのインストール」を許可します。SHA-256 が違えばインストールを止めファイルを残しません。 |

**Breeno が「なし」と表示されたときの復旧** — PC で ADB 接続を確認し、次の順に実行します。1 行目で内蔵の Breeno を復元し、2 行目でメインユーザーとして無効化します。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

実行後、PadCTS で **再確認** を押しジェスチャーオプションを確認します。

**元の設定に戻す** — まずログ監視をオフにし、**純正復元** を選びます。変更前の値は `/data/adb/padcts/backup.env` にバックアップされています。監視だけをオフにすれば Google の既定アシスタントと Breeno の設定はそのまま残ります。

**知っておくこと**

- KernelSU は **v3.3.1 を維持**してください（v3.3.2 以降はソフト再起動が壊れることがあります）。Breeno は「無効」が正常なのでアンインストールしないでください。
- 監視とタイルは画面が点いてロック解除中のときだけ動きます。他の監視アプリ（OpdCTS など）を同時にオンにすると 2 回実行されることがあるので 1 つだけにします。
- root せずに使う場合は非 root の代替 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。

</details>

<details>
<summary><b>権限とセキュリティ</b></summary>

- 要求する権限はちょうど **5 個** — 任意の Breeno ログ監視用 3 個（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）とアプリ内更新用 2 個（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・外部ストレージ・アクセシビリティ権限はありません。
- `INTERNET` はアプリ更新の確認とダウンロードにだけ使います。ガイドのリンクは外部ブラウザで開き、アプリは GitHub の最新リリース JSON と APK・SHA-256 ファイルだけをダウンロードします。
- 更新ファイルは SHA-256 検証を通過してからアプリ専用の `cache/updates/` に書き込み、非公開の `UpdateProvider` が `cache/updates/PadCTS-*.apk` だけを読み取り専用で提供します。
- `su` のみを使用しフックは 0 個。元のログテキストはどこにも保存・送信せず、構造化されたイベント種別だけを扱います。

</details>

<details>
<summary><b>ドキュメント · ライセンス</b></summary>

- [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [同梱ソフトウェア（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- ライセンス：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 中国版 OPD2515（ColorOS 17）基準の最終安定化リリースで、グローバル ROM では基本機能のみ確認済みです。グローバル版 ColorOS 16+ で権限付与に失敗したら、開発者向けオプションの 'Disable system optimization'（英語 UI でのみ表示される場合があります）をオンにして再実行してください。

</details>

## 変更履歴

変更履歴の全文は **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)** にあります。
