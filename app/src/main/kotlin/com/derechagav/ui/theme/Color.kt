package com.derechagav.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// The Tel Aviv palette: sand, sea, bougainvillea and sunshine.
val Sand = Color(0xFFF7EEDC)
val SandDeep = Color(0xFFF3E4C4)
val SandEdge = Color(0xFFE2CC9F)

/** Material's tonal buttons: a little deeper than sand, so they show on it. */
val SandTonal = Color(0xFFEFE2C6)
val Beach = Color(0xFFF9D98A)

/** The same blue as the Zionists' stories, so the app has only one dark blue. */
val Sea = Color(0xFF1F4E86)
val SeaMist = Color(0xFFCDE3F5)

/** The top of the beach image's sky, which carries on above it on tall onboarding screens. */
val SkyTop = Color(0xFF71B2DE)

val Bougainvillea = Color(0xFFE0408A)
val BougainvilleaDark = Color(0xFFA8256A)
val BougainvilleaMist = Color(0xFFFCE3EF)

/** Walked streets on the map, and what stands for them elsewhere, such as the streets counted when a walk ends. */
val Walked = Color(0xFFF8BBD7)

/** The bars that show how much of a neighborhood is colored in: a little deeper than walked streets, so they show on white. */
val WalkedBar = Color(0xFFF2A3C7)

val Sunshine = Color(0xFFF5C242)

/** The same green as the Nature and everyday life stories, so the app has only one dark green. */
val Leaf = Color(0xFF4F7A3A)
val LeafMist = Color(0xFFDDECD0)

/** The thin gold line on the cards in My Tel Aviv, as if light catches it in two places. */
val GoldLine = Brush.linearGradient(
    0f to Color(0xFFB07F2C),
    0.25f to Color(0xFFEBCB79),
    0.5f to Color(0xFFB8862F),
    0.75f to Color(0xFFF0D48A),
    1f to Color(0xFFA87525),
)

/** A card in My Tel Aviv whose story has no group. */
val Steel = Color(0xFF566673)

val Ink = Color(0xFF1E2A3A)
val InkMuted = Color(0xFF4A5568)
val InkSubtle = Color(0xFF5A6472)

/**
 * For small print that should step back, such as a neighborhood not started yet: as light as small text on
 * sand can be and still meet the 4.5:1 contrast accessibility asks for.
 */
val InkFaint = Color(0xFF636D7C)

/**
 * A button that can't be used yet, such as Start a walk before the app can find you: a solid grey,
 * ink at 45% on white, so its white words still show over the map.
 */
val InkDisabled = Color(0xFF9A9FA6)
