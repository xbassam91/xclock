package com.mizwala.sundial.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.SundialCycle
import com.mizwala.sundial.data.AppSettings

/**
 * Arms a single exact alarm for the next boundary the user actually cares about.
 *
 * Activity windows always begin and end on a period boundary, so one alarm per interesting
 * boundary covers both kinds of alert. When nothing is switched on, no alarm is armed at
 * all - the app costs nothing in the background until it is asked to.
 */
object PeriodAlarmScheduler {

    const val EXTRA_BOUNDARY_MILLIS = "boundary_millis"
    private const val REQUEST_CODE = 7101

    fun scheduleNext(context: Context, settings: AppSettings, fromMillis: Long = System.currentTimeMillis()) {
        val target = nextInterestingBoundary(settings, fromMillis)
        if (target == null) {
            cancel(context)
            return
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(context, target, PendingIntent.FLAG_UPDATE_CURRENT)

        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canBeExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target, pendingIntent)
            } else {
                // Without the exact-alarm permission the boundary can drift by a few minutes.
                // Better a late alert than none at all.
                alarmManager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    target,
                    INEXACT_WINDOW_MILLIS,
                    pendingIntent,
                )
            }
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val existing = pendingIntent(context, 0L, PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    /**
     * The first boundary after [fromMillis] that should raise an alert, looking through the
     * current cycle and the next one so a quiet evening still finds tomorrow's first alert.
     */
    fun nextInterestingBoundary(settings: AppSettings, fromMillis: Long): Long? {
        if (!settings.notifyOnEveryPeriod && settings.activities.none { it.wantsAlert }) return null

        val calculator = SundialCalculator(settings.location, settings.sundialConfig)
        var cycle = calculator.cycleAt(fromMillis)

        repeat(2) {
            interestingBoundaries(cycle, settings)
                .filter { it > fromMillis }
                .minOrNull()
                ?.let { return it }
            cycle = calculator.cycleAt(cycle.endMillis + 1_000L)
        }
        return null
    }

    /** Every instant in [cycle] that would raise an alert under [settings]. */
    fun interestingBoundaries(cycle: SundialCycle, settings: AppSettings): List<Long> {
        val boundaries = mutableListOf<Long>()

        if (settings.notifyOnEveryPeriod) {
            boundaries += cycle.segments.map { it.startMillis }
            boundaries += cycle.endMillis
        }

        settings.activities.filter { it.enabled }.forEach { window ->
            val planned = ActivityPlanner.plan(cycle, window)
            if (window.notifyOnStart) boundaries += planned.startMillis
            if (window.notifyOnEnd) boundaries += planned.endMillis
        }

        return boundaries.distinct().sorted()
    }

    private fun pendingIntent(context: Context, boundaryMillis: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, PeriodAlarmReceiver::class.java)
            .setAction(ACTION_BOUNDARY)
            .putExtra(EXTRA_BOUNDARY_MILLIS, boundaryMillis)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private val com.mizwala.core.engine.ActivityWindow.wantsAlert: Boolean
        get() = enabled && (notifyOnStart || notifyOnEnd)

    const val ACTION_BOUNDARY = "com.mizwala.sundial.action.PERIOD_BOUNDARY"
    private const val INEXACT_WINDOW_MILLIS = 5 * 60 * 1000L
}
