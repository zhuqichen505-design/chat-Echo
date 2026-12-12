package com.aiassistant.utils

import com.aiassistant.domain.model.RegexRuleEntity
import java.util.Locale

/**
 * Echo 双态正则引擎（P1-4）：
 * - visualOnly（仅展示清洗）：渲染层清洗/折叠 <status>/<ooc>/<plan> 等结构块，绝不修改发给模型的历史上下文（0 缓存破坏）；
 * - promptOnly（发送层清洗）：支持 minDepth..maxDepth 深度范围清洗；
 * - 1000 容量线程安全 LRU Regex 编译缓存，正则语法错误自动安全跳过、永不崩溃或吞字。
 */
object EchoRegexEngine {

    private const val MAX_CACHE_SIZE = 1000

    private val regexCache = object : LinkedHashMap<String, Regex?>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex?>?): Boolean =
            size > MAX_CACHE_SIZE
    }

    data class ExtractedVisualCard(
        val title: String,
        val body: String
    )

    data class VisualRenderResult(
        val displayContent: String,
        val cards: List<ExtractedVisualCard> = emptyList()
    )

    /** 常用预设模板：用户一键添加到正则库即可使用，默认不自动强制启用。 */
    val PRESET_TEMPLATES: List<RegexRuleEntity> = listOf(
        RegexRuleEntity(
            name = "折叠 <status> 状态栏卡片",
            pattern = "<status>([\\s\\S]*?)</status>",
            replacement = "",
            visualOnly = true,
            promptOnly = false,
            renderAsCard = true,
            cardTitle = "状态栏"
        ),
        RegexRuleEntity(
            name = "折叠 <ooc> 导演旁白卡片",
            pattern = "<ooc>([\\s\\S]*?)</ooc>",
            replacement = "",
            visualOnly = true,
            promptOnly = false,
            renderAsCard = true,
            cardTitle = "场外旁白 (OOC)"
        ),
        RegexRuleEntity(
            name = "隐藏 <plan> 剧情规划块（仅展示）",
            pattern = "<plan>[\\s\\S]*?</plan>",
            replacement = "",
            visualOnly = true,
            promptOnly = false,
            renderAsCard = false
        )
    )

    fun filterApplicableRules(
        rules: List<RegexRuleEntity>,
        isStory: Boolean,
        conversationId: Long?,
        depth: Int,
        forVisual: Boolean
    ): List<RegexRuleEntity> {
        if (rules.isEmpty()) return emptyList()
        return rules.filter { rule ->
            if (!rule.isEnabled || rule.pattern.isBlank()) return@filter false
            val modeOk = if (forVisual) rule.visualOnly else rule.promptOnly
            if (!modeOk) return@filter false
            val scopeOk = when (rule.scope.uppercase(Locale.ROOT)) {
                "GLOBAL" -> true
                "STORY" -> isStory
                "CONVERSATION" -> conversationId != null && rule.conversationId == conversationId
                else -> true
            }
            if (!scopeOk) return@filter false
            if (depth < rule.minDepth.coerceAtLeast(0)) return@filter false
            if (rule.maxDepth != null && depth > rule.maxDepth) return@filter false
            true
        }.sortedWith(compareBy<RegexRuleEntity> { it.sortOrder }.thenBy { it.id })
    }

    /** 展示层清洗与卡片提取：永不修改原始数据库消息内容。 */
    fun applyVisualRules(
        rawContent: String,
        rules: List<RegexRuleEntity>,
        isStory: Boolean,
        conversationId: Long?,
        depth: Int = 0
    ): VisualRenderResult {
        if (rawContent.isBlank() || rules.isEmpty()) return VisualRenderResult(rawContent)
        val active = filterApplicableRules(rules, isStory, conversationId, depth, forVisual = true)
        if (active.isEmpty()) return VisualRenderResult(rawContent)

        var current = rawContent
        val cards = mutableListOf<ExtractedVisualCard>()
        for (rule in active) {
            val regex = compile(rule.pattern) ?: continue
            runCatching {
                if (rule.renderAsCard) {
                    val matches = BoundedRegex.findAllGroupValues(regex, current)
                    if (matches.isNotEmpty()) {
                        val nextContent = BoundedRegex.replace(regex, current, rule.replacement)
                        val ruleCards = matches.mapNotNull { groups ->
                            val body = (if (groups.size > 1) groups[1] else groups[0]).trim()
                            body.takeIf { it.isNotBlank() }?.let {
                                ExtractedVisualCard(
                                    title = rule.cardTitle?.takeIf { t -> t.isNotBlank() } ?: rule.name,
                                    body = it
                                )
                            }
                        }
                        current = nextContent
                        cards += ruleCards
                    }
                } else {
                    current = BoundedRegex.replace(regex, current, rule.replacement)
                }
            }
        }
        val cleaned = current.replace(Regex("\n{3,}"), "\n\n").trim()
        // 避免全被洗空时用户看到空白气泡：保留原文本或由卡片承载
        return VisualRenderResult(
            displayContent = if (cleaned.isBlank() && cards.isEmpty()) rawContent else cleaned,
            cards = cards
        )
    }

    /** 发送层清洗：仅在用户显式配置了 promptOnly 规则时执行。 */
    fun applyPromptRules(
        rawContent: String,
        rules: List<RegexRuleEntity>,
        isStory: Boolean,
        conversationId: Long?,
        depth: Int
    ): String {
        if (rawContent.isBlank() || rules.isEmpty()) return rawContent
        val active = filterApplicableRules(rules, isStory, conversationId, depth, forVisual = false)
        if (active.isEmpty()) return rawContent

        var current = rawContent
        for (rule in active) {
            val regex = compile(rule.pattern) ?: continue
            runCatching {
                current = BoundedRegex.replace(regex, current, rule.replacement)
            }
        }
        return current.replace(Regex("\n{3,}"), "\n\n").trim().ifBlank { rawContent }
    }

    fun isValidRegex(pattern: String): Boolean {
        if (pattern.isBlank() || pattern.length > BoundedRegex.MAX_PATTERN_LENGTH) return false
        return runCatching {
            val slashMatch = parseOptionalSlashFlags(pattern)
            if (slashMatch != null) Regex(slashMatch.first, slashMatch.second)
            else Regex(pattern)
        }.isSuccess
    }

    fun compile(rawPattern: String): Regex? {
        if (rawPattern.isBlank() || rawPattern.length > BoundedRegex.MAX_PATTERN_LENGTH) return null
        synchronized(regexCache) {
            if (regexCache.containsKey(rawPattern)) return regexCache[rawPattern]
        }
        val compiled = runCatching {
            val slashMatch = parseOptionalSlashFlags(rawPattern)
            if (slashMatch != null) Regex(slashMatch.first, slashMatch.second)
            else Regex(rawPattern, setOf(RegexOption.IGNORE_CASE))
        }.getOrNull()
        synchronized(regexCache) {
            regexCache[rawPattern] = compiled
        }
        return compiled
    }

    private fun parseOptionalSlashFlags(raw: String): Pair<String, Set<RegexOption>>? {
        if (!raw.startsWith("/") || raw.length < 3) return null
        val lastSlash = raw.lastIndexOf('/')
        if (lastSlash <= 1) return null
        val flags = raw.substring(lastSlash + 1)
        if (flags.any { it !in "imsug" }) return null
        val options = mutableSetOf<RegexOption>()
        if ('i' in flags) options += RegexOption.IGNORE_CASE
        if ('m' in flags) options += RegexOption.MULTILINE
        if ('s' in flags) options += RegexOption.DOT_MATCHES_ALL
        return raw.substring(1, lastSlash) to options
    }
}
