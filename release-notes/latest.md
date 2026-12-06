# 当前版本说明

## Echo 2.9.17/252（2026-12-07）

- **修复多轮对话仅首轮能读取上传文件的问题**：
  - 新增 `AttachmentContextHelper.kt`，统一 **OpenAI Chat / OpenAI Responses / Anthropic** 三条协议链的历史上下文拼装逻辑，第 2 轮及后续对话持续还原历史消息中的 `Message.attachments` 文本与图片内容。
  - 修复仅上传文件未输入文字（`content` 为空）时历史消息被上下文装配、用量估算与压缩路径过滤的问题；`ContextCompressionPlanner` 同步将附件纳入 Token 估算、滚动摘要转写与超长附件分块切分；修复「重新编辑」用户消息会清空原附件的问题。
  - 中途切换至纯文本模型（如 `deepseek-reasoner`）时，历史图片自动安全降级为文字占位说明，避免发送无效图片块触发上游报错。
- **零依赖纯 Kotlin 解析 `.docx` / `.xlsx` / `.pptx` / `.ppt`**：
  - 新增 `DocumentContentExtractor.kt`（零第三方依赖），原生解析 Word `.docx`（标题层级、正文段落、Markdown 表格、脚注/尾注并过滤修订删除）、Excel `.xlsx`（按工作簿顺序读取多工作表、共享/内联字符串、稀疏列对齐与公式缓存值）、PowerPoint `.pptx`（按页序提取幻灯片正文、表格与演讲者备注），以及旧版二进制 `.ppt`（内置 OLE2/CFBF 容器与 `PowerPoint Document` 记录解析，自动兼容改后缀的 ZIP/PPTX）。
- **放开文本/代码与 PDF 内容长度限制及大附件防溢出保护**：
  - 移除文本/代码文件 50,000 字符截断上限，支持 UTF-8 / UTF-16 BOM 与 GB18030 自动解码。
  - 新增 `PdfTextExtractor.kt`（零第三方依赖）并取消 PDF 5 页上限：优先提取全页内嵌中英文文字（支持 `FlateDecode`、`ToUnicode` CMap 与 `/ObjStm`），仅对纯扫描页自动按页回退原生 `PdfRenderer` + OCR 并实时提示处理进度。
  - 新增 `AttachmentStorage.kt`：原始上传文件与超长提取正文自动外置保存至应用私有目录（`localFilePath` / `textFilePath`），彻底规避 Android SQLite 2 MB `CursorWindow` 行上限风险，并保证重启应用后仍可离线预览与读取。
- **新增零依赖轻量文件预览**：
  - 新增 `AttachmentPreviewDialog.kt`，发送前输入栏与发送后消息气泡中的附件均支持点击预览（同步升级按文件类型区分的图标）：图片支持双指缩放、平移、双击复位及切换查看/复制 OCR 识别文字；PDF 原生 `PdfRenderer` 逐页翻阅缩放并支持一键切换提取文字；文本/代码/Markdown/Office 解析正文支持超长分块流畅滚动、自由选字与一键复制（Markdown 与 Office 支持排版/纯文本切换）；其他任意格式支持通过 `FileProvider` 一键调用系统应用打开。
- **回归测试与关于页同步**：
  - 零新增第三方 Gradle 依赖，APK 体积仅增加约 64 KB；同步更新「设置 → 关于 → 本次更新 / 功能特性」，新增 `FileAttachmentPersistenceAndPreviewTest`（11 项）及 `ChatRetryRepositoryTest` 端到端多轮协议测试（2 项），共 104 套件 / 1,266 项测试。
- **数据库与备份兼容性**：Room 保持 **v40（25 个实体）**不变，无 schema 与便携备份格式变更，向后兼容旧消息与既有备份，支持直接无缝覆盖升级。

冻结验收 `20261207-042233-406`：脚本 / Gradle 退出 0，594.454 秒；104 套件 / 1,266 项测试全部执行，失败 / 错误 / 跳过均 0；Lint 0 Error / 118 Warning，输入哈希一致，`git diff --check` 退出 0。Release 构建退出 0，5 分 19 秒（319.056 秒）；`Echo-v2.9.17.apk` 46,147,147 字节，SHA-256 `06dbeee51e5e9bb2762257bb4543b63f23df1a035872d7b84b1023036158562c`；v2 签名通过，证书 SHA-256 `939638f6d3e9af7f8a980e62af52d275fee73381f2130cc4e20a0d349f98e21f`，与上一版一致（Android Debug **非正式生产签名**）；454 条目（0 新增 / 0 删除 / 6 项变更，解压 CRC 全通过），186 张位图与 2.9.16 逐字节一致，DEX 8,622,496 字节（+94,352 字节）、唯一字符串 36,099 条（+554 / -88），90 条新增可读中文与 464 条新增 ASCII 均人工逐条核验完毕，隐私扫描新增命中 0。注：GitHub Release 页面自动生成的源码压缩链接无法关闭，本仓库仅手动上传最新版 `Echo-v2.9.17.apk` 附件。

设备验收边界：本次未连接真机，未执行实机安装与交互测试；真机覆盖安装、多轮历史附件追问、`.docx`/`.xlsx`/`.pptx`/`.ppt` 与多页 PDF 解析及点击预览实际体验待人工实机复验。
