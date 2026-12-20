package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.stories.Story
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/** The most new stories that each get their face and name; more share one row of faces. */
const val NAMED_STORIES = 4

/**
 * The new stories met on a walk, under "NEW STORIES HEARD": up to [NAMED_STORIES] faces, each with its
 * name, or, for more, a row of faces with the first two names and how many others.
 */
@Composable
fun NewStories(stories: List<Story>, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Text(
            text = stringResource(R.string.walk_summary_new_stories).uppercase(),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.2.sp,
            color = InkMuted,
        )
        if (stories.size <= NAMED_STORIES) NewStoriesNamed(stories) else NewStoriesRow(stories)
    }
}
