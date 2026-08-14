package com.mizwala.core.astro

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Low level solar position maths, following the NOAA Solar Calculator equations.
 *
 * Everything here is pure arithmetic on epoch milliseconds: no Android, no time zones,
 * no I/O. That keeps the whole model unit-testable on a plain JVM.
 *
 * Accuracy is roughly +/- 1 minute for sunrise/sunset at temperate latitudes, which is
 * far below the resolution a human perceives when watching a shadow move.
 */
object SolarMath {

    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val DEG = Math.PI / 180.0

    /** Julian Day number for an instant given as Unix epoch milliseconds (UTC). */
    fun julianDay(epochMillis: Long): Double = epochMillis / MILLIS_PER_DAY + 2_440_587.5

    /** Julian centuries since J2000.0. */
    fun julianCentury(julianDay: Double): Double = (julianDay - 2_451_545.0) / 36_525.0

    fun julianCenturyOf(epochMillis: Long): Double = julianCentury(julianDay(epochMillis))

    /**
     * Sun declination and equation of time for a moment in time.
     *
     * @param t Julian centuries since J2000.0
     */
    fun solarCoordinates(t: Double): SolarCoordinates {
        // Geometric mean longitude / anomaly of the Sun (degrees).
        val meanLongitude = normalizeDegrees(280.46646 + t * (36_000.76983 + 0.0003032 * t))
        val meanAnomaly = 357.52911 + t * (35_999.05029 - 0.0001537 * t)

        val eccentricity = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        // Equation of the centre.
        val centre = sin(meanAnomaly * DEG) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * meanAnomaly * DEG) * (0.019993 - 0.000101 * t) +
            sin(3 * meanAnomaly * DEG) * 0.000289

        val trueLongitude = meanLongitude + centre

        // Apparent longitude corrects for nutation and aberration.
        val omega = 125.04 - 1_934.136 * t
        val apparentLongitude = trueLongitude - 0.00569 - 0.00478 * sin(omega * DEG)

        val meanObliquity = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliquity = meanObliquity + 0.00256 * cos(omega * DEG)

        val declination = asin(sin(obliquity * DEG) * sin(apparentLongitude * DEG)) / DEG

        // Equation of time, in minutes.
        val varY = tan(obliquity * DEG / 2.0).let { it * it }
        val equationOfTime = 4.0 / DEG * (
            varY * sin(2 * meanLongitude * DEG) -
                2 * eccentricity * sin(meanAnomaly * DEG) +
                4 * eccentricity * varY * sin(meanAnomaly * DEG) * cos(2 * meanLongitude * DEG) -
                0.5 * varY * varY * sin(4 * meanLongitude * DEG) -
                1.25 * eccentricity * eccentricity * sin(2 * meanAnomaly * DEG)
            )

        return SolarCoordinates(
            declinationDeg = declination,
            equationOfTimeMinutes = equationOfTime,
            apparentLongitudeDeg = normalizeDegrees(apparentLongitude),
        )
    }

    fun solarCoordinatesAt(epochMillis: Long): SolarCoordinates =
        solarCoordinates(julianCenturyOf(epochMillis))

    /**
     * Local hour angle of the Sun in degrees, normalised to [-180, 180).
     * Negative before local solar noon, zero at noon, positive after.
     */
    fun hourAngleDeg(epochMillis: Long, longitudeDeg: Double, equationOfTimeMinutes: Double): Double {
        val minutesUtc = floorMod(epochMillis.toDouble(), MILLIS_PER_DAY) / 60_000.0
        val trueSolarTimeMinutes = minutesUtc + equationOfTimeMinutes + 4.0 * longitudeDeg
        return normalizeDegreesSigned(trueSolarTimeMinutes / 4.0 - 180.0)
    }

    /**
     * Geometric altitude of the Sun's centre above the horizon, in degrees.
     * Atmospheric refraction is *not* applied; thresholds used by this app
     * (-0.833 for the rim, -6/-12/-18 for twilight) are all geometric by convention.
     */
    fun altitudeDeg(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): Double {
        val coords = solarCoordinatesAt(epochMillis)
        return altitudeDeg(epochMillis, latitudeDeg, longitudeDeg, coords)
    }

    fun altitudeDeg(
        epochMillis: Long,
        latitudeDeg: Double,
        longitudeDeg: Double,
        coords: SolarCoordinates,
    ): Double {
        val hourAngle = hourAngleDeg(epochMillis, longitudeDeg, coords.equationOfTimeMinutes)
        val lat = latitudeDeg * DEG
        val dec = coords.declinationDeg * DEG
        val sinAltitude = sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(hourAngle * DEG)
        return asin(sinAltitude.coerceIn(-1.0, 1.0)) / DEG
    }

    /** Azimuth of the Sun in degrees, measured clockwise from true north. */
    fun azimuthDeg(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): Double {
        val coords = solarCoordinatesAt(epochMillis)
        val hourAngle = hourAngleDeg(epochMillis, longitudeDeg, coords.equationOfTimeMinutes) * DEG
        val lat = latitudeDeg * DEG
        val dec = coords.declinationDeg * DEG
        val y = sin(hourAngle)
        val x = cos(hourAngle) * sin(lat) - tan(dec) * cos(lat)
        return normalizeDegrees(Math.atan2(y, x) / DEG + 180.0)
    }

    /**
     * Instant at which the Sun reaches a given hour angle on the UTC day containing
     * [dayStartUtcMillis]. Hour angle 0 is solar noon (transit); 180 is solar midnight.
     *
     * Solved by two fixed-point iterations on the equation of time, which converges to
     * well under a second.
     */
    fun timeOfHourAngle(dayStartUtcMillis: Long, longitudeDeg: Double, hourAngleDeg: Double): Long {
        var result = dayStartUtcMillis + ((720.0 - 4.0 * longitudeDeg + 4.0 * hourAngleDeg) * 60_000.0).toLong()
        repeat(3) {
            val eq = solarCoordinatesAt(result).equationOfTimeMinutes
            result = dayStartUtcMillis +
                ((720.0 - 4.0 * longitudeDeg - eq + 4.0 * hourAngleDeg) * 60_000.0).toLong()
        }
        return result
    }

    /** Start of the UTC day containing [epochMillis]. */
    fun utcDayStart(epochMillis: Long): Long =
        Math.floorDiv(epochMillis, 86_400_000L) * 86_400_000L

    /**
     * Dip of the horizon caused by the observer standing [elevationMeters] above sea level,
     * expressed as a negative altitude offset in degrees.
     */
    fun horizonDipDeg(elevationMeters: Double): Double {
        if (elevationMeters <= 0.0) return 0.0
        val earthRadius = 6_371_000.0
        return -acos(earthRadius / (earthRadius + elevationMeters)) / DEG
    }

    /**
     * Altitude at which an upright object casts a shadow of
     * `shadowFactor * height + noonShadow`, i.e. the classical `asr` rule.
     *
     * @param shadowFactor 1.0 for the majority opinion, 2.0 for the Hanafi opinion.
     * @param declinationDeg Sun declination at local noon.
     */
    fun shadowRuleAltitudeDeg(latitudeDeg: Double, declinationDeg: Double, shadowFactor: Double): Double {
        val zenithAtNoon = abs(latitudeDeg - declinationDeg) * DEG
        val cotangent = shadowFactor + tan(zenithAtNoon)
        return atan(1.0 / cotangent) / DEG
    }

    fun normalizeDegrees(value: Double): Double = floorMod(value, 360.0)

    fun normalizeDegreesSigned(value: Double): Double = floorMod(value + 180.0, 360.0) - 180.0

    private fun floorMod(value: Double, modulus: Double): Double {
        val result = value % modulus
        return if (result < 0) result + modulus else result
    }
}

/** Sun declination and equation of time at a moment in time. */
data class SolarCoordinates(
    val declinationDeg: Double,
    val equationOfTimeMinutes: Double,
    val apparentLongitudeDeg: Double,
)
