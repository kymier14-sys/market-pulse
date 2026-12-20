package com.marketpulse.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ScanCalculatorTest {
    private val instrument = Instrument("TEST", "TEST", AssetClass.FOREX, 5)
    private val sessionDate: LocalDate = LocalDate.of(2026, 12, 18)

    private fun bar(
        date: LocalDate,
        high: Double,
        low: Double,
        close: Double = (high + low) / 2.0,
        open: Double = low,
        isOpen: Boolean = false,
    ): DailyBar = DailyBar(
        openTime = date.atStartOfDay(ZoneOffset.UTC).toInstant(),
        open = open,
        high = high,
        low = low,
        close = close,
        isOpen = isOpen,
    )

    private fun quote(
        mid: Double,
        state: String = "open",
        dayDiff: Double? = 1.25,
    ): Quote = Quote(
        symbol = "TEST",
        mid = mid,
        marketState = state,
        stale = state != "open",
        dayDiffPercent = dayDiff,
        quoteTime = sessionDate.atTime(12, 0).toInstant(ZoneOffset.UTC),
    )

    private fun baselineBars(
        before: LocalDate,
        from: LocalDate = LocalDate.of(2026, 10, 1),
        high: Double = 110.0,
        low: Double = 108.0,
        close: Double = 109.0,
    ): List<DailyBar> {
        val bars = ArrayList<DailyBar>()
        var date = from
        while (date.isBefore(before)) {
            bars += bar(date, high, low, close)
            date = date.plusDays(1)
        }
        return bars
    }

    private fun dayOf(bar: DailyBar): LocalDate =
        bar.openTime.atZone(ZoneOffset.UTC).toLocalDate()

    private fun applyOverrides(
        base: List<DailyBar>,
        overrides: Map<LocalDate, DailyBar>,
    ): List<DailyBar> = base.map { overrides[dayOf(it)] ?: it }

    private fun evaluate(
        barsNewestFirst: List<DailyBar>,
        quote: Quote?,
    ): ScanOutcome = ScanCalculator.evaluate(instrument, barsNewestFirst, quote)

    private fun success(outcome: ScanOutcome): PairReport = when (outcome) {
        is ScanOutcome.Success -> outcome.report
        is ScanOutcome.Failure -> throw AssertionError("Expected Success, got Failure: ${outcome.failure.reason}")
    }

    @Test
    fun adrUsesPrior14BarsAndThreeTimesThresholdIsInclusive() {
        val previous = baselineBars(before = sessionDate)
        val atThreshold = bar(sessionDate, high = 114.0, low = 108.0, close = 110.4)
        val exact = success(evaluate((previous + atThreshold).reversed(), quote(110.3)))

        assertEquals(2.0, exact.adr14, 0.0)
        assertEquals(3.0, exact.rangeMultiple, 0.0)
        assertTrue(exact.qualifies)

        val justBelow = bar(sessionDate, high = 113.98, low = 108.0, close = 110.3)
        val below = success(evaluate((previous + justBelow).reversed(), quote(110.3)))
        assertEquals(2.99, below.rangeMultiple, 1e-9)
        assertFalse(below.qualifies)

        val hugeCurrent = bar(sessionDate, high = 130.0, low = 100.0, close = 110.3)
        val huge = success(evaluate((previous + hugeCurrent).reversed(), quote(110.3)))
        assertEquals(2.0, huge.adr14, 0.0)
        assertEquals(15.0, huge.rangeMultiple, 0.0)
        assertTrue(huge.qualifies)
    }

    @Test
    fun toleranceBoundaryIsInclusiveAtQuarterAdr() {
        val previous = baselineBars(before = sessionDate)
        val current = bar(sessionDate, high = 114.0, low = 108.0, close = 110.5)
        val bars = (previous + current).reversed()

        val atBoundary = success(evaluate(bars, quote(110.5)))
        assertTrue(atBoundary.qualifies)
        assertTrue(atBoundary.hits.any { it.kind == LevelKind.LAST_WEEK_HIGH })
        assertEquals(0.5, atBoundary.hits.first { it.kind == LevelKind.LAST_WEEK_HIGH }.distance, 1e-9)

        val justOutside = success(evaluate(bars, quote(110.51)))
        assertFalse(justOutside.qualifies)
        assertTrue(justOutside.hits.isEmpty())
        assertEquals(LevelKind.LAST_WEEK_HIGH, justOutside.nearestLevel.kind)
        assertEquals(0.51, justOutside.nearestLevel.distance, 1e-9)
    }

    @Test
    fun previousWeekUsesMondayToSundayUtc() {
        val currentDate = LocalDate.of(2026, 12, 16)
        val previous = applyOverrides(
            baselineBars(before = currentDate),
            mapOf(
                LocalDate.of(2026, 12, 6) to bar(LocalDate.of(2026, 12, 6), 130.0, 128.0),
                LocalDate.of(2026, 12, 7) to bar(LocalDate.of(2026, 12, 7), 120.0, 118.0),
                LocalDate.of(2026, 12, 13) to bar(LocalDate.of(2026, 12, 13), 121.0, 119.0),
                LocalDate.of(2026, 12, 14) to bar(LocalDate.of(2026, 12, 14), 125.0, 123.0),
                LocalDate.of(2026, 12, 15) to bar(LocalDate.of(2026, 12, 15), 126.0, 124.0),
            ),
        )
        val current = bar(currentDate, high = 112.0, low = 108.0, close = 110.3)
        val report = success(evaluate((previous + current).reversed(), quote(121.5, dayDiff = 0.0)))

        assertEquals(121.0, report.lastWeekHigh, 0.0)
        assertEquals(108.0, report.lastWeekLow, 0.0)
    }

    @Test
    fun previousMonthUsesCompletedCalendarMonthUtc() {
        val currentDate = LocalDate.of(2026, 12, 2)
        val previous = applyOverrides(
            baselineBars(before = currentDate),
            mapOf(
                LocalDate.of(2026, 10, 31) to bar(LocalDate.of(2026, 10, 31), 155.0, 153.0),
                LocalDate.of(2026, 11, 1) to bar(LocalDate.of(2026, 11, 1), 140.0, 138.0),
                LocalDate.of(2026, 11, 30) to bar(LocalDate.of(2026, 11, 30), 150.0, 148.0),
                LocalDate.of(2026, 12, 1) to bar(LocalDate.of(2026, 12, 1), 160.0, 158.0),
            ),
        )
        val current = bar(currentDate, high = 112.0, low = 108.0, close = 110.3)
        val report = success(evaluate((previous + current).reversed(), quote(110.3)))

        assertEquals(150.0, report.lastMonthHigh, 0.0)
        assertEquals(108.0, report.lastMonthLow, 0.0)
        assertEquals(110.0, report.lastWeekHigh, 0.0)
    }

    @Test
    fun barOrderDoesNotChangeResult() {
        val previous = baselineBars(before = sessionDate)
        val current = bar(sessionDate, high = 114.0, low = 108.0, close = 110.4)
        val ascending = previous + current
        val descending = ascending.reversed()

        val first = success(evaluate(ascending, quote(110.3)))
        val second = success(evaluate(descending, quote(110.3)))
        assertEquals(first, second)
    }

    @Test
    fun priceFallsBackToSessionCloseWhenQuoteIsMissing() {
        val previous = baselineBars(before = sessionDate)
        val current = bar(sessionDate, high = 114.0, low = 108.0, close = 110.1)
        val report = success(evaluate((previous + current).reversed(), quote = null))

        assertEquals(110.1, report.price, 0.0)
        assertFalse(report.priceFromQuote)
        assertEquals("unknown", report.marketState)
        assertTrue(report.qualifies)
        assertFalse(report.priceIsLive)
    }

    @Test
    fun closedMarketSessionIsStillScannedAndFlagged() {
        val previous = baselineBars(before = sessionDate)
        val current = bar(sessionDate, high = 114.0, low = 108.0, close = 110.3)
        val report = success(
            evaluate(
                (previous + current).reversed(),
                quote(110.3, state = "closed", dayDiff = null),
            ),
        )

        assertTrue(report.qualifies)
        assertTrue(report.isClosed)
        assertFalse(report.priceIsLive)
        assertEquals(null, report.dayDiffPercent)
    }

    @Test
    fun fewerThanFourteenPriorBarsFails() {
        val bars = (0 until 14).map { index ->
            bar(sessionDate.minusDays((13 - index).toLong()), 110.0, 108.0)
        }
        val outcome = evaluate(bars, quote(109.0))
        assertTrue(outcome is ScanOutcome.Failure)
        assertTrue((outcome as ScanOutcome.Failure).failure.reason.contains("Not enough daily history"))
    }

    @Test
    fun zeroAdrFails() {
        val previous = baselineBars(
            before = sessionDate,
            high = 110.0,
            low = 110.0,
            close = 110.0,
        )
        val current = bar(sessionDate, high = 114.0, low = 108.0, close = 110.3)
        val outcome = evaluate((previous + current).reversed(), quote(110.3))
        assertTrue(outcome is ScanOutcome.Failure)
        assertTrue((outcome as ScanOutcome.Failure).failure.reason.contains("ADR is zero"))
    }

    @Test
    fun multipleHighAndLowHitsAreRecorded() {
        val base = baselineBars(
            before = LocalDate.of(2026, 12, 4),
            high = 118.0,
            low = 109.6,
            close = 112.0,
        )
        val wide = { date: LocalDate -> bar(date, 112.9, 108.5) }
        val narrow = { date: LocalDate -> bar(date, 110.0, 109.6) }
        val overrides = LinkedHashMap<LocalDate, DailyBar>()
        listOf(4, 5, 6, 14, 15, 16, 17).forEach { day ->
            overrides[LocalDate.of(2026, 12, day)] = wide(LocalDate.of(2026, 12, day))
        }
        (7..13).forEach { day ->
            overrides[LocalDate.of(2026, 12, day)] = narrow(LocalDate.of(2026, 12, day))
        }
        val previous = (base + overrides.values).sortedBy { it.openTime }
        val current = bar(LocalDate.of(2026, 12, 18), high = 114.0, low = 106.8, close = 109.9)
        val report = success(evaluate((previous + current).reversed(), quote(109.9)))

        assertEquals(2.4, report.adr14, 1e-9)
        assertEquals(3.0, report.rangeMultiple, 1e-9)
        assertEquals(110.0, report.lastWeekHigh, 1e-9)
        assertEquals(109.6, report.lastWeekLow, 1e-9)
        assertEquals(
            setOf(LevelKind.LAST_WEEK_HIGH, LevelKind.LAST_WEEK_LOW, LevelKind.LAST_MONTH_LOW),
            report.hits.map { it.kind }.toSet(),
        )
        assertTrue(report.qualifies)
    }

    @Test
    fun watchlistHasFortyUniqueInstruments() {
        assertEquals(40, Watchlist.instruments.size)
        assertEquals(40, Watchlist.instruments.map { it.label }.toSet().size)
        assertEquals("USTEC", Watchlist.byLabel["NAS100"]?.sourceSymbol)
    }
}
