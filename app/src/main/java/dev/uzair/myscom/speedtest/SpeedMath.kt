package dev.uzair.myscom.speedtest

import kotlin.math.abs

/** Pure maths for the speed test, kept apart from the network calls. */
object SpeedMath {

    /** Megabits per second from a byte count and a duration. */
    fun mbps(bytes: Long, nanos: Long): Double {
        if (bytes <= 0 || nanos <= 0) return 0.0
        val seconds = nanos / 1_000_000_000.0
        return bytes * 8.0 / seconds / 1_000_000.0
    }

    /** Median of the successful ping samples, so one slow reply is ignored. */
    fun ping(samples: List<Int>): Int {
        if (samples.isEmpty()) return 0
        val sorted = samples.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2
        } else {
            sorted[middle]
        }
    }

    /** Jitter is the average step between consecutive pings. */
    fun jitter(samples: List<Int>): Int {
        if (samples.size < 2) return 0
        val steps = samples.zipWithNext { a, b -> abs(b - a) }
        return steps.average().toInt()
    }

    fun fixed(value: Double, digits: Int = 1): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        return String.format(java.util.Locale.US, "%.${digits}f", value)
    }
}
