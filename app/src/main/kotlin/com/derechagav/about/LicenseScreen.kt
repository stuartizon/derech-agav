package com.derechagav.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sand

/**
 * A [library]'s licenses in full, on a page of their own over the list, as license text needs the
 * whole width. The back arrow and Android's Back go to [onBack].
 */
@Composable
fun LicenseScreen(library: OpenSourceLibrary, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    // A Surface takes the touches, so the list underneath can't be reached through it.
    Surface(color = Sand, modifier = modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(library.name, Modifier.padding(start = 4.dp))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            ) {
                library.licenses.forEach {
                    Text(it.text.unwrapped(), fontFamily = BrandFontFamily, fontSize = 13.sp, lineHeight = 19.sp, color = Ink)
                }
            }
        }
    }
}

/**
 * The text with each paragraph's lines joined, since license files are wrapped to fit a terminal
 * and their lines would break again on a phone.
 */
internal fun String.unwrapped(): String =
    split(Regex("\n\\s*\n")).joinToString("\n\n") { paragraph ->
        paragraph.lines().joinToString(" ") { it.trim() }.trim()
    }.trim()
