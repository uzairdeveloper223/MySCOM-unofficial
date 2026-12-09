package dev.uzair.myscom.util

import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BucketUnit
import dev.uzair.myscom.data.model.BundleBucket
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class SnapshotShareTest {

    private val expiry = LocalDateTime.of(2027, 1, 2, 0, 0)
        .atZone(ZoneId.systemDefault())
        .toInstant()

    private val snapshot = AccountSnapshot(
        receivedAt = Instant.parse("2026-12-09T04:30:00Z"),
        sender = "1234",
        rawText = "raw",
        balance = 49.1,
        balanceExpiry = Instant.parse("2027-11-08T18:21:02Z"),
        confidence = 2,
        buckets = listOf(
            BundleBucket(
                rawName = "Monthly_Ultra_Data162309",
                bundleName = "Monthly Ultra",
                category = BucketCategory.DATA,
                remaining = 162309,
                unit = BucketUnit.MB,
                expiry = expiry,
            ),
            BundleBucket(
                rawName = "Monthly_Ultra_Sms3735",
                bundleName = "Monthly Ultra",
                category = BucketCategory.SMS,
                remaining = 3735,
                unit = BucketUnit.SMS,
                expiry = expiry,
            ),
        ),
    )

    @Test
    fun writesBalanceAndAllowances() {
        val text = SnapshotShare.text(snapshot, "SCOM 1")
        assertTrue(text.contains("Balance: Rs 49.1"))
        assertTrue(text.contains("Data: 158.5 GB"))
        assertTrue(text.contains("SMS: 3,735"))
        assertTrue(text.contains("SCOM 1"))
        assertTrue(text.contains("expires 2 Jan 2027"))
    }

    @Test
    fun staysReadableWithoutAnExpiryOrSim() {
        val text = SnapshotShare.text(snapshot.copy(balanceExpiry = null), null)
        assertTrue(text.contains("Balance: Rs 49.1"))
        assertTrue(!text.contains("Balance expires"))
        assertTrue(text.contains("MySCOM (unofficial)"))
    }
}
