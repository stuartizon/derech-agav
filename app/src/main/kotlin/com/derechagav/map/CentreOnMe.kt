package com.derechagav.map

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Asks the map to move to where the user is. The map screen calls [centre] when My location is
 * tapped, and the map collects [requests] and moves once for each.
 */
class CentreOnMe {
    // Conflated, so taps that come faster than the map can move make one move, not a queue of them.
    private val channel = Channel<Unit>(Channel.CONFLATED)

    val requests: Flow<Unit> = channel.receiveAsFlow()

    fun centre() {
        channel.trySend(Unit)
    }
}
