package Sawari.com.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import Sawari.com.model.SawariAppTheme

/**
 * Complete semantic color and visual style token table for Sawari's Multi-Theme Engine.
 * Supports Standard High-Contrast Light, Dark Neon Gaming (glowing cyber borders),
 * Midnight Royal Gold, Emerald Executive, and Sunset Ember themes.
 */
@Immutable
data class SawariThemePalette(
    val theme: SawariAppTheme,
    val isDark: Boolean,
    val hasNeonGlow: Boolean,
    val obsidianBg: Color,
    val charcoalSurface: Color,
    val elevatedCard: Color,
    val inputFillBg: Color,
    val inputBorderColor: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val subtleDivider: Color,
    val mapCanvasLight: Color,
    val sawariAmber: Color,
    val sawariAmberDark: Color,
    val sawariAmberBright: Color,
    val sawariAmberSurface: Color,
    val sawariAmberGlow: Color,
    val sawariEmerald: Color,
    val sawariEmeraldBright: Color,
    val sawariEmeraldSurface: Color,
    val sawariEmeraldGlow: Color,
    val sawariCoral: Color,
    val sawariCoralSurface: Color,
    val sawariBlue: Color,
    val sawariBlueSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAmberText: Color,
    val neonBorderPrimary: Color,
    val neonBorderSecondary: Color,
    val neonGlowColor: Color,
    val cardCornerRadiusDp: Int,
    val cardBorderWidthDp: Float,
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color
)

val StandardLightPalette = SawariThemePalette(
    theme = SawariAppTheme.STANDARD_LIGHT,
    isDark = false,
    hasNeonGlow = false,
    obsidianBg = Color(0xFFF4F6FA),
    charcoalSurface = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFF0F4FA),
    inputFillBg = Color(0xFFF7F9FC),
    inputBorderColor = Color(0xFF94A3B8),
    glassSurface = Color(0xFAFFFFFF),
    glassBorder = Color(0xFFDCE3EE),
    subtleDivider = Color(0xFFE2E8F0),
    mapCanvasLight = Color(0xFFE8EEF5),
    sawariAmber = Color(0xFFF59E0B),
    sawariAmberDark = Color(0xFFD97706),
    sawariAmberBright = Color(0xFF92400E),
    sawariAmberSurface = Color(0xFFFEF3C7),
    sawariAmberGlow = Color(0x28F59E0B),
    sawariEmerald = Color(0xFF059669),
    sawariEmeraldBright = Color(0xFF065F46),
    sawariEmeraldSurface = Color(0xFFD1FAE5),
    sawariEmeraldGlow = Color(0x24059669),
    sawariCoral = Color(0xFFDC2626),
    sawariCoralSurface = Color(0xFFFEE2E2),
    sawariBlue = Color(0xFF1D4ED8),
    sawariBlueSurface = Color(0xFFDBEAFE),
    textPrimary = Color(0xFF0B1220),
    textSecondary = Color(0xFF3B475C),
    textMuted = Color(0xFF5B687C),
    onAmberText = Color(0xFF090D16),
    neonBorderPrimary = Color(0xFFF59E0B),
    neonBorderSecondary = Color(0xFF059669),
    neonGlowColor = Color.Transparent,
    cardCornerRadiusDp = 20,
    cardBorderWidthDp = 1.1f,
    heroGradientStart = Color(0xFFF4F6FA),
    heroGradientMid = Color(0xFFEAF0F8),
    heroGradientEnd = Color(0xFFF4F6FA)
)

val DarkNeonGamingPalette = SawariThemePalette(
    theme = SawariAppTheme.DARK_NEON_GAMING,
    isDark = true,
    hasNeonGlow = true,
    obsidianBg = Color(0xFF080D1A),          // Deep Midnight Slate canvas
    charcoalSurface = Color(0xFF10182C),     // Clean elevated dark card surface
    elevatedCard = Color(0xFF18233E),        // Distinct layered inner tile
    inputFillBg = Color(0xFF0D1528),         // Crisp dark input well
    inputBorderColor = Color(0xFF334B75),    // Clean slate border (glows cyan on focus)
    glassSurface = Color(0xF510182C),
    glassBorder = Color(0xFF263554),         // Sleek subtle hairline instead of harsh cyan cage
    subtleDivider = Color(0xFF1E2B48),
    mapCanvasLight = Color(0xFF0A1024),
    sawariAmber = Color(0xFF00E5FF),         // Electric Neon Cyan primary CTAs
    sawariAmberDark = Color(0xFFE040FB),     // Refined Neon Magenta secondary accent
    sawariAmberBright = Color(0xFF5CEBFF),   // Crisp bright cyan ink on dark surfaces
    sawariAmberSurface = Color(0xFF0E293D),  // Deep Neon Cyan container tint
    sawariAmberGlow = Color(0x3800E5FF),
    sawariEmerald = Color(0xFF22EA6C),       // Vibrant Emerald-Neon Green
    sawariEmeraldBright = Color(0xFF7CF7A6), // High-contrast bright green ink
    sawariEmeraldSurface = Color(0xFF0D2E1E),
    sawariEmeraldGlow = Color(0x3022EA6C),
    sawariCoral = Color(0xFFFF4774),         // Crisp Coral-Rose alert
    sawariCoralSurface = Color(0xFF361221),
    sawariBlue = Color(0xFF60A5FA),          // Electric Sky Blue
    sawariBlueSurface = Color(0xFF132549),
    textPrimary = Color(0xFFF8FAFC),         // Pure Crisp White primary ink
    textSecondary = Color(0xFFD6E0F0),       // Bright silver-slate secondary ink
    textMuted = Color(0xFFA2B3CC),           // Clear readable muted ink
    onAmberText = Color(0xFF04121D),         // Deep Void Black on Neon Cyan CTA
    neonBorderPrimary = Color(0xFF00E5FF),   // Electric Cyan
    neonBorderSecondary = Color(0xFFE040FB), // Cyber Magenta
    neonGlowColor = Color(0xFF00E5FF),
    cardCornerRadiusDp = 18,                 // Modern friendly rounded corners
    cardBorderWidthDp = 1.15f,
    heroGradientStart = Color(0xFF080D1A),
    heroGradientMid = Color(0xFF111633),
    heroGradientEnd = Color(0xFF070F20)
)

val MidnightRoyalGoldPalette = SawariThemePalette(
    theme = SawariAppTheme.MIDNIGHT_ROYAL_GOLD,
    isDark = true,
    hasNeonGlow = true,
    obsidianBg = Color(0xFF090C14),
    charcoalSurface = Color(0xFF131826),
    elevatedCard = Color(0xFF1C2336),
    inputFillBg = Color(0xFF0F1422),
    inputBorderColor = Color(0xFFF59E0B),
    glassSurface = Color(0xF0131826),
    glassBorder = Color(0xFF3B455E),
    subtleDivider = Color(0xFF252E44),
    mapCanvasLight = Color(0xFF0D1220),
    sawariAmber = Color(0xFFFBBF24),
    sawariAmberDark = Color(0xFFF59E0B),
    sawariAmberBright = Color(0xFFFDE68A),
    sawariAmberSurface = Color(0xFF2C2210),
    sawariAmberGlow = Color(0x38FBBF24),
    sawariEmerald = Color(0xFF10B981),
    sawariEmeraldBright = Color(0xFF6EE7B7),
    sawariEmeraldSurface = Color(0xFF0E2A22),
    sawariEmeraldGlow = Color(0x3010B981),
    sawariCoral = Color(0xFFF87171),
    sawariCoralSurface = Color(0xFF34141A),
    sawariBlue = Color(0xFF60A5FA),
    sawariBlueSurface = Color(0xFF162442),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    onAmberText = Color(0xFF090D16),
    neonBorderPrimary = Color(0xFFFBBF24),
    neonBorderSecondary = Color(0xFF10B981),
    neonGlowColor = Color(0xFFF59E0B),
    cardCornerRadiusDp = 20,
    cardBorderWidthDp = 1.5f,
    heroGradientStart = Color(0xFF090C14),
    heroGradientMid = Color(0xFF171A29),
    heroGradientEnd = Color(0xFF090C14)
)

val ForestEmeraldProPalette = SawariThemePalette(
    theme = SawariAppTheme.FOREST_EMERALD_PRO,
    isDark = false,
    hasNeonGlow = false,
    obsidianBg = Color(0xFFECFDF5),
    charcoalSurface = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFE0F7EC),
    inputFillBg = Color(0xFFF2FBF7),
    inputBorderColor = Color(0xFF047857),
    glassSurface = Color(0xFAFFFFFF),
    glassBorder = Color(0xFFA7F3D0),
    subtleDivider = Color(0xFFA7F3D0),
    mapCanvasLight = Color(0xFFDFF7EB),
    sawariAmber = Color(0xFF059669),
    sawariAmberDark = Color(0xFF047857),
    sawariAmberBright = Color(0xFF065F46),
    sawariAmberSurface = Color(0xFFD1FAE5),
    sawariAmberGlow = Color(0x28059669),
    sawariEmerald = Color(0xFF0D9488),
    sawariEmeraldBright = Color(0xFF115E59),
    sawariEmeraldSurface = Color(0xFFCCFBF1),
    sawariEmeraldGlow = Color(0x240D9488),
    sawariCoral = Color(0xFFDC2626),
    sawariCoralSurface = Color(0xFFFEE2E2),
    sawariBlue = Color(0xFF0369A1),
    sawariBlueSurface = Color(0xFFE0F2FE),
    textPrimary = Color(0xFF052E16),
    textSecondary = Color(0xFF1F4D36),
    textMuted = Color(0xFF3F6A55),
    onAmberText = Color(0xFFFFFFFF),
    neonBorderPrimary = Color(0xFF059669),
    neonBorderSecondary = Color(0xFF0D9488),
    neonGlowColor = Color.Transparent,
    cardCornerRadiusDp = 20,
    cardBorderWidthDp = 1.25f,
    heroGradientStart = Color(0xFFECFDF5),
    heroGradientMid = Color(0xFFD1FAE5),
    heroGradientEnd = Color(0xFFECFDF5)
)

val SunsetCoralModernPalette = SawariThemePalette(
    theme = SawariAppTheme.SUNSET_CORAL_MODERN,
    isDark = false,
    hasNeonGlow = false,
    obsidianBg = Color(0xFFFFF7ED),
    charcoalSurface = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFFFEDD5),
    inputFillBg = Color(0xFFFFFAF5),
    inputBorderColor = Color(0xFFC2410C),
    glassSurface = Color(0xFAFFFFFF),
    glassBorder = Color(0xFFFDBA74),
    subtleDivider = Color(0xFFFED7AA),
    mapCanvasLight = Color(0xFFFFF1E0),
    sawariAmber = Color(0xFFEA580C),
    sawariAmberDark = Color(0xFFC2410C),
    sawariAmberBright = Color(0xFF9A3412),
    sawariAmberSurface = Color(0xFFFFEDD5),
    sawariAmberGlow = Color(0x28EA580C),
    sawariEmerald = Color(0xFF0F766E),
    sawariEmeraldBright = Color(0xFF115E59),
    sawariEmeraldSurface = Color(0xFFCCFBF1),
    sawariEmeraldGlow = Color(0x240F766E),
    sawariCoral = Color(0xFFE11D48),
    sawariCoralSurface = Color(0xFFFFE4E6),
    sawariBlue = Color(0xFF4338CA),
    sawariBlueSurface = Color(0xFFE0E7FF),
    textPrimary = Color(0xFF1C1917),
    textSecondary = Color(0xFF44403C),
    textMuted = Color(0xFF57534E),
    onAmberText = Color(0xFFFFFFFF),
    neonBorderPrimary = Color(0xFFEA580C),
    neonBorderSecondary = Color(0xFFE11D48),
    neonGlowColor = Color.Transparent,
    cardCornerRadiusDp = 22,
    cardBorderWidthDp = 1.25f,
    heroGradientStart = Color(0xFFFFF7ED),
    heroGradientMid = Color(0xFFFFEDD5),
    heroGradientEnd = Color(0xFFFFF7ED)
)

fun paletteFor(theme: SawariAppTheme): SawariThemePalette = when (theme) {
    SawariAppTheme.STANDARD_LIGHT -> StandardLightPalette
    SawariAppTheme.DARK_NEON_GAMING -> DarkNeonGamingPalette
    SawariAppTheme.MIDNIGHT_ROYAL_GOLD -> MidnightRoyalGoldPalette
    SawariAppTheme.FOREST_EMERALD_PRO -> ForestEmeraldProPalette
    SawariAppTheme.SUNSET_CORAL_MODERN -> SunsetCoralModernPalette
}

/**
 * Compose-observable active theme holder so every existing screen reading top-level color tokens
 * automatically recomposes live the instant Admin changes the app theme.
 */
object SawariThemeState {
    var activeTheme by mutableStateOf(SawariAppTheme.STANDARD_LIGHT)
    val currentPalette: SawariThemePalette
        get() = paletteFor(activeTheme)
}

// Reactive Sawari Semantic Color Tokens (dynamically driven by SawariThemeState.activeTheme)
val ObsidianBg: Color get() = SawariThemeState.currentPalette.obsidianBg
val CharcoalSurface: Color get() = SawariThemeState.currentPalette.charcoalSurface
val ElevatedCard: Color get() = SawariThemeState.currentPalette.elevatedCard
val InputFillBg: Color get() = SawariThemeState.currentPalette.inputFillBg
val InputBorderColor: Color get() = SawariThemeState.currentPalette.inputBorderColor
val GlassSurface: Color get() = SawariThemeState.currentPalette.glassSurface
val GlassBorder: Color get() = SawariThemeState.currentPalette.glassBorder
val SubtleDivider: Color get() = SawariThemeState.currentPalette.subtleDivider
val MapCanvasLight: Color get() = SawariThemeState.currentPalette.mapCanvasLight

val SawariAmber: Color get() = SawariThemeState.currentPalette.sawariAmber
val SawariAmberDark: Color get() = SawariThemeState.currentPalette.sawariAmberDark
val SawariAmberBright: Color get() = SawariThemeState.currentPalette.sawariAmberBright
val SawariAmberSurface: Color get() = SawariThemeState.currentPalette.sawariAmberSurface
val SawariAmberGlow: Color get() = SawariThemeState.currentPalette.sawariAmberGlow

val SawariEmerald: Color get() = SawariThemeState.currentPalette.sawariEmerald
val SawariEmeraldBright: Color get() = SawariThemeState.currentPalette.sawariEmeraldBright
val SawariEmeraldSurface: Color get() = SawariThemeState.currentPalette.sawariEmeraldSurface
val SawariEmeraldGlow: Color get() = SawariThemeState.currentPalette.sawariEmeraldGlow

val SawariCoral: Color get() = SawariThemeState.currentPalette.sawariCoral
val SawariCoralSurface: Color get() = SawariThemeState.currentPalette.sawariCoralSurface
val SawariBlue: Color get() = SawariThemeState.currentPalette.sawariBlue
val SawariBlueSurface: Color get() = SawariThemeState.currentPalette.sawariBlueSurface

val TextPrimary: Color get() = SawariThemeState.currentPalette.textPrimary
val TextSecondary: Color get() = SawariThemeState.currentPalette.textSecondary
val TextMuted: Color get() = SawariThemeState.currentPalette.textMuted
val OnAmberText: Color get() = SawariThemeState.currentPalette.onAmberText
