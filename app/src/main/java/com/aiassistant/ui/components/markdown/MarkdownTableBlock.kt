package com.aiassistant.ui.components.markdown

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.InlineMarkdownText
import com.aiassistant.ui.components.echoThemeHardShadow
import com.aiassistant.ui.components.markdown.MarkdownInlineParser.parseInlineMarkdown
import com.aiassistant.ui.theme.EchoCodeSyntaxStyle
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import com.aiassistant.ui.theme.echoPaperTexture

/**
 * Markdown 表格解析与排版渲染组件（支持双列卡片与水平滚动两套适配）
 */
data class MarkdownTable(
    val headers: List<String>,
    val rows: List<List<String>>,
    val consumedLines: Int
)

fun parseMarkdownTable(lines: List<String>, startIndex: Int): MarkdownTable? {
    if (startIndex + 2 >= lines.size) return null
    val headerLine = lines[startIndex].trim()
    val dividerLine = lines[startIndex + 1].trim()
    if (!headerLine.startsWith("|") || !headerLine.endsWith("|")) return null
    if (!isMarkdownTableDivider(dividerLine)) return null

    val headers = splitTableRow(headerLine)
    if (headers.size < 2) return null

    val rows = mutableListOf<List<String>>()
    var index = startIndex + 2
    while (index < lines.size) {
        val line = lines[index].trim()
        if (!line.startsWith("|") || !line.endsWith("|")) break
        rows += normalizeTableCells(splitTableRow(line), headers.size)
        index++
    }

    if (rows.isEmpty()) return null
    return MarkdownTable(headers = headers, rows = rows, consumedLines = index - startIndex)
}

fun isMarkdownTableDivider(line: String): Boolean {
    if (!line.startsWith("|") || !line.endsWith("|")) return false
    val cells = splitTableRow(line)
    return cells.size >= 2 && cells.all { cell ->
        cell.matches(Regex(":?-{3,}:?"))
    }
}

fun splitTableRow(line: String): List<String> {
    val trimmed = line.trim()
    val content = trimmed
        .removePrefix("|")
        .removeSuffix("|")
    val cells = mutableListOf<String>()
    val current = StringBuilder()
    var inCodeSpan = false
    var index = 0

    while (index < content.length) {
        val char = content[index]
        val next = content.getOrNull(index + 1)
        when {
            char == '\\' && next == '|' -> {
                current.append('|')
                index += 2
            }
            char == '`' -> {
                inCodeSpan = !inCodeSpan
                current.append(char)
                index++
            }
            char == '|' && !inCodeSpan -> {
                cells += current.toString().trim()
                current.clear()
                index++
            }
            else -> {
                current.append(char)
                index++
            }
        }
    }
    cells += current.toString().trim()
    return cells
}

fun normalizeTableCells(cells: List<String>, columnCount: Int): List<String> {
    if (columnCount <= 0) return cells
    return when {
        cells.size == columnCount -> cells
        cells.size < columnCount -> cells + List(columnCount - cells.size) { "" }
        else -> cells.take(columnCount - 1) + cells.drop(columnCount - 1).joinToString(" | ")
    }
}

@Composable
fun MarkdownTableBlock(
    table: MarkdownTable,
    color: Color
) {
    if (table.headers.size == 2) {
        MobileTwoColumnTable(table = table, color = color)
    } else {
        ScrollableMarkdownTable(table = table, color = color)
    }
}

@Composable
fun MobileTwoColumnTable(
    table: MarkdownTable,
    color: Color
) {
    val themeStyle = LocalEchoThemeStyle.current
    val syntax = themeStyle.codeSyntaxStyle
    val shape = EchoGlassSubPanelShape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        table.rows.forEach { row ->
            val title = row.getOrNull(0).orEmpty()
            val detail = row.getOrNull(1).orEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .echoThemeHardShadow(offset = 2.dp, shape = shape),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (themeStyle.flatSurfaces) 0.72f else 0.55f),
                border = BorderStroke(
                    width = if (themeStyle.strongOutline) 1.6.dp else 1.dp,
                    color = if (themeStyle.strongOutline) MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                )
            ) {
                Column(modifier = Modifier.echoPaperTexture()) {
                    if (syntax == EchoCodeSyntaxStyle.Bauhaus) {
                        Row(modifier = Modifier.fillMaxWidth().height(2.5.dp)) {
                            Box(Modifier.weight(2f).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                            Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
                            Box(Modifier.weight(0.6f).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
                        }
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        InlineMarkdownText(
                            text = parseInlineMarkdown(title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (syntax == EchoCodeSyntaxStyle.Editorial || syntax == EchoCodeSyntaxStyle.Archival || syntax == EchoCodeSyntaxStyle.Lacquer) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(0.7.dp)
                                    .background(
                                        if (syntax == EchoCodeSyntaxStyle.Lacquer) MaterialTheme.colorScheme.secondary.copy(alpha = .45f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = .32f)
                                    )
                            )
                        }
                        InlineMarkdownText(
                            text = parseInlineMarkdown(detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScrollableMarkdownTable(
    table: MarkdownTable,
    color: Color
) {
    val scrollState = rememberScrollState()
    val themeStyle = LocalEchoThemeStyle.current
    val syntax = themeStyle.codeSyntaxStyle
    val isBooktabs = syntax in listOf(
        EchoCodeSyntaxStyle.Editorial, EchoCodeSyntaxStyle.Literary, EchoCodeSyntaxStyle.Folio,
        EchoCodeSyntaxStyle.Botanical, EchoCodeSyntaxStyle.Lacquer, EchoCodeSyntaxStyle.Mono
    )
    val rows = remember(table) {
        table.rows.map { normalizeTableCells(it, table.headers.size) }
    }
    val columnWidths = remember(table) {
        table.headers.indices.map { index ->
            val maxLength = (listOf(table.headers) + rows)
                .map { it.getOrNull(index).orEmpty().length }
                .maxOrNull()
                ?: 0
            (maxLength * 7 + 52).dp.coerceIn(112.dp, 260.dp)
        }
    }
    val totalWidth = columnWidths.fold(0.dp) { total, width -> total + width }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .horizontalScroll(scrollState)
    ) {
        if (syntax == EchoCodeSyntaxStyle.Bauhaus) {
            Row(modifier = Modifier.width(totalWidth).height(3.dp)) {
                Box(Modifier.weight(2f).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
                Box(Modifier.weight(0.6f).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
            }
        } else if (isBooktabs) {
            Box(
                Modifier
                    .width(totalWidth)
                    .height(if (syntax == EchoCodeSyntaxStyle.Mono || syntax == EchoCodeSyntaxStyle.Editorial) 1.6.dp else 1.2.dp)
                    .background(
                        if (syntax == EchoCodeSyntaxStyle.Lacquer) MaterialTheme.colorScheme.secondary.copy(alpha = .75f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = .75f)
                    )
            )
        }
        TableRow(cells = table.headers, columnWidths = columnWidths, color = color, isHeader = true)
        if (syntax == EchoCodeSyntaxStyle.Editorial || syntax == EchoCodeSyntaxStyle.Lacquer || syntax == EchoCodeSyntaxStyle.Archival) {
            Box(
                Modifier
                    .width(totalWidth)
                    .height(0.8.dp)
                    .background(
                        if (syntax == EchoCodeSyntaxStyle.Lacquer) MaterialTheme.colorScheme.secondary.copy(alpha = .58f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = .55f)
                    )
            )
        }
        rows.forEachIndexed { rowIdx, row ->
            TableRow(cells = row, columnWidths = columnWidths, color = color, rowIndex = rowIdx)
        }
        if (isBooktabs) {
            Box(
                Modifier
                    .width(totalWidth)
                    .height(1.2.dp)
                    .background(
                        if (syntax == EchoCodeSyntaxStyle.Lacquer) MaterialTheme.colorScheme.secondary.copy(alpha = .65f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = .65f)
                    )
            )
        }
    }
}

@Composable
fun TableRow(
    cells: List<String>,
    columnWidths: List<Dp>,
    color: Color,
    isHeader: Boolean = false,
    rowIndex: Int = 0
) {
    val themeStyle = LocalEchoThemeStyle.current
    val syntax = themeStyle.codeSyntaxStyle
    val isBooktabs = syntax in listOf(
        EchoCodeSyntaxStyle.Editorial, EchoCodeSyntaxStyle.Literary, EchoCodeSyntaxStyle.Folio,
        EchoCodeSyntaxStyle.Botanical, EchoCodeSyntaxStyle.Lacquer, EchoCodeSyntaxStyle.Mono
    )
    val isMonoInvertedHeader = isHeader && syntax == EchoCodeSyntaxStyle.Mono
    val isTechnical = syntax in listOf(EchoCodeSyntaxStyle.Blueprint, EchoCodeSyntaxStyle.Sonar, EchoCodeSyntaxStyle.Cinema, EchoCodeSyntaxStyle.Archival)
    val borderColor = when {
        syntax == EchoCodeSyntaxStyle.Blueprint || syntax == EchoCodeSyntaxStyle.Sonar ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        themeStyle.strongOutline -> MaterialTheme.colorScheme.outline.copy(alpha = 0.62f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)
    }
    Column {
        Row(modifier = Modifier.width(columnWidths.fold(0.dp) { total, width -> total + width })) {
            cells.forEachIndexed { index, cell ->
                val bgColor = when {
                    isMonoInvertedHeader -> MaterialTheme.colorScheme.primary
                    isHeader -> MaterialTheme.colorScheme.primary.copy(alpha = if (syntax == EchoCodeSyntaxStyle.Celadon || syntax == EchoCodeSyntaxStyle.Sky) 0.13f else 0.11f)
                    rowIndex % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isBooktabs) 0.28f else 0.52f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isBooktabs) 0.12f else 0.36f)
                }
                val textColor = when {
                    isMonoInvertedHeader -> MaterialTheme.colorScheme.onPrimary
                    isHeader -> MaterialTheme.colorScheme.primary
                    else -> color
                }
                Surface(
                    modifier = Modifier
                        .width(columnWidths.getOrElse(index) { 140.dp })
                        .heightIn(min = 42.dp),
                    color = bgColor,
                    border = if (isBooktabs) null else BorderStroke(
                        width = if (themeStyle.strongOutline) 0.9.dp else 0.6.dp,
                        color = borderColor
                    )
                ) {
                    val baseStyle = if (isHeader) {
                        MaterialTheme.typography.labelLarge.copy(
                            fontFamily = if (isTechnical) FontFamily.Monospace else MaterialTheme.typography.labelLarge.fontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium
                    }
                    InlineMarkdownText(
                        text = parseInlineMarkdown(cell),
                        style = baseStyle,
                        color = textColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
        if (isBooktabs) {
            Box(
                Modifier
                    .width(columnWidths.fold(0.dp) { total, width -> total + width })
                    .height(if (isHeader) 0.9.dp else 0.5.dp)
                    .background(borderColor.copy(alpha = if (isHeader) 0.72f else 0.42f))
            )
        }
    }
}
