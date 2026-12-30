package com.derechagav.mytelaviv

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.Ink

/** Mostly below the card, so the gaps between cards side by side stay clean. */
private val Below = Shadow(radius = 7.dp, spread = (-2.7).dp, color = Ink.copy(alpha = 0.42f), offset = DpOffset(0.dp, 5.4.dp))

/** A thin one all round, so a pale image doesn't fade into the sand. */
private val Around = Shadow(radius = 1.7.dp, color = Ink.copy(alpha = 0.26f), offset = DpOffset(0.dp, 1.dp))

/** The shadow of a card in My Tel Aviv, as if it lies just above the page. */
fun Modifier.cardShadow(shape: Shape): Modifier = dropShadow(shape, Below).dropShadow(shape, Around)
