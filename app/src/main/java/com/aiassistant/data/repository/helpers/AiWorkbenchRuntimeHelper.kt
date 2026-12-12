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
    private val protectedWireKeys = setOf("model", "messages", "stream", "system", "input", "instructions", "store")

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

    /** 构造独立不入主聊天流的原地 Diff 精修请求（普通对话与创作对话通用，严格承接当前对话系统提示词与用户修改指令）。 */
    fun buildInPlaceRefinePrompt(
        fullMessage: String,
        targetSlice: String,
        isWholeMessage: Boolean,
        selectedPresets: List<InPlaceRefinePreset>,
        customInstruction: String,
        previousCandidate: String? = null,
        followUpTweak: String? = null,
        styleSummary: String? = null,
        isRoleplay: Boolean = false,
        conversationContext: String? = null,
        targetStartOffset: Int? = null,
        forceDistinctRetry: Boolean = false,
        conversationSystemPrompt: String? = null,
        extraGuidanceBlock: String? = null
    ): Pair<String, String> {
        val isFollowUpIteration = !previousCandidate.isNullOrBlank() && !followUpTweak.isNullOrBlank()
        val system = buildString {
            if (!conversationSystemPrompt.isNullOrBlank()) {
                append("【当前对话生效的系统提示词与核心设定（必须始终严格遵守，不得违背）】\n")
                append("<conversation_system_prompt>\n")
                append(conversationSystemPrompt.trim())
                append("\n</conversation_system_prompt>\n\n")
            }
            if (!extraGuidanceBlock.isNullOrBlank()) {
                append("【本轮附加创作/风格指令（须一并遵守）】\n")
                append(extraGuidanceBlock.trim())
                append("\n\n")
            }
            if (!styleSummary.isNullOrBlank() && conversationSystemPrompt?.contains(styleSummary.trim()) != true) {
                append(styleSummary.trim())
                append("\n\n")
            }
            append(
                if (isRoleplay) {
                    "【任务模式：原地精修编辑（创作/角色扮演）】\n你现在处于“原地精修”模式，需要直接修订指定片段的最终正文，而不是另起一轮对话或回复用户的修改意见。"
                } else {
                    "【任务模式：原地精修编辑】\n你现在处于“原地精修”模式，需要直接修订指定片段的最终正文，而不是另起一轮对话或回复用户的修改意见。"
                }
            )
            append("\n必须严格遵守以下执行顺序与约束：")
            append("\n1. 严格遵循上方系统提示词与对话设定：修订后的文本必须 100% 符合人称视角、角色口吻/性格/约束、世界观规则、语言风格、格式规范以及所有禁止项，绝不借“润色”之名退回成千篇一律的通用 AI 腔或破坏既定设定。")
            append("\n2. 最高优先级执行用户自定义修改提示：逐条、准确、完整地落实 <user_edit_instruction>（以及补充微调 <follow_up_tweak>）中的每一项具体要求；若快捷方向 <quick_presets> 与用户自定义修改提示存在任何偏差或冲突，一律以用户自定义修改提示为准。")
            append("\n3. 精准局部手术原则：只按修改指令与系统提示词要求改动应当修改的部分；对用户未要求改变的事实、剧情事件、专有名词、格式结构与其余语意保持忠实衔接，不要擅自大幅重写无关内容。")
            if (!isWholeMessage) {
                append("\n4. 片段边界严控：你只输出用于替换 <target> 本身的修订文本，严禁重复或夹带 <before_context> 或 <after_context> 中的任何文字，同时保证修订结果与前后文语义、语气、人称无缝衔接。")
            } else {
                append("\n4. 上下文衔接：结合 <conversation_context> 中的前序对话与设定，确保整条回复自然承接上一轮用户输入，不脱离语境。")
            }
            append("\n5. 纯净输出协议：只直接输出修订后的最终替换正文；严禁输出“好的”“修改如下”“以下是修订版本”等解释/寒暄，严禁输出思考过程、Markdown 代码围栏或 <target>/<revised> 等包裹标签，严禁原样照抄未作改动的文本。")
        }
        val user = buildString {
            if (isFollowUpIteration) {
                append("【本次补充微调要求（最高执行优先级，直接基于 <current_draft> 落实）】\n")
                append("<follow_up_tweak>\n${followUpTweak!!.trim()}\n</follow_up_tweak>\n\n")
            }
            if (customInstruction.isNotBlank()) {
                append(
                    if (isFollowUpIteration) "【原始用户自定义修改提示（须继续保持遵守）】\n"
                    else "【用户自定义修改提示（最高执行优先级，请逐条精准落实）】\n"
                )
                append("<user_edit_instruction>\n${customInstruction.trim()}\n</user_edit_instruction>\n\n")
            }
            if (selectedPresets.isNotEmpty()) {
                append(
                    if (customInstruction.isNotBlank()) "【辅助快捷方向（在不与上方自定义修改提示冲突的前提下配合执行）】\n"
                    else "【修改方向（请切实落实到正文修订中）】\n"
                )
                append("<quick_presets>\n")
                selectedPresets.forEach { preset ->
                    append("- ${preset.displayName}：${preset.guidance}\n")
                }
                append("</quick_presets>\n\n")
            }
            if (!isFollowUpIteration && selectedPresets.isEmpty() && customInstruction.isBlank()) {
                append("<user_edit_instruction>\n请在严格遵守系统提示词的前提下润色并优化措辞，使其更贴合语境且不照抄原句。\n</user_edit_instruction>\n\n")
            }
            if (forceDistinctRetry) {
                append("【重要纠偏】：上一轮返回结果与待修订文本完全一致，未能落实修改。请对照系统提示词与上方修改要求，务必做出明确、可感知的实际修订，严禁原样照抄。\n\n")
            }
            if (!conversationContext.isNullOrBlank()) {
                append("<conversation_context>\n${conversationContext.trim()}\n</conversation_context>\n\n")
            }
            if (!isWholeMessage) {
                val startIdx = targetStartOffset
                    ?.takeIf { it in 0..fullMessage.length && fullMessage.startsWith(targetSlice, it) }
                    ?: fullMessage.indexOf(targetSlice)
                if (startIdx > 0) {
                    val before = fullMessage.substring(0, startIdx).takeLast(600).trim()
                    if (before.isNotBlank()) append("<before_context>\n$before\n</before_context>\n\n")
                }
                if (isFollowUpIteration) {
                    append("<original_text>\n${targetSlice.trim()}\n</original_text>\n\n")
                    append("<current_draft>\n${previousCandidate!!.trim()}\n</current_draft>\n\n")
                } else {
                    append("<target>\n${targetSlice.trim()}\n</target>\n\n")
                }
                if (startIdx >= 0 && startIdx + targetSlice.length < fullMessage.length) {
                    val after = fullMessage.substring(startIdx + targetSlice.length).take(400).trim()
                    if (after.isNotBlank()) append("<after_context>\n$after\n</after_context>\n\n")
                }
            } else {
                if (isFollowUpIteration) {
                    append("<original_text>\n${targetSlice.trim()}\n</original_text>\n\n")
                    append("<current_draft>\n${previousCandidate!!.trim()}\n</current_draft>\n\n")
                } else {
                    append("<target>\n${targetSlice.trim()}\n</target>\n\n")
                }
            }
            append(
                if (isFollowUpIteration) {
                    "请基于 <current_draft> 落实 <follow_up_tweak>（并继续遵守系统提示词与原始修改要求），直接输出最终替换正文（不要输出解释、思考过程或任何标签）："
                } else {
                    "请严格遵循系统提示词并精准落实上方修改要求，直接输出替换 <target> 的最终正文（不要输出解释、思考过程或任何标签，不要照抄原文）："
                }
            )
        }
        return system to user
    }

    /** 清洗原地精修模型输出：剥离思考标签、Markdown 代码围栏与误带出的 <target>/<revised> 包裹标签。 */
    fun sanitizeInPlaceRefineOutput(raw: String): String {
        var cleaned = com.aiassistant.utils.TimelineMemoryHelper.stripThinkingTags(raw).trim()
        val fencedMatch = Regex("""^```[a-zA-Z0-9_-]*\s*\r?\n?([\s\S]*?)\r?\n?```$""").find(cleaned)
        if (fencedMatch != null) {
            cleaned = fencedMatch.groupValues[1].trim()
        } else {
            cleaned = cleaned
                .replace(Regex("""^```[a-zA-Z0-9_-]*\s*\r?\n?"""), "")
                .replace(Regex("""\r?\n?```\s*$"""), "")
                .trim()
        }
        val tagMatch = Regex("""^<(target|revised|current_draft)>\s*([\s\S]*?)\s*</\1>$""", RegexOption.IGNORE_CASE).find(cleaned)
        if (tagMatch != null) {
            cleaned = tagMatch.groupValues[2].trim()
        }
        return cleaned.trim()
    }

    /** 检查精修生成文本是否相对原切片产生实质文本变动。 */
    fun hasSubstantiveTextChange(original: String, candidate: String): Boolean {
        val normOriginal = original.replace("\r\n", "\n").trim()
        val normCandidate = candidate.replace("\r\n", "\n").trim()
        return normCandidate.isNotBlank() && normCandidate != normOriginal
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
        val stripped = com.aiassistant.utils.TimelineMemoryHelper.stripThinkingTags(raw)
        val cleaned = stripped.trim()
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
        allowEnvVars: Boolean = false,
        onMutated: () -> Unit
    ): String? {
        if (!enabled || text.isNullOrBlank() || macroContext == null || !text.contains("{{")) return text
        val scopedContext = if (macroContext.allowEnvVars == allowEnvVars) {
            macroContext
        } else {
            macroContext.copy(allowEnvVars = allowEnvVars)
        }
        val res = EchoMacroEngine.render(text, scopedContext)
        if (res.mutatedChatVars) onMutated()
        return res.text
    }
}
