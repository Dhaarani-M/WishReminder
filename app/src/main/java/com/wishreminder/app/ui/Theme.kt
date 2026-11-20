package com.wishreminder.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFD81B60),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE4EC),
    onPrimaryContainer = Color(0xFF3E0019),
    secondary = Color(0xFF8E24AA),
    secondaryContainer = Color(0xFFF3E5F5),
    onSecondaryContainer = Color(0xFF2E0038),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF48FB1),
    onPrimary = Color(0xFF3E0019),
    primaryContainer = Color(0xFF880E4F),
    secondary = Color(0xFFCE93D8),
)

@Composable
fun WishTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
