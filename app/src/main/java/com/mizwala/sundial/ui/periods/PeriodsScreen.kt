package com.mizwala.sundial.ui.periods

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizwala.core.model.Anchor
import com.mizwala.core.model.Half
import com.mizwala.core.model.PeriodSegment
import com.mizwala.core.model.SundialFormat
import com.mizwala.sundial.R
import com.mizwala.sundial.data.localeFor
import com.mizwala.sundial.ui.ClockUiState
import com.mizwala.sundial.ui.theme.SkyPalette

/**
 * The whole table for today: every named period with the clock times it covers, how long it
 * runs, and the rule that governs it. This is where the concept is explained by simply being
 * shown - the durations in the third column are all different, and visibly so.
 */
@Composable
fun PeriodsScreen(
    state: ClockUiState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val now = state.now
    val zone = state.settings.location.timeZoneId
    val locale = localeFor(state.settings.language)

    val (overhead, horizon) = SkyPalette.backgroundGradient(now.period, now.progress)
    val ink = SkyPalette.inkOn(horizon)
    val mutedInk = SkyPalette.mutedInkOn(horizon)

    val listState = rememberLazyListState()
    LaunchedEffect(now.period) {
        // Item 0 is the title, so the period at `index` is item `index + 1`. Scrolling one
        // short of it leaves the row above on screen for context.
        listState.animateScrollToItem(now.period.index)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(overhead, horizon))),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.periods_title),
                        color = ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.periods_subtitle,
                            SundialFormat.minutes(now.cycle.dayHourMillis, locale),
                            SundialFormat.minutes(now.cycle.nightHourMillis, locale),
                        ),
                        color = mutedInk,
                        fontSize = 12.sp,
                    )
                }
            }

            items(now.cycle.segments, key = { it.period.name }) { segment ->
                if (segment.period.index == 0 || segment.period.index == 12) {
                    HalfHeader(
                        half = segment.period.half,
                        ink = ink,
                        mutedInk = mutedInk,
                    )
                }
                PeriodRow(
                    segment = segment,
                    isCurrent = now.nowMillis in segment,
                    zone = zone,
                    locale = locale,
                    ink = ink,
                    mutedInk = mutedInk,
                )
                HorizontalDivider(color = ink.copy(alpha = 0.08f))
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HalfHeader(half: Half, ink: Color, mutedInk: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                if (half == Half.DAY) R.string.half_day_title else R.string.half_night_title,
            ),
            color = ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(
                if (half == Half.DAY) R.string.half_day_range else R.string.half_night_range,
            ),
            color = mutedInk,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun PeriodRow(
    segment: PeriodSegment,
    isCurrent: Boolean,
    zone: String,
    locale: java.util.Locale,
    ink: Color,
    mutedInk: Color,
) {
    val period = segment.period

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) ink.copy(alpha = 0.12f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(12.dp)
                .clip(CircleShape)
                .background(SkyPalette.skyColor(period)),
        )
        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = period.nameAr,
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (period.isDay) R.string.day_hour_ordinal else R.string.night_hour_ordinal,
                        period.ordinalInHalf,
                    ),
                    color = mutedInk,
                    fontSize = 10.sp,
                )
                if (period.anchor == Anchor.SOLAR_EVENT) {
                    Spacer(Modifier.width(6.dp))
                    AnchorBadge(ink = ink)
                }
            }

            Text(
                text = period.ruleAr,
                color = mutedInk,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        Spacer(Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = SundialFormat.clock(segment.startMillis, zone, locale),
                color = ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = SundialFormat.minutes(segment.durationMillis, locale),
                color = mutedInk,
                fontSize = 11.sp,
            )
        }
    }
}

/** Marks the boundaries the Sun sets directly, rather than the ones spread between them. */
@Composable
private fun AnchorBadge(ink: Color) {
    Text(
        text = stringResource(R.string.anchor_badge),
        color = ink.copy(alpha = 0.75f),
        fontSize = 9.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ink.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}
