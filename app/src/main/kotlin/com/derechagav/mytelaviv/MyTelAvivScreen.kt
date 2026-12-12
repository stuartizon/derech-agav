package com.derechagav.mytelaviv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.theme.Sand

/**
 * My Tel Aviv, opened from the map. For now it's only its top bar: the back arrow, the title and
 * the ⓘ that opens [onAbout]. What you've walked and who you've met will go below it once
 * they're designed. The back arrow and Android's Back go to [onBack].
 */
@Composable
fun MyTelAvivScreen(onBack: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    // A Surface takes the touches, so the map underneath can't be moved through it.
    Surface(color = Sand, modifier = modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(stringResource(R.string.my_tel_aviv), Modifier.weight(1f).padding(start = 4.dp))
                AboutButton(onClick = onAbout)
            }
        }
    }
}
