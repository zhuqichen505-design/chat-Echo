package com.aiassistant.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest

/**
 * 出站 API 请求的客户端标识模式：
 * - [ECHO]：默认发送 Echo-Assistant 标识与标准 `echo-conv-<id>` 会话缓存键；
 * - [MINIMAL_STEALTH]：隐藏软件名与版本号，使用通用移动浏览器 UA、不附带额外应用识别头，并将缓存键匿名化为稳定 UUID；
 * - [CHATBOX]：伪装为 Chatbox 客户端（Chatbox UA + HTTP-Referer / X-Title 标识头 + 匿名稳定 UUID 缓存键）。
 */
enum class ClientIdentityMode(
    val id: String,
    val label: String,
    val description: String,
    val previewSummary: String
) {
    ECHO(
        id = "echo",
        label = "Echo",
        description = "发送 Echo 默认客户端标识（Echo-Assistant）与标准会话缓存键",
        previewSummary = "User-Agent: Echo-Assistant/<版本> · 会话缓存键: echo-conv-<编号>"
    ),
    MINIMAL_STEALTH(
        id = "minimal_stealth",
        label = "极简隐身",
        description = "隐藏软件名与版本号：使用通用移动浏览器 UA，不附带额外应用识别头，并将缓存会话键匿名化",
        previewSummary = "User-Agent: 通用 Chrome Mobile · 无额外识别头 · 会话缓存键: 匿名 UUID"
    ),
    CHATBOX(
        id = "chatbox",
        label = "Chatbox",
        description = "伪装为 Chatbox 客户端：发送 Chatbox 标识 UA、HTTP-Referer 与 X-Title，并将缓存会话键匿名化",
        previewSummary = "User-Agent: Chrome Mobile Chatbox/1.10.4 · HTTP-Referer / X-Title: Chatbox · 匿名 UUID"
    );

    companion object {
        fun fromId(raw: String?): ClientIdentityMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ECHO
    }
}

/**
 * 集中式客户端请求标识策略，与 [HttpAccessPolicy] 同构：
 * 统一接管全部 OkHttp 通道（主对话流式、模型列表、摘要、分析与向量调用）的请求标识与前缀缓存会话键形态。
 */
object ClientIdentityPolicy {
    const val MINIMAL_STEALTH_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    const val CHATBOX_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36 Chatbox/1.10.4"
    const val CHATBOX_REFERER = "https://chatboxai.app"
    const val CHATBOX_TITLE = "Chatbox"

    private const val DEFAULT_FALLBACK_SALT = "client-session-routing-v1"

    @Volatile
    private var modeProvider: () -> ClientIdentityMode = { ClientIdentityMode.ECHO }

    @Volatile
    private var saltProvider: () -> String = { DEFAULT_FALLBACK_SALT }

    fun initialize(
        modeProvider: () -> ClientIdentityMode,
        saltProvider: () -> String = { DEFAULT_FALLBACK_SALT }
    ) {
        this.modeProvider = modeProvider
        this.saltProvider = saltProvider
    }

    fun resetToDefault() {
        modeProvider = { ClientIdentityMode.ECHO }
        saltProvider = { DEFAULT_FALLBACK_SALT }
    }

    fun currentMode(): ClientIdentityMode = modeProvider()

    fun userAgentFor(mode: ClientIdentityMode = currentMode()): String = when (mode) {
        ClientIdentityMode.ECHO -> RetrofitClient.DEFAULT_USER_AGENT
        ClientIdentityMode.MINIMAL_STEALTH -> MINIMAL_STEALTH_USER_AGENT
        ClientIdentityMode.CHATBOX -> CHATBOX_USER_AGENT
    }

    fun extraHeadersFor(mode: ClientIdentityMode = currentMode()): Map<String, String> = when (mode) {
        ClientIdentityMode.ECHO,
        ClientIdentityMode.MINIMAL_STEALTH -> emptyMap()
        ClientIdentityMode.CHATBOX -> linkedMapOf(
            "HTTP-Referer" to CHATBOX_REFERER,
            "X-Title" to CHATBOX_TITLE
        )
    }

    /**
     * 计算提示词前缀缓存使用的会话粘性路由键。
     * - [ClientIdentityMode.ECHO] 保留既有 `echo-conv-<id>` 格式；
     * - [ClientIdentityMode.MINIMAL_STEALTH] 与 [ClientIdentityMode.CHATBOX] 输出基于本机盐值与会话 ID
     *   派生的确定性匿名 UUID（RFC 4122 v4 形态），同会话跨轮恒定、跨会话不可推算序号且绝不含软件名。
     */
    fun sessionRoutingKey(
        conversationId: Long,
        mode: ClientIdentityMode = currentMode(),
        salt: String = saltProvider()
    ): String {
        if (mode == ClientIdentityMode.ECHO) {
            return "echo-conv-$conversationId"
        }
        val effectiveSalt = salt.ifBlank { DEFAULT_FALLBACK_SALT }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$effectiveSalt:$conversationId".toByteArray(Charsets.UTF_8))
        val bytes = digest.copyOf(16)
        // RFC 4122 v4 形态位设置，避免呈现任何客户端前缀或序号特征
        bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x40).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
        return buildString(36) {
            for (i in 0 until 16) {
                if (i == 4 || i == 6 || i == 8 || i == 10) append('-')
                val b = bytes[i].toInt() and 0xff
                append(HEX_CHARS[b ushr 4])
                append(HEX_CHARS[b and 0x0f])
            }
        }
    }

    fun applyTo(request: Request, mode: ClientIdentityMode = currentMode()): Request {
        val builder = request.newBuilder()
        var mutated = false
        if (request.header("User-Agent") == null) {
            builder.header("User-Agent", userAgentFor(mode))
            mutated = true
        }
        extraHeadersFor(mode).forEach { (name, value) ->
            if (request.header(name) == null) {
                builder.header(name, value)
                mutated = true
            }
        }
        return if (mutated) builder.build() else request
    }

    private val identityInterceptor = Interceptor { chain ->
        chain.proceed(applyTo(chain.request()))
    }

    fun attach(builder: OkHttpClient.Builder): OkHttpClient.Builder =
        builder.addInterceptor(identityInterceptor)

    private val HEX_CHARS = "0123456789abcdef".toCharArray()
}
