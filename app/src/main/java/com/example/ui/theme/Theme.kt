package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.FontLook
import com.example.model.UltronAppearanceConfig
import com.example.model.WorkspaceMood

private fun buildTypography(fontLook: FontLook): Typography {
    if (fontLook == FontLook.CLEAN) {
        return UltronTypography.copy(
            displaySmall = UltronTypography.displaySmall.copy(fontFamily = PlusJakartaFontFamily),
            headlineSmall = UltronTypography.headlineSmall.copy(fontFamily = PlusJakartaFontFamily),
            titleLarge = UltronTypography.titleLarge.copy(fontFamily = PlusJakartaFontFamily),
            titleMedium = UltronTypography.titleMedium.copy(fontFamily = PlusJakartaFontFamily)
        )
    }
    return UltronTypography
}

@Composable
fun UltronTheme(
    activeMood: WorkspaceMood = WorkspaceMood.TACTICAL_FOCUS,
    appearance: UltronAppearanceConfig = UltronAppearanceConfig(),
    content: @Composable () -> Unit
) {
    val primaryColor = Color(appearance.accent.colorLong)
    val secondaryColor = Color(appearance.accent.secondaryLong)
    val moodTint = when (activeMood) {
        WorkspaceMood.TACTICAL_FOCUS -> primaryColor
        WorkspaceMood.DEEP_CODE -> CyanTertiary
        WorkspaceMood.SENTRY_GUARD -> AmberSecondary
        WorkspaceMood.RECOVERY_RELAX -> EmeraldNominal
    }

    val scheme = darkColorScheme(
        primary = primaryColor,
        onPrimary = Color(0xFF061014),
        primaryContainer = primaryColor.copy(alpha = 0.18f),
        onPrimaryContainer = TextPrimary,
        secondary = secondaryColor,
        onSecondary = ObsidianBg,
        secondaryContainer = secondaryColor.copy(alpha = 0.18f),
        onSecondaryContainer = TextPrimary,
        tertiary = moodTint,
        onTertiary = ObsidianBg,
        tertiaryContainer = moodTint.copy(alpha = 0.16f),
        onTertiaryContainer = TextPrimary,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = SurfacePanel,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceVariantDark,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLow = SurfacePanel,
        surfaceContainer = SurfaceElevated,
        surfaceContainerHigh = SurfaceVariantDark,
        outline = BorderOutline,
        outlineVariant = BorderOutline,
        error = CrimsonPrimary,
        onError = Color.White
    )

    val radius = appearance.cornerRadiusDp.coerceIn(6, 26)
    val shapes = Shapes(
        small = RoundedCornerShape((radius * 0.65f).dp),
        medium = RoundedCornerShape(radius.dp),
        large = RoundedCornerShape((radius + 6).dp)
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = buildTypography(appearance.fontLook),
        shapes = shapes,
        content = content
    )
}
