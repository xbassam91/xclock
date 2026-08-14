package com.mizwala.core

import com.mizwala.core.astro.SolarEvents
import com.mizwala.core.astro.SolarMath
import com.mizwala.core.model.GeoLocation
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The astronomy is checked against published sunrise/sunset times. A two-minute tolerance
 * covers the difference between the NOAA equations used here and the fuller VSOP-based
 * tables those sites publish, which is far finer than anyone can read off a sundial.
 */
class SolarEventsTest {

    private fun noonUtc(zone: String, year: Int, month: Int, day: Int): Long =
        ZonedDateTime.of(LocalDate.of(year, month, day), LocalTime.NOON, ZoneId.of(zone))
            .toInstant().toEpochMilli()

    private fun localTime(epochMillis: Long, zone: String): LocalTime =
        java.time.Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(zone)).toLocalTime()

    private fun assertNear(expected: LocalTime, actual: LocalTime, toleranceMinutes: Long, label: String) {
        val diff = abs(expected.toSecondOfDay() - actual.toSecondOfDay()) / 60.0
        assertTrue(
            diff <= toleranceMinutes,
            "$label: expected ~$expected but was $actual (off by ${"%.1f".format(diff)} min)",
        )
    }

    @Test
    fun `sunrise and sunset in Makkah at the June solstice`() {
        val events = SolarEvents(GeoLocation.MAKKAH.copy(elevationMeters = 0.0))
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 6, 21))

        val sunrise = assertNotNull(events.sunriseBefore(transit))
        val sunset = assertNotNull(events.sunsetAfter(transit))

        assertNear(LocalTime.of(5, 39), localTime(sunrise, "Asia/Riyadh"), 2, "Makkah sunrise")
        assertNear(LocalTime.of(19, 6), localTime(sunset, "Asia/Riyadh"), 2, "Makkah sunset")
    }

    @Test
    fun `sunrise and sunset in Riyadh at the December solstice`() {
        val events = SolarEvents(GeoLocation.RIYADH.copy(elevationMeters = 0.0))
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 12, 21))

        val sunrise = assertNotNull(events.sunriseBefore(transit))
        val sunset = assertNotNull(events.sunsetAfter(transit))

        assertNear(LocalTime.of(6, 33), localTime(sunrise, "Asia/Riyadh"), 2, "Riyadh sunrise")
        assertNear(LocalTime.of(17, 10), localTime(sunset, "Asia/Riyadh"), 2, "Riyadh sunset")
    }

    @Test
    fun `sunrise and sunset in London at the equinox`() {
        val events = SolarEvents(GeoLocation(51.5074, -0.1278, 0.0, "Europe/London", "لندن", "London"))
        val transit = events.nearestTransit(noonUtc("Europe/London", 2025, 3, 20))

        val sunrise = assertNotNull(events.sunriseBefore(transit))
        val sunset = assertNotNull(events.sunsetAfter(transit))

        assertNear(LocalTime.of(6, 2), localTime(sunrise, "Europe/London"), 2, "London sunrise")
        assertNear(LocalTime.of(18, 14), localTime(sunset, "Europe/London"), 2, "London sunset")
    }

    @Test
    fun `solar noon sits halfway between sunrise and sunset`() {
        val events = SolarEvents(GeoLocation.RIYADH)
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 9, 10))
        val sunrise = assertNotNull(events.sunriseBefore(transit))
        val sunset = assertNotNull(events.sunsetAfter(transit))

        val midpoint = (sunrise + sunset) / 2
        // The Sun's declination drifts during the day, so the midpoint is close to but not
        // exactly the transit; a minute of slack is the physical reality, not slop.
        assertTrue(
            SolarEvents.minutesBetween(midpoint, transit) < 1.0,
            "transit should sit within a minute of the sunrise/sunset midpoint",
        )
    }

    @Test
    fun `nadir falls roughly twelve hours after the transit`() {
        val events = SolarEvents(GeoLocation.RIYADH)
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 5, 5))
        val nadir = events.nadirAfter(transit)
        val hours = (nadir - transit) / 3_600_000.0
        assertTrue(hours in 11.9..12.1, "nadir was $hours hours after the transit")
    }

    @Test
    fun `the shadow rule lands between noon and sunset`() {
        val events = SolarEvents(GeoLocation.RIYADH)
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 6, 21))
        val sunset = assertNotNull(events.sunsetAfter(transit))
        val asr = assertNotNull(events.shadowRuleTime(transit, sunset, shadowFactor = 1.0))

        assertTrue(asr > transit && asr < sunset, "asr must fall inside the afternoon")
        // Riyadh, 21 June: the shadow reaches the object's own length at 15:16 local.
        assertNear(LocalTime.of(15, 16), localTime(asr, "Asia/Riyadh"), 2, "Riyadh asr")
    }

    @Test
    fun `the Hanafi shadow rule comes later than the standard one`() {
        val events = SolarEvents(GeoLocation.RIYADH)
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 6, 21))
        val sunset = assertNotNull(events.sunsetAfter(transit))

        val standard = assertNotNull(events.shadowRuleTime(transit, sunset, 1.0))
        val hanafi = assertNotNull(events.shadowRuleTime(transit, sunset, 2.0))
        assertTrue(hanafi > standard, "a longer shadow must be reached later in the day")
    }

    @Test
    fun `polar night is detected north of the arctic circle`() {
        val tromso = GeoLocation(69.6496, 18.9560, 0.0, "Europe/Oslo", "ترومسو", "Tromso")
        val events = SolarEvents(tromso)

        val december = events.nearestTransit(noonUtc("Europe/Oslo", 2025, 12, 21))
        assertTrue(events.isPolarNight(december), "the Sun should never rise in Tromso in December")

        val june = events.nearestTransit(noonUtc("Europe/Oslo", 2025, 6, 21))
        assertTrue(events.isPolarDay(june), "the Sun should never set in Tromso in June")
    }

    @Test
    fun `the hour angle is zero at the transit`() {
        val events = SolarEvents(GeoLocation.MAKKAH)
        val transit = events.nearestTransit(noonUtc("Asia/Riyadh", 2025, 4, 12))
        val coords = SolarMath.solarCoordinatesAt(transit)
        val hourAngle = SolarMath.hourAngleDeg(transit, GeoLocation.MAKKAH.longitudeDeg, coords.equationOfTimeMinutes)
        assertTrue(abs(hourAngle) < 0.01, "hour angle at transit was $hourAngle degrees")
    }

    @Test
    fun `nearest transit never drifts more than half a day away`() {
        val events = SolarEvents(GeoLocation(-33.8688, 151.2093, 0.0, "Australia/Sydney", "سيدني", "Sydney"))
        var probe = noonUtc("Australia/Sydney", 2025, 1, 1)
        repeat(48) {
            val transit = events.nearestTransit(probe)
            assertTrue(
                abs(transit - probe) <= 12 * 3_600_000L,
                "transit drifted more than 12 hours from the probe",
            )
            probe += 7 * 3_600_000L
        }
    }

    @Test
    fun `elevation makes the Sun rise earlier`() {
        val seaLevel = SolarEvents(GeoLocation.MAKKAH.copy(elevationMeters = 0.0))
        val mountain = SolarEvents(GeoLocation.MAKKAH.copy(elevationMeters = 2000.0))
        val transit = seaLevel.nearestTransit(noonUtc("Asia/Riyadh", 2025, 6, 21))

        val low = assertNotNull(seaLevel.sunriseBefore(transit))
        val high = assertNotNull(mountain.sunriseBefore(transit))
        assertTrue(high < low, "a higher observer sees the Sun sooner")
        assertEquals(true, SolarEvents.minutesBetween(low, high) in 4.0..12.0)
    }
}
