package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val Cream = Color(0xFFFFF9E8)
/** The largest size at which every story's name fits on two lines, on a phone 360 dp wide. */
private val NameSize = 12.5.sp
private const val NAME_LINE_HEIGHT = 1.27f

/**
 * Names are all [NameSize], unless the phone's text is set larger and one no longer fits. Then it's
 * the largest size that fits without splitting a word.
 */
private data object NameAutoSize : TextAutoSize {
    private val sizes = listOf(NameSize, 12.sp, 11.5.sp, 11.sp, 10.5.sp, 10.sp)

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit =
        sizes.firstOrNull { size ->
            val layout = performLayout(constraints, text, size)
            val splitsWord = (0 until layout.lineCount - 1).any { text[layout.getLineEnd(it) - 1] !in " -" }
            !layout.hasVisualOverflow && !splitsWord
        } ?: sizes.last()
}

/**
 * The [name] on a story's card, on a cream plate with a gold edge. The plate always has room for
 * two lines, so cards stay the same height.
 */
@Composable
fun CardName(name: String, color: Color, modifier: Modifier = Modifier) {
    val twoLines = with(LocalDensity.current) { (NameSize * NAME_LINE_HEIGHT * 2).toDp() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(CardGold)
            .padding(1.8.dp)
            .background(Cream)
            .padding(horizontal = 5.dp, vertical = 2.dp)
            .height(twoLines + 1.dp),
    ) {
        Text(
            text = name,
            autoSize = NameAutoSize,
            style = TextStyle(
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Medium,
                lineHeight = NAME_LINE_HEIGHT.em,
                lineBreak = LineBreak.Heading,
                textAlign = TextAlign.Center,
                color = color,
            ),
        )
    }
}
