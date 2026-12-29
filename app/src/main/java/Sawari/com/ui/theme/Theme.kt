package Sawari.com.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import Sawari.com.model.SawariAppTheme

val LocalSawariAppTheme = staticCompositionLocalOf { SawariAppTheme.STANDARD_LIGHT }
val LocalSawariPalette = staticCompositionLocalOf { StandardLightPalette }

private fun buildColorScheme(palette: SawariThemePalette): ColorScheme {
    return if (palette.isDark) {
        darkColorScheme(
            primary = palette.sawariAmber,
            onPrimary = palette.onAmberText,
            primaryContainer = palette.sawariAmberSurface,
            onPrimaryContainer = palette.sawariAmberBright,
            secondary = palette.sawariEmerald,
            onSecondary = Color(0xFF04101A),
            secondaryContainer = palette.sawariEmeraldSurface,
            onSecondaryContainer = palette.sawariEmeraldBright,
            tertiary = palette.sawariBlue,
            onTertiary = Color.White,
            tertiaryContainer = palette.sawariBlueSurface,
            onTertiaryContainer = Color(0xFFBFDBFE),
            background = palette.obsidianBg,
            onBackground = palette.textPrimary,
            surface = palette.charcoalSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedCard,
            onSurfaceVariant = palette.textSecondary,
            error = palette.sawariCoral,
            onError = Color.White,
            errorContainer = palette.sawariCoralSurface,
            onErrorContainer = Color(0xFFFECDD3),
            outline = palette.inputBorderColor,
            outlineVariant = palette.glassBorder
        )
    } else {
        lightColorScheme(
            primary = palette.sawariAmber,
            onPrimary = palette.onAmberText,
            primaryContainer = palette.sawariAmberSurface,
            onPrimaryContainer = palette.sawariAmberBright,
            secondary = palette.sawariEmerald,
            onSecondary = Color.White,
            secondaryContainer = palette.sawariEmeraldSurface,
            onSecondaryContainer = palette.sawariEmeraldBright,
            tertiary = palette.sawariBlue,
            onTertiary = Color.White,
            tertiaryContainer = palette.sawariBlueSurface,
            onTertiaryContainer = Color(0xFF1E3A8A),
            background = palette.obsidianBg,
            onBackground = palette.textPrimary,
            surface = palette.charcoalSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedCard,
            onSurfaceVariant = palette.textSecondary,
            error = palette.sawariCoral,
            onError = Color.White,
            errorContainer = palette.sawariCoralSurface,
            onErrorContainer = Color(0xFF991B1B),
            outline = palette.inputBorderColor,
            outlineVariant = palette.glassBorder
        )
    }
}

private fun buildShapes(palette: SawariThemePalette): Shapes {
    val base = palette.cardCornerRadiusDp
    return Shapes(
        small = RoundedCornerShape((base - 8).coerceAtLeast(8).dp),
        medium = RoundedCornerShape((base - 4).coerceAtLeast(10).dp),
        large = RoundedCornerShape(base.dp),
        extraLarge = RoundedCornerShape((base + 6).dp)
    )
}

val SawariShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * High-contrast, theme-aware input field colors with a filled background box
 * and clearly visible border (glowing neon border in Dark Neon Gaming mode).
 */
@Composable
fun sawariTextFieldColors(
    focusedBorderColor: Color = SawariAmberDark,
    unfocusedBorderColor: Color = InputBorderColor,
    containerColor: Color = InputFillBg,
    focusedContainerColor: Color = CharcoalSurface
): TextFieldColors {
    val palette = LocalSawariPalette.current
    val resolvedFocused = if (palette.hasNeonGlow && focusedBorderColor == palette.sawariAmberDark) {
        palette.neonBorderPrimary
    } else {
        focusedBorderColor
    }
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = resolvedFocused,
        unfocusedBorderColor = unfocusedBorderColor,
        disabledBorderColor = GlassBorder,
        errorBorderColor = SawariCoral,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = ElevatedCard,
        errorContainerColor = SawariCoralSurface.copy(alpha = 0.35f),
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        disabledTextColor = TextSecondary,
        focusedLabelColor = if (palette.hasNeonGlow) palette.neonBorderPrimary else TextPrimary,
        unfocusedLabelColor = TextSecondary,
        disabledLabelColor = TextMuted,
        focusedPlaceholderColor = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        focusedLeadingIconColor = if (palette.hasNeonGlow) palette.neonBorderPrimary else TextPrimary,
        unfocusedLeadingIconColor = TextSecondary,
        focusedTrailingIconColor = if (palette.hasNeonGlow) palette.neonBorderPrimary else TextPrimary,
        unfocusedTrailingIconColor = TextSecondary,
        cursorColor = if (palette.hasNeonGlow) palette.neonBorderPrimary else TextPrimary
    )
}

@Composable
fun SawariTheme(
    appTheme: SawariAppTheme = SawariAppTheme.STANDARD_LIGHT,
    content: @Composable () -> Unit
) {
    // Synchronize the reactive global token state immediately so every Composable recomposes cleanly
    if (SawariThemeState.activeTheme != appTheme) {
        SawariThemeState.activeTheme = appTheme
    }
    val palette = paletteFor(appTheme)
    val colorScheme = buildColorScheme(palette)
    val shapes = buildShapes(palette)
    val baseDensity = LocalDensity.current
    val refinedTextDensity = remember(baseDensity.density, baseDensity.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * 0.93f
        )
    }

    CompositionLocalProvider(
        LocalSawariAppTheme provides appTheme,
        LocalSawariPalette provides palette,
        LocalDensity provides refinedTextDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SawariTypography,
            shapes = shapes,
            content = content
        )
    }
}
