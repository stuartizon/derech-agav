package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.SeaLight

/**
 * Stands in for the [person]'s portrait until there are portraits: their initials on light sea,
 * filling the [shape].
 */
@Composable
fun PortraitPlaceholder(person: String, shape: Shape, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(SeaLight, shape),
    ) {
        Text(
            text = initials(person),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            color = Color.White,
        )
    }
}

/** Words that come before a name without being part of it. */
private val titles = setOf(
    "The", "Dr.", "Prof.", "Adv.", "Rabbi", "Rav", "Rabban", "Rebbe", "HaRabbi",
    "Lord", "Sir", "Baron", "King", "Queen", "Judge", "Justice", "Captain",
)

/**
 * The first letters of the first and last words of [person]'s name, so Dr. Theodor Herzl is TH, not
 * DH. It leaves out titles at the start, and abbreviated ones anywhere, like Adv. after a lawyer's
 * name, since they can't be a surname. It also leaves out words in brackets and small words like
 * "of" and "ben". A word's letter is its first capital, so al-Bitar is B.
 */
fun initials(person: String): String {
    val words = person.split(' ').filter { it.isNotEmpty() }
    val name = words
        .filter { word -> word.any { it.isUpperCase() } && !word.startsWith('(') }
        .filterNot { it.endsWith('.') && it in titles }
        .dropWhile { it in titles }
        .ifEmpty { words }
    return listOf(name.first(), name.last()).distinct()
        .joinToString("") { word -> (word.firstOrNull { it.isUpperCase() } ?: word.first().uppercaseChar()).toString() }
}
