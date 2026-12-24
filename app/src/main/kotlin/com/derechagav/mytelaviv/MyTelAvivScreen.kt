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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.theme.Sand

/**
 * My Tel Aviv, opened from the map: what you've [collected], the stories heard and the streets
 * colored in, over two tabs. Stories has every story you've heard, in alphabetical order, with a
 * field to search them by name, and Neighborhoods all of them, with the most colored in first.
 * Before the first walk there are no tabs, only how the stories get here.
 * Until the stories have been read, [collected] is null and only the top bar shows, so it never
 * says you've heard nothing when you have. The back arrow and Android's Back go to [onBack],
 * and the cog opens [onAbout].
 */
@Composable
fun MyTelAvivScreen(collected: Collected?, onBack: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    // A Surface takes the touches, so the map underneath can't be moved through it.
    Surface(color = Sand, modifier = modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(stringResource(R.string.my_tel_aviv), Modifier.weight(1f).padding(start = 4.dp))
                SettingsButton(onClick = onAbout)
            }
            if (collected == null) return@Column
            var tab by rememberSaveable { mutableStateOf(MyTelAvivTab.Stories) }
            var query by rememberSaveable { mutableStateOf("") }
            // The stories scroll behind the phone's buttons, but the last ones stop clear of them.
            val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(if (tab == MyTelAvivTab.Neighborhoods) 8.dp else 16.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp + navigationBar),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (collected.stories.isEmpty()) {
                        CollectedCounts(collected, Modifier.padding(bottom = 8.dp))
                        return@item
                    }
                    // 16 dp from what's under it on either tab, though the neighborhoods are closer together.
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = if (tab == MyTelAvivTab.Neighborhoods) 8.dp else 0.dp),
                    ) {
                        CollectedCounts(collected)
                        MyTelAvivTabs(tab, onSelect = { tab = it })
                    }
                }
                if (collected.stories.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { NoStoriesYet() }
                    return@LazyVerticalGrid
                }
                if (tab == MyTelAvivTab.Neighborhoods) {
                    items(collected.neighborhoods, key = { it.name }, span = { GridItemSpan(maxLineSpan) }) { NeighborhoodCard(it) }
                    return@LazyVerticalGrid
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StorySearchField(query, onQueryChange = { query = it })
                }
                val found = storiesMatching(collected.stories, query)
                if (found.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { NoStoriesMatch(query) }
                } else {
                    items(found, key = { it.id }) { story -> StoryHeard(story) }
                }
            }
        }
    }
}
