package com.derechagav.mytelaviv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.derechagav.R

/** Play story, in the [CardPlayer]'s white pill: an icon and the words, in the page's [color]. */
@Composable
fun PlayStoryButton(onClick: () -> Unit, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 20.dp, end = 28.dp),
    ) {
        Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
        Text(stringResource(R.string.story_page_play), style = MaterialTheme.typography.labelLarge, color = color)
    }
}
