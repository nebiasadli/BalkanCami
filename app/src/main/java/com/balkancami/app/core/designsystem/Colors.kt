package com.balkancami.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Balkan Cami corporate palette. */
object BalkanPalette {
    val EmeraldDeep = Color(0xFF031F19)
    val EmeraldPrimary = Color(0xFF052D25)
    val EmeraldSecondary = Color(0xFF103E34)
    val EmeraldCard = Color(0xFF153F35)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF5D98A)
    val GoldDark = Color(0xFFA68132)
    val TextPrimary = Color(0xFFF7F4E8)
    val TextSecondary = Color(0xFFB9CDBF)
    val TextMuted = Color(0xFF829D91)
    val Cream = Color(0xFFF7F1E1)

    // Light theme neutrals
    val LightBackground = Color(0xFFF7F4E8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightCard = Color(0xFFFDFBF3)
    val LightTextPrimary = Color(0xFF06302A)
    val LightTextSecondary = Color(0xFF3F5C53)
    val LightTextMuted = Color(0xFF6B8478)
}

/** Semantic colours resolved for the active theme. */
@Immutable
data class BalkanColors(
    val background: Color,
    val backgroundTop: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val card: Color,
    val cardTop: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDark: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val onGold: Color,
    val isDark: Boolean,
    val patternAlpha: Float,
)

val CorporateColors = BalkanColors(
    background = BalkanPalette.EmeraldPrimary,
    backgroundTop = BalkanPalette.EmeraldSecondary,
    surface = BalkanPalette.EmeraldSecondary,
    surfaceElevated = BalkanPalette.EmeraldCard,
    card = BalkanPalette.EmeraldCard,
    cardTop = Color(0xFF1A4A3E),
    gold = BalkanPalette.Gold,
    goldLight = BalkanPalette.GoldLight,
    goldDark = BalkanPalette.GoldDark,
    textPrimary = BalkanPalette.TextPrimary,
    textSecondary = BalkanPalette.TextSecondary,
    textMuted = BalkanPalette.TextMuted,
    border = Color(0x59D4AF37),
    onGold = BalkanPalette.EmeraldDeep,
    isDark = true,
    patternAlpha = 0.055f,
)

val DarkColors = CorporateColors.copy(
    background = BalkanPalette.EmeraldDeep,
    backgroundTop = Color(0xFF06251F),
    surface = Color(0xFF08251F),
    surfaceElevated = Color(0xFF0C2E27),
    card = Color(0xFF0C2E27),
    cardTop = Color(0xFF103A31),
    border = Color(0x4DD4AF37),
    patternAlpha = 0.04f,
)

val LightColors = BalkanColors(
    background = BalkanPalette.LightBackground,
    backgroundTop = Color(0xFFEDE7D3),
    surface = BalkanPalette.LightSurface,
    surfaceElevated = Color(0xFFF2EFE2),
    card = BalkanPalette.LightCard,
    cardTop = Color(0xFFFFFFFF),
    gold = Color(0xFFB8912A),
    goldLight = Color(0xFFD9B45A),
    goldDark = Color(0xFF8A6A1E),
    textPrimary = BalkanPalette.LightTextPrimary,
    textSecondary = BalkanPalette.LightTextSecondary,
    textMuted = BalkanPalette.LightTextMuted,
    border = Color(0x66B8912A),
    onGold = Color(0xFFFFFFFF),
    isDark = false,
    patternAlpha = 0.05f,
)
