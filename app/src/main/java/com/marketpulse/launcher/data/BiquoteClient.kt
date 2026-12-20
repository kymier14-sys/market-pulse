package com.marketpulse.launcher.data

import com.marketpulse.launcher.domain.DailyBar
import com.marketpulse.launcher.domain.Quote
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant

class BiquoteClient(private val baseUrl: String = "https://biquote.io") {

    fun fetchDailyBars(symbol: String): List<DailyBar> {
        val encoded = URLEncoder.encode(symbol, Charsets.UTF_8.name())
        val root = JSONObject(Http.get("$baseUrl/api/$encoded/ohlc?interval=1d&limit=90"))
        val array = root.optJSONArray("bars") ?: throw IOException("No bars returned for $symbol")
        val bars = ArrayList<DailyBar>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val openTime = parseInstant(item.optString("openTime")) ?: continue
            val open = item.optDouble("open", Double.NaN)
            val high = item.optDouble("high", Double.NaN)
            val low = item.optDouble("low", Double.NaN)
            val close = item.optDouble("close", Double.NaN)
            if (!open.isFinite() || !high.isFinite() || !low.isFinite() || !close.isFinite()) {
                continue
            }
            bars += DailyBar(
                openTime = openTime,
                open = open,
                high = high,
                low = low,
                close = close,
                isOpen = item.optBoolean("isOpen", false),
            )
        }
        if (bars.isEmpty()) throw IOException("No usable daily bars for $symbol")
        return bars
    }

    fun fetchQuotes(symbols: List<String>): Map<String, Quote> {
        val query = symbols.joinToString("&") {
            "symbols=" + URLEncoder.encode(it, Charsets.UTF_8.name())
        }
        val root = JSONObject(Http.get("$baseUrl/api/latest?$query"))
        val quotes = LinkedHashMap<String, Quote>()
        for (symbol in symbols) {
            val item = root.optJSONObject(symbol) ?: continue
            val mid = item.optDouble("mid", Double.NaN)
            if (!mid.isFinite() || mid <= 0.0) continue
            val dayDiff = item.optDouble("dayDiffPercent", Double.NaN)
            val timeText = item.optString("lastQuoteAt").ifBlank { item.optString("timestamp") }
            quotes[symbol] = Quote(
                symbol = symbol,
                mid = mid,
                marketState = item.optString("marketState").ifBlank { "unknown" },
                stale = item.optBoolean("stale", false),
                dayDiffPercent = dayDiff.takeIf { it.isFinite() },
                quoteTime = parseInstant(timeText),
            )
        }
        return quotes
    }

    companion object {
        fun parseInstant(text: String?): Instant? {
            if (text.isNullOrBlank()) return null
            return runCatching { Instant.parse(text) }.getOrNull()
        }
    }
}
