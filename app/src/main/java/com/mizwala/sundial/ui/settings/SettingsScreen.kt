package com.mizwala.sundial.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mizwala.core.engine.ActivityWindow
import com.mizwala.core.model.GeoLocation
import com.mizwala.core.model.Half
import com.mizwala.core.model.ShadowRule
import com.mizwala.core.model.SundialPeriod
import com.mizwala.sundial.R
import com.mizwala.sundial.data.AppLanguage
import com.mizwala.sundial.data.ThemeMode
import com.mizwala.sundial.ui.ClockUiState
import com.mizwala.sundial.ui.LocationStatus
import com.mizwala.sundial.ui.clock.accent
import com.mizwala.sundial.ui.clock.displayName
import com.mizwala.sundial.ui.clock.labelRes
import com.mizwala.sundial.ui.theme.SkyPalette
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: ClockUiState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onUseDeviceLocation: () -> Unit = {},
    onPickCity: () -> Unit = {},
    onShadowRule: (ShadowRule) -> Unit = {},
    onActivityChange: (ActivityWindow) -> Unit = {},
    onNotifyEveryPeriod: (Boolean) -> Unit = {},
    onThemeMode: (ThemeMode) -> Unit = {},
    onLanguage: (AppLanguage) -> Unit = {},
) {
    val now = state.now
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
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_title),
                color = ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )

            SectionCard(title = stringResource(R.string.settings_location), ink = ink) {
                LocationSection(
                    location = state.settings.location,
                    usingDevice = state.settings.useDeviceLocation,
                    status = state.locationStatus,
                    ink = ink,
                    mutedInk = mutedInk,
                    onUseDeviceLocation = onUseDeviceLocation,
                    onPickCity = onPickCity,
                )
            }

            SectionCard(title = stringResource(R.string.settings_shadow_rule), ink = ink) {
                Text(
                    text = stringResource(R.string.settings_shadow_rule_help),
                    color = mutedInk,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShadowRule.entries.forEach { rule ->
                        FilterChip(
                            selected = state.settings.shadowRule == rule,
                            onClick = { onShadowRule(rule) },
                            label = { Text(rule.labelAr, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = mutedInk,
                                selectedLabelColor = ink,
                                selectedContainerColor = ink.copy(alpha = 0.18f),
                            ),
                        )
                    }
                }
            }

            SectionCard(title = stringResource(R.string.settings_activities), ink = ink) {
                Text(
                    text = stringResource(R.string.settings_activities_help),
                    color = mutedInk,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(4.dp))
                state.settings.activities.forEach { window ->
                    ActivityEditor(
                        window = window,
                        ink = ink,
                        mutedInk = mutedInk,
                        onChange = onActivityChange,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.settings_notifications), ink = ink) {
                ToggleRow(
                    title = stringResource(R.string.settings_notify_every_period),
                    subtitle = stringResource(R.string.settings_notify_every_period_help),
                    checked = state.settings.notifyOnEveryPeriod,
                    ink = ink,
                    mutedInk = mutedInk,
                    onCheckedChange = onNotifyEveryPeriod,
                )
            }

            SectionCard(title = stringResource(R.string.settings_appearance), ink = ink) {
                ChipRow(
                    options = ThemeMode.entries,
                    selected = state.settings.themeMode,
                    label = { stringResource(it.labelRes) },
                    ink = ink,
                    mutedInk = mutedInk,
                    onSelect = onThemeMode,
                )
                Spacer(Modifier.height(10.dp))
                ChipRow(
                    options = AppLanguage.entries,
                    selected = state.settings.language,
                    label = { stringResource(it.labelRes) },
                    ink = ink,
                    mutedInk = mutedInk,
                    onSelect = onLanguage,
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_about),
                color = mutedInk,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, ink: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ink.copy(alpha = 0.08f))
            .padding(14.dp),
    ) {
        Text(text = title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun LocationSection(
    location: GeoLocation,
    usingDevice: Boolean,
    status: LocationStatus,
    ink: Color,
    mutedInk: Color,
    onUseDeviceLocation: () -> Unit,
    onPickCity: () -> Unit,
) {
    Text(text = location.displayName(), color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    Text(
        text = "%.4f, %.4f · %s".format(location.latitudeDeg, location.longitudeDeg, location.timeZoneId),
        color = mutedInk,
        fontSize = 11.sp,
    )

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onUseDeviceLocation) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(
                    if (status == LocationStatus.LOCATING) R.string.locating else R.string.use_my_location,
                ),
                fontSize = 13.sp,
            )
        }
        AssistChip(
            onClick = onPickCity,
            label = { Text(stringResource(R.string.pick_city), fontSize = 13.sp) },
            colors = AssistChipDefaults.assistChipColors(labelColor = ink),
        )
    }

    val message = when (status) {
        LocationStatus.PERMISSION_DENIED -> stringResource(R.string.location_permission_denied)
        LocationStatus.UNAVAILABLE -> stringResource(R.string.location_unavailable)
        else -> null
    }
    if (message != null) {
        Spacer(Modifier.height(6.dp))
        Text(text = message, color = mutedInk, fontSize = 11.sp)
    }

    if (usingDevice) {
        Spacer(Modifier.height(4.dp))
        Text(text = stringResource(R.string.location_from_device), color = mutedInk, fontSize = 11.sp)
    }
}

/**
 * Picks the span of seasonal hours an activity covers. The slider is over *hour numbers*,
 * not clock times, which is the whole point: "work from the third to the eighth hour of the
 * day" stays true in December and in June, even though it is a different number of minutes.
 */
@Composable
private fun ActivityEditor(
    window: ActivityWindow,
    ink: Color,
    mutedInk: Color,
    onChange: (ActivityWindow) -> Unit,
) {
    var range by remember(window.kind, window.startOrdinal, window.endOrdinal) {
        mutableStateOf(window.startOrdinal.toFloat()..window.endOrdinal.toFloat())
    }

    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(window.kind.accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(window.kind.labelRes),
                color = ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Switch(
                checked = window.enabled,
                onCheckedChange = { onChange(window.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = window.kind.accent),
            )
        }

        Text(
            text = stringResource(
                if (window.half == Half.DAY) R.string.activity_span_day else R.string.activity_span_night,
                periodName(window.half, range.start.roundToInt()),
                periodName(window.half, range.endInclusive.roundToInt()),
            ),
            color = mutedInk,
            fontSize = 12.sp,
        )

        RangeSlider(
            value = range,
            onValueChange = { range = it },
            onValueChangeFinished = {
                // Both ends round independently, so clamp the end up to the start rather than
                // handing ActivityWindow a backwards range it refuses to construct.
                val start = range.start.roundToInt().coerceIn(1, 12)
                val end = range.endInclusive.roundToInt().coerceIn(start, 12)
                onChange(window.copy(startOrdinal = start, endOrdinal = end))
            },
            valueRange = 1f..12f,
            steps = 10,
            enabled = window.enabled,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HalfChoice(
                label = stringResource(R.string.half_day_short),
                selected = window.half == Half.DAY,
                ink = ink,
                mutedInk = mutedInk,
                onClick = { onChange(window.copy(half = Half.DAY)) },
            )
            HalfChoice(
                label = stringResource(R.string.half_night_short),
                selected = window.half == Half.NIGHT,
                ink = ink,
                mutedInk = mutedInk,
                onClick = { onChange(window.copy(half = Half.NIGHT)) },
            )
            Spacer(Modifier.weight(1f))
            SmallToggle(
                label = stringResource(R.string.notify_on_start),
                checked = window.notifyOnStart,
                ink = ink,
                mutedInk = mutedInk,
                onClick = { onChange(window.copy(notifyOnStart = !window.notifyOnStart)) },
            )
            SmallToggle(
                label = stringResource(R.string.notify_on_end),
                checked = window.notifyOnEnd,
                ink = ink,
                mutedInk = mutedInk,
                onClick = { onChange(window.copy(notifyOnEnd = !window.notifyOnEnd)) },
            )
        }
    }
}

private fun periodName(half: Half, ordinal: Int): String =
    if (half == Half.DAY) {
        SundialPeriod.dayHour(ordinal).nameAr
    } else {
        SundialPeriod.nightHour(ordinal).nameAr
    }

@Composable
private fun HalfChoice(
    label: String,
    selected: Boolean,
    ink: Color,
    mutedInk: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) ink else mutedInk,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) ink.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun SmallToggle(
    label: String,
    checked: Boolean,
    ink: Color,
    mutedInk: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (checked) ink else mutedInk,
        fontSize = 11.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) ink.copy(alpha = 0.16f) else ink.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    ink: Color,
    mutedInk: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = ink, fontSize = 14.sp)
            Text(text = subtitle, color = mutedInk, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    ink: Color,
    mutedInk: Color,
    onSelect: (T) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option), fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = mutedInk,
                    selectedLabelColor = ink,
                    selectedContainerColor = ink.copy(alpha = 0.18f),
                ),
            )
        }
    }
}

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.FOLLOW_SUN -> R.string.theme_follow_sun
        ThemeMode.ALWAYS_DARK -> R.string.theme_dark
        ThemeMode.ALWAYS_LIGHT -> R.string.theme_light
    }

private val AppLanguage.labelRes: Int
    get() = when (this) {
        AppLanguage.ARABIC -> R.string.language_arabic
        AppLanguage.ENGLISH -> R.string.language_english
    }
