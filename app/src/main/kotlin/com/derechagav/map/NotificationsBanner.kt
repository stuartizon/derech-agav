package com.derechagav.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist

/**
 * Asks for notifications in context, explaining what they're for, before Android's question.
 * Looks like the location banner, but notifications are optional, so it has Not now too, and
 * its two buttons sit under the words.
 */
@Composable
fun NotificationsBanner(onAllow: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Sea,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.notifications_banner_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.notifications_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = SeaMist,
                modifier = Modifier.padding(end = 8.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                TextButton(onClick = onNotNow, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                    Text(stringResource(R.string.notifications_banner_not_now))
                }
                // Material's filled button, in white so it shows on the blue, as on the location banner.
                Button(
                    onClick = onAllow,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Sea),
                ) {
                    Text(stringResource(R.string.notifications_banner_allow))
                }
            }
        }
    }
}
