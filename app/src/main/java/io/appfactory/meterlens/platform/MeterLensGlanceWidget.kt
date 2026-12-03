package io.appfactory.meterlens.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.meterlens.MainActivity
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.local.MeterLensMapper
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import io.appfactory.meterlens.domain.engine.ConsumptionAnalyticsEngine
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.model.AnomalySeverity
import java.util.Locale

data class WidgetMeterSummary(
    val name: String,
    val burnRateLabel: String,
    val monthlyCostLabel: String,
    val hasAlert: Boolean,
)

data class WidgetUiModel(val totalMonthlyBill: String, val rows: List<WidgetMeterSummary>)

class MeterLensWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeterLensGlanceWidget()
}

class MeterLensGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localized = AppLocaleManager.wrapContext(context)
        val model = loadWidgetModel(localized)
        provideContent {
            MeterLensWidgetContent(context = localized, model = model)
        }
    }

    private suspend fun loadWidgetModel(context: Context): WidgetUiModel {
        val db = MeterLensDatabase.getInstance(context)
        val settings = UserPreferencesRepository(context).getSettingsSync()
        val allowPro = LocalPreviewEntitlementRepository.readSavedTier(context) == AppTier.PRO
        val meters = db.meterDao().getMetersSync().map(MeterLensMapper::toDomain).filter { !it.archived }
        val readings = db.readingDao().getReadingsSync().map(MeterLensMapper::toDomain)
        val tariffs = db.tariffDao().getTariffsSync().map(MeterLensMapper::toDomain).associateBy { it.id }

        val pinned = meters.filter { it.pinnedToWidget }.ifEmpty { meters }.take(3)
        var totalCents = 0L
        val rows =
            pinned.map { meter ->
                val tariff = meter.activeTariffId?.let { tariffs[it] }
                val snap =
                    ConsumptionAnalyticsEngine.analyzeMeter(
                        meter = meter,
                        readings = readings,
                        tariff = tariff,
                        allowProMultiTier = allowPro,
                    )
                val cost = snap.monthlyForecast?.totalCents ?: 0L
                totalCents += cost
                val rateFormatted = String.format(Locale.US, "%.1f", snap.currentDailyBurnRate)
                val burnText = context.getString(R.string.widget_burn_rate_format, rateFormatted, meter.unit.symbol)
                val costText =
                    if (tariff != null) {
                        TariffCalculator.formatCurrencyCents(cost, settings.currencyCode)
                    } else {
                        "--"
                    }
                WidgetMeterSummary(
                    name = meter.name,
                    burnRateLabel = burnText,
                    monthlyCostLabel = costText,
                    hasAlert = allowPro && snap.anomaly.severity != AnomalySeverity.NORMAL,
                )
            }

        val totalFormatted =
            if (pinned.isEmpty()) {
                TariffCalculator.formatCurrencyCents(0L, settings.currencyCode)
            } else {
                TariffCalculator.formatCurrencyCents(totalCents, settings.currencyCode)
            }
        return WidgetUiModel(totalMonthlyBill = totalFormatted, rows = rows)
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(MeterLensGlanceWidget::class.java)
                val widget = MeterLensGlanceWidget()
                ids.forEach { glanceId -> widget.update(context, glanceId) }
            }
        }
    }
}

@Composable
private fun MeterLensWidgetContent(context: Context, model: WidgetUiModel) {
    val bg = ColorProvider(Color(0xFF10141A))
    val card = ColorProvider(Color(0xFF171D26))
    val ink = ColorProvider(Color(0xFFF1F5F9))
    val muted = ColorProvider(Color(0xFF94A3B8))
    val cobalt = ColorProvider(Color(0xFF60A5FA))
    val emerald = ColorProvider(Color(0xFF34D399))
    val amber = ColorProvider(Color(0xFFFBBF24))

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bg)
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_header_brand),
                style = TextStyle(color = cobalt, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = context.getString(R.string.widget_monthly_est_format, model.totalMonthlyBill),
                style = TextStyle(color = emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        WidgetMeterRowsSection(context = context, model = model, card = card, ink = ink, muted = muted, amber = amber)
        Spacer(modifier = GlanceModifier.height(6.dp))
        WidgetBottomActions(context = context, card = card, ink = ink, cobalt = cobalt)
    }
}

@Composable
private fun WidgetMeterRowsSection(
    context: Context,
    model: WidgetUiModel,
    card: ColorProvider,
    ink: ColorProvider,
    muted: ColorProvider,
    amber: ColorProvider,
) {
    if (model.rows.isEmpty()) {
        Column(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(card)
                .cornerRadius(8.dp)
                .padding(10.dp),
        ) {
            Text(
                text = context.getString(R.string.widget_empty_hint),
                style = TextStyle(color = muted, fontSize = 11.sp),
            )
        }
    } else {
        model.rows.forEach { row ->
            Row(
                modifier =
                GlanceModifier
                    .fillMaxWidth()
                    .background(card)
                    .cornerRadius(6.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = row.name.take(16),
                    style = TextStyle(color = ink, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = row.burnRateLabel,
                    style = TextStyle(color = if (row.hasAlert) amber else muted, fontSize = 11.sp),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = row.monthlyCostLabel,
                    style = TextStyle(color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
        }
    }
}

@Composable
private fun WidgetBottomActions(context: Context, card: ColorProvider, ink: ColorProvider, cobalt: ColorProvider) {
    val darkText = ColorProvider(Color(0xFF0B1D3D))
    val scanIntent =
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SCAN_OCR
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    val logIntent =
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_READING
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Column(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(cobalt)
                .cornerRadius(8.dp)
                .clickable(actionStartActivity(scanIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            Text(
                text = context.getString(R.string.widget_scan_ocr_btn),
                style = TextStyle(color = darkText, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(card)
                .cornerRadius(8.dp)
                .clickable(actionStartActivity(logIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            Text(
                text = context.getString(R.string.widget_log_reading_btn),
                style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
        }
    }
}
