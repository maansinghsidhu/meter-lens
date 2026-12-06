package io.appfactory.meterlens

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.domain.model.MeterDisplayStyle
import io.appfactory.meterlens.domain.sample.SampleHomeGenerator
import io.appfactory.meterlens.ui.viewmodel.MeterLensViewModel
import io.appfactory.meterlens.ui.viewmodel.OcrDigitAction
import io.appfactory.meterlens.ui.viewmodel.OcrScannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class WorkflowsAndViewModelTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        MeterLensDatabase.resetInstanceForTesting()
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context)
    }

    @After
    fun tearDown() {
        MeterLensDatabase.resetInstanceForTesting()
        Dispatchers.resetMain()
    }

    @Test
    fun ocrScannerViewModel_sampleDialDemoDigitStepCycleAndInvalidUri() = runTest {
        val meter = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L).meters.first()
        val ocrVm = OcrScannerViewModel(context, container)

        ocrVm.runSampleDialDemo("016514", meter)
        awaitCondition { ocrVm.state.value.ocrResult != null }

        val initialFormatted = ocrVm.state.value.ocrResult!!.formattedValue
        assertTrue(initialFormatted.contains("."))

        ocrVm.handleDigitAction(OcrDigitAction.Select(0))
        ocrVm.handleDigitAction(OcrDigitAction.Step(index = 0, delta = 1, decimalPlaces = meter.decimalPlaces))
        val afterStep = ocrVm.state.value.ocrResult!!.formattedValue
        assertNotEquals(initialFormatted, afterStep)

        ocrVm.handleDigitAction(OcrDigitAction.Cycle(index = 0, decimalPlaces = meter.decimalPlaces))
        val afterCycle = ocrVm.state.value.ocrResult!!.formattedValue
        assertNotEquals(afterStep, afterCycle)

        ocrVm.runSampleDialDemo(
            sampleDigits = "004648",
            meter = meter,
            addGlare = true,
            forcedDisplayStyle = MeterDisplayStyle.MECHANICAL_DRUM,
        )
        awaitCondition {
            ocrVm.state.value.displayStyle == MeterDisplayStyle.MECHANICAL_DRUM &&
                ocrVm.state.value.ocrResult?.displayStyle == MeterDisplayStyle.MECHANICAL_DRUM
        }
        assertEquals(MeterDisplayStyle.MECHANICAL_DRUM, ocrVm.state.value.displayStyle)

        val defaultNote = "Align meter digits inside the reticle band"
        val missingUri = Uri.fromFile(File(context.cacheDir, "missing_ocr_photo.jpg"))
        ocrVm.analyzeImageUri(missingUri, meter)
        awaitCondition {
            val note = ocrVm.state.value.statusNote
            note != defaultNote && !note.startsWith("Sample")
        }
        assertTrue(ocrVm.state.value.statusNote.isNotBlank())
    }

    @Test
    fun meterLensViewModel_saveDeleteMeterAndUnreadableRestoreBackupUri() = runTest {
        val vm = MeterLensViewModel(context, container)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        try {
            awaitCondition { !vm.uiState.value.isLoading }

            val meter =
                SampleHomeGenerator
                    .buildSampleDataset(nowMs = 1_777_000_000_000L)
                    .meters
                    .first()
                    .copy(id = "vm-meter-1", name = "VM Garage Meter")
            vm.saveMeter(meter)
            awaitCondition { vm.uiState.value.meters.any { it.id == meter.id } }
            assertEquals("VM Garage Meter", vm.uiState.value.meters.single { it.id == meter.id }.name)

            vm.deleteMeter(meter.id)
            awaitCondition { vm.uiState.value.meters.none { it.id == meter.id } }
            assertFalse(vm.uiState.value.meters.any { it.id == meter.id })

            vm.clearStatusMessage()
            val missingBackup = Uri.fromFile(File(context.cacheDir, "unreadable_backup.json"))
            vm.restoreJsonBackupFromUri(missingBackup)
            awaitCondition { !vm.uiState.value.statusMessage.isNullOrBlank() }
            assertNotNull(vm.uiState.value.statusMessage)
            assertTrue(vm.uiState.value.statusMessage!!.isNotBlank())
        } finally {
            collectJob.cancel()
        }
    }
}

private suspend fun awaitCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
    withContext(Dispatchers.Default) {
        withTimeout(timeoutMs) {
            while (!predicate()) {
                delay(20L)
            }
        }
    }
}
