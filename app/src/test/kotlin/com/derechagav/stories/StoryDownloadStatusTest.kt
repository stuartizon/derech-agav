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
}
