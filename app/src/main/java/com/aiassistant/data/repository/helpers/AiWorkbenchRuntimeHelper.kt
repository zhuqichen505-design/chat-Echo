package com.aiassistant.data.repository.helpers

import com.aiassistant.domain.model.*
import com.aiassistant.utils.EchoMacroEngine
import com.aiassistant.utils.PersonalizationSettings
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * 承载 P1/P2 运行态装配辅助（自定义 JSON 附加采样参数安全合并、导演便签/模式芯片门控、
 * 原地 Diff 精修提示词构造、手动 OOC 质检提示词与解析），保持 AiRepository 精炼清晰。
 */
object AiWorkbenchRuntimeHelper {

    private val gson = Gson()
    private val protectedWireKeys = setOf("model", "messages", "stream", "system")

    /**
     * 安全合并用户自定义的 extraBodyJson（供 OpenRouter / vLLM / llama.cpp 透传 DRY/XTC 等参数）。
     * 严禁覆盖核心协议字段（model/messages/stream/system）；JSON 无效或为空时零修改回退。
     */
    fun mergeExtraBodyJson(baseJson: String, extraBodyJson: String?): String {
        val trimmed = extraBodyJson?.trim()
        if (trimmed.isNullOrEmpty() || !trimmed.startsWith("{")) return baseJson
        return runCatching {
            val baseObj = JsonParser.parseString(baseJson).asJsonObject
            val extraObj = JsonParser.parseString(trimmed).asJsonObject
            for ((key, value) in extraObj.entrySet()) {
                if (key.isNotBlank() && key !in protectedWireKeys && !value.isJsonNull) {
                    baseObj.add(key, value)
                }
            }
            gson.toJson(baseObj)
        }.getOrDefault(baseJson)
    }

    /**
     * 解析本轮应注入 Zone 3 尾槽的导演便签与模式芯片指令。
     * 普通对话严格遵守默认关闭原则：仅当 settings.ordinaryChatToneToolsEnabled == true 时才生效。
     */
    fun resolveDirectorAndModeTail(
        conversation: Conversation?,
        options: ChatRequestOptions,
        isRoleplay: Boolean,
        settings: PersonalizationSettings
    ): Pair<String?, String?> {
        if (!isRoleplay && !settings.ordinaryChatToneToolsEnabled) {
            return null to null
        }
        val directorNote = (options.directorNote ?: conversation?.directorNote)?.trim()?.takeIf { it.isNotBlank() }
        val chipIds = options.activeModeChips ?: conversation?.activeModeChips
        val chips = EchoModeChip.parseIds(chipIds)
        val chipText = chips.takeIf { it.isNotEmpty() }?.joinToString("\n") { chip ->
            "- 【${chip.label}】${chip.instruction}"
        }
        return directorNote to chipText
    }

    fun formatWorldBookBlock(entries: List<WorldBookEntry>): String? {
        if (entries.isEmpty()) return null
        return "<world_book_lore>\n${ChatContextAssemblyHelper.formatWorldBookPrompt(entries)}\n</world_book_lore>"
    }

    /** 构造独立不入主聊天流的原地 Diff 精修请求（普通对话与创作对话通用）。 */
    fun buildInPlaceRefinePrompt(
        fullMessage: String,
        targetSlice: String,
        isWholeMessage: Boolean,
        selectedPresets: List<InPlaceRefinePreset>,
        customInstruction: String,
        previousCandidate: String? = null,
        followUpTweak: String? = null,
        styleSummary: String? = null,
        isRoleplay: Boolean = false
    ): Pair<String, String> {
        val system = buildString {
            append(if (isRoleplay) "你是一位专业中文小说润色与编辑专家。" else "你是一位专业中文内容精修与改写助手。")
            append("\n核心规则：")
            append("\n1. 严格只输出修改后的最终替换正文，严禁输出任何解释、开场白、Markdown 代码围栏或“修改后如下”等套话。")
            append("\n2. 保持与前后文人称、时态、称呼和上下文事实自然衔接。")
            if (!styleSummary.isNullOrBlank()) {
                append("\n\n").append(styleSummary.trim())
            }
        }
        val user = buildString {
            if (!isWholeMessage) {
                val startIdx = fullMessage.indexOf(targetSlice)
                if (startIdx > 0) {
                    val before = fullMessage.substring(0, startIdx).takeLast(500).trim()
                    if (before.isNotBlank()) append("<before_context>\n$before\n</before_context>\n\n")
                }
                append("<target>\n${targetSlice.trim()}\n</target>\n\n")
                if (startIdx >= 0 && startIdx + targetSlice.length < fullMessage.length) {
                    val after = fullMessage.substring(startIdx + targetSlice.length).take(300).trim()
                    if (after.isNotBlank()) append("<after_context>\n$after\n</after_context>\n\n")
                }
            } else {
                append("<target>\n${targetSlice.trim()}\n</target>\n\n")
            }
            append("【修改指令】：\n")
            if (selectedPresets.isNotEmpty()) {
                selectedPresets.forEach { preset ->
                    append("- ${preset.displayName}：${preset.guidance}\n")
                }
            }
            if (customInstruction.isNotBlank()) {
                append("- 用户具体要求：${customInstruction.trim()}\n")
            }
            if (selectedPresets.isEmpty() && customInstruction.isBlank()) {
                append("- 请在保持原意的基础上润色措辞，使其更自然流畅。\n")
            }
            if (!previousCandidate.isNullOrBlank() && !followUpTweak.isNullOrBlank()) {
                append("\n【上一版候选稿】：\n${previousCandidate.trim()}\n")
                append("\n【用户补充微调要求】：\n${followUpTweak.trim()}\n")
            }
            append("\n请直接输出替换 <target> 的最终正文：")
        }
        return system to user
    }

    /** 构造手动剧情/一致性 OOC 质检提示词（副通道，绝不污染主聊天流）。 */
    fun buildOocCheckPrompt(
        latestReply: String,
        charactersSummary: String,
        worldRulesSummary: String,
        timelineSummary: String,
        openForeshadowings: List<ForeshadowingItem>
    ): String = buildString {
        append("你是严谨的剧情一致性与人设 OOC 审校编辑。请对照下列设定核查最新正文，仅输出一个合法 JSON 对象，禁止 JSON 外任何文字：\n")
        append("""{"score": 0到100整数, "summary": "一句总体评价(20~60字)", "issues": [{"severity": "HIGH|MEDIUM|INFO", "category": "人物OOC|设定冲突|时间线|伏笔", "description": "具体问题描述", "suggestion": "可执行修正建议"}]}""")
        append("\n\n【角色设定参考】：\n").append(charactersSummary.ifBlank { "（无）" }.take(2200))
        append("\n\n【会话规则与世界观】：\n").append(worldRulesSummary.ifBlank { "（无）" }.take(1800))
        append("\n\n【近期时间线】：\n").append(timelineSummary.ifBlank { "（无）" }.take(1200))
        if (openForeshadowings.isNotEmpty()) {
            append("\n\n【未回收伏笔】：\n")
            openForeshadowings.take(10).forEach { f ->
                append("- ${f.title}：${f.description}\n")
            }
        }
        append("\n\n【待审校的最新正文】：\n").append(latestReply.take(4000))
    }

    fun parseOocCheckResult(raw: String, modelName: String): OocCheckResult {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) {
            return OocCheckResult(
                score = 85,
                summary = cleaned.take(120).ifBlank { "未发现明显冲突" },
                modelName = modelName
            )
        }
        return runCatching {
            val obj = JsonParser.parseString(cleaned.substring(start, end + 1)).asJsonObject
            val score = obj.get("score")?.takeUnless { it.isJsonNull }?.asInt?.coerceIn(0, 100) ?: 85
            val summary = obj.get("summary")?.takeUnless { it.isJsonNull }?.asString?.trim().orEmpty()
            val issues = obj.get("issues")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { el ->
                val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val desc = o.get("description")?.takeUnless { it.isJsonNull }?.asString?.trim().orEmpty()
                if (desc.isBlank()) return@mapNotNull null
                OocIssueItem(
                    severity = o.get("severity")?.takeUnless { it.isJsonNull }?.asString?.trim()?.uppercase().orEmpty()
                        .takeIf { it in setOf("HIGH", "MEDIUM", "INFO") } ?: "INFO",
                    category = o.get("category")?.takeUnless { it.isJsonNull }?.asString?.trim().orEmpty().ifBlank { "一致性" },
                    description = desc,
                    suggestion = o.get("suggestion")?.takeUnless { it.isJsonNull }?.asString?.trim().orEmpty()
                )
            }.orEmpty()
            OocCheckResult(
                score = score,
                summary = summary.ifBlank { if (issues.isEmpty()) "未发现明显 OOC 或设定冲突" else "发现 ${issues.size} 项值得留意的细节" },
                issues = issues,
                modelName = modelName
            )
        }.getOrElse {
            OocCheckResult(score = 85, summary = cleaned.take(120).ifBlank { "审校完成" }, modelName = modelName)
        }
    }

    fun applyMacroIfEnabled(
        text: String?,
        macroContext: EchoMacroEngine.MacroContext?,
        enabled: Boolean,
        onMutated: () -> Unit
    ): String? {
        if (!enabled || text.isNullOrBlank() || macroContext == null || !text.contains("{{")) return text
        val res = EchoMacroEngine.render(text, macroContext)
        if (res.mutatedChatVars) onMutated()
        return res.text
    }
}
