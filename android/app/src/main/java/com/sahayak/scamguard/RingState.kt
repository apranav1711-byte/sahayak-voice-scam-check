package com.sahayak.scamguard

/** Main-thread only. Discard delayed lookups after a newer ring or call end. */
class RingState {
    private var generation = 0
    private var ringing = false

    fun ringing(hasNumber: Boolean): Int? {
        if (ringing && !hasNumber) return null
        ringing = true
        return ++generation
    }

    fun idle() {
        ringing = false
        generation++
    }

    fun current(ticket: Int) = ringing && ticket == generation
}
