package com.mizwala.sundial.ui.clock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizwala.core.engine.PlannedActivity
import com.mizwala.core.model.Anchor
import com.mizwala.core.model.SundialCycle
import com.mizwala.core.model.SundialPeriod
import com.mizwala.sundial.ui.theme.SkyPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * The sundial face.
 *
 * One full turn is one cycle, sunrise to the next sunrise, and *time is mapped to angle
 * linearly*. That single decision is what makes the seasonal hours visible: solar noon sits
 * at the top and solar midnight at the bottom, so in summer the bright daylight arc visibly
 * swallows more than half the circle, and in winter it shrinks. The twenty-four parts are
 * drawn at their true angular width, so their unequal lengths are the picture, not a caption.
 */
@Composable
fun SundialDial(
    cycle: SundialCycle,
    nowMillis: Long,
    activities: List<PlannedActivity>,
    ink: Color,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 30.dp,
    content: @Composable () -> Unit = {},
) {
    val textMeasurer = rememberTextMeasurer()
    // The marker eases towards the current angle so a settings change slides rather than jumps.
    val sweepFraction by animateFloatAsState(
        targetValue = cycle.progressAt(nowMillis),
        label = "sundial-sweep",
    )

    Box(modifier = modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val ring = ringWidth.toPx()
            val outerPadding = 22.dp.toPx()
            val radius = size.minDimension / 2f - ring / 2f - outerPadding
            val centre = Offset(size.width / 2f, size.height / 2f)
            val geometry = DialGeometry(cycle, centre, radius, ring)

            drawSegments(geometry, nowMillis)
            drawBoundaryTicks(geometry, ink)
            drawActivityBand(geometry, activities)
            drawHourNumbers(geometry, textMeasurer)
            drawAnchorLabels(geometry, textMeasurer, ink)
            drawNowMarker(geometry, cycle, sweepFraction, ink)
        }
        content()
    }
}

/** Maps instants on the dial to angles and points. */
private class DialGeometry(
    val cycle: SundialCycle,
    val centre: Offset,
    val radius: Float,
    val ring: Float,
) {
    private val spanMillis = (cycle.endMillis - cycle.startMillis).toFloat()

    /** Canvas degrees: 0 points right, positive turns clockwise, noon sits at the top. */
    fun angleOf(epochMillis: Long): Float =
        -90f + ((epochMillis - cycle.solarNoonMillis).toFloat() / spanMillis) * 360f

    fun sweepOf(durationMillis: Long): Float = (durationMillis.toFloat() / spanMillis) * 360f

    fun pointAt(angleDegrees: Float, atRadius: Float): Offset {
        val radians = Math.toRadians(angleDegrees.toDouble())
        return Offset(
            x = centre.x + (cos(radians) * atRadius).toFloat(),
            y = centre.y + (sin(radians) * atRadius).toFloat(),
        )
    }

    fun arcTopLeft(atRadius: Float): Offset = Offset(centre.x - atRadius, centre.y - atRadius)

    fun arcSize(atRadius: Float): Size = Size(atRadius * 2, atRadius * 2)
}

/** The twenty-four coloured arcs: each one painted the colour of the sky during that period. */
private fun DrawScope.drawSegments(geometry: DialGeometry, nowMillis: Long) {
    geometry.cycle.segments.forEach { segment ->
        val isCurrent = nowMillis in segment
        val colour = SkyPalette.skyColor(segment.period)
        val stroke = if (isCurrent) geometry.ring * 1.22f else geometry.ring

        drawArc(
            color = if (isCurrent) colour else colour.copy(alpha = 0.82f),
            startAngle = geometry.angleOf(segment.startMillis),
            sweepAngle = geometry.sweepOf(segment.durationMillis),
            useCenter = false,
            topLeft = geometry.arcTopLeft(geometry.radius),
            size = geometry.arcSize(geometry.radius),
            style = Stroke(width = stroke),
        )

        if (isCurrent) {
            // A soft outline lifts the live period off the ring without changing its colour.
            drawArc(
                color = Color.White.copy(alpha = 0.35f),
                startAngle = geometry.angleOf(segment.startMillis),
                sweepAngle = geometry.sweepOf(segment.durationMillis),
                useCenter = false,
                topLeft = geometry.arcTopLeft(geometry.radius + stroke / 2f),
                size = geometry.arcSize(geometry.radius + stroke / 2f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/**
 * A tick at every boundary, drawn long and solid where the boundary is a real solar event
 * and short and faint where it was interpolated. The eye can therefore tell at a glance
 * which lines the Sun itself drew.
 */
private fun DrawScope.drawBoundaryTicks(geometry: DialGeometry, ink: Color) {
    geometry.cycle.segments.forEach { segment ->
        val anchored = segment.period.anchor == Anchor.SOLAR_EVENT
        val angle = geometry.angleOf(segment.startMillis)
        val inner = geometry.radius - geometry.ring / 2f - if (anchored) 6.dp.toPx() else 0f
        val outer = geometry.radius + geometry.ring / 2f + if (anchored) 6.dp.toPx() else 0f

        drawLine(
            color = ink.copy(alpha = if (anchored) 0.55f else 0.22f),
            start = geometry.pointAt(angle, inner),
            end = geometry.pointAt(angle, outer),
            strokeWidth = if (anchored) 2.dp.toPx() else 1.dp.toPx(),
        )
    }
}

/** A thin inner ring showing where work, study and sleep fall in this cycle. */
private fun DrawScope.drawActivityBand(geometry: DialGeometry, activities: List<PlannedActivity>) {
    if (activities.isEmpty()) return
    val bandWidth = 7.dp.toPx()
    val bandRadius = geometry.radius - geometry.ring / 2f - 12.dp.toPx() - bandWidth / 2f

    activities.forEachIndexed { index, activity ->
        val offsetRadius = bandRadius - index * (bandWidth + 3.dp.toPx())
        drawArc(
            color = activity.kind.accent.copy(alpha = 0.85f),
            startAngle = geometry.angleOf(activity.startMillis),
            sweepAngle = geometry.sweepOf(activity.durationMillis),
            useCenter = false,
            topLeft = geometry.arcTopLeft(offsetRadius),
            size = geometry.arcSize(offsetRadius),
            style = Stroke(width = bandWidth),
        )
    }
}

/**
 * The hour number inside each arc, drawn upright rather than rotated. Rotated labels look
 * elegant and read badly; on a clock the number has to be legible at a glance.
 */
private fun DrawScope.drawHourNumbers(geometry: DialGeometry, measurer: TextMeasurer) {
    val labelRadius = geometry.radius
    geometry.cycle.segments.forEach { segment ->
        val sweep = geometry.sweepOf(segment.durationMillis)
        if (sweep < MIN_SWEEP_FOR_LABEL) return@forEach

        val midAngle = geometry.angleOf(segment.startMillis) + sweep / 2f
        val layout = measurer.measure(
            text = segment.period.ordinalInHalf.toString(),
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = contrastInk(segment.period),
            ),
        )
        val point = geometry.pointAt(midAngle, labelRadius)
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(point.x - layout.size.width / 2f, point.y - layout.size.height / 2f),
        )
    }
}

/** The four names everyone navigates by, placed outside the ring. */
private fun DrawScope.drawAnchorLabels(geometry: DialGeometry, measurer: TextMeasurer, ink: Color) {
    val labelled = listOf(
        SundialPeriod.DHAHEERAH,
        SundialPeriod.GHUROOB,
        SundialPeriod.ZILLAH,
        SundialPeriod.SHUROOQ,
    )
    val labelRadius = geometry.radius + geometry.ring / 2f + 13.dp.toPx()

    labelled.forEach { period ->
        val segment = geometry.cycle.segmentOf(period)
        // الغروب is the moment the disc vanishes, so it is labelled at the end of its arc;
        // the others name the instant their arc begins.
        val instant = if (period == SundialPeriod.GHUROOB) segment.endMillis else segment.startMillis
        val angle = geometry.angleOf(instant)
        val layout = measurer.measure(
            text = period.nameAr,
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = ink.copy(alpha = 0.8f)),
        )
        val point = geometry.pointAt(angle, labelRadius)
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(point.x - layout.size.width / 2f, point.y - layout.size.height / 2f),
        )
    }
}

/** The Sun's own position on the dial, with a hand back to the centre. */
private fun DrawScope.drawNowMarker(
    geometry: DialGeometry,
    cycle: SundialCycle,
    sweepFraction: Float,
    ink: Color,
) {
    val nowMillis = cycle.startMillis + ((cycle.endMillis - cycle.startMillis) * sweepFraction).toLong()
    val angle = geometry.angleOf(nowMillis)
    val point = geometry.pointAt(angle, geometry.radius)
    val daylight = cycle.isDaylightAt(nowMillis)

    drawLine(
        color = ink.copy(alpha = 0.28f),
        start = geometry.centre,
        end = geometry.pointAt(angle, geometry.radius - geometry.ring / 2f - 4.dp.toPx()),
        strokeWidth = 1.5.dp.toPx(),
    )

    val markerColour = if (daylight) Color(0xFFFFF3C4) else Color(0xFFDCE6FF)
    drawCircle(color = markerColour.copy(alpha = 0.30f), radius = 15.dp.toPx(), center = point)
    drawCircle(color = markerColour, radius = 7.dp.toPx(), center = point)
    drawCircle(
        color = if (daylight) Color(0xFFCE8A2C) else Color(0xFF35406B),
        radius = 7.dp.toPx(),
        center = point,
        style = Stroke(width = 1.5.dp.toPx()),
    )
}

/** Ink that reads on top of a given period's arc colour. */
private fun contrastInk(period: SundialPeriod): Color {
    val sky = SkyPalette.skyColor(period)
    return if (sky.luminanceApprox > 0.45f) Color(0xFF4A3415) else Color(0xFFDCE3F5)
}

private val Color.luminanceApprox: Float get() = 0.299f * red + 0.587f * green + 0.114f * blue

/** Below this angular width a number would collide with its neighbours. */
private const val MIN_SWEEP_FOR_LABEL = 7f
