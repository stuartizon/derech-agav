package com.derechagav.mytelaviv

import androidx.annotation.StringRes
import com.derechagav.R

/** What My Tel Aviv shows under its counts: the stories heard, or the neighborhoods. */
enum class MyTelAvivTab(@StringRes val label: Int) {
    Stories(R.string.my_tel_aviv_stories),
    Neighborhoods(R.string.my_tel_aviv_neighborhoods),
}
