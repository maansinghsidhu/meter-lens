package io.appfactory.meterlens.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppNavDestination {
    METERS,
    ANALYTICS,
    SETTINGS,
    METER_DETAIL,
    LOG_READING,
    OCR_SCAN,
}

data class TopTabSpec(val dest: AppNavDestination, val label: String, val icon: ImageVector)

val TOP_LEVEL_TABS =
    listOf(
        TopTabSpec(AppNavDestination.METERS, "Meters", Icons.Default.ElectricMeter),
        TopTabSpec(AppNavDestination.ANALYTICS, "Analytics", Icons.Default.Analytics),
        TopTabSpec(AppNavDestination.SETTINGS, "Settings", Icons.Default.Settings),
    )
