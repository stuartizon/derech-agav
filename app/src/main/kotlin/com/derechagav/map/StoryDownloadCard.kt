package com.derechagav.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandTonal
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SunshineDark

/**
 * How the story download is getting on: a card where Start a walk will be, full width with a
 * card's light shadow, so it reads as news rather than a button. Only waiting for Wi-Fi has
 * something to tap: Use mobile data, beside the status, which asks first, then [onUseMobileData]s.
 */
@Composable
fun StoryDownloadCard(status: StoryDownloadStatus, modifier: Modifier = Modifier, onUseMobileData: () -> Unit = {}) {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        UseMobileDataDialog(
            onWait = { asking = false },
            onDownload = {
                asking = false
                onUseMobileData()
            },
        )
    }
    val (icon, tint, text) = when (status) {
        is StoryDownloadStatus.Downloading ->
            Triple(R.drawable.ic_download, Sea, stringResource(R.string.story_download_downloading, status.percent))
        StoryDownloadStatus.WaitingForWiFi ->
            Triple(R.drawable.ic_wifi, SunshineDark, stringResource(R.string.story_download_waiting_for_wifi))
        StoryDownloadStatus.Offline, StoryDownloadStatus.Done ->
            Triple(R.drawable.ic_cloud_off, InkMuted, stringResource(R.string.story_download_offline))
    }
    Surface(
        color = Color.White,
        contentColor = Ink,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            // Centered in whatever height the card is given.
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    // With very large text, the status gives way to the button, rather than be
                    // cut off mid-word.
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.dp).weight(1f),
                )
                if (status == StoryDownloadStatus.WaitingForWiFi) {
                    // Its text lines up with the card's edge, as the icon does on the other side.
                    TextButton(
                        onClick = { asking = true },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.offset(x = 12.dp).height(32.dp),
                    ) {
                        Text(stringResource(R.string.story_download_use_mobile_data))
                    }
                }
            }
            if (status is StoryDownloadStatus.Downloading) {
                LinearProgressIndicator(
                    progress = { status.percent / 100f },
                    color = Sea,
                    trackColor = SandTonal,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
