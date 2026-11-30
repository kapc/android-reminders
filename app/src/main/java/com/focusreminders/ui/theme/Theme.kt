package com.focusreminders.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6B54),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EAD8),
    onPrimaryContainer = Color(0xFF002116),
    secondary = Color(0xFF4D6359),
    background = Color(0xFFF7FAF8),
    surface = Color(0xFFFCFDFC),
    onBackground = Color(0xFF171D1A),
    onSurface = Color(0xFF171D1A),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CD6BC),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF00513C),
    onPrimaryContainer = Color(0xFFB8EAD8),
    background = Color(0xFF0F1512),
    surface = Color(0xFF0F1512),
    onBackground = Color(0xFFDEE4E0),
    onSurface = Color(0xFFDEE4E0),
)

@Composable
fun FocusRemindersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}