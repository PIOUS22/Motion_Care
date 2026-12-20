package com.motioncare.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF0B1220)
val Slate = Color(0xFF141C2E)
val Electric = Color(0xFF3B82F6)
val Danger = Color(0xFFEF4444)
val Success = Color(0xFF22C55E)

private val Dark = darkColorScheme(
    primary = Electric,
    onPrimary = Color.White,
    background = Navy,
    onBackground = Color(0xFFE5E9F0),
    surface = Slate,
    onSurface = Color(0xFFE5E9F0),
    surfaceVariant = Color(0xFF1B2540),
    onSurfaceVariant = Color(0xFF9AA7BF),
    error = Danger,
    tertiary = Success,
)

@Composable
fun MotionCareTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Dark, content = content)
}
