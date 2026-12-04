package com.derechagav.map

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Asks the map to move to where the user is. The map watches [requests], which goes up by one
 * each time [centre] is called.
 */
@Stable
class CentreOnMe {
    var requests by mutableIntStateOf(0)
        private set

    fun centre() {
        requests++
    }
}
