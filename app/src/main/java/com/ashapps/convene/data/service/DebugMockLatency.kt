package com.ashapps.convene.data.service

import kotlinx.coroutines.delay

object DebugMockLatency {
    var enabled: Boolean = false

    suspend fun maybeDelay(ms: Long) {
        if (enabled) {
            delay(ms)
        }
    }
}
