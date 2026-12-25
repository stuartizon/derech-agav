package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/**
 * The small line under the portrait: the [picture]'s caption, if it has one, or else the credit its
 * licence asks for, who it's by and its licence. A picture free of copyright needs no credit.
 */
@Composable
fun PictureCredit(picture: Picture, modifier: Modifier = Modifier) {
    val text = picture.caption ?: picture.credit?.let(::creditText) ?: return
    Text(
        text = text,
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = InkMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Such as "Ephraim Moses Lilien, CC BY-SA 4.0", or only the licence when the author isn't known,
 * or null for a picture in the public domain or under CC0, which needs no credit.
 */
fun creditText(credit: Credit): String? {
    val licence = credit.licence.lowercase()
    if (FREE.any { licence.startsWith(it) }) return null
    // Commons says "Unknown author", or the pipeline "Unknown" when Commons says nothing.
    val author = credit.author?.takeUnless { it.startsWith("Unknown", ignoreCase = true) }
    return listOfNotNull(author, credit.licence).joinToString(", ")
}

/** How the licences of pictures free of copyright start, as Wikimedia Commons names them. */
private val FREE = listOf("public domain", "pd", "cc0", "no restrictions")
