package com.aiassistant.utils

import com.aiassistant.domain.model.Conversation
import com.aiassistant.domain.model.Message
import com.google.gson.JsonParser
import java.time.Instant

/** Parse completely before starting the database transaction. */
object HistoryExchange {
    data class Import(val title: String, val model: String, val messages: List<Message>)

    private fun com.google.gson.JsonObject.optionalString(key: String): String? {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        return runCatching { el.asString }.getOrNull()
    }

    fun parse(json: String, fallbackModel: String, now: Long = System.currentTimeMillis()): Import {
        val parsedRoot = JsonParser.parseString(json)
        check(parsedRoot.isJsonObject) { "导出文件根节点必须是 JSON 对象" }
        val root = parsedRoot.asJsonObject
        val title = root.optionalString("title")?.takeIf { it.isNotBlank() } ?: "导入对话"
        val model = root.optionalString("model")?.takeIf { it.isNotBlank() } ?: fallbackModel
        val messagesEl = root.get("messages")
        require(messagesEl != null && messagesEl.isJsonArray) { "缺少消息列表" }
        val messages = messagesEl.asJsonArray.mapIndexed { index, element ->
            val item = element.asJsonObject
            val role = item.optionalString("role") ?: throw IllegalArgumentException("缺少消息角色")
            require(role in setOf("user", "assistant", "system", "tool")) { "无效消息角色" }
            val timestamp = item.get("timestamp")?.takeUnless { it.isJsonNull }?.let {
                if (it.isJsonPrimitive && it.asJsonPrimitive.isNumber) {
                    runCatching { it.asLong }.getOrNull()
                } else if (it.isJsonPrimitive) {
                    runCatching { Instant.parse(it.asString).toEpochMilli() }.getOrNull()
                } else null
            } ?: (now + index)
            val content = item.optionalString("content") ?: throw IllegalArgumentException("缺少消息内容")
            val safeAttachments = AttachmentStorage.sanitizeImportedAttachmentsJson(item.optionalString("attachments"))
            Message(
                conversationId = 0,
                role = role,
                content = content,
                thinkingContent = item.optionalString("thinkingContent"),
                attachments = safeAttachments,
                createdAt = timestamp
            )
        }
        return Import(title, model, messages)
    }
}
