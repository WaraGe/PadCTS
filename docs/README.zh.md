<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | **中文** | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="PadCTS 图标" style="border-radius:24px;">
</p>

**v2.0.0** · **最终稳定化正式版 —— 不新增功能，全面代码审计与收尾 4 项（`WatcherService.lastEventText` 类型安全读取偏好 · `LiquidGlassDrawable.uiPrefs` 防护快照 · `UpdateCenter.pendingApk` 安装后清理遗留的待安装 APK · `MainActivity` 通知权限请求中重建时保留 `notifRequestForWatch`）+ 858 条字符串 × 6 种语言与 UI/UX 收尾复查 + 文档整理** — 面向中国版 OPD2515 的最后稳定化版本；在国际版（global ROM）上，基本功能（快捷设置磁贴、首页一键启动、应用内更新）仍可正常使用。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v2.0.0 发布说明](releases/v2.0.0.md)。

> **国际版（global ROM）说明** · 本版本是以中国版 OPD2515（ColorOS 17）为基准的最后稳定化版本。在国际版（OPD2516 等）上，即使没有 Breeno 日志监视，**基本功能**（两个快捷设置磁贴——即圈即搜·Gemini、首页一键启动、临时 root `su` 调用、应用内更新）仍可照常使用。

**v1.3.26** · **存储空间清理提示（`UpdateStorage` — 以十进制 `KB`/`MB` 显示已下载的更新文件与旧的 `.idsig`/`.part` 残留并一键清理 · NOFOLLOW · 目录安全，NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 对齐）+ `[记录摘要]` 快捷按钮最近失败优先·交替分配（`UpdateHistory.SummaryShortcut` · `summaryFilterShortcuts` · `newestFailure`，隐藏 0 条分类）+ 下载记录行 HTTP 5xx 分类标签统一（`HTTP 503 (HTTP 5xx)`，`reasonLabel`）+ 交叉补丁 · 深度审计（`DownloadHistory.normalizeFilter` 长度上限 · `showInstallBlockedDialog(reason, fileName)` · `pendingSizeBytes` NOFOLLOW）** — 旧的更新残留可一键清理，记录摘要会把剩余一个快捷位置交给更新的失败并交替分配两个，HTTP 5xx 失败显示为 `HTTP 503 (HTTP 5xx)`。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.26 发布说明](releases/v1.3.26.md)。

**v1.3.25** · **TLS 专用失败分类标签与计数（`UpdateHistory.FILTER_TLS` · `DownloadHistory.FILTER_TLS`，`failureCategory` · `failureClassOf`，`update_dl_class_tls`，标签 `TLS 1` · 分类计数 · `[记录摘要]` 快捷按钮，PayCal v0.6.9 · SmoothOS v0.6.4 对齐）+ 再次点按分类标签时清除回 `全部` 并补强焦点/无障碍（`toggleSelection`，`pendingChipFocusTag` · `focusChipView`，快捷按钮 `应用筛选：…` TalkBack 文案，SmoothOS v0.6.4 · PadRemote v0.1.41 对齐）+ 待安装 APK 的 minSdk/相同 versionCode 提前提示，拦截时禁用 `[安装]` 并提示 `[删除文件]`（`pendingCompatNotice`，`InstallCheck.pendingBlock`，`update_install_blocked_btn`，`update_pending_delete_hint`）+ 其他失败专用下一步（`update_next_other`，`categoryNextAction`，v1.3.24 候选 2）+ 交叉补丁 · 深度审计（`installedVersionCodeCache`）** — TLS 失败拥有独立标签与计数，再次点按分类标签会回到 `全部`，无法安装的待安装 APK 会提前提示并锁定 `[安装]`。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.25 发布说明](releases/v1.3.25.md)。

**v1.3.24** · **检查记录 6 条以上默认折叠为最新 5 条 + `[查看全部]`（`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`·`collapsible`·`visibleRecords`，PayCal v0.6.8·PadRemote v0.1.40·SmoothOS v0.6.2 对齐）+ `[记录摘要]` 筛选状态行与失败分类快捷按钮（最多 2 个、全部按钮 ≤6 个，`UpdateHistory.filterShortcutLabel`·`DownloadHistory.filterShortcutLabel`·`DownloadHistory.visibleCategoryFilters`，`SUMMARY_MAX_FILTER_SHORTCUTS = 2`）+ 未知下载结果代码统计一致 + `[撤销]` 确认框在界面重建后保留（`undoDialogKind`·`restoreUndoDialogAfterRecreate`·`canUndo`·`undoableCheckHistoryCount`·`dialogDismissHook`）+ 交叉修补·深度审计（`UpdateHistory.line` 优先按 400 字详情分类）** — 检查记录超过 5 条时折叠为最新 5 条，摘要对话框提供「检查 · HTTP 5xx 1」「下载 · HTTP 5xx 1」快捷按钮，点击后开启卡片筛选并展开记录；界面重建后一次性撤销确认框仍会显示。详情见 [CHANGELOG.md](CHANGELOG.md) 与 [v1.3.24 发布说明](docs/releases/v1.3.24.md)。

**v1.3.23** · **启动时一次性清理·迁移筛选偏好（`isValidFilter` · `sanitizeStoredFilter` · `migrateStoredFilter`、`UpdateHistory.PREF_FILTER` · `DownloadHistory.PREF_FILTER`、`MainActivity.cleanUpdateFilterPrefs`）+ HTTP 5xx / TLS 专用标签与下一步（`update_next_5xx` · `update_next_tls` · `update_dl_next_5xx` · `update_dl_next_tls`、`检查失败详情 · HTTP 5xx` · `下载失败详情 · HTTP 5xx`）+ 按 400 字存储详情分类（`UpdateHistory.classifyText` · `classifySource`，`failureCategory` · `nextAction` · `detailTitle` · `summaryLine` 优先读取详情）+ 对话框高度下限（`NarrowLayout.dialogBoxCapPx`、`GlassDialogBox`）+ `[分享诊断]` 抬头 `effectiveFilter` 一致 + 交叉修补 · 深度审计）** — 损坏或未知的筛选值会在启动时清理一次，带空格的有效键会迁移为精确键。HTTP 5xx 与 TLS 失败获得各自的下一步提示和 `HTTP 5xx` 详情标题，分类读取 400 字详情而不会漏掉被卡片截断的状态码，对话框在矮窗口和大字体下也会保住底部按钮。详情见 [CHANGELOG.md](CHANGELOG.md) 与 [v1.3.23 发布说明](docs/releases/v1.3.23.md)。

**v1.3.22** · **检查记录失败分类筛选芯片（`UpdateHistory.FILTER_HTTP_403` · `FILTER_HTTP_5XX` · `FILTER_TIMEOUT` · `FILTER_OFFLINE` · `FILTER_OTHER`，`failureCategory` · `visibleCategoryFilters` · `effectiveFilter`，数量徽标）+ 检查·下载失败分类数量（`categoryCountsLine` · `summaryCategoryLine` · `diagShareCheckLine`，`[分享诊断]` 头部先检查分类后下载分类）+ 已删除记录一次性撤销（`UpdateCenter.undoClearCheckHistory` · `undoClearDownloadHistory`，`CHECK_HISTORY_LOCK`，`[撤销]` 确认窗口）+ 下载记录折叠为最新 5 条（`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6`，`update_dl_history_open`）+ `[记录摘要]` 筛选状态·失败分类行（4 参数 `summaryDialogBody`）+ 安装前兼容性检查共享一次归档读取（`AppUpdater.InstallArchive` · `InstallArchiveCache`，`InstallCheck`，`UpdateCenter.pendingInstallArchive`）+ 交叉补丁·深度审计）** — 检查记录除三个基本芯片外，还可用 HTTP 403、HTTP 5xx、超时、离线、其他失败分类芯片筛选；已清空的记录可在 `[撤销]` 确认窗口恢复一次。下载记录超过 5 条时折叠为最新 5 条，`[记录摘要]` 显示所选筛选与失败分类数量，安装前兼容性检查复用卡片已读取的归档缓存。详见 [CHANGELOG.md](CHANGELOG.md) 与 [v1.3.22 发布说明](docs/releases/v1.3.22.md)。

**v1.3.21** · **待安装 APK 元数据缓存 + 与签名缓存共享一次归档读取（`AppUpdater.PendingMeta` · `PendingMetaCache`，`UpdateCenter.readPendingArchive`，路径 · 大小 · 修改时间键）+ 检查/下载记录上限 5/3 → 10 条（`UpdateHistory` · `DownloadHistory` `MAX_RECORDS = 10`，`MAX_RAW_CHARS = 16384`，丢弃最旧记录保护，兼容旧 5/3 条 JSON）+ 最近 4 秒区间平均剩余时间（`UpdateProgress.EtaWindow`，计入停滞时间 `nowElapsedMs`）+ `[分享诊断]` 页眉的失败分类计数与成功率趋势（`DownloadHistory.categoryCountsLine`，`UpdateHistory.diagShareDownloadLine`）+ 记录摘要对话框滚动上限（`CappedScrollView` · `GlassDialogBox`，屏幕高度 85 % · 最小 72 dp）** — 待安装 APK 的签名指纹、匹配状态与版本元数据通过一次归档读取缓存；检查与下载记录保留 10 条；下载剩余时间按最近 4 秒速度计算并计入停滞时间；分享诊断页眉增加下载失败分类计数与成功率趋势；记录摘要对话框正文在 85 % 高度内滚动。详见 [CHANGELOG.md](CHANGELOG.md) 与 [v1.3.21 发布说明](docs/releases/v1.3.21.md)。

**v1.3.20** · **下载记录新增 HTTP 5xx 与其他失败过滤器（`DownloadHistory.FILTER_HTTP_5XX` · `FILTER_OTHER`，共 9 个分类芯片，每个失败都恰好归入一个分类）+ `effectiveFilter` 规则统一（成功芯片为 0 条、记录为 0 条时保留已选过滤器，只有消失的失败分类回到「全部」）+ 记录摘要中的成功率趋势行（`DownloadHistory.trendLine` · `UpdateHistory.checkTrendLine`，`成功率趋势 · 之前 2 次 50% → 最新 1 次 100%（上升）`）+ `[记录摘要]` 的清空检查记录、清空下载记录快捷按钮（`showGlassDialog` 数组重载，沿用数量确认窗口）+ 待安装 APK 签名状态与指纹缓存（`AppUpdater.SignerCache`、`UpdateCenter.pendingSignerInfo`，按路径·大小·修改时间缓存）** — 下载记录现在可以用 `HTTP 5xx` 与「其他失败」芯片筛选所有失败，`[记录摘要]` 会显示成功率趋势并提供清空检查/下载记录的快捷按钮。待安装 APK 的签名状态和指纹只读取一次并按文件键缓存。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.20 发布说明](releases/v1.3.20.md)。

**v1.3.19** · **下载记录按失败分类筛选的筛选条与数量徽标（`DownloadHistory.FILTER_*` · `failureClassOf` · `visibleFilters` · `effectiveFilter`，`全部 3 · 成功 1 · HTTP 403 1 · 超时 1 · 校验不匹配 1 · 校验文件损坏 1 · 存储空间不足 1`，按筛选重新计算统计和数量，隐藏 0 条分类并保留所选筛选条，消失的分类回到全部）+ 检查与下载记录统一摘要对话框（`UpdateHistory.summaryDialogBody` · `checkStatsLine`，`[记录摘要]`：成功率 · 平均 ms · 数量 · 最新失败分类，`[复制]` · `[分享]` · `[关闭]`）+ 仅最新失败提供 `[重新下载]`（`DownloadHistory.newestFailure` / `isNewestFailure`）+ 待安装 APK SHA-256 缓存 `AppUpdater.ShaMatchCache`（路径 · 大小 · 修改时间 · 预期摘要为键，重绘卡片不再重复哈希 1.4 MB）+ 成功详情签名密钥行（`DownloadHistory.signerLine`，`待安装 APK 签名密钥 · baebebd3…66fdff · 一致`）+ 交叉补丁与审计（清空记录时筛选重置为全部，避免新记录被隐藏；`pendingApk` SHA 校验；`sha256Hex` / `fileMatchesSha256` / `pendingSizeBytes` / `UpdateProvider.resolveApk` NOFOLLOW 守卫；签名状态与指纹每次渲染只读取一次）** — 下载记录可按 `全部 · 成功 · HTTP 403 · 超时 · 校验不匹配 · 校验文件损坏 · 存储空间不足` 筛选并显示数量徽标，`[记录摘要]` 把检查与下载记录的成功率、平均 ms、数量、最新失败分类集中在一个界面，并可用 `[复制]` · `[分享]`。`[重新下载]` 只出现在最新失败上，待安装 APK 的 SHA-256 结果会被缓存，重绘卡片不再重复哈希 1.4 MB。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.19 发布说明](releases/v1.3.19.md)。

**v1.3.18** · **按平均速度显示剩余时间（`UpdateProgress.etaSeconds` · `etaText` · `progressBody`，`正在下载 45% · 626 KB / 1.39 MB · 剩余约 3 秒`，`UpdateCenter.downloadStartedNanos`，重试中省略）+ `.sha256` 校验文件本身损坏的原因细分（`AppUpdater.parseSha256Asset` `len65` · `name` · `two` · `empty` · `format` → `校验文件损坏` 标签、原因行、`update_sha_asset_failed`、`sha-asset:<原因>`，与 `校验和不匹配`、`API 摘要不匹配` 分开）+ 下载结果计数（`DownloadHistory.countsLine` `成功 1 · 取消 1 · 失败 1 · 校验文件损坏 ×1`，12 参数 `diagnostics` `下载次数：`）+ 记录 3 条以上折叠（`UpdateHistory.recordsCompressible` · `recordsSummary` · `recordsToggleLabel` · `recordsToggleA11y`，`update_records_open`，`[展开记录]` / `[收起记录]`）+ `[删除文件]` 确认窗口（`confirmDeletePendingApk`，文件名 · 十进制大小 · SHA-256 前缀）+ 失败详情中的待安装文件清理（四按钮纵向排列）与正文选择复制 + 交叉补丁与审计（空时间 TalkBack 文案、待安装 APK NOFOLLOW 防护）** — 下载过程中会显示 `剩余约 3 秒` 这样的剩余时间；公开的校验文件本身损坏时以 `校验文件损坏` 报告原因（65 位十六进制、两个不同摘要、文件名中的摘要、空文件、格式错误）。下载记录新增结果计数行，确认记录与下载记录都达到 3 条以上时折叠为一行摘要和 `[展开记录]`，`[删除文件]` 会先显示文件名、大小和 SHA-256 前缀再确认。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.18 发布说明](releases/v1.3.18.md)。

**v1.3.17** · **待安装更新文件清理 + 下载记录详情联动（`DownloadHistory.pendingSummary` · `detailOpenable` · `rowA11y`、`UpdateCenter.pendingSizeBytes` · `deletePendingApk`，卡片与成功详情 `[删除文件]`，符号链接仅删链接、保留目录）+ 错误标签明确化（`校验和不匹配` 与 `API 摘要不匹配` 分开、SHA 前 8 位摘要、`shaWant`/`shaGot`）+ 分块下载从 `0 B` 起显示十进制已收大小而非 0% + 交叉补丁与审计（`wholeElapsed` 仅接受整数、空时间行拦截）** — 下载详情会显示已下载的更新文件名、十进制大小与 SHA-256 前缀并提供 `[删除文件]`，已下载更新卡片也新增删除按钮。哈希失败分为校验和不匹配与 API 摘要不匹配。没有 Content-Length 的分块下载从开始就显示已收大小。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.17 发布说明](releases/v1.3.17.md)。

**v1.3.16** · **下载记录成功率与平均耗时一行（`DownloadHistory.statsLine`、11 参数 `UpdateHistory.diagnostics`，`最近 3 次中成功 1 次（33%）· 平均 447 ms`） + 失败详情 `[复制]` 与失败行长按复制（`MainActivity.copyDownloadDetail`、5 参数 `Views.detailRow`、`DownloadHistory.detailRowA11y`、诚实提示） + 交叉补丁与审计（`CANCEL_LOCK` · `DOWNLOAD_HISTORY_LOCK` · `downloadWorker == Thread.currentThread()` 的 finally 竞争、完成前取消卡死修正、空间不足标题分类）** — `下载记录（最近 3 条）` 标题下方新增一行成功率和平均耗时，失败详情对话框的 `[复制]` 或长按失败行可复制已遮盖的详情。诊断报告也包含 `下载统计:` 一行。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.16 发布说明](releases/v1.3.16.md)。

**v1.3.15** · **失败下载记录行点按详情 + `[重新下载]`（`DownloadHistory.detailTitle`/`detailMessage`/`detailA11y`/`nextAction`/`retryable`，48 dp `Views.detailRow` · TalkBack，最多 200 字符的令牌掩码原因、耗时 ms、下一步，与 `[安装更新]` 共用重新检查→下载的 `checkThenDownload` 路径）+ 下载耗时 ms 单调时钟（`UpdateProgress.elapsedMs`、`"ms"` JSON，显示在记录行与诊断中）+ 进度 TalkBack polite 实时区域（10% / 1 MB 朗读步进，重试/取消立即提示）+ 审计（单一 `finishedAt` 时间一致、损坏的 `ms` 读为 0、15 sp 1.15× 预算）** — 点按 `下载记录（最近 3 条）` 中的失败行，会弹出包含掩码后的完整原因、耗时（ms）和下一步的对话框，可重试的失败带有 `[重新下载]` 按钮。记录行与诊断报告会显示 `成功 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk` 这样的耗时，下载过程中 TalkBack 仅按 10%（或 1 MB）为单位朗读进度。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.15 发布说明](releases/v1.3.15.md)。

**v1.3.14** · **横向进度条（`UpdateProgress.barState` 确定式 0..100，总量未知时流动条，纯单色 `Views.SliderTrack`、0% 渐变，取消/完成/失败时隐藏）+ 最近 3 条下载记录（`DownloadHistory`、`下载记录（最近 3 条）`·`[清空记录]`·诊断报告区块）+ 用户界面指示（折叠帮助 `?` 字形 → 圆形线框 `ⓘ` 图标、展开时 `×`，整个标题行可点按）+ 交叉补丁（`Authorization: Bearer ghp_…` 双重打码规范为 `Bearer ***`，`DOWNLOAD.peek()` 仅在主线程）+ 审计（`startUpdateDownload()` 先启动再渲染，取消按钮与进度条立即出现；过晚取消不打开安装器（`CANCEL_TOO_LATE`））** — 下载更新 APK 时进度行下方出现纯单色横向进度条，随 0..100 填充（总量未知时流动），取消、完成或失败时消失。更新卡片新增最近 3 条下载记录（`成功 · 12-29 22:10 · PadCTS-1.3.14.apk` 等）与 `[清空记录]` 按钮，折叠帮助由裸 `?` 改为圆形 `ⓘ` 图标，整个标题行均可点按展开。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.14 发布说明](releases/v1.3.14.md)。

**v1.3.13** · **下载进度（%）显示（`正在下载 45% · 626 KB / 1.39 MB`，十进制单位，未提供 Content-Length 时仅显示已收字节 `正在下载 621 KB`，64 KB 与百分比步进节流，重试时重置为 `(0, -1)`）+ 按筛选条件的统计（`成功率 60% · 平均 5,005 ms`）+ 诊断报告扩展（`折叠状态`·`上次下载结果`）+ 交叉补丁（短的 `X-Api-Key`/`X-Auth-Token` 值也会打码，空记录渲染不再删除筛选 pref）+ 审计（取消文案保留、不可变进度快照、最后一个字节必发）** — 下载更新 APK 时，进度行会变为 `正在下载 45% · 626 KB / 1.39 MB`；没有 Content-Length 时只显示已收字节，不编造百分比。所选筛选标签下方新增该筛选的 `成功率 60% · 平均 5,005 ms` 一行，[复制诊断]/[分享诊断] 报告新增 `折叠状态` 与 `上次下载结果`。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.13 发布说明](releases/v1.3.13.md)。

**v1.3.12** · **更新下载重试 3 次（800/1,600 ms）·3 分钟预算·[取消下载]·`再次尝试 1/2` + `.part` 安全清理（不跟随符号链接/目录、Error 时也不残留）·声明的 Content-Length 超过 64 MB 读取前拒绝·ENOSPC 立即停止 + 交叉补丁（[分享诊断] 标题 `PadCTS v1.3.12 诊断`、正文页首 `已选筛选：… · 摘要`、无分享应用时 `没有可分享的应用，已复制`）+ 审计（storeVerifiedApk 符号链接拦截、缩小清理范围、pending prefs 保护）** — 更新 APK 先写入 `.part`，最多尝试 3 次（800 ms → 1,600 ms），整个下载受 3 分钟预算限制；重试期间显示 `再次尝试 1/2` 与 **[取消下载]**。声明的 Content-Length 超过 64 MB 时在读取前拒绝，短读会重试，存储空间不足（ENOSPC）会立即停止。[分享诊断] 会自动加上标题与页首（`已选筛选：全部 5 · 成功 3 · 失败 2`）。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.12 发布说明](releases/v1.3.12.md)。

**v1.3.11** · **最近成功率一行（`最近 5 次中成功 3 次（60%）`）+ 失败记录详情对话框（令牌打码的完整原因、按失败类型的下一步）+ 确认记录可折叠（`open.update_history`）+ `timeout` 记录显示 `（16 秒预算）` + 交叉补丁（静默自动检查不再抢占手动检查回调；检查/下载队列拒绝与主线程投递失败时重置槽位）+ 审计（`MAX_RAW_CHARS = 8192` 保证 5 条往返；令牌打码幂等）** — 确认记录下方新增最近成功率一行；点按失败行会打开对话框，显示令牌打码后的失败原因全文（最多 400 字）和对应下一步；3 条以上记录折叠为最新 1 条，用 [查看全部]/[收起] 切换；超时的检查会显示 `超时（16 秒预算）`。详见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.11 发布说明](releases/v1.3.11.md)。

**v1.3.10** · **每次检查耗时（ms）+ 筛选标签计数徽章（`全部 5` · `成功 3` · `失败 2`）+ 交叉补丁（更新检查 16 秒总预算 `UpdateCheck.TOTAL_MS = 16000`、逐跳剩余预算、禁止 `setConnectTimeout(0)` 无限等待、防溢出的 `hopTimeout`、`httpStatus` 单词边界、`isHostOnlyOffline` 防分隔符误判）+ 审计（UpdateCenter pref 写入保护、历史写入失败后仍显示下一步）** — 每条更新检查记录都会保存耗时（毫秒），并显示在记录行（`成功 · 12-29 17:40 · 1,200 ms`）与诊断报告中；全部/成功/失败标签显示各自数量（`全部 5`·`成功 3`·`失败 2`）。一次检查在覆盖 API 与网页回退的 16 秒总预算内结束，预算用尽后不会再打开连接。详细变更见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.10 发布说明](releases/v1.3.10.md)。

**v1.3.9** · **更新检查记录扩展到 5 条 + 全部/成功/失败筛选标签 + [复制诊断]/[分享诊断] + 交叉补丁（`sha256:`/64-hex 严格 digest 校验、严格 `.sha256` 解析器、发布 JSON 严格类型、手风琴 `open.*`/`help.*` 孤立 pref 清理、已存最新版本校验）+ 审计（FlowLayout UNSPECIFIED/RTL）** — 检查记录最多保留 5 条，并可用全部/成功/失败标签筛选；没有记录时隐藏标签，清空记录后回到“全部”，选择在旋转和主题切换后保持。360 dp 窗口下标签会自动换行。更新卡片的 **[复制诊断]·[分享诊断]** 生成经过清理的报告（应用版本、上次检查、最新版本、APK 大小、已下载更新、签名密钥指纹、检查记录；2,000 字上限，不含原始日志），可复制或交给系统分享面板（`ACTION_SEND`，不新增权限，失败时复制到剪贴板并提示）。详细变更见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.9 发布说明](releases/v1.3.9.md)。

**v1.3.8** · **最近对比摘要[分享] + 更新检查记录按失败原因的下一步提示与失败原因计数摘要 + 交叉补丁（`startCheck` 失败路径 prefs 写入保护、`fallbackRelease` 规范标签一致、`UpdateHistory` 时间上限 `MAX_AT_MS`、上次检查失败后不再显示陈旧的"已是最新版本"）+ 审计（诊断·应用 pref 类型安全读取、触发工作线程异常安全）** — 最近对比记录下方的**[复制摘要]**旁新增**[分享]**，通过系统分享面板（`ACTION_SEND text/plain`，不新增权限）把同一份结构摘要（最新 5 条，不含原始日志或画面文字）发送给其他应用；无法打开发分享面板时将摘要复制到剪贴板并用提示说明结果。更新卡片的检查记录新增**离线·HTTP 403·超时**等常见失败的一行下一步提示，以及 `成功 1 · 失败 2 · HTTP 403 ×1 …` 形式的计数摘要行；上次检查失败时不再用之前成功的版本信息显示"已是最新版本"。详细变更见 [CHANGELOG.md](../CHANGELOG.md) 与 [v1.3.8 发布说明](releases/v1.3.8.md)。v1.3.7 的最近对比摘要复制、Google 应用冻结强调、三行检查记录、[清空记录] 与 `releaseDownloadPath` 资源绑定，以及 v1.3.6 的 `not_open` 电池快捷按钮·历史展开·状态行，v1.3.5 的一键快捷按钮与 5 条对比记录，v1.3.4 的 `not_open` 区分与[复制地址]·[分享]，v1.3.3 的[再次对比]与 `DOWNLOAD_URL_MAX = 2048`，v1.3.2 的 `mCurrentFocus` 优先判定与发布说明折叠，v1.3.1 的边界触感修正与下载 URL 策略，v1.2.6 的全透明水晶玻璃标签栏与 v1.2.5 的 UI/UX 改版均保持不变。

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
