package com.derechagav.mytelaviv

import androidx.compose.ui.graphics.Color

/** A story card's jewel colors: its satin's [bright] folds, and the [dark] of the shaded ones and the name. */
data class CardColors(val bright: Color, val dark: Color)

/**
 * The colors of the card of the story numbered [storyId]. A story always has the same ones, but
 * they don't say anything about it.
 */
fun cardColors(storyId: Int): CardColors = jewels[storyId.mod(jewels.size)]

private val jewels = listOf(
    CardColors(Color(0xFF1F7A45), Color(0xFF0A3319)),
    CardColors(Color(0xFF9C1F5A), Color(0xFF440A29)),
    CardColors(Color(0xFF6A3FA6), Color(0xFF29124A)),
    CardColors(Color(0xFF44687C), Color(0xFF162A36)),
    CardColors(Color(0xFFB5621B), Color(0xFF562706)),
    CardColors(Color(0xFF1F62B3), Color(0xFF0A2A54)),
    CardColors(Color(0xFFAD4A2B), Color(0xFF4D160B)),
    CardColors(Color(0xFF94700F), Color(0xFF3F2C04)),
    CardColors(Color(0xFF2C4791), Color(0xFF0E1B42)),
    CardColors(Color(0xFF0F766E), Color(0xFF05312D)),
    CardColors(Color(0xFFC43C62), Color(0xFF5C1028)),
    CardColors(Color(0xFF66791F), Color(0xFF2A330A)),
    CardColors(Color(0xFF6F4A35), Color(0xFF2C1810)),
    CardColors(Color(0xFF5A55A0), Color(0xFF211E48)),
    CardColors(Color(0xFF7F2C34), Color(0xFF350C12)),
    CardColors(Color(0xFFB0222C), Color(0xFF4C060C)),
    CardColors(Color(0xFF4C8A2A), Color(0xFF1B3A0B)),
)
