package io.appfactory.meterlens.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.meterlens.R

enum class AppNavDestination {
    METERS,
    ANALYTICS,
    SETTINGS,
    METER_DETAIL,
    LOG_READING,
    OCR_SCAN,
}

data class TopTabSpec(val dest: AppNavDestination, @StringRes val labelRes: Int, val icon: ImageVector)

val TOP_LEVEL_TABS =
    listOf(
        TopTabSpec(AppNavDestination.METERS, R.string.nav_meters, Icons.Default.ElectricMeter),
        TopTabSpec(AppNavDestination.ANALYTICS, R.string.nav_analytics, Icons.Default.Analytics),
        TopTabSpec(AppNavDestination.SETTINGS, R.string.nav_settings, Icons.Default.Settings),
    )
