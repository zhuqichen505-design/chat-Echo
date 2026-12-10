# 当前版本说明

## Echo 2.9.21/256（2026-12-11）

- **新增「客户端请求标识」三档切换（Echo / 极简隐身 / Chatbox）**：
  - 在「设置 → 模型与连接 → 模型失败与重试」新增三选一分段控件，支持在 **Echo**、**极简隐身** 与 **Chatbox** 三种出站请求标识模式间自由切换，界面同步展示当前发送特征说明，并对新请求即时生效。
- **极简隐身模式彻底隐藏软件名与版本号**：
  - 切换为「极简隐身」后，出站请求改用通用移动浏览器 `User-Agent`，不附带额外应用识别头，避免向 API 服务商暴露 `Echo-Assistant` 客户端名称与版本号。
- **Chatbox 伪装模式完整模拟主流客户端请求头**：
  - 切换为「Chatbox」后，发送 Chatbox 风格 `User-Agent` 以及 `HTTP-Referer: https://chatboxai.app`、`X-Title: Chatbox` 标识头，兼容 OpenAI、Anthropic、OpenRouter 与各类第三方中转网关。
- **前缀缓存会话路由键同步匿名化**：
  - 在「极简隐身」与「Chatbox」模式下，`X-Session-ID`、`prompt_cache_key` 与 `session_id` 由仅留本机的随机盐值与会话 ID 经 SHA-256 派生为确定性匿名 UUIDv4，在完整保留跨轮前缀缓存命中率的同时，不再暴露 `echo-conv-` 前缀与本地会话自增序号。
- **全链路 OkHttp 统一接管与切档清池**：
  - 新增集中式 `ClientIdentityPolicy.kt`，统一覆盖主对话流式、模型列表、滚动摘要、时间线分析、向量检索与联网搜索等全部网络通道；切换模式时自动调用 `evictIdleConnections()` 释放空闲保活连接，避免旧连接残留旧身份。
- **回归测试与关于页同步**：
  - 同步更新「设置 → 关于 → 本次更新 / 功能特性」，在 `NetworkAndKeyStabilityTest.kt`、`PromptCacheOptimizationTest.kt` 与 `ApiChatExperienceUpgradesTest.kt` 补齐三档策略校验、本地 `ServerSocket` 跨通道/双协议抓包与持久化回归测试，共 104 套件 / 1,283 项测试。
- **数据库与备份兼容性**：Room 保持 **v40（25 个实体）**不变，零新增第三方依赖，无 schema 与便携备份格式变更，支持直接无缝覆盖升级。

冻结验收 `20261211-044406-896`：脚本 / Gradle 退出 0，287.557 秒；104 套件 / 1,283 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，4 分 43 秒（284.266 秒）；`Echo-v2.9.21.apk` 46,167,547 字节（较 2.9.20 +4,016 字节），SHA-256 `a2a0430b4eb679edcafe78f495b2ab52c089116fd3e5dc67eb890a129ce0b6b9`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致（Android Debug **非正式生产签名**）；460 条目（+6 项既有 `drawable/echo_wordmark_art` 矢量资源 XML / 0 删除 / 6 项变更，解压 CRC 全通过），186 张位图与 2.9.20 逐字节一致，DEX 8,671,176 字节（+5,232 字节）、唯一字符串 36,221 条（+46 / -15），19 条新增可读中文与 27 条新增 ASCII 均人工逐条核验完毕，隐私扫描新增命中 0。注：GitHub Release 页面自动生成的源码压缩链接无法关闭，本仓库仅手动上传最新版 `Echo-v2.9.21.apk` 附件。

设备验收边界：本次未连接真机，未执行实机安装与交互测试；真机覆盖安装、设置页三选一分段控件观感及三种请求标识模式在真实上游网关的表现待人工复验。
