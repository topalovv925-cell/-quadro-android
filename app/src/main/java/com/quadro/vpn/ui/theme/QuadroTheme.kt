package com.quadro.vpn.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.quadro.vpn.data.model.AppThemeMode

// Obsidian & Gold (основная тема Quadro)
val ObsidianBg = Color(0xFF07080A)
val ObsidianCard = Color(0xFF111318)
val ObsidianCardBorder = Color(0xFF232730)
val QuadroGold = Color(0xFFF5B82E)
val QuadroGoldLight = Color(0xFFFFD56B)
val QuadroGreen = Color(0xFF22C55E)
val QuadroDanger = Color(0xFFEF4444)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

// Зелёная тема (классическая)
val ForestBg = Color(0xFF0C170F)
val ForestCard = Color(0xFF142419)
val ForestLime = Color(0xFFB6F156)

// Тёмная тема
val DarkBlueBg = Color(0xFF0B1018)
val DarkBlueCard = Color(0xFF131B28)
val DarkBlueAccent = Color(0xFF60A5FA)

// Светлая тема
val LightBg = Color(0xFFF3F4F6)
val LightCard = Color(0xFFFFFFFF)
val LightText = Color(0xFF111827)

@Composable
fun QuadroTheme(
    mode: AppThemeMode = AppThemeMode.OBSIDIAN_GOLD,
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val bgOverride = if (amoled && mode != AppThemeMode.LIGHT) Color.Black else null

    val colorScheme = when (mode) {
        AppThemeMode.OBSIDIAN_GOLD -> darkColorScheme(
            primary = QuadroGold,
            secondary = QuadroGreen,
            background = bgOverride ?: ObsidianBg,
            surface = ObsidianCard,
            onPrimary = Color.Black,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            outline = ObsidianCardBorder,
            error = QuadroDanger
        )
        AppThemeMode.GREEN -> darkColorScheme(
            primary = ForestLime,
            secondary = QuadroGreen,
            background = bgOverride ?: ForestBg,
            surface = ForestCard,
            onPrimary = Color.Black,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            outline = Color(0xFF243B2B),
            error = QuadroDanger
        )
        AppThemeMode.DARK -> darkColorScheme(
            primary = DarkBlueAccent,
            secondary = QuadroGreen,
            background = bgOverride ?: DarkBlueBg,
            surface = DarkBlueCard,
            onPrimary = Color.Black,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            outline = Color(0xFF263349),
            error = QuadroDanger
        )
        AppThemeMode.LIGHT -> lightColorScheme(
            primary = Color(0xFFD99B16),
            secondary = QuadroGreen,
            background = LightBg,
            surface = LightCard,
            onPrimary = Color.White,
            onBackground = LightText,
            onSurface = LightText,
            outline = Color(0xFFE5E7EB),
            error = QuadroDanger
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
