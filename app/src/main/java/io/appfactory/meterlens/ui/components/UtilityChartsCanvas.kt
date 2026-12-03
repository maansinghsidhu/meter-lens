package io.appfactory.meterlens.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.meterlens.R
import io.appfactory.meterlens.domain.model.ChartBarPoint
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import java.util.Locale
import kotlin.math.max

@Composable
fun UtilityConsumptionChartCanvas(
    points: List<ChartBarPoint>,
    baselineValue: Double?,
    unitLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val alertColor = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonLight
    val baselineColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIdx by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (points.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.chart_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = baselineColor,
                )
            }
        } else {
            val active = points.getOrNull(selectedIdx) ?: points.last()
            ChartHeaderSummary(active = active, unitLabel = unitLabel, accent = accentColor)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ChartBarsCanvas(
                    points = points,
                    selectedIdx = selectedIdx,
                    baselineValue = baselineValue,
                    unitLabel = unitLabel,
                    colors = ChartRenderColors(gridColor, accentColor, alertColor, baselineColor),
                    onSelect = { selectedIdx = it },
                )
                ChartAxisFooter(points = points, textColor = baselineColor)
            }
        }
    }
}

private data class ChartRenderColors(val grid: Color, val accent: Color, val alert: Color, val baseline: Color)

@Composable
private fun ChartHeaderSummary(active: ChartBarPoint, unitLabel: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val valueStr = String.format(Locale.US, "%.2f", active.value)
        Text(
            text = stringResource(R.string.chart_header_value_format, active.label, valueStr, unitLabel),
            style = MaterialTheme.typography.labelMedium,
            color =
            if (active.isAnomaly) {
                val dark = LocalIsDarkTheme.current
                if (dark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonTextLight
            } else {
                accent
            },
        )
        if (active.secondaryLabel.isNotBlank()) {
            Text(
                text = active.secondaryLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChartBarsCanvas(
    points: List<ChartBarPoint>,
    selectedIdx: Int,
    baselineValue: Double?,
    unitLabel: String,
    colors: ChartRenderColors,
    onSelect: (Int) -> Unit,
) {
    val active = points.getOrNull(selectedIdx) ?: points.last()
    val maxVal = max(points.maxOfOrNull { it.value } ?: 1.0, baselineValue ?: 0.0).coerceAtLeast(0.01)

    val formatted = String.format(Locale.US, "%.2f", active.value)
    val chartCd = stringResource(R.string.chart_canvas_cd_format, points.size, active.label, formatted, unitLabel)

    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics {
                contentDescription = chartCd
            }
            .pointerInput(points) {
                detectTapGestures { tap ->
                    if (points.isNotEmpty() && size.width > 0) {
                        val slotW = size.width.toFloat() / points.size
                        onSelect((tap.x / slotW).toInt().coerceIn(0, points.lastIndex))
                    }
                }
            },
    ) {
        drawDraftingGridAndBars(points, selectedIdx, maxVal, baselineValue, colors)
    }
}

private fun DrawScope.drawDraftingGridAndBars(
    points: List<ChartBarPoint>,
    selectedIdx: Int,
    maxVal: Double,
    baselineValue: Double?,
    colors: ChartRenderColors,
) {
    val w = size.width
    val chartTop = 10f
    val chartBottom = size.height - 18f
    val chartH = (chartBottom - chartTop).coerceAtLeast(10f)

    for (g in 0..3) {
        val gy = chartTop + chartH * (g / 3f)
        drawLine(colors.grid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
    }

    val slotW = w / points.size
    val barW = (slotW * 0.56f).coerceIn(8f, 44.dp.toPx())
    points.forEachIndexed { idx, pt ->
        val barH = max(4f, (pt.value / maxVal).toFloat().coerceIn(0f, 1f) * chartH)
        val left = idx * slotW + (slotW - barW) / 2f
        val top = chartBottom - barH
        val barColor =
            when {
                pt.isAnomaly -> colors.alert
                idx == selectedIdx -> colors.accent
                else -> colors.accent.copy(alpha = 0.58f)
            }
        drawRoundRect(
            color = barColor,
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        if (pt.isAnomaly) {
            drawCircle(colors.alert, 4.dp.toPx(), Offset(left + barW / 2f, max(5f, top - 6.dp.toPx())))
        }
        if (idx == selectedIdx) {
            drawLine(
                color = colors.accent.copy(alpha = 0.35f),
                start = Offset(left + barW / 2f, chartTop),
                end = Offset(left + barW / 2f, chartBottom),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }

    if (baselineValue != null && baselineValue > 0.0) {
        val baseY = chartBottom - (baselineValue / maxVal).toFloat().coerceIn(0f, 1f) * chartH
        drawLine(
            color = colors.baseline.copy(alpha = 0.75f),
            start = Offset(0f, baseY),
            end = Offset(w, baseY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }
}

@Composable
private fun ChartAxisFooter(points: List<ChartBarPoint>, textColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val firstLabel = points.firstOrNull()?.label.orEmpty()
        val midLabel = if (points.size >= 3) points[points.size / 2].label else ""
        val lastLabel = points.lastOrNull()?.label.orEmpty()
        Text(firstLabel, style = MaterialTheme.typography.labelSmall, color = textColor)
        if (midLabel.isNotBlank()) Text(midLabel, style = MaterialTheme.typography.labelSmall, color = textColor)
        Text(lastLabel, style = MaterialTheme.typography.labelSmall, color = textColor)
    }
}

@Composable
fun UtilitySparklineCanvas(
    values: List<Double>,
    baseline: Double,
    accentColor: Color,
    hasAnomaly: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val alertColor = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonLight
    val lineColor = if (hasAnomaly) alertColor else accentColor
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (values.size < 2) {
            drawLine(
                color = gridColor,
                start = Offset(0f, h * 0.65f),
                end = Offset(w, h * 0.65f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
            )
            return@Canvas
        }

        val maxV = max(values.max(), baseline).coerceAtLeast(0.01)
        if (baseline > 0.0) {
            val baseY = h - (baseline / maxV).toFloat() * (h * 0.84f) - h * 0.08f
            drawLine(
                color = gridColor,
                start = Offset(0f, baseY),
                end = Offset(w, baseY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
            )
        }

        val path = Path()
        val pts =
            values.mapIndexed { idx, v ->
                val x = (idx.toFloat() / (values.size - 1)) * w
                val y = h - (v / maxV).toFloat() * (h * 0.84f) - h * 0.08f
                Offset(x, y)
            }
        pts.forEachIndexed { idx, offset ->
            if (idx == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
        }
        drawPath(path, lineColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
        pts.lastOrNull()?.let { end -> drawCircle(lineColor, 3.5.dp.toPx(), end) }
    }
}
