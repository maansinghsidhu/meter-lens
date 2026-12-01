package io.appfactory.meterlens.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import io.appfactory.meterlens.domain.model.UtilityType

object MeterLensPalette {
    // Drafting Paper (Light)
    val DraftingPaperBg = Color(0xFFF7F8FA)
    val DraftingSheetSurface = Color(0xFFFFFFFF)
    val DraftingContainerLow = Color(0xFFF2F4F8)
    val DraftingContainer = Color(0xFFEDF0F5)
    val DraftingContainerHigh = Color(0xFFE4E8F0)
    val DraftingHairline = Color(0xFFCBD5E1)
    val DraftingGridLine = Color(0xFFE2E8F0)
    val TechnicalInk = Color(0xFF0F172A)
    val GraphiteNote = Color(0xFF475569)

    // Substation Graphite (Dark)
    val SubstationBg = Color(0xFF10141A)
    val SubstationSurface = Color(0xFF161B23)
    val SubstationContainerLow = Color(0xFF141921)
    val SubstationContainer = Color(0xFF1C232E)
    val SubstationContainerHigh = Color(0xFF242D3B)
    val SubstationBezel = Color(0xFF334155)
    val SubstationGridLine = Color(0xFF232C3A)
    val PhosphorChalk = Color(0xFFF1F5F9)
    val SlateTelemetry = Color(0xFF94A3B8)

    // Utility-Coded Accents (Light / Dark) & WCAG-AA (>= 4.5:1) Light Text Variants
    val CobaltElectricLight = Color(0xFF1D4ED8)
    val CobaltElectricDark = Color(0xFF60A5FA)
    val CopperGasLight = Color(0xFFD97706)
    val CopperGasTextLight = Color(0xFF92400E)
    val CopperGasDark = Color(0xFFFBBF24)
    val AquaWaterLight = Color(0xFF0891B2)
    val AquaWaterTextLight = Color(0xFF0E7490)
    val AquaWaterDark = Color(0xFF22D3EE)
    val HeatOxideLight = Color(0xFFC2410C)
    val HeatOxideDark = Color(0xFFFB923C)
    val SolarEmeraldLight = Color(0xFF059669)
    val SolarEmeraldTextLight = Color(0xFF047857)
    val SolarEmeraldDark = Color(0xFF34D399)
    val AlertCrimsonLight = Color(0xFFDC2626)
    val AlertCrimsonTextLight = Color(0xFFB91C1C)
    val AlertCrimsonDark = Color(0xFFF87171)

    fun utilityAccent(type: UtilityType, isDark: Boolean): Color = when (type) {
        UtilityType.ELECTRICITY -> if (isDark) CobaltElectricDark else CobaltElectricLight
        UtilityType.GAS -> if (isDark) CopperGasDark else CopperGasLight
        UtilityType.WATER -> if (isDark) AquaWaterDark else AquaWaterLight
        UtilityType.HEAT -> if (isDark) HeatOxideDark else HeatOxideLight
        UtilityType.SOLAR -> if (isDark) SolarEmeraldDark else SolarEmeraldLight
        UtilityType.OTHER -> if (isDark) SlateTelemetry else GraphiteNote
    }

    fun utilityTextAccent(type: UtilityType, isDark: Boolean): Color = when (type) {
        UtilityType.ELECTRICITY -> if (isDark) CobaltElectricDark else CobaltElectricLight
        UtilityType.GAS -> if (isDark) CopperGasDark else CopperGasTextLight
        UtilityType.WATER -> if (isDark) AquaWaterDark else AquaWaterTextLight
        UtilityType.HEAT -> if (isDark) HeatOxideDark else HeatOxideLight
        UtilityType.SOLAR -> if (isDark) SolarEmeraldDark else SolarEmeraldTextLight
        UtilityType.OTHER -> if (isDark) SlateTelemetry else GraphiteNote
    }
}

val MeterLensLightColorScheme =
    lightColorScheme(
        primary = MeterLensPalette.CobaltElectricLight,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = MeterLensPalette.AquaWaterTextLight,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCFFAFE),
        onSecondaryContainer = Color(0xFF164E63),
        tertiary = MeterLensPalette.CopperGasTextLight,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF78350F),
        background = MeterLensPalette.DraftingPaperBg,
        onBackground = MeterLensPalette.TechnicalInk,
        surface = MeterLensPalette.DraftingSheetSurface,
        onSurface = MeterLensPalette.TechnicalInk,
        surfaceVariant = MeterLensPalette.DraftingContainer,
        onSurfaceVariant = MeterLensPalette.GraphiteNote,
        surfaceContainerLow = MeterLensPalette.DraftingContainerLow,
        surfaceContainer = MeterLensPalette.DraftingContainer,
        surfaceContainerHigh = MeterLensPalette.DraftingContainerHigh,
        outline = MeterLensPalette.DraftingHairline,
        outlineVariant = MeterLensPalette.DraftingGridLine,
        error = MeterLensPalette.AlertCrimsonLight,
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D),
    )

val MeterLensDarkColorScheme =
    darkColorScheme(
        primary = MeterLensPalette.CobaltElectricDark,
        onPrimary = Color(0xFF0B1D3D),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = MeterLensPalette.AquaWaterDark,
        onSecondary = Color(0xFF042F3C),
        secondaryContainer = Color(0xFF155E75),
        onSecondaryContainer = Color(0xFFCFFAFE),
        tertiary = MeterLensPalette.CopperGasDark,
        onTertiary = Color(0xFF381E00),
        tertiaryContainer = Color(0xFF78350F),
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = MeterLensPalette.SubstationBg,
        onBackground = MeterLensPalette.PhosphorChalk,
        surface = MeterLensPalette.SubstationSurface,
        onSurface = MeterLensPalette.PhosphorChalk,
        surfaceVariant = MeterLensPalette.SubstationContainer,
        onSurfaceVariant = MeterLensPalette.SlateTelemetry,
        surfaceContainerLow = MeterLensPalette.SubstationContainerLow,
        surfaceContainer = MeterLensPalette.SubstationContainer,
        surfaceContainerHigh = MeterLensPalette.SubstationContainerHigh,
        outline = MeterLensPalette.SubstationBezel,
        outlineVariant = MeterLensPalette.SubstationGridLine,
        error = MeterLensPalette.AlertCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D),
        onErrorContainer = Color(0xFFFEE2E2),
    )
