package com.derechagav.about

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.SandTonal

/**
 * Where the app's map, stories, voice, portraits and font come from. The map's credit links to
 * OpenStreetMap's copyright page through [onMapCopyright]: the credit on the map fades after a
 * few seconds, which OpenStreetMap allows only if the full credit and licence are here.
 */
@Composable
fun CreditsCard(onMapCopyright: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_credits), modifier = modifier) {
        Column {
            AboutRow(
                title = stringResource(R.string.about_credit_map),
                body = stringResource(R.string.about_credit_map_body),
                onClick = onMapCopyright,
            )
            HorizontalDivider(color = SandTonal)
            AboutRow(stringResource(R.string.about_credit_stories), body = stringResource(R.string.about_credit_stories_body))
            HorizontalDivider(color = SandTonal)
            AboutRow(stringResource(R.string.about_credit_narration), body = stringResource(R.string.about_credit_narration_body))
            HorizontalDivider(color = SandTonal)
            AboutRow(stringResource(R.string.about_credit_portraits), body = stringResource(R.string.about_credit_portraits_body))
            HorizontalDivider(color = SandTonal)
            AboutRow(stringResource(R.string.about_credit_font), body = stringResource(R.string.about_credit_font_body))
        }
    }
}
