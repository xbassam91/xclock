package com.mizwala.core.engine

import com.mizwala.core.model.SundialCycle

/**
 * Works out which instants deserve an alert, and which one comes next.
 *
 * This is the part of the notification logic that is easy to get subtly wrong - off by one
 * period, or re-arming on the boundary that just fired - so it lives here as pure functions
 * over a cycle rather than in the Android alarm plumbing, where it could not be tested.
 */
object AlertSchedule {

    /**
     * Every instant in [cycle] that should raise an alert.
     *
     * Activity windows always open and close on a period boundary, so a single list covers
     * both kinds of alert and one alarm per entry is enough.
     */
    fun boundariesIn(
        cycle: SundialCycle,
        windows: List<ActivityWindow>,
        notifyOnEveryPeriod: Boolean,
    ): List<Long> {
        val boundaries = mutableListOf<Long>()

        if (notifyOnEveryPeriod) {
            cycle.segments.mapTo(boundaries) { it.startMillis }
            boundaries += cycle.endMillis
        }

        windows.filter { it.enabled }.forEach { window ->
            val planned = ActivityPlanner.plan(cycle, window)
            if (window.notifyOnStart) boundaries += planned.startMillis
            if (window.notifyOnEnd) boundaries += planned.endMillis
        }

        return boundaries.distinct().sorted()
    }

    /**
     * The first instant strictly after [fromMillis] that should raise an alert, or null when
     * the user has switched everything off.
     *
     * Two cycles are searched, so a quiet evening still finds tomorrow morning's first alert
     * rather than reporting that there is nothing left to do.
     */
    fun next(
        calculator: SundialCalculator,
        windows: List<ActivityWindow>,
        notifyOnEveryPeriod: Boolean,
        fromMillis: Long,
    ): Long? {
        if (!notifyOnEveryPeriod && windows.none { it.enabled && (it.notifyOnStart || it.notifyOnEnd) }) {
            return null
        }

        var cycle = calculator.cycleAt(fromMillis)
        repeat(2) {
            val next = boundariesIn(cycle, windows, notifyOnEveryPeriod).firstOrNull { it > fromMillis }
            if (next != null) return next
            cycle = calculator.cycleAt(cycle.endMillis + 1_000L)
        }
        return null
    }

    /** True when [candidate] is the same boundary as [boundary], allowing for alarm drift. */
    fun isSameBoundary(candidate: Long, boundary: Long, toleranceMillis: Long = DRIFT_TOLERANCE_MILLIS): Boolean =
        kotlin.math.abs(candidate - boundary) <= toleranceMillis

    /** Alarms can land a little early or late; a boundary is matched within this window. */
    const val DRIFT_TOLERANCE_MILLIS = 90_000L
}
