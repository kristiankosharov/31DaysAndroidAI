package com.task.a31daysandroidai.testing

import kotlin.random.Random

/** A Random whose nextDouble() returns the given values in order, for exact pick() tests. */
class FixedRandom(vararg values: Double) : Random() {
    private val values = values.iterator()
    override fun nextDouble(): Double = values.next()
    override fun nextBits(bitCount: Int): Int = error("Only nextDouble() is supported")
}
