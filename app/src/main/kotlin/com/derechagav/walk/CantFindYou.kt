package com.derechagav.walk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.derechagav.R

/**
 * The full player when a walk starts before the phone knows accurately enough where you are, as
 * indoors: a pin with a question mark, and to step outside.
 */
@Composable
fun CantFindYou(modifier: Modifier = Modifier) {
    StartingWalkMessage(
        icon = R.drawable.ic_location_unknown,
        title = R.string.walk_cant_find_title,
        text = R.string.walk_cant_find_body,
        modifier = modifier,
    )
}
