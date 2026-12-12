package com.derechagav.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * Who made the app and why, then Support the app, the card's one pink button, Send feedback,
 * going to [onFeedback], and Rate the app. Support goes to [onSupport], which does nothing until
 * there's somewhere to send it. Rate the app stays disabled until the app is on Google Play.
 */
@Composable
fun MadeByCard(onSupport: () -> Unit, onFeedback: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_made_by), modifier = modifier) {
        Text(stringResource(R.string.about_made_by_body), style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.about_free), style = MaterialTheme.typography.bodyMedium, color = Ink)
        Spacer(Modifier.height(20.dp))
        // Material's filled button, pink from the theme.
        Button(onClick = onSupport, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(painterResource(R.drawable.ic_favorite), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.about_support), modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Material's tonal buttons, in the theme's deeper sand.
            FilledTonalButton(onClick = onFeedback, contentPadding = TwoButtonPadding, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.about_feedback))
            }
            FilledTonalButton(onClick = {}, enabled = false, contentPadding = TwoButtonPadding, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.about_rate))
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Less than Material's 24 dp at the sides, so each label fits on one line in half the card. */
private val TwoButtonPadding = PaddingValues(horizontal = 12.dp)
