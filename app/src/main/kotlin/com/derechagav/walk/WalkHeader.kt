package com.derechagav.walk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * The top of the full player during a walk: the arrow that [onMinimize]s it, and "WALK IN
 * PROGRESS" over the minutes walked and the streets heard. While the walk is [starting], before
 * its first story, there's nothing to minimize to, so it just says "STARTING YOUR WALK".
 */
@Composable
fun WalkHeader(progress: WalkProgress, starting: Boolean, onMinimize: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 12.dp, top = 4.dp, end = 12.dp),
    ) {
        if (starting) {
            Spacer(Modifier.size(48.dp))
        } else {
            IconButton(onClick = onMinimize, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_minimize),
                    contentDescription = stringResource(R.string.player_minimize),
                    tint = Ink,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(if (starting) R.string.walk_starting else R.string.walk_in_progress).uppercase(),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = InkMuted,
            )
            if (!starting) Text(
                text = stringResource(
                    R.string.walk_progress,
                    stringResource(R.string.walk_minutes, progress.minutes),
                    pluralStringResource(R.plurals.walk_streets, progress.storiesHeard, progress.storiesHeard),
                ),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Ink,
            )
        }
        Spacer(Modifier.width(48.dp))
    }
}
