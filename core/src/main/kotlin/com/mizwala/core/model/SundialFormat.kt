package com.mizwala.core.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Small, locale-aware helpers shared by the UI, the notifications and the tests. */
object SundialFormat {

    fun zonedTime(epochMillis: Long, zoneId: String): ZonedDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(zoneId))

    /** "6:04 ص" style clock time. */
    fun clock(epochMillis: Long, zoneId: String, locale: Locale = Locale("ar")): String =
        DateTimeFormatter.ofPattern("h:mm a", locale).format(zonedTime(epochMillis, zoneId))

    /** "6:04:12" style clock time, used where seconds matter. */
    fun clockWithSeconds(epochMillis: Long, zoneId: String, locale: Locale = Locale("ar")): String =
        DateTimeFormatter.ofPattern("h:mm:ss a", locale).format(zonedTime(epochMillis, zoneId))

    /** "١ س ١١ د" / "1 h 11 m" style duration, dropping empty leading units. */
    fun duration(millis: Long, locale: Locale = Locale("ar")): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val arabic = locale.language == "ar"
        return when {
            hours > 0 && arabic -> "$hours س $minutes د"
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 && arabic -> "$minutes د $seconds ث"
            minutes > 0 -> "${minutes}m ${seconds}s"
            arabic -> "$seconds ث"
            else -> "${seconds}s"
        }
    }

    /** "٦٦ دقيقة" - the length of one seasonal hour, rounded to the nearest minute. */
    fun minutes(millis: Long, locale: Locale = Locale("ar")): String {
        val value = Math.round(millis / 60_000.0)
        return if (locale.language == "ar") "$value دقيقة" else "$value min"
    }
}
