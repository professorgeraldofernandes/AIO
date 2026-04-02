package br.com.dmakerlabs.aio.analog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkIndustrialColors = darkColorScheme(
    primary = Color(0xFF1E3A5F),
    onPrimary = Color(0xFFF5F8FC),
    secondary = Color(0xFF2C527F),
    onSecondary = Color(0xFFF5F8FC),
    tertiary = Color(0xFF00C853),
    onTertiary = Color(0xFF06240F),
    background = Color(0xFF0D1724),
    onBackground = Color(0xFFE8EEF5),
    surface = Color(0xFF14263D),
    onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF1E3A5F),
    onSurfaceVariant = Color(0xFFCFDAE6),
    outline = Color(0xFF3A5C82),
)

private val LightIndustrialColors = lightColorScheme(
    primary = Color(0xFF1E3A5F),
    onPrimary = Color.White,
    secondary = Color(0xFF315D91),
    onSecondary = Color.White,
    tertiary = Color(0xFF00C853),
    onTertiary = Color(0xFF06240F),
    background = Color(0xFFEAF1F6),
    onBackground = Color(0xFF14263D),
    surface = Color(0xFFF7FAFD),
    onSurface = Color(0xFF14263D),
    surfaceVariant = Color(0xFFD9E3EE),
    onSurfaceVariant = Color(0xFF203246),
    outline = Color(0xFF7E95AF),
)

@Composable
fun AioAnalogTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkIndustrialColors else LightIndustrialColors,
        content = content,
    )
}
