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
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Mint
import com.derechagav.ui.theme.MintDark

/** Says the street of the story that's started has just been added to your collection. */
@Composable
fun AddedToCollectionChip(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .background(Mint, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = MintDark,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.added_to_collection),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MintDark,
        )
    }
}
