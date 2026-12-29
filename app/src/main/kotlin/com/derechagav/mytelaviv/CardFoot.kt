package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.GoldLine

/** What's under the picture on a story's card of this [size]: a thin gold line and the story's [name]. */
@Composable
fun CardFoot(name: String, size: CardSize, modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(GoldLine))
        CardName(name, size.nameSize, Modifier.fillMaxWidth())
    }
}
