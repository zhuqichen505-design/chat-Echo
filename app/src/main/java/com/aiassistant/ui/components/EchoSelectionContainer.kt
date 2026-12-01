package com.aiassistant.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Rect
import android.os.IBinder
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import kotlin.math.roundToInt

/**
 * Computes the coordinate drift reported by Compose's `positionInWindow()` relative to the
 * host window's own coordinate space (`positionInRoot() + hostViewLocationInWindow`).
 *
 * On normal full-screen windows (and AOSP free-form windows that report window-local
 * coordinates), this equals [IntOffset.Zero]. On free-form/floating windows where the platform
 * embeds the floating window's screen origin into `positionInWindow()` while laying out
 * `TYPE_APPLICATION_SUB_PANEL` popups relative to the app window, this returns that exact
 * double-counted origin so selection-handle popups can cancel it before reaching `WindowManager`.
 */
internal fun computePopupWindowPositionDrift(
    positionInWindow: Offset,
    positionInRoot: Offset,
    hostViewLocationInWindow: IntOffset
): IntOffset {
    if (!positionInWindow.isSpecified || !positionInRoot.isSpecified) return IntOffset.Zero
    if (!positionInWindow.x.isFinite() || !positionInWindow.y.isFinite() ||
        !positionInRoot.x.isFinite() || !positionInRoot.y.isFinite()
    ) {
        return IntOffset.Zero
    }
    val driftX = (positionInWindow.x - (positionInRoot.x + hostViewLocationInWindow.x)).roundToInt()
    val driftY = (positionInWindow.y - (positionInRoot.y + hostViewLocationInWindow.y)).roundToInt()
    return IntOffset(driftX, driftY)
}

internal fun computePopupWindowPositionDrift(
    coordinates: LayoutCoordinates?,
    hostView: View
): IntOffset {
    if (coordinates == null || !coordinates.isAttached) return IntOffset.Zero
    val windowLocation = IntArray(2)
    hostView.getLocationInWindow(windowLocation)
    return computePopupWindowPositionDrift(
        positionInWindow = coordinates.positionInWindow(),
        positionInRoot = coordinates.positionInRoot(),
        hostViewLocationInWindow = IntOffset(windowLocation[0], windowLocation[1])
    )
}

/**
 * Returns a shifted copy of [params] for Compose's selection-handle sub-panel popups, or `null`
 * when no adjustment should be applied. Always clones [WindowManager.LayoutParams] rather than
 * mutating in place so repeated `PopupLayout` layout passes (`internalOnLayout`,
 * `updatePopupProperties`) never double-subtract [drift].
 */
internal fun adjustSelectionHandlePopupLayoutParams(
    params: ViewGroup.LayoutParams?,
    drift: IntOffset,
    isInitialAdd: Boolean
): WindowManager.LayoutParams? {
    if (drift == IntOffset.Zero) return null
    val lp = params as? WindowManager.LayoutParams ?: return null
    if (lp.type != WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL) return null
    // PopupLayout.show() calls addView() with placeholder (0, 0) while invisible before
    // updatePosition() computes the real anchor; avoid shifting that placeholder off-screen.
    if (isInitialAdd && lp.x == 0 && lp.y == 0) return null
    return WindowManager.LayoutParams().apply {
        copyFrom(lp)
        x -= drift.x
        y -= drift.y
    }
}

/**
 * Dynamic proxy over [WindowManager] that corrects selection-handle sub-panel popup positions
 * while transparently forwarding all other methods (including newer Android API additions).
 */
internal fun createFloatingSelectionWindowManager(
    delegate: WindowManager,
    driftProvider: () -> IntOffset
): WindowManager {
    return Proxy.newProxyInstance(
        WindowManager::class.java.classLoader,
        arrayOf(WindowManager::class.java)
    ) { _, method, args ->
        when (method.name) {
            "addView" -> if (args != null && args.size == 2) {
                val view = args[0] as View
                val params = args[1] as ViewGroup.LayoutParams
                val effectiveParams = adjustSelectionHandlePopupLayoutParams(
                    params = params,
                    drift = driftProvider(),
                    isInitialAdd = true
                ) ?: params
                delegate.addView(view, effectiveParams)
                return@newProxyInstance null
            }

            "updateViewLayout" -> if (args != null && args.size == 2) {
                val view = args[0] as View
                val params = args[1] as ViewGroup.LayoutParams
                val effectiveParams = adjustSelectionHandlePopupLayoutParams(
                    params = params,
                    drift = driftProvider(),
                    isInitialAdd = false
                ) ?: params
                delegate.updateViewLayout(view, effectiveParams)
                return@newProxyInstance null
            }

            "removeView" -> if (args != null && args.size == 1) {
                delegate.removeView(args[0] as View)
                return@newProxyInstance null
            }

            "removeViewImmediate" -> if (args != null && args.size == 1) {
                delegate.removeViewImmediate(args[0] as View)
                return@newProxyInstance null
            }
        }
        try {
            method.invoke(delegate, *(args ?: emptyArray()))
        } catch (e: InvocationTargetException) {
            throw e.targetException ?: e
        }
    } as WindowManager
}

private class LayoutCoordinatesHolder {
    var value: LayoutCoordinates? = null
}

private class SelectionPopupHostContext(
    base: Context,
    private val floatingWindowManager: WindowManager
) : ContextWrapper(base) {
    override fun getSystemService(name: String): Any? =
        if (name == Context.WINDOW_SERVICE) floatingWindowManager else super.getSystemService(name)
}

private fun wrapSelectionPopupHostContext(
    baseContext: Context,
    driftProvider: () -> IntOffset
): Context {
    val delegate = baseContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        ?: return baseContext
    return SelectionPopupHostContext(
        base = baseContext,
        floatingWindowManager = createFloatingSelectionWindowManager(delegate, driftProvider)
    )
}

/**
 * Lightweight host view provided ONLY to [SelectionContainer]'s own handle popups while in a
 * floating window. Immediately inside [SelectionContainer], [LocalView] is restored to the real
 * Compose host view so child content (dialogs, menus, editors, etc.) is completely unaffected.
 */
private class SelectionPopupHostView(
    private val realHostView: View,
    driftProvider: () -> IntOffset
) : View(wrapSelectionPopupHostContext(realHostView.context, driftProvider)) {

    override fun getApplicationWindowToken(): IBinder? = realHostView.applicationWindowToken

    override fun getWindowToken(): IBinder? = realHostView.windowToken

    override fun getRootView(): View = realHostView.rootView

    override fun getLocationOnScreen(outLocation: IntArray) {
        realHostView.getLocationOnScreen(outLocation)
    }

    override fun getLocationInWindow(outLocation: IntArray) {
        realHostView.getLocationInWindow(outLocation)
    }

    override fun getWindowVisibleDisplayFrame(outRect: Rect) {
        realHostView.getWindowVisibleDisplayFrame(outRect)
    }

    fun syncViewTreeOwners() {
        setViewTreeLifecycleOwner(realHostView.findViewTreeLifecycleOwner())
        setViewTreeViewModelStoreOwner(realHostView.findViewTreeViewModelStoreOwner())
        setViewTreeSavedStateRegistryOwner(realHostView.findViewTreeSavedStateRegistryOwner())
    }
}

/**
 * Drop-in replacement for Compose's [SelectionContainer] that fixes selection handle popup
 * coordinate drift in floating/free-form windows while leaving normal full-screen mode untouched.
 */
@Composable
internal fun EchoSelectionContainer(
    modifier: Modifier = Modifier,
    floatingWindow: Boolean = isFloatingWindowHost(),
    content: @Composable () -> Unit
) {
    if (!floatingWindow) {
        SelectionContainer(modifier = modifier, content = content)
        return
    }

    val realHostView = LocalView.current
    val coordinatesHolder = remember { LayoutCoordinatesHolder() }
    val popupHostView = remember(realHostView) {
        SelectionPopupHostView(
            realHostView = realHostView,
            driftProvider = {
                computePopupWindowPositionDrift(
                    coordinates = coordinatesHolder.value,
                    hostView = realHostView
                )
            }
        ).apply { syncViewTreeOwners() }
    }
    SideEffect { popupHostView.syncViewTreeOwners() }

    CompositionLocalProvider(LocalView provides popupHostView) {
        SelectionContainer(
            modifier = modifier.onGloballyPositioned { coordinatesHolder.value = it }
        ) {
            CompositionLocalProvider(LocalView provides realHostView) {
                content()
            }
        }
    }
}
