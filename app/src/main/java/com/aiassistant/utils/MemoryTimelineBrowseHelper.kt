package com.aiassistant.utils

import com.aiassistant.domain.model.MemoryItem
import com.aiassistant.domain.model.TimelineNode

/**
 * 长对话时间线与会话设定的纯逻辑浏览、检索、分组、排序与快速定位引擎。
 * 供「会话设定与规则」「时间线」及「时间轴与多维设定工作台」共用，确保数百条记录下依然可读、可搜、可秒定位。
 */
object MemoryTimelineBrowseHelper {

    enum class MemoryStatusFilter(val label: String) {
        ALL("全部"),
        PINNED("已置顶"),
        ENABLED("已启用"),
        DISABLED("已停用")
    }

    enum class BrowseSortOrder(val label: String) {
        NEWEST_FIRST("最新优先"),
        OLDEST_FIRST("最早优先")
    }

    data class ParsedSettingDisplay(
        val categoryLabel: String,
        val body: String
    )

    data class IndexedTimelineNode(
        val chronologicalNumber: Int,
        val node: TimelineNode
    )

    data class TimelineJumpStage(
        val timeTag: String,
        val firstDisplayIndex: Int,
        val count: Int
    )

    private val bracketCategoryRegex = Regex("""^【([^】]{1,14})】\s*(.*)$""", RegexOption.DOT_MATCHES_ALL)
    private val colonCategoryRegex = Regex("""^([\u4e00-\u9fa5A-Za-z0-9/·]{2,10})[：:]\s*(.+)$""", RegexOption.DOT_MATCHES_ALL)
    private val indexQueryRegex = Regex("""^#(\d+)$""")

    fun parseSettingDisplay(rawContent: String, fallbackCategoryKey: String? = null): ParsedSettingDisplay {
        val trimmed = rawContent.trim()
        bracketCategoryRegex.matchEntire(trimmed)?.let { m ->
            val label = m.groupValues[1].trim()
            val body = m.groupValues[2].trim().ifBlank { trimmed }
            if (label.isNotBlank()) return ParsedSettingDisplay(label, body)
        }
        colonCategoryRegex.matchEntire(trimmed)?.let { m ->
            val label = m.groupValues[1].trim()
            val body = m.groupValues[2].trim()
            if (label.isNotBlank() && body.isNotBlank()) {
                return ParsedSettingDisplay(label, body)
            }
        }
        val fallback = fallbackCategoryKey?.takeIf { it.isNotBlank() }?.let {
            EchoMemoryCategory.fromKey(it).displayName
        } ?: EchoMemoryCategory.inferFromContent(trimmed).first.displayName
        return ParsedSettingDisplay(fallback, trimmed)
    }

    fun splitQueryTokens(query: String): List<String> =
        query.trim()
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

    fun matchesAllTokens(haystack: String, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return true
        val lower = haystack.lowercase()
        return tokens.all { token -> lower.contains(token.lowercase()) }
    }

    fun extractDistinctSettingCategories(items: List<MemoryItem>): List<Pair<String, Int>> {
        val counts = linkedMapOf<String, Int>()
        items.forEach { item ->
            val label = parseSettingDisplay(item.content, item.category).categoryLabel
            counts[label] = (counts[label] ?: 0) + 1
        }
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key to it.value }
    }

    fun filterAndSortSessionMemories(
        items: List<MemoryItem>,
        query: String = "",
        categoryFilter: String? = null,
        statusFilter: MemoryStatusFilter = MemoryStatusFilter.ALL,
        sortOrder: BrowseSortOrder = BrowseSortOrder.NEWEST_FIRST
    ): List<MemoryItem> {
        val tokens = splitQueryTokens(query)
        val exactIndex = query.trim().let { indexQueryRegex.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }
        val baseSorted = when (sortOrder) {
            BrowseSortOrder.NEWEST_FIRST -> items.sortedWith(
                compareByDescending<MemoryItem> { it.isPinned }
                    .thenByDescending { it.updatedAt }
                    .thenByDescending { it.id }
            )
            BrowseSortOrder.OLDEST_FIRST -> items.sortedWith(
                compareBy<MemoryItem> { it.createdAt }.thenBy { it.id }
            )
        }
        return baseSorted.mapIndexedNotNull { idx, item ->
            val displayNumber = idx + 1
            val statusMatch = when (statusFilter) {
                MemoryStatusFilter.ALL -> true
                MemoryStatusFilter.PINNED -> item.isPinned
                MemoryStatusFilter.ENABLED -> item.isEnabled
                MemoryStatusFilter.DISABLED -> !item.isEnabled
            }
            if (!statusMatch) return@mapIndexedNotNull null

            val parsed = parseSettingDisplay(item.content, item.category)
            if (categoryFilter != null && parsed.categoryLabel != categoryFilter) {
                return@mapIndexedNotNull null
            }

            val queryMatch = when {
                tokens.isEmpty() -> true
                exactIndex != null -> displayNumber == exactIndex || item.content.contains(query.trim(), ignoreCase = true)
                else -> matchesAllTokens("${parsed.categoryLabel} ${item.content} ${item.keywords.orEmpty()}", tokens)
            }
            if (queryMatch) item else null
        }
    }

    fun filterAndSortTimelineNodes(
        chronologicalNodes: List<TimelineNode>,
        query: String = "",
        categoryFilter: TimelineCategory? = null,
        timeTagFilter: String? = null,
        sortOrder: BrowseSortOrder = BrowseSortOrder.NEWEST_FIRST
    ): List<IndexedTimelineNode> {
        val sortedChronological = chronologicalNodes.sortedWith(
            compareBy<TimelineNode> { it.orderIndex }.thenBy { it.createdAt }.thenBy { it.id }
        )
        val indexed = sortedChronological.mapIndexed { idx, node ->
            IndexedTimelineNode(chronologicalNumber = idx + 1, node = node)
        }
        val tokens = splitQueryTokens(query)
        val exactIndex = query.trim().let { indexQueryRegex.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

        val filtered = indexed.filter { entry ->
            val node = entry.node
            val cat = TimelineCategory.fromKey(node.category)
            val catMatch = categoryFilter == null || cat == categoryFilter
            val timeMatch = timeTagFilter.isNullOrBlank() ||
                node.timeTag.trim() == timeTagFilter ||
                node.timeTag.contains(timeTagFilter, ignoreCase = true)
            val queryMatch = when {
                tokens.isEmpty() -> true
                exactIndex != null -> entry.chronologicalNumber == exactIndex ||
                    node.event.contains(query.trim(), ignoreCase = true) ||
                    node.timeTag.contains(query.trim(), ignoreCase = true)
                else -> matchesAllTokens("${node.timeTag} ${cat.displayName} ${node.event}", tokens)
            }
            catMatch && timeMatch && queryMatch
        }
        return when (sortOrder) {
            BrowseSortOrder.NEWEST_FIRST -> filtered.asReversed()
            BrowseSortOrder.OLDEST_FIRST -> filtered
        }
    }

    /**
     * 按当前展示顺序提取时间阶段快速跳转锚点（每个 timeTag 保留首次出现的列表下标与节点计数）。
     */
    fun extractTimelineJumpStages(displayNodes: List<IndexedTimelineNode>): List<TimelineJumpStage> {
        val firstIndexByTag = linkedMapOf<String, Int>()
        val countByTag = linkedMapOf<String, Int>()
        displayNodes.forEachIndexed { idx, entry ->
            val tag = entry.node.timeTag.trim().ifBlank { "未标时段" }
            if (tag !in firstIndexByTag) firstIndexByTag[tag] = idx
            countByTag[tag] = (countByTag[tag] ?: 0) + 1
        }
        return firstIndexByTag.map { (tag, firstIdx) ->
            TimelineJumpStage(
                timeTag = tag,
                firstDisplayIndex = firstIdx,
                count = countByTag[tag] ?: 1
            )
        }
    }

    fun filterReconcileEvents(
        events: List<TimelineEventItem>,
        query: String = "",
        timeFilter: String = "全部",
        categoryFilter: TimelineCategory? = null,
        newestFirst: Boolean = false
    ): List<TimelineEventItem> {
        val tokens = splitQueryTokens(query)
        val filtered = events.filter { event ->
            val matchTime = timeFilter == "全部" ||
                event.timeTag.trim() == timeFilter ||
                event.timeTag.contains(timeFilter, ignoreCase = true)
            val matchCat = categoryFilter == null || event.category == categoryFilter
            val matchQuery = matchesAllTokens("${event.timeTag} ${event.category.displayName} ${event.content}", tokens)
            matchTime && matchCat && matchQuery
        }
        return if (newestFirst) filtered.asReversed() else filtered
    }

    fun filterReconcileSettings(
        settings: List<AtemporalSettingItem>,
        query: String = "",
        categoryFilter: String? = null
    ): List<AtemporalSettingItem> {
        val tokens = splitQueryTokens(query)
        return settings.filter { setting ->
            val matchCat = categoryFilter.isNullOrBlank() || setting.category == categoryFilter
            val matchQuery = matchesAllTokens(
                "${setting.category} ${setting.content} ${setting.previousContent.orEmpty()} ${setting.evidence} ${setting.changeReason}",
                tokens
            )
            matchCat && matchQuery
        }
    }

    /**
     * 计算搜索关键词在文本中的高亮区间（不区分大小写、自动合并重叠区间）。
     */
    fun findHighlightRanges(text: String, query: String): List<IntRange> {
        if (text.isEmpty()) return emptyList()
        val tokens = splitQueryTokens(query).filter { !indexQueryRegex.matches(it) }
        if (tokens.isEmpty()) return emptyList()
        val lowerText = text.lowercase()
        val raw = mutableListOf<IntRange>()
        for (token in tokens) {
            val lowerToken = token.lowercase()
            if (lowerToken.isEmpty()) continue
            var start = 0
            while (start < lowerText.length) {
                val found = lowerText.indexOf(lowerToken, startIndex = start)
                if (found < 0) break
                raw += found until (found + lowerToken.length)
                start = found + lowerToken.length
            }
        }
        if (raw.isEmpty()) return emptyList()
        val sorted = raw.sortedBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (range in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null && range.first <= prev.last + 1) {
                merged[merged.lastIndex] = prev.first..maxOf(prev.last, range.last)
            } else {
                merged += range
            }
        }
        return merged
    }
}
