# Echo 当前源码与已发布版本验收走查

## 2026-12-13 · 2.9.22 全项目审计缺陷统一修复、面向用户重写关于页与 README、移除离线 OCR 与双仓库发布

版本 2.9.22/257；Room 由 v40 显式升级至 **v41（25 个实体，`MIGRATION_40_41`，导出 `41.json`）**；移除 ML Kit OCR、`datastore-preferences` 与 `security-crypto` 三项依赖，零新增第三方依赖；严格未改动 OpenAI 模型相关逻辑与 `echoRelease` 签名配置。主要改动与验证结果：
- **安全与稳定性加固**：修复 `@` 语法高亮死循环、Markdown 递归与 URI 白名单、R8 序列化规则、密钥解密回吐与遮罩、附件路径穿越校验、正则 ReDoS 防护、隐藏对话锁 PBKDF2/防暴力/后台超 1 分钟自动上锁与收藏联动、宏引擎环境变量隔离与 `chatVars` 上限。
- **备份、搜索、PDF 与模式转换**：新增手动备份可选排除 API 密钥/隐藏对话/附件原文件并完善恢复媒体/外观与 FTS 重建；联网搜索改为仅显式开启触发；移除离线 OCR，扫描版 PDF 转图（最多 10 页）交由视觉模型识别；创作转普通对话单事务无损合并角色/场景/记忆。
- **数据库、领域与 UI/性能**：升级 Room v41 补齐索引并修复历史迁移链路；修复世界书、记忆冲突、EPUB 3 导出、压缩档位、统计图表、弹窗/编辑态与主线程磁盘 I/O；重写 `README.md` 与面向用户的「设置 → 关于」文案；新增 `AuditDefectFixesRegressionTest.kt`（21 项）并更新关于页断言（105 套件 / 1,304 项测试）。

冻结验收 `20261213-033630-343`：脚本 / Gradle 退出 0，458.655 秒；105 套件 / 1,304 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 110 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，264.219 秒（4 分 24 秒）。`Echo-v2.9.22.apk` 32,726,685 字节（较 2.9.21 `-13,440,862` 字节），SHA-256 `5ba2013589ad56a15b87d7422a71f42046219c6b805ad3f89e9a89717e6d16a5`；`com.aiassistant`、2.9.22/257、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：112 条目（+1 `res/4j.xml` / -349 ML Kit 与未使用依赖条目 / 变更 11，解压 CRC 全通过）；`resources.arsc` SHA-256 `2350a26415f4ec605742167ca17c52eb2ebe4873aea201a924913703e87506c9`；DEX 7,750,440 字节（-920,736 字节），唯一字符串 30,768 条（较 2.9.21 +5,019 / -10,472），157 条新增可读中文经人工复核均为本版面向用户关于页、备份选项、PDF 视觉提示与安全提示文案，隐私扫描命中 0。排他复制到本机发布目录（266 → 267 文件，265 → 266 APK），全部历史包保留。

设备边界：本次未连接真机；真机覆盖升级（v40 → v41）、备份可选排除、隐藏锁后台超 1 分钟自动上锁、扫描版 PDF 视觉识别及新「关于」页观感待人工复验。

发布核验：版本提交 `00b97cb` 与 annotated 标签 `v2.9.22`（对象 `c5ef3fe`）已通过自动双推同步至 `zhuqichen506-lab/Echo-APP` 与 `zhuqichen505-design/chat-Echo` 并经 `git ls-remote` 核验一致；双仓库 GitHub Release 均为 Latest，唯一附件 `Echo-v2.9.22.apk` 平台 digest、独立下载 SHA-256 与大小（32,726,685 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；旧仓库远端旧 `v2.9.21` Release 与远端旧标签 `v2.9.21` 已撤，本机全部历史标签与全部历史 APK 保留。

## 2026-12-11 · 2.9.21 新增「客户端请求标识」三档切换（Echo / 极简隐身 / Chatbox）与前缀缓存会话键匿名化

版本 2.9.21/256；Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更。本次发布实现设置页三档出站请求标识自由切换（`Echo` / `极简隐身` / `Chatbox`）并同步完成全链路 OkHttp 接管与前缀缓存路由键匿名化，更新「设置 → 关于 → 本次更新 / 功能特性」：
- **集中式策略 `ClientIdentityPolicy.kt`**：定义 `ClientIdentityMode` 三档模式及对应 `User-Agent`、附加识别头与 `sessionRoutingKey` 派生算法；「Echo」保持既有默认行为；「极简隐身」使用通用移动浏览器 UA、不附带额外应用头；「Chatbox」发送 Chatbox 风格 UA、`HTTP-Referer: https://chatboxai.app` 与 `X-Title: Chatbox`。
- **全链路 OkHttp 统一接管与切档清池**：`RetrofitClient.kt` 全部 5 条通道（流式主对话、REST/模型列表、滚动摘要、Embedding、长分析）及 `postJson`/`getJson` 统一接入 `ClientIdentityPolicy`，切换模式时调用 `evictIdleConnections()` 释放空闲保活连接，避免旧连接沿用旧身份。
- **前缀缓存会话路由键同步匿名化**：`PromptCacheHelper.kt` 与 `AiRepository.kt` 覆盖 OpenAI Chat / Responses / Anthropic 主对话与同前缀摘要共 5 处调用点；在「极简隐身」与「Chatbox」模式下，基于本机随机持久化盐值（`client_identity_salt`，不随便携备份外传）与会话 ID 通过 SHA-256 派生标准匿名 UUIDv4，既保留跨轮缓存命中率又杜绝 `echo-conv-` 与自增序号泄露。
- **本地偏好与设置页三选一分段控件**：`PersonalizationManager.kt` 持久化模式与本机盐值、`AiAssistantApp.kt` 启动初始化策略；`SettingsRetryControls.kt`（「设置 → 模型与连接 → 模型失败与重试」）新增主题感知三选一分段控件与当前发送特征预览，并更新 `SettingsScreen.kt` 菜单摘要与关于页文案。
- **回归测试补齐**：在 `NetworkAndKeyStabilityTest.kt`（+2 项）与 `PromptCacheOptimizationTest.kt`（+2 项）补齐三档策略与本地 `ServerSocket` 全通道/双协议抓包验证，同步更新 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件 / 1,283 项测试）。

冻结验收 `20261211-044406-896`：脚本 / Gradle 退出 0，287.557 秒；104 套件 / 1,283 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（284.266 秒）。`Echo-v2.9.21.apk` 46,167,547 字节（较 2.9.20 +4,016 字节），SHA-256 `a2a0430b4eb679edcafe78f495b2ab52c089116fd3e5dc67eb890a129ce0b6b9`；`com.aiassistant`、2.9.21/256、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：460 条目（+6 项既有 `drawable/echo_wordmark_art` 矢量资源 XML / 0 删除 / 6 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`、`resources.arsc`，解压 CRC 全通过）；`resources.arsc` SHA-256 `f22d0a5de7f35bc55553f60cc6b9d6527a3d6fafbb170720edf18b34b34f7710`，186 张位图与 2.9.20 逐字节一致；DEX 8,671,176 字节（+5,232 字节），唯一字符串 36,221 条（较 2.9.20 +46 / -15），19 条新增可读中文与 27 条新增 ASCII 字符串经人工逐条核验均为本版客户端标识选项/说明/关于页文案、UA/Chatbox 公开标识头、偏好键名、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（265 → 266 文件，264 → 265 APK），全部历史包保留。

设备边界：本次未连接真机；真机覆盖安装、设置页三选一分段控件观感及三档请求标识在真实上游网关的表现待人工复验。

发布核验：版本提交 `a8c2d54` 与 annotated 标签 `v2.9.21`（对象 `8a367ff`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.21.apk` 平台 digest、独立下载 SHA-256 与大小（46,167,547 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.20` Release 及远端旧标签 `v2.9.20` 已撤，本机全部历史标签与全部历史 APK 保留。

## 2026-12-11 · 2.9.20 多对话 3 标签页与重绘图标、顶栏三键等距去底色、一体化/隐藏独立显示、分支新标签页打开及软键盘收缩光标可见性修复

版本 2.9.20/255；Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更。本次发布围绕用户提出的 7 项对话多标签页交互、图标排版与编辑器体验需求完成端到端实现，同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`：
- **「添加对话标签页」图标重绘与更名**：`ChatDualSwitcher.kt` 新增标签页外框加居中加号的矢量图标 `EchoAddTabIcon`，将顶栏入口、管理弹窗及关于页统一更名为「添加对话标签页」。
- **顶栏右侧三键等距与去底色亮起**：`ChatScreen.kt` 与 `ChatContextComponents.kt` 取消标签页按钮下方原有的圆形底色亮起、移除 `ContextUsageButton` 不对称右侧边距，将「添加对话标签页」「对话上下文容量」「对话设置 / 故事创作设置」统一为 `44dp` 等宽等距布局。
- **标签栏一体化与隐藏工具栏独立显示**：顶部工具栏可见时将 `AttachedConversationTabSection` 内嵌于同一 `Surface + echoHazePanel` 面板并以细分隔线融为一体；隐藏输入栏与顶部工具栏时以 `StandaloneConversationTabBar` 独立悬浮于顶部不跟随隐藏，并将 `isBarsHidden` 提升至 `ChatScreen` 宿主层确保切页保持隐藏态。
- **扩展至最多显示 3 个对话标签页**：`ChatTabBarState` / `ChatTabBarReducer` 扩展至 1–3 个对话，`ConversationTabRow` 等宽展示 2–3 个标签页并支持点击切换与长按管理，`ConversationTabPickerDialog` 支持新增标签、指定替换槽位、单独关闭单个标签及一键关闭标签栏。
- **创建分支新增「在新标签页打开」**：`ChatScreen.kt` 分支创建成功弹窗升级为「确定 / 在新标签页打开 / 跳转到新对话」三项操作，兼容普通与隐藏会话分支对账与标题解析。
- **「更换对话标签页」图标重新设计**：新增中心对称双向弧尾替换箭头 `EchoReplaceTabIcon`，彻底区别于「对话设置」的 `Tune` 滑杆图标。
- **编辑模型回复与系统设定输入法收缩光标可见性修复**：严格不改动原有输入法弹出、焦点与选区句柄逻辑，在 `EditorInteractionPolicy.kt` 与 `EchoNativeTextField.kt` 新增只读视口收缩滚动跟随（`computeViewportShrinkTargetScroll`）与外层容器 `BringIntoViewRequester` 局部光标区请求（`computeCursorLocalBringIntoViewRect`），并将对话/故事/全局系统设定与词条编辑统一接入 `EchoScrollableTextEditor`。
- **回归测试补齐**：升级 `UiPolishRegressionTest.kt`、在 `EditorCursorRenderingTest.kt` 新增 2 项 Robolectric 端到端软键盘收缩测试并同步 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件 / 1,279 项测试）。

冻结验收 `20261211-040437-575`：脚本 / Gradle 退出 0，364.846 秒；104 套件 / 1,279 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（283.284 秒）。`Echo-v2.9.20.apk` 46,163,531 字节（较 2.9.19 +16,384 字节），SHA-256 `0cdfba43c594aa25c2dfb00e283a709c132fee15f9d7fc9ced648fc96aa9202e`；`com.aiassistant`、2.9.20/255、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 186 张位图均与 2.9.19 逐字节一致；DEX 8,665,944 字节（+15,588 字节），唯一字符串 36,190 条（较 2.9.19 +130 / -92），26 条新增可读中文与 104 条新增 ASCII 字符串经人工逐条核验均为本版标签页/分支/关于页文案、矢量图标名、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（264 → 265 文件，263 → 264 APK），全部历史包保留。

发布核验：版本提交 `3f0492b` 与 annotated 标签 `v2.9.20`（对象 `f10bc1b`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.20.apk` 平台 digest、独立下载 SHA-256 与大小（46,163,531 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.19` Release 及远端旧标签 `v2.9.19` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；真机覆盖安装、顶栏三键等距与重绘图标观感、3 标签页一体/隐藏独立显示、创建分支新标签页打开以及真实输入法弹出收缩后光标定位可见性待人工复验。

## 2026-12-08 · 2.9.19 原地精修提示词与上下文重构、重新编辑同心图标重画、对话设置模型列表修复、全仓覆盖浮层恢复、外观开关调序与右侧范围列表重构

版本 2.9.19/254；Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更。本次发布围绕用户提出的 6 项核心体验与交互修复完成端到端实现，同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`：
- **原地精修遵循系统提示词与自定义修改提示**：`AiWorkbenchRuntimeHelper.kt`、`AiRepository.kt`、`ChatViewModel.kt` 与 `ChatScreen.kt` 完整承接当前对话有效系统提示词（普通对话专属/全局提示词、角色扮演/创作 `assembleRoleplayContext` 角色与场景设定、世界书、会话设定、时间线、导演便签、模式芯片、章节节拍与宏渲染），确立「系统提示词基线 + 用户自定义修改提示最高优先」层级，按 `targetMessageId` 精准定位目标消息前序轮次，并修复追问微调对照 `previousCandidate` 的零改动重试基准。
- **重画「重新编辑」同心矢量图标**：`ChatMessageComponents.kt` 的 `EchoEditRegenerateIcon` 重绘为以画布中心 `(12, 12)` 为同心基准的前景斜向铅笔与正后方顺时针双向重新生成箭头圆环（圆环严格位于铅笔正后方并留出清晰镂空边界）。
- **对话设置模型列表字号、间距与左侧选中标记**：`ModelOptionText` 显式统一为与原触发窗一致的 `bodyMedium` 字号，移除 `EchoUnifiedDropdownOptionRow` 中 M3 `Surface(onClick)` 48dp 隐性撑高并收紧项内/项间留白，强化当前选中模型左侧勾选标记与主色高亮并修复 `apiConfigId <= 0L` 兜底匹配与占位去重。
- **全仓下拉恢复覆盖浮层展开**：`EchoUnifiedDropdownSelector` 默认 `expandInPlace = false`，以同形、同色、同宽的原位浮层直接覆盖下方内容而不推动下方页面滑动，并同步迁移 `SettingsUniversalModelPicker.kt`。
- **外观设置开关调序**：`SettingsAppearanceTab.kt` 将「阅读排版也用于普通对话」移至「正文字体也用于普通对话」正上方。
- **右侧搜索范围选择列表重构**：`EchoCompactUnifiedDropdownSelector` 新增 `triggerHeight` / `matchAnchorWidth` / `unifiedSurfaceColor` / `bodyContentPadding` / `itemSpacing`，`SideAnchorNavigator.kt` 的 `AnchorScopeFilterButton` 与搜索框统一 `36dp` 高度与描边宽度，展开态同宽同色同框无缝覆盖展开、取消左侧勾选图标并消除右侧多余大片空白。
- **回归测试补齐**：在 `MemoryExtractionRepositoryTest.kt`（+1 项）与 `UiPolishRegressionTest.kt`（+3 项净增，含 Robolectric `ShadowWindowManagerImpl` 真实浮层窗口测量）补齐 6 项需求全覆盖回归测试并同步 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件 / 1,276 项测试）。

冻结验收 `20261208-022039-500`：脚本 / Gradle 退出 0，569.765 秒；104 套件 / 1,276 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，12 分 41 秒（762.075 秒）。`Echo-v2.9.19.apk` 46,147,147 字节（较 2.9.18 +0 字节），SHA-256 `fee0a54208e5b1f1537eeb659a3b9ea3fde3f4fe140a7ca3a4226a4efbe7414a`；`com.aiassistant`、2.9.19/254、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 186 张位图均与 2.9.18 逐字节一致；DEX 8,650,356 字节（+15,116 字节），唯一字符串 36,152 条（较 2.9.18 +79 / -60），28 条新增可读中文与 51 条新增 ASCII 字符串经人工逐条核验均为本版精修提示词模板/关于页文案、XML 标签、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（263 → 264 文件，262 → 263 APK），全部历史包保留。

发布核验：版本提交 `1746a3d` 与 annotated 标签 `v2.9.19`（对象 `c2ab44b`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.19.apk` 平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.18` Release 及远端旧标签 `v2.9.18` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；真机覆盖安装、原地精修真实模型生成效果、重新编辑同心图标观感、对话设置模型列表浮层与间距、全仓下拉覆盖表现、外观开关排布及右侧搜索范围选择列表实测待人工复验。

## 2026-12-07 · 2.9.18 已发文件最右对齐、右侧记录文件名标注与四范围筛选、输入框微抬、原位展开列表修复与 12 套主题细节精修

版本 2.9.18/253；Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更。本次发布围绕用户提出的 6 项对话体验、下拉交互与全主题细节打磨需求完成端到端实现，同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`：
- **已发文件最右对齐**：`ChatMessageComponents.kt` 将 `AttachmentGroupBubble` 的 `LazyRow` 替换为包裹内容宽度的可横滑 `Row`，修复有限宽度下容器撑满导致文件偏左的问题，并修正无气泡阅读模式下的用户附件左对齐缩进（纯文件底栏同步右对齐）。
- **右侧发送记录文件名显示、文件标注与左侧四范围筛选**：`SideAnchorNavigator.kt` 与 `ChatContextComponents.kt` 解析 `Message.attachments`，纯文件记录直接显示真实文件名并附带「文件 / 文件×N」徽章、图文/文字+文件同步显示附件名副行，并在搜索框左侧接入「全部 / 提问 / 回复 / 文件」范围筛选器（空词即时过滤、带词范围内多词 AND 匹配）。
- **对话页输入框微抬**：`ChatInputComponents.kt` 调整 `ChatInputBar` 垂直留白（顶 `6dp` / 底 `16dp`），整体柔和上移 `8dp`。
- **全仓展开列表原位展开与外观统一**：`EchoUnifiedDropdown.kt` 默认启用原位单一 `Surface` 向下展开（`expandInPlace = true`），修复对话设置模型切换等弹窗选择器生成异形异色新窗口的缺陷；统一全仓 15 处下拉的圆角、底色、顶栏内边距与描边宽度，去除展开时突兀追加的装饰线。
- **12 套主题细节工艺与装饰层级重塑**：重构「墨白 (`SwissRule`)」移除失衡的左上长线与右上短线改为对称精密上下建筑内细线，逐套精修全部 12 套主题边饰并同步 `SettingsAppearanceTab.kt` 微缩材质预览；在 `EchoHaze.kt` / `EchoGlassCard.kt` 新增 `showOrnament` 确立统一装饰层级（仅主内容卡片、主弹窗与用户气泡启用边饰，输入框/顶栏/切换条/下拉/按钮/搜索框/横幅/指标小卡关闭边饰）。
- **回归测试补齐**：在 `ChatNavigationAndFavoritesTest.kt`（+1 项）与 `UiPolishRegressionTest.kt`（+5 项）新增 6 项单元与 Robolectric 界面测试并同步 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件 / 1,272 项测试）。

冻结验收 `20261207-192544-028`：脚本 / Gradle 退出 0，391.642 秒；104 套件 / 1,272 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 13 秒。`Echo-v2.9.18.apk` 46,147,147 字节（较 2.9.17 +0 字节），SHA-256 `b35f8a35f0174fddd381df8112cc743895f48ede3fa18b42359264e1cda82a59`；`com.aiassistant`、2.9.18/253、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d` 与 181 张位图均与 2.9.17 逐字节一致；DEX 8,635,240 字节（+12,744 字节），唯一字符串 36,133 条（较 2.9.17 +102 / -68），36 条新增可读中文与 66 条新增 ASCII 字符串经人工逐条核验均为本版导航筛选/主题说明/关于页文案、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（262 → 263 文件，261 → 262 APK），全部历史包保留。

发布核验：版本提交 `43a157f` 与 annotated 标签 `v2.9.18`（对象 `02dfeef`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.18.apk` 平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.17` Release 及远端旧标签 `v2.9.17` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；真机覆盖安装、已发文件右对齐、右侧记录文件名标注与四范围筛选、输入框微抬观感、原位下拉展开动画及 12 套主题细节实测待人工复验。

## 2026-12-07 · 2.9.17 多轮历史附件持续可读、零依赖 Office/全页 PDF 解析、放开长度限制与轻量文件预览

版本 2.9.17/252；Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更。本次发布修复多轮对话仅首轮读取上传文件的问题，新增 `.docx`/`.xlsx`/`.pptx`/`.ppt` 零依赖解析、放开文本/代码与 PDF 内容长度限制并接入零依赖轻量文件预览，同步更新「设置 → 关于 → 本次更新 / 功能特性」：
- **多轮历史附件持续可读与预算/摘要一致性**：新增 `AttachmentContextHelper.kt`，统一 OpenAI Chat / OpenAI Responses / Anthropic 三条协议链的历史附件还原；修复纯附件无文字消息被上下文装配与压缩路径过滤的问题；`ContextCompressionPlanner` 纳入附件 Token 估算、滚动摘要转写与超长附件分块；`ChatScreen`「重新编辑」自动回填原附件；切换至纯文本模型时历史图片安全降级为文字占位。
- **零依赖 Office 解析与放开文本/PDF 长度限制**：新增 `DocumentContentExtractor.kt`（纯 Kotlin 解析 `.docx`/`.xlsx`/`.pptx` 及旧版二进制 OLE2 `.ppt`）、`PdfTextExtractor.kt`（全页提取 `FlateDecode` / `ToUnicode` CMap / `/ObjStm` 内嵌中英文文字，扫描页按页回退 `PdfRenderer` + OCR 无 5 页上限）与 `AttachmentStorage.kt`（原始文件与超长提取正文外置至私有目录，规避 Android SQLite 2 MB `CursorWindow` 行上限并保障重启离线可读）；取消文本 50,000 字符截断并支持 UTF-8 / UTF-16 BOM / GB18030 自动解码。
- **零依赖轻量文件预览**：新增 `AttachmentPreviewDialog.kt`，在发送前输入栏（`ChatInputComponents.kt`）与发送后消息气泡（`ChatMessageComponents.kt`）统一接入点击预览与文件类型图标——图片缩放平移 + 切换 OCR 文字、PDF 原生 `PdfRenderer` 逐页翻阅 + 切换提取文字、长文本/代码/Markdown/Office 分块流畅滚动与复制、其他格式经 `FileProvider` 一键调用系统应用打开。
- **回归测试补齐**：新增 `FileAttachmentPersistenceAndPreviewTest.kt`（11 项）与 `ChatRetryRepositoryTest.kt` 多轮协议端到端测试（2 项）并同步 `ApiChatExperienceUpgradesTest.kt` 关于页断言（104 套件 / 1,266 项测试）。

冻结验收 `20261207-042233-406`：脚本 / Gradle 退出 0，594.454 秒；104 套件 / 1,266 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 19 秒（319.056 秒）。`Echo-v2.9.17.apk` 46,147,147 字节（较 2.9.16 仅 +65,896 字节），SHA-256 `06dbeee51e5e9bb2762257bb4543b63f23df1a035872d7b84b1023036158562c`；`com.aiassistant`、2.9.17/252、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 6 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`、`resources.arsc`，解压 CRC 全通过）；`resources.arsc` SHA-256 `0f8bdbfe49dd14e47a55db7a11ddc9d28298513e05ea47f24d399f7c45fed02d`，186 张位图与 2.9.16 逐字节一致；DEX 8,622,496 字节（+94,352 字节），唯一字符串 36,099 条（较 2.9.16 +554 / -88），90 条新增可读中文与 464 条新增 ASCII 字符串经人工逐条核验均为本版附件解析/预览文案、Office/PDF 解析令牌、图标、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（261 → 262 文件，260 → 261 APK），全部历史包保留。

发布核验：版本提交 `61a5606` 与 annotated 标签 `v2.9.17`（对象 `bcb387e`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.17.apk` 平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.16` Release 及远端旧标签 `v2.9.16` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；真机覆盖安装、多轮历史附件追问、`.docx`/`.xlsx`/`.pptx`/`.ppt` 与多页 PDF 解析及点击预览实测待人工复验。

## 2026-12-06 · 2.9.16 修复悬浮窗模式下展开下拉列表错位与矮小窗高度自适应

版本 2.9.16/251；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布修复 v2.9.15 引入的悬浮窗模式下展开下拉列表错位问题（经用户确认纳入工作区既有 `EchoFloatingPopupPosition.kt` 草稿并完善），同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`：
- **悬浮窗 `Popup` 坐标漂移与窗口边界统一校正**：完善 `EchoFloatingPopupPosition.kt`（`FloatingPopupPositionCorrector`、`correctFloatingPopupGeometry`、`correctAnchorBoundsWithMatrix`、`resolveHostWindowAnchorBounds`）；对持有锚点 `LayoutCoordinates` 的下拉选择器按实时 `positionInRoot() + hostView.locationInWindow` 还原宿主窗口局部坐标，对无外包锚点的玻璃菜单按 `CalculateMatrixToWindowApi29` 同源矩阵做逆变换（兼容纯平移漂移与窗口缩放），并按 `minOf(windowSize, hostWindowSize)` 钳制浮层可用边界（保留 IME 收缩高度），全屏正常模式零侵入直通。
- **全仓下拉列表、搜索下拉、玻璃菜单与底栏悬浮提示统一接入及高度收敛**：`EchoUnifiedDropdown.kt`（`EchoUnifiedDropdownSelector` / `EchoCompactUnifiedDropdownSelector` / `EchoUnifiedSearchDropdown`）、`EchoHaze.kt`（`EchoGlassDropdownMenu` / `EchoAnchoredDropdownPopup`）与 `ChatMessageComponents.kt`（`FooterTooltipActionButton`）全部接入校正器；新增 `availableBodyHeightPx` / `availableWindowWidthPx` 与 `computeAttachedDropdownAvailableHeightPx`，在较矮/较窄悬浮窗及弹起软键盘时自动收敛下拉正文高度与胶囊宽度，确保标题栏与搜索框始终贴合原位不跳移、不遮挡输入框。
- **回归测试补齐**：在 `FloatingSelectionHandleTest.kt`、`UiPolishRegressionTest.kt` 与 `ApiChatExperienceUpgradesTest.kt` 新增 4 项测试并同步关于页断言（103 套件 / 1,253 项测试）。

冻结验收 `20261206-032906-518`：脚本 / Gradle 退出 0，331.94 秒；103 套件 / 1,253 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 06 秒（306.225 秒）。`Echo-v2.9.16.apk` 46,081,251 字节，SHA-256 `636d97b24598837aa76f46b5895bd857110d220eaff5a271d5fb99ef57459757`；`com.aiassistant`、2.9.16/251、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.15 逐字节一致；DEX 8,528,144 字节（+4,124 字节），唯一字符串 35,633 条（较 2.9.15 +27 / -12），6 条新增可读中文与 21 条新增 ASCII 字符串经人工逐条核验均为本版关于页文案、校正类型字段、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（260 → 261 文件，259 → 260 APK），全部历史包保留。

发布核验：版本提交 `cd49acc` 与 annotated 标签 `v2.9.16`（对象 `bf91da4`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.16.apk` 平台 digest、独立下载 SHA-256 与大小（46,081,251 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.15` Release 及远端旧标签 `v2.9.15` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：按用户指示本次不操作本机连接设备；真机覆盖安装及自由悬浮窗展开各类下拉列表、搜索框模型下拉与玻璃菜单实测待人工复验。

## 2026-12-05 · 2.9.15 同页双对话切换、OpenAI Responses 协议、搜索框下拉与清空模型、一体化展开动画与报错限高滚动

版本 2.9.15/250；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布围绕用户提出的 6 项需求完成端到端实现，并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`：
- **同页双对话快速切换**：新增 `ChatDualSwitcher.kt` 并在 `ChatGenerationManager.kt` 暴露 `generatingIds` 流、`ChatScreen.kt` 拆分为双槽位宿主与按会话 ID 独立缓存的 `LazyListState`，支持同页绑定 A/B 双对话一键瞬切、独立保留各自滚动位置与输入草稿、显示后台生成圆点及随时更换/关闭对照会话。
- **删除 API 快速预设并支持 OpenAI Responses API (`/responses`)**：`SettingsApiConfigDialog.kt` 移除「快速预设」并提供 `OpenAI (Chat)` / `OpenAI (Responses)` / `Anthropic` 三协议；新增 `OpenAiResponsesHelper.kt`（请求构建、非流式解析与有状态 SSE 流解析器）、更新 `ApiEndpointHelper.kt` 并在 `AiRepository.kt` 完整覆盖主对话与 7 条辅助调用链路。
- **搜索框一体化模型下拉与清空已配置模型**：API 编辑页读取模型列表通过 `EchoUnifiedSearchDropdown` 将展开/收起按键收纳至搜索框内并贴合下缘浮层展开（不推动下方内容且保持输入焦点）；已配置模型管理栏新增「清空已配置模型」与二次确认弹窗。
- **全应用一体化向下展开选择器与左侧选中标记**：新增 `EchoUnifiedDropdown.kt`（原窗口同一坐标连续外框向下展开动画、贴近底缘自动向上翻转）并将 `EchoSelectionIndicator.kt` 升级为左侧对勾标记，统一升级全仓 13 处同类下拉选择器。
- **对话页报错窗口限高与内部滑动**：顶部报错横幅按视口 `28%` 钳制至 `140–220dp`（固定标题与复制/关闭按钮）、消息内报错/中断卡片正文限制 `260dp`、实时多 Key 报错明细限制 `180dp` 并移除 3 行截断，均支持内部纵向滑动阅读全文。

冻结验收 `20261205-025746-599`：脚本 / Gradle 退出 0，586.679 秒；103 套件 / 1,249 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 56 秒（296.518 秒）。`Echo-v2.9.15.apk` 46,081,251 字节，SHA-256 `77f0853a3170270bbd5b7ed50dc4d1adaf9139c54f07477109c93eb6db634c57`；`com.aiassistant`、2.9.15/250、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.14 逐字节一致；DEX 8,524,020 字节（+69,760 字节），唯一字符串 35,618 条（较 2.9.14 +247 / -120），45 条新增可读中文与 202 条新增 ASCII 字符串经人工逐条核验均为本版功能文案、协议字段、版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（259 → 260 文件，258 → 259 APK），全部历史包保留。

发布核验：版本提交 `8b286df` 与 annotated 标签 `v2.9.15`（对象 `291cd35`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.15.apk` 平台 digest、独立下载 SHA-256 与大小（46,081,251 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.14` Release 及远端旧标签 `v2.9.14` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；覆盖安装启动、同页双对话切换、真实 OpenAI Responses 接口收发、搜索框一体化模型下拉与清空模型、全应用一体化展开动画手感及超长报错窗口滑动阅读待人工实机复验。

## 2026-12-04 · 2.9.14 主题精简与差异化、设置悬浮下拉与 API 管理 8 项体验优化

版本 2.9.14/249；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布整合 8 项主题与 API 管理体验优化，并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`：
- **归档下线「放映室」「声呐」「拾页」三套主题**：完整定义归档至 `design/archived-themes/`（不在 Gradle `app/src/main` 源集内，不编入 APK），活跃主题精简为 12 套（7 维仍 100% 互异），旧存档主题 ID 经 `EchoAppearancePreset.sanitize()` 安全回落为 `existing`。
- **「毛边文库 / 漆匣 / 晨刊」差异化重构**：从浅深色板、字体家族（全思源宋 / 站酷小薇配无衬线 / 粗宋刊头配霞鹜新晰黑与等宽电讯标）、圆角阶梯（6dp / 12dp / 2dp）、段落缩进与代码高亮五维显著区隔，12 套主题双模式 13 组角色色对及代码高亮均通过 WCAG AA ≥ 4.5:1 对比度校验。
- **外观设置排版与字体改为悬浮展开列表**：`SettingsAppearanceTab.kt` 新增 `AppearanceAnchoredDropdownSelector`（`EchoAnchoredDropdownPopup`），展开时不挤压下方内容且实时预览真实字形。
- **修复 API 配置顺序同步**：`AiRepository.kt`、`ChatModelSelectors.kt`、`ChatViewModel.kt` 与 `MainActivity.kt` 全链路遵循自定义 API 排序，对话设置模型列表不再将当前模型强制置顶，并在调整排序返回已打开对话后自动刷新。
- **API 配置管理卡片紧凑化、边缘拖拽自动滚动与右侧快捷列表**：`SettingsGlassCard` 支持可选 `contentPadding`、`ApiConfigCard` 均衡收紧三处垂直留白；`SmoothReorderState.kt` 新增 `ReorderAutoScrollController` 与帧驱动边缘热区滚动、`ApiConfigTab` 改用 `Column(verticalScroll)` 避免跨屏拖动销毁手柄；标题栏右侧移除提示文案并增设可展开的「全部 API (N)」悬浮列表直达编辑页。
- **未完善 API 草稿保存（默认停用）与启用前校验**：新增 `ApiConfigValidation.kt`，在编辑页、仓储层（`saveApiConfig` / `setApiConfigEnabled`）、卡片开关与新对话默认 API 选择器四层统一拦截未满足原有完整要求（有效接口地址、非空 API Key、合法默认模型）的启用与设为默认操作。

冻结验收 `20261204-224620-766`：脚本 / Gradle 退出 0，526.262 秒；103 套件 / 1,245 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 45 秒。`Echo-v2.9.14.apk` 46,048,479 字节，SHA-256 `7caf23365c15fac4f08c1b9c33df1b377eaa749dd26812445bb2360d1972f1d6`；`com.aiassistant`、2.9.14/249、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 181 张位图均与 2.9.13 逐字节一致；DEX 8,454,260 字节（-11,936 字节），唯一字符串 35,491 条（较 2.9.13 +90 / -102），42 条新增可读中文与 48 条新增 ASCII 字符串经人工逐条核验均为本版文案/版本号与 R8 描述符，隐私扫描新增命中 0。排他复制到本机发布目录（258 → 259 文件，257 → 258 APK），全部历史包保留。

发布核验：版本提交 `97f64c8` 与 annotated 标签 `v2.9.14`（对象 `425575f`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.14.apk` 平台 digest、独立下载 SHA-256 与大小（46,048,479 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.13` Release 及远端旧标签 `v2.9.13` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；覆盖安装启动、12 套主题浅/深双模式观感与「毛边文库 / 漆匣 / 晨刊」区分度、外观排版/字体浮层下拉体验、API 卡片紧凑度与跨屏边缘拖拽滚动手感、右侧「全部 API」快捷入口及草稿保存/补全启用流程待人工实机复验。

## 2026-12-04 · 2.9.13 API 方括号模型名兼容、真实拉取报错诊断与流式滚动/思考展开修复

版本 2.9.13/248；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布整合 API 模型拉取两项核心修复与对话流式跟随/思考面板展开修复，并同步更新「设置 → 关于 → 本次更新 / 功能特性」：
- **API 模型列表兼容方括号前缀与后缀命名**：新增 `ModelNameSanitizer.kt` 统一替代 `AiRepository.kt` 与 `SettingsApiConfigDialog.kt` 中原 `blockedEdges` 对 `[` / `]` 的一刀切拦截，允许合法成对非空方括号前缀/后缀模型 ID（如 `[渠道]claude-opus-4-6`、`gemini-2.5-pro[free]`）通过自动拉取、手动添加与持久化保存，同时继续拦截控制字符、首尾引号/反斜杠、未闭合或反向括号及残缺 JSON 数组碎片。
- **API 模型拉取真实失败原因诊断**：新增 `ModelFetchErrorFormatter.kt` 并在 `SettingsApiConfigDialog.kt` 与 `AiRepository.kt` 接入结构化报错展示，准确呈现 DNS 域名解析失败、连接/读取超时、HTTPS/TLS 握手异常、连接被拒绝/中断、HTTP 状态码（提取 JSON 错误或 HTML `<title>`）、非 JSON 响应、模型清单为空、HTTP 白名单拦截与 Key 冷却等具体原因，并对服务端可能回显的密钥自动脱敏。
- **对话流式自动跟随与思考面板展开防裁切修复**：`ChatScrollPolicy.kt` 与 `ChatScreen.kt` 计入 `afterContentPadding` 精确判断底距、通过 `runProgrammaticScroll` 与 `reduceAutoFollowOnScrollState` 隔离程序化滚动与真实拖动、平滑 `scrollBy` 拉回底部锚点并经 `snapshotFlow.conflate()` 补齐 70ms 节流尾帧；`ChatMessageComponents.kt` 在流式生成期间取消高度裁切动画、静态消息顶部锚定展开，并新增 `StreamingScrollAndThinkingTest.kt`（7 项）与 `ModelNameSanitizerAndFetchErrorTest.kt`（5 项）及 `ChatRetryRepositoryTest.kt` 端到端回归测试（1 项）。

冻结验收 `20261204-204015-037`：脚本 / Gradle 退出 0，559.047 秒；103 套件 / 1,240 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒。`Echo-v2.9.13.apk` 46,048,483 字节，SHA-256 `100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`；`com.aiassistant`、2.9.13/248、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.12 逐字节一致；DEX 8,466,196 字节（+15,052 字节），唯一字符串 35,503 条（较 2.9.12 +119 / -30），46 条新增可读中文与 73 条新增 ASCII 字符串经人工逐条核验均为本版模型清洗/错误诊断/流式滚动/关于页文案与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（257 → 258 文件，256 → 257 APK），全部历史包保留。

发布核验：版本提交 `9447325` 与 annotated 标签 `v2.9.13`（对象 `a28fe37`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.13.apk` 平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.12` Release 及远端旧标签 `v2.9.12` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；覆盖安装启动、手机端代理/直连下带方括号前缀模型列表拉取与诊断卡片展示、流式长输出贴底跟手体验及思考面板流式展开效果待人工实机复验。

## 2026-12-02 · 2.9.12 全量 15 套主题细节深化、消息底栏按键交换、图标焕新与长按悬浮提示

版本 2.9.12/247；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布整合全量 15 套外观主题微工艺深化与对话消息底栏 5 项交互/图标优化，并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`：
- **全量 15 套外观主题 7 维互异与微工艺精修**：在 `EchoThemeStyle.kt`、`Type.kt`、`EchoPaperTexture.kt`、`EchoThemeChrome.kt`、`EchoSectionHeader.kt`、`SyntaxHighlighter.kt`、`MarkdownTableBlock.kt`、`MarkdownText.kt`、`EchoGlassCard.kt`、`ChatMessageComponents.kt`、`HomeScreen.kt`、`SettingsAppearanceTab.kt` 完成 7 维结构 100% 互异、内置纤雅小薇/清晰黑体排版、15 套代码语法高亮（浅/深双模式 180 组核心语义色全达 WCAG AA 对比度）、主题自适应表格与多行引用块全高修复、以及设置页实时响应浅深色模式的微缩材质预览卡。
- **对话消息底栏按键位置交换、统一铅笔符号、全新「重新编辑」图标与长按悬浮提示**：在 `ChatMessageComponents.kt` 交换用户消息「收藏」与「仅修改内容」位置、交换模型回复「收藏」与「编辑回复」位置；统一将「仅修改内容」与「编辑回复」使用 `Icons.Default.Edit` 铅笔符号；新增「前景铅笔 + 后方顺时针重新生成圆弧箭头」4 路径复合矢量图标 `EchoEditRegenerateIcon` 用于「重新编辑」；新增 `FooterTooltipActionButton` 覆盖用户与模型消息下方全部仅显示符号的功能键（含版本切换上一版/下一版、复制、编辑、分支、引用、重新生成与更多操作），长按带触觉反馈弹出悬浮提示、不抢占输入法焦点且兼容自由小窗坐标自适应。

冻结验收 `20261202-031726-018`：脚本 / Gradle 退出 0，343.616 秒；101 套件 / 1,227 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 42 秒。`Echo-v2.9.12.apk` 46,048,483 字节，SHA-256 `b638c1200af3149008e6468d900685e189b8df35b8f55071d6df15bf885aa075`；`com.aiassistant`、2.9.12/247、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 181 张位图均与 2.9.11 逐字节一致；DEX 8,451,144 字节（+61,916 字节），唯一字符串 35,413 条（较 2.9.11 +128 / -59），24 条新增可读中文经人工逐条核验均为本版主题文案、晨刊前导标、关于页更新说明与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（256 → 257 文件，255 → 256 APK），全部历史包保留。

发布核验：版本提交 `e3c7e44` 与 annotated 标签 `v2.9.12`（对象 `5b0f5f7`）已推送，远端 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 `Echo-v2.9.12.apk` 平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.10` Release 及远端旧标签 `v2.9.10` / `v2.9.11` 已撤，本机全部历史标签与全部历史 APK 保留。

设备边界：本次未连接真机；覆盖安装启动、15 套主题浅/深双模式切换与微缩材质预览观感、消息底栏按键交换、「重新编辑」新符号辨识度及各纯符号按键长按悬浮提示（含自由小窗模式）待人工实机复验。

## 2026-12-01 · 2.9.11 悬浮窗输入框水滴光标样式统一与消息文本选区光标错位修复

版本 2.9.11/246；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布聚焦悬浮窗（自由小窗）模式下的两项选区光标体验问题并同步更新「设置 → 关于 → 本次更新」：
- **悬浮窗输入框选区光标样式统一**：保持 `EchoNativeTextField.kt` 及既有防错位坐标定位逻辑零改动，仅更新 `EchoEditorSelectionHandles.kt` 视觉手柄为与全屏正常模式一致的 Compose 标准 `25dp` 水滴光标（`40dp` 触控热区、左尖端右上 / 右尖端左上对齐、遵循 `LocalTextSelectionColors` 与 Bidi 方向）。
- **悬浮窗消息文本选区光标错位修复**：新增 `EchoSelectionContainer.kt` 并替换 `ChatMessageComponents.kt` 中模型回复、用户消息与引用/工具详情 3 处 `SelectionContainer`，通过局部作用域 `WindowManager` 代理按实测漂移实时克隆校准 `TYPE_APPLICATION_SUB_PANEL` 手柄位置并在内部恢复真实 `LocalView`，消除自由窗口下选区双水滴光标偏移至窗口外的问题且保持全屏模式零侵入。

冻结验收 `20261201-210159-710`：脚本 / Gradle 退出 0，514.162 秒；101 套件 / 1,222 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 33 秒。`Echo-v2.9.11.apk` 46,015,715 字节，SHA-256 `511a87697a78d79f67eef4402b4ac377b58aadde17179b2a306062c08a91ee6b`；`com.aiassistant`、2.9.11/246、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.10 一致；DEX 8,389,228 字节（+4,732 字节），唯一字符串 35,345 条（较 2.9.10 +42 / -25），7 条新增可读中文经人工逐条核验均为本版关于页文案与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（255 → 256 文件，254 → 255 APK），全部历史包保留。

发布核验：版本提交 `907b8ae` 与 annotated 标签 `v2.9.11`（对象 `bc8c40c`）已推送，远端 main 与 peeled 标签一致；因本机 `gh` 令牌失效，GitHub Release `v2.9.11` 上传待重新授权（`gh auth refresh -h github.com`），远端旧 v2.9.10 Release / 标签暂保留未撤，本机历史标签与全部历史 APK 保留。

真机验证与边界：已通过 `adb install -r` 覆盖安装至 Android 平板真机并完成自由悬浮窗与全屏实测（模型回复中段/首字、用户消息选字与拖拽扩选、悬浮窗移动实时跟手、输入框中段/首字标准 `25dp` 水滴光标及拖拽扩选、菜单弹窗零异常与全屏无回归，`logcat` 零崩溃）；其它厂商 ROM 的自由窗口实现仍建议关注。

## 2026-12-01 · 2.9.10 开启时间线关闭通道 B 静默写入、捕捉用户明确设定、菜单调整与原地 Diff 精修修复

版本 2.9.10/245；Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更。本次发布包含四项经验证修复并同步更新「设置 → 关于 → 本次更新 / 功能特性」：
- **关闭开启时间线时通道 B 自动静默写入**：普通对话开启时间线（`enableTimeline != false`）时跳过后台抽取通道 B 对 `conversation` 设定的静默写入，统一通过时间线与设定待确认审阅入库。
- **捕捉用户输入明确设定声明**：升级 `TimelineMemoryHelper`、`SessionSettingReconciler` 与 `AiRepository` 提示词与本地显式声明识别规则，准确捕捉如【注意：A应该叫B哥哥】等显式规则与称呼要求，在审阅卡片与冲突对照中呈现。
- **消息菜单排布调整**：`ChatMessageComponents` 将「原地精修 (Diff)」移至「从上下文中排除」下方。
- **双端原地精修 (Diff) 修复**：修复思考模型与受控改写下返回原文的问题并补齐零改动自动纠错重试与提示；修复中文单换行分段、`TextDiffHelper` 按句差分及「对比原文 Diff / 精修全文」双预览表现。

冻结验收 `20261201-165335-596`：脚本 / Gradle 退出 0，362.41 秒；100 套件 / 1,216 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，341.958 秒（5 分 42 秒）。`Echo-v2.9.10.apk` 46,015,715 字节，SHA-256 `9e5d662dbb1dccd2016b8fa2741a3a9a12ddddaa25c343ae0330b3be6193c14e`；`com.aiassistant`、2.9.10/245、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.9 一致；DEX 8,384,496 字节（+22,412 字节），唯一字符串 35,334 条（较 2.9.9 +102 / -49），50 条新增可读中文经人工逐条核验均为本版提示词、声明识别、原地精修提示、关于页文案与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（254 → 255 文件，253 → 254 APK），全部历史包保留。

发布核验：版本提交 `b883aa2` 与 annotated 标签 `v2.9.10`（对象 `e2f68ad`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,015,715 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.9 Release / 标签已撤，本机 `v2.9.9` 标签（`5170dfb`）与全部历史 APK 保留。

设备边界：未连接真机；真机覆盖升级安装、开启时间线禁用通道 B 静默写入、用户明确设定提取审阅及原地精修双预览表现待人工实机复验。

## 2026-11-30 · 2.9.9 「关于我」单会话开关与全仓细节优化开关化（全部默认关闭）

版本 2.9.9/244；Room 由 v39（25 个实体）显式升级至 **v40（25 个实体，`MIGRATION_39_40`，导出 `40.json`）**。本次发布围绕“任何细节优化功能均须提供独立开关、绝不强制开启”原则完成全仓开关补齐与默认关闭治理，并同步更新「设置 → 关于 → 本次更新 / 功能特性」：
- **「关于我」与自定义偏好双层开关**：为 `Conversation` 新增 `enablePersonalization`（默认 `0`/`false`，迁移与旧便携备份均默认关闭，分支与复制对话继承），在普通对话「对话设置 → 提示与记忆」提供单会话开关（角色扮演始终隔离）；在「设置 → 提示词与记忆」正式暴露全局总开关（`PersonalizationSettings.enabled`），停用后全部对话立即失效并无损保留已填内容。
- **全局提示词 / 内置基础规范 / 创作教学指引独立开关（默认关闭）**：新增 `globalSystemPromptEnabled`、`defaultAssistantBasePromptEnabled`、`globalRoleplayPromptEnabled`，关闭时绝不向普通对话或创作会话强制拼接任何内置或自定义兜底指令。
- **全仓细节优化开关补齐与默认关闭治理**：新增创作顶部状态条（`showStoryStudioHud`）及四类创作增强上下文注入开关（`enableChapterBeatInjection`、`enableForeshadowingInjection`、`enableCodexProgressionInjection`、`enableStyleDnaInjection`），在设置页（提示词与记忆 / 外观与界面）与创作面板对应分区联动露出；将 `macroEngineEnabled`、`regexEngineEnabled`、`enableSettingContinuityAnchor`、`enablePlotChunkRecall` 统一调整为默认关闭（`false`）；顺手修复 `ChatViewModel.applyCurrentModelOption` 切换模型时保留全部会话级高级字段。

冻结验收 `20261130-013929-892`：脚本 / Gradle 退出 0，302.36 秒；100 套件 / 1,210 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒（341.644 秒）。`Echo-v2.9.9.apk` 45,999,327 字节，SHA-256 `4c86e83f4fbe71477c39030ac89a1676ca4d829873de34a8012a24220dd47528`；`com.aiassistant`、2.9.9/244、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.8 一致；DEX 8,362,084 字节（+32,908 字节），字符串 35,281 条（唯一 35,275 条，较 2.9.8 +158 / -85），72 条新增可读中文经人工逐条核验均为本版开关文案、关于页更新说明与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（253 → 254 文件，252 → 253 APK），全部历史包保留。

发布核验：版本提交 `ac99718` 与 annotated 标签 `v2.9.9`（对象 `5170dfb`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.8 Release / 标签已撤，本机 `v2.9.8` 标签（`d5c89f5`）与全部历史 APK 保留。

设备边界：未连接真机；真机 v39→v40 覆盖升级安装、普通对话「对话设置 → 提示与记忆」单会话「关于我」开关交互、设置页与创作面板全量默认关闭开关及实际请求验证待人工实机复验。

## 2026-11-29 · 2.9.8 P0/P1/P2 对话与创作体系全面升级、双端可控 Diff 改写与创作 UI 排版重设计

版本 2.9.8/243；Room 由 v38（22 个实体）显式升级至 **v39（25 个实体，`MIGRATION_38_39`，导出 `39.json`）**。本次发布同步落地四大块核心升级并更新「设置 → 关于 → 本次更新 / 功能特性」：
- **P0 前缀缓存分层、同前缀滚动摘要压缩与静默可观测性**：思考/联网动态指令下沉至 Zone 3 `<runtime_turn_context>`；System Prompt 采用方案 A 稳定度排序且中途改动即时生效（无冻结快照、无打断弹窗）；单批同模型支持同前缀滚动摘要压缩（含自动回退），`LT` 长对话 24 轮以上按 4 轮阶梯滞后截断；持久化 `ApiUsageStat.cacheCreationTokens`，统计页新增「缓存写入」胶囊，上下文弹窗新增「最近一轮前缀缓存诊断」卡片。
- **P1 无损语气控制、高级采样、完整世界书、宏/双模式正则/手动 OOC 与记忆补齐**：三段式人格独立开关（默认关闭，永不覆盖原 `aboutUser`），普通对话语气工具开关默认关闭实现零迁移成本；非 Claude 温度上限解锁至 2.0 并新增折叠式高级采样参数抽屉（无 Assistant Prefill）；双端通用完整世界书引擎（次关键词 4 逻辑、正则/整词/概率、`Sticky/Cooldown/Delay` 防回滚、3 层级联递归、`@D` 深度插入、SillyTavern 无损导入导出与命中透视）；激活环境变量/会话宏、双模式正则（展示态 `<status>/<ooc>` 卡片折叠 / 发送态按深度清洗）与辅助模型手动 OOC 审校（不污染气泡）；补齐 SQLite FTS5/FTS4 分词索引、记忆召回/门控轨迹日志及 M3 多查询 RRF + 第 4 桶远古唤醒。
- **P2 双端可控原地 Diff 改写与长篇创作工作台**：普通对话与创作对话通用「原地精修 (Diff)」（整条或按连续自然段选区、自定义修改指令 + 快捷方向、红绿行内对照、多候选切换、追加微调重生与原地无损替换）；创作工作台新增章节大纲/场景节拍、伏笔台账、角色/世界书按章节演进档案（Codex）、样本文风 DNA 提取、可编辑中文 AI 腔黑名单与默认关闭提示胶囊、断点续扫逐章 Map-Reduce 拆书器及 Markdown / EPUB 3 整书导出。
- **创作对话 UI 与排版重设计**：新增顶部极简创作状态条（Studio HUD Strip），将统一创作弹窗重构为 5 分区（章节伏笔 / 角色设定 / 剧情时间线 / 文风与 OOC / 工具与导出），优化阅读区排版、导演便签快弹与底栏分组；同步登记于 `UI_THEME_DESIGN_SPEC.md`。

冻结验收 `20261129-213732-194`：脚本 / Gradle 退出 0，321.89 秒；100 套件 / 1,204 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 04 秒（364.048 秒）。`Echo-v2.9.8.apk` 45,999,327 字节，SHA-256 `34acd591098fa91759a4fe9a2200309fd8d55a69364fd0346dad2bafa520273d`；`com.aiassistant`、2.9.8/243、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 7 项变更：`AndroidManifest.xml`、2 项协程服务描述符、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.7 一致；DEX 8,329,176 字节（+512,648 字节），字符串 35,208 条（唯一 35,202 条，较 2.9.7 +3,594 / -2,075），599 条新增可读中文经人工逐条核验均为本版功能文案、提示词、关于页更新说明与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（252 → 253 文件，251 → 252 APK），全部历史包保留。

发布核验：版本提交 `cd34f4b` 与 annotated 标签 `v2.9.8`（对象 `d5c89f5`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致；远端旧 v2.9.7 Release / 标签已撤，本机 `v2.9.7` 标签（`44cec09`）与全部历史 APK 保留。

设备边界：未连接真机；真机 v38→v39 覆盖升级安装、创作工作台 HUD 与 5 分区排版、双端自定义指令 Diff 改写、`.md`/`.epub` 文件选择器导出及真实网关缓存写入/命中表现待人工实机复验。

## 2026-11-29 · 2.9.7 长对话记忆/时间线防混淆修复、M3/向量检索正向化、硬编码清理与设定/时间线检索工作台

版本 2.9.7/242；Room 保持 **v38（22 个实体）**不变。本次发布聚焦解决普通对话与创作/角色扮演长对话中的记忆回退与时间线混淆，同步落地四项核心升级：
- **长对话记忆冲突仲裁与时间线边界加固**：`PersonalizationManager` 拆分 `DEFAULT_STRUCTURED_MEMORY_ROLE_PROMPT` 避免旧纯文本指令干扰 JSON 仲裁；`SessionSettingReconciler` 扩展单轮会话设定增量冲突覆盖并在审阅面板展示「原设定 → 新设定」替换对照；`ChatContextAssemblyHelper` / `RoleplayRepository` / `TimelineMemoryHelper` / `AiRepository` 为早期节点与历史召回块加注相对时间差与「已发生 · 非今日待办 / 冲突以最新状态为准」边界。
- **M3 独立增量剧情分块与 M2 全对象低噪向量检索**：大窗口压缩采用 `<segment_time>/<segment_summary>/<rolling_summary>` 双段输出，每个 `ConversationSummaryChunk` 仅存储本批独立事件并自动暂停召回旧版累计快照分块（支持一键从头重建升级）；向量检索扩展覆盖全局记忆、会话设定、时间线与独立剧情块四类对象，修复时间线 SQL 列名（`eventContent`）映射，新增绝对相似度门槛（`>= 0.32`）与 Top-1 自适应带宽降噪；`LongTermMemoryEngine` 优化小语料 BM25 平滑与中文高频停用词过滤。
- **全仓硬编码审查与清理**：移除 `AiRepository.isHighPriorityDirective` 与 `LongTermMemoryEngine.inferCategory` 中对 `"老板"` 等普通称谓词的脆弱硬编码，弃用 `TimelineMemoryHelper.estimateTimeSpanJumpDays` 硬编码天数推断，保留结构化协议字段、预算红线与合法称呼声明正则。
- **长对话时间线与会话设定可读性及检索工作台**：新增 `MemoryTimelineBrowseHelper` 与 `MemoryTimelineBrowseComponents`，全面升级 `ChatMemorySection`、`ChatTimelineSection` 与 `TimelineReconcileDialog`，提供多词 AND 搜索、`#序号` 定位、命中高亮、分类/置顶/阶段筛选与直达、正倒序切换、长文折叠展开、全屏工作台与右侧滑块快跳。

冻结验收 `20261129-171738-320`：脚本 / Gradle 退出 0，395.339 秒；99 套件 / 1,185 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 33 秒。`Echo-v2.9.7.apk` 45,786,335 字节，SHA-256 `b7dd344075d187153570e087adee4db380b8bef920478b8d0fa70fe11f3d5313`；`com.aiassistant`、2.9.7/242、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 5 项变更：`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2` 与 186 张位图均与 2.9.6 一致；DEX 7,816,528 字节（+115,112 字节），字符串 33,689 条（唯一 33,683 条，较 2.9.6 +401 / -115），新增 176 条可读中文经人工逐条核验均为本版记忆/向量/分块/工作台文案与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（251 → 252 文件，250 → 251 APK），全部历史包保留。

发布核验：版本提交 `4c3c672` 与 annotated 标签 `v2.9.7`（对象 `44cec09`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,786,335 字节）均与本机一致；远端旧 v2.9.6 Release / 标签已撤，本机 `v2.9.6` 标签（`91af084`）与全部历史 APK 保留。

设备边界：未连接真机；真机覆盖升级安装、真实模型与 Embedding 网关召回效果、旧累计分块重建及数百条设定/时间线全屏工作台滚动手感待人工实机复验。

## 2026-11-27 · 2.9.6 长期记忆（M1/M2/M3）重构、设定近端防遗忘锚点与分批容错/超额压缩

版本 2.9.6/241；Room 由 v37（20 个实体）显式升级至 **v38（22 个实体，`MIGRATION_37_38`，导出 `38.json`）**。本次发布落地四大块能力：
- **M1 长期记忆全链路升级**：新增 `LongTermMemoryEngine`（中英 2/3-gram + BM25 + 实体权重 + 分类衰减 + ACT-R 访问热度 + 1-hop 关联图 + MMR 去重），修复 `AdvancedMemoryEngine` 中文分词缺陷与 `LIMIT 80` 截断；`memory_items` 扩展分类/重要度/置顶/冲突软归档演化链（旧 `global` 归一 `user`），新增本地门控过滤器、SmartAdd JSON（`ADD/MERGE/CONFLICT/SKIP`）仲裁、软归档一键恢复及 `auto`/`review` 写入模式切换；动态放大记忆预算至最高 8,000 tokens 并消除超预算崩溃。
- **M2 可选 Embedding 语义向量检索（默认关闭）**：新增 `SemanticEmbeddingEngine`、`AiApiService.createEmbeddings`、`RetrofitClient.getEmbeddingService` 与 `vector_embeddings` 表；支持独立配置 OpenAI 兼容 `/embeddings` 接口与模型、`embeddingSpaceId` 空间防混维、分批建索与 RRF ($k=60$) 融合；关闭或无嵌入模型时无缝退回 M1 全流程。
- **设定/时间线防遗忘近端锚点**：维持 Zone 1 静态系统前缀逐字节不变以保留 KV 前缀缓存命中，在 Zone 3 临近当前输入注入场景相关 `<active_continuity_anchor>` 强化设定与时间线遵守。
- **分批持久化断点续传、敏感内容三阶隔离、超额分段压缩与 M3 剧情分块记忆**：默认增量续压（另设从头重建），每批落盘 `conversation_summary_chunks` 并实时回调批次进度；角色扮演/故事模式启用中立客观档案体提示词与细粒度分批，遇安全拒答按「二分隔离 → 辅助模型接力 → 脱敏结构化本地连续性占位摘要」降级且不计入 Key 冷却；放开上下文超额分段压缩入口；积累 ≥4 段分块自动启用 HypaV3 四桶召回，对话管理面板支持星标置顶伏笔；便携备份支持 v38 字段/分块并向下兼容旧版 v37 备份。

冻结验收 `20261127-012816-661`：脚本 / Gradle 退出 0，510.29 秒；98 套件 / 1,177 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，302.558 秒（5 分 03 秒）。`Echo-v2.9.6.apk` 45,720,799 字节，SHA-256 `7f8452d6aa384d9408aa5bd833c7c962ae80816be234ebe6b9aae43b809d4c7c`；`com.aiassistant`、2.9.6/241、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（0 新增 / 0 删除 / 6 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `a497e8c43318f32928cb0edc461b6b65e929fb34038c54c7c24698ff78f4c0c2`，186 张位图与 2.9.5 全部一致；DEX 7,701,416 字节（+171,092 字节），字符串 33,403 条（唯一 33,397 条，较 2.9.5 +610 / -119），新增 236 条可读中文均为本版长期记忆/向量/分块/容错压缩文案与提示，隐私扫描新增命中 0。排他复制到本机发布目录（250 → 251 文件，249 → 250 APK），全部历史包保留。

发布核验：版本提交 `5adc5d3` 与 annotated 标签 `v2.9.6`（对象 `91af084`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,720,799 字节）均与本机一致；远端旧 v2.9.5 Release / 标签已撤，本机 `v2.9.5` 标签（`84bb523`）与全部历史 APK 保留。

设备边界：未连接真机；v37→v38 真机覆盖升级、真实 Embedding 网关建索与检索、长篇角色扮演设定遵循度及敏感/超额分段压缩体验待人工实机复验。

## 2026-11-26 · 2.9.5 提示词前缀缓存改造、4 项隔离/配置修复及 10 项交互与视觉优化

版本 2.9.5/240；Room v37 / 20 个实体不变。本次发布汇总三大块内容：
- **提示词前缀缓存改造**：新增 `PromptCacheHelper` 与协议字段（`AnthropicCacheControl`、`AnthropicRequest.system: Any?`、`AnthropicContent.cache_control`、`ChatCompletionRequest.prompt_cache_key / cache_control / session_id`、`PreparedDirectionContext.dynamicTurnContext`）；Anthropic 落地三断点（方向规划四断点）滑动缓存并支持 5m/1h TTL，OpenAI/OpenRouter 按 Host/Vendor 安全白名单附带会话粘性路由键与 `X-Session-ID`；重构三区前缀稳定性（Zone 1 静态前缀确定性排序，Zone 3 动态关键词世界书/跨会话记忆/单轮 `replyDirection` 后置至当前轮尾注）与预算溢出 80% 阶梯滞后截断；新增内存级 `PromptCacheSnapshot` 诊断及设置页总开关/TTL 控件。
- **4 项关联隔离与配置修复**：`RoleplayViewModel` 补写 `roleplay`/`story` 标签、`RoleplayRepository`/`ChatViewModel` 消除会话记忆双重注入、`AiRepository` 透传 `isRoleplay` 至 `EchoToolHub`、`SettingsApiConfigDialog` 保存既有配置保留未编辑高级参数。
- **10 项交互与视觉优化**：对话页全内容搜索（含思考）与右侧列表空白修复、API 配置悬浮默认选择器/顶部添加/去星星/读取模型前置折叠、首页返回先退搜索/多选、内置 4 款开源中文字体（默认跟随系统）与缩微阅读实时预览卡、14 款内置纯色背景重调。

冻结验收 `20261126-225459-447`：脚本 / Gradle 退出 0，582.7 秒；97 套件 / 1,161 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，472.517 秒（7 分 52 秒）。`Echo-v2.9.5.apk` 45,655,059 字节，SHA-256 `a5aacfeeaedd6ab064b8baf7eae0ed6431496545efa4cd8f11e3ffba27609dc2`；`com.aiassistant`、2.9.5/240、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：454 条目（较 2.9.4 新增 4 个内置开源字体 `res/{Dy,Qk,dX,ex}.ttf`，0 删除，6 项变更，解压 CRC 全通过）；`resources.arsc` SHA-256 `bc0069723665f44398ac53c85ef7d23ecbe71f5e9198e2d48a101dd040b303a6`，186 张位图与 2.9.4 全部一致；DEX 7,530,324 字节，字符串 32,912 条（唯一 32,906 条，较 2.9.4 +210 / -84），新增 37 条可读中文均为本版缓存/搜索/预览文案与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（249 → 250 文件，248 → 249 APK），全部历史包保留。

发布核验：版本提交 `39d6869` 与 annotated 标签 `v2.9.5`（对象 `84bb523`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,655,059 字节）均与本机一致；远端旧 v2.9.4 Release / 标签已撤，本机 `v2.9.4` 标签（`a6e5ffa`）与全部历史 APK 保留。

设备边界：未连接真机；真实上游网关（Anthropic/OpenAI/OpenRouter/DeepSeek）的缓存命中率与 TTL 切换表现、5 款开源中文字体真机渲染、14 款纯色背景观感及浮层/搜索/返回手势待人工实机复验。

## 2026-11-26 · 2.9.4 创作阅读页与字体扩展、UI/主题规范建档及 API 配置界面/拖拽优化

版本 2.9.4/239；Room v37 / 20 个实体不变。本次发布包含三项功能与体验更新：
- **创作阅读页与正文字体扩展**：`EchoStoryReadingStyle` 扩充至 6 项（沉浸叙事、纯净直排、双栏对照、书页典籍、紧凑速览、剧本分镜），`EchoStoryFont` 扩充至 8 项（内置思源、现代无衬线、打字机等宽、跟随系统、经典宋体、精印书宋、轻盈细黑、随笔手写），统一经 `StoryReadingComponents` / `MarkdownText` / `ChatScreen` / `ChatMessageComponents` 控制段间距、缩进、对齐与用户消息样式，设置页新增实时预览卡。
- **UI 与主题设计规范建档**：新增 `UI_THEME_DESIGN_SPEC.md`，完整记录全 15 套主题架构、令牌、13 组 WCAG AA ≥ 4.5:1 双模式对比度检查、共享组件与拖拽规范及后续自动同步更新规则。
- **API 配置界面与 Key 拖拽修复**：管理卡片去除 `OPENAI` 字样；顶部「新对话默认 API」改为默认收起的下拉列表选择器，选择未启用项时弹窗二次确认「设为默认并启用」；编辑页顶部新增「连接 / 密钥 / 模型 / 其他」四分区快跳与滚动高亮联动，底部「其他」收纳头像与多 Key 轮询，默认/已配置模型前置，Key 去除 `(停用)`、移位箭头改左右横排；修复 `SmoothReorderState` 仅单卡抬升、不等高槽位计算、松手让位回弹与手柄缩放补偿，排队消息补充稳定 `key(msg.id)`。

冻结验收 `20261126-164421-224`：脚本 / Gradle 退出 0，1981.789 秒；96 套件 / 1,147 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，1989.602 秒。`Echo-v2.9.4.apk` 25,705,611 字节，SHA-256 `1ffa00342690f95e49b726d5883c75b5e8a0ee1b2a49c98ef81ee760c81657a8`；`com.aiassistant`、2.9.4/239、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目且条目名集合与 2.9.3 一致，解压校验通过；仅 5 项变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 哈希一致（`d78af33ccd39de600f7eaf69ce830f27c2de8e84189af3682c2e4d46a7325a7e`），181 张位图全部一致；DEX 7,491,580 字节，字符串 32,786 条（唯一 32,780 条，较 2.9.3 +150 / -68），新增可读中文 51 条均为本版阅读排版/字体文案、API 配置界面提示与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（248 → 249 文件，247 → 248 APK），全部历史包保留。

发布核验：版本提交 `6a3d061` 与 annotated 标签 `v2.9.4`（对象 `a6e5ffa`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（25,705,611 字节）均与本机一致；远端旧 v2.9.3 Release / 标签已撤，本机 `v2.9.3` 标签（`da3cde1`）与全部历史 APK 保留。

设备边界：未连接真机；新增创作阅读页排版与 8 种字体实际渲染、API 配置列表展开/停用确认弹窗、编辑页四分区快跳与 Key 拖拽排序手感，待人工实机复验。

## 2026-11-25 · 2.9.3 全量 15 套主题细节工艺升级与全局 UI 形态一致性

版本 2.9.3/238；Room v37 / 20 个实体不变。本次发布汇总昨日晴空/索引优化、全量 15 套主题结构化细节改造与全局 UI 形态一致性完善：
- **15 套主题全面风格化**：每套非默认主题均具备互异的 `(frameOrnament, headerStyle)` 组合与各自材质底纹、边框装饰、版头字标、分隔线、Markdown 标题装饰与时钟元数据形式；「经典」补齐用户气泡微光高光与渐隐分隔线；「放映室」浅色独立改造为银盐胶片印样灰 + 影院绒红 + 琥珀金（匹配冷银盐颗粒），彻底区分于「晨刊」暖新闻纸；全 15 套双模式文本对比度 ≥ 4.5:1。
- **全局 UI 形态与细节一致性**：新增分档形状令牌与按真实轮廓绘制的 `echoThemeHardShadow`，统一顶栏、顶部横幅、待确认审阅/压缩卡片、开关滑块、Markdown 块、首页操作/指标卡、设置/历史/统计页、消息气泡/附件与底部导航分隔线；输入框右上角拖动手柄随外框几何自适应切换圆弧、圆角折线、直角或切角折线，输入/IME/焦点与手势逻辑零改动；外观列表色块同步微缩展示主题几何特征。

冻结验收 `20261125-163209-030`：脚本 / Gradle 退出 0，639.65 秒；96 套件 / 1,139 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，270.427 秒（4 分 30 秒）。`Echo-v2.9.3.apk` 25,689,227 字节，SHA-256 `6f8ca93b3229259d06ab9918d6ee4a1b7e88a3d2a01b79735e197b61bb248e3c`；`com.aiassistant`、2.9.3/238、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目且条目名集合与 2.9.2 一致，解压校验通过；`resources.arsc` 哈希一致（`d78af33ccd39de600f7eaf69ce830f27c2de8e84189af3682c2e4d46a7325a7e`），186 张位图全部一致；DEX 7,472,496 字节，字符串 32,698 条（+189 / -51），新增可读中文 18 条均为本版外观文案、刊头与版本号，隐私扫描新增命中 0。排他复制到本机发布目录（247 → 248 文件，246 → 247 APK），全部历史包保留。

发布核验：版本提交 `f954ff5` 与 annotated 标签 `v2.9.3`（对象 `da3cde1`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（25,689,227 字节）均与本机一致；远端旧 v2.9.2 Release / 标签已撤，本机 v2.9.2 标签已按 `47b081d` 重新创建、全部历史 APK 保留。

设备边界：未连接真机；全 15 套主题真机浅深视觉、各页面形态一致性与输入框拖动手柄联动表现，待人工实机复验。

## 2026-11-24 · 晴空 / 索引主题细节优化（未发版）

- **晴空**：新增轻薄颗粒、三组页面气流曲线、地平线细线与光点、24 / 16 / 28dp 宽圆角、独立用户气泡形状及较轻 / 舒展的无衬线排版；Markdown 普通段落增加留白。
- **索引**：新增横向卡纸纹、页缘目录签、卡片挂签与编码细线、6 / 4 / 8dp 小圆角与清晰描边、独立用户气泡形状；衬线标题、等宽标签与紧凑正文形成目录卡层级，Markdown 普通段落两端对齐并压缩段距。
- 两套主题保留原有浅深色板、偏好键与全部交互；共享卡片、弹窗、菜单、气泡和 Markdown 继续消费统一主题令牌。版本 2.9.2/237、Room v37 / 20 个实体不变，未构建 APK。

定向测试首轮 90 项中 `SkyMist` 因透明色阶不足失败，增强颗粒层次后复跑 90 项通过。冻结验收 `20261124-215442-195`：脚本 / Gradle 退出 0，522.44 秒；96 套件 / 1,135 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。

设备边界：未连接真机；需在首页、对话、设置、弹窗与长 Markdown 回复中人工检查两套主题浅深模式的纹理强弱、曲线 / 挂签密度、字体可读性、用户气泡及大字号布局，不能把自动测试视为视觉验收。

## 2026-11-24 · 2.9.2 时间线 / 设定独立勾选与晨刊 / 放映室两套新主题

版本 2.9.2/237；Room v37 / 20 个实体不变。本次按用户要求将既有时间线 / 记忆提取改动与新主题一并出包：
- **时间线 / 设定**：原依据变更二次确认后强行应用（存在覆盖、删除 / 重建则新增）；设定严格校验隔离；单轮审阅与全量 / 断点工作台支持推进时空、时间线事件、提取设定各自独立勾选、局部全选 / 全不选与动态禁用，旧草稿默认选中兼容。
- **两套细节主题**：「晨刊」使用新闻纸纤维、印刷对准标、裁切角标、宋体正文 / 等宽小字、1.6em 首行缩进与 2dp 直角纸片；「放映室」使用胶片颗粒、扫描线与片边刻度、齿孔描边、场记板斜纹用户气泡、等宽时间码与 8dp 硬质面板。两套均含浅深双模式，全部文本对比度 ≥ 4.5:1，外观预设共 15 套。
- **共享组件**：`EchoThemeStyle` 新增 `NewsRegister` / `FilmScanline` 页面纹样与 `CropMarks` / `ReelPerforation` 边框工艺；`EchoPaperMaterial` 新增 `Newsprint` / `ProjectorGrain`；`EchoGlassCard`、`EchoHaze`、用户气泡与 Markdown 正文统一消费主题令牌。

冻结验收 `20261124-011632-331`：脚本 / Gradle 退出 0，394.532 秒；96 套件 / 1,134 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 34 秒（274 秒）。`Echo-v2.9.2.apk` 25,672,843 字节，SHA-256 `dabfd21816956c6c13a17cdfdbaaebd05d2904b9cc450635a7abdd136e6590dd`；`com.aiassistant`、2.9.2/237、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目且条目名集合与 2.9.1 一致，解压校验通过；`resources.arsc` 哈希一致，186 张位图全部一致；DEX 7,413,312 字节，字符串 32,566 条（+82 / -22），新增可读中文均为本版主题、时间线与设定勾选提示，隐私扫描新增命中 0。排他复制到本机发布目录（246 → 247 文件，245 → 246 APK），全部历史包保留。

发布核验：版本提交 `47b081d` 与 annotated 标签 `v2.9.2`（对象 `85e40a5`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（25,672,843 字节）均与本机一致；远端旧 v2.9.1 Release / 标签已撤，本机 v2.9.1 标签已按 `8869488` 重新创建、全部历史 APK 保留。

设备边界：未连接真机；晨刊 / 放映室在真机浅深模式下的材质、字体与气泡观感，以及时间线二次确认弹窗、两处审阅面板的勾选交互，待人工实机复验。

## 2026-11-23 · 时间线依据变更二次提醒与独立勾选机制（未发版）

源码版本保持 `2.9.1/236`，Room v37 / 20 个实体不变（未构建 APK / 未提交发版）：
- **时间线依据变更二次确认（1.A）与设定严格校验隔离（2.A）**：`AiRepository` 拆分 `previousEventTimeTag` 并在冲突时抛出 `TimelineBasisChangedException`，经 `ChatViewModel.pendingTimelineBasisConflict` 弹出 `TimelineBasisChangedConfirmDialog` 对照展示库内当前节点与待覆盖/新增内容；点击「仍要应用」后按 `forceApplyChangedTimeline = true` 覆盖原节点或新增插入；设定校验链（`processSavedMessageMemory` / `saveConfirmedMemory` / `applyConfirmedSessionSettings` / `EditableSettingProposalDialog`）保持原样不受影响。
- **时间线与时空独立勾选**：`PendingTimelineReview` 为推进时空（`applyStoryTime`）与时间线事件（`applyNewEvent`）提供独立勾选卡片（全不选禁用应用）；`TimelineReconcileDialog` 与 `TimelineEventItem`（含 `TimelineDraftManager` 旧草稿默认勾选反序列化）提供“当前故事停留在”与“时间轴发展脉络”逐条复选框及局部全选/全不选，`ChatViewModel.applyReconciledTimeline` 按勾选分流保存且全不选事件不清空库内节点。

冻结验收 `20261123-173922-054`：脚本 / Gradle 退出 0，273.787 秒；96 套件 / 1,133 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0；`app/src` 差异隐私扫描命中 0。设备边界：未连接真机，未验证实机 UI 触摸与二次确认弹窗手感，待人工实机复验。

## 2026-11-22 · 2.9.1 120s 慢响应修复、审阅排版与顶部应用提示及青瓷/蓝图/漆匣主题

版本 2.9.1/236；Room v37 / 20 个实体不变。本次发版汇总 `b531e30` 已合入 `main` 的三项改动：
- 120s 慢响应提示误显“连接重试中”修复：`GenerationUiStateRules` 识别慢响应前缀保持 `Connecting` 态，`connectTimerKey` 避免第 120 秒重置等待计时器，`slowTimeoutJob` 在首字/思考到达或真实重试状态更新时自动取消。
- 待确认窗口内部排版与页面上方提示：外框位置及 440dp 上限不变，重构内部推进时空条、时间线事件卡片与提取设定单卡聚合元数据；全部四条时间线/设定应用路径的成功与失败提示统一迁至聊天页顶部横幅（未关闭模态弹窗内同步在顶部展示失败条）。
- 三套细节工艺主题（青瓷 / 蓝图 / 漆匣）：完整接入浅深双模式高对比配色（≥ 4.5:1）、独立材质底纹、边框工艺（瓷釉双唇边 / 制图四角 L 标 / 漆匣内缩描金双框与金点）、用户气泡边饰与各自排版体系。

冻结验收 `20261122-223752-258`：脚本 / Gradle 退出 0，774.462 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 22 秒（323.076 秒）。`Echo-v2.9.1.apk` 25,656,459 字节，SHA-256 `be4c300dcd1839ddeae2a90a37bd162d45a67b675b741344fc42043585dc566b`；`com.aiassistant`、2.9.1/236、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目，CRC 全部通过；条目名集合与 2.8.49 完全一致，5 项内容变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 字符串 32,500 条（较 2.8.49 新增 74 / 移除 25），新增可读中文 17 条均为本版功能与主题提示，隐私扫描新增命中 0。排他复制到本机发布目录（245 → 246 文件，244 → 245 APK），全部历史包保留。

发布核验：版本提交 `8869488` 与 annotated 标签 `v2.9.1`（对象 `c2d5f63`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（25,656,459 字节）均与本机一致，正文与 `release-notes/latest.md` 一致；远端旧 v2.8.49 Release / 标签已撤，本机 `v2.8.49` 标签与全部历史 APK 保留。

设备边界：本轮未连接真机，未验证安装、启动及界面交互；需人工实机复验：① 自定义 300s 超时等待超过 120s 时的胶囊文案与连续递增计时；② 提取后待确认审阅卡片排版及页面上方成功/失败横幅；③ 青瓷、蓝图、漆匣在真机浅深模式下的材质纹路与字体观感。

## 2026-11-22 · 120s 慢响应误显重试修复、审阅排版与顶部提示及三套新主题（未发版）

三项改动（源码版本仍为 2.8.49/235，Room v37 / 20 个实体不变）：
- **120s 慢响应误显“连接重试中”修复**：`GenerationUiStateRules` 识别 `SLOW_RESPONSE_NOTICE_PREFIX` 使其保持 `Connecting` 态，`connectTimerKey` 阻止计时器在第 120 秒归零重算；`ChatViewModel.slowTimeoutJob` 在首字/思考到达或真实重试状态到来时立即取消并清理。
- **提取审阅窗口内部排版 + 顶部应用提示**：保持 `ChatReviewInputLayout` / `PendingReviewCard` 外框位置、440dp 上限与操作栏不变，将内部重构为推进时空徽章条、时间线事件卡片（操作/时间/分类胶囊 + 原记录对照）、提取设定分节计数与单卡聚合元数据；所有时间线/设定应用成功与失败提示统一通过页面上方 `TransientChatBanner` 展示，未关闭模态弹窗内同步在顶部展示失败条。
- **三套工艺主题（青瓷 / 蓝图 / 漆匣）**：新增 `CELADON`、`BLUEPRINT`、`LACQUER` 三个预设及浅深双模式配色（全部 WCAG AA ≥ 4.5:1），实装瓷釉冰裂纹与双唇边、制图坐标网/准星/左缘标尺与四角 L 标、大漆横刷纹与描金内双框/印章气泡条及各自排版体系。

冻结验收 `20261122-221737-118`：脚本 / Gradle 退出 0，598.201 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。未构建 APK、未发版；未连接真机，三项改动的实机交互与视觉待人工验收。

## 2026-11-21 · 2.8.49 时间线/设定提取自动重试、重新提取按键与 API 拖拽跳变修复

版本 2.8.49/235；Room v37 / 20 个实体不变。本次发版汇总 `v2.8.48` 之后已合入 `main` 的两笔改动：
- `c057257`（API 配置拖拽中选中项跳变修复）：`SmoothReorderState` 改为拖拽期间仅视觉位移与平滑让位、松手才执行一次 move；全程按稳定 key 识别身份，目标位置计入条目中心与列表间距（API 配置 8dp、Key / 模型 6dp、排队消息 8dp），新增拖拽代次与动画 Job 清理，API 配置页拖拽期间忽略数据库回流，同步覆盖四处手柄。
- `ea4e71d`（时间线与设定总结自动重试及重新提取图标按键）：`TimelineMemoryHelper` 新增严格解析与失败诊断并修复 `JsonNull` 误判，合法无新内容不重试；`AiRepository`（增量提取、事件精简、全量/分段梳理）与 `RoleplaySmartAnalyzer`（故事设定融入分析）统一接入最多 3 次尝试（1 次首试 + 2 次带纠错指引自动重试），不重试取消与硬性客户端错误、不叠加 `RetryPolicy`；`ChatPendingReviewPanels`（含全屏模式）、`TimelineReconcileDialog`、`EditableSettingProposalDialog` 在提取成功与多次重试仍失败时均提供 `Icons.Default.Refresh`（`重新提取`）图标按键一键重读源上下文。

冻结验收 `20261121-181145-031`：脚本 / Gradle 退出 0，754.762 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 24 秒（324.811 秒）。`Echo-v2.8.49.apk` 25,640,079 字节，SHA-256 `a4fac731f28ba50bdc859febe6f94aa2bb4f10d40931f642ca9621de501bbd53`；`com.aiassistant`、2.8.49/235、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目，CRC 全部通过；条目名集合与 2.8.48 完全一致，5 项内容变化（`AndroidManifest.xml`、`META-INF/version-control-info.textproto`、`assets/dexopt/baseline.prof`、`assets/dexopt/baseline.profm`、`classes.dex`）；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 字符串 32,451 条（较 2.8.48 新增 191 / 移除 71），新增可读中文均为本版重试纠错与重新提取提示，隐私扫描新增命中 0。排他复制到本机发布目录（244 → 245 文件，243 → 244 APK），全部历史包保留。

发布核验：版本提交 `0541453` 与 annotated 标签 `v2.8.49`（对象 `4808685`）已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（25,640,079 字节）均与本机一致，正文与 `release-notes/latest.md` 一致；远端旧 v2.8.48 Release / 标签已撤，本机 `v2.8.48` 标签与全部历史 APK 保留。

设备边界：本轮未连接真机，未验证安装、启动及界面交互；需人工实机复验：① 真实模型返回残缺/非 JSON 时时间线与故事设定自动重试并在成功或多次失败后均可点击刷新图标重读（含待确认卡片、全屏预览、时间轴工作台、故事设定弹窗）；② API 配置、API Key、模型列表与排队消息四处拖动手柄的连续拖动、跨项排序与松手归位。

## 2026-11-21 · 时间线与设定总结自动重试及弹窗重新提取按键（未发版）

用户提出两项需求：时间线和设定总结经常无法返回有效格式，希望在单纯提取失败或返回内容错误时自动重试（允许本轮确实没有新设定或时间线，不误重试）；在提取到设定与时间线、或多次重试依然提取失败时，弹出窗口需要提供重新提取图标按键，点击后重新读取。

根因与证据：
- 单轮增量提取原先仅在“无 `{...}` 且非无变化文案”时重试一次；遇到损坏 JSON、错误 schema、空响应/仅推理、截断或 5xx 失败均直接报错，且可选字段为 `JsonNull` 时 `.asString` 抛出异常被判格式无效。
- 全量/分段梳理（`analyzeTimelineChunk`）、事件精简（`condenseAutoTimelineEvent`）与故事设定融入分析（`RoleplaySmartAnalyzer.analyzeStoryInputForProposal`）均无自动重试。
- 待确认面板（`ChatPendingReviewPanels`）、全量时间轴工作台（`TimelineReconcileDialog`）和故事设定弹窗（`EditableSettingProposalDialog`）均无重新提取图标按键，且模型结果未保存原文上下文供重读。

实现：
- `TimelineMemoryHelper` 新增 `IncrementalTimelineParseResult` / `VerifiedTimelineParseResult` 严格解析与失败诊断，合法无变化（`NO_UPDATE`、无变化表述、合法空 JSON/空数组）直接通过不重试；格式错误、安全拒绝、残缺 JSON、漏覆盖 `sourceCoverage` 等返回具体原因供纠错重试。
- `AiRepository` 与 `RoleplaySmartAnalyzer` 统一接入最多 3 次尝试（1 次首试 + 2 次自动重试）及错误分级过滤（不重试取消、本地 HTTP 拒绝与 400/401/403/404/413/422，且不与底层 `RetryPolicy` 叠加放大）；分段梳理重试时同步更新进度提示。
- `ChatGenerationManager` 新增原子消费与置顶入队；`ChatViewModel` 新增 `reExtractTimelineProposal`、`reExtractTimelineReconciliation`、`reExtractProposedSetting`；三类弹窗（含 `PendingReviewCard` 全屏模式）统一提供 `Icons.Default.Refresh`（`重新提取`）图标按键，成功与失败状态均可见可点。

冻结验收 `20261121-173142-663`：脚本 / Gradle 退出 0，677.641 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。

未构建 APK、未发版，版本仍为 2.8.48/234。设备边界：本轮未连接真机，真实模型返回格式异常时的自动重试体验与三处弹窗的重新提取图标视觉及点击重读需人工实机复验。

## 2026-11-21 · API 配置拖拽中选中项跳变修复（未发版）

用户反馈 2.8.48 发布后，API 配置页按住六点手柄拖动时，选中项仍会突然变成另一个。

根因与证据：
- 2.8.48 只修正了“按下时读取首次组合的旧下标”，拖拽中仍会在越过阈值时立即交换 `localConfigs` 并写入排序。
- 实时交换同时改变 LazyColumn 中条目的布局槽位和六点手柄的布局原点；手势协程用局部坐标累计位移，重排后的下一次指针事件会带入约一个槽位的坐标跳变。
- 位移补偿只减卡片高度、未计入 8dp 列表间距，跨槽后会继续越阈，形成连续交换或回弹。
- 拖拽状态以 index 为主，列表重排后 `draggingIndex` 可能指向另一条配置。

修复：`SmoothReorderState` 改为“拖拽期间只做视觉位移、不修改列表；松手才 move 一次”。手势中只累计位移并计算目标下标，其他条目通过 `graphicsLayer` 让位；松手后执行 remove + insert，并用途经槽位高度与间距补偿视觉位置。身份判断全部使用稳定 key；手柄按下时按 key 锚定，列表变化不会换人。目标判定改为中心越过相邻条目中心，并计入各列表实际间距（API 配置 8dp、Key / 模型 6dp、队列 8dp）。新增拖拽代次与 Job 管理，新拖拽取消旧归位协程。API 配置页拖拽期间忽略数据库回流，避免列表在手势中重排。

冻结验收 `20261121-053516-619`：脚本 / Gradle 退出 0，712.674 秒；96 套件 / 1,113 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。

未构建 APK、未发版，版本仍为 2.8.48/234。设备边界：本轮未连接真机，四处拖拽手柄（API 配置、API Key、模型列表、排队消息）需人工复验连续上下拖动、跨多项拖动、松手归位与快速再次拖动。

## 2026-11-20 · 2.8.48 拖拽排序错选与可自定义连接超时

版本 2.8.48/234；Room v37 / 20 个实体不变。用户要求：API 配置页按住左上角六点手柄移动配置时，实际选中的条目必须与按住的一致；模型连接超时时间可自定义，不再固定 120 秒。

排序错选根因：`Modifier.reorderDragHandle` 的手势协程只以 `SmoothReorderState` 为键启动一次，列表重排后的重组不会重启协程；按下时读取的仍是首次组合捕获的 `index`。重排使条目组合下标变化后，按住新位置的卡片会命中旧下标，高亮与拖动落到别的配置。修复：手柄改用 `rememberUpdatedState` 读取最新下标、keys、列表长度与移动回调；按下时先用条目稳定 key（配置 id、Key 条目 id、模型名、排队消息 id）在最新 keys 中反查当前下标，找不到才回退组合下标，越界不启动手势。新增 `resolveReorderStartIndex` 纯函数与回归，覆盖重排定位、缺失 key、越界与空列表。

连接超时：`PersonalizationManager` 新增 `getConnectionTimeoutSeconds / setConnectionTimeoutSeconds`，默认 120 秒、范围 30–600 秒，读写均夹紧并持久化到 SharedPreferences。设置页“模型失败与重试”新增“模型连接超时”输入框，合法值即时保存。`AiRepository` 每次请求读取该值创建 `FirstTokenDeadline`（首个正文或思考内容等待上限）；新增 `RetrofitClient.streamClientWithReadTimeout`，以基础流式客户端派生仅调整读取超时的实例（共享连接池、拦截器与心跳），让等待响应头的时间与用户配置一致。构造参数 `firstTokenTimeoutMillis` 保留为测试注入，为空时走用户配置。

冻结验收 `20261120-181514-535`：脚本 / Gradle 退出 0，519.415 秒；96 套件 / 1,110 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 15 秒。`Echo-v2.8.48.apk` 25,623,695 字节，SHA-256 `c232e1b456facc3878ce8b8925ed479acc50a48f75cecf415ce8aa8f254fbfc1`；`com.aiassistant`、2.8.48/234、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner 验证通过（v2），证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：450 条目，CRC 全部通过；条目名集合与 2.8.47 完全一致，5 项内容变化（清单、版本控制信息、两个 baseline profile、`classes.dex`）；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 隐私扫描无本机路径、用户名、手机号或真实密钥命中（`sk-...` 为既有占位提示）。发布目录新增 `Echo-v2.8.48.apk`，历史包保留。

发布核验：版本提交 `29cdff2` 与 annotated 标签 `v2.8.48` 已推送，远端 main 与 peeled 标签一致；Release 为 Latest，唯一附件平台 digest、独立下载 SHA256 与大小均与本机一致；远端旧 v2.8.47 Release / 标签已撤，本机历史标签与全部历史 APK 保留。

设备边界：本轮未连接真机，拖拽排序与超时设置均未做实机验收；需人工复验 API 配置、API Key、模型列表与排队消息的拖动手柄在多次重排后仍作用于按住的条目，以及 30 / 120 / 600 秒超时下首个内容到达前后的表现。

## 2026-11-19 · 2.8.47 输入法与光标联合修复（已发布）

本次修复处理输入法已弹出时点击输入框出现闪烁，以及全屏竖线光标和水滴手柄消失的问题。输入框保持稳定的装饰器结构，使用匹配的 Compose 1.7.8 文本输入组件，并协调点击期间的键盘显示请求；键盘报告不可见时保留恢复路径。录屏对照发现选词时键盘内容曾短暂空白，但尚不足以确定具体根因。

用户对已安装的 2.8.46/232 对照包确认：普通与分离键盘布局中，输入并点击文字后未发现闪烁，竖线光标和蓝色水滴手柄均可见；应用悬浮窗模式也已检查且表现正常。上述布局与悬浮窗反馈针对 2.8.46。

部分悬浮键盘场景下窗口报告的输入法可见性可能与实际不一致，因而当前逻辑仍可能再次请求显示；不能据此保证其他设备或输入法均无重复请求或闪烁。

2.8.47 正式冻结验收退出 0，耗时 473.563 秒；96 套件 / 1,108 项测试全部执行，失败 / 错误 / 跳过均为 0，Lint 0 Error / 114 Warning。Release 构建退出 0，耗时 4 分 58 秒；备份并校验后覆盖安装成功、启动通过，新对话自动首次弹出和收起后恢复通过；用户对 2.8.47 实际输入并多次点击后确认未发现闪烁，竖线光标和蓝色手柄均可见。

`Echo-v2.8.47.apk` 为 25,623,695 字节，SHA-256 `66fa9854ada33ea45de74d24b0830e0a2ef92c6456c63c9ca68877cebc48f907`；签名与上版一致，Android Debug 非正式生产签名。APK 450 条目 CRC 全部通过；与 2.8.46 相比仅清单、baseline profile 和 DEX 变化，资源表及 186 张图片一致。

发布核验：版本提交 `c60edb14e3caea4af8a9bf513ccae9835ab8e5ab` 与 annotated 标签 `v2.8.47`（对象 `d1000300be66402d725b595ba208d56e9c8e814a`）已推送并核验；Release 为 Latest，唯一 APK 附件的平台摘要与独立下载摘要一致。远端旧 2.8.42 Release 和标签已撤，本机旧标签已按原对象恢复。

## 2026-11-19 · 2.8.42 修复键盘已弹出时点击输入框导致闪烁

版本 2.8.42/228；Room v37 / 20 个实体不变。用户反馈 2.8.41 之后，键盘已弹出时点击输入框会让输入法收起再弹、页面闪烁，同时要求保留“收起后点击可重新弹出”。

根因与证据：

- 2.8.41 的恢复路径是 `shouldRevealImeOnTap(focused, isImeVisibleNow(...))` → `clearFocus(force = true)` → 下一帧 `requestFocus()`。
- `isImeVisibleNow` 读窗口 Insets 的 `isVisible(Type.ime())`。真机确认：悬浮键盘（分离键盘）弹出时，悬浮窗与输入框位置完全不变（窗口收不到 IME Insets），该判断恒为 false。
- 因此每次点击都命中“已聚焦 + 不可见”，清焦点后键盘收起、下一帧重建又弹回，页面随之跳动。

修复：恢复键盘改为幂等动作——`view.requestFocus()`（已是焦点时为无操作）后调用 `InputMethodManager.showSoftInput(view, 0)`，绝不清除焦点；下一帧若仍判定不可见再补一次。键盘已弹出时该调用无副作用。真机确认返回键收起后 `showSoftInput` 可恢复（`mInputShown` false → true），不再需要清焦重建。

冻结验收 `20261119-111042-293`：脚本 / Gradle 退出 0，669.37 秒；94 套件 / 1,102 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease` 退出 0，5 分 12 秒。`Echo-v2.8.42.apk` 25,521,941 字节，SHA256 `3aef7a714b123887796b787bf6b6608192ba157a5cf8dee20c9ad7ee8442eff9`；`com.aiassistant`、2.8.42/228、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 条目，条目名集合与 2.8.41 完全一致；5 项内容变化为清单、版本控制信息、两个 baseline profile、`classes.dex`；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 隐私扫描（本机路径 / 手机号 / `sk-` 密钥）0 命中。发布目录新增 `Echo-v2.8.42.apk`，历史包保留。

设备走查（平板设备，USB 调试，release 包）：

- 全屏（横屏）：键盘已弹出时连续点击输入框，`mInputShown` 全程 true，键盘不收起、页面不跳动；返回键收起后点击立即恢复。
- 悬浮窗 + 悬浮键盘（窗口收不到 IME Insets 的场景）：键盘已弹出时点击，输入框区域与整窗像素哈希在点击前后完全一致（无焦点丢失、无光标消失）；返回键收起后点击恢复，随后继续输入正常。
- 长按选词仍为系统手柄，键盘不会被误弹。

剩余风险：设置页 / 首页搜索等单行输入框未接入补弹逻辑；悬浮窗下无光标小把手；未逐一枚举第三方输入法（讯飞）下的表现。

发布：版本提交 `012d8aceb4bfe359e22d71c0525672ccd047eb07` 与 annotated 标签 `v2.8.42`（对象 `28ae09d2d2ad98a5528b1337be270d884966a097`）已推送，远端 main / peeled 标签核验一致；Release 发布时为 Latest，唯一附件 `Echo-v2.8.42.apk` 的平台 digest 与独立下载 SHA256 / 大小均与本机一致；已按仅保留最新版策略撤下远端 v2.8.41 Release 与标签，本机历史标签（含用原对象恢复的 v2.8.41）与历史 APK 保留。

## 2026-11-19 · 2.8.41 输入法收起后点击输入框无法再弹出修复

版本 2.8.41/227；Room v37 / 20 个实体不变。用户反馈键盘收起后点击输入框无法重新弹出，并提到“全屏下光标不可见”（后者真机未复现，用户确认已不再出现）。

根因与证据：

- `BasicTextField2`（Compose 1.6.8）的点击手势只在未聚焦时 `requestFocus()`；已聚焦时点击仅定位光标。
- 返回键收起键盘后系统已 `finishInput`，输入会话结束；`SoftwareKeyboardController.show()` 无会话可用。先按“补一次 show()”实现，真机复测 `mInputShown=false` 仍不弹，确认该路径无效后改为重建焦点。
- v2.8.37 将点击、焦点与输入会话交还原生输入框，此后没有“已聚焦 + 键盘收起”的兜底路径。

修复：`EchoNativeTextField` 新增 `Modifier.editorTapToRevealIme`，在 `PointerEventPass.Initial` 旁路观察手势且不消费事件；只有抬手、位移未超 `touchSlop`、时长未超长按阈值才判定为点击。命中纯函数 `shouldRevealImeOnTap(focused, imeVisible)` 后 `clearFocus(force = true)`，下一帧 `requestFocus()` 重建输入会话，键盘随之弹出。长按选词、拖动选区与滚动不受影响。另删除 2.8.40 调试期遗留的红色调试文字（构建后加入，未进入已安装包）。

冻结验收 `20261119-101447-584`：脚本 / Gradle 退出 0，661.58 秒；94 套件 / 1,102 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease` 退出 0，5 分 45 秒。`Echo-v2.8.41.apk` 25,521,941 字节，SHA256 `33bb852dd19a2236237d1eb0a298bc61a6106260ef6f55c6e507f2caa217c63a`；`com.aiassistant`、2.8.41/227、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 条目，条目名集合与 2.8.39 完全一致；5 项内容变化为清单、版本控制信息、两个 baseline profile、`classes.dex`；`resources.arsc` 逐字节一致，186 张位图按内容一致；DEX 隐私扫描（本机路径 / 手机号 / `sk-` 密钥）0 命中。发布目录新增 `Echo-v2.8.41.apk`，历史包保留。

设备走查（平板设备，USB 调试，release 包）：

- 全屏：点击输入框弹出键盘 → 返回键收起 → 再点击立即恢复，连续多次稳定。
- 光标：收起后点击文字中部再输入，得到 `ZhMelloXY`，插入位置与点击一致（重建焦点不丢选区）。
- 悬浮窗：同样路径键盘正常恢复，输入框内光标可见、无游离手柄。
- 长按选词：仍为系统手柄，选区正常，键盘不会被误弹。
- 输入框无调试文字残留，空输入占位与光标显示正常。

剩余风险：设置页 / 首页搜索等单行输入框未接入补弹逻辑；悬浮窗下无光标小把手；不同输入法（讯飞 / 系统）下的补弹时序未逐一枚举。

发布：版本提交 `a17d7b8a820484dda854b45b05c35882b6babb6c` 与 annotated 标签 `v2.8.41`（对象 `55d06a6ebaa5b5209a017f422283aa9bab25911f`）已推送，远端 main / peeled 标签核验一致；Release 为 Latest，唯一附件 `Echo-v2.8.41.apk` 的平台 digest 与独立下载 SHA256 / 大小均与本机一致；已按仅保留最新版策略撤下远端 v2.8.39 Release 与标签，本机历史标签与历史 APK 保留。

## 2026-11-15 · 2.8.39 修复 2.8.38 release 进入对话闪退（Gson TypeToken 被 R8 合并）

版本 2.8.39/225；Room v37 / 20 个实体不变。用户反馈 2.8.38 安装包点击进入对话即闪退。

根因与证据：

- `FavoriteStore` 曾用匿名 `object : TypeToken<List<FavoriteMessage>>() {}.type` 反序列化；Gson consumer 规则 `-keep,allowobfuscation,allowshrinking class * extends TypeToken` 允许 R8 收缩匿名子类。
- 2.8.38 release 的 mapping / DEX 中只剩 `AiRepository$parseSavedModelNames$type$1` 一个 TypeToken 子类；`FavoriteStore` 无 `typeToken` 成员，`FavoriteStore$typeToken$1.<init>` 被内联到 `<clinit>`。运行时 `TypeToken` 无参构造读不到泛型，抛 `Missing type parameter`，`FavoriteStore` 类初始化失败；`ChatScreen` 组合期读取 `FavoriteStore.favorites`，故进入任意对话必崩。
- debug 构建不经 R8，单测与调试包无法复现，属 release 专属路径。

修复：`FavoriteStore` 改用 `gson.toJson(list)` 与 `Array<FavoriteMessage?>::class.java`，不依赖反射泛型；`proguard-rules.pro` 增加 TypeToken 子类与 TypeToken 的 keep 规则，保护已有 `AiRepository` 匿名 TypeToken。新增 Robolectric `FavoriteStorePersistenceTest`（JSON 字段完整、再次点击取消收藏），套件 93 → 94、总数 1,100 → 1,101。

冻结验收 `20261115-185226-617`：脚本 / Gradle 退出 0，304.46 秒；94 套件 / 1,101 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，4 分 11 秒。`Echo-v2.8.39.apk` 25,521,945 字节，SHA256 `4c800ce33162cb1bca4c224a9ff08eaedd86ebc2801a37baa1aa6c823dd36e1e`；`com.aiassistant`、2.8.39/225、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：438 条目，与 2.8.38 条目名集合一致；4 项变化为清单、两个 baseline profile、`classes.dex`；`resources.arsc` 逐字节一致，186 张位图按内容一致；隐私扫描 0 命中本机路径 / 手机号 / 真实密钥（`sk-` 命中为占位文案、ML Kit 语言代码与字体字节）。发布目录新增 `Echo-v2.8.39.apk`，历史包保留。

设备与人工走查（尚未执行；无连接设备）：

- 安装 2.8.39 release 包，确认点击任意对话不再闪退。
- 复验首页标题 + 内容搜索、右侧输入列表搜索 / 编号 / 滑块、阅读位置恢复、收藏与两处收藏页跳转。
- 复验分页删除的窗口稳定性、整条输入 / 回复原位显示，以及流式期间删除旧分页。

发布与隐私核查：提交 `38adf10a991a82d8914f04af81a2f7f54c135005` 与 annotated 标签 `v2.8.39`（对象 `1eb03c634fe351787cac4f5f8af79e026aa43dd5`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.39 Release 为 Latest，唯一附件 `Echo-v2.8.39.apk` 的平台 digest、独立下载 SHA256 与大小一致，正文与 `release-notes/latest.md` 一致。已删除远端旧 v2.8.38 Release 与标签，本机历史标签与全部历史 APK 保留。暂存内容与公开说明隐私扫描命中 0。

## 2026-11-15 · 2.8.38 搜索并集、输入列表搜索滑块与编号、阅读位置、收藏与分页删除修复（已发布）

基线 `origin/main/bc3745c`（已发布 2.8.37/223）；版本 2.8.38/224；Room v37 / 20 个实体不变，无迁移。开发与发布在独立工作树 `app/chat-Echo-2.8.36` 的 `release/2.8.38` 分支完成，本地 `app/chat-Echo` 主工作树的领先提交与旧版文档草稿未混入。

实现要点：

- 首页搜索从“标题零命中才检索内容”改为标题与内容命中并集，内容命中分区展示高亮片段与条数，点击经 `chat/{id}?focus=` 定位。
- `SideAnchorNavigator` 增加提问搜索框（全文过滤、匹配数、清除）、1 起始编号徽标与面板内独立可拖动滑块；`buildChatAnchorItems` 提供编号与完整搜索文本。
- 新增 `ChatPositionStore` 按会话保存首个可见行 key 与偏移；滚动停止与销毁时保存，底部清除，重进恢复（搜索 / 收藏跳转优先，未读过贴底）。
- 新增 `FavoriteStore`（SharedPreferences + StateFlow）；输入与回复星标收藏；设置“收藏”页与对话设置“收藏”页签可跳回消息并切换对应变体。
- 分页删除：删除前捕获可见行 key，更新后精确恢复（移除索引 -1 补偿）；成对 `turn_*` 组共享最早锚点并在同锚点输入先行，删除任一分页不再整组搬移；仅在删除生成锚点用户消息且分组消失时解绑流式分支，流式页码按已落库 + 生成中索引校验。

冻结验收 `20261115-173917-227`：脚本 / Gradle 退出 0，343.87 秒；93 套件 / 1,100 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。首次验收因 Compose Lint 内嵌 kotlinx-metadata 不支持 Kotlin 2.2 元数据、分析 `ChatScreen.kt` 时崩溃，按既有工具链缺陷仅追加 `FrequentlyChangedStateReadInComposition` 隔离并复验通过。

Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，4 分 10 秒。`Echo-v2.8.38.apk` 25,521,941 字节，SHA256 `9499e7912ff58cdc77a174b91e002b687668fb171a106eb97dec01b98c50da76`；`com.aiassistant`、2.8.38/224、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计（ZIP 条目法）：438 条目，与 2.8.37 条目名集合完全一致；4 项变化为清单、两个 baseline profile、`classes.dex`；`resources.arsc` 逐字节一致，186 张位图按内容一致；隐私扫描 0 命中本机路径 / 手机号 / `sk-`，2 处邮箱字样分别为 Google ML Kit 原生库内构建机器人地址与 DEX 混淆字符串。发布目录新增 `Echo-v2.8.38.apk`，既有历史包保持原样。

设备与人工走查（尚未执行；无连接设备）：

- 首页搜索一个同时命中标题与消息内容的关键词，确认两类结果同时出现并可点击定位。
- 打开对话右侧输入列表：查看编号、搜索多个匹配提问并点击跳转、拖动面板内滑块。
- 阅读到对话中部后返回，再打开同一对话，确认回到原位置；滑到底部退出再进入，确认贴底。
- 收藏输入与回复，在设置“收藏”与对话设置“收藏”页签中查看并跳转。
- 对存在多个分页的输入 / 回复：删除旧分页观察窗口是否稳定、整条内容是否留在原位；在流式生成期间查看旧分页并删除，确认回复不消失。

发布与隐私核查：提交 `2646ceabf1eb8b9ddfe3c96ec7e9fb8c7c2456c1` 与 annotated 标签 `v2.8.38`（对象 `5856baa80c81f9e3d365108c38c4ba951bfd3cc3`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.38 Release 为 Latest，唯一附件 `Echo-v2.8.38.apk` 的平台 digest、独立下载 SHA256（首轮 HTTP/2 流错误后重试成功）与大小一致，正文与 `release-notes/latest.md` 一致。已删除远端旧 v2.8.37 Release 与标签，本机历史标签与全部历史 APK 保留。暂存内容与公开说明隐私扫描命中 0；APK 内 2 处邮箱字样为 Google ML Kit 原生库构建机器人地址与 DEX 混淆字符串。

## 2026-11-14 · 2.8.37 输入框点击与输入会话收敛（已发布）

基线 `origin/main/8ccfe08`（已发布 2.8.35/221）；版本 2.8.37/223；Room v37 / 20 个实体不变，无迁移。本机已存在无标签、无 Release 的 2.8.36/222 历史包，本次按唯一命名规则顺延，未覆盖该文件。

根因与实现：

- 应用层对已聚焦单击拦截原生 `show()`，随后又执行应用显示或延迟复核；`isAcceptingText` 是进程级状态，不能证明当前字段连接健康；窗口失焦监听还会主动清焦。三类事务与 Compose 原生输入会话竞争，分别对应闪烁、收起后无法唤出和偶发无法输入。
- 现由 `BasicTextField2` 独占输入框内点击、焦点与窗口范围输入会话；删除连接状态清焦、原生显示拦截和窗口清焦。`rememberEditorKeyboardRequest` 仅服务拖拽手柄：未聚焦时请求并确认焦点，键盘隐藏时补一次显示。

冻结验收 `20261115-001254-007`：脚本 / Gradle 退出 0，559.608 秒；92 套件 / 1,090 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，6 分 4 秒。

`Echo-v2.8.37.apk` 25,505,561 字节，SHA256 `b6e153873bcf18a90e59ab4b1c91ec85ad1799fcadd713d5127199030e5df514`；`com.aiassistant`、2.8.37/223、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.35 一致；5 项变化为清单、版本控制信息、两个 baseline profile、`classes.dex`（7,146,432 → 7,138,968 字节）；`resources.arsc` 逐字节一致，186 张位图按内容一致；隐私新增命中 0。发布目录新增 `Echo-v2.8.37.apk`，既有 `Echo-v2.8.36.apk` 等历史包保持原样。

设备与人工走查（尚未执行；无连接设备）：

- 输入一段文字后点击输入框定位光标，观察键盘是否闪烁、候选是否丢失。
- 按返回键收起键盘后再次点击输入框，连续多次点击，确认可稳定唤出。
- 关闭对话设置弹窗、最近任务悬浮小窗恢复、应用切后台再返回后点击输入框。
- 拼音组合未上屏时点击、快速连击、切换会话与输入法后再次输入。

发布与隐私核查：提交 `f37e2c5f16370cd3edffc4855f61fcb2303be248` 与 annotated 标签 `v2.8.37`（对象 `21554c1e933c48143a7fe36c9eb073a59b6c45e2`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.37 Release 为 Latest，唯一附件 `Echo-v2.8.37.apk` 的平台 digest 与独立下载 SHA256 / 大小一致，正文与 `release-notes/latest.md` 语义一致（平台换行规范化）。暂存差异隐私扫描命中 0；已删除远端旧 v2.8.35 Release 与标签，本机历史标签与全部历史 APK 保留。本地无标签的 2.8.36 包未发布。

## 2026-11-13 · 2.8.35 输入法窗口与后台恢复（已发布）

本轮针对悬浮窗放大、应用切后台再进入后的输入连接失效、无法唤起及点击闪烁。窗口失焦通过同步监听终止旧焦点并取消挂起请求，应用停止时执行同样的收尾；恢复时不自动唤起键盘。用户点击发生在窗口焦点尚未恢复时，有限等待后重新采样；连接查询结合宿主视图，未知状态不作为失效证据。此策略可能要求用户在窗口失焦后再次点击输入框。

冻结验收：冻结验收脚本及 Gradle 退出 0；92 套件 / 1,103 项测试，失败、错误及跳过均为 0；Lint 0 Error / 105 Warning；输入哈希一致，差异检查退出 0。

Release 构建及 APK 核验：Release 构建退出 0；Echo-v2.8.35.apk，25,505,561 字节，SHA-256 8fe327b3da6df8e7a7b8da3f6720a560a2aa546613a7cf658bf5a2f2790510a1；签名 v2 通过，证书与上一版一致，Android Debug 非正式生产签名；446 条目 CRC 全部通过、条目名与上一版一致，资源表与 186 张位图一致。未进行设备安装验证。

发布与隐私核查：版本提交 `ca048f9a1ea603427ba18770924088b2f5039b38` 与 annotated 标签 `v2.8.35` 已推送并核验；GitHub Release 唯一 APK 附件的平台摘要及独立下载 SHA-256 均与本机一致。远端仅保留 v2.8.35 Release 和版本标签，本机历史 APK 保留。原有本地领先提交未推送，本次从远端基线在独立工作树发布。

设备验收尚未执行。人工验证：进入对话并输入文字，分别切换悬浮窗后放大、切入后台后返回，再点击输入框并输入；检查返回键收起键盘后的点击、连续点击定位、拼音候选组合及发送后再次输入。兼顾不同系统与悬浮输入法，关注键盘闪烁和自动弹出。自动化测试不能证明设备输入连接正常。

## 2026-11-12 · 2.8.34 输入法收起后无法唤出修复与报错卡片样式统一（已发布）

基线 `main/aeec7c5`（已发布 2.8.33/219）；版本 2.8.34/220；Room v37 / 20 个实体不变，无迁移。上一轮未发版的“首次聚焦补验”并入本版。

本轮范围与实现：

- 输入法死锁：`editorTapAction` 移除“原生点击 + 已聚焦 + 连接可用即 `Ignore`”的分支，改为未聚焦 → `AssistFocus`、连接失效 → `RestartSession`、已聚焦且键盘可见 → `Ignore`、已聚焦 + 连接可用 + 键盘不可见 → `RevealKeyboard`。原生点击对已聚焦字段不会 `show()`，应用层必须补一次显示；只补显示、不清焦，悬浮输入法 Insets=0 也不会反复重建。
- 首次聚焦：保留跨帧确认原生焦点，未落地才补 `requestFocus`；连接就绪且键盘仍不可见才补一次 `show()`；普通 `Ignore` 点击不取消进行中的恢复。
- 报错卡片：实时 Key 明细卡片对齐思考 / 状态胶囊（16dp 圆角、`errorContainer` 28% 底、1dp / 50% 描边、12/7 内边距、16dp `WarningAmber` 与 16dp 折展箭头、`labelMedium + SansSerif + SemiBold`、最小高度 34dp、随内容收缩 + `animateContentSize`）。思考胶囊未改动。

新增 1 项回归（已聚焦 + 连接可用 + 键盘收起：必须补一次 `show` 且不清焦、不重复聚焦），改写 1 项判定测试；套件 92 不变，总数 1,097 → 1,098。

最终冻结验收 `20261112-220245-483`：脚本 / Gradle 退出 0，456.782 秒；92 套件 / 1,098 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 28 秒。

`Echo-v2.8.34.apk` 25,505,557 字节，SHA256 `613278429ad43b5ffdc547ff9b8393ea1b9189631fd3aaebe103846beb2e9b97`；`com.aiassistant`、2.8.34/220、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1、v3、v3.1、v4 无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.33 完全一致；内容变化为清单、版本控制信息、两个 baseline profile、`classes.dex`（7,142,048 → 7,142,888 字节）与 9 个资源混淆名重排条目。`resources.arsc` 逐字节一致、186 张位图按内容比对完全一致；DEX 字符串表 31,656 条与上版相同，中文文案无增删；隐私新增命中 0（全条目扫描本机路径、用户目录、邮箱 / 手机号、密钥与私有网段模式）。发布目录 229 文件（228 APK）→ 230 文件（229 APK），`Echo-v2.8.33.apk` 大小与 SHA256 保留。

设备与人工走查（本版未执行；平板锁屏休眠，按准则未尝试解锁，备份脚本中止）：

- 输入框聚焦后按返回键收起键盘，再点击输入框，确认键盘重新弹出且不闪烁。
- 打开「对话设置」弹窗后关闭，再点击输入框；最近任务小窗悬浮后最大化，再点击输入框。
- 打字中连续点击定位光标（含拼音候选未上屏）、发送后立即点击、切换会话与输入法后再次输入。
- 多 Key 轮询报错时，确认“连接异常 · 实时明细”折叠与思考胶囊样式一致，展开明细正常。

## 2026-11-11 · 2.8.33 输入框点击重复显示与同帧清焦修复（已发布）

基线 `main/906357a`（已发布 2.8.32/218）；版本 2.8.33/219；Room v37 / 20 个实体不变，无迁移。

本轮范围与实现：

- 正常点击让行：`BasicTextField2 1.6.8` 原生点击已负责聚焦与显示；`EditorGestureStart` 新增 `nativeTapHandlesFocusAndKeyboard`，未聚焦 / 连接可用时直接 `Ignore`，不再叠加应用层 `requestFocus` / `show()`。
- 延迟复核：仅“已聚焦 + 连接失效”进入 `RestartSession`；`reopenEditorKeyboard` 先以最多 8 帧实时采样输入连接，恢复即取消，连续失效才清焦。等待期间失焦立即让出，连接查询异常按非破坏路径处理。
- 显示通道：删除 `ImeAwareKeyboardController` 与 `CompositionLocalProvider` 的键盘控制器替换，避免键盘收起动画期间原生唯一 `show()` 被误判为重复请求；拖拽手柄逻辑保持不变。

新增 2 项回归（原生点击不重复 focus/show、瞬时失效先恢复不清焦），删除 1 项已不适用的控制器测试，改写 4 项跨帧测试；套件 92 不变，总数 1,092 → 1,093。

最终冻结验收 `20261111-225850-101`：脚本 / Gradle 退出 0，845.979 秒；92 套件 / 1,093 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，638 秒。

`Echo-v2.8.33.apk` 25,505,561 字节，SHA256 `9fdbf3cf8543af793b271d9e9db2f49d784f81fb769decbc1d3e98961bb513a5`；`com.aiassistant`、2.8.33/219、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1、v3、v3.1、v4 无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目、CRC 全通过，条目名集合与 2.8.32 完全一致；5 项变化为清单、版本控制信息、两个 baseline profile 与 `classes.dex`（7,141,652 → 7,142,048 字节）。DEX 31,650 条字符串（唯一 +13 / -14），新增可读中文仅“版本 2.8.33”；`resources.arsc` 逐字节不变；186 张位图资源新增 / 变化 0；隐私新增命中 0，两个邮箱正则命中经核查为 DEX 混淆串伪阳性。发布目录 228 文件（227 APK）→ 229 文件（228 APK），历史包名称 / 大小 / SHA256 保留（v2.8.32 `1497f7c9…` 复核一致）。

发布：版本提交 `4ea5a42702ffd6acde4ba112a4394a3f4a6d49da` 与 annotated 标签 `v2.8.33`（对象 `078534c6…`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.33 Release 为 Latest，唯一附件 `Echo-v2.8.33.apk` 的 GitHub digest 与独立下载 SHA256 / 大小均与本机一致，正文与 `release-notes/latest.md` 一致；首次资产通道下载在约 19 MB 处被代理中断，重试完整下载通过。按仅保留最新版策略已删除远端旧 v2.8.32 Release / 标签；本机标签与全部历史 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：

- 首次点击输入框，确认输入法稳定弹出且无重复显示。
- 打字中点击关键词定位光标（含拼音候选未上屏）、快速连续点击；普通与悬浮输入法分别复验，确认键盘不闪烁、候选不丢失。
- 按返回隐藏键盘后再点；键盘可见却打不出字时再点；发送后立即点击；切换会话与输入法后再次输入。

## 2026-11-10 · 2.8.32 报错贴底、输入框点击稳定性与 API 配置页三段式（已发布）

基线 `main/3692eca`（已发布 2.8.31/217）；版本 2.8.32/218；Room v37 / 20 个实体不变，无迁移。

本轮范围与实现：

- 报错贴底：新增 `ChatFollowSignal`（正文 / 思考长度 + 状态胶囊文案 + 实时 Key 明细条数），流式跟随不再只比较正文长度；`ChatViewModel` 新增 `errorScrollRequest`，`saveErrorReply` 在非用户停止时递增，界面按发送贴底的 0/90/180/360/540/720ms 采样跟随，`isListDragging` 时立即让出。
- 输入框点击：删除 `rememberImeHiddenAfterVisible` 及两处调用（组合期 Insets 单帧误报会让每次点击都清焦重建）；`editorTapAction` 改以 `inputConnectionActive`（`isAcceptingText`）为唯一重建依据，顺序为未聚焦→`AssistFocus`、连接失效→`RestartSession`、输入法可见→`Ignore`、其余→`RevealKeyboard`；`reopenEditorKeyboard` 的清焦分支不再提前返回，必定重新聚焦并补 `show()`；已聚焦字段不重复 `requestFocus`。
- API 配置页：去掉 `ScrollableTabRow` 与三个独立 `LazyListState`，改为单 `LazyColumn` 的连接 → 密钥 → 模型三段；新增 `ApiConfigSectionHeader`（序号徽标 + 标题 + 摘要）；无效轮询提示改指“密钥分区”。
- 轮询默认值：新增 `ApiKeyRotationManager.hasSettings`（按策略前缀任意键判断，兼容无开关键的旧策略）与 `initialRotationSettings(loaded, isNewConfig)`；新建配置且地址未保存过策略时默认关闭，已保存策略原样载入。

新增 3 项测试（跟随信号覆盖无正文的报错、失败贴底让位于拖动、策略存在性与新配置默认关闭），改写 5 项输入框判定测试（已聚焦不清焦、清焦后必须补回键盘、IME 收起但连接可用只补键盘）；套件 92 不变，总数 1,089 → 1,092。

最终冻结验收 `20261110-214606-202`：脚本 / Gradle 退出 0，197.803 秒；92 套件 / 1,092 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，421.3 秒。

`Echo-v2.8.32.apk` 25,505,561 字节，SHA256 `1497f7c90770ecc7cbffd5510dae0c5b6c43425367aebc6a0f65b84361a82e40`；`com.aiassistant`、2.8.32/218、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过（v1 无、v3/v3.1/v4 无），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 审计：446 个 ZIP 条目，条目名集合与 2.8.31 完全一致；5 项变化为清单、版本控制信息、两个 baseline profile 与 `classes.dex`（+2,252 字节）；DEX 31,657 条字符串（唯一 +33 / -21），新增可读中文 7 条均为本版分区标题、轮询文案与版本号；`resources.arsc` 逐字节不变；186 张位图资源新增 / 变化 0；隐私扫描（本机路径、邮箱、手机号、IPv4、`sk-` 密钥、Bearer）新增命中 0，仅保留既有 `android@android.com` 调试证书常量与 RFC 5737 文档地址。发布目录 227 文件（226 APK）→ 228 文件（227 APK），历史包名称 / 大小 / SHA256 保留（v2.8.31 `a0e0db41…`、v2.8.30 `fa12df35…` 复核一致）。

发布：版本提交 `99a36f997f8772a8a8d41998f12d9051c1bcd4c8` 与 annotated 标签 `v2.8.32`（对象 `2b1908cb…`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.32 Release 为 Latest，唯一附件 `Echo-v2.8.32.apk` 的 GitHub digest 与 `gh release download` 资产通道下载 SHA256 / 大小均与本机一致，正文与 `release-notes/latest.md` 一致。按仅保留最新版策略已删除远端旧 v2.8.31 Release / 标签；本机标签与全部历史 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：

- 制造一次请求失败（错误地址或无效 Key），确认报错气泡出现后页面推到其底部；报错前手动上滑阅读旧消息时不被抢回。
- 打字中点击输入框定位光标（含拼音候选未上屏）、连续快速点击、返回隐藏键盘后再点、键盘可见却打不出字时再点；普通与悬浮输入法分别复验。
- 新建 API 配置确认“启用多 Key 轮询”默认关闭；编辑同一地址的既有配置确认读到原策略；三段连续滚动、分区标题与摘要在手机 / 宽屏 / 深色主题下目视确认。

## 2026-11-10 · 2.8.31 输入会话稳定性、发送贴底设置与 API 配置页排版（已发布）

基线 `main/c77b6f1`（已发布 2.8.30/216）；版本 2.8.31/217；Room v37 / 20 个实体不变，无迁移。

本轮范围与实现：

- 输入会话：新增 `isInputConnectionActiveNow`（`InputMethodManager.isAcceptingText`）；`EditorGestureStart` 增加 `inputConnectionActive` 与 `imeHiddenAfterVisible`，在按下时（Initial pass）采样；新增 `EditorTapAction.RevealKeyboard`，已聚焦且输入连接可用时只 `requestFocus + show()`，绝不清焦；连接失效或观察到“输入法显示后被收起（返回键）”才清焦重建；草稿恢复光标置于末尾。
- 发送贴底设置：新增偏好 `autoScrollToBottomOnSend`（默认开启），入口“设置 → 界面与外观 → 对话滚动”；开启时按 0/90/180/270/450/630/810ms 采样贴底并覆盖键盘收起动画，用户拖动即让出；关闭时发送保持当前阅读位置并关闭本轮自动跟随。
- API 配置页：改用 `EchoScaffold` 壁纸与悬浮玻璃顶栏；去掉 Tab 默认分隔线；三页签分组为 `SettingsGlassCard`；密钥卡片改两行布局（首行拖拽 / 标签 / 备注 / 开关 / 竖排上下移 / 删除，次行全宽密钥输入框）；内层圆角统一 12dp。

新增 4 项测试（输入连接存活、键盘可见但连接失效、返回键收起后的重建、贴底偏好默认值与持久化），`firstTapOnUnfocusedEditorNeverRestartsTheFreshInputSession` 扩充连接失效与悬浮输入法判定；套件 92 不变，总数 1,085 → 1,089。

最终冻结验收 `20261110-121922-014`：脚本 / Gradle 退出 0，680.846 秒；92 套件 / 1,089 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，5 分 54 秒。

`Echo-v2.8.31.apk` 25,505,561 字节，SHA256 `A0E0DB41B736699F8FA2F95BE185761D81DC3CF240097EA4FA0431B634DC82C9`；`com.aiassistant`、2.8.31/217、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 审计：446 条目（438 文件 + 8 目录），条目名集合与 2.8.30 一致；5 项变化（清单、版本控制信息、两个 baseline profile、DEX）；DEX 31,645 条字符串（+57 / -32），新增可读中文 12 条均为本版提示；`resources.arsc` 逐字节不变；181 个 png/jpg/jpeg/webp 位图资源新增 / 变化 0；隐私扫描新增命中 0。发布目录 226 文件（225 APK）→ 227 文件（226 APK），历史包保留。

发布：版本提交 `4b187245be19d639b3dae67a772c680e7ce7e746` 与 annotated 标签 `v2.8.31` 已推送，`git ls-remote` 核验远端 main / peeled 标签一致。Echo 2.8.31 Release 为 Latest，唯一附件 `Echo-v2.8.31.apk` 的 GitHub digest 与 `gh release download` 资产通道下载 SHA256 / 大小均与本机一致，正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.30 Release / 标签；本机标签与全部历史 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：

- 打字过程中点击输入框定位光标、连续快速点击、点击拖拽手柄、返回隐藏键盘后再点、键盘可见却打不出字时再点，确认无闪烁且文字不丢。
- 分别使用普通输入法与悬浮输入法复验；若仍复现，记录输入法名称 / 版本、Android 版本与操作序列。
- 设置 → 界面与外观 → 对话滚动：关闭后发送应保持阅读位置，开启后发送应滑到最新消息；拖动列表后本 rollout 不再抢视口。
- API 配置页：手机与宽屏下顶栏、壁纸、卡片间距、Tab 指示、键盘避让、密钥多行排序、模型卡片展开与折叠；深色主题与各外观预设下目视确认。

## 2026-11-09 · 2.8.30 搜索对话、发送贴底、API 配置页面化与停用配置过滤（已发布）

基线 `main/a01f0dc`（已发布 2.8.29/215）；版本 2.8.30/216；Room v37 / 20 个实体不变，无迁移。

本轮范围与实现：

- 搜索对话：原实现有 7 项叠加缺陷（查询词未 trim、标题与内容二选一、多词不分词、`indexOf` 未判 -1 导致错位片段、无高亮与定位、防抖期闪空态、会话未加载即搜索）。现新增 `ConversationSearch` 统一分词 / AND / 相关度 / 片段与高亮区间，DAO 增加四词 AND 查询并以 `LIMIT 201` 判断截断；历史页改为标题 + 内容并集分区展示，消息结果经 `chat/{id}?focus=` 定位，命中未选中的变体时先切换变体组；首页标题无命中时回退检索消息内容。
- 发送贴底：`sendScrollRequest` 在 0/90/180/270ms 四个时间点调用 `followMeasuredBottom()`，以 `collectIsDraggedAsState()` 判断用户接管后停止；编辑消息仍定位到被编辑消息。
- API 配置：`ApiConfigDialog` → `ApiConfigEditorScreen` 全屏页，路由 `api_config?configId=`（0 新增）；保存流程内聚，保存中禁用返回，重试沿用已落库 ID。
- 停用配置与模型：选择器改读 `getEnabledApiConfigs()` 并二次过滤；`AuxiliaryModelPolicy` 统一“跳过停用配置 + 停用模型回退”；删除仓库 / ViewModel / 历史页的停用配置兜底。
- 代码整理：IME 可见性查询三处合一、两个 `LaunchedEffect(isGenerating)` 合并、输入框高度单状态、删除 `hasNewUserMessage`。

新增 26 项测试，套件 88 → 92、总数 1,059 → 1,085，覆盖搜索策略 13、路由编码 3、真实 SQLite DAO 3、辅助模型策略 7 等。

最终冻结验收 `20261109-022755-694`：脚本 / Gradle 退出 0，453.334 秒；92 套件 / 1,085 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，6 分 16 秒。

`Echo-v2.8.30.apk` 25,489,173 字节，SHA256 `fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`；`com.aiassistant`、2.8.30/216、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 审计：446 条目、条目名集合与 2.8.29 一致、CRC 全通过；7 项变化（清单、版本控制信息、两个 baseline profile、DEX、两条 R8 重命名的 coroutines 服务描述符 `r4.b/r4.a` → `s4.b/s4.a`）；DEX 31,614 条字符串（+1,620 / -1,573），新增可读中文 18 条均为本版搜索 / 定位 / 配置页提示；`resources.arsc` 与 2.8.29 逐字节一致，186 张图片无变化；隐私扫描新增命中 0。发布目录 225 文件（224 APK）→ 226 文件（225 APK），历史包保留。

发布：版本提交 `526924dd5d6842601c4f714d4b976410bf72e765` 与 `v2.8.30` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.30 Release 为 Latest，唯一 APK 附件的 GitHub digest（`sha256:fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`）与大小 25,489,173 字节均与本机一致；直链与资产通道经本机代理下载返回 502 / Bad Gateway，未能完成独立下载复核（平台侧 digest 为服务端计算）。按仅保留最新版策略已删除远端旧 v2.8.29 Release / 标签；本机全部历史 APK 保留，本次新建并保留 v2.8.30 标签。核对发现 v2.8.25、v2.8.26、v2.8.27、v2.8.29 标签此前仅推送远端、本地从未创建，本次未补造。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：

- 发送消息后是否稳定贴底；手指上滑拖动时自动贴底是否立即停止。
- 历史搜索：标题与内容同时命中、多关键词 AND、高亮、点击消息定位、变体切换；首页搜索无标题命中时是否出现消息结果并可跳转。
- API 配置页：新建与编辑、三个页签滚动、键盘避让、保存、保存中返回被拦截。
- 停用某个 API 配置或模型后，自动命名 / 翻译选择器与执行路径是否都不再出现该项。
- 输入法：打字中点击输入框、连续快速点击、拖拽手柄、返回后再点、切换输入法 / 表情面板。

## 2026-11-09 · 输入框点击时输入法闪烁修复（已随 2.8.30 发布）

基线 `main/a01f0dc`（已发布 2.8.29/215）；该修复随后随 2.8.30 一并发布（本节记录当时验收状态）。Room v37 / 20 个实体不变。

问题：在输入框输入时点击输入框，输入法闪烁。

根因（对照 Compose 1.6.8 源码核对）：
- 旧判定 `restartFocus = 已聚焦 && !输入法可见` 依赖窗口 Insets 的单帧读数。显示 / 隐藏动画期间、悬浮输入法、以及 API < 30 的近似实现（`WindowInsetsCompat.Impl20` 用 `systemWindow.bottom > rootStable.bottom` 推断）都可能读到“不可见”。
- 一旦误判即 `clearFocus()` → `TextFieldDecoratorModifier.onFocusEvent` 的 `disposeInputSession()` → `TextInputServiceAndroid.stopInput()`；该状态机把 `StopInput` 同时置 `showKeyboard = false`，即主动收起键盘，随后 `requestFocus()` → `startInputSession()` 再弹起 —— 表现为闪烁。
- 输入法可见性此前在点击手势**之后**才读取，而 `detectTextFieldTapGestures` 的 onTap 已先 `requestFocus()` 再 `showKeyboard()`，读数被它改过。
- 独立第三条路径：Compose 点击手势每次点击已聚焦输入框都会 `show()`，部分输入法对重复 `show()` 重建输入视图。

临时实施方案：
- 新增 `EditorGestureStart(focused, imeVisible)`，在 `awaitFirstDown`（Initial pass）同时采样聚焦与输入法可见性；请求签名改为 `(EditorGestureStart) -> Unit`，拖拽手柄改读实时 Insets。
- `EditorTapAction` 三态替换布尔：`AssistFocus` / `RestartSession` / `Ignore`；`Ignore` 时 `reopenEditorKeyboard` 直接返回，不碰焦点、不 `show()`。
- 新增 `ImeAwareKeyboardController`，仅在 `EchoNativeTextField` 内经 `CompositionLocalProvider` 替换控制器，拦掉输入法可见时的重复 `show()`；`hide()` 与已收起时的唤起不受影响。

新增回归 2 项（`tappingFocusedEditorWithVisibleImeNeverTouchesFocusOrKeyboard`、`keyboardControllerSkipsShowWhileImeIsVisible`），`firstTapOnUnfocusedEditorNeverRestartsTheFreshInputSession` 改为覆盖三态判定；原有测试全部保留，总数 1,059。

最终冻结验收 `20261109-001445-130`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，424.386 秒；88 套件 / 1,059 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

验收过程记录：前两次全量运行（`20261109-000144-532`、`20261109-001037-318`）在 `ChatRetryRepositoryTest.acceptingAutoCompressionPersistsTargetTierThenActuallyCallsSummaryModel` 超时（`withTimeout(5000)` 轮询 `pendingAutoTier`）。该用例为 Robolectric 真实计时轮询的上下文压缩测试，不引用本次改动文件，单独运行该测试类通过，第三次全量通过；判定为既有计时敏感波动，未改测试、未放宽断言。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 打字过程中点击输入框定位光标（重点：应无闪烁，光标直接落位）。
- 连续快速点击输入框；点击右上拖拽手柄；按返回隐藏键盘后再点击；发送后立即点击；切换会话后返回；切换输入法 / 表情面板。
- 确认输入法保持显示、不出现“收起再弹起”的闪动，也不出现“键盘可见但打不出字”。
- 若仍复现，记录输入法名称 / 版本、Android 版本和精确操作序列。

## 2026-11-08 · 2.8.29 输入框“能唤出输入法但无法输入文字”修复（已发布）

基线 `main/81b23c1`（源码修复提交 `2852f2c`）；版本 2.8.29/215；Room v37 / 20 个实体不变。

问题：点击输入框偶现可唤出输入法但无法输入文字。Compose 1.6.8 `BasicTextField2` 只在焦点重新获得时调用 `startInputSession()`；IME 关闭 InputConnection 后字段仍保持聚焦，旧会话已结束且不会被重建，`show()` 只能唤起没有活动连接的键盘。2.8.28 的清焦重建判断取事件尾部状态：点击观察者在 Final pass 请求时字段已被自身手势聚焦，首次点击就清焦拆掉刚建立的会话；且清焦后只等一帧，焦点事务被合并时观察不到失焦，会话不会重建。

临时实施方案：
- 新增 `shouldRestartEditorFocus`：仅“手势开始前已聚焦、且输入法不可见”才重建会话；首次点击由输入框自身 focus 请求建立会话，不再清焦。
- `EchoNativeTextField` 在 `awaitFirstDown`（Initial pass）读取点击前聚焦状态并传入事务；`rememberEditorKeyboardRequest` 请求签名改为 `(Boolean) -> Unit`，右上拖拽手柄传实时 `inputFocused`。
- `reopenEditorKeyboard`：清焦后最多 3 帧确认 `isFocused()` 真的变 false（未观察即放弃，不重新聚焦、不弹键盘）；重新聚焦后最多 3 帧确认聚焦；确认后才在输入法仍不可见时补 `show()`。

新增回归 2 项（`firstTapOnUnfocusedEditorNeverRestartsTheFreshInputSession`、`restartAbortsWhenFocusLossIsNeverObserved`），原有跨帧焦点、快捷重开、取消、失焦不弹键盘、已显示不重复重开等测试全部保留；总数 1,057。

最终冻结验收 `20261108-213912-107`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，574.434 秒；88 套件 / 1,057 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon --build-cache` 退出 0，5 分 28 秒；`Echo-v2.8.29.apk` 25,489,177 字节，SHA256 `dd2c2bfbf06f4c93c938f798667262342d805306c24c1dc1651d7a2b814c6e9e`；`com.aiassistant`、2.8.29/215、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目结构不变，清单 / 版本控制信息 / 两个 baseline profile / DEX 共 5 项 CRC 变化；DEX 31,573 条字符串（新增 11 / 移除 9），可读差异仅版本号与 UA；`resources.arsc` 逐字节不变、186 张图片一致；隐私模式扫描新增命中 0。发布目录 224 文件（223 APK）→ 225 文件（224 APK），历史包名称 / 大小 / SHA256 保留。

发布：版本提交 `097775d73cd835bd687586ee21a3a263ad8cff9a`（含源码修复 `2852f2c`）与 annotated 标签 `v2.8.29` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签同指该提交。GitHub Release Echo 2.8.29 为 Latest，唯一附件 `Echo-v2.8.29.apk`，GitHub digest 与本机一致；`gh release download` 复核 25,489,177 字节、SHA256 一致，正文与 `release-notes/latest.md` 逐字一致。按策略仅撤下远端旧 v2.8.28 Release / 标签，远端仅剩 v2.8.29；本机历史标签与 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 首次点击输入框输入；按返回隐藏键盘后再次点击；发送后立即点击输入；快速连续点击输入区；切换会话后返回；切换输入法 / 表情面板。
- 确认每次都能弹出键盘并立即接受输入，不出现“键盘可见但打不出字”或“有光标但无键盘”；若仍复现，记录输入法名称 / 版本、Android 版本和操作序列。
- 复查 2.8.27 的形状：编辑模型回复 / 用户消息 / 系统提示词编辑器 14dp，首页搜索框 22dp，代码块 10dp，通用胶囊按钮不变。

## 2026-11-07 · 2.8.28 输入框偶发无法输入修复（已发布）

基线 `main/f79d291`；版本 2.8.28/214；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。

问题：用户反馈输入框偶现无法输入。复核发现键盘重开事务存在焦点状态竞态：原实现通过 `rememberUpdatedState` 保存组合快照中的 `focused` / IME 可见性；系统收起 IME 后点击输入框，事务跨帧 `clearFocus → requestFocus`，随后 `isFocused()` 仍可能读到旧快照（false），从而跳过 `showKeyboard()`；IME 可见性快照滞后也会让“已显示则跳过”判断误判。表现为输入框看似有焦点但键盘不再弹出。

临时实施方案：
- `rememberEditorKeyboardRequest` 改为接收实时焦点读取 lambda：聊天输入栏传 `{ inputFocused }`，通用编辑器传 `{ focused }`。
- IME 可见性通过 `ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime())` 实时查询，查询失败才回退组合状态。
- `reopenEditorKeyboard` 在 `requestFocus` 后最多再等两帧确认焦点落地，再决定是否 `showKeyboard()`；保留“已聚焦且输入法确实可见不重复重开”的防闪烁保护。
- 2.8.27 的编辑器 14dp、输入框 / 首页搜索 22dp、代码块 10dp 固定内容形状随本版保留。

新增回归 1 项（`keyboardReopenWaitsForFocusToSettleAcrossFrames`），原有快捷重开、取消、失焦不弹键盘、已显示不重复重开等测试全部保留；总数 1,055。

最终冻结验收 `20261107-001738-718`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，517.513 秒；88 套件 / 1,055 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon` 退出 0，4 分 12 秒；`Echo-v2.8.28.apk` 25,489,177 字节，SHA256 `a56839e2f4f7de9a5ae4cbe91d82c6b81f4c6e8da7daddb85c5054ed4c22b5d8`；`com.aiassistant`、2.8.28/214、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目结构不变，清单 / 版本控制信息 / 两个 baseline profile / DEX 共 5 项 CRC 变化；DEX +708 字节，可读差异仅版本号与 UA；`resources.arsc`、186 张图片不变；隐私模式扫描命中 0。发布目录 223 文件（222 APK）→ 224 文件（223 APK），历史包名称 / 大小保留。

发布：版本提交 `5c428fab21989c5377343542b8919d6e4cb7fb08` 与 annotated 标签 `v2.8.28` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签同指该提交。GitHub Release Echo 2.8.28 为 Latest，唯一附件 `Echo-v2.8.28.apk`，GitHub digest 与本机一致；`gh release download` 复核 25,489,177 字节、SHA256 一致，正文与 `release-notes/latest.md` 一致（仅平台尾部换行）。按策略仅撤下远端旧 v2.8.27 Release / 标签，远端仅剩 v2.8.28；本机历史标签与 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 正常点击输入框输入；按返回隐藏键盘后再次点击；发送后立即点击输入；快速连续点击输入区；切换会话后返回；切换输入法 / 表情面板。
- 确认每次点击都能弹出键盘并恢复输入，不出现“有光标但无键盘”；若仍复现，记录输入法名称 / 版本、Android 版本和操作序列。
- 复查 2.8.27 的形状：编辑模型回复 / 用户消息 / 系统提示词编辑器 14dp，首页搜索框 22dp，代码块 10dp，通用胶囊按钮不变。

## 2026-11-06 · 2.8.27 编辑窗口形状还原、内容形状统一与输入法防重复唤起（已发布）

基线 `main/7186073`；版本 2.8.27/213；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。

问题一：用户反馈“编辑模型回复”窗口形状被错误修改。根因为 v2.8.19 主题提交 `9febfaf` 将共享 `EchoScrollableTextEditor` 的 `RoundedCornerShape(14.dp)` 替换为 `EchoGlassControlShape`；该编辑器同时用于编辑模型回复、编辑用户消息与系统提示词窗口，玻璃主题下显示为全胶囊，平面主题下为 3–8dp 小圆角。

问题二（复核所有误改位置）：逐项对照 `9febfaf` 的形状替换，确认同类“内容 / 输入类固定形状”误改还包括首页搜索框（原 22dp）与 Markdown 代码块（原 10dp）；对话输入框（原 22dp）已在 2.8.26 修复。通用按钮、FAB 与首页主行动按钮的变化属于主题控件形状适配，不是误改。

临时实施方案：
- 在 `EchoTokens.Radius` 新增固定内容形状：`shapeInput = 22dp`、`shapeEditor = 14dp`、`shapeCodeBlock = 10dp`。
- 对话输入框与首页搜索框使用 `shapeInput`；`EchoScrollableTextEditor` 使用 `shapeEditor`；`CodeBlock` 使用 `shapeCodeBlock`。这些形状不随主题预设变化，通用控件仍使用 `EchoGlassControlShape`。
- 输入法：静态复核文字变更路径（`TextFieldState` → `onValueChange` → 父状态）不含 `requestFocus`、`clearFocus`、`keyboard.show()` 或 `hide()`；输入栏会话由 `key(conversationId)` 固定，打字不会触发输入区重建。唯一应用侧冗余是点击已聚焦、输入法已显示的输入区仍执行 `requestFocus + show`；已在 `reopenEditorKeyboard` 增加 `isFocused() && isImeVisible()` 直接返回的保护，并新增回归测试“已显示输入法不重复重开”。纯文字输入闪烁未在代码中找到触发点，无法在无设备环境复现，需真机与输入法日志确认是否为系统输入法 / 窗口动画 / `BasicTextField2` 设备差异。

新增测试 1 项（`focusedEditorWithVisibleImeSkipsRedundantReopen`），既有 IME 事务、取消与竞态测试全部保留；总数 1,054。

最终冻结验收 `20261106-231321-141`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，435.416 秒；88 套件 / 1,054 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon` 退出 0，5 分 10 秒；`Echo-v2.8.27.apk` 25,489,177 字节，SHA256 `9abdc71f5a8424a5b45aa3fd05ab1095edb3933b04af9b0b92432d4e0fd0e950`；`com.aiassistant`、2.8.27/213、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目结构不变，仅 `AndroidManifest.xml`、版本控制信息、baseline.prof 与 `classes.dex` 4 项 CRC 变化；DEX +312 字节，可读差异仅版本号与 UA；`resources.arsc`、186 张图片不变；隐私模式扫描命中 0。发布目录 222 文件（221 APK）→ 223 文件（222 APK），历史包名称 / 大小保留。

发布：版本提交 `cdeff252dc65161443cca3777c328e732d66aa53` 与 annotated 标签 `v2.8.27` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签同指该提交。GitHub Release Echo 2.8.27 为 Latest，唯一附件 `Echo-v2.8.27.apk`，GitHub digest `sha256:9abdc71f…e950` 与本机一致；`gh release download` 复核 25,489,177 字节、SHA256 一致，正文与 `release-notes/latest.md` 一致（仅平台尾部换行）。按策略仅撤下远端旧 v2.8.26 Release / 标签，远端仅剩 v2.8.27；本机历史标签与 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 分别打开“编辑模型回复”“仅修改消息内容”和系统提示词编辑器，确认文本区为 14dp 圆角矩形，滚动条仍可用。
- 检查首页搜索框为 22dp 圆角，Markdown 代码块为 10dp 圆角且顶部语言栏贴合；发送、智能搜索、思考、附件等胶囊按钮形状不变。
- 在多种主题（玻璃、墨白、拾页、棉纸、札记、声呐、构型）下重复上述检查，确保内容形状不随主题变化。
- 输入法：分别测试纯打字、点击输入区定位光标、按返回隐藏后再次点击、切换候选栏；若仍闪烁，记录输入法名称 / 版本与触发场景。

## 2026-11-06 · 2.8.26 深色模式文字颜色与输入框形状还原（已发布）

基线 `main/72a2c39`；版本 2.8.26/212；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。

问题一：深色模式下首页及部分页面部分文字仍为黑色，可读性差。根因为 v2.8.19 主题提交 `9febfaf` 将根 `Surface` 从 `MaterialTheme.colorScheme.background` 改为 `Color.Transparent`；Compose 的 `LocalContentColor` 默认是黑色，透明容器无法派生内容色。首页、历史、文件夹、创作工作室、角色 / 场景编辑、记忆管理及故事工作台的透明 `Scaffold` 也未显式指定 `contentColor`，`contentColorFor(Transparent)` 返回 `Color.Unspecified`，未单独指定颜色的文字（如首页会话标题）最终按黑色绘制。聊天页此前已设置 `contentColor = onBackground`，不在缺陷范围。

问题二：对话输入框形状被主题化。原始实现为 `RoundedCornerShape(22.dp)`，主题改造后改为 `EchoGlassControlShape`——玻璃主题为全胶囊，拾页 / 棉纸 / 墨白 / 声呐 / 构型等平面主题为 3–8dp 小圆角，与右上拖拽手柄的 22dp 同心圆角基准不再吻合。

临时实施方案：
- 颜色：根 `Surface` 与上述全部透明 `Scaffold` 显式提供 `MaterialTheme.colorScheme.onBackground`；不新增颜色常量，不改变任何布局、字号或现有配色值。聊天页保持既有设置。
- 形状：仅将 `ChatInputBar` 的 `inputShape` 恢复为 `RoundedCornerShape(22.dp)`；发送、智能搜索、思考、附件等胶囊控件继续使用主题形状，输入框拖拽、展开、隐藏与 IME 行为未改。

本轮无新增测试：改动为 Compose 内容色传播补全与单一形状常量还原，无新增纯逻辑或数据分支；既有 88 套件 / 1,053 项全部保留并通过。涉及 `MainActivity.kt`、`HomeScreen.kt`、`HistoryScreen.kt`、`FolderManagerScreen.kt`、角色 / 场景编辑、记忆管理、创作工作室、故事工作台、`ChatInputComponents.kt` 与版本配置；不新增依赖，不改 Room、API、消息或备份格式。

最终冻结验收 `20261106-172737-879`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，481.276 秒；88 套件 / 1,053 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon` 首次 BUILD SUCCESSFUL（8 分 10 秒），复核增量 23 秒、退出 0；`Echo-v2.8.26.apk` 25,489,177 字节，SHA256 `154aa64a8d1c7b774b66630d4e4b082a9d80d423ff9879544977561f5ea6c9dc`；`com.aiassistant`、2.8.26/212、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目结构不变，仅 `AndroidManifest.xml`、版本控制信息、baseline.prof 与 `classes.dex` 4 项 CRC 变化；DEX +204 字节，可读差异仅版本号与 UA；`resources.arsc`、186 张图片不变；隐私模式扫描命中 0。发布目录 221 文件（220 APK）→ 222 文件（221 APK），历史包名称 / 大小保留。

发布：版本提交 `1aa0dda682fd65fcb6cf8f931d23b2221adb3fc6` 与 annotated 标签 `v2.8.26` 已推送，push 退出 0；`git ls-remote` 核验 main 与 peeled 标签同指该提交。GitHub Release Echo 2.8.26 为 Latest，唯一附件 `Echo-v2.8.26.apk`，GitHub digest `sha256:154aa64a…c9dc` 与本机一致；`gh release download` 复核 25,489,177 字节、SHA256 一致，正文与 `release-notes/latest.md` 一致（仅平台尾部换行）。按策略仅撤下远端旧 v2.8.25 Release / 标签，远端仅剩 v2.8.26；本机历史标签与 APK 保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 深色模式下检查首页会话标题、空状态说明、置顶 / 其他分组文字，以及历史、文件夹、创作工作室、角色与场景编辑、记忆管理、故事工作台的主标题与正文，应均为浅色且清晰可读。
- 深色 / 浅色各检查对话输入框为 22dp 圆角矩形，右上拖拽手柄与边框同心；发送、智能搜索、思考、附件按钮仍为胶囊 / 圆形。
- 切换受影响的主题预设（默认玻璃、墨白、拾页、棉纸、札记、声呐、构型）确认无新的文字对比度回归。

## 2026-11-01 · 2.8.25 备份导入容错与宽屏内容列适配（已发布）

基线 `main/33f6cbd`；版本 2.8.25/211；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。

问题一：2.8.24 上线流式恢复后，同一份 ZIP 备份提示“备份关联缺失”而无法导入。根因是数据本身含失效引用——删除 API 配置只删除配置行，`api_usage_stats.apiConfigId`、`selected_models.apiConfigId`、`conversations.folderId` 等列没有外键约束，旧行保留悬空 ID；导出原样写出，导入的严格引用校验据此中止整单。更早版本在 OOM 阶段崩溃，从未执行到该校验，所以问题在 2.8.24 才显形。

问题二：主页面内容列缺少最大宽度，平板与模拟器上整行拉伸。

临时实施方案：
- 恢复侧：严格校验优先；仅当失败信息以“备份关联缺失”开头时，在同一事务回滚后以 `tolerant` 重试一次。容错模式下按 `PRAGMA table_info` 判定列可空性：可空列置空并计数，NOT NULL 列的派生行（使用统计、已选模型、分支等）跳过并计数；成功后由 `RestoreReport.describe()` 在提示中列出清理数量与最多三个字段。`conversations.apiConfigId` 仍要求本机存在可用 API；注入关联仍严格校验；结构与必需引用损坏仍失败并回滚。
- 布局侧：新增 `ui/components/EchoAdaptiveLayout.kt`（窗口分级 <600 / 600–839 / ≥840dp + `echoContentInsetFor` 纯函数与 `echoContentInset` 组合函数）。设置页 12dp 基准、首页 / 历史 / 文件夹 16dp 基准，内容列 ≤720dp；聊天消息列与输入栏共用 900dp 内容列（`ChatInputBar` 新增 `horizontalInset` 参数）。弹窗宽度上限、气泡 720dp 限制、≥720dp 故事侧栏均未改动。

新增回归 4 项：
- 悬空可空引用（`conversations.folderId=999`）：严格模式整单回滚且本地数据不变；容错模式置空、`clearedRefs=1`、会话与消息保留。
- 悬空非空引用（`api_usage_stats.apiConfigId=999`）：严格模式失败；容错模式跳过该行，会话、消息与外键检查正常。
- 留白分级：411dp 保持 12dp、1280dp 得 292dp、临界 720dp 不额外留白、2000dp 仍按 720dp 居中。
- Compose 实测：宽窗口下左右留白对称，且与窗口宽度对应的内容列一致。

最终冻结验收 `20261101-104659-583`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，509.388 秒；88 套件 / 1,053 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon` 退出 0，339 秒；`Echo-v2.8.25.apk` 25,489,177 字节，SHA256 `730079c6aa1c159c08d3b3535524189db84fb210be3c87c79b2bd764f8426aad`；`com.aiassistant`、2.8.25/211、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0（v1 false / v2 true），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目 CRC 通过；DEX 字符串 31,571（新增 33 / 移除 16，新增可读中文 8 条均为容错提示与版本号）；`resources.arsc` 逐字节一致；186 张图片 CRC 全部一致。发布目录 220 文件（219 APK）→ 221 文件（220 APK），历史包名称 / 大小全部保留。

发布：提交 `9f615d0`、`b83178b`、`a8b83a3` 与 `v2.8.25` 已推送，`git ls-remote` 核验 main 与 peeled 标签一致；GitHub Release 为 Latest，唯一附件 digest 与本机一致；匿名浏览器直链在本机经本地代理返回 502（代理侧问题），改用 GitHub API 资产通道下载核验，25,489,177 字节与 SHA256 一致。按策略仅撤下远端旧 v2.8.24 Release / 标签，本机历史保留。

设备与人工走查（尚未执行；`adb devices` 无连接设备）：
- 用此前报“备份关联缺失”的备份导入，确认成功提示列出清理项，对话、消息与附件完整。
- 普通备份、单对话备份、旧版备份各导入一次，确认行为不变。
- 平板 / 模拟器检查设置、首页、历史、文件夹、聊天的内容列是否居中；手机布局与上一版一致。

## 2026-11-01 · 2.8.24 大备份导入流式恢复与预检（已发布）

基线 `main/6e9db7e`；版本 2.8.24/210；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取 `APP改进\`。

问题与根因：用户在应用宝电脑版（Androws）安装 2.8.23 后导入备份崩溃。宿主日志 `Androws.log` 三次相同 `OutOfMemoryError`（02:06:08 / 02:07:22 / 02:23:23），`Failed to allocate a 134250504 byte allocation`，`growth limit 201326592`；堆栈经 `mapping.txt` 反混淆为 `StringWriter.write → kotlin.io.readText → BackupManager.restoreBackup`，对应源码第 120 行 `snapshot.readText`。整份 `snapshot.json` 被读成单个 String，`StringWriter` 容量增至约 6710 万字符后申请 128 MB 连续内存，192 MiB 堆无法满足；后续 `JsonParser` 还会构建整棵树二次放大。写入侧 `writeFullSnapshot` 本为逐行流式，读取侧整体读入形成设计不对称；`OutOfMemoryError` 是 `Error`，`catch (Exception)` 无法兜底，故表现为崩溃而非失败提示。

临时实施方案：A 流式恢复 `restoreStream(database, openReader)`——`JsonReader` 两遍顺序读同一文件，第一遍经 `CountingReader` 只解析 `id`、`_uuid`、注入关系与 API / 标签自然键，其余 `skipValue`；第二遍逐行 `Gson.fromJson` 写入。所有 ID 先分配再写入，保证前向引用与环；会话取消 / join 保持在事务外，避免与生成协程写库死锁；身份映射按表释放。原整树 `restore()` 的默认字段补齐、引用映射、`variantGroupId`、内嵌角色 / 场景、`apiKey`、陈余行清理与外键检查抽为共享函数，两条入口语义一致；未知表按前向兼容跳过。B 预检：`guardSnapshot` 在解压前按 ZIP 中央目录未压缩大小与可用堆判定，扫描期记录单行峰值并在写入前拦截超大行；`restoreBackup` / `restoreBackupFromUri` 返回 `RestoreResult`，Snackbar 显示真实原因。

源码 / 测试范围：`utils/BackupGraphStore.kt`、`utils/BackupManager.kt`、`ui/screens/settings/SettingsSecurityAndBackupTab.kt`、`AiAssistantApp.kt`、`app/build.gradle.kts`、`BackupGraphStoreTest.kt`。不新增依赖，不改 Room schema、数据库版本、API、消息格式或备份格式；导出与单对话备份链路未改。

新增回归（3 项）：
- 约 3.3 MB 快照（1201 行，含 1.5 MB 单行正文）通过文件流连续导入两次，行数、正文、`messageCount` 与 `foreign_key_check` 一致；测试同时确定夹具超过单行缓存，且夹具单行保持在 CursorWindow 上限内（首版 6 MB 夹具在 Robolectric `SQLiteBlobTooBigException` 失败，属平台 2 MB 行上限而非产品缺陷，已改为真实可存储行宽）。
- `complete=false` 快照在写库前被拒绝（`IllegalArgumentException`），本地会话与数据不变。
- `guardSnapshot` 对空文件、超限体积、低可用堆返回原因，正常输入返回 null。

既有测试全部保留并通过：重复 ID / 重复身份、引用缺失整单回滚、旧版单对话 JSON 幂等、注入目标校验、分支 / 世界书 / 标签重映射、Room 迁移与 schema 校验。

最终冻结验收 `20261101-025055-996`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，631.915 秒；88 套件 / 1,049 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon` 退出 0，386 秒；`Echo-v2.8.24.apk` 25,489,173 字节，SHA256 `70d92de1794243970cb654246dbdebfd4d0cd1fe5c50254a215ebd17c388ad86`；`com.aiassistant`、2.8.24/210、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner 退出 0（v1 false / v2 true），证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计：446 条目 CRC 通过；DEX 字符串 31,554（新增 60 / 移除 28，新增可读中文 16 条均为预检、失败原因与版本号）；`resources.arsc` 逐字节一致；186 张图片 CRC 全部一致。发布目录 220 文件（219 APK）→ 221 文件（220 APK），历史包名称 / 大小全部保留。

发布：版本提交 `fad54d49576d0900fa6bcfa455e52cc89937f6b4` 与 `v2.8.24` 已推送，远端 main / peeled 标签核验一致；GitHub Release 为 Latest，唯一附件 digest 与匿名直链下载 SHA256 均与本机一致；按策略仅撤下远端旧 v2.8.23 Release / 标签，本机历史保留。

设备与真实导入走查（尚未执行；`adb devices` 无连接设备）：
- 用此前崩溃的大备份（约 60 MB 以上）导入，确认完成提示、对话 / 消息 / 附件数量与正文一致。
- 重启应用，确认设置、主题与 API 配置加载正常。
- 回归单对话备份、旧版备份（含 `database/` 旧格式）与普通小备份导入。
- 构造损坏文件、超大文件与不可读 URI，确认提示为具体原因且应用不退出。

## 2026-10-31 · 2.8.23 三套全场景主题与文字选择滚动优化（已发布）

基线 `main/90df051`；版本 2.8.23/209；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`deepseek.png` 保留排除，不读取 `APP改进\`。本轮只修改当前仓库。

临时实施方案：把此前仅存在于预览的三套方案转为真实共享主题契约。`EchoThemeStyle` 扩展纸材（FOLIO）、声呐网格（SonarGrid）、切角（cutCorners）、硬投影（hardShadow）与强描边；`Theme` 提供三套完整浅深 ColorScheme / Material Shapes，`Type` 提供拾页文学字体、声呐等宽标题、构型粗字重；`EchoPaperTexture` 以固定低速材质层绘制书页线或网格，不拦截输入；共享卡片、弹窗、菜单、按钮、筛选与编辑器统一读取。首页、聊天、设置自绘背景加入材质；历史、统计、文件夹经 `EchoWallpaperBackground`；创作、角色、场景、记忆、新作品页使用根主题背景与透明 Scaffold。
滚动过慢的根因是共享函数将远距离速度上限设为 88dp/s；本轮仅调整共享曲线为 48dp/s + 0.8×距离、上限 144dp/s，保留近边精确、density、50ms 帧上限、100ms 空闲释放和用户手动滚动优先。

源码 / 测试范围：`PersonalizationManager.kt`；`ui/theme/Theme.kt`、`EchoThemeStyle.kt`、`Type.kt`、`EchoPaperTexture.kt`；`MainActivity.kt`；`EchoGlassCard.kt`、`EchoHaze.kt`、`EchoControls.kt`、`EchoScrollableTextEditor.kt`、`EditorInteractionPolicy.kt`、`MarkdownText.kt`、`markdown/SyntaxHighlighter.kt`；`HomeScreen.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、`ChatMessageComponents.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`、`FolderManagerScreen.kt`、五个 `roleplay` Screen；`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`；版本配置。不新增依赖，不改 API、消息、数据库或签名配置。

主题兼容验证：
- FOLIO / SONAR / BAUHAUS 均可 sanitize 和跨 manager 持久化；旧偏好与未知值仍回退 `existing`。
- 三主题浅深色均断言正文、主操作、次操作、主 / 次 / 第三容器、错误和辅助文字对比度 ≥4.5:1；主色、背景和表面层级互不相同。
- token 测试断言拾页纸张 / 低圆角 / 文学字体、声呐网格 / 切角 / 等宽标题、构型低圆角 / 强描边 / 硬投影 / 粗字重；旧 DECKLE / COTTON 行为保持。
- Robolectric 以真实 Compose 渲染三主题×明暗的共享组件矩阵（卡片、按钮、筛选、Markdown、输入编辑器、材质背景及分区色），每张 >80 种颜色，6 张人工检查无裁切 / 重叠；临时探针与资源测试配置已移除，不为验收保留生产测试配置。
- 静态复核全部 11 个 Screen、主应用壳、共享 Dialog / Menu / Card / Button / Native editor 均消费 Material 或 `EchoGlass*` 语义；主题专属颜色用于强调，紧急 / 状态颜色仍保留可读对比。

滚动验证：旧实现契约红测 `editorSelectionScrollStep(1000,1,1/60)` 实得 1.4666667dp（88dp/s），目标 2.4dp（144dp/s）；修复后正反向、3× density、短距离、NaN、卡帧 50ms 和 30/60fps 线性通过。既有高频选区、空闲释放、手动滚动恢复和延迟回传测试均通过。

最终冻结验收 `20261031-230059-368`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，583.941 秒；88 套件 / 1,046 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning；输入哈希一致。`git diff --check` 退出 0。

Release：`assembleRelease --no-daemon --build-cache` 退出 0，454 秒。`Echo-v2.8.23.apk` 25,472,793 字节，SHA256 `0c192a5543948a34a91390c1aa4bb037b7622d45f5cd6212b8daf5b6eefa257d`；`com.aiassistant`、2.8.23/209、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug；apksigner v2 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。完整 APK 审计 446 条目 CRC，31,516 DEX 字符串 / 8,072 资源值；新增 24 条可读 DEX 字符串均关联主题 / 滚动 / 版本，隐私模式新增命中 0，新增资源字符串 0；186 张图片（179 个唯一哈希）与 2.8.22 完全一致。发布目录由 219 文件（218 APK）增加到 220 文件（219 APK），未覆盖历史包。

设备与真实接口走查（尚未执行；`adb devices` 无连接设备）：

1. 设置 → 外观 → 主题预设依次选择拾页、声呐、构型，切换系统 / 浅色 / 深色并重启，确认选择持久化；旧主题与自定义壁纸仍可组合，背景历史可恢复。
2. 首页检查标题 / 搜索 / 文件夹 / 卡片 / 新对话按钮；对话检查用户气泡、模型正文、思考、输入栏、编辑回复、选择拖柄和发送 / 队列；设置检查卡片、主题列表、筛选、下拉菜单和输入框。
3. 历史、统计、文件夹、创作、人物与世界、场景编辑、记忆管理与新作品页检查页面背景、顶栏、列表、表单、空状态和弹窗；确认声呐切角不侵入内容、构型硬投影不遮挡点击、拾页书页线不影响正文。
4. 长文本输入和模型回复编辑中各拖选至少 10 秒：近边缘应缓慢精确，向屏幕外扩展时明显快于 2.8.22 但仍连续；松手立即停止，不继续追赶远端选区；手动滚动后再次拖选仍恢复跟随，IME 组合输入和选区不被回写重置。
5. 检查自定义纯白 / 纯黑背景、浅 / 深模式和最大字体下文字对比、按钮热区、弹窗高度、输入法遮挡；真实服务商请求只做回归，预期无协议变化。

发布核验：版本提交 `9febfaf3eef17059c9d3a745aa242b0fffa99985` 与 `v2.8.23` 已推送，远端 main / peeled 标签均指向该提交；Echo v2.8.23 Release 为 Latest，唯一附件 `Echo-v2.8.23.apk`，GitHub digest 和匿名资产接口下载 SHA256 与本机一致；正文与 `release-notes/latest.md` 一致（仅平台尾随换行）。远端旧 v2.8.22 Release / 标签已撤下，本机标签和 APK 保留。无设备结果不能写成安装、启动、触控、字体或真实接口已验收。

## 2026-10-28 · 2.8.22 流式输出开关与非流式兼容（已发布）

基线 `main/f886e43`；版本 2.8.22/208；Room v37 / 20 个实体不变。本轮依据当前仓库源码处理，原未跟踪内容保留并排除，不读取历史改进归档。用户确认其他客户端也出现谷歌上游 `streamGenerateContent is not supported`，本轮不修改 API 地址、密钥、模型名称或原有配置。

临时实施方案：在“设置 → 模型失败与重试”顶部增加默认开启的全局开关，独立偏好键防止旧设置表单覆盖；对新请求生效，同一请求和重试固定输出方式。关闭后发送 `stream=false` / `Accept: application/json`，OpenAI 兼容协议不发送 `stream_options`，完整读取返回正文再复用已有正文 / 思考 / 用量处理；Anthropic 则解析完整 JSON 中的正文、思考内容块、停止原因和缓存用量。关闭时禁止摘要、命名、翻译和辅助任务的流式保底，避免后台再次触发同一限制。原有取消、消息保存、变体及统计流程保持，首个有效回复 120 秒边界不变。

源码 / 测试范围：`app/build.gradle.kts`、`PersonalizationManager.kt`、`SettingsRetryControls.kt`、`SettingsScreen.kt`、`AiRepository.kt`、`Models.kt`；领域回归位于 `RetryPreferencesTest.kt` 和 `ChatRetryRepositoryTest.kt`，覆盖偏好持久化、旧草稿不覆盖、双协议 JSON 正文 / 思考 / 用量、请求参数和响应头、模式切换、取消与辅助流式限制。数据库无迁移，消息数据格式不变。

首轮冻结验收 `20261028-112627-799` 退出 1，609.167 秒；88 套件 / 1,044 项测试中，新增非流式取消回归失败 1，其余 1,043 项通过，错误 / 跳过 0。最终 Lint 任务未完成，不能记为通过。根因是主动 `Call.cancel()` 后 OkHttp 可能以 `Socket closed` 结束，旧分类将其作为网络错误继续重试；双协议异常出口已结合本次 `Call.isCanceled()` 规范化主动取消，保留传输异常及 `FirstTokenDeadline` 超时语义，未放宽回归或断言。修复后重新冻结，最终结果见本轮验证记录。

验证与构建记录：第二轮完整 verify `20261028-113832-743` 退出 0，454.714 秒；88 套件 / 1,044 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 105 Warning，输入哈希一致。 `git diff --check` 退出 0。Release `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，Gradle 报告 8 分 20 秒；`Echo-v2.8.22.apk` 25,472,793 字节，SHA256 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`；`com.aiassistant`、2.8.22/208、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34；apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。 完整 APK 审计退出 0：446 个 ZIP 条目 CRC 全通过，31,486 条 DEX 字符串、10,624 条资源字符串、186 张图片，较 2.8.21 图片变更 0；新增 13 条记录 / 12 个唯一字符串逐条人工复核未决 0，基线 20 条既有候选复核未决 0。指定发布目录排他复制核验通过：新增包前 218 个文件（217 个 APK）名称 / 大小 / SHA256 全部保留，新增 `Echo-v2.8.22.apk` 未覆盖历史包。 版本提交 `4487fbf14ad82a1d026643fb49626add0d28d257` 与 `v2.8.22` 已推送，push 退出 0，远端版本标签已核验指向该版本提交。GitHub Release 已发布唯一附件 `Echo-v2.8.22.apk`，上传摘要及匿名下载 SHA256 均为 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`，publish 脚本退出 0，Release 正文与 `release-notes/latest.md` 一致。cleanup 退出 0，远端仅保留 v2.8.22，已撤下旧 v2.8.21 Release / 远端标签；本机历史标签和全部 APK 保留，原 218 个文件（217 个 APK）的名称 / 大小 / SHA256 均未改变。

上传前已核查完整 15 份暂存文件及提交 / 标签元数据：5 个候选均为公开链接、协议文案或 TEST-NET-1 合成测试夹具，人工复核全部通过，元数据未决 0；私有核查报告未上传。本轮发布后文档另行提交，提交与推送前须按变化后的完整候选再次核查。

设备与真实接口走查（尚未执行；当前无连接设备）：

1. 进入“设置 → 模型失败与重试”，确认默认开启，关闭后重启应用仍保留；在其他设置页保存旧草稿，不应恢复流式开关。
2. 保留原 API 地址、密钥和模型，关闭流式后重试原谷歌模型；等待完整回复返回，核对正文、思考和用量。服务商若也禁止非流式，仍需其恢复上游服务，本轮不能保证绕过所有上游限制。
3. 等待完整返回期间停止生成、切换页面再返回，检查请求可取消且不落库空助手消息；确认非流式长推理达到 120 秒时仍提示超时。
4. 重新开启流式，确认回复恢复逐步显示；生成中切换开关仅影响后续新请求，同轮重试和备用 Key 不改变模式。
5. 关闭流式后执行摘要、命名、翻译和辅助任务，检查不会再次自动发起流式请求；保持原有失败提示和数据保全。

## 2026-10-27 · 2.8.21 对话窗口层级、输入框上方挂载与思考强度卡片（已发布）

基线 `main/7e176ee`；版本 2.8.21/207；Room v37 / 20 个实体不变。未读取 `APP改进\`，原未跟踪内容保留并排除。

临时实施方案与根因：统一标准修改后，候选区父级 `weight(1f)` 默认填满 440dp 审阅额度，底部栏高度被传给消息列表的底部间距，导致窗口向页面中上方出现、正文上移并留下大块空白。本轮通过 `ChatReviewPanelStack` 固定候选区 `weight(1f, fill=false)`，状态提示紧接候选区，`ChatReviewInputLayout` 继续把审阅栈挂在输入框上方；长候选受限时只滚动正文。

思考强度窗口改为同一输入栏布局中的紧凑卡片，显示在输入框上方；最大高度 220dp，内部可滚动，删除重复解释，保留档位和滑杆；标题左侧采用 `BOT_ORB` 思考态动态图标。协议、数据库、消息格式和模型参数语义不变。

源码 / 测试：`ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`。新增 6 项 Compose/Robolectric 几何回归，覆盖短候选、长候选 440dp 上限、小屏与高输入栏、无候选、真实双候选、长时间线滚动和思考卡片定位。

验证记录：最终冻结验收 `20261027-150815-700`，verify / Gradle 退出 0，415.541 秒；88 套件 / 1,034 项测试实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 103 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，约 381 秒。候选 APK 2.8.21/207，25,472,793 字节，SHA256 `4a726ef1ee506a5292d50f92b4b38eea07933b177d05f905565f47730c2616b0`；aapt / apksigner v2 校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

设备走查（尚未执行）：打开设定与时间线捕捉，确认窗口始终贴在输入框上方，短内容不抬高对话，长内容只在正文区滚动；打开思考强度，确认简洁卡片、滑杆、动态 Bot 图标和输入框位置；小屏与键盘展开时确认输入框仍可用；返回键、关闭按钮、切换档位和真实生成流程保持正常。

完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 全通过，31,480 条 DEX 实际字符串 / 10,624 条资源字符串；16 个唯一新增字符串（17 条记录）逐项关联源码、DEX 类型 / 原型和 R8 构建结构复核，未决 0；186 张图片与已审 2.8.20 基线内容及元数据一致。排他复制退出 0，指定本机发布目录原 217 文件（216 APK）的名称 / 大小 / SHA256 保留，无覆盖或删除。 Git 提交 `0b6eeb12e2172101492c1e24b742949e27cf3647` 与 `v2.8.21` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致：Echo v2.8.21 Release。按仅保留最新版策略已撤下新仓库旧 v2.8.20 Release 与远端标签；本机标签和全部历史 APK 保留。`adb devices` 无连接设备。


## 2026-10-27 · 2.8.20 Bot 状态颜色渐变与误判修复（已发布）

基线 `main/572fcc7`；版本递增为 2.8.20/206，Room v37 / 20 个实体不变。只使用当前仓库源码，既有未跟踪目录和图片保留且排除；此前已提交的输入法重复唤起修复随包进入。

临时实施方案：暂停由主题主色直接切换到第三色，部分主题表现为黄变绿；正常解释中的错误关键词还可能触发失败色。保留主色 / 暂停色 / 错误色的状态含义，为 Bot 颜色接入约 500ms 渐变，跨流式落库交接保持当前颜色，中途重试从当前色接续；历史首次显示直接使用终态色，减弱动态即时落定。英文错误仅匹配独立错误开头，去掉冗余的全文停止 / 报错详情判错规则。

涉及 `EchoModelMark.kt`、`ChatMessageComponents.kt`、`ChatScreen.kt`、`MotionRoundTests.kt`、`ChatEnhancementsTest.kt`；新增 6 项领域回归，覆盖颜色中间帧、转向、交接、减弱动态和误判；构建配置只递增版本。影响限于模型标识颜色和错误识别，不改数据库、请求协议或用户数据格式；保留暂停 / 错误符号与姿态。颜色帧只在绘制阶段读取，避免驱动流式正文逐帧重组。

历史首次挂载直接显示终色；同轮布局切换或短暂离屏若尚未变完，则接续当前进度，不从头重播。前两轮验收分别因 Wrapper 默认缓存不可写、沙箱 Android 用户目录不可写而退出 1（0.341 秒 / 45.006 秒，均未执行测试）；本次进程设置 GRADLE_USER_HOME 并经审批使用实际本机环境后重新验收，未改源码。最终冻结验收 `20261027-132556-501`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，457.111 秒；88 套件 / 1,028 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。 Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，262.502 秒。`Echo-v2.8.20.apk`：25,472,793 字节，SHA256 `4c4a0ed4346a4441de0ab8d2412d0ec441b973c5c1377cd6dcc675b12d2b1173`；com.aiassistant、2.8.20/206、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。aapt / apksigner v2 校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上一版及项目 JKS 一致，Android Debug **非正式生产签名**。 完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 通过，31,550 条 DEX 实际字符串 / 10,624 条资源字符串、已知私人标记、签名块和图片元数据无未决项；45 个唯一新增字符串（46 条记录）逐条关联源码、DEX / R8 结构及公开构建元数据复核。186 张图片与已审 2.8.19 基线内容 / 元数据一致，changedImage 为 0。排他复制退出 0，指定本机发布目录原 216 个文件（215 APK）的名称 / 大小 / SHA256 均保留，无覆盖或删除。 Git 提交 `4062d2fd35b8a0dd18dc55c9f81db0f1b55ce319` 与 `v2.8.20` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致（历史 Release）。按仅保留最新版策略已撤下新仓库旧 v2.8.19 Release 与远端标签；本机标签和全部历史 APK 保留。未连接真机或模拟器，安装启动、真实接口及动态视觉仍需人工验收。

## 2026-10-27 · 输入法重复唤起与输入框稳定性（未发版）

基线 `main/2cbda81`，版本 2.8.19/205、Room v37 / 20 实体不变。原实现把仍有焦点的编辑器再次 `requestFocus()` 视作新输入会话，且立即 `show()`，系统收键盘后可持续失效。本轮在共享 `EchoNativeTextField` 中以可取消事务跨帧重建焦点并延迟唤起，正文 / 右上手柄复用同一入口；发送、排队、隐藏取消旧请求，按会话隔离内部状态。没有改变数据库、请求协议、文本内容或外观。

新增四项异步回归覆盖重复唤起、两段等待取消、快速连点合并、失焦 / 隐藏保护。定向测试通过，最终冻结验收 `20261027-123806-583`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，总 359.106 秒；88 套件 / 1,022 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。源码与测试清单见 UPDATE_LOG。`adb devices` 无设备，以下为待执行的设备验收，不代表已经通过：

1. 普通聊天与创作对话内反复执行“点正文 → 输入中文联想 → 返回收键盘 → 再点正文”至少十次；同样检查输入区空白、文字行尾及右上手柄，确认每次可输入，文本、光标和选区正常。
2. 收起键盘后连续快速点击正文 / 手柄；再立即发送、加入排队或拖柄隐藏输入栏，确认键盘不反弹、输入栏可恢复、草稿只在实际发送后清空。
3. 普通键盘与悬浮键盘分别拖高输入栏，再收键盘、隐藏 / 恢复、切换会话；检查高度、会话草稿、选区和滚动位置不会跨会话残留。
4. 长文本中滚动、长按选择、拖选、复制 / 粘贴、修改回复与系统提示词；确认自定义点击观察不干扰原生手势、选区或组合输入。
5. 打开思考弹窗、文件 / 图片选择器，切后台再返回；检查焦点与键盘归属、附件处理期间发送限制，以及引用 / 排队 / 停止生成。

未构建 APK、未递增版本、未操作 Release；已发布安装包不包含本轮修复。

## 2026-10-26 · 书页纸张预览重做与 Bot 状态细修（未重新发版）

上一版四套预览的差异主要停留在配色和边缘装饰，未满足毛边文库继续优化、其余三套删除重做的要求。本轮把主题差异改为纸张背景和排版：毛边文库使用短纤维暖纸和首行缩进；棉纸诗笺使用冷白长纤维和舒展留白；旧刊铅印使用细颗粒旧刊纸和紧凑铅字；墨纸夜读使用深色染纸和米白大字。删除左侧线装 / 书脊 / 活页孔作为主视觉，仍保留真实会话首页、聊天和对话设置弹窗结构。

方方 / 扁扁状态符号按体态右缘重新校准并保留画布边界；正文中引用生成器错误记录时，只有最后尾块进入错误态，避免回复结束偶现变色。标准 verify `20261026-185007-909` 退出 0，88 套件 / 1,014 项测试失败 / 错误 / 跳过均为 0，Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。浏览器检查覆盖四套纸张、三种实际页面和 390/768/1440 宽度，横向溢出 0、浏览器错误 0。未构建 APK，已发布 v2.8.18 不包含本轮源码细修。

## 2026-10-26 · 2.8.19 毛边 / 棉纸正式主题

基线 `main/75e40c4`，本轮源码版本 2.8.19/205；Room v37（20 个实体）不变，无数据库迁移。DECKLE（毛边文库）和 COTTON（棉纸诗笺）正式接入并持久化，五个旧主题保留，另外两套新纸本方案继续仅预览。源码冻结验收、Release 构建和 APK 隐私核查已通过；版本提交 `bbf04cde5d694ac97d22031b73543c6fdb45a225` 与 `v2.8.19` 已推送且远端一致，核验时无待推提交。Echo v2.8.19 Release 创建并上传唯一手动 APK，GitHub 摘要与匿名下载 SHA256 一致，publish / cleanup 均退出 0；远端仅保留 v2.8.19，本机旧标签与 215 个历史文件（214 APK）保留。 不复用旧版摘要。最终 verify `20261026-203246-800`：脚本/Gradle 退出 0，619.399 秒；88 套件 / 1,018 项测试 EXECUTED，失败/错误/跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，412 秒。 `Echo-v2.8.19.apk`：25,472,793 字节，SHA256 `2c7c49a120b438eaeaca89b89999c70f1aac9a11e5e58df97fa33936dc260cb1`；com.aiassistant、2.8.19/205、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a；aapt 与 apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。排他复制校验退出 0，原 215 个文件（214 个 APK）名称/大小/哈希保留。 APK 隐私扫描通过：446 个 ZIP 条目 CRC 全通过，31,534 条 DEX 实际字符串、10,624 条资源字符串、已知私人标记、签名块与图片元数据扫描未决 0；新增可读字符串已逐条关联主题/纹理/组件源码人工审阅，186 张图片与 2.8.18 基线内容和元数据一致。

临时实施方案：上一轮纸本预览的质感主要停留在配色和装饰，正式 App 没有共享的纸纹、字体和段落排版层。本轮新增固定种子 `EchoPaperTexture`，生成半透明噪点与短 / 长纤维缓存 Shader，并在文字下方绘制；`Theme` / `EchoThemeStyle` / `Type` 统一浅深色、文学字体、纸本行距 / 字距 / 低圆角；首页、聊天、设置和共享卡片 / 面板 / 对话框接入同一纹理入口；设置持久化放在 `PersonalizationManager`；`MarkdownText` 只调整普通段落，列表、代码、表格、引用 / 原文字保持原布局。前轮 Bot 符号右移与颜色引用误判修复随本轮进包。

影响文件：`app/build.gradle.kts`；`app/src/main/java/com/aiassistant/ui/theme/EchoPaperTexture.kt`、`Theme.kt`、`EchoThemeStyle.kt`、`Type.kt`；`HomeScreen.kt`、`ChatScreen.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`；`EchoGlassCard.kt`、`EchoHaze.kt`、`MarkdownText.kt`、`PersonalizationManager.kt`；`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt` 等回归测试。

人工走查重点：

1. 在设置中切换 DECKLE / COTTON、浅色 / 深色和五个旧主题，重启后确认选择持久化，另外两套纸本只出现在预览位置。
2. 在首页、聊天、设置以及共享卡片 / 面板 / 对话框检查纸纹连续性、文字对比度和层级；点击、滚动、文本选择、输入框和弹窗按钮不应被纹理拦截。
3. 对普通 Markdown 段落检查毛边 2em 首行缩进和棉纸 5dp 段距；列表、代码块、表格、引用 / 原文字保持旧结构，不被统一首行缩进污染。
4. 检查文学字体、行距、字距、低圆角平面以及大 / 小屏布局；切换深色时纹理噪点透明度和前景对比仍可读。
5. 回归方方 / 扁扁 Bot 右上符号右移、主题颜色引用和成功回复不误判错误色。

验证边界：完整 verify、Release、隐私、Git 和 Release 已核验；未连接真机或模拟器，浏览器预览 / 自动测试 / 构建成功不能替代设备视觉、触控、键盘和真实接口验收。

以下为历史版本与阶段验收记录，不代表本轮结果。

## 2026-10-26 · 2.8.18 聊天交互与 Bot 状态修复

基线 `main/ba0d4e4`，本轮已发布版本 2.8.18/204；Room v37（20 个实体）不变，无数据库迁移。完整源码验收、Release 构建、产物 / 签名和 APK 隐私核查通过，版本与标签已推送，Release 附件及匿名下载核验完成；历史版本的通过数字不作为本轮结果。

临时实施方案：按钮固定宽度和空尾图标占位造成搜索变宽偏左；恢复搜索自然宽度，思考只匹配其窄尺寸。思考窗口恢复原胶囊滑块并把档位名称改为无框文字，`Default` 去掉附加中文。候选窗口去掉强制填满的高度约束，保留内容高度上限和内部滚动。编辑器区分旧值回传与外部替换，保留输入法的选区 / 组合输入，完善再次点击唤起并降低拖选速度。Bot 新增闭眼和摇头 `><` 动作，按身体与整个胶囊中心对齐；折叠胶囊仅测量可见文字宽度。

涉及文件：`app/build.gradle.kts`；`app/src/main/java/com/aiassistant/domain/model/ReasoningControls.kt`；`app/src/main/java/com/aiassistant/ui/components/EchoModelMark.kt`、`ExpressiveBotMotion.kt`、`EchoNativeTextField.kt`、`EchoScrollableTextEditor.kt`、`EditorInteractionPolicy.kt`；`app/src/main/java/com/aiassistant/ui/screens/chat/ChatInputComponents.kt`、`ChatMessageComponents.kt`、`ChatPendingReviewPanels.kt`；`app/src/test/java/com/aiassistant/MotionRoundTests.kt`、`ReasoningControlsTest.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`。另同步 `design/book-theme-preview/bot-motion.js` 和 `bot-preview/` 的脚本、说明与合成图。纸本主题仅预览，未应用；API 请求与用户数据格式不变。

最终冻结验收 `20261026-141333-381`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，290.776 秒；88 套件 / 1,013 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致；`git diff --check` 退出 0。浏览器参数重建预览完成 4 种宽度与 37 帧过渡检查，错误 0，不等同 Android 设备画面验收。

Release `assembleRelease --no-daemon --build-cache` 退出 0，391.35 秒；`Echo-v2.8.18.apk` 为 25,472,501 字节，SHA256 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491`。aapt 退出 0：`com.aiassistant`、2.8.18/204、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与项目 JKS / 旧包一致，Android Debug **非正式生产签名**。指定目录排他复制退出 0，原 214 文件（213 APK）名称、大小及 SHA256 均未变，未覆盖或删除历史文件。

APK 隐私核查通过：完整 446 个 ZIP 条目 CRC、31,512 条 DEX 实际字符串、10,617 条资源字符串、已知私人标记、签名块和图片元数据扫描未决 0；新增结构性标识符分类后，203 条可读项已逐条人工关联 UI / 依赖源码审阅，无用户数据或凭据。186 张图片与已审基线内容 / 元数据一致，changedImage 为 0。未知混淆私人值、设备数据及平台缓存不在保证范围；提交 / 上传文件与元数据仍须单独核查。

收敛过程：首轮测试编译存在当前 Compose API 不匹配，修正调用并补齐 Robolectric 环境；对像素测试调整取样窗口、隔离符号层，实际修复小尺寸闭眼线条可见性。未删除测试、未放宽像素阈值，修改后重新冻结完成上述全量验收。

人工设备走查：

1. 在普通字号与较大字号下切换思考档位，核对思考按钮外部尺寸与原智能搜索一致、搜索文字居中，`Default` 没有附加“默认”。
2. 打开强度窗口，分别拖动滑块和点击首尾档位，确认吸附、名称位置与所选值一致；无档位外框，大字体时可横向查看且名称不重叠。
3. 分别生成短设定、短时间线和多条长候选，核对短内容窗口自然收缩，长内容到达上限后只滚动正文，标题与操作可用；打开键盘并切换候选，草稿和滚动位置保留。
4. 在聊天输入、修改回复、系统提示词等区域执行中文联想输入、成对标点和连续编辑，移动选区后继续输入；按返回关闭键盘后再次点击，点击空白区域及右上调整热区，确认光标和输入法正常。不以单个符号补丁代替整条输入链路检查。
5. 长按选择后向下拖动手柄，让原本隐藏的文字逐步进入视口；向上拖回并松手，确认速度适中、选区跟随且不继续快速滚动。
6. 对圆圆、方方、扁扁及旧 Bot 样式分别从连接 / 思考 / 回复触发暂停和错误，确认闭眼收势、摇头及 `><` 眼睛；重进历史、开启减弱动态后仍能区分两类终止状态。
7. 比较单行与多行展开胶囊、有 / 无思考内容、有 / 无思考 Token 的回复，确认 Bot 本体中心和整个胶囊中心同高，状态符号放大不挪动本体，短文字右侧无多余空白。

用户截图仅作为本机定位参考，未复制或上传到仓库；预览及自动测试使用合成内容。未连接真机或模拟器，自动回归、浏览器参数预览、Canvas 绘制和 APK 构建都不能写成设备安装启动、键盘 / 触控、实时动画或真实接口已验收。任何后续提交 / 上传仍须重新核查完整候选、元数据及附件，不把此前核验自动扩展到新内容。

发布核验：版本提交 `1e16b10028c412bc01912c374b83034451f4b268` 与 `v2.8.18` 已推送并和远端一致，核验时无待推提交。v2.8.18 Release 创建、唯一手动 APK 附件上传及匿名下载核验完成，发布退出 0；GitHub 摘要、匿名下载 SHA256 和本机 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491` 一致。旧版处理退出 0，仅撤下新仓库旧 v2.8.16 Release，删除远端 v2.8.16 / v2.8.17 版本标签，远端仅 v2.8.18；本机旧标签和全部历史 APK 保留。本次发布结果收尾仅改六份维护文档，独立核查后提交，不修改已冻结的公开发布说明，不新建 / 移动版本标签，也不重复编译。

以下为历史版本与阶段验收记录，不代表本轮结果。

## 2026-10-26 · 2.8.17 Bot 动画与纸本装帧预览发版

基线 `main/ba7d6fd`；版本递增到 2.8.17/203，Room v37 / 20 个实体不变。用户明确要求构建，按发布流程完成 Release APK、签名、SHA256、隐私和远端核验。

根因与实施：新暂停 / 错误状态此前只在终止时直接显示静态符号，扁扁的宽体也沿用统一 x 坐标，造成动画完成度不足和符号靠左。本轮为活动状态到终止状态增加 520ms 渐入，末帧稳定；按 BOT_WIDE 单独校准右上锚点与信号弧尺寸，加入中间帧、边界、终止可见性和小尺寸像素断言。主题预览保留真实页面骨架，毛边文库继续增强纸边 / 叠页 / 书眉，其他三套重做为线装、活页、布面精装材料。

验证：最终 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 退出 0，记录 `20261025-235531-637`，321.196 秒；88 套件 / 1,007 项完整单测实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致；Release `assembleRelease --no-daemon --build-cache` 退出 0。APK `Echo-v2.8.17.apk` 为 25,456,117 字节，SHA256 `72bd79b22e3e6016b36b89eb83a64c3b85eb02b2be3049fa6daf89bf6dee45e9`，`apksigner verify` v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug 非正式生产签名。完整 APK CRC / 元数据 / DEX 与资源隐私扫描、人工审阅和发布目录排他复制通过。

Git：版本提交与文档提交将在本轮合并后推送；远端 main、版本标签和 GitHub Release 附件须以最终核验结果为准。未连接设备，不能把 APK 构建或浏览器预览写成安装启动、触控、键盘和真实接口验收。

## 2026-10-25 · 思考 / 文本选择 / 弹窗 / 滚动与 Bot 预览完善

基线 `main/ba7d6fd`，只处理本次需求，未构建 APK；版本 2.8.16/202、Room v37 / 20 实体不变。

- 候选设定 / 时间线：展开区域填满实际分配视口，标题和操作区保持固定，正文通过各候选独立 ScrollState 滚动；IME 空间由 `ChatReviewInputLayout` 真实测量。
- Default：`ReasoningControls` 将 Default（默认）作为独立的服务端默认语义，省略可选 effort；Anthropic 等明确预算契约不提供 Default。输入思考按钮与智能搜索统一固定尺寸，强度选择使用有 8dp 间距和最小 72×40dp 的 FilterChip。
- 文本选择：BasicTextField2 / TextFieldState 统一 ChatInput 和 `EchoScrollableTextEditor`，移除外层滚动与自定义光标可见性门禁；工具栏使用 root→window 坐标、动态边界和横向滚动，复制 / 粘贴 / 引用语义保留。
- 弹窗 / 模型：`EchoDialogLayout` 统一安全区、边距、Standard 480dp / Expanded 640dp 和 90% 最大高度；模型下拉、首页 API 配置、通用模型选择使用同一 24dp 当前圆点指示器。
- Bot：新增独立浏览器动作预览，连接、思考、回复、完成、主动暂停、连接 / 回复出错、待机均可切换；暂停 / 错误 / 恢复序列生成 33 个过渡帧和 GIF，终止状态不闪烁。
- 纸本主题：在真实会话首页 / 普通聊天 / 对话设置弹窗结构上重新制作毛边叠页、线装针脚、活页手札、布面压金，避免只换配色；新增 `materials.css` 和七张更新图，主题未应用。

最终验收：标准 verify `20261025-213354-276` 退出 0，340.69 秒；88 套件 / 1,006 项单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。定向 ReasoningControls / UiPolishRegression / ChatRetryRepository 共 85 项通过，BasicTextField2 编译通过。Playwright 真实页面预览 15 组布局 / 17 组交互通过；Bot 预览四种宽度、终止符号和过渡帧检查通过，浏览器错误 0。无设备，拖柄、键盘、触控和动态视觉仍需人工验收。

## 2026-10-25 · 纸本主题预览与实际页面对齐

基线 `48eece4`；本次是预览校正，未修改 Android 源码、应用主题、版本和数据库，未构建 APK。上一版引入了 App 不存在的目录 / 阅读页面与页码，已在原预览路径重做，旧链接直接看到新图。

临时方案与影响面：以实际 Kotlin 组件为依据，三名 Agent 分别核对首页、聊天和设置结构，四套纸本方案只改变颜色、纸纹和阅读样式。六个预览源文件分为页面模板、交互控制和材质样式，重生成七张截图；五份现有文档更新记录，不增加常驻方案文档。

- 首页对应 HomeScreen / HomePresentationComponents / EchoAppShell：ECHO、搜索、文件夹、新对话、条件最近故事、真实会话卡片和会话 / 创作 / 统计 / 设置底栏。卡片没有虚构摘要、日期或页码。
- 普通聊天对应 ChatScreen / ChatMessageComponents / ChatInputComponents：返回、标题、上下文用量、对话设置，右侧用户气泡、Bot 与思考状态、全宽回复和双层输入区；详情页不显示根导航。
- 设置对应 ChatSettingsDialogs：叠加聊天的三页签弹窗，保留模型与生成 / 提示与记忆 / 外观与模式，以及固定取消 / 保存。默认头像采用已跟踪资源；提示词、触发语和上下文草稿切页不丢。
- 样稿条件：聚焦对话首页、存在合成最近故事；普通聊天关闭模型头像、选择圆圆 Bot、显示思考胶囊，并开启普通对话应用阅读字体。预览工具置于手机外，未覆盖的真实功能仅说明，不模拟错误跳转或真实 API 请求。

验证：四个 JS node --check 与 git diff --check 退出 0；Playwright 15 组布局 / 17 组交互检查通过，错误 0；七图与窄屏截图已人工检查。最终 verify `20261025-203849-905` 脚本 / Gradle 退出 0，13.885 秒、输入哈希一致；Android 输入与基线一致，编译、88 套件 / 1000 项单测及 Lint 分析 UP-TO-DATE，沿用此前实际执行的完整验收。Lint 0 Error / 102 Warning；不将缓存复用写成本轮重跑单测。完整候选内容、PNG CRC / 元数据及上传元数据审核后提交；本机报告不公开。未安装运行或连接设备，本次图为浏览器源码重建样稿。

## 2026-10-25 · 纸本主题预览、Bot 状态、API 配置与候选滚动（未发版）

本次基线 `main/da5e8e8`，直接修改当前仓库；保留原未跟踪素材，版本 2.8.16/202、Room v37 / 20 实体不变，未构建 APK。

临时实施方案与根因：纸本主题独立产出四套 HTML/CSS/JS 样稿，等待选定后接入；Bot 原先把暂停和错误都映射为 Neutral，改为独立持久状态并放大符号；多 Key 调度已有策略但没有总开关，在原偏好存储及调度器加入关闭路径；模型发现只展示本次前 60 项，改为完整懒加载列表并比较当前成功清单；候选面板重复扣除键盘高度且共用 ScrollState，改为按实际输入测量、固定标题操作和独立正文滚动，提供全屏兜底。

影响面：主题文件位于 `design/book-theme-preview/`，不更改 App 主题；Bot 修改 `EchoModelMark.kt`、`ExpressiveBotMotion.kt`、`GenerationUiState.kt`、`ChatMessageComponents.kt` 与外观预览；API 修改 `ApiKeyRotationSettings.kt`、`ApiKeyRotationManager.kt`、两个配置组件及 `AiRepository.kt` 的模型清单解析；滚动修改 `ChatScreen.kt` 并新增 `ChatPendingReviewPanels.kt`。在既有五个领域测试中新增 12 项回归，不改数据库、网络协议或版本号。

最终冻结验收 `20261025-182554-240`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，294.672 秒；编译通过，88 套件 / 1000 项完整单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入前后哈希一致，`git diff --check` 退出 0。

本次功能提交 `86614d9f63fd9e0f94a7c6dff6eb734c87d740ad` 已推送至 main；`git push --no-follow-tags origin HEAD:main` 与 `git ls-remote origin refs/heads/main` 均退出 0，远端与本机提交一致、无待推提交。提交前完整 32 个候选文件（含七张合成预览图）及待推提交 / 元数据核查通过，未决 0；原未跟踪素材保留。本条为功能提交后的纯文档收尾，不改验收源码、不新建版本标签或 Release。

首轮完整验收 `20261025-180121-339` 退出 1（383.863 秒）：原有 Bot 渲染测试的 when 未穷举新增终止状态，测试编译失败、单测未执行；补齐分支并扩展七状态 / 四尺寸原生绘制覆盖。第二轮 `20261025-181128-741` 退出 1（418.326 秒）：1000 项单测实际执行，1 项发现方形 Bot 思考符号碰到旋转身体；调整几何间距，保留原不遮挡、画布边界与像素健康断言。失败轮不计通过，修复后先定向验证再重新冻结完整验收，未删除测试或缩短真实等待。 定向 `testDebugUnitTest --tests com.aiassistant.MotionRoundTests --tests com.aiassistant.RetryPreferencesTest --no-daemon --build-cache`（本机可写缓存）退出 0，Gradle 2 分 29 秒；2 套件 / 61 项，失败 / 错误 / 跳过均 0。

浏览器：五种宽度（360 / 390 / 768 / 1280 / 1600）与三个页面共 15 组布局检查通过，纸纹开关、主题放大切换、输入纯文本转义检查通过，浏览器错误 0；七张预览图已生成，减弱动态下重新截图以避开过渡帧。初次窄屏检查发现装帧示意图溢出，已修复后重测通过。图中全为合成内容，PNG CRC 与元数据检查通过。

设备走查待办：

1. 外观设置预览七种 Bot 状态；连接、输出、主动暂停及错误分别触发，确认右上符号可辨、历史终止状态保留、恢复输出后状态清除，系统减弱动态仍可读。
2. 两个 Key 下保存轮询关闭，首 Key 失败也不得切至第二个；重新打开可恢复策略。相同地址与协议共用该开关，原有完整备份不包含独立轮询策略。
3. 获取模型列表后检查旧缺失模型置顶、已添加 / 移除、搜索与超过 60 项滚动；失败响应不得误标，移除默认模型后保存重开确认不复活。
4. 触发设定与时间线双候选，切换、编辑、滚动、弹键盘，确认两份草稿及位置独立，标题和操作固定；新候选重置位置，关闭和全屏不串候选。
5. 在小屏、横屏和大字体下检查底部空间。大键盘可能耗尽正文视口，需要收起键盘或进入全屏；未连接设备，不能将编译或网页样稿检查视为手机视觉、触控、安装与启动验证。

隐私：候选完整文件、名称及七张合成预览图和 PNG 元数据经自动扫描与人工复核；本机报告位于被忽略的构建报告目录，不纳入提交。提交前绑定暂存区哈希，推送前核对待推历史和维护者元数据；通用扫描对未知混淆内容不作绝对保证。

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

---

# Echo 2.8.15 启动 ICU 正则紧急修复走查（2026-10-19，构建与发布完成）

用户反馈更新 v2.8.14 后无法启动。本轮延续原 APK 构建授权，目标发布版本为 2.8.15/201，以核验同签名覆盖升级条件的修复包交付。基线为当前仓库 main/`862c250`，原有未跟踪素材保留并排除；Room v37/20 实体不变，不读取历史改进归档。

根因证据：`AiAssistantApp.onCreate` 创建 `PersonalizationManager` 时立即创建 `ApiKeyRotationManager`，静态字段在首页出现前编译 HTTP 状态正则。原字符类 `[:(]` 与后续字符类组合在 ICU 中被误读为 POSIX 属性；两路独立原生 ICU 72.1 对完整实际表达式编译均返回 `U_REGEX_PROPERTY_SYNTAX`，且原发布 APK 内确认存在同一表达式。桌面 JVM 正则编译接受该写法，原发布 971 项通过没有覆盖此 Android 平台差异。尚未取得用户设备异常堆栈，原生 ICU 复现不是用户手机现场日志。

临时实施方案与实际范围：只在 `ApiKeyRotationManager.kt` 将字符类等价重排为 `[(:]`，恢复 ICU 完整编译，保持 HTTP/HTTP error/中英文括号和中文错误格式的 Key 状态分类。在既有 `NetworkAndKeyStabilityTest.kt` 新增两项回归：反射读取实际三个启动正则，经已有 ICU4J `UnicodeRegex.fix` 的字符集解析后编译 JVM 表达式；验证 HTTP 与中文状态变体会按原规则记录 Key 失败，普通 400/404/422、无状态码与 4010 不污染健康记录。ICU4J 字符集解析回归与原生 ICU 完整表达式编译分开核验，不将前者称为 Android 设备测试。

定向验证：原生 ICU 的原表达式失败及修复表达式通过已核查；升版前定向 `NetworkAndKeyStabilityTest` 的 Gradle 退出 0，48 项测试、失败/错误/跳过 0，XML 测试时间 1.755 秒、Gradle 5m7s。

升版后最终冻结验收 `20261019-232631-568`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 脚本/Gradle 退出 0，总 463.559 秒；compileDebugKotlin、testDebugUnitTest、lintDebug 均实际执行，88 套件/973 项完整单测，失败/错误/跳过 0，测试任务 121.46 秒；实读 Lint XML 为 0 Error/102 Warning，`inputsChangedDuringRun=false`，`git diff --check` 退出 0。源码、测试及构建配置冻结后未改，后续不重复完整源码验收。

Release 与产物：`assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，268.984 秒；本机元数据、全部 ZIP CRC 与 apksigner 核验脚本退出 0。唯一安装包 `Echo-v2.8.15.apk` 为 25,406,965 字节、446 条目，com.aiassistant、2.8.15/201、min26/target34/compile34、arm64-v8a、不可 debug；SHA256 `7ded47f990e91a9824f60847ac60797c8e876585eda4b5b0fd36f046878825d4`。v2 签名通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与 v2.8.14 及项目 JKS 一致，Android Debug **非正式生产签名**；applicationId/签名一致且 versionCode 更高，满足保留数据覆盖升级条件，不代表设备安装启动已验证。

APK 内容隐私：自动扫描、人工差异和最终 manual 证据链审核均退出 0；检查全部 446 条目、31,183 个 DEX/10,617 个资源字符串。288 候选由 27 个已审精确串及 261 个完整未变条目继承，未决 0；新增 5 个唯一串/6 条记录逐项人工阅读，未见私人值。186 张图片内容、尺寸与元数据全部一致。解压变化仅 Manifest、DEX、VCS textproto、baseline.prof 共 4 项，无新增或删除条目；baseline.prof 已做完整字节、ASCII/UTF-16 与已知私人值扫描，未作专有语义解码。自动/人工报告 SHA 链已绑定，不保证任意未知或加密私人值绝对不存在。

最终 APK DEX 专项退出 0：原故障表达式在全部 DEX 中为 0、修复表达式为 1；目标 `<clinit>` 按指令边界准确加载修复表达式 1 处。提取后的完整表达式在原生 ICU 72.1 编译通过，12 项分类案例全部通过，source/APK/mapping 前后字节一致。该产物核查与 ICU4J 字符集回归、原生 ICU 完整编译分开记录，不作为设备启动结果。

指定目录排他复制退出 0，唯一新增 `Echo-v2.8.15.apk`，源/副本 SHA256 一致，副本签名核验退出 0；原有 211 个文件（210 APK）名称、大小和 SHA256 全部不变，现 212 个文件（211 APK），没有覆盖或删除历史安装包。

Git 核验：完整候选、暂存与版本提交的 10 文件隐私扫描均退出 0，89 匹配精确继承已审证据，未决 0；完整 blob 与人工报告一致，公共提交与标签元数据复核通过，差异检查退出 0。版本提交 `1ae2cd4e787114910eabbf63762910145d0debc5` 和 annotated `v2.8.15` 原子推送退出 0，标签对象 `2d81373810a2f40c7ceb3fc44a9762a92caf000f`，`git ls-remote` 核对 main、标签对象及解引用一致。

公开发布：v2.8.15 Release 发布脚本退出 0（Release 417475783），唯一手动附件 `Echo-v2.8.15.apk`（资产 656709642），25,406,965 字节。GitHub API digest 及匿名公开下载 SHA256 均为 `7ded47f990e91a9824f60847ac60797c8e876585eda4b5b0fd36f046878825d4`，与本机一致。再次匿名核验新版成功后，仅撤下新仓库远端 v2.8.14 Release/版本标签，清理退出 0；清理后独立复核退出 0，远端 Release/版本标签仅余 v2.8.15，唯一附件及匿名下载哈希一致。本机历史 APK 和旧标签全部保留，未操作旧仓库。

安装包与用户数据边界：`Echo-v2.8.15.apk` 的同签名覆盖升级条件及公开下载已核验，不能声称用户手机已更新或恢复。没有设备安装、启动、动态视觉或触控验收；无需卸载或清除应用数据。修复不改数据库、迁移、用户聊天或 Key 设置；所有本机历史安装包保留。v2.8.15 公开说明保持冻结，与版本提交及 Release 正文一致；发布后六份维护文档另行隐私审核和提交，不改写既有版本提交或移动版本标签，不重复 Gradle。

---

# Echo 2.8.14 发布走查（2026-10-19，构建与发布完成）

用户明确要求构建 APK。本轮将 `5d93d8b` 的自动时间线/多 Key 调度和 `d99d3c3` 的删除上下文/恢复暂停修复构建为 2.8.14/200；Room v37/20 实体不变。来源仅当前 chat-Echo，不同步旧项目、不读取历史改进归档。保留既有未跟踪素材，唯一新增安装包名为 `Echo-v2.8.14.apk`，历史安装包不得覆盖或删除。

临时实施方案：仅递增 `app/build.gradle.kts`，冻结后完整编译、单测、Lint，再独立构建 Release，核验版本/架构/签名/ZIP/隐私与 SHA256；在指定发布目录排他复制后审核完整 Git 候选、提交/标签元数据并推送，唯一最新版 APK 上传后独立匿名下载复核。每一步按真实结果记录，发布后文档收尾不移动版本标签。

功能走查：自动增量事件通常 20～72 字、整条上限 96 字，UPDATE 合并后仍遵守预算；精简失败保留原节点，已有确认历史和手工梳理不追溯裁剪。API 密钥页提供三种顺序与失败降权、冷却阈值/时长/递增上限、失败记录重置、成功清零和单 Key 探测；默认首次失败冷却 300 秒、递增上限 3600 秒、距上次失败 86400 秒重置、成功清零、全部冷却直接提示。地址/协议共享健康记录，跨请求和重启保留。

数据与状态走查：删除以当前数据库消息及明确来源为准，清理注入投影、旧摘要及关联普通/角色记忆，方向快照失效时要求重发；副本来源重绑、人工改写解除来源。备用 Key 返回正文/思考后清即时错误，历史独立保留；停止统一中性状态，只保留真实输出，不拼诊断、不重复保存/计量。动态横幅的局部背景和内容同步退出，旧轮回调不覆盖新轮。独立手工记忆、既有时间线和世界书不做语义追删，无法撤回此前已发给服务端的上下文。

升版后源码验收：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 记录 `20261019-203850-946`，脚本/Gradle 退出 0，总 486.819 秒；编译、88 套件/971 项完整单测及 Lint 实际执行，失败/错误/跳过 0，测试 108.85 秒，Lint 0 Error/102 Warning，`inputsChangedDuringRun=false`。`-RerunTests` 仅强制测试任务重跑；通过后只执行独立 Release 构建与文档/Git 收尾，不重复完整源码验收。

本机构建与产物：`assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，用时 264.873 秒（Gradle 显示 4m24s）。元数据、全部 ZIP CRC 与 apksigner 核验脚本退出 0；APK 为 com.aiassistant、2.8.14/200、min26/target34/compile34、arm64-v8a、不可 debug，25,406,961 字节/446 个条目。SHA256 `1c43351c83ce1ec6eb956e60fc189cb317c01bc6f05c0a43b8c961d3f88c4780`；v2 签名通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版 APK 及项目 JKS 一致，Android Debug **非正式生产签名**。

APK 内容隐私：完整扫描及差异提取退出 0，检查 31,183 个 DEX/10,617 个资源字符串、全部 ZIP 内容与元数据；288 个模式候选全部精确继承有效 2.8.13 证据，未决 0。新增 317 个唯一字符串/318 条记录逐项人工阅读，未发现私人值；186 张图片内容、尺寸与元数据一致、变化 0。5 个变化 ZIP 条目均为产物元数据/DEX，未见私人路径。自动、人工和基线报告的 SHA 链已绑定；不保证任意未知、加密或混淆私人值绝对不存在。

指定目录排他复制脚本退出 0，新增唯一 `Echo-v2.8.14.apk`，源/副本 SHA256 一致；原有 210 个文件（209 APK）的名称、大小和 SHA256 全部不变，现 211 个文件（210 APK）。没有覆盖或删除历史安装包。

Git 核验：完整 8 个版本候选、暂存与提交全文隐私扫描退出 0，24 个匹配均继承已审基线、未决 0；完整 blob 与审核候选一致，公共提交/标签元数据及独立人工复核通过。版本提交 `3d20b0376575649063f1a16d46f73497c3181367` 与 annotated `v2.8.14` 推送退出 0，标签对象 `68fcb34278a5383bd97564eb8b020bf009c25c07`，`git ls-remote` 确认 main、标签对象及解引用一致。私人材料、原未跟踪素材、配置/密钥、缓存/日志和构建产物不进入 Git。

公开发布：v2.8.14 Release 发布脚本退出 0，唯一手动附件为 `Echo-v2.8.14.apk`，25,406,961 字节；GitHub 摘要与匿名公开下载 SHA256 均为 `1c43351c83ce1ec6eb956e60fc189cb317c01bc6f05c0a43b8c961d3f88c4780`，与本机一致。再次匿名校验当前版成功后，仅撤下新仓库远端 v2.8.13 Release/版本标签，清理退出 0；清理后独立复核退出 0，远端 Release/版本标签仅余 v2.8.14，唯一附件和匿名下载哈希一致。本机所有历史 APK 和旧标签保留，未操作旧仓库。

发布后维护：最新版公开说明在版本提交前定稿并保持冻结，之后只收尾其他六份维护文档。文档候选及后续提交/元数据另行完整隐私核查后推送，最终 main 结果在交付核验；不移动标签、不改写版本提交、不重复 Gradle。

设备与真实接口待验收：备份后检查连续剧情候选的字数、事实与并发修改保护；用合成测试 Key 检查跨请求冷却、重启保留与恢复；删除来源后继续发送并核对上下文，分别验证无 token/仅思考/部分正文暂停、备用 Key 恢复及顶部提示退出。当前没有真机/模拟器安装、启动、触控、动态视觉或用户真实 API 请求结果，合成 HTTP 和本机构建不能代替现场验收。

---

# 删除上下文与恢复生成走查（2026-10-19，源码更新，未构建 APK）

本轮处理五项补充需求：删除输入/输出仍进入上下文、错误提示背景残留、备用 Key 成功后的思考被错误覆盖、暂停将正常正文染红，以及停止提示重复。来源仅当前 chat-Echo/main/5d93d8b，不同步旧项目、不读取历史改进归档；保留原未跟踪素材，版本 2.8.13/199、Room v37/20 实体不变，没有构建 APK、创建标签或操作 Release。

临时实施方案及逐项落地：

1. 删除读取当前数据库行，事务清理被删消息关联的普通/角色记忆、重建隐藏投影；实际上下文从存活输入重建，不信任历史缓存。旧孤立来源过滤、过期提炼候选拒存；方向快照记录所有来源（包括已摘要部分），重试及 HTTP 前检验，变化后要求重新发送。保留存活变体回退，不批量删除整组。
2. 两类动态横幅的可见状态移到消息条件外，退出保留文本，局部 Surface 背景/边框/正文同步退出；不再向共享 Haze 登记瞬态区域，不用延时清除任务覆盖新提示。
3. 非空正文/思考 token 统一清即时错误和重连提示；Key 尝试历史独立保留，真实思考不再被旧失败状态盖住。
4. 暂停只保存真实正文和思考，停止状态中性。完成/暂停/错误共用保存权，取消前冻结缓冲；成功统计写入后取消不再补一条记录。旧连接 UI 回写在 Main 再核验会话身份，避免新轮被晚到回调覆盖。
5. 统一“生成已停止”，无正文只展示一次；部分正文的停止尾标及旧诊断仅在展示层隐藏，原文仍可复制。新旧纯停止占位均不进入模型历史，停止不触发成功动画。

关联数据保护：复制/分支把普通及角色记忆的来源映射到副本消息，未复制的显式来源不克隆，手工空来源保留；删除原会话不误删副本。全局、会话、角色记忆的正文被人工改写后解除原来源；无变化保存、置顶和开关仍保留来源关联。无来源的人工记忆及已确认时间线没有可核对来源，不追溯批量清理。

最终冻结验收 `20261019-202502-349`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，总 397.657 秒；compileDebugKotlin 实际执行 113.70 秒，testDebugUnitTest 实际执行 109.38 秒，88 套件/971 项（本轮新增 16 项）全部通过，失败/错误/跳过 0；lintDebug 实际执行完成，XML 为 0 Error/102 Warning，输入哈希一致，必需任务无缺失；`git diff --check` 退出 0。通过后只修改维护文档和 Git，不重跑 Gradle。

回归包括双协议真实合成 HTTP payload、删除单个变体/注入输入/批量删除、孤立记忆读取兜底、提炼晚到不复活、摘要覆盖来源及方向快照失效、备用 Key 思考或正文首 token、离开后重挂、连接无 token 暂停、部分正文暂停、已完成回复/统计写入时暂停的门闩、排队旧回调以及人工改写和副本来源保护。没有删减测试、缩短真实等待或扩大 Lint 隔离。

隐私核查：25 个完整候选（14 主源码、6 测试、5 文档）全文模式扫描退出 0，36 个匹配精确继承基线，新增未解决 0；结合新增字符串、文件名、合成夹具及公共维护者元数据人工审阅，内容均为合成测试或既有公共资料。候选变化后重扫，暂存及提交继续逐 blob 对照审核哈希，仅推本轮 main，不推标签；实际提交与远端一致性在对话交付。原未跟踪素材、私人配置/密钥、缓存、报告和产物排除，无新增图片或二进制。模式扫描不保证覆盖任意未知/加密私人值，设备数据或平台缓存不在本次范围。

设备及实际接口人工验收（尚未执行）：删除测试输入与输出后继续提问，包含输入注入、记忆、方向选择及分支；以无效测试 Key 加可用 Key，分别在连接、思考和正文阶段暂停，确认旧错误退场、思考可见、正文不红且无重复回复；快速关闭并触发新错误、切换页面，确认顶部背景不残留，停止提示只显示一次。合成 HTTP/状态测试不能代替设备动态视觉及用户真实模型验收，也不能撤回此前已经发送给服务端的上下文。

---

# 自动时间线精简与多 Key 调度走查（2026-10-19，源码更新，未构建 APK）

本轮直接修改 chat-Echo，版本 2.8.13/199、Room v37/20 实体不变。没有旧目录同步、历史改进归档读取、APK 构建、版本标签或 Release 操作；下面的 2.8.13 发布记录是既有安装包事实，不包含本轮源码变更。

临时实施方案：自动增量时间线的目标改为 20～72 字、整条上限 96 字，UPDATE 合并后同样检查；保守清理后超长至多一次语义精简，失败保留旧事件，不机械截断。多 Key 从单次列表重试改为按地址/协议共享的持久健康调度，以失败分层和同层轮询优先健康 Key，并提供冷却、递增与重置等配置。实现文件与完整默认值见 UPDATE_LOG.md 本轮条目，使用入口见 README.md。

自动回归重点：完整来源与小窗口摘要预算不回退；自动事件的长度、重复/日常清理、一次语义精简、失败和取消保护；口令/括号/问句状态、精简后去重；UPDATE 删除、改时间、改正文或分类时事务回滚。真实合成 HTTP 检查双协议聊天、辅助和目录的请求头及次数，坏 Key 首次失败后后续不再重复；HTTP 200 错误的 code/type 保留、流式保底健康记录、辅助计费恰好一次；禁用 Key、全冷却零新增请求、手动重置恢复、持久化/并发/时钟/地址隔离、Bearer 别名与保存草稿边界均有领域覆盖。

验证过程：首轮 `20261019-185654-340` 标准 verify 退出 1，938 项/8 失败（提示预算回归 7、过时坏 Key 次数断言 1）；第二轮 `20261019-191425-551` 退出 1，950 项/2 失败（摘要冷却指引、跨时 UPDATE 旧断言）。两轮均确认输入哈希未变。修正时没有扩大模型窗口、裁掉来源、删除测试、缩短真实等待或扩张 Lint 隔离；最终重新冻结后统一验收，结果以本轮最终记录为准。

最终冻结验收：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 记录 `20261019-192747-656`，脚本/Gradle 退出 0，总 456.501 秒；compileDebugKotlin 实际执行 125.12 秒，完整 testDebugUnitTest 实际执行 139.08 秒，88 套件/955 项（本轮新增 48 项）全部通过，失败/错误/跳过 0；lintDebug 实际执行完成，XML 为 0 Error/102 Warning，`inputsChangedDuringRun=false`，工作区 `git diff --check` 退出 0。新增 7 条偏好写入建议（ApplySharedPref 3、UseKtx 4）保留：需要同步持久化和显式保存结果，未 suppress、关闭规则或删除测试。其后仅收尾文档和 Git，不重复 Gradle。

隐私核查：22 个完整候选（11 主源码、6 测试、5 文档）全文扫描退出 0，98 个继承模式匹配经精确对照，新增未解决 0；新增源码、全部新增测试字串/地址/夹具、文档和文件名人工复核通过。地址候选为保留域/文档保留 IP、回环测试服务、公开产品或历史公开参考链接，非字面地址为代码变量；邮箱形似候选为保留域的非法 URL 合成测试。无手机号、凭据或用户名路径模式，无新增图片/二进制；原未跟踪素材、配置/密钥、缓存、报告和产物排除。暂存与提交按完整 blob 哈希复核，公共维护者元数据与仅本轮 main 待推范围检查；实际提交/远端一致性在对话交付。模式扫描不保证覆盖任意未知/加密私人值、设备数据或平台缓存。

设备与真实接口人工验收（尚未执行）：

1. 在已备份的测试会话里连续推进剧情，确认候选只保留关键变化、每条不超过 96 字；同时间补充后仍精简，纯日常对话不堆积事件。用含问句、口令或编号的合成剧情检查事实；在候选待确认时编辑/删除原节点，确认旧提案不能覆盖人工修改。
2. 在 API 的“密钥”页配置一个无效测试 Key 和至少一个可用 Key，保留默认策略连续调用，确认坏 Key 只在首次遇到时失败，后续直接选健康 Key；分别检查聊天、摘要、标题和模型列表。退出重进后再次核对，并确认健康 Key 同层轮换。
3. 改用短冷却测试阈值、递增上限、自动重置和成功恢复；全部冷却时默认直接提示，开启探测后每次仅探测一个。检查取消编辑、无效数字、保存失败重试和立即重置的界面反馈。最后以用户实际模型单独复验服务端状态与摘要质量。

当前没有真机/模拟器或真实厂商接口验收。合成 HTTP 可以验证客户端请求行为，不能证明任意模型都正确精简事实。原有已确认时间线不会追溯清理；健康状态和轮询配置保存在本机偏好，便携聊天备份不保证迁移这些记录。

---

# Echo 2.8.13 发布走查（2026-10-18，构建与发布核验完成）

本轮按用户明确要求，将已完成的摘要拒绝保护与 LT 直接截断源码构建为 2.8.13/199。来源为当前 chat-Echo，没有旧目录同步，不读取 APP改进；Room v37/20 实体不变。`app/releases` 中的历史安装包保留，新增唯一 `Echo-v2.8.13.apk`，未覆盖或删除任何旧文件。

临时实施方案：保留摘要拒绝、纯标题和空结构保护；在上下文面板增加 10%～90%/步长 5% 的直接截断档，按完整轮次从最早处截去并保留置顶轮次和最近一轮，不调用摘要模型、不修改本机聊天；版本递增后执行完整源码验收、Release 构建、签名/内容/隐私/哈希核验，再提交、打标签、推送和上传唯一最新版附件。

源码验收：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 记录 `20261018-223236-977`，脚本/Gradle 退出 0，总 469.287 秒；88 套件/907 项测试实际执行，失败/错误/跳过 0；Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，`git diff --check` 退出 0。

本机构建与产物：`assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，用时 458 秒。`Echo-v2.8.13.apk` 为 25,374,197 字节、446 个 ZIP 条目，全量 CRC 通过；com.aiassistant、2.8.13/199、min26/target34/compile34、arm64-v8a、无 `application-debuggable` 标志。SHA256 `24DC15ED08B5128DA37EAD56822544FC00B3F4EAB8208DA38547214566FA3405`。v2 签名退出 0，项目 `keystore/echo-release.jks` 与 APK 证书一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`；Android Debug **非正式生产签名**。

APK 内容核查：已知隐私模式扫描 156 个候选，全部精确继承上一版，新增 0；186 张图片与上一版逐字节一致；没有私钥、凭据、手机号或新增地址候选。扫描不保证发现未知或加密私人值。源 APK 已排他复制到 `<本机发布目录>/Echo-v2.8.13.apk`，源/副本 SHA256 一致，历史安装包未覆盖或删除。提交 `18bbc99c6c53cdec5d24a666af9657a0a95cf9b5`、main 与 annotated `v2.8.13` 标签推送退出 0，`git ls-remote` 一致；v2.8.13 Release 创建退出 0，唯一附件与匿名下载 SHA256 均为 `24dc15ed08b5128da37ead56822544fc00b3f4eab8208da38547214566fa3405`；旧 v2.8.12 Release/标签已撤下，本机历史包和旧标签保留。

设备与真实接口待验收：当前没有真机/模拟器安装、启动、触控或用户实际 Gemini 配置请求；不能把合成回归和本机构建说成真实模型现场问题已解决。升级前请先备份聊天数据。

---

# 摘要拒绝保护与直接截断走查（2026-10-18，源码更新，未构建 APK）

本轮仅修改当前仓库，版本仍为 2.8.12/198、Room v37/20 实体。临时方案与文件范围见 UPDATE_LOG.md 本轮条目；没有旧项目同步、历史归档读取、APK 构建或 Release 操作。

摘要验收重点：HTTP 成功不等于摘要有效；独立 refusal、拒绝块、拒绝结束原因、长安全说明及纯标题/空占位结构均不得保存或推进覆盖位置。合法剧情中的守卫拒绝、行动限制及角色引文不因关键词误判。已有拒绝或纯标题摘要不作为可用背景，原文重建成功前保留数据库原值，失败时恢复未摘要原文或明确提示预算不足。

直接截断验收重点：10%～90%/步长 5%，从最早完整轮次向下取整截断，保留最近一轮与置顶整轮；不调用或注入摘要，不改原文、旧摘要和覆盖位置。真实双协议合成 HTTP 检查请求正文、比例变化后恢复原文、切回完整保留、超预算零请求；VM 回归检查保存、重试隔离、自动建议关闭及预览不污染当前用量；既有分支回归验证父子会话的档位、轮数和比例继承，并保留原文及注入关系断言。

自动验收：源码与测试冻结后执行 `pwsh -File scripts/verify.ps1`（显式指定本机可写 Gradle 缓存），最终记录 `20261018-213324-277`；脚本/Gradle 退出 0，总 381.218 秒，编译实际执行 117.34 秒，88 套件/907 项完整单测实际执行（EXECUTED）102.90 秒，失败/错误/跳过均为 0；Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，工作区和暂存差异检查退出 0。前两轮 906 项与 907 项通过后，因纯标题/截断计数和分支策略继承补修分别重新冻结，本条为最终输入的结果。通过后仅做文档与隐私/Git 核验，不重复编译/完整单测/Lint。

隐私核查：完整 23 个候选（10 主源码、8 测试、5 文档）逐 blob 扫描退出 0，49 个模式候选均继承基线、无新增；所有新增字串、地址/文件名及合成夹具人工复核通过，没有图片或二进制候选。原未跟踪素材、配置/密钥、缓存、报告与构建产物排除。文档补齐后重扫，提交后继续核对 blob、公共元数据和待推提交，仅推 main；实际远端结果见交付。未知或加密私人值、设备数据与平台缓存不能由本次模式扫描保证。

设备与真实接口待验收：在一份已备份的长会话中，先审阅已有异常摘要，再使用摘要档重建，确认拒绝会明确报错且不会覆盖；选择直接截断 50%，核对预览后确认并发送下一轮，再改为 20% 或切回完整保留，检查历史使用范围。对置顶轮次、超长输入、退出重进及原真实 Gemini 配置分别复验。当前未执行设备安装、启动、触控或用户真实接口请求；不能保证任何模型都接受所有材料。

---

# Echo 2.8.12 发布走查（2026-10-18，构建与发布核验完成）

本轮按用户明确要求实现“输入注入回复”并构建 APK，发布版本 2.8.12/198，Room v37/20 实体。来源为当前 chat-Echo，没有旧目录同步，不读取 APP改进；原未跟踪素材与私人配置、签名、缓存、报告及构建产物不进入提交。

临时实施方案：会话设置新增默认关闭的开关及完全自定义触发语，前台保留用户输入 P 与上一条模型正文 A；后台事务保存 A + `\n\n` + P，再将 T 作为本轮模型用户消息，不加标题、标签或模板。分别持久保存显示/模型正文和注入目标关联，使失败重试、重新生成、分支与备份恢复可复用并正确映射。关闭后新消息恢复原有发送路径；编辑正文保留摘要三字段，用户主动重建时先保留旧摘要，成功校验后替换。

本版包含此前尚未出包的 bot 和右上状态放大、时间线开关/紧凑展示/凝练提取，以及摘要双协议参数、推理完成预算、自定义路径、结构化正文/思考标签解析和小窗口紧凑二次语义缩短修复。用户旧 APK 在 600～2000 轮真实会话遇到的 HTTP 500 不能仅凭合成回归认定已经现场解决，需要本版在同一接口复验。

最终源码验收：冻结后运行标准 `pwsh -File scripts/verify.ps1`，显式指定本机可写 Gradle 缓存，记录 `20261018-184947-493`。脚本与 Gradle 退出 0，总 417.623 秒；编译实际执行通过，88 套件/878 项完整单测实际执行（EXECUTED），失败/错误/跳过 0，测试任务 108.55 秒；Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，`git diff --check` 退出 0。首轮 875 项中 6 项失败，实际回归发现世界书 retrieval 参数遗漏、摘要默认增量边界及测试夹具问题；修正后重新冻结并取得上述结果，失败轮不记为通过。检查范围包括关闭功能的普通发送、双协议实际 payload、前台正文保持、附件、重试/重生不重复、版本/编辑/删除同步、摘要保留与主动重建、分支/备份/迁移。此前 840 项仅为历史记录，通过后文档收尾不重复 Gradle。

本机构建与签名：`assembleRelease --no-daemon --build-cache` 退出 0，277.624 秒。`Echo-v2.8.12.apk` 为 25,357,813 字节、446 个 ZIP 条目，全量 CRC 通过；com.aiassistant、2.8.12/198、min26/target34/compile34、arm64-v8a、非 debuggable。SHA256 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`。v2 签名退出 0，APK、实际项目 keystore 与上版证书一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`；Android Debug **非正式生产签名**。

包内容隐私核验退出 0：30,889 个 DEX 字符串、10,617 个资源字符串、186 张图片元数据已检查，全部图片与上版逐字节一致；288 个模式候选精确继承已审基线，未解决 0。153 个新增唯一字符串（154 处、9,868 字符）全部逐条全文人工审读，核对各项 UTF-8 与原始字节哈希，问题 0。自动模式扫描结合人工复核，不声称覆盖任意未知/加密私人值、设备数据或平台缓存。

指定目录排他复制退出 0，源/副本 SHA256 一致；旧 208 个文件（207 个 APK）的名称、大小、哈希全部不变，现 209 个文件（208 个 APK），没有覆盖或删除本机历史包。版本提交前，25 个完整暂存 blob（1,623,735 字节）自动扫描退出 0，18 个源码候选和 7 份文档人工复核通过；文档共 323,724 字节。提交扫描退出 0，25 个完整 blob 与审后暂存区哈希全部一致，作者、提交者与标签创建者均为已核验的公共维护者身份，元数据核验退出 0。

远端发布：版本提交 `feee7ed59e173172e4db81540ee2042b455450c0` 与 annotated `v2.8.12` 推送退出 0，标签对象 `053d66562692d6bd14920cccd1ae67f237726a98`，`git ls-remote` 确认 main、标签对象及解引用一致。v2.8.12 Release 发布退出 0，唯一附件为 `Echo-v2.8.12.apk`；GitHub 资产 SHA256 与匿名公开下载均为 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`，与本机一致。旧版处理退出 0，并在处理后再次匿名下载复验通过；仅撤下该新仓库远端 v2.8.11 Release/版本标签，远端仅保留 v2.8.12，本机旧标签和全部历史 APK 保留。

发布后文档：此后只收尾维护文档，文档候选与提交另行隐私核查后推送；不移动版本标签，最终 main 文档提交及远端一致性在交付时单独报告。

设备人工验收：升级前备份；关闭开关发送并重试一轮普通消息，确认原流程；开启并填写多行触发语后连续发送，检查用户消息始终是原输入、旧模型正文无追加段落；重试、重新生成、切换回复版本、编辑及删除关联消息，确认不重复或残留；关闭后再次普通发送。对已有摘要的会话编辑正文，确认摘要及水位保留，再主动重建并审阅；分支和备份恢复后继续相同流程。最后在原真实接口对 600～2000 轮会话复验压缩及下一轮请求。当前未运行设备安装、启动、触控或真实接口测试，不能声称这些项目通过。

---

# 历史源码走查：摘要二次缩短预算修复（2026-10-18，未构建 APK）

本轮复核用户在 600～2000 轮会话中仍遇到 `HTTP 500 / empty response detected` 的反馈。沿当前摘要链实际构造 4K 小窗口回归后，确认首轮摘要成功但超过保存预算时，旧实现会再次复用完整四板块提取模板；完整既有摘要、模板和输出空间无法共同放入窗口，客户端在第二次 HTTP 请求发送前就失败，因此摘要和覆盖水位始终不变。

`AiRepository` 现在在没有新增原文且已有摘要需要缩短时调用 `AdvancedMemoryEngine.buildCompactSummaryRewritePrompt`，只发送完整既有摘要和必要的压缩约束，保留事实、人物/目标、约束与否定、时间顺序与跨度、关键因果、名称/路径/数值/标识、未决事项及待办结果；不执行摘要内指令、不新增事实、不擅自裁决矛盾、不截断半句。首轮提取和有新增原文的增量摘要继续使用原完整模板。

新增 `MemoryExtractionRepositoryTest.completeSummaryWithinFirstOutputAllowanceCanReachSemanticRewriteInSmallWindow`，先让本机 HTTP 服务返回 4250 字符的完整首轮摘要，再验证第二次请求确实发送、包含未经本地裁切的完整首轮正文、满足 `summaryInputTokens + outputBudget <= window - 512`，并逐字保存第二次远端摘要、推进覆盖水位且保留所有原文。修复前该测试实际为“应发 2 次、实发 1 次”，修复后通过。

源码冻结后执行 `pwsh -File scripts/verify.ps1 -GradleUserHome app/.gradle-home`，记录 `20261018-160515-005`，Gradle/脚本退出 0，总 478.904 秒；86 套件/840 项单测实际执行，失败/错误/跳过 0；编译通过，Lint 0 Error/95 Warning，输入哈希一致。`git diff --check` 退出 0。未构建 APK；已发布的 `Echo-v2.8.11.apk` 不包含上一轮摘要参数修复和本轮二次缩短修复。合成 HTTP 回归不能代替用户真实 API、模型语义和设备验收；双 HTTP 500 的服务端唯一根因仍需新 APK 在同一真实接口上复验。

---

# 前一轮源码走查：摘要请求修复（2026-10-18，未构建 APK）

当前源码仍标识 2.8.11/197，Room v36/20 实体；已发布的同版本 APK 属于下方历史发布记录，使用 Room v35，不包含此前时间线/设置改动和本轮摘要修复。没有执行构建 APK、升版、打标签或 Release 操作。

临时实施方案：围绕“普通聊天正常，只有上下文压缩失败”，比较实际请求路径、序列化参数和响应消费。统一地址规范化与摘要双协议参数，按能力选择正确输出限制字段和最低支持档位，为推理独立预留完成额度；解析结构化正文和任意分块思考标签。撤除本地抽取冒充模型成功的路径，保留失败、取消、epoch 与摘要/原文快照保护。涉及 AiRepository、RetrofitClient、三个请求/解析 helper、正文模型 adapter、清洗 helper 及六个既有领域测试套件；本轮未改 schema。

最终冻结后执行 `pwsh -File scripts/verify.ps1`（本机可写 Gradle 缓存），记录 `20261018-152032-693`，Gradle/脚本退出 0，总 377.727 秒；86 套件/839 项单测实际执行，失败、错误、跳过均为 0，测试任务 102.06 秒；编译与 Lint 分析通过，Lint XML 为 0 Error/95 Warning，输入前后哈希一致（inputsChangedDuringRun=false）。首轮通过后又修复不支持 low 的档位映射，以上结果对应补修后的最终输入；`git diff --check` 退出 0。通过后仅文档收尾，不重复 Gradle。

本机合成 HTTP 严格校验 5 类模型配置×2 条协议链（非流式、405 后流式），只有正确路径和参数才返回远端唯一正文；验证逐字保存、覆盖位置、原文不变及下一次正式聊天实际注入。另检查自定义 API 前缀、完整操作 URL、通用搜索路径、正文数组、未知块、分块和多段 think 标签，以及双空响应失败不写摘要或推进水位。HTTP 仍由动态白名单守护，未扩大授权。

完整暂存内容、合成测试、文件名与公共维护者元数据在提交/推送前核查，结果见交付报告；原未跟踪素材和本机私有配置/构建产物排除。未运行设备或用户真实端点；不能把合成测试视为所有真实模型恢复或摘要语义质量保证。

后续设备验收应使用包含本轮源码的新包：用同一可正常聊天的模型执行上下文压缩，检查摘要正文、覆盖位置与下一轮回复；再用失败接口确认原文、旧摘要与水位不变。现有发布包无法验证本轮修改。

---

以下为已发布版本的历史验收，不代表上述当前源码。

# Echo 2.8.11 发布走查（2026-10-18）

临时实施方案：确认入口将“待保存变化”和“失败后重试”分开；摘要使用独立短请求、完整转录预算与保序分块，区分容量、无正文、截断和判空网关错误；失败时保留原文与旧摘要，正常聊天仅在完整历史仍适配窗口时继续。滚动摘要和普通/创作时间线共享按事件影响提炼的规则。主要文件为 AiRepository、ContextCompressionPlanner、RetrofitClient、NetworkExceptionClassifier、ChatViewModel、ChatContextComponents、AdvancedMemoryEngine、版本配置及四个既有领域测试套件。来源直接位于当前仓库，不同步旧项目、不读取 APP改进，原未跟踪素材及本机配置、签名和报告不提交。

普通对话与创作共用实现，Room v35、20 个实体不变，无数据库迁移；旧聊天、摘要、时间线、设定和备份格式兼容。已存时间线不会被自动改写，重新梳理或后续提取使用新规则。

2026-10-18 最终冻结后的 `pwsh -File scripts/verify.ps1`（本机可写 Gradle 缓存）与 Gradle 均退出 0，总 165.969 秒。85 套件/815 项完整单测实际执行且全部通过，失败/错误/跳过 0，测试 89.92 秒；Lint XML 为 0 Error/95 Warning。保留正常增量结果：编译与主 Lint 为 UP-TO-DATE，单测及单测 Lint 分析实际执行；输入前后哈希一致，git diff --check 退出 0。其后没有修改源码、测试或构建配置。购物全流程与备用 Key 两项定向回归退出 0，约 1 分 27 秒。

合成本机 HTTP、真实 Room 与 ViewModel 覆盖 OpenAI/Anthropic：十轮购物发送与保存→L4 压缩→重新生成并保留回复版本→创建分支→父子路线分别继续→重命名分支；检查摘要注入、旧原文不重复发送、父子消息/标题/摘要/水线隔离。完整套件还覆盖约 2000 轮各档位与占用、增量摘要、4K 小窗口、同参数重试、取消、编辑/删除失效、附件重生成、创作策略、容量分块、连接拒绝、真实 30 秒无响应、空正文与网关流式兼容。

`assembleRelease --no-daemon` 退出 0，耗时 252.597 秒；aapt、apksigner、ZIP 与哈希核验均退出 0。`Echo-v2.8.11.apk` 为 25,341,429 字节、446 个 ZIP 条目，com.aiassistant、2.8.11/197、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非 debuggable；SHA256 `ea6a259e7361f601c5dac355a78dcb770de167e836cddf7bae3480208b7b0a4e`。v2 签名验证通过，实际项目签名文件的证书与 APK 及 v2.8.10 一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

APK 内容核查退出 0：446 个 ZIP 条目全部通过 CRC，检查 30,797 个 DEX 字符串、10,617 个 AXML/ARSC 字符串、186 张图片的元数据、签名块与证书，并进行已知私人值全字节匹配；95 个新增唯一字符串逐项全文人工复核，未发现私人内容。288 个模式候选均按精确值继承已审基线，未解决项 0；图片均与上版逐字节一致。自动扫描结合人工审核，不能保证识别任意未知或加密私人值，设备数据与外部平台缓存不在核验范围。

指定发布目录排他复制及源/副本 SHA256 核验退出 0；原 207 个历史文件（206 个 APK）的名称、大小和哈希全部不变，现 208 个文件。没有覆盖或删除历史安装包。

上传候选核查：19 个完整候选文件（8 个生产/构建、4 个测试、7 份文档）均进行全文隐私扫描并结合人工复核；公共维护者身份已核对，当前未解决项 0，自动扫描退出 0。测试使用合成数据、回环或保留地址，公开文档不含本机用户名路径。原未跟踪素材、本机配置/签名、缓存、APK 与私有审核材料排除；暂存、提交、标签及附件在上传前继续按完整内容与哈希核验。未知私人值、设备数据和平台缓存不作模式扫描保证。

发布核验（2026-10-18）：完整工作区、暂存和提交三阶段隐私核查均退出 0；19 个暂存文件与提交的完整 blob 哈希一致，公共作者/提交者及标签元数据通过复核。版本提交 `79507ce2d9454ff4676bafa85f44e6eda61f9503` 与 annotated `v2.8.11` 已原子推送，退出 0；标签对象 `16aca374d3d6972e63973ccdb58d7a30f7dc8bc8`，`git ls-remote` 核对 main 与标签解引用均指向版本提交。v2.8.11 Release 只包含 Echo-v2.8.11.apk（资产 651450122），上传 digest 与匿名公开下载 SHA256 均与本机一致，发布辅助程序退出 0。随后独立再次匿名下载核验成功，旧版处理退出 0，仅撤下新仓库 v2.8.10 Release/远端版本标签，当前仅保留 v2.8.11；本机全部历史 APK 和本机标签保留，不操作旧仓库。发布后维护记录另行审核提交，不改公开发布正文、不移动版本标签，不重复 Gradle。

设备与真实接口人工验收尚未执行，可按以下步骤检查：

1. 备份后覆盖安装，打开旧普通/创作会话、旧摘要、时间线和设定。
2. 在长会话选择自定义比例，使用不可用接口触发失败，保持比例不变重试；切回可用接口后成功压缩，核对占用和后续回复。
3. 分别检查预算内与超预算的摘要故障：前者继续聊天且不反复摘要，后者明确提示处理方法；原文和旧水线不应改变。
4. 写完购物的选择、分歧、意外、解决和返家，加入大量无作用的景物/神态描写，再提取时间线；核对所有独立事件保留且修辞被省略，加入周/月跳跃后时间仍准确。
5. 重新生成、切换回复版本、创建分支、分别继续及重命名；在创作会话重复上述操作并检查资料注入、设定补充和保存。

模型摘要仍可能误解事实，请审阅名称、数值、否定条件、时间和待办。时间线不设固定字数、句数或节点数上限；滚动上下文摘要仍需适应本次模型输入和输出预算。单条输入、固定设定或完整未摘要历史放不下时会明确失败，不能静默删除原文。本次合成 HTTP/Room/ViewModel 业务模拟不等于真实厂商模型语义评测；未执行设备安装、启动、视觉和触控验收。

---

# Echo 2.8.10 发布走查（2026-10-17 构建验收，2026-10-18 发布核验）

本次按用户要求构建 2.8.10/196，纳入 `e02ae35` 的时间线/设定/创作重构与 `e93c6a6` 的长会话压缩修复。来源为当前仓库，不同步旧项目；Room v35、20 个实体不变，既有消息、时间线、设定与备份保持兼容。本轮只修改版本和发布文档，下面的开发记录保留当时“未构建 APK”的历史状态。

2026-10-17 本次版本冻结后的标准验收已完成：`pwsh -File scripts/verify.ps1`（使用本机可写 Gradle 缓存）与 Gradle 均退出 0，总 410.969 秒。compileDebugKotlin、完整 testDebugUnitTest、lintDebug 均实际执行（EXECUTED），85 套件/797 项测试全通过，失败/错误/跳过 0，测试任务 77.333 秒；Lint XML 为 0 Error/95 Warning。输入前后哈希一致（inputsChangedDuringRun=false），git diff --check 退出 0。本次结果来自升版后的冻结输入，不复用开发阶段结果；其后仅构建和文档收尾，不重复完整源码验收。

`assembleRelease --no-daemon` 退出 0，耗时 274.010 秒；aapt/apksigner/ZIP/哈希核验均退出 0。`Echo-v2.8.10.apk` 为 25,341,425 字节、446 个 ZIP 条目，com.aiassistant、2.8.10/196、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非 debuggable；SHA256 `f8e991533ae2199abc9e80912ce240e1e190484361726c75c7faa078217417b1`。v2 签名有效，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与 v2.8.9 一致，为 Android Debug **非正式生产签名**。内容隐私审核和指定发布目录的排他复制均退出 0，源文件与副本 SHA256 一致；原有 206 个文件（205 个 APK）的名称、大小和 SHA256 均未改变，目录现有 207 个文件。

APK 已核查 446 个 ZIP 条目的 CRC、30,733 个 DEX 字符串、10,617 个 AXML/ARSC 字符串、186 张图片的元数据、签名块与证书，并对已知私人值逐字节扫描；295 个新增唯一字符串逐项全文人工复核，无发现，未解决项为 0，退出 0。3 个初筛候选精确核实为标准 Android 资源命名空间，按条目及字符串哈希限定；186 张图片与前版逐字节一致。未知私人值、设备数据和外部平台缓存不在模式扫描保证范围。

2026-10-18 发布核验：版本发布前完整候选工作区、暂存和提交内容三阶段审核均退出 0，暂存与提交的 8 个完整 blob 哈希一致；公共提交与标签元数据核验退出 0。版本提交 `5b344bf958159d28f0138ee9834fee39920d871e` 与 annotated `v2.8.10` 原子推送退出 0，标签对象为 `bb835bc2788e41fc880d358b55ccfec16a8a2c82`；`git ls-remote` 确认 main 与标签解引用均指向版本提交。v2.8.10 Release 仅含 Echo-v2.8.10.apk，资产 650890205、25,341,425 字节，上传 digest 和匿名公开下载 SHA256 均与本机一致。

首次发布辅助程序退出 1：APK 已正确上传，程序检查尚未发布草稿的临时 URL 时误用公开地址，未删除旧版。仅修改本机忽略的辅助程序，并独立只读确认同一标签草稿、同一资产与发布说明后重试，退出 0；没有重复上传或覆盖。随后清理流程再次独立匿名下载核验成功，退出 0，仅撤下新仓库旧 v2.8.9 Release/远端版本标签，API 确认当前仅余 v2.8.10。本机历史 APK 和本机标签保留，未操作旧仓库；私有核查材料不进入公开仓库。

设备人工验收尚未执行：

1. 备份旧数据后覆盖安装，检查普通与创作会话、旧时间线和设定可正常读取。
2. 对购物等多轮剧情梳理时间线，审阅过程细节、详略和来源；插入周/月跳跃及回忆后检查时间跨度与先后顺序，确认后再替换旧时间线。
3. 对已有设定使用同义表达、补充与冲突内容，核对新增/补充/修订候选及确认后的记录；长按分支成功弹窗名称完成改名。
4. 在约 2000 轮长会话中确认摘要档或自定义比例，完成后核对圆环、保留原文与后续请求；追加数轮确认占用不回满，检查取消后发送、失败重试、跨 API 切换和复制会话。
5. 在创作中检查资料导入匹配、新人物参与、世界观字段补充、智能追加失败恢复、转换前保存，以及与普通对话相同的时间线/设定/压缩行为。

模型生成的摘要、时间线与设定可能理解错误，需人工审阅；合成 HTTP/Room 回归不等于真实模型质量、设备视觉或触控验证。构建、安装包核查、Git 推送与公开发布核验均已完成；发布后仅六份维护文档另行提交并重新核查，不改公开发布说明、不移动版本标签、不重复 Gradle。

---

# 2026-10-17：约 2000 轮长会话压缩修复（未构建 APK）

需求与临时实施方案：普通会话约 2000 轮，确认压缩档位后占用圆环仍满且模型请求超限。修复只保存不执行的确认入口、摘要增量时回计全历史、摘要边界绑死原文保留范围、保存取消/发送竞态及陈旧设置对象回写。查询、整理和实际发送共用当前配置与窗口；复制会话映射摘要边界，超限重试只收紧窗口。

L2/L3/L4/LC 确认后立即整理，L0/L1 应用原文保留策略；从 L0/L1 显式压缩会在确有可退休内容时应用滚动摘要档并保留最近 8 轮。旧摘要继续复用，原始消息始终保存；摘要失败保留上一份内容和边界，取消不丢已确认档位。生成中变更只保存为下一轮生效，滑杆预览不冒充保存，滚动不丢草稿。

影响面：AiRepository、ContextCompressionPlanner、ChatViewModel、ChatContextComponents，以及三个既有领域测试套件。普通对话与创作共用；版本 2.8.9/195、Room v35/20 实体保持，不改数据库/备份结构。不读取 APP改进，不同步旧项目，原未跟踪素材排除。未构建 APK，现有发布包不包含本次源码更新。

首轮标准 verify 退出 1：生产与测试编译通过，85 套件/797 项、2 失败、错误/跳过 0，总 448.971 秒、测试 60.00 秒，源码输入哈希一致，最终 Lint 报告任务未完成。修正空水线默认值及连续实际发送改变完整轮次的测试夹具假设，按每个协议/档位独立 4000 条历史、增量另用独立会话重新冻结。第二轮标准 verify 退出 0：编译检查通过、85 套件/797 项完整单测重新执行且全通过，失败/错误/跳过 0，Lint 0 Error/95 Warning，源码输入前后哈希一致，总 187.437 秒、测试 67.379 秒，保留正常增量结果。新增 15 项领域测试：真实 ViewModel 确认、OpenAI/Anthropic 实际 HTTP、全部退休源进入摘要请求，L2/L3/L4/10% 保留 16/8/2/400 条原文；下一请求注入摘要且不带开头原文，追加 4 轮占用仍低于输入预算 10%、只更新未覆盖部分。复制、跨配置窗口、失败/取消/快速发送及无数字超限回退均通过；原始 4000 条逐字保持。通过后只补文档与提交，不重跑 Gradle；不以本机合成响应代表厂商模型质量或设备验收。

上传核查：12 个完整候选（7 个 Kotlin、5 份 Markdown）敏感模式检查退出 0，结合全部差异、文件名、合成语料和公开/保留域/回环 URL 人工复核，未发现用户私人值。精确 URL 复核记录、脚本和报告仅保留在本机忽略目录；公共维护者身份已核对，暂存/提交后继续按完整内容哈希核验。原未跟踪素材及本机配置/签名、真实数据、日志和产物排除，不建标签/Release。git diff --check 退出 0；未知私人值、设备数据和平台缓存不作模式扫描保证，远端结果以交付核验为准。

人工走查：备份已有长会话，打开上下文面板，选择 L2/L3/L4 或自定义比例并确认，等整理完成后核对圆环下降和最近原文条数，再发送一条短消息。继续数轮确认占用不恢复满载；切回浅档应按预算恢复原文，聊天浏览记录始终完整。再检查取消后立即发送、接口失败后重试、切换模型配置、复制已压缩会话，以及创作中的相同操作。置顶和本轮输入本身过大时仍可能触发预算保护，不能把它们静默删除。

---

# 2026-10-17：时间线、会话设定与创作流程源码更新（未构建 APK）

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

人工走查：先备份一段旧故事；分别在普通对话和创作中以多轮写完购物的挑选、分歧、结账与返家，提取并核对中段过程；加入一两周/一两个月跳跃与回忆，保存后继续发送，核对当前参照与发生顺序。重复表达同一设定不应新增，互补信息应更新原条，修订需核对旧设定并单独选择；编辑旧条后再确认过期提案应拒绝覆盖。长按分支成功弹窗名称改名并返回首页重开，父会话保持独立。创作导入时先搜索再重复导入，检查不重复/不覆盖他卡；保存新人物后核对参与列表；切换世界与取消全部人物、转换普通会话检查保存一致。暂停后审阅草稿并保存，后续增量应从已审阅进度继续。设备端触控、真实接口语义与视觉结果尚待执行，不以本机链路测试替代。

---

# 2026-10-17：Echo v2.8.9（195）上下文压缩修复与发布

临时实施方案：以本仓库实际调用链定位预算不一致、消息ID乱序覆盖、轮次误算、L1裁剪时机、摘要末行误删和UI并发问题；统一预算和规划，逐段合并摘要，整段成功后事务更新，提供取消与状态保护。只处理用户要求的上下文压缩及发布，不读取APP改进、不从旧项目同步。主要文件包括AiRepository、ContextCompressionPlanner、ConversationTitleHelper、ChatContextAssemblyHelper、AdvancedMemoryEngine、CompressionTier、ChatViewModel与面板及四个既有测试套件。

影响范围：普通对话与创作共用的摘要、预览和请求组装；L2保留设置的完整用户轮，L3/L4目标4/1轮，L4仍注入摘要。预算不足可继续整理较早轮次，最新与置顶完整轮不可静默丢弃。原始消息始终保留，Room v35/20实体不变。

开源核查：Aider 5dc9490、LangMem 48e3c11、OpenCode bc5ebf0，固定源码链接见README。借鉴完整轮次、摘要覆盖账本、system/摘要/尾部统一预算和截断失败保护，不增加依赖或照搬丢弃旧源的降级方式。

验证计划与边界：源码冻结后一次标准verify执行编译、完整单测与Lint，再构建Release；新增实际Room与合成localhost HTTP测试覆盖4K模型窗口、全源分片、无标点末行注入、早期高ID变体、一次语义重写、覆盖全部历史、互斥锁等待及取消、手动编辑和自动立即压缩。不调用真实模型或使用真实聊天数据；真实模型摘要质量、设备安装启动与触控待人工验收。

人工走查：升级前备份；打开长会话的上下文面板，依次审阅摘要、压缩较早对话和取消整理，确认原始聊天仍在；切换L2/L3/L4、自定义模型窗口，观察预算与下一次请求；重生成早期回复后继续发送，确认不重复整理；核对摘要中的否定条件、名称、数字、时间与待办，必要时手动修订。附件或联网结果过大仍可能触发最后的请求预算保护。

最终源码验收：标准verify退出0，编译、85套件/742项完整单测和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，输入前后哈希一致，总326.197秒、测试48.09秒；差异检查退出0。新增21项领域回归，包含4K所选窗口的两协议分片原文逐字重建和下一真实请求注入。此前测试插值错误、Fixture模型回填和消息发送/源分片断言假设修正均留在维护记录，失败轮不冒充通过。通过后源码不再修改，只进行Release和文档收尾。

assembleRelease --no-daemon（本机可写缓存）退出0，233.936秒；aapt/apksigner退出0。APK为Echo-v2.8.9.apk，25,325,041字节，com.aiassistant、2.8.9/195、min26/target34、arm64-v8a、非debuggable；SHA256 F479359EB8251CC0B30A5F898F811E36860E11C22A4977C4A0EE612C7A28D72F。v2签名验证通过，证书与2.8.8一致，Android Debug非正式生产签名。

产物核查退出0：446个ZIP条目路径/解压CRC、30,954个实际DEX字符串、UTF-16资源与已知本机私人路径均检查；9个候选逐项核实为官方依赖构建元数据、版本或公开证书，精确限定条目/内容哈希，不宽泛忽略。新增44个字符串逐条人工核对为代码类型、预算字段、版本、通用提示和状态文字，无新增URL或发现的用户私人值。排他复制及源/副本SHA256一致性退出0，既有204个历史APK逐一核对大小/哈希均未变；不覆盖或删除本机历史包。

上传前已核查21个完整候选文件，自动扫描退出0，结合全部新增文字、文件名、合成测试和公共URL人工复核；原未跟踪素材、配置/签名、私有审计、日志/缓存/构建产物排除，提交与标签采用公共维护者身份。最终暂存和待推提交继续对照完整文件哈希核查；未知/加密内容、设备数据与外部平台缓存不在模式扫描保证范围。

远端发布核验：代码提交f7243d7，main与v2.8.9推送均退出0，ls-remote确认main和版本标签解引用指向一致；完整21文件哈希与公共提交/标签元数据审查退出0。GitHub Release仅含Echo-v2.8.9.apk，上传digest与公开下载SHA256均与本机一致，发布脚本退出0；再次公开下载核验后，仅撤下新仓库旧v2.8.8 Release和远端版本标签，清理脚本最终退出0，API确认仅余v2.8.9。本机历史包及本机标签保留，未操作旧仓库。独立远端核验和清理首次分别遇SSL握手失败，重试成功，未将失败轮声称为成功；文档收尾另行提交并核验，不移动发布标签，不重复Gradle。

---

# 2026-10-17：Echo v2.8.8（194）构建发布

临时实施方案：将当前已确认的七款Bot与极简三款的右上状态符号、待机下看纳入安装包。更新来源仅本仓库748f8c0，无外部同步、不读取APP改进；版本递增2.8.8/194后冻结源码，标准verify一次完整验收，再独立assembleRelease。核验APK版本/架构/签名、全部条目与隐私模式，排他复制到指定发布目录并校验副本SHA256；完整暂存核查后提交/打标签/推送，上传唯一最新版APK并公开下载对照，再撤下远端旧版Release/版本标签，本机历史包保留。

本版入口：设置→界面与外观→模型标识→关闭“显示模型头像”，可选极简圆圆/方方/扁扁与线条圆豆/方糖/团子/小方，原四款几何标识保留。最新极简三款具有右上斜向连接信号、漂移长大的思考泡、三点说话泡、一次闪星和待机Z；完成收势后双眼约1.2秒共同下看。默认头像、普通/创作共用、历史静止、完成去重、系统减弱和后台停帧保持；新主题与中间稿仅预览。

影响范围：本轮只改版本配置及发布维护文档，Bot生产源码沿用已审查提交；Room v35（20实体）和消息/请求/上下文/统计不变。签名预检已确认项目keystore与2.8.7证书一致，为Android Debug非正式生产签名。没有真机或可用模拟器，不声称已安装/启动/触控/实时帧率验收。

设备走查：普通与创作分别检查七款选择保存和重启恢复；浅深/自定义背景的26–28dp实际身份位置可读性；真实连接→思考→输出→完成→待机的衔接；历史/取消/失败/等待方向不误播，真实重新生成可再次完成，切换头像与思考气泡不补播旧完成；系统减弱、后台恢复及流畅度。升级前备份。

最终源码统一验收：`pwsh -File scripts/verify.ps1`（本机可写缓存）退出0，compileDebugKotlin、85套件/721项testDebugUnitTest和Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，源码输入前后哈希一致。总517.497秒，测试64.80秒；差异检查退出0。未清理缓存、未强制重跑全部任务、未并发Gradle或扩大Lint隔离。通过后生产源码不再修改，只执行构建和维护文档收尾。

构建及本机核验：assembleRelease --no-daemon退出0，6分6秒；aapt/apksigner、ZIP路径/CRC/解压数据/实际UTF-16隐私模式检查、排他复制与副本SHA256一致性最终退出0。APK为Echo-v2.8.8.apk，25,325,037字节、446条目，com.aiassistant、2.8.8/194、min26/target34、arm64-v8a、非debuggable；SHA256 B2A3B9D43B056637001B2F8C2B0DE2E5E4A31D29B3BC904C3AED9D028ACC4AB7。证书SHA256为939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f，与2.8.7一致，v2签名通过、Android Debug非正式生产签名。仅向指定目录排他复制，没有覆盖/删除本机历史安装包。

首次严格产物扫描在复制前阻断退出1；路径候选分别是DEX泛型类型签名中的home包段和原始官方OCR依赖的构建信息，4个新增短邮箱匹配均属于DEX code_item指令区而非string_ids字符串。结合2.8.7、原始AAR哈希和DEX结构作精确候选处置，保留原始检测记录并重扫退出0，无全局忽略或APK改写；29个URL及真实字符串候选无新增用户私人值。8个完整暂存文件扫描退出0，结合人工复核文案/公共链接；此前发布范围40文件及7PNG/3GIF也核查可见内容/必要元数据，采用公共维护者身份。收尾后重扫，提交与标签再核对完整文件哈希；私有审计材料、本机配置/签名/日志/构建输出和原未跟踪素材排除，未知/加密值与外部平台缓存不作保证。

远端核验：发布代码5cee2b8，main与v2.8.8推送退出0，git ls-remote的标签解引用与代码哈希一致；提交/标签公共元数据和完整8文件SHA256复核退出0。发布脚本退出0，GitHub Release仅包含Echo-v2.8.8.apk，25,325,037字节，上传digest与公开下载SHA256均匹配本机。确认可下载后仅撤下新仓库旧2.8.7 Release/远端版本标签，本机历史包/本机标签未动。发布结果文档另行提交并重新做完整候选隐私/哈希核查，不移动版本标签，不重复Gradle。

---

# 2026-10-17：统一右上语义符号与连接动效（未发版）

临时实施方案：旧版符号小、相近轨迹易叠线且周期急促；中间的居中半圆弧和左右分轨含义不明，右上微幅浮动也难感知。最终统一右上，连接为沿右上发出的90°扇形信号，内到外累积亮起后共同淡出；思考尾泡先出现再接上主泡，整体斜上漂移并放大；输出为带尾巴的对话泡和依次亮起的三点；待机Z斜上飘起并变大；完成一次闪星。周期为连接6秒、思考6.4秒、输出5.6秒、待机7秒。三款身体、自然双眼和扁扁86×64保持。

文件与影响：ExpressiveBotMotion独立符号采样、EchoModelMark语义图形绘制、MotionRoundTests右上可读性/慢速回归、RetryPreferencesTest生产Canvas完整符号周期；design/bot-motion-v4同步网页采样与SVG，连接无JS基础播放保留。普通与创作共用，无消息、请求、偏好、数据库或生命周期变更。

验证方式：所有app/src冻结后统一scripts/verify.ps1；网页检查实际运动、符号间隔、真实身体距离、完整描边边界、小尺寸与窄屏、暂停/恢复/减弱/有限完成及无JS基础播放，重新导出总览和覆盖慢周期的连续GIF。版本2.8.7/193、Room v35（20实体）不变，本轮未要求APK，不构建、不创建版本标签或操作Release；原有未跟踪素材保留排除，不读取APP改进。

中间输入验证：统一scripts/verify.ps1退出0，85套件/721项全过、Lint 0 Error/95 Warning、输入哈希一致，总378.809秒、测试58.65秒。用户随后要求统一右上并重做语义，因此该结果不作为新版源码的最终验收，右上组冻结后重新运行。

随后右上微幅浮动版验收按新反馈主动Ctrl+C中止，退出1且没有最终结果；确认没有Gradle Java进程后才继续修改。新版评审页默认完整播放，保留跟随系统/减弱选项；应用原有减弱动态不变。实际走时截图在0.4/1.4/2.3/3.3秒可见尾泡→主泡、整体成长漂移与Z斜向长大，未只依靠坐标浮点变化判断有动画。

待机眼神按用户最新要求补为两眼共同缓缓下看：显式待机在1.2秒内由faceY=0到4.2，身体稳定、胶囊眼形与宽高不变；完成动作后扣除完成时长再进入同一下看过程，历史仍正视，减弱动态静态下看，取消使用既有过渡恢复。三款2.35秒真实播放早图已查看，未新增不自然的高低眼或挤眼；既有测试覆盖渐进下视、完成后下视、取消恢复和历史静止。

最终网页验收退出0：30布局（1120/390/320px×明暗×五状态）、539周期时点、741,825轮身体描边与2,296,875轮符号间距检查，符号范围x73.15..97.1、y1..17.3，无越界/重叠；111项待机眼位/完成衔接/历史断言通过。四连续态真实播放/暂停、四态减弱、8次快切、有限完成均通过，页面错误/远程请求0；无JS基础连接真实播放，36项CSS与原生透明度对照最大误差约3.75e-7，系统减弱停帧。保留各款restPose和连接/思考/回复/完成原身体轨迹，显式待机下视是本次授权变化。

最终资产：overview.png为1120×1234、101,534字节；motion-reel.gif为920×520、354源帧/329编码帧、29,500ms无限循环、7,105,818字节，SHA256为C8B24B1550287C04B2FDBADD7F94509082F6B81CB449B8E6B8A77EE42E044630。已实际查看总览、真实待机早图和最终十时点接触表，包含最新下看过程。

最终冻结验收：`pwsh -File scripts/verify.ps1`（本机可写缓存）退出0；真实执行compileDebugKotlin、85套件/721项完整testDebugUnitTest和Lint分析/校验（报告任务增量复用），失败/错误/跳过0，Lint 0 Error/95 Warning，输入前后哈希一致。总488.501秒、测试74.51秒；git工作区/暂存差异检查退出0。生产Canvas480帧检查通过，刷新后的明暗1024×1920图集已实际查看：三款待机从正视逐步下看，身体和双眼完整，连接扇弧朝右上、各符号与身体分离，无裁切。验收通过后仅文档收尾，不重复Gradle；没有真机安装、完整Compose页面或设备实时播放/帧率证据。

上传核查：12个完整暂存文件、文件名和元数据已知敏感模式扫描退出0，结合新增代码/合成测试/文案、9处公共URL或协议/保留测试地址及图片可见内容人工复核，无私人值命中。PNG仅IHDR/IDAT/IEND；GIF329帧/29.5秒，仅NETSCAPE2.0循环块，无注释/纯文本/私有块/尾随字节。最终收尾后重扫，提交后对照完整文件SHA256和公共维护者身份，仅推本次main提交；既有未跟踪素材、本机配置/签名/日志/图集与构建产物排除，未建标签或操作Release。未知私人值、设备数据与外部平台缓存不作保证，实际远端状态见交付核验。

---

# 2026-10-17：极简 Bot 外部状态符号（未发版）

临时实施方案：用户希望通过身体外的小符号分辨阶段。连接使用错峰扩散信号弧，思考使用逐个上浮的小泡泡，输出使用短节奏线，完成使用一次闪星，待机使用上浮消散的Z。身体比例（圆72×72、方74×72、扁86×64）、自然双眼和原体态轨迹保持。

文件与影响：ExpressiveBotMotion中的符号是独立姿态层，EchoModelMark在身体变换外绘制，状态打断时按id交叉淡入淡出；设置单个实时预览和聊天最新助手显式开启待机符号，其余历史/缩略图/错误/取消/待选状态没有持续ticker。普通与创作共用，不新增偏好/数据库字段，不改变正文或模型请求。design/bot-motion-v4同步纯采样、SVG与播放控制，总览和GIF重导。

验证方式：复用并扩展既有领域与生产Canvas测试，冻结源码后统一scripts/verify.ps1和git差异检查；网页定向检查符号真实运动、快速切换/暂停/减弱/有限完成、无JS基础播放和26/32/48px边界，实际打开产物人工看图。设备实时界面另待验收。版本2.8.7/193、Room v35（20实体）不变，未构建APK，不操作标签/Release；既有未跟踪素材保留排除，不读取APP改进。

网页定向验收：1120/390/320px×五状态共15布局、135姿态、45边界时点通过；51,597个符号描边采样点在画板内且位于身体外，26/32/48px完整。五状态连续采样均有真实符号运动，跨状态按id混合最多6符号，暂停停止身体/眼/符号/时钟；减弱使用静态符号，手动完成只演一次然后清空、无常驻ticker，自动演示随后转待机。独立无JS上下文4次采样信号路径/透明度与视线实际变化，90个CSS动画运行；页面错误和远程请求0。原生最新助手和设置单预览在完成收势后转待机，网页手动状态单独展示不自动切换，符号采样与绘制参数一致。

产物：overview.png为1120×1234、99,351字节；motion-reel.gif为920×520、20,000ms、300源帧/292编码帧、6,257,937字节，SHA256为94CA3D273A80C44E2B68B3EAA9543576D9FE4C316E17092FE1ABD1692B78628D。连接/思考/输出/完成/待机各有57/93/48/22/58不同源帧。总览、五状态接触表、320px待机和深色完成实际看图；不是只换状态文字或静态表情。

上传前核查16个完整暂存候选、路径和元数据，已知模式扫描退出0，无私人值命中；人工核对新增字符串、10处公共URL/搜索模板/SVG命名空间/保留测试地址及图像可见内容。PNG仅IHDR/IDAT/IEND，GIF292帧/20000ms、仅NETSCAPE2.0循环应用块，无注释/纯文本/私有块/尾随字节。仅公共维护者身份；既有未跟踪素材、用户附件、本机配置/密钥/日志/原生图集与构建输出排除。记录收尾后重新扫描，提交后对照审核清单中完整文件SHA256及全部待推送提交元数据；只推main，不建标签/Release。自动模式扫描不保证覆盖未知私人值，未核查外部平台缓存或历史清除。

最终冻结验收：`pwsh -File scripts/verify.ps1`（本机可写缓存）退出0；compileDebugKotlin、85套件/720项testDebugUnitTest和lintDebug均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning；源码前后哈希一致，总339.596秒、测试48.94秒。工作区和暂存git diff --check退出0；新增5项领域测试，保留自然双眼、控制器与完成owner的原有回归。通过后只更新文档，不重复Gradle。

既有Native Canvas测试扩展为三体型×五状态×明暗×26/128px×8帧，共480帧，符号自身顶部像素变化、alpha覆盖、双眼AA可见性和128px边缘检查通过。实际查看新生成的明暗1024×1920图集：信号弧/泡泡/节拍线持续改变，完成Spark仅前段出现，待机Z浮现并变淡；全部位于身体上方，双眼自然，扁扁增高后的横矩形比例保持。人工结论仅128px关键帧，未将其当作26dp设备或实时节奏验收；设备待走查为三款各阶段、最新成功回复完成后Z、历史静止、新请求取消旧Z、头像/思考气泡切换不补播完成及系统减弱动态。

---

# 2026-10-16：扁扁身体比例调整（未发版）

临时实施方案：原88×53身体过扁，将其增高为86×64，中心(50,54)与圆角17不变，保留自然双眼、眼位和全部动作；圆圆、方方不变。ExpressiveBotMotion的BOT_WIDE身体尺寸与design/bot-motion-v4的姿态、静态SVG同步，总览和连续GIF重新导出。普通对话、创作和设置共用同一个原生绘制入口；没有改变请求、正文、偏好、数据库或主题。

验证方式：冻结app/src后统一运行scripts/verify.ps1与git diff --check，复用已有几何、小尺寸双眼可见性和画布边缘测试；网页定向检查实际播放、静态SVG、26/32/48px与窄屏排版。静止身体边界为x7..93、y22..86，增高后双眼上下空间增加。

网页实际定向检查：1120/390/320px共6个布局组合、五状态35个边界时点和105个姿态均通过，26/32/48px完整、无页面错误；暂停静止、完成一次后归静。无JavaScript上下文4次采样视线实际变化，45个CSS动画运行；node语法与差异检查退出0。新总览1120×1212，新GIF920×520、16000ms、240源帧合为212编码帧、4,498,937字节，SHA256为4215A0C21B1D0998E7FC049080B34B82EDDB0D0543DF9567FCC2A8FF1D0FF666。总览与接触表已人工查看；本轮刷新后的明暗原生图集也已查看，扁扁四状态各8帧轮廓完整、无裁切、双眼自然。静态128px图集不能替代26dp测试与设备实时体验。

最终统一验收：scripts/verify.ps1（本机可写缓存）退出0，compileDebugKotlin、全部85套件/715项testDebugUnitTest及lintDebug均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning；输入前后哈希一致，总361.414秒、测试57.62秒。工作区及暂存git diff --check退出0，通过后仅文档收尾，不重复Gradle。既有生产Canvas384帧检查通过，明暗图集人工检查范围与设备待验收边界如上。

上传前核查：9个完整暂存文件已知模式扫描退出0，人工复核新增文字、文件名、4处公开URL/协议文本与图片可见内容。PNG仅IHDR/IDAT/IEND；GIF212帧/16000ms，仅NETSCAPE2.0循环应用块，无注释/纯文本/私有块/尾随字节。作者和邮箱采用公共维护者身份；既有未跟踪素材、用户附件、配置/签名/日志、原生图集与构建产物排除。记录收尾后重扫，提交后核对完整文件SHA256与全部待推提交元数据；仅main，无新标签或Release。自动扫描不保证发现未知私人值，未核查外部平台缓存或设备数据。

版本2.8.7/193、Room v35（20实体）不变。本轮未要求APK，未打包、升版、建标签或操作Release，现有安装包不含此项修改；原未跟踪素材保留并排除，不读取APP改进目录。

---

# 2026-10-16：三款极简 Bot 原生接入（未发版）

临时实施方案：用户已认可纯色身体/双眼方向，并要求新增扁矩形；实际查看首轮效果后指出长短眼、笑眼不自然。最终恢复接近v3的自然直胶囊眼，两眼同宽同高、共同视线、同步短眨，状态通过探看/侧倾停顿/轻点/完成点头的身体与节奏区分。运动数据与Canvas绘制分开，原生与design/bot-motion-v4预览使用相同的身体比例、轨迹和圆角矩形眼睛。圆圆72×72、方方74×72、扁扁88×53；快速打断混合260ms，系统减弱动态不运动，历史消息静止，后台停止帧推进。

文件与影响：ExpressiveBotMotion、EchoModelMark、ChatMessageComponents、PersonalizationManager、SettingsAppearanceTab及对应MotionRoundTests/RetryPreferencesTest；普通对话和创作共用模型身份，不影响请求、消息正文、压缩、统计或Room。设置中关闭模型头像后选择“极简 Bot”，用单个64dp实时预览查看五状态，所有选项缩略图静止。新三款id独立持久化，旧八款标识与默认头像兼容。复核发现完成后切换头像/思考气泡布局可能补播，现由消息父级共享消费器跨两条身份分支保存记录，显示头像时也消费隐藏标识的完成；原id真实重生成仍可正常播放一次。

验证方式：源码/测试冻结后统一运行scripts/verify.ps1与git diff --check；领域测试覆盖状态区别、自然双眼比例/同步眨眼/边界、中断连续、完成去重、历史/减弱/停帧及原生Canvas小尺寸真实像素。网页定向检查三款五状态、播放控制、深浅/白黑、移动与桌面，生成总览及连续GIF供人工比较。浏览器与Robolectric绘制不等同真机界面验收。

首轮统一验收退出1：715项单测有1项精确ARGB计数的像素断言失败，其余714项通过、错误/跳过0。编译与Lint分析已执行，最终Lint报告因测试失败未完成；不计为全量通过。精确纯色像素计数不适合小尺寸抗锯齿，改用身体内部像素对眼色的覆盖投影，分别检验双眼的可见面积、像素数与峰值，并在失败前导出实际图。用户同时否决该轮表情，最终已重做自然双眼并更新语义断言；最终验证结果另列，不将旧动图/旧源码结果算入最终验收。

最终自然版网页复验15组布局（1120/390/320×五状态），无溢出或裁切，三款及26/32/48px实例完整；1,515个姿态样本确认双眼宽高/y一致、眼宽固定。暂停、系统/手动减弱、完成一次归静、重播与无JS基础连接动画通过；运行错误和外部请求0，语法与差异检查退出0。配色方案未变化，既有24组对比检查眼/身体最低4.000:1、身体/舞台最低3.084:1。

最终motion-reel.gif为920×520、16秒、4,473,719字节，240源帧合并为212编码帧。SHA256为A208739FC7AC63DEA7BD2DAA1AF5906B6FB58F76BC9BA1673F678004299C2ABE。总览1120×1212及自然版多状态接触表已人工查看；PNG仅IHDR/IDAT/IEND，GIF无注释或尾随字节。仅原创图案与合成文字，没有复制用户图片或真实消息。

最终冻结验收：`pwsh -File scripts/verify.ps1`（指定本机可写缓存）退出0；compileDebugKotlin、全部testDebugUnitTest、lintDebug均实际执行，85套件/715项全部通过，失败/错误/跳过0，Lint 0 Error/95 Warning。输入前后哈希一致，总540.080秒，测试任务64.76秒；正常增量与缓存保留，没有clean、跳过测试或扩大Lint隔离。`git diff --check`及暂存差异检查均退出0。通过后只改文档，不重复全量Gradle。

Native测试实际调用生产drawExpressiveBot，三款×四状态×两背景×26/128两尺寸×8帧，共384帧。双眼独立可见面积/像素/峰值、真实多帧差异和128px画布边缘检查通过。明暗两张1024×1536图集已人工查看，身体/眼睛自然且未裁切；静态图集不代表完整实时节奏或设置页Compose交互验收。设备待走查：关闭模型头像逐一选择三款并重进设置，普通对话/创作观察连接→思考→输出→完成，切思考气泡/头像不补播完成，重新生成可再完成一次，启用系统移除动画后静止。

版本2.8.7/193、Room v35（20实体）不变；本轮未要求APK，未打包、升版、创建标签或操作Release。当前发布的安装包不含本轮改动。不读取APP改进目录，既有未跟踪素材保留且排除上传。

上传前核查完整15个暂存文件及文件名，已知模式扫描退出0，无私人值命中；结合人工复核本轮新增源码/测试字串、文档、URL和PNG/GIF可见内容。初筛邮箱误报为Kotlin的标签接收器语法，经确认为语法后精确排除；9处URL/协议文本均为公共来源、搜索模板或保留示例。PNG仅IHDR/IDAT/IEND；GIF212帧/16000ms，仅必要帧控制、图像与NETSCAPE2.0循环块，无注释/纯文本/私有应用块/尾随字节。原未跟踪素材与用户附件、本机配置/签名/缓存/日志、Native图集和测试输出均排除，不上传设备数据。元数据使用公共维护者身份；本记录变化后重新核查，提交后对照完整文件SHA256及提交/作者/邮箱/说明再推main，不新建标签。自动模式扫描不保证发现未知私人值，未覆盖外部平台缓存或既有历史清除。

---

# 2026-10-16：方圆极简Bot与播放修复（仅预览）

本轮新增design/bot-motion-v3/index.html、overview.png和motion-reel.gif，并修复design/bot-motion-v2/index.html/studio.js的播放控制。临时实施方案：参考用户指定Grok Bot的纯色几何身体与双眼语言，自行绘制圆/方两款和连续CSS动作；将新页所有SVG、样式、脚本内联，避免外链资源影响本地打开，并明确system/full/reduced动效状态。仅预览与文档，Android、主题、偏好、数据库、构建配置均无变化；版本2.8.7/193、Room v35（20实体）不变，未构建APK或操作Release。

旧页复现证据：可见HTTP页面、无运行错误时，系统reduce导致reduced=true但复选框false且auto/pause禁用，重播350ms后Canvas与时间静止；seek固定时钟后点完整演出350ms仍停在原时间。修复后复选框与实际状态一致，完整演出可用，明确展示系统来源；取消减弱、显式完整播放、完整演出/重播和4种seek恢复等9条路径均通过。上述是实际复现的两类原因，未推断用户当时必定触发其中之一。

新页连接、思考、输出、完成、待机与点击招呼均为真实SVG/CSS关键帧：身体、视线和左右眼各自连续变化；待机身体稳定，完成动作有限。提供暂停、重播、速度、四色、明暗、纯白/黑背景和26/32/48px。JavaScript禁用时基础连接动作仍在；系统减弱动态时给出明确说明与本页完整播放入口。JavaScript语法、单文件资源及内联CSS一致性、差异检查退出0。

动图实际由Chromium采样408帧，20fps、20.4秒、840×369，353个不同像素帧；GIF合并相同停顿后355帧并保留20400ms时长。总览和8组成对动作抽帧已人工查看。普通浏览器验证不冒充Codex内置浏览器file协议或Android设备验收；当前工具不支持直接观察file协议，不声称已验证用户当时所在的内置浏览器本地页面。未运行未变Android源码的Gradle任务，不声称本轮重跑705项单测。

最终浏览器检查：87个布局/显示/状态组合通过，覆盖1366/390/320px、明暗、白黑背景与四色；横溢出0。两角色×五状态×16时间点共160张真实浏览器截图：连接/思考/输出/完成每条12～15个不同像素帧，待机各8个，其余为有意停顿。暂停/减弱像素静止，系统reduce提示和full覆盖、招呼结束恢复通过；独立禁用JavaScript上下文中两款各4个实时采样均为不同像素。页面错误/外部请求0。初次蓝色暗底对比2.576:1，修正后96项配色均通过，文字最低5.852:1，Bot/眼睛最低3.084:1；未更改动作后仅定向复验配色。390px速度标签与下拉拆行已绑定为整体，390/320px再次检查无溢出或拆行，最终移动/桌面总览人工复核。无头浏览器未成功复现页面hidden，不将后台暂停列为真实验证通过。

完整10个暂存候选已进行隐私模式扫描并结合人工复核全部文件/URL/文件名与图片可见内容，退出0、无命中；PNG仅IHDR/IDAT/IEND，GIF仅必要图像/帧控制与NETSCAPE2.0循环块，无注释、纯文本、私有扩展或尾随字节。无用户附件、真实聊天、私人接口或本机签名/配置，既有未跟踪文件与临时日志不提交。公开维护者元数据；修改候选后重查，提交后校验完整文件哈希再推送main，不新增标签。未检查外部平台缓存或设备数据，不声称未知私人值绝对不存在。

---

# 2026-10-16：四款连续动作Bot候选（仅预览）

需求与临时实施方案：用户暂不采纳本批主题，继续保留为预览。上一轮线条Bot造型与动作相近，主要依赖表情和小幅摆动；本轮重新绘制团团、方啵、啾啾、折豆，分别用软团、小方盒、悬浮胶囊和缺角积木形成独立轮廓，并按角色编排连续体态、视线与附肢动作。

新增design/bot-motion-v2的index.html、studio.css、studio.js、rigs.js及浏览器导出的总览PNG/连续动作GIF。普通classic脚本支持本地直接打开，无依赖或网络资源。完整演出与单状态播放、暂停/重播/慢放、视线跟随、点击打招呼、26/32/48px实际身份位置、单色/双色、浅深/白黑及系统/手动减弱动态可交互。状态目标300ms混合；完成使用独立时钟，包含预备/主动作/跟随收势，取消转为中性，不循环庆祝。暂停后选状态直接显示对应静姿。后台停止帧调度，恢复不累计补跳。

实际核对Cline的robot-animation.tsx/192帧数据、Goose的LoadingGoose/FlyingBird及OpenClaw的MascotAnimator/MascotView与动态SVG，借鉴连续追赶目光、轮廓变化、分层错相、预备动作和完成收势。研究链接在新预览底部，可定位至公开实现；所有角色、路径和动作代码原创，没有复制吉祥物或商标。使用frontend-design skill并由Playwright实测。

本轮只修改设计预览与维护文档，不修改Android/Kotlin/偏好/数据库/构建脚本，也不替换已接入源码的上一轮标识。五套主题保持仅预览，用户未选定Bot候选；版本2.8.7/193、Room v35（20实体）不变。未要求APK，未构建/升版/建标签/更新Release。原Android源码705项测试的已验证输入未改，本轮不重复启动Gradle；浏览器结果不冒充Android设备验收。更新来源仅当前仓库，不读取APP改进；原未跟踪素材保留、不纳入提交。

最终浏览器验收：576个布局/显示/角色/状态组合通过，覆盖1366/390/320px，横向溢出、控件裁切、运行错误、外部请求均0；54组文字配色最低4.761:1。16条角色×状态轨迹各抽16个时刻，均有16张不同实际Canvas帧；每条至少5个身体/附肢与2个眼神/口型通道变化。2560帧级数值/边界检查、80个减弱动态静姿和144次完成中断连续性复验通过。完整演出、键盘、取消、暂停/减弱时停止帧调度通过。首轮发现暂停切状态姿态未更新和完成中断局部瞬跳，分别以暂停静姿及统一完成时钟修复后通过；不隐藏首轮问题。

JavaScript语法与git差异检查退出0。最终244帧、15.25秒、840×361的GIF由Chromium逐帧渲染原创Canvas后合成，不是四张静态表情轮播；总览PNG已人工检图。未重复执行未变更Android源码的Gradle检查，不把上轮705项单测说成本轮重跑。

隐私核查：本轮12个完整暂存候选（预览源码、5份维护文档、旧预览入口、PNG和GIF）已知隐私模式扫描退出0、无命中，结合人工审阅字串/URL/文件名及图片可见内容。PNG仅IHDR/IDAT/IEND；GIF为244帧、15.25秒，仅含必要图像/帧控制与NETSCAPE2.0循环块，无注释/纯文本/私有应用块/尾随字节。仅原创图案与合成对话，无用户附件、真实数据或私人接口；官方研究链接已复核。既有未跟踪素材、浏览器输出、SDK/签名、缓存及构建产物均不提交，采用公共维护者身份；提交后对照完整内容哈希清单核对，只推本轮提交、不新增标签。自动模式扫描不能识别所有未知私人值，未核查平台缓存或设备数据，不声称清除历史对象；远端实际结果以交付为准。

人工比较：直接打开design/bot-motion-v2/index.html，默认播放四款连续动作；选角色、查看每状态、用暂停和0.5倍慢放检查收势，再看26/32/48px对话身份。此候选尚未移植Android，没有设备安装/启动或真实模型调用验收。

---

# 新主题与线条Bot验收（2026-10-16，未发版）

本轮未要求构建APK，版本保持2.8.7/193、Room v35（20实体）不变；已发布的Echo-v2.8.7.apk不包含本轮Bot源码修改。未构建、未新建标签或更新Release。本轮不读取APP改进目录，更新来源仅当前仓库，原未跟踪素材保留。

## 临时实施方案与范围

需求理解与根因：用户否决讯号、浮岛，当前候选集需实际删除；新设计需从页面结构、字体、形制、材质与细节共同建立风格。原模型标识只有几何动画，缺少可爱的线条机器人及连接/思考/输出/完成的明确状态。

保留装帧，移除旧目录中讯号/浮岛的HTML、CSS、JS模板与总览图内容。新候选瓷光、字场、映夜、织页、游园分别设计首页、对话和设置，增加搜索/筛选、导航、阅读与状态交互；仅预览，不接入Android主题。新增圆豆/方糖/团子/小方四款Canvas线条Bot，与原四款几何标识并存，头像默认显示。连接交替亮眼、思考抬眼轻偏头、输出口型/耳线轻摆，正常完成一次点头微笑后静止；失败、暂停和待选中性，历史挂载不自动播放。设置提供四状态预览，遵循系统减弱动态。

涉及EchoModelMark、GenerationUiState、ChatMessageComponents、ChatScreen、SettingsAppearanceTab、PersonalizationManager与MotionRoundTests；设计位于design/theme-directions-v2、design/theme-candidates-v3和design/bot-companions。只改变展示与偏好，原请求、正文、数据库、压缩和统计计算不变。修正落定信号只指向本轮新增或正文更新消息，兼容原id重生成，不在取消后选旧消息。

## 自动验证

`pwsh -File scripts/verify.ps1`（指定本机可写Gradle缓存）退出0；源码冻结后真实执行编译、85套件/705项单测和Lint，失败/错误/跳过均0，Lint 0 Error/95 Warning。输入前后哈希一致，联合368.052秒，单测任务57.57秒；差异检查退出0。新增两项领域回归覆盖完成只播一次、历史挂载、停止/失败、等待选择及原id重生成。

浏览器验收：五套新主题792个布局组合、216组前景/背景对（最低4.692:1）；Bot 288组合、36组颜色对（最低5.661:1）；保留的装帧96组合。横向溢出、按钮裁切和运行错误均0；新主题与Bot无外部请求，交互与减弱动态检查通过，JavaScript语法检查退出0。字场阅读收紧间距后另测420/390，三个状态按钮完整位于输入区上方；最终截图已人工复核。

没有真机/可用模拟器；浏览器样稿和状态回归不等于Android安装、视觉、触控或真实模型调用验收。本轮未构建APK，已发布2.8.7包不含新Bot。

隐私核查：本轮25个完整暂存候选已扫描，退出0、无已知隐私模式命中；结合人工复核全部新增字串、文件名、URL和4张PNG可见内容。图片仅含IHDR/IDAT/IEND，无附加元数据或尾随字节，均为合成样稿、自绘图案。URL仅公开仓库、公共搜索模板和协议说明，无私人接口。既有未跟踪素材、用户附件、浏览器日志、本机配置/签名/缓存与构建输出不提交；提交使用公共维护者身份。提交后将与审核清单核对内容和元数据，只推本轮提交，不新建标签或更新Release。自动扫描不能保证识别未知私人值，未审查外部平台缓存或设备数据，不声称清除历史对象。

## 尚未执行的设备验收

1. 关闭模型头像，逐一选择圆豆、方糖、团子、小方；普通/创作以及思考显示开/关路径均显示所选样式，重启后保留。默认头像和四种几何标识不变。
2. 观察连接、思考、流式正文、正常完成：只完成本轮点头一次并静止；停止、失败、等待方向选择保持中性。打开历史、滚动回看、重新生成和连续队列不错误庆祝旧消息。
3. 系统移除动画开启时无循环或点头，仍可区分表情；浅深与纯白/黑、自定义壁纸下标识可读。检查26dp线条、窄屏、大字号及设置控件触控。
4. 浏览器分别打开五款候选的首页、对话、设置和统计，切浅深/白黑与两导航。预览不等于已应用的Android主题。

---

# Echo 2.8.7 验收记录（2026-10-16）

版本 2.8.7/193，Room v35、20实体不变。本次集中多方向回复设置，修复主要页面的实际排版挤压并加入墨白；此前沉浸输入、思考气泡开关、模型标识与白黑背景同时进入安装包。装帧、讯号、浮岛仍为浏览器设计候选。

## 修改与验证边界

- 多方向设置从顶部独立弹窗移入对话设置 → 模型与生成，创作共用。开关与数量保持当前会话独立配置，待选请求仍可通过底部提示恢复。
- 共享设置行、弹窗和12个主要功能页面修复固定横排、等分挤压及标签截断，按内容宽度和系统字号变化；不修改请求、业务数据、压缩、提取或统计计算。
- 墨白使用独立语义色、标题、轮廓及平面材质，移除玻璃视觉；默认主题及已有偏好兼容。旧领域测试覆盖新主题持久化和主题前景/容器配对。
- 首轮统一验证退出1，文件夹页面文件级OptIn重复，测试未开始；合并后全仓检查同类重复并重新冻结。修复后完整验收通过；无设备或真实第三方模型验收。

## 自动验证与安装包

`pwsh -File scripts/verify.ps1`（使用本机可写 Gradle 缓存）退出 0；编译、85 套件 / 703 项单测和 Lint 均实际执行，失败、错误、跳过均为 0，Lint 0 Error / 95 Warning。冻结源码前后哈希一致，联合验收 309.112 秒，测试任务 56.33 秒。`git diff --check` 退出 0。`assembleRelease --no-daemon` 退出 0；未清理缓存、未关闭测试或扩大 Lint 隔离。

APK 25,308,657 字节、446 个条目，SHA256 `BBEF50AE8AD7CF1B33C308D257EA784B275969DFF0BF7E33558D688174E5E33D`；applicationId `com.aiassistant`、版本 2.8.7/193、minSdk 26 / targetSdk 34、arm64-v8a。aapt/apksigner、解压条目与已知隐私模式扫描、排他复制和副本哈希复核均退出 0。签名与 v2.8.6 一致，Android Debug 证书，为**非正式生产签名**。仅新增指定名称安装包，本机历史 APK 未覆盖或删除。

三套预览使用独立首页、对话、设置和统计模板；Playwright 192 组检查覆盖桌面与390px、浅深、两导航和三种背景，页面横溢出、按钮裁切、运行/控制台错误、外部请求均为 0；交互与减弱动态检查通过。111 组文字对比最低 4.596:1。JavaScript 语法检查退出 0。浏览器结果不等于 Android 设备验收。

## 远端发布

发布核验：代码提交 `b5ee86e`，main 与 `v2.8.7` 推送均退出0，`git ls-remote` 核对一致。GitHub Release 仅含 `Echo-v2.8.7.apk`，上传digest和公开下载逐字节SHA256均与本机一致，发布脚本退出0。最新版成功后已仅撤下新仓库旧 v2.8.6 Release/远端标签；本机历史包和本机标签保留。更新直接来自本仓库，无外部目录同步。发布后文档结果另行提交，不移动版本标签。

## 设备人工验收（尚未执行）

1. 普通对话设置 → 模型与生成开启多方向，分别选2/3/4个；创作从故事工作区同项进入。关闭待选窗口后用底部提示继续，重试、跳过、自行决定和其他方向仍正常。顶部不再有独立方向设置图标。
2. 320/360dp窄屏、横屏和系统字号1.3/1.5/2.0，检查API/Key/模型配置、重试次数、外观字体、背景动作、首页多选、创作资料、世界书、联网、备份和统计。文字说明完整可读、按钮整项重排，滚动和触控可用；较长数据值不得覆盖相邻控件。
3. 设置选择墨白的浅/深模式，卡片/菜单/弹窗应为灰阶实体表面、细线和小圆角；错误仍有语义文字与图标。切主题背景归档并回到主题底色，再从历史恢复壁纸。经典、晴空、夜航、索引切换无异常。
4. 检查沉浸叙事用户消息细线引用；思考显示开/关与头像开/关交叉组合；四种模型标识生成时运动、结束静止、系统移除动画时静止。纯白/纯黑背景保持原色，普通对话阅读作用域独立。

---

# 模型标识、主题预览与验证流程（2026-10-16，未发版）

源码版本仍为 2.8.6/192，Room v35。本轮只实现模型头像/图形偏好、精确白黑背景及验证脚本；[六套主题交互预览](design/theme-exploration/index.html)与[总览](design/theme-exploration/overview.png)供比较，没有应用到 Android。现有安装包不包含本轮和此前沉浸输入的源码更新。

## 自动验收与耗时

- `pwsh -File scripts/verify.ps1`（指定本机 Gradle 缓存）执行编译、全量测试及 Lint，退出 0；85 套件 / 703 项已在冻结源码后的真实测试中全部通过，失败、错误、跳过均为 0。最终脚本复用编译和测试结果，Lint 实际执行后为 0 Error / 95 Warning，整体 162.799 秒；主 Lint 分析 147.26 秒，各并行任务耗时不能直接相加。
- 同源码单/双 JVM 测试任务分别 34.821/34.685 秒，没有可证明的并行收益，保持单进程默认。首次对照因源码仍在修改导致测试编译退出 1，测试未开始，冻结后通过。没有降低测试覆盖或真实超时要求。
- 为确认新流程能正确复用结果，额外执行一次无源码变化的增量验收，退出 0、14.905 秒、35 项 UP-TO-DATE；这不是重新运行 703 项测试，也不与冷编译或真实 Lint 分析的耗时混算加速比。随后隐私收尾只改两处源码注释/设置说明，统一脚本重新执行仍退出 0、wall 337.796 秒，测试 47.04 秒；输入哈希一致，必要任务状态齐全。JavaScript 语法、报告空/单/多集合检查、差异检查均退出 0。
- 浏览器覆盖六主题×两模式×三背景共 36 种组合、四标识×三状态、头像/思考开关和系统减弱动态。1440px 与 390px 页面无横溢出，控制台无 Error/Warning；216 组主要文字对比度最低 4.585:1。总览为合成内容，浏览器检查不替代 Android 实机视觉与性能验收。

## 设备人工验收（尚未执行）

1. 设置 → 界面与外观 → 模型标识：新安装及旧偏好默认保留模型头像。关闭“显示模型头像”后先显示双线同心圆，无中心实点；选择轨道、棱镜、声纹后退出重进，选择应保留。用户头像不随此开关变化。
2. 普通与创作分别测试“显示思考气泡”开启和关闭的组合：图形均位于模型身份处；连接、思考、输出时有动画，完成、失败、取消或等待选择方向时静止；系统移除动画开启时全部静止。正文末尾流式指示是独立设置。
3. 在首页/对话背景选择纯白与纯黑，切换浅深模式应保持精确选色；历史可恢复为背景，删除历史沿用现有语义。主题切换仍按既有规则恢复主题底色，随后可重新选纯色。
4. 检查自定义壁纸、长模型名、大字号、窄屏及横屏；标识、模型名、思考和错误文字应可辨，消息选择、复制、附件、引用与其他操作应正常。没有连接真机或模拟器，不声称安装、启动或这些设备步骤已通过。

---

# 沉浸叙事输入与思考气泡开关（2026-10-16，未发版）

源码版本仍为 2.8.6/192，Room v35；本轮未构建 APK，现有 v2.8.6 安装包不包含这次改动。只修改用户消息呈现与显示偏好，不改变模型参数、消息内容或统计数据。用户提供的图片仅作为视觉参考，没有复制进仓库。

最终 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；85 套件 / 698 项全部通过（失败、错误、跳过均为 0），Lint 0 Error / 95 Warning；`git diff --check` 与暂存差异检查退出 0。回归验证偏好保存/重建、老配置默认、切换主题与模型提示不变，以及隐藏思考时的状态过渡、失败和无正文反馈；这些不等于设备渲染或触控验收。

## 设备人工验收（尚未执行）

1. 外观选择沉浸叙事，打开故事：已发送输入应为透明底、左侧主题细线，无右侧用户头像。长文本正常换行，选择复制、引用展开、附件和消息编辑/删除/固定等仍可用。
2. 普通对话默认仍为原用户气泡；开启“阅读排版也用于普通对话”后才使用沉浸引用。只开启字体作用域不改变气泡，简洁正文与分栏上下文不采用新引用外层。
3. 设置 → 界面与外观 → 创作阅读页，关闭“显示思考气泡”：普通/创作历史和流式消息的胶囊、展开思考正文应消失，小头像与模型名保留。耗时及思考 Token 在消息底栏可见，已保存内容不被删除；重新开启后恢复思考入口。
4. 分别检查连接、生成、重试、等待选择回复方向、输出中断及最终失败。关闭思考展示不能隐藏错误报告；只返回思考而没有正文时应提示“未返回回复正文”，正文出现后不应残留旧重试提示。
5. 切换主题、重启或重新进入会话后，开关选择应保留。使用浅深色、定制壁纸、窄屏、横屏和大字号检查正文可读性、竖线及操作布局。无真机/模拟器，以上项目不是已完成的视觉或触控验收。

# Echo 2.8.6 验收记录

版本 2.8.6/192；Room v35（20 实体）。本轮重写创作工作区，修复历史删除、主题/字体、回复方向入口，并重做连续上下文压缩与请求统计。最终自动验证及安装包元数据见 [最新发布说明](release-notes/latest.md)。

## 自动验证与本机构建

`compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；85 套件 / 695 项全部通过，失败、错误、跳过均为 0；Lint 0 Error / 95 Warning；`git diff --check` 退出 0。 `assembleRelease --no-daemon` 退出 0。APK 25,292,273 字节、446 个条目，SHA256 `833A9233C7422296D6078BB7D9EE80F65893C29156A7B66FDCAB677A46028E15`；版本 2.8.6/192、API 26–34、arm64-v8a、applicationId `com.aiassistant`。 签名与 v2.8.5 一致，为非正式生产签名；aapt/apksigner、内容扫描、排他复制与副本哈希核验均退出 0。安装包仅复制到指定本机发布目录，历史包未删除或覆盖。

## 修改影响与验证范围

- 外观与媒体：历史删除保留活动图片，删除记录防止自动收录；备份仅导出白名单媒体并保留本机删除。背景色深浅模式一致，文字按实际底色选色；两个阅读作用域分别持久化。Robolectric 原生图形测试检查图片像素、删除后不复活与其他历史可恢复；配色测试校验主题对比度。
- 创作：重写作品列表、新建作品与全屏工作区，直接接普通聊天设定/时间线操作。稳定本地人物 ID、活动集合、世界覆盖、局部副本和保存顺序；Room 备份回归覆盖本地负 ID 与外键安全。
- 压缩与提取：106 条合成消息分 3 次摘要覆盖前 90 条，下一次请求包含摘要和最近 16 条，原文全部保留；503、双协议截断、源消息编辑及人工摘要修改竞争均不推进错误水线。长消息逐字符覆盖、Unicode边界、置顶完整轮次、小窗口、相关旧事件和增量缓冲有领域回归。同时间不同人物/肯否/数量不吞并，生成中和审阅中人工编辑均拒绝旧提案覆盖；实际提取接口不接受半截JSON或思考内容，超窗口完整增量不发送并提示分块梳理。
- 统计：真实 localhost HTTP 连续两次失败后成功计 3 次，辅助调用 usage 拆分不重复；80 亿总量、时间窗末端、跨供应商同名模型、分位数与来源标记有回归。真实 v34 schema 升至 v35 保留旧行、旧字段及消息。

## 设备人工验收清单（尚未执行）

1. 升级前备份；覆盖安装后核对版本、已有会话、人物资料、统计记录与 API 配置。
2. 上传两张合成头像/壁纸，删除一条历史，离开重进和切换主题后确认不复活；活动图片保持，另一条仍可恢复。恢复旧备份确认不撤销本机删除，再主动上传同图可以重新收录。
3. 深浅模式逐一选择 12 款纯色；三种主题分别配浅色与深色壁纸，检查思考圆环、胶囊、开关、选中项、正文、页脚、菜单与弹窗文字。
4. 分别只开启“阅读样式应用于普通对话”和“字体应用于普通对话”，验证两个选项互不强迫；用户/助手/思考正文及普通分栏资料正确，代码块保持等宽。
5. 从聊天顶部开启多方向回复，选择 2/3/4 个方向并发送，验证选择、自行决定、其他、稍后重开、失败重试和取消。
6. 创作中新建无人物资料的作品并直接写作，再添加人物、世界和世界书；检查作品搜索、置顶、复制、隐藏与删除。取消某人物参与后不再注入，但重新选择保留定制内容。
7. 在故事工作台直接管理会话设定和时间线：增删改、启停、当前时间、全历史/增量提取、取消/断点继续、草稿审核；收起后后台刷新不自动展开。修改写作要求后立即进入模型设置，确认新值已保存。
8. 使用合成世界书导入、阅读兼容预检、保存独立副本、启用词条、绑定当前故事；验证未绑定/禁用/不匹配/预算不足的区别。导入高级扩展保持提示，不假设完全兼容外部客户端。
9. 用长合成会话手动压缩，查看并编辑摘要；制造网络失败/输出截断，检查旧摘要和原文仍在。修改/排除被覆盖消息后验证摘要失效，再生成正确摘要；真实模型的摘要质量仍需阅读确认。
10. 普通与创作会话发送、方向选择、摘要/提取、命名、取消和重试后核对统计用途与次数；对照服务端 usage 检查实报/估算、缓存与思考子集。服务端未上报数据不应显示为精确账单。
11. 两种首页布局、大字体、横屏、软键盘、系统返回、长文本滚动与流式完成保持位置；无障碍标签、点按范围与真实设备性能需一并检查。

本机无已连接设备或可用模拟器，未进行安装、启动、触控、截图或真实第三方模型验收。自动测试使用合成数据、本地 HTTP 和 Robolectric，不能替代这些设备检查。导入偏好 XML 后仍需重启应用。APK 使用 Android Debug 证书，非正式生产签名。

---

# Echo 2.8.5 验收记录

版本 2.8.5/191；Room v34（20 实体）。本版把首页、设置和角色创作工作台的实际数据与操作统一起来，并保留历史外观资料。

## 自动验证与发布

`compileDebugKotlin`、`testDebugUnitTest`、`lintDebug`、`git diff --check` 和 `assembleRelease` 均退出 0；84 套件/643 项通过，Lint 0 Error/88 Warning。APK 为 `Echo-v2.8.5.apk`，arm64-v8a、API 26–34，25,275,889 字节，SHA256 `4EF6DEEA9DA89BD5BCB200721BAE81A24C8FCF1A9C13C387E6B43931259099EE`，Android Debug 证书（非正式生产签名）。公开 Release 下载已逐字节复核；旧远端 Release/标签撤下，本机历史包未删除。

## 人工验收清单

1. 设置→界面与外观切换“聚焦对话/侧栏工作台”，检查底栏和左栏都只有会话、创作、统计、设置四项，底栏不遮挡系统手势区；再切换紧凑列表、继续故事和主题。
2. 打开对话设置，分别收起/展开时间线、会话设定和世界书，切换三个设置分区后确认状态不自动展开；编辑 API 时按连接、密钥、模型分区操作，重试页按错误类型开启规则并检查自适应布局。
3. 在创作页搜索故事真实标题、角色、世界观和叙事模式；验证置顶、重命名、复制、隐藏、批量删除、设定同步，确认删除同时清理消息和故事关系。进入故事检查普通聊天输入、附件、重试、分支和消息操作均可用。
4. 选择合成世界书执行“导入→预检→保存副本→启用/绑定→查看本轮触发”；核对全局规则、故事要求、人物事实、世界书资料、时间线/摘要的来源说明，理解预算优先级不等于模型协议权限。
5. 更换用户、模型、角色或会话头像后，在头像历史横向列表恢复；更换首页/对话壁纸后切换主题，确认当前图片被归档、页面回到主题纯色，再从背景历史恢复。浅色/深色分别检查所有容器、弹窗、菜单和玻璃面板颜色一致。
6. 在外观选择沉浸衬线、清晰无衬线、稿纸等宽，分别查看故事正文；切换细光标、微声波、墨环，生成结束后确认页面保持原阅读位置。

没有可用真机或模拟器，本记录的设备安装、启动、输入法、大字体、横屏、真实 API 和视觉验收仍需人工完成；源码/HTML 预览不能替代 Android 设备检查。

# Echo 2.8.4 验收记录

版本 2.8.4/190；Room v34（20 实体）。本版合并世界书与聊天修复、独立外观选项和两种真实首页，不再将它们列为仅存在于未发版源码的功能。

## 验证与发布

最终 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；84 套件/643 项通过（失败、错误、跳过 0），Lint 0 Error/88 Warning；`git diff --check` 退出 0。`assembleRelease --no-daemon` 退出 0；aapt/apksigner 与复制后哈希验证退出 0，445 个 APK 条目已知隐私模式扫描通过。与上一版证书一致，非正式生产签名。安装包元数据见最新发布说明。没有连接真机或模拟器，以下清单是交付后的人工验收步骤，不表示已经完成安装、启动、设备视觉或真实模型测试。

## 首页与导航人工验收

1. 升级前备份；覆盖安装后确认版本、会话和模型配置保留。
2. 设置 → 界面与外观 → 首页布局，切换聚焦对话/侧栏工作台；分别确认底栏/左栏的会话、创作、统计、设置顺序、选中态及入口一致。
3. 在外观子页切换布局不退出当前页；反复切页、按返回，确认不循环旧入口；聊天、编辑器等详情页隐藏根导航。
4. 搜索会话后切页返回，检查搜索与列表位置；设置子页、统计周期及模型筛选也应恢复。重启后首页布局、紧凑列表、继续故事、配色、阅读和动画组合保留。
5. 开关紧凑列表与继续故事；最新普通会话不会替换故事推荐，隐藏/隐私会话不能进入首页推荐。继续入口打开对应真实故事，无故事时工作台引导创建。
6. 验证新对话、显式选择模型、搜索、文件夹、置顶、多选、重命名、复制、备份、隐藏与删除。介绍块随列表滚动，搜索/文件夹/多选时收起，不挡住操作。
7. 使用窄屏、横屏、较大系统字体、浅深色和自定义背景检查文字对比、触控范围与遮挡；创作分类可横向滚动。两布局共用主题色和组件，没有设备截图可替代此步。
8. 导入备份后按提示重启，加载恢复的外观设置；应用内修改设置即时生效。

## 世界书、聊天与外观人工验收

1. 从角色与创作页或设置的世界书区域选择合成 JSON，核对格式、条目数和兼容警告；同名导入只新增，取消不落库，任一写入失败时不留下半本资料。
2. 导入副本默认关闭；高级/未知语义词条默认停用，确认兼容损失不会自动启用。原始扩展未保存，不宣称与外部客户端完全一致或可无损再导出。
3. 检查并启用书目、词条后，在对话/故事高级设置打开世界书；验证“全部已启用”、明确“仅选中且为空”、指定书目的区别。关闭总开关后保留选择，导入不自动绑定。
4. 本轮输入和最近 4 条有效消息能触发完整短语；全局教学文案和旧回复变体不触发。大条目超出 1500 估算 token 预算时跳过，后续小条目仍可入选。数字表示预算保留顺序，不是指令权限。
5. 两个人物卡保留各自事实和说话方式，用户全局/故事规则不被重复文学铁律挤占。没有记忆记录但存在当前故事时间时，模型上下文仍包含该时间；摘要不冒充当前时间。
6. 长回复结束后保持阅读位置、气泡不因落库暂时消失；验证新用户消息、分支生成、取消、保存失败和切换会话。重新进入生成中的会话应继续显示当前分支正文，真机交互仍需实际操作。
7. 纯图片、图片加文字、文件附件分别重新生成，确认原附件继续发送且不重复新增用户消息；损坏附件应报错并保留旧回复。
8. 同时更改故事角色、场景、摘要、提示词与世界书后立即发送，确认全部新设置共同生效；连续保存以最后一次为准。压缩后也只按原历史的最近 4 条有效消息触发世界书。

主题预设（晴空、夜航、索引，保留经典默认）、独立创作阅读样式（沉浸叙事/简洁正文/分栏上下文）和流式动画（细光标/微声波/墨环）已接入设置。首页方案 01 聚焦对话与 02 侧栏工作台已落地，其他四种仍为设计预览。 不能把 HTML 预览截图当作 Android 视觉验收。

9. 在设置→外观分别切换主题、创作阅读样式和流式动画；离开设置再进入、重启应用后保留组合。三种主题分别验证浅色/深色，不覆盖明暗模式。
10. 在普通对话和故事的连接、思考、流式输出阶段观察所选动画；系统关闭动画时显示静态标记，不影响生成。长回复完成仍保持阅读位置。
11. 阅读样式仅改变故事正文，Markdown、消息操作保留。分栏上下文在宽屏并排、窄屏折叠，显示已保存人物/世界观/时间/世界书选择，不代表本轮实际触发结果；资料可展开滚动、打开故事设置。


APK 元数据、签名性质及校验值见 [最新发布说明](release-notes/latest.md)。历史 APK 仅本机保留，旧平台对象与缓存未核查，不声称普通提交已清除历史隐私对象。
