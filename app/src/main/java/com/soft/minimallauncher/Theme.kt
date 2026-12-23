package com.soft.minimallauncher

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    onSurfaceVariant = Color(0xFF9E9E9E),
)

private val Light = lightColorScheme(
    primary = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    onSurfaceVariant = Color(0xFF666666),
)

@Composable
fun MinimalTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
