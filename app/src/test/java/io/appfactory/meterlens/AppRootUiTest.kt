package io.appfactory.meterlens

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.LocalPreviewEntitlementRepository
import io.appfactory.meterlens.platform.PlatformFactory
import io.appfactory.meterlens.ui.AppRoot
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetDatabaseSingleton() {
        MeterLensDatabase.resetInstanceForTesting()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.deleteDatabase("meter_lens.db")
        runBlocking { LocalPreviewEntitlementRepository(ctx).setPreviewTier(AppTier.FREE) }
    }

    @After
    fun tearDownDatabaseSingleton() {
        MeterLensDatabase.resetInstanceForTesting()
    }

    @Test
    fun appRoot_emptyStateSampleHomeAndLeakRadarFlow() {
        composeRule.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        waitForText(composeRule, "Precision Utility Meter Ledger")
        composeRule.onNodeWithText("MeterLens").assertIsDisplayed()
        composeRule.onNodeWithText("Precision Utility Meter Ledger").assertIsDisplayed()
        composeRule.onNodeWithText("Sample Home").assertIsDisplayed()

        loadSampleHome(composeRule)

        composeRule.onNodeWithText("Settings").performClick()
        waitForText(composeRule, "Pro Preview")
        composeRule.onNodeWithText("Pro Preview").performClick()
        waitForText(composeRule, "Active Tier: PRO", substring = true)

        composeRule.onNodeWithText("Analytics").performClick()
        waitForText(composeRule, "Possible Water Leak Detected")
        composeRule.onNodeWithText("Possible Water Leak Detected").assertIsDisplayed()
    }

    @Test
    fun appRoot_darkThemeRendersCleanly() {
        composeRule.setContent {
            AppRoot(overrideDarkTheme = true)
        }

        waitForText(composeRule, "Precision Utility Meter Ledger")
        composeRule.onNodeWithText("MeterLens").assertIsDisplayed()
        composeRule.onNodeWithText("Precision Utility Meter Ledger").assertIsDisplayed()
    }

    @Test
    fun appRoot_createMeterAndConfirmDeleteOnDetailScreen() {
        composeRule.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        createMeterViaDialog(composeRule, "Garage Subpanel")
        composeRule.onNodeWithText("Garage Subpanel").performClick()

        waitForText(composeRule, "READING LEDGER (0)")
        composeRule.onNodeWithContentDescription("Delete Meter").performClick()
        waitForText(composeRule, "Delete Garage Subpanel?")
        composeRule.onNodeWithText("Delete").performClick()

        waitForText(composeRule, "Precision Utility Meter Ledger")
        composeRule.onNodeWithText("Garage Subpanel").assertDoesNotExist()
    }

    @Test
    fun appRoot_sampleHomeUtilityFilterChipsFilterAndRestore() {
        composeRule.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        loadSampleHome(composeRule)
        composeRule.onNodeWithText("Water").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Main Panel Electric").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Basement Water Main").assertIsDisplayed()

        composeRule.onNodeWithText("All").performClick()
        waitForText(composeRule, "Main Panel Electric")
        composeRule.onNodeWithText("Main Panel Electric").assertIsDisplayed()
    }

    @Test
    fun appRoot_logReadingValidationAndValidSaveFlow() {
        composeRule.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        createMeterViaDialog(composeRule, "Studio Electric")
        composeRule.onNodeWithText("Log Reading").performClick()
        waitForText(composeRule, "Log Meter Reading")

        composeRule.onNodeWithText("Save Reading").performScrollTo().performClick()
        waitForText(composeRule, "Enter a valid non-negative reading")

        composeRule.onNodeWithText("Counter Reading (kWh)").performScrollTo().performTextInput("-12.5")
        composeRule.onNodeWithText("Save Reading").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid non-negative reading").assertIsDisplayed()

        composeRule.onNodeWithText("Counter Reading (kWh)").performScrollTo().performTextReplacement("125.4")
        composeRule.onNodeWithText("Save Reading").performScrollTo().performClick()

        waitForText(composeRule, "READING LEDGER (1)")
        composeRule.onNodeWithText("00125.4 kWh").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun appRoot_stateRestorationPreservesLogReadingFormAcrossConfigChange() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        waitForText(composeRule, "0 active meter(s)", substring = true)
        loadSampleHome(composeRule)
        composeRule.onNodeWithText("Main Panel Electric").performClick()

        waitForText(composeRule, "Log Reading")
        composeRule.onNodeWithText("Log Reading").performClick()
        waitForText(composeRule, "Log Meter Reading")

        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText(composeRule, "READING LEDGER", substring = true)

        composeRule.onNodeWithText("Log Reading").performClick()
        waitForText(composeRule, "Log Meter Reading")

        composeRule.onNodeWithText("Counter Reading (kWh)").performScrollTo().performTextReplacement("16999.5")
        composeRule.onNodeWithText("Notes (optional)").performScrollTo().performTextInput("Preserved meter note")
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()

        waitForText(composeRule, "Log Meter Reading")
        composeRule.onNodeWithText("16999.5").assertIsDisplayed()
        composeRule.onNodeWithText("Preserved meter note").assertIsDisplayed()
    }

    @Test
    fun appRoot_settingsPrivacyPolicyDialogAndAccountDeletionUi() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val isPlayFlavor = PlatformFactory.createCloudSyncRepository(ctx).isCloudSyncSupported

        composeRule.setContent {
            AppRoot(overrideDarkTheme = false)
        }

        waitForText(composeRule, "Settings")
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Distribution & Tenant Isolation").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Privacy Policy"))
        composeRule.onNodeWithText("Privacy Policy").performClick()
        waitForText(composeRule, "MeterLens Privacy Policy")
        composeRule.onNodeWithText("Open Full Privacy Policy").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        if (isPlayFlavor) {
            composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Delete Account Portal"))
            composeRule.onNodeWithText("Delete Account Portal").assertIsDisplayed()
            composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Sign in with Google (Optional)"))
            composeRule.onNodeWithText("Sign in with Google (Optional)").performClick()
            waitForText(composeRule, "Delete Account")
            composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Delete Account"))
            composeRule.onNodeWithText("Delete Account").performClick()
            waitForText(composeRule, "Delete Cloud Account?")
            composeRule.onNode(hasText("Delete Account") and hasAnyAncestor(isDialog())).performClick()
            waitForText(composeRule, "Sign in with Google (Optional)")
        }
    }
}

private fun waitForText(rule: ComposeContentTestRule, text: String, substring: Boolean = false) {
    rule.waitUntil(timeoutMillis = 10_000) {
        rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
    }
}

private fun loadSampleHome(rule: ComposeContentTestRule) {
    waitForText(rule, "Sample Home")
    rule.onNodeWithText("Sample Home").performClick()
    rule.waitUntil(timeoutMillis = 10_000) {
        rule.onAllNodesWithText("Main Panel Electric").fetchSemanticsNodes().isNotEmpty() &&
            rule.onAllNodesWithText("Basement Water Main").fetchSemanticsNodes().isNotEmpty()
    }
}

private fun createMeterViaDialog(rule: ComposeContentTestRule, meterName: String) {
    waitForText(rule, "Add Meter")
    rule.onNodeWithText("Add Meter").performClick()
    waitForText(rule, "Meter Label (e.g. Main Electric)")
    rule.onNodeWithText("Meter Label (e.g. Main Electric)").performTextInput(meterName)
    rule.onNodeWithText("Save Meter").performScrollTo().performClick()
    waitForText(rule, meterName)
}
