package dev.uzair.myscom.parser

import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ScomSmsParserTest {

    private val sample = """
        Dear Customer Your current balance is  Rs: 49.1, Expiry Date 08-11-2027 18:21:02.
        Monthly_Ultra_Onnet_Minutes20000 Expiry Date 02-01-2027 00:00:00.
        Monthly_Ultra_Data162309 Expiry Date 02-01-2027 00:00:00.
        Monthly_Ultra_Sms2000 Expiry Date 02-01-2027 00:00:00.
        Monthly_Ultra_Offnet_Minutes2000 Expiry Date 02-01-2027 00:00:00.
        Monthly_Ultra_Sms1735 Expiry Date 13-12-2026 00:00:00.
        Monthly_Ultra_Onnet_Minutes20000 Expiry Date 13-12-2026 00:00:00.
        Monthly_Ultra_Offnet_Minutes1971 Expiry Date 13-12-2026 00:00:00.
    """.trimIndent()

    private val receivedAt = Instant.parse("2026-12-09T08:59:00Z")

    @Test
    fun readsTheRealCarrierMessage() {
        val result = ScomSmsParser.parse(sample, "1234", receivedAt)
        assertNotNull(result)
        result!!

        assertEquals(49.1, result.balance!!, 0.001)
        assertEquals(2, result.confidence)
        assertEquals(7, result.buckets.size)
        assertEquals(2, result.buckets.mapNotNull { it.expiry }.distinct().size)

        val data = result.buckets.first { it.category == BucketCategory.DATA }
        assertEquals(162309L, data.remaining)
        assertEquals("Monthly Ultra", data.bundleName)

        val onnet = result.total(BucketCategory.ONNET_MINUTES)
        assertEquals(40000L, onnet)

        val sms = result.total(BucketCategory.SMS)
        assertEquals(3735L, sms)
    }

    @Test
    fun balanceExpiryStaysOnTheBalanceLine() {
        val result = ScomSmsParser.parse(sample, "1234", receivedAt)!!
        val expiry = result.balanceExpiry
        assertNotNull(expiry)
        val expected = LocalDateTime.of(2027, 11, 8, 18, 21, 2)
            .atZone(ZoneId.systemDefault())
            .toInstant()
        assertEquals(expected, expiry)
    }

    @Test
    fun acceptsCrlfAndExtraSpaces() {
        val messy = sample.replace("\n", "\r\n").replace("Rs:", "Rs:   ")
        val result = ScomSmsParser.parse(messy, "1234", receivedAt)
        assertNotNull(result)
        assertEquals(7, result!!.buckets.size)
    }

    @Test
    fun handlesBalanceOnlyMessage() {
        val result = ScomSmsParser.parse(
            "Dear Customer Your current balance is Rs 12.5",
            "1234",
            receivedAt,
        )
        assertNotNull(result)
        assertEquals(12.5, result!!.balance!!, 0.001)
        assertEquals(0, result.buckets.size)
    }

    @Test
    fun ignoresUnrelatedText() {
        assertNull(ScomSmsParser.parse("Your package was activated.", "1234", receivedAt))
        assertNull(ScomSmsParser.parse("", "1234", receivedAt))
    }

    @Test
    fun convertsMegabytesForDisplay() {
        assertEquals("158.5 GB", Formatters.dataText(162309))
        assertEquals("512 MB", Formatters.dataText(512))
        assertEquals("20k", Formatters.compact(20000))
    }
}
