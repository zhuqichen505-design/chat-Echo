package com.aiassistant.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollableState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Same-text parent echoes must retain IME composition and the user's exact selection. */
internal fun reconcileEditorText(current: TextFieldValue, text: String): TextFieldValue =
    if (current.text == text) current else TextFieldValue(text, selection = TextRange(text.length))

/** Tracks String callbacks separately from the editor's latest IME value. */
internal class EditorTextAcknowledgements(initialText: String) {
    private var previousExternal = initialText
    private val pending = ArrayDeque<String>()

    fun published(text: String) {
        if (pending.lastOrNull() != text) pending.addLast(text)
    }

    fun isReplacement(text: String): Boolean {
        if (text == previousExternal) return false
        previousExternal = text
        val acknowledgement = pending.indexOf(text)
        if (acknowledgement >= 0) {
            repeat(acknowledgement + 1) { pending.removeFirst() }
            return false
        }
        pending.clear()
        return true
    }
}

/** Precise near an edge, at most 144dp/s farther out; independent of document length and frame rate. */
internal fun editorSelectionScrollStep(distancePx: Float, density: Float, seconds: Float): Float {
    if (!distancePx.isFinite() || !density.isFinite() || !seconds.isFinite() || density <= 0f || seconds <= 0f) return 0f
    val speed = (48f + abs(distancePx) / density * .8f).coerceAtMost(144f) * density
    return sign(distancePx) * minOf(abs(distancePx), speed * seconds.coerceAtMost(.05f))
}

/** A short-lived follow session. User scrolling cancels only this session, never the observer. */
internal suspend fun followEditorSelectionScroll(
    selections: Flow<TextRange>,
    scrollState: ScrollableState,
    density: Float,
    distanceAt: (Int) -> Float,
    frameNanos: suspend () -> Long
) = coroutineScope {
    var previousSelection: TextRange? = null
    var followedOffset = 0
    var movementVersion = 0L
    var followJob: Job? = null
    selections.collect { selection ->
        if (selection == previousSelection) return@collect
        followedOffset = if (previousSelection?.end != selection.end) selection.end else selection.start
        previousSelection = selection
        movementVersion++
        if (selection.collapsed) {
            followJob?.cancel()
        } else if (followJob?.isActive != true) {
            followJob = launch(start = CoroutineStart.UNDISPATCHED) {
                scrollState.scroll(MutatePriority.UserInput) {
                    var previousFrame = frameNanos()
                    var observedVersion = movementVersion
                    var idleSeconds = 0f
                    while (true) {
                        val frame = frameNanos()
                        val elapsedSeconds = ((frame - previousFrame) / 1_000_000_000f).coerceAtLeast(0f)
                        val seconds = elapsedSeconds.coerceAtMost(.05f)
                        previousFrame = frame
                        if (observedVersion != movementVersion) {
                            observedVersion = movementVersion
                            idleSeconds = 0f
                        } else idleSeconds += elapsedSeconds
                        if (idleSeconds > .1f) break
                        scrollBy(editorSelectionScrollStep(distanceAt(followedOffset), density, seconds))
                    }
                }
            }
        }
    }
}

/** Layout/focus changes alone must not move a manually browsed editor to its old cursor. */
internal fun shouldFollowEditorCursor(
    focused: Boolean,
    previous: TextFieldValue,
    current: TextFieldValue,
    layoutText: String
): Boolean = focused && layoutText == current.text &&
    (previous.text != current.text || previous.selection != current.selection)

/**
 * 编辑器自身视口因输入法弹出向上收缩时，若收缩前光标正处于可见范围内、收缩后落到视口底缘之外，
 * 计算恰好把光标（含底部呼吸留白）重新纳入可视区的目标滚动偏移；否则返回 null。
 * 仅做只读滚动位置计算，不触碰选区、焦点或输入法状态；收缩前已被手动滚离的旧光标绝不强行拉回。
 */
internal fun computeViewportShrinkTargetScroll(
    cursorTopPx: Float,
    cursorBottomPx: Float,
    currentScrollPx: Int,
    previousViewportPx: Int,
    currentViewportPx: Int,
    maxScrollPx: Int,
    bottomMarginPx: Float
): Int? {
    if (!cursorTopPx.isFinite() || !cursorBottomPx.isFinite() || !bottomMarginPx.isFinite()) return null
    if (previousViewportPx <= 0 || currentViewportPx <= 0 || currentViewportPx >= previousViewportPx) return null
    if (maxScrollPx <= 0) return null
    val prevTop = currentScrollPx.toFloat()
    val prevBottom = (currentScrollPx + previousViewportPx).toFloat()
    val wasVisible = cursorBottomPx > prevTop && cursorTopPx < prevBottom
    if (!wasVisible) return null
    val cursorHeight = (cursorBottomPx - cursorTopPx).coerceAtLeast(0f)
    val availableSlack = (currentViewportPx - cursorHeight).coerceAtLeast(0f)
    val effectiveMargin = bottomMarginPx.coerceAtLeast(0f).coerceAtMost(availableSlack * 0.4f)
    val visibleBottom = currentScrollPx + currentViewportPx
    if (cursorBottomPx + effectiveMargin <= visibleBottom) return null
    val desired = (cursorBottomPx + effectiveMargin - currentViewportPx).roundToInt()
    val maxWithoutHidingTop = maxOf(currentScrollPx, cursorTopPx.toInt().coerceAtLeast(0))
    val target = minOf(desired, maxWithoutHidingTop).coerceIn(0, maxScrollPx)
    return target.takeIf { it > currentScrollPx }
}

/**
 * 当编辑器位于外层可滚容器（如对话设置 LazyColumn、故事写作页 verticalScroll）中、且输入法弹出导致外层视口收缩时，
 * 计算当前光标在编辑器可视区局部坐标系内的目标矩形，供 BringIntoViewRequester 驱动外层容器露出光标所在行。
 * 若光标已不在编辑器自身可视区内（例如用户已手动滚离），返回 null 避免误跳。
 */
internal fun computeCursorLocalBringIntoViewRect(
    cursorLeftPx: Float,
    cursorTopPx: Float,
    cursorRightPx: Float,
    cursorBottomPx: Float,
    scrollPx: Int,
    viewportPx: Int,
    topPaddingPx: Float,
    bottomMarginPx: Float
): Rect? {
    if (!cursorLeftPx.isFinite() || !cursorTopPx.isFinite() || !cursorRightPx.isFinite() || !cursorBottomPx.isFinite()) {
        return null
    }
    if (viewportPx > 0) {
        val inEditorViewport = cursorBottomPx > scrollPx.toFloat() && cursorTopPx < (scrollPx + viewportPx).toFloat()
        if (!inEditorViewport) return null
    }
    val safeMargin = bottomMarginPx.coerceAtLeast(0f)
    val localLeft = cursorLeftPx.coerceAtLeast(0f)
    val localRight = maxOf(cursorRightPx, localLeft + 1f)
    val rawTop = (cursorTopPx - scrollPx - topPaddingPx.coerceAtLeast(0f)).coerceAtLeast(0f)
    val rawBottom = cursorBottomPx - scrollPx + safeMargin
    val clampedBottom = if (viewportPx > 0) rawBottom.coerceAtMost(viewportPx.toFloat() + safeMargin) else rawBottom
    val localBottom = maxOf(clampedBottom, rawTop + 1f)
    return Rect(left = localLeft, top = rawTop, right = localRight, bottom = localBottom)
}
