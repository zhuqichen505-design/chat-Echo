@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.aiassistant.ui.screens.chat

import android.net.Uri
import android.graphics.BitmapFactory
import com.aiassistant.ui.theme.EchoThinkingColors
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
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.aiassistant.ui.components.EchoNativeTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.Dp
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
import com.aiassistant.ui.components.EchoCompactUnifiedDropdownSelector
import com.aiassistant.ui.components.EchoGlassDialog
import com.aiassistant.ui.components.EchoModelMark
import com.aiassistant.ui.components.EchoModelMarkState
import com.aiassistant.ui.components.EchoSelectionIndicator
import com.aiassistant.ui.components.EchoGlassDropdownMenu
import com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow
import com.aiassistant.ui.components.EchoGlassControlShape
import com.aiassistant.ui.components.EchoGlassIconButtonShape
import com.aiassistant.ui.components.EchoGlassInputShape
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.echoThemeHardShadow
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
import com.aiassistant.ui.theme.EchoThemeStyle
import com.aiassistant.ui.theme.LocalEchoThemeStyle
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
import com.aiassistant.ui.screens.roleplay.ConflictAction
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.utils.EchoModelMarkStyle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue


internal val ChatInputBarTopPadding = 6.dp
internal val ChatInputBarBottomPadding = 16.dp

@Composable
fun ChatInputBar(
    hazeState: dev.chrisbanes.haze.HazeState,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    quotedText: String? = null,
    onClearQuote: () -> Unit = {},
    isGenerating: Boolean,
    onStopGeneration: () -> Unit,
    attachments: List<Attachment>,
    onRemoveAttachment: (Attachment) -> Unit,
    onPreviewAttachment: (Attachment) -> Unit = {},
    isProcessingAttachments: Boolean,
    attachmentStatus: String?,
    onPickFile: () -> Unit,
    onPickImage: () -> Unit,
    onOcrImages: () -> Unit,
    enableWebSearch: Boolean,
    onWebSearchChange: (Boolean) -> Unit,
    enableThinking: Boolean = true,
    thinkingEffort: String = "medium",
    onThinkingChange: (Boolean, String) -> Unit = { _, _ -> },
    showThinkingPopover: Boolean = false,
    onThinkingPopoverChange: (Boolean) -> Unit = {},
    isRoleplay: Boolean = false,
    onPlotActionClick: () -> Unit = {},
    readableBackdrop: Color = Color.Unspecified,
    modelName: String = "",
    apiType: String = "openai",
    reasoningCapability: com.aiassistant.domain.model.ReasoningCapabilityEvidence? = null,
    isBarsHidden: Boolean = false,
    onBarsHiddenChange: (Boolean) -> Unit = {},
    horizontalInset: Dp = 12.dp,
) {
    var showToolMenu by remember { mutableStateOf(false) }
    // 单一高度状态：是否“展开”只是高度的派生值，避免两个状态不同步。
    var customInputHeightDp by remember { mutableStateOf<Float?>(null) }
    val isInputExpanded = (customInputHeightDp ?: 0f) > 60f
    val density = LocalDensity.current
    val reasoningPolicy = com.aiassistant.domain.model.ReasoningControls.policy(modelName, reasoningCapability)
    val thinkingActive = reasoningCapability?.supportsThinking != false && (enableThinking || reasoningPolicy.alwaysThinking)
    val hasIntensityChoice = com.aiassistant.domain.model.ReasoningControls.hasIntensityChoice(modelName, apiType, reasoningCapability)
    // v2.7.4 需求 4：发送后清除输入框焦点（软键盘随之收起）
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val inputFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val inputKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    // v2.7.4 需求 2：TextFieldValue 承载选区/焦点/布局以支持自绘光标；对外仍保持 String API，
    // 声明在 AnimatedContent 之外，输入栏隐藏/恢复切换不丢内部状态
    // 草稿恢复时把光标放到末尾，避免输入从开头插入、看起来像“输入的文字没有显示”。
    var inputFieldValue by remember {
        mutableStateOf(TextFieldValue(inputText, selection = androidx.compose.ui.text.TextRange(inputText.length)))
    }
    var inputFocused by remember { mutableStateOf(false) }
    val (keyboardRequest, requestKeyboard) = com.aiassistant.ui.components.rememberEditorKeyboardRequest(
        inputFocusRequester, isFocused = { inputFocused }, active = !isBarsHidden
    )
    val latestRequestKeyboard by rememberUpdatedState(requestKeyboard)
    // 手柄点击同样要取“点击前”的输入法可见性；组合快照会滞后，这里读实时窗口 Insets。
    val inputView = androidx.compose.ui.platform.LocalView.current
    val latestImeVisible by rememberUpdatedState(WindowInsets.isImeVisible)
    fun imeVisibleNow(): Boolean =
        com.aiassistant.ui.components.isImeVisibleNow(inputView, latestImeVisible)
    LaunchedEffect(isBarsHidden) {
        if (isBarsHidden) {
            keyboardRequest.cancel()
            focusManager.clearFocus(force = true)
            inputKeyboard?.hide()
            customInputHeightDp = null
        }
    }
    val inputAcknowledgements = remember { com.aiassistant.ui.components.EditorTextAcknowledgements(inputText) }
    // Reconcile before rendering, never from a delayed effect that can race an IME edit.
    // Parent echoes preserve selection/composition; actual external replacements land at the end.
    if (inputAcknowledgements.isReplacement(inputText)) {
        inputFieldValue = com.aiassistant.ui.components.reconcileEditorText(inputFieldValue, inputText)
    }
    // v2.7.8 需求 1：软键盘收起即回到最小高度（与失焦重置双保险）——
    // 部分机型按返回键收起键盘时焦点可能仍留在输入框，仅靠失焦重置无法覆盖
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (!imeVisible) {
            customInputHeightDp = null
        }
    }
    val effectiveMinHeight = customInputHeightDp?.dp ?: 42.dp
    val effectiveMaxHeight = if (customInputHeightDp != null) 360.dp else 112.dp
    val inputShape = EchoGlassInputShape
    val resolvedReadableBackdrop = readableBackdrop.takeOrElse {
        MaterialTheme.colorScheme.background
    }
    val glass = echoGlassPalette()
    val inputTint = glass.input
    val inputTextColor = readableTextColorFor(
        background = inputTint,
        fallbackSurface = resolvedReadableBackdrop
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(
                start = horizontalInset,
                top = ChatInputBarTopPadding,
                end = horizontalInset,
                bottom = ChatInputBarBottomPadding
            )
    ) {
        // 先保证输入区高度；思考卡片在剩余空间内自然收缩，紧贴输入框上方。
        if (showThinkingPopover && hasIntensityChoice && !isBarsHidden) {
            ReasoningEffortPopupCard(
                modifier = Modifier.weight(1f, fill = false),
                enableThinking = enableThinking,
                thinkingEffort = thinkingEffort,
                modelName = modelName,
                apiType = apiType,
                reasoningCapability = reasoningCapability,
                onEffortSelected = { enabled, effort ->
                    onThinkingChange(enabled, effort)
                },
                onClose = { onThinkingPopoverChange(false) }
            )
        }

        AnimatedContent(
            targetState = isBarsHidden,
            transitionSpec = {
                // 局部变量先求值，规避 K2 对表达式内显式泛型的解析歧义
                val enterSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Duration.standard)
                val exitSpec = com.aiassistant.ui.theme.EchoMotion.tweenSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                (fadeIn(enterSpec) + scaleIn(initialScale = 0.8f, transformOrigin = TransformOrigin(1f, 1f), animationSpec = enterSpec))
                    .togetherWith(fadeOut(exitSpec) + scaleOut(targetScale = 0.8f, transformOrigin = TransformOrigin(1f, 1f), animationSpec = exitSpec))
            },
            label = "inputBarHiddenAnim"
        ) { hidden ->
            if (hidden) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp, bottom = 4.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    val bottomPulseTransition = rememberInfiniteTransition(label = "bottomPulse")
                    val bottomPulseScale by bottomPulseTransition.animateFloat(
                        initialValue = 1.0f,
                        targetValue = 1.15f,
                        animationSpec = com.aiassistant.ui.theme.EchoMotion.reverseCycleSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Cycle.pulse),
                        label = "bottomPulseScale"
                    )
                    val bottomPulseAlpha by bottomPulseTransition.animateFloat(
                        initialValue = 0.55f,
                        targetValue = 0.15f,
                        animationSpec = com.aiassistant.ui.theme.EchoMotion.reverseCycleSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Cycle.pulse),
                        label = "bottomPulseAlpha"
                    )
                    val bottomHaloColor = if (isGenerating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    val bottomSurfaceBorderColor = if (isGenerating) MaterialTheme.colorScheme.error.copy(alpha = 0.85f) else glass.outlineSelected
                    val restoreBtnShape = EchoGlassIconButtonShape
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val strokeWidth = 1.2.dp.toPx()
                            val outline = restoreBtnShape.createOutline(size, layoutDirection, this)
                            withTransform({
                                scale(bottomPulseScale, bottomPulseScale, pivot = center)
                            }) {
                                drawOutline(
                                    outline = outline,
                                    color = bottomHaloColor.copy(alpha = bottomPulseAlpha),
                                    style = Stroke(width = strokeWidth)
                                )
                            }
                        }
                        Surface(
                            onClick = { onBarsHiddenChange(false) },
                            shape = restoreBtnShape,
                            color = if (isGenerating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            contentColor = if (isGenerating) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                            border = BorderStroke(if (LocalEchoThemeStyle.current.strongOutline) 1.6.dp else 1.2.dp, bottomSurfaceBorderColor),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (isGenerating) Icons.Default.Stop else Icons.Default.ArrowUpward,
                                    contentDescription = "取消隐藏并恢复输入栏",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .echoHazePanel(
                            hazeState = hazeState,
                            shape = inputShape,
                            tint = inputTint,
                            blurRadius = 16.dp,
                            highlightAlpha = 0.025f,
                            showOrnament = false
                    ),
                    shape = inputShape,
                    color = Color.Transparent,
                    contentColor = inputTextColor,
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (attachments.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            items(attachments) { attachment ->
                                AttachmentPreview(
                                    attachment = attachment,
                                    onRemove = { onRemoveAttachment(attachment) },
                                    onClick = { onPreviewAttachment(attachment) },
                                    readableBackdrop = resolvedReadableBackdrop
                                )
                            }
                        }
                    }

                    if (!quotedText.isNullOrBlank()) {
                        QuotedTextPreviewCard(
                            quotedText = quotedText,
                            onClear = onClearQuote,
                            textColor = inputTextColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    EchoNativeTextField(
                        focusRequester = inputFocusRequester,
                        value = inputFieldValue,
                        onValueChange = {
                            inputFieldValue = it
                            inputAcknowledgements.published(it.text)
                            onInputChange(it.text)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                min = effectiveMinHeight,
                                max = effectiveMaxHeight
                            )
                            .background(Color.Transparent)
                            .onFocusChanged {
                                inputFocused = it.isFocused
                                // v2.7.8 需求 1：输入框高度只在聚焦编辑期间允许（拖拽手柄）改变——
                                // 失焦（键盘收起/点击其他区域/发送）即回到最小高度，
                                // 任何来源造成的非最小状态都不会跨编辑会话残留
                                if (!it.isFocused) {
                                    customInputHeightDp = null
                                }
                            },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = inputTextColor,
                            background = Color.Transparent
                        ),
                        // Native cursor shares the field's scrolling, bidi and IME coordinates.
                        cursorBrush = SolidColor(inputTextColor),
                        lineLimits = TextFieldLineLimits.MultiLine(
                            maxHeightInLines = if (isInputExpanded) 15 else 5
                        ),
                        decorator = TextFieldDecorator { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = effectiveMinHeight)
                                    .background(Color.Transparent)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                if (inputFieldValue.text.isBlank()) {
                                    Text(
                                        text = if (isRoleplay) "输入剧情提示、行动或指令..." else "给 Echo 发送消息",
                                        color = inputTextColor.copy(alpha = 0.62f),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                // v2.7.4 需求 3：移除右侧 28dp 附加空距（原先左右留白 4dp/32dp 不对称），
                                // 文字区左右留白统一为 4dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                ) {
                                    innerTextField()
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. 深度思考 按钮（排在第1位，点击向上展开档位弹窗）
                            item {
                                val selection = com.aiassistant.domain.model.ReasoningControls.selected(modelName, apiType, thinkingActive, thinkingEffort, reasoningCapability)
                                val effortText = when {
                                    selection.value == "default" -> "Default"
                                    selection.value.startsWith("budget:") -> selection.value.removePrefix("budget:")
                                    else -> selection.label
                                }
                                val effortAccentColor = when {
                                    !thinkingActive -> glass.outline
                                    thinkingEffort.equals("low", true) || thinkingEffort.equals("fast", true) -> EchoThinkingColors.low // 柔和纯正天蓝
                                    thinkingEffort.equals("medium", true) || thinkingEffort.equals("balanced", true) -> EchoThinkingColors.medium // 蔚蓝
                                    thinkingEffort.equals("high", true) || thinkingEffort.equals("deep", true) -> EchoThinkingColors.high // 深海蓝
                                    thinkingEffort.equals("ultra", true) || thinkingEffort.equals("max", true) -> EchoThinkingColors.maxAccent // 靛青紫蓝
                                    else -> EchoThinkingColors.medium
                                }
                                InputPillButton(
                                    text = effortText,
                                    icon = null,
                                    trailingIcon = if (hasIntensityChoice) Icons.Default.ExpandLess else null,
                                    matchSearchSize = true,
                                    selected = thinkingActive,
                                    onClick = {
                                        if (hasIntensityChoice) onThinkingPopoverChange(!showThinkingPopover)
                                        else if (com.aiassistant.domain.model.ReasoningControls.canToggle(modelName, apiType, reasoningCapability)) onThinkingChange(!thinkingActive, thinkingEffort)
                                    },
                                    containerColor = if (thinkingActive) {
                                        effortAccentColor.copy(alpha = 0.16f)
                                    } else {
                                        glass.control
                                    },
                                    contentColor = if (thinkingActive) {
                                        effortAccentColor
                                    } else {
                                        inputTextColor
                                    },
                                    borderColor = if (thinkingActive) {
                                        effortAccentColor.copy(alpha = 0.65f)
                                    } else {
                                        glass.outline
                                    }
                                )
                            }

                        // 2. 故事模式：剧情操作；非故事模式：智能搜索
                        if (isRoleplay) {
                            item {
                                InputPillButton(
                                    text = "剧情操作",
                                    icon = Icons.AutoMirrored.Filled.AltRoute,
                                    selected = false,
                                    onClick = onPlotActionClick,
                                    containerColor = glass.control,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    borderColor = glass.outline
                                )
                            }
                        } else {
                            item {
                                InputPillButton(
                                    text = "智能搜索",
                                    selected = enableWebSearch,
                                    onClick = { onWebSearchChange(!enableWebSearch) },
                                    containerColor = if (enableWebSearch) {
                                        glass.controlSelected
                                    } else {
                                        glass.control
                                    },
                                    contentColor = if (enableWebSearch) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        inputTextColor
                                    },
                                    borderColor = if (enableWebSearch) {
                                        glass.outlineSelected
                                    } else {
                                        glass.outline
                                    }
                                )
                            }
                        }

                        attachmentStatus?.let { status ->
                            item {
                                Surface(
                                    shape = EchoGlassControlShape,
                                    color = glass.control,
                                    contentColor = inputTextColor,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isProcessingAttachments) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = inputTextColor
                                            )
                                        } else {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                        Text(status, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    val actionBtnShape = EchoGlassIconButtonShape
                    val actionBtnBorderWidth = if (LocalEchoThemeStyle.current.strongOutline) 1.6.dp else 1.2.dp
                    Box {
                        Surface(
                            shape = actionBtnShape,
                            color = glass.control,
                            contentColor = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(actionBtnBorderWidth, glass.outlineSelected),
                            modifier = Modifier
                                .size(36.dp)
                                .echoShapeClick(actionBtnShape, enabled = !isProcessingAttachments, onClick = { showToolMenu = true })
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.Add, contentDescription = "添加内容", modifier = Modifier.size(18.dp))
                            }
                        }
                        EchoGlassDropdownMenu(
                            expanded = showToolMenu,
                            onDismissRequest = { showToolMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("上传图片", fontWeight = FontWeight.Medium) },
                                onClick = {
                                    showToolMenu = false
                                    onPickImage()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("选取文件", fontWeight = FontWeight.Medium) },
                                onClick = {
                                    showToolMenu = false
                                    onPickFile()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("图片 OCR 识别", fontWeight = FontWeight.Medium) },
                                onClick = {
                                    showToolMenu = false
                                    onOcrImages()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.DocumentScanner,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                    }

                    val canSend = !isProcessingAttachments && (inputText.isNotBlank() || attachments.isNotEmpty() || !quotedText.isNullOrBlank())
                    // P1-3 发送→停止按钮状态切换：底色 300ms 渐变（primary↔error↔control），
                    // 图标以旋入放大淡入/缩小淡出交叉切换；排队发送按钮保持独立（功能不变）
                    val sendTargetContainer = when {
                        isGenerating -> MaterialTheme.colorScheme.error
                        canSend -> MaterialTheme.colorScheme.primary
                        else -> glass.control
                    }
                    val sendTargetContent = when {
                        isGenerating -> MaterialTheme.colorScheme.onError
                        canSend -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    }
                    val sendTargetBorder = when {
                        isGenerating -> MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        canSend -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        else -> glass.outlineSelected
                    }
                    // A5：reduced motion 时颜色/图标瞬切
                    val sendMotionSpec = if (com.aiassistant.ui.theme.rememberReducedMotion()) {
                        androidx.compose.animation.core.snap<androidx.compose.ui.graphics.Color>()
                    } else {
                        com.aiassistant.ui.theme.EchoMotion.tweenSpec<androidx.compose.ui.graphics.Color>(com.aiassistant.ui.theme.EchoMotion.Duration.slow)
                    }
                    val sendSwitchSpec = if (com.aiassistant.ui.theme.rememberReducedMotion()) {
                        androidx.compose.animation.core.snap<Float>()
                    } else {
                        com.aiassistant.ui.theme.EchoMotion.tweenSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Duration.fast)
                    }
                    val sendContainerColor by animateColorAsState(
                        targetValue = sendTargetContainer,
                        animationSpec = sendMotionSpec,
                        label = "sendContainer"
                    )
                    val sendContentColor by animateColorAsState(
                        targetValue = sendTargetContent,
                        animationSpec = sendMotionSpec,
                        label = "sendContent"
                    )
                    val sendBorderColor by animateColorAsState(
                        targetValue = sendTargetBorder,
                        animationSpec = sendMotionSpec,
                        label = "sendBorder"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = actionBtnShape,
                            color = sendContainerColor,
                            contentColor = sendContentColor,
                            border = BorderStroke(actionBtnBorderWidth, sendBorderColor),
                            modifier = Modifier
                                .size(36.dp)
                                .echoShapeClick(
                                    actionBtnShape,
                                    enabled = if (isGenerating) true else canSend,
                                    onClick = {
                                        // v2.7.4 需求 4：发送后清除输入框焦点，软键盘随之收起
                                        if (isGenerating) {
                                            onStopGeneration()
                                        } else {
                                            keyboardRequest.cancel()
                                            focusManager.clearFocus()
                                            onSend()
                                        }
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                AnimatedContent(
                                    targetState = isGenerating,
                                    transitionSpec = {
                                        (fadeIn(sendSwitchSpec) +
                                            scaleIn(initialScale = 0.8f, animationSpec = sendSwitchSpec)) togetherWith
                                            (fadeOut(sendSwitchSpec) +
                                            scaleOut(targetScale = 0.8f, animationSpec = sendSwitchSpec))
                                    },
                                    label = "sendStopSwitch"
                                ) { generating ->
                                    if (generating) {
                                        Icon(Icons.Default.Stop, contentDescription = "停止当前生成", modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "发送",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (isGenerating && canSend) {
                            Surface(
                                shape = actionBtnShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                border = BorderStroke(actionBtnBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .size(36.dp)
                                    .echoShapeClick(
                                        actionBtnShape,
                                        enabled = true,
                                        onClick = {
                                            // v2.7.4 需求 4：排队发送同样清除焦点收起键盘
                                            keyboardRequest.cancel()
                                            focusManager.clearFocus()
                                            onSend()
                                        }
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "加入排队",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

                // 紧贴输入框右上角同心圆弧手柄 (与边框圆角同心贴合，尺寸固定为拖拽后较小尺寸 22dp/17dp，拖拽前后大小绝对统一)
                // v2.7.6 需求 3：点击热区从 36dp 收窄为 24dp——36dp 不可见方块盖住输入框首行右端
                // （v2.7.4 移除 28dp 右留白后文字顶到手柄下），点输入框右端常误触手柄导致输入框
                // 被展开；24dp 恰好完整覆盖可见弧线（弧线圆心距右缘 22dp、半径 17dp），拖拽不受影响
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val themeStyle = LocalEchoThemeStyle.current
                val handleStyle = inputResizeHandleStyleFor(themeStyle)
                val cornerRadiusDp = inputOuterCornerRadius(themeStyle)
                val handleBoxSize = 24.dp
                val outlineColor = MaterialTheme.colorScheme.outline
                val arcColor = if (isDark) {
                    Color.White.copy(alpha = 0.32f)
                } else {
                    outlineColor.copy(alpha = 0.44f)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(handleBoxSize)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                // 手柄不属于输入框手势链，这里的实时焦点与输入法可见性就是点击前的状态。
                                latestRequestKeyboard(
                                    com.aiassistant.ui.components.EditorGestureStart(
                                        focused = inputFocused,
                                        imeVisible = imeVisibleNow()
                                    )
                                )
                            }
                        }
                        // v2.7.7 需求 1：移除手柄的点按展开/收起切换——点击输入框（含手柄热区）
                        // 不再改变输入框大小，大小只随拖拽（手动改变）变化
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val currentH = customInputHeightDp ?: 42f
                                    if (currentH <= 46f && dragAmount > 8f) {
                                        // v2.7.8 需求 1：隐藏输入栏时同步回到最小高度，恢复后从最小开始
                                        customInputHeightDp = null
                                        onBarsHiddenChange(true)
                                    } else {
                                        val deltaDp = dragAmount / density.density
                                        val newH = (currentH - deltaDp).coerceIn(42f, 360f)
                                        customInputHeightDp = newH
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.TopEnd
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 2.0.dp.toPx()
                        when (handleStyle) {
                            InputResizeHandleStyle.Arc -> {
                                val cornerR = cornerRadiusDp.toPx()
                                val arcR = (cornerR - 5.dp.toPx()).coerceAtLeast(6.dp.toPx())
                                // 圆心位于右上角向左 cornerR，向下 cornerR
                                val centerX = size.width - cornerR
                                val centerY = cornerR
                                drawArc(
                                    color = arcColor,
                                    startAngle = 270f,
                                    sweepAngle = 90f,
                                    useCenter = false,
                                    topLeft = androidx.compose.ui.geometry.Offset(centerX - arcR, centerY - arcR),
                                    size = androidx.compose.ui.geometry.Size(arcR * 2, arcR * 2),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            InputResizeHandleStyle.RightAngle -> {
                                val inset = 5.dp.toPx()
                                val arm = 10.dp.toPx()
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(size.width - inset - arm, inset)
                                    lineTo(size.width - inset, inset)
                                    lineTo(size.width - inset, inset + arm)
                                }
                                drawPath(
                                    path = path,
                                    color = arcColor,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Square,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Miter
                                    )
                                )
                            }
                            InputResizeHandleStyle.RoundedAngle -> {
                                val inset = 4.5.dp.toPx()
                                val innerR = (cornerRadiusDp.toPx() - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())
                                val arm = 6.dp.toPx()
                                val right = size.width - inset
                                val top = inset
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(right - innerR - arm, top)
                                    lineTo(right - innerR, top)
                                    arcTo(
                                        rect = androidx.compose.ui.geometry.Rect(right - innerR * 2f, top, right, top + innerR * 2f),
                                        startAngleDegrees = 270f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    lineTo(right, top + innerR + arm)
                                }
                                drawPath(
                                    path = path,
                                    color = arcColor,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            InputResizeHandleStyle.CutBevel -> {
                                val inset = 4.5.dp.toPx()
                                val cut = (cornerRadiusDp.toPx() * 0.72f).coerceIn(4.dp.toPx(), 10.dp.toPx())
                                val stub = 4.dp.toPx()
                                val right = size.width - inset
                                val top = inset
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(right - cut - stub, top)
                                    lineTo(right - cut, top)
                                    lineTo(right, top + cut)
                                    lineTo(right, top + cut + stub)
                                }
                                drawPath(
                                    path = path,
                                    color = arcColor,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Square,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Miter
                                    )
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
}

/**
 * v2.7.4 需求 2：输入框自绘光标。
 * Compose 内置光标在软换行边界（前一可视行行尾与下一行行首为同一文本偏移）一律绘制在
 * 下一行行首。本覆盖层按点击位置区分两种落点（v2.7.6 需求 4）：点击前一行文字右侧空白
 * 时绘于下一行行首；点击文字上时绘于前一行行尾。其余位置与内置光标完全一致；
 * 配合透明 cursorBrush 隐藏内置光标，呼吸节奏与应用动效语言同源（reduced motion 恒亮）。
 *
 * v2.7.6 需求 3：getCursorRect 恒返回零宽矩形（1.6.8 源码注释明确"调用方应自行按宽度
 * 调整"），自补 2dp 平台标准光标厚度——此前 drawRoundRect 宽度为 0，光标从未可见。
 *
 * v2.7.9 关键修复：本覆盖层必须由调用方以 `Modifier.matchParentSize()` 提供尺寸——
 * 若使用 fillMaxSize，Canvas 会在无高度约束的包裹容器里吃满父级允许的最大高度
 * （heightIn 的 max），把整个输入框顶到最大高度，表现为"点击输入框即变长一大截"。
 */
@Composable
private fun InputCursorOverlay(
    modifier: Modifier,
    layout: androidx.compose.ui.text.TextLayoutResult,
    text: String,
    offset: Int,
    collapsed: Boolean,
    tapX: Float?,
    color: Color
) {
    val reduced = com.aiassistant.ui.theme.rememberReducedMotion()
    val blink: Float = if (reduced) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "inputCursor")
        val v by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.2f,
            animationSpec = com.aiassistant.ui.theme.EchoMotion.reverseCycleSpec<Float>(com.aiassistant.ui.theme.EchoMotion.Typewriter.cursorBlinkMs),
            label = "inputCursorBlink"
        )
        v
    }
    Canvas(modifier = modifier) {
        if (!collapsed) return@Canvas
        // 布局与选区可能存在一帧时间差（先变更文本后重排），越界时本帧跳过
        if (offset < 0 || offset > layout.layoutInput.text.length) return@Canvas
        val line = layout.getLineForOffset(offset)
        val atSoftWrapStart = line > 0 &&
            offset == layout.getLineStart(line) &&
            offset > 0 &&
            text.getOrNull(offset - 1) != '\n'
        val defaultRect = layout.getCursorRect(offset)
        // getCursorRect 返回的矩形宽度恒为 0，自补平台标准 2dp 光标厚度
        val cursorWidth = maxOf(defaultRect.width, 2.dp.toPx())
        val left: Float
        val top: Float
        if (atSoftWrapStart) {
            val previousLine = line - 1
            val tappedPastLineEnd = tapX != null && tapX > layout.getLineRight(previousLine)
            if (tappedPastLineEnd) {
                // 点击前一行文字右侧空白：绘于下一行行首（默认位置）
                left = defaultRect.left
                top = defaultRect.top
            } else {
                // 点击前一行文字上：绘于前一行行尾（最后一个字后面）
                left = layout.getLineRight(previousLine)
                val lineHeight = layout.getLineBottom(previousLine) - layout.getLineTop(previousLine)
                top = layout.getLineTop(previousLine) + (lineHeight - defaultRect.height) / 2f
            }
        } else {
            left = defaultRect.left
            top = defaultRect.top
        }
        drawRoundRect(
            color = color.copy(alpha = blink),
            topLeft = Offset(left, top),
            size = Size(cursorWidth, defaultRect.height),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

@Composable
internal fun QuotedTextPreviewCard(
    quotedText: String,
    onClear: () -> Unit,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val glass = echoGlassPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = EchoGlassSubPanelShape,
        color = glass.control.copy(alpha = 0.65f),
        border = BorderStroke(if (LocalEchoThemeStyle.current.strongOutline) 1.4.dp else 1.dp, glass.outlineSelected.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.Default.FormatQuote,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "引用内容",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = quotedText.replace('\n', ' '),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "取消引用",
                    tint = textColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}



private data class ThinkingEffortLevel(
    val key: String,
    val enabled: Boolean,
    val name: String,
    val primaryColor: Color
)

@Composable
internal fun ReasoningEffortPopupCard(
    enableThinking: Boolean,
    thinkingEffort: String,
    modelName: String = "",
    apiType: String = "openai",
    reasoningCapability: com.aiassistant.domain.model.ReasoningCapabilityEvidence? = null,
    onEffortSelected: (Boolean, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levels = com.aiassistant.domain.model.ReasoningControls.options(
        modelName, apiType, reasoningCapability
    ).map { option ->
        ThinkingEffortLevel(
            key = option.value,
            enabled = option.enabled,
            name = option.label,
            primaryColor = when {
                !option.enabled -> EchoThinkingColors.none
                option.value == "low" -> EchoThinkingColors.low
                option.value == "high" -> EchoThinkingColors.high
                option.value == "max" -> EchoThinkingColors.max
                else -> EchoThinkingColors.medium
            }
        )
    }

    val selected = com.aiassistant.domain.model.ReasoningControls.selected(
        modelName, apiType, enableThinking, thinkingEffort, reasoningCapability
    )
    val currentStep = levels.indexOfFirst { it.key == selected.value }.coerceAtLeast(0)
    val currentLevel = levels[currentStep]
    EchoGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .padding(bottom = 8.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        borderColor = currentLevel.primaryColor.copy(alpha = 0.42f),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EchoModelMark(
                    color = currentLevel.primaryColor,
                    style = EchoModelMarkStyle.BOT_ORB,
                    state = EchoModelMarkState.Thinking,
                    animated = true,
                    modifier = Modifier.size(30.dp),
                    description = "正在思考"
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        "深度思考强度",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        currentLevel.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = currentLevel.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, "关闭思考强度调整", modifier = Modifier.size(18.dp))
                }
            }
            ReasoningEffortSlider(
                levels = levels,
                currentStep = currentStep,
                onEffortSelected = onEffortSelected
            )
        }
    }
}

/** Label centers follow the slider stops, without enclosing boxes around every gear. */
@Composable
private fun ReasoningEffortSlider(
    levels: List<ThinkingEffortLevel>,
    currentStep: Int,
    onEffortSelected: (Boolean, String) -> Unit
) {
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.labelMedium
    val names = levels.map { level ->
        if (level.key.startsWith("budget:")) level.key.removePrefix("budget:") else level.name
    }
    val minCellWidth = with(density) {
        names.maxOf { textMeasurer.measure(it, labelStyle.copy(fontWeight = FontWeight.Bold)).size.width }.toDp()
    } + 10.dp
    val currentLevel = levels[currentStep]
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep large accessibility fonts readable while preserving a single continuous slider.
        val contentWidth = maxOf(maxWidth, minCellWidth * levels.size)
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            androidx.compose.ui.layout.SubcomposeLayout(Modifier.width(contentWidth)) { constraints ->
                val cellWidth = constraints.maxWidth / levels.size
                val labels = subcompose("labels") {
                    levels.forEachIndexed { index, level ->
                        val isSelected = currentStep == index
                        Text(
                            text = names[index],
                            style = labelStyle,
                            color = if (isSelected) level.primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clickable { onEffortSelected(level.enabled, level.key) }
                                .wrapContentHeight(Alignment.CenterVertically)
                        )
                    }
                }.map { it.measure(androidx.compose.ui.unit.Constraints.fixedWidth(cellWidth)) }
                val radius = 14.dp.roundToPx()
                val inset = maxOf(cellWidth / 2, radius)
                val sliderLeft = inset - radius
                val sliderWidth = (constraints.maxWidth - 2 * sliderLeft).coerceAtLeast(1)
                val slider = subcompose("slider") {
                    EchoPillSlider(
                        value = currentStep.toFloat(),
                        onValueChange = { position ->
                            val level = levels[position.roundToInt().coerceIn(levels.indices)]
                            onEffortSelected(level.enabled, level.key)
                        },
                        valueRange = 0f..levels.lastIndex.toFloat(),
                        steps = (levels.size - 2).coerceAtLeast(0),
                        activeColor = currentLevel.primaryColor
                    )
                }.single().measure(androidx.compose.ui.unit.Constraints.fixedWidth(sliderWidth))
                val gap = 4.dp.roundToPx()
                layout(constraints.maxWidth, slider.height + gap + (labels.maxOfOrNull { it.height } ?: 0)) {
                    slider.placeRelative(sliderLeft, 0)
                    labels.forEachIndexed { index, label ->
                        val center = com.aiassistant.domain.model.ReasoningStopLayout.center(
                            index, levels.size, constraints.maxWidth.toFloat(), inset.toFloat()
                        )
                        label.placeRelative((center - label.width / 2f).roundToInt(), slider.height + gap)
                    }
                }
            }
        }
    }
}

@Composable
internal fun InputModelSelector(
    currentOption: ChatModelOption?,
    fallbackModel: String,
    availableOptions: List<ChatModelOption>,
    onModelSelected: (ChatModelOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = remember(currentOption, fallbackModel, availableOptions) {
        val fallback = currentOption ?: ChatModelOption(
            apiConfigId = 0,
            configName = "当前对话",
            provider = "",
            apiType = "",
            modelName = fallbackModel
        )
        (availableOptions + fallback)
            .filter { it.modelName.isNotBlank() }
            .distinctBy { "${it.apiConfigId}:${it.modelName}" }
    }
    val currentLabel = currentOption?.modelName ?: fallbackModel
    val isCurrentInvalid = remember(currentOption, availableOptions) {
        currentOption != null && (currentOption.apiConfigId == 0L || availableOptions.none { it.apiConfigId == currentOption.apiConfigId })
    }

    val glass = echoGlassPalette()
    EchoCompactUnifiedDropdownSelector(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        collapsedShape = EchoGlassSubPanelShape,
        expandedShape = EchoGlassSubPanelShape,
        collapsedColor = if (isCurrentInvalid) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f) else glass.controlSelected,
        collapsedContentColor = if (isCurrentInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
        collapsedBorder = BorderStroke(
            width = if (com.aiassistant.ui.theme.LocalEchoThemeStyle.current.strongOutline) 1.5.dp else 1.dp,
            color = if (isCurrentInvalid) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else glass.outlineSelected
        ),
        headerPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        minMenuWidth = 240.dp,
        maxMenuHeight = 300.dp,
        header = {
            if (isCurrentInvalid) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = if (isCurrentInvalid) "${currentLabel.shortModelLabel()} ⚠️" else currentLabel.shortModelLabel(),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        if (isCurrentInvalid) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "当前模型配置已失效，请在下方切换至可用模型",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
        }

        if (options.isEmpty()) {
            EchoUnifiedDropdownOptionRow(
                selected = false,
                showSelectionIndicator = false,
                onClick = { expanded = false }
            ) {
                Text("暂无可切换模型", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            options.forEach { option ->
                val isSelected = option.sameModelOption(currentOption, currentLabel)
                EchoUnifiedDropdownOptionRow(
                    selected = isSelected,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                    onClick = {
                        onModelSelected(option)
                        expanded = false
                    }
                ) {
                    ModelOptionText(
                        option = option,
                        selected = isSelected
                    )
                }
            }
        }
    }
}

@Composable
internal fun ModelOptionText(
    option: ChatModelOption,
    selected: Boolean = false,
    titleStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    subtitleStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelSmall
) {
    val cap = remember(option.modelName) {
        com.aiassistant.domain.model.ModelCapabilityEngine.evaluateModel(option.modelName)
    }
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = option.modelName.displayModelShortName(),
                style = titleStyle,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (cap.contextWindowDisplay.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = cap.contextWindowDisplay,
                        style = subtitleStyle,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp)
                    )
                }
            }
        }
        val subLine = listOf(option.configName, option.provider)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val badges = buildList {
            if (subLine.isNotBlank()) add(subLine)
            if (cap.supportsVision) add("视觉")
            if (cap.supportsTools) add("工具")
            if (cap.supportsReasoning) add("思考")
        }.joinToString(" | ")

        if (badges.isNotBlank()) {
            Text(
                text = badges,
                style = subtitleStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun InputPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    matchSearchSize: Boolean = false
) {
    val pillShape = EchoGlassControlShape
    val glass = echoGlassPalette()
    val strong = LocalEchoThemeStyle.current.strongOutline
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val referenceSize = textMeasurer.measure("智能搜索", labelStyle).size
    val density = LocalDensity.current
    val textWidth = with(density) { referenceSize.width.toDp() }
    val fixedHeight = with(density) { referenceSize.height.toDp() } + 14.dp
    val resolvedContainerColor = containerColor ?: if (selected) {
        glass.controlSelected
    } else {
        glass.control
    }
    val resolvedContentColor = contentColor ?: if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        readableTextColorFor(
            background = resolvedContainerColor,
            fallbackSurface = MaterialTheme.colorScheme.background
        )
    }
    Surface(
        modifier = Modifier
            .then(if (matchSearchSize) Modifier.width(textWidth + 24.dp).height(fixedHeight.coerceAtLeast(34.dp)) else Modifier.heightIn(min = 34.dp))
            .echoShapeClick(pillShape, onClick = onClick),
        shape = pillShape,
        color = resolvedContainerColor,
        contentColor = resolvedContentColor,
        border = BorderStroke(if (selected || strong) 1.4.dp else 1.dp, borderColor ?: if (selected) glass.outlineSelected else glass.outline)
    ) {
        Row(
            modifier = Modifier
                .then(if (matchSearchSize) Modifier.fillMaxWidth() else Modifier)
                .padding(horizontal = if (matchSearchSize) 8.dp else 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = resolvedContentColor
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                modifier = if (matchSearchSize) Modifier.weight(1f, fill = false) else Modifier,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(if (matchSearchSize) 12.dp else 16.dp),
                    tint = resolvedContentColor
                )
            }
        }
    }
}

fun String.displayModelShortName(): String {
    val trimmed = this.trim()
    return com.aiassistant.domain.model.ModelDisplayName.format(trimmed.substringAfterLast("/"))
}

internal fun String.shortModelLabel(): String {
    val clean = this.displayModelShortName()
    if (clean.isBlank()) return "选择模型"
    return when {
        clean.length <= 18 -> clean
        else -> clean.take(8) + "..." + clean.takeLast(7)
    }
}

internal fun String.imageSupportOverride(): Boolean? = when (this) {
    "text" -> false
    "multimodal" -> true
    else -> null
}

internal fun ChatModelOption.sameModelOption(
    current: ChatModelOption?,
    fallbackModel: String
): Boolean {
    if (current != null) {
        if (apiConfigId == current.apiConfigId && modelName == current.modelName) return true
        if (current.apiConfigId <= 0L && modelName == current.modelName) return true
        return false
    }
    return modelName == fallbackModel
}

@Composable
fun AttachmentPreview(
    attachment: Attachment,
    onRemove: () -> Unit,
    onClick: () -> Unit = {},
    readableBackdrop: Color = Color.Unspecified
) {
    val resolvedReadableBackdrop = readableBackdrop.takeOrElse {
        MaterialTheme.colorScheme.background
    }
    val glass = echoGlassPalette()
    val attachmentTint = glass.control
    val attachmentTextColor = readableTextColorFor(
        background = attachmentTint,
        fallbackSurface = resolvedReadableBackdrop
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = attachmentTint
        ),
        border = BorderStroke(if (LocalEchoThemeStyle.current.strongOutline) 1.4.dp else 1.dp, glass.outline),
        shape = EchoGlassSubPanelShape,
        modifier = Modifier.echoShapeClick(EchoGlassSubPanelShape, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                attachmentFileIcon(attachment),
                contentDescription = "预览附件",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = attachmentTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp)
                )
                Text(
                    text = listOfNotNull(
                        FileUtils.formatFileSize(attachment.size),
                        attachment.processingNote
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = attachmentTextColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "移除",
                    modifier = Modifier.size(14.dp),
                    tint = attachmentTextColor
                )
            }
        }
    }
}

@Composable
fun EmptyChatPlaceholder(
    isRoleplay: Boolean = false,
    characterName: String? = null,
    scenarioTitle: String? = null,
    characterAvatarUri: String? = null,
    onTriggerOpening: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (isRoleplay) 36.dp else 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isRoleplay) {
            val context = LocalContext.current
            val customAvatarBitmap = remember(characterAvatarUri) {
                characterAvatarUri?.let { uriStr ->
                    runCatching {
                        val uri = Uri.parse(uriStr)
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(68.dp)
            ) {
                if (customAvatarBitmap != null) {
                    Image(
                        bitmap = customAvatarBitmap.asImageBitmap(),
                        contentDescription = "角色头像",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = characterName ?: "角色扮演",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!scenarioTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = EchoGlassControlShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "剧本：$scenarioTitle",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "点击下方按钮让角色主动开场，或者直接输入剧情提示开始故事。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { onTriggerOpening?.invoke() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = EchoGlassControlShape,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "让角色开场",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            val placeholderShape = EchoGlassIconButtonShape
            val placeholderStyle = LocalEchoThemeStyle.current
            Surface(
                shape = placeholderShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = if (placeholderStyle.strongOutline) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
                modifier = Modifier.echoThemeHardShadow(offset = 3.dp, shape = placeholderShape)
            ) {
                Icon(
                    Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(18.dp)
                        .size(42.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "准备开始",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "有什么想法，直接开始吧。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

internal enum class InputResizeHandleStyle { Arc, RoundedAngle, RightAngle, CutBevel }

internal fun inputResizeHandleStyleFor(style: EchoThemeStyle): InputResizeHandleStyle = when {
    style.cutCorners -> InputResizeHandleStyle.CutBevel
    style.flatSurfaces && style.panelCornerRadius <= 4.dp -> InputResizeHandleStyle.RightAngle
    style.flatSurfaces && style.panelCornerRadius < 12.dp -> InputResizeHandleStyle.RoundedAngle
    else -> InputResizeHandleStyle.Arc
}

internal fun inputOuterCornerRadius(style: EchoThemeStyle): Dp =
    if (style.flatSurfaces) style.panelCornerRadius else 22.dp
