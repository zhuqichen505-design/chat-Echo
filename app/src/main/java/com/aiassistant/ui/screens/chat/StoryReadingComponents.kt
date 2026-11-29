package com.aiassistant.ui.screens.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import com.aiassistant.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.aiassistant.utils.EchoStoryFont
import com.aiassistant.utils.EchoStoryReadingStyle

internal enum class StoryUserMessageStyle {
    Bubble,
    QuoteLine,
    BookIndent,
    ScriptCue
}

internal data class StoryReadingMetrics(
    val lineMultiplier: Float,
    val paragraphIndentEm: Float,
    val justifyParagraphs: Boolean,
    val paragraphVerticalPaddingDp: Float,
    val messageSpacingDp: Float,
    val horizontalExtraPaddingDp: Float,
    val userStyle: StoryUserMessageStyle
)

internal fun storyReadingMetricsFor(style: String?): StoryReadingMetrics {
    if (style == null) {
        return StoryReadingMetrics(
            lineMultiplier = 1.65f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 2f,
            messageSpacingDp = 14f,
            horizontalExtraPaddingDp = 0f,
            userStyle = StoryUserMessageStyle.Bubble
        )
    }
    return when (EchoStoryReadingStyle.sanitize(style)) {
        EchoStoryReadingStyle.IMMERSIVE -> StoryReadingMetrics(
            lineMultiplier = 1.95f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 2f,
            messageSpacingDp = 14f,
            horizontalExtraPaddingDp = 0f,
            userStyle = StoryUserMessageStyle.QuoteLine
        )
        EchoStoryReadingStyle.PLAIN, EchoStoryReadingStyle.SPLIT -> StoryReadingMetrics(
            lineMultiplier = 1.65f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 2f,
            messageSpacingDp = 14f,
            horizontalExtraPaddingDp = 0f,
            userStyle = StoryUserMessageStyle.Bubble
        )
        EchoStoryReadingStyle.BOOK -> StoryReadingMetrics(
            lineMultiplier = 1.85f,
            paragraphIndentEm = 2.0f,
            justifyParagraphs = true,
            paragraphVerticalPaddingDp = 5f,
            messageSpacingDp = 16f,
            horizontalExtraPaddingDp = 6f,
            userStyle = StoryUserMessageStyle.BookIndent
        )
        EchoStoryReadingStyle.COMPACT -> StoryReadingMetrics(
            lineMultiplier = 1.48f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 1f,
            messageSpacingDp = 8f,
            horizontalExtraPaddingDp = 0f,
            userStyle = StoryUserMessageStyle.Bubble
        )
        EchoStoryReadingStyle.SCRIPT -> StoryReadingMetrics(
            lineMultiplier = 1.72f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 3f,
            messageSpacingDp = 16f,
            horizontalExtraPaddingDp = 4f,
            userStyle = StoryUserMessageStyle.ScriptCue
        )
        else -> StoryReadingMetrics(
            lineMultiplier = 1.95f,
            paragraphIndentEm = 0f,
            justifyParagraphs = false,
            paragraphVerticalPaddingDp = 2f,
            messageSpacingDp = 14f,
            horizontalExtraPaddingDp = 0f,
            userStyle = StoryUserMessageStyle.QuoteLine
        )
    }
}

internal data class StoryFontSpec(
    val family: FontFamily,
    val weight: FontWeight? = null,
    val letterSpacingBonusSp: Float = 0f,
    val usesBundledTypeface: Boolean = false
)

internal fun readingFontSpec(font: String): StoryFontSpec = when (EchoStoryFont.sanitize(font)) {
    EchoStoryFont.SYSTEM -> StoryFontSpec(FontFamily.Default, usesBundledTypeface = false)
    EchoStoryFont.LITERARY -> StoryFontSpec(EchoLiteraryFont, usesBundledTypeface = true)
    EchoStoryFont.SYSTEM_SERIF -> StoryFontSpec(EchoXiaoWeiSerifFont, letterSpacingBonusSp = 0.2f, usesBundledTypeface = true)
    EchoStoryFont.PRINT_BOOK -> StoryFontSpec(EchoLiteraryFont, weight = FontWeight.SemiBold, letterSpacingBonusSp = 0.55f, usesBundledTypeface = true)
    EchoStoryFont.CLEAR -> StoryFontSpec(EchoXiHeiFont, weight = FontWeight.SemiBold, letterSpacingBonusSp = 0.1f, usesBundledTypeface = true)
    EchoStoryFont.ELEGANT_LIGHT -> StoryFontSpec(EchoXiHeiFont, weight = FontWeight.Normal, letterSpacingBonusSp = 0.4f, usesBundledTypeface = true)
    EchoStoryFont.TYPEWRITER -> StoryFontSpec(EchoTypewriterFont, letterSpacingBonusSp = 0.15f, usesBundledTypeface = true)
    EchoStoryFont.CALLIGRAPHY -> StoryFontSpec(EchoCalligraphyFont, letterSpacingBonusSp = 0.45f, usesBundledTypeface = true)
    else -> StoryFontSpec(FontFamily.Default, usesBundledTypeface = false)
}

internal fun readingFontFamily(font: String): FontFamily = readingFontSpec(font).family

internal val LocalEchoStoryReadingStyle = compositionLocalOf<String?> { null }

private fun applyStoryTextStyle(
    base: TextStyle,
    spec: StoryFontSpec?,
    lineMultiplier: Float?,
    applyWeightAndSpacing: Boolean
): TextStyle {
    val resolvedFamily = spec?.family ?: base.fontFamily
    val resolvedLineHeight = if (lineMultiplier != null) base.fontSize * lineMultiplier else base.lineHeight
    val resolvedWeight = if (applyWeightAndSpacing && spec?.weight != null) spec.weight else base.fontWeight
    val resolvedLetterSpacing = if (applyWeightAndSpacing && spec != null && spec.letterSpacingBonusSp != 0f) {
        val currentSp = if (base.letterSpacing.isSpecified) base.letterSpacing.value else 0f
        (currentSp + spec.letterSpacingBonusSp).sp
    } else {
        base.letterSpacing
    }
    return base.copy(
        fontFamily = resolvedFamily,
        fontWeight = resolvedWeight,
        fontSynthesis = FontSynthesis.All,
        lineHeight = resolvedLineHeight,
        letterSpacing = resolvedLetterSpacing
    )
}

/** 正文阅读设置。排版和字体可独立选择作用范围，操作控件不继承此层。 */
@Composable
internal fun StoryReadingTypography(
    style: String?,
    font: String? = EchoStoryFont.SYSTEM,
    content: @Composable () -> Unit
) {
    if (style == null && font == null) {
        CompositionLocalProvider(LocalEchoStoryReadingStyle provides null, content = content)
        return
    }
    val typography = MaterialTheme.typography
    val spec = font?.let(::readingFontSpec)
    val lineMultiplier = if (style == null) null else storyReadingMetricsFor(style).lineMultiplier
    val storyTypography = typography.copy(
        headlineLarge = applyStoryTextStyle(typography.headlineLarge, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        headlineMedium = applyStoryTextStyle(typography.headlineMedium, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        headlineSmall = applyStoryTextStyle(typography.headlineSmall, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        titleLarge = applyStoryTextStyle(typography.titleLarge, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        titleMedium = applyStoryTextStyle(typography.titleMedium, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        titleSmall = applyStoryTextStyle(typography.titleSmall, spec, lineMultiplier = null, applyWeightAndSpacing = false),
        bodyLarge = applyStoryTextStyle(typography.bodyLarge, spec, lineMultiplier, applyWeightAndSpacing = true),
        bodyMedium = applyStoryTextStyle(typography.bodyMedium, spec, lineMultiplier, applyWeightAndSpacing = true),
        bodySmall = applyStoryTextStyle(typography.bodySmall, spec, lineMultiplier, applyWeightAndSpacing = true),
        labelLarge = applyStoryTextStyle(typography.labelLarge, spec, lineMultiplier = null, applyWeightAndSpacing = false)
    )
    CompositionLocalProvider(LocalEchoStoryReadingStyle provides style) {
        MaterialTheme(typography = storyTypography) {
            CompositionLocalProvider(LocalTextStyle provides storyTypography.bodyLarge, content = content)
        }
    }
}

internal val EchoLiteraryFont = FontFamily(Font(R.font.echo_literary_regular))
internal val EchoXiaoWeiSerifFont = FontFamily(Font(R.font.echo_xiaowei_regular))
internal val EchoXiHeiFont = FontFamily(Font(R.font.echo_xihei_regular))
internal val EchoTypewriterFont = FontFamily(Font(R.font.echo_typewriter_regular))
internal val EchoCalligraphyFont = FontFamily(Font(R.font.echo_calligraphy_regular))

/** 分栏展示同一 Conversation 的资料，普通对话与故事都可使用；故事模式展示章节、导演便签与伏笔摘要。 */
@Composable
internal fun StoryContextPanel(
    uiState: ChatUiState,
    settings: TempChatSettings,
    expandedByDefault: Boolean,
    onOpenSettings: () -> Unit,
    memories: List<com.aiassistant.domain.model.MemoryItem> = emptyList(),
    timeline: List<com.aiassistant.domain.model.TimelineNode> = emptyList(),
    chapters: List<com.aiassistant.domain.model.StoryChapter> = emptyList(),
    foreshadowings: List<com.aiassistant.domain.model.ForeshadowingItem> = emptyList(),
    onOpenSection: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(expandedByDefault) { mutableStateOf(expandedByDefault) }
    com.aiassistant.ui.components.EchoGlassCard(
        modifier = modifier,
        shape = com.aiassistant.ui.theme.EchoTokens.Radius.shapeMd
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(com.aiassistant.ui.theme.EchoTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(com.aiassistant.ui.theme.EchoTokens.Spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.isRoleplay) "故事资料与写作面板" else "会话资料面板",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(if (expanded) "收起" else "展开", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (expanded) {
                if (uiState.isRoleplay) {
                    val activeChapter = chapters.firstOrNull { it.id == uiState.roleplaySession?.activeChapterId }
                        ?: chapters.firstOrNull { it.status == com.aiassistant.domain.model.ChapterStatus.WRITING.code }
                        ?: chapters.lastOrNull()
                    if (activeChapter != null) {
                        val beats = activeChapter.parseBeats()
                        Surface(
                            shape = com.aiassistant.ui.theme.EchoTokens.Radius.shapeSm,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "当前章节 · 第 ${activeChapter.chapterIndex} 章",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(activeChapter.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                if (beats.isNotEmpty()) {
                                    Text(
                                        text = "场景节拍：已完成 ${beats.count { it.isCompleted }} / ${beats.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val names = uiState.roleplayCharacters.map { it.name }.filter { it.isNotBlank() }
                        .ifEmpty { listOfNotNull(uiState.roleplayCharacter?.name) }
                    Text("人物与舞台", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = (names + listOfNotNull(uiState.roleplayScenario?.name)).joinToString(" · ").ifBlank { "自由写作" },
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (settings.directorNote.isNotBlank()) {
                        Text("导演便签（Zone 3）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = settings.directorNote,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }

                    val openFs = foreshadowings.filter { it.status != com.aiassistant.domain.model.ForeshadowingStatus.RESOLVED.code }
                    if (openFs.isNotEmpty()) {
                        Text("未回收伏笔 · ${openFs.size} 条", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        openFs.take(2).forEach { fs ->
                            Text(
                                text = "• ${fs.title}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                val enabled = memories.filter { it.isEnabled }
                Text(
                    text = "会话设定 ${enabled.size} 条 · ${if (settings.enableSessionMemory) "生效中" else "已停用"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                enabled.take(3).forEach {
                    Text(
                        text = it.content,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                if (enabled.isEmpty()) Text("尚未保存会话规则", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("时间线 · ${timeline.size} 条", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                uiState.currentStoryTime?.takeIf { it.isNotBlank() }?.let { Text("当前参照：$it", style = MaterialTheme.typography.bodySmall) }
                timeline.sortedWith(compareBy<com.aiassistant.domain.model.TimelineNode> { it.orderIndex }.thenBy { it.createdAt }).takeLast(2).forEach {
                    Text(
                        text = "${it.timeTag} · ${it.event}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                if (timeline.isEmpty()) Text("尚未记录事件", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("世界书", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(storyWorldBookSelectionLabel(settings.enableWorldBook, settings.activeWorldBookIds), style = MaterialTheme.typography.bodySmall)

                uiState.roleplaySession?.currentPlotSummary?.takeIf { it.isNotBlank() }?.let {
                    Text("剧情摘要", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.isRoleplay && onOpenSection != null) {
                        OutlinedButton(
                            onClick = { onOpenSection("chapters") },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) { Text("章节伏笔", style = MaterialTheme.typography.labelSmall) }
                    }
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) { Text(if (uiState.isRoleplay) "打开工作台" else "管理资料", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

internal fun storyWorldBookSelectionLabel(enabled: Boolean, selectedIds: String?): String = when {
    !enabled -> "已关闭"
    selectedIds == null -> "跟随所有已启用世界书"
    else -> selectedIds.split(',').mapNotNull { it.trim().toLongOrNull() }.distinct().size.let { count ->
        if (count == 0) "未选择世界书" else "指定 $count 本 · 仅启用书参与触发"
    }
}
