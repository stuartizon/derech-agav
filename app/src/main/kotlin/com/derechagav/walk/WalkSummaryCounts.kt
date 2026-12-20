package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Leaf
import com.derechagav.ui.theme.LeafMist
import com.derechagav.ui.theme.SandTonal
import com.derechagav.ui.theme.Walked

/**
 * The walk's three counts side by side, each in a color of its own: the time it took, the streets
 * walked, and the new streets colored in, in the pink of walked streets on the map.
 */
@Composable
fun WalkSummaryCounts(summary: WalkSummary, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        WalkSummaryCount(walkedTime(summary.minutes), stringResource(R.string.walk_summary_walking), LeafMist, Leaf, Modifier.weight(1f))
        WalkSummaryCount("${summary.streets}", stringResource(R.string.walk_summary_streets), SandTonal, Ink, Modifier.weight(1f))
        WalkSummaryCount("${summary.newStreets}", stringResource(R.string.walk_summary_colored_in), Walked, BougainvilleaDark, Modifier.weight(1f))
    }
}

/** The time a walk took, short enough for one line: "25 min", or "2h 10m" from an hour. */
@Composable
private fun walkedTime(minutes: Int): String =
    if (minutes < 60) stringResource(R.string.walk_minutes, minutes)
    else stringResource(R.string.walk_summary_hours, minutes / 60, minutes % 60)
