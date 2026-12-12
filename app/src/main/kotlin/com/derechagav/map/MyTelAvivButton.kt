package com.derechagav.map

import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark

/**
 * My Tel Aviv: a white Material floating action button, like My location beside it, which opens
 * the My Tel Aviv screen.
 */
@Composable
fun MyTelAvivButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = Color.White,
        contentColor = BougainvilleaDark,
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_my_tel_aviv), contentDescription = stringResource(R.string.my_tel_aviv))
    }
}
