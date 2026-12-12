package com.aiassistant.utils

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater

/**
 * 零依赖纯 Kotlin PDF 内嵌文本提取器：
 * - 支持 PDF 1.4 常规间接对象与 PDF 1.5+ `/Type /ObjStm` 压缩对象流；
 * - 支持 `/FlateDecode`（含 PNG 行预测器）、`/ASCIIHexDecode`、`/ASCII85Decode` 与未压缩流；
 * - 支持页面树 `/Root -> /Pages -> /Kids` 精确页序与继承 `/Resources`；
 * - 支持字体 `/ToUnicode` CMap（`beginbfchar` / `beginbfrange` 单字节与双字节 CID 中英文映射）、
 *   `WinAnsiEncoding` / `/Differences` 及 Form XObject (`Do`) 嵌套文本；
 * - 按页返回结果，未提取到有效可读文字的页面（如纯扫描图）标记为需要 OCR 回退，彻底取消 5 页限制。
 */
object PdfTextExtractor {

    private const val MAX_DECOMPRESSED_STREAM_BYTES = 32 * 1024 * 1024
    private const val MAX_TOTAL_DECOMPRESSED_BYTES = 128 * 1024 * 1024

    data class PdfExtractionResult(
        val totalPages: Int,
        val pageTexts: Map<Int, String>,
        val pagesNeedingOcr: List<Int>
    )

    private data class RawObject(
        val dict: String,
        val streamBytes: ByteArray?,
        val body: String
    )

    private class FontDecoder(
        private val bfChar: Map<Int, String>,
        private val bfRanges: List<BfRange>,
        private val isTwoByte: Boolean,
        private val differences: Map<Int, String>
    ) {
        data class BfRange(val start: Int, val end: Int, val dstStart: Int?, val dstArray: List<String>?)

        fun decode(rawBytes: ByteArray): String {
            if (rawBytes.isEmpty()) return ""
            // UTF-16BE BOM
            if (rawBytes.size >= 2 && (rawBytes[0].toInt() and 0xFF) == 0xFE && (rawBytes[1].toInt() and 0xFF) == 0xFF) {
                val len = (rawBytes.size - 2) and 0x7FFFFFFE
                if (len > 0) return String(rawBytes, 2, len, StandardCharsets.UTF_16BE)
            }
            val sb = StringBuilder(rawBytes.size)
            val useTwoByte = isTwoByte && rawBytes.size >= 2
            if (useTwoByte) {
                var i = 0
                while (i + 1 < rawBytes.size) {
                    val code = ((rawBytes[i].toInt() and 0xFF) shl 8) or (rawBytes[i + 1].toInt() and 0xFF)
                    val mapped = lookupCMap(code)
                    if (mapped != null) {
                        sb.append(mapped)
                    } else if (code in 0x20..0x7E) {
                        sb.append(code.toChar())
                    }
                    i += 2
                }
            } else {
                for (b in rawBytes) {
                    val code = b.toInt() and 0xFF
                    val mapped = lookupCMap(code) ?: differences[code]
                    if (mapped != null) {
                        sb.append(mapped)
                    } else {
                        sb.append(winAnsiChar(code))
                    }
                }
            }
            return sb.toString()
        }

        private fun lookupCMap(code: Int): String? {
            bfChar[code]?.let { return it }
            for (r in bfRanges) {
                if (code in r.start..r.end) {
                    val offset = code - r.start
                    if (r.dstArray != null) {
                        return r.dstArray.getOrNull(offset)
                    }
                    if (r.dstStart != null) {
                        val cp = r.dstStart + offset
                        return if (Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else null
                    }
                }
            }
            return null
        }
    }

    fun extractFromFile(file: File): PdfExtractionResult {
        if (!file.isFile) return PdfExtractionResult(0, emptyMap(), emptyList())
        if (file.length() > AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES) {
            return PdfExtractionResult(0, emptyMap(), emptyList())
        }
        return try {
            extractFromBytes(file.readBytes())
        } catch (_: Exception) {
            PdfExtractionResult(0, emptyMap(), emptyList())
        } catch (_: OutOfMemoryError) {
            PdfExtractionResult(0, emptyMap(), emptyList())
        }
    }

    fun extractFromBytes(pdfBytes: ByteArray): PdfExtractionResult {
        return try {
            extractFromBytesInternal(pdfBytes)
        } catch (_: Exception) {
            PdfExtractionResult(0, emptyMap(), emptyList())
        } catch (_: OutOfMemoryError) {
            PdfExtractionResult(0, emptyMap(), emptyList())
        }
    }

    private fun extractFromBytesInternal(pdfBytes: ByteArray): PdfExtractionResult {
        if (pdfBytes.size < 16) return PdfExtractionResult(0, emptyMap(), emptyList())
        val latin = String(pdfBytes, StandardCharsets.ISO_8859_1)
        if (!latin.contains("%PDF-")) return PdfExtractionResult(0, emptyMap(), emptyList())

        val totalDecompressed = longArrayOf(0L)
        val objects = parseIndirectObjects(pdfBytes, latin)
        expandObjectStreams(objects, totalDecompressed)

        val pageEntries = collectOrderedPages(objects, latin)
        if (pageEntries.isEmpty()) {
            return PdfExtractionResult(0, emptyMap(), emptyList())
        }

        val fontCache = hashMapOf<Int, FontDecoder>()
        val pageTexts = linkedMapOf<Int, String>()
        val pagesNeedingOcr = mutableListOf<Int>()

        pageEntries.forEachIndexed { pageIndex, (pageObj, inheritedResources) ->
            val resourcesDict = resolveResourcesDict(pageObj.dict, inheritedResources, objects)
            val fonts = resolveFontMap(resourcesDict, objects, fontCache, totalDecompressed)
            val xObjects = resolveSubDictRefs(resourcesDict, "XObject", objects)

            val contentRefs = resolveContentRefs(pageObj.dict, objects)
            val combinedContent = ByteArrayOutputStream()
            for (ref in contentRefs) {
                val obj = objects[ref] ?: continue
                val stream = decodeStream(obj, totalDecompressed) ?: continue
                combinedContent.write(stream)
                combinedContent.write('\n'.code)
            }
            val rawText = if (combinedContent.size() > 0) {
                extractTextFromContentStream(
                    streamBytes = combinedContent.toByteArray(),
                    fonts = fonts,
                    xObjects = xObjects,
                    objects = objects,
                    fontCache = fontCache,
                    totalDecompressed = totalDecompressed,
                    depth = 0
                )
            } else ""

            val cleaned = cleanExtractedPageText(rawText)
            if (isMeaningfulText(cleaned)) {
                pageTexts[pageIndex] = cleaned
            } else {
                pagesNeedingOcr += pageIndex
            }
        }

        return PdfExtractionResult(
            totalPages = pageEntries.size,
            pageTexts = pageTexts,
            pagesNeedingOcr = pagesNeedingOcr
        )
    }

    private fun parseIndirectObjects(pdfBytes: ByteArray, latin: String): MutableMap<Int, RawObject> {
        val objects = linkedMapOf<Int, RawObject>()
        val objRegex = Regex("""(?:^|[\r\n\s])(\d+)\s+(\d+)\s+obj\b""")
        val matches = objRegex.findAll(latin).toList()
        for (i in matches.indices) {
            val m = matches[i]
            val objNum = m.groupValues[1].toIntOrNull() ?: continue
            val contentStart = m.range.last + 1
            val nextBoundary = if (i + 1 < matches.size) matches[i + 1].range.first else latin.length
            val endObjIdx = latin.indexOf("endobj", contentStart).takeIf { it in contentStart..nextBoundary }
                ?: nextBoundary
            val slice = latin.substring(contentStart, endObjIdx)

            val streamKeywordIdx = findStreamKeyword(slice)
            if (streamKeywordIdx >= 0) {
                val dictPart = slice.substring(0, streamKeywordIdx).trim()
                var dataStart = contentStart + streamKeywordIdx + 6
                if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\r'.code.toByte()) dataStart++
                if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\n'.code.toByte()) dataStart++
                val endStreamRel = slice.lastIndexOf("endstream")
                var dataEnd = if (endStreamRel > streamKeywordIdx) contentStart + endStreamRel else endObjIdx
                while (dataEnd > dataStart && (pdfBytes[dataEnd - 1] == '\n'.code.toByte() || pdfBytes[dataEnd - 1] == '\r'.code.toByte())) {
                    dataEnd--
                }
                val streamData = if (dataEnd > dataStart && dataEnd <= pdfBytes.size) {
                    pdfBytes.copyOfRange(dataStart, dataEnd)
                } else ByteArray(0)
                objects[objNum] = RawObject(dict = dictPart, streamBytes = streamData, body = dictPart)
            } else {
                val trimmed = slice.trim()
                objects[objNum] = RawObject(dict = trimmed, streamBytes = null, body = trimmed)
            }
        }
        return objects
    }

    private fun findStreamKeyword(slice: String): Int {
        var idx = 0
        while (idx < slice.length) {
            val found = slice.indexOf("stream", idx)
            if (found < 0) return -1
            val beforeOk = found == 0 || slice[found - 1].isWhitespace() || slice[found - 1] == '>'
            val afterIdx = found + 6
            val afterOk = afterIdx < slice.length && (slice[afterIdx] == '\r' || slice[afterIdx] == '\n')
            val notEndStream = found < 3 || slice.substring(found - 3, found) != "end"
            if (beforeOk && afterOk && notEndStream) return found
            idx = found + 6
        }
        return -1
    }

    private fun expandObjectStreams(objects: MutableMap<Int, RawObject>, totalDecompressed: LongArray) {
        val objStreams = objects.values.filter {
            it.streamBytes != null && Regex("""/Type\s*/ObjStm\b""").containsMatchIn(it.dict)
        }
        for (objStm in objStreams) {
            val n = Regex("""/N\s+(\d+)""").find(objStm.dict)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            val first = Regex("""/First\s+(\d+)""").find(objStm.dict)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            val decoded = decodeStream(objStm, totalDecompressed) ?: continue
            if (first <= 0 || first > decoded.size) continue
            val header = String(decoded, 0, first, StandardCharsets.ISO_8859_1)
            val nums = Regex("""\d+""").findAll(header).mapNotNull { it.value.toIntOrNull() }.toList()
            val pairCount = minOf(n, nums.size / 2)
            for (i in 0 until pairCount) {
                val objNum = nums[i * 2]
                val relOffset = nums[i * 2 + 1]
                val start = first + relOffset
                val end = if (i + 1 < pairCount) first + nums[(i + 1) * 2 + 1] else decoded.size
                if (start in first..decoded.size && end in start..decoded.size && !objects.containsKey(objNum)) {
                    val body = String(decoded, start, end - start, StandardCharsets.ISO_8859_1).trim()
                    objects[objNum] = RawObject(dict = body, streamBytes = null, body = body)
                }
            }
        }
    }

    private fun collectOrderedPages(objects: Map<Int, RawObject>, latin: String): List<Pair<RawObject, String?>> {
        val rootRef = Regex("""/Root\s+(\d+)\s+\d+\s+R""").findAll(latin).lastOrNull()
            ?.groupValues?.get(1)?.toIntOrNull()
        val catalogObj = rootRef?.let { objects[it] }
            ?: objects.values.firstOrNull { Regex("""/Type\s*/Catalog\b""").containsMatchIn(it.dict) }
        val pagesRef = catalogObj?.dict?.let { Regex("""/Pages\s+(\d+)\s+\d+\s+R""").find(it)?.groupValues?.get(1)?.toIntOrNull() }

        val pages = mutableListOf<Pair<RawObject, String?>>()
        if (pagesRef != null) {
            val visited = hashSetOf<Int>()
            fun walkNode(nodeRef: Int, inheritedRes: String?) {
                if (!visited.add(nodeRef)) return
                val node = objects[nodeRef] ?: return
                val ownRes = extractNamedValue(node.dict, "Resources") ?: inheritedRes
                val kidsBlock = extractNamedArray(node.dict, "Kids")
                if (kidsBlock != null) {
                    val kidRefs = Regex("""(\d+)\s+\d+\s+R""").findAll(kidsBlock).mapNotNull { it.groupValues[1].toIntOrNull() }
                    for (kid in kidRefs) walkNode(kid, ownRes)
                } else if (Regex("""/Type\s*/Page\b(?!s)""").containsMatchIn(node.dict)) {
                    pages += node to ownRes
                }
            }
            walkNode(pagesRef, null)
        }

        if (pages.isEmpty()) {
            objects.entries.sortedBy { it.key }.forEach { (_, obj) ->
                if (Regex("""/Type\s*/Page\b(?!s)""").containsMatchIn(obj.dict)) {
                    pages += obj to null
                }
            }
        }
        return pages
    }

    private fun resolveResourcesDict(pageDict: String, inheritedRes: String?, objects: Map<Int, RawObject>): String {
        val raw = extractNamedValue(pageDict, "Resources") ?: inheritedRes ?: return ""
        val ref = Regex("""^(\d+)\s+\d+\s+R$""").find(raw.trim())?.groupValues?.get(1)?.toIntOrNull()
        return if (ref != null) objects[ref]?.dict.orEmpty() else raw
    }

    private fun resolveSubDictRefs(resourcesDict: String, key: String, objects: Map<Int, RawObject>): Map<String, Int> {
        val raw = extractNamedValue(resourcesDict, key) ?: return emptyMap()
        val dictStr = Regex("""^(\d+)\s+\d+\s+R$""").find(raw.trim())?.groupValues?.get(1)?.toIntOrNull()
            ?.let { objects[it]?.dict } ?: raw
        val result = linkedMapOf<String, Int>()
        Regex("""/([A-Za-z0-9_.+-]+)\s+(\d+)\s+\d+\s+R""").findAll(dictStr).forEach { m ->
            val num = m.groupValues[2].toIntOrNull()
            if (num != null) result[m.groupValues[1]] = num
        }
        return result
    }

    private fun resolveFontMap(
        resourcesDict: String,
        objects: Map<Int, RawObject>,
        fontCache: MutableMap<Int, FontDecoder>,
        totalDecompressed: LongArray
    ): Map<String, FontDecoder> {
        val refs = resolveSubDictRefs(resourcesDict, "Font", objects)
        val result = linkedMapOf<String, FontDecoder>()
        for ((fontName, objNum) in refs) {
            result[fontName] = fontCache.getOrPut(objNum) {
                buildFontDecoder(objects[objNum], objects, totalDecompressed)
            }
        }
        return result
    }

    private fun buildFontDecoder(
        fontObj: RawObject?,
        objects: Map<Int, RawObject>,
        totalDecompressed: LongArray
    ): FontDecoder {
        if (fontObj == null) return FontDecoder(emptyMap(), emptyList(), false, emptyMap())
        val dict = fontObj.dict
        val isType0 = Regex("""/Subtype\s*/Type0\b""").containsMatchIn(dict)
        val isIdentityH = Regex("""/Encoding\s*/Identity-[HV]\b""").containsMatchIn(dict)

        val bfChar = hashMapOf<Int, String>()
        val bfRanges = mutableListOf<FontDecoder.BfRange>()
        var cmapTwoByte = false

        val toUnicodeRef = Regex("""/ToUnicode\s+(\d+)\s+\d+\s+R""").find(dict)?.groupValues?.get(1)?.toIntOrNull()
        if (toUnicodeRef != null) {
            val cmapBytes = objects[toUnicodeRef]?.let { decodeStream(it, totalDecompressed) }
            if (cmapBytes != null) {
                cmapTwoByte = parseToUnicodeCMap(String(cmapBytes, StandardCharsets.ISO_8859_1), bfChar, bfRanges)
            }
        }

        val differences = hashMapOf<Int, String>()
        val encRaw = extractNamedValue(dict, "Encoding")
        val encDict = encRaw?.let { raw ->
            Regex("""^(\d+)\s+\d+\s+R$""").find(raw.trim())?.groupValues?.get(1)?.toIntOrNull()
                ?.let { objects[it]?.dict } ?: raw
        }
        if (encDict != null) {
            val diffArray = extractNamedArray(encDict, "Differences")
            if (diffArray != null) parseEncodingDifferences(diffArray, differences)
        }

        return FontDecoder(
            bfChar = bfChar,
            bfRanges = bfRanges,
            isTwoByte = isType0 || isIdentityH || cmapTwoByte,
            differences = differences
        )
    }

    private fun parseToUnicodeCMap(
        cmap: String,
        bfChar: MutableMap<Int, String>,
        bfRanges: MutableList<FontDecoder.BfRange>
    ): Boolean {
        var twoByte = false
        Regex("""begincodespacerange([\s\S]*?)endcodespacerange""").findAll(cmap).forEach { m ->
            Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").findAll(m.groupValues[1]).forEach { pair ->
                if (pair.groupValues[1].length >= 4) twoByte = true
            }
        }

        Regex("""beginbfchar([\s\S]*?)endbfchar""").findAll(cmap).forEach { m ->
            Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""").findAll(m.groupValues[1]).forEach { entry ->
                val srcHex = entry.groupValues[1]
                val dstHex = entry.groupValues[2]
                if (srcHex.length >= 4) twoByte = true
                val srcCode = srcHex.toIntOrNull(16) ?: return@forEach
                val dstStr = hexToUnicodeString(dstHex)
                if (dstStr.isNotEmpty()) bfChar[srcCode] = dstStr
            }
        }

        Regex("""beginbfrange([\s\S]*?)endbfrange""").findAll(cmap).forEach { m ->
            val block = m.groupValues[1]
            val rangeRegex = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*(?:<([0-9A-Fa-f]+)>|\[([\s\S]*?)])""")
            rangeRegex.findAll(block).forEach { entry ->
                val startHex = entry.groupValues[1]
                val endHex = entry.groupValues[2]
                if (startHex.length >= 4) twoByte = true
                val start = startHex.toIntOrNull(16) ?: return@forEach
                val end = endHex.toIntOrNull(16) ?: return@forEach
                if (end < start) return@forEach
                val singleDst = entry.groupValues[3]
                val arrDst = entry.groupValues[4]
                if (singleDst.isNotEmpty()) {
                    val dstStart = singleDst.toIntOrNull(16)
                    if (dstStart != null) {
                        bfRanges += FontDecoder.BfRange(start, end, dstStart, null)
                    }
                } else if (arrDst.isNotEmpty()) {
                    val mapped = Regex("""<([0-9A-Fa-f]+)>""").findAll(arrDst)
                        .map { hexToUnicodeString(it.groupValues[1]) }
                        .toList()
                    bfRanges += FontDecoder.BfRange(start, end, null, mapped)
                }
            }
        }
        return twoByte
    }

    private fun hexToUnicodeString(hex: String): String {
        val normalized = if (hex.length % 2 == 1) "0$hex" else hex
        val bytes = ByteArray(normalized.length / 2) { i ->
            normalized.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return when {
            bytes.size == 1 -> (bytes[0].toInt() and 0xFF).toChar().toString()
            bytes.size % 2 == 0 -> String(bytes, StandardCharsets.UTF_16BE)
            else -> String(bytes, StandardCharsets.ISO_8859_1)
        }
    }

    private fun parseEncodingDifferences(diffArray: String, out: MutableMap<Int, String>) {
        var code = 0
        Regex("""(\d+)|/([A-Za-z0-9_.]+)""").findAll(diffArray).forEach { m ->
            if (m.groupValues[1].isNotEmpty()) {
                code = m.groupValues[1].toIntOrNull() ?: code
            } else {
                val glyph = m.groupValues[2]
                glyphNameToUnicode(glyph)?.let { out[code] = it }
                code++
            }
        }
    }

    private fun glyphNameToUnicode(name: String): String? {
        if (name.length == 1) return name
        if (name.startsWith("uni") && name.length == 7) {
            return name.substring(3).toIntOrNull(16)?.toChar()?.toString()
        }
        return when (name) {
            "space", "nbspace" -> " "
            "period" -> "."
            "comma" -> ","
            "colon" -> ":"
            "semicolon" -> ";"
            "hyphen", "minus" -> "-"
            "endash" -> "–"
            "emdash" -> "—"
            "slash" -> "/"
            "backslash" -> "\\"
            "parenleft" -> "("
            "parenright" -> ")"
            "bracketleft" -> "["
            "bracketright" -> "]"
            "quotesingle", "quoteright" -> "'"
            "quoteleft" -> "‘"
            "quotedbl" -> "\""
            "quotedblleft" -> "“"
            "quotedblright" -> "”"
            "fi" -> "fi"
            "fl" -> "fl"
            "bullet" -> "•"
            "zero" -> "0"
            "one" -> "1"
            "two" -> "2"
            "three" -> "3"
            "four" -> "4"
            "five" -> "5"
            "six" -> "6"
            "seven" -> "7"
            "eight" -> "8"
            "nine" -> "9"
            else -> null
        }
    }

    private fun resolveContentRefs(pageDict: String, objects: Map<Int, RawObject>): List<Int> {
        val raw = extractNamedValue(pageDict, "Contents") ?: return emptyList()
        val directRefs = Regex("""(\d+)\s+\d+\s+R""").findAll(raw).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
        val resolved = mutableListOf<Int>()
        for (ref in directRefs) {
            val obj = objects[ref]
            if (obj != null && obj.streamBytes == null && obj.body.trimStart().startsWith("[")) {
                Regex("""(\d+)\s+\d+\s+R""").findAll(obj.body)
                    .mapNotNull { it.groupValues[1].toIntOrNull() }
                    .forEach { resolved += it }
            } else {
                resolved += ref
            }
        }
        return resolved
    }

    private fun decodeStream(obj: RawObject, totalDecompressed: LongArray): ByteArray? {
        val raw = obj.streamBytes ?: return null
        if (raw.isEmpty()) return raw
        val filters = extractFilters(obj.dict)
        var current = raw
        for (filter in filters) {
            current = when (filter) {
                "FlateDecode", "Fl" -> inflateBytes(current, totalDecompressed) ?: return null
                "ASCIIHexDecode", "AHx" -> decodeAsciiHex(current, totalDecompressed) ?: return null
                "ASCII85Decode", "A85" -> decodeAscii85(current, totalDecompressed) ?: return null
                else -> return null
            }
        }
        val predictor = Regex("""/Predictor\s+(\d+)""").find(obj.dict)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        if (predictor >= 10) {
            val columns = Regex("""/Columns\s+(\d+)""").find(obj.dict)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            current = applyPngPredictor(current, columns)
        }
        return current
    }

    private fun extractFilters(dict: String): List<String> {
        val raw = extractNamedValue(dict, "Filter") ?: return emptyList()
        return Regex("""/([A-Za-z0-9]+)""").findAll(raw).map { it.groupValues[1] }.toList()
    }

    private fun inflateBytes(data: ByteArray, totalDecompressed: LongArray): ByteArray? {
        fun tryInflate(nowrap: Boolean): ByteArray? {
            val inflater = Inflater(nowrap)
            try {
                inflater.setInput(data)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var streamBytes = 0
                while (!inflater.finished()) {
                    val count = inflater.inflate(buf)
                    if (count > 0) {
                        streamBytes += count
                        totalDecompressed[0] += count
                        if (streamBytes > MAX_DECOMPRESSED_STREAM_BYTES || totalDecompressed[0] > MAX_TOTAL_DECOMPRESSED_BYTES) {
                            return null
                        }
                        out.write(buf, 0, count)
                    } else if (inflater.needsInput() || inflater.needsDictionary()) {
                        break
                    }
                }
                return out.toByteArray()
            } catch (_: Exception) {
                return null
            } finally {
                inflater.end()
            }
        }
        return tryInflate(false)?.takeIf { it.isNotEmpty() } ?: tryInflate(true)
    }

    private fun decodeAsciiHex(data: ByteArray, totalDecompressed: LongArray): ByteArray? {
        val out = ByteArrayOutputStream()
        var high = -1
        for (b in data) {
            val ch = (b.toInt() and 0xFF).toChar()
            if (ch == '>') break
            val digit = Character.digit(ch, 16)
            if (digit < 0) continue
            if (high < 0) {
                high = digit
            } else {
                out.write((high shl 4) or digit)
                totalDecompressed[0] += 1L
                if (out.size() > MAX_DECOMPRESSED_STREAM_BYTES || totalDecompressed[0] > MAX_TOTAL_DECOMPRESSED_BYTES) {
                    return null
                }
                high = -1
            }
        }
        if (high >= 0) {
            out.write(high shl 4)
            totalDecompressed[0] += 1L
        }
        return out.toByteArray()
    }

    private fun decodeAscii85(data: ByteArray, totalDecompressed: LongArray): ByteArray? {
        val out = ByteArrayOutputStream()
        val group = IntArray(5)
        var count = 0
        var i = 0
        while (i < data.size) {
            val c = data[i].toInt() and 0xFF
            i++
            if (c <= 32) continue
            if (c == '~'.code) break
            if (c == 'z'.code && count == 0) {
                out.write(0); out.write(0); out.write(0); out.write(0)
                totalDecompressed[0] += 4L
                if (out.size() > MAX_DECOMPRESSED_STREAM_BYTES || totalDecompressed[0] > MAX_TOTAL_DECOMPRESSED_BYTES) {
                    return null
                }
                continue
            }
            if (c < 33 || c > 117) continue
            group[count++] = c - 33
            if (count == 5) {
                var v = 0L
                for (k in 0 until 5) v = v * 85L + group[k]
                out.write(((v shr 24) and 0xFF).toInt())
                out.write(((v shr 16) and 0xFF).toInt())
                out.write(((v shr 8) and 0xFF).toInt())
                out.write((v and 0xFF).toInt())
                totalDecompressed[0] += 4L
                if (out.size() > MAX_DECOMPRESSED_STREAM_BYTES || totalDecompressed[0] > MAX_TOTAL_DECOMPRESSED_BYTES) {
                    return null
                }
                count = 0
            }
        }
        if (count > 1) {
            for (k in count until 5) group[k] = 84
            var v = 0L
            for (k in 0 until 5) v = v * 85L + group[k]
            for (k in 0 until count - 1) {
                out.write(((v shr (24 - k * 8)) and 0xFF).toInt())
                totalDecompressed[0] += 1L
            }
        }
        return out.toByteArray()
    }

    private fun applyPngPredictor(data: ByteArray, columns: Int): ByteArray {
        if (columns <= 0 || columns > 1_048_576) return data
        val rowBytes = columns + 1
        val out = ByteArrayOutputStream()
        var prev = ByteArray(columns)
        var offset = 0
        while (offset + 1 < data.size) {
            val filterType = data[offset].toInt() and 0xFF
            val len = minOf(columns, data.size - offset - 1)
            val cur = ByteArray(columns)
            for (i in 0 until len) {
                val raw = data[offset + 1 + i].toInt() and 0xFF
                val left = if (i > 0) cur[i - 1].toInt() and 0xFF else 0
                val up = prev[i].toInt() and 0xFF
                val upLeft = if (i > 0) prev[i - 1].toInt() and 0xFF else 0
                cur[i] = when (filterType) {
                    1 -> ((raw + left) and 0xFF).toByte()
                    2 -> ((raw + up) and 0xFF).toByte()
                    3 -> ((raw + ((left + up) / 2)) and 0xFF).toByte()
                    4 -> ((raw + paeth(left, up, upLeft)) and 0xFF).toByte()
                    else -> raw.toByte()
                }
            }
            out.write(cur, 0, len)
            prev = cur
            offset += rowBytes
        }
        return out.toByteArray()
    }

    private fun paeth(a: Int, b: Int, c: Int): Int {
        val p = a + b - c
        val pa = kotlin.math.abs(p - a)
        val pb = kotlin.math.abs(p - b)
        val pc = kotlin.math.abs(p - c)
        return when {
            pa <= pb && pa <= pc -> a
            pb <= pc -> b
            else -> c
        }
    }

    // ==================== Content Stream Parser ====================

    private sealed interface Token {
        data class Str(val bytes: ByteArray) : Token
        data class Name(val name: String) : Token
        data class Num(val value: Double) : Token
        data class Arr(val items: List<Token>) : Token
        data class Op(val op: String) : Token
    }

    private fun extractTextFromContentStream(
        streamBytes: ByteArray,
        fonts: Map<String, FontDecoder>,
        xObjects: Map<String, Int>,
        objects: Map<Int, RawObject>,
        fontCache: MutableMap<Int, FontDecoder>,
        totalDecompressed: LongArray,
        depth: Int
    ): String {
        if (depth > 4) return ""
        val tokens = tokenizeContentStream(streamBytes)
        val defaultFont = FontDecoder(emptyMap(), emptyList(), false, emptyMap())
        var currentFont = defaultFont
        var inTextBlock = false
        var lastTmY: Double? = null
        val operands = mutableListOf<Token>()
        val out = StringBuilder()

        fun appendNewlineIfNeeded() {
            if (out.isNotEmpty() && !out.endsWith("\n")) out.append('\n')
        }

        for (tok in tokens) {
            if (tok !is Token.Op) {
                operands += tok
                if (operands.size > 64) operands.removeAt(0)
                continue
            }
            when (tok.op) {
                "BT" -> {
                    inTextBlock = true
                    lastTmY = null
                }
                "ET" -> {
                    if (inTextBlock) appendNewlineIfNeeded()
                    inTextBlock = false
                }
                "Tf" -> {
                    val fontName = operands.dropLast(1).lastOrNull() as? Token.Name
                    if (fontName != null) {
                        currentFont = fonts[fontName.name] ?: defaultFont
                    }
                }
                "Td", "TD" -> {
                    val ty = (operands.lastOrNull() as? Token.Num)?.value ?: 0.0
                    if (kotlin.math.abs(ty) > 0.5) appendNewlineIfNeeded()
                }
                "T*" -> appendNewlineIfNeeded()
                "Tm" -> {
                    val ty = (operands.lastOrNull() as? Token.Num)?.value
                    if (ty != null && lastTmY != null && kotlin.math.abs(ty - lastTmY!!) > 2.0) {
                        appendNewlineIfNeeded()
                    }
                    if (ty != null) lastTmY = ty
                }
                "Tj" -> {
                    val str = operands.lastOrNull() as? Token.Str
                    if (str != null) out.append(currentFont.decode(str.bytes))
                }
                "'" -> {
                    appendNewlineIfNeeded()
                    val str = operands.lastOrNull() as? Token.Str
                    if (str != null) out.append(currentFont.decode(str.bytes))
                }
                "\"" -> {
                    appendNewlineIfNeeded()
                    val str = operands.lastOrNull() as? Token.Str
                    if (str != null) out.append(currentFont.decode(str.bytes))
                }
                "TJ" -> {
                    val arr = operands.lastOrNull() as? Token.Arr
                    if (arr != null) {
                        for (item in arr.items) {
                            when (item) {
                                is Token.Str -> out.append(currentFont.decode(item.bytes))
                                is Token.Num -> if (item.value < -180.0 && out.isNotEmpty() && !out.last().isWhitespace()) {
                                    out.append(' ')
                                }
                                else -> Unit
                            }
                        }
                    }
                }
                "Do" -> {
                    val xName = (operands.lastOrNull() as? Token.Name)?.name
                    val xObjNum = xName?.let { xObjects[it] }
                    val xObj = xObjNum?.let { objects[it] }
                    if (xObj != null && Regex("""/Subtype\s*/Form\b""").containsMatchIn(xObj.dict)) {
                        val subBytes = decodeStream(xObj, totalDecompressed)
                        if (subBytes != null && subBytes.isNotEmpty()) {
                            val subRes = resolveResourcesDict(xObj.dict, null, objects)
                            val subFonts = fonts + resolveFontMap(subRes, objects, fontCache, totalDecompressed)
                            val subXObjs = resolveSubDictRefs(subRes, "XObject", objects)
                            val subText = extractTextFromContentStream(
                                subBytes, subFonts, subXObjs, objects, fontCache, totalDecompressed, depth + 1
                            )
                            if (subText.isNotBlank()) {
                                appendNewlineIfNeeded()
                                out.append(subText)
                            }
                        }
                    }
                }
            }
            operands.clear()
        }
        return out.toString()
    }

    private fun tokenizeContentStream(bytes: ByteArray): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = bytes.size

        fun readLiteralString(): ByteArray {
            val out = ByteArrayOutputStream()
            var depth = 1
            i++ // skip '('
            while (i < n && depth > 0) {
                val b = bytes[i].toInt() and 0xFF
                i++
                when (b) {
                    '('.code -> {
                        depth++
                        out.write(b)
                    }
                    ')'.code -> {
                        depth--
                        if (depth > 0) out.write(b)
                    }
                    '\\'.code -> {
                        if (i >= n) break
                        val next = bytes[i].toInt() and 0xFF
                        i++
                        when (next) {
                            'n'.code -> out.write('\n'.code)
                            'r'.code -> out.write('\r'.code)
                            't'.code -> out.write('\t'.code)
                            'b'.code -> out.write('\b'.code)
                            'f'.code -> out.write(0x0C)
                            '\r'.code -> if (i < n && bytes[i] == '\n'.code.toByte()) i++
                            '\n'.code -> Unit
                            in '0'.code..'7'.code -> {
                                var oct = next - '0'.code
                                repeat(2) {
                                    if (i < n) {
                                        val d = bytes[i].toInt() and 0xFF
                                        if (d in '0'.code..'7'.code) {
                                            oct = (oct shl 3) + (d - '0'.code)
                                            i++
                                        }
                                    }
                                }
                                out.write(oct and 0xFF)
                            }
                            else -> out.write(next)
                        }
                    }
                    else -> out.write(b)
                }
            }
            return out.toByteArray()
        }

        fun readHexString(): ByteArray {
            val out = ByteArrayOutputStream()
            var high = -1
            i++ // skip '<'
            while (i < n) {
                val b = bytes[i].toInt() and 0xFF
                i++
                if (b == '>'.code) break
                val digit = Character.digit(b.toChar(), 16)
                if (digit < 0) continue
                if (high < 0) high = digit
                else {
                    out.write((high shl 4) or digit)
                    high = -1
                }
            }
            if (high >= 0) out.write(high shl 4)
            return out.toByteArray()
        }

        fun isDelimiter(b: Int): Boolean =
            b <= 32 || b == '('.code || b == ')'.code || b == '<'.code || b == '>'.code ||
                b == '['.code || b == ']'.code || b == '{'.code || b == '}'.code ||
                b == '/'.code || b == '%'.code

        fun readToken(): Token? {
            while (i < n) {
                val b = bytes[i].toInt() and 0xFF
                when {
                    b <= 32 -> i++
                    b == '%'.code -> {
                        while (i < n && bytes[i] != '\n'.code.toByte() && bytes[i] != '\r'.code.toByte()) i++
                    }
                    b == '('.code -> return Token.Str(readLiteralString())
                    b == '<'.code -> {
                        if (i + 1 < n && bytes[i + 1] == '<'.code.toByte()) {
                            i += 2
                            var dictDepth = 1
                            while (i + 1 < n && dictDepth > 0) {
                                if (bytes[i] == '<'.code.toByte() && bytes[i + 1] == '<'.code.toByte()) {
                                    dictDepth++; i += 2
                                } else if (bytes[i] == '>'.code.toByte() && bytes[i + 1] == '>'.code.toByte()) {
                                    dictDepth--; i += 2
                                } else i++
                            }
                        } else {
                            return Token.Str(readHexString())
                        }
                    }
                    b == '['.code -> {
                        i++
                        val items = mutableListOf<Token>()
                        while (i < n) {
                            while (i < n && (bytes[i].toInt() and 0xFF) <= 32) i++
                            if (i < n && bytes[i] == ']'.code.toByte()) {
                                i++
                                break
                            }
                            val sub = readToken() ?: break
                            items += sub
                        }
                        return Token.Arr(items)
                    }
                    b == ']'.code -> {
                        i++
                        return null
                    }
                    b == '/'.code -> {
                        i++
                        val start = i
                        while (i < n && !isDelimiter(bytes[i].toInt() and 0xFF)) i++
                        return Token.Name(String(bytes, start, i - start, StandardCharsets.ISO_8859_1))
                    }
                    else -> {
                        val start = i
                        while (i < n && !isDelimiter(bytes[i].toInt() and 0xFF)) i++
                        if (i == start) {
                            i++
                            continue
                        }
                        val word = String(bytes, start, i - start, StandardCharsets.ISO_8859_1)
                        val num = word.toDoubleOrNull()
                        return if (num != null) Token.Num(num) else Token.Op(word)
                    }
                }
            }
            return null
        }

        while (i < n) {
            val tok = readToken()
            if (tok != null) tokens += tok
        }
        return tokens
    }

    // ==================== Dict Helpers & Cleaning ====================

    private fun extractNamedValue(dict: String, key: String): String? {
        val m = Regex("""/$key\b""").find(dict) ?: return null
        var i = m.range.last + 1
        while (i < dict.length && dict[i].isWhitespace()) i++
        if (i >= dict.length) return null
        return when {
            dict.startsWith("<<", i) -> extractBalanced(dict, i, "<<", ">>")
            dict[i] == '[' -> extractBalanced(dict, i, "[", "]")
            dict[i] == '/' -> {
                var end = i + 1
                while (end < dict.length && !dict[end].isWhitespace() && dict[end] !in "/<>[]()") end++
                dict.substring(i, end)
            }
            else -> {
                val ref = Regex("""^\d+\s+\d+\s+R""").find(dict.substring(i))
                ref?.value ?: dict.substring(i).takeWhile { !it.isWhitespace() && it !in "<>/" }
            }
        }
    }

    private fun extractNamedArray(dict: String, key: String): String? {
        val v = extractNamedValue(dict, key) ?: return null
        return if (v.startsWith("[")) v else null
    }

    private fun extractBalanced(text: String, start: Int, open: String, close: String): String {
        var depth = 0
        var i = start
        while (i < text.length) {
            if (text.startsWith(open, i)) {
                depth++
                i += open.length
            } else if (text.startsWith(close, i)) {
                depth--
                i += close.length
                if (depth == 0) return text.substring(start, i)
            } else {
                i++
            }
        }
        return text.substring(start)
    }

    private fun cleanExtractedPageText(raw: String): String {
        return raw.replace("\u0000", "")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun isMeaningfulText(text: String): Boolean {
        if (text.isBlank()) return false
        var readable = 0
        var total = 0
        for (ch in text) {
            if (ch.isWhitespace()) continue
            total++
            if (ch != '\uFFFD' && !Character.isISOControl(ch) && Character.getType(ch) != Character.PRIVATE_USE.toInt()) {
                readable++
            }
        }
        return total > 0 && readable * 10 >= total * 6
    }

    private fun winAnsiChar(code: Int): Char = when (code) {
        0x80 -> '€'
        0x82 -> '‚'
        0x83 -> 'ƒ'
        0x84 -> '„'
        0x85 -> '…'
        0x86 -> '†'
        0x87 -> '‡'
        0x88 -> 'ˆ'
        0x89 -> '‰'
        0x8A -> 'Š'
        0x8B -> '‹'
        0x8C -> 'Œ'
        0x8E -> 'Ž'
        0x91 -> '‘'
        0x92 -> '’'
        0x93 -> '“'
        0x94 -> '”'
        0x95 -> '•'
        0x96 -> '–'
        0x97 -> '—'
        0x98 -> '˜'
        0x99 -> '™'
        0x9A -> 'š'
        0x9B -> '›'
        0x9C -> 'œ'
        0x9E -> 'ž'
        0x9F -> 'Ÿ'
        else -> code.toChar()
    }
}
