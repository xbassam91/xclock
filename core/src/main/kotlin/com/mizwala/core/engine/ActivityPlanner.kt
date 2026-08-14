package com.mizwala.core.engine

import com.mizwala.core.model.Half
import com.mizwala.core.model.SundialCycle
import com.mizwala.core.model.SundialPeriod

/** The three activities the app plans around. */
enum class ActivityKind(val nameAr: String, val nameEn: String) {
    WORK("العمل", "Work"),
    STUDY("الدراسة", "Study"),
    SLEEP("النوم", "Sleep"),
}

/**
 * An activity pinned to a span of seasonal hours, e.g. "work from the 3rd to the 8th hour
 * of the day". Because the hours themselves stretch with the season, the wall-clock time
 * of the window moves through the year on its own.
 *
 * [startOrdinal] and [endOrdinal] are 1..12 and both inclusive: the window opens with the
 * start hour and closes at the end of the end hour.
 */
data class ActivityWindow(
    val kind: ActivityKind,
    val half: Half,
    val startOrdinal: Int,
    val endOrdinal: Int,
    val enabled: Boolean = true,
    val notifyOnStart: Boolean = true,
    val notifyOnEnd: Boolean = false,
) {
    init {
        require(startOrdinal in 1..12) { "startOrdinal must be 1..12" }
        require(endOrdinal in 1..12) { "endOrdinal must be 1..12" }
        require(endOrdinal >= startOrdinal) { "an activity window cannot run backwards" }
    }

    val startPeriod: SundialPeriod
        get() = if (half == Half.DAY) SundialPeriod.dayHour(startOrdinal) else SundialPeriod.nightHour(startOrdinal)

    val endPeriod: SundialPeriod
        get() = if (half == Half.DAY) SundialPeriod.dayHour(endOrdinal) else SundialPeriod.nightHour(endOrdinal)

    val periods: List<SundialPeriod>
        get() = (startPeriod.index..endPeriod.index).map(SundialPeriod::ofIndex)

    companion object {
        /**
         * Defaults taken from the brief: work over daylight hours 3-8, study over the calmer
         * daylight hours 2-5, and sleep over night hours 6-12 so the night ends at sunrise.
         * All of them are meant to be moved by the user.
         */
        val DEFAULTS = listOf(
            ActivityWindow(ActivityKind.WORK, Half.DAY, startOrdinal = 3, endOrdinal = 8),
            ActivityWindow(ActivityKind.STUDY, Half.DAY, startOrdinal = 2, endOrdinal = 5),
            ActivityWindow(ActivityKind.SLEEP, Half.NIGHT, startOrdinal = 6, endOrdinal = 12),
        )
    }
}

/** An [ActivityWindow] resolved against a real cycle, so it has real clock times. */
data class PlannedActivity(
    val window: ActivityWindow,
    val startMillis: Long,
    val endMillis: Long,
) {
    val kind: ActivityKind get() = window.kind
    val durationMillis: Long get() = endMillis - startMillis

    operator fun contains(epochMillis: Long): Boolean =
        epochMillis >= startMillis && epochMillis < endMillis

    fun progressAt(epochMillis: Long): Float {
        if (durationMillis <= 0L) return 0f
        return ((epochMillis - startMillis).toDouble() / durationMillis).coerceIn(0.0, 1.0).toFloat()
    }
}

/** Turns seasonal-hour activity windows into concrete times for a given cycle. */
object ActivityPlanner {

    fun plan(cycle: SundialCycle, windows: List<ActivityWindow>): List<PlannedActivity> =
        windows.filter { it.enabled }.map { plan(cycle, it) }

    fun plan(cycle: SundialCycle, window: ActivityWindow): PlannedActivity {
        val start = cycle.segmentOf(window.startPeriod)
        val end = cycle.segmentOf(window.endPeriod)
        return PlannedActivity(window, start.startMillis, end.endMillis)
    }

    /** The activity in progress at [epochMillis], if any. Sleep loses to work on a tie. */
    fun activeAt(cycle: SundialCycle, windows: List<ActivityWindow>, epochMillis: Long): PlannedActivity? =
        plan(cycle, windows).firstOrNull { epochMillis in it }
}
