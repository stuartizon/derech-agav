package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/**
 * The credit a picture's licence asks for, under the story: who it's by, its licence, linked to
 * its terms, and Wikimedia Commons, linked to the picture's page there.
 */
@Composable
fun PictureCredit(credit: Credit, modifier: Modifier = Modifier) {
    Text(
        text = creditText(credit),
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = InkMuted,
        modifier = modifier,
    )
}

/** Such as "Picture: Ephraim Moses Lilien, CC BY-SA 4.0, via Wikimedia Commons", with its links. */
fun creditText(credit: Credit): AnnotatedString = buildAnnotatedString {
    append("Picture: ")
    credit.author?.let { append("$it, ") }
    link(credit.licence, credit.licenceUrl)
    append(", via ")
    link("Wikimedia Commons", credit.source)
}

private val linkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))

/** Appends [text], linked to [url] if there is one. */
private fun AnnotatedString.Builder.link(text: String, url: String?) {
    if (url == null) append(text) else withLink(LinkAnnotation.Url(url, linkStyles)) { append(text) }
}
