package com.derechagav.mytelaviv

import java.text.Collator
import java.util.Locale

/** Sorts names as an index would, whatever their case or accents. */
internal val alphabetical: Comparator<Any> = Collator.getInstance(Locale.ENGLISH).apply { strength = Collator.PRIMARY }
