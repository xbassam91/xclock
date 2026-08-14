package com.mizwala.core.engine

import com.mizwala.core.astro.CrossingDirection
import com.mizwala.core.astro.SolarEvents
import com.mizwala.core.model.CycleQuality
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.PeriodSegment
import com.mizwala.core.model.SundialConfig
import com.mizwala.core.model.SundialCycle
import com.mizwala.core.model.SundialNow
import com.mizwala.core.model.SundialPeriod

/**
 * Builds a full sundial cycle - sunrise to the following sunrise - divided into the
 * twenty-four named periods.
 *
 * ## Why the parts are not equal
 *
 * A naive seasonal clock divides daylight by twelve and night by twelve and stops there.
 * That already makes a daylight part longer than sixty minutes in summer, but it makes all
 * twelve daylight parts identical to each other, which is not what the classical names
 * describe: الظهيرة is *the Sun at the meridian*, العصر is *the shadow equal to its object*,
 * الفجر is *the white thread on the eastern horizon*. Those are positions of the Sun, and
 * they do not fall on twelfths.
 *
 * So this calculator pins eleven boundaries to real solar events:
 *
 * | boundary            | opens        | rule                                   |
 * |---------------------|--------------|----------------------------------------|
 * | sunrise             | الشروق        | upper rim on the horizon (-0.833 deg)  |
 * | altitude +5 deg     | البكور        | the Sun a spear's height up            |
 * | solar transit       | الظهيرة       | the Sun in the middle of the sky       |
 * | shadow = object     | العصر         | shadow rule, plus the noon shadow      |
 * | sunset              | الشفق         | the disc gone below the horizon        |
 * | altitude -12 deg    | الغسق         | the red afterglow is gone              |
 * | altitude -18 deg    | العتمة        | no trace of sunlight remains           |
 * | solar nadir         | الزلة         | the exact middle of the night          |
 * | altitude -18 deg up | الفجر         | the true dawn                          |
 * | altitude -12 deg up | الصبح         | dawn light spreading                   |
 * | altitude -6 deg up  | الصباح        | full visibility before the disc rises  |
 *
 * The remaining thirteen boundaries are spread evenly *inside* the anchored intervals, so
 * they still stretch and shrink with the season - they are just not measured independently.
 *
 * The result: in Riyadh in June a daylight part runs around 66 minutes while a night part
 * runs around 54, and within the daylight half الهاجرة and العصر have different lengths
 * from each other, because the Sun moves through them at different rates.
 */
class SundialCalculator(
    val location: GeoLocation,
    val config: SundialConfig = SundialConfig.DEFAULT,
) {
    private val events = SolarEvents(location)

    /** The cycle that contains [nowMillis]. */
    fun cycleAt(nowMillis: Long): SundialCycle {
        var transit = events.nearestTransit(nowMillis)
        // The nearest transit is within 12 hours, so at most one step in either direction
        // is ever needed to land on the cycle that actually contains `now`.
        repeat(3) {
            val cycle = buildCycle(transit)
            if (cycle.contains(nowMillis)) return cycle
            transit = if (nowMillis < cycle.startMillis) {
                events.nearestTransit(transit - DAY_MILLIS)
            } else {
                events.nearestTransit(transit + DAY_MILLIS)
            }
        }
        return buildCycle(transit)
    }

    /** The live reading at [nowMillis]: current period, progress, and what follows. */
    fun nowAt(nowMillis: Long): SundialNow {
        val cycle = cycleAt(nowMillis)
        val current = cycle.segmentAt(nowMillis) ?: cycle.segments.last()
        val next = if (current.period.index < 23) {
            cycle.segments[current.period.index + 1]
        } else {
            cycleAt(cycle.endMillis + 1_000L).segments.first()
        }
        return SundialNow(cycle, nowMillis, current, next)
    }

    /** All period boundaries in the cycle containing [nowMillis], oldest first (25 values). */
    fun boundariesAt(nowMillis: Long): List<Long> {
        val cycle = cycleAt(nowMillis)
        return cycle.segments.map { it.startMillis } + cycle.endMillis
    }

    /** Builds the cycle whose daylight half is centred on [transitMillis]. */
    fun buildCycle(transitMillis: Long): SundialCycle {
        val sunrise = events.sunriseBefore(transitMillis)
        val sunset = events.sunsetAfter(transitMillis)
        val nextTransit = events.nearestTransit(transitMillis + DAY_MILLIS)
        val nextSunrise = events.sunriseBefore(nextTransit)

        if (sunrise == null || sunset == null || nextSunrise == null || nextSunrise <= sunset) {
            return buildPolarCycle(transitMillis)
        }
        return buildNormalCycle(transitMillis, sunrise, sunset, nextSunrise)
    }

    private fun buildNormalCycle(
        transit: Long,
        sunrise: Long,
        sunset: Long,
        nextSunrise: Long,
    ): SundialCycle {
        val nadir = events.nadirAfter(transit)

        // --- daylight anchors -------------------------------------------------------------
        val spear = events.findCrossing(sunrise, transit, config.spearAltitudeDeg, CrossingDirection.ASCENDING)
        val asr = events.shadowRuleTime(transit, sunset, config.shadowRule.factor)

        // --- night anchors ----------------------------------------------------------------
        val redTwilightEnd = events.findCrossing(sunset, nadir, config.redTwilightAltitudeDeg, CrossingDirection.DESCENDING)
        val darknessStart = events.findCrossing(sunset, nadir, config.nightAltitudeDeg, CrossingDirection.DESCENDING)
        val trueDawn = events.findCrossing(nadir, nextSunrise, config.nightAltitudeDeg, CrossingDirection.ASCENDING)
        val dawnLight = events.findCrossing(nadir, nextSunrise, config.redTwilightAltitudeDeg, CrossingDirection.ASCENDING)
        val civilDawn = events.findCrossing(nadir, nextSunrise, config.civilTwilightAltitudeDeg, CrossingDirection.ASCENDING)

        val anchors = mapOf(
            0 to sunrise,           // الشروق
            1 to spear,             // البكور
            5 to transit,           // الظهيرة
            7 to asr,               // العصر
            12 to sunset,           // الشفق
            13 to redTwilightEnd,   // الغسق
            14 to darknessStart,    // العتمة
            17 to nadir,            // الزلة
            21 to trueDawn,         // الفجر
            22 to dawnLight,        // الصبح
            23 to civilDawn,        // الصباح
            24 to nextSunrise,      // end of the cycle
        )

        val boundaries = resolveBoundaries(SEGMENT_COUNT, anchors)
        val everyAnchorFound = anchors.values.none { it == null }

        return SundialCycle(
            location = location,
            config = config,
            startMillis = sunrise,
            endMillis = nextSunrise,
            sunriseMillis = sunrise,
            sunsetMillis = sunset,
            nextSunriseMillis = nextSunrise,
            solarNoonMillis = transit,
            solarMidnightMillis = nadir,
            segments = toSegments(boundaries),
            quality = if (everyAnchorFound) CycleQuality.NORMAL else CycleQuality.PARTIAL_TWILIGHT,
        )
    }

    /**
     * Fallback for latitudes where the Sun does not rise or set on this date.
     *
     * There is no sunrise to anchor to, so the cycle is taken from one solar noon to the
     * next and split into twenty-four equal parts. The names still line up with the Sun's
     * position - الظهيرة is still the meridian, الزلة still the nadir - but the parts are
     * all sixty minutes, and the UI says so plainly rather than pretending otherwise.
     */
    private fun buildPolarCycle(transit: Long): SundialCycle {
        val nadir = events.nadirAfter(transit)
        val nextTransit = events.nearestTransit(transit + DAY_MILLIS)
        // Six hours either side of noon stands in for sunrise and sunset, so consecutive
        // polar cycles still tile without a gap.
        val start = transit - QUARTER_DAY_MILLIS
        val sunset = transit + QUARTER_DAY_MILLIS
        val end = nextTransit - QUARTER_DAY_MILLIS

        val boundaries = LongArray(SEGMENT_COUNT + 1) { index ->
            start + ((end - start) * index) / SEGMENT_COUNT
        }
        // Keep the daylight/night hinge exactly on the modelled sunset.
        boundaries[12] = sunset

        val polarNight = events.isPolarNight(transit)
        return SundialCycle(
            location = location,
            config = config,
            startMillis = start,
            endMillis = end,
            sunriseMillis = start,
            sunsetMillis = sunset,
            nextSunriseMillis = end,
            solarNoonMillis = transit,
            solarMidnightMillis = nadir,
            segments = toSegments(boundaries),
            quality = if (polarNight) CycleQuality.POLAR_NIGHT else CycleQuality.POLAR_DAY,
        )
    }

    private fun toSegments(boundaries: LongArray): List<PeriodSegment> =
        (0 until SEGMENT_COUNT).map { index ->
            PeriodSegment(
                period = SundialPeriod.ofIndex(index),
                startMillis = boundaries[index],
                endMillis = boundaries[index + 1],
            )
        }

    companion object {
        const val SEGMENT_COUNT = 24
        private const val DAY_MILLIS = 86_400_000L
        private const val QUARTER_DAY_MILLIS = DAY_MILLIS / 4

        /**
         * Turns a sparse map of anchor instants into a complete, strictly increasing list of
         * `size + 1` boundaries.
         *
         * Anchors that are missing (a twilight the Sun never reaches at this latitude) or out
         * of order (which the shadow rule can produce in deep winter) are discarded, and the
         * gap they leave is divided evenly between the surviving anchors on either side. That
         * is what keeps the model well defined from the equator to the arctic circle.
         */
        internal fun resolveBoundaries(size: Int, anchors: Map<Int, Long?>): LongArray {
            val first = requireNotNull(anchors[0]) { "the cycle start must be known" }
            val last = requireNotNull(anchors[size]) { "the cycle end must be known" }
            require(last > first) { "the cycle must move forwards in time" }

            val kept = ArrayList<Pair<Int, Long>>(anchors.size)
            kept += 0 to first
            for (index in 1 until size) {
                val candidate = anchors[index] ?: continue
                val (lastIndex, lastTime) = kept.last()
                // Leave at least a millisecond for every segment still to be placed between
                // this anchor and the ones around it, so segments can never invert.
                val minimum = lastTime + (index - lastIndex)
                val maximum = last - (size - index)
                if (candidate in minimum..maximum) kept += index to candidate
            }
            kept += size to last

            val boundaries = LongArray(size + 1)
            for (position in 0 until kept.size - 1) {
                val (startIndex, startTime) = kept[position]
                val (endIndex, endTime) = kept[position + 1]
                val span = endIndex - startIndex
                for (offset in 0 until span) {
                    boundaries[startIndex + offset] = startTime + (endTime - startTime) * offset / span
                }
            }
            boundaries[size] = last
            return boundaries
        }
    }
}
