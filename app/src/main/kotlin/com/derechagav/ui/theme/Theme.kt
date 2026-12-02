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
    // Tonal buttons, for secondary actions, are sand.
    secondaryContainer = SandTonal,
    onSecondaryContainer = Ink,
    tertiary = Sunshine,
    onTertiary = Ink,
    background = Sand,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkMuted,
    // White stays white when raised: no pink tint from Material's tonal elevation.
    surfaceTint = Color.Transparent,
)

/**
 * Material 3 with our colors and Rubik. Buttons are Compose's own Material components: filled
 * pink for the main action, tonal sand for secondary ones, extended FABs for actions floating
 * over the map, text buttons in dialogs, and flat icon buttons.
 */
@Composable
fun DerechAgavTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DerechAgavColors,
        typography = DerechAgavTypography,
        content = content,
    )
}
