package com.mizwala.sundial.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mizwala.sundial.R
import com.mizwala.sundial.ui.clock.ClockScreen
import com.mizwala.sundial.ui.periods.PeriodsScreen
import com.mizwala.sundial.ui.settings.CityPickerDialog
import com.mizwala.sundial.ui.settings.SettingsScreen
import com.mizwala.sundial.ui.theme.MizwalaTheme
import com.mizwala.sundial.ui.theme.SkyPalette

private enum class Tab(val labelRes: Int, val icon: ImageVector) {
    CLOCK(R.string.tab_clock, Icons.Filled.WbTwilight),
    PERIODS(R.string.tab_periods, Icons.Outlined.ListAlt),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings),
}

@Composable
fun MizwalaApp(
    viewModel: ClockViewModel = viewModel(factory = ClockViewModel.Factory),
    onRequestLocationPermission: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snapshot = state

    if (snapshot == null) {
        // The very first frame, before the settings have been read off disk.
        MizwalaTheme(isNight = true) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    var tab by remember { mutableStateOf(Tab.CLOCK) }
    var showCityPicker by remember { mutableStateOf(false) }

    MizwalaTheme(isNight = snapshot.isNight, themeMode = snapshot.settings.themeMode) {
        val (_, horizon) = SkyPalette.backgroundGradient(snapshot.now.period, snapshot.now.progress)
        val ink = SkyPalette.inkOn(horizon)

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { BottomBar(current = tab, ink = ink, onSelect = { tab = it }) },
        ) { padding ->
            when (tab) {
                Tab.CLOCK -> ClockScreen(
                    state = snapshot,
                    contentPadding = padding,
                    onPeriodClick = { tab = Tab.PERIODS },
                )

                Tab.PERIODS -> PeriodsScreen(state = snapshot, contentPadding = padding)

                Tab.SETTINGS -> SettingsScreen(
                    state = snapshot,
                    contentPadding = padding,
                    onUseDeviceLocation = {
                        if (snapshot.locationStatus == LocationStatus.PERMISSION_DENIED) {
                            onRequestLocationPermission()
                        } else {
                            viewModel.refreshDeviceLocation()
                        }
                    },
                    onPickCity = { showCityPicker = true },
                    onShadowRule = viewModel::setShadowRule,
                    onActivityChange = viewModel::setActivity,
                    onNotifyEveryPeriod = viewModel::setNotifyOnEveryPeriod,
                    onThemeMode = viewModel::setThemeMode,
                    onLanguage = viewModel::setLanguage,
                )
            }
        }

        if (showCityPicker) {
            CityPickerDialog(
                onDismiss = { showCityPicker = false },
                onSelect = {
                    viewModel.selectCity(it)
                    showCityPicker = false
                },
            )
        }
    }
}

@Composable
private fun BottomBar(current: Tab, ink: Color, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = ink.copy(alpha = 0.06f), tonalElevation = 0.dp) {
        Tab.entries.forEach { entry ->
            NavigationBarItem(
                selected = current == entry,
                onClick = { onSelect(entry) },
                icon = { Icon(entry.icon, contentDescription = null) },
                label = { Text(stringResource(entry.labelRes), fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ink,
                    selectedTextColor = ink,
                    unselectedIconColor = ink.copy(alpha = 0.55f),
                    unselectedTextColor = ink.copy(alpha = 0.55f),
                    indicatorColor = ink.copy(alpha = 0.14f),
                ),
            )
        }
    }
}
