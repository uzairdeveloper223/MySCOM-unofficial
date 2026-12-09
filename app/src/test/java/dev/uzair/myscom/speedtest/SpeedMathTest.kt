package dev.uzair.myscom.speedtest

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedMathTest {

    @Test
    fun `eight megabits in one second is eight mbps`() {
        assertEquals(8.0, SpeedMath.mbps(1_000_000, 1_000_000_000), 0.001)
    }

    @Test
    fun `half the time is twice the speed`() {
        assertEquals(16.0, SpeedMath.mbps(1_000_000, 500_000_000), 0.001)
    }

    @Test
    fun `zero bytes is zero not a crash`() {
        assertEquals(0.0, SpeedMath.mbps(0, 1_000_000), 0.001)
    }

    @Test
    fun `ping uses the median so one bad reply is ignored`() {
        assertEquals(41, SpeedMath.ping(listOf(38, 120, 41, 40, 42)))
    }

    @Test
    fun `even sample count averages the middle two`() {
        assertEquals(35, SpeedMath.ping(listOf(20, 30, 40, 50)))
    }

    @Test
    fun `jitter is the average step between replies`() {
        assertEquals(10, SpeedMath.jitter(listOf(30, 40, 30, 40)))
    }

    @Test
    fun `a single ping has no jitter`() {
        assertEquals(0, SpeedMath.jitter(listOf(30)))
    }

    @Test
    fun `numbers are shown to one decimal`() {
        assertEquals("12.3", SpeedMath.fixed(12.34))
    }

    @Test
    fun `broken values show a dash`() {
        assertEquals("—", SpeedMath.fixed(Double.NaN))
    }
}
