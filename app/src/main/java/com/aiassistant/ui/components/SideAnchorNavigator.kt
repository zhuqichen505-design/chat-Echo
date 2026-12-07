package com.aiassistant.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

enum class SideAnchorSearchScope(val label: String, val placeholder: String) {
    ALL("全部", "搜索提问、回复或文件"),
    PROMPT("提问", "搜索提问内容"),
    REPLY("回复", "搜索回复内容"),
    FILE("文件", "搜索文件名或文件内容")
}

data class SideAnchorItem(
    val title: String,
    val itemIndex: Int,
    /** 输入列表序号（从 1 开始）；其它场景为空表示不展示编号 */
    val number: Int? = null,
    /** 搜索用的完整文本；为空时退回 [title] */
    val searchText: String? = null,
    /** 可选角色/类型标识（如对话内搜索命中的“提问”/“回复”） */
    val roleLabel: String? = null,
    /** 本条消息包含的附件文件名列表；无附件时为空 */
    val attachmentNames: List<String> = emptyList(),
    /** 仅附件维度的可搜索文本（文件名、处理标注与内联文本摘录） */
    val attachmentSearchText: String? = null
) {
    val hasAttachments: Boolean get() = attachmentNames.isNotEmpty()
}

internal fun formatAnchorAttachmentSummary(attachmentNames: List<String>): String {
    if (attachmentNames.isEmpty()) return ""
    if (attachmentNames.size == 1) return attachmentNames.first()
    val joined = attachmentNames.joinToString("、")
    return if (joined.length <= 32) joined else "${attachmentNames.first()} 等 ${attachmentNames.size} 个文件"
}

/** 右侧列表内搜索：按完整文本过滤，支持空格分隔多词 AND 匹配，忽略大小写与首尾空白。 */
internal fun filterAnchorItems(items: List<SideAnchorItem>, query: String): List<SideAnchorItem> {
    val terms = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return items
    return items.filter { item ->
        val haystack = listOfNotNull(
            item.searchText ?: item.title,
            item.attachmentSearchText,
            item.attachmentNames.joinToString(" ").takeIf { it.isNotBlank() }
        ).joinToString("\n")
        terms.all { term -> haystack.contains(term, ignoreCase = true) }
    }
}

/**
 * 带范围筛选的右侧记录过滤：
 * - [SideAnchorSearchScope.ALL]：空关键词时展示默认列表（如全部提问），有关键词时跨全部提问、回复与文件检索；
 * - [SideAnchorSearchScope.PROMPT] / [SideAnchorSearchScope.REPLY] / [SideAnchorSearchScope.FILE]：
 *   即使关键词为空也会立即缩窄到对应范围，输入关键词后继续在所选范围内 AND 匹配。
 */
internal fun filterAnchorItemsByScope(
    items: List<SideAnchorItem>,
    searchItems: List<SideAnchorItem>,
    query: String,
    scope: SideAnchorSearchScope
): List<SideAnchorItem> {
    val scopedPool = when (scope) {
        SideAnchorSearchScope.ALL -> if (query.isBlank()) items else searchItems
        SideAnchorSearchScope.PROMPT -> {
            val fromSearch = searchItems.filter { it.roleLabel != "回复" }
            if (fromSearch.isNotEmpty()) fromSearch else items
        }
        SideAnchorSearchScope.REPLY -> searchItems.filter { it.roleLabel == "回复" }
        SideAnchorSearchScope.FILE -> {
            val fromSearch = searchItems.filter { it.hasAttachments }
            if (fromSearch.isNotEmpty()) fromSearch else items.filter { it.hasAttachments }
        }
    }
    val terms = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return scopedPool
    return scopedPool.filter { item ->
        val haystack = when (scope) {
            SideAnchorSearchScope.FILE -> listOfNotNull(
                item.attachmentNames.joinToString(" ").takeIf { it.isNotBlank() },
                item.attachmentSearchText,
                item.searchText,
                item.title
            ).joinToString("\n")
            else -> listOfNotNull(
                item.searchText ?: item.title,
                item.attachmentSearchText,
                item.attachmentNames.joinToString(" ").takeIf { it.isNotBlank() }
            ).joinToString("\n")
        }
        terms.all { term -> haystack.contains(term, ignoreCase = true) }
    }
}

/** 搜索态预览摘要：优先围绕首个命中词截取单行上下文，帮助定位回复、文件或长提问中的命中位置。 */
internal fun buildAnchorSearchPreview(
    item: SideAnchorItem,
    query: String,
    maxChars: Int = 44,
    scope: SideAnchorSearchScope = SideAnchorSearchScope.ALL
): String {
    val firstTerm = query.trim().split(Regex("\\s+")).firstOrNull { it.isNotEmpty() }
        ?: return if (scope == SideAnchorSearchScope.FILE && item.hasAttachments) {
            formatAnchorAttachmentSummary(item.attachmentNames)
        } else {
            item.title
        }
    val candidates = when (scope) {
        SideAnchorSearchScope.FILE -> listOfNotNull(
            item.attachmentNames.joinToString("、").takeIf { it.isNotBlank() },
            item.attachmentSearchText,
            item.searchText,
            item.title
        )
        else -> listOfNotNull(
            item.searchText ?: item.title,
            item.attachmentNames.joinToString("、").takeIf { it.isNotBlank() },
            item.attachmentSearchText
        )
    }
    val source = candidates
        .map { it.replace(Regex("\\s+"), " ").trim() }
        .firstOrNull { it.isNotEmpty() && it.contains(firstTerm, ignoreCase = true) }
        ?: return item.title
    val hitIndex = source.indexOf(firstTerm, ignoreCase = true)
    if (hitIndex < 0) return item.title
    if (source.length <= maxChars) return source
    val leadingContext = ((maxChars - firstTerm.length) / 3).coerceAtLeast(8)
    val start = (hitIndex - leadingContext).coerceAtLeast(0)
    val end = (start + maxChars).coerceAtMost(source.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < source.length) "…" else ""
    return prefix + source.substring(start, end).trim() + suffix
}

@Composable
fun SideAnchorNavigator(
    items: List<SideAnchorItem>,
    listState: LazyListState,
    visible: Boolean = true,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
    searchItems: List<SideAnchorItem> = items,
    listLabel: String = "提问",
    searchPlaceholder: String = "搜索提问或回复内容",
    enableSearchScopeFilter: Boolean = false
) {
    if (items.size < 2 && searchItems.size < 2) return
    val railItems = if (items.size >= 2) items else searchItems

    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    BackHandler(enabled = expanded) { expanded = false }
    val currentIndex by remember(railItems, listState) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            railItems.lastOrNull { it.itemIndex <= first }?.itemIndex ?: railItems.first().itemIndex
        }
    }

    AnimatedVisibility(
        visible = visible || expanded,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .echoPlainClick { expanded = false }
                )
            }

            AnimatedVisibility(
                visible = !expanded,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                CollapsedAnchorRail(
                    items = railItems,
                    currentIndex = currentIndex,
                    onClick = { expanded = true }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                ExpandedAnchorPanel(
                    items = items,
                    searchItems = searchItems,
                    currentIndex = currentIndex,
                    hazeState = hazeState,
                    listLabel = listLabel,
                    searchPlaceholder = searchPlaceholder,
                    enableSearchScopeFilter = enableSearchScopeFilter,
                    onDismiss = { expanded = false },
                    onSelected = { item ->
                        expanded = false
                        scope.launch {
                            listState.animateScrollToItem(item.itemIndex)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CollapsedAnchorRail(
    items: List<SideAnchorItem>,
    currentIndex: Int,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    val glass = echoGlassPalette()
    // 限制最大显示点数，保持清疏美观
    val visibleCount = items.size.coerceIn(2, 8)
    val step = 15.dp
    val railHeight = (step * (visibleCount - 1) + 24.dp).coerceIn(46.dp, 168.dp)
    val clickShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .padding(end = 2.dp)
            .width(24.dp)
            .height(railHeight)
            .clip(clickShape)
            .background(glass.panelStrong.copy(alpha = 0.55f), clickShape)
            .border(0.8.dp, glass.outline.copy(alpha = 0.38f), clickShape)
            .echoShapeClick(clickShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
        ) {
            val activePosition = items.indexOfLast { it.itemIndex <= currentIndex }
                .coerceAtLeast(0)
            val activeMarker = if (items.size <= 1) {
                0
            } else {
                (activePosition * (visibleCount - 1) / (items.size - 1).coerceAtLeast(1))
            }
            val stepPx = step.toPx()
            val startY = (size.height - stepPx * (visibleCount - 1).coerceAtLeast(0)) / 2f

            repeat(visibleCount) { marker ->
                val y = if (visibleCount <= 1) size.height / 2f else startY + marker * stepPx
                val isActive = marker == activeMarker
                if (isActive) {
                    val pillWidth = 14.dp.toPx()
                    val pillHeight = 4.5.dp.toPx()
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset((size.width - pillWidth) / 2f, y - pillHeight / 2f),
                        size = Size(pillWidth, pillHeight),
                        cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
                    )
                } else {
                    val dotRadius = 2.2.dp.toPx()
                    drawCircle(
                        color = inactive,
                        radius = dotRadius,
                        center = Offset(size.width / 2f, y)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExpandedAnchorPanel(
    items: List<SideAnchorItem>,
    searchItems: List<SideAnchorItem> = items,
    currentIndex: Int,
    hazeState: HazeState?,
    listLabel: String = "提问",
    searchPlaceholder: String = "搜索提问或回复内容",
    initialQuery: String = "",
    enableSearchScopeFilter: Boolean = false,
    initialScope: SideAnchorSearchScope = SideAnchorSearchScope.ALL,
    onDismiss: () -> Unit,
    onSelected: (SideAnchorItem) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val panelShape = EchoGlassPagePanelShape
    val panelListState = rememberLazyListState()
    val activeIndex = remember(items, currentIndex) {
        items.indexOfLast { it.itemIndex <= currentIndex }.coerceAtLeast(0)
    }
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedScope by remember(initialScope, enableSearchScopeFilter) {
        mutableStateOf(if (enableSearchScopeFilter) initialScope else SideAnchorSearchScope.ALL)
    }
    val effectiveScope = if (enableSearchScopeFilter) selectedScope else SideAnchorSearchScope.ALL
    val isSearching = query.isNotBlank()
    val isFilteredMode = isSearching || effectiveScope != SideAnchorSearchScope.ALL
    val visibleItems = remember(items, searchItems, query, effectiveScope) {
        filterAnchorItemsByScope(
            items = items,
            searchItems = searchItems,
            query = query,
            scope = effectiveScope
        )
    }
    val showNumbers = remember(items) { items.any { it.number != null } }
    val canScrollPanel by remember(panelListState) {
        derivedStateOf {
            val info = panelListState.layoutInfo
            info.totalItemsCount > 1 && info.totalItemsCount > info.visibleItemsInfo.size.coerceAtLeast(1)
        }
    }

    LaunchedEffect(activeIndex, query, effectiveScope) {
        if (!isFilteredMode && activeIndex >= 0 && items.isNotEmpty()) {
            val targetScroll = (activeIndex - 2).coerceIn(0, (items.size - 1).coerceAtLeast(0))
            panelListState.animateScrollToItem(targetScroll)
        }
    }

    val panelMinWidth = if (enableSearchScopeFilter) 268.dp else 250.dp
    val panelMaxWidth = if (enableSearchScopeFilter) 332.dp else 320.dp
    val panelModifier = if (hazeState != null) {
        Modifier
            .padding(end = 6.dp)
            .widthIn(min = panelMinWidth, max = panelMaxWidth)
            .heightIn(max = 480.dp)
            .echoHazePanel(
                hazeState = hazeState,
                shape = panelShape,
                tint = echoGlassPalette().panelStrong,
                blurRadius = 18.dp,
                highlightAlpha = 0.03f,
                showOrnament = false
            )
            .clip(panelShape)
    } else {
        Modifier
            .padding(end = 6.dp)
            .widthIn(min = panelMinWidth, max = panelMaxWidth)
            .heightIn(max = 480.dp)
            .shadow(
                elevation = EchoTokens.Elevation.overlay(isDark).elevation,
                shape = panelShape,
                ambientColor = EchoTokens.Elevation.overlay(isDark).ambient,
                spotColor = EchoTokens.Elevation.overlay(isDark).spot
            )
            .clip(panelShape)
    }
    Surface(
        modifier = panelModifier,
        shape = panelShape,
        color = if (hazeState != null) echoGlassPalette().panelStrong else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                    shape = panelShape
                )
                .padding(vertical = 10.dp)
        ) {
            if (enableSearchScopeFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnchorScopeFilterButton(
                        selectedScope = effectiveScope,
                        onScopeSelected = { selectedScope = it }
                    )
                    AnchorSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = effectiveScope.placeholder,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                AnchorSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = searchPlaceholder,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
            val resultHint = when {
                !isSearching && effectiveScope == SideAnchorSearchScope.ALL -> "$listLabel · 共 ${items.size} 条"
                !isSearching -> if (visibleItems.isEmpty()) "暂无${effectiveScope.label}记录" else "${effectiveScope.label} · 共 ${visibleItems.size} 条"
                visibleItems.isEmpty() -> if (enableSearchScopeFilter && effectiveScope != SideAnchorSearchScope.ALL) {
                    "「${effectiveScope.label}」范围内没有匹配内容"
                } else {
                    "没有匹配的内容"
                }
                else -> if (enableSearchScopeFilter && effectiveScope != SideAnchorSearchScope.ALL) {
                    "「${effectiveScope.label}」找到 ${visibleItems.size} 条匹配"
                } else {
                    "找到 ${visibleItems.size} 条匹配"
                }
            }
            Text(
                text = resultHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp)
            )
            // 使用 weight(1f, fill = false) 紧贴列表实际高度，滚动条置于 matchParentSize 叠层中，
            // 避免 fillMaxHeight() 把列表容器强行拉满至 480dp 上限并在列表下方产生空白。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                LazyColumn(
                    state = panelListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (canScrollPanel) 14.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(
                        items = visibleItems,
                        key = { "${it.roleLabel.orEmpty()}_${it.itemIndex}_${it.number ?: 0}" }
                    ) { item ->
                        val selected = item.itemIndex == currentIndex
                        val itemShape = RoundedCornerShape(14.dp)
                        val displayText = if (isSearching || effectiveScope == SideAnchorSearchScope.FILE) {
                            buildAnchorSearchPreview(item, query, scope = effectiveScope)
                        } else {
                            item.title
                        }
                        val attachmentSummary = remember(item.attachmentNames) {
                            formatAnchorAttachmentSummary(item.attachmentNames)
                        }
                        val showAttachmentSubline = item.hasAttachments &&
                            attachmentSummary.isNotBlank() &&
                            !displayText.contains(item.attachmentNames.first(), ignoreCase = true)
                        val showRoleTag = !item.roleLabel.isNullOrBlank() && (
                            effectiveScope == SideAnchorSearchScope.REPLY ||
                                (isSearching && effectiveScope == SideAnchorSearchScope.ALL) ||
                                (!showNumbers && isFilteredMode)
                            )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = itemShape
                                )
                                .echoShapeClick(itemShape) { onSelected(item) }
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showRoleTag) {
                                AnchorRoleBadge(
                                    label = item.roleLabel!!,
                                    isReply = item.roleLabel == "回复",
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            } else if (showNumbers && item.number != null) {
                                AnchorNumberBadge(
                                    number = item.number,
                                    selected = selected,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            } else if (!item.roleLabel.isNullOrBlank()) {
                                AnchorRoleBadge(
                                    label = item.roleLabel,
                                    isReply = item.roleLabel == "回复",
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = displayText,
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = if (isSearching) 2 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.86f)
                                        }
                                    )
                                    if (item.hasAttachments) {
                                        AnchorFileBadge(fileCount = item.attachmentNames.size)
                                    }
                                }
                                if (showAttachmentSubline) {
                                    Text(
                                        text = attachmentSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 12.dp else 6.dp)
                                    .height(4.dp)
                                    .background(
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                            )
                        }
                    }
                    if (visibleItems.isEmpty()) {
                        item(key = "anchor_empty") {
                            Text(
                                text = when {
                                    isSearching -> "换个关键词或切换筛选范围试试"
                                    effectiveScope == SideAnchorSearchScope.FILE -> "当前对话尚未发送文件"
                                    else -> "暂无对应记录"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Box(modifier = Modifier.matchParentSize()) {
                    AnchorPanelScrollbar(
                        listState = panelListState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(end = 2.dp)
                    )
                }
            }
            val dismissShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .echoShapeClick(dismissShape, onClick = onDismiss)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "收起",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
        }
    }
}

/** 列表内独立滑块：拖动时按比例定位到目标条目，与对话主列表滚动互不影响。 */
@Composable
private fun AnchorPanelScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val total by remember(listState) { derivedStateOf { listState.layoutInfo.totalItemsCount } }
    val visibleCount by remember(listState) { derivedStateOf { listState.layoutInfo.visibleItemsInfo.size } }
    if (total <= visibleCount.coerceAtLeast(1) || total <= 1) return
    val scope = rememberCoroutineScope()
    val progress by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val first = listState.firstVisibleItemIndex
            val item = info.visibleItemsInfo.firstOrNull()
            val itemFraction = if (item == null || item.size <= 0) 0f else {
                listState.firstVisibleItemScrollOffset.toFloat() / item.size
            }
            ((first + itemFraction) / (info.totalItemsCount - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }
    val primary = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.outline

    fun scrollTo(y: Float, height: Int) {
        if (height <= 0) return
        val fraction = (y / height).coerceIn(0f, 1f)
        val target = (fraction * (total - 1)).toInt().coerceIn(0, total - 1)
        scope.launch { listState.scrollToItem(target) }
    }

    Canvas(
        modifier = modifier
            .width(12.dp)
            .pointerInput(total) {
                detectVerticalDragGestures(
                    onDragStart = { position -> scrollTo(position.y, size.height) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        scrollTo(change.position.y, size.height)
                    }
                )
            }
    ) {
        val trackWidth = 3.dp.toPx()
        val trackX = size.width - trackWidth / 2f - 1.dp.toPx()
        drawRoundRect(
            color = inactive.copy(alpha = 0.18f),
            topLeft = Offset(trackX - trackWidth / 2f, 0f),
            size = Size(trackWidth, size.height),
            cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
        )
        val fraction = (visibleCount.toFloat() / total.toFloat()).coerceIn(0.12f, 1f)
        val thumbHeight = (size.height * fraction).coerceAtLeast(28.dp.toPx())
        val top = (size.height - thumbHeight) * progress
        drawRoundRect(
            color = primary.copy(alpha = 0.62f),
            topLeft = Offset(trackX - 2.dp.toPx(), top),
            size = Size(4.dp.toPx(), thumbHeight),
            cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
        )
    }
}

@Composable
private fun AnchorNumberBadge(
    number: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    if (number == null) return
    Box(
        modifier = modifier
            .widthIn(min = 20.dp)
            .height(20.dp)
            .background(
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(7.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            }
        )
    }
}

@Composable
private fun AnchorRoleBadge(
    label: String,
    isReply: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isReply) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val fgColor = if (isReply) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Box(
        modifier = modifier
            .height(20.dp)
            .background(color = bgColor, shape = RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = fgColor
        )
    }
}

@Composable
private fun AnchorFileBadge(
    fileCount: Int,
    modifier: Modifier = Modifier
) {
    val label = if (fileCount > 1) "文件×$fileCount" else "文件"
    Row(
        modifier = modifier
            .height(18.dp)
            .background(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.88f),
                shape = RoundedCornerShape(5.dp)
            )
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AttachFile,
            contentDescription = "含文件",
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AnchorScopeFilterButton(
    selectedScope: SideAnchorSearchScope,
    onScopeSelected: (SideAnchorSearchScope) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = EchoGlassSubPanelShape
    val themeStyle = LocalEchoThemeStyle.current
    val isActive = selectedScope != SideAnchorSearchScope.ALL
    val bgColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val fgColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val strokeWidth = if (themeStyle.strongOutline) 1.4.dp else 0.8.dp
    EchoCompactUnifiedDropdownSelector(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
        triggerHeight = 36.dp,
        matchAnchorWidth = true,
        unifiedSurfaceColor = true,
        collapsedShape = shape,
        expandedShape = shape,
        collapsedColor = bgColor,
        collapsedContentColor = fgColor,
        collapsedBorder = BorderStroke(strokeWidth, borderColor),
        headerPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        bodyContentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        itemSpacing = 2.dp,
        maxMenuHeight = 220.dp,
        header = {
            Text(
                text = selectedScope.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
        }
    ) {
        SideAnchorSearchScope.entries.forEach { scopeOption ->
            val isSelected = scopeOption == selectedScope
            EchoUnifiedDropdownOptionRow(
                selected = isSelected,
                showSelectionIndicator = false,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
                onClick = {
                    onScopeSelected(scopeOption)
                    expanded = false
                }
            ) {
                Text(
                    text = scopeOption.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun AnchorSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "搜索提问或回复内容",
    modifier: Modifier = Modifier
) {
    val shape = EchoGlassSubPanelShape
    val themeStyle = LocalEchoThemeStyle.current
    val strokeWidth = if (themeStyle.strongOutline) 1.4.dp else 0.8.dp
    val tint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(shape)
            .background(tint, shape)
            .border(strokeWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .echoPlainClick { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "清除搜索",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
