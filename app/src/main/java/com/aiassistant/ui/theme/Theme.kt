package com.aiassistant.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import com.aiassistant.utils.EchoAppearancePreset

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    outline = Outline,
    outlineVariant = OutlineVariant,
    surfaceTint = Primary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceTint = DarkPrimary,
    surfaceContainerLowest = Color(0xFF0A0F1E),
    surfaceContainerLow = Color(0xFF0E1526),
    surfaceContainer = Color(0xFF11192C),
    surfaceContainerHigh = Color(0xFF18233C),
    surfaceContainerHighest = Color(0xFF1E293B)
)

private fun lightColorSchemeFor(appearancePreset: String): ColorScheme = when (EchoAppearancePreset.sanitize(appearancePreset)) {
    EchoAppearancePreset.MONO -> LightColorScheme.copy(
        primary = Color(0xFF242424),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE9E9E9),
        onPrimaryContainer = Color(0xFF202020),
        secondary = Color(0xFF454545),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEDEDED),
        onSecondaryContainer = Color(0xFF242424),
        tertiary = Color(0xFF5A5A5A),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0F0F0),
        onTertiaryContainer = Color(0xFF303030),
        background = Color(0xFFF3F3F3),
        onBackground = Color(0xFF202020),
        surface = Color.White,
        onSurface = Color(0xFF202020),
        surfaceVariant = Color(0xFFF5F5F5),
        onSurfaceVariant = Color(0xFF606060),
        outline = Color(0xFF777777),
        outlineVariant = Color(0xFFD9D9D9),
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFF1F1F1),
        surfaceContainerHigh = Color(0xFFE9E9E9),
        surfaceContainerHighest = Color(0xFFE1E1E1)
    )
    EchoAppearancePreset.CLEAR_SKY -> LightColorScheme.copy(
        primary = Color(0xFF2C73B7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEBFF),
        onPrimaryContainer = Color(0xFF12345D),
        secondary = Color(0xFF197C9E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC5EDFF),
        onSecondaryContainer = Color(0xFF073A4C),
        tertiary = Color(0xFF536DB3),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0E7FF),
        onTertiaryContainer = Color(0xFF1C2B5A),
        background = Color(0xFFFBFDFF),
        onBackground = Color(0xFF21364B),
        surface = Color.White,
        onSurface = Color(0xFF21364B),
        surfaceVariant = Color(0xFFEDF4FC),
        onSurfaceVariant = Color(0xFF526779),
        outline = Color(0xFF718496),
        outlineVariant = Color(0xFFE0E8F0),
        surfaceTint = Color(0xFF2C73B7),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F9FE),
        surfaceContainer = Color(0xFFEDF4FC),
        surfaceContainerHigh = Color(0xFFE6EFF8),
        surfaceContainerHighest = Color(0xFFDEE8F3)
    )
    EchoAppearancePreset.NIGHT_VOYAGE -> LightColorScheme.copy(
        primary = Color(0xFF486657),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7E9DD),
        onPrimaryContainer = Color(0xFF172B29),
        secondary = Color(0xFF795C23),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF2E2BB),
        onSecondaryContainer = Color(0xFF3A2B0D),
        tertiary = Color(0xFF526A6B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD9E9E7),
        onTertiaryContainer = Color(0xFF1B3635),
        background = Color(0xFFF3F6F2),
        onBackground = Color(0xFF20372F),
        surface = Color(0xFFFAFCF8),
        onSurface = Color(0xFF20372F),
        surfaceVariant = Color(0xFFE3EBE3),
        onSurfaceVariant = Color(0xFF536657),
        outline = Color(0xFF758577),
        outlineVariant = Color(0xFFCDD8CC),
        surfaceTint = Color(0xFF486657),
        surfaceContainerLowest = Color(0xFFFEFFFB),
        surfaceContainerLow = Color(0xFFF3F6EF),
        surfaceContainer = Color(0xFFEDF2E9),
        surfaceContainerHigh = Color(0xFFE6ECE2),
        surfaceContainerHighest = Color(0xFFDFE6DB)
    )
    EchoAppearancePreset.INDEX -> LightColorScheme.copy(
        primary = Color(0xFFAF4D34),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF2DED3),
        onPrimaryContainer = Color(0xFF582314),
        secondary = Color(0xFF706354),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEFE3D4),
        onSecondaryContainer = Color(0xFF3F3325),
        tertiary = Color(0xFF6B704E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE7E9D2),
        onTertiaryContainer = Color(0xFF30351B),
        background = Color(0xFFFAF8F3),
        onBackground = Color(0xFF312D29),
        surface = Color(0xFFFFFCF7),
        onSurface = Color(0xFF312D29),
        surfaceVariant = Color(0xFFF0E7DF),
        onSurfaceVariant = Color(0xFF695F54),
        outline = Color(0xFF877B6D),
        outlineVariant = Color(0xFFDDD6CD),
        surfaceTint = Color(0xFFAF4D34),
        surfaceContainerLowest = Color(0xFFFFFDFA),
        surfaceContainerLow = Color(0xFFF9F3EB),
        surfaceContainer = Color(0xFFF3EDE4),
        surfaceContainerHigh = Color(0xFFEDE5DC),
        surfaceContainerHighest = Color(0xFFE7DED4)
    )
    EchoAppearancePreset.DECKLE -> LightColorScheme.copy(
        primary = Color(0xFF6E431E),
        onPrimary = Color(0xFFFFF9EE),
        primaryContainer = Color(0xFFE5CFAF),
        onPrimaryContainer = Color(0xFF38200A),
        secondary = Color(0xFF475D30),
        onSecondary = Color(0xFFF9FCEB),
        secondaryContainer = Color(0xFFD7E3C3),
        onSecondaryContainer = Color(0xFF1E2C11),
        tertiary = Color(0xFF863B27),
        onTertiary = Color(0xFFFFF7F2),
        tertiaryContainer = Color(0xFFEED0C4),
        onTertiaryContainer = Color(0xFF441B10),
        background = Color(0xFFF2E6CC),
        onBackground = Color(0xFF2E2216),
        surface = Color(0xFFFBF3E2),
        onSurface = Color(0xFF2E2216),
        surfaceVariant = Color(0xFFE6D5B5),
        onSurfaceVariant = Color(0xFF54422F),
        outline = Color(0xFF7A654A),
        outlineVariant = Color(0xFFC9B594),
        surfaceTint = Color(0xFF6E431E),
        surfaceContainerLowest = Color(0xFFFFFBF0),
        surfaceContainerLow = Color(0xFFF8EED8),
        surfaceContainer = Color(0xFFEFE2C6),
        surfaceContainerHigh = Color(0xFFE6D6B6),
        surfaceContainerHighest = Color(0xFFDCC9A5)
    )
    EchoAppearancePreset.COTTON -> LightColorScheme.copy(
        primary = Color(0xFF375D70),
        onPrimary = Color(0xFFF8FCFF),
        primaryContainer = Color(0xFFD5E5EA),
        onPrimaryContainer = Color(0xFF183643),
        secondary = Color(0xFF57696A),
        onSecondary = Color(0xFFF8FCFB),
        secondaryContainer = Color(0xFFDDE7E5),
        onSecondaryContainer = Color(0xFF263A3B),
        tertiary = Color(0xFF5E7565),
        onTertiary = Color(0xFFF8FCF8),
        tertiaryContainer = Color(0xFFDCE8DE),
        onTertiaryContainer = Color(0xFF273A2B),
        background = Color(0xFFF4F5F1),
        onBackground = Color(0xFF2A373A),
        surface = Color(0xFFFAFBF7),
        onSurface = Color(0xFF2A373A),
        surfaceVariant = Color(0xFFE7ECE8),
        onSurfaceVariant = Color(0xFF536568),
        outline = Color(0xFF6F8181),
        outlineVariant = Color(0xFFC6CFCC),
        surfaceTint = Color(0xFF375D70),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFCF9),
        surfaceContainer = Color(0xFFF2F5F1),
        surfaceContainerHigh = Color(0xFFEAEFEC),
        surfaceContainerHighest = Color(0xFFE1E9E5)
    )
    EchoAppearancePreset.BAUHAUS -> LightColorScheme.copy(
        primary = Color(0xFFC93F32),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF2C2B8),
        onPrimaryContainer = Color(0xFF531710),
        secondary = Color(0xFF1668B4),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC4DCF2),
        onSecondaryContainer = Color(0xFF0B355E),
        tertiary = Color(0xFFE2AC18),
        onTertiary = Color(0xFF211B08),
        tertiaryContainer = Color(0xFFF3DF9A),
        onTertiaryContainer = Color(0xFF423208),
        background = Color(0xFFF2EDDF),
        onBackground = Color(0xFF22221E),
        surface = Color(0xFFFFFBEF),
        onSurface = Color(0xFF22221E),
        surfaceVariant = Color(0xFFE7DFCE),
        onSurfaceVariant = Color(0xFF565249),
        outline = Color(0xFF292924),
        outlineVariant = Color(0xFF777166),
        surfaceTint = Color(0xFFC93F32),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFBEF),
        surfaceContainer = Color(0xFFF3EBD9),
        surfaceContainerHigh = Color(0xFFE9DFC9),
        surfaceContainerHighest = Color(0xFFDCD1BA)
    )
    EchoAppearancePreset.CELADON -> LightColorScheme.copy(
        primary = Color(0xFF286860),
        onPrimary = Color(0xFFF8FCFB),
        primaryContainer = Color(0xFFD2E8E3),
        onPrimaryContainer = Color(0xFF123834),
        secondary = Color(0xFF825F32),
        onSecondary = Color(0xFFFFFBF4),
        secondaryContainer = Color(0xFFEFE3CE),
        onSecondaryContainer = Color(0xFF3B2912),
        tertiary = Color(0xFF43664C),
        onTertiary = Color(0xFFF8FCF8),
        tertiaryContainer = Color(0xFFD6E7D8),
        onTertiaryContainer = Color(0xFF193320),
        background = Color(0xFFEDF3F0),
        onBackground = Color(0xFF1C302D),
        surface = Color(0xFFF7FBF9),
        onSurface = Color(0xFF1C302D),
        surfaceVariant = Color(0xFFE1ECE7),
        onSurfaceVariant = Color(0xFF435A56),
        outline = Color(0xFF64807B),
        outlineVariant = Color(0xFFBDD0CA),
        surfaceTint = Color(0xFF286860),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF3F8F5),
        surfaceContainer = Color(0xFFEAF2EE),
        surfaceContainerHigh = Color(0xFFE1ECE7),
        surfaceContainerHighest = Color(0xFFD6E4DE)
    )
    EchoAppearancePreset.BLUEPRINT -> LightColorScheme.copy(
        primary = Color(0xFF1A53A1),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E6FB),
        onPrimaryContainer = Color(0xFF0E2E5C),
        secondary = Color(0xFFA83D2A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF7DAD3),
        onSecondaryContainer = Color(0xFF521910),
        tertiary = Color(0xFF325B78),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD3E6F2),
        onTertiaryContainer = Color(0xFF133145),
        background = Color(0xFFEEF3F8),
        onBackground = Color(0xFF13243A),
        surface = Color(0xFFF9FBFE),
        onSurface = Color(0xFF13243A),
        surfaceVariant = Color(0xFFDFE8F2),
        onSurfaceVariant = Color(0xFF41556E),
        outline = Color(0xFF4D6B94),
        outlineVariant = Color(0xFFB5C7DE),
        surfaceTint = Color(0xFF1A53A1),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F8FC),
        surfaceContainer = Color(0xFFE8EFF7),
        surfaceContainerHigh = Color(0xFFDCE7F3),
        surfaceContainerHighest = Color(0xFFD0DFEE)
    )
    EchoAppearancePreset.LACQUER -> LightColorScheme.copy(
        primary = Color(0xFFA61C1B),
        onPrimary = Color(0xFFFFF8F6),
        primaryContainer = Color(0xFFF4CFCB),
        onPrimaryContainer = Color(0xFF4C0B0B),
        secondary = Color(0xFF855A06),
        onSecondary = Color(0xFFFFFBF0),
        secondaryContainer = Color(0xFFF0DFB8),
        onSecondaryContainer = Color(0xFF3B2600),
        tertiary = Color(0xFF156358),
        onTertiary = Color(0xFFF5FDFB),
        tertiaryContainer = Color(0xFFCAE5DF),
        onTertiaryContainer = Color(0xFF07312B),
        background = Color(0xFFF5EAEA),
        onBackground = Color(0xFF241516),
        surface = Color(0xFFFFF7F6),
        onSurface = Color(0xFF241516),
        surfaceVariant = Color(0xFFEAD8D7),
        onSurfaceVariant = Color(0xFF5B4344),
        outline = Color(0xFF8A6866),
        outlineVariant = Color(0xFFD4BCBA),
        surfaceTint = Color(0xFFA61C1B),
        surfaceContainerLowest = Color(0xFFFFFCFB),
        surfaceContainerLow = Color(0xFFFAF0EF),
        surfaceContainer = Color(0xFFF2E4E3),
        surfaceContainerHigh = Color(0xFFE9D8D7),
        surfaceContainerHighest = Color(0xFFE0CBC9)
    )
    EchoAppearancePreset.EDITION -> LightColorScheme.copy(
        primary = Color(0xFF185060),
        onPrimary = Color(0xFFF5FBFC),
        primaryContainer = Color(0xFFCDE4EA),
        onPrimaryContainer = Color(0xFF0A2B35),
        secondary = Color(0xFF854D14),
        onSecondary = Color(0xFFFFF9F0),
        secondaryContainer = Color(0xFFF0DFC6),
        onSecondaryContainer = Color(0xFF3A2005),
        tertiary = Color(0xFF4F4475),
        onTertiary = Color(0xFFF8F6FF),
        tertiaryContainer = Color(0xFFDFDAF0),
        onTertiaryContainer = Color(0xFF221B3D),
        background = Color(0xFFE8ECEF),
        onBackground = Color(0xFF14191D),
        surface = Color(0xFFF7F9FA),
        onSurface = Color(0xFF14191D),
        surfaceVariant = Color(0xFFDCE2E7),
        onSurfaceVariant = Color(0xFF445059),
        outline = Color(0xFF5D6B76),
        outlineVariant = Color(0xFFBFC8CF),
        surfaceTint = Color(0xFF185060),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1F4F6),
        surfaceContainer = Color(0xFFE6EBEF),
        surfaceContainerHigh = Color(0xFFDCE3E8),
        surfaceContainerHighest = Color(0xFFD2DBE1)
    )
    else -> LightColorScheme
}

private fun darkColorSchemeFor(appearancePreset: String): ColorScheme = when (EchoAppearancePreset.sanitize(appearancePreset)) {
    EchoAppearancePreset.MONO -> DarkColorScheme.copy(
        primary = Color(0xFFE0E0E0),
        onPrimary = Color(0xFF181818),
        primaryContainer = Color(0xFF303030),
        onPrimaryContainer = Color(0xFFEEEEEE),
        secondary = Color(0xFFD0D0D0),
        onSecondary = Color(0xFF181818),
        secondaryContainer = Color(0xFF2A2A2A),
        onSecondaryContainer = Color(0xFFE5E5E5),
        tertiary = Color(0xFFBBBBBB),
        onTertiary = Color(0xFF181818),
        tertiaryContainer = Color(0xFF262626),
        onTertiaryContainer = Color(0xFFE0E0E0),
        background = Color(0xFF121212),
        onBackground = Color(0xFFEEEEEE),
        surface = Color(0xFF1D1D1D),
        onSurface = Color(0xFFEEEEEE),
        surfaceVariant = Color(0xFF262626),
        onSurfaceVariant = Color(0xFFB0B0B0),
        outline = Color(0xFF929292),
        outlineVariant = Color(0xFF454545),
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = Color(0xFF0D0D0D),
        surfaceContainerLow = Color(0xFF171717),
        surfaceContainer = Color(0xFF1D1D1D),
        surfaceContainerHigh = Color(0xFF262626),
        surfaceContainerHighest = Color(0xFF303030)
    )
    EchoAppearancePreset.CLEAR_SKY -> DarkColorScheme.copy(
        primary = Color(0xFF9CC4FF),
        onPrimary = Color(0xFF08284F),
        primaryContainer = Color(0xFF1A4A82),
        onPrimaryContainer = Color(0xFFD8E9FF),
        secondary = Color(0xFF83D3F0),
        onSecondary = Color(0xFF003546),
        secondaryContainer = Color(0xFF075A73),
        onSecondaryContainer = Color(0xFFC5EDFF),
        tertiary = Color(0xFFB8C6FF),
        onTertiary = Color(0xFF202F63),
        tertiaryContainer = Color(0xFF394A82),
        onTertiaryContainer = Color(0xFFE0E7FF),
        background = Color(0xFF0E1925),
        onBackground = Color(0xFFE4EDF6),
        surface = Color(0xFF172838),
        onSurface = Color(0xFFE4EDF6),
        surfaceVariant = Color(0xFF243B4E),
        onSurfaceVariant = Color(0xFFB8CADB),
        outline = Color(0xFF8298AB),
        outlineVariant = Color(0xFF3B5367),
        surfaceTint = Color(0xFF9CC4FF),
        surfaceContainerLowest = Color(0xFF09131D),
        surfaceContainerLow = Color(0xFF132331),
        surfaceContainer = Color(0xFF192C3B),
        surfaceContainerHigh = Color(0xFF213747),
        surfaceContainerHighest = Color(0xFF2A4254)
    )
    EchoAppearancePreset.NIGHT_VOYAGE -> DarkColorScheme.copy(
        primary = Color(0xFFD6BB83),
        onPrimary = Color(0xFF172B29),
        primaryContainer = Color(0xFF55482D),
        onPrimaryContainer = Color(0xFFF1DEB5),
        secondary = Color(0xFFA5C9AD),
        onSecondary = Color(0xFF20372A),
        secondaryContainer = Color(0xFF354F3D),
        onSecondaryContainer = Color(0xFFD7E9DD),
        tertiary = Color(0xFFAECBD0),
        onTertiary = Color(0xFF183539),
        tertiaryContainer = Color(0xFF365358),
        onTertiaryContainer = Color(0xFFD9E9E7),
        background = Color(0xFF172B29),
        onBackground = Color(0xFFECEDE2),
        surface = Color(0xFF203630),
        onSurface = Color(0xFFECEDE2),
        surfaceVariant = Color(0xFF2A443A),
        onSurfaceVariant = Color(0xFFB9C8BB),
        outline = Color(0xFF829388),
        outlineVariant = Color(0xFF3F5548),
        surfaceTint = Color(0xFFD6BB83),
        surfaceContainerLowest = Color(0xFF10211D),
        surfaceContainerLow = Color(0xFF1A2D27),
        surfaceContainer = Color(0xFF20362E),
        surfaceContainerHigh = Color(0xFF294137),
        surfaceContainerHighest = Color(0xFF324B40)
    )
    EchoAppearancePreset.INDEX -> DarkColorScheme.copy(
        primary = Color(0xFFECA48B),
        onPrimary = Color(0xFF522415),
        primaryContainer = Color(0xFF783C29),
        onPrimaryContainer = Color(0xFFF2DED3),
        secondary = Color(0xFFD2C2AD),
        onSecondary = Color(0xFF3F3325),
        secondaryContainer = Color(0xFF574B3B),
        onSecondaryContainer = Color(0xFFEFE3D4),
        tertiary = Color(0xFFC4C99E),
        onTertiary = Color(0xFF30351B),
        tertiaryContainer = Color(0xFF4D5234),
        onTertiaryContainer = Color(0xFFE7E9D2),
        background = Color(0xFF221E1B),
        onBackground = Color(0xFFF1E8DE),
        surface = Color(0xFF2E2823),
        onSurface = Color(0xFFF1E8DE),
        surfaceVariant = Color(0xFF42382F),
        onSurfaceVariant = Color(0xFFD5C7B9),
        outline = Color(0xFFA19282),
        outlineVariant = Color(0xFF584D41),
        surfaceTint = Color(0xFFECA48B),
        surfaceContainerLowest = Color(0xFF1C1815),
        surfaceContainerLow = Color(0xFF28221D),
        surfaceContainer = Color(0xFF302922),
        surfaceContainerHigh = Color(0xFF3B322A),
        surfaceContainerHighest = Color(0xFF463B32)
    )
    EchoAppearancePreset.DECKLE -> DarkColorScheme.copy(
        primary = Color(0xFFE4BA82),
        onPrimary = Color(0xFF3B230B),
        primaryContainer = Color(0xFF5C3B1A),
        onPrimaryContainer = Color(0xFFFAE4C3),
        secondary = Color(0xFFAFC88B),
        onSecondary = Color(0xFF1E2D10),
        secondaryContainer = Color(0xFF384C24),
        onSecondaryContainer = Color(0xFFDCEBC4),
        tertiary = Color(0xFFE69E87),
        onTertiary = Color(0xFF42190F),
        tertiaryContainer = Color(0xFF652C1E),
        onTertiaryContainer = Color(0xFFFCDCD2),
        background = Color(0xFF1F1811),
        onBackground = Color(0xFFF4E7CF),
        surface = Color(0xFF2A2017),
        onSurface = Color(0xFFF4E7CF),
        surfaceVariant = Color(0xFF3D2F22),
        onSurfaceVariant = Color(0xFFCEBBA0),
        outline = Color(0xFFA38F72),
        outlineVariant = Color(0xFF544332),
        surfaceTint = Color(0xFFE4BA82),
        surfaceContainerLowest = Color(0xFF17110C),
        surfaceContainerLow = Color(0xFF241B13),
        surfaceContainer = Color(0xFF2E2319),
        surfaceContainerHigh = Color(0xFF392C20),
        surfaceContainerHighest = Color(0xFF453627)
    )
    EchoAppearancePreset.COTTON -> DarkColorScheme.copy(
        primary = Color(0xFF9CC9DD),
        onPrimary = Color(0xFF0D2D3B),
        primaryContainer = Color(0xFF2F586A),
        onPrimaryContainer = Color(0xFFD5EBF3),
        secondary = Color(0xFFB7CDCB),
        onSecondary = Color(0xFF1B3032),
        secondaryContainer = Color(0xFF3B5153),
        onSecondaryContainer = Color(0xFFDDEBEA),
        tertiary = Color(0xFFB7D0BD),
        onTertiary = Color(0xFF193124),
        tertiaryContainer = Color(0xFF3B5442),
        onTertiaryContainer = Color(0xFFDAEBDD),
        background = Color(0xFF1F292B),
        onBackground = Color(0xFFE8F1EF),
        surface = Color(0xFF293538),
        onSurface = Color(0xFFE8F1EF),
        surfaceVariant = Color(0xFF344347),
        onSurfaceVariant = Color(0xFFB5C8C8),
        outline = Color(0xFF91A6A5),
        outlineVariant = Color(0xFF4C6262),
        surfaceTint = Color(0xFF9CC9DD),
        surfaceContainerLowest = Color(0xFF172022),
        surfaceContainerLow = Color(0xFF222D30),
        surfaceContainer = Color(0xFF2A373A),
        surfaceContainerHigh = Color(0xFF334246),
        surfaceContainerHighest = Color(0xFF3B4D51)
    )
    EchoAppearancePreset.BAUHAUS -> DarkColorScheme.copy(
        primary = Color(0xFFFF796B),
        onPrimary = Color(0xFF46130D),
        primaryContainer = Color(0xFF793027),
        onPrimaryContainer = Color(0xFFFFDAD3),
        secondary = Color(0xFF79BBFF),
        onSecondary = Color(0xFF0B355E),
        secondaryContainer = Color(0xFF254F78),
        onSecondaryContainer = Color(0xFFD6E8FF),
        tertiary = Color(0xFFFFD552),
        onTertiary = Color(0xFF423208),
        tertiaryContainer = Color(0xFF6C571E),
        onTertiaryContainer = Color(0xFFFFEDB2),
        background = Color(0xFF191915),
        onBackground = Color(0xFFF2EBDD),
        surface = Color(0xFF27271F),
        onSurface = Color(0xFFF2EBDD),
        surfaceVariant = Color(0xFF3B392E),
        onSurfaceVariant = Color(0xFFD0C7B5),
        outline = Color(0xFFF0E7D5),
        outlineVariant = Color(0xFF918876),
        surfaceTint = Color(0xFFFF796B),
        surfaceContainerLowest = Color(0xFF10100D),
        surfaceContainerLow = Color(0xFF20201A),
        surfaceContainer = Color(0xFF2B2A22),
        surfaceContainerHigh = Color(0xFF38362B),
        surfaceContainerHighest = Color(0xFF454135)
    )
    EchoAppearancePreset.CELADON -> DarkColorScheme.copy(
        primary = Color(0xFF89CFC2),
        onPrimary = Color(0xFF0B302B),
        primaryContainer = Color(0xFF1F4F48),
        onPrimaryContainer = Color(0xFFD5F0EA),
        secondary = Color(0xFFD8B77E),
        onSecondary = Color(0xFF34240B),
        secondaryContainer = Color(0xFF543F1F),
        onSecondaryContainer = Color(0xFFF5E4C5),
        tertiary = Color(0xFF9EC4A6),
        onTertiary = Color(0xFF14311C),
        tertiaryContainer = Color(0xFF2D4D36),
        onTertiaryContainer = Color(0xFFD9EEDD),
        background = Color(0xFF111C1B),
        onBackground = Color(0xFFE3EFEA),
        surface = Color(0xFF192725),
        onSurface = Color(0xFFE3EFEA),
        surfaceVariant = Color(0xFF253835),
        onSurfaceVariant = Color(0xFFAFC5BF),
        outline = Color(0xFF7B9B94),
        outlineVariant = Color(0xFF38504B),
        surfaceTint = Color(0xFF89CFC2),
        surfaceContainerLowest = Color(0xFF0B1413),
        surfaceContainerLow = Color(0xFF152220),
        surfaceContainer = Color(0xFF1E2F2C),
        surfaceContainerHigh = Color(0xFF263B38),
        surfaceContainerHighest = Color(0xFF2F4743)
    )
    EchoAppearancePreset.BLUEPRINT -> DarkColorScheme.copy(
        primary = Color(0xFF7EC0FF),
        onPrimary = Color(0xFF08284D),
        primaryContainer = Color(0xFF15447A),
        onPrimaryContainer = Color(0xFFD8ECFF),
        secondary = Color(0xFFF29A80),
        onSecondary = Color(0xFF4D190C),
        secondaryContainer = Color(0xFF6E2E1E),
        onSecondaryContainer = Color(0xFFFCE0D6),
        tertiary = Color(0xFF8CD4E8),
        onTertiary = Color(0xFF0B313D),
        tertiaryContainer = Color(0xFF1E4B59),
        onTertiaryContainer = Color(0xFFD4F0F7),
        background = Color(0xFF0A1B2E),
        onBackground = Color(0xFFE5F0FA),
        surface = Color(0xFF112742),
        onSurface = Color(0xFFE5F0FA),
        surfaceVariant = Color(0xFF1D3859),
        onSurfaceVariant = Color(0xFFAFC4DC),
        outline = Color(0xFF769DC9),
        outlineVariant = Color(0xFF2C4D75),
        surfaceTint = Color(0xFF7EC0FF),
        surfaceContainerLowest = Color(0xFF061322),
        surfaceContainerLow = Color(0xFF0E2138),
        surfaceContainer = Color(0xFF162F4E),
        surfaceContainerHigh = Color(0xFF1E3C61),
        surfaceContainerHighest = Color(0xFF274A74)
    )
    EchoAppearancePreset.LACQUER -> DarkColorScheme.copy(
        primary = Color(0xFFF0C66A),
        onPrimary = Color(0xFF352300),
        primaryContainer = Color(0xFF593E0C),
        onPrimaryContainer = Color(0xFFFCE8BC),
        secondary = Color(0xFFF58374),
        onSecondary = Color(0xFF4A0E09),
        secondaryContainer = Color(0xFF6E1F17),
        onSecondaryContainer = Color(0xFFFFDAD4),
        tertiary = Color(0xFF7CD0C2),
        onTertiary = Color(0xFF082E28),
        tertiaryContainer = Color(0xFF1B4D45),
        onTertiaryContainer = Color(0xFFCEF2EB),
        background = Color(0xFF0E0A0A),
        onBackground = Color(0xFFF7ECE2),
        surface = Color(0xFF1B1313),
        onSurface = Color(0xFFF7ECE2),
        surfaceVariant = Color(0xFF2E2020),
        onSurfaceVariant = Color(0xFFD2BCBA),
        outline = Color(0xFFA58682),
        outlineVariant = Color(0xFF4D3837),
        surfaceTint = Color(0xFFF0C66A),
        surfaceContainerLowest = Color(0xFF090606),
        surfaceContainerLow = Color(0xFF150E0E),
        surfaceContainer = Color(0xFF211717),
        surfaceContainerHigh = Color(0xFF2B1F1E),
        surfaceContainerHighest = Color(0xFF372827)
    )
    EchoAppearancePreset.EDITION -> DarkColorScheme.copy(
        primary = Color(0xFF72CBE0),
        onPrimary = Color(0xFF062B35),
        primaryContainer = Color(0xFF174957),
        onPrimaryContainer = Color(0xFFD2F1F8),
        secondary = Color(0xFFE6B870),
        onSecondary = Color(0xFF382305),
        secondaryContainer = Color(0xFF593B10),
        onSecondaryContainer = Color(0xFFFBE8C5),
        tertiary = Color(0xFFBFB6EC),
        onTertiary = Color(0xFF241C42),
        tertiaryContainer = Color(0xFF3D3363),
        onTertiaryContainer = Color(0xFFEAE6FA),
        background = Color(0xFF101418),
        onBackground = Color(0xFFE6ECEF),
        surface = Color(0xFF181F25),
        onSurface = Color(0xFFE6ECEF),
        surfaceVariant = Color(0xFF242E36),
        onSurfaceVariant = Color(0xFFAEBCC7),
        outline = Color(0xFF7A8B98),
        outlineVariant = Color(0xFF36424C),
        surfaceTint = Color(0xFF72CBE0),
        surfaceContainerLowest = Color(0xFF0B0E11),
        surfaceContainerLow = Color(0xFF141A1F),
        surfaceContainer = Color(0xFF1C242B),
        surfaceContainerHigh = Color(0xFF242E37),
        surfaceContainerHighest = Color(0xFF2E3943)
    )
    else -> DarkColorScheme
}

/** Complete the semantic surface roles so menus, sheets, snackbars and dialogs use the same preset. */
internal fun echoColorScheme(appearancePreset: String, darkTheme: Boolean): ColorScheme {
    val colors = if (darkTheme) darkColorSchemeFor(appearancePreset) else lightColorSchemeFor(appearancePreset)
    val inverse = if (darkTheme) lightColorSchemeFor(appearancePreset) else darkColorSchemeFor(appearancePreset)
    return colors.copy(
        surfaceBright = if (darkTheme) colors.surfaceContainerHighest else colors.surface,
        surfaceDim = if (darkTheme) colors.background else colors.surfaceContainerHigh,
        inverseSurface = inverse.surface,
        inverseOnSurface = inverse.onSurface,
        inversePrimary = inverse.primary,
        scrim = Color.Black
    )
}

internal fun echoShapesFor(appearancePreset: String): Shapes {
    val style = echoThemeStyleFor(appearancePreset)
    return when {
        style.cutCorners -> Shapes(
            extraSmall = CutCornerShape(4.dp),
            small = CutCornerShape(6.dp),
            medium = CutCornerShape(8.dp),
            large = CutCornerShape(12.dp),
            extraLarge = CutCornerShape(16.dp)
        )
        style.flatSurfaces -> Shapes(
            extraSmall = RoundedCornerShape(2.dp),
            small = RoundedCornerShape(style.controlCornerRadius),
            medium = RoundedCornerShape(style.panelCornerRadius),
            large = RoundedCornerShape(style.dialogCornerRadius),
            extraLarge = RoundedCornerShape(style.dialogCornerRadius)
        )
        else -> Shapes()
    }
}

@Composable
fun AiApiAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // 默认不使用动态颜色，保持设计一致性
    appearancePreset: String = EchoAppearancePreset.EXISTING,
    content: @Composable () -> Unit
) {
    val themeStyle = echoThemeStyleFor(appearancePreset)
    val colorScheme = when {
        dynamicColor && EchoAppearancePreset.sanitize(appearancePreset) == EchoAppearancePreset.EXISTING &&
            !themeStyle.isMonochrome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        else -> echoColorScheme(appearancePreset, darkTheme)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivitySafely() ?: return@SideEffect
            val window = activity.window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalEchoThemeStyle provides themeStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = echoTypographyFor(appearancePreset),
            shapes = echoShapesFor(appearancePreset),
            content = content
        )
    }
}

private tailrec fun android.content.Context.findActivitySafely(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivitySafely()
    else -> null
}
