package com.derechagav.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryUpdate
import com.derechagav.ui.BackButton
import com.derechagav.ui.ScreenTitle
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
    Box(modifier.fillMaxSize()) {
    // A Surface takes the touches, so nothing underneath can be reached through it. Under the
    // licenses it's out of reach for TalkBack too.
    Surface(
        color = Sand,
        modifier = if (showLicenses) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize(),
    ) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            ) {
                BackButton(onClick = onBack)
                ScreenTitle(stringResource(R.string.about), Modifier.padding(start = 4.dp))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            ) {
                AboutHeader(version = version)
                MadeByCard(onSupport = {}, onFeedback = context::writeFeedback)
                StoriesCard(
                    download = download,
                    update = update,
                    count = storyCount,
                    onResetProgress = { askToReset = true },
                )
                SettingsCard(
                    useMobileData = useMobileData,
                    onUseMobileDataChange = onUseMobileDataChange,
                    onPermissions = context::openAppSettings,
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
