package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import coil3.compose.AsyncImage
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.SeaLight

/**
 * The image of who or what the [story] is about, filling the [shape], or, if it has none or it
 * can't be read, its initials on light sea, [fontSize] high.
 *
 * Images are read in the background, at the size they're shown, so they don't hold up
 * scrolling. Until one is ready its shape is plain light sea. In a shape that isn't square, the
 * [alignment] says which part of the image shows.
 */
@Composable
fun Portrait(story: Story, shape: Shape, fontSize: TextUnit, modifier: Modifier = Modifier, alignment: Alignment = Alignment.Center) {
    val uri = story.image?.uri
    var unreadable by remember(uri) { mutableStateOf(false) }
    if (uri == null || unreadable) {
        PortraitPlaceholder(story.name, shape, fontSize, modifier)
    } else {
        AsyncImage(
            model = uri,
            contentDescription = null,
            placeholder = loading,
            onError = { unreadable = true },
            contentScale = ContentScale.Crop,
            alignment = alignment,
            modifier = modifier.clip(shape),
        )
    }
}

private val loading = ColorPainter(SeaLight)

/**
 * Stands in for the [person]'s portrait when there's no image: their initials on light sea,
 * filling the [shape].
 */
@Composable
private fun PortraitPlaceholder(person: String, shape: Shape, fontSize: TextUnit, modifier: Modifier = Modifier) {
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
 * name, since they can't be a surname. When that leaves one name, the title just before it stays,
 * since a single letter looks odd, so King David is KD. It also leaves out words in brackets and
 * small words like "of" and "ben". A word's letter is its first capital, so al-Bitar is B.
 */
fun initials(person: String): String {
    val words = person.split(' ').filter { it.isNotEmpty() }
        .filter { word -> word.any { it.isUpperCase() } && !word.startsWith('(') }
        .filterNot { it.endsWith('.') && it in titles }
    val leadingTitles = words.takeWhile { it in titles }
    val name = words.drop(leadingTitles.size).ifEmpty { return firstLetters(words) }
    val firstAndLast = listOf(name.first(), name.last()).distinct()
    return firstLetters(if (firstAndLast.size == 1) leadingTitles.takeLast(1) + firstAndLast else firstAndLast)
}

/** The first capital of each of [words], or its first letter if it has none. */
private fun firstLetters(words: List<String>): String =
    words.joinToString("") { word -> (word.firstOrNull { it.isUpperCase() } ?: word.first().uppercaseChar()).toString() }
