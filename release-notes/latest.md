# 当前版本说明

## Echo 2.9.13/248（2026-12-04）

- **API 模型列表兼容方括号前缀与后缀命名**：
  - 新增统一清洗工具 `ModelNameSanitizer`，统一替代 `AiRepository` 与 `SettingsApiConfigDialog` 中原先将 `[` / `]` 一刀切列入首尾禁用字符的校验。
  - 自动从 API Key 拉取 `/models`、手动添加自定义模型、默认模型校验与落库读写现全面支持中转站常见的 `[渠道]模型名` 及后缀方括号命名（如 `[渠道]claude-opus-4-6`、`gemini-2.5-pro[free]`），同时继续拦截空白、控制字符、首尾引号/反斜杠、未闭合或反向括号及残缺 JSON 数组碎片。
- **API 模型拉取真实失败原因诊断**：
  - 新增 `ModelFetchErrorFormatter`，并在 `SettingsApiConfigDialog` 与 `AiRepository` 接入结构化报错展示，不再吞掉底层异常仅提示笼统的“读取失败”或“网络错误”。
  - 现可直接区分并展示 **DNS 域名解析失败（含主机名）**、**连接或读取超时**、**HTTPS/TLS 证书握手异常**、**连接被拒绝/网络中断**、**HTTP 状态码（401/403/404/408/429/5xx，自动提取 JSON 错误或 HTML `<title>`）**、**非 JSON 响应**、**模型清单为空**、**HTTP 安全访问拦截** 及 **Key 冷却中**，并自动对服务端可能回显的 `sk-...` / `Bearer ...` 密钥进行脱敏；保留“已有模型不会被判为失效”提示。
- **对话流式自动跟随与底部停靠修复**：
  - 完善 `ChatScrollPolicy` 与 `ChatScreen`：`bottomFollowDistance` 与 `isAtMeasuredBottom` 精确计入 `afterContentPadding`，新增 `reduceAutoFollowOnScrollState` 与 `runProgrammaticScroll` 严格区分程序化滚动与真实用户拖动，避免程序化滚动中间帧误关自动跟随。
  - `followMeasuredBottom()` 在底部锚点刚被流式增量推出视口但流式气泡仍在可见列表时，沿实测底边平滑 `scrollBy` 拉回，避免硬切 `scrollToItem`；流式跟随协程改用 `snapshotFlow.conflate()` 并在 70ms 节流后补齐尾帧。
- **思考过程与实时报错面板展开防裁切**：
  - `ChatMessageComponents` 新增 `shouldAnimateThinkingPanelSize`、`thinkingPanelEnterTransition` 与 `thinkingPanelExitTransition`：流式生成期间改为纯淡入淡出不做高度裁切动画，彻底消除内容持续换行长高时顶部内容被反复裁切抽搐的问题；静态消息统一采用 `Alignment.Top` 顶部锚定展开与收起。
- **回归测试与关于页同步**：
  - 新增 `ModelNameSanitizerAndFetchErrorTest`（5 项）、`StreamingScrollAndThinkingTest`（7 项）与 `ChatRetryRepositoryTest` 端到端回归测试（1 项），同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `ApiChatExperienceUpgradesTest`（103 套件 / 1,240 项测试）。
- **数据库与备份兼容性**：Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更，支持直接无缝覆盖升级。

冻结验收 `20261204-204015-037`：脚本 / Gradle 退出 0，559.047 秒；103 套件 / 1,240 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 41 秒；`Echo-v2.9.13.apk` 46,048,483 字节，SHA-256 `100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致（Android Debug **非正式生产签名**）；454 条目（0 新增 / 0 删除 / 5 项变更，解压 CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.12 逐字节一致，DEX 8,466,196 字节（+15,052 字节）、唯一字符串 35,503 条（+119 / -30），46 条新增可读中文与 73 条新增 ASCII 均人工逐条核验完毕，隐私扫描新增命中 0。注：GitHub Release 页面自动生成的源码压缩链接无法关闭，本仓库仅手动上传最新版 `Echo-v2.9.13.apk` 附件。

设备验收边界：本次未连接真机执行实机安装与交互验证；覆盖安装启动、手机端代理/直连下带方括号前缀模型列表的拉取与报错提示卡片、流式长输出贴底跟手体验及思考面板流式展开效果待人工实机复验。
