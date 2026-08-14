package com.mizwala.sundial.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mizwala.core.engine.AlertSchedule
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.sundial.data.AppSettings

/**
 * Arms a single exact alarm for the next boundary the user actually cares about.
 *
 * Which boundary that is comes from [AlertSchedule] in :core, where it is unit tested; this
 * object is only the Android plumbing around it. When every alert is switched off nothing is
 * armed at all, so the app costs nothing in the background until it is asked to.
 */
object PeriodAlarmScheduler {

    const val ACTION_BOUNDARY = "com.mizwala.sundial.action.PERIOD_BOUNDARY"
    const val EXTRA_BOUNDARY_MILLIS = "boundary_millis"

    private const val REQUEST_CODE = 7101
    private const val INEXACT_WINDOW_MILLIS = 5 * 60 * 1000L

    fun scheduleNext(
        context: Context,
        settings: AppSettings,
        fromMillis: Long = System.currentTimeMillis(),
    ) {
        val target = nextAlert(settings, fromMillis)
        if (target == null) {
            cancel(context)
            return
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(context, target, PendingIntent.FLAG_UPDATE_CURRENT) ?: return

        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canBeExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target, pendingIntent)
            } else {
                // Without the exact-alarm permission the boundary can drift by a few minutes.
                // A late alert beats no alert.
                alarmManager.setWindow(AlarmManager.RTC_WAKEUP, target, INEXACT_WINDOW_MILLIS, pendingIntent)
            }
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        // Extras are not part of PendingIntent equality, so any boundary value finds it.
        val existing = pendingIntent(context, 0L, PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    fun nextAlert(settings: AppSettings, fromMillis: Long): Long? = AlertSchedule.next(
        calculator = SundialCalculator(settings.location, settings.sundialConfig),
        windows = settings.activities,
        notifyOnEveryPeriod = settings.notifyOnEveryPeriod,
        fromMillis = fromMillis,
    )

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
}
