@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.aiassistant.ui.screens.roleplay

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aiassistant.domain.model.InPlaceRefinePreset
import com.aiassistant.domain.model.PlotAction
import com.aiassistant.ui.components.EchoGlassCard
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoSectionHeader
import com.aiassistant.ui.components.echoFilterChipBorder
import com.aiassistant.ui.components.echoFilterChipColors
import com.aiassistant.ui.components.echoFilterChipElevation
import com.aiassistant.ui.theme.EchoTokens

@Composable
fun PlotActionBar(
    onAction: (PlotAction, String?) -> Unit,
    onProposeSetting: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    EchoGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = EchoTokens.Radius.shapeMd
    ) {
        Column(
            modifier = Modifier.padding(EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
        ) {
            Text(
                text = "剧情导演操作",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)) {
                if (onProposeSetting != null) {
                    item {
                        AssistChip(
                            onClick = onProposeSetting,
                            leadingIcon = {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            },
                            label = { Text("识别输入补充设定", color = MaterialTheme.colorScheme.primary) }
                        )
                    }
                }
                val quickActions = listOf(
                    PlotAction.CONTINUE,
                    PlotAction.BRANCH_CHOICES,
                    PlotAction.REGENERATE,
                    PlotAction.REWRITE,
                    PlotAction.EXTEND,
                    PlotAction.SHORTEN,
                    PlotAction.SUMMARY,
                    PlotAction.DIALOGUE_ONLY,
                    PlotAction.NARRATION_ONLY,
                    PlotAction.DIALOGUE_ACTION
                )
                items(quickActions) { action ->
                    ActionChip(action = action, onClick = { onAction(action, null) })
                }
                item {
                    ActionChip(action = PlotAction.CUSTOM, onClick = { showCustomDialog = true })
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)
            ) {
                AssistChip(onClick = { onAction(PlotAction.CHANGE_PERSPECTIVE, null) }, label = { Text("改变视角") })
                AssistChip(onClick = { onAction(PlotAction.CHANGE_TONE, null) }, label = { Text("改变语气") })
                AssistChip(onClick = { onAction(PlotAction.BRANCH, null) }, label = { Text("创建分支") })
                AssistChip(onClick = { onAction(PlotAction.ROLLBACK, null) }, label = { Text("回退版本") })
            }
        }
    }

    if (showCustomDialog) {
        CustomInstructionDialog(
            onDismiss = { showCustomDialog = false },
            onConfirm = { instruction ->
                showCustomDialog = false
                onAction(PlotAction.CUSTOM, instruction)
            }
        )
    }
}

/**
 * 剧情导演操作弹窗（全面重排）：
 * - 零裸 Emoji、零硬编码字号，采用 EchoSectionHeader + 三组 EchoGlassCard；
 * - 将「改写 / 扩写 / 精简 / 调语气 / 去套话」导向无痕原地 Diff 精修弹窗（可自写修改提示，不污染聊天记录）；
 * - 集成「按当前章节节拍续写」与「手动 OOC 设定一致性审校」。
 */
@Composable
fun PlotActionDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    onAction: (PlotAction, String?) -> Unit,
    onProposeSetting: (() -> Unit)? = null,
    onInPlaceRefine: ((InPlaceRefinePreset?) -> Unit)? = null,
    onContinueByBeat: (() -> Unit)? = null,
    onRunOocCheck: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieFilter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "剧情导演面板",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "原地无痕精修、镜头调度与设定一致性工具",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.md)
            ) {
                // 组 1：原地无痕精修（可自写修改提示 + 红绿 Diff，不新增气泡）
                if (onInPlaceRefine != null) {
                    item {
                        EchoGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = EchoTokens.Radius.shapeMd,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "原地精修最新回复（自定义提示 + Diff）",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "支持指定自然段局部改写、自定义修改方向、红绿对照预览与版本撤销，不污染剧情记录。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)
                                ) {
                                    InPlaceRefinePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                onDismiss()
                                                onInPlaceRefine(preset)
                                            },
                                            label = { Text(preset.displayName, style = MaterialTheme.typography.labelSmall) },
                                            colors = echoFilterChipColors(),
                                            border = echoFilterChipBorder(false)
                                        )
                                    }
                                    FilterChip(
                                        selected = true,
                                        onClick = {
                                            onDismiss()
                                            onInPlaceRefine(null)
                                        },
                                        label = { Text("自定义提示改写", style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(true)
                                    )
                                }
                            }
                        }
                    }
                }

                // 组 2：剧情推进与镜头调度
                item {
                    EchoGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = EchoTokens.Radius.shapeMd
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "剧情推进与镜头调度",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)
                            ) {
                                if (onContinueByBeat != null) {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onDismiss(); onContinueByBeat() },
                                        leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("按章节节拍续写", style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(true)
                                    )
                                }
                                ActionChip(action = PlotAction.CONTINUE) { onDismiss(); onAction(PlotAction.CONTINUE, null) }
                                ActionChip(action = PlotAction.REGENERATE) { onDismiss(); onAction(PlotAction.REGENERATE, null) }
                                ActionChip(action = PlotAction.DIALOGUE_ONLY) { onDismiss(); onAction(PlotAction.DIALOGUE_ONLY, null) }
                                ActionChip(action = PlotAction.NARRATION_ONLY) { onDismiss(); onAction(PlotAction.NARRATION_ONLY, null) }
                                ActionChip(action = PlotAction.DIALOGUE_ACTION) { onDismiss(); onAction(PlotAction.DIALOGUE_ACTION, null) }
                                ActionChip(action = PlotAction.CHANGE_PERSPECTIVE) { onDismiss(); onAction(PlotAction.CHANGE_PERSPECTIVE, null) }
                                if (onInPlaceRefine == null) {
                                    ActionChip(action = PlotAction.REWRITE) { onDismiss(); onAction(PlotAction.REWRITE, null) }
                                    ActionChip(action = PlotAction.EXTEND) { onDismiss(); onAction(PlotAction.EXTEND, null) }
                                    ActionChip(action = PlotAction.SHORTEN) { onDismiss(); onAction(PlotAction.SHORTEN, null) }
                                    ActionChip(action = PlotAction.CHANGE_TONE) { onDismiss(); onAction(PlotAction.CHANGE_TONE, null) }
                                }
                                ActionChip(action = PlotAction.CUSTOM) { showCustomDialog = true }
                            }
                        }
                    }
                }

                // 组 3：导演质检、分支与设定提炼
                item {
                    EchoGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = EchoTokens.Radius.shapeMd
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FactCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "设定质检与剧情分支",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)
                            ) {
                                if (onRunOocCheck != null) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onDismiss(); onRunOocCheck() },
                                        leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("OOC 一致性审校", style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(false)
                                    )
                                }
                                if (onProposeSetting != null) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onDismiss(); onProposeSetting() },
                                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text("智能提取设定", style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(false)
                                    )
                                }
                                ActionChip(action = PlotAction.BRANCH_CHOICES) { onDismiss(); onAction(PlotAction.BRANCH_CHOICES, null) }
                                ActionChip(action = PlotAction.BRANCH) { onDismiss(); onAction(PlotAction.BRANCH, null) }
                                ActionChip(action = PlotAction.SUMMARY) { onDismiss(); onAction(PlotAction.SUMMARY, null) }
                                ActionChip(action = PlotAction.ROLLBACK) { onDismiss(); onAction(PlotAction.ROLLBACK, null) }
                            }
                        }
                    }
                }
            }
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        }
    )

    if (showCustomDialog) {
        CustomInstructionDialog(
            onDismiss = { showCustomDialog = false },
            onConfirm = { instruction ->
                showCustomDialog = false
                onDismiss()
                onAction(PlotAction.CUSTOM, instruction)
            }
        )
    }
}

@Composable
private fun ActionChip(
    action: PlotAction,
    onClick: () -> Unit
) {
    val icon = when (action) {
        PlotAction.CONTINUE -> Icons.Default.PlayArrow
        PlotAction.BRANCH_CHOICES -> Icons.AutoMirrored.Filled.AltRoute
        PlotAction.REGENERATE -> Icons.Default.Refresh
        PlotAction.REWRITE -> Icons.Default.Edit
        PlotAction.EXTEND -> Icons.Default.Add
        PlotAction.SHORTEN -> Icons.Default.Remove
        PlotAction.SUMMARY -> Icons.Default.Summarize
        PlotAction.DIALOGUE_ONLY -> Icons.AutoMirrored.Filled.Chat
        PlotAction.NARRATION_ONLY -> Icons.AutoMirrored.Filled.MenuBook
        PlotAction.DIALOGUE_ACTION -> Icons.Default.RecordVoiceOver
        PlotAction.CUSTOM -> Icons.Default.MoreHoriz
        PlotAction.CHANGE_PERSPECTIVE -> Icons.Default.Visibility
        PlotAction.CHANGE_TONE -> Icons.Default.Tune
        PlotAction.BRANCH -> Icons.AutoMirrored.Filled.CallSplit
        PlotAction.ROLLBACK -> Icons.Default.History
    }

    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(action.displayName, style = MaterialTheme.typography.labelSmall) },
        colors = echoFilterChipColors(),
        border = echoFilterChipBorder(false),
        elevation = echoFilterChipElevation(),
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    )
}

@Composable
private fun CustomInstructionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var instruction by remember { mutableStateOf("") }

    EchoGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义导演指令", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)) {
                Text(
                    text = "输入你想要的剧情发展方向：",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("指令内容") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = EchoTokens.Radius.shapeSm,
                    placeholder = {
                        Text("例如：\n- 让他们在雨夜的车站再次相遇\n- 让冲突升级，但不要立即解决\n- 从配角视角继续这一段")
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(instruction) },
                enabled = instruction.isNotBlank()
            ) {
                Text("执行")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
