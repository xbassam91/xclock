package com.mizwala.core.model

/** Which opinion is used for the `asr` shadow rule. */
enum class ShadowRule(val factor: Double, val labelAr: String) {
    STANDARD(1.0, "ظل الشيء مثله"),
    HANAFI(2.0, "ظل الشيء مثليه"),
}

/**
 * The thresholds that pin the named periods to real solar positions.
 * Defaults follow the rules in the periods table; they are exposed so an
 * advanced user can tune them for a hazy or a very clear horizon.
 */
data class SundialConfig(
    /** "قيد رمح" - the Sun a spear's height above the horizon, which opens البكور. */
    val spearAltitudeDeg: Double = 5.0,
    /** End of the red afterglow الشفق and, mirrored, the middle of dawn. */
    val redTwilightAltitudeDeg: Double = -12.0,
    /** Full darkness العتمة, and the true dawn الفجر on the way back up. */
    val nightAltitudeDeg: Double = -18.0,
    /** Civil twilight: light spreads into the streets, which opens الصباح. */
    val civilTwilightAltitudeDeg: Double = -6.0,
    val shadowRule: ShadowRule = ShadowRule.STANDARD,
) {
    init {
        require(spearAltitudeDeg > 0) { "spear altitude must be above the horizon" }
        require(nightAltitudeDeg < redTwilightAltitudeDeg) { "night must be darker than red twilight" }
        require(redTwilightAltitudeDeg < civilTwilightAltitudeDeg) { "red twilight must be darker than civil" }
    }

    companion object {
        val DEFAULT = SundialConfig()
    }
}

/** One of the twenty-four named parts, with the real clock times it spans. */
data class PeriodSegment(
    val period: SundialPeriod,
    val startMillis: Long,
    val endMillis: Long,
) {
    val durationMillis: Long get() = endMillis - startMillis
    val durationMinutes: Double get() = durationMillis / 60_000.0

    operator fun contains(epochMillis: Long): Boolean =
        epochMillis >= startMillis && epochMillis < endMillis

    /** 0.0 at the start of the period, 1.0 at its end. */
    fun progressAt(epochMillis: Long): Float {
        if (durationMillis <= 0L) return 0f
        return ((epochMillis - startMillis).toDouble() / durationMillis).coerceIn(0.0, 1.0).toFloat()
    }
}

/** How well the location's sky matched the ideal model on this cycle. */
enum class CycleQuality {
    /** Sun rises and sets normally; every anchor was computed from a real solar event. */
    NORMAL,

    /** Some twilight anchors never occur (short summer nights, high latitude); those parts were spread evenly. */
    PARTIAL_TWILIGHT,

    /** The Sun never set: the cycle was divided from one solar noon to the next. */
    POLAR_DAY,

    /** The Sun never rose: the cycle was divided from one solar noon to the next. */
    POLAR_NIGHT,
}

/**
 * A full turn of the sundial: sunrise to the following sunrise, cut into
 * twelve daylight parts and twelve night parts.
 */
data class SundialCycle(
    val location: GeoLocation,
    val config: SundialConfig,
    val startMillis: Long,
    val endMillis: Long,
    val sunriseMillis: Long,
    val sunsetMillis: Long,
    val nextSunriseMillis: Long,
    val solarNoonMillis: Long,
    val solarMidnightMillis: Long,
    val segments: List<PeriodSegment>,
    val quality: CycleQuality,
) {
    init {
        require(segments.size == 24) { "a cycle must have exactly 24 segments, got ${segments.size}" }
    }

    val dayLengthMillis: Long get() = sunsetMillis - sunriseMillis
    val nightLengthMillis: Long get() = nextSunriseMillis - sunsetMillis

    /** Average length of one of the twelve daylight parts. */
    val dayHourMillis: Long get() = dayLengthMillis / 12
    /** Average length of one of the twelve night parts. */
    val nightHourMillis: Long get() = nightLengthMillis / 12

    fun segmentOf(period: SundialPeriod): PeriodSegment = segments[period.index]

    fun segmentAt(epochMillis: Long): PeriodSegment? = segments.firstOrNull { epochMillis in it }

    fun contains(epochMillis: Long): Boolean = epochMillis >= startMillis && epochMillis < endMillis

    /** 0.0 at the opening sunrise, 1.0 at the closing sunrise. */
    fun progressAt(epochMillis: Long): Float {
        val span = endMillis - startMillis
        if (span <= 0L) return 0f
        return ((epochMillis - startMillis).toDouble() / span).coerceIn(0.0, 1.0).toFloat()
    }

    fun isDaylightAt(epochMillis: Long): Boolean =
        epochMillis >= sunriseMillis && epochMillis < sunsetMillis
}

/** The live reading a clock face needs: where we are now, and what comes next. */
data class SundialNow(
    val cycle: SundialCycle,
    val nowMillis: Long,
    val current: PeriodSegment,
    val next: PeriodSegment,
) {
    val period: SundialPeriod get() = current.period
    val progress: Float get() = current.progressAt(nowMillis)
    val remainingMillis: Long get() = (current.endMillis - nowMillis).coerceAtLeast(0L)
    val elapsedMillis: Long get() = (nowMillis - current.startMillis).coerceAtLeast(0L)
    val isDaylight: Boolean get() = cycle.isDaylightAt(nowMillis)
}
