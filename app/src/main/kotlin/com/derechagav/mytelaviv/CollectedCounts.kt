package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.ui.theme.Walked

/**
 * My Tel Aviv's two counts side by side: the stories heard, in blue on pale sea, and the streets
 * colored in, in the pink of walked streets on the map.
 */
@Composable
fun CollectedCounts(collected: Collected, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        CollectedCount(
            value = collected.stories.size,
            label = stringResource(R.string.my_tel_aviv_stories_heard),
            all = collected.allStories,
            fill = SeaMist,
            ink = Sea,
            modifier = Modifier.weight(1f),
        )
        CollectedCount(
            value = collected.streets,
            label = stringResource(R.string.my_tel_aviv_streets_colored_in),
            all = collected.allStreets,
            fill = Walked,
            ink = BougainvilleaDark,
            modifier = Modifier.weight(1f),
        )
    }
}
