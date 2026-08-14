package com.mizwala.core

import com.mizwala.core.data.CityDirectory
import com.mizwala.core.engine.ActivityKind
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.Half
import com.mizwala.core.model.SundialPeriod
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ActivityPlannerTest {

    private fun instant(zone: String, year: Int, month: Int, day: Int, hour: Int): Long =
        ZonedDateTime.of(LocalDate.of(year, month, day), LocalTime.of(hour, 0), ZoneId.of(zone))
            .toInstant().toEpochMilli()

    private val calculator = SundialCalculator(GeoLocation.RIYADH)

    @Test
    fun `the work window spans daylight hours three to eight`() {
        val cycle = calculator.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val work = ActivityPlanner.plan(cycle, ActivityWindow.DEFAULTS.first { it.kind == ActivityKind.WORK })

        assertEquals(cycle.segmentOf(SundialPeriod.GHADWAH).startMillis, work.startMillis)
        assertEquals(cycle.segmentOf(SundialPeriod.ASR).endMillis, work.endMillis)
        assertTrue(work.durationMillis > 0)
    }

    @Test
    fun `the sleep window ends exactly at sunrise`() {
        val cycle = calculator.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val sleep = ActivityPlanner.plan(cycle, ActivityWindow.DEFAULTS.first { it.kind == ActivityKind.SLEEP })

        assertEquals(cycle.segmentOf(SundialPeriod.ZILLAH).startMillis, sleep.startMillis)
        assertEquals(cycle.nextSunriseMillis, sleep.endMillis)
    }

    @Test
    fun `windows follow the season instead of the wall clock`() {
        val summer = calculator.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val winter = calculator.cycleAt(instant("Asia/Riyadh", 2025, 12, 21, 12))
        val work = ActivityWindow.DEFAULTS.first { it.kind == ActivityKind.WORK }

        val summerLength = ActivityPlanner.plan(summer, work).durationMillis
        val winterLength = ActivityPlanner.plan(winter, work).durationMillis
        assertTrue(summerLength > winterLength, "a summer working span covers more clock time")
    }

    @Test
    fun `activeAt finds the activity in progress`() {
        val cycle = calculator.cycleAt(instant("Asia/Riyadh", 2025, 6, 21, 12))
        val sleep = ActivityPlanner.plan(cycle, ActivityWindow.DEFAULTS.first { it.kind == ActivityKind.SLEEP })

        val middleOfSleep = (sleep.startMillis + sleep.endMillis) / 2
        val active = assertNotNull(ActivityPlanner.activeAt(cycle, ActivityWindow.DEFAULTS, middleOfSleep))
        assertEquals(ActivityKind.SLEEP, active.kind)
        assertTrue(active.progressAt(middleOfSleep) in 0.4f..0.6f)
    }

    @Test
    fun `a single hour window is allowed`() {
        val window = ActivityWindow(ActivityKind.STUDY, Half.NIGHT, startOrdinal = 4, endOrdinal = 4)
        assertEquals(listOf(SundialPeriod.SUDFAH), window.periods)
    }

    @Test
    fun `city search folds arabic spelling variants`() {
        assertTrue(CityDirectory.search("مكه").any { it.nameEn == "Makkah" })
        assertTrue(CityDirectory.search("الاحساء").any { it.nameEn == "Al Ahsa" })
        assertTrue(CityDirectory.search("riyadh").any { it.nameAr == "الرياض" })
    }

    @Test
    fun `nearest city matches a nearby fix`() {
        val nearJeddah = CityDirectory.nearest(21.55, 39.20)
        assertEquals("Jeddah", nearJeddah.nameEn)
    }

    @Test
    fun `every listed city has a valid time zone`() {
        CityDirectory.cities.forEach {
            ZoneId.of(it.timeZoneId) // throws if the zone id is not in the tz database
        }
    }
}
