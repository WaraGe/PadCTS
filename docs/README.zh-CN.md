<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | **简体中文** | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS 图标">

**在 OPPO Pad Mini（OPD2515 · ColorOS 17）上仅用临时 root（`su`）运行圈选搜索与 Gemini 的应用**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ 下载最新版本（PadCTS-2.0.2.apk）**](https://github.com/WaraGe/PadCTS/releases/latest) · [更新记录（Releases）](https://github.com/WaraGe/PadCTS/releases) · [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md)

当前版本 **2.0.2**（versionCode 79） · 包名 `dev.warage.padcts` · [详细安装指南](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### 5 种应用图标

可在应用设置中选择的启动器图标（默认**琥珀**，点按即应用到桌面）。

<table>
  <tr>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="琥珀图标"><br><sub><b>琥珀</b>（默认）</sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="靛蓝图标"><br><sub><b>靛蓝</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="极光图标"><br><sub><b>极光</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="钛金图标"><br><sub><b>钛金</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="紫罗兰图标"><br><sub><b>紫罗兰</b></sub></td>
  </tr>
</table>

</div>

---

## 主要功能

| 功能 | 说明 |
|---|---|
| **2 个快捷设置磁贴** | `圈选搜索 (CTS)`、`Gemini`。点按后通知面板收起并立即启动。 |
| **首页一键启动** | 用首页按钮分别测试并启动圈选搜索和 Gemini。 |
| **长按（可选，默认关）** | 长按底部手势条启动圈选搜索，长按电源键启动 Gemini。只有开启时 Breeno 日志监视（前台服务）才运行，原始日志不会保存或发送。 |
| **一键设置与原厂恢复** | 设为 Google 默认助手、开启屏幕读取、停用/恢复 Breeno。修改前的值自动备份到 `/data/adb/padcts/backup.env`，可用**恢复原厂**还原。 |
| **便捷功能** | 在最近任务中隐藏 PadCTS 的开关（默认关）、5 种应用图标（琥珀·靛蓝·极光·钛金·紫罗兰）、主题（自动/浅色/深色）、Liquid Glass 界面、6 种语言（한국어·English·中文·日本語·Русский·ไทย）、应用内更新（GitHub Releases、SHA-256 校验）。 |
| **最少权限 · 0 个钩子** | 不使用 Xposed·Vector·Zygisk·启动器钩子，只用 `su -c` 命令。 |

## 支持环境

| 项目 | 内容 |
|---|---|
| 设备 | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01（中国版）为准 |
| Android | Android 9.0 以上（minSdk 28） |
| 准备 | 必须安装并登录 Google 应用 · 临时 root（Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**） |
| 权限 | 5 个（见下方折叠） |
| 国际版 ROM | 基本功能（2 个磁贴·首页一键启动·su 调用·应用内更新）无需 Breeno 日志监视即可使用 · 授权失败时打开开发者选项的'停用权限监控'（ColorOS 16+ 国际版为 'Disable system optimization'，可能只在英文界面显示）后重试 |

## 安装与使用

1. 从 [Releases](https://github.com/WaraGe/PadCTS/releases/latest) 下载 `PadCTS-2.0.2.apk` 并安装。可用 `.sha256` 校验完整性。
2. 准备临时 root：启动 Shizuku → 在 Shark-en 选择 **Root manager → KernelSU** 后点 **[One-click root]**（确认 `DONE`）→ 在 KernelSU **超级用户**中允许 PadCTS → 在 PadCTS 首页点**重新检查**。
3. 在 **SETUP** 依次点**设为 Google 默认助手**与**开启屏幕读取**，然后在首页分别运行圈选搜索和 Gemini 确认。
4. 要用长按：在平板**设置 → 系统导航 → 手势**中打开‘长按手势引导条激活 Breeno’→ 在 PadCTS 点**停用 Breeno** → 允许通知并打开 **Breeno 日志监视**。只用快捷设置磁贴则不需要第 4 步。

<details>
<summary><b>准备与首次安装（分步）</b></summary>

| 准备 | 作用 | 链接 |
|---|---|---|
| Google 应用（必需） | 运行 CTS·Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | 为 Shark-en 连接做准备（无线调试或 PC ADB） | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | 临时 root（**固定 v2.6.1** — 2.6.10 在平板安装步骤卡住） | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | 授予 PadCTS 超级用户权限（**固定 v3.3.1** — 禁止 v3.3.2 以上） | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont（可选） | 更改系统字体 | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. 在**设置 → 关于平板 → 版本号 7 次**开启开发者选项并打开 **USB（或无线）调试**。安装并登录 Google 应用。
2. 安装 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS。出现 ColorOS 安全警告或滑动验证时在平板画面通过。**不要安装 Zygisk Next · Vector · Ember。**
3. 启动 Shizuku，在 Shark-en 确认 `authorized`，将 Root manager 选为 **KernelSU** 后点 **[One-click root]**，出现 `DONE` 即激活 KernelSU 管理器。失败时不要在同一次启动中反复，重启后再试一次。
4. 在 KernelSU **[超级用户]** 中允许 PadCTS，PadCTS STATUS 卡片的‘临时 root (su)’显示**允许**即准备完成。
5. 在 **SETUP**：**设为 Google 默认助手** → **开启屏幕读取** → 允许通知。要用长按则**停用 Breeno** → 打开 TRIGGERS 的 **Breeno 日志监视**。用 **[圈选搜索测试]**、**[Gemini 测试]** 和快捷设置磁贴确认。
6. 完全重启后临时 root 会被清除。应用与设置保留，用 Shark-en 重新 root 并在 KernelSU 允许 PadCTS 即可立即使用。

PC 上批量安装多个应用，请参考 [GUIDE-v1.0.md](../GUIDE-v1.0.md) 的 Windows（含 Linux）命令。相同内容也在应用内 **GUIDE** 卡片中以 6 种语言提供。

</details>

<details>
<summary><b>添加快捷设置磁贴 · 长按设置</b></summary>

**快捷设置磁贴** — 从屏幕上方下拉展开快捷设置，点**编辑**，把 <strong>圈选搜索 (CTS)</strong> 和 **Gemini** 移到想要的位置并保存。点按磁贴会收起面板并打开所选功能。到这里为止可以不碰 Breeno。

**长按**

1. 在平板**设置 → 系统导航 → 手势**中打开**长按手势引导条激活 Breeno**。
2. 在 PadCTS 点**停用 Breeno**。手势选项保持开启，只停用 Breeno 应用，PadCTS 才能看到调用记录。
3. 允许 PadCTS 通知并打开 **Breeno 日志监视**，确认出现监视通知。
4. 打开其他应用，分别长按底部条和电源键试一下。要停止监视，在应用或通知中点**关闭**。

开启监视会预先启动处理调用的助手以减少等待时间。原始日志不会保存或发送。

</details>

<details>
<summary><b>不工作时 · 回到原来的设置</b></summary>

| 症状 | 检查内容 |
|---|---|
| 磁贴可用但底部条没反应 | 确认手势选项已开且 Breeno 状态为‘已停用’。若为‘无’，请按下方恢复步骤操作。 |
| 长时间锁屏后监视停止 | 在 ColorOS 中允许 PadCTS 后台活动和自启动，并从设置 → 电池的应用快速冻结（App Quick Freeze）中排除。重新打开应用确认监视状态与 root 权限。 |
| 关机重启后不工作 | 重新启用临时 root，确认 KernelSU 权限后打开监视。无需重装应用。 |
| 更新安装被阻止 | 在 UPDATE 卡片的 `[打开设置]` 中允许 PadCTS 的‘安装未知应用’。SHA-256 不一致时会停止安装且不留下文件。 |

**Breeno 显示为‘无’时恢复** — 在 PC 连接 ADB 后按顺序执行下面命令。第一行恢复内置 Breeno，第二行在默认用户中停用它。

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

执行后在 PadCTS 点**重新检查**并确认手势选项。

**回到原来的设置** — 先关闭日志监视，再选择**恢复原厂**。修改前的值备份在 `/data/adb/padcts/backup.env`。只关闭监视会保留 Google 默认助手和 Breeno 设置。

**须知**

- KernelSU 请保持 **v3.3.1**（v3.3.2 以上可能使软重启失效）。Breeno‘已停用’是正常状态，不要删除。
- 监视器与磁贴在屏幕点亮且解锁时工作。与其他监视应用（OpdCTS 等）一起开会执行两次，请只开一个。
- 不用 root 的替代方案请参考 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>常见问题</b></summary>

- **只用快捷设置磁贴也要停用 Breeno 吗？** 不需要。磁贴和首页一键启动可以在 Breeno 保持原样时使用。只有长按才需要停用 Breeno 并开启日志监视。
- **国际版 ROM 也能用吗？** 基本功能（2 个磁贴·首页一键启动·su 调用·应用内更新）在国际版也能使用。授权失败时请打开开发者选项的'停用权限监控'。在 ColorOS 16.0.7+ 国际版改名为 'Disable system optimization' 且可能只在英文界面显示：把系统语言切到 English，找到并打开（'Turn on anyway'）后再切回。
- **关闭手势选项会怎样？** PadCTS 无法检测调用记录，长按不工作。请保持手势选项开启，只停用 Breeno 应用。
- **可以删除 Breeno 吗？** 不可以。‘已停用’是正常状态，不要删除。若显示为‘无’，用上面的恢复命令还原。
- **关机重启后不工作了。** 临时 root 被清除了。用 Shark-en 重新 root 并在 KernelSU 允许 PadCTS，即可无需重装继续使用。
- **能和其他圈选搜索应用一起开吗？** 与 OpdCTS 等其他监视应用一起开会执行两次，请只开一个。
- **想不用 root 使用。** 请参考无 root 替代方案 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。

</details>

<details>
<summary><b>权限与安全</b></summary>

- 只申请 **5 个权限** — 可选 Breeno 日志监视用 3 个（`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`）与应用内更新用 2 个（`INTERNET`, `REQUEST_INSTALL_PACKAGES`）。没有 `READ_LOGS`·`WRITE_SECURE_SETTINGS`·外部存储·无障碍权限。
- `INTERNET` 只用于检查与下载应用更新。指南链接用外部浏览器打开，应用只下载 GitHub 最新发布 JSON 与 APK·SHA-256 文件。
- 更新文件通过 SHA-256 校验后才保存到应用专用的 `cache/updates/`，私有 `UpdateProvider` 只以只读方式提供 `cache/updates/PadCTS-*.apk`。
- 只使用 `su`，钩子为 0。原始日志文本不会保存或发送到任何地方，只处理结构化事件类型。

</details>

<details>
<summary><b>文档 · 许可证</b></summary>

- [详细安装指南（GUIDE-v1.0.md）](../GUIDE-v1.0.md) · [第三方软件（THIRD_PARTY_NOTICES.md）](../THIRD_PARTY_NOTICES.md)
- 许可证：**GPL-3.0-only**（[LICENSE](../LICENSE)）
- 以中国版 OPD2515（ColorOS 17）为准；国际版只确认了基本功能。国际版 ColorOS 16+ 授权失败时，请打开开发者选项的 'Disable system optimization'（停用权限监控，可能只在英文界面显示）后重试。

</details>

## 更新记录

完整更新记录见 **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**。各版本说明在 `docs/releases/` 中。

## 许可证

**GPL-3.0-only** · [LICENSE](../LICENSE) · 第三方软件 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android、OPPO、OPPO Pad Mini、ColorOS 为各自所有者的商标，本项目与这些公司无关。
