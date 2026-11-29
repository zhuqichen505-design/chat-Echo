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
import androidx.compose.foundation.selection.toggleable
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
import com.aiassistant.utils.MemoryTimelineBrowseHelper
import com.aiassistant.ui.components.EchoDialogSize
import com.aiassistant.utils.TimelineReconcileResult
import com.aiassistant.utils.TimelineEventItem
import com.aiassistant.utils.TimelineCategory
import com.aiassistant.utils.AtemporalSettingItem
import com.aiassistant.utils.TimelineReconcileCheckpoint
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
import com.aiassistant.ui.components.EchoSwitch
import com.aiassistant.ui.screens.roleplay.ConflictAction
import com.aiassistant.ui.theme.EchoTokens


@Composable
internal fun ChatSettingsSystemPromptSection(
    promptTextFieldValue: TextFieldValue,
    onPromptChange: (TextFieldValue) -> Unit,
    hasTemplates: Boolean,
    contentColor: Color,
    secondaryColor: Color,
    onChooseTemplate: () -> Unit,
    onSaveTemplate: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showPriorityTip by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showPriorityTip = !showPriorityTip },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "系统提示词优先级说明",
                        tint = if (showPriorityTip) MaterialTheme.colorScheme.primary else secondaryColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("系统提示词", style = MaterialTheme.typography.titleSmall, color = contentColor)
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                        contentDescription = if (isExpanded) "缩小输入框" else "放大输入框",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasTemplates) {
                    TextButton(
                        onClick = onChooseTemplate,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("模板", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (promptTextFieldValue.text.isNotBlank()) {
                    TextButton(
                        onClick = onSaveTemplate,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("存为模板", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPriorityTip,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "【优先级说明】若设置了当前对话的系统提示词，将 100% 覆盖全局系统提示词；若留空则自动继承全局系统提示词。",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor
                    )
                }
            }
        }
        OutlinedTextField(
            value = promptTextFieldValue,
            onValueChange = onPromptChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    min = if (isExpanded) 220.dp else 118.dp,
                    max = if (isExpanded) 360.dp else 160.dp
                ),
            placeholder = { Text("例如：你是一个专业、简洁、可靠的助手。") },
            maxLines = if (isExpanded) 16 else 8,
            shape = RoundedCornerShape(14.dp),
            colors = glassTextFieldColors(
                contentColor = contentColor,
                secondaryColor = secondaryColor,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
            )
        )
    }
}

@Composable
fun ChatSettingsSessionMemorySection(
    sessionMemories: List<MemoryItem>,
    contentColor: Color,
    secondaryColor: Color,
    enableSessionMemory: Boolean = true,
    onEnableSessionMemoryChange: (Boolean) -> Unit = {},
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    onAddMemory: (String) -> Unit,
    onUpdateMemory: (MemoryItem) -> Unit,
    onToggleMemory: (Long, Boolean) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearMemories: () -> Unit,
    /** 由对话设置弹窗持有，避免会话记忆刷新时折叠状态被重置。 */
    isExpanded: Boolean = true,
    onExpandedChange: (Boolean) -> Unit = {}
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showWorkbenchDialog by remember { mutableStateOf(false) }
    var memoryToEdit by remember { mutableStateOf<MemoryItem?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var addMemoryText by remember { mutableStateOf("") }
    var editMemoryText by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var statusFilter by remember { mutableStateOf(MemoryTimelineBrowseHelper.MemoryStatusFilter.ALL) }
    var sortOrder by remember { mutableStateOf(MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST) }

    val glass = echoGlassPalette()
    val primaryColor = MaterialTheme.colorScheme.primary

    // 彻底过滤掉时间线相关数据，专属记忆卡片仅保留世界观规则与角色常驻设定
    val displayMemories = remember(sessionMemories) {
        sessionMemories.filter {
            !it.content.startsWith("【当前故事时间】：") &&
            !it.content.startsWith("当前故事时间：") &&
            !TimelineMemoryHelper.isExplicitTimelineEvent(it.content)
        }
    }
    val categoryStats = remember(displayMemories) {
        MemoryTimelineBrowseHelper.extractDistinctSettingCategories(displayMemories)
    }
    val filteredMemories = remember(displayMemories, searchQuery, selectedCategory, statusFilter, sortOrder) {
        MemoryTimelineBrowseHelper.filterAndSortSessionMemories(
            items = displayMemories,
            query = searchQuery,
            categoryFilter = selectedCategory,
            statusFilter = statusFilter,
            sortOrder = sortOrder
        )
    }
    val activeCount = remember(displayMemories) { displayMemories.count { it.isEnabled } }
    val pinnedCount = remember(displayMemories) { displayMemories.count { it.isPinned } }
    val inlinePreviewLimit = 6

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = glass.control,
        border = BorderStroke(1.dp, glass.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onExpandedChange(!isExpanded) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("会话设定与规则", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor)
                        Text(
                            buildString {
                                append("${displayMemories.size} 条（已启用 $activeCount")
                                if (pinnedCount > 0) append(" · 置顶 $pinnedCount")
                                append("）· ${if (enableSessionMemory) "发送时附带" else "已停用"}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryColor,
                            maxLines = 2
                        )
                    }
                    Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "收起会话设定" else "展开会话设定", tint = primaryColor)
                }
                EchoSwitch(checked = enableSessionMemory, onCheckedChange = onEnableSessionMemoryChange)
            }

            if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (enableSessionMemory) "已生效：发送消息时附带设定，支持星标置顶与全文检索" else "已停用：发送消息时不附带设定",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = {
                            addMemoryText = ""
                            showAddDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        enabled = enableSessionMemory
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("添加", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    if (displayMemories.isNotEmpty()) {
                        TextButton(
                            onClick = { showWorkbenchDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("全屏管理", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        TextButton(
                            onClick = { showClearConfirmDialog = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            enabled = enableSessionMemory,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("清空", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }

            if (displayMemories.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                    border = BorderStroke(1.dp, glass.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "当前会话暂无自定义设定与规则",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor
                        )
                        OutlinedButton(
                            onClick = {
                                addMemoryText = ""
                                showAddDialog = true
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.6f)),
                            enabled = enableSessionMemory
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("添加第一条专属设定", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            } else {
                // 搜索框 + 排序切换
                EchoCompactSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "搜索设定关键词、分类或 #序号（空格分隔多词）",
                    contentColor = contentColor,
                    secondaryColor = secondaryColor,
                    matchBadge = if (searchQuery.isNotBlank() || selectedCategory != null || statusFilter != MemoryTimelineBrowseHelper.MemoryStatusFilter.ALL) {
                        "${filteredMemories.size}/${displayMemories.size}"
                    } else null
                )

                // 快速过滤条（排序 + 状态 + 动态分类）
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "sort_toggle") {
                        FilterChip(
                            selected = sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST,
                            onClick = {
                                sortOrder = if (sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST) {
                                    MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST
                                } else {
                                    MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text(sortOrder.label, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST),
                            elevation = echoFilterChipElevation()
                        )
                    }
                    if (pinnedCount > 0) {
                        val sel = statusFilter == MemoryTimelineBrowseHelper.MemoryStatusFilter.PINNED
                        item(key = "status_pinned") {
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    statusFilter = if (sel) MemoryTimelineBrowseHelper.MemoryStatusFilter.ALL
                                    else MemoryTimelineBrowseHelper.MemoryStatusFilter.PINNED
                                },
                                label = { Text("已置顶 ($pinnedCount)", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(sel),
                                elevation = echoFilterChipElevation()
                            )
                        }
                    }
                    if (categoryStats.size > 1) {
                        items(categoryStats, key = { "cat_${it.first}" }) { (catName, count) ->
                            val sel = selectedCategory == catName
                            FilterChip(
                                selected = sel,
                                onClick = { selectedCategory = if (sel) null else catName },
                                label = { Text("$catName ($count)", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(sel),
                                elevation = echoFilterChipElevation()
                            )
                        }
                    }
                }

                if (filteredMemories.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, glass.outline.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("未找到匹配的设定条目", style = MaterialTheme.typography.bodySmall, color = secondaryColor)
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = null
                                    statusFilter = MemoryTimelineBrowseHelper.MemoryStatusFilter.ALL
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("重置筛选", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else {
                    val previewItems = filteredMemories.take(inlinePreviewLimit)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        previewItems.forEachIndexed { idx, memory ->
                            SessionMemoryCardItem(
                                indexNumber = idx + 1,
                                memory = memory,
                                searchQuery = searchQuery,
                                enableSessionMemory = enableSessionMemory,
                                contentColor = contentColor,
                                secondaryColor = secondaryColor,
                                onTogglePin = {
                                    onUpdateMemory(memory.copy(isPinned = !memory.isPinned, updatedAt = System.currentTimeMillis()))
                                },
                                onToggleEnabled = { onToggleMemory(memory.id, it) },
                                onEdit = {
                                    memoryToEdit = memory
                                    editMemoryText = memory.content
                                },
                                onDelete = { onDeleteMemory(memory.id) }
                            )
                        }
                    }

                    if (filteredMemories.size > inlinePreviewLimit) {
                        OutlinedButton(
                            onClick = { showWorkbenchDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "展开全屏设定工作台（查看全部 ${filteredMemories.size} 条 · 支持快速检索定位）",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            }
        }
    }

    // 全屏虚拟化会话设定工作台（数百条设定依然丝滑检索与定位）
    if (showWorkbenchDialog) {
        SessionMemoryWorkbenchDialog(
            memories = displayMemories,
            enableSessionMemory = enableSessionMemory,
            contentColor = contentColor,
            secondaryColor = secondaryColor,
            hazeState = hazeState,
            initialQuery = searchQuery,
            initialCategory = selectedCategory,
            initialStatus = statusFilter,
            initialSort = sortOrder,
            onDismiss = { showWorkbenchDialog = false },
            onAddRequest = {
                addMemoryText = ""
                showAddDialog = true
            },
            onTogglePin = { mem ->
                onUpdateMemory(mem.copy(isPinned = !mem.isPinned, updatedAt = System.currentTimeMillis()))
            },
            onToggleEnabled = onToggleMemory,
            onEdit = { mem ->
                memoryToEdit = mem
                editMemoryText = mem.content
            },
            onDelete = onDeleteMemory
        )
    }

    // 添加设定弹窗
    if (showAddDialog) {
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { showAddDialog = false },
            modifier = Modifier,
            title = {
                Text("添加会话专属设定与规则", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "例如：主角对冰系法术有天然抗性；所有回答保持克制冷峻风格。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = addMemoryText,
                        onValueChange = { addMemoryText = it },
                        placeholder = { Text("输入此会话的专属设定或约束...", style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp, max = 140.dp),
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showAddDialog = false }) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (addMemoryText.isNotBlank()) {
                                onAddMemory(addMemoryText.trim())
                                showAddDialog = false
                            }
                        },
                        enabled = addMemoryText.isNotBlank()
                    ) {
                        Text("保存")
                    }
                }
            }
        )
    }

    // 编辑设定弹窗
    memoryToEdit?.let { memory ->
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { memoryToEdit = null },
            modifier = Modifier,
            title = {
                Text("编辑会话专属设定与规则", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            content = {
                OutlinedTextField(
                    value = editMemoryText,
                    onValueChange = { editMemoryText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp, max = 140.dp),
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { memoryToEdit = null }) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (editMemoryText.isNotBlank()) {
                                onUpdateMemory(memory.copy(content = editMemoryText.trim()))
                                memoryToEdit = null
                            }
                        },
                        enabled = editMemoryText.isNotBlank()
                    ) {
                        Text("更新")
                    }
                }
            }
        )
    }

    // 清空设定确认弹窗
    if (showClearConfirmDialog) {
        EchoGlassDialog(
            hazeState = hazeState,
            onDismissRequest = { showClearConfirmDialog = false },
            modifier = Modifier,
            title = {
                Text("清空本会话设定", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            content = {
                Text("确定要清空当前会话的所有专属设定与规则吗？（时间线数据不受影响）", style = MaterialTheme.typography.bodyMedium)
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showClearConfirmDialog = false }) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onClearMemories()
                            showClearConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("确认清空")
                    }
                }
            }
        )
    }
}

@Composable
private fun SessionMemoryCardItem(
    indexNumber: Int,
    memory: MemoryItem,
    searchQuery: String,
    enableSessionMemory: Boolean,
    contentColor: Color,
    secondaryColor: Color,
    onTogglePin: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = echoGlassPalette()
    val primary = MaterialTheme.colorScheme.primary
    val parsed = remember(memory.content, memory.category) {
        MemoryTimelineBrowseHelper.parseSettingDisplay(memory.content, memory.category)
    }
    var expandedBody by remember(memory.id) { mutableStateOf(false) }
    val isActive = memory.isEnabled && enableSessionMemory
    val highlightedBody = rememberHighlightedText(parsed.body, searchQuery)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expandedBody = !expandedBody },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isActive) 0.46f else 0.22f),
        border = BorderStroke(
            width = if (memory.isPinned) 1.2.dp else 1.dp,
            color = if (memory.isPinned) primary.copy(alpha = 0.48f) else glass.outline.copy(alpha = if (isActive) 0.52f else 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = primary.copy(alpha = if (memory.isPinned) 0.22f else 0.12f)
                ) {
                    Text(
                        text = "#$indexNumber",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = parsed.categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (!memory.isEnabled) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "已停用",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onTogglePin,
                    enabled = enableSessionMemory,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (memory.isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (memory.isPinned) "取消置顶" else "置顶核心设定",
                        modifier = Modifier.size(16.dp),
                        tint = if (memory.isPinned) primary else secondaryColor
                    )
                }
                IconButton(
                    onClick = onEdit,
                    enabled = enableSessionMemory,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "编辑",
                        modifier = Modifier.size(14.dp),
                        tint = secondaryColor
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "删除",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.82f)
                    )
                }
                EchoSwitch(
                    checked = isActive,
                    onCheckedChange = onToggleEnabled,
                    enabled = enableSessionMemory
                )
            }

            Text(
                text = highlightedBody,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = if (isActive) contentColor else secondaryColor,
                maxLines = if (expandedBody) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (parsed.body.length > 96) {
                Text(
                    text = if (expandedBody) "点击收起" else "点击展开全文",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun SessionMemoryWorkbenchDialog(
    memories: List<MemoryItem>,
    enableSessionMemory: Boolean,
    contentColor: Color,
    secondaryColor: Color,
    hazeState: dev.chrisbanes.haze.HazeState?,
    initialQuery: String,
    initialCategory: String?,
    initialStatus: MemoryTimelineBrowseHelper.MemoryStatusFilter,
    initialSort: MemoryTimelineBrowseHelper.BrowseSortOrder,
    onDismiss: () -> Unit,
    onAddRequest: () -> Unit,
    onTogglePin: (MemoryItem) -> Unit,
    onToggleEnabled: (Long, Boolean) -> Unit,
    onEdit: (MemoryItem) -> Unit,
    onDelete: (Long) -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember { mutableStateOf(initialCategory) }
    var status by remember { mutableStateOf(initialStatus) }
    var sortOrder by remember { mutableStateOf(initialSort) }

    val categoryStats = remember(memories) {
        MemoryTimelineBrowseHelper.extractDistinctSettingCategories(memories)
    }
    val filtered = remember(memories, query, category, status, sortOrder) {
        MemoryTimelineBrowseHelper.filterAndSortSessionMemories(
            items = memories,
            query = query,
            categoryFilter = category,
            statusFilter = status,
            sortOrder = sortOrder
        )
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val controlsVisible = rememberLazyListControlsVisible(listState)
    val primary = MaterialTheme.colorScheme.primary

    EchoGlassDialog(
        hazeState = hazeState,
        onDismissRequest = onDismiss,
        size = EchoDialogSize.Expanded,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "会话设定与规则工作台",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "匹配 ${filtered.size} / 共 ${memories.size} 条 · 已启用 ${memories.count { it.isEnabled }} · 已置顶 ${memories.count { it.isPinned }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor
                    )
                }
                FilledTonalButton(
                    onClick = onAddRequest,
                    enabled = enableSessionMemory,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("新增", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EchoCompactSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索设定内容、分类、关键词或 #序号...",
                    contentColor = contentColor,
                    secondaryColor = secondaryColor,
                    matchBadge = "${filtered.size}/${memories.size}"
                )

                // 状态筛选 + 排序 + 快捷跳转顶部/底部
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(MemoryTimelineBrowseHelper.MemoryStatusFilter.entries) { filter ->
                        val sel = status == filter
                        FilterChip(
                            selected = sel,
                            onClick = { status = filter },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(sel),
                            elevation = echoFilterChipElevation()
                        )
                    }
                    item(key = "wb_sort") {
                        FilterChip(
                            selected = sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST,
                            onClick = {
                                sortOrder = if (sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST) {
                                    MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST
                                } else {
                                    MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text(sortOrder.label, style = MaterialTheme.typography.labelSmall) },
                            colors = echoFilterChipColors(),
                            border = echoFilterChipBorder(sortOrder == MemoryTimelineBrowseHelper.BrowseSortOrder.OLDEST_FIRST),
                            elevation = echoFilterChipElevation()
                        )
                    }
                }

                // 分类筛选胶囊行
                if (categoryStats.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "cat_all") {
                            val sel = category == null
                            FilterChip(
                                selected = sel,
                                onClick = { category = null },
                                label = { Text("全部分类", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(sel),
                                elevation = echoFilterChipElevation()
                            )
                        }
                        items(categoryStats, key = { "wb_cat_${it.first}" }) { (catName, count) ->
                            val sel = category == catName
                            FilterChip(
                                selected = sel,
                                onClick = { category = if (sel) null else catName },
                                label = { Text("$catName ($count)", style = MaterialTheme.typography.labelSmall) },
                                colors = echoFilterChipColors(),
                                border = echoFilterChipBorder(sel),
                                elevation = echoFilterChipElevation()
                            )
                        }
                    }
                }

                if (filtered.size > 8) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "右侧可拖动滚动条快速浏览",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("跳至顶部", style = MaterialTheme.typography.labelSmall, color = primary)
                            }
                            TextButton(
                                onClick = { scope.launch { listState.animateScrollToItem((filtered.lastIndex).coerceAtLeast(0)) } },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("跳至底部", style = MaterialTheme.typography.labelSmall, color = primary)
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("没有符合当前筛选条件的设定", style = MaterialTheme.typography.bodySmall, color = secondaryColor)
                            OutlinedButton(onClick = {
                                query = ""
                                category = null
                                status = MemoryTimelineBrowseHelper.MemoryStatusFilter.ALL
                            }) {
                                Text("清空筛选条件", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(end = 10.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(filtered, key = { _, item -> item.id }) { idx, memory ->
                                SessionMemoryCardItem(
                                    indexNumber = idx + 1,
                                    memory = memory,
                                    searchQuery = query,
                                    enableSessionMemory = enableSessionMemory,
                                    contentColor = contentColor,
                                    secondaryColor = secondaryColor,
                                    onTogglePin = { onTogglePin(memory) },
                                    onToggleEnabled = { onToggleEnabled(memory.id, it) },
                                    onEdit = { onEdit(memory) },
                                    onDelete = { onDelete(memory.id) }
                                )
                            }
                        }
                        TransientLazyListScrollbar(
                            listState = listState,
                            visible = controlsVisible.value,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }
        },
        buttons = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = onDismiss) { Text("完成") }
            }
        }
    )
}

@Composable
internal fun ChatSettingsWorldBookAndExternalMemorySection(
    enableExternalMemory: Boolean,
    onEnableExternalMemoryChange: (Boolean) -> Unit,
    enableWorldBook: Boolean,
    onEnableWorldBookChange: (Boolean) -> Unit,
    activeWorldBookIds: String?,
    onActiveWorldBookIdsChange: (String?) -> Unit,
    contentColor: Color,
    secondaryColor: Color,
    hazeState: dev.chrisbanes.haze.HazeState? = null
) {
    val booksFlow = remember { AiAssistantApp.instance.repository.getAllWorldBooks() }
    val worldBooks by booksFlow.collectAsState(initial = emptyList())
    val useAllEnabledBooks = activeWorldBookIds == null
    val selectedBookIds = remember(activeWorldBookIds) {
        activeWorldBookIds.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "跨会话记忆与世界书 (Lorebook)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            // 跨会话长期记忆
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "跨会话长期记忆",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = contentColor
                    )
                    Text(
                        text = "跨会话的全局偏好与用户画像，按输入意图和关键词动态检索注入，角色扮演默认严格隔离",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor
                    )
                }
                EchoSwitch(
                    checked = enableExternalMemory,
                    onCheckedChange = onEnableExternalMemoryChange
                )
            }

            // 世界书设定
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "世界书设定 (Lorebook)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = contentColor
                    )
                    Text(
                        text = "根据关键词动态唤醒世界观设定与专有名词知识，可在系统设置中管理词条",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor
                    )
                }
                EchoSwitch(
                    checked = enableWorldBook,
                    onCheckedChange = onEnableWorldBookChange
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = useAllEnabledBooks,
                    onClick = { onActiveWorldBookIdsChange(null) },
                    enabled = enableWorldBook,
                    label = { Text("全部已启用") },
                    colors = echoFilterChipColors(),
                    border = echoFilterChipBorder(useAllEnabledBooks),
                    elevation = echoFilterChipElevation()
                )
                FilterChip(
                    selected = !useAllEnabledBooks,
                    onClick = { if (useAllEnabledBooks) onActiveWorldBookIdsChange("") },
                    enabled = enableWorldBook,
                    label = { Text("仅选中") },
                    colors = echoFilterChipColors(),
                    border = echoFilterChipBorder(!useAllEnabledBooks),
                    elevation = echoFilterChipElevation()
                )
            }
            Text(
                text = when {
                    !enableWorldBook -> "世界书已关闭，保留书目选择。"
                    useAllEnabledBooks -> "使用所有已启用书目；之后导入并启用的书目也会参与。"
                    selectedBookIds.isEmpty() -> "尚未选择书目，此会话不会注入世界书。"
                    else -> "仅使用选中的已启用书目；停用书不会参与。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor
            )
            if (worldBooks.isEmpty()) {
                Text("暂无世界书，可先在系统设置中创建或导入。", style = MaterialTheme.typography.bodySmall, color = secondaryColor)
            } else {
                worldBooks.forEach { book ->
                    val checked = if (useAllEnabledBooks) book.isEnabled else book.id in selectedBookIds
                    val canChange = enableWorldBook && !useAllEnabledBooks && (book.isEnabled || checked)
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .toggleable(value = checked, enabled = canChange, role = Role.Checkbox) { selected ->
                                val updated = if (selected) selectedBookIds + book.id else selectedBookIds - book.id
                                onActiveWorldBookIdsChange(updated.sorted().joinToString(","))
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, enabled = canChange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(book.name, style = MaterialTheme.typography.bodyMedium,
                                color = if (book.isEnabled && enableWorldBook) contentColor else secondaryColor)
                            if (!book.isEnabled) {
                                Text("已停用，绑定不会生效", style = MaterialTheme.typography.labelSmall, color = secondaryColor)
                            }
                        }
                    }
                }
            }
            Text(
                "选中书目不代表整本发送：常驻词条直接参与，其他词条按关键词与触发条件匹配，并受预算限制。",
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor
            )
        }
    }
}

@Composable
internal fun glassTextFieldColors(
    contentColor: Color,
    secondaryColor: Color,
    containerColor: Color
) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = contentColor,
    unfocusedTextColor = contentColor,
    focusedContainerColor = containerColor,
    unfocusedContainerColor = containerColor,
    disabledContainerColor = containerColor,
    cursorColor = contentColor,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = secondaryColor,
    focusedPlaceholderColor = secondaryColor,
    unfocusedPlaceholderColor = secondaryColor,
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
    unfocusedBorderColor = secondaryColor.copy(alpha = 0.28f)
)

