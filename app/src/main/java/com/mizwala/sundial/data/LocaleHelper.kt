package com.mizwala.sundial.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Applies the in-app language choice to the resource configuration.
 *
 * The choice also lives in [SettingsRepository], but DataStore is asynchronous and
 * `attachBaseContext` runs before anything can be awaited, so the language is mirrored into
 * a small [android.content.SharedPreferences] file that can be read synchronously at that
 * point. DataStore stays the source of truth for the UI; this is a cache for one field.
 */
object LocaleHelper {

    private const val PREFS = "mizwala_locale"
    private const val KEY_LANGUAGE = "language"

    fun storedLanguage(context: Context): AppLanguage {
        val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
        return AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.ARABIC
    }

    fun rememberLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.name)
            .apply()
    }

    /** A context whose resources resolve against the chosen language. */
    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(storedLanguage(context).tag)
        Locale.setDefault(locale)

        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }
}
