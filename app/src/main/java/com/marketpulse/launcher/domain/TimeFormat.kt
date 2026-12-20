package com.marketpulse.launcher.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeFormat {
    private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")
    private val sessionFormatter = DateTimeFormatter.ofPattern("MMM d")
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

    fun clock(epochMillis: Long?): String =
        epochMillis?.let { clock(Instant.ofEpochMilli(it)) } ?: "—"

    fun clock(instant: Instant?): String =
        instant?.let { clockFormatter.withZone(ZoneId.systemDefault()).format(it) } ?: "—"

    fun dateTime(epochMillis: Long?): String =
        epochMillis?.let { dateTime(Instant.ofEpochMilli(it)) } ?: "—"

    fun dateTime(instant: Instant?): String =
        instant?.let { dateTimeFormatter.withZone(ZoneId.systemDefault()).format(it) } ?: "—"

    fun sessionDate(date: LocalDate): String = date.format(sessionFormatter) + " (UTC)"

    fun fullDate(date: LocalDate): String = date.format(fullDateFormatter)
}
