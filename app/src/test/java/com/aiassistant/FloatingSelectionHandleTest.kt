package com.aiassistant

import android.app.Application
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aiassistant.ui.components.EchoSelectionContainer
import com.aiassistant.ui.components.adjustSelectionHandlePopupLayoutParams
import com.aiassistant.ui.components.computePopupWindowPositionDrift
import com.aiassistant.ui.components.createFloatingSelectionWindowManager
import com.aiassistant.ui.components.editorHandlePopupPosition
import com.aiassistant.ui.components.isLeftEditorSelectionHandle
import java.lang.reflect.Proxy
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, manifest = Config.NONE)
@LooperMode(LooperMode.Mode.PAUSED)
class FloatingSelectionHandleTest {

    @Test
    fun editorSelectionHandleDirectionMatchesComposeConvention() {
        assertTrue(isLeftEditorSelectionHandle(ResolvedTextDirection.Ltr, isStart = true))
        assertFalse(isLeftEditorSelectionHandle(ResolvedTextDirection.Ltr, isStart = false))
        assertFalse(isLeftEditorSelectionHandle(ResolvedTextDirection.Rtl, isStart = true))
        assertTrue(isLeftEditorSelectionHandle(ResolvedTextDirection.Rtl, isStart = false))
    }

    @Test
    fun editorHandlePopupPositionAlignsTeardropTipsToAnchor() {
        val textLayoutInWindow = Offset(40f, 820f)
        val popupSize = IntSize(100, 100)

        val leftPos = editorHandlePopupPosition(
            textLayoutInWindow = textLayoutInWindow,
            anchor = Offset(120.4f, 52.6f),
            popupContentSize = popupSize,
            isLeft = true
        )
        // Left handle aligns its top-right tip to the anchor.
        assertEquals(IntOffset(60, 873), leftPos)

        val rightPos = editorHandlePopupPosition(
            textLayoutInWindow = textLayoutInWindow,
            anchor = Offset(240.2f, 52.6f),
            popupContentSize = popupSize,
            isLeft = false
        )
        // Right handle aligns its top-left tip to the anchor.
        assertEquals(IntOffset(280, 873), rightPos)

        // Selecting the very first character keeps exact tip alignment even when popup x < 0.
        val leadingCharPos = editorHandlePopupPosition(
            textLayoutInWindow = Offset(75f, 959f),
            anchor = Offset(0f, 0f),
            popupContentSize = popupSize,
            isLeft = true
        )
        assertEquals(IntOffset(-25, 959), leadingCharPos)
    }

    @Test
    fun computePopupWindowPositionDriftMeasuresFloatingOffsetAndHandlesEdgeCases() {
        // Full-screen or AOSP free-form without bug: zero drift.
        assertEquals(
            IntOffset.Zero,
            computePopupWindowPositionDrift(
                positionInWindow = Offset(120f, 340f),
                positionInRoot = Offset(120f, 340f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )

        // Floating window with IME hidden (MagicOS free-form origin at 1956, 206).
        assertEquals(
            IntOffset(1956, 206),
            computePopupWindowPositionDrift(
                positionInWindow = Offset(2112f, 781f),
                positionInRoot = Offset(156f, 575f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )

        // Floating window with IME shown (origin shifted up to 1956, 80).
        assertEquals(
            IntOffset(1956, 80),
            computePopupWindowPositionDrift(
                positionInWindow = Offset(2056f, 655f),
                positionInRoot = Offset(100f, 575f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )

        // Non-zero host view inset inside a dialog window is excluded from drift.
        assertEquals(
            IntOffset(1900, 150),
            computePopupWindowPositionDrift(
                positionInWindow = Offset(2024f, 410f),
                positionInRoot = Offset(100f, 200f),
                hostViewLocationInWindow = IntOffset(24, 60)
            )
        )

        // Non-finite or unspecified offsets degrade safely to zero drift.
        assertEquals(
            IntOffset.Zero,
            computePopupWindowPositionDrift(
                positionInWindow = Offset.Unspecified,
                positionInRoot = Offset(10f, 20f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )
        assertEquals(
            IntOffset.Zero,
            computePopupWindowPositionDrift(
                positionInWindow = Offset(Float.NaN, 20f),
                positionInRoot = Offset(10f, 20f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )
        assertEquals(
            IntOffset.Zero,
            computePopupWindowPositionDrift(
                positionInWindow = Offset(10f, Float.POSITIVE_INFINITY),
                positionInRoot = Offset(10f, 20f),
                hostViewLocationInWindow = IntOffset.Zero
            )
        )
    }

    @Test
    fun adjustSelectionHandlePopupLayoutParamsClonesAndPreservesIdempotency() {
        val drift = IntOffset(1956, 206)

        val baseParams = WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL
            gravity = Gravity.START or Gravity.TOP
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            width = 63
            height = 63
            x = 2112
            y = 781
            title = "PopupWindow"
        }

        // Zero drift -> no adjustment needed.
        assertNull(adjustSelectionHandlePopupLayoutParams(baseParams, IntOffset.Zero, isInitialAdd = false))

        // Non-WindowManager params -> ignored.
        assertNull(
            adjustSelectionHandlePopupLayoutParams(
                ViewGroup.LayoutParams(63, 63),
                drift,
                isInitialAdd = false
            )
        )

        // Non-sub-panel window types (e.g. dialogs) -> ignored.
        val dialogParams = WindowManager.LayoutParams().apply {
            copyFrom(baseParams)
            type = WindowManager.LayoutParams.TYPE_APPLICATION
        }
        assertNull(adjustSelectionHandlePopupLayoutParams(dialogParams, drift, isInitialAdd = false))

        // Initial PopupLayout.show() placeholder (0, 0) -> ignored.
        val placeholderParams = WindowManager.LayoutParams().apply {
            copyFrom(baseParams)
            x = 0
            y = 0
        }
        assertNull(adjustSelectionHandlePopupLayoutParams(placeholderParams, drift, isInitialAdd = true))

        // Real updateViewLayout -> shifted copy returned, caller params never mutated.
        val adjustedFirst = adjustSelectionHandlePopupLayoutParams(baseParams, drift, isInitialAdd = false)
        assertNotNull(adjustedFirst)
        assertNotSame(baseParams, adjustedFirst)
        assertEquals(156, adjustedFirst!!.x)
        assertEquals(575, adjustedFirst.y)
        assertEquals(baseParams.type, adjustedFirst.type)
        assertEquals(baseParams.flags, adjustedFirst.flags)
        assertEquals(baseParams.gravity, adjustedFirst.gravity)
        assertEquals(baseParams.width, adjustedFirst.width)
        assertEquals(baseParams.height, adjustedFirst.height)
        // Original LayoutParams remains unchanged.
        assertEquals(2112, baseParams.x)
        assertEquals(781, baseParams.y)

        // Repeated layout pass (e.g. PopupLayout.internalOnLayout) produces identical coordinates.
        val adjustedSecond = adjustSelectionHandlePopupLayoutParams(baseParams, drift, isInitialAdd = false)
        assertNotNull(adjustedSecond)
        assertEquals(156, adjustedSecond!!.x)
        assertEquals(575, adjustedSecond.y)
    }

    @Test
    fun floatingSelectionWindowManagerProxyAdjustsSubPanelsAndForwardsOtherCalls() {
        val activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = activityController.get()
        try {
            val recordedOps = mutableListOf<Triple<String, Int, Int>>()
            var removeCount = 0
            var shouldThrowOnRemove = false

            val fakeDelegate = Proxy.newProxyInstance(
                WindowManager::class.java.classLoader,
                arrayOf(WindowManager::class.java)
            ) { _, method, args ->
                when (method.name) {
                    "addView", "updateViewLayout" -> {
                        val lp = args[1] as WindowManager.LayoutParams
                        recordedOps += Triple(method.name, lp.x, lp.y)
                        null
                    }
                    "removeViewImmediate" -> {
                        if (shouldThrowOnRemove) {
                            throw IllegalStateException("expected boom")
                        }
                        removeCount++
                        null
                    }
                    "toString" -> "FakeWindowManager"
                    else -> null
                }
            } as WindowManager

            var currentDrift = IntOffset(1956, 206)
            val wrapped = createFloatingSelectionWindowManager(fakeDelegate) { currentDrift }
            val dummyView = View(activity)

            val handleParams = WindowManager.LayoutParams().apply {
                type = WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL
                x = 0
                y = 0
            }

            // 1. Initial show() placeholder (0, 0) stays unshifted.
            wrapped.addView(dummyView, handleParams)
            assertEquals(Triple("addView", 0, 0), recordedOps.last())

            // 2. updatePosition() shifts by current floating drift without mutating handleParams.
            handleParams.x = 2522
            handleParams.y = 448
            wrapped.updateViewLayout(dummyView, handleParams)
            assertEquals(Triple("updateViewLayout", 566, 242), recordedOps.last())
            assertEquals(2522, handleParams.x)
            assertEquals(448, handleParams.y)

            // 3. IME opens -> drift changes dynamically; next update reflects new drift immediately.
            currentDrift = IntOffset(1956, 80)
            wrapped.updateViewLayout(dummyView, handleParams)
            assertEquals(Triple("updateViewLayout", 566, 368), recordedOps.last())

            // 4. Non-sub-panel window params pass through untouched.
            val panelParams = WindowManager.LayoutParams().apply {
                type = WindowManager.LayoutParams.TYPE_APPLICATION
                x = 2522
                y = 448
            }
            wrapped.updateViewLayout(dummyView, panelParams)
            assertEquals(Triple("updateViewLayout", 2522, 448), recordedOps.last())

            // 5. removeViewImmediate forwards and preserves direct exception types.
            wrapped.removeViewImmediate(dummyView)
            assertEquals(1, removeCount)
            assertEquals("FakeWindowManager", wrapped.toString())

            shouldThrowOnRemove = true
            try {
                wrapped.removeViewImmediate(dummyView)
                fail("Expected IllegalStateException to propagate directly")
            } catch (expected: IllegalStateException) {
                assertEquals("expected boom", expected.message)
            }
        } finally {
            activityController.pause().stop().destroy()
        }
    }

    @Test
    fun echoSelectionContainerRestoresRealLocalViewForContentInFloatingMode() {
        val activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = activityController.get()
        val composeView = ComposeView(activity)
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        var outerFloatingView: View? = null
        var innerFloatingView: View? = null
        var outerFullscreenView: View? = null
        var innerFullscreenView: View? = null

        try {
            composeView.setContent {
                outerFloatingView = LocalView.current
                EchoSelectionContainer(floatingWindow = true) {
                    innerFloatingView = LocalView.current
                    Text("Floating selectable message")
                }
                outerFullscreenView = LocalView.current
                EchoSelectionContainer(floatingWindow = false) {
                    innerFullscreenView = LocalView.current
                    Text("Fullscreen selectable message")
                }
            }
            activity.setContentView(composeView, FrameLayout.LayoutParams(320, 200))
            looper.idleFor(Duration.ofMillis(32))
            composeView.measure(
                View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
            )
            composeView.layout(0, 0, 320, 200)
            looper.idleFor(Duration.ofMillis(32))

            assertNotNull(outerFloatingView)
            assertSame(
                "Child content inside EchoSelectionContainer must still see real LocalView",
                outerFloatingView,
                innerFloatingView
            )
            assertNotNull(outerFullscreenView)
            assertSame(outerFullscreenView, innerFullscreenView)
        } finally {
            composeView.disposeComposition()
            activityController.pause().stop().destroy()
            looper.idleFor(Duration.ofMillis(32))
        }
    }
}
