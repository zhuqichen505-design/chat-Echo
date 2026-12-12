@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.aiassistant.ui.screens.chat

import android.net.Uri
import android.graphics.BitmapFactory
import com.aiassistant.ui.components.ImageCropEditDialog
import com.aiassistant.ui.components.CropShapeMode
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import com.aiassistant.domain.model.ToolCallRecord
import com.aiassistant.domain.model.QueuedMessage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aiassistant.utils.TimelineMemoryHelper
import com.aiassistant.utils.TimelineReconcileResult
import com.aiassistant.utils.TimelineEventItem
import com.aiassistant.utils.TimelineCategory
import com.aiassistant.utils.AtemporalSettingItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import com.aiassistant.ui.components.EchoTextToolbar
import com.aiassistant.ui.components.EchoTextToolbarHost
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Brush
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.aiassistant.AiAssistantApp
import com.aiassistant.R
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.domain.model.Attachment
import com.aiassistant.domain.model.ChatModelOption
import com.aiassistant.domain.model.ConversationContextUsage
import com.aiassistant.domain.model.Message
import com.aiassistant.domain.model.MemoryItem
import com.aiassistant.domain.model.PromptTemplate
import com.aiassistant.ui.components.MarkdownText
import com.aiassistant.ui.components.SideAnchorItem
import com.aiassistant.ui.components.SideAnchorNavigator
import com.aiassistant.ui.components.TransientLazyListScrollbar
import com.aiassistant.ui.components.EchoPillSlider
import androidx.compose.runtime.CompositionLocalProvider
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoGlassDropdownMenu
import com.aiassistant.ui.components.echoFilterChipBorder
import com.aiassistant.ui.components.echoFilterChipColors
import com.aiassistant.ui.components.rememberSmoothReorderState
import com.aiassistant.ui.components.reorderItem
import com.aiassistant.ui.components.reorderDragHandle
import com.aiassistant.ui.components.echoFilterChipElevation
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.ui.components.echoSegmentedButtonBorder
import com.aiassistant.ui.components.echoSegmentedButtonColors
import com.aiassistant.ui.components.echoShapeClick
import com.aiassistant.ui.components.echoHazePanel
import com.aiassistant.ui.components.echoHazeSource
import com.aiassistant.ui.components.readableTextColorFor
import com.aiassistant.ui.components.rememberReadableBackdropColors
import com.aiassistant.ui.components.rememberEchoHazeState
import com.aiassistant.ui.components.rememberLazyListControlsVisible
import com.aiassistant.utils.AvatarManager
import com.aiassistant.utils.BackgroundImageManager
import com.aiassistant.utils.FileUtils
import com.aiassistant.utils.RoleplaySmartAnalyzer
import com.aiassistant.utils.RoleplaySmartParser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aiassistant.domain.model.CharacterProfile
import com.aiassistant.domain.model.NarrativeMode
import com.aiassistant.domain.model.PlotAction
import com.aiassistant.domain.model.RoleplayScenario
import com.aiassistant.domain.model.RoleplaySession
import com.aiassistant.ui.components.EchoGlassCard
import com.aiassistant.ui.components.EchoPrimaryButton
import com.aiassistant.ui.components.EchoGlassButton
import com.aiassistant.ui.screens.roleplay.ConflictAction
import com.aiassistant.ui.theme.EchoTokens
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut


private fun extractAnchorAttachmentMetadata(rawAttachments: String?): Pair<List<String>, String?> {
    if (rawAttachments.isNullOrBlank()) return emptyList<String>() to null
    val parsed = com.aiassistant.utils.AttachmentStorage.parseAttachments(rawAttachments)
    if (parsed.isEmpty()) return emptyList<String>() to null
    val names = parsed.map { attachment ->
        attachment.name.trim().ifBlank {
            if (attachment.mimeType.startsWith("image/", ignoreCase = true)) "未命名图片" else "未命名文件"
        }
    }
    val searchParts = buildList {
        parsed.forEachIndexed { idx, attachment ->
            add(names[idx])
            attachment.processingNote?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
            attachment.ocrText?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.take(2000)) }
            attachment.textContent?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.take(2000)) }
        }
    }
    return names to searchParts.joinToString("\n").takeIf { it.isNotBlank() }
}

internal fun buildChatAnchorItems(displayMessages: List<DisplayMessageItem>): List<SideAnchorItem> {
    var inputNumber = 0
    return displayMessages.mapIndexedNotNull { index, item ->
        val message = item.message
        if (message.role != "user") return@mapIndexedNotNull null
        inputNumber += 1
        val (attachmentNames, attachmentSearchText) = extractAnchorAttachmentMetadata(message.attachments)
        val title = when {
            message.content.isNotBlank() -> anchorTitle(message.content)
            attachmentNames.isNotEmpty() -> com.aiassistant.ui.components.formatAnchorAttachmentSummary(attachmentNames)
            else -> "我的提问"
        }
        val combinedSearchText = listOfNotNull(
            message.content.takeIf { it.isNotBlank() },
            attachmentSearchText
        ).joinToString("\n")
        SideAnchorItem(
            title = title,
            itemIndex = index,
            number = inputNumber,
            searchText = combinedSearchText,
            roleLabel = "提问",
            attachmentNames = attachmentNames,
            attachmentSearchText = attachmentSearchText
        )
    }
}

/** 对话页内搜索索引：包含全部提问、回复（含思考过程）与文件附件，命中后可直接定位到对应消息。 */
internal fun buildChatSearchAnchorItems(displayMessages: List<DisplayMessageItem>): List<SideAnchorItem> {
    var turnNumber = 0
    return displayMessages.mapIndexedNotNull { index, item ->
        val message = item.message
        val isUser = message.role == "user"
        val isAssistant = message.role == "assistant"
        if (!isUser && !isAssistant) return@mapIndexedNotNull null
        if (isUser) turnNumber += 1
        val (attachmentNames, attachmentSearchText) = extractAnchorAttachmentMetadata(message.attachments)
        val searchable = listOfNotNull(
            message.content.takeIf { it.isNotBlank() },
            message.thinkingContent?.takeIf { it.isNotBlank() },
            attachmentSearchText
        ).joinToString("\n")
        if (searchable.isBlank() && attachmentNames.isEmpty()) return@mapIndexedNotNull null
        val title = when {
            message.content.isNotBlank() -> anchorTitle(message.content)
            attachmentNames.isNotEmpty() -> com.aiassistant.ui.components.formatAnchorAttachmentSummary(attachmentNames)
            else -> anchorTitle(
                value = message.thinkingContent.orEmpty(),
                fallback = if (isUser) "我的提问" else "AI 回复"
            )
        }
        SideAnchorItem(
            title = title,
            itemIndex = index,
            number = turnNumber.takeIf { it > 0 },
            searchText = searchable,
            roleLabel = if (isUser) "提问" else "回复",
            attachmentNames = attachmentNames,
            attachmentSearchText = attachmentSearchText
        )
    }
}

internal fun anchorTitle(value: String, fallback: String = "我的提问"): String {
    return value
        .lineSequence()
        .firstOrNull { it.isNotBlank() }
        ?.trim()
        ?.take(28)
        ?: fallback
}

@Composable
internal fun ChatScrollJumpButtons(
    visible: Boolean,
    onJumpToTop: () -> Unit,
    onJumpToPrevInput: () -> Unit,
    onJumpToNextInput: () -> Unit,
    onJumpToBottom: () -> Unit,
    modifier: Modifier = Modifier
) {
    // P2-6 滚动辅助件：悬浮跳转钮弹入（snappy 弹簧缩放）+淡入，退场快收，统一 EchoMotion 曲线；
    // A5：reduced motion 时直接呈现/消失
    val jumpMotionReduced = com.aiassistant.ui.theme.rememberReducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = if (jumpMotionReduced) {
            androidx.compose.animation.EnterTransition.None
        } else {
            fadeIn(com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)) +
                scaleIn(
                    initialScale = 0.8f,
                    animationSpec = com.aiassistant.ui.theme.EchoMotion.Spring.snappy()
                )
        },
        exit = if (jumpMotionReduced) {
            androidx.compose.animation.ExitTransition.None
        } else {
            fadeOut(com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)) +
                scaleOut(
                    targetScale = 0.8f,
                    animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                )
        },
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // 1. 滑动到顶：双条线向上箭头，极浅天蓝半透明
            Surface(
                onClick = onJumpToTop,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.KeyboardDoubleArrowUp,
                        contentDescription = "滑动到顶",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 2. 滑动到上一条输入：单条线向上箭头，柔和浅蓝半透明
            Surface(
                onClick = onJumpToPrevInput,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "滑动到上一条输入",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 3. 滑动到下一条输入：单条线向下箭头，纯正天蓝半透明
            Surface(
                onClick = onJumpToNextInput,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "滑动到下一条输入",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 4. 滑动到底：双条线向下箭头，蔚蓝半透明
            Surface(
                onClick = onJumpToBottom,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                shadowElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.KeyboardDoubleArrowDown,
                        contentDescription = "滑动到底",
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContextUsageButton(
    usage: ConversationContextUsage?,
    canCompress: Boolean,
    onClick: () -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val usagePercent = usage?.usagePercent ?: 0f
    val accent = contextUsageColor(usagePercent)
    val buttonShape = CircleShape

    Surface(
        modifier = modifier
            .size(buttonSize)
            .echoShapeClick(buttonShape, onClick = onClick),
        shape = buttonShape,
        color = Color.Transparent,
        contentColor = accent
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ContextUsageRing(
                progress = usagePercent,
                color = accent,
                modifier = Modifier.size(20.dp)
            )
            if (canCompress && usagePercent >= 0.60f) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-7).dp, y = 7.dp)
                        .background(MaterialTheme.colorScheme.error, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun ContextUsageRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
    Canvas(modifier = modifier) {
        val strokeWidth = 3.0.dp.toPx()
        val diameter = (size.minDimension - strokeWidth).coerceAtLeast(1f)
        val topLeft = androidx.compose.ui.geometry.Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
        drawCircle(
            color = trackColor,
            radius = diameter / 2f,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = progress.coerceIn(0f, 1f) * 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

@Composable
internal fun ContextUsageDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    state: ContextUsageUiState,
    customContextLimit: Int? = null,
    onUpdateContextLimit: ((Int?) -> Unit)? = null,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onCompress: () -> Unit,
    onCancelOperation: () -> Unit = {},
    onGenerateRollingSummary: () -> Unit = {},
    onRebuildRollingSummary: (() -> Unit)? = null,
    onEditRollingSummary: (() -> Unit)? = null,
    onSelectCompressionTier: ((com.aiassistant.domain.model.CompressionTier, Int, Int) -> Unit)? = null,
    onPreviewCompressionSettings: ((Int, Int) -> Unit)? = null,
    summaryChunks: List<com.aiassistant.domain.model.ConversationSummaryChunk> = emptyList(),
    onToggleChunkPinned: ((com.aiassistant.domain.model.ConversationSummaryChunk) -> Unit)? = null,
    onDeleteChunk: ((com.aiassistant.domain.model.ConversationSummaryChunk) -> Unit)? = null,
    promptCacheSnapshot: com.aiassistant.data.repository.helpers.PromptCacheHelper.PromptCacheSnapshot? = null
) {
    val usage = state.usage
    val busy = state.isCompressing || state.isGeneratingSummary
    // Keep edits in the dialog: LazyColumn may dispose the selector while the user
    // scrolls to the compression button. A disposed row must not lose its draft.
    var draft by remember { mutableStateOf<ContextCompressionSelection?>(null) }
    val saved = usage?.let { ContextCompressionSelection.from(it) }
    val selection = draft ?: saved
    val hasPendingChange = selection != null && saved != null && !selection.matches(saved)
    LaunchedEffect(saved) {
        if (draft?.matches(saved) == true) draft = null
    }
    fun applySelection() {
        if (!busy && hasPendingChange && selection != null) {
            onSelectCompressionTier?.invoke(selection.tier, selection.recentRounds, selection.customPercent)
        }
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        modifier = Modifier,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("上下文使用情况", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "模型窗口预算、时间线梳理与上下文压缩管理",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        content = {
            if (usage == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        ContextUsageOverview(usage = usage, customLimit = customContextLimit)
                    }
                    if (promptCacheSnapshot != null) {
                        item {
                            ContextPromptCacheCard(snapshot = promptCacheSnapshot)
                        }
                    }
                    item {
                        ContextCompressionTierSelectorCard(
                            usage = usage,
                            selection = selection ?: ContextCompressionSelection.from(usage),
                            busy = busy,
                            onSelectionChanged = { draft = it },
                            onApplyTier = { _, _, _ -> if (hasPendingChange) applySelection() else onCompress() },
                            onPreviewSettingsChanged = onPreviewCompressionSettings,
                            canRetryCompression = state.canRetryCompression && selection?.tier != com.aiassistant.domain.model.CompressionTier.LT,
                        )
                    }
                    if (onUpdateContextLimit != null) {
                        item {
                            ContextLimitSettingsCard(
                                currentCustomLimit = customContextLimit,
                                modelContextTokens = usage.modelDefaultContextTokens.takeIf { it > 0 }
                                    ?: usage.contextWindowTokens.takeIf { it > 0 }
                                    ?: 256_000,
                                onUpdateLimit = onUpdateContextLimit
                            )
                        }
                    }
                    item {
                        ContextOptimizationActions(
                            usage = usage,
                            state = state,
                            onGenerateRollingSummary = onGenerateRollingSummary,
                            onRebuildRollingSummary = onRebuildRollingSummary,
                            onEditRollingSummary = onEditRollingSummary,
                            onCompress = { if (hasPendingChange) applySelection() else onCompress() },
                            selectedTier = selection?.tier ?: usage.compressionTier,
                            hasPendingChange = hasPendingChange
                        )
                    }
                    if (summaryChunks.isNotEmpty()) {
                        item {
                            SummaryChunksPreviewCard(
                                chunks = summaryChunks,
                                busy = busy,
                                onTogglePinned = onToggleChunkPinned,
                                onDeleteChunk = onDeleteChunk
                            )
                        }
                    }
                    item {
                        ContextUsageDetails(
                            usage = usage,
                            onGenerateRollingSummary = onGenerateRollingSummary,
                            onEditRollingSummary = onEditRollingSummary
                        )
                    }
                    item {
                        ContextUsageStatus(
                            usage = usage,
                            statusMessage = state.statusMessage
                        )
                    }
                }
            }
        },
        buttons = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.statusMessage?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isCompressing || state.isGeneratingSummary) {
                    TextButton(onClick = onCancelOperation) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("取消整理")
                    }
                } else {
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("刷新状态")
                    }
                }
                Button(enabled = !busy, onClick = {
                    applySelection()
                    onDismiss()
                }) {
                    Text("完成")
                }
            }
            }
        }
    )
}

@Composable
internal fun ContextOptimizationActions(
    usage: ConversationContextUsage,
    state: ContextUsageUiState,
    onGenerateRollingSummary: () -> Unit,
    onRebuildRollingSummary: (() -> Unit)? = null,
    onEditRollingSummary: (() -> Unit)?,
    onCompress: () -> Unit,
    selectedTier: com.aiassistant.domain.model.CompressionTier = usage.compressionTier,
    hasPendingChange: Boolean = false
) {
    val busy = state.isCompressing || state.isGeneratingSummary
    val usesDirectTruncation = selectedTier == com.aiassistant.domain.model.CompressionTier.LT
    val summaryDisabled = usesDirectTruncation || usage.compressionTier == com.aiassistant.domain.model.CompressionTier.LT
    val personalizationManager = remember { com.aiassistant.AiAssistantApp.instance.personalizationManager }
    var pSettings by remember { mutableStateOf(personalizationManager.getSettings()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("历史摘要与分批断点", style = MaterialTheme.typography.titleSmall)
                Text(if (summaryDisabled) "直接截断档不会发送历史摘要。已保存摘要仍可审阅；切回摘要档后可重新使用或更新。"
                    else if (usage.hasRollingSummary) "已保存 · ${formatTokenCount(usage.summaryTokens)} tokens · 覆盖至消息 #${usage.compressedThroughMessageId}"
                    else "尚未生成。摘要按批次逐段保存，中途出错不丢失已完成进度，上下文超额时也可分段压缩。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("点击「增量更新」会直接从上次断点续压，省时省额度；仅需推倒重来时再点「从头重建」。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onEditRollingSummary != null) TextButton(onClick = onEditRollingSummary, enabled = !busy) { Text("审阅 / 编辑") }
                    if (onRebuildRollingSummary != null && usage.hasRollingSummary && !summaryDisabled) {
                        TextButton(onClick = onRebuildRollingSummary, enabled = !busy) { Text("从头重建") }
                    }
                    FilledTonalButton(onClick = onGenerateRollingSummary, enabled = !busy && !summaryDisabled) {
                        Text(if (summaryDisabled) "本档不生成摘要" else if (state.isGeneratingSummary) "正在更新…" else "增量更新")
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("分段容错与防遗忘选项", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("敏感内容二分隔离容错", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = when (pSettings.sensitiveCompressionMode) {
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ALWAYS -> "所有对话遇审核拦截均自动二分隔离并局部安全摘录"
                                com.aiassistant.utils.EchoSensitiveCompressionMode.OFF -> "严格模式：遇审核拦截直接暂停报错"
                                else -> "创作/角色扮演自动容错（推荐），普通对话保持严格"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            val next = when (pSettings.sensitiveCompressionMode) {
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ROLEPLAY_AUTO -> com.aiassistant.utils.EchoSensitiveCompressionMode.ALWAYS
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ALWAYS -> com.aiassistant.utils.EchoSensitiveCompressionMode.OFF
                                else -> com.aiassistant.utils.EchoSensitiveCompressionMode.ROLEPLAY_AUTO
                            }
                            val updated = pSettings.copy(sensitiveCompressionMode = next)
                            personalizationManager.saveSettings(updated)
                            pSettings = updated
                        }
                    ) {
                        Text(
                            when (pSettings.sensitiveCompressionMode) {
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ALWAYS -> "全部容错"
                                com.aiassistant.utils.EchoSensitiveCompressionMode.OFF -> "严格关闭"
                                else -> "创作自动"
                            }
                        )
                    }
                }
                if (pSettings.auxiliaryMemoryEnabled && pSettings.auxiliaryMemoryApiConfigId > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("优先使用辅助模型压缩", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "用辅助模型分批整理上下文，提速且减少主模型审核拦截",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        com.aiassistant.ui.components.EchoSwitch(
                            checked = pSettings.useAuxiliaryModelForCompression,
                            onCheckedChange = { enabled ->
                                val updated = pSettings.copy(useAuxiliaryModelForCompression = enabled)
                                personalizationManager.saveSettings(updated)
                                pSettings = updated
                            }
                        )
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (usesDirectTruncation) "直接截断（暴力压缩）" else "释放上下文空间", style = MaterialTheme.typography.titleSmall)
                val appliesRollingTier = selectedTier == com.aiassistant.domain.model.CompressionTier.L0 ||
                    selectedTier == com.aiassistant.domain.model.CompressionTier.L1
                Text(if (usesDirectTruncation)
                    "按所选比例从最早完整对话轮次开始截断，至少保留最近 1 轮和置顶轮次。被截断的早期对话原文及历史摘要不会交给模型，模型可能因此忘记先前剧情与事实。"
                    else if (appliesRollingTier && !hasPendingChange)
                    "将应用滚动摘要档，保留最近 8 轮完整原文和置顶轮次，分批增量总结更早内容；每完成一批立即保存断点，上下文超额时也可安全压缩。"
                    else "按所选档位分批增量总结较早原文，保留对应的完整对话轮次和置顶内容；已完成批次自动保存断点，重试时直接续压。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (usesDirectTruncation)
                    "确认后立即用于后续请求，不调用摘要模型，也不删除本机聊天。可切回其他档位恢复读取早期原文；已启用的记忆、时间线和世界书保持原设置，仍会与置顶内容、系统设定及本轮输入一起占用预算。"
                    else "此操作会调用模型。聊天记录始终保存在本机；分段块支持星标置顶核心伏笔，并在长篇对话中自动按需召回。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = onCompress,
                    enabled = !busy && (hasPendingChange || !usesDirectTruncation && (usage.canCompress || state.canRetryCompression || usage.usagePercent >= 0.99f)),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(when {
                        state.isCompressing -> "正在分批压缩…"
                        usesDirectTruncation && hasPendingChange -> "确认截断并生效"
                        usesDirectTruncation -> "已按所选比例生效"
                        state.canRetryCompression && !hasPendingChange -> "从断点继续压缩"
                        hasPendingChange -> "应用所选策略"
                        !usage.canCompress && usage.usagePercent < 0.99f -> "暂无待压缩历史"
                        appliesRollingTier -> "应用滚动摘要并压缩"
                        else -> "分批压缩较早对话"
                    })
                }
            }
        }
    }
}

@Composable
private fun SummaryChunksPreviewCard(
    chunks: List<com.aiassistant.domain.model.ConversationSummaryChunk>,
    busy: Boolean,
    onTogglePinned: ((com.aiassistant.domain.model.ConversationSummaryChunk) -> Unit)?,
    onDeleteChunk: ((com.aiassistant.domain.model.ConversationSummaryChunk) -> Unit)?
) {
    var expanded by remember { mutableStateOf(false) }
    val independentChunkIds = remember(chunks) {
        com.aiassistant.utils.LongTermMemoryEngine.filterIndependentPlotChunks(chunks).map { it.id }.toSet()
    }
    val hasLegacyCumulative = chunks.isNotEmpty() && independentChunkIds.size < chunks.size
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("分段剧情记忆块（${chunks.size} 段）", style = MaterialTheme.typography.titleSmall)
                    val pinnedCount = chunks.count { it.isPinned }
                    val fallbackCount = chunks.count { it.sourceKind == "LOCAL_FALLBACK" }
                    Text(
                        buildString {
                            if (hasLegacyCumulative) {
                                append("检测到旧版累计快照分块，已自动暂停召回以免混淆时间线；点上方「从头重建」可升级为独立分段")
                            } else {
                                append("星标伏笔 $pinnedCount 段常驻前文；独立增量分块按本轮语义精准召回")
                            }
                            if (fallbackCount > 0) append(" · 含 $fallbackCount 段本地安全摘录")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasLegacyCumulative) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                chunks.forEach { chunk ->
                    val isLegacyChunk = chunk.id !in independentChunkIds
                    val timePart = chunk.timeRangeTag?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                    val kindTag = when {
                        chunk.sourceKind == "LOCAL_FALLBACK" -> " · 安全摘录"
                        isLegacyChunk -> " · 旧版累计快照"
                        chunk.sourceKind.endsWith("_DELTA") -> " · 独立分段"
                        else -> ""
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "第 ${chunk.chunkIndex + 1} 段 · ${chunk.messageCount} 条$timePart$kindTag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chunk.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onTogglePinned != null) {
                                    IconButton(
                                        enabled = !busy,
                                        onClick = { onTogglePinned(chunk) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (chunk.isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = if (chunk.isPinned) "取消星标伏笔" else "标为核心伏笔（常驻前文）",
                                            tint = if (chunk.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (onDeleteChunk != null) {
                                    IconButton(
                                        enabled = !busy,
                                        onClick = { onDeleteChunk(chunk) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "删除此分段",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = chunk.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ContextUsageOverview(
    usage: ConversationContextUsage,
    customLimit: Int? = null
) {
    val progress = usage.usagePercent.coerceIn(0f, 1f)
    val accent = contextUsageColor(progress)
    val percentText = "${(progress * 100).toInt().coerceIn(0, 100)}%"
    val contextLimit = usage.contextWindowTokens.takeIf { it > 0 } ?: usage.promptBudgetTokens
    val isDegraded = (customLimit in listOf(32_000, 32_768, 200_000)) && usage.modelDefaultContextTokens > (customLimit ?: 0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "最大上下文限制",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when {
                            isDegraded -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                            customLimit != null -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        }
                    ) {
                        Text(
                            text = when {
                                isDegraded -> "已降级保护 (${formatTokenCount(customLimit ?: 200_000)})"
                                customLimit != null -> "本会话自定义"
                                else -> "跟随模型默认"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isDegraded -> MaterialTheme.colorScheme.error
                                customLimit != null -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${formatTokenCount(usage.estimatedInputTokens)} / ${formatTokenCount(contextLimit)} tokens",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = percentText,
                style = MaterialTheme.typography.titleMedium,
                color = accent
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
internal fun ContextLimitSettingsCard(
    currentCustomLimit: Int?,
    modelContextTokens: Int,
    onUpdateLimit: (Int?) -> Unit
) {
    var customInput by remember(currentCustomLimit) {
        mutableStateOf(currentCustomLimit?.toString() ?: "")
    }

    val isDegraded = (currentCustomLimit in listOf(32_000, 32_768, 200_000)) && modelContextTokens > (currentCustomLimit ?: 0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDegraded) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.12f)
               else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            1.dp,
            if (isDegraded) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (isDegraded) Icons.Default.WarningAmber else Icons.Default.Tune,
                        contentDescription = null,
                        tint = if (isDegraded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isDegraded) "会话上下文已降级保护 (${formatTokenCount(currentCustomLimit ?: 200_000)})" else "本会话上下文上限限制",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDegraded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isDegraded -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        currentCustomLimit != null -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    }
                ) {
                    Text(
                        text = when {
                            isDegraded -> "已降级 (${formatTokenCount(currentCustomLimit ?: 200_000)})"
                            currentCustomLimit != null -> "已自定义: ${formatTokenCount(currentCustomLimit)}"
                            else -> "跟随模型 (${formatTokenCount(modelContextTokens)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isDegraded -> MaterialTheme.colorScheme.error
                            currentCustomLimit != null -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (isDegraded) {
                Text(
                    text = "提示：由于先前请求超出模型窗口或遇到服务限制，系统已自动将本会话临时降级至 ${formatTokenCount(currentCustomLimit ?: 200_000)} 保护以恢复生成。当前模型原生支持 ${formatTokenCount(modelContextTokens)}。您可以随时点击下方按钮一键恢复模型默认，或手动选择更高规格。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        customInput = ""
                        onUpdateLimit(null)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("恢复跟随模型默认 (${formatTokenCount(modelContextTokens)})")
                }
            } else {
                Text(
                    text = "允许在对话内独立限制上下文窗口，不影响模型在其他会话的配置；自动降级保护也仅对本会话生效。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 快捷芯片选择
            val presets = listOf(
                Pair("跟随模型", null),
                Pair("32K", 32_768),
                Pair("64K", 65_536),
                Pair("128K", 131_072),
                Pair("200K", 200_000),
                Pair("1M", 1_000_000),
                Pair("2M", 2_000_000)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets) { (label, tokens) ->
                    val isSelected = currentCustomLimit == tokens
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            customInput = tokens?.toString() ?: ""
                            onUpdateLimit(tokens)
                        },
                        label = {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
            }

            // 自定义输入框
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it.filter { char -> char.isDigit() }.take(7) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("自定义 Tokens，如 65536") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp)
                )
                Button(
                    onClick = {
                        val parsed = customInput.toIntOrNull()?.coerceIn(4_000, 2_000_000)
                        if (parsed != null) {
                            onUpdateLimit(parsed)
                        } else {
                            onUpdateLimit(null)
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("应用")
                }
                if (currentCustomLimit != null) {
                    TextButton(
                        onClick = {
                            customInput = ""
                            onUpdateLimit(null)
                        }
                    ) {
                        Text("重置")
                    }
                }
            }
        }
    }
}

@Composable
internal fun ContextPromptCacheCard(
    snapshot: com.aiassistant.data.repository.helpers.PromptCacheHelper.PromptCacheSnapshot
) {
    val hitPct = (snapshot.hitRate * 100f).roundToInt()
    val statusColor = when {
        snapshot.cacheReadTokens > 0 -> MaterialTheme.colorScheme.primary
        snapshot.cacheCreationTokens > 0 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(EchoTokens.Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cached,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "最近一轮前缀缓存诊断",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = snapshot.humanStatusTitle(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            ContextUsageRow(
                label = "缓存命中 / 写入",
                value = "${formatTokenCount(snapshot.cacheReadTokens)} 命中 ($hitPct%) · ${formatTokenCount(snapshot.cacheCreationTokens)} 写入"
            )
            ContextUsageRow(
                label = "协议与断点",
                value = "${snapshot.protocol.uppercase(Locale.ROOT)} · ${snapshot.cacheBreakpointsPlaced} 个锚点 · 输入 ${formatTokenCount(snapshot.inputTokens)}"
            )
            Text(
                text = snapshot.humanStatusHint(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ContextUsageDetails(
    usage: ConversationContextUsage,
    onGenerateRollingSummary: (() -> Unit)? = null,
    onEditRollingSummary: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ContextUsageRow(
                label = "可用输入预算",
                value = "${formatTokenCount(usage.promptBudgetTokens)} tokens"
            )
            ContextUsageRow(
                label = "近期原文",
                value = "${usage.recentMessageCount} 条 · ${formatTokenCount(usage.recentTokens)} tokens"
            )
            ContextUsageRow(
                label = if (usage.compressionTier == com.aiassistant.domain.model.CompressionTier.LT) "本次截去的早期原文" else "较早历史消息",
                value = "${usage.olderMessageCount} 条"
            )
            ContextUsageRow(
                label = "本轮记忆与时间线",
                value = "${usage.memoryItemCount} 条记忆 · ${formatTokenCount(usage.memoryTokens)} tokens"
            )
            ContextUsageRow(
                label = "摘要覆盖范围",
                value = if (usage.compressionTier == com.aiassistant.domain.model.CompressionTier.LT) "本档不参与发送"
                    else usage.compressedThroughMessageId?.takeIf { usage.hasRollingSummary && it > 0 }?.let { "截至消息 #$it" } ?: "无已确认覆盖"
            )
            ContextUsageRow(
                label = "摘要更新时间",
                value = usage.summaryUpdatedAt?.let(::formatContextTimestamp) ?: "暂无"
            )
        }
    }
}

@Composable
internal fun ContextUsageStatus(
    usage: ConversationContextUsage,
    statusMessage: String?
) {
    val isHighPressure = usage.usagePercent >= 0.60f
    val message = statusMessage ?: if (usage.compressionTier == com.aiassistant.domain.model.CompressionTier.LT) {
        "直接截断已生效：早期轮次和历史摘要不参与发送，置顶轮次与最近 1 轮保留。本机聊天未删除，可切回其他档位恢复读取。数值为本机估算。"
    } else if (usage.canCompress && isHighPressure) {
        "上下文负载较高，可压缩较早对话。发送前会再次核对消息、提示词、附件和输出预算。"
    } else if (usage.canCompress) {
        "存在未压缩的较早历史，可生成连续摘要后释放空间。"
    } else {
        "暂无新的可压缩历史。数值为本机估算，实际 Token 用量以接口报告为准。"
    }
    val icon = if (isHighPressure) Icons.Default.Warning else Icons.Default.CheckCircle
    val color = if (isHighPressure) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
        contentColor = color
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun ContextUsageRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun contextUsageColor(usagePercent: Float): Color {
    return when {
        usagePercent >= 0.85f -> MaterialTheme.colorScheme.error
        usagePercent >= 0.65f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
}

internal fun formatTokenCount(value: Int): String {
    return if (value >= 1000) {
        String.format(Locale.getDefault(), "%.1fk", value / 1000f)
    } else {
        value.toString()
    }
}

internal fun formatContextTimestamp(timestamp: Long): String {
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatHeaderTitle(
    title: String,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val themeStyle = com.aiassistant.ui.theme.LocalEchoThemeStyle.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val titlePrefix = when (themeStyle.headerStyle) {
        com.aiassistant.ui.theme.EchoHeaderStyle.BlueprintSpec -> "// "
        com.aiassistant.ui.theme.EchoHeaderStyle.NauticalLog -> "◇ "
        com.aiassistant.ui.theme.EchoHeaderStyle.CatalogueBar -> "▪ "
        com.aiassistant.ui.theme.EchoHeaderStyle.BookPlate -> "— "
        com.aiassistant.ui.theme.EchoHeaderStyle.LacquerPlaque -> "◆ "
        else -> null
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            ),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (themeStyle.headerStyle) {
                com.aiassistant.ui.theme.EchoHeaderStyle.BauhausBar -> {
                    Box(Modifier.padding(end = 6.dp).size(7.dp).background(primaryColor))
                }
                com.aiassistant.ui.theme.EchoHeaderStyle.SwissEditorial -> {
                    Box(Modifier.padding(end = 6.dp).size(width = 3.dp, height = 14.dp).background(primaryColor))
                }
                com.aiassistant.ui.theme.EchoHeaderStyle.AiryHorizon -> {
                    Box(Modifier.padding(end = 6.dp).size(5.dp).clip(CircleShape).background(secondaryColor))
                }
                com.aiassistant.ui.theme.EchoHeaderStyle.VerseSlip -> {
                    Box(Modifier.padding(end = 6.dp).size(width = 2.dp, height = 13.dp).background(primaryColor.copy(alpha = 0.72f)))
                }
                com.aiassistant.ui.theme.EchoHeaderStyle.CeladonSeal -> {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(11.dp)
                            .border(1.dp, primaryColor.copy(alpha = 0.72f), RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(3.dp).clip(CircleShape).background(secondaryColor))
                    }
                }
                else -> Unit
            }
            if (titlePrefix != null) {
                Text(
                    text = titlePrefix,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = if (themeStyle.headerStyle == com.aiassistant.ui.theme.EchoHeaderStyle.BlueprintSpec
                        ) FontFamily.Monospace else MaterialTheme.typography.titleMedium.fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (themeStyle.headerStyle == com.aiassistant.ui.theme.EchoHeaderStyle.NauticalLog ||
                        themeStyle.headerStyle == com.aiassistant.ui.theme.EchoHeaderStyle.LacquerPlaque
                    ) secondaryColor else primaryColor
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (themeStyle.headerStyle == com.aiassistant.ui.theme.EchoHeaderStyle.NewspaperMasthead) {
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth(0.55f).height(1.dp).background(primaryColor.copy(alpha = 0.55f)))
        } else if (themeStyle.headerStyle == com.aiassistant.ui.theme.EchoHeaderStyle.LacquerPlaque) {
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth(0.45f).height(0.8.dp).background(secondaryColor.copy(alpha = 0.55f)))
        }
    }
}

@Composable
internal fun SessionSettingChangeDetails(
    action: String,
    previousContent: String?,
    evidence: String,
    changeReason: String
) {
    val (actionLabel, badgeContainer, badgeContent) = when (action) {
        "SUPPLEMENT" -> Triple(
            "补充已有设定 · 保留旧信息",
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        "REVISE" -> Triple(
            "修订已有设定 · 请核对后确认",
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
            MaterialTheme.colorScheme.onErrorContainer
        )
        else -> Triple(
            "新增设定",
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeContainer
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = badgeContent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        if (!previousContent.isNullOrBlank()) {
            Text(
                text = "原设定：$previousContent",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (evidence.isNotBlank()) {
            Text(
                text = "依据：$evidence",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (changeReason.isNotBlank()) {
            Text(
                text = "变更说明：$changeReason",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun RollingSummaryEditDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    initialSummary: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onClear: () -> Unit
) {
    var text by remember(initialSummary) { mutableStateOf(initialSummary) }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text("审阅历史摘要", style = MaterialTheme.typography.titleLarge)
            }
        },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "修订摘要中的事实、时间和未完成事项。保存保留原有覆盖范围；新建的手动摘要不会把未总结的历史标为已压缩。清除后，摘要档会重新读取未总结原文；直接截断档仍按所选比例发送。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 460.dp),
                    maxLines = 30,
                    placeholder = { Text("暂无历史摘要") },
                    textStyle = MaterialTheme.typography.bodyMedium
                )
            }
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        onClear()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("清除摘要")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Button(
                        onClick = {
                            onSave(text)
                            onDismiss()
                        }
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    )
}

internal data class ContextCompressionSelection(
    val tier: com.aiassistant.domain.model.CompressionTier,
    val recentRounds: Int,
    val customPercent: Int
) {
    fun matches(other: ContextCompressionSelection?): Boolean = other != null && tier == other.tier && when (tier) {
        com.aiassistant.domain.model.CompressionTier.L2 -> recentRounds == other.recentRounds
        com.aiassistant.domain.model.CompressionTier.LC,
        com.aiassistant.domain.model.CompressionTier.LT -> customPercent == other.customPercent
        else -> true
    }

    companion object {
        fun from(usage: ConversationContextUsage) = ContextCompressionSelection(
            usage.compressionTier, usage.compressionRecentRounds, usage.compressionCustomPercent)
    }
}

@Composable
internal fun ContextCompressionTierSelectorCard(
    usage: com.aiassistant.domain.model.ConversationContextUsage,
    selection: ContextCompressionSelection,
    busy: Boolean,
    onSelectionChanged: (ContextCompressionSelection) -> Unit,
    onApplyTier: ((com.aiassistant.domain.model.CompressionTier, Int, Int) -> Unit)?,
    onPreviewSettingsChanged: ((Int, Int) -> Unit)? = null,
    canRetryCompression: Boolean = false
) {
    val selectedTier = selection.tier
    val l2Rounds = selection.recentRounds
    val customPercent = selection.customPercent
    val hasPendingChange = !selection.matches(ContextCompressionSelection.from(usage))
    val currentPreview = usage.tierPreviews.firstOrNull { it.tier == selectedTier }

    // 应用当前待确认的档位/参数变更（胶囊内"确认应用并生效"与宿主对话框"完成"键共用）
    fun applyPendingChange() {
        if (busy || (!hasPendingChange && !canRetryCompression)) return
        onApplyTier?.invoke(selectedTier, l2Rounds, customPercent)
    }

    Surface(
        shape = com.aiassistant.ui.components.EchoGlassPagePanelShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            if (com.aiassistant.ui.theme.LocalEchoThemeStyle.current.strongOutline) 1.6.dp else 1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Compress,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "请求组装压缩档位",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "当前: ${usage.compressionTier.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "压缩仅在组装发送至大模型的请求报文时生效，绝不物理改写或删除数据库中的聊天记录。每会话独立记忆。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 档位单选列表
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.aiassistant.domain.model.CompressionTier.values().forEach { tier ->
                    val isSelected = tier == selectedTier
                    val isCurrentSaved = tier == usage.compressionTier
                    val preview = usage.tierPreviews.firstOrNull { it.tier == tier }
                    val estTokens = preview?.estimatedTokens ?: 0
                    val savedTokens = preview?.tokensSaved ?: 0
                    val savedPercent = ((preview?.savingsPercent ?: 0f) * 100).toInt()

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) {
                                onSelectionChanged(selection.copy(tier = tier))
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectionChanged(selection.copy(tier = tier)) },
                                        enabled = !busy,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "${tier.name} · ${tier.displayName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isCurrentSaved) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "生效中",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "预估 ~$estTokens T",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (savedTokens > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "-$savedPercent%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = tier.detailLossNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // L2 档位提供 N 轮滑动选择 (4~32)
                            if (tier == com.aiassistant.domain.model.CompressionTier.L2 && isSelected) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "保留最近轮数 N：",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "最近 $l2Rounds 轮（${l2Rounds * 2} 条原文）",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = l2Rounds.toFloat(),
                                        onValueChange = { onSelectionChanged(selection.copy(recentRounds = Math.round(it))) },
                                        enabled = !busy,
                                        onValueChangeFinished = {
                                            onPreviewSettingsChanged?.invoke(l2Rounds, customPercent)
                                        },
                                        valueRange = 4f..32f,
                                        steps = 27,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp)
                                    )
                                }
                            }

                            // 两种比例含义不同：LC 保留原文，LT 截断最早轮次。
                            if ((tier == com.aiassistant.domain.model.CompressionTier.LC ||
                                    tier == com.aiassistant.domain.model.CompressionTier.LT) && isSelected) {
                                val isTruncation = tier == com.aiassistant.domain.model.CompressionTier.LT
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (isTruncation) "截断最早轮次的比例：" else "保留原文百分比：",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isTruncation) "截断最早 $customPercent%，保留约 ${100 - customPercent}%"
                                                else "保留 $customPercent% 原文（约压缩 ${100 - customPercent}%）",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = customPercent.toFloat(),
                                        onValueChange = { value ->
                                            val percent = (Math.round(value / com.aiassistant.domain.model.CompressionTierPolicy.STEP_CUSTOM_RETAIN_PERCENT) *
                                                com.aiassistant.domain.model.CompressionTierPolicy.STEP_CUSTOM_RETAIN_PERCENT)
                                                .coerceIn(
                                                    com.aiassistant.domain.model.CompressionTierPolicy.MIN_CUSTOM_RETAIN_PERCENT,
                                                    com.aiassistant.domain.model.CompressionTierPolicy.MAX_CUSTOM_RETAIN_PERCENT
                                                )
                                            onSelectionChanged(selection.copy(customPercent = percent))
                                        },
                                        enabled = !busy,
                                        onValueChangeFinished = {
                                            onPreviewSettingsChanged?.invoke(l2Rounds, customPercent)
                                        },
                                        valueRange = com.aiassistant.domain.model.CompressionTierPolicy.MIN_CUSTOM_RETAIN_PERCENT.toFloat()
                                            ..com.aiassistant.domain.model.CompressionTierPolicy.MAX_CUSTOM_RETAIN_PERCENT.toFloat(),
                                        steps = (com.aiassistant.domain.model.CompressionTierPolicy.MAX_CUSTOM_RETAIN_PERCENT -
                                            com.aiassistant.domain.model.CompressionTierPolicy.MIN_CUSTOM_RETAIN_PERCENT) /
                                            com.aiassistant.domain.model.CompressionTierPolicy.STEP_CUSTOM_RETAIN_PERCENT - 1,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp)
                                    )
                                    if (isTruncation) Text(
                                        text = "按完整轮次向下取整；置顶轮次与最近 1 轮始终保留，实际保留比例可能更高。不会生成或发送历史摘要。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 前后对比预览卡片与确认生效
            AnimatedVisibility(
                visible = hasPendingChange || canRetryCompression,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (canRetryCompression && !hasPendingChange) "摘要未完成，可用当前比例重试" else "前后对比预览（确认后生效）",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if ((currentPreview?.tokensSaved ?: 0) > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "预计释放 ~${currentPreview?.tokensSaved} T (-${((currentPreview?.savingsPercent ?: 0f) * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // 双条形对比：当前档位 vs 新档位（长度按基线归一化，直观呈现压缩幅度）
                        val baselineTokens = usage.estimatedInputTokens.coerceAtLeast(1)
                        ComparisonBarRow(
                            label = "当前 · ${usage.compressionTier.displayName}",
                            tokens = usage.estimatedInputTokens,
                            fraction = 1f,
                            barColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                            valueColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                        ComparisonBarRow(
                            label = "新档 · ${selectedTier.displayName}",
                            tokens = currentPreview?.estimatedTokens ?: 0,
                            fraction = ((currentPreview?.estimatedTokens ?: 0).toFloat() / baselineTokens)
                                .coerceIn(0.03f, 1f),
                            barColor = MaterialTheme.colorScheme.primary,
                            valueColor = MaterialTheme.colorScheme.primary,
                            highlight = true
                        )

                        Text(
                            text = "保留策略：${currentPreview?.retainedRoundsDesc ?: selectedTier.shortDesc}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "修剪策略：${selectedTier.detailLossNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { applyPendingChange() },
                                enabled = !busy,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (canRetryCompression && !hasPendingChange) "按当前比例重新压缩" else "确认应用并生效",
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 前后对比预览的单行对比条：标签 + 归一化长度条 + Token 数 */
@Composable
private fun ComparisonBarRow(
    label: String,
    tokens: Int,
    fraction: Float,
    barColor: Color,
    valueColor: Color,
    highlight: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "~$tokens T",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                color = valueColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(3.5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.5.dp))
                    .background(barColor)
            )
        }
    }
}

