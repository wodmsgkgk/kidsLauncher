package com.example.kidslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KidsColorScheme = lightColorScheme(
    primary = Color(0xFF2B7CFF),
    onPrimary = Color.White,
    secondary = Color(0xFF1D9A6C),
    onSecondary = Color.White,
    tertiary = Color(0xFFFFC947),
    onTertiary = Color(0xFF1F2D3D),
    background = Color(0xFFF7FAFF),
    onBackground = Color(0xFF1F2D3D),
    surface = Color.White,
    onSurface = Color(0xFF1F2D3D),
    error = Color(0xFFD92D20)
)

@Composable
fun KidsLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KidsColorScheme,
        typography = Typography(),
        content = content
    )
}
