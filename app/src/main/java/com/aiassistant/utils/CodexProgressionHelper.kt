package com.aiassistant.utils

import com.aiassistant.domain.model.CodexProgression
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * P2-3 Codex 随章节/时间线演进补丁工具：
 * 角色卡与世界书词条均保持原设定无损，按当前写作章节号（或已发生时间线节点）自动拼接生效的状态演进补丁。
 */
object CodexProgressionHelper {

    private val gson = Gson()

    fun parse(json: String?): List<CodexProgression> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = com.google.gson.JsonParser.parseString(json)
                .takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
            arr.mapNotNull { el ->
                val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val deltaNote = obj.get("deltaNote")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString.orEmpty()
                if (deltaNote.isBlank()) return@mapNotNull null
                val id = obj.get("id")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                    ?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString()
                val chapter = obj.get("effectiveFromChapter")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt ?: 1
                val timelineNodeId = obj.get("timelineNodeId")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asLong
                val label = obj.get("label")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString.orEmpty()
                CodexProgression(
                    id = id,
                    effectiveFromChapter = chapter,
                    timelineNodeId = timelineNodeId,
                    label = label,
                    deltaNote = deltaNote
                )
            }.sortedBy { it.effectiveFromChapter }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<CodexProgression>): String? =
        items.filter { it.deltaNote.isNotBlank() }
            .sortedBy { it.effectiveFromChapter }
            .takeIf { it.isNotEmpty() }
            ?.let { gson.toJson(it) }

    /**
     * 筛选截至当前进度已生效的演进补丁：
     * - 若绑定了具体 timelineNodeId，则要求该节点已存在于当前对话时间线中；
     * - 否则按 effectiveFromChapter <= currentChapterIndex（未分章时默认全部 <= 1 或当 currentChapterIndex == null 时按全部生效）判定。
     */
    fun filterActive(
        progressions: List<CodexProgression>,
        currentChapterIndex: Int? = null,
        existingTimelineNodeIds: Set<Long> = emptySet()
    ): List<CodexProgression> {
        if (progressions.isEmpty()) return emptyList()
        return progressions.filter { item ->
            if (item.deltaNote.isBlank()) return@filter false
            if (item.timelineNodeId != null) {
                item.timelineNodeId in existingTimelineNodeIds
            } else if (currentChapterIndex != null && currentChapterIndex > 0) {
                item.effectiveFromChapter <= currentChapterIndex
            } else {
                true
            }
        }.sortedBy { it.effectiveFromChapter }
    }

    fun formatPromptPatch(
        progressions: List<CodexProgression>,
        currentChapterIndex: Int? = null,
        existingTimelineNodeIds: Set<Long> = emptySet()
    ): String? {
        val active = filterActive(progressions, currentChapterIndex, existingTimelineNodeIds)
        if (active.isEmpty()) return null
        val lines = active.map { p ->
            val tag = p.label.trim().ifBlank { "第 ${p.effectiveFromChapter.coerceAtLeast(1)} 章起" }
            "  * [$tag] ${p.deltaNote.trim()}"
        }
        return "最新状态演进（优先级高于早期基础设定）：\n" + lines.joinToString("\n")
    }
}
