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

/** The first letters of the first and last words of [person]. */
private fun initials(person: String): String =
    person.split(' ').filter { it.isNotEmpty() }.let { listOf(it.first(), it.last()).distinct() }
        .joinToString("") { it.take(1).uppercase() }
