package com.crabby.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class CrabbyPalette(
    val bgDeep: Color,
    val bgElevated: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val coralHighlight: Color,
    val mintSuccess: Color,
    val amberWarn: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

fun paletteFor(themePreset: String, accentPreset: String): CrabbyPalette {
    val (accent, soft, glow) = when (accentPreset) {
        "ORCHID" -> Triple(Color(0xFFC06CFF), Color(0xFFE6C4FF), Color(0xFF8A38F5))
        "MINT_VIOLET" -> Triple(Color(0xFF7B8BFF), Color(0xFFC0CAFF), Color(0xFF4B5DF0))
        "ROSE_PLUM" -> Triple(Color(0xFFD86BFF), Color(0xFFFFBFE8), Color(0xFFA032D6))
        else -> Triple(Color(0xFF9B6BFF), Color(0xFFD2BEFF), Color(0xFF6B39E8))
    }

    return when (themePreset) {
        "MIDNIGHT_BERRY" -> CrabbyPalette(
            bgDeep = Color(0xFF0C0714),
            bgElevated = Color(0xFF150E24),
            surfaceGlass = Color(0xCC1E1533),
            surfaceGlassStrong = Color(0xEB281C44),
            borderSubtle = Color(0x33C8A8FF),
            accentPrimary = accent,
            accentSoft = soft,
            accentGlow = glow,
            coralHighlight = Color(0xFFFF7AA2),
            mintSuccess = Color(0xFF5EE8B7),
            amberWarn = Color(0xFFFFC266),
            textPrimary = Color(0xFFF6F2FF),
            textSecondary = Color(0xFFB9AECB),
            textMuted = Color(0xFF7D7294)
        )
        "ULTRA_VOID" -> CrabbyPalette(
            bgDeep = Color(0xFF050408),
            bgElevated = Color(0xFF0E0B16),
            surfaceGlass = Color(0xCC151120),
            surfaceGlassStrong = Color(0xEB1D182C),
            borderSubtle = Color(0x28BDA3FF),
            accentPrimary = accent,
            accentSoft = soft,
            accentGlow = glow,
            coralHighlight = Color(0xFFFF7AA2),
            mintSuccess = Color(0xFF5EE8B7),
            amberWarn = Color(0xFFFFC266),
            textPrimary = Color(0xFFF8F6FF),
            textSecondary = Color(0xFFAFA5C2),
            textMuted = Color(0xFF6F6682)
        )
        else -> CrabbyPalette(
            bgDeep = Color(0xFF090710),
            bgElevated = Color(0xFF120E1E),
            surfaceGlass = Color(0xCC1A142B),
            surfaceGlassStrong = Color(0xEB241C3B),
            borderSubtle = Color(0x2ECDB4FF),
            accentPrimary = accent,
            accentSoft = soft,
            accentGlow = glow,
            coralHighlight = Color(0xFFFF7AA2),
            mintSuccess = Color(0xFF5EE8B7),
            amberWarn = Color(0xFFFFC266),
            textPrimary = Color(0xFFF5F2FC),
            textSecondary = Color(0xFFB3A9C9),
            textMuted = Color(0xFF766B91)
        )
    }
}

val LocalCrabbyPalette = staticCompositionLocalOf {
    paletteFor("AMETHYST_OBSIDIAN", "LAVENDER")
}

private val CrabbyTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun CrabbyTheme(
    themePreset: String = "AMETHYST_OBSIDIAN",
    accentPreset: String = "LAVENDER",
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themePreset, accentPreset)
    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = Color(0xFF140B29),
        primaryContainer = palette.accentGlow.copy(alpha = 0.25f),
        onPrimaryContainer = palette.accentSoft,
        secondary = palette.accentSoft,
        onSecondary = Color(0xFF1A1033),
        background = palette.bgDeep,
        onBackground = palette.textPrimary,
        surface = palette.bgElevated,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceGlass,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.borderSubtle,
        error = palette.coralHighlight
    )

    CompositionLocalProvider(LocalCrabbyPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CrabbyTypography,
            content = content
        )
    }
}
