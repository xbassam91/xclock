package com.mizwala.core.astro

import com.mizwala.core.model.GeoLocation
import kotlin.math.abs

/** Direction in which the Sun crosses an altitude threshold. */
enum class CrossingDirection { ASCENDING, DESCENDING }

/**
 * Finds the instants at which the Sun reaches particular positions for a fixed location.
 *
 * Instead of inverting the hour-angle equation analytically (which needs a special case for
 * every polar edge condition), we sample the altitude curve and bisect the sign change.
 * The curve is smooth and monotonic between transit and nadir, so a one-minute scan can
 * never miss a crossing, and the bisection converges to millisecond precision.
 */
class SolarEvents(private val location: GeoLocation) {

    private val latitude = location.latitudeDeg
    private val longitude = location.longitudeDeg

    /** Geometric altitude of the Sun's centre, in degrees. */
    fun altitudeDeg(epochMillis: Long): Double =
        SolarMath.altitudeDeg(epochMillis, latitude, longitude)

    fun azimuthDeg(epochMillis: Long): Double =
        SolarMath.azimuthDeg(epochMillis, latitude, longitude)

    /** Altitude threshold that marks the upper rim of the Sun touching the visible horizon. */
    fun sunriseAltitudeDeg(refractionDeg: Double = STANDARD_REFRACTION_DEG): Double =
        refractionDeg + SolarMath.horizonDipDeg(location.elevationMeters)

    /**
     * The solar transit (local solar noon) closest to [aroundMillis].
     * Always within +/- 12 hours of the argument, whatever the longitude or date line.
     */
    fun nearestTransit(aroundMillis: Long): Long {
        val dayStart = SolarMath.utcDayStart(aroundMillis)
        var transit = SolarMath.timeOfHourAngle(dayStart, longitude, 0.0)
        if (transit - aroundMillis > HALF_DAY_MILLIS) {
            transit = SolarMath.timeOfHourAngle(dayStart - DAY_MILLIS, longitude, 0.0)
        } else if (aroundMillis - transit > HALF_DAY_MILLIS) {
            transit = SolarMath.timeOfHourAngle(dayStart + DAY_MILLIS, longitude, 0.0)
        }
        return transit
    }

    /** The solar nadir (local solar midnight) that follows [transitMillis]. */
    fun nadirAfter(transitMillis: Long): Long {
        val dayStart = SolarMath.utcDayStart(transitMillis)
        var nadir = SolarMath.timeOfHourAngle(dayStart, longitude, 180.0)
        if (nadir <= transitMillis) nadir = SolarMath.timeOfHourAngle(dayStart + DAY_MILLIS, longitude, 180.0)
        if (nadir - transitMillis > DAY_MILLIS) nadir -= DAY_MILLIS
        return nadir
    }

    /** Sun declination at the given instant, used by the shadow-length rule. */
    fun declinationDeg(epochMillis: Long): Double =
        SolarMath.solarCoordinatesAt(epochMillis).declinationDeg

    /**
     * Sunrise preceding [transitMillis], or null during polar day / polar night when the
     * Sun never crosses the horizon.
     */
    fun sunriseBefore(transitMillis: Long, refractionDeg: Double = STANDARD_REFRACTION_DEG): Long? =
        findCrossing(
            fromMillis = transitMillis - HALF_DAY_MILLIS,
            toMillis = transitMillis,
            targetAltitudeDeg = sunriseAltitudeDeg(refractionDeg),
            direction = CrossingDirection.ASCENDING,
        )

    /** Sunset following [transitMillis], or null during polar day / polar night. */
    fun sunsetAfter(transitMillis: Long, refractionDeg: Double = STANDARD_REFRACTION_DEG): Long? =
        findCrossing(
            fromMillis = transitMillis,
            toMillis = transitMillis + HALF_DAY_MILLIS,
            targetAltitudeDeg = sunriseAltitudeDeg(refractionDeg),
            direction = CrossingDirection.DESCENDING,
        )

    /**
     * The moment after [transitMillis] at which every upright object casts a shadow equal to
     * `shadowFactor` times its own height plus the shadow it cast at noon.
     */
    fun shadowRuleTime(transitMillis: Long, sunsetMillis: Long, shadowFactor: Double): Long? {
        val target = SolarMath.shadowRuleAltitudeDeg(
            latitudeDeg = latitude,
            declinationDeg = declinationDeg(transitMillis),
            shadowFactor = shadowFactor,
        )
        return findCrossing(transitMillis, sunsetMillis, target, CrossingDirection.DESCENDING)
    }

    /**
     * First instant in `[fromMillis, toMillis]` at which the Sun's altitude crosses
     * [targetAltitudeDeg] in the requested direction, or null if it never does.
     */
    fun findCrossing(
        fromMillis: Long,
        toMillis: Long,
        targetAltitudeDeg: Double,
        direction: CrossingDirection,
        scanStepMillis: Long = SCAN_STEP_MILLIS,
    ): Long? {
        if (toMillis <= fromMillis) return null
        var previousTime = fromMillis
        var previousDelta = altitudeDeg(previousTime) - targetAltitudeDeg

        var time = fromMillis + scanStepMillis
        while (previousTime < toMillis) {
            if (time > toMillis) time = toMillis
            val delta = altitudeDeg(time) - targetAltitudeDeg
            val crossed = when (direction) {
                CrossingDirection.ASCENDING -> previousDelta < 0.0 && delta >= 0.0
                CrossingDirection.DESCENDING -> previousDelta > 0.0 && delta <= 0.0
            }
            if (crossed) return bisect(previousTime, time, targetAltitudeDeg, direction)
            if (time >= toMillis) return null
            previousTime = time
            previousDelta = delta
            time += scanStepMillis
        }
        return null
    }

    private fun bisect(
        lowMillis: Long,
        highMillis: Long,
        targetAltitudeDeg: Double,
        direction: CrossingDirection,
    ): Long {
        var low = lowMillis
        var high = highMillis
        repeat(BISECTION_STEPS) {
            if (high - low <= 1L) return low
            val mid = low + (high - low) / 2
            val delta = altitudeDeg(mid) - targetAltitudeDeg
            val midIsBefore = when (direction) {
                CrossingDirection.ASCENDING -> delta < 0.0
                CrossingDirection.DESCENDING -> delta > 0.0
            }
            if (midIsBefore) low = mid else high = mid
        }
        return high
    }

    /** True when the Sun stays above the horizon for the whole solar day around [transitMillis]. */
    fun isPolarDay(transitMillis: Long): Boolean =
        altitudeDeg(nadirAfter(transitMillis)) > sunriseAltitudeDeg()

    /** True when the Sun stays below the horizon for the whole solar day around [transitMillis]. */
    fun isPolarNight(transitMillis: Long): Boolean =
        altitudeDeg(transitMillis) < sunriseAltitudeDeg()

    companion object {
        /** Refraction plus the Sun's semi-diameter: the rim touches the horizon at -0.833 deg. */
        const val STANDARD_REFRACTION_DEG = -0.833

        private const val DAY_MILLIS = 86_400_000L
        private const val HALF_DAY_MILLIS = DAY_MILLIS / 2
        private const val SCAN_STEP_MILLIS = 60_000L
        private const val BISECTION_STEPS = 48

        /** Convenience used by tests and diagnostics. */
        fun minutesBetween(fromMillis: Long, toMillis: Long): Double =
            abs(toMillis - fromMillis) / 60_000.0
    }
}
