package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R

/**
 * The top of the full player while a story shows, and of a story opened from its card: the handle
 * it's pulled down by, and beside it the arrow that [onMinimize]s it, which TalkBack reads out as
 * its [label]. There's nothing else, to leave the room to the picture. The arrow's touch area is
 * taller than this, reaching over the phone's status bar and the gap below.
 */
@Composable
fun PlayerHeader(onMinimize: () -> Unit, label: String = stringResource(R.string.player_minimize)) {
    Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(21.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(width = 40.dp, height = 5.dp)
                .testTag("handle")
                .background(Color.White.copy(alpha = 0.4f), CircleShape),
        )
        IconButton(
            onClick = onMinimize,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).requiredSize(48.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_minimize),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
