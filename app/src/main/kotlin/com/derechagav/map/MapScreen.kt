package com.derechagav.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Sand

/** The home screen: the map of Tel Aviv, credited to OpenStreetMap. */
@Composable
fun MapScreen(map: @Composable (Modifier) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        map(Modifier.fillMaxSize())
        Text(
            text = stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(8.dp)
                .background(Sand.copy(alpha = 0.8f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}
