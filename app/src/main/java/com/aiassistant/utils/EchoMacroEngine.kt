package com.aiassistant.utils

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Locale

/**
 * Echo 统一宏变量引擎（P1-4）：
 * - 激活既有 EnvironmentVariable 环境变量并扩展角色扮演/会话状态宏；
 * - 支持 {{char}}、{{user}}、{{scenario}}、{{story_time}}、{{lastUserMessage}}；
 * - 支持轻量状态变量：{{getvar::k}}、{{setvar::k::v}}、{{incvar::k}}、{{decvar::k}}、{{addvar::k::v}}、{{env::k}}、{{k}}；
 * - 安全兜底：语法异常或未知宏保留原文不崩溃；刻意不自动展开逐秒变化的 {{time}} 以保护前缀缓存。
 */
object EchoMacroEngine {

    private val gson = Gson()
    private val macroTokenRegex = Regex("""\{\{\s*([^{}]+?)\s*\}\}""")

    const val MAX_CHAT_VAR_ENTRIES = 64
    const val MAX_CHAT_VAR_KEY_LENGTH = 64
    const val MAX_CHAT_VAR_VALUE_LENGTH = 512
    const val MAX_CHAT_VARS_JSON_BYTES = 16_384

    data class MacroContext(
        val charName: String = "",
        val userName: String = "我",
        val scenarioName: String = "",
        val storyTime: String = "",
        val lastUserMessage: String = "",
        val envVars: Map<String, String> = emptyMap(),
        val chatVars: MutableMap<String, String> = linkedMapOf(),
        val allowMutations: Boolean = true,
        val allowEnvVars: Boolean = true
    )

    data class RenderResult(
        val text: String,
        val mutatedChatVars: Boolean,
        val chatVarsSnapshot: Map<String, String>
    )

    fun parseChatVars(json: String?): MutableMap<String, String> {
        if (json.isNullOrBlank()) return linkedMapOf()
        return runCatching {
            val type = TypeToken.getParameterized(LinkedHashMap::class.java, String::class.java, String::class.java).type
            val raw = gson.fromJson<LinkedHashMap<String, String>>(json, type) ?: linkedMapOf()
            sanitizeChatVars(raw)
        }.getOrDefault(linkedMapOf())
    }

    fun encodeChatVars(vars: Map<String, String>): String? {
        val sanitized = sanitizeChatVars(vars)
        if (sanitized.isEmpty()) return null
        while (sanitized.isNotEmpty()) {
            val encoded = gson.toJson(sanitized)
            if (encoded.toByteArray(Charsets.UTF_8).size <= MAX_CHAT_VARS_JSON_BYTES) {
                return encoded
            }
            val oldestKey = sanitized.keys.firstOrNull() ?: break
            sanitized.remove(oldestKey)
        }
        return null
    }

    private fun sanitizeChatVars(vars: Map<String, String>): MutableMap<String, String> {
        val result = linkedMapOf<String, String>()
        for ((rawKey, rawVal) in vars) {
            val key = rawKey.trim()
            if (key.isEmpty() || key.length > MAX_CHAT_VAR_KEY_LENGTH) continue
            if (result.size >= MAX_CHAT_VAR_ENTRIES && !result.containsKey(key)) break
            result[key] = rawVal.take(MAX_CHAT_VAR_VALUE_LENGTH)
        }
        return result
    }

    private fun putBoundedChatVar(vars: MutableMap<String, String>, key: String, rawValue: String): Boolean {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty() || cleanKey.length > MAX_CHAT_VAR_KEY_LENGTH) return false
        if (!vars.containsKey(cleanKey) && vars.size >= MAX_CHAT_VAR_ENTRIES) return false
        val boundedValue = rawValue.take(MAX_CHAT_VAR_VALUE_LENGTH)
        if (vars[cleanKey] == boundedValue) return false
        vars[cleanKey] = boundedValue
        return true
    }

    fun render(input: String, context: MacroContext): RenderResult {
        if (input.isBlank() || !input.contains("{{")) {
            return RenderResult(input, false, context.chatVars.toMap())
        }
        var mutated = false
        val output = runCatching {
            macroTokenRegex.replace(input) { match ->
                val expr = match.groupValues[1].trim()
                val resolved = evaluateExpression(expr, context) { mutated = true }
                resolved ?: match.value
            }
        }.getOrDefault(input)
        return RenderResult(output, mutated, context.chatVars.toMap())
    }

    private fun evaluateExpression(
        expr: String,
        ctx: MacroContext,
        onMutate: () -> Unit
    ): String? {
        val parts = expr.split("::")
        val head = parts[0].trim().lowercase(Locale.ROOT)
        return when (head) {
            "char" -> ctx.charName.takeIf { it.isNotBlank() }
            "user" -> ctx.userName.takeIf { it.isNotBlank() }
            "scenario" -> ctx.scenarioName.takeIf { it.isNotBlank() }
            "story_time", "storytime" -> ctx.storyTime.takeIf { it.isNotBlank() }
            "lastusermessage", "last_user_message" -> ctx.lastUserMessage
            "getvar" -> {
                val key = parts.getOrNull(1)?.trim().orEmpty()
                if (key.isEmpty()) null else ctx.chatVars[key].orEmpty()
            }
            "setvar" -> {
                val key = parts.getOrNull(1)?.trim().orEmpty()
                val value = parts.drop(2).joinToString("::").trim()
                if (key.isEmpty()) null else {
                    if (ctx.allowMutations && putBoundedChatVar(ctx.chatVars, key, value)) {
                        onMutate()
                    }
                    ""
                }
            }
            "addvar" -> {
                val key = parts.getOrNull(1)?.trim().orEmpty()
                val deltaRaw = parts.getOrNull(2)?.trim().orEmpty()
                if (key.isEmpty()) null else {
                    if (ctx.allowMutations) {
                        val cur = ctx.chatVars[key]
                        val curNum = cur?.toDoubleOrNull()
                        val deltaNum = deltaRaw.toDoubleOrNull()
                        val nextVal = if (deltaNum != null && (cur == null || curNum != null)) {
                            formatNumber((curNum ?: 0.0) + deltaNum)
                        } else {
                            (cur.orEmpty()) + deltaRaw
                        }
                        if (putBoundedChatVar(ctx.chatVars, key, nextVal)) {
                            onMutate()
                        }
                    }
                    ""
                }
            }
            "incvar" -> {
                val key = parts.getOrNull(1)?.trim().orEmpty()
                if (key.isEmpty()) null else {
                    if (ctx.allowMutations) {
                        val nextVal = formatNumber((ctx.chatVars[key]?.toDoubleOrNull() ?: 0.0) + 1.0)
                        if (putBoundedChatVar(ctx.chatVars, key, nextVal)) {
                            onMutate()
                        }
                    }
                    ctx.chatVars[key].orEmpty()
                }
            }
            "decvar" -> {
                val key = parts.getOrNull(1)?.trim().orEmpty()
                if (key.isEmpty()) null else {
                    if (ctx.allowMutations) {
                        val nextVal = formatNumber((ctx.chatVars[key]?.toDoubleOrNull() ?: 0.0) - 1.0)
                        if (putBoundedChatVar(ctx.chatVars, key, nextVal)) {
                            onMutate()
                        }
                    }
                    ctx.chatVars[key].orEmpty()
                }
            }
            "env" -> {
                if (!ctx.allowEnvVars) return null
                val key = parts.getOrNull(1)?.trim().orEmpty()
                ctx.envVars[key] ?: ctx.envVars.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
            }
            else -> {
                // 兼容既有 EnvironmentVariable 的 {{varName}} 直接写法（仅在 allowEnvVars=true 时展开环境变量）
                if (parts.size == 1) {
                    val rawKey = parts[0].trim()
                    ctx.chatVars[rawKey]
                        ?: if (ctx.allowEnvVars) {
                            ctx.envVars[rawKey]
                                ?: ctx.envVars.entries.firstOrNull { it.key.equals(rawKey, ignoreCase = true) }?.value
                        } else null
                } else null
            }
        }
    }

    private fun formatNumber(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}
