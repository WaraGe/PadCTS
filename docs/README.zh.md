<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadCTS 图标" style="border-radius:24px;">
</p>

**v1.3.3** · **调用未执行（冷却/锁定/屏幕关闭）后的再次对比 + 两次探测均为 `no_focus` 时的尝试次数 + AppUpdater 2048 字 URL 上限、真实 GitHub 302 `Location` 与精确资产主机 + 标签栏拖动起始重复触感修复 + 透明度草稿整理 + 3 项审计修复** — 只有因调用未执行而失败的对比（`cooldown`/`lock`/`screen_off`）才会在同一次练习中显示 **[再次对比]**；0.7 秒与 1.4 秒两次探测都返回 `no_focus` 时显示尝试次数（第 10 个字段 `probeNoFocus`）。`AppUpdater` 的所有 URL 校验使用 `DOWNLOAD_URL_MAX = 2048`，并以真实 GitHub 发布 302 `Location`（约 941 字的签名查询）实时验证通过，下载主机只允许精确匹配 `objects.githubusercontent.com` 与 `release-assets.githubusercontent.com`。水晶玻璃标签栏在开始拖动的首个 MOVE 跳过边界触感（不再与抓取触感重复 `CLOCK_TICK`），无限坐标一律按失败关闭处理。透明度 % 草稿先 trim 再截到 4 字，拒绝 `-0`/`-000`，恢复草稿不会调用应用回调。审计修复：前置拒绝失败不再启动 2.5 秒冷却、`Lang.format` 单次扫描替换、发布检查异常时记录失败时间。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.3 发布说明](releases/v1.3.3.md)。v1.3.2 的画面打开判定（优先 `mCurrentFocus`）、对比失败原因代码（`cmp_fail_*`）、长发布说明折叠/展开与签名密钥指纹（`baebebd3…66fdff`）、v1.3.1 的标签栏边界触感修复、对比提示与草稿保留，以及 v1.3.0 的判定练习→实际调用对比与数字草稿保留均保留。v1.2.6 的全体半透明水晶玻璃标签栏与 v1.2.5 的 UI/UX 改版、分步诊断也保留。

长按底部手势条启动“圈定即搜”，长按电源键打开 Gemini。也可以使用快捷设置磁贴，保留按键原有功能。仅长按操作需要监听 Breeno 日志。应用需要临时 root 权限。

## 准备（官方链接）

| 准备物 | 下载 / 链接 · 备注 |
| --- | --- |
| Google 应用<br>必需 | [Play 商店](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox)<br>安装并登录。CTS 与 Gemini 通过它调用。 |
| Shizuku<br>必需 | [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play 商店](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)<br>Shark-en 获取 root 时需要。 |
| KernelSU<br>必需 | [v3.3.1 固定](https://github.com/tiann/KernelSU/releases/tag/v3.3.1)<br>⚠️ **不要更新到 v3.3.2 以上**（内核 LKM 版本不匹配可能导致软重启失效） |
| Shark-en（临时 root）<br>必需 | [v2.6.1 固定](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1)<br>DCInside 原帖确认版本：**v2.6.1（固定）** — v2.6.10 会在平板安装步骤卡住 |
| PadCTS<br>必需 | [最新发布](https://github.com/WaraGe/PadCTS/releases/latest)<br>本应用 |
| PadFont（配套应用）<br>可选 | [最新](https://github.com/WaraGe/PadFont/releases/latest)<br>需要更改系统字体时 |
| OPD2515_CST<br>可选 | [GitHub](https://github.com/JngVedere/OPD2515_CST)<br>免 root 的替代方案 |
| 参考原帖<br>— | [DCInside 原始指南](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)<br>OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB<br>PC 安装时 | [Google 官方 platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip)<br>一键脚本会自动下载。 |

## 手动安装 — 在平板上逐步操作

> 第一次使用也可以按顺序照做。应用内 **GUIDE · 新手详细指南** 卡片有相同内容，快捷链接按钮会在浏览器中打开官方页面。

### 第 1 步 · 准备
设置 → 关于平板 → 连点版本号 7 次开启开发者选项，打开 USB 调试（或无线调试）。安装 Google 应用并登录。

### 第 2 步 · 安装应用
安装 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1、PadCTS。若平板屏幕出现 ColorOS 安全警告或滑动验证，请在屏幕上直接通过。**不要安装 Zygisk Next · Vector · Ember。**

### 第 3 步 · 临时 root（Shark-en → KernelSU）
启动 Shizuku，在 Shark-en 中确认 Shizuku 连接（authorized），把 Root manager 选为 KernelSU 并点按 **[One-click root]**。日志出现 `DONE` 且 KernelSU 管理器激活即完成。若失败，**不要在同一次启动中反复点按**，重启后只再试一次。

### 第 4 步 · 允许 PadCTS 超级用户
在 KernelSU 管理器的 **[超级用户]** 选项卡中允许 PadCTS。PadCTS STATUS 卡片中 `临时 root（su）` 变为**已允许**即准备完成。

### 第 5 步 · PadCTS 设置与验证
在 SETUP 中点按 **[设为默认 Google 助理]** 和 **[开启屏幕读取]**，并允许通知权限。要使用长按底部导航栏和电源键，请点按 **[停用 Breeno]**，再在 TRIGGERS 中开启 **Breeno 日志监视**（可选）。用 **[测试即圈即搜]**、**[测试 Gemini]** 和快捷设置磁贴（'即圈即搜 (CTS)'、'Gemini'）确认动作。

### 第 6 步 · 完全重启后重新开启
临时 root 在完全重启后会失效。应用和设置都会保留，只需用 Shark-en 重新临时 root 并在 KernelSU 中允许 PadCTS，即可马上继续使用。更改设置时请使用 **软重启（Soft Reboot）** 而不是普通重启。

## 常见问题 · 注意事项

<div align="left">

- **不要把 KernelSU 更新到 v3.3.2 以上。** 建议保持 v3.3.1。
- **Breeno 被停用是正常的。** 不要卸载，只停用。若显示“不存在（已删除）”，先用上面的命令恢复再停用。
- **底部导航栏无反应时**，确认 **设置 → 系统导航 → 手势 → “长按手势引导栏以激活 Breeno”** 已开启。
- **完全重启后 root 和日志监视都会关闭。** 用 Shark-en 重新临时 root 后重新开启监视。
- **从最近任务隐藏** — 在设置标签页 RECENTS 卡片中切换。
- **更新安装被阻止时**，点 UPDATE 卡片的 `[打开设置]` 为 PadCTS 允许“安装未知应用”。SHA-256 不匹配时会中止安装且不保留文件。
- **不想 root？** 见 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。
- **与其他监视应用（如 OpdCTS）同时开启** 可能执行两次，只开一个。
- **监视和磁贴只在屏幕开启且已解锁时工作。**
- **若监视在后台停止**，检查 PadCTS 的电池优化/自动启动。 若仍经常中断，请在 设置 → 电池 中关闭 PadCTS 的**应用快速冻结（App Quick Freeze）**。若 ColorOS 通过 `com.oplus.athena` 冻结应用，可执行 `adb shell pm disable-user --user 0 com.oplus.athena`（内存扩展与最近任务一键清理会同时失效；恢复：`adb shell pm enable com.oplus.athena`）。

</div>

## 权限 · 安全

<div align="left">

- 恰好请求 **5 个权限**：可选的 Breeno 日志监视用 3 个（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ 应用内更新用 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。
- **`INTERNET` 只用于检查并下载应用更新。** GUIDE 链接仍用 `Intent.ACTION_VIEW` 打开外部浏览器；应用只下载 GitHub 最新发布 JSON 与 APK、SHA-256 文件。没有 `READ_LOGS`、`WRITE_SECURE_SETTINGS`、外部存储或无障碍权限。
- **更新文件只有在 SHA-256 校验通过后**才写入应用私有的 `cache/updates/`；非导出 `UpdateProvider`（exported=false）只读提供 `cache/updates/PadCTS-*.apk`。无权限时引导到 设置 → 安装未知应用，允许后打开 `ACTION_VIEW`。
- **仅 `su` · 0 个钩子。** root 仅用于 `su -c` 命令。
- 不会保存或外传任何日志内容，只处理结构化的事件类型。

</div>

<details>
<summary>设置 · Windows</summary>

用 **USB 把平板连接到 PC** 并打开 **USB 调试**，然后运行下面任意一行。

**PowerShell 5.1+（推荐）**

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

</div>

**Windows 命令提示符（CMD）**

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

</div>

脚本会做的事：

<div align="left">

1. 若没有 `adb`，自动下载 Google 官方 `platform-tools-latest-windows.zip` 并解压到 `%LOCALAPPDATA%\PadTools\platform-tools`。
2. 用 `adb devices` 等待设备连接，遇到 `unauthorized` 时提示在平板上点按 [允许 USB 调试] 弹窗。
3. 检查 **Google 应用**（`com.google.android.googlequicksearchbox`），缺失时自动在平板上打开 Play 商店（`market://details?id=…`）并等待安装。
4. 用 GitHub REST API 下载并 `adb install -r` 安装 **KernelSU v3.3.1**（固定标签）、**最新 Shizuku**、**Shark-en v2.6.1**（固定标签）、**最新 PadCTS**（含预发布，`/releases?per_page=10`）。安装前会输出一行提示：平板屏幕出现 ColorOS 安全警告或滑动验证时，请在屏幕上直接通过。加 `-InstallPadFont` 可同时安装 PadFont。
5. **可选 ADB 设置**（经 Y/N 确认）：Google 助理角色（`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`）+ 屏幕读取（`assist_structure_enabled`、`assist_screenshot_enabled`、`READ_SCREEN_CONTEXT`）、**停用 Breeno**（`pm disable-user --user 0 com.heytap.speechassist` — 不会卸载，只在你需要时）、PadCTS **通知权限**（`POST_NOTIFICATIONS`）与**电池白名单**（`deviceidle whitelist`）。不会更改 ColorOS 系统级优化（`safecenter_system_optimization`）。
6. 最后输出 **PASS / FAIL / SKIP / UNKNOWN 汇总表**：`ADB · 设备连接 · Google 应用 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google 助理角色 · Breeno 已停用 · 通知 / 电池`。
7. 清理临时文件夹，并提示**必须在平板上亲自点按的 4 个步骤**。

</div>

**输出语言**：自动检测 PC 显示语言（`(Get-UICulture).TwoLetterISOLanguageName`），以 **한국어 · English · 中文 · 日本語 · Русский · ไทย** 显示（其他语言回退为 English）。要固定语言：

<div align="left">

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang zh
```

</div>

**选项**：`-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant`（跳过第一个询问直接进入可选设置）· `-SkipConfigure` · `-Yes` · `-DryRun`（只输出计划）

> ⚠️ **出于 Android 安全限制，USB 调试允许弹窗、启动 Shizuku、Shark-en [One-click root]、允许 KernelSU 超级用户必须在平板上亲自点按。** 脚本只自动完成应用安装以及你确认过的安全 ADB 设置。
> 如遇签名冲突（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`），请先卸载旧应用（`adb uninstall <包名>`）再运行。该应用的数据会被清除。

### 简单的 Unix（macOS/Linux）脚本

`tools/setup-unix.sh`（需要 curl、unzip、python3）可在终端运行同样的流程：`bash tools/setup-unix.sh --lang zh`。

</details>

<details>
<summary>构建与测试</summary>

只需 Android SDK（`platforms;android-35`、`build-tools;35.0.0`）和 JDK 17，无 Gradle 依赖。

<div align="left">

```bash
# 1) 测试：JVM（含 AppUpdater、Liquid Glass、6 种语言）+ padcts.sh + CI 辅助 + 脚本检查 + setup-unix flow
sh tests/run-tests.sh

# 2) 构建 APK → padcts-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 签名（密钥库保存在仓库之外）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

</div>

模拟器 UI 冒烟测试（`ci/emulator-smoke.sh`）在 API 34 运行，依次切换首页、设置、指南标签页，以 **韩语|英语** 对检查卡片文本。

</details>

## 许可证

GPL-3.0-only。第三方声明见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
UI 设计参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)；触发/日志事实来自 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)（其 `scripts/adb_setup.ps1` 启发了可选 ADB 设置与汇总表的做法）。

<details>
<summary>更多链接</summary>

[`CHANGELOG.md`](../CHANGELOG.md)

</details>

</div>
