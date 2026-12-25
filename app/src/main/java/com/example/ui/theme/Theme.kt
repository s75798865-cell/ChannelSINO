package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = BeinPurplePrimary,
    onPrimary = TextPrimary,
    primaryContainer = BeinSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = BeinEmeraldLive,
    onSecondary = BeinBackground,
    secondaryContainer = BeinPurpleDark,
    onSecondaryContainer = BeinEmeraldLive,
    tertiary = BeinAmberVip,
    onTertiary = BeinBackground,
    background = BeinBackground,
    onBackground = TextPrimary,
    surface = BeinSurface,
    onSurface = TextPrimary,
    surfaceVariant = BeinSurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = BeinBorder,
    error = BeinCrimson
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We enforce our signature beIN sports dark theme for cinematic broadcast experience
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = BeinBackground.toArgb()
                window.navigationBarColor = BeinBackground.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
