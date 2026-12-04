package com.derechagav.map

import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.Sea

/**
 * My location: a white Material floating action button with Android's usual crosshair, which
 * moves the map to where you are.
 */
@Composable
fun MyLocationButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = Color.White,
        contentColor = Sea,
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_my_location), contentDescription = stringResource(R.string.map_my_location))
    }
}
