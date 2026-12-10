package com.aiassistant

import com.aiassistant.ui.components.SmoothReorderState
import com.aiassistant.ui.components.echoContentInset
import com.aiassistant.ui.components.echoContentInsetFor
import com.aiassistant.ui.components.echoHazePanel
import com.aiassistant.ui.screens.settings.cleanModelNames
import com.aiassistant.ui.screens.settings.parseModelList
import com.aiassistant.ui.screens.settings.apiModelDiscoveryEntries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.graphics.luminance
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.robolectric.Robolectric

/**
 * UI 细节统一修复回归：
 * 1. 模型列表拖拽排序必须保持自定义顺序（cleanModelNames 去重但不重排）
 * 2. SmoothReorderState 抬升量与按 key 高度记录
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34], application = android.app.Application::class, manifest = org.robolectric.annotation.Config.NONE)
class UiPolishRegressionTest {

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun pendingHandleKeyboardRequestCanBeCancelledBeforeFocus() = runTest {
        val transaction = com.aiassistant.ui.components.EditorKeyboardRequest()
        var shows = 0
        transaction.launch(this) {
            com.aiassistant.ui.components.reopenEditorKeyboard(
                action = com.aiassistant.ui.components.EditorTapAction.AssistFocus,
                requestFocus = {},
                isFocused = { false },
                isActive = { true },
                nextFrame = { delay(16) },
                showKeyboard = { shows++ }
            )
        }
        runCurrent()

        transaction.cancel()
        advanceTimeBy(100)
        runCurrent()

        assertEquals("发送或隐藏输入栏后不得再执行手柄的延迟显示", 0, shows)
    }

    @Test
    fun adaptiveContentInsetKeepsPhoneGutterAndCentresWideContent() {
        assertEquals("手机宽度保持基础留白", 12f, echoContentInsetFor(411.dp, 12.dp, 720.dp).value, 0.01f)
        assertEquals("平板宽度按 720dp 内容列居中", 292f, echoContentInsetFor(1280.dp, 12.dp, 720.dp).value, 0.01f)
        assertEquals("临界宽度不产生额外留白", 12f, echoContentInsetFor(720.dp, 12.dp, 720.dp).value, 0.01f)
        assertEquals("超宽窗口仍按 720dp 居中", 652f, echoContentInsetFor(2000.dp, 12.dp, 720.dp).value, 0.01f)
    }

    @Test
    fun wideWindowAppliesSymmetricAdaptiveGutters() {
        val bounds = mutableMapOf<String, Rect>()
        var windowWidth = 0
        measureComposeViewport(1280, 800) {
            windowWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
            Box(Modifier.fillMaxSize().padding(horizontal = echoContentInset(base = 12.dp))) {
                Box(
                    Modifier.fillMaxWidth().height(40.dp)
                        .onGloballyPositioned { bounds["row"] = it.boundsInRoot() }
                )
            }
        }
        val row = bounds.getValue("row")
        assertEquals("左右留白必须对称", row.left, 1280f - row.right, 1f)
        assertEquals(
            "留白应与窗口宽度对应的内容列一致",
            echoContentInsetFor(windowWidth.dp, 12.dp, 720.dp).value,
            row.left,
            1f
        )
    }

    @Test
    fun chatReviewPanelStackShrinksShortReviewsAndKeepsInputAdjacent() {
        val bounds = measureReviewInput(statusHeight = 30) {
            Box(Modifier.fillMaxWidth().height(48.dp))
        }

        assertEquals(48f, bounds.getValue("pending").height, .01f)
        assertEquals("短审阅内容不应撑满 440dp 上限", 78f, bounds.getValue("review").height, .01f)
        assertReviewAdjacentToInput(bounds)
    }

    @Test
    fun chatReviewInputLayoutCapsLongReviewAndKeepsInputImmediatelyBelowIt() {
        val bounds = measureReviewInput(statusHeight = 30) {
            Box(Modifier.fillMaxWidth().height(900.dp))
        }

        assertEquals("长审阅内容必须使用 440dp 上限", 440f, bounds.getValue("review").height, .01f)
        assertEquals(410f, bounds.getValue("pending").height, .01f)
        assertReviewAdjacentToInput(bounds)
    }

    @Test
    fun chatReviewInputLayoutReservesConversationSpaceOnSmallScreensAndWithTallInput() {
        for ((screenHeight, inputHeight, reviewHeight) in listOf(
            Triple(400, 80, 200), Triple(640, 360, 160), Triple(300, 180, 0)
        )) {
            val bounds = measureReviewInput(height = screenHeight, inputHeight = inputHeight, statusHeight = 24) {
                Box(Modifier.fillMaxWidth().height(900.dp))
            }

            assertEquals(reviewHeight.toFloat(), bounds.getValue("review").height, .01f)
            assertEquals("输入栏始终保有请求高度", inputHeight.toFloat(), bounds.getValue("input").height, .01f)
            assertReviewAdjacentToInput(bounds)
        }
        for (statusHeight in listOf(0, 30)) {
            val bounds = measureReviewInput(statusHeight = statusHeight) {}

            assertEquals(0f, bounds.getValue("pending").height, .01f)
            assertEquals(statusHeight.toFloat(), bounds.getValue("review").height, .01f)
            assertReviewAdjacentToInput(bounds)
        }
    }

    @Test
    fun realPendingMemoryAndTimelinePanelsStayBoundedAndAdjacentWithStatus() {
        val memory = com.aiassistant.domain.model.PendingMemoryCandidate(
            id = "synthetic-review-memory", distilledContent = "合成设定候选", originalSnippet = "合成来源", conversationId = 1
        )
        val timeline = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = "合成日程", newEvent = null, summaryNotice = "合成摘要", proposalId = "synthetic-review-timeline"
        )
        val bounds = measureReviewInput(statusHeight = 32) {
            com.aiassistant.ui.screens.chat.ChatPendingReviewPanels(
                memory = memory, timeline = timeline, onDismissMemory = {}, onAcceptMemory = { _, _ -> },
                onDismissTimeline = {}, onApplyTimeline = {}
            )
        }

        assertTrue("双候选应有实际可见高度", bounds.getValue("pending").height > 100f)
        assertTrue("短候选不应耗尽 440dp 限额", bounds.getValue("review").height < 440f)
        assertEquals(bounds.getValue("pending").bottom, bounds.getValue("status").top, .01f)
        assertReviewAdjacentToInput(bounds)
    }

    @Test
    fun realLongTimelinePanelScrollsWithinSmallScreenBudget() {
        val timeline = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = null, newEvent = null, summaryNotice = "合成摘要", proposalId = "synthetic-long-review-timeline",
            atemporalSettings = (1..12).map { index ->
                com.aiassistant.utils.AtemporalSettingItem(id = "synthetic-setting-$index", content = "合成长设定条目 $index")
            }
        )
        val bounds = measureReviewInput(height = 480, inputHeight = 100, statusHeight = 24) {
            com.aiassistant.ui.screens.chat.ChatPendingReviewPanels(
                memory = null, timeline = timeline, onDismissMemory = {}, onAcceptMemory = { _, _ -> },
                onDismissTimeline = {}, onApplyTimeline = {}
            )
        }

        assertEquals("长正文受屏幕剩余空间约束", 260f, bounds.getValue("review").height, .01f)
        assertEquals(236f, bounds.getValue("pending").height, .01f)
        assertReviewAdjacentToInput(bounds)
    }

    @Test
    fun pendingTimelineReviewShowsAndTriggersReExtractIconForSuccessAndFailure() {
        val extracted = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = "第2天·清晨",
            newEvent = com.aiassistant.utils.TimelineEventItem(timeTag = "第2天·清晨", content = "合成角色抵达古塔"),
            summaryNotice = "本轮提取结果",
            atemporalSettings = listOf(com.aiassistant.utils.AtemporalSettingItem(content = "古塔禁止火焰魔法")),
            proposalId = "synthetic-extracted-reextract"
        )
        val failed = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = null,
            newEvent = null,
            summaryNotice = "本轮提取未完成",
            extractionErrorMessage = "模型经 3 次尝试仍未返回有效的提取 JSON，请点击重新提取",
            proposalId = "synthetic-failed-reextract"
        )

        for (proposal in listOf(extracted, failed)) {
            val reExtracted = mutableListOf<String>()
            renderAndClickSemanticsNode(contentDescription = "重新提取", useDialogWindow = false) {
                com.aiassistant.ui.screens.chat.ChatPendingReviewPanels(
                    memory = null,
                    timeline = proposal,
                    onDismissMemory = {},
                    onAcceptMemory = { _, _ -> },
                    onDismissTimeline = {},
                    onApplyTimeline = {},
                    onReExtractTimeline = { reExtracted += it.proposalId }
                )
            }
            assertEquals("点击重新提取图标应触发当前提案重新读取: ${proposal.proposalId}",
                listOf(proposal.proposalId), reExtracted)
        }
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test
    fun timelineReconcileAndSettingProposalDialogsExposeReExtractIconForSuccessAndFailure() {
        val reconcileCases = listOf(
            com.aiassistant.utils.TimelineReconcileResult(
                currentStoryTime = "第1天·清晨",
                events = mutableListOf(com.aiassistant.utils.TimelineEventItem(timeTag = "第1天·清晨", content = "合成事件")),
                atemporalSettings = mutableListOf(com.aiassistant.utils.AtemporalSettingItem(content = "合成设定")),
                extractionSource = "AI_MODEL",
                modelUsed = "synthetic-model"
            ),
            com.aiassistant.utils.TimelineReconcileResult(
                currentStoryTime = "未确定",
                events = mutableListOf(),
                extractionSource = "EXTRACTION_FAILED",
                modelUsed = "synthetic-model",
                extractionErrorMessage = "经 3 次尝试后提取仍未通过校验"
            )
        )
        for (result in reconcileCases) {
            var reExtractClicks = 0
            renderAndClickSemanticsNode(contentDescription = "重新提取", useDialogWindow = true) {
                val haze = dev.chrisbanes.haze.HazeState()
                com.aiassistant.ui.screens.chat.TimelineReconcileDialog(
                    hazeState = haze,
                    initialResult = result,
                    onDismiss = {},
                    onApply = { _, _, _ -> },
                    onReExtract = { reExtractClicks++ }
                )
            }
            assertEquals("时间轴与多维设定工作台 (${result.extractionSource}) 必须提供可点击的重新提取图标按键", 1, reExtractClicks)
        }

        val proposalCases = listOf(
            com.aiassistant.ui.screens.chat.ProposedSettingBundle(
                newCharacters = listOf(
                    com.aiassistant.utils.ProposedCharacterUpdate(
                        character = com.aiassistant.domain.model.CharacterProfile(name = "合成角色"),
                        isNew = true,
                        summaryOfChanges = "新角色"
                    )
                ),
                summary = "发现新角色",
                sourceText = "合成剧情原文"
            ),
            com.aiassistant.ui.screens.chat.ProposedSettingBundle(
                summary = "故事设定提取失败",
                sourceText = "合成剧情原文",
                errorMessage = "经 3 次尝试返回的故事设定格式仍无效"
            )
        )
        for (bundle in proposalCases) {
            var reExtractClicks = 0
            renderAndClickSemanticsNode(contentDescription = "重新提取", useDialogWindow = true) {
                val haze = dev.chrisbanes.haze.HazeState()
                com.aiassistant.ui.screens.chat.EditableSettingProposalDialog(
                    hazeState = haze,
                    proposal = bundle,
                    onDismiss = {},
                    onApply = { _, _ -> },
                    onReExtract = { reExtractClicks++ }
                )
            }
            assertEquals("故事设定弹窗 (${bundle.summary}) 必须提供可点击的重新提取图标按键", 1, reExtractClicks)
        }
    }

    @Test
    fun reasoningEffortPopupIsAnInputAnchoredCardWithInputImmediatelyBelow() {
        val bounds = measureReasoningPopup()

        assertTrue("思考强度卡片必须实际显示", bounds.getValue("thinking").height > 0f)
        assertTrue("思考强度卡片必须受 220dp 上限约束", bounds.getValue("thinking").height <= 220f)
        assertEquals("思考强度卡片下方应直接接输入区", bounds.getValue("thinking").bottom, bounds.getValue("input").top, .01f)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun rapidHandleTapsKeepOnlyTheLatestKeyboardRequest() = runTest {
        val transaction = com.aiassistant.ui.components.EditorKeyboardRequest()
        val shown = mutableListOf<Int>()
        var focused = false
        repeat(4) { tap ->
            transaction.launch(this) {
                com.aiassistant.ui.components.reopenEditorKeyboard(
                    action = com.aiassistant.ui.components.EditorTapAction.AssistFocus,
                    requestFocus = {},
                    isFocused = { focused },
                    isActive = { true },
                    nextFrame = { delay(16) },
                    showKeyboard = { shown += tap }
                )
            }
            runCurrent()
            advanceTimeBy(4)
        }
        focused = true
        advanceTimeBy(64)
        runCurrent()
        assertEquals(listOf(3), shown)
    }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @org.robolectric.annotation.Config(shadows = [CountingInputMethodManager::class, ImeInsetsViewRoot::class, PopupTitleResources::class])
    @Test fun nativeEditorTapsAreNotInterceptedOrDuplicated() {
        fun resultFromTaps(
            wrapped: Boolean,
            preFocus: Boolean = true,
            hideAndRestoreBeforeTap: Boolean = false,
            tapCount: Int = 1,
            imeVisibleBeforeTap: Boolean = true
        ): Triple<Int, Int, Boolean> {
            val activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
            val activity = activityController.get()
            val composeView = ComposeView(activity)
            val focusRequester = androidx.compose.ui.focus.FocusRequester()
            var shows = 0
            var focused = false
            val keyboard = object : androidx.compose.ui.platform.SoftwareKeyboardController {
                override fun show() { shows++ }
                override fun hide() { }
            }
            try {
                composeView.setContent {
                    CompositionLocalProvider(
                        LocalDensity provides Density(1f, 1f),
                        androidx.compose.ui.platform.LocalSoftwareKeyboardController provides keyboard
                    ) {
                        val modifier = Modifier.fillMaxWidth().height(100.dp)
                            .then(Modifier.onFocusChanged { focused = it.isFocused })
                        if (wrapped) {
                            com.aiassistant.ui.components.EchoNativeTextField(
                                value = androidx.compose.ui.text.input.TextFieldValue("已有输入内容"),
                                onValueChange = {}, modifier = modifier, focusRequester = focusRequester
                            )
                        } else {
                            val state = androidx.compose.runtime.remember {
                                androidx.compose.foundation.text.input.TextFieldState("已有输入内容")
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                state = state,
                                modifier = modifier.then(Modifier.focusRequester(focusRequester))
                            )
                        }
                    }
                }
                activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(300, 100))
                val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                looper.idleFor(java.time.Duration.ofMillis(32))
                composeView.measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(300, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(100, android.view.View.MeasureSpec.EXACTLY)
                )
                composeView.layout(0, 0, 300, 100)
                composeView.dispatchWindowFocusChanged(true)
                if (preFocus) focusRequester.requestFocus()
                assertEquals("测试前焦点必须符合场景", preFocus, focused)
                if (hideAndRestoreBeforeTap) {
                    keyboard.hide()
                    composeView.dispatchWindowFocusChanged(false)
                    composeView.dispatchWindowFocusChanged(true)
                    looper.idleFor(java.time.Duration.ofMillis(32))
                }
                // Set the same observable root signal that the wrapper reads; do not infer
                // actual floating-keyboard visibility from a missing inset.
                ImeInsetsViewRoot.visible = imeVisibleBeforeTap
                composeView.dispatchApplyWindowInsets(
                    android.view.WindowInsets.Builder()
                        .setInsets(android.view.WindowInsets.Type.ime(),
                            if (imeVisibleBeforeTap) android.graphics.Insets.of(0, 0, 0, 120)
                            else android.graphics.Insets.NONE)
                        .setVisible(android.view.WindowInsets.Type.ime(), imeVisibleBeforeTap)
                        .build()
                )
                looper.idleFor(java.time.Duration.ofMillis(32))
                assertTrue("测试必须取得真实根窗口 Insets", androidx.core.view.ViewCompat.getRootWindowInsets(composeView) != null)
                assertEquals("测试必须模拟指定的实时 IME 可见性", imeVisibleBeforeTap,
                    com.aiassistant.ui.components.isImeVisibleNow(composeView, !imeVisibleBeforeTap))
                shows = 0
                CountingInputMethodManager.showRequests = 0
                repeat(tapCount) { index ->
                    // 独立单击必须超过系统双击窗口，否则 Compose 会把后一次识别为双击。
                    val now = android.os.SystemClock.uptimeMillis() + index * 400L
                    val down = android.view.MotionEvent.obtain(
                        now, now, android.view.MotionEvent.ACTION_DOWN, 60f, 30f, 0
                    )
                    val up = android.view.MotionEvent.obtain(
                        now, now + 20, android.view.MotionEvent.ACTION_UP, 60f, 30f, 0
                    )
                    try {
                        composeView.dispatchTouchEvent(down)
                        composeView.dispatchTouchEvent(up)
                        looper.idleFor(java.time.Duration.ofMillis(64))
                    } finally {
                        down.recycle()
                        up.recycle()
                    }
                }
                return Triple(shows, CountingInputMethodManager.showRequests, focused)
            } finally {
                ImeInsetsViewRoot.visible = false
                runCatching { composeView.disposeComposition() }
                runCatching { activityController.pause().stop().destroy() }
                runCatching {
                    val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                    mainLooper.idleFor(java.time.Duration.ofMillis(64))
                    mainLooper.idle()
                }
            }
        }

        val nativeOnce = resultFromTaps(wrapped = false)
        assertEquals("原生字段的点击必须实际调用键盘控制器", 1, nativeOnce.first)
        assertEquals("原生字段点击后应保持焦点", true, nativeOnce.third)
        val wrappedOnce = resultFromTaps(wrapped = true)
        assertEquals("点击后焦点必须保持", true, wrappedOnce.third)
        assertEquals("Insets 显示键盘可见时不得透传 Compose show", 0, wrappedOnce.first)
        assertEquals("Insets 显示键盘可见时不得另向 IMM 请求 show", 0, wrappedOnce.second)
        val wrappedHidden = resultFromTaps(wrapped = true, imeVisibleBeforeTap = false)
        assertEquals("Insets 显示键盘收起时点击后焦点必须保持", true, wrappedHidden.third)
        assertEquals("恢复键盘时不得另外透传 Compose show", 0, wrappedHidden.first)
        assertEquals("Insets 显示键盘收起时必须恰好向 IMM 请求一次 show", 1, wrappedHidden.second)
        assertEquals(
            "首次聚焦仍由原生字段完成",
            true,
            resultFromTaps(wrapped = true, preFocus = false, imeVisibleBeforeTap = false).third
        )
        assertEquals(
            "收起键盘及窗口恢复后点击仍需保持焦点",
            true,
            resultFromTaps(wrapped = true, hideAndRestoreBeforeTap = true,
                imeVisibleBeforeTap = false).third
        )
        val nativeRepeated = resultFromTaps(wrapped = false, tapCount = 3)
        val wrappedRepeated = resultFromTaps(wrapped = true, tapCount = 3)
        assertTrue("原生连续点击对照必须实际请求键盘", nativeRepeated.first >= 1)
        assertEquals("Insets 显示键盘可见时连续点击不得透传 Compose show", 0, wrappedRepeated.first)
        assertEquals("Insets 显示键盘可见时连续点击不得向 IMM 请求 show", 0, wrappedRepeated.second)
        assertEquals("连续点击后焦点必须保持", true, wrappedRepeated.third)
    }

    @Test fun keyboardControllerSwallowsShowWhileImeIsVisible() {
        var forwarded = 0
        var hidden = 0
        val delegate = object : androidx.compose.ui.platform.SoftwareKeyboardController {
            override fun show() { forwarded++ }
            override fun hide() { hidden++ }
        }
        var imeVisible = true
        var recovered = 0
        val controller = com.aiassistant.ui.components.ImeAwareKeyboardController(
            delegate = delegate,
            isImeVisible = { imeVisible },
            recoverHiddenIme = { recovered++ }
        )
        var tap = controller.beginTap(focused = true)
        controller.finishGesture(tap, isTap = true)
        controller.show()
        assertEquals("键盘已显示时不得再请求 show", 0, forwarded)
        assertEquals(0, recovered)
        controller.endTap(tap)
        imeVisible = false
        tap = controller.beginTap(focused = true)
        controller.finishGesture(tap, isTap = true)
        controller.show()
        controller.show()
        assertEquals("键盘已收起时必须走一次恢复路径", 1, recovered)
        assertEquals("恢复时不能同时透传 Compose show", 0, forwarded)
        controller.endTap(tap)
        tap = controller.beginTap(focused = false)
        controller.finishGesture(tap, isTap = true)
        controller.show()
        assertEquals("首次聚焦应交给 Compose 的输入会话", 1, forwarded)
        controller.endTap(tap)
        controller.hide()
        assertEquals("hide 必须始终透传", 1, hidden)
    }

    @Test fun keyboardTapGateDoesNotLetOldCleanupClearANewerGesture() {
        var forwarded = 0
        var recovered = 0
        val controller = com.aiassistant.ui.components.ImeAwareKeyboardController(
            delegate = object : androidx.compose.ui.platform.SoftwareKeyboardController {
                override fun show() { forwarded++ }
                override fun hide() = Unit
            },
            isImeVisible = { false },
            recoverHiddenIme = { recovered++ }
        )
        val oldTap = controller.beginTap(focused = true)
        controller.finishGesture(oldTap, isTap = true)
        val newTap = controller.beginTap(focused = true)
        controller.finishGesture(newTap, isTap = true)
        controller.endTap(oldTap)
        controller.show()
        assertEquals(1, recovered)
        assertEquals(0, forwarded)
        controller.endTap(newTap)

        val drag = controller.beginTap(focused = true)
        controller.finishGesture(drag, isTap = false)
        controller.show()
        assertEquals("拖动或取消不应走点击专用恢复", 1, recovered)
        assertEquals(1, forwarded)
        controller.endTap(drag)
    }

    @Test fun tapWaitsOnlyBrieflyForWindowFocusAndStopsWhenInactive() = runTest {
        var focused = false
        var active = true
        var frames = 0
        val regained = com.aiassistant.ui.components.awaitEditorWindowFocus(
            isActive = { active }, isWindowFocused = { focused }, nextFrame = {
                delay(16)
                if (++frames == 2) focused = true
            }
        )
        assertTrue(regained)
        assertEquals(2, frames)
        focused = false
        val cancelled = com.aiassistant.ui.components.awaitEditorWindowFocus(
            isActive = { active }, isWindowFocused = { focused }, nextFrame = {
                delay(16)
                active = false
            }
        )
        assertFalse(cancelled)
        active = true
        val timedOut = com.aiassistant.ui.components.awaitEditorWindowFocus(
            isActive = { active }, isWindowFocused = { false },
            nextFrame = { delay(16) }, timeoutMillis = 50
        )
        assertFalse(timedOut)
    }

    @Test fun keyboardRequestCannotShowBeforeFocusArrives() = runTest {
        var shows = 0
        com.aiassistant.ui.components.reopenEditorKeyboard(
            action = com.aiassistant.ui.components.EditorTapAction.AssistFocus,
            requestFocus = {},
            isFocused = { false },
            isActive = { true },
            nextFrame = { },
            showKeyboard = { shows++ }
        )
        assertEquals(0, shows)
    }

    @Test fun keyboardReopenWaitsForFocusToSettleAcrossFrames() = runTest {
        var focused = false
        var shows = 0
        var frames = 0
        com.aiassistant.ui.components.reopenEditorKeyboard(
            action = com.aiassistant.ui.components.EditorTapAction.AssistFocus,
            requestFocus = {},
            isFocused = { focused },
            isActive = { true },
            nextFrame = {
                frames++
                if (frames >= 2) focused = true
            },
            showKeyboard = { shows++ },
            isImeVisible = { false }
        )
        assertEquals(1, shows)
        assertEquals(2, frames)
    }

    /**
     * 请求失败时正文可能一个字符都没有，气泡高度全部来自状态胶囊与实时 Key 明细：
     * 跟随信号必须覆盖这两项，否则报错信息不会像流式输出那样推动页面上滑。
     */
    @Test fun followSignalCoversStatusAndKeyErrorsWithoutBodyText() {
        val idle = com.aiassistant.ui.screens.chat.chatFollowSignal("", "", null, emptyList())
        val reconnecting = com.aiassistant.ui.screens.chat.chatFollowSignal(
            "", "", "正在尝试重新连接（1/3）…", emptyList()
        )
        val keyError = com.aiassistant.ui.screens.chat.chatFollowSignal(
            "", "", null, listOf("Key #1 (sk-***)：第 1 次请求失败：连接超时")
        )
        assertTrue("状态胶囊文案变化必须形成新的跟随信号", idle != reconnecting)
        assertTrue("实时 Key 报错明细增加必须形成新的跟随信号", idle != keyError)
        assertEquals(
            "状态与正文都不变时不得重复触发滚动",
            reconnecting,
            com.aiassistant.ui.screens.chat.chatFollowSignal("", "", "正在尝试重新连接（1/3）…", emptyList())
        )
    }

    /** 失败收尾贴底与流式跟随同一规则：用户拖动阅读位置后立即让出。 */
    @Test fun failedReplyFollowYieldsToUserDrag() {
        assertTrue(com.aiassistant.ui.screens.chat.shouldFollowFailedReply(autoFollowOutput = true, isDragging = false))
        assertFalse(com.aiassistant.ui.screens.chat.shouldFollowFailedReply(autoFollowOutput = false, isDragging = false))
        assertFalse(com.aiassistant.ui.screens.chat.shouldFollowFailedReply(autoFollowOutput = true, isDragging = true))
    }

    @Test fun externalHandleTapPolicyOnlyAssistsFocusOrRevealsHiddenKeyboard() {
        assertEquals(
            com.aiassistant.ui.components.EditorTapAction.AssistFocus,
            com.aiassistant.ui.components.editorTapAction(
                com.aiassistant.ui.components.EditorGestureStart(focused = false, imeVisible = false)
            )
        )
        assertEquals(
            com.aiassistant.ui.components.EditorTapAction.AssistFocus,
            com.aiassistant.ui.components.editorTapAction(
                com.aiassistant.ui.components.EditorGestureStart(focused = false, imeVisible = true)
            )
        )
        assertEquals(
            com.aiassistant.ui.components.EditorTapAction.RevealKeyboard,
            com.aiassistant.ui.components.editorTapAction(
                com.aiassistant.ui.components.EditorGestureStart(focused = true, imeVisible = false)
            )
        )
        assertEquals(
            com.aiassistant.ui.components.EditorTapAction.Ignore,
            com.aiassistant.ui.components.editorTapAction(
                com.aiassistant.ui.components.EditorGestureStart(focused = true, imeVisible = true)
            )
        )
    }

    @Test fun nativeTapOnFocusedFieldRevealsHiddenKeyboardOnly() {
        // 已聚焦 + 键盘已收起：必须补一次 show()，否则点击输入框再也唤不出输入法
        assertTrue(com.aiassistant.ui.components.shouldRevealImeOnTap(focused = true, imeVisible = false))
        // 键盘已弹出：不重复 show()
        assertFalse(com.aiassistant.ui.components.shouldRevealImeOnTap(focused = true, imeVisible = true))
        // 未聚焦：交给原生点击请求焦点并唤起输入法，避免双重触发
        assertFalse(com.aiassistant.ui.components.shouldRevealImeOnTap(focused = false, imeVisible = false))
        assertFalse(com.aiassistant.ui.components.shouldRevealImeOnTap(focused = false, imeVisible = true))
    }

    @Test fun focusedHandleWithVisibleImeSkipsRedundantShow() = runTest {
        var requests = 0
        var shows = 0
        com.aiassistant.ui.components.reopenEditorKeyboard(
            action = com.aiassistant.ui.components.EditorTapAction.Ignore,
            requestFocus = { requests++ },
            isFocused = { true },
            isActive = { true },
            nextFrame = { error("输入法可见时不应等待焦点帧") },
            showKeyboard = { shows++ },
            isImeVisible = { true }
        )
        assertEquals(0, requests)
        assertEquals(0, shows)
    }

    @Test fun hiddenImeOnFocusedHandleShowsOnceWithoutRestartingFocus() = runTest {
        var requests = 0
        var shows = 0
        com.aiassistant.ui.components.reopenEditorKeyboard(
            action = com.aiassistant.ui.components.EditorTapAction.RevealKeyboard,
            requestFocus = { requests++ },
            isFocused = { true },
            isActive = { true },
            nextFrame = { error("已聚焦的字段不应等待焦点事务") },
            showKeyboard = { shows++ },
            isImeVisible = { false }
        )
        assertEquals("已聚焦时不得重复请求焦点", 0, requests)
        assertEquals("收起后只补一次 show", 1, shows)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun noOpHandleTapDoesNotCancelPendingFocus() = runTest {
        val transaction = com.aiassistant.ui.components.EditorKeyboardRequest()
        var recovered = 0
        transaction.launch(this) {
            delay(32)
            recovered++
        }
        runCurrent()

        transaction.launch(this, com.aiassistant.ui.components.EditorTapAction.Ignore) {
            error("让行点击不得启动新事务")
        }
        advanceTimeBy(64)
        runCurrent()

        assertEquals("无需处理的手柄点击不得取消正在执行的聚焦", 1, recovered)
    }

    @Test fun inactiveHandleRequestCannotRevealKeyboard() = runTest {
        var requests = 0
        var shows = 0
        com.aiassistant.ui.components.reopenEditorKeyboard(
            action = com.aiassistant.ui.components.EditorTapAction.RevealKeyboard,
            requestFocus = { requests++ },
            isFocused = { true },
            isActive = { false },
            nextFrame = { error("失活请求不得等待帧") },
            showKeyboard = { shows++ },
            isImeVisible = { false }
        )
        assertEquals(0, requests)
        assertEquals(0, shows)
    }

    @Test fun paperParagraphsUseDifferentIndentAndKeepTextOutsideTheStyle() {
        val base = androidx.compose.ui.text.TextStyle(fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp))
        val deckle = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Deckle)
        val cotton = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Cotton)
        val lacquer = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Lacquer)
        val newsprint = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint)
        assertEquals(androidx.compose.ui.unit.TextUnit(2f, androidx.compose.ui.unit.TextUnitType.Em), deckle.textIndent?.firstLine)
        assertEquals(androidx.compose.ui.text.style.TextAlign.Justify, deckle.textAlign)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, cotton.textIndent)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, lacquer.textIndent)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, newsprint.textIndent)
        assertEquals(base.fontSize, deckle.fontSize)
        assertEquals(base, com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.None))
    }

    @Test fun paperAppearancePresetsArePersistableAndUseDistinctThemeTokens() {
        val presets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.DECKLE,
            com.aiassistant.utils.EchoAppearancePreset.COTTON
        )
        assertEquals(presets, presets.map { com.aiassistant.utils.EchoAppearancePreset.sanitize(it) })
        assertTrue(com.aiassistant.utils.EchoAppearancePreset.values.containsAll(presets))
        val deckleLight = com.aiassistant.ui.theme.echoColorScheme(com.aiassistant.utils.EchoAppearancePreset.DECKLE, false)
        val cottonLight = com.aiassistant.ui.theme.echoColorScheme(com.aiassistant.utils.EchoAppearancePreset.COTTON, false)
        assertTrue("毛边文库和棉纸诗笺应有不同主色", deckleLight.primary != cottonLight.primary)
        assertTrue("毛边文库和棉纸诗笺应有不同背景", deckleLight.background != cottonLight.background)
        assertTrue("纸张主题使用较平的面板形状", com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.DECKLE).flatSurfaces)
        assertTrue(com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.COTTON).flatSurfaces)
    }

    @Test fun archivedPresetsFallbackAndDifferentiatedSchemesMeetContrast() {
        for (archived in listOf("folio", "sonar", "screening")) {
            assertFalse("$archived 已归档不应出现在活跃主题列表", archived in com.aiassistant.utils.EchoAppearancePreset.values)
            assertEquals(
                com.aiassistant.utils.EchoAppearancePreset.EXISTING,
                com.aiassistant.utils.EchoAppearancePreset.sanitize(archived)
            )
        }
        val presets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.DECKLE,
            com.aiassistant.utils.EchoAppearancePreset.LACQUER,
            com.aiassistant.utils.EchoAppearancePreset.EDITION,
            com.aiassistant.utils.EchoAppearancePreset.BAUHAUS
        )
        assertEquals(presets, presets.map { com.aiassistant.utils.EchoAppearancePreset.sanitize(it) })
        assertTrue(com.aiassistant.utils.EchoAppearancePreset.values.containsAll(presets))

        fun contrast(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Float {
            val lighter = maxOf(fg.luminance(), bg.luminance())
            val darker = minOf(fg.luminance(), bg.luminance())
            return (lighter + .05f) / (darker + .05f)
        }

        val light = presets.associateWith { com.aiassistant.ui.theme.echoColorScheme(it, false) }
        val dark = presets.associateWith { com.aiassistant.ui.theme.echoColorScheme(it, true) }
        assertEquals("四套主题浅色主色必须两两不同", 4, light.values.map { it.primary }.toSet().size)
        assertEquals("四套主题浅色画布背景必须两两不同", 4, light.values.map { it.background }.toSet().size)
        assertEquals("四套主题深色背景必须两两不同", 4, dark.values.map { it.background }.toSet().size)
        assertEquals("四套主题深色主色必须两两不同", 4, dark.values.map { it.primary }.toSet().size)
        for ((preset, scheme) in light + dark) {
            assertTrue("$preset 必须有独立的面板层级", scheme.surface != scheme.background || scheme.surfaceContainer != scheme.surface)
            assertTrue("$preset 正文对比度不足", contrast(scheme.onBackground, scheme.background) >= 4.5f)
            assertTrue("$preset 主操作对比度不足", contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
            assertTrue("$preset 次操作对比度不足", contrast(scheme.onSecondary, scheme.secondary) >= 4.5f)
            assertTrue("$preset 主容器文字对比度不足", contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f)
            assertTrue("$preset 次容器文字对比度不足", contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
            assertTrue("$preset 第三容器文字对比度不足", contrast(scheme.onTertiaryContainer, scheme.tertiaryContainer) >= 4.5f)
            assertTrue("$preset 错误状态对比度不足", contrast(scheme.onError, scheme.error) >= 4.5f)
            assertTrue("$preset 辅助文字对比度不足", contrast(scheme.onSurfaceVariant, scheme.surface) >= 4.5f)
        }
    }

    @Test fun deckleLacquerEditionAndBauhausCarryDistinctMaterialsShapesAndTypography() {
        val deckle = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.DECKLE)
        val lacquer = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER)
        val edition = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.EDITION)
        val bauhaus = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.BAUHAUS)

        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Deckle, deckle.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Lacquer, lacquer.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint, edition.paperMaterial)
        assertTrue(bauhaus.hardShadow)
        assertTrue(bauhaus.strongOutline)
        assertTrue(
            "构型的面板必须使用低圆角几何轮廓",
            com.aiassistant.ui.theme.echoShapesFor(com.aiassistant.utils.EchoAppearancePreset.BAUHAUS).medium
                is androidx.compose.foundation.shape.RoundedCornerShape
        )
        assertEquals(
            androidx.compose.ui.text.font.FontWeight.Bold,
            com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.BAUHAUS).titleLarge.fontWeight
        )

        // 毛边文库、漆匣、晨刊三者在圆角、字体家族与段首缩进上必须显著区隔
        assertTrue("晨刊直角 < 毛边文库中圆角 < 漆匣匣盒圆角",
            edition.panelCornerRadius < deckle.panelCornerRadius && deckle.panelCornerRadius < lacquer.panelCornerRadius)
        val deckleType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.DECKLE)
        val lacquerType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER)
        val editionType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.EDITION)
        assertEquals("三者正文必须使用三种不同字族", 3,
            setOf(deckleType.bodyLarge.fontFamily, lacquerType.bodyLarge.fontFamily, editionType.bodyLarge.fontFamily).size)
        assertTrue("漆匣标题与毛边文库标题字族须区分", lacquerType.titleLarge.fontFamily != deckleType.titleLarge.fontFamily)
    }

    @Test fun celadonBlueprintAndLacquerCarryDistinctCraftDetailsTexturesAndContrast() {
        val presets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.CELADON,
            com.aiassistant.utils.EchoAppearancePreset.BLUEPRINT,
            com.aiassistant.utils.EchoAppearancePreset.LACQUER
        )
        assertEquals(presets, presets.map { com.aiassistant.utils.EchoAppearancePreset.sanitize(it) })
        assertTrue(com.aiassistant.utils.EchoAppearancePreset.values.containsAll(presets))

        val celadon = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.CELADON)
        val blueprint = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.BLUEPRINT)
        val lacquer = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER)

        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Celadon, celadon.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.CeladonCrackle, celadon.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.CeramicRim, celadon.frameOrnament)
        assertTrue("青瓷应使用温润大圆角", celadon.panelCornerRadius >= androidx.compose.ui.unit.Dp(18f))

        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.None, blueprint.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.BlueprintDraft, blueprint.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.BlueprintBrackets, blueprint.frameOrnament)
        assertTrue("蓝图应使用精密小圆角", blueprint.panelCornerRadius <= androidx.compose.ui.unit.Dp(4f))

        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Lacquer, lacquer.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.LacquerFrame, lacquer.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.LacquerDoubleFrame, lacquer.frameOrnament)
        assertTrue("漆匣应使用独立中圆角", lacquer.panelCornerRadius > blueprint.panelCornerRadius && lacquer.panelCornerRadius < celadon.panelCornerRadius)

        assertEquals(
            androidx.compose.ui.text.font.FontFamily.Monospace,
            com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.BLUEPRINT).labelMedium.fontFamily
        )
        assertTrue(
            "青瓷标题应使用纤雅古典字体",
            com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.CELADON).titleLarge.fontFamily
                != androidx.compose.ui.text.font.FontFamily.Default
        )
        assertTrue(
            "漆匣标题应使用纤雅古典字体，正文保持现代无衬线以区分书卷体",
            com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER).titleLarge.fontFamily
                != androidx.compose.ui.text.font.FontFamily.Default
        )
        assertEquals(
            androidx.compose.ui.text.font.FontFamily.Default,
            com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER).bodyLarge.fontFamily
        )
        val base = androidx.compose.ui.text.TextStyle(fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp))
        assertEquals(androidx.compose.ui.text.style.TextIndent.None,
            com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Lacquer).textIndent)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None,
            com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Celadon).textIndent)

        // 纹理贴图在浅深双模式下均可正常生成且尺寸一致
        for (material in listOf(com.aiassistant.ui.theme.EchoPaperMaterial.Celadon, com.aiassistant.ui.theme.EchoPaperMaterial.Lacquer)) {
            for (dark in listOf(false, true)) {
                val bmp = com.aiassistant.ui.theme.createPaperTexture(material, dark, 1f)
                assertTrue(bmp.width >= 128 && bmp.height >= 128)
            }
        }
    }

    @Test fun editionThemeCarriesCoolNewsprintEditorialDetails() {
        val preset = com.aiassistant.utils.EchoAppearancePreset.EDITION
        assertEquals(preset, com.aiassistant.utils.EchoAppearancePreset.sanitize(preset))
        assertTrue(preset in com.aiassistant.utils.EchoAppearancePreset.values)

        val edition = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint, edition.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.NewsRegister, edition.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.CropMarks, edition.frameOrnament)
        assertTrue("晨刊应使用纸片平面材质", edition.flatSurfaces)
        assertTrue("晨刊应使用硬朗油墨描边", edition.strongOutline)
        assertFalse("晨刊问句不铺强调底色", edition.accentUserBubble)
        assertTrue("晨刊面板应保持报纸式直角", edition.panelCornerRadius.value <= 2f)

        val editionType = com.aiassistant.ui.theme.echoTypographyFor(preset)
        assertTrue("晨刊大标题应使用粗体刊头衬线字", editionType.titleLarge.fontFamily != androidx.compose.ui.text.font.FontFamily.Default)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Bold, editionType.titleLarge.fontWeight)
        assertTrue("晨刊正文应使用清晰无衬线黑体以区别于书本宋体", editionType.bodyLarge.fontFamily != editionType.titleLarge.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Monospace, editionType.labelSmall.fontFamily)

        val base = androidx.compose.ui.text.TextStyle(
            fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Start,
            com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint).textAlign
        )
        assertEquals(
            androidx.compose.ui.text.style.TextIndent.None,
            com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint).textIndent
        )

        for (dark in listOf(false, true)) {
            val bitmap = com.aiassistant.ui.theme.createPaperTexture(com.aiassistant.ui.theme.EchoPaperMaterial.Newsprint, dark, 1f)
            assertTrue(bitmap.width >= 128 && bitmap.height >= 128)
        }

        val deckleLight = com.aiassistant.ui.theme.echoColorScheme(com.aiassistant.utils.EchoAppearancePreset.DECKLE, false)
        val lacquerLight = com.aiassistant.ui.theme.echoColorScheme(com.aiassistant.utils.EchoAppearancePreset.LACQUER, false)
        val editionLight = com.aiassistant.ui.theme.echoColorScheme(preset, false)
        assertTrue("晨刊冷灰蓝新闻纸应与毛边暖古籍纸明显区隔", editionLight.background.blue > editionLight.background.red)
        assertTrue("毛边文库应呈暖羊皮纸色调", deckleLight.background.red > deckleLight.background.blue)
        assertTrue("漆匣浅色应呈绯红朱漆主色", lacquerLight.primary.red > lacquerLight.primary.blue && lacquerLight.primary != deckleLight.primary)
    }

    @Test fun clearSkyAndIndexThemesCarryAirAndCatalogueDetails() {
        val presets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY,
            com.aiassistant.utils.EchoAppearancePreset.INDEX
        )
        assertEquals(presets, presets.map { com.aiassistant.utils.EchoAppearancePreset.sanitize(it) })
        assertTrue(com.aiassistant.utils.EchoAppearancePreset.values.containsAll(presets))

        val clearSky = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY)
        val index = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.INDEX)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.SkyMist, clearSky.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.SkyCurrents, clearSky.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.SkyHorizon, clearSky.frameOrnament)
        assertTrue("晴空应使用开阔的大圆角", clearSky.panelCornerRadius.value >= 22f)
        assertTrue("晴空用户消息应使用轻蓝强调底色", clearSky.accentUserBubble)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.IndexStock, index.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.IndexCatalogue, index.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.IndexTab, index.frameOrnament)
        assertTrue("索引应使用目录卡式小圆角", index.panelCornerRadius.value <= 6f)
        assertTrue("索引应使用清晰卡片描边", index.strongOutline)
        assertFalse("索引用户消息应保留卡纸底色", index.accentUserBubble)
        assertTrue(com.aiassistant.ui.theme.echoShapesFor(com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY).medium is androidx.compose.foundation.shape.RoundedCornerShape)
        assertTrue(com.aiassistant.ui.theme.echoShapesFor(com.aiassistant.utils.EchoAppearancePreset.INDEX).medium is androidx.compose.foundation.shape.RoundedCornerShape)

        val clearTypography = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY)
        val indexTypography = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.INDEX)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Medium, clearTypography.titleLarge.fontWeight)
        assertEquals(27f, clearTypography.bodyLarge.lineHeight.value)
        assertTrue("索引标题应使用目录衬线字体", indexTypography.titleLarge.fontFamily != androidx.compose.ui.text.font.FontFamily.Default)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Monospace, indexTypography.labelMedium.fontFamily)
        assertTrue("索引正文节奏应比晴空紧凑", indexTypography.bodyLarge.lineHeight.value < clearTypography.bodyLarge.lineHeight.value)

        val base = androidx.compose.ui.text.TextStyle(
            fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)
        )
        val skyParagraph = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.SkyMist)
        val indexParagraph = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.IndexStock)
        assertEquals(androidx.compose.ui.text.style.TextAlign.Start, skyParagraph.textAlign)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, skyParagraph.textIndent)
        assertEquals(androidx.compose.ui.text.style.TextAlign.Justify, indexParagraph.textAlign)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, indexParagraph.textIndent)
        assertEquals(base.fontSize, skyParagraph.fontSize)
        assertEquals(base.fontSize, indexParagraph.fontSize)

        for (material in listOf(
            com.aiassistant.ui.theme.EchoPaperMaterial.SkyMist,
            com.aiassistant.ui.theme.EchoPaperMaterial.IndexStock
        )) {
            for (dark in listOf(false, true)) {
                val bitmap = com.aiassistant.ui.theme.createPaperTexture(material, dark, 1f)
                assertTrue(bitmap.width >= 128 && bitmap.height >= 128)
            }
        }
    }

    @Test fun everyPresetHasNonColorStructuralStyleAndTypography() {
        val nonDefaultPresets = com.aiassistant.utils.EchoAppearancePreset.values
            .filter { it != com.aiassistant.utils.EchoAppearancePreset.EXISTING }
        for (preset in nonDefaultPresets) {
            val style = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
            assertTrue("$preset 必须启用独立面板形态（不得只是纯换色）", style.flatSurfaces)
            assertTrue(
                "$preset 必须具备结构/边饰/材质或版式特征",
                style.frameOrnament != com.aiassistant.ui.theme.EchoFrameOrnament.None ||
                    style.surfacePattern != com.aiassistant.ui.theme.EchoSurfacePattern.None ||
                    style.headerStyle != com.aiassistant.ui.theme.EchoHeaderStyle.Default ||
                    style.cutCorners ||
                    style.hardShadow
            )
            assertTrue(
                "$preset 必须有独立排版字体参数",
                com.aiassistant.ui.theme.echoTypographyFor(preset) != com.aiassistant.ui.theme.Typography
            )
            val lightScheme = com.aiassistant.ui.theme.echoColorScheme(preset, false)
            assertTrue(
                "$preset 浅色模式下卡片 surface 与画布 background 必须可区分",
                lightScheme.surface != lightScheme.background
            )
        }

        val voyage = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.NIGHT_VOYAGE)
        assertEquals(com.aiassistant.ui.theme.EchoPaperMaterial.NauticalVellum, voyage.paperMaterial)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.NauticalChart, voyage.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.VoyageCompass, voyage.frameOrnament)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.Logbook, voyage.messageMetaStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.NauticalHeading, voyage.markdownHeadingStyle)

        val mono = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.MONO)
        assertTrue(mono.isMonochrome)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.SwissGrid, mono.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoFrameOrnament.SwissRule, mono.frameOrnament)
        assertEquals(com.aiassistant.ui.theme.EchoHeaderStyle.SwissEditorial, mono.headerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.SwissStamp, mono.messageMetaStyle)

        val clearSky = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY)
        assertEquals(com.aiassistant.ui.theme.EchoDividerStyle.HorizonFade, clearSky.dividerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.AiryHorizon, clearSky.markdownHeadingStyle)

        val index = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.INDEX)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.CatalogHeading, index.markdownHeadingStyle)

        val deckle = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.DECKLE)
        assertEquals(com.aiassistant.ui.theme.EchoSurfacePattern.DeckleEdge, deckle.surfacePattern)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.Colophon, deckle.messageMetaStyle)

        val cotton = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.COTTON)
        assertEquals(com.aiassistant.ui.theme.EchoDividerStyle.VersePause, cotton.dividerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.VerseHeading, cotton.markdownHeadingStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.VerseNote, cotton.messageMetaStyle)

        val blueprint = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.BLUEPRINT)
        assertEquals(com.aiassistant.ui.theme.EchoDividerStyle.DashedTick, blueprint.dividerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.TechnicalPrefix, blueprint.markdownHeadingStyle)

        val bauhaus = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.BAUHAUS)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.GeometricTag, bauhaus.messageMetaStyle)

        val celadon = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.CELADON)
        val lacquer = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.LACQUER)
        assertEquals(com.aiassistant.ui.theme.EchoDividerStyle.CeramicWave, celadon.dividerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.CeladonSeal, celadon.markdownHeadingStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.SealMark, celadon.messageMetaStyle)
        assertEquals(com.aiassistant.ui.theme.EchoDividerStyle.GiltDoubleRule, lacquer.dividerStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMarkdownHeadingStyle.LacquerPlaque, lacquer.markdownHeadingStyle)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.PlaqueStamp, lacquer.messageMetaStyle)

        val edition = com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.EDITION)
        assertEquals(com.aiassistant.ui.theme.EchoMessageMetaStyle.PressDateline, edition.messageMetaStyle)

        val identities = nonDefaultPresets.map { preset ->
            val s = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
            s.frameOrnament to s.headerStyle
        }.toSet()
        assertEquals("全部 11 套非默认主题必须拥有互异的框饰与版头组合", nonDefaultPresets.size, identities.size)

        fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float =
            (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)
        for (preset in com.aiassistant.utils.EchoAppearancePreset.values) {
            for (dark in listOf(false, true)) {
                val scheme = com.aiassistant.ui.theme.echoColorScheme(preset, dark)
                assertTrue("$preset 正文对比度不足", contrast(scheme.onBackground, scheme.background) >= 4.5f)
                assertTrue("$preset 主操作对比度不足", contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
                assertTrue("$preset 次操作对比度不足", contrast(scheme.onSecondary, scheme.secondary) >= 4.5f)
                assertTrue("$preset 第三操作对比度不足", contrast(scheme.onTertiary, scheme.tertiary) >= 4.5f)
                assertTrue("$preset 主容器对比度不足", contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f)
                assertTrue("$preset 次容器对比度不足", contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
                assertTrue("$preset 第三容器对比度不足", contrast(scheme.onTertiaryContainer, scheme.tertiaryContainer) >= 4.5f)
                assertTrue("$preset 辅助文字对比度不足", contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5f)
            }
        }

        val base = androidx.compose.ui.text.TextStyle(
            fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)
        )
        val nauticalParagraph = com.aiassistant.ui.components.paperParagraphStyle(base, com.aiassistant.ui.theme.EchoPaperMaterial.NauticalVellum)
        assertEquals(androidx.compose.ui.text.style.TextAlign.Start, nauticalParagraph.textAlign)
        assertEquals(androidx.compose.ui.text.style.TextIndent.None, nauticalParagraph.textIndent)
        assertEquals(base.fontSize, nauticalParagraph.fontSize)
    }

    @Test fun inputResizeHandleMatchesPanelGeometryAcrossAllPresets() {
        val rightAnglePresets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.BLUEPRINT,
            com.aiassistant.utils.EchoAppearancePreset.EDITION,
            com.aiassistant.utils.EchoAppearancePreset.BAUHAUS,
            com.aiassistant.utils.EchoAppearancePreset.MONO
        )
        rightAnglePresets.forEach { preset ->
            val style = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
            assertEquals(
                "$preset 方角输入框右上角拖拽手柄应为直角",
                com.aiassistant.ui.screens.chat.InputResizeHandleStyle.RightAngle,
                com.aiassistant.ui.screens.chat.inputResizeHandleStyleFor(style)
            )
            assertEquals(style.panelCornerRadius, com.aiassistant.ui.screens.chat.inputOuterCornerRadius(style))
        }

        val roundedAnglePresets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.INDEX,
            com.aiassistant.utils.EchoAppearancePreset.DECKLE,
            com.aiassistant.utils.EchoAppearancePreset.COTTON
        )
        roundedAnglePresets.forEach { preset ->
            val style = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
            assertEquals(
                "$preset 中小圆角输入框手柄应匹配圆角拐角",
                com.aiassistant.ui.screens.chat.InputResizeHandleStyle.RoundedAngle,
                com.aiassistant.ui.screens.chat.inputResizeHandleStyleFor(style)
            )
        }

        val arcPresets = listOf(
            com.aiassistant.utils.EchoAppearancePreset.EXISTING,
            com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY,
            com.aiassistant.utils.EchoAppearancePreset.CELADON,
            com.aiassistant.utils.EchoAppearancePreset.NIGHT_VOYAGE,
            com.aiassistant.utils.EchoAppearancePreset.LACQUER
        )
        arcPresets.forEach { preset ->
            val style = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
            assertEquals(
                "$preset 大圆角输入框手柄应为同心圆弧",
                com.aiassistant.ui.screens.chat.InputResizeHandleStyle.Arc,
                com.aiassistant.ui.screens.chat.inputResizeHandleStyleFor(style)
            )
        }
        assertEquals(
            androidx.compose.ui.unit.Dp(22f),
            com.aiassistant.ui.screens.chat.inputOuterCornerRadius(
                com.aiassistant.ui.theme.echoThemeStyleFor(com.aiassistant.utils.EchoAppearancePreset.EXISTING)
            )
        )
    }

    @Test fun themedMessageClockAndDurationReflectThemeMetaStyle() {
        val ts = 1_700_000_000_000L
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.Logbook)
                .startsWith("LOG ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.CatalogueStamp)
                .contains(" / ")
        )
        assertEquals(
            com.aiassistant.ui.screens.chat.formatMessageClock(ts),
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.Default)
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.SwissStamp)
                .contains(" · ")
        )
        val colophon = com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.Colophon)
        assertTrue(colophon.startsWith("— ") && colophon.endsWith(" —"))
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.VerseNote)
                .startsWith("· ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.GeometricTag)
                .startsWith("■ ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.SealMark)
                .startsWith("○ ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.PlaqueStamp)
                .startsWith("◆ ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.PressDateline)
                .startsWith("ED. ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.AiryNote)
                .startsWith("◦ ")
        )
        assertTrue(
            com.aiassistant.ui.theme.formatThemedMessageClock(ts, com.aiassistant.ui.theme.EchoMessageMetaStyle.DraftStamp)
                .startsWith("DWG ")
        )
    }

    @Test fun allTwelvePresetsHaveUniqueStructuralChromeAndReadableSyntaxPalettes() {
        val presets = com.aiassistant.utils.EchoAppearancePreset.values
        assertEquals(12, presets.size)
        val styles = presets.associateWith { com.aiassistant.ui.theme.echoThemeStyleFor(it) }

        assertEquals("全部 12 套主题须具备互异的页面底纹", 12, styles.values.map { it.surfacePattern }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的框饰工艺", 12, styles.values.map { it.frameOrnament }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的版头风格", 12, styles.values.map { it.headerStyle }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的分隔线风格", 12, styles.values.map { it.dividerStyle }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的 Markdown 标题饰样", 12, styles.values.map { it.markdownHeadingStyle }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的消息元数据格式", 12, styles.values.map { it.messageMetaStyle }.toSet().size)
        assertEquals("全部 12 套主题须具备互异的代码高亮体系", 12, styles.values.map { it.codeSyntaxStyle }.toSet().size)

        // 核验内置中文字体在不同风格家族间的区隔
        val cottonType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.COTTON)
        val celadonType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.CELADON)
        val deckleType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.DECKLE)
        val clearSkyType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.CLEAR_SKY)
        val monoType = com.aiassistant.ui.theme.echoTypographyFor(com.aiassistant.utils.EchoAppearancePreset.MONO)
        assertTrue("棉纸诗笺标题应区分于毛边文库书宋", cottonType.titleLarge.fontFamily != deckleType.titleLarge.fontFamily)
        assertEquals("青瓷与棉纸诗笺应共享纤雅小薇标题体", cottonType.titleLarge.fontFamily, celadonType.titleLarge.fontFamily)
        assertTrue("晴空应使用内置清晰黑体而非默认系统体", clearSkyType.titleLarge.fontFamily != androidx.compose.ui.text.font.FontFamily.Default)
        assertEquals("墨白与晴空应使用内置清晰黑体标题", clearSkyType.titleLarge.fontFamily, monoType.titleLarge.fontFamily)

        // 核验 15 套主题代码块语法高亮在浅/深模式下的 WCAG AA 对比度与墨白纯黑白秩序
        fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float =
            (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)

        for (preset in presets) {
            val syntaxStyle = styles.getValue(preset).codeSyntaxStyle
            val header = com.aiassistant.ui.components.markdown.formatCodeBlockHeaderLabel("kotlin", syntaxStyle)
            assertTrue("$preset 代码块标头须包含语言名", header.contains("kotlin", ignoreCase = true))
            for (dark in listOf(false, true)) {
                val bg = com.aiassistant.ui.theme.echoColorScheme(preset, dark).surfaceContainerHigh
                val palette = com.aiassistant.ui.components.markdown.codeSyntaxPaletteFor(syntaxStyle, dark)
                listOf(
                    "default" to palette.default,
                    "keyword" to palette.keyword,
                    "string" to palette.string,
                    "number" to palette.number,
                    "type" to palette.type
                ).forEach { (role, fg) ->
                    val ratio = contrast(fg, bg)
                    assertTrue("$preset dark=$dark code.$role 对比度不足 ($ratio)", ratio >= 4.5f)
                }
                val commentRatio = contrast(palette.comment, bg)
                assertTrue("$preset dark=$dark code.comment 对比度不足 ($commentRatio)", commentRatio >= 3.5f)
                if (preset == com.aiassistant.utils.EchoAppearancePreset.MONO) {
                    assertTrue("墨白代码字符串应以斜体区分层级", palette.italicStrings)
                    listOf(palette.default, palette.keyword, palette.string, palette.number, palette.type, palette.comment)
                        .forEach { c ->
                            assertEquals("墨白语法色必须保持纯黑白灰 (R==G)", c.red, c.green, 0.001f)
                            assertEquals("墨白语法色必须保持纯黑白灰 (G==B)", c.green, c.blue, 0.001f)
                        }
                }
            }
        }
    }

    @Test fun messageFooterSwapsFavoriteAndEditPositionsForUserAndAssistant() {
        val userOverflow = com.aiassistant.ui.screens.chat.resolveFooterOverflowActions(
            isUser = true,
            hasEdit = true,
            hasToggleFavorite = true,
            hasTogglePin = true,
            hasToggleExclude = true,
            hasInPlaceRefine = false,
            hasDelete = true
        )
        assertEquals(
            listOf(
                com.aiassistant.ui.screens.chat.FooterOverflowAction.RE_EDIT,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.FAVORITE,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.PIN,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.EXCLUDE,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.DELETE
            ),
            userOverflow
        )
        val userInline = com.aiassistant.ui.screens.chat.resolveFooterInlineActions(
            isUser = true,
            hasEdit = true,
            hasEditInPlace = true,
            hasBranch = false,
            hasQuote = true,
            hasRegenerate = false,
            hasSecondaryActions = userOverflow.isNotEmpty()
        )
        assertEquals(
            listOf(
                com.aiassistant.ui.screens.chat.FooterInlineAction.COPY,
                com.aiassistant.ui.screens.chat.FooterInlineAction.EDIT_IN_PLACE,
                com.aiassistant.ui.screens.chat.FooterInlineAction.QUOTE,
                com.aiassistant.ui.screens.chat.FooterInlineAction.MORE
            ),
            userInline
        )

        val assistantOverflow = com.aiassistant.ui.screens.chat.resolveFooterOverflowActions(
            isUser = false,
            hasEdit = true,
            hasToggleFavorite = true,
            hasTogglePin = true,
            hasToggleExclude = true,
            hasInPlaceRefine = true,
            hasDelete = true
        )
        assertEquals(
            listOf(
                com.aiassistant.ui.screens.chat.FooterOverflowAction.FAVORITE,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.PIN,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.EXCLUDE,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.IN_PLACE_REFINE,
                com.aiassistant.ui.screens.chat.FooterOverflowAction.DELETE
            ),
            assistantOverflow
        )
        val assistantInline = com.aiassistant.ui.screens.chat.resolveFooterInlineActions(
            isUser = false,
            hasEdit = true,
            hasEditInPlace = false,
            hasBranch = true,
            hasQuote = false,
            hasRegenerate = true,
            hasSecondaryActions = assistantOverflow.isNotEmpty()
        )
        assertEquals(
            listOf(
                com.aiassistant.ui.screens.chat.FooterInlineAction.COPY,
                com.aiassistant.ui.screens.chat.FooterInlineAction.EDIT_REPLY,
                com.aiassistant.ui.screens.chat.FooterInlineAction.BRANCH,
                com.aiassistant.ui.screens.chat.FooterInlineAction.REGENERATE,
                com.aiassistant.ui.screens.chat.FooterInlineAction.MORE
            ),
            assistantInline
        )

        // 仅保留“收藏”二级动作时仍需显示更多菜单入口
        val favoriteOnlyOverflow = com.aiassistant.ui.screens.chat.resolveFooterOverflowActions(
            isUser = false,
            hasEdit = true,
            hasToggleFavorite = true,
            hasTogglePin = false,
            hasToggleExclude = false,
            hasInPlaceRefine = false,
            hasDelete = false
        )
        assertEquals(listOf(com.aiassistant.ui.screens.chat.FooterOverflowAction.FAVORITE), favoriteOnlyOverflow)
        assertTrue(
            com.aiassistant.ui.screens.chat.resolveFooterInlineActions(
                isUser = false,
                hasEdit = true,
                hasEditInPlace = false,
                hasBranch = false,
                hasQuote = false,
                hasRegenerate = false,
                hasSecondaryActions = favoriteOnlyOverflow.isNotEmpty()
            ).contains(com.aiassistant.ui.screens.chat.FooterInlineAction.MORE)
        )
    }

    @Test fun editRegenerateIconCombinesPenAndRefreshVectorPaths() {
        val icon = com.aiassistant.ui.screens.chat.EchoEditRegenerateIcon
        assertEquals(24f, icon.viewportWidth, 0.01f)
        assertEquals(24f, icon.viewportHeight, 0.01f)
        assertEquals(24.dp, icon.defaultWidth)
        assertEquals(24.dp, icon.defaultHeight)
        assertEquals("复合矢量图标应包含铅笔主体、笔帽与正后方双段同心圆弧箭头", 4, icon.root.size)

        fun pathBounds(node: androidx.compose.ui.graphics.vector.VectorNode): FloatArray {
            val vp = node as androidx.compose.ui.graphics.vector.VectorPath
            var minX = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            fun record(x: Float, y: Float) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
            vp.pathData.forEach { cmd ->
                when (cmd) {
                    is androidx.compose.ui.graphics.vector.PathNode.MoveTo -> record(cmd.x, cmd.y)
                    is androidx.compose.ui.graphics.vector.PathNode.LineTo -> record(cmd.x, cmd.y)
                    is androidx.compose.ui.graphics.vector.PathNode.ArcTo -> record(cmd.arcStartX, cmd.arcStartY)
                    else -> Unit
                }
            }
            return floatArrayOf(minX, minY, maxX, maxY)
        }

        val penBody = pathBounds(icon.root[0])
        val penCap = pathBounds(icon.root[1])
        val penCenterX = (minOf(penBody[0], penCap[0]) + maxOf(penBody[2], penCap[2])) / 2f
        val penCenterY = (minOf(penBody[1], penCap[1]) + maxOf(penBody[3], penCap[3])) / 2f
        assertEquals("前景铅笔水平中心应居中于画布 12.0", 12.0f, penCenterX, 0.25f)
        assertEquals("前景铅笔垂直中心应居中于画布 12.0", 12.0f, penCenterY, 0.25f)

        val ringUpper = pathBounds(icon.root[2])
        val ringLower = pathBounds(icon.root[3])
        val ringCenterX = (minOf(ringUpper[0], ringLower[0]) + maxOf(ringUpper[2], ringLower[2])) / 2f
        val ringCenterY = (minOf(ringUpper[1], ringLower[1]) + maxOf(ringUpper[3], ringLower[3])) / 2f
        assertEquals("后方圆环水平中心应与铅笔同心居中（而非偏右上）", 12.0f, ringCenterX, 0.25f)
        assertEquals("后方圆环垂直中心应与铅笔同心居中（而非偏右上）", 12.0f, ringCenterY, 0.25f)
    }

    @Test fun footerTooltipOffsetCentersAboveAnchorAndClampsEdges() {
        val window = androidx.compose.ui.unit.IntSize(400, 800)
        val popup = androidx.compose.ui.unit.IntSize(96, 30)

        // 常规中间按键：水平居中并优先位于按键上方
        val center = com.aiassistant.ui.screens.chat.computeFooterTooltipOffset(
            anchorBounds = androidx.compose.ui.unit.IntRect(182, 300, 218, 336),
            windowSize = window,
            popupContentSize = popup,
            spacingPx = 6,
            marginPx = 8
        )
        assertEquals(152, center.x)
        assertEquals(264, center.y)

        // 右缘按键（更多操作）：水平防裁剪夹紧在右边界内
        val rightEdge = com.aiassistant.ui.screens.chat.computeFooterTooltipOffset(
            anchorBounds = androidx.compose.ui.unit.IntRect(360, 300, 396, 336),
            windowSize = window,
            popupContentSize = popup,
            spacingPx = 6,
            marginPx = 8
        )
        assertEquals(296, rightEdge.x)
        assertEquals(264, rightEdge.y)

        // 贴近顶部边缘：自动翻折到按键下方
        val nearTop = com.aiassistant.ui.screens.chat.computeFooterTooltipOffset(
            anchorBounds = androidx.compose.ui.unit.IntRect(10, 12, 46, 48),
            windowSize = window,
            popupContentSize = popup,
            spacingPx = 6,
            marginPx = 8
        )
        assertEquals(8, nearTop.x)
        assertEquals(54, nearTop.y)
    }

    @Test fun redesignedPendingTimelineReviewPreservesOuterBoundsAndStructuredContent() {
        val proposal = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = "第3天·暮色",
            newEvent = com.aiassistant.utils.TimelineEventItem(
                timeTag = "第3天·暮色",
                content = "主角在钟楼顶层发现旧怀表",
                category = com.aiassistant.utils.TimelineCategory.PLOT_EVENT
            ),
            action = "UPDATE",
            previousEventContent = "主角准备前往钟楼调查",
            summaryNotice = "合成摘要",
            atemporalSettings = listOf(
                com.aiassistant.utils.AtemporalSettingItem(
                    id = "s1",
                    category = "物品",
                    content = "怀表背面刻有北境徽记",
                    action = "ADD",
                    evidence = "对话原文提到北境徽记",
                    isSelected = true
                ),
                com.aiassistant.utils.AtemporalSettingItem(
                    id = "s2",
                    category = "规则",
                    content = "钟楼在午夜后封锁",
                    action = "REVISE",
                    previousContent = "钟楼全天开放",
                    changeReason = "最新剧情修订",
                    isSelected = false
                )
            ),
            proposalId = "synthetic-structured-review"
        )
        val bounds = measureReviewInput(statusHeight = 28) {
            com.aiassistant.ui.screens.chat.ChatPendingReviewPanels(
                memory = null,
                timeline = proposal,
                onDismissMemory = {},
                onAcceptMemory = { _, _ -> },
                onDismissTimeline = {},
                onApplyTimeline = {}
            )
        }
        assertTrue("结构化排版应保持原有高度上限约束", bounds.getValue("review").height <= 440f)
        assertTrue("内容应具备清晰可见高度", bounds.getValue("pending").height > 140f)
        assertReviewAdjacentToInput(bounds)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun frequentSelectionUpdatesKeepScrollingAndIdleReleasesTheMutationLock() = runTest {
        val selections = MutableStateFlow(TextRange.Zero)
        var position = 0f
        val scrollState = ScrollableState { delta -> position += delta; delta }
        val follower = backgroundScope.launch {
            com.aiassistant.ui.components.followEditorSelectionScroll(
                selections, scrollState, 1f, distanceAt = { 1_000f },
                frameNanos = { delay(16); testScheduler.currentTime * 1_000_000L }
            )
        }
        runCurrent()
        try {
            repeat(20) { index ->
                selections.value = TextRange(0, index + 2)
                runCurrent()
                advanceTimeBy(4)
                runCurrent()
                if (index == 9) assertTrue("选区更新快于帧率时也必须滚动", position > 0f)
            }
            assertTrue(follower.isActive)
            assertTrue(position > 0f)
            assertTrue(position <= 144f * testScheduler.currentTime / 1_000f + .001f)
            advanceTimeBy(180)
            runCurrent()
            assertTrue("空闲选区必须释放滚动锁", !scrollState.isScrollInProgress)
            val settled = position
            advanceTimeBy(80)
            runCurrent()
            assertEquals("空闲后不继续追赶远处选区", settled, position, .001f)
            scrollState.scroll(MutatePriority.Default) { scrollBy(7f) }
            assertEquals(settled + 7f, position, .001f)
        } finally { follower.cancelAndJoin() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun selectionFollowRestartsAfterUserInputWithoutCollapsingTheSelection() = runTest {
        val selections = MutableStateFlow(TextRange.Zero)
        var position = 0f
        val scrollState = ScrollableState { delta -> position += delta; delta }
        val follower = backgroundScope.launch {
            com.aiassistant.ui.components.followEditorSelectionScroll(
                selections, scrollState, 1f, distanceAt = { 1_000f },
                frameNanos = { delay(16); testScheduler.currentTime * 1_000_000L }
            )
        }
        runCurrent()
        try {
            selections.value = TextRange(0, 8)
            runCurrent()
            advanceTimeBy(64)
            runCurrent()
            assertTrue(position > 0f)
            assertTrue(scrollState.isScrollInProgress)
            scrollState.scroll(MutatePriority.UserInput) { scrollBy(-5f) }
            runCurrent()
            assertTrue("手动滚动不能取消选区观察器", follower.isActive)
            assertTrue(!scrollState.isScrollInProgress)
            val manuallyScrolled = position
            advanceTimeBy(32)
            runCurrent()
            assertEquals(manuallyScrolled, position, .001f)
            selections.value = TextRange(0, 9)
            runCurrent()
            advanceTimeBy(48)
            runCurrent()
            assertTrue("非折叠选区继续变化时须恢复限速", position > manuallyScrolled)
            assertTrue(follower.isActive)
            advanceTimeBy(180)
            runCurrent()
            assertTrue(!scrollState.isScrollInProgress)
        } finally { follower.cancelAndJoin() }
    }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @Test fun delayedEditorAcknowledgementsCannotRewindAnImeEditOrHandleDrag() {
        val initial = androidx.compose.ui.text.input.TextFieldValue("合成编辑内容", androidx.compose.ui.text.TextRange(2))
        val editor = com.aiassistant.ui.components.NativeEditorState(initial)
        editor.field.edit { replace(2, 2, "新增"); selection = androidx.compose.ui.text.TextRange(3) }
        val published = requireNotNull(editor.valueToPublish())
        editor.field.edit { replace(3, 3, "后续"); selection = androidx.compose.ui.text.TextRange(2, 6) }
        val latest = editor.currentValue()
        editor.reconcileExternal(published)
        assertEquals("延迟的文本/选区回声不能覆盖新编辑", latest, editor.currentValue())
        assertEquals("未发布的新编辑不能被确认旧值时吞掉", latest, editor.valueToPublish())
        editor.field.edit { selection = androidx.compose.ui.text.TextRange(1, 7) }
        val dragged = editor.currentValue()
        editor.reconcileExternal(latest)
        assertEquals(dragged, editor.currentValue())
        assertEquals(dragged, editor.valueToPublish())
        editor.reconcileExternal(androidx.compose.ui.text.input.TextFieldValue("外部替换", androidx.compose.ui.text.TextRange(4)))
        assertEquals("外部替换", editor.currentValue().text)
        assertEquals(androidx.compose.ui.text.TextRange(4), editor.currentValue().selection)
    }

    @Test fun stringParentEchoOnlyAcknowledgesTextAndDoesNotReplaceNewerLocalSelection() {
        val acknowledgements = com.aiassistant.ui.components.EditorTextAcknowledgements("初始")
        acknowledgements.published("合成第一段")
        acknowledgements.published("合成第一段与后续")
        assertTrue(!acknowledgements.isReplacement("初始"))
        assertTrue(!acknowledgements.isReplacement("合成第一段"))
        assertTrue(!acknowledgements.isReplacement("合成第一段与后续"))
        assertTrue(acknowledgements.isReplacement(""))
        assertTrue(!acknowledgements.isReplacement(""))
        assertTrue(acknowledgements.isReplacement("外部插入"))
    }

    @Test fun selectionScrollSpeedIsBoundedByTimeDensityAndDistance() {
        fun step(distance: Float, density: Float = 1f, seconds: Float = 1f / 60f) =
            com.aiassistant.ui.components.editorSelectionScrollStep(distance, density, seconds)
        assertEquals("远距离选区应提速到 144dp/s，避免旧版 88dp/s 过慢", 144f / 60f, step(1000f), .001f)
        assertTrue("近边缘仍应保留精细跟随", step(24f) < 72f / 60f)
        assertEquals(step(1000f) * 3, step(3000f, 3f), .001f)
        assertEquals(-step(1000f), step(-1000f), .001f)
        assertEquals(.1f, step(.1f), .001f)
        assertEquals(0f, step(0f), 0f)
        assertEquals(0f, step(Float.NaN), 0f)
        assertTrue("卡帧后不应追赶跳滚", step(1000f, seconds = 1f) <= 7.2001f)
        assertEquals(step(1000f, seconds = 1f / 30f), 2 * step(1000f), .001f)
    }

    @Test fun dialogBoundsRespectTheCurrentViewportIncludingKeyboardSizedWindows() {
        fun bounds(width: Int, height: Int, expanded: Boolean = false) =
            com.aiassistant.ui.components.echoDialogBounds(
                androidx.compose.ui.unit.Dp(width.toFloat()),
                androidx.compose.ui.unit.Dp(height.toFloat()),
                if (expanded) com.aiassistant.ui.components.EchoDialogSize.Expanded
                else com.aiassistant.ui.components.EchoDialogSize.Standard
            )
        val phone = bounds(328, 640)
        assertEquals(328f, phone.width.value, 0f)
        assertTrue(phone.maximumHeight.value in 0f..640f)
        assertEquals(480f, bounds(1000, 900).width.value, 0f)
        assertEquals(640f, bounds(1000, 900, expanded = true).width.value, 0f)
        assertEquals(phone.width, bounds(328, 640, expanded = true).width)
        val keyboardWindow = bounds(328, 68)
        assertTrue("No forced 240dp minimum may overflow the remaining IME viewport",
            keyboardWindow.maximumHeight.value in 0f..68f)
        assertEquals(0f, bounds(0, 0).maximumHeight.value, 0f)
        assertEquals(0f, bounds(-1, -1).width.value, 0f)
    }

    @Test fun currentModelRemainsInTheMenuWithoutMergingEqualNamesAcrossProviders() {
        fun option(config: Long, model: String) = com.aiassistant.domain.model.ChatModelOption(
            apiConfigId = config, configName = "Synthetic config", provider = "Synthetic provider",
            apiType = "openai", modelName = model
        )
        val current = option(1, "synthetic-model")
        val otherProvider = option(2, "synthetic-model")
        val thirdProvider = option(4, "other-model")
        val choices = com.aiassistant.ui.screens.chat.chatSettingsModelOptions(
            current, listOf(otherProvider, current, thirdProvider, option(3, ""))
        )
        // 对话设置模型列表须严格遵循 API 配置管理顺序，不得把当前模型提前插队到首位
        assertEquals(listOf(otherProvider, current, thirdProvider), choices)
        assertEquals(listOf(current),
            com.aiassistant.ui.screens.chat.chatSettingsModelOptions(current, emptyList()))
        assertEquals(listOf(otherProvider, current),
            com.aiassistant.ui.screens.chat.chatSettingsModelOptions(current, listOf(otherProvider)))
        assertTrue(com.aiassistant.ui.screens.chat.chatSettingsModelOptions(null, emptyList()).isEmpty())
    }

    @Test fun allPresetThemeTextPairsMeetReadableContrastInBothModes() {
        fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float =
            (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)
        for (preset in com.aiassistant.utils.EchoAppearancePreset.values) {
            for (dark in listOf(false, true)) {
                val colors = com.aiassistant.ui.theme.echoColorScheme(preset, dark)
                val pairs = listOf(
                    "page" to (colors.onBackground to colors.background),
                    "body" to (colors.onSurface to colors.surface),
                    "secondary text" to (colors.onSurfaceVariant to colors.surfaceVariant),
                    "primary action" to (colors.onPrimary to colors.primary),
                    "secondary action" to (colors.onSecondary to colors.secondary),
                    "tertiary action" to (colors.onTertiary to colors.tertiary),
                    "error action" to (colors.onError to colors.error),
                    "selected option" to (colors.onPrimaryContainer to colors.primaryContainer),
                    "secondary container" to (colors.onSecondaryContainer to colors.secondaryContainer),
                    "tertiary container" to (colors.onTertiaryContainer to colors.tertiaryContainer),
                    "error container" to (colors.onErrorContainer to colors.errorContainer),
                    "menu" to (colors.onSurface to colors.surfaceContainer),
                    "inverse" to (colors.inverseOnSurface to colors.inverseSurface)
                )
                pairs.forEach { (role, pair) ->
                    val ratio = contrast(pair.first, pair.second)
                    assertTrue("$preset dark=$dark $role contrast=$ratio", ratio >= 4.5f)
                }
            }
        }
    }

    @Test fun solidBackgroundSwatchesKeepTheirChosenColorInDarkMode() {
        fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float =
            (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)
        val presets = com.aiassistant.utils.BackgroundImageManager.PRESET_SOLID_COLORS
        assertEquals(14, presets.map { it.id }.distinct().size)
        presets.forEach { assertEquals(it.lightColorInt, it.darkColorInt) }
        val darkSwatches = presets.filter { androidx.compose.ui.graphics.Color(it.lightColorInt).luminance() < 0.1f }
        assertEquals(7, darkSwatches.size)
        assertEquals(7, darkSwatches.map { it.lightColorInt }.distinct().size)
        assertEquals(0xFFFFFFFF.toInt(), presets.single { it.id == "pure_white" }.lightColorInt)
        assertEquals(0xFF000000.toInt(), presets.single { it.id == "pure_black" }.darkColorInt)
        assertTrue(darkSwatches.filter { it.id != "pure_black" }.all { (it.lightColorInt and 0xFFFFFF) != 0 })

        val lightColored = presets.filter { it.id != "pure_white" && androidx.compose.ui.graphics.Color(it.lightColorInt).luminance() >= 0.5f }
        assertEquals(6, lightColored.size)
        lightColored.forEach { preset ->
            val r = (preset.lightColorInt shr 16) and 0xFF
            val g = (preset.lightColorInt shr 8) and 0xFF
            val b = preset.lightColorInt and 0xFF
            val spread = maxOf(r, g, b) - minOf(r, g, b)
            assertTrue("${preset.id} 浅色应具备明显色差（>= 28），避免近似纯白，实际=$spread", spread >= 28)
            val ratio = contrast(androidx.compose.ui.graphics.Color(0xFF1A1A1A), androidx.compose.ui.graphics.Color(preset.lightColorInt))
            assertTrue("${preset.id} 浅色与深字对比度应 >= 10:1，实际=$ratio", ratio >= 10f)
        }

        val darkColored = darkSwatches.filter { it.id != "pure_black" }
        assertEquals(6, darkColored.size)
        darkColored.forEach { preset ->
            val color = androidx.compose.ui.graphics.Color(preset.darkColorInt)
            val lum = color.luminance()
            assertTrue("${preset.id} 深色相对亮度应在 0.05..0.10 避免发黑如纯黑，实际=$lum", lum in 0.05f..0.10f)
            val ratio = contrast(androidx.compose.ui.graphics.Color.White, color)
            assertTrue("${preset.id} 深色与白字对比度应 >= 7:1，实际=$ratio", ratio >= 7f)
        }
    }


    @Test fun recentHomeStoryUsesLatestVisibleStoryRatherThanPinnedOrOrdinaryConversation() {
        fun conversation(id: Long, updated: Long, pinned: Boolean = false, tags: String? = null) =
            com.aiassistant.domain.model.Conversation(id = id, title = "Synthetic $id", apiConfigId = 1,
                modelName = "synthetic-model", updatedAt = updated, isPinned = pinned, tags = tags)
        val pinnedStory = conversation(1, 10, pinned = true)
        val newestStory = conversation(2, 20)
        val ordinary = conversation(3, 100)
        val hiddenStory = conversation(4, 200, tags = "hidden")
        val privateStory = conversation(5, 300, tags = "private")
        val sessions = listOf(1L, 2L, 4L, 5L, 99L).map {
            com.aiassistant.domain.model.RoleplaySession(id = it, conversationId = it)
        }
        val result = com.aiassistant.ui.screens.home.recentHomeStory(
            listOf(pinnedStory, hiddenStory, ordinary, newestStory, privateStory), sessions)
        assertEquals(newestStory, result?.conversation)
        assertEquals(2L, result?.session?.conversationId)
        assertEquals(null, com.aiassistant.ui.screens.home.recentHomeStory(
            listOf(ordinary, hiddenStory, privateStory), sessions))
        assertEquals(null, com.aiassistant.ui.screens.home.recentHomeStory(emptyList(), sessions))
        assertEquals(null, com.aiassistant.ui.screens.home.recentHomeStory(listOf(newestStory), emptyList()))
    }

    @Test fun homeAnchorIndicesIncludePresentationAndPinnedSectionWithoutShiftingCollapsedEntries() {
        fun conversation(id: Long, pinned: Boolean) = com.aiassistant.domain.model.Conversation(
            id = id, title = "Synthetic $id", apiConfigId = 1, modelName = "synthetic-model", isPinned = pinned)
        val pinned = listOf(conversation(1, true), conversation(2, true))
        val ordinary = listOf(conversation(3, false), conversation(4, false))
        // Presentation at 0, pinned header at 1, pinned rows 2/3, other header 4, normal rows 5/6.
        val expanded = com.aiassistant.ui.screens.home.buildHomeAnchorItems(pinned + ordinary, true, 1)
        assertEquals(listOf("Synthetic 1", "Synthetic 2", "Synthetic 3", "Synthetic 4"), expanded.map { it.title })
        assertEquals(listOf(2, 3, 5, 6), expanded.map { it.itemIndex })
        val collapsed = com.aiassistant.ui.screens.home.buildHomeAnchorItems(pinned + ordinary, false, 1)
        assertEquals(listOf("Synthetic 3", "Synthetic 4"), collapsed.map { it.title })
        assertEquals(listOf(3, 4), collapsed.map { it.itemIndex })
        // Search and folder filters remove the presentation, with no phantom offset.
        assertEquals(listOf(1, 2, 4, 5),
            com.aiassistant.ui.screens.home.buildHomeAnchorItems(pinned + ordinary, true, 0).map { it.itemIndex })
        assertEquals(listOf(0, 1),
            com.aiassistant.ui.screens.home.buildHomeAnchorItems(ordinary, true, 0).map { it.itemIndex })
        assertEquals(listOf(1, 2),
            com.aiassistant.ui.screens.home.buildHomeAnchorItems(ordinary, true, 1).map { it.itemIndex })
        assertTrue(com.aiassistant.ui.screens.home.buildHomeAnchorItems(pinned, false, 1).isEmpty())
        assertTrue(com.aiassistant.ui.screens.home.buildHomeAnchorItems(emptyList(), true, 1).isEmpty())
    }

    @Test fun editorParentEchoPreservesSelectionAndComposition() {
        val value = androidx.compose.ui.text.input.TextFieldValue("合成输入文本",
            selection = androidx.compose.ui.text.TextRange(2), composition = androidx.compose.ui.text.TextRange(1, 3))
        assertEquals(value, com.aiassistant.ui.components.reconcileEditorText(value, value.text))
        val replacement = com.aiassistant.ui.components.reconcileEditorText(value, "外部引用")
        assertEquals(androidx.compose.ui.text.TextRange(4), replacement.selection)
        assertEquals(null, replacement.composition)
        assertEquals(androidx.compose.ui.text.TextRange.Zero,
            com.aiassistant.ui.components.reconcileEditorText(value, "").selection)
    }

    @Test fun editorLayoutAndFocusChangesDoNotFollowOldCursor() {
        val old = androidx.compose.ui.text.input.TextFieldValue("合成长文本")
        val clicked = old.copy(selection = androidx.compose.ui.text.TextRange(3))
        assertTrue(!com.aiassistant.ui.components.shouldFollowEditorCursor(true, old, old, old.text))
        assertTrue(!com.aiassistant.ui.components.shouldFollowEditorCursor(false, old, clicked, clicked.text))
        assertTrue(!com.aiassistant.ui.components.shouldFollowEditorCursor(true, old, clicked, "过期布局"))
        assertTrue(com.aiassistant.ui.components.shouldFollowEditorCursor(true, old, clicked, clicked.text))
        val typed = clicked.copy(text = "合成新增长文本")
        assertTrue(com.aiassistant.ui.components.shouldFollowEditorCursor(true, clicked, typed, typed.text))
    }

    @Test fun selectionToolbarPositionUsesWindowCoordinatesAndStaysInsideBounds() {
        val position = com.aiassistant.ui.components.selectionToolbarPosition(
            selection = androidx.compose.ui.geometry.Rect(100f, 160f, 180f, 190f),
            rootInWindow = androidx.compose.ui.unit.IntOffset(20, 40),
            window = androidx.compose.ui.unit.IntSize(400, 800),
            popup = androidx.compose.ui.unit.IntSize(220, 48),
            marginPx = 16,
            gapPx = 10
        )
        assertEquals(50, position.x)
        assertEquals(142, position.y)

        val bottom = com.aiassistant.ui.components.selectionToolbarPosition(
            selection = androidx.compose.ui.geometry.Rect(150f, 760f, 200f, 790f),
            rootInWindow = androidx.compose.ui.unit.IntOffset.Zero,
            window = androidx.compose.ui.unit.IntSize(400, 800),
            popup = androidx.compose.ui.unit.IntSize(220, 48),
            marginPx = 16,
            gapPx = 10
        )
        assertTrue(bottom.x in 16..164)
        assertTrue(bottom.y in 16..736)
    }

    private val testClock = object : androidx.compose.runtime.MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            return onFrame(System.nanoTime())
        }
    }
    private val testScope = CoroutineScope(Dispatchers.Unconfined + testClock)

    @Test
    fun cleanModelNames_preservesCustomOrder() {
        // 模拟拖拽后 availableModels 的顺序（后添加的排到前面）
        val reordered = listOf("gpt-6-astra", "claude-sonnet-4-6", "deepseek-flash", "qwen-max")
        val cleaned = cleanModelNames(reordered)
        assertEquals(reordered, cleaned)
    }

    @Test
    fun cleanModelNames_dedupesWithoutReorder() {
        val withDup = listOf("model-b", "model-a", "model-b", "model-c", "model-a")
        val cleaned = cleanModelNames(withDup)
        assertEquals(listOf("model-b", "model-a", "model-c"), cleaned)
    }

    @Test
    fun parseModelList_preservesJsonArrayOrder() {
        val raw = """["zeta-model","alpha-model","mid-model"]"""
        assertEquals(listOf("zeta-model", "alpha-model", "mid-model"), parseModelList(raw))
    }

    @Test fun modelDiscoveryOnlyMarksMissingModelsAfterSuccessfulFetchAndKeepsThemFirst() {
        val configured = listOf("synthetic-kept", "synthetic-missing", "synthetic-other-missing")
        assertTrue(apiModelDiscoveryEntries(configured, null).isEmpty())
        val rows = apiModelDiscoveryEntries(configured, listOf("synthetic-new", "synthetic-kept", "synthetic-new"))
        assertEquals(listOf("synthetic-missing", "synthetic-other-missing", "synthetic-new", "synthetic-kept"), rows.map { it.model })
        assertEquals(listOf(true, true, false, false), rows.map { it.isUnavailable })
        assertEquals(listOf(true, true, false, true), rows.map { it.isAdded })
        assertTrue(apiModelDiscoveryEntries(configured, null).none { it.isUnavailable })
    }

    @Test fun modelDiscoveryRemovalAndReaddingUpdateBothMissingAndReturnedRows() {
        val fetched = listOf("synthetic-current", "synthetic-new")
        val configured = listOf("synthetic-missing", "synthetic-current")
        val afterRemoval = apiModelDiscoveryEntries(configured - "synthetic-missing" - "synthetic-current", fetched)
        assertEquals(fetched, afterRemoval.map { it.model })
        assertTrue(afterRemoval.none { it.isAdded || it.isUnavailable })
        val afterAdding = apiModelDiscoveryEntries(listOf("synthetic-current"), fetched)
        assertTrue(afterAdding.single { it.model == "synthetic-current" }.isAdded)
        assertTrue(!afterAdding.single { it.model == "synthetic-new" }.isAdded)
    }

    @Test fun modelDiscoverySearchIncludesMissingModelsAndDoesNotTruncateLargeLists() {
        val fetched = (0..124).map { "synthetic-model-$it" }
        val configured = listOf("synthetic-missing-model", "synthetic-model-124")
        val all = apiModelDiscoveryEntries(configured, fetched)
        assertEquals(126, all.size)
        assertEquals("synthetic-missing-model", all.first().model)
        assertTrue(all.last().isAdded)
        assertEquals(listOf("synthetic-missing-model"), apiModelDiscoveryEntries(configured, fetched, " MISSING ").map { it.model })
        assertTrue(apiModelDiscoveryEntries(configured, fetched, "no-match").isEmpty())
    }

    @Test
    fun smoothReorder_liftAndKeyHeight() {
        val state = SmoothReorderState(testScope)
        state.setItemHeight("k0", 90f)
        assertEquals(90f, state.getItemHeight("k0"), 0.001f)
        assertEquals(SmoothReorderState.DEFAULT_ITEM_HEIGHT, state.getItemHeight("missing"), 0.001f)

        assertEquals(0f, state.getItemLift(), 0.001f)
        state.onDragStart(listOf("k0"), "k0")
        // Unconfined 调度下 lift 动画立即完成
        assertEquals(1f, state.getItemLift(), 0.001f)

        state.onDragFinish(listOf("k0")) { _, _ -> }
        assertEquals(0f, state.getItemLift(), 0.001f)
    }

    @Test
    fun smoothReorder_swapAnimatesWithoutThrowing() {
        val state = SmoothReorderState(testScope)
        state.setItemHeight("a", 80f)
        state.setItemHeight("b", 80f)
        state.onAnimateSwap(fromKey = "a", toKey = "b", fromIndex = 0, toIndex = 1)
        assertTrue(true)
    }

    @Test
    fun contextFallbackChoice_values() {
        val choices = com.aiassistant.domain.model.ContextFallbackChoice.entries
        assertEquals(3, choices.size)
        assertTrue(choices.contains(com.aiassistant.domain.model.ContextFallbackChoice.FALLBACK))
        assertTrue(choices.contains(com.aiassistant.domain.model.ContextFallbackChoice.IGNORE))
        assertTrue(choices.contains(com.aiassistant.domain.model.ContextFallbackChoice.PERMANENTLY_IGNORE))
    }

    @Test
    fun providerOrdering_sortsAccordingToSavedOrder() {
        val savedOrder = listOf(103L, 101L, 102L)
        val orderMap = savedOrder.withIndex().associate { it.value to it.index }

        data class MockProvider(val id: Long, val name: String, val isDefault: Boolean)
        val list = listOf(
            MockProvider(101L, "Provider A", false),
            MockProvider(102L, "Provider B", true),
            MockProvider(103L, "Provider C", false),
            MockProvider(104L, "Provider D", false)
        )

        val sorted = list.sortedWith(
            compareBy<MockProvider> { orderMap[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.isDefault }
                .thenBy { it.name }
        )

        assertEquals(listOf(103L, 101L, 102L, 104L), sorted.map { it.id })
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test fun pendingTimelineReviewAllowsTogglingStoryTimeAndEventAndDisablesWhenAllUnchecked() {
        val proposal = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = "第2天·清晨",
            newEvent = com.aiassistant.utils.TimelineEventItem("第2天·清晨", "林岚进入北港灯塔", "PLOT_EVENT"),
            summaryNotice = "剧情推进至第2天·清晨",
            atemporalSettings = listOf(
                com.aiassistant.utils.AtemporalSettingItem(category = "世界规则", content = "北港灯塔每晚十点锁门", isSelected = true)
            )
        )
        var applied: com.aiassistant.data.repository.AutoTimelineUpdateResult? = null
        renderInteractiveCompose(useDialogWindow = false, width = 400, height = 960, content = {
            com.aiassistant.ui.screens.chat.ChatPendingReviewPanels(
                memory = null,
                timeline = proposal,
                onDismissMemory = {},
                onAcceptMemory = { _, _ -> },
                onDismissTimeline = {},
                onApplyTimeline = { applied = it }
            )
        }) { h ->
            val initialText = h.allText()
            assertTrue(initialText.contains("推进时空"))
            assertTrue(initialText.contains("林岚进入北港灯塔"))
            assertTrue(initialText.contains("北港灯塔每晚十点锁门"))

            // 取消勾选“推进时空”和时间线事件，只保留设定
            h.invokeSemanticsClickByText("推进时空")
            h.invokeSemanticsClickByText("林岚进入北港灯塔")
            h.invokeSemanticsClickByText("确认应用")
            org.junit.Assert.assertNotNull(applied)
            assertFalse(applied!!.applyStoryTime)
            assertFalse(applied!!.applyNewEvent)
            assertTrue(applied!!.atemporalSettings.single().isSelected)

            // 取消最后一项设定后，“确认应用”应禁用
            h.invokeSemanticsClickByText("北港灯塔每晚十点锁门")
            assertTrue("确认应用未禁用:\n${h.debugDump()}", h.isButtonDisabled("确认应用"))

            // 切到编辑态后同样受勾选控制，重新勾选时空后“应用”可用并透传状态
            applied = null
            val editSem = h.invokeSemanticsClickByText("编辑")
            assertTrue("点击编辑(sem=$editSem)后未进入编辑态:\n${h.debugDump()}", h.allText().contains("取消编辑"))
            assertTrue("编辑态应用未禁用:\n${h.debugDump()}", h.isButtonDisabled("应用"))
            h.invokeSemanticsClickByText("应用推进时空")
            assertFalse("编辑态勾选时空后应用仍禁用 toggles=${h.toggleStates()}:\n${h.debugDump()}", h.isButtonDisabled("应用"))
            h.invokeSemanticsClickByText("应用")
            org.junit.Assert.assertNotNull(applied)
            assertTrue(applied!!.applyStoryTime)
            assertFalse(applied!!.applyNewEvent)
            assertFalse(applied!!.atemporalSettings.single().isSelected)
        }
    }

    @Test fun timelineBasisChangedConfirmDialogWarnsAndSupportsConfirmOrDismissForModifiedAndDeletedNodes() {
        val baseProposal = com.aiassistant.data.repository.AutoTimelineUpdateResult(
            updatedStoryTime = "第2天·傍晚",
            newEvent = com.aiassistant.utils.TimelineEventItem("第2天·下午", "林岚在灯塔内破译密信", "PLOT_EVENT"),
            summaryNotice = "更新密信记录"
        )
        var confirms = 0
        var dismisses = 0
        renderInteractiveCompose(useDialogWindow = true, content = {
            com.aiassistant.ui.screens.chat.TimelineBasisChangedConfirmDialog(
                conflict = com.aiassistant.ui.screens.chat.PendingTimelineBasisConflict(
                    proposal = baseProposal,
                    currentEventContent = "库内已被改写的旧节点内容",
                    currentTimeTag = "第2天·正午",
                    currentCategory = "PLOT_EVENT",
                    wasDeletedOrRetimed = false
                ),
                onConfirm = { confirms++ },
                onDismiss = { dismisses++ }
            )
        }) { h ->
            val allText = h.allText()
            assertTrue(allText.contains("原时间线依据已改变"))
            assertTrue(allText.contains("当前库内节点"))
            assertTrue(allText.contains("库内已被改写的旧节点内容"))
            assertTrue(allText.contains("将要覆盖应用的内容"))
            assertTrue(allText.contains("林岚在灯塔内破译密信"))
            h.clickText("仍要应用")
            assertEquals(1, confirms)
            assertEquals(0, dismisses)
        }

        renderInteractiveCompose(useDialogWindow = true, content = {
            com.aiassistant.ui.screens.chat.TimelineBasisChangedConfirmDialog(
                conflict = com.aiassistant.ui.screens.chat.PendingTimelineBasisConflict(
                    proposal = baseProposal,
                    currentEventContent = null,
                    currentTimeTag = null,
                    currentCategory = null,
                    wasDeletedOrRetimed = true
                ),
                onConfirm = { confirms++ },
                onDismiss = { dismisses++ }
            )
        }) { h ->
            val allText = h.allText()
            assertTrue(allText.contains("已被删除或重建"))
            assertTrue(allText.contains("将要新增的内容"))
            assertFalse(allText.contains("当前库内节点"))
            h.clickText("取消")
            assertEquals(1, dismisses)
        }
    }

    @org.robolectric.annotation.Config(qualifiers = "w480dp-h1200dp", shadows = [MaterialStringFallbackResources::class])
    @Test fun timelineReconcileDialogSupportsIndependentStoryTimeAndTimelineSelection() {
        val result = com.aiassistant.utils.TimelineReconcileResult(
            currentStoryTime = "第3天·夜",
            events = mutableListOf(
                com.aiassistant.utils.TimelineEventItem("第1天·清晨", "事件甲：进入北港", "PLOT_EVENT"),
                com.aiassistant.utils.TimelineEventItem("第2天·傍晚", "事件乙：解开灯塔机关", "PLOT_EVENT")
            ),
            atemporalSettings = mutableListOf(
                com.aiassistant.utils.AtemporalSettingItem(category = "世界规则", content = "灯塔密码每日更换", isSelected = true)
            )
        )
        var captured: Triple<Boolean, Boolean, Pair<Int, Int>>? = null
        renderInteractiveCompose(useDialogWindow = true, width = 480, height = 1200, content = {
            com.aiassistant.ui.screens.chat.TimelineReconcileDialog(
                hazeState = androidx.compose.runtime.remember { dev.chrisbanes.haze.HazeState() },
                initialResult = result,
                onDismiss = {},
                onApply = { _, _, _ -> org.junit.Assert.fail("提供 onApplySelection 时应优先回调带勾选项的分发接口") },
                onApplySelection = { _, evs, sets, applyTime, applyEvs ->
                    captured = Triple(applyTime, applyEvs, evs.size to sets.size)
                }
            )
        }) { h ->
            // 初始：1个故事时间勾选框 + 1个设定勾选框 + 2个时间线事件勾选框 = 全选
            assertEquals(listOf(
                androidx.compose.ui.state.ToggleableState.On,
                androidx.compose.ui.state.ToggleableState.On,
                androidx.compose.ui.state.ToggleableState.On,
                androidx.compose.ui.state.ToggleableState.On
            ), h.toggleStates())
            assertTrue(h.allText().contains("保存时间线与独立设定"))

            // 取消勾选“当前故事停留在”，并通过时间线区域的“全不选”取消全部时间线事件
            h.invokeToggleSemanticsAt(0)
            assertTrue("点击toggle[0]后缺少保持原时间 toggles=${h.toggleStates()}:\n${h.debugDump()}", h.allText().contains("保持原时间"))
            h.invokeLastSemanticsClickByText("全不选")
            assertEquals(listOf(
                androidx.compose.ui.state.ToggleableState.Off,
                androidx.compose.ui.state.ToggleableState.On,
                androidx.compose.ui.state.ToggleableState.Off,
                androidx.compose.ui.state.ToggleableState.Off
            ), h.toggleStates())
            assertTrue("缺少仅保存独立设定:\n${h.debugDump()}", h.allText().contains("仅保存独立设定"))

            h.invokeSemanticsClickByText("仅保存独立设定")
            assertEquals(Triple(false, false, 0 to 1), captured)

            // 点击“全选”恢复时间线事件后按钮恢复联合提示
            h.invokeSemanticsClickByText("全选")
            assertTrue(h.allText().contains("保存时间线与独立设定"))

            // 再把设定和时间线都取消勾选 -> 提示“请至少选择一项”并禁用
            h.invokeSemanticsClickByText("全不选")
            h.invokeLastSemanticsClickByText("全不选")
            assertTrue(h.allText().contains("请至少选择一项"))
            assertTrue(h.isButtonDisabled("请至少选择一项"))
        }
    }

    private class InteractiveComposeHarness(
        private val activity: ComponentActivity,
        private val useDialogWindow: Boolean,
        private val advanceAndIdle: (Long) -> Unit
    ) {

        private fun rootViews(): List<Pair<androidx.compose.ui.node.RootForTest, androidx.compose.ui.semantics.SemanticsNode>> {
            val topViews = mutableListOf<android.view.View>()
            val primaryView = if (useDialogWindow) {
                org.robolectric.shadows.ShadowDialog.getLatestDialog()?.window?.decorView
            } else {
                activity.window.decorView
            }
            if (primaryView != null) topViews += primaryView
            runCatching {
                val wmShadow = org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowWindowManagerImpl>(activity.windowManager)
                wmShadow.views.forEach { v ->
                    if (v !in topViews) topViews += v
                }
            }
            val composeRoots = mutableListOf<androidx.compose.ui.node.RootForTest>()
            fun walk(view: android.view.View) {
                if (view is androidx.compose.ui.node.RootForTest && view !in composeRoots) composeRoots += view
                if (view is android.view.ViewGroup) {
                    for (i in 0 until view.childCount) walk(view.getChildAt(i))
                }
            }
            topViews.forEach(::walk)
            return composeRoots.mapNotNull { root ->
                runCatching { root to root.semanticsOwner.rootSemanticsNode }.getOrNull()
            }
        }

        fun allContentDescriptions(): List<String> {
            val prop = androidx.compose.ui.semantics.SemanticsProperties.ContentDescription
            return allNodes().flatMap { node ->
                if (prop in node.config) node.config[prop] else emptyList()
            }
        }

        fun findBoundsByTextContains(needle: String): Rect? {
            return allNodes().firstOrNull { nodeOwnText(it).contains(needle) }?.boundsInRoot
        }

        private fun roots(): List<androidx.compose.ui.semantics.SemanticsNode> = rootViews().map { it.second }

        private fun allOwnedNodes(): List<Pair<androidx.compose.ui.node.RootForTest, androidx.compose.ui.semantics.SemanticsNode>> {
            val out = mutableListOf<Pair<androidx.compose.ui.node.RootForTest, androidx.compose.ui.semantics.SemanticsNode>>()
            for ((owner, root) in rootViews()) {
                fun visit(node: androidx.compose.ui.semantics.SemanticsNode) {
                    out += owner to node
                    node.children.forEach(::visit)
                }
                visit(root)
            }
            return out
        }

        private fun allNodes(): List<androidx.compose.ui.semantics.SemanticsNode> = allOwnedNodes().map { it.second }

        private fun nodeOwnText(node: androidx.compose.ui.semantics.SemanticsNode): String {
            val props = androidx.compose.ui.semantics.SemanticsProperties
            val text = if (props.Text in node.config) {
                node.config[props.Text].joinToString("") { it.text }
            } else ""
            val editable = if (props.EditableText in node.config) {
                node.config[props.EditableText].text
            } else ""
            return listOf(text, editable).filter { it.isNotEmpty() }.joinToString(" ")
        }

        private fun subtreeText(node: androidx.compose.ui.semantics.SemanticsNode): String =
            (listOf(nodeOwnText(node)) + node.children.map { subtreeText(it) })
                .filter { it.isNotEmpty() }
                .joinToString(" ")

        fun allText(): String = roots().joinToString("\n") { subtreeText(it) }

        private fun toggleOwnedNodes() =
            allOwnedNodes().filter { androidx.compose.ui.semantics.SemanticsProperties.ToggleableState in it.second.config }

        fun toggleStates(): List<androidx.compose.ui.state.ToggleableState> =
            toggleOwnedNodes().map { it.second.config[androidx.compose.ui.semantics.SemanticsProperties.ToggleableState] }

        private fun performClick(owner: androidx.compose.ui.node.RootForTest, node: androidx.compose.ui.semantics.SemanticsNode, label: String): String {
            val view = owner as? android.view.View
            val bounds = node.boundsInRoot
            if (view != null && !bounds.isEmpty && view.width > 0 && view.height > 0) {
                advanceAndIdle(500L)
                val downTime = android.os.SystemClock.uptimeMillis()
                val cx = bounds.center.x
                val cy = bounds.center.y
                val down = android.view.MotionEvent.obtain(downTime, downTime, android.view.MotionEvent.ACTION_DOWN, cx, cy, 0)
                val up = android.view.MotionEvent.obtain(downTime, downTime + 20L, android.view.MotionEvent.ACTION_UP, cx, cy, 0)
                val handledDown: Boolean
                val handledUp: Boolean
                try {
                    handledDown = view.dispatchTouchEvent(down)
                    handledUp = view.dispatchTouchEvent(up)
                    if (!handledDown && !handledUp && androidx.compose.ui.semantics.SemanticsActions.OnClick in node.config) {
                        assertTrue("$label must be clickable", node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke() == true)
                    }
                } finally {
                    down.recycle()
                    up.recycle()
                }
                advanceAndIdle(0L)
                return "touch($cx,$cy down=$handledDown up=$handledUp)"
            } else {
                val action = if (androidx.compose.ui.semantics.SemanticsActions.OnClick in node.config) {
                    node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action
                } else null
                assertTrue("$label must be clickable (empty bounds=$bounds)", action?.invoke() == true)
                advanceAndIdle(0L)
                return "sem(empty=$bounds)"
            }
        }

        fun invokeToggleSemanticsAt(index: Int): Boolean {
            val pair = toggleOwnedNodes().getOrNull(index)
                ?: error("Missing toggle node at $index; count=${toggleOwnedNodes().size}")
            val action = if (androidx.compose.ui.semantics.SemanticsActions.OnClick in pair.second.config) {
                pair.second.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action
            } else null
            val ok = action?.invoke() == true
            assertTrue("Toggle[$index] must be clickable", ok)
            advanceAndIdle(0L)
            return ok
        }

        private fun clickableMatches(text: String): List<Pair<androidx.compose.ui.node.RootForTest, androidx.compose.ui.semantics.SemanticsNode>> {
            val clickable = allOwnedNodes().filter {
                androidx.compose.ui.semantics.SemanticsActions.OnClick in it.second.config
            }
            val exact = clickable.filter { subtreeText(it.second).trim() == text }
            if (exact.isNotEmpty()) return exact
            return clickable.filter { subtreeText(it.second).contains(text) }
                .sortedBy { subtreeText(it.second).length }
        }

        fun clickText(text: String) {
            val pair = clickableMatches(text).firstOrNull()
                ?: error("Missing clickable text '$text' in:\n${allText()}")
            performClick(pair.first, pair.second, "Click '$text'")
        }

        fun invokeSemanticsClickByText(text: String): Boolean {
            val pair = clickableMatches(text).firstOrNull()
                ?: error("Missing clickable text '$text'")
            val ok = pair.second.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke() == true
            advanceAndIdle(0L)
            return ok
        }

        fun invokeLastSemanticsClickByText(text: String): Boolean {
            val pair = clickableMatches(text).lastOrNull()
                ?: error("Missing clickable text '$text'")
            val ok = pair.second.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke() == true
            advanceAndIdle(0L)
            return ok
        }

        fun isButtonDisabled(text: String): Boolean {
            val matching = clickableMatches(text).map { it.second }.ifEmpty {
                allNodes().filter { nodeOwnText(it).trim() == text || subtreeText(it).trim() == text }
            }
            val node = matching.firstOrNull()
                ?: error("Missing button '$text' in:\n${allText()}")
            return androidx.compose.ui.semantics.SemanticsProperties.Disabled in node.config ||
                generateSequence(node) { it.parent }.any {
                    androidx.compose.ui.semantics.SemanticsProperties.Disabled in it.config
                }
        }

        fun debugDump(): String = allOwnedNodes().joinToString("\n") { (owner, n) ->
            val v = owner as? android.view.View
            val keys = n.config.map { it.key.name }
            "id=${n.id} bounds=${n.boundsInRoot} view=${v?.width}x${v?.height} own='${nodeOwnText(n)}' sub='${subtreeText(n).take(40)}' keys=$keys"
        }
    }

    private fun renderInteractiveCompose(
        useDialogWindow: Boolean,
        width: Int = 400,
        height: Int = 800,
        content: @Composable () -> Unit,
        block: (InteractiveComposeHarness) -> Unit
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
        android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
        val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val frameClock = androidx.compose.runtime.BroadcastFrameClock()
        val dispatcher = object : kotlinx.coroutines.CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) {
                mainHandler.post(block)
            }
        }
        val recomposerJob = kotlinx.coroutines.Job()
        var recomposerError: Throwable? = null
        val errHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
            recomposerError = throwable
        }
        val recomposer = androidx.compose.runtime.Recomposer(dispatcher + frameClock + recomposerJob)
        val recomposerScope = kotlinx.coroutines.CoroutineScope(dispatcher + frameClock + recomposerJob + errHandler)
        recomposerScope.launch {
            recomposer.runRecomposeAndApplyChanges()
        }
        var frameTimeNanos = System.nanoTime()
        try {
            composeView.setParentCompositionContext(recomposer)
            composeView.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    androidx.compose.material3.MaterialTheme { content() }
                }
            }
            activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(width, height))
            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY)
            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY)
            fun pumpFrames(extraDelayMs: Long = 0L) {
                if (extraDelayMs > 0L) mainLooper.idleFor(java.time.Duration.ofMillis(extraDelayMs))
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                repeat(8) {
                    mainLooper.idle()
                    frameTimeNanos += 16_000_000L
                    frameClock.sendFrame(frameTimeNanos)
                    mainLooper.idle()
                    mainLooper.idleFor(java.time.Duration.ofMillis(16))
                    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                }
                if (useDialogWindow) {
                    org.robolectric.shadows.ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window?.decorView?.let { decor ->
                        decor.measure(widthSpec, heightSpec)
                        decor.layout(0, 0, width, height)
                    }
                }
                runCatching {
                    val wmShadow = org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowWindowManagerImpl>(activity.windowManager)
                    val wmViews = wmShadow.views.toList()
                    val primaryDecor = activity.window.decorView
                    val dialogDecor = if (useDialogWindow) org.robolectric.shadows.ShadowDialog.getLatestDialog()?.window?.decorView else null
                    val atMostW = android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.AT_MOST)
                    val atMostH = android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.AT_MOST)
                    wmViews.forEach { v ->
                        if (v !== primaryDecor && v !== dialogDecor) {
                            v.measure(atMostW, atMostH)
                            v.layout(0, 0, v.measuredWidth.coerceAtLeast(1), v.measuredHeight.coerceAtLeast(1))
                        }
                    }
                }
                mainLooper.idle()
                recomposerError?.let { throw AssertionError("Recomposer failed: ${it.message}", it) }
            }
            pumpFrames()
            composeView.measure(widthSpec, heightSpec)
            composeView.layout(0, 0, width, height)
            composeView.dispatchWindowFocusChanged(true)
            pumpFrames()
            val harness = InteractiveComposeHarness(activity, useDialogWindow) { delayMs ->
                pumpFrames(delayMs)
            }
            block(harness)
        } finally {
            android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
            if (useDialogWindow) {
                runCatching { org.robolectric.shadows.ShadowDialog.getLatestDialog()?.dismiss() }
            }
            runCatching { composeView.disposeComposition() }
            runCatching { recomposer.cancel() }
            runCatching { recomposerJob.cancel() }
            runCatching { controller.pause().stop().destroy() }
            runCatching {
                mainLooper.idleFor(java.time.Duration.ofMillis(64))
                mainLooper.idle()
            }
        }
    }

    @Test fun storyReadingMetricsAndFontSpecsDistinguishAllVariants() {
        val metrics = com.aiassistant.utils.EchoStoryReadingStyle.values.associateWith {
            com.aiassistant.ui.screens.chat.storyReadingMetricsFor(it)
        }
        assertEquals(6, metrics.size)
        assertEquals(1.95f, metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.IMMERSIVE).lineMultiplier, 0.001f)
        assertEquals(com.aiassistant.ui.screens.chat.StoryUserMessageStyle.QuoteLine,
            metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.IMMERSIVE).userStyle)
        assertEquals(com.aiassistant.ui.screens.chat.StoryUserMessageStyle.BookIndent,
            metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.BOOK).userStyle)
        assertEquals(2.0f, metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.BOOK).paragraphIndentEm, 0.001f)
        assertTrue(metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.BOOK).justifyParagraphs)
        assertEquals(8f, metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.COMPACT).messageSpacingDp, 0.001f)
        assertEquals(com.aiassistant.ui.screens.chat.StoryUserMessageStyle.ScriptCue,
            metrics.getValue(com.aiassistant.utils.EchoStoryReadingStyle.SCRIPT).userStyle)

        val specs = com.aiassistant.utils.EchoStoryFont.values.associateWith {
            com.aiassistant.ui.screens.chat.readingFontSpec(it)
        }
        assertEquals(8, specs.size)
        val systemSpec = specs.getValue(com.aiassistant.utils.EchoStoryFont.SYSTEM)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, systemSpec.family)
        assertFalse("默认字体应直接使用手机系统字体", systemSpec.usesBundledTypeface)

        val genericFamilies = setOf(
            androidx.compose.ui.text.font.FontFamily.Default,
            androidx.compose.ui.text.font.FontFamily.SansSerif,
            androidx.compose.ui.text.font.FontFamily.Serif,
            androidx.compose.ui.text.font.FontFamily.Monospace,
            androidx.compose.ui.text.font.FontFamily.Cursive
        )
        val bundledKeys = com.aiassistant.utils.EchoStoryFont.values.filter { it != com.aiassistant.utils.EchoStoryFont.SYSTEM }
        assertEquals(7, bundledKeys.size)
        bundledKeys.forEach { key ->
            val spec = specs.getValue(key)
            assertTrue("$key 应绑定内置字体资源以保证中文生效", spec.usesBundledTypeface)
            assertFalse("$key 不得退回通用系统字体族", spec.family in genericFamilies)
        }
        assertEquals(androidx.compose.ui.text.font.FontWeight.SemiBold,
            specs.getValue(com.aiassistant.utils.EchoStoryFont.PRINT_BOOK).weight)
        assertEquals(androidx.compose.ui.text.font.FontWeight.SemiBold,
            specs.getValue(com.aiassistant.utils.EchoStoryFont.CLEAR).weight)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Normal,
            specs.getValue(com.aiassistant.utils.EchoStoryFont.ELEGANT_LIGHT).weight)
        val distinctBundledFamilies = listOf(
            com.aiassistant.utils.EchoStoryFont.LITERARY,
            com.aiassistant.utils.EchoStoryFont.SYSTEM_SERIF,
            com.aiassistant.utils.EchoStoryFont.CLEAR,
            com.aiassistant.utils.EchoStoryFont.TYPEWRITER,
            com.aiassistant.utils.EchoStoryFont.CALLIGRAPHY
        ).map { specs.getValue(it).family }.distinct()
        assertEquals("五类内置字体必须对应五套独立字形资源", 5, distinctBundledFamilies.size)
        assertEquals("全部 8 款字体配置必须两两可区分", 8,
            specs.values.map { Triple(it.family, it.weight, it.letterSpacingBonusSp) }.distinct().size)
    }

    @Test fun defaultApiSelectionActionPromptsOnlyWhenCompleteAndBlocksIncompleteDrafts() {
        fun cfg(
            enabled: Boolean,
            default: Boolean,
            baseUrl: String = "https://api.example.test/v1",
            apiKey: String = "sk-test",
            modelName: String = "synthetic-model"
        ) = com.aiassistant.domain.model.ApiConfig(
            id = 1L, name = "Synthetic", provider = "Synthetic", baseUrl = baseUrl,
            apiKey = apiKey, modelName = modelName, isEnabled = enabled, isDefault = default
        )
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.NoOp,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = true, default = true)))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.SetDefaultDirectly,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = true, default = false)))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.PromptEnableAndSetDefault,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = false, default = false)))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.PromptEnableAndSetDefault,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = false, default = true)))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.BlockedIncomplete,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = false, default = false, baseUrl = "", apiKey = "", modelName = "")))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.BlockedIncomplete,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = false, default = false, apiKey = "")))
        assertEquals(com.aiassistant.ui.screens.settings.DefaultApiSelectionAction.BlockedIncomplete,
            com.aiassistant.ui.screens.settings.resolveDefaultApiSelectionAction(cfg(enabled = false, default = false, modelName = "")))
    }

    @Test fun apiConfigValidationAllowsAnyDraftContentButRequiresFullFieldsToEnable() {
        val v = com.aiassistant.data.repository.helpers.ApiConfigValidation
        assertFalse(v.hasAnyDraftContent("", "", "", "", "", emptyList()))
        assertTrue(v.hasAnyDraftContent("仅名称草稿", "", "", "", "", emptyList()))
        assertTrue(v.hasAnyDraftContent("", "DeepSeek", "", "", "", emptyList()))
        assertTrue(v.hasAnyDraftContent("", "", "not-a-url-yet", "", "", emptyList()))
        assertTrue(v.hasAnyDraftContent("", "", "", "sk-draft", "", emptyList()))
        assertTrue(v.hasAnyDraftContent("", "", "", "", "draft-model", emptyList()))
        assertTrue(v.hasAnyDraftContent("", "", "", "", "", emptyList(), hasKeyRemark = true))
        assertTrue(v.hasAnyDraftContent("", "", "", "", "", emptyList(), hasCustomAvatar = true))

        assertFalse(v.isCompleteForEnabling("", "openai", "", ""))
        assertFalse(v.isCompleteForEnabling("https://api.example.test/v1", "openai", "", "gpt-5"))
        assertFalse(v.isCompleteForEnabling("https://api.example.test/v1", "openai", "sk-test", ""))
        assertFalse(v.isCompleteForEnabling("bad url", "openai", "sk-test", "gpt-5"))
        assertTrue(v.isCompleteForEnabling("https://api.example.test/v1", "openai", "sk-test", "gpt-5"))
        assertTrue(v.isCompleteForEnabling("https://api.example.test/v1", "openai", "enc:v1:cipherpayload", "[渠道]gpt-5"))
        assertFalse(v.isCompleteForEnabling("https://api.example.test/v1", "openai", "enc:v1:", "gpt-5"))

        assertEquals(listOf("有效的接口地址", "API Key", "默认模型"), v.missingEnableRequirements("", "openai", "", ""))
        assertEquals(listOf("默认模型"), v.missingEnableRequirements("https://api.example.test/v1", "openai", "sk-test", ""))
        assertEquals("仅名称", v.resolveSavedConfigName(" 仅名称 ", "", "", ""))
        assertEquals("未命名 API", v.resolveSavedConfigName("", "", "", ""))
        assertEquals("https://api.example.test/v1", v.resolveSavedConfigName("", "", "", "https://api.example.test/v1"))
    }

    @Test fun apiConfigSectionIndicesAndScrollHighlightTrackAllFourSections() {
        val emptyIndices = com.aiassistant.ui.screens.settings.apiConfigSectionIndices(
            discoveredCount = 0, showDiscoveryEmpty = false
        )
        assertEquals(0, emptyIndices.getValue(com.aiassistant.ui.screens.settings.ApiConfigSection.CONNECTION))
        assertEquals(2, emptyIndices.getValue(com.aiassistant.ui.screens.settings.ApiConfigSection.KEYS))
        assertEquals(4, emptyIndices.getValue(com.aiassistant.ui.screens.settings.ApiConfigSection.MODELS))
        assertEquals(7, emptyIndices.getValue(com.aiassistant.ui.screens.settings.ApiConfigSection.OTHER))

        val loadedIndices = com.aiassistant.ui.screens.settings.apiConfigSectionIndices(
            discoveredCount = 5, showDiscoveryEmpty = false
        )
        assertEquals(12, loadedIndices.getValue(com.aiassistant.ui.screens.settings.ApiConfigSection.OTHER))

        assertEquals(com.aiassistant.ui.screens.settings.ApiConfigSection.CONNECTION,
            com.aiassistant.ui.screens.settings.resolveActiveApiConfigSection(0, canScrollForward = false, loadedIndices))
        assertEquals(com.aiassistant.ui.screens.settings.ApiConfigSection.KEYS,
            com.aiassistant.ui.screens.settings.resolveActiveApiConfigSection(3, canScrollForward = true, loadedIndices))
        assertEquals(com.aiassistant.ui.screens.settings.ApiConfigSection.MODELS,
            com.aiassistant.ui.screens.settings.resolveActiveApiConfigSection(6, canScrollForward = true, loadedIndices))
        assertEquals(com.aiassistant.ui.screens.settings.ApiConfigSection.OTHER,
            com.aiassistant.ui.screens.settings.resolveActiveApiConfigSection(5, canScrollForward = false, loadedIndices))
    }

    @Test fun editableApiKeyItemsMoveSwapAndRemovePreserveOrderAndIds() {
        val k1 = com.aiassistant.ui.screens.settings.EditableApiKeyItem("id-1", com.aiassistant.domain.model.NamedApiKey("主用", "sk-1", true))
        val k2 = com.aiassistant.ui.screens.settings.EditableApiKeyItem("id-2", com.aiassistant.domain.model.NamedApiKey("备用", "sk-2", false))
        val k3 = com.aiassistant.ui.screens.settings.EditableApiKeyItem("id-3", com.aiassistant.domain.model.NamedApiKey("三号", "sk-3", true))
        val list = listOf(k1, k2, k3)

        val moved = com.aiassistant.ui.screens.settings.moveApiKeyItem(list, 0, 2)
        assertEquals(listOf("id-2", "id-3", "id-1"), moved.map { it.id })

        val swapped = com.aiassistant.ui.screens.settings.swapApiKeyItems(moved, 1, 2)
        assertEquals(listOf("id-2", "id-1", "id-3"), swapped.map { it.id })

        val removed = com.aiassistant.ui.screens.settings.removeApiKeyItem(swapped, 0)
        assertEquals(listOf("id-1", "id-3"), removed.map { it.id })

        val emptied = com.aiassistant.ui.screens.settings.removeApiKeyItem(listOf(k1), 0)
        assertEquals(1, emptied.size)
        assertEquals("", emptied.first().namedKey.key)
    }

    @Test fun expandedAnchorPanelWrapsTightlyWithoutBlankSpaceBelowShortOrFilteredLists() {
        data class PanelMetrics(
            val panelHeight: Float,
            val listBottom: Float,
            val dismissTop: Float,
            val panelBottom: Float
        )
        fun measurePanel(
            items: List<com.aiassistant.ui.components.SideAnchorItem>,
            searchItems: List<com.aiassistant.ui.components.SideAnchorItem> = items,
            initialQuery: String = ""
        ): PanelMetrics {
            val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
            val activity = controller.get()
            val composeView = ComposeView(activity)
            val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
            val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
            android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
            var panelBounds: Rect? = null
            try {
                composeView.setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                        androidx.compose.material3.MaterialTheme {
                            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.CenterEnd) {
                                Box(Modifier.onGloballyPositioned { panelBounds = it.boundsInRoot() }) {
                                    com.aiassistant.ui.components.ExpandedAnchorPanel(
                                        items = items,
                                        searchItems = searchItems,
                                        currentIndex = 0,
                                        hazeState = null,
                                        initialQuery = initialQuery,
                                        onDismiss = {},
                                        onSelected = {}
                                    )
                                }
                            }
                        }
                    }
                }
                activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(360, 800))
                val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                mainLooper.idleFor(java.time.Duration.ofMillis(32))
                val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(360, android.view.View.MeasureSpec.EXACTLY)
                val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(800, android.view.View.MeasureSpec.EXACTLY)
                repeat(2) {
                    composeView.measure(widthSpec, heightSpec)
                    composeView.layout(0, 0, 360, 800)
                    mainLooper.idleFor(java.time.Duration.ofMillis(16))
                }
                var listBounds: Rect? = null
                var dismissBounds: Rect? = null
                fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                    if (listBounds == null && node.config.contains(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)) {
                        listBounds = node.boundsInRoot
                    }
                    val texts = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }
                    if (texts?.any { it.text == "收起" } == true) {
                        dismissBounds = node.boundsInRoot
                    }
                    node.children.forEach(::walk)
                }
                fun collectRoots(view: android.view.View) {
                    if (view is androidx.compose.ui.node.RootForTest) walk(view.semanticsOwner.rootSemanticsNode)
                    if (view is android.view.ViewGroup) {
                        for (i in 0 until view.childCount) collectRoots(view.getChildAt(i))
                    }
                }
                collectRoots(composeView)
                val panel = requireNotNull(panelBounds)
                val list = requireNotNull(listBounds)
                val dismiss = requireNotNull(dismissBounds)
                return PanelMetrics(panel.height, list.bottom, dismiss.top, panel.bottom)
            } finally {
                runCatching { composeView.disposeComposition() }
                runCatching { controller.pause().stop().destroy() }
                android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
                runCatching {
                    val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                    mainLooper.idleFor(java.time.Duration.ofMillis(64))
                    mainLooper.idle()
                }
            }
        }

        val oneItem = listOf(
            com.aiassistant.ui.components.SideAnchorItem("第一问", 0, number = 1, searchText = "第一问内容", roleLabel = "提问")
        )
        val twoItems = oneItem + com.aiassistant.ui.components.SideAnchorItem("第二问", 2, number = 2, searchText = "第二问内容", roleLabel = "提问")
        val longItems = (1..20).map { i ->
            com.aiassistant.ui.components.SideAnchorItem("第 $i 问", (i - 1) * 2, number = i, searchText = "普通提问 $i", roleLabel = "提问")
        }
        val longSearchItems = longItems + com.aiassistant.ui.components.SideAnchorItem(
            title = "关于星河档案馆的详细回复",
            itemIndex = 5,
            number = null,
            searchText = "这是回复中的星河档案馆段落",
            roleLabel = "回复"
        )

        val one = measurePanel(oneItem)
        val two = measurePanel(twoItems)
        val filtered = measurePanel(longItems, longSearchItems, initialQuery = "星河档案馆")
        val long = measurePanel(longItems, longSearchItems)

        assertTrue("2 条列表应比 1 条列表自然增高单行高度，避免被撑满空白：h1=${one.panelHeight}, h2=${two.panelHeight}",
            two.panelHeight > one.panelHeight && (two.panelHeight - one.panelHeight) in 20f..80f)
        assertTrue("2 条短列表应远低于 480dp 上限，实际=${two.panelHeight}", two.panelHeight < long.panelHeight - 150f)
        assertTrue("搜索仅命中 1 条回复时面板应自动收紧无空白，实际=${filtered.panelHeight}",
            filtered.panelHeight < long.panelHeight - 150f)
        assertTrue("20 条长列表应在 480dp 上限内铺满可滚区域，实际=${long.panelHeight}",
            long.panelHeight in 420f..481f)

        listOf("short" to two, "filtered" to filtered, "long" to long).forEach { (label, m) ->
            val gapBetweenListAndDismiss = m.dismissTop - m.listBottom
            assertTrue("$label 场景列表与收起按钮之间不得存在大片空白，实际间隔=$gapBetweenListAndDismiss",
                gapBetweenListAndDismiss in 0f..16f)
        }
    }

    @Test fun homeBackActionExitsSelectionAndSearchBeforeLeavingApp() {
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.ClearSelection,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = true, searchQuery = "")
        )
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.ClearSelection,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = true, searchQuery = "量子")
        )
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.ExitSearch,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = false, searchQuery = "量子")
        )
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.ExitSearch,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = false, searchQuery = "  a  ")
        )
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.AllowSystemBack,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = false, searchQuery = "")
        )
        assertEquals(
            com.aiassistant.ui.screens.home.HomeBackAction.AllowSystemBack,
            com.aiassistant.ui.screens.home.resolveHomeBackAction(isSelectionMode = false, searchQuery = "   ")
        )
    }

    @Test fun apiConfigCardOmitsDefaultStarButtonWhileRetainingEditAndDelete() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
        android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
        try {
            val nonDefaultConfig = com.aiassistant.domain.model.ApiConfig(
                id = 1L, name = "Synthetic NonDefault", provider = "Synthetic",
                baseUrl = "https://api.example.test/v1", apiKey = "sk-test",
                modelName = "synthetic-model", isEnabled = true, isDefault = false
            )
            composeView.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    androidx.compose.material3.MaterialTheme {
                        com.aiassistant.ui.screens.settings.ApiConfigCard(
                            hazeState = dev.chrisbanes.haze.HazeState(),
                            config = nonDefaultConfig,
                            onEdit = {},
                            onDelete = {},
                            onToggleEnabled = {}
                        )
                    }
                }
            }
            activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(400, 300))
            val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            mainLooper.idleFor(java.time.Duration.ofMillis(32))
            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY)
            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(300, android.view.View.MeasureSpec.EXACTLY)
            repeat(2) {
                composeView.measure(widthSpec, heightSpec)
                composeView.layout(0, 0, 400, 300)
                mainLooper.idleFor(java.time.Duration.ofMillis(16))
            }

            val descriptions = mutableListOf<String>()
            fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }
                    ?.let { descriptions += it }
                node.children.forEach(::walk)
            }
            fun collectRoots(view: android.view.View) {
                if (view is androidx.compose.ui.node.RootForTest) walk(view.semanticsOwner.rootSemanticsNode)
                if (view is android.view.ViewGroup) {
                    for (i in 0 until view.childCount) collectRoots(view.getChildAt(i))
                }
            }
            collectRoots(composeView)

            assertFalse("API 卡片不再展示设默认星星按钮", descriptions.any { it.contains("默认") })
            assertTrue("API 卡片应保留编辑按钮", descriptions.contains("编辑"))
            assertTrue("API 卡片应保留删除按钮", descriptions.contains("删除"))
        } finally {
            runCatching { composeView.disposeComposition() }
            runCatching { controller.pause().stop().destroy() }
            android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
            runCatching {
                val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                mainLooper.idleFor(java.time.Duration.ofMillis(64))
                mainLooper.idle()
            }
        }
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test fun messageFooterRendersSwappedButtonsAndSupportsLongPressTooltips() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val composeView = ComposeView(activity)
        val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
        android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
        var userEditInPlaceClicks = 0
        var assistantEditReplyClicks = 0
        var branchClicks = 0
        var favoriteClicks = 0
        try {
            val userMsg = com.aiassistant.domain.model.Message(
                id = 101L,
                conversationId = 1L,
                role = "user",
                content = "合成用户输入",
                createdAt = 1_700_000_000_000L
            )
            val assistantMsg = com.aiassistant.domain.model.Message(
                id = 102L,
                conversationId = 1L,
                role = "assistant",
                content = "合成模型回复",
                createdAt = 1_700_000_005_000L
            )
            val variant = com.aiassistant.ui.screens.chat.VariantInfo(
                groupId = "grp_1",
                currentIndex = 0,
                total = 2,
                availableIndices = listOf(0, 1)
            )
            composeView.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    androidx.compose.material3.MaterialTheme {
                        androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
                            com.aiassistant.ui.screens.chat.MessageFooter(
                                isUser = true,
                                message = userMsg,
                                variantInfo = variant,
                                onVariantSelected = { _, _ -> },
                                onCopy = {},
                                onQuote = {},
                                onBranch = null,
                                onRegenerate = null,
                                onEdit = {},
                                onEditInPlace = { userEditInPlaceClicks++ },
                                onDelete = {},
                                onTogglePin = {},
                                onToggleExclude = {},
                                isFavorite = false,
                                onToggleFavorite = { favoriteClicks++ },
                                modifier = Modifier.fillMaxWidth()
                            )
                            com.aiassistant.ui.screens.chat.MessageFooter(
                                isUser = false,
                                message = assistantMsg,
                                variantInfo = variant,
                                onVariantSelected = { _, _ -> },
                                onCopy = {},
                                onQuote = null,
                                onBranch = { branchClicks++ },
                                onRegenerate = {},
                                onEdit = { assistantEditReplyClicks++ },
                                onEditInPlace = null,
                                onDelete = {},
                                onTogglePin = {},
                                onToggleExclude = {},
                                isFavorite = false,
                                onToggleFavorite = { favoriteClicks++ },
                                onInPlaceRefine = {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(480, 400))
            val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            mainLooper.idleFor(java.time.Duration.ofMillis(64))
            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(480, android.view.View.MeasureSpec.EXACTLY)
            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY)
            repeat(2) {
                composeView.measure(widthSpec, heightSpec)
                composeView.layout(0, 0, 480, 400)
                mainLooper.idleFor(java.time.Duration.ofMillis(32))
            }

            val nodes = mutableListOf<androidx.compose.ui.semantics.SemanticsNode>()
            fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                nodes += node
                node.children.forEach(::walk)
            }
            fun collectRoots(view: android.view.View) {
                if (view is androidx.compose.ui.node.RootForTest) walk(view.semanticsOwner.rootSemanticsNode)
                if (view is android.view.ViewGroup) {
                    for (i in 0 until view.childCount) collectRoots(view.getChildAt(i))
                }
            }
            collectRoots(composeView)

            fun findByDesc(desc: String): List<androidx.compose.ui.semantics.SemanticsNode> =
                nodes.filter { node ->
                    node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }
                        ?.contains(desc) == true
                }

            // 收藏不再出现在直接图标栏；仅修改内容与编辑回复已交换至直接图标栏
            assertTrue("收藏不应继续出现在直接图标栏", findByDesc("收藏").isEmpty())
            assertTrue("取消收藏不应继续出现在直接图标栏", findByDesc("取消收藏").isEmpty())

            val expectedIconButtons = listOf(
                "上一版", "下一版", "复制", "仅修改内容", "编辑回复", "分支对话", "引用", "重新生成", "更多操作"
            )
            expectedIconButtons.forEach { label ->
                val matches = findByDesc(label)
                assertTrue("底栏应渲染「$label」纯符号按键", matches.isNotEmpty())
                assertTrue(
                    "「$label」纯符号按键必须注册长按悬浮提示语义动作",
                    matches.all { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null } != null }
                )
            }

            // 长按仅弹出悬浮提示，不得误触发点击功能
            val editInPlaceNode = findByDesc("仅修改内容").first()
            val editReplyNode = findByDesc("编辑回复").first()
            val branchNode = findByDesc("分支对话").first()
            val prevVersionNode = findByDesc("上一版").first()

            assertTrue(editInPlaceNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null }?.action?.invoke() == true)
            assertTrue(editReplyNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null }?.action?.invoke() == true)
            assertTrue(branchNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null }?.action?.invoke() == true)
            assertTrue(prevVersionNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null }?.action?.invoke() == true)
            mainLooper.idleFor(java.time.Duration.ofMillis(32))

            assertEquals("长按仅修改内容不得触发点击回调", 0, userEditInPlaceClicks)
            assertEquals("长按编辑回复不得触发点击回调", 0, assistantEditReplyClicks)
            assertEquals("长按分支对话不得触发点击回调", 0, branchClicks)
            assertEquals("长按不得触发收藏回调", 0, favoriteClicks)

            // 短按仍正常触发对应编辑功能
            assertTrue(editInPlaceNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.action?.invoke() == true)
            assertTrue(editReplyNode.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.action?.invoke() == true)
            mainLooper.idleFor(java.time.Duration.ofMillis(32))
            assertEquals(1, userEditInPlaceClicks)
            assertEquals(1, assistantEditReplyClicks)
        } finally {
            runCatching { composeView.disposeComposition() }
            runCatching { controller.pause().stop().destroy() }
            android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
            runCatching {
                val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                mainLooper.idleFor(java.time.Duration.ofMillis(64))
                mainLooper.idle()
            }
        }
    }

    @Test
    fun conversationTabBarReducerSupportsThreeTabsReplaceCloseReconcileAndIcons() {
        val initial = com.aiassistant.ui.screens.chat.ChatTabBarState(primaryId = 10L)
        assertFalse(initial.hasMultipleTabs)
        assertTrue(initial.canAddTab)
        assertEquals(10L, initial.activeConversationId)
        assertEquals(listOf(10L), initial.tabIds)

        // 绑定自身或无效 ID 不得形成多标签
        val selfAdd = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(initial, 10L)
        assertFalse(selfAdd.state.hasMultipleTabs)
        assertEquals(10L, selfAdd.state.activeConversationId)
        assertEquals(null, selfAdd.replacedConversationId)
        val invalidAdd = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(initial, 0L)
        assertFalse(invalidAdd.state.hasMultipleTabs)

        // 添加第 2、第 3 个对话标签页
        val twoTabs = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(initial, 20L, switchToTab = true)
        assertTrue(twoTabs.state.hasMultipleTabs)
        assertTrue(twoTabs.state.canAddTab)
        assertEquals(listOf(10L, 20L), twoTabs.state.tabIds)
        assertEquals(20L, twoTabs.state.activeConversationId)
        assertEquals(null, twoTabs.replacedConversationId)

        val threeTabs = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(twoTabs.state, 30L, switchToTab = true)
        assertTrue(threeTabs.state.hasMultipleTabs)
        assertFalse("达到 3 个对话上限后不可继续无损新增", threeTabs.state.canAddTab)
        assertEquals(listOf(10L, 20L, 30L), threeTabs.state.tabIds)
        assertEquals(30L, threeTabs.state.activeConversationId)
        assertEquals(null, threeTabs.replacedConversationId)

        // 切换到已打开的标签页 1，不重复新增
        val focusedTab1 = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(threeTabs.state, 10L, switchToTab = true)
        assertEquals(listOf(10L, 20L, 30L), focusedTab1.state.tabIds)
        assertEquals(10L, focusedTab1.state.activeConversationId)
        assertEquals(0, focusedTab1.state.activeIndex)

        // 已满 3 个标签页时以「在新标签页打开」打开第 4 个分支：保留当前激活标签(10)，替换最后非激活标签(30)
        val branchFourth = com.aiassistant.ui.screens.chat.ChatTabBarReducer.openInNewTab(focusedTab1.state, 40L, switchToTab = true)
        assertEquals(30L, branchFourth.replacedConversationId)
        assertEquals(listOf(10L, 20L, 40L), branchFourth.state.tabIds)
        assertEquals(40L, branchFourth.state.activeConversationId)
        assertTrue("源对话必须保留以便与新分支对照", 10L in branchFourth.state.tabIds)

        // 替换指定槽位（槽位 1：20 -> 50）
        val replacedSlot1 = com.aiassistant.ui.screens.chat.ChatTabBarReducer.replaceTab(branchFourth.state, 1, 50L, switchToTab = true)
        assertEquals(listOf(10L, 50L, 40L), replacedSlot1.tabIds)
        assertEquals(50L, replacedSlot1.activeConversationId)

        // 关闭单个标签页（关闭槽位 1 后从 3 个缩减为 2 个，且激活下标合法）
        val closedOne = com.aiassistant.ui.screens.chat.ChatTabBarReducer.closeTab(replacedSlot1, 1)
        assertEquals(listOf(10L, 40L), closedOne.tabIds)
        assertEquals(40L, closedOne.activeConversationId)
        assertTrue(closedOne.canAddTab)

        // 关闭整个标签页栏：停留在正在阅读的 40，不突兀跳回其他标签
        val closedBar = com.aiassistant.ui.screens.chat.ChatTabBarReducer.closeTabBar(closedOne)
        assertFalse(closedBar.hasMultipleTabs)
        assertEquals(listOf(40L), closedBar.tabIds)
        assertEquals(40L, closedBar.activeConversationId)

        // 外部删除其中一个标签对应的对话时仅移除失效项，保全当前会话与其他存活标签
        val reconciled = com.aiassistant.ui.screens.chat.ChatTabBarReducer.reconcileWithExistingIds(
            threeTabs.state,
            existingIds = setOf(10L, 30L)
        )
        assertEquals(listOf(10L, 30L), reconciled.tabIds)
        assertEquals(30L, reconciled.activeConversationId)

        // 验证顶部避让高度（一体化 vs 隐藏工具栏独立显示）与右侧三键等宽尺寸常量
        assertEquals(44, com.aiassistant.ui.screens.chat.CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP)
        assertEquals(68f, com.aiassistant.ui.screens.chat.computeChatTopFloatingBarHeightDp(isBarsHidden = false, hasMultipleTabs = false, hasError = false), 0.01f)
        assertEquals(109f, com.aiassistant.ui.screens.chat.computeChatTopFloatingBarHeightDp(isBarsHidden = false, hasMultipleTabs = true, hasError = false), 0.01f)
        assertEquals(52f, com.aiassistant.ui.screens.chat.computeChatTopFloatingBarHeightDp(isBarsHidden = true, hasMultipleTabs = false, hasError = false), 0.01f)
        assertEquals(52f, com.aiassistant.ui.screens.chat.computeChatTopFloatingBarHeightDp(isBarsHidden = true, hasMultipleTabs = true, hasError = false), 0.01f)
        assertEquals(169f, com.aiassistant.ui.screens.chat.computeChatTopFloatingBarHeightDp(isBarsHidden = false, hasMultipleTabs = true, hasError = true), 0.01f)

        // 验证重绘的「添加对话标签页」与「更换对话标签页」图标均具备有效矢量路径且与对话设置(Tune)彻底不同
        val addTabIcon = com.aiassistant.ui.screens.chat.EchoAddTabIcon
        val replaceTabIcon = com.aiassistant.ui.screens.chat.EchoReplaceTabIcon
        assertEquals("EchoAddTab", addTabIcon.name)
        assertEquals("EchoReplaceTab", replaceTabIcon.name)
        assertTrue(addTabIcon.root.size >= 3)
        assertTrue(replaceTabIcon.root.size >= 2)
        assertTrue(addTabIcon != androidx.compose.material.icons.Icons.Default.Tune)
        assertTrue(replaceTabIcon != androidx.compose.material.icons.Icons.Default.Tune)
        assertTrue(addTabIcon != replaceTabIcon)
    }

    @Test
    fun editorViewportShrinkKeepsClickedVisibleCursorInViewWithoutHijackingOffscreenBrowsing() {
        // 1. 收缩前点击在下半区（y=780..820），视口 900 -> 450，应滚至让光标连同 36px 留白清晰可见
        val target = com.aiassistant.ui.components.computeViewportShrinkTargetScroll(
            cursorTopPx = 780f,
            cursorBottomPx = 820f,
            currentScrollPx = 0,
            previousViewportPx = 900,
            currentViewportPx = 450,
            maxScrollPx = 800,
            bottomMarginPx = 36f
        )
        assertEquals(406, target)

        // 2. 光标位于上半区（y=100..140），视口 900 -> 450 后仍完全可见，不需要额外滚动
        assertEquals(
            null,
            com.aiassistant.ui.components.computeViewportShrinkTargetScroll(
                cursorTopPx = 100f,
                cursorBottomPx = 140f,
                currentScrollPx = 0,
                previousViewportPx = 900,
                currentViewportPx = 450,
                maxScrollPx = 800,
                bottomMarginPx = 36f
            )
        )

        // 3. 收缩前用户已手动滚离旧光标（光标在 y=1500，视口仅 0..900），不得强行跳回旧光标
        assertEquals(
            null,
            com.aiassistant.ui.components.computeViewportShrinkTargetScroll(
                cursorTopPx = 1500f,
                cursorBottomPx = 1540f,
                currentScrollPx = 0,
                previousViewportPx = 900,
                currentViewportPx = 450,
                maxScrollPx = 1200,
                bottomMarginPx = 36f
            )
        )

        // 4. 视口放大（键盘收起：450 -> 900）绝不触发滚动
        assertEquals(
            null,
            com.aiassistant.ui.components.computeViewportShrinkTargetScroll(
                cursorTopPx = 780f,
                cursorBottomPx = 820f,
                currentScrollPx = 406,
                previousViewportPx = 450,
                currentViewportPx = 900,
                maxScrollPx = 350,
                bottomMarginPx = 36f
            )
        )

        // 5. 极矮视口（50px）下钳制留白且不把光标顶部推出顶缘
        val tight = com.aiassistant.ui.components.computeViewportShrinkTargetScroll(
            cursorTopPx = 780f,
            cursorBottomPx = 820f,
            currentScrollPx = 0,
            previousViewportPx = 900,
            currentViewportPx = 50,
            maxScrollPx = 1000,
            bottomMarginPx = 36f
        )
        assertEquals(774, tight)

        // 6. 外层容器 BringIntoView 局部矩形：可见光标返回准确局部坐标，不可见光标返回 null
        val localRect = com.aiassistant.ui.components.computeCursorLocalBringIntoViewRect(
            cursorLeftPx = 48f,
            cursorTopPx = 780f,
            cursorRightPx = 50f,
            cursorBottomPx = 820f,
            scrollPx = 400,
            viewportPx = 500,
            topPaddingPx = 12f,
            bottomMarginPx = 24f
        )
        assertTrue(localRect != null)
        assertEquals(368f, localRect!!.top, 0.01f)
        assertEquals(444f, localRect.bottom, 0.01f)

        assertEquals(
            null,
            com.aiassistant.ui.components.computeCursorLocalBringIntoViewRect(
                cursorLeftPx = 48f,
                cursorTopPx = 1500f,
                cursorRightPx = 50f,
                cursorBottomPx = 1540f,
                scrollPx = 0,
                viewportPx = 500,
                topPaddingPx = 12f,
                bottomMarginPx = 24f
            )
        )
    }

    @Test
    fun unifiedDropdownPlacementAnchorsInPlaceDownwardFlipsNearBottomAndAttachesSearchBox() {
        val window = androidx.compose.ui.unit.IntSize(width = 400, height = 800)

        // 下方空间充足：原位顶缘对齐向下展开
        val normalAnchor = androidx.compose.ui.unit.IntRect(left = 20, top = 120, right = 340, bottom = 168)
        val normal = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = normalAnchor,
            windowSize = window,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 320, height = 260),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertFalse(normal.expandUpward)
        assertEquals(20, normal.offset.x)
        assertEquals(120, normal.offset.y)

        // 贴近屏幕底部且上方更宽裕：无缝向上伸展（底缘对齐锚点底缘）
        val bottomAnchor = androidx.compose.ui.unit.IntRect(left = 20, top = 700, right = 340, bottom = 748)
        val flipped = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = bottomAnchor,
            windowSize = window,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 320, height = 240),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertTrue(flipped.expandUpward)
        assertEquals(748 - 240, flipped.offset.y)

        // 触发器靠右且菜单更宽：优先右缘对齐避免越出屏幕右边界
        val rightAnchor = androidx.compose.ui.unit.IntRect(left = 260, top = 80, right = 380, bottom = 116)
        val rightAligned = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = rightAnchor,
            windowSize = window,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 220, height = 200),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertEquals(380 - 220, rightAligned.offset.x)

        // 搜索框内嵌下拉：顶缘与搜索框底缘无缝衔接（重叠 borderOverlapPx）
        val searchAnchor = androidx.compose.ui.unit.IntRect(left = 24, top = 200, right = 376, bottom = 248)
        val attached = com.aiassistant.ui.components.computeAttachedDropdownOffset(
            anchorBounds = searchAnchor,
            windowSize = window,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 352, height = 220),
            borderOverlapPx = 2
        )
        assertEquals(24, attached.x)
        assertEquals(246, attached.y)
    }

    @Test
    fun floatingWindowDropdownCorrectionPreventsMisalignmentAndCapsShortWindowBodyHeight() {
        val floatingHost = androidx.compose.ui.unit.IntSize(width = 400, height = 480)
        val fullDisplay = androidx.compose.ui.unit.IntSize(width = 2800, height = 1840)
        val magicOsDrift = androidx.compose.ui.unit.IntOffset(1956, 206)

        // 1. 靠右紧凑胶囊在悬浮窗内漂移 + 整屏 windowSize：校正后右缘对齐留在 400px 小窗内
        val rightPillDrifted = androidx.compose.ui.unit.IntRect(
            left = 1956 + 270,
            top = 206 + 72,
            right = 1956 + 384,
            bottom = 206 + 108
        )
        val rightGeo = com.aiassistant.ui.components.correctFloatingPopupGeometry(
            anchorBounds = rightPillDrifted,
            windowSize = fullDisplay,
            drift = magicOsDrift,
            hostWindowSize = floatingHost
        )
        val rightPlacement = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = rightGeo.anchorBounds,
            windowSize = rightGeo.windowSize,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 264, height = 220),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertFalse(rightPlacement.expandUpward)
        assertEquals(384 - 264, rightPlacement.offset.x)
        assertEquals(72, rightPlacement.offset.y)
        assertEquals(400, rightPlacement.availableWindowWidthPx)

        // 2. 较矮悬浮窗（480px）中部卡片展开：返回精确剩余高度 204px，按该上限约束后标题栏锁死在 y=200 不上跳
        val midAnchor = androidx.compose.ui.unit.IntRect(left = 16, top = 200, right = 384, bottom = 260)
        val shortPlacement = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = midAnchor,
            windowSize = floatingHost,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 368, height = 60 + 204),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertFalse(shortPlacement.expandUpward)
        assertEquals(204, shortPlacement.availableBodyHeightPx)
        assertEquals(200, shortPlacement.offset.y)

        // 3. 靠底触发器在悬浮窗内正确向上翻转（而非误用 1840px 整屏高度继续向下溢出）
        val bottomDrifted = androidx.compose.ui.unit.IntRect(
            left = 1956 + 16,
            top = 206 + 390,
            right = 1956 + 384,
            bottom = 206 + 446
        )
        val bottomGeo = com.aiassistant.ui.components.correctFloatingPopupGeometry(
            anchorBounds = bottomDrifted,
            windowSize = fullDisplay,
            drift = magicOsDrift,
            hostWindowSize = floatingHost
        )
        val upwardPlacement = com.aiassistant.ui.components.computeUnifiedDropdownPlacement(
            anchorBounds = bottomGeo.anchorBounds,
            windowSize = bottomGeo.windowSize,
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 368, height = 260),
            verticalMarginPx = 16,
            minRoomBelowPx = 140
        )
        assertTrue(upwardPlacement.expandUpward)
        assertEquals(446 - 260, upwardPlacement.offset.y)
        assertEquals(390 - 16, upwardPlacement.availableBodyHeightPx)

        // 4. 搜索框贴底浮层在矮小窗/弹键盘下按可用高度收敛，不向上顶起遮挡搜索输入框
        val searchAnchor = androidx.compose.ui.unit.IntRect(left = 20, top = 240, right = 380, bottom = 288)
        val availableSearchDropdownPx = com.aiassistant.ui.components.computeAttachedDropdownAvailableHeightPx(
            anchorBounds = searchAnchor,
            windowSize = floatingHost,
            borderOverlapPx = 2,
            bottomMarginPx = 12
        )
        assertEquals(480 - (288 - 2) - 12, availableSearchDropdownPx)
        val searchOffset = com.aiassistant.ui.components.computeAttachedDropdownOffset(
            anchorBounds = searchAnchor,
            windowSize = floatingHost,
            popupContentSize = androidx.compose.ui.unit.IntSize(width = 360, height = availableSearchDropdownPx),
            borderOverlapPx = 2
        )
        assertEquals(20, searchOffset.x)
        assertEquals(286, searchOffset.y)
    }

    @Test
    fun chatErrorBannerMaxHeightClampsViewportAndNeverFillsScreen() {
        assertEquals(
            com.aiassistant.ui.screens.chat.CHAT_ERROR_BANNER_MIN_HEIGHT_DP,
            com.aiassistant.ui.screens.chat.computeChatErrorBannerBodyMaxHeightDp(400f),
            0.01f
        )
        assertEquals(
            179.2f,
            com.aiassistant.ui.screens.chat.computeChatErrorBannerBodyMaxHeightDp(640f),
            0.05f
        )
        assertEquals(
            com.aiassistant.ui.screens.chat.CHAT_ERROR_BANNER_MAX_HEIGHT_DP,
            com.aiassistant.ui.screens.chat.computeChatErrorBannerBodyMaxHeightDp(1000f),
            0.01f
        )
        assertTrue(com.aiassistant.ui.screens.chat.CHAT_ERROR_CARD_BODY_MAX_HEIGHT_DP in 180..320)
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test
    fun sentFileAttachmentsAlignFarRightInBubbleAndBorderlessModes() {
        val gson = com.google.gson.Gson()
        val attJson = gson.toJson(
            listOf(
                com.aiassistant.domain.model.Attachment(
                    uri = "content://test/a.pdf",
                    name = "a.pdf",
                    mimeType = "application/pdf"
                )
            )
        )
        fun measureChipBounds(isStory: Boolean): Rect {
            val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
            val activity = controller.get()
            val composeView = ComposeView(activity)
            val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
            val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
            android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
            try {
                composeView.setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                        androidx.compose.material3.MaterialTheme {
                            com.aiassistant.ui.screens.chat.MessageBubble(
                                message = com.aiassistant.domain.model.Message(
                                    id = 99L,
                                    conversationId = 1L,
                                    role = "user",
                                    content = "",
                                    attachments = attJson
                                ),
                                isStory = isStory,
                                onCopy = {},
                                onCopyThinking = {}
                            )
                        }
                    }
                }
                activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(400, 300))
                val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                mainLooper.idleFor(java.time.Duration.ofMillis(32))
                val wSpec = android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY)
                val hSpec = android.view.View.MeasureSpec.makeMeasureSpec(300, android.view.View.MeasureSpec.EXACTLY)
                repeat(2) {
                    composeView.measure(wSpec, hSpec)
                    composeView.layout(0, 0, 400, 300)
                    mainLooper.idleFor(java.time.Duration.ofMillis(16))
                }
                var chipRect: Rect? = null
                fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
                    val texts = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }
                    if (chipRect == null && texts?.any { it.text == "a.pdf" } == true) {
                        chipRect = node.boundsInRoot
                    }
                    node.children.forEach(::walk)
                }
                fun collectRoots(view: android.view.View) {
                    if (view is androidx.compose.ui.node.RootForTest) walk(view.semanticsOwner.rootSemanticsNode)
                    if (view is android.view.ViewGroup) {
                        for (i in 0 until view.childCount) collectRoots(view.getChildAt(i))
                    }
                }
                collectRoots(composeView)
                return requireNotNull(chipRect) { "未找到已发送附件名称节点" }
            } finally {
                runCatching { composeView.disposeComposition() }
                runCatching { controller.pause().stop().destroy() }
                android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
                runCatching {
                    val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                    mainLooper.idleFor(java.time.Duration.ofMillis(64))
                    mainLooper.idle()
                }
            }
        }

        // 普通气泡模式（右侧紧挨 36dp 头像 + 8dp 间距，文件胶囊贴靠右侧而非被 LazyRow 拉在最左侧）
        val bubbleChip = measureChipBounds(isStory = false)
        assertTrue("普通气泡模式下发出的文件应位于右半屏靠右显示，实测 left=${bubbleChip.left}", bubbleChip.left > 200f)
        assertTrue("普通气泡模式下文件胶囊右缘应贴近用户头像左侧，实测 right=${bubbleChip.right}", bubbleChip.right >= 320f)

        // 故事无气泡模式（无右侧头像，发出的文件应贴靠最右缘显示）
        val borderlessChip = measureChipBounds(isStory = true)
        assertTrue("无气泡阅读模式下发出的文件仍须靠最右侧显示，实测 left=${borderlessChip.left}", borderlessChip.left > 250f)
        assertTrue("无气泡阅读模式下文件右缘应紧贴容器最右侧，实测 right=${borderlessChip.right}", borderlessChip.right >= 370f)
    }

    @Test
    fun expandedAnchorPanelRendersFileBadgeAndLeftScopeFilter() {
        val anchorItems = listOf(
            com.aiassistant.ui.components.SideAnchorItem(
                title = "周报汇总.xlsx",
                itemIndex = 0,
                number = 1,
                searchText = "周报汇总.xlsx",
                roleLabel = "提问",
                attachmentNames = listOf("周报汇总.xlsx"),
                attachmentSearchText = "周报汇总.xlsx"
            ),
            com.aiassistant.ui.components.SideAnchorItem(
                title = "普通文本问题",
                itemIndex = 2,
                number = 2,
                searchText = "普通文本问题",
                roleLabel = "提问"
            )
        )
        val searchItems = listOf(
            anchorItems[0],
            com.aiassistant.ui.components.SideAnchorItem(
                title = "模型答复正文",
                itemIndex = 1,
                number = 1,
                searchText = "模型答复正文",
                roleLabel = "回复"
            ),
            anchorItems[1]
        )

        renderInteractiveCompose(
            useDialogWindow = false,
            width = 360,
            height = 800,
            content = {
                com.aiassistant.ui.components.ExpandedAnchorPanel(
                    items = anchorItems,
                    searchItems = searchItems,
                    currentIndex = 0,
                    hazeState = null,
                    enableSearchScopeFilter = true,
                    initialScope = com.aiassistant.ui.components.SideAnchorSearchScope.ALL,
                    onDismiss = {},
                    onSelected = {}
                )
            }
        ) { h ->
            val text = h.allText()
            assertTrue("右侧记录列表应显示真实文件名", text.contains("周报汇总.xlsx"))
            assertTrue("含文件记录应显示“文件”标注徽章", text.contains("文件"))
            assertTrue("搜索框左侧应显示范围筛选“全部”入口", text.contains("全部"))
        }

        renderInteractiveCompose(
            useDialogWindow = false,
            width = 360,
            height = 800,
            content = {
                com.aiassistant.ui.components.ExpandedAnchorPanel(
                    items = anchorItems,
                    searchItems = searchItems,
                    currentIndex = 0,
                    hazeState = null,
                    enableSearchScopeFilter = true,
                    initialScope = com.aiassistant.ui.components.SideAnchorSearchScope.FILE,
                    onDismiss = {},
                    onSelected = {}
                )
            }
        ) { h ->
            val text = h.allText()
            assertTrue("筛选文件范围时保留含文件记录", text.contains("周报汇总.xlsx"))
            assertFalse("筛选文件范围时过滤掉不含文件的提问", text.contains("普通文本问题"))
            assertFalse("筛选文件范围时过滤掉不含文件的回复", text.contains("模型答复正文"))
        }
    }

    @Test
    fun chatInputBarPaddingLiftsInputSlightlyUpward() {
        assertTrue(
            "底部留白须大于顶部留白以将输入框整体略微上移",
            com.aiassistant.ui.screens.chat.ChatInputBarBottomPadding > com.aiassistant.ui.screens.chat.ChatInputBarTopPadding
        )
        assertEquals(6.dp, com.aiassistant.ui.screens.chat.ChatInputBarTopPadding)
        assertEquals(16.dp, com.aiassistant.ui.screens.chat.ChatInputBarBottomPadding)
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test
    fun unifiedDropdownSelectorOverlaysBelowWithoutShiftingContent() {
        // 1. 验证默认浮层模式展开/收起不推动下方内容位置，同时支持在浮层内点击选中
        var expandedState by mutableStateOf(false)
        var pickedOption by mutableStateOf("DeepSeek")
        var belowBounds: Rect? = null
        renderInteractiveCompose(
            useDialogWindow = false,
            width = 360,
            height = 640,
            content = {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                ) {
                    com.aiassistant.ui.components.EchoUnifiedDropdownSelector(
                        expanded = expandedState,
                        onExpandedChange = { expandedState = it },
                        modifier = Modifier.fillMaxWidth(),
                        header = {
                            androidx.compose.material3.Text("当前模型：$pickedOption", modifier = Modifier.weight(1f))
                        }
                    ) {
                        com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow(
                            selected = pickedOption == "DeepSeek",
                            onClick = {
                                pickedOption = "DeepSeek"
                                expandedState = false
                            }
                        ) {
                            androidx.compose.material3.Text("选项一：DeepSeek")
                        }
                        com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow(
                            selected = pickedOption == "Claude",
                            onClick = {
                                pickedOption = "Claude"
                                expandedState = false
                            }
                        ) {
                            androidx.compose.material3.Text("选项二：Claude")
                        }
                    }
                    androidx.compose.material3.Text(
                        text = "下方固定参照内容",
                        modifier = Modifier.onGloballyPositioned { belowBounds = it.boundsInRoot() }
                    )
                }
            }
        ) { h ->
            val collapsedBelowTop = requireNotNull(belowBounds).top
            assertFalse("收起态不应显示下拉选项", h.allText().contains("选项二：Claude"))
            assertTrue("点击触发器应能浮层展开", h.invokeSemanticsClickByText("当前模型：DeepSeek"))
            assertTrue("展开态浮层中必须显示选项", h.allText().contains("选项二：Claude"))
            val expandedBelowTop = requireNotNull(belowBounds).top
            assertEquals("展开下拉浮层后严禁推动下方内容向下位移", collapsedBelowTop, expandedBelowTop, 0.5f)
            assertTrue("点击浮层选项应能选中并收起", h.invokeSemanticsClickByText("选项二：Claude"))
            assertEquals("Claude", pickedOption)
            assertFalse("选完选项后应自动收起", expandedState)
            val reCollapsedBelowTop = requireNotNull(belowBounds).top
            assertEquals("收起下拉浮层后下方内容位置同样保持不变", collapsedBelowTop, reCollapsedBelowTop, 0.5f)
        }
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test
    fun chatSettingsModelSelectorMatchesHeaderTypographyCompactSpacingAndLeftIndicator() {
        val optA = com.aiassistant.domain.model.ChatModelOption(
            apiConfigId = 1L,
            configName = "主线路",
            provider = "OpenAI",
            apiType = "openai",
            modelName = "gpt-5"
        )
        val optB = com.aiassistant.domain.model.ChatModelOption(
            apiConfigId = 2L,
            configName = "备用线路",
            provider = "Anthropic",
            apiType = "anthropic",
            modelName = "claude-sonnet-4-6"
        )
        var selectedOption by mutableStateOf<com.aiassistant.domain.model.ChatModelOption?>(optA)
        var belowItemTop: Float? = null
        val rowHeights = mutableMapOf<String, Float>()
        var headerFontSp: Float? = null
        var optionFontSp: Float? = null

        renderInteractiveCompose(
            useDialogWindow = false,
            width = 360,
            height = 640,
            content = {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                ) {
                    headerFontSp = androidx.compose.material3.MaterialTheme.typography.bodyMedium.fontSize.value
                    com.aiassistant.ui.screens.chat.ChatSettingsModelSelector(
                        currentOption = selectedOption,
                        fallbackModel = "gpt-5",
                        availableOptions = listOf(optA, optB),
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        secondaryColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        onModelSelected = { selectedOption = it }
                    )
                    androidx.compose.material3.Text(
                        text = "思考模式参照项",
                        modifier = Modifier.onGloballyPositioned { belowItemTop = it.boundsInRoot().top }
                    )
                }
            }
        ) { h ->
            val topBeforeExpand = requireNotNull(belowItemTop)
            val optADisplay = com.aiassistant.domain.model.ModelDisplayName.format(optA.modelName)
            val optBDisplay = com.aiassistant.domain.model.ModelDisplayName.format(optB.modelName)
            assertTrue("点击对话设置模型选择器应展开列表", h.invokeSemanticsClickByText(optADisplay))
            assertTrue("展开后应列出其他可用模型", h.allText().contains(optBDisplay) && h.allText().contains("备用线路"))
            assertEquals("对话设置模型列表展开不得推动下方思考模式项位移", topBeforeExpand, requireNotNull(belowItemTop), 0.5f)
            assertTrue("当前选中模型左侧必须显示“当前选中”勾选标记", h.allContentDescriptions().contains("当前选中"))

            val optBoundsA = h.findBoundsByTextContains("主线路")
            val optBoundsB = h.findBoundsByTextContains("备用线路")
            assertTrue("展开浮层中应定位到两个模型项", optBoundsA != null && optBoundsB != null)
            val verticalPitch = kotlin.math.abs(optBoundsB!!.top - optBoundsA!!.top)
            assertTrue("模型列表项垂直间距应保持紧凑（实测 pitch=$verticalPitch, A=$optBoundsA, B=$optBoundsB）", verticalPitch < 90f)
        }

        // 同时验证 ModelOptionText 显式使用与原窗口一致的 bodyMedium 字号，且紧凑行高显著低于旧版 8dp 留白
        renderInteractiveCompose(
            useDialogWindow = false,
            width = 320,
            height = 300,
            content = {
                androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.onGloballyPositioned { rowHeights["compact"] = it.size.height.toFloat() }
                    ) {
                        optionFontSp = androidx.compose.material3.MaterialTheme.typography.bodyMedium.fontSize.value
                        com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow(
                            selected = true,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {}
                        ) {
                            com.aiassistant.ui.screens.chat.ModelOptionText(
                                option = optA,
                                selected = true,
                                titleStyle = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = androidx.compose.material3.MaterialTheme.typography.bodyMedium.fontSize * 1.25f
                                ),
                                subtitleStyle = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                                    lineHeight = androidx.compose.material3.MaterialTheme.typography.labelSmall.fontSize * 1.25f
                                )
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.onGloballyPositioned { rowHeights["loose"] = it.size.height.toFloat() }
                    ) {
                        com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow(
                            selected = true,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            onClick = {}
                        ) {
                            com.aiassistant.ui.screens.chat.ModelOptionText(
                                option = optA,
                                selected = true,
                                titleStyle = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        ) { _ ->
            assertEquals("展开模型选项字号必须与原触发窗 bodyMedium 完全一致", headerFontSp, optionFontSp)
            val compactH = requireNotNull(rowHeights["compact"])
            val looseH = requireNotNull(rowHeights["loose"])
            assertTrue("紧凑选项行高必须比旧版 8dp 留白至少收紧 8dp（compact=$compactH, loose=$looseH）", compactH <= looseH - 8f)
        }
    }

    @org.robolectric.annotation.Config(shadows = [MaterialStringFallbackResources::class])
    @Test
    fun sideAnchorScopeFilterMatchesSearchFieldHeightUniformWidthAndOmitsCheckmark() {
        val anchorItems = listOf(
            com.aiassistant.ui.components.SideAnchorItem(
                title = "需求文档.pdf",
                itemIndex = 0,
                number = 1,
                roleLabel = "提问",
                searchText = "需求文档.pdf",
                attachmentNames = listOf("需求文档.pdf")
            )
        )
        renderInteractiveCompose(
            useDialogWindow = false,
            width = 360,
            height = 720,
            content = {
                com.aiassistant.ui.components.ExpandedAnchorPanel(
                    items = anchorItems,
                    searchItems = anchorItems,
                    currentIndex = 0,
                    hazeState = null,
                    enableSearchScopeFilter = true,
                    initialScope = com.aiassistant.ui.components.SideAnchorSearchScope.ALL,
                    onDismiss = {},
                    onSelected = {}
                )
            }
        ) { h ->
            val scopeBoundsCollapsed = requireNotNull(h.findBoundsByTextContains("全部"))
            val searchBounds = requireNotNull(h.findBoundsByTextContains("搜索"))
            assertEquals(
                "搜索范围按钮收起态中心垂直对齐搜索框（二者均为 36dp 等高）",
                searchBounds.center.y,
                scopeBoundsCollapsed.center.y,
                2.0f
            )
            val listItemBefore = requireNotNull(h.findBoundsByTextContains("需求文档.pdf"))

            assertTrue("点击搜索范围按钮应展开范围选项", h.invokeSemanticsClickByText("全部"))
            assertFalse("搜索范围展开列表左侧不得出现打钩选中标记", h.allContentDescriptions().contains("当前选中"))
            // 点击浮层中的“回复”选项，真实验证 Popup 已挂载并可切换范围
            assertTrue("展开浮层中应能点击切换到“回复”范围", h.invokeSemanticsClickByText("回复"))
            assertTrue("切换后结果提示应反映已选中“回复”范围", h.allText().contains("暂无回复记录"))

            val listItemAfter = h.findBoundsByTextContains("暂无回复记录")
            assertTrue("切换到回复范围后应渲染提示", listItemAfter != null)
            // 再重新展开验证不会推动下方内容
            val hintTopBefore = listItemAfter!!.top
            assertTrue("再次点击范围按钮展开列表", h.invokeSemanticsClickByText("回复"))
            assertFalse("二次展开左侧仍不得出现打钩标记", h.allContentDescriptions().contains("当前选中"))
            val hintTopAfter = requireNotNull(h.findBoundsByTextContains("暂无回复记录")).top
            assertEquals("展开搜索范围浮层不得推动下方记录区位移", hintTopBefore, hintTopAfter, 0.5f)
        }
    }

    @Test
    fun settingsAppearanceTabOrdersReadingStyleSwitchDirectlyAboveFontSwitch() {
        val source = java.io.File("src/main/java/com/aiassistant/ui/screens/settings/SettingsAppearanceTab.kt").readText()
        val previewIdx = source.indexOf("StoryReadingPreviewCard(")
        val readingStyleSwitchIdx = source.indexOf("\"阅读排版也用于普通对话\"")
        val readingFontSwitchIdx = source.indexOf("\"正文字体也用于普通对话\"")
        assertTrue(previewIdx > 0 && readingStyleSwitchIdx > previewIdx && readingFontSwitchIdx > readingStyleSwitchIdx)
        val between = source.substring(readingStyleSwitchIdx, readingFontSwitchIdx)
        assertFalse(
            "「阅读排版也用于普通对话」应紧贴位于「正文字体也用于普通对话」正上方，中间不得再夹杂正文字体选择或预览卡",
            between.contains("StoryReadingPreviewCard") || between.contains("选择正文字体")
        )
    }

    @Test
    fun allTwelveThemeOrnamentsAndOrnamentTierRuleRenderCleanlyInBothModes() {
        val presets = com.aiassistant.utils.EchoAppearancePreset.values
        assertEquals(12, presets.size)
        listOf(false, true).forEach { dark ->
            presets.forEach { preset ->
                val scheme = com.aiassistant.ui.theme.echoColorScheme(preset, dark)
                val style = com.aiassistant.ui.theme.echoThemeStyleFor(preset)
                renderInteractiveCompose(
                    useDialogWindow = false,
                    width = 320,
                    height = 240,
                    content = {
                        CompositionLocalProvider(com.aiassistant.ui.theme.LocalEchoThemeStyle provides style) {
                            androidx.compose.material3.MaterialTheme(colorScheme = scheme) {
                                androidx.compose.foundation.layout.Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                                ) {
                                    // 主内容卡片：启用主题边饰
                                    com.aiassistant.ui.components.EchoGlassCard(
                                        modifier = Modifier.fillMaxWidth().height(72.dp),
                                        showOrnament = true
                                    ) {
                                        androidx.compose.material3.Text("Card-$preset")
                                    }
                                    // 功能控件/输入面板：关闭主题边饰保持纯净
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .echoHazePanel(
                                                hazeState = null,
                                                showOrnament = false
                                            )
                                    ) {
                                        androidx.compose.material3.Text("Control-$preset")
                                    }
                                }
                            }
                        }
                    }
                ) { h ->
                    val rendered = h.allText()
                    assertTrue(rendered.contains("Card-$preset"))
                    assertTrue(rendered.contains("Control-$preset"))
                }
            }
        }
    }
}

private fun assertReviewAdjacentToInput(bounds: Map<String, Rect>) {
    assertEquals("输入框必须紧贴审阅区", bounds.getValue("review").bottom, bounds.getValue("input").top, .01f)
    assertEquals("状态提示必须紧贴候选内容", bounds.getValue("pending").bottom, bounds.getValue("status").top, .01f)
}

private fun measureReviewInput(
    width: Int = 360,
    height: Int = 800,
    inputHeight: Int = 80,
    statusHeight: Int = 30,
    pendingReview: @Composable () -> Unit
): Map<String, Rect> {
    val bounds = mutableMapOf<String, Rect>()
    measureComposeViewport(width, height) {
        Box(Modifier.fillMaxSize()) {
                com.aiassistant.ui.screens.chat.ChatReviewInputLayout(
                    review = {
                        com.aiassistant.ui.screens.chat.ChatReviewPanelStack(
                            modifier = Modifier.onGloballyPositioned { bounds["review"] = it.boundsInRoot() },
                            pendingReview = {
                                Box(Modifier.fillMaxWidth().onGloballyPositioned { bounds["pending"] = it.boundsInRoot() }) {
                                    pendingReview()
                                }
                            },
                            status = {
                                Box(
                                    Modifier.fillMaxWidth().height(statusHeight.dp)
                                        .onGloballyPositioned { bounds["status"] = it.boundsInRoot() }
                                )
                            }
                        )
                    },
                    input = {
                        Box(
                            Modifier.fillMaxWidth().height(inputHeight.dp)
                                .onGloballyPositioned { bounds["input"] = it.boundsInRoot() }
                        )
                    }
                )
        }
    }
    return bounds.toMap()
}

private fun measureReasoningPopup(): Map<String, Rect> {
    val bounds = mutableMapOf<String, Rect>()
    measureComposeViewport(width = 360, height = 400) {
        androidx.compose.foundation.layout.Column {
            com.aiassistant.ui.screens.chat.ReasoningEffortPopupCard(
                enableThinking = true, thinkingEffort = "medium", modelName = "synthetic-model", apiType = "openai",
                onEffortSelected = { _, _ -> }, onClose = {},
                modifier = Modifier.weight(1f, fill = false).onGloballyPositioned { bounds["thinking"] = it.boundsInRoot() }
            )
            Box(Modifier.fillMaxWidth().height(120.dp).onGloballyPositioned { bounds["input"] = it.boundsInRoot() })
        }
    }
    return bounds.toMap()
}

private fun measureComposeViewport(width: Int, height: Int, content: @Composable () -> Unit) {
    val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    val activity = controller.get()
    val composeView = ComposeView(activity)
    val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
    val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
    android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
    try {
        composeView.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                androidx.compose.material3.MaterialTheme { content() }
            }
        }
        // Keep the test viewport explicit even when the synthetic activity decor performs a
        // follow-up layout using its default display size. One dp equals one pixel in these tests.
        activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(width, height))
        val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        mainLooper.idleFor(java.time.Duration.ofMillis(32))
        val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY)
        val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY)
        repeat(2) {
            composeView.measure(widthSpec, heightSpec)
            composeView.layout(0, 0, width, height)
        }
        assertEquals("测量视口宽度必须固定", width, composeView.width)
        assertEquals("测量视口高度必须固定", height, composeView.height)
    } finally {
        runCatching { composeView.disposeComposition() }
        runCatching { controller.pause().stop().destroy() }
        android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
        runCatching {
            val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            mainLooper.idleFor(java.time.Duration.ofMillis(64))
            mainLooper.idle()
        }
    }
}

private fun renderAndClickSemanticsNode(
    contentDescription: String,
    useDialogWindow: Boolean,
    content: @Composable () -> Unit
) {
    val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
    val activity = controller.get()
    val composeView = ComposeView(activity)
    val scaleKey = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
    val previousScale = android.provider.Settings.Global.getFloat(activity.contentResolver, scaleKey, 1f)
    android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, 0f)
    try {
        composeView.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                androidx.compose.material3.MaterialTheme { content() }
            }
        }
        activity.setContentView(composeView, android.widget.FrameLayout.LayoutParams(400, 720))
        val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        mainLooper.idleFor(java.time.Duration.ofMillis(64))
        val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY)
        val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY)
        repeat(2) {
            composeView.measure(widthSpec, heightSpec)
            composeView.layout(0, 0, 400, 720)
            mainLooper.idleFor(java.time.Duration.ofMillis(32))
        }

        val searchRoot: android.view.View = if (useDialogWindow) {
            val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            assertTrue("应当已弹出目标对话框", dialog != null && dialog.isShowing)
            val decor = dialog!!.window!!.decorView
            decor.measure(widthSpec, heightSpec)
            decor.layout(0, 0, 400, 720)
            mainLooper.idleFor(java.time.Duration.ofMillis(32))
            decor
        } else {
            composeView
        }

        fun collectRoots(view: android.view.View, out: MutableList<androidx.compose.ui.node.RootForTest>) {
            if (view is androidx.compose.ui.node.RootForTest) out += view
            if (view is android.view.ViewGroup) {
                for (i in 0 until view.childCount) collectRoots(view.getChildAt(i), out)
            }
        }
        val roots = mutableListOf<androidx.compose.ui.node.RootForTest>()
        collectRoots(searchRoot, roots)
        assertTrue("未找到 Compose 语义根节点", roots.isNotEmpty())

        fun findClickableTarget(node: androidx.compose.ui.semantics.SemanticsNode): androidx.compose.ui.semantics.SemanticsNode? {
            val descriptions = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }
            val hasAction = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null } != null
            if (descriptions?.contains(contentDescription) == true && hasAction) return node
            for (child in node.children) {
                findClickableTarget(child)?.let { return it }
            }
            return null
        }

        val target = roots.firstNotNullOfOrNull { findClickableTarget(it.semanticsOwner.rootSemanticsNode) }
        assertTrue("未找到可点击的「$contentDescription」图标按键", target != null)
        assertFalse("「$contentDescription」图标按键不应处于禁用状态",
            target!!.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled))
        val onClick = target.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }
        assertTrue("「$contentDescription」点击动作应当生效", onClick?.action?.invoke() == true)
        mainLooper.idleFor(java.time.Duration.ofMillis(32))
    } finally {
        if (useDialogWindow) {
            runCatching { org.robolectric.shadows.ShadowDialog.getLatestDialog()?.dismiss() }
        }
        runCatching { composeView.disposeComposition() }
        runCatching { controller.pause().stop().destroy() }
        android.provider.Settings.Global.putFloat(activity.contentResolver, scaleKey, previousScale)
        runCatching {
            val mainLooper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            mainLooper.idleFor(java.time.Duration.ofMillis(64))
            mainLooper.idle()
        }
    }
}

@org.robolectric.annotation.Implements(android.content.res.Resources::class)
class MaterialStringFallbackResources : org.robolectric.shadows.ShadowResources() {
    @org.robolectric.annotation.RealObject
    private lateinit var realResources: android.content.res.Resources

    @Suppress("DEPRECATION")
    @org.robolectric.annotation.Implementation
    protected fun getString(id: Int): String = try {
        org.robolectric.shadow.api.Shadow.directlyOn(realResources, android.content.res.Resources::class.java).getString(id)
    } catch (_: android.content.res.Resources.NotFoundException) {
        ""
    }
}
