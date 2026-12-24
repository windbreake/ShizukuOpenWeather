package app.weather.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import app.weather.android.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF3DAEE9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EFFB),
    onPrimaryContainer = Color(0xFF143D52),
    secondary = Color(0xFF5B7385),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EAF0),
    tertiary = Color(0xFF6D5BA6),
    background = Color(0xFFEFF1F3),
    surface = Color(0xFFF7F8FA),
    surfaceVariant = Color(0xFFE4E7EA),
    onSurface = Color(0xFF202326),
    onSurfaceVariant = Color(0xFF596168),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF3DAEE9),
    onPrimary = Color(0xFF082B3E),
    primaryContainer = Color(0xFF164B69),
    secondary = Color(0xFFA9C3D5),
    tertiary = Color(0xFFC5B3FF),
    background = Color(0xFF1B1E20),
    surface = Color(0xFF232629),
    surfaceVariant = Color(0xFF34383B),
    onSurface = Color(0xFFEFF0F1),
    onSurfaceVariant = Color(0xFFB8BEC3),
)

@Composable
fun ShizukuWeatherTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ShizukuTypography,
        content = content,
    )
}
