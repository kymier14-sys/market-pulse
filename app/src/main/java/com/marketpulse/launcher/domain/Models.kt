package com.marketpulse.launcher.domain

import java.time.Instant
import java.time.LocalDate

enum class AssetClass(val label: String) {
    INDEX("INDEX"),
    FOREX("FOREX"),
    CRYPTO("CRYPTO"),
}

data class Instrument(
    val label: String,
    val sourceSymbol: String,
    val assetClass: AssetClass,
    val decimals: Int,
    val note: String? = null,
)

data class DailyBar(
    val openTime: Instant,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val isOpen: Boolean,
) {
    val range: Double
        get() = high - low
}

data class Quote(
    val symbol: String,
    val mid: Double,
    val marketState: String,
    val stale: Boolean,
    val dayDiffPercent: Double?,
    val quoteTime: Instant?,
) {
    val isOpen: Boolean
        get() = marketState.equals("open", ignoreCase = true)
}

enum class LevelKind(val label: String, val shortLabel: String, val isHigh: Boolean) {
    LAST_WEEK_HIGH("Last week high", "LW high", true),
    LAST_WEEK_LOW("Last week low", "LW low", false),
    LAST_MONTH_HIGH("Last month high", "LM high", true),
    LAST_MONTH_LOW("Last month low", "LM low", false),
}

data class LevelHit(
    val kind: LevelKind,
    val level: Double,
    val distance: Double,
)

data class PairReport(
    val instrument: Instrument,
    val price: Double,
    val priceFromQuote: Boolean,
    val marketState: String,
    val quoteTime: Instant?,
    val quoteStale: Boolean,
    val dayDiffPercent: Double?,
    val sessionDate: LocalDate,
    val sessionHigh: Double,
    val sessionLow: Double,
    val sessionClose: Double,
    val adr14: Double,
    val rangeMultiple: Double,
    val lastWeekHigh: Double,
    val lastWeekLow: Double,
    val lastMonthHigh: Double,
    val lastMonthLow: Double,
    val hits: List<LevelHit>,
    val nearestLevel: LevelHit,
    val qualifies: Boolean,
) {
    val priceIsLive: Boolean
        get() = marketState.equals("open", ignoreCase = true)

    val isClosed: Boolean
        get() = marketState.equals("closed", ignoreCase = true)
}

data class PairFailure(
    val instrument: Instrument,
    val reason: String,
)

data class PressRelease(
    val id: String,
    val title: String,
    val summary: String,
    val company: String?,
    val tickers: List<String>,
    val url: String?,
    val publishedAt: Instant?,
)

data class MarketSnapshot(
    val pricesUpdatedAt: Long,
    val releasesUpdatedAt: Long?,
    val reports: List<PairReport>,
    val failures: List<PairFailure>,
    val releases: List<PressRelease>,
    val warnings: List<String> = emptyList(),
) {
    val signals: List<PairReport>
        get() = reports.filter { it.qualifies }.sortedByDescending { it.rangeMultiple }

    val sortedReports: List<PairReport>
        get() = reports.sortedByDescending { it.rangeMultiple }

    val liveCount: Int
        get() = reports.count { it.priceIsLive }

    val closedCount: Int
        get() = reports.count { it.isClosed }

    val lastCloseOnlyCount: Int
        get() = reports.count { !it.priceIsLive && !it.isClosed }

    val statusLine: String
        get() {
            val parts = ArrayList<String>(3)
            if (liveCount > 0) parts += "$liveCount live"
            if (closedCount > 0) parts += "$closedCount closed"
            if (lastCloseOnlyCount > 0) parts += "$lastCloseOnlyCount last close"
            return if (parts.isEmpty()) "No market data" else parts.joinToString(" · ")
        }
}
