package com.mizwala.sundial.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.mizwala.core.model.SundialPeriod

/**
 * A colour for the sky during each of the twenty-four periods, warm at noon and almost black
 * at الفحمة. The background of the app is interpolated between the current period's colour
 * and the next one, so it drifts continuously through the day rather than flipping between a
 * "day mode" and a "night mode".
 */
object SkyPalette {

    private val skyColors = mapOf(
        SundialPeriod.SHUROOQ to Color(0xFFFFB86B),
        SundialPeriod.BUKOOR to Color(0xFFFFD08A),
        SundialPeriod.GHADWAH to Color(0xFFFFE3A8),
        SundialPeriod.DUHA to Color(0xFFFFEFC0),
        SundialPeriod.HAJIRAH to Color(0xFFFFF3CC),
        SundialPeriod.DHAHEERAH to Color(0xFFFFF9DE),
        SundialPeriod.RAWAH to Color(0xFFFFEDB8),
        SundialPeriod.ASR to Color(0xFFFFD98F),
        SundialPeriod.QASR to Color(0xFFFFC474),
        SundialPeriod.ASEEL to Color(0xFFF9A45C),
        SundialPeriod.ISHIY to Color(0xFFE8804F),
        SundialPeriod.GHUROOB to Color(0xFFC75C4A),
        SundialPeriod.SHAFAQ to Color(0xFF8E4A5E),
        SundialPeriod.GHASAQ to Color(0xFF5B3A6B),
        SundialPeriod.ATAMAH to Color(0xFF33285C),
        SundialPeriod.SUDFAH to Color(0xFF241E4A),
        SundialPeriod.FAHMAH to Color(0xFF171338),
        SundialPeriod.ZILLAH to Color(0xFF12102F),
        SundialPeriod.ZULFAH to Color(0xFF151538),
        SundialPeriod.BUHRAH to Color(0xFF1B1E45),
        SundialPeriod.SAHAR to Color(0xFF232C58),
        SundialPeriod.FAJR to Color(0xFF33436F),
        SundialPeriod.SUBH to Color(0xFF55688F),
        SundialPeriod.SABAH to Color(0xFF8A9CBE),
    )

    /** Warm gold for daylight figures, and the deeper gold it takes on a bright ground. */
    val daylightArc = Color(0xFFE8A33D)
    private val daylightArcDeep = Color(0xFF8A5A12)

    /** Cool indigo for night figures, and its deeper counterpart. */
    val nightArc = Color(0xFF4E63A8)
    private val nightArcDeep = Color(0xFF33477E)

    /**
     * The gold and indigo that read well against a night sky wash out against a noon one,
     * so each has a deeper twin for bright grounds.
     */
    fun daylightAccentOn(background: Color): Color =
        if (background.isBright) daylightArcDeep else daylightArc

    fun nightAccentOn(background: Color): Color =
        if (background.isBright) nightArcDeep else nightArc

    val workAccent = Color(0xFF2E9E8F)
    val studyAccent = Color(0xFF7C6BD6)
    val sleepAccent = Color(0xFF4A6FA8)

    fun skyColor(period: SundialPeriod): Color = skyColors.getValue(period)

    /** The sky part-way through [period], blended towards the period that follows it. */
    fun skyColor(period: SundialPeriod, progress: Float): Color {
        val next = SundialPeriod.ofIndex(period.index + 1)
        return lerp(skyColor(period), skyColor(next), progress.coerceIn(0f, 1f))
    }

    /**
     * The two ends of the background gradient: the horizon glow at the bottom and a deeper
     * shade of the same colour overhead.
     */
    fun backgroundGradient(period: SundialPeriod, progress: Float): Pair<Color, Color> {
        val base = skyColor(period, progress)
        val overhead = lerp(base, Color(0xFF05060F), 0.55f)
        val horizon = lerp(base, Color.White, if (base.isBright) 0.25f else 0.02f)
        return overhead to horizon
    }

    /** Ink that stays readable on top of [background], whatever the hour. */
    fun inkOn(background: Color): Color =
        if (background.isBright) Color(0xFF2A1D0E) else Color(0xFFF2F5FF)

    fun mutedInkOn(background: Color): Color = inkOn(background).copy(alpha = 0.62f)

    private val Color.isBright: Boolean get() = luminance() > 0.42f
}
