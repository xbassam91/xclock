package com.mizwala.sundial

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.mizwala.sundial.data.AppLanguage
import com.mizwala.sundial.data.LocaleHelper
import com.mizwala.sundial.data.SettingsRepository
import com.mizwala.sundial.notify.Notifications
import com.mizwala.sundial.notify.PeriodAlarmScheduler
import com.mizwala.sundial.ui.ClockViewModel
import com.mizwala.sundial.ui.MizwalaApp
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var attachedLanguage: AppLanguage

    private val viewModel: ClockViewModel by lazy {
        ViewModelProvider(this, ClockViewModel.Factory)[ClockViewModel::class.java]
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        if (granted.values.any { it }) viewModel.refreshDeviceLocation() else viewModel.clearLocationStatus()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Alerts are simply skipped while the permission is missing. */ }

    override fun attachBaseContext(newBase: Context) {
        attachedLanguage = LocaleHelper.storedLanguage(newBase)
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Notifications.ensureChannels(this)
        requestNotificationPermissionIfNeeded()

        setContent {
            MizwalaApp(
                viewModel = viewModel,
                onRequestLocationPermission = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ),
                    )
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        // Switching the app language changes which string resources resolve, which only takes
        // effect on a fresh configuration.
        if (LocaleHelper.storedLanguage(this) != attachedLanguage) {
            recreate()
            return
        }
        // Boundaries move every day, so the alarm is re-armed from the current settings each
        // time the app is opened rather than trusting whatever was scheduled days ago.
        lifecycleScope.launch {
            val settings = SettingsRepository(applicationContext).current()
            PeriodAlarmScheduler.scheduleNext(applicationContext, settings)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (Notifications.canPost(this)) return
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
