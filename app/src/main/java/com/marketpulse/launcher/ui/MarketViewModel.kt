package com.marketpulse.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marketpulse.launcher.data.MarketRepository
import com.marketpulse.launcher.data.RefreshOutcome
import com.marketpulse.launcher.data.SnapshotCache
import com.marketpulse.launcher.data.friendlyMessage
import com.marketpulse.launcher.domain.MarketSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarketUiState(
    val snapshot: MarketSnapshot? = null,
    val isRefreshing: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val fatalError: String? = null,
)

class MarketViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MarketRepository(cache = SnapshotCache(application))
    private val _uiState = MutableStateFlow(
        MarketUiState(snapshot = repository.loadCached()),
    )
    val uiState: StateFlow<MarketUiState> = _uiState.asStateFlow()
    private var refreshJob: Job? = null

    fun onCommandCenterVisible() {
        refresh(force = false)
    }

    fun refresh(force: Boolean = false) {
        if (refreshJob?.isActive == true) return
        val current = _uiState.value
        val now = System.currentTimeMillis()
        if (!force && current.hasLoadedOnce && current.snapshot != null) {
            val pricesFresh = now - current.snapshot.pricesUpdatedAt in 0 until PRICE_TTL_MS
            val releasesFresh = current.snapshot.releasesUpdatedAt
                ?.let { now - it in 0 until RELEASE_TTL_MS } ?: false
            if (pricesFresh && releasesFresh) return
        }

        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, fatalError = null) }
            val outcome = runCatching {
                repository.refresh(_uiState.value.snapshot)
            }.getOrElse { error ->
                RefreshOutcome(
                    snapshot = null,
                    fatalError = "Something went wrong. ${error.friendlyMessage()}",
                )
            }
            _uiState.update { state ->
                state.copy(
                    snapshot = outcome.snapshot ?: state.snapshot,
                    isRefreshing = false,
                    hasLoadedOnce = true,
                    fatalError = if (outcome.snapshot == null) {
                        outcome.fatalError ?: "Could not load market data."
                    } else {
                        null
                    },
                )
            }
        }
    }

    companion object {
        private const val PRICE_TTL_MS = 5 * 60 * 1000L
        private const val RELEASE_TTL_MS = 10 * 60 * 1000L
    }
}
