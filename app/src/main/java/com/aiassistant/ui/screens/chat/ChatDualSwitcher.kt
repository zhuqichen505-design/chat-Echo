package com.aiassistant.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiassistant.domain.model.Conversation
import com.aiassistant.domain.model.ModelDisplayName
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoGlassInputShape
import com.aiassistant.ui.components.EchoSelectionIndicator
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.ui.components.echoHazePanel
import com.aiassistant.ui.theme.EchoMotion
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import com.aiassistant.ui.theme.rememberReducedMotion
import dev.chrisbanes.haze.HazeState

/** 同页双对话切换的两个槽位。 */
internal enum class DualChatSlot {
    PRIMARY,
    SECONDARY
}

/**
 * 同页双对话快速切换状态：
 * - [primaryId] 为 A 槽位对话；
 * - [secondaryId] 为可选的 B 槽位对照对话；
 * - [activeSlot] 决定当前同页展示的对话。
 */
internal data class ChatDualSlotState(
    val primaryId: Long,
    val secondaryId: Long? = null,
    val activeSlot: DualChatSlot = DualChatSlot.PRIMARY
) {
    val isPaired: Boolean
        get() = secondaryId != null && secondaryId > 0L && secondaryId != primaryId

    val activeConversationId: Long
        get() = when {
            activeSlot == DualChatSlot.SECONDARY && isPaired -> secondaryId!!
            else -> primaryId
        }

    val inactiveConversationId: Long?
        get() = when {
            !isPaired -> null
            activeSlot == DualChatSlot.PRIMARY -> secondaryId
            else -> primaryId
        }
}

internal object ChatDualSlotReducer {
    fun bindSecondary(
        state: ChatDualSlotState,
        targetId: Long,
        switchToSecondary: Boolean = true
    ): ChatDualSlotState {
        if (targetId <= 0L) return state
        if (targetId == state.primaryId) {
            return state.copy(activeSlot = DualChatSlot.PRIMARY)
        }
        return state.copy(
            secondaryId = targetId,
            activeSlot = if (switchToSecondary) DualChatSlot.SECONDARY else state.activeSlot
        )
    }

    fun toggleActiveSlot(state: ChatDualSlotState): ChatDualSlotState {
        if (!state.isPaired) return state
        val next = if (state.activeSlot == DualChatSlot.PRIMARY) {
            DualChatSlot.SECONDARY
        } else {
            DualChatSlot.PRIMARY
        }
        return state.copy(activeSlot = next)
    }

    fun selectSlot(state: ChatDualSlotState, slot: DualChatSlot): ChatDualSlotState {
        if (slot == DualChatSlot.SECONDARY && !state.isPaired) return state
        return state.copy(activeSlot = slot)
    }

    /** 关闭双对话模式时停留在当前正在阅读的对话，不突兀跳回另一槽位。 */
    fun clearSecondary(state: ChatDualSlotState): ChatDualSlotState =
        ChatDualSlotState(
            primaryId = state.activeConversationId,
            secondaryId = null,
            activeSlot = DualChatSlot.PRIMARY
        )

    /** 若被绑定的第二对话已在外部被删除，自动回落单对话模式。 */
    fun reconcileWithExistingIds(
        state: ChatDualSlotState,
        existingIds: Set<Long>
    ): ChatDualSlotState {
        if (existingIds.isEmpty()) return state
        val sec = state.secondaryId ?: return state
        if (sec !in existingIds) {
            return state.copy(secondaryId = null, activeSlot = DualChatSlot.PRIMARY)
        }
        return state
    }
}

internal val ChatDualSlotStateSaver: Saver<ChatDualSlotState, Any> = listSaver(
    save = { state ->
        listOf(
            state.primaryId,
            state.secondaryId ?: -1L,
            state.activeSlot.ordinal
        )
    },
    restore = { raw ->
        val primary = (raw.getOrNull(0) as? Long) ?: 0L
        val rawSecondary = (raw.getOrNull(1) as? Long) ?: -1L
        val slotOrd = (raw.getOrNull(2) as? Int) ?: 0
        val secondary = rawSecondary.takeIf { it > 0L && it != primary }
        val slot = if (secondary != null && slotOrd == DualChatSlot.SECONDARY.ordinal) {
            DualChatSlot.SECONDARY
        } else {
            DualChatSlot.PRIMARY
        }
        ChatDualSlotState(primaryId = primary, secondaryId = secondary, activeSlot = slot)
    }
)

/**
 * 紧贴顶栏下方的紧凑双对话切换条：
 * - A / B 两个胶囊各占一半宽度，高亮当前所在对话，并实时显示另一对话的生成中圆点；
 * - 末端提供「更换对照对话」与「退出双对话」两个紧凑图标键。
 */
@Composable
internal fun DualConversationBar(
    visible: Boolean,
    hazeState: HazeState,
    toolbarTint: Color,
    toolbarContentColor: Color,
    activeSlot: DualChatSlot,
    primaryTitle: String,
    secondaryTitle: String,
    primaryGenerating: Boolean,
    secondaryGenerating: Boolean,
    onSelectSlot: (DualChatSlot) -> Unit,
    onChangeSecondary: () -> Unit,
    onCloseDualMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val glass = echoGlassPalette()
    val themeStyle = LocalEchoThemeStyle.current

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) {
            fadeIn(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
        } else {
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = EchoMotion.tweenSpec(EchoMotion.Duration.standard, EchoMotion.Easing.emphasizedDecelerate)
            ) + fadeIn(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
        },
        exit = if (reducedMotion) {
            fadeOut(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
        } else {
            shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = EchoMotion.tweenSpec(EchoMotion.Duration.fast, EchoMotion.Easing.accelerate)
            ) + fadeOut(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
        },
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .echoHazePanel(
                        hazeState = hazeState,
                        shape = EchoGlassInputShape,
                        tint = toolbarTint,
                        blurRadius = 16.dp,
                        highlightAlpha = 0.025f,
                        showOrnament = false
                    ),
                shape = EchoGlassInputShape,
                color = Color.Transparent,
                contentColor = toolbarContentColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DualSlotTabPill(
                        badge = "A",
                        title = primaryTitle.ifBlank { "对话 A" },
                        selected = activeSlot == DualChatSlot.PRIMARY,
                        isGenerating = primaryGenerating,
                        contentColor = toolbarContentColor,
                        strongOutline = themeStyle.strongOutline,
                        onClick = { onSelectSlot(DualChatSlot.PRIMARY) },
                        modifier = Modifier.weight(1f)
                    )
                    DualSlotTabPill(
                        badge = "B",
                        title = secondaryTitle.ifBlank { "对话 B" },
                        selected = activeSlot == DualChatSlot.SECONDARY,
                        isGenerating = secondaryGenerating,
                        contentColor = toolbarContentColor,
                        strongOutline = themeStyle.strongOutline,
                        onClick = { onSelectSlot(DualChatSlot.SECONDARY) },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onChangeSecondary,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "更换对照对话",
                            tint = toolbarContentColor.copy(alpha = 0.82f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = onCloseDualMode,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "退出双对话切换",
                            tint = toolbarContentColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DualSlotTabPill(
    badge: String,
    title: String,
    selected: Boolean,
    isGenerating: Boolean,
    contentColor: Color,
    strongOutline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = echoGlassPalette()
    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        onClick = onClick,
        shape = pillShape,
        color = if (selected) glass.controlSelected.copy(alpha = 0.88f) else Color.Transparent,
        border = if (selected) {
            BorderStroke(if (strongOutline) 1.4.dp else 1.dp, glass.outlineSelected.copy(alpha = 0.85f))
        } else {
            BorderStroke(0.6.dp, glass.outline.copy(alpha = 0.35f))
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.height(32.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else contentColor.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else contentColor.copy(alpha = 0.78f)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else contentColor.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isGenerating) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/**
 * 选择要与当前对话快速互切的第二个对话弹窗。
 * 仅列出非隐藏、非隐私对话，支持按标题或模型名实时过滤。
 */
@Composable
internal fun DualConversationPickerDialog(
    hazeState: HazeState,
    conversations: List<Conversation>,
    primaryConversationId: Long,
    currentSecondaryId: Long?,
    generatingIds: Set<Long>,
    onSelectSecondary: (Long) -> Unit,
    onClearSecondary: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = echoGlassPalette()
    var searchQuery by remember { mutableStateOf("") }
    val candidates = remember(conversations, primaryConversationId, searchQuery) {
        val trimmed = searchQuery.trim()
        conversations
            .asSequence()
            .filter { it.id != primaryConversationId }
            .filter { conv ->
                trimmed.isEmpty() ||
                    conv.title.contains(trimmed, ignoreCase = true) ||
                    conv.modelName.contains(trimmed, ignoreCase = true)
            }
            .toList()
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (currentSecondaryId == null) "选择第二对话" else "更换第二对话",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "绑定后可在当前页一键在两个对话间瞬切查看",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 搜索栏
                Surface(
                    shape = RoundedCornerShape(EchoTokens.Radius.md),
                    color = glass.control.copy(alpha = 0.65f),
                    border = BorderStroke(0.9.dp, glass.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索对话标题或模型名…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "清除搜索",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                if (candidates.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "暂无其他可切换的对话" else "没有找到匹配的对话",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(candidates, key = { it.id }) { conv ->
                            val isSelected = conv.id == currentSecondaryId
                            val isStory = conv.tags?.contains("roleplay", ignoreCase = true) == true ||
                                conv.tags?.contains("story", ignoreCase = true) == true
                            val isConvGenerating = conv.id in generatingIds
                            Surface(
                                onClick = {
                                    onSelectSecondary(conv.id)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(EchoTokens.Radius.sm),
                                color = if (isSelected) glass.controlSelected.copy(alpha = 0.65f)
                                else glass.control.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) glass.outlineSelected else glass.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EchoSelectionIndicator(selected = isSelected)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (conv.isPinned) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = "已置顶",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            if (isStory) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoStories,
                                                    contentDescription = "创作对话",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = conv.title.ifBlank { "未命名对话" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        val meta = listOfNotNull(
                                            ModelDisplayName.format(conv.modelName).takeIf { it.isNotBlank() },
                                            "${conv.messageCount} 条消息".takeIf { conv.messageCount > 0 },
                                            "生成中".takeIf { isConvGenerating }
                                        ).joinToString(" · ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isConvGenerating) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = if (currentSecondaryId != null) {
            {
                TextButton(
                    onClick = {
                        onClearSecondary()
                        onDismiss()
                    }
                ) {
                    Text("退出双对话", color = MaterialTheme.colorScheme.error)
                }
            }
        } else null,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}
