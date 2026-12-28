package com.derechagav.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryUpdate
import com.derechagav.ui.BeachStatusBarCover
import com.derechagav.ui.theme.InkSubtle
import com.derechagav.ui.theme.Sand

/**
 * About, opened from My Tel Aviv: the app's name and version, who made it, where the stories are
 * up to (the first [download], an [update], or the [storyCount] on the phone), settings and privacy,
 * credits, the source code and the open-source licenses, in one scrolling screen. The licenses open
 * over it. The back arrow and Android's Back go to [onBack]. Reset progress asks first, saying
 * the walk will end if [walking], then goes to [onResetProgress].
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    useMobileData: Boolean,
    onUseMobileDataChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    download: StoryDownloadStatus = StoryDownloadStatus.Done,
    update: StoryUpdate? = null,
    storyCount: Int? = null,
    walking: Boolean = false,
    onResetProgress: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val version = remember(context) { context.versionText() }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var askToReset by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var imageHeight by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxSize()) {
    // A Surface takes the touches, so nothing underneath can be reached through it. Under the
    // licenses it's out of reach for TalkBack too.
    Surface(
        color = Sand,
        modifier = if (showLicenses) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize(),
    ) {
        // The image at the top scrolls away with the rest, back arrow and all.
        Column(Modifier.verticalScroll(scroll).navigationBarsPadding()) {
            AboutHeader(version = version, onBack = onBack, modifier = Modifier.onSizeChanged { imageHeight = it.height })
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            ) {
                MadeByCard(onSupport = {}, onFeedback = context::writeFeedback)
                StoriesCard(download = download, update = update, count = storyCount)
                SettingsCard(
                    useMobileData = useMobileData,
                    onUseMobileDataChange = onUseMobileDataChange,
                    onPermissions = context::openAppSettings,
                    onResetProgress = { askToReset = true },
                )
                CreditsCard(onMapCopyright = { context.openWebPage(AboutLinks.MAP_COPYRIGHT) })
                OpenSourceCard(
                    onSourceCode = { context.openWebPage(AboutLinks.SOURCE_CODE) },
                    onLicenses = { showLicenses = true },
                )
                Text(
                    text = stringResource(R.string.about_made_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    BeachStatusBarCover(scroll, imageHeight = { imageHeight })
    if (showLicenses) LicensesScreen(onBack = { showLicenses = false })
    if (askToReset) {
        ResetProgressDialog(
            walking = walking,
            onCancel = { askToReset = false },
            onReset = {
                askToReset = false
                onResetProgress()
            },
        )
    }
    }
}
