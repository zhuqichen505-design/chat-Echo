package com.aiassistant.data.repository.helpers

import android.content.Context
import com.aiassistant.domain.model.AnthropicContent
import com.aiassistant.domain.model.AnthropicImageSource
import com.aiassistant.domain.model.Attachment
import com.aiassistant.domain.model.ContentPart
import com.aiassistant.domain.model.ImageUrl
import com.aiassistant.domain.model.Message
import com.aiassistant.utils.AttachmentStorage
import com.aiassistant.utils.FileUtils

/**
 * 附件上下文装配与预算估算统一助手：
 * 保证当前轮次、历史轮次（OpenAI Chat / OpenAI Responses / Anthropic）、Token 估算与滚动摘要
 * 对 `Message.attachments` 保持完全一致的解析、文本拼接与多模态降级策略。
 */
object AttachmentContextHelper {

    private const val ESTIMATED_IMAGE_TOKENS = 1536

    fun parseMessageAttachments(message: Message): List<Attachment> =
        AttachmentStorage.parseAttachments(message.attachments)

    fun hasUsableAttachments(message: Message): Boolean =
        parseMessageAttachments(message).any { AttachmentStorage.hasUsablePayload(it) }

    fun hasUsableContentOrAttachments(message: Message): Boolean =
        message.content.isNotBlank() || hasUsableAttachments(message)

    fun formatCombinedUserText(
        text: String,
        attachments: List<Attachment>,
        includeImagePlaceholders: Boolean = false,
        nonVisionHint: Boolean = false,
        context: Context? = null
    ): String {
        if (attachments.isEmpty()) return text
        val fullText = StringBuilder()
        if (text.isNotBlank()) {
            fullText.append(text)
        }

        val textEntries = attachments.mapNotNull { attachment ->
            val resolved = AttachmentStorage.resolveTextContent(attachment, context)
            if (resolved != null) attachment.name to resolved else null
        }

        if (textEntries.isNotEmpty()) {
            if (fullText.isNotEmpty()) fullText.append("\n\n")
            fullText.append("--- 附件内容 ---\n")
            textEntries.forEach { (name, resolvedText) ->
                fullText.append("\n文件: ").append(name).append('\n')
                fullText.append("```\n")
                fullText.append(resolvedText)
                fullText.append("\n```\n")
            }
        }

        if (includeImagePlaceholders) {
            val imagePlaceholders = attachments.filter { att ->
                (FileUtils.isImage(att.mimeType, att.name) &&
                    AttachmentStorage.resolveTextContent(att, context).isNullOrBlank()) ||
                    !att.renderedPageImagePaths.isNullOrEmpty()
            }
            if (imagePlaceholders.isNotEmpty()) {
                if (fullText.isNotEmpty()) fullText.append("\n\n")
                imagePlaceholders.forEachIndexed { idx, att ->
                    if (idx > 0) fullText.append('\n')
                    val scannedPages = att.renderedPageImagePaths.orEmpty()
                    if (scannedPages.isNotEmpty()) {
                        if (nonVisionHint) {
                            fullText.append("[扫描版 PDF 页面: ${att.name}（共 ${scannedPages.size} 页图片，当前模型不支持视觉输入）]")
                        } else {
                            fullText.append("[扫描版 PDF 图像: ${att.name}（${scannedPages.size} 页）]")
                        }
                    } else if (nonVisionHint) {
                        fullText.append("[历史图片附件: ${att.name}（当前模型不支持视觉输入）]")
                    } else {
                        fullText.append("[图片附件: ${att.name}]")
                    }
                }
            }
        }

        return fullText.toString()
    }

    /**
     * 构建 OpenAI（Chat Completions & Responses）格式消息体。
     * - 仅纯文本时返回 `String`；
     * - 包含视觉图片时返回 `List<ContentPart>`；
     * - 当 `allowImages = false`（如历史切换至纯文本模型）时自动降级为文本占位，避免上游 HTTP 400。
     */
    fun buildOpenAiMessageContent(
        text: String,
        attachments: List<Attachment>,
        allowImages: Boolean = true,
        context: Context? = null
    ): Any {
        if (attachments.isEmpty()) return text

        val contentParts = mutableListOf<ContentPart>()
        val fullText = formatCombinedUserText(
            text = text,
            attachments = attachments,
            includeImagePlaceholders = !allowImages,
            nonVisionHint = !allowImages,
            context = context
        )
        if (fullText.isNotEmpty()) {
            contentParts.add(ContentPart(type = "text", text = fullText))
        }

        if (allowImages) {
            attachments.forEach { attachment ->
                if (FileUtils.isImage(attachment.mimeType, attachment.name)) {
                    val b64 = AttachmentStorage.resolveImageBase64(attachment, context) ?: return@forEach
                    val mediaType = resolveImageMediaType(attachment, b64)
                    contentParts.add(
                        ContentPart(
                            type = "image_url",
                            image_url = ImageUrl(url = "data:$mediaType;base64,$b64")
                        )
                    )
                } else {
                    attachment.renderedPageImagePaths?.forEach { pagePath ->
                        val b64 = AttachmentStorage.resolveStoredImageBase64(pagePath, context) ?: return@forEach
                        contentParts.add(
                            ContentPart(
                                type = "image_url",
                                image_url = ImageUrl(url = "data:image/jpeg;base64,$b64")
                            )
                        )
                    }
                }
            }
        }

        if (contentParts.isEmpty()) return text
        if (contentParts.size == 1 && contentParts[0].type == "text") {
            return contentParts[0].text ?: text
        }
        return contentParts
    }

    /**
     * 构建 Anthropic Messages 格式消息体。
     * - 无附件时返回 `String`；
     * - 有附件时返回 `List<AnthropicContent>`（保持与既有协议与测试契约一致）。
     */
    fun buildAnthropicMessageContent(
        text: String,
        attachments: List<Attachment>,
        allowImages: Boolean = true,
        context: Context? = null
    ): Any {
        if (attachments.isEmpty()) return text

        val contentParts = mutableListOf<AnthropicContent>()
        val fullText = formatCombinedUserText(
            text = text,
            attachments = attachments,
            includeImagePlaceholders = !allowImages,
            nonVisionHint = !allowImages,
            context = context
        )
        if (fullText.isNotEmpty()) {
            contentParts.add(AnthropicContent(type = "text", text = fullText))
        }

        if (allowImages) {
            attachments.forEach { attachment ->
                if (FileUtils.isImage(attachment.mimeType, attachment.name)) {
                    val b64 = AttachmentStorage.resolveImageBase64(attachment, context) ?: return@forEach
                    val mediaType = resolveImageMediaType(attachment, b64)
                    contentParts.add(
                        AnthropicContent(
                            type = "image",
                            source = AnthropicImageSource(
                                type = "base64",
                                media_type = mediaType,
                                data = b64
                            )
                        )
                    )
                } else {
                    attachment.renderedPageImagePaths?.forEach { pagePath ->
                        val b64 = AttachmentStorage.resolveStoredImageBase64(pagePath, context) ?: return@forEach
                        contentParts.add(
                            AnthropicContent(
                                type = "image",
                                source = AnthropicImageSource(
                                    type = "base64",
                                    media_type = "image/jpeg",
                                    data = b64
                                )
                            )
                        )
                    }
                }
            }
        }

        return if (contentParts.isEmpty()) text else contentParts
    }

    private fun resolveImageMediaType(attachment: Attachment, base64: String): String =
        attachment.payloadMimeType
            ?: if (base64.startsWith("/9j/")) "image/jpeg"
            else if (base64.startsWith("iVBOR")) "image/png"
            else if (attachment.mimeType.startsWith("image/", ignoreCase = true)) attachment.mimeType
            else "image/jpeg"

    /** 估算单条消息（正文 + 附件文本/图片）的 Token 占用。 */
    fun estimateMessageTokens(message: Message, context: Context? = null): Int {
        val baseTokens = TokenEstimationHelper.estimateTokenCount(message.content) + 24
        if (message.attachments.isNullOrBlank()) return baseTokens
        return baseTokens + estimateAttachmentsTokens(parseMessageAttachments(message), context)
    }

    fun estimateAttachmentsTokens(attachments: List<Attachment>, context: Context? = null): Int {
        if (attachments.isEmpty()) return 0
        var total = 0
        for (att in attachments) {
            val resolvedText = AttachmentStorage.resolveTextContent(att, context)
            if (!resolvedText.isNullOrBlank()) {
                total += TokenEstimationHelper.estimateTokenCount(resolvedText) + 16
            }
            val hasVisionImage = FileUtils.isImage(att.mimeType, att.name) &&
                (!att.base64Data.isNullOrBlank() || (resolvedText.isNullOrBlank() && !att.localFilePath.isNullOrBlank()))
            if (hasVisionImage) {
                total += ESTIMATED_IMAGE_TOKENS
            }
            val renderedPages = att.renderedPageImagePaths?.size ?: 0
            if (renderedPages > 0) {
                total += ESTIMATED_IMAGE_TOKENS * renderedPages
            }
        }
        return total
    }

    /** 供滚动摘要转写使用：包含正文与附件文本（图片保留名称标记），避免压缩丢失上传文件内容。 */
    fun formatSummaryTranscriptMessage(message: Message, context: Context? = null): String {
        val attachments = parseMessageAttachments(message)
        if (attachments.isEmpty()) return message.content
        return formatCombinedUserText(
            text = message.content,
            attachments = attachments,
            includeImagePlaceholders = true,
            nonVisionHint = false,
            context = context
        )
    }

    /** 前缀缓存诊断用确定性指纹文本（避免对大图片 Base64 做冗余拷贝）。 */
    fun historyDiagText(compactedText: String, attachments: List<Attachment>, context: Context? = null): String {
        if (attachments.isEmpty()) return compactedText
        val summary = attachments.joinToString("|") { att ->
            val textLen = AttachmentStorage.resolveTextContent(att, context)?.length ?: 0
            "${att.name}:${att.size}:$textLen:${att.base64Data?.length ?: 0}:${att.textFilePath.orEmpty()}:${att.renderedPageImagePaths?.size ?: 0}"
        }
        return "$compactedText\u001D[attachments:$summary]"
    }
}
