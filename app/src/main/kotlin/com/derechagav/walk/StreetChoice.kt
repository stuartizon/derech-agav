package com.derechagav.walk

import com.derechagav.stories.Story
import com.derechagav.streets.Street

/** A [street] you might be on, offered at the start of a walk, with its [story]. */
data class StreetChoice(val street: Street, val story: Story)
