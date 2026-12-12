package com.aiassistant.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.aiassistant.AiAssistantApp
import com.aiassistant.domain.model.*
import com.aiassistant.utils.TimelineMemoryHelper
import com.aiassistant.utils.TimelineReconcileResult
import com.aiassistant.utils.TimelineEventItem
import com.aiassistant.utils.TimelineCategory
import com.aiassistant.utils.AtemporalSettingItem
import com.aiassistant.utils.TimelineDraftManager
import com.aiassistant.utils.TimelineReconcileDraft
import com.aiassistant.utils.TimelineReconcileCheckpoint
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.data.repository.ChatGenerationManager
import com.aiassistant.data.repository.AutoTimelineUpdateResult
import com.google.gson.Gson
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * v2.6.8 需求 4：上下文回退待确认提示的最长等待时间（5 分钟）。
 * 生成过程中用户返回首页/切换对话时提示会保留在 Application 级会话上，重进会话仍可应答；
 * 若长时间无人应答，则按应用既有默认策略（压缩上下文后重试）放行，
 * 保证「连接与回复」绝不会因为一个无人应答的弹窗而永久挂起。
 */
private const val CONTEXT_FALLBACK_PROMPT_TIMEOUT_MS = 300_000L

class ChatViewModel(private val conversationId: Long) : ViewModel() {
    private val repository = AiAssistantApp.instance.repository
    private val personalizationManager = AiAssistantApp.instance.personalizationManager
    private val gson = Gson()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // 正在回复时的输入排队系统（需求 6）
    private val _messageQueue = MutableStateFlow<List<QueuedMessage>>(emptyList())
    val messageQueue: StateFlow<List<QueuedMessage>> = _messageQueue.asStateFlow()

    private val _isQueuePaused = MutableStateFlow(false)
    val isQueuePaused: StateFlow<Boolean> = _isQueuePaused.asStateFlow()

    private val _currentResponse = MutableStateFlow("")
    val currentResponse: StateFlow<String> = _currentResponse.asStateFlow()

    private val _currentThinking = MutableStateFlow("")
    val currentThinking: StateFlow<String> = _currentThinking.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _creatingBranchMessageId = MutableStateFlow<Long?>(null)
    val creatingBranchMessageId: StateFlow<Long?> = _creatingBranchMessageId.asStateFlow()

    // 可用模型列表，包含 API 配置来源，允许在同一对话里跨 API 切换。
    private val _availableModelOptions = MutableStateFlow<List<ChatModelOption>>(emptyList())
    val availableModelOptions: StateFlow<List<ChatModelOption>> = _availableModelOptions.asStateFlow()

    // 当前选择的模型（临时，仅当前对话有效）
    private val _currentModel = MutableStateFlow<String?>(null)
    val currentModel: StateFlow<String?> = _currentModel.asStateFlow()

    private val _currentModelOption = MutableStateFlow<ChatModelOption?>(null)
    val currentModelOption: StateFlow<ChatModelOption?> = _currentModelOption.asStateFlow()

    // 临时设置（仅当前对话有效）
    private val _tempSettings = MutableStateFlow(TempChatSettings())
    val tempSettings: StateFlow<TempChatSettings> = _tempSettings.asStateFlow()

    // 是否使用临时设置
    private val _useTempSettings = MutableStateFlow(true)
    val useTempSettings: StateFlow<Boolean> = _useTempSettings.asStateFlow()

    // 提示词模板列表
    private val _promptTemplates = MutableStateFlow<List<PromptTemplate>>(emptyList())
    val promptTemplates: StateFlow<List<PromptTemplate>> = _promptTemplates.asStateFlow()

    private val _contextUsage = MutableStateFlow(ContextUsageUiState())
    val contextUsage: StateFlow<ContextUsageUiState> = _contextUsage.asStateFlow()
    private val _promptCacheSnapshot = MutableStateFlow<com.aiassistant.data.repository.helpers.PromptCacheHelper.PromptCacheSnapshot?>(null)
    val promptCacheSnapshot: StateFlow<com.aiassistant.data.repository.helpers.PromptCacheHelper.PromptCacheSnapshot?> = _promptCacheSnapshot.asStateFlow()
    private val _lastWorldBookResult = MutableStateFlow<WorldBookActivation.Result?>(null)
    val lastWorldBookResult: StateFlow<WorldBookActivation.Result?> = _lastWorldBookResult.asStateFlow()
    private val _oocCheckResult = MutableStateFlow<OocCheckResult?>(null)
    val oocCheckResult: StateFlow<OocCheckResult?> = _oocCheckResult.asStateFlow()
    private val _isRunningOocCheck = MutableStateFlow(false)
    val isRunningOocCheck: StateFlow<Boolean> = _isRunningOocCheck.asStateFlow()
    private val _chatVars = MutableStateFlow<Map<String, String>>(emptyMap())
    val chatVars: StateFlow<Map<String, String>> = _chatVars.asStateFlow()
    private val _isAnalyzingBook = MutableStateFlow(false)
    val isAnalyzingBook: StateFlow<Boolean> = _isAnalyzingBook.asStateFlow()
    private val _bookAnalysisProgress = MutableStateFlow<String?>(null)
    val bookAnalysisProgress: StateFlow<String?> = _bookAnalysisProgress.asStateFlow()
    private var bookAnalysisJob: Job? = null

    val storyChapters: StateFlow<List<StoryChapter>> = repository.getStoryChaptersFlow(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val foreshadowings: StateFlow<List<ForeshadowingItem>> = repository.getForeshadowingsFlow(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val regexRules: StateFlow<List<RegexRuleEntity>> = repository.getAllRegexRulesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var contextOperationJob: Job? = null
    // Saving a selected policy survives cancellation of its optional summary request.
    private var compressionSettingsSaveJob: Deferred<Unit>? = null
    private var contextUsageRefreshJob: Job? = null

    private val _messageModelMap = MutableStateFlow<Map<Long, String>>(emptyMap())
    val messageModelMap: StateFlow<Map<Long, String>> = _messageModelMap.asStateFlow()
    private val runtimeMessageModelMap = java.util.concurrent.ConcurrentHashMap<Long, String>()

    // 智能记忆提取待确认候选
    private val _pendingMemoryCandidate = MutableStateFlow<com.aiassistant.domain.model.PendingMemoryCandidate?>(null)
    val pendingMemoryCandidate: StateFlow<com.aiassistant.domain.model.PendingMemoryCandidate?> = _pendingMemoryCandidate.asStateFlow()

    // 网络波动与上下文回退提示
    private val _pendingContextFallbackPrompt = MutableStateFlow<com.aiassistant.domain.model.ContextFallbackPromptState?>(null)
    val pendingContextFallbackPrompt: StateFlow<com.aiassistant.domain.model.ContextFallbackPromptState?> = _pendingContextFallbackPrompt.asStateFlow()
    private val _pendingReplyDirection = MutableStateFlow<ReplyDirectionPrompt?>(null)
    val pendingReplyDirection: StateFlow<ReplyDirectionPrompt?> = _pendingReplyDirection.asStateFlow()

    fun answerReplyDirection(prompt: ReplyDirectionPrompt, decision: ReplyDirectionDecision) {
        val session = ChatGenerationManager.getSession(conversationId) ?: return
        if (session.pendingReplyDirection.value === prompt) session.answerReplyDirection(decision)
    }

    private suspend fun awaitReplyDirection(
        session: ChatGenerationManager.ActiveSession,
        directions: List<ReplyDirection>,
        error: String? = null
    ): ReplyDirectionDecision = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        val prompt = ReplyDirectionPrompt(directions, error) { decision ->
            if (continuation.isActive) continuation.resumeWith(Result.success(decision))
        }
        session._isConnecting.value = false
        session.setStatus(if (error == null) "等待选择回复方向" else "回复方向生成失败，等待处理")
        _reconnectStatus.value = session.reconnectStatus.value
        session.pendingReplyDirection.value = prompt
        _pendingReplyDirection.value = prompt
        continuation.invokeOnCancellation {
            session.pendingReplyDirection.value = null
            if (ChatGenerationManager.isCurrentSession(conversationId, session)) _pendingReplyDirection.value = null
        }
    }

    fun handleContextFallbackDecision(choice: com.aiassistant.domain.model.ContextFallbackChoice) {
        val localPrompt = _pendingContextFallbackPrompt.value
        _pendingContextFallbackPrompt.value = null
        // v2.6.8 需求 4：提示真实归属是 Application 级会话（用户离开会话页后重进，新 ViewModel 也能应答），
        // 因此优先由会话应答，确保等待中的请求协程一定会被唤醒，不再永久挂起
        val session = ChatGenerationManager.getSession(conversationId)
        val sessionPrompt = session?.pendingContextFallbackPrompt?.value
        when {
            sessionPrompt != null -> session.answerContextFallbackPrompt(choice)
            localPrompt != null -> localPrompt.onDecision(choice)
        }
    }

    // 思考链翻译状态
    private val _translatingMessageIds = MutableStateFlow<Set<Long>>(emptySet())
    val translatingMessageIds: StateFlow<Set<Long>> = _translatingMessageIds.asStateFlow()

    // 本会话专属记忆列表（仅存放纯净设定与规则）
    val sessionMemories: StateFlow<List<MemoryItem>> = repository.getConversationMemories(conversationId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 本会话独立时间线节点流（单一独立存放时间与关键事件）
    val timelineNodes: StateFlow<List<TimelineNode>> = repository.getTimelineNodesFlow(conversationId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 全量历史时间轴梳理与校对状态
    private val _isReconcilingTimeline = MutableStateFlow(false)
    val isReconcilingTimeline: StateFlow<Boolean> = _isReconcilingTimeline.asStateFlow()
    private val _isApplyingTimeline = MutableStateFlow(false)
    val isApplyingTimeline: StateFlow<Boolean> = _isApplyingTimeline.asStateFlow()

    private val _timelineReconcileResult = MutableStateFlow<TimelineReconcileResult?>(null)
    val timelineReconcileResult: StateFlow<TimelineReconcileResult?> = _timelineReconcileResult.asStateFlow()

    private val _showTimelineReconcileDialog = MutableStateFlow(false)
    val showTimelineReconcileDialog: StateFlow<Boolean> = _showTimelineReconcileDialog.asStateFlow()

    private var timelineReconcileJob: Job? = null
    private var lastReconcileFromCheckpoint: Boolean = false
    private val _timelineReconcileProgress = MutableStateFlow<String?>(null)
    val timelineReconcileProgress: StateFlow<String?> = _timelineReconcileProgress.asStateFlow()

    private val _timelineUpdateNotice = MutableStateFlow<String?>(null)
    val timelineUpdateNotice: StateFlow<String?> = _timelineUpdateNotice.asStateFlow()

    private val _settingApplyNotice = MutableStateFlow<SettingApplyNotice?>(null)
    val settingApplyNotice: StateFlow<SettingApplyNotice?> = _settingApplyNotice.asStateFlow()

    private val _timelineApplyError = MutableStateFlow<String?>(null)
    val timelineApplyError: StateFlow<String?> = _timelineApplyError.asStateFlow()

    private val _proposedSettingApplyError = MutableStateFlow<String?>(null)
    val proposedSettingApplyError: StateFlow<String?> = _proposedSettingApplyError.asStateFlow()

    private val _pendingTimelineBasisConflict = MutableStateFlow<PendingTimelineBasisConflict?>(null)
    val pendingTimelineBasisConflict: StateFlow<PendingTimelineBasisConflict?> = _pendingTimelineBasisConflict.asStateFlow()

    // 时间线变动待确认提案（需求 1：自动识别需用户确认）
    val pendingTimelineProposal: StateFlow<AutoTimelineUpdateResult?> =
        ChatGenerationManager.timelineProposals(conversationId).map { it.firstOrNull() }
            .stateIn(viewModelScope, SharingStarted.Eagerly,
                ChatGenerationManager.timelineProposals(conversationId).value.firstOrNull())
    val timelineExtractionCount: StateFlow<Int> = ChatGenerationManager.timelineExtractionCount(conversationId)

    // 实时梳理草稿（需求 4：实时可见与断点续梳）
    // v2.7.3 流畅度：草稿/检查点文件读取从构造期主线程迁到 IO 协程异步回填
    // （原先每次进入聊天页都在主线程做 2 次磁盘读 + Gson 解析）
    private val _liveReconcileDraft = MutableStateFlow<TimelineReconcileDraft?>(null)
    val liveReconcileDraft: StateFlow<TimelineReconcileDraft?> = _liveReconcileDraft.asStateFlow()

    // 时间线梳理断点检查点（需求 1：记录上次梳理到的对话节点）
    private val _timelineCheckpoint = MutableStateFlow<TimelineReconcileCheckpoint?>(null)
    val timelineCheckpoint: StateFlow<TimelineReconcileCheckpoint?> = _timelineCheckpoint.asStateFlow()

    private val _showDraftDialog = MutableStateFlow(false)
    val showDraftDialog: StateFlow<Boolean> = _showDraftDialog.asStateFlow()

    private fun postSettingApplyNotice(
        message: String,
        tone: SettingApplyNoticeTone,
        showInspectAction: Boolean = tone != SettingApplyNoticeTone.Error
    ) {
        _timelineUpdateNotice.value = message
        _settingApplyNotice.value = SettingApplyNotice(
            message = message,
            tone = tone,
            showInspectAction = showInspectAction
        )
    }

    fun dismissTimelineUpdateNotice() {
        _timelineUpdateNotice.value = null
        _settingApplyNotice.value = null
    }

    fun dismissTimelineProposal(proposal: AutoTimelineUpdateResult? = pendingTimelineProposal.value) {
        if (proposal == null || _pendingTimelineBasisConflict.value?.proposal?.proposalId == proposal.proposalId) {
            _pendingTimelineBasisConflict.value = null
        }
        ChatGenerationManager.dismissTimelineProposal(conversationId, proposal)
    }

    fun openDraftDialog() {
        _showDraftDialog.value = true
    }

    fun closeDraftDialog() {
        _showDraftDialog.value = false
    }

    fun cancelTimelineReconciliation() {
        timelineReconcileJob?.cancel()
        timelineReconcileJob = null
        _isReconcilingTimeline.value = false
        _timelineReconcileProgress.value = null
    }

    private var activeAssistantVariantGroupId: String? = null
    private var activeAssistantVariantIndex: Int = 1

    private var conversation: Conversation? = null
    private var apiConfig: ApiConfig? = null
    private var generationJob: Job? = null
    private var systemPromptSaveJob: Job? = null
    private var settingsSaveJob: Job? = null
    private var storySettingsSaveJob: Job? = null
    private var modeChipsSaveJob: Job? = null
    private var attachedSessionJob: Job? = null
    private val storySettingsSaveMutex = Mutex()
    private var isMessageSaved = false
    @Volatile private var isUserStopping = false
    private var isPrivateConversation = false
    private var privateExitHandled = false

    /**
     * 实时 Key 尝试报错明细（需求 v2.7.0-3）：
     * 生成过程中每个 Key 失败即刻入流，流式气泡下方实时渲染错误明细，无需手动暂停后才能看到
     */
    private val _keyAttemptErrors = MutableStateFlow<List<String>>(emptyList())
    val keyAttemptErrors: StateFlow<List<String>> = _keyAttemptErrors.asStateFlow()

    /**
     * 生成锚点（v2.6.5）：触发本轮生成的用户消息 id 及其 user 分组 id。
     * 流式回复气泡钉在该用户消息之后挂载——删除同一位置的其他回复（错误占位、旧 variant）
     * 不会移动正在连接/输出的回复的位置；生成结束后清空。
     */
    private val _generatingAnchor = MutableStateFlow<GeneratingAnchor?>(null)
    val generatingAnchor: StateFlow<GeneratingAnchor?> = _generatingAnchor.asStateFlow()

    private fun applyGeneratingAnchor(userMessageId: Long?, userGroupId: String? = null) {
        if (userMessageId == null || userMessageId <= 0L) {
            _generatingAnchor.value = null
            return
        }
        val group = userGroupId ?: _messages.value.firstOrNull { it.id == userMessageId }
            ?.variantGroupId?.takeIf { it.endsWith("_user") }
        _generatingAnchor.value = GeneratingAnchor(userMessageId = userMessageId, userGroupId = group)
    }

    private fun attachToActiveGenerationSession() {
        val activeSession = ChatGenerationManager.getSession(conversationId) ?: return
        if (activeSession.isGenerating.value) {
            _isGenerating.value = true
            _currentResponse.value = activeSession.currentResponse.value
            _currentThinking.value = activeSession.currentThinking.value
            _reconnectStatus.value = activeSession.reconnectStatus.value
            _error.value = activeSession.error.value
            generationJob = activeSession.generationJob
            // 恢复生成锚点，保证重进会话后流式气泡仍钉在触发本轮的用户消息之后
            applyGeneratingAnchor(activeSession.anchorUserMessageId, activeSession.anchorUserGroupId)
            // v2.6.8 需求 4：恢复会话级的实时 Key 报错明细与上下文回退待确认提示
            // （提示挂在会话上，用户离开后重进仍能应答，等待中的请求不会被永久挂起）
            _keyAttemptErrors.value = activeSession.keyAttemptErrors.value

            attachedSessionJob?.cancel()
            lateinit var parentJob: Job
            parentJob = viewModelScope.launch {
                launch {
                    activeSession.currentResponse.collect { res ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _currentResponse.value = res
                    }
                }
                launch {
                    activeSession.currentThinking.collect { thk ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _currentThinking.value = thk
                    }
                }
                launch {
                    activeSession.reconnectStatus.collect { st ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _reconnectStatus.value = st
                    }
                }
                launch {
                    activeSession.error.collect { err ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _error.value = err
                    }
                }
                launch {
                    activeSession.keyAttemptErrors.collect { errs ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _keyAttemptErrors.value = errs
                    }
                }
                launch {
                    activeSession.pendingReplyDirection.collect {
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _pendingReplyDirection.value = it
                    }
                }
                launch {
                    activeSession.pendingContextFallbackPrompt.collect { prompt ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession)) _pendingContextFallbackPrompt.value = prompt
                    }
                }
                launch {
                    activeSession.isGenerating.collect { gen ->
                        if (ChatGenerationManager.isCurrentSession(conversationId, activeSession) ||
                            (!gen && ChatGenerationManager.getSession(conversationId) == null)) {
                            _isGenerating.value = gen
                        }
                        if (!gen) {
                            if (ChatGenerationManager.getSession(conversationId) == null) {
                                _generatingAnchor.value = null
                                _currentResponse.value = ""
                                _currentThinking.value = ""
                                _reconnectStatus.value = null
                                // 保留后台生成结束时的最终错误，不悄悄吞掉报错横幅
                                _error.value = activeSession.error.value
                                _keyAttemptErrors.value = emptyList()
                                loadConversation()
                                checkAndDispatchQueue()
                            }
                            parentJob.cancel()
                        }
                    }
                }
            }
            attachedSessionJob = parentJob
        }
    }

    private fun observeUsageStatsForModels() {
        viewModelScope.launch {
            repository.getAllUsageStats().collect {
                updateMessageModelMap(_messages.value)
            }
        }
    }

    // 当前模型是否所属配置失效
    private val _isModelConfigInvalid = MutableStateFlow(false)
    val isModelConfigInvalid: StateFlow<Boolean> = _isModelConfigInvalid.asStateFlow()

    // 模型连接与重连状态
    private val _reconnectStatus = MutableStateFlow<String?>(null)
    val reconnectStatus: StateFlow<String?> = _reconnectStatus.asStateFlow()

    // 失败收尾贴底计数：每写入一条报错 / 中断回复递增一次，界面据此把页面推到最新内容。
    private val _errorScrollRequest = MutableStateFlow(0)
    val errorScrollRequest: StateFlow<Int> = _errorScrollRequest.asStateFlow()

    private fun loadConversation() {
        viewModelScope.launch {
            conversation = repository.getConversationById(conversationId)
            _timelineCheckpoint.value = withContext(Dispatchers.IO) {
                TimelineDraftManager.getCheckpoint(AiAssistantApp.instance, conversationId)
            }
            conversation?.let { conv ->
                isPrivateConversation = repository.hasConversationTag(conv, "private")
                apiConfig = repository.getApiConfigById(conv.apiConfigId)
                if (apiConfig == null) {
                    _isModelConfigInvalid.value = true
                    // 只回退到启用配置，停用配置不得接管会话。
                    val fallback = repository.getDefaultApiConfig()
                    if (fallback != null) {
                        apiConfig = fallback
                    }
                    _error.value = "当前会话绑定的 API 配置已失效或被删除，请重新选择可用模型"
                } else {
                    _isModelConfigInvalid.value = false
                }

                // 无论原配置是否存在，均加载可用模型列表，保证用户能正常切换模型
                loadAvailableModels()
                // 设置当前模型
                _currentModel.value = conv.modelName
                // 使用对话级别配置，如果没有则使用API配置默认值
                val rpRepoForInit = AiAssistantApp.instance.roleplayRepository
                val rpSessionForInit = rpRepoForInit.getSessionByConversationId(conversationId)
                _tempSettings.value = TempChatSettings(
                    temperature = conv.temperature ?: apiConfig?.temperature ?: 0.95f,
                    maxTokens = conv.maxTokens ?: apiConfig?.maxTokens ?: 8192,
                    topP = conv.topP ?: apiConfig?.topP ?: 1.0f,
                    enableThinking = conv.enableThinking ?: true,
                    thinkingEffort = conv.thinkingEffort ?: apiConfig?.thinkingEffort ?: "high",
                    enableWebSearch = conv.enableWebSearch ?: false,
                    enableSessionMemory = conv.enableSessionMemory ?: true,
                    enableTimeline = conv.enableTimeline ?: true,
                    enableInputInjection = conv.enableInputInjection,
                    inputInjectionTrigger = conv.inputInjectionTrigger.orEmpty(),
                    enableExternalMemory = conv.enableExternalMemory ?: rpSessionForInit?.enableExternalMemory ?: false,
                    enableWorldBook = conv.enableWorldBook ?: rpSessionForInit?.enableWorldBook ?: false,
                    enablePersonalization = conv.enablePersonalization,
                    enableReplyDirections = conv.enableReplyDirections,
                    replyDirectionCount = conv.replyDirectionCount.coerceIn(2, 4),
                    activeWorldBookIds = conv.activeWorldBookIds ?: rpSessionForInit?.activeWorldBookIds,
                    contextWindowTokens = conv.contextWindowTokens,
                    directorNote = conv.directorNote.orEmpty(),
                    activeModeChips = conv.activeModeChips,
                    topK = conv.topK ?: apiConfig?.topK,
                    frequencyPenalty = conv.frequencyPenalty ?: apiConfig?.frequencyPenalty,
                    presencePenalty = conv.presencePenalty ?: apiConfig?.presencePenalty,
                    stopSequences = conv.stopSequences ?: apiConfig?.stopSequences,
                    seed = conv.seed ?: apiConfig?.seed,
                    minP = conv.minP ?: apiConfig?.minP,
                    repetitionPenalty = conv.repetitionPenalty ?: apiConfig?.repetitionPenalty,
                    extraBodyJson = conv.extraBodyJson ?: apiConfig?.extraBodyJson
                )
                _chatVars.value = com.aiassistant.utils.EchoMacroEngine.parseChatVars(conv.chatVarsJson)
                _promptCacheSnapshot.value = repository.getLastPromptCacheSnapshot(conversationId)
                _lastWorldBookResult.value = repository.getLastWorldBookActivationResult(conversationId)
                // 如果对话有自定义配置，自动启用临时设置
                _useTempSettings.value = true

                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val rpSession = roleplayRepo.getSessionByConversationId(conversationId)
                val charIds = rpSession?.getEffectiveCharacterIds().orEmpty()
                val rpCharacters = if (charIds.isNotEmpty()) {
                    roleplayRepo.getCharactersByIds(charIds)
                } else {
                    listOfNotNull(rpSession?.characterId?.let { roleplayRepo.getCharacterById(it) })
                }
                val rpCharacter = rpCharacters.firstOrNull()
                val rpScenario = rpSession?.scenarioId?.let { roleplayRepo.getScenarioById(it) }
                val narrativeMode = rpSession?.let { NarrativeMode.fromValue(it.narrativeMode) } ?: NarrativeMode.CHARACTER

                _uiState.update {
                    it.copy(
                        conversationTitle = conv.title,
                        modelName = conv.modelName,
                        systemPrompt = conv.systemPrompt,
                        enableThinking = conversation?.enableThinking ?: true,
                        modelAvatarUri = conv.modelAvatarUri,
                        isRoleplay = rpSession != null,
                        roleplaySession = rpSession,
                        roleplayCharacter = rpCharacter,
                        roleplayCharacters = rpCharacters,
                        roleplayScenario = rpScenario,
                        narrativeMode = narrativeMode,
                        currentStoryTime = conv.currentStoryTime
                    )
                }
            }

            // v2.7.3 流畅度：消息订阅收敛为单例 Job——loadConversation 在会话存活期间被多处调用
            // （生成结束、报错保存、会话记忆增删改、时间线操作等 16 处），原先每次都在协程体内
            // 新启一条 getMessages collect 且旧订阅从不取消，同屏 N 条等值订阅重复查询、重复修复写库、
            // 重复估算上下文（越用越卡的残留根因）。同一 ViewModel 的会话流固定，去重后行为与
            // 单份订阅完全等价。
            observeMessages()
            observeApiConfigChanges()
        }
    }

    private var messagesCollectJob: Job? = null
    private var apiConfigsCollectJob: Job? = null

    private fun observeMessages() {
        if (messagesCollectJob?.isActive == true) return
        messagesCollectJob = viewModelScope.launch {
            repository.getMessages(conversationId).collect { messageList ->
                _messages.value = messageList
                repairDuplicateVariantIndices(messageList)
                refreshContextUsage()
                updateMessageModelMap(messageList)
            }
        }
    }

    private fun observeApiConfigChanges() {
        if (apiConfigsCollectJob?.isActive == true) return
        apiConfigsCollectJob = viewModelScope.launch {
            repository.getAllApiConfigs().drop(1).collect { configs ->
                val conv = conversation ?: return@collect
                val latestBoundConfig = configs.firstOrNull { it.id == conv.apiConfigId }
                if (latestBoundConfig != null) {
                    apiConfig = latestBoundConfig
                    _isModelConfigInvalid.value = false
                }
                refreshAvailableModels(applyInitialSelection = false)
            }
        }
    }

    private fun loadAvailableModels() {
        viewModelScope.launch {
            refreshAvailableModels(applyInitialSelection = true)
        }
    }

    private suspend fun refreshAvailableModels(applyInitialSelection: Boolean) {
        val conv = conversation ?: return
        var currentConfig = apiConfig
        if (currentConfig == null) {
            currentConfig = repository.getDefaultApiConfig()?.takeIf { it.isEnabled }
                ?: repository.getAllApiConfigs().first().firstOrNull { it.isEnabled }
            if (currentConfig != null) {
                apiConfig = currentConfig
            }
        }
        val activeConfigId = _currentModelOption.value?.apiConfigId?.takeIf { it > 0L } ?: conv.apiConfigId
        val activeModelName = _currentModelOption.value?.modelName?.takeIf { it.isNotBlank() } ?: conv.modelName
        val fallbackOption = currentConfig?.takeIf { it.isEnabled }?.let { cfg ->
            ChatModelOption(
                apiConfigId = cfg.id,
                configName = cfg.name,
                provider = cfg.provider,
                apiType = cfg.apiType,
                modelName = activeModelName.ifBlank { cfg.modelName },
                capability = "auto"
            )
        }
        val visibleOptions = repository.getAllVisibleChatModelOptions()
        val options = (visibleOptions + listOfNotNull(fallbackOption))
            .filter { it.modelName.isNotBlank() }
            .distinctBy { "${it.apiConfigId}:${it.modelName}" }

        _availableModelOptions.value = options
        if (applyInitialSelection || _currentModelOption.value == null) {
            val selected = options.firstOrNull {
                it.apiConfigId == conv.apiConfigId && it.modelName == conv.modelName
            } ?: options.firstOrNull {
                it.modelName == conv.modelName
            } ?: options.firstOrNull()

            selected?.let { applyCurrentModelOption(it, persist = false) }
        } else {
            val updatedCurrent = options.firstOrNull {
                it.apiConfigId == activeConfigId && it.modelName == activeModelName
            }
            if (updatedCurrent != null) {
                _currentModelOption.value = updatedCurrent
            }
        }
    }

    private fun loadPromptTemplates() {
        viewModelScope.launch {
            repository.getAllPromptTemplates().collect { templates ->
                _promptTemplates.value = templates
            }
        }
    }

    // 保存提示词模板
    fun savePromptTemplate(name: String, content: String, description: String? = null, category: String = "general") {
        viewModelScope.launch {
            val template = PromptTemplate(
                name = name,
                content = content,
                description = description,
                category = category
            )
            repository.savePromptTemplate(template)
        }
    }

    // 使用模板
    fun usePromptTemplate(template: PromptTemplate) {
        viewModelScope.launch {
            repository.incrementTemplateUseCount(template.id)
        }
    }

    private fun getPresetModels(apiType: String, provider: String): List<String> {
        return when {
            apiType == "anthropic" -> listOf(
                "claude-opus-4-6",
                "claude-sonnet-4-6",
                "claude-haiku-4-5",
                "claude-3-5-sonnet-20241022",
                "claude-3-5-haiku-20241022"
            )
            provider.contains("DeepSeek", ignoreCase = true) -> listOf(
                "deepseek-flash",
                "deepseek-v4-pro",
                "deepseek-v4-flash",
                "deepseek-chat-v4"
            )
            provider.contains("OpenAI", ignoreCase = true) -> listOf(
                "gpt-6-astra",
                "gpt-6-luna",
                "gpt-6-sol",
                "gpt-5.6",
                "gpt-5.5",
                "gpt-5",
                "gpt-4.1"
            )
            provider.contains("Gemini", ignoreCase = true) || provider.contains("Google", ignoreCase = true) -> listOf(
                "gemini-3.8-flash",
                "gemini-3.5-flash",
                "gemini-3.1-pro"
            )
            provider.contains("MiniMax", ignoreCase = true) -> listOf(
                "MiniMax-M3",
                "MiniMax-M2.7",
                "MiniMax-M2.7-highspeed"
            )
            provider.contains("Kimi", ignoreCase = true) || provider.contains("Moonshot", ignoreCase = true) -> listOf(
                "kimi-k3",
                "kimi-k2.6",
                "moonshot-v1-128k"
            )
            provider.contains("GLM", ignoreCase = true) || provider.contains("Zhipu", ignoreCase = true) ||
                provider.contains("智谱", ignoreCase = true) -> listOf(
                "glm-5.3",
                "glm-5.2",
                "glm-4.7"
            )
            provider.contains("MiMo", ignoreCase = true) || provider.contains("Xiaomi", ignoreCase = true) -> listOf(
                "MiMo-V2.6-Pro",
                "MiMo-V2.6",
                "MiMo-V2.5"
            )
            else -> emptyList()
        }
    }

    // 切换模型和 API 配置（仅当前对话有效）
    fun switchModel(option: ChatModelOption) {
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        applyCurrentModelOption(option, persist = true)
    }

    private fun applyCurrentModelOption(option: ChatModelOption, persist: Boolean) {
        _currentModelOption.value = option
        _currentModel.value = option.modelName
        _uiState.update { it.copy(modelName = option.modelName) }
        viewModelScope.launch {
            if (!persist) {
                apiConfig = repository.getApiConfigById(option.apiConfigId)
                if (!_useTempSettings.value) {
                    apiConfig?.let { cfg ->
                        val current = _tempSettings.value
                        _tempSettings.value = TempChatSettings(
                            temperature = cfg.temperature,
                            maxTokens = cfg.maxTokens,
                            topP = cfg.topP,
                            enableThinking = cfg.enableThinking,
                            thinkingEffort = cfg.thinkingEffort,
                            enableWebSearch = cfg.enableWebSearch,
                            enableSessionMemory = current.enableSessionMemory,
                            enableTimeline = current.enableTimeline,
                            enableInputInjection = current.enableInputInjection,
                            inputInjectionTrigger = current.inputInjectionTrigger,
                            enableExternalMemory = current.enableExternalMemory,
                            enableWorldBook = current.enableWorldBook,
                            enablePersonalization = current.enablePersonalization,
                            enableReplyDirections = current.enableReplyDirections,
                            replyDirectionCount = current.replyDirectionCount,
                            activeWorldBookIds = current.activeWorldBookIds,
                            contextWindowTokens = current.contextWindowTokens,
                            directorNote = current.directorNote,
                            activeModeChips = current.activeModeChips,
                            topK = current.topK,
                            frequencyPenalty = current.frequencyPenalty,
                            presencePenalty = current.presencePenalty,
                            stopSequences = current.stopSequences,
                            seed = current.seed,
                            minP = current.minP,
                            repetitionPenalty = current.repetitionPenalty,
                            extraBodyJson = current.extraBodyJson
                        )
                    }
                }
                refreshContextUsage()
                return@launch
            }
            conversation?.let { conv ->
                val updated = conv.copy(
                    apiConfigId = option.apiConfigId,
                    modelName = option.modelName,
                    updatedAt = System.currentTimeMillis()
                )
                updateConversationFields { current -> current.copy(apiConfigId = updated.apiConfigId,
                    modelName = updated.modelName, updatedAt = updated.updatedAt) }
                apiConfig = repository.getApiConfigById(option.apiConfigId)
                _isModelConfigInvalid.value = apiConfig == null
                if (apiConfig != null) {
                    _error.value = null
                }
                if (!_useTempSettings.value) {
                    apiConfig?.let { cfg ->
                        val current = _tempSettings.value
                        _tempSettings.value = TempChatSettings(
                            temperature = cfg.temperature,
                            maxTokens = cfg.maxTokens,
                            topP = cfg.topP,
                            enableThinking = cfg.enableThinking,
                            thinkingEffort = cfg.thinkingEffort,
                            enableWebSearch = cfg.enableWebSearch,
                            enableSessionMemory = current.enableSessionMemory,
                            enableTimeline = current.enableTimeline,
                            enableInputInjection = current.enableInputInjection,
                            inputInjectionTrigger = current.inputInjectionTrigger,
                            enableExternalMemory = current.enableExternalMemory,
                            enableWorldBook = current.enableWorldBook,
                            enablePersonalization = current.enablePersonalization,
                            enableReplyDirections = current.enableReplyDirections,
                            replyDirectionCount = current.replyDirectionCount,
                            activeWorldBookIds = current.activeWorldBookIds,
                            contextWindowTokens = current.contextWindowTokens,
                            directorNote = current.directorNote,
                            activeModeChips = current.activeModeChips,
                            topK = current.topK,
                            frequencyPenalty = current.frequencyPenalty,
                            presencePenalty = current.presencePenalty,
                            stopSequences = current.stopSequences,
                            seed = current.seed,
                            minP = current.minP,
                            repetitionPenalty = current.repetitionPenalty,
                            extraBodyJson = current.extraBodyJson
                        )
                    }
                }
            }
            refreshContextUsage()
        }
    }

    // 更新临时设置并保存到对话
    fun updateTempSettings(settings: TempChatSettings) {
        if (settings.enableInputInjection && settings.inputInjectionTrigger.isBlank()) return
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        _tempSettings.value = settings
        _useTempSettings.value = true
        // 保存到对话
        saveConversationSettings(settings)
        refreshContextUsage()
    }

    fun updateChatSettings(settings: TempChatSettings, prompt: String?, syncRoleplaySession: Boolean = true) {
        if (settings.enableInputInjection && settings.inputInjectionTrigger.isBlank()) return
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        val normalizedPrompt = normalizeSystemPrompt(prompt)
        _tempSettings.value = settings
        _useTempSettings.value = true
        _uiState.update {
            it.copy(
                systemPrompt = normalizedPrompt,
                enableThinking = settings.enableThinking
            )
        }
        saveConversationSettings(settings, normalizedPrompt, syncRoleplaySession = syncRoleplaySession)
        refreshContextUsage()
    }

    // 启用/禁用临时设置
    fun toggleTempSettings(enabled: Boolean) {
        _useTempSettings.value = enabled
        if (!enabled) {
            // 清除对话级别配置
            saveConversationSettings(null)
        }
        refreshContextUsage()
    }

    fun updateConversationContextLimit(tokens: Int?) {
        val updated = _tempSettings.value.copy(contextWindowTokens = tokens)
        _tempSettings.value = updated
        _useTempSettings.value = true
        saveConversationSettings(updated)
        refreshContextUsage()
    }

    fun refreshContextUsage(evaluateAuto: Boolean = false) {
        contextUsageRefreshJob?.cancel()
        contextUsageRefreshJob = viewModelScope.launch {
            try {
                val latestConv = repository.getConversationById(conversationId)
                if (latestConv != null) {
                    conversation = latestConv
                    val dbTokens = latestConv.contextWindowTokens
                    if (dbTokens != null && _tempSettings.value.contextWindowTokens != dbTokens) {
                        _tempSettings.update { it.copy(contextWindowTokens = dbTokens) }
                    }
                }
                val (modelName, maxTokens, contextOverride) = resolveUsageQueryOverrides()
                val usage = repository.getConversationContextUsage(
                    conversationId = conversationId,
                    modelNameOverride = modelName,
                    maxOutputTokens = maxTokens,
                    contextWindowOverrideTokens = contextOverride,
                    apiConfigIdOverride = _currentModelOption.value?.apiConfigId
                )
                // Refreshing a snapshot must not finish a separate operation or erase its result.
                _contextUsage.update { it.copy(usage = usage,
                    canRetryCompression = usage.compressionTier != CompressionTier.LT &&
                        (it.canRetryCompression || repository.hasPendingSummaryFailure(conversationId)),
                    pendingAutoTier = it.pendingAutoTier.takeUnless { usage.compressionTier == CompressionTier.LT }) }
                _promptCacheSnapshot.value = repository.getLastPromptCacheSnapshot(conversationId)
                _lastWorldBookResult.value = repository.getLastWorldBookActivationResult(conversationId)
                if (latestConv != null) {
                    _chatVars.value = com.aiassistant.utils.EchoMacroEngine.parseChatVars(latestConv.chatVarsJson)
                }
                if (evaluateAuto) evaluateAutoCompression()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _contextUsage.update { state ->
                    if (state.isCompressing || state.isGeneratingSummary) state
                    else state.copy(statusMessage = error.message ?: "无法刷新上下文用量")
                }
            }
        }
    }

    val summaryChunks: StateFlow<List<com.aiassistant.domain.model.ConversationSummaryChunk>> =
        repository.getConversationSummaryChunksFlow(conversationId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSummaryChunkPinned(chunk: com.aiassistant.domain.model.ConversationSummaryChunk) {
        viewModelScope.launch {
            repository.setSummaryChunkPinned(chunk.id, !chunk.isPinned)
        }
    }

    fun updateSummaryChunk(chunk: com.aiassistant.domain.model.ConversationSummaryChunk) {
        viewModelScope.launch {
            repository.updateSummaryChunk(chunk)
            refreshContextUsage()
        }
    }

    fun deleteSummaryChunk(chunk: com.aiassistant.domain.model.ConversationSummaryChunk) {
        viewModelScope.launch {
            repository.deleteSummaryChunk(chunk)
            refreshContextUsage()
        }
    }

    fun compressContextNow(isAuto: Boolean = false) {
        startContextOperation(updateSummaryOnly = false, isAuto = isAuto, rebuildFromScratch = false)
    }

    fun clearContextStatusMessage() {
        _contextUsage.update { it.copy(statusMessage = null, pendingAutoTier = null) }
    }

    fun generateRollingSummaryNow() {
        startContextOperation(updateSummaryOnly = true, rebuildFromScratch = false)
    }

    fun rebuildRollingSummaryFromScratch() {
        startContextOperation(updateSummaryOnly = true, rebuildFromScratch = true)
    }

    private fun startContextOperation(
        updateSummaryOnly: Boolean,
        isAuto: Boolean = false,
        targetTier: CompressionTier? = null,
        recentRounds: Int? = null,
        customPercent: Int? = null,
        rebuildFromScratch: Boolean = false
    ) {
        if (contextOperationJob != null || (targetTier == null && _isGenerating.value)) return
        contextUsageRefreshJob?.cancel()
        val initialUsage = _contextUsage.value.usage
        val effectiveTier = targetTier ?: initialUsage?.compressionTier
            ?: CompressionTier.fromLevel(conversation?.compressionTier)
        val usesDirectTruncation = effectiveTier == CompressionTier.LT
        if (updateSummaryOnly && usesDirectTruncation) {
            _contextUsage.update { it.copy(canRetryCompression = false, pendingAutoTier = null,
                statusMessage = "直接截断档不调用模型生成摘要；已保存摘要仍可审阅，切回摘要档后可更新") }
            return
        }
        val saveForNextRequest = targetTier != null && _isGenerating.value
        val tierSave = targetTier?.let { tier ->
            viewModelScope.async(start = CoroutineStart.LAZY) {
                storySettingsSaveJob?.join()
                systemPromptSaveJob?.join()
                repository.updateConversationCompressionTier(
                    conversationId, tier,
                    recentRounds ?: initialUsage?.compressionRecentRounds ?: CompressionTierPolicy.DEFAULT_L2_RECENT_ROUNDS,
                    customPercent ?: initialUsage?.compressionCustomPercent ?: CompressionTierPolicy.DEFAULT_CUSTOM_RETAIN_PERCENT
                )
                conversation = repository.getConversationById(conversationId) ?: conversation
            }.also { compressionSettingsSaveJob = it }
        }
        // Set the busy state before scheduling work so fast repeated taps cannot start two calls.
        _contextUsage.update {
            it.copy(
                isCompressing = !updateSummaryOnly,
                isGeneratingSummary = updateSummaryOnly,
                // A new attempt consumes the previous retry affordance.  It is
                // restored below when the model call fails so the user can press
                // the same compression action again without changing the policy.
                canRetryCompression = false,
                pendingAutoTier = null,
                statusMessage = when {
                    saveForNextRequest -> "正在保存压缩档位，本轮回复继续使用原上下文…"
                    usesDirectTruncation -> "正在应用直接截断比例，不调用模型…"
                    targetTier == CompressionTier.L0 || targetTier == CompressionTier.L1 -> "正在应用所选保留策略…"
                    updateSummaryOnly -> "正在连续整理历史摘要，完成前保持原有上下文…"
                    isAuto -> "正在应用压缩档位并整理较早对话…"
                    else -> "正在压缩上下文，保留最近完整对话轮次…"
                }
            )
        }
        // Enter try/finally before returning to the UI, even if send/cancel is tapped
        // in the same frame before Main dispatches the operation's first continuation.
        val operationReady = CompletableDeferred<Unit>()
        contextOperationJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                operationReady.await()
                tierSave?.await()
                val (modelName, maxTokens, contextOverride) = resolveUsageQueryOverrides()
                val progressReporter: (AiRepository.CompressionProgress) -> Unit = { progress ->
                    _contextUsage.update { it.copy(statusMessage = progress.detail) }
                }
                val usage = when {
                    saveForNextRequest || usesDirectTruncation || targetTier == CompressionTier.L0 || targetTier == CompressionTier.L1 ->
                        repository.getConversationContextUsage(conversationId, modelName, maxTokens, contextOverride,
                            apiConfigIdOverride = _currentModelOption.value?.apiConfigId)
                    updateSummaryOnly -> repository.generateRollingSummaryNow(conversationId, modelName, maxTokens, contextOverride,
                        apiConfigIdOverride = _currentModelOption.value?.apiConfigId, rebuildSummary = rebuildFromScratch,
                        onProgress = progressReporter).getOrThrow()
                    else -> repository.compressConversationContext(conversationId, modelName, maxTokens, contextOverride,
                        apiConfigIdOverride = _currentModelOption.value?.apiConfigId,
                        rebuildSummary = rebuildFromScratch, onProgress = progressReporter).getOrThrow()
                }
                conversation = repository.getConversationById(conversationId) ?: conversation
                contextUsageRefreshJob?.cancel()
                val freed = (((initialUsage?.usagePercent ?: 0f) - usage.usagePercent) * 100).coerceAtLeast(0f)
                val message = when {
                    saveForNextRequest -> "压缩档位已保存为「${targetTier?.displayName}」，将在下一轮请求生效"
                    usesDirectTruncation -> "直接截断已生效：截断最早 ${usage.compressionCustomPercent}% 的完整轮次，置顶轮次与最近 1 轮保留；后续请求不发送被截断的早期原文和历史摘要，本机聊天记录完整保留"
                    targetTier == CompressionTier.L0 || targetTier == CompressionTier.L1 -> "已应用「${targetTier?.displayName}」；当前原文保留范围已重新计算"
                    updateSummaryOnly -> "历史摘要已保存，请审阅其中的事实与时间"
                    freed > 1f -> "较早原文已由保存的摘要承接，预计释放 ${freed.toInt()}% 输入预算；原始聊天记录完整保留"
                    targetTier != null && usage.hasRollingSummary -> "已应用「${targetTier.displayName}」，当前保留 ${usage.recentMessageCount} 条原文；较早历史由已保存摘要承接"
                    targetTier != null -> "已保存「${targetTier.displayName}」；当前没有需要替换为摘要的更早轮次"
                    initialUsage?.canCompress == true -> "已按滚动摘要策略重新组装上下文，可审阅摘要确认关键事实"
                    else -> "暂无新的可压缩历史"
                }
                _contextUsage.update { it.copy(usage = usage, canRetryCompression = false, statusMessage = message) }
            } catch (cancelled: CancellationException) {
                // Cancellation stops model work, but must not lose a policy already confirmed
                // by the user. The send path also awaits this same save before building a request.
                withContext(NonCancellable) {
                    try {
                        tierSave?.await()
                        val (modelName, maxTokens, contextOverride) = resolveUsageQueryOverrides()
                        val usage = repository.getConversationContextUsage(conversationId, modelName, maxTokens, contextOverride,
                            apiConfigIdOverride = _currentModelOption.value?.apiConfigId)
                        _contextUsage.update { it.copy(usage = usage,
                            canRetryCompression = !usesDirectTruncation && !updateSummaryOnly && !saveForNextRequest,
                            statusMessage =
                            if (usesDirectTruncation) "已取消本次用量计算；已确认的直接截断比例会用于下一轮发送，本机聊天与摘要完整保留"
                            else if (targetTier != null) "已保存「${targetTier.displayName}」并取消本次摘要整理；下一轮发送将使用所选策略"
                            else "已取消整理；原始聊天记录和已保存摘要完整保留") }
                    } catch (failure: Exception) {
                        _contextUsage.update { it.copy(
                            canRetryCompression = !usesDirectTruncation && !updateSummaryOnly && !saveForNextRequest,
                            statusMessage = failure.message ?: "压缩档位保存失败，请重新确认") }
                    }
                }
                throw cancelled
            } catch (error: Exception) {
                // A saved policy may still need a successful summary. Refresh the real state
                // without turning a summary failure into a success message.
                runCatching {
                    val (modelName, maxTokens, contextOverride) = resolveUsageQueryOverrides()
                    val usage = repository.getConversationContextUsage(conversationId, modelName, maxTokens, contextOverride,
                        apiConfigIdOverride = _currentModelOption.value?.apiConfigId)
                    _contextUsage.update { it.copy(usage = usage) }
                }
                // Keep a retry action available even when the failed policy has
                // already been persisted.  Previously the refreshed usage could
                // report canCompress=false, leaving the dialog's action disabled
                // until the custom percentage was changed again.
                _contextUsage.update { it.copy(
                    canRetryCompression = !usesDirectTruncation && !updateSummaryOnly && !saveForNextRequest,
                    statusMessage = error.message ?: if (usesDirectTruncation) "无法应用直接截断，请重新确认比例；本机聊天与摘要已保留"
                        else "整理失败，原文与上次摘要已保留") }
            } finally {
                _contextUsage.update { it.copy(isCompressing = false, isGeneratingSummary = false) }
                contextOperationJob = null
            }
        }
        tierSave?.start()
        operationReady.complete(Unit)
    }

    fun cancelContextOperation() {
        contextOperationJob?.takeIf { it.isActive }?.let {
            _contextUsage.update { state -> state.copy(statusMessage = "正在取消整理…") }
            it.cancel(CancellationException("用户取消上下文整理"))
        }
    }

    fun updateRollingSummary(newSummary: String) {
        val pendingOperation = contextOperationJob
        cancelContextOperation()
        viewModelScope.launch {
            pendingOperation?.join()
            repository.updateRollingSummary(conversationId, newSummary)
            conversation = repository.getConversationById(conversationId) ?: conversation
            refreshContextUsage()
            _contextUsage.update { it.copy(statusMessage =
                if (CompressionTier.fromLevel(conversation?.compressionTier) == CompressionTier.LT)
                    "历史摘要已手动保存；当前直接截断档不发送摘要"
                else "✅ 滚动摘要已手动更新并保存") }
        }
    }

    fun clearRollingSummary() {
        val pendingOperation = contextOperationJob
        cancelContextOperation()
        viewModelScope.launch {
            pendingOperation?.join()
            repository.clearRollingSummary(conversationId)
            conversation = repository.getConversationById(conversationId) ?: conversation
            refreshContextUsage()
            _contextUsage.update { it.copy(statusMessage =
                if (CompressionTier.fromLevel(conversation?.compressionTier) == CompressionTier.LT)
                    "历史摘要已清除；直接截断比例保持不变"
                else "✅ 滚动摘要已清除") }
        }
    }

    fun getCurrentRollingSummary(): String = conversation?.rollingSummary.orEmpty()

    fun setCompressionTier(
        tier: com.aiassistant.domain.model.CompressionTier,
        recentRounds: Int = 8,
        customPercent: Int? = null
    ) {
        startContextOperation(updateSummaryOnly = false, targetTier = tier,
            recentRounds = recentRounds,
            customPercent = customPercent ?: conversation?.compressionCustomPercent
                ?: CompressionTierPolicy.DEFAULT_CUSTOM_RETAIN_PERCENT)
    }

    /**
     * 滑杆调整未保存时的实时预览：用覆盖值即时重算压缩快照（含各档位预估 Token），不落库
     */
    fun previewCompressionSettings(recentRounds: Int, customPercent: Int) {
        if (contextOperationJob != null) return
        contextUsageRefreshJob?.cancel()
        contextUsageRefreshJob = viewModelScope.launch {
            val (modelName, maxTokens, contextOverride) = resolveUsageQueryOverrides()
            val usage = repository.getConversationContextUsage(
                conversationId = conversationId,
                modelNameOverride = modelName,
                maxOutputTokens = maxTokens,
                contextWindowOverrideTokens = contextOverride,
                l2RoundsOverride = recentRounds,
                customPercentOverride = customPercent,
                apiConfigIdOverride = _currentModelOption.value?.apiConfigId
            )
            _contextUsage.update { state ->
                // Only candidate estimates follow the draft. The current-policy totals
                // remain the comparison baseline until the selected policy is saved.
                state.copy(usage = state.usage?.copy(tierPreviews = usage.tierPreviews) ?: usage)
            }
        }
    }

    private fun resolveUsageQueryOverrides(): Triple<String?, Int?, Int?> {
        val modelName = _currentModel.value ?: conversation?.modelName ?: _uiState.value.modelName
        val maxTokens = (_useTempSettings.value)
            .takeIf { it }
            ?.let { _tempSettings.value.maxTokens.takeIf { v -> v > 0 } }
            ?: conversation?.maxTokens?.takeIf { it > 0 }
            ?: apiConfig?.maxTokens
        val contextOverride = (_useTempSettings.value)
            .takeIf { it }
            ?.let { _tempSettings.value.contextWindowTokens }
            ?: conversation?.contextWindowTokens
        return Triple(modelName, maxTokens, contextOverride)
    }

    fun applyPendingAutoCompression() {
        val target = _contextUsage.value.pendingAutoTier ?: return
        startContextOperation(updateSummaryOnly = false, isAuto = true, targetTier = target)
    }

    fun dismissPendingAutoCompression() {
        _contextUsage.update {
            it.copy(pendingAutoTier = null, statusMessage = null)
        }
    }

    private suspend fun evaluateAutoCompression() {
        try {
            val personalization = personalizationManager.getSettings()
            if (!personalization.autoCompressionTierEnabled) return

            val usage = _contextUsage.value.usage ?: return
            if (usage.compressionTier == CompressionTier.LT) {
                _contextUsage.update { it.copy(pendingAutoTier = null, canRetryCompression = false) }
                return
            }
            val percent = usage.usagePercent
            if (contextOperationJob != null || _isGenerating.value) return

            val suggested = com.aiassistant.domain.model.CompressionTierPolicy.evaluateAutoUpgrade(
                currentTier = usage.compressionTier,
                usagePercent = percent,
                autoEnabled = true,
                thresholdL2 = personalization.autoCompressionThresholdL2,
                thresholdL3 = personalization.autoCompressionThresholdL3,
                thresholdL4 = personalization.autoCompressionThresholdL4
            ) ?: return

            val banner = "⚠️ 上下文占用已达 ${(percent * 100).toInt()}%，建议升至「${suggested.displayName}」档（${suggested.shortDesc}）"
            _contextUsage.update {
                it.copy(
                    pendingAutoTier = suggested,
                    statusMessage = banner
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {}
    }

    fun updateConversationModelAvatar(avatarUri: String?) {
        viewModelScope.launch {
            conversation?.let { conv ->
                val updated = conv.copy(modelAvatarUri = avatarUri)
                conversation = updated
                repository.updateConversationModelAvatar(conv.id, avatarUri)
                _uiState.update { it.copy(modelAvatarUri = avatarUri) }
            }
        }
    }

    /**
     * 仅修改一条消息的内容（用户/助手消息通用）：不删除后续消息、不重新发送、不触发重新生成。
     * 修改后的内容会作为该消息的持久化内容参与后续上下文组装。
     */
    fun updateMessageContent(messageId: Long, newContent: String) {
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        viewModelScope.launch {
            val target = _messages.value.firstOrNull { it.id == messageId } ?: return@launch
            val updated = target.copy(content = newContent)
            repository.updateMessage(updated)
            _messages.update { list ->
                list.map { if (it.id == messageId) updated else it }
            }
            refreshContextUsage()
        }
    }

    // 保存对话级别配置
    private fun saveConversationSettings(
        settings: TempChatSettings?,
        systemPrompt: String? = _uiState.value.systemPrompt,
        syncRoleplaySession: Boolean = true
    ) {
        conversation?.let { conv ->
            val updated = conv.copy(
                temperature = settings?.temperature,
                maxTokens = settings?.maxTokens?.takeIf { it > 0 },
                topP = settings?.topP,
                enableThinking = settings?.enableThinking,
                thinkingEffort = settings?.thinkingEffort,
                enableWebSearch = settings?.enableWebSearch,
                enableSessionMemory = settings?.enableSessionMemory ?: conv.enableSessionMemory ?: true,
                enableTimeline = settings?.enableTimeline ?: conv.enableTimeline ?: true,
                enableInputInjection = settings?.enableInputInjection ?: conv.enableInputInjection,
                inputInjectionTrigger = settings?.inputInjectionTrigger ?: conv.inputInjectionTrigger,
                enableExternalMemory = settings?.enableExternalMemory ?: conv.enableExternalMemory ?: false,
                enableWorldBook = settings?.enableWorldBook ?: conv.enableWorldBook ?: false,
                enablePersonalization = settings?.enablePersonalization ?: conv.enablePersonalization,
                enableReplyDirections = settings?.enableReplyDirections ?: conv.enableReplyDirections,
                replyDirectionCount = (settings?.replyDirectionCount ?: conv.replyDirectionCount).coerceIn(2, 4),
                activeWorldBookIds = if (settings != null) settings.activeWorldBookIds else conv.activeWorldBookIds,
                contextWindowTokens = settings?.contextWindowTokens,
                directorNote = if (settings != null) settings.directorNote.trim().ifBlank { null } else conv.directorNote,
                activeModeChips = if (settings != null) settings.activeModeChips?.trim()?.ifBlank { null } else conv.activeModeChips,
                topK = if (settings != null) settings.topK else conv.topK,
                frequencyPenalty = if (settings != null) settings.frequencyPenalty else conv.frequencyPenalty,
                presencePenalty = if (settings != null) settings.presencePenalty else conv.presencePenalty,
                stopSequences = if (settings != null) settings.stopSequences?.trim()?.ifBlank { null } else conv.stopSequences,
                seed = if (settings != null) settings.seed else conv.seed,
                minP = if (settings != null) settings.minP else conv.minP,
                repetitionPenalty = if (settings != null) settings.repetitionPenalty else conv.repetitionPenalty,
                extraBodyJson = if (settings != null) settings.extraBodyJson?.trim()?.ifBlank { null } else conv.extraBodyJson,
                systemPrompt = normalizeSystemPrompt(systemPrompt)
            )
            conversation = updated
            settingsSaveJob?.cancel()
            settingsSaveJob = viewModelScope.launch {
                try {
                updateConversationFields { current -> current.copy(
                    temperature = updated.temperature, maxTokens = updated.maxTokens, topP = updated.topP,
                    enableThinking = updated.enableThinking, thinkingEffort = updated.thinkingEffort,
                    enableWebSearch = updated.enableWebSearch, enableSessionMemory = updated.enableSessionMemory,
                    enableTimeline = updated.enableTimeline,
                    enableInputInjection = updated.enableInputInjection, inputInjectionTrigger = updated.inputInjectionTrigger,
                    enableExternalMemory = updated.enableExternalMemory, enableWorldBook = updated.enableWorldBook,
                    enablePersonalization = updated.enablePersonalization,
                    enableReplyDirections = updated.enableReplyDirections, replyDirectionCount = updated.replyDirectionCount,
                    activeWorldBookIds = updated.activeWorldBookIds, contextWindowTokens = updated.contextWindowTokens,
                    directorNote = updated.directorNote, activeModeChips = updated.activeModeChips,
                    topK = updated.topK, frequencyPenalty = updated.frequencyPenalty, presencePenalty = updated.presencePenalty,
                    stopSequences = updated.stopSequences, seed = updated.seed, minP = updated.minP,
                    repetitionPenalty = updated.repetitionPenalty, extraBodyJson = updated.extraBodyJson,
                    systemPrompt = updated.systemPrompt) }
                // 若当前会话为角色扮演会话，同步保存至角色扮演会话实体（走统一互斥锁防覆盖并发修改；
                // 从 saveStorySettings 调用时由外层持锁直接写入，避免不可重入互斥锁自锁）
                if (settings != null && syncRoleplaySession) {
                    storySettingsSaveMutex.withLock {
                        val rpRepo = AiAssistantApp.instance.roleplayRepository
                        val rpSession = rpRepo.getSessionByConversationId(conversationId) ?: _uiState.value.roleplaySession
                        if (rpSession != null) {
                            val updatedRp = rpSession.copy(
                                enableExternalMemory = settings.enableExternalMemory,
                                enableWorldBook = settings.enableWorldBook,
                                activeWorldBookIds = settings.activeWorldBookIds,
                                updatedAt = System.currentTimeMillis()
                            )
                            rpRepo.updateSession(updatedRp)
                            _uiState.update { it.copy(roleplaySession = updatedRp) }
                        }
                    }
                }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (failure: Exception) {
                    _error.value = "对话设置未能保存，请重试。"
                    throw CancellationException("对话设置保存失败").apply { initCause(failure) }
                }
            }
        }
    }

    /** Preference saves must not restore a stale summary or compression policy snapshot. */
    private suspend fun updateConversationFields(update: (Conversation) -> Conversation) {
        AiAssistantApp.instance.database.withTransaction {
            val latest = repository.getConversationById(conversationId) ?: error("当前会话已不存在")
            val updated = update(latest)
            AiAssistantApp.instance.database.conversationDao().updateConversation(updated)
            conversation = updated
        }
    }

    fun sendMessage(content: String, attachments: List<Attachment> = emptyList(), targetAssistantId: Long? = null): Boolean {
        if (content.isBlank() && attachments.isEmpty()) return false
        if (_isGenerating.value) {
            enqueueMessage(content, attachments)
            return true
        }
        return sendMessageInternal(content, attachments, saveUserMessage = true, injectionTargetAssistantId = targetAssistantId)
    }

    fun enqueueMessage(content: String, attachments: List<Attachment> = emptyList()) {
        val trimmed = content.trim()
        if (trimmed.isBlank() && attachments.isEmpty()) return
        _messageQueue.update { it + QueuedMessage(content = trimmed, attachments = attachments) }
    }

    fun toggleQueuePause() {
        _isQueuePaused.update { !it }
        if (!_isQueuePaused.value && !_isGenerating.value && _messageQueue.value.isNotEmpty()) {
            checkAndDispatchQueue()
        }
    }

    fun removeQueuedMessage(id: String) {
        _messageQueue.update { list -> list.filter { it.id != id } }
    }

    fun recallQueuedMessage(id: String): QueuedMessage? {
        val target = _messageQueue.value.firstOrNull { it.id == id }
        if (target != null) {
            _messageQueue.update { list -> list.filter { it.id != id } }
        }
        return target
    }

    fun editQueuedMessage(id: String, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isBlank()) return
        _messageQueue.update { list ->
            list.map { if (it.id == id) it.copy(content = trimmed) else it }
        }
    }

    fun moveQueuedMessage(fromIndex: Int, toIndex: Int) {
        _messageQueue.update { list ->
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return@update list
            val mutable = list.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            mutable
        }
    }

    fun checkAndDispatchQueue() {
        if (_isQueuePaused.value || _isGenerating.value) return
        val next = _messageQueue.value.firstOrNull() ?: return
        _messageQueue.update { it.drop(1) }
        viewModelScope.launch {
            kotlinx.coroutines.delay(200L)
            sendMessage(next.content, next.attachments)
        }
    }

    fun sendEditedMessage(source: Message, content: String, attachments: List<Attachment> = emptyList()): Boolean {
        if (_isGenerating.value || (content.isBlank() && attachments.isEmpty())) return false
        val hasConfig = _currentModelOption.value != null || (conversation != null && apiConfig != null)
        if (!hasConfig) {
            _error.value = "API配置不存在，请在设置中配置API"
            return false
        }

        viewModelScope.launch {
            val allMessages = repository.getMessagesList(conversationId)
            val sourceIndex = allMessages.indexOfFirst { it.id == source.id }
            if (sourceIndex < 0) {
                sendMessage(content, attachments)
                return@launch
            }

            val turnKey = source.variantGroupId
                ?.substringBeforeLast("_user")
                ?: "turn_${source.id}"
            val userGroupId = "${turnKey}_user"
            val assistantGroupId = "${turnKey}_assistant"

            if (source.variantGroupId == null) {
                AiAssistantApp.instance.database.messageDao().updateMessageVariant(source.id, userGroupId, 1)
            }

            val nextAssistant = allMessages
                .drop(sourceIndex + 1)
                .takeWhile { it.role != "user" }
                .firstOrNull { it.role == "assistant" }
            if (nextAssistant != null && nextAssistant.variantGroupId == null) {
                AiAssistantApp.instance.database.messageDao().updateMessageVariant(nextAssistant.id, assistantGroupId, 1)
            }

            val nextIndex = (allMessages
                .filter { it.variantGroupId == userGroupId }
                .maxOfOrNull { it.variantIndex } ?: 1) + 1

            sendMessageInternal(
                content = content,
                attachments = attachments,
                saveUserMessage = true,
                userVariantGroupId = userGroupId,
                userVariantIndex = nextIndex,
                assistantVariantGroupId = assistantGroupId,
                assistantVariantIndex = nextIndex,
                injectionTargetAssistantId = source.injectionTargetMessageId,
                injectionBeforeUserMessageId = source.id
            )
        }
        return true
    }

    private fun sendMessageInternal(
        content: String,
        attachments: List<Attachment> = emptyList(),
        saveUserMessage: Boolean,
        userVariantGroupId: String? = null,
        userVariantIndex: Int = 1,
        assistantVariantGroupId: String? = null,
        assistantVariantIndex: Int = 1,
        anchorUserMessageId: Long? = null,
        retryReplyDirection: String? = null,
        injectionTargetAssistantId: Long? = null,
        injectionBeforeUserMessageId: Long? = null,
        requestContentOverride: String? = null
    ): Boolean {
        if ((content.isBlank() && attachments.isEmpty()) || _isGenerating.value) return false

        val selectedOption = _currentModelOption.value ?: conversation?.let { conv ->
            val cfg = apiConfig
            if (cfg != null) {
                ChatModelOption(
                    apiConfigId = cfg.id,
                    configName = cfg.name,
                    provider = cfg.provider,
                    apiType = cfg.apiType,
                    modelName = conv.modelName.ifBlank { cfg.modelName },
                    capability = "auto"
                )
            } else null
        }

        if (selectedOption == null) {
            _error.value = "API配置不存在，请在设置中配置API"
            return false
        }

        // 同步置位生成态，避免同帧双击或快速重入并发触发两轮请求
        _isGenerating.value = true
        _currentResponse.value = ""
        _currentThinking.value = ""
        _error.value = null
        _reconnectStatus.value = null
        _keyAttemptErrors.value = emptyList()

        val pendingContextOperation = contextOperationJob
        val pendingCompressionSettingsSave = compressionSettingsSaveJob
        cancelContextOperation()

        isMessageSaved = false
        isUserStopping = false
        activeAssistantVariantGroupId = assistantVariantGroupId
        activeAssistantVariantIndex = assistantVariantIndex

        // Capture the save that preceded this send; effective settings are read only after it completes.
        val pendingStorySettingsSave = storySettingsSaveJob
        val pendingSettingsSave = settingsSaveJob

        val session = ChatGenerationManager.startSession(
            conversationId = conversationId,
            modelName = selectedOption.modelName,
            variantGroupId = assistantVariantGroupId,
            variantIndex = assistantVariantIndex
        )

        // 生成锚点：重新生成（saveUserMessage=false）时由调用方传入触发本轮的用户消息 id，
        // 流式气泡钉在该消息之后，位置不随同一位置其他回复的删除而移动
        if (anchorUserMessageId != null) {
            applyGeneratingAnchor(anchorUserMessageId, userVariantGroupId)
            session.anchorUserMessageId = anchorUserMessageId
            session.anchorUserGroupId = _generatingAnchor.value?.userGroupId
        }

        generationJob = AiAssistantApp.instance.applicationScope.launch {
            pendingContextOperation?.join()
            session.generationJob = coroutineContext[Job]
            // 在 IO 线程安全外置大附件，避免主线程文件 I/O 阻塞
            val storableAttachments = if (attachments.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    com.aiassistant.utils.AttachmentStorage.ensureSqliteSafeForPersistence(
                        context = runCatching { AiAssistantApp.instance }.getOrNull(),
                        attachments = attachments
                    )
                }
            } else emptyList()
            val attachmentsJson = if (storableAttachments.isNotEmpty()) {
                gson.toJson(storableAttachments)
            } else null
            // 重新生成/重发必须是一次全新的连接尝试：启动前取消上一轮可能仍阻塞在
            // HTTP 读取中的残留调用（startSession 只取消了旧 Job，阻塞中的 call 不受影响），
            // 并彻底清空上一轮错误状态，防止旧轮次报错在新一轮开头被原样弹出
            repository.cancelActiveRequest(conversationId, cancelMemory = false)
            _isGenerating.value = true
            _currentResponse.value = ""
            _currentThinking.value = ""
            _error.value = null
            _reconnectStatus.value = null
            _keyAttemptErrors.value = emptyList()
            session._keyAttemptErrors.value = emptyList()
            pendingSettingsSave?.join()
            val currentCallingModel = selectedOption.modelName
            val requestStartTime = System.currentTimeMillis()
            runtimeMessageModelMap[requestStartTime] = currentCallingModel

            val slowTimeoutJob = launch {
                kotlinx.coroutines.delay(120_000L)
                if (_isGenerating.value &&
                    !session.directionPhase &&
                    _reconnectStatus.value == null &&
                    session.currentResponse.value.isBlank() &&
                    session.currentThinking.value.isBlank()
                ) {
                    val slowMsg = "${GenerationUiStateRules.SLOW_RESPONSE_NOTICE_PREFIX}（已持续 120s+），若为长篇生成或深度推理请耐心稍候，也可随时点击停止..."
                    session.setStatus(slowMsg)
                    _reconnectStatus.value = slowMsg
                }
            }

            var currentUserMsgId: Long? = null
            var settingsForMemory: TempChatSettings? = null
            var modelUserContent = requestContentOverride ?: content
            try {
                pendingCompressionSettingsSave?.await()
                val injectionEnabled = saveUserMessage &&
                    (if (_useTempSettings.value) _tempSettings.value.enableInputInjection else conversation?.enableInputInjection == true)
                if (injectionEnabled) {
                    pendingStorySettingsSave?.join()
                    systemPromptSaveJob?.join()
                    check(systemPromptSaveJob?.isCancelled != true) { "对话设置保存未完成，请重试" }
                }
                if (saveUserMessage) {
                    val userMessage = Message(
                        conversationId = conversationId,
                        role = "user",
                        content = content,
                        attachments = attachmentsJson,
                        variantGroupId = userVariantGroupId,
                        variantIndex = userVariantIndex
                    )
                    val savedMsgId = if (injectionEnabled) {
                        val trigger = if (_useTempSettings.value) _tempSettings.value.inputInjectionTrigger
                            else conversation?.inputInjectionTrigger.orEmpty()
                        val preparedId = try {
                            repository.prepareInjectedUserMessage(conversationId, content, trigger, attachmentsJson,
                                userVariantGroupId, userVariantIndex, injectionTargetAssistantId, injectionBeforeUserMessageId)
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (failure: Exception) {
                            // The preparation transaction rolled back. Preserve the original input
                            // as a normal visible turn before reporting the preparation failure.
                            val retainedId = repository.saveMessage(userMessage)
                            currentUserMsgId = retainedId
                            session.userMessageId = retainedId
                            applyGeneratingAnchor(retainedId, userVariantGroupId)
                            session.anchorUserMessageId = retainedId
                            throw failure
                        }
                        preparedId.also { id ->
                            modelUserContent = AiAssistantApp.instance.database.messageDao().getMessageById(id)?.modelContent ?: content
                        }
                    } else repository.saveMessage(userMessage)
                    currentUserMsgId = savedMsgId
                    session.userMessageId = savedMsgId
                    // 普通发送/编辑重发：锚点为刚落库的用户消息（分组 id 直接取本次参数）
                    applyGeneratingAnchor(savedMsgId, userVariantGroupId)
                    session.anchorUserMessageId = savedMsgId
                    session.anchorUserGroupId = _generatingAnchor.value?.userGroupId
                }

                val selectedConfig = repository.getDecryptedConfig(selectedOption.apiConfigId)
                    ?: throw Exception("API配置不存在，请重新配置")
                pendingStorySettingsSave?.join()
                check(pendingStorySettingsSave?.isCancelled != true) { "故事设置保存未完成，请重新保存后发送" }
                systemPromptSaveJob?.join()
                val settings = if (_useTempSettings.value) _tempSettings.value else null
                settingsForMemory = settings
                val currentSystemPrompt = normalizeSystemPrompt(_uiState.value.systemPrompt)
                session.directionPhase = (settings?.enableReplyDirections ?: conversation?.enableReplyDirections ?: false) && retryReplyDirection == null
                val effectiveConfig = selectedConfig.copy(modelName = selectedOption.modelName)

                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val currentRoleplaySession = _uiState.value.roleplaySession
                val effectiveSystemPrompt = if (currentRoleplaySession != null) {
                    val pSettings = AiAssistantApp.instance.personalizationManager.getSettings()
                    roleplayRepo.assembleRoleplayContext(
                        sessionId = currentRoleplaySession.id,
                        globalSystemPrompt = currentSystemPrompt,
                        userMessage = null, // 设定与上下文纯净解耦，用户消息由 user 角色独立发送
                        globalRoleplayPrompt = pSettings.globalRoleplayPrompt,
                        queryText = content,
                        includeWorldBook = false, // 世界书统一由实际请求链按本轮开关、范围和预算注入一次
                        includeTimelineContext = false, // 时间线及当前参照由实际请求链统一注入
                        includeSessionMemories = false, // 会话专属记忆统一由 AiRepository 按缓存稳定区注入，杜绝重复
                        includeGlobalRoleplayPrompt = pSettings.globalRoleplayPromptEnabled,
                        includeStyleDna = pSettings.enableStyleDnaInjection,
                        includeChapterSummaries = pSettings.enableChapterBeatInjection,
                        includeForeshadowings = pSettings.enableForeshadowingInjection,
                        includeCodexProgressions = pSettings.enableCodexProgressionInjection
                    )
                } else {
                    currentSystemPrompt
                }

                var requestOptions = ChatRequestOptions(
                    retrievalQuery = if (modelUserContent != content) content else null,
                    supportsImageInputOverride = when (selectedOption.capability) {
                        "text" -> false
                        "multimodal" -> true
                        else -> null
                    },
                    temperature = settings?.temperature,
                    maxTokens = settings?.maxTokens?.takeIf { it > 0 },
                    topP = settings?.topP,
                    enableThinking = settings?.enableThinking ?: conversation?.enableThinking ?: effectiveConfig.enableThinking,
                    thinkingEffort = settings?.thinkingEffort ?: conversation?.thinkingEffort ?: effectiveConfig.thinkingEffort,
                    enableWebSearch = settings?.enableWebSearch,
                    enableSessionMemory = settings?.enableSessionMemory ?: conversation?.enableSessionMemory ?: true,
                    enableTimeline = settings?.enableTimeline ?: conversation?.enableTimeline ?: true,
                    enableExternalMemory = settings?.enableExternalMemory ?: conversation?.enableExternalMemory ?: false,
                    enableWorldBook = settings?.enableWorldBook ?: currentRoleplaySession?.enableWorldBook ?: conversation?.enableWorldBook ?: false,
                    enablePersonalization = settings?.enablePersonalization ?: conversation?.enablePersonalization ?: false,
                    activeWorldBookIds = if (settings != null) settings.activeWorldBookIds
                        else if (currentRoleplaySession != null) currentRoleplaySession.activeWorldBookIds else conversation?.activeWorldBookIds,
                    overrideSystemPrompt = true,
                    systemPromptOverride = effectiveSystemPrompt,
                    contextWindowOverrideTokens = settings?.contextWindowTokens ?: conversation?.contextWindowTokens,
                    directorNote = settings?.directorNote?.trim()?.ifBlank { null } ?: conversation?.directorNote,
                    activeModeChips = settings?.activeModeChips?.trim()?.ifBlank { null } ?: conversation?.activeModeChips,
                    topK = settings?.topK ?: conversation?.topK,
                    frequencyPenalty = settings?.frequencyPenalty ?: conversation?.frequencyPenalty,
                    presencePenalty = settings?.presencePenalty ?: conversation?.presencePenalty,
                    stopSequences = settings?.stopSequences?.trim()?.ifBlank { null } ?: conversation?.stopSequences,
                    seed = settings?.seed ?: conversation?.seed,
                    minP = settings?.minP ?: conversation?.minP,
                    repetitionPenalty = settings?.repetitionPenalty ?: conversation?.repetitionPenalty,
                    extraBodyJson = settings?.extraBodyJson?.trim()?.ifBlank { null } ?: conversation?.extraBodyJson,
                    onBeforeAssistantSave = {
                        ChatGenerationManager.isCurrentSession(conversationId, session) &&
                            session.isMessageSaved.compareAndSet(false, true)
                    },
                    onAssistantSaveFailure = {
                        if (ChatGenerationManager.isCurrentSession(conversationId, session) && session.isGenerating.value) {
                            session.isMessageSaved.compareAndSet(true, false)
                        }
                    }
                )

                val directionEnabled = settings?.enableReplyDirections ?: conversation?.enableReplyDirections ?: false
                if (directionEnabled && retryReplyDirection == null) {
                    session.directionPhase = true
                    val count = (settings?.replyDirectionCount ?: conversation?.replyDirectionCount ?: 2).coerceIn(2, 4)
                    var prepared: PreparedDirectionContext? = null
                    while (true) {
                        var directions = emptyList<ReplyDirection>()
                        var directionError: String? = null
                        try {
                            session._isConnecting.value = true
                            session.setStatus("正在生成 $count 个回复方向…")
                            _reconnectStatus.value = session.reconnectStatus.value
                            withContext(Dispatchers.IO) {
                                if (prepared == null) prepared = repository.prepareReplyDirectionContext(
                                    effectiveConfig, conversationId, modelUserContent, requestOptions, assistantVariantGroupId)
                                directions = repository.generateReplyDirections(effectiveConfig, conversationId, modelUserContent,
                                    storableAttachments, requestOptions.copy(preparedDirectionContext = prepared), count,
                                    onStatus = { session.setStatus(it); publishGenerationState(session) })
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            directionError = e.message ?: "未知错误"
                        }
                        val decision = awaitReplyDirection(session, directions, directionError)
                        _pendingReplyDirection.value = null
                        when (decision.action) {
                            ReplyDirectionAction.RETRY -> continue
                            ReplyDirectionAction.CANCEL -> throw CancellationException("用户取消回复方向选择")
                            else -> {
                                session.selectedReplyDirection = ReplyDirections.instruction(decision, directions)
                                requestOptions = requestOptions.copy(preparedDirectionContext = prepared,
                                    replyDirection = session.selectedReplyDirection)
                                break
                            }
                        }
                    }
                } else if (directionEnabled && retryReplyDirection != null) {
                    session.selectedReplyDirection = retryReplyDirection
                    requestOptions = requestOptions.copy(replyDirection = retryReplyDirection)
                }
                session.directionPhase = false
                session._isConnecting.value = true
                session.setStatus(null)
                _reconnectStatus.value = null

                // 直接在主线程调用，通过withContext切换到IO线程
                withContext(Dispatchers.IO) {
                    repository.sendChatMessageWithConfig(
                        config = effectiveConfig,
                        conversationId = conversationId,
                        userMessage = modelUserContent,
                        attachments = storableAttachments,
                        options = requestOptions,
                        assistantVariantGroupId = assistantVariantGroupId,
                        assistantVariantIndex = assistantVariantIndex,
                        onToken = { token ->
                            if (token.isNotEmpty()) {
                                slowTimeoutJob.cancel()
                                if (GenerationUiStateRules.isSlowResponseNotice(session.reconnectStatus.value)) {
                                    session.setStatus(null)
                                }
                            }
                            session.appendResponse(token)
                            publishGenerationState(session)
                        },
                        onThinkingToken = { token ->
                            if (token.isNotEmpty()) {
                                slowTimeoutJob.cancel()
                                if (GenerationUiStateRules.isSlowResponseNotice(session.reconnectStatus.value)) {
                                    session.setStatus(null)
                                }
                            }
                            session.appendThinking(token)
                            publishGenerationState(session)
                        },
                        onStatusUpdate = { status ->
                            slowTimeoutJob.cancel()
                            session.setStatus(status)
                            publishGenerationState(session)
                        },
                        onKeyAttemptError = { keyIndex, keyMasked, errorMsg ->
                            // 即时提示与本轮尝试历史归属会话，均不混入模型正文。
                            val line = "Key #$keyIndex ($keyMasked)：$errorMsg"
                            session.recordAttemptError(line, errorMsg)
                            publishGenerationState(session)
                        },
                        onResetBuffer = {
                            session.resetBuffer()
                            publishGenerationState(session)
                        },
                        onComplete = { replyContent, _, _ ->
                            AiAssistantApp.instance.applicationScope.launch(Dispatchers.Main.immediate) {
                                slowTimeoutJob.cancel()
                                session.isMessageSaved.compareAndSet(false, true)
                                session.clearAttemptStatus()
                                session.markFinished()
                                // v2.6.8 需求 4：按会话身份移除并判定"这一轮是否仍是活跃轮次"——
                                // 用户停止后立刻重发、或同一会话存在两个页面实例时，上一轮的收尾
                                // 不得清空新一轮的流式状态与生成锚点，也不得把新会话从表中误删
                                val isStillCurrentRound = ChatGenerationManager.isCurrentSession(conversationId, session)
                                ChatGenerationManager.removeSession(conversationId, session)
                                if (isStillCurrentRound) {
                                    isMessageSaved = true
                                    _isGenerating.value = false
                                    _generatingAnchor.value = null
                                    activeAssistantVariantGroupId = null
                                    activeAssistantVariantIndex = 1
                                    val savedReply = replyContent.ifBlank { session.currentResponse.value.ifBlank { _currentResponse.value } }
                                    _currentResponse.value = ""
                                    _currentThinking.value = ""
                                    _reconnectStatus.value = null
                                    _error.value = null
                                    _keyAttemptErrors.value = emptyList()
                                    autoNameIfNeeded()
                                    // 重新同步会话状态与上下文使用情况（后台降级自动同步）
                                    _promptCacheSnapshot.value = repository.getLastPromptCacheSnapshot(conversationId)
                                    _lastWorldBookResult.value = repository.getLastWorldBookActivationResult(conversationId)
                                    refreshContextUsage(evaluateAuto = true)
                                    evaluateAutoTimelineUpdate(content, savedReply, selectedOption,
                                        settings?.enableSessionMemory ?: conversation?.enableSessionMemory,
                                        settings?.enableTimeline ?: conversation?.enableTimeline ?: true)
                                    checkAndDispatchQueue()
                                }
                            }
                        },
                        onError = { errorMsg ->
                            // IO 已收到的错误先归属本轮，再切主线程收尾；同帧点击停止也能保存。
                            session.setAttemptError(errorMsg)
                            AiAssistantApp.instance.applicationScope.launch(Dispatchers.Main.immediate) {
                                slowTimeoutJob.cancel()
                                val isStillCurrentRound = ChatGenerationManager.isCurrentSession(conversationId, session)
                                if (isStillCurrentRound) {
                                    _reconnectStatus.value = null
                                    refreshContextUsage()
                                }
                                val partialResponse = session.currentResponse.value.trim()
                                val partialThinking = session.currentThinking.value.trim().ifEmpty { null }
                                val hasPartialContent = partialResponse.isNotBlank() || partialThinking != null

                                if (hasPartialContent) {
                                    // 需求 3：只要模型已经输出思考或部分回复，不管是否中断/取消/关闭连接，必须 100% 入库保存
                                    // （仅限当前轮次：被新一轮取代的旧轮次，其报错/残文不得再写进会话，
                                    // 否则表现为"重新生成后旧报错直接弹出"）
                                    if (isStillCurrentRound && session.isMessageSaved.compareAndSet(false, true)) {
                                        isMessageSaved = true
                                        session.setError(errorMsg)
                                        saveErrorReply(errorMsg, session, isUserStopping)
                                    }
                                    session.markFinished()
                                    ChatGenerationManager.removeSession(conversationId, session)
                                    if (isStillCurrentRound) {
                                        _isGenerating.value = false
                                        _generatingAnchor.value = null
                                        _currentResponse.value = ""
                                        _currentThinking.value = ""
                                    }
                                } else if (isUserStopping || errorMsg.contains("Socket closed", ignoreCase = true) || errorMsg.contains("Canceled", ignoreCase = true)) {
                                    session.markFinished()
                                    ChatGenerationManager.removeSession(conversationId, session)
                                    if (isStillCurrentRound) {
                                        _isGenerating.value = false
                                        _generatingAnchor.value = null
                                        _currentResponse.value = ""
                                        _currentThinking.value = ""
                                    }
                                } else {
                                    if (isStillCurrentRound && session.isMessageSaved.compareAndSet(false, true)) {
                                        isMessageSaved = true
                                        session.setError(errorMsg)
                                        saveErrorReply(errorMsg, session, false)
                                    }
                                    session.markFinished()
                                    ChatGenerationManager.removeSession(conversationId, session)
                                    if (isStillCurrentRound) {
                                        _isGenerating.value = false
                                        _generatingAnchor.value = null
                                        _error.value = errorMsg
                                        _currentResponse.value = ""
                                        _currentThinking.value = ""
                                    }
                                }
                            }
                        },
                        onContextFallbackPrompt = { reason ->
                            kotlinx.coroutines.withTimeoutOrNull(CONTEXT_FALLBACK_PROMPT_TIMEOUT_MS) {
                                kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                                    val promptState = com.aiassistant.domain.model.ContextFallbackPromptState(
                                        conversationId = conversationId,
                                        reason = reason,
                                        onDecision = { choice ->
                                            session._pendingContextFallbackPrompt.value = null
                                            _pendingContextFallbackPrompt.value = null
                                            if (cont.isActive) {
                                                cont.resumeWith(Result.success(choice))
                                            }
                                        }
                                    )
                                    session._pendingContextFallbackPrompt.value = promptState
                                    _pendingContextFallbackPrompt.value = promptState
                                    cont.invokeOnCancellation {
                                        session._pendingContextFallbackPrompt.value = null
                                        _pendingContextFallbackPrompt.value = null
                                    }
                                }
                            } ?: com.aiassistant.domain.model.ContextFallbackChoice.FALLBACK
                        }
                    )
                }
            } catch (e: Exception) {
                if (e !is CancellationException && !isUserStopping) session.setAttemptError(e.message ?: "未知错误")
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    slowTimeoutJob.cancel()
                    val isStillCurrentRound = ChatGenerationManager.isCurrentSession(conversationId, session)
                    if (isStillCurrentRound) {
                        _reconnectStatus.value = null
                    }
                    val partialResponse = session.currentResponse.value.trim()
                    val partialThinking = session.currentThinking.value.trim().ifEmpty { null }
                    val hasPartialContent = partialResponse.isNotBlank() || partialThinking != null
                    val errorMsg = e.message ?: "未知错误"

                    if (hasPartialContent) {
                        // 需求 3：异常分支同样 100% 抢救保存思考与正文（仅限当前轮次，旧轮次残文不得写回会话）
                        if (isStillCurrentRound && session.isMessageSaved.compareAndSet(false, true)) {
                            isMessageSaved = true
                            session.setError(errorMsg)
                            saveErrorReply(errorMsg, session, isUserStopping)
                        }
                        session.markFinished()
                        ChatGenerationManager.removeSession(conversationId, session)
                        if (isStillCurrentRound) {
                            _isGenerating.value = false
                            _generatingAnchor.value = null
                            _currentResponse.value = ""
                            _currentThinking.value = ""
                        }
                        return@withContext
                    }

                    if (isUserStopping || e is CancellationException || e.message?.contains("Socket closed", ignoreCase = true) == true || e.message?.contains("Canceled", ignoreCase = true) == true) {
                        session.markFinished()
                        ChatGenerationManager.removeSession(conversationId, session)
                        if (isStillCurrentRound) {
                            _isGenerating.value = false
                            _generatingAnchor.value = null
                            _currentResponse.value = ""
                            _currentThinking.value = ""
                        }
                        return@withContext
                    }
                    if (isStillCurrentRound) {
                        _isGenerating.value = false
                        _generatingAnchor.value = null
                    }
                    if (isStillCurrentRound && session.isMessageSaved.compareAndSet(false, true)) {
                        isMessageSaved = true
                        session.setError(errorMsg)
                        saveErrorReply(errorMsg, session, false)
                    }
                    session.markFinished()
                    ChatGenerationManager.removeSession(conversationId, session)
                    if (isStillCurrentRound) {
                        _isGenerating.value = false
                        _generatingAnchor.value = null
                        _error.value = errorMsg
                        _currentResponse.value = ""
                        _currentThinking.value = ""
                    }
                }
            } finally {
                slowTimeoutJob.cancel()
                session.pendingReplyDirection.value = null
                if (ChatGenerationManager.isCurrentSession(conversationId, session) || ChatGenerationManager.getSession(conversationId) == null) _pendingReplyDirection.value = null
                // Never await memory before the foreground request. One background pass
                // supplies both automatic memory and the review candidate, including on
                // ordinary chat errors; stopped/cancelled rounds do not launch new requests.
                if (!isUserStopping && !session.directionPhase && coroutineContext[Job]?.isActive == true) {
                    evaluateMemoryCandidate(
                        currentUserMsgId,
                        selectedOption,
                        settingsForMemory?.enableSessionMemory ?: conversation?.enableSessionMemory,
                        settingsForMemory?.enableTimeline ?: conversation?.enableTimeline
                    )
                }
            }
        }
        return true
    }

    private fun publishGenerationState(session: ChatGenerationManager.ActiveSession) {
        // Session 先保存真实输出，UI 回写在主线程重新核验身份，避免暂停/重发后旧回调复活缓冲。
        viewModelScope.launch(Dispatchers.Main.immediate) {
            if (!ChatGenerationManager.isCurrentSession(conversationId, session) || !session.isGenerating.value) return@launch
            _currentResponse.value = session.currentResponse.value
            _currentThinking.value = session.currentThinking.value
            syncGenerationAttemptStatus(session)
        }
    }

    private fun syncGenerationAttemptStatus(session: ChatGenerationManager.ActiveSession) {
        _error.value = session.error.value
        _reconnectStatus.value = session.reconnectStatus.value
        _keyAttemptErrors.value = session.keyAttemptErrors.value
    }

    private fun saveErrorReply(
        errorMsg: String,
        session: ChatGenerationManager.ActiveSession? = null,
        isUserStopping: Boolean = false
    ) {
        val partialResponse = (session?.currentResponse?.value ?: _currentResponse.value).trim()
        val partialThinking = (session?.currentThinking?.value ?: _currentThinking.value).trim().ifEmpty { null }
        val variantGroupId = session?.assistantVariantGroupId ?: activeAssistantVariantGroupId
        val variantIndex = session?.assistantVariantIndex ?: activeAssistantVariantIndex
        val savedModelName = session?.callingModel?.value?.ifBlank { null }
            ?: _currentModel.value?.ifBlank { null }
            ?: conversation?.modelName
        activeAssistantVariantGroupId = null
        activeAssistantVariantIndex = 1
        // 报错 / 中断气泡往往比流式气泡高得多：落库后让界面按发送贴底的同一机制跟随到底部。
        // 用户主动停止不抢滚动位置（停止时正文通常变短，跟随会造成跳动）。
        if (!isUserStopping) _errorScrollRequest.value += 1
        val expectedMutationEpoch = ChatGenerationManager.mutationEpoch(conversationId)
        AiAssistantApp.instance.applicationScope.launch {
            val content = when {
                isUserStopping -> GenerationUiStateRules.stoppedReplyContent(partialResponse)
                partialResponse.isNotBlank() -> {
                    "$partialResponse\n\n*(输出已被中断: $errorMsg)*"
                }
                !partialThinking.isNullOrBlank() -> {
                    "*(思考已输出，回复已被中断: $errorMsg)*"
                }
                else -> {
                    buildString {
                        append("请求失败\n\n")
                        append(errorMsg.trim().ifBlank { "未知错误" })
                        append("\n\n可以检查 API 地址、密钥、模型名称或网络状态后重试。")
                    }
                }
            }
            val message = Message(
                conversationId = conversationId,
                role = "assistant",
                content = content,
                thinkingContent = partialThinking,
                variantGroupId = variantGroupId,
                variantIndex = variantIndex,
                modelName = savedModelName,
                replyDirection = session?.selectedReplyDirection
            )
            try {
                repository.saveMessage(message, expectedMutationEpoch)
                withContext(Dispatchers.Main) {
                    loadConversation()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ChatViewModel", "Failed to save error/interrupted reply for conversation $conversationId", e)
            }
        }
    }

    fun stopGeneration() {
        val session = ChatGenerationManager.getSession(conversationId)
        if (session == null && !_isGenerating.value) return
        isUserStopping = true
        val shouldSave = session?.isMessageSaved?.compareAndSet(false, true) ?: !isMessageSaved
        // 先冻结本轮缓冲并取得保存权，再中断网络，取消回调不得抢写错误消息。
        val pendingErrors = session?.finishAndSnapshotPendingErrors()
            ?: (_keyAttemptErrors.value + listOfNotNull(_error.value)).distinct()
        session?.clearAttemptStatus()
        val responseToSave = (session?.currentResponse?.value ?: _currentResponse.value).trim()
        val thinkingToSave = (session?.currentThinking?.value ?: _currentThinking.value).trim().ifEmpty { null }
        val variantGroupId = session?.assistantVariantGroupId ?: activeAssistantVariantGroupId
        val variantIndex = session?.assistantVariantIndex ?: activeAssistantVariantIndex
        val savedModelName = session?.callingModel?.value?.ifBlank { null }
            ?: _currentModel.value?.ifBlank { null }
            ?: conversation?.modelName
        val expectedMutationEpoch = ChatGenerationManager.mutationEpoch(conversationId)
        val isDirectionPhase = session?.directionPhase == true
        if (session != null) ChatGenerationManager.removeSession(conversationId, session)
        // v2.6.8 需求 4：待确认提示可能挂在 Application 级会话上（用户离开过再回来），
        // 两处都要应答，避免请求协程继续挂起
        val stopFallbackChoice = com.aiassistant.domain.model.ContextFallbackChoice.IGNORE
        _pendingContextFallbackPrompt.value?.onDecision(stopFallbackChoice)
        _pendingContextFallbackPrompt.value = null
        session?.answerContextFallbackPrompt(stopFallbackChoice)
        repository.cancelActiveRequest(conversationId)
        (session?.generationJob ?: generationJob)?.cancel(CancellationException("用户暂停生成"))
        _isGenerating.value = false
        _generatingAnchor.value = null
        _pendingReplyDirection.value = null
        _currentResponse.value = ""
        _currentThinking.value = ""
        _reconnectStatus.value = null
        _error.value = null
        _keyAttemptErrors.value = emptyList()
        activeAssistantVariantGroupId = null
        activeAssistantVariantIndex = 1
        if (shouldSave) {
            isMessageSaved = true
            if (isDirectionPhase) return
            val finalContent = GenerationUiStateRules.stoppedReplyContent(responseToSave, pendingErrors)
            AiAssistantApp.instance.applicationScope.launch {
                val message = Message(
                    conversationId = conversationId,
                    role = "assistant",
                    content = finalContent,
                    thinkingContent = thinkingToSave,
                    variantGroupId = variantGroupId,
                    variantIndex = variantIndex,
                    modelName = savedModelName,
                    replyDirection = session?.selectedReplyDirection
                )
                try {
                    repository.saveMessage(message, expectedMutationEpoch)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("ChatViewModel", "Failed to save stopped reply for conversation $conversationId", e)
                }
            }
        }
    }

    fun translateMessageThinking(message: Message) {
        val thinking = message.thinkingContent
        if (thinking.isNullOrBlank()) return
        if (_translatingMessageIds.value.contains(message.id)) return

        viewModelScope.launch {
            _translatingMessageIds.update { it + message.id }
            try {
                val settings = AiAssistantApp.instance.personalizationManager.getSettings()
                val targetConfigId = if (settings.thinkingTranslationApiConfigId > 0L) {
                    settings.thinkingTranslationApiConfigId
                } else {
                    _currentModelOption.value?.apiConfigId ?: conversation?.apiConfigId ?: 0L
                }
                val targetModel = if (settings.thinkingTranslationModel.isNotBlank()) {
                    settings.thinkingTranslationModel
                } else {
                    _currentModel.value ?: conversation?.modelName.orEmpty()
                }

                val result = repository.translateThinkingContent(
                    thinkingText = thinking,
                    targetApiConfigId = targetConfigId,
                    targetModelName = targetModel
                )
                result.onSuccess { translated ->
                    repository.updateTranslatedThinking(message.id, translated)
                }.onFailure { e ->
                    _error.value = "思考链翻译失败: ${e.message}"
                }
            } catch (e: Exception) {
                _error.value = "思考链翻译异常: ${e.message}"
            } finally {
                _translatingMessageIds.update { it - message.id }
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    // 自动校准并修复数据库中历史可能存在的重复分支序号
    private fun repairDuplicateVariantIndices(messageList: List<Message>) {
        val grouped = messageList.filter { !it.variantGroupId.isNullOrBlank() }.groupBy { it.variantGroupId!! }
        grouped.forEach { (_, groupMsgs) ->
            if (groupMsgs.size > 1 && groupMsgs.map { it.variantIndex }.distinct().size < groupMsgs.size) {
                val sorted = groupMsgs.sortedWith(compareBy<Message> { it.variantIndex }.thenBy { it.createdAt }.thenBy { it.id })
                viewModelScope.launch(Dispatchers.IO) {
                    sorted.forEachIndexed { idx, msg ->
                        val expected = idx + 1
                        if (msg.variantIndex != expected) {
                            AiAssistantApp.instance.database.messageDao().updateMessageVariant(msg.id, msg.variantGroupId, expected)
                        }
                    }
                }
            }
        }
    }

    // 重新生成AI回复（支持传入指定目标消息或自动定位最后一条回复）
    fun regenerateLastMessage(targetAssistant: Message? = null) {
        if (_isGenerating.value) return

        viewModelScope.launch {
            val messages = repository.getMessagesList(conversationId)
            if (messages.isEmpty()) return@launch

            // 优先使用传入的目标消息，或者找到最后一条有效AI消息
            val lastAssistantMessage = targetAssistant?.let { target ->
                messages.firstOrNull { it.id == target.id } ?: target
            } ?: messages.lastOrNull { it.role == "assistant" } ?: return@launch

            val isError = AiRepository.isErrorPlaceholderMessage(lastAssistantMessage.content)
            val assistantIdx = messages.indexOfFirst { it.id == lastAssistantMessage.id }
            val lastUserMessage = (if (assistantIdx > 0) {
                messages.subList(0, assistantIdx).lastOrNull { it.role == "user" }
            } else null)
                ?: messages.lastOrNull { it.role == "user" && it.createdAt < lastAssistantMessage.createdAt }
                ?: messages.lastOrNull { it.role == "user" }
            if (lastUserMessage != null) {
                // 附件内容与正文分开存储；重新生成必须恢复原附件，包含无文字的图片/文件消息。
                // 在变更旧回复前解析，损坏的附件记录不得导致原回复丢失或静默降为纯文字请求。
                val originalAttachments = try {
                    lastUserMessage.attachments?.takeIf { it.isNotBlank() }?.let { raw ->
                        com.aiassistant.utils.AttachmentStorage.parseAttachmentsStrict(raw)
                    } ?: emptyList()
                } catch (_: Exception) {
                    _error.value = "原消息附件无法读取，请编辑该消息并重新添加附件后发送"
                    return@launch
                }
                if (lastUserMessage.content.isBlank() && originalAttachments.isEmpty()) {
                    _error.value = "原消息内容为空，请编辑后重新发送"
                    return@launch
                }
                if (isError) {
                    // 错误占位不保留为回复分支，但仅在原输入成功恢复后删除。
                    repository.deleteMessage(lastAssistantMessage)
                }
                val groupId = if (isError) {
                    lastAssistantMessage.variantGroupId
                } else {
                    lastAssistantMessage.variantGroupId ?: "reply_${lastAssistantMessage.id}"
                }
                if (!isError && lastAssistantMessage.variantGroupId == null) {
                    AiAssistantApp.instance.database.messageDao().updateMessageVariant(lastAssistantMessage.id, groupId, 1)
                }

                // 计算下一个 variantIndex：必须严格自增，杜绝序号冲突
                val nextIndex = if (groupId != null) {
                    if (isError) {
                        lastAssistantMessage.variantIndex.coerceAtLeast(1)
                    } else {
                        val groupVariants = messages.filter { it.variantGroupId == groupId || it.id == lastAssistantMessage.id }
                        val maxExistingIndex = groupVariants.maxOfOrNull { it.variantIndex } ?: 1
                        maxOf(groupVariants.size, maxExistingIndex) + 1
                    }
                } else 1

                sendMessageInternal(
                    content = lastUserMessage.content,
                    attachments = originalAttachments,
                    saveUserMessage = false,
                    assistantVariantGroupId = groupId,
                    assistantVariantIndex = nextIndex,
                    anchorUserMessageId = lastUserMessage.id,
                    retryReplyDirection = if (isError) lastAssistantMessage.replyDirection else null,
                    requestContentOverride = lastUserMessage.modelContent.takeIf {
                        lastUserMessage.injectionTargetMessageId == null || messages.any { target ->
                            target.id == lastUserMessage.injectionTargetMessageId && !target.isExcluded
                        }
                    }
                )
            }
        }
    }

    // 删除单条消息
    // v2.6.5 修正：删除消息绝不影响进行中的生成（v2.6.4 曾误改为删除即取消生成，导致正在
    // 连接/输出的回复直接消失）；删除同一位置的过去回复时，流式回复的挂载位置由
    // 生成锚点（触发本轮的用户消息）钉住，与被删消息无关，详见 ChatScreen 挂载判定。
    fun deleteMessage(message: Message) {
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        viewModelScope.launch {
            repository.deleteMessage(message)
        }
    }

    fun deleteMessagesFrom(message: Message) {
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        viewModelScope.launch {
            repository.deleteMessagesFrom(conversationId, message.createdAt)
        }
    }

    // 重命名对话标题
    fun renameConversation(
        newTitle: String,
        targetConversationId: Long = conversationId,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val cleanTitle = newTitle.trim()
                repository.updateConversationTitle(targetConversationId, cleanTitle)
                if (targetConversationId == conversationId) {
                    conversation = conversation?.copy(title = cleanTitle)
                    _uiState.update { it.copy(conversationTitle = cleanTitle) }
                }
                onComplete(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "重命名失败：${e.message ?: "请重试"}"
                onComplete(false)
            }
        }
    }

    // 自动生成标题（优先使用配置的独立自动命名模型）
    fun generateAutoTitle() {
        viewModelScope.launch {
            val generated = repository.generateConversationTitle(conversationId)
            if (generated != null) {
                renameConversation(generated)
            } else {
                val messages = repository.getMessagesList(conversationId)
                val firstUserMessage = messages.firstOrNull { it.role == "user" }
                if (firstUserMessage != null) {
                    val title = generateTitleFromContent(firstUserMessage.content)
                    renameConversation(title)
                }
            }
        }
    }

    private fun generateTitleFromContent(content: String): String {
        // 简单的标题生成逻辑
        val cleanContent = content.trim()
        return when {
            cleanContent.length <= 20 -> cleanContent
            cleanContent.contains("\n") -> cleanContent.substringBefore("\n").take(20) + "..."
            else -> cleanContent.take(20) + "..."
        }
    }

    private fun autoNameIfNeeded() {
        AiAssistantApp.instance.applicationScope.launch {
            val latestConversation = repository.getConversationById(conversationId) ?: return@launch
            if (latestConversation.title != "新对话" && latestConversation.title.isNotBlank()) {
                return@launch
            }

            val generatedTitle = repository.generateConversationTitle(conversationId)
            val fallbackTitle = repository.getMessagesList(conversationId)
                .firstOrNull { it.role == "user" }
                ?.content
                ?.let { generateTitleFromContent(it) }
            val title = generatedTitle ?: fallbackTitle ?: return@launch
            AiAssistantApp.instance.database.withTransaction {
                val current = repository.getConversationById(conversationId) ?: return@withTransaction
                if (current.title != latestConversation.title) return@withTransaction
                repository.updateConversationTitle(conversationId, title)
                conversation = current.copy(title = title)
                _uiState.update { it.copy(conversationTitle = title) }
            }
        }
    }

    fun updateSystemPrompt(prompt: String?) {
        val normalizedPrompt = normalizeSystemPrompt(prompt)
        conversation?.let { conv ->
            val updated = conv.copy(systemPrompt = normalizedPrompt)
            conversation = updated
            _uiState.update { it.copy(systemPrompt = normalizedPrompt) }
            systemPromptSaveJob?.cancel()
            systemPromptSaveJob = viewModelScope.launch {
                updateConversationFields { it.copy(systemPrompt = normalizedPrompt) }
            }
        }
    }

    private fun normalizeSystemPrompt(prompt: String?): String? {
        return prompt?.trim()?.ifBlank { null }
    }

    // 创建会话分支：基于 Room 事务批量落库、继承活跃模型与全部参数、深度克隆角色扮演与记忆设定
    fun createBranch(
        messageId: Long,
        sourceMessages: List<Message>? = null,
        onComplete: (Long, String) -> Unit
    ) {
        // 点击时立即占位，Room 事务尚未开始也不能重复排队创建相同分支。
        if (messageId <= 0L || !_creatingBranchMessageId.compareAndSet(null, messageId)) return
        viewModelScope.launch {
            try {
                val effectiveOption = _currentModelOption.value
                val rawMessages = if (!sourceMessages.isNullOrEmpty()) {
                    sourceMessages
                } else {
                    repository.getMessagesList(conversationId)
                }

                val (newConversationId, branchTitle) = repository.createBranchConversation(
                    parentId = conversationId,
                    branchMessageId = messageId,
                    sourceMessages = rawMessages,
                    activeApiConfigId = effectiveOption?.apiConfigId,
                    activeModelName = effectiveOption?.modelName
                )

                withContext(Dispatchers.Main) {
                    onComplete(newConversationId, branchTitle)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "创建分支对话失败", e)
                withContext(Dispatchers.Main) {
                    _error.value = "创建分支失败: ${e.message}"
                }
            } finally {
                _creatingBranchMessageId.value = null
            }
        }
    }

    fun createBranch(
        messageId: Long,
        sourceMessages: List<Message>? = null,
        onCompleteLegacy: (Long) -> Unit
    ) {
        createBranch(messageId, sourceMessages) { newId, _ -> onCompleteLegacy(newId) }
    }

    fun acceptPendingMemory(scope: String, customContent: String? = null) {
        val candidate = _pendingMemoryCandidate.value ?: return
        val finalContent = customContent?.trim()?.ifBlank { null } ?: candidate.distilledContent
        viewModelScope.launch {
            val targetScope = if (scope == "session" || scope == "conversation") "conversation" else "user"
            try {
                repository.saveConfirmedMemory(
                    content = finalContent,
                    scope = targetScope,
                    conversationId = if (targetScope == "conversation") candidate.conversationId else null,
                    sourceMessageId = candidate.sourceMessageId,
                    targetMemoryId = candidate.targetMemoryId.takeIf { targetScope == candidate.suggestedScope },
                    previousContent = candidate.previousContent,
                    category = candidate.category,
                    importance = candidate.importance,
                    relatedIdsJson = candidate.relatedIdsJson,
                    action = candidate.action
                )
                _pendingMemoryCandidate.compareAndSet(candidate, null)
                postSettingApplyNotice(
                    message = if (targetScope == "conversation") "已保存到本会话设定" else "已存为长期记忆",
                    tone = SettingApplyNoticeTone.Success,
                    showInspectAction = true
                )
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                postSettingApplyNotice(
                    message = e.message ?: "保存设定失败，候选已保留",
                    tone = SettingApplyNoticeTone.Error,
                    showInspectAction = false
                )
            }
        }
    }

    fun dismissPendingMemory() {
        _pendingMemoryCandidate.value = null
    }

    fun addSessionMemory(content: String) {
        val trimmed = content.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.addConversationMemory(conversationId, trimmed)
            loadConversation()
        }
    }

    fun updateSessionMemory(memory: MemoryItem) {
        viewModelScope.launch {
            val original = repository.getMemoryById(memory.id)
            repository.updateMemory(memory.copy(
                sourceMessageId = original?.sourceMessageId.takeIf { original?.content == memory.content },
                updatedAt = System.currentTimeMillis()
            ))
            loadConversation()
        }
    }

    fun toggleSessionMemory(id: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.setMemoryEnabled(id, isEnabled)
            loadConversation()
        }
    }

    fun deleteSessionMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            loadConversation()
        }
    }

    fun clearSessionMemories() {
        viewModelScope.launch {
            repository.clearConversationMemories(conversationId)
            loadConversation()
        }
    }

    fun startTimelineReconciliation(startFromDraft: Boolean = false, fromCheckpoint: Boolean = false) {
        if (_isReconcilingTimeline.value || _isApplyingTimeline.value) return
        if (!startFromDraft) {
            lastReconcileFromCheckpoint = fromCheckpoint
        }
        _isReconcilingTimeline.value = true
        _timelineReconcileProgress.value = when {
            startFromDraft -> "正在读取先前进度继续梳理..."
            fromCheckpoint -> "正在结合原有时间线，梳理后续新对话..."
            else -> "准备分析对话历史..."
        }
        timelineReconcileJob?.cancel()
        timelineReconcileJob = viewModelScope.launch {
            val activeCfgId = apiConfig?.id ?: _currentModelOption.value?.apiConfigId
            val activeModel = _currentModel.value?.ifBlank { null } ?: _currentModelOption.value?.modelName.orEmpty()
            try {
                val draft = if (startFromDraft) {
                    withContext(Dispatchers.IO) {
                        TimelineDraftManager.getDraft(AiAssistantApp.instance, conversationId)
                    }
                } else null
                val checkpoint = if (fromCheckpoint) {
                    _timelineCheckpoint.value ?: withContext(Dispatchers.IO) {
                        TimelineDraftManager.getCheckpoint(AiAssistantApp.instance, conversationId)
                    }
                } else null
                val existingNodes = if (fromCheckpoint) timelineNodes.value else null
                val result = repository.reconcileConversationTimeline(
                    conversationId = conversationId,
                    activeConfigId = activeCfgId,
                    activeModelName = activeModel,
                    startFromDraft = draft,
                    reconcileCheckpoint = checkpoint,
                    existingTimelineNodes = existingNodes,
                    onProgress = { step, total, detail ->
                        _timelineReconcileProgress.value = if (total > 1) "[$step/$total] $detail" else detail
                    },
                    onIntermediateResult = { intermediateDraft ->
                        TimelineDraftManager.saveDraft(AiAssistantApp.instance, intermediateDraft)
                        _liveReconcileDraft.value = intermediateDraft
                    }
                )
                _timelineReconcileResult.value = result
                _showTimelineReconcileDialog.value = true
            } catch (e: CancellationException) {
                // 用户主动取消，当前进度已实时留存在本地草稿文件
                Log.d("ChatViewModel", "时间线梳理已暂停/取消，中间结果已保存草稿")
            } catch (e: Exception) {
                _timelineReconcileResult.value = TimelineReconcileResult(
                    currentStoryTime = "未确定",
                    events = mutableListOf(),
                    extractionSource = "EXTRACTION_FAILED",
                    modelUsed = activeModel,
                    extractionErrorMessage = e.message ?: "提炼请求异常"
                )
                _showTimelineReconcileDialog.value = true
            } finally {
                val thisJob = coroutineContext[Job]
                if (timelineReconcileJob === thisJob) {
                    _isReconcilingTimeline.value = false
                    _timelineReconcileProgress.value = null
                    timelineReconcileJob = null
                }
            }
        }
    }

    /**
     * 从时间轴与多维设定审阅/失败弹窗触发重新读取与提取：
     * - 若本次是多段梳理在中途失败且留有未完成草稿，则从失败段接着重新提取；
     * - 若已提取完成或从草稿预览/首段失败触发，则清理旧草稿并按原模式（全量或断点）重新读取。
     */
    fun reExtractTimelineReconciliation() {
        if (_isReconcilingTimeline.value || _isApplyingTimeline.value) return
        val currentResult = _timelineReconcileResult.value
        val isFailureResult = currentResult?.extractionSource == "EXTRACTION_FAILED" ||
            currentResult?.extractionSource == "LOCAL_FALLBACK"
        dismissTimelineReconcileDialog()
        viewModelScope.launch {
            val existingDraft = _liveReconcileDraft.value ?: withContext(Dispatchers.IO) {
                getSavedTimelineDraft()
            }
            val canResumeIncompleteDraft = isFailureResult &&
                existingDraft != null &&
                !existingDraft.isCompleted &&
                existingDraft.lastProcessedMessageId > 0L
            if (!canResumeIncompleteDraft) {
                withContext(Dispatchers.IO) {
                    TimelineDraftManager.clearDraft(AiAssistantApp.instance, conversationId)
                }
                _liveReconcileDraft.value = null
            }
            startTimelineReconciliation(
                startFromDraft = canResumeIncompleteDraft,
                fromCheckpoint = lastReconcileFromCheckpoint
            )
        }
    }

    private fun evaluateAutoTimelineUpdate(
        userMsg: String, assistantReply: String, selectedOption: ChatModelOption, sessionMemoryEnabled: Boolean?,
        timelineEnabled: Boolean
    ) {
        if (!timelineEnabled) return
        val epoch = ChatGenerationManager.mutationEpoch(conversationId)
        ChatGenerationManager.beginTimelineExtraction(conversationId)
        AiAssistantApp.instance.applicationScope.launch(Dispatchers.IO) {
            try {
                val result = repository.evaluateAndAutoUpdateTimeline(
                    conversationId = conversationId,
                    userMessage = userMsg,
                    assistantReply = assistantReply,
                    activeConfigId = selectedOption.apiConfigId,
                    activeModelName = selectedOption.modelName,
                    sessionMemoryEnabled = sessionMemoryEnabled
                )
                if (result != null && epoch == ChatGenerationManager.mutationEpoch(conversationId)) {
                    // 需求 1：自动识别到的时间和事件放入待确认提案，由用户在界面交互确认后再应用
                    ChatGenerationManager.offerTimelineProposal(conversationId, result)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ChatViewModel", "自动更新时间线后台任务异常: ${e.message}")
                if (epoch == ChatGenerationManager.mutationEpoch(conversationId)) {
                    ChatGenerationManager.offerTimelineProposal(
                        conversationId,
                        AutoTimelineUpdateResult(
                            updatedStoryTime = null,
                            newEvent = null,
                            summaryNotice = "本轮提取未完成",
                            extractionErrorMessage = "本轮提取失败，请点击重新提取或检查模型配置",
                            sourceUserMessage = userMsg,
                            sourceAssistantReply = assistantReply,
                            sourceConfigId = selectedOption.apiConfigId,
                            sourceModelName = selectedOption.modelName,
                            sourceSessionMemoryEnabled = sessionMemoryEnabled
                        )
                    )
                }
            } finally {
                ChatGenerationManager.endTimelineExtraction(conversationId)
            }
        }
    }

    /**
     * 点击本轮时间线与设定待确认/失败弹窗的重新提取按键：
     * 原子消费旧提案后重新读取该轮原文并再次提取，提取完成时优先置顶展示；
     * 若本轮确实无新时间线或设定则给出明确轻提示。
     */
    fun reExtractTimelineProposal(proposal: AutoTimelineUpdateResult) {
        if (!ChatGenerationManager.consumeTimelineProposal(conversationId, proposal)) return
        if (_pendingTimelineBasisConflict.value?.proposal?.proposalId == proposal.proposalId) {
            _pendingTimelineBasisConflict.value = null
        }
        val latestMessages = _messages.value
            .filter { !it.isExcluded && !AiRepository.isErrorPlaceholderMessage(it.content) }
        val userMsg = proposal.sourceUserMessage
            ?: latestMessages.lastOrNull { it.role == "user" }?.content.orEmpty()
        val assistantReply = proposal.sourceAssistantReply
            ?: latestMessages.lastOrNull { it.role == "assistant" }?.content.orEmpty()
        if (userMsg.isBlank() && assistantReply.isBlank()) {
            postSettingApplyNotice("未找到可重新读取的本轮对话内容", SettingApplyNoticeTone.Info, showInspectAction = false)
            return
        }
        val activeOption = _currentModelOption.value
        val targetConfigId = activeOption?.apiConfigId ?: proposal.sourceConfigId ?: apiConfig?.id ?: conversation?.apiConfigId
        val targetModelName = activeOption?.modelName?.ifBlank { null }
            ?: _currentModel.value?.ifBlank { null }
            ?: proposal.sourceModelName
            ?: conversation?.modelName
        val sessionMemEnabled = proposal.sourceSessionMemoryEnabled
            ?: (if (_useTempSettings.value) _tempSettings.value.enableSessionMemory else conversation?.enableSessionMemory)
        val epoch = ChatGenerationManager.mutationEpoch(conversationId)
        ChatGenerationManager.beginTimelineExtraction(conversationId)
        AiAssistantApp.instance.applicationScope.launch(Dispatchers.IO) {
            try {
                val result = repository.evaluateAndAutoUpdateTimeline(
                    conversationId = conversationId,
                    userMessage = userMsg,
                    assistantReply = assistantReply,
                    activeConfigId = targetConfigId,
                    activeModelName = targetModelName,
                    sessionMemoryEnabled = sessionMemEnabled
                )
                if (epoch == ChatGenerationManager.mutationEpoch(conversationId)) {
                    if (result != null) {
                        ChatGenerationManager.offerTimelineProposal(conversationId, result, prioritize = true)
                    } else {
                        postSettingApplyNotice("重新提取完成，本轮未发现新的时间线或设定", SettingApplyNoticeTone.Info, showInspectAction = false)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ChatViewModel", "重新提取时间线后台任务异常: ${e.message}")
                if (epoch == ChatGenerationManager.mutationEpoch(conversationId)) {
                    ChatGenerationManager.offerTimelineProposal(
                        conversationId,
                        AutoTimelineUpdateResult(
                            updatedStoryTime = null,
                            newEvent = null,
                            summaryNotice = "本轮提取未完成",
                            extractionErrorMessage = "重新提取失败，请检查模型配置或稍后重试",
                            sourceUserMessage = userMsg,
                            sourceAssistantReply = assistantReply,
                            sourceConfigId = targetConfigId,
                            sourceModelName = targetModelName,
                            sourceSessionMemoryEnabled = sessionMemEnabled
                        ),
                        prioritize = true
                    )
                }
            } finally {
                ChatGenerationManager.endTimelineExtraction(conversationId)
            }
        }
    }

    private fun evaluateMemoryCandidate(
        messageId: Long?,
        selectedOption: ChatModelOption,
        sessionMemoryEnabled: Boolean?,
        timelineEnabled: Boolean? = null
    ) {
        if (_uiState.value.roleplaySession == null && messageId != null) {
            AiAssistantApp.instance.applicationScope.launch(Dispatchers.IO) {
                try {
                    val candidate = repository.processSavedMessageMemory(
                        messageId = messageId,
                        activeConfigId = selectedOption.apiConfigId,
                        activeModelName = selectedOption.modelName,
                        sessionMemoryEnabled = sessionMemoryEnabled,
                        timelineEnabled = timelineEnabled
                    )
                    if (candidate != null) {
                        if (candidate.alreadySavedMemoryId != null) {
                            // 静默自动入库模式下已落库，给出轻量提示而非重复确认弹窗
                            val label = if (candidate.suggestedScope == "conversation") "已自动记入会话设定" else "已自动记入长期记忆"
                            postSettingApplyNotice(
                                message = "$label：${candidate.distilledContent.take(36)}",
                                tone = SettingApplyNoticeTone.Success,
                                showInspectAction = true
                            )
                        } else if (sessionMemoryEnabled != false) {
                            _pendingMemoryCandidate.value = candidate
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("ChatViewModel", "后台提取记忆候选异常: ${e.message}")
                }
            }
        }
    }

    fun applyTimelineProposal(
        proposal: AutoTimelineUpdateResult,
        forceApplyChangedTimeline: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                repository.applyAutoTimelineProposal(
                    conversationId = conversationId,
                    proposal = proposal,
                    forceApplyChangedTimeline = forceApplyChangedTimeline
                )
                _pendingTimelineBasisConflict.value = null
                ChatGenerationManager.dismissTimelineProposal(conversationId, proposal)
                val appliedTimeline = (proposal.applyStoryTime && !proposal.updatedStoryTime.isNullOrBlank()) ||
                    (proposal.applyNewEvent && proposal.newEvent?.content?.isNotBlank() == true)
                val appliedSettings = proposal.atemporalSettings.any { it.isSelected && it.content.isNotBlank() }
                val noticeMessage = when {
                    appliedTimeline && appliedSettings -> "已保存确认的时间线与设定"
                    appliedTimeline -> "已保存确认的时间线"
                    else -> "已保存确认的设定"
                }
                postSettingApplyNotice(
                    message = noticeMessage,
                    tone = SettingApplyNoticeTone.Success,
                    showInspectAction = true
                )
                loadConversation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: com.aiassistant.data.repository.TimelineBasisChangedException) {
                Log.w("ChatViewModel", "时间线原事实依据已改变，等待二次确认: ${e.message}")
                _pendingTimelineBasisConflict.value = PendingTimelineBasisConflict(
                    proposal = proposal,
                    currentEventContent = e.currentEventContent,
                    currentTimeTag = e.currentTimeTag,
                    currentCategory = e.currentCategory,
                    wasDeletedOrRetimed = e.wasDeletedOrRetimed
                )
            } catch (e: Exception) {
                Log.e("ChatViewModel", "应用时间线提案失败: ${e.message}", e)
                postSettingApplyNotice(
                    message = e.message?.takeIf { it.contains("请重新提取") }
                        ?: "保存失败，待确认内容已保留，请重试",
                    tone = SettingApplyNoticeTone.Error,
                    showInspectAction = false
                )
            }
        }
    }

    fun confirmPendingTimelineBasisConflict() {
        val conflict = _pendingTimelineBasisConflict.value ?: return
        _pendingTimelineBasisConflict.value = null
        applyTimelineProposal(conflict.proposal, forceApplyChangedTimeline = true)
    }

    fun dismissPendingTimelineBasisConflict() {
        _pendingTimelineBasisConflict.value = null
    }

    fun dismissTimelineReconcileDialog() {
        _showTimelineReconcileDialog.value = false
        _timelineReconcileResult.value = null
        _timelineApplyError.value = null
    }

    fun getSavedTimelineDraft(): TimelineReconcileDraft? {
        return TimelineDraftManager.getDraft(AiAssistantApp.instance, conversationId)
    }

    fun hasTimelineDraft(): Boolean {
        return TimelineDraftManager.hasDraft(AiAssistantApp.instance, conversationId)
    }

    fun clearTimelineDraft() {
        TimelineDraftManager.clearDraft(AiAssistantApp.instance, conversationId)
        _liveReconcileDraft.value = null
    }

    fun openSavedDraftForReview() = openTimelineDraftForReview(preferLive = false)

    fun openLiveDraftForReview() = openTimelineDraftForReview(preferLive = true)

    private fun openTimelineDraftForReview(preferLive: Boolean) {
        viewModelScope.launch {
            // 可编辑审阅先暂停提取，冻结事实与水线，避免后台刷新覆盖用户审阅内容。
            timelineReconcileJob?.cancelAndJoin()
            timelineReconcileJob = null
            val draft = try {
                val candidate = if (preferLive) _liveReconcileDraft.value ?: getSavedTimelineDraft()
                    else getSavedTimelineDraft() ?: _liveReconcileDraft.value
                TimelineDraftManager.sanitizeDraft(candidate) ?: return@launch
            } catch (e: Exception) {
                _error.value = "读取时间线草稿失败，请重试"
                return@launch
            }
            _timelineReconcileResult.value = TimelineReconcileResult(
                currentStoryTime = draft.currentStoryTime,
                events = draft.events.toMutableList(),
                atemporalSettings = draft.atemporalSettings.toMutableList(),
                extractionSource = if (preferLive) "LIVE_PROGRESS" else "SAVED_DRAFT",
                lastProcessedMessageId = draft.lastProcessedMessageId
            )
            _showTimelineReconcileDialog.value = true
        }
    }

    fun applySavedDraft() {
        val draft = try {
            TimelineDraftManager.sanitizeDraft(getSavedTimelineDraft()) ?: return
        } catch (e: Exception) {
            Log.w("ChatViewModel", "应用时间线草稿失败，已忽略损坏草稿: ${e.message}")
            return
        }
        applyReconciledTimeline(
            currentStoryTime = draft.currentStoryTime,
            events = draft.events,
            confirmedSettings = draft.atemporalSettings,
            reviewedMessageId = draft.lastProcessedMessageId
        )
    }

    fun applyReconciledTimeline(
        currentStoryTime: String,
        events: List<TimelineEventItem>,
        confirmedSettings: List<AtemporalSettingItem> = emptyList(),
        reviewedMessageId: Long? = null,
        applyStoryTime: Boolean = true,
        applyTimelineEvents: Boolean = true
    ) {
        if (_isApplyingTimeline.value) return
        _isApplyingTimeline.value = true
        _timelineApplyError.value = null
        val sourceMessageId = reviewedMessageId
            ?: _timelineReconcileResult.value?.lastProcessedMessageId?.takeIf { it > 0 }
            ?: 0L
        val reviewedMessages = _messages.value
            .filter { !it.isExcluded && it.role != "system" && it.content.isNotBlank() }
            .sortedWith(compareBy<Message> { it.createdAt }.thenBy { it.id })
        viewModelScope.launch {
            try {
                timelineReconcileJob?.cancelAndJoin()
                timelineReconcileJob = null
                val cleanStoryTime = currentStoryTime.trim().takeIf { it.isNotBlank() && it != "未确定" }
                val nodesToSave = events.filter { it.isSelected && it.content.isNotBlank() }.mapIndexed { idx, ev ->
                    TimelineNode(conversationId = conversationId, timeTag = ev.timeTag.trim(),
                        event = ev.content.trim(), category = ev.category.key, orderIndex = idx)
                }
                val shouldApplyTimelineEvents = applyTimelineEvents && nodesToSave.isNotEmpty()
                val hasConfirmedSettings = confirmedSettings.any { it.isSelected && it.content.isNotBlank() }
                AiAssistantApp.instance.database.withTransaction {
                    // 1. 故事时间独立存入 Conversation 表
                    if (applyStoryTime) {
                        repository.updateStoryTime(conversationId, cleanStoryTime)
                    }

                    // 2. 时间标签保留原文证据与人工顺序，不强制改写成日历；未勾选任何时间节点时不覆盖原有时间线。
                    if (shouldApplyTimelineEvents) {
                        repository.replaceTimelineNodes(conversationId, nodesToSave)

                        // 3. 清理之前误存放在 memory_items 中的时间线碎片，但完整保留用户自定义的纯净设定与规则
                        try {
                            val oldMemories = repository.getConversationMemoriesList(conversationId)
                            for (oldMem in oldMemories) {
                                val trimmed = oldMem.content.trim()
                                if (trimmed.startsWith("【当前故事时间】：") || trimmed.startsWith("当前故事时间：") || TimelineMemoryHelper.isExplicitTimelineEvent(trimmed)) {
                                    repository.deleteMemory(oldMem.id)
                                }
                            }
                        } catch (e: Exception) {
                            Log.w("ChatViewModel", "清理旧时间线记忆缓存失败: ${e.message}")
                        }
                    }

                    // 所有设定由同一个增量维护入口保存，不重复插入旧设定或角色记忆镜像。
                    repository.applyConfirmedSessionSettings(conversationId, confirmedSettings)
                    val latest = AiAssistantApp.instance.database.conversationDao().getConversationById(conversationId)
                        ?: error("当前会话已不存在")
                    if ((shouldApplyTimelineEvents || hasConfirmedSettings) && latest.enableSessionMemory != true) {
                        repository.updateConversation(latest.copy(enableSessionMemory = true))
                    }
                } // transaction: 时间、事件与设定共同提交；冲突时全部回滚。

                // 仅当实际写入时间节点时推进时间线水线检查点 (Checkpoint)
                if (shouldApplyTimelineEvents) {
                    try {
                        val lastIdx = reviewedMessages.indexOfFirst { it.id == sourceMessageId }
                            .takeIf { it >= 0 }?.let { it + 1 } ?: 0
                        val checkpoint = TimelineReconcileCheckpoint(
                            conversationId = conversationId,
                            lastReconciledMessageId = sourceMessageId,
                            lastReconciledMessageIndex = lastIdx,
                            totalMessageCountAtReconciliation = reviewedMessages.size,
                            storyTimeAtReconciliation = cleanStoryTime,
                            nodeCountAtReconciliation = nodesToSave.size,
                            timestamp = System.currentTimeMillis()
                        )
                        TimelineDraftManager.saveCheckpoint(AiAssistantApp.instance, checkpoint)
                        _timelineCheckpoint.value = checkpoint
                    } catch (e: Exception) {
                        Log.w("ChatViewModel", "记录时间线水线检查点失败: ${e.message}")
                    }
                }

                // 清理已应用的草稿
                TimelineDraftManager.clearDraft(AiAssistantApp.instance, conversationId)
                _liveReconcileDraft.value = null

                dismissTimelineReconcileDialog()
                val appliedTimeline = applyStoryTime || shouldApplyTimelineEvents
                val noticeMsg = when {
                    appliedTimeline && hasConfirmedSettings -> "已保存时间线与设定"
                    appliedTimeline -> "已保存时间线"
                    else -> "已保存确认的设定"
                }
                postSettingApplyNotice(
                    message = noticeMsg,
                    tone = SettingApplyNoticeTone.Success,
                    showInspectAction = true
                )
                loadConversation()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                Log.e("ChatViewModel", "保存时间线与设定失败", e)
                val errMsg = e.message ?: "保存失败，提取结果和草稿已保留，请重试"
                _timelineApplyError.value = errMsg
                postSettingApplyNotice(
                    message = errMsg,
                    tone = SettingApplyNoticeTone.Error,
                    showInspectAction = false
                )
            } finally {
                _isApplyingTimeline.value = false
            }
        }
    }

    // -------------------------------------------------------------
    // 用户对独立时间线的编辑与管理操作接口（满足需求 1）
    // -------------------------------------------------------------
    fun updateCurrentStoryTime(newTime: String?) {
        viewModelScope.launch {
            repository.updateStoryTime(conversationId, newTime?.trim()?.takeIf { it.isNotBlank() && it != "未确定" })
            loadConversation()
        }
    }

    fun addTimelineNode(timeTag: String, event: String, category: String = TimelineCategory.PLOT_EVENT.key) {
        viewModelScope.launch {
            val currentNodes = timelineNodes.value
            val nextOrder = (currentNodes.maxOfOrNull { it.orderIndex } ?: 0) + 1
            repository.addTimelineNode(
                TimelineNode(
                    conversationId = conversationId,
                    timeTag = timeTag.trim(),
                    event = event.trim(),
                    category = category,
                    orderIndex = nextOrder,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateTimelineNode(node: TimelineNode) {
        viewModelScope.launch {
            repository.updateTimelineNode(node.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteTimelineNode(nodeId: Long) {
        viewModelScope.launch {
            repository.deleteTimelineNodeById(nodeId)
        }
    }

    fun clearTimeline() {
        viewModelScope.launch {
            repository.clearTimeline(conversationId)
            repository.updateStoryTime(conversationId, null)
            TimelineDraftManager.clearDraft(AiAssistantApp.instance, conversationId)
            TimelineDraftManager.clearCheckpoint(AiAssistantApp.instance, conversationId)
            _liveReconcileDraft.value = null
            _timelineCheckpoint.value = null
            loadConversation()
        }
    }

    fun clearTimelineCheckpoint() {
        TimelineDraftManager.clearCheckpoint(AiAssistantApp.instance, conversationId)
        _timelineCheckpoint.value = null
    }

    fun getNewMessagesCountSinceCheckpoint(): Int {
        val checkpoint = _timelineCheckpoint.value ?: return 0
        val allMsgs = _messages.value.filter { !it.isExcluded && it.role != "system" && it.content.isNotBlank() }
        return allMsgs.count { it.id > checkpoint.lastReconciledMessageId }
    }

    fun convertToRoleplay(
        charName: String? = null,
        charIdentity: String? = null,
        charPersonality: String? = null,
        scenarioName: String? = null,
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val db = AiAssistantApp.instance.database
            val converter = com.aiassistant.utils.ConversationConverter(
                conversationDao = db.conversationDao(),
                messageDao = db.messageDao(),
                roleplaySessionDao = db.roleplaySessionDao(),
                characterProfileDao = db.characterProfileDao(),
                roleplayScenarioDao = db.roleplayScenarioDao(),
                memoryDao = db.memoryDao(),
                timelineNodeDao = db.timelineNodeDao(),
                roleplayMemoryDao = db.roleplayMemoryDao(),
                database = db,
                apiConfigDao = db.apiConfigDao()
            )
            val sessionId = converter.convertToRoleplay(
                conversationId = conversationId,
                charName = charName,
                charIdentity = charIdentity,
                charPersonality = charPersonality,
                scenarioName = scenarioName
            )
            loadConversation()
            onSuccess(sessionId)
        }
    }

    fun convertToNormal(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val db = AiAssistantApp.instance.database
            val converter = com.aiassistant.utils.ConversationConverter(
                conversationDao = db.conversationDao(),
                messageDao = db.messageDao(),
                roleplaySessionDao = db.roleplaySessionDao(),
                characterProfileDao = db.characterProfileDao(),
                roleplayScenarioDao = db.roleplayScenarioDao(),
                memoryDao = db.memoryDao(),
                timelineNodeDao = db.timelineNodeDao(),
                roleplayMemoryDao = db.roleplayMemoryDao(),
                database = db,
                apiConfigDao = db.apiConfigDao()
            )
            val success = converter.convertToNormal(conversationId)
            if (success) {
                loadConversation()
                onSuccess()
            }
        }
    }

    override fun onCleared() {
        contextOperationJob?.cancel()
        super.onCleared()
        if (isPrivateConversation) {
            destroyPrivateConversation()
        } else {
            // generationJob运行在Application级作用域中，退出页面后会继续完成并保存回复。
            autoNameIfNeeded()
        }
    }

    fun leaveConversation(onComplete: () -> Unit) {
        cancelContextOperation()
        if (isPrivateConversation) {
            destroyPrivateConversation()
        } else {
            autoNameIfNeeded()
        }
        onComplete()
    }

    private fun destroyPrivateConversation() {
        if (privateExitHandled) return
        privateExitHandled = true
        isUserStopping = true
        val activeSession = ChatGenerationManager.getSession(conversationId)
        activeSession?.isMessageSaved?.set(true)
        ChatGenerationManager.cancelSession(conversationId)
        repository.cancelActiveRequest(conversationId)
        activeSession?.generationJob?.cancel(CancellationException("隐私对话退出"))
        generationJob?.cancel(CancellationException("隐私对话退出"))
        AiAssistantApp.instance.applicationScope.launch {
            runCatching { repository.destroyPrivateConversation(conversationId) }
                .onFailure { Log.w("ChatViewModel", "Failed to destroy private conversation $conversationId", it) }
        }
    }

    fun sendPlotAction(action: PlotAction, customInstruction: String? = null) {
        val session = _uiState.value.roleplaySession ?: return
        when (action) {
            PlotAction.REGENERATE -> {
                regenerateLastMessage()
            }
            PlotAction.ROLLBACK -> {
                viewModelScope.launch {
                    val messages = repository.getMessagesList(conversationId)
                    val lastAssistant = messages.lastOrNull { it.role == "assistant" }
                    if (lastAssistant != null) {
                        repository.deleteMessage(lastAssistant)
                    }
                }
            }
            else -> {
                viewModelScope.launch {
                    val instruction = AiAssistantApp.instance.roleplayRepository.processPlotAction(session.id, action, customInstruction)
                    sendMessage(instruction)
                }
            }
        }
    }

    fun triggerCharacterOpening() {
        val session = _uiState.value.roleplaySession ?: return
        val character = _uiState.value.roleplayCharacter
        val scenario = _uiState.value.roleplayScenario
        viewModelScope.launch {
            val greeting = character?.greeting?.trim()
            if (!greeting.isNullOrBlank()) {
                val assistantMsg = Message(
                    conversationId = conversationId,
                    role = "assistant",
                    content = greeting,
                    tokenCount = com.aiassistant.data.repository.AiRepository.estimateTokenCount(greeting),
                    modelName = _currentModel.value?.ifBlank { null } ?: conversation?.modelName
                )
                repository.saveMessage(assistantMsg)
            } else {
                val charName = character?.name ?: "角色"
                val scenarioDesc = scenario?.let { "当前场景为【${it.name}】（${it.location.ifBlank { "" }} ${it.environment.ifBlank { "" }}）。" }.orEmpty()
                val openingPrompt = "【导演开场指令】${scenarioDesc}请以【$charName】的身份，根据角色设定与当前场景世界观，开启故事的第一幕，展现角色当前的动作、神态与首句对话，为故事奠定氛围并留出互动切入点。"
                sendMessage(openingPrompt)
            }
        }
    }

    fun togglePinMessage(message: Message) {
        viewModelScope.launch {
            val updated = message.copy(isPinned = !message.isPinned)
            repository.updateMessage(updated)
        }
    }

    fun toggleExcludeMessage(message: Message) {
        if (ChatGenerationManager.getSession(conversationId)?.directionPhase == true) stopGeneration()
        viewModelScope.launch {
            val updated = message.copy(isExcluded = !message.isExcluded)
            repository.updateMessage(updated)
            refreshContextUsage()
        }
    }

    fun updateNarrativeMode(mode: NarrativeMode) {
        val session = _uiState.value.roleplaySession ?: return
        viewModelScope.launch {
            AiAssistantApp.instance.roleplayRepository.updateSession(session.copy(narrativeMode = mode.value))
            _uiState.update { it.copy(narrativeMode = mode) }
        }
    }

    fun appendAndMergeStoryBundle(
        newCharacters: List<CharacterProfile>,
        newScenario: RoleplayScenario?,
        resolutionMap: Map<String, com.aiassistant.ui.screens.roleplay.ConflictAction>,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                storySettingsSaveMutex.withLock {
                    val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                    var updated = roleplayRepo.getSessionByConversationId(conversationId)
                        ?: error("当前作品不存在")
                    var effective = roleplayRepo.getEffectiveCharactersForSession(updated)
                    newCharacters.forEach { incoming ->
                        val existing = effective.firstOrNull { it.name.trim() == incoming.name.trim() }
                        val action = resolutionMap[incoming.name.trim()]
                            ?: com.aiassistant.ui.screens.roleplay.ConflictAction.MERGE
                        val edited = when {
                            existing == null -> incoming.copy(id = 0)
                            action == com.aiassistant.ui.screens.roleplay.ConflictAction.CREATE_COPY -> incoming.copy(id = 0, name = "${incoming.name} (副本)")
                            action == com.aiassistant.ui.screens.roleplay.ConflictAction.OVERWRITE -> incoming.copy(id = existing.id)
                            else -> com.aiassistant.utils.RoleplaySmartAnalyzer.mergeCharacters(existing, incoming).copy(id = existing.id)
                        }
                        updated = StorySessionBindings.upsertCharacter(updated, updated.getCustomizedCharacters(effective), edited)
                        effective = updated.getParticipatingCharacters(emptyList())
                    }
                    if (newScenario != null) {
                        val existing = roleplayRepo.getEffectiveScenarioForSession(updated)
                        val world = if (existing == null) newScenario.copy(id = -1L)
                            else com.aiassistant.utils.RoleplaySmartAnalyzer.mergeScenarios(existing, newScenario).copy(id = existing.id)
                        updated = updated.copy(scenarioId = world.id.takeIf { it > 0 }, customScenarioData = gson.toJson(world))
                    }
                    roleplayRepo.updateSession(updated)
                    val world = roleplayRepo.getEffectiveScenarioForSession(updated)
                    _uiState.update { it.copy(roleplaySession = updated, roleplayCharacter = effective.firstOrNull(),
                        roleplayCharacters = effective, roleplayScenario = world) }
                }
                onComplete(true, null)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { onComplete(false, "追加融合失败：${failure.message}") }
        }
    }

    fun updateStorySessionContext(
        characterIds: List<Long>,
        scenarioId: Long?,
        narrativeMode: NarrativeMode,
        plotSummary: String
    ) {
        viewModelScope.launch {
            persistStorySessionContext(characterIds, scenarioId, narrativeMode, plotSummary)
        }
    }

    fun saveStorySettings(
        characterIds: List<Long>,
        scenarioId: Long?,
        narrativeMode: NarrativeMode,
        plotSummary: String,
        settings: TempChatSettings,
        prompt: String?
    ): Job {
        val saveJob = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                storySettingsSaveMutex.withLock {
                    settingsSaveJob?.join()
                    systemPromptSaveJob?.join()
                    persistStorySessionContext(
                        characterIds = characterIds,
                        scenarioId = scenarioId,
                        narrativeMode = narrativeMode,
                        plotSummary = plotSummary,
                        settings = settings
                    )
                    updateChatSettings(settings, prompt, syncRoleplaySession = false)
                    settingsSaveJob?.join()
                    systemPromptSaveJob?.join()
                    check(settingsSaveJob?.isCancelled != true && systemPromptSaveJob?.isCancelled != true) { "对话设置保存被取消" }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                _error.value = "故事设置未能保存，请保留当前编辑并重试。"
                throw CancellationException("故事设置保存失败").apply { initCause(failure) }
            }
        }
        storySettingsSaveJob = saveJob
        saveJob.start()
        return saveJob
    }

    private suspend fun persistStorySessionContext(
        characterIds: List<Long>,
        scenarioId: Long?,
        narrativeMode: NarrativeMode,
        plotSummary: String,
        settings: TempChatSettings? = null
    ) {
        val roleplayRepo = AiAssistantApp.instance.roleplayRepository
        val currentSession = roleplayRepo.getSessionByConversationId(conversationId) ?: error("当前作品已不存在")
        val effectiveCharacters = roleplayRepo.getEffectiveCharactersForSession(currentSession)
        val libraryCharacters = roleplayRepo.getCharactersByIds(characterIds.filter { it > 0 })
        val selected = StorySessionBindings.select(currentSession,
            (currentSession.getCustomizedCharacters(effectiveCharacters) + libraryCharacters).distinctBy { it.id },
            characterIds, scenarioId, narrativeMode, plotSummary)
        val withWorldBook = if (settings != null) {
            selected.copy(
                enableExternalMemory = settings.enableExternalMemory,
                enableWorldBook = settings.enableWorldBook,
                activeWorldBookIds = settings.activeWorldBookIds
            )
        } else selected
        val updated = if (withWorldBook.customScenarioData == null && withWorldBook.scenarioId != null) {
            val world = roleplayRepo.getScenarioById(withWorldBook.scenarioId)
            withWorldBook.copy(customScenarioData = world?.let { gson.toJson(it) })
        } else withWorldBook
        roleplayRepo.updateSession(updated)
        val rpCharacters = roleplayRepo.getEffectiveCharactersForSession(updated)
        val rpScenario = roleplayRepo.getEffectiveScenarioForSession(updated)
        _uiState.update {
            it.copy(
                roleplaySession = updated,
                roleplayCharacter = rpCharacters.firstOrNull(),
                roleplayCharacters = rpCharacters,
                roleplayScenario = rpScenario,
                narrativeMode = narrativeMode
            )
        }
    }

    fun saveLocalCharacterOverride(editedCharacter: CharacterProfile) = addNewLocalCharacter(editedCharacter)

    fun saveLocalScenarioOverride(editedScenario: RoleplayScenario) = saveLocalScenario(editedScenario)

    fun analyzeAndProposeSettingFromInput(
        text: String,
        onProgress: (String) -> Unit = {},
        onNoProposal: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val currentConfig = apiConfig?.takeIf { it.isEnabled } ?: repository.getDefaultApiConfig()
                if (currentConfig == null) {
                    val msg = "未找到可用的 API 配置"
                    _uiState.update {
                        it.copy(
                            suggestedProposal = ProposedSettingBundle(
                                summary = "故事设定提取失败",
                                sourceText = text,
                                errorMessage = msg
                            )
                        )
                    }
                    withContext(Dispatchers.Main) { onError(msg) }
                    return@launch
                }
                val modelToUse = _currentModel.value ?: currentConfig.modelName
                withContext(Dispatchers.Main) { onProgress("正在结合故事已有设定进行精准分析...") }
                val currentChars = _uiState.value.roleplayCharacters
                val currentScenario = _uiState.value.roleplayScenario
                val proposal = com.aiassistant.utils.RoleplaySmartAnalyzer.analyzeStoryInputForProposal(
                    context = AiAssistantApp.instance,
                    rawText = text,
                    existingCharacters = currentChars,
                    existingScenario = currentScenario,
                    repository = repository,
                    preferredConfig = currentConfig,
                    selectedModel = modelToUse,
                    onProgress = { msg ->
                        viewModelScope.launch(Dispatchers.Main) {
                            onProgress(msg)
                        }
                    }
                )
                if (proposal.hasAnyUpdates) {
                    _uiState.update {
                        it.copy(
                            suggestedProposal = ProposedSettingBundle(
                                updatedCharacters = proposal.updatedCharacters,
                                newCharacters = proposal.newCharacters,
                                scenarioUpdate = proposal.scenarioUpdate,
                                summary = proposal.summaryReport,
                                sourceText = text
                            )
                        )
                    }
                } else {
                    withContext(Dispatchers.Main) { onNoProposal() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errMsg = e.message ?: "识别失败"
                _uiState.update {
                    it.copy(
                        suggestedProposal = ProposedSettingBundle(
                            summary = "故事设定提取失败",
                            sourceText = text,
                            errorMessage = errMsg
                        )
                    )
                }
                withContext(Dispatchers.Main) { onError(errMsg) }
            }
        }
    }

    fun reExtractProposedSetting(
        onProgress: (String) -> Unit = {},
        onNoProposal: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val sourceText = _uiState.value.suggestedProposal?.sourceText?.takeIf { it.isNotBlank() } ?: return
        _proposedSettingApplyError.value = null
        _uiState.update { it.copy(suggestedProposal = null) }
        analyzeAndProposeSettingFromInput(
            text = sourceText,
            onProgress = onProgress,
            onNoProposal = onNoProposal,
            onError = onError
        )
    }

    fun dismissProposedSetting() {
        _proposedSettingApplyError.value = null
        _uiState.update { it.copy(suggestedProposal = null) }
    }

    fun applyProposedSetting(
        characters: List<CharacterProfile>,
        scenario: RoleplayScenario?,
        onSaved: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _proposedSettingApplyError.value = null
            try {
                storySettingsSaveMutex.withLock {
                    val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                    val currentSession = roleplayRepo.getSessionByConversationId(conversationId)
                        ?: error("当前故事已不存在，无法应用设定")

                    // 同时维护人物快照和参与集合，新增人物立即进入本故事上下文。
                    var updatedSession = currentSession
                    for (character in characters) {
                        val allCharacters = updatedSession.getCustomizedCharacters(
                            roleplayRepo.getEffectiveCharactersForSession(updatedSession)
                        )
                        val existing = allCharacters.firstOrNull {
                            (character.id != 0L && it.id == character.id) || it.name.trim() == character.name.trim()
                        }
                        updatedSession = StorySessionBindings.upsertCharacter(updatedSession, allCharacters,
                            if (existing != null) character.copy(id = existing.id) else character.copy(id = 0L))
                    }

                    // 2. 如果有更新世界观，存入局部世界观
                    if (scenario != null) {
                        val jsonStr = com.google.gson.Gson().toJson(scenario)
                        updatedSession = updatedSession.copy(
                            customScenarioData = jsonStr,
                            updatedAt = System.currentTimeMillis()
                        )
                    }

                    roleplayRepo.updateSession(updatedSession)
                    val effectiveChars = roleplayRepo.getEffectiveCharactersForSession(updatedSession)
                    val effectiveScenario = roleplayRepo.getEffectiveScenarioForSession(updatedSession)
                    _uiState.update {
                        it.copy(
                            roleplaySession = updatedSession,
                            roleplayCharacter = effectiveChars.firstOrNull(),
                            roleplayCharacters = effectiveChars,
                            roleplayScenario = effectiveScenario,
                            suggestedProposal = null
                        )
                    }
                }
                postSettingApplyNotice(
                    message = "已保存到当前故事专属设定",
                    tone = SettingApplyNoticeTone.Success,
                    showInspectAction = true
                )
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ChatViewModel", "应用故事设定失败", e)
                val errMsg = "保存失败，提取设定已保留，请重试"
                _proposedSettingApplyError.value = errMsg
                postSettingApplyNotice(
                    message = errMsg,
                    tone = SettingApplyNoticeTone.Error,
                    showInspectAction = false
                )
                onError(errMsg)
            }
        }
    }

    fun addNewLocalCharacter(newChar: CharacterProfile) {
        viewModelScope.launch {
            storySettingsSaveMutex.withLock {
                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val currentSession = roleplayRepo.getSessionByConversationId(conversationId) ?: return@withLock
                val currentCharacters = currentSession.getCustomizedCharacters(roleplayRepo.getEffectiveCharactersForSession(currentSession))
                val updatedSession = StorySessionBindings.upsertCharacter(currentSession, currentCharacters, newChar)
                roleplayRepo.updateSession(updatedSession)
                val effectiveChars = roleplayRepo.getEffectiveCharactersForSession(updatedSession)
                _uiState.update { it.copy(roleplaySession = updatedSession,
                    roleplayCharacter = effectiveChars.firstOrNull(), roleplayCharacters = effectiveChars) }
            }
        }
    }

    fun updateLocalCharacter(updatedChar: CharacterProfile) {
        addNewLocalCharacter(updatedChar)
    }

    fun deleteLocalCharacter(character: CharacterProfile) {
        viewModelScope.launch {
            val roleplayRepo = AiAssistantApp.instance.roleplayRepository
            val currentSession = _uiState.value.roleplaySession ?: roleplayRepo.getSessionByConversationId(conversationId) ?: return@launch

            val charIds = currentSession.getEffectiveCharacterIds().filterNot { it == character.id }
            val charIdsJson = com.google.gson.Gson().toJson(charIds)

            val baseChars = _uiState.value.roleplayCharacters
            val currentCustomized = currentSession.getCustomizedCharacters(baseChars).filterNot {
                (it.id != 0L && it.id == character.id) || (character.id == 0L && it.name == character.name)
            }
            val customJson = if (currentCustomized.isNotEmpty()) {
                com.google.gson.Gson().toJson(currentCustomized)
            } else null

            val updatedSession = currentSession.copy(
                characterIds = charIdsJson,
                characterId = charIds.firstOrNull { it > 0 },
                customCharacterData = customJson,
                updatedAt = System.currentTimeMillis()
            )
            roleplayRepo.updateSession(updatedSession)
            val effectiveChars = roleplayRepo.getEffectiveCharactersForSession(updatedSession)
            _uiState.update {
                it.copy(
                    roleplaySession = updatedSession,
                    roleplayCharacter = effectiveChars.firstOrNull(),
                    roleplayCharacters = effectiveChars
                )
            }
        }
    }

    fun saveLocalScenario(scenario: RoleplayScenario) {
        viewModelScope.launch {
            val roleplayRepo = AiAssistantApp.instance.roleplayRepository
            val currentSession = _uiState.value.roleplaySession ?: roleplayRepo.getSessionByConversationId(conversationId) ?: return@launch

            val localScenario = if (scenario.id == 0L) scenario.copy(id = -1L) else scenario
            val jsonStr = com.google.gson.Gson().toJson(localScenario)
            val updatedSession = currentSession.copy(
                scenarioId = localScenario.id.takeIf { it > 0 },
                customScenarioData = jsonStr,
                updatedAt = System.currentTimeMillis()
            )
            roleplayRepo.updateSession(updatedSession)
            val effectiveScenario = roleplayRepo.getEffectiveScenarioForSession(updatedSession)
            _uiState.update {
                it.copy(
                    roleplaySession = updatedSession,
                    roleplayScenario = effectiveScenario
                )
            }
        }
    }

    fun deleteLocalScenario() {
        viewModelScope.launch {
            val roleplayRepo = AiAssistantApp.instance.roleplayRepository
            val currentSession = _uiState.value.roleplaySession ?: roleplayRepo.getSessionByConversationId(conversationId) ?: return@launch

            val updatedSession = currentSession.copy(
                scenarioId = null,
                customScenarioData = null,
                updatedAt = System.currentTimeMillis()
            )
            roleplayRepo.updateSession(updatedSession)
            _uiState.update {
                it.copy(
                    roleplaySession = updatedSession,
                    roleplayScenario = null
                )
            }
        }
    }

    fun syncCharacterToDatabase(character: CharacterProfile, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val savedChar = roleplayRepo.syncCharacterToDatabase(character)
                withContext(Dispatchers.Main) {
                    onDone(true, "已将【${savedChar.name}】同步保存至角色库")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onDone(false, "同步失败: ${e.message}")
                }
            }
        }
    }

    fun syncScenarioToDatabase(scenario: RoleplayScenario, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val savedSc = roleplayRepo.syncScenarioToDatabase(scenario)
                withContext(Dispatchers.Main) {
                    onDone(true, "已将【${savedSc.name}】同步保存至世界观库")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onDone(false, "同步失败: ${e.message}")
                }
            }
        }
    }

    fun syncCharacterFromDatabase(characterId: Long, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val currentSession = _uiState.value.roleplaySession ?: roleplayRepo.getSessionByConversationId(conversationId) ?: return@launch
                val updatedSession = roleplayRepo.syncCharacterFromDatabase(currentSession, characterId)
                val effectiveChars = roleplayRepo.getEffectiveCharactersForSession(updatedSession)
                _uiState.update {
                    it.copy(
                        roleplaySession = updatedSession,
                        roleplayCharacter = effectiveChars.firstOrNull(),
                        roleplayCharacters = effectiveChars
                    )
                }
                withContext(Dispatchers.Main) {
                    onDone(true, "已从数据库重新加载角色最新设定")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onDone(false, "同步失败: ${e.message}")
                }
            }
        }
    }

    fun syncScenarioFromDatabase(scenarioId: Long, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val roleplayRepo = AiAssistantApp.instance.roleplayRepository
                val currentSession = _uiState.value.roleplaySession ?: roleplayRepo.getSessionByConversationId(conversationId) ?: return@launch
                val effectiveSc = roleplayRepo.syncScenarioFromDatabase(currentSession, scenarioId)
                _uiState.update {
                    it.copy(
                        roleplaySession = currentSession.copy(scenarioId = scenarioId, customScenarioData = null),
                        roleplayScenario = effectiveSc
                    )
                }
                withContext(Dispatchers.Main) {
                    onDone(true, "已从数据库重新加载世界观最新设定")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onDone(false, "同步失败: ${e.message}")
                }
            }
        }
    }

    fun summarizeAndExtractMemories(onSuccess: (String) -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val roleplaySession = _uiState.value.roleplaySession ?: AiAssistantApp.instance.roleplayRepository.getSessionByConversationId(conversationId)
                if (roleplaySession == null) {
                    withContext(Dispatchers.Main) { onError("当前不是故事会话") }
                    return@launch
                }
                val allMessages = repository.getMessagesList(conversationId)
                if (allMessages.isEmpty()) {
                    withContext(Dispatchers.Main) { onError("暂无剧情记录可提炼") }
                    return@launch
                }
                val transcript = allMessages.takeLast(30).joinToString("\n") { m ->
                    val role = if (m.role == "user") "【导演/用户】" else "【模型剧情】"
                    "$role: ${m.content}"
                }
                val prompt = """
                    请分析以下故事剧本对白与情节发展：
                    $transcript

                    请完成两项任务：
                    1. 生成一段简明扼要、连贯的中文【当前剧情摘要】（不超过 200 字）；
                    2. 提取 2~4 条不可违背的【关键事实或既定设定】（每条一句话）。

                    请严格输出合法 JSON，格式如下：
                    {
                      "plotSummary": "剧情摘要文本...",
                      "extractedFacts": [
                        "事实1...",
                        "事实2..."
                      ]
                    }
                """.trimIndent()

                val rawDefaultConfig = apiConfig?.takeIf { it.isEnabled }
                    ?: repository.getDefaultApiConfig()?.takeIf { it.isEnabled }
                val config = rawDefaultConfig?.let { cfg ->
                    repository.getDecryptedConfig(cfg.id)?.takeIf { it.isEnabled } ?: cfg
                }
                if (config == null) {
                    withContext(Dispatchers.Main) { onError("未找到可用的 API 配置") }
                    return@launch
                }
                val rawResponseText = withContext(Dispatchers.IO) {
                    repository.executeQuickCompletion(config, prompt, maxTokens = 1024).orEmpty()
                }
                val responseText = com.aiassistant.utils.TimelineMemoryHelper
                    .stripThinkingTags(rawResponseText)
                val jsonStart = responseText.indexOf('{')
                val jsonEnd = responseText.lastIndexOf('}')
                val jsonStr = if (jsonStart >= 0 && jsonEnd > jsonStart) responseText.substring(jsonStart, jsonEnd + 1) else null

                if (jsonStr != null) {
                    val parsed = runCatching { com.google.gson.JsonParser.parseString(jsonStr).asJsonObject }.getOrNull()
                    val newSummary = parsed?.get("plotSummary")
                        ?.takeIf { it.isJsonPrimitive }
                        ?.asString
                        ?.trim()
                        .orEmpty()
                    val factsArray = parsed?.get("extractedFacts")
                        ?.takeIf { it.isJsonArray }
                        ?.asJsonArray

                    if (newSummary.isNotBlank()) {
                        AiAssistantApp.instance.roleplayRepository.savePlotSummary(roleplaySession.id, newSummary)
                    }
                    var addedFacts = 0
                    factsArray?.forEach { el ->
                        val factStr = el?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                        if (factStr.isNotBlank()) {
                            AiAssistantApp.instance.roleplayRepository.addPinnedFact(roleplaySession.id, factStr)
                            addedFacts++
                        }
                    }
                    val updatedSession = AiAssistantApp.instance.roleplayRepository.getSessionById(roleplaySession.id)
                    _uiState.update { it.copy(roleplaySession = updatedSession) }
                    withContext(Dispatchers.Main) {
                        onSuccess("已成功提炼剧情摘要与 $addedFacts 条关键事实！")
                    }
                } else {
                    AiAssistantApp.instance.roleplayRepository.savePlotSummary(roleplaySession.id, responseText.take(200))
                    val updatedSession = AiAssistantApp.instance.roleplayRepository.getSessionById(roleplaySession.id)
                    _uiState.update { it.copy(roleplaySession = updatedSession) }
                    withContext(Dispatchers.Main) {
                        onSuccess("已保存剧情摘要")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "提炼失败")
                }
            }
        }
    }

    private val hasBackfilledHistoricalModelNames = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun updateMessageModelMap(messageList: List<Message>) {
        val assistantMsgs = messageList.filter { it.role == "assistant" }
        if (assistantMsgs.isEmpty()) return

        val currentMap = _messageModelMap.value
        // Fast-path 快速检查：如果所有 assistant 消息都已经在 currentMap 中，或者都有 modelName，无需全量查库
        val needResolution = assistantMsgs.filter { msg ->
            msg.modelName.isNullOrBlank() && !currentMap.containsKey(msg.id) && !currentMap.containsKey(msg.createdAt)
        }

        if (needResolution.isEmpty()) {
            // 没有需要反查的旧消息，尝试一次性静默后台回填（受 AtomicBoolean 保护，全局仅执行一次，绝不在 Flow 监听中无限循环）
            triggerHistoricalModelNameBackfillOnce(assistantMsgs)
            return
        }

        viewModelScope.launch {
            val stats = repository.getUsageStatsListByTimeRange(0, System.currentTimeMillis())
            val defaultModel = conversation?.modelName.orEmpty()
            val newMap = _messageModelMap.value.toMutableMap()
            var changed = false

            assistantMsgs.forEach { msg ->
                val model = msg.modelName?.ifBlank { null }
                    ?: newMap[msg.id]
                    ?: newMap[msg.createdAt]
                    ?: stats.filter {
                        Math.abs(it.timestamp - msg.createdAt) < 15000L ||
                        (it.responseTime > 0 && it.responseTime == msg.responseTime)
                    }.minByOrNull { Math.abs(it.timestamp - msg.createdAt) }?.modelName?.ifBlank { null }
                    ?: runtimeMessageModelMap[msg.createdAt]
                    ?: defaultModel.ifBlank { null }

                if (!model.isNullOrBlank()) {
                    if (newMap[msg.id] != model || newMap[msg.createdAt] != model) {
                        newMap[msg.id] = model
                        newMap[msg.createdAt] = model
                        changed = true
                    }
                }
            }
            if (changed) {
                _messageModelMap.value = newMap
            }

            // 内存映射建立完毕后，尝试触发一次性静默后台持久化回填
            triggerHistoricalModelNameBackfillOnce(assistantMsgs)
        }
    }

    private fun triggerHistoricalModelNameBackfillOnce(assistantMsgs: List<Message>) {
        // 使用原子布尔确保每个 ChatViewModel 生命周期内至多执行一次回填，彻底杜绝 Flow 级联死循环
        if (!hasBackfilledHistoricalModelNames.compareAndSet(false, true)) return

        val msgsToBackfill = assistantMsgs.filter { it.modelName.isNullOrBlank() && it.id > 0 }
        if (msgsToBackfill.isEmpty()) return

        // 在独立后台协程中轻量静默写入，不阻塞主线程与 Flow 收集器
        viewModelScope.launch(Dispatchers.IO) {
            val currentMap = _messageModelMap.value
            val defaultModel = conversation?.modelName.orEmpty()
            msgsToBackfill.forEach { msg ->
                val model = currentMap[msg.id]
                    ?: currentMap[msg.createdAt]
                    ?: runtimeMessageModelMap[msg.createdAt]
                    ?: defaultModel.ifBlank { null }
                if (!model.isNullOrBlank()) {
                    try {
                        repository.updateMessageModelName(msg.id, model)
                    } catch (e: Exception) {
                        // 忽略偶发的并发写入异常，不影响会话使用
                    }
                }
            }
        }
    }

    // ============ P1/P2 创作工作台、导演便签、双端原地 Diff 精修、OOC 质检与导出 ============

    fun updateDirectorNote(note: String) {
        val cleaned = note.trim()
        _tempSettings.update { it.copy(directorNote = cleaned) }
        conversation = conversation?.copy(directorNote = cleaned.ifBlank { null })
        viewModelScope.launch {
            repository.updateConversationDirectorNote(conversationId, cleaned.ifBlank { null })
            refreshContextUsage()
        }
    }

    fun updateDirectorNoteAndModeChips(note: String, activeModeChips: String?) {
        val cleanedNote = note.trim()
        val cleanedChips = activeModeChips?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.joinToString(",")
            ?.ifBlank { null }
        _tempSettings.update { it.copy(directorNote = cleanedNote, activeModeChips = cleanedChips) }
        conversation = conversation?.copy(
            directorNote = cleanedNote.ifBlank { null },
            activeModeChips = cleanedChips
        )
        modeChipsSaveJob?.cancel()
        modeChipsSaveJob = viewModelScope.launch {
            repository.updateConversationDirectorNote(conversationId, cleanedNote.ifBlank { null })
            repository.updateConversationModeChips(conversationId, cleanedChips)
            refreshContextUsage()
        }
    }

    fun toggleModeChip(chipId: String) {
        val current = _tempSettings.value.activeModeChips.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toMutableList()
        if (chipId in current) current.remove(chipId) else current.add(chipId)
        val joined = current.joinToString(",").ifBlank { null }
        _tempSettings.update { it.copy(activeModeChips = joined) }
        conversation = conversation?.copy(activeModeChips = joined)
        modeChipsSaveJob?.cancel()
        modeChipsSaveJob = viewModelScope.launch {
            repository.updateConversationModeChips(conversationId, joined)
            refreshContextUsage()
        }
    }

    fun updateChatVars(vars: Map<String, String>) {
        _chatVars.value = vars
        viewModelScope.launch {
            repository.updateConversationChatVars(conversationId, vars)
            conversation = repository.getConversationById(conversationId) ?: conversation
        }
    }

    fun saveStoryChapter(chapter: StoryChapter) {
        viewModelScope.launch {
            val savedId = repository.saveStoryChapter(chapter.copy(conversationId = conversationId))
            val rp = _uiState.value.roleplaySession
            if (rp != null && rp.activeChapterId == null && savedId > 0L) {
                setActiveStoryChapter(savedId)
            } else {
                refreshContextUsage()
            }
        }
    }

    fun deleteStoryChapter(chapter: StoryChapter) {
        viewModelScope.launch {
            repository.deleteStoryChapter(chapter)
            val rp = _uiState.value.roleplaySession
            if (rp != null && rp.activeChapterId == chapter.id) {
                setActiveStoryChapter(null)
            } else {
                refreshContextUsage()
            }
        }
    }

    fun setActiveStoryChapter(chapterId: Long?) {
        viewModelScope.launch {
            storySettingsSaveMutex.withLock {
                val rpRepo = AiAssistantApp.instance.roleplayRepository
                val rp = rpRepo.getSessionByConversationId(conversationId) ?: _uiState.value.roleplaySession ?: return@withLock
                val updated = rp.copy(activeChapterId = chapterId, updatedAt = System.currentTimeMillis())
                rpRepo.updateSession(updated)
                _uiState.update { it.copy(roleplaySession = updated) }
            }
            refreshContextUsage()
        }
    }

    fun toggleSceneBeatCompleted(chapter: StoryChapter, beatId: String) {
        val beats = chapter.parseBeats().map { beat ->
            if (beat.id == beatId) beat.copy(isCompleted = !beat.isCompleted) else beat
        }
        saveStoryChapter(chapter.copy(beatSheetJson = StoryChapter.encodeBeats(beats)))
    }

    fun continueWithActiveChapterBeats() {
        val chapters = storyChapters.value
        val activeId = _uiState.value.roleplaySession?.activeChapterId
        val active = chapters.firstOrNull { it.id == activeId }
            ?: chapters.firstOrNull { it.status == ChapterStatus.WRITING.code }
            ?: chapters.lastOrNull()
        val nextBeat = active?.parseBeats()?.firstOrNull { !it.isCompleted }
        val prompt = when {
            active != null && nextBeat != null ->
                "请紧承前文，按当前章节《${active.title}》的下一场景节拍「${nextBeat.title}」" +
                    (nextBeat.detail.takeIf { it.isNotBlank() }?.let { "（要点：$it）" } ?: "") +
                    "自然续写正文，保持人物性格与叙事连贯。"
            active != null ->
                "请紧承前文，继续推进当前章节《${active.title}》的情节发展，保持人物风格与前文连贯。"
            else ->
                "请紧承前文自然推进下一幕剧情，保持细节质感与人物一贯性。"
        }
        sendMessage(prompt)
    }

    fun saveForeshadowing(item: ForeshadowingItem) {
        viewModelScope.launch {
            repository.saveForeshadowing(item.copy(conversationId = conversationId))
            refreshContextUsage()
        }
    }

    fun deleteForeshadowing(item: ForeshadowingItem) {
        viewModelScope.launch {
            repository.deleteForeshadowing(item)
            refreshContextUsage()
        }
    }

    fun saveRegexRule(rule: RegexRuleEntity) {
        viewModelScope.launch {
            repository.saveRegexRule(rule)
        }
    }

    fun deleteRegexRule(rule: RegexRuleEntity) {
        viewModelScope.launch {
            repository.deleteRegexRule(rule)
        }
    }

    fun updateStoryStyleDna(profile: StyleDnaProfile?) {
        viewModelScope.launch {
            storySettingsSaveMutex.withLock {
                val rpRepo = AiAssistantApp.instance.roleplayRepository
                val rp = rpRepo.getSessionByConversationId(conversationId) ?: _uiState.value.roleplaySession ?: return@withLock
                val updated = rp.copy(styleDnaJson = profile?.toJson(), updatedAt = System.currentTimeMillis())
                rpRepo.updateSession(updated)
                _uiState.update { it.copy(roleplaySession = updated) }
            }
            refreshContextUsage()
        }
    }

    fun updateStoryProsePriorityMode(mode: ProsePriorityMode) {
        viewModelScope.launch {
            storySettingsSaveMutex.withLock {
                val rpRepo = AiAssistantApp.instance.roleplayRepository
                val rp = rpRepo.getSessionByConversationId(conversationId) ?: _uiState.value.roleplaySession ?: return@withLock
                val updated = rp.copy(prosePriorityMode = mode.code, updatedAt = System.currentTimeMillis())
                rpRepo.updateSession(updated)
                _uiState.update { it.copy(roleplaySession = updated) }
            }
            refreshContextUsage()
        }
    }

    fun extractStyleDnaFromSample(sampleText: String, onResult: (Result<StyleDnaProfile>) -> Unit) {
        viewModelScope.launch {
            val opt = _currentModelOption.value
            val result = repository.extractStyleDnaFromSample(
                conversationId = conversationId,
                sampleText = sampleText,
                apiConfigIdOverride = opt?.apiConfigId,
                modelNameOverride = opt?.modelName
            )
            result.onSuccess { profile -> updateStoryStyleDna(profile) }
            onResult(result)
        }
    }

    fun runOocConsistencyCheck() {
        if (_isRunningOocCheck.value) return
        viewModelScope.launch {
            _isRunningOocCheck.value = true
            try {
                val opt = _currentModelOption.value
                val res = repository.runStoryConsistencyCheck(
                    conversationId = conversationId,
                    apiConfigIdOverride = opt?.apiConfigId,
                    modelNameOverride = opt?.modelName
                )
                res.onSuccess { _oocCheckResult.value = it }
                    .onFailure { _error.value = "OOC 设定一致性检查失败：${it.message ?: "请稍后重试"}" }
            } finally {
                _isRunningOocCheck.value = false
            }
        }
    }

    fun clearOocCheckResult() {
        _oocCheckResult.value = null
    }

    fun generateInPlaceRefinement(
        fullMessageContent: String,
        targetSlice: String,
        targetStartOffset: Int? = null,
        isWholeMessage: Boolean,
        selectedPresets: List<InPlaceRefinePreset>,
        customInstruction: String,
        previousCandidate: String? = null,
        followUpTweak: String? = null,
        targetMessageId: Long? = null,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            storySettingsSaveJob?.join()
            settingsSaveJob?.join()
            systemPromptSaveJob?.join()
            val opt = _currentModelOption.value
            val settings = if (_useTempSettings.value) _tempSettings.value else null
            val currentRoleplaySession = _uiState.value.roleplaySession
            val liveSystemPrompt = normalizeSystemPrompt(_uiState.value.systemPrompt)
            val refineRequestOptions = ChatRequestOptions(
                enableSessionMemory = settings?.enableSessionMemory ?: conversation?.enableSessionMemory ?: true,
                enableTimeline = settings?.enableTimeline ?: conversation?.enableTimeline ?: true,
                enableWorldBook = settings?.enableWorldBook ?: currentRoleplaySession?.enableWorldBook ?: conversation?.enableWorldBook ?: false,
                enablePersonalization = settings?.enablePersonalization ?: conversation?.enablePersonalization ?: false,
                activeWorldBookIds = if (settings != null) settings.activeWorldBookIds
                    else if (currentRoleplaySession != null) currentRoleplaySession.activeWorldBookIds
                    else conversation?.activeWorldBookIds,
                overrideSystemPrompt = !liveSystemPrompt.isNullOrBlank(),
                systemPromptOverride = liveSystemPrompt,
                directorNote = settings?.directorNote?.trim()?.ifBlank { null } ?: conversation?.directorNote,
                activeModeChips = settings?.activeModeChips?.trim()?.ifBlank { null } ?: conversation?.activeModeChips
            )
            val res = repository.generateInPlaceRefinement(
                conversationId = conversationId,
                fullMessageContent = fullMessageContent,
                targetSlice = targetSlice,
                isWholeMessage = isWholeMessage,
                selectedPresets = selectedPresets,
                customInstruction = customInstruction,
                previousCandidate = previousCandidate,
                followUpTweak = followUpTweak,
                apiConfigIdOverride = opt?.apiConfigId,
                modelNameOverride = opt?.modelName,
                targetStartOffset = targetStartOffset,
                targetMessageId = targetMessageId,
                systemPromptOverride = liveSystemPrompt,
                requestOptionsOverride = refineRequestOptions
            )
            onResult(res)
        }
    }

    fun applyInPlaceRefinement(
        messageId: Long,
        newFullContent: String,
        onDone: (Result<Message>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.applyInPlaceRefinement(messageId, newFullContent)
            res.onSuccess { refreshContextUsage() }
            onDone(res)
        }
    }

    fun analyzeBookChaptersResumable(
        rawText: String,
        startChapterOffset: Int = 0,
        onFinished: (Result<Int>) -> Unit = {}
    ) {
        if (_isAnalyzingBook.value) return
        bookAnalysisJob = viewModelScope.launch {
            val thisJob = coroutineContext[Job]
            _isAnalyzingBook.value = true
            _bookAnalysisProgress.value = "正在按章节切分文本…"
            try {
                val opt = _currentModelOption.value
                val res = repository.analyzeBookChaptersResumable(
                    conversationId = conversationId,
                    rawBookText = rawText,
                    startChapterOffset = startChapterOffset,
                    apiConfigIdOverride = opt?.apiConfigId,
                    modelNameOverride = opt?.modelName
                ) { done, total, title ->
                    _bookAnalysisProgress.value = "已分析 $done / $total 章：$title"
                }
                res.onSuccess { list ->
                    _bookAnalysisProgress.value = "完成：共导入 ${list.size} 章并落库"
                    refreshContextUsage()
                }.onFailure { err ->
                    _bookAnalysisProgress.value = "已暂停：${err.message ?: "请检查网络后从断点继续"}"
                }
                onFinished(res.map { it.size })
            } finally {
                if (bookAnalysisJob === thisJob) {
                    _isAnalyzingBook.value = false
                    bookAnalysisJob = null
                }
            }
        }
    }

    fun cancelBookAnalysis() {
        bookAnalysisJob?.cancel()
        bookAnalysisJob = null
        _isAnalyzingBook.value = false
        _bookAnalysisProgress.value = "已手动暂停（已完成章节均已保存）"
    }

    private fun activeExportMessages(): List<Message> {
        val raw = _messages.value
        val byGroup = raw.filter { !it.variantGroupId.isNullOrBlank() }.groupBy { it.variantGroupId!! }
        val seenGroups = mutableSetOf<String>()
        val result = mutableListOf<Message>()
        raw.forEach { msg ->
            val gid = msg.variantGroupId?.takeIf { it.isNotBlank() }
            if (gid == null) {
                result += msg
            } else if (seenGroups.add(gid)) {
                byGroup[gid]?.maxWithOrNull(compareBy<Message> { it.variantIndex }.thenBy { it.createdAt })?.let {
                    result += it
                }
            }
        }
        return result.filter { !it.isExcluded }
    }

    fun buildStoryExportMarkdown(): String {
        val state = _uiState.value
        return com.aiassistant.utils.StoryExportHelper.exportMarkdown(
            bookTitle = state.conversationTitle,
            chapters = storyChapters.value,
            messages = activeExportMessages()
        )
    }

    fun buildStoryExportEpubBytes(): ByteArray {
        val state = _uiState.value
        return com.aiassistant.utils.StoryExportHelper.exportEpubBytes(
            bookTitle = state.conversationTitle,
            chapters = storyChapters.value,
            messages = activeExportMessages()
        )
    }

    fun refreshDiagnosticsNow() {
        _promptCacheSnapshot.value = repository.getLastPromptCacheSnapshot(conversationId)
        _lastWorldBookResult.value = repository.getLastWorldBookActivationResult(conversationId)
    }

    init {
        // Keep after every field: Main.immediate collectors may execute during construction.
        loadConversation()
        loadPromptTemplates()
        observeUsageStatsForModels()
        attachToActiveGenerationSession()
        viewModelScope.launch(Dispatchers.IO) {
            _liveReconcileDraft.value = TimelineDraftManager.getDraft(AiAssistantApp.instance, conversationId)
            _timelineCheckpoint.value = TimelineDraftManager.getCheckpoint(AiAssistantApp.instance, conversationId)
        }
    }

    companion object {
        private val conversationDrafts = java.util.concurrent.ConcurrentHashMap<Long, String>()
        fun getDraft(conversationId: Long): String = conversationDrafts[conversationId].orEmpty()
        fun saveDraft(conversationId: Long, text: String) {
            if (text.isBlank()) conversationDrafts.remove(conversationId)
            else conversationDrafts[conversationId] = text
        }

        fun factory(conversationId: Long): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ChatViewModel(conversationId) as T
                }
            }
        }
    }
}

data class ProposedSettingBundle(
    val updatedCharacters: List<com.aiassistant.utils.ProposedCharacterUpdate> = emptyList(),
    val newCharacters: List<com.aiassistant.utils.ProposedCharacterUpdate> = emptyList(),
    val scenarioUpdate: com.aiassistant.utils.ProposedScenarioUpdate? = null,
    val summary: String = "",
    val sourceText: String? = null,
    val errorMessage: String? = null
) {
    val allCharacters: List<CharacterProfile>
        get() = updatedCharacters.map { it.character } + newCharacters.map { it.character }

    val scenario: RoleplayScenario?
        get() = scenarioUpdate?.scenario
}

data class ChatUiState(
    val conversationTitle: String = "新对话",
    val modelName: String = "",
    val systemPrompt: String? = null,
    val enableThinking: Boolean = true,
    val isLoading: Boolean = false,
    val modelAvatarUri: String? = null,
    val isRoleplay: Boolean = false,
    val roleplaySession: RoleplaySession? = null,
    val roleplayCharacter: CharacterProfile? = null,
    val roleplayCharacters: List<CharacterProfile> = emptyList(),
    val roleplayScenario: RoleplayScenario? = null,
    val narrativeMode: NarrativeMode = NarrativeMode.CHARACTER,
    val suggestedProposal: ProposedSettingBundle? = null,
    val currentStoryTime: String? = null
)

data class ContextUsageUiState(
    val usage: ConversationContextUsage? = null,
    val isCompressing: Boolean = false,
    val isGeneratingSummary: Boolean = false,
    /** Allows retrying the same compression policy after a failed model call. */
    val canRetryCompression: Boolean = false,
    val statusMessage: String? = null,
    val pendingAutoTier: com.aiassistant.domain.model.CompressionTier? = null
)

// 临时聊天设置（仅当前对话有效）
@androidx.annotation.Keep
data class TempChatSettings(
    val temperature: Float = 0.95f,
    val maxTokens: Int = 4096,
    val topP: Float = 1.0f,
    val enableThinking: Boolean = true,
    val thinkingEffort: String = "high",
    val enableWebSearch: Boolean = false,
    val enableSessionMemory: Boolean = true,
    val enableTimeline: Boolean = true,
    val enableInputInjection: Boolean = false,
    val inputInjectionTrigger: String = "",
    val enableExternalMemory: Boolean = false,
    val enableWorldBook: Boolean = false,
    val enablePersonalization: Boolean = false,
    val enableReplyDirections: Boolean = false,
    val replyDirectionCount: Int = 2,
    val activeWorldBookIds: String? = null,
    val contextWindowTokens: Int? = null,
    val directorNote: String = "",
    val activeModeChips: String? = null,
    val topK: Int? = null,
    val frequencyPenalty: Float? = null,
    val presencePenalty: Float? = null,
    val stopSequences: String? = null,
    val seed: Int? = null,
    val minP: Float? = null,
    val repetitionPenalty: Float? = null,
    val extraBodyJson: String? = null
)

/**
 * 生成锚点（v2.6.5）：流式回复气泡的稳定挂载参照。
 * [userMessageId] 为触发本轮生成的用户消息 id；[userGroupId] 为该消息所属的 user 分组
 * （编辑重发场景，如 turn_x_user），供气泡在分组选中项变化时仍能命中挂载位置。
 */
data class GeneratingAnchor(
    val userMessageId: Long,
    val userGroupId: String? = null
)
