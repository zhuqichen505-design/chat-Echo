package com.aiassistant.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class EchoPaperMaterial {
    None, Deckle, Cotton, Folio, Celadon, Lacquer, Newsprint, ProjectorGrain, SkyMist, IndexStock, NauticalVellum
}

private data class PaperTextureKey(val material: EchoPaperMaterial, val dark: Boolean, val density: Int)
private val paperBrushCache = object : LruCache<PaperTextureKey, ShaderBrush>(24) {
    override fun create(key: PaperTextureKey): ShaderBrush = ShaderBrush(ImageShader(
        createPaperTexture(key.material, key.dark, key.density / 100f).asImageBitmap(),
        TileMode.Repeated, TileMode.Repeated
    ))
}

/** Fixed-seed, low-contrast material drawn below content; it never intercepts touch or text selection. */
@Composable
fun Modifier.echoPaperTexture(enabled: Boolean = true, pageRuling: Boolean = false): Modifier {
    if (!enabled) return this
    val style = LocalEchoThemeStyle.current
    val material = style.paperMaterial
    if (material == EchoPaperMaterial.None && style.surfacePattern == EchoSurfacePattern.None) return this
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < .5f
    val density = (LocalDensity.current.density * 100).roundToInt().coerceIn(50, 400)
    val brush = if (material == EchoPaperMaterial.None) null else remember(material, dark, density) {
        requireNotNull(paperBrushCache.get(PaperTextureKey(material, dark, density)))
    }
    val minorGrid = colors.outlineVariant.copy(alpha = if (dark) .22f else .16f)
    val majorGrid = colors.primary.copy(alpha = if (dark) .14f else .09f)
    val folioRule = colors.onSurface.copy(alpha = if (dark) .055f else .045f)
    val crackleLine = colors.primary.copy(alpha = if (dark) .075f else .065f)
    val crackleGilt = colors.secondary.copy(alpha = if (dark) .065f else .055f)
    val draftMinor = colors.outlineVariant.copy(alpha = if (dark) .17f else .22f)
    val draftMajor = colors.primary.copy(alpha = if (dark) .16f else .12f)
    val draftCross = colors.primary.copy(alpha = if (dark) .32f else .24f)
    val lacquerRuleOuter = colors.secondary.copy(alpha = if (dark) .16f else .14f)
    val lacquerRuleInner = colors.primary.copy(alpha = if (dark) .11f else .09f)
    val registerMark = colors.primary.copy(alpha = if (dark) .14f else .11f)
    val registerAccent = colors.secondary.copy(alpha = if (dark) .16f else .12f)
    val scanline = colors.onSurface.copy(alpha = if (dark) .022f else .018f)
    val sprocketTick = colors.secondary.copy(alpha = if (dark) .12f else .09f)
    val skyCurrent = colors.primary.copy(alpha = if (dark) .12f else .09f)
    val skyCurrentSoft = colors.secondary.copy(alpha = if (dark) .09f else .07f)
    val indexTabRule = colors.primary.copy(alpha = if (dark) .22f else .16f)
    val chartLine = colors.primary.copy(alpha = if (dark) .10f else .075f)
    val chartTick = colors.secondary.copy(alpha = if (dark) .18f else .14f)
    val swissGuide = colors.onSurface.copy(alpha = if (dark) .065f else .055f)
    val letterRule = colors.primary.copy(alpha = if (dark) .12f else .095f)
    val bauhausPrimary = colors.primary.copy(alpha = if (dark) .16f else .12f)
    val bauhausSecondary = colors.secondary.copy(alpha = if (dark) .16f else .12f)
    val bauhausTertiary = colors.tertiary.copy(alpha = if (dark) .18f else .14f)
    val deckleEdge = colors.outlineVariant.copy(alpha = if (dark) .16f else .14f)
    val indexRule = colors.onSurface.copy(alpha = if (dark) .042f else .038f)
    return drawBehind {
        brush?.let { drawRect(it) }
        if (style.surfacePattern == EchoSurfacePattern.SkyCurrents && pageRuling) {
            // 晴空：高空双层气流曲线 + 右上角微弱晨光日晕虚弧
            val upper = Path().apply {
                moveTo(-size.width * .05f, size.height * .18f)
                cubicTo(size.width * .24f, size.height * .12f, size.width * .55f, size.height * .26f, size.width * 1.05f, size.height * .17f)
            }
            val upperCompanion = Path().apply {
                moveTo(-size.width * .05f, size.height * .18f + 11.dp.toPx())
                cubicTo(size.width * .26f, size.height * .12f + 13.dp.toPx(), size.width * .57f, size.height * .26f + 9.dp.toPx(), size.width * 1.05f, size.height * .17f + 11.dp.toPx())
            }
            val middle = Path().apply {
                moveTo(-size.width * .08f, size.height * .52f)
                cubicTo(size.width * .25f, size.height * .59f, size.width * .62f, size.height * .43f, size.width * 1.08f, size.height * .51f)
            }
            val lower = Path().apply {
                moveTo(-size.width * .04f, size.height * .79f)
                cubicTo(size.width * .33f, size.height * .73f, size.width * .66f, size.height * .86f, size.width * 1.04f, size.height * .76f)
            }
            val stroke = Stroke(width = .75.dp.toPx())
            val companionStroke = Stroke(width = .5.dp.toPx())
            drawPath(upper, skyCurrent, style = stroke)
            drawPath(upperCompanion, skyCurrentSoft.copy(alpha = skyCurrentSoft.alpha * .65f), style = companionStroke)
            drawPath(middle, skyCurrentSoft, style = stroke)
            drawPath(lower, skyCurrent, style = stroke)
            val haloCenter = Offset(size.width - 20.dp.toPx(), 42.dp.toPx())
            val haloDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()), 0f)
            drawCircle(
                color = skyCurrentSoft.copy(alpha = skyCurrentSoft.alpha * .78f),
                radius = 48.dp.toPx(),
                center = haloCenter,
                style = Stroke(width = .6.dp.toPx(), pathEffect = haloDash)
            )
            drawCircle(
                color = skyCurrent.copy(alpha = skyCurrent.alpha * .52f),
                radius = 74.dp.toPx(),
                center = haloCenter,
                style = Stroke(width = .5.dp.toPx(), pathEffect = haloDash)
            )
        }
        if (style.surfacePattern == EchoSurfacePattern.IndexCatalogue && pageRuling) {
            // 目录索引卡：左缘朱红双栏线 + 顶部朱红题栏线 + 26dp 横格 + 右侧四枚阶梯挂签 + 底部中央归档圆孔
            var rowY = 54.dp.toPx()
            drawLine(indexTabRule.copy(alpha = indexTabRule.alpha * .78f), Offset(0f, rowY), Offset(size.width, rowY), .85.dp.toPx())
            drawLine(indexTabRule.copy(alpha = indexTabRule.alpha * .38f), Offset(0f, rowY + 2.5.dp.toPx()), Offset(size.width, rowY + 2.5.dp.toPx()), .45.dp.toPx())
            val marginX = 18.dp.toPx()
            drawLine(indexTabRule.copy(alpha = indexTabRule.alpha * .45f), Offset(marginX, 0f), Offset(marginX, size.height), .6.dp.toPx())
            drawLine(indexTabRule.copy(alpha = indexTabRule.alpha * .24f), Offset(marginX + 2.5.dp.toPx(), 0f), Offset(marginX + 2.5.dp.toPx(), size.height), .45.dp.toPx())
            val rowStep = 26.dp.toPx()
            rowY += rowStep
            while (rowY < size.height) {
                drawLine(indexRule, Offset(0f, rowY), Offset(size.width, rowY), .5.dp.toPx())
                rowY += rowStep
            }
            val tabWidth = 10.dp.toPx()
            val tabHeight = 24.dp.toPx()
            val right = size.width - 3.dp.toPx()
            repeat(4) { index ->
                val top = size.height * (.12f + index * .16f)
                if (top + tabHeight < size.height) {
                    drawRoundRect(
                        color = indexTabRule,
                        topLeft = Offset(right - tabWidth, top),
                        size = Size(tabWidth, tabHeight),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(width = .65.dp.toPx())
                    )
                    drawLine(
                        color = indexTabRule.copy(alpha = indexTabRule.alpha * .7f),
                        start = Offset(right - tabWidth + 2.5.dp.toPx(), top + tabHeight * .5f),
                        end = Offset(right - 2.5.dp.toPx(), top + tabHeight * .5f),
                        strokeWidth = .55.dp.toPx()
                    )
                }
            }
            if (size.height > 120.dp.toPx() && size.width > 80.dp.toPx()) {
                val punchCenter = Offset(size.width * .5f, size.height - 20.dp.toPx())
                drawCircle(indexTabRule.copy(alpha = indexTabRule.alpha * .65f), 6.dp.toPx(), punchCenter, style = Stroke(width = .7.dp.toPx()))
                drawCircle(indexRule.copy(alpha = indexRule.alpha * 1.4f), 8.5.dp.toPx(), punchCenter, style = Stroke(width = .45.dp.toPx()))
            }
        }
        if ((style.surfacePattern == EchoSurfacePattern.FolioMarginalia || material == EchoPaperMaterial.Folio) && pageRuling) {
            // 拾页：书行细横线 + 顶部页眉基线 + 双栏朱墨批注竖线与行首节刻
            val headerY = 44.dp.toPx()
            if (size.height > headerY * 3f) {
                drawLine(colors.primary.copy(alpha = if (dark) .10f else .08f), Offset(20.dp.toPx(), headerY), Offset(size.width - 14.dp.toPx(), headerY), .55.dp.toPx())
            }
            val margin = 20.dp.toPx()
            var y = 28.dp.toPx()
            var lineIdx = 1
            while (y < size.height) {
                drawLine(folioRule, Offset(0f, y), Offset(size.width, y), .5.dp.toPx())
                if (lineIdx % 4 == 0) {
                    drawLine(colors.primary.copy(alpha = if (dark) .16f else .12f), Offset(margin - 4.dp.toPx(), y), Offset(margin, y), .6.dp.toPx())
                }
                y += 28.dp.toPx()
                lineIdx++
            }
            drawLine(colors.primary.copy(alpha = if (dark) .15f else .12f), Offset(margin, 0f), Offset(margin, size.height), .75.dp.toPx())
            drawLine(colors.primary.copy(alpha = if (dark) .085f else .065f), Offset(margin + 3.dp.toPx(), 0f), Offset(margin + 3.dp.toPx(), size.height), .5.dp.toPx())
        }
        if (style.surfacePattern == EchoSurfacePattern.SonarGrid) {
            val step = 24.dp.toPx()
            var x = 0f
            var column = 0
            while (x <= size.width) {
                drawLine(if (column % 5 == 0) majorGrid else minorGrid, Offset(x, 0f), Offset(x, size.height), .5.dp.toPx())
                x += step
                column++
            }
            var y = 0f
            var row = 0
            while (y <= size.height) {
                drawLine(if (row % 5 == 0) majorGrid else minorGrid, Offset(0f, y), Offset(size.width, y), .5.dp.toPx())
                y += step
                row++
            }
            if (pageRuling) {
                // 声呐：右上雷达同心环 + 静态扫描扇区 + 外圈方位刻度 + 回波光点
                val center = Offset((size.width - 28.dp.toPx()).coerceAtLeast(40.dp.toPx()), 96.dp.toPx())
                val outerR = 82.dp.toPx()
                val arcColor = majorGrid.copy(alpha = majorGrid.alpha * .85f)
                val ringStroke = Stroke(width = .65.dp.toPx())
                drawArc(
                    color = colors.primary.copy(alpha = if (dark) .055f else .04f),
                    startAngle = 122f,
                    sweepAngle = 28f,
                    useCenter = true,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f)
                )
                listOf(28.dp.toPx(), 54.dp.toPx(), outerR).forEach { radius ->
                    drawCircle(arcColor, radius, center, style = ringStroke)
                }
                for (deg in 90..210 step 30) {
                    val rad = deg * PI / 180.0
                    val inner = outerR - 4.dp.toPx()
                    drawLine(
                        arcColor.copy(alpha = arcColor.alpha * 1.15f),
                        Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                        Offset(center.x + (cos(rad) * outerR).toFloat(), center.y + (sin(rad) * outerR).toFloat()),
                        .65.dp.toPx()
                    )
                }
                drawLine(arcColor.copy(alpha = arcColor.alpha * .75f), center, Offset(center.x - 68.dp.toPx(), center.y + 42.dp.toPx()), .6.dp.toPx())
                drawLine(arcColor.copy(alpha = arcColor.alpha * .75f), center, Offset(center.x - 42.dp.toPx(), center.y + 72.dp.toPx()), .6.dp.toPx())
                drawCircle(colors.primary.copy(alpha = if (dark) .28f else .20f), 2.dp.toPx(), center)
                drawCircle(colors.secondary.copy(alpha = if (dark) .26f else .18f), 1.8.dp.toPx(), Offset(center.x - 34.dp.toPx(), center.y + 24.dp.toPx()))
                drawCircle(colors.primary.copy(alpha = if (dark) .22f else .16f), 1.5.dp.toPx(), Offset(center.x - 54.dp.toPx(), center.y + 46.dp.toPx()))
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.CeladonCrackle && pageRuling) {
            // 宋瓷冰裂开片网纹：主开片 + 金丝铁线次级细枝 + 顶缘微弱玉釉光泽过渡
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = if (dark) .04f else .035f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * .22f).coerceAtMost(160.dp.toPx())
                )
            )
            val cell = 96.dp.toPx()
            val cols = (size.width / cell).toInt() + 2
            val rows = (size.height / cell).toInt() + 2
            val strokeThin = .65.dp.toPx()
            val strokeHair = .45.dp.toPx()
            fun cellNode(cx: Int, cy: Int): Offset {
                val seed = (cx * 73856093) xor (cy * 19349663) xor 0x5A3C
                val jx = (((seed and 0xFF) / 255f) - 0.5f) * cell * 0.52f
                val jy = ((((seed ushr 8) and 0xFF) / 255f) - 0.5f) * cell * 0.52f
                return Offset(cx * cell + cell * 0.5f + jx, cy * cell + cell * 0.5f + jy)
            }
            for (r in -1..rows) {
                for (c in -1..cols) {
                    val p = cellNode(c, r)
                    val right = cellNode(c + 1, r)
                    val down = cellNode(c, r + 1)
                    val isGiltEdge = ((c * 3 + r * 5) and 7) == 0
                    drawLine(if (isGiltEdge) crackleGilt else crackleLine, p, right, if (isGiltEdge) strokeThin else strokeHair)
                    drawLine(crackleLine, p, down, strokeHair)
                    if (isGiltEdge) {
                        val branchEnd = Offset((p.x + right.x) * 0.5f, (p.y + down.y) * 0.38f + p.y * 0.24f)
                        drawLine(crackleGilt.copy(alpha = crackleGilt.alpha * 0.72f), p, branchEnd, strokeHair)
                    }
                    if (((c + r) and 1) == 0) {
                        val diag = cellNode(c + 1, r + 1)
                        val mid = Offset((p.x + diag.x) * 0.5f, (p.y + diag.y) * 0.5f)
                        drawLine(crackleLine.copy(alpha = crackleLine.alpha * 0.72f), p, mid, strokeHair)
                    }
                }
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.BlueprintDraft) {
            // 精密制图坐标网格 + 十字准星 + 左缘/顶缘 L 形标尺刻度 + 右下微型工程图签框
            val step = 16.dp.toPx()
            val thin = .45.dp.toPx()
            val majorStroke = .7.dp.toPx()
            var x = 0f
            var col = 0
            while (x <= size.width) {
                val isMajor = col % 5 == 0
                drawLine(if (isMajor) draftMajor else draftMinor, Offset(x, 0f), Offset(x, size.height), if (isMajor) majorStroke else thin)
                x += step
                col++
            }
            var y = 0f
            var row = 0
            while (y <= size.height) {
                val isMajor = row % 5 == 0
                drawLine(if (isMajor) draftMajor else draftMinor, Offset(0f, y), Offset(size.width, y), if (isMajor) majorStroke else thin)
                y += step
                row++
            }
            if (pageRuling) {
                val majorStep = step * 5f
                val crossArm = 3.5.dp.toPx()
                var cy = majorStep
                while (cy < size.height) {
                    var cx = majorStep
                    while (cx < size.width) {
                        drawLine(draftCross, Offset(cx - crossArm, cy), Offset(cx + crossArm, cy), majorStroke)
                        drawLine(draftCross, Offset(cx, cy - crossArm), Offset(cx, cy + crossArm), majorStroke)
                        cx += majorStep
                    }
                    cy += majorStep
                }
                // 左缘精密工程标尺刻度
                var tickY = step
                var tickIdx = 1
                while (tickY < size.height) {
                    val tickLen = when {
                        tickIdx % 5 == 0 -> 9.dp.toPx()
                        tickIdx % 2 == 0 -> 5.5.dp.toPx()
                        else -> 3.dp.toPx()
                    }
                    drawLine(
                        if (tickIdx % 5 == 0) draftCross else draftMajor,
                        Offset(0f, tickY),
                        Offset(tickLen, tickY),
                        if (tickIdx % 5 == 0) majorStroke else thin
                    )
                    tickY += step
                    tickIdx++
                }
                // 顶缘水平工程标尺刻度
                var tickX = step
                var hTickIdx = 1
                while (tickX < size.width) {
                    val tickLen = when {
                        hTickIdx % 5 == 0 -> 8.dp.toPx()
                        hTickIdx % 2 == 0 -> 5.dp.toPx()
                        else -> 2.8.dp.toPx()
                    }
                    drawLine(
                        if (hTickIdx % 5 == 0) draftCross else draftMajor,
                        Offset(tickX, 0f),
                        Offset(tickX, tickLen),
                        if (hTickIdx % 5 == 0) majorStroke else thin
                    )
                    tickX += step
                    hTickIdx++
                }
                // 工程图纸右下微缩图签格（3 格 CAD Title Block）与红铅校对点
                val tbW = 72.dp.toPx()
                val tbH = 22.dp.toPx()
                val margin = 10.dp.toPx()
                if (size.width > tbW + margin * 3f && size.height > tbH + margin * 3f) {
                    val left = size.width - margin - tbW
                    val top = size.height - margin - tbH
                    val tbStroke = Stroke(width = .65.dp.toPx())
                    drawRect(draftMajor, Offset(left, top), Size(tbW, tbH), style = tbStroke)
                    drawLine(draftMajor, Offset(left, top + tbH * .5f), Offset(left + tbW, top + tbH * .5f), thin)
                    drawLine(draftMajor, Offset(left + tbW * .42f, top), Offset(left + tbW * .42f, top + tbH), thin)
                    drawCircle(colors.secondary.copy(alpha = if (dark) .28f else .24f), 1.6.dp.toPx(), Offset(left + tbW - 5.dp.toPx(), top + tbH * .25f))
                }
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.NewsRegister && pageRuling) {
            // 报纸印刷对准标记 + 淡三栏报刊分栏线 + 顶部通栏眉线 + 双角十字套准靶标 (⊕)
            val inset = 10.dp.toPx()
            val arm = 8.dp.toPx()
            val stroke = .7.dp.toPx()
            val colRule = colors.onSurface.copy(alpha = if (dark) .045f else .04f)
            val topRuleY = inset + 18.dp.toPx()
            val bottomRuleY = size.height - inset - 18.dp.toPx()
            if (bottomRuleY > topRuleY + 40.dp.toPx()) {
                drawLine(colRule, Offset(inset + 6.dp.toPx(), topRuleY), Offset(size.width - inset - 6.dp.toPx(), topRuleY), .6.dp.toPx())
                drawLine(colRule, Offset(size.width * .34f, topRuleY), Offset(size.width * .34f, bottomRuleY), .55.dp.toPx())
                drawLine(colRule, Offset(size.width * .67f, topRuleY), Offset(size.width * .67f, bottomRuleY), .55.dp.toPx())
            }
            drawLine(registerMark, Offset(inset, inset), Offset(inset + arm, inset), stroke)
            drawLine(registerMark, Offset(inset, inset), Offset(inset, inset + arm), stroke)
            drawLine(registerMark, Offset(size.width - inset - arm, inset), Offset(size.width - inset, inset), stroke)
            drawLine(registerMark, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), stroke)
            drawLine(registerMark, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke)
            drawLine(registerMark, Offset(inset, size.height - inset - arm), Offset(inset, size.height - inset), stroke)
            drawLine(registerMark, Offset(size.width - inset - arm, size.height - inset), Offset(size.width - inset, size.height - inset), stroke)
            drawLine(registerMark, Offset(size.width - inset, size.height - inset - arm), Offset(size.width - inset, size.height - inset), stroke)
            fun drawRegistrationTarget(cx: Float, cy: Float) {
                val r = 2.8.dp.toPx()
                val cross = 4.2.dp.toPx()
                drawCircle(registerMark, radius = r, center = Offset(cx, cy), style = Stroke(width = .55.dp.toPx()))
                drawLine(registerMark, Offset(cx - cross, cy), Offset(cx + cross, cy), .55.dp.toPx())
                drawLine(registerMark, Offset(cx, cy - cross), Offset(cx, cy + cross), .55.dp.toPx())
            }
            drawRegistrationTarget(size.width - inset - 14.dp.toPx(), inset + 4.dp.toPx())
            drawRegistrationTarget(inset + 14.dp.toPx(), size.height - inset - 4.dp.toPx())
            drawCircle(registerAccent, radius = 1.5.dp.toPx(), center = Offset(size.width - inset - 3.dp.toPx(), inset + 4.dp.toPx()))
            drawCircle(registerAccent, radius = 1.5.dp.toPx(), center = Offset(inset + 3.dp.toPx(), size.height - inset - 4.dp.toPx()))
        }
        if (style.surfacePattern == EchoSurfacePattern.FilmScanline && pageRuling) {
            // 胶片细扫描线、上下宽银幕画幅线、片门内角 L 定位标与左右片边主次齿孔刻度
            var scanY = 0f
            while (scanY < size.height) {
                drawLine(scanline, Offset(0f, scanY), Offset(size.width, scanY), 1.dp.toPx())
                scanY += 3.dp.toPx()
            }
            val frameInset = 14.dp.toPx()
            if (size.height > frameInset * 4f && size.width > frameInset * 4f) {
                val frameColor = sprocketTick.copy(alpha = sprocketTick.alpha * .75f)
                drawLine(frameColor, Offset(frameInset, frameInset), Offset(size.width - frameInset, frameInset), .55.dp.toPx())
                drawLine(frameColor, Offset(frameInset, size.height - frameInset), Offset(size.width - frameInset, size.height - frameInset), .55.dp.toPx())
                val gateArm = 7.dp.toPx()
                val gateStroke = .75.dp.toPx()
                val gateColor = colors.primary.copy(alpha = if (dark) .20f else .15f)
                val gxL = frameInset + 4.dp.toPx()
                val gxR = size.width - frameInset - 4.dp.toPx()
                val gyT = frameInset + 4.dp.toPx()
                val gyB = size.height - frameInset - 4.dp.toPx()
                drawLine(gateColor, Offset(gxL, gyT), Offset(gxL + gateArm, gyT), gateStroke)
                drawLine(gateColor, Offset(gxL, gyT), Offset(gxL, gyT + gateArm), gateStroke)
                drawLine(gateColor, Offset(gxR - gateArm, gyT), Offset(gxR, gyT), gateStroke)
                drawLine(gateColor, Offset(gxR, gyT), Offset(gxR, gyT + gateArm), gateStroke)
                drawLine(gateColor, Offset(gxL, gyB), Offset(gxL + gateArm, gyB), gateStroke)
                drawLine(gateColor, Offset(gxL, gyB - gateArm), Offset(gxL, gyB), gateStroke)
                drawLine(gateColor, Offset(gxR - gateArm, gyB), Offset(gxR, gyB), gateStroke)
                drawLine(gateColor, Offset(gxR, gyB - gateArm), Offset(gxR, gyB), gateStroke)
            }
            val step = 20.dp.toPx()
            var tickY = 12.dp.toPx()
            var idx = 0
            while (tickY < size.height) {
                val isMajor = idx % 4 == 0
                val tickLength = if (isMajor) 5.5.dp.toPx() else 3.dp.toPx()
                val tickW = if (isMajor) .8.dp.toPx() else .55.dp.toPx()
                drawLine(sprocketTick, Offset(0f, tickY), Offset(tickLength, tickY), tickW)
                drawLine(sprocketTick, Offset(size.width - tickLength, tickY), Offset(size.width, tickY), tickW)
                tickY += step
                idx++
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.LacquerFrame && pageRuling) {
            // 漆匣双线描金页框 + 四角完整阶梯回纹折角 + 天地中央描金菱扣
            val outerInset = 8.dp.toPx()
            val innerInset = 11.5.dp.toPx()
            val stroke = .65.dp.toPx()
            drawLine(lacquerRuleOuter, Offset(outerInset, 0f), Offset(outerInset, size.height), stroke)
            drawLine(lacquerRuleInner, Offset(innerInset, 0f), Offset(innerInset, size.height), stroke * 0.8f)
            drawLine(lacquerRuleOuter, Offset(size.width - outerInset, 0f), Offset(size.width - outerInset, size.height), stroke)
            drawLine(lacquerRuleInner, Offset(size.width - innerInset, 0f), Offset(size.width - innerInset, size.height), stroke * 0.8f)
            val cornerY = 14.dp.toPx()
            val returnLen = 18.dp.toPx()
            val stepDrop = 5.dp.toPx()
            val stepBack = 6.dp.toPx()
            if (size.height > cornerY * 4f && size.width > outerInset * 6f) {
                fun drawFretCorner(x0: Float, y0: Float, dirX: Float, dirY: Float) {
                    val p = Path().apply {
                        moveTo(x0, y0)
                        lineTo(x0 + dirX * returnLen, y0)
                        lineTo(x0 + dirX * returnLen, y0 + dirY * stepDrop)
                        lineTo(x0 + dirX * (returnLen - stepBack), y0 + dirY * stepDrop)
                    }
                    drawPath(p, color = lacquerRuleOuter, style = Stroke(width = stroke))
                }
                drawFretCorner(outerInset, cornerY, 1f, 1f)
                drawFretCorner(size.width - outerInset, cornerY, -1f, 1f)
                drawFretCorner(outerInset, size.height - cornerY, 1f, -1f)
                drawFretCorner(size.width - outerInset, size.height - cornerY, -1f, -1f)
                val cx = size.width * .5f
                val d = 2.6.dp.toPx()
                listOf(cornerY, size.height - cornerY).forEach { cy ->
                    val clasp = Path().apply {
                        moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
                    }
                    drawPath(clasp, color = lacquerRuleOuter.copy(alpha = lacquerRuleOuter.alpha * 1.1f), style = Stroke(width = stroke))
                }
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.NauticalChart && pageRuling) {
            // 航海图经纬线 + 经纬交点铜刻 + 顶缘经度尺 + 右缘航程刻度 + 右下双环八向罗盘与航向弧
            val stroke = .55.dp.toPx()
            val step = 64.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(chartLine, Offset(x, 0f), Offset(x, size.height), stroke)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(chartLine, Offset(0f, y), Offset(size.width, y), stroke)
                var ix = step
                while (ix < size.width) {
                    drawLine(chartTick.copy(alpha = chartTick.alpha * .55f), Offset(ix - 2.dp.toPx(), y), Offset(ix + 2.dp.toPx(), y), stroke)
                    drawLine(chartTick.copy(alpha = chartTick.alpha * .55f), Offset(ix, y - 2.dp.toPx()), Offset(ix, y + 2.dp.toPx()), stroke)
                    ix += step
                }
                y += step
            }
            var tickX = 16.dp.toPx()
            var xIdx = 0
            while (tickX < size.width) {
                val len = if (xIdx % 4 == 0) 6.dp.toPx() else 3.dp.toPx()
                drawLine(chartTick.copy(alpha = chartTick.alpha * .82f), Offset(tickX, 0f), Offset(tickX, len), stroke)
                tickX += 16.dp.toPx()
                xIdx++
            }
            var tickY = 16.dp.toPx()
            var idx = 0
            while (tickY < size.height) {
                val len = if (idx % 4 == 0) 7.dp.toPx() else 3.5.dp.toPx()
                drawLine(chartTick, Offset(size.width - len, tickY), Offset(size.width, tickY), stroke)
                tickY += 16.dp.toPx()
                idx++
            }
            val cx = (size.width - 36.dp.toPx()).coerceAtLeast(24.dp.toPx())
            val cy = (size.height - 56.dp.toPx()).coerceAtLeast(24.dp.toPx())
            val r = 15.dp.toPx()
            // 从罗盘延伸的极淡大圆航向弧线
            val rhumbDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()), 0f)
            drawCircle(chartTick.copy(alpha = chartTick.alpha * .36f), r * 3.4f, Offset(cx, cy), style = Stroke(width = stroke, pathEffect = rhumbDash))
            drawCircle(chartTick.copy(alpha = chartTick.alpha * .7f), r, Offset(cx, cy), style = Stroke(width = stroke))
            drawCircle(chartTick.copy(alpha = chartTick.alpha * .45f), r * .62f, Offset(cx, cy), style = Stroke(width = stroke * .8f))
            drawLine(chartTick, Offset(cx - r * 1.25f, cy), Offset(cx + r * 1.25f, cy), stroke)
            drawLine(chartTick, Offset(cx, cy - r * 1.25f), Offset(cx, cy + r * 1.25f), stroke)
            val diag = r * .78f
            val diagColor = chartTick.copy(alpha = chartTick.alpha * .55f)
            drawLine(diagColor, Offset(cx - diag, cy - diag), Offset(cx + diag, cy + diag), stroke * .8f)
            drawLine(diagColor, Offset(cx - diag, cy + diag), Offset(cx + diag, cy - diag), stroke * .8f)
            val northTri = Path().apply {
                moveTo(cx, cy - r * 1.38f)
                lineTo(cx - 2.3.dp.toPx(), cy - r * 1.02f)
                lineTo(cx + 2.3.dp.toPx(), cy - r * 1.02f)
                close()
            }
            drawPath(northTri, color = chartTick)
        }
        if (style.surfacePattern == EchoSurfacePattern.SwissGrid && pageRuling) {
            // 瑞士国际主义四栏版式基准线、顶部基线横尺、上下页边刻度与模块交点准星
            val stroke = .5.dp.toPx()
            val margin = 12.dp.toPx()
            val usable = (size.width - margin * 2f).coerceAtLeast(1f)
            val moduleY = 96.dp.toPx()
            if (size.height > 80.dp.toPx()) {
                drawLine(swissGuide.copy(alpha = swissGuide.alpha * 1.15f), Offset(margin, 48.dp.toPx()), Offset(size.width - margin, 48.dp.toPx()), stroke)
            }
            for (i in 0..4) {
                val gx = margin + usable * (i / 4f)
                drawLine(swissGuide, Offset(gx, 0f), Offset(gx, size.height), stroke)
                drawLine(swissGuide.copy(alpha = swissGuide.alpha * 1.8f), Offset(gx, 0f), Offset(gx, 8.dp.toPx()), stroke * 1.4f)
                drawLine(swissGuide.copy(alpha = swissGuide.alpha * 1.8f), Offset(gx, size.height - 8.dp.toPx()), Offset(gx, size.height), stroke * 1.4f)
                var my = moduleY
                while (my < size.height) {
                    drawLine(swissGuide.copy(alpha = swissGuide.alpha * 1.5f), Offset(gx - 3.dp.toPx(), my), Offset(gx + 3.dp.toPx(), my), stroke)
                    my += moduleY
                }
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.LetterColumns && pageRuling) {
            // 棉纸诗笺：左右乌丝栏直行界栏 + 天地眉线 + 四角古典折角回钩 + 极淡诗行纵线
            val inset = 11.dp.toPx()
            val stroke = .6.dp.toPx()
            val cap = 5.dp.toPx()
            val hook = 3.dp.toPx()
            val vPad = 14.dp.toPx()
            if (size.width > inset * 4f && size.height > vPad * 3f) {
                val innerStanza = letterRule.copy(alpha = letterRule.alpha * .28f)
                drawLine(innerStanza, Offset(size.width * .34f, vPad + 6.dp.toPx()), Offset(size.width * .34f, size.height - vPad - 6.dp.toPx()), .45.dp.toPx())
                drawLine(innerStanza, Offset(size.width * .66f, vPad + 6.dp.toPx()), Offset(size.width * .66f, size.height - vPad - 6.dp.toPx()), .45.dp.toPx())
                drawLine(letterRule.copy(alpha = letterRule.alpha * .48f), Offset(inset, vPad), Offset(size.width - inset, vPad), stroke * .8f)
                drawLine(letterRule.copy(alpha = letterRule.alpha * .48f), Offset(inset, size.height - vPad), Offset(size.width - inset, size.height - vPad), stroke * .8f)
                drawLine(letterRule, Offset(inset, vPad), Offset(inset, size.height - vPad), stroke)
                drawLine(letterRule, Offset(size.width - inset, vPad), Offset(size.width - inset, size.height - vPad), stroke)
                // 四角古典折角端头
                drawLine(letterRule, Offset(inset - cap * .4f, vPad), Offset(inset + cap * .6f, vPad), stroke)
                drawLine(letterRule, Offset(inset + cap * .6f, vPad), Offset(inset + cap * .6f, vPad + hook), stroke * .8f)
                drawLine(letterRule, Offset(size.width - inset - cap * .6f, vPad), Offset(size.width - inset + cap * .4f, vPad), stroke)
                drawLine(letterRule, Offset(size.width - inset - cap * .6f, vPad), Offset(size.width - inset - cap * .6f, vPad + hook), stroke * .8f)
                drawLine(letterRule, Offset(inset - cap * .4f, size.height - vPad), Offset(inset + cap * .6f, size.height - vPad), stroke)
                drawLine(letterRule, Offset(inset + cap * .6f, size.height - vPad - hook), Offset(inset + cap * .6f, size.height - vPad), stroke * .8f)
                drawLine(letterRule, Offset(size.width - inset - cap * .6f, size.height - vPad), Offset(size.width - inset + cap * .4f, size.height - vPad), stroke)
                drawLine(letterRule, Offset(size.width - inset - cap * .6f, size.height - vPad - hook), Offset(size.width - inset - cap * .6f, size.height - vPad), stroke * .8f)
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.BauhausGeometry && pageRuling) {
            // 构型：左边栏几何轴线与刻度、红蓝原色页边块、右上构图对角线与空心方格、左下包豪斯黄空心圆环
            val axisX = 10.dp.toPx()
            drawLine(bauhausPrimary, Offset(axisX, 0f), Offset(axisX, size.height), 1.dp.toPx())
            drawRect(bauhausPrimary, Offset(0f, size.height * .22f), Size(axisX, 14.dp.toPx()))
            drawRect(bauhausSecondary, Offset(size.width - 6.dp.toPx(), size.height * .64f), Size(6.dp.toPx(), 18.dp.toPx()))
            drawCircle(
                color = bauhausTertiary,
                radius = 12.dp.toPx(),
                center = Offset(26.dp.toPx(), size.height * .78f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            if (size.width > 96.dp.toPx() && size.height > 120.dp.toPx()) {
                val sqSize = 11.dp.toPx()
                val sqX = size.width - 26.dp.toPx()
                val sqY = size.height * .14f
                drawRect(bauhausSecondary, Offset(sqX, sqY), Size(sqSize, sqSize), style = Stroke(width = 1.2.dp.toPx()))
                drawLine(bauhausPrimary.copy(alpha = bauhausPrimary.alpha * .8f), Offset(sqX - 10.dp.toPx(), sqY + sqSize + 10.dp.toPx()), Offset(sqX + sqSize + 6.dp.toPx(), sqY - 6.dp.toPx()), .9.dp.toPx())
            }
        }
        if (style.surfacePattern == EchoSurfacePattern.DeckleEdge && pageRuling) {
            // 毛边文库：左侧双线书脊折痕 + 右缘双层固定确定性毛边折线 + 页底书叶小记号
            val spineX = 10.dp.toPx()
            drawLine(folioRule.copy(alpha = folioRule.alpha * 1.45f), Offset(spineX, 0f), Offset(spineX, size.height), .75.dp.toPx())
            drawLine(folioRule.copy(alpha = folioRule.alpha * .85f), Offset(spineX + 3.dp.toPx(), 0f), Offset(spineX + 3.dp.toPx(), size.height), .45.dp.toPx())
            val step = 12.dp.toPx()
            val edgePath = Path()
            val innerShadowPath = Path()
            var y = 0f
            var idx = 0
            edgePath.moveTo(size.width - 1.5.dp.toPx(), 0f)
            innerShadowPath.moveTo(size.width - 3.dp.toPx(), 0f)
            while (y < size.height) {
                y = (y + step).coerceAtMost(size.height)
                val seed = (idx * 2654435761L) and 0xFFL
                val inset = (0.8f + (seed / 255f) * 2.4f).dp.toPx()
                edgePath.lineTo(size.width - inset, y)
                innerShadowPath.lineTo(size.width - inset - 1.8.dp.toPx(), y)
                idx++
            }
            drawPath(innerShadowPath, color = deckleEdge.copy(alpha = deckleEdge.alpha * .45f), style = Stroke(width = .6.dp.toPx()))
            drawPath(edgePath, color = deckleEdge, style = Stroke(width = .85.dp.toPx()))
            if (size.width > 80.dp.toPx() && size.height > 80.dp.toPx()) {
                val fx = size.width - 20.dp.toPx()
                val fy = size.height - 16.dp.toPx()
                val d = 2.4.dp.toPx()
                val leaf = Path().apply {
                    moveTo(fx, fy - d); lineTo(fx + d, fy); lineTo(fx, fy + d); lineTo(fx - d, fy); close()
                }
                drawPath(leaf, color = colors.primary.copy(alpha = if (dark) .22f else .16f))
            }
        }
    }
}

/**
 * 主题边框细部工艺：在容器前景叠绘不拦截触控的材质装饰（瓷釉双唇边 / 蓝图注册角标 / 漆匣描金双框）。
 */
@Composable
fun Modifier.echoThemeFrameOrnament(
    cornerRadius: Dp = LocalEchoThemeStyle.current.panelCornerRadius,
    compact: Boolean = false,
    isUserBubble: Boolean = false
): Modifier {
    val ornament = LocalEchoThemeStyle.current.frameOrnament
    if (ornament == EchoFrameOrnament.None) return this
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < .5f
    val primary = colors.primary
    val secondary = colors.secondary
    val tertiary = colors.tertiary
    val outline = colors.outline
    return drawWithContent {
        drawContent()
        when (ornament) {
            EchoFrameOrnament.SkyHorizon -> {
                // 晴空：渐变隐退地平线 + 露点微光环 + 用户气泡微风弧光
                val y = (if (compact) 2.5.dp else 3.5.dp).toPx()
                val inset = (cornerRadius.toPx() * .65f).coerceAtMost(size.width * .18f)
                val end = size.width - inset
                if (end > inset + 8.dp.toPx() && size.height > y * 2f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                primary.copy(alpha = if (dark) .42f else .28f),
                                primary.copy(alpha = if (dark) .36f else .22f),
                                Color.Transparent
                            ),
                            startX = inset,
                            endX = end
                        ),
                        start = Offset(inset, y),
                        end = Offset(end, y),
                        strokeWidth = .7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val dewCenter = Offset(inset + (end - inset) * .74f, y)
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) .28f else .22f),
                        radius = (if (compact) 2.4.dp else 3.2.dp).toPx(),
                        center = dewCenter
                    )
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) .76f else .60f),
                        radius = (if (compact) 1.1.dp else 1.4.dp).toPx(),
                        center = dewCenter
                    )
                }
                if (isUserBubble && size.width > 36.dp.toPx() && size.height > 18.dp.toPx()) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = if (dark) .22f else .48f), Color.Transparent),
                            startX = 14.dp.toPx(),
                            endX = size.width * .62f
                        ),
                        start = Offset(14.dp.toPx(), 1.2.dp.toPx()),
                        end = Offset(size.width * .62f, 1.2.dp.toPx()),
                        strokeWidth = .9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            EchoFrameOrnament.CeramicRim -> {
                // 青瓷：玉釉渐隐顶缘高光 + 极细内缩玉唇边 + 底缘暖金金缮渐隐微芒
                val inset = if (compact) 2.dp.toPx() else 2.5.dp.toPx()
                val r = (cornerRadius.toPx() - inset).coerceAtLeast(2f)
                val sheenAlpha = if (dark) 0.16f else 0.62f
                val rimAlpha = if (dark) 0.24f else 0.16f
                val topSpanStart = (cornerRadius.toPx() * 0.7f).coerceAtMost(size.width * 0.22f)
                val topSpanEnd = size.width - topSpanStart
                if (topSpanEnd > topSpanStart + 8.dp.toPx()) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = sheenAlpha), Color.White.copy(alpha = sheenAlpha * .85f), Color.Transparent),
                            startX = topSpanStart,
                            endX = topSpanEnd
                        ),
                        start = Offset(topSpanStart, 1.1.dp.toPx()),
                        end = Offset(topSpanEnd, 1.1.dp.toPx()),
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                if (size.width > topSpanStart * 2.6f && size.height > 12.dp.toPx()) {
                    val bStart = topSpanStart * 1.1f
                    val bEnd = size.width - bStart
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, secondary.copy(alpha = if (dark) 0.38f else 0.32f), Color.Transparent),
                            startX = bStart,
                            endX = bEnd
                        ),
                        start = Offset(bStart, size.height - 1.2.dp.toPx()),
                        end = Offset(bEnd, size.height - 1.2.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }
                if (size.width > inset * 4f && size.height > inset * 4f) {
                    drawRoundRect(
                        color = primary.copy(alpha = rimAlpha),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 0.6.dp.toPx())
                    )
                }
                if (isUserBubble && size.height > 20.dp.toPx()) {
                    val vSpan = 7.dp.toPx().coerceAtMost(size.height * 0.28f)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, secondary.copy(alpha = 0.48f), Color.Transparent),
                            startY = vSpan,
                            endY = size.height - vSpan
                        ),
                        start = Offset(size.width - 1.6.dp.toPx(), vSpan),
                        end = Offset(size.width - 1.6.dp.toPx(), size.height - vSpan),
                        strokeWidth = 1.1.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.BlueprintBrackets -> {
                // 蓝图：四角 L 形精密对准角标 + 右下双格 CAD 图签与红铅基准点 + 用户气泡左索引竖条
                val arm = (if (compact) 5.dp else 7.dp).toPx().coerceAtMost(minOf(size.width, size.height) * 0.32f)
                val stroke = 1.3.dp.toPx()
                val bracketColor = primary.copy(alpha = if (dark) 0.82f else 0.74f)
                val pad = stroke * 0.5f
                val w = size.width
                val h = size.height
                drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), stroke)
                drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), stroke)
                drawLine(bracketColor, Offset(w - pad - arm, pad), Offset(w - pad, pad), stroke)
                drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), stroke)
                drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), stroke)
                drawLine(bracketColor, Offset(pad, h - pad - arm), Offset(pad, h - pad), stroke)
                drawLine(bracketColor, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), stroke)
                drawLine(bracketColor, Offset(w - pad, h - pad - arm), Offset(w - pad, h - pad), stroke)
                if (!compact && w > 96.dp.toPx() && h > 44.dp.toPx()) {
                    val boxW = 24.dp.toPx()
                    val boxH = 9.dp.toPx()
                    val cadColor = primary.copy(alpha = if (dark) 0.34f else 0.28f)
                    val bx = w - pad - boxW
                    val by = h - pad - boxH
                    drawLine(cadColor, Offset(bx, by), Offset(w - pad, by), 0.65.dp.toPx())
                    drawLine(cadColor, Offset(bx, by), Offset(bx, h - pad), 0.65.dp.toPx())
                    drawLine(cadColor, Offset(bx + boxW * .55f, by), Offset(bx + boxW * .55f, h - pad), 0.55.dp.toPx())
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) 0.72f else 0.65f),
                        radius = 1.2.dp.toPx(),
                        center = Offset(w - pad - 4.5.dp.toPx(), by + boxH * .5f)
                    )
                }
                if (isUserBubble) {
                    val stripeWidth = 2.5.dp.toPx()
                    drawRect(
                        color = primary.copy(alpha = if (dark) 0.85f else 0.78f),
                        topLeft = Offset(0f, arm + 2.dp.toPx()),
                        size = Size(stripeWidth, (h - (arm + 2.dp.toPx()) * 2f).coerceAtLeast(0f))
                    )
                    if (w > 24.dp.toPx() && h > 16.dp.toPx()) {
                        drawCircle(secondary.copy(alpha = .75f), 1.3.dp.toPx(), Offset(w - pad - 4.dp.toPx(), pad + 4.dp.toPx()))
                    }
                }
            }
            EchoFrameOrnament.LacquerDoubleFrame -> {
                // 漆匣：描金内缩双框 + 四角金点与对称回纹折角 + 顶缘丝缎微光 + 用户气泡右侧印章双钉竖边
                val inset = (if (compact) 2.5.dp else 3.5.dp).toPx()
                val r = (cornerRadius.toPx() - inset).coerceAtLeast(2f)
                val giltColor = (if (dark) primary else secondary).copy(alpha = if (dark) 0.46f else 0.38f)
                val pinColor = (if (dark) secondary else primary).copy(alpha = if (dark) 0.66f else 0.54f)
                if (size.width > inset * 4f && size.height > inset * 4f) {
                    drawRoundRect(
                        color = giltColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                    if (size.width > 36.dp.toPx()) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, giltColor.copy(alpha = giltColor.alpha * .75f), Color.Transparent),
                                startX = inset + 6.dp.toPx(),
                                endX = size.width - inset - 6.dp.toPx()
                            ),
                            start = Offset(inset + 6.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - inset - 6.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = .7.dp.toPx()
                        )
                    }
                    if (!compact) {
                        val pinR = 1.2.dp.toPx()
                        val pinOffset = inset + 3.dp.toPx()
                        val fret = 3.2.dp.toPx()
                        drawCircle(pinColor, pinR, Offset(pinOffset, pinOffset))
                        drawCircle(pinColor, pinR, Offset(size.width - pinOffset, pinOffset))
                        drawCircle(pinColor, pinR, Offset(pinOffset, size.height - pinOffset))
                        drawCircle(pinColor, pinR, Offset(size.width - pinOffset, size.height - pinOffset))
                        if (size.width > pinOffset * 4f && size.height > pinOffset * 4f) {
                            val fretColor = giltColor.copy(alpha = giltColor.alpha * .88f)
                            val gap = 2.dp.toPx()
                            // 四角对称回纹折角
                            drawLine(fretColor, Offset(pinOffset, pinOffset + gap), Offset(pinOffset, pinOffset + gap + fret), .65.dp.toPx())
                            drawLine(fretColor, Offset(pinOffset + gap, pinOffset), Offset(pinOffset + gap + fret, pinOffset), .65.dp.toPx())
                            drawLine(fretColor, Offset(size.width - pinOffset, pinOffset + gap), Offset(size.width - pinOffset, pinOffset + gap + fret), .65.dp.toPx())
                            drawLine(fretColor, Offset(size.width - pinOffset - gap - fret, pinOffset), Offset(size.width - pinOffset - gap, pinOffset), .65.dp.toPx())
                            drawLine(fretColor, Offset(pinOffset, size.height - pinOffset - gap - fret), Offset(pinOffset, size.height - pinOffset - gap), .65.dp.toPx())
                            drawLine(fretColor, Offset(pinOffset + gap, size.height - pinOffset), Offset(pinOffset + gap + fret, size.height - pinOffset), .65.dp.toPx())
                            drawLine(fretColor, Offset(size.width - pinOffset, size.height - pinOffset - gap - fret), Offset(size.width - pinOffset, size.height - pinOffset - gap), .65.dp.toPx())
                            drawLine(fretColor, Offset(size.width - pinOffset - gap - fret, size.height - pinOffset), Offset(size.width - pinOffset - gap, size.height - pinOffset), .65.dp.toPx())
                        }
                    }
                }
                if (isUserBubble) {
                    val stripeWidth = 2.5.dp.toPx()
                    val vPad = 6.dp.toPx().coerceAtMost(size.height * 0.25f)
                    val barColor = (if (dark) primary else outline).copy(alpha = 0.74f)
                    drawRect(
                        color = barColor,
                        topLeft = Offset(size.width - stripeWidth, vPad),
                        size = Size(stripeWidth, (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                    if (size.height > 20.dp.toPx()) {
                        drawCircle(pinColor, 1.1.dp.toPx(), Offset(size.width - stripeWidth - 2.5.dp.toPx(), vPad + 1.dp.toPx()))
                        drawCircle(pinColor, 1.1.dp.toPx(), Offset(size.width - stripeWidth - 2.5.dp.toPx(), size.height - vPad - 1.dp.toPx()))
                    }
                }
            }
            EchoFrameOrnament.IndexTab -> {
                // 索引：右上 U 形挂签 + 全卡顶部朱红题栏细线 + 左下微型归档圆孔；用户气泡保留左上穿孔与顶题线
                val tabWidth = (if (compact) 20.dp else 30.dp).toPx().coerceAtMost(size.width * .32f)
                val tabHeight = (if (compact) 4.dp else 6.dp).toPx()
                val top = (if (compact) 1.5.dp else 2.dp).toPx()
                val right = size.width - (if (compact) 8.dp else 12.dp).toPx()
                val left = right - tabWidth
                val bottom = top + tabHeight
                val tabColor = primary.copy(alpha = if (dark) .70f else .58f)
                val stroke = .8.dp.toPx()
                if (left > 0f && bottom < size.height) {
                    drawLine(tabColor, Offset(left, top), Offset(left, bottom), stroke)
                    drawLine(tabColor, Offset(left, bottom), Offset(right, bottom), stroke)
                    drawLine(tabColor, Offset(right, bottom), Offset(right, top), stroke)
                    if (!compact && tabWidth > 14.dp.toPx()) {
                        val codeY = top + tabHeight * .55f
                        drawLine(
                            color = secondary.copy(alpha = if (dark) .56f else .46f),
                            start = Offset(left + 5.dp.toPx(), codeY),
                            end = Offset(right - 5.dp.toPx(), codeY),
                            strokeWidth = .65.dp.toPx()
                        )
                    }
                }
                if (!compact && !isUserBubble && left > 18.dp.toPx() && size.height > 36.dp.toPx()) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .26f else .20f),
                        start = Offset(8.dp.toPx(), bottom),
                        end = Offset(left - 4.dp.toPx(), bottom),
                        strokeWidth = .55.dp.toPx()
                    )
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) .42f else .34f),
                        radius = 1.6.dp.toPx(),
                        center = Offset(7.dp.toPx(), size.height - 6.dp.toPx()),
                        style = Stroke(width = .65.dp.toPx())
                    )
                }
                if (isUserBubble && size.width > 32.dp.toPx() && size.height > 20.dp.toPx()) {
                    val ruleY = 8.dp.toPx()
                    drawLine(
                        color = primary.copy(alpha = if (dark) .54f else .46f),
                        start = Offset(11.dp.toPx(), ruleY),
                        end = Offset(left - 6.dp.toPx(), ruleY),
                        strokeWidth = .75.dp.toPx()
                    )
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) .62f else .52f),
                        radius = 1.8.dp.toPx(),
                        center = Offset(7.dp.toPx(), 4.5.dp.toPx()),
                        style = Stroke(width = .75.dp.toPx())
                    )
                }
            }
            EchoFrameOrnament.CropMarks -> {
                // 晨刊：四角印刷裁切角标 + 非紧凑卡顶部报刊眉线 + 用户气泡双线报刊左栏边
                val arm = (if (compact) 4.dp else 7.dp).toPx()
                    .coerceAtMost(minOf(size.width, size.height) * 0.30f)
                val stroke = .9.dp.toPx()
                val mark = primary.copy(alpha = if (dark) .76f else .64f)
                val pad = (if (compact) 2.dp else 3.dp).toPx()
                val w = size.width
                val h = size.height
                drawLine(mark, Offset(pad, pad), Offset(pad + arm, pad), stroke)
                drawLine(mark, Offset(pad, pad), Offset(pad, pad + arm), stroke)
                drawLine(mark, Offset(w - pad - arm, pad), Offset(w - pad, pad), stroke)
                drawLine(mark, Offset(w - pad, pad), Offset(w - pad, pad + arm), stroke)
                drawLine(mark, Offset(pad, h - pad), Offset(pad + arm, h - pad), stroke)
                drawLine(mark, Offset(pad, h - pad - arm), Offset(pad, h - pad), stroke)
                drawLine(mark, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), stroke)
                drawLine(mark, Offset(w - pad, h - pad - arm), Offset(w - pad, h - pad), stroke)
                if (!compact && w > (pad + arm) * 3f && h > 40.dp.toPx()) {
                    drawLine(
                        color = outline.copy(alpha = if (dark) .36f else .30f),
                        start = Offset(pad + arm + 3.dp.toPx(), pad + 1.5.dp.toPx()),
                        end = Offset(w - pad - arm - 3.dp.toPx(), pad + 1.5.dp.toPx()),
                        strokeWidth = .55.dp.toPx()
                    )
                }
                if (isUserBubble) {
                    val ruleInset = 4.dp.toPx()
                    val ruleH = (h - ruleInset * 2f).coerceAtLeast(0f)
                    drawRect(
                        color = primary.copy(alpha = if (dark) .84f else .74f),
                        topLeft = Offset(0f, ruleInset),
                        size = Size(2.dp.toPx(), ruleH)
                    )
                    drawLine(
                        color = outline.copy(alpha = if (dark) .50f else .42f),
                        start = Offset(3.5.dp.toPx(), ruleInset),
                        end = Offset(3.5.dp.toPx(), h - ruleInset),
                        strokeWidth = .6.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.ReelPerforation -> {
                // 放映室：顶/底胶片齿孔 + 内片门细线；用户气泡严格裁切的场记板斜纹带与银幕左线
                val holeWidth = (if (compact) 4.5.dp else 6.5.dp).toPx()
                val holeHeight = (if (compact) 1.8.dp else 2.2.dp).toPx()
                val holeGap = (if (compact) 4.dp else 6.dp).toPx()
                val holeInset = 2.5.dp.toPx()
                val holeColor = secondary.copy(alpha = if (dark) .34f else .30f)
                if (!isUserBubble) {
                    var holeX = holeInset + 3.dp.toPx()
                    while (holeX + holeWidth <= size.width - holeInset) {
                        drawRoundRect(
                            color = holeColor,
                            topLeft = Offset(holeX, holeInset),
                            size = Size(holeWidth, holeHeight),
                            cornerRadius = CornerRadius(holeHeight / 2f, holeHeight / 2f),
                            style = Stroke(width = .65.dp.toPx())
                        )
                        if (!compact && size.height > 64.dp.toPx()) {
                            drawRoundRect(
                                color = holeColor,
                                topLeft = Offset(holeX, size.height - holeInset - holeHeight),
                                size = Size(holeWidth, holeHeight),
                                cornerRadius = CornerRadius(holeHeight / 2f, holeHeight / 2f),
                                style = Stroke(width = .65.dp.toPx())
                            )
                        }
                        holeX += holeWidth + holeGap
                    }
                    if (!compact && size.height > 64.dp.toPx() && size.width > 40.dp.toPx()) {
                        val gateY = holeInset + holeHeight + 2.dp.toPx()
                        val gateColor = primary.copy(alpha = if (dark) .20f else .16f)
                        drawLine(gateColor, Offset(holeInset + 3.dp.toPx(), gateY), Offset(size.width - holeInset - 3.dp.toPx(), gateY), .5.dp.toPx())
                        drawLine(gateColor, Offset(holeInset + 3.dp.toPx(), size.height - gateY), Offset(size.width - holeInset - 3.dp.toPx(), size.height - gateY), .5.dp.toPx())
                    }
                }
                if (isUserBubble) {
                    val band = 3.5.dp.toPx()
                    val horizontalInset = 8.dp.toPx()
                    if (size.width > horizontalInset * 2f + band && size.height > band * 3f) {
                        val bandTop = 1.5.dp.toPx()
                        val bandRight = size.width - horizontalInset
                        clipRect(left = horizontalInset, top = bandTop, right = bandRight, bottom = bandTop + band) {
                            drawRect(
                                color = primary.copy(alpha = if (dark) .26f else .20f),
                                topLeft = Offset(horizontalInset, bandTop),
                                size = Size(bandRight - horizontalInset, band)
                            )
                            var stripeX = horizontalInset - band
                            while (stripeX < bandRight + band) {
                                drawLine(
                                    color = secondary.copy(alpha = if (dark) .52f else .46f),
                                    start = Offset(stripeX, bandTop + band),
                                    end = Offset(stripeX + band, bandTop),
                                    strokeWidth = 1.1.dp.toPx()
                                )
                                stripeX += band * 2f
                            }
                        }
                        drawRect(
                            color = secondary.copy(alpha = .66f),
                            topLeft = Offset(0f, band + 4.dp.toPx()),
                            size = Size(1.8.dp.toPx(), (size.height - band - 8.dp.toPx()).coerceAtLeast(0f))
                        )
                    }
                }
            }
            EchoFrameOrnament.VoyageCompass -> {
                // 夜航：顶缘黄铜航向线与镂空中心罗盘菱标 + 四角黄铜铆钉微刻 + 用户气泡航海日志双铆钉左竖条
                val y = (if (compact) 2.2.dp else 3.dp).toPx()
                val inset = (cornerRadius.toPx() * .8f).coerceAtMost(size.width * .2f)
                val end = size.width - inset
                val brass = (if (dark) primary else secondary).copy(alpha = if (dark) .48f else .44f)
                if (end > inset + 14.dp.toPx() && size.height > y * 3f) {
                    val mid = (inset + end) * .5f
                    drawLine(brass, Offset(inset, y), Offset(mid - 4.5.dp.toPx(), y), .7.dp.toPx())
                    drawLine(brass, Offset(mid + 4.5.dp.toPx(), y), Offset(end, y), .7.dp.toPx())
                    val d = 2.2.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(mid, y - d); lineTo(mid + d, y); lineTo(mid, y + d); lineTo(mid - d, y); close()
                    }
                    drawPath(diamond, color = primary.copy(alpha = .76f), style = Stroke(width = .85.dp.toPx()))
                    drawCircle(brass.copy(alpha = .85f), .85.dp.toPx(), Offset(mid, y))
                }
                if (!compact && size.width > 36.dp.toPx() && size.height > 36.dp.toPx()) {
                    val rivetOff = 5.5.dp.toPx()
                    val rivetR = 1.05.dp.toPx()
                    drawCircle(brass, rivetR, Offset(rivetOff, rivetOff))
                    drawCircle(brass, rivetR, Offset(size.width - rivetOff, rivetOff))
                    drawCircle(brass, rivetR, Offset(rivetOff, size.height - rivetOff))
                    drawCircle(brass, rivetR, Offset(size.width - rivetOff, size.height - rivetOff))
                }
                if (isUserBubble) {
                    val vPad = 6.dp.toPx().coerceAtMost(size.height * .25f)
                    drawRect(
                        color = secondary.copy(alpha = .74f),
                        topLeft = Offset(0f, vPad),
                        size = Size(2.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                    if (size.height > 20.dp.toPx()) {
                        drawCircle(brass.copy(alpha = .80f), 1.1.dp.toPx(), Offset(4.dp.toPx(), vPad))
                        drawCircle(brass.copy(alpha = .80f), 1.1.dp.toPx(), Offset(4.dp.toPx(), size.height - vPad))
                    }
                }
            }
            EchoFrameOrnament.SwissRule -> {
                // 墨白（瑞士版式）：顶部厚重版式块 + 右上版号刻度 + 右下精密对齐刻线 + 气泡锐利左线与右上斜刻
                val y = (if (compact) 1.5.dp else 2.dp).toPx()
                val inset = (cornerRadius.toPx() * .6f).coerceAtLeast(3.dp.toPx())
                if (size.width > inset * 3f && size.height > y * 4f) {
                    drawRect(
                        color = primary.copy(alpha = if (dark) .68f else .76f),
                        topLeft = Offset(inset, 0f),
                        size = Size((size.width * .24f).coerceAtMost(48.dp.toPx()), if (compact) 1.7.dp.toPx() else 2.4.dp.toPx())
                    )
                    drawLine(
                        color = outline.copy(alpha = .55f),
                        start = Offset(size.width - inset - 8.dp.toPx(), y + 1.5.dp.toPx()),
                        end = Offset(size.width - inset, y + 1.5.dp.toPx()),
                        strokeWidth = .75.dp.toPx()
                    )
                    if (!compact && size.height > 32.dp.toPx()) {
                        drawLine(
                            color = outline.copy(alpha = .42f),
                            start = Offset(size.width - inset - 5.dp.toPx(), size.height - 2.5.dp.toPx()),
                            end = Offset(size.width - inset, size.height - 2.5.dp.toPx()),
                            strokeWidth = .7.dp.toPx()
                        )
                    }
                }
                if (isUserBubble) {
                    drawRect(
                        color = primary.copy(alpha = .88f),
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = Size(2.4.dp.toPx(), (size.height - 6.dp.toPx()).coerceAtLeast(0f))
                    )
                    if (size.width > 24.dp.toPx() && size.height > 14.dp.toPx()) {
                        drawLine(
                            color = outline.copy(alpha = .55f),
                            start = Offset(size.width - 7.dp.toPx(), 5.dp.toPx()),
                            end = Offset(size.width - 4.dp.toPx(), 2.dp.toPx()),
                            strokeWidth = .8.dp.toPx()
                        )
                    }
                }
            }
            EchoFrameOrnament.DeckleSpine -> {
                // 毛边文库：左侧书脊折痕双线 + 古籍线装针脚与孔眼 + 用户气泡右侧书签细折线
                val spineX = (if (compact) 4.dp else 5.5.dp).toPx()
                val vPad = (if (compact) 4.dp else 6.dp).toPx().coerceAtMost(size.height * .25f)
                if (size.width > spineX * 4f && size.height > vPad * 2.5f) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .38f else .32f),
                        start = Offset(spineX, vPad),
                        end = Offset(spineX, size.height - vPad),
                        strokeWidth = .8.dp.toPx()
                    )
                    if (!compact) {
                        drawLine(
                            color = secondary.copy(alpha = if (dark) .26f else .22f),
                            start = Offset(spineX + 2.5.dp.toPx(), vPad),
                            end = Offset(spineX + 2.5.dp.toPx(), size.height - vPad),
                            strokeWidth = .5.dp.toPx()
                        )
                        val span = size.height - vPad * 2f
                        if (span > 24.dp.toPx()) {
                            listOf(.22f, .5f, .78f).forEach { frac ->
                                val sy = vPad + span * frac
                                drawLine(
                                    color = primary.copy(alpha = if (dark) .46f else .38f),
                                    start = Offset(spineX - 1.8.dp.toPx(), sy),
                                    end = Offset(spineX + 1.8.dp.toPx(), sy),
                                    strokeWidth = .75.dp.toPx()
                                )
                                drawCircle(
                                    color = primary.copy(alpha = if (dark) .52f else .44f),
                                    radius = .85.dp.toPx(),
                                    center = Offset(spineX + 2.5.dp.toPx(), sy)
                                )
                            }
                        }
                    }
                }
                if (isUserBubble && size.height > 20.dp.toPx()) {
                    val markX = size.width - 3.dp.toPx()
                    drawLine(
                        color = primary.copy(alpha = if (dark) .56f else .44f),
                        start = Offset(markX, 4.dp.toPx()),
                        end = Offset(markX, size.height - 4.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.LetterSlip -> {
                // 棉纸诗笺：左右对称四端折饰诗笺竖栏 + 中央微呼吸点 + 用户气泡左端清雅墨线
                val inset = (if (compact) 3.dp else 4.5.dp).toPx()
                val vPad = (if (compact) 6.dp else 9.dp).toPx().coerceAtMost(size.height * .30f)
                val barColor = primary.copy(alpha = if (dark) .38f else .30f)
                val cap = 2.6.dp.toPx()
                if (size.width > inset * 6f && size.height > vPad * 2.4f) {
                    drawLine(barColor, Offset(inset, vPad), Offset(inset, size.height - vPad), .75.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset, vPad), Offset(size.width - inset, size.height - vPad), .75.dp.toPx())
                    // 左右上下对称短端折饰
                    drawLine(barColor, Offset(inset, vPad), Offset(inset + cap, vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(inset, size.height - vPad), Offset(inset + cap, size.height - vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset - cap, vPad), Offset(size.width - inset, vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset - cap, size.height - vPad), Offset(size.width - inset, size.height - vPad), .65.dp.toPx())
                    if (!compact && size.height > 44.dp.toPx()) {
                        drawCircle(secondary.copy(alpha = if (dark) .46f else .36f), 1.dp.toPx(), Offset(size.width * .5f, 3.dp.toPx()))
                    }
                }
                if (isUserBubble && size.height > vPad * 2.4f) {
                    drawRect(
                        color = primary.copy(alpha = if (dark) .58f else .48f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.6.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                    drawLine(barColor, Offset(0f, vPad), Offset(3.5.dp.toPx(), vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(0f, size.height - vPad), Offset(3.5.dp.toPx(), size.height - vPad), .65.dp.toPx())
                }
            }
            EchoFrameOrnament.FolioMargin -> {
                // 拾页：左侧朱墨双线边注栏 + 节首空心环结 + 用户气泡左朱墨双栏
                val marginX = (if (compact) 4.5.dp else 7.dp).toPx()
                val vPad = (if (compact) 4.dp else 6.dp).toPx().coerceAtMost(size.height * .25f)
                if (size.width > marginX * 4f && size.height > vPad * 2.5f) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .48f else .40f),
                        start = Offset(marginX, vPad),
                        end = Offset(marginX, size.height - vPad),
                        strokeWidth = .85.dp.toPx()
                    )
                    drawLine(
                        color = secondary.copy(alpha = if (dark) .32f else .26f),
                        start = Offset(marginX + 2.2.dp.toPx(), vPad),
                        end = Offset(marginX + 2.2.dp.toPx(), size.height - vPad),
                        strokeWidth = .5.dp.toPx()
                    )
                    if (!compact) {
                        val ky = vPad + 4.dp.toPx()
                        drawCircle(primary.copy(alpha = .72f), 1.6.dp.toPx(), Offset(marginX, ky), style = Stroke(width = .75.dp.toPx()))
                        drawCircle(secondary.copy(alpha = .75f), .75.dp.toPx(), Offset(marginX, ky))
                    }
                }
                if (isUserBubble && size.height > vPad * 2.4f) {
                    drawRect(
                        color = primary.copy(alpha = if (dark) .66f else .56f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.8.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.SonarReticle -> {
                // 声呐：45° 切角高亮斜边 + 对准刻度 + 右上双遥测信号光点
                val cut = (cornerRadius.toPx() * .85f).coerceAtMost(minOf(size.width, size.height) * .30f)
                val arm = (if (compact) 4.dp else 6.dp).toPx()
                val tickColor = primary.copy(alpha = if (dark) .78f else .68f)
                val pad = 1.8.dp.toPx()
                if (size.width > (cut + arm) * 2f && size.height > (cut + arm) * 2f) {
                    drawLine(tickColor, Offset(cut, pad), Offset(cut + arm, pad), 1.1.dp.toPx())
                    drawLine(tickColor, Offset(size.width - cut - arm, size.height - pad), Offset(size.width - cut, size.height - pad), 1.1.dp.toPx())
                    if (cut > 2.5.dp.toPx()) {
                        drawLine(tickColor.copy(alpha = tickColor.alpha * .78f), Offset(pad, cut), Offset(cut, pad), 1.0.dp.toPx())
                        drawLine(tickColor.copy(alpha = tickColor.alpha * .78f), Offset(size.width - cut, size.height - pad), Offset(size.width - pad, size.height - cut), 1.0.dp.toPx())
                    }
                    drawCircle(secondary.copy(alpha = .85f), 1.3.dp.toPx(), Offset(size.width - cut - 2.dp.toPx(), pad + 2.dp.toPx()))
                    if (!compact) {
                        drawCircle(primary.copy(alpha = .68f), 1.0.dp.toPx(), Offset(size.width - cut - 6.dp.toPx(), pad + 2.dp.toPx()))
                    }
                    if (isUserBubble && cut > 2.dp.toPx()) {
                        drawCircle(primary.copy(alpha = .78f), 1.2.dp.toPx(), Offset(size.width - cut + 1.dp.toPx(), size.height - pad - 2.dp.toPx()))
                    }
                }
            }
            EchoFrameOrnament.BauhausBlock -> {
                // 构型：左上红/蓝/黄三原色比例条块 + 右下构成均衡小方块
                val blockW = (if (compact) 12.dp else 18.dp).toPx().coerceAtMost(size.width * .22f)
                val blockH = (if (compact) 2.2.dp else 2.8.dp).toPx()
                if (size.width > blockW * 2.2f && size.height > blockH * 4f) {
                    drawRect(primary.copy(alpha = .94f), Offset(0f, 0f), Size(blockW, blockH))
                    drawRect(secondary.copy(alpha = .90f), Offset(blockW, 0f), Size(blockW * .45f, blockH))
                    drawRect(tertiary.copy(alpha = .92f), Offset(blockW * 1.45f, 0f), Size(blockW * .30f, blockH))
                    if (!compact && size.height > 40.dp.toPx()) {
                        val sq = 4.dp.toPx()
                        drawRect(secondary.copy(alpha = .72f), Offset(size.width - sq - 3.dp.toPx(), size.height - sq - 3.dp.toPx()), Size(sq, sq))
                        drawRect(tertiary.copy(alpha = .78f), Offset(size.width - sq * 2f - 4.5.dp.toPx(), size.height - sq - 3.dp.toPx()), Size(sq * .6f, sq))
                    }
                }
            }
            EchoFrameOrnament.None -> Unit
        }
    }
}

internal fun createPaperTexture(material: EchoPaperMaterial, dark: Boolean, density: Float): Bitmap {
    val scale = density.coerceIn(.5f, 4f)
    val side = (160 * scale).roundToInt().coerceIn(128, 640)
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    if (material == EchoPaperMaterial.None) return bitmap
    val random = Random(when (material) {
        EchoPaperMaterial.Deckle -> 41
        EchoPaperMaterial.Cotton -> 71
        EchoPaperMaterial.Folio -> 103
        EchoPaperMaterial.Celadon -> 149
        EchoPaperMaterial.Lacquer -> 197
        EchoPaperMaterial.Newsprint -> 233
        EchoPaperMaterial.ProjectorGrain -> 263
        EchoPaperMaterial.SkyMist -> 29
        EchoPaperMaterial.IndexStock -> 37
        EchoPaperMaterial.NauticalVellum -> 173
        EchoPaperMaterial.None -> 0
    })
    val rgb = when {
        dark && material == EchoPaperMaterial.Celadon -> 0xCFE8E0
        dark && material == EchoPaperMaterial.Lacquer -> 0xE8C88A
        dark && material == EchoPaperMaterial.Newsprint -> 0xD8CDBB
        dark && material == EchoPaperMaterial.ProjectorGrain -> 0xD9CFC0
        dark && material == EchoPaperMaterial.SkyMist -> 0xD7E8F2
        dark && material == EchoPaperMaterial.IndexStock -> 0xE2D2BE
        dark && material == EchoPaperMaterial.NauticalVellum -> 0xD8DEC9
        dark -> 0xE6DEC9
        material == EchoPaperMaterial.Deckle -> 0x745E3F
        material == EchoPaperMaterial.Folio -> 0x75644F
        material == EchoPaperMaterial.Celadon -> 0x4E726B
        material == EchoPaperMaterial.Lacquer -> 0x7A5736
        material == EchoPaperMaterial.Newsprint -> 0x6E6250
        material == EchoPaperMaterial.ProjectorGrain -> 0x505660
        material == EchoPaperMaterial.SkyMist -> 0x66869C
        material == EchoPaperMaterial.IndexStock -> 0x80644D
        material == EchoPaperMaterial.NauticalVellum -> 0x526A58
        else -> 0x647477
    }
    val maximumAlpha = if (dark) {
        when (material) {
            EchoPaperMaterial.Celadon -> 7
            EchoPaperMaterial.Lacquer -> 8
            EchoPaperMaterial.Newsprint -> 7
            EchoPaperMaterial.ProjectorGrain -> 9
            EchoPaperMaterial.SkyMist -> 12
            EchoPaperMaterial.IndexStock -> 7
            EchoPaperMaterial.NauticalVellum -> 9
            else -> 9
        }
    } else when (material) {
        EchoPaperMaterial.Deckle -> 20
        EchoPaperMaterial.Folio -> 12
        EchoPaperMaterial.Celadon -> 10
        EchoPaperMaterial.Lacquer -> 11
        EchoPaperMaterial.Newsprint -> 16
        EchoPaperMaterial.ProjectorGrain -> 14
        EchoPaperMaterial.SkyMist -> 12
        EchoPaperMaterial.IndexStock -> 12
        EchoPaperMaterial.NauticalVellum -> 13
        else -> 15
    }
    val pixels = IntArray(side * side) { (random.nextInt(maximumAlpha + 1) shl 24) or rgb }
    bitmap.setPixels(pixels, 0, side, 0, 0, side, side)
    val canvas = Canvas(bitmap)
    when (material) {
        EchoPaperMaterial.SkyMist -> {
            val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 6 else 8) shl 24)
                strokeWidth = (.3f * scale).coerceAtLeast(.42f)
                strokeCap = Paint.Cap.ROUND
            }
            repeat(22) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (16f + random.nextFloat() * 44f) * scale
                canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * .35f * scale, mistPaint)
            }
        }
        EchoPaperMaterial.IndexStock -> {
            val laidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 9 else 13) shl 24)
                strokeWidth = (.3f * scale).coerceAtLeast(.42f)
            }
            var y = 4f * scale
            while (y < side) {
                canvas.drawLine(0f, y, side.toFloat(), y, laidPaint)
                y += 5f * scale
            }
        }
        EchoPaperMaterial.Newsprint -> {
            // 新闻纸：细密短纤维与轻微油墨颗粒
            val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 11 else 18) shl 24)
                strokeWidth = (.3f * scale).coerceAtLeast(.42f)
                strokeCap = Paint.Cap.ROUND
            }
            repeat(190) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (1f + random.nextFloat() * 3.2f) * scale
                canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * .8f * scale, fiberPaint)
            }
            val fleckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 9 else 15) shl 24)
                style = Paint.Style.FILL
            }
            repeat(24) {
                canvas.drawCircle(random.nextFloat() * side, random.nextFloat() * side, (.4f + random.nextFloat() * .7f) * scale, fleckPaint)
            }
        }
        EchoPaperMaterial.ProjectorGrain -> {
            // 放映室：细胶片颗粒 + 极少量竖向片痕
            val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 12 else 16) shl 24)
                style = Paint.Style.FILL
            }
            repeat(170) {
                canvas.drawCircle(
                    random.nextFloat() * side,
                    random.nextFloat() * side,
                    (.35f + random.nextFloat() * .65f) * scale,
                    grainPaint
                )
            }
            val scratchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 8 else 11) shl 24)
                strokeWidth = (.35f * scale).coerceAtLeast(.45f)
                strokeCap = Paint.Cap.ROUND
            }
            repeat(7) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (10f + random.nextFloat() * 26f) * scale
                canvas.drawLine(x, y, x + (random.nextFloat() - .5f) * 1.2f * scale, y + length, scratchPaint)
            }
        }
        EchoPaperMaterial.Celadon -> {
            // 瓷釉微矿粒与极淡窑变气孔点
            val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 12 else 18) shl 24)
                style = Paint.Style.FILL
            }
            repeat(55) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val r = (.45f + random.nextFloat() * 1.1f) * scale
                canvas.drawCircle(x, y, r, speckPaint)
            }
        }
        EchoPaperMaterial.Lacquer -> {
            // 丝缎大漆细密横刷漆纹
            val brushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 10 else 14) shl 24)
                strokeWidth = (.35f * scale).coerceAtLeast(.45f)
                strokeCap = Paint.Cap.ROUND
            }
            repeat(110) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (8f + random.nextFloat() * 22f) * scale
                canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * .45f * scale, brushPaint)
            }
        }
        EchoPaperMaterial.NauticalVellum -> {
            // 航海羊皮纸：交叉细织经纬纹与微弱罗盘纸颗粒
            val weavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 9 else 14) shl 24)
                strokeWidth = (.32f * scale).coerceAtLeast(.45f)
                strokeCap = Paint.Cap.ROUND
            }
            repeat(90) { index ->
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (5f + random.nextFloat() * 14f) * scale
                if (index % 2 == 0) {
                    canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * .6f * scale, weavePaint)
                } else {
                    canvas.drawLine(x, y, x + (random.nextFloat() - .5f) * .6f * scale, y + length, weavePaint)
                }
            }
        }
        else -> {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rgb or ((if (dark) 13 else 23) shl 24)
                strokeWidth = (.32f * scale).coerceAtLeast(.45f)
                strokeCap = Paint.Cap.ROUND
            }
            val cotton = material == EchoPaperMaterial.Cotton
            repeat(if (cotton) 65 else if (material == EchoPaperMaterial.Folio) 85 else 135) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (if (cotton || material == EchoPaperMaterial.Folio) 3f + random.nextFloat() * 8f else 1f + random.nextFloat() * 3f) * scale
                canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * 2 * scale, paint)
            }
        }
    }
    return bitmap
}
