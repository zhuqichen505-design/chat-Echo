package com.aiassistant.data.repository.helpers

import com.aiassistant.data.remote.HttpAccessDeniedException
import com.aiassistant.data.repository.ApiException
import com.aiassistant.utils.ApiKeyCoolingDownException
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * 将模型列表拉取过程中的网络、TLS、HTTP 状态码与响应解析异常转换为可读诊断信息，
 * 同时清理 HTML 噪声并对可能被服务端回显的密钥进行脱敏。
 */
object ModelFetchErrorFormatter {
    private const val MAX_DETAIL_LENGTH = 120
    private val httpPrefixRegex = Regex("""^获取模型列表失败\s*\(HTTP\s+\d+\)\s*[:：]\s*""")
    private val androidUnknownHostRegex = Regex("""Unable to resolve host "([^"]+)"""")
    private val parenHostRegex = Regex("""\(([A-Za-z0-9.-]+\.[A-Za-z]{2,})\)""")
    private val bareHostRegex = Regex("""^[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    private val htmlTitleRegex = Regex("""(?is)<title[^>]*>(.*?)</title>""")
    private val htmlScriptStyleRegex = Regex("""(?is)<(script|style)[^>]*>.*?</\1>""")
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val whitespaceRegex = Regex("""\s+""")
    private val bearerTokenRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]{6,}""")
    private val skKeyRegex = Regex("""\b(?:sk|AIza|gsk_|xai-|hf_|tvly-|exa-)[A-Za-z0-9_-]{8,}\b""")
    private val kvSecretRegex = Regex("""(?i)["']?(api[_-]?key|token|authorization|secret|x-api-key)["']?\s*[:=]\s*["']?[A-Za-z0-9._~+/=-]{8,}["']?""")

    fun format(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }.take(16).toList()

        chain.filterIsInstance<HttpAccessDeniedException>().firstOrNull()?.let { ex ->
            return sanitizeSnippet(ex.message).ifBlank { "HTTP 访问被当前安全策略拦截" }
        }
        chain.filterIsInstance<ApiKeyCoolingDownException>().firstOrNull()?.let { ex ->
            return sanitizeSnippet(ex.message).ifBlank { "所有启用的 API Key 均处于冷却中，请稍后重试" }
        }
        chain.filterIsInstance<IllegalArgumentException>().firstOrNull()?.let { ex ->
            val msg = sanitizeSnippet(ex.message)
            if (msg.isNotBlank()) return msg
        }
        chain.filterIsInstance<ApiException>().firstOrNull()?.let { ex ->
            return formatApiException(ex)
        }
        chain.filterIsInstance<UnknownHostException>().firstOrNull()?.let { ex ->
            return formatUnknownHost(ex)
        }
        if (chain.any { it is SocketTimeoutException } || NetworkExceptionClassifier.isTimeoutException(error)) {
            return "连接或读取超时：服务器或代理节点未在规定时间内响应，可能是节点不可达或网络受限"
        }
        chain.filterIsInstance<SSLException>().firstOrNull()?.let { ex ->
            return formatSslException(ex, chain)
        }
        (chain.filterIsInstance<ConnectException>().firstOrNull()
            ?: chain.filterIsInstance<NoRouteToHostException>().firstOrNull())?.let { ex ->
            return formatConnectException(ex)
        }
        (chain.filterIsInstance<SocketException>().firstOrNull()
            ?: chain.filterIsInstance<EOFException>().firstOrNull()
            ?: chain.filterIsInstance<ProtocolException>().firstOrNull())?.let { ex ->
            return formatTransportInterrupted(ex)
        }
        if (chain.any { it is JsonParseException || it is MalformedJsonException }) {
            return "响应解析失败：接口返回内容不是有效的 JSON，可能 API 地址有误或被网页/防火墙拦截"
        }
        chain.filterIsInstance<IllegalStateException>().firstOrNull()?.let { ex ->
            val msg = sanitizeSnippet(ex.message)
            if (msg.isNotBlank()) return msg
        }

        val fallback = sanitizeSnippet(error.message)
        return if (fallback.isNotBlank()) fallback else "请求失败（${error.javaClass.simpleName}）"
    }

    private fun formatApiException(ex: ApiException): String {
        val code = ex.statusCode
        val detail = extractApiErrorDetail(ex)
        val isEmbeddedJsonError = code == 400 && !ex.message.orEmpty().contains("HTTP 400")
        return when {
            isEmbeddedJsonError -> if (detail.isNotBlank()) "接口返回错误：$detail" else "接口返回错误"
            code == 401 -> if (detail.isNotBlank()) "鉴权失败（HTTP 401）：$detail" else "鉴权失败（HTTP 401）：API Key 无效或已过期"
            code == 403 -> if (detail.isNotBlank()) "访问被拒绝（HTTP 403）：$detail" else "访问被拒绝（HTTP 403）：Key 权限不足或被站点/防火墙拦截"
            code == 404 -> if (detail.isNotBlank()) "接口不存在（HTTP 404，请检查 API 地址路径）：$detail" else "接口不存在（HTTP 404）：请检查 API 地址路径（如是否包含 /v1）"
            code == 408 -> if (detail.isNotBlank()) "请求超时（HTTP 408）：$detail" else "请求超时（HTTP 408）"
            code == 429 -> if (detail.isNotBlank()) "请求过于频繁或额度不足（HTTP 429）：$detail" else "请求过于频繁或额度不足（HTTP 429）"
            code in 500..599 -> if (detail.isNotBlank()) "服务端异常（HTTP $code）：$detail" else "服务端异常（HTTP $code）"
            code > 0 -> if (detail.isNotBlank()) "接口返回错误（HTTP $code）：$detail" else "接口返回错误（HTTP $code）"
            else -> if (detail.isNotBlank()) "接口返回错误：$detail" else "接口返回错误"
        }
    }

    private fun extractApiErrorDetail(ex: ApiException): String {
        val rawBody = ex.errorBody?.trim().orEmpty()
        if (rawBody.isNotBlank()) {
            extractJsonErrorMessage(rawBody)?.let { jsonMsg ->
                val cleaned = sanitizeSnippet(jsonMsg)
                if (cleaned.isNotBlank()) return cleaned
            }
            if (looksLikeHtml(rawBody)) {
                val title = htmlTitleRegex.find(rawBody)?.groupValues?.getOrNull(1)
                    ?.let { sanitizeSnippet(it) }.orEmpty()
                if (title.isNotBlank()) return title
                val stripped = htmlTagRegex.replace(htmlScriptStyleRegex.replace(rawBody, " "), " ")
                val cleaned = sanitizeSnippet(stripped)
                if (cleaned.isNotBlank()) return cleaned
            } else {
                val cleaned = sanitizeSnippet(rawBody)
                if (cleaned.isNotBlank()) return cleaned
            }
        }
        val strippedMsg = ex.message.orEmpty().replaceFirst(httpPrefixRegex, "")
        return sanitizeSnippet(strippedMsg)
    }

    private fun extractJsonErrorMessage(rawBody: String): String? = runCatching {
        val element = JsonParser.parseString(rawBody)
        if (!element.isJsonObject) return@runCatching null
        val root = element.asJsonObject
        val errorNode = root.get("error")
        when {
            errorNode != null && errorNode.isJsonObject -> {
                val obj = errorNode.asJsonObject
                firstString(obj, "message", "msg", "detail", "type", "code")
            }
            errorNode != null && errorNode.isJsonPrimitive && errorNode.asJsonPrimitive.isString -> {
                errorNode.asString
            }
            else -> firstString(root, "message", "msg", "detail")
        }
    }.getOrNull()

    private fun firstString(obj: com.google.gson.JsonObject, vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key ->
            obj.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                ?.trim()?.takeIf { it.isNotBlank() }
        }

    private fun looksLikeHtml(text: String): Boolean {
        val head = text.take(256).lowercase(Locale.ROOT)
        return head.contains("<!doctype html") || head.contains("<html") || head.contains("<title")
    }

    private fun formatUnknownHost(ex: UnknownHostException): String {
        val msg = ex.message.orEmpty().trim()
        val host = androidUnknownHostRegex.find(msg)?.groupValues?.getOrNull(1)
            ?: parenHostRegex.find(msg)?.groupValues?.getOrNull(1)
            ?: msg.takeIf { bareHostRegex.matches(it) }
        return if (!host.isNullOrBlank()) {
            "域名解析失败（无法解析 $host）：当前网络或 DNS 无有效记录，可尝试切换网络、DNS 或开启代理"
        } else {
            "域名解析失败（DNS 无法解析主机）：当前网络或 DNS 无有效记录，可尝试切换网络、DNS 或开启代理"
        }
    }

    private fun formatSslException(ex: SSLException, chain: List<Throwable>): String {
        val reason = when {
            ex is SSLPeerUnverifiedException -> "服务器证书域名与访问地址不匹配"
            chain.any { it.javaClass.simpleName.contains("CertPath", ignoreCase = true) ||
                it.message.orEmpty().contains("trust anchor", ignoreCase = true) ||
                it.message.orEmpty().contains("certificate", ignoreCase = true) } ->
                "证书不受信任、链不完整或已过期"
            ex is SSLHandshakeException -> "TLS 握手被拒绝或中断"
            else -> "安全连接建立失败"
        }
        return "HTTPS 安全连接失败（$reason）"
    }

    private fun formatConnectException(ex: Throwable): String {
        val msg = ex.message.orEmpty().lowercase(Locale.ROOT)
        return when {
            msg.contains("refused") -> "连接被拒绝：目标地址或端口未开放，或系统代理服务未启动"
            msg.contains("unreachable") -> "网络不可达：请检查网络连接或代理配置"
            else -> "无法建立网络连接：目标服务器或代理节点不可达"
        }
    }

    private fun formatTransportInterrupted(ex: Throwable): String {
        val msg = ex.message.orEmpty().lowercase(Locale.ROOT)
        return when {
            msg.contains("reset") || msg.contains("abort") || msg.contains("broken pipe") ->
                "网络连接被重置或中断：目标站点或中间网络主动断开了连接"
            msg.contains("end of stream") || ex is EOFException ->
                "连接提前关闭：未收到完整响应，请检查网络或代理稳定性"
            else -> "网络传输异常：请检查网络连接或代理配置后重试"
        }
    }

    internal fun sanitizeSnippet(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var cleaned = raw.replace(whitespaceRegex, " ").trim()
        cleaned = bearerTokenRegex.replace(cleaned, "Bearer [已隐藏]")
        cleaned = skKeyRegex.replace(cleaned, "[已隐藏密钥]")
        cleaned = kvSecretRegex.replace(cleaned, "$1=[已隐藏]")
        if (cleaned.length > MAX_DETAIL_LENGTH) {
            cleaned = cleaned.take(MAX_DETAIL_LENGTH).trimEnd() + "…"
        }
        return cleaned
    }
}
