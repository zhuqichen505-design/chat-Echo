@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.aiassistant.ui.screens.chat.story

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aiassistant.domain.model.*
import com.aiassistant.ui.components.*
import com.aiassistant.ui.screens.chat.*
import com.aiassistant.ui.screens.roleplay.CharacterEditorScreen
import com.aiassistant.ui.screens.roleplay.ScenarioEditorScreen
import com.aiassistant.ui.screens.roleplay.WorldBookImportButton
import com.aiassistant.ui.theme.EchoTokens
import dev.chrisbanes.haze.HazeState

/**
 * 故事创作全屏工作台（全面重排设计）：
 * - 严格遵循 UI_THEME_DESIGN_SPEC：EchoGlassCard + EchoSectionHeader + EchoTokens + 760dp 居中版心 + 15 套主题自适应；
 * - 6 个清晰分区：写作 / 章节 / 人物 / 设定 / 时间线 / 工具；
 * - 统一承载导演便签、Style DNA、套话检测、OOC 副通道审校、章节节拍与伏笔账本、分章拆书、MD/EPUB 导出、宏变量与双态正则。
 */
@Composable
fun StoryUnifiedSettingsDialog(
    hazeState: HazeState,
    session: RoleplaySession,
    characters: List<CharacterProfile>,
    allCharacters: List<CharacterProfile>,
    scenario: RoleplayScenario?,
    allScenarios: List<RoleplayScenario>,
    narrativeMode: NarrativeMode,
    currentOption: ChatModelOption?,
    fallbackModel: String,
    availableOptions: List<ChatModelOption>,
    tempSettings: TempChatSettings,
    currentPrompt: String?,
    templates: List<PromptTemplate>,
    onDismiss: () -> Unit,
    onSaveAll: (List<Long>, Long?, NarrativeMode, String, TempChatSettings, String?, (Boolean) -> Unit) -> Unit,
    onPlotAction: (PlotAction, String?) -> Unit,
    onSummarizeMemories: () -> Unit,
    onNavigateToMemory: () -> Unit,
    onOpenSmartAppend: () -> Unit,
    onConvertToNormal: () -> Unit = {},
    onSaveLocalCharacter: (CharacterProfile) -> Unit = {},
    onDeleteLocalCharacter: (CharacterProfile) -> Unit = {},
    onSaveLocalScenario: (RoleplayScenario) -> Unit = {},
    onDeleteLocalScenario: () -> Unit = {},
    onModelSelected: (ChatModelOption) -> Unit,
    onSavePromptTemplate: (String, String) -> Unit,
    onModelAvatarChanged: () -> Unit,
    knowledge: StoryKnowledgeState,
    knowledgeActions: StoryKnowledgeActions,
    onOpenSharedSettings: () -> Unit,
    onOpenContext: () -> Unit,
    title: String,
    initialSection: String = "writing",
    studioState: StoryStudioState = StoryStudioState(),
    studioActions: StoryStudioActions = StoryStudioActions()
) {
    val incoming = remember(session, currentPrompt, tempSettings) {
        StoryWorkspaceDraft.from(session, currentPrompt, tempSettings)
    }
    var baseline by remember(session.id) { mutableStateOf(incoming) }
    var draft by rememberSaveable(session.id, stateSaver = androidx.compose.runtime.saveable.Saver<StoryWorkspaceDraft, String>(
        save = { com.google.gson.Gson().toJson(it) },
        restore = { raw ->
            runCatching {
                @Suppress("UNNECESSARY_SAFE_CALL")
                com.google.gson.Gson().fromJson(raw, StoryWorkspaceDraft::class.java)?.let { restored ->
                    if (restored.characterIds == null || restored.mode == null || restored.summary == null ||
                        restored.instructions == null || restored.settings == null
                    ) null else restored
                }
            }.getOrNull()
        }
    )) { mutableStateOf(incoming) }
    LaunchedEffect(incoming) {
        draft = mergeStoryWorkspaceDraft(draft, baseline, incoming)
        baseline = incoming
    }
    var section by rememberSaveable(session.id, initialSection) { mutableStateOf(initialSection) }
    var discardChanges by remember { mutableStateOf(false) }
    var confirmConvert by remember { mutableStateOf(false) }
    var editingCharacter by remember { mutableStateOf<CharacterProfile?>(null) }
    var editingScenario by remember { mutableStateOf<RoleplayScenario?>(null) }
    var showLoreLibrary by remember { mutableStateOf(false) }
    var customPlotAction by remember { mutableStateOf<PlotAction?>(null) }
    var customPlotInstruction by remember { mutableStateOf("") }
    var templateMenu by remember { mutableStateOf(false) }
    var templateName by remember { mutableStateOf<String?>(null) }
    var timelineExpanded by rememberSaveable(session.id) { mutableStateOf(true) }
    var memoryExpanded by rememberSaveable(session.id) { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    val changed = draft != baseline
    val close = { if (!saving) { if (changed) discardChanges = true else onDismiss() } }

    fun save(afterSave: () -> Unit = {}) {
        if (saving) return
        saving = true
        saveError = false
        onSaveAll(
            draft.characterIds.toList(),
            draft.scenarioId,
            draft.mode,
            draft.summary,
            draft.settings,
            draft.instructions.trim().ifBlank { null }
        ) { success ->
            saving = false
            if (success) {
                baseline = draft
                afterSave()
            } else {
                saveError = true
            }
        }
    }

    fun saveIfChanged(afterSave: () -> Unit = {}) {
        if (!changed) {
            if (!saving) afterSave()
            return
        }
        save(afterSave)
    }

    val tabs = remember(studioState.chapters.size, knowledge.memories.size, knowledge.timeline.size) {
        listOf(
            Triple("writing", "写作", Icons.Default.EditNote),
            Triple("chapters", if (studioState.chapters.isNotEmpty()) "章节(${studioState.chapters.size})" else "章节", Icons.AutoMirrored.Filled.MenuBook),
            Triple("cast", "人物", Icons.Default.People),
            Triple("facts", if (knowledge.memories.isNotEmpty()) "设定(${knowledge.memories.size})" else "设定", Icons.Default.Rule),
            Triple("timeline", if (knowledge.timeline.isNotEmpty()) "时间线(${knowledge.timeline.size})" else "时间线", Icons.Default.Timeline),
            Triple("lore", "工具", Icons.Default.Extension)
        )
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler(onBack = close)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {
                    Column(
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f))
                    ) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent
                            ),
                            title = {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "故事创作工作台",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (changed) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = "未保存",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = close) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回正文")
                                }
                            },
                            actions = {
                                if (changed) {
                                    FilledTonalButton(
                                        enabled = !saving,
                                        onClick = { save { onDismiss() } },
                                        modifier = Modifier.padding(end = 8.dp)
                                    ) {
                                        Text(if (saving) "保存中…" else "保存修改")
                                    }
                                } else {
                                    TextButton(onClick = onDismiss) {
                                        Text("返回正文")
                                    }
                                }
                            }
                        )
                        ScrollableTabRow(
                            selectedTabIndex = tabs.indexOfFirst { it.first == section }.coerceAtLeast(0),
                            edgePadding = EchoTokens.Spacing.md,
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            divider = {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                            }
                        ) {
                            tabs.forEach { (key, label, icon) ->
                                val selected = section == key
                                Tab(
                                    selected = selected,
                                    onClick = { section = key },
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = label,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = EchoTokens.Spacing.md, vertical = EchoTokens.Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.md)
                    ) {
                        if (saveError) {
                            Surface(
                                shape = EchoTokens.Radius.shapeSm,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "保存未完成，你的修改仍保留在本页，请重试。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        when (section) {
                            "writing" -> {
                                // 顶部快捷工作流入口卡片
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                        ) {
                                            StudioQuickActionTile(
                                                title = "模型与生成",
                                                subtitle = currentOption?.modelName?.take(18) ?: fallbackModel.take(18),
                                                icon = Icons.Default.Tune,
                                                onClick = { saveIfChanged { onOpenSharedSettings() } },
                                                modifier = Modifier.weight(1f)
                                            )
                                            StudioQuickActionTile(
                                                title = "上下文与缓存",
                                                subtitle = "预算、档位与命中诊断",
                                                icon = Icons.Default.DataUsage,
                                                onClick = { saveIfChanged { onOpenContext() } },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                        ) {
                                            StudioQuickActionTile(
                                                title = "提炼剧情摘要",
                                                subtitle = "从近期对话提炼事实",
                                                icon = Icons.Default.AutoAwesome,
                                                onClick = { saveIfChanged { onSummarizeMemories() } },
                                                modifier = Modifier.weight(1f)
                                            )
                                            StudioQuickActionTile(
                                                title = "智能导入人设",
                                                subtitle = "粘贴文本拆解人物场景",
                                                icon = Icons.Default.PersonAdd,
                                                onClick = { saveIfChanged { onOpenSmartAppend() } },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // 写作要求与叙事方式
                                EchoSectionHeader(
                                    title = "本故事的写作要求",
                                    subtitle = "定义视角、叙事基调与边界，只影响当前故事"
                                )
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                    ) {
                                        Text(
                                            text = "视角、文风、边界与当前写作目标",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        com.aiassistant.ui.components.EchoScrollableTextEditor(
                                            value = draft.instructions,
                                            onValueChange = { draft = draft.copy(instructions = it) },
                                            modifier = Modifier.fillMaxWidth(),
                                            placeholder = "例如：使用第三人称限知视角；保留我的行动决定；本章写到调查队抵达旧车站。",
                                            minHeight = 100.dp,
                                            maxHeight = 240.dp,
                                            textStyle = MaterialTheme.typography.bodyMedium
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            EchoCompactUnifiedDropdownSelector(
                                                expanded = templateMenu,
                                                onExpandedChange = { templateMenu = it },
                                                collapsedShape = com.aiassistant.ui.components.EchoGlassSubPanelShape,
                                                expandedShape = com.aiassistant.ui.components.EchoGlassSubPanelShape,
                                                headerPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                minMenuWidth = 200.dp,
                                                maxMenuHeight = 260.dp,
                                                header = {
                                                    Text(
                                                        text = "套用提示词模板",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            ) {
                                                if (templates.isEmpty()) {
                                                    EchoUnifiedDropdownOptionRow(
                                                        selected = false,
                                                        enabled = false,
                                                        showSelectionIndicator = false,
                                                        onClick = {}
                                                    ) {
                                                        Text("暂无模板", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                } else {
                                                    templates.forEach { template ->
                                                        val isSelected = draft.instructions.trim() == template.content.trim()
                                                        EchoUnifiedDropdownOptionRow(
                                                            selected = isSelected,
                                                            onClick = {
                                                                draft = draft.copy(instructions = template.content)
                                                                templateMenu = false
                                                            }
                                                        ) {
                                                            Text(
                                                                text = template.name,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            TextButton(
                                                enabled = draft.instructions.isNotBlank(),
                                                onClick = { templateName = "" }
                                            ) { Text("存为模板") }
                                        }
                                    }
                                }

                                // 叙事模式卡片组
                                EchoSectionHeader(
                                    title = "叙事方式",
                                    subtitle = "决定模型扮演的叙事分工，不改变你的剧情控制权"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                                    NarrativeMode.entries.forEach { mode ->
                                        val selected = draft.mode == mode
                                        EchoGlassCard(
                                            onClick = { draft = draft.copy(mode = mode) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = EchoTokens.Radius.shapeMd,
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                                            borderWidth = if (selected) 1.4.dp else 0.8.dp,
                                            borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                RadioButton(selected = selected, onClick = { draft = draft.copy(mode = mode) })
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(mode.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }

                                // P1-1 / P2-4 / P1-4：导演便签、Style DNA、套话防线与 OOC 质检
                                StoryProseAndOocSection(
                                    hazeState = hazeState,
                                    studioState = studioState,
                                    studioActions = studioActions,
                                    directorNote = draft.settings.directorNote,
                                    activeModeChips = draft.settings.activeModeChips,
                                    onDirectorNoteChange = { note ->
                                        draft = draft.copy(settings = draft.settings.copy(directorNote = note))
                                    },
                                    onActiveModeChipsChange = { chips ->
                                        draft = draft.copy(settings = draft.settings.copy(activeModeChips = chips))
                                    }
                                )

                                // 当前剧情摘要与快捷导演动作
                                EchoSectionHeader(
                                    title = "已发生的剧情摘要与推进",
                                    subtitle = "摘要用于前情衔接，规则放会话设定，事件放时间线"
                                )
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                    ) {
                                        OutlinedTextField(
                                            value = draft.summary,
                                            onValueChange = { draft = draft.copy(summary = it) },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2,
                                            maxLines = 7,
                                            label = { Text("当前剧情摘要") },
                                            shape = EchoTokens.Radius.shapeSm
                                        )
                                        Text("快速推进与镜头指令", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                PlotAction.CONTINUE,
                                                PlotAction.DIALOGUE_ONLY,
                                                PlotAction.NARRATION_ONLY,
                                                PlotAction.CHANGE_PERSPECTIVE,
                                                PlotAction.BRANCH_CHOICES,
                                                PlotAction.CUSTOM
                                            ).forEach { action ->
                                                AssistChip(
                                                    onClick = { customPlotAction = action; customPlotInstruction = "" },
                                                    label = { Text(action.displayName, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                            if (studioActions.onOpenInPlaceRefineLatest != null) {
                                                AssistChip(
                                                    onClick = {
                                                        saveIfChanged {
                                                            studioActions.onOpenInPlaceRefineLatest.invoke(null)
                                                        }
                                                    },
                                                    leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                    label = { Text("原地 Diff 精修最新一轮", style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { confirmConvert = true }) {
                                                Text("转为普通对话", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }

                            "chapters" -> {
                                StoryChaptersAndForeshadowingTab(
                                    hazeState = hazeState,
                                    bookTitle = title,
                                    studioState = studioState,
                                    studioActions = studioActions,
                                    onJumpBackToStory = { afterClose ->
                                        saveIfChanged {
                                            onDismiss()
                                            afterClose()
                                        }
                                    }
                                )
                            }

                            "cast" -> {
                                EchoSectionHeader(
                                    title = "出场人物",
                                    subtitle = "勾选参与本故事的角色；编辑保存为本故事独立副本，支持章节状态演进补丁（Codex）"
                                )
                                val effective = remember(session, allCharacters, characters) {
                                    (session.getCustomizedCharacters(characters) + allCharacters).distinctBy { it.id }
                                }
                                if (effective.isEmpty()) {
                                    EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                        Text(
                                            text = "还没有人物。可以点击下方新建，或从「写作 → 智能导入人设」一键拆解。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(EchoTokens.Spacing.md)
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                                        effective.forEach { character ->
                                            val checked = character.id in draft.characterIds
                                            val progCount = remember(character.progressionsJson) {
                                                com.aiassistant.utils.CodexProgressionHelper.parse(character.progressionsJson).size
                                            }
                                            EchoGlassCard(
                                                onClick = {
                                                    draft = draft.copy(
                                                        characterIds = if (checked) draft.characterIds - character.id else draft.characterIds + character.id
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = EchoTokens.Radius.shapeMd,
                                                containerColor = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                                                else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { c ->
                                                            draft = draft.copy(
                                                                characterIds = if (c) draft.characterIds + character.id else draft.characterIds - character.id
                                                            )
                                                        }
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = character.name.take(1).ifBlank { "?" },
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            Text(character.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                                            if (progCount > 0) {
                                                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)) {
                                                                    Text(
                                                                        "演进 $progCount",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.secondary,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Text(
                                                            text = character.identity.ifBlank { character.personality }.ifBlank { "未填写身份" },
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    IconButton(onClick = { editingCharacter = character }) {
                                                        Icon(Icons.Default.Edit, contentDescription = "编辑 ${character.name}")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                FilledTonalButton(onClick = { editingCharacter = CharacterProfile(name = "") }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("添加新人物")
                                }

                                EchoSectionHeader(
                                    title = "世界观与场景舞台",
                                    subtitle = "选择背景资料；本故事的修改与公共资料库独立隔离"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.xs)) {
                                    EchoGlassCard(
                                        onClick = { draft = draft.copy(scenarioId = null) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = EchoTokens.Radius.shapeMd,
                                        containerColor = if (draft.scenarioId == null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(selected = draft.scenarioId == null, onClick = { draft = draft.copy(scenarioId = null) })
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("自由世界（不绑定资料库场景）", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    val availableScenarios = remember(allScenarios, scenario) { (listOfNotNull(scenario) + allScenarios).distinctBy { it.id } }
                                    availableScenarios.forEach { item ->
                                        val selected = draft.scenarioId == item.id
                                        EchoGlassCard(
                                            onClick = { draft = draft.copy(scenarioId = item.id) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = EchoTokens.Radius.shapeMd,
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(selected = selected, onClick = { draft = draft.copy(scenarioId = item.id) })
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        text = item.premise.ifBlank { item.worldview }.ifBlank { "未填写背景" },
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = { editingScenario = item }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "编辑 ${item.name}")
                                                }
                                            }
                                        }
                                    }
                                }
                                FilledTonalButton(onClick = { editingScenario = RoleplayScenario(name = "") }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("创建本故事世界观")
                                }
                            }

                            "facts" -> {
                                EchoSectionHeader(
                                    title = "会话设定与规则",
                                    subtitle = "已确认的人物约束、关系边界与世界铁律；修改即时落库生效"
                                )
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md)) {
                                        ChatSettingsSessionMemorySection(
                                            sessionMemories = knowledge.memories,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            enableSessionMemory = draft.settings.enableSessionMemory,
                                            onEnableSessionMemoryChange = { draft = draft.copy(settings = draft.settings.copy(enableSessionMemory = it)) },
                                            hazeState = hazeState,
                                            onAddMemory = knowledgeActions.addMemory,
                                            onUpdateMemory = knowledgeActions.updateMemory,
                                            onToggleMemory = knowledgeActions.toggleMemory,
                                            onDeleteMemory = knowledgeActions.deleteMemory,
                                            onClearMemories = knowledgeActions.clearMemories,
                                            isExpanded = memoryExpanded,
                                            onExpandedChange = { memoryExpanded = it }
                                        )
                                    }
                                }
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = EchoTokens.Spacing.md, vertical = 6.dp)) {
                                        WorkspaceAction("梳理历史中的事件与设定", "先提取草稿再人工审核，绝不污染既有设定", Icons.Default.FactCheck) { section = "timeline" }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                        WorkspaceAction("故事记忆档案", "查看与整理旧版故事事实与关系记录", Icons.Default.Inventory2) { saveIfChanged { onNavigateToMemory() } }
                                    }
                                }
                            }

                            "timeline" -> {
                                EchoSectionHeader(
                                    title = "故事时间线",
                                    subtitle = "记录已发生事件与当前参照时间，支持断点增量提取与全屏检索"
                                )
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md)) {
                                        ChatSettingsTimelineSection(
                                            timelineNodes = knowledge.timeline,
                                            currentStoryTime = knowledge.currentTime,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            enableTimeline = draft.settings.enableTimeline,
                                            onEnableTimelineChange = { draft = draft.copy(settings = draft.settings.copy(enableTimeline = it)) },
                                            hazeState = hazeState,
                                            isReconcilingTimeline = knowledge.isExtracting,
                                            reconcileTimelineProgress = knowledge.extractionProgress,
                                            hasSavedTimelineDraft = knowledge.hasDraft,
                                            checkpoint = knowledge.checkpoint,
                                            newMessagesCountSinceCheckpoint = knowledge.newMessageCount,
                                            onStartTimelineReconciliation = knowledgeActions.extractAll,
                                            onContinueTimelineReconciliation = knowledgeActions.continueExtraction,
                                            onReconcileFromCheckpoint = knowledgeActions.extractNew,
                                            onOpenTimelineDraft = { saveIfChanged { knowledgeActions.reviewDraft() } },
                                            onClearTimelineDraft = knowledgeActions.clearDraft,
                                            onCancelTimelineReconciliation = knowledgeActions.cancelExtraction,
                                            onUpdateCurrentStoryTime = knowledgeActions.updateTime,
                                            onAddTimelineNode = knowledgeActions.addEvent,
                                            onUpdateTimelineNode = knowledgeActions.updateEvent,
                                            onDeleteTimelineNode = knowledgeActions.deleteEvent,
                                            onClearTimeline = knowledgeActions.clearTimeline,
                                            isExpanded = timelineExpanded,
                                            onExpandedChange = { timelineExpanded = it }
                                        )
                                    }
                                }
                            }

                            "lore" -> {
                                EchoSectionHeader(
                                    title = "世界书与外部记忆",
                                    subtitle = "支持多键逻辑、正则、粘滞冷却、递归扫描与 @D 深度插槽"
                                )
                                EchoGlassCard(modifier = Modifier.fillMaxWidth(), shape = EchoTokens.Radius.shapeMd) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(EchoTokens.Spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.sm)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FilledTonalButton(onClick = { showLoreLibrary = true }) {
                                                Icon(Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("打开世界书资料库")
                                            }
                                            WorldBookImportButton()
                                        }
                                        ChatSettingsWorldBookAndExternalMemorySection(
                                            enableExternalMemory = draft.settings.enableExternalMemory,
                                            onEnableExternalMemoryChange = { draft = draft.copy(settings = draft.settings.copy(enableExternalMemory = it)) },
                                            enableWorldBook = draft.settings.enableWorldBook,
                                            onEnableWorldBookChange = { draft = draft.copy(settings = draft.settings.copy(enableWorldBook = it)) },
                                            activeWorldBookIds = draft.settings.activeWorldBookIds,
                                            onActiveWorldBookIdsChange = { draft = draft.copy(settings = draft.settings.copy(activeWorldBookIds = it)) },
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            hazeState = hazeState
                                        )
                                    }
                                }

                                StoryToolsSection(
                                    hazeState = hazeState,
                                    studioState = studioState,
                                    studioActions = studioActions
                                )
                            }
                        }

                        Spacer(Modifier.height(EchoTokens.Spacing.lg))
                    }
                }
            }
        }
    }

    if (showLoreLibrary) {
        Dialog(onDismissRequest = { showLoreLibrary = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column {
                    TopAppBar(
                        title = { Text("世界书资料库") },
                        navigationIcon = {
                            IconButton(onClick = { showLoreLibrary = false }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回故事")
                            }
                        }
                    )
                    com.aiassistant.ui.screens.roleplay.StudioLoreLibrary(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    customPlotAction?.let { action ->
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { customPlotAction = null },
            title = { Text(action.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "将按当前故事设定发送此导演指令，生成一轮下文。可补充具体要求。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customPlotInstruction,
                        onValueChange = { customPlotInstruction = it },
                        label = { Text("本轮补充要求（可选）") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = EchoTokens.Radius.shapeSm
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val instr = customPlotInstruction.trim().ifBlank { null }
                    customPlotAction = null
                    saveIfChanged { onPlotAction(action, instr) }
                }) { Text("开始生成") }
            },
            dismissButton = {
                TextButton(onClick = { customPlotAction = null }) { Text("取消") }
            }
        )
    }

    if (discardChanges) {
        EchoConfirmDialog(
            title = "放弃未保存的写作设置？",
            text = "人物选择、写作要求和开关尚未保存。已经保存的章节、伏笔、会话设定与时间线不会撤销。",
            confirmText = "放弃修改",
            onConfirm = { discardChanges = false; onDismiss() },
            onDismiss = { discardChanges = false }
        )
    }

    if (confirmConvert) {
        EchoConfirmDialog(
            title = "转为普通对话？",
            text = "将先保存本页修改，再把故事设定合并进系统提示词，消息继续保留。",
            confirmText = "保存并转换",
            onConfirm = { confirmConvert = false; saveIfChanged { onConvertToNormal() } },
            onDismiss = { confirmConvert = false }
        )
    }

    if (templateName != null) {
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { templateName = null },
            title = { Text("保存提示词模板", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = templateName.orEmpty(),
                    onValueChange = { templateName = it },
                    label = { Text("模板名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoTokens.Radius.shapeSm
                )
            },
            confirmButton = {
                Button(
                    enabled = !templateName.isNullOrBlank(),
                    onClick = { onSavePromptTemplate(templateName.orEmpty(), draft.instructions); templateName = null }
                ) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { templateName = null }) { Text("取消") } }
        )
    }

    editingCharacter?.let { character ->
        Dialog(onDismissRequest = { editingCharacter = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                CharacterEditorScreen(
                    character = character.takeIf { it.name.isNotBlank() },
                    onSave = { onSaveLocalCharacter(it); editingCharacter = null },
                    onDelete = { onDeleteLocalCharacter(character); editingCharacter = null },
                    onBack = { editingCharacter = null }
                )
            }
        }
    }

    editingScenario?.let { item ->
        Dialog(onDismissRequest = { editingScenario = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                ScenarioEditorScreen(
                    scenario = item.takeIf { it.name.isNotBlank() },
                    onSave = { onSaveLocalScenario(it); editingScenario = null },
                    onDelete = if (item.id == scenario?.id) ({ onDeleteLocalScenario(); editingScenario = null }) else null,
                    onBack = { editingScenario = null }
                )
            }
        }
    }
}

@Composable
private fun StudioQuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = EchoTokens.Radius.shapeSm,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun WorkspaceAction(title: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .echoShapeClick(EchoTokens.Radius.shapeSm, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
