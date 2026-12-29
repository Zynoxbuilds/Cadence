package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.CadenceThemeId
import com.example.domain.RitualSoundCue

private val DaylightCleanScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SlateBlueSecondary,
    onSecondary = OnSlateBlueSecondary,
    secondaryContainer = SlateBlueContainer,
    onSecondaryContainer = OnSlateBlueContainer,
    tertiary = WarmOchreTertiary,
    onTertiary = OnWarmOchreTertiary,
    tertiaryContainer = WarmOchreContainer,
    onTertiaryContainer = OnWarmOchreContainer,
    background = DaylightBg,
    onBackground = InkCharcoal,
    surface = DaylightSurface,
    onSurface = InkCharcoal,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    outline = DaylightRule,
    outlineVariant = DaylightSubtleRule,
    error = TerracottaError,
    onError = OnTerracottaError,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer
)

private val SoftCharcoalDarkScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = OnSagePrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = SoftBlueSecondary,
    onSecondary = OnSoftBlueSecondary,
    secondaryContainer = SoftBlueContainer,
    onSecondaryContainer = OnSoftBlueContainer,
    tertiary = SandstoneTertiary,
    onTertiary = OnSandstoneTertiary,
    tertiaryContainer = SandstoneContainer,
    onTertiaryContainer = OnSandstoneContainer,
    background = CharcoalBg,
    onBackground = LinenInk,
    surface = CharcoalSurface,
    onSurface = LinenInk,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = PewterText,
    outline = CharcoalRule,
    outlineVariant = CharcoalSubtleRule,
    error = ClayError,
    onError = OnClayError,
    errorContainer = ClayContainer,
    onErrorContainer = OnClayContainer
)

// Optional Light: Linen & Olive
private val LinenOliveScheme = lightColorScheme(
    primary = Color(0xFF4F5E3F),
    onPrimary = Color(0xFFF7F8F4),
    primaryContainer = Color(0xFFE3E9DC),
    onPrimaryContainer = Color(0xFF232C1A),
    secondary = Color(0xFF4B6678),
    onSecondary = Color(0xFFF7FAFC),
    secondaryContainer = Color(0xFFE1EAEF),
    onSecondaryContainer = Color(0xFF1F303B),
    tertiary = Color(0xFF9C6E42),
    onTertiary = Color(0xFFFFFAF5),
    tertiaryContainer = Color(0xFFF2E6D9),
    onTertiaryContainer = Color(0xFF3E2914),
    background = Color(0xFFF4F2EC),
    onBackground = Color(0xFF1F201C),
    surface = Color(0xFFFCFBFA),
    onSurface = Color(0xFF1F201C),
    surfaceVariant = Color(0xFFE9E5DB),
    onSurfaceVariant = Color(0xFF5F5D55),
    outline = Color(0xFFD6D1C5),
    outlineVariant = Color(0xFFE4E0D5),
    error = TerracottaError,
    onError = OnTerracottaError,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer
)

// Optional Dark: Dusk Slate
private val DuskSlateScheme = darkColorScheme(
    primary = Color(0xFF87B4CF),
    onPrimary = Color(0xFF0E212D),
    primaryContainer = Color(0xFF1D303B),
    onPrimaryContainer = Color(0xFFD2E6F2),
    secondary = Color(0xFF84B59E),
    onSecondary = Color(0xFF0E231A),
    secondaryContainer = Color(0xFF1D3128),
    onSecondaryContainer = Color(0xFFD1E8DD),
    tertiary = Color(0xFFD8AF7C),
    onTertiary = Color(0xFF2D1E0C),
    tertiaryContainer = Color(0xFF34291C),
    onTertiaryContainer = Color(0xFFF2E0CA),
    background = Color(0xFF0F1317),
    onBackground = Color(0xFFEDF1F5),
    surface = Color(0xFF171D22),
    onSurface = Color(0xFFEDF1F5),
    surfaceVariant = Color(0xFF20282F),
    onSurfaceVariant = Color(0xFF97A4B0),
    outline = Color(0xFF2B353F),
    outlineVariant = Color(0xFF20272E),
    error = ClayError,
    onError = OnClayError,
    errorContainer = ClayContainer,
    onErrorContainer = OnClayContainer
)

// Optional Dark: Evening Cedar
private val EveningCedarScheme = darkColorScheme(
    primary = Color(0xFFCEAE83),
    onPrimary = Color(0xFF2B1E0D),
    primaryContainer = Color(0xFF362A1B),
    onPrimaryContainer = Color(0xFFF0E0C9),
    secondary = Color(0xFF85AE96),
    onSecondary = Color(0xFF0F2117),
    secondaryContainer = Color(0xFF1F2D25),
    onSecondaryContainer = Color(0xFFD2E5DA),
    tertiary = Color(0xFF8FAFC4),
    onTertiary = Color(0xFF11202B),
    tertiaryContainer = Color(0xFF202B33),
    onTertiaryContainer = Color(0xFFD4E3ED),
    background = Color(0xFF141210),
    onBackground = Color(0xFFF0ECE6),
    surface = Color(0xFF1D1916),
    onSurface = Color(0xFFF0ECE6),
    surfaceVariant = Color(0xFF28231F),
    onSurfaceVariant = Color(0xFFA49B92),
    outline = Color(0xFF362F2A),
    outlineVariant = Color(0xFF27221E),
    error = ClayError,
    onError = OnClayError,
    errorContainer = ClayContainer,
    onErrorContainer = OnClayContainer
)

private fun schemeFor(themeId: CadenceThemeId): ColorScheme = when (themeId) {
    CadenceThemeId.DAYLIGHT_PAPER -> DaylightCleanScheme
    CadenceThemeId.NOCTURNAL_MINT -> SoftCharcoalDarkScheme
    CadenceThemeId.FOREST_CANOPY -> LinenOliveScheme
    CadenceThemeId.SLATE_HORIZON -> DuskSlateScheme
    CadenceThemeId.WARM_TWILIGHT -> EveningCedarScheme
}

val CadenceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalCadenceThemeId = staticCompositionLocalOf { CadenceThemeId.DAYLIGHT_PAPER }
val LocalRitualSoundPlayer = staticCompositionLocalOf<(RitualSoundCue) -> Unit> { {} }

@Composable
fun CadenceTheme(
    darkTheme: Boolean = false,
    themeId: CadenceThemeId = if (darkTheme) CadenceThemeId.NOCTURNAL_MINT else CadenceThemeId.DAYLIGHT_PAPER,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val resolvedId = when {
        darkTheme && !themeId.isDarkDefault -> CadenceThemeId.NOCTURNAL_MINT
        !darkTheme && themeId.isDarkDefault -> CadenceThemeId.DAYLIGHT_PAPER
        else -> themeId
    }
    CompositionLocalProvider(
        LocalIsDarkTheme provides resolvedId.isDarkDefault,
        LocalCadenceThemeId provides resolvedId,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = schemeFor(resolvedId),
            typography = CadenceTypography,
            shapes = CadenceShapes,
            content = content
        )
    }
}
