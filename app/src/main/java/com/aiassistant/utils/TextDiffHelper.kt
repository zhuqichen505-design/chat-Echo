package com.aiassistant.utils

/**
 * 文本红绿 Diff 与段落切片工具（P2-2 原地精修核心引擎）：
 * - 支持中英文标点/词元级 LCS 差分，合并相邻同类型片段，清晰展示增删改；
 * - 支持将长回复按自然段切片并无损拼接回原文。
 */
object TextDiffHelper {

    enum class DiffOp { EQUAL, DELETE, INSERT }

    data class DiffSegment(
        val op: DiffOp,
        val text: String
    )

    data class ParagraphSlice(
        val index: Int,
        val text: String,
        val startOffset: Int,
        val endOffset: Int
    )

    /** 将长消息拆分为自然段切片（保留原始精确起止偏移，替换后周围空行与排版零损）。 */
    fun splitParagraphs(content: String): List<ParagraphSlice> {
        if (content.isBlank()) return emptyList()
        val slices = mutableListOf<ParagraphSlice>()
        var cursor = 0
        var paraIndex = 0
        val regex = Regex("""[^\n]+(?:\n(?!\s*\n)[^\n]*)*""")
        regex.findAll(content).forEach { match ->
            val raw = match.value
            if (raw.isNotBlank()) {
                slices += ParagraphSlice(
                    index = paraIndex++,
                    text = raw,
                    startOffset = match.range.first,
                    endOffset = match.range.last + 1
                )
            }
            cursor = match.range.last + 1
        }
        if (slices.isEmpty() && cursor == 0) {
            slices += ParagraphSlice(0, content, 0, content.length)
        }
        return slices
    }

    /** 将选定的连续段落或整篇文本替换为新内容，保留前后原文一字不改。 */
    fun replaceSlice(original: String, startOffset: Int, endOffset: Int, replacement: String): String {
        val safeStart = startOffset.coerceIn(0, original.length)
        val safeEnd = endOffset.coerceIn(safeStart, original.length)
        return original.substring(0, safeStart) + replacement.trim() + original.substring(safeEnd)
    }

    /** 计算两段文本的紧凑行内 Diff 片段（兼顾中文逐字/词感与英文整词，超长文本自动升级按句差分保证 < 5ms）。 */
    fun computeDiff(before: String, after: String): List<DiffSegment> {
        if (before == after) return if (before.isEmpty()) emptyList() else listOf(DiffSegment(DiffOp.EQUAL, before))
        if (before.isEmpty()) return listOf(DiffSegment(DiffOp.INSERT, after))
        if (after.isEmpty()) return listOf(DiffSegment(DiffOp.DELETE, before))

        val coarse = before.length + after.length > 2600
        val a = tokenizeForDiff(before, coarse)
        val b = tokenizeForDiff(after, coarse)
        if (a.size * b.size > 400_000) {
            // 极端超长文本直接按行差分兜底，避免大 DP 内存开销
            return computeLcsDiff(before.lines().map { "$it\n" }, after.lines().map { "$it\n" })
        }
        return computeLcsDiff(a, b)
    }

    private fun tokenizeForDiff(text: String, sentenceLevel: Boolean): List<String> {
        if (sentenceLevel) {
            val regex = Regex("""[^。！？；.!?\n]+[。！？；.!?\n]*|\n""")
            return regex.findAll(text).map { it.value }.toList()
        }
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c.isWhitespace() -> {
                    val start = i
                    while (i < text.length && text[i].isWhitespace()) i++
                    tokens += text.substring(start, i)
                }
                c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '_' -> {
                    val start = i
                    while (i < text.length && (text[i].isLetterOrDigit() || text[i] == '_')) i++
                    tokens += text.substring(start, i)
                }
                else -> {
                    tokens += c.toString()
                    i++
                }
            }
        }
        return tokens
    }

    private fun computeLcsDiff(a: List<String>, b: List<String>): List<DiffSegment> {
        // 剥离首尾相同词元，大幅缩小 DP 表规模
        var prefix = 0
        while (prefix < a.size && prefix < b.size && a[prefix] == b[prefix]) prefix++
        var suffix = 0
        while (suffix < (a.size - prefix) && suffix < (b.size - prefix) &&
            a[a.size - 1 - suffix] == b[b.size - 1 - suffix]
        ) suffix++

        val midA = a.subList(prefix, a.size - suffix)
        val midB = b.subList(prefix, b.size - suffix)
        val n = midA.size
        val m = midB.size

        val raw = mutableListOf<DiffSegment>()
        if (prefix > 0) raw += DiffSegment(DiffOp.EQUAL, a.subList(0, prefix).joinToString(""))

        if (n == 0 && m > 0) {
            raw += DiffSegment(DiffOp.INSERT, midB.joinToString(""))
        } else if (m == 0 && n > 0) {
            raw += DiffSegment(DiffOp.DELETE, midA.joinToString(""))
        } else if (n > 0 && m > 0) {
            val dp = Array(n + 1) { IntArray(m + 1) }
            for (i in n - 1 downTo 0) {
                for (j in m - 1 downTo 0) {
                    dp[i][j] = if (midA[i] == midB[j]) dp[i + 1][j + 1] + 1
                    else maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
            var i = 0
            var j = 0
            while (i < n && j < m) {
                when {
                    midA[i] == midB[j] -> {
                        raw += DiffSegment(DiffOp.EQUAL, midA[i])
                        i++; j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> {
                        raw += DiffSegment(DiffOp.DELETE, midA[i])
                        i++
                    }
                    else -> {
                        raw += DiffSegment(DiffOp.INSERT, midB[j])
                        j++
                    }
                }
            }
            while (i < n) raw += DiffSegment(DiffOp.DELETE, midA[i++])
            while (j < m) raw += DiffSegment(DiffOp.INSERT, midB[j++])
        }

        if (suffix > 0) raw += DiffSegment(DiffOp.EQUAL, a.subList(a.size - suffix, a.size).joinToString(""))

        // 合并相邻同类型片段
        val merged = mutableListOf<DiffSegment>()
        for (seg in raw) {
            if (seg.text.isEmpty()) continue
            val last = merged.lastOrNull()
            if (last != null && last.op == seg.op) {
                merged[merged.lastIndex] = last.copy(text = last.text + seg.text)
            } else {
                merged += seg
            }
        }
        return merged
    }
}
