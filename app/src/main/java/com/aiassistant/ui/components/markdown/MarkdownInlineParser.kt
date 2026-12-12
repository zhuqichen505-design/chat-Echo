package com.aiassistant.ui.components.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.aiassistant.ui.components.markdown.MarkdownColorUtils.decodeHtmlEntities
import com.aiassistant.ui.components.markdown.MarkdownColorUtils.parseHtmlTagColor
import com.aiassistant.ui.components.markdown.MarkdownColorUtils.parseInlineColor
import com.aiassistant.ui.components.markdown.LatexUnicodeConverter.isInlineMathStart
import com.aiassistant.ui.components.markdown.LatexUnicodeConverter.parseLaTeXToUnicode

/**
 * Markdown 行内多样式富文本解析引擎
 */
object MarkdownInlineParser {

    internal data class MarkdownLink(val label: String, val destination: String, val endExclusive: Int)

    /** 共用链接边界，避免数字链接先被当作角标，以及网址中的括号被截断。 */
    internal fun readMarkdownLink(text: String, start: Int): MarkdownLink? {
        if (text.getOrNull(start) != '[') return null
        var labelDepth = 1
        var closeBracket = start + 1
        while (closeBracket < text.length && labelDepth > 0) {
            when (text[closeBracket]) {
                '\\' -> closeBracket++
                '[' -> labelDepth++
                ']' -> labelDepth--
            }
            if (labelDepth > 0) closeBracket++
        }
        if (labelDepth != 0 || text.getOrNull(closeBracket + 1) != '(') return null
        var cursor = closeBracket + 2
        while (text.getOrNull(cursor)?.isWhitespace() == true) cursor++
        val destinationStart = cursor
        val destination: String
        if (text.getOrNull(cursor) == '<') {
            val end = text.indexOf('>', cursor + 1)
            if (end == -1) return null
            destination = text.substring(cursor + 1, end)
            cursor = end + 1
        } else {
            var depth = 0
            while (cursor < text.length) {
                val char = text[cursor]
                if (char == '\\' && cursor + 1 < text.length) {
                    cursor += 2
                    continue
                }
                if ((char == ')' && depth == 0) || (char.isWhitespace() && depth == 0)) break
                if (char == '(') depth++
                if (char == ')') depth--
                cursor++
            }
            destination = text.substring(destinationStart, cursor)
        }
        while (text.getOrNull(cursor)?.isWhitespace() == true) cursor++
        // Markdown 可选标题不属于网址。
        if (text.getOrNull(cursor) == '"' || text.getOrNull(cursor) == '\'') {
            val quote = text[cursor++]
            while (cursor < text.length && text[cursor] != quote) {
                if (text[cursor] == '\\') cursor++
                cursor++
            }
            if (text.getOrNull(cursor) != quote) return null
            cursor++
            while (text.getOrNull(cursor)?.isWhitespace() == true) cursor++
        }
        if (destination.isBlank() || text.getOrNull(cursor) != ')') return null
        return MarkdownLink(text.substring(start + 1, closeBracket), destination, cursor + 1)
    }

    // v2.7.3 流畅度：cleanLeadingStarArtifacts 是每个 parseInlineMarkdown 的第一步
    //（含嵌套递归调用），流式尾部每帧每行触发；原先每次调用现场编译 4 个 Regex
    private val ESCAPED_STARS_REGEX = Regex("""\\(\*{2,3})""")
    private val LEADING_STAR_BEFORE_TAG_REGEX = Regex("""^\s*\*\s*(?=<font|<span|\{#)""", RegexOption.IGNORE_CASE)
    private val STAR_INSIDE_FONT_REGEX = Regex("""(<font[^>]*>)\s*\*""", RegexOption.IGNORE_CASE)
    private val STAR_INSIDE_SPAN_REGEX = Regex("""(<span[^>]*>)\s*\*""", RegexOption.IGNORE_CASE)
    private val NUMERIC_CITATION_LABEL_REGEX = Regex("""\^?\d+""")

    /**
     * 有界前瞻识别 [1]、[^1]、[1, 2] 等角标，不对剩余全文反复创建子串或正则。
     */
    private fun isCitationMarkerAt(text: String, start: Int): Boolean {
        var idx = start + 1
        while (idx < text.length) {
            while (idx < text.length && text[idx].isWhitespace()) idx++
            if (idx < text.length && text[idx] == '^') idx++
            val digitsStart = idx
            while (idx < text.length && text[idx] in '0'..'9') idx++
            if (idx == digitsStart) return false
            while (idx < text.length && text[idx].isWhitespace()) idx++
            if (text.getOrNull(idx) == ']') return true
            when (text.getOrNull(idx)) {
                ',', '，', '、', ';', '；' -> Unit
                else -> return false
            }
            idx++
        }
        return false
    }

/**
 * 清理因模型非标颜色标签不兼容或格式错乱而在句首留下的孤立星号 '*'，同时正规化全角星号与常见转义符
 */
fun cleanLeadingStarArtifacts(raw: String): String {
    var s = raw.replace('＊', '*') // 1. 全角星号归一化为半角星号，彻底支持中文全角星号排版
    // 2. 处理大模型常见的 Markdown 转义反斜杠星号，例如 \***文字\*** 或 \*\*文字\*\*
    s = s.replace(ESCAPED_STARS_REGEX, "$1")
    // 3. 清理开头紧随 <font>、<span>、{# 颜色标签出现的孤立星号，例如 "*<font", "* <font", "*<span", "* {#", etc.
    s = s.replace(LEADING_STAR_BEFORE_TAG_REGEX, "")
    // 4. 清理 <font ...>* 或 <span ...>* 紧随开标签后的孤立星号
    s = s.replace(STAR_INSIDE_FONT_REGEX, "$1")
    s = s.replace(STAR_INSIDE_SPAN_REGEX, "$1")
    return s
}

    private const val MAX_RECURSION_DEPTH = 16

    /** 仅允许安全的外部链接协议（http/https/mailto），阻断 javascript:/file:/content:/intent: 等潜在危险 URI。 */
    fun isSafeExternalUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.code < 0x20 }) return false
        val lower = trimmed.lowercase(java.util.Locale.ROOT)
        return lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("mailto:")
    }

    private fun readHtmlEntityAt(text: String, start: Int): Pair<String, Int>? {
        if (text.getOrNull(start) != '&') return null
        val semi = text.indexOf(';', start + 1)
        if (semi == -1 || semi - start > 10) return null
        val entity = text.substring(start, semi + 1)
        val decoded = when (entity.lowercase(java.util.Locale.ROOT)) {
            "&nbsp;" -> " "
            "&amp;" -> "&"
            "&lt;" -> "<"
            "&gt;" -> ">"
            "&quot;" -> "\""
            "&apos;", "&#39;" -> "'"
            else -> return null
        }
        return decoded to (semi + 1)
    }

    private fun skipDanglingStarAfterClosingTag(text: String, start: Int): Int {
        if (text.getOrNull(start) == '*' &&
            text.getOrNull(start + 1) != '*' &&
            text.indexOf('*', start + 1) == -1
        ) {
            return start + 1
        }
        return start
    }

/**
 * 行内 Markdown 与多格式富文本解析
 */
fun parseInlineMarkdown(
    text: String,
    isReferenceItem: Boolean = false
): AnnotatedString = parseInlineMarkdownInternal(text, isReferenceItem, depth = 0)

private fun parseInlineMarkdownInternal(
    text: String,
    isReferenceItem: Boolean,
    depth: Int
): AnnotatedString {
    val sanitized = cleanLeadingStarArtifacts(text)
    if (depth >= MAX_RECURSION_DEPTH) {
        return AnnotatedString(decodeHtmlEntities(sanitized))
    }
    val decoded = sanitized
    val nextDepth = depth + 1

    return buildAnnotatedString {
        var i = 0
        while (i < decoded.length) {
            when {
                // 自定义颜色语法 {#color|text}
                decoded.startsWith("{#", i) -> {
                    val separator = decoded.indexOf('|', i + 2)
                    val end = if (separator != -1) decoded.indexOf('}', separator + 1) else -1
                    val colorValue = if (separator != -1) decoded.substring(i + 1, separator) else ""
                    val parsedColor = parseInlineColor(colorValue)
                    if (separator != -1 && end != -1 && parsedColor != null) {
                        withStyle(SpanStyle(color = parsedColor)) {
                            append(parseInlineMarkdownInternal(decoded.substring(separator + 1, end), false, nextDepth))
                        }
                        i = end + 1
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <font color="...">text</font>
                decoded.startsWith("<font", i, ignoreCase = true) -> {
                    val openEnd = decoded.indexOf('>', i)
                    val closeStart = decoded.indexOf("</font>", if (openEnd != -1) openEnd + 1 else i, ignoreCase = true)
                    val openTag = if (openEnd != -1) decoded.substring(i, openEnd + 1) else ""
                    val parsedColor = parseHtmlTagColor(openTag) ?: Color(0xFF2B7DE0)
                    if (openEnd != -1) {
                        if (closeStart != -1) {
                            val innerContent = cleanLeadingStarArtifacts(decoded.substring(openEnd + 1, closeStart))
                            withStyle(SpanStyle(color = parsedColor)) {
                                append(parseInlineMarkdownInternal(innerContent, false, nextDepth))
                            }
                            i = skipDanglingStarAfterClosingTag(decoded, closeStart + "</font>".length)
                        } else {
                            // 流式未闭合标签：对剩余文本应用颜色渲染
                            val innerContent = cleanLeadingStarArtifacts(decoded.substring(openEnd + 1))
                            withStyle(SpanStyle(color = parsedColor)) {
                                append(parseInlineMarkdownInternal(innerContent, false, nextDepth))
                            }
                            i = decoded.length
                        }
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 孤立闭合标签 </font> 及紧随的孤立残留星号 (如 </font>*)
                decoded.startsWith("</font", i, ignoreCase = true) -> {
                    val closeEnd = decoded.indexOf('>', i)
                    val nextIdx = if (closeEnd != -1) closeEnd + 1 else (i + 7).coerceAtMost(decoded.length)
                    i = skipDanglingStarAfterClosingTag(decoded, nextIdx)
                }

                // HTML <span style="...">text</span>
                decoded.startsWith("<span", i, ignoreCase = true) -> {
                    val openEnd = decoded.indexOf('>', i)
                    val closeStart = decoded.indexOf("</span>", if (openEnd != -1) openEnd + 1 else i, ignoreCase = true)
                    val openTag = if (openEnd != -1) decoded.substring(i, openEnd + 1) else ""
                    val parsedColor = parseHtmlTagColor(openTag) ?: Color(0xFF2B7DE0)
                    if (openEnd != -1) {
                        if (closeStart != -1) {
                            val innerContent = cleanLeadingStarArtifacts(decoded.substring(openEnd + 1, closeStart))
                            withStyle(SpanStyle(color = parsedColor)) {
                                append(parseInlineMarkdownInternal(innerContent, false, nextDepth))
                            }
                            i = skipDanglingStarAfterClosingTag(decoded, closeStart + "</span>".length)
                        } else {
                            val innerContent = cleanLeadingStarArtifacts(decoded.substring(openEnd + 1))
                            withStyle(SpanStyle(color = parsedColor)) {
                                append(parseInlineMarkdownInternal(innerContent, false, nextDepth))
                            }
                            i = decoded.length
                        }
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 孤立闭合标签 </span> 及紧随的孤立残留星号
                decoded.startsWith("</span", i, ignoreCase = true) -> {
                    val closeEnd = decoded.indexOf('>', i)
                    val nextIdx = if (closeEnd != -1) closeEnd + 1 else (i + 7).coerceAtMost(decoded.length)
                    i = skipDanglingStarAfterClosingTag(decoded, nextIdx)
                }

                // HTML <b> 或 <strong>
                decoded.startsWith("<b>", i, ignoreCase = true) || decoded.startsWith("<strong>", i, ignoreCase = true) -> {
                    val isStrong = decoded.startsWith("<strong>", i, ignoreCase = true)
                    val tagLen = if (isStrong) 8 else 3
                    val closeTag = if (isStrong) "</strong>" else "</b>"
                    val closeIndex = decoded.indexOf(closeTag, i + tagLen, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + tagLen, closeIndex)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(parseInlineMarkdownInternal(inner, false, nextDepth))
                        }
                        i = closeIndex + closeTag.length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <i> 或 <em>
                decoded.startsWith("<i>", i, ignoreCase = true) || decoded.startsWith("<em>", i, ignoreCase = true) -> {
                    val isEm = decoded.startsWith("<em>", i, ignoreCase = true)
                    val tagLen = if (isEm) 4 else 3
                    val closeTag = if (isEm) "</em>" else "</i>"
                    val closeIndex = decoded.indexOf(closeTag, i + tagLen, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + tagLen, closeIndex)
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(parseInlineMarkdownInternal(inner, false, nextDepth))
                        }
                        i = closeIndex + closeTag.length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <u> 下划线
                decoded.startsWith("<u>", i, ignoreCase = true) -> {
                    val closeIndex = decoded.indexOf("</u>", i + 3, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + 3, closeIndex)
                        withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                            append(parseInlineMarkdownInternal(inner, false, nextDepth))
                        }
                        i = closeIndex + "</u>".length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <s>, <del>, <strike> 删除线
                decoded.startsWith("<s>", i, ignoreCase = true) || decoded.startsWith("<del>", i, ignoreCase = true) || decoded.startsWith("<strike>", i, ignoreCase = true) -> {
                    val closeTag = when {
                        decoded.startsWith("<del>", i, ignoreCase = true) -> "</del>"
                        decoded.startsWith("<strike>", i, ignoreCase = true) -> "</strike>"
                        else -> "</s>"
                    }
                    val openLen = if (closeTag == "</s>") 3 else if (closeTag == "</del>") 5 else 8
                    val closeIndex = decoded.indexOf(closeTag, i + openLen, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + openLen, closeIndex)
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                            append(parseInlineMarkdownInternal(inner, false, nextDepth))
                        }
                        i = closeIndex + closeTag.length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <code>
                decoded.startsWith("<code>", i, ignoreCase = true) -> {
                    val closeIndex = decoded.indexOf("</code>", i + 6, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + 6, closeIndex)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                background = Color.Gray.copy(alpha = 0.12f)
                            )
                        ) {
                            append(inner)
                        }
                        i = closeIndex + "</code>".length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <mark> 高亮
                decoded.startsWith("<mark>", i, ignoreCase = true) -> {
                    val closeIndex = decoded.indexOf("</mark>", i + 6, ignoreCase = true)
                    if (closeIndex != -1) {
                        val inner = decoded.substring(i + 6, closeIndex)
                        withStyle(SpanStyle(background = Color(0xFFFEF08A), color = Color(0xFF713F12))) {
                            append(parseInlineMarkdownInternal(inner, false, nextDepth))
                        }
                        i = closeIndex + "</mark>".length
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML <br> 或 <br/>
                decoded.startsWith("<br/>", i, ignoreCase = true) || decoded.startsWith("<br>", i, ignoreCase = true) -> {
                    append("\n")
                    i += if (decoded.startsWith("<br/>", i, ignoreCase = true)) 5 else 4
                }

                // LaTeX 行内数学块 $$...$$
                decoded.startsWith("$$", i) -> {
                    val end = decoded.indexOf("$$", i + 2)
                    if (end != -1 && end > i + 2) {
                        val math = decoded.substring(i + 2, end)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFF6BA4F8),
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(parseLaTeXToUnicode(math))
                        }
                        i = end + 2
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // LaTeX 行内数学块 \[...\]
                decoded.startsWith("\\[", i) -> {
                    val end = decoded.indexOf("\\]", i + 2)
                    if (end != -1 && end > i + 2) {
                        val math = decoded.substring(i + 2, end)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFF6BA4F8),
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(parseLaTeXToUnicode(math))
                        }
                        i = end + 2
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // LaTeX 行内数学公式 \(...\)
                decoded.startsWith("\\(", i) -> {
                    val end = decoded.indexOf("\\)", i + 2)
                    if (end != -1) {
                        val math = decoded.substring(i + 2, end)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFF6BA4F8),
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(parseLaTeXToUnicode(math))
                        }
                        i = end + 2
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // LaTeX 行内数学公式 $...$
                decoded.startsWith("$", i) && isInlineMathStart(decoded, i) -> {
                    val end = decoded.indexOf('$', i + 1)
                    if (end != -1 && end > i + 1 && !decoded.substring(i + 1, end).contains('\n')) {
                        val math = decoded.substring(i + 1, end)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFF6BA4F8),
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(parseLaTeXToUnicode(math))
                        }
                        i = end + 1
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 4 星以上粗体 ****text**** (常见大模型强化输出)
                decoded.startsWith("****", i) -> {
                    val end = decoded.indexOf("****", i + 4)
                    if (end != -1 && end > i + 4) {
                        val boldText = decoded.substring(i + 4, end)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.Weight)) {
                            append(parseInlineMarkdownInternal(boldText, false, nextDepth))
                        }
                        i = end + 4
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 粗斜体 ***text*** 或 ___text___ 或 **_text_** 或 *__text__*，及非对称容错 ***text**
                (decoded.startsWith("***", i) || decoded.startsWith("___", i)) -> {
                    val marker = if (decoded.startsWith("***", i)) "***" else "___"
                    val end = decoded.indexOf(marker, i + 3)
                    val end2 = if (marker == "***") decoded.indexOf("**", i + 3) else -1

                    // 优先采用最近邻闭合策略，防止行内非对称星号跨词吞噬后续文本
                    val effectiveEnd: Int
                    val closeLen: Int
                    val isBoldItalic: Boolean

                    if (marker == "***" && end2 != -1 && !decoded.startsWith("***", end2) && (end == -1 || end2 < end)) {
                        // 容错匹配：开头 3 星，最近结尾为 2 星 (如 ***text**)
                        effectiveEnd = end2
                        closeLen = 2
                        isBoldItalic = false
                    } else if (end != -1) {
                        // 标准匹配：***text*** 或 ___text___
                        effectiveEnd = end
                        closeLen = 3
                        isBoldItalic = true
                    } else {
                        effectiveEnd = -1
                        closeLen = 0
                        isBoldItalic = false
                    }

                    if (effectiveEnd != -1 && effectiveEnd > i + 3) {
                        val innerText = decoded.substring(i + 3, effectiveEnd)
                        val spanStyle = if (isBoldItalic) {
                            SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.All)
                        } else {
                            SpanStyle(fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.Weight)
                        }
                        withStyle(spanStyle) {
                            append(parseInlineMarkdownInternal(innerText, false, nextDepth))
                        }
                        i = effectiveEnd + closeLen
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                decoded.startsWith("**_", i) -> {
                    val end = decoded.indexOf("_**", i + 3)
                    if (end != -1) {
                        val boldItalicText = decoded.substring(i + 3, end)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.All)) {
                            append(parseInlineMarkdownInternal(boldItalicText, false, nextDepth))
                        }
                        i = end + 3
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                decoded.startsWith("*__", i) -> {
                    val end = decoded.indexOf("__*", i + 3)
                    if (end != -1) {
                        val boldItalicText = decoded.substring(i + 3, end)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.All)) {
                            append(parseInlineMarkdownInternal(boldItalicText, false, nextDepth))
                        }
                        i = end + 3
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 粗体 **text** 或 __text__，及非对称容错 **text***
                (decoded.startsWith("**", i) || decoded.startsWith("__", i)) -> {
                    val marker = if (decoded.startsWith("**", i)) "**" else "__"
                    val end = decoded.indexOf(marker, i + 2)
                    if (end != -1 && end > i + 2) {
                        val boldText = decoded.substring(i + 2, end)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.Weight)) {
                            append(parseInlineMarkdownInternal(boldText, false, nextDepth))
                        }
                        // 容错：若结尾多出一个星号（如 **text***），一同消费，避免留下孤立的星号
                        if (marker == "**" && end + 2 < decoded.length && decoded[end + 2] == '*') {
                            i = end + 3
                        } else {
                            i = end + 2
                        }
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 斜体 *text* 或 _text_
                (decoded.startsWith("*", i) && !decoded.startsWith("**", i)) ||
                (decoded.startsWith("_", i) && !decoded.startsWith("__", i)) -> {
                    val marker = if (decoded.startsWith("*", i)) "*" else "_"
                    val end = decoded.indexOf(marker, i + 1)
                    if (end != -1 && end > i + 1) {
                        val italicText = decoded.substring(i + 1, end)
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, fontSynthesis = FontSynthesis.Style)) {
                            append(parseInlineMarkdownInternal(italicText, false, nextDepth))
                        }
                        i = end + 1
                    } else {
                        // 孤立未配对星号：正常作为字面量字符追加，避免首字符星号在流式或单字时被误吞
                        append(decoded[i])
                        i++
                    }
                }

                // 删除线 ~~text~~
                decoded.startsWith("~~", i) -> {
                    val end = decoded.indexOf("~~", i + 2)
                    if (end != -1) {
                        val strikethroughText = decoded.substring(i + 2, end)
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                            append(parseInlineMarkdownInternal(strikethroughText, false, nextDepth))
                        }
                        i = end + 2
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 行内代码 `code`
                decoded.startsWith("`", i) -> {
                    val end = decoded.indexOf("`", i + 1)
                    if (end != -1) {
                        val codeText = decoded.substring(i + 1, end)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                background = Color.Gray.copy(alpha = 0.12f)
                            )
                        ) {
                            append(codeText)
                        }
                        i = end + 1
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // 引用角标 [1] 或 [^1]
                decoded.startsWith("[", i) && isCitationMarkerAt(decoded, i) &&
                    decoded.getOrNull(decoded.indexOf(']', i) + 1) != '(' -> {
                    val closeBracket = decoded.indexOf("]", i)
                    if (closeBracket != -1) {
                        val numbers = decoded.substring(i + 1, closeBracket)
                            .split(',', '，', '、', ';', '；').map { it.trim().removePrefix("^") }
                        numbers.forEach { numStr ->
                            pushStringAnnotation(tag = "CITATION", annotation = numStr)

                            if (isReferenceItem || i == 0) {
                                // 末尾参考资料列表展示为正常大小，不使用上标
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFF6BA4F8),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                ) {
                                    append("[$numStr] ")
                                }
                            } else {
                                // 正文内引用角标使用微型上标
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFF6BA4F8),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        baselineShift = BaselineShift.Superscript
                                    )
                                ) {
                                    append("[$numStr]")
                                }
                            }
                            pop()
                        }
                        i = closeBracket + 1
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // Markdown 链接 [text](url)（仅对安全协议挂载可点击 URL 注解，危险协议纯文本展示）
                decoded.startsWith("[", i) -> {
                    val link = readMarkdownLink(decoded, i)
                    if (link != null) {
                        val safeDest = decodeHtmlEntities(link.destination.trim())
                        val displayLabel = decodeHtmlEntities(
                            if (link.label.matches(NUMERIC_CITATION_LABEL_REGEX)) "[${link.label.removePrefix("^")}]" else link.label
                        )
                        if (isSafeExternalUrl(safeDest)) {
                            pushStringAnnotation(tag = "URL", annotation = safeDest)
                            withStyle(
                                SpanStyle(
                                    color = Color(0xFF6BA4F8),
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append(displayLabel)
                            }
                            pop()
                        } else {
                            append(displayLabel)
                        }
                        i = link.endExclusive
                    } else {
                        append(decoded[i])
                        i++
                    }
                }

                // HTML 实体解码（在标签解析后仅作用于普通文本，避免 &lt;font&gt; 被激活为标签或污染行内代码）
                decoded[i] == '&' -> {
                    val entity = readHtmlEntityAt(decoded, i)
                    if (entity != null) {
                        append(entity.first)
                        i = entity.second
                    } else {
                        append('&')
                        i++
                    }
                }

                // 纯文本链接 http:// 或 https:// 自动识别为可点击
                decoded.startsWith("http://", i) || decoded.startsWith("https://", i) -> {
                    var end = i
                    while (end < decoded.length && !decoded[end].isWhitespace() && decoded[end] !in listOf(')', ']', '}', '>', '"', '\'')) {
                        end++
                    }
                    val url = decoded.substring(i, end)
                    pushStringAnnotation(tag = "URL", annotation = url)
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF6BA4F8),
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(url)
                    }
                    pop()
                    i = end
                }

                // 普通字符
                else -> {
                    append(decoded[i])
                    i++
                }
            }
        }
    }
}

}
