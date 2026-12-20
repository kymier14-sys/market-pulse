package com.marketpulse.launcher.data

import com.marketpulse.launcher.domain.PressRelease
import org.json.JSONObject
import java.net.URLEncoder

class PressReleaseClient(private val baseUrl: String = "https://pressreleasefeed.org") {

    fun fetchReleases(limit: Int = 20): List<PressRelease> {
        val query = listOf(
            "companies" to "listed",
            "topic" to "finance",
            "language" to "en",
            "exclude" to EXCLUDE_TERMS,
            "per_page" to "50",
        ).joinToString("&") { (key, value) -> "$key=${encode(value)}" }

        val root = JSONObject(Http.get("$baseUrl/api/v1/releases?$query"))
        val array = root.optJSONArray("data") ?: return emptyList()
        val seenIds = HashSet<String>()
        val releases = ArrayList<PressRelease>()

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id").trim()
            val title = item.optString("title").trim()
            val summary = item.optString("summary").trim()
            if (id.isBlank() || title.isBlank() || !seenIds.add(id)) continue
            if (isNoise(title, summary)) continue

            val tickersArray = item.optJSONArray("tickers")
            val tickers = if (tickersArray == null) {
                emptyList()
            } else {
                (0 until tickersArray.length()).mapNotNull { tickerIndex ->
                    tickersArray.optString(tickerIndex).trim().takeIf { it.isNotBlank() }
                }
            }
            val url = item.optString("url").takeIf { it.startsWith("http") }
                ?: item.optString("page_url").takeIf { it.startsWith("http") }
            val publishedAt = BiquoteClient.parseInstant(item.optString("published_at"))
            val company = item.optString("company")
                .substringBefore("Featured Image:")
                .trim()
                .trimEnd(',', '-', ' ')
                .takeIf { it.isNotBlank() }

            releases += PressRelease(
                id = id,
                title = title,
                summary = summary,
                company = company,
                tickers = tickers,
                url = url,
                publishedAt = publishedAt,
            )
            if (releases.size >= limit) break
        }
        return releases
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    companion object {
        // The API splits terms on spaces and commas and accepts at most 10 terms.
        private const val EXCLUDE_TERMS =
            "class,action,investor,counsel,deadline,lawsuit,rosen,alert"

        private val NOISE_TERMS = listOf(
            "class action",
            "investor counsel",
            "shareholder alert",
            "shareholders alert",
            "securities fraud",
            "encourages investors",
            "reminds investors",
            "investors to secure counsel",
            "law firm",
            "lawsuit",
            "fiduciary duty",
            "investigation",
            "merger investigation",
            "rosen",
            "bronstein",
            "pomerantz",
            "glancy",
            "levi & korsinsky",
            "faruqi",
            "block & leviton",
        )

        internal fun isNoise(title: String, summary: String): Boolean {
            val text = "$title $summary".lowercase()
            return NOISE_TERMS.any { text.contains(it) }
        }
    }
}
