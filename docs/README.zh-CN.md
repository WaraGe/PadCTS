<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS 图标">

**只需临时 root（`su`），在 OPPO Pad Mini（OPD2515 · ColorOS 17）上启动即圈即搜与 Gemini 的应用**

[**⬇ 下载最新版本（PadCTS-2.0.1.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [更新记录（Releases）](https://github.com/WaraGe/PadCTS/releases)

当前版本 **2.0.1**（versionCode 78） · 包名 `dev.warage.padcts` · [详细安装指南](../GUIDE-v1.0.md)

</div>

---

## 主要功能

- **两个快捷设置磁贴** — `即圈即搜 (CTS)`、`Gemini`。点击后收起面板并立即启动对应功能。
- **首页一键启动** — 在首页按钮分别测试并运行即圈即搜和 Gemini。
- **长按（可选，默认关）** — 长按底部手势条启动即圈即搜，长按电源键启动 Gemini。仅在开启时运行 Breeno 日志监视（前台服务），原始日志不保存、不上传。
- **一键设置与原厂恢复** — 设为 Google 默认助手、开启屏幕读取、停用/恢复 Breeno。更改前的值自动备份到 `/data/adb/padcts/backup.env`，可用**恢复原厂**还原。
- **便利功能** — 从最近任务中隐藏 PadCTS 的开关（默认关）、5 种应用图标、六种语言（한국어·English·中文·日本語·Русский·ไทย）、应用内更新（GitHub Releases，校验 SHA-256）。
- **最少权限 · 0 个钩子** — 不使用 Xposed·Vector·Zygisk·启动器钩子，仅用 `su -c` 命令。

## 支持环境

| 项目 | 内容 |
|---|---|
| 设备 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版） |
| Android | Android 9.0 以上（minSdk 28） |
| 准备 | 必须安装并登录 Google 应用 · 临时 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 权限 | 5 个（见下方折叠） |
| 国际版 ROM | 基本功能（两个快捷设置磁贴、首页一键启动、su 调用、应用内更新）无需 Breeno 日志监视即可使用；如果授权失败，请在开发者选项中开启「Disable system optimization」（权限监控停用，国际版 ColorOS 16+，可能仅在英文界面显示）后重新运行 |

## 安装与使用

1. 从 [Releases](https://github.com/WaraGe/PadCTS/releases/latest) 下载 `PadCTS-2.0.1.apk` 并安装。可用 `.sha256` 校验完整性。
2. 准备临时 root：启动 Shizuku → 在 Shark-en 选择 **Root manager → KernelSU** 后点 **[One-click root]**（确认 `DONE`）→ 在 KernelSU **超级用户**中允许 PadCTS → 在 PadCTS 首页点**再次检查**。
3. 在 PadCTS 的 **SETUP** 中依次点 **设为 Google 默认助手** 和 **开启屏幕读取**，然后在首页分别运行即圈即搜和 Gemini 确认。
4. 若要使用长按：在平板 **设置 → 系统导航 → 手势**中开启「长按手势导航条激活 Breeno」→ 在 PadCTS 点 **停用 Breeno** → 允许通知并开启 **Breeno 日志监视**。只用快捷设置磁贴则无需第 4 步。

<details>
<summary><b>准备与首次安装（分步）</b></summary>

| 准备 | 作用 | 链接 |
|---|---|---|
| Google 应用（必需） | 运行 CTS 与 Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 准备 Shark-en 连接（无线调试或 PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 临时 root（**固定 v2.6.1** — 2.6.10 在平板安装阶段卡住） | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 对 PadCTS 授予超级用户权限（**固定 v3.3.1** — 禁止升到 v3.3.2 以上） | |
| PadFont（可选） | 更改系统字体 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. 在**设置 → 平板信息 → 连点版本号 7 次**打开开发者选项，并开启 **USB（或无线）调试**。安装并登录 Google 应用。
2. 安装 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1 和 PadCTS。出现 ColorOS 安全警告或滑动验证时在平板屏幕上通过。**不要安装 Zygisk Next · Vector · Ember。**
3. 启动 Shizuku，在 Shark-en 确认 `authorized`，将 Root manager 选为 **KernelSU** 后点 **[One-click root]** → 日志出现 `DONE` 即激活 KernelSU 管理器。失败时不要在同一次开机中反复点，重启后再试一次。
4. 在 KernelSU **[超级用户]** 中允许 PadCTS，PadCTS STATUS 卡片显示临时 root (su) 为**已允许**即可。
5. 在 **SETUP** 点 **设为 Google 默认助手** → **开启屏幕读取** → 允许通知。要使用长按，点 **停用 Breeno** → 开启 TRIGGERS 中的 **Breeno 日志监视**。用 **[测试即圈即搜]**、**[测试 Gemini]** 和快捷设置磁贴确认。
6. 完全重启后临时 root 失效，但应用和设置仍保留——用 Shark-en 重新 root 并在 KernelSU 允许 PadCTS 即可立即使用。

从 PC 一次安装多个应用，请参考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 中的 Windows（含 Linux）命令。相同内容以六种语言放在应用内 **GUIDE** 卡片中。

</details>

<details>
<summary><b>添加快捷设置磁贴 · 长按设置</b></summary>

**快捷设置磁贴** — 从屏幕上方下拉展开快捷设置并点 **编辑**，把 **即圈即搜 (CTS)** 和 **Gemini** 移到想要的位置保存。点击磁贴后收起面板并打开所选功能。只用这些就可以让 Breeno 保持原样。

**长按**

1. 在平板 **设置 → 系统导航 → 手势**中开启 **长按手势导航条激活 Breeno**。
2. 在 PadCTS 点 **停用 Breeno**。保持手势选项开启、只停用 Breeno 应用，PadCTS 才能检测到调用记录。
3. 允许 PadCTS 通知并开启 **Breeno 日志监视**，确认监视通知出现。
4. 打开其他应用分别长按底部手势条和电源键。要停止监视，在应用或通知中点 **关闭**。

开启监视后会预先启动处理调用的助手以减少等待时间。原始日志不保存、不上传。

</details>

<details>
<summary><b>无法正常工作时 · 恢复原始设置</b></summary>

| 症状 | 检查内容 |
|---|---|
| 磁贴可用但底部手势条无反应 | 确认手势选项已开启且 Breeno 状态为“已停用”。若显示“无”，按下方恢复步骤操作。 |
| 长时间休眠后监视停止 | 在 ColorOS 中允许 PadCTS 的后台活动与自启动，并在 设置 → 电池 的应用快速冻结(App Quick Freeze)中排除它。重新打开应用检查监视状态与 root 权限。 |
| 关机再开机后无法运行 | 重新启用临时 root，检查 KernelSU 权限后开启监视。无需重新安装。 |
| 更新安装被阻止 | 在 UPDATE 卡片点 `[打开设置]`，允许 PadCTS 的“安装未知应用”。SHA-256 不一致时会停止安装且不留下文件。 |

**Breeno 显示“无”时恢复** — 在 PC 上确认 ADB 连接后依次执行下列命令。第一条恢复内置 Breeno，第二条在主用户中停用它。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

执行后在 PadCTS 点 **再次检查** 并确认手势选项。

**恢复原始设置** — 先关闭日志监视，再选择 **恢复原厂**。更改前的值备份在 `/data/adb/padcts/backup.env`。只关闭监视时，Google 默认助手与 Breeno 设置保持不变。

**须知**

- 请把 KernelSU 保持为 **v3.3.1**（v3.3.2 以上可能破坏软重启）。Breeno 为“已停用”是正常状态，不要卸载。
- 监视器与磁贴在屏幕点亮并解锁时工作。同时开启其他监视应用（OpdCTS 等）可能执行两次，请只开一个。
- 不想 root 时，可参考免 root 替代方案 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>权限与安全</b></summary>

- 请求的权限正好 **5 个** — 可选 Breeno 日志监视 3 个（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）与应用内更新 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。没有 `READ_LOGS`、`WRITE_SECURE_SETTINGS`、外部存储或无障碍权限。
- `INTERNET` 仅用于检查和下载应用更新。指南链接用外部浏览器打开，应用只下载 GitHub 最新发布 JSON 与 APK·SHA-256 文件。
- 更新文件只有在 SHA-256 校验通过后才写入应用专用的 `cache/updates/`，非公开的 `UpdateProvider` 只以只读方式提供 `cache/updates/PadCTS-*.apk`。
- 只使用 `su`，钩子为 0 个。原始日志文本不保存、不传输，只处理结构化的事件种类。

</details>

<details>
<summary><b>文档 · 许可证</b></summary>

- [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方软件声明](../THIRD_PARTY_NOTICES.md)
- 许可证：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 以中国版 OPD2515（ColorOS 17）为基准的最终稳定版本；在国际版 ROM 上只确认了基本功能。国际版 ColorOS 16+ 若授权失败，请在开发者选项中开启「Disable system optimization」（可能仅在英文界面显示）后重新运行。

</details>

## 更新记录

完整更新记录见 **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**。
