@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.aiassistant.ui.screens.chat

import android.net.Uri
import android.graphics.BitmapFactory
import com.aiassistant.ui.components.ImageCropEditDialog
import com.aiassistant.ui.components.CropShapeMode
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import com.aiassistant.domain.model.TimelineNode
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
import com.aiassistant.utils.TimelineReconcileCheckpoint
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.aiassistant.ui.components.EchoTextToolbar
import com.aiassistant.ui.components.EchoTextToolbarHost
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.aiassistant.ui.components.EchoPillSlider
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
import com.aiassistant.utils.FileUtils
import com.aiassistant.utils.RoleplaySmartAnalyzer
import com.aiassistant.utils.RoleplaySmartParser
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
import com.aiassistant.ui.components.echoSwitchColors
import com.aiassistant.ui.screens.roleplay.ConflictAction
import com.aiassistant.ui.theme.EchoTokens


@Composable
fun ChatSettingsDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    tempSettings: TempChatSettings,
    currentPrompt: String?,
    currentOption: ChatModelOption?,
    fallbackModel: String,
    availableOptions: List<ChatModelOption>,
    templates: List<PromptTemplate>,
    sessionMemories: List<MemoryItem> = emptyList(),
    timelineNodes: List<TimelineNode> = emptyList(),
    currentStoryTime: String? = null,
    onUpdateCurrentStoryTime: (String?) -> Unit = {},
    onAddTimelineNode: (timeTag: String, event: String, category: String) -> Unit = { _, _, _ -> },
    onUpdateTimelineNode: (TimelineNode) -> Unit = {},
    onDeleteTimelineNode: (Long) -> Unit = {},
    onClearTimeline: () -> Unit = {},
    isReconcilingTimeline: Boolean = false,
    reconcileTimelineProgress: String? = null,
    hasSavedTimelineDraft: Boolean = false,
    checkpoint: TimelineReconcileCheckpoint? = null,
    newMessagesCountSinceCheckpoint: Int = 0,
    onStartTimelineReconciliation: () -> Unit = {},
    onContinueTimelineReconciliation: () -> Unit = {},
    onReconcileFromCheckpoint: () -> Unit = {},
    onOpenTimelineDraft: () -> Unit = {},
    onClearTimelineDraft: () -> Unit = {},
    onCancelTimelineReconciliation: () -> Unit = {},
    onAddSessionMemory: (String) -> Unit = {},
    onUpdateSessionMemory: (MemoryItem) -> Unit = {},
    onToggleSessionMemory: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteSessionMemory: (Long) -> Unit = {},
    onClearSessionMemories: () -> Unit = {},
    onTempSettingsChange: ((TempChatSettings) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (TempChatSettings, String?) -> Unit,
    onModelSelected: (ChatModelOption) -> Unit,
    onSavePromptTemplate: (String, String) -> Unit,
    onSavePromptTemplateDetailed: ((name: String, content: String, description: String?, category: String) -> Unit)? = null,
    onModelAvatarChanged: () -> Unit,
    onConvertToRoleplay: () -> Unit = {},
    conversationId: Long = 0L,
    currentConversationModelAvatarUri: String? = null,
    onUpdateConversationModelAvatar: ((String?) -> Unit)? = null,
    /** 本对话已收藏的消息（输入与回复），点击可直接跳转回原位置 */
    favorites: List<com.aiassistant.utils.FavoriteMessage> = emptyList(),
    onJumpToFavorite: (Long) -> Unit = {},
    isRoleplay: Boolean = false,
    onOpenWorldBookInspector: (() -> Unit)? = null,
    worldBookHitSummary: String? = null
) {
    val context = LocalContext.current
    val dialogScope = rememberCoroutineScope()
    val dialogContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
    val dialogContentColor = readableTextColorFor(
        background = dialogContainerColor,
        fallbackSurface = MaterialTheme.colorScheme.background
    )
    val dialogSecondaryColor = dialogContentColor.copy(alpha = 0.72f)
    var maxTokens by remember { mutableStateOf(tempSettings.maxTokens.takeIf { it > 0 }?.toString().orEmpty()) }
    var topP by remember { mutableStateOf(tempSettings.topP) }
    var enableThinking by remember { mutableStateOf(tempSettings.enableThinking) }
    var thinkingEffort by remember { mutableStateOf(tempSettings.thinkingEffort) }
    var enableWebSearch by remember { mutableStateOf(tempSettings.enableWebSearch) }
    var enableSessionMemory by remember { mutableStateOf(tempSettings.enableSessionMemory) }
    var enableTimeline by remember { mutableStateOf(tempSettings.enableTimeline) }
    var enableExternalMemory by remember { mutableStateOf(tempSettings.enableExternalMemory) }
    var enableWorldBook by remember { mutableStateOf(tempSettings.enableWorldBook) }
    var enablePersonalization by remember { mutableStateOf(tempSettings.enablePersonalization) }
    var activeWorldBookIds by remember { mutableStateOf(tempSettings.activeWorldBookIds) }
    var enableReplyDirections by remember { mutableStateOf(tempSettings.enableReplyDirections) }
    var replyDirectionCount by remember { mutableIntStateOf(tempSettings.replyDirectionCount.coerceIn(2, 4)) }
    var enableInputInjection by remember { mutableStateOf(tempSettings.enableInputInjection) }
    var inputInjectionTrigger by remember { mutableStateOf(tempSettings.inputInjectionTrigger) }
    // 这些面板的数据会在后台提炼、保存记忆时刷新。状态放在弹窗根部，
    // 避免 LazyColumn item 重组后折叠面板意外恢复为展开。
    var timelineSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var sessionMemorySectionExpanded by rememberSaveable { mutableStateOf(false) }
    var contextWindowTokens by remember { mutableStateOf(tempSettings.contextWindowTokens) }
    var directorNote by remember { mutableStateOf(tempSettings.directorNote) }
    var activeModeChips by remember { mutableStateOf(tempSettings.activeModeChips) }
    var topKText by remember { mutableStateOf(tempSettings.topK?.toString().orEmpty()) }
    var frequencyPenaltyText by remember { mutableStateOf(tempSettings.frequencyPenalty?.toString().orEmpty()) }
    var presencePenaltyText by remember { mutableStateOf(tempSettings.presencePenalty?.toString().orEmpty()) }
    var minPText by remember { mutableStateOf(tempSettings.minP?.toString().orEmpty()) }
    var repetitionPenaltyText by remember { mutableStateOf(tempSettings.repetitionPenalty?.toString().orEmpty()) }
    var stopSequencesText by remember { mutableStateOf(tempSettings.stopSequences.orEmpty()) }
    var seedText by remember { mutableStateOf(tempSettings.seed?.toString().orEmpty()) }
    var extraBodyJsonText by remember { mutableStateOf(tempSettings.extraBodyJson.orEmpty()) }
    var advancedSamplingExpanded by rememberSaveable { mutableStateOf(false) }
    val personalizationSnapshot = remember {
        AiAssistantApp.instance.personalizationManager.getSettings()
    }
    val ordinaryToneToolsEnabled = personalizationSnapshot.ordinaryChatToneToolsEnabled
    val hasConfiguredPersonalizationPrompt = remember(personalizationSnapshot) {
        AiAssistantApp.instance.personalizationManager.buildPrompt() != null
    }
    var promptTextFieldValue by rememberSaveable(conversationId, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = currentPrompt.orEmpty(),
                selection = TextRange(0)
            )
        )
    }
    var lastIncomingPrompt by remember(conversationId) { mutableStateOf(currentPrompt.orEmpty()) }
    LaunchedEffect(currentPrompt) {
        val incomingPrompt = currentPrompt.orEmpty()
        if (promptTextFieldValue.text == lastIncomingPrompt && incomingPrompt != lastIncomingPrompt) {
            promptTextFieldValue = TextFieldValue(
                text = incomingPrompt,
                selection = TextRange(incomingPrompt.length)
            )
        }
        lastIncomingPrompt = incomingPrompt
    }
    var showTemplates by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var settingsTab by rememberSaveable(conversationId) { mutableIntStateOf(0) }
    var avatarRevision by remember { mutableIntStateOf(0) }
    val generationListState = rememberLazyListState()
    val memoryListState = rememberLazyListState()
    val appearanceListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val dialogListState = when (settingsTab) {
        1 -> memoryListState
        2 -> appearanceListState
        3 -> favoritesListState
        else -> generationListState
    }
    val modelOptions = remember(currentOption, fallbackModel, availableOptions) {
        val hasMatch = availableOptions.any { it.sameModelOption(currentOption, fallbackModel) }
        val fallback = if (hasMatch) {
            null
        } else {
            currentOption ?: ChatModelOption(
                apiConfigId = 0,
                configName = "当前对话",
                provider = "",
                apiType = "",
                modelName = fallbackModel
            )
        }
        (availableOptions + listOfNotNull(fallback))
            .filter { it.modelName.isNotBlank() }
            .distinctBy { "${it.apiConfigId}:${it.modelName}" }
    }
    val tuningProfile = remember(currentOption, fallbackModel, enableThinking) {
        chatTuningProfile(currentOption, fallbackModel, enableThinking)
    }
    var temperature by remember {
        mutableStateOf(tempSettings.temperature.coerceIn(0f, tuningProfile.temperatureMax))
    }

    var lastIncomingSettings by remember { mutableStateOf(tempSettings) }
    LaunchedEffect(tempSettings) {
        val previous = lastIncomingSettings
        val local = TempChatSettings(
            temperature = temperature,
            maxTokens = maxTokens.toIntOrNull()?.takeIf { it > 0 } ?: if (maxTokens.isBlank()) 0 else previous.maxTokens,
            topP = topP,
            enableThinking = enableThinking,
            thinkingEffort = thinkingEffort,
            enableWebSearch = enableWebSearch,
            enableSessionMemory = enableSessionMemory,
            enableTimeline = enableTimeline,
            enableExternalMemory = enableExternalMemory,
            enableWorldBook = enableWorldBook,
            enablePersonalization = enablePersonalization,
            enableReplyDirections = enableReplyDirections,
            replyDirectionCount = replyDirectionCount,
            enableInputInjection = enableInputInjection,
            inputInjectionTrigger = inputInjectionTrigger,
            activeWorldBookIds = activeWorldBookIds,
            contextWindowTokens = contextWindowTokens,
            directorNote = directorNote,
            activeModeChips = activeModeChips,
            topK = topKText.toIntOrNull(),
            frequencyPenalty = frequencyPenaltyText.toFloatOrNull(),
            presencePenalty = presencePenaltyText.toFloatOrNull(),
            stopSequences = stopSequencesText.trim().ifBlank { null },
            seed = seedText.toIntOrNull(),
            minP = minPText.toFloatOrNull(),
            repetitionPenalty = repetitionPenaltyText.toFloatOrNull(),
            extraBodyJson = extraBodyJsonText.trim().ifBlank { null }
        )
        val merged = mergeChatSettingsDraft(local, previous, tempSettings)
        // 空白/尚未输入完成的数字也属于草稿，不被外部更新替换。
        if (maxTokens == previous.maxTokens.takeIf { it > 0 }?.toString().orEmpty()) {
            maxTokens = merged.maxTokens.takeIf { it > 0 }?.toString().orEmpty()
        }
        temperature = merged.temperature.coerceIn(0f, tuningProfile.temperatureMax)
        topP = merged.topP
        enableThinking = merged.enableThinking
        thinkingEffort = merged.thinkingEffort
        enableWebSearch = merged.enableWebSearch
        enableSessionMemory = merged.enableSessionMemory
        enableTimeline = merged.enableTimeline
        enableExternalMemory = merged.enableExternalMemory
        enableWorldBook = merged.enableWorldBook
        enablePersonalization = merged.enablePersonalization
        activeWorldBookIds = merged.activeWorldBookIds
        enableReplyDirections = merged.enableReplyDirections
        replyDirectionCount = merged.replyDirectionCount.coerceIn(2, 4)
        enableInputInjection = merged.enableInputInjection
        inputInjectionTrigger = merged.inputInjectionTrigger
        contextWindowTokens = merged.contextWindowTokens
        directorNote = merged.directorNote
        activeModeChips = merged.activeModeChips
        if (topKText == previous.topK?.toString().orEmpty()) topKText = merged.topK?.toString().orEmpty()
        if (frequencyPenaltyText == previous.frequencyPenalty?.toString().orEmpty()) frequencyPenaltyText = merged.frequencyPenalty?.toString().orEmpty()
        if (presencePenaltyText == previous.presencePenalty?.toString().orEmpty()) presencePenaltyText = merged.presencePenalty?.toString().orEmpty()
        if (minPText == previous.minP?.toString().orEmpty()) minPText = merged.minP?.toString().orEmpty()
        if (repetitionPenaltyText == previous.repetitionPenalty?.toString().orEmpty()) repetitionPenaltyText = merged.repetitionPenalty?.toString().orEmpty()
        if (stopSequencesText == previous.stopSequences.orEmpty()) stopSequencesText = merged.stopSequences.orEmpty()
        if (seedText == previous.seed?.toString().orEmpty()) seedText = merged.seed?.toString().orEmpty()
        if (extraBodyJsonText == previous.extraBodyJson.orEmpty()) extraBodyJsonText = merged.extraBodyJson.orEmpty()
        lastIncomingSettings = tempSettings
    }

    fun buildCurrentTempSettings(): TempChatSettings = TempChatSettings(
        temperature = temperature.coerceIn(0f, tuningProfile.temperatureMax),
        maxTokens = maxTokens.toIntOrNull()?.takeIf { it > 0 } ?: 0,
        topP = topP,
        enableThinking = enableThinking,
        thinkingEffort = thinkingEffort,
        enableWebSearch = enableWebSearch,
        enableSessionMemory = enableSessionMemory,
        enableTimeline = enableTimeline,
        enableExternalMemory = enableExternalMemory,
        enableWorldBook = enableWorldBook,
        enablePersonalization = enablePersonalization,
        enableReplyDirections = enableReplyDirections,
        replyDirectionCount = replyDirectionCount,
        enableInputInjection = enableInputInjection,
        inputInjectionTrigger = inputInjectionTrigger,
        activeWorldBookIds = activeWorldBookIds,
        contextWindowTokens = contextWindowTokens,
        directorNote = directorNote.trim(),
        activeModeChips = activeModeChips?.trim()?.ifBlank { null },
        topK = topKText.toIntOrNull()?.coerceIn(1, 500),
        frequencyPenalty = frequencyPenaltyText.toFloatOrNull()?.coerceIn(-2f, 2f),
        presencePenalty = presencePenaltyText.toFloatOrNull()?.coerceIn(-2f, 2f),
        stopSequences = stopSequencesText.trim().ifBlank { null },
        seed = seedText.toIntOrNull(),
        minP = minPText.toFloatOrNull()?.coerceIn(0f, 1f),
        repetitionPenalty = repetitionPenaltyText.toFloatOrNull()?.coerceIn(0.5f, 2.5f),
        extraBodyJson = extraBodyJsonText.trim().ifBlank { null }
    )

    fun notifyTempSettingsChange() {
        // 未填完的触发语只保留在本地草稿，不能通过实时保存启用无效配置。
        if (enableInputInjection && inputInjectionTrigger.isBlank()) return
        onTempSettingsChange?.invoke(buildCurrentTempSettings())
    }

    LaunchedEffect(tuningProfile.temperatureMax) {
        temperature = temperature.coerceIn(0f, tuningProfile.temperatureMax)
    }
    LaunchedEffect(enableThinking, tuningProfile) {
        if (tuningProfile.forcedThinking) enableThinking = true
        val options = tuningProfile.thinkingEfforts
        if (enableThinking && options.isNotEmpty() && options.none { it.value.equals(thinkingEffort, ignoreCase = true) }) {
            thinkingEffort = com.aiassistant.domain.model.ReasoningControls.selected(
                currentOption?.modelName ?: fallbackModel, currentOption?.apiType ?: "openai", enableThinking, thinkingEffort, currentOption?.reasoningCapability
            ).value
        }
    }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    val modelAvatarBitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = context,
        key2 = avatarRevision,
        key3 = currentConversationModelAvatarUri
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (!currentConversationModelAvatarUri.isNullOrBlank()) {
                runCatching {
                    AvatarManager.decodeDownsampledBitmapFromUri(
                        context,
                        Uri.parse(currentConversationModelAvatarUri),
                        maxSidePx = 256
                    )
                }.getOrNull()
            } else {
                AvatarManager.getModelAvatarBitmap(context)
            }
        }
    }
    val modelAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            pendingCropUri = it
        }
    }

    if (pendingCropUri != null) {
        ImageCropEditDialog(
            imageUri = pendingCropUri!!,
            shapeMode = CropShapeMode.CIRCLE,
            title = "裁剪与编辑会话模型头像",
            onDismiss = { pendingCropUri = null },
            onConfirm = { croppedBitmap ->
                pendingCropUri = null
                dialogScope.launch {
                    if (conversationId > 0L && onUpdateConversationModelAvatar != null) {
                        val savedUri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            AvatarManager.saveConversationModelAvatarBitmap(context, conversationId, croppedBitmap)
                        }
                        onUpdateConversationModelAvatar(savedUri)
                    } else {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            AvatarManager.saveModelAvatarBitmap(context, croppedBitmap)
                        }
                        onModelAvatarChanged()
                    }
                    avatarRevision++
                }
            }
        )
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        modifier = Modifier,
        tint = dialogContainerColor,
        containerColor = dialogContainerColor,
        contentColor = dialogContentColor,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("对话设置", style = MaterialTheme.typography.titleLarge, color = dialogContentColor)
                    Text(
                        text = "当前对话配置会直接生效",
                        style = MaterialTheme.typography.bodySmall,
                        color = dialogSecondaryColor
                    )
                }
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScrollableTabRow(
                    selectedTabIndex = settingsTab,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent
                ) {
                    listOf("模型与生成", "提示与记忆", "外观与模式", "收藏").forEachIndexed { index, label ->
                        Tab(
                            selected = settingsTab == index,
                            onClick = { settingsTab = index },
                            text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    state = dialogListState,
                    contentPadding = PaddingValues(end = 2.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                if (settingsTab == 0) {
                    item {
                        ChatSettingsModelSelector(
                            currentOption = currentOption,
                            fallbackModel = fallbackModel,
                            availableOptions = modelOptions,
                            contentColor = dialogContentColor,
                            secondaryColor = dialogSecondaryColor,
                            onModelSelected = onModelSelected
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text("思考模式", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Text(
                                    "支持时按厂商协议传入 reasoning_effort，档位与采样参数随模型自动适配",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dialogSecondaryColor
                                )
                            }
                            Switch(
                                checked = currentOption?.reasoningCapability?.supportsThinking != false && (enableThinking || tuningProfile.forcedThinking),
                                enabled = tuningProfile.thinkingToggleEnabled,
                                onCheckedChange = {
                                    enableThinking = it
                                    notifyTempSettingsChange()
                                },
                                colors = echoSwitchColors(forcedThinking = tuningProfile.forcedThinking)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text("联网", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Text(
                                    "仅对支持联网的API或模型生效",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dialogSecondaryColor
                                )
                            }
                            Switch(
                                checked = enableWebSearch,
                                onCheckedChange = {
                                    enableWebSearch = it
                                    notifyTempSettingsChange()
                                },
                                colors = echoSwitchColors()
                            )
                        }
                    }

                    if (enableThinking && tuningProfile.thinkingEfforts.isNotEmpty()) {
                        item {
                            Column {
                                Text("思考强度", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(tuningProfile.thinkingEfforts) { level ->
                                        val selected = thinkingEffort == level.value
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                thinkingEffort = level.value
                                                notifyTempSettingsChange()
                                            },
                                            colors = echoFilterChipColors(),
                                            border = echoFilterChipBorder(selected),
                                            elevation = echoFilterChipElevation(),
                                            label = {
                                                Text(level.label)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (enableThinking && tuningProfile.noThinkingEffortReason != null) {
                        item {
                            Text(
                                text = tuningProfile.noThinkingEffortReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = dialogSecondaryColor
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("多方向回复", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Switch(checked = enableReplyDirections, onCheckedChange = {
                                    enableReplyDirections = it
                                    notifyTempSettingsChange()
                                }, colors = echoSwitchColors())
                            }
                            Text("发送后先选择回复方向，再展开正式回复。仅当前对话生效，会增加一次模型请求。",
                                style = MaterialTheme.typography.bodySmall, color = dialogSecondaryColor)
                            if (enableReplyDirections) {
                                Text("方向数量", style = MaterialTheme.typography.labelLarge, color = dialogContentColor)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    (2..4).forEach { count ->
                                        FilterChip(selected = replyDirectionCount == count, onClick = {
                                            replyDirectionCount = count
                                            notifyTempSettingsChange()
                                        }, label = { Text("$count 个方向", softWrap = false) },
                                            colors = echoFilterChipColors(), border = echoFilterChipBorder(replyDirectionCount == count))
                                    }
                                }
                                Text("每次还可选“自行决定”或填写“其他”方向。稍后选择可从底部提示继续。",
                                    style = MaterialTheme.typography.bodySmall, color = dialogSecondaryColor)
                            }
                        }
                    }

                    item {
                        Column {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (tuningProfile.temperatureEnabled) {
                                        "温度: ${String.format("%.2f", temperature)}"
                                    } else {
                                        "温度: 思考模式下不可调"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = dialogContentColor
                                )
                                Text(
                                    text = "越低严谨，越高富有想象力",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dialogSecondaryColor
                                )
                            }
                            Slider(
                                value = temperature,
                                onValueChange = { newValue ->
                                    // 精度为0.05（四舍五入防截断跳格）
                                    temperature = Math.round(newValue * 20f) / 20f
                                },
                                valueRange = 0f..tuningProfile.temperatureMax,
                                steps = (tuningProfile.temperatureMax * 20).toInt().coerceAtLeast(1) - 1,
                                enabled = tuningProfile.temperatureEnabled
                            )
                            if (!tuningProfile.temperatureEnabled) {
                                Text(
                                    text = "${tuningProfile.modelLabel} 的思考模式不支持调整温度，发送请求时会自动省略 temperature。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dialogSecondaryColor
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("精确", style = MaterialTheme.typography.labelSmall, color = dialogSecondaryColor)
                                Text("平衡", style = MaterialTheme.typography.labelSmall, color = dialogSecondaryColor)
                                Text("发散", style = MaterialTheme.typography.labelSmall, color = dialogSecondaryColor)
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("最大 Token 数", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Text("限制单次回复的最大生成长度", style = MaterialTheme.typography.labelSmall, color = dialogSecondaryColor)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = maxTokens,
                                    onValueChange = { value -> maxTokens = value.filter { it.isDigit() }.take(6) },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("默认 4096") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                )
                                Surface(
                                    modifier = Modifier.height(54.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = echoGlassPalette().control,
                                    contentColor = dialogSecondaryColor,
                                    border = BorderStroke(1.dp, echoGlassPalette().outline),
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("tokens", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Text(
                                "默认 4096 tokens。留空会使用模型或全局配置的默认值。",
                                style = MaterialTheme.typography.labelSmall,
                                color = dialogSecondaryColor
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "上下文上限",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = dialogContentColor
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (contextWindowTokens != null) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                           else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (contextWindowTokens != null) "已自定义" else "跟随模型",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (contextWindowTokens != null) MaterialTheme.colorScheme.tertiary
                                               else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            val presets = listOf(
                                Pair("跟随模型", null),
                                Pair("32K", 32_768),
                                Pair("64K", 65_536),
                                Pair("128K", 131_072),
                                Pair("200K", 200_000),
                                Pair("1M", 1_000_000),
                                Pair("2M", 2_000_000)
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(presets) { (label, tokens) ->
                                    val isSelected = contextWindowTokens == tokens
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            contextWindowTokens = tokens
                                            notifyTempSettingsChange()
                                        },
                                        label = {
                                            Text(label, style = MaterialTheme.typography.labelSmall)
                                        },
                                        leadingIcon = if (isSelected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                        } else null
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = contextWindowTokens?.toString().orEmpty(),
                                    onValueChange = { value ->
                                        val digits = value.filter { it.isDigit() }.take(7)
                                        contextWindowTokens = digits.toIntOrNull()
                                        notifyTempSettingsChange()
                                    },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("留空表示跟随模型默认") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                )
                                Surface(
                                    modifier = Modifier.height(54.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = echoGlassPalette().control,
                                    contentColor = dialogSecondaryColor,
                                    border = BorderStroke(1.dp, echoGlassPalette().outline),
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("tokens", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Text(
                                "仅对当前对话生效，不影响该模型在其他会话的限制；超限自动降级保护也仅在此对话生效。",
                                style = MaterialTheme.typography.labelSmall,
                                color = dialogSecondaryColor
                            )
                        }
                    }

                    item {
                        Column {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Top P: ${String.format("%.2f", topP)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = dialogContentColor
                                )
                                Text("核采样概率阈值，控制用词发散程度", style = MaterialTheme.typography.labelSmall, color = dialogSecondaryColor)
                            }
                            Slider(
                                value = topP,
                                onValueChange = { newValue ->
                                    topP = Math.round(newValue * 20f) / 20f
                                },
                                valueRange = 0f..1f,
                                steps = 19
                            )
                        }
                    }

                    item {
                        EchoGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = EchoTokens.Radius.shapeMd,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .echoShapeClick(EchoTokens.Radius.shapeSm) {
                                            advancedSamplingExpanded = !advancedSamplingExpanded
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "高级采样参数（可选）",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = dialogContentColor
                                        )
                                        Text(
                                            text = "Top K / 重复惩罚 / Min-P / 停止词 / Seed / 扩展 JSON，留空跟随服务端默认",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dialogSecondaryColor
                                        )
                                    }
                                    Icon(
                                        imageVector = if (advancedSamplingExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = dialogSecondaryColor
                                    )
                                }

                                AnimatedVisibility(visible = advancedSamplingExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = topKText,
                                                onValueChange = { topKText = it.filter { ch -> ch.isDigit() }.take(3) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("Top K") },
                                                placeholder = { Text("如 40") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                            OutlinedTextField(
                                                value = minPText,
                                                onValueChange = { minPText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("Min P") },
                                                placeholder = { Text("0.0~1.0") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = frequencyPenaltyText,
                                                onValueChange = { frequencyPenaltyText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' }.take(6) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("频率惩罚") },
                                                placeholder = { Text("-2~2") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                            OutlinedTextField(
                                                value = presencePenaltyText,
                                                onValueChange = { presencePenaltyText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' }.take(6) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("话题惩罚") },
                                                placeholder = { Text("-2~2") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = repetitionPenaltyText,
                                                onValueChange = { repetitionPenaltyText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("重复惩罚") },
                                                placeholder = { Text("1.0~1.2") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                            OutlinedTextField(
                                                value = seedText,
                                                onValueChange = { seedText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(10) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text("随机种子 Seed") },
                                                placeholder = { Text("留空随机") },
                                                singleLine = true,
                                                shape = EchoTokens.Radius.shapeSm,
                                                colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = stopSequencesText,
                                            onValueChange = { stopSequencesText = it },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("停止词（逗号或换行分隔）") },
                                            placeholder = { Text("如 ###, [END]") },
                                            singleLine = true,
                                            shape = EchoTokens.Radius.shapeSm,
                                            colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                        )
                                        OutlinedTextField(
                                            value = extraBodyJsonText,
                                            onValueChange = { extraBodyJsonText = it },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("高级透传 JSON（OpenAI 兼容渠道）") },
                                            placeholder = { Text("{\"top_a\": 0.2}") },
                                            minLines = 2,
                                            maxLines = 4,
                                            shape = EchoTokens.Radius.shapeSm,
                                            colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (settingsTab == 1) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "输入注入回复",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = dialogContentColor
                                )
                                Switch(
                                    checked = enableInputInjection,
                                    onCheckedChange = {
                                        enableInputInjection = it
                                        notifyTempSettingsChange()
                                    },
                                    colors = echoSwitchColors()
                                )
                            }
                            Text(
                                "输入仍显示为你的消息；后台将原文隔两个换行追加到上一条模型回复，再发送自定义触发语。",
                                style = MaterialTheme.typography.bodySmall,
                                color = dialogSecondaryColor
                            )
                            Text(
                                "缓存提示：开启后每轮都会改写上一条回复内容，服务端前缀缓存只能命中更早的历史轮次。",
                                style = MaterialTheme.typography.labelSmall,
                                color = dialogSecondaryColor.copy(alpha = 0.85f)
                            )
                            if (enableInputInjection) {
                                OutlinedTextField(
                                    value = inputInjectionTrigger,
                                    onValueChange = {
                                        inputInjectionTrigger = it
                                        notifyTempSettingsChange()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("自定义触发语") },
                                    placeholder = { Text("输入实际发送给模型的文字") },
                                    minLines = 3,
                                    maxLines = 8,
                                    isError = inputInjectionTrigger.isBlank(),
                                    supportingText = {
                                        Text(if (inputInjectionTrigger.isBlank()) "请填写触发语后保存，不能仅为空格或换行。" else "仅当前对话生效，触发语不会替换界面中显示的输入。")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                )
                            }
                        }
                    }

                    item {
                        ChatSettingsSystemPromptSection(
                            promptTextFieldValue = promptTextFieldValue,
                            onPromptChange = { promptTextFieldValue = it },
                            hasTemplates = templates.isNotEmpty(),
                            contentColor = dialogContentColor,
                            secondaryColor = dialogSecondaryColor,
                            onChooseTemplate = { showTemplates = true },
                            onSaveTemplate = { showSaveDialog = true }
                        )
                    }

                    if (!isRoleplay) {
                        item {
                            EchoGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = EchoTokens.Radius.shapeMd,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "“关于我”与自定义偏好",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = dialogContentColor
                                        )
                                        Text(
                                            text = when {
                                                !personalizationSnapshot.enabled ->
                                                    "本会话开关默认关闭；当前已在「设置 → 提示词与记忆」中关闭全局总开关，开启全局总开关后此处才会注入。"
                                                !hasConfiguredPersonalizationPrompt ->
                                                    "开启后将注入全局设置中的「关于我」与自定义偏好作为通用背景引导；默认关闭，当前全局偏好尚未填写内容。"
                                                else ->
                                                    "开启后将设置中的「关于我」与自定义偏好注入本对话作为通用背景引导；默认关闭，避免跨场景串味。"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = dialogSecondaryColor
                                        )
                                    }
                                    com.aiassistant.ui.components.EchoSwitch(
                                        checked = enablePersonalization,
                                        onCheckedChange = {
                                            enablePersonalization = it
                                            notifyTempSettingsChange()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ChatSettingsSessionMemorySection(
                            sessionMemories = sessionMemories,
                            contentColor = dialogContentColor,
                            secondaryColor = dialogSecondaryColor,
                            enableSessionMemory = enableSessionMemory,
                            onEnableSessionMemoryChange = {
                                enableSessionMemory = it
                                notifyTempSettingsChange()
                            },
                            hazeState = hazeState,
                            onAddMemory = onAddSessionMemory,
                            onUpdateMemory = onUpdateSessionMemory,
                            onToggleMemory = onToggleSessionMemory,
                            onDeleteMemory = onDeleteSessionMemory,
                            onClearMemories = onClearSessionMemories,
                            isExpanded = sessionMemorySectionExpanded,
                            onExpandedChange = { sessionMemorySectionExpanded = it }
                        )
                    }

                    item {
                        ChatSettingsTimelineSection(
                            timelineNodes = timelineNodes,
                            currentStoryTime = currentStoryTime,
                            contentColor = dialogContentColor,
                            secondaryColor = dialogSecondaryColor,
                            enableTimeline = enableTimeline,
                            onEnableTimelineChange = {
                                enableTimeline = it
                                notifyTempSettingsChange()
                            },
                            hazeState = hazeState,
                            isReconcilingTimeline = isReconcilingTimeline,
                            reconcileTimelineProgress = reconcileTimelineProgress,
                            hasSavedTimelineDraft = hasSavedTimelineDraft,
                            checkpoint = checkpoint,
                            newMessagesCountSinceCheckpoint = newMessagesCountSinceCheckpoint,
                            onStartTimelineReconciliation = onStartTimelineReconciliation,
                            onContinueTimelineReconciliation = onContinueTimelineReconciliation,
                            onReconcileFromCheckpoint = onReconcileFromCheckpoint,
                            onOpenTimelineDraft = onOpenTimelineDraft,
                            onClearTimelineDraft = onClearTimelineDraft,
                            onCancelTimelineReconciliation = onCancelTimelineReconciliation,
                            onUpdateCurrentStoryTime = onUpdateCurrentStoryTime,
                            onAddTimelineNode = onAddTimelineNode,
                            onUpdateTimelineNode = onUpdateTimelineNode,
                            onDeleteTimelineNode = onDeleteTimelineNode,
                            onClearTimeline = onClearTimeline,
                            isExpanded = timelineSectionExpanded,
                            onExpandedChange = { timelineSectionExpanded = it }
                        )
                    }

                    if (isRoleplay || ordinaryToneToolsEnabled) {
                        item {
                            EchoGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = EchoTokens.Radius.shapeMd,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "导演便签与快捷风格芯片",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = dialogContentColor
                                    )
                                    Text(
                                        text = "注入在上下文最末端（Zone 3），随改随生效且不会破坏长对话前缀缓存。",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dialogSecondaryColor
                                    )
                                    val selectedIds = remember(activeModeChips) {
                                        activeModeChips.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        com.aiassistant.domain.model.EchoModeChip.entries.forEach { chip ->
                                            val isSelected = chip.id in selectedIds
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    val next = if (isSelected) selectedIds - chip.id else selectedIds + chip.id
                                                    activeModeChips = next.joinToString(",").ifBlank { null }
                                                    notifyTempSettingsChange()
                                                },
                                                label = { Text(chip.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = echoFilterChipColors(),
                                                border = echoFilterChipBorder(isSelected)
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = directorNote,
                                        onValueChange = { directorNote = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("本会话导演便签（可选）") },
                                        placeholder = { Text("例如：本轮节奏放慢、多用短句、不要提前揭晓悬念…") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = EchoTokens.Radius.shapeSm,
                                        colors = glassTextFieldColors(dialogContentColor, dialogSecondaryColor, dialogContainerColor)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ChatSettingsWorldBookAndExternalMemorySection(
                            enableExternalMemory = enableExternalMemory,
                            onEnableExternalMemoryChange = {
                                enableExternalMemory = it
                                notifyTempSettingsChange()
                            },
                            enableWorldBook = enableWorldBook,
                            onEnableWorldBookChange = {
                                enableWorldBook = it
                                notifyTempSettingsChange()
                            },
                            activeWorldBookIds = activeWorldBookIds,
                            onActiveWorldBookIdsChange = {
                                activeWorldBookIds = it
                                notifyTempSettingsChange()
                            },
                            contentColor = dialogContentColor,
                            secondaryColor = dialogSecondaryColor,
                            hazeState = hazeState
                        )
                        if (enableWorldBook && onOpenWorldBookInspector != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onOpenWorldBookInspector,
                                modifier = Modifier.fillMaxWidth(),
                                shape = EchoTokens.Radius.shapeSm
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(worldBookHitSummary?.takeIf { it.isNotBlank() } ?: "查看本轮世界书命中透视")
                            }
                        }
                    }
                }

                if (settingsTab == 2) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("模型头像", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val resolvedModelAvatar = modelAvatarBitmap
                                    if (resolvedModelAvatar != null) {
                                        Image(
                                            bitmap = resolvedModelAvatar.asImageBitmap(),
                                            contentDescription = "模型头像",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.deepseek),
                                            contentDescription = "默认模型头像",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            !currentConversationModelAvatarUri.isNullOrBlank() -> "当前使用本会话专属自定义头像（仅限本会话）"
                                            modelAvatarBitmap != null -> "当前使用全局自定义模型头像"
                                            else -> "当前使用 deepseek 默认头像"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = dialogSecondaryColor
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = { modelAvatarPicker.launch("image/*") },
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text("更换", maxLines = 1)
                                        }
                                        if (modelAvatarBitmap != null || !currentConversationModelAvatarUri.isNullOrBlank()) {
                                            TextButton(
                                                onClick = {
                                                    dialogScope.launch {
                                                        if (conversationId > 0L && onUpdateConversationModelAvatar != null) {
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                AvatarManager.deleteConversationModelAvatar(context, currentConversationModelAvatarUri)
                                                            }
                                                            onUpdateConversationModelAvatar(null)
                                                        } else {
                                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                AvatarManager.deleteModelAvatar(context)
                                                            }
                                                            onModelAvatarChanged()
                                                        }
                                                        avatarRevision++
                                                    }
                                                }
                                            ) {
                                                Text("恢复默认", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isRoleplay) {
                        item {
                            EchoGlassCard(
                                onClick = onConvertToRoleplay,
                                modifier = Modifier.fillMaxWidth(),
                                shape = EchoTokens.Radius.shapeMd,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("转为角色扮演 / 故事创作", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                        Text("平滑升级为故事会话，解锁角色卡、世界观与剧情推进指令", style = MaterialTheme.typography.bodySmall, color = dialogSecondaryColor)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = dialogSecondaryColor)
                                }
                            }
                        }
                    }
                }
                if (settingsTab == 3) {
                    if (favorites.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("本对话还没有收藏", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Text(
                                    "在任意输入或回复下方的星标按钮即可收藏；收藏后可在这里点击直接跳回原位置。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dialogSecondaryColor
                                )
                            }
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("本对话收藏 · ${favorites.size}", style = MaterialTheme.typography.titleSmall, color = dialogContentColor)
                                Text(
                                    "点击任一收藏可关闭设置并定位到该条消息",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dialogSecondaryColor
                                )
                            }
                        }
                        items(items = favorites, key = { "chat_favorite_${it.messageId}" }) { favorite ->
                            val isUserFavorite = favorite.role == "user"
                            EchoGlassCard(
                                onClick = {
                                    onDismiss()
                                    onJumpToFavorite(favorite.messageId)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = EchoTokens.Radius.shapeMd,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isUserFavorite) "我的输入" else "模型回复",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = formatMessageClock(favorite.messageCreatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dialogSecondaryColor
                                        )
                                    }
                                    Text(
                                        text = favorite.content.replace('\n', ' ').trim(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = dialogContentColor,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "点击跳转到该消息",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        },
        buttons = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
                Button(
                    enabled = !enableInputInjection || inputInjectionTrigger.isNotBlank(),
                    onClick = {
                        onSave(buildCurrentTempSettings(), promptTextFieldValue.text.ifBlank { null })
                    }
                ) {
                    Text("保存")
                }
            }
        }
    )

    if (showTemplates) {
        TemplateListDialog(
            hazeState = hazeState,
            templates = templates,
            onDismiss = { showTemplates = false },
            onSelect = { template ->
                promptTextFieldValue = TextFieldValue(
                    text = template.content,
                    selection = TextRange(template.content.length)
                )
                showTemplates = false
            }
        )
    }

    if (showSaveDialog) {
        SaveTemplateDialog(
            hazeState = hazeState,
            content = promptTextFieldValue.text,
            onDismiss = { showSaveDialog = false },
            onSave = { name, content ->
                onSavePromptTemplate(name, content)
                showSaveDialog = false
            },
            onSaveDetailed = { name, content, description, category ->
                if (onSavePromptTemplateDetailed != null) {
                    onSavePromptTemplateDetailed(name, content, description, category)
                } else {
                    onSavePromptTemplate(name, content)
                }
                showSaveDialog = false
            }
        )
    }
}
