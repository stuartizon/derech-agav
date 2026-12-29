package com.derechagav.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BougainvilleaDark

/**
 * Asks for notifications in context, explaining what they're for, before Android's question.
 * Laid out like the location banner, the same height, but notifications are optional, so it
 * has an × too, which answers Not now.
 */
@Composable
fun NotificationsBanner(onAllow: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Bougainvillea,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        // Less padding than the location banner on the right, since the × has room around it
        // in its 48 dp touch target.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notifications_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.notifications_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // Material's filled button, in white so it shows on the pink, as on the location banner.
            Button(
                onClick = onAllow,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = BougainvilleaDark),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Text(stringResource(R.string.notifications_banner_allow))
            }
            IconButton(onClick = onNotNow) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.notifications_banner_not_now),
                )
            }
        }
    }
}
