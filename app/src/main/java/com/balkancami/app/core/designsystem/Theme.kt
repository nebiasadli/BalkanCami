package com.balkancami.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.ThemeMode

val LocalBalkanColors = staticCompositionLocalOf { CorporateColors }
val LocalAnimationsEnabled = staticCompositionLocalOf { true }

/** Accessor used by every screen. */
val balkanColors: BalkanColors
    @Composable get() = LocalBalkanColors.current

@Composable
fun BalkanCamiTheme(
    themeMode: ThemeMode,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = when (themeMode) {
        ThemeMode.CORPORATE -> CorporateColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.LIGHT -> LightColors
        ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) DarkColors else LightColors
    }

    // Corporate dynamic colour is intentionally not used: the brand palette must stay intact.
    val materialScheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.gold,
            onPrimary = colors.onGold,
            primaryContainer = colors.surfaceElevated,
            onPrimaryContainer = colors.goldLight,
            secondary = colors.goldLight,
            onSecondary = colors.onGold,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.card,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.goldDark,
            error = Color(0xFFE57373),
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = colors.gold,
            onPrimary = colors.onGold,
            primaryContainer = colors.surfaceElevated,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.goldDark,
            onSecondary = Color.White,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.card,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.goldDark,
            error = Color(0xFFB3261E),
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalBalkanColors provides colors,
        LocalAnimationsEnabled provides animationsEnabled,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = BalkanTypography,
            content = content,
        )
    }
}

/** Convenience for screens that only receive [AppSettings]. */
@Composable
fun BalkanCamiTheme(settings: AppSettings, content: @Composable () -> Unit) {
    BalkanCamiTheme(
        themeMode = settings.themeMode,
        animationsEnabled = settings.animationsEnabled,
        content = content,
    )
}
