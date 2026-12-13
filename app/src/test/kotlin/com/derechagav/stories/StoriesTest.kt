package com.derechagav.stories

import android.net.Uri
import com.derechagav.streets.Street
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // For org.json, which comes with Android.
@Config(sdk = [34])
class StoriesTest {

    private val guide = """
        {"model": "claude", "entries": [
          {"letter": "ד", "he_name": "דיזנגוף, מאיר", "input_hash": "a", "name": "Meir Dizengoff",
           "text": "The first mayor of Tel Aviv."},
          {"letter": "ל", "he_name": "לסל, פרדיננד", "input_hash": "b", "name": "Ferdinand Lassalle",
           "text": "A German socialist."}
        ]}
    """.trimIndent()

    private val recordings = """
        {"recordings": {"דיזנגוף, מאיר": {"url": "https://audio.example/app/audio/abc.mp3",
          "sha256": "abc", "seconds": 101.5, "recording_hash": "h"}}}
    """.trimIndent()

    @get:Rule
    val folder = TemporaryFolder()

    /** Where the recordings download to, with Dizengoff's downloaded. */
    private val recordingsDir: File by lazy { folder.newFolder("recordings").also { File(it, "abc.mp3").writeText("mp3") } }

    private val stories by lazy { Stories.fromJson(guide, recordings, recordingsDir) }

    private val dizengoffRecording by lazy { Recording(Uri.fromFile(File(recordingsDir, "abc.mp3")).toString(), 101.5f) }

    /** A street from the street shapes, told by the guide [entry] with this Hebrew name. */
    private fun street(name: String, entry: String?) = Street(name = name, nameEn = null, lines = emptyList(), story = entry)

    private val dizengoff = street("דיזנגוף", "דיזנגוף, מאיר")

    @Test
    fun `a street has the English story of its guide entry`() {
        val story = stories.forStreet(dizengoff)

        assertEquals(
            Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv.", recording = dizengoffRecording),
            story,
        )
    }

    @Test
    fun `a story starts with its opening, in place of the start of the text it replaces`() {
        val opened = Stories.fromJson(
            """
            {"entries": [
              {"he_name": "ביאליק, חיים נחמן", "name": "Hayim Nahman Bialik",
               "text": "Poet and translator. Born in Ukraine.",
               "opening": "Bialik Street is named for Hayim Nahman Bialik, poet and translator.",
               "replaces": "Poet and translator."}
            ]}
            """.trimIndent(),
            """{"recordings": {"ביאליק, חיים נחמן": {"sha256": "abc", "seconds": 5}}}""",
            recordingsDir,
        )

        val story = opened.forStreet(street("ביאליק", "ביאליק, חיים נחמן"))

        assertEquals(
            "Bialik Street is named for Hayim Nahman Bialik, poet and translator. Born in Ukraine.",
            story?.text,
        )
    }

    @Test
    fun `streets named after the same person share one story`() {
        assertSame(stories.forStreet(dizengoff), stories.forStreet(street("כיכר דיזנגוף", "דיזנגוף, מאיר")))
    }

    @Test
    fun `a street with no entry has no story`() {
        assertNull(stories.forStreet(street("1063", null)))
    }

    @Test
    fun `a street whose entry isn't in the guide has no story`() {
        assertNull(stories.forStreet(street("רחוב שאינו קיים", "ערך שאינו קיים")))
    }

    @Test
    fun `an entry with no translation has no story`() {
        val untranslated = Stories.fromJson("""{"entries": []}""", recordings, recordingsDir)

        assertNull(untranslated.forStreet(dizengoff))
    }

    @Test
    fun `a story has its recording, downloaded to the phone`() {
        assertEquals(dizengoffRecording, stories.forStreet(dizengoff)?.recording)
    }

    @Test
    fun `a story with no recording has no story`() {
        assertNull(stories.forStreet(street("לסל", "לסל, פרדיננד")))
    }

    @Test
    fun `a story whose recording hasn't downloaded yet has no story`() {
        File(recordingsDir, "abc.mp3").delete()

        val recorded = Stories.fromJson(guide, recordings, recordingsDir)

        assertNull(recorded.forStreet(dizengoff))
    }
}
