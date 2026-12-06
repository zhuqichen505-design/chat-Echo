package com.aiassistant

import com.aiassistant.data.repository.helpers.AttachmentContextHelper
import com.aiassistant.data.repository.helpers.ChatContextAssemblyHelper
import com.aiassistant.data.repository.helpers.ContextCompressionPlanner
import com.aiassistant.data.repository.helpers.OpenAiResponsesHelper
import com.aiassistant.domain.model.Attachment
import com.aiassistant.domain.model.ChatMessage
import com.aiassistant.domain.model.ContentPart
import com.aiassistant.domain.model.ImageUrl
import com.aiassistant.domain.model.Message
import com.aiassistant.ui.screens.chat.AttachmentPreviewKind
import com.aiassistant.ui.screens.chat.chunkTextForPreview
import com.aiassistant.ui.screens.chat.resolveAttachmentPreviewKind
import com.aiassistant.utils.AttachmentStorage
import com.aiassistant.utils.DocumentContentExtractor
import com.aiassistant.utils.FileUtils
import com.aiassistant.utils.PdfTextExtractor
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FileAttachmentPersistenceAndPreviewTest {

    private val gson = Gson()

    // ==================== 1. Office 文档零依赖解析（DOCX / XLSX / PPTX / PPT） ====================

    @Test
    fun docxExtractionReadsHeadingsTablesFootnotesAndSkipsDeletedRevisions() {
        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p>
                  <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                  <w:r><w:t>项目立项报告</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:t>核心结论：支持多轮读取</w:t></w:r>
                  <w:del><w:r><w:delText>已删除草稿</w:delText></w:r></w:del>
                </w:p>
                <w:tbl>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>模块</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>状态</w:t></w:r></w:p></w:tc>
                  </w:tr>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>附件解析</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>已完成</w:t></w:r></w:p></w:tc>
                  </w:tr>
                </w:tbl>
              </w:body>
            </w:document>
        """.trimIndent()
        val footnotesXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <w:footnotes xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:footnote w:type="separator" w:id="-1"><w:p><w:r><w:t>---</w:t></w:r></w:p></w:footnote>
              <w:footnote w:id="1"><w:p><w:r><w:t>注：数据来自季度复盘</w:t></w:r></w:p></w:footnote>
            </w:footnotes>
        """.trimIndent()

        val zipBytes = buildZip(
            "word/document.xml" to documentXml.toByteArray(),
            "word/footnotes.xml" to footnotesXml.toByteArray()
        )
        val result = DocumentContentExtractor.extractFromBytes(
            bytes = zipBytes,
            fileName = "report.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
        val text = result.text
        assertNotNull(text)
        assertTrue(text!!.contains("# 项目立项报告"))
        assertTrue(text.contains("核心结论：支持多轮读取"))
        assertFalse(text.contains("已删除草稿"))
        assertTrue(text.contains("| 模块 | 状态 |"))
        assertTrue(text.contains("| 附件解析 | 已完成 |"))
        assertTrue(text.contains("注：数据来自季度复盘"))
    }

    @Test
    fun xlsxExtractionReadsMultipleSheetsSharedStringsInlineStringsAndSparseCells() {
        val sharedStringsXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <si><t>姓名</t><rPh sb="0" eb="1"><t>xingming</t></rPh></si>
              <si><t>分数</t></si>
              <si><t>张三</t></si>
            </sst>
        """.trimIndent()
        val workbookXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                      xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets>
                <sheet name="成绩单" sheetId="1" r:id="rId1"/>
                <sheet name="汇总" sheetId="2" r:id="rId2"/>
              </sheets>
            </workbook>
        """.trimIndent()
        val workbookRels = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
              <Relationship Id="rId2" Target="worksheets/sheet2.xml"/>
            </Relationships>
        """.trimIndent()
        val sheet1Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="C1" t="s"><v>1</v></c>
                </row>
                <row r="2">
                  <c r="A2" t="s"><v>2</v></c>
                  <c r="B2" t="inlineStr"><is><t>数学</t></is></c>
                  <c r="C2"><v>98</v></c>
                </row>
              </sheetData>
            </worksheet>
        """.trimIndent()
        val sheet2Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="str"><v>平均分</v></c>
                  <c r="B1"><f>AVERAGE(98)</f><v>98</v></c>
                  <c r="C1" t="b"><v>1</v></c>
                </row>
              </sheetData>
            </worksheet>
        """.trimIndent()

        val zipBytes = buildZip(
            "xl/sharedStrings.xml" to sharedStringsXml.toByteArray(),
            "xl/workbook.xml" to workbookXml.toByteArray(),
            "xl/_rels/workbook.xml.rels" to workbookRels.toByteArray(),
            "xl/worksheets/sheet1.xml" to sheet1Xml.toByteArray(),
            "xl/worksheets/sheet2.xml" to sheet2Xml.toByteArray()
        )
        val result = DocumentContentExtractor.extractFromBytes(
            bytes = zipBytes,
            fileName = "scores.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
        val text = result.text
        assertNotNull(text)
        assertTrue(text!!.contains("### 工作表: 成绩单"))
        assertTrue(text.contains("| 姓名 |  | 分数 |"))
        assertTrue(text.contains("| 张三 | 数学 | 98 |"))
        assertFalse(text.contains("xingming"))
        assertTrue(text.contains("### 工作表: 汇总"))
        assertTrue(text.contains("| 平均分 | 98 | TRUE |"))
    }

    @Test
    fun pptxExtractionReadsOrderedSlidesTablesAndSpeakerNotes() {
        val presentationXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <p:sldIdLst>
                <p:sldId id="256" r:id="rId2"/>
                <p:sldId id="257" r:id="rId1"/>
              </p:sldIdLst>
            </p:presentation>
        """.trimIndent()
        val presRels = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Target="slides/slide2.xml"/>
              <Relationship Id="rId2" Target="slides/slide1.xml"/>
            </Relationships>
        """.trimIndent()
        val slide1Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                   xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
              <p:cSld><p:spTree>
                <p:sp><p:txBody><a:p><a:r><a:t>封面：年度计划</a:t></a:r></a:p></p:txBody></p:sp>
              </p:spTree></p:cSld>
            </p:sld>
        """.trimIndent()
        val slide1Rels = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rIdN1" Target="../notesSlides/notesSlide1.xml"/>
            </Relationships>
        """.trimIndent()
        val notes1Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <p:notes xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                     xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
              <p:cSld><p:spTree>
                <p:sp><p:txBody><a:p><a:r><a:t>开场强调增长目标</a:t></a:r></a:p></p:txBody></p:sp>
              </p:spTree></p:cSld>
            </p:notes>
        """.trimIndent()
        val slide2Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                   xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
              <p:cSld><p:spTree>
                <p:sp><p:txBody><a:p><a:r><a:t>第二页：路线图</a:t></a:r></a:p></p:txBody></p:sp>
              </p:spTree></p:cSld>
            </p:sld>
        """.trimIndent()

        val zipBytes = buildZip(
            "ppt/presentation.xml" to presentationXml.toByteArray(),
            "ppt/_rels/presentation.xml.rels" to presRels.toByteArray(),
            "ppt/slides/slide1.xml" to slide1Xml.toByteArray(),
            "ppt/slides/_rels/slide1.xml.rels" to slide1Rels.toByteArray(),
            "ppt/notesSlides/notesSlide1.xml" to notes1Xml.toByteArray(),
            "ppt/slides/slide2.xml" to slide2Xml.toByteArray()
        )
        val result = DocumentContentExtractor.extractFromBytes(
            bytes = zipBytes,
            fileName = "deck.pptx",
            mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        )
        val text = result.text
        assertNotNull(text)
        assertTrue(text!!.indexOf("封面：年度计划") < text.indexOf("第二页：路线图"))
        assertTrue(text.contains("[演讲者备注]"))
        assertTrue(text.contains("开场强调增长目标"))
    }

    @Test
    fun legacyBinaryPptExtractionReadsOle2PowerPointStreamAndSkipsMasterBoilerplate() {
        val masterContainer = buildPptContainer(
            recType = 0x03F8,
            children = listOf(buildPptTextCharsAtom("母版占位模板文字"))
        )
        val slide1 = buildPptContainer(
            recType = 0x03EE,
            children = listOf(
                buildPptTextCharsAtom("第一页中文标题"),
                buildPptTextBytesAtom("Quarterly Revenue Summary")
            )
        )
        val slide2 = buildPptContainer(
            recType = 0x03EE,
            children = listOf(buildPptTextCharsAtom("第二页结论：稳步增长"))
        )
        val pptDocumentStream = concatBytes(masterContainer, slide1, slide2)
        val ole2Bytes = buildMinimalOle2WithStream("PowerPoint Document", pptDocumentStream)

        val result = DocumentContentExtractor.extractFromBytes(
            bytes = ole2Bytes,
            fileName = "legacy_slides.ppt",
            mimeType = "application/vnd.ms-powerpoint"
        )
        val text = result.text
        assertNotNull(text)
        assertTrue(text!!.contains("第一页中文标题"))
        assertTrue(text.contains("Quarterly Revenue Summary"))
        assertTrue(text.contains("第二页结论：稳步增长"))
        assertFalse(text.contains("母版占位模板文字"))
    }

    // ==================== 2. 放开 PDF 与文本长度限制 ====================

    @Test
    fun pdfTextExtractorReadsAllTwelvePagesWithFlateDecodeAndToUnicodeChineseCMap() {
        // 构造包含 12 页（远超旧版 5 页上限）的合成 PDF：含 FlateDecode + 双字节 ToUnicode 中文映射 + 1 页空白扫描页
        val pdfBytes = buildSyntheticMultiPagePdf(totalDigitalPages = 11, includeBlankScannedLastPage = true)
        val extracted = PdfTextExtractor.extractFromBytes(pdfBytes)
        assertEquals(12, extracted.totalPages)
        assertEquals(11, extracted.pageTexts.size)
        assertEquals(listOf(11), extracted.pagesNeedingOcr)
        for (page in 0 until 11) {
            val content = extracted.pageTexts[page].orEmpty()
            assertTrue("Page ${page + 1} missing Chinese text: $content", content.contains("中文"))
            assertTrue("Page ${page + 1} missing marker: $content", content.contains("Page ${page + 1}"))
        }
    }

    @Test
    fun textFileReadSupportsOver100kCharsWithout50kTruncationAndAutoDetectsGb18030() {
        val context = RuntimeEnvironment.getApplication()
        val bigFile = File(context.cacheDir, "big_code_test.kt")
        val longPayload = buildString {
            repeat(3000) { i ->
                append("val line_").append(i).append(" = \"long_kotlin_source_payload_segment_").append(i).append("\"\n")
            }
        }
        assertTrue(longPayload.length > 120_000)
        bigFile.writeText(longPayload, Charsets.UTF_8)
        val readBack = FileUtils.readTextFromFile(bigFile)
        assertEquals(longPayload, readBack)

        val gbBytes = "中文GB18030编码测试内容".toByteArray(Charset.forName("GB18030"))
        assertEquals("中文GB18030编码测试内容", FileUtils.decodeTextBytes(gbBytes))
    }

    @Test
    fun largeTextSpillsOutOfSqliteJsonAndResolvesTransparently() {
        val context = RuntimeEnvironment.getApplication()
        val hugeText = "A".repeat(AttachmentStorage.MAX_INLINE_TEXT_CHARS + 40_000)
        val rawAttachment = Attachment(
            uri = "content://synthetic/huge.txt",
            name = "huge.txt",
            mimeType = "text/plain",
            size = hugeText.length.toLong(),
            textContent = hugeText
        )
        val safeList = AttachmentStorage.ensureSqliteSafeForPersistence(context, listOf(rawAttachment))
        val safeJson = gson.toJson(safeList)
        assertTrue("SQLite JSON must stay small after spilling", safeJson.length < 4096)
        assertNull(safeList.single().textContent)
        assertNotNull(safeList.single().textFilePath)
        assertEquals(hugeText, AttachmentStorage.resolveTextContent(safeList.single(), context))
    }

    // ==================== 3. 问题 1 核心修复：多轮历史附件持续可读 + 上下文规划 ====================

    @Test
    fun multiTurnHistoryRetainsTextAndImageAttachmentsAndDowngradesImagesForTextOnlyModel() {
        val context = RuntimeEnvironment.getApplication()
        val textAttachment = Attachment(
            uri = "content://synthetic/spec.md",
            name = "spec.md",
            mimeType = "text/markdown",
            size = 64,
            textContent = "关键设定：主角代号为北极星-7"
        )
        val imageAttachment = Attachment(
            uri = "content://synthetic/chart.png",
            name = "chart.png",
            mimeType = "image/png",
            size = 128,
            base64Data = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
            payloadMimeType = "image/png"
        )

        // 纯附件首轮（content 为空）必须被识别为可用历史消息
        val emptyTextMsg = Message(
            id = 1L,
            conversationId = 10L,
            role = "user",
            content = "",
            attachments = gson.toJson(listOf(textAttachment, imageAttachment))
        )
        assertTrue(AttachmentContextHelper.hasUsableContentOrAttachments(emptyTextMsg))

        // OpenAI 视觉模型：历史消息保留文本 + image_url
        val openAiVision = AttachmentContextHelper.buildOpenAiMessageContent(
            text = "",
            attachments = listOf(textAttachment, imageAttachment),
            allowImages = true,
            context = context
        )
        assertTrue(openAiVision is List<*>)
        val parts = (openAiVision as List<*>).filterIsInstance<ContentPart>()
        assertTrue(parts.any { it.type == "text" && it.text!!.contains("北极星-7") })
        assertTrue(parts.any { it.type == "image_url" && it.image_url?.url?.startsWith("data:image/png;base64,") == true })

        // OpenAI Responses 协议序列化同样包含历史文本与 input_image
        val responsesJson = OpenAiResponsesHelper.buildRequestJson(
            model = "gpt-4o",
            messages = listOf(
                ChatMessage(role = "user", content = openAiVision),
                ChatMessage(role = "assistant", content = "已阅读附件"),
                ChatMessage(role = "user", content = "主角代号是什么？")
            )
        )
        val parsedResp = JsonParser.parseString(responsesJson).asJsonObject
        val inputArr = parsedResp.getAsJsonArray("input")
        assertEquals(3, inputArr.size())
        val firstTurnContent = inputArr[0].asJsonObject.getAsJsonArray("content")
        assertTrue(firstTurnContent.any { it.asJsonObject["type"].asString == "input_text" && it.asJsonObject["text"].asString.contains("北极星-7") })
        assertTrue(firstTurnContent.any { it.asJsonObject["type"].asString == "input_image" })

        // 切换到纯文本模型（allowImages = false）：保留文件文本，并将图片降级为占位说明，不发送 image_url
        val openAiTextOnly = AttachmentContextHelper.buildOpenAiMessageContent(
            text = "",
            attachments = listOf(textAttachment, imageAttachment),
            allowImages = false,
            context = context
        )
        assertTrue(openAiTextOnly is String)
        val textOnlyStr = openAiTextOnly as String
        assertTrue(textOnlyStr.contains("北极星-7"))
        assertTrue(textOnlyStr.contains("[历史图片附件: chart.png（当前模型不支持视觉输入）]"))

        // Anthropic 历史消息保留文本与 image block
        val anthropicHistory = AttachmentContextHelper.buildAnthropicMessageContent(
            text = "请看附件",
            attachments = listOf(textAttachment, imageAttachment),
            allowImages = true,
            context = context
        )
        assertTrue(anthropicHistory is List<*>)
        val anthJson = gson.toJson(anthropicHistory)
        assertTrue(anthJson.contains("北极星-7"))
        assertTrue(anthJson.contains("\"type\":\"image\""))
    }

    @Test
    fun contextCompressionPlannerCountsSplitsAndSummarizesAttachmentText() {
        val longDoc = (1..200).joinToString("\n") { "第${it}条重要条款：附件合同金额与交付节点明细。" }
        val att = Attachment(
            uri = "content://synthetic/contract.docx",
            name = "contract.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            textContent = longDoc
        )
        val msg = Message(
            id = 5L,
            conversationId = 1L,
            role = "user",
            content = "请审查这份合同",
            attachments = gson.toJson(listOf(att))
        )
        assertTrue(ContextCompressionPlanner.messageTokens(msg) > 500)
        val transcript = ContextCompressionPlanner.summaryTranscript(listOf(msg))
        assertTrue(transcript.contains("contract.docx"))
        assertTrue(transcript.contains("第200条重要条款"))

        val chunks = ContextCompressionPlanner.chunks(listOf(msg), tokenBudget = 400)
        assertTrue("Huge attachment must split into multiple bounded chunks", chunks.size >= 2)
        val joined = chunks.flatten().joinToString("") { it.content }
        assertTrue(joined.contains("第1条重要条款"))
        assertTrue(joined.contains("第200条重要条款"))
    }

    @Test
    fun normalizeRoleAlternationMergesAdjacentMultimodalMessagesWithoutDroppingEarlierParts() {
        val merged = ChatContextAssemblyHelper.normalizeChatMessagesRoleAlternation(
            listOf(
                ChatMessage(
                    role = "user",
                    content = listOf(
                        ContentPart(type = "text", text = "首段附件"),
                        ContentPart(type = "image_url", image_url = ImageUrl("data:image/png;base64,AAAA"))
                    )
                ),
                ChatMessage(role = "user", content = "补充追问")
            )
        )
        assertEquals(1, merged.size)
        val parts = (merged.single().content as List<*>).filterIsInstance<ContentPart>()
        assertEquals(3, parts.size)
        assertEquals("首段附件", parts[0].text)
        assertEquals("image_url", parts[1].type)
        assertEquals("补充追问", parts[2].text)
    }

    // ==================== 4. 问题 2 轻量零依赖预览辅助逻辑 ====================

    @Test
    fun previewClassifierChunkingAndMaterializationWorkAcrossAllFileKinds() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(
            AttachmentPreviewKind.IMAGE,
            resolveAttachmentPreviewKind(Attachment("", "photo.png", "image/png"))
        )
        assertEquals(
            AttachmentPreviewKind.PDF,
            resolveAttachmentPreviewKind(Attachment("", "manual.pdf", "application/pdf"))
        )
        assertEquals(
            AttachmentPreviewKind.TEXT_OR_DOC,
            resolveAttachmentPreviewKind(Attachment("", "plan.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        )
        assertEquals(
            AttachmentPreviewKind.OTHER,
            resolveAttachmentPreviewKind(Attachment("", "archive.zip", "application/zip"))
        )

        // 超长文本与超长单行分块保持字符 100% 完整
        val hugeMultiLine = (1..250).joinToString("\n") { "line-$it-content" } + "\n" + "X".repeat(9000)
        val chunks = chunkTextForPreview(hugeMultiLine)
        assertTrue(chunks.size >= 6)
        assertEquals(hugeMultiLine.replace("\n", ""), chunks.joinToString("").replace("\n", ""))

        // materializeForPreview 支持旧版 base64Data 回退到预览缓存文件
        val legacyAtt = Attachment(
            uri = "",
            name = "legacy.bin",
            mimeType = "application/octet-stream",
            size = 5,
            base64Data = android.util.Base64.encodeToString("HELLO".toByteArray(), android.util.Base64.NO_WRAP)
        )
        val materialized = AttachmentStorage.materializeForPreview(context, legacyAtt)
        assertNotNull(materialized)
        assertEquals("HELLO", materialized!!.readText())
    }

    // ==================== 合成测试数据辅助函数 ====================

    private fun buildZip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            for ((path, data) in entries) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun buildPptRecord(recVer: Int, recInstance: Int, recType: Int, payload: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(8 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        val verInst = ((recInstance and 0x0FFF) shl 4) or (recVer and 0x0F)
        buf.putShort(verInst.toShort())
        buf.putShort(recType.toShort())
        buf.putInt(payload.size)
        buf.put(payload)
        return buf.array()
    }

    private fun buildPptContainer(recType: Int, children: List<ByteArray>): ByteArray {
        val body = concatBytes(*children.toTypedArray())
        return buildPptRecord(recVer = 0x0F, recInstance = 0, recType = recType, payload = body)
    }

    private fun buildPptTextCharsAtom(text: String): ByteArray =
        buildPptRecord(recVer = 0, recInstance = 0, recType = 0x0FA0, payload = text.toByteArray(Charsets.UTF_16LE))

    private fun buildPptTextBytesAtom(text: String): ByteArray =
        buildPptRecord(recVer = 0, recInstance = 0, recType = 0x0FA8, payload = text.toByteArray(Charsets.ISO_8859_1))

    private fun concatBytes(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach { out.write(it) }
        return out.toByteArray()
    }

    /** 构造最小合法 OLE2 (CFBF v3, 512 字节扇区) 文件，内含 Root Entry 与一个指定名称流。 */
    private fun buildMinimalOle2WithStream(streamName: String, streamBytes: ByteArray): ByteArray {
        val sectorSize = 512
        // 补足到 >= 4096 让流走主 FAT，避免额外构造 MiniFAT
        val paddedStreamSize = maxOf(streamBytes.size, 4096)
        val streamSectors = (paddedStreamSize + sectorSize - 1) / sectorSize
        // Sector 0 = FAT, Sector 1 = Directory, Sector 2..(2+streamSectors-1) = Stream
        val totalSectors = 2 + streamSectors
        val totalBytes = (1 + totalSectors) * sectorSize
        val data = ByteArray(totalBytes)
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)

        // Header (0..511)
        val magic = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte())
        magic.copyInto(data, 0)
        buf.putShort(24, 0x003E.toShort()) // minor
        buf.putShort(26, 0x0003.toShort()) // major v3
        buf.putShort(28, 0xFFFE.toShort()) // byte order
        buf.putShort(30, 9.toShort())      // sectorShift = 512
        buf.putShort(32, 6.toShort())      // miniSectorShift = 64
        buf.putInt(44, 1)                  // numFatSectors = 1
        buf.putInt(48, 1)                  // firstDirSector = 1
        buf.putInt(56, 4096)               // miniStreamCutoff
        buf.putInt(60, -2)                 // firstMiniFatSector = ENDOFCHAIN
        buf.putInt(68, -2)                 // firstDifatSector = ENDOFCHAIN
        buf.putInt(72, 0)                  // numDifatSectors = 0
        for (i in 0 until 109) buf.putInt(76 + i * 4, if (i == 0) 0 else -1)

        // Sector 0: FAT
        val fatBase = sectorSize
        for (i in 0 until sectorSize / 4) buf.putInt(fatBase + i * 4, -1)
        buf.putInt(fatBase + 0 * 4, -3) // FATSECT
        buf.putInt(fatBase + 1 * 4, -2) // Directory ENDOFCHAIN
        for (s in 0 until streamSectors) {
            val sid = 2 + s
            buf.putInt(fatBase + sid * 4, if (s + 1 < streamSectors) sid + 1 else -2)
        }

        // Sector 1: Directory (Entry 0 = Root Entry, Entry 1 = target stream)
        val dirBase = 2 * sectorSize
        fun writeDirEntry(entryIdx: Int, name: String, objType: Int, startSector: Int, size: Int) {
            val base = dirBase + entryIdx * 128
            val nameBytes = (name + "\u0000").toByteArray(Charsets.UTF_16LE)
            nameBytes.copyInto(data, base)
            buf.putShort(base + 64, nameBytes.size.toShort())
            data[base + 66] = objType.toByte()
            buf.putInt(base + 116, startSector)
            buf.putInt(base + 120, size)
        }
        writeDirEntry(0, "Root Entry", objType = 5, startSector = -2, size = 0)
        writeDirEntry(1, streamName, objType = 2, startSector = 2, size = paddedStreamSize)

        // Sector 2..: Stream data
        streamBytes.copyInto(data, 3 * sectorSize)
        return data
    }

    /** 构造合法多页合成 PDF（含 FlateDecode + 双字节中文 ToUnicode CMap）。 */
    private fun buildSyntheticMultiPagePdf(
        totalDigitalPages: Int,
        includeBlankScannedLastPage: Boolean
    ): ByteArray {
        val sb = StringBuilder("%PDF-1.5\n")
        val objects = mutableListOf<Pair<Int, ByteArray>>()

        val cmapText = """
            /CIDInit /ProcSet findresource begin
            12 dict begin
            begincmap
            1 begincodespacerange
            <0000> <FFFF>
            endcodespacerange
            2 beginbfchar
            <0001> <4E2D>
            <0002> <6587>
            endbfchar
            endcmap
        """.trimIndent()
        val cmapCompressed = deflate(cmapText.toByteArray(StandardCharsets.ISO_8859_1))

        val totalPages = totalDigitalPages + if (includeBlankScannedLastPage) 1 else 0
        // Obj 1: Catalog, Obj 2: Pages, Obj 3: Font F1 (Type0 Chinese), Obj 4: ToUnicode CMap, Obj 5: Font F2 (Latin)
        val pageObjIds = (0 until totalPages).map { 6 + it * 2 }
        objects += 1 to "<< /Type /Catalog /Pages 2 0 R >>".toByteArray(StandardCharsets.ISO_8859_1)
        objects += 2 to "<< /Type /Pages /Kids [${pageObjIds.joinToString(" ") { "$it 0 R" }}] /Count $totalPages >>".toByteArray(StandardCharsets.ISO_8859_1)
        objects += 3 to "<< /Type /Font /Subtype /Type0 /Encoding /Identity-H /ToUnicode 4 0 R >>".toByteArray(StandardCharsets.ISO_8859_1)
        objects += 4 to buildStreamObj("<< /Length ${cmapCompressed.size} /Filter /FlateDecode >>", cmapCompressed)
        objects += 5 to "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".toByteArray(StandardCharsets.ISO_8859_1)

        for (i in 0 until totalPages) {
            val pageId = 6 + i * 2
            val contentId = pageId + 1
            val pageDict = "<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 3 0 R /F2 5 0 R >> >> /Contents $contentId 0 R >>"
            objects += pageId to pageDict.toByteArray(StandardCharsets.ISO_8859_1)
            val streamRaw = if (i < totalDigitalPages) {
                "BT /F1 12 Tf 72 720 Td <00010002> Tj /F2 12 Tf 0 -18 Td (Page ${i + 1} content) Tj ET"
            } else {
                "q 100 0 0 100 0 0 cm /Im0 Do Q"
            }
            val compressed = deflate(streamRaw.toByteArray(StandardCharsets.ISO_8859_1))
            objects += contentId to buildStreamObj("<< /Length ${compressed.size} /Filter /FlateDecode >>", compressed)
        }

        val out = ByteArrayOutputStream()
        out.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        for ((id, body) in objects) {
            out.write("$id 0 obj\n".toByteArray(StandardCharsets.ISO_8859_1))
            out.write(body)
            out.write("\nendobj\n".toByteArray(StandardCharsets.ISO_8859_1))
        }
        out.write("trailer\n<< /Root 1 0 R >>\n%%EOF\n".toByteArray(StandardCharsets.ISO_8859_1))
        return out.toByteArray()
    }

    private fun buildStreamObj(dict: String, stream: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("$dict\nstream\n".toByteArray(StandardCharsets.ISO_8859_1))
        out.write(stream)
        out.write("\nendstream".toByteArray(StandardCharsets.ISO_8859_1))
        return out.toByteArray()
    }

    private fun deflate(raw: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(raw)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n > 0) out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }
}
