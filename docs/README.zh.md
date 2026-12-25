# PadCTS

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS 图标" style="border-radius:24px;">

在 OPPO Pad Mini（OPD2515 · ColorOS 17）上**仅靠临时 root（`su`）**启动**即圈即搜和 Gemini** 的轻量安卓应用。

- **没有 Xposed、Vector、Zygisk 或桌面钩子** — 注入 `system_server` 的钩子（Vector/Zygisk）在这台平板上导致了 `oplus.fg` `DeadObjectException` 软重启崩溃。PadCTS 完全排除了这一类代码。
- **最小权限 · 0 个钩子** — 恰好请求 5 个权限：可选的 Breeno 日志监视用 3 个（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ 应用内更新用 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。没有 `READ_LOGS`、`WRITE_SECURE_SETTINGS`、外部存储或无障碍权限。root 仅用于执行 `su -c` 命令。
- **两个快捷设置磁贴** — `即圈即搜 (CTS)` 和 `Gemini`。点按后先收起通知栏再启动。
- **一键设置与恢复原厂** — 把 Google 设为默认助理、开关屏幕读取（Assistant can see the screen）、停用/重新启用 Breeno、只读检查 HeyTap 应用商店。第一次更改前会把原值备份到 `/data/adb/padcts/backup.env`。
- **可选的 Breeno 日志监视（默认关闭）** — 通过 `su` 读取 `logcat -b system`，检测长按底部导航栏（需停用 Breeno）和长按电源键来启动 CTS / Gemini。监视开启时**常驻预热助手**会预先绑定 `IVoiceInteractionManagerService`。
- **从最近任务隐藏开关（默认关闭）** — 只让本屏幕的任务不出现在最近任务中，无需 root 或钩子。
- **5 种可选应用图标（v0.2.1）** — 琥珀、靛蓝、极光、钛金、紫罗兰，通过 `<activity-alias>` 与 `DONT_KILL_APP` 切换。
- **6 种语言（v0.2.2）** — 한국어 · English · 中文 · 日本語 · Русский · ไทย；自动跟随设备语言（`zh-CN`/`zh-TW` → 中文），其他语言回退为 English。
- **交互式 STATUS 清单（v0.2）** — `N/7 已就绪` 徽章、9 个可点按行，带结果提示与修复方法。
- **应用内详细新手指南 + 一键 ADB 脚本（v0.2.9）** — GUIDE 卡片新增一览、与 Ember 的区别、10 个快捷链接按钮、6 步新手教程、常见问题，以及 PC（ADB）PowerShell/CMD 一键命令和复制按钮。`tools/setup-windows.ps1` 会自动安装 ADB（如缺失）和所需 APK、检查 Google 应用、在确认后应用可选的安全 ADB 设置，并输出 PASS/FAIL/SKIP/UNKNOWN 汇总表。

- **Liquid Glass UI + 3 个标签页（v1.0.0）** — 用纯 Android API 实现半透明玻璃表面（`LiquidGlassDrawable.java`：上→下光泽、1dp 镜面渐变边框、柔和外阴影、200ms 滑动选择指示器、`onDraw` 零分配、API 28~35 安全回退）。底部**浮动胶囊导航栏**把界面分为 **首页（状态·执行）/ 设置 / 指南**，页面滚动底部留出胶囊栏高度。
- **应用内更新（v1.0.0）** — 打开应用时每天静默检查一次 GitHub 最新发布；有新版本时弹出 Liquid Glass 弹窗（`[稍后]` / `[更新]`）。下载 APK 与 SHA-256（API `digest` 或 `.sha256` 资产），**校验哈希后**才写入应用私有的 `cache/updates/`；无安装权限时引导到 `设置 → 安装未知应用`，允许后用 `ACTION_VIEW` 打开安装界面。非导出 `UpdateProvider` 只读提供 `cache/updates/PadCTS-*.apk`。
- **桥接重构 + 如实重连（v1.1.1）** — Breeno 日志监视不再放弃：`su logcat` 桥接断开后以 1 秒→60 秒的有上限退避无限重连；屏幕关闭或锁定时不启动 `su`，每 60 秒复查一次，亮屏或解锁时立即重连；看门狗检查读取线程和常驻助手；通知、TRIGGERS、STATUS 如实显示“重新连接中”、次数与原因；重启后临时 root 恢复、打开应用时会续接此前开启的监视。仍是 `su -c logcat`，无 READ_LOGS、无 LogcatManager 弹窗、5 个权限、0 钩子。
- **应用内更新检查 (v1.1.1)** — 安装前比对已安装应用与下载 APK 的签名证书，签名密钥不同时明确提示（应用信息 → 卸载），不再让系统安装器报晦涩错误；[稍后] 改为 24 小时暂缓（不再永久跳过该版本）；检查失败 15 分钟后重试；清理已过期的待安装 APK。
- **应用内图标 + 自动主题 (v1.1.1)** — 顶部标志跟随所选启动器图标（5 种）；主题新增 **自动（系统）**（跟随 `UI_MODE_NIGHT_MASK`），系统切换深色模式时画面、底部坞与 Liquid Glass 立即变色（6 种语言）。
- **监视恢复 + 底部坞模糊/自动隐藏（v1.1）** — Breeno 日志监视意外中断时，以 1 秒→16 秒的间隔最多自动重试 5 次，亮屏时提前执行等待中的重试（用户主动关闭的监视不会自动开启）。底部胶囊栏后方加入真实模糊（API 31+），向下滚动时隐藏、向上滚动时重新出现。v1.1 使用与 v1.0.0 · v0.3.x 相同的原始签名密钥：v1.0.0 可直接覆盖更新，使用新密钥的 v1.0 需先卸载。
- **修复被暂停/冻结的 root logcat 在 watch-stop 后仍然存活的问题 (v1.2.4)** — `padcts.sh` 的 `watch-stop`、`warm-stop` 和 `warm`（替换旧助手）用默认信号 SIGTERM 终止通过 cmdline 校验的 watcher/warm pid。但被 SIGSTOP 暂停的任务（状态 `T`）或被 ColorOS Hans 的 cgroup freezer 冻结的任务（`wchan` `do_freezer_trap`、`cgroup.events` `frozen 1`）无法处理 TERM——信号只能等待 SIGCONT——因此 `watch-stop` 已删除 `watch.pid` 之后，卡住的 root logcat 仍然存活，成为再也找不到的孤儿并占着应用的管道，重连又在它旁边启动了新的监视。现在通过校验的 watcher/warm pid 一律用 `kill_hard`（SIGKILL，对已暂停和已冻结的任务也会立即生效）终止；logcat 和热助手退出时都没有需要 flush 的内容。新增 8 项检查证明被 SIGSTOP（状态 T）的 watcher 和 warm 助手确实被终止——在修复前的脚本上有 4 项失败。
- **滑块轨道按 8 dp 设计厚度绘制 (v1.2.3)** — 平台 SeekBar 会把内容高度整块交给进度 Drawable，而 `AbsSeekBar.onMeasure` 让该高度不低于 26 dp 的滑块头，因此 v1.2.1/v1.2.2 的自定义 `SliderTrack` 实际画成 26 dp 高的双色胶囊（低百分比填充也是 26 dp），而不是设计的 8 dp 圆角轨道。新增纯 Java `GlassSliderTrack` 几何：厚 8 dp、在边界内垂直居中、半径 4 dp、最小填充段为一个厚度（8 dp）。
- **弹窗彻底排除在透明度滑块之外 · 干净的纯中性白/深色背景 · 电池空闲优化 (v1.2.2)** — 所有模态对话框（启动更新弹窗、安装权限提示、签名不匹配对话框——全部 `STYLE_DIALOG`）现在完全不受 `dock_glass_pct` 和 `card_glass_pct` 影响，在浅色/深色下始终为高对比不透明实体（填充 alpha 255 + 固定微弱光泽）。v1.2.1 的彩色渐变与径向光球全部移除，背景改为干净的中性两色：浅色 `#F7F8FA→#F5F6F8`，深色 `#101216→#0C0E12`。全量 UI 细节检查（浅色/深色 × 6 语言 × 360 dp～横屏）：未选中选择格边框更强（≥3:1）、100% 透明底部坞下选中胶囊仍清晰、26 dp 滑块头配 13 dp 偏移、BACKGROUND 三个快捷按钮整齐分组、LANGUAGE 自动单元格改为全宽、页脚与底部坞留出 58 dp。电池：底部坞背景模糊改为缓存快照的 dirty-only 重绘（仅页面实际重绘/动画/变化时），1 秒重连倒计时只在界面可见且确实在等待重连时运行。原签名密钥、5 个权限、0 个钩子不变。
- **紧急修复：100% 真正清澈的玻璃 · 底部坞/卡片透明度分离 · 浅色模式对比度 (v1.2.1)** — 7 层环境阴影与接触阴影现在用 clipOutPath 只画在玻璃外侧（v1.2 时画到玻璃内侧，导致 100% 看起来像不透明灰板）；100% 时卡片/底部坞的填充 alpha、顶部高光、底部反光以及底部坞背景模糊全部归零，只留下清晰的边框/内缘线与柔和外阴影。设置 → LIQUID GLASS 现有两个独立的 0~100% 滑块 —— **底部栏（程序坞）**（胶囊 + 选中胶囊 + 模糊，默认 50%）和 **卡片**（默认 20%，弹窗上限 50%）—— 各自只预览并保存自己的表面。未选中的选择格（主题 深色/浅色/自动、语言、图标）在浅色模式下也有可见底色和边框；滑块使用自定义圆形强调色滑块头 + 8 dp 圆角轨道，右侧 % 徽章与 0%/100% 标注在 360 dp 与横屏下都不会被裁剪；玻璃后面铺有柔和的天蓝/薰衣草渐变背景。旧 glass_pct 仅迁移到底部坞，卡片保持易读默认值。原签名密钥、5 个权限、0 个钩子不变。
- **后台设置快捷入口 · 启动时更新弹窗开关 · 0~100% Liquid Glass（v1.2）** — 首页新增 BACKGROUND 卡片，可直接打开 ColorOS 电池优化例外列表（`IGNORE_BATTERY_OPTIMIZATION_SETTINGS`，不增加权限）、ColorOS/OxygenOS 自启动与后台活动管理（按顺序尝试已知 OPlus 组件，任何失败都会被捕获并回退到应用信息 + 提示）以及应用信息；用 `PowerManager` 如实显示电池优化状态，权限仍恰好 5 个。设置 → 应用更新新增 **启动时更新弹窗提示** 开关（默认开启）：开启时打开应用即静默检查，有新版本立刻弹窗（2 分钟去重冷却、失败 15 分钟重试、同版本 [稍后] 24 小时暂缓、离线/403 静默跳过）；关闭后只剩手动 [检查更新] 按钮。设置新增 **LIQUID GLASS** 卡片与 0~100% 透明度滑块（实时显示百分比、拖动中实时重绘并自动保存、旧预设迁移）；玻璃质感升级为环境阴影 + 接触阴影、三段渐变底色、多段顶部高光、底部轻微反光、1 dp 渐变镜面边框与内侧细线边，并加大卡片/按钮/底部坞/页脚间距。仍为原签名密钥、5 个权限、0 个钩子。
- **窄窗口（360–480 dp）六语言布局（v1.1.8）** — 在多窗口/分屏窗口中，5 列图标单元（360 dp 时约 54 dp，而泰语 "ไทเทเนียม" 为 96 dp）、3 列语言网格（选中的 "English"/"Русский" 在 53 dp 处被省略）、STATUS 状态标签（泰语 "กำลังเชื่อมต่อใหม่" 约 192 dp 把名称挤到约 58 dp）、Liquid Glass 对话框按钮（半宽 92 dp，而俄语 "Открыть настройки" 为 154 dp）以及泰语自动单元会被裁切或挤压。`NarrowLayout`：低于 620 dp 时图标改为 3 列（3+2 带空占位，名称最多 2 行），低于 410 dp 时语言改为 2 列，低于 600 dp 时 STATUS 标签移到名称下方（名称最多 2 行）、对话框按钮全宽竖排（签名不匹配对话框始终竖排），并为标签页文字加上省略号兜底（目前都能放下）。原始签名密钥、5 项权限、0 个钩子不变。
- **主线线程投递前的接力 · 检查与下载队列分离（v1.1.7）** — `SingleFlight` 在结果于主线程投递前一直保持下载/检查槽位可接管，因此后台工作刚结束就重建的界面仍能接管回调，而不会把结果交给已销毁的界面。版本检查（`CHECK_NET`）与下载（`NET`）改用各自独立的单线程队列，检查不再排在下载之后等待。
- **残留待安装 APK 设置清理、检查中重建接管、直接启动安装界面（v1.1.6）** — 缓存 APK 文件已不存在（系统清理 `cache/updates` 或删除文件）或保存的名称不安全时，`UpdateCenter.pendingApk()` 以前只返回空串，把 `pending_apk`/`pending_sha` 键留在偏好设置里；现在 `AppUpdater.pendingState()` 判定 NONE/USE/CLEAR，CLEAR 时删除两个键。手动检查更新（或检查后安装）进行中界面重建时，以前会丢失 busy 行、守卫和结果；现在 `UpdateCenter.adoptCheck()`/`MainActivity.handleAdoptedCheckResult()` 让新界面恢复忙碌状态并接管结果（静默每日检查 `checkQuiet` 不接管）。`storeVerifiedApk()` 在 RuntimeException/Error 时也删除 `.part`，`downloadAndVerify()` 把整个后台任务包在一个 try 中并只调用一次 deliver()，不再让 `downloadInFlight` 永久卡住。`launchInstall()` 不再以 `Intent.resolveActivity()`（Android 11+ 受包可见性过滤，可能拒绝可用的安装）作为门槛，改为直接 startActivity 并处理 `ActivityNotFoundException`。WatcherService 全行审计未发现需改动之处。
- **更新下载中重建接管、通知权限关闭时诚实显示、投影列清理（v1.1.5）** — 更新下载期间界面重建（系统重建、后台“不保留活动”）时，新界面通过 `UpdateCenter.adoptDownload` 接管完成回调，立即显示已验证的待安装 APK 并进入安装界面，不必等待手动刷新；主题按钮在更新检查/下载期间不再重建界面。通知权限关闭（Android 13+ 拒绝 POST_NOTIFICATIONS 或关闭应用通知）时，运行中的监视仍显示“运行中”，但 TRIGGERS 与 STATUS 会说明状态通知和[停止]按钮不可见，并指向应用内按钮。`UpdateProvider.query()` 会过滤 null/空白列名，`_data` 等未知列以 null 值返回，避免构建含空列名的 MatrixCursor。
- **重复电源键日志尾部、冻结监视诚实显示、更新 APK 原子保存（v1.1.4）** — `LogLineMatcher.Gate` 对每一条通过新鲜度检查的 `POWER` 行（包括被防抖拒绝的重复 `onLongPress`）都刷新 1 秒尾部时间（与 `OPD2515_CST` 相同），重复行的 Breeno 尾部不再在首行 1 秒之外误触发 HOME（即圈即搜）。`padcts.sh status` / `watch-status` 将停止（`T`）、僵尸（`Z`）或 cgroup 冻结（`do_freezer_trap`、`cgroup.events frozen 1`）的监视报告为 `watcher=stopped`（与 `watchAliveScript` 一致），`watch-stop` 仍会清理冻结的监视。验证过的更新 APK 先写入 `.part` 并 fsync、原子 rename 覆盖目标后才删除旧的 `PadCTS-*.apk` 与 `*.part`，写入失败也不会丢失之前验证好的待安装 APK。GUIDE FAQ 9 加入 ColorOS 应用快速冻结（`com.oplus.athena`）提示（6 种语言）。
- **安装按钮、重连倒计时与 watchAlive 加固（v1.1.3）** — 已知有新版本时，UPDATE 卡片始终保留醒目的 [安装更新 (v…)] 按钮，点了“稍后”也不必再绕 [检查更新] → 弹窗 → [更新]：重新检查后直接下载、校验 SHA-256 并打开安装界面（与 PadFont v1.1.1+ 同等）。重连提示的剩余秒数现在每秒递减（此前整个 60 秒退避期间一直显示“约 60 秒”），息屏延后重试时也会广播新的截止时间。root 存活探测改为在 `/proc/<pid>/stat` 最后一个 `)` 之后读取状态字母（旧 `cut -f3` 在进程名含空格/括号时会读错字段），并把被 cgroup 冻结的进程（`wchan do_freezer_trap` 或 `cgroup.events frozen 1`）也判定为停滞。签名检查接受密钥轮换的 lineage（安装签名包含在 APK 的历史中）。
- **更新回退 + 静默停滞看门狗（v1.1.2）** — GitHub API 返回 403（速率限制）时改用 `github.com/.../releases/latest` 302 标签回退构建资产 URL；API `digest` 与 `.sha256` 资产同时存在时必须一致才安装；签名比较使用支持密钥轮换的 `getSigningCertificateHistory()`；安装界面加入 `ClipData`、持久化“安装未知应用”设置往返状态，更新完成后立即清除残留的“新版本”标记。监视方面：`-T 1` 回放的历史行不再算作会话证明（仅 5 秒内的新日志行），亮屏时 45 秒无输出就执行 root 存活探测（`watch.pid` 存活、cmdline 仍为 logcat、`/proc` 状态非 T/Z），发现冻结或僵尸立即重连（`watch_reason_stalled`）；热助手启动失败后 60 秒才重试。
版本：**v1.2.4** (v1.2.4: stopped/frozen watcher really killed by SIGKILL · v1.2.3: slider track painted at its 8 dp design thickness · v1.2.2: pop-ups excluded from sliders · neutral white/dark background · UI detail audit · idle battery fixes · v1.2.1（v1.2.1：100% 真正清澈玻璃 · 底部坞/卡片透明度分离 · 浅色对比度 · 氛围背景 · 与 v1.1.5 · v1.1.4 · v1.1.3 · v1.1.2 · v1.1.1 · v1.1 · v1.0.0 · v0.3.x 相同的原始签名密钥 · OPD2515 · ColorOS 17 实机验证完成 · Liquid Glass UI + 3 个标签页 · 应用内更新（弹窗·403 回退·SHA-256 交叉校验·签名检查·安装·原子保存）· 自动主题 · 应用内图标 · 静默停滞看门狗（含 cgroup 冻结）· 实时重连倒计时 · 重复电源尾部修复 · 冻结监视诚实显示）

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
| 所需权限 | 5 个（监视 3 + 更新用 `INTERNET`·`REQUEST_INSTALL_PACKAGES`）· 0 个钩子 | 多个 + 模块 | 无障碍、通知等 |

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

## 实机必备提示（OPD2515 · ColorOS 17 确认）

> 在 OPD2515 · ColorOS 17 实机上已确认**长按电源键（Gemini）**与**长按底部导航栏（即圈即搜）**均成功运行。

1. **Breeno（`com.heytap.speechassist`）显示“不存在（已删除）”时如何恢复** — 如果 Breeno 被删除导致底部导航栏检测失效，请在 PC 上依次运行以下两条命令：先恢复系统内置应用，再只停用而不卸载。

   ```sh
   adb shell cmd package install-existing com.heytap.speechassist
   adb shell pm disable-user --user 0 com.heytap.speechassist
   ```

2. **底部导航栏无反应时，开启手势引导栏设置** — 平板 **设置 → 系统导航 → 手势 → “长按手势引导栏以激活 Breeno”**。若此项关闭，即使 Breeno 已停用（`disabled-user`），日志也不会输出。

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

---

## 权限 · 安全

- 恰好请求 **5 个权限**：可选的 Breeno 日志监视用 3 个（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ 应用内更新用 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）。
- **`INTERNET` 只用于检查并下载应用更新。** GUIDE 链接仍用 `Intent.ACTION_VIEW` 打开外部浏览器；应用只下载 GitHub 最新发布 JSON 与 APK、SHA-256 文件。没有 `READ_LOGS`、`WRITE_SECURE_SETTINGS`、外部存储或无障碍权限。
- **更新文件只有在 SHA-256 校验通过后**才写入应用私有的 `cache/updates/`；非导出 `UpdateProvider`（exported=false）只读提供 `cache/updates/PadCTS-*.apk`。无权限时引导到 设置 → 安装未知应用，允许后打开 `ACTION_VIEW`。
- **仅 `su` · 0 个钩子。** root 仅用于 `su -c` 命令。
- 不会保存或外传任何日志内容，只处理结构化的事件类型。

---

## 与 PadFont 一起使用

本应用与 [PadFont](https://github.com/WaraGe/PadFont/releases/latest) 配套：字体用 PadFont，即圈即搜和 Gemini 用 PadCTS，共用同一个 `su`（KernelSU v3.3.1）。一键脚本加 `-InstallPadFont` 可同时安装 PadFont。

---

## 诚实的限制

> **没有 Vector 钩子时，系统会阻止拦截底部手势栏和硬件电源键，因此 PadCTS 用快捷设置磁贴、一键启动和 Breeno 日志监视安全地替代。**

- 真正的钩子拦截需要 Vector/Zygisk 在 `system_server` / `com.android.launcher` 内运行。PadCTS 不采用这种方式。
- 取而代之提供三条安全路径：(1) 快捷设置磁贴，(2) 应用内一键测试按钮，(3) `su` 日志监视。
- ✅ **已在真实 OPD2515 · ColorOS 17 设备上验证** — 长按电源键（Gemini）和长按底部导航栏（即圈即搜）均成功。直接调用（`showSessionFromSession`）和日志模式基于 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) 在 OPD2515 上的观察。
- 两条实机必备提示已写在上方章节与应用内 GUIDE 中。

---

## 界面结构

底部**浮动 Liquid Glass 胶囊导航栏**切换 3 个标签页（选择指示器 200ms 滑动）。每个标签页 ScrollView 底部留出胶囊栏高度的内边距。

| 标签页 | 卡片 | 内容 |
|---|---|---|
| 首页 | Header | `PadCTS` · 深色/浅色主题切换 · 刷新状态 |
| 首页 | STATUS · 当前状态 | `N/7 已就绪` 徽章 · 点按重新检查 + 结果提示 + 修复方法 · 9 项 |
| 首页 | TRIGGERS · 一键启动 | 测试即圈即搜 · 测试 Gemini（**耗时 ms·路径提示**）· 快捷设置磁贴说明 · **Breeno 日志监视开关** |
| 首页 | SETUP · 一键设置与恢复原厂 | 设为默认 Google 助理 · 屏幕读取开关 · 启用 Google 应用 · **停用/重新启用 Breeno** · 恢复原厂 |
| 设置 | THEME · 主题 | 深色 / 浅色（立即生效） |
| 设置 | LANGUAGE · 语言 | 自动（设备语言）· 한국어 · English · 中文 · 日本語 · Русский · ไทย |
| 设置 | ICON · 应用图标 | 5 种预览（琥珀·靛蓝·极光·钛金·紫罗兰） |
| 设置 | RECENTS · 从最近任务隐藏 | 最近任务隐藏开关（默认关闭） |
| 设置 | UPDATE · 应用更新 | `[检查更新]` · 每天自动 1 次 · 上次检查时间 · 新版本弹窗（`[稍后]`/`[更新]`）· SHA-256 校验 · 打开安装界面 |
| 指南 | GUIDE | 新手详细指南 · **实机必备提示 2 条** · 10 个快捷链接 · 6 步教程 · 8 条常见问题 · PC（ADB）PowerShell/CMD 命令 + 复制 · 诚实的限制 |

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

模拟器 UI 冒烟测试（`ci/emulator-smoke.sh`）在 API 34 运行，依次切换首页、设置、指南标签页，以 **韩语|英语** 对检查卡片文本。

---

## 变更（v1.1.1）

- **对照 JngVedere/OPD2515_CST 重构桥接** — 移除 5 次后放弃的上限；WatchPolicy 以 1 秒→2 秒→4 秒→8 秒→16 秒→30 秒→60 秒退避无限重连（健康会话后重置）；屏幕关闭或锁定时不启动 `su`（每 60 秒复查 + 亮屏/解锁立即唤醒）；看门狗检查读取线程与常驻助手；通知·TRIGGERS·STATUS 如实显示 关闭/启动中/运行中/重新连接中；重启后 root 恢复时自动续接保存的监视。
- **应用内更新修复** — 安装前比较签名证书（签名密钥不同时明确提示并打开应用信息→卸载），[稍后] 改为 24 小时暂缓，失败检查 15 分钟后重试，清理过期待安装 APK，添加 GitHub API 版本头。
- **应用内图标与自动（系统）主题** — 顶部标志跟随所选图标；主题为深色 / 浅色 / 自动（系统）六种语言，系统切换深色模式时无需重建界面即可刷新画面、状态栏、底部坞与玻璃颜色。
- 文件：`PadCTS-1.1.1.apk` + `PadCTS-1.1.1.apk.sha256` · versionName `1.1.1` · versionCode `32`。

## 变更（v1.1）

- **签名密钥已恢复** — v1.1 使用 v1.0.0、v0.3.x 的原始 PadCTS 发布密钥（证书 SHA-256 `baebebd3…66fdff`，CN=PadCTS Release）重新构建并签名。v1.0.0 用户可直接覆盖更新（应用内更新或 `adb install -r`）。使用新密钥的 v1.0（2026-12-25 01:05 KST）安装者需先卸载应用，应用内数据会被清除。
- **包含 v1.0 的改进** — Breeno 日志监视意外中断时最多自动重试 5 次（1 秒→16 秒间隔），亮屏时提前进行等待中的重试；监视服务通过 `START_STICKY` 与启动次数（`watch_boot`）检查恢复，再次打开应用时自动重新启动此前开启的监视；底部停靠栏背景模糊（API 31+ `RenderEffect`）与滚动自动隐藏；深色/浅色调色板整理。
- 文件：`PadCTS-1.1.apk` + `PadCTS-1.1.apk.sha256` · versionName `1.1` · versionCode `31`。

## 变更（v1.0.0）

- **🎉 PadCTS v1.0.0 正式发布** — 在 OPD2515 · ColorOS 17 实机上确认长按电源键（Gemini）与长按底部导航栏（即圈即搜）均成功。
- **Liquid Glass UI + 3 个标签页** — 底部浮动胶囊导航栏（**首页 · 设置 · 指南**）、200ms 滑动选择指示器、光泽·1dp 镜面渐变边框·柔和外阴影（`LiquidGlassDrawable.java`，`onDraw` 零分配，API 28~35 安全回退）。卡片和更新弹窗使用同一玻璃表面，原有功能 100% 保留。
- **应用内更新** — 每天静默检查 GitHub 最新发布 → 新版本 Liquid Glass 弹窗（`[稍后]`/`[更新]`）→ APK + SHA-256（API `digest` 或 `.sha256`）校验 → 非导出 `UpdateProvider` → 安装界面（`ACTION_VIEW`）。
- **权限如实更新为 5 个** — 监视 3 个（`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE`、`POST_NOTIFICATIONS`）+ 更新 2 个（`INTERNET`、`REQUEST_INSTALL_PACKAGES`）· 无 `READ_LOGS` · 无 `WRITE_SECURE_SETTINGS` · 无外部存储 · 0 个钩子。
- **实机必备提示 2 条** — Breeno 恢复命令（`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`）与 **设置 → 系统导航 → 手势 → “长按手势引导栏以激活 Breeno” ON**。
- **文档整理** — 历史变更（`v0.1.0` ~ `v0.3.3`）移至 [`CHANGELOG.md`](../CHANGELOG.md)。
- 文件：`PadCTS-1.0.0.apk` + `PadCTS-1.0.0.apk.sha256` · versionName `1.0.0` · versionCode `29`。

## 许可证

GPL-3.0-only。第三方声明见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
UI 设计参考 [`wolfdate25/ember`](https://github.com/wolfdate25/ember)；触发/日志事实来自 [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)（其 `scripts/adb_setup.ps1` 启发了可选 ADB 设置与汇总表的做法）。
