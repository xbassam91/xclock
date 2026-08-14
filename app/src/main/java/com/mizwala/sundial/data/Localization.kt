package com.mizwala.sundial.data

import java.util.Locale

/** The [Locale] used for formatting times and durations under the chosen app language. */
fun localeFor(language: AppLanguage): Locale = when (language) {
    AppLanguage.ARABIC -> ARABIC_LOCALE
    AppLanguage.ENGLISH -> Locale.ENGLISH
}

// Arabic with Latin digits: Arabic-Indic digits are beautiful but harder to read at a glance
// on a clock face, and most users expect 6:04 rather than ٦:٠٤ for a time.
private val ARABIC_LOCALE: Locale = Locale.Builder()
    .setLanguage("ar")
    .setUnicodeLocaleKeyword("nu", "latn")
    .build()
