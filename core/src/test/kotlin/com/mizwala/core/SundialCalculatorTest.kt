package com.mizwala.core

import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.CycleQuality
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.Half
import com.mizwala.core.model.ShadowRule
import com.mizwala.core.model.SundialConfig
import com.mizwala.core.model.SundialPeriod
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SundialCalculatorTest {

    private fun instant(zone: String, year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        ZonedDateTime.of(LocalDate.of(year, month, day), LocalTime.of(hour, minute), ZoneId.of(zone))
            .toInstant().toEpochMilli()

    private val riyadh = SundialCalculator(GeoLocation.RIYADH)

    @Test
    fun `a cycle has twenty four segments that tile without gaps`() {
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 14))

        assertEquals(24, cycle.segments.size)
        assertEquals(cycle.sunriseMillis, cycle.segments.first().startMillis)
        assertEquals(cycle.nextSunriseMillis, cycle.segments.last().endMillis)
        cycle.segments.zipWithNext { previous, next ->
            assertEquals(previous.endMillis, next.startMillis, "segments must be contiguous")
        }
        cycle.segments.forEach {
            assertTrue(it.durationMillis > 0, "${it.period.nameAr} had a non-positive duration")
        }
    }

    @Test
    fun `the twelve daylight parts end exactly at sunset`() {
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 3, 15, 9))
        val daylight = cycle.segments.filter { it.period.half == Half.DAY }

        assertEquals(12, daylight.size)
        assertEquals(cycle.sunriseMillis, daylight.first().startMillis)
        assertEquals(cycle.sunsetMillis, daylight.last().endMillis)
        assertEquals(cycle.sunsetMillis, cycle.segmentOf(SundialPeriod.SHAFAQ).startMillis)
    }

    @Test
    fun `daylight parts run long in summer and short in winter`() {
        val summer = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val winter = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 12, 21, 12))

        val summerDayHour = summer.dayHourMillis / 60_000.0
        val winterDayHour = winter.dayHourMillis / 60_000.0

        assertTrue(summerDayHour > 65, "a Riyadh summer daylight hour should exceed 65 min, was $summerDayHour")
        assertTrue(winterDayHour < 55, "a Riyadh winter daylight hour should fall below 55 min, was $winterDayHour")
        assertTrue(summer.nightHourMillis < summer.dayHourMillis, "summer nights must be the short half")
        assertTrue(winter.nightHourMillis > winter.dayHourMillis, "winter nights must be the long half")
    }

    @Test
    fun `a day part plus a night part always makes two standard hours`() {
        // The full cycle is one rotation, so the average day part and night part must add up
        // to 120 minutes whatever the season - a useful invariant of the whole model.
        listOf(1, 3, 6, 9, 12).forEach { month ->
            val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, month, 15, 12))
            val total = (cycle.dayHourMillis + cycle.nightHourMillis) / 60_000.0
            assertTrue(abs(total - 120.0) < 1.0, "month $month: day+night hour was $total min")
        }
    }

    @Test
    fun `the parts inside a half are not all the same length`() {
        // This is the point of the whole app: الظهيرة and العصر are pinned to the Sun, so the
        // parts around them stretch differently from each other.
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val daylight = cycle.segments.filter { it.period.isDay }.map { it.durationMinutes }

        val spread = daylight.max() - daylight.min()
        assertTrue(spread > 5.0, "daylight parts differed by only $spread minutes; they should not be uniform")
    }

    @Test
    fun `named periods land on their solar events`() {
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))

        assertEquals(cycle.solarNoonMillis, cycle.segmentOf(SundialPeriod.DHAHEERAH).startMillis)
        assertEquals(cycle.solarMidnightMillis, cycle.segmentOf(SundialPeriod.ZILLAH).startMillis)
        assertEquals(cycle.sunriseMillis, cycle.segmentOf(SundialPeriod.SHUROOQ).startMillis)
        assertEquals(cycle.sunsetMillis, cycle.segmentOf(SundialPeriod.GHUROOB).endMillis)
        assertEquals(cycle.nextSunriseMillis, cycle.segmentOf(SundialPeriod.SABAH).endMillis)
    }

    @Test
    fun `the shadow rule opens al-asr`() {
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val asrStart = cycle.segmentOf(SundialPeriod.ASR).startMillis
        val local = java.time.Instant.ofEpochMilli(asrStart).atZone(ZoneId.of("Asia/Riyadh")).toLocalTime()

        assertTrue(local.hour == 15, "asr should open in the 15:00 hour on 21 June in Riyadh, was $local")
        assertTrue(asrStart > cycle.solarNoonMillis, "asr comes after noon")
    }

    @Test
    fun `the Hanafi rule shifts al-asr later and shortens the afternoon parts`() {
        val hanafi = SundialCalculator(GeoLocation.RIYADH, SundialConfig(shadowRule = ShadowRule.HANAFI))
        val moment = instant("Asia/Riyadh", 2025, 6, 21, 12)

        val standardAsr = riyadh.cycleAt(moment).segmentOf(SundialPeriod.ASR).startMillis
        val hanafiAsr = hanafi.cycleAt(moment).segmentOf(SundialPeriod.ASR).startMillis
        assertTrue(hanafiAsr > standardAsr, "the Hanafi asr must come later")

        // Both still end at the same sunset, so the later start compresses what follows.
        assertTrue(
            hanafi.cycleAt(moment).segmentOf(SundialPeriod.QASR).durationMillis <
                riyadh.cycleAt(moment).segmentOf(SundialPeriod.QASR).durationMillis,
        )
    }

    @Test
    fun `the night runs from sunset to the following sunrise`() {
        val cycle = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 10, 5, 22))
        val night = cycle.segments.filter { it.period.half == Half.NIGHT }

        assertEquals(12, night.size)
        assertEquals(cycle.sunsetMillis, night.first().startMillis)
        assertEquals(cycle.nextSunriseMillis, night.last().endMillis)
    }

    @Test
    fun `the current period is reported correctly through a whole cycle`() {
        var probe = instant("Asia/Riyadh", 2025, 6, 21, 5)
        val end = instant("Asia/Riyadh", 2025, 6, 22, 5)
        var seen = mutableSetOf<SundialPeriod>()

        while (probe < end) {
            val now = riyadh.nowAt(probe)
            assertTrue(probe in now.current, "${now.period.nameAr} did not contain the probe")
            assertTrue(now.progress in 0f..1f)
            assertTrue(now.remainingMillis >= 0)
            seen += now.period
            probe += 10 * 60_000L
        }
        assertEquals(24, seen.size, "a full cycle should pass through all 24 named periods")
    }

    @Test
    fun `consecutive cycles tile without a gap`() {
        val first = riyadh.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val second = riyadh.cycleAt(first.endMillis + 60_000L)
        assertEquals(first.endMillis, second.startMillis, "the next cycle must start where this one ends")
    }

    @Test
    fun `sunrise and sunset are the same instant seen from both cycles`() {
        val evening = riyadh.nowAt(instant("Asia/Riyadh", 2025, 6, 21, 23))
        val morning = riyadh.nowAt(instant("Asia/Riyadh", 2025, 6, 22, 2))
        assertEquals(evening.cycle.startMillis, morning.cycle.startMillis, "a night belongs to one cycle only")
    }

    @Test
    fun `quality is normal in the tropics and polar at the arctic circle`() {
        assertEquals(
            CycleQuality.NORMAL,
            SundialCalculator(GeoLocation.MAKKAH).cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12)).quality,
        )

        val tromso = GeoLocation(69.6496, 18.9560, 0.0, "Europe/Oslo", "ترومسو", "Tromso")
        val polar = SundialCalculator(tromso).cycleAt(instant("Europe/Oslo", 2025, 6, 21, 12))
        assertEquals(CycleQuality.POLAR_DAY, polar.quality)
        assertEquals(24, polar.segments.size)
    }

    @Test
    fun `short northern summer nights still produce twelve ordered night parts`() {
        // Stockholm in June never gets astronomically dark, so several twilight anchors are
        // missing. The model must degrade to even spacing instead of collapsing.
        val stockholm = SundialCalculator(GeoLocation(59.3293, 18.0686, 0.0, "Europe/Stockholm", "ستوكهولم", "Stockholm"))
        val cycle = stockholm.cycleAt(instant("Europe/Stockholm", 2025, 6, 21, 23))

        assertEquals(CycleQuality.PARTIAL_TWILIGHT, cycle.quality)
        cycle.segments.zipWithNext { previous, next ->
            assertEquals(previous.endMillis, next.startMillis)
            assertTrue(next.durationMillis > 0, "${next.period.nameAr} collapsed to zero length")
        }
    }

    @Test
    fun `the model holds together every day of a year at many latitudes`() {
        val places = listOf(
            GeoLocation.MAKKAH,
            GeoLocation.RIYADH,
            GeoLocation(0.0, 32.5, 0.0, "Africa/Kampala", "كمبالا", "Kampala"),
            GeoLocation(-33.8688, 151.2093, 0.0, "Australia/Sydney", "سيدني", "Sydney"),
            GeoLocation(64.1466, -21.9426, 0.0, "Atlantic/Reykjavik", "ريكيافيك", "Reykjavik"),
            GeoLocation(78.2232, 15.6267, 0.0, "Arctic/Longyearbyen", "لونغييربين", "Longyearbyen"),
        )

        places.forEach { place ->
            val calculator = SundialCalculator(place)
            var probe = instant(place.timeZoneId, 2025, 1, 1, 12)
            val yearEnd = instant(place.timeZoneId, 2025, 12, 31, 12)
            while (probe <= yearEnd) {
                val now = calculator.nowAt(probe)
                assertTrue(
                    probe in now.current,
                    "${place.nameEn}: probe fell outside ${now.period.nameAr}",
                )
                assertEquals(24, now.cycle.segments.size)
                now.cycle.segments.zipWithNext { previous, next ->
                    assertTrue(
                        previous.endMillis == next.startMillis && next.durationMillis > 0,
                        "${place.nameEn}: broken segment at ${next.period.nameAr}",
                    )
                }
                probe += 86_400_000L
            }
        }
    }

    @Test
    fun `resolveBoundaries spreads gaps evenly and drops out of order anchors`() {
        val start = 0L
        val end = 24_000L
        val boundaries = SundialCalculator.resolveBoundaries(
            size = 24,
            anchors = mapOf(
                0 to start,
                5 to 5_000L,
                7 to 3_000L, // out of order: must be discarded
                12 to 12_000L,
                24 to end,
            ),
        )

        assertEquals(25, boundaries.size)
        assertEquals(start, boundaries[0])
        assertEquals(5_000L, boundaries[5])
        assertEquals(12_000L, boundaries[12])
        assertEquals(end, boundaries[24])
        boundaries.toList().zipWithNext { previous, next ->
            assertTrue(next > previous, "boundaries must strictly increase")
        }
        // Between the anchors at 5 and 12 the seven parts share the interval evenly.
        assertEquals(1_000L, boundaries[6] - boundaries[5])
    }
}
