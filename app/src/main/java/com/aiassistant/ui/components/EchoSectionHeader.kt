package com.aiassistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiassistant.ui.theme.EchoHeaderStyle
import com.aiassistant.ui.theme.EchoThemedDivider
import com.aiassistant.ui.theme.EchoTokens
import com.aiassistant.ui.theme.LocalEchoThemeStyle

/**
 * Echo 分区标题 (EchoSectionHeader)
 * 统一设置页、侧边栏、弹窗内分区标题的视觉规范。
 *
 * 设计决策：
 * - 使用 titleSmall + SemiBold + 15sp，保证分区标题可读性（此前 labelMedium 12sp 过小）
 * - 支持可选的副标题说明
 * - 上间距使用 sectionGap (20dp)，与卡片组形成呼吸感
 */
@Composable
fun EchoSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showDivider: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = EchoTokens.Spacing.sectionGap,
                bottom = EchoTokens.Spacing.sm
            )
    ) {
        val headerStyle = LocalEchoThemeStyle.current.headerStyle
        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary
        val tertiary = MaterialTheme.colorScheme.tertiary
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (headerStyle) {
                EchoHeaderStyle.BauhausBar -> {
                    // 构型专属：红蓝黄三原色堆叠柱标
                    Column(
                        modifier = Modifier.padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box(Modifier.size(width = 4.dp, height = 6.dp).background(primary))
                        Box(Modifier.size(width = 4.dp, height = 4.dp).background(secondary))
                        Box(Modifier.size(width = 4.dp, height = 3.dp).background(tertiary))
                    }
                }
                EchoHeaderStyle.SwissEditorial -> {
                    // 墨白专属：瑞士国际主义厚重横标
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(width = 10.dp, height = 3.dp)
                            .background(primary)
                    )
                }
                EchoHeaderStyle.BlueprintSpec -> {
                    Row(
                        modifier = Modifier.padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(secondary))
                        Text(
                            text = "//",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                            color = primary
                        )
                    }
                }
                EchoHeaderStyle.TelemetryHud -> {
                    Row(
                        modifier = Modifier.padding(end = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CutCornerShape(2.dp)).background(primary))
                        Text(
                            text = "::",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                            color = secondary
                        )
                    }
                }
                EchoHeaderStyle.FolioChapter -> {
                    Text(
                        text = "§ ",
                        style = MaterialTheme.typography.titleSmall,
                        color = primary
                    )
                }
                EchoHeaderStyle.NewspaperMasthead -> {
                    // 晨刊专属：报刊双线刊标
                    Column(
                        modifier = Modifier.padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(Modifier.size(width = 10.dp, height = 2.dp).background(primary))
                        Box(Modifier.size(width = 10.dp, height = 0.8.dp).background(secondary))
                    }
                }
                EchoHeaderStyle.CatalogueBar -> {
                    // 索引专属：目录卡凹槽挂签
                    Box(
                        modifier = Modifier
                            .padding(end = 7.dp)
                            .size(width = 11.dp, height = 8.dp)
                            .border(0.9.dp, primary.copy(alpha = 0.72f), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(Modifier.fillMaxWidth().height(2.dp).background(primary.copy(alpha = 0.82f)))
                    }
                }
                EchoHeaderStyle.CinemaSlate -> {
                    Text(
                        text = "▸ ",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                        color = secondary
                    )
                }
                EchoHeaderStyle.NauticalLog -> {
                    // 夜航专属：矢量黄铜四芒星
                    Canvas(Modifier.padding(end = 7.dp).size(10.dp)) {
                        val cx = size.width * .5f
                        val cy = size.height * .5f
                        val r = size.minDimension * .48f
                        val star = Path().apply {
                            moveTo(cx, cy - r); lineTo(cx + r * .36f, cy - r * .36f)
                            lineTo(cx + r, cy); lineTo(cx + r * .36f, cy + r * .36f)
                            lineTo(cx, cy + r); lineTo(cx - r * .36f, cy + r * .36f)
                            lineTo(cx - r, cy); lineTo(cx - r * .36f, cy - r * .36f); close()
                        }
                        drawPath(star, color = secondary)
                        drawCircle(primary, 1.dp.toPx(), Offset(cx, cy))
                    }
                }
                EchoHeaderStyle.CeladonSeal -> {
                    Box(
                        modifier = Modifier
                            .padding(end = 7.dp)
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(primary.copy(alpha = 0.10f))
                            .border(1.dp, primary.copy(alpha = 0.72f), RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(3.dp).clip(CircleShape).background(secondary))
                    }
                }
                EchoHeaderStyle.LacquerPlaque -> {
                    // 漆匣专属：描金菱扣
                    Canvas(Modifier.padding(end = 7.dp).size(10.dp)) {
                        val cx = size.width * .5f
                        val cy = size.height * .5f
                        val r = size.minDimension * .44f
                        val diamond = Path().apply {
                            moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
                        }
                        drawPath(diamond, color = secondary, style = Stroke(width = 1.1.dp.toPx()))
                        drawCircle(primary, 1.4.dp.toPx(), Offset(cx, cy))
                    }
                }
                EchoHeaderStyle.BookPlate -> {
                    Text(
                        text = "— ",
                        style = MaterialTheme.typography.titleSmall,
                        color = primary
                    )
                }
                EchoHeaderStyle.VerseSlip -> {
                    Row(
                        modifier = Modifier.padding(end = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Box(Modifier.size(width = 1.8.dp, height = 13.dp).background(primary.copy(alpha = 0.76f)))
                        Box(Modifier.size(width = 0.8.dp, height = 13.dp).background(secondary.copy(alpha = 0.48f)))
                    }
                }
                EchoHeaderStyle.AiryHorizon -> {
                    Box(
                        modifier = Modifier
                            .padding(end = 7.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(secondary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(secondary))
                    }
                }
                EchoHeaderStyle.Default -> {
                    // 经典：液态渐变圆角微标条
                    Box(
                        modifier = Modifier
                            .padding(end = 7.dp)
                            .size(width = 3.dp, height = 12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(primary, secondary)))
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    letterSpacing = 0.2.sp
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (subtitle != null) {
                Spacer(modifier = Modifier.width(EchoTokens.Spacing.sm))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showDivider) {
            Spacer(modifier = Modifier.height(EchoTokens.Spacing.sm))
            EchoThemedDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
    }
}
