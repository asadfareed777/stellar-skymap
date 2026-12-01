package com.asadfareed.cobaltdusk.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val date = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US)

fun formatTime(instant: Instant): String = clock.format(instant.atZone(ZoneId.systemDefault()))

fun formatDate(instant: Instant): String = date.format(instant.atZone(ZoneId.systemDefault()))

fun formatOffset(minutes: Int): String {
    val sign = if (minutes >= 0) "+" else "−"
    val h = abs(minutes) / 60
    val m = abs(minutes) % 60
    return when {
        h == 0 -> "$sign${m}m"
        m == 0 -> "$sign${h}h"
        else -> "$sign${h}h ${m}m"
    }
}

private val points = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")

/** 16-point compass direction for an azimuth. */
fun compass(azimuth: Double): String = points[(((azimuth % 360) + 360) % 360 / 22.5 + 0.5).toInt() % 16]
