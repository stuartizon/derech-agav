package com.derechagav.walk

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/**
 * Cancel, at the bottom of the full player while a walk is starting: Material's elevated button, a
 * white pill with ink words. Once the first story starts, the [EndWalkButton] takes its place.
 */
@Composable
fun CancelWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ElevatedButton(
        onClick = onClick,
        colors = ButtonDefaults.elevatedButtonColors(contentColor = Ink),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text = stringResource(R.string.walk_cancel), modifier = Modifier.padding(horizontal = 12.dp))
    }
}
