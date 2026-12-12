# 维护记录

## 2026-12-13 · 发布 Echo 2.9.22（全项目缺陷审计统一修复、可选隐私备份、移除离线 OCR、面向用户重写关于页与 README 及双仓库自动双推）

版本由 2.9.21/256 递增至 2.9.22/257（更新 `app/build.gradle.kts` 并重写 `README.md` 及「设置 → 关于 → 本次更新 / 功能特性」）；Room 由 v40 显式升级至 **v41（25 个实体，`MIGRATION_40_41`，导出 `41.json`）**；移除 ML Kit OCR、`datastore-preferences` 与 `security-crypto` 三项依赖，零新增第三方依赖；严格保留 OpenAI 模型相关逻辑与 `echoRelease` 签名配置不变。

改动：
1. **P0 崩溃、R8 混淆与安全漏洞全面修复**：
   - 修复 `SyntaxHighlighter.kt` 遇 `@` 字符死循环；`MarkdownInlineParser.kt` 限制递归深度 16、启用 `http/https/mailto` 链接白名单、修复转义 HTML 实体与 `</font>` 吞空格；`ApiResponseText.kt` 与 `TextDiffHelper.kt` 增加规模与深度上限保护。
   - 补齐 `proguard-rules.pro` 与持久化模型 `@Keep` 规则，修复 `TimelineCategory` 反序列化兼容。
   - 修复 `CryptoManager.kt` 与 `ApiConfigValidation.kt` 解密失败密文回吐问题，为 `SettingsWebSearchTab.kt` 搜索 API Key 增加密文遮罩。
   - `AttachmentStorage.kt` 与 `HistoryExchange.kt` 强制 canonical 路径校验并清洗导入附件路径；新增 `BoundedRegex.kt` 为正则匹配加步数与耗时上限。
   - `HiddenConversationLock.kt` 升级为 PBKDF2-HMAC-SHA256（兼容旧 SHA-256 首次验证透明升级）、5/8 次错误临时锁定与后台超 1 分钟自动重锁；锁定态拦截直达 `chat/{id}` 并在收藏页隐藏隐藏/私密对话收藏。
2. **可选隐私备份、完整媒体恢复与联网开关精准控制**：
   - `BackupGraphStore.kt`、`BackupManager.kt` 与 `SettingsSecurityAndBackupTab.kt` 新增 `BackupOptions`（手动备份可选包含 API 密钥与环境变量、隐藏对话、附件原文件，默认全关；`autoBackup` 始终排除密钥与隐藏；`private` 私密对话与 `client_identity_salt` 永不导出），恢复时同步还原头像、背景、媒体历史与外观偏好并重建 FTS、清理过期向量。
   - `EchoToolHub.kt` 改为仅在显式打开 `enableWebSearch == true` 时触发联网搜索，移除关键词自动触发。
3. **移除离线 OCR、扫描版 PDF 视觉直传与无损模式转换**：
   - 从 `app/build.gradle.kts` 移除 `com.google.mlkit:text-recognition:16.0.1` 及相关 OCR 代码与设置；保留纯 Kotlin `PdfTextExtractor.kt`，扫描页经系统 `PdfRenderer` 渲染最多 10 页 JPEG 直接交给支持视觉的模型，纯文本模型给出切换提示。
   - `ConversationConverter.kt` 的 `convertToNormal` 改为单事务执行，删除角色扮演会话前无损合并全部角色、场景与 `roleplay_memories`。
4. **数据库、领域引擎与全仓 UI/性能修复**：
   - Room 升级至 v41（修复 `LEGACY_REPAIR_MIGRATIONS`，`MIGRATION_40_41` 补齐 `api_usage_stats` / `conversation_branches` / `roleplay_sessions` 高频索引）；`UsageStatDao.getDailyStatsSince` 补齐 `'localtime'` 时区；补齐 Claude 思考态温度约束。
   - `EchoMacroEngine.kt` 限制环境变量仅在用户系统提示词与导演便签展开，并限制 `chatVars` 条目数与体积；修复 `WorldBookActivation.kt`、`WorldBookImport.kt`、`AdvancedMemoryEngine.kt`、`SmartMemoryExtractor.kt`、`ContentPruningHelper.kt`、`StoryExportHelper.kt`（EPUB 3）、`CompressionTier.kt` 与 `SemanticEmbeddingEngine.kt`。
   - 全仓头像/背景 I/O 迁至 `Dispatchers.IO`（`AvatarManager` 新增两段降采样）、消息气泡监听改为全局 `StateFlow`、缓存日期格式与行内 Markdown、`StatsScreen` 180 天聚合迁至 `Dispatchers.Default` 并修复折线空桶与占比条；清理 `app/lint.xml` 无效/重复 ID、完善 `AndroidManifest.xml` 与 `data_extraction_rules.xml`、修复 `tools/device/echo-device-test.ps1` 命令守卫与 `EchoPaperTexture` 缓存回收、启动异步清理孤儿私密会话。
5. **文档重构与面向用户关于页重写**：
   - 重写仓库 `README.md`（去除历史原始验收日志堆砌，重构为清晰的中文说明、功能介绍、目录结构与构建指南）。
   - 重写 `SettingsScreen.kt` 中的 `CurrentVersionUserUpdates` 与 `CurrentFeatureHighlights`（面向用户、明确说明新增/优化内容、使用方法与修复问题，去除晦涩技术术语）并优化 `SettingsSecurityAndBackupTab.kt` 中 `FeatureItem` 排版；新增 `AuditDefectFixesRegressionTest.kt`（21 项）并更新 `ApiChatExperienceUpgradesTest.kt`（105 套件 / 1,304 项测试）。

验证：冻结验收 `20261213-033630-343` 脚本 / Gradle 退出 0，458.655 秒；105 套件 / 1,304 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 110 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，264.219 秒（4 分 24 秒）；排他复制为本机发布目录 `Echo-v2.9.22.apk`（266 → 267 文件、265 → 266 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.22.apk` 32,726,685 字节（较 2.9.21 `-13,440,862` 字节），SHA-256 `5ba2013589ad56a15b87d7422a71f42046219c6b805ad3f89e9a89717e6d16a5`；`com.aiassistant`、2.9.22/257、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；112 条目（+1 `res/4j.xml` / -349 ML Kit 与未使用依赖条目 / 变更 11，解压 CRC 全通过）；`resources.arsc` SHA-256 `2350a26415f4ec605742167ca17c52eb2ebe4873aea201a924913703e87506c9`；DEX 7,750,440 字节（-920,736 字节），唯一字符串 30,768 条（较 2.9.21 +5,019 / -10,472），157 条新增可读中文人工复核完毕，隐私扫描命中 0。未连接真机，真机覆盖安装及各项修复表现待人工复验。

发布核验：版本提交 `00b97cb97b638578821a04ff4670ec5be96cb38a` 与 annotated 标签 `v2.9.22`（对象 `c5ef3fe77ad23b23e5f4e1c873642cf71d9607f3`）已通过自动双推同步至 `zhuqichen506-lab/Echo-APP` 与 `zhuqichen505-design/chat-Echo`，`git ls-remote` 核验双仓库 `refs/heads/main` 与 `refs/tags/v2.9.22` 均一致；双仓库 Echo 2.9.22 Release 均为 Latest，唯一附件 `Echo-v2.9.22.apk` 平台 digest（`sha256:5ba2013589ad56a15b87d7422a71f42046219c6b805ad3f89e9a89717e6d16a5`）、独立下载 SHA-256 与大小（32,726,685 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；旧仓库远端旧 `v2.9.21` Release 及远端旧标签 `v2.9.21` 已撤，本机全部历史标签与全部历史 APK 保留（267 文件 / 266 APK）。隐私核查：待提交 142 文件全量扫描、文件名、提交作者（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 157 条可读中文字符串核验真实隐私命中 0。

## 2026-12-11 · 发布 Echo 2.9.21（新增「客户端请求标识」Echo / 极简隐身 / Chatbox 三档切换与前缀缓存会话键匿名化）

版本由 2.9.20/255 递增至 2.9.21/256（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，零新增第三方 Gradle 依赖，无 schema 与便携备份格式变更。

改动：
1. **新增集中式客户端请求标识策略 `ClientIdentityPolicy.kt`**：
   - 定义 `ClientIdentityMode` 三档模式：`ECHO`（`Echo`，默认，发送 `Echo-Assistant/<版本> (Android; Mobile)` 与标准 `echo-conv-<id>` 会话缓存键）、`MINIMAL_STEALTH`（`极简隐身`，隐藏软件名与版本号，使用通用移动浏览器 `User-Agent`，不附带额外应用识别头，并将缓存会话键匿名化为确定性 RFC 4122 UUIDv4）与 `CHATBOX`（`Chatbox`，伪装为 Chatbox 客户端：发送 `Chatbox/1.10.4` 风格 `User-Agent`、`HTTP-Referer: https://chatboxai.app` 与 `X-Title: Chatbox`，同样使用匿名确定性 UUIDv4 会话缓存键）。
2. **全链路 OkHttp 通道统一接管与切档清池**：
   - 更新 `RetrofitClient.kt`，为 `streamHttpClient`（含 `streamClientWithReadTimeout`）、`restHttpClient`、`summaryHttpClient`、`embeddingHttpClient`、`longAnalysisHttpClient` 全部接入 `ClientIdentityPolicy.attach(...)`，并同步改造 `postJson` / `getJson` 按当前策略注入默认标识头；新增 `evictIdleConnections()`，在切换模式时立即释放空闲保活连接，避免旧 TCP/HTTP2 连接沿用旧身份。
3. **前缀缓存路由键同步匿名化**：
   - 更新 `PromptCacheHelper.kt` 与 `AiRepository.kt`（覆盖 OpenAI Chat、OpenAI Responses、Anthropic 主对话与同前缀滚动摘要全部 5 处调用点）：`MINIMAL_STEALTH` 与 `CHATBOX` 模式下，由本机随机持久化盐值（`client_identity_salt`，不随便携备份外传）与会话 ID 经 SHA-256 派生稳定匿名 UUIDv4 写入 `X-Session-ID`、`prompt_cache_key` 与 `session_id`，既完整保留前缀缓存命中率，又杜绝 `echo-conv-` 前缀与本地自增序号泄露。
4. **本地偏好持久化、启动初始化与设置页三选一分段控件**：
   - 在 `PersonalizationManager.kt` 新增 `getClientIdentityMode()` / `setClientIdentityMode()` / `getOrCreateClientIdentitySalt()`，并在 `AiAssistantApp.kt` 启动时初始化 `ClientIdentityPolicy`。
   - 在 `SettingsRetryControls.kt`（「设置 → 模型与连接 → 模型失败与重试」）新增「客户端请求标识」三选一主题感知分段按钮（`Echo` / `极简隐身` / `Chatbox`）、模式说明与当前发送特征实时提示，并同步更新 `SettingsScreen.kt` 菜单摘要与关于页文案。
5. **单元测试与端到端回归**：
   - 在 `NetworkAndKeyStabilityTest.kt`（+2 项）与 `PromptCacheOptimizationTest.kt`（+2 项）补齐三档策略校验、本地 `ServerSocket` 跨通道/跨协议抓包验证（确认极简隐身与 Chatbox 模式下任意请求头均不含 `echo` 字样、匿名 UUID 同会话稳定且跨会话互异）与持久化回归，并同步更新 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件、1,279 → 1,283 项）。

验证：冻结验收 `20261211-044406-896` 脚本 / Gradle 退出 0，287.557 秒；104 套件 / 1,283 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（284.266 秒）；排他复制为本机发布目录 `Echo-v2.9.21.apk`（265 → 266 文件、264 → 265 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.21.apk` 46,167,547 字节（较 2.9.20 +4,016 字节），SHA-256 `a2a0430b4eb679edcafe78f495b2ab52c089116fd3e5dc67eb890a129ce0b6b9`；`com.aiassistant`、2.9.21/256、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；460 条目（+6 项既有 `drawable/echo_wordmark_art` 矢量资源 XML / 0 删除 / 6 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `f22d0a5de7f35bc55553f60cc6b9d6527a3d6fafbb170720edf18b34b34f7710`，186 张位图与 2.9.20 逐字节一致；DEX 8,671,176 字节（+5,232 字节），唯一字符串 36,221 条（较 2.9.20 +46 / -15），19 条新增可读中文与 27 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装及三档请求标识切换实机表现待人工复验。

发布核验：版本提交 `a8c2d54590387c03cc57464b02b7a21664d1e4e0` 与 annotated 标签 `v2.9.21`（对象 `8a367ff35ef5254e4b52d9fca62bc3a98a7f8646`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.21 Release 为 Latest，唯一附件 `Echo-v2.9.21.apk` 的平台 digest（`sha256:a2a0430b4eb679edcafe78f495b2ab52c089116fd3e5dc67eb890a129ce0b6b9`）、独立下载 SHA-256 与大小（46,167,547 字节）均与本机一致，正文与 `release-notes/latest.md` 逐字一致；按仅保留最新版策略已撤下远端旧 `v2.9.20` Release 与远端旧标签 `v2.9.20`，本机 `v2.9.20` 标签（`f10bc1bbe2e5d040b57c452551714a45086b163f`）与全部历史 APK 保留（266 文件 / 265 APK）。隐私核查：暂存区 19 个文件全量与新增行、文件名、提交作者（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 46 条 DEX 字符串扫描与人工复核真实隐私命中 0。

## 2026-12-11 · 发布 Echo 2.9.20（3 对话标签页与新图标、顶栏三键等距去底色、一体化/隐藏独立显示、分支新标签页打开及软键盘收缩光标可见性修复）

版本由 2.9.19/254 递增至 2.9.20/255（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`）；Room 保持 **v40（25 个实体）**不变，零新增第三方 Gradle 依赖，无 schema 与便携备份格式变更。

改动：
1. **重绘「添加对话标签页」图标并更名（需求 1）**：
   - 在 `ChatDualSwitcher.kt` 重绘标签页样式矢量图标 `EchoAddTabIcon`（圆角外框 + 顶部主/次标签折线分层 + 正文区居中加号），将顶栏入口、弹窗标题及关于页文案统一更名为「添加对话标签页」。
2. **统一顶栏右侧三键间距并移除底色亮起（需求 2）**：
   - 更新 `ChatScreen.kt` 与 `ChatContextComponents.kt`：删除开启多标签后「添加对话标签页」按钮下方的 `primaryContainer` 圆形底色亮起；去除 `ContextUsageButton` 原先不对称的 `padding(end = 4.dp)` 并内收 `ContextUsageRing` 描边半径；将「添加对话标签页」「对话上下文容量」「对话设置 / 故事创作设置」三键统一为 `44dp` 等宽等距布局（`CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP`）。
3. **标签栏与上方工具栏一体化，隐藏工具栏时独立悬浮显示（需求 3）**：
   - 重构 `ChatScreen.kt` 与 `ChatDualSwitcher.kt`：工具栏可见时，将 `AttachedConversationTabSection` 直接内嵌到同一块 `Surface + echoHazePanel` 工具栏面板内并以 `0.6dp` 细分隔线自然融为一体；隐藏输入栏与顶部工具栏时，由 `StandaloneConversationTabBar` 独立悬浮于顶部显示而不跟随隐藏；将 `isBarsHidden` 提升至 `ChatScreen` 宿主层以在切换标签时保持隐藏态，并通过 `computeChatTopFloatingBarHeightDp` 精确计算四态顶部避让高度。
4. **扩展多对话标签页至最多同时显示 3 个对话（需求 4）**：
   - 将双槽位模型升级为 `ChatTabBarState` / `ChatTabBarReducer`（`MAX_CHAT_TABS = 3`）与 `ChatTabBarStateSaver`；`ConversationTabRow` 等宽展示 2–3 个带序号与后台生成指示点的对话标签（支持点击切换、长按管理）；`ConversationTabPickerDialog` 顶部新增已打开标签管理条，支持切换待替换槽位、新增第 3 个标签页、单独关闭任一标签或一键关闭标签栏（停留在当前正在阅读的对话）。
5. **创建分支新增「在新标签页打开」选项（需求 5）**：
   - 更新 `ChatScreen.kt` 的分支创建成功弹窗为「确定 / 在新标签页打开 / 跳转到新对话」三项操作；同步通过 `allConversations + hiddenConversations` 执行标签存活对账与标题解析（选择器列表仍严格仅展示公开会话），使普通与隐藏会话创建的分支均可直接在新标签页展开对照，满 3 个标签时自动保全源对话并替换最末未激活标签。
6. **重新设计「更换对话标签页」图标（需求 6）**：
   - 在 `ChatDualSwitcher.kt` 设计全新中心对称双向弧尾替换箭头矢量图标 `EchoReplaceTabIcon`，替代原先与「对话设置」完全一致的 `Icons.Default.Tune` 滑杆图标。
7. **修复编辑模型回复与系统设定时输入法弹出收缩导致点击定位不可见（需求 7）**：
   - 严格保持 `EchoNativeTextField.kt` 既有输入法弹出、焦点、输入会话与悬浮窗选区手柄链路零改动；在 `EditorInteractionPolicy.kt` 新增纯函数 `computeViewportShrinkTargetScroll` 与 `computeCursorLocalBringIntoViewRect`，在 `EchoNativeTextField.kt` 仅以只读监听方式实现双层视口收缩跟随（编辑器自身视口收缩时仅在收缩前光标可见的前提下同步滚入 `scrollState`；嵌套于外层 `LazyColumn` / `verticalScroll` 且输入法增高时通过稳定装饰容器上的叶节点 `BringIntoViewRequester` 将局部光标区滚入外层可视区）。
   - 为 `EchoScrollableTextEditor.kt` 增加可选 `textStyle` 与基于 `EditorTextAcknowledgements` 的 `String` 状态重载，并将「对话设置 → 提示与记忆 → 系统提示词」「添加/编辑会话专属设定与规则」（`ChatMemorySection.kt`）、「本故事的写作要求」（`StoryUnifiedSettingsDialog.kt`）、「全局系统提示词 / 故事创作全局指引」（`SettingsPromptsMemoryTab.kt`）与「编辑设定词条」（`SettingsPersonalizationTab.kt`）统一接入。
8. **单元测试与 Robolectric 回归**：
   - 升级 `UiPolishRegressionTest.kt` 覆盖 3 标签状态机、替换/关闭/对账、新矢量图标与 `Tune` 互斥校验、顶栏四态避让高度及视口收缩/外层 BringIntoView 纯函数；在 `EditorCursorRenderingTest.kt` 新增 2 项 Robolectric 端到端实测（直缩编辑器与嵌套 `LazyColumn` 场景下点击下半区后模拟软键盘收缩，验证光标行滚入可见且选区与 IME 请求数零改动）；同步更新 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件、1,276 → 1,279 项）。

验证：冻结验收 `20261211-040437-575` 脚本 / Gradle 退出 0，364.846 秒；104 套件 / 1,279 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（283.284 秒）；排他复制为本机发布目录 `Echo-v2.9.20.apk`（264 → 265 文件、263 → 264 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.20.apk` 46,163,531 字节（较 2.9.19 +16,384 字节），SHA-256 `0cdfba43c594aa25c2dfb00e283a709c132fee15f9d7fc9ced648fc96aa9202e`；`com.aiassistant`、2.9.20/255、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 186 张位图均与 2.9.19 逐字节一致；DEX 8,665,944 字节（+15,588 字节），唯一字符串 36,190 条（较 2.9.19 +130 / -92），26 条新增可读中文与 104 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装及 7 项实机表现待人工复验。

发布核验：版本提交 `3f0492bf8174746706fe0bd0896ee6af9c151b80` 与 annotated 标签 `v2.9.20`（对象 `f10bc1bbe2e5d040b57c452551714a45086b163f`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.20 Release 为 Latest，唯一附件 `Echo-v2.9.20.apk` 的平台 digest（`sha256:0cdfba43c594aa25c2dfb00e283a709c132fee15f9d7fc9ced648fc96aa9202e`）、独立下载 SHA-256 与大小（46,163,531 字节）均与本机一致，正文与 `release-notes/latest.md` 逐字一致；按仅保留最新版策略已撤下远端旧 `v2.9.19` Release 与远端旧标签 `v2.9.19`，本机 `v2.9.19` 标签（`c2ab44b2cd89de80bcd9a216489d671b0088861b`）与全部历史 APK 保留（265 文件 / 264 APK）。隐私核查：暂存区 23 个文件全量与新增行、文件名、提交作者（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 130 条 DEX 字符串扫描与人工复核真实隐私命中 0。

## 2026-12-08 · 发布 Echo 2.9.19（原地精修提示词与上下文重构、重新编辑同心图标重画、对话设置模型列表排版修复、全仓覆盖浮层恢复、外观开关调序与右侧范围列表重构）

版本由 2.9.18/253 递增至 2.9.19/254（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`）；Room 保持 **v40（25 个实体）**不变，零新增第三方 Gradle 依赖，无 schema 与便携备份格式变更。

改动：
1. **全面修复「原地精修」提示词与上下文装配（需求 1）**：
   - 重构 `AiWorkbenchRuntimeHelper.kt`（`buildInPlaceRefinePrompt` / `sanitizeInPlaceRefineOutput`）：将当前对话生效的系统提示词通过 `<conversation_system_prompt>` 置顶注入 `system` 作为最高基线约束，叠加本轮附加创作/风格指令与局部手术式原地精修协议；在 `user` 中将 `<user_edit_instruction>` 置于 `<quick_presets>` 之前并明确冲突时以用户自定义修改提示为准；追问微调显式区分 `<original_text>`、`<current_draft>` 与 `<follow_up_tweak>`，输出清洗兼容剥离 `<revised>`/`<current_draft>` 等包裹标签。
   - 重构 `AiRepository.kt`（`generateInPlaceRefinement`）并接入 `ChatViewModel.kt` 与 `ChatScreen.kt`：完整承接当前对话有效系统提示词（普通对话专属/全局系统提示词、个人化偏好开关、创作/角色扮演 `assembleRoleplayContext` 角色与场景设定、世界书非侵入匹配、会话设定、时间线、导演便签、模式芯片、章节节拍与宏渲染）；按 `targetMessageId` 精准截取目标消息之前的真实前序轮次（最多 6 轮且不混入后续消息）；追问微调的零改动检测基准改为对比 `previousCandidate` 而非最初原文，确保未落实微调时正确触发纠偏重试。
2. **重画用户消息「重新编辑」图标（需求 2）**：
   - 更新 `ChatMessageComponents.kt` 的 `EchoEditRegenerateIcon`：将原先偏左下的铅笔与偏右上的圆弧整体重构为以画布中心 `(12, 12)` 为同心基准的前景斜向铅笔与正后方顺时针双向重新生成箭头圆环，笔身交错处留出清晰镂空边界，18dp 与 24dp 尺寸下均均衡易辨。
3. **修复对话设置模型列表字号、间距与左侧当前选中标记（需求 3）**：
   - 更新 `ChatInputComponents.kt`（`ModelOptionText` / `sameModelOption`）、`ChatModelSelectors.kt`（`ChatSettingsModelSelector` / `ModelSelector`）与 `ChatSettingsDialogs.kt`：显式指定模型选项主标题为与原触发窗一致的 `MaterialTheme.typography.bodyMedium`（消除回落 `bodyLarge` 导致的字号偏大）并收紧行高与项内/项间留白；`EchoUnifiedDropdownOptionRow` 改用非交互 `Surface` + `clickable` 彻底移除 Material 3 `Surface(onClick)` 带来的 48dp 隐性撑高；强化当前选中模型左侧 `EchoSelectionIndicator` 勾选标记、主色高亮与 `apiConfigId <= 0L` 兜底匹配，同时消除 `modelOptions` 潜在重复占位行。
4. **恢复全仓下拉列表为覆盖下方内容的浮层展开（需求 4）**：
   - 更新 `EchoUnifiedDropdown.kt`：`EchoUnifiedDropdownSelector` 默认 `expandInPlace = false`，在原触发器同一像素坐标以同形、同色、同宽的浮层向下平滑覆盖展开（靠近底缘自动向上翻转），展开与收起绝不推动下方内容滑动；同步将 `SettingsUniversalModelPicker.kt` 迁移至 `EchoUnifiedDropdownSelector(scrollableBody = false)` 统一浮层体系。
5. **调整外观设置开关位置（需求 5）**：
   - 更新 `SettingsAppearanceTab.kt`：将「阅读排版也用于普通对话」开关移动至 `StoryReadingPreviewCard` 下方、「正文字体也用于普通对话」开关正上方。
6. **重构对话页右侧搜索范围选择列表（需求 6）**：
   - 扩展 `EchoUnifiedDropdown.kt` 的 `EchoCompactUnifiedDropdownSelector`（新增 `triggerHeight` / `matchAnchorWidth` / `unifiedSurfaceColor` / `bodyContentPadding` / `itemSpacing` 并消除折叠触发器 `Surface(onClick)` 尺寸畸变），并重构 `SideAnchorNavigator.kt` 的 `AnchorScopeFilterButton` 与 `AnchorSearchField`：收起态严格统一为 `36dp` 高度与一致描边宽度；展开态保持同宽、同底色、同圆角、同字号无缝覆盖向下展开，显式关闭左侧勾选图标（`showSelectionIndicator = false`）并彻底消除右侧多余空白。
7. **单元测试与 Robolectric 回归**：
   - 在 `MemoryExtractionRepositoryTest.kt`（+1 项）与 `UiPolishRegressionTest.kt`（+3 项净增，升级浮层窗口测量与图标同心几何校验）补齐全部 6 项需求的单元与 Robolectric 回归测试，同步更新 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件、1,272 → 1,276 项）。

验证：冻结验收 `20261208-022039-500` 脚本 / Gradle 退出 0，569.765 秒；104 套件 / 1,276 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，12 分 41 秒（762.075 秒）；排他复制为本机发布目录 `Echo-v2.9.19.apk`（263 → 264 文件、262 → 263 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.19.apk` 46,147,147 字节（较 2.9.18 +0 字节），SHA-256 `fee0a54208e5b1f1537eeb659a3b9ea3fde3f4fe140a7ca3a4226a4efbe7414a`；`com.aiassistant`、2.9.19/254、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 186 张位图均与 2.9.18 逐字节一致；DEX 8,650,356 字节（+15,116 字节），唯一字符串 36,152 条（较 2.9.18 +79 / -60），28 条新增可读中文与 51 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装及 6 项实机体验待人工复验。

发布核验：版本提交 `1746a3d5973ce77f7ffd77c67fe5ecd3245b4fe3` 与 annotated 标签 `v2.9.19`（对象 `c2ab44b2cd89de80bcd9a216489d671b0088861b`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.19 Release 为 Latest，唯一附件 `Echo-v2.9.19.apk` 的平台 digest（`sha256:fee0a54208e5b1f1537eeb659a3b9ea3fde3f4fe140a7ca3a4226a4efbe7414a`）、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 逐字一致；按仅保留最新版策略已撤下远端旧 `v2.9.18` Release 与远端旧标签 `v2.9.18`，本机 `v2.9.18` 标签（`02dfeefcd80837d302ddbf39fe6a1475b8cfec57`）与全部历史 APK 保留（264 文件 / 263 APK）。隐私核查：暂存区 26 个文件全量与新增行、文件名、提交作者（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 79 条 DEX 字符串扫描与人工复核真实隐私命中 0。

## 2026-12-07 · 发布 Echo 2.9.18（已发文件最右对齐、右侧记录文件名标注与四范围筛选、输入框微抬、原位展开列表修复与 12 套主题细节精修）

版本由 2.9.17/252 递增至 2.9.18/253（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`）；Room 保持 **v40（25 个实体）**不变，零新增第三方 Gradle 依赖，无 schema 与便携备份格式变更。

改动：
1. **已发送文件紧贴最右侧显示（需求 1）**：
   - 更新 `ChatMessageComponents.kt`：`AttachmentGroupBubble` 将占满整宽的 `LazyRow` 替换为包裹内容宽度的可横向滚动 `Row`（`Arrangement.spacedBy(8.dp, Alignment.End)`）；同步修复 `borderlessUserMessage`（创作模式及沉浸/书页/剧本无气泡排版）下用户附件随左缩进靠左的问题，统一以满宽 `Alignment.CenterEnd` 贴靠最右侧显示，纯文件无气泡消息的底部操作栏同步右对齐；`MessageBubble` 统一改走 `AttachmentStorage.parseAttachments`。
2. **右侧发送记录显示真实文件名并标注含文件（需求 2）**：
   - 扩展 `SideAnchorNavigator.kt` 的 `SideAnchorItem`（新增可选 `attachmentNames` / `attachmentSearchText` / `hasAttachments`）与 `formatAnchorAttachmentSummary`。
   - 更新 `ChatContextComponents.kt` 的 `buildChatAnchorItems` 与 `buildChatSearchAnchorItems`：解析 `Message.attachments`，纯文件提问直接显示真实文件名而非“我的提问”且不再被全量搜索索引丢弃；右侧导航面板新增 `AnchorFileBadge`（`AttachFile` 图标 + `文件` / `文件×N`），文字+文件消息同时展示提问摘要、文件徽章与附件名副行。
3. **右侧发送列表搜索左侧范围筛选（需求 3）**：
   - `SideAnchorNavigator.kt` 新增 `SideAnchorSearchScope`（`全部 / 提问 / 回复 / 文件`）、`filterAnchorItemsByScope` 与左侧筛选下拉 `AnchorScopeFilterButton`（通过 `enableSearchScopeFilter` 开关控制，`ChatScreen.kt` 启用，`HomeScreen.kt` 保持原简洁形态），支持空关键词即时按范围过滤与输入关键词后在所选范围内多词 AND 匹配。
4. **对话页输入框整体略微上移（需求 4）**：
   - 更新 `ChatInputComponents.kt`：`ChatInputBar` 外层竖向留白由 `vertical = 8.dp` 调整为 `ChatInputBarTopPadding = 6.dp`、`ChatInputBarBottomPadding = 16.dp`，整体柔和上移 `8.dp` 并由 `Scaffold` 自动同步消息列表底距与悬浮控件位置。
5. **修复全仓有缺陷的展开列表动画与外观（需求 5）**：
   - 重构 `EchoUnifiedDropdown.kt`：`EchoUnifiedDropdownSelector` 默认启用 `expandInPlace = true`，在原位单一 `Surface` 容器内以 `expandVertically(Alignment.Top)` 平滑向下展开（附带 `BackHandler` 与平滑边框色过渡），彻底消除对话设置模型切换等弹窗选择器生成异形异色独立新窗口的缺陷；同步修复浮层模式、`EchoCompactUnifiedDropdownSelector`（收起/展开统一形状、顶栏同色同内边距同高与和谐不透明展开区）及 `EchoUnifiedSearchDropdown`（统一主题圆角与收起/展开底色），并移除下拉浮层上突兀追加的 `echoThemeFrameOrnament`。
   - 全仓排查并统一更新全部 15 处调用方（`ChatModelSelectors.kt`、`ChatInputComponents.kt`、`SmartAppendStoryDialog.kt`、`StoryUnifiedSettingsDialog.kt`、`CharacterEditorScreen.kt`、`ScenarioEditorScreen.kt`、`StudioImportDialogs.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`、`SettingsPromptsMemoryTab.kt`、`SettingsApiConfigDialog.kt`、`HomeScreen.kt`、`StatsScreen.kt`）为一致的主题自适应圆角 `EchoGlassSubPanelShape` 或设置卡片圆角。
6. **全面精修 12 套主题细节工艺与窗口装饰层级（需求 6）**：
   - 在 `EchoHaze.kt`（`echoHazePanel` / `EchoGlassPanel`）与 `EchoGlassCard.kt` 新增显式 `showOrnament: Boolean = true` 机制，确立清晰统一的边饰层级规则：仅主内容卡片、主弹窗（`EchoGlassDialog`）与用户消息气泡应用主题边饰；输入框（`ChatInputComponents.kt`）、顶部导航栏与双对话切换条（`ChatScreen.kt` / `EchoScaffold.kt` / `ChatDualSwitcher.kt` / `SettingsScreen.kt` / `StatsScreen.kt`）、搜索栏（`HistoryScreen.kt`）、右侧导航面板（`SideAnchorNavigator.kt`）、下拉选择器与弹出菜单（`EchoUnifiedDropdown.kt` / `EchoHaze.kt`）、主操作按钮/FAB（`HomePresentationComponents.kt` / `FolderManagerScreen.kt`）、临时通知/报错横幅（`ChatScreen.kt`）、筛选胶囊（`StatsScreen.kt`）与统计小卡（`HomeScreen.kt`）统一关闭边饰。
   - 重构 `EchoPaperTexture.kt` 全部 12 套主题的边框工艺：移除「墨白 (`SwissRule`)」失衡的左上粗条+右上短线改为左右对称精密上下建筑内细线；同步精修晴空、青瓷、蓝图、漆匣、索引、晨刊、夜航、毛边文库、棉纸诗笺、构型与经典细节，严守容器外缘不侵入内容区，并同步更新 `SettingsAppearanceTab.kt` 的预设文案与 `ThemePresetMiniPreview` 及 `UI_THEME_DESIGN_SPEC.md`。
7. **单元测试与 Robolectric 回归**：
   - 在 `ChatNavigationAndFavoritesTest.kt`（+1 项）与 `UiPolishRegressionTest.kt`（+5 项）新增 6 项回归测试并同步 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件、1,266 → 1,272 项）。

验证：冻结验收 `20261207-192544-028` 脚本 / Gradle 退出 0，391.642 秒；104 套件 / 1,272 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 13 秒；排他复制为本机发布目录 `Echo-v2.9.18.apk`（262 → 263 文件、261 → 262 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.18.apk` 46,147,147 字节（较 2.9.17 +0 字节），SHA-256 `b35f8a35f0174fddd381df8112cc743895f48ede3fa18b42359264e1cda82a59`；`com.aiassistant`、2.9.18/253、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 181 张位图均与 2.9.17 逐字节一致；DEX 8,635,240 字节（+12,744 字节），唯一字符串 36,133 条（较 2.9.17 +102 / -68），36 条新增可读中文与 66 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装及 6 项视觉交互实测待人工复验。

发布核验：版本提交 `43a157f7ae36dde6a14407c3198a19d2b4d2b63f` 与 annotated 标签 `v2.9.18`（对象 `02dfeefcd80837d302ddbf39fe6a1475b8cfec57`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.18` 已发布为 Latest，唯一附件 `Echo-v2.9.18.apk` 平台 digest（`sha256:b35f8a35f0174fddd381df8112cc743895f48ede3fa18b42359264e1cda82a59`）与独立下载 SHA-256 及大小（46,147,147 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.17` Release 及远端旧标签 `v2.9.17`，本机全部历史标签（含 `v2.9.17` 对象 `bcb387e`）与全部历史 APK 保留（263 文件 / 262 APK）。

## 2026-12-07 · 发布 Echo 2.9.17（多轮历史附件持续可读、零依赖 Office/全页 PDF 解析、放开文本/PDF 长度限制与轻量文件预览）

版本由 2.9.16/251 递增至 2.9.17/252（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，零新增第三方 Gradle 依赖，无 schema 与便携备份格式变更。

改动：
1. **修复多轮对话仅首轮读取上传文件（问题 1）**：
   - 新增 `data/repository/helpers/AttachmentContextHelper.kt`，统一 OpenAI Chat / OpenAI Responses / Anthropic 三条协议链对 `Message.attachments` 的文本拼接、视觉图片装配、Token 估算与摘要转写。
   - 更新 `AiRepository.kt`：`sendOpenAIMessage` 与 `sendAnthropicMessage` 历史消息循环全部还原用户历史附件；`buildContextBundle`、`buildContextUsageSnapshot`、`compressConversationContext` 与 `generateRollingSummaryNow` 改用 `hasUsableContentOrAttachments`，不再过滤纯附件无文字消息；`contextBudget` 纳入当前轮附件预算；`addAnthropicHistoryMessage` 与 `ChatContextAssemblyHelper.normalizeChatMessagesRoleAlternation` 支持多模态相邻同角色消息安全合并；中途切至纯文本模型时历史图片自动安全降级为 `[历史图片附件: ...（当前模型不支持视觉输入）]`。
   - 更新 `ContextCompressionPlanner.kt`：`messageTokens`、`summaryTranscript` 与 `chunks` 全面支持附件正文及超长附件安全分块；更新 `ChatScreen.kt`「重新编辑」用户消息回填原附件列表。
2. **零依赖解析 `.docx` / `.xlsx` / `.pptx` / `.ppt` 与放开文本/PDF 长度限制**：
   - 新增 `utils/DocumentContentExtractor.kt`：纯 Kotlin + JDK ZIP/SAX（防 XXE 与 ZIP 炸弹）解析 `.docx`（标题/段落/表格/脚注尾注，过滤 `<w:del>`）、`.xlsx`（工作簿顺序多工作表、共享字符串去注音、内联字符串、稀疏列对齐与公式缓存值）、`.pptx`（幻灯片顺序正文、表格与演讲者备注），并内置 OLE2/CFBF 容器解析器读取旧版二进制 `.ppt` 的 `PowerPoint Document` 流（`TextCharsAtom` / `TextBytesAtom` 并跳过母版模板占位，自动探测改后缀 ZIP/PPTX）。
   - 新增 `utils/PdfTextExtractor.kt` 并重构 `utils/FileUtils.kt`：取消文本/代码 50,000 字符截断并支持 UTF-8 / UTF-16 BOM / GB18030 自动解码；取消 PDF 5 页上限，优先提取全页内嵌中英文文字（支持 `FlateDecode`、PNG 预测器、`ToUnicode` CMap 与 `/ObjStm`），仅对无可读文字的扫描页按页回退原生 `PdfRenderer` + OCR 并实时回传处理进度。
   - 新增 `utils/AttachmentStorage.kt` 并在 `Models.kt` 的 `Attachment` 新增可选向后兼容字段 `localFilePath` / `textFilePath`（`ChatViewModel.kt` 落库前自动校验）：原始上传文件与超长提取正文自动外置至 `filesDir/attachments/`，彻底避免放开长度后触发 Android SQLite 2 MB `CursorWindow` 崩溃并确保重启后仍可离线预览。
3. **零依赖轻量文件预览（问题 2）**：
   - 新增 `ui/screens/chat/AttachmentPreviewDialog.kt`，并在 `ChatInputComponents.kt`（发送前 `AttachmentPreview`）、`ChatMessageComponents.kt`（发送后 `AttachmentChip` / `AttachmentGroupBubble`）与 `ChatScreen.kt` 接入点击预览并升级文件类型图标。
   - 图片支持双指缩放/拖拽平移/双击复位及切换查看复制 OCR 识别文字；PDF 通过系统原生 `PdfRenderer` 逐页渲染翻页缩放并支持切换提取文字；文本/代码/Markdown/Office 正文采用 `LazyColumn` 分块流畅滚动、自由选字与安全剪贴板复制（Markdown/Office 支持排版与纯文本切换）；其他格式展示元信息并通过 `FileProvider` 一键调用系统应用打开。
4. **单元测试与关于页同步**：
   - 新增 `FileAttachmentPersistenceAndPreviewTest.kt`（11 项）并在 `ChatRetryRepositoryTest.kt` 补充 2 项跨协议多轮历史附件端到端回归测试，同步更新 `ApiChatExperienceUpgradesTest.kt` 与 `SettingsScreen.kt` 关于页（104 套件、1,253 → 1,266 项）。

验证：冻结验收 `20261207-042233-406` 脚本 / Gradle 退出 0，594.454 秒；104 套件 / 1,266 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 19 秒（319.056 秒）；排他复制为本机发布目录 `Echo-v2.9.17.apk`（261 → 262 文件、260 → 261 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.17.apk` 46,147,147 字节（较 2.9.16 仅 +65,896 字节），SHA-256 `06dbeee51e5e9bb2762257bb4543b63f23df1a035872d7b84b1023036158562c`；`com.aiassistant`、2.9.17/252、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 6 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d`，186 张位图与 2.9.16 逐字节一致；DEX 8,622,496 字节（+94,352 字节），唯一字符串 36,099 条（较 2.9.16 +554 / -88），90 条新增可读中文与 464 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装与附件多轮/预览实测待人工复验。

发布核验：版本提交 `61a5606f31f322e5acb211032c9a7588b21cf42e` 与 annotated 标签 `v2.9.17`（对象 `bcb387e6e671f04d01a744dd064c6287ea73ccfe`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.17` 已发布为 Latest，唯一附件 `Echo-v2.9.17.apk` 平台 digest（`sha256:06dbeee51e5e9bb2762257bb4543b63f23df1a035872d7b84b1023036158562c`）与独立下载 SHA-256 及大小（46,147,147 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.16` Release 及远端旧标签 `v2.9.16`，本机全部历史标签（含 `v2.9.16` 对象 `bf91da4`）与全部历史 APK 保留（262 文件 / 261 APK）。

## 2026-12-06 · 发布 Echo 2.9.16（修复悬浮窗模式下展开下拉列表错位、窗口边界溢出与矮小窗高度自适应）

版本由 2.9.15/250 递增至 2.9.16/251（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。已向用户确认纳入工作区既有的 `EchoFloatingPopupPosition.kt` 草稿并在其基础上完善。

改动：
1. **统一悬浮窗（自由小窗）`Popup` 几何校正模块（`EchoFloatingPopupPosition.kt`）**：
   - 完善 `FloatingPopupPositionCorrector`、`correctFloatingPopupGeometry`、`clampWindowSizeToHost`、`buildComposeViewToWindowMatrix`、`correctAnchorBoundsWithMatrix` 与 `resolveHostWindowAnchorBounds`。
   - 对持有锚点 `LayoutCoordinates` 的下拉组件，在悬浮窗宿主或实测存在非零 `positionInWindow()` 坐标漂移时，直接基于实时 `positionInRoot() + hostView.locationInWindow` 还原宿主窗口局部 `anchorBounds`（避开拖动悬浮窗时 `PopupLayout` 缓存旧漂移导致的新旧漂移差）；对无外包锚点的菜单组件按 `CalculateMatrixToWindowApi29` 同源矩阵做逆变换（兼容纯平移漂移与自由窗口缩放，退化矩阵安全兜底）。
   - 同步将 `windowSize` 钳制至 `minOf(windowSize, hostWindowSize)`，既消除自由窗口下 `getWindowVisibleDisplayFrame()` 返回整屏尺寸导致的靠右溢出/靠底未翻转，又保留软键盘弹起后的较小可见高度；全屏正常模式无漂移时完全直通、零侵入。
2. **全仓下拉列表、搜索下拉、玻璃菜单与底栏悬浮提示统一接入**：
   - `EchoUnifiedDropdown.kt`：`EchoUnifiedDropdownSelector`、`EchoCompactUnifiedDropdownSelector`、`EchoUnifiedSearchDropdown` 挂载 `trackFloatingPopupAnchor(positionCorrector)` 并在 `EchoUnifiedDropdownPositionProvider` / `EchoAttachedDropdownPositionProvider` 中统一校正几何。
   - `computeUnifiedDropdownPlacement` 新增 `availableBodyHeightPx` 与 `availableWindowWidthPx` 输出，新增 `computeAttachedDropdownAvailableHeightPx`；一体化下拉在较矮/较窄悬浮窗内自动收敛展开正文最大高度（下限 `72dp`）与紧凑胶囊宽度，确保标题栏锁死原位不跳移；搜索框模型下拉按下方可用空间收敛最大高度（下限 `80dp`），避免矮小窗或弹起软键盘时浮层上移遮挡搜索输入框。
   - `EchoHaze.kt`：`EchoGlassDropdownMenu` 与 `EchoAnchoredDropdownPopup` 的 `EchoMenuPositionProvider` 统一接入 `FloatingPopupPositionCorrector`。
   - `ChatMessageComponents.kt`：`FooterTooltipActionButton` 统一复用 `FloatingPopupPositionCorrector`，补齐小窗边界尺寸钳制。
3. **文档与回归测试**：
   - 同步更新 `UI_THEME_DESIGN_SPEC.md` 与 `SettingsScreen.kt`（`CurrentVersionUserUpdates`）；在 `FloatingSelectionHandleTest.kt`、`UiPolishRegressionTest.kt` 与 `ApiChatExperienceUpgradesTest.kt` 新增 4 项单元与 Robolectric 测试并更新关于页断言（103 套件、1,249 → 1,253 项）。

验证：冻结验收 `20261206-032906-518` 脚本 / Gradle 退出 0，331.94 秒；103 套件 / 1,253 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 06 秒（306.225 秒）；排他复制为本机发布目录 `Echo-v2.9.16.apk`（260 → 261 文件、259 → 260 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.16.apk` 46,081,251 字节，SHA-256 `636d97b24598837aa76f46b5895bd857110d220eaff5a271d5fb99ef57459757`；`com.aiassistant`、2.9.16/251、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.15 逐字节一致；DEX 8,528,144 字节（+4,124 字节），唯一字符串 35,633 条（较 2.9.15 +27 / -12），6 条新增可读中文与 21 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。按用户指示本次不操作本机连接设备，真机覆盖安装及自由悬浮窗展开列表实测待人工复验。

发布核验：版本提交 `cd49acc74237dce772d1df3a9d4ad8235e115350` 与 annotated 标签 `v2.9.16`（对象 `bf91da4f04fc4d6e7b7da153252fadf7b68d5e84`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.16` 已发布为 Latest，唯一附件 `Echo-v2.9.16.apk` 平台 digest（`sha256:636d97b24598837aa76f46b5895bd857110d220eaff5a271d5fb99ef57459757`）与独立下载 SHA-256 及大小（46,081,251 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.15` Release 及远端旧标签 `v2.9.15`，本机全部历史标签（含 `v2.9.15` 对象 `291cd35`）与全部历史 APK 保留（261 文件 / 260 APK）。

## 2026-12-05 · 发布 Echo 2.9.15（同页双对话切换、OpenAI Responses 协议、搜索框下拉与清空模型、全应用一体化展开动画与报错窗口限高滚动）

版本由 2.9.14/249 递增至 2.9.15/250（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **同页双对话快速切换**：
   - 新增 `ui/screens/chat/ChatDualSwitcher.kt`（`DualChatSlot`、`ChatDualSlotState`、`ChatDualSlotReducer`、`ChatDualSlotStateSaver`、`DualConversationBar`、`DualConversationPickerDialog`），并在 `ChatGenerationManager.kt` 新增响应式 `generatingIds: StateFlow<Set<Long>>`。
   - `ChatScreen.kt` 拆分为外层双槽位容器与内层 `ChatScreenContent`，按会话 ID 独立缓存 `LazyListState` 与初始化标记，复用同一 `NavBackStackEntry` 下各自独立的 `ChatViewModel`（保留阅读位置与输入草稿）；顶栏新增 `SwapHoriz` 切换入口（点击切换/选对照，长按更换），顶部展示紧凑双会话切换条并计入 `topFloatingBarHeight` 避让；对照会话在外部被删时自动安全回落单对话。
2. **删除 API 快速预设并完整支持 OpenAI Responses API (`/responses`)**：
   - 新增 `data/repository/helpers/OpenAiResponsesHelper.kt`（`buildRequestJson`、`parseNonStreamResponse`、`parseUsage` 与有状态 `OpenAiResponsesStreamParser`）；`ApiEndpointHelper.kt` 新增 `/responses` 端点路径识别与归一。
   - `AiRepository.kt` 在 `sendOpenAIMessage` 接入 `openai_responses` 流式与非流式路径（并修正流结束帧先处理 `usage`/`finishReason`/兜底增量再退出循环），新增 `executeOpenAiResponsesAuxiliary` 并全量覆盖摘要、记忆提取、时间线分析、标题生成、快速请求、同前缀滚动摘要与通用辅助文本请求等全部辅助链路。
   - `SettingsApiConfigDialog.kt` 删除「快速预设」区块，保留「接口协议」三选一（`OpenAI (Chat)`、`OpenAI (Responses)`、`Anthropic`）并附单行协议端点说明。
3. **API 配置页读取模型列表搜索框内嵌展开与清空已配置模型**：
   - `SettingsApiConfigDialog.kt` 移除标题行展开/收起按键、收起态占位卡片与外层 `LazyColumn` 的内联模型条目，改为 `EchoUnifiedSearchDropdown`：将展开/收起图标置于搜索框右侧、贴合搜索框下缘无缝向下浮层展开（不推动下方「默认模型 / 已配置模型」内容、不丢输入焦点，外层滚动自动收起）。
   - 已配置模型管理栏新增红色「清空已配置模型」操作及二次确认弹窗，一次性清空 `availableModels`、`enabledModelNames`、`modelCapabilities`、`modelCustomSettings`、`modelName` 与搜索词。
4. **全应用一体化向下展开选择器与左侧选中标记**：
   - 新增 `ui/components/EchoUnifiedDropdown.kt`（`computeUnifiedDropdownPlacement`、`computeAttachedDropdownOffset`、`EchoUnifiedDropdownSelector`、`EchoCompactUnifiedDropdownSelector`、`EchoUnifiedDropdownOptionRow`、`EchoUnifiedSearchDropdown`）；`EchoSelectionIndicator.kt` 升级为清晰的左侧 `Icons.Default.Check` 对勾标记；`EchoHaze.kt` 同步对齐垂直展开动效。
   - 统一升级全仓同类列表选择器为原窗口一体化向下展开动画（贴近底缘自动向上翻转）与左侧选中标记：`ChatModelSelectors.kt`、`ChatInputComponents.kt`、`SettingsAppearanceTab.kt`、`SettingsScreen.kt`、`SettingsUniversalModelPicker.kt`、`SettingsPromptsMemoryTab.kt`、`SmartAppendStoryDialog.kt`、`StoryUnifiedSettingsDialog.kt`、`CharacterEditorScreen.kt`、`ScenarioEditorScreen.kt`、`StudioImportDialogs.kt`、`StatsScreen.kt` 与 `HomeScreen.kt`。
5. **对话页报错窗口限高与内部滑动**：
   - `ChatScreen.kt` 新增 `computeChatErrorBannerBodyMaxHeightDp`（视口 `28%` 钳制至 `140–220dp`），为顶部报错横幅固定标题、一键复制与关闭操作并开启正文 `verticalScroll` + 可滑动提示；同步限制上下文状态横幅正文最大高度 `120dp` 可滚动。
   - `ChatMessageComponents.kt` 限制消息内模型报错/中断卡片正文最大高度为 `CHAT_ERROR_CARD_BODY_MAX_HEIGHT_DP`（`260dp`）并支持内部滑动；限制 `liveKeyErrors` 实时多 Key 报错明细为 `180dp` 内部滚动、移除 3 行截断，并将折叠点击收敛至标题栏以防滑动误触收起。
6. **文档与回归测试**：
   - 同步更新 `UI_THEME_DESIGN_SPEC.md` 与 `SettingsScreen.kt`（`CurrentVersionUserUpdates` / `CurrentFeatureHighlights`）；在 `NetworkAndKeyStabilityTest.kt`、`UiPolishRegressionTest.kt` 与 `ApiChatExperienceUpgradesTest.kt` 补充 4 项单元测试并更新关于页断言（103 套件、1,245 → 1,249 项）。

验证：冻结验收 `20261205-025746-599` 脚本 / Gradle 退出 0，586.679 秒；103 套件 / 1,249 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 56 秒（296.518 秒）；排他复制为本机发布目录 `Echo-v2.9.15.apk`（259 → 260 文件、258 → 259 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.15.apk` 46,081,251 字节，SHA-256 `77f0853a3170270bbd5b7ed50dc4d1adaf9139c54f07477109c93eb6db634c57`；`com.aiassistant`、2.9.15/250、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.14 逐字节一致；DEX 8,524,020 字节（+69,760 字节），唯一字符串 35,618 条（较 2.9.14 +247 / -120），45 条新增可读中文与 202 条新增 ASCII 字符串均人工逐条核验完毕，隐私扫描新增命中 0。未连接真机，真机交互与真实接口实测待人工复验。

发布核验：版本提交 `8b286df366fce739f03ba280ee9766316129a3a6` 与 annotated 标签 `v2.9.15`（对象 `291cd35a7c16b39e491c839d29d9f0ac58e8edaa`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.15` 已发布为 Latest，唯一附件 `Echo-v2.9.15.apk` 平台 digest（`sha256:77f0853a3170270bbd5b7ed50dc4d1adaf9139c54f07477109c93eb6db634c57`）与独立下载 SHA-256 及大小（46,081,251 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.14` Release 及远端旧标签 `v2.9.14`，本机全部历史标签与全部历史 APK 保留（260 文件 / 259 APK）。

## 2026-12-04 · 发布 Echo 2.9.14（主题精简与差异化、设置悬浮下拉与 API 管理 8 项体验优化）

版本由 2.9.13/248 递增至 2.9.14/249（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **归档下线「放映室」「声呐」「拾页」三套主题（保留仓库备份、不编入 APK）**：
   - 将 `screening`（放映室）、`sonar`（声呐）及定位重叠的 `folio`（拾页）完整源码定义归档至 `design/archived-themes/`（`README.md` 与 `archived_themes_reference.kt`，位于 Gradle `app/src/main` 之外，不参与 APK 编译打包）。
   - 从 `PersonalizationManager.kt`（活跃主题精简为 12 套，旧存档 ID 经 `EchoAppearancePreset.sanitize()` 安全回落 `existing`）、`EchoThemeStyle.kt`、`Theme.kt`、`Type.kt`、`EchoPaperTexture.kt`、`EchoThemeChrome.kt`、`EchoSectionHeader.kt`、`SyntaxHighlighter.kt`、`MarkdownTableBlock.kt`、`MarkdownText.kt`、`ChatContextComponents.kt`、`ChatMessageComponents.kt`、`SettingsAppearanceTab.kt` 与 `SettingsScreen.kt`（`CurrentFeatureHighlights`）中清理对应活跃分支。
2. **「毛边文库 / 漆匣 / 晨刊」视觉与排版特色重构**：
   - `Theme.kt`、`Type.kt`、`EchoThemeStyle.kt`、`EchoPaperTexture.kt`、`MarkdownText.kt` 与 `SyntaxHighlighter.kt` 从浅/深色板、字体家族、圆角阶梯、段落缩进与代码高亮五维拉大区隔：
     - **毛边文库 (`deckle`)**：暖旧羊皮书页（`#F2E6CC` / `#1F1811`）+ 鞍褐/苔绿 + 全套思源宋体 + 6dp 圆角 + 保留 2.0em 典籍首行缩进与两端对齐。
     - **漆匣 (`lacquer`)**：浅色绯红绢底（`#F5EAEA`）配朱红/镏金/碧玉、深色黑曜深漆（`#0E0A0A`）配镏金/朱红 + 站酷小薇标题配现代无衬线正文 + 12dp 匣盒圆角 + 取消首行缩进左对齐。
     - **晨刊 (`edition`)**：冷灰蓝新闻纸（`#E8ECEF` / `#101418`）+ 油墨青灰/赭石 + 思源宋体粗体刊头配霞鹜新晰黑正文与等宽电讯标 + 2dp 报纸直角 + 取消首行缩进左对齐。
   - 全部 12 套活跃主题在 7 个结构维度上保持 100% 互异，浅/深双模式 13 组角色色对与代码高亮均满足 WCAG AA ≥ 4.5:1。
3. **外观设置「正文排版方式」与「正文字体」悬浮展开列表**：
   - `SettingsAppearanceTab.kt` 新增 `AppearanceAnchoredDropdownSelector`（复用 `EchoAnchoredDropdownPopup` 独立浮层），替换两项 `FlowRow` 芯片组；向下展开时覆盖浮层不挤压/不推动下方内容，字体列表实时渲染各字体的真实字形预览。
4. **API 配置顺序同步至对话设置模型列表及全应用模型选择器**：
   - `AiRepository.kt` 提取 `sortApiConfigsByOrder`，使 `getEnabledApiConfigs()`、`getDefaultApiConfig()` 回退、`getAllVisibleChatModelOptions()` 及内部回退统一走 `getAllApiConfigs()` 的自定义排序；`MainActivity.kt` 的新建创作会话页同步改为读取 `repository.getAllApiConfigs()`。
   - `ChatModelSelectors.kt` 修复 `chatSettingsModelOptions()` 将当前模型强制置顶的问题，保持 `availableOptions` 的 API 配置顺序（仅缺失时追加兜底）。
   - `ChatViewModel.kt` 新增单例订阅 `observeApiConfigChanges()` 监听 `repository.getAllApiConfigs()`，在设置页调整 API 顺序返回已打开的对话后即时刷新模型列表。
5. **API 配置卡片间距收紧（不改变排版结构）**：
   - `SettingsGlassCard` 新增可选 `contentPadding`（默认 `16.dp` 保持其他页面不变）；`ApiConfigCard` 收紧为 `vertical = 11.dp`、`EchoSwitch` 高度 `36.dp`、行间距 `2.dp`、`EchoIconButton(compact)` 高度 `32.dp`，使名称到顶部、名称到默认模型及默认模型到底部的留白略微缩减且三处比例均衡美观。
6. **API 配置卡片拖动到边缘自动滚动页面**：
   - `SmoothReorderState.kt` 新增 `ReorderAutoScrollController` 与 `computeDragAutoScrollSpeedPxPerSec`，`reorderDragHandle` 接入帧驱动边缘热区自动滚动并把实际 `scrollBy` 消耗像素实时叠加至 `onDragDelta`（含边缘起手防误触机制），松手归位精准。
   - `SettingsScreen.kt` 将 `ApiConfigTab` 改为 `Column(Modifier.verticalScroll(scrollState))` 避免 `LazyColumn` 滚出视口销毁拖拽手柄，并实测可视窗口与列表顶缘接入自动滚动。
7. **API 配置管理标题栏右侧可展开的全部 API 快捷列表**：
   - 删除「按住手柄上下拖动可调整排序」提示文字，在标题栏右侧新增「全部 API (N)」悬浮下拉入口（`EchoAnchoredDropdownPopup`），按当前排序展示所有 API 配置（含状态徽章），点击条目直接打开对应 API 配置编辑页。
8. **允许保存未完善 API 草稿（默认停用）与启用前完整度校验**：
   - 新增 `data/repository/helpers/ApiConfigValidation.kt` 统一校验规则（`hasAnyDraftContent`、`isCompleteForEnabling`、`missingEnableRequirements`、`resolveSavedConfigName`）。
   - `SettingsApiConfigDialog.kt` 放宽保存门禁至填写任意内容即可保存（跳过无效地址的轮询落库阻塞，缺名时按名称/厂商/模型/地址回退命名且绝不回显 Key），未满足原有三项条件（有效接口地址、非空 API Key、合法默认模型）时强制默认停用并清晰提示缺失项。
   - `AiRepository.saveApiConfig` 兼容未成形地址（保留去空白原文）、修剪空白 Key 防止误加密并强制限制未完善配置 `isEnabled = false`；`AiRepository.setApiConfigEnabled` 返回 `Boolean` 并在启用前校验完整度；`SettingsScreen.kt` 在卡片与默认 API 选择器中展示「待完善」徽章并拦截对未完善草稿的启用或设为默认操作。
9. **文档与回归测试**：
   - 同步更新 `UI_THEME_DESIGN_SPEC.md`；更新 `UiPolishRegressionTest.kt`、`RetryPreferencesTest.kt`、`ApiChatExperienceUpgradesTest.kt` 并新增 `SmoothReorderTest.kt` 边缘自动滚动测试、`UiPolishRegressionTest.kt` 草稿校验测试及 `ChatRetryRepositoryTest.kt` 两项 Room + `ChatViewModel` 端到端回归测试（103 套件、1,240 → 1,245 项）。

验证：冻结验收 `20261204-224620-766` 脚本 / Gradle 退出 0，526.262 秒；103 套件 / 1,245 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 45 秒；排他复制为本机发布目录 `Echo-v2.9.14.apk`（258 → 259 文件、257 → 258 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.14.apk` 46,048,479 字节，SHA-256 `7caf23365c15fac4f08c1b9c33df1b377eaa749dd26812445bb2360d1972f1d6`；`com.aiassistant`、2.9.14/249、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 181 张位图均与 2.9.13 逐字节一致；DEX 8,454,260 字节（-11,936 字节），唯一字符串 35,491 条（较 2.9.13 +90 / -102），42 条新增可读中文与 48 条新增 ASCII 字符串均核验完毕，隐私扫描新增命中 0。未连接真机，12 套主题观感、外观下拉列表、API 卡片尺寸/边缘拖拽滚动/右侧快捷列表及草稿保存待人工实机复验。

发布核验：版本提交 `97f64c8ea5a10cc99fc82d5f0d681335b6857972` 与 annotated 标签 `v2.9.14`（对象 `425575f98324932a98e78488965c33e003a4282e`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.14` 已发布为 Latest，唯一附件 `Echo-v2.9.14.apk` 平台 digest（`sha256:7caf23365c15fac4f08c1b9c33df1b377eaa749dd26812445bb2360d1972f1d6`）与独立下载 SHA-256 及大小（46,048,479 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.13` Release 及远端旧标签 `v2.9.13`，本机全部历史标签与全部历史 APK 保留（259 文件 / 258 APK）。

## 2026-12-04 · 发布 Echo 2.9.13（API 方括号模型名兼容、真实拉取报错诊断与流式滚动/思考展开修复）

版本由 2.9.12/247 递增至 2.9.13/248（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **API 模型列表兼容方括号前缀与后缀命名**：
   - 新增 `domain/model/ModelNameSanitizer.kt`，并由 `AiRepository.sanitizeModelName / sanitizeModelNames` 与 `SettingsApiConfigDialog.cleanModelName / cleanModelNames` 统一复用。
   - 放宽原先将 `[` / `]` 直接列入 `blockedEdges` 的过度限制，允许中转站常见的成对非空方括号前缀/后缀模型 ID（如 `[渠道]claude-opus-4-6`、`gemini-2.5-pro[free]`），同时继续拦截空白、ISO 控制字符、首尾引号/反斜杠、反向或未闭合括号及残缺 JSON 数组碎片（如 `["gpt-4"`、`["gpt-4"]`、`gpt-4"]`、`[]`）。
2. **API 模型拉取真实失败原因诊断**：
   - 新增 `data/repository/helpers/ModelFetchErrorFormatter.kt`，对 `HttpAccessDeniedException`、`ApiKeyCoolingDownException`、`IllegalArgumentException`、`ApiException`（401/403/404/408/429/5xx 与内嵌错误，自动提取 JSON 错误字段或 HTML `<title>`）、`UnknownHostException`（解析主机名）、`SocketTimeoutException`、`SSLException`、`ConnectException`/`NoRouteToHostException`、`SocketException`/`EOFException`/`ProtocolException`、`JsonParseException` 与空模型清单 `IllegalStateException` 进行结构化分类，并自动脱敏可能回显的 `sk-...` / `Bearer ...` 密钥。
   - `SettingsApiConfigDialog.kt` 以 `keyModelFetchError` 替代原布尔标记，在错误卡片中直接展示格式化后的失败原因并保留“已有模型不会被判为失效”提示；`AiRepository.fetchAvailableModels` 在无预设兜底时亦返回格式化后的真实失败原因。
3. **对话流式自动跟随与底部停靠修复**：
   - `ChatScrollPolicy.kt` 修正 `bottomFollowDistance` / `isAtMeasuredBottom` 计入 `afterContentPadding`，新增 `AutoFollowScrollSnapshot`、`AutoFollowScrollStep` 与 `reduceAutoFollowOnScrollState`，完善 `followMeasuredBottom()` 在底部锚点刚被流式增量推出视口时优先沿流式气泡底边平滑 `scrollBy` 拉回。
   - `ChatScreen.kt` 新增 `runProgrammaticScroll` 计数隔离程序化滚动与真实用户拖动，并在流式跟随协程引入 `snapshotFlow.conflate()` 补齐 70ms 节流尾帧。
4. **思考过程与实时报错面板展开防裁切**：
   - `ChatMessageComponents.kt` 新增 `shouldAnimateThinkingPanelSize`、`thinkingPanelEnterTransition` 与 `thinkingPanelExitTransition`：流式生成期间仅做淡入淡出不做高度裁切动画，静态消息统一以 `Alignment.Top` 顶部锚定展开与收起。
5. **关于页同步与回归测试**：
   - 同步更新 `SettingsScreen.kt`（`CurrentVersionUserUpdates` 与 `CurrentFeatureHighlights`）及 `ApiChatExperienceUpgradesTest.kt`。
   - 新增 `ModelNameSanitizerAndFetchErrorTest.kt`（5 项）、`StreamingScrollAndThinkingTest.kt`（7 项）与 `ChatRetryRepositoryTest.kt` 端到端回归测试（1 项）（总测试 101 → 103 套件、1,227 → 1,240 项）。

验证：冻结验收 `20261204-204015-037` 脚本 / Gradle 退出 0，559.047 秒；103 套件 / 1,240 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒；排他复制为本机发布目录 `Echo-v2.9.13.apk`（257 → 258 文件、256 → 257 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.13.apk` 46,048,483 字节，SHA-256 `100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`；`com.aiassistant`、2.9.13/248、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.12 逐字节一致；DEX 8,466,196 字节（+15,052 字节），唯一字符串 35,503 条（较 2.9.12 +119 / -30），46 条新增可读中文与 73 条新增 ASCII 字符串均核验完毕，隐私扫描新增命中 0。未连接真机，真机覆盖安装、模型拉取诊断卡片、流式贴底跟随与思考面板展开待人工实机复验。

发布核验：版本提交 `9447325cc14969a59a8878f7e48d29fde0795f58` 与 annotated 标签 `v2.9.13`（对象 `a28fe37cdcc7d0fe57b70ff219b3ef5e92b79473`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.13` 已发布为 Latest，唯一附件 `Echo-v2.9.13.apk` 平台 digest（`sha256:100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`）与独立下载 SHA-256 及大小（46,048,483 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.12` Release 及远端旧标签 `v2.9.12`，本机全部历史标签与全部历史 APK 保留（258 文件 / 257 APK）。

## 2026-12-02 · 发布 Echo 2.9.12（全量 15 套主题细节深化、消息底栏按键位置交换、图标焕新与长按悬浮提示）

版本由 2.9.11/246 递增至 2.9.12/247（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **全量 15 套外观主题 7 维互异与微工艺精修**：
   - `EchoThemeStyle.kt` 新增 `EchoSurfacePattern.FolioMarginalia`、`EchoDividerStyle.NauticalRhumb / FolioSectionRule / BauhausTriad`、`EchoMarkdownHeadingStyle.SwissHeading`、`EchoMessageMetaStyle.AiryNote / DraftStamp` 与 15 套 `EchoCodeSyntaxStyle`，实现全部 15 套主题在底纹、框饰、版头、分隔线、Markdown 标题、元数据格式与代码语法 7 个维度上 100% 互异。
   - `Type.kt` 接入内置 `ClassicalSlenderFontFamily`（站酷小薇体：棉纸诗笺/青瓷标题）与 `CrispSansFontFamily`（霞鹜新晰黑：晴空/墨白/构型/放映室标题与晴空正文），并统一显式声明 `FontSynthesis.All`。
   - `EchoPaperTexture.kt`、`EchoThemeChrome.kt`、`EchoSectionHeader.kt` 逐套深化全部 14 套风格底纹与边框工艺、15 套独立分隔线、首页字标与 15 套互异分区前导标。
   - `SyntaxHighlighter.kt`、`MarkdownTableBlock.kt`、`MarkdownText.kt`、`EchoGlassCard.kt`、`ChatMessageComponents.kt`、`HomeScreen.kt` 落地 15 套主题代码高亮（浅/深双模式核心语义色对比度均 ≥ 4.5:1，墨白纯黑白灰 + 斜体字符串）、主题自适应表格、修复多行引用块左竖线固定 `24dp` 高度缺陷并适配全 15 套引用与 H1/H2 标题下饰线、修正经典玻璃高光裁切并统一首页会话卡片模型徽章形状。
   - `SettingsAppearanceTab.kt` 将主题列表升级为响应当前浅/深模式的实时微缩材质预览卡 `ThemePresetMiniPreview` 并同步 15 套主题说明文案；同步更新 `UI_THEME_DESIGN_SPEC.md`。
2. **对话页消息底栏位置交换、图标统一焕新与长按悬浮提示**：
   - `ChatMessageComponents.kt` 引入 `resolveFooterInlineActions` / `resolveFooterOverflowActions` 统一驱动底栏排布：用户消息下方交换「收藏」与「仅修改内容」位置（直接操作栏展示「仅修改内容」，更多菜单在「重新编辑」下方展示「收藏 / 取消收藏」）；模型回复下方交换「收藏」与「编辑回复」位置（直接操作栏展示「编辑回复」，更多菜单顶部展示「收藏 / 取消收藏」），并同步修正 `hasSecondaryActions` 判定。
   - 「仅修改内容」与「编辑回复」统一采用 `Icons.Default.Edit` 标准铅笔符号。
   - 新增专属矢量图标 `EchoEditRegenerateIcon`（24dp 视口 4 段矢量路径：前景斜向编辑铅笔 + 后方镂空分隔的顺时针重新生成圆弧箭头），用于用户消息更多菜单中的「重新编辑」。
   - 新增 `FooterTooltipActionButton` 与 `computeFooterTooltipOffset`，并改造 `FooterIconButton`、`VariantSwitcher` 与分支按键：用户消息与模型回复下方全部仅显示符号的功能键（上一版、下一版、复制、仅修改内容/编辑回复、分支对话、引用、重新生成、更多操作）均支持长按触觉反馈并弹出主题协调悬浮提示（优先按键上方居中、边缘防裁剪、贴顶自动翻折下方，按住持续显示、松手 1.6 秒自动淡出，`focusable = false` 不抢占输入法焦点，且复用 `computePopupWindowPositionDrift` 兼容自由小窗）。
3. **关于页同步与回归测试**：
   - 同步更新 `SettingsScreen.kt`（`CurrentVersionUserUpdates` 与 `CurrentFeatureHighlights`）及 `ApiChatExperienceUpgradesTest.kt`。
   - `UiPolishRegressionTest.kt` 新增 5 项测试：`allFifteenPresetsHaveUniqueStructuralChromeAndReadableSyntaxPalettes`、`messageFooterSwapsFavoriteAndEditPositionsForUserAndAssistant`、`editRegenerateIconCombinesPenAndRefreshVectorPaths`、`footerTooltipOffsetCentersAboveAnchorAndClampsEdges`、`messageFooterRendersSwappedButtonsAndSupportsLongPressTooltips`（总测试 101 套件、1,222 → 1,227 项）。

验证：冻结验收 `20261202-031726-018` 脚本 / Gradle 退出 0，343.616 秒；101 套件 / 1,227 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 42 秒；排他复制为本机发布目录 `Echo-v2.9.12.apk`（256 → 257 文件、255 → 256 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.12.apk` 46,048,483 字节，SHA-256 `b638c1200af3149008e6468d900685e189b8df35b8f55071d6df15bf885aa075`；`com.aiassistant`、2.9.12/247、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 181 张位图均与 2.9.11 逐字节一致；DEX 8,451,144 字节（+61,916 字节），唯一字符串 35,413 条（较 2.9.11 +128 / -59），24 条新增可读中文与 104 条新增 ASCII 字符串均核验完毕，隐私扫描新增命中 0。未连接真机，15 套主题真机浅/深双模式观感与消息底栏长按悬浮提示交互待人工实机复验。

发布核验：版本提交 `e3c7e4447c8e6656d98f041859c626e4cca22552` 与 annotated 标签 `v2.9.12`（对象 `5b0f5f7f96cb68faa3670749ff23c217148bcf70`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；GitHub Release `v2.9.12` 已发布为 Latest，唯一附件 `Echo-v2.9.12.apk` 平台 digest（`sha256:b638c1200af3149008e6468d900685e189b8df35b8f55071d6df15bf885aa075`）与独立下载 SHA-256 及大小（46,048,483 字节）一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.10` Release 及远端旧标签 `v2.9.10` / `v2.9.11`，本机全部历史标签与全部历史 APK 保留（257 文件 / 256 APK）。

## 2026-12-01 · 发布 Echo 2.9.11（悬浮窗输入框水滴光标样式统一与消息文本选区光标错位修复）

版本由 2.9.10/245 递增至 2.9.11/246（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **悬浮窗输入框选区光标样式统一（保留既有坐标修正代码不动）**：
   - `EchoNativeTextField.kt` 保持零改动；`EchoEditorSelectionHandles.kt` 完整保留 `isFloatingWindowHost()`、`view.getLocationInWindow`、`textLayoutInWindow`、`handleAnchor` 与拖拽更新逻辑，仅将绘制样式由旧版竖杆圆球替换为与全屏正常模式一致的 Compose 标准 `25dp` 水滴（`40dp` 触控热区、按左右与 Bidi 方向采用 `AbsoluteAlignment.TopRight / TopLeft` 对齐尖端，读取 `LocalTextSelectionColors.current.handleColor` 并以主题 `primary` 兜底，提取可测辅助函数 `isLeftEditorSelectionHandle` 与 `editorHandlePopupPosition`）。
2. **悬浮窗消息文本选区光标错位修复**：
   - 新增 `EchoSelectionContainer.kt`：在悬浮窗模式下提供轻量 `SelectionPopupHostView` + `WindowManager` 动态代理，实时测算平台漂移 `computePopupWindowPositionDrift(positionInWindow, positionInRoot, hostViewLocationInWindow)`，仅针对 `TYPE_APPLICATION_SUB_PANEL` 选区手柄弹窗返回克隆后的校准 `WindowManager.LayoutParams`（跳过首次 `addView` 的 `(0, 0)` 占位，避免重复布局双倍扣减），并在 `SelectionContainer` 内容区立即恢复真实 `LocalView`；非悬浮窗模式直通原生 `SelectionContainer`。
   - `ChatMessageComponents.kt` 将模型回复/用户消息正文、`CitationDetailDialog` 与 `ToolCallDetailDialog` 3 处 `SelectionContainer` 替换为 `EchoSelectionContainer`。
3. **回归测试与关于页同步**：
   - 新增 `FloatingSelectionHandleTest.kt`（6 项单元与 Robolectric 测试覆盖手柄方向、尖端锚点、漂移测算、幂等克隆、`WindowManager` 动态代理与 `LocalView` 恢复），同步更新 `SettingsScreen.kt` 关于页文本与 `ApiChatExperienceUpgradesTest.kt`（总测试 101 套件、1,216 → 1,222 项）。

验证：冻结验收 `20261201-210159-710` 脚本 / Gradle 退出 0，514.162 秒；101 套件 / 1,222 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 33 秒；排他复制为本机发布目录 `Echo-v2.9.11.apk`（255 → 256 文件、254 → 255 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.11.apk` 46,015,715 字节，SHA-256 `511a87697a78d79f67eef4402b4ac377b58aadde17179b2a306062c08a91ee6b`；`com.aiassistant`、2.9.11/246、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.10 一致；DEX 8,389,228 字节（+4,732 字节），唯一字符串 35,345 条（较 2.9.10 +42 / -25），7 条新增可读中文经人工逐条核验均为本版关于页文案与版本号，隐私扫描新增命中 0。已在 Android 平板真机完成 `adb install -r` 覆盖安装及自由悬浮窗/全屏实测通过（模型回复中段与首字、用户消息、拖拽扩选、移动窗口实时跟手、输入框中段与首字标准 `25dp` 水滴光标及拖拽、菜单弹窗零异常与全屏无回归，`logcat` 零崩溃）。

发布核验：版本提交 `907b8ae910a0496bc77e8db79648c5f5dc55f83a` 与 annotated 标签 `v2.9.11`（对象 `bc8c40c1fe2176d44f33b9b7b1109feaf4d77f02`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；因本机 `gh` 认证令牌失效，GitHub Release `v2.9.11` 尚未创建上传（待运行 `gh auth refresh -h github.com` 重新授权后补传），故暂未撤下远端旧 `v2.9.10` Release 与远端标签；本机历史标签与全部历史 APK 保留（256 文件 / 255 APK）。

## 2026-12-01 · 发布 Echo 2.9.10（开启时间线关闭通道 B 静默写入、捕捉用户明确设定、菜单调整与原地 Diff 精修修复）

版本由 2.9.9/244 递增至 2.9.10/245（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。

改动：
1. **普通对话开启时间线时关闭通道 B 自动静默写入会话设定**：
   - `AiRepository.kt` 与 `ChatViewModel.kt` 在普通对话开启时间线（`enableTimeline != false`）时跳过后台抽取通道 B 对 `conversation` 会话设定的自动提取与静默写入，统一收口至时间线待确认审阅流程；关闭时间线时保留原有行为。
2. **时间线与设定提取捕捉用户输入明确声明**：
   - `TimelineMemoryHelper.kt`、`SessionSettingReconciler.kt` 与 `AiRepository.kt` 强化增量/全量提取与仲裁提示词要求捕捉用户在发言与括号中声明的长期设定、称呼与规则（如【注意：A应该叫B哥哥】），并补充本地显式声明识别与去前缀兜底（排除纯剧情调度口令），纳入待确认审阅与冲突覆盖对照。
3. **消息操作菜单位置调整**：
   - `ChatMessageComponents.kt` 将下拉菜单中的「原地精修 (Diff)」项移动至「从上下文中排除」下方。
4. **双端原地精修 (Diff) 全面修复**：
   - `CreationWorkbenchModels.kt`、`AiWorkbenchRuntimeHelper.kt` 与 `AiRepository.kt` 完善精修系统提示规则、协议层无冗余干扰与零改动纠错重试机制。
   - `TextDiffHelper.kt`、`ChatViewModel.kt`、`ChatScreen.kt` 与 `InPlaceDiffRefineDialog.kt` 优化中文单换行段落识别与长段按句差分，修正「对比原文 Diff」与「精修全文」双模式预览效果及零改动提示状态。
5. **回归测试与关于页同步**：
   - `MemoryExtractionRepositoryTest.kt`、`MemoryTimelinePrecisionAndHardcodingRegressionTest.kt`、`TimelineMemoryTest.kt` 与 `ApiChatExperienceUpgradesTest.kt` 新增/更新对应测试（总测试 100 套件、1,210 → 1,216 项），同步更新 `SettingsScreen.kt` 关于页文本与测试。

验证：冻结验收 `20261201-165335-596` 脚本 / Gradle 退出 0，362.41 秒；100 套件 / 1,216 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，341.958 秒（5 分 42 秒）；排他复制为本机发布目录 `Echo-v2.9.10.apk`（254 → 255 文件、253 → 254 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.10.apk` 46,015,715 字节，SHA-256 `9e5d662dbb1dccd2016b8fa2741a3a9a12ddddaa25c343ae0330b3be6193c14e`；`com.aiassistant`、2.9.10/245、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.9 一致；DEX 8,384,496 字节（+22,412 字节），唯一字符串 35,334 条（较 2.9.9 +102 / -49），50 条新增可读中文经人工逐条核验均为本版提示词、声明识别、原地精修提示、关于页文案与版本号，隐私扫描新增命中 0。未连接真机，真机覆盖升级及 4 项修复实机表现待人工验收。

发布核验：版本提交 `b883aa2f811fae9b39defd89dd2a239251699afd` 与 annotated 标签 `v2.9.10`（对象 `e2f68ad900024e1f5355d689d3d91e617cccacc5`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.10 Release 为 Latest，唯一附件 `Echo-v2.9.10.apk` 的平台 digest（`sha256:9e5d662dbb1dccd2016b8fa2741a3a9a12ddddaa25c343ae0330b3be6193c14e`）、独立下载 SHA-256 与大小（46,015,715 字节）均与本机一致，正文与 `release-notes/latest.md` 同步。按仅保留最新版策略已删除远端旧 v2.9.9 Release 与远端标签；本机 `v2.9.9` 标签（`5170dfbcfa9d25087d80693320e163783c5baeb8`，仅本机、未推送）与全部历史 APK 保留（255 文件 / 254 APK）。

## 2026-11-30 · 发布 Echo 2.9.9（「关于我」单会话开关与全仓细节优化开关化、默认关闭治理）

版本由 2.9.8/243 递增至 2.9.9/244（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 由 v39（25 个实体）显式升级至 **v40（25 个实体）**，经 `MIGRATION_39_40` 保留全部既有数据并导出 `app/schemas/com.aiassistant.data.local.AppDatabase/40.json`。

改动：
1. **「关于我」与自定义偏好单会话开关（默认关闭）及全局总开关**：
   - `Models.kt` 为 `Conversation` 新增 `@ColumnInfo(defaultValue = "0") val enablePersonalization: Boolean = false`、为 `ChatRequestOptions` 新增 `enablePersonalization: Boolean? = null`；`AppDatabase.kt` 与 `AppDatabaseMigrations.kt` 落地 `MIGRATION_39_40` 并纳入 `LEGACY_REPAIR_MIGRATIONS`；`BackupGraphStore.kt` 支持导出/恢复并在旧快照缺失该字段时默认恢复为 `false`。
   - `AiRepository.buildEffectiveSystemPrompt` 改为仅在 `!isRoleplay && options?.enablePersonalization == true` 时调用 `personalizationManager.buildPrompt()`，分支克隆（`createBranchConversation`）与复制对话完整继承 `enablePersonalization`；`ChatViewModel.kt` 同步读写并在 `applyCurrentModelOption` 中修复切模型时保留全部会话级高级参数。
   - `ChatSettingsDialogs.kt` 在普通对话「对话设置 → 提示与记忆」新增「“关于我”与自定义偏好」单会话开关（默认关闭）并展示全局总开关/空值状态提示；`SettingsPromptsMemoryTab.kt` 正式暴露 `PersonalizationSettings.enabled` 全局总开关（开关时 100% 保留已填文本）。
2. **全局提示词、内置基础规范与创作教学指引开关补齐（默认关闭）**：
   - `PersonalizationManager.kt` 新增 `globalSystemPromptEnabled`、`defaultAssistantBasePromptEnabled`、`globalRoleplayPromptEnabled`（均默认 `false`）。
   - `AiRepository.kt` 分别门控全局系统提示词兜底与内置基础助手规范（`basePrompt`）；`RoleplayRepository.kt`、`ChatViewModel.kt` 与 `RoleplayViewModel.kt` 门控创作全局教学指引，关闭后绝不强行拼接内置 `DEFAULT_FICTION_TEACHING_GUIDELINES`。
3. **全仓细节优化开关化与默认关闭治理**：
   - `PersonalizationManager.kt` 新增 `showStoryStudioHud`、`enableChapterBeatInjection`、`enableForeshadowingInjection`、`enableCodexProgressionInjection`、`enableStyleDnaInjection`（均默认 `false`），并将原有默认开启的 `macroEngineEnabled`、`regexEngineEnabled`、`enableSettingContinuityAnchor`、`enablePlotChunkRecall` 统一改为默认关闭（`false`）。
   - `ChatScreen.kt` 按 `showStoryStudioHud` 门控创作顶部状态条（HUD）；`AiRepository.kt` 与 `RoleplayRepository.kt` 分别门控章节细纲/Scene Beats、已完结章摘要、待回收伏笔账本、角色/世界书 Codex 演进补丁及文风 DNA/优先级权重注入。
   - `SettingsPromptsMemoryTab.kt`、`SettingsAppearanceTab.kt` 与 `StoryWorkbenchComponents.kt` 在设置页及创作面板对应分区联动提供上述全部开关；同步更新 `SettingsScreen.kt` 关于页「本次更新 / 功能特性」。
4. **回归测试**：
   - `ApiChatExperienceUpgradesTest.kt`、`BackupGraphStoreTest.kt`、`ChatSettingsDraftTest.kt` 新增 6 项测试覆盖 Room v39→v40 迁移、便携备份兼容、全量细节优化开关默认关闭校验、单会话与全局「关于我」及全局提示词/内置规范门控、创作工作台增强注入门控与 v2.9.9 关于页校验；`InputInjectionRepositoryTest.kt` 补充无系统提示词时 Anthropic `system` 字段为空的安全判空（总测试 100 套件、1,204 → 1,210 项）。

验证：冻结验收 `20261130-013929-892` 脚本 / Gradle 退出 0，302.36 秒；100 套件 / 1,210 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒（341.644 秒）；排他复制为本机发布目录 `Echo-v2.9.9.apk`（253 → 254 文件、252 → 253 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.9.apk` 45,999,327 字节，SHA-256 `4c86e83f4fbe71477c39030ac89a1676ca4d829873de34a8012a24220dd47528`；`com.aiassistant`、2.9.9/244、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.8 一致；DEX 8,362,084 字节（+32,908 字节），字符串 35,281 条（唯一 35,275 条，较 2.9.8 +158 / -85），72 条新增可读中文经人工逐条核验均为本版开关文案、关于页更新说明与版本号，隐私扫描新增命中 0。未连接真机，真机 v39→v40 覆盖升级、单会话「关于我」开关及全仓默认关闭细节开关待人工验收。

发布核验：版本提交 `ac99718d79d032f9d652cbc185f76af1c017e5dc` 与 annotated 标签 `v2.9.9`（对象 `5170dfbcfa9d25087d80693320e163783c5baeb8`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.9 Release 为 Latest，唯一附件 `Echo-v2.9.9.apk` 的平台 digest（`sha256:4c86e83f4fbe71477c39030ac89a1676ca4d829873de34a8012a24220dd47528`）、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致，正文与 `release-notes/latest.md` 同步。按仅保留最新版策略已删除远端旧 v2.9.8 Release 与远端标签；本机 `v2.9.8` 标签（`d5c89f53c0c35b2d56cf2150951d2a0bfa670239`，仅本机、未推送）与全部历史 APK 保留（254 文件 / 253 APK）。

## 2026-11-29 · 发布 Echo 2.9.8（P0/P1/P2 对话与创作体系全面升级、双端可控 Diff 改写、创作 UI 重设计与关于页更新）

版本由 2.9.7/242 递增至 2.9.8/243（更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」）；Room 由 v38（22 个实体）显式升级至 **v39（25 个实体）**，经 `MIGRATION_38_39` 保留全部既有数据并导出 `app/schemas/com.aiassistant.data.local.AppDatabase/39.json`。

改动：
1. **Room v39 数据库扩展与便携备份兼容**：
   - 新增 `CreationWorkbenchModels.kt`、`WorkbenchDaos.kt` 与 `story_chapters`、`foreshadowing_items`、`regex_rules` 三张实体表；扩展 `ApiUsageStat`（`cacheCreationTokens`）、`Conversation`（`directorNote`、`activeModeChips`、`chatVarsJson`、`currentChapterId`、`prosePriorityMode`、`styleDnaJson` 及高级采样参数列）、`CharacterProfile`（`progressionsJson`）与 `WorldBookEntry`（次关键词、4 逻辑、正则/大小写/整词、概率、扫描深度、`sticky/cooldown/delay`、递归控制、`@D` 深度与演进补丁列）。
   - `AppDatabase.kt` 与 `AppDatabaseMigrations.kt` 落地 `MIGRATION_38_39` 并纳入 `LEGACY_REPAIR_MIGRATIONS`；`BackupGraphStore.kt` 支持 v39 新表与扩展字段读写并向下兼容导入旧版 v38 / v37 备份。
2. **P0 · 前缀缓存分层、同前缀滚动压缩与静默可观测性**：
   - `PromptCacheHelper.kt`、`AiRepository.kt`、`ContextCompressionPlanner.kt` 将思考/联网等动态能力指令移至 Zone 3 `<runtime_turn_context>`；System Prompt 采用方案 A 稳定度排序且中途修改即时生效（无冻结快照、无打断弹窗）；单批同模型且旧摘要合法时启用同前缀滚动摘要压缩（含自动回退）；`LT` 长对话 24 轮以上按 4 轮阶梯滞后截断。
   - `StatsScreen.kt` 新增「缓存写入」统计胶囊，`ChatContextComponents.kt` 新增「最近一轮前缀缓存诊断」卡片，`ChatSettingsDialogs.kt` 在「输入注入回复」下方补充静默缓存提示。
3. **P1 · 无损语气控制、高级采样、完整世界书、宏/双模式正则/手动 OOC 与记忆补齐**：
   - `PersonalizationManager.kt`、`SettingsPromptsMemoryTab.kt`、`SettingsPersonalizationTab.kt` 新增独立 `structuredSoulEnabled`（默认关闭）及三段式人格字段（永不覆盖原 `aboutUser`），普通对话 `ordinaryChatToneToolsEnabled` 默认关闭实现零迁移成本。
   - `ChatModelSelectors.kt` 与 `ChatSettingsDialogs.kt` 解锁非 Claude 温度上限至 2.0，新增默认折叠的「高级采样参数」抽屉（无 Assistant Prefill）。
   - `WorldBookModels.kt`、`WorldBookActivation.kt`、`WorldBookImport.kt` 实装次关键词 4 逻辑、正则/整词/概率、`Sticky/Cooldown/Delay`（含 `historyHash` 防回滚）、最多 3 层级联递归、`@D` 深度插入、SillyTavern JSON 无损导入导出及「世界书命中透视」弹窗，普通与创作双端通用。
   - 新增 `EchoMacroEngine.kt`、`EchoRegexEngine.kt`、`MemoryFtsIndexHelper.kt`、`MemoryTraceRecorder.kt`，激活环境变量/会话宏、双模式正则（展示态卡片折叠 / 发送态深度清洗）、辅助模型手动 OOC 审校、SQLite FTS5/FTS4 分词索引、记忆提取可观测轨迹及 `LongTermMemoryEngine.kt` M3 多查询 `simpleCC` + 段落级 `childToParentRRF` + 第 4 桶 `randomMemoryRatio`。
4. **P2 · 双端可控原地 Diff 改写、长篇创作工作台与创作 UI 排版重设计**：
   - 新增 `TextDiffHelper.kt`、`InPlaceDiffRefineDialog.kt`，在普通对话与创作对话的消息操作栏统一接入「原地精修 (Diff)」：支持整条或按连续自然段选择、快捷方向 + 自由编辑修改指令、红绿行内对照、多候选切换、追加微调重生及原地无损替换（旧版保留在消息历史分支中可随时撤销）。
   - 新增 `CodexProgressionHelper.kt`、`ProseStyleEngine.kt`、`StoryExportHelper.kt`、`AiWorkbenchRuntimeHelper.kt` 并扩展 `RoleplaySmartAnalyzer.kt`，实现章节大纲/场景节拍、伏笔台账、角色/世界书演进补丁（Codex）、样本文风 DNA 提取、可编辑中文 AI 腔黑名单与默认关闭的提示胶囊、断点续扫逐章 Map-Reduce 拆书导入以及标准 Markdown (`.md`) / EPUB 3 (`.epub`) 整书导出。
   - 新增 `StoryWorkbenchComponents.kt` 并重构 `StoryUnifiedSettingsDialog.kt`、`ChatStoryDialogs.kt`、`StoryReadingComponents.kt`、`PlotActionBar.kt`、`StoryWorkspaceState.kt`、`CharacterEditorScreen.kt`、`ChatViewModel.kt`、`ChatScreen.kt`、`ChatMessageComponents.kt`，落地顶部极简创作状态条（Studio HUD Strip）与 5 分区统一创作面板（章节伏笔 / 角色设定 / 剧情时间线 / 文风与 OOC / 工具与导出），同步更新 `UI_THEME_DESIGN_SPEC.md` 及 `SettingsScreen.kt` 关于页「本次更新 / 功能特性」。
5. **回归测试**：
   - 新增 `ApiChatExperienceUpgradesTest.kt`（19 项端到端测试），同步适配 `BackupGraphStoreTest.kt`（v38→v39 迁移回归）、`RoleplayParserAndStreamingTest.kt`、`V255FeaturesTest.kt` 并消除 `ChatRetryRepositoryTest.kt` 附件重生成用例的后台时间线并发抖动（总测试 99 → 100 套件、1,185 → 1,204 项）。

验证：冻结验收 `20261129-213732-194` 脚本 / Gradle 退出 0，321.89 秒；100 套件 / 1,204 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 04 秒（364.048 秒）；排他复制为本机发布目录 `Echo-v2.9.8.apk`（252 → 253 文件、251 → 252 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.8.apk` 45,999,327 字节，SHA-256 `34acd591098fa91759a4fe9a2200309fd8d55a69364fd0346dad2bafa520273d`；`com.aiassistant`、2.9.8/243、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 7 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.7 一致；DEX 8,329,176 字节（+512,648 字节），字符串 35,208 条（唯一 35,202 条，较 2.9.7 +3,594 / -2,075），599 条新增可读中文经人工逐条核验均为本版功能、提示词、关于页文案与版本号，隐私扫描新增命中 0。未连接真机，真机 v38→v39 覆盖升级、创作工作台布局、双端 Diff 改写与真实模型缓存统计待人工验收。

发布核验：版本提交 `cd34f4bf1f72d7a07e89f669eb3f5230b51b6d20` 与 annotated 标签 `v2.9.8`（对象 `d5c89f53c0c35b2d56cf2150951d2a0bfa670239`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.8 Release 为 Latest，唯一附件 `Echo-v2.9.8.apk` 的平台 digest（`sha256:34acd591098fa91759a4fe9a2200309fd8d55a69364fd0346dad2bafa520273d`）、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.7 Release 与远端标签；本机 `v2.9.7` 标签（`44cec094a37a653a298982fb757d2dfad012d5b1`，仅本机、未推送）与全部历史 APK 保留（253 文件 / 252 APK）。

## 2026-11-29 · 发布 Echo 2.9.7（长对话记忆/时间线防混淆修复、M3/向量检索正向化、硬编码清理与设定/时间线检索工作台）

版本由 2.9.6/241 递增至 2.9.7/242（仅更新 `app/build.gradle.kts`）；Room 保持 **v38（22 个实体）**不变，无 schema 与备份格式变更。

改动：
1. **长对话记忆冲突仲裁与防时间线混淆（普通对话 + 创作/角色扮演双链路）**：
   - `PersonalizationManager` 新增 `DEFAULT_STRUCTURED_MEMORY_ROLE_PROMPT`，将 JSON 仲裁角色提示与旧版纯文本记忆提示解耦，避免 `IGNORE` 指令干扰 SmartAdd JSON 输出；`AiRepository` / `SmartMemoryExtractor` 统一走 `ADD / MERGE / CONFLICT / SKIP` 软归档演化链，不再让新旧称呼并存。
   - `SessionSettingReconciler` 扩展单轮会话设定增量冲突覆盖仲裁（`ADD / UPDATE / NOOP`）与原文依据校核，`ChatPendingReviewPanels` 与 `TimelineReconcileDialog` 清晰展示「原设定 → 新设定」替换对照。
   - `ChatContextAssemblyHelper`、`RoleplayRepository`、`TimelineMemoryHelper` 与 `AiRepository` 为早期时间线节点与历史召回块统一加注相对时间差与「已发生 · 非今日待办 / 冲突以最新状态为准」强时间边界，避免早期开场情节或过往日程被当成当日待办重复触发。
2. **M3 独立增量剧情分块与 M2 全对象低噪向量检索**：
   - `AiRepository.ensureRollingSummary` 在上下文窗口 `>= 8,000` 时采用 `<segment_time>/<segment_summary>/<rolling_summary>` 双段输出，使 `ConversationSummaryChunk` 仅持久化本批次独立事件与真实时段；自动识别旧版累计快照分块并暂停召回（界面提示点「从头重建」一键升级），消除反复复读开场对话的问题。
   - `SemanticEmbeddingEngine` 引入绝对相似度门槛（`>= 0.32`）、Top-1 自适应带宽（`>= max(0.32, best - 0.14)`）与语义门槛；`AiRepository` 将向量建索与混合检索扩展至 `memory`、`session_memory`、`timeline`、`chunk` 四类对象，修复时间线原始 SQL 列名（`eventContent`）映射缺陷，并在 `SettingsPromptsMemoryTab` 展示四类计数与最近嵌入异常诊断。
   - `LongTermMemoryEngine` 优化小语料 BM25 IDF 平滑（`effectiveN = maxOf(items.size, 8)`）与规模自适应命中阈值，并补充中文高频虚词/口语停用词表降低无意义 2-gram 噪声。
3. **全仓硬编码审查与清理**：
   - 删除 `AiRepository.isHighPriorityDirective` 与 `LongTermMemoryEngine.inferCategory` 中对 `"老板"` 等普通职业/称谓词的脆弱硬编码，杜绝普通剧情词误升为 Zone 1 常驻指令或强制 `INSTRUCTION`；`TimelineMemoryHelper.estimateTimeSpanJumpDays` 标记 `@Deprecated` 仅保留历史测试兼容；保留结构化协议字段、安全预算阈值及合法称呼声明正则。
4. **长对话时间线与设定全屏浏览及快速检索工作台**：
   - 新增 `MemoryTimelineBrowseHelper.kt` 与 `MemoryTimelineBrowseComponents.kt`，重构 `ChatMemorySection.kt`、`ChatTimelineSection.kt`、`TimelineReconcileDialog.kt` 与 `ChatContextComponents.kt`（并改用 `androidx.core.graphics.toColorInt` 保持 Lint 零新增警告）。
   - 支持空格分隔多词 AND 搜索、`#序号` 定位、命中关键词高亮、分类/置顶/阶段胶囊筛选、时间正序/最新倒序切换、长文折叠展开、阶段直达条、全屏工作台切换及右侧可拖动滑块与顶部/底部快跳。
5. **回归测试**：
   - 新增 `MemoryTimelinePrecisionAndHardcodingRegressionTest.kt`（8 项端到端回归测试覆盖旧称呼覆盖、M3 双段独立分块、旧累计分块屏蔽、向量全对象与列名映射、相似度降噪、`"老板"` 硬编码移除及设定/时间线检索定位），同步适配 7 个既有测试套件（总测试 98 → 99 套件、1,177 → 1,185 项）。

验证：冻结验收 `20261129-171738-320` 脚本 / Gradle 退出 0，395.339 秒；99 套件 / 1,185 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 33 秒；排他复制为本机发布目录 `Echo-v2.9.7.apk`（251 → 252 文件、250 → 251 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.7.apk` 45,786,335 字节，SHA-256 `b7dd344075d187153570e087adee4db380b8bef920478b8d0fa70fe11f3d5313`；`com.aiassistant`、2.9.7/242、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.6 一致；DEX 7,816,528 字节（+115,112 字节），字符串 33,689 条（唯一 33,683 条，较 2.9.6 +401 / -115），新增 176 条可读中文经人工逐条核验均为本版记忆/向量/分块/工作台文案与版本号，隐私扫描新增命中 0。未连接真机，真机覆盖升级、真实模型/Embedding 网关与长列表工作台手感待人工验收。

发布核验：版本提交 `4c3c672a5b069f7f07f2699113bfe181306a2af9` 与 annotated 标签 `v2.9.7`（对象 `44cec094a37a653a298982fb757d2dfad012d5b1`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.7 Release 为 Latest，唯一附件 `Echo-v2.9.7.apk` 的平台 digest（`sha256:b7dd344075d187153570e087adee4db380b8bef920478b8d0fa70fe11f3d5313`）、独立下载 SHA-256 与大小（45,786,335 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.6 Release 与远端标签；本机 `v2.9.6` 标签（`91af0842f36927edec71329d42c580e8fa3ab60c`，仅本机、未推送）与全部历史 APK 保留（252 文件 / 251 APK）。

## 2026-11-27 · 发布 Echo 2.9.6（M1/M2/M3 长期记忆重构、设定近端防遗忘锚点与分批容错/超额压缩）

版本由 2.9.5/240 递增至 2.9.6/241（仅更新 `app/build.gradle.kts`）；Room 由 v37（20 实体）显式升级至 **v38（22 实体）**，经 `MIGRATION_37_38` 保留全部历史数据并导出 `app/schemas/com.aiassistant.data.local.AppDatabase/38.json`。

改动：
1. **Room v38 持久化与便携备份兼容**：
   - `Models.kt` 扩展 `MemoryItem`（`category`、`importance`、`isPinned`、`archivedAt`、`supersededById`、`relatedIdsJson`、`accessCount`、`lastAccessedAt` + 2 索引），新增 `ConversationSummaryChunk`（`conversation_summary_chunks`，外键 CASCADE）与 `VectorEmbeddingEntity`（`vector_embeddings`，复合主键）及 OpenAI 兼容 Embedding 请求/响应 DTO；`PendingMemoryCandidate` 新增 `importance`、`relatedIdsJson`、`alreadySavedMemoryId`。
   - 新增 `MemoryExtraDaos.kt`（`SummaryChunkDao`、`VectorEmbeddingDao`）；`Daos.kt` 过滤 `archivedAt IS NULL` 并提供非截断全量读取、归档恢复、置顶与访问计数方法；`AppDatabase.kt` 与 `AppDatabaseMigrations.kt` 落地 `MIGRATION_37_38`（旧版 `global` 归一为 `user` 并回填分类/重要度）并纳入 `LEGACY_REPAIR_MIGRATIONS`；`BackupGraphStore.kt` 支持 v38 字段与剧情分块导入导出（排除派生向量缓存）并兼容导入旧版 v37 备份。
2. **M1 长期记忆全链路升级**：
   - 新增 `LongTermMemoryEngine.kt`：实现中英 2/3-gram + 英文分词器、BM25、实体加权、分类衰减、ACT-R 访问热度、1-hop 关联图扩展与 MMR ($\lambda=0.75$) 多样性去重；修复 `AdvancedMemoryEngine.calculateHybridScore` 中文分词缺陷与 `RoleplayRepository` 的 80 条硬截断。
   - 接入本地 Gatekeeper 拦截闲聊/一次性任务、SmartAdd JSON（`ADD/MERGE/CONFLICT/SKIP`）冲突仲裁与软归档演化、以及 `auto`（默认静默保存 + 轻提示）与 `review`（手动审核）写入模式解耦；动态放大记忆总预算（大窗口最高至 8,000 tokens）并消除超预算断言崩溃。
3. **M2 可选语义向量检索（Embedding · 默认关闭）**：
   - 新增 `SemanticEmbeddingEngine.kt`、`AiApiService.createEmbeddings` 与短超时 `RetrofitClient.getEmbeddingService`；实现 Tavo 风格 `embeddingSpaceId` 空间防混维、Token 感知分批索引（≤16 条 / ≤6,000 tokens）及与 BM25 的 RRF ($k=60$) 融合；关闭、未配置或异常时 100% 无缝降级回 M1 全流程。
4. **设定/时间线近端连续性锚点（保持 Zone 1 前缀缓存稳定）**：
   - 在 `AiRepository.buildSplitMemoryBlocks` 中维持 Zone 1 静态系统前缀逐字节不变，并在 Zone 3 临近当前用户消息注入 `<active_continuity_anchor>`，精准召回当前场景相关设定约束与最新时间线锚点。
5. **分批持久化断点续传、敏感内容三阶隔离、超额分段压缩与 M3 剧情分块记忆**：
   - `ChatViewModel` 修复默认全量重压问题，改为增量续压并单设「从头重建」；`AiRepository.ensureRollingSummary` 每批落盘 `ConversationSummaryChunk` 并前推 `summaryUpdatedMessageId` 水位线，支持中断续压与实时批次进度回调。
   - 角色扮演/故事模式启用中立客观档案体提示词与细粒度分批（4,800 tok / 18 条）；遇安全拒答按「二分拆批隔离 → 辅助模型接力 → 脱敏结构化本地连续性占位摘要」三阶降级，不向后续批次回传触发敏感词且不计入 Key 冷却；`compressConversationContext` 与 `ChatContextComponents` 解除上下文已超额时的压缩死锁。
   - 积累 ≥4 段分块且启用 M3 时按 HypaV3 四桶策略组装（置顶伏笔 + 最近连续块入 Zone 1，远期召回块入 Zone 3 按时序重排）。
6. **设置与对话管理界面及回归测试**：
   - `PersonalizationManager`、`SettingsPromptsMemoryTab`、`SettingsPersonalizationTab`、`ChatContextComponents`、`ChatScreen` 新增分类筛选、置顶、软归档一键恢复、写入模式切换、可选 Embedding 配置/建索卡片、近端锚点/M3/敏感隔离/辅助模型压缩开关及剧情分块星标置顶预览卡。
   - 新增 `LongTermMemoryAndResilientCompressionTest.kt`（12 项端到端测试），扩充 `BackupGraphStoreTest.kt`（v37→v38 迁移与备份回归）并适配 `RoleplayModelsTest.kt`（总测试 97 → 98 套件、1,161 → 1,177 项）。

验证：冻结验收 `20261127-012816-661` 脚本 / Gradle 退出 0，510.29 秒；98 套件 / 1,177 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，302.558 秒（5 分 03 秒）；排他复制为本机发布目录 `Echo-v2.9.6.apk`（250 → 251 文件、249 → 250 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.6.apk` 45,720,799 字节，SHA-256 `7f8452d6aa384d9408aa5bd833c7c962ae80816be234ebe6b9aae43b809d4c7c`；`com.aiassistant`、2.9.6/241、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 6 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2`，186 张位图与 2.9.5 一致；DEX 7,701,416 字节（+171,092 字节），字符串 33,403 条（唯一 33,397 条，较 2.9.5 +610 / -119），新增 236 条可读中文均为本版长期记忆/向量/分块/压缩文案与提示，隐私扫描新增命中 0。未连接真机，真机 v37→v38 覆盖升级、真实 Embedding 网关及角色扮演长对话压缩表现待人工验收。

发布核验：版本提交 `5adc5d3d9b08b035aca112f727194725af9bcefa` 与 annotated 标签 `v2.9.6`（对象 `91af0842f36927edec71329d42c580e8fa3ab60c`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.6 Release 为 Latest，唯一附件 `Echo-v2.9.6.apk` 的平台 digest（`sha256:7f8452d6aa384d9408aa5bd833c7c962ae80816be234ebe6b9aae43b809d4c7c`）、独立下载 SHA-256 与大小（45,720,799 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.5 Release 与远端标签；本机 `v2.9.5` 标签（`84bb52311b4a520e9a782eef8f7bb4af1c778f90`，仅本机、未推送）与全部历史 APK 保留（251 文件 / 250 APK）。

## 2026-11-26 · 发布 Echo 2.9.5（提示词前缀缓存改造、4 项隔离/配置修复及 10 项交互与视觉优化）

版本由 2.9.4/239 递增至 2.9.5/240（仅更新 `app/build.gradle.kts`）。将工作区已完成验收的 10 项交互与视觉优化连同本轮提示词前缀缓存改造及 4 项关联修复合并冻结验收、构建并发布。Room v37 / 20 个实体、消息与备份格式不变。

改动：
1. **提示词前缀缓存改造（Anthropic / OpenAI / OpenRouter / 兼容网关）**：
   - 新增 `PromptCacheHelper` 与协议字段（`AnthropicCacheControl`、`AnthropicRequest.system: Any?`、`AnthropicContent.cache_control`、`ChatCompletionRequest.prompt_cache_key / cache_control / session_id`、`PreparedDirectionContext.dynamicTurnContext`）。
   - **Anthropic 三断点滑动缓存**：静态 `system`（BP1）+ 历史锚点（BP2，优先最后一个历史 `assistant`）+ 当前稳定用户输入（BP3，置于动态尾注之前以保证下一轮精确命中）；回复方向规划期启用 BP4 覆盖 `<turn_context>` 使紧随其后的正式回复复用缓存；默认 5 分钟 TTL，支持扩展 1 小时 TTL（附带 `anthropic-beta: extended-cache-ttl-2025-04-11`）。
   - **OpenAI / OpenRouter 安全路由**：统一发送安全 HTTP 头 `X-Session-ID: echo-conv-<id>`；按 Host / Vendor 白名单发送 `prompt_cache_key`（官方 OpenAI 或 OpenRouter + GPT）、`session_id`（OpenRouter）及 `cache_control`（OpenRouter + Claude），避免第三方严格代理报 HTTP 400。
   - **三区前缀稳定性与阶梯滞后截断**：`<session_memory>` 改为按 `createdAt, id` 稳定排序（取消每轮按用户输入关键词重排）；`<session_timeline>` 经 `TimelineMemoryHelper.selectDeterministicTimelineNodesForContext` 采用确定性时序窗口入静态前缀 Zone 1，超预算早期节点在 Zone 3 召回；关键词世界书（`isConstant == false`）、跨会话长期记忆与单轮 `replyDirection` / 规划指令统一后置至当前用户消息末尾 Zone 3；`ContextCompressionPlanner` 预算溢出时按 80% 滞后目标一次性腾出追加跑道；新增会话级 `PromptCacheSnapshot` 命中/未命中归因诊断。
   - `PersonalizationManager` / `SettingsRetryControls` 新增「提示词前缀缓存优化」开关（默认开启）与 Claude 5 分钟 / 1 小时 TTL 切换。
2. **4 项关联隔离与配置缺陷修复**：
   - `RoleplayViewModel` 新建角色扮演/故事会话补写 `tags = "roleplay"` / `"story"`，修复通用助手底设与个性化偏好泄露。
   - `RoleplayRepository.assembleRoleplayContext` 新增 `includeSessionMemories` 并在 `ChatViewModel` 传 `false`，消除角色扮演会话记忆重复注入。
   - `AiRepository.enrichUserMessageWithWebSearch` 透传 `isRoleplay` 至 `EchoToolHub.enrichUserPrompt`，阻止设备工具在角色扮演会话误触发。
   - `SettingsApiConfigDialog` 编辑既有配置保存时保留采样/思考/联网/停止词/Seed 等未在本页修改的参数。
3. **10 项交互与视觉优化（合并同日已验收改动）**：
   - 对话页右侧搜索索引提问与回复（含 `thinkingContent`）、多词 AND 匹配与上下文预览；修复右侧提问列表下方空白；API 编辑页「从 Key 读取模型」移至「默认模型」上方并支持折叠；API 配置页新增独立悬浮下拉选择器 `EchoAnchoredDropdownPopup`、「添加API配置」移至顶部、移除卡片设默认星星图标；首页新增 `BackHandler` 先退出多选/搜索态；创作正文字体默认改为「默认字体（跟随系统）」，新增 4 款开源中文字体（`echo_xiaowei_regular.ttf`、`echo_typewriter_regular.ttf`、`echo_calligraphy_regular.ttf` 为 SIL OFL 1.1，`echo_xihei_regular.ttf` 为 IPA 开源字体）连同既有思源宋体覆盖全部 7 款非系统选项并新增实时缩微排版预览卡 `StoryReadingPreviewCard`；重调 14 款内置纯色背景提高彩色辨识度与可读对比度。

验证：冻结验收 `20261126-225459-447` 脚本 / Gradle 退出 0，582.7 秒；97 套件 / 1,161 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，472.517 秒（7 分 52 秒）；排他复制为本机发布目录 `Echo-v2.9.5.apk`（249 → 250 文件、248 → 249 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.5.apk` 45,655,059 字节，SHA-256 `a5aacfeeaedd6ab064b8baf7eae0ed6431496545efa4cd8f11e3ffba27609dc2`；`com.aiassistant`、2.9.5/240、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（较 2.9.4 新增 4 个内置开源字体文件，0 删除，6 项变化，解压 CRC 全通过）；`resources.arsc` SHA-256 `bc0069723665f44398ac53c85ef7d23ecbe71f5e9198e2d48a101dd040b303a6`（因新增 4 项字体资源更新），186 张位图与 2.9.4 一致；DEX 7,530,324 字节，字符串 32,912 条（唯一 32,906 条，较 2.9.4 +210 / -84），新增 37 条可读中文均为本版缓存开关/提示、预览与版本号，隐私扫描新增命中 0。未连接真机，真实上游网关缓存命中率、5 款中文字体渲染观感、纯色背景及交互手势待人工验收。

发布核验：版本提交 `39d6869465104614f081aed0524dfac4bfc108ef` 与 annotated 标签 `v2.9.5`（对象 `84bb52311b4a520e9a782eef8f7bb4af1c778f90`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.5 Release 为 Latest，唯一附件 `Echo-v2.9.5.apk` 的平台 digest（`sha256:a5aacfeeaedd6ab064b8baf7eae0ed6431496545efa4cd8f11e3ffba27609dc2`）、独立下载 SHA-256 与大小（45,655,059 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.4 Release 与远端标签；本机 `v2.9.4` 标签（`a6e5ffa20bf92fbf5ceaf1f5ae1ca0dce786aa02`，仅本机、未推送）与全部历史 APK 保留（250 文件 / 249 APK）。

## 2026-11-26 · 对话全内容搜索、提问列表底部空白修复、API 配置页/编辑页重构、首页搜索返回、创作字体内置与预览增强及纯色背景调校（未发版）

用户明确提出 10 项需求。源码版本仍为 2.9.4/239，Room v37 / 20 个实体、请求协议、消息及备份格式不变；未递增版本、未构建 APK、未提交或发布。

改动：
1. **对话页搜索覆盖提问与回复全部内容**：
   - `ChatContextComponents` 新增 `buildChatSearchAnchorItems(displayMessages)`，同时索引 `user`（标记「提问」）与 `assistant`（标记「回复」，正文及 `thinkingContent` 均参与匹配）的完整内容并保留列表精确下标；`ChatScreen` 将其接入 `SideAnchorNavigator.searchItems`。
   - `SideAnchorNavigator` 升级 `filterAnchorItems` 支持空格分隔多词 AND 忽略大小写匹配，新增 `buildAnchorSearchPreview` 围绕首个命中词生成上下文摘要；空查询仍展示「提问」导航列表，输入关键词后切换检索提问与回复并展示「提问 / 回复」角色徽章与 2 行命中预览，点击直跳对应消息。
2. **修复对话页右侧提问列表下方大片空白**：
   - 根因：v2.8.38 在 `ExpandedAnchorPanel` 的 `Box` 内为 `AnchorPanelScrollbar` 添加了 `.fillMaxHeight()`，在外层 `heightIn(max = 480.dp)` 约束下会把 `Box` 撑满剩余高度，而 `LazyColumn` 被 `heightIn(max = 360.dp)` 截断，且「收起」项位于列表内，导致列表下方出现明显空白区域。
   - 修复：`ExpandedAnchorPanel` 改为 `Box(Modifier.fillMaxWidth().weight(1f, fill = false))` 包裹无固定 360dp 截断的 `LazyColumn`，`AnchorPanelScrollbar` 移入 `Box(Modifier.matchParentSize())` 不再参与父容器高度撑开；「收起」固定为紧贴列表底部的紧凑页脚；同时补齐 `BackHandler` 与 `imePadding()`。
3. **编辑 API 配置页「从 Key 读取模型」移至「默认模型」上方**：
   - `SettingsApiConfigDialog` 在 `ApiConfigSection.MODELS` 分区内将「从 Key 读取模型」触发栏、结果列表与空态提示置于「默认模型 / 已配置模型」之前，并增加结果折叠开关以兼顾长模型列表浏览，同步保持 `apiConfigSectionIndices` 定位一致。
4. **API 配置页「新对话默认 API」改为独立悬浮下拉列表**：
   - `EchoHaze` 新增 `EchoAnchoredDropdownPopup`（复用 `EchoMenuPositionProvider` 屏幕避让、不透明防斑块面板与主题边框/圆角/动效）；`SettingsScreen`（`ApiConfigTab`）用其替代原页内 `AnimatedVisibility` 展开，展开时独立浮于页面之上，不再将下方配置列表向下推挤。
5. **API 配置页「添加API配置」移至页面最上方**：
   - `SettingsScreen`（`ApiConfigTab`）将「添加API配置」按钮移为列表首个条目（`api_add_top`），位于「新对话默认 API」与「API配置管理」之上。
6. **删除 API 配置卡片上的默认星星图标按钮**：
   - `SettingsScreen`（`ApiConfigCard`）移除 `Icons.Default.StarBorder` 设默认按钮及冗余 `onSetDefault` 参数（顶部「新对话默认 API」图标同步换为 `Icons.Default.Tune`），默认切换统一由顶部独立下拉列表完成，卡片保留「默认」徽章与「编辑 / 删除」操作。
7. **首页搜索对话后按返回先退出搜索页面**：
   - `HomeScreen` 新增纯函数 `resolveHomeBackAction(isSelectionMode, searchQuery)` 与 `BackHandler`：处于多选时先退出多选，处于搜索态（`searchQuery.isNotBlank()`）时先清空 `searchQuery` 并清除输入框焦点，仅在常规首页态放行系统返回退出应用。
8. **创作正文字体默认采用系统字体，并内置 5 款开源中文字体解决中文回退**：
   - `PersonalizationManager` 将 `EchoStoryFont.SYSTEM`（「默认字体」）调整为 `values` 首项、新建配置默认值与未知值回退项。
   - 根因：Android 通用字体族（`Serif` / `Cursive` / `Monospace` / `SansSerif`）在国产 ROM 上普遍缺乏差异化中文覆盖并静默退回系统默认黑体；且 `PRINT_BOOK` 原使用 `FontWeight.Medium`（W500）低于 Android 合成加粗阈值（W600）。
   - 修复：在 `app/src/main/res/font/` 新增 4 款 SIL OFL 1.1 开源中文字体（`echo_xiaowei_regular.ttf` 站酷小薇体、`echo_xihei_regular.ttf` 霞鹜新晰黑、`echo_typewriter_regular.ttf` 霞鹜文楷等宽、`echo_calligraphy_regular.ttf` 龙藏手写体），连同既有 `echo_literary_regular.ttf`（思源宋体）覆盖除「默认字体」外的全部 7 款选项；`StoryReadingComponents` 为 `PRINT_BOOK` / `CLEAR` 使用 `FontWeight.SemiBold`、全量启用 `FontSynthesis.All`、覆盖 `headline*` / `title*` / `body*` / `labelLarge` 并通过 `LocalTextStyle` 提供 `bodyLarge`。
9. **强化创作正文与排版实时预览效果**：
   - `SettingsAppearanceTab` 新增 `StoryReadingPreviewCard`，在外观设置页渲染真实缩微阅读区（当前排版/字体/行距倍率徽章、`split` 分栏故事资料条、随 6 种排版真实切换的用户消息样式及两段完整叙事正文，严格应用 `StoryReadingMetrics` 的行高、首行缩进、两端对齐、段距、消息间距与水平留白）。
10. **重调内置 14 款纯色背景色值**：
   - `BackgroundImageManager.PRESET_SOLID_COLORS` 将 6 款浅色背景由近乎纯白（通道 ≥ 240、饱和度 < 5%）调整为清晰柔和的粉彩色（`#C8E6D2`、`#C9DFF6`、`#DDD2F2`、`#F6D4DE`、`#F4E4BE`、`#C4E6E8`，饱和度 13%–21%、相对深字对比度 > 11:1）；将 6 款深色彩色由发黑近黑调整为清晰可辨的低明度色彩（`#1E4976`、`#205845`、`#583B78`、`#634232`、`#45505B`、`#185763`，相对亮度 `0.063–0.079`、相对白字对比度 > 8:1）；保留 `pure_white` 与 `pure_black`。

涉及文件：`SideAnchorNavigator.kt`、`ChatContextComponents.kt`、`ChatScreen.kt`、`SettingsApiConfigDialog.kt`、`EchoHaze.kt`、`SettingsScreen.kt`、`HomeScreen.kt`、`PersonalizationManager.kt`、`StoryReadingComponents.kt`、`SettingsAppearanceTab.kt`、`BackgroundImageManager.kt`，新增 4 个开源字体资源（`app/src/main/res/font/echo_{xiaowei,xihei,typewriter,calligraphy}_regular.ttf`），同步更新 `UI_THEME_DESIGN_SPEC.md`，测试更新 `ChatNavigationAndFavoritesTest.kt`、`RetryPreferencesTest.kt`、`V1922FeaturesTest.kt`、`UiPolishRegressionTest.kt`（套件 96 不变，总测试 1,147 → 1,151）。

验证：首轮定向测试（118 项）发现 3 处细节并完成修正（首页搜索返回判定统一为 `searchQuery.isNotBlank()`、`夜森林` 微调至 `#205845`、右侧列表布局测试改为直接断言列表底边与「收起」顶边间隔 ≤ 16dp）后复跑全部通过；源码冻结后执行全量冻结验收 `20261126-210047-387`（`pwsh -File scripts/verify.ps1`），脚本 / Gradle 退出 0，耗时 617.835 秒；96 套件 / 1,151 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning（零新增警告）；输入哈希一致；`git diff --check` 退出 0。未连接真机，5 款中文字体真机渲染质感、纯色背景在 OLED 屏幕上的实际观感、API 浮层下拉交互、提问列表高度收紧与首页返回手势待人工验收。

## 2026-11-26 · 发布 Echo 2.9.4（创作阅读页与字体扩展、UI/主题规范建档、API 配置界面及拖拽动画优化）

版本由 2.9.3/238 递增至 2.9.4/239（仅更新 `app/build.gradle.kts`）。将本轮完成的阅读页/字体扩展、`UI_THEME_DESIGN_SPEC.md` 建档与 API 配置界面/拖拽排序优化合并验收并构建发布。Room v37 / 20 个实体、请求协议、消息及备份格式不变。

改动：
1. **创作阅读页与创作正文字体扩展**：
   - `PersonalizationManager`：`EchoStoryReadingStyle` 由 3 项扩充至 6 项（保留 `IMMERSIVE`/`PLAIN`/`SPLIT`，新增 `BOOK` 书页典籍、`COMPACT` 紧凑速览、`SCRIPT` 剧本分镜）；`EchoStoryFont` 由 3 项扩充至 8 项（保留 `LITERARY`/`CLEAR`/`TYPEWRITER`，新增 `SYSTEM` 跟随系统、`SYSTEM_SERIF` 经典宋体、`PRINT_BOOK` 精印书宋、`ELEGANT_LIGHT` 轻盈细黑、`CALLIGRAPHY` 随笔手写）；未知值安全回退默认值。
   - `StoryReadingComponents` / `MarkdownText` / `ChatScreen` / `ChatMessageComponents` / `SettingsAppearanceTab`：新增 `storyReadingMetricsFor`、`readingFontSpec` 与 `LocalEchoStoryReadingStyle`，覆盖行高倍率、段间距、消息列表间距、首行缩进/两端对齐、用户消息无框样式（细引线/书签双竖线/剧本分镜横线）与字体字重/字距调节；外观设置「创作阅读页」与「创作正文字体」区块补齐全部选项、当前说明及实时排版预览卡。
2. **UI 与主题设计流程及规范文档**：
   - 新建 `UI_THEME_DESIGN_SPEC.md`：依据仓库实际源码整理设计令牌（`EchoTokens` / `EchoMotion`）、13 组 WCAG AA ≥ 4.5:1 双模式对比度红线、11 维主题架构与 15 套主题矩阵、共享组件与拖拽规范、5 阶段变更 SOP 及强制自动更新机制；同步在工作区 `AGENTS.md` §5、`WORKFLOW_GUIDELINES.md` 与 `PROJECT.md` 登记指向与同步检查项。
3. **API 配置列表、编辑页排版与拖拽排序修复**：
   - `SettingsScreen`（`ApiConfigTab` / `ApiConfigCard`）：删除配置卡片中的 `OPENAI` 等协议字样；将「新对话默认 API」改为默认收起的列表选择器（点击展开所有已配置 API，选择未启用配置时弹出 `EchoConfirmDialog` 提示「设为默认并启用」；卡片星标设默认复用同一判定 `resolveDefaultApiSelectionAction`）。
   - `SmoothReorderState` / `ChatMessageComponents`：修复拖拽期间非选中卡片联动放大/投影（新增按 key 判定 `getItemLift(key)`）、修复松手时非拖拽让位项双倍跳动回弹、修正不等高卡片的 `reorderSlotOffset` / `slotTravelDistance` / `onAnimateSwap` 公式、并行播放落座与抬升回落动画、手柄按住即消费防父滚动抢占并补偿缩放位移；排队消息补齐 `key(msg.id)`。
   - `SettingsApiConfigDialog` / `SettingsApiKeyRotation`：重构编辑页顶部常驻四分区快跳栏（`连接` / `密钥` / `模型` / `其他`）及滚动高亮联动（`apiConfigSectionIndices` / `resolveActiveApiConfigSection`）；引入稳定 `EditableApiKeyItem` 与基于 `item.id` 的显隐集合；Key 列表改独立 10dp 间距容器，去除标签 `(停用)` 字样、上下移动箭头改为左右横排；默认模型与已配置模型合并前置，拉取模型置后；模型对话头像与多 Key 轮询策略（新增 `embeddedInCard` 模式消除双层边框）统一归入底部「其他」分区。

涉及文件：`PersonalizationManager.kt`、`StoryReadingComponents.kt`、`MarkdownText.kt`、`ChatScreen.kt`、`ChatMessageComponents.kt`、`SettingsAppearanceTab.kt`、`SettingsScreen.kt`、`SmoothReorderState.kt`、`SettingsApiConfigDialog.kt`、`SettingsApiKeyRotation.kt`、`app/build.gradle.kts`，新增 `UI_THEME_DESIGN_SPEC.md`，测试更新 `SmoothReorderTest.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`（套件 96 不变，总测试 1,139 → 1,147）。

验证：冻结验收 `20261126-164421-224` 脚本 / Gradle 退出 0，1981.789 秒；96 套件 / 1,147 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，1989.602 秒；排他复制为本机发布目录 `Echo-v2.9.4.apk`（248 → 249 文件、247 → 248 APK，全部历史包保留）。

APK 元数据与审计：`Echo-v2.9.4.apk` 25,705,611 字节，SHA-256 `1ffa00342690f95e49b726d5883c75b5e8a0ee1b2a49c98ef81ee760c81657a8`；`com.aiassistant`、2.9.4/239、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目且条目名集合与 2.9.3 一致，仅 5 项变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc`（`d78af33ccd39de600f7eaf69ce830f27c2de8e84189af3682c2e4d46a7325a7e`）与 181 张位图均与 2.9.3 一致；DEX 7,491,580 字节，字符串 32,786 条（唯一 32,780 条，较 2.9.3 +150 / -68），新增可读中文 51 条均为本版阅读排版/字体文案、API 配置界面交互与版本号，隐私扫描新增命中 0。未连接真机，新增阅读排版/字体视觉、API 配置交互及 Key 拖拽手感待人工验收。

发布核验：版本提交 `6a3d06108a7f1d217a999da132fb4cffaed5f95a` 与 annotated 标签 `v2.9.4`（对象 `a6e5ffa20bf92fbf5ceaf1f5ae1ca0dce786aa02`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.4 Release 为 Latest，唯一附件 `Echo-v2.9.4.apk` 的平台 digest（`sha256:1ffa00342690f95e49b726d5883c75b5e8a0ee1b2a49c98ef81ee760c81657a8`）、独立下载 SHA-256 与大小（25,705,611 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.3 Release 与远端标签；本机 `v2.9.3` 标签（`da3cde140a46cbccf19bf0ce567731c11624b290`，仅本机、未推送）与全部历史 APK 保留（249 文件 / 248 APK）。

## 2026-11-25 · 发布 Echo 2.9.3（全量 15 套主题细节工艺升级与全局 UI 形态一致性）

版本由 2.9.2/237 递增至 2.9.3/238（仅更新 `app/build.gradle.kts`）。本次按用户要求将昨日晴空/索引优化、全量 15 套主题非换色结构升级与全局 UI 几何一致性完善合并发布；同时纳入工作区清理的 5 个早期冗余根目录资源/旧脚本删除记录（`APPlogo.png`、`build_apk.bat`、`build_apk.sh`、`logo.jpg`、`logo.png`）。Room v37 / 20 个实体、请求协议、消息及备份格式不变。

改动：
1. **全部 15 套主题风格化骨架、底纹与字体排版**：
   - `EchoThemeStyle` 新增 `DeckleEdge` 底纹、`HorizonFade`/`VersePause`/`RadarPulse`/`CeramicWave`/`GiltDoubleRule` 分隔线、`AiryHorizon`/`NauticalHeading`/`CatalogHeading`/`VerseHeading`/`FolioChapter`/`TelemetryHud`/`CeladonSeal`/`LacquerPlaque` Markdown 标题样式及 `SwissStamp`/`Colophon`/`VerseNote`/`GeometricTag`/`SealMark`/`PlaqueStamp`/`PressDateline` 元数据样式；全部 14 套非默认主题具备互异的 `(frameOrnament, headerStyle)` 组合。
   - `EchoPaperTexture` 新增确定性 `NauticalVellum` 纹理并将 `paperBrushCache` 扩至 24；细化 `IndexCatalogue`、`Folio` 双栏红批注、`SonarGrid` 雷达同心环、`BlueprintDraft` 双轴标尺、`NewsRegister` 三栏线、`FilmScanline` 画幅线、`LacquerFrame` 回纹折角、`NauticalChart` 双环八向罗盘、`SwissGrid` 模块准星、`LetterColumns` 天地眉线、`BauhausGeometry` 三原色圆环与 `DeckleEdge` 毛边折影，以及 10 种卡片/气泡框体工艺。
   - `Theme.kt` 将 `SCREENING` 浅色改造为银盐胶片印样灰 + 影院绒红 + 琥珀金（匹配冷银盐颗粒 `0x505660`），`MONO` 浅色拉开背景与卡片灰阶；`Type.kt` 补齐 `NIGHT_VOYAGE`、`MONO`、`BAUHAUS` 及纸本小字字距；`EchoThemeChrome.kt` 提供主题化 `EchoThemedDivider`、`EchoThemedWordmark` 与 13 种消息时钟格式化。
2. **全局 UI 形态一致性与微控件联动（未改动输入框输入逻辑）**：
   - `EchoHaze.kt` 新增 `EchoGlassInputShape`/`EchoGlassSubPanelShape`/`EchoGlassCompactPanelShape`/`EchoGlassIconButtonShape` 及 `ornamentCornerRadiusFor`，`echoThemeHardShadow` 改为按控件真实 `Shape` 轮廓投影。
   - 统一 `EchoGlassCard`、`EchoControls`、`EchoBadge`、`EchoSwitch`、`EchoPillSlider`、`EchoSectionHeader`、`EchoAppShell`、`SideAnchorNavigator`、`SyntaxHighlighter`、`MarkdownTableBlock`、`MarkdownText`、首页卡片与指标卡、设置页/历史页/统计页顶栏与二级面板、对话页顶栏/横幅/审阅卡片/弹窗/消息气泡/附件与空白占位图框的形态与描边规范，去除硬编码 `SansSerif` 与圆角；`SettingsAppearanceTab` 预设列表色块同步展示切角/方角/圆角/硬阴影缩略态。
   - `ChatInputComponents` 新增 `InputResizeHandleStyle` 与 `inputResizeHandleStyleFor`，右上角拖拽手柄随主题外框切换圆弧、圆角折线、直角或切角折线；`EchoNativeTextField.kt` 及输入/焦点/IME/手势逻辑保持零改动。

涉及文件：`EchoThemeStyle.kt`、`EchoThemeChrome.kt`、`EchoPaperTexture.kt`、`Theme.kt`、`Type.kt`、`EchoHaze.kt`、`EchoGlassCard.kt`、`EchoControls.kt`、`EchoBadge.kt`、`EchoSwitch.kt`、`EchoPillSlider.kt`、`EchoSectionHeader.kt`、`EchoAppShell.kt`、`SideAnchorNavigator.kt`、`MarkdownText.kt`、`SyntaxHighlighter.kt`、`MarkdownTableBlock.kt`、`HomeScreen.kt`、`HomePresentationComponents.kt`、`HistoryScreen.kt`、`StatsScreen.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`、`SettingsFavoritesTab.kt`、`SettingsWebSearchTab.kt`、`SettingsApiConfigDialog.kt`、`ChatScreen.kt`、`ChatPendingReviewPanels.kt`、`ChatContextComponents.kt`、`ChatInputComponents.kt`、`ChatMessageComponents.kt`、`app/build.gradle.kts`，测试 `RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`。

验证：冻结验收 `20261125-163209-030` 脚本 / Gradle 退出 0，639.65 秒；96 套件 / 1,139 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，270.427 秒（4 分 30 秒）；排他复制为本机发布目录 `Echo-v2.9.3.apk`（247 → 248 文件、246 → 247 APK，历史包保留）。

APK 元数据与审计：`Echo-v2.9.3.apk` 25,689,227 字节，SHA-256 `6f8ca93b3229259d06ab9918d6ee4a1b7e88a3d2a01b79735e197b61bb248e3c`；`com.aiassistant`、2.9.3/238、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目且条目名集合与 2.9.2 一致，5 项变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 与 186 张位图均与 2.9.2 一致；DEX 7,472,496 字节，字符串 32,698 条（+189 / -51），新增可读中文 18 条均为本版外观文案、刊头标识与版本号，隐私扫描新增命中 0。未连接真机，全 15 套主题在真机浅深模式及输入手柄视觉联动待人工验收。

发布核验：版本提交 `f954ff572b86135983a2d6629d9400ff794f3824` 与 annotated 标签 `v2.9.3`（对象 `da3cde140a46cbccf19bf0ce567731c11624b290`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.3 Release 为 Latest，唯一附件 `Echo-v2.9.3.apk` 的平台 digest（`sha256:6f8ca93b3229259d06ab9918d6ee4a1b7e88a3d2a01b79735e197b61bb248e3c`）、独立下载 SHA-256 与大小（25,689,227 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.9.2 Release 与标签；本机 `v2.9.2` 标签已按 `47b081deb8aeef2a65e5b32e2a123ccf75d2e8db` 重新创建（`cfe3c7b67618713168867840a1c86423cf66a4d3`，仅本机、未推送），全部历史 APK 保留（248 文件 / 247 APK）。

## 2026-11-24 · 晴空 / 索引主题细节优化（未发版）

用户要求优化「晴空」「索引」两套主题，使其不再只是换色。源码仍为 2.9.2/237，Room v37 / 20 个实体、请求协议、消息与备份格式不变；未递增版本、未构建 APK、未提交或发布。

改动：
1. **晴空**：保留既有浅深蓝白色板，新增 `SkyMist` 轻薄纹理、`SkyCurrents` 页面气流曲线、`SkyHorizon` 地平线细线与光点；面板 / 控件 / 弹窗改为 24 / 16 / 28dp 宽圆角，用户气泡使用独立 22dp 方向圆角；标题改用较轻字重与舒展字距，正文行高调整为 27 / 23 / 18sp，Markdown 普通段落左对齐、无缩进并增加上下留白。
2. **索引**：保留既有纸色与赭红色板，新增 `IndexStock` 横向卡纸纹、`IndexCatalogue` 页缘目录签、`IndexTab` 卡片挂签与编码细线；面板 / 控件 / 弹窗改为 6 / 4 / 8dp 小圆角并启用清晰描边，用户气泡使用 6 / 4dp 卡片圆角；标题使用衬线字体、标签使用等宽字体，正文行高调整为 25 / 22 / 18sp，Markdown 普通段落两端对齐、无缩进并采用紧凑段距。
3. 两套材质与工艺经 `EchoGlassCard`、`EchoHaze`、共享弹窗 / 菜单、聊天气泡及 Markdown 现有令牌链路生效；外观设置说明同步更新，不改交互与持久化键。

涉及文件：`EchoThemeStyle.kt`、`Type.kt`、`EchoPaperTexture.kt`、`ChatMessageComponents.kt`、`MarkdownText.kt`、`SettingsAppearanceTab.kt`；测试更新 `UiPolishRegressionTest.kt` 与 `RetryPreferencesTest.kt`，新增一套主题令牌 / 字体 / 段落 / 纹理回归，并将五种材质的浅深确定性、透明度与像素差异纳入真实 Native Graphics 检查。

验证：定向测试首轮 90 项中发现 `SkyMist` 透明色阶不足，增强细微颗粒层次后复跑 90 项全部通过；冻结验收 `20261124-215442-195` 脚本 / Gradle 退出 0，522.44 秒；96 套件 / 1,135 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。未连接真机，两套主题的曲线 / 挂签密度、纹理强弱、字体与气泡观感待人工视觉验收。

## 2026-11-24 · 发布 Echo 2.9.2（时间线与设定独立勾选 / 依据变更确认 + 晨刊 / 放映室两套新主题）

版本由 2.9.1/236 递增至 2.9.2/237（仅更新 `app/build.gradle.kts`）。按用户明确要求，本次安装包包含此前工作区未提交的时间线 / 记忆提取改动，并与两套新主题一起验收、提交与发布。Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式均不变。

改动：
1. **时间线原依据变更二次确认与独立勾选（沿用 2026-11-23 工作区改动）**：
   - `AiRepository` 新增 `TimelineBasisChangedException`，原时间线依据变更时只弹二次确认，用户确认后按“原节点存在则覆盖、已删除 / 重建则新增”强行应用；设定提取与应用校验保持严格拦截，不受影响。
   - 单轮审阅面板与全量 / 断点梳理工作台均支持「推进时空」「时间线事件」「提取设定」各自独立勾选、局部全选 / 全不选与动态禁用；`TimelineEventItem.isSelected` 默认选中，旧时间线草稿兼容反序列化。
2. **「晨刊」「放映室」两套细节主题**：
   - `PersonalizationManager`（`EchoAppearancePreset`）新增 `EDITION`（晨刊）、`SCREENING`（放映室）两个可持久化预设，外观设置新增两项预设、说明与三色色板。
   - `Theme.kt` 提供两套完整浅深双模式配色（正文、操作、容器与辅助文字对比度均 ≥ 4.5:1）；`Type.kt` 配置晨刊衬线正文 / 等宽小字标签与放映室粗体标头 / 等宽时间码；`EchoThemeStyle` 新增 2dp 直角纸片（晨刊）与 8dp 硬质面板（放映室）两套形状与工艺令牌。
   - `EchoPaperTexture` 新增 `Newsprint` 新闻纸纤维、`ProjectorGrain` 胶片颗粒两种材质，`NewsRegister` 印刷对准标、`FilmScanline` 胶片扫描线与片边刻度两种页面纹样，以及 `CropMarks` 裁切角标 + 朱红索引竖线、`ReelPerforation` 齿孔描边 + 场记板斜纹 + 银幕左线两种边框工艺；`MarkdownText` 为晨刊增加 1.6em 首行缩进，放映室保持无缩进左对齐。
   - `ChatMessageComponents` 为用户气泡接入两套独立形状；`EchoGlassCard`、`EchoHaze`、弹窗与共享控件继续统一消费主题令牌。

涉及文件：`PersonalizationManager.kt`、`Theme.kt`、`Type.kt`、`EchoThemeStyle.kt`、`EchoPaperTexture.kt`、`MarkdownText.kt`、`ChatMessageComponents.kt`、`SettingsAppearanceTab.kt`、`app/build.gradle.kts`，以及此前的 `AiRepository.kt`、`ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatScreenModels.kt`、`ChatStoryDialogs.kt`、`ChatViewModel.kt`、`TimelineReconcileDialog.kt`、`TimelineDraftManager.kt`、`TimelineMemoryHelper.kt`；测试更新 `RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`（新增两项主题断言，套件总数 96、测试 1,133 → 1,134）。

验证：冻结验收 `20261124-011632-331` 脚本 / Gradle 退出 0，394.532 秒；96 套件 / 1,134 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 34 秒（274 秒）；排他复制为本机发布目录 `Echo-v2.9.2.apk`（246 → 247 文件、245 → 246 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.2.apk` 25,672,843 字节，SHA-256 `dabfd21816956c6c13a17cdfdbaaebd05d2904b9cc450635a7abdd136e6590dd`；`com.aiassistant`、2.9.2/237、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目且条目名集合、`resources.arsc` 哈希与 186 张位图均与 2.9.1 一致，解压校验通过；DEX 7,413,312 字节，字符串 32,566 条（+82 / -22），新增可读中文均为本版主题、时间线与设定勾选提示，隐私扫描新增命中 0。未连接真机，两套主题视觉、时间线二次确认与勾选交互待人工验收。

发布核验：版本提交 `47b081deb8aeef2a65e5b32e2a123ccf75d2e8db` 与 annotated 标签 `v2.9.2`（对象 `85e40a53980505d087621e2e72d095e353c45e67`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.2 Release 为 Latest，唯一附件 `Echo-v2.9.2.apk` 的平台 digest（`sha256:dabfd21816956c6c13a17cdfdbaaebd05d2904b9cc450635a7abdd136e6590dd`）、独立下载 SHA-256 与大小（25,672,843 字节）均与本机一致，正文与 `release-notes/latest.md` 同步。按仅保留最新版策略已删除远端旧 v2.9.1 Release 与标签；本机 v2.9.1 标签此前缺失，已按发布提交 `8869488` 在本机重新创建（仅本机、未推送），全部历史 APK 保留。

## 2026-11-23 · 时间线原依据变更二次提醒应用与时空/事件独立勾选（未发版）

用户反馈提取时间线经常出现“原事实已改变无法应用”，要求：① 原事实依据改变时只弹二次提醒、确认后仍可应用，且设定提取/应用校验不受影响；② 时间线与设定一样支持各自独立选择应用（涵盖单轮审阅面板与全量/断点梳理工作台）。源码版本仍为 `2.9.1/236`（未递增版本、未构建 APK、未提交发布）。

改动：
1. **时间线原依据变更二次提醒 + 强行应用（1.A）与设定严格校验隔离（2.A）**：
   - `AiRepository` 新增 `TimelineBasisChangedException`（携带当前库内节点内容/时间/类别及是否已删除/重建），`AutoTimelineUpdateResult` 新增 `previousEventTimeTag`、`applyStoryTime`、`applyNewEvent`，并在 `evaluateAndAutoUpdateTimeline` 记录提取基准 `previousEventTimeTag`。
   - `applyAutoTimelineProposal(..., forceApplyChangedTimeline: Boolean = false)` 保留 `previousEventTimeTag` 基准（用户编辑弹窗内 `timeTag` 不再误判自身依据变更）与 `alreadyApplied` 幂等跳过；发生原依据变更且 `forceApplyChangedTimeline = false` 时抛出 `TimelineBasisChangedException`；用户二次确认强行应用（`true`）时，原节点仍存在则以提案最新 `timeTag` / `content` / `category` 覆盖，原节点已删除或重建则按新节点新增落库。
   - `ChatScreenModels` 新增 `PendingTimelineBasisConflict`；`ChatViewModel` 新增 `pendingTimelineBasisConflict` 状态及 `confirmPendingTimelineBasisConflict` / `dismissPendingTimelineBasisConflict`（放弃或重提取时自动清理）；`ChatPendingReviewPanels` 新增 `TimelineBasisChangedConfirmDialog` 展示库内当前节点与将覆盖/新增内容对照及「仍要应用 / 取消」操作，由 `ChatScreen` 承接弹窗。
   - `processSavedMessageMemory`、`saveConfirmedMemory`、`applyConfirmedSessionSettings` 与 `EditableSettingProposalDialog` 的设定依据校验保持原样严格拦截，不受时间线分支放宽影响。
2. **时间线独立勾选（单轮审阅面板 + 全量/断点工作台）**：
   - 单轮审阅（`PendingTimelineReview`）：预览态与编辑态均为“推进时空”（`applyStoryTime`）与“时间线事件”（`applyNewEvent`）提供独立可勾选卡片，并与既有 `atemporalSettings` 条目各自独立勾选；全不选时禁用「确认应用 / 应用」；`applyAutoTimelineProposal` 仅按勾选项落库，不阻断同轮已勾选设定应用。
   - 全量/断点工作台（`TimelineReconcileDialog` / `ChatStoryDialogs` / `TimelineMemoryHelper` / `TimelineDraftManager` / `ChatViewModel.applyReconciledTimeline` / `ChatScreen`）：`TimelineEventItem` 新增 `isSelected: Boolean = true`，`TimelineDraftManager` 为旧草稿补齐默认选中的向后兼容反序列化；工作台新增“当前故事停留在”（`applyStoryTime`）复选框与“时间轴发展脉络”逐条复选框及「全选 / 全不选」按钮；新增 `onApplySelection` 回调与按勾选组合动态显示的主按钮文案（全不选禁用）；取消勾选事件不会清空数据库已有时间线节点。

涉及文件：`AiRepository.kt`、`ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatScreenModels.kt`、`ChatStoryDialogs.kt`、`ChatViewModel.kt`、`TimelineReconcileDialog.kt`、`TimelineDraftManager.kt`、`TimelineMemoryHelper.kt` 及回归测试 `MemoryExtractionRepositoryTest.kt`、`UiPolishRegressionTest.kt`（另将 `renderInteractiveCompose` 切换为按用例隔离的 `Recomposer` + `BroadcastFrameClock` 与退出排空清理，解决跨用例 Compose 停滞）。Room v37 / 20 个实体、请求协议、消息与备份格式不变（旧时间线草稿 JSON 缺省 `isSelected` 默认视为选中）。

验证：冻结验收 `20261123-173922-054` 脚本 / Gradle 退出 0，273.787 秒；96 套件 / 1,133 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0，`app/src` 差异隐私扫描命中 0。未连接真机，二次确认弹窗交互及两处审阅界面真机勾选表现待人工验收。

## 2026-11-22 · 发布 Echo 2.9.1（120s 慢响应修复、审阅排版与顶部应用提示及青瓷/蓝图/漆匣主题）

版本由 2.8.49/235 按用户要求更新至 2.9.1/236（仅更新 `app/build.gradle.kts`）；本次发版汇总 `b531e30` 三项变更：
1. 修复 120s 慢响应提示被误判为 `Reconnecting` 并重置等待计时后在约 150s 误显“连接重试中”的问题；首字/思考到达或真实重试状态更新时自动取消 `slowTimeoutJob`。
2. 保持 `ChatPendingReviewPanels` 外框位置与尺寸上限（440dp、锚定输入框上方）不变，重构内部推进时空、时间线事件与提取设定单卡聚合排版；全部四条时间线/设定应用路径的成功与失败提示统一迁至聊天页顶部横幅（未关闭弹窗内同步在顶部展示失败条）。
3. 新增「青瓷」「蓝图」「漆匣」三套细节工艺主题（各自独立材质底纹、边框工艺、气泡边饰与排版体系，浅深双模式全部文本对比度 ≥ 4.5:1）。

Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式均不变。

验证与构建：版本更新后源码冻结，执行冻结验收 `20261122-223752-258`，脚本 / Gradle 退出 0，774.462 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 22 秒（323.076 秒）；排他复制至本机发布目录 `Echo-v2.9.1.apk`（复制非移动，245 → 246 文件、244 → 245 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.9.1.apk` 25,656,459 字节，SHA-256 `be4c300dcd1839ddeae2a90a37bd162d45a67b675b741344fc42043585dc566b`；`com.aiassistant`、2.9.1/236、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.49 一致，仅 5 项变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 字符串 32,500 条（+74 / -25），新增可读中文 17 条均为本版功能与主题提示，隐私扫描新增命中 0。未连接真机，长等待表现、审阅卡片排版、顶部应用横幅及三套新主题视觉待人工验收。

发布核验：版本提交 `88694880fbb56e9057153e4c8fef4b7c6b2925e3` 与 annotated 标签 `v2.9.1`（对象 `c2d5f639af2f7786d89e4b16651c5507797ecd40`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.9.1 Release 为 Latest，唯一附件 `Echo-v2.9.1.apk` 的平台 digest（`sha256:be4c300dcd1839ddeae2a90a37bd162d45a67b675b741344fc42043585dc566b`）、独立下载 SHA-256 与大小（25,656,459 字节）均与本机一致，正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.49 Release 与远端标签；本机 `v2.8.49` 标签（`48086858f217404e64f5b29d152e41b7387a5dc8`）与全部历史 APK 保留未改。隐私核查：暂存区 8 个文件全量与新增行扫描本机路径、用户名、手机号、私网地址、设备标识与真实密钥命中 0（历史文档中仅含既有 `android@android.com` 调试证书常量说明）；提交作者为 `Echo Maintenance <echo-maintenance@users.noreply.github.com>`。

## 2026-11-22 · 120s 慢响应误显重试修复、审阅面板内部排版与顶部应用提示及三套新主题（未发版）

用户提出三项需求：① 连接超时设为 300s 时，在等待 120s–300s 之间误弹出“连接重试中”，需要修复；② 优化提取时间线和设定成功展示窗口的内部信息排版，窗口位置与大小不变，并将应用设定成功与失败弹窗改为在页面上方显示；③ 新增三套注重细节刻画（不止换色）的不同风格主题，并按实际页面给出预览。

改动：
1. **120s 慢响应提示误显为“连接重试中”修复**：
   - `GenerationUiStateRules` 新增 `SLOW_RESPONSE_NOTICE_PREFIX`、`isSlowResponseNotice` 与 `connectTimerKey`：`derive` 在等待首字期命中慢响应提示时保持 `GenerationUiState.Connecting`（不再归类为 `Reconnecting`），隐藏思考气泡时仍保留该提示文案。
   - `ChatMessageComponents` 连接等待计时器改为按 `connectTimerKey(reconnectStatus)` 重置，120s 慢响应提示出现时继续平滑递增秒数（不再归零重算并于 150s 误显“连接重试中，已等待 30s…”）；仅真实触发重连/切换 Key 时才进入 `Reconnecting` 并按重试尝试重新计时。
   - `ChatViewModel` 的 `slowTimeoutJob` 增加首字/思考为空守卫，并在收到首个内容/思考 token 或真实状态更新时立即取消并清理残留慢响应提示。
2. **审阅面板内部排版优化 + 应用设定成功/失败横幅迁至页面上方**：
   - `ChatPendingReviewPanels` 严格保持 `ChatReviewInputLayout`（上限 440dp、锚定输入框上方）与 `PendingReviewCard` 外框位置、尺寸及按钮栏不变，仅重构内部信息排版：推进时空采用紧凑徽章条；时间线事件独立轻卡片并拆分为操作/时间/带色点分类胶囊、`UPDATE` 原记录左竖线对照块与清晰正文；提取设定新增分节与选中计数，每条设定自成可点击轻卡片并将 `原设定`/`依据`/`说明` 收拢于同卡细分隔线之下，消除多条设定说明错位。`PendingMemoryReview` 与 `ChatContextComponents.SessionSettingChangeDetails` 同步采用统一徽章与分层结构。
   - `ChatScreenModels` 新增 `SettingApplyNoticeTone` / `SettingApplyNotice`；`ChatViewModel` 与 `ChatScreen` 将 `timelineUpdateNotice` 从底部 `bottomBar` 完整迁至页面顶部浮层 `Column`（紧邻顶栏，复用 `TransientChatBanner` 动效），统一承接 `applyTimelineProposal`、`acceptPendingMemory`、`applyReconciledTimeline` 与 `applyProposedSetting`（替代原底部 `Toast`）的成功（绿）/ 失败（红）/ 信息提示，故事模式下点「查看」直达故事管理弹窗；同时为 `TimelineReconcileDialog` 与 `EditableSettingProposalDialog` 补充弹窗顶部内嵌失败条，避免弹窗未关闭时遮挡失败原因。
3. **三套细节工艺主题（青瓷 / 蓝图 / 漆匣）**：
   - `PersonalizationManager`（`EchoAppearancePreset`）新增 `CELADON`（青瓷）、`BLUEPRINT`（蓝图）、`LACQUER`（漆匣）三个可持久化预设；`SettingsAppearanceTab` 接入三项预设及色板与工艺说明。
   - `EchoThemeStyle` 扩展 `EchoSurfacePattern`（`CeladonCrackle`、`BlueprintDraft`、`LacquerFrame`）、`EchoFrameOrnament`（`CeramicRim`、`BlueprintBrackets`、`LacquerDoubleFrame`）与 `accentUserBubble`。
   - `EchoPaperTexture` 扩展 `EchoPaperMaterial`（`Celadon` 瓷釉微矿粒、`Lacquer` 丝缎横刷漆纹），实现宋瓷冰裂开片网纹、工程制图 16/80dp 坐标网格+十字准星+左缘精密标尺刻度、大漆左右双线描金页框，以及不拦截触控的 `Modifier.echoThemeFrameOrnament`（青瓷顶缘釉光双唇边 / 蓝图四角 L 形注册角标与气泡左索引条 / 漆匣内缩描金双框、四角金点与气泡右印章竖边）。
   - `Theme.kt` 提供三套主题完整的浅深双模式 `ColorScheme`（全对文本对比度均 ≥ 4.5:1）；`Type.kt` 与 `MarkdownText.kt` 分别配置衬线标题×舒朗行高（青瓷）、等宽标头×利落正文（蓝图）、全链路衬线×`1.2em` 典籍缩进（漆匣）；`EchoGlassCard`、`EchoHaze`、`ChatMessageComponents` 全共享容器与用户气泡统一消费工艺令牌。

涉及文件：`GenerationUiState.kt`、`ChatMessageComponents.kt`、`ChatViewModel.kt`、`ChatPendingReviewPanels.kt`、`ChatContextComponents.kt`、`ChatScreenModels.kt`、`ChatScreen.kt`、`ChatStoryDialogs.kt`、`EditableSettingProposalDialog.kt`、`TimelineReconcileDialog.kt`、`PersonalizationManager.kt`、`EchoThemeStyle.kt`、`EchoPaperTexture.kt`、`Theme.kt`、`Type.kt`、`MarkdownText.kt`、`EchoGlassCard.kt`、`EchoHaze.kt`、`SettingsAppearanceTab.kt` 及领域测试 `ChatEnhancementsTest.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`；Room v37 / 20 个实体、请求协议、消息格式与备份格式不变。

验证：冻结验收 `20261122-221737-118` 脚本 / Gradle 退出 0，598.201 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning（新增 1 条 `UseKtx` 风格提示）；输入哈希一致；`git diff --check` 退出 0。本轮未递增版本、未构建 APK；真实设备 120s+ 长等待、审阅面板实际渲染、顶部提示及三套主题真机视觉待人工验收。

## 2026-11-21 · 发布 Echo 2.8.49（时间线/设定提取自动重试与重新提取按键 + API 拖拽跳变修复）

版本由 2.8.48/234 递增至 2.8.49/235（仅更新 `app/build.gradle.kts`）；本次发版汇总 `v2.8.48` 之后的两笔源码更新：
1. `c057257`：API 配置拖拽中选中项跳变修复（拖拽期间仅视觉位移、松手 move 一次、全程按稳定 key 识别、目标判定计入列表项间距、清理旧动画 Job 并在拖拽期忽略数据库回流，覆盖 API 配置 / API Key / 模型列表 / 排队消息四处手柄）。
2. `ea4e71d`：时间线与设定总结自动重试（最多 3 次尝试：1 次首试 + 2 次带纠错提示自动重试，合法无新内容不重试，修复可选字段 `JsonNull` 误判，取消与硬性客户端错误不重试、不叠加 `RetryPolicy`）及三类审阅/失败弹窗（`ChatPendingReviewPanels` 含全屏模式、`TimelineReconcileDialog`、`EditableSettingProposalDialog`）统一新增 `Icons.Default.Refresh`（`重新提取`）图标按键。

Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式均不变。

验证与构建：版本递增后源码冻结，执行冻结验收 `20261121-181145-031`，脚本 / Gradle 退出 0，754.762 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 24 秒（324.811 秒）；排他复制至本机发布目录 `Echo-v2.8.49.apk`（复制非移动，244 → 245 文件、243 → 244 APK，历史包全部保留）。

APK 元数据与审计：`Echo-v2.8.49.apk` 25,640,079 字节，SHA-256 `a4fac731f28ba50bdc859febe6f94aa2bb4f10d40931f642ca9621de501bbd53`；`com.aiassistant`、2.8.49/235、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.48 一致，仅 5 项变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 字符串 32,451 条（+191 / -71），新增可读中文均为本版重试纠错与重新提取提示，隐私扫描新增命中 0。未连接真机，时间线/设定自动重试、三类弹窗重新提取交互及四处拖拽手柄手感待人工验收。

发布核验：版本提交 `05414531898b5f97ec572a50f4368721307db998` 与 annotated 标签 `v2.8.49`（对象 `48086858f217404e64f5b29d152e41b7387a5dc8`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.8.49 Release 为 Latest，唯一附件 `Echo-v2.8.49.apk` 的平台 digest（`sha256:a4fac731f28ba50bdc859febe6f94aa2bb4f10d40931f642ca9621de501bbd53`）、独立下载 SHA-256 与大小（25,640,079 字节）均与本机一致，正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.48 Release 与远端标签；本机 `v2.8.48` 标签（`78d5c2c9e1a5966712832a1603c1e4d87a380cd9`）与全部历史 APK 保留未改。隐私核查：暂存区 8 个文件全量与新增行扫描本机路径、用户名、手机号、私网地址、设备标识与真实密钥命中 0（历史文档中仅含既有 `android@android.com` 调试证书常量说明）；提交作者为 `Echo Maintenance <echo-maintenance@users.noreply.github.com>`。

## 2026-11-21 · 时间线与设定总结自动重试及弹窗重新提取按键（未发版）

用户提出两项需求：时间线和设定总结经常无法返回有效格式，希望在单纯提取失败或返回内容错误时自动重试（允许本轮对话确实没有新设定或时间线，不误重试）；当提取到设定和时间线、或者多次重试依然提取失败时，弹出的窗口需要提供重新提取图标按键，点击后重新读取。

根因：单轮增量提取（`evaluateAndAutoUpdateTimeline`）原先仅在“无 `{...}` 且非无变化文案”时重试一次，对语法损坏 JSON、缺少约定字段或字段类型错误、仅思考无正文/空响应、输出截断及 5xx 等提取失败均未重试，且 `newEvent` 中出现 `JsonNull` 会直接抛出 `UnsupportedOperationException` 被判格式无效；全量/分段梳理（`analyzeTimelineChunk`）、过长事件精简（`condenseAutoTimelineEvent`）与故事设定融入分析（`RoleplaySmartAnalyzer.analyzeStoryInputForProposal`）均无自动重试；各审阅/失败弹窗（`ChatPendingReviewPanels`、`TimelineReconcileDialog`、`EditableSettingProposalDialog`）均缺少重新提取图标按键，`AutoTimelineUpdateResult` 与 `ProposedSettingBundle` 亦未保留原文上下文以供一键重读。

修复：
- `TimelineMemoryHelper` 新增严格解析与诊断结果 `IncrementalTimelineParseResult`、`VerifiedTimelineParseResult`、`parseIncrementalTimelineResponse` 与 `parseVerifiedModelOutputDetailed`，优先从含 `{` 的围栏块提取 JSON 并修复可选字段 `JsonNull` 崩溃；清晰区分“合法无新内容（`NO_UPDATE`、无变化自然语言、合法空 JSON/空数组，直接通过不重试）”与“格式错误/安全拒绝/残缺 JSON（触发自动重试）”。
- `AiRepository` 新增统一尝试上限 `MAX_TIMELINE_EXTRACTION_ATTEMPTS = 3`（1 次首试 + 2 次自动重试）及 `shouldAutoRetryExtractionFailure`：在单轮增量提取、过长事件精简、分段/全量时间线梳理中，遇到格式校验失败、空响应/仅推理、截断或未由 `RetryPolicy` 覆盖的 5xx/429 时附带具体纠错指引自动重试（分段梳理同步更新重试进度）；取消、本地 HTTP 拒绝及 400/401/403/404/413/422 硬性客户端错误不盲目重试，亦不与底层 `RetryPolicy` 叠加放大。`RoleplaySmartAnalyzer.analyzeStoryInputForProposal` 同步接入 3 次自动重试与 `<think>` 剥离。
- `AutoTimelineUpdateResult` 保留当轮原文与触发上下文；`ChatGenerationManager` 新增原子 `consumeTimelineProposal` 与 `prioritize` 置顶入队；`ChatViewModel` 新增 `reExtractTimelineProposal`、`reExtractTimelineReconciliation`（中途分块失败续梳失败段，其余清理旧草稿按原全量/断点模式重读）与 `reExtractProposedSetting`（失败时亦打开弹窗展示错误并支持一键重读）。
- `ChatPendingReviewPanels`（卡片标题栏与全屏对话框标题栏）、`TimelineReconcileDialog`（工作台标题栏）与 `EditableSettingProposalDialog`（故事设定弹窗标题栏）统一新增 `Icons.Default.Refresh`（`重新提取`）图标按键，成功提取与多次重试仍失败场景均可见并可直接重新读取。

涉及文件：`utils/TimelineMemoryHelper.kt`、`data/repository/AiRepository.kt`、`data/repository/ChatGenerationManager.kt`、`utils/RoleplaySmartAnalyzer.kt`、`ui/screens/chat/ChatViewModel.kt`、`ui/screens/chat/ChatPendingReviewPanels.kt`、`ui/screens/chat/story/TimelineReconcileDialog.kt`、`ui/screens/chat/story/EditableSettingProposalDialog.kt`、`ui/screens/chat/ChatStoryDialogs.kt`、`ui/screens/chat/ChatScreen.kt` 及领域测试套件 `MemoryExtractionRepositoryTest.kt`、`TimelineNaturalTimeTest.kt`、`GenerationLifecycleTest.kt`、`UiPolishRegressionTest.kt`；Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式不变。

验证：冻结验收 `20261121-173142-663` 脚本 / Gradle 退出 0，677.641 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。本轮未构建 APK、未发版，版本仍为 2.8.48/234；真实模型提取与三个弹窗的重新提取交互待真机人工验收。

## 2026-11-21 · API 配置拖拽中选中项跳变修复（未发版）

用户反馈 2.8.48 发布后，API 配置页按住六点手柄拖动时，拖拽过程中选中的 API 仍会突然变成另一个。上一轮只修正了“按下时读取旧下标”，但拖拽过程仍然采用“越过阈值立即交换列表数据”的实时重排。

根因：实时交换会同时改变条目在 LazyColumn 中的布局槽位和六点手柄的布局原点；手势协程持续用局部坐标计算位移，列表重排后的下一次指针事件会出现约一个槽位的坐标跳变，且位移补偿只按卡片高度、未计入列表项间距，造成连续交换或回弹；同时拖拽状态仍以 index 为主，列表重排后可能指向另一条配置。两者叠加即表现为“拖拽中选中的 API 突然变成别的”。

修复：`SmoothReorderState` 改为“拖拽期间只做视觉位移、松手才重排一次”——手势中只累计位移并计算目标下标，其他条目通过 `graphicsLayer` 平滑让位，不修改列表、不写数据库；松手时执行一次 move（remove + insert），并用 `slotTravelDistance` 补偿槽位位移，保证视觉连续。拖拽身份全程使用稳定 key（配置 id、Key 条目 id、模型名、排队消息 id），`isItemActive`、偏移与目标计算都按 key，列表变化不会换人。目标判定改为“被拖拽条目中心越过相邻条目中心”，并计入列表项间距（API 配置 8dp、Key / 模型 6dp、排队消息 8dp），避免跨槽漏算间距。新增拖拽代次与动画 Job 管理：新拖拽会取消旧归位协程，旧动画不能清掉新状态。API 配置页在拖拽期间忽略数据库回流结果，杜绝列表在手势中重排。同一修复覆盖 API 配置、API Key、模型列表与排队消息四处手柄。

涉及文件：`ui/components/SmoothReorderState.kt`、`ui/screens/settings/SettingsScreen.kt`、`ui/screens/settings/SettingsApiConfigDialog.kt`、`ui/screens/chat/ChatMessageComponents.kt`、`SmoothReorderTest.kt`、`UiPolishRegressionTest.kt`；Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式不变。

验证：冻结验收 `20261121-053516-619` 脚本 / Gradle 退出 0，712.674 秒；96 套件 / 1,113 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。本轮未构建 APK、未发版，版本仍为 2.8.48/234；拖拽手感与四处手柄需真机验收，下次构建 APK 时再递增版本。

## 2026-11-20 · API 配置拖拽排序错选与可自定义连接超时（2.8.48）

用户提出两项要求：在 API 配置页按住左上角六个点移动配置位置时，偶尔实际被选中的条目与按住的不是同一个；模型连接超过 120 秒即判定超时，希望超时时间可自定义。

排序错选的根因：`Modifier.reorderDragHandle` 的手势协程只以 `SmoothReorderState` 为键启动一次，列表重排或数据库回流后的重组不会重启它，按下时仍读取首次组合捕获的 `index`；重排后同一张卡片的组合下标已经变化，于是按住新位置的条目会命中旧下标，高亮与拖动落在别的配置上。修复：手柄通过 `rememberUpdatedState` 读取最新的下标、keys、列表长度与移动回调；按下时先用条目稳定 key（API 配置 id、Key 条目 id、模型名、排队消息 id）在最新 keys 中反查当前下标，找不到才回退组合下标，越界则忽略本次手势。新增纯函数 `resolveReorderStartIndex` 与回归测试，覆盖重排后定位、缺失 key 回退、越界与空列表；同一修复自动覆盖 API 配置、API Key、模型列表与排队消息四处拖拽手柄。

连接超时自定义：`PersonalizationManager` 新增 `getConnectionTimeoutSeconds / setConnectionTimeoutSeconds`（SharedPreferences 持久化，默认 120 秒，合法范围 30–600 秒，读写均夹紧）；设置页“模型失败与重试”新增“模型连接超时”输入框，合法值即时保存，非法值显示范围提示。`AiRepository` 每次请求读取该配置创建 `FirstTokenDeadline`（等待首个正文或思考内容的上限，心跳与空增量不计为回复），并通过新增的 `RetrofitClient.streamClientWithReadTimeout` 让流式请求的响应头读取超时同步使用该秒数（派生客户端共享连接池、拦截器与心跳配置）；构造参数保留为测试注入固定值，为空时走用户配置。超时错误文案仍带实际秒数，后续分类与重试沿用既有策略。

涉及文件：`ui/components/SmoothReorderState.kt`、`utils/PersonalizationManager.kt`、`data/remote/RetrofitClient.kt`、`data/repository/AiRepository.kt`、`data/repository/helpers/FirstTokenDeadline.kt`、`ui/screens/settings/SettingsRetryControls.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt` 与版本配置；Room v37 / 20 个实体、API 地址、请求协议、消息格式与备份格式不变。

验证：冻结验收 `20261120-181514-535` 脚本 / Gradle 退出 0，519.415 秒；96 套件 / 1,110 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，5 分 15 秒；`Echo-v2.8.48.apk` 为 25,623,695 字节，SHA-256 `c232e1b456facc3878ce8b8925ed479acc50a48f75cecf415ce8aa8f254fbfc1`；v2 签名验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.47 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 逐字节不变、186 张位图不变，DEX 隐私扫描无本机路径 / 用户名 / 手机号 / 真实密钥命中（`sk-...` 为既有占位提示）。复制为本机发布目录的 `Echo-v2.8.48.apk`（复制非移动），历史包保留。未连接真机，四处拖拽手柄排序与 30–600 秒超时设置待人工验收。

发布核验：版本提交 `29cdff2278b242c80ec0d4394aa85a1638d8b102` 与 annotated 标签 `v2.8.48`（对象 `78d5c2c9e1a5966712832a1603c1e4d87a380cd9`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.8.48 Release 为 Latest，唯一附件 `Echo-v2.8.48.apk` 的平台 digest、独立下载 SHA256 与大小（25,623,695 字节）均与本机一致。按仅保留最新版策略已删除远端旧 v2.8.47 Release 与标签；删除后本机 v2.8.47 标签同时消失，已用原标签对象 `d1000300be66402d725b595ba208d56e9c8e814a` 恢复本机 ref（未推送），历史标签与全部历史 APK 保留。隐私核查：新增行扫描本机路径、用户名、手机号与密钥命中 0；提交作者为 `Echo Maintenance <echo-maintenance@users.noreply.github.com>`；全文件扫描中手机号规则命中均为历史提交 SHA 连续数字造成的误命中，与上一版一致。

## 2026-11-19 · 输入法与光标联合修复（2.8.47 已发布）

用户要求同时解决“输入法已显示时再次点击导致闪烁”和“全屏首次弹出输入法后光标消失”两个交替问题。已构建并安装 2.8.43/229 候选 APK；用户反馈普通和分离键盘布局下均仍有闪烁，候选未通过验收，未发布。

候选改动位于 `ui/components/EchoNativeTextField.kt` 与输入法/光标回归测试：输入框装饰器保持稳定结构，以减少全屏与悬浮窗重组对 `BasicTextField2` 内部光标节点的影响；点击手势在 Initial 阶段只记录同一次手势，由 `ImeAwareKeyboardController` 根据实时窗口 Insets 决定显示路径。该方案尚未解决真机闪烁，仍需定位实际触发路径。

新增 Robolectric 回归覆盖装饰器重组、全屏/悬浮窗模式切换、竖线光标、焦点与选区保持、实时 Insets 覆盖旧快照，以及“键盘显示时零重复请求、收起后一次恢复请求”。测试环境的 Compose 双击超时需要推进两段真实延迟，已在测试中明确处理，避免把模拟双击误判为生产问题。

候选验证：`scripts/verify.ps1` 退出 0；95 套件 / 1106 项测试全部通过，失败、错误、跳过均为 0，Lint 0 Error；`git diff --check` 退出 0。Release 构建退出 0，候选 APK 已安装；全屏普通键盘布局的截图分别可见竖线光标和蓝色水滴手柄。自动诊断只记录到离散的输入法显示状态，不能证明点击过程中没有瞬时闪烁；用户的真机反馈表明闪烁仍存在。

后续真机定位：录屏捕获到选中文字时键盘区域短暂空白后原位恢复；在本轮自动鼠标与触摸单击对照中未捕获到相同空白，自动长按选词则可复现。仅供定位的 2.8.44/230 诊断包临时关闭选词工具栏并保留原生手柄，安装后长按选词仍复现空白，因此不能将问题归因于工具栏，也尚不能断言手柄窗口是根因。该诊断包未发布；源码中的临时关闭逻辑已撤回。录屏和设备备份仅留本机。

设备恢复：为替换临时关闭工具栏的诊断包，以已发布 2.8.42 的源码为基线，仅将版本提升至 2.8.45/231，保留选词工具栏；该包不含本轮候选修复。Release 构建退出 0，签名校验通过且证书与既有版本一致（Android Debug 非正式生产签名）。新备份完成并校验后，设备覆盖安装返回 Success，启动冒烟通过。此前反馈的键盘闪烁仍未解决；此恢复包未作为修复版本验收或发布。

依赖对照：直接升级 Compose UI 至 1.7.8 会连带升级 foundation，旧输入框 API 无法编译；临时强制混合 UI 1.7.8 与旧 foundation 后，三项输入框定向测试均失败（Gradle 退出 1）。已撤销强制混用，并迁移到匹配的组件版本；不能沿用 2.8.43 的自动验收结论。

2.8.46/232 Compose 1.7.8 对照包曾安装：新备份及校验、覆盖安装和启动冒烟均通过。冻结后的 `scripts/verify.ps1` 退出 0，耗时 570.946 秒，96 套件 / 1108 项测试，失败、错误、跳过均为 0。APK 为 25,623,695 字节，SHA-256 `10ec49ce8dbbab937a38d30773c22f00159d97df03c0d9cb44146a64c5282d20`。普通键盘布局下，自动首次弹出、收起后恢复通过；截图可见竖线、光标水滴与选词手柄，选词录屏未观察到基线中的大面积空白。用户随后确认普通和分离键盘布局下输入并点击文字未发现闪烁，竖线光标和蓝色水滴手柄均可见；应用悬浮窗模式也已检查且表现正常。悬浮键盘显示时窗口 Insets 可能为 false，当前逻辑仍可能再次请求 show，不能保证其他输入法表现。该对照包未作为完成修复的版本发布。


2.8.47/233 已发布：本次修复处理输入法已弹出时点击输入框出现闪烁，以及全屏竖线光标和水滴手柄消失的问题。输入框保持稳定的装饰器结构，使用匹配的 Compose 1.7.8 文本输入组件，并协调点击期间的键盘显示请求；键盘报告不可见时保留恢复路径。录屏对照发现选词时键盘内容曾短暂空白，但尚不足以确定具体根因。 部分悬浮键盘场景下窗口报告的输入法可见性可能与实际不一致，因而当前逻辑仍可能再次请求显示；不能据此保证其他设备或输入法均无重复请求或闪烁。 上述用户反馈针对 2.8.46。2.8.47 正式冻结验收退出 0，耗时 473.563 秒；96 套件 / 1,108 项测试全部执行，失败 / 错误 / 跳过均为 0，Lint 0 Error / 114 Warning。Release 构建退出 0，耗时 4 分 58 秒；备份并校验后覆盖安装成功、启动通过，新对话自动首次弹出和收起后恢复通过；用户对 2.8.47 实际输入并多次点击后确认未发现闪烁，竖线光标和蓝色手柄均可见。 `Echo-v2.8.47.apk` 为 25,623,695 字节，SHA-256 `66fa9854ada33ea45de74d24b0830e0a2ef92c6456c63c9ca68877cebc48f907`；签名与上版一致，Android Debug 非正式生产签名。APK 450 条目 CRC 全部通过；与 2.8.46 相比仅清单、baseline profile 和 DEX 变化，资源表及 186 张图片一致。

发布核验：版本提交 `c60edb14e3caea4af8a9bf513ccae9835ab8e5ab` 与 annotated 标签 `v2.8.47`（对象 `d1000300be66402d725b595ba208d56e9c8e814a`）已推送并核验；Release 为 Latest，唯一 APK 附件的平台摘要与独立下载摘要一致。远端旧 2.8.42 Release 和标签已撤，本机旧标签已按原对象恢复。

## 2026-11-19 · 2.8.42 修复“键盘已弹出时点击输入框导致闪烁”（真机验证）

版本 2.8.42/228；Room v37 / 20 个实体不变。用户反馈：2.8.41 之后，键盘已经弹出时点击输入框会让输入法收起再弹、页面闪烁；同时要求保留“键盘收起后点击可重新弹出”。

根因：2.8.41 用 `isImeVisibleNow`（窗口 Insets 的 `isVisible(Type.ime())`）判断键盘状态，命中“已聚焦 + 不可见”就 `clearFocus` 再 `requestFocus` 重建输入会话。但 平板设备 的悬浮键盘（分离键盘）与悬浮窗下，应用窗口收不到输入法 Insets（真机确认：悬浮键盘弹出时窗口位置不变、输入框不上移），该判断恒为“键盘已收起”，于是每次点击都清一次焦点——已弹出的键盘被收起又弹回，输入框高度与页面随之跳动。

修复：把“恢复键盘”改成无害的幂等动作，只调用 `InputMethodManager.showSoftInput(view, 0)` 请求显示，绝不清除焦点；下一帧若仍判定不可见再补一次（键盘已弹出时该调用无副作用）。`shouldRevealImeOnTap` 保留为“避免每次点击都打扰输入法”的前置判断。真机确认：返回键收起键盘后 `showSoftInput` 可正常恢复（`mInputShown` false → true），因此不再需要清焦重建。

涉及文件：`ui/components/EchoNativeTextField.kt` 与版本配置；不改请求协议、消息格式、备份格式与数据库结构。

验证（真机 平板设备，USB 调试，release 包 2.8.42/228）：全屏键盘已弹出时连续点击，`mInputShown` 全程 true；返回键收起后点击立即恢复。悬浮窗 + 悬浮键盘下点击前后输入框区域与整窗像素哈希一致（无焦点丢失、无光标消失、无布局跳动），返回键收起后点击恢复且继续输入正常；长按选词仍为系统手柄。冻结验收 `20261119-111042-293`：脚本 / Gradle 退出 0，669.37 秒；94 套件 / 1,102 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 12 秒；`Echo-v2.8.42.apk` 25,521,941 字节，SHA-256 `3aef7a714b123887796b787bf6b6608192ba157a5cf8dee20c9ad7ee8442eff9`，v2 签名证书 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目且条目名集合与 2.8.41 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，DEX 隐私扫描 0 命中。

发布与隐私核查：版本提交 `012d8aceb4bfe359e22d71c0525672ccd047eb07` 与 annotated 标签 `v2.8.42`（对象 `28ae09d2d2ad98a5528b1337be270d884966a097`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签一致；Echo 2.8.42 Release 发布时为 Latest，唯一附件 `Echo-v2.8.42.apk`，平台 digest、`gh release download` 独立下载 SHA256 与大小均与本机一致，正文由 `release-notes/latest.md` 创建。按仅保留最新版策略已删除远端旧 v2.8.41 Release 与标签；删除后本机 v2.8.41 标签同样消失，已用原标签对象 `55d06a6` 恢复本机 ref（未推送），历史 APK 与其余标签保留。隐私核查：暂存文档 / 源码扫描本机路径、用户名、手机号、密钥命中 0；APK DEX 扫描 0 命中；提交作者为 `维护身份（邮箱已脱敏）`。

## 2026-11-19 · 2.8.41 输入法收起后点击输入框无法再弹出修复（真机验证）

版本 2.8.41/227；Room v37 / 20 个实体不变。用户反馈：键盘收起后（返回键或点空白），再点输入框无法重新弹出输入法；同时指出上一版“全屏下光标不可见”（该现象本轮真机未复现，用户已确认现在不再出现）。

根因：`BasicTextField2`（Compose 1.6.8）的点击手势只在“未聚焦”时 `requestFocus()`。输入框已聚焦时点击仅定位光标，没有任何补弹键盘的分支；而用户按返回键收起键盘后，系统已 `finishInput`，`SoftwareKeyboardController.show()` 没有可用输入会话，实测无效。v2.8.37 把点击完全交还原生输入框后，这条路径就没有兜底。

修复：`EchoNativeTextField` 增加 `Modifier.editorTapToRevealIme`——在 `PointerEventPass.Initial` 旁路观察手势，不消费事件，原生点击 / 长按 / 拖动照常；仅当“抬手、未超过 touchSlop、未超过长按阈值”判定为点击时回调。回调经纯函数 `shouldRevealImeOnTap(focused, imeVisible)` 判定，命中“已聚焦 + 输入法不可见”才结束焦点并在下一帧重新 `requestFocus()`，让输入框重建输入会话、键盘随之弹出。同时删除 2.8.40 调试期遗留在 `EchoNativeTextField` 的 `drawWithContent` 红色调试文字（该改动在构建之后才加入，未进入任何已安装包）。

涉及文件：`ui/components/EchoNativeTextField.kt`、`app/src/test/java/com/aiassistant/UiPolishRegressionTest.kt` 与版本配置；不改请求协议、消息格式、备份格式与数据库结构。

验证（真机 平板设备，USB 调试，release 包 2.8.41/227）：全屏“点击弹出 → 返回键收起 → 再点击恢复”稳定通过；收起后点击文字中部再输入得到 `ZhMelloXY`，插入位置与点击一致，说明重建焦点不丢选区；悬浮窗内同样路径键盘正常恢复，光标可见、无游离手柄；长按选词仍为系统手柄且不会误弹键盘；输入框无调试文字残留。冻结验收 `20261119-101447-584`：脚本 / Gradle 退出 0，661.58 秒；94 套件 / 1,102 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 45 秒；`Echo-v2.8.41.apk` 25,521,941 字节，SHA-256 `33bb852dd19a2236237d1eb0a298bc61a6106260ef6f55c6e507f2caa217c63a`，v2 签名证书 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）。

发布与隐私核查：版本提交 `a17d7b8a820484dda854b45b05c35882b6babb6c` 与 annotated 标签 `v2.8.41`（对象 `55d06a6ebaa5b5209a017f422283aa9bab25911f`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交；Echo 2.8.41 Release 为 Latest，唯一附件 `Echo-v2.8.41.apk`，平台 digest、`gh release download` 独立下载 SHA256 与大小均与本机一致，正文由 `release-notes/latest.md` 创建。按仅保留最新版策略已删除远端旧 v2.8.39 Release 与标签；删除后复核发现本机 v2.8.39 标签同时消失，已按原标签对象 `1eb03c634fe351787cac4f5f8af79e026aa43dd5` 恢复本机 ref（未推送远端），全部历史 APK 与其余历史标签保留。隐私核查：暂存文档与源码扫描本机路径 / 用户名 / 密钥 / 手机号命中 0（`TypeToken` 为关键词误命中）；APK DEX 扫描本机路径、手机号、`sk-` 密钥均 0 命中；提交作者为 `维护身份（邮箱已脱敏）`。

## 2026-11-19 · 2.8.40 悬浮窗内文本选择手柄漂移修复（未发布，已并入 2.8.41）

版本 2.8.40/226；Room v37 / 20 个实体不变。用户反馈：在输入框或内容编辑区长按选中文字后，代表选区两端的左右手柄位置漂移，与选中区域不符，悬浮窗模式下稳定复现，且常漂到应用之外。

根因：`BasicTextField2`（Compose 1.6.8）的选择手柄是独立 `Popup` 子窗口，位置由 `HandlePositionProvider` 用 `positionInWindow()` 计算。该函数在悬浮窗（平板设备 自由窗口带旋转 / 缩放变换）里返回屏幕坐标，而 `Popup` 的 `x/y` 由 WindowManager 相对父窗口解释，两者叠加等于多加了一次窗口原点。真机实测：窗口位于 (200,200) 时手柄恰好偏移 (+200,+200)，窗口位于 (1956,206) 时偏移 (+1956,+206)，窗口原点为 (0,0) 的全屏模式完全正常；同一窗口内应用自绘的浮动工具栏（根坐标 + `getLocationInWindow`）位置正确，可作对照。

修复：非全屏窗口下由应用自绘手柄。新增 `ui/components/EchoEditorSelectionHandles.kt`：`isFloatingWindowHost()` 用 `Activity.isInMultiWindowMode` 判定并随配置变化重算；手柄仍放在 `Popup` 中，但位置改为「文本布局在根坐标中的位置 + 光标锚点」，与工具栏同一套坐标算法，因此始终落在选区两端；拖拽按 Compose 的做法累计拖动距离映射回文本偏移并更新 `TextFieldState` 选区，且不允许拖到塌缩。`EchoNativeTextField` 在悬浮窗下用探针 `Box` 记录文本布局原点（含装饰器内边距与原生滚动），并把 `handleColor` 置为透明隐藏内置手柄；全屏仍使用原生手柄，行为不变。悬浮窗下光标小把手（caret handle）暂不提供，点击仍可定位光标。

涉及文件：新增 `ui/components/EchoEditorSelectionHandles.kt`，修改 `ui/components/EchoNativeTextField.kt` 与版本配置；不改请求协议、消息格式、备份格式与数据库结构。

验证（真机 平板设备，USB 调试）：全屏长按选中仍为原生手柄且位置正确（子窗口 63x63 px）；自由窗口（窗口原点非 0，系统旋转 + 缩放）下长按选中，自绘手柄（70x65 px 子窗口）精确落在选区两端，拖动末端手柄可把选区从 “bravo” 扩展为 “bravo charlie”，窗口外不再出现游离手柄；切换窗口模式后判定随配置重算。单元测试 94 套件 / 1,101 项全部通过，失败 / 错误 / 跳过 0。

## 2026-11-15 · 2.8.39 修复 2.8.38 release 进入对话闪退（Gson TypeToken 被 R8 合并）

版本 2.8.39/225；Room v37 / 20 个实体不变。用户反馈 2.8.38 安装包点击进入对话即闪退。

根因：`FavoriteStore` 使用匿名 `object : TypeToken<List<FavoriteMessage>>() {}.type` 反序列化收藏。Gson 自带的 consumer ProGuard 规则是 `-keep,allowobfuscation,allowshrinking class * extends TypeToken`，允许 R8 收缩匿名子类；R8 把 `FavoriteStore$typeToken$1` 合并进 `TypeToken`，仅在 `<clinit>` 内联构造代码。运行时 `TypeToken` 无参构造通过 `getGenericSuperclass()` 读取泛型，子类已不存在，抛 `RuntimeException("Missing type parameter")`；`FavoriteStore` 类初始化失败，而 `ChatScreen` 组合期访问 `FavoriteStore.favorites`，因此**每次进入任意对话**都会闪退。证据：2.8.38 release 的 mapping / DEX 中只剩 `AiRepository$parseSavedModelNames$type$1` 一个 TypeToken 子类，`FavoriteStore` 已无 `typeToken` 成员，匿名类构造被内联到 `<clinit>`。debug 构建不经 R8，因此单元测试与调试包均无法复现，这是该缺陷漏过的原因。

修复：`FavoriteStore` 不再使用 TypeToken——序列化直接用 `gson.toJson(list)`，反序列化改用 `Array<FavoriteMessage?>::class.java`；`proguard-rules.pro` 追加 `-keep class * extends com.google.gson.reflect.TypeToken { *; }` 与 `-keep class com.google.gson.reflect.TypeToken { *; }`，保护已有的 `AiRepository` 匿名 TypeToken 与后续同类用法。新增 Robolectric 回归 `FavoriteStorePersistenceTest`（收藏写入 JSON 字段完整、再次点击取消收藏），套件 93 → 94、总数 1,100 → 1,101。

涉及文件：`utils/FavoriteStore.kt`、`proguard-rules.pro`、新增 `FavoriteStorePersistenceTest.kt`、版本配置与发布文档；不改请求协议、消息格式、备份格式与数据库结构。

验证：冻结验收 `20261115-185226-617` 脚本 / Gradle 退出 0，304.46 秒；94 套件 / 1,101 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

安装包：Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，4 分 11 秒；`Echo-v2.8.39.apk` 25,521,945 字节，SHA256 `4c800ce33162cb1bca4c224a9ff08eaedd86ebc2801a37baa1aa6c823dd36e1e`；2.8.39/225、com.aiassistant、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；438 条目，与 2.8.38 条目名集合一致，4 项变化（清单、两个 baseline profile、DEX），`resources.arsc` 逐字节不变，186 张位图一致。隐私扫描：本机路径 / 用户名 / 手机号 / 真实密钥命中 0；`sk-` 字样命中为界面占位文案、ML Kit 语言代码与字体字节序列。

设备边界：仍无连接设备。本次修复针对 release / R8 路径，调试构建无法复现；需人工安装 2.8.39 release 包后验证进入任意对话不再闪退，并复验首页搜索、输入列表、阅读位置恢复、收藏与分页删除。

发布与隐私核查：版本提交 `38adf10a991a82d8914f04af81a2f7f54c135005` 与 annotated 标签 `v2.8.39`（对象 `1eb03c634fe351787cac4f5f8af79e026aa43dd5`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交。Echo 2.8.39 Release 为 Latest，唯一附件 `Echo-v2.8.39.apk`，平台 digest 与 `gh release download` 独立下载 SHA256 / 大小一致，正文由 `release-notes/latest.md` 创建。按仅保留最新版策略已删除远端旧 v2.8.38 Release 与标签；本机 v2.8.38 标签和全部历史 APK 保留。暂存 11 个文件隐私扫描命中 0（本机路径 / 用户名 / 手机号 / 密钥）；命中的 `Bearer` 字样为既有文档说明，邮箱字样为历史 Android Debug 证书 DN。APK 内 `sk-` 命中为界面占位文案、ML Kit 语言代码与字体字节序列。

## 2026-11-15 · 2.8.38 搜索并集、输入列表搜索滑块与编号、阅读位置、收藏与分页删除修复（已发布）

版本 2.8.38/224；Room v37 / 20 个实体不变，无迁移。基线 `origin/main/bc3745c`（已发布 2.8.37/223），在独立工作树 `app/chat-Echo-2.8.36` 的 `release/2.8.38` 分支开发；本地 `app/chat-Echo` 主工作树保留其领先提交与旧版文档草稿，未混入本版。

需求与实现：

1. 对话搜索只出标题：首页旧实现在“标题有命中”时不再检索消息内容。现改为标题命中与消息内容命中共存，内容命中单独分区（含条数、高亮片段、截断提示），点击经 `chat/{id}?focus=` 定位；历史页原有并集不变。
2. 右侧输入列表：`SideAnchorNavigator` 增加提问搜索框（按输入全文过滤、显示“找到 N 条匹配”、无匹配提示、清除按钮）、每项从 1 开始的编号徽标、面板内独立可拖动滚动滑块；`buildChatAnchorItems` 输出编号与完整搜索文本。
3. 阅读位置：新增 `ChatPositionStore`（按会话 id 保存首个可见行的分组 id / 消息 id 与像素偏移）；滚动停止与页面销毁时保存，停在底部时清除；重新进入对话时优先恢复上次位置，搜索命中与收藏跳转优先，未读过则保持贴底。
4. 收藏：新增 `FavoriteStore`（SharedPreferences 持久化 + StateFlow，保存消息 id、角色、内容快照与时间）；输入与回复操作栏新增星标；设置新增“收藏”页汇总全部收藏，对话设置新增“收藏”页签汇总本对话收藏，均可点击跳回消息并自动切换对应变体。
5. 分页删除缺陷：
   - 窗口错误滑动：删除确认中的 `firstVisibleItemIndex - 1` 索引补偿在删除变体分页（行数不变）时反而把窗口上推一行。现改为删除前捕获首个可见行的 key 与偏移，列表更新后按 key 精确恢复。
   - 整条输入/回复消失或错位：变体组按“组内剩余最早消息的 createdAt”定位，编辑重发产生的新分页时间更晚，删除原始分页会把整组搬到会话末尾。现 `buildDisplayMessages` 为成对 `turn_X_user` / `turn_X_assistant` 组共享最早锚点，同锚点时输入排在回复前，删除任一分页均留在原位。
   - 删除旧分页后回复暂时消失：删除确认把“与流式分组同组”的旧分页也当作流式宿主而解绑，流式气泡退回底部兜底又因已存在落库回复而不渲染。现仅当删除生成锚点用户消息且该分组随之消失时才解绑；流式页码选择索引按“已落库页码 + 生成中页码”校验，删除旧分页后自动回落生成中分页并继续显示。

涉及文件：`HomeScreen.kt`、`SideAnchorNavigator.kt`、`ChatContextComponents.kt`、`ChatScreen.kt`、`ChatMessageComponents.kt`、`ChatScrollPolicy.kt`、`ChatSettingsDialogs.kt`、`SettingsScreen.kt`、新增 `SettingsFavoritesTab.kt`、`MainActivity.kt`、新增 `utils/FavoriteStore.kt`、`utils/ChatPositionStore.kt`、`lint.xml`（追加隔离同一 metadata 版本缺陷的 `FrequentlyChangedStateReadInComposition` 探测器）、版本配置；新增 `ChatNavigationAndFavoritesTest.kt` 10 项测试，套件 92 → 93、总数 1,090 → 1,100。不改请求协议、消息格式与备份格式；收藏与阅读位置为本地偏好数据，不进入备份快照。

验证：冻结验收 `20261115-173917-227` 脚本 / Gradle 退出 0，343.87 秒；93 套件 / 1,100 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。首次验收曾因 Compose Lint 内嵌 kotlinx-metadata 不支持 Kotlin 2.2 元数据、在分析 `ChatScreen.kt` 时崩溃（`LazyLayoutStateReadInCompositionDetector`），按既有工具链缺陷处理方式仅追加该探测器隔离并复验通过。

安装包：Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，4 分 10 秒；`Echo-v2.8.38.apk` 25,521,941 字节，SHA256 `9499e7912ff58cdc77a174b91e002b687668fb171a106eb97dec01b98c50da76`；`com.aiassistant`、2.8.38/224、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。APK 438 条目（与 2.8.37 的 438 条一致），条目名集合完全一致，4 项变化为清单、两个 baseline profile 与 `classes.dex`；`resources.arsc` 逐字节不变，186 张位图按内容一致；隐私扫描 0 命中本机路径 / 手机号 / `sk-` 密钥，仅 2 处邮箱字样为 Google ML Kit 原生库内的构建机器人地址与 DEX 混淆字符串。发布目录新增 `Echo-v2.8.38.apk`，既有 2.8.37 等历史包保持原样。

设备边界：当前无连接设备，未做安装、启动或交互验收。需人工复验首页搜索（标题与内容同时命中）、输入列表搜索 / 编号 / 滑块、退出重进对话恢复位置、收藏与两处收藏页跳转，以及删除分页时的窗口稳定性、变体切换与流式期间删除旧分页。

发布与隐私核查：版本提交 `2646ceabf1eb8b9ddfe3c96ec7e9fb8c7c2456c1` 与 annotated 标签 `v2.8.38`（对象 `5856baa80c81f9e3d365108c38c4ba951bfd3cc3`）已推送，`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交。Echo 2.8.38 Release 为 Latest，唯一附件 `Echo-v2.8.38.apk`，平台 digest、`gh release download` 独立下载 SHA256（首轮 HTTP/2 流错误后重试成功）与大小均与本机一致，正文由 `release-notes/latest.md` 创建。按仅保留最新版策略已删除远端旧 v2.8.37 Release 与标签；本机 v2.8.37 标签和全部历史 APK 保留。暂存 22 个文件隐私扫描：本机路径 / 用户名 / 私网地址 / 密钥 / 手机号命中 0；命中的邮箱字样为历史文档中的 Android Debug 证书 DN（`android@android.com`），电话样式命中均为历史提交哈希子串。APK 内 2 处邮箱字样分别为 Google ML Kit 原生库构建机器人地址与 DEX 混淆字符串。

## 2026-11-14 · 2.8.37 输入框点击与输入会话收敛（已发布）

版本 2.8.37/223；Room v37 / 20 个实体不变。用户反馈输入框偶发无法输入、输入法收起后无论怎样点击都不能再次唤出、输入内容后点击输入框时输入法闪烁。三条路径都指向共享编辑器里应用层与 Compose 原生输入会话的双重所有权。

根因：已聚焦单击被包装层拦截原生 `show()` 后，应用层再执行自己的显示或延迟复核；`InputMethodManager.isAcceptingText` 是进程级状态，不能证明当前字段连接有效，却会触发清焦重建；窗口失焦监听还会主动清除编辑器焦点。这些事务与 `BasicTextField2` 自身的点击、焦点及窗口输入会话重建相互竞争，可造成输入法闪烁、点击无响应或看似聚焦但无法输入。

修复：`BasicTextField2` 独占输入框内点击、焦点和窗口范围输入会话。删除原生 `show()` 拦截、连接状态轮询、延迟清焦重建及窗口失焦清焦；`rememberEditorKeyboardRequest` 仅服务右上拖拽手柄，未聚焦时确认焦点，键盘收起时补一次显示，不触碰原生输入框手势。涉及 `EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt` 与版本配置；不新增依赖，不改请求协议、消息或备份格式。

验证：冻结验收 `20261115-001254-007` 脚本 / Gradle 退出 0，559.608 秒；92 套件 / 1,090 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，6 分 4 秒。

安装包：`Echo-v2.8.37.apk` 25,505,561 字节，SHA256 `b6e153873bcf18a90e59ab4b1c91ec85ad1799fcadd713d5127199030e5df514`；`com.aiassistant`、2.8.37/223、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1、v3、v3.1、v4 无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。APK 446 条目、CRC 全通过，条目名集合与 2.8.35 一致；5 项变化为清单、版本控制信息、两个 baseline profile、`classes.dex`（7,146,432 → 7,138,968 字节）；`resources.arsc` 逐字节一致，186 张位图按内容一致；隐私新增命中 0。发布目录保留既有历史包，包括此前本地生成但无标签 / 无 Release 的 `Echo-v2.8.36.apk`。

设备边界：当前无连接设备，未做安装、启动或真实输入法验收。需人工复验首次点击、输入拼音时点击定位、按返回键收起再点、关闭弹窗 / 悬浮窗恢复后再点、连续点击与切换输入法。

发布与隐私核查：提交 `f37e2c5f16370cd3edffc4855f61fcb2303be248` 与 annotated 标签 `v2.8.37`（对象 `21554c1e933c48143a7fe36c9eb073a59b6c45e2`）已推送，远端 main / peeled 标签均指向该提交。Echo 2.8.37 Release 为 Latest，唯一附件 `Echo-v2.8.37.apk`，平台 digest 与独立下载 SHA256 / 大小一致，正文由 `release-notes/latest.md` 创建。按仅保留最新版策略已删除远端旧 v2.8.35 Release 与标签；本机 v2.8.35 标签和全部历史 APK 保留。暂存差异与公开说明隐私扫描命中 0，未包含本机用户路径、邮箱、手机号、密钥、Token、Bearer、私网地址或构建产物；APK 内 `sk-` 命中为界面占位文案 `填写密钥 (sk-...)`。

## 2026-11-13 · 2.8.35 输入法窗口与后台恢复（已发布）

版本 2.8.35/221；Room v37 / 20 个实体不变。窗口切换和后台恢复可能使系统输入连接结束，但编辑器焦点仍被保留；现有全局输入状态也不能单独证明某个编辑器的连接有效，因此仅靠点击时显示键盘可能无法恢复输入。

窗口失焦时同步结束该编辑器持有的焦点并取消尚未完成的恢复；应用停止时同样处理。窗口恢复后不主动唤起键盘，下一次用户点击重新建立输入会话。点击发生在窗口尚未获得焦点时，等待窗口焦点恢复并重新采样，等待有时限；连接检查结合宿主视图状态，查询未知时走非破坏路径。正常输入中仍保留原有的焦点、键盘显示与延迟复核逻辑。

影响范围：对话输入框、共享的消息与系统提示词编辑器及其键盘手柄。涉及 `EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt` 和版本配置；未改变数据库结构、请求协议、消息格式与备份格式。窗口失焦时可能需要再次点击输入框；悬浮输入法可见性和实际输入连接状态仍需设备检验。

验证：冻结验收脚本及 Gradle 退出 0；92 套件 / 1,103 项测试，失败、错误及跳过均为 0；Lint 0 Error / 105 Warning；输入哈希一致，差异检查退出 0。

安装包：Release 构建退出 0；Echo-v2.8.35.apk，25,505,561 字节，SHA-256 8fe327b3da6df8e7a7b8da3f6720a560a2aa546613a7cf658bf5a2f2790510a1；签名 v2 通过，证书与上一版一致，Android Debug 非正式生产签名；446 条目 CRC 全部通过、条目名与上一版一致，资源表与 186 张位图一致。未进行设备安装验证。

发布与隐私核查：版本提交 `ca048f9a1ea603427ba18770924088b2f5039b38` 与 annotated 标签 `v2.8.35` 已推送并核验；GitHub Release 唯一 APK 附件的平台摘要及独立下载 SHA-256 均与本机一致。远端仅保留 v2.8.35 Release 和版本标签，本机历史 APK 保留。原有本地领先提交未推送，本次从远端基线在独立工作树发布。

当前没有连接设备，本版尚未进行设备安装或实际输入法验收；需复测悬浮窗放大、后台返回、收起键盘后点击、连续点击与拼音候选输入。

## 2026-11-12 · 2.8.34 输入法收起后无法唤出修复与实时报错卡片样式统一（已发布）

基线 `main/aeec7c5`（已发布 2.8.33/219）；版本递增为 2.8.34/220；Room v37 / 20 个实体、API / 消息 / 备份格式均不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。上一条未发版的“输入框首次聚焦补验”并入本版一起发布。

真机复验（Android 17 / API 37 平板，讯飞输入法）确认：输入框已聚焦、输入连接仍在（`mServedInputConnection` 存活）但键盘被收起后，点击输入框完全无法唤起键盘，连续点击无效，只能退出会话重进恢复；三条复现路径为按返回键收起键盘、关闭「对话设置」弹窗、最近任务小窗悬浮后再最大化。截图另反馈：消息下方“连接异常 · 实时明细”折叠卡片与上方思考 / 状态胶囊折叠样式不一致（12dp vs 16dp 圆角、`error` 8% vs `errorContainer` 28% 底色、0.8dp / 40% vs 1dp / 50% 描边、14dp `ErrorOutline` vs 16dp `WarningAmber`、10/8 vs 12/7 内边距、全宽 vs 随内容收缩），视觉割裂。

### 1. 输入法收起后无法唤出

根因：v2.8.33 为消除重复 `show()` 引入的让行条件过宽。`editorTapAction` 在“原生点击链路 + 已聚焦 + 连接可用”时一律返回 `Ignore`，而 `BasicTextField2 1.6.8` 的原生点击只在焦点发生变化时请求显示键盘，对已聚焦字段不会再 `show()`；连接又仍可用，应用层与原生都不动作，形成死锁。

修复：判定顺序改为未聚焦 → `AssistFocus`；连接失效 → `RestartSession`；已聚焦且输入法可见 → `Ignore`；已聚焦、连接可用但输入法不可见 → `RevealKeyboard`（只补一次 `show()`，绝不清焦）。悬浮输入法 Insets 恒为 0 的情形同样只补显示、不重建会话，不会收起再弹起。

### 2. 实时报错卡片样式

实时 Key 明细卡片对齐思考 / 状态胶囊：16dp 圆角、`errorContainer` 28% 底、1dp / 50% `error` 描边、12/7 内边距、16dp `WarningAmber` 图标与 16dp 折展箭头、`labelMedium + SansSerif + SemiBold` 字体、最小高度 34dp；宽度随内容收缩并加 `animateContentSize`，展开明细时占满可用宽度。思考胶囊本身未改动。

涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatMessageComponents.kt`、`UiPolishRegressionTest.kt` 与版本配置；新增 1 项回归（已聚焦 + 连接可用 + 键盘收起时必须补一次 `show` 且不清焦），改写 1 项既有判定测试。不新增依赖。

验证：冻结验收 `20261112-220245-483` 脚本 / Gradle 退出 0，456.782 秒；92 套件 / 1,098 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

### 构建与本地安装包

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 28 秒；`Echo-v2.8.34.apk` 25,505,557 字节，SHA256 `613278429ad43b5ffdc547ff9b8393ea1b9189631fd3aaebe103846beb2e9b97`；`com.aiassistant`、2.8.34/220、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1、v3、v3.1、v4 无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.33 完全一致；内容变化为清单、版本控制信息、两个 baseline profile、`classes.dex`（7,142,048 → 7,142,888 字节）与按内容一致的 9 个资源混淆名重排条目（186 张位图按内容比对完全一致，`resources.arsc` 逐字节一致）。DEX 字符串表 31,656 条，与 2.8.33 相同，中文文案无新增 / 删除。隐私新增命中 0（全条目扫描本机路径、用户目录、邮箱 / 手机号、密钥与私有网段模式）。发布目录 229 文件（228 APK）→ 230 文件（229 APK），`Echo-v2.8.33.apk` 大小与 SHA256 保留。

设备边界：本版未做真机安装验证（平板锁屏休眠，备份脚本按准则中止）。仍需人工复验按返回键收起键盘后点击、关闭弹窗后点击、悬浮窗最大化后点击、打字中连续点击与候选输入，以及报错卡片折叠 / 展开样式。

## 2026-11-12 · 输入框首次聚焦补验与恢复事务保留（并入 2.8.34）

基线 `main/aeec7c5`（已发布 2.8.33/219）；版本、Room v37 / 20 个实体、API / 消息 / 备份格式均不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。用户复验反馈稳定性明显改善，但仍有少部分点击输入框不弹输入法，本轮继续收敛剩余路径。

根因有两条：

1. 首次聚焦点击在应用层被一律 `Ignore`。`BasicTextField2 1.6.8` 的原生点击在 `requestFocus()` 后依赖内部焦点状态调用 `showKeyboard()`；窗口切换、同一帧布局或装饰器区域事件未按预期到达原生 `onTap` 时，聚焦或显示事务可能没有落地，而应用层没有结果校验，点击便表现为无反应。
2. 每次点击都会以空事务取消上一轮恢复。普通让行点击也会调用 `EditorKeyboardRequest.launch()`，先 `cancel()` 再执行 `Ignore`，可能把正在跨帧等待焦点 / 连接或补显示的上一次恢复取消在半途。

修复：`editorTapAction` 仅对“已聚焦且连接可用”的原生点击返回 `Ignore`，首次聚焦改为 `AssistFocus`。`reopenEditorKeyboard` 对原生首次聚焦先跨帧等待原生焦点，确实未落地才补一次 `requestFocus`；随后等待输入连接恢复，连接可用且键盘仍不可见时才补一次 `show()`，已显示则不重复。连接持续失效仍沿用延迟确认后的清焦重建，等待期间失焦立即让出。`EditorKeyboardRequest.launch` 增加动作参数，`Ignore` 点击不再取消进行中的恢复；发送、隐藏输入栏等显式取消路径不变。

涉及 `ui/components/EchoNativeTextField.kt` 与 `UiPolishRegressionTest.kt`；新增 4 项回归（首次聚焦等原生会话、原生焦点被吞后补聚焦、键盘已显示不重复 show、普通点击不取消恢复），并改写 1 项既有判定测试。不新增依赖。

验证：冻结验收 `20261112-191547-090` 脚本 / Gradle 退出 0，462.447 秒；92 套件 / 1,097 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。本条未单独发版，改动随 2.8.34 一并发布。

设备边界：无连接设备。仍需真机确认首次点击、打字中连续点击 / 拼音候选、悬浮输入法、返回键收起后再点、键盘可见但连接失效、发送后立即点击、切换会话与输入法。

## 2026-11-11 · 2.8.33 输入框点击不再重复显示或同帧清焦（已发布）

基线 `main/906357a`（已发布 2.8.32/218）；版本递增为 2.8.33/219；Room v37 / 20 个实体、API / 消息 / 备份格式均不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。用户复验仍报告“点击输入框有时不弹输入法”和“输入文字时点击输入框闪烁”，本轮针对残留竞态继续修复。

根因有三条，均位于输入框共享组件：

1. 正常点击被应用层重复执行。`BasicTextField2 1.6.8` 的原生点击手势已经 `requestFocus()` 并在已聚焦时 `showKeyboard()`；`EchoNativeTextField` 的观察器又按 `AssistFocus` / `RevealKeyboard` 执行一次聚焦或 `show()`。悬浮输入法 Insets 恒为 0 时，一次点击会触发两次显示请求，表现为闪烁。
2. 连接判定在同一帧内破坏原生事务。按下时 `isAcceptingText` 的一次瞬时 `false` 被立即当成会话失效，`clearFocus()` 触发 Compose `stopInput()`；而原生 `startInput/show` 排到下一帧执行，随后与停止事务合并，键盘可能不弹或被收起。
3. 输入框内部替换了 `LocalSoftwareKeyboardController`，可见时直接吞掉原生 `show()`。键盘收起动画期间 Insets 仍可能报告“可见”，此时唯一的显示请求会被丢弃；控制器还随每个 Insets 帧更换身份，造成不必要的重组。

修复：`EditorGestureStart` 增加 `nativeTapHandlesFocusAndKeyboard`，输入框自身点击在“未聚焦或连接可用”时一律 `Ignore`，正常路径只保留原生的一次聚焦 / 显示；仅“已聚焦且连接失效”进入 `RestartSession`。`reopenEditorKeyboard` 新增实时连接复核，先给原生跨帧事务最多 8 帧恢复窗口，任一样本恢复即取消重建，连续确认仍失效后才清焦；等待期间失焦立即让出，不抢回焦点。连接查询异常按“未知”处理为非破坏路径，不再等价于失效。删除 `ImeAwareKeyboardController` 与 `CompositionLocalProvider` 替换，恢复原生唯一显示通道。手柄等非原生点击仍沿用原有聚焦 / 显示逻辑。

涉及 `ui/components/EchoNativeTextField.kt` 与 `UiPolishRegressionTest.kt`；新增 2 项回归（原生点击不重复 focus/show、瞬时失效先恢复不清焦），删除 1 项已不再适用的控制器测试，并改写 4 项跨帧测试以锁定“先复核、后重建”和取消语义。不新增依赖。

验证：冻结验收 `20261111-225850-101` 脚本 / Gradle 退出 0，845.979 秒；92 套件 / 1,093 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

### 构建与本地安装包

Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，638 秒；`Echo-v2.8.33.apk` 25,505,561 字节，SHA256 `9fdbf3cf8543af793b271d9e9db2f49d784f81fb769decbc1d3e98961bb513a5`；`com.aiassistant`、2.8.33/219、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.32 完全一致；5 项变化为清单、`META-INF/version-control-info.textproto`、两个 baseline profile 与 `classes.dex`（7,141,652 → 7,142,048 字节）。DEX 31,650 条字符串（唯一 +13 / -14），新增可读中文仅“版本 2.8.33”；`resources.arsc` 逐字节一致，186 张位图资源无变化；隐私新增命中 0，两个邮箱正则命中经核查为 DEX 混淆串伪阳性。排他复制后发布目录 228 文件（227 APK）→ 229 文件（228 APK），`Echo-v2.8.32.apk` 大小与 SHA256 保留。

### 发布

版本提交 `4ea5a42702ffd6acde4ba112a4394a3f4a6d49da` 与 annotated 标签 `v2.8.33`（对象 `078534c6436b42c3f4341a7fcbf4b92658586483`，peeled 指向版本提交）已推送；`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交。Echo 2.8.33 Release 为 Latest，唯一附件 `Echo-v2.8.33.apk`；GitHub digest 与大小均与本机一致，正文与 `release-notes/latest.md` 一致；首次资产通道下载在约 19 MB 处被代理中断，重试独立目录下载后 25,505,561 字节与 SHA256 完整一致。按仅保留最新版策略已删除远端旧 v2.8.32 Release 与标签，远端仅保留 v2.8.33；本机旧标签与全部历史 APK 保留。

设备边界：无连接设备。仍需真机确认首次点击、打字中连续点击 / 拼音候选、悬浮输入法、返回键收起后再点、键盘可见但连接失效、发送后立即点击、切换会话与输入法。

## 2026-11-10 · 2.8.32 报错贴底、点击输入框不再收起键盘、API 配置页三段式（已发布）

基线 `main/8d978a8`（已发布 2.8.31/217）；版本递增为 2.8.32/218；Room v37 / 20 个实体不变，无迁移。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。三项需求：报错信息无法像流式输出一样推动页面下滑；点击输入框时输入法被收起；API 配置页改为连接 / 密钥 / 模型上下滑动的三段式，且新建配置的多 Key 轮询默认关闭。

### 1. 报错信息不推动页面

根因有两条独立路径：

1. 流式跟随的 `snapshotFlow` 只采样 `currentResponse.length` 与 `currentThinking.length`。请求失败时正文常常一个字符都没有，气泡变高全部来自状态胶囊（“正在连接…”→ 具体报错）与逐条追加的实时 Key 明细，长度不变即不跟随。
2. 失败落库走 `saveErrorReply` 后按 `loadConversation()` 插入一条新的 assistant 消息，而聊天页在此处刻意不因 `messages` 变化滚动（避免成功回复落库把阅读位置拉回），于是报错气泡直接出现在视口下方。

方案：新增 `ChatFollowSignal`（正文长度 / 思考长度 / 状态文案 / Key 明细条数）替代裸长度采样，任何一项变化都按 70ms 节流贴底；`ChatViewModel` 新增 `errorScrollRequest` 计数，`saveErrorReply` 在非用户停止时递增，界面按发送贴底的同一机制（0/90/180/360/540/720ms 采样）跟随并在用户拖动时立即让出。用户主动停止不计入，避免停止后正文变短造成跳动。

### 2. 点击输入框时输入法被收起

2.8.30 / 2.8.31 两轮修的是“闪烁”和“键盘在却打不出字”，残留缺陷在判定信号本身：

1. `rememberImeHiddenAfterVisible` 以组合期 `WindowInsets.isImeVisible` 记录“输入法显示过又被收起”，只要显示 / 隐藏动画中出现一帧 `false` 就永久置位；该信号一旦为真，点击已聚焦输入框必然走 `clearFocus → requestFocus`。`clearFocus` 触发 Compose `stopInput()` 主动收起键盘，重建期间正在合成的文字（拼音候选）被丢弃，表现为“点一下输入框，输入法被删掉了”。
2. `reopenEditorKeyboard` 在 `RestartSession` 分支里，若三帧内没有观察到失焦就直接 `return`：键盘已被上一步收起，也没有再唤起，用户看到的是键盘消失且不再弹出。

方案：判定改为以“输入连接是否可用”（`isAcceptingText`）为唯一重建依据，顺序为 未聚焦→`AssistFocus`、连接失效→`RestartSession`、输入法可见→`Ignore`、其余→`RevealKeyboard`；删除易误报的 `imeHiddenAfterVisible` 及其两处调用。`reopenEditorKeyboard` 的 `RestartSession` 分支不再提前返回，清焦后必定重新聚焦并补一次 `show()`；已聚焦字段完全不动焦点（原实现每次点击都重复 `requestFocus`）。

### 3. API 配置页与轮询默认值

页面原本用 `ScrollableTabRow` + 三个各自 `LazyListState` 的页签，同一张表单被切成三个互不可见的页面。现改为单条 `LazyColumn`：连接 / 密钥 / 模型按 1-2-3 顺序连续排布，新增 `ApiConfigSectionHeader`（序号徽标 + 标题 + 当前摘要，密钥段显示已录入数量与轮询开关状态，模型段显示已添加数量），删除页签与三个滚动状态；无效轮询数字的提示文案由“密钥页”改为“密钥分区”。

多 Key 轮询默认值：新增 `ApiKeyRotationManager.hasSettings`（按策略前缀任意键判断是否保存过，兼容早期没有开关键的策略）与 `initialRotationSettings(loaded, isNewConfig)`——只有“新建配置 + 该地址与协议从未保存过策略”才默认 `enabled = false`；已保存策略按地址共享，必须原样载入，避免改一个配置把同地址其它配置的轮询关掉。

涉及 `ui/screens/chat/ChatScrollPolicy.kt`、`ChatScreen.kt`、`ChatViewModel.kt`、`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`ui/screens/settings/SettingsApiConfigDialog.kt`、`SettingsApiKeyRotation.kt`、`utils/ApiKeyRotationManager.kt` 与两个测试文件；不新增依赖，不改 API / 消息 / 备份 / Room。

验证：最终冻结验收 `20261110-214606-202` 脚本 / Gradle 退出 0，197.803 秒；92 套件 / 1,092 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。版本递增后的编译产物由同输入的上一轮完成，本轮复用编译缓存，测试与 Lint 实际执行。新增 3 项回归：跟随信号覆盖无正文的报错、失败贴底让位于拖动、策略存在性与新配置默认关闭（含无开关键的早期策略）；改写 5 项输入框判定测试以锁定“已聚焦不清焦 / 清焦后必须补回键盘”。

### 构建与安装包

Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，421.3 秒。`Echo-v2.8.32.apk` 25,505,561 字节，SHA256 `1497f7c90770ecc7cbffd5510dae0c5b6c43425367aebc6a0f65b84361a82e40`；`com.aiassistant`、2.8.32/218、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1、v3、v3.1、v4 均无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.31 完全一致；5 项变化为清单、`META-INF/version-control-info.textproto`、两个 baseline profile 与 `classes.dex`（7,139,400 → 7,141,652 字节）。DEX 31,657 条字符串（唯一 +33 / -21），新增可读中文 7 条均为本版分区标题（“接口地址、协议与外观”“默认模型、模型清单与能力设置（已添加 ”）、轮询文案（“· 多 Key 轮询已开启 / 已关闭”“轮询设置有无效数字，请到“密钥”分区修正后保存：”）与“版本 2.8.32”；新增非中文字符串为 `ChatFollowSignal` 字段、三个分区 item key、UA 版本串与 R8 重命名产物。`resources.arsc` 逐字节不变；186 张 png/jpg/jpeg/webp 位图新增 / 变化 0。隐私扫描（本机路径、邮箱、手机号、IPv4、`sk-` 密钥、Bearer）新增命中 0，仅保留既有 `android@android.com` 调试证书常量与 RFC 5737 文档地址 `192.0.2.1`。

排他复制退出 0：指定发布目录由 227 文件（226 APK）增为 228 文件（227 APK），`Echo-v2.8.32.apk` 未覆盖任何历史包；抽检 v2.8.31（`a0e0db41…`）与 v2.8.30（`fa12df35…`）SHA256 与既有记录一致。

### 发布

版本提交 `99a36f997f8772a8a8d41998f12d9051c1bcd4c8` 与 annotated 标签 `v2.8.32`（对象 `2b1908cb839d8c632f17f95148fa7ee8d9abd48b`，peeled 指向版本提交）已推送；首次推送 main 遇到 schannel SSL/TLS 握手失败、标签推送成功，重试 main 后 `git ls-remote` 核验远端 main 与 peeled 标签均指向该提交。

Echo 2.8.32 Release 为 Latest，唯一附件 `Echo-v2.8.32.apk`；GitHub digest `sha256:1497f7c90770ecc7cbffd5510dae0c5b6c43425367aebc6a0f65b84361a82e40` 与大小 25,505,561 字节均与本机一致；`gh release download` 资产通道复核 SHA256 / 大小与本机一致；Release 正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.31 Release 与远端标签，远端仅保留 v2.8.32；本机 `v2.8.31` 标签与全部历史 APK 保留。

设备边界：无连接设备，未做视觉与输入法验收。需人工确认：请求失败后页面是否推到报错气泡底部、拖动阅读位置时是否不被抢回；打字中连续点击输入框（含拼音候选状态）、悬浮输入法、返回键收起后再点、键盘在却打不出字时再点；API 配置页三段连续滚动、键盘弹出、深色与宽屏下分区标题；新建配置打开时“启用多 Key 轮询”默认关闭、同地址已有配置仍读到原策略。

## 2026-11-10 · 2.8.31 输入会话稳定性、发送贴底设置与 API 配置页排版（已发布）

基线 `main/c77b6f1`（已发布 2.8.30/216）；版本递增为 2.8.31/217；Room v37 / 20 个实体不变，无迁移。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。本版包含三项：输入时偶现文字不显示与输入法闪烁修复、发送消息后自动贴底的设置项、API 配置全屏页排版统一。完整实现细节见下方两条 2026-11-10 记录。

### 输入会话

点击判定原只依赖窗口 IME Insets：悬浮输入法 Insets 恒为 0，会持续判为“不可见”，打字中每次点击输入框都 `clearFocus → requestFocus`，主动收起再弹起键盘（闪烁），重建期间正在合成的文字丢失（输入不显示）；键盘仍在屏幕上但输入连接失效时又直接 `Ignore`，无法恢复。现新增 `isInputConnectionActiveNow`（`InputMethodManager.isAcceptingText`），`EditorGestureStart` 增加 `inputConnectionActive` 与 `imeHiddenAfterVisible` 并在 Initial pass 采样；新增 `EditorTapAction.RevealKeyboard`：已聚焦、读不到输入法但连接仍可用时只 `requestFocus + show()`，绝不清焦；连接确实失效、或观察到“输入法显示后被收起（返回键）”时才清焦重建；草稿恢复时光标置于末尾。

### 发送贴底设置

新增偏好 `autoScrollToBottomOnSend`（默认开启，保持既有行为），入口“设置 → 界面与外观 → 对话滚动 → 发送消息后自动滑到底部”。开启时发送后按 0/90/180/270/450/630/810ms 采样贴底，覆盖消息落库、等待气泡测量与键盘收起动画，用户拖动即让出；关闭时发送不贴底并关闭本轮自动跟随，手动滚回底部后恢复跟随。编辑消息重发仍定位到被编辑消息。

### API 配置页排版

页面改用 `EchoScaffold` 的壁纸与悬浮玻璃顶栏，去掉 Tab 默认分隔线；三个页签按逻辑分组为 `SettingsGlassCard`，卡片标题统一 `titleMedium`；密钥卡片改为两行布局（首行拖拽 / 标签 / 备注 / 开关 / 竖排上下移 / 删除，次行全宽密钥输入框），保留上下移作为拖拽外的排序方式；Key 卡片、搜索框、密钥输入框与添加按钮圆角由 8/10dp 混用收敛为 `EchoTokens.Radius.md`（12dp）。

### 验证与构建

最终冻结验收 `20261110-121922-014`：脚本 / Gradle 退出 0，680.846 秒；92 套件 / 1,089 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，5 分 54 秒。

`Echo-v2.8.31.apk` 25,505,561 字节，SHA256 `A0E0DB41B736699F8FA2F95BE185761D81DC3CF240097EA4FA0431B634DC82C9`；`com.aiassistant`、2.8.31/217、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目（438 文件 + 8 目录），条目名集合与 2.8.30 完全一致；5 项变化为清单、`META-INF/version-control-info.textproto`、两个 baseline profile 与 `classes.dex`（7,128,708 → 7,139,400 字节）；DEX 31,645 条字符串（新增 57 / 移除 32），新增可读中文 12 条均为本版输入框、发送贴底设置与 API 配置页文案；`resources.arsc` 与 2.8.30 逐字节一致；按扩展名统计的 181 个 png/jpg/jpeg/webp 位图资源新增 / 变化 0。隐私扫描：变更源码与文档无本机用户名、用户目录、手机号、私有 IP、密钥命中（仅既有 `android@android.com` 框架调试证书常量）；APK DEX 同一组模式新增命中 0。发布目录由 226 文件（225 APK）新增为 227 文件（226 APK），历史包名称 / 大小 / SHA256 保留。

### 发布

版本提交 `4b187245be19d639b3dae67a772c680e7ce7e746` 与 annotated 标签 `v2.8.31`（`ee44e9aeb3334a9dd715844d3f6c229fd7ce8b87`，peeled 指向版本提交）已推送，push 均退出 0；`git ls-remote` 核验远端 main 与 peeled 标签均指向该提交。

Echo 2.8.31 Release 为 Latest，唯一附件 `Echo-v2.8.31.apk`；GitHub digest `sha256:a0e0db41b736699f8fa2f95be185761d81dc3cf240097ea4fa0431b634dc82c9` 与大小 25,505,561 字节均与本机一致；`gh release download` 资产通道复核大小与 SHA256 与本机一致；Release 正文与已提交的 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.30 Release / 标签，远端仅保留 v2.8.31；本机 `v2.8.30` 标签与全部历史 APK 保留，未删除。

## 2026-11-10 · API 配置页排版统一为设置页视觉语言（未发版）

基线 `main/c77b6f1` 之上；Room v37 / 20 个实体不变。未递增版本、未构建 APK。仅调整 `ApiConfigEditorScreen` 的页面结构与排版，不改保存、校验、模型读取、密钥轮询与头像逻辑。

问题：该页由原 API 配置弹窗放大为全屏页，仍保留弹窗式结构——不透明 `Scaffold` 遮住主题纸纹与壁纸、默认色 `TopAppBar`、无分组的长表单、各区块仅靠 8dp 间距区分；密钥行把拖拽手柄、标签、备注、开关、上下移、删除全部塞在单行，窄屏下备注输入框被压到不可用。

方案：

1. 页面外壳改用 `EchoScaffold`：壁纸 + 纸纹 + 悬浮玻璃顶栏（标题「添加/编辑 API 配置」、副标题「连接、密钥与模型」），返回与保存动作保持原逻辑；内容仍按 720dp 居中并保留 `imePadding`。
2. Tab 行去掉默认分隔线，页签与内容之间留统一间距；LazyColumn 间距统一为 `EchoTokens.Spacing.cardGap`（12dp），底部留 `sectionGap`。
3. 三个页签按逻辑分组改用 `SettingsGlassCard` 玻璃卡片，卡片标题统一 `titleMedium`、子标题 `titleSmall`：
   - 连接：启用开关；接口预设与协议；连接信息（名称 / 提供商 / Base URL + 分隔线 + 对话头像）。
   - 密钥：密钥列表、说明、Key 卡片与添加按钮收进一张卡片；轮询设置保留其自带卡片。
   - 模型：默认模型；从 Key 读取模型；已配置模型（含折叠、批量操作、手动添加、搜索与模型卡片）。
4. 密钥卡片改为两行结构：首行拖拽手柄 / Key 标签 / 备注 / 启用开关 / 竖排上下移 / 删除，次行为全宽密钥输入框；上下移按钮保留（拖拽之外的可访问排序方式）。
5. 统一内层圆角与间距：Key 卡片、搜索框、密钥输入框、添加按钮由 8/10dp 混用收敛为 `EchoTokens.Radius.md`（12dp）；卡片内边距与行距统一。

涉及 `ui/screens/settings/SettingsApiConfigDialog.kt`；不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式。

验证：最终冻结验收 `20261110-010940-782` 脚本 / Gradle 退出 0，362.853 秒；92 套件 / 1,089 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

设备边界：无连接设备，未做视觉验收。需人工检查添加 / 编辑 API 配置三个页签在手机与宽屏下的顶栏、壁纸、卡片间距、Tab 指示、键盘弹出、密钥多行排序与模型卡片展开；深色主题与各外观预设下也需目视确认。

## 2026-11-10 · 输入会话判定改为输入连接状态、发送贴底设置项（未发版）

基线 `main/c77b6f1`（已发布 2.8.30/216）；Room v37 / 20 个实体不变，无迁移。未递增版本、未构建 APK。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

### 输入时偶现文字不显示与输入法闪烁

复核 2.8.27–2.8.30 的修复链后确认残留缺陷：点击判定仍只依赖窗口 IME Insets 的可见性。悬浮输入法的 IME Insets 恒为 0，`isImeVisibleNow` 会持续读到“不可见”，于是打字中每次点击输入框都走 `clearFocus → requestFocus`：`clearFocus` 触发 Compose `stopInput()` 主动收起键盘（即使当时可用），再重新聚焦弹起，表现为输入法闪烁；重建事务期间正在合成的文字会丢失，表现为“输入的字没有出现在输入框”。此外键盘仍在屏幕上但输入连接已失效时，旧判定直接 `Ignore`，无法恢复。

方案：

1. 新增 `isInputConnectionActiveNow(context)`，用 `InputMethodManager.isAcceptingText` 判断输入连接是否仍可用。
2. `EditorGestureStart` 增加 `inputConnectionActive` 与 `imeHiddenAfterVisible`，仍在 `awaitFirstDown`（Initial pass）与聚焦/可见性一起采样点击前状态。
3. `EditorTapAction` 增加 `RevealKeyboard`：已聚焦、Insets 读不到输入法但连接仍可用时只 `requestFocus + show()`，**绝不清焦**；连接确实失效才 `RestartSession`。
4. 新增 `rememberImeHiddenAfterVisible(focused)`：只记录“聚焦后输入法确实显示过、随后被系统收起”（返回键等）的转换；该转换仍沿用既有清焦重建，悬浮输入法不会命中，避免误清焦。
5. 键盘可见但连接失效（键盘在却打不出字）时也重建会话。
6. 聊天草稿恢复时 `TextFieldValue` 初始选区改为末尾，避免从开头插入造成“输入没有显示”的错觉。

涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt`。

### 发送消息后自动滑到底部（设置项）

原 2.8.30 的发送贴底为无条件行为，且只在 0/90/180/270ms 四次采样，覆盖不到键盘收起动画结束后的视口变化。现新增偏好 `autoScrollToBottomOnSend`（默认开启，保持既有行为），入口“设置 → 界面与外观 → 对话滚动 → 发送消息后自动滑到底部”。

- 开启：普通发送照常触发贴底；采样延长为约 0–810ms（0/90/180/270/450/630/810ms），覆盖消息落库、等待气泡测量与 IME 收起动画；任一采样点已贴底时不产生位移。
- 关闭：发送不触发贴底，并把本轮自动跟随关闭（`autoFollowOutput = false`），流式输出不会把视口抢回底部；用户手动滚回底部后恢复跟随。
- 编辑消息重发仍保持“定位到被编辑消息”，不受该设置影响。

涉及 `utils/PersonalizationManager.kt`、`ui/screens/settings/SettingsAppearanceTab.kt`、`ui/screens/chat/ChatScreen.kt`、`RetryPreferencesTest.kt`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式。

### 验证

新增 4 项测试：`focusedEditorTapOnlyRevealsKeyboardWhileInputConnectionIsAlive`、`visibleImeWithInactiveConnectionIsRebuilt`、`imeHiddenAfterVisibleKeepsTheProvenRestartPath`、`autoScrollToBottomOnSendDefaultsToEnabledAndPersists`；`firstTapOnUnfocusedEditorNeverRestartsTheFreshInputSession` 扩充连接失效与悬浮输入法判定。套件 92 不变，总数 1,085 → 1,089。

最终冻结验收 `20261110-003048-599`：脚本 / Gradle 退出 0，300.24 秒；92 套件 / 1,089 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 通过（`abortOnError`，退出 0）；输入哈希一致；`git diff --check` 退出 0。

设备边界：无连接设备，未验证输入法闪烁、输入恢复、发送贴底与设置开关的实际表现。需人工复验：打字中连续点击输入框定位光标、悬浮输入法 / 切换输入法、返回键收起后再点、键盘在却打不出字时再点；设置开启与关闭后各发送一条消息，观察是否贴底与拖动让出。若仍有问题，请记录输入法名称 / 版本、是否悬浮模式与操作序列。

## 2026-11-09 · 2.8.30 搜索对话重做、发送贴底、API 配置页面化与停用配置过滤（已发布）

基线 `main/a01f0dc`（已发布 2.8.29/215）；版本递增为 2.8.30/216；Room v37 / 20 个实体不变，无迁移。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。本版同时包含此前未发版的输入框点击闪烁修复（见下一条）。

### 搜索对话

问题不是单点缺陷，而是 7 项叠加：查询词未 `trim()`，输入法尾随空格直接 0 结果；标题与消息内容二选一，默认搜不到聊天内容、勾选后标题命中的对话又消失；多词不分词；预览用 `indexOf` 直接切片，未命中（-1）时从开头截取，展示与关键词无关的内容；无高亮且点击不定位，长对话里“搜到了也找不到”；防抖期立即清空结果并显示“未找到”，输入时反复闪烁空态；会话尚未加载完成就搜索，`mapNotNull` 丢弃全部命中，冷启动立即搜索必为空。

方案：新增 `ui/search/ConversationSearch.kt`（查询词去空白、折叠空格、忽略大小写、最多 4 词 AND；标题按完全相等 > 前缀 > 全包含排序；片段围绕首个命中截取并给出高亮区间，未命中返回 `null` 而不是错位切片；不截断 emoji）与 `MessageSearchHitCard.kt`。`Daos.kt` 新增四词 AND 查询（空词跳过、继续排除 hidden/private、`LIMIT 201` 判断截断）。`HistoryScreen.kt` 改为“对话 + 消息内容”并集并分区展示，支持高亮、搜索进度、截断提示与从首页带入查询词。`MainActivity.kt` 新增 `chat/{id}?focus={messageId}` 路由参数；`ChatScreen.kt` 在加载完成后滚动到该条消息并提示“已定位到搜索命中的消息”，命中未选中的变体时先切换变体组，并先占住初始滚底标志，避免“先滚到底再跳回”的闪跳。首页标题无命中时回退检索消息内容（最多 20 条，可点击定位），并可带当前关键词跳转历史。

### 发送后贴底

原实现只依赖 `isGenerating` 首帧贴底，用户消息落库与等待气泡插入之间存在时间差，列表常停在旧位置；而 `isScrollInProgress` 无法区分用户拖动与程序滚动。现普通发送触发一次性 `sendScrollRequest`，在 0/90/180/270ms 四个时间点调用 `followMeasuredBottom()`，覆盖落库、气泡测量与键盘高度变化；用 `collectIsDraggedAsState()` 判断手指接管，用户拖动后立即停止后续贴底。编辑消息仍保留“定位到被编辑消息”，不强制拉到底。

### API 配置页面化

`ApiConfigDialog` 改为 `ApiConfigEditorScreen`，弹窗内容原样迁移为全屏页：顶部返回 / 标题 / 保存（保存中显示进度并禁用返回），三个页签占满高度，长模型列表不再受 65% 屏高限制；保存逻辑内聚到页面（配置本体 → 模型清单 → 头像 → 密钥轮询设置），失败重试沿用已落库 ID，避免重复新增。新增路由 `api_config?configId={id}`（0 为新增），`SettingsScreen.kt` 的 `ApiConfigTab` 删除弹窗状态与保存回调，只负责导航；配置页增加 `imePadding()` 与 `echoContentInset` 宽屏约束，清理 39 个未使用 import。

### 停用配置与模型

`SettingsModelFeaturesTab.kt`、角色 / 场景编辑、工作室导入改读 `getEnabledApiConfigs()`；`SettingsUniversalModelPicker.kt` 内部再做一次防御性过滤。新增 `helpers/AuxiliaryModelPolicy.kt`（`firstEnabledConfig` / `resolveAuxiliaryModel`），替换自动命名、自动命名测试、思考链翻译三处重复内联分支：跳过停用配置，指定模型已停用则回退配置默认或首个启用模型。删除 `ChatViewModel`、`HistoryScreen`、`AiRepository` 中 `getAllApiConfigs().first()` 的停用配置兜底；`HomeViewModel` 只暴露启用配置。UI 文案同步为“搜索对话与消息内容...”“搜索对话、消息内容或模型”。

### 输入框与滚动代码审核

只做有明确收益且可验证的清理：IME 可见性查询由 `EchoNativeTextField` 两处 + `ChatInputComponents` 一处合并为 `isImeVisibleNow(view, fallback)`；两个 `LaunchedEffect(isGenerating)` 合并为一个；`isInputExpanded` 与 `customInputHeightDp` 表达同一状态，改为派生值并删除 6 处同步赋值；删除仅测试引用、生产路径未使用的 `hasNewUserMessage` 及其测试。

### 验证与发布

新增 26 项测试：`ConversationSearchTest` 13 项（分词、AND、排序、片段、高亮、emoji 边界）、`MessageSearchDaoTest` 3 项（真实 SQLite：AND 语义、隐藏对话排除、大小写折叠与空词）、`HomeNavigationTest` 新增 1 项（配置页新建 / 编辑路由与参数解析）、`AuxiliaryModelPolicyTest` 7 项（停用配置跳过、停用模型回退、自由模型名保留）等。套件 88 → 92，总数 1,059 → 1,085。

最终冻结验收 `20261109-022755-694`：脚本 / Gradle 退出 0，453.334 秒；92 套件 / 1,085 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，6 分 16 秒。

`Echo-v2.8.30.apk` 25,489,173 字节，SHA256 `fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`；`com.aiassistant`、2.8.30/216、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 审计：446 条目且条目名集合与 2.8.29 完全一致，CRC 全部通过；变化 7 项——清单、版本控制信息、两个 baseline profile、`classes.dex`，以及两条 R8 重命名的 `kotlinx.coroutines` 服务描述符（`r4.b/r4.a` → `s4.b/s4.a`）。DEX 31,614 条字符串（+1,620 / -1,573，差异来自 R8 重编号），新增可读中文 18 条均为本版搜索、定位与配置页提示；`resources.arsc` 与 2.8.29 逐字节一致，186 张图片无变化；隐私扫描新增命中 0（仅有框架常量 `android@android.com` 与路由字符串 `/home/HomeViewModel`、`/home/RecentHomeStory`）。发布目录由 225 文件（224 APK）排他复制为 226 文件（225 APK），历史包名称 / 大小 / SHA256 均保留。

### 发布

版本提交 `526924dd5d6842601c4f714d4b976410bf72e765` 与 `v2.8.30` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.30 Release 为 Latest，唯一 APK 附件的 GitHub digest（`sha256:fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`）与大小 25,489,173 字节均与本机一致；直链与资产通道经本机代理下载返回 502 / Bad Gateway，未能完成独立下载复核（平台侧 digest 为服务端计算）。按仅保留最新版策略已删除远端旧 v2.8.29 Release / 标签；本机全部历史 APK 保留，本次新建并保留 v2.8.30 标签。核对发现 v2.8.25、v2.8.26、v2.8.27、v2.8.29 标签此前仅推送远端、本地从未创建，本次未补造。

设备边界：无连接设备，未验证安装、启动与贴底、搜索定位、配置页、输入法行为，验收步骤见 `release-notes/latest.md`。

## 2026-11-09 · 输入框点击时输入法闪烁修复（已随 2.8.30 发布）

基线 `main/a01f0dc`（已发布 2.8.29/215）；该修复随后随 2.8.30 一并发布（本条目记录当时状态）。Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

问题：用户反馈“在输入框输入时点击输入框，输入法会闪烁”。

根因（对照 Compose 1.6.8 源码逐条核对，非推测）：

1. `EchoNativeTextField` 的点击观察者此前只采样“点击前是否聚焦”，输入法可见性是在手势**之后**才读取。`TextFieldDecoratorModifier` 的点击手势（`TextFieldSelectionState.detectTextFieldTapGestures`）在 onTap 里先 `requestFocus()` 再 `showKeyboard()`，因此手势后读到的可见性已被它改过，判定不可靠。
2. 更关键的是 `reopenEditorKeyboard` 的旧判定：`restartFocus = 已聚焦 && !输入法可见`。输入法可见性来自窗口 Insets，在**显示 / 隐藏动画期间、悬浮输入法、以及 API < 30 的近似实现**（`WindowInsetsCompat.Impl20.getInsetsForType(Type.IME)` 用 `systemWindow.bottom > rootStable.bottom` 近似）都可能单帧读到“不可见”。一旦误判，就走 `clearFocus()` → `TextFieldDecoratorModifier.onFocusEvent` 的 `disposeInputSession()` → `TextInputServiceAndroid.stopInput()`（其状态机把 StopInput 同时置 `showKeyboard = false`，即**主动收起键盘**）→ 再 `requestFocus()` → `startInputSession()` 重新弹起。这就是“点一下输入框，输入法闪一下”。
3. 第三条独立路径：Compose 自己的点击手势每次点击已聚焦输入框都会 `requireKeyboardController().show()`，与我们的焦点事务无关；部分输入法对重复 `show()` 会重建输入视图，同样表现为闪一下。

临时修复方案：

1. 新增 `EditorGestureStart(focused, imeVisible)`，在 `awaitFirstDown`（Initial pass，早于输入框自身手势）**同时**采样聚焦与输入法可见性；`rememberEditorKeyboardRequest` 的请求签名由 `(Boolean) -> Unit` 改为 `(EditorGestureStart) -> Unit`，聊天输入栏拖拽手柄改读实时窗口 Insets（`imeVisibleNow()`）后传入。
2. 用 `EditorTapAction` 三态替换布尔 `restartFocus`：`AssistFocus`（手势前未聚焦，交给输入框自身手势建会话）、`RestartSession`（手势前已聚焦且输入法确实已收起，才清焦重建）、`Ignore`（手势前已聚焦且输入法仍在屏幕上，**完全不碰焦点、不 show()**）。`reopenEditorKeyboard` 对 `Ignore` 直接返回。
3. 新增 `ImeAwareKeyboardController`，只在 `EchoNativeTextField` 内部通过 `CompositionLocalProvider(LocalSoftwareKeyboardController provides ...)` 替换控制器：输入法确实可见时拦掉重复 `show()`，已收起时照常放行，`hide()` 不受影响。其它组件与隐藏键盘路径不变。

涉及文件：`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式。测试由 1,057 增至 1,059：新增 `tappingFocusedEditorWithVisibleImeNeverTouchesFocusOrKeyboard`、`keyboardControllerSkipsShowWhileImeIsVisible`；`firstTapOnUnfocusedEditorNeverRestartsTheFreshInputSession` 改为覆盖三态判定；既有跨帧焦点、快捷重开、取消、失焦不弹键盘、已显示不重复重开等测试全部保留。

最终冻结验收 `20261109-001445-130`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，424.386 秒；88 套件 / 1,059 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

验收过程记录：同一验收前两次运行（`20261109-000144-532`、`20261109-001037-318`）均在 `ChatRetryRepositoryTest.acceptingAutoCompressionPersistsTargetTierThenActuallyCallsSummaryModel` 超时失败（`withTimeout(5000)` 轮询 `pendingAutoTier`）。该用例为 Robolectric + 真实计时轮询的上下文压缩测试，不引用本次任何改动文件，单独运行该测试类通过，第三次全量运行通过；判定为既有计时敏感波动，未修改该测试、未放宽断言。

设备边界：当前无连接设备，无法复现或确认闪烁是否消失。需人工复验：打字过程中点击输入框定位光标、连续快速点击输入框、点击右上拖拽手柄、按返回隐藏键盘后再点击、发送后立即点击、切换会话后返回、切换输入法 / 表情面板。

## 2026-11-08 · 2.8.29 输入框“能唤出输入法但无法输入文字”修复（已发布）

基线 `main/81b23c1`；版本由 2.8.28/214 递增到 2.8.29/215；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。源码修复提交 `2852f2c`。

问题：用户反馈点击输入框偶现可唤出输入法但无法输入文字，2.8.28 安装包仍存在。核对 Compose 1.6.8 `BasicTextField2` 源码（`TextFieldDecoratorModifier.onFocusEvent` → `startInputSession`）确认：输入会话只在焦点**重新获得**时建立；IME 关闭 InputConnection 后（返回键收起键盘等）字段仍保持聚焦，旧会话已经结束且不会被重建。此时 `SoftwareKeyboardController.show()` 只能唤起没有活动连接的键盘，表现为“键盘出现但打不出字”，再点输入框也因“已聚焦”不会重建会话。

2.8.28 的“清焦后重建”方向正确，但触发条件取的是事件尾部状态：`EchoNativeTextField` 的点击观察者在 `PointerEventPass.Final` 才发起请求，此时输入框自身手势（Main pass）已请求焦点并启动会话，`isFocused()` 由 false 变 true，于是**首次点击**就走进 `clearFocus → requestFocus` 分支，把刚建立的会话拆掉并依赖跨帧重建；重建不成功即留下“有键盘、无输入”的死连接。另外清焦后只等一帧就重新聚焦，焦点事务一旦被合并就观察不到失焦，`startInputSession` 不会再次执行。

临时修复方案：1）新增 `shouldRestartEditorFocus`，只有“手势开始前已聚焦、且输入法不可见”才重建会话；点击前未聚焦的首次点击由输入框自身 focus 请求建立会话，绝不再清焦。2）`EchoNativeTextField` 在 `awaitFirstDown`（Initial pass）读取点击前聚焦状态并传入键盘事务，`rememberEditorKeyboardRequest` 的请求改为 `(Boolean) -> Unit`，输入框右上拖拽手柄传实时 `inputFocused`。3）`reopenEditorKeyboard` 按焦点事务的实际结果推进：清焦后最多 3 帧确认 `isFocused()` 真的变 false（未观察到失焦即放弃，不重新聚焦、不弹键盘），重新聚焦后最多 3 帧确认聚焦，焦点确认后才在输入法仍不可见时补 `show()`。

涉及文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式。新增 2 项回归（首次点击不清焦、失焦未被观察时放弃），既有跨帧焦点、快捷重开、取消、失焦不弹键盘、已显示不重复重开等测试全部保留，测试总数 1,055 → 1,057。

最终冻结验收 `20261108-213912-107`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，574.434 秒；88 套件 / 1,057 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon --build-cache` 退出 0，5 分 28 秒；`Echo-v2.8.29.apk` 25,489,177 字节，SHA256 `dd2c2bfbf06f4c93c938f798667262342d805306c24c1dc1651d7a2b814c6e9e`；`com.aiassistant`、2.8.29/215、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版连续，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目结构不变（无新增 / 移除），`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex` 共 5 项 CRC 变化；`classes.dex` 7,109,760 字节，31,573 条 DEX 字符串（新增 11 / 移除 9，可读差异仅版本号 2.8.29 与 UA，另 9 条为 R8 重命名的类型描述符）；`resources.arsc` 逐字节不变，186 张图片集合与内容一致；对本机用户名、邮箱、私有 IP、手机号与仓库账号模式扫描新增命中 0（仅继承 2 条 `/home/...` 路由字符串与 1 条库内置占位邮箱 `android@android.com`，均非用户数据）。发布目录排他复制：原 224 文件（223 APK）名称 / 大小 / SHA256 全部保留，复制后 225 文件（224 APK），源包与副本 SHA256 一致。

发布结果：版本提交 `097775d73cd835bd687586ee21a3a263ad8cff9a`（含源码修复 `2852f2c`）与 annotated 标签 `v2.8.29` 已推送，push 均退出 0；`git ls-remote` 核验 main 与 peeled 标签均指向该提交。GitHub Release Echo 2.8.29 为 Latest，唯一附件 `Echo-v2.8.29.apk`，GitHub digest `sha256:dd2c2bfb…` 与本机一致；`gh release download` 资产通道复核 25,489,177 字节、SHA256 一致，正文与提交的 `release-notes/latest.md` 逐字一致。按仅保留最新版策略删除远端旧 v2.8.28 Release 与远端标签，远端仅剩 v2.8.29；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备，无法复现“偶现无法输入”或确认修复后的输入法行为。需人工复验：首次点击输入、按返回隐藏键盘后再点、发送后立即点击、快速连续点击输入区、切换会话后返回、切换输入法 / 表情面板，以及模型回复 / 系统提示词编辑器与首页搜索框。若仍出现，请记录输入法名称 / 版本与操作序列。

## 2026-11-07 · 2.8.28 输入框偶发无法输入修复（已发布）

基线 `main/f79d291`；版本由 2.8.27/213 递增到 2.8.28/214；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

问题：用户反馈输入框偶现无法输入。复核后发现键盘重开事务存在焦点状态竞态：`rememberEditorKeyboardRequest` 通过 `rememberUpdatedState` 保存组合快照中的 `focused` 与 `isImeVisible`；系统收起 IME 后点击输入框时，事务先 `clearFocus`，跨帧再 `requestFocus`，但随后用于确认的 `isFocused()` 仍可能读到旧的组合快照（false），于是跳过 `showKeyboard()`；同理，组合快照中的 IME 可见性也可能滞后，导致 2.8.27 新增的“已聚焦且已显示则跳过”判断误判。表现为输入框看似有焦点但键盘不再弹出、无法继续输入。

临时修复方案：`rememberEditorKeyboardRequest` 改为接收实时焦点读取 lambda（`ChatInputBar` 传 `{ inputFocused }`，`EchoNativeTextField` 传 `{ focused }`），不再使用组合快照布尔值；IME 可见性改为通过 `ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime())` 查询实时系统 Insets，查询失败才回退到组合状态；`reopenEditorKeyboard` 在 `requestFocus` 后最多再等待两帧确认焦点落地，避免慢设备上一帧未完成重组就放弃唤起。已有的“已聚焦且输入法已显示不重复重开”保护保留，消除重复 `requestFocus` 造成的闪烁。2.8.27 的编辑窗口固定形状（编辑器 14dp、输入框 / 首页搜索 22dp、代码块 10dp）随本版继续保留。

涉及文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`、`app/build.gradle.kts`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式。新增回归 1 项（`keyboardReopenWaitsForFocusToSettleAcrossFrames`），测试总数由 1,054 增至 1,055；快捷重开、取消、失焦不弹键盘、已显示不重复重开等既有测试全部保留。

最终冻结验收 `20261107-001738-718`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，517.513 秒；88 套件 / 1,055 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon` 退出 0，4 分 12 秒；`Echo-v2.8.28.apk` 25,489,177 字节，SHA256 `a56839e2f4f7de9a5ae4cbe91d82c6b81f4c6e8da7daddb85c5054ed4c22b5d8`；`com.aiassistant`、2.8.28/214、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。

APK 审计：446 个 ZIP 条目结构不变，`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex` 共 5 项 CRC 变化；`classes.dex` 7,108,980 字节（较上版 +708），可读差异仅版本号 2.8.28 与 UA，无新增可读文案；`resources.arsc` 与 186 张图片不变；对本机用户名路径、邮箱、私有 IP、手机号与仓库账号模式的 DEX 扫描命中 0。发布目录排他复制：原 223 文件（222 APK）保留，复制后 224 文件（223 APK）。

发布结果：版本提交 `5c428fab21989c5377343542b8919d6e4cb7fb08` 与 annotated 标签 `v2.8.28` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签均指向该提交。GitHub Release Echo 2.8.28 为 Latest，唯一附件 `Echo-v2.8.28.apk`，GitHub digest `sha256:a56839e2…b5d8` 与本机一致；`gh release download` 资产通道复核 25,489,177 字节、SHA256 一致，正文与提交的 `release-notes/latest.md` 一致（仅平台尾部换行）。按仅保留最新版策略删除远端旧 v2.8.27 Release 与远端标签，远端仅剩 v2.8.28；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备，无法复现“偶现无法输入”或确认修复后的输入法行为。需人工复验：正常点击输入、按返回隐藏键盘后再次点击、发送后立即点击、快速连续点击输入区、切换会话后返回、切换输入法 / 表情面板；并确认 2.8.27 的编辑器 / 搜索框 / 代码块固定形状。若仍出现无法输入或闪烁，请记录输入法名称 / 版本与操作序列。

## 2026-11-06 · 2.8.27 编辑窗口形状还原、内容形状统一与输入法防重复唤起（已发布）

基线 `main/7186073`；版本由 2.8.26/212 递增到 2.8.27/213；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

需求一（编辑模型回复窗口形状）：用户反馈“编辑模型回复”窗口形状被错误修改。根因为 v2.8.19 主题提交 `9febfaf` 将 `EchoScrollableTextEditor` 的固定 `RoundedCornerShape(14.dp)` 替换为主题控件形状 `EchoGlassControlShape`，该编辑器同时用于编辑模型回复、编辑用户消息与系统提示词窗口，玻璃主题下因此变成全胶囊，平面主题下则被压成 3–8dp 小圆角。现恢复 14dp 固定圆角。

需求二（复核所有误改位置并统一）：对照 `9febfaf` 的形状替换逐项复核，确认同一批“内容 / 输入类固定形状”被误并入通用控件形状的还有：首页搜索框（原 22dp，编辑模型回复之外的另一输入容器）与 Markdown 代码块（原 10dp，带顶部栏的代码块被拉成胶囊）。对话输入框（原 22dp）已在 2.8.26 修复。临时方案：在 `EchoTokens.Radius` 增加固定内容形状令牌 `shapeInput = 22dp`、`shapeEditor = 14dp`、`shapeCodeBlock = 10dp`，分别用于对话输入框、首页搜索框、`EchoScrollableTextEditor` 与代码块；这些形状不再随主题预设变化。通用按钮、FAB 与首页主行动按钮仍按主题控件圆角适配，属主题设计范围，不恢复。

需求三（输入法偶现闪烁排查）：静态复核所有焦点与输入法调用，文字变更路径（`TextFieldState` → `onValueChange` → 父状态）没有调用 `requestFocus`、`clearFocus`、`keyboard.show()` 或 `keyboard.hide()`；输入栏重组由 `key(conversationId)` 固定，输入区 `AnimatedContent` 只随隐藏状态切换，打字本身不会触发。唯一可能由应用侧造成重复显示的是每次点击输入区（含点击定位光标）都会执行 `requestFocus + show`，即使输入框已聚焦且输入法已显示；部分输入法对重复 `show()` 可能表现为闪一下。已在 `reopenEditorKeyboard` 增加“已聚焦且 `isImeVisible` 为真时直接返回”的保护，并新增回归测试。纯文字输入、无点击时的闪烁在应用代码中未找到触发点，无法在无设备环境复现，报告为更可能来自系统输入法、设备窗口动画或 Compose 1.6.8 实验性 `BasicTextField2` 的设备差异，需真机复现与输入法日志进一步确认。

涉及文件：`ui/theme/EchoDesignTokens.kt`、`ui/components/EchoScrollableTextEditor.kt`、`ui/components/markdown/SyntaxHighlighter.kt`、`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`ui/screens/home/HomeScreen.kt`、`UiPolishRegressionTest.kt`、`app/build.gradle.kts`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式；测试由 1,053 增至 1,054。

最终冻结验收 `20261106-231321-141`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，435.416 秒；88 套件 / 1,054 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon` 退出 0，5 分 10 秒；`Echo-v2.8.27.apk` 25,489,177 字节，SHA256 `9abdc71f5a8424a5b45aa3fd05ab1095edb3933b04af9b0b92432d4e0fd0e950`；`com.aiassistant`、2.8.27/213、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。

APK 审计：446 个 ZIP 条目结构不变，仅 `AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`classes.dex` 4 项 CRC 变化；`classes.dex` 7,108,272 字节（较上版 +312），可读差异仅版本号 2.8.27 与 UA，无新增可读文案；`resources.arsc` 与 186 张图片不变；对本机用户名路径、邮箱、私有 IP、手机号与仓库账号模式的 DEX 扫描命中 0。发布目录排他复制：原 222 文件（221 APK）保留，复制后 223 文件（222 APK）。

发布结果：版本提交 `cdeff252dc65161443cca3777c328e732d66aa53` 与 annotated 标签 `v2.8.27` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签均指向该提交。GitHub Release Echo 2.8.27 为 Latest，唯一附件 `Echo-v2.8.27.apk`，GitHub digest `sha256:9abdc71f…e950` 与本机一致；`gh release download` 资产通道复核 25,489,177 字节、SHA256 一致，正文与提交的 `release-notes/latest.md` 一致（仅平台尾部换行）。按仅保留最新版策略删除远端旧 v2.8.26 Release 与远端标签，远端仅剩 v2.8.27；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备。“编辑模型回复 / 用户消息 / 系统提示词”编辑器、首页搜索框与代码块形状无法实机目视；输入法闪烁无法复现。需人工确认上述窗口为 14dp / 22dp / 10dp 圆角矩形，通用胶囊按钮不变；若输入法闪烁仍出现，请记录发生场景（纯打字 / 点击定位光标 / 切换表情或候选栏）与输入法版本，以便进一步定位。

## 2026-11-06 · 2.8.26 深色模式文字颜色与输入框形状还原（已发布）

基线 `main/72a2c39`；版本由 2.8.25/211 递增到 2.8.26/212；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

需求一（深色模式黑字）：用户反馈深色模式下首页及部分页面部分文字仍为黑色，可读性差。根因两层：v2.8.19 主题提交 `9febfaf` 将根 `Surface` 从 `MaterialTheme.colorScheme.background` 改为 `Color.Transparent`，而 Compose 的 `LocalContentColor` 默认是黑色，透明容器无法派生内容色；首页、历史、文件夹、创作工作室、角色 / 场景编辑、记忆管理及故事工作台等透明 `Scaffold` 未显式指定 `contentColor`，其 `contentColorFor(Transparent)` 为 `Color.Unspecified`，未单独指定颜色的文字（例如首页会话标题）因此按黑色绘制。临时方案：根 `Surface` 显式提供 `onBackground`；上述透明 `Scaffold` 全部补充 `contentColor = MaterialTheme.colorScheme.onBackground`，聊天页已有该设置保持不变。仅修复颜色传播，不改布局、字号、配色值或任何业务逻辑。

需求二（输入框形状）：`ChatInputBar` 的 `inputShape` 在主题改造中由原始 `RoundedCornerShape(22.dp)` 改为 `EchoGlassControlShape`（玻璃主题为全胶囊，平面主题为 3–8dp 小圆角），与用户预期不符。现恢复为 `RoundedCornerShape(22.dp)`，输入框右上拖拽手柄的 22dp 同心圆角基准随之重新吻合；其他控件继续使用主题形状，不受影响。

涉及文件：`MainActivity.kt`、`HomeScreen.kt`、`HistoryScreen.kt`、`FolderManagerScreen.kt`、`CharacterEditorScreen.kt`、`NewRoleplaySessionScreen.kt`、`RoleplayMemoryScreen.kt`、`RoleplayStudioScreen.kt`、`ScenarioEditorScreen.kt`、`StoryUnifiedSettingsDialog.kt`、`ChatInputComponents.kt`、`app/build.gradle.kts`。不新增依赖，不改 Room schema、API 地址、请求协议、消息格式或备份格式；本轮无新增测试，既有 1,053 项全部保留并通过。

最终冻结验收 `20261106-172737-879`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，481.276 秒；88 套件 / 1,053 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon` 首次 BUILD SUCCESSFUL（8 分 10 秒），复核增量 23 秒、退出 0；`Echo-v2.8.26.apk` 25,489,177 字节，SHA256 `154aa64a8d1c7b774b66630d4e4b082a9d80d423ff9879544977561f5ea6c9dc`；`com.aiassistant`、2.8.26/212、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。

APK 审计：446 个 ZIP 条目结构不变，仅 `AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`classes.dex` 4 项 CRC 变化；`classes.dex` 7,107,960 字节（较上版 +204），可读差异仅版本号 2.8.26 与 UA，无新增可读文案；`resources.arsc` 与 186 张图片逐字节 / CRC 不变；对本机用户名路径、邮箱、私有 IP、手机号与仓库账号模式的 DEX 扫描命中 0。发布目录排他复制：原 221 文件（220 APK）名称 / 大小全部保留，复制后 222 文件（221 APK）。

发布结果：版本提交 `1aa0dda682fd65fcb6cf8f931d23b2221adb3fc6` 与 annotated 标签 `v2.8.26` 已推送，push 退出 0；`git ls-remote origin main refs/tags/v2.8.26` 核验 main 与 peeled 标签均指向该提交。GitHub Release Echo 2.8.26 为 Latest，唯一附件 `Echo-v2.8.26.apk`，GitHub digest `sha256:154aa64a…c9dc` 与本机一致；`gh release download` 资产通道复核 25,489,177 字节、SHA256 一致，正文与提交的 `release-notes/latest.md` 一致（仅平台尾部换行）。按仅保留最新版策略删除远端旧 v2.8.25 Release 与远端标签，远端仅剩 v2.8.26；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备，未验证安装启动与深色模式视觉。需人工在深色模式确认首页会话标题 / 说明、历史、文件夹、创作工作室、角色与场景编辑、记忆管理及故事工作台文字均为浅色且可读；确认对话输入框恢复 22dp 圆角矩形，发送、搜索、思考等胶囊按钮形状不变。

## 2026-11-01 · 2.8.25 备份导入容错与宽屏内容列适配（已发布）

基线 `main/33f6cbd`；版本由 2.8.24/210 递增到 2.8.25/211；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。

需求一（备份导入）：2.8.24 流式恢复上线后，用户导入同一份 ZIP 备份提示“备份关联缺失”而无法完成。根因为数据本身含失效引用：删除 API 配置时只删除配置行，`api_usage_stats.apiConfigId`、`selected_models.apiConfigId`、`conversations.folderId` 等列没有外键约束，旧行保留悬空 ID；导出原样写入，导入的严格引用校验据此中止整单。此前版本在 OOM 阶段即崩溃，从未走到该校验，故该问题在本轮才显形。临时方案：严格校验优先，仅当失败原因为“备份关联缺失”时回滚后以容错模式重试一次；可空列置空并计数，NOT NULL 列的派生行（使用统计、已选模型、分支等）跳过并计数，成功提示列出清理数量与字段；结构损坏、必需引用缺失、`conversations.apiConfigId` 无可用 API 仍明确失败，不产生孤立数据。

需求二（平板 / 模拟器排版）：主页面内容列原无最大宽度，宽屏下整行拉伸。临时方案：新增 `EchoAdaptiveLayout`，按窗口宽度分级（<600 / 600–839 / ≥840dp）并以 `echoContentInset(base, maxContentWidth)` 计算对称留白，手机保持原留白，宽屏把多余宽度转为居中留白；设置页 12dp 基准、列宽 ≤720dp，首页 / 历史 / 文件夹 16dp 基准、列宽 ≤720dp，聊天页消息列与输入栏共用 900dp 内容列（`ChatInputBar` 新增 `horizontalInset` 参数，避免“消息收窄、输入框仍满屏”）。弹窗已有宽度上限、气泡已有 720dp 限制、≥720dp 故事侧栏逻辑均未改动。

涉及文件：`utils/BackupGraphStore.kt`、`utils/BackupManager.kt`、`ui/screens/settings/SettingsSecurityAndBackupTab.kt`、`ui/components/EchoAdaptiveLayout.kt`（新增）、`ui/screens/settings/SettingsScreen.kt`、`ui/screens/home/HomeScreen.kt`、`ui/screens/home/FolderManagerScreen.kt`、`ui/screens/history/HistoryScreen.kt`、`ui/screens/chat/ChatScreen.kt`、`ui/screens/chat/ChatInputComponents.kt`、`app/build.gradle.kts`；测试 `BackupGraphStoreTest.kt`、`UiPolishRegressionTest.kt`。不新增依赖，不改 Room schema、API 地址、消息格式或备份文件格式。

新增回归 4 项：悬空可空引用在严格模式整单回滚、容错模式置空且会话与消息保留；悬空 NOT NULL 引用在容错模式跳过该行、外键检查通过；内容列留白的宽度分级与对称性；Compose 实际测量留白对称且与窗口宽度一致。既有导入、旧版兼容、注入校验与 UI 回归全部保留并通过。

最终源码冻结验收 `20261101-104659-583`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，509.388 秒；88 套件 / 1,053 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon` 退出 0，339 秒；`Echo-v2.8.25.apk` 25,489,177 字节，SHA256 `730079c6aa1c159c08d3b3535524189db84fb210be3c87c79b2bd764f8426aad`；`com.aiassistant`、2.8.25/211、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 验证退出 0（v1 false / v2 true），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。

APK 审计：446 个 ZIP 条目 CRC 全通过；`classes.dex` 字符串池 31,571 条（较 2.8.24 新增 33 / 移除 16），新增 8 条可读中文均为导入容错提示与版本号，新增 25 条非中文为 R8 类型描述符、日志标签与构建元数据，未出现联系方式、私有地址、本机路径或凭据模式；`resources.arsc` 与上一版逐字节一致（新增资源字符串 0）；186 张图片名称与 CRC 全部一致。发布目录排他复制：复制前 220 文件（219 APK）名称 / 大小全部保留，复制后 221 文件（220 APK）。

发布结果：待推送的三个提交（`9f615d0` 容错导入、`b83178b` 宽屏排版、`a8b83a3` 版本递增）与 annotated 标签 `v2.8.25` 已推送，push 退出 0；推送时 `git ls-remote` 核验 main 与 peeled 标签同指 `a8b83a3`，其后发布记录提交 `b8bdfbb` 已推送，远端 main 以最新发布记录提交为准（`git ls-remote origin main` 可复核），标签 `v2.8.25` 始终指向版本提交 `a8b83a3`。GitHub Release Echo v2.8.25 为 Latest，唯一附件 `Echo-v2.8.25.apk`，GitHub digest 为 `sha256:730079c6…26aad` 与本机一致，正文与 `release-notes/latest.md` 一致。匿名浏览器直链在本机经本地代理返回 502（代理侧问题，非 Release 故障），改用 GitHub API 资产通道 `gh release download` 核验：25,489,177 字节、SHA256 一致。按仅保留最新版策略删除远端旧 v2.8.24 Release 与远端标签，远端仅剩 v2.8.25；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备，未验证安装启动、真实备份导入与平板视觉。需人工复验：此前报“备份关联缺失”的备份应导入成功并列出清理项；普通备份与单对话备份行为不变；在平板 / 模拟器检查设置、首页、历史、文件夹、聊天的内容列居中，手机布局与上一版一致。

## 2026-11-01 · 2.8.24 大备份导入流式恢复与预检（已发布）

基线 `main/6e9db7e`；版本由 2.8.23/209 递增到 2.8.24/210；Room v37 / 20 个实体不变。原有未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。本轮只修改当前仓库源码、测试与文档。

用户问题：在 Windows 端 Android 运行环境（应用宝电脑版 / Androws）安装 2.8.23 后，选中备份文件导入即崩溃，普通页面可正常打开。宿主日志 `Androws.log` 记录三次相同的 `java.lang.OutOfMemoryError`（02:06:08、02:07:22、02:23:23），均为 `Failed to allocate a 134250504 byte allocation`，`growth limit 201326592`（192 MiB）。堆栈经仓库 `mapping.txt` 反混淆：`StringWriter.write → kotlin.io.TextStreamsKt.readText → kotlin.io.FilesKt.readText → BackupManager.restoreBackup`，映射区间对应源码第 120 行 `snapshot.readText(Charsets.UTF_8)`。

临时实施方案与根因：恢复时把整份 `snapshot.json` 读成单个 String，`StringWriter` 容量增长到约 6710 万字符后需一次 128 MB 连续分配，在 192 MiB 堆上必然失败；随后 `JsonParser.parseString` 还会构建完整树，二次放大。写入侧 `writeFullSnapshot` 本是逐行流式（注释明确“never a whole-database JSON tree/string”），读取侧却整体读入，属设计不对称；`OutOfMemoryError` 是 `Error`，原 `catch (e: Exception)` 无法兜底，因此表现为进程崩溃而非“导入失败”提示。按用户确认实施 A+B：A 流式恢复，B 预检与真实失败原因。

A 实现：`BackupGraphStore` 新增 `restoreStream(database, openReader)`，用 `JsonReader` 两遍顺序读取同一文件——第一遍经 `CountingReader` 只解析 `id`、`_uuid`、注入关系与 API/标签自然键，其余字段 `skipValue` 不分配；第二遍逐行 `Gson.fromJson` 后写入。ID 分配仍先于写入，保证前向引用与环可翻译；会话取消/join 保持在事务外，避免与生成协程的写库死锁。原 `restore()` 的逐行默认字段补齐、引用映射、`variantGroupId` 改写、内嵌角色/场景改写、`apiKey` 处理、目标端陈余行清理与外键检查抽成共享函数，整树入口（旧格式转换与测试）与流式入口复用同一语义。身份映射在每个表分配后立即释放，内存只与行数线性相关。未知表名按前向兼容跳过，不再因新版本多出的表拒绝导入。

B 实现：`guardSnapshot(snapshotBytes, availableHeap)` 纯函数按 ZIP 中央目录的未压缩大小（解压前读取，不落盘）与可用堆判定，超限返回具体原因；扫描时记录单行峰值，`requireRowsFitHeap` 在写入前拒绝“单行超大”的备份而非触发 OOM；`restoreBackup` / `restoreBackupFromUri` 返回 `RestoreResult.Success / Failure(message)`，导入与备份列表恢复的 Snackbar 显示真实原因（过大、内存不足、文件不存在、未找到可导入数据、需先配置 API 等）。

涉及文件：`app/src/main/java/com/aiassistant/utils/BackupGraphStore.kt`、`utils/BackupManager.kt`、`ui/screens/settings/SettingsSecurityAndBackupTab.kt`、`AiAssistantApp.kt`、`app/build.gradle.kts`；测试 `app/src/test/java/com/aiassistant/BackupGraphStoreTest.kt`。不新增依赖，不改 Room schema、数据库版本、API 地址、消息格式或备份文件格式；导出与单对话备份链路未改。

新增回归：约 3.3 MB 快照（1201 行 + 1.5 MB 单行内容）连续导入两次后行数、正文、`messageCount` 与外键一致；`complete=false` 的快照在写库前被拒绝且本地数据不变；`guardSnapshot` 对空文件、超限体积、低可用堆与正常输入的边界。既有重复 ID / 重复身份、引用缺失回滚、旧版单对话兼容、注入目标校验、分支与世界书重映射测试全部保留并通过。

最终源码冻结验收 `20261101-025055-996`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，631.915 秒；88 套件 / 1,049 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致；`git diff --check` 退出 0。

Release `assembleRelease --no-daemon` 退出 0，386 秒；`Echo-v2.8.24.apk` 25,489,173 字节，SHA256 `70d92de1794243970cb654246dbdebfd4d0cd1fe5c50254a215ebd17c388ad86`；`com.aiassistant`、2.8.24/210、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 验证退出 0（v1 false / v2 true），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。

APK 审计：446 个 ZIP 条目 CRC 全通过；`classes.dex` 字符串池 31,554 条，较 2.8.23 新增 60 / 移除 28；新增可读中文 16 条全部为本轮预检、失败原因与版本号文案，新增非中文 44 条为 R8 类型描述符、日志标签与构建元数据，未出现联系方式、私有地址、本机路径或凭据模式；`resources.arsc` 与上一版逐字节一致，新增资源字符串 0；186 张图片名称与 CRC 全部一致。发布目录排他复制：复制前 220 文件（219 APK）名称 / 大小全部保留，复制后 221 文件（220 APK），未覆盖或删除任何历史包。

发布结果：版本提交 `fad54d49576d0900fa6bcfa455e52cc89937f6b4` 与 annotated 标签 `v2.8.24` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签均指向该提交。GitHub Release Echo v2.8.24 为 Latest，唯一附件 `Echo-v2.8.24.apk`，GitHub digest 与本机 SHA256 一致；匿名直链下载退出 0，25,489,173 字节且 SHA256 一致。按仅保留最新版策略删除远端旧 v2.8.23 Release 与远端标签，远端仅剩 v2.8.24；本机历史标签与全部历史 APK 保留。

设备边界：当前无连接设备，未验证安装启动与真实导入。需人工用此前崩溃的大备份（约 60 MB 以上）复验导入完成、对话与附件完整、重启后设置加载，并回归单对话备份、旧版备份与普通小备份。

## 2026-10-31 · 2.8.23 三套全场景主题与文字选择滚动优化（已发布）

基线 `main/90df051`；版本由 2.8.22/208 递增到 2.8.23/209；Room v37 / 20 个实体不变。原有未跟踪 `.playwright-cli/`、`deepseek.png` 保留并排除，不读取 `APP改进\`。本轮只修改当前仓库源码与测试。

用户三项需求：确认拾页 / 声呐 / 构型三套主题在全场景的适配；正式加入主题选择；在既有“过快→过慢”修复基础上继续优化文字选择拖动的自动滚动。前序预览不是设备截图，本轮将预览中的纸张、深空网格与切角、几何硬投影落实为真实 Compose token 和共享组件行为。

临时实施方案与根因：原主题系统已有统一 `ColorScheme`、`EchoThemeStyle`、`Typography` 和 `EchoGlassCard / EchoHaze / EchoControls` 出口，但材质只支持纸张，形状只支持统一圆角；本轮扩展 `EchoSurfacePattern`、`cutCorners`、`hardShadow`、`strongOutline` 与 FOLIO 纸材，由全局 theme 生成 Material Shapes / Typography，首页、聊天、设置、历史、统计、文件夹、角色编辑、世界书和共享弹窗 / 菜单 / 输入 / Markdown 使用同一语义出口。声呐在角色页无自绘背景时由应用根背景提供网格，相关 Scaffold 使用透明容器；构型对共享卡片、按钮、筛选边框和菜单使用粗描边与偏置硬投影；拾页使用纸纤维、低圆角、文学字体与普通段落首行缩进。

滚动根因：共享 `editorSelectionScrollStep` 将远距离速度钳制在 88dp/s，输入框、模型回复编辑、用户消息编辑和提示词编辑都复用它，因此用户感觉“修复后过慢”。本轮保持近边缘的精细位移、密度换算、50ms 卡帧上限和 100ms 空闲释放，将速度曲线调整为 48dp/s 基线 + 0.8 × 距离，远距离上限 144dp/s；没有改成瞬移或固定长步长。

涉及源码：`PersonalizationManager.kt`、`Theme.kt`、`EchoThemeStyle.kt`、`Type.kt`、`EchoPaperTexture.kt`、`MainActivity.kt`；共享 `EchoGlassCard.kt`、`EchoHaze.kt`、`EchoControls.kt`、`EchoScrollableTextEditor.kt`、`EditorInteractionPolicy.kt`、`MarkdownText.kt`、`markdown/SyntaxHighlighter.kt`；页面 `HomeScreen.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、`ChatMessageComponents.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`、`FolderManagerScreen.kt`、`RoleplayStudioScreen.kt`、`RoleplayMemoryScreen.kt`、`CharacterEditorScreen.kt`、`ScenarioEditorScreen.kt`、`NewRoleplaySessionScreen.kt`；测试 `RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`；版本配置 `app/build.gradle.kts`。不新增依赖，不修改 API 地址、密钥、模型、消息格式或数据库。

主题兼容性证据：三套预设均可 sanitize / SharedPreferences 持久化；浅色和深色都覆盖 background / surface / container / outline / inverse 与主、次、第三容器、错误角色，正文、辅助文字和状态容器对比度以单元测试校验 ≥4.5:1。声呐切角、构型硬投影、拾页纸纹和三种 Typography 均有 token 断言；Robolectric 以真实 Compose 组合渲染三套主题 × 明暗，共 6 张共享组件矩阵，包含卡片、按钮、筛选、Markdown、输入编辑器和背景材质，逐张 >80 种颜色且人工检查未发现裁切 / 重叠。浏览器样稿不作为设备验收，仍保留在预览目录之外，不进入 APK。

滚动验证：先冻结新契约运行旧实现，失败信息为远距离每帧 1.4666667dp（88dp/s），目标 2.4dp（144dp/s），确认可复现；修复后覆盖正反向、density 缩放、短距离不越过剩余距离、NaN、50ms 卡帧和 30/60fps 线性，并保留“选区高频更新仍滚动、空闲释放锁、手动滚动不取消观察、后续选区继续限速”既有测试。

最终源码冻结验收 `20261031-230059-368`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，583.941 秒；88 套件 / 1,046 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入前后哈希一致。`git diff --check` 退出 0。

Release `assembleRelease --no-daemon --build-cache` 退出 0，454 秒；`Echo-v2.8.23.apk` 25,472,793 字节，SHA256 `0c192a5543948a34a91390c1aa4bb037b7622d45f5cd6212b8daf5b6eefa257d`；`com.aiassistant`、2.8.23/209、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**，与上一版连续。 完整 APK 审计：446 个 ZIP 条目 CRC 全通过，31,516 条 DEX 字符串、8,072 条资源值为本轮解析口径、39,559 条合计；24 条新增可读 DEX 字符串（其余为 R8 类型 / 布局结构标识）逐条人工复核，无用户路径、邮箱、私有 IP、Bearer / OpenAI / GitHub 凭据；新增资源字符串 0。186 张图片（179 个唯一内容哈希）与 2.8.22 内容和数量完全一致。排他复制退出 0：新增前发布目录 219 个文件（218 APK），复制后 220 个文件（219 APK），新包未覆盖历史包。

设备边界：`adb devices` 无连接设备，未验证安装启动、主题字体 / 动态材质、输入法触控或真实服务商。需人工在设置 → 外观检查三套主题与明暗切换、重启持久化、首页 / 对话 / 设置 / 历史 / 统计 / 文件夹 / 创作及弹窗菜单的对比与交互，并重点拖选长文本验证滚动速度、松手停止和手动滚动。

发布结果：版本提交 `9febfaf3eef17059c9d3a745aa242b0fffa99985` 与 annotated 标签 `v2.8.23` 已推送；`git ls-remote` 核验 main 和 peeled 标签均指向该提交，push 退出 0。GitHub Release Echo v2.8.23 已创建为 Latest，唯一附件 `Echo-v2.8.23.apk`，GitHub digest 与本机 SHA256 一致。匿名资产接口下载退出 0，25,472,793 字节且 SHA256 `0c192a5543948a34a91390c1aa4bb037b7622d45f5cd6212b8daf5b6eefa257d` 与本机一致；浏览器直链首次出现临时 502，随后以匿名 API 资产通道完成同摘要核验。Release 正文与 `release-notes/latest.md` 内容一致（仅平台返回尾随换行）。按仅保留最新版策略删除远端旧 v2.8.22 Release 和远端标签，远端仅剩 v2.8.23；本机标签和全部历史 APK 保留。

## 2026-10-28 · 2.8.22 流式输出开关与非流式兼容（已发布）

基线 `main/f886e43`；当前源码版本 2.8.22/208，Room v37 / 20 个实体不变。本轮直接核对当前仓库源码，不读取历史改进归档；原未跟踪内容保留且排除。用户确认同一服务商在其他客户端也返回 `PROXY_GENERATION_DISABLED: streamGenerateContent is not supported`，本轮按上游流式能力限制处理，不修改 API 地址、密钥、模型名称或用户现有配置。关闭流式可避开该调用方式，是否恢复取决于服务商是否继续支持非流式请求，尚无真实服务商验证。

临时实施方案：在“设置 → 模型失败与重试”顶部增加默认开启的全局“流式输出”开关，使用独立偏好键保存，避免其他设置页的旧草稿覆盖；只对新请求生效，同一逻辑请求的重试和备用 Key 保持开始时选定的输出方式。关闭后 OpenAI 兼容请求使用 `stream=false`、`Accept: application/json`，不发送 `stream_options`，等完整响应体返回后解析正文、思考、完成原因和用量；Anthropic 同样发送非流式请求，并完整解析 JSON 响应体中的正文 / 思考内容块、停止原因与缓存用量。消息保存、取消、变体与用量统计继续走原有流程。

关闭流式时同时禁止摘要、命名、翻译和辅助任务自动进入流式保底通道，避免后台请求再次触发服务商的流式限制；重新开启后恢复原有流式行为。首个有效回复的 120 秒等待边界保持，非流式需要等待完整回复，长推理可能触及该边界；本轮不扩大超时、不改请求地址或模型参数语义，无数据库迁移。

涉及文件：`app/build.gradle.kts`；`app/src/main/java/com/aiassistant/utils/PersonalizationManager.kt`、`ui/screens/settings/SettingsRetryControls.kt`、`SettingsScreen.kt`、`data/repository/AiRepository.kt`、`domain/model/Models.kt`；以及 `app/src/test/java/com/aiassistant/RetryPreferencesTest.kt`、`ChatRetryRepositoryTest.kt`。验证覆盖偏好默认值与持久化、旧表单不覆盖、双协议完整 JSON / 思考 / 用量保存、请求头与参数、流式恢复、取消、请求中切换以及辅助流式保底限制；以本轮最终验收实际结果为准。

首轮冻结验收 `20261028-112627-799`：标准 verify 退出 1，609.167 秒；88 套件 / 1,044 项测试中，新增非流式取消回归失败 1，其余 1,043 项通过，错误 / 跳过均 0。最终 Lint 任务未完成，不能记为通过。该回归暴露了真正的取消缺陷：主动 `Call.cancel()` 后 OkHttp 可能以 `Socket closed` 结束，旧错误识别把它当作网络错误继续重试。双协议异常出口现结合本次 `Call.isCanceled()` 规范化主动取消，保持传输异常和 `FirstTokenDeadline` 超时语义，不放宽测试或断言；修复后重新冻结，最终结果见本轮验证记录。

验证与构建结果：第二轮完整 verify `20261028-113832-743` 退出 0，454.714 秒；88 套件 / 1,044 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning，输入哈希一致。 `git diff --check` 在源码和文档冻结后退出 0。Release `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，Gradle 报告 8 分 20 秒；`Echo-v2.8.22.apk` 25,472,793 字节，SHA256 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`；`com.aiassistant`、2.8.22/208、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。 完整 APK 审计退出 0：446 个 ZIP 条目 CRC 全通过，31,486 条 DEX 字符串、10,624 条资源字符串、186 张图片，较 2.8.21 图片变更 0；新增 13 条记录 / 12 个唯一字符串逐条人工复核未决 0，基线 20 条既有候选复核未决 0。指定发布目录排他复制核验通过：新增包前 218 个文件（217 个 APK）名称 / 大小 / SHA256 全部保留，新增 `Echo-v2.8.22.apk` 未覆盖历史包。 版本提交 `4487fbf14ad82a1d026643fb49626add0d28d257` 与 `v2.8.22` 已推送，push 退出 0，远端版本标签已核验指向该版本提交。GitHub Release 已发布唯一附件 `Echo-v2.8.22.apk`，上传摘要及匿名下载 SHA256 均为 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`，publish 脚本退出 0，Release 正文与 `release-notes/latest.md` 一致。cleanup 退出 0，远端仅保留 v2.8.22，已撤下旧 v2.8.21 Release / 远端标签；本机历史标签和全部 APK 保留，原 218 个文件（217 个 APK）的名称 / 大小 / SHA256 均未改变。

上传前已核查完整 15 份暂存文件及提交 / 标签元数据：5 个候选均为公开链接、协议文案或 TEST-NET-1 合成测试夹具，人工复核全部通过，元数据未决 0；私有核查报告未上传。本轮发布后文档另行提交，提交与推送前须按变化后的完整候选再次核查。

设备与接口边界：当前无连接设备，未验证安装、启动、触控或真实服务商请求。人工需在上述设置入口关闭流式后重试原谷歌模型，确认完整回复可返回，再检查重新开启、重启持久化、等待期间取消、思考和用量显示；服务商若也禁用非流式，仍需其恢复上游服务。

## 2026-10-27 · 2.8.21 对话窗口层级与思考强度窗口修复（已发布）

基线为当前 `main/7e176ee`，版本递增为 2.8.21/207；Room v37、20 个实体不变。本轮只核对并修改当前仓库源码，未读取 `APP改进\`，原有未跟踪 `.playwright-cli/` 与 `deepseek.png` 保留且排除。

临时实施方案：统一窗口改造后，设定和时间线捕捉候选区由父级 `weight(1f)` 默认填满可用高度，短内容也占据约 440dp 审阅区，`Scaffold` 再把这段高度计入消息列表底部间距，造成窗口出现在页面上方、正文被抬升和页面上方空白。本轮新增 `ChatReviewPanelStack` 固定候选区 `weight(1f, fill=false)`，状态提示紧跟候选区，整个审阅栈继续由 `ChatReviewInputLayout` 锚在输入框上方并受可用高度上限约束；长内容只在候选正文内部滚动，短内容按自然高度收缩。

思考强度窗口从独立居中的 `EchoGlassDialog` 改为输入栏同一布局中的卡片，固定显示在输入框上方；卡片最大高度 220dp，正文可纵向滚动，删除重复的引导、档位长解释和接口说明，保留当前档位、滑杆和必要关闭操作。“深度思考强度”左侧改用 `BOT_ORB` 思考态动态 Bot 标识，继续遵守减弱动态设置与生命周期边界。

涉及文件：`app/src/main/java/com/aiassistant/ui/screens/chat/ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`，以及 `app/src/test/java/com/aiassistant/UiPolishRegressionTest.kt`。新增 6 项 Compose/Robolectric 几何回归，覆盖短候选自然收缩、440dp 长候选上限、小屏与高输入栏预算、无候选状态、真实设定与时间线双候选、长时间线内部滚动和真实思考强度卡片与输入框相邻。影响限于对话窗口布局和思考强度窗口展示，不改请求协议、模型参数语义、Room schema、消息数据格式或用户数据；数据库仍为 v37 / 20 个实体。

最终冻结验收 `20261027-150815-700`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，415.541 秒；88 个套件 / 1,034 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，验收输入哈希一致；`git diff --check` 退出 0。Release `assembleRelease --no-daemon --build-cache` 使用 `<本机可写缓存>`，退出 0，约 381 秒。候选 APK 为 2.8.21/207、25,472,793 字节、SHA256 `4a726ef1ee506a5292d50f92b4b38eea07933b177d05f905565f47730c2616b0`，`com.aiassistant`、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；aapt / apksigner v2 元数据校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 全通过，31,480 条 DEX 实际字符串 / 10,624 条资源字符串；16 个唯一新增字符串（17 条记录）逐项关联源码、DEX 类型 / 原型和 R8 构建结构复核，未决 0；186 张图片与已审 2.8.20 基线内容及元数据一致。排他复制退出 0，指定本机发布目录原 217 文件（216 APK）的名称 / 大小 / SHA256 保留，无覆盖或删除。 Git 提交 `0b6eeb12e2172101492c1e24b742949e27cf3647` 与 `v2.8.21` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致：Echo v2.8.21 Release。按仅保留最新版策略已撤下新仓库旧 v2.8.20 Release 与远端标签；本机标签和全部历史 APK 保留。未连接真机或模拟器；安装启动、输入法 / 触控、弹窗位置和动态视觉仍需人工验收。

## 2026-10-27 · 2.8.20 Bot 状态颜色渐变与误判修复（已发布）

基线 `main/572fcc7`；版本递增为 2.8.20/206，Room v37 / 20 个实体不变。只使用当前仓库源码，既有未跟踪目录和图片保留且排除；此前已提交的输入法重复唤起修复随包进入。

临时实施方案：暂停由主题主色直接切换到第三色，部分主题表现为黄变绿；正常解释中的错误关键词还可能触发失败色。保留主色 / 暂停色 / 错误色的状态含义，为 Bot 颜色接入约 500ms 渐变，跨流式落库交接保持当前颜色，中途重试从当前色接续；历史首次显示直接使用终态色，减弱动态即时落定。英文错误仅匹配独立错误开头，去掉冗余的全文停止 / 报错详情判错规则。

涉及 `EchoModelMark.kt`、`ChatMessageComponents.kt`、`ChatScreen.kt`、`MotionRoundTests.kt`、`ChatEnhancementsTest.kt`；新增 6 项领域回归，覆盖颜色中间帧、转向、交接、减弱动态和误判；构建配置只递增版本。影响限于模型标识颜色和错误识别，不改数据库、请求协议或用户数据格式；保留暂停 / 错误符号与姿态。颜色帧只在绘制阶段读取，避免驱动流式正文逐帧重组。

历史首次挂载直接显示终色；同轮布局切换或短暂离屏若尚未变完，则接续当前进度，不从头重播。前两轮验收分别因 Wrapper 默认缓存不可写、沙箱 Android 用户目录不可写而退出 1（0.341 秒 / 45.006 秒，均未执行测试）；本次进程设置 GRADLE_USER_HOME 并经审批使用实际本机环境后重新验收，未改源码。最终冻结验收 `20261027-132556-501`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，457.111 秒；88 套件 / 1,028 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。 Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，262.502 秒。`Echo-v2.8.20.apk`：25,472,793 字节，SHA256 `4c4a0ed4346a4441de0ab8d2412d0ec441b973c5c1377cd6dcc675b12d2b1173`；com.aiassistant、2.8.20/206、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。aapt / apksigner v2 校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上一版及项目 JKS 一致，Android Debug **非正式生产签名**。 完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 通过，31,550 条 DEX 实际字符串 / 10,624 条资源字符串、已知私人标记、签名块和图片元数据无未决项；45 个唯一新增字符串（46 条记录）逐条关联源码、DEX / R8 结构及公开构建元数据复核。186 张图片与已审 2.8.19 基线内容 / 元数据一致，changedImage 为 0。排他复制退出 0，指定本机发布目录原 216 个文件（215 APK）的名称 / 大小 / SHA256 均保留，无覆盖或删除。 Git 提交 `4062d2fd35b8a0dd18dc55c9f81db0f1b55ce319` 与 `v2.8.20` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致（历史 Release）。按仅保留最新版策略已撤下新仓库旧 v2.8.19 Release 与远端标签；本机标签和全部历史 APK 保留。未连接真机或模拟器，安装启动、真实接口及动态视觉仍需人工验收。

## 2026-10-27 · 输入法重复唤起与输入框稳定性修复（未发版）

基线 `main/2cbda81`；源码仍为 2.8.19/205、Room v37 / 20 个实体。原未跟踪 `.playwright-cli/` 与 `deepseek.png` 保留且不纳入本次候选。仅处理当前仓库，不读取历史改进归档，不构建 APK、不改版本或 Release。

临时实施方案与根因：系统收起 IME 后，原生编辑器可能仍有焦点；原实现直接重复 `requestFocus()` / `show()`，没有建立新的输入会话，也没有等待焦点事务生效。仅在同一事件里清焦再聚焦仍可能被 Compose 合并。本轮用可取消的 `EditorKeyboardRequest` 管理一次事务，在 IME 已隐藏而编辑器仍聚焦时先清焦，跨帧重新聚焦，再等待一帧并确认仍活跃 / 聚焦后唤起；正文在 Up 的 Final pass 后处理且不消费原生手势，右上手柄共享同一事务。快速重复点击取消旧请求；发送、排队、隐藏输入栏取消等待中的请求，隐藏同时清焦 / 收键盘。IME 可见性使用系统标志，覆盖零底部 inset 的悬浮键盘；会话输入区按 `conversationId` 隔离内部焦点、选区和滚动状态。

涉及文件：`app/src/main/java/com/aiassistant/ui/components/EchoNativeTextField.kt`、`app/src/main/java/com/aiassistant/ui/screens/chat/ChatInputComponents.kt`、`ChatScreen.kt`、`app/src/test/java/com/aiassistant/UiPolishRegressionTest.kt`，以及维护记录。共享消息 / 系统提示词编辑器也使用同一原生输入实现；不改文本持久化、协议、数据库或输入栏外观。

回归与审计：新增四项异步测试，覆盖连续重开时的跨帧顺序、两段等待中发送 / 隐藏取消、正文与手柄快速连点仅保留最后一次、失焦或不活跃时不弹键盘。复核父值回传 / 组合输入、外部替换、发送清空、附件 / 引用和排队路径，沿用既有领域测试。定向 `UiPolishRegressionTest` 已通过；最终冻结验收 `20261027-123806-583`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，总 359.106 秒；88 套件 / 1,022 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。

收敛记录：首轮完整验收 `20261027-123151-094` 退出 0（332.594 秒，88 套件 / 1,022 项测试），独立复审后补齐悬浮键盘高度回落、窗口失焦保护和帧调度让出，再次冻结执行上述最终验收。定向 `UiPolishRegressionTest` 共 30 项通过。未并行运行 Gradle、未在验收期间改源码、未删除测试或扩大 Lint 隔离。

隐私核查：本轮九个完整候选文件的源码、测试、文档、文件名和新增内容结合自动扫描 / 人工复核，38 个模式命中均为已逐项核对的历史公开链接 / 保留域名，新增隐私项和未决项为 0；暂存区与提交按完整 blob 复核，使用公共维护者元数据，只推本次 main 变更。无新增图片 / 二进制附件，本机配置、签名、用户数据、报告、缓存及既有未跟踪内容排除。模式扫描不保证任意未知 / 混淆私人值，不涉及历史重写或平台缓存清除；实际 Git 结果在本轮对话交付中核验。

设备边界：`adb devices` 无连接设备，未执行安装、启动或真实输入法验收。人工步骤见本轮 `walkthrough.md`；已发布 v2.8.19 APK 尚不含本轮修复。

## 2026-10-26 · 2.8.19 毛边 / 棉纸正式主题与纸纹接入（待验收）

基线 `main/75e40c4`，版本由 2.8.18/204 递增到 2.8.19/205，Room v37 / 20 个实体不变。仅处理当前仓库源码；未跟踪图片、构建缓存、报告和 APK 不纳入本轮文档候选。

临时实施方案与根因：上一轮纸本方案主要改变颜色和装饰，主题与真实 App 组件的材质、字体和排版没有共享入口；纹理如果直接叠在内容上还可能遮挡点击和选区。本轮以 `EchoThemeStyle` / `Type` 提供纸本字体、行距、字距和低圆角平面，以 `Theme` 管理 DECKLE / COTTON 的浅深语义色，新增 `EchoPaperTexture` 用固定种子生成半透明噪点及短 / 长纤维缓存 Shader，并在文字下方绘制。首页、聊天、设置背景以及 `EchoGlassCard`、`EchoHazePanel`、`EchoGlassDialog` 统一接入；设置和 `PersonalizationManager` 保存主题选择；`MarkdownText` 仅改普通段落，结构化内容保持原样。

本轮正式主题：DECKLE / 毛边文库（暖纸纤维、砖红铅墨、2em 首行缩进）；COTTON / 棉纸诗笺（冷白棉纸、松绿蓝墨、长纤维纹理、5dp 段距）。五个旧主题继续保留，其余两套新纸本方案只保留为预览，不加入正式主题选择。

涉及文件：`app/build.gradle.kts`；`app/src/main/java/com/aiassistant/ui/theme/EchoPaperTexture.kt`、`Theme.kt`、`EchoThemeStyle.kt`、`Type.kt`；`HomeScreen.kt`、`ChatScreen.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`；`EchoGlassCard.kt`、`EchoHaze.kt`、`MarkdownText.kt`、`PersonalizationManager.kt`；以及 `RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt` 等回归测试。前轮 Bot 右上符号右移与颜色引用误判修复也随本轮进入包。

影响面：只改变主题展示、字体 / 排版和主题偏好持久化；不改变 Room schema、请求协议、消息内容、模型选择、输入交互、滚动或文本选择。纹理层使用固定种子和缓存，绘制在内容下方，避免新增点击拦截。

验证完成：最终 verify `20261026-203246-800`：脚本/Gradle 退出 0，619.399 秒；88 套件 / 1,018 项测试 EXECUTED，失败/错误/跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，412 秒。 `Echo-v2.8.19.apk`：25,472,793 字节，SHA256 `2c7c49a120b438eaeaca89b89999c70f1aac9a11e5e58df97fa33936dc260cb1`；com.aiassistant、2.8.19/205、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a；aapt 与 apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。排他复制校验退出 0，原 215 个文件（214 个 APK）名称/大小/哈希保留。 APK 隐私扫描通过：446 个 ZIP 条目 CRC 全通过，31,534 条 DEX 实际字符串、10,624 条资源字符串、已知私人标记、签名块与图片元数据扫描未决 0；新增可读字符串已逐条关联主题/纹理/组件源码人工审阅，186 张图片与 2.8.18 基线内容和元数据一致。 版本提交 `bbf04cde5d694ac97d22031b73543c6fdb45a225` 与 `v2.8.19` 已推送且远端一致，核验时无待推提交。Echo v2.8.19 Release 创建并上传唯一手动 APK，GitHub 摘要与匿名下载 SHA256 一致，publish / cleanup 均退出 0；远端仅保留 v2.8.19，本机旧标签与 215 个历史文件（214 APK）保留。 未连接真机或模拟器。未连接真机或模拟器，不声称设备视觉、触控、键盘或真实接口已验证。

## 2026-10-26 · 书页纸张预览重做与 Bot 状态细修（未重新发版）

用户反馈上一版预览仍像统一界面换配色，未达到毛边文库优化和另外三套重做的要求。本轮重新制作 `design/book-theme-preview/materials.css` 与配套纸张纹理：毛边文库改为微黄短纤维、温润铅墨和首行缩进；棉纸诗笺改为冷白长纤维、舒展字距和大留白；旧刊铅印改为细颗粒旧刊纸、粗细墨线与紧凑字面；墨纸夜读改为深色染纸、米白浅墨和大字号。去掉左侧线装、书脊、活页孔等装饰作为主要识别，差异集中在纸张背景和阅读排版。真实会话首页、聊天界面、对话设置弹窗结构保持不变。

同时将方方 / 扁扁 Bot 的状态符号按体态右缘重新校准并保留 100×100 画布边界，修复成功回复正文引用“输出中断 / 连接记录”时落库瞬间误切到错误色的问题；对应回归覆盖符号边界、状态颜色误判和原生像素绘制。完整 verify `20261026-185007-909` 退出 0，88 套件 / 1,014 项测试，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致，差异检查退出 0；浏览器预览 4 套纸张 × 3 页面场景、390/768/1440 宽度无横向溢出，pageerror 0。未构建或替换 APK，已发布的 2.8.18 安装包不包含本轮源码细修；用户截图未复制入仓库。

## 2026-10-26 · 2.8.18 聊天输入、思考滑块、候选尺寸与 Bot 修复

基线 `main/ba0d4e4`，版本由 2.8.17/203 递增到 2.8.18/204，Room v37 / 20 个实体不变。更新仅来自当前仓库；原未跟踪素材保留，不混入本轮提交。完整源码验收、Release 构建、产物 / 签名和 APK 隐私核查通过；本版已推送发布，并核验唯一手动 APK 附件及匿名下载，不复用上版结果。

临时实施方案与根因：原按钮逻辑把搜索与思考同时加宽并保留空尾图标位置；强度窗口误用选项框替换滑块；候选区域多层 `fillMaxHeight` / 强制填充 weight 导致短内容也撑满；文本编辑器没有区分较早回传与外部替换，可能回写旧选区；自动拖选直接追随远端选区，滚动过快；终止 Bot 缺少可辨识的身体 / 眼睛动作，本体也按整个画布而非身体定位；胶囊测量了隐藏换行内容，留下多余宽度。本轮分别修正这些共享实现，不针对单个标点做补丁。

1. 思考按钮匹配原智能搜索的窄尺寸，智能搜索恢复自然宽度与文字居中。
2. 恢复思考强度胶囊滑块；档位用无外框文字，支持拖动 / 点选且与吸附点对齐。
3. `Default` 统一只显示英文名称，不改变省略强度的请求语义。
4. 时间线与设定捕捉窗口按内容自然增高，到达可用上限后仅正文滚动，保留标题、操作、草稿和全屏入口。
5. 输入及共享编辑器区分回传确认与外部替换，保留输入法选区 / 组合输入，补齐点击空白、关闭键盘后再点及调整热区的输入法唤起。
6. 拖选自动滚动改为按时间计算并限速，靠近边缘缓慢移动，松手后不持续追赶远端选区。
7. 暂停时约 900ms 闭眼收势，错误时约 1500ms 摇头并呈现 `><` 眼睛；落定、历史和减弱动态仍明确可读。
8. Bot 本体与整个思考 / 连接胶囊中心对齐，放大的右上状态符号不再影响本体定位。
9. 折叠胶囊仅测量当前可见单行文字，消除无思考 Token 时尾部空白。

源码 / 测试文件：`app/build.gradle.kts`；`app/src/main/java/com/aiassistant/domain/model/ReasoningControls.kt`；`app/src/main/java/com/aiassistant/ui/components/` 下的 `EchoModelMark.kt`、`ExpressiveBotMotion.kt`、`EchoNativeTextField.kt`、`EchoScrollableTextEditor.kt`、`EditorInteractionPolicy.kt`；`app/src/main/java/com/aiassistant/ui/screens/chat/` 下的 `ChatInputComponents.kt`、`ChatMessageComponents.kt`、`ChatPendingReviewPanels.kt`；`app/src/test/java/com/aiassistant/` 下的 `MotionRoundTests.kt`、`ReasoningControlsTest.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`。Bot 浏览器预览的脚本、说明及合成总览 / 动图同步更新；四套纸本主题仍未应用，不修改用户主题偏好。

最终冻结验收 `20261026-141333-381`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，290.776 秒；88 套件 / 1,013 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。回归覆盖 Bot 终止动作 / 本体锚点、Default 标签、旧回传保护与拖选速度；浏览器参数重建预览的 4 种宽度、37 帧过渡检查通过，错误 0。

Release `assembleRelease --no-daemon --build-cache` 退出 0，391.35 秒。`Echo-v2.8.18.apk`：25,472,501 字节，SHA256 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491`；`com.aiassistant`、2.8.18/204、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug，aapt 退出 0。apksigner v2 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与项目 JKS / 旧包一致，Android Debug **非正式生产签名**。指定发布目录排他复制退出 0，原 214 个文件（213 个 APK）的名称、大小及 SHA256 均未变，没有覆盖或删除。

APK 隐私核查通过：446 个 ZIP 条目 CRC 全通过，扫描 31,512 条实际 DEX 字符串、10,617 条资源字符串、已知私人标记、签名块及图片元数据，未决 0。相对已审基线的结构性标识符已分类，剩余 203 条新增可读项逐条人工审阅并关联 UI / 依赖源码，未发现用户数据或凭据；186 张图片与基线内容 / 元数据一致，changedImage 为 0。未知混淆私人值、设备数据和平台缓存不在保证范围，提交与上传候选仍须独立核查。

收敛记录：首轮测试编译出现 API 与当前 Compose 版本不匹配，修正调用并补齐 Robolectric 环境；像素测试修正取样窗口和状态符号层隔离，另实际修复小尺寸闭眼线条的可见性。没有删除测试或放宽像素阈值；修正后重新冻结并完成上述完整验收。

隐私与边界：用户提供的截图仅用于定位问题，未复制入仓库；预览与测试使用合成内容。源码、测试、文档、预览图片与元数据、暂存区、待推提交 / 标签及 APK 均须在上传前重新完成隐私核查。本机配置、签名、报告、缓存、产物和既有未跟踪内容排除。未连接真机或模拟器，自动测试与浏览器样稿不能代替设备输入法、拖柄、动态视觉、安装启动及真实接口验收，人工步骤见本轮 `walkthrough.md`。

发布结果：版本提交 `1e16b10028c412bc01912c374b83034451f4b268` 和 `v2.8.18` 已推送，远端一致，核验时无待推提交。Echo v2.8.18 Release 创建与唯一手动 APK 附件上传完成，发布退出 0；GitHub 摘要、匿名下载 SHA256 和本机 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491` 一致。旧版处理退出 0，撤下新仓库旧 v2.8.16 Release，删除远端 v2.8.16 / v2.8.17 版本标签，远端仅 v2.8.18；本机旧标签及全部历史 APK 保留。后续仅六份维护文档作结果收尾、独立核查后提交，`release-notes/latest.md` 与已发布正文保持冻结；不新建 / 移动版本标签，不重复编译。

## 2026-10-26 · 2.8.17 发版：Bot 动画与纸本装帧预览重做

基线 `main/ba7d6fd`，版本由 2.8.16/202 递增到 2.8.17/203，Room v37 / 20 个实体不变。本次按用户明确要求构建并发布 APK。

- Bot：暂停 / 错误从活动状态切换时加入约 520ms 进入动画，末帧保持双竖条 / 圆底叹号；历史终止消息、减弱动态不启动常驻动画。扁扁体态的连接、思考、回复、完成、暂停和错误符号采用独立右上锚点，避免靠左和越界。
- 预览：Bot 预览支持七状态、减弱动态、冻结、完整播放和暂停 / 错误 / 恢复动图；毛边文库强化毛边叠页、双线书眉、砖红洇印，其他三套重做为线装针脚、活页手札、织布精装，真实页面结构保持不变。
- 影响文件：`ExpressiveBotMotion.kt`、`EchoModelMark.kt`、`MotionRoundTests.kt`、`RetryPreferencesTest.kt`、`design/book-theme-preview/bot-motion.js`、`design/book-theme-preview/bot-preview/`、`design/book-theme-preview/materials.css` 与七张主题图，以及版本 / 发布文档。数据库、API 协议和用户数据格式未改。

最终 verify `20261025-235531-637`：脚本 / Gradle 退出 0，321.196 秒；88 套件 / 1,007 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。定向 Bot 测试最终通过，Release `assembleRelease --no-daemon --build-cache` 退出 0。

APK：`<本机发布目录>/Echo-v2.8.17.apk`，25,456,117 字节，SHA256 `72bd79b22e3e6016b36b89eb83a64c3b85eb02b2be3049fa6daf89bf6dee45e9`；`com.aiassistant`、2.8.17/203、arm64-v8a、v2 签名通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 完整性、签名、隐私和发布目录排他复制已核查；未连接设备，安装 / 启动 / 键盘 / 触控 / 真实接口仍需设备验收。

## 2026-10-25 · 思考强度、文本选择、弹窗与 Bot / 纸本预览完善（未发版）

基线 `main/ba7d6fd`；版本 2.8.16/202、Room v37 / 20 实体不变，未构建 APK。原未跟踪 `.playwright-cli/` 和 `deepseek.png` 保留，不读 `APP改进/`。

临时实施方案与根因：候选区之前虽然已有独立正文滚动，但展开卡片仍随内容重新测量，窗口边界不稳定；本轮让展开卡片填满分配视口、正文用内部 ScrollState 滚动。思考强度之前把 Default 当无选项回退或把选项挤成连续滑块；本轮将 Default 定义为“省略 effort、跟随服务端默认”，仅在允许省略的契约提供，预算式契约保留显式预算，并用有间距 FilterChip。输入选择问题来自 BasicTextField + 外层滚动 + 自定义 bringIntoView 门禁坐标不一致；本轮迁移到 BasicTextField2 / TextFieldState 原生视口，统一 ChatInput、回复编辑和系统提示词，工具栏改为窗口坐标和动态边界。弹窗之前由各调用点各自限制宽高，改为 EchoDialogLayout Standard / Expanded 统一规范。模型选择从 Check 图标改为固定 24dp 槽位中的当前圆点，列表刷新仍保留当前模型。

涉及文件：`ReasoningControls.kt`、`TokenEstimationHelper.kt`、`EchoNativeTextField.kt`、`EchoScrollableTextEditor.kt`、`EchoTextToolbar.kt`、`EchoDialogLayout.kt`、`EchoSelectionIndicator.kt`、聊天输入 / 消息 / 设置 / 上下文 / 候选 / 模型选择、首页配置与通用模型选择、对应领域测试；预览增加 `bot-motion.js`、`bot-preview/`、`materials.css` 并重生成四套装帧图。数据库、版本和真实 API 协议未改。

Default 取舍：可行且有需要，但不保证上游一定思考；它只表示客户端不固定指定强度，保留思考开关并跟随服务端默认。原生 `budget_tokens` 契约没有 Default，避免发送非法省略预算。定向测试：ReasoningControls / UiPolishRegression / ChatRetryRepository 共 85 项通过；BasicTextField2 在当前 Compose 1.6.8 编译通过。

最终冻结验收：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 退出 0，记录 `20261025-213354-276`，340.69 秒；88 套件 / 1,006 项单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。浏览器主题预览五种宽度 × 三场景 15 组布局、17 组交互通过；Bot 动画预览四种宽度、暂停 / 错误终止符号和 33 个过渡帧通过，浏览器错误 0。未连接真机，文本拖柄、键盘和 Bot 动态仍需设备走查。

隐私：完整源码、测试、六个主题源文件、七张装帧图、Bot 预览 SVG / GIF 和维护文档均结合自动扫描与人工复核；示例内容合成，未调用接口或上传数据，原未跟踪内容和本机构建报告不提交。

## 2026-10-25 · 按实际页面重做纸本主题预览（未应用）

基线 `main/48eece4`；用户指出此前“会话目录”等概念页面与实际 App 不符。本轮仅修改 `design/book-theme-preview/` 和五份维护记录，原未跟踪素材保留，Android 源码、版本 2.8.16/202、Room v37 和应用主题均不变，未构建 APK。

临时实施方案：根因是先设计了概念页面，再套用 Echo 名称，未逐项对应真实组件。直接核对 HomeScreen / HomePresentationComponents / EchoAppShell、ChatScreen / ChatMessageComponents / ChatInputComponents、ChatSettingsDialogs 后，四种材质共用真实首页、普通聊天和三页签对话设置弹窗。删除旧虚构导航、目录、页码、书签和独立阅读设定页；保留真实搜索、文件夹、会话卡片、上下文入口、状态胶囊和双层输入区。未预览的真实入口在手机画面外说明，不跳转到错误页面。页面列明源码对应、默认头像来源及圆圆 Bot / 普通对话应用阅读字体等示例条件。

涉及六个预览源文件（新增 `scene-home.js`、`scene-chat.js`、`scene-settings.js`，重写原 index / CSS / controller）和七张重生成 PNG。设置文本草稿在页签和开关切换后保留，普通聊天与全局导航边界经检查；所有输入仅在浏览器内存中，不调用模型或上传。

验证：Playwright 五种宽度 × 三个实际场景共 15 组布局，以及 17 组交互检查通过，浏览器错误 0；四个 JS 的 node --check、git diff --check 退出 0。最终标准 verify `20261025-203849-905` 的脚本 / Gradle 退出 0，13.885 秒，输入哈希一致；Android 输入与基线逐项比较一致，编译 / 88 套件 1000 项单测 / Lint 分析为 UP-TO-DATE，沿用此前完整验收，不冒充本轮新执行。Lint 0 Error / 102 Warning 不变。

隐私：完整预览源文件、七张合成预览图及元数据和五份文档自动扫描结合人工复核；内嵌头像与已跟踪默认资源一致，不读取未跟踪图片；暂存区、提交元数据及待推内容上传前复核，本机报告不提交。当前预览为按源码重建的浏览器样稿，不是安装截图；未连接设备，不声称手机触控或视觉验收。

## 2026-10-25 · 纸本主题预览与聊天 / API 交互完善（未发版）

基线 `main/da5e8e8`，只处理本次六项需求，原未跟踪内容保留，不读取归档或同步旧项目；版本 2.8.16/202、数据库 v37 / 20 实体不变，未执行 APK 构建与发布。

- 新增毛边文库、素纸线装、牛皮手札、藏书精装四套预览，覆盖正文、目录、阅读设定及纸纹 / 字号控制；尚未应用到 App。全部视觉与文案为本地绘制的合成内容。
- Bot 标识统一增至 38dp，放大右上连接 / 思考 / 回复 / 完成等符号；新增暂停双竖条和错误叹号，支持历史中断恢复、无障碍说明和减弱动态，七状态可单独预览。
- API 密钥页新增轮询总开关，关闭固定首个已启用 Key，不轮换、不故障转移、不受旧冷却拦截；已有记录和策略保留，默认沿用开启。按地址与协议保存，沿用独立策略备份边界。
- 模型清单顶部展示已添加但本次未返回的模型，标明“可能已失效”，右侧“已添加 / 移除”；移除同步清理相关设置及默认模型。完整懒加载和搜索代替 60 项截断，成功空清单与失败响应区分，切换来源丢弃旧清单。
- 设定和时间线候选固定标题与操作、正文独立滚动，双候选互斥展开但保留草稿和位置；实际测量输入栏与键盘，提供长文全屏编辑，进度通知队列独立滚动。

临时实施方案、涉及文件与影响面详见同日 `walkthrough.md`。根因分别为缺少纸本候选、Bot 终止状态映射到 Neutral、轮询策略缺总开关、模型发现只展示接口前 60 项、候选区重复限制高度且共享滚动。实现限于主题样稿、Bot 展示、API 调度和候选审阅，不改数据库及版本。

最终冻结验收 `20261025-182554-240`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，294.672 秒；编译通过，88 套件 / 1000 项完整单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入前后哈希一致，`git diff --check` 退出 0。

本次功能提交 `86614d9f63fd9e0f94a7c6dff6eb734c87d740ad` 已推送至 main；`git push --no-follow-tags origin HEAD:main` 与 `git ls-remote origin refs/heads/main` 均退出 0，远端与本机提交一致、无待推提交。提交前完整 32 个候选文件（含七张合成预览图）及待推提交 / 元数据核查通过，未决 0；原未跟踪素材保留。本条为功能提交后的纯文档收尾，不改验收源码、不新建版本标签或 Release。

首轮完整验收 `20261025-180121-339` 退出 1（383.863 秒）：原有 Bot 渲染测试的 when 未穷举新增终止状态，测试编译失败、单测未执行；补齐分支并扩展七状态 / 四尺寸原生绘制覆盖。第二轮 `20261025-181128-741` 退出 1（418.326 秒）：1000 项单测实际执行，1 项发现方形 Bot 思考符号碰到旋转身体；调整几何间距，保留原不遮挡、画布边界与像素健康断言。失败轮不计通过，修复后先定向验证再重新冻结完整验收，未删除测试或缩短真实等待。 定向 `testDebugUnitTest --tests com.aiassistant.MotionRoundTests --tests com.aiassistant.RetryPreferencesTest --no-daemon --build-cache`（本机可写缓存）退出 0，Gradle 2 分 29 秒；2 套件 / 61 项，失败 / 错误 / 跳过均 0。

浏览器 15 组布局及纸纹 / 放大 / 输入转义检查通过，错误 0，七张预览图完成视觉和元数据核查；初次窄屏示意图溢出已修复后通过。代码候选全文自动扫描结合人工复核，图片为合成内容；完整暂存区和待推元数据在上传前另行绑定核查，本机日志不提交。未连接设备，手机动态视觉、触控、键盘与真实接口仍需验收。

## 2026-10-23 · v2.8.16/202 聊天交互修复

来源为当前 chat-Echo/main，基线 `b52fed9`；原未跟踪内容保留，不从旧项目同步，不读取历史改进归档。

- 捕捉到的设定、时间线和提取失败提示共用限高滚动区域，长内容可滑动查看；输入栏优先保留空间，标题为关闭按钮留位。
- 每次提取使用独立候选 ID，修复连续相同的总结失败或候选内容经状态合并后点击 × 无法关闭；旧窗口回调不会误关下一条候选。
- 主动暂停前尚未恢复的连接错误与已生成正文、思考一同保存，可展开查看和复制；已恢复错误继续清除，诊断内容不会进入后续模型上下文。
- 创建分支立即显示进度并阻止并发重复创建；隐藏输入关联改为一次消息快照重映射，避免长历史逐条重读。分支仍保留消息版本、设置及有效注入关联。
- 修复数字链接、脚注和分组引用的点击及网址解析，支持编号资料、Markdown 链接、裸网址与本轮搜索来源回退；缺失真实网址时明确提示。链接详情使用纵向操作区，避免“打开网页”按钮受长网址挤压反复换行。

临时实施方案：候选窗口从无界内容改为有限视口，关闭由对象引用改为稳定 ID；暂停冻结未恢复错误快照并保存，UI 展示诊断、上下文去除诊断；分支增加即时状态/防重并消除重复历史查询；引用统一解析真实来源和链接边界，详情操作纵向排列。涉及 `ChatScreen.kt`、`ChatViewModel.kt`、`ChatGenerationManager.kt`、`GenerationUiState.kt`、`ChatMessageComponents.kt`、`AiRepository.kt`、`ChatContextAssemblyHelper.kt`、`MarkdownText.kt` 与 `MarkdownInlineParser.kt`，以及既有五个领域测试文件。影响限于对应交互和历史装配，不改数据库。

最终冻结记录 `20261023-153343-364`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，296.515 秒；88 个套件/988 项完整单测，失败/错误/跳过 0，编译及 Lint 通过；Lint 0 Error/102 Warning，输入哈希一致，`git diff --check` 退出 0。Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，376.18 秒。

首轮验收退出 1（578.321 秒）：新增测试漏导入 assertNull 导致测试编译失败，未运行单测。补齐该导入后重新冻结，以上结果为第二轮完整验收；失败轮不计通过。

`Echo-v2.8.16.apk`：25,406,965 字节，446 个 ZIP 条目且 CRC 全通过；com.aiassistant、2.8.16/202、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。SHA256 `77774547a604d2228db74b0a3443228f9517b9fb4582315105a36c2c0aac88de`。v2 签名证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与 v2.8.15 及项目 JKS 一致，Android Debug **非正式生产签名**。

完整 APK 内容扫描及人工差异检查通过，未决 0；186 张图片内容与元数据和上版一致。完整候选文件、暂存区、待推提交/标签与公共维护者元数据在每次上传前复核；原未跟踪内容、本机配置/凭据、日志、缓存和产物均排除。仅以排他创建新增唯一版本包，原有 212 个文件（211 个 APK）的名称、大小与 SHA256 均保留。未知私人值或专有二进制语义不能由通用模式完全保证。

版本提交 `16b735b09ec57d0441160e07c1fcc65e1685407f` 与 `v2.8.16` 已推送并核验；最新版 Release 唯一 APK 附件、GitHub 摘要及匿名下载 SHA256 一致。仅撤下新仓库远端 v2.8.15 Release/版本标签，本机旧标签与全部历史 APK 保留。旧版撤下曾遇网络/TLS 中断，每次先只读复核状态；改用关闭连接复用的请求后完成，最终撤下与核验退出 0。

Room v37（20 个实体）不变；同 applicationId、同签名及更高 versionCode 满足保留数据覆盖升级条件，无需卸载或清除应用数据。未连接真机或模拟器，安装、启动、键盘/触控、动态布局与用户真实接口仍须设备验收。多次独立搜索对同一局部编号给出不同网址时，正文明确网址优先；没有明确映射的歧义或缺失来源不猜链接。

设备验收步骤：

1. 覆盖安装后打开原对话，触发长设定与时间线，弹出键盘并滚动全文，确认输入、发送和关闭可用。
2. 连续触发相同的总结失败，逐条点击 ×；确认无需返回主页即可关闭，旧回调不会关闭下一项。
3. 连接失败或重试提示出现时主动暂停，重进对话，确认错误详情、正文和思考保留；恢复输出后再暂停不保留已恢复错误。
4. 在长历史及开启输入注入的对话中单击创建分支，确认立即反馈、只创建一次，消息版本和隐藏输入关联正确。
5. 点击正文数字/分组引用及末尾来源，核对实际网址；用长网址和较大字体检查详情操作按钮，缺失网址应明确提示。

## 2026-10-19：v2.8.15/201 启动 ICU 正则紧急修复发布完成

问题与根因：用户反馈更新 v2.8.14 后无法启动。启动链为 `AiAssistantApp.onCreate` → `PersonalizationManager` → `ApiKeyRotationManager`；新增管理器的静态字段会立即编译 HTTP 状态识别正则。原字符类 `[:(]` 与后续字符类组合被 Android 使用的 ICU 解析器误读为 POSIX 属性，原生 ICU 72.1 对完整实际正则编译返回 `U_REGEX_PROPERTY_SYNTAX`。已发布 APK 中确认存在该故障字符串；桌面 JVM 的正则编译可通过，原发布编译/单测/Lint 没有覆盖这个平台差异。两路独立原生 ICU 核查得到同一结果，但尚未取得用户设备异常堆栈，不将本机复现写成用户手机现场记录。

临时实施方案、涉及文件与影响面：仅将 `ApiKeyRotationManager.kt` 的字符类从 `[:(]` 等价重排为 `[(:]`，避免 ICU 的属性解析歧义，保留 HTTP/中文状态格式和 Key 健康分类语义。在既有 `NetworkAndKeyStabilityTest.kt` 增加两项回归：读取实际三个启动正则，使用已有 ICU4J 的 `UnicodeRegex.fix` 检查字符集兼容性后编译 JVM 表达式；核对 HTTP、HTTP error、括号及中文 API 错误格式的降权与非 Key 错误保护。原生 ICU 完整表达式编译另行核查，两类检查不互相冒充。本轮延续原 APK 构建授权，已在 `app/build.gradle.kts` 递增至 2.8.15/201 并维护七份文档，冻结后完整验收与构建通过，审核发布按实际结果记录；Room v37/20 实体不变，不更改数据库或用户数据。

定向验证：修复表达式已通过原生 ICU 完整编译核查；升版前定向 `NetworkAndKeyStabilityTest` 的 Gradle 退出 0，48 项测试、失败/错误/跳过 0，XML 测试时间 1.755 秒、Gradle 5m7s。

最终冻结验收 `20261019-232631-568`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 的脚本/Gradle 退出 0，总 463.559 秒；compileDebugKotlin、testDebugUnitTest、lintDebug 均实际执行，88 套件/973 项测试，失败/错误/跳过 0，测试任务 121.46 秒，Lint XML 为 0 Error/102 Warning，`inputsChangedDuringRun=false`；`git diff --check` 退出 0。源码、测试及构建配置冻结后未变，完整验收与 Release 串行执行，后续只补产物核验、文档和 Git，不重复完整验收。

Release 与产物：`assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，268.984 秒；本机 APK 元数据/全部 CRC/apksigner 核验脚本退出 0。`Echo-v2.8.15.apk` 为 25,406,965 字节/446 个条目，com.aiassistant、2.8.15/201、min26/target34/compile34、arm64-v8a、不可 debug；SHA256 `7ded47f990e91a9824f60847ac60797c8e876585eda4b5b0fd36f046878825d4`。v2 签名通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与 v2.8.14 及项目 JKS 一致，Android Debug **非正式生产签名**，具备同 applicationId/签名且更高 versionCode 的覆盖升级条件。

APK 内容隐私：自动扫描、完整人工差异与最终证据链审核均退出 0；检查全部 446 个 ZIP 条目、31,183 个 DEX 和 10,617 个资源字符串。288 个候选由 27 个已审精确串与 261 个完整未变条目继承，未决 0；新增 5 个唯一字符串/6 条记录逐项人工读完，未发现私人值。186 张图片的内容、尺寸与元数据和上版一致。仅 4 个解压条目发生变化：Manifest、DEX、VCS textproto、baseline.prof，没有新增或删除 ZIP 条目；baseline.prof 完整字节、ASCII/UTF-16 及已知私人值已扫描，未作专有语义解码，未知或加密私人值不作绝对保证。自动与人工报告的 SHA 链已绑定。

最终 APK DEX 专项退出 0：所有 DEX 中原故障式 0、实际修复式 1，目标 `<clinit>` 按指令边界准确加载修复式 1；提取后的完整表达式通过原生 ICU 72.1 编译及 12 项分类案例，源码、APK 与 mapping 前后字节一致。ICU4J 字符集回归、原生 ICU 完整编译及 APK 指令核验分别记录，未进行设备安装启动验收。

指定目录排他复制退出 0，唯一新增 `Echo-v2.8.15.apk`，源/副本 SHA256 一致，副本签名核验退出 0；原有 211 个文件（210 APK）的名称、大小与 SHA256 全部不变，现 212 个文件（211 APK）。没有覆盖或删除历史安装包。

Git 核验：完整候选、暂存与版本提交的 10 个文件隐私扫描均退出 0，89 个匹配精确继承已审证据，未决 0；完整 blob 与人工审核报告一致，公共提交与标签元数据已复核，差异检查退出 0。版本提交 `1ae2cd4e787114910eabbf63762910145d0debc5` 与 annotated `v2.8.15` 原子推送退出 0，标签对象 `2d81373810a2f40c7ceb3fc44a9762a92caf000f`，`git ls-remote` 核对 main、标签对象及解引用均一致。

公开发布：v2.8.15 Release 发布脚本退出 0，Release ID 417475783；唯一手动附件为 `Echo-v2.8.15.apk`（资产 656709642），25,406,965 字节，API digest 与匿名下载 SHA256 均为 `7ded47f990e91a9824f60847ac60797c8e876585eda4b5b0fd36f046878825d4`，与本机一致。再次匿名核验新版成功后，仅撤下新仓库远端 v2.8.14 Release/版本标签，清理退出 0；清理后独立核验退出 0，远端 Release/版本标签仅余 v2.8.15，唯一附件与匿名下载哈希一致。全部本机历史 APK 和本机旧标签保留，未操作旧仓库。

交付边界：本次 `Echo-v2.8.15.apk` 已完成本机包、同签名覆盖升级条件及公开下载核验；源码修复本身不会更新已安装应用，不能声称用户手机已恢复。没有设备安装、启动或触控验收，无需卸载或清除应用数据；保留全部本机历史安装包及既有未跟踪素材，不读取历史改进归档。公开说明保持版本提交与 Release 正文一致，发布后六份维护文档另行隐私审核和提交，不移动版本标签，不重复 Gradle。

## 2026-10-19：v2.8.14/200 构建与发布完成

用户明确要求构建 APK。本轮使用当前 chat-Echo 的 `5d93d8b` 与 `d99d3c3` 两轮更新，不同步旧项目、不读取历史改进归档；仅在 `app/build.gradle.kts` 递增至 2.8.14/200，Room v37/20 实体不变。保留既有未跟踪素材及所有本机历史 APK，不纳入提交或附件。

临时实施方案与范围：将自动时间线 96 字准入、跨请求多 Key 健康调度，以及删除上下文/来源记忆、动态横幅、恢复思考与暂停保存权修复一并发布。源码已在此前两轮完成；升版后冻结编译、完整单测与 Lint，再单独构建 Release，核验实际版本、架构、签名、ZIP 内容、隐私与 SHA256，以排他复制新增唯一 `Echo-v2.8.14.apk`。本次仅改版本配置与七份发布维护文档，不引入新功能或迁移。

最终源码验收 `20261019-203850-946`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 脚本/Gradle 退出 0，总 486.819 秒；编译、88 套件/971 项完整单测及 Lint 实际执行，失败/错误/跳过均为 0，测试任务 108.85 秒，Lint 0 Error/102 Warning，`inputsChangedDuringRun=false`。`-RerunTests` 仅强制测试任务重跑；通过后只执行独立 Release 构建和文档/Git 收尾，不并行 Gradle、不重复完整源码验收。

本机 Release 构建：`assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，用时 264.873 秒；元数据、全部 ZIP CRC 与 apksigner 核验脚本退出 0。APK 为 com.aiassistant、2.8.14/200、min26/target34/compile34、arm64-v8a、不可 debug，25,406,961 字节/446 个条目，SHA256 `1c43351c83ce1ec6eb956e60fc189cb317c01bc6f05c0a43b8c961d3f88c4780`。v2 签名证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版 APK 及项目 JKS 一致，Android Debug **非正式生产签名**。

APK 内容隐私：完整扫描及差异提取退出 0，31,183 个 DEX/10,617 个资源字符串、446 个 ZIP 条目与元数据均纳入；288 个模式候选精确继承有效 2.8.13 证据，未决 0。新增 317 个唯一字符串/318 条记录逐项人工阅读，未发现私人值；186 张图片内容、尺寸和元数据与基线一致、变化 0，5 个变化 ZIP 条目均为产物元数据/DEX，无私人路径。自动/人工/基线报告 SHA 链已绑定；自动扫描不证明任意未知、加密或混淆私人值绝对不存在。

指定发布目录排他复制脚本退出 0，`Echo-v2.8.14.apk` 与源包 SHA256 一致；原有 210 个文件（209 APK）的名称、大小及 SHA256 均未改变，现 211 个文件（210 APK）。本机历史安装包未覆盖或删除。

版本 Git 核查：完整 8 个候选、暂存与提交全文隐私扫描退出 0，24 个匹配均继承已审基线、未决 0；完整 blob 与审核候选一致，公共提交/标签元数据及独立人工复核通过。版本提交 `3d20b0376575649063f1a16d46f73497c3181367` 与 annotated `v2.8.14` 推送退出 0，标签对象 `68fcb34278a5383bd97564eb8b020bf009c25c07`，`git ls-remote` 核对 main、标签对象与解引用一致。私人配置/密钥、缓存、报告、APK 与既有未跟踪素材排除 Git。

公开发布：v2.8.14 Release 发布脚本退出 0，唯一手动附件为 `Echo-v2.8.14.apk`（25,406,961 字节），GitHub 摘要和匿名下载 SHA256 均为 `1c43351c83ce1ec6eb956e60fc189cb317c01bc6f05c0a43b8c961d3f88c4780`，与本机一致。再次匿名校验当前版成功后，仅删除新仓库远端 v2.8.13 Release/版本标签，清理退出 0；清理后独立复核退出 0，剩余 Release/版本标签仅 v2.8.14，唯一附件与匿名下载哈希一致。本机全部历史 APK 和旧标签保留，未操作旧仓库。

发布后仅收尾六份维护文档，候选及后续提交/元数据另行完整隐私核查后推送；最终 main 的文档提交与远端一致性在交付时单独报告。不修改冻结公开发布说明、不移动版本标签、不改写既有版本提交、不重复 Gradle。

边界：时间线精简不追溯裁剪已有确认节点；删除只清理有明确消息来源的派生记忆及旧摘要/注入缓存，人工独立记忆、既有时间线与世界书不按文字相似度追删，已发往服务端的上下文无法撤回。设备安装、启动、动态视觉/触控及用户真实 API 尚未验收，不能以本机合成回归声称现场问题已全部解决。

## 2026-10-19：删除上下文隔离、备用 Key 恢复与暂停状态修复（源码更新，未构建 APK）

需求与根因：已删除消息仍可能残留在输入注入的隐藏正文、来源记忆或回复方向预处理快照中；错误横幅退出时直接卸载组件且共享 Haze 背景未随动画退出；备用 Key 恢复后旧重连状态没有清除，暂停又将历史 Key 错误拼入正常正文，导致思考被遮盖及回复全红。原停止提示重复，完成落库与暂停还存在重复保存窗口。

临时实施方案与涉及文件：`AiRepository`、`Daos`、`RoleplayDao` 和 `ReplyDirections` 处理删除及上下文来源；`ChatGenerationManager`、`ChatViewModel`、`GenerationUiState`、`ChatContextAssemblyHelper` 和 `FirstTokenDeadline` 处理恢复、暂停、保存权及实际请求统计；`ChatScreen`、`ChatMessageComponents` 处理横幅和停止展示；三类手工记忆编辑入口解除已改写内容的来源关联。影响面为聊天上下文、来源记忆、回复方向、分支/复制和生成状态；版本 2.8.13/199、Room v37/20 实体不变，不构建 APK、不打标签或操作 Release。

删除保护：先读取数据库当前消息再删除，事务内精确清理来源对应的普通/角色记忆，并按存活输入重建隐藏投影。发送时也从存活消息重建正文，过滤旧孤立来源记忆；过期提炼候选不能重新保存。回复方向快照记录包含摘要覆盖范围的全部消息来源，重试和实际 HTTP 前重新核对；来源变化时要求重新发送，不继续沿用旧快照或惩罚 Key。删除单个变体后仍保留存活版本的既有回退语义。人工改写的记忆解除原来源；仅开关或置顶不解除。复制与分支把来源映射到新消息，未纳入分支的来源记忆不克隆，避免删除原会话误伤副本。

恢复与暂停：非空正文或思考 token 统一清除即时错误、重连提示及可见失败列表，尝试历史独立保留。暂停只保存真实正文/思考，统一“生成已停止”，不追加历史诊断、不染红正常回复，也不播放成功完成动画；纯停止占位不进入模型历史，兼容旧版附带诊断的空停止记录。正常完成和暂停共用原子保存权，已完成入库后暂停不重复落库；统计仅按实际请求记录，写入成功后取消不重复补记。UI 回写在 Main 检查会话身份，防止旧连接晚到回调污染新轮。

动态提示：错误与上下文横幅改用局部语义色 Surface，背景、边框、正文和间距一起退出；退场时保留最后文本，不再向共享 Haze 注册瞬态背景，也没有延迟清理任务覆盖新提示。无正文停止仅显示一次状态，有部分正文时显示真实正文，停止尾标和旧诊断仅从展示层移除。

最终验收：冻结记录 `20261019-202502-349` 的 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，总 397.657 秒；编译、88 套件/971 项完整单测及 Lint 实际执行，本轮新增 16 项，失败/错误/跳过 0，测试任务 109.38 秒，Lint 0 Error/102 Warning，`inputsChangedDuringRun=false`；`git diff --check` 退出 0。覆盖双协议实际 payload、删除与提炼并发、陈旧快照、分支来源、备用 Key 思考/正文首 token、导航重挂、暂停及已完成落库后的统计门闩。通过后只修改文档和 Git，不重复 Gradle。

隐私与边界：25 个完整候选（14 主源码、6 测试、5 文档）全文模式扫描退出 0，36 个匹配精确继承基线，新增未解决 0；结合新增内容、文件名、合成夹具和元数据人工复核。候选变化后重扫，提交前后核对完整 blob，公共维护者身份，仅推本轮 main，不推标签。原未跟踪素材、私人配置/密钥、缓存、报告与产物排除；远端实际结果见对话交付。未调用用户真实 API，未进行真机/模拟器动态视觉或触控验收；没有依据批量删除无来源的人工记忆或已确认时间线，不能追溯撤回此前已经发送给服务端的上下文。

## 2026-10-19：自动时间线精简与可配置多 Key 健康调度（源码更新，未构建 APK）

需求与根因：自动增量提取沿用不设长度上限的共享指导，原本的目标字数不形成准入约束，UPDATE 又不断拼接旧文与新内容。多 Key 则只有单次调用内的列表遍历，下一次仍从首项开始，没有跨请求的失败、冷却和成功状态。

临时实施方案与范围：修改 `AdvancedMemoryEngine`、`TimelineMemoryHelper` 及 `AiRepository` 的自动提取与请求接线；新增 `ApiKeyRotationSettings`、`ApiKeyRotationManager` 和原生设置面板，在现有设置保存链落盘。仅使用当前 chat-Echo 源码，不同步旧项目，不读取历史改进归档。版本仍为 2.8.13/199，Room v37/20 实体不变；没有 APK 构建、标签或 Release 操作，已发布 APK 不含本轮修改。

时间线：自动增量优先记录关键决定、冲突与结果、必要因果、关系变化、约束及未决线索，通常 20～72 字、整条上限 96 字。先保守去除完整重复句和明确日常流水账；UPDATE 的预算包含旧文和新增内容，超长最多一次语义精简，不用字符切片丢弃事实。精简失败不保存长事件，保留原节点并提示；合法的时间及设定候选仍可审阅。保留问句状态、引号及括号内的口令/编号/标点，精简后再核对同时间同事实。应用 UPDATE 时校验目标 ID、时间、旧正文与旧分类，目标删除或并发人工编辑时事务回滚，不转成新增节点。已有确认历史不追溯删除，手动全历史梳理保持既有逐源覆盖与 160 字预算。

多 Key：按规范化 API 地址与协议共享轮询、成功偏好和健康记录，跨请求及进程重启保留。先按失败次数分层，再在同层轮询；冷却结束仍保留降权，成功或重置后恢复。同一凭据带不带 `Bearer ` 前缀共享身份，禁用 Key 不会回退为原始文本或匿名请求。聊天、摘要、记忆、时间线/创作分析、快速辅助/思考翻译、标题及模型发现接入同一调度。HTTP 错误、网络错误与 HTTP 200 的 JSON/SSE 明确鉴权或额度错误均能进入健康记录；参数/模型错误、上下文超限、内容拒绝、取消和本地访问限制不误计。辅助统计对内嵌错误记失败，每次实际请求只记录一次。

设置入口：API 配置 → 密钥 → 多 Key 轮询与冷却。支持轮流优先、最近成功优先、列表顺序优先；失败降权开关、冷却开关、1～100 次失败阈值、1 秒～7 天基础冷却、递增加倍及最多 30 天上限、0～365 天失败记录重置（0 为关闭）、成功清零，以及全冷却时直接提示或只探测最早恢复的一个 Key。默认首次失败冷却 300 秒、递增上限 3600 秒、距上次失败 86400 秒后重置、成功清零、全部冷却直接提示。数字无效时拦截保存，隐藏字段不阻塞；普通编辑保存后生效，手动健康重置立即生效。单次错误重试与备用 Key 总开关仍沿用既有设置；关闭备用时仍按健康状态选择首个 Key，但本次失败不切换备用。

保存与存储：轮询草稿取消不落盘；部分保存失败保留已落库 ID，重试不重复新增或清掉默认标志/创建时间；保存中阻止关闭。独立本机偏好只保存地址与 Key 的 SHA-256 标识、数值和选项，不保存明文地址、Key 或错误正文，不新增数据库实体。

验证过程：第一轮标准 verify `20261019-185654-340` 退出 1，938 项中 8 项失败：7 项暴露共享提示过长挤占小窗口，1 项仍期待坏 Key 每个分块重复失败。缩短共享指导且保留语义和真实预算，更新过时行为断言后，第二轮 `20261019-191425-551` 退出 1，950 项中 2 项失败：冷却提示盖住摘要手动重试指引，以及旧跨时 UPDATE 断言与失效保护冲突。均已修正并保持原文/旧摘要保护、真实请求次数和事务断言；另补齐凭据别名、字面标识、问句确认及分类并发回归。两轮输入哈希一致，失败轮不计为完整验收通过，Lint 分析完成不冒充 `lintDebug` 完成。最终冻结验收结果见本轮走查。

最终验收：冻结记录 `20261019-192747-656` 的 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，总 456.501 秒；编译、88 套件/955 项完整单测及 Lint 实际执行（新增 48 项），失败/错误/跳过 0，测试任务 139.08 秒，Lint 0 Error/102 Warning，`inputsChangedDuringRun=false`；`git diff --check` 退出 0。新增 7 条 Lint 建议为偏好写入的 `ApplySharedPref` 3 条与 `UseKtx` 4 条；为保留同步持久化和保存成功反馈继续使用显式 Editor/commit，没有新增抑制或关闭规则。通过后仅修改文档，不重复编译/全量单测/Lint。

隐私与交付边界：完整 22 个候选（11 主源码、6 测试、5 文档）全文模式扫描退出 0，98 个继承匹配精确核对，新增未解决 0；新增源码完整内容、测试新增字符串/地址/夹具及文档人工复核均为合成值或公开资料，额外联系方式/凭据/用户名路径扫描未发现私人值。候选、暂存和提交按完整 blob 哈希核对，只推本次 main，采用公共维护者身份，不推标签；提交与远端实际结果在对话交付记录。原未跟踪素材、私人配置/密钥、缓存、报告与构建产物排除，没有新增图片或二进制候选。未覆盖任意未知/加密私人值、设备数据或平台缓存；未调用用户真实 API、未运行真机/模拟器安装、触控或模型语义验收。

## 2026-10-18：v2.8.13/199 构建与发布完成

用户明确要求构建 APK。本轮在已完成的摘要拒绝保护与 LT 直接截断源码基础上递增版本至 2.8.13/199；Room v37、20 个实体不变。按发布铁律保留 `app/releases` 中全部历史文件，新增唯一 `Echo-v2.8.13.apk`，没有覆盖或删除旧包。

- 标准源码验收 `20261018-223236-977`：脚本/Gradle 退出 0，总 469.287 秒；88 套件/907 项测试实际执行，失败/错误/跳过 0；Lint 0 Error/95 Warning，输入哈希一致。
- Release 构建 `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，用时 458 秒。APK 版本 2.8.13/199、arm64-v8a、25,374,197 字节、446 个 ZIP 条目，CRC 全通过；SHA256 `24DC15ED08B5128DA37EAD56822544FC00B3F4EAB8208DA38547214566FA3405`。
- 签名使用项目 `keystore/echo-release.jks`（`ECHO_RELEASE_KEYSTORE` 未设置），v2 校验通过；证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 内容已知模式扫描 156 个候选、全部继承上一版，新增 0；186 张图片与上一版逐字节一致。
- 本机发布目录复制退出 0，源包与 `<本机发布目录>/Echo-v2.8.13.apk` SHA256 一致。提交 `18bbc99c6c53cdec5d24a666af9657a0a95cf9b5`、`main` 与 annotated `v2.8.13` 标签推送退出 0，`git ls-remote` 核验一致；v2.8.13 Release 创建退出 0，唯一附件和匿名下载 SHA256 均与本机一致；旧 v2.8.12 Release/标签已撤下，本机历史包和旧标签保留。设备安装、启动和真实接口仍需验收。
- 最终文档候选隐私核查：7 个完整暂存 blob、28 个已知模式候选，新增 6 个均为本次公开 GitHub Release 链接，人工复核为公共地址；未发现新增私钥、凭据、用户路径、手机号或个人邮箱。提交后继续核对完整 blob、公共维护者元数据和待推提交；`.playwright-cli/`、`deepseek.png`、APK、缓存、配置和报告均排除。

## 2026-10-18：摘要拒绝识别与按比例直接截断（源码更新，未构建 APK）

需求与根因：用户反馈摘要有时被报告为“不完整或只有标题”，有时却把模型的安全限制说明保存为成功摘要。原实现仅匹配少量拒绝开头，形态完整的拒绝段落可通过校验，并连同历史覆盖位置入库。本轮统一拒绝字段、结束原因和拒绝正文判定，新增无需摘要调用的直接截断方式。

- 摘要协议保留独立 `refusal`、结构化拒绝块和流式拒绝片段，原因与正文分离。摘要拒绝明确报错，不替换旧摘要、不推进覆盖位置，也不继续同请求重放；统计不记作成功。合法剧情中的安全限制和角色引文不能仅因出现关键词被判拒绝。
- 已误存的拒绝摘要或只有标题、空占位结构的摘要仍留供审阅，但不参与后续请求和历史覆盖计算；需要摘要时从原文重建。新结果必须有实质正文，支持识别 Markdown 标题、下划线标题及空占位结构。重建失败且完整未摘要历史能装入窗口时继续使用原文，否则明确提示调整窗口或改用直接截断。
- 新增“直接截断（暴力压缩）”档 `LT/6`，比例 10%～90%、步长 5%。每次请求按 `floor(当前可用完整轮数 × 截断比例 / 100)` 从最早完整轮次截断，置顶完整轮次和最近至少一轮保留。只影响发送上下文，不删除或改写本机原文，不调用或注入摘要，也不更新摘要覆盖位置；已启用的独立记忆、时间线和世界书保持原设置。
- 比例沿用会话现有字段：LC 表示保留比例，LT 表示截断比例，界面分别说明。确认后保存；草稿只刷新候选预览，不改变当前用量或已保存比例。超预算不擅自扩大截断范围或改用摘要，提示提高截断比例、减少置顶或缩短输入。切回其他档位可重新读取原文，仍受模型窗口预算约束。
- LT 不触发自动摘要建议、旧摘要失败重试或手动摘要生成；已有摘要可审阅。复用现有整数档位与比例，无实体字段变更，Room v37/20 实体及源码版本 2.8.12/198 保持。
- 创建分支时补齐压缩档位、最近轮数与比例继承，避免 LT 分支恢复默认策略；现有分支回归同时验证父子会话配置、原文及注入关系保持。

涉及文件与影响面：摘要校验助手、响应 DTO/文本与流式解析、压缩规划和策略、`AiRepository`、上下文面板、`ChatViewModel` 与现有领域测试。普通聊天与创作共用；没有读取历史归档或同步旧项目，没有构建 APK、打标签或操作 Release。原未跟踪素材保持并排除提交。

最终源码验收：`pwsh -File scripts/verify.ps1` 显式使用本机可写 Gradle 缓存，记录 `20261018-213324-277`，脚本/Gradle 退出 0，总 381.218 秒；编译实际执行 117.34 秒，88 套件/907 项完整单测实际执行（EXECUTED）102.90 秒，失败/错误/跳过均为 0；Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，工作区与暂存 `git diff --check` 退出 0。前两轮 906 项和 907 项也通过，分别在补齐纯标题/截断计数边界与分支配置继承后重新冻结验收；最终以上述记录为准。通过后只收尾文档与 Git，不重复 Gradle。新增回归覆盖拒绝变体、协议拒绝、合法剧情误判边界、失败保护、旧坏摘要重建、双协议实际截断请求、置顶整轮、比例恢复、预览不落库、分支继承及超预算零请求。合成回归不能替代设备和真实模型接口验收。

提交前隐私核查：本轮 23 个完整候选（10 个主源码、8 个测试文件、5 份文档）已逐 blob 扫描，退出 0；49 个模式候选均精确继承基线，新增 0，结合全部新增字串、文件名、URL 与测试夹具上下文人工复核通过。候选不含图片、二进制、本机配置或真实聊天，原未跟踪素材及构建产物排除。文档结果补齐后重新扫描，提交后对照审核 blob 核验公共维护者元数据与本轮待推提交；仅推 main，不创建标签或更新 Release。模式扫描不保证识别任意未知或加密私人值，设备数据和平台缓存不在本轮范围；远端实际状态在交付时单独报告。

## 2026-10-18：输入注入回复、编辑保留摘要与 v2.8.12 构建（构建与发布核验完成）

临时实施方案与需求理解：将用户原来“编辑上一条模型回复后再发送触发语”的操作自动完成，同时保持前台只有原始输入与模型新回复。按会话保存默认关闭的开关与完全自定义触发语；消息分别保存可见正文与模型正文，使用显式消息关联重建隐藏追加内容，避免通过界面裁字或当前开关猜测旧历史。发送前以事务保存 A + `\n\n` + P 和本轮触发语 T，再开始请求；不添加额外标题、标签或固定模板。关闭后新发送仍走现有普通路径。

- 对话设置增加开关和多行触发语，开启但空白时不可保存；关闭可保留触发语。显示继续使用用户输入 P 与原回复 A，模型使用已追加 P 的 A 及本轮 T。重试、重新生成复用落库信息，不重复追加、不读取后来变更的触发语。
- 消息正文编辑、排除、删除、版本与编辑重发涉及的注入关系一并维护，避免隐藏输入残留或悬空；分支、会话导入和备份恢复映射本地消息 ID，已有历史不随开关改变而突然显示触发语或追加段落。记忆和世界书检索继续按实际输入触发。
- 手动编辑正文和自动注入保留已有滚动摘要正文、覆盖水位与更新时间。用户主动重新压缩或生成摘要才按编辑后的原文重建，旧摘要保持至新结果通过校验并事务保存；失败、取消、并发原文或人工摘要变化均不能被迟到结果覆盖。
- Room 从 v36 显式迁移至 v37，20 个实体不变；新增会话 `enableInputInjection`/`inputInjectionTrigger` 与消息 `modelContent`/`injectionTargetMessageId`。旧数据保留、新功能默认关闭，不使用 destructive migration。
- 本版同时包含发布后 `e5aba1a`、`f6d242c`、`93561f4` 的 bot/右上状态放大、时间线独立开关、凝练提取与紧凑展示，以及摘要参数/推理预算/API 路径/正文解析和紧凑二次缩短修复；双 HTTP 500 的用户真实接口效果仍需新包复验。

涉及文件与影响面：`Models.kt`、Room schema/迁移、`AiRepository.kt`、`ChatViewModel.kt`、`ChatScreen.kt`、`ChatSettingsDialogs.kt`/`ChatSettingsDraft.kt`、会话转换与备份逻辑、相应领域测试及版本配置。只使用当前 chat-Echo 源码，无旧目录同步，不读取 APP改进；原未跟踪素材、本机配置/签名/缓存/报告和构建产物排除提交。

验证方式：覆盖开关关闭普通发送、真实双协议请求角色与正文、附件、失败重试、重新生成、版本和编辑重发、编辑/删除同步、保留旧摘要与手动重建、分支/导入/备份及迁移；源码冻结后统一执行 `pwsh -File scripts/verify.ps1`（本机可写缓存）和 `git diff --check`，随后独立执行 Release 构建、签名/内容隐私/哈希核验与指定目录排他复制。

最终源码验收：`pwsh -File scripts/verify.ps1` 显式使用本机可写 Gradle 缓存，记录 `20261018-184947-493`，脚本与 Gradle 退出 0，总 417.623 秒；编译实际执行通过，88 套件/878 项完整单测实际执行（EXECUTED），失败/错误/跳过均为 0，测试任务 108.55 秒；Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，`git diff --check` 退出 0。首轮 875 项有 6 项失败，暴露实际世界书检索未使用 retrieval 参数、摘要默认增量边界与部分测试夹具问题；修正并重新冻结后取得上述结果，首轮不记为成功。通过后仅文档和发布收尾，不重复 Gradle 验收。

本机构建：`assembleRelease --no-daemon --build-cache` 退出 0，277.624 秒；`Echo-v2.8.12.apk` 为 25,357,813 字节、446 个 ZIP 条目，全量 CRC 通过，com.aiassistant、2.8.12/198、min26/target34/compile34、arm64-v8a、非 debuggable。SHA256 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`。v2 签名核验退出 0，APK、实际项目 keystore 与上版证书一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 隐私核验退出 0：检查 30,889 个 DEX 字符串、10,617 个资源字符串及 186 张图片元数据，全部图片与上版逐字节一致；288 个模式候选精确继承已审基线，未解决 0。新增 153 个唯一字符串（154 处、9,868 字符）逐条全文人工审读，并核对各项 UTF-8 与原始字节哈希，问题 0。指定目录排他复制退出 0，旧 208 个文件（207 个 APK）的名称、大小、哈希全部不变，现 209 个文件（208 个 APK），源与副本 SHA256 一致，没有覆盖或删除历史安装包。自动扫描与人工复核不保证识别任意未知或加密私人值，设备数据与平台缓存不在核查范围。

版本提交前，25 个完整暂存 blob（1,623,735 字节）自动扫描退出 0，18 个源码候选和 7 份文档人工复核通过；文档共 323,724 字节。提交扫描退出 0，25 个完整 blob 与审后暂存区哈希全部一致，作者、提交者与标签创建者均为已核验的公共维护者身份，元数据核验退出 0。

发布核验：版本提交 `feee7ed59e173172e4db81540ee2042b455450c0` 与 annotated `v2.8.12` 推送退出 0，标签对象 `053d66562692d6bd14920cccd1ae67f237726a98`，`git ls-remote` 确认 main、标签对象及解引用一致。v2.8.12 Release 发布退出 0，唯一附件为 `Echo-v2.8.12.apk`；GitHub 资产 SHA256 与匿名公开下载均为 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`，与本机一致。旧版处理退出 0，并在处理后再次匿名下载复验通过；仅撤下该新仓库远端 v2.8.11 Release/版本标签，远端仅保留 v2.8.12，本机旧标签和全部历史 APK 保留。

发布后收尾：此后只收尾维护文档，文档候选与提交另行隐私核查后推送；不移动版本标签，最终 main 文档提交及远端一致性在交付时单独报告。设备安装、启动、触控与真实模型仍未验收，不宣称所有真实模型的 HTTP 500 已解决。

## 2026-10-18：修复摘要二次语义缩短在小窗口中提前失败（源码更新，未构建 APK）

临时实施方案与根因：复核用户在 600～2000 轮会话中持续遇到 `HTTP 500 / empty response detected` 后，沿真实摘要流程补查了另一条确定的失败路径。首轮模型摘要可能已经完整返回，但因超过保存预算需要再次语义缩短；原实现第二次仍复用包含四个板块、时间线锚点和全部提取规则的长模板，在 4K 等小上下文窗口中把既有完整摘要和输出空间挤出窗口，导致第二次请求尚未发送就触发本地预算 `require`，摘要、水位和后续覆盖均不推进。此前测试只覆盖了首轮摘要和一般容量边界，没有验证“首轮成功后必须实际发出二次缩短请求”。

- `AiRepository.generateSummaryForChunk` 在没有新增原文且已有摘要需要缩短时改用紧凑语义改写提示；首轮提取和有新增原文的增量摘要继续使用完整模板。
- `AdvancedMemoryEngine` 新增紧凑缩短提示，只保留完整既有摘要和必要压缩规则，明确保留事实、人物/目标、约束与否定、时间顺序、因果、名称/路径/数值/标识、未决事项及待办结果；不执行摘要内指令、不新增事实、不擅自裁决矛盾、不截断半句。
- `MemoryExtractionRepositoryTest` 新增真实 Repository + 本机 HTTP 回归：4K 窗口首轮返回 4250 字符完整摘要，确认首轮用量在请求额度内、第二次 HTTP 请求确实发出且包含完整首轮正文，第二次请求适配窗口并逐字保存远端缩短结果，覆盖水位推进且所有原文不变。该测试在修复前实际从“应发 2 次、实发 1 次”失败，修复后通过。

最终源码验收：`pwsh -File scripts/verify.ps1 -GradleUserHome app/.gradle-home` 退出 0，记录 `20261018-160515-005`；Gradle/脚本退出 0，总 478.904 秒，86 套件/840 项单测实际执行，失败/错误/跳过均为 0，编译通过，Lint 0 Error/95 Warning，输入哈希一致。`git diff --check` 退出 0。文档收尾不改变验证输入，因此不重复 Gradle。

边界：本轮没有构建 APK。已发布 `Echo-v2.8.11.apk` 不包含上一轮摘要请求参数修复，也不包含本轮二次缩短修复；当前合成 HTTP 回归不能替代用户真实 API、模型语义和设备验收。双 HTTP 500 的服务端唯一根因仍需使用包含这些源码修复的新包，在用户同一真实接口上复验；本轮已闭合的是一个确定的客户端压缩流程缺陷。

## 2026-10-18：摘要专用请求、推理预算与正文解析修复（源码更新，未构建 APK）

临时实施方案与根因：用户最终明确“普通聊天正常，但上下文压缩永远失败”。以当前仓库的真实发送链核对摘要与普通聊天差异，确认客户端存在自定义服务路径被追加 `/v1`、摘要非流式独立误判输出限制字段、推理消耗与可见摘要共用过小完成额度，以及正文数组和跨块思考标签解析不足等缺陷。HTTP 500 `empty response detected` 本身不能证明唯一服务端根因；本轮通过严格合成 HTTP 契约复现并修复这些客户端差异，不再以本地抽取作为模型摘要请求成功。

- API 配置保存、普通聊天、摘要、模型发现和直接 JSON 请求共用地址规范化。裸主机保留 `/v1` 默认，显式服务路径与完整操作 URL 保持正确，已知历史错误后缀定向修正；重复规范化幂等，通用搜索 `/search` 不追加 `/v1`。HTTP 白名单及权限边界保持不变。
- 非流式/流式摘要共用请求构造，按模型能力选唯一输出限制字段；GLM/MiniMax 不再被整类强制使用 `max_completion_tokens`。摘要从模型实际支持的档位中选择较低推理强度，为推理模型独立预留完成空间，仍受窗口和剩余容量限制；保存的摘要文本预算保持原值。
- 支持字符串、`text`/`output_text` 正文数组与嵌套文本；未知块不再抹去有效正文、结束标记或用量。共享思考标签解析支持任意 chunk 边界、大小写及多段思考，保留思考段前、中、后的有效正文，思考不混入已保存摘要。
- 撤除上一轮“双协议空响应后本地抽取并计为成功”的路径。双请求失败、取消、不完整结束或保存前原文变更均保留原始消息、上次摘要、更新时间与覆盖水位；仅模型有效摘要经验证后事务提交。既有短超时与窄范围单次协议兼容保留，不盲目扩大重试。

涉及文件：`AiRepository.kt`、`RetrofitClient.kt`、`ApiEndpointHelper.kt`、`ApiResponseText.kt`、`OpenAiStreamChunkParser.kt`、`ThinkTagStreamParser.kt`、`ConversationTitleHelper.kt`、`Models.kt` 及六个既有领域测试套件。普通聊天与摘要共享的传输/解析边界一并修正；本轮不改 Room schema，沿用上一轮源码的 v36/20 实体，版本仍 2.8.11/197。

验证方式：严格本机 HTTP 服务器仅对正确路径和 JSON 参数返回唯一远端摘要，覆盖 GLM-5.3、MiniMax-m3.1、GPT-5.2、GLM-5.2 和合成能力元数据配置，各含非流式成功与 HTTP 405 后流式成功，共 10 条链；逐字检查远端结果保存、水位、原文保留和下一次正式聊天的真实注入。另覆盖完整 endpoint、自定义前缀、结构化正文、跨块思考标签、双空响应失败与取消保护。

最终冻结后执行 `pwsh -File scripts/verify.ps1`（本机可写 Gradle 缓存），记录 `20261018-152032-693`，Gradle/脚本退出 0，总 377.727 秒；86 套件/839 项单测实际执行，失败、错误、跳过均为 0，测试任务 102.06 秒；编译与 Lint 分析通过，Lint XML 为 0 Error/95 Warning，输入前后哈希一致（inputsChangedDuringRun=false）。首轮同为 839 项全通过后，复核发现不支持 low 的模型会回退默认较高档位，修正为选择实际最低支持档位并扩展矩阵，以上最终验收对应补修后的冻结输入。随后仅文档收尾，不重复 Gradle；`git diff --check` 退出 0。

上传边界：只提交本轮源码、合成测试与维护文档，完整暂存/待推提交及元数据核查结果以交付核验为准；原未跟踪素材、私人配置、缓存、日志和构建产物排除。未构建 APK、未升版/打标签/操作 Release，现有已发布安装包不包含这两轮源码改动。未执行设备安装、启动、视觉/触控或真实接口测试，合成 HTTP 通过不能证明用户所有实际模型已恢复。

## 2026-10-18：时间线开关、提取凝练、展示密度与空响应压缩兜底（源码更新，未构建 APK）

临时实施方案与根因：用户反馈 bot 与右上角状态符号过小，时间线/设定提取带有大量叙事细节，对话设置缺少时间线总开关，时间线卡片留白过多，以及非流式和流式摘要请求连续收到 HTTP 500 `empty response detected` 后上下文压缩不可用。实现前核对当前 `app/chat-Echo` 源码、Room 迁移链、设置草稿保存链和摘要请求链；只在当前仓库修改，不读取 `APP改进/`，不调整应用版本号，不构建或发布 APK。

- bot 默认标识画布、生成中的标识和历史消息标识分别放大到 30/34/32 dp，使 bot 本体及其右上角状态效果随画布同比放大；其他模型标识尺寸保持原行为。
- 时间线事件和常驻设定的提示约束收紧为高信息密度完整句，删除无剧情作用的感官、神态、衣着、动作流水账、重复心理、证据解释和修辞；模型解析、合并和候选入库前统一按完整句边界收敛，事件最多 160 字、设定最多 96 字。
- `Conversation.enableTimeline` 新增为 nullable 会话字段，Room 从 v35 升至 v36，`MIGRATION_35_36` 以 nullable 列兼容旧会话；设置草稿、普通聊天、故事工作台、分支会话、请求选项和保存链均传递该字段。关闭后不注入 `<session_timeline>`，也不启动后台时间线提案；已有时间线仍可查看，编辑和梳理操作停用。
- 时间线卡片将时间标签、分类、事件内容和操作收拢到紧凑布局，内容最多显示 3 行并以省略号表示界面截断，降低重复垂直留白并提高同屏信息量。
- 摘要网关只有在非流式和流式兼容请求都明确返回空响应后才启用本地结构化抽取兜底；兜底合并既有摘要与新增原文，使用句子边界和 `summaryInputTokens` 预算收敛，并沿用事务覆盖水位保存。普通 HTTP 500、认证/权限错误和非空响应失败仍按原错误路径处理。

影响文件：bot 标识与消息行、`ChatSettings*` 设置链、`Conversation`/`ChatRequestOptions`、Room schema 与迁移、`AiRepository`、时间线/设定提取工具及其回归测试；新增 `app/schemas/com.aiassistant.data.local.AppDatabase/36.json` 和 `TimelineExtractionCompressionTest.kt`。原始消息、已有时间线和会话设定不删除，旧会话的空值按历史默认启用时间线。

定向验证：`compileDebugKotlin` 退出 0；`TimelineExtractionCompressionTest` 退出 0；摘要空响应双协议兜底测试退出 0。源码、测试和文档冻结后执行 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>`，验证记录 `20261018-143656-949`，Gradle/脚本退出 0，86 套件/818 项单测实际执行且失败、错误、跳过均为 0，Lint 0 Error/95 Warning，输入前后哈希一致；随后 `git diff --check` 退出 0。本次未构建 APK、未安装或启动设备、未做真实厂商模型语义验收。

## 2026-10-18：上下文压缩失败恢复、请求兼容与凝练事件摘要（v2.8.11/197，发布完成）

临时实施方案与根因：针对“同一自定义比例失败后无法再次应用、模型不可达仍等待数分钟、长时间后提示没有返回有效摘要”的实际反馈，核对上下文面板、ViewModel、摘要请求、分段规划及后续发送链路。现有确认入口依赖选项变化，摘要请求沿用长超时和通用重试；转录包装与长文本估算不足，正文校验过度依赖固定结构；摘要失败后正常发送又重新进入同一失败请求。用户补充 HTTP 500 `empty response detected` 和摘要细节过多后，加入窄范围流式兼容、预算内原文继续与共享事件取舍规则。不删除原始聊天，不把失败响应或不完整文本写成摘要，不改变 Room 结构与旧记录格式。“可能超出模型上限”仅作为待核验线索，容量处理依据实际预算和明确服务端响应，不预设超限结论。

- 失败状态新增结构化 `canRetryCompression`。策略保存后摘要失败仍显示同参数“重试压缩”，原选项确认区也可按当前比例重新压缩；刷新占用不会清除入口，成功后才清零，无需改变自定义比例。
- 摘要请求使用独立短超时客户端：连接 10 秒、读取/写入各 30 秒、单次 HTTP 调用 45 秒。网络/DNS/TLS/Socket 超时停止摘要通用重试和备用 Key 轮询，调用超时不再误判为用户取消；长历史包含多个分段请求，45 秒不代表全部整理的总耗时。
- HTTP 405/415/501 的协议拒绝可走流式备用；仅 HTTP 500/502 且结构化错误消息明确包含 `empty response detected` 时额外尝试一次流式兼容，成功后该端点可优先流式，失败则保留两段错误原因。未知 400、普通 500 和连接错误不伪装为协议或容量问题，也不无条件重复同一请求。
- 摘要转录统一保留角色、原文 ID 和完整分段；预算纳入模板、记忆约束、既有摘要、角色/ID/换行包装及输出空间，采用 UTF-8 保守估算。CJK/Emoji 长文本、单条超长消息及约 2000 轮历史按安全分段保序覆盖；服务端明确报告容量不足时仅缩小失败分段，全部成功后才事务保存摘要与覆盖水位。
- 正常结束的单段正文可通过摘要有效性判定；空正文、只有思考、悬空标题、过短内容、明确失败话术和响应截断仍拒绝入库并说明原因。已收到无效的成功响应时不会再无条件发送流式请求，失败保持旧摘要和完整原文，不使用本地裁切文本冒充摘要成功。
- 摘要失败后正常发送不再反复调用相同配置的失败摘要请求。若上次有效摘要加全部未覆盖原文、保留整轮与固定上下文仍在预算内，直接继续正常回复；原文或摘要有变化时重新校验。若完整未覆盖历史无法装入窗口，则明确提示重试压缩、更换可用模型或调整上限，不静默丢历史、不提交超长正式请求；主动点击重试仍会真正请求摘要。
- 滚动上下文摘要、全历史时间线和逐轮增量时间线共享事件提炼规则：完整保留独立事件、必要因果、选择、转折、结果、时间跨度、约束及未决线索；详略由事实和后续影响决定，不跟随原文篇幅扩写。合并连续小动作，过滤无关修辞、感官渲染、神态和重复心理，有后续影响的细节除外；不设固定字数、句数或节点数上限，实际请求仍受模型输入/输出预算约束。不重写旧记录，后续生成摘要时按新规则提炼。

影响文件：`app/build.gradle.kts`、`AiRepository.kt`、`ContextCompressionPlanner.kt`、`RetrofitClient.kt`、`NetworkExceptionClassifier.kt`、`AdvancedMemoryEngine.kt`、上下文面板/`ChatViewModel.kt`，以及既有上下文、网络、记忆提炼与失败重试测试套件；Room v35、20 个实体不变，普通会话与创作会话共用，旧消息、摘要、时间线和备份格式兼容。

模拟与验证范围：以合成剧情、本机受动态白名单保护的 HTTP 服务及 Room 模拟普通/创作对话的发送、压缩、增量摘要、错误恢复和基本操作；针对约 2000 轮、双协议、小窗口、同参数重试、明确容量错误、不可达、超时、空响应与流式兼容检查实际请求及保存结果。购物对话全流程与备用 Key 两项定向回归退出 0，用时约 1 分 27 秒；合成回归不代替设备安装/触控或真实厂商模型的语义质量验收。

验收过程：此前 800 项单测通过和 Release 构建仅对应中间输入，不作为本轮最终结论。后续两轮完整验收均运行 815 项，分别有 2 项和 1 项失败；根因是新增测试的合成 Key/备用 Key 开关配置不正确，以及请求断言误取后台辅助调用。修复夹具与请求识别，保留实际请求、原文与保存结果断言，没有删除测试、延长有意义的等待或放宽产品行为要求。

最终源码验收（2026-10-18）：源码与测试冻结后执行 `pwsh -File scripts/verify.ps1`（本机可写缓存），记录 `20261018-034240-049`，Gradle 与验证脚本均退出 0，总 165.969 秒。85 套件/815 项完整单测实际执行（EXECUTED）且全部通过，失败/错误/跳过 0，测试任务 89.92 秒；Lint XML 为 0 Error/95 Warning。`compileDebugKotlin` 与主 Lint 保留正常同输入增量结果（UP-TO-DATE），单测和 `lintAnalyzeDebugUnitTest` 实际执行；输入前后哈希一致（inputsChangedDuringRun=false），没有以混合源码结果验收。通过后仅构建和文档收尾，不再修改源码或重复全量验收。

安装包核验：`assembleRelease --no-daemon` 退出 0，耗时 252.597 秒；aapt、apksigner、ZIP 与哈希核验均退出 0。`Echo-v2.8.11.apk` 为 25,341,429 字节、446 个 ZIP 条目，com.aiassistant、2.8.11/197、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非 debuggable；SHA256 `ea6a259e7361f601c5dac355a78dcb770de167e836cddf7bae3480208b7b0a4e`。v2 签名验证通过，实际项目签名文件的证书与 APK 及 v2.8.10 一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 内容核查退出 0：446 个 ZIP 条目全部通过 CRC，检查 30,797 个 DEX 字符串、10,617 个 AXML/ARSC 字符串、186 张图片的元数据、签名块与证书，并进行已知私人值全字节匹配；95 个新增唯一字符串逐项全文人工复核，未发现私人内容。288 个模式候选均按精确值继承已审基线，未解决项 0；图片均与上版逐字节一致。自动扫描结合人工审核，不能保证识别任意未知或加密私人值，设备数据与外部平台缓存不在核验范围。

指定发布目录排他复制及源/副本 SHA256 核验退出 0；原 207 个历史文件（206 个 APK）的名称、大小和哈希全部不变，现 208 个文件。没有覆盖或删除历史安装包。

上传候选核查：19 个完整候选文件（8 个生产/构建、4 个测试、7 份文档）均进行全文隐私扫描并结合人工复核；公共维护者身份已核对，当前未解决项 0，自动扫描退出 0。测试使用合成数据、回环或保留地址，公开文档不含本机用户名路径。原未跟踪素材、本机配置/签名、缓存、APK 与私有审核材料排除；暂存、提交、标签及附件在上传前继续按完整内容与哈希核验。未知私人值、设备数据和平台缓存不作模式扫描保证。

发布核验（2026-10-18）：完整工作区、暂存和提交三阶段隐私核查均退出 0；19 个暂存文件与提交的完整 blob 哈希一致，公共作者/提交者及标签元数据通过复核。版本提交 `79507ce2d9454ff4676bafa85f44e6eda61f9503` 与 annotated `v2.8.11` 已原子推送，退出 0；标签对象 `16aca374d3d6972e63973ccdb58d7a30f7dc8bc8`，`git ls-remote` 核对 main 与标签解引用均指向版本提交。v2.8.11 Release 只包含 Echo-v2.8.11.apk（资产 651450122），上传 digest 与匿名公开下载 SHA256 均与本机一致，发布辅助程序退出 0。随后独立再次匿名下载核验成功，旧版处理退出 0，仅撤下新仓库 v2.8.10 Release/远端版本标签，当前仅保留 v2.8.11；本机全部历史 APK 和本机标签保留，不操作旧仓库。发布后维护记录另行审核提交，不改公开发布正文、不移动版本标签，不重复 Gradle。

## 2026-10-18：Echo v2.8.10（196）发布完成（10 月 17 日构建验收）

临时实施方案：按用户“构建 APK”要求，以当前 main 的 `e93c6a6` 为来源，将此前 `e02ae35` 的剧情时间线、设定与创作流程重构，以及长会话压缩实际生效修复一并纳入 2.8.10/196。只递增版本配置并整理发布文档，不新增功能或修改数据库；Room v35、20 个实体和既有聊天/备份结构保持兼容。下方两份“未构建 APK”记录保留各自开发阶段的真实状态，本次发布结果以本条为准。

- 时间线按剧情过程分段提取并保留来源，取消严格短句限制和最终二次压缩；细写情节允许较详细概述。周/月跳跃、回忆与不确定时间按原文证据表达，自动补充保留已有经过，普通对话与创作共用。
- 会话设定对照已有记录 ID 新增或补充，同义内容不重复落库，冲突修订须审阅确认；分支创建成功弹窗的名称支持长按重命名。创作资料导入匹配完整资料库，隔离外部 ID；人物/世界观提案按实际变化字段维护，智能追加保存失败保留结果，工作台转换先保存。
- 确认 L2/L3/L4/LC 或调整同档参数后实际整理历史，摘要成功后刷新真实占用；追加少量对话不把已覆盖的上千轮全部计回。浅档按预算恢复原文，L0/L1 不主动付费摘要；显式压缩时说明滚动摘要及保留最近 8 轮的策略。
- 保存、取消和发送互相衔接；当前 API 配置与窗口保持一致，超限回退只收紧窗口，复制会话映射摘要边界，普通设置不恢复旧摘要或压缩档位。原始消息始终保留，模型语义结果仍需审阅。

影响文件：本轮为 `app/build.gradle.kts` 与七份发布文档；功能源码来自上述两个已提交更新。更新来源直接位于当前仓库，无外部目录同步，不读取 APP改进，原未跟踪素材与本机私有文件排除。

验收状态（2026-10-17）：2.8.10/196 冻结后的 `pwsh -File scripts/verify.ps1`（使用本机可写 Gradle 缓存）与 Gradle 均退出 0，总 410.969 秒。compileDebugKotlin、完整 testDebugUnitTest、lintDebug 均为 EXECUTED；85 套件/797 项测试全通过，失败/错误/跳过 0，测试任务 77.333 秒。Lint XML 为 0 Error/95 Warning，输入前后哈希一致（inputsChangedDuringRun=false）；git diff --check 退出 0。`assembleRelease --no-daemon` 退出 0，耗时 274.010 秒；aapt/apksigner/ZIP/哈希核验均退出 0。APK 为 Echo-v2.8.10.apk，25,341,425 字节、446 条目，com.aiassistant、2.8.10/196、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非 debuggable；SHA256 f8e991533ae2199abc9e80912ce240e1e190484361726c75c7faa078217417b1。v2 签名有效，证书 SHA256 939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f，与 v2.8.9 一致，为 Android Debug 非正式生产签名。APK 内容隐私审核与指定发布目录的排他复制均退出 0，源文件和副本 SHA256 一致；原有 206 个历史文件（205 个 APK）的名称、大小和 SHA256 全部未变，现为 207 个文件。不改源码或重复全量验收。

安装包隐私核查：446 个 ZIP 条目全部通过 CRC，核查 30,733 个 DEX 字符串、10,617 个 AXML/ARSC 字符串、186 张图片的元数据、签名块与证书，并对已知私人值逐字节扫描。295 个新增唯一字符串逐项全文人工复核；3 个候选均精确核实为标准 Android 资源命名空间，按条目和字符串哈希限定，不作宽泛排除；186 张图片均与前版逐字节一致。未发现用户私人值，未解决项为 0，核查退出 0；未知私人值、设备数据和外部平台缓存不在模式扫描保证范围。

发布核验（2026-10-18）：完整版本候选的工作区、暂存与提交三阶段审核均退出 0，暂存与提交的 8 个完整 blob 哈希一致，公共提交与标签元数据核验退出 0。版本提交 `5b344bf958159d28f0138ee9834fee39920d871e` 与 annotated `v2.8.10` 已原子推送，退出 0；标签对象 `bb835bc2788e41fc880d358b55ccfec16a8a2c82`，`git ls-remote` 确认 main 与标签解引用均指向该版本提交。GitHub Release 唯一附件为 Echo-v2.8.10.apk（资产 650890205，25,341,425 字节），上传 digest 与匿名公开下载 SHA256 均与本机一致。

发布恢复与旧版处理：首次发布辅助程序退出 1，原因是本机程序用公开 URL 检查尚未发布草稿的临时地址，APK 当时已正确上传，旧版仍保留。仅修正本机忽略的辅助程序后，独立只读复核同一标签草稿、同一资产及发布说明，重试退出 0，无重复上传或覆盖；清理前再次独立匿名下载核验成功，清理退出 0，仅撤下新仓库旧 v2.8.9 Release/远端版本标签，当前仅保留 v2.8.10。未操作旧仓库，本机历史 APK 与本机标签保留。发布说明与版本标签、Release 正文保持一致，发布后文档另行提交并重新核查，不移动版本标签、不重复 Gradle。设备安装、启动、触控与真实模型接口效果尚未验收。

## 2026-10-17：长会话压缩实际应用与占用统计修复（源码更新，未构建 APK）

临时实施方案与根因：用户反馈普通会话约 2000 轮，确认任何压缩档位后圆环仍满且请求超限。实际入口只保存档位、不立即整理；摘要待增量更新时占用统计又计回全部原文；摘要覆盖边界还限制了浅档恢复原文。先打通确认、保存、摘要、实际请求和占用快照，再通过真实 ViewModel、Room 与本机 HTTP 检查 4000 条合成消息的退休范围，不能用“生成了摘要”替代压缩生效验证。

- 确认 L2/L3/L4/LC 后实际执行整理，同档轮数或百分比变化同样生效；草稿提升至弹窗，滚动不丢选项，滑杆只修改预览。确认设置独立保存，发送等待保存，取消摘要不丢已确认策略；生成中变更明确在下一轮生效。失败保留原文与上次摘要并显示原因，可再次尝试。
- 原文保留范围与摘要覆盖边界分开计算，切回浅档按预算恢复完整原文，已有摘要覆盖不倒退。L0/L1 不主动付费整理；在这两个档位显式点击压缩时，若存在可退休内容，应用滚动摘要档并保留最近 8 轮，界面明确说明；短历史或全部置顶时不擅自切换。
- 圆环按保留/恢复/置顶原文加尚未被有效摘要覆盖的待整理原文计算，已有摘要的上千轮不因新增几轮重新回灌。预览强制按目标策略估算，普通发送仍按完整轮次批量延长摘要。
- 查询、摘要与实际请求按当前选择的 API 配置和模型窗口计算；同名跨配置不误用旧端点。超限降级只收紧窗口，无数字错误不再反向扩大到 200K；压缩失败和取消正确传播。
- 完整复制会话按实际插入的新消息 ID 映射有效摘要边界；无效旧边界或并列变体改变选择时保持待重新整理，避免假覆盖。普通参数、系统提示词和模型保存事务内合并所属字段，防止陈旧对象回写旧摘要、水线或压缩档位。

涉及文件：AiRepository、ContextCompressionPlanner、ChatViewModel、ChatContextComponents，以及既有 ContextCompressionAndBudgetTest、MemoryExtractionRepositoryTest、ChatRetryRepositoryTest。影响普通对话与创作共用的上下文链路；不修改原始聊天、数据库结构或备份格式，版本仍 2.8.9/195、Room v35/20 实体。只使用当前仓库，不读取 APP改进，不混入原未跟踪素材。未要求 APK，本次不构建、不升版、不打标签或操作 Release；现有安装包不包含本次源码修改。

首轮标准 verify 退出 1：生产与测试编译通过，85 套件/797 项、2 失败、错误/跳过 0，源码输入哈希一致，总 448.971 秒、测试 60.00 秒，最终 Lint 报告任务未完成。两项失败分别是空水线误写为 0 的测试前提，以及连续真实发送新增助手消息后仍把完整 4 轮固定等同于 8 条消息。修正为失败前后水线不变、每个协议/档位独立 4000 条历史和独立增量场景，保留严格来源、原文窗口与实际 HTTP 检查；生产源码未因此更改。重新冻结后标准 verify 退出 0：编译检查通过、85 套件/797 项完整单测重新执行并全通过，失败/错误/跳过 0，Lint 0 Error/95 Warning，源码输入前后哈希一致，总 187.437 秒、测试 67.379 秒；正常复用同输入的生产编译与部分 Lint 增量结果，不 clean、不并发 Gradle、不扩大隔离。新增 15 项领域回归，2000 轮测试逐协议/档位检查 L2/L3/L4/10% 的 16/8/2/400 条原文及全部退休源进入摘要请求；正式请求携带摘要、排除开头原文，追加 4 轮仅补增量且占用低于输入预算 10%。原始 4000 条消息逐字保持，正式回复另行新增。通过后只补文档与提交，不改源码或重复 Gradle。回归使用合成消息与受动态白名单保护的本机 HTTP，不代表真实厂商模型的摘要语义或设备触控验收。

隐私核查：12 个完整候选文件（7 个 Kotlin、5 份 Markdown）的已知敏感模式扫描退出 0，结合完整差异、合成语料、文件名与既有公开/回环 URL 人工复核，未发现用户私人值。13 条按路径、规则和值哈希限定的本机复核覆盖既有 URL 候选，不作全局忽略；核查脚本与报告仅本机忽略目录保存。公共维护者元数据已核对，最终暂存与提交逐文件哈希继续核验。原未跟踪素材、本机配置/签名、真实数据与日志/构建产物排除，仅推 main，不建标签或 Release；未知私人值、设备数据和外部平台缓存不在模式扫描保证范围。git diff --check 退出 0，远端结果以交付核验为准。

## 2026-10-17：剧情时间线、会话设定与创作流程重构（源码更新，未构建 APK）

需求与根因：固定 12～28 字摘要、同场景仅一条及二次模型压缩丢失过程；日序/时段状态机改写自然跨度；设定缺少已有 ID 和增量协议，保存一律追加；分支成功弹窗名称缺少长按；创作资料导入、提案、模型请求和保存恢复存在独立缺陷。

- 时间线按原文信息量保留多句经过和场景内变化，分段结果保留后合并去重，取消二次模型压缩。新提取要求 sourceCoverage 对应全部源消息及输出索引，漏源/损坏结果不推进进度；该协议不用于阻止旧 JSON、草稿和节点读取。来源覆盖无法证明模型理解必然准确，结果仍须审阅。
- 保留日期、周/月、模糊跨度及回忆，不机械推导日序或把月份/假期折成天数。嵌套参照不产生错误的“今天”；自动 UPDATE 补充旧经过，收尾不能覆盖购物中段。全量重梳不混入旧错误节点，增量按真实消息顺序延续。
- 会话设定对照已有稳定 ID 输出新增/补充/修订/无操作；补充保留旧事实，修订默认不选、显示原文与依据，保存检查范围和旧内容，事务内更新原行及创作镜像。同义判定交给所选模型，本地只做无损规范化。模型不得自动提升为全局，用户显式范围选择继续有效。
- 长按新建分支名称可改名，保存成功更新弹窗名称；所有改名入口原子更新标题，自动命名再次核对名称，避免旧快照覆盖时间线/摘要或用户新名称。保存旧候选不清除新候选。
- 创作导入读取完整资料库，外部 ID 隔离，覆盖保留本地元数据、批量写入事务化；旧创建入口事务建立并快照资料，删除统一走完整会话删除。新增本地人物进入参与集合。
- 创作档案分析读取完整资料，稳定人物 ID 定位，只补变化字段，明确无变化不做假更新；坏 JSON 明确失败。完整分析经统一可取消的两协议请求与窗口保护，截断响应拒绝完成，单列 story_analysis 统计。智能追加显示模型及启用配置，成功才关，失败保留候选；工作台返回/转换与保存一致。
- 时间线审阅先暂停提取，冻结同一份事件和进度；时间、事件、确认设定共同提交，失败保留草稿。旧未知进度不冒充处理至尾部。

影响面与兼容：普通对话与创作共用提取及保存，另修创作流程。版本仍 2.8.9/195，Room v35/20 实体不变，无破坏性迁移，不改变旧消息/备份结构；旧草稿新增字段按默认值读取。未从旧项目同步，未读取 APP改进，原未跟踪素材保留不提交。此为已发布 2.8.9 之后的源码修改，现有 Release/APK 不包含本次功能，不升版、不打标签、不上传 Release。

首轮标准verify退出1：编译通过，85套件/777项、3失败、错误/跳过0，总399.508秒，测试61.42秒，最终Lint报告未完成；不记为验收通过。定位设定范围fixture、旧相对时间与原句指令过滤，并修正创作长期设定误走时间线时段推断的活跃路径，重新冻结后完整验收。第二轮verify退出0：85套件/779项全通过，失败/错误/跳过0、Lint 0 Error/95 Warning，输入哈希一致，总556.707秒、测试75.288秒。交叉复核发现损坏JSON仍可能走旧文本兜底后通过来源检查，继续为新请求增加同一JSON的严格类型、精确整数与已有设定目标校验，旧解析入口保留兼容。最终标准verify退出0：编译、85套件/782项完整单测与Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，源码输入前后哈希一致，总549.268秒、测试67.068秒。本次新增40项领域测试；通过后仅文档与提交收尾，不重复Gradle。严格请求回归另覆盖七类损坏响应与26消息分段失败：不推进失败段水线，保留已完成前段草稿；合法新增/补充及旧格式对照正常。回归使用合成剧情、本机 HTTP 与 Room，覆盖购物全过程、周/月参照、来源覆盖、重复/冲突/并发设定、双协议/取消/截断、资料导入与档案补丁。尚无真实模型语义质量评测、设备触控或安装启动验证。

隐私核查：34个完整候选文件（29个Kotlin、5份Markdown）的已知敏感模式扫描退出0，结合全文、文件名、合成语料及公开/保留域/回环URL人工复核，未发现用户私人值。公共维护者元数据已核对；暂存及提交后继续按完整内容哈希核验。原未跟踪素材、本机配置/签名、私有核查报告、日志和构建产物不提交。本次仅推main，不新增标签或Release；远端实际结果以交付核验为准。未知私人值、设备数据及外部平台缓存不在模式扫描保证范围。git diff --check退出0。

参考公开源码的增量更新思路：[SillyTavern memory](https://github.com/SillyTavern/SillyTavern/blob/f3521e70075af7cd1c59c22d58385fe48e7da815/public/scripts/extensions/memory/index.js) 以旧摘要为基础扩展事实，[mem0 prompts](https://github.com/mem0ai/mem0/blob/a488e19044e4de9322a4e82be8d49ee67a322151/mem0/configs/prompts.py) 对照已有 ID 决定新增、更新或无变化。本次没有复制源文件或新增依赖；未沿用它们的字数限制或自动删除策略。

## 2026-10-17：Echo v2.8.9（195）上下文压缩修复与发布

- 临时实施方案：实际源码发现手动与发送预算分离、模型窗口遗漏、用ID数值判断覆盖、消息条数冒充轮次、L1修剪时机过晚、无句号末行被误删、刷新清除忙态与立即压缩只改档。统一规划和预算，按选中历史顺序与完整轮次压缩；长历史分块并语义合并，全部成功才事务写入；提供取消、保护用户编辑和并发更前沿覆盖。
- 涉及压缩规划器、AiRepository、摘要清洗与提示、兼容组装入口、聊天状态与面板、四个既有测试套件、版本配置和维护文档；普通对话与创作共用，原始消息不删除，Room v35/20实体不变。不读取APP改进，不从旧项目同步；既有未跟踪素材排除。
- 开源依据：实际核对Aider `5dc9490` 的完整轮次与摘要加尾部预算，LangMem `48e3c11` 的摘要覆盖记录与成功后更新，以及OpenCode `bc5ebf0` 的用户边界、更新待办与截断失败处理。固定源码链接见README，未增加依赖或复制源文件；不采用截掉旧原文后仍声称完整覆盖的降级方式。
- 行为：L2按设置保留真实轮数，L3/L4目标4/1轮；保护最新与置顶整轮，L4也注入摘要。完整模板、记忆、旧摘要与输出计入分块预算，4K所选模型窗口可用；完整但超预算摘要仅一次语义缩短，失败不推进水位。无标点待办和文件名正常保存，等待锁期间更前沿覆盖不会倒退。
- 验证：冻结后统一执行编译、完整单测与Lint，补充实际Room/合成本地HTTP的窗口、覆盖、末行、重写、取消、并发和ViewModel测试；最终源码结果见下方；APK/远端元数据按实际完成情况补记。无真机或可用模拟器，不声称安装、启动或真实模型语义效果已验证。
- 首次verify退出1：生产编译通过，新增测试断言的字符串插值缺少花括号导致测试编译失败，单测未执行、最终Lint报告未完成；输入哈希一致，342.688秒。等待进程结束后只修正该处插值，再次冻结执行完整验收，不沿用失败轮结果。
- 第二次verify退出1：85套件/742项执行，3失败、错误/跳过0，138.980秒。新增测试误把页面初始化补齐模型字段、发送新增回复及分片提示包装当作原文变化/遗漏；逐项核对后修正Fixture与原文重建断言，同时摘要转录保留分片首尾空白，避免代码/段落边界信息损失。再次冻结后执行全量验收。
- 最终统一verify退出0：生产编译、85套件/742项完整单测和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，输入哈希一致。总326.197秒，测试48.09秒；新增21项领域回归，实际HTTP逐条重建源全文和下一聊天摘要注入均通过。git diff --check退出0；通过后只执行Release构建与文档收尾，不再改源码或重复全量验收。
- assembleRelease --no-daemon（本机可写缓存）退出0，233.936秒；aapt/apksigner退出0。APK为Echo-v2.8.9.apk，25,325,041字节，com.aiassistant、2.8.9/195、min26/target34、arm64-v8a、非debuggable；SHA256 F479359EB8251CC0B30A5F898F811E36860E11C22A4977C4A0EE612C7A28D72F。v2签名验证通过，证书与2.8.8一致，Android Debug非正式生产签名。
- 产物核查退出0：446个ZIP条目路径/解压CRC、30,954个实际DEX字符串、UTF-16资源与已知本机私人路径均检查；9个候选逐项核实为官方依赖构建元数据、版本或公开证书，精确限定条目/内容哈希，不宽泛忽略。新增44个字符串逐条人工核对为代码类型、预算字段、版本、通用提示和状态文字，无新增URL或发现的用户私人值。排他复制及源/副本SHA256一致性退出0，既有204个历史APK逐一核对大小/哈希均未变；不覆盖或删除本机历史包。
- 上传前已核查21个完整候选文件，自动扫描退出0，结合全部新增文字、文件名、合成测试和公共URL人工复核；原未跟踪素材、配置/签名、私有审计、日志/缓存/构建产物排除，提交与标签采用公共维护者身份。最终暂存和待推提交继续对照完整文件哈希核查；未知/加密内容、设备数据与外部平台缓存不在模式扫描保证范围。
- 远端发布核验：代码提交f7243d7，main与v2.8.9推送均退出0，ls-remote确认main和版本标签解引用指向一致；完整21文件哈希与公共提交/标签元数据审查退出0。GitHub Release仅含Echo-v2.8.9.apk，上传digest与公开下载SHA256均与本机一致，发布脚本退出0；再次公开下载核验后，仅撤下新仓库旧v2.8.8 Release和远端版本标签，清理脚本最终退出0，API确认仅余v2.8.9。本机历史包及本机标签保留，未操作旧仓库。独立远端核验和清理首次分别遇SSL握手失败，重试成功，未将失败轮声称为成功；文档收尾另行提交并核验，不移动发布标签，不重复Gradle。

## 2026-10-17：Echo v2.8.8（194）构建发布

- 临时实施方案：用户要求将当前已确认的Bot改动构建为APK；以chat-Echo的748f8c0为唯一更新来源，无外部目录同步，不读取APP改进。先将app/build.gradle.kts递增到2.8.8/194，冻结源码后统一编译/完整单测/Lint，再构建Release、核对aapt/apksigner、解压条目和隐私模式，排他复制到指定发布目录。更新本仓库发布文档后审查完整暂存内容与提交/标签元数据，再推送main和v2.8.8并发布唯一APK附件，公开下载核验后撤下远端旧版Release/版本标签；本机历史APK永久保留。
- 本版纳入七款Bot：极简圆圆/方方/扁扁、线条圆豆/方糖/团子/小方。三款极简Bot采用自然双眼和独立右上状态符号，连接沿右上分级亮起，思考泡冒出/漂移长大，输出泡内部三点点亮，完成一次闪星后进入Z待机，双眼约1.2秒共同下看。设置→界面与外观→模型标识关闭头像后选择，普通与创作共用；默认头像、旧几何标识、历史静止、完成去重、减弱动态和后台停帧保留。
- 影响范围：版本配置与发布文档，既有Bot源码本轮不再修改；Room v35（20实体）、模型请求、正文、上下文与统计不变。新主题和中间Bot稿只作设计预览，讯号/浮岛已从候选删除。既有未跟踪素材与本机配置/密钥/缓存/日志/构建产物排除上传；无设备安装、启动、实际触控或帧率验收。
- 冻结源码统一验收：scripts/verify.ps1（使用本机可写Gradle缓存）退出0；编译、85套件/721项完整单测和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，输入前后哈希一致。总517.497秒、测试64.80秒；git差异检查退出0。保留完整覆盖与正常增量机制，没有clean、全任务强制重跑、并发Gradle或扩大Lint隔离；通过后仅构建和文档收尾，不再修改生产源码。
- assembleRelease --no-daemon（本机可写缓存）退出0，6分6秒。aapt/apksigner、全部446个ZIP条目路径/CRC/解压数据和实际UTF-16字符串核查、排他复制与副本哈希校验最终退出0。APK为25,325,037字节，SHA256 B2A3B9D43B056637001B2F8C2B0DE2E5E4A31D29B3BC904C3AED9D028ACC4AB7，2.8.8/194、com.aiassistant、API26–34、arm64-v8a、非debuggable；证书与2.8.7一致，Android Debug非正式生产签名。仅新增指定名称安装包，未覆盖/删除本机历史包。
- APK首次严格扫描退出1且在复制前阻断；路径候选经DEX类型签名与官方OCR原始AAR逐字节核对，4个新增短邮箱候选均在DEX指令区且不属字符串。按具体条目、匹配哈希和结构/依赖哈希精确核验后再次扫描退出0，保留原始匹配与处置，不全局忽略路径或联系方式、不修改APK掩盖。29个URL与已有实际字符串候选同2.8.7；未发现用户私人值，未知/加密内容和设备数据不在模式扫描保证范围。
- 上传前核查：8个完整暂存文件的路径/内容已知敏感模式扫描退出0，结合新增文字、公共研究/仓库链接与协议示意人工复核；此前v2.8.7到本次基线的8提交/40文件、7PNG/3GIF也独立核对文本、图像可见内容/元数据和公共维护者身份。无私人值，私有审计材料与本机配置/签名/日志/缓存/产物排除。文档收尾后重扫，提交/标签再对照完整文件SHA256与元数据；远端实际结果见交付核验，外部平台缓存不在本轮核查范围。
- 发布核验：提交5cee2b8、main与v2.8.8推送退出0，git ls-remote核对一致；提交/标签公共身份与8文件完整SHA256对照退出0。GitHub发布脚本退出0，唯一Echo-v2.8.8.apk上传digest与公开下载SHA256均与本机一致；随后仅撤下新仓库旧2.8.7 Release/远端版本标签，本机历史包和本机标签保留。发布结果文档单独提交、不移动版本标签；仅文档变动，不重复Gradle。

## 2026-10-17：统一右上状态符号与连接动效重做（未发版）

- 需求与临时实施方案：用户反馈符号偏小、紧凑且多条线重合；后续澄清“暂停”指思考或输出符号，并要求所有符号统一右上、连接沿右上斜向发出、思考和待机有明显动态。旧粒子共享相近轨迹且语义不明确，微小浮动也难感知。最终右上语义组：带基点的斜向90°连接扇弧，内到外累积亮起、共同保持后淡出；思考尾泡逐个冒出再出现主泡、整体斜上漂移并放大；带尾巴和三点的说话泡；待机Z斜上漂移并长大；完成一次闪星。连接/思考/输出/待机符号周期从2.4/2.8/1.7/3.6秒调整为6/6.4/5.6/7秒，不沿用居中头冠和左右双轨方案。
- 文件与影响：ExpressiveBotMotion独立采样与过渡、EchoModelMark生产Canvas新增语义绘制；MotionRoundTests验证右上锚区、尺寸、间隙和慢速停留，RetryPreferencesTest按独立符号完整周期采集生产Canvas。design/bot-motion-v4同步JS/SVG与无JS基础动画，总览和GIF重新导出。圆/方/扁身体、自然双眼、完成去重、历史静止、减弱动态和后台生命周期保持，不改变正文/请求/偏好/Room。
- 验证方式：源码与测试冻结后统一scripts/verify.ps1，再核对原生图集；网页检查五状态、边界、小尺寸、暂停、快速切换、减弱和无JS实际动画。版本2.8.7/193、Room v35（20实体）不变，未要求APK，不构建/升版/建标签/操作Release；原有未跟踪素材排除，不读取APP改进。
- 中间方案验证曾退出0，85套件/721项全过、Lint 0 Error/95 Warning、输入哈希一致，总378.809秒、测试58.65秒；用户随后否定其居中连接弧和左右双轨布局。该结果仅属于中间输入，右上语义组需冻结后重新验收，不能沿用为最终通过依据。
- 右上微幅浮动版的验收在后续反馈到达后主动中止（Ctrl+C退出1，无最终验收结果），确认没有Gradle Java进程后再修改源码；该次不作为失败修复或通过结果。新版思考可见位移与成长、尾泡错时、待机漂移和斜向信号将冻结后重新验收。动作评审网页默认完整播放，保留系统/减弱选项；应用原有系统减弱逻辑不变。
- 用户继续要求待机向下看表达犯困：显式待机双眼在1.2秒内共同下移4.2画板单位，形状/宽高/共同眼位与身体保持；完成动作后扣除完成时长再进入该过程，历史默认正视静姿不变，减弱动态直接静态下看，取消待机沿用原状态过渡。网页和原生同一契约，真实按钮播放2.35秒三款早图已人工查看；在既有领域测试补充渐进下看、完成后待机、取消恢复和减弱覆盖。
- 最终网页检查退出0：1120/390/320px×明暗×五状态共30布局，539完整周期时点、741,825轮符号与身体描边检查、2,296,875轮符号间距检查，越界/重叠0；新增111项待机/完成衔接/历史眼位断言通过。连接/思考/输出/待机真实播放均推进并改变图案，暂停/减弱/8次快切和有限完成通过，无页面错误或远程请求；无JS连接CSS的36次对照与原生透明度最大误差约3.75e-7，减弱时停帧。总览1120×1234、101,534字节；连续GIF920×520、354源帧/329编码帧、29.5秒、7,105,818字节，已重导并查看动作接触表。证据限网页与后续原生关键帧，不代表设备实时验收。
- 最终冻结验收scripts/verify.ps1退出0，编译、全部85套件/721项单测和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，输入前后哈希一致；总488.501秒、测试74.51秒。生产Canvas的480帧检查通过，新明暗1024×1920图集实际查看，三款待机从首帧正视渐进下看，身体/眼形完整，右上图案独立且无裁切；工作区与暂存差异检查退出0。通过后仅文档收尾，不再修改源码或重复Gradle；无设备安装、完整Compose或设备实时帧率验收。
- 上传核查：最终12个完整暂存文件的路径/全部内容已知敏感模式扫描退出0，结合新增代码/合成测试/文案、9处公共URL或协议/保留测试地址及图片可见内容人工复核，未发现私人值。PNG仅必要图像块，GIF329帧/29.5秒，仅NETSCAPE2.0循环应用块，无注释/纯文本/私有块/尾随字节。文档收尾后重扫，提交后核对完整文件哈希及公共维护者元数据，仅推本次main提交；原有未跟踪素材、本机配置/签名/日志/图集和构建产物排除，不建标签或操作Release。自动扫描不能发现所有未知私人值，未核查外部平台缓存或设备数据，实际远端结果见交付核验。

## 2026-10-17：极简 Bot 外部状态符号（未发版）

- 需求与临时实施方案：保留三款身体、自然双眼和现有体态，用身体外的符号增强状态辨识。连接为错峰扩散的信号弧，思考为逐个上浮变大的小泡泡，输出为轻节奏短线，完成为一次闪星，待机为由小到大上浮消散的Z。所有符号为原生线条/SVG绘制，使用现有主题色，不引入图片或字体依赖。
- 文件与影响：ExpressiveBotMotion增加独立符号采样与状态过渡，EchoModelMark分层绘制；设置实时预览与聊天最新助手接入待机授权，历史、选项缩略图、失败/暂停/待选方向保持静止。普通对话与创作共用，符号不改变正文、请求、上下文、偏好或Room。
- 验证方式：既有MotionRoundTests及生产Canvas测试补充状态符号、边界、有限完成、显式待机、减弱动态和历史静止覆盖；所有app/src冻结后统一scripts/verify.ps1，网页核查三款五状态、窄屏/小尺寸、播放暂停/减弱与无JS基础播放，并重导总览和连续GIF。版本2.8.7/193、Room v35（20实体）不变；未要求APK，不打包，不读取APP改进，既有未跟踪素材排除。
- 网页定向验证：1120/390/320px×五状态共15布局，135姿态、45状态边界时点、51,597符号描边取样点通过，无溢出/裁切/身体遮挡，26/32/48px完整；五状态符号均实际逐帧变化。暂停停止全部绘制和时钟，减弱静态、完成一次后静止清空、跨状态按id淡出入通过；无JS四次采样仍有信号扩散和共同视线，90个CSS动画运行，无页面错误或远程请求。网页手动完成停留，连续演示按序转待机；应用最新助手完成后自动待机。
- 新总览1120×1234，连续GIF920×520、20秒、300源帧/292编码帧、6,257,937字节，五状态均已覆盖且各有不同源帧；总览与五状态接触表人工看图。16个完整暂存候选已知敏感模式扫描退出0，结合新增文字、10处公共URL/协议/保留测试地址和图像内容人工复核，无私人值；PNG仅必要图像块，GIF仅NETSCAPE2.0循环块，无注释/纯文本/私有块/尾随字节。收尾候选变化后重扫并核对提交完整文件哈希及公共维护者元数据，现有未跟踪素材、本机配置/签名/日志/图集与构建产物不提交；未知私人值与外部平台缓存不作保证。
- 最终统一验收scripts/verify.ps1退出0，编译、85套件/720项完整单测、Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning；源码前后哈希一致，总339.596秒、测试48.94秒，工作区/暂存差异检查退出0。新增5项领域测试，既有Native方法扩展为480帧（五状态/三体型/明暗/26与128px），外部符号自身像素变化、双眼可见性及边缘检查通过；新明暗1024×1920图集人工查看，无身体/眼睛遮挡或裁切。通过后仅文档收尾，不重复Gradle；没有设备安装/完整页面或实时节奏验收。

## 2026-10-16：扁扁身体比例调整（未发版）

- 需求与临时实施方案：用户反馈扁扁过扁，原88×53身体宽高比约1.66；改为86×64、约1.34，保留横向圆角矩形特点。中心(50,54)、圆角17、自然双眼、眼位与状态轨迹保持；圆圆、方方不变。
- 文件与影响：ExpressiveBotMotion只改BOT_WIDE静止身体尺寸，普通对话、创作及设置共用绘制立即采用新比例；design/bot-motion-v4/index.html同步姿态与静态SVG，并重新导出overview.png和motion-reel.gif。没有修改消息、请求、偏好、数据库或主题；维护文档同步当前事实。
- 验证方式：沿用既有几何、26dp双眼像素及128px边缘测试，源码冻结后统一执行scripts/verify.ps1；网页定向核查小尺寸、动作、无JS基础播放、移动排版与新图像产物。版本2.8.7/193、Room v35（20实体）不变；未构建APK，原未跟踪素材保留且排除，不读取APP改进。
- 网页定向验证：1120/390/320px的6个布局组合、26/32/48px实例、五状态35个边界时点和105姿态均通过，无运行错误；暂停静止、完成一次归静、禁用JavaScript仍有基础动画。总览1120×1212，连续GIF920×520、240源帧/212编码帧、16000ms、4,498,937字节，已重新导出并人工看图；原生明暗128px关键帧图集也已查看，增高扁扁完整且双眼自然，仍区别于方方。浏览器与静态图集不代表设备安装/完整页面验收。
- 最终统一验收：scripts/verify.ps1退出0，编译、全部85套件/715项单测及Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning；输入前后哈希一致，总361.414秒、测试57.62秒。git工作区/暂存差异检查退出0；通过后仅文档收尾，不重复Gradle。
- 上传核查：9个完整暂存文件、路径及元数据已知模式扫描退出0，结合新增文字、4处公开URL/协议文本及PNG/GIF可见内容人工复核，无私人值；PNG仅必要图像块，GIF无注释/私有应用块/尾随字节。仅公开维护者元数据，原未跟踪素材及本机配置/日志/原生图集不提交；文档收尾后重扫，再核对提交文件哈希与元数据，只推main，不建标签/Release。自动扫描不保证覆盖未知私人值，外部平台缓存不在本轮范围，远端结果以交付核验为准。

## 2026-10-16：灵动双眼与三款极简 Bot 原生接入（未发版）

- 需求与临时实施方案：沿用用户认可的纯色身体与双眼，新增圆圆、方方、扁扁三款可选模型标识。用户在实际查看后指出首轮长短眼、曲线笑眼不自然，本轮收回这套表情，恢复接近上一版的直胶囊双眼；两眼保持同形同高，仅共同视线和同步短眨。连接靠探看与延迟跟随，思考靠抬眼/侧倾停顿，输出靠短句节奏的轻点，完成靠一次预备/点头/收势区分，再回静止。
- 原生实现位于EchoModelMark与新增ExpressiveBotMotion；设置与偏好注册三款新id，保留旧id、头像默认显示及未知值回退。设置 → 界面与外观 → 模型标识，关闭模型头像后选择“极简 Bot”，提供64dp单个实时预览及静止/连接/思考/回复/完成五种预览状态；选项缩略图静止，避免多个选项同时运动。
- 普通对话与创作复用消息标识，实际主题色对背景进行可见性调整，眼睛按身体颜色自动选择黑白。状态打断从当前姿态混合260ms，减弱动态采用静态姿态；历史/中性不常驻帧循环，后台停帧且不补算后台时长。仅改变身份展示与外观偏好，不改变请求、正文、上下文、统计或数据库。
- 修复完成后切换头像/思考气泡布局可能补播的问题：ChatMessageComponents由消息父级持有共享完成消费器，两条身份分支与头像隐藏期间共用记录；真正的原id重生成仍能再次完成，不将显示设置切换当作新完成。
- design/bot-motion-v4提供三款同屏HTML、总览和连续动图，复用原生相同姿态参数和胶囊眼绘制；既有主题继续仅预览。本轮仅当前仓库为更新来源，不读取APP改进，既有未跟踪素材排除。版本2.8.7/193、Room v35（20实体）不变；本轮未要求APK，未构建、升版、新建标签或操作Release。最终验证与隐私复核见本轮走查及工作流记录。
- 最终自然版网页定向复验15组布局（1120/390/320×五状态），三款与26/32/48px实例无溢出或裁切；1,515个样本两眼宽高/y一致、眼宽固定。暂停、减弱、完成一次归静、重播通过，无运行错误或外部请求，语法/差异检查退出0。16秒920×520动图由240帧实际采样生成，212编码帧、4,473,719字节；总览和动作接触表已人工查看。
- 最终统一验收：scripts/verify.ps1退出0，源码冻结前后哈希一致；编译、85套件/715项单测和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning。总540.080秒、测试任务64.76秒；首轮曾有1项抗锯齿精确像素断言失败，已按实际可见覆盖率修正并按自然版重新完整验收。Native生产Canvas的384个关键帧检查通过，明暗128px图集人工查看，26dp像素也有独立双眼可见性约束；不将这些结果当作真机或完整设置页交互验收。
- 隐私核查：15个完整暂存文件已知模式扫描退出0、无私人值命中，结合本轮新增字串、文件名、9处URL/协议文本和图片可见内容人工复核。URL为公共项目/研究、公开搜索模板及保留示例地址；唯一初筛邮箱命中为Kotlin标签接收器语法，精确确认后排除。PNG仅IHDR/IDAT/IEND，GIF212帧/16000ms、NETSCAPE2.0循环块，无注释/纯文本/私有块/尾随字节。仅公开维护者身份，既有未跟踪素材、用户附件、配置/签名/日志/原生图集与构建产物均不提交。补充本记录后重新扫描，提交后核对完整文件哈希与待推送提交元数据；仅main、不建标签或Release，远端实际结果以交付核验为准。自动模式扫描不能发现所有未知私人值，未核查外部平台缓存或设备数据。

## 2026-10-16：方圆极简Bot与预览播放修复（仅预览）

- 需求与临时实施方案：用户指定Grok Bot的圆形、简洁、灵动方向，重新绘制圆圆和方方，仅保留纯色身体与双胶囊眼；取消上版的口、附肢和道具。分别编排连接探看、思考抬眼、非匀速输出、一次完成收势和安静待机，视线先于身体，左右眼随方向压窄，待机身体不持续漂浮。
- 实际研究：Grok Bot 动效展示（历史参考链接已省略）与[Bloub公开实现](https://github.com/jeremy-prt/bloub)。Bloub的MIT许可仅覆盖其代码，不覆盖模仿的第三方设计；本轮使用自行绘制的SVG、比例和CSS动作，没有复制其图片、轮廓路径或逐帧测量数据。
- 新增design/bot-motion-v3/index.html、overview.png、motion-reel.gif。HTML内联全部SVG/CSS/脚本，原生CSS基础动作在JavaScript禁用时仍可播放；正常打开自动演示，可切状态、暂停/继续、重播、慢放、点击招呼及26/32/48px尺寸；提供四色、明暗、纯白/纯黑与system/full/reduced三态。完成只播放一次再待机，点击招呼结束清除临时状态。
- 旧版真实复现并修复两处静止原因：系统减弱动态实际生效而复选框未勾，且播放入口被禁用；导出seek固定时钟后，用户点击完整演出或重播仍无法恢复。修复涉及design/bot-motion-v2/index.html与studio.js，显式播放可仅为本页覆盖系统偏好，复选框反映有效状态，用户播放/重播/继续操作释放导出时钟。
- 影响与边界：仅设计预览及5份维护文档；Android/Kotlin、偏好、主题、数据库和构建配置未改变。版本2.8.7/193、Room v35不变；未要求APK，未构建、升版、建标签或更改Release。不读取APP改进，既有未跟踪素材保留并排除。未重复运行输入未变的Android Gradle验收，不把既有705项单测说成本轮重跑。
- 已执行JavaScript语法、单文件资源/内联CSS一致性和git差异检查，退出0。动图为Chromium实际SVG/CSS的408个采样帧，20fps、20.4秒、840×369；GIF合并相同停顿后355帧，保留完整时长，人工查看总览和动作抽帧。旧版9条播放恢复路径通过。最终浏览器覆盖与隐私核查见本轮walkthrough和执行清单。
- 最终浏览器检查：87个布局/显示/状态组合无横溢出，2角色×5状态×16时刻的160张真实截图证明持续运动；暂停/减弱像素静止，系统覆盖与招呼恢复通过。96项配色复验全通过，文字最低5.852:1、Bot/眼睛最低3.084:1；初次暗底蓝色2.576:1，提亮后复验通过。独立禁用JavaScript上下文中两款各4次实时截图均产生4帧不同像素，基础CSS动画确实播放。无页面错误、外部请求。速度标签/下拉绑定后390/320px定向复验无拆行或溢出；桌面、移动、深色和最终总览人工复核。
- 隐私核查：完整10个暂存文件与文件名、URL、图片可见内容/元数据人工复核结合已知模式扫描，退出0、无命中；PNG仅IHDR/IDAT/IEND，GIF仅图像/帧控制与NETSCAPE2.0循环块，无注释、纯文本、私有块或尾随字节。素材与示例均为本次自行绘制/合成，不包含用户附件、真实聊天、私人接口、签名或本机配置。采用公开维护者身份，仅本轮main提交，无新增标签；待上传内容变化后重扫，提交后对照文件哈希核验。自动扫描不保证发现所有未知私人值，未核查外部平台缓存或设备数据；远端实际结果以交付为准。

## 2026-10-16：四款连续动作Bot候选（仅预览）

- 需求与临时实施方案：用户暂不采纳本批主题，继续保留为预览。上一轮线条Bot造型与动作相近，主要依赖表情和小幅摆动；本轮重新绘制团团、方啵、啾啾、折豆，分别用软团、小方盒、悬浮胶囊和缺角积木形成独立轮廓，并按角色编排连续体态、视线与附肢动作。
- 新增design/bot-motion-v2的index.html、studio.css、studio.js、rigs.js及浏览器导出的总览PNG/连续动作GIF。普通classic脚本支持本地直接打开，无依赖或网络资源。完整演出与单状态播放、暂停/重播/慢放、视线跟随、点击打招呼、26/32/48px实际身份位置、单色/双色、浅深/白黑及系统/手动减弱动态可交互。状态目标300ms混合；完成使用独立时钟，包含预备/主动作/跟随收势，取消转为中性，不循环庆祝。暂停后选状态直接显示对应静姿。后台停止帧调度，恢复不累计补跳。
- 实际核对Cline的robot-animation.tsx/192帧数据、Goose的LoadingGoose/FlyingBird及OpenClaw的MascotAnimator/MascotView与动态SVG，借鉴连续追赶目光、轮廓变化、分层错相、预备动作和完成收势。研究链接在新预览底部，可定位至公开实现；所有角色、路径和动作代码原创，没有复制吉祥物或商标。使用frontend-design skill并由Playwright实测。
- 本轮只修改设计预览与维护文档，不修改Android/Kotlin/偏好/数据库/构建脚本，也不替换已接入源码的上一轮标识。五套主题保持仅预览，用户未选定Bot候选；版本2.8.7/193、Room v35（20实体）不变。未要求APK，未构建/升版/建标签/更新Release。原Android源码705项测试的已验证输入未改，本轮不重复启动Gradle；浏览器结果不冒充Android设备验收。更新来源仅当前仓库，不读取APP改进；原未跟踪素材保留、不纳入提交。
- 最终浏览器验收：576个布局/显示/角色/状态组合通过，覆盖1366/390/320px，横向溢出、控件裁切、运行错误、外部请求均0；54组文字配色最低4.761:1。16条角色×状态轨迹各抽16个时刻，均有16张不同实际Canvas帧；每条至少5个身体/附肢与2个眼神/口型通道变化。2560帧级数值/边界检查、80个减弱动态静姿和144次完成中断连续性复验通过。完整演出、键盘、取消、暂停/减弱时停止帧调度通过。首轮发现暂停切状态姿态未更新和完成中断局部瞬跳，分别以暂停静姿及统一完成时钟修复后通过；不隐藏首轮问题。
- 导出与验证边界：JavaScript语法与git差异检查退出0。最终244帧、15.25秒、840×361的GIF由Chromium逐帧渲染原创Canvas后合成，不是四张静态表情轮播；总览PNG已人工检图。未重复执行未变更Android源码的Gradle检查，不把上轮705项单测说成本轮重跑。

- 隐私核查：本轮12个完整暂存候选（预览源码、5份维护文档、旧预览入口、PNG和GIF）已知隐私模式扫描退出0、无命中，结合人工审阅字串/URL/文件名及图片可见内容。PNG仅IHDR/IDAT/IEND；GIF为244帧、15.25秒，仅含必要图像/帧控制与NETSCAPE2.0循环块，无注释/纯文本/私有应用块/尾随字节。仅原创图案与合成对话，无用户附件、真实数据或私人接口；官方研究链接已复核。既有未跟踪素材、浏览器输出、SDK/签名、缓存及构建产物均不提交，采用公共维护者身份；提交后对照完整内容哈希清单核对，只推本轮提交、不新增标签。自动模式扫描不能识别所有未知私人值，未核查平台缓存或设备数据，不声称清除历史对象；远端实际结果以交付为准。

## 2026-10-16：新主题候选与四款状态Bot（未发版）

- 需求理解与根因：用户否决讯号、浮岛，当前候选集需实际删除；新设计需从页面结构、字体、形制、材质与细节共同建立风格。原模型标识只有几何动画，缺少可爱的线条机器人及连接/思考/输出/完成的明确状态。
- 保留装帧，移除旧目录中讯号/浮岛的HTML、CSS、JS模板与总览图内容。新候选瓷光、字场、映夜、织页、游园分别设计首页、对话和设置，增加搜索/筛选、导航、阅读与状态交互；仅预览，不接入Android主题。新增圆豆/方糖/团子/小方四款Canvas线条Bot，与原四款几何标识并存，头像默认显示。连接交替亮眼、思考抬眼轻偏头、输出口型/耳线轻摆，正常完成一次点头微笑后静止；失败、暂停和待选中性，历史挂载不自动播放。设置提供四状态预览，遵循系统减弱动态。
- 涉及EchoModelMark、GenerationUiState、ChatMessageComponents、ChatScreen、SettingsAppearanceTab、PersonalizationManager与MotionRoundTests；设计位于design/theme-directions-v2、design/theme-candidates-v3和design/bot-companions。只改变展示与偏好，原请求、正文、数据库、压缩和统计计算不变。修正落定信号只指向本轮新增或正文更新消息，兼容原id重生成，不在取消后选旧消息。
- 实际阅读Radix Themes间距/圆角/字体令牌与LobeChat移动会话列表/模型排序/间距结构样例，借鉴分级间距、独立形制、字体角色、通栏列表和显式触屏操作；按frontend-design skill制作独立页面，而非仅替换色值。未复制商标、图片或组件代码，插图为自绘SVG。
- 本轮未要求构建APK，版本保持2.8.7/193、Room v35（20实体）不变；已发布的Echo-v2.8.7.apk不包含本轮Bot源码修改。未构建、未新建标签或更新Release。本轮不读取APP改进目录，更新来源仅当前仓库，原未跟踪素材保留。
- `pwsh -File scripts/verify.ps1`（指定本机可写Gradle缓存）退出0；源码冻结后真实执行编译、85套件/705项单测和Lint，失败/错误/跳过均0，Lint 0 Error/95 Warning。输入前后哈希一致，联合368.052秒，单测任务57.57秒；差异检查退出0。新增两项领域回归覆盖完成只播一次、历史挂载、停止/失败、等待选择及原id重生成。
- 设计验证：浏览器验收：五套新主题792个布局组合、216组前景/背景对（最低4.692:1）；Bot 288组合、36组颜色对（最低5.661:1）；保留的装帧96组合。横向溢出、按钮裁切和运行错误均0；新主题与Bot无外部请求，交互与减弱动态检查通过，JavaScript语法检查退出0。字场阅读收紧间距后另测420/390，三个状态按钮完整位于输入区上方；最终截图已人工复核。
- 验收边界：没有真机/可用模拟器；浏览器样稿和状态回归不等于Android安装、视觉、触控或真实模型调用验收。本轮未构建APK，已发布2.8.7包不含新Bot。

- 隐私核查：本轮25个完整暂存候选已扫描，退出0、无已知隐私模式命中；结合人工复核全部新增字串、文件名、URL和4张PNG可见内容。图片仅含IHDR/IDAT/IEND，无附加元数据或尾随字节，均为合成样稿、自绘图案。URL仅公开仓库、公共搜索模板和协议说明，无私人接口。既有未跟踪素材、用户附件、浏览器日志、本机配置/签名/缓存与构建输出不提交；提交使用公共维护者身份。提交后将与审核清单核对内容和元数据，只推本轮提交，不新建标签或更新Release。自动扫描不能保证识别未知私人值，未审查外部平台缓存或设备数据，不声称清除历史对象。

## 2026-10-16：v2.8.7 对话设置、统一排版与墨白

- 根因：多方向设置同时存在顶部独立弹窗和对话设置，入口重复；固定 Row、按钮等分、单行/两行截断使长中文、模型名和大字号被挤窄；上轮主题预览结构一致，主要差异停留在颜色。
- 多方向设置只保留在对话设置 → 模型与生成，创作由故事工作区的模型与生成进入。保留 2–4 个方向、自行决定、其他方向、错误重试和底部待选恢复。开关标题、说明和数量分层，完整候选项按宽度换行；移除无用的独立设置弹窗与顶部图标。
- 公共设置行先测量尾部操作自然宽度，再决定同行或上下排列，标题/徽章和说明完整显示；共享弹窗移除双重缩进、限制最大宽度，底部动作整项换行。对话温度、Token、上下文和 Top P 说明不再与标题争抢宽度。
- 全应用源码核查覆盖 API/Key/模型管理、失败重试、外观字体和背景动作、首页批量管理、文件夹、历史导出、创作资料和世界书、联网/健康动作、隐藏会话/备份以及统计。使用完整控件换行和基于宽度/系统字体的布局，统计一至三列，不靠缩小全局字号或删除说明处理拥挤。文件范围见本次工作流记录；设备视觉仍待验收。
- 正式加入墨白：完整浅深灰阶语义色、不透明表面、细实线边框、小圆角、清晰标题，跳过玻璃模糊、高光、渐变与阴影。默认及既有主题兼容，阅读字体仍独立；主题切换沿用先归档壁纸再回主题底色。现有配色/偏好领域测试自动覆盖新主题，并扩充容器/菜单前景对比度检查。
- 新预览位于 `design/theme-directions-v2`：装帧、讯号、浮岛分别采用目录/书脊、工具轨/表格、实体内容岛/非对称圆角的独立结构，提供首页、会话、设置、统计，两导航、浅深和纯白/黑。仅提供预览，未应用到 APK；旧六款候选除墨白外仍未接入。全部使用合成文字，无外部字体、网络和本地持久化。
- 将此前两轮未打包的沉浸用户引用、思考气泡开关、四种模型图形和精确白黑色卡一并纳入本次 APK。版本默认递增为 2.8.7/193，Room v35、20 实体不变；当前源码为唯一更新来源，无旧项目同步，不读取 `APP改进/`，原未跟踪文件保留本机。
- 首轮统一验证退出 1，文件夹页面重复文件级 OptIn，测试未开始；合并声明并全仓确认无同类重复后冻结重新验收。最终验证、APK 元数据、完整隐私核查和远端实际结果见本次工作流及走查记录，不将预览当作设备验收。

- 最终验收：`pwsh -File scripts/verify.ps1`（使用本机可写 Gradle 缓存）退出 0；编译、85 套件 / 703 项单测和 Lint 均实际执行，失败、错误、跳过均为 0，Lint 0 Error / 95 Warning。冻结源码前后哈希一致，联合验收 309.112 秒，测试任务 56.33 秒。`git diff --check` 退出 0。`assembleRelease --no-daemon` 退出 0；未清理缓存、未关闭测试或扩大 Lint 隔离。
- 安装包：APK 25,308,657 字节、446 个条目，SHA256 `BBEF50AE8AD7CF1B33C308D257EA784B275969DFF0BF7E33558D688174E5E33D`；applicationId `com.aiassistant`、版本 2.8.7/193、minSdk 26 / targetSdk 34、arm64-v8a。aapt/apksigner、解压条目与已知隐私模式扫描、排他复制和副本哈希复核均退出 0。签名与 v2.8.6 一致，Android Debug 证书，为**非正式生产签名**。仅新增指定名称安装包，本机历史 APK 未覆盖或删除。
- 新设计预览：三套预览使用独立首页、对话、设置和统计模板；Playwright 192 组检查覆盖桌面与390px、浅深、两导航和三种背景，页面横溢出、按钮裁切、运行/控制台错误、外部请求均为 0；交互与减弱动态检查通过。111 组文字对比最低 4.596:1。JavaScript 语法检查退出 0。浏览器结果不等于 Android 设备验收。

- 隐私核查：完整38个暂存候选（源码、测试、构建配置、文档及4个预览文件）已知隐私模式扫描退出0，结合人工复核完整字串、URL、文件名、预览可见内容和PNG元数据；无敏感模式命中，URL均为官方/公共、保留示例或占位，PNG仅IHDR/IDAT/IEND。446个APK条目已扫描并核验签名与哈希。仅使用公共维护者身份；原有未跟踪素材、本机配置、签名、缓存和构建输出均排除。提交后继续对照审核清单核对提交与标签；未覆盖外部平台缓存或设备数据。

- 发布核验：代码提交 `b5ee86e`，main 与 `v2.8.7` 推送均退出0，`git ls-remote` 核对一致。GitHub Release 仅含 `Echo-v2.8.7.apk`，上传digest和公开下载逐字节SHA256均与本机一致，发布脚本退出0。最新版成功后已仅撤下新仓库旧 v2.8.6 Release/远端标签；本机历史包和本机标签保留。更新直接来自本仓库，无外部目录同步。发布后文档结果另行提交，不移动版本标签。

## 2026-10-16：模型动态图形、六套主题预览与验证流程（未发版）

- 需求与根因：预览双环未进入原生消息组件，助手身份固定使用头像；现有预设色缺少精确白黑。验证分开启动 Gradle、逐项输出成功日志，容易重复编译并把 Lint 等待误认为测试本身耗时；旧 `runUnitTestsDirectly` 还只覆盖四类测试。
- `PersonalizationManager` 新增默认开启的模型头像开关及独立图形偏好，旧配置保持原头像。`SettingsAppearanceTab` 提供同心圆、轨道、棱镜、声纹四种动态预览；`EchoModelMark` 在 Canvas 绘制时读取相位，`GenerationUiStateRules` 区分连接/思考/输出与完成/失败/等待选择。`ChatMessageComponents` 的思考气泡开启和关闭布局均接入，适用普通与创作，用户头像、请求及统计不受影响。图形遵循系统减弱动态，完成后卸载动画，主线颜色按实际底色调整。
- `BackgroundImageManager` 在原 12 色后追加纯白和纯黑；浅深模式下保持精确原色。偏好兼容、动画状态、对比度及背景文件/历史恢复新增 5 项领域回归，旧色板断言同步。
- `design/theme-exploration` 提供墨白、玄曜、陶朱、蕨野、莓紫、钴蓝六套独立设计。可切换浅深、主题/白/黑背景、首页/会话/设置、模型图形和生成状态。新主题未接入 Android；总览 PNG 来自合成样稿的浏览器截图，不包含用户附件或真实聊天。
- `scripts/verify.ps1` 将编译、全部单测、Lint 合为一次 Gradle 调用，保留 `--no-daemon`、正常增量与本地缓存；用输入哈希避免混合源码验收，文件锁避免重复启动。记录每项真实状态/耗时与原退出码，只将日志存于忽略的构建目录；可单独强制测试，不默认清理缓存或全任务重跑。构建配置默认仅输出失败/跳过及完整异常，可恢复详细日志；旧直接测试命令变成完整测试别名。常驻流程只在工作区 AGENTS.md 更新。
- 同源码实测：703 项测试，单 JVM 34.821 秒、双 JVM 34.685 秒，差异约 0.4%，不证明并行有收益，默认仍为 1。首次实验测试编译因代码仍在修改退出 1，测试未运行，不计入比较；冻结后两轮全部通过。完整新脚本退出 0，总 162.799 秒，编译/测试复用此前通过结果，Lint 实际分析（主分析 147.26 秒，任务并行耗时不可相加）。随后专门验证缓存复用，退出 0，总 14.905 秒，35 项 UP-TO-DATE；不将这两种执行条件计算为加速比。
- 最终 85 套件 / 703 项，失败/错误/跳过均为 0；Lint 0 Error / 95 Warning。修正报告空集合序列化为 `[]`，空/单/多项检查退出 0，不影响原成功判定。隐私复核后仅改泛化注释和过时色板说明，重新执行统一脚本仍退出 0：wall 337.796 秒，测试实际执行 47.04 秒，编译与 Lint 因源码变动重新执行；这次耗时受 Kotlin/Lint 增量失效影响，不能与无改动 14.905 秒直接比较。浏览器覆盖 36 配色组合、12 动画状态、系统减弱动态、390px 三页及宽屏，无横溢出和控制台错误；216 组设计文字对比度最低 4.585:1。JavaScript 语法和差异检查退出 0。
- 版本仍 2.8.6/192，Room v35；本轮没有 APK、标签或 Release。原有未跟踪素材保留；未使用 `APP改进/`，无设备视觉与触控验收。完整隐私核查及远端结果见工作流记录与交付报告。

## 2026-10-16：沉浸叙事输入与思考气泡开关（未发版）

- 根因：阅读样式此前只传入正文字体与行距，用户消息外层仍固定为右对齐填色气泡和头像，未落实沉浸预览的引用布局。
- `ChatMessageComponents` 在实际生效的沉浸阅读样式下，将已发送的用户消息改为透明底、左侧细线与留白，正文按真实背景取可读色，取消用户头像占位。附件、引用展开、文本选择、消息版本和编辑/复制等操作沿用原有组件；普通对话遵守阅读排版作用域，简洁/分栏及仅字体切换不受影响。
- `PersonalizationManager` / `SettingsAppearanceTab` 增加“显示思考气泡”，默认开启，独立持久化；普通对话与故事统一响应。关闭后隐藏胶囊与思考正文，保留紧凑模型身份，耗时和思考 Token 回到 Footer；只控制展示，不修改模型参数、消息数据或统计。
- `GenerationUiStateRules` 提供隐藏气泡时的必要状态提示：连接、生成、重试、回复方向与错误仍可辨识；只有思考没有正文时明确提示，正文开始后不显示残留重试状态。最终错误正文优先于旧重试提示，已折叠错误在隐藏胶囊后仍可见。
- `RetryPreferencesTest` 回归默认兼容、保存/重建、主题切换、其他偏好及构建提示不变；`MotionRoundTests` 回归状态过渡、无正文、方向选择、最终失败与旧重试提示。没有新增测试框架或临时版本测试类。
- 仅使用当前源码及用户指定的视觉参考；未读取或采信 `APP改进/`。附件、私人路径及截图聊天内容未复制进仓库。版本仍 2.8.6/192，Room v35；没有构建 APK、打标签或更新 Release，旧安装包不包含本次改动。验证记录见本轮工作流及走查记录。
- 最终 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；85 套件 / 698 项全部通过，失败、错误、跳过均为 0，Lint 0 Error / 95 Warning，差异检查退出 0。首轮联合检查退出 1，检查期间源码继续变动，Lint 缩进报告中的语句与当前行号不一致；冻结源码后完整重跑通过，没有关闭检查规则。无设备视觉与触控验收。

## 2026-10-16：v2.8.6 创作重写、完整压缩与计量

- 真实根因：旧创作弹窗与普通对话能力分离，局部人物 ID/世界覆盖可能串用；压缩只抽取少量记忆却推进覆盖位置，滚动摘要未真正生成；长文本提取截头尾；统计遗漏辅助调用、重试和缺失字段。按实际源码修复，未采用 `APP改进/`。
- 重写 `RoleplayStudioScreen`、`NewRoleplaySessionScreen`、`StoryUnifiedSettingsDialog`：作品中心、可选资料的新建流程、全屏故事工作区；直接使用同一会话设定/时间线的完整操作，模型/生成复用共享设置。世界书导入、启用、编辑和绑定可以在创作内完成。
- `StorySessionBindings` 分开本地人物副本与活动选择，稳定负 ID 仅用于 JSON，不进入数据库外键；世界切换清理旧覆盖，智能追加不修改全局资料。新建事务、保存完成后导航、草稿合并及备份恢复均同步修复。
- `AvatarManager`、`BackgroundImageManager` 加历史删除与删除记录；只删历史不影响正在使用图片，恢复旧备份不撤销本机删除。列表/缩略图/文件操作移至 IO，备份采用媒体白名单。
- 预设色改为 6 浅色＋6 深色的固定颜色，不因深色模式全变黑。思考胶囊、圆环、开关、滑块与透明正文按真实主题/底色计算前景；`PersonalizationManager` 增加阅读排版和字体应用于普通对话的独立开关。
- `ChatScreen` 恢复常驻多方向回复入口，设置启停与 2–4 个方向，并能重新打开等待选择的请求。
- `ContextCompressionPlanner` 连续分段覆盖旧历史，保留最近完整轮次与置顶轮次；`AiRepository` 合并旧摘要与增量并保存真实覆盖 ID。失败、截断、编辑竞争不推进水线；原文仍保留。窗口预算包含固定提示、世界书、记忆、附件、当前输入和输出预留，移除 32K 被强制放大为 200K 的行为。
- `TimelineMemoryHelper` / `AdvancedMemoryEngine` 连续提取有效回复，检查点不越过未完整处理原消息；相关旧事件与最近事件按预算进入上下文。相似去重不能跨日期/时段；同时间也只移除精确重复事实，不混淆角色、否定和数值。显式更新绑定请求前原节点，人工编辑冲突拒绝整批写入并提示重审；双协议截断和推理替代正文均拒绝，完整增量原文超窗口时转全历史分块梳理提示，不发截断请求。
- `UsageTokenAccounting` 统一上报/估算拆分，缓存属于输入、思考属于生成，不重复累加。正式及辅助 API 每次实际尝试单独记录用途、完成状态、来源与首段等待。`StatsScreen` 使用 Room flow、供应商＋模型筛选、Long 汇总、一致时间窗、成功请求 P50/P95 和端到端吞吐。
- Room v34→v35，20 实体不变；新增统计元数据列保留旧数据并标 legacy，导出 schema 及真实迁移测试同步。版本 2.8.6/192。公开参考与取舍见 `design/roleplay-rework/research.md`；新回归写入领域套件，没有新增临时版本测试文件。
- 本轮改动均来自当前仓库，无旧目录同步；保留既有未跟踪图片和浏览器目录。最终验证、签名、APK 与远端结果见最新发布说明及本次工作流记录；无设备和真实第三方模型验收。

- 最终验证：`compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；85 套件 / 695 项全部通过，失败、错误、跳过均为 0；Lint 0 Error / 95 Warning；`git diff --check` 退出 0。 Release 构建、aapt/apksigner、APK扫描和排他复制/哈希复核均退出 0。APK 25,292,273 字节、446 个条目，SHA256 `833A9233C7422296D6078BB7D9EE80F65893C29156A7B66FDCAB677A46028E15`；版本 2.8.6/192、API 26–34、arm64-v8a、applicationId `com.aiassistant`。 非正式生产签名；安装启动未验收。

- 远端发布：提交 `5a3eece`、标签 `v2.8.6` 与 main 已核验；GitHub Release 已公开，唯一附件为 `Echo-v2.8.6.apk`，公开下载 SHA256 与本机一致。旧 v2.8.5 Release/标签以及误跟随推送的 v2.8.3/v2.8.4 远端标签已撤下；本机历史 APK 与标签保留。

## 2026-10-16：v2.8.5 信息架构、创作工作台与外观历史

- 降低底部导航为紧凑 56dp 内容区并保留系统导航栏安全区；侧栏与底栏复用同一目的地定义，仍为会话、创作、统计、设置四项。首页移除重复大标题和重复设置按钮，新对话与配置收拢为一行，故事卡和会话列表使用真实数据。
- 普通对话设置按“模型与生成 / 提示与记忆 / 外观与模式”分区，时间线与会话设定的折叠状态由弹窗根状态持有且默认收起；API 配置明确区分连接、密钥和模型，重试控制改为可读的自适应紧凑行。外部设置更新只合并未编辑字段，不覆盖正在输入的草稿。
- 创作工作台以可见真实会话联合故事关系建立索引，提供真实标题检索、人物/世界观/叙事模式筛选、置顶、重命名、复制、隐藏、批量删除和设定同步；删除路径同时清理消息与故事关系。增加“使用说明”，明确世界书导入→预检→保存副本→启用/绑定→查看本轮触发的流程，并解释全局规则、故事要求、人物事实、世界书资料和预算优先级的区别。
- 头像历史统一记录用户、模型、API、角色和会话头像；背景历史按 SHA-256 去重、原子写入且不设静默条数上限，缩略图按需读取，可恢复为头像或首页/对话壁纸。切换主题先归档当前自定义背景并清除活动图片，页面改由主题色绘制，revision 让六个页面即时刷新。主题补齐容器、反色和玻璃面板语义色。
- 创作正文新增随包 Noto Serif SC（SIL OFL）衬线字体，并保留清晰无衬线、稿纸等宽两个选项；三种流式动画继续独立可选。删除回复完成后根据消息变化自动移动页面的逻辑，流式期间仍只在用户选择跟随时贴底。
- 公开资料核验与设计取舍记录在 `design/roleplay-rework/research.md`，来源包括 SillyTavern 世界书/提示词文档、Character Card V2、RisuAI 与 KoboldCpp；未读取或采信 `APP改进/`。
- 验证：`compileDebugKotlin` 退出 0；`testDebugUnitTest` 退出 0（84 套件/643 项）；`lintDebug` 退出 0（0 Error，既有 Warning）；`git diff --check` 退出 0。
- Release：`assembleRelease` 退出 0；产物为 arm64-v8a、API 26–34、applicationId `com.aiassistant`、版本 2.8.5/191，大小 25,275,889 字节，SHA256 `4EF6DEEA9DA89BD5BCB200721BAE81A24C8FCF1A9C13C387E6B43931259099EE`；446 个 ZIP 条目，apksigner 校验退出 0，Android Debug 证书（非正式生产签名）。已排他复制到 `<本机发布目录>/Echo-v2.8.5.apk`，未覆盖历史包。

## 2026-10-16：v2.8.4 两种首页、统一导航与安装包发布

- 用户选择预览 01 聚焦对话和 02 侧栏工作台，落实为真实 Compose 首页。`EchoAppShell` 共用会话、创作、统计、设置四个目的地；底栏与左栏同顺序、同路由、同选中语义，详情页隐藏导航。单一 NavHost 保留切页状态，重复选中不叠栈，根页返回会话；设置子页保留内部返回。
- `HomeScreen` / `HomePresentationComponents` 重排新对话、模型配置、最近故事与会话列表；工作台突出故事与创作资料。搜索、文件夹、历史、置顶、多选、重命名、复制、备份、隐藏及删除均沿用真实数据与既有操作。最近故事仅从可见非私密会话关联，按更新时间选择；介绍块作为同一滚动列表项，锚点同步偏移，FAB 以派生状态显示。
- `PersonalizationManager` / `SettingsAppearanceTab` 保存独立首页布局、列表密度、继续故事开关，未知布局回退聚焦对话；不覆盖主题、明暗、阅读、动画和其他偏好。应用内外观设置统一监听即时刷新；直接恢复备份 XML 后需重启，导入提示已说明。
- 创作页收拢顶部次要动作，分类可横向滚动；统计周期及模型筛选可恢复；当前版本更新说明替换历史 2.5.5 列表，保留历史说明及其测试。
- 本版同时收录前两次未出包改动：世界书基础导入/预检/独立副本与三态书目选择、近期触发与预算；角色提示精简、附件重新生成、故事设置串行保存、空记忆当前时间、流式落库与结束不跳回复开头；三主题、三阅读样式和三种流式动画。
- 验证：首轮 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0，84 套件/643 项通过，Lint 0 Error/89 Warning；修正新增的高频滚动状态读取后，最终同命令退出 0，84 套件/643 项全部通过（失败、错误、跳过 0），Lint 0 Error/88 Warning。`git diff --check` 退出 0；本机使用专用 Gradle 缓存参数，无规则扩大隔离。
- 新增 10 项领域回归覆盖导航控制器切页/重建状态与返回栈、偏好组合持久化和默认兼容、最近故事隔离及锚点索引；不是设备视觉或系统返回事件验收。无真机/模拟器，安装、启动、输入法、真实模型仍待人工验收，步骤见 walkthrough.md。
- `assembleRelease --no-daemon` 退出 0；签名/版本/架构/哈希校验与发布目录排他复制退出 0。APK 16,848,145 字节，SHA256 `153FC9A85552243342EF52533F2A0855D32D15B350062F045C0435EE1F785323`；与 v2.8.3 证书一致，非正式生产签名。
- 版本 2.8.4/190；Room v34（20 实体）不变，不迁移数据库。本轮改动来源均为当前仓库，无双目录同步。APK 元数据及校验结果见 release-notes/latest.md；上传与远端实际结果见交付核验。
- 提交前检查完整候选、待推送历史和元数据；未跟踪图片、浏览器日志、本机配置、签名、构建缓存及产物不提交。仅合成测试数据；没有新增图片/二进制源码资产。不读取、不采信 APP改进/；未核查外部平台缓存，不声称清除历史对象。隐私范围和最终结果见 WORKFLOW_GUIDELINES.md。

## 2026-10-15：独立外观偏好与六种首页排版预览（未发版）

- 用户确认三套主题作为预设，创作阅读样式独立选择；流式动画只保留细光标、微声波、墨环，移除呼吸光带选项。首页新增聚焦对话、侧栏工作台、创作书架、索引仪表盘、时间线叙事、一页任务六种完整手机画幅预览，仍待选择，不替换现有首页。
- `PersonalizationManager` 分别保存主题、阅读与动画，兼容旧偏好和未知值回退；`SettingsAppearanceTab` 提供即时选择与三种动态预览。浅/深色模式保持独立，主题变化即时作用于应用。
- `StoryReadingComponents` 仅调整故事正文排版，分栏模式显示已保存故事资料，宽屏并排、窄屏折叠，保留 Markdown 与消息操作；不改写提示词、世界书选择、数据库或消息内容。
- `EchoStreamingIndicator` 以 Canvas 绘制三种样式，正文及连接/思考等待共用设置；移除重复点状尾部指示。动画帧不触发正文重排，系统关闭动画时静止。`EchoMotion` 监听系统动画缩放变化并在离开组合时注销。
- `ChatScreen` 分栏不新增消息列表项，沿用稳定键与索引；滚动辅助控件避开资料栏，生成完成仍不强制回到回复开头。
- `comparison.html` 提供真正独立的主题/阅读/动画控件，`layout-options.html` 只保留生效的主题预览。两页桌面 1440 px、窄屏 390 px 无页面横向溢出，浏览器控制台无错误；减弱动态检查通过。截图与文字均使用合成资料，不代表 Android 设备验收。
- 在现有偏好测试套件新增真实 SharedPreferences 回归，覆盖 36 个合法组合、旧数据默认、未知值回退及其他偏好保持。`compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合命令退出 0；83 套件 / 633 项全部通过（失败、错误、跳过均为 0），Lint 0 Error / 88 Warning；`git diff --check` 退出 0。Gradle 使用 `-g <本机可写缓存>`。
- 版本仍 2.8.3/189、Room v34/20 实体；未构建 APK，既有 APK 不含上述源码改动。

## 2026-10-15：角色创作核心、世界书导入与聊天衔接完善（未发版）

- 以当前 chat-Echo 源码和实际构建结果为事实依据，未读取或采用 `APP改进/` 的历史任务材料。参考 SillyTavern 官方文档与公开源码、Character Card V2 规范、RisuAI 源码及公开社区问题，来源与兼容边界记录在 `design/roleplay-rework/research.md`。
- `WorldBookImport.kt` 严格读取有界 JSON，识别 ST 对象、V2 数组及内嵌 `character_book`；保留多词关键词，拒绝重复字段、错误结构、过深/过大的输入。`WorldBookDao.insertImportedBook` 事务新增副本，不覆盖同名书或来源 ID；整书默认关闭。
- 导入预检明确高级/未知字段、位置/深度、正则、宏等不支持项及外部插入顺序降级；需要显式确认，受影响词条保持停用，原始扩展不保存。现有角色创作页与世界书设置接入预检、确认和后续使用说明；不是完整角色卡导入或无损格式转换。
- `WorldBookActivation` 统一普通聊天、角色创作和方向准备的选择规则：本轮输入及最近 4 条有效消息、回复变体折叠、常驻/关键词匹配、1500 估算 token 严格预算；大条目不阻挡后续小条目。选择状态区分全部已启用（null）、显式空、指定 ID；关闭世界书保留选择，导入不自动绑定。
- `RoleplayRepository` 保留用户自定义规则，移除每个人物卡重复文学铁律，说明故事要求、人物事实、世界书、时间线与摘要的用途。世界书不再受全局教学词误触发；实际请求统一注入一次，数字优先级仅用于预算保留，不改变协议角色权限。
- 附件重新生成恢复原图片/文件与 MIME，纯附件也可重试；附件记录损坏或输入为空时先报错，保留已有回复。真实 ViewModel/Room/本机 HTTP 回归覆盖两种协议及正常/错误回复。
- 故事角色、世界观和聊天设置改为串行组合保存，避免异步整行覆盖；保存后立即发送等待完成，再读取新设置。世界书扫描使用压缩前历史，避免古老置顶消息误触发及近期第三、四条漏触发。
- 修复空记忆集合提前返回导致当前故事时间/独立时间线未进入上下文的问题，覆盖 `AiRepository` 与 `TimelineMemoryHelper` 路径；已由新增真实 Room 集成测试暴露并修改代码，最终回归已通过。
- `ChatScreen` / `ChatScrollPolicy` 删除生成结束强制滚动，让流式回复与落库消息保留相同列表身份；用户新输入与助手保存分别处理，保存失败的临时回复有有界收尾。重新进入生成中的会话恢复活动分支宿主，防止旧回复遮住正在输出的正文。`RetrofitClient` 的 User-Agent 改由当前版本生成。
- 在已有领域套件补导入严格校验、真实 Room 新增与事务回滚、世界书范围/预算/短语/压缩、提示词及当前时间、附件重生成、故事组合保存和流式结束身份回归。没有以删除测试、抑制 Lint 规则掩盖失败。
- 本机已补齐且忽略 SDK/签名配置，签名证书与既有 v2.8.3 APK 一致，仍为非正式生产签名。默认缓存目录创建锁失败（退出 1），改用现有缓存后编译通过。首次联合验证 627 项中 1 项失败（退出 1），修复空记忆时间线分支后通过。Lint 首次及缓存复查各退出 1，修正本机 properties 盘符转义并强制重新分析后通过，未关闭规则。
- 最终验证：`compileDebugKotlin` 退出 0；`testDebugUnitTest` 退出 0，83 套件 / 631 项通过、无失败或跳过；`lintDebug --rerun-tasks` 退出 0，0 Error / 88 Warning；`git diff --check` 退出 0。Gradle 命令均使用 `-g <本机可写缓存> --no-daemon`。
- 版本仍 `2.8.3 / 189`，Room v34 / 20 实体，无 schema 改动，**未构建 APK**，现有 v2.8.3 APK 不含本轮改动。主题预设三套，首页排版新增六种预览；本轮只接入必要功能入口和说明。
- 修正 PROJECT.md 旧构建路径、失效工作流小节引用及“完整版本历史”的错误说明；README、走查和工作流记录同步未发版边界。完整候选 33 文件隐私模式扫描退出 0，人工核对合成内容及预览；3 张 PNG 无文字/EXIF 元数据。本机配置、签名、原有图片与浏览器日志不提交。Git 提交/推送结果见交付；设备交互和真实模型接口未验收。
- `design/roleplay-rework/comparison.html` 与 3 张截图提供晴空、夜航、索引三个主题，每套含会话、创作、阅读页面，并提供细光标、微声波、墨环三种动画。`layout-options.html` 提供六种首页信息架构；桌面/390 px 窄屏、主题/阅读页/动画控件、减弱动态及浏览器控制台检查通过；仅为设计预览。

## 2026-10-06：v2.8.3/189 构建发布

- 用户明确要求构建 APK；更新来源为本仓库已审核提交，不复制旧项目或旧 Git 历史。仅版本递增、发布文档更新；包含此前事件覆盖、专属设定和编辑光标修复。
- compileDebugKotlin testDebugUnitTest lintDebug assembleRelease --no-daemon --console=plain 联合命令退出 0；83 套件/612 项全通过，Lint 0 Error/88 Warning。
- apksigner verify --print-certs、aapt dump badging 退出 0；com.aiassistant、2.8.3/189、API 26/34、arm64-v8a；Room v34。既有 Android Debug 证书，非正式生产签名。
- APK 16,782,609 字节，SHA256 C09A59BBA27DB1E767425DCB6EF793C3DD5F1ECFE99CF895FB24163B213C3EB0；445 个解压条目已知隐私/凭据模式扫描无匹配，复制以排他创建保护历史包，扫描与复制哈希校验退出 0。
- 完整暂存及待推送历史/元数据核查后发布，原始未跟踪图片、签名及构建产物不提交；自动扫描不保证发现全部未知私人值。图片沿用之前核查素材，无新增图片。gh 不在 PATH，改用本机 Git 认证与 API，不打印凭据。
- 发布结果以实际交付核验为准，成功前不清理旧 Release；本机历史包永久保留。无设备安装、启动、输入法或真实接口验收，已被覆盖或删除的数据无法恢复。

## 2026-10-06：输入光标与长文本点击跳顶回归修复（未发版）

- 代码风险：聊天自绘光标不共享字段内部滚动坐标，点击后异步校正会改写选区；String 同步延迟重建 TextFieldValue 默认选区为开头。长文本跟随逻辑在布局变化时也滚动到旧选区。
- ChatInputComponents.kt 恢复原生光标、撤下自绘覆盖层调用及点击校正；外部文本在渲染前同步，真正替换落到末尾，同文本保留选区与输入法组合态。软换行边界遵循 Compose 原生定位。
- EchoScrollableTextEditor.kt 只在聚焦、布局与文本匹配且文本/选区实际变化时跟随，布局或焦点变化单独不再触发滚动；保留既有 bringIntoView 钳制与右侧滑块。EditorInteractionPolicy.kt 提取可验证策略。
- UiPolishRegressionTest 新增两项回归；compileDebugKotlin testDebugUnitTest lintDebug --no-daemon --console=plain 退出 0，83 套件/612 项全部通过，Lint 0 Error/88 Warning；git diff --check 退出 0。
- 影响聊天输入与使用共享编辑器的模型回复/系统提示词编辑，不改胶囊动画、数据库或版本。未构建 APK，既有 2.8.2 Release 不含修复。无真机/输入法点击或键盘视觉验收，不能声称所有设备问题已消除。
- 上传前检查完整候选文件及元数据；未跟踪图片与构建输出不上传。设计技能辅助脚本和参考文件本机缺失，未生成额外设计文档。

## 2026-10-06：普通对话自动设定确认后清单隐藏修复（未发版）

- 用户澄清问题为普通对话自动总结设定应用后不出现在会话专属设定清单，上一轮故事角色修复并非此问题的直接修复。
- 根因：isExplicitTimelineEvent 使用允许任意括号标签的解析正则，将【角色特征】等分类误判为时间线；清单显示与请求上下文都调用该过滤器。
- TimelineMemoryHelper.kt 收紧到明确时间标签，保留剧情分类前置时间标签的兼容。无需修改数据库或迁移；仍在库中的隐藏设定可重新显示，已删除数据无法恢复。
- MemoryExtractionRepositoryTest 新增普通对话确认六类设定、重新读取、清单过滤谓词及实际下一次请求携带设定回归，验证不泄漏到其他对话；TimelineGeneralizationAndIsolationTest 补分类与时间标签断言。未进行设备清单视觉验收。
- compileDebugKotlin testDebugUnitTest lintDebug --no-daemon --console=plain 首次退出 1（旧剧情前缀时间标签兼容回归），修复代码后重跑退出 0；83 套件/610 项全部通过，Lint 0 Error/88 Warning；git diff --check 退出 0。
- 版本仍 2.8.2/188、Room v34；未构建 APK，现有 Release 不含此修复。隐私检查排除未跟踪图片及构建产物，上传状态以实际交付为准。

## 2026-10-06：主动提取局部设定应用修复（未发版）

- 已确认根因：角色上下文被全局角色 ID 非空条件阻挡，未绑定角色卡的故事即使存入局部角色也不会注入上下文；界面还在异步保存完成前显示成功。
- RoleplayRepository.kt 始终读取有效角色（包含局部角色）；ChatViewModel.kt 从数据库读取当前会话，保存完成后才清除候选并回调成功，异常保留候选并反馈；ChatScreen.kt 改为完成回调提示。
- MemoryExtractionRepositoryTest.kt 新增数据库重读及上下文回归，覆盖无绑定角色卡、多局部角色与局部世界观。未模拟界面点击或保存失败，不声称完整设备链路通过。
- 首次 compileDebugKotlin testDebugUnitTest lintDebug --no-daemon --console=plain 联合执行退出 1（测试使用不存在的 title 参数）；修正后同命令退出 0。83 套件/609 项，失败/错误/跳过 0，Lint 0 Error/88 Warning；git diff --check 退出 0。
- 版本仍为 2.8.2/188、Room v34；未构建 APK，现有 Release 不含此修复。既有局部角色可重新进入上下文，不代表恢复已丢失数据；真实接口及设备仍待验收。
- 上传检查排除未跟踪原始图片与所有构建输出；核查范围与远端结果以实际交付为准。

## 2026-10-06：增量事件跨时间点覆盖保护（未发版）

- 根因：模型 UPDATE 目标与本地相似内容 APPEND→UPDATE 匹配未限制时间点，确认保存还直接替换旧时间标签。
- AiRepository.kt 在提案匹配及事务保存两处限制同一明确时间点；跨时间或未知时间按 APPEND 处理。提示词同步约束，TimelineMemoryHelper.kt 提供保守时间标签比较（仅忽略空白和分隔符，不猜测自然语言等价）。
- TimelineMemoryTest / MemoryExtractionRepositoryTest 新增两项回归，覆盖不同日期/时段、未知/粗细时间、模型 UPDATE、本地相似 APPEND 和保存时二次保护；原同时间更新测试仍通过。
- compileDebugKotlin testDebugUnitTest lintDebug --no-daemon --console=plain 联合执行退出 0；83 套件/608 项，失败/错误/跳过 0；Lint 0 Error/88 Warning；git diff --check 退出 0。
- 影响仅增量事件提案与保存，不变更数据库、主聊天或动画。版本 2.8.2/188、Room v34；未构建 APK，现有 Release 不含此修复。已覆盖的旧内容无法从此修复自动还原；时间别名不同可能保守新增。
- 提交前核查完整候选文件及元数据，合成回归数据无真实用户内容；未跟踪原始图片不上传。设备与真实接口未验收，远端结果以交付核验为准。

## 2026-10-06：构建命令工作流固化

- 用户明确要求写入规则：“构建 APK”包含 Agent 自行审核同步、验证构建、隐私复核、推送及最新版发布，无需手动复制。
- 根 AGENTS.md 更新新仓库事实与 §2.1；本仓库 PROJECT.md / WORKFLOW_GUIDELINES.md 同步维护指向和清单。
- 不盲目覆盖双目录，不复制旧历史；冲突或隐私疑点暂停确认。仅新仓库最新版 Release，永久保留本机历史 APK。
- 本次仅文档修改，未执行 Gradle 或 APK 构建；差异检查与上传结果以实际交付核验为准。未跟踪图片未纳入。

## 2026-10-06：脱敏迁移与全新历史

- 从核查后的工作文件建立独立仓库，不携带旧 .git、提交、标签、私人配置、未跟踪报告或历史 APK。
- README 与 CHANGELOG 重新编写；release-notes/ 仅保留最新版公开资料。测试中不明归属中转域名改为 .invalid 保留示例；本机用户名路径不进入新仓库。
- 每次提交、推送及附件上传前必须核查完整内容、历史与元数据；疑点未确认禁止上传，报告不重复敏感原文。
- 原项目与本机历史安装包保持不变。旧仓库由用户设为隐藏；未代为删除旧仓库、旧标签或清理平台缓存。
- 源项目执行 compileDebugKotlin / testDebugUnitTest / lintDebug --no-daemon --console=plain 联合命令退出 0。无 APK 重构建；版本 2.8.2/188、Room v34。
- 新仓库推送与 Release 成功与否以实际交付核验为准。原有历史审计记录不复制到新仓库，以免继续公开过往发布材料。
