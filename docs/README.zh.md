# PadCTS

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS 图标" style="border-radius:24px;">

在 OPPO Pad Mini（OPD2515 · ColorOS 17）上**仅靠临时 root（`su`）**启动**即圈即搜和 Gemini** 的轻量安卓应用。

- **没有 Xposed、Vector、Zygisk 或桌面钩子** — 注入 `system_server` 的钩子（Vector/Zygisk）在这台平板上导致了 `oplus.fg` `DeadObjectException` 软重启崩溃。PadCTS 完全排除了这一类代码。
- **最小权限** — 没有 `INTERNET`、`READ_LOGS`、`WRITE_SECURE_SETTINGS` 或无障碍权限。只请求可选的 Breeno 日志监视所需的 3 个权限：`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`。root 仅用于执行 `su -c` 命令。
- **两个快捷设置磁贴** — `即圈即搜 (CTS)` 和 `Gemini`。点按后先收起通知栏再启动。
- **一键设置与恢复原厂** — 把 Google 设为默认助理、开关屏幕读取（Assistant can see the screen）、停用/重新启用 Breeno、只读检查 HeyTap 应用商店。第一次更改前会把原值备份到 `/data/adb/padcts/backup.env`。
- **可选的 Breeno 日志监视（默认关闭）** — 通过 `su` 读取 `logcat -b system`，检测长按底部导航栏（需停用 Breeno）和长按电源键来启动 CTS / Gemini。监视开启时**常驻预热助手**会预先绑定 `IVoiceInteractionManagerService`。
- **从最近任务隐藏开关（默认关闭）** — 只让本屏幕的任务不出现在最近任务中，无需 root 或钩子。
- **5 种可选应用图标（v0.2.1）** — 琥珀、靛蓝、极光、钛金、紫罗兰，通过 `<activity-alias>` 与 `DONT_KILL_APP` 切换。
- **6 种语言（v0.2.2）** — 한국어 · English · 中文 · 日本語 · Русский · ไทย；自动跟随设备语言（`zh-CN`/`zh-TW` → 中文），其他语言回退为 English。
- **交互式 STATUS 清单（v0.2）** — `N/7 已就绪` 徽章、9 个可点按行，带结果提示与修复方法。
- **应用内详细新手指南 + 一键 ADB 脚本（v0.2.9）** — GUIDE 卡片新增一览、与 Ember 的区别、10 个快捷链接按钮、6 步新手教程、常见问题，以及 PC（ADB）PowerShell/CMD 一键命令和复制按钮。`tools/setup-windows.ps1` 会自动安装 ADB（如缺失）和所需 APK、检查 Google 应用、在确认后应用可选的安全 ADB 设置，并输出 PASS/FAIL/SKIP/UNKNOWN 汇总表。

版本：**v0.3.3**（实机验证前的预发布 · 将 Shark-en 固定为 DCInside 原帖确认版本 v2.6.1 · 新增 ColorOS 安全警告/滑动验证提示）

---

## 与 Ember、OPD2515_CST 有什么区别？

| | **PadCTS（本应用）** | Ember（+ Zygisk Next · Vector） | OPD2515_CST（免 root） |
|---|---|---|---|
| 需要临时 root | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ 不需要 |
| system_server / 桌面钩子 | **❌ 无（0 个钩子）** | ✅ Zygisk Next · Vector · Ember 桌面钩子 | ❌ 无（无线调试 + 无障碍） |
| 长按底部导航栏 | Breeno 日志检测（需停用 Breeno） | 由桌面钩子直接拦截 | 无障碍服务 |
| 长按电源键 | 电源日志检测 | 桌面钩子 | 无障碍服务 |
| 崩溃风险 | 低（仅 `su`，0 个钩子） | 在这台平板上导致 `system_server DeadObjectException` 软重启崩溃 | 低 |
| CTS / Gemini 调用 | `su` → 直接 `showSessionFromSession` + 常驻预热助手 | 钩子 + Vector | 无线调试 + 无障碍 |
| 所需权限 | 3 个（通知 / 前台服务）· 无 `INTERNET` | 多个 + 模块 | 无障碍、通知等 |

> Ember 会把 Zygisk Next · Vector · Ember 桌面钩子注入 `system_server` 和桌面来拦截长按底部导航栏，但在这台平板上这种方式导致了 `system_server DeadObjectException (oplus.fg)` 软重启崩溃。**PadCTS 移除了那一整类代码，只用 `su`（KernelSU）加安全的 Breeno/电源键日志检测直接调用 CTS 和 Gemini**，大大减少了桌面钩子崩溃的担忧。
>
> **完全不需要 Zygisk Next · Vector · Ember 钩子。** 对 PadCTS 来说，DCInside 原帖中对应的安装步骤可以跳过。

---

## 准备（官方链接）

| 准备物 | 必需 | 下载 / 链接 | 备注 |
|---|---|---|---|
| Google 应用 | ✅ | [Play 商店](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | 安装并登录。CTS 与 Gemini 通过它调用。 |
| Shizuku | ✅ | [GitHub 最新](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play 商店](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Shark-en 获取 root 时需要。 |
| KernelSU | ✅ | [v3.3.1 固定](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **不要更新到 v3.3.2 以上**（内核 LKM 版本不匹配可能导致软重启失效） |
| Shark-en（临时 root） | ✅ | [v2.6.1 固定](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | DCInside 原帖确认版本：**v2.6.1（固定）** — v2.6.10 会在平板安装步骤卡住 |
| PadCTS | ✅ | [最新发布](https://github.com/WaraGe/PadCTS/releases/latest) | 本应用 |
| PadFont（配套应用） | 可选 | [最新](https://github.com/WaraGe/PadFont/releases/latest) | 需要更改系统字体时 |
| OPD2515_CST | 可选 | [GitHub](https://github.com/JngVedere/OPD2515_CST) | 免 root 的替代方案 |
| 参考原帖 | — | [DCInside 原始指南](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB | PC 安装时 | [Google 官方 platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | 一键脚本会自动下载。 |

---

## 一分钟安装：PC 一键 ADB（Windows）

用 **USB 把平板连接到 PC** 并打开 **USB 调试**，然后运行下面任意一行。

**PowerShell 5.1+（推荐）**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**Windows 命令提示符（CMD）**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

脚本会做的事：

1. 若没有 `adb`，自动下载 Google 官方 `platform-tools-latest-windows.zip` 并解压到 `%LOCALAPPDATA%\PadTools\platform-tools`。
2. 用 `adb devices` 等待设备连接，遇到 `unauthorized` 时提示在平板上点按 [允许 USB 调试] 弹窗。
3. 检查 **Google 应用**（`com.google.android.googlequicksearchbox`），缺失时自动在平板上打开 Play 商店（`market://details?id=…`）并等待安装。
4. 用 GitHub REST API 下载并 `adb install -r` 安装 **KernelSU v3.3.1**（固定标签）、**最新 Shizuku**、**Shark-en v2.6.1**（固定标签）、**最新 PadCTS**（含预发布，`/releases?per_page=10`）。安装前会输出一行提示：平板屏幕出现 ColorOS 安全警告或滑动验证时，请在屏幕上直接通过。加 `-InstallPadFont` 可同时安装 PadFont。
5. **可选 ADB 设置**（经 Y/N 确认）：Google 助理角色（`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`）+ 屏幕读取（`assist_structure_enabled`、`assist_screenshot_enabled`、`READ_SCREEN_CONTEXT`）、**停用 Breeno**（`pm disable-user --user 0 com.heytap.speechassist` — 不会卸载，只在你需要时）、PadCTS **通知权限**（`POST_NOTIFICATIONS`）与**电池白名单**（`deviceidle whitelist`）。不会更改 ColorOS 系统级优化（`safecenter_system_optimization`）。
6. 最后输出 **PASS / FAIL / SKIP / UNKNOWN 汇总表**：`ADB · 设备连接 · Google 应用 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google 助理角色 · Breeno 已停用 · 通知 / 电池`。
7. 清理临时文件夹，并提示**必须在平板上亲自点按的 4 个步骤**。

**输出语言**：自动检测 PC 显示语言（`(Get-UICulture).TwoLetterISOLanguageName`），以 **한국어 · English · 中文 · 日本語 · Русский · ไทย** 显示（其他语言回退为 English）。要固定语言：

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang zh
```

**选项**：`-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant`（跳过第一个询问直接进入可选设置）· `-SkipConfigure` · `-Yes` · `-DryRun`（只输出计划）

> ⚠️ **出于 Android 安全限制，USB 调试允许弹窗、启动 Shizuku、Shark-en [One-click root]、允许 KernelSU 超级用户必须在平板上亲自点按。** 脚本只自动完成应用安装以及你确认过的安全 ADB 设置。
> 如遇签名冲突（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`），请先卸载旧应用（`adb uninstall <包名>`）再运行。该应用的数据会被清除。

### 简单的 Unix（macOS/Linux）脚本

`tools/setup-unix.sh`（需要 curl、unzip、python3）可在终端运行同样的流程：`bash tools/setup-unix.sh --lang zh`。

---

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

---

## 常见问题 · 注意事项

- **不要把 KernelSU 更新到 v3.3.2 以上。** 内核 LKM 版本不匹配可能导致软重启失效，建议保持 v3.3.1。
- **Breeno 被停用是正常的。** 要留下长按底部导航栏的检测日志，必须停用 Breeno。不要卸载，只停用。
- **完全重启后 root 和日志监视都会关闭。** 用 Shark-en 重新临时 root，打开 PadCTS 重新开启 Breeno 日志监视即可。
- **从最近任务隐藏** — 开启 RECENTS 卡片中的开关。只作用于本屏幕的任务，磁贴照常工作。
- **不想 root？** 可参考免 root 替代方案 [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)。
- **与其他监视应用（如 OpdCTS）同时开启** 时同一操作可能执行两次。请只开启一个监视应用。
- **监视和磁贴只在屏幕开启且已解锁时工作。**
- **若监视在后台停止**，请在平板上检查 PadCTS 的电池优化/自动启动。一键脚本不会更改 ColorOS 系统级优化设置。

---

## 权限 · 安全

- 只请求 **3 个权限**：`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`。
- **没有 `INTERNET` 权限。** GUIDE 的链接和下载按钮只用 `Intent.ACTION_VIEW` 打开外部浏览器，应用本身不下载任何内容。也没有 `READ_LOGS`、`WRITE_SECURE_SETTINGS` 或无障碍权限。
- **仅 `su` · 0 个钩子。** 完全不使用 Xposed、Vector、Zygisk 或桌面钩子。root 仅用于执行 `su -c` 命令。
- 不会保存或外传任何日志内容，只处理结构化的事件类型。

---

## 与 PadFont 一起使用

本应用与 [PadFont](https://github.com/WaraGe/PadFont/releases/latest) 配套：字体用 PadFont，即圈即搜和 Gemini 用 PadCTS，共用同一个 `su`（KernelSU v3.3.1）。一键脚本加 `-InstallPadFont` 可同时安装 PadFont。

---

## 诚实的限制

> **没有 Vector 钩子时，系统会阻止拦截底部手势栏和硬件电源键，因此 PadCTS 用快捷设置磁贴、一键启动和 Breeno 日志监视安全地替代。**

- 真正的“长按手势栏”/“拦截电源键硬件”钩子需要 Vector/Zygisk 在 `system_server` / `com.android.launcher` 内运行。PadCTS 不采用这种方式。
- 取而代之提供三条安全路径：(1) 快捷设置磁贴，(2) 应用内一键测试按钮，(3) `su` 日志监视（Breeno 停用时留下的系统日志模式）。
- 🔴 **本版本尚未在真实 OPD2515 · ColorOS 17 设备上验证。** 直接调用（`showSessionFromSession`）和日志模式基于 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) 在 OPD2515 上的观察；本应用中的实际行为需要在设备上确认。

---

## 界面结构

| 卡片 | 内容 |
|---|---|
| Header | `PadCTS` · 深色/浅色主题切换 · 刷新状态 |
| STATUS · 当前状态 | `N/7 已就绪` 徽章 · 点按重新检查项目 + 结果提示 + 修复方法 · 临时 root (su) · 通知权限 · Google 应用 · 默认助理 · 屏幕读取 · Breeno · HeyTap 应用商店 · Breeno 日志监视 · 快速调用 |
| SETUP · 一键设置与恢复原厂 | 设为默认 Google 助理 · 屏幕读取开关 · 启用 Google 应用（需要时）· 停用/重新启用 Breeno · 恢复原厂 |
| TRIGGERS · 一键启动 | 测试即圈即搜 · 测试 Gemini（逐步日志 + **耗时 ms/路径提示**）· 快捷设置磁贴说明 · Breeno 日志监视开关 |
| RECENTS · 从最近任务隐藏 | 最近任务隐藏开关（默认关闭）· 说明 |
| ICON · 应用图标 | 5 种预览（琥珀·靛蓝·极光·钛金·紫罗兰）· 选中边框/勾选徽章 · 启动器延迟说明 |
| LANGUAGE · 语言 | 自动（设备语言）· 한국어 · English · 中文 · 日本語 · Русский · ไทย — 点按即保存并应用 |
| GUIDE · 新手详细指南 | 一览 · 与 Ember 的核心区别 · 10 个快捷链接按钮（在浏览器打开）· 6 步教程 · 8 条常见问题 · PC（ADB）PowerShell/CMD 一键命令 + 复制按钮 · 诚实的限制 · 实机验证前说明 · 可折叠“值得了解” |

---

## 工作原理

```
/data/adb/padcts/                    ← 仅 PadCTS
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status（从 APK assets 部署）
  trigger-helper.dex                 ← 由 su + app_process 运行的直接调用助手（单次 + 常驻守护协议）
  backup.env                         ← 首次更改前保存的原值（0600）
  watch.pid                          ← 日志监视进程 PID
  warm.pid                           ← 常驻预热助手 PID（仅在 cmdline 校验后信任/终止）
```

- **快速路径（v0.1.12）**：监视开启时，常驻助手已缓存 `IVoiceInteractionManagerService` binder。管道写入一行（`gemini`/`cts`）即可立即调用 `showSessionFromSession`。助手缺失或无响应时重启一次再试，然后回退到单次 `padcts.sh trigger` → `am start` 链。
- 直接调用参数（`flags=7`、`omni.entry_point=1`）以及 handoff/语音搜索/全局搜索 intent 依据 `JngVedere/OPD2515_CST` 的 OPD2515 观察。Lens / Search Live 深链在此 ROM 上会自行关闭，故未纳入。
- **备份 · 恢复原厂**：首次更改前把原值保存到 `backup.env`（0600，`.tmp` → `mv -f` 原子替换）。`[恢复原厂]` 会重新读取状态，只有全部值一致时才删除 `backup.env`；部分恢复会保留备份以便重试。

---

## 构建与测试

只需 Android SDK（`platforms;android-35`、`build-tools;35.0.0`）和 JDK 17，无 Gradle 依赖。

```bash
# 1) 测试：JVM + padcts.sh 80 项 + CI 辅助 38 项
sh tests/run-tests.sh

# 2) 构建 APK → padcts-unsigned.apk（构建助手 dex 并内嵌到 assets/padcts/trigger-helper.dex）
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 签名（密钥库保存在仓库之外）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.10.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.10.apk
zipalign -c 4 PadCTS-0.2.10.apk
```

模拟器 UI 冒烟测试（`ci/emulator-smoke.sh`）在 API 34 运行，以 **韩语|英语** 对检查卡片文本（包括新的指南分区）。

---

## 变更（v0.3）

- **一键命令 `irm ... | iex` 的 BOM 修复（`tools/setup-windows.ps1` 改为无 BOM 的 UTF-8）**：`Invoke-RestMethod` 会把开头的 UTF-8 BOM 作为 `U+FEFF` 保留在字符串开头，导致 `Invoke-Expression` 解析失败。`raw.githubusercontent.com` 以 `text/plain; charset=utf-8` 返回，因此没有 BOM 也能正确解码六种语言。
- **CMD 复制提示独立（6 种语言）**：CMD 复制按钮不再显示“已将 PowerShell 命令复制到剪贴板”，改用新键 `guide_ps_copied_cmd_toast`。
- **`setup-unix.sh` 修复**：缺少 `--lang`/`--serial` 的值时直接报错退出（不再死循环）；通过 `curl | bash -s -- …` 管道执行时提示从 `/dev/tty` 读取，不再吞掉脚本行；`--serial`/`-Serial` 不再回退到其他单台设备；`offline` 设备会给出提示（`device_offline`）。

## 变更（v0.2.10）

- **修复 Windows 安装脚本在 PowerShell 5.1 中中途退出（`tools/setup-windows.ps1`）**：在 `$ErrorActionPreference = 'Stop'` 下用 `adb ... 2>&1` 重定向 stderr 时，Windows PowerShell 5.1 会把原生命令的 stderr 变成 ErrorRecord 并在第一行终止脚本（`adb` 的守护进程启动、安装失败消息都输出到 stderr）。`Invoke-Adb` 仅在 adb 调用前后（函数作用域）把 `$ErrorActionPreference` 降为 `'Continue'`，并把 `ErrorRecord` 还原为原文文本。PowerShell 7.2+ 不受影响。
- **Shark-en 改为安装正式版而不是实验性预发布（`setup-windows.ps1`·`setup-unix.sh`）**：`/releases?per_page=10` 列表跳过 `draft`，**优先 `prerelease = false` 的正式版，并按 `published_at` 由新到旧**选择；只有预发布的仓库（PadCTS · PadFont）回退到最新预发布。此前会选中列表第一项的实验构建 `Shark-en_2.6.10-op15-…-preview`。
- **Unix 脚本整理（`tools/setup-unix.sh`）**：macOS/Linux 提示由 `adb.exe` 改为 `adb`，启动前检查 `curl`·`python3`。
- 测试：JVM 916 → **919 项检查**，`setup-scripts-test.sh` 25 → **26 项检查**。
- 已知未验证：OPD2515 · Windows 实机实际运行仍需确认（v1.0.0 继续保留）。

## 变更（v0.2.9）

- 新手详细指南 + 一键 ADB 构建：`dev.warage.padcts` v0.2.9（versionCode 23），minSdk 28，targetSdk 35，权限仍为 3 个 · 仅 `su` · 0 个钩子 · 无 `INTERNET`。
- **GUIDE 卡片重做**（`MainActivity.buildGuideCard`，6 种语言）：一览 · 与 Ember 的核心区别 · “不需要 Zygisk Next · Vector · Ember 钩子”提示 · **10 个快捷链接按钮**（Google 应用、Shizuku GitHub/Play、KernelSU v3.3.1、Shark-en、PadFont、OPD2515_CST、DCInside 原帖、GitHub README、最新 PadCTS 发布）· **6 步新手教程** · **8 条常见问题/注意事项** · **PC（ADB）PowerShell 一行命令 + Windows CMD 一行命令 + 2 个复制按钮** · 语言自动检测说明及 `-Lang` 示例 · 诚实的限制。
- **链接用外部浏览器打开**（`GuideLinks.java`，纯 Java）：`Intent.ACTION_VIEW`，遇到 `ActivityNotFoundException` 等失败时把 URL 复制到剪贴板并提示。**不添加 `INTERNET` 权限。**
- **`tools/setup-windows.ps1`**（UTF-8 BOM，PowerShell 5.1+）：缺少 `adb` 时下载官方 platform-tools · 等待已授权设备 · **检查 Google 应用并在缺失时自动打开 Play 商店**（`market://details?id=…`）· 通过 GitHub REST API 安装 KernelSU v3.3.1（固定标签）、最新 Shizuku、最新 Shark-en、最新 PadCTS（含预发布）· `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 提示 · **经 Y/N 确认的可选 ADB 设置**（助理角色、屏幕读取、通过 `pm disable-user` 停用 Breeno、PadCTS `POST_NOTIFICATIONS` + 电池白名单；绝不卸载 Breeno，绝不更改系统级优化）· 10 项 **PASS/FAIL/SKIP/UNKNOWN 汇总表** · **6 种语言输出**（`-Lang` 或 PC 语言自动检测，其他为 English）· `-InstallPadFont`、`-SkipKernelSU`、`-SkipShizuku`、`-SkipShark`、`-Serial`、`-ConfigureAssistant`、`-SkipConfigure`、`-Yes`、`-DryRun`。
- **`tools/setup-unix.sh`**：macOS/Linux 终端同样的流程，6 种语言输出。
- **6 种语言的 README 全面改版**：Ember/OPD2515_CST 对比、准备表、PowerShell/CMD 一行命令、手动步骤、FAQ、PadFont 以及权限/安全说明。
- 测试：JVM 832 → 更多检查（指南键、`GuideLinks`、`MainActivity` 接线、脚本 BOM/选项/URL/6 种语言/括号平衡、6 个 README）。

### 已知未验证事项

- 在真实 OPD2515 · Windows PC 上：GUIDE 快捷链接按钮与浏览器打开、剪贴板复制、实际运行 `setup-windows.ps1`（ADB 安装、APK 安装、可选设置、汇总表）仍有待验证。
- 本环境无法运行模拟器 UI 冒烟（无 `/dev/kvm`），只运行了 shell/静态检查。

---

## 许可证

GPL-3.0-only。第三方声明见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
UI 设计参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)；触发/日志事实来自 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)（其 `scripts/adb_setup.ps1` 启发了可选 ADB 设置与汇总表的做法）。
