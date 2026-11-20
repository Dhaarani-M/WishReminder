package com.wishreminder.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Champagne = Color(0xFFD9B77E)
val Rose = Color(0xFFE3B5AE)
val Ink = Color(0xFF2A1F0E)

val GoldBrush = Brush.linearGradient(listOf(Color(0xFFF1DDB0), Color(0xFFC9A46A), Color(0xFFE8CC95)))
val HeroBrush = Brush.linearGradient(listOf(Color(0xFFEBD3A0), Color(0xFFD9A99A), Color(0xFFC9A46A)))

private val DarkColors = darkColorScheme(
    primary = Champagne,
    onPrimary = Color(0xFF231A0B),
    primaryContainer = Color(0xFF3A2F1E),
    onPrimaryContainer = Color(0xFFF5E6C8),
    secondary = Rose,
    onSecondary = Color(0xFF2B1714),
    secondaryContainer = Color(0xFF3A2826),
    onSecondaryContainer = Color(0xFFF7DDD8),
    background = Color(0xFF0D0D11),
    onBackground = Color(0xFFF2ECE2),
    surface = Color(0xFF15151B),
    onSurface = Color(0xFFF2ECE2),
    surfaceVariant = Color(0xFF1E1E26),
    onSurfaceVariant = Color(0xFFA9A196),
    outline = Color(0xFF5A5244),
    outlineVariant = Color(0xFF2C2A26),
    surfaceContainerLowest = Color(0xFF0A0A0D),
    surfaceContainerLow = Color(0xFF131318),
    surfaceContainer = Color(0xFF18181F),
    surfaceContainerHigh = Color(0xFF1E1E26),
    surfaceContainerHighest = Color(0xFF25252E),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF8C6A2F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E7CF),
    onPrimaryContainer = Color(0xFF2C2006),
    secondary = Color(0xFFA2656B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E3E1),
    onSecondaryContainer = Color(0xFF3B1E21),
    background = Color(0xFFFAF6EF),
    onBackground = Color(0xFF221E19),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF221E19),
    surfaceVariant = Color(0xFFF1EBE1),
    onSurfaceVariant = Color(0xFF6E655A),
    outline = Color(0xFFCDBFA8),
    outlineVariant = Color(0xFFE7DED0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFBF5),
    surfaceContainer = Color(0xFFF7F1E7),
    surfaceContainerHigh = Color(0xFFF2EBDF),
    surfaceContainerHighest = Color(0xFFECE4D6),
)

private val base = Typography()
private val Serif = FontFamily.Serif

private val ElegantTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Serif),
    displayMedium = base.displayMedium.copy(fontFamily = Serif),
    displaySmall = base.displaySmall.copy(fontFamily = Serif),
    headlineLarge = base.headlineLarge.copy(fontFamily = Serif),
    headlineMedium = base.headlineMedium.copy(fontFamily = Serif),
    headlineSmall = base.headlineSmall.copy(fontFamily = Serif),
    titleLarge = base.titleLarge.copy(fontFamily = Serif),
    titleMedium = base.titleMedium.copy(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = base.titleSmall,
    bodyLarge = base.bodyLarge,
    bodyMedium = base.bodyMedium,
    bodySmall = base.bodySmall,
    labelLarge = base.labelLarge.copy(letterSpacing = 0.5.sp),
    labelMedium = base.labelMedium.copy(letterSpacing = 1.sp),
    labelSmall = base.labelSmall.copy(letterSpacing = 1.5.sp),
)

@Composable
fun WishTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = ElegantTypography,
        content = content,
    )
}
