package com.aiassistant.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compose 1.6.8 anchors the built-in selection handles through `positionInWindow()`, which on this
 * platform reports screen coordinates while the handle windows are laid out relative to the app
 * window. In a floating/free-form window every handle is therefore shifted by the window origin:
 * it drifts away from the selected text and often lands outside the app.
 *
 * [EditorSelectionHandleLayer] replaces those handles for such windows. Its handles still live in
 * popups, but their position is derived from root coordinates (exactly like [EchoTextToolbarHost]),
 * so the window manager places them relative to the app window and they always sit on the text.
 */

/** True when the app window is not the fullscreen one, where Compose's handle popups break. */
@Composable
internal fun isFloatingWindowHost(): Boolean {
    val view = LocalView.current
    // Re-evaluated whenever the window configuration changes (free-form, split screen, fullscreen).
    val configuration = LocalConfiguration.current
    return remember(view, configuration) {
        val context = view.context
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowManager = context.getSystemService(WindowManager::class.java)
            if (windowManager != null) {
                val window = windowManager.currentWindowMetrics.bounds
                val display = windowManager.maximumWindowMetrics.bounds
                return@remember window.width() < display.width() ||
                    window.height() < display.height()
            }
        }
        context.findActivity()?.isInMultiWindowMode == true
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// Matches Compose's AndroidSelectionHandles (25dp teardrop inside a 40dp touch target).
internal val SelectionHandleVisualSize = 25.dp
internal val SelectionHandleTouchTargetSize = 40.dp

internal fun isLeftEditorSelectionHandle(
    direction: ResolvedTextDirection,
    isStart: Boolean
): Boolean = if (isStart) {
    direction == ResolvedTextDirection.Ltr
} else {
    direction == ResolvedTextDirection.Rtl
}

/**
 * Computes the popup top-left offset for a teardrop handle anchored at [anchor] inside
 * [textLayoutInWindow]. Left handles align their top-right sharp tip to the anchor; right
 * handles align their top-left sharp tip to the anchor (matching Compose's HandlePositionProvider).
 */
internal fun editorHandlePopupPosition(
    textLayoutInWindow: Offset,
    anchor: Offset,
    popupContentSize: IntSize,
    isLeft: Boolean
): IntOffset {
    val xOffset = if (isLeft) -popupContentSize.width.toFloat() else 0f
    return IntOffset(
        (textLayoutInWindow.x + anchor.x + xOffset).roundToInt(),
        (textLayoutInWindow.y + anchor.y).roundToInt()
    )
}

/**
 * Draws draggable selection handles inside the app window's own coordinate space.
 * Only used where the platform breaks Compose's handle popups; otherwise the native handles stay.
 */
@Composable
internal fun EditorSelectionHandleLayer(
    layout: TextLayoutResult?,
    selection: TextRange,
    textLayoutInRoot: Offset,
    scrollY: Int = 0,
    onSelectionChange: (TextRange) -> Unit
) {
    if (layout == null || selection.collapsed) return
    val textLength = layout.layoutInput.text.length
    val selMin = selection.min.coerceIn(0, textLength)
    val selMax = selection.max.coerceIn(0, textLength)
    if (selMin == selMax) return
    val view = LocalView.current
    val windowLocation = IntArray(2)
    view.getLocationInWindow(windowLocation)
    val textLayoutInWindow = Offset(
        textLayoutInRoot.x + windowLocation[0],
        textLayoutInRoot.y + windowLocation[1]
    )
    val themeHandleColor = LocalTextSelectionColors.current.handleColor
    val handleColor = if (themeHandleColor != Color.Unspecified && themeHandleColor.alpha > 0f) {
        themeHandleColor
    } else {
        MaterialTheme.colorScheme.primary
    }
    val rawStartAnchor = handleAnchor(layout, selMin, isStart = true)
    val rawEndAnchor = handleAnchor(layout, selMax, isStart = false)
    val scrollOffset = scrollY.toFloat()
    val startAnchor = if (rawStartAnchor != Offset.Unspecified) {
        Offset(rawStartAnchor.x, rawStartAnchor.y - scrollOffset)
    } else Offset.Unspecified
    val endAnchor = if (rawEndAnchor != Offset.Unspecified) {
        Offset(rawEndAnchor.x, rawEndAnchor.y - scrollOffset)
    } else Offset.Unspecified
    val startIsLeft = isLeftEditorSelectionHandle(
        direction = handleBidiDirection(layout, selMin, isStart = true),
        isStart = true
    )
    val endIsLeft = isLeftEditorSelectionHandle(
        direction = handleBidiDirection(layout, selMax, isStart = false),
        isStart = false
    )

    if (startAnchor != Offset.Unspecified) {
        EditorHandlePopup(
            anchor = startAnchor,
            textLayoutInWindow = textLayoutInWindow,
            color = handleColor,
            isLeft = startIsLeft,
            onDragTo = { point ->
                val limit = (selMax - 1).coerceAtLeast(0)
                val docPoint = Offset(point.x, point.y + scrollOffset)
                val offset = layout.getOffsetForPosition(docPoint).coerceIn(0, limit)
                if (offset != selMin) {
                    onSelectionChange(TextRange(offset, selMax))
                }
            }
        )
    }
    if (endAnchor != Offset.Unspecified) {
        EditorHandlePopup(
            anchor = endAnchor,
            textLayoutInWindow = textLayoutInWindow,
            color = handleColor,
            isLeft = endIsLeft,
            onDragTo = { point ->
                val limit = (selMin + 1).coerceAtMost(textLength)
                val docPoint = Offset(point.x, point.y + scrollOffset)
                val offset = layout.getOffsetForPosition(docPoint).coerceIn(limit, textLength)
                if (offset != selMax) {
                    onSelectionChange(TextRange(selMin, offset))
                }
            }
        )
    }
}

@Composable
private fun EditorHandlePopup(
    anchor: Offset,
    textLayoutInWindow: Offset,
    color: Color,
    isLeft: Boolean,
    onDragTo: (Offset) -> Unit
) {
    val currentAnchor by rememberUpdatedState(anchor)
    val currentDragTo by rememberUpdatedState(onDragTo)

    val positionProvider = remember(anchor, textLayoutInWindow, isLeft) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset = editorHandlePopupPosition(
                textLayoutInWindow = textLayoutInWindow,
                anchor = anchor,
                popupContentSize = popupContentSize,
                isLeft = isLeft
            )
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            excludeFromSystemGesture = true,
            clippingEnabled = false
        )
    ) {
        Box(
            modifier = Modifier
                .size(SelectionHandleTouchTargetSize)
                .pointerInput(Unit) {
                    // The handle window moves with the finger, so only the accumulated drag
                    // distance is stable; the anchor itself is captured when the drag starts.
                    var dragBegin = Offset.Zero
                    var dragDistance = Offset.Zero
                    detectDragGestures(
                        onDragStart = {
                            dragBegin = currentAnchor
                            dragDistance = Offset.Zero
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            dragDistance += delta
                            currentDragTo(dragBegin + dragDistance)
                        }
                    )
                },
            contentAlignment = if (isLeft) AbsoluteAlignment.TopRight else AbsoluteAlignment.TopLeft
        ) {
            Canvas(modifier = Modifier.size(SelectionHandleVisualSize)) {
                val radius = size.width / 2f
                drawRect(
                    color = color,
                    topLeft = if (isLeft) Offset(radius, 0f) else Offset.Zero,
                    size = Size(radius, radius)
                )
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(radius, radius)
                )
            }
        }
    }
}

private fun handleBidiDirection(
    layout: TextLayoutResult,
    offset: Int,
    isStart: Boolean
): ResolvedTextDirection {
    val length = layout.layoutInput.text.length
    if (length <= 0) return ResolvedTextDirection.Ltr
    val safeOffset = offset.coerceIn(0, length)
    val offsetToCheck = if (isStart) safeOffset.coerceAtMost(length - 1) else max(safeOffset - 1, 0)
    return layout.getBidiRunDirection(offsetToCheck)
}

/** Mirrors Compose's handle anchor: horizontal position of the character, line bottom. */
private fun handleAnchor(layout: TextLayoutResult, offset: Int, isStart: Boolean): Offset {
    val length = layout.layoutInput.text.length
    if (layout.lineCount <= 0) return Offset.Unspecified
    val safeOffset = offset.coerceIn(0, length)
    val line = layout.getLineForOffset(safeOffset)
    if (line >= layout.lineCount) return Offset.Unspecified
    val offsetToCheck = if (isStart) safeOffset else max(safeOffset - 1, 0)
    val usePrimaryDirection = layout.getBidiRunDirection(offsetToCheck) ==
        layout.getParagraphDirection(safeOffset)
    return Offset(
        x = layout.getHorizontalPosition(safeOffset, usePrimaryDirection),
        y = layout.getLineBottom(line)
    )
}
