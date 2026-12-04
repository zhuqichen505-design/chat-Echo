/*
 * ARCHIVED THEMES REFERENCE — NOT INCLUDED IN APK BUILD
 *
 * This file lives under design/archived-themes/ outside Gradle's app/src source sets.
 * It preserves the complete definitions of archived Echo appearance presets so they
 * can be restored cleanly at any time without increasing APK/DEX size.
 *
 * Archived presets:
 *  1. screening (放映室)
 *  2. sonar     (声呐)
 *  3. folio     (拾页)
 */

// ============================================================================
// 1. PersonalizationManager.kt — EchoAppearancePreset constants
// ============================================================================
// const val FOLIO = "folio"
// const val SONAR = "sonar"
// const val SCREENING = "screening"

// ============================================================================
// 2. EchoThemeStyle.kt — Enum entries & echoThemeStyleFor branches
// ============================================================================
// EchoSurfacePattern: SonarGrid, FilmScanline, FolioMarginalia
// EchoFrameOrnament: ReelPerforation, FolioMargin, SonarReticle
// EchoHeaderStyle: FolioChapter, TelemetryHud, CinemaSlate
// EchoDividerStyle: FilmTrack, RadarPulse, FolioSectionRule
// EchoMarkdownHeadingStyle: CinemaCue, FolioChapter, TelemetryHud
// EchoMessageMetaStyle: TimecodeSubtitle, Marginalia, Telemetry
// EchoCodeSyntaxStyle: Folio, Sonar, Cinema
// EchoPaperMaterial: Folio, ProjectorGrain

/*
        EchoAppearancePreset.FOLIO -> EchoThemeStyle(
            panelCornerRadius = 4.dp,
            controlCornerRadius = 4.dp,
            dialogCornerRadius = 8.dp,
            flatSurfaces = true,
            paperMaterial = EchoPaperMaterial.Folio,
            surfacePattern = EchoSurfacePattern.FolioMarginalia,
            frameOrnament = EchoFrameOrnament.FolioMargin,
            headerStyle = EchoHeaderStyle.FolioChapter,
            dividerStyle = EchoDividerStyle.FolioSectionRule,
            markdownHeadingStyle = EchoMarkdownHeadingStyle.FolioChapter,
            messageMetaStyle = EchoMessageMetaStyle.Marginalia,
            codeSyntaxStyle = EchoCodeSyntaxStyle.Folio
        )
        EchoAppearancePreset.SONAR -> EchoThemeStyle(
            panelCornerRadius = 12.dp,
            controlCornerRadius = 8.dp,
            dialogCornerRadius = 16.dp,
            flatSurfaces = true,
            surfacePattern = EchoSurfacePattern.SonarGrid,
            frameOrnament = EchoFrameOrnament.SonarReticle,
            cutCorners = true,
            headerStyle = EchoHeaderStyle.TelemetryHud,
            dividerStyle = EchoDividerStyle.RadarPulse,
            markdownHeadingStyle = EchoMarkdownHeadingStyle.TelemetryHud,
            messageMetaStyle = EchoMessageMetaStyle.Telemetry,
            codeSyntaxStyle = EchoCodeSyntaxStyle.Sonar
        )
        EchoAppearancePreset.SCREENING -> EchoThemeStyle(
            panelCornerRadius = 8.dp,
            controlCornerRadius = 5.dp,
            dialogCornerRadius = 10.dp,
            flatSurfaces = true,
            paperMaterial = EchoPaperMaterial.ProjectorGrain,
            surfacePattern = EchoSurfacePattern.FilmScanline,
            frameOrnament = EchoFrameOrnament.ReelPerforation,
            accentUserBubble = true,
            strongOutline = true,
            headerStyle = EchoHeaderStyle.CinemaSlate,
            dividerStyle = EchoDividerStyle.FilmTrack,
            markdownHeadingStyle = EchoMarkdownHeadingStyle.CinemaCue,
            messageMetaStyle = EchoMessageMetaStyle.TimecodeSubtitle,
            codeSyntaxStyle = EchoCodeSyntaxStyle.Cinema
        )
*/

// ============================================================================
// 3. Theme.kt — Light & Dark ColorSchemes
// ============================================================================
/*
// --- Light ---
    EchoAppearancePreset.FOLIO -> LightColorScheme.copy(
        primary = Color(0xFF6F3345),
        onPrimary = Color(0xFFFFF9F2),
        primaryContainer = Color(0xFFE8D4D5),
        onPrimaryContainer = Color(0xFF401B28),
        secondary = Color(0xFF765B38),
        onSecondary = Color(0xFFFFFAF0),
        secondaryContainer = Color(0xFFE7DAC4),
        onSecondaryContainer = Color(0xFF3D2C17),
        tertiary = Color(0xFF385D5A),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD4E1DB),
        onTertiaryContainer = Color(0xFF193531),
        background = Color(0xFFF3EDDF),
        onBackground = Color(0xFF2D2A26),
        surface = Color(0xFFFAF5E9),
        onSurface = Color(0xFF2D2A26),
        surfaceVariant = Color(0xFFE9E0CE),
        onSurfaceVariant = Color(0xFF625A4D),
        outline = Color(0xFF817665),
        outlineVariant = Color(0xFFCFC2AC),
        surfaceTint = Color(0xFF6F3345),
        surfaceContainerLowest = Color(0xFFFFFDF7),
        surfaceContainerLow = Color(0xFFFCF7EC),
        surfaceContainer = Color(0xFFF5EEDF),
        surfaceContainerHigh = Color(0xFFEDE3D1),
        surfaceContainerHighest = Color(0xFFE4D8C3)
    )
    EchoAppearancePreset.SONAR -> LightColorScheme.copy(
        primary = Color(0xFF007C69),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFC5E8DF),
        onPrimaryContainer = Color(0xFF073C33),
        secondary = Color(0xFF236477),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC8E0E6),
        onSecondaryContainer = Color(0xFF113944),
        tertiary = Color(0xFF596B45),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCE5D2),
        onTertiaryContainer = Color(0xFF2D3B20),
        background = Color(0xFFEAF1EE),
        onBackground = Color(0xFF132824),
        surface = Color(0xFFF4F8F5),
        onSurface = Color(0xFF132824),
        surfaceVariant = Color(0xFFD9E5E0),
        onSurfaceVariant = Color(0xFF48625B),
        outline = Color(0xFF5E7870),
        outlineVariant = Color(0xFFB3C8C0),
        surfaceTint = Color(0xFF007C69),
        surfaceContainerLowest = Color(0xFFFBFDFC),
        surfaceContainerLow = Color(0xFFF1F7F4),
        surfaceContainer = Color(0xFFE5EFEB),
        surfaceContainerHigh = Color(0xFFDAE7E2),
        surfaceContainerHighest = Color(0xFFCFDFD8)
    )
    EchoAppearancePreset.SCREENING -> LightColorScheme.copy(
        primary = Color(0xFF9C2935),
        onPrimary = Color(0xFFFFF8F6),
        primaryContainer = Color(0xFFF3D9DC),
        onPrimaryContainer = Color(0xFF450E15),
        secondary = Color(0xFF6B5327),
        onSecondary = Color(0xFFFFFAF0),
        secondaryContainer = Color(0xFFEBE0C8),
        onSecondaryContainer = Color(0xFF2E220C),
        tertiary = Color(0xFF335568),
        onTertiary = Color(0xFFF6FBFE),
        tertiaryContainer = Color(0xFFD5E4EC),
        onTertiaryContainer = Color(0xFF122C3A),
        background = Color(0xFFECEEF1),
        onBackground = Color(0xFF171A20),
        surface = Color(0xFFF7F8FA),
        onSurface = Color(0xFF171A20),
        surfaceVariant = Color(0xFFE0E3E8),
        onSurfaceVariant = Color(0xFF474E5A),
        outline = Color(0xFF6F7682),
        outlineVariant = Color(0xFFC4C9D2),
        surfaceTint = Color(0xFF9C2935),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F5F7),
        surfaceContainer = Color(0xFFECEEF2),
        surfaceContainerHigh = Color(0xFFE4E7EC),
        surfaceContainerHighest = Color(0xFFDCE0E6)
    )

// --- Dark ---
    EchoAppearancePreset.FOLIO -> DarkColorScheme.copy(
        primary = Color(0xFFE6B3BD),
        onPrimary = Color(0xFF401B28),
        primaryContainer = Color(0xFF61313F),
        onPrimaryContainer = Color(0xFFF4DDE0),
        secondary = Color(0xFFD6BB8F),
        onSecondary = Color(0xFF382912),
        secondaryContainer = Color(0xFF52432C),
        onSecondaryContainer = Color(0xFFEEE0C5),
        tertiary = Color(0xFFA8C8BD),
        onTertiary = Color(0xFF193531),
        tertiaryContainer = Color(0xFF354E48),
        onTertiaryContainer = Color(0xFFD8E8E0),
        background = Color(0xFF26221E),
        onBackground = Color(0xFFF0E6D4),
        surface = Color(0xFF322C26),
        onSurface = Color(0xFFF0E6D4),
        surfaceVariant = Color(0xFF453B31),
        onSurfaceVariant = Color(0xFFD0C1AA),
        outline = Color(0xFFAA9980),
        outlineVariant = Color(0xFF5B4D3E),
        surfaceTint = Color(0xFFE6B3BD),
        surfaceContainerLowest = Color(0xFF1D1A17),
        surfaceContainerLow = Color(0xFF2B2621),
        surfaceContainer = Color(0xFF352E27),
        surfaceContainerHigh = Color(0xFF40372D),
        surfaceContainerHighest = Color(0xFF4B4034)
    )
    EchoAppearancePreset.SONAR -> DarkColorScheme.copy(
        primary = Color(0xFF63F5D2),
        onPrimary = Color(0xFF04352C),
        primaryContainer = Color(0xFF125648),
        onPrimaryContainer = Color(0xFFC9F9E9),
        secondary = Color(0xFF82D7E8),
        onSecondary = Color(0xFF103943),
        secondaryContainer = Color(0xFF1C4B56),
        onSecondaryContainer = Color(0xFFD1EEF3),
        tertiary = Color(0xFFC0D798),
        onTertiary = Color(0xFF2D3B20),
        tertiaryContainer = Color(0xFF3E5031),
        onTertiaryContainer = Color(0xFFE0EBCF),
        background = Color(0xFF071411),
        onBackground = Color(0xFFD8EAE3),
        surface = Color(0xFF10211C),
        onSurface = Color(0xFFD8EAE3),
        surfaceVariant = Color(0xFF1B342C),
        onSurfaceVariant = Color(0xFFA8C4B9),
        outline = Color(0xFF71958A),
        outlineVariant = Color(0xFF315248),
        surfaceTint = Color(0xFF63F5D2),
        surfaceContainerLowest = Color(0xFF040D0B),
        surfaceContainerLow = Color(0xFF0C1B17),
        surfaceContainer = Color(0xFF122720),
        surfaceContainerHigh = Color(0xFF19332B),
        surfaceContainerHighest = Color(0xFF213F35)
    )
    EchoAppearancePreset.SCREENING -> DarkColorScheme.copy(
        primary = Color(0xFFD9675A),
        onPrimary = Color(0xFF260A07),
        primaryContainer = Color(0xFF4A1B17),
        onPrimaryContainer = Color(0xFFFFDAD4),
        secondary = Color(0xFFC8B78D),
        onSecondary = Color(0xFF2E2A1E),
        secondaryContainer = Color(0xFF443D2A),
        onSecondaryContainer = Color(0xFFF0E6CD),
        tertiary = Color(0xFF8FB0C4),
        onTertiary = Color(0xFF102A36),
        tertiaryContainer = Color(0xFF2A4350),
        onTertiaryContainer = Color(0xFFD5EAF2),
        background = Color(0xFF0B0C0E),
        onBackground = Color(0xFFF3EDDF),
        surface = Color(0xFF14161A),
        onSurface = Color(0xFFF3EDDF),
        surfaceVariant = Color(0xFF1E2127),
        onSurfaceVariant = Color(0xFFB7B0A2),
        outline = Color(0xFF7F7A6E),
        outlineVariant = Color(0xFF34373D),
        surfaceTint = Color(0xFFD9675A),
        surfaceContainerLowest = Color(0xFF060708),
        surfaceContainerLow = Color(0xFF101216),
        surfaceContainer = Color(0xFF191C21),
        surfaceContainerHigh = Color(0xFF22262D),
        surfaceContainerHighest = Color(0xFF2C3139)
    )
*/

// ============================================================================
// 4. Type.kt — echoTypographyFor branches
// ============================================================================
/*
        EchoAppearancePreset.FOLIO -> Typography.copy(
            displayLarge = Typography.displayLarge.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All),
            displayMedium = Typography.displayMedium.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All),
            displaySmall = Typography.displaySmall.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All),
            headlineLarge = Typography.headlineLarge.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Normal),
            headlineMedium = Typography.headlineMedium.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Normal),
            headlineSmall = Typography.headlineSmall.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Normal),
            titleLarge = Typography.titleLarge.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp),
            titleMedium = Typography.titleMedium.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, letterSpacing = .3.sp),
            bodyLarge = Typography.bodyLarge.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, lineHeight = 30.sp, letterSpacing = .2.sp),
            bodyMedium = Typography.bodyMedium.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, lineHeight = 26.sp, letterSpacing = .15.sp),
            bodySmall = Typography.bodySmall.copy(fontFamily = PaperFontFamily, fontSynthesis = FontSynthesis.All, lineHeight = 21.sp),
            labelSmall = Typography.labelSmall.copy(letterSpacing = .35.sp)
        )
        EchoAppearancePreset.SONAR -> Typography.copy(
            headlineLarge = Typography.headlineLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = .5.sp),
            headlineMedium = Typography.headlineMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = .5.sp),
            headlineSmall = Typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = .4.sp),
            titleLarge = Typography.titleLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = .4.sp),
            titleMedium = Typography.titleMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = .3.sp),
            labelLarge = Typography.labelLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = .6.sp),
            labelMedium = Typography.labelMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = .7.sp),
            labelSmall = Typography.labelSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = .6.sp),
            bodyLarge = Typography.bodyLarge.copy(lineHeight = 26.sp),
            bodyMedium = Typography.bodyMedium.copy(lineHeight = 22.sp)
        )
        EchoAppearancePreset.SCREENING -> Typography.copy(
            displayLarge = Typography.displayLarge.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .45.sp),
            displayMedium = Typography.displayMedium.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .4.sp),
            displaySmall = Typography.displaySmall.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .35.sp),
            headlineLarge = Typography.headlineLarge.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .6.sp),
            headlineMedium = Typography.headlineMedium.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .5.sp),
            headlineSmall = Typography.headlineSmall.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.SemiBold, letterSpacing = .4.sp),
            titleLarge = Typography.titleLarge.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.Bold, letterSpacing = .45.sp),
            titleMedium = Typography.titleMedium.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.SemiBold, letterSpacing = .35.sp),
            titleSmall = Typography.titleSmall.copy(fontFamily = CrispSansFontFamily, fontSynthesis = FontSynthesis.All, fontWeight = FontWeight.SemiBold, letterSpacing = .3.sp),
            bodyLarge = Typography.bodyLarge.copy(lineHeight = 27.sp, letterSpacing = .25.sp),
            bodyMedium = Typography.bodyMedium.copy(lineHeight = 23.sp, letterSpacing = .2.sp),
            bodySmall = Typography.bodySmall.copy(lineHeight = 18.sp, letterSpacing = .2.sp),
            labelLarge = Typography.labelLarge.copy(fontFamily = FontFamily.Monospace, letterSpacing = .5.sp),
            labelMedium = Typography.labelMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = .7.sp),
            labelSmall = Typography.labelSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = .6.sp)
        )
*/

// ============================================================================
// 5. EchoPaperTexture.kt — Surface patterns, frame ornaments & textures
// ============================================================================
/*
// --- Surface patterns ---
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
            var x = 0f; var column = 0
            while (x <= size.width) {
                drawLine(if (column % 5 == 0) majorGrid else minorGrid, Offset(x, 0f), Offset(x, size.height), .5.dp.toPx())
                x += step; column++
            }
            var y = 0f; var row = 0
            while (y <= size.height) {
                drawLine(if (row % 5 == 0) majorGrid else minorGrid, Offset(0f, y), Offset(size.width, y), .5.dp.toPx())
                y += step; row++
            }
            if (pageRuling) {
                val center = Offset((size.width - 28.dp.toPx()).coerceAtLeast(40.dp.toPx()), 96.dp.toPx())
                val outerR = 82.dp.toPx()
                val arcColor = majorGrid.copy(alpha = majorGrid.alpha * .85f)
                val ringStroke = Stroke(width = .65.dp.toPx())
                drawArc(
                    color = colors.primary.copy(alpha = if (dark) .055f else .04f),
                    startAngle = 122f, sweepAngle = 28f, useCenter = true,
                    topLeft = Offset(center.x - outerR, center.y - outerR), size = Size(outerR * 2f, outerR * 2f)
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
        if (style.surfacePattern == EchoSurfacePattern.FilmScanline && pageRuling) {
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
                val gateArm = 7.dp.toPx(); val gateStroke = .75.dp.toPx()
                val gateColor = colors.primary.copy(alpha = if (dark) .20f else .15f)
                val gxL = frameInset + 4.dp.toPx(); val gxR = size.width - frameInset - 4.dp.toPx()
                val gyT = frameInset + 4.dp.toPx(); val gyB = size.height - frameInset - 4.dp.toPx()
                drawLine(gateColor, Offset(gxL, gyT), Offset(gxL + gateArm, gyT), gateStroke)
                drawLine(gateColor, Offset(gxL, gyT), Offset(gxL, gyT + gateArm), gateStroke)
                drawLine(gateColor, Offset(gxR - gateArm, gyT), Offset(gxR, gyT), gateStroke)
                drawLine(gateColor, Offset(gxR, gyT), Offset(gxR, gyT + gateArm), gateStroke)
                drawLine(gateColor, Offset(gxL, gyB), Offset(gxL + gateArm, gyB), gateStroke)
                drawLine(gateColor, Offset(gxL, gyB - gateArm), Offset(gxL, gyB), gateStroke)
                drawLine(gateColor, Offset(gxR - gateArm, gyB), Offset(gxR, gyB), gateStroke)
                drawLine(gateColor, Offset(gxR, gyB - gateArm), Offset(gxR, gyB), gateStroke)
            }
            val step = 20.dp.toPx(); var tickY = 12.dp.toPx(); var idx = 0
            while (tickY < size.height) {
                val isMajor = idx % 4 == 0
                val tickLength = if (isMajor) 5.5.dp.toPx() else 3.dp.toPx()
                val tickW = if (isMajor) .8.dp.toPx() else .55.dp.toPx()
                drawLine(sprocketTick, Offset(0f, tickY), Offset(tickLength, tickY), tickW)
                drawLine(sprocketTick, Offset(size.width - tickLength, tickY), Offset(size.width, tickY), tickW)
                tickY += step; idx++
            }
        }

// --- Frame ornaments ---
            EchoFrameOrnament.ReelPerforation -> {
                val holeWidth = (if (compact) 4.5.dp else 6.5.dp).toPx()
                val holeHeight = (if (compact) 1.8.dp else 2.2.dp).toPx()
                val holeGap = (if (compact) 4.dp else 6.dp).toPx()
                val holeInset = 2.5.dp.toPx()
                val holeColor = secondary.copy(alpha = if (dark) .34f else .30f)
                if (!isUserBubble) {
                    var holeX = holeInset + 3.dp.toPx()
                    while (holeX + holeWidth <= size.width - holeInset) {
                        drawRoundRect(holeColor, Offset(holeX, holeInset), Size(holeWidth, holeHeight), CornerRadius(holeHeight / 2f, holeHeight / 2f), style = Stroke(width = .65.dp.toPx()))
                        if (!compact && size.height > 64.dp.toPx()) {
                            drawRoundRect(holeColor, Offset(holeX, size.height - holeInset - holeHeight), Size(holeWidth, holeHeight), CornerRadius(holeHeight / 2f, holeHeight / 2f), style = Stroke(width = .65.dp.toPx()))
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
                    val band = 3.5.dp.toPx(); val horizontalInset = 8.dp.toPx()
                    if (size.width > horizontalInset * 2f + band && size.height > band * 3f) {
                        val bandTop = 1.5.dp.toPx(); val bandRight = size.width - horizontalInset
                        clipRect(left = horizontalInset, top = bandTop, right = bandRight, bottom = bandTop + band) {
                            drawRect(primary.copy(alpha = if (dark) .26f else .20f), Offset(horizontalInset, bandTop), Size(bandRight - horizontalInset, band))
                            var stripeX = horizontalInset - band
                            while (stripeX < bandRight + band) {
                                drawLine(secondary.copy(alpha = if (dark) .52f else .46f), Offset(stripeX, bandTop + band), Offset(stripeX + band, bandTop), 1.1.dp.toPx())
                                stripeX += band * 2f
                            }
                        }
                        drawRect(secondary.copy(alpha = .66f), Offset(0f, band + 4.dp.toPx()), Size(1.8.dp.toPx(), (size.height - band - 8.dp.toPx()).coerceAtLeast(0f)))
                    }
                }
            }
            EchoFrameOrnament.FolioMargin -> {
                val marginX = (if (compact) 4.5.dp else 7.dp).toPx()
                val vPad = (if (compact) 4.dp else 6.dp).toPx().coerceAtMost(size.height * .25f)
                if (size.width > marginX * 4f && size.height > vPad * 2.5f) {
                    drawLine(primary.copy(alpha = if (dark) .48f else .40f), Offset(marginX, vPad), Offset(marginX, size.height - vPad), .85.dp.toPx())
                    drawLine(secondary.copy(alpha = if (dark) .32f else .26f), Offset(marginX + 2.2.dp.toPx(), vPad), Offset(marginX + 2.2.dp.toPx(), size.height - vPad), .5.dp.toPx())
                    if (!compact) {
                        val ky = vPad + 4.dp.toPx()
                        drawCircle(primary.copy(alpha = .72f), 1.6.dp.toPx(), Offset(marginX, ky), style = Stroke(width = .75.dp.toPx()))
                        drawCircle(secondary.copy(alpha = .75f), .75.dp.toPx(), Offset(marginX, ky))
                    }
                }
                if (isUserBubble && size.height > vPad * 2.4f) {
                    drawRect(primary.copy(alpha = if (dark) .66f else .56f), Offset(0f, vPad), Size(1.8.dp.toPx(), (size.height - vPad * 2f).coerceAtLeast(0f)))
                }
            }
            EchoFrameOrnament.SonarReticle -> {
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

// --- Paper texture seeds & generators ---
// Folio: seed=103, rgb(light)=0x75644F, rgb(dark)=0xE6DEC9, maxAlpha(light)=12, maxAlpha(dark)=9, 85 fibers length 3..11
// ProjectorGrain: seed=263, rgb(light)=0x505660, rgb(dark)=0xD9CFC0, maxAlpha(light)=14, maxAlpha(dark)=9, 170 grains + 7 vertical scratches
*/

// ============================================================================
// 6. EchoThemeChrome.kt — Dividers, Wordmarks & Clock/Duration
// ============================================================================
/*
// Dividers: RadarPulse, FolioSectionRule, FilmTrack
// Wordmarks: CinemaSlate ("ECHO" + clapperboard stripe + "REEL"), TelemetryHud ("ECHO :: RADAR"), FolioChapter ("§ ECHO")
// Clock formats:
//   TimecodeSubtitle -> "TC HH:mm:ss", duration "%02d:%02d.%d"
//   Marginalia       -> "¶ MM-dd HH:mm"
//   Telemetry        -> "[HH:mm]"
*/

// ============================================================================
// 7. SyntaxHighlighter.kt — Code Syntax Palettes & Header Labels
// ============================================================================
/*
// Dark:
//   Folio:  kw=0xFFEDBCC6, str=0xFFAED4C6, num=0xFFE4C696, cmt=0xFFBEA993, typ=0xFFE4D2B8, def=0xFFF0E6D4
//   Sonar:  kw=0xFF63F5D2, str=0xFFC0DF96, num=0xFFF6CF7E, cmt=0xFF93B3A8, typ=0xFF82D7E8, def=0xFFD8EAE3
//   Cinema: kw=0xFFE87E72, str=0xFFD6C496, num=0xFFF2B880, cmt=0xFFA8A194, typ=0xFF98BBD0, def=0xFFF3EDDF
// Light:
//   Folio:  kw=0xFF65283A, str=0xFF2A504C, num=0xFF6A4E28, cmt=0xFF574E42, typ=0xFF4D3A2C, def=0xFF2A2622
//   Sonar:  kw=0xFF006454, str=0xFF3E562C, num=0xFF7A4E14, cmt=0xFF3E564F, typ=0xFF1B5263, def=0xFF102420
//   Cinema: kw=0xFF861E2A, str=0xFF5A441C, num=0xFF7A3820, cmt=0xFF444A56, typ=0xFF27485A, def=0xFF15181E
// Headers:
//   Sonar  -> "[${lang.uppercase()}]"
//   Cinema -> "REEL // ${lang.uppercase()}"
//   Folio  -> "§ $lang"
*/

// ============================================================================
// 8. SettingsAppearanceTab.kt — Preset Options
// ============================================================================
/*
// AppearancePresetOption("folio", "拾页", "书行双栏朱墨批注与行首节刻、典籍双柱分隔、页边环结与校勘排版")
// AppearancePresetOption("sonar", "声呐", "雷达扫描扇区与回波光点、45°切角高亮斜边、脉冲分隔与荧光遥测")
// AppearancePresetOption("screening", "放映室", "银盐/暗房胶片齿孔与片门角标、斜纹场记板气泡、字幕条与时间码")
*/
