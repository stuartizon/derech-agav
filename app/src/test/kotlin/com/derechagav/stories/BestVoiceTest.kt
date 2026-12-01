package com.derechagav.stories

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BestVoiceTest {

    private fun voice(
        name: String,
        locale: Locale = Locale.US,
        quality: Int = Voice.QUALITY_NORMAL,
        network: Boolean = false,
        installed: Boolean = true,
    ) = Voice(
        name,
        locale,
        quality,
        Voice.LATENCY_NORMAL,
        network,
        if (installed) emptySet() else setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),
    )

    @Test
    fun `picks the highest quality American English voice`() {
        val best = voice("best", quality = Voice.QUALITY_VERY_HIGH)

        assertEquals(best, bestVoice(setOf(voice("normal"), best, voice("high", quality = Voice.QUALITY_HIGH))))
    }

    @Test
    fun `skips voices in other kinds of English`() {
        val british = voice("british", locale = Locale.UK, quality = Voice.QUALITY_VERY_HIGH)

        assertEquals("normal", bestVoice(setOf(british, voice("normal")))?.name)
    }

    @Test
    fun `skips voices that need the internet, so stories play offline`() {
        val online = voice("online", quality = Voice.QUALITY_VERY_HIGH, network = true)

        assertEquals("normal", bestVoice(setOf(online, voice("normal")))?.name)
    }

    @Test
    fun `skips voices that aren't installed`() {
        val missing = voice("missing", quality = Voice.QUALITY_VERY_HIGH, installed = false)

        assertEquals("normal", bestVoice(setOf(missing, voice("normal")))?.name)
    }

    @Test
    fun `no suitable voice leaves the engine's default`() {
        assertNull(bestVoice(setOf(voice("british", locale = Locale.UK))))
    }
}
