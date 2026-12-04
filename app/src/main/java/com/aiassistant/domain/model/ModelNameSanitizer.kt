package com.aiassistant.domain.model

/**
 * 统一的模型 ID 清洗与校验规则：
 * - 允许中转站常见的渠道前缀/后缀方括号命名（如 `[量-恺撒]claude-opus-4-6`、`gemini-2.5-pro[free]`）；
 * - 继续拦截空白、控制字符、首尾引号/反斜杠，以及残缺或不配对的 JSON 数组碎片（如 `["gpt-4"`、`["gpt-4"]`、`gpt-4"]`、`[]`）。
 */
object ModelNameSanitizer {
    private val blockedEdgeChars = setOf('"', '“', '”', '\'', '`', '\\')

    fun sanitize(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isBlank()) return null
        if (value.any { it.isISOControl() }) return null
        if (value.first() in blockedEdgeChars || value.last() in blockedEdgeChars) return null
        if (value.first() == ']' || value.last() == '[') return null
        if (value.first() == '[' || value.last() == ']') {
            if (looksLikeJsonArrayFragment(value) || !hasBalancedNonEmptyBrackets(value)) {
                return null
            }
        }
        return value
    }

    fun sanitizeAll(models: List<String>): List<String> =
        models.mapNotNull(::sanitize).distinct()

    private fun looksLikeJsonArrayFragment(value: String): Boolean {
        return value.startsWith("[\"") ||
            value.startsWith("['") ||
            value.startsWith("[{") ||
            value.endsWith("\"]") ||
            value.endsWith("']") ||
            value.endsWith("}]")
    }

    private fun hasBalancedNonEmptyBrackets(value: String): Boolean {
        var depth = 0
        var hasContentInCurrentBracket = false
        for (ch in value) {
            when (ch) {
                '[' -> {
                    depth++
                    hasContentInCurrentBracket = false
                }
                ']' -> {
                    if (depth == 0 || !hasContentInCurrentBracket) return false
                    depth--
                    if (depth > 0) hasContentInCurrentBracket = true
                }
                else -> {
                    if (depth > 0 && !ch.isWhitespace()) {
                        hasContentInCurrentBracket = true
                    }
                }
            }
        }
        return depth == 0
    }
}
