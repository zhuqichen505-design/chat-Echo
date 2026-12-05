package com.aiassistant

import android.app.Application
import android.graphics.Matrix
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.aiassistant.ui.components.EchoSelectionContainer
import com.aiassistant.ui.components.FloatingPopupPositionCorrector
import com.aiassistant.ui.components.adjustSelectionHandlePopupLayoutParams
import com.aiassistant.ui.components.computePopupWindowPositionDrift
import com.aiassistant.ui.components.correctAnchorBoundsWithMatrix
import com.aiassistant.ui.components.correctFloatingPopupGeometry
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

    @Test
    fun correctFloatingPopupGeometryCancelsDriftClampsDisplaySizeAndPreservesImeHeight() {
        val driftedAnchor = IntRect(left = 1956 + 40, top = 206 + 320, right = 1956 + 360, bottom = 206 + 376)

        // Full-display visible frame is clamped down to the floating window host size.
        val corrected = correctFloatingPopupGeometry(
            anchorBounds = driftedAnchor,
            windowSize = IntSize(2800, 1840),
            drift = IntOffset(1956, 206),
            hostWindowSize = IntSize(900, 1400)
        )
        assertEquals(IntRect(left = 40, top = 320, right = 360, bottom = 376), corrected.anchorBounds)
        assertEquals(IntSize(900, 1400), corrected.windowSize)

        // Smaller IME-adjusted visible height is preserved instead of expanded to full host height.
        val withIme = correctFloatingPopupGeometry(
            anchorBounds = driftedAnchor,
            windowSize = IntSize(900, 760),
            drift = IntOffset(1956, 206),
            hostWindowSize = IntSize(900, 1400)
        )
        assertEquals(IntSize(900, 760), withIme.windowSize)

        // Zero drift and unmeasured host size pass through unchanged.
        val passthrough = correctFloatingPopupGeometry(
            anchorBounds = IntRect(20, 100, 320, 148),
            windowSize = IntSize(1080, 2400),
            drift = IntOffset.Zero,
            hostWindowSize = IntSize.Zero
        )
        assertEquals(IntRect(20, 100, 320, 148), passthrough.anchorBounds)
        assertEquals(IntSize(1080, 2400), passthrough.windowSize)
    }

    @Test
    fun correctAnchorBoundsWithMatrixHandlesTranslationDialogInsetScaleAndSingularMatrix() {
        val size = IntSize(320, 56)

        // Pure MagicOS freeform translation drift (1956, 206).
        val translateMatrix = Matrix().apply { postTranslate(1956f, 206f) }
        val translated = correctAnchorBoundsWithMatrix(
            anchorBounds = IntRect(IntOffset(1956 + 156, 206 + 575), size),
            viewToWindowMatrix = translateMatrix,
            hostViewLocationInWindow = IntOffset.Zero
        )
        assertEquals(IntRect(IntOffset(156, 575), size), translated)

        // Dialog host view inset (24, 60) + floating drift (1900, 150) keeps true dialog-window coords.
        val dialogMatrix = Matrix().apply { postTranslate(1924f, 210f) }
        val inDialog = correctAnchorBoundsWithMatrix(
            anchorBounds = IntRect(IntOffset(2024, 410), size),
            viewToWindowMatrix = dialogMatrix,
            hostViewLocationInWindow = IntOffset(24, 60)
        )
        assertEquals(IntRect(IntOffset(124, 260), size), inDialog)

        // Scaled floating window (0.8x) + screen origin (1000, 200): root (150, 500) -> window (1120, 600).
        val scaledMatrix = Matrix().apply {
            setScale(0.8f, 0.8f)
            postTranslate(1000f, 200f)
        }
        val scaled = correctAnchorBoundsWithMatrix(
            anchorBounds = IntRect(IntOffset(1120, 600), size),
            viewToWindowMatrix = scaledMatrix,
            hostViewLocationInWindow = IntOffset.Zero
        )
        assertEquals(IntRect(IntOffset(150, 500), size), scaled)

        // Degenerate non-invertible matrix degrades safely without throwing or corrupting anchor.
        val singular = Matrix().apply { setScale(0f, 0f) }
        val original = IntRect(IntOffset(40, 80), size)
        assertEquals(original, correctAnchorBoundsWithMatrix(original, singular, IntOffset.Zero))
    }

    @Test
    fun floatingPopupPositionCorrectorRestoresLiveHostBoundsAndPassesFullscreenThrough() {
        val activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = activityController.get()
        val root = FrameLayout(activity)
        val hostView = View(activity)
        root.addView(hostView, FrameLayout.LayoutParams(900, 1400))
        activity.setContentView(root, ViewGroup.LayoutParams(900, 1400))
        val decorView = hostView.rootView
        decorView.measure(
            View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1400, View.MeasureSpec.EXACTLY)
        )
        decorView.layout(0, 0, 900, 1400)
        try {
            val hostLoc = IntArray(2)
            hostView.getLocationInWindow(hostLoc)
            val hostOffset = IntOffset(hostLoc[0], hostLoc[1])
            val expectedHostWindowSize = IntSize(decorView.width, decorView.height)
            assertEquals(IntSize(900, 1400), expectedHostWindowSize)

            val corrector = FloatingPopupPositionCorrector(hostView)
            val anchorSize = IntSize(320, 56)

            // 1. Fullscreen (floatingWindow = false) with zero drift passes through untouched.
            corrector.floatingWindow = false
            val fullscreenWindowOrigin = IntOffset(40 + hostOffset.x, 220 + hostOffset.y)
            corrector.anchorCoordinates = fakeLayoutCoordinates(
                size = anchorSize,
                positionInRoot = Offset(40f, 220f),
                positionInWindow = Offset(fullscreenWindowOrigin.x.toFloat(), fullscreenWindowOrigin.y.toFloat())
            )
            val fullscreenGeo = corrector.correct(
                anchorBounds = IntRect(fullscreenWindowOrigin, anchorSize),
                windowSize = IntSize(1080, 2400)
            )
            assertEquals(IntRect(fullscreenWindowOrigin, anchorSize), fullscreenGeo.anchorBounds)
            assertEquals(IntSize(1080, 2400), fullscreenGeo.windowSize)

            // 2. Floating window with stale drifted anchorBounds recovers live root bounds & clamps windowSize.
            corrector.floatingWindow = true
            val floatingTrueOrigin = IntOffset(40 + hostOffset.x, 320 + hostOffset.y)
            corrector.anchorCoordinates = fakeLayoutCoordinates(
                size = anchorSize,
                positionInRoot = Offset(40f, 320f),
                positionInWindow = Offset(
                    (floatingTrueOrigin.x + 1956).toFloat(),
                    (floatingTrueOrigin.y + 206).toFloat()
                )
            )
            val floatingGeo = corrector.correct(
                // Simulate PopupLayout holding an older pre-drag drift (1800, 150) while live drift is (1956, 206).
                anchorBounds = IntRect(
                    IntOffset(floatingTrueOrigin.x + 1800, floatingTrueOrigin.y + 150),
                    anchorSize
                ),
                windowSize = IntSize(2800, 1840)
            )
            assertEquals(IntRect(floatingTrueOrigin, anchorSize), floatingGeo.anchorBounds)
            assertEquals(expectedHostWindowSize, floatingGeo.windowSize)

            // 3. Even if floatingWindow flag lags false, measurable drift still triggers full correction.
            corrector.floatingWindow = false
            val unflaggedDriftGeo = corrector.correct(
                anchorBounds = IntRect(
                    IntOffset(floatingTrueOrigin.x + 1956, floatingTrueOrigin.y + 206),
                    anchorSize
                ),
                windowSize = IntSize(2800, 1840)
            )
            assertEquals(IntRect(floatingTrueOrigin, anchorSize), unflaggedDriftGeo.anchorBounds)
            assertEquals(expectedHostWindowSize, unflaggedDriftGeo.windowSize)

            // 4. Fallback path without anchorCoordinates clamps full-display size in floating mode.
            corrector.anchorCoordinates = null
            corrector.floatingWindow = true
            val menuFallbackGeo = corrector.correct(
                anchorBounds = IntRect(IntOffset(720, 120), IntSize(48, 48)),
                windowSize = IntSize(2800, 1840)
            )
            assertEquals(expectedHostWindowSize, menuFallbackGeo.windowSize)
        } finally {
            activityController.pause().stop().destroy()
        }
    }

    private fun fakeLayoutCoordinates(
        size: IntSize,
        positionInRoot: Offset,
        positionInWindow: Offset,
        attached: Boolean = true
    ): LayoutCoordinates = object : LayoutCoordinates {
        override val size: IntSize = size
        override val providedAlignmentLines: Set<AlignmentLine> = emptySet()
        override val parentLayoutCoordinates: LayoutCoordinates? = null
        override val parentCoordinates: LayoutCoordinates? = null
        override val isAttached: Boolean = attached
        override fun windowToLocal(relativeToWindow: Offset): Offset = relativeToWindow - positionInWindow
        override fun localToWindow(relativeToLocal: Offset): Offset = relativeToLocal + positionInWindow
        override fun localToRoot(relativeToLocal: Offset): Offset = relativeToLocal + positionInRoot
        override fun localPositionOf(sourceCoordinates: LayoutCoordinates, relativeToSource: Offset): Offset = relativeToSource
        override fun localBoundingBoxOf(sourceCoordinates: LayoutCoordinates, clipBounds: Boolean): Rect = Rect.Zero
        override fun get(alignmentLine: AlignmentLine): Int = AlignmentLine.Unspecified
    }
}
