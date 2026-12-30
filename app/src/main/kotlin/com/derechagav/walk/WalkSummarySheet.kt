package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import kotlinx.coroutines.launch

/**
 * Sums up a walk as it ends, in a Material bottom sheet over the map: the time it took, the
 * streets walked and the faces of the new stories met, or that there were none. If the walk timed
 * out, it says why. My Tel Aviv [onMyTelAviv]s, and Done, or swiping the sheet away, slides it
 * down and then [onDone]s.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalkSummarySheet(summary: WalkSummary, onMyTelAviv: () -> Unit, onDone: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDone,
        sheetState = sheetState,
        containerColor = Color.White,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(if (summary.timedOut) R.string.walk_timed_out_title else R.string.walk_summary_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ink,
                )
                Text(
                    text = stringResource(if (summary.timedOut) R.string.walk_timed_out_body else R.string.walk_summary_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }
            WalkSummaryCounts(summary)
            if (summary.newStories.isNotEmpty()) {
                NewStories(summary.faces)
            } else {
                Text(stringResource(R.string.walk_summary_no_new_stories), style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                FilledTonalButton(onClick = onMyTelAviv, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.my_tel_aviv))
                }
                Button(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDone()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.walk_summary_done))
                }
            }
        }
    }
}
