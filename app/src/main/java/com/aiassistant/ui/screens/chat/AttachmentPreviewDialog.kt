package com.aiassistant.ui.screens.chat

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.widget.Toast
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aiassistant.BuildConfig
import com.aiassistant.domain.model.Attachment
import com.aiassistant.ui.components.EchoDialogSize
import com.aiassistant.ui.components.EchoGlassButton
import com.aiassistant.ui.components.EchoGlassControlShape
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.EchoPrimaryButton
import com.aiassistant.ui.components.EchoSelectionContainer
import com.aiassistant.ui.components.MarkdownText
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.ui.components.echoShapeClick
import com.aiassistant.utils.AttachmentStorage
import com.aiassistant.utils.BoundedInput
import com.aiassistant.utils.DocumentContentExtractor
import com.aiassistant.utils.FileUtils
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal enum class AttachmentPreviewKind {
    IMAGE,
    PDF,
    TEXT_OR_DOC,
    OTHER
}

internal fun resolveAttachmentPreviewKind(attachment: Attachment): AttachmentPreviewKind = when {
    FileUtils.isImage(attachment.mimeType, attachment.name) -> AttachmentPreviewKind.IMAGE
    FileUtils.isPdf(attachment.mimeType, attachment.name) -> AttachmentPreviewKind.PDF
    FileUtils.isTextFile(attachment.mimeType, attachment.name) ||
        DocumentContentExtractor.isSupportedOfficeDocument(attachment.mimeType, attachment.name) ||
        !attachment.textContent.isNullOrBlank() ||
        !attachment.textFilePath.isNullOrBlank() -> AttachmentPreviewKind.TEXT_OR_DOC
    else -> AttachmentPreviewKind.OTHER
}

internal fun attachmentFileIcon(attachment: Attachment): ImageVector {
    val hasOcr = !attachment.ocrText.isNullOrBlank() || attachment.processingNote?.contains("OCR") == true
    val isImage = FileUtils.isImage(attachment.mimeType, attachment.name)
    return when {
        isImage && hasOcr -> Icons.Default.DocumentScanner
        isImage -> Icons.Default.Image
        FileUtils.isPdf(attachment.mimeType, attachment.name) -> Icons.Default.PictureAsPdf
        DocumentContentExtractor.isXlsx(attachment.mimeType, attachment.name) -> Icons.Default.TableChart
        DocumentContentExtractor.isPptx(attachment.mimeType, attachment.name) ||
            DocumentContentExtractor.isLegacyPpt(attachment.mimeType, attachment.name) -> Icons.Default.Slideshow
        DocumentContentExtractor.isDocx(attachment.mimeType, attachment.name) -> Icons.Default.Description
        isCodeFile(attachment.name) -> Icons.Default.Code
        FileUtils.isTextFile(attachment.mimeType, attachment.name) -> Icons.Default.Description
        else -> Icons.Default.AttachFile
    }
}

private fun isCodeFile(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ext in setOf(
        "kt", "kts", "java", "py", "js", "mjs", "cjs", "jsx", "ts", "tsx", "vue", "svelte",
        "c", "cpp", "cc", "h", "hpp", "cs", "go", "rs", "rb", "php", "swift", "dart", "lua",
        "json", "jsonl", "xml", "yaml", "yml", "toml", "ini", "sql", "sh", "bash", "ps1", "bat",
        "html", "htm", "css", "scss", "less", "gradle", "proto", "graphql", "diff", "patch"
    )
}

private fun supportsMarkdownPreview(attachment: Attachment): Boolean {
    val lower = attachment.name.lowercase(Locale.ROOT)
    return lower.endsWith(".md") ||
        lower.endsWith(".markdown") ||
        DocumentContentExtractor.isSupportedOfficeDocument(attachment.mimeType, attachment.name)
}

/** 将超长文本按行切分为轻量分块，保证数百万字符文档在 LazyColumn 中流畅滚动不卡顿。 */
internal fun chunkTextForPreview(
    text: String,
    maxLinesPerChunk: Int = 40,
    maxCharsPerChunk: Int = 3500
): List<String> {
    if (text.isEmpty()) return emptyList()
    val chunks = mutableListOf<String>()
    val current = StringBuilder()
    var lineCount = 0
    val lines = text.split('\n')
    for (line in lines) {
        if (line.length > maxCharsPerChunk) {
            if (current.isNotEmpty()) {
                chunks += current.toString()
                current.setLength(0)
                lineCount = 0
            }
            var offset = 0
            while (offset < line.length) {
                val end = minOf(offset + maxCharsPerChunk, line.length)
                chunks += line.substring(offset, end)
                offset = end
            }
            continue
        }
        val extra = if (current.isEmpty()) line.length else line.length + 1
        if (current.isNotEmpty() && (lineCount >= maxLinesPerChunk || current.length + extra > maxCharsPerChunk)) {
            chunks += current.toString()
            current.setLength(0)
            lineCount = 0
        }
        if (current.isNotEmpty()) current.append('\n')
        current.append(line)
        lineCount++
    }
    if (current.isNotEmpty()) {
        chunks += current.toString()
    }
    return chunks
}

private const val MAX_CLIPBOARD_SAFE_CHARS = 120_000
private const val MAX_MARKDOWN_RENDER_CHARS = 60_000

@Composable
internal fun AttachmentPreviewDialog(
    attachment: Attachment,
    hazeState: HazeState? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val glass = echoGlassPalette()
    val previewKind = remember(attachment) { resolveAttachmentPreviewKind(attachment) }

    var isLoading by remember(attachment) { mutableStateOf(true) }
    var resolvedText by remember(attachment) { mutableStateOf<String?>(null) }
    var previewBitmap by remember(attachment) { mutableStateOf<Bitmap?>(null) }
    var pdfFile by remember(attachment) { mutableStateOf<File?>(null) }
    var pdfPageCount by remember(attachment) { mutableIntStateOf(0) }
    var currentPdfPage by remember(attachment) { mutableIntStateOf(0) }
    var pdfPageBitmap by remember(attachment) { mutableStateOf<Bitmap?>(null) }
    var pdfPageLoading by remember(attachment) { mutableStateOf(false) }

    // 视图切换：图片(图片/OCR)、PDF(页面/提取文字)、Markdown/Office(排版/纯文本)
    var showAlternateTab by remember(attachment) { mutableStateOf(false) }

    DisposableEffect(attachment) {
        onDispose {
            // 不主动同步调用 Bitmap.recycle()，避免 Compose RenderThread 仍在绘制最后一帧时抛出
            // "Canvas: trying to use a recycled bitmap"；断开引用交由 GC 在硬件渲染完成后回收。
            previewBitmap = null
            pdfPageBitmap = null
        }
    }

    LaunchedEffect(attachment) {
        isLoading = true
        val loadedText = withContext(Dispatchers.IO) {
            AttachmentStorage.resolveTextContent(attachment, context) ?: attachment.ocrText
        }
        resolvedText = loadedText

        when (previewKind) {
            AttachmentPreviewKind.IMAGE -> {
                val bmp = withContext(Dispatchers.IO) { loadPreviewImageBitmap(context, attachment) }
                previewBitmap = bmp
                // 若旧 OCR 图片无可用位图但有识别文字，自动切到文字页
                if (bmp == null && !loadedText.isNullOrBlank()) {
                    showAlternateTab = true
                }
            }
            AttachmentPreviewKind.PDF -> {
                val materialized = withContext(Dispatchers.IO) {
                    AttachmentStorage.materializeForPreview(context, attachment)
                }
                pdfFile = materialized
                val count = if (materialized != null) {
                    withContext(Dispatchers.IO) { readPdfPageCount(materialized) }
                } else 0
                pdfPageCount = count
                currentPdfPage = 0
                if (count == 0 && !loadedText.isNullOrBlank()) {
                    showAlternateTab = true
                }
            }
            else -> Unit
        }
        isLoading = false
    }

    LaunchedEffect(pdfFile, currentPdfPage, showAlternateTab) {
        val file = pdfFile
        if (previewKind == AttachmentPreviewKind.PDF && !showAlternateTab && file != null && pdfPageCount > 0) {
            pdfPageLoading = true
            val rendered = withContext(Dispatchers.IO) { renderPdfPageBitmap(file, currentPdfPage) }
            pdfPageBitmap = rendered
            pdfPageLoading = false
        }
    }

    val hasTextToCopy = !resolvedText.isNullOrBlank()
    val canOpenExternally = remember(attachment, pdfFile, resolvedText) {
        !attachment.localFilePath.isNullOrBlank() ||
            !attachment.base64Data.isNullOrBlank() ||
            !attachment.uri.isBlank() ||
            !resolvedText.isNullOrBlank()
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        size = EchoDialogSize.Expanded,
        paneTitleText = "预览附件 ${attachment.name}",
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = EchoGlassControlShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = attachmentFileIcon(attachment),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attachment.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaParts = buildList {
                        if (attachment.size > 0) add(FileUtils.formatFileSize(attachment.size))
                        attachment.processingNote?.takeIf { it.isNotBlank() }?.let { add(it) }
                        resolvedText?.takeIf { it.isNotBlank() }?.let { txt ->
                            add("${txt.length} 字")
                        }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "关闭预览", modifier = Modifier.size(18.dp))
                }
            }
        },
        content = {
            // 顶部视图切换条（按格式自动决定是否展示）
            val tabLabels: Pair<String, String>? = when (previewKind) {
                AttachmentPreviewKind.IMAGE -> if (previewBitmap != null && !resolvedText.isNullOrBlank()) {
                    "图片预览" to "识别文字"
                } else null
                AttachmentPreviewKind.PDF -> if (pdfPageCount > 0 && !resolvedText.isNullOrBlank()) {
                    "PDF 页面" to "提取文字"
                } else null
                AttachmentPreviewKind.TEXT_OR_DOC -> if (
                    supportsMarkdownPreview(attachment) &&
                    !resolvedText.isNullOrBlank() &&
                    (resolvedText?.length ?: 0) <= MAX_MARKDOWN_RENDER_CHARS
                ) {
                    "排版视图" to "纯文本"
                } else null
                AttachmentPreviewKind.OTHER -> null
            }

            if (tabLabels != null) {
                PreviewModeSwitchRow(
                    firstLabel = tabLabels.first,
                    secondLabel = tabLabels.second,
                    secondSelected = showAlternateTab,
                    onSelect = { showAlternateTab = it },
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 460.dp)
                    .clip(EchoGlassSubPanelShape)
                    .background(glass.control.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "正在加载预览...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    previewKind == AttachmentPreviewKind.IMAGE && !showAlternateTab -> {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            ZoomableBitmapPreview(
                                bitmap = bmp,
                                contentDescription = attachment.name,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PreviewUnavailablePlaceholder(
                                title = "无法加载图片预览",
                                subtitle = "原图已不在本地缓存中，可尝试查看识别文字或用其他应用打开。"
                            )
                        }
                    }

                    previewKind == AttachmentPreviewKind.PDF && !showAlternateTab -> {
                        if (pdfPageCount > 0) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = pdfPageBitmap
                                    if (pdfPageLoading && bmp == null) {
                                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                    } else if (bmp != null) {
                                        ZoomableBitmapPreview(
                                            bitmap = bmp,
                                            contentDescription = "${attachment.name} 第 ${currentPdfPage + 1} 页",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        PreviewUnavailablePlaceholder(
                                            title = "该页渲染失败",
                                            subtitle = "可切换到“提取文字”或使用其他应用打开。"
                                        )
                                    }
                                }
                                HorizontalDivider(color = glass.outline.copy(alpha = 0.4f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = { if (currentPdfPage > 0) currentPdfPage-- },
                                        enabled = currentPdfPage > 0
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("上一页")
                                    }
                                    Text(
                                        text = "第 ${currentPdfPage + 1} / $pdfPageCount 页",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = { if (currentPdfPage + 1 < pdfPageCount) currentPdfPage++ },
                                        enabled = currentPdfPage + 1 < pdfPageCount
                                    ) {
                                        Text("下一页")
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            PreviewUnavailablePlaceholder(
                                title = "无法渲染 PDF 页面",
                                subtitle = "可能文件已损坏、加密或原始文件未持久化，可尝试用其他应用打开。"
                            )
                        }
                    }

                    previewKind == AttachmentPreviewKind.OTHER && resolvedText.isNullOrBlank() -> {
                        OtherFileMetadataView(attachment = attachment)
                    }

                    else -> {
                        val text = resolvedText
                        if (text.isNullOrBlank()) {
                            OtherFileMetadataView(attachment = attachment)
                        } else {
                            val renderMarkdown = previewKind == AttachmentPreviewKind.TEXT_OR_DOC &&
                                supportsMarkdownPreview(attachment) &&
                                !showAlternateTab &&
                                text.length <= MAX_MARKDOWN_RENDER_CHARS
                            if (renderMarkdown) {
                                EchoSelectionContainer {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        MarkdownText(
                                            content = text,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            } else {
                                ChunkedTextPreview(
                                    text = text,
                                    monospace = isCodeFile(attachment.name),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasTextToCopy) {
                    EchoGlassButton(
                        onClick = {
                            val full = resolvedText.orEmpty()
                            val toCopy = if (full.length > MAX_CLIPBOARD_SAFE_CHARS) {
                                full.substring(0, MAX_CLIPBOARD_SAFE_CHARS)
                            } else {
                                full
                            }
                            runCatching {
                                clipboard.setText(AnnotatedString(toCopy))
                            }.onSuccess {
                                val msg = if (full.length > MAX_CLIPBOARD_SAFE_CHARS) {
                                    "内容较长，已复制前 ${MAX_CLIPBOARD_SAFE_CHARS / 10000} 万字"
                                } else {
                                    "已复制文本内容"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "内容超出系统剪贴板限制，请改用其他应用打开", Toast.LENGTH_SHORT).show()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("复制文本")
                    }
                }
                if (canOpenExternally) {
                    EchoPrimaryButton(
                        onClick = {
                            scope.launch {
                                openAttachmentWithSystemApp(context, attachment)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("其他应用打开")
                    }
                } else {
                    EchoPrimaryButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("关闭")
                    }
                }
            }
        }
    )
}

@Composable
private fun PreviewModeSwitchRow(
    firstLabel: String,
    secondLabel: String,
    secondSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = echoGlassPalette()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(false to firstLabel, true to secondLabel).forEach { (isSecond, label) ->
            val selected = secondSelected == isSecond
            Surface(
                shape = EchoGlassControlShape,
                color = if (selected) glass.controlSelected else glass.control,
                contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) glass.outlineSelected else glass.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .echoShapeClick(EchoGlassControlShape, onClick = { onSelect(isSecond) })
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableBitmapPreview(
    bitmap: Bitmap,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(bitmap) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(bitmap) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = nextScale
                    offset = if (nextScale <= 1.02f) {
                        Offset.Zero
                    } else {
                        val maxX = size.width * (nextScale - 1f) / 2f
                        val maxY = size.height * (nextScale - 1f) / 2f
                        Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
        if (scale > 1.05f) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "${String.format(Locale.ROOT, "%.1f", scale)}x · 双击复位",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChunkedTextPreview(
    text: String,
    monospace: Boolean,
    modifier: Modifier = Modifier
) {
    val chunks = remember(text) { chunkTextForPreview(text) }
    val textStyle = if (monospace) {
        MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    } else {
        MaterialTheme.typography.bodyMedium
    }

    EchoSelectionContainer {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(chunks) { _, chunk ->
                Text(
                    text = chunk,
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun OtherFileMetadataView(attachment: Attachment) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = attachmentFileIcon(attachment),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = attachment.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(
                attachment.mimeType.takeIf { it.isNotBlank() },
                attachment.size.takeIf { it > 0 }?.let { FileUtils.formatFileSize(it) }
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "该格式不支持内置渲染，请点击下方“其他应用打开”进行查看。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PreviewUnavailablePlaceholder(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun loadPreviewImageBitmap(context: Context, attachment: Attachment): Bitmap? {
    AttachmentStorage.resolveLocalFile(attachment, context)?.let { file ->
        FileUtils.decodeSampledFromFile(file, 2048, 2048)?.let { return it }
    }
    attachment.base64Data?.takeIf { it.isNotBlank() }?.let { b64 ->
        val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = BoundedInput.sampleSize(bounds.outWidth, bounds.outHeight, 2048, 2048)
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.let { return it }
            }
        }
    }
    if (attachment.uri.isNotBlank()) {
        runCatching {
            val uri = attachment.uri.toUri()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = BoundedInput.sampleSize(bounds.outWidth, bounds.outHeight, 2048, 2048)
                }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            } else null
        }.getOrNull()?.let { return it }
    }
    return null
}

private fun readPdfPageCount(file: File): Int {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    return try {
        pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd)
        renderer.pageCount
    } catch (_: Exception) {
        0
    } finally {
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
    }
}

private fun renderPdfPageBitmap(file: File, pageIndex: Int): Bitmap? {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    return try {
        pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd)
        if (pageIndex !in 0 until renderer.pageCount) return null
        renderer.openPage(pageIndex).use { page ->
            val scale = minOf(2.0, 1600.0 / maxOf(page.width, page.height).coerceAtLeast(1))
            val width = (page.width * scale).toInt().coerceAtLeast(1)
            val height = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(AndroidColor.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
    }
}

private suspend fun openAttachmentWithSystemApp(context: Context, attachment: Attachment) {
    val file = withContext(Dispatchers.IO) {
        AttachmentStorage.materializeForPreview(context, attachment)
    }
    if (file == null || !file.isFile) {
        Toast.makeText(context, "找不到可打开的本地文件副本", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val mime = attachment.mimeType.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: "*/*"
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(viewIntent, "选择打开方式"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "未找到可打开此类文件的应用", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "打开失败：${e.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
    }
}
