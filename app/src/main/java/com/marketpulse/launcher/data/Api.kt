package com.marketpulse.launcher.data

import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

class ApiException(
    val statusCode: Int,
    val retryAfter: String?,
    message: String,
) : IOException(message) {
    val friendly: String
        get() = when (statusCode) {
            429 -> "Rate limit reached. Try again in ${retryAfter ?: "a minute"}."
            503 -> "The data service is unavailable. Try again shortly."
            else -> "The data service returned HTTP $statusCode."
        }
}

fun Throwable.friendlyMessage(): String = when (this) {
    is ApiException -> friendly
    is UnknownHostException, is ConnectException, is SocketTimeoutException ->
        "No connection to the data service."
    else -> message?.takeIf { it.isNotBlank() } ?: "Unknown network error."
}

internal object Http {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36 MarketPulse/1.0"

    fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val retryAfter = connection.getHeaderField("Retry-After")
                val message = runCatching {
                    val json = JSONObject(body)
                    json.optString("message").ifBlank { json.optString("error") }
                }.getOrDefault("")
                throw ApiException(code, retryAfter, message.ifBlank { "HTTP $code" })
            }
            return body
        } finally {
            connection.disconnect()
        }
    }
}
