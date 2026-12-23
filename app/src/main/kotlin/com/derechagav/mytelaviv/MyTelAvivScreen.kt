package com.derechagav.mytelaviv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
 * field to search them by name, and Places every neighborhood, with the most colored in first.
 * Before the first walk, each says how it fills up.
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(if (tab == MyTelAvivTab.Places) 8.dp else 16.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    // 16 dp from what's under it on either tab, though the neighborhoods are closer together.
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = if (tab == MyTelAvivTab.Places) 8.dp else 0.dp),
                    ) {
                        CollectedCounts(collected)
                        MyTelAvivTabs(tab, onSelect = { tab = it })
                    }
                }
                if (tab == MyTelAvivTab.Places) {
                    if (collected.streets == 0) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            NothingYet(stringResource(R.string.my_tel_aviv_no_places_title), stringResource(R.string.my_tel_aviv_no_places_body))
                        }
                    } else {
                        items(collected.neighborhoods, key = { it.name }, span = { GridItemSpan(maxLineSpan) }) { NeighborhoodCard(it) }
                    }
                    return@LazyVerticalGrid
                }
                if (collected.stories.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        NothingYet(stringResource(R.string.my_tel_aviv_no_stories_title), stringResource(R.string.my_tel_aviv_no_stories_body))
                    }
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
