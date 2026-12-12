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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.random.Random

enum class EchoPaperMaterial {
    None, Deckle, Cotton, Celadon, Lacquer, Newsprint, SkyMist, IndexStock, NauticalVellum
}

private data class PaperTextureKey(val material: EchoPaperMaterial, val dark: Boolean, val density: Int)
private val paperBrushCache = object : LruCache<PaperTextureKey, ShaderBrush>(6) {
    override fun create(key: PaperTextureKey): ShaderBrush = ShaderBrush(ImageShader(
        createPaperTexture(key.material, key.dark, key.density / 100f).asImageBitmap(),
        TileMode.Repeated, TileMode.Repeated
    ))
}

internal fun clearEchoPaperTextureCache() {
    paperBrushCache.evictAll()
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
    val spineRule = colors.onSurface.copy(alpha = if (dark) .055f else .045f)
    val crackleLine = colors.primary.copy(alpha = if (dark) .075f else .065f)
    val crackleGilt = colors.secondary.copy(alpha = if (dark) .065f else .055f)
    val draftMinor = colors.outlineVariant.copy(alpha = if (dark) .17f else .22f)
    val draftMajor = colors.primary.copy(alpha = if (dark) .16f else .12f)
    val draftCross = colors.primary.copy(alpha = if (dark) .32f else .24f)
    val lacquerRuleOuter = colors.secondary.copy(alpha = if (dark) .18f else .16f)
    val lacquerRuleInner = colors.primary.copy(alpha = if (dark) .13f else .11f)
    val registerMark = colors.primary.copy(alpha = if (dark) .16f else .13f)
    val registerAccent = colors.secondary.copy(alpha = if (dark) .18f else .14f)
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
            drawLine(spineRule.copy(alpha = spineRule.alpha * 1.45f), Offset(spineX, 0f), Offset(spineX, size.height), .75.dp.toPx())
            drawLine(spineRule.copy(alpha = spineRule.alpha * .85f), Offset(spineX + 3.dp.toPx(), 0f), Offset(spineX + 3.dp.toPx(), size.height), .45.dp.toPx())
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
                // 晴空：贴顶内缘渐隐晨光地平线 + 柔和露点微芒 + 用户气泡顶缘清风柔光（不侵占标题区）
                val y = (if (compact) 1.4.dp else 1.8.dp).toPx()
                val inset = (cornerRadius.toPx() * .72f).coerceAtMost(size.width * .20f)
                val end = size.width - inset
                if (end > inset + 12.dp.toPx() && size.height > y * 4f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                primary.copy(alpha = if (dark) .36f else .24f),
                                primary.copy(alpha = if (dark) .30f else .18f),
                                Color.Transparent
                            ),
                            startX = inset,
                            endX = end
                        ),
                        start = Offset(inset, y),
                        end = Offset(end, y),
                        strokeWidth = .65.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (!compact && !isUserBubble) {
                        val dewCenter = Offset((inset + end) * .5f, y)
                        drawCircle(
                            color = secondary.copy(alpha = if (dark) .20f else .16f),
                            radius = 1.8.dp.toPx(),
                            center = dewCenter
                        )
                        drawCircle(
                            color = secondary.copy(alpha = if (dark) .56f else .46f),
                            radius = .85.dp.toPx(),
                            center = dewCenter
                        )
                    }
                }
                if (isUserBubble && size.width > 36.dp.toPx() && size.height > 18.dp.toPx()) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = if (dark) .20f else .44f), Color.Transparent),
                            startX = 14.dp.toPx(),
                            endX = size.width * .62f
                        ),
                        start = Offset(14.dp.toPx(), 1.2.dp.toPx()),
                        end = Offset(size.width * .62f, 1.2.dp.toPx()),
                        strokeWidth = .85.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            EchoFrameOrnament.CeramicRim -> {
                // 青瓷：玉釉渐隐顶缘高光 + 轻盈内缩玉唇细框 + 底缘暖金金缮微芒
                val inset = if (compact) 2.5.dp.toPx() else 3.dp.toPx()
                val r = (cornerRadius.toPx() - inset).coerceAtLeast(2f)
                val sheenAlpha = if (dark) 0.14f else 0.56f
                val rimAlpha = if (dark) 0.18f else 0.13f
                val topSpanStart = (cornerRadius.toPx() * 0.72f).coerceAtMost(size.width * 0.22f)
                val topSpanEnd = size.width - topSpanStart
                if (topSpanEnd > topSpanStart + 8.dp.toPx()) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = sheenAlpha), Color.White.copy(alpha = sheenAlpha * .82f), Color.Transparent),
                            startX = topSpanStart,
                            endX = topSpanEnd
                        ),
                        start = Offset(topSpanStart, 1.1.dp.toPx()),
                        end = Offset(topSpanEnd, 1.1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                if (size.width > topSpanStart * 2.6f && size.height > 14.dp.toPx()) {
                    val bStart = topSpanStart * 1.15f
                    val bEnd = size.width - bStart
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, secondary.copy(alpha = if (dark) 0.34f else 0.28f), Color.Transparent),
                            startX = bStart,
                            endX = bEnd
                        ),
                        start = Offset(bStart, size.height - 1.2.dp.toPx()),
                        end = Offset(bEnd, size.height - 1.2.dp.toPx()),
                        strokeWidth = 0.75.dp.toPx()
                    )
                }
                if (!isUserBubble && size.width > inset * 5f && size.height > inset * 5f) {
                    drawRoundRect(
                        color = primary.copy(alpha = rimAlpha),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 0.5.dp.toPx())
                    )
                }
                if (isUserBubble && size.height > 20.dp.toPx()) {
                    val vSpan = 7.dp.toPx().coerceAtMost(size.height * 0.28f)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, secondary.copy(alpha = 0.38f), Color.Transparent),
                            startY = vSpan,
                            endY = size.height - vSpan
                        ),
                        start = Offset(size.width - 1.6.dp.toPx(), vSpan),
                        end = Offset(size.width - 1.6.dp.toPx(), size.height - vSpan),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.BlueprintBrackets -> {
                // 蓝图：四角精密 L 形工程对准角标 + 右下角边缘微刻基准点（零侵入正文区）+ 用户气泡左基准细条
                val arm = (if (compact) 4.dp else 5.5.dp).toPx().coerceAtMost(minOf(size.width, size.height) * 0.26f)
                val stroke = 1.dp.toPx()
                val bracketColor = primary.copy(alpha = if (dark) 0.66f else 0.58f)
                val pad = 1.8.dp.toPx()
                val w = size.width
                val h = size.height
                if (w > (pad + arm) * 2.4f && h > (pad + arm) * 2.4f) {
                    drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), stroke)
                    drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), stroke)
                    drawLine(bracketColor, Offset(w - pad - arm, pad), Offset(w - pad, pad), stroke)
                    drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), stroke)
                    drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), stroke)
                    drawLine(bracketColor, Offset(pad, h - pad - arm), Offset(pad, h - pad), stroke)
                    drawLine(bracketColor, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), stroke)
                    drawLine(bracketColor, Offset(w - pad, h - pad - arm), Offset(w - pad, h - pad), stroke)
                }
                if (!compact && !isUserBubble && w > 88.dp.toPx() && h > 56.dp.toPx()) {
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) 0.62f else 0.54f),
                        radius = 1.05.dp.toPx(),
                        center = Offset(w - 4.dp.toPx(), h - 4.dp.toPx())
                    )
                }
                if (isUserBubble && h > 16.dp.toPx()) {
                    val vPad = (arm + 1.5.dp.toPx()).coerceAtMost(h * 0.28f)
                    drawRect(
                        color = primary.copy(alpha = if (dark) 0.72f else 0.66f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.8.dp.toPx(), (h - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.LacquerDoubleFrame -> {
                // 漆匣：描金内缩双框 + 顶缘丝缎微光 + 贴框微金钉（严守外缘留白，绝不侵入文字区）
                val inset = (if (compact) 2.5.dp else 3.5.dp).toPx()
                val r = (cornerRadius.toPx() - inset).coerceAtLeast(2f)
                val giltColor = (if (dark) primary else secondary).copy(alpha = if (dark) 0.38f else 0.30f)
                val pinColor = (if (dark) secondary else primary).copy(alpha = if (dark) 0.56f else 0.44f)
                if (size.width > inset * 5f && size.height > inset * 5f) {
                    drawRoundRect(
                        color = giltColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                    if (size.width > 36.dp.toPx()) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, giltColor.copy(alpha = giltColor.alpha * .82f), Color.Transparent),
                                startX = inset + 6.dp.toPx(),
                                endX = size.width - inset - 6.dp.toPx()
                            ),
                            start = Offset(inset + 6.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - inset - 6.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = .65.dp.toPx()
                        )
                    }
                    if (!compact && !isUserBubble && size.width > 64.dp.toPx() && size.height > 52.dp.toPx()) {
                        val pinR = 0.95.dp.toPx()
                        val pinOffset = inset + 2.dp.toPx()
                        drawCircle(pinColor, pinR, Offset(pinOffset, pinOffset))
                        drawCircle(pinColor, pinR, Offset(size.width - pinOffset, pinOffset))
                        drawCircle(pinColor, pinR, Offset(pinOffset, size.height - pinOffset))
                        drawCircle(pinColor, pinR, Offset(size.width - pinOffset, size.height - pinOffset))
                    }
                }
                if (isUserBubble && size.height > 18.dp.toPx()) {
                    val stripeWidth = 1.8.dp.toPx()
                    val vPad = 6.dp.toPx().coerceAtMost(size.height * 0.25f)
                    val barColor = (if (dark) primary else outline).copy(alpha = 0.64f)
                    drawRect(
                        color = barColor,
                        topLeft = Offset(size.width - stripeWidth, vPad),
                        size = Size(stripeWidth, (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.IndexTab -> {
                // 索引：贴顶档案红线 + 右上精致齐边索引帽 + 宽幅卡片左上微穿孔环（零侵入内容区）
                val inset = (cornerRadius.toPx() * .75f).coerceAtLeast(4.dp.toPx())
                val topY = 2.2.dp.toPx()
                val tabWidth = (if (compact) 14.dp else 18.dp).toPx().coerceAtMost(size.width * .22f)
                val tabHeight = 1.6.dp.toPx()
                if (size.width > inset * 2f + tabWidth + 8.dp.toPx() && size.height > 18.dp.toPx()) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .34f else .26f),
                        start = Offset(inset, topY),
                        end = Offset(size.width - inset, topY),
                        strokeWidth = .65.dp.toPx()
                    )
                    drawRect(
                        color = primary.copy(alpha = if (dark) .66f else .56f),
                        topLeft = Offset(size.width - inset - tabWidth, 0f),
                        size = Size(tabWidth, tabHeight)
                    )
                }
                if (!compact && !isUserBubble && size.width > 72.dp.toPx() && size.height > 64.dp.toPx()) {
                    drawCircle(
                        color = secondary.copy(alpha = if (dark) .36f else .30f),
                        radius = 1.4.dp.toPx(),
                        center = Offset(5.dp.toPx(), size.height - 5.dp.toPx()),
                        style = Stroke(width = .6.dp.toPx())
                    )
                }
                if (isUserBubble && size.height > 18.dp.toPx()) {
                    val vPad = 5.dp.toPx().coerceAtMost(size.height * .25f)
                    drawRect(
                        color = primary.copy(alpha = if (dark) .58f else .48f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.6.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.CropMarks -> {
                // 晨刊：报刊双线眉栏（主线 + 极细副线）+ 四角克制印刷微刻（与蓝图 L 角标清晰区分）
                val pad = (if (compact) 2.2.dp else 3.dp).toPx()
                val w = size.width
                val h = size.height
                val spanInset = (cornerRadius.toPx() + 5.dp.toPx()).coerceAtMost(w * .16f)
                if (!isUserBubble && w > spanInset * 2f + 16.dp.toPx() && h > 24.dp.toPx()) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .54f else .44f),
                        start = Offset(spanInset, pad),
                        end = Offset(w - spanInset, pad),
                        strokeWidth = .9.dp.toPx()
                    )
                    drawLine(
                        color = outline.copy(alpha = if (dark) .32f else .26f),
                        start = Offset(spanInset, pad + 1.8.dp.toPx()),
                        end = Offset(w - spanInset, pad + 1.8.dp.toPx()),
                        strokeWidth = .45.dp.toPx()
                    )
                    if (!compact && h > 52.dp.toPx()) {
                        val tick = 3.5.dp.toPx()
                        val tickColor = outline.copy(alpha = if (dark) .40f else .32f)
                        drawLine(tickColor, Offset(pad, h - pad), Offset(pad + tick, h - pad), .6.dp.toPx())
                        drawLine(tickColor, Offset(w - pad - tick, h - pad), Offset(w - pad, h - pad), .6.dp.toPx())
                    }
                }
                if (isUserBubble && h > 16.dp.toPx()) {
                    val ruleInset = 4.dp.toPx()
                    val ruleH = (h - ruleInset * 2f).coerceAtLeast(0f)
                    drawRect(
                        color = primary.copy(alpha = if (dark) .72f else .62f),
                        topLeft = Offset(0f, ruleInset),
                        size = Size(1.6.dp.toPx(), ruleH)
                    )
                    drawLine(
                        color = outline.copy(alpha = if (dark) .40f else .34f),
                        start = Offset(3.dp.toPx(), ruleInset),
                        end = Offset(3.dp.toPx(), h - ruleInset),
                        strokeWidth = .5.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.VoyageCompass -> {
                // 夜航：顶缘黄铜航向细线与居中镂空微罗盘菱标（距顶安全不裁切）+ 宽卡四角微铆钉
                val y = (if (compact) 2.8.dp else 3.4.dp).toPx()
                val inset = (cornerRadius.toPx() * .85f).coerceAtMost(size.width * .20f)
                val end = size.width - inset
                val brass = (if (dark) primary else secondary).copy(alpha = if (dark) .42f else .36f)
                if (!isUserBubble && end > inset + 16.dp.toPx() && size.height > y * 4f) {
                    val mid = (inset + end) * .5f
                    drawLine(brass, Offset(inset, y), Offset(mid - 3.6.dp.toPx(), y), .65.dp.toPx())
                    drawLine(brass, Offset(mid + 3.6.dp.toPx(), y), Offset(end, y), .65.dp.toPx())
                    val d = 1.6.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(mid, y - d); lineTo(mid + d, y); lineTo(mid, y + d); lineTo(mid - d, y); close()
                    }
                    drawPath(diamond, color = primary.copy(alpha = .66f), style = Stroke(width = .75.dp.toPx()))
                }
                if (!compact && !isUserBubble && size.width > 64.dp.toPx() && size.height > 56.dp.toPx()) {
                    val rivetOff = 4.5.dp.toPx()
                    val rivetR = 0.85.dp.toPx()
                    drawCircle(brass, rivetR, Offset(rivetOff, rivetOff))
                    drawCircle(brass, rivetR, Offset(size.width - rivetOff, rivetOff))
                    drawCircle(brass, rivetR, Offset(rivetOff, size.height - rivetOff))
                    drawCircle(brass, rivetR, Offset(size.width - rivetOff, size.height - rivetOff))
                }
                if (isUserBubble && size.height > 18.dp.toPx()) {
                    val vPad = 6.dp.toPx().coerceAtMost(size.height * .25f)
                    drawRect(
                        color = secondary.copy(alpha = .64f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.8.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.SwissRule -> {
                // 墨白（瑞士建筑秩序）：取消原先失衡的左上粗条+右上短线，改为左右对称的上下精密内细线与端止刻度，
                // 克制均衡、建筑感纯粹；用户气泡保留左侧利落单细墨线
                val insetX = (cornerRadius.toPx() + 4.dp.toPx()).coerceAtMost(size.width * .14f)
                val insetY = (if (compact) 2.2.dp else 2.8.dp).toPx()
                val stopLen = 2.dp.toPx()
                val ruleColor = primary.copy(alpha = if (dark) .30f else .24f)
                val stopColor = primary.copy(alpha = if (dark) .52f else .44f)
                if (!isUserBubble && size.width > insetX * 2f + 16.dp.toPx() && size.height > insetY * 5f) {
                    // 顶部对称精密细线与两端微止刻
                    drawLine(
                        color = ruleColor,
                        start = Offset(insetX, insetY),
                        end = Offset(size.width - insetX, insetY),
                        strokeWidth = .6.dp.toPx()
                    )
                    drawLine(stopColor, Offset(insetX, insetY - stopLen * .4f), Offset(insetX, insetY + stopLen * .6f), .75.dp.toPx())
                    drawLine(stopColor, Offset(size.width - insetX, insetY - stopLen * .4f), Offset(size.width - insetX, insetY + stopLen * .6f), .75.dp.toPx())
                    if (!compact && size.height > 52.dp.toPx()) {
                        // 底部对称回声细线
                        val bottomY = size.height - insetY
                        drawLine(
                            color = ruleColor.copy(alpha = ruleColor.alpha * .78f),
                            start = Offset(insetX, bottomY),
                            end = Offset(size.width - insetX, bottomY),
                            strokeWidth = .55.dp.toPx()
                        )
                    }
                }
                if (isUserBubble && size.height > 16.dp.toPx()) {
                    val vPad = 4.dp.toPx().coerceAtMost(size.height * .24f)
                    drawRect(
                        color = primary.copy(alpha = if (dark) .76f else .70f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.6.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.DeckleSpine -> {
                // 毛边文库：紧贴左缘的古籍书脊双折痕 + 克制微型线装针脚（贴边 3.2dp 不碰文字留白）
                val spineX = (if (compact) 2.8.dp else 3.2.dp).toPx()
                val vPad = (if (compact) 4.dp else 6.dp).toPx().coerceAtMost(size.height * .24f)
                if (!isUserBubble && size.width > spineX * 5f && size.height > vPad * 2.5f) {
                    drawLine(
                        color = primary.copy(alpha = if (dark) .30f else .24f),
                        start = Offset(spineX, vPad),
                        end = Offset(spineX, size.height - vPad),
                        strokeWidth = .7.dp.toPx()
                    )
                    if (!compact) {
                        drawLine(
                            color = secondary.copy(alpha = if (dark) .22f else .18f),
                            start = Offset(spineX + 1.6.dp.toPx(), vPad),
                            end = Offset(spineX + 1.6.dp.toPx(), size.height - vPad),
                            strokeWidth = .45.dp.toPx()
                        )
                        val span = size.height - vPad * 2f
                        if (span > 32.dp.toPx()) {
                            listOf(.25f, .5f, .75f).forEach { frac ->
                                val sy = vPad + span * frac
                                drawLine(
                                    color = primary.copy(alpha = if (dark) .40f else .34f),
                                    start = Offset(spineX - 1.2.dp.toPx(), sy),
                                    end = Offset(spineX + 1.2.dp.toPx(), sy),
                                    strokeWidth = .65.dp.toPx()
                                )
                            }
                        }
                    }
                }
                if (isUserBubble && size.height > 18.dp.toPx()) {
                    val markX = size.width - 2.4.dp.toPx()
                    drawLine(
                        color = primary.copy(alpha = if (dark) .48f else .38f),
                        start = Offset(markX, 5.dp.toPx()),
                        end = Offset(markX, size.height - 5.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
            }
            EchoFrameOrnament.LetterSlip -> {
                // 棉纸诗笺：左右对称贴边乌丝栏诗笺竖线与端饰折钩 + 底缘居中留白微点
                val inset = (if (compact) 2.6.dp else 3.2.dp).toPx()
                val vPad = (if (compact) 6.dp else 8.dp).toPx().coerceAtMost(size.height * .28f)
                val barColor = primary.copy(alpha = if (dark) .28f else .22f)
                val cap = 1.8.dp.toPx()
                if (!isUserBubble && size.width > inset * 7f && size.height > vPad * 2.4f) {
                    drawLine(barColor, Offset(inset, vPad), Offset(inset, size.height - vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset, vPad), Offset(size.width - inset, size.height - vPad), .65.dp.toPx())
                    drawLine(barColor, Offset(inset, vPad), Offset(inset + cap, vPad), .55.dp.toPx())
                    drawLine(barColor, Offset(inset, size.height - vPad), Offset(inset + cap, size.height - vPad), .55.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset - cap, vPad), Offset(size.width - inset, vPad), .55.dp.toPx())
                    drawLine(barColor, Offset(size.width - inset - cap, size.height - vPad), Offset(size.width - inset, size.height - vPad), .55.dp.toPx())
                    if (!compact && size.height > 56.dp.toPx()) {
                        drawCircle(secondary.copy(alpha = if (dark) .38f else .30f), .85.dp.toPx(), Offset(size.width * .5f, size.height - 3.dp.toPx()))
                    }
                }
                if (isUserBubble && size.height > vPad * 2.2f) {
                    drawRect(
                        color = primary.copy(alpha = if (dark) .48f else .40f),
                        topLeft = Offset(0f, vPad),
                        size = Size(1.4.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f))
                    )
                }
            }
            EchoFrameOrnament.BauhausBlock -> {
                // 构型：克制优雅的顶部红/蓝/黄三原色几何比例细条 + 宽卡右下极微几何基准方点（不遮挡按钮）
                val blockW = (if (compact) 11.dp else 16.dp).toPx().coerceAtMost(size.width * .20f)
                val blockH = (if (compact) 1.6.dp else 2.dp).toPx()
                if (size.width > blockW * 2.2f && size.height > blockH * 5f) {
                    drawRect(primary.copy(alpha = .86f), Offset(0f, 0f), Size(blockW, blockH))
                    drawRect(secondary.copy(alpha = .82f), Offset(blockW, 0f), Size(blockW * .50f, blockH))
                    drawRect(tertiary.copy(alpha = .86f), Offset(blockW * 1.50f, 0f), Size(blockW * .28f, blockH))
                    if (!compact && !isUserBubble && size.height > 64.dp.toPx()) {
                        val sq = 2.6.dp.toPx()
                        drawRect(
                            secondary.copy(alpha = .66f),
                            Offset(size.width - sq - 2.6.dp.toPx(), size.height - sq - 2.6.dp.toPx()),
                            Size(sq, sq)
                        )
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
        EchoPaperMaterial.Celadon -> 149
        EchoPaperMaterial.Lacquer -> 197
        EchoPaperMaterial.Newsprint -> 233
        EchoPaperMaterial.SkyMist -> 29
        EchoPaperMaterial.IndexStock -> 37
        EchoPaperMaterial.NauticalVellum -> 173
        EchoPaperMaterial.None -> 0
    })
    val rgb = when {
        dark && material == EchoPaperMaterial.Celadon -> 0xCFE8E0
        dark && material == EchoPaperMaterial.Lacquer -> 0xF0CA78
        dark && material == EchoPaperMaterial.Newsprint -> 0xC2CED6
        dark && material == EchoPaperMaterial.SkyMist -> 0xD7E8F2
        dark && material == EchoPaperMaterial.IndexStock -> 0xE2D2BE
        dark && material == EchoPaperMaterial.NauticalVellum -> 0xD8DEC9
        dark -> 0xE6DEC9
        material == EchoPaperMaterial.Deckle -> 0x6E5434
        material == EchoPaperMaterial.Celadon -> 0x4E726B
        material == EchoPaperMaterial.Lacquer -> 0x7A4947
        material == EchoPaperMaterial.Newsprint -> 0x4F5B65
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
            EchoPaperMaterial.SkyMist -> 12
            EchoPaperMaterial.IndexStock -> 7
            EchoPaperMaterial.NauticalVellum -> 9
            else -> 9
        }
    } else when (material) {
        EchoPaperMaterial.Deckle -> 20
        EchoPaperMaterial.Celadon -> 10
        EchoPaperMaterial.Lacquer -> 11
        EchoPaperMaterial.Newsprint -> 16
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
            repeat(if (cotton) 65 else 135) {
                val x = random.nextFloat() * side
                val y = random.nextFloat() * side
                val length = (if (cotton) 3f + random.nextFloat() * 8f else 1f + random.nextFloat() * 3f) * scale
                canvas.drawLine(x, y, x + length, y + (random.nextFloat() - .5f) * 2 * scale, paint)
            }
        }
    }
    return bitmap
}
