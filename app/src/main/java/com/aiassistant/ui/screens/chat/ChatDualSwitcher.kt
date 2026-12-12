package com.aiassistant.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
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

/** 同页对话标签页上限：最多同时打开 3 个对话。 */
internal const val MAX_CHAT_TABS = 3

/**
 * 顶部「添加对话标签页」专用矢量图标：
 * 浏览器标签页外框形态（左上激活标签与正文区贯通，右上次级标签由折线分隔），
 * 正文区居中绘制清晰加号，22dp 尺寸下轮廓鲜明易辨。
 */
internal val EchoAddTabIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EchoAddTab",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // 标签页圆角外框（居中对称）
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5.15f, 3.75f)
            lineTo(18.85f, 3.75f)
            quadTo(21.25f, 3.75f, 21.25f, 6.15f)
            lineTo(21.25f, 17.85f)
            quadTo(21.25f, 20.25f, 18.85f, 20.25f)
            lineTo(5.15f, 20.25f)
            quadTo(2.75f, 20.25f, 2.75f, 17.85f)
            lineTo(2.75f, 6.15f)
            quadTo(2.75f, 3.75f, 5.15f, 3.75f)
            close()
        }
        // 顶部标签分隔折线：左侧主标签与下方内容区连为一体，右侧标签清晰分层
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(11.5f, 3.75f)
            lineTo(11.5f, 7.6f)
            quadTo(11.5f, 8.85f, 12.75f, 8.85f)
            lineTo(21.25f, 8.85f)
        }
        // 正文区居中「+」号（添加标签页）
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9.4f, 14.6f)
            lineTo(14.6f, 14.6f)
            moveTo(12.0f, 12.0f)
            lineTo(12.0f, 17.2f)
        }
    }.build()
}

/**
 * 标签栏「更换对话标签页」专用矢量图标：
 * 中心对称的双向弧尾替换箭头（上向右、下向左），与「对话设置」的滑杆图标彻底区隔，
 * 16dp 尺寸下仍保持清晰锐利。
 */
internal val EchoReplaceTabIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EchoReplaceTab",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // 上方弧尾向右替换箭头
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4.2f, 10.4f)
            lineTo(4.2f, 9.4f)
            quadTo(4.2f, 7.2f, 6.4f, 7.2f)
            lineTo(19.4f, 7.2f)
            moveTo(16.2f, 4.2f)
            lineTo(19.6f, 7.2f)
            lineTo(16.2f, 10.2f)
        }
        // 下方弧尾向左替换箭头（与上方关于中心 12,12 严格对称）
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19.8f, 13.6f)
            lineTo(19.8f, 14.6f)
            quadTo(19.8f, 16.8f, 17.6f, 16.8f)
            lineTo(4.6f, 16.8f)
            moveTo(7.8f, 19.8f)
            lineTo(4.4f, 16.8f)
            lineTo(7.8f, 13.8f)
        }
    }.build()
}

/**
 * 同页多对话标签页状态（1~3 个不重复对话）：
 * - [tabIds] 按顺序保存当前打开的对话 ID（1..3）；
 * - [activeIndex] 指示当前同页展示的标签页下标。
 */
internal data class ChatTabBarState(
    val tabIds: List<Long>,
    val activeIndex: Int = 0
) {
    init {
        require(tabIds.isNotEmpty()) { "ChatTabBarState must contain at least one conversation tab" }
        require(tabIds.size <= MAX_CHAT_TABS) { "ChatTabBarState supports at most $MAX_CHAT_TABS tabs" }
        require(activeIndex in tabIds.indices) { "activeIndex $activeIndex out of bounds for ${tabIds.size} tabs" }
    }

    constructor(primaryId: Long) : this(tabIds = listOf(primaryId), activeIndex = 0)

    val hasMultipleTabs: Boolean
        get() = tabIds.size > 1

    val canAddTab: Boolean
        get() = tabIds.size < MAX_CHAT_TABS

    val activeConversationId: Long
        get() = tabIds[activeIndex]
}

internal data class ChatTabOpenResult(
    val state: ChatTabBarState,
    val replacedConversationId: Long? = null
)

internal object ChatTabBarReducer {
    /**
     * 在新标签页中打开 [targetId]：
     * - 若已打开，则直接切换到对应标签页（不重复添加）；
     * - 若未满 3 个标签页，则追加为新标签页；
     * - 若已满 3 个标签页，则替换最后一个非当前激活标签页（保全当前正在浏览的对话），并在 [ChatTabOpenResult.replacedConversationId] 返回被替换 ID。
     */
    fun openInNewTab(
        state: ChatTabBarState,
        targetId: Long,
        switchToTab: Boolean = true
    ): ChatTabOpenResult {
        if (targetId <= 0L) return ChatTabOpenResult(state)
        val existingIdx = state.tabIds.indexOf(targetId)
        if (existingIdx >= 0) {
            val next = if (switchToTab) state.copy(activeIndex = existingIdx) else state
            return ChatTabOpenResult(next)
        }
        if (state.tabIds.size < MAX_CHAT_TABS) {
            val nextIds = state.tabIds + targetId
            val nextActive = if (switchToTab) nextIds.lastIndex else state.activeIndex
            return ChatTabOpenResult(ChatTabBarState(nextIds, nextActive))
        }
        val replaceIdx = state.tabIds.indices.lastOrNull { it != state.activeIndex } ?: state.tabIds.lastIndex
        val replacedId = state.tabIds[replaceIdx]
        val nextIds = state.tabIds.toMutableList().apply { this[replaceIdx] = targetId }
        val nextActive = if (switchToTab) replaceIdx else state.activeIndex
        return ChatTabOpenResult(
            state = ChatTabBarState(nextIds, nextActive),
            replacedConversationId = replacedId
        )
    }

    /** 将指定槽位 [slotIndex] 替换为 [targetId]；若 [targetId] 已在其余标签页打开，直接切过去避免重复。 */
    fun replaceTab(
        state: ChatTabBarState,
        slotIndex: Int,
        targetId: Long,
        switchToTab: Boolean = true
    ): ChatTabBarState {
        if (targetId <= 0L || slotIndex !in state.tabIds.indices) return state
        val existingIdx = state.tabIds.indexOf(targetId)
        if (existingIdx >= 0) {
            return if (switchToTab) state.copy(activeIndex = existingIdx) else state
        }
        val nextIds = state.tabIds.toMutableList().apply { this[slotIndex] = targetId }
        val nextActive = if (switchToTab) slotIndex else state.activeIndex
        return ChatTabBarState(nextIds, nextActive)
    }

    fun selectTab(state: ChatTabBarState, index: Int): ChatTabBarState {
        if (index !in state.tabIds.indices) return state
        return state.copy(activeIndex = index)
    }

    /** 关闭单个指定标签页；仅剩 1 个标签页时保持不变。 */
    fun closeTab(state: ChatTabBarState, index: Int): ChatTabBarState {
        if (state.tabIds.size <= 1 || index !in state.tabIds.indices) return state
        val nextIds = state.tabIds.filterIndexed { i, _ -> i != index }
        val nextActive = when {
            index < state.activeIndex -> state.activeIndex - 1
            index == state.activeIndex -> state.activeIndex.coerceAtMost(nextIds.lastIndex)
            else -> state.activeIndex
        }
        return ChatTabBarState(nextIds, nextActive)
    }

    /** 关闭标签页栏时停留在当前正在阅读的对话，不突兀跳回其他标签。 */
    fun closeTabBar(state: ChatTabBarState): ChatTabBarState =
        ChatTabBarState(
            tabIds = listOf(state.activeConversationId),
            activeIndex = 0
        )

    /** 若外部删除了部分标签页对应的对话，自动移除已失效标签并尽量维持当前激活对话。 */
    fun reconcileWithExistingIds(
        state: ChatTabBarState,
        existingIds: Set<Long>,
        preserveIds: Set<Long> = emptySet()
    ): ChatTabBarState {
        if (existingIds.isEmpty() && preserveIds.isEmpty()) return state
        val currentActiveId = state.activeConversationId
        val surviving = state.tabIds.filter { it in existingIds || it in preserveIds }
        if (surviving.isEmpty()) return state
        if (surviving.size == state.tabIds.size) return state
        val nextActive = surviving.indexOf(currentActiveId)
            .takeIf { it >= 0 }
            ?: state.activeIndex.coerceAtMost(surviving.lastIndex)
        return ChatTabBarState(tabIds = surviving, activeIndex = nextActive)
    }
}

internal val ChatTabBarStateSaver: Saver<ChatTabBarState, Any> = listSaver(
    save = { state ->
        buildList<Any> {
            add(state.activeIndex)
            addAll(state.tabIds)
        }
    },
    restore = { raw ->
        val savedActive = (raw.firstOrNull() as? Int) ?: 0
        val ids = raw.drop(1)
            .mapNotNull { it as? Long }
            .filter { it > 0L }
            .distinct()
            .take(MAX_CHAT_TABS)
        if (ids.isEmpty()) {
            null
        } else {
            ChatTabBarState(
                tabIds = ids,
                activeIndex = savedActive.coerceIn(0, ids.lastIndex)
            )
        }
    }
)

internal data class ChatTabItemDisplay(
    val conversationId: Long,
    val title: String,
    val isGenerating: Boolean
)

/**
 * 与上方工具栏融为一体的对话标签页区（位于同一 Surface 内，带细分隔线与平滑展开/收起动画）。
 */
@Composable
internal fun AttachedConversationTabSection(
    visible: Boolean,
    tabs: List<ChatTabItemDisplay>,
    activeIndex: Int,
    toolbarContentColor: Color,
    onSelectTab: (Int) -> Unit,
    onLongClickTab: (Int) -> Unit,
    onOpenReplacePicker: () -> Unit,
    onCloseTabBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val glass = echoGlassPalette()

    AnimatedVisibility(
        visible = visible && tabs.size > 1,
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
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                thickness = 0.6.dp,
                color = glass.outline.copy(alpha = 0.30f)
            )
            ConversationTabRow(
                tabs = tabs,
                activeIndex = activeIndex,
                toolbarContentColor = toolbarContentColor,
                onSelectTab = onSelectTab,
                onLongClickTab = onLongClickTab,
                onOpenReplacePicker = onOpenReplacePicker,
                onCloseTabBar = onCloseTabBar
            )
        }
    }
}

/**
 * 隐藏输入栏与顶部工具栏时独立悬浮显示的对话标签页窗口。
 * 复用与顶栏一致的液态玻璃 / 实体材质面板，不跟随工具栏一起隐藏。
 */
@Composable
internal fun StandaloneConversationTabBar(
    hazeState: HazeState,
    toolbarTint: Color,
    toolbarContentColor: Color,
    tabs: List<ChatTabItemDisplay>,
    activeIndex: Int,
    onSelectTab: (Int) -> Unit,
    onLongClickTab: (Int) -> Unit,
    onOpenReplacePicker: () -> Unit,
    onCloseTabBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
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
        ConversationTabRow(
            tabs = tabs,
            activeIndex = activeIndex,
            toolbarContentColor = toolbarContentColor,
            onSelectTab = onSelectTab,
            onLongClickTab = onLongClickTab,
            onOpenReplacePicker = onOpenReplacePicker,
            onCloseTabBar = onCloseTabBar
        )
    }
}

@Composable
private fun ConversationTabRow(
    tabs: List<ChatTabItemDisplay>,
    activeIndex: Int,
    toolbarContentColor: Color,
    onSelectTab: (Int) -> Unit,
    onLongClickTab: (Int) -> Unit,
    onOpenReplacePicker: () -> Unit,
    onCloseTabBar: () -> Unit
) {
    val themeStyle = LocalEchoThemeStyle.current
    val compact = tabs.size >= MAX_CHAT_TABS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            ConversationTabPill(
                badge = "${index + 1}",
                title = tab.title.ifBlank { "对话 ${index + 1}" },
                selected = index == activeIndex,
                isGenerating = tab.isGenerating,
                compact = compact,
                contentColor = toolbarContentColor,
                strongOutline = themeStyle.strongOutline,
                onClick = { onSelectTab(index) },
                onLongClick = { onLongClickTab(index) },
                modifier = Modifier.weight(1f)
            )
        }
        IconButton(
            onClick = onOpenReplacePicker,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = EchoReplaceTabIcon,
                contentDescription = "更换对话标签页",
                tint = toolbarContentColor.copy(alpha = 0.84f),
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(
            onClick = onCloseTabBar,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "关闭对话标签栏",
                tint = toolbarContentColor.copy(alpha = 0.72f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationTabPill(
    badge: String,
    title: String,
    selected: Boolean,
    isGenerating: Boolean,
    compact: Boolean,
    contentColor: Color,
    strongOutline: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = echoGlassPalette()
    val pillShape = RoundedCornerShape(999.dp)
    val bgColor = if (selected) glass.controlSelected.copy(alpha = 0.88f) else Color.Transparent
    val borderStroke = if (selected) {
        BorderStroke(if (strongOutline) 1.4.dp else 1.dp, glass.outlineSelected.copy(alpha = 0.85f))
    } else {
        BorderStroke(0.6.dp, glass.outline.copy(alpha = 0.35f))
    }

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(pillShape)
            .background(bgColor, pillShape)
            .border(borderStroke, pillShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "更换或管理该标签页"
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 15.dp else 16.dp)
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
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/**
 * 添加或更换对话标签页弹窗（最多同时打开 3 个对话）：
 * - 仅列出非隐藏、非隐私对话，支持按标题或模型名实时过滤；
 * - 多标签状态下在顶部展示当前已打开标签槽位，支持一键指定待替换槽位、添加第 3 个标签页或关闭单个标签。
 */
@Composable
internal fun ConversationTabPickerDialog(
    hazeState: HazeState,
    conversations: List<Conversation>,
    tabState: ChatTabBarState,
    titleByConversationId: Map<Long, String>,
    initialTargetSlot: Int?,
    generatingIds: Set<Long>,
    onAddTab: (Long) -> Unit,
    onReplaceTab: (Int, Long) -> Unit,
    onSelectTab: (Int) -> Unit,
    onCloseTab: (Int) -> Unit,
    onCloseTabBar: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = echoGlassPalette()
    var searchQuery by remember { mutableStateOf("") }
    var targetSlot by remember(initialTargetSlot) {
        mutableStateOf(
            when {
                initialTargetSlot != null && initialTargetSlot in tabState.tabIds.indices -> initialTargetSlot
                tabState.canAddTab -> null
                else -> tabState.activeIndex
            }
        )
    }

    LaunchedEffect(tabState.tabIds.size, tabState.activeIndex) {
        val current = targetSlot
        if (current != null && current !in tabState.tabIds.indices) {
            targetSlot = if (tabState.canAddTab) null else tabState.activeIndex
        } else if (current == null && !tabState.canAddTab) {
            targetSlot = tabState.activeIndex
        }
    }

    val isAddMode = targetSlot == null && tabState.canAddTab
    val activeSlotForHighlight = targetSlot?.takeIf { it in tabState.tabIds.indices }
    val activeSlotConversationId = activeSlotForHighlight?.let { tabState.tabIds[it] }

    val candidates = remember(conversations, tabState.tabIds, activeSlotConversationId, isAddMode, searchQuery) {
        val trimmed = searchQuery.trim()
        conversations
            .asSequence()
            .filter { conv ->
                // 添加模式下排除已打开的当前唯一主对话；其余已打开对话保留展示并标注所属标签号，点击可直接跳转
                !(isAddMode && tabState.tabIds.size == 1 && conv.id == tabState.tabIds.first())
            }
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
                    imageVector = if (isAddMode) EchoAddTabIcon else EchoReplaceTabIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (isAddMode) "添加对话标签页" else "更换对话标签页",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAddMode) {
                            "最多同时打开 $MAX_CHAT_TABS 个对话标签页（已打开 ${tabState.tabIds.size}/$MAX_CHAT_TABS）"
                        } else {
                            "选择下方对话将替换标签 ${(activeSlotForHighlight ?: 0) + 1}，也可切换目标标签或移除单个标签"
                        },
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
                // 已打开标签槽位管理条（2 个或 3 个标签时展示）
                if (tabState.hasMultipleTabs) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabState.tabIds.forEachIndexed { index, id ->
                            val isTargeting = targetSlot == index
                            val labelTitle = titleByConversationId[id].orEmpty().ifBlank { "对话 ${index + 1}" }
                            val chipShape = RoundedCornerShape(999.dp)
                            Surface(
                                onClick = { targetSlot = index },
                                shape = chipShape,
                                color = if (isTargeting) glass.controlSelected.copy(alpha = 0.85f)
                                else glass.control.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    width = if (isTargeting) 1.2.dp else 0.7.dp,
                                    color = if (isTargeting) glass.outlineSelected else glass.outline.copy(alpha = 0.45f)
                                ),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. $labelTitle",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isTargeting) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isTargeting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 112.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { onCloseTab(index) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "关闭标签 ${index + 1}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (tabState.canAddTab) {
                            val addSelected = targetSlot == null
                            val chipShape = RoundedCornerShape(999.dp)
                            Surface(
                                onClick = { targetSlot = null },
                                shape = chipShape,
                                color = if (addSelected) glass.controlSelected.copy(alpha = 0.85f)
                                else glass.control.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (addSelected) 1.2.dp else 0.7.dp,
                                    color = if (addSelected) glass.outlineSelected else glass.outline.copy(alpha = 0.45f)
                                ),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (addSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "新增标签",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (addSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (addSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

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
                            text = if (searchQuery.isBlank()) "暂无其他可打开的对话" else "没有找到匹配的对话",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(candidates, key = { it.id }) { conv ->
                            val openTabIdx = tabState.tabIds.indexOf(conv.id)
                            val isTargetCurrent = activeSlotConversationId != null && conv.id == activeSlotConversationId
                            val isAlreadyOpen = openTabIdx >= 0
                            val isStory = conv.tags?.contains("roleplay", ignoreCase = true) == true ||
                                conv.tags?.contains("story", ignoreCase = true) == true
                            val isConvGenerating = conv.id in generatingIds

                            Surface(
                                onClick = {
                                    when {
                                        isAlreadyOpen -> onSelectTab(openTabIdx)
                                        isAddMode -> onAddTab(conv.id)
                                        activeSlotForHighlight != null -> onReplaceTab(activeSlotForHighlight, conv.id)
                                        else -> onAddTab(conv.id)
                                    }
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(EchoTokens.Radius.sm),
                                color = if (isTargetCurrent) glass.controlSelected.copy(alpha = 0.65f)
                                else glass.control.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isTargetCurrent) 1.2.dp else 0.7.dp,
                                    color = if (isTargetCurrent) glass.outlineSelected else glass.outline.copy(alpha = 0.4f)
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
                                    EchoSelectionIndicator(selected = isTargetCurrent)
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
                                                fontWeight = if (isTargetCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isTargetCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isAlreadyOpen) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "标签 ${openTabIdx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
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
        dismissButton = if (tabState.hasMultipleTabs) {
            {
                TextButton(
                    onClick = {
                        onCloseTabBar()
                        onDismiss()
                    }
                ) {
                    Text("关闭标签栏", color = MaterialTheme.colorScheme.error)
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
