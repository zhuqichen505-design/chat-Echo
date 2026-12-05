package com.aiassistant.ui.components

import android.graphics.Matrix
import android.os.Build
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 悬浮窗（自由小窗）下 Compose `Popup` 浮层的定位校正。
 *
 * Compose UI 1.7.8 的 `PopupLayout` 用锚点 `positionInWindow()` 生成 `anchorBounds`，
 * 再把 [androidx.compose.ui.window.PopupPositionProvider] 的结果作为 `TYPE_APPLICATION_SUB_PANEL`
 * 子窗口相对**宿主窗口**的 `x / y` 交给 `WindowManager`。在自由悬浮窗中：
 * 1. `positionInWindow()` 会额外叠加悬浮窗在屏幕上的原点（或叠加宿主变换矩阵缩放，与
 *    [EchoSelectionContainer] 修复的选区手柄漂移同源）；
 * 2. `windowSize` 取自 `getWindowVisibleDisplayFrame()`，可能是整屏可见区域而非悬浮窗本身。
 *
 * 校正策略：
 * - 对持有锚点 `LayoutCoordinates` 的浮层（如一体化下拉选择器、搜索下拉、底部悬浮提示），
 *   检测到处于悬浮窗宿主或实测存在坐标漂移时，直接按 `positionInRoot() + hostView.locationInWindow`
 *   还原宿主窗口内真实 `anchorBounds`，避免拖动悬浮窗时命中 `PopupLayout` 缓存的过期漂移；
 * - 对无外包锚点的菜单（如 [EchoGlassDropdownMenu]、[EchoAnchoredDropdownPopup]），
 *   按 Compose `CalculateMatrixToWindowApi29` 同源矩阵做逆变换再加 `hostView.locationInWindow`，
 *   同时兼容纯平移漂移与自由窗口缩放；
 * - 同步将可用窗口尺寸钳制到 `minOf(windowSize, hostWindowSize)`，既消除整屏尺寸溢出，
 *   又保留软键盘弹起时收缩后的可见高度。
 * - 全屏正常模式下实测零漂移且非悬浮窗宿主，完全直通、行为逐像素一致。
 */
internal data class FloatingPopupGeometry(
    val anchorBounds: IntRect,
    val windowSize: IntSize
)

internal fun clampWindowSizeToHost(
    windowSize: IntSize,
    hostWindowSize: IntSize
): IntSize = if (hostWindowSize.width > 0 && hostWindowSize.height > 0) {
    IntSize(
        width = minOf(windowSize.width, hostWindowSize.width),
        height = minOf(windowSize.height, hostWindowSize.height)
    )
} else {
    windowSize
}

internal fun correctFloatingPopupGeometry(
    anchorBounds: IntRect,
    windowSize: IntSize,
    drift: IntOffset,
    hostWindowSize: IntSize
): FloatingPopupGeometry {
    val correctedAnchor = if (drift == IntOffset.Zero) {
        anchorBounds
    } else {
        anchorBounds.translate(-drift.x, -drift.y)
    }
    return FloatingPopupGeometry(
        anchorBounds = correctedAnchor,
        windowSize = clampWindowSizeToHost(windowSize, hostWindowSize)
    )
}

/**
 * 复现 Compose `CalculateMatrixToWindowApi29` 的宿主视图到窗口变换矩阵。
 * API 29 以下 Compose 走逐级 `getLocationInWindow` 累加，不存在该矩阵漂移。
 */
internal fun buildComposeViewToWindowMatrix(hostView: View): Matrix? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !hostView.isAttachedToWindow) {
        return null
    }
    val matrix = Matrix()
    hostView.transformMatrixToGlobal(matrix)
    val root = hostView.rootView
    val screen = IntArray(2)
    val window = IntArray(2)
    root.getLocationOnScreen(screen)
    root.getLocationInWindow(window)
    matrix.postTranslate((window[0] - screen[0]).toFloat(), (window[1] - screen[1]).toFloat())
    return matrix
}

/**
 * 按 Compose `CalculateMatrixToWindowApi29` 矩阵计算宿主视图原点处的窗口坐标漂移。
 */
internal fun computeComposeViewWindowDrift(hostView: View): IntOffset {
    val matrix = buildComposeViewToWindowMatrix(hostView) ?: return IntOffset.Zero
    val origin = floatArrayOf(0f, 0f)
    matrix.mapPoints(origin)
    if (!origin[0].isFinite() || !origin[1].isFinite()) return IntOffset.Zero
    val hostLocation = IntArray(2)
    hostView.getLocationInWindow(hostLocation)
    return IntOffset(
        (origin[0] - hostLocation[0]).roundToInt(),
        (origin[1] - hostLocation[1]).roundToInt()
    )
}

/**
 * 用 `viewToWindowMatrix` 的逆矩阵把 `PopupLayout` 经 `positionInWindow()` 得到的 `anchorBounds`
 * 还原回宿主窗口局部坐标（同时消除原点平移漂移与潜在自由窗口缩放偏差）；矩阵退化时安全保留原值。
 */
internal fun correctAnchorBoundsWithMatrix(
    anchorBounds: IntRect,
    viewToWindowMatrix: Matrix,
    hostViewLocationInWindow: IntOffset
): IntRect {
    val inverse = Matrix()
    if (!viewToWindowMatrix.invert(inverse)) {
        return anchorBounds
    }
    val topLeft = floatArrayOf(anchorBounds.left.toFloat(), anchorBounds.top.toFloat())
    inverse.mapPoints(topLeft)
    if (!topLeft[0].isFinite() || !topLeft[1].isFinite()) {
        return anchorBounds
    }
    return IntRect(
        offset = IntOffset(
            x = topLeft[0].roundToInt() + hostViewLocationInWindow.x,
            y = topLeft[1].roundToInt() + hostViewLocationInWindow.y
        ),
        size = anchorBounds.size
    )
}

/**
 * 直接从锚点 `positionInRoot() + hostView.locationInWindow` 还原宿主窗口局部坐标矩形。
 * 相比用缓存的 `anchorBounds` 减去实时漂移，在拖动悬浮窗期间也能避开新旧漂移差。
 */
internal fun resolveHostWindowAnchorBounds(
    coordinates: LayoutCoordinates,
    hostView: View,
    fallbackSize: IntSize
): IntRect? {
    if (!coordinates.isAttached) return null
    val positionInRoot = coordinates.positionInRoot()
    if (!positionInRoot.isSpecified || !positionInRoot.x.isFinite() || !positionInRoot.y.isFinite()) {
        return null
    }
    val hostLocation = IntArray(2)
    hostView.getLocationInWindow(hostLocation)
    val size = if (coordinates.size.width > 0 && coordinates.size.height > 0) {
        coordinates.size
    } else {
        fallbackSize
    }
    return IntRect(
        offset = IntOffset(
            x = positionInRoot.x.roundToInt() + hostLocation[0],
            y = positionInRoot.y.roundToInt() + hostLocation[1]
        ),
        size = size
    )
}

/**
 * 单个浮层的悬浮窗定位校正器：
 * - 在悬浮窗宿主或实测存在非零坐标漂移时自动生效；
 * - 优先使用实时锚点 `positionInRoot() + hostView.locationInWindow` 还原坐标，
 *   无锚点时使用宿主变换矩阵逆变换校正；
 * - 同步把 `windowSize` 钳制到宿主窗口实际大小。
 * - 全屏无漂移时直接返回 Compose 原始几何，零侵入。
 */
internal class FloatingPopupPositionCorrector(private val hostView: View) {
    var floatingWindow: Boolean = false
    var anchorCoordinates: LayoutCoordinates? = null

    fun correct(anchorBounds: IntRect, windowSize: IntSize): FloatingPopupGeometry {
        val coordinates = anchorCoordinates?.takeIf { it.isAttached }
        if (coordinates != null) {
            val drift = computePopupWindowPositionDrift(coordinates, hostView)
            if (!floatingWindow && drift == IntOffset.Zero) {
                return FloatingPopupGeometry(anchorBounds, windowSize)
            }
            val correctedAnchor = resolveHostWindowAnchorBounds(
                coordinates = coordinates,
                hostView = hostView,
                fallbackSize = anchorBounds.size
            ) ?: if (drift == IntOffset.Zero) anchorBounds else anchorBounds.translate(-drift.x, -drift.y)
            val root = hostView.rootView
            return FloatingPopupGeometry(
                anchorBounds = correctedAnchor,
                windowSize = clampWindowSizeToHost(windowSize, IntSize(root.width, root.height))
            )
        }

        val matrix = buildComposeViewToWindowMatrix(hostView)
        val hostLocation = IntArray(2)
        hostView.getLocationInWindow(hostLocation)
        val hostOffset = IntOffset(hostLocation[0], hostLocation[1])
        val correctedAnchor = if (matrix != null) {
            correctAnchorBoundsWithMatrix(anchorBounds, matrix, hostOffset)
        } else {
            anchorBounds
        }
        val hasMatrixDrift = correctedAnchor.topLeft != anchorBounds.topLeft
        if (!floatingWindow && !hasMatrixDrift) {
            return FloatingPopupGeometry(anchorBounds, windowSize)
        }
        val root = hostView.rootView
        return FloatingPopupGeometry(
            anchorBounds = correctedAnchor,
            windowSize = clampWindowSizeToHost(windowSize, IntSize(root.width, root.height))
        )
    }
}

@Composable
internal fun rememberFloatingPopupPositionCorrector(): FloatingPopupPositionCorrector {
    val hostView = LocalView.current
    val floatingWindow = isFloatingWindowHost()
    val corrector = remember(hostView) { FloatingPopupPositionCorrector(hostView) }
    SideEffect { corrector.floatingWindow = floatingWindow }
    return corrector
}

/** 把触发窗口的布局坐标交给校正器（锚点即 `Popup` 的父布局，二者坐标一致）。 */
internal fun Modifier.trackFloatingPopupAnchor(corrector: FloatingPopupPositionCorrector): Modifier =
    onGloballyPositioned { corrector.anchorCoordinates = it }
