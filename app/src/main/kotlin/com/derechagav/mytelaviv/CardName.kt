package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily

private const val NAME_LINE_HEIGHT = 1.27f

/**
 * Names are all [size], unless the phone's text is set larger and one no longer fits. Then it's
 * the largest size that fits without splitting a word.
 */
private data class NameAutoSize(private val size: TextUnit) : TextAutoSize {
    private val sizes = listOf(size) + listOf(13.sp, 12.sp, 11.sp, 10.sp, 9.sp).filter { it < size }

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit =
        sizes.firstOrNull { size ->
            val layout = performLayout(constraints, text, size)
            val splitsWord = (0 until layout.lineCount - 1).any { text[layout.getLineEnd(it) - 1] !in " -" }
            !layout.hasVisualOverflow && !splitsWord
        } ?: sizes.last()
}

/**
 * The [name] on a story's card, in white, its text of this [size]. There's always room for two
 * lines, so cards stay the same height.
 */
@Composable
fun CardName(name: String, size: TextUnit, modifier: Modifier = Modifier) {
    val twoLines = with(LocalDensity.current) { (size * NAME_LINE_HEIGHT * 2).toDp() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp).height(twoLines + 1.dp),
    ) {
        Text(
            text = name,
            autoSize = remember(size) { NameAutoSize(size) },
            style = TextStyle(
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Medium,
                lineHeight = NAME_LINE_HEIGHT.em,
                lineBreak = LineBreak.Heading,
                textAlign = TextAlign.Center,
                color = Color.White,
            ),
        )
    }
}
