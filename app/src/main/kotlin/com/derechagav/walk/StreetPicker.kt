package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * The full player when the walk can't tell which street you're on before its first story: the
 * streets you might be on, the likeliest first, to [onChoose] yours. Until there are any, the same
 * title stays and the text under it says why: the walk is still finding where you are, or it has
 * found you [offStreet], away from any street.
 */
@Composable
fun StreetPicker(
    choices: List<StreetChoice>,
    offStreet: Boolean,
    onChoose: (StreetChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.walk_pick_title),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 30.sp,
            color = Ink,
        )
        Text(
            text = stringResource(
                when {
                    choices.isNotEmpty() -> R.string.walk_pick_body
                    offStreet -> R.string.walk_off_street
                    else -> R.string.walk_finding_street
                },
            ),
            fontFamily = BrandFontFamily,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = InkMuted,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        choices.forEach { choice ->
            StreetChoiceButton(choice, onClick = { onChoose(choice) })
        }
    }
}
