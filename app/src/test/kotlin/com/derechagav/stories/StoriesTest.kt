package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // For org.json, which comes with Android.
@Config(sdk = [34])
class StoriesTest {

    private val matches = """
        {"streets": [
          {"street": "דיזנגוף", "entry": "דיזנגוף, מאיר", "match": "checked"},
          {"street": "כיכר דיזנגוף", "entry": "דיזנגוף, מאיר", "match": "similar name"},
          {"street": "לסל", "entry": "לסל, פרדיננד", "match": "similar name"},
          {"street": "1063", "entry": null, "match": "checked"}
        ]}
    """.trimIndent()

    private val guide = """
        {"model": "claude", "entries": [
          {"letter": "ד", "he_name": "דיזנגוף, מאיר", "input_hash": "a", "name": "Meir Dizengoff",
           "text": "The first mayor of Tel Aviv."},
          {"letter": "ל", "he_name": "לסל, פרדיננד", "input_hash": "b", "name": "Ferdinand Lassalle",
           "text": "A German socialist."}
        ]}
    """.trimIndent()

    private val stories = Stories.fromJson(matches = matches, guide = guide)

    @Test
    fun `a street matched to a guide entry has that entry's English story`() {
        val story = stories.forStreet("דיזנגוף")

        assertEquals(Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv."), story)
    }

    @Test
    fun `streets named after the same person share one story`() {
        assertSame(stories.forStreet("דיזנגוף"), stories.forStreet("כיכר דיזנגוף"))
    }

    @Test
    fun `a street with no entry has no story`() {
        assertNull(stories.forStreet("1063"))
    }

    @Test
    fun `a street that isn't in the matches has no story`() {
        assertNull(stories.forStreet("רחוב שאינו קיים"))
    }

    @Test
    fun `an entry with no translation has no story`() {
        val untranslated = Stories.fromJson(matches = matches, guide = """{"entries": []}""")

        assertNull(untranslated.forStreet("דיזנגוף"))
    }
}
