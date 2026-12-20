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

/** What the search shows when none of the stories you've heard match the [query]. */
@Composable
fun NoStoriesMatch(query: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.my_tel_aviv_no_match, query.trim()),
        fontSize = 14.sp,
        color = InkMuted,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 32.dp),
    )
}
