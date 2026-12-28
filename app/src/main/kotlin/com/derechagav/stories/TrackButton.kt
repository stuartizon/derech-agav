package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Previous or Next: a large bare white icon, as in music apps. */
@Composable
fun TrackButton(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        modifier = Modifier.size(64.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(44.dp))
    }
}
