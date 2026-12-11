package com.focusreminders.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Crisp white + blue (light), navy + sky blue (dark)
private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E8FF),
    onPrimaryContainer = Color(0xFF0A3D7A),
    secondary = Color(0xFF0277BD),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBFE4FF),
    onSecondaryContainer = Color(0xFF014A73),
    tertiary = Color(0xFF5C6BC0),
    background = Color(0xFFF8FAFF),
    onBackground = Color(0xFF1A2332),
    surface = Color.White,
    onSurface = Color(0xFF1A2332),
    surfaceVariant = Color(0xFFE8F0FC),
    onSurfaceVariant = Color(0xFF425466),
    outline = Color(0xFFC5D4E8),
    outlineVariant = Color(0xFFDFE8F5),
    error = Color(0xFFC62828),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF0D2A45),
    primaryContainer = Color(0xFF1565C0),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = Color(0xFF4FC3F7),
    background = Color(0xFF0D1520),
    onBackground = Color(0xFFE8F0FA),
    surface = Color(0xFF141E2B),
    onSurface = Color(0xFFE8F0FA),
    surfaceVariant = Color(0xFF1E2D42),
    outline = Color(0xFF3D5168),
    outlineVariant = Color(0xFF2A3A50),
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
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}