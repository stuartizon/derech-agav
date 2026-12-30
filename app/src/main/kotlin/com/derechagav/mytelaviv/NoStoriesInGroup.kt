package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.InkMuted

/** What a group shows when you haven't heard any of its stories. */
@Composable
fun NoStoriesInGroup(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.my_tel_aviv_no_stories_in_group),
        fontSize = 14.sp,
        color = InkMuted,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 32.dp),
    )
}
