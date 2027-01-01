package com.motioneditor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDeep = Color(0xFF0D0D12)
val BgSurface = Color(0xFF16161F)
val BgElevated = Color(0xFF1F1F2E)
val AccentPurple = Color(0xFF6C5CE7)
val AccentCyan = Color(0xFF00CEC9)
val AccentPink = Color(0xFFFD79A8)
val AccentGreen = Color(0xFF00B894)
val TextPrimary = Color(0xFFF5F6FA)
val TextSecondary = Color(0xFF9E9EB3)

private val MotionDarkColorScheme = darkColorScheme(
    primary = AccentPurple,
    secondary = AccentCyan,
    tertiary = AccentPink,
    background = BgDeep,
    surface = BgSurface,
    surfaceVariant = BgElevated,
    onPrimary = Color.White,
    onSecondary = BgDeep,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun MotionEditorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MotionDarkColorScheme,
        content = content
    )
}
