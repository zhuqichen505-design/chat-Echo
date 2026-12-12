package com.aiassistant.utils

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.core.net.toUri
import com.aiassistant.AiAssistantApp
import com.aiassistant.domain.model.Attachment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * 附件本地持久化与透明内容解析器：
 * - 将原始上传文件保存在应用私有目录 `filesDir/attachments/`，确保重启后仍可离线预览与调起系统应用打开；
 * - 当长文本（如大代码文件、长篇 PDF / Office 文档）或多图序列化后接近 Android SQLite CursorWindow（2 MB）
 *   行上限时，自动外置到 `textFilePath` / `localFilePath`，彻底杜绝 `SQLiteBlobTooBigException`；
 * - 对旧版仅含内联 `textContent` / `base64Data` 的历史消息保持 100% 向后兼容。
 */
object AttachmentStorage {

    private const val ATTACHMENTS_DIR = "attachments"
    private const val PREVIEW_CACHE_DIR = "attachment_preview"
    private const val MAX_PREVIEW_CACHE_FILES = 24

    /** 单附件最大允许原始体积（50 MB，防止意外选中超大视频导致 OOM） */
    const val MAX_ATTACHMENT_FILE_BYTES = 50L * 1024 * 1024

    /** 单附件允许直接内联存入 SQLite JSON 的文本字符数上限；超出自动外置至 textFilePath */
    const val MAX_INLINE_TEXT_CHARS = 120_000

    /** 单条消息 attachments JSON 总字符数安全上限（远低于 Android 2 MB CursorWindow） */
    const val MAX_INLINE_ROW_JSON_CHARS = 700_000

    private val gson = Gson()
    private val attachmentListType = TypeToken.getParameterized(List::class.java, Attachment::class.java).type

    private fun appContext(context: Context? = null): Context? =
        context ?: runCatching { AiAssistantApp.instance }.getOrNull()

    private fun attachmentsDir(context: Context): File =
        File(context.filesDir, ATTACHMENTS_DIR).apply { if (!exists()) mkdirs() }

    private fun previewCacheDir(context: Context): File =
        File(context.cacheDir, PREVIEW_CACHE_DIR).apply { if (!exists()) mkdirs() }

    internal fun sanitizeFileName(rawName: String): String {
        val cleaned = rawName.trim()
            .replace(Regex("""[\\/:*?"<>|\r\n\t]+"""), "_")
            .trim('.', ' ')
        if (cleaned.isBlank()) return "attachment"
        return if (cleaned.length <= 80) cleaned else {
            val ext = cleaned.substringAfterLast('.', "").take(12)
            val base = cleaned.substringBeforeLast('.').take(64)
            if (ext.isNotBlank() && cleaned.contains('.')) "$base.$ext" else cleaned.take(80)
        }
    }

    /** 将 SAF Uri 内容有界拷贝到私有附件目录，返回相对 `filesDir` 的路径。 */
    fun saveLocalFileFromUri(
        context: Context,
        uri: Uri,
        fileName: String,
        maxBytes: Long = MAX_ATTACHMENT_FILE_BYTES
    ): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                saveLocalFileFromStream(context, input, fileName, maxBytes)
            }
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** 将输入流有界保存到私有附件目录，返回相对 `filesDir` 的路径。 */
    fun saveLocalFileFromStream(
        context: Context,
        input: InputStream,
        fileName: String,
        maxBytes: Long = MAX_ATTACHMENT_FILE_BYTES
    ): String {
        val dir = attachmentsDir(context)
        val safeName = sanitizeFileName(fileName)
        val storedName = "${UUID.randomUUID().toString().replace("-", "").take(16)}_$safeName"
        val target = File(dir, storedName)
        val temp = File(dir, "$storedName.tmp")
        var total = 0L
        try {
            temp.outputStream().use { out ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalArgumentException("单个附件不能超过 ${maxBytes / (1024 * 1024)} MB")
                    }
                    out.write(buf, 0, read)
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return "$ATTACHMENTS_DIR/$storedName"
        } catch (e: Exception) {
            temp.delete()
            target.delete()
            throw e
        }
    }

    /** 将超长提取文本写入私有附件目录，返回相对 `filesDir` 的路径。 */
    fun saveTextFile(context: Context, text: String, baseFileName: String): String? {
        return try {
            val dir = attachmentsDir(context)
            val safeBase = sanitizeFileName(baseFileName).substringBeforeLast('.').ifBlank { "text" }
            val storedName = "${UUID.randomUUID().toString().replace("-", "").take(16)}_${safeBase}_content.txt"
            val target = File(dir, storedName)
            val temp = File(dir, "$storedName.tmp")
            try {
                temp.writeText(text, Charsets.UTF_8)
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            } catch (e: Exception) {
                temp.delete()
                target.delete()
                throw e
            }
            "$ATTACHMENTS_DIR/$storedName"
        } catch (_: Exception) {
            null
        }
    }

    /** 解析存储路径，无论相对路径还是绝对路径，均严格限制在 `filesDir/attachments/` 目录内，防止任意私有文件读取。 */
    private fun resolveStoredFile(path: String?, context: Context? = null): File? {
        val clean = path?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val ctx = appContext(context) ?: return null
        val allowedRoot = attachmentsDir(ctx)
        val allowedCanonical = runCatching { allowedRoot.canonicalPath }.getOrNull() ?: return null
        val candidate = File(clean).let { raw ->
            if (raw.isAbsolute) raw else File(ctx.filesDir, clean)
        }
        val candCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candCanonical.startsWith(allowedCanonical + File.separator)) return null
        return candidate.takeIf { it.isFile }
    }

    fun resolveLocalFile(attachment: Attachment, context: Context? = null): File? =
        resolveStoredFile(attachment.localFilePath, context)

    fun resolveTextFile(attachment: Attachment, context: Context? = null): File? =
        resolveStoredFile(attachment.textFilePath, context)

    /** 统一获取附件完整文本内容（优先读取外置全量文本文件，回退内联 textContent）。 */
    fun resolveTextContent(attachment: Attachment, context: Context? = null): String? {
        resolveTextFile(attachment, context)?.let { file ->
            val fromDisk = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            if (fromDisk != null) return fromDisk
        }
        return attachment.textContent
    }

    /** 统一获取视觉图片 Base64 载荷（优先内联 base64Data，若外置则按需从本地文件采样编码）。 */
    fun resolveImageBase64(attachment: Attachment, context: Context? = null): String? {
        attachment.base64Data?.takeIf { it.isNotBlank() }?.let { return it }
        if (!FileUtils.isImage(attachment.mimeType, attachment.name)) return null
        val local = resolveLocalFile(attachment, context) ?: return null
        return FileUtils.imageFileToBase64(local)
    }

    /** 按私有附件目录相对路径读取图片 Base64（用于扫描版 PDF 渲染页图片）。 */
    fun resolveStoredImageBase64(path: String?, context: Context? = null): String? {
        val file = resolveStoredFile(path, context) ?: return null
        return FileUtils.imageFileToBase64(file)
    }

    /** 判断附件是否具有可用于模型发送或预览的有效内容。 */
    fun hasUsablePayload(attachment: Attachment): Boolean =
        !attachment.base64Data.isNullOrBlank() ||
            !attachment.textContent.isNullOrBlank() ||
            !attachment.textFilePath.isNullOrBlank() ||
            !attachment.localFilePath.isNullOrBlank() ||
            !attachment.renderedPageImagePaths.isNullOrEmpty()

    /**
     * 落库前保障：确保整条消息的 `attachments` JSON 远低于 Android 2 MB CursorWindow 上限。
     * 若内联文本或图片 Base64 总长超出安全阈值，自动将大字段外置到 `filesDir/attachments/`。
     */
    fun ensureSqliteSafeForPersistence(
        context: Context?,
        attachments: List<Attachment>,
        maxRowChars: Int = MAX_INLINE_ROW_JSON_CHARS
    ): List<Attachment> {
        if (attachments.isEmpty()) return attachments
        val ctx = appContext(context) ?: return attachments
        var current = attachments.map { att ->
            val inlineText = att.textContent
            if (inlineText != null && inlineText.length > MAX_INLINE_TEXT_CHARS && att.textFilePath.isNullOrBlank()) {
                val savedPath = saveTextFile(ctx, inlineText, att.name)
                if (savedPath != null) att.copy(textContent = null, textFilePath = savedPath) else att
            } else {
                att
            }
        }
        if (gson.toJson(current).length <= maxRowChars) return current

        // 若多附件叠加仍偏大，继续将剩余内联文本与非必要内联 Base64 外置
        current = current.map { att ->
            var updated = att
            val inlineText = updated.textContent
            if (!inlineText.isNullOrBlank() && updated.textFilePath.isNullOrBlank()) {
                val savedPath = saveTextFile(ctx, inlineText, updated.name)
                if (savedPath != null) {
                    updated = updated.copy(textContent = null, textFilePath = savedPath)
                }
            }
            if (!updated.base64Data.isNullOrBlank()) {
                val localPath = updated.localFilePath ?: runCatching {
                    val bytes = Base64.decode(updated.base64Data, Base64.DEFAULT)
                    saveLocalFileFromStream(ctx, bytes.inputStream(), updated.name)
                }.getOrNull()
                if (localPath != null) {
                    updated = updated.copy(base64Data = null, localFilePath = localPath)
                }
            }
            updated
        }
        return current
    }

    /**
     * 为预览或系统 `ACTION_VIEW` 准备实体文件：
     * 1. 优先返回已持久化的 `localFilePath`；
     * 2. 旧版历史附件若有 `base64Data`，解码写入 `cacheDir/attachment_preview/`；
     * 3. 尝试从原始 `uri` 拷贝（若系统仍保留读取权限）；
     * 4. 纯文本附件（无原始文件时）导出文本内容到缓存文件供外部应用查看。
     */
    fun materializeForPreview(context: Context, attachment: Attachment): File? {
        resolveLocalFile(attachment, context)?.let { return it }

        val cacheDir = previewCacheDir(context)
        trimPreviewCache(cacheDir)
        val safeName = sanitizeFileName(attachment.name)
        val key = "${attachment.name}_${attachment.size}_${attachment.uri.hashCode()}".hashCode().toUInt().toString(16)
        val target = File(cacheDir, "${key}_$safeName")
        if (target.isFile && target.length() > 0L) return target

        // 旧版 base64Data 回退
        attachment.base64Data?.takeIf { it.isNotBlank() }?.let { b64 ->
            val decoded = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
            if (decoded != null && decoded.isNotEmpty()) {
                runCatching { target.writeBytes(decoded) }
                if (target.isFile) return target
            }
        }

        // 原始 Uri 回退（仅允许安全 content:// Uri 且有界拷贝，禁止 file:// 越权读取与无限写入）
        if (attachment.uri.isNotBlank()) {
            val parsedUri = runCatching { attachment.uri.toUri() }.getOrNull()
            val isSafeContentUri = parsedUri?.scheme.equals("content", ignoreCase = true)
            val copied = if (isSafeContentUri && parsedUri != null) {
                runCatching {
                    var total = 0L
                    context.contentResolver.openInputStream(parsedUri)?.use { input ->
                        target.outputStream().use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read < 0) break
                                total += read
                                if (total > MAX_ATTACHMENT_FILE_BYTES) {
                                    throw IllegalArgumentException("附件体积超限")
                                }
                                out.write(buf, 0, read)
                            }
                        }
                    }
                    target.isFile && target.length() > 0L
                }.getOrElse {
                    runCatching { target.delete() }
                    false
                }
            } else {
                false
            }
            if (copied) return target
        }

        // 纯文本内容回退
        val text = resolveTextContent(attachment, context)
        if (!text.isNullOrBlank()) {
            val txtTarget = if (safeName.contains('.')) target else File(cacheDir, "${key}_${safeName}.txt")
            runCatching { txtTarget.writeText(text, Charsets.UTF_8) }
            if (txtTarget.isFile) return txtTarget
        }

        return null
    }

    private fun trimPreviewCache(cacheDir: File) {
        val files = cacheDir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= MAX_PREVIEW_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_PREVIEW_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    /** 清理不可信导入 JSON 中的本地路径与非 content Uri，阻断路径遍历与本地文件外泄。 */
    fun sanitizeImportedAttachmentsJson(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val parsed = parseAttachments(raw)
        if (parsed.isEmpty()) return null
        val sanitized = parsed.map { att ->
            val safeUri = att.uri.trim().takeIf { it.startsWith("content://", ignoreCase = true) }.orEmpty()
            att.copy(
                uri = safeUri,
                localFilePath = null,
                textFilePath = null,
                renderedPageImagePaths = null
            )
        }
        return gson.toJson(sanitized)
    }

    /** 删除指定附件列表对应的私有持久化文件（仅限 `filesDir/attachments/` 目录内）。 */
    fun deleteStoredFiles(context: Context?, attachments: Collection<Attachment>) {
        if (attachments.isEmpty()) return
        val ctx = appContext(context) ?: return
        attachments.forEach { att ->
            resolveLocalFile(att, ctx)?.let { runCatching { it.delete() } }
            resolveTextFile(att, ctx)?.let { runCatching { it.delete() } }
            att.renderedPageImagePaths?.forEach { pagePath ->
                resolveStoredFile(pagePath, ctx)?.let { runCatching { it.delete() } }
            }
        }
    }

    /** 删除消息列表关联的所有私有持久化附件文件。 */
    fun deleteStoredFilesForMessages(context: Context?, messages: Collection<com.aiassistant.domain.model.Message>) {
        if (messages.isEmpty()) return
        val allAttachments = messages.flatMap { parseAttachments(it.attachments) }
        deleteStoredFiles(context, allAttachments)
    }

    fun parseAttachments(raw: String?): List<Attachment> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            gson.fromJson<List<Attachment?>>(raw, attachmentListType)
                ?.filterNotNull()
                ?.filter { it.name.isNotBlank() }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** 严格解析（用于重新生成前校验）：损坏 JSON 或无任何可读字段时抛异常。 */
    fun parseAttachmentsStrict(raw: String?): List<Attachment> {
        if (raw.isNullOrBlank()) return emptyList()
        val parsed = requireNotNull(gson.fromJson(raw, Array<Attachment?>::class.java))
        return parsed.map { attachment ->
            requireNotNull(attachment).also {
                require(it.name.isNotBlank() && it.mimeType.isNotBlank())
                require(hasUsablePayload(it))
            }
        }
    }
}
