package com.mizwala.sundial.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mizwala.sundial.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Alarms do not survive a reboot, and a time-zone change moves every boundary. Both events
 * simply re-arm the next alarm from the stored settings.
 */
class RescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Notifications.ensureChannels(appContext)
                val settings = SettingsRepository(appContext).current()
                PeriodAlarmScheduler.scheduleNext(appContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
