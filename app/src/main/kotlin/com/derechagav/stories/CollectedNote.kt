package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaSoft
import com.derechagav.ui.theme.BrandFontFamily

/**
 * The mini player's way of saying a street has just been added to your collection: a tick and
 * "Collected" in the soft pink of visited streets, as text, because a pill is too much on its
 * small blue bar.
 */
@Composable
fun CollectedNote(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = BougainvilleaSoft,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.collected),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = BougainvilleaSoft,
            maxLines = 1,
        )
    }
}
