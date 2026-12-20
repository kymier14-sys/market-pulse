package com.marketpulse.launcher.data

import android.content.Context
import com.marketpulse.launcher.domain.AssetClass
import com.marketpulse.launcher.domain.Instrument
import com.marketpulse.launcher.domain.LevelHit
import com.marketpulse.launcher.domain.LevelKind
import com.marketpulse.launcher.domain.MarketSnapshot
import com.marketpulse.launcher.domain.PairFailure
import com.marketpulse.launcher.domain.PairReport
import com.marketpulse.launcher.domain.PressRelease
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

class SnapshotCache(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun load(): MarketSnapshot? {
        val raw = prefs.getString(KEY, null) ?: return null
        return runCatching { decode(raw) }.getOrNull()
    }

    fun save(snapshot: MarketSnapshot) {
        runCatching {
            prefs.edit().putString(KEY, encode(snapshot)).apply()
        }
    }

    companion object {
        private const val PREFERENCES = "market_pulse_cache"
        private const val KEY = "snapshot_v1"
        private const val VERSION = 1

        internal fun encode(snapshot: MarketSnapshot): String {
            val root = JSONObject()
            root.put("v", VERSION)
            root.put("pricesUpdatedAt", snapshot.pricesUpdatedAt)
            snapshot.releasesUpdatedAt?.let { root.put("releasesUpdatedAt", it) }

            root.put("reports", JSONArray().apply {
                snapshot.reports.forEach { put(reportToJson(it)) }
            })
            root.put("failures", JSONArray().apply {
                snapshot.failures.forEach { put(failureToJson(it)) }
            })
            root.put("releases", JSONArray().apply {
                snapshot.releases.forEach { put(releaseToJson(it)) }
            })
            root.put("warnings", JSONArray().apply {
                snapshot.warnings.forEach { put(it) }
            })
            return root.toString()
        }

        internal fun decode(raw: String): MarketSnapshot? {
            val root = JSONObject(raw)
            if (root.optInt("v", 0) != VERSION) return null

            val reports = ArrayList<PairReport>()
            root.optJSONArray("reports")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    reports += reportFromJson(item)
                }
            }
            val failures = ArrayList<PairFailure>()
            root.optJSONArray("failures")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    failureFromJson(item)?.let { failures += it }
                }
            }
            val releases = ArrayList<PressRelease>()
            root.optJSONArray("releases")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    releaseFromJson(item)?.let { releases += it }
                }
            }
            val warnings = ArrayList<String>()
            root.optJSONArray("warnings")?.let { array ->
                for (index in 0 until array.length()) {
                    val text = array.optString(index).trim()
                    if (text.isNotEmpty()) warnings += text
                }
            }

            return MarketSnapshot(
                pricesUpdatedAt = root.optLong("pricesUpdatedAt", 0L),
                releasesUpdatedAt = if (root.has("releasesUpdatedAt") && !root.isNull("releasesUpdatedAt")) {
                    root.optLong("releasesUpdatedAt")
                } else {
                    null
                },
                reports = reports,
                failures = failures,
                releases = releases,
                warnings = warnings,
            )
        }

        private fun instrumentToJson(instrument: Instrument): JSONObject = JSONObject().apply {
            put("label", instrument.label)
            put("sourceSymbol", instrument.sourceSymbol)
            put("assetClass", instrument.assetClass.name)
            put("decimals", instrument.decimals)
            instrument.note?.let { put("note", it) }
        }

        private fun instrumentFromJson(json: JSONObject): Instrument? {
            val label = json.optString("label").takeIf { it.isNotBlank() } ?: return null
            val assetClass = runCatching { AssetClass.valueOf(json.optString("assetClass")) }.getOrNull()
                ?: return null
            val note = if (json.has("note") && !json.isNull("note")) {
                json.optString("note").takeIf { it.isNotBlank() }
            } else {
                null
            }
            return Instrument(
                label = label,
                sourceSymbol = json.optString("sourceSymbol").ifBlank { label },
                assetClass = assetClass,
                decimals = json.optInt("decimals", 2),
                note = note,
            )
        }

        private fun levelHitToJson(hit: LevelHit): JSONObject = JSONObject().apply {
            put("kind", hit.kind.name)
            put("level", hit.level)
            put("distance", hit.distance)
        }

        private fun levelHitFromJson(json: JSONObject): LevelHit? {
            val kind = runCatching { LevelKind.valueOf(json.optString("kind")) }.getOrNull() ?: return null
            val level = json.optDouble("level", Double.NaN)
            val distance = json.optDouble("distance", Double.NaN)
            if (!level.isFinite() || !distance.isFinite()) return null
            return LevelHit(kind, level, distance)
        }

        private fun reportToJson(report: PairReport): JSONObject = JSONObject().apply {
            put("instrument", instrumentToJson(report.instrument))
            put("price", report.price)
            put("priceFromQuote", report.priceFromQuote)
            put("marketState", report.marketState)
            report.quoteTime?.let { put("quoteTime", it.toEpochMilli()) }
            put("quoteStale", report.quoteStale)
            report.dayDiffPercent?.let { put("dayDiffPercent", it) }
            put("sessionDate", report.sessionDate.toString())
            put("sessionHigh", report.sessionHigh)
            put("sessionLow", report.sessionLow)
            put("sessionClose", report.sessionClose)
            put("adr14", report.adr14)
            put("rangeMultiple", report.rangeMultiple)
            put("lastWeekHigh", report.lastWeekHigh)
            put("lastWeekLow", report.lastWeekLow)
            put("lastMonthHigh", report.lastMonthHigh)
            put("lastMonthLow", report.lastMonthLow)
            put("hits", JSONArray().apply { report.hits.forEach { put(levelHitToJson(it)) } })
            put("nearestLevel", levelHitToJson(report.nearestLevel))
            put("qualifies", report.qualifies)
        }

        private fun reportFromJson(json: JSONObject): PairReport {
            val instrument = instrumentFromJson(json.getJSONObject("instrument"))
                ?: error("Missing cached instrument")
            val hits = ArrayList<LevelHit>()
            json.optJSONArray("hits")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    levelHitFromJson(item)?.let { hits += it }
                }
            }
            val nearest = levelHitFromJson(json.getJSONObject("nearestLevel"))
                ?: hits.minByOrNull { it.distance }
                ?: LevelHit(LevelKind.LAST_WEEK_HIGH, 0.0, Double.MAX_VALUE)
            return PairReport(
                instrument = instrument,
                price = json.getDouble("price"),
                priceFromQuote = json.optBoolean("priceFromQuote", false),
                marketState = json.optString("marketState", "unknown"),
                quoteTime = epochMillis(json, "quoteTime")?.let(Instant::ofEpochMilli),
                quoteStale = json.optBoolean("quoteStale", false),
                dayDiffPercent = if (json.has("dayDiffPercent") && !json.isNull("dayDiffPercent")) {
                    json.optDouble("dayDiffPercent")
                } else {
                    null
                },
                sessionDate = LocalDate.parse(json.getString("sessionDate")),
                sessionHigh = json.getDouble("sessionHigh"),
                sessionLow = json.getDouble("sessionLow"),
                sessionClose = json.getDouble("sessionClose"),
                adr14 = json.getDouble("adr14"),
                rangeMultiple = json.getDouble("rangeMultiple"),
                lastWeekHigh = json.getDouble("lastWeekHigh"),
                lastWeekLow = json.getDouble("lastWeekLow"),
                lastMonthHigh = json.getDouble("lastMonthHigh"),
                lastMonthLow = json.getDouble("lastMonthLow"),
                hits = hits,
                nearestLevel = nearest,
                qualifies = json.optBoolean("qualifies", false),
            )
        }

        private fun failureToJson(failure: PairFailure): JSONObject = JSONObject().apply {
            put("instrument", instrumentToJson(failure.instrument))
            put("reason", failure.reason)
        }

        private fun failureFromJson(json: JSONObject): PairFailure? {
            val instrument = instrumentFromJson(json.optJSONObject("instrument") ?: return null) ?: return null
            return PairFailure(instrument, json.optString("reason", "No data"))
        }

        private fun releaseToJson(release: PressRelease): JSONObject = JSONObject().apply {
            put("id", release.id)
            put("title", release.title)
            put("summary", release.summary)
            if (release.company != null) put("company", release.company) else put("company", JSONObject.NULL)
            put("tickers", JSONArray().apply { release.tickers.forEach { put(it) } })
            if (release.url != null) put("url", release.url) else put("url", JSONObject.NULL)
            release.publishedAt?.let { put("publishedAt", it.toEpochMilli()) }
        }

        private fun releaseFromJson(json: JSONObject): PressRelease? {
            val id = json.optString("id").takeIf { it.isNotBlank() } ?: return null
            val title = json.optString("title").takeIf { it.isNotBlank() } ?: return null
            val tickers = ArrayList<String>()
            json.optJSONArray("tickers")?.let { array ->
                for (index in 0 until array.length()) {
                    val ticker = array.optString(index).trim()
                    if (ticker.isNotBlank()) tickers += ticker
                }
            }
            return PressRelease(
                id = id,
                title = title,
                summary = json.optString("summary"),
                company = if (json.has("company") && !json.isNull("company")) json.optString("company") else null,
                tickers = tickers,
                url = if (json.has("url") && !json.isNull("url")) json.optString("url").takeIf { it.startsWith("http") } else null,
                publishedAt = epochMillis(json, "publishedAt")?.let(Instant::ofEpochMilli),
            )
        }

        private fun epochMillis(json: JSONObject, key: String): Long? {
            if (!json.has(key) || json.isNull(key)) return null
            val sentinel = Long.MIN_VALUE
            val value = json.optLong(key, sentinel)
            return value.takeIf { it != sentinel }
        }
    }
}
