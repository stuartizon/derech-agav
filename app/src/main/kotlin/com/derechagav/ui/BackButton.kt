package com.derechagav.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/** The back arrow at the top left of a screen: a flat circle, as Material draws icon buttons. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = Ink)
    }
}
