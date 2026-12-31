package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.derechagav.stories.StoryImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Or text isn't measured, and nothing goes onto two lines.
class GroupBandTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the longest name fits on one line on a phone 360 dp wide`() {
        val name = "Thinkers and world figures"
        val group = CollectedGroup(name, Color.Gray, StoryImage("file:///globe.webp"), all = 256, subgroups = emptyList())
        // The page has 20 dp on each side of its bands.
        composeRule.setContent { GroupBand(group, onClick = {}, Modifier.width(320.dp)) }

        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(name, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }

        assertEquals(1, layouts.single().lineCount)
    }
}
