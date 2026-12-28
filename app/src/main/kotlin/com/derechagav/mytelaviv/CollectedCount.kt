package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * One of My Tel Aviv's counts on a [fill] card: its [value], large, in [ink], over its [label],
 * and "of" how many there are, [all], under that. Until the stories have downloaded, [all] is 0,
 * and that line is empty, so the card is already the size it will be.
 */
@Composable
fun CollectedCount(value: Int, label: String, all: Int, fill: Color, ink: Color, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.background(fill, RoundedCornerShape(14.dp)).padding(12.dp),
    ) {
        Text("$value", fontFamily = BrandFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, color = ink, maxLines = 1, softWrap = false)
        Text(label, fontFamily = BrandFontFamily, fontSize = 14.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val ofAll = if (all == 0) "" else stringResource(R.string.my_tel_aviv_of_all, all)
        Text(ofAll, fontFamily = BrandFontFamily, fontSize = 12.sp, color = InkMuted, maxLines = 1)
    }
}
