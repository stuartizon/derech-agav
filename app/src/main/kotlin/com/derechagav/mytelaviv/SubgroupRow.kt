package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandEdge

/**
 * A [subgroup] on its group's page: its name, how many of its stories you've heard, with a bar in
 * the group's [color], and their cards side by side, to swipe through, if you've heard any.
 * Tapping a card calls [onOpenCard].
 */
@Composable
fun SubgroupRow(subgroup: CollectedSubgroup, color: Color, modifier: Modifier = Modifier, onOpenCard: (OpenedCard) -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = subgroup.name,
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = Ink,
                    modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.my_tel_aviv_count_of, subgroup.heard.size, subgroup.all),
                    fontFamily = BrandFontFamily,
                    fontSize = 14.sp,
                    color = InkMuted,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            CollectedBar(subgroup.share, color = color, track = SandEdge.copy(alpha = 0.6f), height = 5.dp)
        }
        if (subgroup.heard.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                // On a phone two and a half cards show, so it's clear there are more.
                items(subgroup.heard, key = { it.id }) { StoryCard(it, Modifier.width(132.dp), CardSize.Small, onOpenCard) }
            }
        }
    }
}
