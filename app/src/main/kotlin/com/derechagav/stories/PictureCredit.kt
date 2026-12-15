package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkFaint

/**
 * The credit a picture's licence asks for, as a small caption under the portrait: who it's by
 * and its licence, opening the picture's page on Wikimedia Commons when tapped. A picture free
 * of copyright has none.
 */
@Composable
fun PictureCredit(credit: Credit, modifier: Modifier = Modifier) {
    val text = creditText(credit) ?: return
    Text(
        text = buildAnnotatedString { withLink(LinkAnnotation.Url(credit.source, TextLinkStyles(SpanStyle(color = InkFaint)))) { append(text) } },
        fontFamily = BrandFontFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = InkFaint,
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
