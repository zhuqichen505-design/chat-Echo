package com.aiassistant.domain.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// ============ 1. P1-1 模式注入快捷芯片（默认普通对话关闭） ============

enum class EchoModeChip(
    val id: String,
    val label: String,
    val description: String,
    val instruction: String
) {
    DIRECT(
        id = "direct",
        label = "直奔结论",
        description = "跳过寒暄与铺垫，先给结论再简明展开",
        instruction = "请跳过寒暄、客套和总分总铺垫，直接给出核心结论与关键依据，保持简明克制。"
    ),
    DE_AI_PROSE(
        id = "de_ai_prose",
        label = "去 AI 味白描",
        description = "克制具体、少抽象形容词与常见套话",
        instruction = "行文使用克制具体的白描与自然口语，避免空泛抒情、排比说教与“仿佛/不禁/一丝/嘴角勾起”等常见 AI 套话。"
    ),
    SOCRATIC(
        id = "socratic",
        label = "追问拆解",
        description = "先厘清核心假设与盲点，再逐步引导",
        instruction = "先指出当前问题最关键的前提或潜在盲点，再分步拆解并给出 1–2 个有针对性的追问。"
    ),
    STRICT_REVIEW(
        id = "strict_review",
        label = "严苛审校",
        description = "直指逻辑漏洞、事实风险与冗余表达",
        instruction = "以严苛评审视角直指漏洞、前提缺陷和逻辑跳跃，不要照顾情绪性夸奖，优先给出可执行修正。"
    ),
    CONCISE_DIALOGUE(
        id = "concise_dialogue",
        label = "紧凑对白",
        description = "减少大段心理独白，用短句和动作推进",
        instruction = "接下来收紧叙事节奏，减少心理独白和重复解释，用简短有潜台词的对白与具体动作推进场景。"
    );

    companion object {
        fun parseIds(raw: String?): List<EchoModeChip> {
            if (raw.isNullOrBlank()) return emptyList()
            val tokens = raw.split(',', ';', '|', ' ').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
            return entries.filter { it.id in tokens }
        }

        fun encodeIds(chips: Collection<EchoModeChip>): String? =
            chips.map { it.id }.distinct().takeIf { it.isNotEmpty() }?.joinToString(",")
    }
}

// ============ 2. P1-3 世界书扩展枚举 ============

enum class WorldBookSelectiveLogic(val code: String, val displayName: String, val description: String) {
    AND_ANY("AND_ANY", "含任一次词", "命中主词，且同时命中任意一个次级关键词"),
    NOT_ALL("NOT_ALL", "非全含次词", "命中主词，且次级关键词未全部同时出现"),
    NOT_ANY("NOT_ANY", "不含任一次词", "命中主词，且次级关键词均未出现（适合消歧）"),
    AND_ALL("AND_ALL", "全含次词", "命中主词，且同时命中全部次级关键词");

    companion object {
        fun fromCode(raw: String?): WorldBookSelectiveLogic {
            val upper = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.code == upper } ?: when (upper) {
                "0" -> AND_ANY
                "1" -> NOT_ALL
                "2" -> NOT_ANY
                "3" -> AND_ALL
                else -> AND_ANY
            }
        }

        fun fromStInt(value: Int?): WorldBookSelectiveLogic = when (value) {
            1 -> NOT_ALL
            2 -> NOT_ANY
            3 -> AND_ALL
            else -> AND_ANY
        }

        fun toStInt(logic: WorldBookSelectiveLogic): Int = when (logic) {
            AND_ANY -> 0
            NOT_ALL -> 1
            NOT_ANY -> 2
            AND_ALL -> 3
        }
    }
}

enum class WorldBookInsertionPosition(val code: String, val displayName: String, val description: String) {
    AUTO("AUTO", "自动分区（推荐）", "常驻词条放前文静态缓存区，动态词条放尾槽零缓存击穿"),
    ZONE1_STATIC("ZONE1_STATIC", "前文静态区", "并入系统设定静态区，适合核心世界观"),
    ZONE3_TAIL("ZONE3_TAIL", "本轮尾槽", "并入本轮动态参考区，距回复最近且不毁缓存"),
    AT_DEPTH("AT_DEPTH", "按深度 @D 插入", "按指定深度插入历史消息附近，强近因引导");

    companion object {
        fun fromCode(raw: String?): WorldBookInsertionPosition =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

// ============ 3. P1-4 双态正则规则实体 ============

@Entity(
    tableName = "regex_rules",
    indices = [
        Index(value = ["isEnabled"]),
        Index(value = ["scope"]),
        Index(value = ["conversationId"])
    ]
)
data class RegexRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val pattern: String,
    val replacement: String = "",
    @ColumnInfo(defaultValue = "1") val isEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "'GLOBAL'") val scope: String = "GLOBAL", // GLOBAL / STORY / CONVERSATION
    val conversationId: Long? = null,
    @ColumnInfo(defaultValue = "1") val visualOnly: Boolean = true,       // 仅展示层清洗，不破坏发送上下文与缓存
    @ColumnInfo(defaultValue = "0") val promptOnly: Boolean = false,      // 仅发送给模型前清洗
    @ColumnInfo(defaultValue = "0") val minDepth: Int = 0,                // 生效最小深度（0 = 最新消息）
    val maxDepth: Int? = null,                                             // 生效最大深度（null = 不限）
    @ColumnInfo(defaultValue = "0") val renderAsCard: Boolean = false,    // 展示时把匹配块折叠成精美状态卡片（如 <status>/<ooc>）
    val cardTitle: String? = null,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ============ 4. P2-1 作品章节与剧情节拍 ============

enum class ChapterStatus(val code: String, val displayName: String) {
    DRAFT("DRAFT", "大纲"),
    WRITING("WRITING", "写作中"),
    COMPLETED("COMPLETED", "已完结");

    companion object {
        fun fromCode(raw: String?): ChapterStatus =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: DRAFT
    }
}

data class SceneBeat(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val detail: String = "",
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "story_chapters",
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["conversationId", "chapterIndex"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = Conversation::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StoryChapter(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val conversationId: Long,
    val chapterIndex: Int = 1,
    val title: String,
    @ColumnInfo(defaultValue = "''") val outline: String = "",
    val beatSheetJson: String? = null,
    @ColumnInfo(defaultValue = "''") val summary: String = "",
    val startMessageId: Long? = null,
    val endMessageId: Long? = null,
    @ColumnInfo(defaultValue = "0") val wordCount: Int = 0,
    @ColumnInfo(defaultValue = "3000") val targetWords: Int = 3000,
    @ColumnInfo(defaultValue = "'DRAFT'") val status: String = ChapterStatus.DRAFT.code,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun parseBeats(): List<SceneBeat> {
        if (beatSheetJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = com.google.gson.JsonParser.parseString(beatSheetJson)
                .takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
            arr.mapNotNull { el ->
                val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val title = obj.get("title")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim().orEmpty()
                if (title.isBlank()) return@mapNotNull null
                val id = obj.get("id")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                    ?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString()
                val detail = obj.get("detail")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString.orEmpty()
                val completed = obj.get("isCompleted")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean ?: false
                SceneBeat(id = id, title = title, detail = detail, isCompleted = completed)
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun encodeBeats(beats: List<SceneBeat>): String? =
            beats.takeIf { it.isNotEmpty() }?.let { Gson().toJson(it) }
    }
}

// ============ 5. P2-1 & P2-4 伏笔账本 ============

enum class ForeshadowingStatus(val code: String, val displayName: String) {
    OPEN("OPEN", "未回收"),
    PROGRESSED("PROGRESSED", "已推进"),
    RESOLVED("RESOLVED", "已回收");

    companion object {
        fun fromCode(raw: String?): ForeshadowingStatus =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: OPEN
    }
}

@Entity(
    tableName = "foreshadowing_items",
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["chapterId"]),
        Index(value = ["status"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = Conversation::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ForeshadowingItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val conversationId: Long,
    val chapterId: Long? = null,
    val title: String,
    @ColumnInfo(defaultValue = "''") val description: String = "",
    @ColumnInfo(defaultValue = "''") val plantedAtLabel: String = "",
    @ColumnInfo(defaultValue = "'OPEN'") val status: String = ForeshadowingStatus.OPEN.code,
    @ColumnInfo(defaultValue = "''") val resolutionNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ============ 6. P2-3 Codex 随剧情演进补丁 ============

data class CodexProgression(
    val id: String = java.util.UUID.randomUUID().toString(),
    val effectiveFromChapter: Int = 1,   // 生效章节号（<= 当前章节号时激活；0 或 1 表示全程/开篇）
    val timelineNodeId: Long? = null,    // 可选绑定时间线节点 ID
    val label: String = "",              // 简短阶段标题，如「第 5 章 · 叛逃断臂」
    val deltaNote: String = ""           // 状态变化补丁内容
)

// ============ 7. P2-4 风格 DNA 与文风权重模式 ============

enum class ProsePriorityMode(val code: String, val displayName: String, val description: String) {
    BALANCED("BALANCED", "均衡模式", "兼顾文风流畅度与完整世界观约束"),
    STYLE_FIRST("STYLE_FIRST", "文风优先", "精简百科设定占比（≤20%），防止文风干瘪成说明文"),
    LORE_STRICT("LORE_STRICT", "设定严谨", "全量优先加载世界书、时间线与硬约束");

    companion object {
        fun fromCode(raw: String?): ProsePriorityMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

data class StyleDnaProfile(
    val title: String = "自定义样章风格卡",
    val sentenceRhythm: String = "",
    val dialogueRatio: String = "",
    val narrativeDistance: String = "",
    val sensoryFocus: String = "",
    val punctuationHabits: String = "",
    val avoidHabits: String = "",
    val goldenExcerpts: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun isNotBlank(): Boolean = listOf(
        sentenceRhythm, dialogueRatio, narrativeDistance, sensoryFocus, punctuationHabits, avoidHabits
    ).any { it.isNotBlank() } || goldenExcerpts.any { it.isNotBlank() }

    fun toJson(): String = Gson().toJson(this)

    companion object {
        fun fromJson(raw: String?): StyleDnaProfile? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = com.google.gson.JsonParser.parseString(raw)
                    .takeIf { it.isJsonObject }?.asJsonObject ?: return null
                fun str(k: String) = obj.get(k)?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString.orEmpty()
                val excerpts = obj.get("goldenExcerpts")?.takeIf { it.isJsonArray }?.asJsonArray
                    ?.mapNotNull { it.takeIf { el -> el.isJsonPrimitive && !el.isJsonNull }?.asString?.takeIf { s -> s.isNotBlank() } }
                    .orEmpty()
                val updatedAt = obj.get("updatedAt")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asLong
                    ?: System.currentTimeMillis()
                StyleDnaProfile(
                    title = str("title").ifBlank { "自定义样章风格卡" },
                    sentenceRhythm = str("sentenceRhythm"),
                    dialogueRatio = str("dialogueRatio"),
                    narrativeDistance = str("narrativeDistance"),
                    sensoryFocus = str("sensoryFocus"),
                    punctuationHabits = str("punctuationHabits"),
                    avoidHabits = str("avoidHabits"),
                    goldenExcerpts = excerpts,
                    updatedAt = updatedAt
                )
            }.getOrNull()?.takeIf { it.isNotBlank() }
        }
    }
}

// ============ 8. P1-4 剧情/设定一致性 OOC 手动质检结果 ============

data class OocIssueItem(
    val severity: String = "INFO", // HIGH / MEDIUM / INFO
    val category: String = "一致性", // 人物OOC / 设定冲突 / 时间线 / 伏笔
    val description: String = "",
    val suggestion: String = ""
)

data class OocCheckResult(
    val score: Int = 100,
    val summary: String = "",
    val issues: List<OocIssueItem> = emptyList(),
    val modelName: String = "",
    val checkedAt: Long = System.currentTimeMillis()
)

// ============ 9. P2-2 原地 Diff 精修方向枚举（均支持用户自定义提示组合） ============

enum class InPlaceRefinePreset(
    val code: String,
    val displayName: String,
    val guidance: String
) {
    REWRITE("rewrite", "改写表达", "保留核心含义与事件走向，重构句式与措辞表达，使行文更自然贴合语境，禁止照抄原句。"),
    EXTEND("extend", "扩写细节", "在不改变既有走向的前提下，充实关键细节、动作或论据。"),
    SHORTEN("shorten", "精简压缩", "删去冗余铺垫与重复表述，让节奏更紧致利落。"),
    CHANGE_TONE("tone", "调整语气", "优化措辞温度、口吻与氛围（若用户有补充说明则严格按说明调整；若无补充说明则使语气更自然鲜明、贴合语境，不能照抄原文）。"),
    SENSORY("sensory", "增强画面感", "增加具象动作、光影声音或细节质感，减少抽象概括。"),
    DE_CLICHE("de_cliche", "去 AI 套话", "精准删改与替换机械套话、模板化排比及空洞修饰，让句式更像自然手写，禁止原样保留套话。")
}
