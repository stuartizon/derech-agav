package com.derechagav.walk

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * What the full player says while a walk is starting and has no story to play yet: a white
 * [icon] on a pink circle, a [title], and a line of [text] on what happens next.
 */
@Composable
fun StartingWalkMessage(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(140.dp)
                .background(Bougainvillea, CircleShape),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(76.dp),
            )
        }
        Text(
            text = stringResource(title),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 30.sp,
            color = Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(text),
            fontFamily = BrandFontFamily,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = InkMuted,
            textAlign = TextAlign.Center,
        )
    }
}
