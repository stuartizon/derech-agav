package com.derechagav.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist

/**
 * My Tel Aviv: a round avatar, as other apps show your account, which opens the My Tel Aviv
 * screen. There's no sign-in, so it's always Material's person icon on light sea, with a white
 * ring and a soft shadow to lift it off the map. It's drawn at 40 dp, and takes taps across
 * Material's 48 dp.
 */
@Composable
fun MyTelAvivButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = SeaMist,
        contentColor = Sea,
        border = BorderStroke(2.dp, Color.White),
        shadowElevation = 3.dp,
        modifier = modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_person), contentDescription = stringResource(R.string.my_tel_aviv))
        }
    }
}
