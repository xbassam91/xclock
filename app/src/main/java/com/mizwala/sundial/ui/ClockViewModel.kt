package com.mizwala.sundial.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.engine.PlannedActivity
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.ShadowRule
import com.mizwala.core.model.SundialNow
import com.mizwala.sundial.data.AppLanguage
import com.mizwala.sundial.data.AppSettings
import com.mizwala.sundial.data.DeviceLocationSource
import com.mizwala.sundial.data.SettingsRepository
import com.mizwala.sundial.data.ThemeMode
import com.mizwala.sundial.notify.PeriodAlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the location button is doing right now. */
enum class LocationStatus { IDLE, LOCATING, PERMISSION_DENIED, UNAVAILABLE }

data class ClockUiState(
    val settings: AppSettings,
    val now: SundialNow,
    val activities: List<PlannedActivity>,
    val locationStatus: LocationStatus = LocationStatus.IDLE,
) {
    val activeActivity: PlannedActivity? get() = activities.firstOrNull { now.nowMillis in it }
    val isNight: Boolean get() = !now.isDaylight
}

class ClockViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val locationSource = DeviceLocationSource(application)
    private val locationStatus = MutableStateFlow(LocationStatus.IDLE)

    /**
     * Ticks once a second. The seasonal hour boundaries move, so the countdown has to be
     * recomputed rather than counted down from a fixed number.
     */
    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(TICK_MILLIS)
        }
    }

    val state: StateFlow<ClockUiState?> =
        combine(settingsRepository.settings, ticker, locationStatus) { settings, nowMillis, status ->
            val calculator = SundialCalculator(settings.location, settings.sundialConfig)
            val now = calculator.nowAt(nowMillis)
            ClockUiState(
                settings = settings,
                now = now,
                activities = ActivityPlanner.plan(now.cycle, settings.activities),
                locationStatus = status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    fun refreshDeviceLocation() {
        viewModelScope.launch {
            locationStatus.value = LocationStatus.LOCATING
            when (val result = locationSource.current()) {
                is DeviceLocationSource.Result.Success -> {
                    settingsRepository.setLocation(result.location, fromDevice = true)
                    locationStatus.value = LocationStatus.IDLE
                    rescheduleAlarms()
                }

                DeviceLocationSource.Result.PermissionDenied -> {
                    locationStatus.value = LocationStatus.PERMISSION_DENIED
                }

                DeviceLocationSource.Result.Unavailable -> {
                    locationStatus.value = LocationStatus.UNAVAILABLE
                }
            }
        }
    }

    fun selectCity(location: GeoLocation) {
        viewModelScope.launch {
            settingsRepository.setLocation(location, fromDevice = false)
            locationStatus.value = LocationStatus.IDLE
            rescheduleAlarms()
        }
    }

    fun setManualCoordinates(latitude: Double, longitude: Double, timeZoneId: String) {
        viewModelScope.launch {
            runCatching {
                GeoLocation(
                    latitudeDeg = latitude,
                    longitudeDeg = longitude,
                    timeZoneId = timeZoneId,
                )
            }.onSuccess {
                settingsRepository.setLocation(it, fromDevice = false)
                rescheduleAlarms()
            }
        }
    }

    fun setShadowRule(rule: ShadowRule) {
        viewModelScope.launch {
            settingsRepository.setShadowRule(rule)
            rescheduleAlarms()
        }
    }

    fun setActivity(window: ActivityWindow) {
        viewModelScope.launch {
            settingsRepository.setActivity(window)
            rescheduleAlarms()
        }
    }

    fun setNotifyOnEveryPeriod(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotifyOnEveryPeriod(enabled)
            rescheduleAlarms()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(language) }
    }

    fun clearLocationStatus() {
        locationStatus.value = LocationStatus.IDLE
    }

    /** Any change to the location, the shadow rule or the alerts moves the next boundary. */
    private suspend fun rescheduleAlarms() {
        val settings = settingsRepository.current()
        PeriodAlarmScheduler.scheduleNext(getApplication(), settings)
    }

    companion object {
        private const val TICK_MILLIS = 1_000L
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                val application = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                return ClockViewModel(application) as T
            }
        }
    }
}
