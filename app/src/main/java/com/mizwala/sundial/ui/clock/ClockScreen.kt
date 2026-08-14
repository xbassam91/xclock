package com.mizwala.sundial.ui.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizwala.core.engine.ActivityKind
import com.mizwala.core.engine.PlannedActivity
import com.mizwala.core.model.CycleQuality
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.SundialFormat
import com.mizwala.core.model.SundialPeriod
import com.mizwala.sundial.R
import com.mizwala.sundial.data.localeFor
import com.mizwala.sundial.ui.ClockUiState
import com.mizwala.sundial.ui.theme.SkyPalette
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun ClockScreen(
    state: ClockUiState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onPeriodClick: (SundialPeriod) -> Unit = {},
) {
    val now = state.now
    val cycle = now.cycle
    val zone = state.settings.location.timeZoneId
    val locale = localeFor(state.settings.language)

    val (overhead, horizon) = SkyPalette.backgroundGradient(now.period, now.progress)
    val ink = SkyPalette.inkOn(horizon)
    val mutedInk = SkyPalette.mutedInkOn(horizon)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(overhead, horizon))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))

            LocationHeader(
                placeName = state.settings.location.displayName(),
                dateText = formatDate(cycle.startMillis, zone, locale),
                ink = ink,
                mutedInk = mutedInk,
            )

            if (cycle.quality != CycleQuality.NORMAL) {
                Spacer(Modifier.height(10.dp))
                QualityBanner(quality = cycle.quality, ink = ink)
            }

            Spacer(Modifier.height(4.dp))

            SundialDial(
                cycle = cycle,
                nowMillis = now.nowMillis,
                activities = state.activities,
                ink = ink,
            ) {
                DialCentre(state = state, ink = ink, mutedInk = mutedInk)
            }

            Spacer(Modifier.height(6.dp))

            SeasonalHourSummary(state = state, ink = ink, mutedInk = mutedInk, ground = horizon)

            Spacer(Modifier.height(18.dp))

            TimelineStrip(
                cycle = cycle,
                nowMillis = now.nowMillis,
                ink = ink,
                mutedInk = mutedInk,
                onPeriodClick = onPeriodClick,
            )

            Spacer(Modifier.height(18.dp))

            ActivityCards(state = state, ink = ink, mutedInk = mutedInk)

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LocationHeader(placeName: String, dateText: String, ink: Color, mutedInk: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = mutedInk,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(text = placeName, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        Text(text = dateText, color = mutedInk, fontSize = 12.sp)
    }
}

/** The live reading in the middle of the dial: which part of the day this is, and what is left of it. */
@Composable
private fun DialCentre(state: ClockUiState, ink: Color, mutedInk: Color) {
    val now = state.now
    val locale = localeFor(state.settings.language)
    val zone = state.settings.location.timeZoneId

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(0.56f),
    ) {
        Text(
            text = stringResource(
                if (now.isDaylight) R.string.day_hour_ordinal else R.string.night_hour_ordinal,
                now.period.ordinalInHalf,
            ),
            color = mutedInk,
            fontSize = 12.sp,
        )

        Text(
            text = now.period.nameAr,
            color = ink,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = SundialFormat.clockWithSeconds(now.nowMillis, zone, locale),
            color = mutedInk,
            fontSize = 15.sp,
        )

        Spacer(Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { now.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = ink.copy(alpha = 0.85f),
            trackColor = ink.copy(alpha = 0.16f),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(
                R.string.remaining_until_next,
                SundialFormat.duration(now.remainingMillis, locale),
                now.next.period.nameAr,
            ),
            color = mutedInk,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Sunrise, sunset, and the two numbers that make this clock different from a normal one. */
@Composable
private fun SeasonalHourSummary(state: ClockUiState, ink: Color, mutedInk: Color, ground: Color) {
    val cycle = state.now.cycle
    val zone = state.settings.location.timeZoneId
    val locale = localeFor(state.settings.language)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SummaryCell(
            label = stringResource(R.string.sunrise),
            value = SundialFormat.clock(cycle.sunriseMillis, zone, locale),
            ink = ink,
            mutedInk = mutedInk,
        )
        SummaryCell(
            label = stringResource(R.string.day_hour_length),
            value = SundialFormat.minutes(cycle.dayHourMillis, locale),
            ink = ink,
            mutedInk = mutedInk,
            accent = SkyPalette.daylightAccentOn(ground),
        )
        SummaryCell(
            label = stringResource(R.string.night_hour_length),
            value = SundialFormat.minutes(cycle.nightHourMillis, locale),
            ink = ink,
            mutedInk = mutedInk,
            accent = SkyPalette.nightAccentOn(ground),
        )
        SummaryCell(
            label = stringResource(R.string.sunset),
            value = SundialFormat.clock(cycle.sunsetMillis, zone, locale),
            ink = ink,
            mutedInk = mutedInk,
        )
    }
}

@Composable
private fun SummaryCell(
    label: String,
    value: String,
    ink: Color,
    mutedInk: Color,
    accent: Color? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = mutedInk, fontSize = 11.sp)
        Text(
            text = value,
            color = accent ?: ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ActivityCards(state: ClockUiState, ink: Color, mutedInk: Color) {
    val zone = state.settings.location.timeZoneId
    val locale = localeFor(state.settings.language)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.activities.forEach { activity ->
            ActivityRow(
                activity = activity,
                isActive = state.now.nowMillis in activity,
                zone = zone,
                locale = locale,
                ink = ink,
                mutedInk = mutedInk,
            )
        }
    }
}

@Composable
private fun ActivityRow(
    activity: PlannedActivity,
    isActive: Boolean,
    zone: String,
    locale: Locale,
    ink: Color,
    mutedInk: Color,
) {
    val accent = activity.kind.accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ink.copy(alpha = if (isActive) 0.14f else 0.07f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(activity.kind.labelRes),
                color = ink,
                fontSize = 14.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
                text = stringResource(
                    R.string.activity_range,
                    activity.window.startPeriod.nameAr,
                    activity.window.endPeriod.nameAr,
                ),
                color = mutedInk,
                fontSize = 11.sp,
            )
        }
        Text(
            text = SundialFormat.clock(activity.startMillis, zone, locale) +
                " – " + SundialFormat.clock(activity.endMillis, zone, locale),
            color = if (isActive) ink else mutedInk,
            fontSize = 13.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun QualityBanner(quality: CycleQuality, ink: Color) {
    val message = when (quality) {
        CycleQuality.NORMAL -> return
        CycleQuality.PARTIAL_TWILIGHT -> stringResource(R.string.quality_partial_twilight)
        CycleQuality.POLAR_DAY -> stringResource(R.string.quality_polar_day)
        CycleQuality.POLAR_NIGHT -> stringResource(R.string.quality_polar_night)
    }
    Text(
        text = message,
        color = ink.copy(alpha = 0.85f),
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ink.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

internal val ActivityKind.labelRes: Int
    get() = when (this) {
        ActivityKind.WORK -> R.string.activity_work
        ActivityKind.STUDY -> R.string.activity_study
        ActivityKind.SLEEP -> R.string.activity_sleep
    }

internal val ActivityKind.accent: Color
    get() = when (this) {
        ActivityKind.WORK -> SkyPalette.workAccent
        ActivityKind.STUDY -> SkyPalette.studyAccent
        ActivityKind.SLEEP -> SkyPalette.sleepAccent
    }

internal fun GeoLocation.displayName(): String = when {
    nameAr.isNotBlank() -> nameAr
    nameEn.isNotBlank() -> nameEn
    else -> "%.3f, %.3f".format(latitudeDeg, longitudeDeg)
}

private fun formatDate(epochMillis: Long, zoneId: String, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        .withLocale(locale)
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(zoneId)))
