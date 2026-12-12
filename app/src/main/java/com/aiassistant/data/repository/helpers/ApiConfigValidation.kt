package com.aiassistant.data.repository.helpers

import com.aiassistant.domain.model.ApiConfig
import com.aiassistant.domain.model.ModelNameSanitizer
import com.aiassistant.utils.CryptoManager

/**
 * API 配置草稿保存与启用完整度统一校验规则：
 * - 允许保存任意已填写内容的 API 草稿（哪怕只填了名称）；
 * - 未满足原有完整要求（有效接口地址 + 非空 API Key + 合法默认模型）时，保存默认不启用且禁止启用。
 */
object ApiConfigValidation {

    fun hasAnyDraftContent(
        name: String,
        provider: String,
        baseUrl: String,
        apiKey: String,
        modelName: String,
        availableModels: List<String>,
        hasKeyRemark: Boolean = false,
        hasCustomAvatar: Boolean = false
    ): Boolean =
        name.isNotBlank() ||
            provider.isNotBlank() ||
            baseUrl.isNotBlank() ||
            apiKey.isNotBlank() ||
            modelName.isNotBlank() ||
            availableModels.any { it.isNotBlank() } ||
            hasKeyRemark ||
            hasCustomAvatar

    fun hasValidBaseUrl(baseUrl: String, apiType: String): Boolean =
        runCatching { ApiEndpointHelper.normalizeBaseUrl(baseUrl, apiType) }.isSuccess

    fun hasUsableApiKey(apiKey: String): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith(CryptoManager.CIPHER_PREFIX)) {
            return trimmed.length > CryptoManager.CIPHER_PREFIX.length
        }
        return ApiKeysHelper.parseNamedApiKeys(trimmed).any { it.isEnabled && it.key.isNotBlank() }
    }

    fun hasValidDefaultModel(modelName: String): Boolean =
        ModelNameSanitizer.sanitize(modelName) != null

    fun isCompleteForEnabling(
        baseUrl: String,
        apiType: String,
        apiKey: String,
        modelName: String
    ): Boolean =
        hasValidBaseUrl(baseUrl, apiType) &&
            hasUsableApiKey(apiKey) &&
            hasValidDefaultModel(modelName)

    fun isCompleteForEnabling(config: ApiConfig): Boolean =
        isCompleteForEnabling(
            baseUrl = config.baseUrl,
            apiType = config.apiType,
            apiKey = config.apiKey,
            modelName = config.modelName
        )

    fun missingEnableRequirements(
        baseUrl: String,
        apiType: String,
        apiKey: String,
        modelName: String
    ): List<String> = buildList {
        if (!hasValidBaseUrl(baseUrl, apiType)) add("有效的接口地址")
        if (!hasUsableApiKey(apiKey)) add("API Key")
        if (!hasValidDefaultModel(modelName)) add("默认模型")
    }

    fun missingEnableRequirements(config: ApiConfig): List<String> =
        missingEnableRequirements(
            baseUrl = config.baseUrl,
            apiType = config.apiType,
            apiKey = config.apiKey,
            modelName = config.modelName
        )

    fun resolveSavedConfigName(
        name: String,
        provider: String,
        modelName: String,
        baseUrl: String
    ): String =
        name.trim()
            .ifBlank { provider.trim() }
            .ifBlank { ModelNameSanitizer.sanitize(modelName).orEmpty() }
            .ifBlank { baseUrl.trim() }
            .ifBlank { "未命名 API" }
}
