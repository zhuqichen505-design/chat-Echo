@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.aiassistant.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.aiassistant.domain.model.ChatModelOption
import com.aiassistant.ui.components.ImageCropEditDialog
import com.aiassistant.ui.components.CropShapeMode
import com.aiassistant.ui.components.ExpandableText
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiassistant.AiAssistantApp
import com.aiassistant.BuildConfig
import com.aiassistant.R
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.domain.model.ApiConfig
import com.aiassistant.domain.model.NamedApiKey
import com.aiassistant.domain.model.Conversation
import com.aiassistant.domain.model.EnvironmentVariable
import com.aiassistant.domain.model.MemoryItem
import com.aiassistant.domain.model.WorldBook
import com.aiassistant.domain.model.WorldBookEntry
import com.aiassistant.domain.model.ModelCapabilityEngine
import com.aiassistant.domain.model.ModelCustomSettings
import com.aiassistant.domain.model.PromptTemplate
import com.aiassistant.ui.components.EchoBadge
import com.aiassistant.ui.components.EchoBadgeType
import com.aiassistant.ui.components.EchoSettingRow
import com.aiassistant.ui.components.EchoSwitch
import com.aiassistant.ui.components.EchoGlassCard
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoGlassDropdownMenu
import com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow
import com.aiassistant.ui.components.EchoUnifiedDropdownSelector
import com.aiassistant.ui.components.readableTextColorFor
import com.aiassistant.ui.components.rememberReadableBackdropColors
import com.aiassistant.ui.components.echoFilterChipBorder
import com.aiassistant.ui.components.echoFilterChipColors
import com.aiassistant.ui.components.echoFilterChipElevation
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.ui.components.echoSegmentedButtonBorder
import com.aiassistant.ui.components.echoSegmentedButtonColors
import com.aiassistant.ui.components.echoHazePanel
import com.aiassistant.ui.components.echoHazeSource
import com.aiassistant.ui.components.echoShapeClick
import com.aiassistant.ui.components.rememberEchoHazeState
import com.aiassistant.ui.components.rememberSmoothReorderState
import com.aiassistant.ui.components.reorderItem
import com.aiassistant.ui.components.reorderDragHandle
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.utils.AvatarManager
import com.aiassistant.utils.BackgroundImageManager
import com.aiassistant.utils.BackupManager
import com.aiassistant.utils.HiddenConversationLock
import com.aiassistant.utils.TavilySearchSettings
import com.aiassistant.utils.AppThemeMode
import com.aiassistant.tools.search.SearchEngineType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.aiassistant.tools.cloud.OpenMeteoWeatherEngine
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PromptsMemoryTab(
    hazeState: dev.chrisbanes.haze.HazeState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp)
) {
    val manager = AiAssistantApp.instance.personalizationManager
    val repository = AiAssistantApp.instance.repository
    val coroutineScope = rememberCoroutineScope()

    var settings by remember { mutableStateOf(manager.getSettings()) }
    var globalPrompt by remember { mutableStateOf(settings.globalSystemPrompt) }
    var globalSystemPromptEnabled by remember { mutableStateOf(settings.globalSystemPromptEnabled) }
    var globalRoleplayPrompt by remember { mutableStateOf(settings.globalRoleplayPrompt) }
    var globalRoleplayPromptEnabled by remember { mutableStateOf(settings.globalRoleplayPromptEnabled) }
    var defaultAssistantBasePromptEnabled by remember { mutableStateOf(settings.defaultAssistantBasePromptEnabled) }
    var personalizationEnabled by remember { mutableStateOf(settings.enabled) }
    var instruction by remember {
        mutableStateOf(
            listOf(
                settings.aboutUser,
                settings.responseStyle,
                settings.preferences,
                settings.avoid
            )
                .filter { it.isNotBlank() }
                .joinToString("\n\n")
        )
    }
    var autoMemoryEnabled by remember { mutableStateOf(settings.autoMemoryEnabled) }
    var structuredSoulEnabled by remember { mutableStateOf(settings.structuredSoulEnabled) }
    var soulIdentity by remember { mutableStateOf(settings.soulIdentity) }
    var soulToneStyle by remember { mutableStateOf(settings.soulToneStyle) }
    var soulBoundaries by remember { mutableStateOf(settings.soulBoundaries) }
    var ordinaryChatToneToolsEnabled by remember { mutableStateOf(settings.ordinaryChatToneToolsEnabled) }
    var macroEngineEnabled by remember { mutableStateOf(settings.macroEngineEnabled) }
    var regexEngineEnabled by remember { mutableStateOf(settings.regexEngineEnabled) }
    var showStoryStudioHud by remember { mutableStateOf(settings.showStoryStudioHud) }
    var enableChapterBeatInjection by remember { mutableStateOf(settings.enableChapterBeatInjection) }
    var enableForeshadowingInjection by remember { mutableStateOf(settings.enableForeshadowingInjection) }
    var enableCodexProgressionInjection by remember { mutableStateOf(settings.enableCodexProgressionInjection) }
    var enableStyleDnaInjection by remember { mutableStateOf(settings.enableStyleDnaInjection) }
    var isMemoryTraceExpanded by remember { mutableStateOf(false) }
    var isRegexRulesExpanded by remember { mutableStateOf(false) }
    var isRebuildingFts by remember { mutableStateOf(false) }
    var regexRuleToEdit by remember { mutableStateOf<com.aiassistant.domain.model.RegexRuleEntity?>(null) }
    var isAddingRegexRule by remember { mutableStateOf(false) }
    val memoryTraces by com.aiassistant.utils.MemoryTraceRecorder.tracesFlow.collectAsState()
    val allRegexRules by repository.getAllRegexRulesFlow().collectAsState(initial = emptyList())

    var savedMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(savedMessage) {
        savedMessage?.let {
            snackbarHostState.showSnackbar(it)
            savedMessage = null
        }
    }

    fun persistPromptSettings(
        newGlobalPrompt: String = globalPrompt,
        newGlobalSystemPromptEnabled: Boolean = globalSystemPromptEnabled,
        newGlobalRoleplayPrompt: String = globalRoleplayPrompt,
        newGlobalRoleplayPromptEnabled: Boolean = globalRoleplayPromptEnabled,
        newDefaultAssistantBasePromptEnabled: Boolean = defaultAssistantBasePromptEnabled,
        newPersonalizationEnabled: Boolean = personalizationEnabled,
        newInstruction: String = instruction,
        instructionModified: Boolean = false,
        newAutoMemoryEnabled: Boolean = autoMemoryEnabled
    ) {
        val current = manager.getSettings()
        manager.saveSettings(
            if (instructionModified) {
                current.copy(
                    globalSystemPrompt = newGlobalPrompt.trim(),
                    globalSystemPromptEnabled = newGlobalSystemPromptEnabled,
                    globalRoleplayPrompt = newGlobalRoleplayPrompt.trim(),
                    globalRoleplayPromptEnabled = newGlobalRoleplayPromptEnabled,
                    defaultAssistantBasePromptEnabled = newDefaultAssistantBasePromptEnabled,
                    enabled = newPersonalizationEnabled,
                    aboutUser = newInstruction.trim(),
                    responseStyle = "",
                    preferences = "",
                    avoid = "",
                    autoMemoryEnabled = newAutoMemoryEnabled
                )
            } else {
                current.copy(
                    globalSystemPrompt = newGlobalPrompt.trim(),
                    globalSystemPromptEnabled = newGlobalSystemPromptEnabled,
                    globalRoleplayPrompt = newGlobalRoleplayPrompt.trim(),
                    globalRoleplayPromptEnabled = newGlobalRoleplayPromptEnabled,
                    defaultAssistantBasePromptEnabled = newDefaultAssistantBasePromptEnabled,
                    enabled = newPersonalizationEnabled,
                    autoMemoryEnabled = newAutoMemoryEnabled
                )
            }
        )
        settings = manager.getSettings()
    }

    fun persistSoulAndEngineSettings(
        newStructuredSoulEnabled: Boolean = structuredSoulEnabled,
        newSoulIdentity: String = soulIdentity,
        newSoulToneStyle: String = soulToneStyle,
        newSoulBoundaries: String = soulBoundaries,
        newOrdinaryChatToneToolsEnabled: Boolean = ordinaryChatToneToolsEnabled,
        newMacroEngineEnabled: Boolean = macroEngineEnabled,
        newRegexEngineEnabled: Boolean = regexEngineEnabled,
        newShowStoryStudioHud: Boolean = showStoryStudioHud,
        newEnableChapterBeatInjection: Boolean = enableChapterBeatInjection,
        newEnableForeshadowingInjection: Boolean = enableForeshadowingInjection,
        newEnableCodexProgressionInjection: Boolean = enableCodexProgressionInjection,
        newEnableStyleDnaInjection: Boolean = enableStyleDnaInjection
    ) {
        val current = manager.getSettings()
        // 严禁改动 aboutUser / responseStyle / preferences / avoid，保证开关与三段编辑 100% 无损兼容
        manager.saveSettings(
            current.copy(
                structuredSoulEnabled = newStructuredSoulEnabled,
                soulIdentity = newSoulIdentity.trim(),
                soulToneStyle = newSoulToneStyle.trim(),
                soulBoundaries = newSoulBoundaries.trim(),
                ordinaryChatToneToolsEnabled = newOrdinaryChatToneToolsEnabled,
                macroEngineEnabled = newMacroEngineEnabled,
                regexEngineEnabled = newRegexEngineEnabled,
                showStoryStudioHud = newShowStoryStudioHud,
                enableChapterBeatInjection = newEnableChapterBeatInjection,
                enableForeshadowingInjection = newEnableForeshadowingInjection,
                enableCodexProgressionInjection = newEnableCodexProgressionInjection,
                enableStyleDnaInjection = newEnableStyleDnaInjection
            )
        )
        settings = manager.getSettings()
    }

    LaunchedEffect(globalPrompt) {
        if (globalPrompt.trim() != settings.globalSystemPrompt.trim()) {
            kotlinx.coroutines.delay(400)
            persistPromptSettings(newGlobalPrompt = globalPrompt)
        }
    }

    LaunchedEffect(globalRoleplayPrompt) {
        if (globalRoleplayPrompt.trim() != settings.globalRoleplayPrompt.trim()) {
            kotlinx.coroutines.delay(400)
            persistPromptSettings(newGlobalRoleplayPrompt = globalRoleplayPrompt)
        }
    }

    val baselineMergedInstruction = remember(settings) {
        listOf(settings.aboutUser, settings.responseStyle, settings.preferences, settings.avoid)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .trim()
    }
    LaunchedEffect(instruction) {
        if (instruction.trim() != baselineMergedInstruction) {
            kotlinx.coroutines.delay(400)
            persistPromptSettings(newInstruction = instruction, instructionModified = true)
        }
    }

    LaunchedEffect(soulIdentity, soulToneStyle, soulBoundaries) {
        if (soulIdentity.trim() != settings.soulIdentity.trim() ||
            soulToneStyle.trim() != settings.soulToneStyle.trim() ||
            soulBoundaries.trim() != settings.soulBoundaries.trim()
        ) {
            kotlinx.coroutines.delay(400)
            persistSoulAndEngineSettings(
                newSoulIdentity = soulIdentity,
                newSoulToneStyle = soulToneStyle,
                newSoulBoundaries = soulBoundaries
            )
        }
    }

    // 跨会话长期记忆管理状态（仅维护全局偏好，彻底与对话专属偏好解耦独立）
    var isMemoriesExpanded by remember { mutableStateOf(false) }
    var isArchivedExpanded by remember { mutableStateOf(false) }
    var memorySearchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    val globalMemories by remember(memorySearchQuery) {
        if (memorySearchQuery.isBlank()) repository.getGlobalMemories() else repository.searchGlobalMemories(memorySearchQuery.trim())
    }.collectAsState(initial = emptyList())
    val filteredGlobalMemories = remember(globalMemories, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) globalMemories
        else globalMemories.filter { com.aiassistant.utils.EchoMemoryCategory.fromKey(it.category).key == selectedCategoryFilter }
    }
    val archivedGlobalMemories by repository.getArchivedGlobalMemories().collectAsState(initial = emptyList())

    // M2 可选 Embedding 语义向量检索状态
    val allApiConfigs by repository.getAllApiConfigs().collectAsState(initial = emptyList())
    val embeddingEligibleConfigs = remember(allApiConfigs) {
        allApiConfigs.filter { it.isEnabled && it.apiType != "anthropic" }
    }
    var embeddingEnabled by remember { mutableStateOf(settings.embeddingEnabled) }
    var embeddingApiConfigId by remember { mutableStateOf(settings.embeddingApiConfigId) }
    var embeddingModel by remember { mutableStateOf(settings.embeddingModel) }
    var showEmbeddingConfigDropdown by remember { mutableStateOf(false) }
    var isBuildingEmbeddings by remember { mutableStateOf(false) }
    var embeddingStatusText by remember { mutableStateOf<String?>(null) }
    var embeddingLastError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(embeddingEnabled, embeddingApiConfigId, embeddingModel, globalMemories.size) {
        val stats = runCatching { repository.getEmbeddingIndexStats() }.getOrNull()
        embeddingStatusText = stats?.message
        embeddingLastError = stats?.lastError
    }

    // M1/M3/容错压缩高级选项状态
    var memoryWriteMode by remember { mutableStateOf(settings.memoryWriteMode) }
    var enableSettingContinuityAnchor by remember { mutableStateOf(settings.enableSettingContinuityAnchor) }
    var enablePlotChunkRecall by remember { mutableStateOf(settings.enablePlotChunkRecall) }
    var sensitiveCompressionMode by remember { mutableStateOf(settings.sensitiveCompressionMode) }
    var useAuxiliaryModelForCompression by remember { mutableStateOf(settings.useAuxiliaryModelForCompression) }

    fun saveAdvancedMemorySettings(
        newWriteMode: String = memoryWriteMode,
        newEmbeddingEnabled: Boolean = embeddingEnabled,
        newEmbeddingConfigId: Long = embeddingApiConfigId,
        newEmbeddingModel: String = embeddingModel,
        newContinuityAnchor: Boolean = enableSettingContinuityAnchor,
        newPlotChunkRecall: Boolean = enablePlotChunkRecall,
        newSensitiveMode: String = sensitiveCompressionMode,
        newUseAuxCompression: Boolean = useAuxiliaryModelForCompression
    ) {
        manager.saveSettings(
            manager.getSettings().copy(
                memoryWriteMode = newWriteMode,
                embeddingEnabled = newEmbeddingEnabled,
                embeddingApiConfigId = newEmbeddingConfigId,
                embeddingModel = newEmbeddingModel.trim(),
                enableSettingContinuityAnchor = newContinuityAnchor,
                enablePlotChunkRecall = newPlotChunkRecall,
                sensitiveCompressionMode = newSensitiveMode,
                useAuxiliaryModelForCompression = newUseAuxCompression
            )
        )
        settings = manager.getSettings()
    }

    var memoryToEdit by remember { mutableStateOf<MemoryItem?>(null) }
    var isAddingMemory by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }


    // 世界书 (Lorebook) 状态
    var isWorldBooksExpanded by remember { mutableStateOf(false) }
    var worldBookSearchQuery by remember { mutableStateOf("") }
    val allWorldBooks by repository.getAllWorldBooks().collectAsState(initial = emptyList())
    val filteredWorldBooks = remember(allWorldBooks, worldBookSearchQuery) {
        if (worldBookSearchQuery.isBlank()) allWorldBooks
        else allWorldBooks.filter {
            it.name.contains(worldBookSearchQuery.trim(), ignoreCase = true) ||
            it.description.contains(worldBookSearchQuery.trim(), ignoreCase = true) ||
            (it.tags?.contains(worldBookSearchQuery.trim(), ignoreCase = true) == true)
        }
    }
    var isAddingWorldBook by remember { mutableStateOf(false) }
    var worldBookToEdit by remember { mutableStateOf<WorldBook?>(null) }
    var worldBookToDelete by remember { mutableStateOf<WorldBook?>(null) }
    var selectedWorldBookForEntries by remember { mutableStateOf<WorldBook?>(null) }
    var isAddingEntryForBookId by remember { mutableStateOf<Long?>(null) }
    var entryToEdit by remember { mutableStateOf<WorldBookEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<WorldBookEntry?>(null) }

    // 提示词模板状态
    var isTemplatesExpanded by remember { mutableStateOf(false) }
    var templateSearchQuery by remember { mutableStateOf("") }
    val allTemplates by repository.getAllPromptTemplates().collectAsState(initial = emptyList())
    val filteredTemplates = remember(allTemplates, templateSearchQuery) {
        if (templateSearchQuery.isBlank()) allTemplates
        else allTemplates.filter { it.name.contains(templateSearchQuery.trim(), ignoreCase = true) || it.content.contains(templateSearchQuery.trim(), ignoreCase = true) }
    }
    var templateToEdit by remember { mutableStateOf<PromptTemplate?>(null) }
    var isAddingTemplate by remember { mutableStateOf(false) }

    // 环境变量状态
    var isEnvVarsExpanded by remember { mutableStateOf(false) }
    val allEnvVars by repository.getAllEnvironmentVariables().collectAsState(initial = emptyList())
    var envVarToEdit by remember { mutableStateOf<EnvironmentVariable?>(null) }
    var isAddingEnvVar by remember { mutableStateOf(false) }

    // 机制与优先级说明折叠状态
    var showPriorityDetails by remember { mutableStateOf(false) }

    val glass = echoGlassPalette()

    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(EchoTokens.Spacing.cardGap)
        ) {
            // 1. 提示词与记忆生效机制与优先级说明
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoShapeClick(SettingsInnerShape) { showPriorityDetails = !showPriorityDetails },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.HelpOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("提示词与记忆生效机制与优先级说明", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "系统提示词 / 全局提示词 / 个性化偏好 / 长期记忆规则",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { showPriorityDetails = !showPriorityDetails }) {
                            Icon(
                                if (showPriorityDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showPriorityDetails,
                        enter = expandVertically(
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.standard),
                            expandFrom = Alignment.Top
                        ) + fadeIn(
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                        ),
                        exit = shrinkVertically(
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(
                            animationSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clipToBounds()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PriorityRuleRow(
                                badge = "最高优先级",
                                title = "会话专属系统提示词 (100% 独占)",
                                description = "在单个对话设置中填写的系统提示词拥有最高优先级。当其存在时，全局系统提示词将被 100% 覆盖，0 作用生效。",
                                badgeColor = MaterialTheme.colorScheme.primary
                            )
                            PriorityRuleRow(
                                badge = "按需兜底",
                                title = "全局系统提示词 (默认关闭，手动开启后生效)",
                                description = "开启全局开关后，仅在普通对话未设置专属系统提示词时作为兜底；关闭时绝不注入。",
                                badgeColor = MaterialTheme.colorScheme.secondary
                            )
                            PriorityRuleRow(
                                badge = "单会话开关",
                                title = "个性化偏好 / 关于我 (默认关闭，按会话开启)",
                                description = "需在具体普通对话的「对话设置 → 提示与记忆」中开启单会话开关（默认关闭）且全局总开关开启时才会生效；与系统提示词冲突时以提示词为准。",
                                badgeColor = MaterialTheme.colorScheme.tertiary
                            )
                            PriorityRuleRow(
                                badge = "弹窗确认",
                                title = "长期记忆 vs 会话记忆 (严禁静默入库)",
                                description = "模型识别到重要偏好或事实后，必须在聊天输入框上方弹出确认浮条，由您主动点击【存为跨会话长期记忆】或【仅本会话生效】或【忽略】，杜绝静默污染记忆库。",
                                badgeColor = MaterialTheme.colorScheme.primary
                            )
                            PriorityRuleRow(
                                badge = "物理隔离",
                                title = "角色扮演与故事创作 (物理严格隔离)",
                                description = "角色与故事创作拥有独立角色卡、世界观与剧情备忘录，绝对不读取也不污染普通对话的提示词、偏好与日常记忆。",
                                badgeColor = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 2. 全局系统提示词模块
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "全局系统提示词（默认关闭）",
                        subtitle = "开启后作为未设专属提示词普通对话的默认兜底；关闭时保留已填内容且绝不注入。",
                        icon = Icons.Default.EditNote,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = globalSystemPromptEnabled,
                            onCheckedChange = { enabled ->
                                globalSystemPromptEnabled = enabled
                                persistPromptSettings(newGlobalSystemPromptEnabled = enabled)
                                savedMessage = if (enabled) "已开启全局系统提示词兜底" else "已关闭全局系统提示词（已填内容已保留）"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val defaultPrompt = "你是一个专业、严谨、有深度思考能力的 AI 助手。回答问题时逻辑清晰、论证充分，遇到专业问题主动给出高质量的代码或技术解释，语言自然流畅。"
                                globalPrompt = defaultPrompt
                                persistPromptSettings(newGlobalPrompt = defaultPrompt)
                                savedMessage = "已填入并保存默认提示词（需开启上方开关才会生效）"
                            }
                        ) {
                            Text("填入默认预设", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    com.aiassistant.ui.components.EchoScrollableTextEditor(
                        value = globalPrompt,
                        onValueChange = {
                            globalPrompt = it
                            savedMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "例如：你是一个专业、富有同理心的全能AI助手...",
                        minHeight = 120.dp,
                        maxHeight = 280.dp,
                        textStyle = MaterialTheme.typography.bodyMedium
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "附加内置基础助手行为规范（默认关闭）",
                        subtitle = "开启后在普通对话系统提示词顶部附加语言跟随、附件引用说明与不编造提醒；关闭后仅发送您主动配置的内容，不拼接任何内置提示。",
                        icon = Icons.Default.Rule,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = defaultAssistantBasePromptEnabled,
                            onCheckedChange = { enabled ->
                                defaultAssistantBasePromptEnabled = enabled
                                persistPromptSettings(newDefaultAssistantBasePromptEnabled = enabled)
                                savedMessage = if (enabled) "已开启内置基础助手行为规范" else "已关闭内置基础助手行为规范"
                            }
                        )
                    }
                }
            }

            // 3. 故事创作与角色扮演全局教学指引
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "故事创作与角色扮演全局教学指引（默认关闭）",
                        subtitle = "开启后为创作/角色扮演附加全局行文规范（留空使用内置规范）；关闭时绝不强制注入任何默认或自定义教学指引。",
                        icon = Icons.Default.AutoStories,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = globalRoleplayPromptEnabled,
                            onCheckedChange = { enabled ->
                                globalRoleplayPromptEnabled = enabled
                                persistPromptSettings(newGlobalRoleplayPromptEnabled = enabled)
                                savedMessage = if (enabled) "已开启创作全局教学指引" else "已关闭创作全局教学指引（不再注入默认规范）"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val defaultGuidelines = com.aiassistant.data.repository.RoleplayRepository.DEFAULT_FICTION_TEACHING_GUIDELINES
                                globalRoleplayPrompt = defaultGuidelines
                                persistPromptSettings(newGlobalRoleplayPrompt = defaultGuidelines)
                                savedMessage = "已填入并保存创作规范（需开启上方开关才会生效）"
                            }
                        ) {
                            Text("填入默认规范", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    com.aiassistant.ui.components.EchoScrollableTextEditor(
                        value = globalRoleplayPrompt,
                        onValueChange = {
                            globalRoleplayPrompt = it
                            savedMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "开启上方开关后，留空将使用内置文学创作规范；关闭开关则完全不注入...",
                        minHeight = 120.dp,
                        maxHeight = 280.dp,
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // 4. 自定义偏好与关于我画像
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "“关于我”与自定义偏好（全局总开关）",
                        subtitle = "普通对话默认关闭且不会强制注入；开启此总开关后，需在具体普通对话的「对话设置 → 提示与记忆」中单独启用。关闭总开关将立即停用全部对话并保留下方已填内容。",
                        icon = Icons.Default.Psychology,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = personalizationEnabled,
                            onCheckedChange = { enabled ->
                                personalizationEnabled = enabled
                                persistPromptSettings(newPersonalizationEnabled = enabled)
                                savedMessage = if (enabled) "已开启「关于我」全局总开关（单会话仍默认关闭，需按需开启）" else "已全局停用「关于我」与自定义偏好（已填内容完整保留）"
                            }
                        )
                    }

                    PersonalizationTextField(
                        title = "用户画像与偏好指令",
                        value = instruction,
                        placeholder = "例如：\n- 我是一名全栈工程师，主要使用 Kotlin 和 Python\n- 回答请直接切入重点，少说客套话\n- 代码请附带关键行注释",
                        onValueChange = {
                            instruction = it
                            savedMessage = null
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "启用结构化语气分段（可选扩展）",
                        subtitle = "关闭或开启均 100% 保留上方原有「关于我」内容并照常生效；开启后可按身份、语气预设与禁止项补充细化。",
                        icon = Icons.Default.Tune,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = structuredSoulEnabled,
                            onCheckedChange = { enabled ->
                                structuredSoulEnabled = enabled
                                persistSoulAndEngineSettings(newStructuredSoulEnabled = enabled)
                                savedMessage = if (enabled) "已开启结构化语气分段（原有内容保持生效）" else "已收起结构化语气分段（原有内容与已填分段均已保留）"
                            }
                        )
                    }

                    AnimatedVisibility(visible = structuredSoulEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PersonalizationTextField(
                                title = "补充 · 身份与长期背景",
                                value = soulIdentity,
                                placeholder = "例如：你的职业背景、知识层次、称呼习惯…",
                                onValueChange = { soulIdentity = it }
                            )
                            Text("快捷语气预设（点击追加到下方语气框）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.aiassistant.utils.PersonalizationManager.SOUL_TONE_PRESETS.forEach { (label, presetText) ->
                                    val selected = soulToneStyle.contains(presetText)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            soulToneStyle = if (selected) {
                                                soulToneStyle.replace(presetText, "").replace(Regex("\n{3,}"), "\n\n").trim()
                                            } else {
                                                listOf(soulToneStyle.trim(), presetText).filter { it.isNotBlank() }.joinToString("\n")
                                            }
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(selected)
                                    )
                                }
                            }
                            PersonalizationTextField(
                                title = "补充 · 默认语气与对话风格",
                                value = soulToneStyle,
                                placeholder = "例如：直接切入重点、不寒暄捧场、多用短句…",
                                onValueChange = { soulToneStyle = it }
                            )
                            Text("常见去 AI 味禁止项（点击追加）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.aiassistant.utils.PersonalizationManager.SOUL_BOUNDARY_PRESETS.forEach { (label, presetText) ->
                                    val selected = soulBoundaries.contains(presetText)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            soulBoundaries = if (selected) {
                                                soulBoundaries.replace(presetText, "").replace(Regex("\n{3,}"), "\n\n").trim()
                                            } else {
                                                listOf(soulBoundaries.trim(), presetText).filter { it.isNotBlank() }.joinToString("\n")
                                            }
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(selected)
                                    )
                                }
                            }
                            PersonalizationTextField(
                                title = "补充 · 明确禁止与边界",
                                value = soulBoundaries,
                                placeholder = "例如：禁止总分总套话、禁止客套开头、不确定直接说未知…",
                                onValueChange = { soulBoundaries = it }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "普通对话启用导演便签与快捷风格芯片",
                        subtitle = "默认关闭以保持普通对话界面完全简洁不变；开启后可在普通对话中使用即时语气调整（不影响长对话缓存）。",
                        icon = Icons.Default.AutoFixHigh,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = ordinaryChatToneToolsEnabled,
                            onCheckedChange = { enabled ->
                                ordinaryChatToneToolsEnabled = enabled
                                persistSoulAndEngineSettings(newOrdinaryChatToneToolsEnabled = enabled)
                                savedMessage = if (enabled) "普通对话已启用语气快捷工具" else "已关闭普通对话语气快捷工具"
                            }
                        )
                    }
                }
            }

            // 5. 跨会话长期记忆
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "跨会话长期记忆",
                        subtitle = "管理跨所有对话共通参考的全局偏好。开关仅影响全局偏好；各对话专属偏好和记忆完全独立运作。",
                        icon = Icons.Default.Memory,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = autoMemoryEnabled,
                            onCheckedChange = {
                                autoMemoryEnabled = it
                                persistPromptSettings(newAutoMemoryEnabled = it)
                                savedMessage = if (it) "已开启跨会话长期记忆" else "已关闭跨会话长期记忆"
                            }
                        )
                    }

                    if (autoMemoryEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // M1 写入交互模式切换
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("新记忆入库方式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val isAuto = memoryWriteMode == com.aiassistant.utils.EchoMemoryWriteMode.AUTO
                                FilterChip(
                                    selected = isAuto,
                                    onClick = {
                                        memoryWriteMode = com.aiassistant.utils.EchoMemoryWriteMode.AUTO
                                        saveAdvancedMemorySettings(newWriteMode = memoryWriteMode)
                                        savedMessage = "已切换为静默自动入库（冲突旧记忆自动软归档可恢复）"
                                    },
                                    label = { Text("静默自动入库（冲突可回溯）") },
                                    colors = echoFilterChipColors(),
                                    border = echoFilterChipBorder(isAuto)
                                )
                                FilterChip(
                                    selected = !isAuto,
                                    onClick = {
                                        memoryWriteMode = com.aiassistant.utils.EchoMemoryWriteMode.REVIEW
                                        saveAdvancedMemorySettings(newWriteMode = memoryWriteMode)
                                        savedMessage = "已切换为审阅确认后入库"
                                    },
                                    label = { Text("审阅确认后入库") },
                                    colors = echoFilterChipColors(),
                                    border = echoFilterChipBorder(!isAuto)
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .echoShapeClick(SettingsInnerShape) { isMemoriesExpanded = !isMemoriesExpanded },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "全局偏好库管理",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${globalMemories.size} 条",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (archivedGlobalMemories.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "归档 ${archivedGlobalMemories.size}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { isAddingMemory = true }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Add, contentDescription = "添加偏好", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { isMemoriesExpanded = !isMemoriesExpanded }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        if (isMemoriesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = isMemoriesExpanded) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = memorySearchQuery,
                                    onValueChange = { memorySearchQuery = it },
                                    placeholder = { Text("搜索全局偏好内容、分类或关键词...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (memorySearchQuery.isNotBlank()) {
                                            IconButton(onClick = { memorySearchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "清除", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(999.dp)
                                )

                                // 分类筛选 Chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedCategoryFilter == null,
                                        onClick = { selectedCategoryFilter = null },
                                        label = { Text("全部") },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(selectedCategoryFilter == null)
                                    )
                                    com.aiassistant.utils.EchoMemoryCategory.entries.forEach { cat ->
                                        val selected = selectedCategoryFilter == cat.key
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedCategoryFilter = if (selected) null else cat.key },
                                            label = { Text(cat.displayName) },
                                            colors = echoFilterChipColors(),
                                            border = echoFilterChipBorder(selected)
                                        )
                                    }
                                }

                                if (filteredGlobalMemories.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = SettingsInnerShape,
                                        color = glass.control
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Default.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                if (memorySearchQuery.isBlank() && selectedCategoryFilter == null) "暂无全局偏好条目\n当与 AI 对话提及个人习惯或点击右上角「+」时将在此处列出。"
                                                else "没有搜索到符合条件的全局偏好条目",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        filteredGlobalMemories.forEach { memory ->
                                            MemoryItemCard(
                                                memory = memory,
                                                onToggleEnabled = { enabled ->
                                                    coroutineScope.launch {
                                                        repository.saveMemory(memory.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis()))
                                                    }
                                                },
                                                onTogglePin = { pinned ->
                                                    coroutineScope.launch {
                                                        repository.setMemoryPinned(memory.id, pinned)
                                                    }
                                                },
                                                onEdit = { memoryToEdit = memory },
                                                onDelete = {
                                                    coroutineScope.launch {
                                                        repository.deleteMemory(memory)
                                                    }
                                                }
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(onClick = { showClearAllConfirm = true }) {
                                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("清空全局偏好", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }

                                // 软归档历史演进记录（冲突被替换的旧记忆，支持一键恢复）
                                if (archivedGlobalMemories.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .echoShapeClick(SettingsInnerShape) { isArchivedExpanded = !isArchivedExpanded }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "冲突归档历史（${archivedGlobalMemories.size} 条，可一键恢复）",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                        Icon(
                                            if (isArchivedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = isArchivedExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            archivedGlobalMemories.forEach { archived ->
                                                MemoryItemCard(
                                                    memory = archived,
                                                    onToggleEnabled = {},
                                                    onEdit = {},
                                                    onDelete = {
                                                        coroutineScope.launch { repository.deleteMemory(archived) }
                                                    },
                                                    onRestore = {
                                                        coroutineScope.launch {
                                                            repository.restoreArchivedMemory(archived.id)
                                                            savedMessage = "已恢复归档记忆"
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5b. 语义向量检索（M2 Embedding 增强 · 可选开关）
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "语义向量检索（Embedding · 可选）",
                        subtitle = "关闭或无嵌入模型时自动使用零费用本地混合检索（BM25+中文分词）；开启后可对全局记忆、会话设定、时间线与独立剧情块统一进行跨词语义联想与自适应降噪。",
                        icon = Icons.Default.Hub,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = embeddingEnabled,
                            onCheckedChange = { enabled ->
                                embeddingEnabled = enabled
                                saveAdvancedMemorySettings(newEmbeddingEnabled = enabled)
                                savedMessage = if (enabled) "已开启语义向量检索增强" else "已关闭语义向量检索（回退零费用本地混合检索）"
                            }
                        )
                    }

                    if (embeddingEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val selectedConfig = embeddingEligibleConfigs.firstOrNull { it.id == embeddingApiConfigId }
                            EchoUnifiedDropdownSelector(
                                expanded = showEmbeddingConfigDropdown,
                                onExpandedChange = { showEmbeddingConfigDropdown = it },
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsInnerShape,
                                maxMenuHeight = 280.dp,
                                header = {
                                    Text(
                                        text = selectedConfig?.let { "嵌入渠道：${it.name}（${it.provider}）" } ?: "选择支持 /embeddings 的 OpenAI 兼容 API 配置",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            ) {
                                if (embeddingEligibleConfigs.isEmpty()) {
                                    EchoUnifiedDropdownOptionRow(
                                        selected = false,
                                        showSelectionIndicator = false,
                                        onClick = { showEmbeddingConfigDropdown = false }
                                    ) {
                                        Text("暂无已启用的 OpenAI 兼容 API 配置", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    embeddingEligibleConfigs.forEach { cfg ->
                                        val isSelected = cfg.id == embeddingApiConfigId
                                        EchoUnifiedDropdownOptionRow(
                                            selected = isSelected,
                                            onClick = {
                                                embeddingApiConfigId = cfg.id
                                                showEmbeddingConfigDropdown = false
                                                saveAdvancedMemorySettings(newEmbeddingConfigId = cfg.id)
                                            }
                                        ) {
                                            Text(
                                                text = "${cfg.name}（${cfg.provider}）",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = embeddingModel,
                                onValueChange = {
                                    embeddingModel = it
                                    saveAdvancedMemorySettings(newEmbeddingModel = it)
                                },
                                label = { Text("嵌入模型名称") },
                                placeholder = { Text("例如：BAAI/bge-m3 或 text-embedding-3-small") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = SettingsInnerShape
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("BAAI/bge-m3", "text-embedding-3-small", "text-embedding-v3", "gemini-embedding-001").forEach { preset ->
                                    val selected = embeddingModel.trim().equals(preset, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            embeddingModel = preset
                                            saveAdvancedMemorySettings(newEmbeddingModel = preset)
                                        },
                                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                        colors = echoFilterChipColors(),
                                        border = echoFilterChipBorder(selected)
                                    )
                                }
                            }

                            embeddingStatusText?.let { status ->
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            embeddingLastError?.takeIf { it.isNotBlank() }?.let { err ->
                                Text(
                                    text = "最近一次嵌入异常：$err（已自动平滑降级本地混合检索）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                FilledTonalButton(
                                    enabled = !isBuildingEmbeddings && embeddingApiConfigId > 0L && embeddingModel.isNotBlank(),
                                    onClick = {
                                        coroutineScope.launch {
                                            isBuildingEmbeddings = true
                                            embeddingLastError = null
                                            embeddingStatusText = "正在测试嵌入模型并构建全量向量索引..."
                                            try {
                                                val result = repository.rebuildGlobalMemoryEmbeddings { done, total ->
                                                    coroutineScope.launch(Dispatchers.Main) {
                                                        embeddingStatusText = "正在构建向量索引：$done / $total..."
                                                    }
                                                }
                                                result.onSuccess { stats ->
                                                    embeddingStatusText = stats.message
                                                    embeddingLastError = stats.lastError
                                                    savedMessage = "全量向量索引已就绪（${stats.dimension} 维）"
                                                }.onFailure { err ->
                                                    embeddingStatusText = err.message ?: "向量索引构建失败"
                                                    embeddingLastError = err.message
                                                    savedMessage = err.message ?: "向量索引构建失败，聊天仍将自动使用本地检索"
                                                }
                                            } catch (e: kotlinx.coroutines.CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                embeddingStatusText = e.message ?: "向量索引构建失败"
                                                embeddingLastError = e.message
                                                savedMessage = e.message ?: "向量索引构建失败"
                                            } finally {
                                                isBuildingEmbeddings = false
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isBuildingEmbeddings) "正在建索..." else "测试并构建全量向量索引")
                                }
                            }
                        }
                    }
                }
            }

            // 5c. 设定防遗忘与分段容错压缩（M3 与长篇创作增强）
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "近端设定与时空锚点强化（默认关闭）",
                        subtitle = "开启后在贴近当前轮次的位置补充高相关已确认设定与故事时间锚点，降低长对话遗忘概率，且不破坏前缀缓存。",
                        icon = Icons.Default.BookmarkAdded,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enableSettingContinuityAnchor,
                            onCheckedChange = { enabled ->
                                enableSettingContinuityAnchor = enabled
                                saveAdvancedMemorySettings(newContinuityAnchor = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "长篇剧情块按需召回 M3（默认关闭）",
                        subtitle = "开启后星标伏笔与近期段落常驻前文，远古剧情块按当前场景自动召回并按原始时间顺序注入。",
                        icon = Icons.Default.AutoAwesomeMotion,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enablePlotChunkRecall,
                            onCheckedChange = { enabled ->
                                enablePlotChunkRecall = enabled
                                saveAdvancedMemorySettings(newPlotChunkRecall = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("上下文压缩敏感内容隔离策略", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "角色扮演/小说压缩遇敏感内容审核时，自动二分隔离问题句并保护已完成的全部批次进度。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ROLEPLAY_AUTO to "创作自动容错（推荐）",
                                com.aiassistant.utils.EchoSensitiveCompressionMode.ALWAYS to "所有对话均启用",
                                com.aiassistant.utils.EchoSensitiveCompressionMode.OFF to "严格模式（不降级）"
                            ).forEach { (mode, label) ->
                                val selected = sensitiveCompressionMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        sensitiveCompressionMode = mode
                                        saveAdvancedMemorySettings(newSensitiveMode = mode)
                                    },
                                    label = { Text(label) },
                                    colors = echoFilterChipColors(),
                                    border = echoFilterChipBorder(selected)
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "优先使用辅助模型执行上下文压缩",
                        subtitle = "若已在「辅助模型」中配置了更快速或限制更少的模型，开启后上下文分批压缩将优先使用该模型。",
                        icon = Icons.Default.Speed,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = useAuxiliaryModelForCompression,
                            onCheckedChange = { enabled ->
                                useAuxiliaryModelForCompression = enabled
                                saveAdvancedMemorySettings(newUseAuxCompression = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoShapeClick(SettingsInnerShape) { isMemoryTraceExpanded = !isMemoryTraceExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("记忆提取可观测日志与本地全文索引（FTS）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "已记录 ${memoryTraces.size} 条门控 / 提炼轨迹，可排查为何记忆被写入或跳过",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(if (isMemoryTraceExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }

                    AnimatedVisibility(visible = isMemoryTraceExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    enabled = !isRebuildingFts,
                                    onClick = {
                                        coroutineScope.launch {
                                            isRebuildingFts = true
                                            try {
                                                val count = withContext(Dispatchers.IO) {
                                                    repository.rebuildMemoryFtsIndex()
                                                }
                                                savedMessage = "本地 FTS 检索索引已重建（$count 条记忆）"
                                            } catch (e: kotlinx.coroutines.CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                savedMessage = "重建 FTS 索引失败：${e.message ?: "请重试"}"
                                            } finally {
                                                isRebuildingFts = false
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isRebuildingFts) "重建中…" else "重建 FTS 全文索引")
                                }
                                if (memoryTraces.isNotEmpty()) {
                                    TextButton(onClick = { com.aiassistant.utils.MemoryTraceRecorder.clear() }) {
                                        Text("清空轨迹")
                                    }
                                }
                            }
                            if (memoryTraces.isEmpty()) {
                                Text(
                                    "当前会话尚未产生记忆提取轨迹；正常聊天后将在此显示门控放行/跳过与 SmartAdd 仲裁结果。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                memoryTraces.take(15).forEach { entry ->
                                    Surface(
                                        shape = SettingsInnerShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "[${entry.stage}] ${entry.decision} · ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestamp))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5d. 宏引擎与双态正则清洗规则（普通对话与创作通用，默认关闭）
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    EchoSettingRow(
                        title = "统一宏变量替换（默认关闭）",
                        subtitle = "开启后激活 {{char}} / {{user}} / {{getvar}} 等环境变量与会话级宏状态替换（不含动态跳表时间戳，不伤缓存）。",
                        icon = Icons.Default.DataObject,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = macroEngineEnabled,
                            onCheckedChange = { enabled ->
                                macroEngineEnabled = enabled
                                persistSoulAndEngineSettings(newMacroEngineEnabled = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "双态正则清洗引擎（默认关闭）",
                        subtitle = "开启后可将 <status>/<ooc> 标签折叠成状态卡（不改原文），或按深度清洗发给模型的冗余内容。",
                        icon = Icons.Default.AutoAwesomeMotion,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = regexEngineEnabled,
                            onCheckedChange = { enabled ->
                                regexEngineEnabled = enabled
                                persistSoulAndEngineSettings(newRegexEngineEnabled = enabled)
                            }
                        )
                    }

                    AnimatedVisibility(visible = regexEngineEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .echoShapeClick(SettingsInnerShape) { isRegexRulesExpanded = !isRegexRulesExpanded }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "清洗规则列表（${allRegexRules.size} 条）",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { isAddingRegexRule = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = "新增规则", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(if (isRegexRulesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                                }
                            }

                            AnimatedVisibility(visible = isRegexRulesExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("一键载入常用模板：", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        com.aiassistant.utils.EchoRegexEngine.PRESET_TEMPLATES.forEach { preset ->
                                            AssistChip(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        repository.saveRegexRule(preset.copy(id = 0L))
                                                        savedMessage = "已载入规则「${preset.name}」"
                                                    }
                                                },
                                                label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    allRegexRules.forEach { rule ->
                                        Surface(
                                            shape = SettingsInnerShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                    val modeTag = buildList {
                                                        if (rule.visualOnly) add("仅展示")
                                                        if (rule.promptOnly) add("仅发送")
                                                        if (!rule.visualOnly && !rule.promptOnly) add("展示+发送")
                                                        if (rule.renderAsCard) add("折叠为卡")
                                                    }.joinToString(" · ")
                                                    Text(
                                                        "$modeTag · /${rule.pattern}/",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(onClick = { regexRuleToEdit = rule }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Default.Edit, contentDescription = "编辑", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = { coroutineScope.launch { repository.deleteRegexRule(rule) } },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "删除", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                }
                                                EchoSwitch(
                                                    checked = rule.isEnabled,
                                                    onCheckedChange = { en ->
                                                        coroutineScope.launch { repository.saveRegexRule(rule.copy(isEnabled = en)) }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }


            // 5e. 创作工作台增强功能开关（全部默认关闭，按需开启）
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("创作工作台细节优化开关（默认关闭）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "所有创作增强显示与自动上下文注入均由独立开关控制，默认关闭；关闭后保留已写数据，绝不强制注入。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "创作对话顶部快捷状态条（HUD）",
                        subtitle = "在创作输入框上方显示章节、导演便签、伏笔与 OOC 快捷胶囊；默认关闭。",
                        icon = Icons.Default.ViewCarousel,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = showStoryStudioHud,
                            onCheckedChange = { enabled ->
                                showStoryStudioHud = enabled
                                persistSoulAndEngineSettings(newShowStoryStudioHud = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "注入章节细纲、场景节拍与已完结章摘要",
                        subtitle = "开启后将当前写作章细纲/待写 Scene Beats 及前序完结章摘要自动注入上下文；默认关闭。",
                        icon = Icons.Default.FormatListNumbered,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enableChapterBeatInjection,
                            onCheckedChange = { enabled ->
                                enableChapterBeatInjection = enabled
                                persistSoulAndEngineSettings(newEnableChapterBeatInjection = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "注入待回收伏笔账本",
                        subtitle = "开启后将尚未回收的伏笔线索注入故事系统提示词；默认关闭。",
                        icon = Icons.Default.BookmarkBorder,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enableForeshadowingInjection,
                            onCheckedChange = { enabled ->
                                enableForeshadowingInjection = enabled
                                persistSoulAndEngineSettings(newEnableForeshadowingInjection = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "注入角色与世界书 Codex 演进档案",
                        subtitle = "开启后按当前章节与时间线自动附加角色卡与世界书词条的阶段变化补丁；默认关闭。",
                        icon = Icons.Default.Timeline,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enableCodexProgressionInjection,
                            onCheckedChange = { enabled ->
                                enableCodexProgressionInjection = enabled
                                persistSoulAndEngineSettings(newEnableCodexProgressionInjection = enabled)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    EchoSettingRow(
                        title = "注入样章文风 DNA 与创作优先级模式",
                        subtitle = "开启后将提炼的样章文风卡与文风/设定权重偏好注入故事系统提示词；默认关闭。",
                        icon = Icons.Default.Brush,
                        contentPaddingHorizontal = 0.dp
                    ) {
                        EchoSwitch(
                            checked = enableStyleDnaInjection,
                            onCheckedChange = { enabled ->
                                enableStyleDnaInjection = enabled
                                persistSoulAndEngineSettings(newEnableStyleDnaInjection = enabled)
                            }
                        )
                    }
                }
            }

            // 6. 世界书与设定库 (Lorebook)
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("世界书与设定库 (Lorebook)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "基于关键词自动唤醒设定或常驻注入世界观，普通对话与故事模式均可自由生效",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoShapeClick(SettingsInnerShape) { isWorldBooksExpanded = !isWorldBooksExpanded },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("世界书列表", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            EchoBadge(text = "${allWorldBooks.size} 本", type = EchoBadgeType.Primary)
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val sampleBook = WorldBook(
                                            name = "奇幻与机械纪元",
                                            description = "以太魔法与重工业机械神谕并存的世界观设定集",
                                            isEnabled = true,
                                            tags = "奇幻,机械,设定集"
                                        )
                                        val bookId = repository.insertWorldBook(sampleBook)
                                        if (bookId > 0L) {
                                            repository.insertWorldBookEntry(
                                                WorldBookEntry(
                                                    bookId = bookId,
                                                    name = "以太灵素",
                                                    keys = "以太, 灵素, 魔法, 施法",
                                                    content = "以太是构筑天地万物的灵性能量，过度抽取会导致现实空间裂隙与灵力枯竭。",
                                                    isEnabled = true,
                                                    isConstant = false,
                                                    priority = 20
                                                )
                                            )
                                            repository.insertWorldBookEntry(
                                                WorldBookEntry(
                                                    bookId = bookId,
                                                    name = "铁心重工神谕",
                                                    keys = "铁心, 机械, 齿轮, 蒸汽, 议会",
                                                    content = "掌控大陆重工科技的机械神殿，崇尚秩序与严酷法典，对野生法师保持警惕。",
                                                    isEnabled = true,
                                                    isConstant = false,
                                                    priority = 15
                                                )
                                            )
                                            repository.insertWorldBookEntry(
                                                WorldBookEntry(
                                                    bookId = bookId,
                                                    name = "世界基底铁律 (常驻)",
                                                    keys = "",
                                                    content = "大陆的一切能量转换严格遵循等价守恒，严禁任何形式的亡者逆转复活。",
                                                    isEnabled = true,
                                                    isConstant = true,
                                                    priority = 30
                                                )
                                            )
                                            savedMessage = "已成功载入示例世界书《奇幻与机械纪元》"
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("示例载入", style = MaterialTheme.typography.labelSmall)
                            }
                            com.aiassistant.ui.screens.roleplay.WorldBookImportButton(onImported = { isWorldBooksExpanded = true })
                            IconButton(onClick = { isAddingWorldBook = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "新建世界书", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { isWorldBooksExpanded = !isWorldBooksExpanded }, modifier = Modifier.size(32.dp)) {
                                Icon(if (isWorldBooksExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    AnimatedVisibility(visible = isWorldBooksExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = worldBookSearchQuery,
                                onValueChange = { worldBookSearchQuery = it },
                                placeholder = { Text("搜索世界书名称或标签...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (worldBookSearchQuery.isNotBlank()) {
                                        IconButton(onClick = { worldBookSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "清除", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(999.dp)
                            )

                            if (allWorldBooks.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = SettingsInnerShape,
                                    color = glass.control
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "暂无世界书设定\n点击右上角「示例载入」可一键生成《奇幻与机械纪元》，或点击「+」新建专属设定集。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    filteredWorldBooks.forEach { book ->
                                        WorldBookCardItem(
                                            book = book,
                                            onToggleEnabled = { enabled ->
                                                coroutineScope.launch {
                                                    repository.setWorldBookEnabled(book.id, enabled)
                                                }
                                            },
                                            onManageEntries = { selectedWorldBookForEntries = book },
                                            onEdit = { worldBookToEdit = book },
                                            onDelete = { worldBookToDelete = book }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. 提示词模板系统
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("提示词模板工作流", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "预设结构化指令与 {{变量}} 占位符，支持聊天输入框快速调用",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoShapeClick(SettingsInnerShape) { isTemplatesExpanded = !isTemplatesExpanded },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("模板库列表", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            EchoBadge(text = "${allTemplates.size} 个", type = EchoBadgeType.Primary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { isAddingTemplate = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "新建模板", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { isTemplatesExpanded = !isTemplatesExpanded }, modifier = Modifier.size(32.dp)) {
                                Icon(if (isTemplatesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    AnimatedVisibility(visible = isTemplatesExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = templateSearchQuery,
                                onValueChange = { templateSearchQuery = it },
                                placeholder = { Text("搜索模板名称或内容...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (templateSearchQuery.isNotBlank()) {
                                        IconButton(onClick = { templateSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "清除", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(999.dp)
                            )

                            if (filteredTemplates.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = SettingsInnerShape,
                                    color = glass.control
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "暂无匹配的提示词模板\n点击右上角「+」新建专属的高效生产力模板。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    filteredTemplates.forEach { tpl ->
                                        PromptTemplateItemCard(
                                            template = tpl,
                                            onEdit = { templateToEdit = tpl },
                                            onDelete = {
                                                coroutineScope.launch {
                                                    repository.deletePromptTemplate(tpl)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. 环境变量与安全密钥注入
            item {
                SettingsGlassCard(hazeState = hazeState) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DataObject,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("提示词环境变量注入", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "配置自定义环境变量（如 {{PROJECT_NAME}}），发送时自动解密并动态替换",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .echoShapeClick(SettingsInnerShape) { isEnvVarsExpanded = !isEnvVarsExpanded },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("环境变量列表", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            EchoBadge(text = "${allEnvVars.size} 个", type = EchoBadgeType.Info)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { isAddingEnvVar = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "添加变量", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { isEnvVarsExpanded = !isEnvVarsExpanded }, modifier = Modifier.size(32.dp)) {
                                Icon(if (isEnvVarsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    AnimatedVisibility(visible = isEnvVarsExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (allEnvVars.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = SettingsInnerShape,
                                    color = glass.control
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Code,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "暂无自定义环境变量\n点击右上角「添加变量」创建可动态替换的变量。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    allEnvVars.forEach { variable ->
                                        EnvironmentVariableItemCard(
                                            variable = variable,
                                            onEdit = { envVarToEdit = variable },
                                            onDelete = {
                                                coroutineScope.launch {
                                                    repository.deleteEnvironmentVariable(variable)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // 记忆编辑弹窗
    if (isAddingMemory || memoryToEdit != null) {
        MemoryEditDialog(
            hazeState = hazeState,
            memory = memoryToEdit,
            onDismiss = {
                isAddingMemory = false
                memoryToEdit = null
            },
            onConfirm = { _, _, _ -> },
            onConfirmWithMetadata = { content, _, keywords, category, importance, isPinned ->
                coroutineScope.launch {
                    val original = memoryToEdit
                    val target = original?.copy(
                        content = content.trim(),
                        scope = "user",
                        keywords = keywords.trim().ifBlank { null },
                        category = category,
                        importance = importance.coerceIn(1, 5),
                        isPinned = isPinned,
                        sourceMessageId = original.sourceMessageId.takeIf { original.content == content },
                        updatedAt = System.currentTimeMillis()
                    ) ?: MemoryItem(
                        content = content.trim(),
                        scope = "user",
                        keywords = keywords.trim().ifBlank { null },
                        category = category,
                        importance = importance.coerceIn(1, 5),
                        isPinned = isPinned
                    )
                    repository.saveMemory(target)
                    isAddingMemory = false
                    memoryToEdit = null
                    savedMessage = "全局长期记忆已保存"
                }
            }
        )
    }

    // 清空全局偏好确认弹窗（严格与对话专属偏好和记忆隔离，需求 3）
    if (showClearAllConfirm) {
        EchoGlassDialog(
            hazeState = hazeState,
            title = { Text("清空全局偏好记忆") },
            text = { Text("确定要清空全部跨会话全局偏好吗？此操作仅清除全局通用偏好，各对话内部的专属记忆与时间线设定将完全保留不受任何影响。") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.clearGlobalMemories()
                            showClearAllConfirm = false
                            savedMessage = "已清空跨会话全局偏好"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("取消")
                }
            },
            onDismissRequest = { showClearAllConfirm = false }
        )
    }

    // 提示词模板新建/编辑弹窗
    if (isAddingTemplate || templateToEdit != null) {
        PromptTemplateEditDialog(
            hazeState = hazeState,
            template = templateToEdit,
            onDismiss = {
                isAddingTemplate = false
                templateToEdit = null
            },
            onConfirm = { name, content, description, category ->
                coroutineScope.launch {
                    val target = templateToEdit?.copy(
                        name = name,
                        content = content,
                        description = description,
                        category = category,
                        updatedAt = System.currentTimeMillis()
                    ) ?: PromptTemplate(
                        name = name,
                        content = content,
                        description = description,
                        category = category
                    )
                    repository.savePromptTemplate(target)
                    isAddingTemplate = false
                    templateToEdit = null
                    savedMessage = "模板已保存"
                }
            }
        )
    }

    // 环境变量新建/编辑弹窗
    if (isAddingEnvVar || envVarToEdit != null) {
        EnvironmentVariableEditDialog(
            hazeState = hazeState,
            variable = envVarToEdit,
            onDismiss = {
                isAddingEnvVar = false
                envVarToEdit = null
            },
            onConfirm = { name, value, description ->
                coroutineScope.launch {
                    val target = envVarToEdit?.copy(
                        name = name,
                        value = value,
                        description = description,
                        updatedAt = System.currentTimeMillis()
                    ) ?: EnvironmentVariable(
                        name = name,
                        value = value,
                        description = description
                    )
                    repository.saveEnvironmentVariable(target)
                    isAddingEnvVar = false
                    envVarToEdit = null
                    savedMessage = "环境变量已保存"
                }
            }
        )
    }


    // 世界书新建/编辑弹窗
    if (isAddingWorldBook || worldBookToEdit != null) {
        WorldBookEditDialog(
            hazeState = hazeState,
            book = worldBookToEdit,
            onDismiss = {
                isAddingWorldBook = false
                worldBookToEdit = null
            },
            onConfirm = { name, description, tags ->
                coroutineScope.launch {
                    val target = worldBookToEdit?.copy(
                        name = name,
                        description = description,
                        tags = tags,
                        updatedAt = System.currentTimeMillis()
                    ) ?: WorldBook(
                        name = name,
                        description = description,
                        tags = tags
                    )
                    if (worldBookToEdit != null) {
                        repository.updateWorldBook(target)
                    } else {
                        repository.insertWorldBook(target)
                    }
                    isAddingWorldBook = false
                    worldBookToEdit = null
                    savedMessage = "世界书已保存"
                }
            }
        )
    }

    // 世界书删除确认弹窗
    worldBookToDelete?.let { book ->
        EchoGlassDialog(
            hazeState = hazeState,
            title = { Text("删除世界书") },
            text = { Text("确定要删除世界书《${book.name}》及其所有包含的词条设定吗？此操作不可撤销。") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteWorldBook(book.id)
                            worldBookToDelete = null
                            savedMessage = "已删除世界书《${book.name}》"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { worldBookToDelete = null }) {
                    Text("取消")
                }
            },
            onDismissRequest = { worldBookToDelete = null }
        )
    }

    // 世界书词条管理弹窗
    selectedWorldBookForEntries?.let { book ->
        WorldBookEntriesManageDialog(
            hazeState = hazeState,
            book = book,
            onDismiss = { selectedWorldBookForEntries = null },
            onAddEntry = { isAddingEntryForBookId = book.id },
            onEditEntry = { entryToEdit = it },
            onDeleteEntry = { entryToDelete = it }
        )
    }

    // 词条新建/编辑弹窗
    val currentBookIdForEntry = isAddingEntryForBookId ?: entryToEdit?.bookId
    if (currentBookIdForEntry != null && (isAddingEntryForBookId != null || entryToEdit != null)) {
        WorldBookEntryEditDialog(
            hazeState = hazeState,
            entry = entryToEdit,
            bookId = currentBookIdForEntry,
            onDismiss = {
                isAddingEntryForBookId = null
                entryToEdit = null
            },
            onConfirm = { _, _, _, _, _ -> },
            onConfirmFull = { fullEntry ->
                coroutineScope.launch {
                    if (entryToEdit != null) {
                        repository.updateWorldBookEntry(fullEntry)
                    } else {
                        repository.insertWorldBookEntry(fullEntry)
                    }
                    isAddingEntryForBookId = null
                    entryToEdit = null
                    savedMessage = "设定词条已保存"
                }
            }
        )
    }

    if (isAddingRegexRule || regexRuleToEdit != null) {
        RegexRuleEditDialog(
            hazeState = hazeState,
            rule = regexRuleToEdit,
            onDismiss = {
                isAddingRegexRule = false
                regexRuleToEdit = null
            },
            onSave = { updated ->
                coroutineScope.launch {
                    repository.saveRegexRule(updated)
                    isAddingRegexRule = false
                    regexRuleToEdit = null
                    savedMessage = "正则规则已保存"
                }
            }
        )
    }

    // 词条删除确认弹窗
    entryToDelete?.let { entry ->
        EchoGlassDialog(
            hazeState = hazeState,
            title = { Text("删除设定词条") },
            text = { Text("确定要删除词条【${entry.name}】吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteWorldBookEntry(entry.id)
                            entryToDelete = null
                            savedMessage = "已删除词条【${entry.name}】"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("取消")
                }
            },
            onDismissRequest = { entryToDelete = null }
        )
    }
}

@Composable
fun RegexRuleEditDialog(
    hazeState: dev.chrisbanes.haze.HazeState,
    rule: com.aiassistant.domain.model.RegexRuleEntity?,
    onDismiss: () -> Unit,
    onSave: (com.aiassistant.domain.model.RegexRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf(rule?.name.orEmpty()) }
    var pattern by remember { mutableStateOf(rule?.pattern.orEmpty()) }
    var replacement by remember { mutableStateOf(rule?.replacement.orEmpty()) }
    var visualOnly by remember { mutableStateOf(rule?.visualOnly ?: true) }
    var promptOnly by remember { mutableStateOf(rule?.promptOnly ?: false) }
    var collapseAsCard by remember { mutableStateOf(rule?.renderAsCard ?: false) }
    var cardTitle by remember { mutableStateOf(rule?.cardTitle ?: "折叠附注") }
    var minDepthText by remember { mutableStateOf((rule?.minDepth ?: 0).toString()) }
    var maxDepthText by remember { mutableStateOf(rule?.maxDepth?.toString().orEmpty()) }
    val regexError = remember(pattern) {
        if (pattern.isBlank()) null
        else runCatching { Regex(pattern) }.exceptionOrNull()?.message
    }

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        title = { Text(if (rule == null) "新增正则清洗规则" else "编辑正则清洗规则") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("规则名称") },
                    placeholder = { Text("例如：折叠角色状态栏") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SettingsInnerShape
                )
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("正则表达式（Kotlin / Java 语法）") },
                    placeholder = { Text("<status>([\\s\\S]*?)</status>") },
                    isError = regexError != null,
                    supportingText = regexError?.let { err -> { Text("正则语法错误：$err") } },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SettingsInnerShape
                )
                OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = { Text("替换为（留空表示移除）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = SettingsInnerShape
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = visualOnly,
                        onClick = { visualOnly = !visualOnly; if (visualOnly) promptOnly = false },
                        label = { Text("仅界面展示清洗", style = MaterialTheme.typography.labelSmall) },
                        colors = echoFilterChipColors(),
                        border = echoFilterChipBorder(visualOnly)
                    )
                    FilterChip(
                        selected = promptOnly,
                        onClick = { promptOnly = !promptOnly; if (promptOnly) visualOnly = false },
                        label = { Text("仅发给模型清洗", style = MaterialTheme.typography.labelSmall) },
                        colors = echoFilterChipColors(),
                        border = echoFilterChipBorder(promptOnly)
                    )
                    FilterChip(
                        selected = collapseAsCard,
                        onClick = { collapseAsCard = !collapseAsCard },
                        label = { Text("提取为折叠卡片", style = MaterialTheme.typography.labelSmall) },
                        colors = echoFilterChipColors(),
                        border = echoFilterChipBorder(collapseAsCard)
                    )
                }
                if (collapseAsCard) {
                    OutlinedTextField(
                        value = cardTitle,
                        onValueChange = { cardTitle = it },
                        label = { Text("折叠卡片标题") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SettingsInnerShape
                    )
                }
                if (!visualOnly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minDepthText,
                            onValueChange = { minDepthText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("最小深度(0=最新)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = SettingsInnerShape
                        )
                        OutlinedTextField(
                            value = maxDepthText,
                            onValueChange = { maxDepthText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("最大深度(空=不限)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = SettingsInnerShape
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && pattern.isNotBlank() && regexError == null,
                onClick = {
                    val base = rule ?: com.aiassistant.domain.model.RegexRuleEntity(
                        name = name.trim(),
                        pattern = pattern
                    )
                    onSave(
                        base.copy(
                            name = name.trim(),
                            pattern = pattern,
                            replacement = replacement,
                            visualOnly = visualOnly,
                            promptOnly = promptOnly,
                            renderAsCard = collapseAsCard,
                            cardTitle = cardTitle.trim().ifBlank { "折叠附注" },
                            minDepth = (minDepthText.toIntOrNull() ?: 0).coerceAtLeast(0),
                            maxDepth = maxDepthText.toIntOrNull()?.coerceAtLeast(0),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

