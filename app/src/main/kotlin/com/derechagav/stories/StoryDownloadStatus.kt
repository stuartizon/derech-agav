package com.derechagav.stories

/** How the story download is getting on, as the map shows it. */
sealed interface StoryDownloadStatus {
    /** Every story has downloaded, so walks can start. */
    data object Done : StoryDownloadStatus

    /** Downloading, [percent] of the way through. */
    data class Downloading(val percent: Int) : StoryDownloadStatus

    /** On mobile data, waiting for Wi-Fi. */
    data object WaitingForWiFi : StoryDownloadStatus

    /** No connection, so it downloads later. */
    data object Offline : StoryDownloadStatus
}

/** The phone's connection, as far as the story download cares. */
enum class Connection { None, MobileData, WiFi }

/**
 * The story download's status: done once every story is [complete], else downloading while it's
 * [running] [percent] of the way, or on Wi-Fi, where it's about to, or on mobile data once it's
 * [mobileDataAllowed], else waiting for Wi-Fi on mobile data, or offline with no [connection].
 */
fun storyDownloadStatus(
    complete: Boolean,
    running: Boolean,
    percent: Int,
    connection: Connection,
    mobileDataAllowed: Boolean = false,
): StoryDownloadStatus = when {
    complete -> StoryDownloadStatus.Done
    running || connection == Connection.WiFi -> StoryDownloadStatus.Downloading(percent)
    connection == Connection.MobileData && mobileDataAllowed -> StoryDownloadStatus.Downloading(percent)
    connection == Connection.MobileData -> StoryDownloadStatus.WaitingForWiFi
    else -> StoryDownloadStatus.Offline
}
