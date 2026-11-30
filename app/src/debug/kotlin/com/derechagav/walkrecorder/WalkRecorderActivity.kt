package com.derechagav.walkrecorder

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.derechagav.R
import com.derechagav.location.hasLocationPermission
import com.derechagav.ui.theme.DerechAgavTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * A plain screen, in debug builds only, for recording real walks to use as test tracks. It has
 * its own launcher icon, "Walk recorder", because the app's own code can't refer to anything that
 * exists only in debug builds.
 */
class WalkRecorderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { DerechAgavTheme { WalkRecorder() } }
    }

    @Composable
    private fun WalkRecorder() {
        val recording by WalkRecorderService.recording.collectAsState()
        var walks by remember { mutableStateOf(Walks(this).summaries()) }
        var needsPreciseLocation by remember { mutableStateOf(false) }

        // Read the list again when the screen comes back, and when a recording starts or stops.
        LifecycleResumeEffect(recording) {
            walks = Walks(this@WalkRecorderActivity).summaries()
            onPauseOrDispose {}
        }

        // While recording, read it every couple of seconds, so you can see the points coming in.
        LaunchedEffect(recording) {
            while (recording) {
                delay(2_000)
                walks = withContext(Dispatchers.IO) { Walks(this@WalkRecorderActivity).summaries() }
            }
        }

        val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
            // Notifications are nice to have: without them Android still records, it just
            // doesn't show the notification in the shade.
            needsPreciseLocation = !hasLocationPermission()
            if (!needsPreciseLocation) WalkRecorderService.start(this)
        }

        WalkRecorderScreen(
            recording = recording,
            walks = walks,
            needsPreciseLocation = needsPreciseLocation,
            onStart = {
                if (hasLocationPermission() && hasNotificationPermission()) {
                    WalkRecorderService.start(this)
                } else {
                    permissions.launch(requestedPermissions())
                }
            },
            onStop = { WalkRecorderService.stop(this) },
            onShare = ::share,
        )
    }

    private fun requestedPermissions(): Array<String> = buildList {
        add(ACCESS_FINE_LOCATION)
        add(ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(POST_NOTIFICATIONS)
    }.toTypedArray()

    private fun hasNotificationPermission() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Hands the file to another app, such as Drive or Gmail, through a temporary content:// link. */
    private fun share(walk: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.walks", walk)
        val send = Intent(Intent.ACTION_SEND)
            // GPX is XML. Its own type, application/gpx+xml, hides the many apps that take only
            // general types, so share it as XML; the .gpx name still tells map apps what it is.
            .setType("text/xml")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, walk.name)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, walk.name))
    }
}

@Composable
fun WalkRecorderScreen(
    recording: Boolean,
    walks: List<WalkSummary>,
    needsPreciseLocation: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShare: (File) -> Unit,
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.walk_recorder_name), style = MaterialTheme.typography.headlineSmall)
            if (recording) {
                Text(stringResource(R.string.walk_recorder_recording))
                Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.walk_recorder_stop))
                }
            } else {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.walk_recorder_start))
                }
            }
            if (needsPreciseLocation) {
                Text(
                    stringResource(R.string.walk_recorder_needs_precise_location),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (walks.isEmpty()) {
                Text(stringResource(R.string.walk_recorder_no_walks))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(walks, key = { it.file.name }) { walk ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(walk.file.name)
                                Text(walk.description(), style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onShare(walk.file) }) {
                                Text(stringResource(R.string.walk_recorder_share))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Such as "754 points · 12 min 34 s · 118 KB". */
private fun WalkSummary.description(): String {
    val seconds = durationMillis / 1_000
    val pointsText = if (points == 1) "1 point" else "$points points"
    return "$pointsText · ${seconds / 60} min ${seconds % 60} s · ${(sizeBytes + 1023) / 1024} KB"
}
