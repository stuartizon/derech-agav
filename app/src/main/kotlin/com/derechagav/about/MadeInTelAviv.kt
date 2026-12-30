package com.derechagav.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.InkSubtle

/** The last line of About: where the app was made, with a little pink heart that TalkBack skips. */
@Composable
fun MadeInTelAviv(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.about_made_in), style = MaterialTheme.typography.bodySmall, color = InkSubtle)
        Icon(painterResource(R.drawable.ic_favorite), contentDescription = null, tint = Bougainvillea, modifier = Modifier.size(14.dp))
    }
}
