package com.derechagav.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BougainvilleaDark

/**
 * A pink banner at the top of the map, for something that stops the app finding your street: a
 * [title], a line of small print under it, and, when there's something to do about it, a white
 * [button] that does it. There's no way to dismiss it, since the app can't do anything until it's
 * sorted.
 */
@Composable
fun MapBanner(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    button: String? = null,
    onClick: () -> Unit = {},
) {
    Surface(
        color = Bougainvillea,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // Material's filled button, in white so it shows on the pink.
            if (button != null) {
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = BougainvilleaDark),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(button)
                }
            }
        }
    }
}
