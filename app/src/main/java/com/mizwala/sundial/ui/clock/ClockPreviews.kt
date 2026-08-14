package com.mizwala.sundial.ui.clock

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mizwala.core.engine.ActivityPlanner
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.engine.SundialCalculator
import com.mizwala.core.model.GeoLocation
import com.mizwala.sundial.data.AppSettings
import com.mizwala.sundial.ui.ClockUiState
import com.mizwala.sundial.ui.theme.MizwalaTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Previews for Android Studio.
 *
 * The whole model is a pure function of a location and an instant, so a preview needs no
 * fakes: these are the real seasonal hours for Riyadh on the two solstices, and the
 * difference between the two is exactly what the app exists to show.
 */
private fun sampleState(
    location: GeoLocation = GeoLocation.RIYADH,
    year: Int = 2025,
    month: Int = 6,
    day: Int = 21,
    hour: Int = 10,
    minute: Int = 30,
): ClockUiState {
    val settings = AppSettings(location = location)
    val instant = ZonedDateTime.of(
        LocalDate.of(year, month, day),
        LocalTime.of(hour, minute),
        ZoneId.of(location.timeZoneId),
    ).toInstant().toEpochMilli()

    val now = SundialCalculator(location, settings.sundialConfig).nowAt(instant)
    return ClockUiState(
        settings = settings,
        now = now,
        activities = ActivityPlanner.plan(now.cycle, ActivityWindow.DEFAULTS),
    )
}

@Preview(name = "Riyadh · summer morning", showBackground = true, heightDp = 900)
@Composable
private fun ClockSummerPreview() {
    val state = sampleState(month = 6, day = 21, hour = 10)
    MizwalaTheme(isNight = state.isNight) {
        ClockScreen(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Preview(name = "Riyadh · winter afternoon", showBackground = true, heightDp = 900)
@Composable
private fun ClockWinterPreview() {
    val state = sampleState(month = 12, day = 21, hour = 15)
    MizwalaTheme(isNight = state.isNight) {
        ClockScreen(state = state, modifier = Modifier.fillMaxSize())
    }
}

@Preview(name = "Makkah · deep night", showBackground = true, heightDp = 900)
@Composable
private fun ClockNightPreview() {
    val state = sampleState(location = GeoLocation.MAKKAH, month = 9, day = 22, hour = 1)
    MizwalaTheme(isNight = state.isNight) {
        ClockScreen(state = state, modifier = Modifier.fillMaxSize())
    }
}
