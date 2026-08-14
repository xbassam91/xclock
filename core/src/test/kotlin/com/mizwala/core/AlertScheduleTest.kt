package com.mizwala.core

import com.mizwala.core.engine.ActivityKind
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.engine.AlertSchedule
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.Half
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlertScheduleTest {

    private val calculator = SundialCalculator(GeoLocation.RIYADH)

    private fun instant(hour: Int, day: Int = 21, month: Int = 6): Long =
        ZonedDateTime.of(LocalDate.of(2025, month, day), LocalTime.of(hour, 0), ZoneId.of("Asia/Riyadh"))
            .toInstant().toEpochMilli()

    private val work = ActivityWindow(ActivityKind.WORK, Half.DAY, 3, 8)
    private val sleep = ActivityWindow(ActivityKind.SLEEP, Half.NIGHT, 6, 12)

    @Test
    fun `nothing is scheduled when every alert is switched off`() {
        val silent = listOf(
            work.copy(notifyOnStart = false, notifyOnEnd = false),
            sleep.copy(notifyOnStart = false, notifyOnEnd = false),
        )
        assertNull(AlertSchedule.next(calculator, silent, notifyOnEveryPeriod = false, fromMillis = instant(9)))
    }

    @Test
    fun `a disabled activity raises no alert even when its toggles are on`() {
        val disabled = listOf(work.copy(enabled = false, notifyOnStart = true))
        assertNull(AlertSchedule.next(calculator, disabled, notifyOnEveryPeriod = false, fromMillis = instant(3)))
    }

    @Test
    fun `only the requested edges of an activity are scheduled`() {
        val cycle = calculator.cycleAt(instant(12))
        val planned = ActivityPlanner.plan(cycle, work)

        val startOnly = AlertSchedule.boundariesIn(cycle, listOf(work), notifyOnEveryPeriod = false)
        assertEquals(listOf(planned.startMillis), startOnly)

        val bothEdges = AlertSchedule.boundariesIn(
            cycle,
            listOf(work.copy(notifyOnEnd = true)),
            notifyOnEveryPeriod = false,
        )
        assertEquals(listOf(planned.startMillis, planned.endMillis), bothEdges)
    }

    @Test
    fun `every period gives twenty five boundaries and swallows duplicates`() {
        val cycle = calculator.cycleAt(instant(12))
        val everything = AlertSchedule.boundariesIn(cycle, listOf(work, sleep), notifyOnEveryPeriod = true)

        // 24 starts plus the closing sunrise; the activity edges already sit on period
        // boundaries, so they must not add entries of their own.
        assertEquals(25, everything.size)
        assertEquals(everything.sorted(), everything)
        assertEquals(everything.distinct(), everything)
    }

    @Test
    fun `the next alert is strictly after the moment asked about`() {
        val cycle = calculator.cycleAt(instant(12))
        val workStart = ActivityPlanner.plan(cycle, work).startMillis

        // Asking from exactly the boundary must move on, otherwise the receiver would
        // re-arm on the alarm it just handled and fire in a loop.
        val next = assertNotNull(
            AlertSchedule.next(calculator, listOf(work, sleep), notifyOnEveryPeriod = true, fromMillis = workStart),
        )
        assertTrue(next > workStart, "next alert must be strictly later than the one just handled")
    }

    @Test
    fun `an alert late in the cycle rolls over into the next one`() {
        // Just after the sleep window opens there is nothing left in this cycle but the
        // closing sunrise, so a start-only work alert has to come from tomorrow.
        val cycle = calculator.cycleAt(instant(12))
        val sleepStart = ActivityPlanner.plan(cycle, sleep).startMillis

        val next = assertNotNull(
            AlertSchedule.next(calculator, listOf(work), notifyOnEveryPeriod = false, fromMillis = sleepStart),
        )
        assertTrue(next > cycle.endMillis, "the next work alert belongs to the following cycle")

        val tomorrow = calculator.cycleAt(cycle.endMillis + 1_000L)
        assertEquals(ActivityPlanner.plan(tomorrow, work).startMillis, next)
    }

    @Test
    fun `walking the alarms forward visits every boundary once and never stalls`() {
        var probe = instant(5)
        val end = instant(5, day = 23)
        val visited = mutableListOf<Long>()

        while (true) {
            val next = AlertSchedule.next(
                calculator,
                listOf(work, sleep),
                notifyOnEveryPeriod = true,
                fromMillis = probe,
            ) ?: break
            if (next > end) break
            assertTrue(next > probe, "the schedule went backwards")
            visited += next
            // The receiver re-arms from just past the boundary it handled.
            probe = next + 1_000L
        }

        assertEquals(visited.distinct(), visited, "a boundary was scheduled twice")
        assertTrue(visited.size >= 40, "two days should hold at least 40 boundaries, found ${visited.size}")
    }

    @Test
    fun `boundary matching tolerates alarm drift but not a neighbouring period`() {
        val cycle = calculator.cycleAt(instant(12))
        val boundary = ActivityPlanner.plan(cycle, work).startMillis
        val shortest = cycle.segments.minOf { it.durationMillis }

        assertTrue(AlertSchedule.isSameBoundary(boundary + 30_000L, boundary))
        assertTrue(AlertSchedule.isSameBoundary(boundary - 30_000L, boundary))
        assertTrue(
            AlertSchedule.DRIFT_TOLERANCE_MILLIS < shortest,
            "the drift window must stay narrower than the shortest period, or one alarm could match two",
        )
    }
}
