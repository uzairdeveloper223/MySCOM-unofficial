package dev.uzair.myscom.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.telephony.BalanceChecker
import dev.uzair.myscom.telephony.SimManager
import dev.uzair.myscom.telephony.SmsInboxReader
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SnapshotRepository(application)

    val recent: StateFlow<List<AccountSnapshot>> = repo.recent.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val latest: StateFlow<AccountSnapshot?> = repo.latest.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun checkBalance() {
        val app = getApplication<Application>()
        val line = SimManager(app).preferred()
        BalanceChecker.start(app, line?.subscriptionId ?: -1)
    }

    fun importLatestSms() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val message = SmsInboxReader.latestBalanceMessage(app)
            if (message == null) {
                _messages.emit("No balance message from 1234 was found.")
                return@launch
            }
            val ok = BalanceChecker.recordManual(
                context = app,
                body = message.body,
                sender = message.sender,
                receivedAt = Instant.ofEpochMilli(message.receivedAt),
            )
            _messages.emit(
                if (ok) "Imported the latest balance message." else "That message could not be read.",
            )
        }
    }

    fun savePasted(text: String) {
        if (text.isBlank()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            val ok = BalanceChecker.recordManual(
                context = app,
                body = text,
                sender = "manual",
                receivedAt = Instant.now(),
            )
            _messages.emit(
                if (ok) "Message saved." else "That text does not look like a balance message.",
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clear() }
    }
}
