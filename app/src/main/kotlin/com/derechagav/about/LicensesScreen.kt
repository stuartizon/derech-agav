package com.derechagav.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.theme.Sand

/**
 * The open-source libraries the app ships with, opened from About: each library's name, version
 * and licenses, in one white card like About's. Tapping a library opens its licenses in full. The
 * back arrow and Android's Back go to [onBack].
 */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val libraries = remember(context) { context.openSourceLibraries() }
    var open by remember { mutableStateOf<OpenSourceLibrary?>(null) }
    Box(modifier.fillMaxSize()) {
    // A Surface takes the touches, so About underneath can't be reached through it. Under a
    // license it's out of reach for TalkBack too.
    Surface(
        color = Sand,
        modifier = if (open != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize(),
    ) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(stringResource(R.string.about_licenses), Modifier.padding(start = 4.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                modifier = Modifier.navigationBarsPadding(),
            ) {
                itemsIndexed(libraries) { index, library ->
                    AboutRow(
                        title = library.name,
                        body = listOfNotNull(library.version, *library.licenses.map { it.name }.toTypedArray())
                            .joinToString(", "),
                        onClick = { open = library },
                        icon = null,
                        modifier = Modifier
                            .background(Color.White, cardShape(first = index == 0, last = index == libraries.lastIndex))
                            .insideCardEdges(),
                    )
                }
            }
        }
    }
    open?.let { LicenseScreen(it, onBack = { open = null }) }
    }
}

/** Rounds the top of the card at its first row and the bottom at its last, so the rows read as one card. */
private fun cardShape(first: Boolean, last: Boolean) = RoundedCornerShape(
    topStart = if (first) 16.dp else 0.dp,
    topEnd = if (first) 16.dp else 0.dp,
    bottomStart = if (last) 16.dp else 0.dp,
    bottomEnd = if (last) 16.dp else 0.dp,
)
