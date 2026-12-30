package com.derechagav.stories

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.derechagav.DerechAgavApplication
import com.derechagav.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.util.concurrent.TimeUnit

/** The story download: how it's getting on, and a way to start it. */
interface StoryDownloads {
    val status: StateFlow<StoryDownloadStatus>

    /** Whether the download has ever been started, as Get started does, or null until that's known. */
    val started: StateFlow<Boolean?>

    /** Starts downloading the recordings and images the phone doesn't have yet, unless it already is. */
    fun start()

    /** Downloads now on any connection, mobile data too, and later downloads too from now on. */
    fun useMobileData() = setUseMobileData(true)

    /** Whether the stories may download on mobile data, not only on Wi-Fi. */
    val usesMobileData: StateFlow<Boolean>

    /** Lets the stories download on mobile data from now on, or has them wait for Wi-Fi. */
    fun setUseMobileData(use: Boolean)

    /** The update downloading now, if there is one. */
    val update: StateFlow<StoryUpdate?>

    /** How many stories are on the phone. */
    suspend fun storyCount(): Int

    /** Whether newer stories have downloaded, and are waiting for the app to switch to them. */
    val newerReady: StateFlow<Boolean>
}

/** The app's story download, which lasts as long as the app does. */
@Composable
fun rememberStoryDownloads(): StoryDownloads =
    (LocalContext.current.applicationContext as DerechAgavApplication).storyDownloads

/**
 * Where the app's files are, on Cloudflare R2: the manifest that points to the current stories,
 * and every file it leads to, by its hash. It's our own domain, so the files can move without a
 * new app.
 */
const val FILES_URL = "https://files.derechagav.com"

/** Where the stories' recordings and images are downloaded to, in the app's own files. */
fun recordingsDir(context: Context) = File(context.filesDir, "recordings")

/** Where the stories file is, once every story's recording and image has downloaded. */
fun storiesFile(context: Context) = File(context.filesDir, "stories.json")

/** The download of the stories into the app's own files, from their addresses on the internet. */
fun storyDownload(context: Context) = StoryDownload(recordingsDir(context), storiesFile(context), ::open)

private fun open(url: String): InputStream = URL(url).openConnection().apply {
    connectTimeout = 30_000
    readTimeout = 30_000
}.getInputStream()

/**
 * Downloads the stories' recordings and images in the background with Android's WorkManager, so it carries
 * on when the app closes and picks up after an interruption. Unless the [settings] say to use
 * mobile data, it downloads recordings only on Wi-Fi (or any connection that isn't metered) and
 * waits for one otherwise. Once the stories are on the phone, it looks for newer ones on any
 * connection, so it knows when their recordings are waiting. Once started, it also checks for
 * newer stories once a day, so they arrive even if the app isn't opened.
 */
class WorkStoryDownloads(
    private val context: Context,
    private val settings: Settings,
    private val scope: CoroutineScope,
) : StoryDownloads {

    private val work = WorkManager.getInstance(context)
    private val download = storyDownload(context)

    override fun start() {
        val daily = PeriodicWorkRequestBuilder<StoryCheckWorker>(1, TimeUnit.DAYS).build()
        work.enqueueUniquePeriodicWork(CHECK_NAME, ExistingPeriodicWorkPolicy.KEEP, daily)
        scope.launch {
            settings.setDownloadStarted()
            // Once the stories are on the phone, it looks for newer ones on any connection, since
            // the manifest is tiny, and only their recordings wait for Wi-Fi.
            val anyConnection = settings.useMobileData() || download.isComplete
            enqueue(if (anyConnection) NetworkType.CONNECTED else NetworkType.UNMETERED, ExistingWorkPolicy.KEEP)
        }
    }

    override val started: StateFlow<Boolean?> = settings.downloadStarted.stateIn(scope, SharingStarted.Eagerly, null)

    override val usesMobileData: StateFlow<Boolean> = settings.mobileData.stateIn(scope, SharingStarted.Eagerly, false)

    // Takes the place of any download already waiting or running, under the new rule.
    override fun setUseMobileData(use: Boolean) {
        scope.launch {
            // Saved first, since the new download reads it when it starts.
            settings.setUseMobileData(use)
            enqueue(if (use) NetworkType.CONNECTED else NetworkType.UNMETERED, ExistingWorkPolicy.REPLACE)
        }
    }

    private fun enqueue(network: NetworkType, policy: ExistingWorkPolicy) = enqueueStoryDownload(context, network, policy)

    override val status: StateFlow<StoryDownloadStatus> =
        combine(work.getWorkInfosForUniqueWorkFlow(WORK_NAME), connection(context)) { infos, connection ->
            val info = infos.current()
            val running = info?.state == WorkInfo.State.RUNNING
            // Between tries, and before a try says, how far it got is worked out from the files.
            val percent = info?.progress?.getInt(PERCENT, -1)?.takeIf { running && it >= 0 } ?: download.percentDone()
            // Between tries, a download allowed on mobile data isn't waiting for Wi-Fi.
            val mobileDataAllowed = info?.constraints?.requiredNetworkType == NetworkType.CONNECTED
            storyDownloadStatus(download.isComplete, running, percent, connection, mobileDataAllowed)
        }.stateIn(
            scope,
            SharingStarted.Eagerly,
            storyDownloadStatus(download.isComplete, running = false, percent = 0, connection = currentConnection(context)),
        )

    override val update: StateFlow<StoryUpdate?> =
        combine(
            work.getWorkInfosForUniqueWorkFlow(WORK_NAME),
            connection(context),
            settings.mobileData,
        ) { infos, connection, usesMobileData ->
            // Between tries, and before a try says, how far it got is worked out from the files.
            val reported = infos.current()?.takeIf { it.state == WorkInfo.State.RUNNING }?.progress
                ?.let { it.getInt(DONE, 0) to it.getInt(TOTAL, 0) }
                ?.takeIf { (_, total) -> total > 0 }
            val (done, total) = reported ?: download.updateProgress()
            storyUpdate(download.isComplete, done, total, connection, usesMobileData)
        }.stateIn(scope, SharingStarted.Eagerly, null)

    override val newerReady: StateFlow<Boolean> =
        work.getWorkInfosForUniqueWorkFlow(WORK_NAME).map { download.newerReady }
            .stateIn(scope, SharingStarted.Eagerly, false)

    override suspend fun storyCount(): Int = withContext(Dispatchers.IO) { download.storyCount() }

    companion object {
        const val WORK_NAME = "story-download"
        const val CHECK_NAME = "story-check"
        const val PERCENT = "percent"

        /** How many files it has, of how many, counting only the new ones in an update. */
        const val DONE = "done"
        const val TOTAL = "total"
    }
}

/**
 * Enqueues the stories' download as unique work, to run on the [network] it needs, with
 * [policy] saying what happens to one already waiting or running.
 */
private fun enqueueStoryDownload(context: Context, network: NetworkType, policy: ExistingWorkPolicy) {
    val request = OneTimeWorkRequestBuilder<StoryDownloadWorker>()
        .setConstraints(Constraints(requiredNetworkType = network))
        // A try fails whenever the connection changes, so don't let the waits between tries
        // double into hours.
        .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(WorkStoryDownloads.WORK_NAME, policy, request)
}

/** The download that's waiting or running, if any, else the last one, since one can follow another. */
private fun List<WorkInfo>.current(): WorkInfo? = firstOrNull { !it.state.isFinished } ?: firstOrNull()

/**
 * Once a day, starts a download of the stories, as opening the app does, which fetches only the
 * small manifest unless there are newer stories. The download waits for Wi-Fi, unless the
 * settings say to use mobile data.
 */
class StoryCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        (applicationContext as DerechAgavApplication).storyDownloads.start()
        return Result.success()
    }
}

/**
 * Downloads the stories the manifest points to, saying how far it has got. The first download
 * runs in the foreground with a notification of its progress, so Android lets it run to the end
 * rather than stopping it every few minutes. Updates download quietly, with an ordinary
 * notification.
 */
class StoryDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val download = storyDownload(applicationContext)
        val first = !download.isComplete
        val progress = DownloadProgress(applicationContext, first, inForeground = ::showProgress, updateInForeground = foregroundTestFile(applicationContext).exists())
        val settings = (applicationContext as DerechAgavApplication).settings
        // An update looks for newer stories on any connection, but downloads their recordings
        // only where the first download would.
        val mayDownloadRecordings = first || settings.useMobileData() || currentConnection(applicationContext) == Connection.WiFi
        var doneAtStart: Int? = null
        var downloaded = 0
        try {
            retryingWhileItGetsFurther(filesSoFar = { downloaded }) {
                download.download(FILES_URL, isStopped = { isStopped }, mayDownloadRecordings = { mayDownloadRecordings }) { done, total ->
                    downloaded = done - (doneAtStart ?: done.also { doneAtStart = it })
                    setProgressAsync(
                        workDataOf(
                            WorkStoryDownloads.PERCENT to percentOf(done, total),
                            WorkStoryDownloads.DONE to done,
                            WorkStoryDownloads.TOTAL to total,
                        ),
                    )
                    progress.onProgress(done, total)
                }
            }
            // Newer recordings it may not download here wait for Wi-Fi, after this.
            if (download.waitingRecordings() > 0 && !mayDownloadRecordings) {
                enqueueStoryDownload(applicationContext, NetworkType.UNMETERED, ExistingWorkPolicy.APPEND_OR_REPLACE)
            }
            Result.success()
        } catch (e: IOException) {
            logStop(applicationContext, "a file failed: $e")
            Result.retry()
        } finally {
            if (isStopped) logStop(applicationContext, "Android stopped it: ${stopName()}")
            progress.ended()
        }
    }
}

/**
 * Shows the download's progress, running it in the foreground. If Android won't allow that, such
 * as when the download starts with the app in the background, it carries on without.
 */
private fun CoroutineWorker.showProgress(notification: Notification) {
    try {
        setForegroundAsync(ForegroundInfo(STORY_DOWNLOAD_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC))
    } catch (e: IllegalStateException) {
        // The download doesn't need the notification to work.
    }
}

private fun connectionOf(capabilities: NetworkCapabilities?): Connection = when {
    capabilities == null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> Connection.None
    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) -> Connection.WiFi
    else -> Connection.MobileData
}

private fun currentConnection(context: Context): Connection {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    return connectionOf(manager.getNetworkCapabilities(manager.activeNetwork))
}

/** The phone's connection, as it changes. */
private fun connection(context: Context): Flow<Connection> = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(connectionOf(capabilities))
        }

        override fun onLost(network: Network) {
            trySend(Connection.None)
        }
    }
    trySend(currentConnection(context))
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()

/** For the test build: why each download stopped. */
fun stopLogFile(context: Context) = File(context.filesDir, "download-stops.txt")

private fun logStop(context: Context, why: String) =
    stopLogFile(context).appendText("${java.time.LocalTime.now().withNano(0)} $why (${limits(context)})\n")

/** For the test build: there when updates should run in the foreground. */
fun foregroundTestFile(context: Context) = File(context.filesDir, "update-in-foreground")

/** For the test build: what Android says it limits the app to. */
fun limits(context: Context): String {
    val activity = context.getSystemService(android.app.ActivityManager::class.java)
    val power = context.getSystemService(android.os.PowerManager::class.java)
    val usage = context.getSystemService(android.app.usage.UsageStatsManager::class.java)
    val state = android.app.ActivityManager.RunningAppProcessInfo().also { android.app.ActivityManager.getMyMemoryState(it) }
    return "restricted ${activity.isBackgroundRestricted}, bucket ${usage.appStandbyBucket}, importance ${state.importance}, " +
        "power saving ${power.isPowerSaveMode}, unrestricted ${power.isIgnoringBatteryOptimizations(context.packageName)}"
}

private fun CoroutineWorker.stopName(): String {
    if (android.os.Build.VERSION.SDK_INT < 31) return "unknown"
    val names = mapOf(
        WorkInfo.STOP_REASON_CANCELLED_BY_APP to "replaced by the app, as when Use mobile data is switched",
        WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY to "the connection was lost or changed",
        WorkInfo.STOP_REASON_QUOTA to "background limit (quota)",
        WorkInfo.STOP_REASON_TIMEOUT to "ran too long (timeout)",
        WorkInfo.STOP_REASON_APP_STANDBY to "app standby",
        WorkInfo.STOP_REASON_BACKGROUND_RESTRICTION to "background restriction",
        WorkInfo.STOP_REASON_DEVICE_STATE to "device state, such as battery saver or heat",
        WorkInfo.STOP_REASON_PREEMPT to "made way for something else (preempt)",
        WorkInfo.STOP_REASON_SYSTEM_PROCESSING to "system processing",
        WorkInfo.STOP_REASON_USER to "stopped by the user",
    )
    return "${names[stopReason] ?: "other"} [$stopReason]"
}
