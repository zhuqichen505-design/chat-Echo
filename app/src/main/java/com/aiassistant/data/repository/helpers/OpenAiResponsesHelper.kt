package com.aiassistant.data.repository.helpers

import com.aiassistant.domain.model.ChatMessage
import com.aiassistant.domain.model.CompletionTokensDetails
import com.aiassistant.domain.model.ContentPart
import com.aiassistant.domain.model.PromptTokensDetails
import com.aiassistant.domain.model.Usage
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * OpenAI Responses API (/v1/responses) 请求构建与流式/非流式响应解析助手。
 *
 * 与经典 Chat Completions (/v1/chat/completions) 保持协议分离，复用项目既有的
 * Usage、OpenAiStreamChunkResult 与多模态附件结构，兼容官方端点及第三方 Responses 中转。
 */
object OpenAiResponsesHelper {
    const val API_TYPE_OPENAI_CHAT = "openai"
    const val API_TYPE_OPENAI_RESPONSES = "openai_responses"
    const val API_TYPE_ANTHROPIC = "anthropic"

    fun isResponsesApiType(apiType: String?): Boolean =
        apiType.equals(API_TYPE_OPENAI_RESPONSES, ignoreCase = true)

    fun buildRequestJson(
        model: String,
        messages: List<ChatMessage>,
        instructions: String? = null,
        maxOutputTokens: Int? = null,
        temperature: Float? = null,
        topP: Float? = null,
        stream: Boolean = true,
        reasoningEffort: String? = null,
        includeReasoningSummary: Boolean = false,
        promptCacheKey: String? = null,
        enableNativeWebSearch: Boolean = false,
        extraBodyJson: String? = null,
        gson: Gson = Gson()
    ): String {
        val root = JsonObject()
        root.addProperty("model", model)

        val leadingInstructions = mutableListOf<String>()
        instructions?.trim()?.takeIf { it.isNotEmpty() }?.let(leadingInstructions::add)

        val inputArray = JsonArray()
        var leadingPhase = true
        for (msg in messages) {
            val role = msg.role.lowercase()
            if (leadingPhase && role == "system") {
                extractPlainText(msg.content).trim().takeIf { it.isNotEmpty() }?.let(leadingInstructions::add)
                continue
            }
            leadingPhase = false
            val item = buildInputMessageItem(role, msg.content)
            if (item != null) {
                inputArray.add(item)
            }
        }

        val combinedInstructions = leadingInstructions.joinToString("\n\n").trim()
        if (combinedInstructions.isNotEmpty()) {
            root.addProperty("instructions", combinedInstructions)
        }
        root.add("input", inputArray)

        if (maxOutputTokens != null && maxOutputTokens > 0) {
            root.addProperty("max_output_tokens", maxOutputTokens)
        }
        if (temperature != null) {
            root.addProperty("temperature", temperature)
        }
        if (topP != null) {
            root.addProperty("top_p", topP)
        }
        root.addProperty("stream", stream)
        root.addProperty("store", false)

        if (!reasoningEffort.isNullOrBlank()) {
            val reasoningObj = JsonObject().apply {
                addProperty("effort", reasoningEffort)
                if (includeReasoningSummary && !reasoningEffort.equals("none", ignoreCase = true)) {
                    addProperty("summary", "auto")
                }
            }
            root.add("reasoning", reasoningObj)
        }

        if (!promptCacheKey.isNullOrBlank()) {
            root.addProperty("prompt_cache_key", promptCacheKey)
        }

        if (enableNativeWebSearch) {
            val tools = JsonArray()
            tools.add(JsonObject().apply { addProperty("type", "web_search_preview") })
            root.add("tools", tools)
        }

        val baseJson = gson.toJson(root)
        return AiWorkbenchRuntimeHelper.mergeExtraBodyJson(baseJson, extraBodyJson)
    }

    private fun buildInputMessageItem(role: String, content: Any): JsonObject? {
        val mappedRole = when (role) {
            "assistant" -> "assistant"
            "system", "developer" -> "developer"
            else -> "user"
        }
        val textPartType = if (mappedRole == "assistant") "output_text" else "input_text"
        val contentArray = JsonArray()
        when (content) {
            is String -> {
                if (content.isNotEmpty()) {
                    contentArray.add(JsonObject().apply {
                        addProperty("type", textPartType)
                        addProperty("text", content)
                    })
                }
            }
            is List<*> -> {
                for (part in content) {
                    when (part) {
                        is ContentPart -> {
                            when (part.type) {
                                "text" -> part.text?.takeIf { it.isNotEmpty() }?.let { txt ->
                                    contentArray.add(JsonObject().apply {
                                        addProperty("type", textPartType)
                                        addProperty("text", txt)
                                    })
                                }
                                "image_url" -> part.image_url?.url?.takeIf { it.isNotBlank() }?.let { url ->
                                    contentArray.add(JsonObject().apply {
                                        addProperty("type", "input_image")
                                        addProperty("image_url", url)
                                    })
                                }
                            }
                        }
                        is String -> if (part.isNotEmpty()) {
                            contentArray.add(JsonObject().apply {
                                addProperty("type", textPartType)
                                addProperty("text", part)
                            })
                        }
                    }
                }
            }
            else -> {
                val str = content.toString()
                if (str.isNotEmpty()) {
                    contentArray.add(JsonObject().apply {
                        addProperty("type", textPartType)
                        addProperty("text", str)
                    })
                }
            }
        }
        if (contentArray.size() == 0) return null
        return JsonObject().apply {
            addProperty("type", "message")
            addProperty("role", mappedRole)
            add("content", contentArray)
        }
    }

    private fun extractPlainText(content: Any): String = when (content) {
        is String -> content
        is List<*> -> content.mapNotNull { part ->
            when (part) {
                is ContentPart -> part.text
                is String -> part
                else -> null
            }
        }.joinToString("\n")
        else -> content.toString()
    }

    data class ParsedResponse(
        val content: String = "",
        val thinking: String = "",
        val refusal: String = "",
        val finishReason: String? = null,
        val usage: Usage? = null,
        val errorMessage: String? = null,
        val errorCode: String? = null,
        val errorType: String? = null
    )

    fun parseNonStreamResponse(rawJson: String): ParsedResponse {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return ParsedResponse()
        val root = runCatching { JsonParser.parseString(trimmed) }.getOrNull()?.objectOrNull()
            ?: return ParsedResponse()
        return parseResponseObject(root)
    }

    internal fun parseResponseObject(root: JsonObject): ParsedResponse {
        val errorObj = root.get("error").objectOrNull()
        val errorStr = root.get("error").stringOrNull()
        if (errorObj != null || !errorStr.isNullOrBlank()) {
            val msg = errorObj?.get("message").stringOrNull()?.takeIf { it.isNotBlank() }
                ?: errorStr?.takeIf { it.isNotBlank() }
                ?: "API 返回错误（未提供详细原因）"
            return ParsedResponse(
                errorMessage = msg,
                errorCode = errorObj?.get("code").stringOrNull()?.takeIf { it.isNotBlank() },
                errorType = errorObj?.get("type").stringOrNull()?.takeIf { it.isNotBlank() }
            )
        }

        val status = root.get("status").stringOrNull()?.lowercase()
        val incompleteReason = root.get("incomplete_details").objectOrNull()
            ?.get("reason").stringOrNull()?.lowercase()
        val finishReason = when (status) {
            "completed" -> "stop"
            "incomplete" -> when (incompleteReason) {
                "max_output_tokens" -> "length"
                "content_filter" -> "content_filter"
                else -> incompleteReason ?: "length"
            }
            "failed" -> "error"
            else -> null
        }

        val textParts = mutableListOf<String>()
        val thinkingParts = mutableListOf<String>()
        val refusalParts = mutableListOf<String>()

        val outputArray = root.get("output")?.takeIf { it.isJsonArray }?.asJsonArray
        if (outputArray != null) {
            for (elem in outputArray) {
                val item = elem.objectOrNull() ?: continue
                val itemType = item.get("type").stringOrNull()?.lowercase()
                when (itemType) {
                    "message" -> {
                        val contentArray = item.get("content")?.takeIf { it.isJsonArray }?.asJsonArray
                        contentArray?.forEach { cElem ->
                            val cObj = cElem.objectOrNull() ?: return@forEach
                            when (cObj.get("type").stringOrNull()?.lowercase()) {
                                "output_text", "text" -> cObj.get("text").stringOrNull()
                                    ?.takeIf { it.isNotEmpty() }?.let(textParts::add)
                                "refusal" -> cObj.get("refusal").stringOrNull()
                                    ?.takeIf { it.isNotEmpty() }?.let(refusalParts::add)
                                "reasoning_text", "thinking" -> cObj.get("text").stringOrNull()
                                    ?.takeIf { it.isNotEmpty() }?.let(thinkingParts::add)
                            }
                        }
                    }
                    "reasoning" -> {
                        val summaryArr = item.get("summary")?.takeIf { it.isJsonArray }?.asJsonArray
                        summaryArr?.forEach { sElem ->
                            val sObj = sElem.objectOrNull()
                            val sText = sObj?.get("text").stringOrNull() ?: sElem.stringOrNull()
                            sText?.takeIf { it.isNotEmpty() }?.let(thinkingParts::add)
                        }
                        val contentArr = item.get("content")?.takeIf { it.isJsonArray }?.asJsonArray
                        contentArr?.forEach { cElem ->
                            val cObj = cElem.objectOrNull()
                            val cText = cObj?.get("text").stringOrNull() ?: cElem.stringOrNull()
                            cText?.takeIf { it.isNotEmpty() }?.let(thinkingParts::add)
                        }
                    }
                    "output_text", "text" -> {
                        item.get("text").stringOrNull()?.takeIf { it.isNotEmpty() }?.let(textParts::add)
                    }
                }
            }
        }

        val combinedContent = if (textParts.isNotEmpty()) {
            textParts.joinToString("")
        } else {
            root.get("output_text").stringOrNull().orEmpty()
        }

        return ParsedResponse(
            content = combinedContent,
            thinking = thinkingParts.joinToString("\n"),
            refusal = refusalParts.joinToString("\n"),
            finishReason = finishReason,
            usage = parseUsage(root.get("usage").objectOrNull())
        )
    }

    internal fun parseUsage(usageObj: JsonObject?): Usage? {
        if (usageObj == null) return null
        val inputTokens = usageObj.get("input_tokens").intOrNull()
            ?: usageObj.get("prompt_tokens").intOrNull()
        val outputTokens = usageObj.get("output_tokens").intOrNull()
            ?: usageObj.get("completion_tokens").intOrNull()
        val totalTokens = usageObj.get("total_tokens").intOrNull()
            ?: if (inputTokens != null && outputTokens != null) inputTokens + outputTokens else null
        val cachedTokens = usageObj.get("input_tokens_details").objectOrNull()
            ?.get("cached_tokens").intOrNull()
            ?: usageObj.get("prompt_tokens_details").objectOrNull()?.get("cached_tokens").intOrNull()
            ?: usageObj.get("cached_tokens").intOrNull()
        val reasoningTokens = usageObj.get("output_tokens_details").objectOrNull()
            ?.get("reasoning_tokens").intOrNull()
            ?: usageObj.get("completion_tokens_details").objectOrNull()?.get("reasoning_tokens").intOrNull()
        if (inputTokens == null && outputTokens == null && totalTokens == null && cachedTokens == null && reasoningTokens == null) {
            return null
        }
        return Usage(
            prompt_tokens = inputTokens,
            completion_tokens = outputTokens,
            total_tokens = totalTokens,
            prompt_tokens_details = cachedTokens?.let { PromptTokensDetails(cached_tokens = it) },
            completion_tokens_details = reasoningTokens?.let { CompletionTokensDetails(reasoning_tokens = it) },
            cached_tokens = cachedTokens
        )
    }

    private fun JsonElement?.objectOrNull(): JsonObject? =
        this?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonElement?.stringOrNull(): String? =
        this?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun JsonElement?.intOrNull(): Int? =
        this?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { runCatching { it.asInt }.getOrNull() }
}

/**
 * 有状态的 OpenAI Responses SSE 流式行解析器：
 * 跟踪 `event:` 与已流式输出的文本/思考状态，避免在 `.done` / `response.completed` 事件中重复追加。
 */
class OpenAiResponsesStreamParser {
    private var pendingEvent: String? = null
    private var hasStreamedContent: Boolean = false
    private var hasStreamedThinking: Boolean = false
    private var hasStreamedRefusal: Boolean = false

    fun parseLine(rawLine: String): OpenAiStreamChunkResult? {
        var line = rawLine
        if (line.startsWith("\uFEFF")) {
            line = line.removePrefix("\uFEFF")
        }
        line = line.trim()
        if (line.isEmpty() || line.startsWith(":")) return null

        if (line.startsWith("event:", ignoreCase = true)) {
            pendingEvent = line.substring(6).trim().lowercase()
            return null
        }
        if (line.startsWith("id:", ignoreCase = true) || line.startsWith("retry:", ignoreCase = true)) {
            return null
        }

        val data = when {
            line.startsWith("data:", ignoreCase = true) -> line.substring(5).trim()
            line.startsWith("{") && line.endsWith("}") -> line
            else -> return null
        }
        if (data.isBlank()) return null
        if (data == "[DONE]") {
            pendingEvent = null
            return OpenAiStreamChunkResult(isDone = true)
        }

        val root = runCatching { JsonParser.parseString(data) }.getOrNull()
            ?.takeIf { it.isJsonObject }?.asJsonObject
            ?: return null

        val eventType = root.get("type")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString?.lowercase()
            ?: pendingEvent
        pendingEvent = null

        // 错误对象兼容（顶层 error 或 response.failed）
        if (eventType == "error" || eventType == "response.failed" || root.has("error") && !root.get("error").isJsonNull) {
            val responseObj = root.get("response")?.takeIf { it.isJsonObject }?.asJsonObject
            val errObj = root.get("error")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: responseObj?.get("error")?.takeIf { it.isJsonObject }?.asJsonObject
            val errStr = root.get("error")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                ?: root.get("message")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val errMsg = errObj?.get("message")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                ?: errStr
                ?: "API 返回错误（未提供详细原因）"
            val errCode = errObj?.get("code")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                ?: root.get("code")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val errType = errObj?.get("type")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            return OpenAiStreamChunkResult(
                inlineErrorMessage = errMsg,
                inlineErrorCode = errCode?.takeIf { it.isNotBlank() },
                inlineErrorType = errType?.takeIf { it.isNotBlank() }
            )
        }

        return when (eventType) {
            "response.output_text.delta" -> {
                val delta = root.stringField("delta")
                if (!delta.isNullOrEmpty()) {
                    hasStreamedContent = true
                    OpenAiStreamChunkResult(contentDelta = delta)
                } else null
            }
            "response.output_text.done" -> {
                val text = root.stringField("text")
                if (!hasStreamedContent && !text.isNullOrEmpty()) {
                    hasStreamedContent = true
                    OpenAiStreamChunkResult(contentDelta = text)
                } else null
            }
            "response.reasoning_summary_text.delta",
            "response.reasoning_text.delta",
            "response.reasoning.delta",
            "response.thinking.delta" -> {
                val delta = root.stringField("delta")
                if (!delta.isNullOrEmpty()) {
                    hasStreamedThinking = true
                    OpenAiStreamChunkResult(thinkingDelta = delta)
                } else null
            }
            "response.reasoning_summary_text.done",
            "response.reasoning_text.done" -> {
                val text = root.stringField("text")
                if (!hasStreamedThinking && !text.isNullOrEmpty()) {
                    hasStreamedThinking = true
                    OpenAiStreamChunkResult(thinkingDelta = text)
                } else null
            }
            "response.refusal.delta" -> {
                val delta = root.stringField("delta")
                if (!delta.isNullOrEmpty()) {
                    hasStreamedRefusal = true
                    OpenAiStreamChunkResult(refusalDelta = delta)
                } else null
            }
            "response.refusal.done" -> {
                val refusal = root.stringField("refusal")
                if (!hasStreamedRefusal && !refusal.isNullOrEmpty()) {
                    hasStreamedRefusal = true
                    OpenAiStreamChunkResult(refusalDelta = refusal)
                } else null
            }
            "response.completed", "response.incomplete" -> {
                val respObj = root.get("response")?.takeIf { it.isJsonObject }?.asJsonObject ?: root
                val parsed = OpenAiResponsesHelper.parseResponseObject(respObj)
                if (!parsed.errorMessage.isNullOrBlank()) {
                    return OpenAiStreamChunkResult(
                        inlineErrorMessage = parsed.errorMessage,
                        inlineErrorCode = parsed.errorCode,
                        inlineErrorType = parsed.errorType
                    )
                }
                val fallbackContent = if (!hasStreamedContent && parsed.content.isNotEmpty()) {
                    hasStreamedContent = true
                    parsed.content
                } else null
                val fallbackThinking = if (!hasStreamedThinking && parsed.thinking.isNotEmpty()) {
                    hasStreamedThinking = true
                    parsed.thinking
                } else null
                val fallbackRefusal = if (!hasStreamedRefusal && parsed.refusal.isNotEmpty()) {
                    hasStreamedRefusal = true
                    parsed.refusal
                } else null
                OpenAiStreamChunkResult(
                    contentDelta = fallbackContent,
                    thinkingDelta = fallbackThinking,
                    refusalDelta = fallbackRefusal,
                    finishReason = parsed.finishReason ?: if (eventType == "response.incomplete") "length" else "stop",
                    usage = parsed.usage,
                    isDone = true
                )
            }
            else -> {
                // 兼容某些网关即使在 stream=true 下也直接返回完整 Response 对象
                if (root.stringField("object") == "response" || (eventType == null && root.has("output"))) {
                    val parsed = OpenAiResponsesHelper.parseResponseObject(root)
                    if (!parsed.errorMessage.isNullOrBlank()) {
                        return OpenAiStreamChunkResult(
                            inlineErrorMessage = parsed.errorMessage,
                            inlineErrorCode = parsed.errorCode,
                            inlineErrorType = parsed.errorType
                        )
                    }
                    if (parsed.content.isNotEmpty()) hasStreamedContent = true
                    if (parsed.thinking.isNotEmpty()) hasStreamedThinking = true
                    if (parsed.refusal.isNotEmpty()) hasStreamedRefusal = true
                    OpenAiStreamChunkResult(
                        contentDelta = parsed.content.takeIf { it.isNotEmpty() },
                        thinkingDelta = parsed.thinking.takeIf { it.isNotEmpty() },
                        refusalDelta = parsed.refusal.takeIf { it.isNotEmpty() },
                        finishReason = parsed.finishReason ?: "stop",
                        usage = parsed.usage,
                        isDone = true
                    )
                } else {
                    null
                }
            }
        }
    }

    private fun JsonObject.stringField(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
}
