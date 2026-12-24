# PadCTS

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS 图标" style="border-radius:24px;">

一款**仅靠临时 root（`su`）就能在 OPPO Pad Mini（OPD2515 · ColorOS 17）上启动即圈即搜（Circle to Search）和 Gemini** 的轻量 Android 应用。

- **完全不用 Xposed、Vector、Zygisk 或桌面钩子** — 进入 `system_server` 的钩子（Vector/Zygisk）会在这台平板上引发 `oplus.fg` `DeadObjectException` 软重启崩溃。PadCTS 完全排除了这类代码。
- **最小权限** — 没有 `INTERNET`、`READ_LOGS`、`WRITE_SECURE_SETTINGS` 或无障碍权限。只为可选的 Breeno 日志监视申请 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS` 这 3 个权限。root 仅用于执行 `su -c` 命令。
- **两个快捷设置磁贴** — `即圈即搜 (CTS)`、`Gemini`。点按后先收起通知栏再启动。
- **一键设置与原厂恢复** — 将 Google 设为默认助理、开启/关闭屏幕读取（Assistant can see the screen）、停用/重新启用 Breeno、只读检查 HeyTap 应用商店。首次更改前会把原值备份到 `/data/adb/padcts/backup.env`。
- **可选的 Breeno 日志监视（默认关闭）** — 通过 `su` 读取 `logcat -b system`，检测长按底部手势栏（Breeno 已停用）和长按电源键，分别启动 CTS / Gemini。**无需重新授予 ADB `READ_LOGS`**，可在通知中一键停止。开启监视时会启动**常驻（预热）助手**（`padcts.sh warm`，单一 `app_process`），预先持有 `IVoiceInteractionManagerService` binder，检测到手势时只需一行管道命令（停止或换代时通过管道 EOF + `warm.pid` 校验干净退出）。
- **隐藏于最近任务开关（默认关闭）** — 仅用 `ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents` 隐藏本画面的任务，无需 root 或钩子，也不触碰磁贴跳板（`TriggerActivity`）任务。
- **5 种应用图标可选（v0.2.1）** — 在 `ICON` 卡片中点按**琥珀、靛蓝、极光、钛金、紫罗兰**之一，PadCTS 会用 `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)` 切换 5 个 `<activity-alias>`。先启用所选别名，再禁用其余 4 个，选择保存在 `ui` SharedPreferences（`icon`）。
- **6 种语言（v0.2.2）** — 应用全部界面支持 **한국어 · English · 中文 · 日本語 · Русский · ไทย**。`LANGUAGE · 언어` 卡片提供 `自动（设备语言）` 以及以各自语言名显示的 6 种语言。自动跟随设备语言；`zh-CN`/`zh-TW`/`zh` 都映射到中文，**不支持的语言一律回退为 English**。点按后保存到 SharedPreferences 并立即生效，切换期间遵守 `busy`/`triggering`/`watchBusy` 保护。
- **交互式 STATUS 检查清单（v0.2）** — `N/7 已就绪` 徽章和 9 个项目（临时 root、通知权限、Google 应用、默认助理、屏幕读取、Breeno、HeyTap 应用商店、Breeno 日志监视、快速调用）。点按某一项只重新检查该项，并显示结果提示与修复方法（权限请求、通知设置、应用详情、Shark-en/KernelSU 指引）。
- **调用耗时 + 路径（v0.2）** — 结果提示、Toast 和最后运行记录会显示实际调用时间与路径（`快速调用` / `直接调用` / `后备`），例如 `Gemini 调用完成 · 12ms（快速调用）`。

版本：**v0.2.8**（实机验证前的预发布 · 再次切换主题时保留提示 + 修正监视停止重试判断）

---

## 诚实的限制

> **没有 Vector 钩子时，系统会阻止拦截底部手势栏和硬件电源键，因此 PadCTS 用快捷设置磁贴、一键启动和 Breeno 日志监视来安全替代。**

- 真正的"长按手势栏" / "拦截电源键硬件"钩子需要 Vector/Zygisk 在 `system_server` / `com.android.launcher` 内运行。PadCTS 不采用这种方式。
- 取而代之提供三种安全路径：(1) 快捷设置磁贴，(2) 应用内一键测试按钮，(3) `su` 日志监视（Breeno 停用时留下的系统日志模式）。
- 🔴 **本版本尚未在 OPD2515 · ColorOS 17 实机上验证。** 直接调用（`showSessionFromSession`）和日志模式依据 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) 在 OPD2515 上的观察，本应用中的实际行为需要在设备上确认。

---

## 使用方法（3 步）

1. 用 **Shark-en v2.6.1** 临时 root，并在 **KernelSU v3.3.1** 中允许 PadCTS 的 `su` 请求。
2. 在 **SETUP** 中点按 **[设为默认 Google 助理]** → **[开启屏幕读取]**。若要使用日志监视，也请点按 **[停用 Breeno]**（初始值会自动备份）。
3. 在 **TRIGGERS** 中测试 **[测试即圈即搜]** 和 **[测试 Gemini]**，然后在通知栏编辑（铅笔）中添加 **'即圈即搜 (CTS)'** 和 **'Gemini'** 磁贴。

> ⚠️ 监视和磁贴只有在屏幕开启且已解锁时才会执行（锁屏时会先请求解锁）。

### 界面结构

| 卡片 | 内容 |
|---|---|
| Header | `PadCTS` · 深色/浅色主题切换 · 刷新状态 |
| STATUS · 当前状态 | `N/7 已就绪` 徽章 · 点按项目立即重新检查 + 结果提示 + 修复方法 |
| SETUP · 一键设置与原厂恢复 | 设为默认 Google 助理 · 屏幕读取开/关 · 启用 Google 应用（需要时） · 停用/启用 Breeno · 恢复原厂 |
| TRIGGERS · 一键启动 | 测试即圈即搜 · 测试 Gemini（分步日志 + **ms/路径提示**） · 快捷设置磁贴说明 · Breeno 日志监视开/关 |
| RECENTS · 隐藏于最近任务 | 隐藏于最近任务开关（默认关闭） · 说明 |
| ICON · 应用图标 | 5 种预览（琥珀·靛蓝·极光·钛金·紫罗兰） · 选中边框/对勾 · 桌面刷新延迟说明 |
| LANGUAGE · 语言 | 自动（设备语言） · 한국어 · English · 中文 · 日本語 · Русский · ไทย — 点按即保存并立即生效 |
| GUIDE | Shark-en 临时 root 3 步 · 诚实的限制 · 实机验证前说明 · 可折叠"值得了解" |

---

## 工作原理

```
/data/adb/padcts/                    ← PadCTS 专用
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status（由 APK assets 部署）
  trigger-helper.dex                 ← 由 su + app_process 运行的小型直接调用助手（单次 + 常驻 daemon 协议）
  backup.env                         ← 首次更改前保存的原值（0600）
  watch.pid                          ← 日志监视进程 PID
  warm.pid                           ← 常驻（预热）助手 PID（仅在 cmdline 校验后信任/结束）
```

### 1. 即圈即搜 / Gemini 触发顺序

每一步都通过 `su` 执行，在请求被接受时停止。

**快速路径（v0.1.12）**：监视开启时，`WarmHelper` 持有的**常驻助手**（`padcts.sh warm` → `app_process --nice-name=padcts-warm TriggerHelper daemon`）已缓存 `IVoiceInteractionManagerService` binder 和方法。触发时只需在管道写入一行（`gemini`/`cts`），即通过缓存 binder 立即调用 `showSessionFromSession` — 不再 fork `su`、不再冷启动 `app_process`、不再运行 `status` 脚本或查找 binder。助手不在（监视关闭）或无响应时，重启一次并重试，仍失败则回退到下面的单次路径。遇到 `DeadObjectException` 时助手内部重新绑定并重试一次。一键按钮和磁贴也会优先复用存活的助手。

**单次冷路径（回退，与 v0.1.11 相同）**：

| 顺序 | 即圈即搜（CTS） | Gemini |
|---|---|---|
| 1 | `padcts.sh trigger cts` → `app_process` 助手调用 `IVoiceInteractionManagerService.showSessionFromSession(null, {omni.entry_point=1, invocation_time_ms}, 7)` | `padcts.sh trigger gemini` → 相同调用但不带 CTS 参数 |
| 2 | `am start -n …AssistantHandoffActivity`（Google 交接 Activity） | `am start -a ….action.CLASSIC_GSA_VOICE_SEARCH -p com.google.android.googlequicksearchbox` |
| 3 | `am start -a android.intent.action.ASSIST` | `am start -a android.intent.action.ASSIST` |
| 4 | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` | `am start` Gemini 应用（`com.google.android.apps.bard`，已安装时） |
| 5 | — | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` |

- 直接调用的 `flags=7`、`omni.entry_point=1` 以及交接/语音搜索/全局搜索 Intent 均依据 `JngVedere/OPD2515_CST` 在 OPD2515 上的观察。
- **Lens / Search Live 深度链接在此 ROM 上会自动关闭**，因此有意排除在回退路径之外。
- 直接调用在 root（uid 0）的 `app_process` 中运行，绕过应用的隐藏 API 限制（不是 Xposed/Zygisk）。系统拒绝时立即尝试下一回退路径。

### 2. Breeno 日志监视（可选，默认关闭）

```
su -c "sh /data/adb/padcts/padcts.sh watch"
  → logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
```

| 日志 | 检测对象 | 执行 |
|---|---|---|
| `ActivityManager` W `Unable to start service Intent { …ACTIVATE_SPEECH_ASSIST… } … mCallingUid=<SystemUI/桌面 UID> } U=0: not found` | 长按底部手势栏（需 Breeno 停用） | 即圈即搜 |
| 同一行，`mCallingUid=1000` | 三键主页长按 | 即圈即搜（1 秒窗口忽略电源长按的尾行） |
| `KEYLOG_SinglePowerKeyMonitor` `PowerKey:onLongPress` | 长按电源键 | Gemini |
| `KEYLOG_PhoneWindowManagerExtImpl` `PowerKey: send base.powerPress…` / `onMultiPress … count:2` | 电源单击/双击（仅去重） | — |
| `UserAwareMgr` I `process killed: {pkgName='com.google.android.googlequicksearchbox'…` | 最近任务清理导致 Google 结束 | 仅显示状态（不启动） |

- 原始日志内容不会被保存或发送到外部，只处理结构化事件类型。通知中的 **[停止]** 或应用按钮会立即清理 `watch.pid` 进程。
- `watch.pid` 只有在确认 `/proc/<pid>/cmdline` 为 `logcat`（或 `padcts.sh watch` 外壳）后才会被视为运行中或结束，以防 PID 复用。

### 3. 备份 · 原厂恢复

- 首次更改前将 `assistant`、`voice_interaction_service`、`assist_structure_enabled`、`assist_screenshot_enabled`、`breeno_state` 保存到 `backup.env`（0600，单引号格式），先写 `backup.env.tmp` 再 `mv -f` 原子替换。已有备份不会被覆盖。
- **[恢复原厂]** 对 `null` 值执行删除、其余恢复原值，然后重新读取状态，**只有在全部与备份一致时才删除 `backup.env`**。部分恢复或超时会保留备份，可再次尝试。

---

## 构建与测试

只需 Android SDK（`platforms;android-35`、`build-tools;35.0.0`）和 JDK 17，无 Gradle 依赖。

```bash
# 1) 测试：JVM 803 项 + padcts.sh 80 项 + CI 助手 38 项
sh tests/run-tests.sh

# 2) 构建 APK → padcts-unsigned.apk（构建 helper dex 并内嵌为 assets/padcts/trigger-helper.dex）
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) 签名（密钥库保存在仓库之外）
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.3.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.2.apk
zipalign -c 4 PadCTS-0.2.2.apk
```

模拟器 UI 冒烟测试（`ci/emulator-smoke.sh`）在 API 34 上以 **韩语|English** 成对检查卡片文字，因此在模拟器默认 `en-US` 和韩语区域设置下都能通过。

---

## 变更（v0.2.3）

- 补丁构建：`dev.warage.padcts` v0.2.3（versionCode 17），minSdk 28，targetSdk 35，权限仍为 3 个 · 零钩子。
- **STATUS 点按结果提示残留旧语言**：`checkResult` 是已翻译好的 `StatusCheck.Row`，切换语言后仅重新渲染会让该提示保持旧语言 → `onLanguageChoice()` 用 `StatusCheck.evaluate(checkResult.item, status, checkEnv())` 按当前状态与当前语言重新评估同一项目。
- **运行中的监视通知与渠道名残留旧语言**：新增 `WatcherService.refreshNotification(Context)`，以新语言重新发布常驻通知并刷新渠道名与说明（同一渠道 ID 只更新名称和说明），由 `onLanguageChoice()` 调用。
- **监视事件记录在显示时翻译**：`KEY_LAST_EVENT` 改为保存 `Lang` 键（`watch_event_bar` / `watch_event_home` / `watch_event_power` / `watch_event_google_died`），通知正文与 `监视记录：…` 说明在显示时用 `Lang.t()` 翻译；旧版本保存的句子会原样显示。
- **快捷设置磁贴标签跟随应用语言**：`Lang` 新增 `tile_label_cts`、`tile_label_gemini`；`BaseLaunchTile.onStartListening()` 在 API 29+ 调用 `tile.setLabel(Lang.t(labelKey()))`（API 28 仍用资源标签）。
- 测试：JVM 803 → **815 项**，`padcts.sh` 80 项，CI 助手 38 项。

## 变更（v0.2.2）

- **六语言支持构建**：`dev.warage.padcts` v0.2.2（versionCode 16），minSdk 28，targetSdk 35，权限保持 3 个 · 零钩子。
- **纯 Java `Lang.java`**：`ko`/`en`/`zh`/`ja`/`ru`/`th` 六语言翻译表（300 余键），含自动检测与手动优先逻辑。无保存值或 `system` 时跟随设备语言（`ko`/`en`/`zh`（含 `zh-CN`·`zh-TW`）/`ja`/`ru`/`th`）；**其他语言（`fr`、`de`、`es`、`vi`、`ar` 等）一律回退为 English**。`Languages.java` 读取 `ui` SharedPreferences（`lang`）与设备语言。
- **`LANGUAGE · 언어` 卡片**：`自动（设备语言）` + `한국어`/`English`/`中文`/`日本語`/`Русский`/`ไทย`（各自语言名）；点按后保存并立即重新渲染，受 `busy`/`triggering`/`watchBusy` 保护。
- **全部 UI 字符串翻译**：MainActivity、StatusCheck、TriggerPlan/TriggerRunner、IconChoice/LauncherIcons、CtsRepository/RootRunner/RecentAppsHider、WatcherService 通知/停止动作、快捷设置磁贴副标题/Toast、无障碍描述。缺失键 0、空字符串 0。
- **磁贴标签资源本地化**：默认 `res/values/strings.xml` 为英语回退；`values-ko`/`values-zh`/`values-ja`/`values-ru`/`values-th` 添加磁贴标签与通知渠道名翻译。
- **GitHub 文档**：韩语 README 顶部语言栏 + 英、中、日、俄、泰译文文档。
- 测试：JVM 693 → **803 项**，`padcts.sh` 80 项，CI 助手 38 项。模拟器冒烟脚本改为韩语或英语均可匹配，并检查 `LANGUAGE` 卡片与 6 种语言名。

### 尚未验证的事项

- **实机行为未确认**：在 `LANGUAGE` 卡片点按后的即时切换、通知/磁贴文字的语言、切换期间保持进行中任务均需在 OPD2515 上确认。
- **实机上的语言切换**：在 OPD2515 · ColorOS 17 上点按切换语言后，STATUS 点按结果提示、常驻监视通知、渠道名与快捷设置磁贴标签是否立即改为新语言，以及重新发布通知能否保持前台服务通知，仍需实机确认。（API 28 没有 `Tile.setLabel`，磁贴标签继续使用设备区域设置资源。）
- **模拟器 UI 冒烟**：此环境没有 `/dev/kvm` 无法本地运行（仅验证了脚本与文字）。CI API 34 冒烟同时接受韩语和英语区域设置。

---

## 许可证

GPL-3.0-only。第三方声明见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
UI 设计系统参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)；触发/日志事实参考 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)。
