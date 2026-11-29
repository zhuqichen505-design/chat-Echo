@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.aiassistant.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aiassistant.ui.components.echoGlassPalette
import com.aiassistant.utils.MemoryTimelineBrowseHelper

/**
 * 构建带搜索关键词高亮的 AnnotatedString（遵循 Echo 主题配色，确保明暗与 15 套主题均满足高对比度）。
 */
@Composable
internal fun rememberHighlightedText(
    text: String,
    query: String,
    highlightBackground: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
    highlightForeground: Color = MaterialTheme.colorScheme.onPrimaryContainer
): AnnotatedString {
    val ranges = MemoryTimelineBrowseHelper.findHighlightRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            addStyle(
                style = SpanStyle(
                    background = highlightBackground,
                    color = highlightForeground,
                    fontWeight = FontWeight.Bold
                ),
                start = range.first,
                end = (range.last + 1).coerceAtMost(text.length)
            )
        }
    }
}

/**
 * 紧凑型毛玻璃检索框：用于设定列表、时间线列表及全量工作台的快速关键词/序号定位。
 */
@Composable
internal fun EchoCompactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    contentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    matchBadge: String? = null
) {
    val glass = echoGlassPalette()
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f),
        border = BorderStroke(
            width = if (query.isNotBlank()) 1.2.dp else 1.dp,
            color = if (query.isNotBlank()) primary.copy(alpha = 0.55f) else glass.outline.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (query.isNotBlank()) primary else secondaryColor,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = contentColor),
                    cursorBrush = SolidColor(primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!matchBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = matchBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "清空搜索",
                        tint = secondaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
