package com.mizwala.sundial.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mizwala.sundial.MainActivity
import com.mizwala.sundial.R

/** Notification channels and the two kinds of alert the app posts. */
object Notifications {

    const val CHANNEL_PERIODS = "periods"
    const val CHANNEL_ACTIVITIES = "activities"

    private const val ID_PERIOD = 1001
    private const val ID_ACTIVITY = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PERIODS,
                context.getString(R.string.channel_periods),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = context.getString(R.string.channel_periods_description) },
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ACTIVITIES,
                context.getString(R.string.channel_activities),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_activities_description) },
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun postPeriod(context: Context, title: String, body: String) {
        post(context, ID_PERIOD, CHANNEL_PERIODS, title, body)
    }

    fun postActivity(context: Context, title: String, body: String) {
        // A distinct id so an activity alert never silently replaces a period alert.
        post(context, ID_ACTIVITY, CHANNEL_ACTIVITIES, title, body)
    }

    private fun post(context: Context, id: Int, channel: String, title: String, body: String) {
        if (!canPost(context)) return
        ensureChannels(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
