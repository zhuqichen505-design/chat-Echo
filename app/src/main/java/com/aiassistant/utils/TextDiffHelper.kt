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

    data class DiffStats(
        val addedChars: Int,
        val deletedChars: Int,
        val hasChanges: Boolean
    )

    fun summarize(segments: List<DiffSegment>): DiffStats {
        var added = 0
        var deleted = 0
        var changed = false
        for (seg in segments) {
            if (seg.text.isEmpty()) continue
            when (seg.op) {
                DiffOp.INSERT -> {
                    added += seg.text.length
                    changed = true
                }
                DiffOp.DELETE -> {
                    deleted += seg.text.length
                    changed = true
                }
                DiffOp.EQUAL -> Unit
            }
        }
        return DiffStats(addedChars = added, deletedChars = deleted, hasChanges = changed)
    }

    /** 将长消息拆分为自然段切片（保留原始精确起止偏移，替换后周围空行与排版零损）。 */
    fun splitParagraphs(content: String): List<ParagraphSlice> {
        if (content.isBlank()) return emptyList()
        val slices = mutableListOf<ParagraphSlice>()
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
        }
        if (slices.size <= 1) {
            val lineSlices = mutableListOf<ParagraphSlice>()
            var lineIdx = 0
            Regex("""[^\n]+""").findAll(content).forEach { match ->
                if (match.value.isNotBlank()) {
                    lineSlices += ParagraphSlice(
                        index = lineIdx++,
                        text = match.value,
                        startOffset = match.range.first,
                        endOffset = match.range.last + 1
                    )
                }
            }
            if (lineSlices.size > 1) return lineSlices
        }
        if (slices.isEmpty()) {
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

    /** 计算两段文本的紧凑行内 Diff 片段（兼顾中文逐字/词感与英文整词，中长文本先降级按句差分，仅极端超长按行兜底）。 */
    fun computeDiff(before: String, after: String): List<DiffSegment> {
        val normBefore = before.replace("\r\n", "\n")
        val normAfter = after.replace("\r\n", "\n")
        if (normBefore == normAfter) {
            return if (normBefore.isEmpty()) emptyList() else listOf(DiffSegment(DiffOp.EQUAL, normBefore))
        }
        if (normBefore.isEmpty()) return listOf(DiffSegment(DiffOp.INSERT, normAfter))
        if (normAfter.isEmpty()) return listOf(DiffSegment(DiffOp.DELETE, normBefore))

        if (normBefore.length + normAfter.length <= 2600) {
            val a = tokenizeForDiff(normBefore, sentenceLevel = false)
            val b = tokenizeForDiff(normAfter, sentenceLevel = false)
            if (a.size.toLong() * b.size.toLong() <= 400_000L) {
                return computeLcsDiff(a, b)
            }
        }
        val sa = tokenizeForDiff(normBefore, sentenceLevel = true)
        val sb = tokenizeForDiff(normAfter, sentenceLevel = true)
        if (sa.size.toLong() * sb.size.toLong() <= 400_000L) {
            return computeLcsDiff(sa, sb)
        }
        val lineRegex = Regex("""[^\n]*\n|[^\n]+""")
        val la = lineRegex.findAll(normBefore).map { it.value }.toList()
        val lb = lineRegex.findAll(normAfter).map { it.value }.toList()
        return computeLcsDiff(la, lb)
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
                    while (i < text.length && (text[i] in 'a'..'z' || text[i] in 'A'..'Z' || text[i] in '0'..'9' || text[i] == '_')) i++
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
        } else if (n > 0 && m > 0 && n.toLong() * m.toLong() > 400_000L) {
            // 极端超长文本超过 DP 矩阵安全上限时，走 O(N) 首尾剥离后的整段替换，避免主线程 OOM / ANR
            raw += DiffSegment(DiffOp.DELETE, midA.joinToString(""))
            raw += DiffSegment(DiffOp.INSERT, midB.joinToString(""))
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
