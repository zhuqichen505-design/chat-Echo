package com.aiassistant.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.aiassistant.ui.theme.EchoMotion
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import com.aiassistant.ui.theme.rememberReducedMotion

internal data class UnifiedDropdownPlacement(
    val offset: IntOffset,
    val expandUpward: Boolean,
    val availableBodyHeightPx: Int = Int.MAX_VALUE,
    val availableWindowWidthPx: Int = Int.MAX_VALUE
)

/**
 * 计算一体化展开浮层的位置：
 * - 优先从锚点顶部原位向下展开（`y = anchorBounds.top`），让原窗口看起来无缝向下伸展；
 * - 若锚点贴近屏幕底缘、下方空间不足且上方更宽裕，则从锚点底缘无缝向上伸展（`y = anchorBounds.bottom - popupHeight`）；
 * - 水平优先与锚点左缘对齐，其次右缘对齐，最后安全钳制进窗口内；
 * - 同时返回当前展开方向的可用正文高度与可用窗口宽度，避免较矮/较窄悬浮窗内长列表撑爆空间并推离原锚点。
 */
internal fun computeUnifiedDropdownPlacement(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
    verticalMarginPx: Int,
    minRoomBelowPx: Int
): UnifiedDropdownPlacement {
    val menuWidth = popupContentSize.width
    val menuHeight = popupContentSize.height
    val maxX = (windowSize.width - menuWidth).coerceAtLeast(0)
    val maxY = (windowSize.height - menuHeight).coerceAtLeast(0)

    val horizontalCandidates = if (layoutDirection == LayoutDirection.Ltr) {
        listOf(
            anchorBounds.left,
            anchorBounds.right - menuWidth,
            if (anchorBounds.center.x < windowSize.width / 2) 0 else maxX
        )
    } else {
        listOf(
            anchorBounds.right - menuWidth,
            anchorBounds.left,
            if (anchorBounds.center.x < windowSize.width / 2) maxX else 0
        )
    }
    val x = horizontalCandidates.firstOrNull { it in 0..maxX }
        ?: horizontalCandidates.last().coerceIn(0, maxX)

    val spaceBelow = (windowSize.height - anchorBounds.bottom - verticalMarginPx).coerceAtLeast(0)
    val spaceAbove = (anchorBounds.top - verticalMarginPx).coerceAtLeast(0)
    val expandUpward = spaceBelow < minRoomBelowPx && spaceAbove > spaceBelow

    val rawY = if (expandUpward) {
        anchorBounds.bottom - menuHeight
    } else {
        anchorBounds.top
    }
    val y = rawY.coerceIn(0, maxY)
    val availableBodyHeightPx = if (expandUpward) spaceAbove else spaceBelow
    return UnifiedDropdownPlacement(
        offset = IntOffset(x, y),
        expandUpward = expandUpward,
        availableBodyHeightPx = availableBodyHeightPx,
        availableWindowWidthPx = windowSize.width.coerceAtLeast(0)
    )
}

/**
 * 贴合搜索框下缘无缝向下伸展的定位策略：
 * 浮层顶缘与搜索框底缘重合 `borderOverlapPx`，消除双边缝隙，形成单一连续外框。
 */
internal fun computeAttachedDropdownOffset(
    anchorBounds: IntRect,
    windowSize: IntSize,
    popupContentSize: IntSize,
    borderOverlapPx: Int
): IntOffset {
    val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
    val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
    val x = anchorBounds.left.coerceIn(0, maxX)
    val y = (anchorBounds.bottom - borderOverlapPx).coerceIn(0, maxY)
    return IntOffset(x, y)
}

/**
 * 计算搜索框贴底浮层在当前窗口中锚点下方的可用高度（像素），用于在较矮悬浮窗或弹起软键盘时
 * 自动收敛列表最大高度，防止浮层因高度溢出被向上顶起而遮挡搜索输入框。
 */
internal fun computeAttachedDropdownAvailableHeightPx(
    anchorBounds: IntRect,
    windowSize: IntSize,
    borderOverlapPx: Int,
    bottomMarginPx: Int
): Int {
    val topY = (anchorBounds.bottom - borderOverlapPx).coerceAtLeast(0)
    return (windowSize.height - topY - bottomMarginPx).coerceAtLeast(0)
}

private class EchoUnifiedDropdownPositionProvider(
    private val density: Density,
    private val positionCorrector: FloatingPopupPositionCorrector,
    private val minRoomBelow: Dp = 140.dp,
    private val onPlacementResolved: (UnifiedDropdownPlacement) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val geometry = positionCorrector.correct(anchorBounds, windowSize)
        val marginPx = with(density) { 16.dp.roundToPx() }
        val minBelowPx = with(density) { minRoomBelow.roundToPx() }
        val placement = computeUnifiedDropdownPlacement(
            anchorBounds = geometry.anchorBounds,
            windowSize = geometry.windowSize,
            layoutDirection = layoutDirection,
            popupContentSize = popupContentSize,
            verticalMarginPx = marginPx,
            minRoomBelowPx = minBelowPx
        )
        onPlacementResolved(placement)
        return placement.offset
    }
}

private class EchoAttachedDropdownPositionProvider(
    private val density: Density,
    private val positionCorrector: FloatingPopupPositionCorrector,
    private val borderOverlapPx: Int,
    private val onAvailableHeightResolved: (Int) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val geometry = positionCorrector.correct(anchorBounds, windowSize)
        val bottomMarginPx = with(density) { 12.dp.roundToPx() }
        val availableHeightPx = computeAttachedDropdownAvailableHeightPx(
            anchorBounds = geometry.anchorBounds,
            windowSize = geometry.windowSize,
            borderOverlapPx = borderOverlapPx,
            bottomMarginPx = bottomMarginPx
        )
        onAvailableHeightResolved(availableHeightPx)
        return computeAttachedDropdownOffset(
            anchorBounds = geometry.anchorBounds,
            windowSize = geometry.windowSize,
            popupContentSize = popupContentSize,
            borderOverlapPx = borderOverlapPx
        )
    }
}

/**
 * 一体化向下展开选择器：
 * - 默认 [expandInPlace] = `false`：在原触发器同一像素坐标以同形、同色、同宽的浮层向下平滑伸展
 *   （靠近底缘时无缝向上翻转），**直接覆盖下方内容而绝不推动下方布局位移**；
 * - 若调用方显式指定 [expandInPlace] = `true`：在原容器内纵向伸展。
 */
@Composable
fun EchoUnifiedDropdownSelector(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = EchoGlassSubPanelShape,
    collapsedColor: Color? = null,
    expandedColor: Color? = null,
    borderColor: Color? = null,
    expandedBorderColor: Color? = null,
    headerPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    itemSpacing: Dp = 2.dp,
    maxMenuHeight: Dp = 300.dp,
    minMenuWidth: Dp = 0.dp,
    showArrow: Boolean = true,
    arrowTint: Color? = null,
    expandInPlace: Boolean = false,
    scrollableBody: Boolean = true,
    header: @Composable RowScope.(isExpanded: Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = echoGlassPalette()
    val colors = MaterialTheme.colorScheme
    val themeStyle = LocalEchoThemeStyle.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    val baseCollapsedBg = collapsedColor ?: glass.control
    val normalBorder = borderColor ?: glass.outline
    val activeBorder = expandedBorderColor ?: glass.outlineSelected
    val strokeWidth = if (themeStyle.strongOutline) 1.5.dp else 1.dp
    val effectiveArrowTint = arrowTint ?: MaterialTheme.colorScheme.onSurfaceVariant
    val isExpandedActive = expanded && enabled

    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpandedActive) 180f else 0f,
        animationSpec = if (reducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            EchoMotion.tweenSpec(EchoMotion.Duration.standard, EchoMotion.Easing.emphasizedDecelerate)
        },
        label = "unifiedDropdownArrow"
    )

    if (expandInPlace) {
        val targetBg = if (isExpandedActive && expandedColor != null) expandedColor else baseCollapsedBg
        val animatedBg by animateColorAsState(
            targetValue = targetBg,
            animationSpec = if (reducedMotion) {
                androidx.compose.animation.core.snap()
            } else {
                EchoMotion.tweenSpec(EchoMotion.Duration.fast)
            },
            label = "unifiedDropdownInlineBg"
        )
        val animatedBorder by animateColorAsState(
            targetValue = if (isExpandedActive) activeBorder else normalBorder,
            animationSpec = if (reducedMotion) {
                androidx.compose.animation.core.snap()
            } else {
                EchoMotion.tweenSpec(EchoMotion.Duration.fast)
            },
            label = "unifiedDropdownInlineBorder"
        )

        BackHandler(enabled = isExpandedActive) {
            onExpandedChange(false)
        }

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = animatedBg,
            contentColor = colors.onSurface,
            border = BorderStroke(strokeWidth, animatedBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled) { onExpandedChange(!expanded) }
                        .padding(headerPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    header(isExpandedActive)
                    if (showArrow) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (isExpandedActive) "收起列表" else "展开列表",
                            tint = if (isExpandedActive) colors.primary else effectiveArrowTint,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }
                AnimatedVisibility(
                    visible = isExpandedActive,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = EchoMotion.tweenSpec(
                                EchoMotion.Duration.standard,
                                EchoMotion.Easing.emphasizedDecelerate
                            )
                        ) + fadeIn(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = EchoMotion.tweenSpec(
                                EchoMotion.Duration.fast,
                                EchoMotion.Easing.accelerate
                            )
                        ) + fadeOut(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                    }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = glass.outline.copy(alpha = 0.28f))
                        val inlineBodyModifier = if (scrollableBody) {
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxMenuHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(contentPadding)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxMenuHeight)
                                .padding(contentPadding)
                        }
                        Column(
                            modifier = inlineBodyModifier,
                            verticalArrangement = Arrangement.spacedBy(itemSpacing),
                            content = content
                        )
                    }
                }
            }
        }
        return
    }

    // 浮层模式：收起态与展开态统一使用完全一致的不透明合成底色、圆角与描边宽度，不额外追加装饰线或突兀跳色
    val solidSurfaceBg = (expandedColor ?: baseCollapsedBg).compositeOver(colors.surface).copy(alpha = 1f)
    val triggerBg = baseCollapsedBg.compositeOver(colors.surface).copy(alpha = 1f)

    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    val positionCorrector = rememberFloatingPopupPositionCorrector()

    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = isExpandedActive
    val isPopupMounted = transitionState.currentState || transitionState.targetState || !transitionState.isIdle

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                anchorWidthPx = size.width
                anchorHeightPx = size.height
            }
            .trackFloatingPopupAnchor(positionCorrector)
    ) {
        Surface(
            shape = shape,
            color = triggerBg,
            contentColor = colors.onSurface,
            border = BorderStroke(strokeWidth, normalBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isPopupMounted) 0f else 1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { onExpandedChange(!expanded) }
                    .padding(headerPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                header(false)
                if (showArrow) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "收起列表" else "展开列表",
                        tint = effectiveArrowTint,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        }

        if (isPopupMounted) {
            var expandUpward by remember { mutableStateOf(false) }
            var availableBodyHeightPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
            var availableWindowWidthPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
            val positionProvider = remember(density, positionCorrector) {
                EchoUnifiedDropdownPositionProvider(
                    density = density,
                    positionCorrector = positionCorrector,
                    onPlacementResolved = { placement ->
                        if (expandUpward != placement.expandUpward) {
                            expandUpward = placement.expandUpward
                        }
                        if (availableBodyHeightPx != placement.availableBodyHeightPx) {
                            availableBodyHeightPx = placement.availableBodyHeightPx
                        }
                        if (availableWindowWidthPx != placement.availableWindowWidthPx) {
                            availableWindowWidthPx = placement.availableWindowWidthPx
                        }
                    }
                )
            }
            val anchorWidthDp = with(density) { anchorWidthPx.toDp() }
            val anchorHeightDp = with(density) { anchorHeightPx.toDp() }
            val rawWidthDp = maxOf(anchorWidthDp, minMenuWidth)
            val resolvedWidthDp = if (availableWindowWidthPx != Int.MAX_VALUE && rawWidthDp > 0.dp) {
                val maxWindowWidthDp = with(density) { availableWindowWidthPx.toDp() }.coerceAtLeast(160.dp)
                rawWidthDp.coerceAtMost(maxWindowWidthDp)
            } else {
                rawWidthDp
            }
            val widthModifier = if (resolvedWidthDp > 0.dp) {
                Modifier.width(resolvedWidthDp)
            } else {
                Modifier.widthIn(min = 200.dp, max = 340.dp)
            }
            val effectiveMaxMenuHeight = if (availableBodyHeightPx == Int.MAX_VALUE) {
                maxMenuHeight
            } else {
                val availableDp = with(density) { availableBodyHeightPx.toDp() }
                minOf(maxMenuHeight, availableDp.coerceAtLeast(72.dp))
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    modifier = widthModifier.echoThemeHardShadow(shape = shape),
                    shape = shape,
                    color = solidSurfaceBg,
                    contentColor = colors.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(strokeWidth, activeBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val renderBody: @Composable () -> Unit = {
                            AnimatedVisibility(
                                visibleState = transitionState,
                                enter = if (reducedMotion) {
                                    EnterTransition.None
                                } else {
                                    expandVertically(
                                        expandFrom = if (expandUpward) Alignment.Bottom else Alignment.Top,
                                        animationSpec = EchoMotion.tweenSpec(
                                            EchoMotion.Duration.standard,
                                            EchoMotion.Easing.emphasizedDecelerate
                                        )
                                    ) + fadeIn(
                                        EchoMotion.tweenSpec(EchoMotion.Duration.fast)
                                    )
                                },
                                exit = if (reducedMotion) {
                                    ExitTransition.None
                                } else {
                                    shrinkVertically(
                                        shrinkTowards = if (expandUpward) Alignment.Bottom else Alignment.Top,
                                        animationSpec = EchoMotion.tweenSpec(
                                            EchoMotion.Duration.fast,
                                            EchoMotion.Easing.accelerate
                                        )
                                    ) + fadeOut(
                                        EchoMotion.tweenSpec(EchoMotion.Duration.fast)
                                    )
                                }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (!expandUpward) {
                                        HorizontalDivider(color = glass.outline.copy(alpha = 0.30f))
                                    }
                                    val popupBodyModifier = if (scrollableBody) {
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = effectiveMaxMenuHeight)
                                            .verticalScroll(rememberScrollState())
                                            .padding(contentPadding)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = effectiveMaxMenuHeight)
                                            .padding(contentPadding)
                                    }
                                    Column(
                                        modifier = popupBodyModifier,
                                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                        content = content
                                    )
                                    if (expandUpward) {
                                        HorizontalDivider(color = glass.outline.copy(alpha = 0.30f))
                                    }
                                }
                            }
                        }

                        val renderHeader: @Composable () -> Unit = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = anchorHeightDp)
                                    .clickable { onExpandedChange(false) }
                                    .padding(headerPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                header(true)
                                if (showArrow) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = "收起列表",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(arrowRotation)
                                    )
                                }
                            }
                        }

                        if (expandUpward) {
                            renderBody()
                            renderHeader()
                        } else {
                            renderHeader()
                            renderBody()
                        }
                    }
                }
            }
        }
    }
}

/**
 * 紧凑徽章/胶囊触发器的一体化向下展开选择器（不强制撑满父级宽度，适用于顶栏/内联工具条）。
 * 展开态严格沿用原触发器的形状、底色、文字色、描边宽度与内边距，避免跳变或另起异色窗口。
 */
@Composable
fun EchoCompactUnifiedDropdownSelector(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    collapsedShape: Shape = EchoGlassSubPanelShape,
    expandedShape: Shape = collapsedShape,
    collapsedColor: Color? = null,
    collapsedContentColor: Color? = null,
    collapsedBorder: BorderStroke? = null,
    headerPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
    bodyContentPadding: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    itemSpacing: Dp = 2.dp,
    triggerHeight: Dp = Dp.Unspecified,
    matchAnchorWidth: Boolean = false,
    unifiedSurfaceColor: Boolean = false,
    minMenuWidth: Dp = 200.dp,
    maxMenuWidth: Dp = 300.dp,
    maxMenuHeight: Dp = 300.dp,
    showArrow: Boolean = true,
    header: @Composable RowScope.(isExpanded: Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = echoGlassPalette()
    val colors = MaterialTheme.colorScheme
    val themeStyle = LocalEchoThemeStyle.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    val rawCollapsedBg = collapsedColor ?: glass.control.copy(alpha = 0.72f)
    val solidHeaderBg = rawCollapsedBg.compositeOver(colors.surface).copy(alpha = 1f)
    val solidBodyBg = if (unifiedSurfaceColor || collapsedColor == null) {
        solidHeaderBg
    } else {
        rawCollapsedBg.copy(alpha = (rawCollapsedBg.alpha * 0.22f).coerceIn(0.06f, 0.22f))
            .compositeOver(colors.surface)
            .copy(alpha = 1f)
    }
    val resolvedContentColor = collapsedContentColor ?: colors.onSurface
    val baseBorderWidth = collapsedBorder?.width ?: if (themeStyle.strongOutline) 1.4.dp else 0.9.dp
    val resolvedCollapsedBorder = collapsedBorder
        ?: BorderStroke(baseBorderWidth, glass.outline.copy(alpha = 0.72f))
    val resolvedExpandedBorder = if (unifiedSurfaceColor) {
        resolvedCollapsedBorder
    } else {
        BorderStroke(
            width = baseBorderWidth,
            color = glass.outlineSelected
        )
    }
    val triggerHeightModifier = if (triggerHeight != Dp.Unspecified) {
        Modifier.height(triggerHeight)
    } else {
        Modifier
    }

    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    val positionCorrector = rememberFloatingPopupPositionCorrector()

    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = expanded && enabled
    val isPopupMounted = transitionState.currentState || transitionState.targetState || !transitionState.isIdle

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            EchoMotion.tweenSpec(EchoMotion.Duration.standard, EchoMotion.Easing.emphasizedDecelerate)
        },
        label = "compactUnifiedDropdownArrow"
    )

    Box(
        modifier = modifier
            .then(triggerHeightModifier)
            .onSizeChanged { size ->
                anchorWidthPx = size.width
                anchorHeightPx = size.height
            }
            .trackFloatingPopupAnchor(positionCorrector)
    ) {
        Surface(
            shape = collapsedShape,
            color = solidHeaderBg,
            contentColor = resolvedContentColor,
            border = resolvedCollapsedBorder,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = triggerHeightModifier.alpha(if (isPopupMounted) 0f else 1f)
        ) {
            Row(
                modifier = triggerHeightModifier
                    .clickable(enabled = enabled) { onExpandedChange(!expanded) }
                    .padding(headerPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                header(false)
                if (showArrow) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "收起列表" else "展开列表",
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        }

        if (isPopupMounted) {
            var expandUpward by remember { mutableStateOf(false) }
            var availableBodyHeightPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
            var availableWindowWidthPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
            val positionProvider = remember(density, positionCorrector) {
                EchoUnifiedDropdownPositionProvider(
                    density = density,
                    positionCorrector = positionCorrector,
                    onPlacementResolved = { placement ->
                        if (expandUpward != placement.expandUpward) {
                            expandUpward = placement.expandUpward
                        }
                        if (availableBodyHeightPx != placement.availableBodyHeightPx) {
                            availableBodyHeightPx = placement.availableBodyHeightPx
                        }
                        if (availableWindowWidthPx != placement.availableWindowWidthPx) {
                            availableWindowWidthPx = placement.availableWindowWidthPx
                        }
                    }
                )
            }
            val anchorWidthDp = with(density) { anchorWidthPx.toDp() }
            val anchorHeightDp = with(density) { anchorHeightPx.toDp() }
            val rawWidthMin = maxOf(anchorWidthDp, minMenuWidth)
            val rawWidthMax = maxOf(rawWidthMin, maxMenuWidth)
            val widthMax = if (availableWindowWidthPx == Int.MAX_VALUE) {
                rawWidthMax
            } else {
                val maxAllowedDp = (with(density) { availableWindowWidthPx.toDp() } - 16.dp).coerceAtLeast(160.dp)
                minOf(rawWidthMax, maxAllowedDp)
            }
            val widthMin = minOf(rawWidthMin, widthMax)
            val popupWidthModifier = if (matchAnchorWidth && anchorWidthDp > 0.dp) {
                Modifier.width(anchorWidthDp)
            } else {
                Modifier.widthIn(min = widthMin, max = widthMax)
            }
            val effectiveMaxMenuHeight = if (availableBodyHeightPx == Int.MAX_VALUE) {
                maxMenuHeight
            } else {
                val availableDp = with(density) { availableBodyHeightPx.toDp() }
                minOf(maxMenuHeight, availableDp.coerceAtLeast(72.dp))
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    modifier = popupWidthModifier.echoThemeHardShadow(shape = expandedShape),
                    shape = expandedShape,
                    color = solidBodyBg,
                    contentColor = colors.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = resolvedExpandedBorder
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val renderBody: @Composable () -> Unit = {
                            AnimatedVisibility(
                                visibleState = transitionState,
                                enter = if (reducedMotion) {
                                    EnterTransition.None
                                } else {
                                    expandVertically(
                                        expandFrom = if (expandUpward) Alignment.Bottom else Alignment.Top,
                                        animationSpec = EchoMotion.tweenSpec(
                                            EchoMotion.Duration.standard,
                                            EchoMotion.Easing.emphasizedDecelerate
                                        )
                                    ) + fadeIn(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                                },
                                exit = if (reducedMotion) {
                                    ExitTransition.None
                                } else {
                                    shrinkVertically(
                                        shrinkTowards = if (expandUpward) Alignment.Bottom else Alignment.Top,
                                        animationSpec = EchoMotion.tweenSpec(
                                            EchoMotion.Duration.fast,
                                            EchoMotion.Easing.accelerate
                                        )
                                    ) + fadeOut(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                                }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (!expandUpward) {
                                        HorizontalDivider(color = glass.outline.copy(alpha = 0.28f))
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = effectiveMaxMenuHeight)
                                            .verticalScroll(rememberScrollState())
                                            .padding(bodyContentPadding),
                                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                        content = content
                                    )
                                    if (expandUpward) {
                                        HorizontalDivider(color = glass.outline.copy(alpha = 0.28f))
                                    }
                                }
                            }
                        }

                        val renderHeader: @Composable () -> Unit = {
                            val popupHeaderHeightModifier = if (triggerHeight != Dp.Unspecified) {
                                Modifier.height(triggerHeight)
                            } else {
                                Modifier.defaultMinSize(minHeight = anchorHeightDp)
                            }
                            CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(popupHeaderHeightModifier)
                                        .then(if (unifiedSurfaceColor) Modifier else Modifier.background(solidHeaderBg))
                                        .clickable { onExpandedChange(false) }
                                        .padding(headerPadding),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (matchAnchorWidth) {
                                        header(true)
                                    } else {
                                        Box(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                header(true)
                                            }
                                        }
                                    }
                                    if (showArrow) {
                                        Icon(
                                            imageVector = Icons.Default.ExpandMore,
                                            contentDescription = "收起列表",
                                            tint = resolvedContentColor,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .rotate(arrowRotation)
                                        )
                                    }
                                }
                            }
                        }

                        if (expandUpward) {
                            renderBody()
                            renderHeader()
                        } else {
                            renderHeader()
                            renderBody()
                        }
                    }
                }
            }
        }
    }
}

/**
 * 统一的一体化下拉列表选项行：默认左侧带对齐的 [EchoSelectionIndicator] 选中对勾，
 * 选中项自动高亮底色与细描边；不使用 M3 `Surface(onClick)` 的强制 48dp 撑高，保持紧凑均衡行距。
 */
@Composable
fun EchoUnifiedDropdownOptionRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showSelectionIndicator: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    indicatorSpacing: Dp = 6.dp,
    contentSpacing: Dp = 1.dp,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = echoGlassPalette()
    val itemShape = RoundedCornerShape(EchoTokens.Radius.sm)
    Surface(
        shape = itemShape,
        color = if (selected) glass.controlSelected.copy(alpha = 0.65f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, glass.outlineSelected.copy(alpha = 0.72f)) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(itemShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(indicatorSpacing)
        ) {
            if (showSelectionIndicator) {
                EchoSelectionIndicator(selected = selected)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(contentSpacing),
                content = content
            )
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * 搜索框一体化向下悬浮展开组件（需求 3）：
 * - 展开/收起按钮内嵌于搜索框右侧；
 * - 展开时搜索框底角无缝衔接为连续浮层向下展开，**不推动下方内容**，且浮层 `focusable = false` 保证打字搜索全程不丢输入焦点。
 */
@Composable
fun EchoUnifiedSearchDropdown(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    maxDropdownHeight: Dp = 320.dp,
    expandContentDescription: String = "展开列表",
    collapseContentDescription: String = "收起列表",
    dropdownContent: @Composable ColumnScope.() -> Unit
) {
    val glass = echoGlassPalette()
    val colors = MaterialTheme.colorScheme
    val themeStyle = LocalEchoThemeStyle.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    val resolvedCornerRadius = cornerRadius ?: if (themeStyle.flatSurfaces) {
        themeStyle.controlCornerRadius
    } else {
        EchoTokens.Radius.md
    }
    val unifiedSurfaceBg = glass.control.compositeOver(colors.surface).copy(alpha = 1f)
    val strokeWidth = if (themeStyle.strongOutline) 1.5.dp else 1.dp
    val borderOverlapPx = with(density) { strokeWidth.roundToPx().coerceAtLeast(1) }

    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val positionCorrector = rememberFloatingPopupPositionCorrector()
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = expanded
    val isPopupMounted = transitionState.currentState || transitionState.targetState || !transitionState.isIdle

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            EchoMotion.tweenSpec(EchoMotion.Duration.standard, EchoMotion.Easing.emphasizedDecelerate)
        },
        label = "unifiedSearchDropdownArrow"
    )

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val searchShape = if (isPopupMounted) {
        RoundedCornerShape(topStart = resolvedCornerRadius, topEnd = resolvedCornerRadius, bottomStart = 0.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(resolvedCornerRadius)
    }
    val dropdownShape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = resolvedCornerRadius,
        bottomEnd = resolvedCornerRadius
    )
    val activeBorderColor by animateColorAsState(
        targetValue = if (isPopupMounted) glass.outlineSelected else glass.outline,
        animationSpec = if (reducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            EchoMotion.tweenSpec(EchoMotion.Duration.fast)
        },
        label = "unifiedSearchDropdownBorder"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { anchorWidthPx = it.width }
            .trackFloatingPopupAnchor(positionCorrector)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = searchShape,
            color = unifiedSurfaceBg,
            contentColor = colors.onSurface,
            border = BorderStroke(strokeWidth, activeBorderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 46.dp)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isPopupMounted) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { next ->
                            onQueryChange(next)
                            if (next.isNotBlank() && !expanded) {
                                onExpandedChange(true)
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotBlank()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "清除搜索",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { onExpandedChange(!expanded) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) collapseContentDescription else expandContentDescription,
                        tint = colors.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        }

        if (isPopupMounted) {
            var availableDropdownHeightPx by remember { mutableIntStateOf(Int.MAX_VALUE) }
            val anchorWidthDp = with(density) { anchorWidthPx.toDp() }
            val positionProvider = remember(density, positionCorrector, borderOverlapPx) {
                EchoAttachedDropdownPositionProvider(
                    density = density,
                    positionCorrector = positionCorrector,
                    borderOverlapPx = borderOverlapPx,
                    onAvailableHeightResolved = { availablePx ->
                        if (availableDropdownHeightPx != availablePx) {
                            availableDropdownHeightPx = availablePx
                        }
                    }
                )
            }
            val effectiveMaxDropdownHeight = if (availableDropdownHeightPx == Int.MAX_VALUE) {
                maxDropdownHeight
            } else {
                val availableDp = with(density) { availableDropdownHeightPx.toDp() }
                minOf(maxDropdownHeight, availableDp.coerceAtLeast(80.dp))
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false
                )
            ) {
                val widthModifier = if (anchorWidthDp > 0.dp) {
                    Modifier.width(anchorWidthDp)
                } else {
                    Modifier.fillMaxWidth()
                }
                AnimatedVisibility(
                    visibleState = transitionState,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = EchoMotion.tweenSpec(
                                EchoMotion.Duration.standard,
                                EchoMotion.Easing.emphasizedDecelerate
                            )
                        ) + fadeIn(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = EchoMotion.tweenSpec(
                                EchoMotion.Duration.fast,
                                EchoMotion.Easing.accelerate
                            )
                        ) + fadeOut(EchoMotion.tweenSpec(EchoMotion.Duration.fast))
                    }
                ) {
                    val strokePx = with(density) { strokeWidth.toPx() }
                    val radiusPx = with(density) { resolvedCornerRadius.toPx() }
                    Box(
                        modifier = widthModifier
                            .clip(dropdownShape)
                            .background(unifiedSurfaceBg)
                            .drawBehind {
                                // 绘制左/底/右连续边框（顶缘不封口，与上方搜索框零缝衔接为一体）。
                                val half = strokePx / 2f
                                val w = size.width
                                val h = size.height
                                val r = radiusPx.coerceAtMost(minOf(w / 2f, h))
                                val path = Path().apply {
                                    moveTo(half, 0f)
                                    lineTo(half, h - r)
                                    quadraticTo(half, h - half, r, h - half)
                                    lineTo(w - r, h - half)
                                    quadraticTo(w - half, h - half, w - half, h - r)
                                    lineTo(w - half, 0f)
                                }
                                drawPath(
                                    path = path,
                                    color = activeBorderColor,
                                    style = Stroke(width = strokePx)
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = effectiveMaxDropdownHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            content = dropdownContent
                        )
                    }
                }
            }
        }
    }
}
