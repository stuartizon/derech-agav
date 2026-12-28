package com.derechagav.mytelaviv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.SandEdge

/**
 * A [group] of stories, opened from My Tel Aviv: how many of them you've heard, and under that
 * each subgroup you've heard a story of. The back arrow and Android's Back go to [onBack].
 */
@Composable
fun GroupScreen(group: CollectedGroup, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    // A Surface takes the touches, so the page underneath can't be tapped through it.
    Surface(color = Sand, modifier = modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(group.name, Modifier.weight(1f).padding(start = 4.dp, end = 16.dp))
            }
            val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(28.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp + navigationBar),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = stringResource(R.string.my_tel_aviv_stories_of, group.heard, group.all),
                            fontFamily = BrandFontFamily,
                            fontSize = 15.sp,
                            color = InkMuted,
                        )
                        CollectedBar(group.share, color = group.color, track = SandEdge.copy(alpha = 0.6f), height = 8.dp)
                    }
                }
                if (group.subgroups.isEmpty()) item { NoStoriesYet(Modifier.padding(horizontal = 20.dp)) }
                items(group.subgroups, key = { it.name }) { SubgroupRow(it, group.color) }
            }
        }
    }
}
