package com.aiassistant.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import com.aiassistant.domain.model.Attachment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

object FileUtils {

    /** 扫描版 PDF 渲染为视觉图片发送给多模态模型时的单文件最大页数上限（控制 Token 与内存）。 */
    const val MAX_SCANNED_PDF_VISION_PAGES = 10

    // 获取文件名
    fun getFileName(context: Context, uri: Uri): String {
        var fileName = "unknown"
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    val value = cursor.getString(nameIndex)
                    if (!value.isNullOrBlank()) fileName = value
                }
            }
        }
        return fileName
    }

    // 获取文件大小
    fun getFileSize(context: Context, uri: Uri): Long {
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst() && sizeIndex >= 0) {
                size = cursor.getLong(sizeIndex)
            }
        }
        return size
    }

    // 获取MIME类型
    fun getMimeType(context: Context, uri: Uri): String {
        return getMimeType(context, uri, getFileName(context, uri))
    }

    fun getMimeType(context: Context, uri: Uri, fileName: String): String {
        val resolverType = context.contentResolver.getType(uri)
        if (!resolverType.isNullOrBlank() && resolverType != "application/octet-stream") {
            return resolverType
        }

        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val explicitMime = when (extension) {
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "ppt" -> "application/vnd.ms-powerpoint"
            "doc" -> "application/msword"
            "xls" -> "application/vnd.ms-excel"
            "pdf" -> "application/pdf"
            "md", "markdown" -> "text/markdown"
            "json", "jsonl", "ndjson" -> "application/json"
            "yaml", "yml" -> "application/yaml"
            else -> null
        }
        return explicitMime
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            ?: resolverType
            ?: "application/octet-stream"
    }

    // 检查是否是图片
    fun isImage(mimeType: String): Boolean {
        return mimeType.startsWith("image/", ignoreCase = true)
    }

    fun isImage(mimeType: String, fileName: String): Boolean {
        val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".heic", ".heif")
        return isImage(mimeType) || imageExtensions.any { fileName.endsWith(it, ignoreCase = true) }
    }

    // 检查是否是文本/代码文件
    fun isTextFile(mimeType: String, fileName: String): Boolean {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val textMimeTypes = listOf(
            "text/",
            "application/json",
            "application/xml",
            "application/javascript",
            "application/x-javascript",
            "application/typescript",
            "application/x-yaml",
            "application/yaml",
            "application/csv",
            "application/sql",
            "application/x-sh",
            "application/toml"
        )
        val textExtensions = listOf(
            ".txt", ".md", ".markdown", ".rst", ".tex",
            ".json", ".jsonl", ".ndjson", ".xml", ".csv", ".tsv", ".yaml", ".yml",
            ".js", ".mjs", ".cjs", ".jsx", ".ts", ".tsx", ".vue", ".svelte",
            ".py", ".pyi", ".java", ".kt", ".kts", ".gradle", ".groovy", ".scala",
            ".swift", ".m", ".mm", ".c", ".cpp", ".cc", ".cxx", ".h", ".hpp", ".hh",
            ".cs", ".fs", ".go", ".rs", ".rb", ".php", ".pl", ".lua", ".r", ".dart", ".zig", ".nim",
            ".html", ".htm", ".xhtml", ".css", ".scss", ".sass", ".less", ".svg",
            ".sql", ".proto", ".graphql", ".gql", ".prisma",
            ".sh", ".bash", ".zsh", ".fish", ".bat", ".cmd", ".ps1", ".psm1",
            ".toml", ".ini", ".cfg", ".conf", ".properties", ".plist",
            ".log", ".env", ".gitignore", ".dockerignore", ".editorconfig",
            ".cmake", ".mk", ".diff", ".patch"
        )
        val baseName = fileName.substringAfterLast('/').substringAfterLast('\\').lowercase(Locale.ROOT)
        val knownPlainNames = setOf("makefile", "dockerfile", "readme", "license", "changelog", "cmakelists.txt")
        return textMimeTypes.any { lowerMime.startsWith(it) } ||
            textExtensions.any { fileName.endsWith(it, ignoreCase = true) } ||
            baseName in knownPlainNames
    }

    // 检查是否是PDF
    fun isPdf(mimeType: String): Boolean {
        return mimeType.equals("application/pdf", ignoreCase = true)
    }

    fun isPdf(mimeType: String, fileName: String): Boolean {
        return isPdf(mimeType) || fileName.endsWith(".pdf", ignoreCase = true)
    }

    // 检查是否是可解析的 Office 文档（.docx / .xlsx / .pptx / .ppt）
    fun isSupportedOfficeDocument(mimeType: String, fileName: String): Boolean {
        return DocumentContentExtractor.isSupportedOfficeDocument(mimeType, fileName)
    }

    // 检查是否是文档
    fun isDocument(mimeType: String): Boolean {
        val lower = mimeType.lowercase(Locale.ROOT)
        return lower.startsWith("application/msword") ||
            lower.startsWith("application/vnd.openxmlformats") ||
            lower.startsWith("application/vnd.ms-")
    }

    fun isDocument(mimeType: String, fileName: String): Boolean {
        return isDocument(mimeType) ||
            isSupportedOfficeDocument(mimeType, fileName) ||
            fileName.endsWith(".doc", ignoreCase = true) ||
            fileName.endsWith(".xls", ignoreCase = true)
    }

    suspend fun prepareAttachment(
        context: Context,
        uri: Uri,
        modelName: String,
        supportsImageInputOverride: Boolean? = null,
        onProgress: ((String) -> Unit)? = null
    ): Attachment? = withContext(Dispatchers.IO) {
        try {
            val name = getFileName(context, uri)
            val mimeType = getMimeType(context, uri, name)
            val queriedSize = getFileSize(context, uri)
            require(queriedSize <= AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES) {
                "单个附件不能超过 ${AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES / (1024 * 1024)} MB"
            }

            // 先落地一份私有副本，保证重启后预览、系统应用打开与大文件外置均稳定可用
            val localFilePath = AttachmentStorage.saveLocalFileFromUri(
                context = context,
                uri = uri,
                fileName = name,
                maxBytes = AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES
            )
            val localFile = localFilePath?.let { AttachmentStorage.resolveLocalFile(Attachment(uri.toString(), name, mimeType, localFilePath = it), context) }
            val size = localFile?.length()?.takeIf { it > 0L } ?: queriedSize

            val image = isImage(mimeType, name)
            val modelSupportsImages = supportsImageInputOverride ?: supportsImageInput(modelName)

            when {
                image && !modelSupportsImages -> {
                    Attachment(
                        uri = uri.toString(),
                        name = name,
                        mimeType = mimeType,
                        size = size,
                        processingNote = "当前模型不支持视觉输入，请切换视觉模型",
                        localFilePath = localFilePath
                    )
                }
                image -> {
                    val base64 = localFile?.let { imageFileToBase64(it) } ?: imageToBase64(context, uri)
                    if (base64 != null) {
                        Attachment(
                            uri = uri.toString(),
                            name = name,
                            mimeType = mimeType,
                            size = size,
                            base64Data = base64,
                            processingNote = "图片已压缩",
                            payloadMimeType = "image/jpeg",
                            localFilePath = localFilePath
                        )
                    } else {
                        Attachment(
                            uri = uri.toString(),
                            name = name,
                            mimeType = mimeType,
                            size = size,
                            processingNote = "图片读取失败",
                            localFilePath = localFilePath
                        )
                    }
                }
                isPdf(mimeType, name) -> {
                    onProgress?.invoke("正在解析 PDF：$name...")
                    val pdfOutcome = extractFullPdfContent(
                        context = context,
                        localFile = localFile,
                        uri = uri,
                        pdfFileName = name,
                        allowVisionPages = modelSupportsImages,
                        onProgress = onProgress
                    )
                    val fullText = when {
                        !pdfOutcome.text.isNullOrBlank() -> "[PDF 文本提取：$name]\n${pdfOutcome.text}"
                        pdfOutcome.renderedPageImagePaths.isNotEmpty() -> {
                            val totalNote = if (pdfOutcome.totalPages > pdfOutcome.renderedPageImagePaths.size) {
                                "（共 ${pdfOutcome.totalPages} 页，已附前 ${pdfOutcome.renderedPageImagePaths.size} 页扫描图像）"
                            } else {
                                "（共 ${pdfOutcome.renderedPageImagePaths.size} 页扫描图像）"
                            }
                            "[扫描版 PDF：$name]$totalNote"
                        }
                        pdfOutcome.scannedPageCount > 0 -> {
                            "[扫描版 PDF：$name]\n未检测到内嵌文字（共 ${pdfOutcome.scannedPageCount} 页扫描页）。当前模型不支持视觉输入，请切换支持视觉的多模态模型后重新发送。"
                        }
                        else -> getFileSummary(context, uri, mimeType, name)
                    }
                    val note = when {
                        !pdfOutcome.text.isNullOrBlank() && pdfOutcome.renderedPageImagePaths.isNotEmpty() -> {
                            "PDF已解析+转图（共 ${pdfOutcome.totalPages} 页，含 ${pdfOutcome.renderedPageImagePaths.size} 页扫描图）"
                        }
                        pdfOutcome.renderedPageImagePaths.isNotEmpty() -> {
                            if (pdfOutcome.totalPages > pdfOutcome.renderedPageImagePaths.size) {
                                "扫描版 PDF（已转 ${pdfOutcome.renderedPageImagePaths.size}/${pdfOutcome.totalPages} 页图片）"
                            } else {
                                "扫描版 PDF（已转 ${pdfOutcome.renderedPageImagePaths.size} 页图片）"
                            }
                        }
                        !pdfOutcome.text.isNullOrBlank() && pdfOutcome.scannedPageCount > 0 -> {
                            "PDF已解析（另含 ${pdfOutcome.scannedPageCount} 页扫描页，需视觉模型）"
                        }
                        !pdfOutcome.text.isNullOrBlank() && pdfOutcome.totalPages > 0 -> {
                            "PDF已解析（共 ${pdfOutcome.totalPages} 页）"
                        }
                        !pdfOutcome.text.isNullOrBlank() -> "PDF已解析"
                        pdfOutcome.scannedPageCount > 0 -> "扫描版 PDF（无内嵌文字，请切换视觉模型）"
                        else -> "PDF已附加"
                    }
                    withPersistedText(
                        context = context,
                        base = Attachment(
                            uri = uri.toString(),
                            name = name,
                            mimeType = mimeType,
                            size = size,
                            processingNote = note,
                            localFilePath = localFilePath,
                            renderedPageImagePaths = pdfOutcome.renderedPageImagePaths.ifEmpty { null }
                        ),
                        fullText = fullText
                    )
                }
                isSupportedOfficeDocument(mimeType, name) -> {
                    onProgress?.invoke("正在解析文档：$name...")
                    val extracted = if (localFile != null) {
                        DocumentContentExtractor.extractFromFile(localFile, name, mimeType)
                    } else {
                        val rawBytes = context.contentResolver.openInputStream(uri)?.use {
                            BoundedInput.bytes(it, AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES.toInt())
                        }
                        if (rawBytes != null) {
                            DocumentContentExtractor.extractFromBytes(rawBytes, name, mimeType)
                        } else {
                            DocumentContentExtractor.ExtractionResult(null, "文档读取失败")
                        }
                    }
                    val fullText = extracted.text?.takeIf { it.isNotBlank() }
                        ?: getFileSummary(context, uri, mimeType, name)
                    withPersistedText(
                        context = context,
                        base = Attachment(
                            uri = uri.toString(),
                            name = name,
                            mimeType = mimeType,
                            size = size,
                            processingNote = extracted.processingNote,
                            localFilePath = localFilePath
                        ),
                        fullText = fullText
                    )
                }
                isTextFile(mimeType, name) -> {
                    onProgress?.invoke("正在读取文本：$name...")
                    val text = (localFile?.let { readTextFromFile(it) } ?: readTextFile(context, uri))
                    val base = Attachment(
                        uri = uri.toString(),
                        name = name,
                        mimeType = mimeType,
                        size = size,
                        processingNote = if (text != null) "文本已读取" else "文本读取失败",
                        localFilePath = localFilePath
                    )
                    if (text != null) withPersistedText(context, base, text) else base
                }
                else -> {
                    Attachment(
                        uri = uri.toString(),
                        name = name,
                        mimeType = mimeType,
                        size = size,
                        textContent = getFileSummary(context, uri, mimeType, name),
                        processingNote = "已附加文件",
                        localFilePath = localFilePath
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun withPersistedText(context: Context, base: Attachment, fullText: String): Attachment {
        return if (fullText.length > AttachmentStorage.MAX_INLINE_TEXT_CHARS) {
            val textPath = AttachmentStorage.saveTextFile(context, fullText, base.name)
            if (textPath != null) {
                base.copy(textContent = null, textFilePath = textPath)
            } else {
                base.copy(textContent = fullText)
            }
        } else {
            base.copy(textContent = fullText, textFilePath = null)
        }
    }

    private data class PdfFullContentResult(
        val text: String?,
        val totalPages: Int,
        val scannedPageCount: Int,
        val renderedPageImagePaths: List<String>
    )

    private suspend fun extractFullPdfContent(
        context: Context,
        localFile: File?,
        uri: Uri,
        pdfFileName: String,
        allowVisionPages: Boolean,
        onProgress: ((String) -> Unit)?
    ): PdfFullContentResult {
        val embedded = if (localFile != null) {
            PdfTextExtractor.extractFromFile(localFile)
        } else {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    BoundedInput.bytes(it, AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES.toInt())
                }
            }.getOrNull()
            if (bytes != null) PdfTextExtractor.extractFromBytes(bytes)
            else PdfTextExtractor.PdfExtractionResult(0, emptyMap(), emptyList())
        }

        val pageMap = linkedMapOf<Int, String>()
        pageMap.putAll(embedded.pageTexts)
        var totalPages = embedded.totalPages
        var scannedPageCount = embedded.pagesNeedingOcr.size
        var renderedPaths = emptyList<String>()

        // 对于无内嵌文字的扫描页：视觉模型按上限渲染页面为 JPEG 图片直传给模型识别；纯文本模型明确标注扫描页。
        val needsVisualFallback = embedded.totalPages == 0 || embedded.pagesNeedingOcr.isNotEmpty()
        if (needsVisualFallback) {
            val targetPages = if (embedded.totalPages == 0) null else embedded.pagesNeedingOcr.toSet()
            if (allowVisionPages) {
                val rendered = renderPdfPagesToImages(
                    context = context,
                    localFile = localFile,
                    uri = uri,
                    pdfFileName = pdfFileName,
                    onlyPageIndices = targetPages,
                    maxPages = MAX_SCANNED_PDF_VISION_PAGES,
                    onProgress = onProgress
                )
                if (rendered.totalPages > totalPages) totalPages = rendered.totalPages
                if (embedded.totalPages == 0) scannedPageCount = rendered.totalPages
                renderedPaths = rendered.imagePaths
            } else if (embedded.totalPages == 0) {
                val counted = readPdfPageCount(context, localFile, uri)
                if (counted > 0) {
                    totalPages = counted
                    scannedPageCount = counted
                }
            }
        }

        val sb = StringBuilder()
        pageMap.keys.sorted().forEach { idx ->
            val pageText = pageMap[idx]?.trim().orEmpty()
            if (pageText.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append("\n\n")
                sb.append("第${idx + 1}页:\n").append(pageText)
            }
        }
        return PdfFullContentResult(
            text = sb.toString().ifBlank { null },
            totalPages = maxOf(totalPages, (pageMap.keys.maxOrNull() ?: -1) + 1),
            scannedPageCount = scannedPageCount,
            renderedPageImagePaths = renderedPaths
        )
    }

    private data class PdfRenderedPagesResult(
        val totalPages: Int,
        val imagePaths: List<String>
    )

    private fun readPdfPageCount(context: Context, localFile: File?, uri: Uri): Int {
        var descriptor: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            descriptor = if (localFile != null && localFile.isFile) {
                ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
            } else {
                context.contentResolver.openFileDescriptor(uri, "r")
            } ?: return 0
            renderer = PdfRenderer(descriptor)
            renderer.pageCount
        } catch (_: Exception) {
            0
        } finally {
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
        }
    }

    private suspend fun renderPdfPagesToImages(
        context: Context,
        localFile: File?,
        uri: Uri,
        pdfFileName: String,
        onlyPageIndices: Set<Int>?,
        maxPages: Int = MAX_SCANNED_PDF_VISION_PAGES,
        onProgress: ((String) -> Unit)? = null
    ): PdfRenderedPagesResult = withContext(Dispatchers.IO) {
        var descriptor: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            descriptor = if (localFile != null && localFile.isFile) {
                ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
            } else {
                context.contentResolver.openFileDescriptor(uri, "r")
            } ?: return@withContext PdfRenderedPagesResult(0, emptyList())

            renderer = PdfRenderer(descriptor)
            val totalPages = renderer.pageCount
            val candidateIndices = (0 until totalPages).filter { onlyPageIndices == null || it in onlyPageIndices }
            val chosen = candidateIndices.take(maxPages)
            val savedPaths = mutableListOf<String>()
            val baseName = pdfFileName.substringBeforeLast('.').ifBlank { "pdf" }

            chosen.forEachIndexed { pos, pageIdx ->
                currentCoroutineContext().ensureActive()
                onProgress?.invoke("正在渲染扫描版 PDF 第 ${pos + 1}/${chosen.size} 页...")
                renderer.openPage(pageIdx).use { page ->
                    val scale = minOf(2.0, 1280.0 / maxOf(page.width, page.height).coerceAtLeast(1))
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val jpgBytes = try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        ByteArrayOutputStream().use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                            out.toByteArray()
                        }
                    } finally {
                        bitmap.recycle()
                    }
                    if (jpgBytes.isNotEmpty()) {
                        val path = AttachmentStorage.saveLocalFileFromStream(
                            context = context,
                            input = jpgBytes.inputStream(),
                            fileName = "${baseName}_page_${pageIdx + 1}.jpg"
                        )
                        savedPaths += path
                    }
                }
            }
            PdfRenderedPagesResult(totalPages, savedPaths)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            PdfRenderedPagesResult(0, emptyList())
        } finally {
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
        }
    }

    fun supportsImageInput(modelName: String): Boolean {
        val name = modelName.lowercase()
        if (name.isBlank()) return false

        // DeepSeek V4：flash 支持视觉；pro / 历史 reasoner/r1 不支持
        if (name.contains("deepseek")) {
            if (name.contains("deepseek-v4-pro") || name.contains("deepseek-reasoner") ||
                name.contains("deepseek-r1") || name == "deepseek-chat"
            ) {
                return false
            }
            return name.contains("flash") || name.contains("vision") || name.contains("vl")
        }

        val visionSignals = listOf(
            "vision",
            "vl",
            "gpt-4o",
            "gpt-4.1",
            "gpt-5",
            "gpt-6",
            "astra",
            "gemini",
            "claude-3",
            "claude-4",
            "claude-5",
            "qwen2-vl",
            "qwen-vl",
            "glm-4v",
            "llava",
            "pixtral"
        )
        return visionSignals.any { name.contains(it) }
    }

    // 将图片转换为Base64
    fun imageToBase64(context: Context, uri: Uri, maxWidth: Int = 1024, maxHeight: Int = 1024): String? {
        return try {
            val bitmap = decodeSampled(context, uri, maxWidth, maxHeight) ?: return null
            bitmapToBase64(bitmap, maxWidth, maxHeight)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun imageFileToBase64(file: File, maxWidth: Int = 1024, maxHeight: Int = 1024): String? {
        return try {
            val bitmap = decodeSampledFromFile(file, maxWidth, maxHeight) ?: return null
            bitmapToBase64(bitmap, maxWidth, maxHeight)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): String {
        var scaledBitmap: Bitmap? = null
        try {
            scaledBitmap = scaleBitmap(bitmap, maxWidth, maxHeight)
            val byteArrayOutputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, byteArrayOutputStream)
            val byteArray = byteArrayOutputStream.toByteArray()
            return Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } finally {
            if (scaledBitmap != null && scaledBitmap !== bitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    // 缩放图片
    private fun scaleBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxWidth && height <= maxHeight) {
            return bitmap
        }

        val ratio = minOf(maxWidth.toFloat() / width, maxHeight.toFloat() / height)
        val newWidth = (width * ratio).toInt().coerceAtLeast(1)
        val newHeight = (height * ratio).toInt().coerceAtLeast(1)

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /** 自动识别 UTF-8 / UTF-16 BOM 与常见 GB18030 编码，避免中文文本乱码。 */
    internal fun decodeTextBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        }.getOrNull()
        if (utf8 != null) return utf8
        val gb = runCatching { Charset.forName("GB18030") }.getOrNull()
        return if (gb != null) String(bytes, gb) else String(bytes, Charsets.UTF_8)
    }

    // 读取完整文本文件内容（取消原 50,000 字符截断上限，按原始文件体积上限保护防 OOM）
    fun readTextFile(context: Context, uri: Uri, maxChars: Int = Int.MAX_VALUE): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                BoundedInput.bytes(input, AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES.toInt())
            } ?: return null
            val full = decodeTextBytes(bytes)
            if (maxChars == Int.MAX_VALUE || full.length <= maxChars) full
            else full.substring(0, maxChars) + "\n[内容已截断，完整内容过长]"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun readTextFromFile(file: File, maxChars: Int = Int.MAX_VALUE): String? {
        return try {
            if (!file.isFile) return null
            require(file.length() <= AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES) {
                "文本文件超过 ${AttachmentStorage.MAX_ATTACHMENT_FILE_BYTES / (1024 * 1024)} MB 限制"
            }
            val full = decodeTextBytes(file.readBytes())
            if (maxChars == Int.MAX_VALUE || full.length <= maxChars) full
            else full.substring(0, maxChars) + "\n[内容已截断，完整内容过长]"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 读取文件为Base64（用于二进制文件兼容路径）
    fun readFileAsBase64(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val byteArray = inputStream?.use { BoundedInput.bytes(it) }
            if (byteArray != null) {
                Base64.encodeToString(byteArray, Base64.NO_WRAP)
            } else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun decodeSampled(context: Context, uri: Uri, maxWidth: Int, maxHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = BoundedInput.sampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
        }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    fun decodeSampledFromFile(file: File, maxWidth: Int, maxHeight: Int): Bitmap? {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = BoundedInput.sampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    // 格式化文件大小
    fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            size < 1024 * 1024 * 1024 -> "${String.format(Locale.ROOT, "%.1f", size / (1024 * 1024.0))} MB"
            else -> "${String.format(Locale.ROOT, "%.1f", size / (1024 * 1024 * 1024.0))} GB"
        }
    }

    // 获取文件摘要信息
    fun getFileSummary(context: Context, uri: Uri, mimeType: String, fileName: String): String {
        return when {
            isImage(mimeType, fileName) -> "图片文件: $fileName"
            isTextFile(mimeType, fileName) -> {
                val content = readTextFile(context, uri, 2000)
                if (content != null) {
                    "文本文件: $fileName\n内容预览:\n$content"
                } else {
                    "文本文件: $fileName（无法读取内容）"
                }
            }
            isPdf(mimeType, fileName) -> "PDF文件: $fileName"
            isDocument(mimeType, fileName) -> "文档文件: $fileName"
            else -> "文件: $fileName ($mimeType)"
        }
    }
}
