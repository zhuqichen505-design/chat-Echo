# Echo - AI API 助手 Android 应用

## 项目概述

Echo 是 Android 原生多模型 API 客户端，支持对话、角色扮演、长上下文和本地备份。

**当前源码版本**：v2.9.14（versionCode 249，已发布）

**数据库版本**：40（25 个实体），显式迁移 `MIGRATION_39_40`，schema 导出至 `40.json`。

**当前版本（2026-12-04，2.9.14/249）**：① 主题体系精简与三套主题特色重构——将「放映室 (`screening`)」「声呐 (`sonar`)」「拾页 (`folio`)」归档至仓库 `design/archived-themes/`（不编入 APK，旧存档 ID 经 `sanitize()` 安全回退至 `existing`），活跃主题精简为 12 套（7 维结构仍 100% 互异）；从浅深色板、字体家族、圆角阶梯、段落缩进与代码高亮五维重塑「毛边文库」「漆匣」「晨刊」并全量通过浅/深双模式 WCAG AA 对比度校验；② 外观设置悬浮展开列表——「正文排版方式」与「正文字体」改为 `EchoAnchoredDropdownPopup` 浮层展开，不挤压下方内容并实时预览字形；③ 修复 API 配置顺序同步——`AiRepository` 统一 `sortApiConfigsByOrder`，`ChatModelSelectors` 不再将当前模型强制置顶，`ChatViewModel` 实时订阅 `getAllApiConfigs()` 变更并刷新；④ API 配置管理三大交互优化——卡片略微收紧上下与行间留白且保持排版美观，`SmoothReorderState` 新增 `ReorderAutoScrollController` 与 `ApiConfigTab` `verticalScroll` 结合实现拖至屏幕边缘自动平滑滚页，标题栏右侧改为可展开的「全部 API (N)」悬浮快捷列表；⑤ 未完善 API 草稿保存与启用校验——新增 `ApiConfigValidation`，填写任意内容即可保存为默认停用草稿，四层校验拦截未满足原有完整要求（有效接口地址、非空 API Key、合法默认模型）的启用与设为默认操作；⑥ 同步更新 `UI_THEME_DESIGN_SPEC.md`、「设置 → 关于 → 本次更新 / 功能特性」及回归测试（103 套件 / 1,245 项测试）。Room 保持 v40（25 个实体）与便携备份格式不变。冻结验收 `20261204-224620-766` 脚本 / Gradle 退出 0，526.262 秒；103 套件 / 1,245 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 45 秒；`Echo-v2.9.14.apk` 46,048,479 字节，SHA-256 `7caf23365c15fac4f08c1b9c33df1b377eaa749dd26812445bb2360d1972f1d6`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 181 张位图与 2.9.13 一致，DEX 8,454,260 字节（-11,936 字节）、唯一字符串 35,491 条（+90 / -102），42 条新增可读中文与 48 条新增 ASCII 人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 258 → 259 文件（257 → 258 APK），全部历史包保留。未连接真机，真机观感与交互手感待人工实机复验。

发布核验：版本提交 `97f64c8` 与 annotated 标签 `v2.9.14`（对象 `425575f`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.14 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（46,048,479 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.13` Release 及远端旧标签 `v2.9.13`，本机全部历史标签与全部历史 APK 保留（259 文件 / 258 APK）。

**上一发布版本（2026-12-04，2.9.13/248）**：① API 模型列表兼容方括号前缀与后缀命名——新增 `ModelNameSanitizer`（`AiRepository` 与 `SettingsApiConfigDialog` 共用），放宽 `[` / `]` 过度首尾拦截以支持中转站常见的 `[渠道]模型名` 及后缀方括号命名，同时继续拦截控制字符、首尾引号/反斜杠、未闭合或反向括号及残缺 JSON 数组碎片；② API 模型拉取真实失败原因诊断——新增 `ModelFetchErrorFormatter` 并接入 `SettingsApiConfigDialog` 与 `AiRepository`，清晰展示 DNS 解析失败、连接/读取超时、HTTPS/TLS 握手异常、连接被拒绝/中断、HTTP 状态码（自动提取 JSON 错误或 HTML `<title>`）、非 JSON 响应、模型清单为空、HTTP 白名单拦截与 Key 冷却等真实原因并自动脱敏回显密钥；③ 对话流式自动跟随与思考面板展开防裁切修复——`ChatScrollPolicy` / `ChatScreen` 计入 `afterContentPadding` 实测底距、隔离程序化滚动与真实用户拖动、平滑 `scrollBy` 拉回底部锚点并补齐 70ms 节流尾帧；`ChatMessageComponents` 在流式生成期间改为纯淡入淡出不做高度裁切动画、静态消息顶部锚定展开；④ 新增 `ModelNameSanitizerAndFetchErrorTest`（5 项）、`StreamingScrollAndThinkingTest`（7 项）与 `ChatRetryRepositoryTest` 回归测试（1 项）并同步更新「设置 → 关于 → 本次更新 / 功能特性」（103 套件 / 1,240 项测试）。Room 保持 v40（25 个实体）与便携备份格式不变。冻结验收 `20261204-204015-037` 脚本 / Gradle 退出 0，559.047 秒；103 套件 / 1,240 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 41 秒；`Echo-v2.9.13.apk` 46,048,483 字节，SHA-256 `100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.12 一致，DEX 8,466,196 字节（+15,052 字节）、唯一字符串 35,503 条（+119 / -30），46 条新增可读中文与 73 条新增 ASCII 人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 257 → 258 文件（256 → 257 APK），全部历史包保留。未连接真机，覆盖安装、模型拉取诊断卡片、流式贴底跟随与思考面板展开待人工实机复验。

发布核验：版本提交 `9447325` 与 annotated 标签 `v2.9.13`（对象 `a28fe37`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.13 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 `v2.9.12` Release 及远端旧标签 `v2.9.12`，本机全部历史标签与全部历史 APK 保留（258 文件 / 257 APK）。

**上一发布版本（2026-12-02，2.9.12/247）**：① 全量 15 套外观主题特点与细节深度优化——全部 15 套预设实现页面底纹、框饰、版头、分隔线、Markdown 标题饰样、消息元信息与代码块高亮 7 维 100% 互异，接入站酷小薇与霞鹜新晰黑内置字体排版，逐套深化底纹/框饰/字标/分隔线/前导标/表格/引用块（修复多行引用左竖线固定 24dp 高度缺陷）与 15 套代码语法高亮（浅/深双模式核心语义色对比度均 ≥ 4.5:1），设置页升级实时响应浅深色模式的微缩材质预览卡并同步 `UI_THEME_DESIGN_SPEC.md`；② 对话页消息底栏 5 项交互与图标优化——用户消息下方交换「收藏」与「仅修改内容」位置、模型回复下方交换「收藏」与「编辑回复」位置，「仅修改内容」与「编辑回复」统一使用铅笔符号（`Icons.Default.Edit`），用户消息更多菜单「重新编辑」启用全新复合矢量符号 `EchoEditRegenerateIcon`（前景铅笔 + 后方顺时针重新生成箭头），用户与模型消息下方全部仅显示符号的功能按键（上一版/下一版/复制/编辑/分支/引用/重新生成/更多操作）支持长按弹出悬浮提示（`FooterTooltipActionButton`，不抢占输入法焦点且兼容自由小窗坐标校准）；③ 新增 5 项单元与 Robolectric 回归测试并同步「设置 → 关于 → 本次更新 / 功能特性」（101 套件、1,222 → 1,227 项）。Room 保持 v40（25 个实体）与便携备份格式不变。冻结验收 `20261202-031726-018` 脚本 / Gradle 退出 0，343.616 秒；101 套件 / 1,227 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，4 分 42 秒；`Echo-v2.9.12.apk` 46,048,483 字节，SHA-256 `b638c1200af3149008e6468d900685e189b8df35b8f55071d6df15bf885aa075`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 181 张位图与 2.9.11 一致，DEX 8,451,144 字节（+61,916 字节）、唯一字符串 35,413 条（+128 / -59），24 条新增可读中文人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 256 → 257 文件（255 → 256 APK），全部历史包保留。未连接真机，15 套主题浅/深双模式观感与消息底栏长按悬浮提示交互待人工实机复验。

发布核验：版本提交 `e3c7e44` 与 annotated 标签 `v2.9.12`（对象 `5b0f5f7`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.12 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已撤下远端旧 v2.9.10 Release 及远端旧标签 `v2.9.10` / `v2.9.11`，本机全部历史标签与全部历史 APK 保留（257 文件 / 256 APK）。

**上一发布版本（2026-12-01，2.9.11/246）**：① 悬浮窗输入框选区光标样式统一——保持 `EchoNativeTextField.kt` 及既有悬浮窗防错位坐标定位逻辑不动，将 `EchoEditorSelectionHandles.kt` 的选区拖拽手柄统一为与全屏模式一致的标准 `25dp` 水滴光标（`40dp` 触控热区、按左右与 Bidi 方向对齐尖端、遵循 `LocalTextSelectionColors`）；② 悬浮窗消息文本选区光标错位修复——新增 `EchoSelectionContainer.kt` 并替换 `ChatMessageComponents.kt` 中模型回复、用户消息及引用/工具详情共 3 处 `SelectionContainer`，通过局部作用域 `WindowManager` 代理按实测漂移 `positionInWindow() - (positionInRoot() + hostViewLocationInWindow)` 克隆校准 `TYPE_APPLICATION_SUB_PANEL` 手柄位置并在内部恢复真实 `LocalView`，全屏模式零侵入；③ 新增 `FloatingSelectionHandleTest`（6 项单元与 Robolectric 回归测试）并同步更新 `SettingsScreen.kt` 关于页与 `ApiChatExperienceUpgradesTest`（101 套件、1,216 → 1,222 项）。Room 保持 v40（25 个实体）与便携备份格式不变。冻结验收 `20261201-210159-710` 脚本 / Gradle 退出 0，514.162 秒；101 套件 / 1,222 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 33 秒；`Echo-v2.9.11.apk` 46,015,715 字节，SHA-256 `511a87697a78d79f67eef4402b4ac377b58aadde17179b2a306062c08a91ee6b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.10 一致，DEX 8,389,228 字节（+4,732 字节）、唯一字符串 35,345 条（+42 / -25），7 条新增可读中文人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 255 → 256 文件（254 → 255 APK），全部历史包保留。已在 Android 平板真机完成覆盖安装及自由悬浮窗/全屏实测通过（模型回复、用户消息、输入框中段与首字水滴光标、拖拽扩选、移动窗口跟手及全屏无回归，`logcat` 零崩溃）。

发布核验：版本提交 `907b8ae` 与 annotated 标签 `v2.9.11`（对象 `bc8c40c`）已推送并核验远端 main / peeled 标签一致；因本机 `gh` 认证令牌失效，GitHub Release `v2.9.11` 上传待用户运行 `gh auth refresh -h github.com` 重新授权，按安全策略暂未撤下远端旧 v2.9.10 Release / 标签，本机历史标签与全部历史 APK 保留。

**上一发布版本（2026-12-01，2.9.10/245）**：① 普通对话开启时间线时关闭通道 B 自动静默写入会话设定——`AiRepository` 与 `ChatViewModel` 在普通对话启用时间线时跳过通道 B 对 `conversation` 设定的后台静默写入，统一交由时间线与设定审阅确认；② 时间线与设定提取捕捉用户输入明确声明——`TimelineMemoryHelper`、`SessionSettingReconciler` 与 `AiRepository` 强化提示词并补充显式设定/称呼/规则声明（如【注意：……】）本地捕捉与冲突对照；③ 消息菜单调整——`ChatMessageComponents` 将「原地精修 (Diff)」移至「从上下文中排除」下方；④ 双端原地精修 (Diff) 修复——`CreationWorkbenchModels`、`AiWorkbenchRuntimeHelper`、`AiRepository`、`TextDiffHelper`、`ChatViewModel`、`ChatScreen` 与 `InPlaceDiffRefineDialog` 修复零改动返回与纠错重试、单换行分段与按句差分算法，修复「对比原文 Diff / 精修全文」双预览效果；同步更新 `SettingsScreen` 关于页及单元测试（100 套件、1,210 → 1,216 项）。Room 保持 v40（25 个实体）与便携备份格式不变。冻结验收 `20261201-165335-596` 脚本 / Gradle 退出 0，362.41 秒；100 套件 / 1,216 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，341.958 秒（5 分 42 秒）；`Echo-v2.9.10.apk` 46,015,715 字节，SHA-256 `9e5d662dbb1dccd2016b8fa2741a3a9a12ddddaa25c343ae0330b3be6193c14e`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.9 一致，DEX 8,384,496 字节（+22,412 字节）、唯一字符串 35,334 条（+102 / -49），50 条新增可读中文人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 254 → 255 文件（253 → 254 APK），全部历史包保留。未连接真机，真机覆盖升级及 4 项修复实机表现待人工验收。

发布核验：版本提交 `b883aa2` 与 annotated 标签 `v2.9.10`（对象 `e2f68ad`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.10 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（46,015,715 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.9 Release 与标签，本机 `v2.9.9` 标签（`5170dfb`）与全部历史 APK 保留。

**上一发布版本（2026-11-30，2.9.9/244）**：① 「关于我」与自定义偏好单会话开关（默认关闭）与全局总开关——Room 由 v39 显式升级至 v40（`MIGRATION_39_40`，导出 `40.json`），为 `Conversation` 新增 `enablePersonalization`（默认 `0`/`false`，迁移旧会话与旧便携备份均默认关闭，分支与复制对话继承）；普通对话「对话设置 → 提示与记忆」新增「“关于我”与自定义偏好」开关，角色扮演始终物理隔离；设置页恢复暴露全局总开关（`PersonalizationSettings.enabled`），关闭一键停用且保留已填内容。② 全局提示词、内置基础规范与创作教学指引开关补齐（默认关闭）——新增 `globalSystemPromptEnabled`、`defaultAssistantBasePromptEnabled` 与 `globalRoleplayPromptEnabled`（均默认 `false`），彻底取消默认或清空时的强制兜底注入（含 `DEFAULT_FICTION_TEACHING_GUIDELINES` 与 `basePrompt`）。③ 全仓细节优化开关化与默认关闭治理——新增 `showStoryStudioHud`、`enableChapterBeatInjection`、`enableForeshadowingInjection`、`enableCodexProgressionInjection`、`enableStyleDnaInjection` 并在设置页（提示词与记忆 / 外观与界面）与创作工作台对应分区联动展示；统一将 `macroEngineEnabled`、`regexEngineEnabled`、`enableSettingContinuityAnchor`、`enablePlotChunkRecall` 默认值调整为 `false`；修复 `ChatViewModel.applyCurrentModelOption` 切换模型时保留全部会话级高级字段；同步更新「设置 → 关于 → 本次更新 / 功能特性」。冻结验收 `20261130-013929-892` 脚本 / Gradle 退出 0，302.36 秒；100 套件 / 1,210 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 41 秒（341.644 秒）；`Echo-v2.9.9.apk` 45,999,327 字节，SHA-256 `4c86e83f4fbe71477c39030ac89a1676ca4d829873de34a8012a24220dd47528`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.8 一致，DEX 8,362,084 字节、唯一字符串 35,275 条（+158 / -85），72 条新增可读中文人工逐条核验完毕、隐私扫描新增命中 0。发布目录排他复制 253 → 254 文件（252 → 253 APK），全部历史包保留。未连接真机，真机 v39→v40 覆盖升级、单会话「关于我」开关及全仓默认关闭细节开关待人工验收。

发布核验：版本提交 `ac99718` 与 annotated 标签 `v2.9.9`（对象 `5170dfb`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.9 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.8 Release 与标签，本机 `v2.9.8` 标签（`d5c89f5`）与全部历史 APK 保留。

**上一发布版本（2026-11-29，2.9.8/243）**：① P0 前缀缓存深化与可观测性——思考/联网动态能力提示下沉至 Zone 3 `<runtime_turn_context>`，System Prompt 按方案 A 稳定度排序且中途改动即时生效（无冻结快照、无打断弹窗），同模型单批支持同前缀滚动摘要压缩，`LT` 长对话 24 轮以上按 4 轮阶梯滞后截断；Room 持久化 `ApiUsageStat.cacheCreationTokens`，统计页新增「缓存写入」胶囊，上下文弹窗新增「最近一轮前缀缓存诊断」卡片。② P1 无损语气控制、高级采样、完整世界书、宏/双模式正则/手动 OOC 与记忆补齐——三段式人格独立开关默认关闭且永不覆盖原 `aboutUser`，普通对话语气工具开关默认关闭实现零迁移成本；非 Claude 温度上限解锁至 2.0 并新增折叠式高级采样参数抽屉（无 Assistant Prefill）；双端通用完整世界书引擎（次关键词 4 逻辑、正则/整词/概率、`Sticky/Cooldown/Delay`、`historyHash` 防回滚、3 层递归、`@D` 深度插入、SillyTavern 无损导入导出与命中透视）；统一宏引擎（环境变量与会话变量）、双模式正则（展示态卡片折叠 / 发送态按深度清洗）、辅助模型手动 OOC 审校（不污染气泡），以及 SQLite FTS5/FTS4 分词索引、记忆轨迹观测面板与 M3 多查询 RRF + 第 4 桶远古唤醒。③ P2 双端可控原地 Diff 改写、长篇创作工作台与创作 UI 排版重设计——普通与创作双端通用「原地精修 (Diff)」（整条或连续自然段选区、自定义提示 + 快捷方向、红绿行内对照、多候选切换与无损版本撤销）；创作模式新增章节大纲/场景节拍（`StoryChapter` / `SceneBeat`）、伏笔台账（`ForeshadowingItem`）、角色/世界书演进补丁（Codex）、样本文风 DNA / 可编辑中文 AI 腔黑名单 / `ProsePriorityMode`、断点续扫逐章 Map-Reduce 拆书导入及 Markdown / EPUB 3 整书导出；重设计创作对话顶部极简 Studio HUD 状态条与 5 分区统一创作面板，同步更新 `UI_THEME_DESIGN_SPEC.md` 与「设置 → 关于 → 本次更新 / 功能特性」。Room 显式升级至 v39（25 实体，`MIGRATION_38_39`，导出 `39.json`），便携备份同步兼容 v39 与旧版 v38 / v37 快照。冻结验收 `20261129-213732-194` 脚本 / Gradle 退出 0，321.89 秒；100 套件 / 1,204 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，6 分 04 秒（364.048 秒）；`Echo-v2.9.8.apk` 45,999,327 字节，SHA-256 `34acd591098fa91759a4fe9a2200309fd8d55a69364fd0346dad2bafa520273d`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 7 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.7 一致，DEX 8,329,176 字节、唯一字符串 35,202 条（+3,594 / -2,075），隐私扫描新增命中 0。发布目录排他复制 252 → 253 文件（251 → 252 APK），全部历史包保留。未连接真机，真机 v38→v39 覆盖升级、创作工作台排版、双端 Diff 改写与真实网关缓存统计待人工验收。

发布核验：版本提交 `cd34f4b` 与 annotated 标签 `v2.9.8`（对象 `d5c89f5`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.8 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.7 Release 与标签，本机 `v2.9.7` 标签（`44cec09`）与全部历史 APK 保留。

**上一发布版本（2026-11-29，2.9.7/242）**：① 长对话记忆冲突与时间线防混淆修复（普通对话与创作/角色扮演同步生效）——`PersonalizationManager` 拆分 `DEFAULT_STRUCTURED_MEMORY_ROLE_PROMPT` 避免旧文本规则干扰 JSON 仲裁，`SessionSettingReconciler` 支持单轮会话设定增量冲突覆盖并在审阅卡对照展示「原设定 → 新设定」；`ChatContextAssemblyHelper` / `RoleplayRepository` / `TimelineMemoryHelper` / `AiRepository` 为早期节点与召回块加注相对时间差与「已发生 · 非今日待办 / 冲突以最新状态为准」边界。② M3 独立增量剧情分块与 M2 全对象低噪向量检索——大窗口压缩采用 `<segment_time>/<segment_summary>/<rolling_summary>` 双段输出仅落盘本批独立事件并自动屏蔽旧版累计快照分块（支持一键从头重建升级）；向量检索扩展覆盖全局记忆、会话设定、时间线与独立剧情分块四类对象，修复时间线 SQL 列名（`eventContent`）映射，新增绝对相似度门槛（`>= 0.32`）与 Top-1 自适应带宽降噪；`LongTermMemoryEngine` 优化小语料 BM25 平滑与中文高频停用词表。③ 全仓硬编码审查与清理——移除 `AiRepository.isHighPriorityDirective` 与 `LongTermMemoryEngine.inferCategory` 中对 `"老板"` 等普通称谓词的脆弱硬编码，`TimelineMemoryHelper.estimateTimeSpanJumpDays` 标记弃用仅兼容历史测试。④ 长对话时间线与会话设定可读性及检索工作台——新增 `MemoryTimelineBrowseHelper` 与 `MemoryTimelineBrowseComponents`，升级 `ChatMemorySection`、`ChatTimelineSection` 与 `TimelineReconcileDialog`，支持空格多词 AND 搜索、`#序号` 定位、关键词高亮、分类/置顶/阶段筛选与直达、正倒序切换、长文折叠展开、全屏工作台与右侧滑块快跳。Room 保持 v38（22 个实体）与便携备份格式不变。冻结验收 `20261129-171738-320` 脚本 / Gradle 退出 0，395.339 秒；99 套件 / 1,185 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，6 分 33 秒；`Echo-v2.9.7.apk` 45,786,335 字节，SHA-256 `b7dd344075d187153570e087adee4db380b8bef920478b8d0fa70fe11f3d5313`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过）、`resources.arsc` 与 186 张位图与 2.9.6 一致，DEX 7,816,528 字节、唯一字符串 33,683 条（+401 / -115），隐私扫描新增命中 0。发布目录排他复制 251 → 252 文件（250 → 251 APK），全部历史包保留。未连接真机，真机覆盖升级、真实模型/Embedding 网关与长列表工作台手感待人工验收。

发布核验：版本提交 `4c3c672` 与 annotated 标签 `v2.9.7`（对象 `44cec09`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.7 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（45,786,335 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.6 Release 与标签，本机 `v2.9.6` 标签（`91af084`）与全部历史 APK 保留。

**上一发布版本（2026-11-27，2.9.6/241）**：① M1 长期记忆全链路升级——新增 `LongTermMemoryEngine`（统一中英 2/3-gram + BM25 + 实体权重 + 分类衰减 + ACT-R 访问热度 + 1-hop 关联扩散 + MMR 去重），修复 `AdvancedMemoryEngine` 中文分词缺陷并取消 `LIMIT 80` 截断；Room 升级至 v38（22 实体，`MIGRATION_37_38`），为 `memory_items` 新增分类/重要度/置顶/冲突软归档演化链并把旧 `global` 归一为 `user`；接入本地门控过滤器、SmartAdd JSON（`ADD/MERGE/CONFLICT/SKIP`）仲裁、冲突软归档一键恢复及 `auto`/`review` 写入模式解耦，记忆预算随上下文窗口动态扩展至最高 8,000 tokens。② M2 可选 Embedding 语义向量检索（默认关闭）——新增 `SemanticEmbeddingEngine`、`AiApiService.createEmbeddings`、`RetrofitClient.getEmbeddingService` 与 `vector_embeddings` 表，支持独立绑定 OpenAI 兼容 `/embeddings` 接口与模型、`embeddingSpaceId` 空间防混维、分批建索及 RRF ($k=60$) 融合；关闭或无嵌入模型时无缝退回 M1 全流程。③ 设定/时间线防遗忘近端锚点——保持 Zone 1 静态系统前缀字节不变以保留 KV 缓存命中，在 Zone 3 注入场景相关 `<active_continuity_anchor>` 强化设定与时间线遵守。④ 分批持久化断点续传、敏感内容三阶隔离、超额分段压缩与 M3 剧情分块记忆——压缩默认增量续压（单设从头重建）并每批落盘 `conversation_summary_chunks`、实时汇报批次进度；角色扮演/故事模式启用中立客观档案体提示词与细粒度分批，遇安全拒答按「二分拆批隔离 → 辅助模型接力 → 脱敏结构化本地占位摘要」降级且不计入 Key 冷却；解除上下文超额压缩死锁；≥4 段分块自动启用 HypaV3 四桶召回，对话管理面板支持星标置顶伏笔。便携备份同步支持 v38 字段/分块并兼容导入旧版 v37 备份。冻结验收 `20261127-012816-661` 脚本 / Gradle 退出 0，510.29 秒；98 套件 / 1,177 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，302.558 秒；`Echo-v2.9.6.apk` 45,720,799 字节，SHA-256 `7f8452d6aa384d9408aa5bd833c7c962ae80816be234ebe6b9aae43b809d4c7c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 6 项变更，CRC 全通过）、186 张位图与 2.9.5 一致，DEX 7,701,416 字节、唯一字符串 33,397 条（+610 / -119），隐私扫描新增命中 0。发布目录排他复制 250 → 251 文件（249 → 250 APK），全部历史包保留。未连接真机，v37→v38 覆盖升级、真实 Embedding 网关与长对话压缩表现待人工验收。

发布核验：版本提交 `5adc5d3` 与 annotated 标签 `v2.9.6`（对象 `91af084`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.6 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（45,720,799 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.5 Release 与标签，本机 `v2.9.5` 标签（`84bb523`）与全部历史 APK 保留。

**上一发布版本（2026-11-26，2.9.5/240）**：① 提示词前缀缓存全面改造——新增 `PromptCacheHelper`、`AnthropicCacheControl`、OpenAI/OpenRouter 粘性路由字段（`prompt_cache_key` / `session_id` / `cache_control` / `X-Session-ID`）与设置页开关/TTL（5m/1h），Anthropic 落地三断点（方向规划四断点）滑动缓存，重构三区前缀稳定性（静态 `system` Zone 1 + 只追加历史 Zone 2 + 关键词世界书/跨会话记忆/单轮 `replyDirection` 后置至当前轮尾注 Zone 3），取消 `<session_memory>` 每轮按提问重排并采用确定性 `<session_timeline>` 窗口 + 预算溢出 80% 阶梯滞后截断，新增内存级 `PromptCacheSnapshot` 未命中归因诊断。② 4 项关联隔离与配置修复——`RoleplayViewModel` 新建故事写入 `roleplay`/`story` 标签、`RoleplayRepository`/`ChatViewModel` 消除会话记忆重复注入、`AiRepository` 向 `EchoToolHub` 透传 `isRoleplay`、`SettingsApiConfigDialog` 编辑保存保留未修改高级参数。③ 10 项交互与视觉优化——对话全内容搜索（含思考）与右侧列表底部空白修复、API 配置页悬浮下拉 `EchoAnchoredDropdownPopup`/顶部添加/去星星/读取模型前置折叠、首页返回先退多选/搜索态、创作字体默认系统并内置 4 款开源中文字体与实时缩微预览卡、14 款纯色背景色值重调。Room v37 / 20 个实体、消息与备份格式不变。冻结验收 `20261126-225459-447` 脚本 / Gradle 退出 0，582.7 秒；97 套件 / 1,161 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，472.517 秒；`Echo-v2.9.5.apk` 45,655,059 字节，SHA-256 `a5aacfeeaedd6ab064b8baf7eae0ed6431496545efa4cd8f11e3ffba27609dc2`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（+4 个内置开源字体文件）、186 张位图一致，DEX 7,530,324 字节、唯一字符串 32,906 条（+210 / -84），隐私扫描新增命中 0。发布目录排他复制 249 → 250 文件（248 → 249 APK），全部历史包保留。未连接真机，真实网关缓存命中表现、字体/纯色观感及交互手感待人工验收。

发布核验：版本提交 `39d6869` 与 annotated 标签 `v2.9.5`（对象 `84bb523`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.5 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（45,655,059 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.4 Release 与标签，本机 `v2.9.4` 标签（`a6e5ffa`）与全部历史 APK 保留。

**上一发布版本（2026-11-26，2.9.4/239）**：① 创作阅读页与正文字体扩展——`EchoStoryReadingStyle` 由 3 项扩展至 6 项（沉浸叙事 `IMMERSIVE`、纯净直排 `PLAIN`、双栏对照 `SPLIT`、书页典籍 `BOOK`、紧凑速览 `COMPACT`、剧本分镜 `SCRIPT`），`EchoStoryFont` 由 3 项扩展至 8 项（内置思源 `LITERARY`、现代无衬线 `CLEAR`、打字机等宽 `TYPEWRITER`、跟随系统 `SYSTEM`、经典宋体 `SYSTEM_SERIF`、精印书宋 `PRINT_BOOK`、轻盈细黑 `ELEGANT_LIGHT`、随笔手写 `CALLIGRAPHY`），通过 `StoryReadingComponents`（`storyReadingMetricsFor` / `readingFontSpec` / `LocalEchoStoryReadingStyle`）、`MarkdownText`（`resolveParagraphStyle`）、`ChatScreen`（动态消息间距）与 `ChatMessageComponents`（细引线/书签双竖线/剧本分镜横线用户消息样式）联动生效，设置页提供实时预览卡。② 新建 `UI_THEME_DESIGN_SPEC.md`——沉淀全 15 套主题架构、设计令牌、对比度红线、共享组件规则、5 阶段变更 SOP 与自动同步更新机制，并在工作区 `AGENTS.md` §5 及 `WORKFLOW_GUIDELINES.md` 登记索引。③ API 配置界面与拖拽修复——`SettingsScreen` 删除配置卡片 `apiType`（`OPENAI`）文字，将顶部「新对话默认 API」改为默认收起的列表选择器（选择未启用配置时通过 `EchoConfirmDialog` 确认「设为默认并启用」）；`SettingsApiConfigDialog` / `SettingsApiKeyRotation` 新增顶部四分区快跳栏（`连接` / `密钥` / `模型` / `其他`）及滚动联动高亮，将模型对话头像与多 Key 轮询（新增 `embeddedInCard` 模式）迁入底部「其他」分区，默认与已配置模型前置、接口拉取列表置后，Key 条目去除 `(停用)` 后缀、上下移位箭头改为左右横排；`SmoothReorderState` 与 `ChatMessageComponents` 修复拖拽仅单卡抬升（`getItemLift(key)`）、不等高槽位公式、松手让位项双倍回弹、落座与抬升回落并行收尾及手柄缩放位移补偿，排队消息补充 `key(msg.id)`。Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261126-164421-224` 脚本 / Gradle 退出 0，1981.789 秒；96 套件 / 1,147 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，1989.602 秒；`Echo-v2.9.4.apk` 25,705,611 字节，SHA-256 `1ffa00342690f95e49b726d5883c75b5e8a0ee1b2a49c98ef81ee760c81657a8`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目、条目名集合、`resources.arsc` 与 181 张位图均与 2.9.3 一致，DEX 7,491,580 字节、唯一字符串 32,780 条（+150 / -68），隐私扫描新增命中 0。发布目录排他复制 248 → 249 文件（247 → 248 APK），全部历史包保留。未连接真机，新增阅读排版/字体视觉、API 配置交互及 Key 拖拽动画手感待人工验收。

发布核验：版本提交 `6a3d061` 与 annotated 标签 `v2.9.4`（对象 `a6e5ffa`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.4 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（25,705,611 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.3 Release 与标签，本机 `v2.9.3` 标签（`da3cde1`）与全部历史 APK 保留。

**上一发布版本（2026-11-25，2.9.3/238）**：① 全量 15 套外观主题风格化与细节工艺升级——保留并深入落地晴空（`SkyMist` / `SkyCurrents` / `HorizonFade` / 宽圆角排版）与索引（`IndexStock` / 26dp 横格 / 朱红题栏 / 穿孔挂签气泡 / `CatalogHeading`）；补全夜航（双环八向罗盘 + 铆钉）、墨白（瑞士四栏网格 + 模块准星 + `SwissStamp`）、毛边文库（`DeckleEdge` 右缘毛边 + 针脚书脊 + `Colophon`）、棉纸诗笺（天地眉线 + 三点诗节分隔 + `VerseNote`）、拾页（双栏红批注 + 页边圆结）、声呐（雷达同心环 + 45° 切角 + 脉冲分隔 + 切角 HUD 元数据框）、构型（红/蓝/黄三原色块与 ●■▲ 字标 + 粗描边 + 硬阴影）、青瓷（冰裂开片 + 玉釉/暖金双唇边 + 瓷环分隔）、蓝图（L 形双轴标尺 + CAD 图签角框）、漆匣（闭合回纹描金页框 + 金朱双线菱结）、晨刊（三栏报纸线 + 三线刊头 + `PressDateline`）与经典（液态玻璃气泡高光 + 渐隐分隔线），14 套非默认主题拥有互异 `(frameOrnament, headerStyle)` 组合；将「放映室」浅色改造为银盐胶片印样灰 + 影院绒红 + 琥珀金（匹配冷银盐颗粒）与晨刊暖新闻纸彻底区隔。全 15 套双模式文本对比度 ≥ 4.5:1。② 全局 UI 几何与细节一致性——统一 `EchoGlassInputShape` / `EchoGlassSubPanelShape` / `EchoGlassCompactPanelShape` / `EchoGlassIconButtonShape`、按真实轮廓绘制的 `echoThemeHardShadow`、`strongOutline` 粗描边、`EchoThemedDivider` 底部导航与轮次分隔；输入框右上角拖动手柄随外框几何自适应切换圆弧/圆角折线/直角/切角折线，输入逻辑零改动；外观预设色块新增微缩形态预览。Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261125-163209-030` 脚本 / Gradle 退出 0，639.65 秒；96 套件 / 1,139 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，270.427 秒（4 分 30 秒）；`Echo-v2.9.3.apk` 25,689,227 字节，SHA-256 `6f8ca93b3229259d06ab9918d6ee4a1b7e88a3d2a01b79735e197b61bb248e3c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目、条目名集合、资源表与 186 张位图不变，DEX 字符串 32,698 条（+189 / -51），隐私扫描新增命中 0。未连接真机，全 15 套主题真机浅深视觉与各组件一致性待人工验收。

发布核验：版本提交 `f954ff5` 与 annotated 标签 `v2.9.3`（对象 `da3cde1`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.3 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（25,689,227 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.2 Release 与标签，本机 `v2.9.2` 标签已按 `47b081d` 重建、全部历史 APK 保留。

**上一发布版本（2026-11-24，2.9.2/237）**：① 发布此前工作区的时间线 / 记忆提取改动——时间线原依据变更改为二次确认后强行应用（`TimelineBasisChangedException`、`PendingTimelineBasisConflict`、`TimelineBasisChangedConfirmDialog`），设定严格校验不受影响；单轮审阅面板与全量 / 断点工作台支持「推进时空」「时间线事件」「提取设定」各自独立勾选、局部全选 / 全不选与动态禁用，`TimelineEventItem.isSelected` 默认选中并兼容旧草稿。② 新增两套细节主题：「晨刊」（新闻纸纤维 + 印刷对准标 + 裁切角标 + 宋体正文 / 等宽小字 + 1.6em 首行缩进 + 2dp 纸片直角）与「放映室」（胶片颗粒 + 扫描线 / 片边刻度 + 齿孔描边 + 场记板斜纹用户气泡 + 等宽时间码 + 8dp 硬质面板），均含浅深双模式且全部文本对比度 ≥ 4.5:1；外观预设共 15 套。Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261124-011632-331` 脚本 / Gradle 退出 0，394.532 秒；96 套件 / 1,134 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；`git diff --check` 退出 0。Release 构建退出 0，4 分 34 秒；`Echo-v2.9.2.apk` 25,672,843 字节，SHA-256 `dabfd21816956c6c13a17cdfdbaaebd05d2904b9cc450635a7abdd136e6590dd`；v2 签名证书与上版一致（Android Debug 非正式生产签名）；450 条目、资源表与 186 张位图不变，DEX 字符串 32,566 条（+82 / -22），隐私新增命中 0。未连接真机，两套主题视觉、时间线二次确认与勾选交互待人工验收。

发布核验：版本提交 `47b081d` 与 annotated 标签 `v2.9.2`（对象 `85e40a5`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.2 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（25,672,843 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；按仅保留最新版策略已删除远端旧 v2.9.1 Release 与标签，本机 v2.9.1 标签已按 `8869488` 重新创建、全部历史 APK 保留。

**上一发布版本（2026-11-22，2.9.1/236）**：汇总 `b531e30` 三项变更——① 修复 120s 慢响应提示被误判为 `Reconnecting` 并重置计时后在约 150s 显示“连接重试中”的问题（`GenerationUiStateRules.isSlowResponseNotice` / `connectTimerKey`，首字/思考到达或真实重试到来即取消 `slowTimeoutJob`）；② 在保持待确认窗口外框位置与尺寸（上限 440dp、锚定输入栏上方）不变的前提下重构 `ChatPendingReviewPanels` 内部信息排版，并将四条时间线/设定应用路径的成功与失败提示统一迁至聊天页上方横幅（含未关闭弹窗内顶部失败条）；③ 新增三套细节工艺主题——「青瓷」（天青冰裂釉纹 + 双唇高光圆角 + 衬线书题）、「蓝图」（16/80dp 坐标网/十字准星/标尺刻度 + 四角 L 形注册角标 + 等宽标头）、「漆匣」（丝缎横刷漆纹 + 描金内双框/角点 + 1.2em 典籍缩进），均含浅深双模式且全部文本对比度 ≥ 4.5:1。Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261122-223752-258`：脚本 / Gradle 退出 0，774.462 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 22 秒（323.076 秒）；`Echo-v2.9.1.apk` 25,656,459 字节，SHA-256 `be4c300dcd1839ddeae2a90a37bd162d45a67b675b741344fc42043585dc566b`；v2 签名验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.49 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，DEX 字符串 32,500 条（+74 / -25），隐私扫描新增命中 0。发布目录排他复制新增 `Echo-v2.9.1.apk`（245 → 246 文件，244 → 245 APK），全部历史包保留。未连接真机，长等待表现、审阅卡片排版、顶部应用横幅及三套新主题视觉待人工验收。

发布核验：版本提交 `8869488` 与 annotated 标签 `v2.9.1`（对象 `c2d5f63`）已推送并核验远端 main / peeled 标签一致；Echo 2.9.1 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（25,656,459 字节）均与本机一致，正文与 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.49 Release 与标签，本机 `v2.8.49` 标签与全部历史 APK 保留。

**上一发布版本（2026-11-21，2.8.49/235）**：包含两项变更——① 时间线与设定总结自动重试及弹窗重新提取按键：`TimelineMemoryHelper` 新增 `parseIncrementalTimelineResponse` 与 `parseVerifiedModelOutputDetailed`，严格区分合法无新内容（`NO_UPDATE`、无变化表述、合法空 JSON/空数组，不重试）与格式错误/拒绝/残缺 JSON，并修复可选字段 `JsonNull` 触发的误判；`AiRepository`（单轮增量提取、过长事件精简、全量/分段梳理）与 `RoleplaySmartAnalyzer`（故事设定融入分析）统一接入最多 3 次尝试（1 次首试 + 2 次带纠错提示自动重试），不重试取消与 400/401/403/404/413/422 硬性错误、不叠加放大 `RetryPolicy`；`AutoTimelineUpdateResult` / `ProposedSettingBundle` 保留源上下文，`ChatGenerationManager` 支持原子消费与置顶入队，`ChatViewModel` 与 `ChatPendingReviewPanels`（含全屏模式）、`TimelineReconcileDialog`、`EditableSettingProposalDialog` 在提取成功与多次重试仍失败时均提供 `Icons.Default.Refresh`（`重新提取`）图标按键。② API 配置拖拽中选中项跳变修复：`SmoothReorderState` 改为拖拽期间仅视觉位移与平滑让位、松手才执行一次 move；身份判断全部使用稳定 key；目标判定改为条目中心越过相邻条目中心并计入列表间距（API 配置 8dp、Key / 模型 6dp、队列 8dp）；新增拖拽代次与动画 Job 清理；API 配置页拖拽期间忽略数据库回流，覆盖 API 配置、API Key、模型列表与排队消息四处手柄。Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261121-181145-031`：脚本 / Gradle 退出 0，754.762 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 24 秒（324.811 秒）；`Echo-v2.8.49.apk` 25,640,079 字节，SHA-256 `a4fac731f28ba50bdc859febe6f94aa2bb4f10d40931f642ca9621de501bbd53`；v2 签名验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.48 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，DEX 字符串 32,451 条（+191 / -71），隐私扫描新增命中 0。发布目录排他复制新增 `Echo-v2.8.49.apk`（244 → 245 文件，243 → 244 APK），全部历史包保留。未连接真机，提取重试、三处弹窗重新提取与四处拖拽手柄待人工验收。

发布核验：版本提交 `0541453` 与 annotated 标签 `v2.8.49`（对象 `4808685`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.49 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA-256 与大小（25,640,079 字节）均与本机一致，正文与 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.48 Release 与标签，本机 `v2.8.48` 标签与全部历史 APK 保留。

**上一发布版本（2026-11-20，2.8.48/234）**：API 配置拖拽排序错选修复与可自定义模型连接超时。排序错选根因：`Modifier.reorderDragHandle` 的手势协程只以 `SmoothReorderState` 为键启动一次，列表重排后的重组不会重启它，按下时仍读取首次组合捕获的 `index`，于是按住新位置的卡片会命中旧下标。现手柄用 `rememberUpdatedState` 读取最新下标 / keys / 列表长度 / 移动回调，并在按下时用条目稳定 key（配置 id、Key 条目 id、模型名、排队消息 id）反查当前下标，找不到才回退组合下标，越界不启动拖拽；新增 `resolveReorderStartIndex` 与回归测试。连接超时：`PersonalizationManager` 新增 `getConnectionTimeoutSeconds / setConnectionTimeoutSeconds`（默认 120 秒，范围 30–600 秒，读写夹紧），设置页“模型失败与重试”新增“模型连接超时”输入框即时保存；`AiRepository` 每次请求读取该值创建 `FirstTokenDeadline`，`RetrofitClient.streamClientWithReadTimeout` 让流式请求的响应头读取超时同步该值（派生客户端共享连接池与拦截器），测试注入固定值的构造参数保留。涉及 `ui/components/SmoothReorderState.kt`、`utils/PersonalizationManager.kt`、`data/remote/RetrofitClient.kt`、`data/repository/AiRepository.kt`、`data/repository/helpers/FirstTokenDeadline.kt`、`ui/screens/settings/SettingsRetryControls.kt` 与回归测试；Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261120-181514-535`：脚本 / Gradle 退出 0，519.415 秒；96 套件 / 1,110 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 15 秒；`Echo-v2.8.48.apk` 25,623,695 字节，SHA-256 `c232e1b456facc3878ce8b8925ed479acc50a48f75cecf415ce8aa8f254fbfc1`；v2 签名验证通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.47 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，隐私扫描无真实密钥命中。发布目录新增 `Echo-v2.8.48.apk`，历史包保留。未连接真机，拖拽排序与超时设置待人工验收。

发布核验：版本提交 `29cdff2` 与 annotated 标签 `v2.8.48`（对象 `78d5c2c`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.48 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA256 与大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.47 Release 与标签，本机历史标签与全部历史 APK 保留。

**历史版本（2026-11-19，2.8.47/233）**：本次修复处理输入法已弹出时点击输入框出现闪烁，以及全屏竖线光标和水滴手柄消失的问题。输入框保持稳定的装饰器结构，使用匹配的 Compose 1.7.8 文本输入组件，并协调点击期间的键盘显示请求；键盘报告不可见时保留恢复路径。录屏对照发现选词时键盘内容曾短暂空白，但尚不足以确定具体根因。 用户对已安装的 2.8.46/232 对照包确认：普通与分离键盘布局中，输入并点击文字后未发现闪烁，竖线光标和蓝色水滴手柄均可见；应用悬浮窗模式也已检查且表现正常。上述布局与悬浮窗反馈针对 2.8.46。 部分悬浮键盘场景下窗口报告的输入法可见性可能与实际不一致，因而当前逻辑仍可能再次请求显示；不能据此保证其他设备或输入法均无重复请求或闪烁。 2.8.47 正式冻结验收退出 0，耗时 473.563 秒；96 套件 / 1,108 项测试全部执行，失败 / 错误 / 跳过均为 0，Lint 0 Error / 114 Warning。Release 构建退出 0，耗时 4 分 58 秒；备份并校验后覆盖安装成功、启动通过，新对话自动首次弹出和收起后恢复通过；用户对 2.8.47 实际输入并多次点击后确认未发现闪烁，竖线光标和蓝色手柄均可见。 `Echo-v2.8.47.apk` 为 25,623,695 字节，SHA-256 `66fa9854ada33ea45de74d24b0830e0a2ef92c6456c63c9ca68877cebc48f907`；签名与上版一致，Android Debug 非正式生产签名。APK 450 条目 CRC 全部通过；与 2.8.46 相比仅清单、baseline profile 和 DEX 变化，资源表及 186 张图片一致。

发布核验：版本提交 `c60edb14e3caea4af8a9bf513ccae9835ab8e5ab` 与 annotated 标签 `v2.8.47`（对象 `d1000300be66402d725b595ba208d56e9c8e814a`）已推送并核验；Release 为 Latest，唯一 APK 附件的平台摘要与独立下载摘要一致。远端旧 2.8.42 Release 和标签已撤，本机旧标签已按原对象恢复。

**历史版本（2026-11-19，2.8.42/228）**：修复“键盘已弹出时点击输入框导致闪烁”。根因：2.8.41 用窗口 Insets 的 `isVisible(Type.ime())` 判断键盘状态，命中“已聚焦 + 不可见”就清焦点重建输入会话；但悬浮键盘（分离键盘）与悬浮窗下窗口收不到输入法 Insets，判断恒为“键盘已收起”，于是每次点击都清一次焦点，已弹出的键盘被收起又弹回、页面跳动。修复：恢复键盘改为幂等动作，只调用 `InputMethodManager.showSoftInput(view, 0)`，绝不清焦点；下一帧仍判定不可见才补一次（键盘已弹出时无副作用）。真机确认返回键收起后 `showSoftInput` 可正常恢复，不再需要清焦重建。涉及 `ui/components/EchoNativeTextField.kt` 与版本配置；Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261119-111042-293`：脚本 / Gradle 退出 0，669.37 秒；94 套件 / 1,102 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 12 秒；`Echo-v2.8.42.apk` 25,521,941 字节，SHA-256 `3aef7a714b123887796b787bf6b6608192ba157a5cf8dee20c9ad7ee8442eff9`，v2 签名证书 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目且条目名集合与 2.8.41 一致，5 项内容变化，`resources.arsc` 与 186 张位图不变。真机（平板设备，release 包）：全屏键盘已弹出时连续点击 `mInputShown` 全程 true、页面不跳动，返回键收起后点击立即恢复；悬浮窗 + 悬浮键盘下点击前后输入框区域与整窗像素哈希一致，收起后点击恢复且继续输入正常；长按选词仍为系统手柄。

版本提交 `012d8aceb4bfe359e22d71c0525672ccd047eb07` 与 annotated 标签 `v2.8.42`（对象 `28ae09d2d2ad98a5528b1337be270d884966a097`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.42 Release 发布时为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA256 与大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.41 Release 与标签，本机历史标签与全部历史 APK 保留。

**历史版本（2026-11-19，2.8.41/227，已发布）**：修复“输入法收起后点击输入框无法再弹出键盘”。根因：`BasicTextField2`（Compose 1.6.8）的点击手势只在未聚焦时 `requestFocus()`，已聚焦时点击仅定位光标；返回键收起键盘后系统已结束输入会话，`SoftwareKeyboardController.show()` 实测无效。修复：`EchoNativeTextField` 新增 `Modifier.editorTapToRevealIme`，在 `PointerEventPass.Initial` 旁路观察手势（不消费事件，原生点击 / 长按 / 拖动照常），抬手且未超 `touchSlop`、未超长按阈值才判定为点击，经 `shouldRevealImeOnTap(focused, imeVisible)` 判定后恢复键盘；同时删除 2.8.40 调试期遗留的红色调试文字。该版真机验证通过，但“清焦点重建输入会话”的做法在窗口收不到输入法 Insets 的场景下会误判，导致 2.8.42 的闪烁问题，已由 2.8.42 取代。涉及 `ui/components/EchoNativeTextField.kt`、`UiPolishRegressionTest.kt`、新增 `ui/components/EchoEditorSelectionHandles.kt` 与版本配置；Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261119-101447-584`：脚本 / Gradle 退出 0，661.58 秒；94 套件 / 1,102 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 112 Warning；`git diff --check` 退出 0。Release 构建退出 0，5 分 45 秒；`Echo-v2.8.41.apk` 25,521,941 字节，SHA-256 `33bb852dd19a2236237d1eb0a298bc61a6106260ef6f55c6e507f2caa217c63a`。

版本提交 `a17d7b8a820484dda854b45b05c35882b6babb6c` 与 annotated 标签 `v2.8.41`（对象 `55d06a6ebaa5b5209a017f422283aa9bab25911f`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.41 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA256 与大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.39 Release 与标签，本机历史标签与全部历史 APK 保留。

**历史未发布（2026-11-19，2.8.40/226）**：修复悬浮窗内文本选择手柄漂移。`BasicTextField2`（Compose 1.6.8）的手柄是独立 `Popup` 子窗口，位置由 `positionInWindow()` 计算；该函数在自由窗口（平板设备 悬浮窗带旋转 / 缩放变换）里返回屏幕坐标，而 WindowManager 把 `Popup` 的 `x/y` 相对父窗口解释，等于多加一次窗口原点。真机实测窗口在 (200,200) 时手柄偏移 (+200,+200)，在 (1956,206) 时偏移 (+1956,+206)，全屏 (0,0) 正常。修复：新增 `ui/components/EchoEditorSelectionHandles.kt`，非全屏时由应用自绘手柄——仍用 `Popup`，但位置改为「文本布局根坐标 + 光标锚点」，与浮动工具栏同一算法；拖拽累计位移映射回文本偏移并更新 `TextFieldState` 选区，不允许塌缩；`EchoNativeTextField` 在悬浮窗下用探针 `Box` 记录文本布局原点（含装饰器内边距与滚动）并隐藏内置手柄，全屏保持原生手柄不变。该版构建后未提交，已由 2.8.41 取代。

**历史版本（2026-11-15，2.8.39/225，已发布）**：修复 2.8.38 安装包点击进入对话闪退。根因是 `FavoriteStore` 的匿名 `TypeToken<List<FavoriteMessage>>` 被 R8 类合并移除（Gson consumer 规则允许 shrinking），运行时 `TypeToken` 无参构造读不到泛型，抛 `Missing type parameter`，`FavoriteStore` 类初始化失败；聊天页组合期读取收藏流，故进入任意对话必崩。debug 构建不经 R8，单元测试与调试包无法复现。修复：收藏序列化改用 `gson.toJson(list)`，反序列化改用 `Array<FavoriteMessage?>::class.java`，不再依赖反射泛型；`proguard-rules.pro` 追加 TypeToken 子类与 TypeToken 的 keep 规则，保护已有 `AiRepository` 匿名 TypeToken。新增 Robolectric 回归 `FavoriteStorePersistenceTest`，套件 93 → 94、总数 1,100 → 1,101。涉及 `utils/FavoriteStore.kt`、`proguard-rules.pro`、新增 `FavoriteStorePersistenceTest.kt` 与版本配置；Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261115-185226-617` 脚本 / Gradle 退出 0，304.46 秒；94 套件 / 1,101 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，4 分 11 秒；`Echo-v2.8.39.apk` 25,521,945 字节，SHA256 `4c800ce33162cb1bca4c224a9ff08eaedd86ebc2801a37baa1aa6c823dd36e1e`；2.8.39/225、arm64-v8a；v2 签名，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；438 条目且条目名集合与 2.8.38 一致，4 项变化（清单、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，隐私新增命中 0。发布目录新增 `Echo-v2.8.39.apk`，历史包保留。未进行设备安装验证。

版本提交 `38adf10a991a82d8914f04af81a2f7f54c135005` 与 annotated 标签 `v2.8.39`（对象 `1eb03c634fe351787cac4f5f8af79e026aa43dd5`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.39 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA256 与大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.38 Release 与标签，本机历史标签与全部历史 APK 保留。

**历史版本（2026-11-15，2.8.38/224）**：搜索、输入列表、阅读位置、收藏与分页删除修复。首页搜索改为标题命中与消息内容命中并存，内容命中单独分区并可点击定位；对话右侧输入列表新增提问搜索、从 1 开始的编号与面板内独立可拖动滑块；新增 `ChatPositionStore` 按会话记录首个可见行 key 与偏移，滚动停止 / 退出时保存（停在底部则清除），重进对话自动恢复；新增 `FavoriteStore`（本地持久化 + StateFlow），输入与回复均可星标收藏，设置“收藏”页与对话设置“收藏”页签可查看并跳回消息（自动切换对应变体）。分页删除：删除前捕获可见行 key 并在列表更新后精确恢复（替换按索引 -1 的补偿，消除错误滑动）；`buildDisplayMessages` 让成对 `turn_*_user` / `turn_*_assistant` 组共享最早锚点（同锚点输入在前），删除组内任一分页不再把整条输入 / 回复搬到会话末尾；删除旧分页时不再错误解绑进行中的流式分支，流式页码选择按“已落库 + 生成中”校验，回复不再暂时消失。冻结验收 `20261115-173917-227` 脚本 / Gradle 退出 0，343.87 秒；93 套件 / 1,100 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，4 分 10 秒；`Echo-v2.8.38.apk` 25,521,941 字节，SHA256 `9499e7912ff58cdc77a174b91e002b687668fb171a106eb97dec01b98c50da76`；438 条目，4 项变化，`resources.arsc` 与 186 张位图不变。该版 release 包因上述 TypeToken 缺陷进入对话闪退，已由 2.8.39 取代。

版本提交 `2646ceabf1eb8b9ddfe3c96ec7e9fb8c7c2456c1` 与 annotated 标签 `v2.8.38`（对象 `5856baa80c81f9e3d365108c38c4ba951bfd3cc3`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.38 Release 为 Latest，唯一 APK 附件的平台 digest、独立下载 SHA256 与大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.37 Release 与标签，本机历史标签与全部历史 APK 保留。本版在独立工作树 `app/chat-Echo-2.8.36` 的 `release/2.8.38` 分支完成，本地 `app/chat-Echo` 的领先提交与旧版文档草稿未推送、未混入。

**历史版本（2026-11-14，2.8.37/223）**：统一修复输入框偶发无法输入、输入法收起后无法再次唤出与输入后点击闪烁。根因是应用层同时保留了已聚焦单击的原生 `show()` 拦截、全局 `InputMethodManager.isAcceptingText` 连接判定、延迟清焦重建和窗口失焦清焦监听；同一手势内会形成重复显示或清焦竞争，输入法收起后也可能得不到新的输入会话。现由 `BasicTextField2` 独占输入框内点击、焦点及窗口范围的输入会话，删除原生显示拦截、连接状态清焦与窗口清焦；仅右上拖拽手柄保留“未聚焦先确认焦点、隐藏时补一次显示”的辅助逻辑。涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt` 与版本配置；不新增依赖，Room v37 / 20 个实体、请求协议、消息及备份格式不变。冻结验收 `20261115-001254-007` 脚本 / Gradle 退出 0，559.608 秒；92 套件 / 1,090 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，6 分 4 秒；`Echo-v2.8.37.apk` 25,505,561 字节，SHA256 `b6e153873bcf18a90e59ab4b1c91ec85ad1799fcadd713d5127199030e5df514`；v2 签名，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；446 条目、CRC 全通过，条目名集合与 2.8.35 一致，5 项变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 逐字节不变，186 张位图按内容一致，隐私新增命中 0。发布目录新增 `Echo-v2.8.37.apk`，既有 2.8.36 等历史包保持原样。未进行设备安装验证。

版本提交 `f37e2c5f16370cd3edffc4855f61fcb2303be248` 与 annotated 标签 `v2.8.37`（对象 `21554c1e933c48143a7fe36c9eb073a59b6c45e2`）已推送并核验远端 main / peeled 标签一致；Echo 2.8.37 Release 为 Latest，唯一 APK 附件的平台 digest 与独立下载 SHA256 / 大小均与本机一致；按仅保留最新版策略已删除远端旧 v2.8.35 Release 与标签，本机历史标签与全部历史 APK 保留。此前无标签的本地 2.8.36 包未发布。

**历史版本（2026-11-13，2.8.35/221）**：窗口失焦与应用停止时取消待处理键盘请求，仅在本编辑器持焦时结束焦点，恢复窗口时不主动弹出键盘；用户点击发生在窗口焦点恢复前时，短暂等待后重新采样；输入连接查询结合宿主视图并将未知状态按非破坏路径处理。涉及共享原生编辑器、聊天手柄与领域回归测试，Room v37 / 20 个实体、请求协议、消息及备份格式不变。窗口失焦后可能需要再次点击，悬浮窗及不同输入法的实际表现尚需真机验收。验证：冻结验收脚本及 Gradle 退出 0；92 套件 / 1,103 项测试，失败、错误及跳过均为 0；Lint 0 Error / 105 Warning；输入哈希一致，差异检查退出 0；安装包：Release 构建退出 0；Echo-v2.8.35.apk，25,505,561 字节，SHA-256 8fe327b3da6df8e7a7b8da3f6720a560a2aa546613a7cf658bf5a2f2790510a1；签名 v2 通过，证书与上一版一致，Android Debug 非正式生产签名；446 条目 CRC 全部通过、条目名与上一版一致，资源表与 186 张位图一致。未进行设备安装验证。

版本提交 `ca048f9a1ea603427ba18770924088b2f5039b38` 与 annotated 标签 `v2.8.35` 已推送并核验；GitHub Release 唯一 APK 附件的平台摘要及独立下载 SHA-256 均与本机一致。远端仅保留 v2.8.35 Release 和版本标签，本机历史 APK 保留。原有本地领先提交未推送，本次从远端基线在独立工作树发布。

**历史版本（2026-11-12，2.8.34/220）**：输入法收起后无法唤出修复、首次聚焦补验与实时报错卡片样式统一。根因：v2.8.33 的 `editorTapAction` 对“原生点击 + 已聚焦 + 连接可用”一律 `Ignore`，而 `BasicTextField2 1.6.8` 的原生点击对已聚焦字段不会再 `show()`，连接可用让应用层也沉默，形成死锁（按返回键收起键盘 / 关闭弹窗 / 悬浮窗放大后点击输入框无反应）。现判定改为未聚焦 → `AssistFocus`、连接失效 → `RestartSession`、已聚焦且键盘可见 → `Ignore`、已聚焦 + 连接可用 + 键盘不可见 → `RevealKeyboard`（只补一次 `show()`，绝不清焦；悬浮输入法 Insets=0 同样不重建）。首次聚焦沿用跨帧确认原生焦点、未落地才补 `requestFocus`，连接就绪且键盘仍不可见才补一次 `show()`；普通 `Ignore` 点击不取消进行中的恢复，发送 / 隐藏的显式取消不变。实时 Key 明细卡片对齐思考 / 状态胶囊：16dp 圆角、`errorContainer` 28% 底、1dp / 50% 描边、12/7 内边距、16dp `WarningAmber` 与折展箭头、`labelMedium + SansSerif + SemiBold`、最小高度 34dp，宽度随内容收缩并 `animateContentSize`；思考胶囊未改。涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatMessageComponents.kt`、`UiPolishRegressionTest.kt` 与版本配置；不新增依赖，不改 Room schema（37 / 20 个实体）、API / 消息 / 备份格式。新增 1 项回归并改写 1 项判定测试，套件 92 不变、总数 1,097 → 1,098。冻结验收 `20261112-220245-483` 脚本 / Gradle 退出 0，456.782 秒；92 套件 / 1,098 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 28 秒；`Echo-v2.8.34.apk` 25,505,557 字节，SHA256 `613278429ad43b5ffdc547ff9b8393ea1b9189631fd3aaebe103846beb2e9b97`；v2 签名，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。APK 446 条目、条目名集合与 2.8.33 一致，`resources.arsc` 逐字节不变、186 张位图按内容一致，DEX 字符串表 31,656 条与上版相同，隐私新增命中 0；发布目录 229 文件（228 APK）→ 230 文件（229 APK），历史包保留。本版未做真机安装验证（平板锁屏休眠），三条复现路径与报错卡片样式待人工验收。

**历史版本（2026-11-11，2.8.33/219）**：输入框点击重复显示与同帧清焦。`BasicTextField2 1.6.8` 原生点击已负责聚焦与显示，应用观察器在未聚焦 / 连接可用时改为让行，不再叠加 `requestFocus` / `show()`；仅“已聚焦 + 连接失效”进入延迟复核，最多 8 帧实时采样，恢复即取消，连续失效才清焦，等待期间失焦即让出。删除 `ImeAwareKeyboardController` 与 `LocalSoftwareKeyboardController` 替换，避免键盘收起动画期间吞掉原生唯一显示请求；连接查询异常按非破坏路径处理。涉及 `ui/components/EchoNativeTextField.kt` 与 `UiPolishRegressionTest.kt`；不新增依赖，不改 Room schema（37 / 20 个实体）、API / 消息 / 备份格式。当前源码测试总数 1,093。冻结验收 `20261111-225850-101` 脚本 / Gradle 退出 0，845.979 秒；92 套件 / 1,093 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，638 秒；`Echo-v2.8.33.apk` 25,505,561 字节，SHA256 `9fdbf3cf8543af793b271d9e9db2f49d784f81fb769decbc1d3e98961bb513a5`；v2 签名，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**。APK 446 条目、CRC 全通过，5 项变化，`resources.arsc` 与 186 张位图不变，隐私新增命中 0。版本提交 `4ea5a42702ffd6acde4ba112a4394a3f4a6d49da` 与 annotated 标签 `v2.8.33` 已推送核验；Echo 2.8.33 Release 为 Latest，唯一附件的平台 digest 与独立下载 SHA256 / 大小均与本机一致，正文与 `release-notes/latest.md` 一致；远端仅保留 v2.8.33，本机历史标签与 APK 保留。

**历史版本（2026-11-10）**：2.8.32/218 报错贴底、输入框点击稳定性与 API 配置页三段式；基线 `main/3692eca`。滚动侧新增 `ChatFollowSignal`（正文 / 思考长度 + 状态胶囊文案 + 实时 Key 明细条数）替代裸长度采样，等待与报错阶段同样触发贴底；`ChatViewModel` 新增 `errorScrollRequest`，`saveErrorReply` 在非用户停止时递增，界面按发送贴底的同一套采样（0/90/180/360/540/720ms）跟随，拖动即让出。输入侧删除 `rememberImeHiddenAfterVisible`（组合期 Insets 单帧误报会让每次点击都清焦重建），`editorTapAction` 改以 `inputConnectionActive` 优先判定：未聚焦→`AssistFocus`、连接失效→`RestartSession`、输入法可见→`Ignore`、其余→`RevealKeyboard`；`reopenEditorKeyboard` 的清焦分支不再提前返回，必定重新聚焦并补 `show()`，已聚焦字段不重复 `requestFocus`。API 配置页去掉 `ScrollableTabRow` 与三个独立滚动状态，改为单 `LazyColumn` 的连接 → 密钥 → 模型三段，新增 `ApiConfigSectionHeader`（序号 + 标题 + 摘要）；新增 `ApiKeyRotationManager.hasSettings`（按策略前缀任意键判断，兼容无开关键的旧策略）与 `initialRotationSettings(loaded, isNewConfig)`，新建配置且该地址未保存过策略时多 Key 轮询默认关闭。涉及 `ChatScrollPolicy.kt`、`ChatScreen.kt`、`ChatViewModel.kt`、`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`SettingsApiConfigDialog.kt`、`SettingsApiKeyRotation.kt`、`ApiKeyRotationManager.kt`、`UiPolishRegressionTest.kt`、`NetworkAndKeyStabilityTest.kt` 与版本配置；不新增依赖，不改 Room schema（37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。新增 3 项测试，套件 92 不变、总数 1,089 → 1,092。最终冻结验收 `20261110-214606-202` 脚本 / Gradle 退出 0，197.803 秒；92 套件 / 1,092 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，421.3 秒；`Echo-v2.8.32.apk` 25,505,561 字节，SHA256 `1497f7c90770ecc7cbffd5510dae0c5b6c43425367aebc6a0f65b84361a82e40`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目且条目名集合与 2.8.31 一致，清单、版本控制信息、两个 baseline profile、DEX 共 5 项变化，DEX 31,657 条字符串（唯一 +33 / -21），新增可读中文 7 条均为本版提示，`resources.arsc` 逐字节不变，186 张位图资源一致，隐私扫描新增命中 0。发布目录由 227 文件（226 APK）排他复制为 228 文件（227 APK），历史包保留。版本提交 `99a36f997f8772a8a8d41998f12d9051c1bcd4c8` 与 annotated 标签 `v2.8.32` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.32 Release 为 Latest，唯一 APK 附件的 GitHub digest 与 `gh release download` 资产通道下载 SHA256 / 大小均与本机一致，Release 正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.31 Release / 标签；本机 v2.8.31 标签与全部历史 APK 保留。

**历史已发布 2.8.31/217（2026-11-10）**：2.8.31/217 输入会话稳定性、发送贴底设置与 API 配置页排版；基线 `main/c77b6f1`。输入侧新增 `isInputConnectionActiveNow`（`InputMethodManager.isAcceptingText`），`EditorGestureStart` 增加 `inputConnectionActive` / `imeHiddenAfterVisible` 并在 Initial pass 采样；新增 `EditorTapAction.RevealKeyboard`，已聚焦且输入连接可用时只 `requestFocus + show()`、绝不清焦，只有连接失效或观察到“输入法显示后被收起”才清焦重建；草稿恢复光标置于末尾。滚动侧新增 `autoScrollToBottomOnSend`（默认开启），入口“设置 → 界面与外观 → 对话滚动”；开启时按 0/90/180/270/450/630/810ms 采样贴底并覆盖键盘收起动画，关闭时发送保持阅读位置并关闭本轮自动跟随。API 配置页改用 `EchoScaffold` 壁纸与玻璃顶栏，三页签分组为 `SettingsGlassCard`，密钥卡片改两行布局并保留竖排上下移，内层圆角统一 12dp。涉及 `EchoNativeTextField.kt`、`ChatInputComponents.kt`、`ChatScreen.kt`、`SettingsAppearanceTab.kt`、`PersonalizationManager.kt`、`SettingsApiConfigDialog.kt`、`UiPolishRegressionTest.kt`、`RetryPreferencesTest.kt` 与版本配置；不新增依赖，不改 Room schema（37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。新增 4 项测试，套件 92 不变、总数 1,085 → 1,089。最终冻结验收 `20261110-121922-014` 脚本 / Gradle 退出 0，680.846 秒；92 套件 / 1,089 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 54 秒；`Echo-v2.8.31.apk` 25,505,561 字节，SHA256 `A0E0DB41B736699F8FA2F95BE185761D81DC3CF240097EA4FA0431B634DC82C9`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目且条目名集合与 2.8.30 一致，清单、版本控制信息、两个 baseline profile、DEX 共 5 项变化，DEX 31,645 条字符串（+57 / -32），新增可读中文 12 条均为本版提示，`resources.arsc` 逐字节不变，位图资源无变化，隐私扫描新增命中 0。发布目录由 226 文件（225 APK）排他复制为 227 文件（226 APK），历史包保留。版本提交 `4b187245be19d639b3dae67a772c680e7ce7e746` 与 annotated 标签 `v2.8.31` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.31 Release 为 Latest，唯一 APK 附件的 GitHub digest 与 `gh release download` 资产通道下载 SHA256 / 大小均与本机一致，Release 正文与 `release-notes/latest.md` 逐字一致。按仅保留最新版策略已删除远端旧 v2.8.30 Release / 标签；本机 v2.8.30 标签与全部历史 APK 保留。

**历史已发布 2.8.30/216（2026-11-09）**：2.8.30/216 搜索对话重做、发送贴底、API 配置页面化、停用配置过滤与输入法闪烁修复；基线 `main/a01f0dc`。搜索改为标题与消息内容并集，查询词去空白、折叠空格、忽略大小写、最多 4 词 AND；关键词高亮，消息片段围绕首个命中截取；点击消息结果经 `chat/{id}?focus=` 进入对话并滚动定位，命中未选中的变体时先切换变体组，并先占住初始滚底标志避免“先滚到底再跳回”；搜索中显示进度，超过 200 条提示截断；首页标题无命中时回退检索消息内容，并可带关键词跳转历史。数据层新增四词 AND 查询（空词跳过、排除 hidden/private、`LIMIT 201` 判断截断），未改 Room 版本与表结构。发送后在 0/90/180/270ms 四个时间点贴底，用 `collectIsDraggedAsState` 判断用户接管并立即让出。`ApiConfigDialog` 改为 `ApiConfigEditorScreen` 全屏页（路由 `api_config?configId=`，0 为新增），三页签占满高度，保存流程内聚并在保存中禁用返回，重试沿用已落库 ID。停用配置与模型：辅助选择器改读 `getEnabledApiConfigs()` 并二次过滤；自动命名 / 思考链翻译 / 记忆提炼按 `AuxiliaryModelPolicy` 跳过停用配置、停用模型回退到配置默认或首个启用模型；删除 `getAllApiConfigs().first()` 兜底，首页只暴露启用配置。代码整理：IME 可见性三处合并为 `isImeVisibleNow`，合并两个 `LaunchedEffect(isGenerating)`，`isInputExpanded` 改为 `customInputHeightDp` 派生，删除未被生产路径使用的 `hasNewUserMessage`；输入法闪烁修复保留 `EditorGestureStart` 采样、`EditorTapAction` 三态与 `ImeAwareKeyboardController`。涉及 `MainActivity.kt`、`Daos.kt`、`AiRepository.kt`、`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`ChatScreen.kt`、`ChatScrollPolicy.kt`、`ChatViewModel.kt`、`HistoryScreen.kt`、`HomeScreen.kt`、`HomeViewModel.kt`、角色 / 场景编辑与工作室导入、`SettingsScreen.kt`、`SettingsApiConfigDialog.kt`、`SettingsModelFeaturesTab.kt`、`SettingsUniversalModelPicker.kt`、新增 `helpers/AuxiliaryModelPolicy.kt`、`ui/search/*` 与版本配置；不新增依赖，不改 Room schema（37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。新增 26 项测试（搜索策略 13、路由编码 3、真实 SQLite DAO 3、辅助模型策略 7），套件 88 → 92、总数 1,059 → 1,085。最终冻结验收 `20261109-022755-694` 脚本 / Gradle 退出 0，453.334 秒；92 套件 / 1,085 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，6 分 16 秒；`Echo-v2.8.30.apk` 25,489,173 字节，SHA256 `fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目且条目名集合与 2.8.29 一致、CRC 全通过，清单、版本控制信息、两个 baseline profile、DEX 与两条 R8 重命名的 coroutines 服务描述符共 7 项变化，DEX 31,614 条字符串（+1,620 / -1,573），新增可读中文 18 条均为本版提示，`resources.arsc` 逐字节不变，186 张图片一致，隐私扫描新增命中 0。发布目录由 225 文件（224 APK）排他复制为 226 文件（225 APK）。版本提交 `526924dd5d6842601c4f714d4b976410bf72e765` 与 `v2.8.30` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.30 Release 为 Latest，唯一 APK 附件的 GitHub digest（`sha256:fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`）与大小 25,489,173 字节均与本机一致；直链与资产通道经本机代理下载返回 502 / Bad Gateway，未能完成独立下载复核（平台侧 digest 为服务端计算）。按仅保留最新版策略已删除远端旧 v2.8.29 Release / 标签；本机全部历史 APK 保留，本次新建并保留 v2.8.30 标签。核对发现 v2.8.25、v2.8.26、v2.8.27、v2.8.29 标签此前仅推送远端、本地从未创建，本次未补造。

**历史已发布 2.8.29/215（2026-11-08）**：2.8.29/215 输入框“能唤出输入法但无法输入文字”修复；基线 `main/81b23c1`，源码修复提交 `2852f2c`。根因：Compose 1.6.8 `BasicTextField2` 只在焦点重新获得时调用 `startInputSession()`；输入法关闭 InputConnection 后字段仍保持聚焦，旧会话已结束且不会重建，`show()` 只能唤起没有活动连接的键盘。2.8.28 的清焦重建条件取事件尾部状态——点击观察者在 Final pass 请求时字段已被自身手势聚焦，首次点击就清焦并拆掉刚建立的会话；清焦后只等一帧，焦点事务被合并时观察不到失焦，会话不会重建。临时方案：新增 `shouldRestartEditorFocus`，只有“手势开始前已聚焦且输入法不可见”才重建；`EchoNativeTextField` 在 `awaitFirstDown`（Initial pass）读取点击前聚焦状态，`rememberEditorKeyboardRequest` 请求签名改为 `(Boolean) -> Unit`（拖拽手柄传实时 `inputFocused`）；`reopenEditorKeyboard` 清焦后最多 3 帧确认失焦（未观察即放弃、不弹键盘），重新聚焦后最多 3 帧确认聚焦，再按需补 `show()`。2.8.27 的编辑器 14dp、输入框 / 首页搜索 22dp、代码块 10dp 固定内容形状保留。新增 2 项回归，测试总数 1,057。

涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt` 与版本配置；不新增依赖，不改 Room schema（37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。最终冻结验收 `20261108-213912-107` 脚本 / Gradle 退出 0，574.434 秒；88 套件 / 1,057 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 28 秒；`Echo-v2.8.29.apk` 25,489,177 字节，SHA256 `dd2c2bfbf06f4c93c938f798667262342d805306c24c1dc1651d7a2b814c6e9e`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目结构不变，仅清单、版本控制信息、两个 baseline profile 与 DEX 5 项变化，DEX 可读差异仅版本号与 UA，`resources.arsc` 与 186 张图片不变，隐私扫描新增命中 0。发布目录由 224 文件（223 APK）排他复制为 225 文件（224 APK）。版本提交 `097775d73cd835bd687586ee21a3a263ad8cff9a`（含源码修复 `2852f2c`）与 `v2.8.29` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.29 Release 为 Latest，唯一 APK 附件的 GitHub digest 与资产通道下载 SHA256 / 大小均与本机一致，正文与已提交的 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.28 Release / 标签，本机历史标签和 APK 保留。

设备边界：无连接设备，未验证安装启动与以下交互；需人工复验发送后贴底与拖动让出、历史搜索（标题 + 内容、多词、高亮、点击定位、变体切换）、首页搜索回退与跳转、API 配置页滚动 / 键盘 / 保存 / 返回拦截、停用配置与模型在辅助选择器与执行路径中不出现，以及打字中点击输入框、连续快速点击、拖拽手柄、返回后再点、切换输入法与表情面板的闪烁与可输入性。若出现问题，请记录操作序列、输入法名称 / 版本与 Android 版本。

**历史已发布 2.8.28/214（2026-11-07）**：2.8.28/214 输入框偶发无法输入修复；基线 `main/f79d291`。根因为键盘重开事务用组合快照判断 `focused` / IME 可见性，跨帧 `clearFocus → requestFocus` 后快照可能仍为旧值，导致跳过 `showKeyboard()`，或 2.8.27 的“已显示则跳过”误判，表现为输入框看似聚焦但键盘不再弹出。现 `rememberEditorKeyboardRequest` 读取实时焦点 lambda（聊天输入栏 `{ inputFocused }`、通用编辑器 `{ focused }`），IME 可见性用 `ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime())` 查询（失败回退组合状态），`requestFocus` 后最多再等两帧确认焦点落地；保留“已聚焦且输入法确实可见时不重复重开”的防闪烁保护。2.8.27 的编辑窗口形状修复（编辑器 14dp、输入框 / 首页搜索 22dp、代码块 10dp 固定内容形状令牌）仍包含在本版。新增回归 `keyboardReopenWaitsForFocusToSettleAcrossFrames`，测试总数 1,055。

涉及 `ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt`、版本配置，以及 2.8.27 已发布的主题令牌、`EchoScrollableTextEditor`、`SyntaxHighlighter`、`HomeScreen`；不新增依赖，不改 Room schema（37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。最终冻结验收 `20261107-001738-718` 脚本 / Gradle 退出 0，517.513 秒；88 套件 / 1,055 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，4 分 12 秒；`Echo-v2.8.28.apk` 25,489,177 字节，SHA256 `a56839e2f4f7de9a5ae4cbe91d82c6b81f4c6e8da7daddb85c5054ed4c22b5d8`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目结构不变，仅清单、版本控制信息、两个 baseline profile 与 DEX 5 项变化，DEX 可读差异仅版本号与 UA，`resources.arsc` 与 186 张图片不变，隐私扫描命中 0。发布目录由 223 文件（222 APK）排他复制为 224 文件（223 APK）。版本提交 `5c428fab21989c5377343542b8919d6e4cb7fb08` 与 `v2.8.28` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.28 Release 为 Latest，唯一 APK 附件的 GitHub digest 与资产通道下载 SHA256 / 大小均与本机一致，正文与已提交的 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.27 Release / 标签，本机历史标签和 APK 保留。

设备边界：无连接设备，未验证输入法行为与编辑器形状；需人工复验正常点击输入、返回隐藏键盘后再点、发送后立即点击、快速连续点击、切换会话后返回、切换输入法 / 表情面板；并确认编辑模型回复 / 用户消息 / 系统提示词编辑器 14dp、首页搜索框 22dp、代码块 10dp。若仍偶现无法输入或闪烁，请记录输入法名称 / 版本与操作序列。

**历史已发布 2.8.27/213（2026-11-06）**：2.8.27/213 编辑窗口形状还原、内容形状统一与输入法防重复唤起；基线 `main/7186073`。v2.8.19 主题提交 `9febfaf` 将 `EchoScrollableTextEditor` 的固定 14dp 圆角替换为 `EchoGlassControlShape`，影响“编辑模型回复”、编辑用户消息与系统提示词窗口；同一批误改还包括首页搜索框（22dp）与 Markdown 代码块（10dp）。现于 `EchoTokens.Radius` 新增固定内容形状 `shapeInput = 22dp`、`shapeEditor = 14dp`、`shapeCodeBlock = 10dp`，分别用于对话输入框、首页搜索框、文本编辑器与代码块；通用按钮 / FAB / 首页主行动按钮仍跟随主题控件形状。输入法侧静态复核确认文字变更路径不调用焦点或键盘显示 / 隐藏；仅点击已聚焦且已显示输入法的输入区会重复 `requestFocus + show`，已在 `reopenEditorKeyboard` 中跳过该冗余重开并补回归测试；纯打字闪烁未找到应用侧触发点，需真机与输入法日志确认。

涉及 `ui/theme/EchoDesignTokens.kt`、`ui/components/EchoScrollableTextEditor.kt`、`ui/components/markdown/SyntaxHighlighter.kt`、`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`ui/screens/home/HomeScreen.kt`、`UiPolishRegressionTest.kt` 与版本配置；不新增依赖，不改 Room schema（仍为 37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式。最终冻结验收 `20261106-231321-141` 脚本 / Gradle 退出 0，435.416 秒；88 套件 / 1,054 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 10 秒；`Echo-v2.8.27.apk` 25,489,177 字节，SHA256 `9abdc71f5a8424a5b45aa3fd05ab1095edb3933b04af9b0b92432d4e0fd0e950`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目结构不变，仅 DEX / 清单 / 基线配置 4 项变化，DEX 可读差异仅版本号与 UA，`resources.arsc` 与 186 张图片不变，隐私扫描命中 0。发布目录由 222 文件（221 APK）排他复制为 223 文件（222 APK）。版本提交 `cdeff252dc65161443cca3777c328e732d66aa53` 与 `v2.8.27` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.27 Release 为 Latest，唯一 APK 附件的 GitHub digest 与资产通道下载 SHA256 / 大小均与本机一致，正文与已提交的 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.26 Release / 标签，本机历史标签和 APK 保留。

**历史已发布 2.8.26/212（2026-11-06）**：2.8.26/212 深色模式文字颜色修复与输入框形状还原；基线 `main/72a2c39`。深色黑字根因为 v2.8.19 主题提交 `9febfaf` 将根 `Surface` 从主题背景色改为透明，Compose `LocalContentColor` 退回黑色；同时首页、历史、文件夹、创作工作室、角色 / 场景编辑、记忆管理及故事工作台等透明 `Scaffold` 未显式指定 `contentColor`，未单独设定颜色的文字（如首页会话标题）按黑色绘制。现根 `Surface` 与上述所有透明 `Scaffold` 显式提供 `onBackground`，聊天页原有设置不变；输入框 `inputShape` 从主题化 `EchoGlassControlShape` 恢复为原始 `RoundedCornerShape(22.dp)`，与右上拖拽手柄 22dp 同心圆角重新吻合，其他控件继续使用主题形状。

涉及 `MainActivity.kt`、`HomeScreen.kt`、`HistoryScreen.kt`、`FolderManagerScreen.kt`、`CharacterEditorScreen.kt`、`NewRoleplaySessionScreen.kt`、`RoleplayMemoryScreen.kt`、`RoleplayStudioScreen.kt`、`ScenarioEditorScreen.kt`、`StoryUnifiedSettingsDialog.kt`、`ChatInputComponents.kt` 与版本配置；不新增依赖，不改 Room schema（仍为 37 / 20 个实体）、API 地址、请求协议、消息格式或备份格式，本轮无新增测试、既有 1,053 项全部保留。最终冻结验收 `20261106-172737-879` 脚本 / Gradle 退出 0，481.276 秒；88 套件 / 1,053 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0（首次 8 分 10 秒，复核增量 23 秒）；`Echo-v2.8.26.apk` 25,489,177 字节，SHA256 `154aa64a8d1c7b774b66630d4e4b082a9d80d423ff9879544977561f5ea6c9dc`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目结构不变，仅 DEX / 清单 / 基线配置 4 项变化，DEX 可读差异仅版本号与 UA，`resources.arsc` 与 186 张图片不变，隐私扫描命中 0。发布目录由 221 文件（220 APK）排他复制为 222 文件（221 APK）。版本提交 `1aa0dda682fd65fcb6cf8f931d23b2221adb3fc6` 与 `v2.8.26` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.26 Release 为 Latest，唯一 APK 附件的 GitHub digest 与资产通道下载 SHA256 / 大小均与本机一致，正文与已提交的 `release-notes/latest.md` 一致；按仅保留最新版策略已删除远端旧 v2.8.25 Release / 标签，本机历史标签和 APK 保留。

设备边界：无连接设备，未验证安装启动与深色视觉；需人工确认深色下首页会话标题 / 说明、历史、文件夹、创作工作室、角色与场景编辑、记忆管理及故事工作台文字均为浅色可读，对话输入框恢复 22dp 圆角矩形，发送 / 搜索 / 思考等胶囊按钮形状不变。

**历史已发布 2.8.25/211（2026-11-01）**：2.8.25/211 备份导入容错与宽屏内容列适配；基线 `main/33f6cbd`。备份侧：删除 API 配置只删配置行，`api_usage_stats.apiConfigId`、`selected_models.apiConfigId`、`conversations.folderId` 等无外键列会保留悬空 ID，导出后被严格引用校验拒绝（2.8.24 才能走到该步）。现改为严格优先、命中“备份关联缺失”才回滚重试容错：可空列置空、NOT NULL 列的派生行跳过并计数，成功提示列出清理项；结构性引用缺失仍明确失败。宽屏侧：新增 `EchoAdaptiveLayout`，按窗口宽度分级并以对称留白形成居中内容列，设置 / 首页 / 历史 / 文件夹 ≤720dp，聊天消息列与输入栏共用 ≤900dp，手机布局不变。

涉及 `utils/BackupGraphStore.kt`、`utils/BackupManager.kt`、`ui/screens/settings/SettingsSecurityAndBackupTab.kt`、`ui/components/EchoAdaptiveLayout.kt`、`SettingsScreen.kt`、`HomeScreen.kt`、`FolderManagerScreen.kt`、`HistoryScreen.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、版本配置与 `BackupGraphStoreTest.kt`、`UiPolishRegressionTest.kt`。不新增依赖，不改 Room schema（仍为 37 / 20 个实体）、API 地址、消息格式或备份格式。新增 4 项回归：悬空可空引用严格回滚 / 容错置空、悬空非空引用容错跳过、留白分级与对称性、Compose 实际测量。最终冻结验收 `20261101-104659-583` 脚本 / Gradle 退出 0，509.388 秒；88 套件 / 1,053 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，339 秒；`Echo-v2.8.25.apk` 25,489,177 字节，SHA256 `730079c6aa1c159c08d3b3535524189db84fb210be3c87c79b2bd764f8426aad`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目 CRC、31,571 DEX 字符串（新增 33 / 移除 16，新增可读中文 8 条均为容错提示与版本号），`resources.arsc` 逐字节不变，186 张图片一致。发布目录由 220 文件（219 APK）排他复制为 221 文件（220 APK）。

设备边界：无连接设备，未验证安装启动、真实备份导入与平板视觉；需人工复验容错导入提示、普通与单对话备份行为，以及平板 / 模拟器下各页面内容列居中。版本提交 `a8b83a3`（含 `9f615d0`、`b83178b`）与 `v2.8.25` 已推送，标签始终指向该提交，远端 main 以最新发布记录提交为准（`git ls-remote` 可复核）；Echo v2.8.25 Release 唯一 APK 附件的 GitHub digest 与 API 通道下载 SHA256 均与本机一致（匿名浏览器直链经本地代理返回 502，属代理侧问题）。按最新版策略已删除远端旧 v2.8.24 Release / 标签，本机历史标签和 APK 保留。

**历史已发布 2.8.24/210（2026-11-01）**：修复大备份导入 OOM，恢复改为 `restoreStream` 双遍流式读取（第一遍仅取身份与注入字段，第二遍逐行写入），新增 `guardSnapshot` 预检与 `RestoreResult` 真实失败原因；基线 `main/6e9db7e`。现象为选中备份文件后进程直接退出，宿主日志三次 `OutOfMemoryError`（`StringWriter` 一次申请 134,250,504 字节，堆上限 192 MiB），定位到 `BackupManager.restoreBackup` 第 120 行 `snapshot.readText`。

临时实施方案：A 新增 `BackupGraphStore.restoreStream`，`JsonReader` 两遍顺序读取同一文件——第一遍只取 `id`、`_uuid`、注入关系与自然键，其余 `skipValue`；第二遍逐行写入。ID 分配先于写入，会话取消仍在事务外；逐行默认值、引用映射、`variantGroupId` 与内嵌角色/场景改写、`apiKey` 处理、陈余行清理和外键检查抽为共享函数，整树入口与流式入口语义一致；身份映射按表释放，内存只与行数线性相关，未知表按前向兼容跳过。B 用 `guardSnapshot` 在解压前按 ZIP 中央目录大小与可用堆判定，扫描期记录单行峰值并在写入前拦截超大行；`restoreBackup` / `restoreBackupFromUri` 返回 `RestoreResult.Success / Failure(message)`，界面显示真实原因。

涉及 `utils/BackupGraphStore.kt`、`utils/BackupManager.kt`、`ui/screens/settings/SettingsSecurityAndBackupTab.kt`、`AiAssistantApp.kt`、版本配置与 `BackupGraphStoreTest.kt`。不新增依赖，不改 Room schema（仍为 37 / 20 个实体）、API 地址、消息格式或备份文件格式。新增 3 项回归：约 3.3 MB 快照连续导入两次的数据与行数一致、`complete=false` 在写库前被拒绝、预检纯函数边界。最终冻结验收 `20261101-025055-996` 脚本 / Gradle 退出 0，631.915 秒；88 套件 / 1,049 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，386 秒；`Echo-v2.8.24.apk` 25,489,173 字节，SHA256 `70d92de1794243970cb654246dbdebfd4d0cd1fe5c50254a215ebd17c388ad86`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目 CRC、31,554 DEX 字符串（新增 60 / 移除 28，新增可读中文 16 条均为预检与失败原因），`resources.arsc` 逐字节不变，186 张图片一致。发布目录由 220 文件（219 APK）排他复制为 221 文件（220 APK）。

设备边界：无连接设备，未验证安装启动与真实导入；需用此前崩溃的大备份复验导入完整性与重启加载，并回归单对话、旧版与普通小备份。版本提交 `fad54d49576d0900fa6bcfa455e52cc89937f6b4` 与 `v2.8.24` 已推送并核验远端一致；Echo v2.8.24 Release 唯一 APK 附件的 GitHub digest 和匿名下载 SHA256 均与本机一致。按最新版策略已删除远端旧 v2.8.23 Release / 标签，本机历史标签和 APK 保留。

**历史已发布 2.8.23/209（2026-10-31）**：2.8.23/209 正式加入「拾页」「声呐」「构型」三套全场景主题，并进一步优化文字选择拖动的自动滚动；基线 `main/90df051`。主题拥有独立浅深语义色、字体、形状和材质：拾页纸纤维 / 页边线 / 文学排版，声呐网格 / 切角 / 等宽标题，构型粗描边 / 硬投影 / 几何色块。全局 Material 主题及共享卡片、弹窗、菜单、按钮、筛选、输入编辑器、Markdown、代码块、首页、对话、设置、历史、统计、文件夹和创作页面统一消费。滚动远距离上限由 88dp/s 调整为 144dp/s，近边缘精度、density、卡帧和松手停止保留；不改数据库、请求协议或消息格式。

临时实施方案与影响面：扩展 `EchoThemeStyle` 的纸材 / 网格 / 切角 / 硬投影 / 强描边语义，由 `Theme` / `Type` 生成全局 Shapes 与字体，`EchoPaperTexture` 以低 alpha 固定图案绘制在内容下方，不拦截触摸和选区；声呐在未自绘背景的创作等页面由根背景提供材质，Scaffold 改为透明容器；拾页仅对 Markdown 普通段落应用首行缩进，列表、代码、表格与原文字不改结构。选区滚动只改共享 `editorSelectionScrollStep`，四个编辑入口同步受益。

涉及 `PersonalizationManager.kt`、`ui/theme/*`、`MainActivity.kt`、共享 `EchoControls / EchoGlassCard / EchoHaze / EchoScrollableTextEditor / EditorInteractionPolicy / MarkdownText / SyntaxHighlighter`、首页 / 对话 / 设置 / 文件夹 / 创作页面、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt` 及版本配置。最终冻结验收 `20261031-230059-368` 脚本 / Gradle 退出 0，583.941 秒；88 套件 / 1,046 项测试实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，`Echo-v2.8.23.apk` 25,472,793 字节，SHA256 `0c192a5543948a34a91390c1aa4bb037b7622d45f5cd6212b8daf5b6eefa257d`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**；APK 446 条目 CRC、31,516 DEX 字符串 / 8,072 资源值与新增 24 条可读 DEX 字符串人工复核未决 0，186 张图片与 2.8.22 一致，新增资源字符串 0。发布目录由 219 文件（218 APK）排他复制为 220 文件（219 APK）。

设备边界：无连接设备，未验证安装启动、主题字体 / 材质视觉、输入法拖选、触控和真实服务商；人工需检查三主题明暗切换与重启持久化、主要页面 / 弹窗 / 编辑器对比和长文本拖选。版本提交 `9febfaf3eef17059c9d3a745aa242b0fffa99985` 与 `v2.8.23` 已推送并核验远端一致；Echo v2.8.23 Release 唯一 APK 附件的 GitHub digest 和匿名资产下载 SHA256 均与本机一致。按最新版策略已删除远端旧 v2.8.22 Release / 标签，本机历史标签和 APK 保留。

**历史已发布 2.8.22/208（2026-10-28）**：新增默认开启的全局“流式输出”开关，入口“设置 → 模型失败与重试”；基线 `main/f886e43`。开关用独立偏好键保存，旧设置草稿不会覆盖；对新请求生效，同一请求的重试和备用 Key 使用固定的输出方式。关闭后等待完整回复返回，不修改服务商地址、密钥或模型配置。

临时实施方案与影响面：用户提供的上游错误为 `streamGenerateContent is not supported`，并确认其他客户端也受影响；本轮提供可切换的非流式通道，不把服务商能力变化当作本地配置错误。OpenAI 兼容请求使用 `stream=false`、`Accept: application/json` 并移除 `stream_options`；Anthropic 完整 JSON 响应体解析正文 / 思考块、停止原因与用量。关闭时禁止摘要、命名、翻译及辅助任务进入流式保底；复用消息保存、变体、取消和统计。首个有效回复等待仍为 120 秒，非流式长推理可能触及边界；Room v37 / 20 个实体和消息格式不变。

涉及 `PersonalizationManager.kt`、`SettingsRetryControls.kt`、`SettingsScreen.kt`、`AiRepository.kt`、`Models.kt`、`RetryPreferencesTest.kt`、`ChatRetryRepositoryTest.kt` 及版本配置。第二轮完整 verify `20261028-113832-743` 退出 0，454.714 秒；88 套件 / 1,044 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，约 8 分 20 秒；`Echo-v2.8.22.apk` 25,472,793 字节，SHA256 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`；v2 签名退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。APK 审计退出 0，新增 13 条记录 / 12 个唯一字符串人工复核未决 0，基线 20 条候选人工复核未决 0；发布目录原 218 个文件（217 个 APK）全部保留。版本提交 `4487fbf14ad82a1d026643fb49626add0d28d257` 与 `v2.8.22` 已推送，push 退出 0，远端版本标签已核验指向该版本提交。GitHub Release 已发布唯一附件 `Echo-v2.8.22.apk`，上传摘要及匿名下载 SHA256 均为 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`，publish 脚本退出 0，Release 正文与 `release-notes/latest.md` 一致。cleanup 退出 0，远端仅保留 v2.8.22，已撤下旧 v2.8.21 Release / 远端标签；本机历史标签和全部 APK 保留，原 218 个文件（217 个 APK）的名称 / 大小 / SHA256 均未改变。

上传前已核查完整 15 份暂存文件及提交 / 标签元数据：5 个候选均为公开链接、协议文案或 TEST-NET-1 合成测试夹具，人工复核全部通过，元数据未决 0；私有核查报告未上传。本轮发布后文档另行提交，提交与推送前须按变化后的完整候选再次核查。

设备与接口边界：无连接设备，未验证安装启动、触控及真实服务商是否允许非流式请求。

首轮 verify `20261028-112627-799` 退出 1，609.167 秒；88 套件 / 1,044 项测试，仅新增非流式取消回归失败 1，其余 1,043 项通过，错误 / 跳过 0；最终 Lint 任务未完成，不记为通过。回归发现主动 `Call.cancel()` 后 OkHttp 可返回 `Socket closed`，旧识别会误当网络错误重试；双协议异常出口已结合本次 `Call.isCanceled()` 规范化主动取消，保持传输及 `FirstTokenDeadline` 超时语义，未放宽测试。修复后重新冻结，最终结果见本轮验证记录。

**历史已发布版本（2026-10-27）**：2.8.21/207 修复对话内设定与时间线捕捉窗口被统一布局错误撑高、对话文本被抬升和页面空白问题；候选区仍显示在输入框上方，短内容自然收缩，长内容正文内部滚动；思考强度改为输入框上方紧凑卡片，减少说明并使用动态思考态 Bot 图标。影响限于 UI 布局和展示，不改请求协议、模型参数语义、消息数据格式或数据库，Room v37 / 20 个实体不变。

临时实施方案：根因是父级 `weight(1f)` 默认填满审阅区，底部栏高度被计入消息列表底部间距；本轮以 `ChatReviewPanelStack` 固定 `weight(1f, fill=false)` 并让状态提示紧跟候选区，再由 `ChatReviewInputLayout` 统一锚定到输入框上方。思考窗口移除独立居中 Dialog，改为输入栏同一布局中的 220dp 上限卡片，内部滚动，删除不必要说明，标题左侧使用 `BOT_ORB` 思考态动画。

涉及 `ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatInputComponents.kt` 与 `UiPolishRegressionTest.kt`；新增 6 项 Compose/Robolectric 几何回归，覆盖短 / 长候选、小屏和高输入栏、无候选、真实双候选、长时间线和思考卡片与输入框相邻。

最终冻结验收 `20261027-150815-700`：标准 verify / Gradle 退出 0，415.541 秒；88 套件 / 1,034 项测试失败、错误、跳过均 0，Lint 0 Error / 103 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，约 381 秒。候选 APK 2.8.21/207、25,472,793 字节、SHA256 `4a726ef1ee506a5292d50f92b4b38eea07933b177d05f905565f47730c2616b0`，com.aiassistant、arm64-v8a、minSdk 26 / targetSdk 34 / compileSdk 34、不可 debug，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。

完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 全通过，31,480 条 DEX 实际字符串 / 10,624 条资源字符串；16 个唯一新增字符串（17 条记录）逐项关联源码、DEX 类型 / 原型和 R8 构建结构复核，未决 0；186 张图片与已审 2.8.20 基线内容及元数据一致。排他复制退出 0，指定本机发布目录原 217 文件（216 APK）的名称 / 大小 / SHA256 保留，无覆盖或删除。 Git 提交 `0b6eeb12e2172101492c1e24b742949e27cf3647` 与 `v2.8.21` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致：Echo v2.8.21 Release。按仅保留最新版策略已撤下新仓库旧 v2.8.20 Release 与远端标签；本机标签和全部历史 APK 保留。未连接真机或模拟器，自动测试和构建不能替代设备安装启动、输入法 / 触控、窗口位置和动态视觉验收。

**历史已发布版本（2026-10-27）**：2.8.20/206 为 Bot 状态颜色加入渐变，保留主动暂停与连接错误的区分，收紧正常正文的错误误判，并纳入此前已提交的输入法重复唤起修复。最终冻结验收 `20261027-132556-501`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，457.111 秒；88 套件 / 1,028 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。 Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，262.502 秒。`Echo-v2.8.20.apk`：25,472,793 字节，SHA256 `4c4a0ed4346a4441de0ab8d2412d0ec441b973c5c1377cd6dcc675b12d2b1173`；com.aiassistant、2.8.20/206、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。aapt / apksigner v2 校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上一版及项目 JKS 一致，Android Debug **非正式生产签名**。 完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 通过，31,550 条 DEX 实际字符串 / 10,624 条资源字符串、已知私人标记、签名块和图片元数据无未决项；45 个唯一新增字符串（46 条记录）逐条关联源码、DEX / R8 结构及公开构建元数据复核。186 张图片与已审 2.8.19 基线内容 / 元数据一致，changedImage 为 0。排他复制退出 0，指定本机发布目录原 216 个文件（215 APK）的名称 / 大小 / SHA256 均保留，无覆盖或删除。 Git 提交 `4062d2fd35b8a0dd18dc55c9f81db0f1b55ce319` 与 `v2.8.20` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致（历史 Release）。按仅保留最新版策略已撤下新仓库旧 v2.8.19 Release 与远端标签；本机标签和全部历史 APK 保留。Room v37 / 20 个实体不变。

**2.8.19 已发布主题（2026-10-26）**：基线 `main/75e40c4`。本轮正式接入 DECKLE（毛边文库）和 COTTON（棉纸诗笺）两套纸本主题，保留五个旧主题；另外两套纸本方案继续仅供预览。源码冻结验收、构建和 APK 隐私核查已通过。最终 verify `20261026-203246-800`：脚本/Gradle 退出 0，619.399 秒；88 套件 / 1,018 项测试 EXECUTED，失败/错误/跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建 `assembleRelease --no-daemon --build-cache` 退出 0，412 秒。 `Echo-v2.8.19.apk`：25,472,793 字节，SHA256 `2c7c49a120b438eaeaca89b89999c70f1aac9a11e5e58df97fa33936dc260cb1`；com.aiassistant、2.8.19/205、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a；aapt 与 apksigner v2 验证退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。排他复制校验退出 0，原 215 个文件（214 个 APK）名称/大小/哈希保留。 APK 隐私扫描通过：446 个 ZIP 条目 CRC 全通过，31,534 条 DEX 实际字符串、10,624 条资源字符串、已知私人标记、签名块与图片元数据扫描未决 0；新增可读字符串已逐条关联主题/纹理/组件源码人工审阅，186 张图片与 2.8.18 基线内容和元数据一致。 版本提交 `bbf04cde5d694ac97d22031b73543c6fdb45a225` 与 `v2.8.19` 已推送且远端一致，核验时无待推提交。Echo v2.8.19 Release 创建并上传唯一手动 APK，GitHub 摘要与匿名下载 SHA256 一致，publish / cleanup 均退出 0；远端仅保留 v2.8.19，本机旧标签与 215 个历史文件（214 APK）保留。

- DECKLE / COTTON 的浅深配色、主题选择和持久化已接入设置；Room v37 / 20 个实体、请求协议和消息数据不变。
- `EchoPaperTexture` 以固定种子生成半透明噪点与短 / 长纤维缓存 Shader，纹理绘制在文字下方且不拦截触摸；首页、聊天、设置背景以及 `EchoGlassCard`、`EchoHazePanel`、`EchoGlassDialog` 共享组件统一挂载。
- `Type` 使用既有 `echo_literary_regular` 字体，`EchoThemeStyle` 提供纸本行距、字距和低圆角平面；`MarkdownText` 仅调整普通段落（毛边 2em 首行缩进，棉纸 5dp 段距），列表 / 代码 / 表格 / 原文字不变。
- 前轮 Bot 状态符号右移与颜色引用误判修复随本轮进入包。

临时实施方案与影响面：原主题系统主要提供颜色和控件样式，缺少纸张材质层，且 Markdown 排版无法区分普通段落与结构化内容。本轮新增 `EchoPaperTexture.kt`，在 `Theme.kt` / `EchoThemeStyle.kt` / `Type.kt` 统一主题语义；更新 `HomeScreen.kt`、`ChatScreen.kt`、`SettingsScreen.kt`、`SettingsAppearanceTab.kt`、`EchoGlassCard.kt`、`EchoHaze.kt`、`MarkdownText.kt`、`PersonalizationManager.kt`，并扩展 `RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt` 等回归覆盖。纹理只负责视觉层，不改变点击、滚动、选择或请求链路。

未连接真机或模拟器；自动测试、浏览器预览和构建成功不能作为安装启动、键盘 / 触控、设备动画或真实接口验收。

**2.8.18 已发布修复（2026-10-26）**：基线 `main/ba0d4e4`。源码和测试冻结后的完整验收、Release 构建、产物 / 签名及 APK 隐私核查通过；版本提交与标签已推送，Release 唯一手动 APK 附件及匿名下载核验通过。

- 输入栏思考按钮匹配原智能搜索的窄尺寸；智能搜索按文字自然撑开并居中。思考窗口恢复 `EchoPillSlider`，无外框档位文字与吸附点对齐；大字体空间不足时可横向查看，`Default` 仅显示英文名称，参数省略语义不变。
- 时间线 / 设定候选使用自然内容高度及可用高度上限；只在内容超限时滚动正文，不强制撑满整个窗口，保留固定标题、操作和草稿。
- `EchoNativeTextField` 区分较早回传值与真实外部替换，保留选区 / IME 组合输入；点击内容空白或键盘关闭后的再次点击可重新请求焦点和输入法。共享编辑器拖选自动滚动限速，覆盖输入、回复编辑与提示词等入口。
- 暂停时约 900ms 闭眼收势，错误时约 1500ms 摇头并变为 `><` 眼睛；历史状态和减弱动态使用落定表情。Bot 本体对齐整个胶囊中心，右上状态符号不影响该锚点；折叠胶囊按当前可见单行测宽，消除可选 Token 隐去后的尾部空白。
- Bot 浏览器预览同步动作参数；四套纸本主题保持仅预览、未应用，不改变主题偏好。用户截图未复制入仓库。本版无数据库迁移、API 请求或用户数据格式变更。

未连接设备，自动测试和浏览器预览不能作为安装启动、键盘 / 触控、设备动画或真实接口验收；走查步骤及本轮源码 / 测试文件清单见 `walkthrough.md`。

最终 verify `20261026-141333-381`：脚本 / Gradle 退出 0，290.776 秒，88 套件 / 1,013 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致；`git diff --check` 退出 0。浏览器参数重建预览的 4 种宽度和 37 帧过渡检查通过，错误 0。

Release `assembleRelease --no-daemon --build-cache` 退出 0，391.35 秒；`Echo-v2.8.18.apk` 为 25,472,501 字节，SHA256 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491`，`com.aiassistant`、2.8.18/204、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。aapt 与 apksigner v2 验证均退出 0；证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与项目 JKS / 旧包一致，Android Debug **非正式生产签名**。指定目录排他复制退出 0，原 214 文件（213 APK）名称、大小及 SHA256 均未变，没有覆盖或删除。

APK 隐私核查通过：446 个 ZIP 条目 CRC、DEX / 资源与已知私人标记、签名块 / 图片元数据均已扫描，新增可读项逐条人工审阅并关联源码，未决 0；186 张图片与已审基线内容 / 元数据一致，未发现用户数据或凭据。未知混淆私人值、设备数据和平台缓存不在保证范围；提交 / 上传候选仍需独立核查。

发布结果：版本提交 `1e16b10028c412bc01912c374b83034451f4b268` 与 `v2.8.18` 已推送并和远端一致，核验时无待推提交。v2.8.18 Release 创建和唯一手动 APK 附件上传完成，发布退出 0，GitHub 摘要、匿名下载 SHA256 与本机 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491` 一致。旧版处理退出 0，仅撤下新仓库旧 v2.8.16 Release、远端 v2.8.16 / v2.8.17 版本标签，远端仅 v2.8.18；本机旧标签与全部历史 APK 保留。此后六份维护文档单独收尾并核查提交，公开说明冻结，不新建 / 移动版本标签，不重复编译。

以下为历史版本与阶段记录，行为和验收数字不代表 2.8.18；当前行为以本节顶部为准。

**历史 2.8.17 发版补充（2026-10-26）**：

- Bot 暂停 / 错误状态加入 520ms 活动态进入与稳定落定；扁扁体态的右上符号使用独立锚点并通过画布边界测试。
- 四种纸本主题预览重做材质结构；Bot 预览加入暂停 / 错误 / 恢复动图。预览不应用到 App。
- Release `Echo-v2.8.17.apk`：25,456,117 字节，SHA256 `72bd79b22e3e6016b36b89eb83a64c3b85eb02b2be3049fa6daf89bf6dee45e9`，versionCode 203 / versionName 2.8.17，arm64-v8a，签名为 Android Debug **非正式生产签名**；证书摘要与 v2.8.16 及项目 JKS 一致。
- 最终 verify `20261025-235531-637` 退出 0，321.196 秒；88 套件 / 1,007 项测试，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning；Release 构建退出 0。

**历史源码完善（2026-10-25，当时未发版）**：

- 候选审阅区固定可用窗口，内部正文独立滚动；输入栏与 IME 空间按实际测量，长文可全屏编辑。
- Bot 动画另有浏览器预览，覆盖七种状态和暂停 / 错误 / 恢复过程；不改变 Android 当前主题设置。
- `ReasoningControls` 支持 Default（默认）省略强度语义；普通协议省略 effort，原生预算式 Anthropic 契约保持明确预算档位，不能用 Default 伪造省略预算。
- 思考与智能搜索按钮统一控件尺寸；强度弹窗改为统一弹窗、独立 FilterChip、8dp 间距和最小点击区域。
- `EchoNativeTextField` / `EchoScrollableTextEditor` 统一输入、回复编辑和系统提示词的原生选区 / 滚动坐标；`EchoTextToolbar` 修复窗口坐标与窄屏操作。
- `EchoDialogLayout` 统一弹窗安全区、16dp 横向 / 24dp 纵向边距、Standard 480dp / Expanded 640dp 宽度和 90% 最大高度；模型选择统一当前项圆点。
- 纸本预览保留真实页面结构并强化四种材质装帧差异，新增 Bot 动画预览与动图；均未应用到 App。
- 版本、Room v37 / 20 个实体不变；本轮未构建 APK。

最终冻结验收 `20261025-213354-276`：标准 verify 退出 0，340.69 秒；88 套件 / 1,006 项单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。

**纸本主题预览校正（2026-10-25）**：上一版概念样稿偏离实际页面，现按 HomeScreen、ChatScreen、ChatInputComponents、ChatSettingsDialogs 与 EchoAppShell 重建：真实首页 / 普通聊天 / 三页签对话设置弹窗；四种纸本材质保持同一组件结构，源码对应与示例设置在预览中列明。只改预览和维护记录，App 源码及偏好不变。浏览器 15 组布局、17 组交互通过，错误 0；标准 verify `20261025-203849-905` 退出 0，13.885 秒，Android 输入未变，编译 / 1000 项单测 / Lint 分析 UP-TO-DATE，沿用既有完整验收。

**历史源码更新（2026-10-25，当时未发版）**：

- `design/book-theme-preview/` 提供毛边文库、素纸线装、牛皮手札、藏书精装四套纸本交互样稿；真实会话首页、聊天与对话设置弹窗可切换，尚未接入或应用为 App 主题。
- Bot 标识及右上角符号放大，新增主动暂停和连接 / 回复失败状态，包含历史中断恢复、减弱动态和七状态预览。
- API 密钥页新增多 Key 轮询开关，关闭固定首个启用 Key；按地址及协议保存，旧设置默认开启，沿用现有独立策略备份边界。
- 模型发现以当前来源成功清单为准，将已添加但未返回的模型置顶；提供已添加 / 移除、完整懒加载列表和搜索。明确空数组为成功空清单，失败或畸形响应不标失效。
- 候选审阅面板按实际输入栏及 IME 分配高度，固定标题与操作、正文独立滚动；两类候选互斥展开、保留草稿及位置，长文可全屏查看编辑。
- 应用版本、Room v37 / 20 个实体不变；本次未构建、复制或发布 APK，最新公开安装包仍为 v2.8.16。

最终冻结验收 `20261025-182554-240`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，294.672 秒；编译通过，88 套件 / 1000 项完整单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入前后哈希一致，`git diff --check` 退出 0。

本次功能提交 `86614d9f63fd9e0f94a7c6dff6eb734c87d740ad` 已推送至 main；`git push --no-follow-tags origin HEAD:main` 与 `git ls-remote origin refs/heads/main` 均退出 0，远端与本机提交一致、无待推提交。提交前完整 32 个候选文件（含七张合成预览图）及待推提交 / 元数据核查通过，未决 0；原未跟踪素材保留。本条为功能提交后的纯文档收尾，不改验收源码、不新建版本标签或 Release。

**已发布更新（2026-10-23，v2.8.16）**：

- 捕捉到的设定、时间线和提取失败提示共用限高滚动区域，长内容可滑动查看；输入栏优先保留空间，标题为关闭按钮留位。
- 每次提取使用独立候选 ID，修复连续相同的总结失败或候选内容经状态合并后点击 × 无法关闭；旧窗口回调不会误关下一条候选。
- 主动暂停前尚未恢复的连接错误与已生成正文、思考一同保存，可展开查看和复制；已恢复错误继续清除，诊断内容不会进入后续模型上下文。
- 创建分支立即显示进度并阻止并发重复创建；隐藏输入关联改为一次消息快照重映射，避免长历史逐条重读。分支仍保留消息版本、设置及有效注入关联。
- 修复数字链接、脚注和分组引用的点击及网址解析，支持编号资料、Markdown 链接、裸网址与本轮搜索来源回退；缺失真实网址时明确提示。链接详情使用纵向操作区，避免“打开网页”按钮受长网址挤压反复换行。

**已发布 v2.8.16 验证**：最终冻结记录 `20261023-153343-364`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，296.515 秒；88 个套件/988 项完整单测，失败/错误/跳过 0，编译及 Lint 通过；Lint 0 Error/102 Warning，输入哈希一致，`git diff --check` 退出 0。Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，376.18 秒。

**安装包**：`Echo-v2.8.16.apk`：25,406,965 字节，446 个 ZIP 条目且 CRC 全通过；com.aiassistant、2.8.16/202、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。SHA256 `77774547a604d2228db74b0a3443228f9517b9fb4582315105a36c2c0aac88de`。v2 签名证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与 v2.8.15 及项目 JKS 一致，Android Debug **非正式生产签名**。

**隐私与历史保留**：完整 APK 内容扫描及人工差异检查通过，未决 0；186 张图片内容与元数据和上版一致。完整候选文件、暂存区、待推提交/标签与公共维护者元数据在每次上传前复核；原未跟踪内容、本机配置/凭据、日志、缓存和产物均排除。仅以排他创建新增唯一版本包，原有 212 个文件（211 个 APK）的名称、大小与 SHA256 均保留。未知私人值或专有二进制语义不能由通用模式完全保证。

**Git 与发布状态**：版本提交 `16b735b09ec57d0441160e07c1fcc65e1685407f` 与 `v2.8.16` 已推送并核验；最新版 Release 唯一 APK 附件、GitHub 摘要及匿名下载 SHA256 一致。仅撤下新仓库远端 v2.8.15 Release/版本标签，本机旧标签与全部历史 APK 保留。旧版撤下曾遇网络/TLS 中断，每次先只读复核状态；改用关闭连接复用的请求后完成，最终撤下与核验退出 0。

**升级与验收边界**：Room v37（20 个实体）不变；同 applicationId、同签名及更高 versionCode 满足保留数据覆盖升级条件，无需卸载或清除应用数据。未连接真机或模拟器，安装、启动、键盘/触控、动态布局与用户真实接口仍须设备验收。多次独立搜索对同一局部编号给出不同网址时，正文明确网址优先；没有明确映射的歧义或缺失来源不猜链接。

**技术栈**: Kotlin 2.2.21 + Jetpack Compose (BOM 2024.06.00) + Room 2.8.4 + Retrofit 2.9.0

> 工作流、最高准则与 APK 发布铁律的唯一权威版本在工作区根目录 `AGENTS.md`；本文件是项目事实卡，与其冲突时以 AGENTS.md 与代码为准。

---

## 维护规则（摘要，细则见 AGENTS.md）

当前开发/发布仓库为 chat-Echo，旧项目仅作本机历史或待审核来源。`APP改进/` 含大量错误或过时内容，默认不作为项目事实或实施依据；事实以当前源码、配置和可复核结果为准，完整约束指向工作区 AGENTS.md。“构建 APK”命令包含 Agent 执行的隐私审核、逐项同步、验证构建、新仓库推送与最新版 APK 发布；不是后台自动同步。冲突或疑点未确认停止相关操作，严禁带入旧 Git 历史。完整规则见工作区 AGENTS.md §2.1，仓库执行清单见 WORKFLOW_GUIDELINES.md。

1. 每次代码变动后都必须提交到 Git。
2. 每次版本更新后都必须创建对应版本标签，例如 `v1.7.2`。
3. 每次代码变动或版本更新后都必须推送到远程仓库：
   远程地址以本地 Git `origin` 配置为准。
4. 每次交付时必须给出详细更新内容说明，包括：
   - 修改了哪些功能
   - 修复了哪些问题
   - 是否构建 APK
   - APK 路径
   - Git 提交号
   - 版本标签
   - 是否已完成网络备份
5. **APK 发布输出路径与历史版本安装包永久保留准则（最高铁律）**：
   - 本机输出位置只使用工作区 AGENTS.md §4 指定的发布目录，不在公开文档复制机器路径；
   - 绝对严禁删除、覆盖或清理其中的任何历史版本安装包；
   - 每次发布仅增量复制唯一定名安装包 `Echo-v<version>.apk`，所有本机历史安装包必须永久保留。
6. 不允许提交本机敏感文件或构建产物，包括 `local.properties`、keystore、`.env`、`app/build/`、`.gradle/` 等。
7. **每次上传前必须进行隐私核查**：完整暂存文件、待推送提交/标签/元数据及所有附件均须检查；不包含用户任何个人信息或隐私，疑点未确认即禁止上传。自动扫描结合人工复核，报告只写脱敏结果；详见工作区 AGENTS.md §6 与 [WORKFLOW_GUIDELINES.md 的强制隐私核查](WORKFLOW_GUIDELINES.md#强制隐私核查)。

---

## 数据库结构（v40，实体清单以 `data/local/AppDatabase.kt` 为准）

| 实体（表） | 说明 |
|------|------|
| Folder | 文件夹 |
| ApiConfig | API 配置 |
| Conversation / Message | 对话与消息（会话含 enableSessionMemory/enableTimeline/enablePersonalization/enableReplyDirections/replyDirectionCount、enableInputInjection/inputInjectionTrigger、directorNote/activeModeChips/chatVarsJson 与高级采样参数；消息含 modelName/replyDirection、modelContent 和 injectionTargetMessageId） |
| ApiUsageStat | 使用统计；请求用途、Token 来源、缓存读取/缓存写入（cacheCreationTokens）、完成状态与首段等待 |
| EnvironmentVariable | 环境变量（加密存储，支持宏引用） |
| PromptTemplate | 提示词模板 |
| MemoryItem | 全局与会话专属记忆设定（含 category/importance/isPinned/archivedAt/supersededById/relatedIdsJson/accessCount/lastAccessedAt） |
| ConversationSummaryChunk | 长篇剧情分块摘要与压缩断点（conversation_summary_chunks，含置顶伏笔与来源标记） |
| VectorEmbeddingEntity | 可选 M2 语义向量缓存（vector_embeddings，按 embeddingSpaceId 隔离，不入 JSON 备份） |
| StoryChapter | 长篇创作章节大纲、场景节拍（beatSheetJson）与字数进度（story_chapters） |
| ForeshadowingItem | 剧情伏笔追踪台账（foreshadowing_items，支持未回收/推进中/已回收状态） |
| RegexRuleEntity | 双模式正则清洗规则（regex_rules，区分渲染层卡片美化与发送层深度清洗） |
| ConversationBranch / SelectedModel | 会话分支 / 模型选择与排序 |
| CharacterProfile / CharacterTag / CharacterTagCrossRef | 角色卡（含章节状态演进补丁 progressionsJson）/ 角色标签及关联 |
| RoleplayScenario / RoleplaySession / RoleplayMemory | 角色扮演场景 / 会话 / 记忆 |
| WorldBook / WorldBookEntry | 完整世界书（次关键词 4 逻辑、正则/整词/概率、Sticky/Cooldown/Delay、递归控制、`@D` 深度与演进补丁） |
| TimelineNode | 剧情时间线 |
| BackupIdentity | 跨设备实体稳定身份（backup_identities） |

迁移链至 `MIGRATION_39_40`（`data/local/migrations/AppDatabaseMigrations.kt`）；Room schema 导出至 40（`40.json`）。v39→v40 为 `conversations` 新增 `enablePersonalization INTEGER NOT NULL DEFAULT 0`（单会话「关于我」与自定义偏好开关，默认关闭）；迁移保留全部旧数据，便携备份同步支持并向下兼容导入旧版 v39 / v38 / v37 快照。修改实体必须 version+1 并新增 Migration，禁止 destructive migration。

---

## 核心功能

1. **API配置管理** - 支持OpenAI兼容格式 + Anthropic格式
   - **HTTP 访问权限**：设置独立入口；默认关闭、名单空，添加不自动开启、关闭保留。按精确主机/IP/端口/路径段匹配，可省略 http://，拒绝通配符/账号/查询参数。network_security_config 静态开启传输，HttpAccessPolicy 动态默认拒绝，新增自有客户端必须 guard；不关闭 TLS 校验。权限保存在 http_access_permissions，不随便携聊天备份迁移。HTTP 不加密消息/Key，仅可信网络使用；组网仍需手机可达。
2. **对话功能** - 流式响应、思考模式、文件上传、Markdown渲染；思考能力以接口显式字段优先、具体型号资料补充，按接口/协议/模型隔离缓存，设置/胶囊/请求共享原始档位。模型名仅展示层格式化；普通对话的记忆与世界书位于提示与记忆分区，故事工作区可直接切换会话设定、时间线与世界书；连接生成保持稳定挂载、按实际底部溢出距离跟随。
   - **输入注入回复**：对话设置 → 提示与记忆，默认关闭。界面显示原输入 P 与原模型回复 A，后台保存 A + 两个换行 + P，再以用户自定义触发语 T 发出请求；不添加标题、标签或固定模板。触发语不能仅为空白，失败重试不重复注入，分支/备份按本地消息 ID 映射关联，关闭后新消息恢复普通流程。
   - **编辑与滚动摘要**：手动编辑正文、自动追加输入均保留摘要正文、覆盖水位和时间戳；主动重新压缩/生成摘要才依据编辑后的原文重建，失败和取消保留上次摘要，迟到结果不能覆盖并发修改。
   - **摘要与直接截断**：拒绝字段、拒绝结束原因、安全说明及纯标题/空占位结构不作为有效摘要；既有异常摘要不覆盖原文，成功重建后替换。LT/6 按当前会话 10%～90% 截断比例从最早完整轮次计算，置顶和最新一轮保留，不调用/注入摘要、不删除聊天，超预算不自动扩大截断范围；LC/5 仍表示保留比例。候选预览不改已确认用量，独立记忆/时间线/世界书沿用原设置。
   - **后台记忆提炼**：消息保存不调用模型，主聊天结束后一次提炼；辅助模型优先、不同会话活动模型备用、本地规则兜底，保存与候选复用。两类记忆关闭不请求，取消不兜底写入，返回后校验源消息/开关/恢复 epoch；原有思考内容清理、分类、冲突处理和角色隔离保留。
   - **思考 wire 兼容**：没有接口证据时不猜测 OpenAI-compatible thinking 扩展和显式 none；Anthropic 4.6 兼容回退保留 enabled/budget_tokens，有明确证据或仅支持 adaptive 的型号使用 adaptive/output_config，不给后者发送已移除的预算字段。显示、强度和原始模型 ID 保留。
    - **连接重试**：设置 → 模型失败与重试，总开关与默认展开的 19 类规则、0–20 次额外尝试、备用 Key 开关；每次失败立即提示原因，恢复输出后清除。无输出才重试、取消不重发；普通/角色回复与辅助模型共用分类规则，主请求首有效正文/思考等待 120 秒，正常输出后沿用 600 秒空闲读取。
   - **联网搜索**：Exa / Tavily / Mwmbl / SearXNG，选项只显示名字；请求结果数 1–100，Tavily 单次最多 20。Exa 托管/Mwmbl 免 Key；SearXNG 需要 HTTPS、允许 JSON 的用户实例，公共服务覆盖与配额不保证。
3. **会话分支** - 从任意消息点创建分支对话
   - **回复前选择方向**：对话设置 → 模型与生成提供开关与 2–4 个方向数量（默认关闭/2 个）；当前会话模型按真实上下文组织方向，再由用户选择后正常回复。「自行决定」从列表选一个；「其他」可填方向，留空采用列表外的新方向。等待可稍后继续、离开页面重进恢复（仅进程内），失败可重试/跳过/取消。仅最终回复进入历史与提炼，选定方向保存为本轮消息元数据，不自动成为长期设定；普通重生成重新选择，失败重试复用已选方向。开启增加耗时与费用，模型不编造历史依靠提示约束、非真实性保证。
4. **模型列表选择** - 可选择显示哪些模型
5. **使用统计** - 实际正式/辅助请求用途、上报/估算来源、重试/失败/中断、Token与缓存、首段等待、P50/P95完成耗时和端到端吞吐；供应商＋模型共同筛选，Long汇总。旧数据保持未分类，不反推缺失字段。
6. **数据备份** - 自动备份、手动备份、事务逻辑快照；新格式稳定身份支持单会话往返覆盖（编辑、删除同步），旧格式首次独立导入。
7. **提示词系统** - 预设模板、全局提示词
8. **环境变量** - 加密存储、变量引用
9. **首页布局与统一导航** - 设置可选聚焦对话（底栏）与侧栏工作台（左栏）；二者统一提供会话、创作、统计、设置四入口，选中状态与返回路径共用目的地定义。布局切换即时应用，导航保留页面状态；聊天和编辑等详情页保留原有完整空间。紧凑列表与“显示继续故事”独立开关对两种布局生效，继续故事只从可见会话关联的真实故事中选取，排除隐藏/私密会话。
10. **外观与阅读** - 15 套视觉预设：经典、晴空、夜航、索引、墨白、毛边文库、棉纸诗笺、拾页、声呐、构型、青瓷、蓝图、漆匣、晨刊、放映室；全 15 套均拥有独立底纹/材质、框体工艺、版头字标、分隔线、Markdown 标题装饰、消息时钟格式与统一自适应几何（含随外框联动的输入框调节柄与外观列表微缩预览），「放映室」浅色采用银盐胶片印样灰调。明暗模式保持独立；创作阅读页支持沉浸叙事、简洁正文、分栏上下文、书页典籍、紧凑速览、剧本分镜 6 种排版，创作正文支持沉浸衬线、清晰无衬线、稿纸等宽、跟随系统、经典宋体、精印书宋、轻盈细黑、随笔手写 8 种字体；资料栏宽屏并排/窄屏折叠。细光标、微声波、墨环用于流式与等待指示，系统关闭动画时静止。阅读排版与字体可分别应用到普通对话；历史头像/背景可删除，14款预设色（含纯白/纯黑）保持固定颜色。模型头像默认显示，关闭后有同心圆、轨道、棱镜、声纹，圆圆、方方、扁扁三款极简Bot及圆豆、方糖、团子、小方四款线条Bot；三款极简Bot保持自然等比例双眼，靠视线、体态与节奏区分连接、思考、输出和一次完成，历史消息保持静止，最新成功回复完成收势后可进入符号待机，设置可单独预览七状态（含主动暂停与连接 / 回复出错），思考气泡显示独立。首页、主题、阅读、动画独立持久化，应用内设置经偏好监听即时刷新；直接恢复备份 XML 后仍需重启应用。UI 与主题设计规范及自动更新流程见 [UI_THEME_DESIGN_SPEC.md](UI_THEME_DESIGN_SPEC.md)。
   - 本版展示：沉浸用户消息使用透明底细线引用，保留附件与操作；仅字体作用域不改变气泡。外观阅读设置可隐藏普通/创作思考胶囊与正文，模型身份、必要请求状态和错误继续显示；请求和数据不受展示开关影响。

### 世界书与聊天行为

- **世界书导入**：角色与创作页、设置中的世界书入口可读取 SillyTavern `entries` 对象、Character Book `entries` 数组或角色卡内嵌 `character_book`；2 MiB / 2000 条上限，严格检查结构。预检后事务新增同名独立副本，整书默认关闭，导入不会自动绑定。
- **兼容边界**：这是基础内容导入。正则、宏、次关键词逻辑、位置/深度、概率等高级语义及未知字段会提示；受影响条目默认停用，原始扩展不保存，必须显式接受兼容损失。外部 `order` 只转为预算保留优先级，不保证原插入顺序，不提供无损往返承诺。
- **范围与触发**：世界书总开关外，书目选择有三种状态：未指定（`null`）使用全部已启用书、显式空选择不使用任何书、指定 ID 仅使用选中的已启用书。普通对话、角色创作及方向准备共用选择策略；压缩前最近 4 条有效原文与本轮输入参与匹配，折叠旧回复变体并排除不参与上下文的消息，不用全局教学文案触发词条，旧置顶不冒充近期消息。
- **预算与优先级**：统一默认预算为 1500 个估算 token，包含条目与标题包装成本；常驻、同类高优先级先入选，过大条目跳过后继续尝试较小条目。数字仅影响预算内保留顺序，不改变 API 指令权限。后台返回匹配/未命中/禁用/超预算等原因；完整可视诊断页仍待后续设计。
- **提示词与时间**：保留用户全局创作规则和故事要求，移除每张角色卡重复注入的固定文学铁律；人物卡描述人物、世界书提供背景、已确认时间线记录事件，摘要作为参考。空记忆时仍携带已明确的当前故事时间。
- **附件与保存**：重新生成恢复原图片/文件与 MIME，纯附件输入也可重试；损坏附件先报错并保留既有回复。故事角色、世界观及会话设置串行组合保存，保存后发送先等待完成，再读取新值。
- **滚动衔接**：流式回复及落库消息保持列表身份，结束生成不强制滚到回复开头；重新进入生成中的会话恢复活动回复宿主，保留手动阅读位置。
- **页面边界**：世界书导入、书目选择和使用说明已接入。首页方案 01 聚焦对话与 02 侧栏工作台已落地；03 创作书架、04 索引仪表盘、05 时间线叙事、06 一页任务仅为预览，完整世界书可视诊断页仍未实现。公开研究与后续范围见 [research.md](design/roleplay-rework/research.md)。

---

## 版本历史

| 版本 | 数据库 | 主要更新 |
|------|--------|----------|
| 2.8.25（已发布） | 37 | 备份导入容错（清理失效关联 / 跳过派生行并报告）；平板与宽屏内容列居中适配 |
| 2.8.24（已发布） | 37 | 大备份导入改为流式恢复，内存与备份体积解耦；新增导入预检与真实失败原因，消除 OOM 闪退 |
| 2.8.23（已发布） | 37 | 拾页 / 声呐 / 构型三套全场景主题；文字拖选远距离自动滚动由 88dp/s 优化至 144dp/s |
| 2.8.15（已发布） | 37 | 修复启动 HTTP 状态正则的 Android ICU 字符类兼容问题，补实际正则及状态分类回归；同签名覆盖升级 |
| 2.8.14（已发布） | 37 | 自动时间线 96 字准入、多 Key 健康调度与自定义冷却；删除上下文及来源记忆保护、备用 Key 恢复、停止状态与横幅退出修复 |
| 2.8.13（已发布） | 37 | 摘要拒绝/纯标题保护、按比例直接截断与分支压缩策略继承 |
| 2.8.12（已发布） | 37 | 输入注入回复、编辑保留摘要与主动重建；纳入摘要请求参数/推理预算/紧凑二次缩短、API 路径与正文解析，以及 bot/状态放大、时间线开关、凝练提取和紧凑展示 |
| 2.8.11（已发布） | 35 | 同参数压缩重试、摘要短请求和流式兼容、失败后正常聊天与事件提炼 |
| 2.8.10 | 35 | 剧情过程与自然时间跨度、设定增量维护、分支改名、创作流程完善及长会话压缩实际应用 |
| 2.8.6 | 35 | 作品工作区重写、历史删除与主题可见性、连续压缩/提取、实际请求计量 |
| v1.3.0 | v5 | 基础稳定版本 |
| v1.3.6 | v10 | 修复闪退、数据备份 |
| **v1.4.0** | **v11** | **会话分支、模型选择、缓存命中率** |
| **v1.7.2** | **v16** | **联网搜索、隐私对话、隐藏对话、模型默认选择、UI与流式输出优化** |
| **v1.7.18** | **v17** | **液态玻璃 token 统一、深色可读性、对话气泡/输入栏、统计表格与设置页 UI 修复** |
| **v1.8.0** | **v18** | **角色扮演系统架构与功能实现** |
| **v1.8.1** | **v18** | **规范文档与限制解除、角色扮演全链路闭环、图标与UI显示优化、支持原版本覆盖更新** |
| **v2.0.4** | **v23** | **分支功能完整重构与事务原子落库、分支生成弹窗确认与跳转、隐藏对话解锁会话维持** |
| **v2.0.5** | **v23** | **非破坏性增量备份导入、复制整个对话（普通与隐藏同步）、备份单对话（普通与隐藏同步）** |

> 上表为保留的历史摘要；`CHANGELOG.md` 仅说明当前发布版本，`UPDATE_LOG.md` 记录新仓库维护事项，两者不包含完整旧版本历史。

---

## 验证命令（PowerShell 7）

```powershell
# 在仓库根目录执行
pwsh -File scripts/verify.ps1                 # 一次启动：编译、全量单测、Lint
git diff --check
```

- 仅在用户明确要求构建 APK 时运行 `./gradlew.bat assembleRelease --no-daemon`，并执行 AGENTS.md 的审核与发布流程。
- 使用 JDK 17；若 `gradle.properties` 包含其他环境的 `org.gradle.java.home`，请在本机配置有效路径。
- Android SDK 由未跟踪的 `local.properties` 中 `sdk.dir` 指定；配置与签名文件不入库。
- Gradle 默认缓存不可写时，脚本用 `-GradleUserHome` 指向自己的可写缓存目录；公共命令不绑定本机路径。完整规则见工作区 AGENTS.md §2：冻结代码后统一验证、正常增量与本地缓存、日志只留本机，不因文档收尾重复全量检查。`-RerunTests` 只重跑测试；`-VerboseTests` 恢复详细日志；`-TestForks 1/2` 为测量覆盖，默认单进程。旧 `runUnitTestsDirectly` 现为标准全量单测别名，不再只运行四个类。
- 发布产物按 AGENTS.md §4 复制到指定本机发布目录，命名 `Echo-v<version>.apk`，禁止覆盖历史包。
