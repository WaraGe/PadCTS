<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS 圖示">

**在 OPPO Pad Mini（OPD2515 · ColorOS 17）上僅用暫時 root（`su`）執行圈選搜尋與 Gemini 的應用程式**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 下載最新版本（PadCTS-2.0.1.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [更新紀錄（Releases）](https://github.com/WaraGe/PadCTS/releases) · [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

目前版本 **2.0.1**（versionCode 78） · 套件名稱 `dev.warage.padcts` · [詳細安裝指南](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### 5 種應用程式圖示

可在應用程式設定中選擇的啟動器圖示（預設**琥珀**，點按即套用到桌面）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="琥珀圖示"><br><sub><b>琥珀</b>（預設）</sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="靛藍圖示"><br><sub><b>靛藍</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="極光圖示"><br><sub><b>極光</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="鈦金圖示"><br><sub><b>鈦金</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="紫羅蘭圖示"><br><sub><b>紫羅蘭</b></sub></td>
  </tr>
</table>

</div>

---

## 主要功能

| 功能 | 說明 |
|---|---|
| **2 個快速設定圖磚** | `圈選搜尋 (CTS)`、`Gemini`。點按後通知面板收起並立即啟動。 |
| **首頁一鍵啟動** | 用首頁按鈕分別測試並啟動圈選搜尋與 Gemini。 |
| **長按（選用，預設關）** | 長按底部手勢列啟動圈選搜尋，長按電源鍵啟動 Gemini。只有開啟時 Breeno 記錄監視（前景服務）才運作，原始記錄不會儲存或傳送。 |
| **一鍵設定與原廠還原** | 設為 Google 預設助理、開啟螢幕讀取、停用/還原 Breeno。修改前的值自動備份到 `/data/adb/padcts/backup.env`，可用**還原原廠**還原。 |
| **便利功能** | 在最近使用應用程式中隱藏 PadCTS 的開關（預設關）、5 種應用程式圖示（琥珀·靛藍·極光·鈦金·紫羅蘭）、主題（自動/淺色/深色）、Liquid Glass 介面、6 種語言（한국어·English·中文·日本語·Русский·ไทย）、應用程式內更新（GitHub Releases、SHA-256 驗證）。 |
| **最少權限 · 0 個鉤子** | 不使用 Xposed·Vector·Zygisk·啟動器鉤子，只用 `su -c` 指令。 |

## 支援環境

| 項目 | 內容 |
|---|---|
| 裝置 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中國版）為準 |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 必須安裝並登入 Google 應用程式 · 暫時 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 權限 | 5 個（見下方摺疊） |
| 國際版 ROM | 基本功能（2 個圖磚·首頁一鍵啟動·su 呼叫·應用程式內更新）不需 Breeno 記錄監視即可使用 · 授權失敗時開啟開發者選項的'停用權限監控'（ColorOS 16+ 國際版為 'Disable system optimization'，可能只在英文介面顯示）後重試 |

## 安裝與使用

1. 從 [Releases](https://github.com/WaraGe/PadCTS/releases/latest) 下載 `PadCTS-2.0.1.apk` 並安裝。可用 `.sha256` 驗證完整性。
2. 準備暫時 root：啟動 Shizuku → 在 Shark-en 選擇 **Root manager → KernelSU** 後按 **[One-click root]**（確認 `DONE`）→ 在 KernelSU **超級使用者**中允許 PadCTS → 在 PadCTS 首頁按**重新檢查**。
3. 在 **SETUP** 依序按**設為 Google 預設助理**與**開啟螢幕讀取**，然後在首頁分別執行圈選搜尋與 Gemini 確認。
4. 要用長按：在平板**設定 → 系統導覽 → 手勢**中開啟‘長按手勢導覽列啟動 Breeno’→ 在 PadCTS 按**停用 Breeno** → 允許通知並開啟 **Breeno 記錄監視**。只用快速設定圖磚則不需要第 4 步。

<details>
<summary><b>準備與首次安裝（逐步）</b></summary>

| 準備 | 作用 | 連結 |
|---|---|---|
| Google 應用程式（必需） | 執行 CTS·Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 為 Shark-en 連線做準備（無線偵錯或 PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 暫時 root（**固定 v2.6.1** — 2.6.10 在平板安裝步驟卡住） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 授予 PadCTS 超級使用者權限（**固定 v3.3.1** — 禁止 v3.3.2 以上） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont（選用） | 變更系統字型 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. 在**設定 → 關於平板 → 版本號碼 7 次**開啟開發者選項並打開 **USB（或無線）偵錯**。安裝並登入 Google 應用程式。
2. 安裝 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS。出現 ColorOS 安全警告或滑動驗證時在平板畫面通過。**不要安裝 Zygisk Next · Vector · Ember。**
3. 啟動 Shizuku，在 Shark-en 確認 `authorized`，將 Root manager 選為 **KernelSU** 後按 **[One-click root]**，出現 `DONE` 即啟用 KernelSU 管理員。失敗時不要在同一次啟動中反覆，重開機後再試一次。
4. 在 KernelSU **[超級使用者]** 中允許 PadCTS，PadCTS STATUS 卡片的‘暫時 root (su)’顯示**允許**即準備完成。
5. 在 **SETUP**：**設為 Google 預設助理** → **開啟螢幕讀取** → 允許通知。要用長按則**停用 Breeno** → 開啟 TRIGGERS 的 **Breeno 記錄監視**。用 **[圈選搜尋測試]**、**[Gemini 測試]** 與快速設定圖磚確認。
6. 完整重開機後暫時 root 會被清除。應用程式與設定保留，用 Shark-en 重新 root 並在 KernelSU 允許 PadCTS 即可立即使用。

PC 上批次安裝多個應用程式，請參考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 的 Windows（含 Linux）指令。相同內容也在應用程式內 **GUIDE** 卡片中以 6 種語言提供。

</details>

<details>
<summary><b>新增快速設定圖磚 · 長按設定</b></summary>

**快速設定圖磚** — 從螢幕上方下拉展開快速設定，按**編輯**，把 <strong>圈選搜尋 (CTS)</strong> 與 **Gemini** 移到想要的位置並儲存。按下圖磚會收起面板並開啟所選功能。到這裡為止可以不動 Breeno。

**長按**

1. 在平板**設定 → 系統導覽 → 手勢**中開啟**長按手勢導覽列啟動 Breeno**。
2. 在 PadCTS 按**停用 Breeno**。手勢選項保持開啟，只停用 Breeno 應用程式，PadCTS 才能看到呼叫紀錄。
3. 允許 PadCTS 通知並開啟 **Breeno 記錄監視**，確認出現監視通知。
4. 開啟其他應用程式，分別長按底部列與電源鍵試試看。要停止監視，在應用程式或通知中按**關閉**。

開啟監視會預先啟動處理呼叫的助手以減少等待時間。原始記錄不會儲存或傳送。

</details>

<details>
<summary><b>不運作時 · 回到原本的設定</b></summary>

| 症狀 | 檢查內容 |
|---|---|
| 圖磚可用但底部列沒反應 | 確認手勢選項已開且 Breeno 狀態為‘已停用’。若為‘無’，請照下方復原步驟操作。 |
| 長時間鎖定後監視停止 | 在 ColorOS 中允許 PadCTS 背景活動與自動啟動，並從設定 → 電池的應用程式快速凍結（App Quick Freeze）中排除。重新開啟應用程式確認監視狀態與 root 權限。 |
| 關機重開後不運作 | 重新啟用暫時 root，確認 KernelSU 權限後開啟監視。不需重裝應用程式。 |
| 更新安裝被阻擋 | 在 UPDATE 卡片的 `[開啟設定]` 中允許 PadCTS 的‘安裝未知應用程式’。SHA-256 不一致時會停止安裝且不留下檔案。 |

**Breeno 顯示為‘無’時復原** — 在 PC 連接 ADB 後依序執行下面指令。第一行復原內建 Breeno，第二行在預設使用者中停用它。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

執行後在 PadCTS 按**重新檢查**並確認手勢選項。

**回到原本的設定** — 先關閉記錄監視，再選擇**還原原廠**。修改前的值備份在 `/data/adb/padcts/backup.env`。只關閉監視會保留 Google 預設助理與 Breeno 設定。

**須知**

- KernelSU 請維持 **v3.3.1**（v3.3.2 以上可能使軟重開機失效）。Breeno‘已停用’是正常狀態，不要刪除。
- 監視器與圖磚在螢幕點亮且解鎖時運作。與其他監視應用程式（OpdCTS 等）一起開會執行兩次，請只開一個。
- 不用 root 的替代方案請參考 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>常見問題</b></summary>

- **只用快速設定圖磚也要停用 Breeno 嗎？** 不需要。圖磚與首頁一鍵啟動可在 Breeno 保持原樣時使用。只有長按才需要停用 Breeno 並開啟記錄監視。
- **國際版 ROM 也能用嗎？** 基本功能（2 個圖磚·首頁一鍵啟動·su 呼叫·應用程式內更新）在國際版也能使用。授權失敗時請開啟開發者選項的'停用權限監控'。在 ColorOS 16.0.7+ 國際版改名為 'Disable system optimization' 且可能只在英文介面顯示：把系統語言切到 English，找到並開啟（'Turn on anyway'）後再切回。
- **關閉手勢選項會怎樣？** PadCTS 無法偵測呼叫紀錄，長按不運作。請保持手勢選項開啟，只停用 Breeno 應用程式。
- **可以刪除 Breeno 嗎？** 不可以。‘已停用’是正常狀態，不要刪除。若顯示為‘無’，用上面的復原指令還原。
- **關機重開後不運作了。** 暫時 root 被清除了。用 Shark-en 重新 root 並在 KernelSU 允許 PadCTS，即可無需重裝繼續使用。
- **能和其他圈選搜尋應用程式一起開嗎？** 與 OpdCTS 等其他監視應用程式一起開會執行兩次，請只開一個。
- **想不用 root 使用。** 請參考免 root 替代方案 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>權限與安全</b></summary>

- 只要求 **5 個權限** — 選用 Breeno 記錄監視用 3 個（`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`）與應用程式內更新用 2 個（`INTERNET`, `REQUEST_INSTALL_PACKAGES`）。沒有 `READ_LOGS`·`WRITE_SECURE_SETTINGS`·外部儲存·無障礙權限。
- `INTERNET` 只用於檢查與下載應用程式更新。指南連結用外部瀏覽器開啟，應用程式只下載 GitHub 最新發佈 JSON 與 APK·SHA-256 檔案。
- 更新檔案通過 SHA-256 驗證後才儲存到應用程式專用的 `cache/updates/`，私有 `UpdateProvider` 只以唯讀方式提供 `cache/updates/PadCTS-*.apk`。
- 只使用 `su`，鉤子為 0。原始記錄文字不會儲存或傳送到任何地方，只處理結構化事件類型。

</details>

<details>
<summary><b>文件 · 授權</b></summary>

- [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方軟體（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- 授權：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 以中國版 OPD2515（ColorOS 17）為準；國際版只確認了基本功能。國際版 ColorOS 16+ 授權失敗時，請開啟開發者選項的 'Disable system optimization'（停用權限監控，可能只在英文介面顯示）後重試。

</details>

## 更新紀錄

完整更新紀錄見 **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**。各版本說明在 `docs/releases/` 中。

## 授權

**GPL-3.0-only** · [LICENSE](../LICENSE) · 第三方軟體 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS 為各自所有者的商標，本專案與這些公司無關。
