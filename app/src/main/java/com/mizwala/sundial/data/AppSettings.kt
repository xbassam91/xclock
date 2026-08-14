package com.mizwala.sundial.data

import com.mizwala.core.engine.ActivityKind
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.Half
import com.mizwala.core.model.ShadowRule
import com.mizwala.core.model.SundialConfig

enum class ThemeMode { FOLLOW_SUN, ALWAYS_DARK, ALWAYS_LIGHT }

enum class AppLanguage(val tag: String) { ARABIC("ar"), ENGLISH("en") }

/** Everything the user can change, in one immutable snapshot. */
data class AppSettings(
    val location: GeoLocation = GeoLocation.MAKKAH,
    val useDeviceLocation: Boolean = false,
    val shadowRule: ShadowRule = ShadowRule.STANDARD,
    val activities: List<ActivityWindow> = ActivityWindow.DEFAULTS,
    val notifyOnEveryPeriod: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SUN,
    val language: AppLanguage = AppLanguage.ARABIC,
) {
    val sundialConfig: SundialConfig get() = SundialConfig(shadowRule = shadowRule)

    fun activityOf(kind: ActivityKind): ActivityWindow =
        activities.firstOrNull { it.kind == kind }
            ?: ActivityWindow.DEFAULTS.first { it.kind == kind }

    fun withActivity(window: ActivityWindow): AppSettings {
        val updated = activities.filterNot { it.kind == window.kind } + window
        return copy(activities = updated.sortedBy { it.kind.ordinal })
    }
}

/**
 * Serialises the activity windows into a single preference string, e.g.
 * `WORK|DAY|3|8|true|true|false;SLEEP|NIGHT|6|12|true|true|false`.
 *
 * A hand-rolled format keeps the app free of a JSON dependency for six numbers, and an
 * unreadable value simply falls back to the defaults rather than crashing.
 */
internal object ActivityCodec {

    fun encode(windows: List<ActivityWindow>): String =
        windows.joinToString(";") {
            listOf(
                it.kind.name,
                it.half.name,
                it.startOrdinal,
                it.endOrdinal,
                it.enabled,
                it.notifyOnStart,
                it.notifyOnEnd,
            ).joinToString("|")
        }

    fun decode(raw: String?): List<ActivityWindow> {
        if (raw.isNullOrBlank()) return ActivityWindow.DEFAULTS
        val parsed = raw.split(";").mapNotNull(::decodeOne)
        if (parsed.isEmpty()) return ActivityWindow.DEFAULTS
        // Any activity missing from storage keeps its default, so adding a new kind later
        // does not wipe what the user already configured.
        val missing = ActivityWindow.DEFAULTS.filter { default ->
            parsed.none { it.kind == default.kind }
        }
        return (parsed + missing).sortedBy { it.kind.ordinal }
    }

    private fun decodeOne(entry: String): ActivityWindow? {
        val parts = entry.split("|")
        if (parts.size < 4) return null
        return runCatching {
            ActivityWindow(
                kind = ActivityKind.valueOf(parts[0]),
                half = Half.valueOf(parts[1]),
                startOrdinal = parts[2].toInt(),
                endOrdinal = parts[3].toInt(),
                enabled = parts.getOrNull(4)?.toBooleanStrictOrNull() ?: true,
                notifyOnStart = parts.getOrNull(5)?.toBooleanStrictOrNull() ?: true,
                notifyOnEnd = parts.getOrNull(6)?.toBooleanStrictOrNull() ?: false,
            )
        }.getOrNull()
    }
}
