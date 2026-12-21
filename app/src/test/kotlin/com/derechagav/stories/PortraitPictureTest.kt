package com.derechagav.stories

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PortraitPictureTest {

    @get:Rule
    val composeRule = createComposeRule()

    // The picture is a pipe with nothing in it, so reading it waits until something opens it to
    // write. That happens once the screen is up, or after ten seconds if the screen waits for it.
    @Test
    fun `a picture that's slow to read doesn't hold up the screen`() {
        val dir = Files.createTempDirectory("pictures").toFile().apply { deleteOnExit() }
        val pipe = File(dir, "slow.webp").apply { deleteOnExit() }
        check(ProcessBuilder("mkfifo", pipe.path).start().waitFor() == 0)
        val screenUp = CountDownLatch(1)
        var screenCameFirst = false
        val writer = thread(isDaemon = true) {
            screenCameFirst = screenUp.await(10, TimeUnit.SECONDS)
            pipe.outputStream().close()
        }

        show(pipe)
        composeRule.onNodeWithText("Under the picture").assertIsDisplayed()
        screenUp.countDown()
        writer.join(TimeUnit.SECONDS.toMillis(10))

        assertTrue("The screen waited for the picture", screenCameFirst)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `a picture that can't be read shows the initials`() {
        show(File("/pictures/missing.webp"))

        composeRule.waitUntilExactlyOneExists(hasText("MD"), timeoutMillis = 10_000)
    }

    /** Meir Dizengoff's portrait, with the picture in [file], over some text. */
    private fun show(file: File) {
        val picture = Picture(Uri.fromFile(file).toString(), Credit(author = null, licence = "Public domain"))
        val story = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor.").copy(picture = picture)
        composeRule.setContent {
            DerechAgavTheme {
                Column {
                    Portrait(story, CircleShape, fontSize = 24.sp, modifier = Modifier.size(88.dp))
                    Text("Under the picture")
                }
            }
        }
    }
}
