package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF0B6EF6)
val BrandBlueDeep = Color(0xFF0759D6)
val BrandBlueBright = Color(0xFF1780FF)
val BrandBlueSky = Color(0xFF4DA3FF)
val BrandBlueSoft = Color(0xFFEAF3FF)
val BrandNavy = Color(0xFF0F2140)
val BrandMuted = Color(0xFF667892)
val BrandLine = Color(0xFFE4ECF8)
val BrandSurface = Color(0xFFFFFFFF)
val BrandSurfaceSoft = Color(0xFFF5F9FF)
val BrandSurfaceInput = Color(0xFFF5F8FD)
val BrandGreen = Color(0xFF1EBC6F)
val BrandRed = Color(0xFFD94555)
val BrandRedSoft = Color(0xFFFFF5F6)
val BrandOrange = Color(0xFFF49A31)

val DarkBg = Color(0xFF0E1929)
val DarkSurface = Color(0xFF142236)
val DarkSurfaceVariant = Color(0xFF1A2C44)
val DarkLine = Color(0xFF263850)
val DarkText = Color(0xFFEAF2FF)
val DarkMuted = Color(0xFF98ABC4)

val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlueDeep,
    secondary = BrandBlueBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3F8FF),
    onSecondaryContainer = BrandNavy,
    tertiary = BrandGreen,
    onTertiary = Color.White,
    background = BrandSurfaceSoft,
    onBackground = BrandNavy,
    surface = BrandSurface,
    onSurface = BrandNavy,
    surfaceVariant = BrandSurfaceInput,
    onSurfaceVariant = BrandMuted,
    outline = BrandLine,
    outlineVariant = Color(0xFFDCE6F5),
    error = BrandRed,
    onError = Color.White,
    errorContainer = BrandRedSoft,
    onErrorContainer = Color(0xFFA9323E)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3E8EFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF173052),
    onPrimaryContainer = Color(0xFFD3E5FF),
    secondary = BrandBlueSky,
    onSecondary = Color(0xFF0A1D3A),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkText,
    tertiary = BrandGreen,
    onTertiary = Color.White,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkLine,
    outlineVariant = Color(0xFF2E4360),
    error = Color(0xFFF06A78),
    onError = Color.White,
    errorContainer = Color(0xFF3A1C22),
    onErrorContainer = Color(0xFFFFD6DA)
)

@Immutable
data class HereIamExtendedColors(
    val liveGreen: Color,
    val liveGreenSoft: Color,
    val liveGreenText: Color,
    val sosRed: Color,
    val sosRedSoft: Color,
    val pingOrange: Color,
    val warningBg: Color,
    val warningText: Color,
    val warningBorder: Color,
    val headerGradientStart: Color,
    val headerGradientEnd: Color,
    val welcomeSkyTop: Color,
    val welcomeSkyMid: Color,
    val welcomeSkyLow: Color,
    val welcomeTagline: Color,
    val handlePill: Color,
    val isDark: Boolean
)

val LightExtendedColors = HereIamExtendedColors(
    liveGreen = BrandGreen,
    liveGreenSoft = Color(0xFFD5ECDC),
    liveGreenText = Color(0xFF20683E),
    sosRed = BrandRed,
    sosRedSoft = Color(0xFFFFEAEC),
    pingOrange = BrandOrange,
    warningBg = Color(0xFFFFF9EA),
    warningText = Color(0xFF775D24),
    warningBorder = Color(0xFFF1D9A2),
    headerGradientStart = Color(0xFF1780FF),
    headerGradientEnd = Color(0xFF075CD8),
    welcomeSkyTop = Color(0xFF4DA3FF),
    welcomeSkyMid = Color(0xFF86C4FF),
    welcomeSkyLow = Color(0xFFD9ECFF),
    welcomeTagline = Color(0xFF364D6E),
    handlePill = Color(0xFFD9E3F0),
    isDark = false
)

val DarkExtendedColors = HereIamExtendedColors(
    liveGreen = BrandGreen,
    liveGreenSoft = Color(0xFF1E3F33),
    liveGreenText = Color(0xFF7AE2A6),
    sosRed = Color(0xFFF06A78),
    sosRedSoft = Color(0xFF3E1F25),
    pingOrange = BrandOrange,
    warningBg = Color(0xFF322814),
    warningText = Color(0xFFF5D892),
    warningBorder = Color(0xFF5A4520),
    headerGradientStart = Color(0xFF0F63D8),
    headerGradientEnd = Color(0xFF0A439A),
    welcomeSkyTop = Color(0xFF0B56C6),
    welcomeSkyMid = Color(0xFF103978),
    welcomeSkyLow = Color(0xFF142236),
    welcomeTagline = Color(0xFFB9CDE8),
    handlePill = Color(0xFF324866),
    isDark = true
)

val LocalHereIamColors = staticCompositionLocalOf { LightExtendedColors }
