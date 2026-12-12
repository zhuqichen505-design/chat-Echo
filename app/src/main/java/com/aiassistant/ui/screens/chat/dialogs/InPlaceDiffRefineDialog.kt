@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.aiassistant.ui.screens.chat.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.aiassistant.domain.model.InPlaceRefinePreset
import com.aiassistant.domain.model.Message
import com.aiassistant.ui.components.EchoGlassCard
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.MarkdownText
import com.aiassistant.ui.components.echoFilterChipBorder
import com.aiassistant.ui.components.echoFilterChipColors
import com.aiassistant.ui.components.echoShapeClick
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.rememberEchoSemanticColors
import com.aiassistant.utils.TextDiffHelper

/**
 * P2-2 双端通用（普通对话 + 创作对话）：带用户自定义提示的原地 Diff 精修弹窗。
 *
 * 特点：
 * 1. 支持「整条回复」或「点选任意自然段切片」局部改写，绝不误伤其余段落；
 * 2. 快捷方向标签仅作辅助，用户随时可写自定义修改提示，不再盲赌改写方向；
 * 3. 红绿行内 Diff 对照 + Markdown 改后成稿双预览 + 多候选切换 + 追问微调；
 * 4. 确认替换后原地更新消息，并将旧版本无损保存进该消息的变体切换历史，随时可撤销切回。
 */
@Composable
fun InPlaceDiffRefineDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    message: Message,
    initialPreset: InPlaceRefinePreset? = null,
    isRoleplay: Boolean = false,
    onDismiss: () -> Unit,
    onGenerate: (
        fullMessage: String,
        targetSlice: String,
        targetStartOffset: Int?,
        isWholeMessage: Boolean,
        presets: List<InPlaceRefinePreset>,
        customInstruction: String,
        previousCandidate: String?,
        followUpTweak: String?,
        onResult: (Result<String>) -> Unit
    ) -> Unit,
    onApply: (newFullContent: String) -> Unit
) {
    val paragraphs = remember(message.id, message.content) {
        TextDiffHelper.splitParagraphs(message.content)
    }
    var refineWholeMessage by remember(message.id) { mutableStateOf(true) }
    var selectedParagraphIndex by remember(message.id) { mutableIntStateOf(0) }
    var selectedPresets by remember(message.id, initialPreset) {
        mutableStateOf(if (initialPreset != null) setOf(initialPreset) else emptySet())
    }
    var customInstruction by remember(message.id) { mutableStateOf("") }
    var followUpTweak by remember(message.id) { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var activeRequestId by remember(message.id) { mutableIntStateOf(0) }
    var isDisposed by remember(message.id) { mutableStateOf(false) }
    DisposableEffect(message.id) {
        onDispose { isDisposed = true }
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var candidates by remember(message.id) { mutableStateOf<List<String>>(emptyList()) }
    var activeCandidateIndex by remember(message.id) { mutableIntStateOf(0) }
    var showDiffView by remember { mutableStateOf(true) }
    val scrollState = rememberScrollState()

    val activeSlice = remember(refineWholeMessage, selectedParagraphIndex, paragraphs, message.content) {
        if (refineWholeMessage || paragraphs.isEmpty()) {
            TextDiffHelper.ParagraphSlice(0, message.content, 0, message.content.length)
        } else {
            paragraphs[selectedParagraphIndex.coerceIn(0, paragraphs.lastIndex)]
        }
    }
    val activeCandidate = candidates.getOrNull(activeCandidateIndex)
    val diffChunks by produceState<List<TextDiffHelper.DiffSegment>>(
        initialValue = emptyList(),
        key1 = activeSlice.text,
        key2 = activeCandidate
    ) {
        value = if (activeCandidate != null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                TextDiffHelper.computeDiff(activeSlice.text, activeCandidate)
            }
        } else {
            emptyList()
        }
    }
    val diffStats = remember(diffChunks) { TextDiffHelper.summarize(diffChunks) }
    val semanticColors = rememberEchoSemanticColors()
    val canGenerate = !isGenerating && (customInstruction.isNotBlank() || selectedPresets.isNotEmpty())

    LaunchedEffect(candidates.size) {
        if (candidates.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    fun triggerGenerate(isFollowUp: Boolean) {
        if (isGenerating) return
        val prev = if (isFollowUp) activeCandidate else null
        val tweak = if (isFollowUp) followUpTweak.trim().ifBlank { null } else null
        if (!isFollowUp && customInstruction.isBlank() && selectedPresets.isEmpty()) {
            errorMessage = "请至少输入一句修改要求，或选择一个快捷方向"
            return
        }
        val whole = refineWholeMessage || paragraphs.size <= 1
        val reqId = ++activeRequestId
        isGenerating = true
        errorMessage = null
        onGenerate(
            message.content,
            activeSlice.text,
            if (whole) null else activeSlice.startOffset,
            whole,
            selectedPresets.toList(),
            customInstruction.trim(),
            prev,
            tweak
        ) { result ->
            if (isDisposed || reqId != activeRequestId) return@onGenerate
            isGenerating = false
            result.onSuccess { generated ->
                candidates = candidates + generated
                activeCandidateIndex = candidates.lastIndex
                if (isFollowUp) followUpTweak = ""
            }.onFailure { err ->
                errorMessage = err.message ?: "精修生成失败，请重试"
            }
        }
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = {
            activeRequestId++
            isGenerating = false
            onDismiss()
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("原地精修（自定义提示 + Diff）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "不新增对话气泡，确认替换后自动保留旧版在版本切换中可随时撤销",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.md)
            ) {
                // 1. 改写范围（整条 vs 指定自然段）
                if (paragraphs.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                        Text("改写范围", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)) {
                            FilterChip(
                                selected = refineWholeMessage,
                                onClick = {
                                    if (!isGenerating) {
                                        refineWholeMessage = true
                                        candidates = emptyList()
                                    }
                                },
                                label = { Text("整条回复（${message.content.length}字）", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(refineWholeMessage)
                            )
                            FilterChip(
                                selected = !refineWholeMessage,
                                onClick = {
                                    if (!isGenerating) {
                                        refineWholeMessage = false
                                        candidates = emptyList()
                                    }
                                },
                                label = { Text("指定段落（共${paragraphs.size}段）", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(!refineWholeMessage)
                            )
                        }

                        AnimatedVisibility(visible = !refineWholeMessage) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                paragraphs.forEachIndexed { idx, para ->
                                    val isSelected = idx == selectedParagraphIndex
                                    Surface(
                                        shape = EchoTokens.Radius.shapeSm,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.2.dp else 0.8.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .echoShapeClick(EchoTokens.Radius.shapeSm) {
                                                if (!isGenerating) {
                                                    selectedParagraphIndex = idx
                                                    candidates = emptyList()
                                                }
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "第 ${idx + 1} 段 · ${para.text.length} 字",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = para.text.replace('\n', ' '),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. 快捷方向芯片（可选多选，仅辅助绝不自动提交）
                Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                    Text("快捷修改方向（可选，可与下方自定义提示叠加）", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InPlaceRefinePreset.entries.forEach { preset ->
                            val selected = preset in selectedPresets
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedPresets = if (selected) selectedPresets - preset else selectedPresets + preset
                                },
                                label = { Text(preset.displayName, style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(selected)
                            )
                        }
                    }
                }

                // 3. 用户自定义修改提示（核心可控输入）
                OutlinedTextField(
                    value = customInstruction,
                    onValueChange = {
                        customInstruction = it
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("自定义修改提示（直接告诉模型往哪改）") },
                    placeholder = {
                        Text(
                            if (isRoleplay) "例如：删掉结尾说教、把心理描写改成动作细节、语气再冷淡克制一点…"
                            else "例如：删掉开头客套、把结论提前到第一句、代码示例加上异常处理注释…"
                        )
                    },
                    minLines = 2,
                    maxLines = 5,
                    shape = EchoTokens.Radius.shapeSm
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        enabled = canGenerate,
                        onClick = { triggerGenerate(isFollowUp = false) }
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("正在生成精修预览…")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (candidates.isEmpty()) "生成精修预览" else "再生成一个新方案")
                        }
                    }
                }

                errorMessage?.let { err ->
                    Surface(
                        shape = EchoTokens.Radius.shapeSm,
                        color = semanticColors.error.container.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, semanticColors.error.border.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.error.main,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // 4. 红绿 Diff 对照预览 & 改后成稿 & 候选切换 & 追问微调
                if (activeCandidate != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("精修结果", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (candidates.size > 1) {
                                    candidates.indices.forEach { idx ->
                                        val selected = idx == activeCandidateIndex
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.echoShapeClick(RoundedCornerShape(999.dp)) { activeCandidateIndex = idx }
                                        ) {
                                            Text(
                                                text = "方案 ${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (diffStats.hasChanges) {
                                Text(
                                    text = "+${diffStats.addedChars} 字 / -${diffStats.deletedChars} 字",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)
                        ) {
                            FilterChip(
                                selected = showDiffView,
                                onClick = { showDiffView = true },
                                label = { Text("红绿对照 (Diff)", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(showDiffView)
                            )
                            FilterChip(
                                selected = !showDiffView,
                                onClick = { showDiffView = false },
                                label = { Text("改后成稿", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(!showDiffView)
                            )
                        }

                        if (!diffStats.hasChanges) {
                            Surface(
                                shape = EchoTokens.Radius.shapeSm,
                                color = semanticColors.error.container.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, semanticColors.error.border.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "当前方案与原文完全一致，未产生修改",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.error.main,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        } else if (showDiffView) {
                            Text(
                                text = "红删线 = 删去 · 绿底 = 新增",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    EchoGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = EchoTokens.Radius.shapeMd,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showDiffView) {
                                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                val diffDeleteText = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
                                val diffDeleteBg = if (isDarkTheme) Color(0xFF7F1D1D).copy(alpha = 0.48f) else Color(0xFFFEE2E2)
                                val diffInsertText = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF047857)
                                val diffInsertBg = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.48f) else Color(0xFFD1FAE5)
                                val annotated = remember(diffChunks, isDarkTheme) {
                                    buildAnnotatedString {
                                        diffChunks.forEach { chunk ->
                                            when (chunk.op) {
                                                TextDiffHelper.DiffOp.EQUAL -> append(chunk.text)
                                                TextDiffHelper.DiffOp.DELETE -> withStyle(
                                                    SpanStyle(
                                                        color = diffDeleteText,
                                                        background = diffDeleteBg,
                                                        textDecoration = TextDecoration.LineThrough
                                                    )
                                                ) { append(chunk.text) }
                                                TextDiffHelper.DiffOp.INSERT -> withStyle(
                                                    SpanStyle(
                                                        color = diffInsertText,
                                                        background = diffInsertBg,
                                                        fontWeight = FontWeight.Medium,
                                                        textDecoration = TextDecoration.Underline
                                                    )
                                                ) { append(chunk.text) }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = annotated,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                MarkdownText(
                                    content = activeCandidate,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 迭代微调输入框
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = followUpTweak,
                            onValueChange = { followUpTweak = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("还差一点？补充微调要求（如：再简短两句）") },
                            singleLine = true,
                            shape = EchoTokens.Radius.shapeSm
                        )
                        OutlinedButton(
                            enabled = !isGenerating && followUpTweak.isNotBlank(),
                            onClick = { triggerGenerate(isFollowUp = true) }
                        ) {
                            Text("微调")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isGenerating && activeCandidate != null && diffStats.hasChanges,
                onClick = {
                    val chosen = activeCandidate ?: return@Button
                    val fullUpdated = if (refineWholeMessage || paragraphs.size <= 1) {
                        chosen
                    } else {
                        TextDiffHelper.replaceSlice(message.content, activeSlice.startOffset, activeSlice.endOffset, chosen)
                    }
                    onApply(fullUpdated)
                }
            ) {
                Text("确认原地替换")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    activeRequestId++
                    isGenerating = false
                    onDismiss()
                }
            ) {
                Text(if (isGenerating) "取消等待" else "取消")
            }
        }
    )
}
