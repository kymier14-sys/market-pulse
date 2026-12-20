package com.marketpulse.launcher.data

import com.marketpulse.launcher.domain.MarketSnapshot
import com.marketpulse.launcher.domain.PairFailure
import com.marketpulse.launcher.domain.PairReport
import com.marketpulse.launcher.domain.ScanCalculator
import com.marketpulse.launcher.domain.ScanOutcome
import com.marketpulse.launcher.domain.TimeFormat
import com.marketpulse.launcher.domain.Watchlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.IOException

data class RefreshOutcome(
    val snapshot: MarketSnapshot?,
    val fatalError: String?,
)

class MarketRepository(
    private val priceClient: BiquoteClient = BiquoteClient(),
    private val releaseClient: PressReleaseClient = PressReleaseClient(),
    private val cache: SnapshotCache,
) {
    fun loadCached(): MarketSnapshot? = cache.load()?.copy(warnings = emptyList())

    suspend fun refresh(previous: MarketSnapshot?): RefreshOutcome = coroutineScope {
        val cached = previous ?: cache.load()
        val releaseDeferred = async(Dispatchers.IO) {
            runCatching { releaseClient.fetchReleases(20) }
        }
        val priceDeferred = async(Dispatchers.IO) {
            runCatching { fetchPrices() }
        }
        val releaseAttempt = releaseDeferred.await()
        val priceAttempt = priceDeferred.await()
        val now = System.currentTimeMillis()

        if (priceAttempt.isFailure && cached == null) {
            return@coroutineScope RefreshOutcome(
                snapshot = null,
                fatalError = "Could not load market data. " +
                    (priceAttempt.exceptionOrNull()?.friendlyMessage() ?: "Unknown error."),
            )
        }

        if (priceAttempt.isFailure && releaseAttempt.isFailure && cached != null) {
            return@coroutineScope RefreshOutcome(
                snapshot = cached.copy(
                    warnings = listOf(
                        "Offline. Showing saved data from ${TimeFormat.clock(cached.pricesUpdatedAt)}.",
                    ),
                ),
                fatalError = null,
            )
        }

        val warnings = ArrayList<String>()
        val priceResult = priceAttempt.getOrNull()
        val reports = priceResult?.reports ?: cached?.reports.orEmpty()
        val failures = priceResult?.failures ?: cached?.failures.orEmpty()
        val pricesUpdatedAt = priceResult?.updatedAt ?: cached?.pricesUpdatedAt ?: now
        if (priceAttempt.isFailure) {
            val reason = priceAttempt.exceptionOrNull()?.friendlyMessage().orEmpty()
            warnings += "Could not refresh prices. Showing saved prices from " +
                "${TimeFormat.clock(pricesUpdatedAt)}. $reason".trim()
        }

        val releaseResult = releaseAttempt.getOrNull()
        val releases = releaseResult ?: cached?.releases.orEmpty()
        val releasesUpdatedAt = if (releaseAttempt.isSuccess) now else cached?.releasesUpdatedAt
        if (releaseAttempt.isFailure) {
            warnings += if (cached?.releasesUpdatedAt != null) {
                "Could not refresh press releases. Showing saved releases."
            } else {
                "Could not load press releases. " +
                    (releaseAttempt.exceptionOrNull()?.friendlyMessage() ?: "Unknown error.")
            }
        }

        val snapshot = MarketSnapshot(
            pricesUpdatedAt = pricesUpdatedAt,
            releasesUpdatedAt = releasesUpdatedAt,
            reports = reports,
            failures = failures,
            releases = releases,
            warnings = warnings,
        )
        cache.save(snapshot)
        RefreshOutcome(snapshot = snapshot, fatalError = null)
    }

    private suspend fun fetchPrices(): PriceResult = coroutineScope {
        val instruments = Watchlist.instruments
        val quotes = priceClient.fetchQuotes(instruments.map { it.sourceSymbol })
        if (quotes.isEmpty()) throw IOException("No quotes returned by the price feed.")

        val semaphore = Semaphore(8)
        val outcomes = instruments.map { instrument ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val barsAttempt = runCatching {
                        priceClient.fetchDailyBars(instrument.sourceSymbol)
                    }
                    val bars = barsAttempt.getOrNull()
                    if (bars == null) {
                        ScanOutcome.Failure(
                            PairFailure(
                                instrument = instrument,
                                reason = barsAttempt.exceptionOrNull()?.friendlyMessage()
                                    ?: "No daily bars available",
                            ),
                        )
                    } else {
                        ScanCalculator.evaluate(instrument, bars, quotes[instrument.sourceSymbol])
                    }
                }
            }
        }.awaitAll()

        PriceResult(
            reports = outcomes.filterIsInstance<ScanOutcome.Success>().map { it.report },
            failures = outcomes.filterIsInstance<ScanOutcome.Failure>().map { it.failure },
            updatedAt = System.currentTimeMillis(),
        )
    }

    private data class PriceResult(
        val reports: List<PairReport>,
        val failures: List<PairFailure>,
        val updatedAt: Long,
    )
}
