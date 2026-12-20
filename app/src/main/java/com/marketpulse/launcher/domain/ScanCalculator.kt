package com.marketpulse.launcher.domain

import java.time.DayOfWeek
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

sealed interface ScanOutcome {
    data class Success(val report: PairReport) : ScanOutcome
    data class Failure(val failure: PairFailure) : ScanOutcome
}

object ScanCalculator {
    const val ADR_PERIOD = 14
    const val RANGE_THRESHOLD = 3.0
    const val TOLERANCE_ADR = 0.25
    private const val EPSILON = 1e-9

    fun evaluate(
        instrument: Instrument,
        barsNewestFirst: List<DailyBar>,
        quote: Quote?,
    ): ScanOutcome {
        val bars = barsNewestFirst.sortedBy { it.openTime }
        if (bars.size < ADR_PERIOD + 1) {
            return ScanOutcome.Failure(
                PairFailure(
                    instrument,
                    "Not enough daily history (${bars.size} bars; need ${ADR_PERIOD + 1})",
                ),
            )
        }

        val current = bars.last()
        if (!isValidBar(current)) {
            return ScanOutcome.Failure(PairFailure(instrument, "Invalid current session bar"))
        }

        val adrBars = bars.subList(bars.size - 1 - ADR_PERIOD, bars.size - 1)
        if (adrBars.any { !isValidBar(it) }) {
            return ScanOutcome.Failure(PairFailure(instrument, "Invalid daily bars in ADR window"))
        }
        val adr = adrBars.sumOf { it.range } / ADR_PERIOD
        if (!(adr > 0.0) || !adr.isFinite()) {
            return ScanOutcome.Failure(
                PairFailure(instrument, "ADR is zero for the last $ADR_PERIOD sessions"),
            )
        }

        val sessionDate = current.openTime.atZone(ZoneOffset.UTC).toLocalDate()
        val weekStart = sessionDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val previousWeekStart = weekStart.minusWeeks(1)
        val previousWeekBars = bars.filter { bar ->
            val date = bar.openTime.atZone(ZoneOffset.UTC).toLocalDate()
            !date.isBefore(previousWeekStart) && date.isBefore(weekStart)
        }
        if (previousWeekBars.isEmpty()) {
            return ScanOutcome.Failure(PairFailure(instrument, "No daily bars for last week"))
        }

        val monthStart = sessionDate.withDayOfMonth(1)
        val previousMonthStart = monthStart.minusMonths(1)
        val previousMonthBars = bars.filter { bar ->
            val date = bar.openTime.atZone(ZoneOffset.UTC).toLocalDate()
            !date.isBefore(previousMonthStart) && date.isBefore(monthStart)
        }
        if (previousMonthBars.isEmpty()) {
            return ScanOutcome.Failure(PairFailure(instrument, "No daily bars for last month"))
        }

        val lastWeekHigh = previousWeekBars.maxOf { it.high }
        val lastWeekLow = previousWeekBars.minOf { it.low }
        val lastMonthHigh = previousMonthBars.maxOf { it.high }
        val lastMonthLow = previousMonthBars.minOf { it.low }

        val rangeMultiple = current.range / adr
        val quotePrice = quote?.mid?.takeIf { it.isFinite() && it > 0.0 }
        val price = quotePrice ?: current.close
        val tolerance = TOLERANCE_ADR * adr

        val levels = listOf(
            LevelKind.LAST_WEEK_HIGH to lastWeekHigh,
            LevelKind.LAST_WEEK_LOW to lastWeekLow,
            LevelKind.LAST_MONTH_HIGH to lastMonthHigh,
            LevelKind.LAST_MONTH_LOW to lastMonthLow,
        )
        val allLevels = levels.map { (kind, level) ->
            LevelHit(kind = kind, level = level, distance = abs(price - level))
        }
        val hits = allLevels.filter { it.distance <= tolerance + EPSILON }
        val nearestLevel = allLevels.minBy { it.distance }
        val qualifies = rangeMultiple >= RANGE_THRESHOLD - EPSILON && hits.isNotEmpty()

        return ScanOutcome.Success(
            PairReport(
                instrument = instrument,
                price = price,
                priceFromQuote = quotePrice != null,
                marketState = quote?.marketState ?: "unknown",
                quoteTime = quote?.quoteTime ?: current.openTime,
                quoteStale = quote?.stale ?: false,
                dayDiffPercent = quote?.dayDiffPercent,
                sessionDate = sessionDate,
                sessionHigh = current.high,
                sessionLow = current.low,
                sessionClose = current.close,
                adr14 = adr,
                rangeMultiple = rangeMultiple,
                lastWeekHigh = lastWeekHigh,
                lastWeekLow = lastWeekLow,
                lastMonthHigh = lastMonthHigh,
                lastMonthLow = lastMonthLow,
                hits = hits,
                nearestLevel = nearestLevel,
                qualifies = qualifies,
            ),
        )
    }

    fun evaluateAll(
        instruments: List<Instrument>,
        barsBySourceSymbol: Map<String, List<DailyBar>>,
        quotesBySourceSymbol: Map<String, Quote>,
    ): List<ScanOutcome> = instruments.map { instrument ->
        val bars = barsBySourceSymbol[instrument.sourceSymbol]
        if (bars == null) {
            ScanOutcome.Failure(PairFailure(instrument, "No daily bars available"))
        } else {
            evaluate(instrument, bars, quotesBySourceSymbol[instrument.sourceSymbol])
        }
    }

    private fun isValidBar(bar: DailyBar): Boolean =
        bar.open.isFinite() &&
            bar.high.isFinite() &&
            bar.low.isFinite() &&
            bar.close.isFinite() &&
            bar.high >= bar.low &&
            bar.high > 0.0 &&
            bar.low > 0.0
}
