# 每次任务与上传执行清单

常驻准则由工作区 AGENTS.md 管理。本文件是仓库内执行清单。

## 任务
- 确认 Git 分支、状态、已有改动、版本和数据库版本；不丢弃用户工作。
- 只实现明确要求；交付临时方案、影响面与验证方式。
- 源码冻结后执行 `pwsh -File scripts/verify.ps1`，一次 Gradle 调用完成 compileDebugKotlin、完整 testDebugUnitTest、lintDebug（--no-daemon）及任务计时；再执行 git diff --check，记录退出码。开发中按风险定向验证，通过后仅文档变化不重复全量检查。沿用正常增量/本地缓存，源码在验证中变动则失败，禁止多进程重复验收；不跳过测试或关闭 Lint。细则以 AGENTS.md §2 为准。
- 更新维护记录；若涉及 UI 布局、设计令牌、主题预设或阅读排版/字体改动，同步更新 `UI_THEME_DESIGN_SPEC.md`；未要求构建 APK 不构建。保留本机全部历史安装包。

## 强制隐私核查
- 每次 commit / push / Release 或附件上传前，确保内容不含任何用户个人信息或隐私；疑点未确认禁止上传。
- 检查完整暂存文件、待推送提交与标签、作者/邮箱/说明、文件名、源码/测试/配置/文档、图片文字和元数据、二进制与压缩附件。不能仅检查 diff 或 .gitignore。
- 禁止真实身份/联系方式/住址、账号或设备标识、本机用户名路径、私人接口/反代地址、密钥/凭据、真实聊天/记忆/备份。示例使用合成数据、保留地址或 .test/.invalid 域名。
- 自动扫描结合人工复核；记录范围、结果、退出码、未覆盖项和风险，不重复敏感原文。任何候选内容变化后重新核查。
- 旧对象和平台缓存清除须单独核实，不以新提交冒充彻底清除。

## 发布
- 用户发出“构建 APK”即触发 Agent 自行完成审核同步、验证、版本递增、更新「设置 → 关于 → 本次更新 / 功能特性」（`SettingsScreen.kt` 中 `CurrentVersionUserUpdates` 与 `CurrentFeatureHighlights`）、构建、隐私复核、推送及最新 Release 发布，无需用户手动复制；不是后台自动监听。细则见工作区 AGENTS.md §2.1。
- 默认使用本仓库；旧项目或工作区其他位置的本次更新先确认来源、逐项审核，再同步。不得整目录覆盖或带入旧 .git/提交/标签；目标冲突、用户已有改动或隐私疑点时暂停确认。
- 本机 SDK/签名配置仅安全准备，不提交；核查完整暂存内容、待推送历史/元数据及 APK 解压内容，修改后重查。
- release-notes/ 只保存最新版脱敏说明；仅手动发布最新 APK 附件，不上传源码压缩包或旧包。
- GitHub 自动源码链接不能关闭。APK 校验 SHA256 和签名，标明非正式生产签名及设备验收边界。
- 核验远端分支、标签、Release 与附件；失败如实说明，不能把本地操作说成上传成功。
- 最新发布核验成功后仅在新仓库撤下旧 Release/旧版本标签；不操作旧仓库、不删除本机历史 APK。同步、构建、推送、上传结果分别报告。

## 本次记录

## 2026-12-13 · 发布 Echo 2.9.22（全项目缺陷审计修复、可选隐私备份、移除离线 OCR、重写 README 与面向用户关于页、双仓库自动双推）

- 基线 `main/00f3382`（源码由 2.9.21/256 递增至 2.9.22/257，更新 `app/build.gradle.kts`、重写 `README.md` 与面向用户的「设置 → 关于 → 本次更新 / 功能特性」；Room 由 v40 显式升级至 v41 / 25 个实体，导出 `41.json`；移除 ML Kit OCR / `datastore-preferences` / `security-crypto` 三项依赖，零新增第三方依赖；未改动 OpenAI 模型相关逻辑与 `echoRelease` 签名配置）。
- 冻结验收 `20261213-033630-343`：脚本 / Gradle 退出 0，458.655 秒；105 套件 / 1,304 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 110 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，264.219 秒（4 分 24 秒）；排他复制为本机发布目录 `Echo-v2.9.22.apk`（266 → 267 文件、265 → 266 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.22.apk` 32,726,685 字节（较 2.9.21 `-13,440,862` 字节），SHA-256 `5ba2013589ad56a15b87d7422a71f42046219c6b805ad3f89e9a89717e6d16a5`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；112 条目（+1 / -349 / 变更 11，CRC 全通过），DEX 7,750,440 字节（-920,736 字节）、唯一字符串 30,768 条，157 条新增可读中文人工复核完毕，隐私扫描命中 0。
- 隐私核查：待提交全量 142 文件、文件名、提交作者（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 157 条可读中文字符串核验真实隐私命中 0。
- 发布核验：版本提交 `00b97cb` 与 annotated 标签 `v2.9.22`（对象 `c5ef3fe`）已通过自动双推同步至 `zhuqichen506-lab/Echo-APP` 与 `zhuqichen505-design/chat-Echo` 并核验；双仓库 GitHub Release 均为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（32,726,685 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；旧仓库远端旧 `v2.9.21` Release 及远端旧标签 `v2.9.21` 已撤，本机全部历史标签与全部历史 APK 保留（267 文件 / 266 APK）。
- 未连接真机；真机覆盖安装、v40 → v41 升级及核心新增/修复项实机表现待人工复验。

## 2026-12-11 · 发布 Echo 2.9.21（新增「客户端请求标识」Echo / 极简隐身 / Chatbox 三档切换与前缀缓存会话键匿名化）

- 基线 `main/cb7cce5`（源码由 2.9.20/255 递增至 2.9.21/256，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 保持 v40 / 25 个实体不变，零新增第三方依赖）。
- 冻结验收 `20261211-044406-896`：脚本 / Gradle 退出 0，287.557 秒；104 套件 / 1,283 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（284.266 秒）；排他复制为本机发布目录 `Echo-v2.9.21.apk`（265 → 266 文件、264 → 265 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.21.apk` 46,167,547 字节（较 2.9.20 +4,016 字节），SHA-256 `a2a0430b4eb679edcafe78f495b2ab52c089116fd3e5dc67eb890a129ce0b6b9`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；460 条目（+6 项既有 `drawable/echo_wordmark_art` 矢量资源 XML / 0 删除 / 6 项变更，CRC 全通过），186 张位图与 2.9.20 逐字节一致，DEX 8,671,176 字节（+5,232 字节）、唯一字符串 36,221 条（+46 / -15），19 条新增可读中文与 27 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 19 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 46 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `a8c2d54` 与 annotated 标签 `v2.9.21`（对象 `8a367ff`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,167,547 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.20` Release 及远端旧标签 `v2.9.20` 已撤，本机全部历史标签与全部历史 APK 保留（266 文件 / 265 APK）。
- 未连接真机；真机覆盖安装及三档客户端请求标识实机表现待人工复验。

## 2026-12-11 · 发布 Echo 2.9.20（3 对话标签页与重绘图标、顶栏三键等距去底色、一体化/隐藏独立显示、分支新标签页打开及软键盘收缩光标可见性修复）

- 基线 `main/a91b41f`（源码由 2.9.19/254 递增至 2.9.20/255，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变，零新增第三方依赖）。
- 冻结验收 `20261211-040437-575`：脚本 / Gradle 退出 0，364.846 秒；104 套件 / 1,279 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 43 秒（283.284 秒）；排他复制为本机发布目录 `Echo-v2.9.20.apk`（264 → 265 文件、263 → 264 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.20.apk` 46,163,531 字节（较 2.9.19 +16,384 字节），SHA-256 `0cdfba43c594aa25c2dfb00e283a709c132fee15f9d7fc9ced648fc96aa9202e`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.19 逐字节一致，DEX 8,665,944 字节（+15,588 字节）、唯一字符串 36,190 条（+130 / -92），26 条新增可读中文与 104 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 23 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 130 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `3f0492b` 与 annotated 标签 `v2.9.20`（对象 `f10bc1b`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,163,531 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.19` Release 及远端旧标签 `v2.9.19` 已撤，本机全部历史标签与全部历史 APK 保留（265 文件 / 264 APK）。
- 未连接真机；真机覆盖安装及 7 项实机表现待人工复验。

## 2026-12-08 · 发布 Echo 2.9.19（原地精修提示词与上下文重构、重新编辑同心图标重画、对话设置模型列表修复、全仓覆盖浮层恢复、外观开关调序与右侧范围列表重构）

- 基线 `main/d2dd166`（源码由 2.9.18/253 递增至 2.9.19/254，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变，零新增第三方依赖）。
- 冻结验收 `20261208-022039-500`：脚本 / Gradle 退出 0，569.765 秒；104 套件 / 1,276 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，12 分 41 秒（762.075 秒）；排他复制为本机发布目录 `Echo-v2.9.19.apk`（263 → 264 文件、262 → 263 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.19.apk` 46,147,147 字节，SHA-256 `fee0a54208e5b1f1537eeb659a3b9ea3fde3f4fe140a7ca3a4226a4efbe7414a`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.18 逐字节一致，DEX 8,650,356 字节（+15,116 字节）、唯一字符串 36,152 条（+79 / -60），28 条新增可读中文与 51 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 26 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 79 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `1746a3d` 与 annotated 标签 `v2.9.19`（对象 `c2ab44b`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.18` Release 及远端旧标签 `v2.9.18` 已撤，本机全部历史标签与全部历史 APK 保留（264 文件 / 263 APK）。
- 未连接真机；真机覆盖安装及 6 项实机表现待人工复验。

## 2026-12-07 · 发布 Echo 2.9.18（已发文件最右对齐、右侧记录文件名标注与四范围筛选、输入框微抬、原位展开列表修复与 12 套主题细节精修）

- 基线 `main/c438ba7`（源码由 2.9.17/252 递增至 2.9.18/253，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变，零新增第三方依赖）。
- 冻结验收 `20261207-192544-028`：脚本 / Gradle 退出 0，391.642 秒；104 套件 / 1,272 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 13 秒；排他复制为本机发布目录 `Echo-v2.9.18.apk`（262 → 263 文件、261 → 262 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.18.apk` 46,147,147 字节，SHA-256 `b35f8a35f0174fddd381df8112cc743895f48ede3fa18b42359264e1cda82a59`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 181 张位图与 2.9.17 逐字节一致，DEX 8,635,240 字节（+12,744 字节）、唯一字符串 36,133 条（+102 / -68），36 条新增可读中文与 66 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 36 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 102 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `43a157f` 与 annotated 标签 `v2.9.18`（对象 `02dfeef`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.17` Release 及远端旧标签 `v2.9.17` 已撤，本机全部历史标签与全部历史 APK 保留（263 文件 / 262 APK）。
- 未连接真机；真机覆盖安装及 6 项视觉交互与 12 套主题细节实测待人工复验。

## 2026-12-07 · 发布 Echo 2.9.17（多轮历史附件持续可读、零依赖 Office/全页 PDF 解析、放开长度限制与轻量文件预览）

- 基线 `main/8f2901d`（源码由 2.9.16/251 递增至 2.9.17/252，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 保持 v40 / 25 个实体不变，零新增第三方依赖）。
- 冻结验收 `20261207-042233-406`：脚本 / Gradle 退出 0，594.454 秒；104 套件 / 1,266 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 19 秒（319.056 秒）；排他复制为本机发布目录 `Echo-v2.9.17.apk`（261 → 262 文件、260 → 261 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.17.apk` 46,147,147 字节，SHA-256 `06dbeee51e5e9bb2762257bb4543b63f23df1a035872d7b84b1023036158562c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 6 项变更，CRC 全通过），186 张位图与 2.9.16 逐字节一致，DEX 8,622,496 字节（+94,352 字节）、唯一字符串 36,099 条（+554 / -88），90 条新增可读中文与 464 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 26 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 554 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `61a5606` 与 annotated 标签 `v2.9.17`（对象 `bcb387e`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,147,147 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.16` Release 及远端旧标签 `v2.9.16` 已撤，本机全部历史标签与全部历史 APK 保留（262 文件 / 261 APK）。
- 未连接真机；真机覆盖安装、多轮历史附件追问、Office/PDF 解析与点击预览实测待人工复验。

## 2026-12-06 · 发布 Echo 2.9.16（修复悬浮窗模式下展开下拉列表错位与矮小窗高度自适应）

- 基线 `main/30c0cbd`（源码由 2.9.15/250 递增至 2.9.16/251，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变）；已向用户确认纳入工作区既有的未跟踪文件 `EchoFloatingPopupPosition.kt` 并在此基础上完善。
- 冻结验收 `20261206-032906-518`：脚本 / Gradle 退出 0，331.94 秒；103 套件 / 1,253 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 06 秒（306.225 秒）；排他复制为本机发布目录 `Echo-v2.9.16.apk`（260 → 261 文件、259 → 260 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.16.apk` 46,081,251 字节，SHA-256 `636d97b24598837aa76f46b5895bd857110d220eaff5a271d5fb99ef57459757`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.15 逐字节一致，DEX 8,528,144 字节（+4,124 字节）、唯一字符串 35,633 条（+27 / -12），6 条新增可读中文与 21 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：待提交全量 17 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 27 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `cd49acc` 与 annotated 标签 `v2.9.16`（对象 `bf91da4`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,081,251 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.15` Release 及远端旧标签 `v2.9.15` 已撤，本机全部历史标签与全部历史 APK 保留（261 文件 / 260 APK）。
- 按用户指示本次不操作本机连接设备；真机覆盖安装及自由悬浮窗展开下拉列表实测待人工复验。

## 2026-12-05 · 发布 Echo 2.9.15（同页双对话切换、OpenAI Responses 协议、搜索框下拉与清空模型、一体化展开动画与报错限高滚动）

- 基线 `main/cb8bd7d`（源码由 2.9.14/249 递增至 2.9.15/250，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变）。
- 冻结验收 `20261205-025746-599`：脚本 / Gradle 退出 0，586.679 秒；103 套件 / 1,249 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 56 秒（296.518 秒）；排他复制为本机发布目录 `Echo-v2.9.15.apk`（259 → 260 文件、258 → 259 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.15.apk` 46,081,251 字节，SHA-256 `77f0853a3170270bbd5b7ed50dc4d1adaf9139c54f07477109c93eb6db634c57`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.14 逐字节一致，DEX 8,524,020 字节（+69,760 字节）、唯一字符串 35,618 条（+247 / -120），45 条新增可读中文与 202 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量 36 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 247 条 DEX 字符串核验真实隐私命中 0。
- 发布核验：版本提交 `8b286df` 与 annotated 标签 `v2.9.15`（对象 `291cd35`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,081,251 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.14` Release 及远端旧标签 `v2.9.14` 已撤，本机全部历史标签与全部历史 APK 保留（260 文件 / 259 APK）。
- 未连接真机；真机覆盖安装及 6 项新增交互与协议实测待人工复验。

## 2026-12-04 · 发布 Echo 2.9.14（主题精简与差异化、设置悬浮下拉与 API 管理 8 项体验优化）

- 基线 `main/dc4ba01`（源码由 2.9.13/248 递增至 2.9.14/249，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」与 `UI_THEME_DESIGN_SPEC.md`；Room 保持 v40 / 25 个实体不变）；已将归档的 3 套主题（`screening`、`sonar`、`folio`）保存至 `design/archived-themes/`（不在 Gradle APK 编译源集内）。
- 冻结验收 `20261204-224620-766`：脚本 / Gradle 退出 0，526.262 秒；103 套件 / 1,245 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 45 秒；排他复制为本机发布目录 `Echo-v2.9.14.apk`（258 → 259 文件、257 → 258 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.14.apk` 46,048,479 字节，SHA-256 `7caf23365c15fac4f08c1b9c33df1b377eaa749dd26812445bb2360d1972f1d6`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 181 张位图与 2.9.13 逐字节一致，DEX 8,454,260 字节（-11,936 字节）、唯一字符串 35,491 条（+90 / -102），42 条新增可读中文与 48 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量 37 文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 90 条 DEX 字符串核验真实隐私命中 0、已归档主题活跃符号 0。
- 发布核验：版本提交 `97f64c8` 与 annotated 标签 `v2.9.14`（对象 `425575f`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,048,479 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.13` Release 及远端旧标签 `v2.9.13` 已撤，本机全部历史标签与全部历史 APK 保留（259 文件 / 258 APK）。
- 未连接真机；12 套主题观感、浮层下拉、卡片尺寸/边缘拖拽滚动/右侧快捷列表及草稿保存待人工实机复验。

## 2026-12-04 · 发布 Echo 2.9.13（API 方括号模型名兼容、真实拉取报错诊断与流式滚动/思考展开修复）

- 基线 `main/b3e824e`（源码由 2.9.12/247 递增至 2.9.13/248，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 保持 v40 / 25 个实体不变）；已向用户确认将工作区既有的 4 个流式滚动/思考面板改动文件与本次 API 模型拉取修复一并纳入发布。
- 冻结验收 `20261204-204015-037`：脚本 / Gradle 退出 0，559.047 秒；103 套件 / 1,240 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒；排他复制为本机发布目录 `Echo-v2.9.13.apk`（257 → 258 文件、256 → 257 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.13.apk` 46,048,483 字节，SHA-256 `100f581828c0dd233c0eca9b7545b7c998e66f102faa8474ac44fc363432490b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.12 逐字节一致，DEX 8,466,196 字节（+15,052 字节）、唯一字符串 35,503 条（+119 / -30），46 条新增可读中文与 73 条新增 ASCII 字符串人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 119 条 DEX 字符串核验命中 0。
- 发布核验：版本提交 `9447325` 与 annotated 标签 `v2.9.13`（对象 `a28fe37`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 `v2.9.12` Release 及远端旧标签 `v2.9.12` 已撤，本机全部历史标签与全部历史 APK 保留（258 文件 / 257 APK）。
- 未连接真机；覆盖安装、模型拉取诊断卡片、流式贴底跟随与思考面板展开待人工实机复验。

## 2026-12-02 · 发布 Echo 2.9.12（全量 15 套主题细节深化、消息底栏按键位置交换、图标焕新与长按悬浮提示）

- 基线 `main/f2bbd48`（源码由 2.9.11/246 递增至 2.9.12/247，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 保持 v40 / 25 个实体不变）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核修改。
- 冻结验收 `20261202-031726-018`：脚本 / Gradle 退出 0，343.616 秒；101 套件 / 1,227 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 42 秒；排他复制为本机发布目录 `Echo-v2.9.12.apk`（256 → 257 文件、255 → 256 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.12.apk` 46,048,483 字节，SHA-256 `b638c1200af3149008e6468d900685e189b8df35b8f55071d6df15bf885aa075`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；446 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 181 张位图与 2.9.11 逐字节一致，DEX 8,451,144 字节（+61,916 字节）、唯一字符串 35,413 条（+128 / -59），24 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 128 条 DEX 字符串（24 条中文 + 104 条 ASCII）核验命中 0。
- 发布核验：版本提交 `e3c7e44` 与 annotated 标签 `v2.9.12`（对象 `5b0f5f7`）已推送并核验；GitHub Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,048,483 字节）均与本机一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.10 Release 及远端旧标签 `v2.9.10` / `v2.9.11` 已撤，本机全部历史标签与全部历史 APK 保留（257 文件 / 256 APK）。
- 未连接真机；覆盖安装、15 套主题浅/深双模式观感与消息底栏长按悬浮提示交互待人工实机复验。

## 2026-12-01 · 发布 Echo 2.9.11（悬浮窗输入框水滴光标样式统一与消息文本选区光标错位修复）

- 基线 `main/d011d88`（源码由 2.9.10/245 递增至 2.9.11/246，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新」；Room 保持 v40 / 25 个实体不变）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核修改。
- 冻结验收 `20261201-210159-710`：脚本 / Gradle 退出 0，514.162 秒；101 套件 / 1,222 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 120 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 33 秒；排他复制为本机发布目录 `Echo-v2.9.11.apk`（255 → 256 文件、254 → 255 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.11.apk` 46,015,715 字节，SHA-256 `511a87697a78d79f67eef4402b4ac377b58aadde17179b2a306062c08a91ee6b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.10 一致，DEX 8,389,228 字节（+4,732 字节）、唯一字符串 35,345 条（+42 / -25），7 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。
- 真机验证：已通过 `adb install -r` 覆盖安装至 Android 平板真机并完成自由悬浮窗与全屏完整实测（覆盖模型回复中段/首字、用户消息选字与拖拽、悬浮窗移动实时跟手、输入框中段/首字标准 `25dp` 水滴光标及拖拽、菜单弹窗及全屏回归，`logcat` 零崩溃；测试后已清理全部临时测试会话并停止本地 mock 服务）。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 7 条中文 DEX 字符串逐条核验命中 0。
- 发布核验：版本提交 `907b8ae` 与 annotated 标签 `v2.9.11`（对象 `bc8c40c`）已推送并经 `git ls-remote` 核验；因本机 `gh` 令牌失效，GitHub Release 上传待 `gh auth refresh -h github.com` 重新授权，暂保留远端旧 v2.9.10 Release / 标签，本机全部历史标签与 APK 保留。

## 2026-12-01 · 发布 Echo 2.9.10（开启时间线关闭通道 B 静默写入、捕捉用户明确设定、菜单调整与原地 Diff 精修修复）

- 基线 `main/4278aaf`（源码由 2.9.9/244 递增至 2.9.10/245，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 保持 v40 / 25 个实体不变）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核修改。
- 冻结验收 `20261201-165335-596`：脚本 / Gradle 退出 0，362.41 秒；100 套件 / 1,216 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，341.958 秒（5 分 42 秒）；排他复制为本机发布目录 `Echo-v2.9.10.apk`（254 → 255 文件、253 → 254 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.10.apk` 46,015,715 字节，SHA-256 `9e5d662dbb1dccd2016b8fa2741a3a9a12ddddaa25c343ae0330b3be6193c14e`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.9 一致，DEX 8,384,496 字节（+22,412 字节）、唯一字符串 35,334 条（+102 / -49），50 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 50 条中文 DEX 字符串逐条核验命中 0。
- 发布核验：版本提交 `b883aa2` 与 annotated 标签 `v2.9.10`（对象 `e2f68ad`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（46,015,715 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.9 Release / 标签已撤，本机 `v2.9.9` 标签（`5170dfb`）与全部历史 APK 保留。
- 未连接真机；真机覆盖升级及 4 项修复实机表现待人工验收。

## 2026-11-30 · 发布 Echo 2.9.9（「关于我」单会话开关与全仓细节优化开关化、默认关闭治理）

- 基线 `main/6a1d570`（源码由 2.9.8/243 递增至 2.9.9/244，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 由 v39 / 25 实体显式升级至 v40 / 25 实体，经 `MIGRATION_39_40` 导出 `40.json`）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核修改。
- 冻结验收 `20261130-013929-892`：脚本 / Gradle 退出 0，302.36 秒；100 套件 / 1,210 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 41 秒（341.644 秒）；排他复制为本机发布目录 `Echo-v2.9.9.apk`（253 → 254 文件、252 → 253 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.9.apk` 45,999,327 字节，SHA-256 `4c86e83f4fbe71477c39030ac89a1676ca4d829873de34a8012a24220dd47528`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.8 一致，DEX 8,362,084 字节、唯一字符串 35,275 条（+158 / -85），72 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 72 条中文 DEX 字符串逐条核验命中 0。
- 发布核验：版本提交 `ac99718` 与 annotated 标签 `v2.9.9`（对象 `5170dfb`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.8 Release / 标签已撤，本机 `v2.9.8` 标签（`d5c89f5`）与全部历史 APK 保留。
- 未连接真机；真机 v39→v40 覆盖升级、普通对话单会话「关于我」开关及全仓默认关闭细节优化开关待人工验收。

## 2026-11-29 · 发布 Echo 2.9.8（P0/P1/P2 对话与创作体系升级、双端可控 Diff 改写、创作 UI 重设计与关于页更新）

- 基线 `main/808d54a`（源码由 2.9.7/242 递增至 2.9.8/243，更新 `app/build.gradle.kts` 并同步更新「设置 → 关于 → 本次更新 / 功能特性」；Room 由 v38 / 22 实体显式升级至 v39 / 25 实体，经 `MIGRATION_38_39` 导出 `39.json`）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核工作区修改。
- 冻结验收 `20261129-213732-194`：脚本 / Gradle 退出 0，321.89 秒；100 套件 / 1,204 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 04 秒（364.048 秒）；排他复制为本机发布目录 `Echo-v2.9.8.apk`（252 → 253 文件、251 → 252 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.8.apk` 45,999,327 字节，SHA-256 `34acd591098fa91759a4fe9a2200309fd8d55a69364fd0346dad2bafa520273d`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 7 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.7 一致，DEX 8,329,176 字节、唯一字符串 35,202 条（+3,594 / -2,075），599 条新增可读中文人工逐条核验完毕，隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 599 条中文 DEX 字符串逐条核验命中 0。
- 发布核验：版本提交 `cd34f4b` 与 annotated 标签 `v2.9.8`（对象 `d5c89f5`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,999,327 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.7 Release / 标签已撤，本机 `v2.9.7` 标签（`44cec09`）与全部历史 APK 保留。
- 未连接真机；真机 v38→v39 覆盖升级、创作工作台排版、双端 Diff 改写、`.md`/`.epub` 导出与真实网关缓存统计待人工验收。

## 2026-11-29 · 发布 Echo 2.9.7（长对话记忆/时间线防混淆修复、M3/向量检索正向化、硬编码清理与设定/时间线检索工作台）

- 基线 `main/431f1e2`（源码由 2.9.6/241 递增至 2.9.7/242，仅更新 `app/build.gradle.kts`；Room 保持 v38 / 22 个实体不变）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核工作区修改。
- 冻结验收 `20261129-171738-320`：脚本 / Gradle 退出 0，395.339 秒；99 套件 / 1,185 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，6 分 33 秒；排他复制为本机发布目录 `Echo-v2.9.7.apk`（251 → 252 文件、250 → 251 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.7.apk` 45,786,335 字节，SHA-256 `b7dd344075d187153570e087adee4db380b8bef920478b8d0fa70fe11f3d5313`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 5 项变更，CRC 全通过），`resources.arsc` 与 186 张位图与 2.9.6 一致，DEX 7,816,528 字节、唯一字符串 33,683 条（+401 / -115），隐私扫描新增命中 0。
- 隐私核查：暂存区全量文件（源码/测试/配置/文档）、文件名、作者身份（`Echo Maintenance <echo-maintenance@users.noreply.github.com>`）及 APK 新增 176 条中文 DEX 字符串逐条核验命中 0。
- 发布核验：版本提交 `4c3c672` 与 annotated 标签 `v2.9.7`（对象 `44cec09`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,786,335 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.6 Release / 标签已撤，本机 `v2.9.6` 标签（`91af084`）与全部历史 APK 保留。
- 未连接真机；真机覆盖升级、真实模型/Embedding 网关与长对话设定/时间线全屏工作台手感待人工验收。

## 2026-11-27 · 发布 Echo 2.9.6（M1/M2/M3 长期记忆重构、设定近端防遗忘锚点与分批容错/超额压缩）

- 基线 `main/8183c48`（源码由 2.9.5/240 递增至 2.9.6/241，仅更新 `app/build.gradle.kts`；Room 由 v37 / 20 实体显式升级至 v38 / 22 实体，经 `MIGRATION_37_38` 导出 `38.json`）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核工作区修改。
- 冻结验收 `20261127-012816-661`：脚本 / Gradle 退出 0，510.29 秒；98 套件 / 1,177 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，302.558 秒（5 分 03 秒）；排他复制为本机发布目录 `Echo-v2.9.6.apk`（250 → 251 文件、249 → 250 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.6.apk` 45,720,799 字节，SHA-256 `7f8452d6aa384d9408aa5bd833c7c962ae80816be234ebe6b9aae43b809d4c7c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（0 新增 / 0 删除 / 6 项变更，CRC 全通过），186 张位图与 2.9.5 一致，DEX 7,701,416 字节、唯一字符串 33,397 条（+610 / -119），隐私扫描新增命中 0。
- 发布核验：版本提交 `5adc5d3` 与 annotated 标签 `v2.9.6`（对象 `91af084`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,720,799 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.5 Release / 标签已撤，本机 `v2.9.5` 标签（`84bb523`）与全部历史 APK 保留。
- 未连接真机；v37→v38 真机覆盖升级、真实 Embedding 网关建索与检索、设定近端防遗忘效果及敏感/超额分段压缩体验待人工验收。

## 2026-11-26 · 发布 Echo 2.9.5（提示词前缀缓存改造、4 项隔离/配置修复及 10 项交互与视觉优化）

- 基线 `main/76dd7e7`（源码由 2.9.4/239 递增至 2.9.5/240，仅更新 `app/build.gradle.kts`；Room v37 / 20 个实体不变）；确认本次更新仅源自当前仓库 `app/chat-Echo` 已审核工作区修改（含既有 10 项交互与视觉优化及本轮提示词前缀缓存改造与 4 项修复）。
- 冻结验收 `20261126-225459-447`：脚本 / Gradle 退出 0，582.7 秒；97 套件 / 1,161 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，472.517 秒（7 分 52 秒）；排他复制为本机发布目录 `Echo-v2.9.5.apk`（249 → 250 文件、248 → 249 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.5.apk` 45,655,059 字节，SHA-256 `a5aacfeeaedd6ab064b8baf7eae0ed6431496545efa4cd8f11e3ffba27609dc2`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；454 条目（+4 个内置开源字体文件，0 删除，6 项变更，CRC 全通过），186 张位图与 2.9.4 一致，DEX 7,530,324 字节、唯一字符串 32,906 条（+210 / -84），隐私扫描新增命中 0；4 款新增字体经 OpenType `name` 表核验为 3 款 SIL OFL 1.1 + 1 款 IPA 开源字体；已同步脱敏文档内本机 Gradle 缓存路径。
- 发布核验：版本提交 `39d6869` 与 annotated 标签 `v2.9.5`（对象 `84bb523`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小（45,655,059 字节）一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.4 Release / 标签已撤，本机 `v2.9.4` 标签（`a6e5ffa`）与全部历史 APK 保留。
- 未连接真机；真实上游网关缓存命中率、5 款中文字体渲染、纯色背景观感及交互手势待人工验收。

## 2026-11-26 · 提示词前缀缓存改造与 4 项关联隔离/配置修复（未发版）

- 基线 `main/76dd7e7`（源码版本 2.9.4/239，Room v37 / 20 个实体，保留工作区既有的 10 项交互与视觉优化未提交改动）；未递增版本、未构建 APK、未提交或推送。
- 改动：
  1. 新增 `PromptCacheHelper` 与协议字段（`AnthropicCacheControl`、`AnthropicRequest.system: Any?`、`AnthropicContent.cache_control`、`ChatCompletionRequest.prompt_cache_key / cache_control / session_id`、`PreparedDirectionContext.dynamicTurnContext`）：Anthropic Messages API 落地三断点滑动缓存（静态 `system` BP1 + 历史锚点 BP2 + 当前稳定用户消息 BP3，方向规划期启用 BP4 覆盖 `<turn_context>`），默认 5 分钟 TTL 并支持扩展 1 小时 TTL（附带 `anthropic-beta: extended-cache-ttl-2025-04-11`）；OpenAI/OpenRouter 按 Host/Vendor 安全白名单附带 `prompt_cache_key`、`session_id`、OpenRouter Claude `cache_control` 及 `X-Session-ID` 粘性路由头。
  2. 重构三区前缀稳定性架构（`AiRepository`、`TimelineMemoryHelper`、`ContextCompressionPlanner`）：取消 `<session_memory>` 每轮按用户输入关键词重排，改为按 `createdAt, id` 稳定排序；`<session_timeline>` 改为确定性时序窗口入静态前缀 Zone 1、超预算早期节点按需在 Zone 3 召回；关键词动态世界书（`isConstant == false`）、跨会话长期记忆与单轮 `replyDirection` / 规划指令统一后置至当前用户消息末尾 Zone 3，确保常规多轮与“方向规划→正式回复”两步调用共享字节级一致前缀；普通发送发生预算溢出时按 80% 阶梯滞后目标腾出追加跑道，同时新增内存级 `PromptCacheSnapshot` 命中/未命中归因诊断。
  3. `PersonalizationManager` / `SettingsRetryControls` 新增提示词前缀缓存总开关（默认开启）与 Claude 5 分钟 / 1 小时 TTL 切换项。
  4. 同步修复 4 项关联缺陷：`RoleplayViewModel` 新建角色扮演/故事会话写入 `tags = "roleplay" / "story"` 恢复隔离判定；`RoleplayRepository.assembleRoleplayContext` 新增 `includeSessionMemories` 开关并在 `ChatViewModel` 主链路传 `false` 消除会话记忆重复注入；`AiRepository.enrichUserMessageWithWebSearch` 透传 `isRoleplay` 防止设备工具误触发污染剧情与缓存；`SettingsApiConfigDialog` 编辑既有配置时完整保留采样/思考/联网/停止词等未编辑参数。
  5. 新增 `PromptCacheOptimizationTest`（10 项测试），同步适配 `ChatRetryRepositoryTest`、`MemoryExtractionRepositoryTest`、`InputInjectionRepositoryTest` 的新三区与块数组协议文本解析（未删减或放宽断言）。
- 冻结验收 `20261126-224501-323`：脚本 / Gradle 退出 0，307.659 秒；97 套件 / 1,161 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 119 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机；真实上游网关（Anthropic 官方/中转、OpenAI、OpenRouter、DeepSeek）的实时 `cached_tokens` / `cache_read_input_tokens` 命中率、设置页缓存开关与 TTL 切换交互待真机人工验收。

## 2026-11-26 · 10 项交互与视觉优化（未发版）

- 基线 `main/76dd7e7`（源码版本 2.9.4/239，Room v37 / 20 个实体，本地领先远端 1 个既有发布记录提交）；未递增版本、未构建 APK、未提交或推送。
- 改动：① 对话页右侧搜索索引提问与回复（含 `thinkingContent`），支持多词匹配、上下文预览与角色徽章直跳；② 修复 `ExpandedAnchorPanel` 滚动条 `fillMaxHeight()` 与 `360dp` 截断导致的列表下方空白，改为 `weight(1f, fill = false)` + `matchParentSize()` 滚动条叠层与紧贴底部页脚；③ API 编辑页「从 Key 读取模型」移至「默认模型」上方并支持折叠；④ 新增 `EchoAnchoredDropdownPopup` 将 API 配置页「新对话默认 API」改为不挤压下方内容的独立悬浮下拉列表；⑤ 「添加API配置」移至 API 配置页顶部；⑥ 移除 `ApiConfigCard` 设默认星星图标；⑦ 首页新增 `BackHandler`（多选/搜索态返回优先退出而非直接退出应用）；⑧ 创作正文字体默认改为 `EchoStoryFont.SYSTEM`（默认字体），引入 4 款 SIL OFL 1.1 中文字体资源连同既有思源宋体覆盖全部 7 款非系统字体并开启 `FontSynthesis.All`；⑨ 新增 `StoryReadingPreviewCard` 实时缩微阅读预览；⑩ 调校 14 款内置纯色背景使 6 款浅色与 6 款深色彩色均清晰可辨且保持高可读对比度；同步更新 `UI_THEME_DESIGN_SPEC.md` 与 `UPDATE_LOG.md`，新增 4 项回归测试（总计 1,151 项）。
- 冻结验收 `20261126-210047-387`：脚本 / Gradle 退出 0，617.835 秒；96 套件 / 1,151 项测试全部 EXECUTED，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机；5 款中文字体渲染质感、纯色背景真机观感、浮层下拉交互、提问列表无空白与首页返回手势待人工验收。

## 2026-11-26 · 发布 Echo 2.9.4（创作阅读页与字体扩展、UI/主题规范建档、API 配置界面及拖拽动画优化）

- 基线 `main/e60e516`（源码由 2.9.3/238 递增至 2.9.4/239，仅更新 `app/build.gradle.kts`；Room v37 / 20 个实体不变）；确认本次更新仅源自当前仓库已审核工作区修改。
- 改动：扩展 6 种创作阅读页排版与 8 种创作正文字体及设置预览；新建并登记 `UI_THEME_DESIGN_SPEC.md`；移除 API 卡片 `apiType` 字样，顶部默认 API 改为默认收起列表（选未启用项弹窗确认「设为默认并启用」）；优化 API 编辑页四分区逻辑排版与顶部快跳栏（连接/密钥/模型/其他，头像与多 Key 轮询归入「其他」，Key 标签去 `(停用)`、箭头改为左右横排）；修复 `SmoothReorderState` 仅单卡抬升、不等高公式、松手补偿与手柄跟手缩放；补全 8 项回归测试（总计 1,147 项）。
- 冻结验收 `20261126-164421-224`：脚本 / Gradle 退出 0，1981.789 秒；96 套件 / 1,147 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，1989.602 秒；排他复制为本机发布目录 `Echo-v2.9.4.apk`（248 → 249 文件、247 → 248 APK，全部历史包保留）。
- APK 审计：`Echo-v2.9.4.apk` 25,705,611 字节，SHA-256 `1ffa00342690f95e49b726d5883c75b5e8a0ee1b2a49c98ef81ee760c81657a8`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目且条目名集合、`resources.arsc` 与 181 张位图均与 2.9.3 一致，DEX 唯一字符串 32,780 条（+150 / -68），隐私扫描新增命中 0。
- 发布核验：提交 `6a3d061` 与 annotated 标签 `v2.9.4`（对象 `a6e5ffa`）已推送并核验；Release 为 Latest，唯一附件平台 digest、独立下载 SHA-256 与大小一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.3 Release / 标签已撤，本机 `v2.9.3` 标签（`da3cde1`）与全部历史 APK 保留。未连接真机，阅读排版/字体效果、API 配置页交互与 Key 拖拽动画手感待人工验收。

## 2026-11-26 · 创作阅读页与字体扩展、UI/主题规范建档、API 配置界面及拖拽动画优化（未发版）

- 基线 `main/e60e516`（源码版本 2.9.3/238，Room v37 / 20 个实体）；未递增版本、未构建 APK、未提交或推送。
- 改动：扩展 6 种创作阅读页排版与 8 种创作正文字体及设置预览；新建并登记 `UI_THEME_DESIGN_SPEC.md`；移除 API 卡片 `apiType` 字样，顶部默认 API 改为默认收起列表（未启用二次确认）；优化 API 编辑页四分区逻辑排版与顶部快跳栏（连接/密钥/模型/其他，头像与多 Key 轮询归入「其他」，Key 标签去 `(停用)`、箭头改为左右排布）；修复 `SmoothReorderState` 仅单卡抬升、不等高公式、松手补偿与手柄跟手缩放；补全 8 项回归测试（总计 1,147 项）。
- 冻结验收 `20261126-162201-052`：脚本 / Gradle 退出 0，621.988 秒；96 套件 / 1,147 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机；阅读排版/字体效果、API 配置页交互与 Key 拖拽动画手感待人工验收。

## 2026-11-25 · 发布 Echo 2.9.3（全量 15 套主题细节工艺升级与全局 UI 形态一致性）

- 基线 `main/3f22262`（本机领先远端 1 个既有发布记录提交）；实际更新源自 `app/chat-Echo`，工作区根目录已清理的 5 个早期冗余文件随本次清理；版本递增为 2.9.3/238（仅更新 `app/build.gradle.kts`）；Room v37 / 20 个实体不变。
- 改动：完成全部 15 套主题非换色风格升级、银盐浅色放映室改造、全局分档自适应形状/粗描边/硬投影一致性（含随输入框外框联动的右上角拖动手柄，零改动输入逻辑）及外观列表形态微缩预览；同步补全 `UiPolishRegressionTest` 与 `RetryPreferencesTest` 回归校验。
- 冻结验收 `20261125-163209-030`：脚本 / Gradle 退出 0，639.65 秒；96 套件 / 1,139 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，270.427 秒（4 分 30 秒）；排他复制为本机发布目录 `Echo-v2.9.3.apk`（247 → 248 文件、246 → 247 APK，历史包全部保留）。
- APK 审计：`Echo-v2.9.3.apk` 25,689,227 字节，SHA-256 `6f8ca93b3229259d06ab9918d6ee4a1b7e88a3d2a01b79735e197b61bb248e3c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目且条目名集合、`resources.arsc` 与 186 张位图均与 2.9.2 一致，DEX 字符串 32,698 条（+189 / -51），隐私扫描新增命中 0。
- 发布核验：提交 `f954ff5` 与 annotated 标签 `v2.9.3`（对象 `da3cde1`）已推送并核验；Release 为 Latest，平台 digest、独立下载 SHA-256 与大小一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.2 Release / 标签已撤，本机 `v2.9.2` 标签已按 `47b081d` 重建且全部历史 APK 保留。未连接真机，全 15 套主题视觉与组件一致性待人工验收。

## 2026-11-24 · 晴空 / 索引主题细节优化（未发版）

- 基线 `main/3f22262`（本机领先远端 1 个既有发布记录提交）；工作区原有未跟踪截图、`Plan/` 与 `.playwright-cli/` 等材料未改动、未混入。本次更新来源仅为 `app/chat-Echo`；版本保持 2.9.2/237，Room v37 / 20 个实体不变。
- 改动：晴空新增 `SkyMist` / `SkyCurrents` / `SkyHorizon`、宽圆角、独立气泡和舒展无衬线排版；索引新增 `IndexStock` / `IndexCatalogue` / `IndexTab`、卡片圆角与描边、独立气泡、衬线标题 / 等宽标签和紧凑正文；外观说明同步更新。
- 定向验证：`UiPolishRegressionTest` + `RetryPreferencesTest` 首轮 90 项中 1 项发现晴空纹理色阶不足；仅增强生产纹理后复跑 90 项通过，未删除或放宽断言。
- 冻结验收 `20261124-215442-195`：脚本 / Gradle 退出 0，522.44 秒；96 套件 / 1,135 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未递增版本、未构建 APK、未提交、未推送、未操作 Release；未连接真机，两套主题浅深视觉与长文 / 大字号布局待人工验收。

## 2026-11-24 · 发布 Echo 2.9.2（时间线 / 设定独立勾选 + 晨刊 / 放映室两套新主题）

- 基线 `main/6a34ba2`（已发布 2.9.1/236）；工作区存在 14 个未提交时间线 / 记忆提取改动与未跟踪截图，已向用户确认“安装包应包含时间线 / 记忆提取的最新改动”，本次一并验收、提交与发布；未跟踪截图、Plan 等调试材料未纳入提交。版本递增为 2.9.2/237（仅更新 `app/build.gradle.kts`）；Room v37 / 20 个实体不变。
- 改动：
  1. 时间线原依据变更二次确认与强行应用，设定严格校验隔离；单轮审阅与全量 / 断点工作台支持推进时空、时间线事件、提取设定独立勾选、局部全选 / 全不选与动态禁用，旧草稿默认选中兼容。
  2. 新增「晨刊」「放映室」两套主题：新闻纸 / 胶片两种材质、印刷对准 / 胶片扫描两种页面纹样、裁切角标 / 齿孔场记两种边框工艺、独立配色、排版、圆角与用户气泡形状；外观预设共 15 套。
  3. 新增 `UiPolishRegressionTest.editionAndScreeningThemesCarryEditorialAndCinemaDetails`，并在预设持久化测试中加入两项新主题。
- 冻结验收 `20261124-011632-331`：脚本 / Gradle 退出 0，394.532 秒；96 套件 / 1,134 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，4 分 34 秒（274 秒）；排他复制为本机发布目录 `Echo-v2.9.2.apk`（246 → 247 文件、245 → 246 APK，历史包全部保留）。
- APK 审计：`Echo-v2.9.2.apk` 25,672,843 字节，SHA-256 `dabfd21816956c6c13a17cdfdbaaebd05d2904b9cc450635a7abdd136e6590dd`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目、条目名集合、资源表与 186 张位图均与 2.9.1 一致，解压校验通过；DEX 7,413,312 字节，字符串 32,566 条（+82 / -22），新增可读中文均为本版主题、时间线与设定勾选提示，隐私扫描新增命中 0。
- 发布核验：提交 `47b081d` 与 annotated 标签 `v2.9.2`（对象 `85e40a5`）已推送并核验；Release 为 Latest，平台 digest、独立下载 SHA-256 与大小一致，正文与 `release-notes/latest.md` 同步；远端旧 v2.9.1 Release / 标签已撤，本机 v2.9.1 标签已按 `8869488` 重新创建、全部历史 APK 保留。
- 未连接真机；两套主题在真机浅深模式下的视觉，以及时间线二次确认与勾选交互待人工验收。

## 2026-11-22 · 发布 Echo 2.9.1（120s 慢响应修复、审阅排版与顶部应用提示及三套新主题）

- 基线 `main/b531e30`；确认本次更新来源仅为 `app/chat-Echo`，工作区原有未跟踪截图/目录未改动未混入；版本按用户要求更新为 2.9.1/236（仅更新 `app/build.gradle.kts`）；Room v37 / 20 个实体不变。
- 冻结验收 `20261122-223752-258`：脚本 / Gradle 退出 0，774.462 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 22 秒（323.076 秒）；排他复制为本机发布目录 `Echo-v2.9.1.apk`（245 → 246 文件、244 → 245 APK，历史包全部保留）。
- APK 审计：`Echo-v2.9.1.apk` 25,656,459 字节，SHA-256 `be4c300dcd1839ddeae2a90a37bd162d45a67b675b741344fc42043585dc566b`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.49 一致，仅 5 项变化，资源表与 186 张位图不变，DEX 字符串 32,500 条（+74 / -25），隐私扫描新增命中 0。
- 发布核验：提交 `8869488` 与 annotated 标签 `v2.9.1`（对象 `c2d5f63`）已推送并核验；Release 为 Latest，平台 digest、独立下载 SHA-256 与大小一致，正文与 `release-notes/latest.md` 一致；远端旧 v2.8.49 Release / 标签已撤，本机 `v2.8.49` 标签与全部历史 APK 保留。
- 隐私核查：暂存区全量与新增行扫描本机路径 / 用户名 / 手机号 / 私网地址 / 设备标识 / 密钥命中 0；提交作者为仓库既有脱敏身份。
- 未连接真机；120s+ 长等待、审阅卡片内部排版、顶部横幅与三套新主题视觉待人工验收。

## 2026-11-22 · 120s 慢响应误显重试修复、审阅面板内部排版与顶部应用提示及三套新主题（未发版）

- 基线 `main/16e0cbc`（源码版本 2.8.49/235，Room v37 / 20 个实体）；工作区原有未跟踪截图/目录未改动未混入；本轮未递增版本、未构建 APK。
- 改动：
  1. `GenerationUiState` / `ChatMessageComponents` / `ChatViewModel`：慢响应提示保持 `Connecting` 态且不重置等待计时器，首字/思考到达或真实状态更新时自动取消 `slowTimeoutJob`，彻底消除 120s–300s 间误显“连接重试中”。
  2. `ChatPendingReviewPanels` / `ChatContextComponents`：保持待确认面板外框位置、440dp 上限与按钮栏不变，重构内部推进时空条、时间线事件卡片（操作/时间/分类胶囊 + 原记录对照）、提取设定分节计数与单卡聚合元数据；`ChatScreenModels` / `ChatViewModel` / `ChatScreen` / `TimelineReconcileDialog` / `EditableSettingProposalDialog` 将所有设定/时间线应用成功与失败提示统一迁至页面上方横幅（含未关闭弹窗内的顶部失败条）。
  3. `PersonalizationManager` / `EchoThemeStyle` / `EchoPaperTexture` / `Theme` / `Type` / `MarkdownText` / `EchoGlassCard` / `EchoHaze` / `ChatMessageComponents` / `SettingsAppearanceTab`：新增「青瓷」「蓝图」「漆匣」三套细节工艺主题（各自独立底纹、边框装饰、圆角、气泡边饰、排版韵律与浅深双模式高对比配色）。
- 涉及 19 个源码文件与 3 个领域测试套件（`ChatEnhancementsTest.kt`、`RetryPreferencesTest.kt`、`UiPolishRegressionTest.kt`）。
- 冻结验收 `20261122-221737-118`：脚本 / Gradle 退出 0，598.201 秒；96 套件 / 1,126 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 116 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机；长等待状态切换、审阅卡片内部排版、顶部横幅及三套新主题视觉待真机人工验收。

## 2026-11-21 · 发布 Echo 2.8.49（时间线/设定提取自动重试与重新提取按键 + API 拖拽跳变修复）

- 基线 `main/ea4e71d`（含 `c057257` API 拖拽跳变修复与 `ea4e71d` 时间线/设定提取自动重试及重新提取按键）；确认实际更新源仅为 `app/chat-Echo`，工作区原有未跟踪截图/目录未改动未混入；版本顺延为 2.8.49/235（仅更新 `app/build.gradle.kts`）；Room v37 / 20 个实体不变。
- 冻结验收 `20261121-181145-031`：脚本 / Gradle 退出 0，754.762 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建 `assembleRelease --no-daemon` 退出 0，5 分 24 秒（324.811 秒）；排他复制为本机发布目录 `Echo-v2.8.49.apk`（244 → 245 文件、243 → 244 APK，历史包全部保留）。
- APK 审计：`Echo-v2.8.49.apk` 25,640,079 字节，SHA-256 `a4fac731f28ba50bdc859febe6f94aa2bb4f10d40931f642ca9621de501bbd53`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.48 一致，仅 5 项变化，资源表与 186 张位图不变，DEX 字符串 32,451 条（+191 / -71），隐私扫描新增命中 0。
- 发布核验：提交 `0541453` 与 annotated 标签 `v2.8.49`（对象 `4808685`）已推送并核验；Release 为 Latest，平台 digest、独立下载 SHA-256 与大小一致，正文与 `release-notes/latest.md` 一致；远端旧 v2.8.48 Release / 标签已撤，本机 `v2.8.48` 标签与全部历史 APK 保留。
- 隐私核查：暂存区全量与新增行扫描本机路径 / 用户名 / 手机号 / 私网地址 / 设备标识 / 密钥命中 0；提交作者为仓库既有脱敏身份。
- 未连接真机；时间线/设定提取重试、三处弹窗重新提取图标交互与四处拖拽手柄待人工验收。

## 2026-11-21 · 时间线与设定总结自动重试及弹窗重新提取按键（未发版）

- 基线 `main/c057257`（源码版本 2.8.48/234，Room v37 / 20 个实体）；工作区原有未跟踪截图/目录未改动未混入；本轮未递增版本、未构建 APK。
- 改动：
  1. `TimelineMemoryHelper` 新增 `parseIncrementalTimelineResponse` / `parseVerifiedModelOutputDetailed`，严格区分合法无新内容（不重试）与格式/结构/拒绝异常（触发重试），修复 `JsonNull` 误报格式错误。
  2. `AiRepository`（增量提取、事件精简、分段/全量梳理）与 `RoleplaySmartAnalyzer`（故事设定融入分析）统一接入最多 3 次尝试（1 次首试 + 2 次带具体纠错指引自动重试），排除取消与硬性客户端错误、避免叠加 `RetryPolicy`。
  3. `ChatGenerationManager` / `ChatViewModel` 保留源上下文并提供原子防连点重新读取；`ChatPendingReviewPanels`（含全屏）、`TimelineReconcileDialog`、`EditableSettingProposalDialog` 在成功与多次重试仍失败时统一提供重新提取图标按键。
- 涉及 `TimelineMemoryHelper.kt`、`AiRepository.kt`、`ChatGenerationManager.kt`、`RoleplaySmartAnalyzer.kt`、`ChatViewModel.kt`、`ChatPendingReviewPanels.kt`、`TimelineReconcileDialog.kt`、`EditableSettingProposalDialog.kt`、`ChatStoryDialogs.kt`、`ChatScreen.kt` 及 4 个回归测试套件。
- 冻结验收 `20261121-173142-663`：脚本 / Gradle 退出 0，677.641 秒；96 套件 / 1,123 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机，真实模型提取重试与三处弹窗重新提取交互待人工验收。

## 2026-11-21 · API 配置拖拽中选中项跳变修复（未发版）

- 基线 `main/dc6e5d0`（已发布 2.8.48/234）；本轮未递增版本、未构建 APK。
- 根因：2.8.48 仍在拖拽中实时交换列表，交换会改变条目布局槽位与手柄原点，局部坐标累计位移在重排后跳变；补偿漏算列表间距；拖拽状态仍以 index 为主。
- 修复：拖拽期间仅视觉位移，松手才 move 一次；全程按稳定 key 识别；目标判定计入条目中心与列表间距；新增拖拽代次与 Job 清理；API 配置页拖拽期间忽略数据库回流。
- 涉及 `SmoothReorderState.kt`、`SettingsScreen.kt`、`SettingsApiConfigDialog.kt`、`ChatMessageComponents.kt`、`SmoothReorderTest.kt`、`UiPolishRegressionTest.kt`。
- 冻结验收 `20261121-053516-619`：脚本 / Gradle 退出 0，712.674 秒；96 套件 / 1,113 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。
- 未连接真机，四处拖拽手柄待人工验收。

## 2026-11-20 · 拖拽排序错选与可自定义连接超时（2.8.48 已发布）

- 基线 `main/261604b`（已发布 2.8.47/233）；版本顺延为 2.8.48/234；Room v37 / 20 个实体不变。
- 拖拽错选：`reorderDragHandle` 的手势协程只以 state 为键启动，重排后的重组不会重启它，按下时仍读首次组合的 `index`。改为 `rememberUpdatedState` 读取最新参数，并按条目稳定 key 在最新 keys 中反查下标；越界不启动。新增 `resolveReorderStartIndex` 与回归测试。
- 连接超时：`PersonalizationManager` 新增 30–600 秒可配置项（默认 120），设置页“模型失败与重试”提供输入框即时保存；`AiRepository` 每次请求读取该值创建首个内容等待上限，`RetrofitClient.streamClientWithReadTimeout` 同步流式请求的响应头读取超时（共享连接池与拦截器）。
- 冻结验收 `20261120-181514-535`：脚本 / Gradle 退出 0，519.415 秒；96 套件 / 1,110 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 115 Warning；输入哈希一致；`git diff --check` 退出 0。
- Release 构建退出 0，5 分 15 秒；`Echo-v2.8.48.apk` 25,623,695 字节，SHA-256 `c232e1b456facc3878ce8b8925ed479acc50a48f75cecf415ce8aa8f254fbfc1`；v2 签名通过，证书与上版一致（Android Debug 非正式生产签名）；450 条目 CRC 全部通过，条目名集合与 2.8.47 一致，5 项变化，资源表与 186 张位图不变，隐私扫描无真实密钥命中。已复制到发布目录，历史包保留。
- 发布核验：提交 `29cdff2` 与标签 `v2.8.48` 已推送；Release 为 Latest，平台 digest、独立下载 SHA256 与大小一致；远端旧 v2.8.47 Release / 标签已撤，本机 v2.8.47 标签按原对象恢复，历史 APK 保留。
- 隐私核查：新增行扫描本机路径 / 用户名 / 手机号 / 密钥命中 0；提交作者为仓库既有脱敏身份。
- 未连接真机；拖拽排序与超时设置待人工验收。

## 2026-11-19 · 输入法与光标联合修复（2.8.47 已发布）

- 保留任务开始前已有的版本配置、输入法控制、测试及未跟踪文件；已构建并安装 2.8.43/229 候选 APK，未发布。
- `EchoNativeTextField` 保持 `BasicTextField2` 装饰器层级稳定，降低全屏/悬浮窗重组造成光标动画节点失效的风险；点击手势只做旁路观察，不消费原生编辑事件。
- `ImeAwareKeyboardController` 将同一次点击的 `show()` 合并为一个决策：实时 RootWindowInsets 优先；键盘可见时不请求显示，已聚焦且键盘收起时只向 IMM 恢复一次，首次聚焦仍由 Compose 建立输入会话；拖动、长按、取消不触发恢复。
- 新增光标、选区、焦点、窗口模式和实时 Insets 回归测试；Robolectric 测试明确推进 Compose 双击检测的两段真实延迟，避免虚拟时钟误将单击识别为双击。
- 候选自动验证：`scripts/verify.ps1` 退出 0；95 套件 / 1106 项测试全部通过，失败、错误、跳过均为 0；Lint 0 Error；`git diff --check` 退出 0。Release 构建退出 0。
- 真机边界：全屏普通键盘布局的截图分别可见竖线光标和蓝色水滴手柄；用户反馈普通及分离键盘布局均仍有闪烁，候选未通过验收。离散键盘显示状态不能证明点击过程中没有瞬时闪烁，需继续定位与验证。
- 后续录屏对照：自动鼠标与触摸单击未捕获键盘空白；长按选词时键盘区域可短暂空白并原位恢复。2.8.44/230 仅作关闭选词工具栏的诊断包，曾安装但未发布；其长按选词仍复现空白，说明工具栏不是必要条件，尚不能断言手柄窗口是根因。源码临时关闭逻辑已撤回；录屏和备份仅留本机。
- 设备恢复：使用已发布 2.8.42 的源码，仅将版本提升至 2.8.45/231，以恢复诊断包临时关闭的选词工具栏；该包不含本轮候选修复。Release 构建退出 0，签名校验通过且证书与既有版本一致（Android Debug 非正式生产签名）；新备份校验完成后覆盖安装返回 Success，启动冒烟通过。此前反馈的键盘闪烁仍未解决；恢复包未作为修复版本验收或发布。
- 依赖试验：直接升级 Compose UI 1.7.8 连带升级 foundation，旧输入框 API 编译失败；临时强制混合 UI 1.7.8 与旧 foundation 后三项输入框定向测试失败（Gradle 退出 1）。强制混用已撤销，并迁移到匹配的组件版本；不能将 2.8.43 的验收结果套用到新候选。

- 2.8.46/232 Compose 1.7.8 对照包曾安装：新备份及校验、覆盖安装和启动冒烟均通过；`scripts/verify.ps1` 退出 0，570.946 秒，96 套件 / 1108 项测试，失败、错误、跳过均为 0。APK 25,623,695 字节，SHA-256 `10ec49ce8dbbab937a38d30773c22f00159d97df03c0d9cb44146a64c5282d20`。普通布局自动首弹及收起后恢复通过；截图可见竖线、光标水滴与选词手柄，选词录屏未观察到基线大面积空白。用户随后确认普通和分离键盘布局下输入并点击文字未发现闪烁，竖线光标和蓝色水滴手柄均可见；应用悬浮窗模式也已检查且表现正常。悬浮键盘显示时 Insets 可能为 false，现有逻辑仍可能再次请求 show，不能保证其他输入法表现。该包未作为完成修复的版本发布。


- 2.8.47/233 已发布：本次修复处理输入法已弹出时点击输入框出现闪烁，以及全屏竖线光标和水滴手柄消失的问题。输入框保持稳定的装饰器结构，使用匹配的 Compose 1.7.8 文本输入组件，并协调点击期间的键盘显示请求；键盘报告不可见时保留恢复路径。录屏对照发现选词时键盘内容曾短暂空白，但尚不足以确定具体根因。 部分悬浮键盘场景下窗口报告的输入法可见性可能与实际不一致，因而当前逻辑仍可能再次请求显示；不能据此保证其他设备或输入法均无重复请求或闪烁。 上述用户反馈针对 2.8.46。2.8.47 正式冻结验收退出 0，耗时 473.563 秒；96 套件 / 1,108 项测试全部执行，失败 / 错误 / 跳过均为 0，Lint 0 Error / 114 Warning。Release 构建退出 0，耗时 4 分 58 秒；备份并校验后覆盖安装成功、启动通过，新对话自动首次弹出和收起后恢复通过；用户对 2.8.47 实际输入并多次点击后确认未发现闪烁，竖线光标和蓝色手柄均可见。 `Echo-v2.8.47.apk` 为 25,623,695 字节，SHA-256 `66fa9854ada33ea45de74d24b0830e0a2ef92c6456c63c9ca68877cebc48f907`；签名与上版一致，Android Debug 非正式生产签名。APK 450 条目 CRC 全部通过；与 2.8.46 相比仅清单、baseline profile 和 DEX 变化，资源表及 186 张图片一致。

发布核验：版本提交 `c60edb14e3caea4af8a9bf513ccae9835ab8e5ab` 与 annotated 标签 `v2.8.47`（对象 `d1000300be66402d725b595ba208d56e9c8e814a`）已推送并核验；Release 为 Latest，唯一 APK 附件的平台摘要与独立下载摘要一致。远端旧 2.8.42 Release 和标签已撤，本机旧标签已按原对象恢复。

## 2026-11-19 · 2.8.42 修复“键盘已弹出时点击输入框导致闪烁”（已发布）

- 基线 `origin/main/8107a6a`（已发布 2.8.41/227）；版本顺延为 2.8.42/228。
- 现象：2.8.41 之后，键盘已弹出时点击输入框会让输入法收起再弹、页面跳动；要求保留“键盘收起后点击可重新弹出”。
- 根因：2.8.41 用窗口 Insets 的 `isVisible(Type.ime())` 判断键盘状态，命中“已聚焦 + 不可见”就 `clearFocus` 再 `requestFocus` 重建输入会话。真机确认悬浮键盘（分离键盘）与悬浮窗下应用窗口收不到输入法 Insets（悬浮键盘弹出时窗口与输入框位置不变），该判断恒为“已收起”，于是每次点击都清焦点，已弹出的键盘被收起又弹回。
- 方案：恢复键盘改为无害的幂等动作——只调用 `InputMethodManager.showSoftInput(view, 0)`，绝不清焦点；下一帧仍判定不可见才补一次（键盘已弹出时无副作用）。真机确认返回键收起后 `showSoftInput` 可恢复（`mInputShown` false → true），因此不再需要清焦重建。`shouldRevealImeOnTap` 保留为前置判断，避免每次点击都打扰输入法。
- 文件：`ui/components/EchoNativeTextField.kt` 与版本配置；不改 Room v37 / 20 个实体、请求协议、消息或备份格式。
- 验证：冻结验收 `20261119-111042-293` 脚本 / Gradle 退出 0，669.37 秒；94 套件 / 1,102 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 112 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease` 退出 0，5 分 12 秒；`Echo-v2.8.42.apk` 25,521,941 字节，SHA256 `3aef7a714b123887796b787bf6b6608192ba157a5cf8dee20c9ad7ee8442eff9`；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；446 条目且条目名集合与 2.8.41 一致，5 项内容变化，`resources.arsc` 与 186 张位图不变，DEX 隐私扫描 0 命中；发布目录新增 `Echo-v2.8.42.apk`，历史包保留。
- 设备验收：平板设备 安装 release 包。全屏键盘已弹出时连续点击，`mInputShown` 全程 true、页面不跳动；返回键收起后点击立即恢复。悬浮窗 + 悬浮键盘下点击前后输入框区域与整窗像素哈希一致（无焦点丢失、无光标消失、无布局跳动），收起后点击恢复并继续输入正常；长按选词仍为系统手柄。
- 待办：设置页 / 首页搜索等单行输入框未接入补弹逻辑；悬浮窗下无光标小把手；未逐一枚举第三方输入法（讯飞）下的表现。
- 发布：提交 `012d8aceb4bfe359e22d71c0525672ccd047eb07` 与 annotated 标签 `v2.8.42`（对象 `28ae09d2d2ad98a5528b1337be270d884966a097`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致；Release 发布时为 Latest、唯一附件，平台 digest 与 `gh release download` 独立下载 SHA256 / 大小一致；已删除远端旧 v2.8.41 Release 与标签，删除后本机 v2.8.41 标签同步消失、已用原标签对象 `55d06a6` 恢复本机 ref（未推送），历史 APK 与其余标签保留。隐私核查：暂存文档 / 源码与 APK DEX 扫描命中 0。

## 2026-11-19 · 2.8.41 输入法收起后点击输入框无法再弹出修复（已发布）

- 基线 `origin/main/6b1eb45`（已发布 2.8.39/225）；版本顺延为 2.8.41/227。本机存在 2.8.40/226 未发布构建（悬浮窗选择手柄修复），为不覆盖已安装包并保持版本单调，本次直接使用 2.8.41。
- 现象：键盘收起后（返回键或点空白），再点输入框无法重新弹出输入法；全屏与悬浮窗均可复现。用户同时反馈的“全屏下光标不可见”本轮真机未复现（横竖屏、空/有文字、键盘开/关均正常），用户确认现在不再出现。
- 根因：`BasicTextField2`（Compose 1.6.8）的点击手势只在“未聚焦”时 `requestFocus()`；已聚焦时点击仅定位光标。返回键收起键盘后系统已结束输入会话，`SoftwareKeyboardController.show()` 无可用会话，实测无效（先按“补一次 show()”实现并真机复测，`mInputShown` 仍为 false，随后改为重建焦点）。v2.8.37 把点击交还原生输入框后该路径即无兜底。
- 方案：`EchoNativeTextField` 增加 `Modifier.editorTapToRevealIme`，在 `PointerEventPass.Initial` 旁路观察手势、不消费事件；仅“抬手 + 未超 touchSlop + 未超长按阈值”判定为点击，经纯函数 `shouldRevealImeOnTap(focused, imeVisible)` 命中“已聚焦 + 输入法不可见”后 `clearFocus` 并在下一帧 `requestFocus()`，重建输入会话。同时删除 2.8.40 调试期遗留的 `drawWithContent` 红色调试文字（构建后加入，未进入任何已安装包）。
- 文件：`ui/components/EchoNativeTextField.kt`、`UiPolishRegressionTest.kt`、新增 `ui/components/EchoEditorSelectionHandles.kt`（随 2.8.40 修复一并发布）、版本配置与发布文档；不改 Room v37 / 20 个实体、请求协议、消息或备份格式。
- 验证：冻结验收 `20261119-101447-584` 脚本 / Gradle 退出 0，661.58 秒；94 套件 / 1,102 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 112 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease` 退出 0，5 分 45 秒；`Echo-v2.8.41.apk` 25,521,941 字节，SHA256 `33bb852dd19a2236237d1eb0a298bc61a6106260ef6f55c6e507f2caa217c63a`；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；446 条目且条目名集合与 2.8.39 一致，5 项内容变化（清单、版本控制信息、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，隐私新增命中 0；发布目录新增 `Echo-v2.8.41.apk`，历史包保留。
- 设备验收：平板设备 安装 release 包；全屏与悬浮窗“点击弹出 → 返回键收起 → 再点击恢复”稳定；收起后点击文字中部再输入得到 `ZhMelloXY`（插入位置与点击一致，重建焦点不丢选区）；长按选词仍为系统手柄且不误弹键盘；输入框无调试文字残留。
- 待办：设置页 / 首页搜索等单行输入框未接入补弹逻辑；悬浮窗下无光标小把手。
- 发布：提交 `a17d7b8a820484dda854b45b05c35882b6babb6c` 与 annotated 标签 `v2.8.41`（对象 `55d06a6ebaa5b5209a017f422283aa9bab25911f`）已推送，`git ls-remote` 核验远端 main / peeled 标签一致；Release 为 Latest、唯一附件，平台 digest 与 `gh release download` 独立下载 SHA256 / 大小一致，正文由 `release-notes/latest.md` 创建；已删除远端旧 v2.8.39 Release 与标签；删除后本机 v2.8.39 标签亦消失，已用原标签对象 `1eb03c6` 恢复本机 ref（未推送），历史 APK 与其余标签保留。隐私核查：暂存文档 / 源码与 APK DEX 扫描本机路径、用户名、手机号、`sk-` 密钥命中 0。

## 2026-11-15 · 2.8.39 修复 2.8.38 release 进入对话闪退（已发布）

- 现象：2.8.38 安装包点击进入对话即闪退，debug 构建无法复现。
- 根因：`FavoriteStore` 的匿名 `TypeToken<List<FavoriteMessage>>` 被 R8 类合并移除，运行时 `TypeToken` 无参构造读不到泛型，抛 `Missing type parameter`，`FavoriteStore` 类初始化失败；聊天页组合期读取收藏流即崩溃。依据：2.8.38 release mapping / DEX 仅剩 `AiRepository` 一个 TypeToken 子类，`FavoriteStore` 无 `typeToken` 成员且匿名构造被内联进 `<clinit>`。
- 修复：收藏序列化改用 `gson.toJson(list)`，反序列化改用 `Array<FavoriteMessage?>::class.java`；`proguard-rules.pro` 增加 TypeToken 子类 / TypeToken 的 keep 规则。
- 文件：`utils/FavoriteStore.kt`、`proguard-rules.pro`、新增 `FavoriteStorePersistenceTest.kt`、版本配置与发布文档；不改 Room v37 / 20 个实体、请求协议、消息或备份格式。
- 验证：冻结验收 `20261115-185226-617` 脚本 / Gradle 退出 0，304.46 秒；94 套件 / 1,101 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease --no-daemon --build-cache` 退出 0，4 分 11 秒；`Echo-v2.8.39.apk` 25,521,945 字节，SHA256 `4c800ce33162cb1bca4c224a9ff08eaedd86ebc2801a37baa1aa6c823dd36e1e`；v2 签名与上版证书一致，Android Debug **非正式生产签名**；438 条目且条目名集合与 2.8.38 一致，4 项变化，`resources.arsc` 与 186 张位图不变，隐私新增命中 0。
- 待办：无连接设备；需人工安装 2.8.39 release 包确认进入对话不再闪退，并复验 2.8.38 新功能。
- 发布：提交 `38adf10` 与 annotated 标签 `v2.8.39` 已推送核验（远端 main / peeled 标签一致）；Release 为 Latest、唯一附件，平台 digest 与独立下载 SHA256 / 大小一致；已删除远端旧 v2.8.38 Release 与标签，本机历史标签 / APK 保留。

## 2026-11-15 · 2.8.38 搜索并集、输入列表搜索滑块与编号、阅读位置、收藏与分页删除修复（已发布）

- 基线 `origin/main/bc3745c`（已发布 2.8.37/223）；版本顺延为 2.8.38/224。在独立工作树 `app/chat-Echo-2.8.36` 的 `release/2.8.38` 分支开发；本地 `app/chat-Echo` 主工作树未提交的 2.8.35 文档草稿与领先提交未混入本版，也未改动。
- 需求：首页搜索含消息内容、右侧输入列表搜索 / 编号 / 滑块、阅读位置记忆、收藏（设置与对话设置两处入口）、分页删除四类缺陷修复。
- 方案：首页标题 + 内容并集分区；`SideAnchorNavigator` 搜索框、编号徽标与独立拖动滑块；`ChatPositionStore` 持久化首个可见行 key / 偏移并在重进时恢复；`FavoriteStore` + 星标按钮 + 两个收藏页；删除前捕获可见行 key 精确恢复、成对变体组共享最早锚点、流式期间仅在删除生成锚点且分组消失时解绑并校验流式页码。
- 文件：`HomeScreen.kt`、`SideAnchorNavigator.kt`、`ChatContextComponents.kt`、`ChatScreen.kt`、`ChatMessageComponents.kt`、`ChatScrollPolicy.kt`、`ChatSettingsDialogs.kt`、`SettingsScreen.kt`、新增 `SettingsFavoritesTab.kt`、`MainActivity.kt`、新增 `utils/FavoriteStore.kt`、`utils/ChatPositionStore.kt`、`lint.xml`、版本配置与发布文档；新增 `ChatNavigationAndFavoritesTest.kt` 10 项测试，套件 92 → 93、总数 1,090 → 1,100；不改 Room v37 / 20 个实体、请求协议、消息或备份格式。
- 验证：冻结验收 `20261115-173917-227` 脚本 / Gradle 退出 0，343.87 秒；93 套件 / 1,100 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。首次验收因 Compose Lint 内嵌 kotlinx-metadata 不支持 Kotlin 2.2 元数据、在 `ChatScreen.kt` 分析时崩溃，按既有工具链缺陷仅追加 `FrequentlyChangedStateReadInComposition` 隔离后复验通过。
- 构建：Release `assembleRelease --no-daemon --build-cache` 退出 0，4 分 10 秒；`Echo-v2.8.38.apk` 25,521,941 字节，SHA256 `9499e7912ff58cdc77a174b91e002b687668fb171a106eb97dec01b98c50da76`；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；438 条目且条目名集合与 2.8.37 一致，4 项变化（清单、两个 baseline profile、DEX），`resources.arsc` 与 186 张位图不变，隐私新增命中 0。
- 待办：无连接设备，未做真机安装；首页搜索、输入列表搜索 / 编号 / 滑块、位置恢复、收藏跳转与分页删除需人工复验。
- 发布：提交 `2646cea` 与 annotated 标签 `v2.8.38` 已推送核验（远端 main / peeled 标签一致）；Release 为 Latest、唯一附件，平台 digest 与独立下载 SHA256 / 大小一致，正文与 `release-notes/latest.md` 一致；已删除远端旧 v2.8.37 Release 与标签，本机历史标签 / APK 保留。

## 2026-11-14 · 2.8.37 输入框点击与输入会话收敛（已发布）

- 基线 `origin/main/8ccfe08`（已发布 2.8.35/221）；版本顺延为 2.8.37/223。本机发布目录已有 2.8.36/222 包，但既无标签也无远端 Release，为遵守唯一命名与不覆盖历史包规则，本次跳过 2.8.36。
- 根因：应用层拦截已聚焦单击的原生 `show()` 后又安排自己的显示事务，并以进程级 `isAcceptingText` 驱动延迟清焦，同时窗口失焦时主动清除焦点；这些逻辑与 `BasicTextField2` 的点击、焦点、窗口输入会话重建相互竞争，造成闪烁、收起后无法唤出及偶发无法输入。
- 方案：输入框内点击、焦点和窗口输入会话全部交还 `BasicTextField2`；删除连接状态清焦、显示拦截及窗口清焦。应用辅助仅保留给右上拖拽手柄，未聚焦先确认焦点、隐藏时补一次显示。
- 文件：`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatInputComponents.kt`、`UiPolishRegressionTest.kt`、版本配置与发布文档；不新增依赖，不改 Room v37 / 20 个实体、请求协议、消息或备份格式。
- 验证：冻结验收 `20261115-001254-007` 脚本 / Gradle 退出 0，559.608 秒；92 套件 / 1,090 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease --no-daemon --build-cache` 退出 0，6 分 4 秒；`Echo-v2.8.37.apk` 25,505,561 字节，SHA256 `b6e153873bcf18a90e59ab4b1c91ec85ad1799fcadd713d5127199030e5df514`；apksigner v2 通过，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致，Android Debug **非正式生产签名**；446 条目 CRC 通过，`resources.arsc` 与 186 张位图不变，隐私新增命中 0；历史包保留。
- 待办：无连接设备，未做真机安装与输入法验收；首次点击、拼音输入中点击、返回键收起后点击、弹窗 / 悬浮窗恢复、连续点击与切换输入法需人工复验。
- 发布：提交 `f37e2c5` 与 annotated 标签 `v2.8.37` 已推送核验；Release 为 Latest、唯一附件，平台 digest 与独立下载 SHA256 / 大小一致，正文与 `release-notes/latest.md` 语义一致（平台换行规范化）；远端仅保留 v2.8.37，本机历史标签 / APK 保留；无标签的本地 2.8.36 包未发布。

## 2026-11-13 · 2.8.35 输入法窗口与后台恢复（已发布）

- 范围：窗口失焦和应用停止时取消键盘恢复并结束本编辑器焦点；恢复后由用户点击重新建立输入会话。用户点击发生在窗口焦点恢复前时有限等待，查询连接时结合宿主视图并保守处理未知状态。
- 涉及共享编辑器、聊天手柄、相关回归测试和版本配置。Room v37、请求协议、消息及备份格式不变。
- 验证：冻结验收脚本及 Gradle 退出 0；92 套件 / 1,103 项测试，失败、错误及跳过均为 0；Lint 0 Error / 105 Warning；输入哈希一致，差异检查退出 0。
- 构建及 APK 核验：Release 构建退出 0；Echo-v2.8.35.apk，25,505,561 字节，SHA-256 8fe327b3da6df8e7a7b8da3f6720a560a2aa546613a7cf658bf5a2f2790510a1；签名 v2 通过，证书与上一版一致，Android Debug 非正式生产签名；446 条目 CRC 全部通过、条目名与上一版一致，资源表与 186 张位图一致。未进行设备安装验证。
- 隐私与发布：版本提交 `ca048f9a1ea603427ba18770924088b2f5039b38` 与 annotated 标签 `v2.8.35` 已推送并核验；GitHub Release 唯一 APK 附件的平台摘要及独立下载 SHA-256 均与本机一致。远端仅保留 v2.8.35 Release 和版本标签，本机历史 APK 保留。原有本地领先提交未推送，本次从远端基线在独立工作树发布。
- 当前无设备连接，窗口与输入法的实际交互须人工验收；窗口失焦后可能需要再次点击输入框。

## 2026-11-12 · 2.8.34 输入法收起后无法唤出修复与报错卡片样式统一（已发布）

- 基线 `main/aeec7c5`（已发布 2.8.33/219）；版本递增为 2.8.34/220；Room v37 / 20 个实体、API / 消息 / 备份格式不变；原未跟踪内容保留排除，不读取 `APP改进\`。上一轮未发版的首次聚焦补验并入本版。
- 根因：`editorTapAction` 对“原生点击 + 已聚焦 + 连接可用”一律 `Ignore`，而 `BasicTextField2 1.6.8` 的原生点击对已聚焦字段不再 `show()`，应用层也不补显示，键盘收起（返回键 / 关闭弹窗 / 悬浮窗放大）后点击输入框无反应。
- 方案：未聚焦 → `AssistFocus`、连接失效 → `RestartSession`、已聚焦且键盘可见 → `Ignore`、已聚焦 + 连接可用 + 键盘不可见 → `RevealKeyboard`（只补一次 `show()`，绝不清焦）。实时 Key 明细卡片对齐思考 / 状态胶囊的圆角、底色、描边、内边距、图标与字体，宽度随内容收缩；思考胶囊未改。
- 文件：`ui/components/EchoNativeTextField.kt`、`ui/screens/chat/ChatMessageComponents.kt`、`UiPolishRegressionTest.kt` 与本记录；不新增依赖。
- 验证：冻结验收 `20261112-220245-483` 退出 0，456.782 秒；92 套件 / 1,098 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease --no-daemon` 退出 0，4 分 28 秒；`Echo-v2.8.34.apk` 25,505,557 字节，SHA256 `613278429ad43b5ffdc547ff9b8393ea1b9189631fd3aaebe103846beb2e9b97`；v2 签名证书与上版一致，Android Debug **非正式生产签名**；446 条目、条目名集合与上版一致，`resources.arsc` 与 186 张位图按内容一致，隐私新增命中 0；发布目录 229 文件（228 APK）→ 230（229），历史包保留。
- 待办：平板锁屏休眠，未做真机安装验证；三条输入法复现路径与报错卡片折叠样式待人工验收。

## 2026-11-12 · 输入框首次聚焦补验与恢复事务保留（并入 2.8.34）

- 基线 `main/aeec7c5`（已发布 2.8.33/219）；版本、Room v37 / 20 个实体、API / 消息 / 备份格式不变；原未跟踪内容保留排除，不读取 `APP改进\`。
- 根因：首次聚焦点击被一律让行，原生 `requestFocus` / `showKeyboard` 没有结果校验，焦点切换或事件未命中原生链路时键盘不出现；普通 `Ignore` 点击每次都会取消上一轮仍在跨帧执行的恢复。
- 方案：原生首次聚焦先跨帧确认焦点，未落地才补一次 `requestFocus`；输入连接就绪且键盘仍不可见时只补一次 `show()`。`Ignore` 点击不再取消恢复，显式发送 / 隐藏取消路径保留；持续失效仍延迟复核后清焦重建。
- 文件：`ui/components/EchoNativeTextField.kt`、`UiPolishRegressionTest.kt` 与本记录；不新增依赖。
- 验证：冻结验收 `20261112-191547-090` 脚本 / Gradle 退出 0，462.447 秒；92 套件 / 1,097 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。未构建 APK。
- 待办：无设备，首次点击、打字中连续点击 / 拼音候选、悬浮输入法、返回键收起再点、可见键盘但连接失效、发送后立即点击、切换会话 / 输入法待人工验收。

## 2026-11-11 · 2.8.33 输入框点击重复显示与同帧清焦修复（已发布）

- 基线 `main/906357a`（已发布 2.8.32/218）；版本递增为 2.8.33/219；Room v37 / 20 个实体、API / 消息 / 备份格式不变；原未跟踪内容保留排除，不读取 `APP改进\`。
- 根因：原生 `BasicTextField2` 已负责点击聚焦与显示，应用观察器又执行一次；悬浮输入法 Insets 为 0 时形成双 `show()`。按下时单次 `isAcceptingText=false` 立即清焦，与排到下一帧的原生 `startInput/show` 竞争，导致不弹或闪烁；输入框内部替换键盘控制器还会在收起动画期间吞掉唯一显示请求。
- 方案：新增 `nativeTapHandlesFocusAndKeyboard`，正常输入框点击对原生链路让行，仅“已聚焦 + 连接失效”进入延迟复核；最多 8 帧实时复核连接，恢复即取消清焦，连续失效才重建，等待期间失焦即让出；连接查询异常按非破坏路径处理。删除 `ImeAwareKeyboardController` 与键盘控制器替换，恢复原生唯一显示通道；手柄点击逻辑保留。
- 文件：`ui/components/EchoNativeTextField.kt`、`UiPolishRegressionTest.kt` 与本记录；不新增依赖。
- 验证：冻结验收 `20261111-225850-101` 退出 0，845.979 秒；92 套件 / 1,093 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。
- 构建：Release `assembleRelease --no-daemon --build-cache` 退出 0，638 秒；`Echo-v2.8.33.apk` 25,505,561 字节，SHA256 `9fdbf3cf8543af793b271d9e9db2f49d784f81fb769decbc1d3e98961bb513a5`；v2 签名证书与上版一致，Android Debug **非正式生产签名**；446 条目、CRC 全通过、5 项变化，`resources.arsc` 与 186 张位图不变，隐私新增命中 0；发布目录 228 文件（227 APK）→ 229（228），历史包保留。
- 发布：版本提交 `4ea5a42` 与 annotated 标签 `v2.8.33` 已推送并核验；Release 为 Latest、唯一附件，平台 digest 与独立下载 SHA256 均与本机一致，正文与 `release-notes/latest.md` 一致；远端仅保留 v2.8.33，本机历史标签 / APK 保留。
- 待办：无设备，首次点击、打字中连续点击 / 拼音候选、悬浮输入法、返回键收起再点、可见键盘但连接失效、发送后立即点击、切换会话 / 输入法待人工验收。

## 2026-11-10 · 2.8.32 报错贴底、输入框点击与 API 配置页三段式（已发布）

- 基线 `main/8d978a8`（已发布 2.8.31/217）；版本递增为 2.8.32/218；Room v37 / 20 个实体不变；原未跟踪内容保留排除。
- 文件：`ChatScrollPolicy.kt`、`ChatScreen.kt`、`ChatViewModel.kt`、`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`SettingsApiConfigDialog.kt`、`SettingsApiKeyRotation.kt`、`ApiKeyRotationManager.kt`、`UiPolishRegressionTest.kt`、`NetworkAndKeyStabilityTest.kt` 与文档；不新增依赖，不改 API / 消息 / 备份 / Room。
- 方案要点：流式跟随信号改为 `ChatFollowSignal`（正文 / 思考长度 + 状态文案 + Key 明细条数），失败落库后按 `errorScrollRequest` 计数以发送贴底同一机制跟随；输入框判定改以 `isAcceptingText` 为唯一重建依据，删除 `imeHiddenAfterVisible`，`RestartSession` 清焦后必定重新聚焦并补 `show()`；API 配置页去掉页签，改为连接 / 密钥 / 模型三段连续纵向滚动，新建配置多 Key 轮询默认关闭（已保存策略原样载入）。
- 验证：最终 verify `20261110-214606-202` 退出 0，197.803 秒；92 套件 / 1,092 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，421.3 秒；`Echo-v2.8.32.apk` 25,505,561 字节，SHA256 `1497f7c90770ecc7cbffd5510dae0c5b6c43425367aebc6a0f65b84361a82e40`；v2 签名与上版一致，Android Debug **非正式生产签名**。APK 446 条目与 2.8.31 条目名集合一致，5 项变化；DEX 唯一 +33 / -21，新增可读中文 7 条均为本版提示；`resources.arsc` 与 186 张位图不变；隐私新增命中 0。发布目录 227 文件（226 APK）→ 228 文件（227 APK），历史包保留。
- 发布：版本提交 `99a36f997f8772a8a8d41998f12d9051c1bcd4c8` 与 annotated 标签 `v2.8.32` 已推送并核验（push main 首次 SSL 握手失败，重试成功）；Release 为 Latest、唯一附件，GitHub digest 与资产通道下载 SHA256 均与本机一致，正文与 `release-notes/latest.md` 一致；远端仅保留 v2.8.32，本机历史标签与 APK 保留。
- 待办：无设备，报错贴底、输入法点击行为与 API 配置页视觉待人工验收。

## 2026-11-10 · 2.8.31 输入会话稳定性、发送贴底设置与 API 配置页排版（已发布）

- 基线 `main/c77b6f1`（已发布 2.8.30/216）；版本递增为 2.8.31/217；Room v37 / 20 个实体不变。原未跟踪内容保留排除。
- 文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`ChatScreen.kt`、`SettingsAppearanceTab.kt`、`PersonalizationManager.kt`、`SettingsApiConfigDialog.kt`、`UiPolishRegressionTest.kt`、`RetryPreferencesTest.kt`、版本配置与文档；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 方案要点：输入会话按 `InputMethodManager.isAcceptingText` 判断连接是否可用，新增 `RevealKeyboard`（绝不清焦）；发送贴底改为可开关偏好（默认开启），采样延长至约 810ms；API 配置页改用 `EchoScaffold` + `SettingsGlassCard`，密钥卡片两行布局，内层圆角统一 12dp。
- 验证：最终 verify `20261110-121922-014` 退出 0，680.846 秒；92 套件 / 1,089 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，5 分 54 秒；`Echo-v2.8.31.apk` 25,505,561 字节，SHA256 `A0E0DB41B736699F8FA2F95BE185761D81DC3CF240097EA4FA0431B634DC82C9`；v2 签名连续，Android Debug **非正式生产签名**。
- APK 审计：446 条目、条目名集合与 2.8.30 一致；5 项变化（清单、版本控制信息、两个 baseline profile、DEX）；DEX 31,645 条字符串（+57 / -32），新增可读中文 12 条均为本版提示；`resources.arsc` 逐字节不变，位图资源无变化；隐私扫描新增命中 0。发布目录 226 文件（225 APK）→ 227 文件（226 APK），历史包保留。
- 发布：版本提交 `4b187245be19d639b3dae67a772c680e7ce7e746` 与 annotated 标签 `v2.8.31` 已推送并核验远端 main / peeled 标签一致；Release 为 Latest，唯一附件 GitHub digest 与资产通道下载 SHA256 / 大小均与本机一致，正文与 `release-notes/latest.md` 逐字一致；按策略删除远端旧 v2.8.30 Release / 标签，远端仅保留 v2.8.31，本机历史标签与 APK 保留。
- 待办：无设备，输入法闪烁 / 输入恢复、发送贴底开关与 API 配置页视觉待人工验收。

## 2026-11-10 · API 配置页排版统一（未发版）

- 基线 `main/c77b6f1` 之上；Room v37 / 20 个实体不变。未递增版本、未构建 APK。
- 问题：API 配置由弹窗放大为全屏页后仍保留弹窗式排版——不透明背景遮住主题壁纸/纸纹、默认色 TopAppBar、无卡片分组、密钥行控件全部挤在单行。
- 临时方案：改用 `EchoScaffold`（壁纸 + 玻璃顶栏）与透明 Tab 行；三个页签按逻辑分组为 `SettingsGlassCard`，统一卡片标题层级与 12dp 卡片间距；密钥卡片改两行布局，上下移按钮竖排保留；内层圆角由 8/10dp 收敛为 12dp。
- 文件：`ui/screens/settings/SettingsApiConfigDialog.kt`；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261110-010940-782` 退出 0，362.853 秒；92 套件 / 1,089 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning；输入哈希一致；`git diff --check` 退出 0。
- 待办：无设备，顶栏 / 壁纸 / 卡片间距 / 密钥两行布局 / 宽屏与深色主题待人工目视验收。

## 2026-11-10 · 输入会话判定与发送贴底设置项（未发版）

- 基线 `main/c77b6f1`（已发布 2.8.30/216）；Room v37 / 20 个实体不变。未递增版本、未构建 APK；原未跟踪内容保留排除。
- 根因（输入）：点击判定只依赖 IME Insets；悬浮输入法 Insets 恒为 0，会持续判定“不可见”，打字中每次点击都 `clearFocus → requestFocus`，主动收起再弹起键盘（闪烁），重建期间合成的文字丢失（输入不显示）；键盘可见但输入连接失效时又直接 `Ignore`，无法恢复。
- 临时方案（输入）：`isInputConnectionActiveNow` 读取 `InputMethodManager.isAcceptingText`；`EditorGestureStart` 增加 `inputConnectionActive` / `imeHiddenAfterVisible` 并在 Initial pass 采样；新增 `EditorTapAction.RevealKeyboard`（连接可用时只显示键盘、绝不清焦），连接失效或“显示→被收起”转换才 `RestartSession`；草稿恢复光标置于末尾。
- 临时方案（滚动）：新增偏好 `autoScrollToBottomOnSend`（默认开启）与设置入口“界面与外观 → 对话滚动”；开启时发送贴底采样延长至约 810ms 以覆盖 IME 收起动画，关闭时发送不贴底并关闭本轮自动跟随；用户拖动即让出。
- 文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`ChatScreen.kt`、`SettingsAppearanceTab.kt`、`PersonalizationManager.kt`、`UiPolishRegressionTest.kt`、`RetryPreferencesTest.kt`；新增 4 项测试，套件 92 不变，总数 1,085 → 1,089；不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261110-003048-599` 退出 0，300.24 秒；92 套件 / 1,089 项测试，失败 / 错误 / 跳过 0；Lint 退出 0；输入哈希一致；`git diff --check` 退出 0。
- 待办：无设备，输入法闪烁 / 输入恢复 / 发送贴底与开关行为待人工验收（记录输入法名称、是否悬浮模式与操作序列）。

## 2026-11-09 · 2.8.30 搜索对话、发送贴底、API 配置页面化与停用配置过滤（已发布）

- 基线 `main/a01f0dc`（已发布 2.8.29/215）；版本由 2.8.29/215 递增到 2.8.30/216；Room v37 / 20 个实体不变，无迁移。原未跟踪内容保留排除。
- 文件：`MainActivity.kt`、`Daos.kt`、`AiRepository.kt`、`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`ChatScreen.kt`、`ChatScrollPolicy.kt`、`ChatViewModel.kt`、`HistoryScreen.kt`、`HomeScreen.kt`、`HomeViewModel.kt`、角色 / 场景编辑与工作室导入、`SettingsScreen.kt`、`SettingsApiConfigDialog.kt`、`SettingsModelFeaturesTab.kt`、`SettingsUniversalModelPicker.kt`、新增 `helpers/AuxiliaryModelPolicy.kt`、新增 `ui/search/ConversationSearch.kt` / `MessageSearchHitCard.kt`、`ConversationSearchTest.kt`、`MessageSearchDaoTest.kt`、`AuxiliaryModelPolicyTest.kt`、`HomeNavigationTest.kt`、`UiPolishRegressionTest.kt`、`ChatEnhancementsTest.kt`、版本配置与文档；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 方案要点：搜索改为标题 + 消息内容并集，查询词归一化、4 词 AND、高亮、片段时间窗，点击结果经 `chat/{id}?focus=` 定位并兼容变体组；发送后在四个时间点贴底并以拖动状态让出；API 配置编辑改全屏页（`api_config?configId=`）；辅助选择器与执行路径只使用启用配置与启用模型；IME 可见性查询三处合一、输入框高度单状态、删除死代码。
- 验证：最终 verify `20261109-022755-694` 退出 0，453.334 秒；92 套件 / 1,085 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，6 分 16 秒；`Echo-v2.8.30.apk` 25,489,173 字节，SHA256 `fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`；v2 签名连续，Android Debug **非正式生产签名**。
- APK 审计：446 条目与 2.8.29 条目名集合一致、CRC 全通过；7 项变化（清单、版本控制信息、两个 baseline profile、DEX、两条 R8 重命名的 coroutines 服务描述符）；DEX 31,614 条字符串，新增可读中文 18 条均为本版提示；`resources.arsc` 逐字节不变，186 张图片一致；隐私扫描新增命中 0。发布目录 225 文件（224 APK）→ 226 文件（225 APK），历史包保留。
- 设备边界：无连接设备，贴底、搜索定位、配置页与输入法行为待人工验收。
- 发布：版本提交 `526924dd5d6842601c4f714d4b976410bf72e765` 与 `v2.8.30` 已推送并核验远端 main / peeled 标签一致；Echo 2.8.30 Release 为 Latest，唯一 APK 附件的 GitHub digest（`sha256:fa12df35df51ce5612465ae23bd38bab09c27bda5e7bc1a0be8df16f13f5772b`）与大小 25,489,173 字节均与本机一致；直链与资产通道经本机代理下载返回 502 / Bad Gateway，未能完成独立下载复核（平台侧 digest 为服务端计算）。按仅保留最新版策略已删除远端旧 v2.8.29 Release / 标签；本机全部历史 APK 保留，本次新建并保留 v2.8.30 标签。核对发现 v2.8.25、v2.8.26、v2.8.27、v2.8.29 标签此前仅推送远端、本地从未创建，本次未补造。

## 2026-11-09 · 输入框点击时输入法闪烁修复（已随 2.8.30 发布）

- 基线 `main/a01f0dc`（已发布 2.8.29/215）；Room v37 / 20 个实体不变。本次仅改源码与测试，未递增版本、未构建 APK。
- 根因：`restartFocus = 已聚焦 && !输入法可见` 依赖窗口 Insets 单帧读数；显示 / 隐藏动画、悬浮输入法、API < 30 近似实现（`WindowInsetsCompat.Impl20` 用 `systemWindow.bottom > rootStable.bottom` 推断）都可能读到“不可见”。误判即 `clearFocus()` → `disposeInputSession()` → `TextInputServiceAndroid.stopInput()`（状态机把 `StopInput` 同时置 `showKeyboard = false`，主动收起键盘）→ `requestFocus()` → `startInputSession()` 弹起，表现为闪烁。可见性此前还在点击手势之后读取，而 onTap 已先 `requestFocus()` + `showKeyboard()`；Compose 点击手势本身每次点击已聚焦输入框也会 `show()`。
- 临时方案：`EditorGestureStart(focused, imeVisible)` 在 `awaitFirstDown`（Initial pass）同时采样，请求签名改为 `(EditorGestureStart) -> Unit`（拖拽手柄读实时 Insets）；`EditorTapAction` 三态（`AssistFocus` / `RestartSession` / `Ignore`）替换布尔，`Ignore` 时不碰焦点也不 `show()`；新增 `ImeAwareKeyboardController` 仅在 `EchoNativeTextField` 内经 `CompositionLocalProvider` 拦掉可见时的重复 `show()`，`hide()` 与已收起时的唤起不受影响。
- 文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`；新增 2 项回归，测试总数 1,057 → 1,059；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261109-001445-130` 退出 0，424.386 秒；88 套件 / 1,059 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。
- 验收波动：前两次全量运行（`20261109-000144-532`、`20261109-001037-318`）在 `ChatRetryRepositoryTest.acceptingAutoCompressionPersistsTargetTierThenActuallyCallsSummaryModel` 超时（`withTimeout(5000)` 轮询 `pendingAutoTier`）。该用例为 Robolectric 真实计时轮询的上下文压缩测试，不引用本次改动文件，单独运行该测试类通过，第三次全量通过；判定为既有计时敏感波动，未改测试、未放宽断言。
- 待办：无设备，闪烁是否消失待人工复验（打字中点击定位光标、连续快速点击、点击拖拽手柄、返回隐藏后再点、发送后立即点击、切换会话 / 输入法）。

## 2026-11-08 · 2.8.29 输入框“能唤出输入法但无法输入文字”修复（已发布）

- 基线 `main/81b23c1`；版本由 2.8.28/214 递增到 2.8.29/215；Room v37 / 20 个实体不变。源码修复提交 `2852f2c`。
- 根因：Compose 1.6.8 `BasicTextField2` 只在焦点重新获得时 `startInputSession`；IME 关闭 InputConnection 后字段仍聚焦、会话已结束且不会重建，`show()` 得到的是没有活动连接的键盘。2.8.28 的清焦重建判断取事件尾部状态，点击观察者在 Final pass 请求时字段已被自身手势聚焦，首次点击即清焦拆掉新会话；清焦后只等一帧，失焦被合并时不会重建。
- 临时方案：新增 `shouldRestartEditorFocus`，仅“手势前已聚焦且输入法不可见”才重建；点击前聚焦状态在 `awaitFirstDown`（Initial pass）读取并传入 `(Boolean) -> Unit` 请求；`reopenEditorKeyboard` 清焦后最多 3 帧确认失焦（未观察即放弃且不弹键盘），聚焦后最多 3 帧确认，再按需补 `show()`。
- 文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`；新增 2 项回归，测试总数 1,057；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261108-213912-107` 退出 0，574.434 秒；88 套件 / 1,057 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，5 分 28 秒；APK 25,489,177 字节，SHA256 `dd2c2bfbf06f4c93c938f798667262342d805306c24c1dc1651d7a2b814c6e9e`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 审计：446 条目结构不变，清单 / 版本控制信息 / 两个 baseline profile / DEX 共 5 项变化；DEX 可读差异仅版本号与 UA；`resources.arsc` 与 186 张图片不变；隐私扫描新增命中 0。发布目录 224→225 文件（223→224 APK），历史文件名称 / 大小 / SHA256 保留。
- 发布：提交 `097775d`（含 `2852f2c`）与 annotated 标签 `v2.8.29` 已推送，`git ls-remote` 核验 main / peeled 标签一致。Release 为 Latest，唯一附件 digest 与资产通道下载 SHA256 / 大小一致，正文与 latest 一致。按策略仅撤下远端旧 v2.8.28 Release / 标签，本机历史标签与 APK 保留。
- 待办：无设备，输入法行为待人工复验（首次点击、返回隐藏后再点、发送后立即点击、快速连点、切换会话 / 输入法）。

## 2026-11-07 · 2.8.28 输入框偶发无法输入修复（已发布）

- 基线 `main/f79d291`；版本 2.8.28/214；Room v37 / 20 个实体不变。原未跟踪内容保留排除，不读取归档。
- 根因：键盘重开事务用组合快照判断 `focused` / IME 可见性；跨帧 `clearFocus → requestFocus` 后快照可能仍为旧值，导致跳过 `showKeyboard()`，或 2.8.27 的“已显示则跳过”误判，输入框看似聚焦但键盘不再弹出。
- 临时方案：焦点判断改为实时 State lambda；IME 可见性改为 `ViewCompat.getRootWindowInsets(...).isVisible(IME)` 实时查询（失败回退组合状态）；`requestFocus` 后最多再等两帧确认焦点落地；保留“已聚焦且已显示不重复重开”保护。
- 文件：`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`、版本配置；新增 1 项跨帧焦点回归，测试总数 1,055；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261107-001738-718` 退出 0，517.513 秒；88 套件 / 1,055 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，4 分 12 秒；APK 25,489,177 字节，SHA256 `a56839e2f4f7de9a5ae4cbe91d82c6b81f4c6e8da7daddb85c5054ed4c22b5d8`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目结构不变，清单 / 版本控制信息 / 两个 baseline profile / DEX 共 5 项变化，DEX 可读差异仅版本号与 UA，隐私模式命中 0；`resources.arsc` 与 186 张图片不变。发布目录 223→224 文件（222→223 APK），历史包保留。
- 发布：提交 `5c428fa` 与标签 `v2.8.28` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 与资产通道下载 SHA256 / 大小与本机一致，正文与 latest 一致（仅平台尾部换行）。按策略仅远端撤下旧 v2.8.27 Release / 标签，本机历史保留。
- 待办：无设备，输入法行为与 2.8.27 编辑器形状待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-11-06 · 2.8.27 编辑窗口形状还原、内容形状统一与输入法防重复唤起（已发布）

- 基线 `main/7186073`；版本 2.8.27/213；Room v37 / 20 个实体不变。原未跟踪内容保留排除，不读取归档。
- 根因：v2.8.19 主题提交 `9febfaf` 把共享 `EchoScrollableTextEditor` 的 14dp 固定圆角替换为主题控件形状，影响编辑模型回复 / 用户消息 / 系统提示词窗口；同批误改还包括首页搜索框 22dp 与 Markdown 代码块 10dp，对话输入框 22dp 已在 2.8.26 修复。
- 临时方案：新增固定内容形状令牌 `shapeInput / shapeEditor / shapeCodeBlock`（22 / 14 / 10dp），替换误用的 `EchoGlassControlShape`；通用按钮、FAB 与主行动按钮继续跟随主题。
- 输入法：文字变更路径无焦点 / 键盘显示隐藏调用；仅点击已聚焦且已显示输入法的输入区会重复 `requestFocus + show`，已在 `reopenEditorKeyboard` 中跳过并新增回归测试。纯打字闪烁未找到应用侧触发点，需真机与输入法日志确认。
- 文件：`EchoDesignTokens.kt`、`EchoScrollableTextEditor.kt`、`SyntaxHighlighter.kt`、`EchoNativeTextField.kt`、`ChatInputComponents.kt`、`HomeScreen.kt`、`UiPolishRegressionTest.kt`、版本配置；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：最终 verify `20261106-231321-141` 退出 0，435.416 秒；88 套件 / 1,054 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，5 分 10 秒；APK 25,489,177 字节，SHA256 `9abdc71f5a8424a5b45aa3fd05ab1095edb3933b04af9b0b92432d4e0fd0e950`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目结构不变，仅 DEX / 清单 / 基线配置 4 项变化，DEX 可读差异仅版本号与 UA，隐私模式命中 0；`resources.arsc` 与 186 张图片不变。发布目录 222→223 文件（221→222 APK），历史包保留。
- 发布：提交 `cdeff25` 与标签 `v2.8.27` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 与资产通道下载 SHA256 / 大小与本机一致，正文与 latest 一致（仅平台尾部换行）。按策略仅远端撤下旧 v2.8.26 Release / 标签，本机历史保留。
- 待办：无设备，编辑器 / 搜索框 / 代码块形状与输入法闪烁待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-11-06 · 2.8.26 深色模式文字颜色与输入框形状还原（已发布）

- 基线 `main/72a2c39`；版本 2.8.26/212；Room v37 / 20 个实体不变。原未跟踪内容保留排除，不读取归档。
- 深色黑字根因：v2.8.19 提交 `9febfaf` 将根 `Surface` 改为透明，`LocalContentColor` 退回黑色；首页、历史、文件夹、创作工作室、角色 / 场景编辑、记忆管理与故事工作台的透明 `Scaffold` 未显式提供 `contentColor`，未单独着色的文字按黑色绘制。
- 临时方案一：根 `Surface` 与上述透明 `Scaffold` 统一提供 `onBackground` 内容色；不改布局、字号与配色值。
- 临时方案二：`ChatInputBar.inputShape` 由 `EchoGlassControlShape` 还原为原始 `RoundedCornerShape(22.dp)`；其他控件保持主题形状。
- 文件：`MainActivity.kt`、首页 / 历史 / 文件夹 / 角色与场景编辑 / 记忆管理 / 创作工作室 / 故事工作台、`ChatInputComponents.kt`、版本配置；不新增依赖，不改 Room / API / 消息 / 备份格式，无新增测试。
- 验证：最终 verify `20261106-172737-879` 退出 0，481.276 秒；88 套件 / 1,053 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0（首次 8 分 10 秒，复核增量 23 秒）；APK 25,489,177 字节，SHA256 `154aa64a8d1c7b774b66630d4e4b082a9d80d423ff9879544977561f5ea6c9dc`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目结构不变，仅 DEX / 清单 / 基线配置 4 项变化，DEX 可读差异仅版本号与 UA，隐私模式命中 0；`resources.arsc` 与 186 张图片不变。发布目录 221→222 文件（220→221 APK），历史包保留。
- 发布：提交 `1aa0dda` 与标签 `v2.8.26` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 与资产通道下载 SHA256 / 大小与本机一致，正文与 latest 一致（仅平台尾部换行）。按策略仅远端撤下旧 v2.8.25 Release / 标签，本机历史保留。
- 待办：无设备，深色模式文字对比度与输入框形状待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-11-01 · 2.8.25 备份导入容错与宽屏内容列适配（已发布）

- 基线 `main/33f6cbd`；版本 2.8.25/211；Room v37 / 20 个实体不变。原未跟踪内容保留排除，不读取归档。
- 备份问题根因：删除 API 配置只删配置行，`api_usage_stats.apiConfigId`、`selected_models.apiConfigId`、`conversations.folderId` 等无外键列保留悬空 ID，导出后被严格引用校验拒绝；此前版本在 OOM 阶段崩溃，未走到该校验。
- 临时方案一：严格优先，仅命中“备份关联缺失”时回滚并以容错模式重试；可空列置空计数，NOT NULL 列派生行跳过计数，成功提示列出清理项；结构 / 必需引用损坏仍失败回滚。
- 临时方案二：新增 `EchoAdaptiveLayout`（窗口分级 + 对称留白），设置 / 首页 / 历史 / 文件夹 ≤720dp，聊天消息列与输入栏共用 ≤900dp，手机布局不变。
- 文件：`BackupGraphStore.kt`、`BackupManager.kt`、`SettingsSecurityAndBackupTab.kt`、`EchoAdaptiveLayout.kt`（新增）、`SettingsScreen.kt`、`HomeScreen.kt`、`FolderManagerScreen.kt`、`HistoryScreen.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、版本配置、两个测试文件；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：新增 4 项回归（悬空可空引用严格回滚与容错置空、悬空非空引用容错跳过、留白分级、Compose 实测对称）。最终 verify `20261101-104659-583` 退出 0，509.388 秒；88 套件 / 1,053 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，339 秒；APK 25,489,177 字节，SHA256 `730079c6aa1c159c08d3b3535524189db84fb210be3c87c79b2bd764f8426aad`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目 CRC 通过，31,571 DEX 字符串（新增 33 / 移除 16），新增可读中文 8 条均为容错提示与版本号，隐私新增命中 0；`resources.arsc` 逐字节一致，186 张图片不变。发布目录 220→221 文件（219→220 APK），历史包保留。
- 发布：提交 `9f615d0`、`b83178b`、`a8b83a3` 与 `v2.8.25` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 与 API 通道下载 SHA256 与本机一致（浏览器直链经本地代理 502，属代理侧问题）。按策略仅远端撤下旧 v2.8.24 Release / 标签，本机历史保留。
- 待办：无设备，安装启动、真实备份导入与平板视觉待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-11-01 · 2.8.24 大备份导入流式恢复与预检（已发布）

- 基线 `main/6e9db7e`；版本 2.8.24/210；Room v37 / 20 个实体不变。原未跟踪 `.playwright-cli/`、`Plan/`、`deepseek.png` 保留排除，不读取归档。
- 现象与根因：Windows 端 Androws 环境导入备份崩溃；宿主日志三次 `OutOfMemoryError`（单次 134,250,504 字节，堆上限 192 MiB），反混淆定位到 `BackupManager.restoreBackup` 第 120 行 `snapshot.readText`——整份快照读成单字符串，随后再建整树；写入侧是流式，读取侧整体读入属设计不对称，`Error` 不被 `catch (Exception)` 兜底。
- 临时方案 A：`BackupGraphStore.restoreStream` 以 `JsonReader` 两遍顺序读同一文件，第一遍仅取身份 / 注入字段并跳过其他内容，第二遍逐行写入；ID 先分配、会话取消留在事务外、身份映射按表释放；逐行改写与清理抽为共享函数，整树入口语义不变，未知表前向兼容跳过。
- 临时方案 B：`guardSnapshot` 解压前按 ZIP 中央目录大小与可用堆判定，扫描期记录单行峰值并在写入前拦截；`restoreBackup` / `restoreBackupFromUri` 返回 `RestoreResult`，界面显示真实失败原因。
- 文件：`BackupGraphStore.kt`、`BackupManager.kt`、`SettingsSecurityAndBackupTab.kt`、`AiAssistantApp.kt`、版本配置、`BackupGraphStoreTest.kt`；不新增依赖，不改 Room / API / 消息 / 备份格式。
- 验证：新增 3 项回归（3.3 MB 快照两次导入一致、`complete=false` 写库前拒绝、预检纯函数边界）；首版 6 MB 单行夹具触发 Robolectric `SQLiteBlobTooBigException`（Android CursorWindow 2 MB 行上限），改为真实可存储行宽后通过。最终 verify `20261101-025055-996` 退出 0，631.915 秒；88 套件 / 1,049 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，386 秒；APK 25,489,173 字节，SHA256 `70d92de1794243970cb654246dbdebfd4d0cd1fe5c50254a215ebd17c388ad86`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目 CRC 通过，31,554 DEX 字符串（新增 60 / 移除 28），新增可读中文 16 条均为预检与失败原因，隐私新增命中 0；`resources.arsc` 逐字节一致，186 张图片不变。发布目录 220→221 文件（219→220 APK），历史包保留。
- 发布：版本提交 `fad54d49576d0900fa6bcfa455e52cc89937f6b4` 与 `v2.8.24` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 和匿名直链下载 SHA256 与本机一致。按策略仅远端撤下旧 v2.8.23 Release / 标签，本机历史保留。
- 待办：无设备，安装启动、真实大备份导入、旧版 / 单对话备份回归待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-10-31 · 2.8.23 三套全场景主题与文字选择滚动优化

- 基线 `main/90df051`；版本 2.8.23/209；Room v37 / 20 个实体不变。原有未跟踪内容保留排除，不读取归档。
- 需求：拾页 / 声呐 / 构型全场景适配、正式加入主题选择、继续优化文字选择自动滚动。
- 临时方案：扩展 `EchoThemeStyle` 纸材 / 网格 / 切角 / 硬投影 / 强描边，`Theme` / `Type` 统一色板、Shapes、字体；`EchoPaperTexture` 绘制低对比背景，共享卡片、弹窗、菜单、按钮、输入、Markdown 与代码块消费；创作等透明背景 Scaffold 由根材质承接。滚动共享曲线由 88dp/s 上限提升至 144dp/s，并保留近边缘精确、density、帧上限、空闲释放与手动滚动优先。
- 文件：主题 / 外观 6 项、共享组件 7 项、页面 12 项、测试 2 项、版本配置；不新增依赖，不改 API / 消息 / Room。
- 验证：旧滚动红测确认 88dp/s 过慢；三主题持久化、对比度、token 和 6 张真实 Compose 共享组件矩阵通过并人工检查。最终 verify `20261031-230059-368` 退出 0，583.941 秒；88 套件 / 1,046 项测试，失败 / 错误 / 跳过 0；Lint 0 Error / 105 Warning，输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，454 秒；APK 25,472,793 字节，SHA256 `0c192a5543948a34a91390c1aa4bb037b7622d45f5cd6212b8daf5b6eefa257d`，v2 签名与上版一致，Android Debug 非正式生产签名。
- 隐私：446 ZIP 条目 CRC 通过，31,516 DEX / 8,072 资源值；新增 24 条可读 DEX 字符串复核未决 0，隐私新增命中 0，新增资源字符串 0，186 张图片不变。发布目录 219→220 文件，历史包保留。
- 发布：版本提交 `9febfaf3eef17059c9d3a745aa242b0fffa99985` 与 `v2.8.23` 已推送到远端 main / 标签；GitHub Release 为 Latest，唯一附件 digest 和匿名资产下载 SHA256 与本机一致，正文与 latest 一致。按策略仅远端撤下旧 v2.8.22 Release / 标签，本机历史保留。
- 待办：无设备，安装启动、主题视觉、IME 拖选和真实服务商待人工验收。详见本轮 UPDATE_LOG / walkthrough。

## 2026-10-28 · 2.8.22 流式输出开关与非流式兼容（已发布）

- 基线 `main/f886e43`；版本 2.8.22/208；Room v37 / 20 个实体不变。原未跟踪内容保留且排除；只核对当前源码，不读取历史改进归档。
- 需求与临时方案：用户确认谷歌流式限制来自服务商且其他客户端同样报错；在“设置 → 模型失败与重试”顶部增加默认开启的独立全局开关，只影响新请求，重试 / 备用 Key 固定模式，不修改 API 地址、密钥或模型配置。
- 非流式请求使用 `stream=false` / `Accept: application/json`，OpenAI 兼容协议去掉 `stream_options`，Anthropic 完整响应体解析正文 / 思考块、停止原因和用量；关闭时禁止辅助任务流式保底，复用保存、取消和统计，保留 120 秒有效回复等待边界。
- 涉及版本配置、`PersonalizationManager.kt`、`SettingsRetryControls.kt`、`SettingsScreen.kt`、`AiRepository.kt`、`Models.kt`，领域测试为 `RetryPreferencesTest.kt` / `ChatRetryRepositoryTest.kt`。偏好持久化、旧表单保存、双协议响应、参数 / 请求头、取消、模式切换及辅助流式限制纳入本轮验证。
- 第二轮完整 verify `20261028-113832-743` 退出 0，454.714 秒；88 套件 / 1,044 项测试全部执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 105 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，约 8 分 20 秒；`Echo-v2.8.22.apk` 25,472,793 字节，SHA256 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`，v2 签名退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug 非正式生产签名。APK 审计退出 0，新增 13 条记录 / 12 个唯一字符串人工复核未决 0，基线 20 条候选人工复核未决 0；发布目录原 218 个文件（217 个 APK）全部保留。版本提交 `4487fbf14ad82a1d026643fb49626add0d28d257` 与 `v2.8.22` 已推送，push 退出 0，远端版本标签已核验指向该版本提交。GitHub Release 已发布唯一附件 `Echo-v2.8.22.apk`，上传摘要及匿名下载 SHA256 均为 `645e3019869f99e6a81963c70e82fb93c4ae351f67288f7a557f7710a9311410`，publish 脚本退出 0，Release 正文与 `release-notes/latest.md` 一致。cleanup 退出 0，远端仅保留 v2.8.22，已撤下旧 v2.8.21 Release / 远端标签；本机历史标签和全部 APK 保留，原 218 个文件（217 个 APK）的名称 / 大小 / SHA256 均未改变。
- 首轮 verify `20261028-112627-799` 退出 1、609.167 秒；88 套件 / 1,044 项测试仅新增非流式取消回归失败 1，其余 1,043 项通过，错误 / 跳过 0；最终 Lint 任务未完成，不记为通过。主动 `Call.cancel()` 后的 `Socket closed` 被旧识别误当网络重试；双协议异常出口已结合本次 `Call.isCanceled()` 规范化主动取消，保持传输及 `FirstTokenDeadline` 超时语义，不放宽测试。修复后重新冻结，最终结果见本轮验证记录。
- 已生成并复制 `Echo-v2.8.22.apk` 至指定本机发布目录，历史包全部保留；实际 v2 签名与证书已核验，为 Android Debug 非正式生产签名。上传前已核查完整 15 份暂存文件及提交 / 标签元数据：5 个候选均为公开链接、协议文案或 TEST-NET-1 合成测试夹具，人工复核全部通过，元数据未决 0；私有核查报告未上传。本轮发布后文档另行提交，提交与推送前须按变化后的完整候选再次核查。
- 无连接设备，未验证安装启动、触控或真实服务商接口；关闭后是否恢复取决于服务商非流式能力，长推理仍可能达到 120 秒边界，人工步骤见本轮 walkthrough。

## 2026-10-27 · 2.8.21 对话窗口布局修复（已发布）

- 基线 `main/7e176ee`；版本 2.8.21/207；Room v37 / 20 个实体不变；未读取 `APP改进\`，原未跟踪内容保留且排除。
- 根因：候选审阅父级 `weight(1f)` 默认填满可用高度，底部栏高度错误抬高消息列表；修复为 `ChatReviewPanelStack` 内部 `weight(1f, fill=false)`，候选与状态仍由 `ChatReviewInputLayout` 锚定在输入框上方。
- 思考强度由独立居中 Dialog 改为输入框上方卡片，最大 220dp、内部滚动、精简说明，标题使用动态思考态 Bot 图标。
- 影响文件：`ChatPendingReviewPanels.kt`、`ChatScreen.kt`、`ChatInputComponents.kt`、`UiPolishRegressionTest.kt`；不改请求协议、模型参数语义、Room schema 或消息数据格式。
- 新增 6 项 Compose/Robolectric 几何回归，覆盖短 / 长候选、小屏和高输入栏、无候选、真实双候选、长时间线和思考卡片位置。
- 最终 verify `20261027-150815-700` 退出 0，415.541 秒；88 套件 / 1,034 项测试实际执行，失败 / 错误 / 跳过 0；Lint 0 Error / 103 Warning；输入哈希一致；`git diff --check` 退出 0。Release 构建退出 0，约 381 秒；候选 APK SHA256 `4a726ef1ee506a5292d50f92b4b38eea07933b177d05f905565f47730c2616b0`，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug 非正式生产签名。
- 完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 全通过，31,480 条 DEX 实际字符串 / 10,624 条资源字符串；16 个唯一新增字符串（17 条记录）逐项关联源码、DEX 类型 / 原型和 R8 构建结构复核，未决 0；186 张图片与已审 2.8.20 基线内容及元数据一致。排他复制退出 0，指定本机发布目录原 217 文件（216 APK）的名称 / 大小 / SHA256 保留，无覆盖或删除。 Git 提交 `0b6eeb12e2172101492c1e24b742949e27cf3647` 与 `v2.8.21` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致：Echo v2.8.21 Release。按仅保留最新版策略已撤下新仓库旧 v2.8.20 Release 与远端标签；本机标签和全部历史 APK 保留。无设备连接，安装启动、输入法、触控和动态视觉待人工走查。


## 2026-10-27 · 2.8.20 Bot 状态颜色渐变与误判修复（已发布）

基线 `main/572fcc7`；版本递增为 2.8.20/206，Room v37 / 20 个实体不变。只使用当前仓库源码，既有未跟踪目录和图片保留且排除；此前已提交的输入法重复唤起修复随包进入。

临时实施方案：暂停由主题主色直接切换到第三色，部分主题表现为黄变绿；正常解释中的错误关键词还可能触发失败色。保留主色 / 暂停色 / 错误色的状态含义，为 Bot 颜色接入约 500ms 渐变，跨流式落库交接保持当前颜色，中途重试从当前色接续；历史首次显示直接使用终态色，减弱动态即时落定。英文错误仅匹配独立错误开头，去掉冗余的全文停止 / 报错详情判错规则。

涉及 `EchoModelMark.kt`、`ChatMessageComponents.kt`、`ChatScreen.kt`、`MotionRoundTests.kt`、`ChatEnhancementsTest.kt`；新增 6 项领域回归，覆盖颜色中间帧、转向、交接、减弱动态和误判；构建配置只递增版本。影响限于模型标识颜色和错误识别，不改数据库、请求协议或用户数据格式；保留暂停 / 错误符号与姿态。颜色帧只在绘制阶段读取，避免驱动流式正文逐帧重组。

历史首次挂载直接显示终色；同轮布局切换或短暂离屏若尚未变完，则接续当前进度，不从头重播。前两轮验收分别因 Wrapper 默认缓存不可写、沙箱 Android 用户目录不可写而退出 1（0.341 秒 / 45.006 秒，均未执行测试）；本次进程设置 GRADLE_USER_HOME 并经审批使用实际本机环境后重新验收，未改源码。最终冻结验收 `20261027-132556-501`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，457.111 秒；88 套件 / 1,028 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。 Release `assembleRelease --no-daemon --build-cache` 使用本机可写缓存，退出 0，262.502 秒。`Echo-v2.8.20.apk`：25,472,793 字节，SHA256 `4c4a0ed4346a4441de0ab8d2412d0ec441b973c5c1377cd6dcc675b12d2b1173`；com.aiassistant、2.8.20/206、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug。aapt / apksigner v2 校验退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与上一版及项目 JKS 一致，Android Debug **非正式生产签名**。 完整 APK 隐私与完整性扫描退出 0：446 个 ZIP 条目 CRC 通过，31,550 条 DEX 实际字符串 / 10,624 条资源字符串、已知私人标记、签名块和图片元数据无未决项；45 个唯一新增字符串（46 条记录）逐条关联源码、DEX / R8 结构及公开构建元数据复核。186 张图片与已审 2.8.19 基线内容 / 元数据一致，changedImage 为 0。排他复制退出 0，指定本机发布目录原 216 个文件（215 APK）的名称 / 大小 / SHA256 均保留，无覆盖或删除。 Git 提交 `4062d2fd35b8a0dd18dc55c9f81db0f1b55ce319` 与 `v2.8.20` 已推送，远端 main / 标签指向一致；GitHub Release 已创建并发布唯一 APK，上传摘要与匿名下载 SHA256 均与本机一致（历史 Release）。按仅保留最新版策略已撤下新仓库旧 v2.8.19 Release 与远端标签；本机标签和全部历史 APK 保留。未连接真机或模拟器，安装启动、真实接口及动态视觉仍需人工验收。


## 2026-10-27 · 输入法重复唤起与输入框稳定性（未发版）

- 基线 main/`2cbda81`；版本 2.8.19/205、Room v37 / 20 实体不变。已有未跟踪目录 / 图片保留且排除；不读取归档，不构建 APK 或操作 Release。
- `EchoNativeTextField` 提供可取消的跨帧焦点 / IME 事务；正文与手柄复用，发送 / 排队 / 隐藏取消旧请求，按系统 IME 可见性处理悬浮键盘，输入区按会话隔离。
- 扩展既有 `UiPolishRegressionTest` 四项异步回归；复核输入回传、组合输入、清空、附件、引用、排队、选区与滚动。最终冻结验收 `20261027-123806-583`：标准 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，总 359.106 秒；88 套件 / 1,022 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 103 Warning，输入前后哈希一致，`git diff --check` 退出 0。
- 临时方案、影响文件与人工验收见 UPDATE_LOG / walkthrough。`adb devices` 无连接设备，键盘 / 触控 / 设备生命周期仍需人工验收；不把逻辑测试写成真实 IME 验收。
- 完整候选 / 暂存区、文件名与提交元数据、待推提交上传前做自动扫描并人工复核；排除配置、密钥、报告、缓存、产物及既有未跟踪内容，实际 Git 结果在交付时核验。

## 2026-10-26 · 2.8.19 毛边 / 棉纸正式主题（源码与构建已验收，Git / Release待提交）

- 基线 main/`75e40c4`；versionName 2.8.19、versionCode 205；Room v37 / 20 个实体不变。只改当前明确需求，保留五个旧主题；DECKLE / 毛边文库和 COTTON / 棉纸诗笺正式接入，其余两套纸本方案仍为预览。
- 根因与实施：上一轮纸本主要是配色，缺少共享纸纹和排版入口。本轮新增 `EchoPaperTexture` 固定种子噪点与短 / 长纤维缓存 Shader；`Theme` / `EchoThemeStyle` / `Type` 提供浅深色、文学字体、纸本行距 / 字距 / 低圆角；首页 / 聊天 / 设置及共享 `EchoGlassCard`、`EchoHazePanel`、`EchoGlassDialog` 接入；`PersonalizationManager` 持久化主题；`MarkdownText` 只改普通段落，列表 / 代码 / 表格 / 原文字不变。
- 影响文件与测试清单见 UPDATE_LOG / walkthrough：主题、首页、聊天、设置、共享组件、Markdown、偏好管理和对应回归测试；前轮 Bot 右上符号右移 / 颜色误判修复随本轮包进入。
- 影响范围：不改 Room schema、请求协议、消息数据、滚动、输入法或选择交互；纹理在文字下绘制，不拦截触摸。
- 验证待补：冻结后执行标准 verify、`git diff --check`、Release、APK 隐私核查、Git / 标签 / Release 核验；不写旧版测试、构建或 APK 数字，不声称设备视觉 / 真实接口已验收。
- 用户设备未连接；人工重点为主题持久化、浅深对比、纹理连续性、交互不被拦截、Markdown 段落差异、结构化内容不变及 Bot 符号 / 颜色回归。

以下为历史任务记录，状态和验收数字对应当时版本。

## 2026-10-26 · 2.8.18 聊天输入 / 滑块 / 自然尺寸候选 / Bot 修复

- 基线 main/`ba0d4e4`；versionName 2.8.18、versionCode 204；Room v37 / 20 个实体不变。仅处理本次明确要求，原未跟踪内容保留，不读不采信归档任务书。
- 九项修复：思考按钮缩窄且搜索自然宽度 / 居中；恢复无框文字档位滑块；Default 去中文附注；候选按内容自然增高、超限才内部滚动；编辑器旧回传保护及点击唤起输入法；拖选自动滚动限速；暂停闭眼、错误摇头 `><`；本体对齐整个胶囊中心且符号独立；折叠胶囊消除无思考 Token 的尾部空白。四套纸本主题仍仅预览，未应用。
- 源码 / 测试清单与根因见本轮 UPDATE_LOG、walkthrough；覆盖 ReasoningControls、EchoModelMark / ExpressiveBotMotion、共享编辑器、ChatInput / Message / PendingReview，以及 MotionRoundTests / ReasoningControlsTest / RetryPreferencesTest / UiPolishRegressionTest。构建配置只递增版本，不改 Room 或数据格式。
- 最终 verify `20261026-141333-381`：标准脚本 / Gradle 退出 0，290.776 秒；88 套件 / 1,013 项完整单测 EXECUTED，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致，`git diff --check` 退出 0。浏览器参数重建预览的 4 种宽度和 37 帧过渡检查通过，错误 0。
- Release `assembleRelease --no-daemon --build-cache` 退出 0，391.35 秒；`Echo-v2.8.18.apk` 为 25,472,501 字节，SHA256 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491`，`com.aiassistant`、2.8.18/204、minSdk 26 / targetSdk 34 / compileSdk 34、arm64-v8a、不可 debug，aapt 退出 0。apksigner v2 退出 0，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与项目 JKS / 旧包一致，Android Debug **非正式生产签名**。指定目录排他复制退出 0，原 214 文件（213 APK）名称 / 大小 / SHA256 均未变，无覆盖或删除。
- 收敛中修正首轮测试编译 API 不匹配、补齐 Robolectric 环境，修正像素取样窗口及符号层隔离，并实际修复小尺寸闭眼线条可见性；未删测试或放宽像素阈值，重新冻结后完整验收通过。
- APK 隐私核查通过：446 个 ZIP 条目 CRC、31,512 条 DEX / 10,617 条资源字符串、已知私人标记、签名块 / 图片元数据扫描未决 0；新增结构性标识符分类，203 条可读项逐条人工关联 UI / 依赖源码审阅，无用户数据 / 凭据。186 张图片与已审基线内容及元数据一致，changedImage 为 0。未知混淆私人值、设备数据和平台缓存不在保证范围。
- 发布完成：版本提交 `1e16b10028c412bc01912c374b83034451f4b268` 与 `v2.8.18` 已推送，远端一致，核验时无待推提交；v2.8.18 Release 创建和唯一手动 APK 附件上传完成，发布退出 0，GitHub 摘要及匿名下载 SHA256 与本机 `1ace8d21fe20874f46e941d39a531e18838bbbe5bf3f67879b91beaed5d0e491` 一致。
- 旧版处理退出 0：撤下新仓库旧 v2.8.16 Release，删除远端 v2.8.16 / v2.8.17 版本标签，远端仅 v2.8.18；本机旧标签与全部历史 APK 保留。
- 用户截图未复制入仓库，原未跟踪素材、本机报告、配置、签名、缓存和构建输出排除。后续仅六份维护文档作结果收尾并独立核查提交，`release-notes/latest.md` 与已发布正文保持冻结；不新建 / 移动版本标签，不重复编译，任何新候选重新核查。
- 未连接设备；自动测试及浏览器样稿不能替代安装启动、输入法 / 拖柄、触控 / 动态视觉或真实接口验收。人工步骤已写本轮 walkthrough。

以下为历史任务记录，状态和验收数字对应当时版本。

## 2026-10-26 · 2.8.17 Bot 动画 / 主题重做 / APK 发版

- 基线 main/`ba7d6fd`；versionName 2.8.17、versionCode 203；Room v37 / 20 个实体不变。用户明确要求构建 APK，依次完成源码冻结、verify、Release、隐私核查、提交、推送、标签和 Release 附件核验。
- Bot 暂停 / 错误加入 520ms 活动进入；扁扁符号独立右上锚点，终止末帧稳定；既有领域测试加入中间帧和边界断言。毛边文库优化，其他三套纸本装帧重做；预览不应用到 App。
- 最终 verify `20261025-235531-637` 退出 0，321.196 秒；88 套件 / 1,007 项完整单测，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致；`git diff --check` 退出 0。
- Release `assembleRelease --no-daemon --build-cache` 退出 0；APK 25,456,117 字节，SHA256 `72bd79b22e3e6016b36b89eb83a64c3b85eb02b2be3049fa6daf89bf6dee45e9`，v2 签名通过，证书摘要与项目 JKS / 上版一致，Android Debug 非正式生产签名。只复制到 `<本机发布目录>/Echo-v2.8.17.apk`，未覆盖历史包。
- 完整候选源码、测试、文档、PNG / GIF、APK 内容 / 元数据、提交作者和待推历史隐私核查通过；原未跟踪内容和本机报告排除。设备未连接，安装启动 / 触控 / 键盘 / 动态视觉 / 真实接口仍需验收。

## 2026-10-25 · 思考强度、文本选择、弹窗、滚动与 Bot / 主题预览完善

- 基线 main/`ba7d6fd`；版本 2.8.16/202、Room v37 / 20 实体不变，无 APK 构建。原未跟踪内容保留。
- Default 是可省略 effort 的服务端默认语义；预算式契约不提供 Default。输入思考 / 智能搜索等宽，强度项独立有间距；原生文本编辑器统一选择和滚动；弹窗统一 Standard / Expanded 尺寸；模型选择统一圆点；候选正文内部滚动；Bot 与纸本装帧预览更新。
- 定向测试 85 项退出 0；标准 verify `20261025-213354-276` 脚本 / Gradle 退出 0，340.69 秒，88 套件 / 1,006 项完整单测实际执行，失败 / 错误 / 跳过均 0，Lint 0 Error / 102 Warning，输入哈希一致；`git diff --check` 退出 0。
- Playwright 真实页面预览 15 组布局 / 17 组交互、Bot 预览四种宽度和 33 个源过渡帧检查通过，浏览器错误 0；PNG / GIF 为合成内容，元数据及源码完整文件已审核。
- 上传前完整暂存区、提交作者 / 邮箱、待推提交、PNG / GIF 内容与元数据复核；本机报告和原未跟踪内容排除。未连接设备，不声称文本拖柄、键盘、触控或动画设备验收。

## 2026-10-25 · 纸本预览按真实页面校正

- 基线 main/`48eece4`；只重做六个预览源文件和七图，更新五份维护记录。App 源码 / 当前主题 / 2.8.16/202 / Room v37 不变，无 APK 构建；原未跟踪内容保留。
- 临时方案与根因已记 UPDATE_LOG / walkthrough：删除概念目录 / 阅读页、假导航与页码，按真实首页、普通聊天、三页签对话设置复现，保留实际入口边界与编辑草稿，预览声明源码对应和示例条件。
- Playwright 15 组布局、17 组交互通过，错误 0；四个 JS node --check、git diff --check 退出 0。最终标准 verify `20261025-203849-905` 脚本 / Gradle 退出 0、13.885 秒、输入哈希一致；Android 输入未变，编译 / 88 套件 1000 单测 / Lint 分析 UP-TO-DATE，沿用上次完整执行结果，未冒充重跑。
- 完整预览与文档、七张合成图及 PNG 元数据、暂存区和待推提交 / 元数据上传前复核；内嵌默认头像与已跟踪公开资源逐字节一致，本机报告与原未跟踪素材排除。未知混淆值和平台缓存不作绝对保证。
- 主题未应用；浏览器样稿不是设备截图，不声称手机动态视觉、触控、安装或启动已验证。

## 2026-10-25 · 纸本主题预览、Bot 状态、API 配置与候选审阅（未发版）

- 基线 main/`da5e8e8`；原未跟踪内容保留。版本 2.8.16/202、Room v37 / 20 实体不变，未构建或发布 APK。
- 四套纸本交互预览独立保存，尚未应用；Bot 符号放大与暂停 / 错误状态；密钥轮询开关及缺失模型置顶 / 移除；候选正文独立滚动、固定操作、双候选切换保留草稿及全屏入口已实现。
- 临时实施方案、根因与涉及文件记于同日 walkthrough / UPDATE_LOG；本次新增 12 项既有领域测试，统一冻结验收，无并行 Gradle 验证进程。
- 最终冻结验收 `20261025-182554-240`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本 / Gradle 退出 0，294.672 秒；编译通过，88 套件 / 1000 项完整单测实际执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 102 Warning，输入前后哈希一致，`git diff --check` 退出 0。

- 本次功能提交 `86614d9f63fd9e0f94a7c6dff6eb734c87d740ad` 已推送至 main；`git push --no-follow-tags origin HEAD:main` 与 `git ls-remote origin refs/heads/main` 均退出 0，远端与本机提交一致、无待推提交。提交前完整 32 个候选文件（含七张合成预览图）及待推提交 / 元数据核查通过，未决 0；原未跟踪素材保留。本条为功能提交后的纯文档收尾，不改验收源码、不新建版本标签或 Release。
- 浏览器五种宽度、三种页面共 15 组布局检查及纸纹、放大、本地输入检查通过，错误 0；初次窄屏溢出修复后重测。七张合成预览 PNG 已检查 CRC、元数据与可见内容。
- 隐私范围包括完整候选源文件、测试、五份维护文档、预览源文件与七张图片；自动扫描结合人工复核，暂存区哈希、待推提交及维护者元数据在上传前核对，本机报告和原未跟踪内容排除。未知混淆内容及平台缓存不作保证。
- 未连接真机或模拟器；小屏 / 横屏 / 大字体、键盘及触控滚动、Bot 动态和真实接口仍须设备验收。轮询策略原本独立于完整备份，本次沿用该边界。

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

- 2026-10-19（v2.8.15/201 启动 ICU 紧急修复发布完成）：延续原 APK 构建授权，基线 main/`862c250`，原未跟踪素材保留并排除；版本 2.8.15/201，Room v37/20 实体不变。启动链 `AiAssistantApp` → `PersonalizationManager` → `ApiKeyRotationManager` 会立即编译状态正则；原 `[:(]` 与后续字符类组合在两路原生 ICU 72.1 完整编译均报 `U_REGEX_PROPERTY_SYNTAX`，原发布 APK 内也存在同一故障表达式。尚无用户设备堆栈，不把本机复现写成手机现场记录。
- 临时方案与影响面：仅把 `ApiKeyRotationManager.kt` 的字符类等价重排为 `[(:]`，保留 HTTP/中文状态识别；`NetworkAndKeyStabilityTest.kt` 增加实际三个启动正则的 ICU4J 字符集解析回归和状态格式/非 Key 错误保护回归，共两项。原生 ICU 完整编译已确认修复表达式通过。
- 升版前定向 `NetworkAndKeyStabilityTest` 的 Gradle 退出 0，48 项测试、失败/错误/跳过 0，XML 测试时间 1.755 秒、Gradle 5m7s。2.8.15/201 源码、测试和构建配置冻结后，最终验收 `20261019-232631-568` 的 `pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 脚本/Gradle 退出 0，总 463.559 秒；编译、88 套件/973 项完整单测和 Lint 均实际执行，失败/错误/跳过 0，测试任务 121.46 秒，Lint XML 0 Error/102 Warning，`inputsChangedDuringRun=false`，`git diff --check` 退出 0。随后串行独立 Release，不改冻结输入或重复完整验收。
- 本轮独立 Release `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，268.984 秒；本机元数据/全部 CRC/apksigner 核验脚本退出 0。`Echo-v2.8.15.apk` 25,406,965 字节/446 条目，2.8.15/201/com.aiassistant、min26/target34/compile34、arm64-v8a、不可 debug；SHA256 `7ded47f990e91a9824f60847ac60797c8e876585eda4b5b0fd36f046878825d4`。v2 签名证书 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f` 与 v2.8.14 和项目 JKS 一致，Android Debug 非正式生产签名，满足覆盖升级条件。
- APK 自动内容隐私扫描、完整人工差异及最终证据链均退出 0：446 条目、31,183 DEX/10,617 资源字符串；288 候选由 27 个已审精确串及 261 个完整未变条目继承，未决 0，新增 5 唯一串/6 记录全部人工读完无发现，186 图内容/尺寸/元数据一致。仅 Manifest、DEX、VCS textproto、baseline.prof 共 4 个解压条目改变，无新增/删除条目；baseline.prof 做完整字节/ASCII/UTF-16/已知私人值扫描，未作专有语义解码，不保证任意未知/加密私人值。
- 最终 DEX 专项退出 0：全部 DEX 原式 0、修复式 1，目标 `<clinit>` 准确加载修复式 1，提取表达式通过原生 ICU 72.1 完整编译及 12 项分类案例，source/APK/mapping 前后字节一致。指定目录排他复制退出 0，源/副本 SHA256 一致，副本签名退出 0；原有 211 文件（210 APK）名称、大小和 SHA256 未变，现 212 文件（211 APK），历史安装包无覆盖或删除。
- 本轮在 `app/build.gradle.kts` 升版并维护七份文档。完整候选/暂存/版本提交 10 文件隐私扫描均退出 0，89 匹配精确继承已审证据、未决 0，完整 blob 与人工报告一致，公共提交/tag 元数据及差异检查通过。版本提交 `1ae2cd4e787114910eabbf63762910145d0debc5` 与 annotated `v2.8.15` 原子推送退出 0，标签对象 `2d81373810a2f40c7ceb3fc44a9762a92caf000f`，`git ls-remote` 核验 main、标签及解引用一致。
- v2.8.15 Release 发布退出 0（Release 417475783），唯一手动附件 Echo-v2.8.15.apk（资产 656709642），25,406,965 字节，API digest/匿名下载 SHA256 均与本机一致。再次匿名校验新版成功后，仅撤下新仓库远端 v2.8.14 Release/版本标签，清理及清理后独立复核均退出 0，远端仅 v2.8.15，唯一附件和匿名哈希一致；本机历史 APK 与旧标签保留，不操作旧仓库。
- 公开说明在版本提交后保持冻结，发布后仅六份维护文档另行审核提交，不移动版本标签或重复 Gradle。不改数据库/用户数据，没有设备安装启动验收，无需卸载或清除数据；不读取历史改进归档。

- 2026-10-19（v2.8.14/200 发布）：用户明确要求构建 APK，来源为当前仓库 `5d93d8b` 与 `d99d3c3`，不从旧目录同步、不读取历史改进归档；仅递增版本配置并维护七份文档，Room v37/20 实体不变。自动时间线、多 Key 和删除/恢复/暂停修复纳入本版。既有未跟踪素材、私人配置/签名/日志/缓存和产物排除 Git，本机历史 APK 永久保留。
- 升版冻结验收 `20261019-203850-946`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存> -RerunTests` 脚本/Gradle 退出 0，总 486.819 秒；编译、88 套件/971 项完整单测与 Lint 实际执行，失败/错误/跳过 0，测试 108.85 秒，Lint 0 Error/102 Warning，`inputsChangedDuringRun=false`。`-RerunTests` 仅强制测试任务重跑；通过后仅独立 Release 构建、文档和 Git 收尾，不改生产源码或重复完整验收。
- 本轮 `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，264.873 秒；元数据/全部 CRC/apksigner 核验脚本退出 0。APK 25,406,961 字节/446 条目、2.8.14/200/com.aiassistant、min26/target34/compile34、arm64-v8a、不可 debug；SHA256 `1c43351c83ce1ec6eb956e60fc189cb317c01bc6f05c0a43b8c961d3f88c4780`。v2 签名与上版 APK/项目 JKS 一致，Android Debug 非正式生产签名。
- APK 隐私扫描/提取退出 0：31,183 个 DEX/10,617 个资源字符串，288 个候选精确继承有效基线、未决 0；新增 317 个唯一字符串/318 条记录逐项人工阅读未发现私人值。186 张图片内容/尺寸/元数据一致、变化 0；5 个变化 ZIP 条目仅产物元数据/DEX。自动/人工/基线报告 SHA 链绑定。排他复制退出 0，源副本一致，原 210 文件（209 APK）名称/大小/SHA256 均不变，现 211 文件（210 APK）。未知/混淆私人值不作绝对保证，设备及真实接口仍待验收。
- 版本 Git 核查：完整 8 个候选、暂存与提交全文隐私扫描退出 0，24 个匹配均继承已审基线、未决 0；完整 blob 与审核候选一致，公共提交/标签元数据及独立人工复核通过。版本提交 `3d20b0376575649063f1a16d46f73497c3181367` 与 annotated `v2.8.14` 推送退出 0，标签对象 `68fcb34278a5383bd97564eb8b020bf009c25c07`，`git ls-remote` 核对 main、标签对象及解引用一致。
- 公开发布：v2.8.14 Release 发布脚本退出 0，唯一手动附件为 `Echo-v2.8.14.apk`（25,406,961 字节），GitHub 摘要和匿名公开下载 SHA256 与本机一致。再次匿名下载核验成功后，仅撤下新仓库远端 v2.8.13 Release/版本标签，清理退出 0；清理后独立复核退出 0，远端 Release/版本标签仅余 v2.8.14，唯一附件与匿名下载哈希一致。本机全部历史 APK 和旧标签保留，不操作旧仓库。
- 发布后仅收尾六份维护文档，候选及后续提交/元数据另行完整隐私核查后推送，最终 main 结果在交付核验；不修改冻结公开说明、不移动版本标签、不重复 Gradle。

- 2026-10-19（删除上下文与生成状态修复，未构建 APK）：基线 main/5d93d8b，已有未跟踪素材保留并排除；仅当前仓库实现，不读取历史改进归档。删除依据当前数据库行清理投影/来源记忆，发送校验全部方向快照来源；副本映射来源，人工内容编辑解除来源。恢复输出清即时错误；暂停与完成共享保存权，旧回调 Main 重验身份，实际统计只记一次；错误/上下文横幅局部背景同步进退，停止文案统一“生成已停止”。版本 2.8.13/199、Room v37/20 实体不变，无 APK、标签或 Release 操作。
- 本轮最终冻结验收 `20261019-202502-349`：`pwsh -File scripts/verify.ps1 -GradleUserHome <本机可写缓存>` 脚本/Gradle 退出 0，总 397.657 秒；编译、88 套件/971 项完整单测及 Lint 实际执行，本轮新增 16 项，失败/错误/跳过 0，测试 109.38 秒，Lint 0 Error/102 Warning，输入哈希一致；`git diff --check` 退出 0。不并行 Gradle、不边改源码边验收；通过后仅文档和 Git，不重复 Gradle。
- 本轮隐私核查：25 个完整候选全文扫描退出 0，36 个匹配继承基线，新增未解决 0；结合新增字串、合成测试来源与文件名人工审阅。候选变化后重扫，暂存与提交继续逐 blob 对照，公共维护者元数据，仅 main 不推标签；远端实际状态在交付记录。原未跟踪素材、配置/密钥、缓存、日志和产物排除；未覆盖任意未知私人值、设备数据或平台缓存。设备动态视觉及真实厂商接口尚未验收，不以合成 HTTP 冒充。

- 2026-10-19（发布后源码，未构建 APK）：按需求精简自动增量时间线并新增多 Key 持久健康调度。来源仅当前仓库，版本 2.8.13/199、Room v37/20 实体不变；无旧目录同步，不读取历史改进归档，不构建 APK、不打标签或操作 Release。自动事件通常 20～72 字、上限 96 字，超长最多一次语义精简；UPDATE 校验目标和旧正文/分类，事实标识/问句/取消/事务保护保留。按地址与协议共享轮询、失败降权、暂时冷却与重置，全部正式/辅助/目录请求统一接线；HTTP 200 内嵌错误保留机器码，同凭据前缀别名不绕过冷却。
- 本轮验证过程：标准 verify 第一轮 `20261019-185654-340` 退出 1（938 项/8 失败），第二轮 `20261019-191425-551` 退出 1（950 项/2 失败），输入哈希均一致；共享提示预算回归、冷却后的摘要指引和过时行为断言均已修正，失败轮不计通过。最终源码冻结后再次完整执行编译/单测/Lint，不并行 Gradle、不边改源码边验收；最终结果见本轮 walkthrough.md。未扩大窗口、裁掉来源、删除测试或扩大 Lint 隔离。
- 本轮最终冻结验收 `20261019-192747-656`：标准 verify（显式指定本机可写缓存）脚本/Gradle 退出 0，总 456.501 秒；编译、88 套件/955 项完整单测和 lintDebug 实际执行，测试 139.08 秒，失败/错误/跳过 0；Lint 0 Error/102 Warning，输入哈希一致，工作区差异检查退出 0。新增 48 项领域测试；新增的 7 条偏好写入建议保留，确保同步持久化和显式保存结果，未新增 suppress 或关闭规则。通过后只改文档，不再重复 Gradle。
- 上传范围：22 个完整候选（11 主源码/6 测试/5 文档）全文扫描退出 0，98 个继承匹配精确对照、新增未解决 0；新增代码/合成测试/文档/文件名人工复核通过，新增图片/二进制为 0。候选变更后重扫，完整暂存和提交按 blob 哈希核对，公共维护者元数据及仅本轮 main 范围检查；不推标签，实际提交与远端核验在对话交付记录。原未跟踪素材与浏览器目录保留且排除，本机配置/密钥、报告、缓存与产物不提交；未知/加密私人值、设备数据和外部平台缓存不作保证。

- 2026-10-18（v2.8.13/199，APK 构建与发布完成）：用户明确要求构建 APK。版本由 2.8.12/198 递增为 2.8.13/199，Room v37/20 实体不变；标准 verify `20261018-223236-977` 退出 0，88 套件/907 项通过，Lint 0 Error/95 Warning；Release `assembleRelease --no-daemon --build-cache -g <本机可写缓存>` 退出 0，包 25,374,197 字节、446 条目、arm64-v8a，SHA256 `24DC15ED08B5128DA37EAD56822544FC00B3F4EAB8208DA38547214566FA3405`，证书与上版一致且为 Android Debug 非正式生产签名。已知 APK 隐私模式新增候选 0，图片 186 张与上版一致，排他复制到指定目录成功。提交 `18bbc99c6c53cdec5d24a666af9657a0a95cf9b5`、main、v2.8.13 标签、GitHub Release 与匿名下载复核均通过；旧 v2.8.12 Release/标签已撤下，本机历史包不删除、不覆盖。原未跟踪素材、配置、缓存、报告和构建产物排除。

- 2026-10-18（发布后源码，未构建 APK）：按用户要求修复摘要拒绝误报/误存，识别并隔离旧拒绝或纯标题摘要；新增 LT/6 按比例直接截断上下文，10%～90%/步长 5%，按最早完整轮次取整，置顶与最近一轮保留，不调用/注入摘要、不改本机聊天或覆盖位置。预览仅更新候选，超预算提示调整比例，不自动多截或回到摘要；分支继承压缩档位、轮数和比例。复用现有持久化字段，2.8.12/198、Room v37/20 实体不变。新增既有领域回归覆盖协议/正文拒绝、误判边界、失败保护、旧坏摘要重建、双协议实际截断请求、比例恢复、分支继承与 VM 预览。最终冻结验收 `20261018-213324-277` 的标准 verify（显式使用本机可写 Gradle 缓存）脚本/Gradle 退出 0，总 381.218 秒；编译与 88 套件/907 项完整单测实际执行，测试任务 102.90 秒，失败/错误/跳过 0，Lint 0 Error/95 Warning，输入哈希一致，工作区/暂存差异检查退出 0。前两轮虽通过，实质补修后均重新冻结验收；通过后仅文档和 Git 收尾，不构建 APK、不升版或操作 Release。完整 23 个候选（10 主源码/8 测试/5 文档）逐 blob 扫描退出 0，49 个模式候选均继承基线、无新增，全部新增字串、文件名/URL 与合成夹具人工复核通过；文档补齐后重扫，提交后核对 blob、公共元数据和本轮待推提交，仅推 main。原未跟踪素材、配置/密钥、缓存、报告与构建产物排除，模式扫描不能保证任意未知或加密私人值，设备数据与平台缓存不在范围；远端实际结果见交付。

- 2026-10-18（v2.8.12/198，构建与发布核验完成）：按用户要求新增默认关闭的“输入注入回复”，前台继续显示 P 和 A，后台保存 A + 两个换行 + P 后发送用户自定义 T；不添加固定模板、标题或标签。显示/模型正文及关联分别持久化，重试/重生不重复，版本/编辑/删除同步、分支和备份 ID 映射纳入验证。编辑正文保留摘要正文/水位/更新时间，主动重压缩或生成摘要才依据编辑后原文重建，失败/取消/并发修改保留旧摘要。本版纳入此前 bot 放大、时间线开关/紧凑与凝练提取，以及摘要参数/预算/解析/紧凑二次缩短修复。来源仅当前 chat-Echo，无旧目录同步，不读取 APP改进；Room v37/20 实体，显式 v36→v37 迁移默认关闭新功能。冻结验收 `20261018-184947-493` 的标准 verify（指定本机可写缓存）脚本/Gradle 退出 0，总 417.623 秒；编译与 88 套件/878 项完整单测实际 EXECUTED，失败/错误/跳过 0，测试任务 108.55 秒，Lint 0 Error/95 Warning，`inputsChangedDuringRun=false`，差异检查退出 0。首轮 875 项有 6 项失败，检索参数、摘要增量边界与夹具问题修正后重新冻结验收，失败轮不计通过。通过后仅文档和发布收尾，不重复全量验收。原未跟踪素材、本机配置/签名/缓存/报告/产物排除提交；每次候选变化后复核完整内容与公共元数据。历史 APK 永久保留，非正式生产签名；设备与真实接口仍未验收，不能宣称用户原 HTTP 500 已现场修复。
- 本机构建与产物：`assembleRelease --no-daemon --build-cache` 退出 0，277.624 秒，Echo-v2.8.12.apk 为 25,357,813 字节/446 ZIP 条目且全 CRC 通过，com.aiassistant、2.8.12/198、min26/target34/compile34、arm64-v8a、非 debuggable。SHA256 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`；v2 签名核验 0，实际项目证书、上版和 APK 一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug 非正式生产签名。隐私核验 0：30,889 DEX/10,617 资源字符串、186 图片元数据及图片与上版逐字节一致性检查；288 模式候选精确继承基线，未解决 0；新增 153 唯一字符串（154 处/9,868 字符）逐条全文人工审读并核对 UTF-8/原始字节哈希，问题 0。指定目录排他复制 0，源副本一致，旧 208 文件（207 APK）名称/大小/哈希不变，现 209 文件（208 APK）。版本提交前，25 个完整暂存 blob（1,623,735 字节）自动扫描退出 0，18 个源码候选和 7 份文档人工复核通过；文档共 323,724 字节。提交扫描退出 0，25 个完整 blob 与审后暂存区哈希全部一致，作者、提交者与标签创建者均为已核验的公共维护者身份，元数据核验退出 0。 版本提交 `feee7ed59e173172e4db81540ee2042b455450c0` 与 annotated `v2.8.12` 推送退出 0，标签对象 `053d66562692d6bd14920cccd1ae67f237726a98`，`git ls-remote` 确认 main、标签对象及解引用一致。v2.8.12 Release 发布退出 0，唯一附件为 `Echo-v2.8.12.apk`；GitHub 资产 SHA256 与匿名公开下载均为 `d2d878ccc9d17f7cd92af7c9dca6c8fe1c7baf03deb58dec7854493a3a3ce0d7`，与本机一致。旧版处理退出 0，并在处理后再次匿名下载复验通过；仅撤下该新仓库远端 v2.8.11 Release/版本标签，远端仅保留 v2.8.12，本机旧标签和全部历史 APK 保留。 此后只收尾维护文档，文档候选与提交另行隐私核查后推送；不移动版本标签，最终 main 文档提交及远端一致性在交付时单独报告。模式扫描不保证覆盖任意未知或加密私人值，设备数据和平台缓存不在审核范围。

- 2026-10-18（发布后源码，未构建 APK）：复核 600～2000 轮摘要持续失败后，新增真实 4K 小窗口回归，确认首轮完整摘要超过保存预算时原实现会在发送二次缩短请求前因完整模板挤占窗口而本地失败（红测：应发 2 次、实发 1 次）。修复 `AiRepository` 使用紧凑二次语义缩短提示，要求保留事实、时间/因果、约束、标识和未决事项，并验证第二次 HTTP 请求、完整首轮正文、远端结果逐字保存、覆盖水位推进和原文不变。当前源码仍为 2.8.11/197、Room v36/20 实体；已发布 APK 不含本轮或上一轮摘要请求修复。源码冻结后的 `pwsh -File scripts/verify.ps1 -GradleUserHome app/.gradle-home` 记录 `20261018-160515-005`，Gradle/脚本退出 0，总 478.904 秒；86 套件/840 项单测实际执行，失败、错误、跳过均为 0；编译通过，Lint 0 Error/95 Warning，输入哈希一致；`git diff --check` 退出 0。未构建 APK、未升版、未打标签或操作 Release；真实模型和设备仍待验收。原未跟踪素材、构建缓存、报告、私有配置排除；完整暂存区和待推送内容按本文件隐私清单复核后再提交。

- 2026-10-18（发布后源码，未构建 APK）：按“普通聊天正常、压缩始终失败”修复摘要参数、推理预算、自定义路径和正文/思考解析；撤除双空响应本地抽取成功路径，保留原文、旧摘要与覆盖水位保护。直接使用当前仓库，不读取 APP改进；版本 2.8.11/197、Room v36/20 实体不变。最终冻结后执行 `pwsh -File scripts/verify.ps1`（本机可写 Gradle 缓存），记录 `20261018-152032-693`，Gradle/脚本退出 0，总 377.727 秒；86 套件/839 项单测实际执行，失败、错误、跳过均为 0，测试任务 102.06 秒；编译与 Lint 分析通过，Lint XML 为 0 Error/95 Warning，输入前后哈希一致（inputsChangedDuringRun=false）。首轮通过后补修最低支持档位，最终轮对应补修后冻结输入；git diff --check 退出 0。5 类模型×双协议严格 HTTP 回归验证正确远端摘要保存和后续注入，不等同真实模型验收。只提交本轮 14 个源码/测试文件与维护文档，完整暂存、待推提交/元数据的隐私核验及 Git 实际结果见交付报告；原未跟踪素材、私人配置、日志/缓存/产物排除。未构建 APK、升版、打标签或操作 Release，现有 APK 不含本轮及上一轮源码改动。未知私人值和平台缓存不作模式扫描保证。

- 2026-10-18（v2.8.11/197）：修复摘要重试、短请求、判空网关兼容、失败后正常发送与凝练事件提炼；本仓库直接开发，Room v35/20 实体不变，原未跟踪素材排除。2026-10-18 最终冻结后的 `pwsh -File scripts/verify.ps1`（本机可写 Gradle 缓存）与 Gradle 均退出 0，总 165.969 秒。85 套件/815 项完整单测实际执行且全部通过，失败/错误/跳过 0，测试 89.92 秒；Lint XML 为 0 Error/95 Warning。保留正常增量结果：编译与主 Lint 为 UP-TO-DATE，单测及单测 Lint 分析实际执行；输入前后哈希一致，git diff --check 退出 0。其后没有修改源码、测试或构建配置。购物全流程与备用 Key 两项定向回归退出 0，约 1 分 27 秒。 `assembleRelease --no-daemon` 退出 0，耗时 252.597 秒；aapt、apksigner、ZIP 与哈希核验均退出 0。`Echo-v2.8.11.apk` 为 25,341,429 字节、446 个 ZIP 条目，com.aiassistant、2.8.11/197、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非 debuggable；SHA256 `ea6a259e7361f601c5dac355a78dcb770de167e836cddf7bae3480208b7b0a4e`。v2 签名验证通过，实际项目签名文件的证书与 APK 及 v2.8.10 一致，证书 SHA256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，Android Debug **非正式生产签名**。 APK 内容核查退出 0：446 个 ZIP 条目全部通过 CRC，检查 30,797 个 DEX 字符串、10,617 个 AXML/ARSC 字符串、186 张图片的元数据、签名块与证书，并进行已知私人值全字节匹配；95 个新增唯一字符串逐项全文人工复核，未发现私人内容。288 个模式候选均按精确值继承已审基线，未解决项 0；图片均与上版逐字节一致。自动扫描结合人工审核，不能保证识别任意未知或加密私人值，设备数据与外部平台缓存不在核验范围。 指定发布目录排他复制及源/副本 SHA256 核验退出 0；原 207 个历史文件（206 个 APK）的名称、大小和哈希全部不变，现 208 个文件。没有覆盖或删除历史安装包。 发布核验（2026-10-18）：完整工作区、暂存和提交三阶段隐私核查均退出 0；19 个暂存文件与提交的完整 blob 哈希一致，公共作者/提交者及标签元数据通过复核。版本提交 `79507ce2d9454ff4676bafa85f44e6eda61f9503` 与 annotated `v2.8.11` 已原子推送，退出 0；标签对象 `16aca374d3d6972e63973ccdb58d7a30f7dc8bc8`，`git ls-remote` 核对 main 与标签解引用均指向版本提交。v2.8.11 Release 只包含 Echo-v2.8.11.apk（资产 651450122），上传 digest 与匿名公开下载 SHA256 均与本机一致，发布辅助程序退出 0。随后独立再次匿名下载核验成功，旧版处理退出 0，仅撤下新仓库 v2.8.10 Release/远端版本标签，当前仅保留 v2.8.11；本机全部历史 APK 和本机标签保留，不操作旧仓库。发布后维护记录另行审核提交，不改公开发布正文、不移动版本标签，不重复 Gradle。 设备和真实模型效果未验收。

- 2026-10-18（v2.8.10/196 发布完成；10 月 17 日构建验收）：用户明确要求构建 APK。以 main 的 e93c6a6 为来源，一并纳入此前 e02ae35 的时间线、设定、分支与创作重构；仅升版与整理发布文档，Room v35/20 实体不变。来源直接在当前仓库，无外部同步，不读取 APP改进，原未跟踪素材保留并排除上传。2026-10-17 升版后冻结验收的标准 verify 与 Gradle 均退出0，总410.969秒；compileDebugKotlin、完整testDebugUnitTest和lintDebug均EXECUTED，85套件/797项全通过，失败/错误/跳过0，测试77.333秒，Lint XML 0 Error/95 Warning，输入哈希一致（inputsChangedDuringRun=false），git diff --check退出0。assembleRelease --no-daemon退出0，274.010秒；aapt/apksigner/ZIP/哈希核验均退出0，APK25,341,425字节/446条目、2.8.10/196、minSdk26/targetSdk34/compileSdk34、arm64-v8a、非debuggable。SHA256 f8e991533ae2199abc9e80912ce240e1e190484361726c75c7faa078217417b1；v2签名证书与2.8.9一致，Android Debug非正式生产签名。内容隐私审核退出0：446条目CRC、30,733个DEX字符串、10,617个AXML/ARSC字符串、186张图片元数据及签名块/证书/已知私人值全字节已核查，295个新增唯一字符串逐项人工复核，无发现、未解决0；3候选为标准Android资源命名空间并精确限定，186张图片字节未变。指定发布目录排他复制退出0，源/副本SHA256一致；原206个历史文件（205个APK）的名称/大小/哈希均不变，现207个文件。不改源码或重复完整验收。2026-10-18 完整版本候选工作区/暂存/提交三阶段审核均退出0，暂存与提交的8个完整blob哈希一致，公共提交与标签元数据核验退出0；版本提交5b344bf与annotated v2.8.10原子推送退出0，ls-remote确认main与标签解引用一致。唯一Echo-v2.8.10.apk附件上传digest及匿名公开下载SHA256均与本机一致；首次辅助程序因草稿临时URL检查退出1，仅修本机忽略程序并复核同一草稿/资产/说明后重试退出0，无重复上传/覆盖。独立再次下载核验成功后，清理退出0，仅撤下新仓库旧v2.8.9 Release/远端版本标签，当前仅保留v2.8.10；本机历史APK和本机标签保留，未操作旧仓库。公开发布说明保持版本标签/Release正文一致；发布后六份文档另行核查提交，不移动版本标签，不重复Gradle。设备与真实模型验收未执行。

- 2026-10-17（2.8.9/195之后源码，未构建APK）：按约2000轮普通会话实际失败反馈修复确认后不执行摘要、增量占用回计全历史、原文保留与摘要边界耦合，以及确认/取消/发送和陈旧设置保存竞态。当前API/模型窗口、超限只收紧和复制边界映射同步修正；普通对话与创作共用，旧消息/备份兼容，Room35/20实体和版本保持。新增15项真实VM/Room/本机HTTP及规划器回归。首轮标准verify退出1：编译通过，85套件/797项、2失败、错误/跳过0，总448.971秒、测试60.00秒，输入哈希一致、最终Lint报告任务未完成；修正空水线默认值和连续真实发送改变轮次的测试前提，生产源码未因此修改。重新冻结后标准verify退出0：编译检查通过、85套件/797项完整单测重新执行并全通过，失败/错误/跳过0，Lint 0 Error/95 Warning，输入前后哈希一致，总187.437秒、测试67.379秒，保留正常增量结果。2000轮双协议逐档实际HTTP、增量占用、复制/跨配置窗口、失败/取消及回退通过，通过后仅文档/提交收尾，不重复Gradle。不读取APP改进、不构建APK，原未跟踪素材和本机私有文件排除；12个完整候选（7 Kotlin/5 Markdown）敏感模式扫描退出0，结合全文差异、合成语料与URL人工复核无发现，精确本机核查记录不提交。公共元数据已核对，暂存/提交后继续核验完整哈希；仅推main，不打标签或上传Release。git diff --check退出0，远端结果见交付核验；未知私人值和平台缓存不作模式扫描保证。

- 2026-10-17（2.8.9/195之后源码，未构建APK）：按用户要求重构普通/创作时间线与设定，修复分支长按及创作导入、档案维护和保存恢复。只用当前仓库，不读取APP改进，原未跟踪素材排除；版本与Room35/20实体不变。首轮标准verify退出1：编译通过，85套件/777项、3失败、错误/跳过0，总399.508秒，测试61.42秒，最终Lint报告未完成。修正后第二轮退出0：85套件/779项全通过、Lint 0 Error/95 Warning，输入哈希一致，总556.707秒、测试75.288秒。交叉复核又发现新请求格式校验与旧宽容parser脱节，补充严格JSON类型、精确整数、设定目标与真实入口失败不推进回归，随后重新冻结验收。最终标准verify退出0：编译、85套件/782项完整单测与Lint均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning，源码输入前后哈希一致，总549.268秒、测试67.068秒。本次新增40项领域测试；通过后仅文档与提交收尾，不重复Gradle。34个完整候选敏感模式扫描退出0，全文/文件名/合成语料/URL人工复核无发现，公共维护者元数据已核对；暂存与提交哈希继续核验，排除原未跟踪素材及所有本机私有文件，未知私人值和平台缓存不作保证。git diff --check退出0，远端实际结果以交付核验为准；不打标签/上传Release。

- 2026-10-17（v2.8.9/195）：按用户要求完善上下文压缩并构建APK，来源仅当前仓库50ee98b；不读取APP改进、不同步旧项目，原未跟踪素材不纳入提交。统一预算/所选模型窗口、完整轮次与真实顺序覆盖、L1先修剪、L3/L4的4/1轮与摘要、动态分块、一次语义缩短、无标点末行、锁内更前沿覆盖与取消/立即压缩。Room v35/20实体不变，冻结源码后标准verify一次验收，之后独立Release构建；最终源码结果见下方，APK/隐私/远端状态按实际完成情况补记。
- 首次verify退出1：新增测试断言的字符串插值缺花括号，生产编译通过但测试未执行、最终Lint报告未完成，342.688秒；进程结束后只修该断言并重新冻结完整验收，失败轮不记通过。
- 第二次verify退出1，85套件/742项、3失败、错误/跳过0、138.980秒；修正新增测试对初始化模型回填/发送新增回复/分片包装的假设，并保留转录首尾空白，再次冻结全量验收，不以失败或旧XML冒充通过。
- 最终标准verify退出0：编译、85套件/742项完整单测与Lint均实际执行，失败/错误/跳过0、Lint 0 Error/95 Warning、输入哈希一致，总326.197秒/测试48.09秒。git diff --check退出0，新增21项领域回归；通过后生产源码冻结，只构建和文档收尾，不重复Gradle验收。
- assembleRelease --no-daemon（本机可写缓存）退出0，233.936秒；aapt/apksigner退出0。APK为Echo-v2.8.9.apk，25,325,041字节，com.aiassistant、2.8.9/195、min26/target34、arm64-v8a、非debuggable；SHA256 F479359EB8251CC0B30A5F898F811E36860E11C22A4977C4A0EE612C7A28D72F。v2签名验证通过，证书与2.8.8一致，Android Debug非正式生产签名。
- 产物核查退出0：446个ZIP条目路径/解压CRC、30,954个实际DEX字符串、UTF-16资源与已知本机私人路径均检查；9个候选逐项核实为官方依赖构建元数据、版本或公开证书，精确限定条目/内容哈希，不宽泛忽略。新增44个字符串逐条人工核对为代码类型、预算字段、版本、通用提示和状态文字，无新增URL或发现的用户私人值。排他复制及源/副本SHA256一致性退出0，既有204个历史APK逐一核对大小/哈希均未变；不覆盖或删除本机历史包。
- 上传前已核查21个完整候选文件，自动扫描退出0，结合全部新增文字、文件名、合成测试和公共URL人工复核；原未跟踪素材、配置/签名、私有审计、日志/缓存/构建产物排除，提交与标签采用公共维护者身份。最终暂存和待推提交继续对照完整文件哈希核查；未知/加密内容、设备数据与外部平台缓存不在模式扫描保证范围。
- 远端发布核验：代码提交f7243d7，main与v2.8.9推送均退出0，ls-remote确认main和版本标签解引用指向一致；完整21文件哈希与公共提交/标签元数据审查退出0。GitHub Release仅含Echo-v2.8.9.apk，上传digest与公开下载SHA256均与本机一致，发布脚本退出0；再次公开下载核验后，仅撤下新仓库旧v2.8.8 Release和远端版本标签，清理脚本最终退出0，API确认仅余v2.8.9。本机历史包及本机标签保留，未操作旧仓库。独立远端核验和清理首次分别遇SSL握手失败，重试成功，未将失败轮声称为成功；文档收尾另行提交并核验，不移动发布标签，不重复Gradle。

- 2026-10-17（v2.8.8/194）：用户要求构建APK，直接使用本仓库748f8c0，无外部同步、不读取APP改进。递增版本后冻结源码，以标准verify一次验收，再单独Release构建；核查版本/架构/签名/全部APK条目与隐私后排他复制到指定目录，不覆盖/删除本机历史包。七款Bot及最新极简状态符号/待机下视纳入本版，新主题和中间稿仅预览，Room v35/20实体不变。项目keystore与2.8.7证书预检一致，非正式生产签名；原有未跟踪素材、本机配置/签名/日志/缓存/产物排除上传。无设备安装/启动/完整页面/帧率验收。
- 2.8.8冻结源码verify退出0：编译、85套件/721项完整单测和Lint实际执行，失败/错误/跳过0、Lint 0 Error/95 Warning、输入哈希一致，总517.497秒、测试64.80秒；差异检查退出0。验证通过后仅构建/文档收尾，不改生产源码、不重复全量验收。
- Release构建退出0（6分6秒），aapt/apksigner、446条目路径/CRC/解压数据与实际UTF-16核查、排他复制/副本SHA256最终退出0。APK25,325,037字节，SHA256 B2A3B9D43B056637001B2F8C2B0DE2E5E4A31D29B3BC904C3AED9D028ACC4AB7；2.8.8/194、API26–34、arm64-v8a、非debuggable，与2.8.7同证书、非正式生产签名。初筛退出1且未复制，路径与4个短邮箱候选经精确DEX结构/原始官方AAR哈希确认误报，保留检测后重扫通过，不广泛忽略。只新增指定名称APK，无历史包覆盖/删除。
- 上传前完整8文件已知敏感模式扫描退出0，结合新增内容/公共URL人工核对；此前8提交/40文件与7PNG/3GIF可见内容/元数据及公共身份已独立复核。收尾后重扫并对照提交/标签完整文件SHA256和元数据，仅推main及新v2.8.8；原未跟踪素材、配置/签名/私有审计/日志/缓存/构建产物排除。未知/加密内容、设备与外部平台缓存不在保证范围，远端结果以实际核验为准。
- 远端发布：代码5cee2b8，main和v2.8.8推送退出0，ls-remote核对一致；提交/标签元数据及8个完整文件哈希审查退出0。GitHub唯一APK上传digest与公开下载SHA256匹配，发布脚本退出0；确认新包可下载后仅撤下新仓库旧2.8.7 Release/远端版本标签，本机历史包/标签保留。发布结果文档单独提交，候选变化后再次完整隐私/哈希核验，不移动版本标签、不重复Gradle。

- 本次待机补充：显式idle双眼1.2秒内共同向下看，保留眼形/宽高/身体，完成后平滑进入、历史默认正视、减弱静态下看、取消沿用原过渡；网页与生产采样同步，实际三款待机早图已查看，既有领域测试扩展下看/历史/完成/取消/减弱断言，不新增临时测试套件。
- 最终网页30布局、539周期时点、741,825轮身体描边/2,296,875轮符号间距和111项待机眼位断言通过，无重叠/越界/运行错误/外部请求。四连续态真实走时、暂停、减弱、8次快切、有限完成和无JS基础连接通过；36项CSS透明度对照误差约3.75e-7。重导总览1120×1234、101,534字节与29.5秒GIF（920×520、354源帧/329编码帧、7,105,818字节），总览、真实待机早图和最终接触表已查看。
- 最终统一scripts/verify.ps1退出0：编译、85套件/721项完整单测和Lint分析/校验均实际执行，失败/错误/跳过0，Lint 0 Error/95 Warning、输入哈希一致，总488.501秒/测试74.51秒。生产Canvas480帧及新明暗图集核对通过，三款渐进下看与右上符号完整；差异检查退出0。根AGENTS/PROJECT同步事实，之后只收尾文档，不再重复Gradle。未进行设备安装/完整页面/实时帧率验收。
- 最终12个完整暂存候选敏感模式扫描退出0，结合新增内容、9处公共URL/协议/保留测试地址和图像人工复核，无私人值；PNG仅必要块、GIF329帧/29.5秒仅循环块，无注释/私有块/尾随。收尾后重扫并核对提交文件SHA256、公共维护者元数据，仅本次main提交，无标签/Release；原有未跟踪素材、本机配置/签名/日志/图集/构建产物排除。未知私人值与外部平台缓存不作保证，远端结果以交付核验为准。
- 2026-10-17：状态符号放大减速后，用户继续要求全部统一右上、连接信号向右上发出、思考/待机有明显动态。最终语义组为斜向连接弧、逐尾泡接主泡并漂移成长、三点对话泡、斜上成长的Z和一次闪星，周期6/6.4/5.6/7秒；符号采样、生产Canvas、既有领域测试与v4预览同步，身体/自然眼/生命周期保持。中间输入验收曾退出0（85套件/721项、Lint 0/95、378.809秒），随后右上微幅版验收按反馈Ctrl+C中止退出1，无最终结果，确认无Gradle Java进程才改代码；最终冻结后重新完整验收，不能沿用中间通过结果。评审网页默认完整播放且保留系统/减弱，应用仍遵循系统减弱。版本2.8.7/193、Room v35（20实体）不变，未构建APK、不升版/建标签/操作Release，不读取APP改进，原有未跟踪素材排除。

- 2026-10-17：三款极简Bot加入独立外部状态符号：连接信号弧、思考泡泡、输出节奏线、完成一次闪星、待机上浮Z。保持身体/自然双眼，通过纯采样与分层绘制同步原生/v4网页，最新助手和设置单预览显式授权待机，历史/失败/待选/缩略图不常驻运动。冻结源码后统一验收，原未跟踪素材排除，不读取APP改进；版本2.8.7/193、Room v35（20实体）不变，未要求APK，不打包/升版/建标签/操作Release。
- 网页15布局、135姿态、45边界时点与51,597符号描边点通过，26/32/48px完整，五状态均有连续符号变化；暂停、减弱、有限完成、跨状态淡出入及无JS基础连接播放通过，0页面错误/远程请求。原生最新助手完成后进入待机，网页手动完成保持有限演示，连续演示按序转待机。
- 新总览1120×1234、20秒连续GIF920×520已替换，300源帧/292编码帧、6,257,937字节，五状态接触表与窄屏/深色实际看图。16个完整暂存候选敏感模式扫描退出0，结合新增字串、10处公共URL/协议/保留地址及图像人工核查；PNG/GIF仅必要图像/循环块，无注释/尾随字节，未发现私人值。候选变更后重扫，提交后核对文件SHA256与公共维护者元数据；本机配置/日志/图集/构建输出及既有未跟踪素材不提交，未知私人值与外部平台缓存不作保证。
- 最终scripts/verify.ps1退出0，真实执行编译、85套件/720项完整单测及Lint，失败/错误/跳过0，Lint 0 Error/95 Warning；源码前后哈希一致，总339.596秒、测试48.94秒，工作区/暂存差异检查退出0。新增5项领域测试，既有Native方法扩展480帧，符号自身像素变化/覆盖、双眼可见性与边缘检查通过；新明暗1024×1920图集人工查看符号与身体分离完整。无设备安装/完整Compose或实时节奏验收。根AGENTS/PROJECT同步最新事实，通过后仅文档收尾不重复Gradle。

- 2026-10-16：根据实际预览反馈，将扁扁身体88×53增高为86×64，原生静止姿态与v4网页静态/动态绘制同步，重新生成总览和连续GIF；眼睛、动作、圆圆与方方保留。版本2.8.7/193、Room v35（20实体）不变，未构建APK；源码冻结后统一验收，既有未跟踪素材排除，不读取APP改进。
- 网页本轮6个布局组合、35个边界时点、105个姿态及26/32/48px检查通过，无页面错误；暂停、有限完成与无JS基础播放通过。新总览和16秒GIF均已替换，GIF212编码帧/240源帧、4,498,937字节。明暗原生关键帧图集人工查看无裁切且双眼自然；不冒充设备验收。
- 最终scripts/verify.ps1退出0，真实执行编译、85套件/715项单测与Lint，失败/错误/跳过0，Lint 0 Error/95 Warning；输入前后哈希一致，总361.414秒、测试57.62秒。工作区/暂存差异检查退出0，根AGENTS与PROJECT同步最新结果，文档收尾不重复Gradle。
- 本轮9个完整暂存文件的已知敏感模式扫描退出0，结合新增字串、4处公开URL/协议文本、图片内容/元数据人工核查；PNG/GIF仅必要图像/循环块，无注释或尾随字节，未发现私人值。候选变动后重扫，提交后核对文件SHA256与公共维护者元数据；仅本次main提交，既有未跟踪素材、本机配置/日志/图集/构建产物排除。外部平台缓存与未知私人值不作保证，远端实际结果以交付核验为准。

- 2026-10-16：三款极简 Bot 原生接入（未发版）。沿用用户认可的圆/方方向，新增扁扁88×53；用户实际查看后否决长短眼/笑眼，最终恢复自然同形胶囊双眼，通过共同视线、体态和节奏区分状态。原生Canvas、纯运动控制器、外观偏好/设置和对应领域测试一并实现，设置关闭模型头像后可自由选择三款；普通与创作共用，旧id/默认头像保留。design/bot-motion-v4同轨迹HTML、总览、GIF供比较，主题继续仅预览。版本2.8.7/193、Room v35（20实体）不变，未要求APK，未打包/升版/建标签/更新Release。更新仅当前仓库，原未跟踪素材排除，不读取APP改进；冻结验收、隐私核查与远端实际结果补充在本条下方。
- 首轮verify退出1，715项有1项精确像素断言失败，714通过、错误/跳过0；编译和Lint分析执行、最终Lint报告未完成。小尺寸像素测量改为双眼分别进行覆盖率/面积/峰值检查，保留失败图，随后按用户最新反馈重做自然眼形与状态语义测试；最终源码将冻结后重新统一验收，不将旧视觉和失败输入当作通过。
- 最终自然版网页定向15组布局与1,515姿态样本通过，1120/390/320px及26/32/48尺寸无溢出/裁切，两眼同形同高；播放/暂停/减弱/有限完成/重播通过，无运行错误或外部请求。原配色未改，24组对比眼/身体最低4.000:1、身体/舞台最低3.084:1。新16秒GIF由240真实源帧生成，212编码帧，已替换旧表情版，PNG/多状态接触表人工检视完成，JS语法/差异检查退出0。浏览器样稿不等同Android设置页面/真机视觉验收。
- 最终冻结验收scripts/verify.ps1退出0，真实执行compileDebugKotlin、85套件/715项testDebugUnitTest及lintDebug，失败/错误/跳过0，Lint 0 Error/95 Warning。输入前后哈希一致，总540.080秒、测试64.76秒；差异与暂存差异检查退出0。Native生产Canvas384帧验证通过，明暗128px图集人工审看，26dp像素有双眼独立可见性约束；没有设备安装/完整Compose界面验收。根AGENTS与PROJECT同步715项事实；通过后仅改文档不重跑Gradle。
- 隐私核查15个完整暂存候选模式扫描退出0、无私人值命中，结合新增字串/文件名/9处URL协议文本与图片可见内容人工复核；唯一初筛误报是Kotlin标签接收器，精确核实后排除。PNG仅IHDR/IDAT/IEND；GIF212帧/16000ms，仅图像/帧控制/NETSCAPE2.0，无注释/纯文本/私有块/尾随字节。既有未跟踪素材、附件、配置/签名/日志/Native图集和构建输出不提交；公共维护者元数据，仅main无新标签/Release，提交后核验审核文件哈希及全部待推提交。记录补充后再扫描，远端实际状态在交付报告核验；未覆盖未知私人值、外部平台缓存或历史清除。

- 2026-10-16：方圆极简Bot与HTML播放修复（仅预览）。新增design/bot-motion-v3的单文件HTML、总览和20.4秒同屏GIF；自行绘制纯色身体/双眼及连续CSS动作，参考Grok Bot公开展示与Bloub运动方法，不引入其素材、轮廓路径或逐帧测量数据。上一版只修复system/full/reduced状态显示、明确播放入口和导出时钟恢复，9条恢复路径通过。
- 范围：仅预览与5份维护文档，Android、主题、偏好、Room、构建输入不改，版本2.8.7/193与v35不变。不读APP改进，原未跟踪素材保留并排除；未要求APK，未构建、升版、打标签或更改Release，不重复启动Android Gradle。已执行新旧JavaScript语法、单文件资源/内联CSS一致性、git差异检查，退出0。408个实际SVG/CSS采样帧合成GIF，355编码帧/20400ms，人工检图完成。HTTP普通浏览器不冒充IAB/file或Android安装验收。
- 最终验证：87个布局/显示/状态组合、160张状态内实际截图、暂停/减弱/系统覆盖/招呼恢复通过。96项配色复验全通过（文字最低5.852:1，Bot/眼睛最低3.084:1），初次暗蓝2.576:1已修正；JavaScript禁用时两款各4张实时截图均不同，证明基础CSS动画仍播。无页面错误或外部请求；390/320速度控件整体换行补查通过，桌面/移动/深色/总览人工复核。无法直接观察IAB/file，无头浏览器也未真实触发hidden，因此不声称其验收通过。
- 隐私核查：10个完整暂存候选模式扫描退出0、无命中，结合人工复核全部文件、URL、文件名与PNG/GIF可见内容及元数据；PNG仅IHDR/IDAT/IEND，GIF355帧/20400ms、NETSCAPE2.0循环块，无注释/纯文本/私有块/尾随字节。仅自行绘制图案与合成示例，不提交用户附件、真实数据、既有未跟踪素材或本机配置/签名/日志；公开维护者身份，提交内容与审核哈希核验后仅推main、不建标签。候选变动后重查，未覆盖外部平台缓存或设备数据；远端实际结果以交付为准。

- 2026-10-16：四款连续动作Bot候选（仅预览）。本轮只修改设计预览与维护文档，不修改Android/Kotlin/偏好/数据库/构建脚本，也不替换已接入源码的上一轮标识。五套主题保持仅预览，用户未选定Bot候选；版本2.8.7/193、Room v35（20实体）不变。未要求APK，未构建/升版/建标签/更新Release。原Android源码705项测试的已验证输入未改，本轮不重复启动Gradle；浏览器结果不冒充Android设备验收。更新来源仅当前仓库，不读取APP改进；原未跟踪素材保留、不纳入提交。
- 实施：新增design/bot-motion-v2的index.html、studio.css、studio.js、rigs.js及浏览器导出的总览PNG/连续动作GIF。普通classic脚本支持本地直接打开，无依赖或网络资源。完整演出与单状态播放、暂停/重播/慢放、视线跟随、点击打招呼、26/32/48px实际身份位置、单色/双色、浅深/白黑及系统/手动减弱动态可交互。状态目标300ms混合；完成使用独立时钟，包含预备/主动作/跟随收势，取消转为中性，不循环庆祝。暂停后选状态直接显示对应静姿。后台停止帧调度，恢复不累计补跳。
- 验证：最终浏览器验收：576个布局/显示/角色/状态组合通过，覆盖1366/390/320px，横向溢出、控件裁切、运行错误、外部请求均0；54组文字配色最低4.761:1。16条角色×状态轨迹各抽16个时刻，均有16张不同实际Canvas帧；每条至少5个身体/附肢与2个眼神/口型通道变化。2560帧级数值/边界检查、80个减弱动态静姿和144次完成中断连续性复验通过。完整演出、键盘、取消、暂停/减弱时停止帧调度通过。首轮发现暂停切状态姿态未更新和完成中断局部瞬跳，分别以暂停静姿及统一完成时钟修复后通过；不隐藏首轮问题。
- 导出与验证边界：JavaScript语法与git差异检查退出0。最终244帧、15.25秒、840×361的GIF由Chromium逐帧渲染原创Canvas后合成，不是四张静态表情轮播；总览PNG已人工检图。未重复执行未变更Android源码的Gradle检查，不把上轮705项单测说成本轮重跑。

- 隐私核查：本轮12个完整暂存候选（预览源码、5份维护文档、旧预览入口、PNG和GIF）已知隐私模式扫描退出0、无命中，结合人工审阅字串/URL/文件名及图片可见内容。PNG仅IHDR/IDAT/IEND；GIF为244帧、15.25秒，仅含必要图像/帧控制与NETSCAPE2.0循环块，无注释/纯文本/私有应用块/尾随字节。仅原创图案与合成对话，无用户附件、真实数据或私人接口；官方研究链接已复核。既有未跟踪素材、浏览器输出、SDK/签名、缓存及构建产物均不提交，采用公共维护者身份；提交后对照完整内容哈希清单核对，只推本轮提交、不新增标签。自动模式扫描不能识别所有未知私人值，未核查平台缓存或设备数据，不声称清除历史对象；远端实际结果以交付为准。

- 2026-10-16（新主题与Bot，未发版）：本轮未要求构建APK，版本保持2.8.7/193、Room v35（20实体）不变；已发布的Echo-v2.8.7.apk不包含本轮Bot源码修改。未构建、未新建标签或更新Release。本轮不读取APP改进目录，更新来源仅当前仓库，原未跟踪素材保留。
- 实现与影响：保留装帧，移除旧目录中讯号/浮岛的HTML、CSS、JS模板与总览图内容。新候选瓷光、字场、映夜、织页、游园分别设计首页、对话和设置，增加搜索/筛选、导航、阅读与状态交互；仅预览，不接入Android主题。新增圆豆/方糖/团子/小方四款Canvas线条Bot，与原四款几何标识并存，头像默认显示。连接交替亮眼、思考抬眼轻偏头、输出口型/耳线轻摆，正常完成一次点头微笑后静止；失败、暂停和待选中性，历史挂载不自动播放。设置提供四状态预览，遵循系统减弱动态。
- 验证：`pwsh -File scripts/verify.ps1`（指定本机可写Gradle缓存）退出0；源码冻结后真实执行编译、85套件/705项单测和Lint，失败/错误/跳过均0，Lint 0 Error/95 Warning。输入前后哈希一致，联合368.052秒，单测任务57.57秒；差异检查退出0。新增两项领域回归覆盖完成只播一次、历史挂载、停止/失败、等待选择及原id重生成。
- 设计验证：浏览器验收：五套新主题792个布局组合、216组前景/背景对（最低4.692:1）；Bot 288组合、36组颜色对（最低5.661:1）；保留的装帧96组合。横向溢出、按钮裁切和运行错误均0；新主题与Bot无外部请求，交互与减弱动态检查通过，JavaScript语法检查退出0。字场阅读收紧间距后另测420/390，三个状态按钮完整位于输入区上方；最终截图已人工复核。
- 验收边界：没有真机/可用模拟器；浏览器样稿和状态回归不等于Android安装、视觉、触控或真实模型调用验收。本轮未构建APK，已发布2.8.7包不含新Bot。

- 隐私核查：本轮25个完整暂存候选已扫描，退出0、无已知隐私模式命中；结合人工复核全部新增字串、文件名、URL和4张PNG可见内容。图片仅含IHDR/IDAT/IEND，无附加元数据或尾随字节，均为合成样稿、自绘图案。URL仅公开仓库、公共搜索模板和协议说明，无私人接口。既有未跟踪素材、用户附件、浏览器日志、本机配置/签名/缓存与构建输出不提交；提交使用公共维护者身份。提交后将与审核清单核对内容和元数据，只推本轮提交，不新建标签或更新Release。自动扫描不能保证识别未知私人值，未审查外部平台缓存或设备数据，不声称清除历史对象。

- 2026-10-16（v2.8.7/193）：多方向设置集中到对话设置；统一重排主要设置、API、重试、外观、首页/文件夹、历史、创作/世界书、联网/备份和统计；墨白正式主题；三套独立设计仅预览。此前沉浸输入、思考/标识偏好和白黑背景纳入安装包。更新均来自本仓库，Room v35不变，不读 `APP改进/`，原未跟踪素材保留，不混入提交。
- 源码冻结后统一验证，首轮退出1（重复文件级OptIn，测试未开始）；合并声明并全仓检查同类重复后重新冻结。未改变测试范围和Lint隔离。
- 最终验证：`pwsh -File scripts/verify.ps1`（使用本机可写 Gradle 缓存）退出 0；编译、85 套件 / 703 项单测和 Lint 均实际执行，失败、错误、跳过均为 0，Lint 0 Error / 95 Warning。冻结源码前后哈希一致，联合验收 309.112 秒，测试任务 56.33 秒。`git diff --check` 退出 0。`assembleRelease --no-daemon` 退出 0；未清理缓存、未关闭测试或扩大 Lint 隔离。
- 安装包：APK 25,308,657 字节、446 个条目，SHA256 `BBEF50AE8AD7CF1B33C308D257EA784B275969DFF0BF7E33558D688174E5E33D`；applicationId `com.aiassistant`、版本 2.8.7/193、minSdk 26 / targetSdk 34、arm64-v8a。aapt/apksigner、解压条目与已知隐私模式扫描、排他复制和副本哈希复核均退出 0。签名与 v2.8.6 一致，Android Debug 证书，为**非正式生产签名**。仅新增指定名称安装包，本机历史 APK 未覆盖或删除。
- 设计验收：三套预览使用独立首页、对话、设置和统计模板；Playwright 192 组检查覆盖桌面与390px、浅深、两导航和三种背景，页面横溢出、按钮裁切、运行/控制台错误、外部请求均为 0；交互与减弱动态检查通过。111 组文字对比最低 4.596:1。JavaScript 语法检查退出 0。浏览器结果不等于 Android 设备验收。

- 隐私核查：完整38个暂存候选（源码、测试、构建配置、文档及4个预览文件）已知隐私模式扫描退出0，结合人工复核完整字串、URL、文件名、预览可见内容和PNG元数据；无敏感模式命中，URL均为官方/公共、保留示例或占位，PNG仅IHDR/IDAT/IEND。446个APK条目已扫描并核验签名与哈希。仅使用公共维护者身份；原有未跟踪素材、本机配置、签名、缓存和构建输出均排除。提交后继续对照审核清单核对提交与标签；未覆盖外部平台缓存或设备数据。

- 发布核验：代码提交 `b5ee86e`，main 与 `v2.8.7` 推送均退出0，`git ls-remote` 核对一致。GitHub Release 仅含 `Echo-v2.8.7.apk`，上传digest和公开下载逐字节SHA256均与本机一致，发布脚本退出0。最新版成功后已仅撤下新仓库旧 v2.8.6 Release/远端标签；本机历史包和本机标签保留。更新直接来自本仓库，无外部目录同步。发布后文档结果另行提交，不移动版本标签。

- 2026-10-16（模型标识、主题预览与验证流程，未发版）：来自当前仓库。头像默认显示，关闭后四种动态图形，普通与创作共用；追加纯白/纯黑预设，六套新主题仅为 HTML/PNG 设计预览。没有 APK、版本变更、数据库变更、标签或 Release 操作；不读取 `APP改进/`，保留原未跟踪素材。
- 验证：新 `scripts/verify.ps1` 使用本机缓存退出 0，编译/测试任务为 UP-TO-DATE，Lint 真实分析后 0 Error / 95 Warning；85 套件 / 703 项已在同源码单/双 JVM 测量中真实执行通过，失败/错误/跳过均为 0。原测试任务约 33.893 秒（698 项）；新同源码单/双进程分别 34.821/34.685 秒（703 项），不能声称并行加速。初次实验测试编译退出 1（代码尚在编辑），冻结后通过，不删除测试或扩大 Lint 隔离。
- 完整脚本首轮 162.799 秒；专门验证增量复用的第二轮 14.905 秒，35 项 UP-TO-DATE，退出 0。源码前后哈希一致，编译/测试/Lint 均保留；文档收尾不再触发重复全量执行。报告空/单/多项序列化、JavaScript 语法、工作区/暂存差异检查退出 0。浏览器检查 36 配色组合、12 动画状态、减弱动态及桌面/390px 布局通过；无设备验收。

- 2026-10-16（沉浸输入与思考显示，未发版）：来自当前仓库源码与用户指定视觉参考；未读取 `APP改进/`，未复制用户图片或截图聊天内容。实现沉浸用户引用布局与全局思考气泡展示开关，保留模型身份、必要状态、错误及消息操作。版本 2.8.6/192、Room v35 不变，无 APK 构建、标签或 Release 操作；现有安装包不含本次源码修改。
- 验证：最终 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0，85 套件 / 698 项全部通过（失败、错误、跳过 0），Lint 0 Error / 95 Warning；工作区与暂存差异检查退出 0。使用本机专用 Gradle 缓存参数。首轮退出 1，Lint 报告语句与被继续修改的源码行号不一致；冻结代码后同命令完整重跑通过，未忽略规则。没有设备视觉验收。
- 隐私核查：11 个完整暂存文件（源码、合成测试、文档）已知敏感模式扫描退出 0，结合人工复核路径、字符串、地址和元数据；不含用户附件、真实聊天或私人路径。候选内容更新后重扫；公共维护者占位身份，原未跟踪图片/浏览器目录与本机配置/产物不提交。仅推送本次 main 提交，不跟随本机旧标签；实际提交及远端核验见交付报告。外部平台缓存不在核查范围。

- 2026-10-16（v2.8.6/192）：完成历史删除/背景/主题/普通阅读作用域、多方向入口、作品与工作区重写、完整压缩/提取和实际请求统计。全部来自本仓库，未读 `APP改进/`；Room v35（20 实体），新增保留旧数据的 34→35 迁移。
- 最终验证：`compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0；85 套件 / 695 项全部通过，失败、错误、跳过均为 0；Lint 0 Error / 95 Warning；`git diff --check` 退出 0。 `assembleRelease --no-daemon` 退出 0；签名/版本/架构/已知隐私模式扫描与排他复制/副本哈希校验均退出 0。APK 25,292,273 字节、446 个条目，SHA256 `833A9233C7422296D6078BB7D9EE80F65893C29156A7B66FDCAB677A46028E15`；版本 2.8.6/192、API 26–34、arm64-v8a、applicationId `com.aiassistant`。
- 收敛过程中联合验证曾退出 1：补齐调用参数和协程 import；修正旧颜色/展示断言、分段压力样本、Windows Robolectric 原生图形/POSIX文件替换适配；4处 produceState 改为显式状态＋LaunchedEffect 后通过。没有删除失败测试、忽略规则或扩张 Lint 隔离。最终命令包含本机专用 Gradle 缓存参数，未写入公共配置。
- 远端：提交 `5a3eece`、main 与 `v2.8.6` 已通过 `git ls-remote` 核验；GitHub Release 唯一附件与公开下载哈希核验通过。旧 v2.8.5 Release/标签及误跟随推送的 v2.8.3/v2.8.4 远端标签已撤下，本机历史包和标签保留。
- 无真机/模拟器或真实第三方模型验收。原有未跟踪图片与浏览器目录保留且排除上传，本机签名/配置/缓存与构建输出不提交；本机历史 APK 永久保留。远端推送与 Release 实际结果在完成后另记。


- 2026-10-16（v2.8.5/191）：完成紧凑底栏、高密度首页与设置分区、创作工作台真实会话索引、头像/背景历史、主题语义色、创作衬线字体及回复结束不滚动。参考 SillyTavern、Character Card V2、RisuAI/KoboldCpp 公开资料；未使用 `APP改进/`。Room v34 不变。
- 验证退出码：`compileDebugKotlin` 0，`testDebugUnitTest` 0（84 套件/643 项，无失败/错误/跳过），`lintDebug` 0（0 Error/88 Warning），`git diff --check` 0；`assembleRelease` 0。APK 25,275,889 字节、446 条目，aapt/apksigner/副本 SHA256 校验均 0。
- 隐私核查：32 个完整暂存文件（源码、文档、字体和 OFL 许可证）自动扫描及人工复核退出 0；未包含本机配置、密钥、用户数据或未跟踪图片/浏览器目录。APK 原始字节与可读 UTF-16 字符串扫描退出 0；仅使用公共维护者占位身份。
- 发布：远端 main 与 `v2.8.5` 已核验；GitHub Release 仅含 `Echo-v2.8.5.apk`，公开下载 SHA256 与本机一致；旧 v2.8.4 Release/远端标签已撤下，本机历史安装包保留。无真机/模拟器，安装启动与视觉人工验收待执行。


- 2026-10-16（v2.8.4/190）：两种首页可切换、统一四入口导航、独立密度/继续故事偏好；前两次世界书、聊天及外观改动一并出包。全部来源为本仓库，无旧目录复制，Room v34 不变。
- 首轮编译/全量单测/Lint 联合退出 0，643 项通过，Lint 0/89；修正新增滚动状态警告及收尾后，最终 `compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合退出 0，84 套件/643 项通过、失败/错误/跳过 0，Lint 0 Error/88 Warning。`git diff --check` 退出 0。本机专用 Gradle 缓存不纳入公共配置。
- 新增 10 项领域测试，覆盖真实导航控制器与偏好持久化、首页故事隐私过滤和索引；没有设备/模拟器，实际安装、启动、系统返回派发、大字体、横屏和真实模型调用待验收。验收清单见 walkthrough.md。
- `assembleRelease --no-daemon` 退出 0；aapt/apksigner/复制后哈希核验退出 0，APK 16,848,145 字节、445 条目。初次二进制扫描退出 1：删除全部 NUL 字节导致第三方 OCR 库被误拼成 token 模式；比对缓存原始 AAR 与 v2.8.3 中该库完全一致，修正为连续 UTF-16 字符串扫描后退出 0、无命中；未将疑似内容写入报告。排他复制退出 0，没有覆盖/删除历史包，Android Debug 证书为非正式生产签名。
- 本轮 26 个完整暂存文件（源码、测试、配置、文档及 HTML）终审扫描退出 0，并结合人工复核；无新增图片/二进制源码资产。待推送仅本轮提交与 v2.8.4 标签，采用公共维护者占位元数据；提交后再次对照已审核文件哈希及提交/标签元数据，远端实际状态以交付核验为准。原有未跟踪图片及浏览器目录保留本机，SDK/密钥/本机配置与构建输出不进入提交。公共维护者占位身份提交，无旧待推提交；外部平台缓存不在本次核查范围。

- 2026-10-15（独立外观偏好与首页预览，未发版）：三种主题/三种阅读/三种动画独立选择；首页只提供六种结构。`compileDebugKotlin testDebugUnitTest lintDebug --no-daemon` 联合命令退出 0；83 套件 / 633 项全部通过（失败、错误、跳过均为 0），Lint 0 Error / 88 Warning；`git diff --check` 退出 0。Gradle 使用 `-g <本机可写缓存>`。 预览页在 1440/390 px 检查无页面横向溢出，主题/阅读/动画切换和减弱动态可用，控制台无错误；不代表 Android 设备验收。未构建 APK、未改版本和数据库。
- 暂存差异检查首次退出 2（新增 HTML 尾部多余空行），修正后退出 0。
- 本轮提交前隐私核查范围：25 个完整候选文件（模式扫描退出 0），涵盖源码、测试、文档、HTML、4 张 PNG 可见内容及元数据、文件名和提交元数据；自动模式扫描结合人工检查，未发现私人值。仅合成场景，SDK/签名/原有未跟踪图片/构建输出/浏览器日志排除；报告不含敏感原文。待推送仅本轮提交，无新增标签，Git 与远端结果以交付为准；未核查外部平台缓存，不声称清除历史对象。

- 2026-10-15（未发版）：角色创作提示精简、世界书基础 JSON 导入/兼容确认/事务新副本、统一预算与三态书目选择、时间线空记忆修复、聊天流式落库衔接和 User-Agent 版本同步。仅现有页面必要操作已接入，整体布局仍为三套预览待用户选择。当前源码与 v2.8.3 APK 区分，未构建 APK，Room v34 不变。
- 最终验证：`compileDebugKotlin` 退出 0；`testDebugUnitTest` 退出 0，83 套件 / 631 项通过、无失败或跳过；`lintDebug --rerun-tasks` 退出 0，0 Error / 88 Warning；`git diff --check` 退出 0。Gradle 命令均使用 `-g <本机可写缓存> --no-daemon`。
- 本轮验收关注：导入不覆盖同名书、不自动绑定；兼容损失需明确确认，书与高级语义词条默认停用；null/空选择/指定书目分别生效；最近消息触发与严格估算预算；人物规则不重复；空记忆仍有当前时间；回复完成不夺走阅读位置。设备和真实模型仍待验收。
- 本轮依据当前源码及可复核公开资料，未使用 `APP改进/` 作为事实来源。文档修正旧路径与无效引用。
- 提交前隐私核查：完整暂存候选 33 文件进行路径、联系方式、密钥及地址模式扫描，退出 0、无敏感模式命中；结合人工核对新增源码/合成测试/文档和 3 张预览可见内容。PNG 仅含 IHDR/IDAT/IEND，无文字或 EXIF 元数据。SDK 配置、签名、既有未跟踪图片、浏览器与构建日志均排除。作者与邮箱使用公共维护者占位身份；提交前无待推送旧提交或标签。本次未核查外部平台缓存，也未上传设备数据；不声称清除旧平台对象。提交及远端实际结果见交付报告。

- 2026-10-06：v2.8.3/189；本仓库源码无需双目录同步，联合编译/单测/Lint/Release 退出 0，83 套件/612 项、Lint 0/88；签名与 APK 元数据核验退出 0，445 个 APK 条目隐私模式无匹配，排他复制与哈希退出 0。完整候选及历史/元数据复核后上传；无设备验收，远端结果以交付为准。本机历史包与未跟踪图片不删除、不提交。
- 2026-10-06：光标与长文本跳顶修复；联合编译/全量单测/Lint 退出 0，83 套件/612 项、Lint 0/88，diff --check 退出 0；策略回归非设备交互测试。未构建 APK，候选完整文件与元数据核查后才上传，未跟踪图片保留本机。
- 2026-10-06：普通对话自动设定清单误隐藏修复，分类标签不再误判时间线。联合编译/单测/Lint 首次退出 1，修复旧时间标签兼容后退出 0；83 套件/610 项通过，Lint 0/88，diff --check 退出 0。验证确认保存、读取、清单谓词、请求携带及跨会话隔离；无设备视觉验收，未构建 APK。
- 2026-10-06：主动局部设定应用修复；首次联合验证退出 1（测试参数错误），修正后编译/全量单测/Lint 联合命令退出 0，83 套件/609 项、Lint 0/88；diff --check 退出 0。新增数据库重读和上下文回归，无设备界面验收；未构建 APK、未上传原始图片。
- 2026-10-06：跨时间增量事件覆盖修复；编译/全量单测/Lint 联合命令退出 0，83 套件/608 项、Lint 0/88；diff --check 退出 0。提案与保存双重保护，新增两项领域回归。完整暂存与待推送元数据隐私检查后提交；未构建 APK、未上传原始图片。
- 2026-10-06：从脱敏工作文件建立全新历史；原项目、旧仓库与本机历史 APK 保留。新仓库不包含旧审计日志或旧发布列表。
- 源项目编译/全量测试/Lint 联合命令退出 0；迁移仅额外修改文档，无 APK 构建。上传结果以交付报告为准。
