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
    // White stays white when raised. Material blends the tint into raised white surfaces, so it's
    // white too: no pink, and not Color.Transparent, which is black and turned them grey.
    surfaceTint = Color.White,
    // Material's containers for dialogs, menus and elevated buttons are white too, not its stock
    // lavender grey.
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
)

/**
 * Material 3 with our colors and Rubik. Buttons are Compose's own Material components: filled
 * pink for the main action, tonal sand for secondary ones, an extended FAB for the action floating
 * over the map, an elevated white button for End walk floating over the player, text buttons in
 * dialogs, and flat icon buttons.
 */
@Composable
fun DerechAgavTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DerechAgavColors,
        typography = DerechAgavTypography,
        content = content,
    )
}
