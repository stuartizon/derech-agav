package com.derechagav.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.BackButton
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.derechagav.ui.theme.Ink

/**
 * The top of About: onboarding's beach picture across the whole width, from under the status bar,
 * with the back arrow going to [onBack] and, as the screen's title, the app's name in English and
 * Hebrew and its [version], on the sky. The picture's sand fades into the page below it.
 */
@Composable
fun AboutHeader(version: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        // Decorative: the name says what the screen is.
        Image(
            painter = painterResource(R.drawable.onboarding_hero),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().testTag("about picture"),
        )
        // The app's name stands in for an About title, beside the back arrow, with the Hebrew
        // name and version under it.
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.statusBarsPadding().padding(4.dp)) {
            BackButton(onClick = onBack)
            Column(Modifier.padding(start = 4.dp, top = 6.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.app_name_hebrew),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                )
                Text(
                    text = version,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
