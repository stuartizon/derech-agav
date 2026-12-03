package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun SkipButton(icon: Int, label: Int, onClick: () -> Unit) {
    // Material's tonal icon button, sand from the theme.
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(28.dp))
    }
}
