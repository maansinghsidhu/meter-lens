package io.appfactory.meterlens.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.model.RecognizedDigit
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import io.appfactory.meterlens.ui.theme.TabularReadoutStyle

@Composable
fun RollingCounterDrum(
    formattedValue: String,
    accentColor: Color,
    unitLabel: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val drumBg = if (isDark) MeterLensPalette.SubstationBg else MeterLensPalette.DraftingContainerLow
    val decimalBg = accentColor.copy(alpha = if (isDark) 0.22f else 0.12f)
    val dotIndex = formattedValue.indexOf('.')
    val cellHeight = if (compact) 34.dp else 44.dp
    val cellWidth = if (compact) 23.dp else 30.dp
    val textSize = if (compact) 17.sp else 22.sp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier =
            modifier
                .horizontalScroll(rememberScrollState())
                .semantics(mergeDescendants = true) {
                    contentDescription = "$formattedValue $unitLabel"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            formattedValue.forEachIndexed { idx, ch ->
                if (ch == '.') {
                    Text(
                        text = ".",
                        style = TabularReadoutStyle.copy(
                            fontSize = textSize,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                        ),
                        modifier = Modifier.padding(horizontal = 1.dp),
                    )
                } else {
                    val isDecimal = dotIndex in 0 until idx
                    DrumDigitCell(
                        digit = ch,
                        cellWidth = cellWidth,
                        cellHeight = cellHeight,
                        textSize = textSize,
                        cellBg = if (isDecimal) decimalBg else drumBg,
                        cellBorder =
                        if (isDecimal) accentColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
                        textColor = if (isDecimal) accentColor else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DrumDigitCell(
    digit: Char,
    cellWidth: Dp,
    cellHeight: Dp,
    textSize: TextUnit,
    cellBg: Color,
    cellBorder: Color,
    textColor: Color,
) {
    Box(
        modifier =
        Modifier
            .defaultMinSize(minWidth = cellWidth, minHeight = cellHeight)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(cellBg)
            .border(1.dp, cellBorder, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                (slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 2 } + fadeIn())
                    .togetherWith(slideOutVertically { it / 2 } + fadeOut())
                    .using(SizeTransform(clip = false))
            },
            label = "drum_digit",
        ) { ch ->
            Text(
                text = ch.toString(),
                style = TabularReadoutStyle.copy(
                    fontSize = textSize,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                ),
            )
        }
    }
}

@Composable
fun OcrDigitCorrectionStrip(
    digits: List<RecognizedDigit>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onCycleDigit: (Int) -> Unit,
    onStepDigit: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val emerald = if (isDark) MeterLensPalette.SolarEmeraldDark else MeterLensPalette.SolarEmeraldTextLight
    val amber = if (isDark) MeterLensPalette.CopperGasDark else MeterLensPalette.CopperGasTextLight
    val crimson = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonTextLight
    val decimalStart = digits.indexOfFirst { it.isDecimal }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                digits.forEachIndexed { idx, rec ->
                    if (idx == decimalStart && decimalStart > 0) {
                        Text(
                            text = ".",
                            style = TabularReadoutStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    val confColor =
                        when {
                            rec.confidence >= 0.85f -> emerald
                            rec.confidence >= 0.60f -> amber
                            else -> crimson
                        }
                    ConfidenceDigitCell(
                        index = idx,
                        rec = rec,
                        isSelected = idx == selectedIndex,
                        confColor = confColor,
                        onTap = { if (idx == selectedIndex) onCycleDigit(idx) else onSelectIndex(idx) },
                    )
                }
            }
        }
        digits.getOrNull(selectedIndex)?.let { active ->
            SelectedDigitStepperRow(
                selectedIndex = selectedIndex,
                activeDigit = active.digit,
                onDecrement = { onStepDigit(selectedIndex, -1) },
                onIncrement = { onStepDigit(selectedIndex, 1) },
            )
        }
    }
}

@Composable
private fun ConfidenceDigitCell(
    index: Int,
    rec: RecognizedDigit,
    isSelected: Boolean,
    confColor: Color,
    onTap: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val pct = (rec.confidence * 100).toInt()
    val a11yLabel = stringResource(R.string.ocr_digit_a11y_format, index + 1, rec.digit.toString(), pct)
    Surface(
        modifier =
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 62.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTap()
            }
            .semantics { contentDescription = a11yLabel },
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) confColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
        BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) confColor else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val digitColor =
                if (rec.isDecimal) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
            Text(
                text = rec.digit.toString(),
                style = TabularReadoutStyle.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = digitColor,
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier =
                Modifier
                    .width(30.dp)
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(confColor),
            )
            Text(text = "$pct%", style = MaterialTheme.typography.labelSmall, color = confColor)
        }
    }
}

@Composable
private fun SelectedDigitStepperRow(
    selectedIndex: Int,
    activeDigit: Char,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.ocr_digit_slot_hint_format, selectedIndex + 1),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrement()
                },
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.ocr_digit_decrement_cd),
                )
            }
            Text(
                text = activeDigit.toString(),
                style = TabularReadoutStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrement()
                },
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.ocr_digit_increment_cd),
                )
            }
        }
    }
}
