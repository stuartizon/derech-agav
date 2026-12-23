package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandDeep
import com.derechagav.ui.theme.WalkedBar

/** A [neighborhood] in My Tel Aviv: how many of its streets you've colored in, and a bar that fills up as you do. */
@Composable
fun NeighborhoodCard(neighborhood: Neighborhood, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = neighborhood.name,
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Ink,
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
            Text(
                text = pluralStringResource(R.plurals.my_tel_aviv_streets_of, neighborhood.all, neighborhood.walked, neighborhood.all),
                fontFamily = BrandFontFamily,
                fontSize = 13.sp,
                color = InkMuted,
                modifier = Modifier.alignByBaseline(),
            )
        }
        LinearProgressIndicator(
            progress = { neighborhood.share },
            color = WalkedBar,
            trackColor = SandDeep,
            gapSize = 0.dp,
            drawStopIndicator = {},
            // The count beside the name says the same.
            modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
        )
    }
}
