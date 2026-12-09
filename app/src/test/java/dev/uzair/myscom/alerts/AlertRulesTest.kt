package dev.uzair.myscom.alerts

import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import dev.uzair.myscom.data.model.BundleBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AlertRulesTest {

    private val zone = ZoneId.of("Asia/Karachi")
    private val today = LocalDate.of(2026, 12, 9)
    private val twelveHours = 12 * 60 * 60 * 1000L

    private fun bucket(
        name: String,
        category: BucketCategory,
        remaining: Long,
        unit: BucketUnit,
        expiry: Instant?,
    ) = BundleBucket(
        rawName = name,
        bundleName = "Monthly Ultra",
        category = category,
        remaining = remaining,
        unit = unit,
        expiry = expiry,
    )

    private fun snapshot(balance: Double?, buckets: List<BundleBucket> = emptyList()) =
        AccountSnapshot(
            receivedAt = Instant.now(),
            sender = "1234",
            rawText = "text",
            balance = balance,
            balanceExpiry = null,
            confidence = 2,
            buckets = buckets,
        )

    @Test
    fun `no balance means no low alert`() {
        assertFalse(AlertRules.isLow(null, 50))
    }

    @Test
    fun `balance below the line alerts`() {
        assertTrue(AlertRules.isLow(49.99, 50))
    }

    @Test
    fun `balance on the line does not alert`() {
        assertFalse(AlertRules.isLow(50.0, 50))
    }

    @Test
    fun `first low reading notifies`() {
        assertTrue(
            AlertRules.shouldNotifyLow(32.0, 50, lastNotifiedBalance = null, lastNotifiedAt = 0, now = 1000),
        )
    }

    @Test
    fun `same reading inside the cooldown stays quiet`() {
        assertFalse(
            AlertRules.shouldNotifyLow(
                balance = 32.0,
                threshold = 50,
                lastNotifiedBalance = 32.0,
                lastNotifiedAt = 1000,
                now = 1000 + twelveHours - 1,
            ),
        )
    }

    @Test
    fun `a further drop notifies inside the cooldown`() {
        assertTrue(
            AlertRules.shouldNotifyLow(
                balance = 12.0,
                threshold = 50,
                lastNotifiedBalance = 32.0,
                lastNotifiedAt = 1000,
                now = 2000,
            ),
        )
    }

    @Test
    fun `recovered balance stays quiet`() {
        assertFalse(
            AlertRules.shouldNotifyLow(
                balance = 80.0,
                threshold = 50,
                lastNotifiedBalance = 32.0,
                lastNotifiedAt = 1000,
                now = 1000 + twelveHours * 2,
            ),
        )
    }

    @Test
    fun `bundles expiring today and tomorrow are due`() {
        val expiry = today.plusDays(1).atTime(23, 59).atZone(zone).toInstant()
        val found = AlertRules.expiringBundles(
            snapshot(
                balance = 120.0,
                buckets = listOf(
                    bucket("Data100", BucketCategory.DATA, 2048, BucketUnit.MB, expiry),
                    bucket("Minutes50", BucketCategory.ONNET_MINUTES, 50, BucketUnit.MINUTES, expiry),
                ),
            ),
            zone,
            today,
        )

        assertEquals(1, found.size)
        assertEquals(1, found.single().daysLeft)
        assertEquals(2048, found.single().dataRemaining)
        assertEquals("Monthly Ultra", found.single().label)
    }

    @Test
    fun `bundles further out are not due`() {
        val expiry = today.plusDays(5).atTime(23, 59).atZone(zone).toInstant()
        val found = AlertRules.expiringBundles(
            snapshot(balance = 120.0, buckets = listOf(bucket("Data100", BucketCategory.DATA, 100, BucketUnit.MB, expiry))),
            zone,
            today,
        )

        assertTrue(found.isEmpty())
    }

    @Test
    fun `no snapshot means nothing to remind`() {
        assertTrue(AlertRules.expiringBundles(null, zone, today).isEmpty())
    }

    @Test
    fun `notice names the bundle and what is left`() {
        val expiry = today.plusDays(1).atTime(23, 59).atZone(zone).toInstant()
        val due = AlertRules.expiringBundles(
            snapshot(
                balance = 10.0,
                buckets = listOf(
                    bucket("Data100", BucketCategory.DATA, 2048, BucketUnit.MB, expiry),
                    bucket("Minutes50", BucketCategory.ONNET_MINUTES, 50, BucketUnit.MINUTES, expiry),
                ),
            ),
            zone,
            today,
        )

        val notice = AlertRules.expiryNotice(due)!!

        assertEquals("Monthly Ultra expires tomorrow", notice.title)
        assertEquals("Monthly Ultra · 2 GB left", notice.text)
    }

    @Test
    fun `two bundles share one notice`() {
        val tomorrow = today.plusDays(1).atTime(23, 59).atZone(zone).toInstant()
        val dayAfter = today.plusDays(1).atTime(10, 0).atZone(zone).toInstant()
        val other = BundleBucket(
            rawName = "Sms200",
            bundleName = "Night SMS",
            category = BucketCategory.SMS,
            remaining = 200,
            unit = BucketUnit.SMS,
            expiry = dayAfter,
        )
        val due = AlertRules.expiringBundles(
            snapshot(
                balance = null,
                buckets = listOf(
                    bucket("Data100", BucketCategory.DATA, 1024, BucketUnit.MB, tomorrow),
                    other,
                ),
            ),
            zone,
            today,
        )

        val notice = AlertRules.expiryNotice(due)!!

        assertEquals("2 bundles expire tomorrow", notice.title)
        assertEquals(2, notice.text.lines().size)
    }

    @Test
    fun `an empty day has no notice`() {
        assertEquals(null, AlertRules.expiryNotice(emptyList()))
    }
}
