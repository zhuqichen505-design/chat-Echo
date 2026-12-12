package com.aiassistant.utils

import java.util.regex.Matcher

/**
 * 防止用户自定义或外部导入的正则表达式触发灾难性回溯（ReDoS）导致主线程 ANR/假死。
 * 通过对底层 CharSequence 包装字符读取步数预算与超时截止时间，在回溯失控时快速中止并安全降级。
 */
object BoundedRegex {
    const val MAX_PATTERN_LENGTH = 512
    const val DEFAULT_MAX_CHAR_READS = 250_000
    const val DEFAULT_TIMEOUT_MS = 50L
    private const val MAX_MATCHES_PER_PASS = 256

    class RegexExecutionTimeoutException(message: String) : RuntimeException(message)

    private class BoundedCharSequence(
        private val delegate: CharSequence,
        private val readCounter: IntArray,
        private val maxCharReads: Int,
        private val deadlineNanos: Long
    ) : CharSequence {
        override val length: Int get() = delegate.length

        override fun get(index: Int): Char {
            val count = ++readCounter[0]
            if (count > maxCharReads || ((count and 0x3FF) == 0 && System.nanoTime() > deadlineNanos)) {
                throw RegexExecutionTimeoutException("正则表达式匹配超出安全步数或耗时上限")
            }
            return delegate[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
            BoundedCharSequence(delegate.subSequence(startIndex, endIndex), readCounter, maxCharReads, deadlineNanos)

        override fun toString(): String = delegate.toString()
    }

    private fun wrap(
        input: CharSequence,
        maxCharReads: Int = DEFAULT_MAX_CHAR_READS,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): BoundedCharSequence = BoundedCharSequence(
        delegate = input,
        readCounter = IntArray(1),
        maxCharReads = maxCharReads,
        deadlineNanos = System.nanoTime() + timeoutMs * 1_000_000L
    )

    fun containsMatchIn(
        regex: Regex,
        input: CharSequence,
        maxCharReads: Int = DEFAULT_MAX_CHAR_READS,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): Boolean = try {
        regex.toPattern().matcher(wrap(input, maxCharReads, timeoutMs)).find()
    } catch (_: RegexExecutionTimeoutException) {
        false
    } catch (_: StackOverflowError) {
        false
    }

    fun findAllGroupValues(
        regex: Regex,
        input: CharSequence,
        maxMatches: Int = MAX_MATCHES_PER_PASS,
        maxCharReads: Int = DEFAULT_MAX_CHAR_READS,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): List<List<String>> {
        val matcher = regex.toPattern().matcher(wrap(input, maxCharReads, timeoutMs))
        val results = mutableListOf<List<String>>()
        var count = 0
        while (count < maxMatches && matcher.find()) {
            val groupCount = matcher.groupCount()
            val groups = ArrayList<String>(groupCount + 1)
            for (g in 0..groupCount) {
                groups += matcher.group(g).orEmpty()
            }
            results += groups
            count++
        }
        return results
    }

    fun replace(
        regex: Regex,
        input: String,
        replacement: String,
        maxCharReads: Int = DEFAULT_MAX_CHAR_READS,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): String {
        val matcher = regex.toPattern().matcher(wrap(input, maxCharReads, timeoutMs))
        val sb = StringBuffer(input.length)
        var replacements = 0
        while (replacements < MAX_MATCHES_PER_PASS && matcher.find()) {
            try {
                matcher.appendReplacement(sb, replacement)
            } catch (_: IllegalArgumentException) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement))
            } catch (_: IndexOutOfBoundsException) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement))
            }
            replacements++
        }
        matcher.appendTail(sb)
        return sb.toString()
    }
}
