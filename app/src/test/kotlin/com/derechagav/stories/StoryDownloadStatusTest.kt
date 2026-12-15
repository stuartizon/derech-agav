package com.derechagav.stories

import com.derechagav.stories.Connection.MobileData
import com.derechagav.stories.Connection.None
import com.derechagav.stories.Connection.WiFi
import com.derechagav.stories.StoryDownloadStatus.Done
import com.derechagav.stories.StoryDownloadStatus.Downloading
import com.derechagav.stories.StoryDownloadStatus.Offline
import com.derechagav.stories.StoryDownloadStatus.WaitingForWiFi
import org.junit.Assert.assertEquals
import org.junit.Test

class StoryDownloadStatusTest {

    @Test
    fun `once the stories have downloaded, it's done, whatever the connection`() {
        for (connection in Connection.entries) {
            assertEquals(Done, storyDownloadStatus(complete = true, running = false, percent = 0, connection = connection))
        }
    }

    @Test
    fun `while it runs, it's downloading, with how far it has got`() {
        assertEquals(Downloading(40), storyDownloadStatus(complete = false, running = true, percent = 40, connection = WiFi))
    }

    @Test
    fun `on Wi-Fi it's downloading, even in the moment before it starts`() {
        assertEquals(Downloading(0), storyDownloadStatus(complete = false, running = false, percent = 0, connection = WiFi))
    }

    @Test
    fun `on mobile data it waits for Wi-Fi`() {
        assertEquals(WaitingForWiFi, storyDownloadStatus(complete = false, running = false, percent = 40, connection = MobileData))
    }

    @Test
    fun `on mobile data after Use mobile data it's downloading, even between tries`() {
        assertEquals(
            Downloading(40),
            storyDownloadStatus(complete = false, running = false, percent = 40, connection = MobileData, mobileDataAllowed = true),
        )
    }

    @Test
    fun `with no connection it's offline`() {
        assertEquals(Offline, storyDownloadStatus(complete = false, running = false, percent = 40, connection = None))
    }

    @Test
    fun `once the stories are on the phone, a download with new recordings is an update`() {
        assertEquals(StoryUpdate(done = 1, total = 4), storyUpdate(complete = true, running = true, done = 1, total = 4))
    }

    @Test
    fun `checking the manifest, with nothing new to download, isn't an update`() {
        assertEquals(null, storyUpdate(complete = true, running = true, done = 0, total = 0))
    }

    @Test
    fun `the first download isn't an update, nor is one that isn't running`() {
        assertEquals(null, storyUpdate(complete = false, running = true, done = 1, total = 4))
        assertEquals(null, storyUpdate(complete = true, running = false, done = 1, total = 4))
    }

    @Test
    fun `newer recordings found but not downloading are an update waiting for Wi-Fi`() {
        assertEquals(
            StoryUpdate(done = 0, total = 4, waitingForWiFi = true),
            storyUpdate(complete = true, running = false, done = 0, total = 0, waiting = 4),
        )
    }
}
