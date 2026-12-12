package com.aiassistant.utils

import com.aiassistant.domain.model.ProsePriorityMode
import com.aiassistant.domain.model.StyleDnaProfile
import com.google.gson.JsonParser

/**
 * P2-4 防“AI 味”文风引擎：
 * 1. 样章 Style DNA 提炼提示词、解析器与静态前缀注入块；
 * 2. 可编辑的中文高频 AI 套话黑名单与匹配定位器（供阅读页按需标黄与一键原地润色）；
 * 3. 文风优先 / 均衡 / 设定严谨 三态预算调节。
 */
object ProseStyleEngine {

    val DEFAULT_CHINESE_CLICHES: List<String> = listOf(
        "嘴角勾起一抹",
        "不易察觉的弧度",
        "空气仿佛凝固",
        "深吸一口气",
        "心中五味杂陈",
        "一丝不易察觉",
        "眼中闪过一丝",
        "指尖微微发白",
        "喉结上下滚动",
        "不由自主地",
        "仿佛要将人吞噬",
        "时间仿佛静止",
        "宛如雕塑一般",
        "唇角微扬",
        "眸色深沉",
        "低沉而富有磁性",
        "说不清道不明",
        "心头一震",
        "微微一愣"
    )

    data class ClicheMatch(
        val phrase: String,
        val start: Int,
        val end: Int
    )

    fun resolveBlacklist(customRaw: String?): List<String> {
        if (customRaw.isNullOrBlank()) return DEFAULT_CHINESE_CLICHES
        val parsed = customRaw.split('\n', ',', '，', ';', '；', '、')
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
        return parsed.ifEmpty { DEFAULT_CHINESE_CLICHES }
    }

    fun findClicheMatches(text: String, customRaw: String? = null): List<ClicheMatch> {
        if (text.isBlank()) return emptyList()
        val phrases = resolveBlacklist(customRaw)
        val matches = mutableListOf<ClicheMatch>()
        for (phrase in phrases) {
            var idx = text.indexOf(phrase, startIndex = 0, ignoreCase = true)
            while (idx >= 0) {
                matches += ClicheMatch(phrase, idx, idx + phrase.length)
                idx = text.indexOf(phrase, startIndex = idx + phrase.length, ignoreCase = true)
            }
        }
        return matches.sortedBy { it.start }
    }

    fun buildStyleDnaExtractionPrompt(sampleText: String): String = """
        你是一位资深文学编辑与文体分析专家。请分析以下样章的真实写作风格，提取出可复用的结构化「风格 DNA」，严格只输出一个 JSON 对象，禁止输出任何 JSON 之外的解释：
        {
          "title": "6~14字风格概括名",
          "sentenceRhythm": "句长分布、节奏松紧与分段习惯（30~60字）",
          "dialogueRatio": "对白占比、口语质感与潜台词特征（20~50字）",
          "narrativeDistance": "叙事人称、心理距离与视角克制度（20~50字）",
          "sensoryFocus": "偏好的感官描写通道与意象密度（20~50字）",
          "punctuationHabits": "标点与修辞克制习惯（20~40字）",
          "avoidHabits": "该样章明显回避的写法或套话（20~40字）",
          "goldenExcerpts": ["从样章原封不动摘录第1段最能体现文风的示范段落（80~200字）", "第2段示范原文（80~200字）"]
        }

        【待分析样章】：
        ${sampleText.trim().take(5000)}
    """.trimIndent()

    fun parseStyleDnaResponse(rawOutput: String, fallbackSample: String = ""): StyleDnaProfile? {
        val stripped = TimelineMemoryHelper.stripThinkingTags(rawOutput)
        val cleaned = stripped.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val jsonStr = cleaned.substring(start, end + 1)
        return runCatching {
            val obj = JsonParser.parseString(jsonStr).asJsonObject
            fun str(k: String) = obj.get(k)?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim().orEmpty()
            val excerpts = obj.get("goldenExcerpts")?.takeIf { it.isJsonArray }?.asJsonArray
                ?.mapNotNull { it.takeIf { el -> el.isJsonPrimitive && !el.isJsonNull }?.asString?.trim()?.takeIf { s -> s.isNotBlank() } }
                ?.take(2)
                .orEmpty()
                .ifEmpty {
                    fallbackSample.trim().split(Regex("\n\\s*\n"))
                        .map { it.trim() }.filter { it.length >= 40 }.take(2)
                }
            StyleDnaProfile(
                title = str("title").ifBlank { "自定义样章风格卡" },
                sentenceRhythm = str("sentenceRhythm"),
                dialogueRatio = str("dialogueRatio"),
                narrativeDistance = str("narrativeDistance"),
                sensoryFocus = str("sensoryFocus"),
                punctuationHabits = str("punctuationHabits"),
                avoidHabits = str("avoidHabits"),
                goldenExcerpts = excerpts,
                updatedAt = System.currentTimeMillis()
            ).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun formatStyleDnaPromptBlock(profile: StyleDnaProfile?, mode: ProsePriorityMode, clicheBlacklist: List<String> = emptyList()): String? {
        val parts = mutableListOf<String>()
        if (profile != null && profile.isNotBlank()) {
            val specs = listOfNotNull(
                profile.sentenceRhythm.takeIf { it.isNotBlank() }?.let { "- 句式与节奏：$it" },
                profile.dialogueRatio.takeIf { it.isNotBlank() }?.let { "- 对白与潜台词：$it" },
                profile.narrativeDistance.takeIf { it.isNotBlank() }?.let { "- 叙事距离：$it" },
                profile.sensoryFocus.takeIf { it.isNotBlank() }?.let { "- 感官与意象：$it" },
                profile.punctuationHabits.takeIf { it.isNotBlank() }?.let { "- 标点习惯：$it" },
                profile.avoidHabits.takeIf { it.isNotBlank() }?.let { "- 风格回避：$it" }
            )
            if (specs.isNotEmpty()) {
                parts += "【作品风格 DNA（${profile.title}）】\n" + specs.joinToString("\n")
            }
            if (profile.goldenExcerpts.isNotEmpty()) {
                parts += "【示范文风节选（模仿节奏与质感，切勿照抄情节）】\n" +
                    profile.goldenExcerpts.mapIndexed { i, ex -> "范例 ${i + 1}：$ex" }.joinToString("\n\n")
            }
        }
        when (mode) {
            ProsePriorityMode.STYLE_FIRST -> {
                parts += "【文风优先模式】：请优先保证文学质感、自然对白与场景留白，切勿生硬罗列百科设定；用具体动作与细节展示信息。"
            }
            ProsePriorityMode.LORE_STRICT -> {
                parts += "【设定严谨模式】：请严格核对人物状态、世界书规则、时间线与未回收伏笔，确保事实零穿帮。"
            }
            ProsePriorityMode.BALANCED -> Unit
        }
        if (clicheBlacklist.isNotEmpty()) {
            parts += "【避免高频套话】：请尽量避开以下机械表达：${clicheBlacklist.take(12).joinToString("、")}。"
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n")
    }

    /** 根据文风权重模式调节世界书预算上限，防止「文风优先」模式下百科设定挤爆文风。 */
    fun adjustWorldBookBudget(baseBudget: Int, mode: ProsePriorityMode): Int = when (mode) {
        ProsePriorityMode.STYLE_FIRST -> (baseBudget * 0.45f).toInt().coerceAtLeast(320)
        ProsePriorityMode.BALANCED -> baseBudget
        ProsePriorityMode.LORE_STRICT -> (baseBudget * 1.45f).toInt().coerceAtMost(4000)
    }
}
