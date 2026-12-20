package com.marketpulse.launcher.ui

import com.marketpulse.launcher.domain.TimeFormat
import java.util.Locale

fun formatPrice(value: Double, decimals: Int): String =
    String.format(Locale.US, "%,.${decimals}f", value)

fun formatMultiple(value: Double): String =
    String.format(Locale.US, "%.1f", value)

fun formatDayPercent(value: Double?): String? =
    value?.let { String.format(Locale.US, "%+.2f%%", it) }

fun formatAdrDistance(distance: Double, adr: Double): String =
    if (adr > 0.0) String.format(Locale.US, "%.2f ADR", distance / adr) else "—"

fun formatReleaseTime(epochMillis: Long?): String = TimeFormat.dateTime(epochMillis)
