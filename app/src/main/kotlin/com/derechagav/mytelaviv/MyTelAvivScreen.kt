package com.derechagav.mytelaviv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.stories.Playback
import com.derechagav.stories.rememberPlayerSheet
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.WhiteStatusBarIcons
import com.derechagav.ui.theme.Sand

/**
 * My Tel Aviv, opened from the map: what you've [collected], the stories heard and the streets
 * colored in, over two tabs. Stories has all the groups the stories are in, with a field to search
 * the stories you've heard by name, and Neighborhoods all of them, with the most colored in first.
 * Tapping a group slides its own page in from the right, and going back slides it out again.
 * Tapping a story's card, there or in a search, opens its story, which grows out of the card to
 * fill the screen, and shrinks back into it as it closes. It plays there through [replays], which
 * is null during a walk, when it can only be read.
 * Before the first story there are no counts or tabs, only how the stories get here.
 * Until the stories have been read, [collected] is null and only the top bar shows, so it never
 * says you've heard nothing when you have. The back arrow and Android's Back go to [onBack],
 * and the cog opens [onAbout].
 */
@Composable
fun MyTelAvivScreen(collected: Collected?, onBack: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier, replays: Playback? = null) {
    BackHandler(onBack = onBack)
    // The name of the group opened last, which stays while its page slides out.
    var openedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var showGroup by rememberSaveable { mutableStateOf(false) }
    val group = collected?.groups?.find { it.name == openedGroup }
    var openedCard by remember { mutableStateOf<OpenedCard?>(null) }
    val storySheet = rememberPlayerSheet()
    // When the screen is made again, such as after the phone's text size changes, the card is
    // forgotten but the sheet isn't, so it closes, ready for the next card.
    LaunchedEffect(storySheet) { if (openedCard == null) storySheet.minimize() }
    val openCard = { card: OpenedCard ->
        openedCard = card
        storySheet.open()
    }
    val card = openedCard?.takeIf { storySheet.isOpen || storySheet.fraction > 0f }
    val story = card?.let { opened -> collected?.stories?.find { it.id == opened.storyId } }
    val covered = (showGroup && group != null) || story != null
    Box(modifier.onSizeChanged { storySheet.travel = it.height.toFloat().coerceAtLeast(1f) }) {
        MyTelAvivPage(
            collected,
            onBack = onBack,
            onAbout = onAbout,
            onGroup = {
                openedGroup = it.name
                showGroup = true
            },
            onOpenCard = openCard,
            modifier = if (covered) Modifier.clearAndSetSemantics {} else Modifier,
        )
        AnimatedVisibility(
            visible = showGroup && group != null,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
        ) {
            group?.let {
                GroupScreen(
                    it,
                    onBack = { showGroup = false },
                    modifier = if (story != null) Modifier.clearAndSetSemantics {} else Modifier,
                    onOpenCard = openCard,
                )
            }
        }
        if (card != null && story != null) {
            BackHandler(onBack = storySheet::minimize)
            if (storySheet.isOpen) WhiteStatusBarIcons()
            StoryPage(story, collected?.streetNames?.get(story.id).orEmpty(), card, storySheet, replays)
        }
    }
}

/** My Tel Aviv itself, without the page of a group or story over it. Tapping a group calls [onGroup], and a card [onOpenCard]. */
@Composable
private fun MyTelAvivPage(
    collected: Collected?,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onGroup: (CollectedGroup) -> Unit,
    onOpenCard: (OpenedCard) -> Unit,
    modifier: Modifier = Modifier,
) {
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
            if (collected.stories.isEmpty()) {
                // It scrolls if the phone's text is too large for it to fit.
                NoStoriesYet(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                )
                return@Column
            }
            var tab by rememberSaveable { mutableStateOf(MyTelAvivTab.Stories) }
            var query by rememberSaveable { mutableStateOf("") }
            // The stories scroll behind the phone's buttons, but the last ones stop clear of them.
            val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(if (tab == MyTelAvivTab.Neighborhoods) 8.dp else 10.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp + navigationBar),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = if (tab == MyTelAvivTab.Neighborhoods) 8.dp else 4.dp),
                    ) {
                        CollectedCounts(collected)
                        MyTelAvivTabs(tab, onSelect = { tab = it })
                    }
                }
                if (tab == MyTelAvivTab.Neighborhoods) {
                    items(collected.neighborhoods, key = { it.name }, span = { GridItemSpan(maxLineSpan) }) { NeighborhoodCard(it) }
                    return@LazyVerticalGrid
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StorySearchField(query, onQueryChange = { query = it }, modifier = Modifier.padding(bottom = 4.dp))
                }
                // A stories file from before there were groups has all its stories here instead.
                if (query.isBlank() && collected.groups.isNotEmpty()) {
                    items(collected.groups, key = { it.name }, span = { GridItemSpan(maxLineSpan) }) { group ->
                        GroupBand(group, onClick = { onGroup(group) })
                    }
                    return@LazyVerticalGrid
                }
                val found = storiesMatching(collected.stories, query)
                if (found.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { NoStoriesMatch(query) }
                } else {
                    items(found, key = { it.id }) { story -> StoryCard(story, Modifier.padding(top = 4.dp), onOpen = onOpenCard) }
                }
            }
        }
    }
}
