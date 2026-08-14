package com.mizwala.core

import com.mizwala.core.astro.SolarEvents
import com.mizwala.core.model.GeoLocation
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Cross-check of the NOAA equations in [com.mizwala.core.astro.SolarMath] against PyEphem,
 * an independent implementation built on the VSOP87 planetary theory.
 *
 * The expected values below were produced with:
 *
 * ```python
 * o = ephem.Observer(); o.lat, o.lon = str(lat), str(lon)
 * o.elevation = 0; o.pressure = 0; o.horizon = '-0:34'   # standard refraction allowance
 * o.previous_rising(ephem.Sun(), use_center=False)       # upper limb on the horizon
 * ```
 *
 * Agreement is within a few seconds everywhere, including Reykjavik in June where the Sun
 * skims the horizon and small errors are most visible.
 */
class SolarReferenceTest {

    private data class Reference(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val zone: String,
        val year: Int,
        val month: Int,
        val day: Int,
        val sunrise: String,
        val sunset: String,
    )

    private val references = listOf(
        Reference("Makkah", 21.4225, 39.8262, "Asia/Riyadh", 2025, 3, 20, "06:24:43", "18:31:45"),
        Reference("Makkah", 21.4225, 39.8262, "Asia/Riyadh", 2025, 6, 21, "05:39:21", "19:05:41"),
        Reference("Makkah", 21.4225, 39.8262, "Asia/Riyadh", 2025, 12, 21, "06:53:55", "17:43:43"),
        Reference("Riyadh", 24.7136, 46.6753, "Asia/Riyadh", 2025, 3, 20, "05:57:17", "18:04:28"),
        Reference("Riyadh", 24.7136, 46.6753, "Asia/Riyadh", 2025, 6, 21, "05:04:58", "18:45:16"),
        Reference("Riyadh", 24.7136, 46.6753, "Asia/Riyadh", 2025, 12, 21, "06:33:15", "17:09:34"),
        Reference("Cairo", 30.0444, 31.2357, "Africa/Cairo", 2025, 3, 20, "05:58:51", "18:06:28"),
        Reference("Cairo", 30.0444, 31.2357, "Africa/Cairo", 2025, 6, 21, "05:54:25", "19:59:21"),
        Reference("Cairo", 30.0444, 31.2357, "Africa/Cairo", 2025, 12, 21, "06:46:50", "16:59:33"),
        Reference("London", 51.5074, -0.1278, "Europe/London", 2025, 3, 20, "06:02:50", "18:13:54"),
        Reference("London", 51.5074, -0.1278, "Europe/London", 2025, 6, 21, "04:43:10", "21:21:33"),
        Reference("London", 51.5074, -0.1278, "Europe/London", 2025, 12, 21, "08:03:50", "15:53:32"),
        Reference("Sydney", -33.8688, 151.2093, "Australia/Sydney", 2025, 3, 20, "06:58:08", "19:06:37"),
        Reference("Sydney", -33.8688, 151.2093, "Australia/Sydney", 2025, 6, 21, "07:00:01", "16:53:49"),
        Reference("Sydney", -33.8688, 151.2093, "Australia/Sydney", 2025, 12, 21, "05:40:44", "20:05:32"),
        Reference("Reykjavik", 64.1466, -21.9426, "Atlantic/Reykjavik", 2025, 3, 20, "07:27:46", "19:44:07"),
        Reference("Reykjavik", 64.1466, -21.9426, "Atlantic/Reykjavik", 2025, 6, 21, "02:55:20", "00:03:51"),
        Reference("Reykjavik", 64.1466, -21.9426, "Atlantic/Reykjavik", 2025, 12, 21, "11:22:25", "15:29:32"),
        Reference("Kampala", 0.3476, 32.5825, "Africa/Kampala", 2025, 3, 20, "06:53:48", "19:00:18"),
        Reference("Kampala", 0.3476, 32.5825, "Africa/Kampala", 2025, 6, 21, "06:47:14", "18:55:46"),
        Reference("Kampala", 0.3476, 32.5825, "Africa/Kampala", 2025, 12, 21, "06:44:38", "18:50:58"),
        Reference("LosAngeles", 34.0522, -118.2437, "America/Los_Angeles", 2025, 3, 20, "06:56:04", "19:04:56"),
        Reference("LosAngeles", 34.0522, -118.2437, "America/Los_Angeles", 2025, 6, 21, "05:42:07", "20:07:40"),
        Reference("LosAngeles", 34.0522, -118.2437, "America/Los_Angeles", 2025, 12, 21, "06:54:47", "16:47:51"),
    )

    @Test
    fun `sunrise and sunset match an independent ephemeris within half a minute`() {
        val failures = mutableListOf<String>()
        var worstSeconds = 0.0

        references.forEach { reference ->
            val location = GeoLocation(
                reference.latitude,
                reference.longitude,
                0.0,
                reference.zone,
                reference.name,
                reference.name,
            )
            val events = SolarEvents(location)
            val noon = ZonedDateTime.of(
                LocalDate.of(reference.year, reference.month, reference.day),
                LocalTime.NOON,
                ZoneId.of(reference.zone),
            ).toInstant().toEpochMilli()
            val transit = events.nearestTransit(noon)

            val sunrise = assertNotNull(events.sunriseBefore(transit), "${reference.name}: no sunrise")
            val sunset = assertNotNull(events.sunsetAfter(transit), "${reference.name}: no sunset")

            listOf(
                "sunrise" to (sunrise to reference.sunrise),
                "sunset" to (sunset to reference.sunset),
            ).forEach { (label, pair) ->
                val (actualMillis, expectedText) = pair
                val actual = Instant.ofEpochMilli(actualMillis).atZone(ZoneId.of(reference.zone)).toLocalTime()
                val expected = LocalTime.parse(expectedText)
                val offSeconds = abs(actual.toSecondOfDay() - expected.toSecondOfDay()).toDouble()
                worstSeconds = maxOf(worstSeconds, offSeconds)
                if (offSeconds > TOLERANCE_SECONDS) {
                    failures += "${reference.name} ${reference.year}-${reference.month}-${reference.day} " +
                        "$label: expected $expected, got $actual (off by ${offSeconds.toInt()}s)"
                }
            }
        }

        assertTrue(failures.isEmpty(), "diverged from PyEphem:\n" + failures.joinToString("\n"))
        println("worst disagreement with PyEphem: ${worstSeconds.toInt()} s over ${references.size} cases")
    }

    private companion object {
        const val TOLERANCE_SECONDS = 30.0
    }
}
