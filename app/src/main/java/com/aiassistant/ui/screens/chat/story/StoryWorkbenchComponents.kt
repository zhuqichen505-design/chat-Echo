@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.aiassistant.ui.screens.chat.story

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiassistant.AiAssistantApp
import com.aiassistant.domain.model.*
import com.aiassistant.ui.components.*
import com.aiassistant.ui.screens.settings.RegexRuleEditDialog
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.rememberEchoSemanticColors
import com.aiassistant.utils.EchoRegexEngine
import com.aiassistant.utils.RoleplaySmartParser
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 创作模式专属轻量顶部/输入区状态 HUD 条（绝不出现在普通对话中）。
 * 采用横滑胶囊，保证在任意屏幕宽度和 15 套主题下都简洁克制、不抢正文阅读视线。
 */
@Composable
fun StoryStudioHudStrip(
    studioState: StoryStudioState,
    directorNote: String,
    activeModeChips: String?,
    onOpenChapters: () -> Unit,
    onOpenDirectorQuick: () -> Unit,
    onOpenWritingStudio: () -> Unit,
    onRunOocCheck: () -> Unit,
    onOpenWorldBookInspector: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeChapter = remember(studioState.chapters, studioState.activeChapterId) {
        studioState.chapters.firstOrNull { it.id == studioState.activeChapterId }
            ?: studioState.chapters.firstOrNull { it.status == ChapterStatus.WRITING.code }
            ?: studioState.chapters.lastOrNull()
    }
    val openForeshadowCount = remember(studioState.foreshadowings) {
        studioState.foreshadowings.count { it.status != ForeshadowingStatus.RESOLVED.code }
    }
    val selectedChipCount = remember(activeModeChips) {
        activeModeChips.orEmpty().split(",").count { it.isNotBlank() }
    }
    val hasDirectorActive = directorNote.isNotBlank() || selectedChipCount > 0
    val wbHitCount = studioState.lastWorldBookResult?.entries?.size ?: 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = EchoTokens.Spacing.md, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StoryHudPill(
            icon = Icons.AutoMirrored.Filled.MenuBook,
            label = activeChapter?.let { "第${it.chapterIndex}章 · ${it.title.take(8)}" } ?: "章节大纲",
            highlighted = activeChapter != null,
            onClick = onOpenChapters
        )

        StoryHudPill(
            icon = Icons.Default.MovieFilter,
            label = when {
                directorNote.isNotBlank() && selectedChipCount > 0 -> "导演 · ${selectedChipCount}标签"
                directorNote.isNotBlank() -> "导演便签已设"
                selectedChipCount > 0 -> "风格 · ${selectedChipCount}项"
                else -> "导演便签"
            },
            highlighted = hasDirectorActive,
            onClick = onOpenDirectorQuick
        )

        StoryHudPill(
            icon = Icons.Default.Brush,
            label = studioState.prosePriorityMode.displayName,
            highlighted = studioState.prosePriorityMode != ProsePriorityMode.BALANCED || studioState.styleDnaProfile != null,
            onClick = onOpenWritingStudio
        )

        if (openForeshadowCount > 0) {
            StoryHudPill(
                icon = Icons.Default.BookmarkBorder,
                label = "未回收伏笔 $openForeshadowCount",
                highlighted = true,
                onClick = onOpenChapters
            )
        }

        if (wbHitCount > 0) {
            StoryHudPill(
                icon = Icons.Default.Visibility,
                label = "世界书 $wbHitCount 条",
                highlighted = false,
                onClick = onOpenWorldBookInspector
            )
        }

        StoryHudPill(
            icon = Icons.Default.FactCheck,
            label = when {
                studioState.isRunningOocCheck -> "审校中…"
                studioState.oocCheckResult != null -> "一致性 ${studioState.oocCheckResult.score}分"
                else -> "OOC 质检"
            },
            highlighted = studioState.oocCheckResult != null,
            onClick = { if (studioState.oocCheckResult != null) onOpenWritingStudio() else onRunOocCheck() }
        )
    }
}

@Composable
private fun StoryHudPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.68f)
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = 0.8.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier.echoShapeClick(RoundedCornerShape(999.dp), onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = contentColor)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 导演便签与快捷风格芯片快速弹窗（创作模式随时可用；普通对话仅当用户在设置中主动开启开关后显示）。
 */
@Composable
fun DirectorNoteQuickDialog(
    hazeState: HazeState,
    initialNote: String,
    activeModeChips: String?,
    onDismiss: () -> Unit,
    onSave: (note: String, chipIds: String?) -> Unit
) {
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var selectedChips by remember(activeModeChips) {
        mutableStateOf(
            activeModeChips.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        )
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MovieFilter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("导演便签与快捷风格", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "注入在上下文末端（Zone 3），随改随生效且不会破坏长对话缓存",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.md)
            ) {
                Text("快捷风格芯片（可多选叠加）", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EchoModeChip.entries.forEach { chip ->
                        val selected = chip.id in selectedChips
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedChips = if (selected) selectedChips - chip.id else selectedChips + chip.id
                            },
                            label = { Text(chip.label, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(selected)
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("本会话导演便签（留空即清除）") },
                    placeholder = { Text("例如：本段放慢节奏，重点刻画雨夜环境音和角色的克制神态…") },
                    minLines = 3,
                    maxLines = 6,
                    shape = EchoTokens.Radius.shapeSm
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(note.trim(), selectedChips.joinToString(",").ifBlank { null })
                onDismiss()
            }) {
                Text("应用")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (note.isNotBlank() || selectedChips.isNotEmpty()) {
                    TextButton(onClick = {
                        onSave("", null)
                        onDismiss()
                    }) {
                        Text("清空")
                    }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

/**
 * P1-3 世界书命中透视诊断弹窗：列出每条词条的触发/跳过原因、关键词、粘滞/冷却剩余轮数与递归层数。
 */
@Composable
fun WorldBookHitInspectorDialog(
    hazeState: HazeState,
    result: WorldBookActivation.Result?,
    onDismiss: () -> Unit
) {
    val semantic = rememberEchoSemanticColors()
    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("世界书命中透视", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (result != null) {
                            "共选中 ${result.entries.size} 条 · 约 ${result.estimatedTokens} tokens（含常驻、触发、粘滞与递归）"
                        } else {
                            "尚无本轮扫描记录，发送一条消息后将自动展示完整命中链路"
                        },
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (result == null || result.decisions.isEmpty()) {
                    Text(
                        text = "当前会话暂无世界书评估记录。请确认已开启世界书开关、启用了对应书目和词条，并发送一轮消息。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val selectedIds = remember(result) { result.entries.map { it.id }.toSet() }
                    val ordered = remember(result, selectedIds) {
                        result.decisions.sortedByDescending { it.entry.id in selectedIds }
                    }
                    ordered.forEach { d ->
                        val isSelected = d.entry.id in selectedIds
                        val (badgeText, badgeColor) = when (d.reason) {
                            WorldBookActivation.Reason.CONSTANT -> "常驻注入" to MaterialTheme.colorScheme.primary
                            WorldBookActivation.Reason.KEYWORD -> "关键词命中" to semantic.success.main
                            WorldBookActivation.Reason.STICKY -> "粘滞留存" to MaterialTheme.colorScheme.secondary
                            WorldBookActivation.Reason.RECURSIVE -> "递归 L${d.recursionDepth}" to MaterialTheme.colorScheme.tertiary
                            WorldBookActivation.Reason.COOLDOWN -> "冷却跳过" to semantic.warning.main
                            WorldBookActivation.Reason.DELAY -> "延迟未到" to semantic.warning.main
                            WorldBookActivation.Reason.PROBABILITY_SKIPPED -> "概率未中" to MaterialTheme.colorScheme.onSurfaceVariant
                            WorldBookActivation.Reason.SECONDARY_REJECTED -> "副键不符" to MaterialTheme.colorScheme.onSurfaceVariant
                            WorldBookActivation.Reason.OVER_BUDGET -> "超出预算" to semantic.error.main
                            WorldBookActivation.Reason.NO_MATCH -> "未命中" to MaterialTheme.colorScheme.onSurfaceVariant
                            WorldBookActivation.Reason.DISABLED -> "已停用" to MaterialTheme.colorScheme.onSurfaceVariant
                            WorldBookActivation.Reason.EMPTY -> "内容空白" to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = EchoTokens.Radius.shapeSm,
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (isSelected) badgeColor.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = d.entry.name.ifBlank { "未命名词条" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                val detailLine = buildList {
                                    if (!d.matchedKey.isNullOrBlank()) add("命中词「${d.matchedKey}」")
                                    if (d.remainingStickyTurns > 0) add("粘滞剩 ${d.remainingStickyTurns} 轮")
                                    if (d.remainingCooldownTurns > 0) add("冷却剩 ${d.remainingCooldownTurns} 轮")
                                    add("槽位 ${WorldBookInsertionPosition.fromCode(d.entry.insertionPosition).displayName}")
                                }.joinToString(" · ")
                                Text(
                                    text = detailLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("关闭") }
        }
    )
}

/**
 * 创作工作台 · 「写作」Tab 内的文风 DNA、导演便签、AI 套话与 OOC 副通道审校模块。
 */
@Composable
fun StoryProseAndOocSection(
    hazeState: HazeState,
    studioState: StoryStudioState,
    studioActions: StoryStudioActions,
    directorNote: String,
    activeModeChips: String?,
    onDirectorNoteChange: (String) -> Unit,
    onActiveModeChipsChange: (String?) -> Unit
) {
    val context = LocalContext.current
    val personalizationManager = remember { AiAssistantApp.instance.personalizationManager }
    var pSettings by remember { mutableStateOf(personalizationManager.getSettings()) }
    var showStyleExtractDialog by remember { mutableStateOf(false) }
    var showClicheConfig by remember { mutableStateOf(false) }
    val semantic = rememberEchoSemanticColors()

    // 1. 导演便签与即时风格芯片（Zone 3 缓存友好）
    EchoSectionHeader(
        title = "本轮导演指令与风格芯片",
        subtitle = "挂载在上下文尾槽（Zone 3），即时微调文风节奏且不伤前缀缓存"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            val selectedIds = remember(activeModeChips) {
                activeModeChips.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EchoModeChip.entries.forEach { chip ->
                    val selected = chip.id in selectedIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) selectedIds - chip.id else selectedIds + chip.id
                            onActiveModeChipsChange(next.joinToString(",").ifBlank { null })
                        },
                        label = { Text(chip.label, style = MaterialTheme.typography.labelSmall) },
                        colors = echoFilterChipColors(),
                        border = echoFilterChipBorder(selected)
                    )
                }
            }
            OutlinedTextField(
                value = directorNote,
                onValueChange = onDirectorNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("导演便签（可选）") },
                placeholder = { Text("例如：加强雨声与冷光的环境细节，对话留白不要把话说满…") },
                minLines = 2,
                maxLines = 4,
                shape = EchoTokens.Radius.shapeSm
            )
        }
    }

    // 2. 文风 DNA、创作优先级与套话防线
    EchoSectionHeader(
        title = "文风控制与去 AI 套话防线",
        subtitle = "用样章提炼 Style DNA 替代空泛形容词，并控制文风与设定的权重平衡"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.md)
        ) {
            // 文风 DNA 与创作优先级注入开关（默认关闭）
            EchoSettingRow(
                title = "将文风 DNA 与创作优先级注入上下文（默认关闭）",
                subtitle = "开启后将下方创作优先级模式与样章文风卡自动写入故事系统提示词；关闭后保留配置但不注入",
                icon = Icons.Default.Brush,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.enableStyleDnaInjection,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(enableStyleDnaInjection = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("创作优先级模式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProsePriorityMode.entries.forEach { mode ->
                        val selected = studioState.prosePriorityMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { studioActions.onUpdateProsePriorityMode(mode) },
                            label = { Text(mode.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(selected)
                        )
                    }
                }
                Text(
                    text = studioState.prosePriorityMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Style DNA 样章风格卡
            val dna = studioState.styleDnaProfile
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("样章文风卡（Style DNA）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = dna?.title?.ifBlank { "已提炼专属文风基因" } ?: "粘贴 300~2000 字喜欢的样章，自动提炼节奏、句式与避讳词",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (dna != null) {
                        TextButton(onClick = { studioActions.onUpdateStyleDna(null) }) { Text("清除") }
                    }
                    FilledTonalButton(onClick = { showStyleExtractDialog = true }) {
                        Text(if (dna == null) "提炼样章" else "重新提炼")
                    }
                }
            }
            if (dna != null) {
                Surface(
                    shape = EchoTokens.Radius.shapeSm,
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (dna.sentenceRhythm.isNotBlank()) Text("句式节奏：${dna.sentenceRhythm}", style = MaterialTheme.typography.bodySmall)
                        if (dna.sensoryFocus.isNotBlank()) Text("感官意象：${dna.sensoryFocus}", style = MaterialTheme.typography.bodySmall)
                        if (dna.dialogueRatio.isNotBlank()) Text("对白特点：${dna.dialogueRatio}", style = MaterialTheme.typography.bodySmall)
                        if (dna.avoidHabits.isNotBlank()) Text("规避表达：${dna.avoidHabits}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // AI 套话检测开关
            EchoSettingRow(
                title = "正文 AI 套话提示（默认关闭）",
                subtitle = "开启后自动检测常见中文 AI 套话并在气泡下方给出「原地去套话」快捷入口",
                icon = Icons.Default.Spellcheck,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.aiClicheHighlightEnabled,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(aiClicheHighlightEnabled = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }
            if (pSettings.aiClicheHighlightEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "当前黑名单：内置 ${com.aiassistant.utils.ProseStyleEngine.DEFAULT_CHINESE_CLICHES.size} 项 + 自定义词表",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { showClicheConfig = !showClicheConfig }) {
                        Text(if (showClicheConfig) "收起词表" else "编辑词表")
                    }
                }
                AnimatedVisibility(visible = showClicheConfig) {
                    OutlinedTextField(
                        value = pSettings.aiClicheBlacklist,
                        onValueChange = { raw ->
                            val updated = pSettings.copy(aiClicheBlacklist = raw)
                            personalizationManager.saveSettings(updated)
                            pSettings = updated
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("补充套话黑名单（逗号或换行分隔）") },
                        placeholder = { Text("例如：不禁微微一笑, 空气仿佛凝固, 眼底闪过一丝") },
                        minLines = 2,
                        maxLines = 4,
                        shape = EchoTokens.Radius.shapeSm
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // 角色与世界书 Codex 演进注入开关（默认关闭）
            EchoSettingRow(
                title = "注入角色与世界书 Codex 演进档案（默认关闭）",
                subtitle = "开启后按当前章节与时间线自动附加角色和世界书词条的阶段变化补丁",
                icon = Icons.Default.Timeline,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.enableCodexProgressionInjection,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(enableCodexProgressionInjection = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // 创作顶部 HUD 状态条显示开关（默认关闭）
            EchoSettingRow(
                title = "显示创作对话顶部状态条 HUD（默认关闭）",
                subtitle = "开启后在创作输入框上方显示章节、导演便签、伏笔与 OOC 快捷胶囊",
                icon = Icons.Default.ViewCarousel,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.showStoryStudioHud,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(showStoryStudioHud = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }
        }
    }

    // 3. 手动 OOC / 设定一致性副通道审校
    EchoSectionHeader(
        title = "设定一致性与 OOC 副通道审校",
        subtitle = "独立调用辅助模型检查最新一轮正文是否违背人设、规则、时间线或遗漏伏笔（不插入聊天记录）"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("按需质检最新一轮正文", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "绝不每轮自动跑、不浪费额度，想查时点一下即可",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    enabled = !studioState.isRunningOocCheck,
                    onClick = studioActions.onRunOocCheck
                ) {
                    if (studioState.isRunningOocCheck) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("审校中…")
                    } else {
                        Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("开始审校")
                    }
                }
            }

            studioState.oocCheckResult?.let { res ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val scoreColor = when {
                            res.score >= 85 -> semantic.success.main
                            res.score >= 65 -> semantic.warning.main
                            else -> semantic.error.main
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = scoreColor.copy(alpha = 0.15f)) {
                            Text(
                                text = "一致性 ${res.score} / 100",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        if (res.modelName.isNotBlank()) {
                            Text(res.modelName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = studioActions.onClearOocCheck) { Text("清除结果") }
                }
                Text(res.summary, style = MaterialTheme.typography.bodySmall)
                res.issues.forEach { issue ->
                    val sevColor = when (issue.severity) {
                        "HIGH" -> semantic.error.main
                        "LOW" -> MaterialTheme.colorScheme.primary
                        else -> semantic.warning.main
                    }
                    Surface(
                        shape = EchoTokens.Radius.shapeSm,
                        color = sevColor.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, sevColor.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "[${issue.category}] ${issue.description}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (issue.suggestion.isNotBlank()) {
                                Text(
                                    text = "建议：${issue.suggestion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (studioActions.onOpenInPlaceRefineLatest != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { studioActions.onOpenInPlaceRefineLatest.invoke(InPlaceRefinePreset.REWRITE) }) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("带意见原地精修最新一轮")
                        }
                    }
                }
            }
        }
    }

    if (showStyleExtractDialog) {
        StyleDnaExtractDialog(
            hazeState = hazeState,
            onDismiss = { showStyleExtractDialog = false },
            onExtract = { sample, onDone ->
                studioActions.onExtractStyleDna(sample) { res ->
                    onDone(res)
                    res.onSuccess {
                        showStyleExtractDialog = false
                        Toast.makeText(context, "样章文风卡已提炼并应用", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun StyleDnaExtractDialog(
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onExtract: (String, (Result<StyleDnaProfile>) -> Unit) -> Unit
) {
    var sampleText by remember { mutableStateOf("") }
    var isExtracting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var activeRequestId by remember { mutableIntStateOf(0) }
    var isDisposed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { isDisposed = true }
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = {
            activeRequestId++
            isExtracting = false
            onDismiss()
        },
        title = { Text("粘贴样章提炼文风 DNA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "粘贴 300~2000 字你欣赏的小说片段或自己的代表段落，系统将提炼句式节奏、感官意象、对白风格与避讳套话，作为本故事的 Style DNA。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it; errorMsg = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp),
                    placeholder = { Text("在此粘贴样章正文（至少 80 字）…") },
                    shape = EchoTokens.Radius.shapeSm
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = !isExtracting && sampleText.trim().length >= 80,
                onClick = {
                    val reqId = ++activeRequestId
                    isExtracting = true
                    errorMsg = null
                    onExtract(sampleText) { res ->
                        if (isDisposed || reqId != activeRequestId) return@onExtract
                        isExtracting = false
                        res.onFailure { errorMsg = it.message ?: "提炼失败" }
                    }
                }
            ) {
                Text(if (isExtracting) "提炼中…" else "开始提炼")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    activeRequestId++
                    isExtracting = false
                    onDismiss()
                }
            ) { Text(if (isExtracting) "取消等待" else "取消") }
        }
    )
}

/**
 * 创作工作台 · 「章节」Tab：章节大纲 + 场景节拍 Checklist + 伏笔账本 + 分章拆书 + Markdown/EPUB 导出。
 */
@Composable
fun StoryChaptersAndForeshadowingTab(
    hazeState: HazeState,
    bookTitle: String,
    studioState: StoryStudioState,
    studioActions: StoryStudioActions,
    onJumpBackToStory: (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val personalizationManager = remember { AiAssistantApp.instance.personalizationManager }
    var pSettings by remember { mutableStateOf(personalizationManager.getSettings()) }
    var editingChapter by remember { mutableStateOf<StoryChapter?>(null) }
    var isAddingChapter by remember { mutableStateOf(false) }
    var editingForeshadowing by remember { mutableStateOf<ForeshadowingItem?>(null) }
    var isAddingForeshadowing by remember { mutableStateOf(false) }
    var foreshadowFilter by remember { mutableStateOf<String?>(null) }
    var showBookAnalyzer by remember { mutableStateOf(false) }

    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val md = studioActions.onBuildMarkdownExport()
                    val outputStream = checkNotNull(context.contentResolver.openOutputStream(uri)) {
                        "无法打开目标文件输出流"
                    }
                    outputStream.use { it.write(md.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "已导出 Markdown 书稿", Toast.LENGTH_SHORT).show()
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导出失败：${err.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val exportEpubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val bytes = studioActions.onBuildEpubExport()
                    val outputStream = checkNotNull(context.contentResolver.openOutputStream(uri)) {
                        "无法打开目标文件输出流"
                    }
                    outputStream.use { it.write(bytes) }
                }.onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "已导出 EPUB 电子书", Toast.LENGTH_SHORT).show()
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导出失败：${err.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val completedChapters = remember(studioState.chapters) {
        studioState.chapters.count { it.status == ChapterStatus.COMPLETED.code }
    }
    val openForeshadowings = remember(studioState.foreshadowings) {
        studioState.foreshadowings.count { it.status != ForeshadowingStatus.RESOLVED.code }
    }

    // 1. 书稿总览卡
    EchoGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = EchoTokens.Radius.shapeMd,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(bookTitle.ifBlank { "未命名作品" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${studioState.chapters.size} 章（已完成 $completedChapters）· 正文约 ${studioState.totalStoryWordCount} 字 · 未回收伏笔 $openForeshadowings 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(onClick = { isAddingChapter = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("新建章节")
                }
                OutlinedButton(onClick = { showBookAnalyzer = true }) {
                    Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分章拆书导入")
                }
                OutlinedButton(onClick = { exportMdLauncher.launch("${bookTitle.ifBlank { "story" }}.md") }) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("导出 MD")
                }
                OutlinedButton(onClick = { exportEpubLauncher.launch("${bookTitle.ifBlank { "story" }}.epub") }) {
                    Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("导出 EPUB")
                }
            }
        }
    }

    // 2. 章节与场景节拍列表
    EchoSectionHeader(
        title = "章节目录与场景节拍（Beat Sheet）",
        subtitle = "可管理章节细纲与节拍；开启下方开关后才会将当前章细纲、未完成节拍与已完结章摘要注入上下文"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = EchoTokens.Spacing.md, vertical = 6.dp)) {
            EchoSettingRow(
                title = "自动将章节细纲与节拍注入上下文（默认关闭）",
                subtitle = "关闭时仅作大纲备忘，绝不向模型提示词注入章节细纲、场景节拍或完结章摘要",
                icon = Icons.Default.FormatListNumbered,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.enableChapterBeatInjection,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(enableChapterBeatInjection = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }
        }
    }
    if (studioState.chapters.isEmpty()) {
        EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                Text("尚未规划章节大纲", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    "你可以新建第一章并拆出 3~5 个场景节拍，或直接通过「分章拆书」导入已有长篇。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)) {
            studioState.chapters.forEach { chapter ->
                val isActive = chapter.id == studioState.activeChapterId
                val beats = remember(chapter.beatSheetJson) { chapter.parseBeats() }
                val statusEnum = ChapterStatus.fromCode(chapter.status)
                EchoGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeMd,
                    containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "第 ${chapter.chapterIndex} 章 · ${chapter.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (isActive) "当前写作章" else statusEnum.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "目标 ${chapter.targetWords} 字 · 节拍 ${beats.count { it.isCompleted }}/${beats.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isActive) {
                                    TextButton(onClick = { studioActions.onSetActiveChapter(chapter.id) }) { Text("设为当前") }
                                }
                                IconButton(onClick = { editingChapter = chapter }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑章节", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { studioActions.onDeleteChapter(chapter) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除章节", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        if (chapter.outline.isNotBlank()) {
                            Text(chapter.outline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (beats.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                beats.forEach { beat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .echoShapeClick(EchoTokens.Radius.shapeSm) {
                                                studioActions.onToggleBeat(chapter, beat.id)
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = beat.isCompleted,
                                            onCheckedChange = { studioActions.onToggleBeat(chapter, beat.id) },
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = beat.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = if (beat.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (beat.detail.isNotBlank()) {
                                                Text(
                                                    text = beat.detail,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isActive) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                FilledTonalButton(onClick = {
                                    onJumpBackToStory {
                                        studioActions.onContinueByBeat()
                                    }
                                }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("按待写节拍续写")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. 伏笔账本
    EchoSectionHeader(
        title = "伏笔追踪账本",
        subtitle = "记录已埋设与已回收伏笔；开启下方开关后才会将未回收伏笔注入故事系统提示"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            EchoSettingRow(
                title = "自动将未回收伏笔注入上下文（默认关闭）",
                subtitle = "关闭时仅作本地伏笔备忘，绝不自动写入故事提示词",
                icon = Icons.Default.BookmarkBorder,
                contentPaddingHorizontal = 0.dp
            ) {
                EchoSwitch(
                    checked = pSettings.enableForeshadowingInjection,
                    onCheckedChange = { enabled ->
                        val updated = pSettings.copy(enableForeshadowingInjection = enabled)
                        personalizationManager.saveSettings(updated)
                        pSettings = updated
                    }
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = foreshadowFilter == null,
                        onClick = { foreshadowFilter = null },
                        label = { Text("全部 (${studioState.foreshadowings.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = echoFilterChipColors(),
                        border = echoFilterChipBorder(foreshadowFilter == null)
                    )
                    ForeshadowingStatus.entries.forEach { st ->
                        val selected = foreshadowFilter == st.code
                        FilterChip(
                            selected = selected,
                            onClick = { foreshadowFilter = if (selected) null else st.code },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(selected)
                        )
                    }
                }
                IconButton(onClick = { isAddingForeshadowing = true }) {
                    Icon(Icons.Default.Add, contentDescription = "新增伏笔", tint = MaterialTheme.colorScheme.primary)
                }
            }

            val filtered = remember(studioState.foreshadowings, foreshadowFilter) {
                if (foreshadowFilter == null) studioState.foreshadowings
                else studioState.foreshadowings.filter { it.status == foreshadowFilter }
            }
            if (filtered.isEmpty()) {
                Text(
                    "暂无对应状态的伏笔记录，点击右上角「+」登记悬念与埋点。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filtered.forEach { item ->
                    val statusEnum = ForeshadowingStatus.fromCode(item.status)
                    Surface(
                        shape = EchoTokens.Radius.shapeSm,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            statusEnum.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (item.description.isNotBlank()) {
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (item.plantedAtLabel.isNotBlank() || item.resolutionNote.isNotBlank()) {
                                    Text(
                                        listOfNotNull(
                                            item.plantedAtLabel.takeIf { it.isNotBlank() }?.let { "埋点：$it" },
                                            item.resolutionNote.takeIf { it.isNotBlank() }?.let { "回收：$it" }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { editingForeshadowing = item }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { studioActions.onDeleteForeshadowing(item) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (isAddingChapter || editingChapter != null) {
        StoryChapterEditDialog(
            hazeState = hazeState,
            chapter = editingChapter,
            defaultIndex = (studioState.chapters.maxOfOrNull { it.chapterIndex } ?: 0) + 1,
            onDismiss = { isAddingChapter = false; editingChapter = null },
            onSave = { ch ->
                studioActions.onSaveChapter(ch)
                isAddingChapter = false
                editingChapter = null
            }
        )
    }

    if (isAddingForeshadowing || editingForeshadowing != null) {
        ForeshadowingEditDialog(
            hazeState = hazeState,
            item = editingForeshadowing,
            onDismiss = { isAddingForeshadowing = false; editingForeshadowing = null },
            onSave = { it ->
                studioActions.onSaveForeshadowing(it)
                isAddingForeshadowing = false
                editingForeshadowing = null
            }
        )
    }

    if (showBookAnalyzer) {
        BookChapterAnalyzerDialog(
            hazeState = hazeState,
            isAnalyzing = studioState.isAnalyzingBook,
            progressText = studioState.bookAnalysisProgress,
            onDismiss = { showBookAnalyzer = false },
            onStart = { raw, offset ->
                studioActions.onAnalyzeBookChapters(raw, offset) { res ->
                    res.onSuccess { count ->
                        Toast.makeText(context, "已分章解析并导入 $count 章", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onCancel = studioActions.onCancelBookAnalysis
        )
    }
}

@Composable
private fun StoryChapterEditDialog(
    hazeState: HazeState,
    chapter: StoryChapter?,
    defaultIndex: Int,
    onDismiss: () -> Unit,
    onSave: (StoryChapter) -> Unit
) {
    var indexText by remember { mutableStateOf((chapter?.chapterIndex ?: defaultIndex).toString()) }
    var title by remember { mutableStateOf(chapter?.title.orEmpty()) }
    var outline by remember { mutableStateOf(chapter?.outline.orEmpty()) }
    var summary by remember { mutableStateOf(chapter?.summary.orEmpty()) }
    var targetWordsText by remember { mutableStateOf((chapter?.targetWords ?: 3000).toString()) }
    var status by remember { mutableStateOf(chapter?.status ?: ChapterStatus.WRITING.code) }
    var beatsText by remember {
        mutableStateOf(
            chapter?.parseBeats()?.joinToString("\n") { beat ->
                if (beat.detail.isNotBlank()) "${beat.title} | ${beat.detail}" else beat.title
            }.orEmpty()
        )
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = { Text(if (chapter == null) "新建章节" else "编辑章节", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = indexText,
                        onValueChange = { indexText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("章号") },
                        singleLine = true,
                        modifier = Modifier.width(84.dp),
                        shape = EchoTokens.Radius.shapeSm
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("章节标题") },
                        placeholder = { Text("例如：雨夜旧站") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = EchoTokens.Radius.shapeSm
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChapterStatus.entries.forEach { st ->
                        val selected = status == st.code
                        FilterChip(
                            selected = selected,
                            onClick = { status = st.code },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(selected)
                        )
                    }
                }
                OutlinedTextField(
                    value = targetWordsText,
                    onValueChange = { targetWordsText = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("目标字数") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = outline,
                    onValueChange = { outline = it },
                    label = { Text("本章大纲") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = beatsText,
                    onValueChange = { beatsText = it },
                    label = { Text("场景节拍（每行一条，可用 | 附带要点）") },
                    placeholder = { Text("抵达旧站台 | 发现铁门异常未锁\n遭遇神秘信使 | 交接暗号并留下悬念") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("已完成章节摘要（供后续章前情回顾）") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val existingBeats = chapter?.parseBeats().orEmpty().associateBy { it.title }
                    val parsedBeats = beatsText.lines().mapNotNull { line ->
                        val trimmed = line.trim()
                        if (trimmed.isBlank()) return@mapNotNull null
                        val parts = trimmed.split("|", limit = 2)
                        val t = parts[0].trim()
                        val d = parts.getOrNull(1)?.trim().orEmpty()
                        val prev = existingBeats[t]
                        SceneBeat(
                            id = prev?.id ?: java.util.UUID.randomUUID().toString(),
                            title = t,
                            detail = d,
                            isCompleted = prev?.isCompleted ?: false
                        )
                    }
                    val base = chapter ?: StoryChapter(conversationId = 0L, title = title.trim())
                    onSave(
                        base.copy(
                            chapterIndex = (indexText.toIntOrNull() ?: defaultIndex).coerceAtLeast(1),
                            title = title.trim(),
                            outline = outline.trim(),
                            summary = summary.trim(),
                            targetWords = (targetWordsText.toIntOrNull() ?: 3000).coerceAtLeast(200),
                            status = status,
                            beatSheetJson = StoryChapter.encodeBeats(parsedBeats)
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun ForeshadowingEditDialog(
    hazeState: HazeState,
    item: ForeshadowingItem?,
    onDismiss: () -> Unit,
    onSave: (ForeshadowingItem) -> Unit
) {
    var title by remember { mutableStateOf(item?.title.orEmpty()) }
    var description by remember { mutableStateOf(item?.description.orEmpty()) }
    var plantedAt by remember { mutableStateOf(item?.plantedAtLabel.orEmpty()) }
    var status by remember { mutableStateOf(item?.status ?: ForeshadowingStatus.OPEN.code) }
    var resolvedNote by remember { mutableStateOf(item?.resolutionNote.orEmpty()) }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "登记新伏笔" else "编辑伏笔", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("伏笔标题") },
                    placeholder = { Text("例如：半枚褪色铜钥匙") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("悬念说明与预期呼应") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = plantedAt,
                    onValueChange = { plantedAt = it },
                    label = { Text("埋设位置（如：第1章·旧书店）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ForeshadowingStatus.entries.forEach { st ->
                        val selected = status == st.code
                        FilterChip(
                            selected = selected,
                            onClick = { status = st.code },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(selected)
                        )
                    }
                }
                if (status == ForeshadowingStatus.RESOLVED.code) {
                    OutlinedTextField(
                        value = resolvedNote,
                        onValueChange = { resolvedNote = it },
                        label = { Text("回收说明") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = EchoTokens.Radius.shapeSm
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val base = item ?: ForeshadowingItem(conversationId = 0L, title = title.trim())
                    onSave(
                        base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            plantedAtLabel = plantedAt.trim(),
                            status = status,
                            resolutionNote = resolvedNote.trim()
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun BookChapterAnalyzerDialog(
    hazeState: HazeState,
    isAnalyzing: Boolean,
    progressText: String?,
    onDismiss: () -> Unit,
    onStart: (rawText: String, startOffset: Int) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rawText by remember { mutableStateOf("") }
    var startOffsetText by remember { mutableStateOf("0") }
    val detectedCount = remember(rawText) {
        if (rawText.isBlank()) 0 else com.aiassistant.utils.RoleplaySmartAnalyzer.splitBookIntoChapters(rawText).size
    }
    val txtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.launch {
                val content = withContext(Dispatchers.IO) { RoleplaySmartParser.readTextFromUri(context, it) }
                if (content.isNotBlank()) {
                    rawText = content
                    Toast.makeText(context, "已载入文本（${content.length} 字）", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = { if (!isAnalyzing) onDismiss() },
        title = { Text("长篇分章拆书（Map-Reduce · 断点续传）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "按章节自动切分并逐章提炼大纲、场景节拍与伏笔，每完成一章即时入库；中途取消后可填起始章序号继续。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(enabled = !isAnalyzing, onClick = { txtPicker.launch(arrayOf("text/plain", "*/*")) }) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("选择 TXT 文件")
                    }
                    if (detectedCount > 0) {
                        Text("已识别 $detectedCount 章", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    enabled = !isAnalyzing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp),
                    placeholder = { Text("粘贴多章小说正文，或点击上方导入 TXT…") },
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = startOffsetText,
                    onValueChange = { startOffsetText = it.filter { c -> c.isDigit() }.take(4) },
                    enabled = !isAnalyzing,
                    label = { Text("起始章索引（0=从头开始，断点续传可填已完章数）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
                progressText?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            if (isAnalyzing) {
                Button(onClick = onCancel, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("暂停并保留进度")
                }
            } else {
                Button(
                    enabled = rawText.isNotBlank(),
                    onClick = { onStart(rawText, startOffsetText.toIntOrNull() ?: 0) }
                ) {
                    Text("开始分章拆解")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isAnalyzing, onClick = onDismiss) { Text("关闭") }
        }
    )
}

/**
 * 创作工作台 · 「工具与世界书」Tab 下的宏变量与双态正则快捷卡片。
 */
@Composable
fun StoryToolsSection(
    hazeState: HazeState,
    studioState: StoryStudioState,
    studioActions: StoryStudioActions
) {
    var newVarKey by remember { mutableStateOf("") }
    var newVarVal by remember { mutableStateOf("") }
    var editingRule by remember { mutableStateOf<RegexRuleEntity?>(null) }
    var addingRule by remember { mutableStateOf(false) }

    // 1. 世界书命中透视入口
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("本轮世界书命中透视", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = studioState.lastWorldBookResult?.let {
                        "最近一轮选中 ${it.entries.size} 条（${it.estimatedTokens} tokens），点击查看逐条原因"
                    } ?: "查看每条词条的触发关键词、粘滞/冷却剩余轮数与递归链路",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(onClick = studioActions.onOpenWorldBookInspector) {
                Text("透视")
            }
        }
    }

    // 2. 会话宏状态变量（{{getvar::key}} / {{setvar::key::value}}）
    EchoSectionHeader(
        title = "会话宏变量（{{getvar}} / {{setvar}}）",
        subtitle = "可用于世界书、角色卡与提示词动态引用（如好感度、地点、体力值）"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (studioState.chatVars.isEmpty()) {
                Text("暂无会话变量，可在下方添加键值对。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                studioState.chatVars.entries.forEach { (k, v) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("{{$k}} = $v", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { studioActions.onUpdateChatVars(studioState.chatVars - k) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "删除变量", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newVarKey,
                    onValueChange = { newVarKey = it },
                    label = { Text("变量名") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = EchoTokens.Radius.shapeSm
                )
                OutlinedTextField(
                    value = newVarVal,
                    onValueChange = { newVarVal = it },
                    label = { Text("值") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = EchoTokens.Radius.shapeSm
                )
                FilledTonalButton(
                    enabled = newVarKey.isNotBlank(),
                    onClick = {
                        studioActions.onUpdateChatVars(studioState.chatVars + (newVarKey.trim() to newVarVal.trim()))
                        newVarKey = ""
                        newVarVal = ""
                    }
                ) { Text("写入") }
            }
        }
    }

    // 3. 双态正则规则快捷管理
    EchoSectionHeader(
        title = "双态正则清洗规则",
        subtitle = "折叠 <status>/<ooc> 标签为状态卡（仅界面展示）或清洗发往模型的冗余文本"
    )
    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EchoRegexEngine.PRESET_TEMPLATES.forEach { preset ->
                    AssistChip(
                        onClick = { studioActions.onSaveRegexRule(preset.copy(id = 0L)) },
                        label = { Text("+ ${preset.name}", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                AssistChip(
                    onClick = { addingRule = true },
                    label = { Text("自定义规则", style = MaterialTheme.typography.labelSmall) }
                )
            }
            studioState.regexRules.forEach { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text("/${rule.pattern}/", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { editingRule = rule }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { studioActions.onDeleteRegexRule(rule) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                    EchoSwitch(
                        checked = rule.isEnabled,
                        onCheckedChange = { studioActions.onSaveRegexRule(rule.copy(isEnabled = it)) }
                    )
                }
            }
        }
    }

    if (addingRule || editingRule != null) {
        RegexRuleEditDialog(
            hazeState = hazeState,
            rule = editingRule,
            onDismiss = { addingRule = false; editingRule = null },
            onSave = {
                studioActions.onSaveRegexRule(it)
                addingRule = false
                editingRule = null
            }
        )
    }
}
