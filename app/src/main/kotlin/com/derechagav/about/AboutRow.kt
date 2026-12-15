package com.derechagav.about

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * A line in one of About's cards: a [title], and [body] under it if there is one. With [onClick]
 * the whole row is a link, with an arrow out of the app at its end by default, since most links
 * leave the app for a browser, email or Android's settings. A different [icon] suits a link that
 * stays in the app, and none one that opens a dialog.
 */
@Composable
fun AboutRow(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    onClick: (() -> Unit)? = null,
    @DrawableRes icon: Int? = R.drawable.ic_open_in_new,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .toCardEdges()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .insideCardEdges()
            .padding(vertical = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, fontFamily = BrandFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
            if (body != null) {
                Text(
                    text = body,
                    fontFamily = BrandFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = InkMuted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (onClick != null && icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = InkMuted, modifier = Modifier.size(20.dp))
        }
    }
}
