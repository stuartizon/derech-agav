package com.derechagav.walk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.derechagav.R

/**
 * The full player when a walk has found you away from any street: an arrow, and to walk onto one.
 */
@Composable
fun HeadForAStreet(modifier: Modifier = Modifier) {
    StartingWalkMessage(
        icon = R.drawable.ic_near_me,
        title = R.string.walk_off_street_title,
        text = R.string.walk_off_street_body,
        modifier = modifier,
    )
}
