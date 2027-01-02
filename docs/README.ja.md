<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS アイコン">

**OPPO Pad Mini（OPD2515 · ColorOS 17）で一時 root（`su`）だけで検索してハイライトと Gemini を起動するアプリ**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 最新版をダウンロード（PadCTS-2.0.2.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [変更履歴（Releases）](https://github.com/WaraGe/PadCTS/releases) · [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

現在のバージョン **2.0.2**（versionCode 79） · パッケージ `dev.warage.padcts` · [詳しいインストールガイド](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### アプリアイコン 5 種

アプリ設定から選べるランチャーアイコンです（既定は**アンバー** · タップするとランチャーにすぐ反映）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="アンバーアイコン"><br><sub><b>アンバー</b>（既定）</sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="インディゴアイコン"><br><sub><b>インディゴ</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="オーロラアイコン"><br><sub><b>オーロラ</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="チタンアイコン"><br><sub><b>チタン</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="バイオレットアイコン"><br><sub><b>バイオレット</b></sub></td>
  </tr>
</table>

</div>

---

## 主な機能

| 機能 | 説明 |
|---|---|
| **クイック設定タイル 2 種** | `検索してハイライト (CTS)`、`Gemini`。タップすると通知パネルが閉じてすぐ起動します。 |
| **ホームのワンタップ実行** | ホームのボタンで「検索してハイライト」と Gemini をそれぞれテスト・実行します。 |
| **長押し（任意、既定オフ）** | 下部ジェスチャーバーを長押しで検索してハイライト、電源ボタンを長押しで Gemini を起動します。オンにしたときだけ Breeno ログ監視（フォアグラウンドサービス）が動き、元のログは保存・送信しません。 |
| **ワンクリック設定と純正復元** | Google の既定アシスタント設定、画面読み取りの有効化、Breeno の無効化/復元。変更前の値は `/data/adb/padcts/backup.env` に自動バックアップされ、**純正復元** で戻せます。 |
| **便利機能** | 最近使ったアプリから PadCTS を隠すトグル（既定オフ）、アプリアイコン 5 種（アンバー·インディゴ·オーロラ·チタン·バイオレット）、テーマ（自動/ライト/ダーク）、Liquid Glass UI、6 言語（한국어·English·中文·日本語·Русский·ไทย）、アプリ内更新（GitHub Releases、SHA-256 検証）。 |
| **最小権限 · フック 0** | Xposed・Vector・Zygisk・ランチャーフックは使わず `su -c` コマンドのみを使用します。 |

## 対応環境

| 項目 | 内容 |
|---|---|
| 端末 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）基準 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | Google アプリのインストールとログインが必須 · 一時 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 権限 | 5 個（下の折りたたみ参照） |
| グローバル ROM | 基本機能（タイル 2 種・ホームのワンタップ・su 呼び出し・アプリ内更新）は Breeno ログ監視なしで利用可 · 権限付与に失敗したら開発者オプションの「権限モニタリングを使用しない」（ColorOS 16+ グローバル ROM では 'Disable system optimization'、英語 UI のみ表示される場合あり）をオンにして再実行 |

## インストールと使い方

1. [Releases](https://github.com/WaraGe/PadCTS/releases/latest) から `PadCTS-2.0.2.apk` をダウンロードしてインストールします。`.sha256` で整合性を確認できます。
2. 一時 root を準備します：Shizuku を起動 → Shark-en で **Root manager → KernelSU** を選び **[One-click root]**（`DONE` を確認）→ KernelSU の**スーパーユーザー**で PadCTS を許可 → PadCTS ホームの**再確認**。
3. **SETUP** で **Google の既定アシスタントに設定** と **画面読み取りをオン** を順に押し、ホームから検索してハイライトと Gemini をそれぞれ実行して確認します。
4. 長押しを使う場合：タブレットの **設定 → システム ナビゲーション → ジェスチャー** で「ジェスチャーガイドバーを長押しして Breeno を有効化」をオン → PadCTS で **Breeno を無効化** → 通知を許可して **Breeno ログ監視** をオンにします。クイック設定タイルだけなら 4 番は不要です。

<details>
<summary><b>準備と最初のインストール（ステップごと）</b></summary>

| 準備 | 役割 | リンク |
|---|---|---|
| Google アプリ（必須） | CTS・Gemini の実行 | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Shark-en 接続の準備（ワイヤレスデバッグまたは PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 一時 root（**v2.6.1 固定** — 2.6.10 はタブレットのインストール手順で止まる） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | PadCTS にスーパーユーザー権限を付与（**v3.3.1 固定** — v3.3.2 以上は禁止） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont（任意） | システムフォントの変更 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. **設定 → タブレット情報 → ビルド番号 7 回** で開発者オプションを有効にし、**USB（またはワイヤレス）デバッグ** をオンにします。Google アプリをインストールしてログインします。
2. Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS をインストールします。ColorOS のセキュリティ警告やスワイプ認証が出たらタブレット画面で通します。**Zygisk Next · Vector · Ember はインストールしないでください。**
3. Shizuku を起動し Shark-en で `authorized` を確認して Root manager を **KernelSU** にし **[One-click root]** → `DONE` が出れば KernelSU 管理機能が有効になります。失敗したら同じ起動で繰り返さず、再起動後に一度だけ試します。
4. KernelSU の **[スーパーユーザー]** で PadCTS を許可し、PadCTS の STATUS カードの「一時 root (su)」が **許可** なら準備完了です。
5. **SETUP** で **Google の既定アシスタントに設定** → **画面読み取りをオン** → 通知を許可。長押しを使うなら **Breeno を無効化** → TRIGGERS の **Breeno ログ監視** をオン。**[検索してハイライト テスト]**、**[Gemini テスト]**、クイック設定タイルで確認します。
6. 完全再起動後は一時 root が解除されます。アプリと設定は残るので、Shark-en で再度ルートして KernelSU で PadCTS を許可すればすぐ使えます。

PC から複数のアプリをまとめて入れるには [GUIDE-v1.0.md](../GUIDE-v1.0.md) の Windows（Linux 含む）コマンドを参照してください。同じ内容はアプリ内 **GUIDE** カードにも 6 言語で入っています。

</details>

<details>
<summary><b>クイック設定タイルの追加 · 長押し設定</b></summary>

**クイック設定タイル** — 画面の上から下へスワイプしてクイック設定を開き、**編集** を押して <strong>検索してハイライト (CTS)</strong> と **Gemini** を好きな位置へ移して保存します。タイルを押すとパネルが閉じて機能が開きます。ここまでは Breeno をそのままでも構いません。

**長押し**

1. タブレットの **設定 → システム ナビゲーション → ジェスチャー** で **ジェスチャーガイドバーを長押しして Breeno を有効化** をオンにします。
2. PadCTS で **Breeno を無効化** を押します。ジェスチャー設定はオンのまま Breeno アプリだけを無効化すると、PadCTS が検知する呼び出し記録が残ります。
3. PadCTS の通知を許可し **Breeno ログ監視** をオンにします。監視通知が出ているか確認します。
4. 別のアプリを開き、下部バーと電源ボタンをそれぞれ長押ししてみます。監視を止めるにはアプリまたは通知で **オフ** を押します。

監視をオンにすると呼び出しを処理するヘルパーを先に起動して待ち時間を短くします。元のログは保存も送信もしません。

</details>

<details>
<summary><b>動かないとき · 元の設定に戻す</b></summary>

| 症状 | 確認する内容 |
|---|---|
| タイルは動くが下部バーだけ反応しない | ジェスチャーオプションがオンで Breeno の状態が「無効化」か確認します。「なし」なら下の復旧手順へ。 |
| 長時間ロック後に監視が止まる | ColorOS で PadCTS のバックグラウンド活動と自動起動を許可し、設定 → バッテリーのアプリクイックフリーズ（App Quick Freeze）から外します。アプリを開き直して監視状態と root 権限を確認します。 |
| 電源を入れ直すと動かない | 一時 root を再度有効にし KernelSU 権限を確認してから監視をオンにします。再インストールは不要です。 |
| 更新のインストールが止まる | UPDATE カードの `[設定を開く]` で PadCTS の「不明なアプリのインストール」を許可します。SHA-256 が違えばインストールを止めファイルを残しません。 |

**Breeno が「なし」と表示されるときの復旧** — PC で ADB 接続を確認し、次のコマンドを順に実行します。1 行目は内蔵 Breeno を復元し、2 行目は既定ユーザーで無効化します。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

実行後に PadCTS で **再確認** を押し、ジェスチャーオプションを確認します。

**元の設定に戻す** — まずログ監視をオフにして **純正復元** を選びます。変更前の値は `/data/adb/padcts/backup.env` にバックアップされます。監視だけをオフにすれば Google の既定アシスタントと Breeno の設定はそのまま残ります。

**知っておきたいこと**

- KernelSU は **v3.3.1 を維持**してください（v3.3.2 以上はソフト再起動が壊れることがあります）。Breeno は「無効化」が正常で削除しないでください。
- 監視とタイルは画面がオンでロック解除中のときに動作します。他の監視アプリ（OpdCTS など）も同時にオンにすると動作が二重に実行されるため、1 つだけにしてください。
- root なしの代替は [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。

</details>

<details>
<summary><b>よくある質問</b></summary>

- **タイルだけ使うなら Breeno を無効にする必要がありますか？** いいえ。タイルとホームのワンタップは Breeno をそのままでも使えます。長押しのときだけ Breeno の無効化とログ監視が必要です。
- **グローバル ROM でも使えますか？** 基本機能（タイル 2 種・ホームのワンタップ・su 呼び出し・アプリ内更新）はグローバル ROM でも使えます。権限付与に失敗する場合は開発者オプションの「権限モニタリングを使用しない」をオンにします。ColorOS 16.0.7+ のグローバル ROM では 'Disable system optimization' に変わり英語 UI のみ表示されることがあるので、システム言語を English にして探してオンにし（'Turn on anyway'）、元へ戻します。
- **ジェスチャーオプションをオフにするとどうなりますか？** PadCTS が呼び出し記録を検知できず長押しが動きません。ジェスチャーオプションはオンのまま Breeno アプリだけ無効にしてください。
- **Breeno を削除してもよいですか？** いいえ。「無効化」が正常で削除しないでください。「なし」になったら上の復旧コマンドで戻します。
- **電源を入れ直すと動かなくなりました。** 一時 root が解除されたためです。Shark-en で再度ルートし KernelSU で PadCTS を許可すれば、再インストールなしで使えます。
- **他の検索してハイライトのアプリと併用できますか？** OpdCTS などの監視アプリを同時にオンにすると二重実行になるため 1 つだけにしてください。
- **root なしで使いたい。** root 不要の代替 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST) を参照してください。

</details>

<details>
<summary><b>権限とセキュリティ</b></summary>

- 要求する権限はちょうど **5 個** — 任意の Breeno ログ監視用 3 個（`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`）とアプリ内更新用 2 個（`INTERNET`, `REQUEST_INSTALL_PACKAGES`）。`READ_LOGS`・`WRITE_SECURE_SETTINGS`・外部ストレージ・アクセシビリティ権限はありません。
- `INTERNET` はアプリ更新の確認・ダウンロードのみに使用します。ガイドのリンクは外部ブラウザで開き、アプリは GitHub の最新リリース JSON と APK・SHA-256 ファイルだけをダウンロードします。
- 更新ファイルは SHA-256 検証を通ったものだけをアプリ専用の `cache/updates/` に保存し、非公開の `UpdateProvider` が `cache/updates/PadCTS-*.apk` だけを読み取り専用で提供します。
- `su` のみを使いフックは 0 です。元のログ文字列はどこにも保存・送信せず、構造化されたイベントの種類だけを扱います。

</details>

<details>
<summary><b>ドキュメント · ライセンス</b></summary>

- [詳しいインストールガイド（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [同梱ソフトウェア（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- ライセンス: **GPL-3.0-only**（[LICENSE](../LICENSE)）
- 中国版 OPD2515（ColorOS 17）基準で、グローバル ROM では基本機能のみ確認済みです。グローバル ROM の ColorOS 16+ で権限付与に失敗する場合は、開発者オプションの 'Disable system optimization'（権限モニタリングを使用しない、英語 UI のみ表示される場合あり）をオンにして再実行してください。

</details>

## 変更履歴

変更履歴の全文は **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)** にあります。バージョン別の詳細は `docs/releases/` にあります。

## ライセンス

**GPL-3.0-only** · [LICENSE](../LICENSE) · 同梱ソフトウェア [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS は各所有者の商標であり、本プロジェクトはそれらと関係ありません。
