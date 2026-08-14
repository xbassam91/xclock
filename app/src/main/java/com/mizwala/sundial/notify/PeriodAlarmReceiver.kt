package com.mizwala.sundial.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.SundialFormat
import com.mizwala.sundial.R
import com.mizwala.sundial.data.AppSettings
import com.mizwala.sundial.data.SettingsRepository
import com.mizwala.sundial.data.localeFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Fires at a period boundary: posts whatever alerts apply, then arms the next alarm. */
class PeriodAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val boundary = intent.getLongExtra(PeriodAlarmScheduler.EXTRA_BOUNDARY_MILLIS, 0L)
            .takeIf { it > 0L } ?: System.currentTimeMillis()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).current()
                notifyFor(context.applicationContext, settings, boundary)
                PeriodAlarmScheduler.scheduleNext(
                    context = context.applicationContext,
                    settings = settings,
                    // Step past the boundary we just handled so we never re-arm on it.
                    fromMillis = boundary + 1_000L,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun notifyFor(context: Context, settings: AppSettings, boundaryMillis: Long) {
        val calculator = SundialCalculator(settings.location, settings.sundialConfig)
        // A moment past the boundary lands inside the period that is starting, not the one
        // that just ended.
        val now = calculator.nowAt(boundaryMillis + 1_000L)
        val locale = localeFor(settings.language)
        val zone = settings.location.timeZoneId

        settings.activities.filter { it.enabled }.forEach { window ->
            val planned = ActivityPlanner.plan(now.cycle, window)
            val name = context.activityName(window.kind)

            if (window.notifyOnStart && planned.startMillis.isAt(boundaryMillis)) {
                Notifications.postActivity(
                    context = context,
                    title = context.getString(R.string.notification_activity_start_title, name),
                    body = context.getString(
                        R.string.notification_activity_start_body,
                        now.period.nameAr,
                        SundialFormat.clock(planned.endMillis, zone, locale),
                    ),
                )
            }

            if (window.notifyOnEnd && planned.endMillis.isAt(boundaryMillis)) {
                Notifications.postActivity(
                    context = context,
                    title = context.getString(R.string.notification_activity_end_title, name),
                    body = context.getString(R.string.notification_activity_end_body, name),
                )
            }
        }

        if (settings.notifyOnEveryPeriod) {
            Notifications.postPeriod(
                context = context,
                title = now.period.nameAr,
                body = context.getString(
                    R.string.notification_period_body,
                    SundialFormat.minutes(now.current.durationMillis, locale),
                    SundialFormat.clock(now.current.endMillis, zone, locale),
                ),
            )
        }
    }

    /** Alarms can drift by a few seconds, so boundaries are matched with a tolerance. */
    private fun Long.isAt(other: Long): Boolean = abs(this - other) <= MATCH_TOLERANCE_MILLIS

    private fun Context.activityName(kind: com.mizwala.core.engine.ActivityKind): String =
        getString(
            when (kind) {
                com.mizwala.core.engine.ActivityKind.WORK -> R.string.activity_work
                com.mizwala.core.engine.ActivityKind.STUDY -> R.string.activity_study
                com.mizwala.core.engine.ActivityKind.SLEEP -> R.string.activity_sleep
            },
        )

    private companion object {
        const val MATCH_TOLERANCE_MILLIS = 90_000L
    }
}
