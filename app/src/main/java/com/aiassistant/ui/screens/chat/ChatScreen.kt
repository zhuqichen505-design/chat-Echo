@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.aiassistant.ui.screens.chat

import android.net.Uri
import android.graphics.BitmapFactory
import com.aiassistant.ui.theme.rememberEchoSemanticColors
import com.aiassistant.ui.components.ImageCropEditDialog
import com.aiassistant.ui.components.CropShapeMode
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.aiassistant.ui.theme.echoPaperTexture
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import com.aiassistant.domain.model.ToolCallRecord
import com.aiassistant.domain.model.QueuedMessage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aiassistant.utils.TimelineMemoryHelper
import com.aiassistant.utils.TimelineReconcileResult
import com.aiassistant.utils.TimelineEventItem
import com.aiassistant.utils.TimelineCategory
import com.aiassistant.utils.AtemporalSettingItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import com.aiassistant.ui.components.EchoGlassPagePanelShape
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.EchoGlassInputShape
import com.aiassistant.ui.components.EchoGlassIconButtonShape
import com.aiassistant.ui.components.EchoGlassControlShape
import com.aiassistant.ui.components.echoThemeHardShadow
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import com.aiassistant.ui.components.EchoTextToolbar
import com.aiassistant.ui.components.EchoTextToolbarHost
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Brush
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.aiassistant.AiAssistantApp
import com.aiassistant.R
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.domain.model.Attachment
import com.aiassistant.domain.model.ChatModelOption
import com.aiassistant.domain.model.ConversationContextUsage
import com.aiassistant.domain.model.Message
import com.aiassistant.domain.model.MemoryItem
import com.aiassistant.domain.model.PromptTemplate
import com.aiassistant.ui.components.MarkdownText
import com.aiassistant.ui.components.SideAnchorItem
import com.aiassistant.ui.components.SideAnchorNavigator
import com.aiassistant.ui.components.TransientLazyListScrollbar
import com.aiassistant.ui.components.EchoScrollableTextEditor
import com.aiassistant.ui.components.EchoPillSlider
import com.aiassistant.ui.components.ModelMarkColorMotion
import androidx.compose.runtime.CompositionLocalProvider
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoGlassDropdownMenu
import com.aiassistant.ui.components.echoFilterChipBorder
import com.aiassistant.ui.components.echoFilterChipColors
import com.aiassistant.ui.components.rememberSmoothReorderState
import com.aiassistant.ui.components.reorderItem
import com.aiassistant.ui.components.reorderDragHandle
import com.aiassistant.ui.components.echoFilterChipElevation
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.ui.components.echoContentInset
import com.aiassistant.ui.components.echoSegmentedButtonBorder
import com.aiassistant.ui.components.echoSegmentedButtonColors
import com.aiassistant.ui.components.echoShapeClick
import com.aiassistant.ui.components.echoHazePanel
import com.aiassistant.ui.components.echoHazeSource
import com.aiassistant.ui.components.readableTextColorFor
import com.aiassistant.ui.components.rememberReadableBackdropColors
import com.aiassistant.ui.components.rememberEchoHazeState
import com.aiassistant.ui.components.rememberLazyListControlsVisible
import com.aiassistant.utils.AvatarManager
import com.aiassistant.utils.BackgroundImageManager
import com.aiassistant.utils.ChatPositionStore
import com.aiassistant.utils.ChatScrollAnchor
import com.aiassistant.utils.FavoriteStore
import com.aiassistant.utils.FileUtils
import com.aiassistant.utils.RoleplaySmartAnalyzer
import com.aiassistant.utils.RoleplaySmartParser
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aiassistant.domain.model.CharacterProfile
import com.aiassistant.domain.model.NarrativeMode
import com.aiassistant.domain.model.PlotAction
import com.aiassistant.domain.model.RoleplayScenario
import com.aiassistant.domain.model.RoleplaySession
import com.aiassistant.ui.components.EchoGlassCard
import com.aiassistant.ui.components.EchoPrimaryButton
import com.aiassistant.ui.components.EchoGlassButton
import com.aiassistant.ui.screens.roleplay.ConflictAction
import com.aiassistant.ui.theme.EchoTokens
import androidx.compose.runtime.produceState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.MutableTransitionState

internal fun chatModelMarkColorKey(rowKey: String, groupId: String?, variantIndex: Int = 1): String =
    groupId?.let { "chat_model_variant:$it:$variantIndex" } ?: rowKey

/** Survives the four bubble call sites, while historical variants keep independent final colors. */
internal class ChatModelMarkColorOwners {
    private val owners = mutableMapOf<String, ModelMarkColorMotion>()
    private var streamingRound: Any? = null
    private var streamingOwner: ModelMarkColorMotion? = null
    private var streamingKey: String? = null

    fun saved(key: String): ModelMarkColorMotion = owners.getOrPut(key) { ModelMarkColorMotion() }

    fun streaming(key: String, round: Any?, anchorReady: Boolean = true): ModelMarkColorMotion {
        if (streamingOwner == null || (round != null && round !== streamingRound)) {
            streamingRound = round
            streamingOwner = if (anchorReady) saved(key) else ModelMarkColorMotion()
        }
        // A new send initially has no user id. Bind only after its actual anchor exists, so
        // the previous turn's saved reply cannot share the new send's changing tint.
        if (round != null && anchorReady) {
            streamingKey = key
            owners[key] = streamingOwner!!
        }
        return streamingOwner!!
    }

    fun retain(savedKeys: Set<String>) {
        // Keep one pending handoff even when a connection-only pause has no streamed text.
        owners.keys.retainAll(savedKeys + listOfNotNull(streamingKey))
    }
}


internal const val CHAT_ERROR_BANNER_MIN_HEIGHT_DP = 140f
internal const val CHAT_ERROR_BANNER_MAX_HEIGHT_DP = 220f
internal const val CHAT_ERROR_CARD_BODY_MAX_HEIGHT_DP = 260
internal const val CHAT_LIVE_ERRORS_MAX_HEIGHT_DP = 180
internal const val CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP = 44

/** 对话页顶部悬浮报错窗口正文区最大高度：按屏幕高度比例自适应，并钳制在合理区间内，杜绝占满全屏。 */
internal fun computeChatErrorBannerBodyMaxHeightDp(viewportHeightDp: Float): Float =
    (viewportHeightDp * 0.28f).coerceIn(CHAT_ERROR_BANNER_MIN_HEIGHT_DP, CHAT_ERROR_BANNER_MAX_HEIGHT_DP)

/**
 * 计算对话页顶部悬浮区总避让高度：
 * - 工具栏显示且未开多标签：56dp 工具栏 + 12dp 纵向边距 = 68dp；
 * - 工具栏显示且开启多标签（与工具栏融为一体）：额外 1dp 分隔线 + 40dp 标签行 = 109dp；
 * - 隐藏工具栏与输入栏（无论是否独立显示标签栏，均占单行 40dp + 12dp 边距 = 52dp）；
 * - 若有报错横幅则额外累加 60dp。
 */
internal fun computeChatTopFloatingBarHeightDp(
    isBarsHidden: Boolean,
    hasMultipleTabs: Boolean,
    hasError: Boolean
): Float {
    val base = when {
        isBarsHidden -> 52f
        hasMultipleTabs -> 109f
        else -> 68f
    }
    return base + if (hasError) 60f else 0f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: Long,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (Long) -> Unit = {},
    onNavigateToRoleplayMemory: (Long) -> Unit = {},
    initialStorySection: String? = null,
    /** 从搜索结果进入时携带的命中消息 id：加载完成后滚动到该消息，0/null 表示普通打开。 */
    focusMessageId: Long? = null
) {
    val hostContext = LocalContext.current
    var tabState by rememberSaveable(conversationId, stateSaver = ChatTabBarStateSaver) {
        mutableStateOf(ChatTabBarState(primaryId = conversationId))
    }
    var isBarsHidden by rememberSaveable(conversationId) { mutableStateOf(false) }
    val repository = remember { AiAssistantApp.instance.repository }
    val allConversationsFlow = remember(repository) { repository.getAllConversations() }
    val hiddenConversationsFlow = remember(repository) { repository.getHiddenConversations() }
    val allConversationsState by allConversationsFlow.collectAsState(initial = null)
    val hiddenConversationsState by hiddenConversationsFlow.collectAsState(initial = null)
    val allConversations = allConversationsState.orEmpty()
    val hiddenConversations = hiddenConversationsState.orEmpty()
    val generatingIds by com.aiassistant.data.repository.ChatGenerationManager.generatingIds.collectAsState()
    LaunchedEffect(allConversationsState, hiddenConversationsState) {
        if (allConversationsState != null && hiddenConversationsState != null) {
            val listedIds = buildSet {
                allConversationsState!!.forEach { add(it.id) }
                hiddenConversationsState!!.forEach { add(it.id) }
            }
            val missingTabIds = tabState.tabIds.filter { it !in listedIds }
            val preservedPrivateOrLiveIds = if (missingTabIds.isNotEmpty()) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    missingTabIds.filter { id ->
                        runCatching { repository.getConversationById(id) != null }.getOrDefault(false)
                    }.toSet()
                }
            } else emptySet()
            tabState = ChatTabBarReducer.reconcileWithExistingIds(tabState, listedIds, preservedPrivateOrLiveIds)
        }
    }

    fun cleanupClosedTabIds(closedIds: Collection<Long>) {
        if (closedIds.isEmpty()) return
        AiAssistantApp.instance.applicationScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            closedIds.forEach { closedId ->
                runCatching {
                    val conv = repository.getConversationById(closedId)
                    if (conv != null && com.aiassistant.utils.HiddenConversationLock.isPrivateConversationTags(conv.tags)) {
                        repository.destroyPrivateConversation(closedId)
                    }
                }
            }
        }
    }

    val listStates = remember(conversationId) {
        mutableStateMapOf<Long, androidx.compose.foundation.lazy.LazyListState>()
    }
    val initializedScrollIds = remember(conversationId) {
        mutableStateMapOf<Long, Boolean>()
    }
    var showTabPickerDialog by remember { mutableStateOf(false) }
    var tabPickerTargetSlot by remember { mutableStateOf<Int?>(null) }

    val activeId = tabState.activeConversationId
    val activeListState = listStates.getOrPut(activeId) { androidx.compose.foundation.lazy.LazyListState() }
    val titleByConversationId = remember(allConversations, hiddenConversations) {
        buildMap {
            allConversations.forEach { put(it.id, it.title) }
            hiddenConversations.forEach { put(it.id, it.title) }
        }
    }
    val pickerHazeState = rememberEchoHazeState()

    fun openConversationInNewTab(targetId: Long) {
        val result = ChatTabBarReducer.openInNewTab(tabState, targetId, switchToTab = true)
        tabState = result.state
        if (result.replacedConversationId != null) {
            Toast.makeText(
                hostContext,
                "已达 $MAX_CHAT_TABS 个标签页上限，已替换未激活标签页并打开",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        key(activeId) {
            ChatScreenContent(
                conversationId = activeId,
                listState = activeListState,
                initialScrollCompleted = initializedScrollIds[activeId] == true,
                onInitialScrollCompleted = { initializedScrollIds[activeId] = true },
                tabState = tabState,
                titleByConversationId = titleByConversationId,
                generatingIds = generatingIds,
                isBarsHidden = isBarsHidden,
                onBarsHiddenChange = { isBarsHidden = it },
                onOpenTabPicker = { targetSlot ->
                    tabPickerTargetSlot = targetSlot
                    showTabPickerDialog = true
                },
                onSelectTab = { index ->
                    tabState = ChatTabBarReducer.selectTab(tabState, index)
                },
                onCloseTabBar = {
                    val closedIds = tabState.tabIds.filter { it != tabState.activeConversationId }
                    tabState = ChatTabBarReducer.closeTabBar(tabState)
                    cleanupClosedTabIds(closedIds)
                },
                onOpenInNewTab = { targetId ->
                    openConversationInNewTab(targetId)
                },
                onNavigateBack = onNavigateBack,
                onNavigateToChat = onNavigateToChat,
                onNavigateToRoleplayMemory = onNavigateToRoleplayMemory,
                initialStorySection = if (activeId == conversationId) initialStorySection else null,
                focusMessageId = if (activeId == conversationId) focusMessageId else null
            )
        }

        if (showTabPickerDialog) {
            BackHandler { showTabPickerDialog = false }
            ConversationTabPickerDialog(
                hazeState = pickerHazeState,
                conversations = allConversations,
                tabState = tabState,
                titleByConversationId = titleByConversationId,
                initialTargetSlot = tabPickerTargetSlot,
                generatingIds = generatingIds,
                onAddTab = { targetId ->
                    openConversationInNewTab(targetId)
                },
                onReplaceTab = { slotIndex, targetId ->
                    tabState = ChatTabBarReducer.replaceTab(
                        state = tabState,
                        slotIndex = slotIndex,
                        targetId = targetId,
                        switchToTab = true
                    )
                },
                onSelectTab = { index ->
                    tabState = ChatTabBarReducer.selectTab(tabState, index)
                },
                onCloseTab = { index ->
                    val closedId = tabState.tabIds.getOrNull(index)
                    val next = ChatTabBarReducer.closeTab(tabState, index)
                    if (next != tabState) {
                        tabState = next
                        if (closedId != null && closedId !in next.tabIds) {
                            cleanupClosedTabIds(listOf(closedId))
                        }
                    }
                },
                onCloseTabBar = {
                    val closedIds = tabState.tabIds.filter { it != tabState.activeConversationId }
                    tabState = ChatTabBarReducer.closeTabBar(tabState)
                    cleanupClosedTabIds(closedIds)
                },
                onDismiss = { showTabPickerDialog = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreenContent(
    conversationId: Long,
    listState: androidx.compose.foundation.lazy.LazyListState,
    initialScrollCompleted: Boolean,
    onInitialScrollCompleted: () -> Unit,
    tabState: ChatTabBarState,
    titleByConversationId: Map<Long, String>,
    generatingIds: Set<Long>,
    isBarsHidden: Boolean,
    onBarsHiddenChange: (Boolean) -> Unit,
    onOpenTabPicker: (Int?) -> Unit,
    onSelectTab: (Int) -> Unit,
    onCloseTabBar: () -> Unit,
    onOpenInNewTab: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (Long) -> Unit = {},
    onNavigateToRoleplayMemory: (Long) -> Unit = {},
    initialStorySection: String? = null,
    focusMessageId: Long? = null
) {
    val context = LocalContext.current
    val chatBackgroundBitmap = remember(context, BackgroundImageManager.revision) {
        BackgroundImageManager.getChatBackgroundBitmap(context)
    }
    val scope = rememberCoroutineScope()
    val viewModel: ChatViewModel = viewModel(
        key = "chat_$conversationId",
        factory = ChatViewModel.factory(conversationId)
    )
    val uiState by viewModel.uiState.collectAsState()
    val appearanceSettings = rememberChatPersonalizationSettings()
    val showStoryContext = (uiState.isRoleplay || appearanceSettings.applyReadingStyleToChats) &&
        appearanceSettings.storyReadingStyle == com.aiassistant.utils.EchoStoryReadingStyle.SPLIT
    val messages by viewModel.messages.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val creatingBranchMessageId by viewModel.creatingBranchMessageId.collectAsState()
    val isApplyingTimeline by viewModel.isApplyingTimeline.collectAsState()
    // 实时 Key 尝试报错明细：生成过程中无需手动暂停即可直接看到各次连接失败的具体原因
    val liveKeyErrors by viewModel.keyAttemptErrors.collectAsState()
    // 生成锚点（v2.6.5）：正在连接/输出的回复钉在触发本轮的用户消息之后，
    // 删除同一位置的其他回复（错误占位、旧 variant）不会移动其位置
    val generatingAnchor by viewModel.generatingAnchor.collectAsState()
    // P0-2① 合帧消费（R-1 红线）：流式 token 经 33ms 窗口合并（≈30fps 上限），
    // 杜绝逐 token 全屏重组；长度收缩（重置/重发清空）时立即发射，避免旧文本滞留。
    // StateFlow conflate 特性天然丢弃中间态，无积压风险。
    var currentResponse by remember(viewModel) { mutableStateOf("") }
    LaunchedEffect(viewModel) {
        viewModel.currentResponse.collect { full ->
            // Keep the final frame until Room publishes the saved reply, so its row never disappears.
            if (full.isNotEmpty() || viewModel.isGenerating.value) currentResponse = full
            kotlinx.coroutines.delay(com.aiassistant.ui.theme.EchoMotion.Typewriter.frameBudgetMs)
        }
    }
    // 与 currentResponse 同一合帧策略，思考块流式同样 30fps 上限
    var currentThinking by remember(viewModel) { mutableStateOf("") }
    LaunchedEffect(viewModel) {
        viewModel.currentThinking.collect { full ->
            if (full.isNotEmpty() || viewModel.isGenerating.value) currentThinking = full
            kotlinx.coroutines.delay(com.aiassistant.ui.theme.EchoMotion.Typewriter.frameBudgetMs)
        }
    }
    val error by viewModel.error.collectAsState()
    // 失败落库计数：报错气泡落库后按发送贴底同一机制跟随，见下方 errorScrollRequest effect。
    val errorScrollRequest by viewModel.errorScrollRequest.collectAsState()
    val availableModelOptions by viewModel.availableModelOptions.collectAsState()
    val currentModel by viewModel.currentModel.collectAsState()
    val currentModelOption by viewModel.currentModelOption.collectAsState()
    val tempSettings by viewModel.tempSettings.collectAsState()
    val contextUsage by viewModel.contextUsage.collectAsState()
    val promptCacheSnapshot by viewModel.promptCacheSnapshot.collectAsState()
    val lastWorldBookResult by viewModel.lastWorldBookResult.collectAsState()
    val storyChapters by viewModel.storyChapters.collectAsState()
    val foreshadowings by viewModel.foreshadowings.collectAsState()
    val regexRules by viewModel.regexRules.collectAsState()
    val oocCheckResult by viewModel.oocCheckResult.collectAsState()
    val isRunningOocCheck by viewModel.isRunningOocCheck.collectAsState()
    val chatVars by viewModel.chatVars.collectAsState()
    val isAnalyzingBook by viewModel.isAnalyzingBook.collectAsState()
    val bookAnalysisProgress by viewModel.bookAnalysisProgress.collectAsState()
    val messageModelMap by viewModel.messageModelMap.collectAsState()
    val pendingMemoryCandidate by viewModel.pendingMemoryCandidate.collectAsState()
    val pendingContextFallbackPrompt by viewModel.pendingContextFallbackPrompt.collectAsState()
    val pendingReplyDirection by viewModel.pendingReplyDirection.collectAsState()
    var replyDirectionDismissed by remember(pendingReplyDirection) { mutableStateOf(false) }
    val reconnectStatus by viewModel.reconnectStatus.collectAsState()

    val hazeState = rememberEchoHazeState()
    val readableBackdrops = rememberReadableBackdropColors(chatBackgroundBitmap)
    // 只有用户手指拖动才算“接管滚动”；程序化 scrollToItem 也会短暂置 isScrollInProgress。
    val isListDragging by listState.interactionSource.collectIsDraggedAsState()
    val scrollControlsVisibilityState = rememberLazyListControlsVisible(listState)
    val showScrollControls by scrollControlsVisibilityState
    val clipboardManager = LocalClipboardManager.current
    val promptTemplates by viewModel.promptTemplates.collectAsState()
    val translatingMessageIds by viewModel.translatingMessageIds.collectAsState()
    val sessionMemories by viewModel.sessionMemories.collectAsState()
    val timelineNodes by viewModel.timelineNodes.collectAsState()
    val isReconcilingTimeline by viewModel.isReconcilingTimeline.collectAsState()
    val timelineReconcileProgress by viewModel.timelineReconcileProgress.collectAsState()
    val timelineReconcileResult by viewModel.timelineReconcileResult.collectAsState()
    val showTimelineReconcileDialog by viewModel.showTimelineReconcileDialog.collectAsState()
    val settingApplyNotice by viewModel.settingApplyNotice.collectAsState()
    val timelineApplyError by viewModel.timelineApplyError.collectAsState()
    val proposedSettingApplyError by viewModel.proposedSettingApplyError.collectAsState()
    val pendingTimelineBasisConflict by viewModel.pendingTimelineBasisConflict.collectAsState()
    val pendingTimelineProposal by viewModel.pendingTimelineProposal.collectAsState()
    val timelineExtractionCount by viewModel.timelineExtractionCount.collectAsState()
    val liveReconcileDraft by viewModel.liveReconcileDraft.collectAsState()
    val timelineCheckpoint by viewModel.timelineCheckpoint.collectAsState()

    val roleplayRepo = remember { com.aiassistant.AiAssistantApp.instance.roleplayRepository }
    val allCharactersFlow = remember(roleplayRepo) { roleplayRepo.getAllCharacters() }
    val allScenariosFlow = remember(roleplayRepo) { roleplayRepo.getAllScenarios() }
    val allAvailableCharacters by allCharactersFlow.collectAsState(initial = emptyList())
    val allAvailableScenarios by allScenariosFlow.collectAsState(initial = emptyList())

    var inputText by remember(conversationId) { mutableStateOf(ChatViewModel.getDraft(conversationId)) }
    var activeQuotedText by remember { mutableStateOf<String?>(null) }
    var messagePendingDelete by remember { mutableStateOf<Message?>(null) }
    var showRenameDialog by remember(conversationId) { mutableStateOf(false) }
    var renameText by remember(conversationId) { mutableStateOf("") }
    var renameTargetId by remember(conversationId) { mutableStateOf(conversationId) }
    var isRenaming by remember(conversationId) { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showConvertToRoleplayDialog by remember { mutableStateOf(false) }
    var showContextUsageDialog by remember { mutableStateOf(false) }
    var showRollingSummaryDialog by remember { mutableStateOf(false) }
    var showStoryManagerDialog by rememberSaveable(conversationId) { mutableStateOf(initialStorySection != null) }
    var storyManagerTargetSection by rememberSaveable(conversationId) { mutableStateOf(initialStorySection ?: "writing") }
    var showStorySmartAnalyzeDialog by remember { mutableStateOf(false) }
    var showPlotActionDialog by remember { mutableStateOf(false) }
    var showDirectorNoteQuickDialog by remember { mutableStateOf(false) }
    var showWorldBookInspectorDialog by remember { mutableStateOf(false) }
    var refiningTargetMessage by remember { mutableStateOf<Pair<Message, com.aiassistant.domain.model.InPlaceRefinePreset?>?>(null) }
    var showThinkingPopover by remember { mutableStateOf(false) }
    var selectedAttachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var isProcessingAttachments by remember { mutableStateOf(false) }
    var attachmentStatus by remember { mutableStateOf<String?>(null) }
    var previewingAttachment by remember { mutableStateOf<Attachment?>(null) }
    var modelAvatarRevision by remember { mutableIntStateOf(0) }
    var pendingEditSource by remember { mutableStateOf<Message?>(null) }
    var preserveScrollForBranchGeneration by remember { mutableStateOf(false) }
    var streamingBranchGroupId by remember(viewModel) { mutableStateOf(activeStreamingBranchGroupId(conversationId)) }
    var autoFollowOutput by remember { mutableStateOf(true) }
    var branchSuccessDialog by remember { mutableStateOf<BranchSuccessDialogState?>(null) }
    val messageQueue by viewModel.messageQueue.collectAsState()
    val isQueuePaused by viewModel.isQueuePaused.collectAsState()
    var editingQueueItem by remember { mutableStateOf<QueuedMessage?>(null) }
    var editingAssistantMessage by remember { mutableStateOf<Message?>(null) }
    // v2.7.2 需求 1：TextFieldValue 承载光标位置，「跳转末尾」按钮据此把光标锁定到文字末尾
    var editingAssistantContent by remember { mutableStateOf(TextFieldValue("")) }
    // 用户消息“仅编辑”：只改显示内容，不重新发送、不重新生成
    var editingUserMessage by remember { mutableStateOf<Message?>(null) }
    var editingUserContent by remember { mutableStateOf(TextFieldValue("")) }

    var lastStreamScrollAt by remember { mutableLongStateOf(0L) }
    val variantSelections = remember { mutableStateMapOf<String, Int>() }
    val variantSelectionSnapshot = variantSelections.toMap()
    val displayMessages = remember(messages, variantSelectionSnapshot) {
        buildDisplayMessages(messages, variantSelectionSnapshot)
    }
    // 收藏：气泡星标、对话设置收藏页签与设置页共用同一份本地记录
    val favoriteMessages by FavoriteStore.favorites.collectAsState()
    LaunchedEffect(Unit) { FavoriteStore.ensureLoaded(context) }
    val favoriteIdsInConversation = remember(favoriteMessages, conversationId) {
        favoriteMessages.asSequence()
            .filter { it.conversationId == conversationId }
            .map { it.messageId }
            .toSet()
    }
    // 删除消息后的列表锚点：按 key 精确恢复可见行，替代按索引 -1 的粗略补偿
    var pendingDeleteAnchor by remember(conversationId) { mutableStateOf<ChatListAnchor?>(null) }
    // 搜索命中定位：pending 在完成滚动后清空，避免后续消息更新再次触发滚动。
    var pendingFocusMessageId by remember(conversationId, focusMessageId) {
        mutableStateOf(focusMessageId)
    }
    // 普通发送后显式贴底：用户消息落库与等待气泡插入都有延迟，只靠 isGenerating 首帧滚动会漏掉。
    var sendScrollRequest by remember(conversationId) { mutableIntStateOf(0) }
    val replyRowKeys = remember(displayMessages, generatingAnchor) {
        chatReplyRowKeys(displayMessages, generatingAnchor?.userMessageId, generatingAnchor?.userGroupId)
    }
    val modelMarkColorOwners = remember(conversationId) { ChatModelMarkColorOwners() }
    val modelMarkColorKeys = remember(messages, displayMessages, replyRowKeys) {
        val displayedKeys = displayMessages.mapIndexed { index, item ->
            item.message.id to replyRowKeys.messageKeys[index]
        }.toMap()
        messages.filter { it.role == "assistant" }.map { message ->
            chatModelMarkColorKey(displayedKeys[message.id] ?: "chat_message:${message.id}",
                message.variantGroupId, message.variantIndex)
        }.toSet()
    }
    SideEffect { modelMarkColorOwners.retain(modelMarkColorKeys) }
    val colorSession = if (isGenerating) com.aiassistant.data.repository.ChatGenerationManager.getSession(conversationId) else null
    val streamingMarkColorOwner = if (isGenerating || currentResponse.isNotEmpty() || currentThinking.isNotEmpty()) {
        modelMarkColorOwners.streaming(
            chatModelMarkColorKey(replyRowKeys.streamingKey, colorSession?.assistantVariantGroupId,
                colorSession?.assistantVariantIndex ?: 1), colorSession,
            anchorReady = colorSession?.anchorUserMessageId != null || colorSession?.assistantVariantGroupId != null)
    } else null
    LaunchedEffect(isGenerating, generatingAnchor, replyRowKeys.hasPersistedReply) {
        if (isGenerating) {
            // A new round can start while the source flows are already empty (no new empty emission).
            currentResponse = viewModel.currentResponse.value
            currentThinking = viewModel.currentThinking.value
        } else {
            // Normal persistence replaces this row immediately. Bound the handoff if saving failed
            // or the source was deleted, so an ended round cannot leave a permanent live bubble.
            if (!replyRowKeys.hasPersistedReply) kotlinx.coroutines.delay(1500)
            currentResponse = ""
            currentThinking = ""
        }
    }
    val chatNavItems = remember(displayMessages) {
        buildChatAnchorItems(displayMessages)
    }
    val chatSearchItems = remember(displayMessages) {
        buildChatSearchAnchorItems(displayMessages)
    }

    DisposableEffect(conversationId) {
        onDispose {
            ChatViewModel.saveDraft(conversationId, inputText)
        }
    }

    BackHandler {
        when {
            // N-1：子弹窗优先关闭，避免弹窗未关时返回键直接退出会话
            showRenameDialog -> showRenameDialog = false
            showSettingsDialog -> showSettingsDialog = false
            showConvertToRoleplayDialog -> showConvertToRoleplayDialog = false
            showContextUsageDialog -> showContextUsageDialog = false
            showRollingSummaryDialog -> showRollingSummaryDialog = false
            showStoryManagerDialog -> showStoryManagerDialog = false
            showStorySmartAnalyzeDialog -> showStorySmartAnalyzeDialog = false
            showPlotActionDialog -> showPlotActionDialog = false
            isBarsHidden -> {
                onBarsHiddenChange(false)
            }
            showThinkingPopover -> {
                showThinkingPopover = false
            }
            else -> {
                viewModel.leaveConversation(onNavigateBack)
            }
        }
    }

    fun addAttachments(uris: List<Uri>) {
        if (uris.isEmpty() || isProcessingAttachments) return
        scope.launch {
            isProcessingAttachments = true
            attachmentStatus = "正在处理附件..."
            val modelName = currentModel ?: uiState.modelName
            val supportsImageOverride = currentModelOption?.capability?.imageSupportOverride()
            val newAttachments = mutableListOf<Attachment>()
            var totalBytes = selectedAttachments.sumOf { it.size.coerceAtLeast(0L) }
            val maxTotalBytes = 100L * 1024 * 1024
            try {
                require(selectedAttachments.size + uris.size <= 8) { "每次最多添加 8 个附件" }
                uris.forEach { uri ->
                    val prepared = FileUtils.prepareAttachment(
                        context = context,
                        uri = uri,
                        modelName = modelName,
                        supportsImageInputOverride = supportsImageOverride,
                        onProgress = { progress ->
                            scope.launch { attachmentStatus = progress }
                        }
                    ) ?: error("附件读取失败或超过单文件大小限制")
                    totalBytes += prepared.size.coerceAtLeast(0L)
                    require(totalBytes <= maxTotalBytes) { "单次附件总大小不能超过 100 MB，请减少附件数量" }
                    newAttachments.add(prepared)
                }
                selectedAttachments = selectedAttachments + newAttachments
                attachmentStatus = when {
                    newAttachments.isEmpty() -> "附件处理失败"
                    newAttachments.any { it.processingNote?.contains("不支持视觉") == true } -> "当前模型不支持图片识别，请切换视觉模型"
                    newAttachments.any { it.processingNote?.contains("请切换视觉模型") == true } -> "检测到扫描版 PDF，请切换视觉模型以识别页面内容"
                    else -> "已添加 ${newAttachments.size} 个附件"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                attachmentStatus = e.message ?: "附件处理失败"
            } finally {
                isProcessingAttachments = false
            }
        }
    }

    // 通用文件选择器（支持所有类型）
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        addAttachments(uris)
    }

    // 图片选择器
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        addAttachments(uris)
    }

    val bottomFollowTolerancePx = with(LocalDensity.current) { 12.dp.roundToPx() }
    var programmaticScrollCount by remember(listState) { mutableIntStateOf(0) }
    suspend fun runProgrammaticScroll(block: suspend () -> Unit) {
        programmaticScrollCount++
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            // MutatorMutex 中断（如用户手指介入或并发滚动）只取消本次滚动，不终止外层跟随协程。
            if (!currentCoroutineContext().isActive) throw e
        } finally {
            programmaticScrollCount = (programmaticScrollCount - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(listState, bottomFollowTolerancePx) {
        var sawUserScroll = false
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
            val atBottom = isAtMeasuredBottom(
                totalItemsCount = layoutInfo.totalItemsCount,
                lastVisibleIndex = lastVisible?.index,
                lastVisibleOffset = lastVisible?.offset ?: 0,
                lastVisibleSize = lastVisible?.size ?: 0,
                viewportEndOffset = layoutInfo.viewportEndOffset,
                afterContentPadding = layoutInfo.afterContentPadding,
                canScrollForward = listState.canScrollForward,
                tolerancePx = bottomFollowTolerancePx
            )
            AutoFollowScrollSnapshot(
                isDragging = isListDragging,
                isScrolling = listState.isScrollInProgress,
                isProgrammaticScroll = programmaticScrollCount > 0,
                atBottom = atBottom
            )
        }.collect { state ->
            val next = reduceAutoFollowOnScrollState(
                currentAutoFollow = autoFollowOutput,
                sawUserScroll = sawUserScroll,
                isDragging = state.isDragging,
                isScrolling = state.isScrolling,
                isProgrammaticScroll = state.isProgrammaticScroll,
                atBottom = state.atBottom
            )
            sawUserScroll = next.sawUserScroll
            autoFollowOutput = next.autoFollowOutput
        }
    }

    var hasInitialScrolledToBottom by remember(conversationId) { mutableStateOf(initialScrollCompleted) }
    // 搜索命中定位必须在“初始滚底”之前声明：先占住 hasInitialScrolledToBottom，
    // 否则打开长对话时两个 effect 会先滚到底再跳回命中位置，出现明显闪跳。
    LaunchedEffect(pendingFocusMessageId, displayMessages) {
        val targetId = pendingFocusMessageId ?: return@LaunchedEffect
        if (messages.isEmpty()) return@LaunchedEffect
        val target = messages.firstOrNull { it.id == targetId }
        if (target == null) {
            // 消息可能在搜索/收藏后被删除；放弃定位并回到正常的初始滚底。
            pendingFocusMessageId = null
            Toast.makeText(context, "该消息已不存在", Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }
        // 命中消息可能属于未选中的变体：先切换变体，displayMessages 重建后本 effect 会再次进入。
        val groupId = target.variantGroupId
        if (!groupId.isNullOrBlank() && variantSelections[groupId] != target.variantIndex) {
            variantSelections[groupId] = target.variantIndex
            pairedVariantGroupId(groupId)?.let { paired ->
                if (messages.any { it.variantGroupId == paired }) {
                    variantSelections[paired] = target.variantIndex
                }
            }
            return@LaunchedEffect
        }
        val index = displayMessages.indexOfFirst { it.message.id == targetId }
        if (index < 0) {
            pendingFocusMessageId = null
            return@LaunchedEffect
        }
        hasInitialScrolledToBottom = true
        onInitialScrollCompleted()
        autoFollowOutput = false
        androidx.compose.runtime.withFrameNanos { }
        try {
            runProgrammaticScroll { listState.scrollToItem(index) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return@LaunchedEffect
        }
        pendingFocusMessageId = null
        Toast.makeText(context, "已定位到搜索命中的消息", Toast.LENGTH_SHORT).show()
    }
    LaunchedEffect(conversationId, displayMessages.size) {
        if (!hasInitialScrolledToBottom && displayMessages.isNotEmpty()) {
            hasInitialScrolledToBottom = true
            onInitialScrollCompleted()
            androidx.compose.runtime.withFrameNanos { }
            // 上一次阅读位置：搜索命中/收藏跳转优先，其次恢复上次停下的位置，最后才贴底。
            val saved = if (pendingFocusMessageId == null) {
                ChatPositionStore.load(context, conversationId)
            } else null
            val savedIndex = saved?.let { anchor ->
                displayMessages.indexOfFirst { item ->
                    (anchor.groupId != null && item.groupId == anchor.groupId) ||
                        item.message.id == anchor.messageId
                }
            } ?: -1
            if (savedIndex >= 0) {
                autoFollowOutput = false
                runProgrammaticScroll { listState.scrollToItem(savedIndex, saved?.offset ?: 0) }
            } else {
                runProgrammaticScroll { listState.followMeasuredBottom() }
            }
        }
    }

    // 阅读位置：用户停止滚动时保存；页面销毁时再兜底保存一次。
    // 停在底部时清除记录，下一次打开仍从最新消息开始。
    // 协程与 onDispose 捕获的是启动时的列表快照，必须经 rememberUpdatedState 读取最新值。
    val latestDisplayMessagesForPosition by rememberUpdatedState(displayMessages)
    fun saveReadingPosition() {
        val items = latestDisplayMessagesForPosition
        if (items.isEmpty() || listState.layoutInfo.visibleItemsInfo.isEmpty()) return
        if (!listState.canScrollForward) {
            ChatPositionStore.clear(context, conversationId)
            return
        }
        val index = listState.firstVisibleItemIndex
        val item = items.getOrNull(index) ?: return
        ChatPositionStore.save(
            context,
            conversationId,
            ChatScrollAnchor(
                groupId = item.groupId,
                messageId = item.message.id,
                offset = listState.firstVisibleItemScrollOffset
            )
        )
    }
    LaunchedEffect(conversationId) {
        // 跳过订阅起始帧的“未滚动”状态，只有真正滚动停止后才记录阅读位置，
        // 避免初始组合时把恢复前的 0 位置写回存储。
        var firstEmission = true
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (firstEmission) {
                firstEmission = false
                return@collect
            }
            if (!scrolling) saveReadingPosition()
        }
    }
    DisposableEffect(conversationId) {
        onDispose { saveReadingPosition() }
    }

    // 删除消息后的视口恢复：等新列表完成一次组合，再按删除前捕获的行 key 找回位置。
    LaunchedEffect(displayMessages) {
        val anchor = pendingDeleteAnchor ?: return@LaunchedEffect
        pendingDeleteAnchor = null
        val targetIndex = resolveChatListAnchor(replyRowKeys.messageKeys, anchor.key)
        if (targetIndex >= 0) {
            androidx.compose.runtime.withFrameNanos { }
            runProgrammaticScroll {
                runCatching { listState.scrollToItem(targetIndex, anchor.offset) }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            }
        }
    }

    // 发送后贴底：分几个时间点跟随，覆盖用户消息落库、等待气泡测量与键盘收起动画（约 300ms）。
    // 任一采样点已贴底时不会产生位移；用户一旦开始手动滚动就立即让出控制，不在后台抢滚动位置。
    LaunchedEffect(sendScrollRequest) {
        if (sendScrollRequest <= 0) return@LaunchedEffect
        autoFollowOutput = true
        repeat(7) { attempt ->
            if (attempt > 0) {
                kotlinx.coroutines.delay(if (attempt <= 3) 90L else 180L)
                if (!autoFollowOutput || isListDragging) return@LaunchedEffect
            }
            androidx.compose.runtime.withFrameNanos { }
            if (!autoFollowOutput || isListDragging) return@LaunchedEffect
            runProgrammaticScroll { listState.followMeasuredBottom() }
        }
    }

    // 失败收尾贴底（v2.8.32）：失败 / 中断的报错气泡通常比流式气泡高得多，
    // 落库替换流式气泡后同样需要把页面推到最新内容，否则用户只能看到报错的上半截。
    // 与发送贴底同一机制：多点采样覆盖落库、测量与键盘动画，用户一旦拖动立即让出。
    LaunchedEffect(errorScrollRequest) {
        if (errorScrollRequest <= 0) return@LaunchedEffect
        repeat(6) { attempt ->
            if (!shouldFollowFailedReply(autoFollowOutput, isListDragging)) return@LaunchedEffect
            if (attempt > 0) kotlinx.coroutines.delay(if (attempt <= 2) 90L else 180L)
            androidx.compose.runtime.withFrameNanos { }
            if (!shouldFollowFailedReply(autoFollowOutput, isListDragging)) return@LaunchedEffect
            runProgrammaticScroll { listState.followMeasuredBottom() }
        }
    }

    // Room 写入 assistant 回复时不要再根据 messages 变化移动页面：只有上面这条
    // “本轮以失败收尾”的显式信号才跟随，成功回复落库只更新当前视口，
    // 因而不会在生成结束时把阅读位置拉回新回复的开头。

    var lastStreamScrollTime by remember { mutableLongStateOf(0L) }
    // v2.7.3 流畅度：原先以 (currentResponse.length, currentThinking.length, isGenerating) 为 key 的
    // LaunchedEffect 在 ChatScreen 顶层组合作用域读取每 token 变化的流式 state，导致整个聊天页
    // 组合体（含 Scaffold、全部对话框分支与 remember）以每 token 一帧的频率全量重组。
    // 改为 LaunchedEffect(isGenerating) + snapshotFlow 在协程内读取长度：组合期零读取，
    // 70ms 节流与钉底条件保持原样；通过 conflate + 延迟补齐尾帧，避免节流窗口丢弃最后一次增量。
    // v2.8.32：采样信号补上状态胶囊文案与实时 Key 报错明细——请求失败时正文可能为空，
    // 气泡仍会因报错文案长高，旧实现只比较正文长度，这类报错完全不会跟随页面。
    LaunchedEffect(isGenerating) {
        if (!isGenerating) return@LaunchedEffect
        snapshotFlow {
            chatFollowSignal(currentResponse, currentThinking, reconnectStatus, liveKeyErrors)
        }.conflate().collect {
            val elapsed = System.currentTimeMillis() - lastStreamScrollTime
            if (elapsed < 70L) {
                kotlinx.coroutines.delay(70L - elapsed)
            }
            if (preserveScrollForBranchGeneration || !autoFollowOutput || isListDragging ||
                (listState.isScrollInProgress && programmaticScrollCount == 0)
            ) {
                return@collect
            }
            if (listState.layoutInfo.totalItemsCount <= 0) return@collect
            androidx.compose.runtime.withFrameNanos { }
            if (preserveScrollForBranchGeneration || !autoFollowOutput || isListDragging ||
                (listState.isScrollInProgress && programmaticScrollCount == 0)
            ) {
                return@collect
            }
            lastStreamScrollTime = System.currentTimeMillis()
            runProgrammaticScroll { listState.followMeasuredBottom() }
        }
    }

    // 生成开始：恢复流式宿主分支，并在等待气泡完成测量后做一次贴底。
    // 不要监听自己的滚动/布局再回灌 scrollToItem，那会形成过冲与回弹。
    LaunchedEffect(isGenerating) {
        if (!isGenerating) {
            streamingBranchGroupId = null
            return@LaunchedEffect
        }
        streamingBranchGroupId = activeStreamingBranchGroupId(conversationId) ?: streamingBranchGroupId
        androidx.compose.runtime.withFrameNanos { }
        if (autoFollowOutput && !preserveScrollForBranchGeneration && !isListDragging &&
            (!listState.isScrollInProgress || programmaticScrollCount > 0)
        ) {
            runProgrammaticScroll { listState.followMeasuredBottom() }
        }
    }

    // 审核 A3：落定信号接线——生成结束后捕获最新落库的 assistant 消息 id，
    // 对应持久化气泡以 settleSignal 入场播放收尾序列（光标淡出+落定脉冲）；
    // 1.6s 后撤销信号（防滚动回看重播）
    var settledMessageId by remember { mutableStateOf(0L) }
    val wasGeneratingForSettle = remember { mutableStateOf(isGenerating) }
    var settleBaseline by remember(conversationId) { mutableStateOf(emptyMap<Long, String>()) }
    var settleVariantGroupId by remember(conversationId) { mutableStateOf<String?>(null) }
    val latestMessagesForSettle by rememberUpdatedState(messages)
    LaunchedEffect(isGenerating) {
        if (isGenerating) {
            settledMessageId = 0L
            settleBaseline = messages.filter { it.role == "assistant" && it.id > 0L }
                .associate { it.id to it.content }
            settleVariantGroupId = activeStreamingBranchGroupId(conversationId) ?: streamingBranchGroupId
        } else if (wasGeneratingForSettle.value) {
            wasGeneratingForSettle.value = false
            kotlinx.coroutines.delay(150) // 等待落库消息经 Room 流回 UI
            val completedId = settledModelMarkMessageId(settleBaseline, latestMessagesForSettle, settleVariantGroupId)
            if (completedId > 0L) {
                settledMessageId = completedId
                kotlinx.coroutines.delay(1600)
                settledMessageId = 0L
            }
        }
        wasGeneratingForSettle.value = isGenerating
    }

    LaunchedEffect(conversationId) {
        streamingBranchGroupId = activeStreamingBranchGroupId(conversationId)
        pendingEditSource = null
        previewingAttachment = null
    }

    val systemClipboard = LocalClipboardManager.current
    val inAppClipboard = remember(systemClipboard) {
        com.aiassistant.ui.components.InAppSelectionClipboardManager(systemClipboard)
    }
    val textToolbar = remember { EchoTextToolbar() }
    CompositionLocalProvider(
        LocalTextToolbar provides textToolbar,
        LocalClipboardManager provides inAppClipboard
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 全屏背景与全屏毛玻璃源 (涵盖从顶到底全部区域，包括 bottomBar 与 topBar 背后)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.background)
                    .echoPaperTexture(pageRuling = true)
                    .echoHazeSource(hazeState)
            ) {
                chatBackgroundBitmap?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            // 平板 / 模拟器：消息列与输入栏共用同一内容列，避免整行拉伸
            val chatGutter = echoContentInset(base = 12.dp, maxContentWidth = 900.dp)
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {},
        bottomBar = {
            ChatReviewInputLayout(
                review = {
                val hasPendingReview = pendingMemoryCandidate != null || pendingTimelineProposal != null
                ChatReviewPanelStack(
                    pendingReview = {
                    if (hasPendingReview) {
                        key(conversationId) {
                            ChatPendingReviewPanels(
                                memory = pendingMemoryCandidate,
                                timeline = pendingTimelineProposal,
                                onDismissMemory = { viewModel.dismissPendingMemory() },
                                onAcceptMemory = { scope, content -> viewModel.acceptPendingMemory(scope, content) },
                                onDismissTimeline = { viewModel.dismissTimelineProposal(it) },
                                onApplyTimeline = { viewModel.applyTimelineProposal(it) },
                                onReExtractTimeline = { viewModel.reExtractTimelineProposal(it) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    },
                    status = {
                    // 进度、通知和排队消息单独滚动，不改变候选正文的位置。
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = if (hasPendingReview) 112.dp else 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // 需求 4：时间线实时梳理进度卡片（实时可见已梳理事件数、随时查看与暂停/保存）
                        AnimatedVisibility(
                            visible = isReconcilingTimeline,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            EchoGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                                shape = EchoGlassPagePanelShape
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "时间线正在全量梳理...",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                            )
                                            Text(
                                                text = timelineReconcileProgress ?: "已梳理 ${liveReconcileDraft?.events?.size ?: 0} 条事件",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { viewModel.openLiveDraftForReview() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("实时查看", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = { viewModel.cancelTimelineReconciliation() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("暂停/保存", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        if (timelineExtractionCount > 0) {
                            Text("正在提取本轮时间线与设定…", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp))
                        }

                        // 需求 6：模型回复时排队消息悬浮卡片 (UI 严格按照 media_1789390149204.png 设计落地)
                        AnimatedVisibility(
                            visible = messageQueue.isNotEmpty(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            MessageQueueCard(
                                queue = messageQueue,
                                isPaused = isQueuePaused,
                                onTogglePause = { viewModel.toggleQueuePause() },
                                onRecall = { id ->
                                    val recalled = viewModel.recallQueuedMessage(id)
                                    if (recalled != null) {
                                        inputText = if (inputText.isBlank()) recalled.content else "$inputText\n${recalled.content}"
                                        if (recalled.attachments.isNotEmpty()) {
                                            selectedAttachments = selectedAttachments + recalled.attachments
                                        }
                                    }
                                },
                                onEdit = { msg -> editingQueueItem = msg },
                                onRemove = { id -> viewModel.removeQueuedMessage(id) },
                                onMove = { from, to -> viewModel.moveQueuedMessage(from, to) }
                            )
                        }

                    }
                    }
                )
                },
                input = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.isRoleplay && appearanceSettings.showStoryStudioHud && !isBarsHidden) {
                        val totalWords = remember(displayMessages) {
                            displayMessages.filter { it.message.role == "assistant" }.sumOf { it.message.content.length }
                        }
                        val hudStudioState = remember(
                            storyChapters, uiState.roleplaySession, foreshadowings, regexRules,
                            chatVars, lastWorldBookResult, oocCheckResult, isRunningOocCheck,
                            isAnalyzingBook, bookAnalysisProgress, totalWords
                        ) {
                            com.aiassistant.ui.screens.chat.story.StoryStudioState(
                                chapters = storyChapters,
                                activeChapterId = uiState.roleplaySession?.activeChapterId,
                                foreshadowings = foreshadowings,
                                regexRules = regexRules,
                                chatVars = chatVars,
                                lastWorldBookResult = lastWorldBookResult,
                                oocCheckResult = oocCheckResult,
                                isRunningOocCheck = isRunningOocCheck,
                                styleDnaProfile = com.aiassistant.domain.model.StyleDnaProfile.fromJson(uiState.roleplaySession?.styleDnaJson),
                                prosePriorityMode = com.aiassistant.domain.model.ProsePriorityMode.fromCode(uiState.roleplaySession?.prosePriorityMode),
                                isAnalyzingBook = isAnalyzingBook,
                                bookAnalysisProgress = bookAnalysisProgress,
                                totalStoryWordCount = totalWords
                            )
                        }
                        com.aiassistant.ui.screens.chat.story.StoryStudioHudStrip(
                            studioState = hudStudioState,
                            directorNote = tempSettings.directorNote,
                            activeModeChips = tempSettings.activeModeChips,
                            onOpenChapters = {
                                storyManagerTargetSection = "chapters"
                                showStoryManagerDialog = true
                            },
                            onOpenDirectorQuick = { showDirectorNoteQuickDialog = true },
                            onOpenWritingStudio = {
                                storyManagerTargetSection = "writing"
                                showStoryManagerDialog = true
                            },
                            onRunOocCheck = {
                                Toast.makeText(context, "正在进行设定一致性审校…", Toast.LENGTH_SHORT).show()
                                viewModel.runOocConsistencyCheck()
                            },
                            onOpenWorldBookInspector = {
                                viewModel.refreshDiagnosticsNow()
                                showWorldBookInspectorDialog = true
                            }
                        )
                    } else if (!uiState.isRoleplay && appearanceSettings.ordinaryChatToneToolsEnabled && !isBarsHidden) {
                        val chipCount = tempSettings.activeModeChips.orEmpty().split(",").count { it.isNotBlank() }
                        val activeTone = tempSettings.directorNote.isNotBlank() || chipCount > 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (activeTone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f),
                                modifier = Modifier.echoShapeClick(RoundedCornerShape(999.dp)) {
                                    showDirectorNoteQuickDialog = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MovieFilter,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = if (activeTone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = when {
                                            tempSettings.directorNote.isNotBlank() && chipCount > 0 -> "导演便签 · ${chipCount}项风格"
                                            tempSettings.directorNote.isNotBlank() -> "导演便签已启用"
                                            chipCount > 0 -> "快捷风格 · ${chipCount}项"
                                            else -> "导演便签 / 快捷风格"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeTone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                // IME session, selection and editor scroll belong to this conversation only.
                key(conversationId) {
                ChatInputBar(
                    hazeState = hazeState,
                    inputText = inputText,
                    onInputChange = {
                        inputText = it
                        ChatViewModel.saveDraft(conversationId, it)
                    },
                    quotedText = activeQuotedText,
                    onClearQuote = { activeQuotedText = null },
                    onSend = {
                        val trimmedInput = inputText.trim()
                        val hasContent = trimmedInput.isNotBlank() || selectedAttachments.isNotEmpty() || !activeQuotedText.isNullOrBlank()
                        if (hasContent && !isProcessingAttachments) {
                            val finalPrompt = if (!activeQuotedText.isNullOrBlank()) {
                                val quoteBlock = activeQuotedText!!.trim().lines().joinToString("\n") { "> $it" }
                                if (trimmedInput.isNotBlank()) {
                                    "$quoteBlock\n\n针对以上内容：\n$trimmedInput"
                                } else {
                                    "$quoteBlock\n\n针对以上内容："
                                }
                            } else {
                                inputText
                            }
                            val editSource = pendingEditSource
                            val sendAccepted = if (editSource != null) {
                                preserveScrollForBranchGeneration = true
                                val targetAssistantGroupId = editSource.variantGroupId
                                    ?.let { pairedVariantGroupId(it) }
                                    ?: "turn_${editSource.id}_assistant"
                                streamingBranchGroupId = targetAssistantGroupId
                                val userGroupId = editSource.variantGroupId ?: "turn_${editSource.id}_user"
                                val targetIndex = displayMessages.indexOfFirst {
                                    it.message.id == editSource.id || it.groupId == userGroupId
                                }
                                if (targetIndex >= 0) {
                                    scope.launch {
                                        try {
                                            listState.animateScrollToItem(targetIndex)
                                        } catch (_: Exception) {}
                                    }
                                }
                                viewModel.sendEditedMessage(editSource, finalPrompt, selectedAttachments)
                            } else {
                                preserveScrollForBranchGeneration = false
                                streamingBranchGroupId = null
                                // 设置项关闭时保持当前阅读位置：不触发贴底，也不让本轮流式输出抢回视口。
                                if (appearanceSettings.autoScrollToBottomOnSend) {
                                    autoFollowOutput = true
                                    sendScrollRequest++
                                } else {
                                    autoFollowOutput = false
                                }
                                viewModel.sendMessage(finalPrompt, selectedAttachments,
                                    displayMessages.lastOrNull { it.message.role == "assistant" && !it.message.isExcluded &&
                                        it.message.content.isNotBlank() && !AiRepository.isErrorPlaceholderMessage(it.message.content) }?.message?.id)
                            }
                            if (sendAccepted) {
                                inputText = ""
                                activeQuotedText = null
                                ChatViewModel.saveDraft(conversationId, "")
                                pendingEditSource = null
                                selectedAttachments = emptyList()
                                attachmentStatus = null
                            }
                        }
                    },
                    isGenerating = isGenerating,
                    onStopGeneration = { viewModel.stopGeneration() },
                    attachments = selectedAttachments,
                    onRemoveAttachment = { attachment ->
                        selectedAttachments = selectedAttachments.filter { it != attachment }
                    },
                    onPreviewAttachment = { attachment ->
                        previewingAttachment = attachment
                    },
                    isProcessingAttachments = isProcessingAttachments,
                    attachmentStatus = attachmentStatus,
                    onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                    onPickImage = { imagePickerLauncher.launch(arrayOf("image/*")) },
                    enableWebSearch = tempSettings.enableWebSearch,
                    onWebSearchChange = { enabled ->
                        viewModel.updateTempSettings(tempSettings.copy(enableWebSearch = enabled))
                    },
                    enableThinking = tempSettings.enableThinking,
                    thinkingEffort = tempSettings.thinkingEffort,
                    onThinkingChange = { enabled, effort ->
                        viewModel.updateTempSettings(tempSettings.copy(enableThinking = enabled, thinkingEffort = effort))
                    },
                    showThinkingPopover = showThinkingPopover,
                    onThinkingPopoverChange = { showThinkingPopover = it },
                    isRoleplay = uiState.isRoleplay,
                    onPlotActionClick = { showPlotActionDialog = true },
                    readableBackdrop = readableBackdrops.bottom,
                    modelName = currentModelOption?.modelName ?: currentModel ?: uiState.modelName,
                    apiType = currentModelOption?.apiType ?: "openai",
                    reasoningCapability = currentModelOption?.reasoningCapability,
                    isBarsHidden = isBarsHidden,
                    onBarsHiddenChange = onBarsHiddenChange,
                    horizontalInset = chatGutter
                )
                }
                }
                }
            )
        }
) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val showContextBesideText = showStoryContext && maxWidth >= 720.dp
            val storyContextInset = if (showContextBesideText) 264.dp else 0.dp
            // N-2：悬浮跳转按钮保持原有底部偏移；v2.7.7 需求 6：消息列表底部间距单独收窄——
            // 滑到最底部时最后一条回复与输入栏顶部的距离由 16dp 收窄为 4dp
            val bottomBarOverlay = paddingValues.calculateBottomPadding() + EchoTokens.Spacing.lg
            val listBottomPadding = paddingValues.calculateBottomPadding() + 4.dp
            val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val errorBannerBodyMaxHeight = computeChatErrorBannerBodyMaxHeightDp(maxHeight.value).dp
            val topFloatingBarHeight = computeChatTopFloatingBarHeightDp(
                isBarsHidden = isBarsHidden,
                hasMultipleTabs = tabState.hasMultipleTabs,
                hasError = error != null
            ).dp

            // 1. 底层：全屏贯通的消息列表，向上滚动时平滑穿透悬浮顶栏与错误提示
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                var compactContextHeight by remember { mutableIntStateOf(0) }
                val compactContextPadding = with(LocalDensity.current) { compactContextHeight.toDp() } + 16.dp
                val activeReadingStyle = appearanceSettings.storyReadingStyle.takeIf {
                    uiState.isRoleplay || appearanceSettings.applyReadingStyleToChats
                }
                val activeReadingMetrics = storyReadingMetricsFor(activeReadingStyle)
                // 消息列表 (全屏延伸，向上滚动时平滑穿透悬浮工具栏和报错弹窗，被毛玻璃实时模糊)
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(end = storyContextInset),
                    state = listState,
                    // v2.7.4 需求 1：水平 contentPadding 与底部输入栏/顶部工具栏统一为 12dp——
                    // 状态胶囊右缘与输入气泡右缘精确对齐（原先列表 14dp 与界面骨架 12dp 不一致）
                    contentPadding = PaddingValues(
                        start = chatGutter,
                        end = chatGutter,
                        top = statusBarTopPadding + topFloatingBarHeight +
                            if (showStoryContext && !showContextBesideText) compactContextPadding else 0.dp,
                        bottom = listBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(activeReadingMetrics.messageSpacingDp.dp)
                ) {
                    // 空状态
                    if (displayMessages.isEmpty() && currentResponse.isEmpty() && currentThinking.isEmpty()) {
                        item {
                            EmptyChatPlaceholder(
                                isRoleplay = uiState.isRoleplay,
                                characterName = uiState.roleplayCharacter?.name,
                                scenarioTitle = uiState.roleplayScenario?.name,
                                characterAvatarUri = uiState.roleplayCharacter?.avatarUri,
                                onTriggerOpening = { viewModel.triggerCharacterOpening() }
                            )
                        }
                    }

                    // 消息列表
                    val currentAssistantModelName = currentModelOption?.modelName ?: currentModel ?: uiState.modelName ?: "AI"
                    itemsIndexed(
                        items = displayMessages,
                        key = { index, _ -> replyRowKeys.messageKeys[index] }
                    ) { index, displayItem ->
                        val message = displayItem.message
                        val isUser = message.role == "user"
                        val prevItem = if (index > 0) displayMessages.getOrNull(index - 1) else null
                        val isPrevAssistant = prevItem?.message?.role == "assistant"
                        // 加大用户输入气泡和模型上一次输出之间的距离
                        val extraTopSpacing = if (isUser && isPrevAssistant) 18.dp else 0.dp

                        val resolvedAssistantModelName = message.modelName?.ifBlank { null }
                            ?: messageModelMap[message.id]
                            ?: messageModelMap[message.createdAt]
                            ?: uiState.modelName?.ifBlank { null }
                            ?: currentAssistantModelName
                        val isBranchStreamingHere = streamingBranchGroupId != null &&
                            displayItem.groupId == streamingBranchGroupId &&
                            (isGenerating || currentResponse.isNotEmpty() || currentThinking.isNotEmpty())

                        val totalVariantsWithStreaming = if (isBranchStreamingHere) {
                            (displayItem.variantInfo?.total ?: 1) + 1
                        } else {
                            displayItem.variantInfo?.total ?: 1
                        }
                        // 流式期间可用页码：已落库分页 + 正在生成的新分页。
                        // 选择索引必须落在其中，否则删除旧分页后会残留指向已删除分页的索引，
                        // 既显示错页码，也会让整条回复在流式结束前无法正常渲染。
                        val streamingAvailableIndices = if (isBranchStreamingHere) {
                            (displayItem.variantInfo?.availableIndices ?: listOf(1)) + totalVariantsWithStreaming
                        } else {
                            displayItem.variantInfo?.availableIndices ?: listOf(1)
                        }
                        val selectedVariantIndex = if (isBranchStreamingHere) {
                            variantSelections[streamingBranchGroupId!!]
                                ?.takeIf { it in streamingAvailableIndices }
                                ?: totalVariantsWithStreaming
                        } else {
                            displayItem.variantInfo?.currentIndex ?: 1
                        }
                        val showStreamingBubbleHere = isBranchStreamingHere && selectedVariantIndex == totalVariantsWithStreaming

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = extraTopSpacing)
                        ) {
                            if (showStreamingBubbleHere) {
                                // 在原位以正在生成的最新版本渲染
                                MessageBubble(
                                    isStory = uiState.isRoleplay,
                                    modelMarkColorOwner = streamingMarkColorOwner,
                                    message = Message(
                                        conversationId = conversationId,
                                        role = "assistant",
                                        content = currentResponse,
                                        thinkingContent = currentThinking.ifEmpty { null },
                                        variantGroupId = streamingBranchGroupId,
                                        variantIndex = totalVariantsWithStreaming
                                    ),
                                    hazeState = hazeState,
                                    readableBackdrop = readableBackdrops.content,
                                    isGenerating = true,
                                    thinkingEffort = tempSettings.thinkingEffort,
                                    assistantAvatarRevision = modelAvatarRevision,
                                    assistantApiConfigId = currentModelOption?.apiConfigId,
                                    assistantModelName = currentAssistantModelName,
                                    reconnectStatus = reconnectStatus,
                                    liveKeyErrors = liveKeyErrors,
                                    variantInfo = VariantInfo(
                                        groupId = streamingBranchGroupId!!,
                                        currentIndex = totalVariantsWithStreaming,
                                        total = totalVariantsWithStreaming,
                                        availableIndices = streamingAvailableIndices
                                    ),
                                    onVariantSelected = { groupId, index ->
                                        preserveScrollForBranchGeneration = true
                                        autoFollowOutput = false
                                        variantSelections[groupId] = index
                                        pairedVariantGroupId(groupId)?.let { pairedGroup ->
                                            variantSelections[pairedGroup] = index
                                        }
                                    },
                                    translatingThinking = false,
                                    onTranslateThinking = null,
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(currentResponse))
                                    },
                                    onCopyThinking = {
                                        clipboardManager.setText(AnnotatedString(currentThinking))
                                    },
                                    onQuote = if (currentResponse.isNotBlank()) {
                                        {
                                            val quoteBlock = currentResponse.lines().joinToString("\n") { line -> "> $line" } + "\n针对以上内容：\n"
                                            inputText = if (inputText.isBlank()) quoteBlock else "$inputText\n\n$quoteBlock"
                                        }
                                    } else null,
                                    customAvatarUri = uiState.roleplayCharacter?.avatarUri ?: uiState.modelAvatarUri
                                )
                            } else {
                                val dynamicVariantInfo = if (isBranchStreamingHere) {
                                    VariantInfo(
                                        groupId = streamingBranchGroupId!!,
                                        currentIndex = selectedVariantIndex,
                                        total = totalVariantsWithStreaming,
                                        availableIndices = streamingAvailableIndices
                                    )
                                } else {
                                    displayItem.variantInfo
                                }
                                val isLastAssistantTurn = !isGenerating && message.role == "assistant" &&
                                    displayItem == displayMessages.lastOrNull { it.message.role == "assistant" }
                                MessageBubble(
                                    isStory = uiState.isRoleplay,
                                    modelMarkColorOwner = if (isUser) null else modelMarkColorOwners.saved(chatModelMarkColorKey(
                                        replyRowKeys.messageKeys[index], message.variantGroupId, message.variantIndex)),
                                    message = message,
                                    hazeState = hazeState,
                                    readableBackdrop = readableBackdrops.content,
                                    assistantAvatarRevision = modelAvatarRevision,
                                    assistantApiConfigId = currentModelOption?.apiConfigId,
                                    assistantModelName = resolvedAssistantModelName,
                                    variantInfo = dynamicVariantInfo,
                                    isFavorite = favoriteIdsInConversation.contains(message.id),
                                    onToggleFavorite = if (message.id > 0L) {
                                        {
                                            val nowFavorite = FavoriteStore.toggle(context, message)
                                            Toast.makeText(
                                                context,
                                                if (nowFavorite) "已收藏，可在设置 · 收藏中查看" else "已取消收藏",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } else null,
                                    onVariantSelected = { groupId, index ->
                                        preserveScrollForBranchGeneration = true
                                        autoFollowOutput = false
                                        variantSelections[groupId] = index
                                        pairedVariantGroupId(groupId)?.let { pairedGroup ->
                                            if (messages.any { it.variantGroupId == pairedGroup && it.variantIndex == index }) {
                                                variantSelections[pairedGroup] = index
                                            }
                                        }
                                    },
                                    translatingThinking = translatingMessageIds.contains(message.id),
                                    onTranslateThinking = { msg -> viewModel.translateMessageThinking(msg) },
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(message.content))
                                    },
                                    onCopyThinking = {
                                        message.thinkingContent?.let {
                                            clipboardManager.setText(AnnotatedString(it))
                                        }
                                    },
                                    onQuote = if (message.role == "user" && message.content.isNotBlank()) {
                                        {
                                            activeQuotedText = message.content.trim()
                                        }
                                    } else null,
                                    onBranch = if (!isGenerating && message.role == "assistant" && message.id > 0) {
                                        {
                                            val targetIdx = displayMessages.indexOfFirst { it.message.id == message.id }
                                            val messagesToBranch = if (targetIdx >= 0) {
                                                displayMessages.take(targetIdx + 1).map { it.message }
                                            } else {
                                                null
                                            }
                                            viewModel.createBranch(message.id, messagesToBranch) { newId, branchTitle ->
                                                branchSuccessDialog = BranchSuccessDialogState(newId, branchTitle)
                                            }
                                        }
                                    } else null,
                                    isCreatingBranch = creatingBranchMessageId == message.id,
                                    branchEnabled = creatingBranchMessageId == null,
                                    onRegenerate = if (isLastAssistantTurn) {
                                        {
                                            preserveScrollForBranchGeneration = true
                                            autoFollowOutput = false
                                            val isErrorPlaceholder = AiRepository.isErrorPlaceholderMessage(message.content)
                                            val targetGroupId = if (isErrorPlaceholder) {
                                                message.variantGroupId
                                            } else {
                                                displayItem.groupId ?: message.variantGroupId ?: "reply_${message.id}"
                                            }
                                            streamingBranchGroupId = targetGroupId
                                            targetGroupId?.let { gid ->
                                                variantSelections.remove(gid)
                                                pairedVariantGroupId(gid)?.let { variantSelections.remove(it) }
                                            }
                                            viewModel.regenerateLastMessage(message)
                                        }
                                    } else null,
                                    onEdit = {
                                        if (message.role == "user") {
                                            val parsed = parseQuotedMessage(message.content)
                                            if (parsed != null) {
                                                activeQuotedText = parsed.quoteText
                                                inputText = parsed.replyText
                                            } else {
                                                inputText = message.content
                                                activeQuotedText = null
                                            }
                                            pendingEditSource = message
                                            autoFollowOutput = false
                                            selectedAttachments = com.aiassistant.utils.AttachmentStorage.parseAttachments(message.attachments)
                                            attachmentStatus = null
                                        } else {
                                            editingAssistantMessage = message
                                            editingAssistantContent = TextFieldValue(message.content)
                                        }
                                    },
                                    onEditInPlace = if (message.role == "user") {
                                        {
                                            editingUserMessage = message
                                            editingUserContent = TextFieldValue(message.content)
                                        }
                                    } else null,
                                    onDelete = {
                                        messagePendingDelete = message
                                    },
                                    customAvatarUri = uiState.roleplayCharacter?.avatarUri ?: uiState.modelAvatarUri,
                                    onTogglePin = { msg -> viewModel.togglePinMessage(msg) },
                                    onToggleExclude = { msg -> viewModel.toggleExcludeMessage(msg) },
                                    settleSignal = message.role == "assistant" && message.id == settledMessageId,
                                    latestAssistantIdentity = isLastAssistantTurn,
                                    onInPlaceRefine = if (!isGenerating && message.role == "assistant" && message.id > 0L) {
                                        { preset -> refiningTargetMessage = message to preset }
                                    } else null,
                                    onAttachmentClick = { attachment ->
                                        previewingAttachment = attachment
                                    },
                                    regexRules = regexRules
                                )
                            }

                            // 如果该轮还没有已入库的 assistant 消息，但在对应 user 消息后正在流式生成
                            // v2.6.5：挂载点除配对 user 分组/turn_ 前缀外，新增生成锚点（触发本轮的
                            // 用户消息）——删除同一位置的其他回复时，流式气泡钉在锚点后不跳位
                            val hasAssistantItemForThisTurn = streamingBranchGroupId != null &&
                                displayMessages.any { it.groupId == streamingBranchGroupId }
                            val isAnchorHostHere = isGeneratingAnchorHostItem(
                                itemGroupId = displayItem.groupId,
                                itemMessageId = displayItem.message.id,
                                anchorUserMessageId = generatingAnchor?.userMessageId,
                                anchorUserGroupId = generatingAnchor?.userGroupId
                            )
                            if (
                                streamingBranchGroupId != null && !hasAssistantItemForThisTurn &&
                                (isAnchorHostHere ||
                                    (streamingBranchGroupId != null &&
                                        isStreamingBranchHostItem(displayItem.groupId, streamingBranchGroupId!!, displayItem.message.id))) &&
                                (isGenerating || currentResponse.isNotEmpty() || currentThinking.isNotEmpty())
                            ) {
                                Spacer(modifier = Modifier.height(14.dp))
                                MessageBubble(
                                    isStory = uiState.isRoleplay,
                                    modelMarkColorOwner = streamingMarkColorOwner,
                                    message = Message(
                                        conversationId = conversationId,
                                        role = "assistant",
                                        content = currentResponse,
                                        thinkingContent = currentThinking.ifEmpty { null },
                                        variantGroupId = streamingBranchGroupId
                                    ),
                                    hazeState = hazeState,
                                    readableBackdrop = readableBackdrops.content,
                                    isGenerating = true,
                                    thinkingEffort = tempSettings.thinkingEffort,
                                    assistantAvatarRevision = modelAvatarRevision,
                                    assistantApiConfigId = currentModelOption?.apiConfigId,
                                    assistantModelName = currentAssistantModelName,
                                    reconnectStatus = reconnectStatus,
                                    liveKeyErrors = liveKeyErrors,
                                    translatingThinking = false,
                                    onTranslateThinking = null,
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(currentResponse))
                                    },
                                    onCopyThinking = {
                                        clipboardManager.setText(AnnotatedString(currentThinking))
                                    },
                                    customAvatarUri = uiState.roleplayCharacter?.avatarUri ?: uiState.modelAvatarUri
                                )
                            }
                        }
                    }

                    // 检查当前流式分支是否在消息列表中成功挂载
                    // v2.6.5：生成锚点命中同样视为已挂载——锚点（触发本轮的用户消息）存在时，
                    // 内联挂载已承接流式气泡，禁用底部兜底，避免同一回复出现两份
                    val isAnchorHostMounted = streamingBranchGroupId != null && generatingAnchor != null && displayMessages.any { item ->
                        isGeneratingAnchorHostItem(
                            itemGroupId = item.groupId,
                            itemMessageId = item.message.id,
                            anchorUserMessageId = generatingAnchor?.userMessageId,
                            anchorUserGroupId = generatingAnchor?.userGroupId
                        )
                    }
                    val isBranchStreamingMounted = (streamingBranchGroupId != null && displayMessages.any { item ->
                        item.groupId == streamingBranchGroupId ||
                        isStreamingBranchHostItem(item.groupId, streamingBranchGroupId!!, item.message.id)
                    }) || isAnchorHostMounted

                    // 当前正在生成的内容（若为常规生成，或分支宿主/生成锚点不存在/被删除时，在底部稳妥兜底渲染，绝不丢失流式气泡）
                    val isTailReplyPersisted = streamingBranchGroupId == null && replyRowKeys.hasPersistedReply
                    if (!isBranchStreamingMounted && !isTailReplyPersisted &&
                        (currentThinking.isNotEmpty() || currentResponse.isNotEmpty() || isGenerating)) {
                        item(key = streamingBranchGroupId?.let { "chat_streaming_branch:$it" } ?: replyRowKeys.streamingKey) {
                            MessageBubble(
                                    isStory = uiState.isRoleplay,
                                modelMarkColorOwner = streamingMarkColorOwner,
                                message = Message(
                                    conversationId = conversationId,
                                    role = "assistant",
                                    content = currentResponse,
                                    thinkingContent = currentThinking.ifEmpty { null }
                                ),
                                hazeState = hazeState,
                                readableBackdrop = readableBackdrops.content,
                                isGenerating = true,
                                thinkingEffort = tempSettings.thinkingEffort,
                                assistantAvatarRevision = modelAvatarRevision,
                                assistantApiConfigId = currentModelOption?.apiConfigId,
                                assistantModelName = currentAssistantModelName,
                                reconnectStatus = reconnectStatus,
                                liveKeyErrors = liveKeyErrors,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(currentResponse))
                                },
                                onCopyThinking = {
                                    clipboardManager.setText(AnnotatedString(currentThinking))
                                },
                                customAvatarUri = uiState.roleplayCharacter?.avatarUri ?: uiState.modelAvatarUri
                            )
                        }
                    }

                    item(key = "chat_bottom_anchor") {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }
                if (showContextBesideText) {
                    StoryContextPanel(
                        uiState = uiState,
                        settings = tempSettings,
                        expandedByDefault = true,
                        memories = sessionMemories,
                        timeline = timelineNodes,
                        chapters = storyChapters,
                        foreshadowings = foreshadowings,
                        onOpenSection = { sec ->
                            storyManagerTargetSection = sec
                            showStoryManagerDialog = true
                        },
                        onOpenSettings = { if (uiState.isRoleplay) { storyManagerTargetSection = "writing"; showStoryManagerDialog = true } else showSettingsDialog = true },
                        modifier = Modifier.align(Alignment.TopEnd).width(252.dp).fillMaxHeight()
                            .padding(top = statusBarTopPadding + topFloatingBarHeight, bottom = listBottomPadding, end = 12.dp)
                    )
                } else if (showStoryContext) {
                    StoryContextPanel(
                        uiState = uiState,
                        settings = tempSettings,
                        expandedByDefault = false,
                        memories = sessionMemories,
                        timeline = timelineNodes,
                        chapters = storyChapters,
                        foreshadowings = foreshadowings,
                        onOpenSection = { sec ->
                            storyManagerTargetSection = sec
                            showStoryManagerDialog = true
                        },
                        onOpenSettings = { if (uiState.isRoleplay) { storyManagerTargetSection = "writing"; showStoryManagerDialog = true } else showSettingsDialog = true },
                        modifier = Modifier.align(Alignment.TopCenter)
                            .padding(top = statusBarTopPadding + topFloatingBarHeight + 8.dp, start = 12.dp, end = 12.dp)
                            .fillMaxWidth().heightIn(max = maxHeight * 0.35f)
                            .onSizeChanged { compactContextHeight = it.height }
                    )
                }
            }

            // 2. 顶部悬浮工具栏与错误提示：悬浮在最顶层，直接复用输入框相同 Surface + echoHazePanel 结构，无边缘包裹，半透明透字
            val toolbarShape = EchoGlassInputShape
            val glass = echoGlassPalette()
            val toolbarTint = glass.input
            val toolbarContentColor = readableTextColorFor(
                background = toolbarTint,
                fallbackSurface = readableBackdrops.top
            )

            val resolvedTabs = remember(tabState.tabIds, tabState.activeIndex, uiState.conversationTitle, titleByConversationId, generatingIds, isGenerating) {
                tabState.tabIds.mapIndexed { index, id ->
                    val fallbackTitle = titleByConversationId[id].orEmpty()
                    val title = if (index == tabState.activeIndex) {
                        uiState.conversationTitle.ifBlank { fallbackTitle }
                    } else {
                        fallbackTitle
                    }
                    ChatTabItemDisplay(
                        conversationId = id,
                        title = title,
                        isGenerating = (id in generatingIds) || (index == tabState.activeIndex && isGenerating)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AnimatedContent(
                    targetState = isBarsHidden,
                    transitionSpec = {
                        // 局部变量先求值，规避 K2 对表达式内显式泛型的解析歧义
                        val topBarEnterSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Duration.standard)
                        val topBarExitSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                        (fadeIn(topBarEnterSpec) + scaleIn(initialScale = 0.8f, transformOrigin = TransformOrigin(0f, 0f), animationSpec = topBarEnterSpec))
                            .togetherWith(fadeOut(topBarExitSpec) + scaleOut(targetScale = 0.8f, transformOrigin = TransformOrigin(0f, 0f), animationSpec = topBarExitSpec))
                    },
                    label = "topBarHiddenAnim"
                ) { hidden ->
                    if (hidden) {
                        val topPulseTransition = rememberInfiniteTransition(label = "topPulse")
                        val topPulseScale by topPulseTransition.animateFloat(
                            initialValue = 1.0f,
                            targetValue = 1.15f,
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.reverseCycleSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Cycle.pulse),
                            label = "topPulseScale"
                        )
                        val topPulseAlpha by topPulseTransition.animateFloat(
                            initialValue = 0.55f,
                            targetValue = 0.15f,
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.reverseCycleSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Cycle.pulse),
                            label = "topPulseAlpha"
                        )
                        val topPulseColor = MaterialTheme.colorScheme.primary
                        val topRestoreShape = EchoGlassIconButtonShape
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val strokeWidth = 1.2.dp.toPx()
                                    val outline = topRestoreShape.createOutline(size, layoutDirection, this)
                                    withTransform({
                                        scale(topPulseScale, topPulseScale, pivot = center)
                                    }) {
                                        drawOutline(
                                            outline = outline,
                                            color = topPulseColor.copy(alpha = topPulseAlpha),
                                            style = Stroke(width = strokeWidth)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onBarsHiddenChange(false) },
                                    shape = topRestoreShape,
                                    color = glass.control,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(if (LocalEchoThemeStyle.current.strongOutline) 1.6.dp else 1.2.dp, glass.outlineSelected),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "取消隐藏并恢复顶部栏",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (tabState.hasMultipleTabs) {
                                StandaloneConversationTabBar(
                                    hazeState = hazeState,
                                    toolbarTint = toolbarTint,
                                    toolbarContentColor = toolbarContentColor,
                                    tabs = resolvedTabs,
                                    activeIndex = tabState.activeIndex,
                                    onSelectTab = onSelectTab,
                                    onLongClickTab = { slot -> onOpenTabPicker(slot) },
                                    onOpenReplacePicker = { onOpenTabPicker(tabState.activeIndex) },
                                    onCloseTabBar = onCloseTabBar,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .echoHazePanel(
                                    hazeState = hazeState,
                                    shape = toolbarShape,
                                    tint = toolbarTint,
                                    blurRadius = 16.dp,
                                    highlightAlpha = 0.025f,
                                    showOrnament = false
                                ),
                            shape = toolbarShape,
                            color = Color.Transparent,
                            contentColor = toolbarContentColor,
                            border = null,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.leaveConversation(onNavigateBack) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                                    }
                                    ChatHeaderTitle(
                                        title = uiState.conversationTitle.ifBlank { "新对话" },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        onLongClick = {
                                            renameTargetId = conversationId
                                            renameText = uiState.conversationTitle
                                            showRenameDialog = true
                                        }
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP.dp)
                                                .clip(CircleShape)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (tabState.canAddTab) {
                                                            onOpenTabPicker(null)
                                                        } else {
                                                            onOpenTabPicker(tabState.activeIndex)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        onOpenTabPicker(if (tabState.hasMultipleTabs) tabState.activeIndex else null)
                                                    },
                                                    onLongClickLabel = "管理对话标签页"
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = EchoAddTabIcon,
                                                contentDescription = "添加对话标签页",
                                                tint = toolbarContentColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        ContextUsageButton(
                                            usage = contextUsage.usage,
                                            canCompress = contextUsage.usage?.canCompress == true,
                                            buttonSize = CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP.dp,
                                            onClick = {
                                                viewModel.refreshContextUsage()
                                                showContextUsageDialog = true
                                            }
                                        )
                                        if (uiState.isRoleplay) {
                                            Box(
                                                modifier = Modifier
                                                    .size(CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP.dp)
                                                    .echoShapeClick(CircleShape, onClick = { showStoryManagerDialog = true }),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.AutoStories,
                                                    contentDescription = "故事创作与参数设置",
                                                    tint = toolbarContentColor,
                                                    modifier = Modifier.size(23.dp)
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(CHAT_TOP_BAR_ACTION_BUTTON_SIZE_DP.dp)
                                                    .echoShapeClick(CircleShape, onClick = { showSettingsDialog = true }),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Tune,
                                                    contentDescription = "对话设置",
                                                    tint = toolbarContentColor,
                                                    modifier = Modifier.size(23.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                AttachedConversationTabSection(
                                    visible = tabState.hasMultipleTabs,
                                    tabs = resolvedTabs,
                                    activeIndex = tabState.activeIndex,
                                    toolbarContentColor = toolbarContentColor,
                                    onSelectTab = onSelectTab,
                                    onLongClickTab = { slot -> onOpenTabPicker(slot) },
                                    onOpenReplacePicker = { onOpenTabPicker(tabState.activeIndex) },
                                    onCloseTabBar = onCloseTabBar
                                )
                            }
                        }
                    }
                }

                // 应用设定/时间线成功与失败横幅：统一显示在页面上方（紧邻顶栏），不再在底部弹出
                LaunchedEffect(settingApplyNotice?.id) {
                    val notice = settingApplyNotice ?: return@LaunchedEffect
                    val durationMs = if (notice.tone == SettingApplyNoticeTone.Error) 6500L else 4500L
                    kotlinx.coroutines.delay(durationMs)
                    if (viewModel.settingApplyNotice.value?.id == notice.id) {
                        viewModel.dismissTimelineUpdateNotice()
                    }
                }
                var retainedApplyNotice by remember { mutableStateOf<SettingApplyNotice?>(null) }
                if (settingApplyNotice != null) {
                    SideEffect { retainedApplyNotice = settingApplyNotice }
                }
                TransientChatBanner(bannerKey = "setting_apply_notice", message = settingApplyNotice?.message) { noticeMsg ->
                    val activeNotice = settingApplyNotice ?: retainedApplyNotice
                    val tone = activeNotice?.tone ?: SettingApplyNoticeTone.Info
                    val showInspect = activeNotice?.showInspectAction == true
                    val bannerShape = EchoGlassPagePanelShape
                    val themeStyle = LocalEchoThemeStyle.current
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val semantic = rememberEchoSemanticColors()
                    val statusGroup = when (tone) {
                        SettingApplyNoticeTone.Success -> semantic.success
                        SettingApplyNoticeTone.Error -> semantic.error
                        SettingApplyNoticeTone.Info -> semantic.info
                    }
                    val tintColor = statusGroup.container.copy(alpha = if (isDark) 0.90f else 0.94f)
                    val borderColor = statusGroup.border.copy(alpha = if (isDark) 0.42f else 0.72f)
                    val bannerContentColor = statusGroup.onContainer

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoThemeHardShadow(shape = bannerShape),
                        shape = bannerShape,
                        color = tintColor,
                        contentColor = bannerContentColor,
                        border = BorderStroke(if (themeStyle.strongOutline) 1.6.dp else 1.dp, borderColor),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (tone) {
                                    SettingApplyNoticeTone.Success -> Icons.Default.CheckCircle
                                    SettingApplyNoticeTone.Error -> Icons.Default.ErrorOutline
                                    SettingApplyNoticeTone.Info -> Icons.Default.HistoryEdu
                                },
                                contentDescription = null,
                                tint = statusGroup.main,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = noticeMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerContentColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (showInspect) {
                                TextButton(
                                    onClick = {
                                        viewModel.dismissTimelineUpdateNotice()
                                        if (uiState.isRoleplay) {
                                            showStoryManagerDialog = true
                                        } else {
                                            showSettingsDialog = true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Text("查看", style = MaterialTheme.typography.labelSmall, color = bannerContentColor)
                                }
                            }
                            IconButton(
                                onClick = { viewModel.dismissTimelineUpdateNotice() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "关闭",
                                    tint = bannerContentColor.copy(alpha = 0.75f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                TransientChatBanner(bannerKey = "error", message = error) { errorMsg ->
                    val errorShape = EchoGlassPagePanelShape
                    val themeStyle = LocalEchoThemeStyle.current
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val errorSemantic = rememberEchoSemanticColors().error
                    val errorTint = errorSemantic.container.copy(alpha = if (isDark) 0.90f else 0.94f)
                    val errorBorder = errorSemantic.border.copy(alpha = if (isDark) 0.40f else 0.68f)
                    val errorContentColor = errorSemantic.onContainer
                    val errorScrollState = rememberScrollState()
                    val isScrollable = errorScrollState.canScrollForward || errorScrollState.canScrollBackward

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoThemeHardShadow(shape = errorShape),
                        shape = errorShape,
                        color = errorTint,
                        contentColor = errorContentColor,
                        border = BorderStroke(if (themeStyle.strongOutline) 1.6.dp else 1.dp, errorBorder),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = errorSemantic.main,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "请求异常",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = errorSemantic.main,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isScrollable) {
                                    Text(
                                        text = "可上下滑动",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = errorContentColor.copy(alpha = 0.72f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(errorMsg))
                                        Toast.makeText(context, "已复制完整报错", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "复制报错信息",
                                        tint = errorContentColor.copy(alpha = 0.78f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.clearError() },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "关闭",
                                        tint = errorContentColor.copy(alpha = 0.78f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = errorBorder.copy(alpha = 0.28f))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = errorBannerBodyMaxHeight)
                                    .verticalScroll(errorScrollState)
                            ) {
                                Text(
                                    text = errorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = errorContentColor,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                TransientChatBanner(bannerKey = "context_status", message = contextUsage.statusMessage) { statusMsg ->
                    val isWarning = statusMsg.startsWith("⚠️")
                    val isSuccess = statusMsg.startsWith("✅")
                    val infoShape = EchoGlassPagePanelShape
                    val themeStyle = LocalEchoThemeStyle.current
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val semantic = rememberEchoSemanticColors()
                    val statusGroup = when {
                        isWarning -> semantic.warning
                        isSuccess -> semantic.success
                        else -> semantic.info
                    }
                    val tintColor = statusGroup.container.copy(alpha = if (isDark) 0.89f else 0.92f)
                    val borderColor = statusGroup.border.copy(alpha = if (isDark) 0.40f else 0.70f)
                    val bannerContentColor = statusGroup.onContainer

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoThemeHardShadow(shape = infoShape),
                        shape = infoShape,
                        color = tintColor,
                        contentColor = bannerContentColor,
                        border = BorderStroke(if (themeStyle.strongOutline) 1.6.dp else 1.dp, borderColor),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (contextUsage.isCompressing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = bannerContentColor
                                )
                            } else {
                                Icon(
                                    if (isWarning) Icons.Default.Warning else if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = bannerContentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(max = 120.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = statusMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = bannerContentColor
                                )
                            }
                            if (contextUsage.pendingAutoTier != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.applyPendingAutoCompression() },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Text("立即压缩", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                TextButton(
                                    onClick = { viewModel.dismissPendingAutoCompression() },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Text("忽略", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            IconButton(
                                onClick = { viewModel.clearContextStatusMessage() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "关闭",
                                    tint = bannerContentColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            TransientLazyListScrollbar(
                listState = listState,
                visible = showScrollControls,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp + storyContextInset)
            )

            SideAnchorNavigator(
                items = chatNavItems,
                searchItems = chatSearchItems,
                listState = listState,
                visible = showScrollControls,
                hazeState = hazeState,
                listLabel = "提问",
                searchPlaceholder = "搜索提问、回复或文件",
                enableSearchScopeFilter = true,
                modifier = Modifier
                    .matchParentSize()
                    .padding(end = 4.dp + storyContextInset)
            )

            // v2.7.3 流畅度：组合期直读 listState.layoutInfo 会随列表每次测量/滚动更新而失效本作用域，
            // 改经 derivedStateOf 只在「是否多于一页」布尔翻转时重组（流式期间列表每帧重排不再扩散）
            val hasMultipleChatItems by remember {
                derivedStateOf { listState.layoutInfo.totalItemsCount > 1 }
            }
            ChatScrollJumpButtons(
                visible = showScrollControls && hasMultipleChatItems,
                onJumpToTop = {
                    autoFollowOutput = false
                    scrollControlsVisibilityState.extendVisibility(2800L)
                    scope.launch {
                        val firstVisible = listState.firstVisibleItemIndex
                        if (firstVisible > 8) {
                            listState.scrollToItem(6)
                        }
                        listState.animateScrollToItem(0)
                    }
                },
                onJumpToPrevInput = {
                    autoFollowOutput = false
                    scrollControlsVisibilityState.extendVisibility(2800L)
                    scope.launch {
                        val currentFirst = listState.firstVisibleItemIndex
                        val target = displayMessages.indices.reversed().firstOrNull { idx ->
                            idx < currentFirst && displayMessages[idx].message.role == "user"
                        } ?: 0
                        listState.animateScrollToItem(target)
                    }
                },
                onJumpToNextInput = {
                    autoFollowOutput = false
                    scrollControlsVisibilityState.extendVisibility(2800L)
                    scope.launch {
                        val currentFirst = listState.firstVisibleItemIndex
                        val target = displayMessages.indices.firstOrNull { idx ->
                            idx > currentFirst && displayMessages[idx].message.role == "user"
                        } ?: (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        listState.animateScrollToItem(target)
                    }
                },
                onJumpToBottom = {
                    autoFollowOutput = true
                    scrollControlsVisibilityState.extendVisibility(2800L)
                    scope.launch {
                        runProgrammaticScroll {
                            val lastIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                            val firstVisible = listState.firstVisibleItemIndex
                            if (lastIndex - firstVisible > 8) {
                                listState.scrollToItem((lastIndex - 6).coerceAtLeast(0))
                            }
                            listState.animateScrollToItem(lastIndex)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 18.dp + storyContextInset,
                        bottom = bottomBarOverlay
                    )
            )

            if (showThinkingPopover) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            showThinkingPopover = false
                        }
                )
            }

            EchoTextToolbarHost(toolbar = textToolbar) { quotedText ->
                val clean = quotedText.trim()
                if (clean.isNotBlank()) {
                    activeQuotedText = clean
                }
            }
        }
    }
}
}

    // 删除消息二次确认对话框
    messagePendingDelete?.let { targetMsg ->
        val isUserMsg = targetMsg.role == "user"
        AlertDialog(
            onDismissRequest = { messagePendingDelete = null },
            title = {
                Text(
                    text = if (isUserMsg) "删除提问消息" else "删除 AI 回复",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("确定要删除此条${if (isUserMsg) "提问消息" else "AI 回复"}吗？删除后不可恢复。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // 只有“生成锚点用户消息”被删除、且该分组随之消失时才解绑流式分支。
                        // 删除同一变体组里的旧分页不会移除流式挂载点：旧实现一律解绑，
                        // 会让旧分页与流式回复一起暂时消失，直到本轮生成结束才重新出现。
                        val groupDisappears = targetMsg.variantGroupId?.let { group ->
                            messages.count { it.variantGroupId == group } <= 1
                        } ?: (messages.none { it.id == targetMsg.id })
                        val isAnchorHostDeleted = isGenerating && targetMsg.role == "user" &&
                            groupDisappears && (
                            targetMsg.id == generatingAnchor?.userMessageId ||
                                (generatingAnchor?.userGroupId != null &&
                                    targetMsg.variantGroupId == generatingAnchor?.userGroupId)
                            )
                        if (isAnchorHostDeleted) {
                            streamingBranchGroupId = null
                            preserveScrollForBranchGeneration = false
                        }

                        // 捕获删除前首个可见行的 key 与偏移，列表更新后按 key 精确恢复。
                        // 不再用 firstVisible - 1 的索引补偿：删除变体分页时行数不变，
                        // 旧实现反而会把窗口向上推一行，表现为删除时错误上下滑动。
                        val visibleInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                        pendingDeleteAnchor = visibleInfo?.let { info ->
                            replyRowKeys.messageKeys.getOrNull(info.index)?.let { key ->
                                ChatListAnchor(key, listState.firstVisibleItemScrollOffset)
                            }
                        }
                        viewModel.deleteMessage(targetMsg)
                        messagePendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { messagePendingDelete = null }) {
                    Text("取消")
                }
            }
        )
    }

    // 设置对话框
    if (showSettingsDialog) {
        ChatSettingsDialog(
            hazeState = hazeState,
            tempSettings = tempSettings,
            currentPrompt = uiState.systemPrompt,
            currentOption = currentModelOption,
            fallbackModel = currentModel ?: uiState.modelName,
            availableOptions = availableModelOptions,
            templates = promptTemplates,
            sessionMemories = sessionMemories,
            timelineNodes = timelineNodes,
            currentStoryTime = uiState.currentStoryTime,
            onUpdateCurrentStoryTime = { viewModel.updateCurrentStoryTime(it) },
            onAddTimelineNode = { timeTag, event, category -> viewModel.addTimelineNode(timeTag, event, category) },
            onUpdateTimelineNode = { viewModel.updateTimelineNode(it) },
            onDeleteTimelineNode = { viewModel.deleteTimelineNode(it) },
            onClearTimeline = { viewModel.clearTimeline() },
            isReconcilingTimeline = isReconcilingTimeline,
            reconcileTimelineProgress = timelineReconcileProgress,
            hasSavedTimelineDraft = liveReconcileDraft != null,
            checkpoint = timelineCheckpoint,
            newMessagesCountSinceCheckpoint = viewModel.getNewMessagesCountSinceCheckpoint(),
            onStartTimelineReconciliation = { viewModel.startTimelineReconciliation(startFromDraft = false, fromCheckpoint = false) },
            onContinueTimelineReconciliation = { viewModel.startTimelineReconciliation(startFromDraft = true, fromCheckpoint = false) },
            onReconcileFromCheckpoint = { viewModel.startTimelineReconciliation(startFromDraft = false, fromCheckpoint = true) },
            onOpenTimelineDraft = {
                if (isReconcilingTimeline) {
                    viewModel.openLiveDraftForReview()
                } else {
                    viewModel.openSavedDraftForReview()
                }
            },
            onClearTimelineDraft = { viewModel.clearTimelineDraft() },
            onCancelTimelineReconciliation = { viewModel.cancelTimelineReconciliation() },
            onAddSessionMemory = { viewModel.addSessionMemory(it) },
            onUpdateSessionMemory = { viewModel.updateSessionMemory(it) },
            onToggleSessionMemory = { id, enabled -> viewModel.toggleSessionMemory(id, enabled) },
            onDeleteSessionMemory = { viewModel.deleteSessionMemory(it) },
            onClearSessionMemories = { viewModel.clearSessionMemories() },
            onTempSettingsChange = { viewModel.updateTempSettings(it) },
            onDismiss = { showSettingsDialog = false },
            onSave = { settings, prompt ->
                viewModel.updateChatSettings(settings, prompt)
                showSettingsDialog = false
            },
            onModelSelected = { viewModel.switchModel(it) },
            onSavePromptTemplate = { name, content ->
                viewModel.savePromptTemplate(name, content)
            },
            onSavePromptTemplateDetailed = { name, content, description, category ->
                viewModel.savePromptTemplate(name, content, description, category)
            },
            onModelAvatarChanged = { modelAvatarRevision++ },
            onConvertToRoleplay = {
                showSettingsDialog = false
                showConvertToRoleplayDialog = true
            },
            conversationId = conversationId,
            currentConversationModelAvatarUri = uiState.modelAvatarUri,
            onUpdateConversationModelAvatar = { uri ->
                viewModel.updateConversationModelAvatar(uri)
                modelAvatarRevision++
            },
            favorites = remember(favoriteMessages, conversationId) {
                favoriteMessages.filter { it.conversationId == conversationId }
            },
            onJumpToFavorite = { messageId ->
                showSettingsDialog = false
                pendingFocusMessageId = messageId
            },
            isRoleplay = uiState.isRoleplay,
            onOpenWorldBookInspector = {
                viewModel.refreshDiagnosticsNow()
                showWorldBookInspectorDialog = true
            },
            worldBookHitSummary = lastWorldBookResult?.let {
                "查看世界书命中透视（已选 ${it.entries.size} 条 · ${it.estimatedTokens} tok）"
            }
        )
    }

    // 全量历史时间轴梳理与校对审核弹窗
    if (showTimelineReconcileDialog && timelineReconcileResult != null) {
        TimelineReconcileDialog(
            hazeState = hazeState,
            initialResult = timelineReconcileResult!!,
            isApplying = isApplyingTimeline,
            onDismiss = { viewModel.dismissTimelineReconcileDialog() },
            onApply = { currentTime, events, confirmedSettings ->
                viewModel.applyReconciledTimeline(currentTime, events, confirmedSettings)
            },
            onApplySelection = { currentTime, events, confirmedSettings, applyStoryTime, applyTimelineEvents ->
                viewModel.applyReconciledTimeline(
                    currentStoryTime = currentTime,
                    events = events,
                    confirmedSettings = confirmedSettings,
                    applyStoryTime = applyStoryTime,
                    applyTimelineEvents = applyTimelineEvents
                )
            },
            onReExtract = { viewModel.reExtractTimelineReconciliation() },
            applyErrorMessage = timelineApplyError
        )
    }

    pendingTimelineBasisConflict?.let { conflict ->
        TimelineBasisChangedConfirmDialog(
            conflict = conflict,
            onConfirm = { viewModel.confirmPendingTimelineBasisConflict() },
            onDismiss = { viewModel.dismissPendingTimelineBasisConflict() },
            hazeState = hazeState
        )
    }

    if (showConvertToRoleplayDialog) {
        var charName by remember { mutableStateOf((uiState.conversationTitle.ifBlank { "故事主角" }).take(10)) }
        var charIdentity by remember { mutableStateOf("核心探索者") }
        var charPersonality by remember { mutableStateOf("沉着、机智、性格鲜明") }
        var scenarioName by remember { mutableStateOf("${uiState.conversationTitle.take(8)} · 世界观") }

        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { showConvertToRoleplayDialog = false },
            title = { Text("转为角色扮演 / 故事创作") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "将当前对话平滑升级为故事创作会话。自动建立独立角色卡与世界观，完整保留全部聊天历史，解锁剧情推进动作与独立记忆体系。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = charName,
                        onValueChange = { charName = it },
                        label = { Text("主角名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = charIdentity,
                        onValueChange = { charIdentity = it },
                        label = { Text("主角身份/职业") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = charPersonality,
                        onValueChange = { charPersonality = it },
                        label = { Text("主角性格特征") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scenarioName,
                        onValueChange = { scenarioName = it },
                        label = { Text("舞台/世界观名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.convertToRoleplay(
                        charName = charName,
                        charIdentity = charIdentity,
                        charPersonality = charPersonality,
                        scenarioName = scenarioName
                    ) {
                        showConvertToRoleplayDialog = false
                        Toast.makeText(context, "已成功升级为角色扮演故事", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("立即转换")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConvertToRoleplayDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (editingAssistantMessage != null) {
        // v2.7.2 需求 1/2：「跳转末尾」按钮与编辑器共用滚动状态，点击后光标锁定文字末尾并滚动到底
        val editScrollState = androidx.compose.foundation.rememberScrollState()
        val editScope = rememberCoroutineScope()
        EchoGlassDialog(
            onDismissRequest = { editingAssistantMessage = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("编辑模型回复", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "直接修润、增删或调整模型的历史回复内容，修改后将直接持久化保存至当前会话历史。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EchoScrollableTextEditor(
                        value = editingAssistantContent,
                        onValueChange = { editingAssistantContent = it },
                        modifier = Modifier.fillMaxWidth(),
                        scrollState = editScrollState,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    )
                }
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 需求 1：左下角「向下」按钮——光标锁定到文字末尾并滚动到可视区底部
                    IconButton(
                        onClick = {
                            editingAssistantContent = editingAssistantContent.copy(
                                selection = TextRange(editingAssistantContent.text.length)
                            )
                            editScope.launch {
                                editScrollState.animateScrollTo(editScrollState.maxValue)
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.ArrowDownward,
                            contentDescription = "光标跳转到文字末尾",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { editingAssistantMessage = null }) {
                        Text("取消", maxLines = 1)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val msg = editingAssistantMessage ?: return@Button
                            viewModel.updateMessageContent(msg.id, editingAssistantContent.text)
                            editingAssistantMessage = null
                        },
                        shape = EchoGlassControlShape
                    ) {
                        Text("保存修改", maxLines = 1)
                    }
                }
            }
        )
    }

    // 用户消息“仅编辑”对话框：保存后只更新该消息显示的内容，不重新发送、不触发重新生成
    if (editingUserMessage != null) {
        EchoGlassDialog(
            onDismissRequest = { editingUserMessage = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("仅修改消息内容", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "只修改这条消息显示的内容：不会重新发送提问，不会删除或重新生成后续回复。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EchoScrollableTextEditor(
                        value = editingUserContent,
                        onValueChange = { editingUserContent = it },
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    )
                }
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { editingUserMessage = null }) {
                        Text("取消", maxLines = 1)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val msg = editingUserMessage ?: return@Button
                            viewModel.updateMessageContent(msg.id, editingUserContent.text)
                            editingUserMessage = null
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("保存内容", maxLines = 1)
                    }
                }
            }
        )
    }

    if (showContextUsageDialog) {
        val summaryChunks by viewModel.summaryChunks.collectAsState()
        ContextUsageDialog(
            hazeState = hazeState,
            state = contextUsage,
            customContextLimit = tempSettings.contextWindowTokens,
            onUpdateContextLimit = { limit -> viewModel.updateConversationContextLimit(limit) },
            onDismiss = { showContextUsageDialog = false },
            onRefresh = { viewModel.refreshContextUsage() },
            onCompress = { viewModel.compressContextNow() },
            onCancelOperation = { viewModel.cancelContextOperation() },
            onGenerateRollingSummary = { viewModel.generateRollingSummaryNow() },
            onRebuildRollingSummary = { viewModel.rebuildRollingSummaryFromScratch() },
            onEditRollingSummary = { showRollingSummaryDialog = true },
            onSelectCompressionTier = { tier, rounds, percent ->
                viewModel.setCompressionTier(tier, rounds, percent)
            },
            onPreviewCompressionSettings = { rounds, percent ->
                viewModel.previewCompressionSettings(rounds, percent)
            },
            summaryChunks = summaryChunks,
            onToggleChunkPinned = { chunk -> viewModel.toggleSummaryChunkPinned(chunk) },
            onDeleteChunk = { chunk -> viewModel.deleteSummaryChunk(chunk) },
            promptCacheSnapshot = promptCacheSnapshot
        )
    }

    if (showRollingSummaryDialog) {
        val currentSummary = viewModel.getCurrentRollingSummary()
        RollingSummaryEditDialog(
            hazeState = hazeState,
            initialSummary = currentSummary,
            onDismiss = { showRollingSummaryDialog = false },
            onSave = { updatedSummary ->
                viewModel.updateRollingSummary(updatedSummary)
            },
            onClear = {
                viewModel.clearRollingSummary()
            }
        )
    }

    if (showStoryManagerDialog && uiState.roleplaySession != null) {
        StoryUnifiedSettingsDialog(
            hazeState = hazeState,
            session = uiState.roleplaySession!!,
            characters = uiState.roleplayCharacters,
            allCharacters = allAvailableCharacters,
            scenario = uiState.roleplayScenario,
            allScenarios = allAvailableScenarios,
            narrativeMode = uiState.narrativeMode,
            currentOption = currentModelOption,
            fallbackModel = currentModel ?: uiState.modelName,
            availableOptions = availableModelOptions,
            tempSettings = tempSettings,
            currentPrompt = uiState.systemPrompt,
            templates = promptTemplates,
            onDismiss = { showStoryManagerDialog = false },
            onSaveAll = { charIds, scenarioId, mode, plotSummary, settings, prompt, onComplete ->
                scope.launch {
                    val saveJob = viewModel.saveStorySettings(charIds, scenarioId, mode, plotSummary, settings, prompt)
                    saveJob.join()
                    val saved = !saveJob.isCancelled
                    onComplete(saved)
                }
            },
            onPlotAction = { action, custom ->
                viewModel.sendPlotAction(action, custom)
                showStoryManagerDialog = false
            },
            onSummarizeMemories = {
                Toast.makeText(context, "正在提炼剧情摘要与关键事实...", Toast.LENGTH_SHORT).show()
                viewModel.summarizeAndExtractMemories(
                    onSuccess = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                )
            },
            onNavigateToMemory = {
                showStoryManagerDialog = false
                onNavigateToRoleplayMemory(uiState.roleplaySession!!.id)
            },
            onOpenSmartAppend = {
                showStorySmartAnalyzeDialog = true
            },
            onConvertToNormal = {
                viewModel.convertToNormal {
                    showStoryManagerDialog = false
                    Toast.makeText(context, "已转为普通对话（设定已合并为系统提示词）", Toast.LENGTH_SHORT).show()
                }
            },
            onSaveLocalCharacter = { updatedChar ->
                viewModel.addNewLocalCharacter(updatedChar)
                Toast.makeText(context, "已保存「${updatedChar.name}」故事设定", Toast.LENGTH_SHORT).show()
            },
            onDeleteLocalCharacter = { char ->
                viewModel.deleteLocalCharacter(char)
                Toast.makeText(context, "已从故事中移除角色「${char.name}」", Toast.LENGTH_SHORT).show()
            },
            onSaveLocalScenario = { updatedSc ->
                viewModel.saveLocalScenario(updatedSc)
                Toast.makeText(context, "已保存「${updatedSc.name}」故事世界观设定", Toast.LENGTH_SHORT).show()
            },
            onDeleteLocalScenario = {
                viewModel.deleteLocalScenario()
                Toast.makeText(context, "已从故事中移除世界观设定", Toast.LENGTH_SHORT).show()
            },
            onModelSelected = { viewModel.switchModel(it) },
            onSavePromptTemplate = { name, content ->
                viewModel.savePromptTemplate(name, content)
            },
            onModelAvatarChanged = { modelAvatarRevision++ },
            title = uiState.conversationTitle,
            initialSection = storyManagerTargetSection,
            studioState = com.aiassistant.ui.screens.chat.story.StoryStudioState(
                chapters = storyChapters,
                activeChapterId = uiState.roleplaySession?.activeChapterId,
                foreshadowings = foreshadowings,
                regexRules = regexRules,
                chatVars = chatVars,
                lastWorldBookResult = lastWorldBookResult,
                oocCheckResult = oocCheckResult,
                isRunningOocCheck = isRunningOocCheck,
                styleDnaProfile = com.aiassistant.domain.model.StyleDnaProfile.fromJson(uiState.roleplaySession?.styleDnaJson),
                prosePriorityMode = com.aiassistant.domain.model.ProsePriorityMode.fromCode(uiState.roleplaySession?.prosePriorityMode),
                isAnalyzingBook = isAnalyzingBook,
                bookAnalysisProgress = bookAnalysisProgress,
                totalStoryWordCount = displayMessages.filter { it.message.role == "assistant" }.sumOf { it.message.content.length }
            ),
            studioActions = com.aiassistant.ui.screens.chat.story.StoryStudioActions(
                onSaveChapter = viewModel::saveStoryChapter,
                onDeleteChapter = viewModel::deleteStoryChapter,
                onSetActiveChapter = viewModel::setActiveStoryChapter,
                onToggleBeat = viewModel::toggleSceneBeatCompleted,
                onContinueByBeat = viewModel::continueWithActiveChapterBeats,
                onSaveForeshadowing = viewModel::saveForeshadowing,
                onDeleteForeshadowing = viewModel::deleteForeshadowing,
                onSaveRegexRule = viewModel::saveRegexRule,
                onDeleteRegexRule = viewModel::deleteRegexRule,
                onUpdateChatVars = viewModel::updateChatVars,
                onUpdateDirectorNote = viewModel::updateDirectorNote,
                onToggleModeChip = viewModel::toggleModeChip,
                onUpdateStyleDna = viewModel::updateStoryStyleDna,
                onExtractStyleDna = viewModel::extractStyleDnaFromSample,
                onUpdateProsePriorityMode = viewModel::updateStoryProsePriorityMode,
                onRunOocCheck = viewModel::runOocConsistencyCheck,
                onClearOocCheck = viewModel::clearOocCheckResult,
                onOpenInPlaceRefineLatest = { preset ->
                    val latest = displayMessages.lastOrNull { it.message.role == "assistant" && it.message.id > 0L }?.message
                    if (latest != null) {
                        showStoryManagerDialog = false
                        refiningTargetMessage = latest to preset
                    } else {
                        Toast.makeText(context, "当前还没有可精修的回复", Toast.LENGTH_SHORT).show()
                    }
                },
                onAnalyzeBookChapters = viewModel::analyzeBookChaptersResumable,
                onCancelBookAnalysis = viewModel::cancelBookAnalysis,
                onBuildMarkdownExport = viewModel::buildStoryExportMarkdown,
                onBuildEpubExport = viewModel::buildStoryExportEpubBytes,
                onOpenWorldBookInspector = {
                    viewModel.refreshDiagnosticsNow()
                    showWorldBookInspectorDialog = true
                }
            ),
            onOpenSharedSettings = { showStoryManagerDialog = false; showSettingsDialog = true },
            onOpenContext = { showStoryManagerDialog = false; showContextUsageDialog = true },
            knowledge = com.aiassistant.ui.screens.chat.story.StoryKnowledgeState(
                memories = sessionMemories, timeline = timelineNodes, currentTime = uiState.currentStoryTime,
                isExtracting = isReconcilingTimeline, extractionProgress = timelineReconcileProgress,
                hasDraft = liveReconcileDraft != null,
                checkpoint = timelineCheckpoint, newMessageCount = viewModel.getNewMessagesCountSinceCheckpoint()
            ),
            knowledgeActions = com.aiassistant.ui.screens.chat.story.StoryKnowledgeActions(
                addMemory = viewModel::addSessionMemory, updateMemory = viewModel::updateSessionMemory,
                toggleMemory = viewModel::toggleSessionMemory, deleteMemory = viewModel::deleteSessionMemory,
                clearMemories = viewModel::clearSessionMemories, updateTime = viewModel::updateCurrentStoryTime,
                addEvent = viewModel::addTimelineNode, updateEvent = viewModel::updateTimelineNode,
                deleteEvent = viewModel::deleteTimelineNode, clearTimeline = viewModel::clearTimeline,
                extractAll = { viewModel.startTimelineReconciliation(startFromDraft = false, fromCheckpoint = false) },
                continueExtraction = { viewModel.startTimelineReconciliation(startFromDraft = true, fromCheckpoint = false) },
                extractNew = { viewModel.startTimelineReconciliation(startFromDraft = false, fromCheckpoint = true) },
                reviewDraft = {
                    showStoryManagerDialog = false
                    if (isReconcilingTimeline) viewModel.openLiveDraftForReview() else viewModel.openSavedDraftForReview()
                },
                clearDraft = viewModel::clearTimelineDraft, cancelExtraction = viewModel::cancelTimelineReconciliation
            )
        )
    }

    if (showStorySmartAnalyzeDialog) {
        SmartAppendStoryDialog(
            hazeState = hazeState,
            preferredConfigId = currentModelOption?.apiConfigId,
            preferredModel = currentModelOption?.modelName ?: currentModel,
            onDismiss = { showStorySmartAnalyzeDialog = false },
            onAppendAndMerge = { chars, scenario, resMap, complete ->
                viewModel.appendAndMergeStoryBundle(chars, scenario, resMap) { success, message ->
                    complete(success, message)
                    if (success) Toast.makeText(context, "已保存到本作品", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (editingQueueItem != null) {
        var draftText by remember(editingQueueItem) { mutableStateOf(editingQueueItem!!.content) }
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { editingQueueItem = null },
            title = { Text("编辑排队消息") },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("消息内容") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 240.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editingQueueItem?.let {
                            viewModel.editQueuedMessage(it.id, draftText)
                        }
                        editingQueueItem = null
                    },
                    enabled = draftText.isNotBlank()
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingQueueItem = null }) {
                    Text("取消")
                }
            }
        )
    }

    if (uiState.suggestedProposal != null) {
        val currentSuggestedProposal = uiState.suggestedProposal!!
        EditableSettingProposalDialog(
            hazeState = hazeState,
            proposal = currentSuggestedProposal,
            onDismiss = { viewModel.dismissProposedSetting() },
            onApply = { chars, sc ->
                viewModel.applyProposedSetting(chars, sc)
            },
            onReExtract = if (!currentSuggestedProposal.sourceText.isNullOrBlank()) {
                {
                    Toast.makeText(context, "正在重新读取并分析故事设定...", Toast.LENGTH_SHORT).show()
                    viewModel.reExtractProposedSetting(
                        onProgress = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                        onNoProposal = { Toast.makeText(context, "重新提取完成，未发现实质性设定变动", Toast.LENGTH_SHORT).show() },
                        onError = { err -> Toast.makeText(context, "识别失败: $err", Toast.LENGTH_LONG).show() }
                    )
                }
            } else null,
            applyErrorMessage = proposedSettingApplyError
        )
    }

    pendingReplyDirection?.let { prompt ->
        if (!replyDirectionDismissed) {
            ReplyDirectionDialog(prompt, hazeState,
                onDecision = { viewModel.answerReplyDirection(prompt, it) },
                onDismiss = { replyDirectionDismissed = true })
        } else {
            androidx.compose.ui.window.Popup(alignment = Alignment.BottomCenter) {
                Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp, modifier = Modifier.padding(16.dp)) {
                    TextButton(onClick = { replyDirectionDismissed = false }) { Text("等待回复方向 · 继续选择") }
                }
            }
        }
    }

    pendingContextFallbackPrompt?.let { promptState ->
        AlertDialog(
            onDismissRequest = {
                viewModel.handleContextFallbackDecision(com.aiassistant.domain.model.ContextFallbackChoice.IGNORE)
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "网络连接受阻与上下文回退",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "由于网络连接不畅或模型连接中断，请求未能正常完成。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "请选择如何处理本次历史上下文：\n• 回退：裁剪部分早期历史上下文并轻量化重试\n• 忽略：保持当前完整上下文，不执行自动回退\n• （当前对话）永久忽略：当前对话后续不再尝试回退，始终保持完整上下文",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.handleContextFallbackDecision(com.aiassistant.domain.model.ContextFallbackChoice.FALLBACK)
                    }
                ) {
                    Text("回退")
                }
            },
            dismissButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            viewModel.handleContextFallbackDecision(com.aiassistant.domain.model.ContextFallbackChoice.IGNORE)
                        }
                    ) {
                        Text("忽略")
                    }
                    TextButton(
                        onClick = {
                            viewModel.handleContextFallbackDecision(com.aiassistant.domain.model.ContextFallbackChoice.PERMANENTLY_IGNORE)
                        }
                    ) {
                        Text("（当前对话）永久忽略")
                    }
                }
            }
        )
    }

    if (showPlotActionDialog) {
        com.aiassistant.ui.screens.roleplay.PlotActionDialog(
            hazeState = hazeState,
            onAction = { action, custom ->
                viewModel.sendPlotAction(action, custom)
            },
            onProposeSetting = {
                val textToAnalyze = if (inputText.isNotBlank()) inputText else {
                    messages.takeLast(4).joinToString("\n") { "${it.role}: ${it.content}" }
                }
                if (textToAnalyze.isNotBlank()) {
                    Toast.makeText(context, "正在结合故事已有设定进行精准分析...", Toast.LENGTH_SHORT).show()
                    viewModel.analyzeAndProposeSettingFromInput(
                        text = textToAnalyze,
                        onProgress = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                        onNoProposal = { Toast.makeText(context, "未能从当前输入中提取到实质性设定变动", Toast.LENGTH_SHORT).show() },
                        onError = { err -> Toast.makeText(context, "识别失败: $err", Toast.LENGTH_SHORT).show() }
                    )
                } else {
                    Toast.makeText(context, "请先在输入框输入设定或剧情文本", Toast.LENGTH_SHORT).show()
                }
            },
            onInPlaceRefine = { preset ->
                val latest = displayMessages.lastOrNull { it.message.role == "assistant" && it.message.id > 0L }?.message
                if (latest != null) {
                    refiningTargetMessage = latest to preset
                } else {
                    Toast.makeText(context, "当前还没有可精修的回复", Toast.LENGTH_SHORT).show()
                }
            },
            onContinueByBeat = { viewModel.continueWithActiveChapterBeats() },
            onRunOocCheck = {
                Toast.makeText(context, "正在进行设定一致性审校…", Toast.LENGTH_SHORT).show()
                viewModel.runOocConsistencyCheck()
                storyManagerTargetSection = "writing"
                showStoryManagerDialog = true
            },
            onDismiss = { showPlotActionDialog = false }
        )
    }

    refiningTargetMessage?.let { (targetMsg, initialPreset) ->
        com.aiassistant.ui.screens.chat.dialogs.InPlaceDiffRefineDialog(
            hazeState = hazeState,
            message = targetMsg,
            initialPreset = initialPreset,
            isRoleplay = uiState.isRoleplay,
            onDismiss = { refiningTargetMessage = null },
            onGenerate = { full, slice, startOffset, whole, presets, instruction, prev, tweak, onRes ->
                viewModel.generateInPlaceRefinement(
                    fullMessageContent = full,
                    targetSlice = slice,
                    targetStartOffset = startOffset,
                    isWholeMessage = whole,
                    selectedPresets = presets,
                    customInstruction = instruction,
                    previousCandidate = prev,
                    followUpTweak = tweak,
                    targetMessageId = targetMsg.id,
                    onResult = onRes
                )
            },
            onApply = { newFullContent ->
                viewModel.applyInPlaceRefinement(targetMsg.id, newFullContent) { res ->
                    res.onSuccess { updatedMsg ->
                        updatedMsg.variantGroupId?.let { gid ->
                            variantSelections[gid] = updatedMsg.variantIndex
                        }
                        refiningTargetMessage = null
                        Toast.makeText(context, "已原地替换（旧版本已保留在版本切换中，随时可撤销）", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, "替换失败：${err.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (showDirectorNoteQuickDialog) {
        com.aiassistant.ui.screens.chat.story.DirectorNoteQuickDialog(
            hazeState = hazeState,
            initialNote = tempSettings.directorNote,
            activeModeChips = tempSettings.activeModeChips,
            onDismiss = { showDirectorNoteQuickDialog = false },
            onSave = { note, chips ->
                viewModel.updateDirectorNoteAndModeChips(note, chips)
            }
        )
    }

    if (showWorldBookInspectorDialog) {
        com.aiassistant.ui.screens.chat.story.WorldBookHitInspectorDialog(
            hazeState = hazeState,
            result = lastWorldBookResult,
            onDismiss = { showWorldBookInspectorDialog = false }
        )
    }

    if (showRenameDialog) {
        EchoGlassDialog(
            onDismissRequest = { if (!isRenaming) showRenameDialog = false },
            title = { Text(if (renameTargetId != conversationId) "重命名分支" else if (uiState.isRoleplay) "重命名故事" else "重命名对话") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    enabled = !isRenaming,
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = renameTargetId
                        val title = renameText.trim()
                        isRenaming = true
                        viewModel.renameConversation(title, targetId) { saved ->
                            isRenaming = false
                            if (saved) {
                                branchSuccessDialog = branchSuccessDialog?.let {
                                    if (it.newConversationId == targetId) it.copy(branchTitle = title) else it
                                }
                                showRenameDialog = false
                            }
                        }
                    },
                    enabled = !isRenaming && renameText.isNotBlank()
                ) {
                    Text(if (isRenaming) "保存中…" else "保存")
                }
            },
            dismissButton = {
                TextButton(enabled = !isRenaming, onClick = { showRenameDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    previewingAttachment?.let { attachment ->
        AttachmentPreviewDialog(
            attachment = attachment,
            hazeState = hazeState,
            onDismiss = { previewingAttachment = null }
        )
    }

    branchSuccessDialog?.takeUnless { showRenameDialog }?.let { dialogState ->
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { branchSuccessDialog = null },
            modifier = Modifier,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.AltRoute,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        "分支创建成功",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "已为您生成包含当前回复及之前完整上下文的新分支：",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = EchoGlassSubPanelShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            if (LocalEchoThemeStyle.current.strongOutline) 1.5.dp else 0.8.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = {},
                            onLongClickLabel = "重命名分支",
                            onLongClick = {
                                renameTargetId = dialogState.newConversationId
                                renameText = dialogState.branchTitle
                                showRenameDialog = true
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = dialogState.branchTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "长按分支名称可重命名。您可以留在当前对话、在新标签页打开，或直接跳转到新分支。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            buttons = {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { branchSuccessDialog = null }
                    ) {
                        Text("确定", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val newId = dialogState.newConversationId
                            branchSuccessDialog = null
                            onOpenInNewTab(newId)
                        }
                    ) {
                        Text("在新标签页打开", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val newId = dialogState.newConversationId
                            branchSuccessDialog = null
                            onNavigateToChat(newId)
                        }
                    ) {
                        Text("跳转到新对话", maxLines = 1)
                    }
                }
            }
        )
    }
}

/** 提示的底色与文字一起进退；保留退场文本，避免消息置空时直接卸载退出动画。 */
@Composable
private fun TransientChatBanner(
    bannerKey: String,
    message: String?,
    content: @Composable (String) -> Unit
) {
    val currentMessage = message?.takeIf { it.isNotBlank() }
    val visibleState = remember(bannerKey) { MutableTransitionState(false) }
    visibleState.targetState = currentMessage != null
    var retainedMessage by remember(bannerKey) { mutableStateOf<String?>(null) }
    if (currentMessage != null) {
        SideEffect { retainedMessage = currentMessage }
    }
    val displayedMessage = currentMessage ?: retainedMessage
    val reducedMotion = com.aiassistant.ui.theme.rememberReducedMotion()

    AnimatedVisibility(
        visibleState = visibleState,
        modifier = Modifier.clipToBounds(),
        enter = if (reducedMotion) {
            EnterTransition.None
        } else {
            slideInVertically(
                animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.standard),
                initialOffsetY = { -it }
            ) + fadeIn(com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.standard))
        },
        exit = if (reducedMotion) {
            ExitTransition.None
        } else {
            shrinkVertically(
                animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
            ) + fadeOut(com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast))
        }
    ) {
        Column {
            Spacer(modifier = Modifier.height(6.dp))
            displayedMessage?.let { content(it) }
        }
    }
}
