package com.derechagav.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryUpdate
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.Leaf
import com.derechagav.ui.theme.LeafMist
import com.derechagav.ui.theme.SandTonal
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.ui.theme.SunshineDark
import com.derechagav.ui.theme.SunshineMist
import java.text.NumberFormat
import java.util.Locale

/**
 * Where the stories are up to: how the first [download] is getting on, as the map's card says,
 * then how many stories ([count]) are on the phone, or the [update] downloading. It reads the
 * same whatever the Use mobile data switch says, which is in the settings below. Under it, Reset
 * progress goes to [onResetProgress], to clear the streets you've walked and start over.
 */
@Composable
fun StoriesCard(
    download: StoryDownloadStatus,
    update: StoryUpdate?,
    count: Int?,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AboutCard(title = stringResource(R.string.about_stories), modifier = modifier) {
        when {
            download is StoryDownloadStatus.Downloading -> StoriesStatus(
                icon = R.drawable.ic_download, tint = Sea, mist = SeaMist,
                title = stringResource(R.string.story_download_downloading, download.percent),
                body = stringResource(R.string.about_stories_downloading_body),
                progress = download.percent / 100f,
            )
            download == StoryDownloadStatus.WaitingForWiFi -> StoriesStatus(
                icon = R.drawable.ic_wifi, tint = SunshineDark, mist = SunshineMist,
                title = stringResource(R.string.story_download_waiting_for_wifi),
                body = stringResource(R.string.about_stories_waiting_body),
            )
            download == StoryDownloadStatus.Offline -> StoriesStatus(
                icon = R.drawable.ic_cloud_off, tint = InkMuted, mist = SandTonal,
                title = stringResource(R.string.story_download_offline),
                body = stringResource(R.string.about_stories_offline_body),
            )
            update != null && update.waitingForWiFi -> StoriesStatus(
                icon = R.drawable.ic_wifi, tint = SunshineDark, mist = SunshineMist,
                title = pluralStringResource(R.plurals.about_stories_update_waiting, update.total, update.total),
                body = stringResource(R.string.about_stories_update_waiting_body),
            )
            update != null -> StoriesStatus(
                icon = R.drawable.ic_download, tint = Sea, mist = SeaMist,
                title = stringResource(R.string.about_stories_updating, update.done, update.total),
                body = stringResource(R.string.about_stories_updating_body),
                progress = update.done.toFloat() / update.total,
            )
            else -> StoriesStatus(
                icon = R.drawable.ic_check, tint = Leaf, mist = LeafMist,
                title = if (count == null) {
                    stringResource(R.string.about_stories_on_phone_count_unknown)
                } else {
                    pluralStringResource(R.plurals.about_stories_on_phone, count, NumberFormat.getIntegerInstance(Locale.US).format(count))
                },
                body = stringResource(R.string.about_stories_on_phone_body),
            )
        }
        HorizontalDivider(color = SandTonal, modifier = Modifier.padding(top = 8.dp))
        AboutRow(
            title = stringResource(R.string.about_reset_progress),
            body = stringResource(R.string.about_reset_progress_body),
            onClick = onResetProgress,
            icon = null,
        )
    }
}

/** A status: its [icon] in a tile of [mist], with a [title] and [body] beside it, and any [progress] under. */
@Composable
private fun StoriesStatus(icon: Int, tint: Color, mist: Color, title: String, body: String, progress: Float? = null) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(mist),
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(text = title, fontFamily = BrandFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
                Text(text = body, fontSize = 13.sp, lineHeight = 18.sp, color = InkMuted)
            }
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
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
