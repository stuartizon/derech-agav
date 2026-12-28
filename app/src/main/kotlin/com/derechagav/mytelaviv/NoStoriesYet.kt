package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandEdge

/**
 * My Tel Aviv before you've heard any stories: an empty dashed circle, waiting for its first
 * face, and how stories get here, in the middle of the room there is. It scrolls if it doesn't fit.
 */
@Composable
fun NoStoriesYet(modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(88.dp).drawBehind {
                val width = 2.dp.toPx()
                drawCircle(
                    color = SandEdge,
                    radius = (size.minDimension - width) / 2,
                    style = Stroke(width = width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            },
        ) {
            Icon(painterResource(R.drawable.ic_walk), contentDescription = null, tint = BougainvilleaDark, modifier = Modifier.size(36.dp))
        }
        Text(
            text = stringResource(R.string.my_tel_aviv_no_stories_title),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Ink,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.my_tel_aviv_no_stories_body),
            fontFamily = BrandFontFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            color = InkMuted,
        )
    }
}
