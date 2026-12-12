package com.aiassistant.ui.screens.chat.story

import androidx.annotation.Keep
import com.aiassistant.domain.model.*
import com.aiassistant.ui.screens.chat.TempChatSettings
import com.aiassistant.ui.screens.chat.mergeChatSettingsDraft
import com.aiassistant.utils.TimelineReconcileCheckpoint

/** 同一会话的工作区；不另建一份故事记忆或时间线。 */
data class StoryKnowledgeState(
    val memories: List<MemoryItem> = emptyList(),
    val timeline: List<TimelineNode> = emptyList(),
    val currentTime: String? = null,
    val isExtracting: Boolean = false,
    val extractionProgress: String? = null,
    val hasDraft: Boolean = false,
    val checkpoint: TimelineReconcileCheckpoint? = null,
    val newMessageCount: Int = 0
)

/** P1/P2 创作工作台扩展状态（章节、伏笔、文风 DNA、OOC 质检、世界书透视、宏变量与正则）。 */
data class StoryStudioState(
    val chapters: List<StoryChapter> = emptyList(),
    val activeChapterId: Long? = null,
    val foreshadowings: List<ForeshadowingItem> = emptyList(),
    val regexRules: List<RegexRuleEntity> = emptyList(),
    val chatVars: Map<String, String> = emptyMap(),
    val lastWorldBookResult: WorldBookActivation.Result? = null,
    val oocCheckResult: OocCheckResult? = null,
    val isRunningOocCheck: Boolean = false,
    val styleDnaProfile: StyleDnaProfile? = null,
    val prosePriorityMode: ProsePriorityMode = ProsePriorityMode.BALANCED,
    val isAnalyzingBook: Boolean = false,
    val bookAnalysisProgress: String? = null,
    val totalStoryWordCount: Int = 0
)

data class StoryStudioActions(
    val onSaveChapter: (StoryChapter) -> Unit = {},
    val onDeleteChapter: (StoryChapter) -> Unit = {},
    val onSetActiveChapter: (Long?) -> Unit = {},
    val onToggleBeat: (StoryChapter, String) -> Unit = { _, _ -> },
    val onContinueByBeat: () -> Unit = {},
    val onSaveForeshadowing: (ForeshadowingItem) -> Unit = {},
    val onDeleteForeshadowing: (ForeshadowingItem) -> Unit = {},
    val onSaveRegexRule: (RegexRuleEntity) -> Unit = {},
    val onDeleteRegexRule: (RegexRuleEntity) -> Unit = {},
    val onUpdateChatVars: (Map<String, String>) -> Unit = {},
    val onUpdateDirectorNote: (String) -> Unit = {},
    val onToggleModeChip: (String) -> Unit = {},
    val onUpdateStyleDna: (StyleDnaProfile?) -> Unit = {},
    val onExtractStyleDna: (String, (Result<StyleDnaProfile>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(IllegalStateException("未接入"))) },
    val onUpdateProsePriorityMode: (ProsePriorityMode) -> Unit = {},
    val onRunOocCheck: () -> Unit = {},
    val onClearOocCheck: () -> Unit = {},
    val onOpenInPlaceRefineLatest: ((InPlaceRefinePreset?) -> Unit)? = null,
    val onAnalyzeBookChapters: (String, Int, (Result<Int>) -> Unit) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("未接入"))) },
    val onCancelBookAnalysis: () -> Unit = {},
    val onBuildMarkdownExport: () -> String = { "" },
    val onBuildEpubExport: () -> ByteArray = { ByteArray(0) },
    val onOpenWorldBookInspector: () -> Unit = {}
)

data class StoryKnowledgeActions(
    val addMemory: (String) -> Unit,
    val updateMemory: (MemoryItem) -> Unit,
    val toggleMemory: (Long, Boolean) -> Unit,
    val deleteMemory: (Long) -> Unit,
    val clearMemories: () -> Unit,
    val updateTime: (String?) -> Unit,
    val addEvent: (String, String, String) -> Unit,
    val updateEvent: (TimelineNode) -> Unit,
    val deleteEvent: (Long) -> Unit,
    val clearTimeline: () -> Unit,
    val extractAll: () -> Unit,
    val continueExtraction: () -> Unit,
    val extractNew: () -> Unit,
    val reviewDraft: () -> Unit,
    val clearDraft: () -> Unit,
    val cancelExtraction: () -> Unit
)

@Keep
internal data class StoryWorkspaceDraft(
    val characterIds: Set<Long>,
    val scenarioId: Long?,
    val mode: NarrativeMode,
    val summary: String,
    val instructions: String,
    val settings: TempChatSettings
) {
    companion object {
        fun from(session: RoleplaySession, prompt: String?, settings: TempChatSettings) =
            StoryWorkspaceDraft((session.getEffectiveCharacterIds() + session.getParticipatingCharacters(emptyList()).map { it.id }).toSet(), session.getCustomizedScenario(null)?.id ?: session.scenarioId,
                NarrativeMode.fromValue(session.narrativeMode), session.currentPlotSummary,
                prompt.orEmpty(), settings)
    }
}

/** 本地编辑过的字段优先；后台提取、增删人物和切换模型只刷新未编辑字段。 */
internal fun mergeStoryWorkspaceDraft(
    local: StoryWorkspaceDraft,
    previous: StoryWorkspaceDraft,
    incoming: StoryWorkspaceDraft
): StoryWorkspaceDraft = StoryWorkspaceDraft(
    characterIds = (local.characterIds + (incoming.characterIds - previous.characterIds)) -
        (previous.characterIds - incoming.characterIds),
    scenarioId = if (local.scenarioId == previous.scenarioId) incoming.scenarioId else local.scenarioId,
    mode = if (local.mode == previous.mode) incoming.mode else local.mode,
    summary = if (local.summary == previous.summary) incoming.summary else local.summary,
    instructions = if (local.instructions == previous.instructions) incoming.instructions else local.instructions,
    settings = mergeChatSettingsDraft(local.settings, previous.settings, incoming.settings)
)
