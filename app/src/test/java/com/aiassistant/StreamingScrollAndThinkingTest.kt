package com.aiassistant

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aiassistant.ui.screens.chat.AutoFollowScrollStep
import com.aiassistant.ui.screens.chat.bottomFollowDistance
import com.aiassistant.ui.screens.chat.contentViewportEndOffset
import com.aiassistant.ui.screens.chat.followMeasuredBottom
import com.aiassistant.ui.screens.chat.isAtMeasuredBottom
import com.aiassistant.ui.screens.chat.reduceAutoFollowOnScrollState
import com.aiassistant.ui.screens.chat.shouldAnimateThinkingPanelSize
import com.aiassistant.ui.screens.chat.thinkingPanelEnterTransition
import com.aiassistant.ui.screens.chat.thinkingPanelExitTransition
import java.time.Duration
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
class StreamingScrollAndThinkingTest {

    private class ComposeFrameHarness(
        private val pump: (frames: Int, frameStepMs: Long) -> Unit
    ) {
        fun advanceFrames(frames: Int = 2, frameStepMs: Long = 16L) = pump(frames, frameStepMs)
    }

    private fun withComposeHarness(
        width: Int = 600,
        height: Int = 900,
        content: @Composable () -> Unit,
        block: (ComposeFrameHarness) -> Unit
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
        val mainHandler = Handler(Looper.getMainLooper())
        val frameClock = BroadcastFrameClock()
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                mainHandler.post(block)
            }
        }
        val motionScale = object : MotionDurationScale {
            override val scaleFactor: Float = 1f
        }
        val recomposerJob = Job()
        val recomposer = Recomposer(dispatcher + frameClock + motionScale + recomposerJob)
        val recomposerScope = CoroutineScope(dispatcher + frameClock + motionScale + recomposerJob)
        recomposerScope.launch { recomposer.runRecomposeAndApplyChanges() }
        var frameTimeNanos = 1_000_000_000L
        val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        val drawBitmap = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
        val drawCanvas = android.graphics.Canvas(drawBitmap)

        fun pump(frames: Int, frameStepMs: Long) {
            repeat(frames) {
                Snapshot.sendApplyNotifications()
                mainLooper.idle()
                frameTimeNanos += frameStepMs * 1_000_000L
                frameClock.sendFrame(frameTimeNanos)
                mainLooper.idle()
                mainLooper.idleFor(Duration.ofMillis(frameStepMs))
                Snapshot.sendApplyNotifications()
                composeView.forceLayout()
                composeView.getChildAt(0)?.forceLayout()
                composeView.measure(widthSpec, heightSpec)
                composeView.layout(0, 0, width, height)
                composeView.draw(drawCanvas)
                mainLooper.idle()
            }
        }

        try {
            composeView.setParentCompositionContext(recomposer)
            composeView.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    androidx.compose.material3.MaterialTheme { content() }
                }
            }
            activity.setContentView(composeView, FrameLayout.LayoutParams(width, height))
            pump(3, 16L)
            block(ComposeFrameHarness(::pump))
        } finally {
            runCatching { composeView.disposeComposition() }
            runCatching { recomposer.cancel() }
            runCatching { recomposerJob.cancel() }
            runCatching { controller.pause().stop().destroy() }
            runCatching {
                mainLooper.idleFor(Duration.ofMillis(32))
                mainLooper.idle()
            }
        }
    }

    @Test
    fun bottomFollowDistanceAccountsForAfterContentPadding() {
        assertEquals(1760, contentViewportEndOffset(viewportEndOffset = 2160, afterContentPadding = 400))
        assertEquals(0, contentViewportEndOffset(viewportEndOffset = 200, afterContentPadding = 400))
        assertEquals(500, contentViewportEndOffset(viewportEndOffset = 500, afterContentPadding = -20))

        // At true bottom (above 400px input bar padding): zero overflow.
        assertEquals(
            0,
            bottomFollowDistance(itemOffset = 1757, itemSize = 3, viewportEnd = 2160, afterContentPadding = 400)
        )
        // Grew 65px into bottom input bar area: must report exact 65px overflow instead of 0.
        assertEquals(
            65,
            bottomFollowDistance(itemOffset = 1822, itemSize = 3, viewportEnd = 2160, afterContentPadding = 400)
        )
    }

    @Test
    fun isAtMeasuredBottomDetectsScrollUpInsideBottomPadding() {
        // Physically at bottom.
        assertTrue(
            isAtMeasuredBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleOffset = 1757,
                lastVisibleSize = 3,
                viewportEndOffset = 2160,
                afterContentPadding = 400,
                canScrollForward = false,
                tolerancePx = 24
            )
        )
        // Within 16px tolerance above input bar.
        assertTrue(
            isAtMeasuredBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleOffset = 1773,
                lastVisibleSize = 3,
                viewportEndOffset = 2160,
                afterContentPadding = 400,
                canScrollForward = true,
                tolerancePx = 24
            )
        )
        // User scrolled up 200px: anchor is still in visibleItemsInfo (hidden behind 400px bottomBar),
        // so lastVisibleIndex == 9, yet remaining overflow is 200px > 24px -> NOT at bottom.
        assertFalse(
            isAtMeasuredBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleOffset = 1957,
                lastVisibleSize = 3,
                viewportEndOffset = 2160,
                afterContentPadding = 400,
                canScrollForward = true,
                tolerancePx = 24
            )
        )
        // Anchor completely below viewport.
        assertFalse(
            isAtMeasuredBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 8,
                lastVisibleOffset = 200,
                lastVisibleSize = 2100,
                viewportEndOffset = 2160,
                afterContentPadding = 400,
                canScrollForward = true,
                tolerancePx = 24
            )
        )
    }

    @Test
    fun autoFollowReducerProtectsProgrammaticScrollAndHonorsUserDrag() {
        // Programmatic scroll seeing a transient !atBottom frame must keep autoFollow enabled.
        assertEquals(
            AutoFollowScrollStep(autoFollowOutput = true, sawUserScroll = false),
            reduceAutoFollowOnScrollState(
                currentAutoFollow = true,
                sawUserScroll = false,
                isDragging = false,
                isScrolling = true,
                isProgrammaticScroll = true,
                atBottom = false
            )
        )

        // User finger drag away from bottom immediately disables autoFollow even if programmatic flag is still active.
        assertEquals(
            AutoFollowScrollStep(autoFollowOutput = false, sawUserScroll = true),
            reduceAutoFollowOnScrollState(
                currentAutoFollow = true,
                sawUserScroll = false,
                isDragging = true,
                isScrolling = true,
                isProgrammaticScroll = true,
                atBottom = false
            )
        )

        // User fling settles away from bottom -> stays disabled, resets sawUserScroll.
        assertEquals(
            AutoFollowScrollStep(autoFollowOutput = false, sawUserScroll = false),
            reduceAutoFollowOnScrollState(
                currentAutoFollow = false,
                sawUserScroll = true,
                isDragging = false,
                isScrolling = false,
                isProgrammaticScroll = false,
                atBottom = false
            )
        )

        // User scrolls back down to bottom -> resumes autoFollow.
        val draggedToBottom = reduceAutoFollowOnScrollState(
            currentAutoFollow = false,
            sawUserScroll = false,
            isDragging = true,
            isScrolling = true,
            isProgrammaticScroll = false,
            atBottom = true
        )
        assertEquals(AutoFollowScrollStep(autoFollowOutput = true, sawUserScroll = true), draggedToBottom)
        assertEquals(
            AutoFollowScrollStep(autoFollowOutput = true, sawUserScroll = false),
            reduceAutoFollowOnScrollState(
                currentAutoFollow = draggedToBottom.autoFollowOutput,
                sawUserScroll = draggedToBottom.sawUserScroll,
                isDragging = false,
                isScrolling = false,
                isProgrammaticScroll = false,
                atBottom = true
            )
        )

        // autoScrollToBottomOnSend=false sets autoFollow=false without any user scroll;
        // staying idle at bottom must not flip it back to true.
        assertEquals(
            AutoFollowScrollStep(autoFollowOutput = false, sawUserScroll = false),
            reduceAutoFollowOnScrollState(
                currentAutoFollow = false,
                sawUserScroll = false,
                isDragging = false,
                isScrolling = false,
                isProgrammaticScroll = false,
                atBottom = true
            )
        )
    }

    @Test
    fun thinkingPanelSizeAnimationDisabledWhileGeneratingOrReducedMotion() {
        assertFalse(shouldAnimateThinkingPanelSize(isGenerating = true, reducedMotion = false))
        assertFalse(shouldAnimateThinkingPanelSize(isGenerating = true, reducedMotion = true))
        assertFalse(shouldAnimateThinkingPanelSize(isGenerating = false, reducedMotion = true))
        assertTrue(shouldAnimateThinkingPanelSize(isGenerating = false, reducedMotion = false))
    }

    @Test
    fun streamingThinkingPanelNeverClipsOrShiftsTopContentWhileExpandingAndGrowing() {
        var showThinking by mutableStateOf(false)
        var thinkingLines by mutableIntStateOf(3)
        var containerTop = 0f
        var containerHeight = 0
        var headerTop = 0f
        var contentHeight = 0
        // Also mount default AnimatedVisibility side-by-side to prove the test actually triggers
        // the Compose PreEnter+Alignment.Bottom top-clipping bug when size animation is left enabled.
        var defaultContainerTop = 0f
        var defaultHeaderTop = 0f
        var sawDefaultTopClip = false

        withComposeHarness(
            width = 600,
            height = 1600,
            content = {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.height(40.dp))
                    AnimatedVisibility(
                        visible = showThinking,
                        enter = thinkingPanelEnterTransition(isGenerating = true, reducedMotion = false),
                        exit = thinkingPanelExitTransition(isGenerating = true, reducedMotion = false),
                        modifier = Modifier.onGloballyPositioned { coords ->
                            containerTop = coords.positionInRoot().y
                            containerHeight = coords.size.height
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    contentHeight = coords.size.height
                                }
                        ) {
                            Text(
                                text = "思考内容详情",
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    headerTop = coords.positionInRoot().y
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((thinkingLines * 24).dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showThinking,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            defaultContainerTop = coords.positionInRoot().y
                        }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "默认对比",
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    defaultHeaderTop = coords.positionInRoot().y
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((thinkingLines * 24).dp)
                            )
                        }
                    }
                }
            }
        ) { harness ->
            showThinking = true
            var prevContentHeight = 0
            for (step in 1..16) {
                thinkingLines += 2
                harness.advanceFrames(frames = 2, frameStepMs = 16L)
                if (defaultHeaderTop < defaultContainerTop - 1f) {
                    sawDefaultTopClip = true
                }
                assertTrue(
                    "Step $step: 思考内容高度应随流式文本真实增长 (prev=$prevContentHeight, now=$contentHeight)",
                    contentHeight > prevContentHeight
                )
                prevContentHeight = contentHeight
                assertTrue(
                    "Step $step: 修复后的思考内容详情顶部不得上移进入裁切区 (headerTop=$headerTop, containerTop=$containerTop)",
                    headerTop >= containerTop - 0.5f
                )
                assertEquals(
                    "Step $step: 流式期间思考容器高度应即时匹配内容，不得被滞后弹簧裁切",
                    contentHeight,
                    containerHeight
                )
            }
            assertTrue(
                "对照校验：默认 expandVertically(Alignment.Bottom) 在流式增长期间确实会把顶部内容向上推入裁切区",
                sawDefaultTopClip
            )
        }
    }

    @Test
    fun staticThinkingPanelExpandsFromTopWithoutShiftingHeaderUpward() {
        var showThinking by mutableStateOf(false)
        var containerTop = 0f
        var containerHeight = 0
        var headerTop = 0f

        withComposeHarness(
            width = 600,
            height = 1200,
            content = {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.height(40.dp))
                    AnimatedVisibility(
                        visible = showThinking,
                        enter = thinkingPanelEnterTransition(isGenerating = false, reducedMotion = false),
                        exit = thinkingPanelExitTransition(isGenerating = false, reducedMotion = false),
                        modifier = Modifier.onGloballyPositioned { coords ->
                            containerTop = coords.positionInRoot().y
                            containerHeight = coords.size.height
                        }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "思考内容详情",
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    headerTop = coords.positionInRoot().y
                                }
                            )
                            Box(modifier = Modifier.fillMaxWidth().height(300.dp))
                        }
                    }
                }
            }
        ) { harness ->
            showThinking = true
            repeat(15) { frame ->
                harness.advanceFrames(frames = 1, frameStepMs = 16L)
                assertTrue(
                    "Frame $frame: 静态消息展开时顶部标题必须钉住顶端 (headerTop=$headerTop, containerTop=$containerTop)",
                    headerTop >= containerTop - 0.5f
                )
            }
            assertTrue("静态思考面板展开后应达到完整高度 (containerHeight=$containerHeight)", containerHeight >= 300)
        }
    }

    @Test
    fun followMeasuredBottomTracksEveryLineAboveBottomPaddingWithoutStallingOrJumping() {
        var streamingHeightDp by mutableIntStateOf(200)
        var followTrigger by mutableIntStateOf(0)
        var capturedListState: LazyListState? = null

        withComposeHarness(
            width = 600,
            height = 900,
            content = {
                val listState = rememberLazyListState()
                capturedListState = listState
                LaunchedEffect(followTrigger) {
                    if (followTrigger > 0) {
                        listState.followMeasuredBottom()
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 60.dp, bottom = 180.dp)
                ) {
                    items(6, key = { "history_$it" }) {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp))
                    }
                    item(key = "streaming_reply") {
                        Box(modifier = Modifier.fillMaxWidth().height(streamingHeightDp.dp))
                    }
                    item(key = "chat_bottom_anchor") {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }
            }
        ) { harness ->
            // Initial scroll to bottom.
            followTrigger++
            harness.advanceFrames(frames = 4, frameStepMs = 16L)

            val state = capturedListState!!
            assertFalse("初始贴底后不应仍有向下剩余滚动", state.canScrollForward)
            assertEquals("底部应包含 180px 的 afterContentPadding", 180, state.layoutInfo.afterContentPadding)

            // Incrementally grow 24dp per step (simulating line-by-line streaming):
            // Old code stalled inside the 180dp bottom padding for 7 steps, then jumped 180dp at once.
            for (step in 1..12) {
                val beforeTotalScroll = state.firstVisibleItemIndex * 120 + state.firstVisibleItemScrollOffset
                streamingHeightDp += 24
                harness.advanceFrames(frames = 2, frameStepMs = 16L)
                followTrigger++
                harness.advanceFrames(frames = 3, frameStepMs = 16L)

                val layout = state.layoutInfo
                val anchor = layout.visibleItemsInfo.lastOrNull { it.index == layout.totalItemsCount - 1 }
                assertTrue("Step $step: 底部锚点应保持可见", anchor != null)
                val remaining = bottomFollowDistance(
                    itemOffset = anchor!!.offset,
                    itemSize = anchor.size,
                    viewportEnd = layout.viewportEndOffset,
                    afterContentPadding = layout.afterContentPadding
                )
                assertEquals("Step $step: 每新增一行都应精确贴紧内容区底边，不得滞留在输入栏后方", 0, remaining)
                assertFalse("Step $step: 跟随完成后不应残余未消费的向下滚动", state.canScrollForward)
                val afterTotalScroll = state.firstVisibleItemIndex * 120 + state.firstVisibleItemScrollOffset
                assertEquals(
                    "Step $step: 每增长 24px 应平滑前进恰好 24px（零积压、零猛跳）",
                    24,
                    afterTotalScroll - beforeTotalScroll
                )
            }

            // Single-frame large burst exceeding afterContentPadding (pushes 1.dp anchor out of visibleItemsInfo):
            val beforeBurstScroll = state.firstVisibleItemIndex * 120 + state.firstVisibleItemScrollOffset
            streamingHeightDp += 320
            harness.advanceFrames(frames = 2, frameStepMs = 16L)
            assertTrue(
                "对照校验：+320px 单帧突发确实把 1.dp 锚点推出 visibleItemsInfo",
                state.layoutInfo.visibleItemsInfo.none { it.index == state.layoutInfo.totalItemsCount - 1 }
            )
            followTrigger++
            harness.advanceFrames(frames = 3, frameStepMs = 16L)

            val afterBurstLayout = state.layoutInfo
            val afterBurstAnchor = afterBurstLayout.visibleItemsInfo.lastOrNull {
                it.index == afterBurstLayout.totalItemsCount - 1
            }
            assertTrue("大段突发输出后锚点应被平滑拉回可见区", afterBurstAnchor != null)
            assertEquals(
                0,
                bottomFollowDistance(
                    itemOffset = afterBurstAnchor!!.offset,
                    itemSize = afterBurstAnchor.size,
                    viewportEnd = afterBurstLayout.viewportEndOffset,
                    afterContentPadding = afterBurstLayout.afterContentPadding
                )
            )
            assertFalse("大段突发输出后也应精确贴底", state.canScrollForward)
            val afterBurstScroll = state.firstVisibleItemIndex * 120 + state.firstVisibleItemScrollOffset
            assertEquals(
                "大段突发输出应恰好前进 320px",
                320,
                afterBurstScroll - beforeBurstScroll
            )
        }
    }
}
