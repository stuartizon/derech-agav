package com.derechagav.mytelaviv

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandEdge

/** My Tel Aviv's tabs, with a pink line under the [selected] one. */
@Composable
fun MyTelAvivTabs(selected: MyTelAvivTab, onSelect: (MyTelAvivTab) -> Unit, modifier: Modifier = Modifier) {
    PrimaryTabRow(
        selectedTabIndex = selected.ordinal,
        containerColor = Color.Transparent,
        divider = { HorizontalDivider(color = SandEdge) },
        modifier = modifier,
    ) {
        MyTelAvivTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                selectedContentColor = Ink,
                unselectedContentColor = InkMuted,
                text = {
                    Text(
                        text = stringResource(tab.label),
                        fontFamily = BrandFontFamily,
                        fontWeight = if (tab == selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp,
                    )
                },
            )
        }
    }
}
