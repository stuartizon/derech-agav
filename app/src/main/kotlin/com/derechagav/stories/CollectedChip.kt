package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.derechagav.ui.theme.Ink

/**
 * Says the street of the story that's started has just been added to your collection, in the soft
 * pink the street turns on the map.
 */
@Composable
fun CollectedChip(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .background(BougainvilleaSoft, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = Ink,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.collected),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Ink,
        )
    }
}
