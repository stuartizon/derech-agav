package com.derechagav.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DerechAgavColors = lightColorScheme(
    primary = Bougainvillea,
    onPrimary = Color.White,
    secondary = Sea,
    onSecondary = Color.White,
    tertiary = Sunshine,
    onTertiary = Ink,
    background = Sand,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkMuted,
)

@Composable
fun DerechAgavTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DerechAgavColors,
        typography = DerechAgavTypography,
        content = content,
    )
}
