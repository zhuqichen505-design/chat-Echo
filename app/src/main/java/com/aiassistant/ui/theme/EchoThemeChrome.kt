package com.aiassistant.ui.theme

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 主题结构分隔线：将各主题的版式语言落到列表、Markdown 分割线与卡片分区。
 */
@Composable
fun EchoThemedDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val style = LocalEchoThemeStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    when (style.dividerStyle) {
        EchoDividerStyle.Default -> {
            Canvas(modifier = modifier.fillMaxWidth().height(5.dp)) {
                val cy = size.height * .5f
                val lineAlpha = (color.alpha * .75f).coerceIn(.12f, 1f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, color.copy(alpha = lineAlpha), color.copy(alpha = lineAlpha), Color.Transparent)
                    ),
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 0.85.dp.toPx()
                )
                drawCircle(primary.copy(alpha = .24f), 2.2.dp.toPx(), Offset(size.width * .5f, cy))
                drawCircle(primary.copy(alpha = .55f), 1.dp.toPx(), Offset(size.width * .5f, cy))
            }
        }
        EchoDividerStyle.HorizonFade -> {
            Canvas(modifier = modifier.fillMaxWidth().height(7.dp)) {
                val cy = size.height * .5f
                val inset = 12.dp.toPx().coerceAtMost(size.width * .15f)
                val end = size.width - inset
                if (end > inset) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, primary.copy(alpha = .38f), primary.copy(alpha = .35f), Color.Transparent),
                            startX = inset,
                            endX = end
                        ),
                        start = Offset(inset, cy),
                        end = Offset(end, cy),
                        strokeWidth = 0.85.dp.toPx()
                    )
                    val dew = Offset(inset + (end - inset) * .72f, cy)
                    drawCircle(secondary.copy(alpha = .24f), 3.dp.toPx(), dew)
                    drawCircle(secondary.copy(alpha = .68f), 1.5.dp.toPx(), dew)
                }
            }
        }
        EchoDividerStyle.VersePause -> {
            Canvas(modifier = modifier.fillMaxWidth().height(7.dp)) {
                val cy = size.height * .5f
                val cx = size.width * .5f
                val gap = 12.dp.toPx()
                if (cx > gap) {
                    drawLine(color.copy(alpha = (color.alpha * .75f).coerceIn(.15f, 1f)), Offset(0f, cy), Offset(cx - gap, cy), .65.dp.toPx())
                    drawLine(color.copy(alpha = (color.alpha * .75f).coerceIn(.15f, 1f)), Offset(cx + gap, cy), Offset(size.width, cy), .65.dp.toPx())
                } else {
                    drawLine(color, Offset(0f, cy), Offset(size.width, cy), .65.dp.toPx())
                }
                val dotR = 1.15.dp.toPx()
                val dotGap = 5.dp.toPx()
                drawCircle(primary.copy(alpha = .62f), dotR, Offset(cx - dotGap, cy))
                drawCircle(primary.copy(alpha = .82f), dotR * 1.1f, Offset(cx, cy))
                drawCircle(primary.copy(alpha = .62f), dotR, Offset(cx + dotGap, cy))
            }
        }
        EchoDividerStyle.RadarPulse -> {
            Canvas(modifier = modifier.fillMaxWidth().height(9.dp)) {
                val cy = size.height * .5f
                val cx = size.width * .5f
                val pulseHalf = 8.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
                if (cx > pulseHalf + 4.dp.toPx()) {
                    drawLine(color, Offset(0f, cy), Offset(cx - pulseHalf, cy), .8.dp.toPx(), pathEffect = dash)
                    drawLine(color, Offset(cx + pulseHalf, cy), Offset(size.width, cy), .8.dp.toPx(), pathEffect = dash)
                }
                val p = Path().apply {
                    moveTo(cx - pulseHalf, cy)
                    lineTo(cx - 3.2.dp.toPx(), cy)
                    lineTo(cx - 1.2.dp.toPx(), cy - 3.2.dp.toPx())
                    lineTo(cx + 1.2.dp.toPx(), cy + 3.2.dp.toPx())
                    lineTo(cx + 3.2.dp.toPx(), cy)
                    lineTo(cx + pulseHalf, cy)
                }
                drawPath(p, color = primary.copy(alpha = .82f), style = Stroke(width = 1.05.dp.toPx()))
                drawCircle(secondary.copy(alpha = .78f), 1.1.dp.toPx(), Offset(cx - 1.2.dp.toPx(), cy - 3.2.dp.toPx()))
            }
        }
        EchoDividerStyle.CeramicWave -> {
            // 青瓷：玉釉双翼涟漪弧 + 中央冰裂玉环与暖金芯点
            Canvas(modifier = modifier.fillMaxWidth().height(9.dp)) {
                val cy = size.height * .5f
                val cx = size.width * .5f
                val gap = 11.dp.toPx()
                if (cx > gap) {
                    drawLine(color, Offset(0f, cy), Offset(cx - gap, cy), .7.dp.toPx())
                    drawLine(color, Offset(cx + gap, cy), Offset(size.width, cy), .7.dp.toPx())
                }
                val r = 2.6.dp.toPx()
                drawCircle(primary.copy(alpha = .66f), r, Offset(cx, cy), style = Stroke(width = .85.dp.toPx()))
                drawCircle(secondary.copy(alpha = .76f), 1.dp.toPx(), Offset(cx, cy))
                val waveR = 5.5.dp.toPx()
                drawArc(
                    color = primary.copy(alpha = .40f),
                    startAngle = 145f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - waveR, cy - waveR),
                    size = Size(waveR * 2f, waveR * 2f),
                    style = Stroke(width = .65.dp.toPx())
                )
                drawArc(
                    color = primary.copy(alpha = .40f),
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - waveR, cy - waveR),
                    size = Size(waveR * 2f, waveR * 2f),
                    style = Stroke(width = .65.dp.toPx())
                )
            }
        }
        EchoDividerStyle.GiltDoubleRule -> {
            Canvas(modifier = modifier.fillMaxWidth().height(8.dp)) {
                val topY = 1.8.dp.toPx()
                val bottomY = 6.dp.toPx()
                val cx = size.width * .5f
                val cy = (topY + bottomY) * .5f
                drawLine(secondary.copy(alpha = .62f), Offset(0f, topY), Offset(size.width, topY), .95.dp.toPx())
                drawLine(primary.copy(alpha = .50f), Offset(0f, bottomY), Offset(size.width, bottomY), .65.dp.toPx())
                val d = 2.6.dp.toPx()
                val knot = Path().apply {
                    moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
                }
                drawPath(knot, color = secondary.copy(alpha = .80f))
                drawCircle(primary.copy(alpha = .72f), 1.dp.toPx(), Offset(cx - 7.dp.toPx(), cy))
                drawCircle(primary.copy(alpha = .72f), 1.dp.toPx(), Offset(cx + 7.dp.toPx(), cy))
            }
        }
        EchoDividerStyle.DoubleRule -> {
            Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
                val topY = 1.2.dp.toPx()
                val bottomY = 4.4.dp.toPx()
                drawLine(color, Offset(0f, topY), Offset(size.width, topY), 1.4.dp.toPx())
                drawLine(
                    color.copy(alpha = (color.alpha * 0.8f).coerceIn(0.15f, 1f)),
                    Offset(0f, bottomY),
                    Offset(size.width, bottomY),
                    0.65.dp.toPx()
                )
                drawCircle(primary.copy(alpha = 0.65f), 1.1.dp.toPx(), Offset(size.width * .5f, (topY + bottomY) * .5f))
            }
        }
        EchoDividerStyle.DashedTick -> {
            // 蓝图专属：工程虚线尺寸标注 + 两端 45° 建筑斜刻 + 中心准星
            Canvas(modifier = modifier.fillMaxWidth().height(8.dp)) {
                val cy = size.height * 0.5f
                val cx = size.width * 0.5f
                val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                val gap = 9.dp.toPx()
                if (cx > gap) {
                    drawLine(color, Offset(3.dp.toPx(), cy), Offset(cx - gap, cy), 0.8.dp.toPx(), pathEffect = dash)
                    drawLine(color, Offset(cx + gap, cy), Offset(size.width - 3.dp.toPx(), cy), 0.8.dp.toPx(), pathEffect = dash)
                } else {
                    drawLine(color, Offset(0f, cy), Offset(size.width, cy), 0.8.dp.toPx(), pathEffect = dash)
                }
                val slash = 2.6.dp.toPx()
                drawLine(primary.copy(alpha = 0.68f), Offset(0.5.dp.toPx(), cy + slash), Offset(0.5.dp.toPx() + slash * 1.4f, cy - slash), 0.9.dp.toPx())
                drawLine(primary.copy(alpha = 0.68f), Offset(size.width - 0.5.dp.toPx() - slash * 1.4f, cy + slash), Offset(size.width - 0.5.dp.toPx(), cy - slash), 0.9.dp.toPx())
                val r = 2.8.dp.toPx()
                drawLine(primary.copy(alpha = 0.72f), Offset(cx - r, cy), Offset(cx + r, cy), 1.dp.toPx())
                drawLine(primary.copy(alpha = 0.72f), Offset(cx, cy - r), Offset(cx, cy + r), 1.dp.toPx())
                drawCircle(secondary.copy(alpha = 0.72f), 1.dp.toPx(), Offset(cx, cy))
            }
        }
        EchoDividerStyle.HeavyEditorial -> {
            // 墨白专属：瑞士粗版式横线 + 左端实心锚块 + 下方精密辅助细线
            Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
                val topY = 1.6.dp.toPx()
                drawLine(color, Offset(0f, topY), Offset(size.width, topY), 1.8.dp.toPx())
                drawRect(
                    color = primary.copy(alpha = 0.85f),
                    topLeft = Offset(0f, 0.3.dp.toPx()),
                    size = Size(22.dp.toPx(), 2.6.dp.toPx())
                )
                drawLine(color.copy(alpha = (color.alpha * .55f).coerceIn(.12f, 1f)), Offset(0f, 5.dp.toPx()), Offset(size.width * .42f, 5.dp.toPx()), .6.dp.toPx())
            }
        }
        EchoDividerStyle.BauhausTriad -> {
            // 构型专属：结构黑线 + 左侧红蓝黄三原色阶梯几何块 + 右端方形锚点
            Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
                val cy = size.height * .5f
                drawLine(color, Offset(0f, cy), Offset(size.width, cy), 1.6.dp.toPx())
                val h = 3.4.dp.toPx()
                val top = cy - h * .5f
                drawRect(primary.copy(alpha = .94f), Offset(0f, top), Size(14.dp.toPx(), h))
                drawRect(secondary.copy(alpha = .90f), Offset(14.dp.toPx(), top), Size(8.dp.toPx(), h))
                drawRect(tertiary.copy(alpha = .94f), Offset(22.dp.toPx(), top), Size(5.dp.toPx(), h))
                if (size.width > 40.dp.toPx()) {
                    drawRect(primary.copy(alpha = .82f), Offset(size.width - h, top), Size(h, h))
                }
            }
        }
        EchoDividerStyle.LiteraryOrnament -> {
            // 毛边文库专属：典籍章节尾线 + 中央书叶菱饰与双侧细点
            Canvas(modifier = modifier.fillMaxWidth().height(9.dp)) {
                val cy = size.height * 0.5f
                val cx = size.width * 0.5f
                val gap = 12.dp.toPx()
                if (cx > gap) {
                    drawLine(color, Offset(0f, cy), Offset(cx - gap, cy), 0.75.dp.toPx())
                    drawLine(color, Offset(cx + gap, cy), Offset(size.width, cy), 0.75.dp.toPx())
                } else {
                    drawLine(color, Offset(0f, cy), Offset(size.width, cy), 0.75.dp.toPx())
                }
                val d = 2.7.dp.toPx()
                val fleuron = Path().apply {
                    moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
                }
                drawPath(fleuron, color = primary.copy(alpha = 0.68f))
                drawCircle(secondary.copy(alpha = 0.58f), 1.dp.toPx(), Offset(cx - 6.5.dp.toPx(), cy))
                drawCircle(secondary.copy(alpha = 0.58f), 1.dp.toPx(), Offset(cx + 6.5.dp.toPx(), cy))
            }
        }
        EchoDividerStyle.FolioSectionRule -> {
            // 拾页专属：校勘细双翼线 + 中央朱墨双柱节标与古金点
            Canvas(modifier = modifier.fillMaxWidth().height(9.dp)) {
                val cy = size.height * 0.5f
                val cx = size.width * 0.5f
                val gap = 10.dp.toPx()
                if (cx > gap) {
                    drawLine(color, Offset(0f, cy), Offset(cx - gap, cy), 0.7.dp.toPx())
                    drawLine(color, Offset(cx + gap, cy), Offset(size.width, cy), 0.7.dp.toPx())
                }
                drawLine(primary.copy(alpha = .75f), Offset(cx - 1.5.dp.toPx(), cy - 3.dp.toPx()), Offset(cx - 1.5.dp.toPx(), cy + 3.dp.toPx()), 1.dp.toPx())
                drawLine(primary.copy(alpha = .75f), Offset(cx + 1.5.dp.toPx(), cy - 3.dp.toPx()), Offset(cx + 1.5.dp.toPx(), cy + 3.dp.toPx()), 1.dp.toPx())
                drawCircle(secondary.copy(alpha = .70f), 1.1.dp.toPx(), Offset(cx - 5.5.dp.toPx(), cy))
                drawCircle(secondary.copy(alpha = .70f), 1.1.dp.toPx(), Offset(cx + 5.5.dp.toPx(), cy))
            }
        }
        EchoDividerStyle.NauticalRhumb -> {
            // 夜航专属：航程虚线 + 四分经度铜刻 + 中央镂空罗盘菱星
            Canvas(modifier = modifier.fillMaxWidth().height(9.dp)) {
                val cy = size.height * 0.5f
                val cx = size.width * 0.5f
                val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 3.5.dp.toPx()), 0f)
                val gap = 10.dp.toPx()
                if (cx > gap) {
                    drawLine(color, Offset(0f, cy), Offset(cx - gap, cy), 0.75.dp.toPx(), pathEffect = dash)
                    drawLine(color, Offset(cx + gap, cy), Offset(size.width, cy), 0.75.dp.toPx(), pathEffect = dash)
                    val q1 = size.width * .25f
                    val q3 = size.width * .75f
                    drawLine(secondary.copy(alpha = .60f), Offset(q1, cy - 2.dp.toPx()), Offset(q1, cy + 2.dp.toPx()), .75.dp.toPx())
                    drawLine(secondary.copy(alpha = .60f), Offset(q3, cy - 2.dp.toPx()), Offset(q3, cy + 2.dp.toPx()), .75.dp.toPx())
                }
                val d = 3.2.dp.toPx()
                val compass = Path().apply {
                    moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
                }
                drawPath(compass, color = primary.copy(alpha = .74f), style = Stroke(width = .9.dp.toPx()))
                drawCircle(secondary.copy(alpha = .82f), 1.1.dp.toPx(), Offset(cx, cy))
            }
        }
        EchoDividerStyle.CatalogRule -> {
            Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
                val bottomY = size.height - 1.dp.toPx()
                drawLine(color, Offset(0f, bottomY), Offset(size.width, bottomY), 0.9.dp.toPx())
                drawRect(
                    color = primary.copy(alpha = 0.50f),
                    topLeft = Offset(0f, bottomY - 3.dp.toPx()),
                    size = Size(16.dp.toPx(), 3.dp.toPx())
                )
                drawLine(primary.copy(alpha = 0.78f), Offset(0f, bottomY - 3.5.dp.toPx()), Offset(16.dp.toPx(), bottomY - 3.5.dp.toPx()), 0.8.dp.toPx())
            }
        }
        EchoDividerStyle.FilmTrack -> {
            Canvas(modifier = modifier.fillMaxWidth().height(7.dp)) {
                val cy = size.height * 0.5f
                drawLine(color, Offset(0f, cy), Offset(size.width, cy), 0.8.dp.toPx())
                val step = 12.dp.toPx()
                var x = 6.dp.toPx()
                var idx = 0
                while (x < size.width - 4.dp.toPx()) {
                    val isMajor = idx % 4 == 0
                    val tickHalf = if (isMajor) 2.6.dp.toPx() else 1.5.dp.toPx()
                    drawLine(
                        if (isMajor) primary.copy(alpha = 0.62f) else secondary.copy(alpha = 0.48f),
                        Offset(x, cy - tickHalf),
                        Offset(x, cy + tickHalf),
                        if (isMajor) 1.dp.toPx() else 0.8.dp.toPx()
                    )
                    x += step
                    idx++
                }
            }
        }
    }
}

/**
 * 首页顶部品牌字标与主题版头：根据主题风格呈现双线报头、胶片场记、蓝图图签等版式细节。
 */
@Composable
fun EchoThemedWordmark(
    workbench: Boolean,
    modifier: Modifier = Modifier
) {
    val style = LocalEchoThemeStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val sectionLabel = if (workbench) "会话工作台" else "会话"

    when (style.headerStyle) {
        EchoHeaderStyle.NewspaperMasthead -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.fillMaxWidth(0.80f).height(1.dp).background(onBg.copy(alpha = 0.55f)))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 3.5.sp),
                        color = onBg
                    )
                    Text(
                        text = "◆ 晨刊 · EDITION · $sectionLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Box(Modifier.fillMaxWidth(0.80f).height(1.5.dp).background(onBg.copy(alpha = 0.72f)))
                Box(Modifier.fillMaxWidth(0.80f).height(0.6.dp).background(primary.copy(alpha = 0.68f)))
            }
        }
        EchoHeaderStyle.CinemaSlate -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // 经典场记板斜纹顶条
                    Canvas(Modifier.size(width = 48.dp, height = 4.dp)) {
                        clipRect {
                            drawRect(primary.copy(alpha = .82f))
                            val band = 5.dp.toPx()
                            var sx = -band
                            while (sx < size.width + band) {
                                val p = Path().apply {
                                    moveTo(sx, size.height)
                                    lineTo(sx + band * .55f, 0f)
                                    lineTo(sx + band, 0f)
                                    lineTo(sx + band * .45f, size.height)
                                    close()
                                }
                                drawPath(p, color = secondary)
                                sx += band * 1.4f
                            }
                        }
                    }
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 3.sp),
                        color = onBg
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.8.dp, secondary.copy(alpha = 0.58f))
                ) {
                    Text(
                        text = "REEL · $sectionLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        EchoHeaderStyle.BlueprintSpec -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ECHO // DWG-01",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                        color = onBg
                    )
                    Text(
                        text = "[$sectionLabel]",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary
                    )
                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(secondary))
                }
                Canvas(Modifier.fillMaxWidth(0.74f).height(5.dp)) {
                    val cy = size.height * .5f
                    drawLine(primary.copy(alpha = 0.62f), Offset(0f, cy), Offset(size.width, cy), 0.8.dp.toPx())
                    drawLine(primary.copy(alpha = 0.78f), Offset(0f, 0f), Offset(0f, size.height), 0.9.dp.toPx())
                    drawLine(primary.copy(alpha = 0.78f), Offset(size.width, 0f), Offset(size.width, size.height), 0.9.dp.toPx())
                }
            }
        }
        EchoHeaderStyle.TelemetryHud -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Canvas(Modifier.size(13.dp)) {
                        drawCircle(primary.copy(alpha = .45f), size.minDimension * .46f, center, style = Stroke(width = .9.dp.toPx()))
                        drawCircle(primary, size.minDimension * .20f, center)
                    }
                    Text(
                        text = "ECHO :: RADAR",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                        color = onBg
                    )
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondary
                    )
                }
                Canvas(Modifier.width(92.dp).height(2.dp)) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx()), 0f)
                    drawLine(primary.copy(alpha = .48f), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), .8.dp.toPx(), pathEffect = dash)
                }
            }
        }
        EchoHeaderStyle.BauhausBar -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(primary))
                        Box(Modifier.size(7.dp).background(secondary))
                        Canvas(Modifier.size(8.dp)) {
                            val tri = Path().apply {
                                moveTo(size.width * 0.5f, 0f)
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(tri, color = tertiary)
                        }
                    }
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 2.5.sp),
                        color = onBg
                    )
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(56.dp).height(2.2.dp).background(onBg))
                    Box(Modifier.width(12.dp).height(2.2.dp).background(primary))
                    Box(Modifier.width(7.dp).height(2.2.dp).background(secondary))
                    Box(Modifier.width(5.dp).height(2.2.dp).background(tertiary))
                }
            }
        }
        EchoHeaderStyle.SwissEditorial -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 2.2.sp),
                        color = onBg
                    )
                    Text(
                        text = "00 / $sectionLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
                Box(Modifier.width(86.dp).height(2.dp).background(onBg))
                Box(Modifier.width(42.dp).height(0.6.dp).background(muted.copy(alpha = 0.65f)))
            }
        }
        EchoHeaderStyle.NauticalLog -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "ECHO",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 3.2.sp),
                    color = onBg
                )
                Canvas(Modifier.size(11.dp)) {
                    val cx = size.width * .5f
                    val cy = size.height * .5f
                    val r = size.minDimension * .46f
                    val star = Path().apply {
                        moveTo(cx, cy - r); lineTo(cx + r * .36f, cy - r * .36f)
                        lineTo(cx + r, cy); lineTo(cx + r * .36f, cy + r * .36f)
                        lineTo(cx, cy + r); lineTo(cx - r * .36f, cy + r * .36f)
                        lineTo(cx - r, cy); lineTo(cx - r * .36f, cy - r * .36f); close()
                    }
                    drawPath(star, color = secondary)
                    drawCircle(primary, 1.dp.toPx(), Offset(cx, cy))
                }
                Text(
                    text = "LOG · $sectionLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = muted
                )
            }
        }
        EchoHeaderStyle.FolioChapter -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.width(1.dp).height(14.dp).background(primary.copy(alpha = 0.55f)))
                    Text("§", style = MaterialTheme.typography.titleMedium, color = primary)
                    Box(Modifier.width(1.dp).height(14.dp).background(secondary.copy(alpha = 0.45f)))
                }
                Text(
                    text = "ECHO",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp),
                    color = onBg
                )
                Box(Modifier.size(3.dp).clip(CircleShape).background(secondary))
                Text(
                    text = sectionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted
                )
            }
        }
        EchoHeaderStyle.CeladonSeal -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ECHO",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 3.6.sp),
                    color = onBg
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(primary.copy(alpha = 0.10f))
                        .border(1.dp, primary.copy(alpha = 0.74f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("瓷", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = primary)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(2.5.dp)
                            .clip(CircleShape)
                            .background(secondary)
                    )
                }
                Text(sectionLabel, style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        EchoHeaderStyle.LacquerPlaque -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(3.dp).background(secondary))
                    Box(Modifier.width(68.dp).height(0.85.dp).background(secondary.copy(alpha = 0.78f)))
                    Box(Modifier.size(3.dp).background(secondary))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 3.5.sp),
                        color = onBg
                    )
                    Text(sectionLabel, style = MaterialTheme.typography.labelSmall, color = secondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(2.5.dp).background(primary))
                    Box(Modifier.width(68.dp).height(0.85.dp).background(primary.copy(alpha = 0.78f)))
                    Box(Modifier.size(2.5.dp).background(primary))
                }
            }
        }
        EchoHeaderStyle.CatalogueBar -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ECHO",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 2.8.sp),
                    color = onBg
                )
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = primary.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, primary.copy(alpha = 0.48f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(5.dp).border(0.8.dp, primary, CircleShape))
                        Text(
                            text = "CAT · $sectionLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                }
            }
        }
        EchoHeaderStyle.BookPlate -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(1.dp).height(16.dp).background(primary.copy(alpha = 0.45f)))
                Text(
                    text = "— ECHO —",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 2.2.sp),
                    color = onBg
                )
                Box(Modifier.width(1.dp).height(16.dp).background(primary.copy(alpha = 0.45f)))
                Text(sectionLabel, style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        EchoHeaderStyle.VerseSlip -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
                    Box(Modifier.width(1.8.dp).height(18.dp).background(primary.copy(alpha = 0.72f)))
                    Box(Modifier.width(0.8.dp).height(18.dp).background(secondary.copy(alpha = 0.45f)))
                }
                Text(
                    text = "E C H O ·",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 2.sp),
                    color = onBg
                )
                Text(sectionLabel, style = MaterialTheme.typography.labelSmall, color = muted)
            }
        }
        EchoHeaderStyle.AiryHorizon -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal, letterSpacing = 4.2.sp),
                        color = onBg
                    )
                    Text(sectionLabel, style = MaterialTheme.typography.labelSmall, color = primary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .width(56.dp)
                            .height(0.85.dp)
                            .background(Brush.horizontalGradient(listOf(primary.copy(alpha = 0.58f), Color.Transparent)))
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(secondary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(3.5.dp).clip(CircleShape).background(secondary))
                    }
                }
            }
        }
        EchoHeaderStyle.Default -> {
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ECHO",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 4.sp),
                        color = onBg
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.18f))
                            .border(0.75.dp, primary.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(primary)
                        )
                    }
                }
                Text(
                    text = sectionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = muted
                )
            }
        }
    }
}

internal fun formatThemedMessageClock(timestamp: Long, metaStyle: EchoMessageMetaStyle): String = when (metaStyle) {
    EchoMessageMetaStyle.TimecodeSubtitle ->
        "TC " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.Marginalia ->
        "¶ " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.Telemetry ->
        "[" + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp)) + "]"
    EchoMessageMetaStyle.DraftStamp ->
        "DWG " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.AiryNote ->
        "◦ " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.CatalogueStamp ->
        SimpleDateFormat("MM.dd / HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.Logbook ->
        "LOG " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.SwissStamp ->
        SimpleDateFormat("MM.dd · HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.Colophon ->
        "— " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp)) + " —"
    EchoMessageMetaStyle.VerseNote ->
        "· " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.GeometricTag ->
        "■ " + SimpleDateFormat("MM.dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.SealMark ->
        "○ " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.PlaqueStamp ->
        "◆ " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.PressDateline ->
        "ED. " + SimpleDateFormat("MM.dd · HH:mm", Locale.getDefault()).format(Date(timestamp))
    EchoMessageMetaStyle.Default ->
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}

internal fun formatThemedDuration(ms: Long, metaStyle: EchoMessageMetaStyle): String {
    if (metaStyle == EchoMessageMetaStyle.TimecodeSubtitle) {
        val totalTenths = (ms.coerceAtLeast(0L) / 100L)
        val mins = (totalTenths / 600L).coerceAtMost(99L)
        val secs = (totalTenths % 600L) / 10L
        val tenths = totalTenths % 10L
        return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
    }
    return when {
        ms < 1000 -> "${ms}ms"
        ms < 60000 -> "${ms / 1000}s"
        else -> "${ms / 60000}m${(ms % 60000) / 1000}s"
    }
}
