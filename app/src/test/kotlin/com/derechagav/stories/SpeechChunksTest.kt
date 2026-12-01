package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechChunksTest {

    @Test
    fun `short text is one chunk`() {
        assertEquals(listOf(0 to "One. Two."), speechChunks("One. Two.", maxLength = 100))
    }

    @Test
    fun `long text splits after sentences, with each chunk's offset in the text`() {
        val text = "One two. Three four. Five six."

        assertEquals(
            listOf(0 to "One two. ", 9 to "Three four. ", 21 to "Five six."),
            speechChunks(text, maxLength = 12),
        )
    }

    @Test
    fun `sentences that fit together share a chunk`() {
        val text = "One. Two. Three four five."

        assertEquals(listOf(0 to "One. Two. ", 10 to "Three four five."), speechChunks(text, maxLength = 16))
    }

    @Test
    fun `a sentence longer than a chunk splits after a space`() {
        val text = "one two three four"

        assertEquals(listOf(0 to "one two ", 8 to "three four"), speechChunks(text, maxLength = 10))
    }

    @Test
    fun `starting part way through speaks the rest`() {
        assertEquals(listOf(5 to "Two."), speechChunks("One. Two.", maxLength = 100, from = 5))
    }
}
