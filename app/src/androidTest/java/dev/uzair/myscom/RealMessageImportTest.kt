package dev.uzair.myscom

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.parser.ScomSmsParser
import dev.uzair.myscom.telephony.SmsInboxReader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * Runs on the test phone. It reads the real 1234 message from the inbox, parses
 * it, writes it through Room, and reads it back. Requires READ_SMS granted.
 */
@RunWith(AndroidJUnit4::class)
class RealMessageImportTest {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun parsesTheLatestCarrierMessage() {
        val message = SmsInboxReader.latestBalanceMessage(context)
        assertNotNull("No balance message from 1234 in the inbox", message)

        val parsed = ScomSmsParser.parse(
            raw = message!!.body,
            sender = message.sender,
            receivedAt = Instant.ofEpochMilli(message.receivedAt),
        )

        assertNotNull("The parser rejected the carrier message", parsed)
        assertTrue("No balance found", parsed!!.balance != null)
        assertTrue("No bundles found", parsed.buckets.isNotEmpty())
    }

    @Test
    fun savesAndReadsBackThroughRoom() = runBlocking {
        val message = SmsInboxReader.latestBalanceMessage(context)
        assertNotNull("No balance message from 1234 in the inbox", message)
        val parsed = ScomSmsParser.parse(
            raw = message!!.body,
            sender = message.sender,
            receivedAt = Instant.ofEpochMilli(message.receivedAt),
        )
        assertNotNull(parsed)

        val repo = SnapshotRepository(context)
        repo.save(parsed!!)

        val latest = repo.latest.first()
        assertNotNull("Room returned no snapshot", latest)
        assertTrue("Buckets were not stored", latest!!.buckets.isNotEmpty())
        assertTrue("Balance was lost", latest.balance != null)
    }
}
