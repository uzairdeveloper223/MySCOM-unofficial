package dev.uzair.myscom.telephony

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.annotation.SuppressLint
import android.telephony.TelephonyManager
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.parser.ScomSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

sealed interface CheckState {
    data object Idle : CheckState
    data class Waiting(val startedAt: Long, val timedOut: Boolean) : CheckState
    data class Received(val snapshotId: Long) : CheckState
    data class Failed(val message: String) : CheckState
}

object BalanceChecker {

    private const val USSD_CODE = "*125#"
    private const val TIMEOUT_MS = 25_000L
    private const val RESPONSE_WINDOW_MS = 120_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow<CheckState>(CheckState.Idle)
    val state: StateFlow<CheckState> = _state.asStateFlow()

    private var pending: Pending? = null
    private var timeoutJob: Job? = null

    private data class Pending(val startedAt: Long, val subscriptionId: Int)

    @SuppressLint("MissingPermission")
    fun start(context: Context, subscriptionId: Int) {
        val app = context.applicationContext
        if (pending != null) return

        val started = System.currentTimeMillis()
        pending = Pending(started, subscriptionId)
        _state.value = CheckState.Waiting(started, timedOut = false)

        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(TIMEOUT_MS)
            val current = pending ?: return@launch
            if (System.currentTimeMillis() - current.startedAt >= TIMEOUT_MS - 50) {
                _state.value = CheckState.Waiting(current.startedAt, timedOut = true)
            }
        }

        val manager = telephony(app, subscriptionId)
        if (manager == null) {
            fail("This phone has no usable SIM.")
            return
        }

        try {
            manager.sendUssdRequest(
                USSD_CODE,
                ussdCallback(app),
                Handler(Looper.getMainLooper()),
            )
        } catch (_: SecurityException) {
            fail("Call permission is needed to send *125#. The SMS and paste options still work.")
        } catch (_: Exception) {
            fail("Could not send *125# on this SIM.")
        }
    }

    fun cancel() {
        pending = null
        timeoutJob?.cancel()
        timeoutJob = null
        _state.value = CheckState.Idle
    }

    /**
     * Accepts the allow-listed SMS. A saved snapshot is not tied to a pending
     * check, so a message from a manual dial is stored too.
     */
    suspend fun onSms(
        context: Context,
        subscriptionId: Int,
        sender: String,
        body: String,
        receivedAt: Long,
    ) {
        if (!SmsAllowlist.isAllowed(sender)) return
        val parsed = ScomSmsParser.parse(body, sender, Instant.ofEpochMilli(receivedAt)) ?: return

        val app = context.applicationContext
        val savedId = withContext(Dispatchers.IO) {
            SnapshotRepository(app).save(parsed)
        }

        val current = pending ?: return
        val elapsed = System.currentTimeMillis() - current.startedAt
        if (elapsed > RESPONSE_WINDOW_MS) {
            pending = null
            return
        }

        if (
            current.subscriptionId >= 0 &&
            subscriptionId >= 0 &&
            current.subscriptionId != subscriptionId
        ) {
            pending = null
            timeoutJob?.cancel()
            _state.value = CheckState.Failed(
                "The reply came on a different SIM. Check the selected line and try again.",
            )
            return
        }

        pending = null
        timeoutJob?.cancel()
        _state.value = CheckState.Received(savedId ?: -1)
    }

    /** Manual paste or import. Returns false when the text is not a balance message. */
    suspend fun recordManual(
        context: Context,
        body: String,
        sender: String,
        receivedAt: Instant,
    ): Boolean {
        val parsed = ScomSmsParser.parse(body, sender, receivedAt) ?: return false
        val app = context.applicationContext
        val savedId = withContext(Dispatchers.IO) {
            SnapshotRepository(app).save(parsed)
        }
        pending = null
        timeoutJob?.cancel()
        timeoutJob = null
        _state.value = CheckState.Received(savedId ?: -1)
        return true
    }

    private fun fail(message: String) {
        pending = null
        timeoutJob?.cancel()
        timeoutJob = null
        _state.value = CheckState.Failed(message)
    }

    private fun handleUssdText(context: Context, text: String) {
        val parsed = ScomSmsParser.parse(text, "USSD", Instant.now()) ?: return
        if (parsed.confidence < 2) return
        scope.launch {
            val savedId = withContext(Dispatchers.IO) {
                SnapshotRepository(context).save(parsed)
            }
            pending = null
            timeoutJob?.cancel()
            _state.value = CheckState.Received(savedId ?: -1)
        }
    }

    private fun ussdCallback(context: Context) = object : TelephonyManager.UssdResponseCallback() {
        override fun onReceiveUssdResponse(
            telephonyManager: TelephonyManager,
            request: String,
            response: CharSequence,
        ) {
            handleUssdText(context, response.toString())
        }

        override fun onReceiveUssdResponseFailed(
            telephonyManager: TelephonyManager,
            request: String,
            failureCode: Int,
        ) {
            // SCOM normally answers by SMS. Keep the window open.
        }
    }

    @SuppressLint("MissingPermission")
    private fun telephony(context: Context, subscriptionId: Int): TelephonyManager? {
        val base = context.getSystemService(TelephonyManager::class.java) ?: return null
        return try {
            if (subscriptionId >= 0) base.createForSubscriptionId(subscriptionId) else base
        } catch (_: SecurityException) {
            base
        }
    }
}
