package com.derechagav.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sand

/**
 * The home screen: the map of Tel Aviv. OpenStreetMap's credit sits behind a small info button
 * on the map, which OpenStreetMap's attribution guidelines allow on small screens.
 */
@Composable
fun MapScreen(map: @Composable (Modifier) -> Unit, modifier: Modifier = Modifier) {
    var showCredits by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        map(Modifier.fillMaxSize())
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(8.dp),
        ) {
            if (showCredits) {
                Text(
                    text = stringResource(R.string.map_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink,
                    modifier = Modifier
                        .background(Sand.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            IconButton(onClick = { showCredits = !showCredits }) {
                Icon(
                    painter = painterResource(R.drawable.ic_info),
                    contentDescription = stringResource(R.string.map_credits),
                    tint = Ink.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
