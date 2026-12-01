package io.appfactory.meterlens

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class ExtendedUiFlowsTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private var controller: ActivityController<MainActivity>? = null

    @Before
    fun setUp() {
        MeterLensDatabase.resetInstanceForTesting()
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("meter_lens.db")
        runBlocking { LocalPreviewEntitlementRepository(context).setPreviewTier(AppTier.FREE) }
    }

    @After
    fun tearDown() {
        controller?.pause()?.stop()?.destroy()
        controller = null
        MeterLensDatabase.resetInstanceForTesting()
    }

    @Test
    fun ocrScan_proGateEnableSampleDialStepperAndSaveProof() {
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()

        waitAndCreateMeter(composeRule, "Solar Panel Meter")
        composeRule.onNodeWithText("OCR (Pro)").performClick()

        waitUntilText(composeRule, "Enable Pro Preview")
        composeRule.onNodeWithText("Enable Pro Preview").performClick()

        waitUntilText(composeRule, "Scan OCR")
        composeRule.onNodeWithText("Scan OCR").performClick()

        waitUntilText(composeRule, "Test 7-Seg LCD")
        composeRule.onNodeWithText("Test 7-Seg LCD").performScrollTo().performClick()

        waitUntilText(composeRule, "Detected: 01651.4 kWh")
        composeRule.onNodeWithContentDescription("Increment selected digit").performScrollTo().performClick()

        waitUntilText(composeRule, "Detected: 11651.4 kWh")
        composeRule.onNodeWithText("Save + Proof").performScrollTo().performClick()

        waitUntilText(composeRule, "READING LEDGER (1)")
        composeRule.onNodeWithText("11651.4 kWh").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Proof").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun analytics_tariffStudioCreateTariffAndMultiTierProGate() {
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()

        waitUntilText(composeRule, "Analytics")
        composeRule.onNodeWithText("Analytics").performClick()

        waitUntilText(composeRule, "Create Tariff")
        composeRule.onNodeWithText("Create Tariff").performClick()

        waitUntilText(composeRule, "Multi-Tier & TOU (Pro)")
        composeRule.onNodeWithText("Multi-Tier & TOU (Pro)").performClick()

        waitUntilText(composeRule, "Enable Pro Preview")
        composeRule.onNodeWithText("Enable Pro Preview").performClick()

        waitUntilText(composeRule, "Multi-Tier & TOU")
        composeRule.onNodeWithText("Multi-Tier & TOU").performClick()

        composeRule
            .onNodeWithText("Tariff Name (e.g. City Electric TOU)")
            .performScrollTo()
            .performTextInput("Peak City TOU")
        composeRule.onNodeWithText("Save Tariff").performScrollTo().performClick()

        waitUntilText(composeRule, "Peak City TOU")
        composeRule.onNodeWithText("Peak City TOU").assertIsDisplayed()
    }

    @Test
    fun mainActivity_launchIntentActionLogReadingRoutesToLogScreen() {
        val intent = Intent(context, MainActivity::class.java).apply { action = MainActivity.ACTION_LOG_READING }
        controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()

        waitUntilText(composeRule, "Create a meter first before logging readings")
        composeRule.onNodeWithText("Create a meter first before logging readings").assertIsDisplayed()
        composeRule.onNodeWithText("Add Utility Meter").assertIsDisplayed()
    }

    @Test
    fun mainActivity_launchIntentActionBillForecastRoutesToAnalyticsScreen() {
        val intent = Intent(context, MainActivity::class.java).apply { action = MainActivity.ACTION_BILL_FORECAST }
        controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()

        waitUntilText(composeRule, "Water Leak & Standby Anomaly Radar")
        composeRule.onNodeWithText("Water Leak & Standby Anomaly Radar").assertIsDisplayed()
        composeRule.onNodeWithText("Tariff Studio (0)").assertIsDisplayed()
    }
}

private fun waitUntilText(rule: ComposeTestRule, text: String) {
    rule.waitUntil(timeoutMillis = 10_000) {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}

private fun waitAndCreateMeter(rule: ComposeTestRule, name: String) {
    waitUntilText(rule, "Add Meter")
    rule.onNodeWithText("Add Meter").performClick()
    waitUntilText(rule, "Meter Label (e.g. Main Electric)")
    rule.onNodeWithText("Meter Label (e.g. Main Electric)").performTextInput(name)
    rule.onNodeWithText("Save Meter").performScrollTo().performClick()
    waitUntilText(rule, name)
}
