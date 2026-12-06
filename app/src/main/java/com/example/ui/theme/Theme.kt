package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SaifulPalette(
    val obsidianBg: Color = ObsidianBg,
    val panelSurface: Color = PanelSurface,
    val terminalWell: Color = TerminalWell,
    val elevatedWell: Color = ElevatedWell,
    val headerGlass: Color = HeaderGlass,
    val neonCyan: Color = NeonCyan,
    val neonCyanSoft: Color = NeonCyanSoft,
    val neonPurple: Color = NeonPurple,
    val neonMagenta: Color = NeonMagenta,
    val neonGreen: Color = NeonGreen,
    val neonGreenDim: Color = NeonGreenDim,
    val neonAmber: Color = NeonAmber,
    val neonRose: Color = NeonRose,
    val neonBlue: Color = NeonBlue,
    val borderSubtle: Color = BorderSubtle,
    val runningPillBg: Color = RunningPillBg,
    val runningPillBorder: Color = RunningPillBorder,
    val stopButtonBg: Color = StopButtonBg,
    val stopButtonBorder: Color = StopButtonBorder,
    val startButtonBg: Color = StartButtonBg,
    val startButtonBorder: Color = StartButtonBorder,
    val restartButtonBg: Color = RestartButtonBg,
    val restartButtonBorder: Color = RestartButtonBorder,
    val demoPillBg: Color = DemoPillBg,
    val demoPillBorder: Color = DemoPillBorder,
    val serverOffPillBg: Color = ServerOffPillBg,
    val serverOffPillBorder: Color = ServerOffPillBorder,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
)

val LocalSaifulPalette = staticCompositionLocalOf { SaifulPalette() }

private val SaifulDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = RestartButtonBg,
    onPrimaryContainer = NeonCyan,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = ElevatedWell,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonGreen,
    onTertiary = ObsidianBg,
    tertiaryContainer = RunningPillBg,
    onTertiaryContainer = NeonGreen,
    error = NeonRose,
    onError = TextPrimary,
    errorContainer = StopButtonBg,
    onErrorContainer = NeonRose,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = PanelSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedWell,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = TextMuted
)

@Composable
fun SaifulGloryProTheme(
    content: @Composable () -> Unit
) {
    val palette = SaifulPalette()
    CompositionLocalProvider(LocalSaifulPalette provides palette) {
        MaterialTheme(
            colorScheme = SaifulDarkColorScheme,
            typography = SaifulTypography,
            content = content
        )
    }
}

object SaifulTheme {
    val palette: SaifulPalette
        @Composable get() = LocalSaifulPalette.current
}
