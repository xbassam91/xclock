package com.mizwala.sundial.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.ShadowRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mizwala_settings")

/** Reads and writes [AppSettings]. The single source of truth for user choices. */
class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map(::toSettings)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setLocation(location: GeoLocation, fromDevice: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.LATITUDE] = location.latitudeDeg
            preferences[Keys.LONGITUDE] = location.longitudeDeg
            preferences[Keys.ELEVATION] = location.elevationMeters
            preferences[Keys.TIME_ZONE] = location.timeZoneId
            preferences[Keys.NAME_AR] = location.nameAr
            preferences[Keys.NAME_EN] = location.nameEn
            preferences[Keys.USE_DEVICE_LOCATION] = fromDevice
        }
    }

    suspend fun setUseDeviceLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_DEVICE_LOCATION] = enabled }
    }

    suspend fun setShadowRule(rule: ShadowRule) {
        context.dataStore.edit { it[Keys.SHADOW_RULE] = rule.name }
    }

    suspend fun setActivity(window: ActivityWindow) {
        context.dataStore.edit { preferences ->
            val existing = ActivityCodec.decode(preferences[Keys.ACTIVITIES])
            val updated = existing.filterNot { it.kind == window.kind } + window
            preferences[Keys.ACTIVITIES] = ActivityCodec.encode(updated.sortedBy { it.kind.ordinal })
        }
    }

    suspend fun setNotifyOnEveryPeriod(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_EVERY_PERIOD] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        // Mirrored into SharedPreferences so `attachBaseContext` can read it synchronously.
        LocaleHelper.rememberLanguage(context, language)
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    private fun toSettings(preferences: Preferences): AppSettings {
        val defaults = AppSettings()
        val latitude = preferences[Keys.LATITUDE]
        val longitude = preferences[Keys.LONGITUDE]

        val location = if (latitude != null && longitude != null) {
            // Coordinates are validated on the way out too: a corrupted preference file
            // should drop the app back to its default city, not crash it on launch.
            runCatching {
                GeoLocation(
                    latitudeDeg = latitude,
                    longitudeDeg = longitude,
                    elevationMeters = preferences[Keys.ELEVATION] ?: 0.0,
                    timeZoneId = preferences[Keys.TIME_ZONE] ?: defaults.location.timeZoneId,
                    nameAr = preferences[Keys.NAME_AR].orEmpty(),
                    nameEn = preferences[Keys.NAME_EN].orEmpty(),
                )
            }.getOrDefault(defaults.location)
        } else {
            defaults.location
        }

        return AppSettings(
            location = location,
            useDeviceLocation = preferences[Keys.USE_DEVICE_LOCATION] ?: defaults.useDeviceLocation,
            shadowRule = preferences[Keys.SHADOW_RULE]?.toEnum(ShadowRule.entries) ?: defaults.shadowRule,
            activities = ActivityCodec.decode(preferences[Keys.ACTIVITIES]),
            notifyOnEveryPeriod = preferences[Keys.NOTIFY_EVERY_PERIOD] ?: defaults.notifyOnEveryPeriod,
            themeMode = preferences[Keys.THEME_MODE]?.toEnum(ThemeMode.entries) ?: defaults.themeMode,
            language = preferences[Keys.LANGUAGE]?.toEnum(AppLanguage.entries) ?: defaults.language,
        )
    }

    private fun <T : Enum<T>> String.toEnum(values: List<T>): T? = values.firstOrNull { it.name == this }

    private object Keys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val ELEVATION = doublePreferencesKey("elevation")
        val TIME_ZONE = stringPreferencesKey("time_zone")
        val NAME_AR = stringPreferencesKey("name_ar")
        val NAME_EN = stringPreferencesKey("name_en")
        val USE_DEVICE_LOCATION = booleanPreferencesKey("use_device_location")
        val SHADOW_RULE = stringPreferencesKey("shadow_rule")
        val ACTIVITIES = stringPreferencesKey("activities")
        val NOTIFY_EVERY_PERIOD = booleanPreferencesKey("notify_every_period")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
    }
}
