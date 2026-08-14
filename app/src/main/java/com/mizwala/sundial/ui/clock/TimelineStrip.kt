package com.mizwala.sundial.ui.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizwala.core.model.SundialCycle
import com.mizwala.core.model.SundialPeriod
import com.mizwala.sundial.ui.theme.SkyPalette

/**
 * The horizontal reading of the same cycle: twenty-four blocks whose *widths* are their real
 * durations. Next to the dial it makes the point plainly - a summer daylight block is visibly
 * wider than a winter one, and the blocks inside one half are not equal to each other either.
 *
 * The strip is pinned left-to-right even in Arabic, so that it runs the same way round as the
 * dial's hand: sunrise on the left, noon at the top of the dial, sunset on the right. Mirroring
 * it for RTL would have the two views disagree about which way the Sun travels.
 */
@Composable
fun TimelineStrip(
    cycle: SundialCycle,
    nowMillis: Long,
    ink: Color,
    mutedInk: Color,
    modifier: Modifier = Modifier,
    onPeriodClick: (SundialPeriod) -> Unit = {},
) {
    val span = (cycle.endMillis - cycle.startMillis).toFloat()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                cycle.segments.forEach { segment ->
                    val isCurrent = nowMillis in segment
                    val sky = SkyPalette.skyColor(segment.period)
                    Box(
                        modifier = Modifier
                            .weight(segment.durationMillis / span)
                            .fillMaxHeight()
                            .background(if (isCurrent) sky else sky.copy(alpha = 0.72f))
                            .clickable { onPeriodClick(segment.period) },
                    ) {
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(Color.White.copy(alpha = 0.9f)),
                            )
                        }
                    }
                }
            }

            AnchorLabels(cycle = cycle, span = span, ink = ink, mutedInk = mutedInk)
        }
    }
}

/**
 * Names the four moments the strip is built around, each sitting at its true proportional
 * position rather than at an evenly spaced tick.
 */
@Composable
private fun AnchorLabels(cycle: SundialCycle, span: Float, ink: Color, mutedInk: Color) {
    val anchors = listOf(
        SundialPeriod.SHUROOQ to cycle.sunriseMillis,
        SundialPeriod.DHAHEERAH to cycle.solarNoonMillis,
        SundialPeriod.GHUROOB to cycle.sunsetMillis,
        SundialPeriod.ZILLAH to cycle.solarMidnightMillis,
    )

    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        anchors.forEachIndexed { index, (period, instant) ->
            val nextInstant = anchors.getOrNull(index + 1)?.second ?: cycle.endMillis
            Box(
                modifier = Modifier.weight(((nextInstant - instant) / span).coerceAtLeast(0.05f)),
            ) {
                Text(
                    text = period.nameAr,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = ink.copy(alpha = 0.78f),
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
        }
        Text(
            text = SundialPeriod.SHUROOQ.nameAr,
            fontSize = 10.sp,
            color = mutedInk,
        )
    }
}
