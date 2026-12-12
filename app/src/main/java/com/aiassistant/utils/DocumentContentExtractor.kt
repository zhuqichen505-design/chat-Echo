package com.aiassistant.utils

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/**
 * 零依赖纯 Kotlin Office 文档内容提取器：
 * - `.docx` (Word OpenXML)：正文段落、标题层级、表格、脚注/尾注；
 * - `.xlsx` (Excel OpenXML)：按工作簿顺序读取全部工作表、共享字符串、内联字符串、公式缓存值与稀疏列对齐；
 * - `.pptx` (PowerPoint OpenXML)：按演示文稿顺序读取全部幻灯片正文、表格与演讲者备注；
 * - `.ppt` (PowerPoint 97-2003 OLE2 二进制)：内置 CFBF 容器解析 + PowerPoint Document 记录树读取
 *   `TextCharsAtom` (UTF-16LE) 与 `TextBytesAtom` (单字节文本)，同时自动探测被改后缀的 ZIP/PPTX 文件。
 */
object DocumentContentExtractor {

    private const val MAX_ZIP_ENTRIES = 2048
    private const val MAX_ZIP_ENTRY_BYTES = 32L * 1024 * 1024
    private const val MAX_ZIP_TOTAL_BYTES = 64L * 1024 * 1024

    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    private val OLE2_MAGIC = byteArrayOf(
        0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(),
        0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte()
    )

    data class ExtractionResult(
        val text: String?,
        val processingNote: String
    )

    fun isDocx(mimeType: String, fileName: String): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        return lowerName.endsWith(".docx") ||
            lowerMime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    }

    fun isXlsx(mimeType: String, fileName: String): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        return lowerName.endsWith(".xlsx") ||
            lowerMime == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }

    fun isPptx(mimeType: String, fileName: String): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        return lowerName.endsWith(".pptx") ||
            lowerMime == "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    }

    fun isLegacyPpt(mimeType: String, fileName: String): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        return lowerName.endsWith(".ppt") ||
            lowerMime == "application/vnd.ms-powerpoint"
    }

    fun isSupportedOfficeDocument(mimeType: String, fileName: String): Boolean =
        isDocx(mimeType, fileName) ||
            isXlsx(mimeType, fileName) ||
            isPptx(mimeType, fileName) ||
            isLegacyPpt(mimeType, fileName)

    fun extractFromFile(file: File, fileName: String, mimeType: String): ExtractionResult {
        if (!file.isFile) return ExtractionResult(null, "文档读取失败")
        return try {
            val magic = ByteArray(8)
            val magicRead = file.inputStream().use { it.read(magic) }
            val isZip = magicRead >= 4 && matchesMagic(magic, ZIP_MAGIC)
            val isOle2 = magicRead >= 8 && matchesMagic(magic, OLE2_MAGIC)

            when {
                isDocx(mimeType, fileName) -> {
                    if (!isZip) ExtractionResult(null, "DOCX 文件格式无效或已加密")
                    else extractDocxFromZip(readZipEntries(file))
                }
                isXlsx(mimeType, fileName) -> {
                    if (!isZip) ExtractionResult(null, "XLSX 文件格式无效或已加密")
                    else extractXlsxFromZip(readZipEntries(file))
                }
                isPptx(mimeType, fileName) -> {
                    if (isZip) extractPptxFromZip(readZipEntries(file))
                    else if (isOle2) extractLegacyPptFromBytes(file.readBytes())
                    else ExtractionResult(null, "PPTX 文件格式无效或已加密")
                }
                isLegacyPpt(mimeType, fileName) -> {
                    if (isZip) extractPptxFromZip(readZipEntries(file))
                    else if (isOle2) extractLegacyPptFromBytes(file.readBytes())
                    else ExtractionResult(null, "PPT 文件格式无效或已加密")
                }
                else -> ExtractionResult(null, "不支持的文档格式")
            }
        } catch (_: Exception) {
            ExtractionResult(null, "文档解析失败")
        }
    }

    fun extractFromBytes(bytes: ByteArray, fileName: String, mimeType: String): ExtractionResult {
        if (bytes.isEmpty()) return ExtractionResult(null, "文档内容为空")
        return try {
            val isZip = bytes.size >= 4 && matchesMagic(bytes, ZIP_MAGIC)
            val isOle2 = bytes.size >= 8 && matchesMagic(bytes, OLE2_MAGIC)
            when {
                isDocx(mimeType, fileName) -> {
                    if (!isZip) ExtractionResult(null, "DOCX 文件格式无效或已加密")
                    else extractDocxFromZip(readZipEntries(ByteArrayInputStream(bytes)))
                }
                isXlsx(mimeType, fileName) -> {
                    if (!isZip) ExtractionResult(null, "XLSX 文件格式无效或已加密")
                    else extractXlsxFromZip(readZipEntries(ByteArrayInputStream(bytes)))
                }
                isPptx(mimeType, fileName) -> {
                    if (isZip) extractPptxFromZip(readZipEntries(ByteArrayInputStream(bytes)))
                    else if (isOle2) extractLegacyPptFromBytes(bytes)
                    else ExtractionResult(null, "PPTX 文件格式无效或已加密")
                }
                isLegacyPpt(mimeType, fileName) -> {
                    if (isZip) extractPptxFromZip(readZipEntries(ByteArrayInputStream(bytes)))
                    else if (isOle2) extractLegacyPptFromBytes(bytes)
                    else ExtractionResult(null, "PPT 文件格式无效或已加密")
                }
                else -> ExtractionResult(null, "不支持的文档格式")
            }
        } catch (_: Exception) {
            ExtractionResult(null, "文档解析失败")
        }
    }

    private fun matchesMagic(data: ByteArray, magic: ByteArray): Boolean {
        if (data.size < magic.size) return false
        for (i in magic.indices) {
            if (data[i] != magic[i]) return false
        }
        return true
    }

    private fun normalizeZipPath(raw: String): String {
        val parts = raw.replace('\\', '/').split('/')
        val resolved = ArrayDeque<String>()
        for (part in parts) {
            when (part) {
                "", "." -> continue
                ".." -> if (resolved.isNotEmpty()) resolved.removeLast()
                else -> resolved.addLast(part)
            }
        }
        return resolved.joinToString("/")
    }

    private fun readZipEntries(file: File): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var count = 0
        ZipFile(file).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                if (++count > MAX_ZIP_ENTRIES) break
                val path = normalizeZipPath(entry.name)
                if (!isRelevantXmlEntry(path)) continue
                val data = zip.getInputStream(entry).use { readBoundedBytes(it, MAX_ZIP_ENTRY_BYTES) }
                totalBytes += data.size
                if (totalBytes > MAX_ZIP_TOTAL_BYTES) break
                result[path] = data
            }
        }
        return result
    }

    private fun readZipEntries(input: InputStream): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var count = 0
        ZipInputStream(input).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (++count > MAX_ZIP_ENTRIES) break
                    val path = normalizeZipPath(entry.name)
                    if (isRelevantXmlEntry(path)) {
                        val data = readBoundedBytes(zis, MAX_ZIP_ENTRY_BYTES)
                        totalBytes += data.size
                        if (totalBytes > MAX_ZIP_TOTAL_BYTES) break
                        result[path] = data
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result
    }

    private fun isRelevantXmlEntry(path: String): Boolean {
        val lower = path.lowercase(Locale.ROOT)
        return lower.endsWith(".xml") || lower.endsWith(".rels")
    }

    private fun readBoundedBytes(input: InputStream, limit: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            total += read
            require(total <= limit) { "压缩文档内容超出安全上限" }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseXml(bytes: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val parser = factory.newSAXParser()
        val safeHandler = object : DefaultHandler() {
            override fun resolveEntity(publicId: String?, systemId: String?): InputSource =
                InputSource(StringReader(""))

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                handler.startElement(uri, localName, qName, attributes)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                handler.endElement(uri, localName, qName)
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                handler.characters(ch, start, length)
            }
        }
        parser.parse(ByteArrayInputStream(bytes), safeHandler)
    }

    private fun tagName(localName: String?, qName: String?): String =
        if (!localName.isNullOrEmpty()) localName else qName.orEmpty().substringAfter(':')

    private fun attrValue(attributes: Attributes?, name: String): String? {
        if (attributes == null) return null
        for (i in 0 until attributes.length) {
            val local = attributes.getLocalName(i)
            val q = attributes.getQName(i)
            if (local == name || q == name || q.substringAfter(':') == name) {
                return attributes.getValue(i)
            }
        }
        return null
    }

    private fun parseRels(bytes: ByteArray?, baseDir: String): Map<String, String> {
        if (bytes == null) return emptyMap()
        val map = linkedMapOf<String, String>()
        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                if (tagName(localName, qName) == "Relationship") {
                    val id = attrValue(attributes, "Id") ?: return
                    val target = attrValue(attributes, "Target") ?: return
                    val targetMode = attrValue(attributes, "TargetMode")
                    if (targetMode.equals("External", ignoreCase = true)) return
                    val resolved = if (target.startsWith("/")) {
                        normalizeZipPath(target)
                    } else {
                        normalizeZipPath(if (baseDir.isBlank()) target else "$baseDir/$target")
                    }
                    map[id] = resolved
                }
            }
        })
        return map
    }

    // ==================== DOCX ====================

    private fun extractDocxFromZip(entries: Map<String, ByteArray>): ExtractionResult {
        val docBytes = entries["word/document.xml"]
            ?: return ExtractionResult(null, "DOCX 缺少正文内容")
        val sections = mutableListOf<String>()

        val mainText = parseWordXml(docBytes)
        if (mainText.isNotBlank()) sections += mainText

        val footnotes = entries["word/footnotes.xml"]?.let { parseWordNotesXml(it) }.orEmpty()
        if (footnotes.isNotBlank()) sections += "[脚注]\n$footnotes"

        val endnotes = entries["word/endnotes.xml"]?.let { parseWordNotesXml(it) }.orEmpty()
        if (endnotes.isNotBlank()) sections += "[尾注]\n$endnotes"

        val combined = sections.joinToString("\n\n").trim()
        return if (combined.isNotBlank()) {
            ExtractionResult(combined, "DOCX 已解析")
        } else {
            ExtractionResult(null, "DOCX 未提取到文字")
        }
    }

    private fun parseWordXml(bytes: ByteArray): String {
        val output = StringBuilder()
        var inParagraph = false
        var inText = false
        var skipDepth = 0
        var tableDepth = 0
        var inCell = false
        var headingLevel = 0
        val paragraphBuf = StringBuilder()
        val cellParagraphs = mutableListOf<String>()
        val rowCells = mutableListOf<String>()
        val tableRows = mutableListOf<List<String>>()

        fun flushTable() {
            if (tableRows.isEmpty()) return
            val maxCols = tableRows.maxOfOrNull { it.size } ?: 0
            if (maxCols > 0) {
                tableRows.forEachIndexed { idx, row ->
                    val padded = (0 until maxCols).map { col ->
                        row.getOrElse(col) { "" }.replace("|", "\\|").replace("\n", " ").trim()
                    }
                    output.append("| ").append(padded.joinToString(" | ")).append(" |\n")
                    if (idx == 0) {
                        output.append("| ").append(List(maxCols) { "---" }.joinToString(" | ")).append(" |\n")
                    }
                }
                output.append('\n')
            }
            tableRows.clear()
        }

        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val tag = tagName(localName, qName)
                if (skipDepth > 0) {
                    skipDepth++
                    return
                }
                when (tag) {
                    "del", "instrText", "fldData", "Fallback" -> {
                        skipDepth = 1
                        return
                    }
                    "tbl" -> {
                        tableDepth++
                        if (tableDepth == 1) tableRows.clear()
                    }
                    "tr" -> if (tableDepth == 1) rowCells.clear()
                    "tc" -> if (tableDepth == 1) {
                        inCell = true
                        cellParagraphs.clear()
                    }
                    "p" -> {
                        inParagraph = true
                        headingLevel = 0
                        paragraphBuf.setLength(0)
                    }
                    "pStyle" -> if (inParagraph && !inCell) {
                        val v = attrValue(attributes, "val").orEmpty()
                        headingLevel = parseHeadingLevel(v)
                    }
                    "t" -> if (inParagraph) inText = true
                    "tab" -> if (inParagraph) paragraphBuf.append('\t')
                    "br", "cr" -> if (inParagraph) paragraphBuf.append('\n')
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (skipDepth == 0 && inText && ch != null && length > 0) {
                    paragraphBuf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = tagName(localName, qName)
                if (skipDepth > 0) {
                    skipDepth--
                    return
                }
                when (tag) {
                    "t" -> inText = false
                    "p" -> {
                        val line = paragraphBuf.toString().trimEnd()
                        if (inCell && tableDepth == 1) {
                            if (line.isNotBlank()) cellParagraphs += line.trim()
                        } else if (line.isNotBlank()) {
                            if (headingLevel in 1..6) {
                                output.append("#".repeat(headingLevel)).append(' ')
                            }
                            output.append(line).append('\n')
                        }
                        inParagraph = false
                        paragraphBuf.setLength(0)
                    }
                    "tc" -> if (tableDepth == 1 && inCell) {
                        rowCells += cellParagraphs.joinToString(" ")
                        cellParagraphs.clear()
                        inCell = false
                    }
                    "tr" -> if (tableDepth == 1) {
                        if (rowCells.any { it.isNotBlank() }) {
                            tableRows += rowCells.toList()
                        }
                        rowCells.clear()
                    }
                    "tbl" -> {
                        if (tableDepth == 1) flushTable()
                        if (tableDepth > 0) tableDepth--
                    }
                }
            }
        })
        return output.toString().trim()
    }

    private fun parseWordNotesXml(bytes: ByteArray): String {
        val notes = mutableListOf<String>()
        var inNote = false
        var skipNote = false
        var inText = false
        val buf = StringBuilder()
        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (tagName(localName, qName)) {
                    "footnote", "endnote" -> {
                        val type = attrValue(attributes, "type")
                        skipNote = type == "separator" || type == "continuationSeparator"
                        inNote = !skipNote
                        buf.setLength(0)
                    }
                    "t" -> if (inNote) inText = true
                    "br", "cr" -> if (inNote) buf.append('\n')
                    "tab" -> if (inNote) buf.append('\t')
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (inNote && inText && ch != null && length > 0) buf.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tagName(localName, qName)) {
                    "t" -> inText = false
                    "footnote", "endnote" -> {
                        val text = buf.toString().trim()
                        if (inNote && text.isNotBlank()) notes += text
                        inNote = false
                        skipNote = false
                        buf.setLength(0)
                    }
                }
            }
        })
        return notes.joinToString("\n")
    }

    private fun parseHeadingLevel(styleVal: String): Int {
        val lower = styleVal.lowercase(Locale.ROOT).trim()
        val match = Regex("""(?:heading|标题|title)\s*([1-6])""").find(lower)
        if (match != null) return match.groupValues[1].toIntOrNull() ?: 0
        if (lower in setOf("1", "2", "3", "4", "5", "6")) return lower.toInt()
        return 0
    }

    // ==================== XLSX ====================

    private fun extractXlsxFromZip(entries: Map<String, ByteArray>): ExtractionResult {
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val workbookRels = parseRels(entries["xl/_rels/workbook.xml.rels"], "xl")

        val sheets = mutableListOf<Pair<String, String>>()
        entries["xl/workbook.xml"]?.let { wbBytes ->
            parseXml(wbBytes, object : DefaultHandler() {
                override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                    if (tagName(localName, qName) == "sheet") {
                        val name = attrValue(attributes, "name")?.ifBlank { "Sheet" } ?: "Sheet"
                        val relId = attrValue(attributes, "id")
                        val target = relId?.let { workbookRels[it] }
                        if (target != null && entries.containsKey(target)) {
                            sheets += name to target
                        }
                    }
                }
            })
        }

        if (sheets.isEmpty()) {
            entries.keys
                .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sortedBy { extractTrailingNumber(it) }
                .forEachIndexed { idx, path -> sheets += "Sheet${idx + 1}" to path }
        }

        if (sheets.isEmpty()) return ExtractionResult(null, "XLSX 缺少工作表")

        val out = StringBuilder()
        var nonEmptySheets = 0
        for ((sheetName, path) in sheets) {
            val bytes = entries[path] ?: continue
            val rows = parseWorksheetRows(bytes, sharedStrings)
            if (rows.isEmpty()) continue
            nonEmptySheets++
            if (out.isNotEmpty()) out.append("\n\n")
            out.append("### 工作表: ").append(sheetName).append('\n')
            val maxCol = rows.maxOfOrNull { it.keys.maxOrNull() ?: -1 } ?: -1
            if (maxCol < 0) continue
            if (maxCol <= 15) {
                val colCount = maxCol + 1
                rows.forEachIndexed { rIdx, rowMap ->
                    val cells = (0 until colCount).map { col ->
                        (rowMap[col] ?: "").replace("|", "\\|").replace("\r", "").replace("\n", " ").trim()
                    }
                    out.append("| ").append(cells.joinToString(" | ")).append(" |\n")
                    if (rIdx == 0) {
                        out.append("| ").append(List(colCount) { "---" }.joinToString(" | ")).append(" |\n")
                    }
                }
            } else if (maxCol <= 256) {
                rows.forEach { rowMap ->
                    val rowMax = rowMap.keys.maxOrNull() ?: return@forEach
                    val line = (0..rowMax).joinToString("\t") { col ->
                        (rowMap[col] ?: "").replace("\r", "").replace("\n", " ").replace("\t", " ").trim()
                    }
                    out.append(line).append('\n')
                }
            } else {
                // 稀疏极大列工作表：只输出非空单元格坐标，防止巨量空列填充
                rows.forEach { rowMap ->
                    val line = rowMap.entries.sortedBy { it.key }.joinToString("\t") { (col, v) ->
                        "${columnIndexToLetters(col)}=${v.replace("\r", "").replace("\n", " ").trim()}"
                    }
                    if (line.isNotBlank()) out.append(line).append('\n')
                }
            }
        }

        val text = out.toString().trim()
        return if (text.isNotBlank()) {
            ExtractionResult(text, "XLSX 已解析（${nonEmptySheets} 个工作表）")
        } else {
            ExtractionResult(null, "XLSX 未提取到数据")
        }
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        var inSi = false
        var inT = false
        var skipPhoneticDepth = 0
        val buf = StringBuilder()
        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val tag = tagName(localName, qName)
                if (skipPhoneticDepth > 0) {
                    skipPhoneticDepth++
                    return
                }
                when (tag) {
                    "rPh" -> skipPhoneticDepth = 1
                    "si" -> {
                        inSi = true
                        buf.setLength(0)
                    }
                    "t" -> if (inSi) inT = true
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (skipPhoneticDepth == 0 && inSi && inT && ch != null && length > 0) {
                    buf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = tagName(localName, qName)
                if (skipPhoneticDepth > 0) {
                    skipPhoneticDepth--
                    return
                }
                when (tag) {
                    "t" -> inT = false
                    "si" -> {
                        list += buf.toString()
                        inSi = false
                        buf.setLength(0)
                    }
                }
            }
        })
        return list
    }

    private fun parseWorksheetRows(bytes: ByteArray, sharedStrings: List<String>): List<Map<Int, String>> {
        val rows = mutableListOf<Map<Int, String>>()
        var currentRow = linkedMapOf<Int, String>()
        var inRow = false
        var inCell = false
        var cellType = ""
        var cellCol = 0
        var nextAutoCol = 0
        var inV = false
        var inIs = false
        var inIsT = false
        var inF = false
        val valueBuf = StringBuilder()
        val formulaBuf = StringBuilder()

        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (tagName(localName, qName)) {
                    "row" -> {
                        inRow = true
                        currentRow = linkedMapOf()
                        nextAutoCol = 0
                    }
                    "c" -> if (inRow) {
                        inCell = true
                        cellType = attrValue(attributes, "t").orEmpty()
                        val ref = attrValue(attributes, "r")
                        cellCol = parseCellColumnIndex(ref) ?: nextAutoCol
                        nextAutoCol = cellCol + 1
                        valueBuf.setLength(0)
                        formulaBuf.setLength(0)
                    }
                    "v" -> if (inCell) inV = true
                    "f" -> if (inCell) inF = true
                    "is" -> if (inCell) inIs = true
                    "t" -> if (inCell && inIs) inIsT = true
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (ch == null || length <= 0 || !inCell) return
                when {
                    inV || inIsT -> valueBuf.append(ch, start, length)
                    inF -> formulaBuf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tagName(localName, qName)) {
                    "v" -> inV = false
                    "f" -> inF = false
                    "t" -> inIsT = false
                    "is" -> inIs = false
                    "c" -> if (inCell) {
                        val raw = valueBuf.toString()
                        val resolved = when (cellType) {
                            "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "b" -> if (raw.trim() == "1") "TRUE" else if (raw.trim() == "0") "FALSE" else raw
                            "inlineStr", "str", "e" -> raw
                            else -> raw.ifBlank {
                                formulaBuf.toString().trim().takeIf { it.isNotEmpty() }?.let { "=$it" }.orEmpty()
                            }
                        }
                        if (resolved.isNotBlank()) {
                            currentRow[cellCol] = resolved
                        }
                        inCell = false
                    }
                    "row" -> if (inRow) {
                        if (currentRow.isNotEmpty()) {
                            rows += currentRow
                        }
                        inRow = false
                    }
                }
            }
        })
        return rows
    }

    private fun parseCellColumnIndex(ref: String?): Int? {
        if (ref.isNullOrBlank()) return null
        var col = 0
        var hasLetter = false
        for (ch in ref) {
            val upper = ch.uppercaseChar()
            if (upper in 'A'..'Z') {
                hasLetter = true
                col = col * 26 + (upper - 'A' + 1)
            } else {
                break
            }
        }
        return if (hasLetter && col > 0) col - 1 else null
    }

    private fun columnIndexToLetters(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    // ==================== PPTX ====================

    private fun extractPptxFromZip(entries: Map<String, ByteArray>): ExtractionResult {
        val presRels = parseRels(entries["ppt/_rels/presentation.xml.rels"], "ppt")
        val slidePaths = mutableListOf<String>()

        entries["ppt/presentation.xml"]?.let { presBytes ->
            parseXml(presBytes, object : DefaultHandler() {
                override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                    if (tagName(localName, qName) == "sldId") {
                        val relId = attrValue(attributes, "id") ?: return
                        val target = presRels[relId] ?: return
                        if (entries.containsKey(target)) slidePaths += target
                    }
                }
            })
        }

        if (slidePaths.isEmpty()) {
            entries.keys
                .filter { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
                .sortedBy { extractTrailingNumber(it) }
                .forEach { slidePaths += it }
        }

        if (slidePaths.isEmpty()) return ExtractionResult(null, "PPTX 未找到幻灯片")

        val slidesOut = mutableListOf<String>()
        slidePaths.forEachIndexed { idx, slidePath ->
            val slideBytes = entries[slidePath] ?: return@forEachIndexed
            val slideText = parseDrawingMlText(slideBytes)
            val slideName = slidePath.substringAfterLast('/')
            val slideRelsPath = "ppt/slides/_rels/$slideName.rels"
            val slideRels = parseRels(entries[slideRelsPath], "ppt/slides")
            val notesPath = slideRels.values.firstOrNull { it.contains("notesSlides/") && it.endsWith(".xml") }
            val notesText = notesPath?.let { entries[it] }?.let { parseDrawingMlText(it) }.orEmpty()

            if (slideText.isNotBlank() || notesText.isNotBlank()) {
                val block = buildString {
                    append("## 第 ${idx + 1} 页\n")
                    if (slideText.isNotBlank()) append(slideText)
                    if (notesText.isNotBlank()) {
                        if (slideText.isNotBlank()) append("\n\n")
                        append("[演讲者备注]\n").append(notesText)
                    }
                }
                slidesOut += block.trim()
            }
        }

        val combined = slidesOut.joinToString("\n\n").trim()
        return if (combined.isNotBlank()) {
            ExtractionResult(combined, "PPTX 已解析（共 ${slidePaths.size} 页）")
        } else {
            ExtractionResult(null, "PPTX 未提取到文字")
        }
    }

    private fun parseDrawingMlText(bytes: ByteArray): String {
        val output = StringBuilder()
        var inParagraph = false
        var inText = false
        var tableDepth = 0
        var inCell = false
        val paragraphBuf = StringBuilder()
        val cellParagraphs = mutableListOf<String>()
        val rowCells = mutableListOf<String>()
        val tableRows = mutableListOf<List<String>>()

        fun flushTable() {
            if (tableRows.isEmpty()) return
            val maxCols = tableRows.maxOfOrNull { it.size } ?: 0
            if (maxCols > 0) {
                tableRows.forEachIndexed { idx, row ->
                    val padded = (0 until maxCols).map { col ->
                        row.getOrElse(col) { "" }.replace("|", "\\|").replace("\n", " ").trim()
                    }
                    output.append("| ").append(padded.joinToString(" | ")).append(" |\n")
                    if (idx == 0) {
                        output.append("| ").append(List(maxCols) { "---" }.joinToString(" | ")).append(" |\n")
                    }
                }
                output.append('\n')
            }
            tableRows.clear()
        }

        parseXml(bytes, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (tagName(localName, qName)) {
                    "tbl" -> {
                        tableDepth++
                        if (tableDepth == 1) tableRows.clear()
                    }
                    "tr" -> if (tableDepth == 1) rowCells.clear()
                    "tc" -> if (tableDepth == 1) {
                        inCell = true
                        cellParagraphs.clear()
                    }
                    "p" -> {
                        inParagraph = true
                        paragraphBuf.setLength(0)
                    }
                    "t" -> if (inParagraph) inText = true
                    "br" -> if (inParagraph) paragraphBuf.append('\n')
                    "tab" -> if (inParagraph) paragraphBuf.append('\t')
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (inText && ch != null && length > 0) paragraphBuf.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tagName(localName, qName)) {
                    "t" -> inText = false
                    "p" -> {
                        val line = paragraphBuf.toString().trim()
                        if (inCell && tableDepth == 1) {
                            if (line.isNotBlank()) cellParagraphs += line
                        } else if (line.isNotBlank()) {
                            output.append(line).append('\n')
                        }
                        inParagraph = false
                        paragraphBuf.setLength(0)
                    }
                    "tc" -> if (tableDepth == 1 && inCell) {
                        rowCells += cellParagraphs.joinToString(" ")
                        cellParagraphs.clear()
                        inCell = false
                    }
                    "tr" -> if (tableDepth == 1) {
                        if (rowCells.any { it.isNotBlank() }) tableRows += rowCells.toList()
                        rowCells.clear()
                    }
                    "tbl" -> {
                        if (tableDepth == 1) flushTable()
                        if (tableDepth > 0) tableDepth--
                    }
                }
            }
        })
        return output.toString().trim()
    }

    private fun extractTrailingNumber(path: String): Int =
        Regex("""(\d+)\.xml$""").find(path)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE

    // ==================== Legacy PPT (OLE2 / CFBF) ====================

    private fun extractLegacyPptFromBytes(bytes: ByteArray): ExtractionResult {
        val pptStream = readOle2Stream(bytes, "PowerPoint Document")
            ?: return ExtractionResult(null, "PPT 未找到演示文稿流或文件已加密")
        val text = extractPowerPointBinaryText(pptStream)
        return if (text.isNotBlank()) {
            ExtractionResult(text, "PPT 已解析")
        } else {
            ExtractionResult(null, "PPT 未提取到文字")
        }
    }

    /**
     * 轻量 OLE2 Compound Binary File Format (CFBF) 流读取器，提取指定名称流（如 `PowerPoint Document`）。
     */
    internal fun readOle2Stream(data: ByteArray, targetStreamName: String): ByteArray? {
        if (data.size < 512 || !matchesMagic(data, OLE2_MAGIC)) return null
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val majorVersion = buf.getShort(26).toInt() and 0xFFFF
        val sectorShift = buf.getShort(30).toInt() and 0xFFFF
        val miniSectorShift = buf.getShort(32).toInt() and 0xFFFF
        if (sectorShift !in 9..16 || miniSectorShift !in 4..sectorShift) return null

        val sectorSize = 1 shl sectorShift
        val miniSectorSize = 1 shl miniSectorShift
        val firstDirSector = buf.getInt(48)
        val miniStreamCutoff = buf.getInt(56).takeIf { it > 0 } ?: 4096
        val firstMiniFatSector = buf.getInt(60)
        val firstDifatSector = buf.getInt(68)
        val numDifatSectors = buf.getInt(72).coerceAtLeast(0)

        val endOfChain = -2 // 0xFFFFFFFE
        val freeSect = -1   // 0xFFFFFFFF

        fun sectorOffset(sectorId: Int): Long = (sectorId.toLong() + 1L) * sectorSize.toLong()

        fun readSectorBytes(sectorId: Int): ByteArray? {
            if (sectorId < 0) return null
            val offset = sectorOffset(sectorId)
            if (offset < 0 || offset >= data.size) return null
            val avail = minOf(sectorSize.toLong(), data.size.toLong() - offset).toInt()
            if (avail <= 0) return null
            return data.copyOfRange(offset.toInt(), offset.toInt() + avail)
        }

        // 1. 收集所有 FAT 扇区编号（109 个头部内联 DIFAT + 扩展 DIFAT 链）
        val fatSectorIds = mutableListOf<Int>()
        for (i in 0 until 109) {
            val sid = buf.getInt(76 + i * 4)
            if (sid >= 0) fatSectorIds += sid
        }
        var difatSid = firstDifatSector
        var difatSteps = 0
        val visitedDifat = hashSetOf<Int>()
        while (difatSid >= 0 && difatSid != endOfChain && difatSid != freeSect &&
            difatSteps < numDifatSectors.coerceAtMost(1024) && visitedDifat.add(difatSid)
        ) {
            val sec = readSectorBytes(difatSid) ?: break
            val secBuf = ByteBuffer.wrap(sec).order(ByteOrder.LITTLE_ENDIAN)
            val entriesPerSec = (sec.size / 4) - 1
            for (i in 0 until entriesPerSec) {
                val sid = secBuf.getInt(i * 4)
                if (sid >= 0) fatSectorIds += sid
            }
            difatSid = if (entriesPerSec >= 0) secBuf.getInt(entriesPerSec * 4) else endOfChain
            difatSteps++
        }
        if (fatSectorIds.isEmpty()) return null

        // 2. 构建主 FAT 表（用 Long 乘法与上限防止整数溢出与 OOM）
        val entriesPerSector = sectorSize / 4
        val totalFatEntriesLong = fatSectorIds.size.toLong() * entriesPerSector.toLong()
        val maxFatEntries = 1_048_576L
        if (totalFatEntriesLong <= 0L || totalFatEntriesLong > maxFatEntries) return null
        val fat = IntArray(totalFatEntriesLong.toInt()) { freeSect }
        fatSectorIds.forEachIndexed { idx, sid ->
            val sec = readSectorBytes(sid) ?: return@forEachIndexed
            val secBuf = ByteBuffer.wrap(sec).order(ByteOrder.LITTLE_ENDIAN)
            val count = minOf(entriesPerSector, sec.size / 4)
            for (i in 0 until count) {
                fat[idx * entriesPerSector + i] = secBuf.getInt(i * 4)
            }
        }

        fun readFatChain(startSector: Int, expectedLength: Long? = null, maxBytes: Long = MAX_ZIP_TOTAL_BYTES): ByteArray {
            val effectiveLimit = if (expectedLength != null && expectedLength >= 0L) {
                minOf(expectedLength, maxBytes)
            } else {
                maxBytes
            }
            val out = ByteArrayOutputStream()
            var sid = startSector
            val visited = hashSetOf<Int>()
            while (sid >= 0 && sid < fat.size && sid != endOfChain && sid != freeSect && visited.add(sid)) {
                val sec = readSectorBytes(sid) ?: break
                val remaining = effectiveLimit - out.size().toLong()
                if (remaining <= 0L) break
                val toWrite = minOf(sec.size.toLong(), remaining).toInt()
                out.write(sec, 0, toWrite)
                if (out.size().toLong() >= effectiveLimit) break
                sid = fat[sid]
            }
            return out.toByteArray()
        }

        // 3. 解析 Directory 条目
        val dirBytes = readFatChain(firstDirSector)
        if (dirBytes.size < 128) return null
        val dirBuf = ByteBuffer.wrap(dirBytes).order(ByteOrder.LITTLE_ENDIAN)
        val dirCount = dirBytes.size / 128

        var rootStartSector = -1
        var rootSize = 0L
        var targetStartSector = -1
        var targetSize = 0L

        for (i in 0 until dirCount) {
            val base = i * 128
            val objType = dirBytes[base + 66].toInt() and 0xFF
            if (objType == 0) continue
            val nameLenBytes = (dirBuf.getShort(base + 64).toInt() and 0xFFFF).coerceIn(0, 64)
            val charBytes = (nameLenBytes - 2).coerceAtLeast(0)
            val name = if (charBytes > 0) {
                String(dirBytes, base, charBytes, Charsets.UTF_16LE).trimEnd('\u0000')
            } else ""
            val startSector = dirBuf.getInt(base + 116)
            val size = if (majorVersion >= 4) {
                dirBuf.getLong(base + 120)
            } else {
                dirBuf.getInt(base + 120).toLong() and 0xFFFFFFFFL
            }

            if (objType == 5) {
                rootStartSector = startSector
                rootSize = size
            } else if (objType == 2 && name.equals(targetStreamName, ignoreCase = true)) {
                targetStartSector = startSector
                targetSize = size
            }
        }

        if (targetStartSector < 0 || targetSize <= 0L || targetSize > MAX_ZIP_TOTAL_BYTES) return null

        // 4. 按流大小走主 FAT 或 MiniFAT 读取
        if (targetSize >= miniStreamCutoff || rootStartSector < 0 || firstMiniFatSector < 0) {
            return readFatChain(targetStartSector, targetSize)
        }

        if (rootSize < 0L || rootSize > MAX_ZIP_TOTAL_BYTES) return null
        val miniStream = readFatChain(rootStartSector, rootSize)
        val miniFatBytes = readFatChain(firstMiniFatSector)
        val miniFatBuf = ByteBuffer.wrap(miniFatBytes).order(ByteOrder.LITTLE_ENDIAN)
        val miniFat = IntArray(miniFatBytes.size / 4) { miniFatBuf.getInt(it * 4) }

        val out = ByteArrayOutputStream()
        var msid = targetStartSector
        val visitedMini = hashSetOf<Int>()
        while (msid >= 0 && msid < miniFat.size && msid != endOfChain && msid != freeSect && visitedMini.add(msid)) {
            val offsetLong = msid.toLong() * miniSectorSize.toLong()
            if (offsetLong < 0L || offsetLong >= miniStream.size.toLong()) break
            val offset = offsetLong.toInt()
            val avail = minOf(miniSectorSize, miniStream.size - offset)
            val remaining = targetSize - out.size().toLong()
            if (remaining <= 0L) break
            out.write(miniStream, offset, minOf(avail.toLong(), remaining).toInt())
            if (out.size().toLong() >= targetSize) break
            msid = miniFat[msid]
        }
        return out.toByteArray()
    }

    /**
     * 解析二进制 `PowerPoint Document` 流中的记录树：
     * - `0x0FA0` (`TextCharsAtom`)：UTF-16LE 正文；
     * - `0x0FA8` (`TextBytesAtom`)：单字节拉丁正文；
     * - 跳过母版容器 `0x03F8` (`MainMaster`) 占位模板文本；
     * - 按 `SlideListWithText (0x0FF0)` / `SlideContainer (0x03EE)` 组织幻灯片并去重增量保存残影。
     */
    internal fun extractPowerPointBinaryText(stream: ByteArray): String {
        val buf = ByteBuffer.wrap(stream).order(ByteOrder.LITTLE_ENDIAN)
        val seenTexts = LinkedHashSet<String>()
        val slideGroups = mutableListOf<MutableList<String>>()
        val fallbackLines = mutableListOf<String>()

        fun normalizePptText(raw: String): String = raw
            .replace('\r', '\n')
            .replace('\u000B', '\n')
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")

        fun recordLine(text: String, targetGroup: MutableList<String>?) {
            val clean = normalizePptText(text)
            if (clean.isBlank()) return
            if (!seenTexts.add(clean)) return
            if (targetGroup != null) targetGroup += clean else fallbackLines += clean
        }

        fun walk(start: Int, end: Int, inMaster: Boolean, currentSlideGroup: MutableList<String>?, depth: Int) {
            if (depth > 32) return
            var pos = start
            var activeGroup = currentSlideGroup
            while (pos + 8 <= end) {
                val verAndInstance = buf.getShort(pos).toInt() and 0xFFFF
                val recVer = verAndInstance and 0x0F
                val recType = buf.getShort(pos + 2).toInt() and 0xFFFF
                val recLenLong = buf.getInt(pos + 4).toLong() and 0xFFFFFFFFL
                val payloadStart = pos + 8
                val payloadEndLong = payloadStart.toLong() + recLenLong
                if (payloadEndLong > end.toLong() || payloadEndLong < payloadStart.toLong()) break
                val payloadEnd = payloadEndLong.toInt()

                if (recVer == 0x0F) {
                    val childIsMaster = inMaster || recType == 0x03F8 || recType == 0x0FC9
                    when (recType) {
                        0x03EE -> { // SlideContainer
                            val group = mutableListOf<String>()
                            walk(payloadStart, payloadEnd, childIsMaster, group, depth + 1)
                            if (group.isNotEmpty()) slideGroups += group
                        }
                        0x0FF0 -> { // SlideListWithText
                            walk(payloadStart, payloadEnd, childIsMaster, null, depth + 1)
                        }
                        else -> {
                            walk(payloadStart, payloadEnd, childIsMaster, activeGroup, depth + 1)
                        }
                    }
                } else if (!inMaster) {
                    when (recType) {
                        0x03F3 -> { // SlidePersistAtom inside SlideListWithText
                            val group = mutableListOf<String>()
                            slideGroups += group
                            activeGroup = group
                        }
                        0x0FA0 -> { // TextCharsAtom (UTF-16LE)
                            val byteLen = (payloadEnd - payloadStart) and 0x7FFFFFFE
                            if (byteLen > 0) {
                                val text = String(stream, payloadStart, byteLen, Charsets.UTF_16LE)
                                recordLine(text, activeGroup)
                            }
                        }
                        0x0FA8 -> { // TextBytesAtom (ISO-8859-1 / Windows-1252)
                            val byteLen = payloadEnd - payloadStart
                            if (byteLen > 0) {
                                val text = String(stream, payloadStart, byteLen, Charsets.ISO_8859_1)
                                recordLine(text, activeGroup)
                            }
                        }
                    }
                }
                pos = payloadEnd
            }
        }

        walk(0, stream.size, inMaster = false, currentSlideGroup = null, depth = 0)

        val nonEmptySlides = slideGroups.filter { it.isNotEmpty() }
        val result = StringBuilder()
        if (nonEmptySlides.isNotEmpty()) {
            nonEmptySlides.forEachIndexed { idx, lines ->
                if (result.isNotEmpty()) result.append("\n\n")
                result.append("## 第 ${idx + 1} 页\n").append(lines.joinToString("\n"))
            }
        }
        if (fallbackLines.isNotEmpty()) {
            if (result.isNotEmpty()) result.append("\n\n")
            result.append(fallbackLines.joinToString("\n"))
        }
        return result.toString().trim()
    }
}
