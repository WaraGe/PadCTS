<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | **繁體中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS 圖示">

**只需暫時 root（`su`），在 OPPO Pad Mini（OPD2515 · ColorOS 17）上啟動圈選搜尋與 Gemini 的應用程式**

[**⬇ 下載最新版本（PadCTS-2.0.1.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [更新紀錄（Releases）](https://github.com/WaraGe/PadCTS/releases)

目前版本 **2.0.1**（versionCode 78） · 套件名稱 `dev.warage.padcts` · [詳細安裝指南](../GUIDE-v1.0.md)

</div>

---

## 主要功能

- **兩個快速設定圖磚** — `圈選搜尋 (CTS)`、`Gemini`。點一下收起面板並立即啟動對應功能。
- **首頁一鍵啟動** — 用首頁按鈕分別測試並執行圈選搜尋與 Gemini。
- **長按（選用，預設關閉）** — 長按底部手勢列啟動圈選搜尋，長按電源鍵啟動 Gemini。僅在開啟時執行 Breeno 日誌監視（前景服務），原始日誌不儲存、不上傳。
- **一鍵設定與原廠恢復** — 設為 Google 預設助理、開啟螢幕讀取、停用/恢復 Breeno。變更前的值自動備份到 `/data/adb/padcts/backup.env`，可用**恢復原廠**還原。
- **便利功能** — 從最近使用應用程式隱藏 PadCTS 的開關（預設關閉）、5 種應用程式圖示、六種語言（한국어·English·中文·日本語·Русский·ไทย）、應用程式內更新（GitHub Releases，驗證 SHA-256）。
- **最少權限 · 0 個鉤子** — 不使用 Xposed·Vector·Zygisk·啟動器鉤子，只用 `su -c` 指令。

## 支援環境

| 項目 | 內容 |
|---|---|
| 裝置 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中國版） |
| Android | Android 9.0 以上（minSdk 28） |
| 準備 | 必須安裝並登入 Google 應用程式 · 暫時 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 權限 | 5 個（見下方摺疊） |
| 國際版 ROM | 基本功能（兩個快速設定圖磚、首頁一鍵啟動、su 呼叫、應用程式內更新）不需 Breeno 日誌監視即可使用；如果授權失敗，請在開發者選項中開啟「Disable system optimization」（權限監控停用，國際版 ColorOS 16+，可能僅在英文介面顯示）後重新執行 |

## 安裝與使用

1. 從 [Releases](https://github.com/WaraGe/PadCTS/releases/latest) 下載 `PadCTS-2.0.1.apk` 並安裝。可用 `.sha256` 驗證完整性。
2. 準備暫時 root：啟動 Shizuku → 在 Shark-en 選擇 **Root manager → KernelSU** 後按 **[One-click root]**（確認 `DONE`）→ 在 KernelSU **超級使用者**中允許 PadCTS → 在 PadCTS 首頁按**再次檢查**。
3. 在 PadCTS 的 **SETUP** 中依序按 **設為 Google 預設助理** 和 **開啟螢幕讀取**，然後在首頁分別執行圈選搜尋與 Gemini 確認。
4. 若要使用長按：在平板 **設定 → 系統導覽 → 手勢**中開啟「長按手勢導覽列啟動 Breeno」→ 在 PadCTS 按 **停用 Breeno** → 允許通知並開啟 **Breeno 日誌監視**。只用快速設定圖磚則不需第 4 步。

<details>
<summary><b>準備與首次安裝（分步）</b></summary>

| 準備 | 作用 | 連結 |
|---|---|---|
| Google 應用程式（必需） | 執行 CTS 與 Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 準備 Shark-en 連線（無線偵錯或 PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 暫時 root（**固定 v2.6.1** — 2.6.10 在平板安裝階段卡住） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 對 PadCTS 授予超級使用者權限（**固定 v3.3.1** — 禁止升到 v3.3.2 以上） | |
| PadFont（選用） | 更改系統字型 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. 在**設定 → 平板資訊 → 連點版本號 7 次**開啟開發人員選項，並開啟 **USB（或無線）偵錯**。安裝並登入 Google 應用程式。
2. 安裝 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1 與 PadCTS。出現 ColorOS 安全警告或滑動驗證時在平板畫面上通過。**不要安裝 Zygisk Next · Vector · Ember。**
3. 啟動 Shizuku，在 Shark-en 確認 `authorized`，將 Root manager 選為 **KernelSU** 後按 **[One-click root]** → 日誌出現 `DONE` 即啟用 KernelSU 管理員。失敗時不要在同一次開機中反覆按，重開機後再試一次。
4. 在 KernelSU **[超級使用者]** 中允許 PadCTS，PadCTS STATUS 卡片顯示暫時 root (su) 為**已允許**即可。
5. 在 **SETUP** 按 **設為 Google 預設助理** → **開啟螢幕讀取** → 允許通知。要使用長按，按 **停用 Breeno** → 開啟 TRIGGERS 中的 **Breeno 日誌監視**。用 **[測試圈選搜尋]**、**[測試 Gemini]** 與快速設定圖磚確認。
6. 完整重開機後暫時 root 失效，但應用程式與設定仍保留——用 Shark-en 重新 root 並在 KernelSU 允許 PadCTS 即可立即使用。

從 PC 一次安裝多個應用程式，請參考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 中的 Windows（含 Linux）指令。相同內容以六種語言放在應用程式內 **GUIDE** 卡片中。

</details>

<details>
<summary><b>新增快速設定圖磚 · 長按設定</b></summary>

**快速設定圖磚** — 從螢幕上方下拉展開快速設定並按 **編輯**，把 **圈選搜尋 (CTS)** 與 **Gemini** 移到想要的位置儲存。點擊圖磚後收起面板並開啟所選功能。只用這些就可以讓 Breeno 保持原樣。

**長按**

1. 在平板 **設定 → 系統導覽 → 手勢**中開啟 **長按手勢導覽列啟動 Breeno**。
2. 在 PadCTS 按 **停用 Breeno**。保持手勢選項開啟、只停用 Breeno 應用程式，PadCTS 才能偵測到呼叫紀錄。
3. 允許 PadCTS 通知並開啟 **Breeno 日誌監視**，確認監視通知出現。
4. 開啟其他應用程式分別長按底部手勢列與電源鍵。要停止監視，在應用程式或通知中按 **關閉**。

開啟監視後會預先啟動處理呼叫的助手以減少等待時間。原始日誌不儲存、不上傳。

</details>

<details>
<summary><b>無法正常運作時 · 恢復原始設定</b></summary>

| 症狀 | 檢查內容 |
|---|---|
| 圖磚可用但底部手勢列無反應 | 確認手勢選項已開啟且 Breeno 狀態為「已停用」。若顯示「無」，依下方恢復步驟操作。 |
| 長時間休眠後監視停止 | 在 ColorOS 中允許 PadCTS 的背景活動與自啟動，並在 設定 → 電池 的應用程式快速凍結(App Quick Freeze)中排除它。重新開啟應用程式檢查監視狀態與 root 權限。 |
| 關機再開機後無法運作 | 重新啟用暫時 root，檢查 KernelSU 權限後開啟監視。不需重新安裝。 |
| 更新安裝被封鎖 | 在 UPDATE 卡片按 `[開啟設定]`，允許 PadCTS 的「安裝未知應用程式」。SHA-256 不一致時會停止安裝且不留檔案。 |

**Breeno 顯示「無」時恢復** — 在 PC 上確認 ADB 連線後依序執行下列指令。第一條恢復內建 Breeno，第二條在主使用者中停用它。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

執行後在 PadCTS 按 **再次檢查** 並確認手勢選項。

**恢復原始設定** — 先關閉日誌監視，再選擇 **恢復原廠**。變更前的值備份在 `/data/adb/padcts/backup.env`。只關閉監視時，Google 預設助理與 Breeno 設定保持不變。

**須知**

- 請將 KernelSU 保持為 **v3.3.1**（v3.3.2 以上可能破壞軟重開機）。Breeno 為「已停用」是正常狀態，不要解除安裝。
- 監視器與圖磚在螢幕點亮並解鎖時工作。同時開啟其他監視應用程式（OpdCTS 等）可能執行兩次，請只開一個。
- 不想 root 時，可參考免 root 替代方案 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>權限與安全</b></summary>

- 請求的權限正好 **5 個** — 選用 Breeno 日誌監視 3 個（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）與應用程式內更新 2 個（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。沒有 `READ_LOGS`、`WRITE_SECURE_SETTINGS`、外部儲存或無障礙權限。
- `INTERNET` 僅用於檢查與下載應用程式更新。指南連結用外部瀏覽器開啟，應用程式只下載 GitHub 最新發佈 JSON 與 APK·SHA-256 檔案。
- 更新檔案只有在 SHA-256 驗證通過後才寫入應用程式專用的 `cache/updates/`，非公開的 `UpdateProvider` 只以唯讀方式提供 `cache/updates/PadCTS-*.apk`。
- 只使用 `su`，鉤子為 0 個。原始日誌文字不儲存、不傳送，只處理結構化的事件種類。

</details>

<details>
<summary><b>文件 · 授權</b></summary>

- [詳細安裝指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方軟體聲明](../THIRD_PARTY_NOTICES.md)
- 授權：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 以中國版 OPD2515（ColorOS 17）為基準的最終穩定版本；在國際版 ROM 上只確認了基本功能。國際版 ColorOS 16+ 若授權失敗，請在開發者選項中開啟「Disable system optimization」（可能僅在英文介面顯示）後重新執行。

</details>

## 更新紀錄

完整更新紀錄見 **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**。
