package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.ui.theme.Walked

/**
 * The walk's two counts side by side: the time it took, in pale sea, and the streets walked, in the
 * pink of walked streets on the map.
 */
@Composable
fun WalkSummaryCounts(summary: WalkSummary, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        WalkSummaryCount(walkedTime(summary.minutes), stringResource(R.string.walk_summary_walking), SeaMist, Sea, Modifier.weight(1f))
        WalkSummaryCount("${summary.streets}", pluralStringResource(R.plurals.walk_summary_streets, summary.streets), Walked, BougainvilleaDark, Modifier.weight(1f))
    }
}

/** The time a walk took, short enough for one line: "25 min", or "2h 10m" from an hour. */
@Composable
private fun walkedTime(minutes: Int): String =
    if (minutes < 60) stringResource(R.string.walk_minutes, minutes)
    else stringResource(R.string.walk_summary_hours, minutes / 60, minutes % 60)
