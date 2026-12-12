package com.aiassistant.utils

import android.content.Context
import androidx.core.content.edit

/** 用户可选的应用视觉预设。值写入 SharedPreferences，未知值（含已归档主题）始终回退到 existing。 */
object EchoAppearancePreset {
    const val EXISTING = "existing"
    const val CLEAR_SKY = "clear_sky"
    const val NIGHT_VOYAGE = "night_voyage"
    const val INDEX = "index"
    const val MONO = "mono"
    const val DECKLE = "deckle"
    const val COTTON = "cotton"
    const val BAUHAUS = "bauhaus"
    const val CELADON = "celadon"
    const val BLUEPRINT = "blueprint"
    const val LACQUER = "lacquer"
    const val EDITION = "edition"

    val values = listOf(
        EXISTING, CLEAR_SKY, NIGHT_VOYAGE, INDEX, MONO, DECKLE, COTTON, BAUHAUS,
        CELADON, BLUEPRINT, LACQUER, EDITION
    )

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: EXISTING
}

/** 首页布局仅改变导航与会话列表的排布，独立于配色、阅读和动画选择。 */
object EchoHomeLayoutStyle {
    const val FOCUS = "focus"
    const val WORKBENCH = "workbench"

    val values = listOf(FOCUS, WORKBENCH)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: FOCUS
}

/** 创作阅读页的独立正文排版预设；可通过独立开关应用于普通聊天。 */
object EchoStoryReadingStyle {
    const val IMMERSIVE = "immersive"
    const val PLAIN = "plain"
    const val SPLIT = "split"
    const val BOOK = "book"
    const val COMPACT = "compact"
    const val SCRIPT = "script"

    val values = listOf(IMMERSIVE, PLAIN, SPLIT, BOOK, COMPACT, SCRIPT)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: IMMERSIVE
}

/** 创作正文可独立切换的字体风格；默认为手机系统字体，可通过独立开关应用于普通对话。 */
object EchoStoryFont {
    const val SYSTEM = "system"
    const val LITERARY = "literary"
    const val CLEAR = "clear"
    const val TYPEWRITER = "typewriter"
    const val SYSTEM_SERIF = "system_serif"
    const val PRINT_BOOK = "print_book"
    const val ELEGANT_LIGHT = "elegant_light"
    const val CALLIGRAPHY = "calligraphy"

    val values = listOf(
        SYSTEM, LITERARY, SYSTEM_SERIF, PRINT_BOOK,
        CLEAR, ELEGANT_LIGHT, TYPEWRITER, CALLIGRAPHY
    )

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: SYSTEM
}

/** 流式回复指示动画预设；动画实现由聊天渲染层消费。 */
object EchoStreamingAnimationStyle {
    const val THIN_CURSOR = "thin_cursor"
    const val SOUND_WAVE = "sound_wave"
    const val INK_RING = "ink_ring"

    val values = listOf(THIN_CURSOR, SOUND_WAVE, INK_RING)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: THIN_CURSOR
}

/** 提示词缓存 TTL 预设（Anthropic 支持默认 5 分钟与扩展 1 小时）。 */
object EchoPromptCacheTtl {
    const val FIVE_MINUTES = "5m"
    const val ONE_HOUR = "1h"

    val values = listOf(FIVE_MINUTES, ONE_HOUR)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: FIVE_MINUTES
}

/** 全局长期记忆写入交互策略：自动落库（可撤销归档）或审阅确认后入库。 */
object EchoMemoryWriteMode {
    const val AUTO = "auto"
    const val REVIEW = "review"

    val values = listOf(AUTO, REVIEW)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: AUTO
}

/** 分段压缩遇到安全过滤/敏感内容拒答时的隔离容错策略。 */
object EchoSensitiveCompressionMode {
    const val ROLEPLAY_AUTO = "roleplay_auto" // 创作/角色扮演自动启用敏感二分隔离与本地摘录兜底，普通会话保持严格校验
    const val ALWAYS = "always"               // 所有对话均启用敏感二分隔离与本地摘录兜底
    const val OFF = "off"                     // 关闭隔离降级，所有拒答均直接报错暂停

    val values = listOf(ROLEPLAY_AUTO, ALWAYS, OFF)

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: ROLEPLAY_AUTO
}

/** 关闭模型头像后的身份标识，与正文末尾的流式动画独立。 */
object EchoModelMarkStyle {
    const val CONCENTRIC = "concentric"
    const val ORBIT = "orbit"
    const val PRISM = "prism"
    const val WAVEFORM = "waveform"
    const val BOT_ROUND = "bot_round"
    const val BOT_SQUARE = "bot_square"
    const val BOT_CAPSULE = "bot_capsule"
    const val BOT_PIXEL = "bot_pixel"
    const val BOT_ORB = "bot_orb"
    const val BOT_TILE = "bot_tile"
    const val BOT_WIDE = "bot_wide"

    val geometricStyles = listOf(CONCENTRIC, ORBIT, PRISM, WAVEFORM)
    val expressiveBotStyles = listOf(BOT_ORB, BOT_TILE, BOT_WIDE)
    val lineBotStyles = listOf(BOT_ROUND, BOT_SQUARE, BOT_CAPSULE, BOT_PIXEL)
    val botStyles = expressiveBotStyles + lineBotStyles
    val values = geometricStyles + botStyles

    fun sanitize(value: String?): String = value?.takeIf { it in values } ?: CONCENTRIC
}

data class PersonalizationSettings(
    val globalSystemPrompt: String = "",
    val globalSystemPromptEnabled: Boolean = false,
    val globalRoleplayPrompt: String = "",
    val globalRoleplayPromptEnabled: Boolean = false,
    val defaultAssistantBasePromptEnabled: Boolean = false,
    val enabled: Boolean = true,
    val aboutUser: String = "",
    val responseStyle: String = "",
    val preferences: String = "",
    val avoid: String = "",
    val autoMemoryEnabled: Boolean = true,
    val thinkingCapsuleTemplate: String = "{model} {status} {time} {tokens}",
    val showThinkingBubbles: Boolean = true,
    val showModelAvatar: Boolean = true,
    val modelMarkStyle: String = EchoModelMarkStyle.CONCENTRIC,
    val fontSizeScale: Float = 1.0f,
    val chatFontSize: Int = 16,
    val appTheme: String = "system",
    val appearancePreset: String = EchoAppearancePreset.EXISTING,
    val storyReadingStyle: String = EchoStoryReadingStyle.IMMERSIVE,
    val storyFont: String = EchoStoryFont.SYSTEM,
    val applyReadingStyleToChats: Boolean = false,
    val applyReadingFontToChats: Boolean = false,
    val streamingAnimationStyle: String = EchoStreamingAnimationStyle.THIN_CURSOR,
    val homeLayoutStyle: String = EchoHomeLayoutStyle.FOCUS,
    val homeCompactList: Boolean = false,
    val homeShowRecentStory: Boolean = true,
    val autoNameEnabled: Boolean = true,
    val autoNameApiConfigId: Long = 0L,
    val autoNameModel: String = "",
    val autoNamePrompt: String = "",
    val enableThinkingTranslation: Boolean = true,
    val thinkingTranslationApiConfigId: Long = 0L,
    val thinkingTranslationModel: String = "",
    val connectingTextTemplate: String = "{model} 正在连接中...",
    val thinkingTextTemplate: String = "{model} 正在思考中...",
    val auxiliaryMemoryEnabled: Boolean = false,
    val auxiliaryMemoryApiConfigId: Long = 0L,
    val auxiliaryMemoryModel: String = "",
    val auxiliaryMemoryPrompt: String = "",
    val autoTimelineEnabled: Boolean = true,
    val autoTimelineNoticeEnabled: Boolean = true,
    val autoScrollToBottomOnSend: Boolean = true,
    val autoCompressionTierEnabled: Boolean = false,
    val autoCompressionThresholdL2: Float = 0.75f,
    val autoCompressionThresholdL3: Float = 0.85f,
    val autoCompressionThresholdL4: Float = 0.95f,
    // M1/M2/M3 长期记忆与容错分段压缩配置
    val memoryWriteMode: String = EchoMemoryWriteMode.AUTO,
    val embeddingEnabled: Boolean = false,
    val embeddingApiConfigId: Long = 0L,
    val embeddingModel: String = "",
    val enableSettingContinuityAnchor: Boolean = false,
    val enablePlotChunkRecall: Boolean = false,
    val sensitiveCompressionMode: String = EchoSensitiveCompressionMode.ROLEPLAY_AUTO,
    val useAuxiliaryModelForCompression: Boolean = false,
    // P1-1 无损结构化语气分段与普通对话语气工具（默认均关闭，零学习与迁移成本）
    val structuredSoulEnabled: Boolean = false,
    val soulIdentity: String = "",
    val soulToneStyle: String = "",
    val soulBoundaries: String = "",
    val ordinaryChatToneToolsEnabled: Boolean = false,
    // P1-4 & P2-4 宏引擎、双态正则与 AI 套话标黄配置（全部默认关闭，按需开启）
    val macroEngineEnabled: Boolean = false,
    val regexEngineEnabled: Boolean = false,
    val aiClicheHighlightEnabled: Boolean = false,
    val aiClicheBlacklist: String = "",
    // 创作工作台 HUD 与增强上下文注入开关（全部默认关闭，不允许强制启用）
    val showStoryStudioHud: Boolean = false,
    val enableChapterBeatInjection: Boolean = false,
    val enableForeshadowingInjection: Boolean = false,
    val enableCodexProgressionInjection: Boolean = false,
    val enableStyleDnaInjection: Boolean = false
)

class PersonalizationManager(private val context: Context) {
    val apiKeyRotationManager = ApiKeyRotationManager(context)

    private val prefs = context.applicationContext.getSharedPreferences(
        "personalization_settings",
        Context.MODE_PRIVATE
    )
    private val legacyPrefs = context.applicationContext.getSharedPreferences(
        "app_settings",
        Context.MODE_PRIVATE
    )

    fun getRetryPolicy(): com.aiassistant.domain.model.RetryPolicy = com.aiassistant.domain.model.RetryPolicy(
        com.aiassistant.domain.model.RetryErrorType.entries.associateWith { type ->
            com.aiassistant.domain.model.RetryRule(
                prefs.getBoolean("retry_${type.name}_enabled", type.defaultEnabled),
                prefs.getInt("retry_${type.name}_count", 3).coerceIn(0, com.aiassistant.domain.model.RetryPolicy.MAX_RETRIES)
            )
        },
        enabled = isModelRetryEnabled()
    )

    fun isModelRetryEnabled(): Boolean = prefs.getBoolean("model_retry_enabled", true)

    fun isStreamingEnabled(): Boolean = prefs.getBoolean("streaming_enabled", true)

    fun setStreamingEnabled(enabled: Boolean): Boolean {
        val previous = isStreamingEnabled()
        if (prefs.edit().putBoolean("streaming_enabled", enabled).commit()) return true
        // A failed commit still changes the in-memory value. Keep new requests on
        // the previously selected mode when the setting could not be saved.
        prefs.edit().putBoolean("streaming_enabled", previous).commit()
        return false
    }

    fun setModelRetryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("model_retry_enabled", enabled).apply()
    }

    fun saveRetryRule(type: com.aiassistant.domain.model.RetryErrorType, rule: com.aiassistant.domain.model.RetryRule) {
        prefs.edit()
            .putBoolean("retry_${type.name}_enabled", rule.enabled)
            .putInt("retry_${type.name}_count", rule.maxRetries.coerceIn(0, com.aiassistant.domain.model.RetryPolicy.MAX_RETRIES))
            .apply()
    }

    fun isBackupKeyFallbackEnabled(): Boolean = isModelRetryEnabled() && prefs.getBoolean("retry_backup_key_enabled", true)

    fun setBackupKeyFallbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("retry_backup_key_enabled", enabled).apply()
    }

    /** 等待模型返回首个正文/思考内容的最长时间；超出后按超时错误交给重试策略。 */
    fun getConnectionTimeoutSeconds(): Int =
        prefs.getInt(KEY_CONNECTION_TIMEOUT_SECONDS, DEFAULT_CONNECTION_TIMEOUT_SECONDS)
            .coerceIn(MIN_CONNECTION_TIMEOUT_SECONDS, MAX_CONNECTION_TIMEOUT_SECONDS)

    fun setConnectionTimeoutSeconds(seconds: Int): Boolean {
        val sanitized = seconds.coerceIn(MIN_CONNECTION_TIMEOUT_SECONDS, MAX_CONNECTION_TIMEOUT_SECONDS)
        return prefs.edit().putInt(KEY_CONNECTION_TIMEOUT_SECONDS, sanitized).commit()
    }

    /** 是否开启提示词前缀缓存优化（Anthropic 三断点标记 + OpenAI/OpenRouter 会话路由键 + 前缀稳定性保护）。 */
    fun isPromptCachingEnabled(): Boolean = prefs.getBoolean(KEY_PROMPT_CACHING_ENABLED, true)

    fun setPromptCachingEnabled(enabled: Boolean): Boolean {
        val previous = isPromptCachingEnabled()
        if (prefs.edit().putBoolean(KEY_PROMPT_CACHING_ENABLED, enabled).commit()) return true
        prefs.edit().putBoolean(KEY_PROMPT_CACHING_ENABLED, previous).commit()
        return false
    }

    /** Claude 提示词缓存 TTL（5m 默认 / 1h 扩展）。 */
    fun getPromptCacheTtl(): String =
        EchoPromptCacheTtl.sanitize(prefs.getString(KEY_PROMPT_CACHE_TTL, EchoPromptCacheTtl.FIVE_MINUTES))

    fun setPromptCacheTtl(ttl: String): Boolean {
        val sanitized = EchoPromptCacheTtl.sanitize(ttl)
        return prefs.edit().putString(KEY_PROMPT_CACHE_TTL, sanitized).commit()
    }

    /** 出站 API 请求客户端标识模式：Echo / 极简隐身 / Chatbox。 */
    fun getClientIdentityMode(): com.aiassistant.data.remote.ClientIdentityMode =
        com.aiassistant.data.remote.ClientIdentityMode.fromId(
            prefs.getString(KEY_CLIENT_IDENTITY_MODE, com.aiassistant.data.remote.ClientIdentityMode.ECHO.id)
        )

    fun setClientIdentityMode(mode: com.aiassistant.data.remote.ClientIdentityMode): Boolean {
        val saved = prefs.edit().putString(KEY_CLIENT_IDENTITY_MODE, mode.id).commit()
        if (saved) {
            com.aiassistant.data.remote.RetrofitClient.evictIdleConnections()
        }
        return saved
    }

    private val saltLock = Any()

    /** 仅保存在本机的匿名会话键派生盐值，不随聊天备份导出。 */
    fun getOrCreateClientIdentitySalt(): String {
        val existing = prefs.getString(KEY_CLIENT_IDENTITY_SALT, null)
        if (!existing.isNullOrBlank()) return existing
        return synchronized(saltLock) {
            val rechecked = prefs.getString(KEY_CLIENT_IDENTITY_SALT, null)
            if (!rechecked.isNullOrBlank()) return@synchronized rechecked
            val generated = java.util.UUID.randomUUID().toString()
            prefs.edit().putString(KEY_CLIENT_IDENTITY_SALT, generated).commit()
            prefs.getString(KEY_CLIENT_IDENTITY_SALT, generated).orEmpty().ifBlank { generated }
        }
    }

    fun getSettings(): PersonalizationSettings {
        val legacyGlobalPrompt = legacyPrefs.getString("global_system_prompt", "").orEmpty()
        val globalPrompt = prefs.getString(KEY_GLOBAL_PROMPT, null) ?: legacyGlobalPrompt
        val globalRpPrompt = prefs.getString(KEY_GLOBAL_ROLEPLAY_PROMPT, "").orEmpty()

        return PersonalizationSettings(
            globalSystemPrompt = globalPrompt,
            globalSystemPromptEnabled = prefs.getBoolean(KEY_GLOBAL_PROMPT_ENABLED, false),
            globalRoleplayPrompt = globalRpPrompt,
            globalRoleplayPromptEnabled = prefs.getBoolean(KEY_GLOBAL_ROLEPLAY_PROMPT_ENABLED, false),
            defaultAssistantBasePromptEnabled = prefs.getBoolean(KEY_DEFAULT_ASSISTANT_BASE_PROMPT_ENABLED, false),
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            aboutUser = prefs.getString(KEY_ABOUT_USER, "").orEmpty(),
            responseStyle = prefs.getString(KEY_RESPONSE_STYLE, "").orEmpty(),
            preferences = prefs.getString(KEY_PREFERENCES, "").orEmpty(),
            avoid = prefs.getString(KEY_AVOID, "").orEmpty(),
            autoMemoryEnabled = prefs.getBoolean(KEY_AUTO_MEMORY_ENABLED, true),
            thinkingCapsuleTemplate = prefs.getString(KEY_THINKING_TEMPLATE, "{model} {status} {time} {tokens}").orEmpty().ifBlank { "{model} {status} {time} {tokens}" },
            showThinkingBubbles = prefs.getBoolean(KEY_SHOW_THINKING_BUBBLES, true),
            showModelAvatar = prefs.getBoolean(KEY_SHOW_MODEL_AVATAR, true),
            modelMarkStyle = EchoModelMarkStyle.sanitize(prefs.getString(KEY_MODEL_MARK_STYLE, EchoModelMarkStyle.CONCENTRIC)),
            fontSizeScale = prefs.getFloat(KEY_FONT_SIZE_SCALE, 1.0f),
            chatFontSize = prefs.getInt(KEY_CHAT_FONT_SIZE, 16),
            appTheme = prefs.getString(KEY_APP_THEME, "system").orEmpty().ifBlank { "system" },
            appearancePreset = EchoAppearancePreset.sanitize(prefs.getString(KEY_APPEARANCE_PRESET, EchoAppearancePreset.EXISTING)),
            storyReadingStyle = EchoStoryReadingStyle.sanitize(prefs.getString(KEY_STORY_READING_STYLE, EchoStoryReadingStyle.IMMERSIVE)),
            storyFont = EchoStoryFont.sanitize(prefs.getString(KEY_STORY_FONT, EchoStoryFont.SYSTEM)),
            applyReadingStyleToChats = prefs.getBoolean(KEY_APPLY_READING_STYLE_TO_CHATS, false),
            applyReadingFontToChats = prefs.getBoolean(KEY_APPLY_READING_FONT_TO_CHATS, false),
            streamingAnimationStyle = EchoStreamingAnimationStyle.sanitize(prefs.getString(KEY_STREAMING_ANIMATION_STYLE, EchoStreamingAnimationStyle.THIN_CURSOR)),
            homeLayoutStyle = EchoHomeLayoutStyle.sanitize(prefs.getString(KEY_HOME_LAYOUT_STYLE, EchoHomeLayoutStyle.FOCUS)),
            homeCompactList = prefs.getBoolean(KEY_HOME_COMPACT_LIST, false),
            homeShowRecentStory = prefs.getBoolean(KEY_HOME_SHOW_RECENT_STORY, true),
            autoNameEnabled = prefs.getBoolean(KEY_AUTO_NAME_ENABLED, true),
            autoNameApiConfigId = prefs.getLong(KEY_AUTO_NAME_API_CONFIG_ID, 0L),
            autoNameModel = prefs.getString(KEY_AUTO_NAME_MODEL, "").orEmpty(),
            autoNamePrompt = prefs.getString(KEY_AUTO_NAME_PROMPT, "").orEmpty(),
            enableThinkingTranslation = prefs.getBoolean(KEY_ENABLE_THINKING_TRANSLATION, true),
            thinkingTranslationApiConfigId = prefs.getLong(KEY_THINKING_TRANSLATION_API_CONFIG_ID, 0L),
            thinkingTranslationModel = prefs.getString(KEY_THINKING_TRANSLATION_MODEL, "").orEmpty(),
            connectingTextTemplate = prefs.getString(KEY_CONNECTING_TEXT_TEMPLATE, "{model} 正在连接中...").orEmpty().ifBlank { "{model} 正在连接中..." },
            thinkingTextTemplate = prefs.getString(KEY_THINKING_TEXT_TEMPLATE, "{model} 正在思考中...").orEmpty().ifBlank { "{model} 正在思考中..." },
            auxiliaryMemoryEnabled = prefs.getBoolean(KEY_AUXILIARY_MEMORY_ENABLED, false),
            auxiliaryMemoryApiConfigId = prefs.getLong(KEY_AUXILIARY_MEMORY_API_CONFIG_ID, 0L),
            auxiliaryMemoryModel = prefs.getString(KEY_AUXILIARY_MEMORY_MODEL, "").orEmpty(),
            auxiliaryMemoryPrompt = prefs.getString(KEY_AUXILIARY_MEMORY_PROMPT, DEFAULT_AUXILIARY_MEMORY_PROMPT).orEmpty().ifBlank { DEFAULT_AUXILIARY_MEMORY_PROMPT },
            autoTimelineEnabled = prefs.getBoolean(KEY_AUTO_TIMELINE_ENABLED, true),
            autoTimelineNoticeEnabled = prefs.getBoolean(KEY_AUTO_TIMELINE_NOTICE_ENABLED, true),
            autoScrollToBottomOnSend = prefs.getBoolean(KEY_AUTO_SCROLL_TO_BOTTOM_ON_SEND, true),
            autoCompressionTierEnabled = prefs.getBoolean(KEY_AUTO_COMPRESSION_TIER_ENABLED, false),
            autoCompressionThresholdL2 = prefs.getFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L2, 0.75f),
            autoCompressionThresholdL3 = prefs.getFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L3, 0.85f),
            autoCompressionThresholdL4 = prefs.getFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L4, 0.95f),
            memoryWriteMode = EchoMemoryWriteMode.sanitize(prefs.getString(KEY_MEMORY_WRITE_MODE, EchoMemoryWriteMode.AUTO)),
            embeddingEnabled = prefs.getBoolean(KEY_EMBEDDING_ENABLED, false),
            embeddingApiConfigId = prefs.getLong(KEY_EMBEDDING_API_CONFIG_ID, 0L),
            embeddingModel = prefs.getString(KEY_EMBEDDING_MODEL, "").orEmpty(),
            enableSettingContinuityAnchor = prefs.getBoolean(KEY_ENABLE_SETTING_CONTINUITY_ANCHOR, false),
            enablePlotChunkRecall = prefs.getBoolean(KEY_ENABLE_PLOT_CHUNK_RECALL, false),
            sensitiveCompressionMode = EchoSensitiveCompressionMode.sanitize(
                prefs.getString(KEY_SENSITIVE_COMPRESSION_MODE, EchoSensitiveCompressionMode.ROLEPLAY_AUTO)
            ),
            useAuxiliaryModelForCompression = prefs.getBoolean(KEY_USE_AUXILIARY_FOR_COMPRESSION, false),
            structuredSoulEnabled = prefs.getBoolean(KEY_STRUCTURED_SOUL_ENABLED, false),
            soulIdentity = prefs.getString(KEY_SOUL_IDENTITY, "").orEmpty(),
            soulToneStyle = prefs.getString(KEY_SOUL_TONE_STYLE, "").orEmpty(),
            soulBoundaries = prefs.getString(KEY_SOUL_BOUNDARIES, "").orEmpty(),
            ordinaryChatToneToolsEnabled = prefs.getBoolean(KEY_ORDINARY_CHAT_TONE_TOOLS_ENABLED, false),
            macroEngineEnabled = prefs.getBoolean(KEY_MACRO_ENGINE_ENABLED, false),
            regexEngineEnabled = prefs.getBoolean(KEY_REGEX_ENGINE_ENABLED, false),
            aiClicheHighlightEnabled = prefs.getBoolean(KEY_AI_CLICHE_HIGHLIGHT_ENABLED, false),
            aiClicheBlacklist = prefs.getString(KEY_AI_CLICHE_BLACKLIST, "").orEmpty(),
            showStoryStudioHud = prefs.getBoolean(KEY_SHOW_STORY_STUDIO_HUD, false),
            enableChapterBeatInjection = prefs.getBoolean(KEY_ENABLE_CHAPTER_BEAT_INJECTION, false),
            enableForeshadowingInjection = prefs.getBoolean(KEY_ENABLE_FORESHADOWING_INJECTION, false),
            enableCodexProgressionInjection = prefs.getBoolean(KEY_ENABLE_CODEX_PROGRESSION_INJECTION, false),
            enableStyleDnaInjection = prefs.getBoolean(KEY_ENABLE_STYLE_DNA_INJECTION, false)
        )
    }

    fun saveSettings(settings: PersonalizationSettings): Boolean {
        legacyPrefs.edit().putString("global_system_prompt", settings.globalSystemPrompt).apply()
        return prefs.edit()
            .putString(KEY_GLOBAL_PROMPT, settings.globalSystemPrompt)
            .putBoolean(KEY_GLOBAL_PROMPT_ENABLED, settings.globalSystemPromptEnabled)
            .putString(KEY_GLOBAL_ROLEPLAY_PROMPT, settings.globalRoleplayPrompt)
            .putBoolean(KEY_GLOBAL_ROLEPLAY_PROMPT_ENABLED, settings.globalRoleplayPromptEnabled)
            .putBoolean(KEY_DEFAULT_ASSISTANT_BASE_PROMPT_ENABLED, settings.defaultAssistantBasePromptEnabled)
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putString(KEY_ABOUT_USER, settings.aboutUser)
            .putString(KEY_RESPONSE_STYLE, settings.responseStyle)
            .putString(KEY_PREFERENCES, settings.preferences)
            .putString(KEY_AVOID, settings.avoid)
            .putBoolean(KEY_AUTO_MEMORY_ENABLED, settings.autoMemoryEnabled)
            .putString(KEY_THINKING_TEMPLATE, settings.thinkingCapsuleTemplate)
            .putBoolean(KEY_SHOW_THINKING_BUBBLES, settings.showThinkingBubbles)
            .putBoolean(KEY_SHOW_MODEL_AVATAR, settings.showModelAvatar)
            .putString(KEY_MODEL_MARK_STYLE, EchoModelMarkStyle.sanitize(settings.modelMarkStyle))
            .putFloat(KEY_FONT_SIZE_SCALE, settings.fontSizeScale)
            .putInt(KEY_CHAT_FONT_SIZE, settings.chatFontSize)
            .putString(KEY_APP_THEME, settings.appTheme)
            .putString(KEY_APPEARANCE_PRESET, EchoAppearancePreset.sanitize(settings.appearancePreset))
            .putString(KEY_STORY_READING_STYLE, EchoStoryReadingStyle.sanitize(settings.storyReadingStyle))
            .putString(KEY_STORY_FONT, EchoStoryFont.sanitize(settings.storyFont))
            .putBoolean(KEY_APPLY_READING_STYLE_TO_CHATS, settings.applyReadingStyleToChats)
            .putBoolean(KEY_APPLY_READING_FONT_TO_CHATS, settings.applyReadingFontToChats)
            .putString(KEY_STREAMING_ANIMATION_STYLE, EchoStreamingAnimationStyle.sanitize(settings.streamingAnimationStyle))
            .putString(KEY_HOME_LAYOUT_STYLE, EchoHomeLayoutStyle.sanitize(settings.homeLayoutStyle))
            .putBoolean(KEY_HOME_COMPACT_LIST, settings.homeCompactList)
            .putBoolean(KEY_HOME_SHOW_RECENT_STORY, settings.homeShowRecentStory)
            .putBoolean(KEY_AUTO_NAME_ENABLED, settings.autoNameEnabled)
            .putLong(KEY_AUTO_NAME_API_CONFIG_ID, settings.autoNameApiConfigId)
            .putString(KEY_AUTO_NAME_MODEL, settings.autoNameModel)
            .putString(KEY_AUTO_NAME_PROMPT, settings.autoNamePrompt)
            .putBoolean(KEY_ENABLE_THINKING_TRANSLATION, settings.enableThinkingTranslation)
            .putLong(KEY_THINKING_TRANSLATION_API_CONFIG_ID, settings.thinkingTranslationApiConfigId)
            .putString(KEY_THINKING_TRANSLATION_MODEL, settings.thinkingTranslationModel)
            .putString(KEY_CONNECTING_TEXT_TEMPLATE, settings.connectingTextTemplate)
            .putString(KEY_THINKING_TEXT_TEMPLATE, settings.thinkingTextTemplate)
            .putBoolean(KEY_AUXILIARY_MEMORY_ENABLED, settings.auxiliaryMemoryEnabled)
            .putLong(KEY_AUXILIARY_MEMORY_API_CONFIG_ID, settings.auxiliaryMemoryApiConfigId)
            .putString(KEY_AUXILIARY_MEMORY_MODEL, settings.auxiliaryMemoryModel)
            .putString(KEY_AUXILIARY_MEMORY_PROMPT, settings.auxiliaryMemoryPrompt)
            .putBoolean(KEY_AUTO_TIMELINE_ENABLED, settings.autoTimelineEnabled)
            .putBoolean(KEY_AUTO_TIMELINE_NOTICE_ENABLED, settings.autoTimelineNoticeEnabled)
            .putBoolean(KEY_AUTO_SCROLL_TO_BOTTOM_ON_SEND, settings.autoScrollToBottomOnSend)
            .putBoolean(KEY_AUTO_COMPRESSION_TIER_ENABLED, settings.autoCompressionTierEnabled)
            .putFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L2, settings.autoCompressionThresholdL2)
            .putFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L3, settings.autoCompressionThresholdL3)
            .putFloat(KEY_AUTO_COMPRESSION_THRESHOLD_L4, settings.autoCompressionThresholdL4)
            .putString(KEY_MEMORY_WRITE_MODE, EchoMemoryWriteMode.sanitize(settings.memoryWriteMode))
            .putBoolean(KEY_EMBEDDING_ENABLED, settings.embeddingEnabled)
            .putLong(KEY_EMBEDDING_API_CONFIG_ID, settings.embeddingApiConfigId)
            .putString(KEY_EMBEDDING_MODEL, settings.embeddingModel.trim())
            .putBoolean(KEY_ENABLE_SETTING_CONTINUITY_ANCHOR, settings.enableSettingContinuityAnchor)
            .putBoolean(KEY_ENABLE_PLOT_CHUNK_RECALL, settings.enablePlotChunkRecall)
            .putString(KEY_SENSITIVE_COMPRESSION_MODE, EchoSensitiveCompressionMode.sanitize(settings.sensitiveCompressionMode))
            .putBoolean(KEY_USE_AUXILIARY_FOR_COMPRESSION, settings.useAuxiliaryModelForCompression)
            .putBoolean(KEY_STRUCTURED_SOUL_ENABLED, settings.structuredSoulEnabled)
            .putString(KEY_SOUL_IDENTITY, settings.soulIdentity)
            .putString(KEY_SOUL_TONE_STYLE, settings.soulToneStyle)
            .putString(KEY_SOUL_BOUNDARIES, settings.soulBoundaries)
            .putBoolean(KEY_ORDINARY_CHAT_TONE_TOOLS_ENABLED, settings.ordinaryChatToneToolsEnabled)
            .putBoolean(KEY_MACRO_ENGINE_ENABLED, settings.macroEngineEnabled)
            .putBoolean(KEY_REGEX_ENGINE_ENABLED, settings.regexEngineEnabled)
            .putBoolean(KEY_AI_CLICHE_HIGHLIGHT_ENABLED, settings.aiClicheHighlightEnabled)
            .putString(KEY_AI_CLICHE_BLACKLIST, settings.aiClicheBlacklist)
            .putBoolean(KEY_SHOW_STORY_STUDIO_HUD, settings.showStoryStudioHud)
            .putBoolean(KEY_ENABLE_CHAPTER_BEAT_INJECTION, settings.enableChapterBeatInjection)
            .putBoolean(KEY_ENABLE_FORESHADOWING_INJECTION, settings.enableForeshadowingInjection)
            .putBoolean(KEY_ENABLE_CODEX_PROGRESSION_INJECTION, settings.enableCodexProgressionInjection)
            .putBoolean(KEY_ENABLE_STYLE_DNA_INJECTION, settings.enableStyleDnaInjection)
            .commit()
    }

    fun buildPrompt(): String? {
        val settings = getSettings()
        if (!settings.enabled) return null

        val sections = mutableListOf<String>()
        // 原始单框「关于我」与旧字段永远保留生效，开关结构化三段绝不丢失或令原有内容失效
        settings.aboutUser.trim().takeIf { it.isNotBlank() }?.let {
            sections += "用户自定义偏好：\n$it"
        }
        settings.responseStyle.trim().takeIf { it.isNotBlank() }?.let {
            sections += "回答风格偏好：\n$it"
        }
        settings.preferences.trim().takeIf { it.isNotBlank() }?.let {
            sections += "长期偏好和习惯：\n$it"
        }
        settings.avoid.trim().takeIf { it.isNotBlank() }?.let {
            sections += "尽量避免：\n$it"
        }

        if (settings.structuredSoulEnabled) {
            stripSoulScaffold(settings.soulIdentity).takeIf { it.isNotBlank() }?.let {
                sections += "身份与背景：\n$it"
            }
            stripSoulScaffold(settings.soulToneStyle).takeIf { it.isNotBlank() }?.let {
                sections += "默认语气与风格：\n$it"
            }
            stripSoulScaffold(settings.soulBoundaries).takeIf { it.isNotBlank() }?.let {
                sections += "明确禁止与边界：\n$it"
            }
        }

        if (sections.isEmpty()) return null

        return """
            以下是用户在应用内设置的个性化偏好。它们是长期偏好，不是本轮对话的新任务；当它们与用户当前消息或当前对话系统提示词冲突时，优先遵守更具体、更新的要求。

            ${sections.joinToString("\n\n")}
        """.trimIndent()
    }

    fun getApiConfigOrder(): List<Long> {
        val raw = prefs.getString(KEY_API_CONFIG_ORDER, null) ?: return emptyList()
        return raw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
    }

    fun saveApiConfigOrder(order: List<Long>): Boolean {
        val raw = order.joinToString(",")
        return prefs.edit().putString(KEY_API_CONFIG_ORDER, raw).commit()
    }

    fun isContextFallbackPermanentlyIgnored(conversationId: Long): Boolean {
        return prefs.getBoolean(KEY_IGNORE_CONTEXT_FALLBACK_PREFIX + conversationId, false)
    }

    fun setContextFallbackPermanentlyIgnored(conversationId: Long, ignored: Boolean): Boolean {
        return prefs.edit().putBoolean(KEY_IGNORE_CONTEXT_FALLBACK_PREFIX + conversationId, ignored).commit()
    }

    companion object {
        private const val KEY_GLOBAL_PROMPT = "global_prompt"
        private const val KEY_GLOBAL_PROMPT_ENABLED = "global_prompt_enabled"
        private const val KEY_GLOBAL_ROLEPLAY_PROMPT = "global_roleplay_prompt"
        private const val KEY_GLOBAL_ROLEPLAY_PROMPT_ENABLED = "global_roleplay_prompt_enabled"
        private const val KEY_DEFAULT_ASSISTANT_BASE_PROMPT_ENABLED = "default_assistant_base_prompt_enabled"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_ABOUT_USER = "about_user"
        private const val KEY_RESPONSE_STYLE = "response_style"
        private const val KEY_PREFERENCES = "preferences"
        private const val KEY_AVOID = "avoid"
        private const val KEY_AUTO_MEMORY_ENABLED = "auto_memory_enabled"
        private const val KEY_THINKING_TEMPLATE = "thinking_template"
        private const val KEY_SHOW_THINKING_BUBBLES = "show_thinking_bubbles"
        private const val KEY_SHOW_MODEL_AVATAR = "show_model_avatar"
        private const val KEY_MODEL_MARK_STYLE = "model_mark_style"
        private const val KEY_FONT_SIZE_SCALE = "font_size_scale"
        private const val KEY_CHAT_FONT_SIZE = "chat_font_size"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_APPEARANCE_PRESET = "appearance_preset"
        private const val KEY_STORY_READING_STYLE = "story_reading_style"
        private const val KEY_STORY_FONT = "story_font"
        private const val KEY_APPLY_READING_STYLE_TO_CHATS = "apply_reading_style_to_chats"
        private const val KEY_APPLY_READING_FONT_TO_CHATS = "apply_reading_font_to_chats"
        private const val KEY_STREAMING_ANIMATION_STYLE = "streaming_animation_style"
        private const val KEY_HOME_LAYOUT_STYLE = "home_layout_style"
        private const val KEY_HOME_COMPACT_LIST = "home_compact_list"
        private const val KEY_HOME_SHOW_RECENT_STORY = "home_show_recent_story"
        private const val KEY_AUTO_NAME_ENABLED = "auto_name_enabled"
        private const val KEY_AUTO_NAME_API_CONFIG_ID = "auto_name_api_config_id"
        private const val KEY_AUTO_NAME_MODEL = "auto_name_model"
        private const val KEY_AUTO_NAME_PROMPT = "auto_name_prompt"
        private const val KEY_ENABLE_THINKING_TRANSLATION = "enable_thinking_translation"
        private const val KEY_THINKING_TRANSLATION_API_CONFIG_ID = "thinking_translation_api_config_id"
        private const val KEY_THINKING_TRANSLATION_MODEL = "thinking_translation_model"
        private const val KEY_CONNECTING_TEXT_TEMPLATE = "connecting_text_template"
        private const val KEY_THINKING_TEXT_TEMPLATE = "thinking_text_template"
        private const val KEY_AUXILIARY_MEMORY_ENABLED = "auxiliary_memory_enabled"
        private const val KEY_AUXILIARY_MEMORY_API_CONFIG_ID = "auxiliary_memory_api_config_id"
        private const val KEY_AUXILIARY_MEMORY_MODEL = "auxiliary_memory_model"
        private const val KEY_AUXILIARY_MEMORY_PROMPT = "auxiliary_memory_prompt"
        private const val KEY_AUTO_TIMELINE_ENABLED = "auto_timeline_enabled"
        private const val KEY_AUTO_TIMELINE_NOTICE_ENABLED = "auto_timeline_notice_enabled"
        private const val KEY_AUTO_SCROLL_TO_BOTTOM_ON_SEND = "auto_scroll_to_bottom_on_send"
        private const val KEY_AUTO_COMPRESSION_TIER_ENABLED = "auto_compression_tier_enabled"
        private const val KEY_AUTO_COMPRESSION_THRESHOLD_L2 = "auto_compression_threshold_l2"
        private const val KEY_AUTO_COMPRESSION_THRESHOLD_L3 = "auto_compression_threshold_l3"
        private const val KEY_AUTO_COMPRESSION_THRESHOLD_L4 = "auto_compression_threshold_l4"
        private const val KEY_API_CONFIG_ORDER = "api_config_order"
        private const val KEY_CONNECTION_TIMEOUT_SECONDS = "connection_timeout_seconds"
        private const val KEY_PROMPT_CACHING_ENABLED = "prompt_caching_enabled"
        private const val KEY_PROMPT_CACHE_TTL = "prompt_cache_ttl"
        private const val KEY_CLIENT_IDENTITY_MODE = "client_identity_mode"
        private const val KEY_CLIENT_IDENTITY_SALT = "client_identity_salt"
        private const val KEY_IGNORE_CONTEXT_FALLBACK_PREFIX = "ignore_context_fallback_conv_"
        private const val KEY_MEMORY_WRITE_MODE = "memory_write_mode"
        private const val KEY_EMBEDDING_ENABLED = "embedding_enabled"
        private const val KEY_EMBEDDING_API_CONFIG_ID = "embedding_api_config_id"
        private const val KEY_EMBEDDING_MODEL = "embedding_model"
        private const val KEY_ENABLE_SETTING_CONTINUITY_ANCHOR = "enable_setting_continuity_anchor"
        private const val KEY_ENABLE_PLOT_CHUNK_RECALL = "enable_plot_chunk_recall"
        private const val KEY_SENSITIVE_COMPRESSION_MODE = "sensitive_compression_mode"
        private const val KEY_USE_AUXILIARY_FOR_COMPRESSION = "use_auxiliary_for_compression"
        private const val KEY_STRUCTURED_SOUL_ENABLED = "structured_soul_enabled"
        private const val KEY_SOUL_IDENTITY = "soul_identity"
        private const val KEY_SOUL_TONE_STYLE = "soul_tone_style"
        private const val KEY_SOUL_BOUNDARIES = "soul_boundaries"
        private const val KEY_ORDINARY_CHAT_TONE_TOOLS_ENABLED = "ordinary_chat_tone_tools_enabled"
        private const val KEY_MACRO_ENGINE_ENABLED = "macro_engine_enabled"
        private const val KEY_REGEX_ENGINE_ENABLED = "regex_engine_enabled"
        private const val KEY_AI_CLICHE_HIGHLIGHT_ENABLED = "ai_cliche_highlight_enabled"
        private const val KEY_AI_CLICHE_BLACKLIST = "ai_cliche_blacklist"
        private const val KEY_SHOW_STORY_STUDIO_HUD = "show_story_studio_hud"
        private const val KEY_ENABLE_CHAPTER_BEAT_INJECTION = "enable_chapter_beat_injection"
        private const val KEY_ENABLE_FORESHADOWING_INJECTION = "enable_foreshadowing_injection"
        private const val KEY_ENABLE_CODEX_PROGRESSION_INJECTION = "enable_codex_progression_injection"
        private const val KEY_ENABLE_STYLE_DNA_INJECTION = "enable_style_dna_injection"

        /**
         * 脚手架自动剥离：移除 HTML 注释、纯说明型 Markdown 标题和 `>` 引用引导行，
         * 防止模板占位说明白白浪费输入 Token。
         */
        fun stripSoulScaffold(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            val withoutComments = raw.replace(Regex("<!--[\\s\\S]*?-->"), "")
            return withoutComments.lines()
                .map { it.trimEnd() }
                .filterNot { line ->
                    val t = line.trim()
                    t.startsWith("#") || t.startsWith(">")
                }
                .joinToString("\n")
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()
        }

        val SOUL_TONE_PRESETS: List<Pair<String, String>> = listOf(
            "去 AI 味直给" to "真诚直接，不寒暄、不捧场（跳过“好问题！”“非常理解”等客套）；结论先行，只在确有深度价值时展开；不确定时坦诚说明，不编造。",
            "简明干练" to "保持精炼紧凑，优先使用短句和清晰要点；避免同义反复、冗长铺垫与强行总分总。",
            "自然口语" to "像熟悉的朋友日常聊天一样自然松弛，少用书面腔和机械列表，适当留白，不说教。",
            "温柔陪伴" to "温和耐心、有同理心但不浮夸煽情；先接住情绪再给温和务实的建议，语气温润克制。",
            "严谨分析" to "客观中立、结构清晰、区分事实与推断；涉及权衡时给出利弊和边界条件，不轻易迎合。"
        )

        val SOUL_BOUNDARY_PRESETS: List<Pair<String, String>> = listOf(
            "禁客套总分总" to "不要以“这是一个好问题/总的来说/综上所述”开头或结尾，不要强行用一二三总分总套话。",
            "禁过度 emoji 与破折号" to "正文少用或不用 emoji、过度感叹号以及连续破折号。",
            "禁说教敷衍" to "不要对用户进行道德说教或空泛鸡汤，遇到无法确认的事实直接说明未知。"
        )

        const val DEFAULT_CONNECTION_TIMEOUT_SECONDS = 120
        const val MIN_CONNECTION_TIMEOUT_SECONDS = 30
        const val MAX_CONNECTION_TIMEOUT_SECONDS = 600

        const val DEFAULT_AUXILIARY_MEMORY_PROMPT = "你是一个专业的记忆与设定提炼助手。请阅读以下对话内容，判断是否包含值得长期记住的人物画像、长期偏好、重要事实、剧情设定或行为约束（如称呼要求、绝对禁忌、输出规范等）。\n" +
            "【沉浸感最高准则（铁律）】：\n" +
            "1. 严禁在提炼的事实中出现“用户”、“AI”、“模型”、“助手”、“大模型”、“系统”、“机器人”等出戏的元技术词汇！\n" +
            "2. 若涉及角色扮演、称谓关系或互动人设，必须以自然沉浸的角色关系或互动规范表述（绝对不可输出“用户把AI当成...”等出戏旁白）！\n" +
            "3. 若判定值得记忆，请保留完整的约束条件、称呼与限定词，确保主谓宾结构完整且精炼在30~80字以内，严禁中途截断，严禁输出任何'根据分析'等说明或标点废话。"

        /** 专用于 JSON 结构化仲裁契约（SmartAdd / SessionSettingReconciler）的纯净角色前缀，避免旧版纯文本/IGNORE指令与 JSON 协议冲突。 */
        const val DEFAULT_STRUCTURED_MEMORY_ROLE_PROMPT = "你是一个专业的长期记忆与会话设定仲裁助手。请阅读以下对话内容，结合已有记忆清单判断是否存在需要新增、补充或覆盖旧值的长期身份、称呼、偏好、项目事实或行为约束。\n" +
            "【沉浸感与准确性准则】：\n" +
            "1. 严禁在提炼内容中出现“用户”、“AI”、“模型”、“助手”、“大模型”、“系统”、“机器人”等出戏元词汇。\n" +
            "2. 若出现称呼变更（如改叫新称呼）、关系推进、地点迁移或偏好更替，必须优先定位旧记录并输出修订/冲突覆盖，绝不放任新旧冲突并存。\n" +
            "3. 严格按照下方【输出格式】返回单个合法 JSON 对象，严禁在 JSON 外输出任何说明文字。"
    }
}
