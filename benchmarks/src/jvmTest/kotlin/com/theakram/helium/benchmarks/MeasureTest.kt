package com.theakram.helium.benchmarks

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class MeasureTest {
    @Test
    fun reportsTimeAndBytesPerCall() {
        val result = measure(20.milliseconds, rounds = 3, roundTime = 20.milliseconds) {
            Thread.sleep(2)
            ByteArray(1_000_000)
        }
        assertTrue(result.nanoseconds in 2_000_000..50_000_000, "${result.nanoseconds} ns")
        assertTrue(result.bytes in 1_000_000..1_010_000, "${result.bytes} bytes")
    }
}
