package dev.uzair.myscom.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.uzair.myscom.data.PackageRepository
import dev.uzair.myscom.data.model.TelecomPackage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PackageUiState(
    val packages: List<TelecomPackage> = emptyList(),
    val source: String = "Bundled",
    val lastUpdated: Long? = null,
    val refreshing: Boolean = false,
    val error: String? = null,
)

class PackagesViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PackageRepository(application)
    private val _state = MutableStateFlow(PackageUiState())
    val state: StateFlow<PackageUiState> = _state.asStateFlow()

    init {
        val cached = repo.cached()
        val initial = cached ?: repo.bundled()
        _state.value = PackageUiState(
            packages = initial,
            source = if (cached != null) "Saved copy" else "Bundled catalogue",
            lastUpdated = repo.cachedAt(),
        )
        if (repo.shouldRefresh()) refresh()
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.value = _state.value.copy(refreshing = true, error = null)
        viewModelScope.launch {
            repo.refresh()
                .onSuccess { packages ->
                    _state.value = PackageUiState(
                        packages = packages,
                        source = "Live from scom.com.pk",
                        lastUpdated = System.currentTimeMillis(),
                        refreshing = false,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        refreshing = false,
                        error = "Could not refresh. Showing the saved list.",
                    )
                }
        }
    }
}
