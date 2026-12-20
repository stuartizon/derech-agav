package com.derechagav.walk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/** One of the walk's counts: its [value], large, in [ink], over its [label], on a [fill] card. */
@Composable
fun WalkSummaryCount(value: String, label: String, fill: Color, ink: Color, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.background(fill, RoundedCornerShape(14.dp)).padding(10.dp),
    ) {
        Text(value, fontFamily = BrandFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = ink, maxLines = 1, softWrap = false)
        Text(label, fontFamily = BrandFontFamily, fontSize = 13.sp, color = InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
