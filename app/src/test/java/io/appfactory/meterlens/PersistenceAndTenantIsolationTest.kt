package io.appfactory.meterlens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import io.appfactory.meterlens.data.export.DisputePdfExporter
import io.appfactory.meterlens.data.export.PdfCanvasSession
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.local.MeterLensMapper
import io.appfactory.meterlens.data.media.PhotoProofStore
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import io.appfactory.meterlens.data.repository.MeterLensRepository
import io.appfactory.meterlens.data.repository.MeterPortabilityService
import io.appfactory.meterlens.domain.engine.ConsumptionAnalyticsEngine
import io.appfactory.meterlens.domain.engine.JsonBackupCodec
import io.appfactory.meterlens.domain.model.MeterTelemetrySummary
import io.appfactory.meterlens.domain.sample.SampleHomeGenerator
import io.appfactory.meterlens.platform.AccountState
import io.appfactory.meterlens.platform.AppTier
import io.appfactory.meterlens.platform.EntitlementSource
import io.appfactory.meterlens.platform.LocalPreviewEntitlementRepository
import io.appfactory.meterlens.platform.MonthlyReminderWorker
import io.appfactory.meterlens.platform.PlatformFactory
import io.appfactory.meterlens.platform.TenantConfig
import io.appfactory.meterlens.platform.TenantSyncBundle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
class PersistenceAndTenantIsolationTest {
    private lateinit var context: Context
    private lateinit var database: MeterLensDatabase

    @Before
    fun setUp() {
        MeterLensDatabase.resetInstanceForTesting()
        context = ApplicationProvider.getApplicationContext()
        database =
            Room
                .inMemoryDatabaseBuilder(context, MeterLensDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        database.close()
        MeterLensDatabase.resetInstanceForTesting()
    }

    @Test
    fun roomDatabase_crudAndCascadeDeleteReadings() = runTest {
        val meterDao = database.meterDao()
        val readingDao = database.readingDao()
        val tariffDao = database.tariffDao()
        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val meter = dataset.meters.first()
        val meterReadings = dataset.readings.filter { it.meterId == meter.id }
        val tariff = dataset.tariffs.first()

        tariffDao.upsertTariffs(listOf(MeterLensMapper.toEntity(tariff)))
        meterDao.upsertMeters(listOf(MeterLensMapper.toEntity(meter)))
        readingDao.upsertReadings(meterReadings.map(MeterLensMapper::toEntity))

        assertEquals(1, tariffDao.getTariffsSync().size)
        assertEquals(1, meterDao.getMetersSync().size)
        assertEquals(meterReadings.size, readingDao.observeReadingsForMeter(meter.id).first().size)

        val updatedMeter = meter.copy(name = "Updated Main Panel")
        meterDao.upsertMeters(listOf(MeterLensMapper.toEntity(updatedMeter)))
        assertEquals("Updated Main Panel", meterDao.getMetersSync().single().name)
        assertEquals(meterReadings.size, readingDao.getReadingsForMeterSync(meter.id).size)

        meterDao.deleteMeterById(meter.id)
        assertTrue(meterDao.getMetersSync().isEmpty())
        assertTrue(readingDao.getReadingsSync().isEmpty())

        tariffDao.deleteTariffById(tariff.id)
        assertTrue(tariffDao.getTariffsSync().isEmpty())
    }

    @Test
    fun localPreviewEntitlementRepository_persistsTierAcrossInstances() = runTest {
        val firstRepo = LocalPreviewEntitlementRepository(context, scope = this)
        firstRepo.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, firstRepo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, firstRepo.source.value)

        val secondRepo = LocalPreviewEntitlementRepository(context, scope = this)
        secondRepo.refreshEntitlements()
        assertEquals(AppTier.PRO, secondRepo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, secondRepo.source.value)

        secondRepo.setPreviewTier(AppTier.FREE)
        val thirdRepo = LocalPreviewEntitlementRepository(context, scope = this)
        thirdRepo.refreshEntitlements()
        assertEquals(AppTier.FREE, thirdRepo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, thirdRepo.source.value)
    }

    @Test
    fun tenantConfig_andPlatformFactorySafeUnderRobolectric() = runTest {
        assertEquals("meter-lens", TenantConfig.APP_TENANT_ID)

        val authRepo = PlatformFactory.createAuthRepository(context)
        val signInResult = authRepo.signIn(activity = null)
        assertTrue(signInResult.isSuccess)
        val signedIn = signInResult.getOrThrow()
        assertTrue(signedIn.isPreviewSession)
        assertTrue(signedIn.displayName.isNotBlank())
        assertTrue(authRepo.accountState.value is AccountState.SignedIn)

        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val syncRepo = PlatformFactory.createCloudSyncRepository(context)
        val syncResult =
            syncRepo.syncTenantData(
                accountState = signedIn,
                bundle =
                TenantSyncBundle(
                    meters = dataset.meters,
                    readings = dataset.readings,
                    tariffs = dataset.tariffs,
                    telemetry =
                    MeterTelemetrySummary(
                        totalMeters = dataset.meters.size,
                        totalReadings = dataset.readings.size,
                        totalOcrScans = 3,
                        lastReadingAtMs = dataset.readings.maxOfOrNull { it.recordedAtMs },
                    ),
                ),
                appVersion = "1.0.0",
            )
        assertTrue(syncResult.isSuccess)
        val outcome = syncResult.getOrThrow()
        assertEquals(dataset.meters.size, outcome.metersSynced)
        assertEquals(dataset.readings.size, outcome.readingsSynced)
        assertEquals(dataset.tariffs.size, outcome.tariffsSynced)

        authRepo.signOut()
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)

        // Verify deleteAccount invokes cloud cleanup callback and transitions to SignedOut
        authRepo.signIn(activity = null)
        var cleanedUid: String? = null
        val deleteResult =
            authRepo.deleteAccount { uid ->
                cleanedUid = uid
                syncRepo.deleteUserCloudData(uid)
            }
        assertTrue(deleteResult.isSuccess)
        assertTrue(!cleanedUid.isNullOrBlank())
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun meterEditsDoubleSampleHomeAndPartialJsonRestorePreserveExistingReadings() = runTest {
        val prefs = UserPreferencesRepository(context)
        val proofStore = PhotoProofStore(context)
        val repository = MeterLensRepository(context, database, prefs, proofStore)
        val service = createPortabilityService(context, database)

        repository.loadSampleHomeDataset()
        val initialMeters = database.meterDao().getMetersSync()
        val initialReadings = database.readingDao().getReadingsSync()
        assertTrue(initialMeters.isNotEmpty() && initialReadings.isNotEmpty())

        // Loading Sample Home a second time must not wipe readings via CASCADE
        repository.loadSampleHomeDataset()
        assertEquals(initialReadings.size, database.readingDao().getReadingsSync().size)

        // Editing an existing meter via repository.saveMeter preserves all its readings
        val targetMeter = MeterLensMapper.toDomain(initialMeters.first())
        val targetReadingsCount = database.readingDao().getReadingsForMeterSync(targetMeter.id).size
        assertTrue(targetReadingsCount > 0)
        repository.saveMeter(targetMeter.copy(name = "Edited Main Panel"))
        assertEquals(targetReadingsCount, database.readingDao().getReadingsForMeterSync(targetMeter.id).size)

        // Restoring a partial JSON backup updating the meter without readings preserves existing readings
        val partialJson = JsonBackupCodec.encode(
            listOf(targetMeter.copy(name = "Restored Label")),
            emptyList(),
            emptyList(),
        )
        assertTrue(service.restoreJsonBackup(partialJson).isSuccess)
        assertEquals("Restored Label", database.meterDao().getMetersSync().first { it.id == targetMeter.id }.name)
        assertEquals(targetReadingsCount, database.readingDao().getReadingsForMeterSync(targetMeter.id).size)
    }

    @Test
    fun restoreJsonBackup_clampsExtremeTimestampsAndClearsUntrustedProofPath() = runTest {
        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val meter = dataset.meters.first()
        val outsideFile = File(context.filesDir, "outside_secret.txt").apply { writeText("secret") }
        try {
            val craftedReading =
                dataset.readings.first { it.meterId == meter.id }.copy(
                    id = "r-crafted",
                    recordedAtMs = Long.MAX_VALUE,
                    createdAtMs = -9_999L,
                    updatedAtMs = Long.MAX_VALUE,
                    photoProofPath = outsideFile.absolutePath,
                    photoCapturedAtMs = 1_777_000_000_000L,
                    photoSha256 = "deadbeef",
                )
            val json = JsonBackupCodec.encode(listOf(meter), listOf(craftedReading), emptyList())
            val service = createPortabilityService(context, database)
            assertTrue(service.restoreJsonBackup(json).isSuccess)

            val saved = database.readingDao().getReadingsSync().single { it.id == "r-crafted" }
            assertEquals(4_102_444_800_000L, saved.recordedAtMs)
            assertEquals(0L, saved.createdAtMs)
            assertEquals(4_102_444_800_000L, saved.updatedAtMs)
            assertEquals(null, saved.photoProofPath)
            assertEquals(null, saved.photoCapturedAtMs)
            assertEquals(null, saved.photoSha256)
        } finally {
            outsideFile.delete()
        }
    }

    @Test
    fun photoProofStore_blocksPathTraversalOutsideProofRoot() = runTest {
        val store = PhotoProofStore(context)
        val outsideFile = File(context.filesDir, "sandbox_keep.db").apply { writeText("important") }
        val traversalPath = File(File(context.filesDir, "photo_proofs"), "../sandbox_keep.db").path
        try {
            store.deleteProof(outsideFile.absolutePath)
            store.deleteProof(traversalPath)
            assertTrue(outsideFile.exists())
        } finally {
            outsideFile.delete()
        }
    }

    @Test
    fun meterPortabilityService_restoreJsonBackupRollsBackOnUnknownMeterOrNegativeValue() = runTest {
        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val existingMeter = dataset.meters.first()
        val existingReading = dataset.readings.first { it.meterId == existingMeter.id }
        database.meterDao().upsertMeters(listOf(MeterLensMapper.toEntity(existingMeter)))
        database.readingDao().upsertReadings(listOf(MeterLensMapper.toEntity(existingReading)))

        val service = createPortabilityService(context, database)
        val candidateMeter = dataset.meters[1]
        val unknownRefReading = dataset.readings.first { it.meterId == candidateMeter.id }.copy(meterId = "missing-id")
        val unknownMeterBackup = JsonBackupCodec.encode(listOf(candidateMeter), listOf(unknownRefReading), emptyList())
        assertTrue(service.restoreJsonBackup(unknownMeterBackup).isFailure)
        assertEquals(listOf(existingMeter.id), database.meterDao().getMetersSync().map { it.id })
        assertEquals(listOf(existingReading.id), database.readingDao().getReadingsSync().map { it.id })

        val negativeReading = dataset.readings.first { it.meterId == candidateMeter.id }.copy(value = -12.5)
        val negativeBackup = JsonBackupCodec.encode(listOf(candidateMeter), listOf(negativeReading), emptyList())
        assertTrue(service.restoreJsonBackup(negativeBackup).isFailure)
        assertEquals(listOf(existingMeter.id), database.meterDao().getMetersSync().map { it.id })
        assertEquals(listOf(existingReading.id), database.readingDao().getReadingsSync().map { it.id })
    }

    @Test
    fun meterPortabilityService_restoreJsonBackupClampsExtremeDialAndDecimalFields() = runTest {
        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val highMeter = dataset.meters[0].copy(id = "m-high", dialDigits = 99, decimalPlaces = 15)
        val lowMeter = dataset.meters[1].copy(id = "m-low", dialDigits = 1, decimalPlaces = -4)
        val backupJson = JsonBackupCodec.encode(listOf(highMeter, lowMeter), emptyList(), emptyList())

        val service = createPortabilityService(context, database)
        val restoreResult = service.restoreJsonBackup(backupJson)
        assertTrue(restoreResult.isSuccess)

        val stored = database.meterDao().getMetersSync().associateBy { it.id }
        assertEquals(12, stored["m-high"]?.dialDigits)
        assertEquals(4, stored["m-high"]?.decimalPlaces)
        assertEquals(4, stored["m-low"]?.dialDigits)
        assertEquals(0, stored["m-low"]?.decimalPlaces)
    }

    @Test
    fun photoProofStore_saveBitmapAndUriProofVerifySha256AndDelete() = runTest {
        val store = PhotoProofStore(context)
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        val tempJpg = File(context.cacheDir, "temp_meter_proof.jpg")
        try {
            FileOutputStream(tempJpg).use { fos -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos) }

            val bmpProof = store.saveBitmapProof(bitmap, "meter-a", "read-1", 1_777_000_000_000L).getOrThrow()
            val uriProof =
                store.saveUriProof(Uri.fromFile(tempJpg), "meter-a", "read-2", 1_777_000_001_000L).getOrThrow()

            assertTrue(File(bmpProof.filePath).exists())
            assertTrue(File(uriProof.filePath).exists())
            assertEquals(64, bmpProof.sha256Hex.length)
            assertEquals(64, uriProof.sha256Hex.length)
            assertTrue(bmpProof.sha256Hex.all { it in '0'..'9' || it in 'a'..'f' })

            store.deleteProof(bmpProof.filePath)
            store.deleteProof(uriProof.filePath)
            assertFalse(File(bmpProof.filePath).exists())
            assertFalse(File(uriProof.filePath).exists())
        } finally {
            tempJpg.delete()
            bitmap.recycle()
        }
    }

    @Test
    fun disputePdfExporter_createsNonEmptyPdfAndPrunesExpiredReports() = runTest {
        val store = PhotoProofStore(context)
        val bmp = Bitmap.createBitmap(48, 32, Bitmap.Config.ARGB_8888)
        val proof = store.saveBitmapProof(bmp, "meter-main-elec", "read-proof", 1_777_000_000_000L).getOrThrow()
        bmp.recycle()

        val dataset = SampleHomeGenerator.buildSampleDataset(nowMs = 1_777_000_000_000L)
        val meter = dataset.meters.first()
        val tariff = dataset.tariffs.first { it.id == meter.activeTariffId }
        val readings =
            dataset.readings
                .filter { it.meterId == meter.id }
                .mapIndexed { idx, r ->
                    if (idx == 0) {
                        r.copy(
                            photoProofPath = proof.filePath,
                            photoCapturedAtMs = proof.capturedAtMs,
                            photoSha256 = proof.sha256Hex,
                        )
                    } else {
                        r
                    }
                }
        val snapshot = ConsumptionAnalyticsEngine.analyzeMeter(meter, readings, tariff, allowProMultiTier = true)

        val reportsDir = File(context.cacheDir, "pdf_reports").apply { mkdirs() }
        val staleFile = File(reportsDir, "expired_report.pdf").apply {
            writeText("stale")
            setLastModified(System.currentTimeMillis() - 25L * 3_600_000L)
        }
        val freshFile = File(reportsDir, "recent_report.pdf").apply {
            writeText("fresh")
            setLastModified(System.currentTimeMillis() - 60_000L)
        }

        val renderedPages = mutableListOf<Int>()
        val exporter = DisputePdfExporter(context) { RecordingPdfSession(renderedPages) }
        val pdfFile = exporter.exportDisputeReport(snapshot, readings, tariff, "USD").getOrThrow()
        assertEquals(listOf(1, 2), renderedPages)
        assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
        assertFalse(staleFile.exists())
        assertTrue(freshFile.exists())

        store.deleteProof(proof.filePath)
        pdfFile.delete()
        freshFile.delete()
    }

    @Test
    fun monthlyReminderWorker_doWorkReturnsSuccess() = runTest {
        val defaultWorker = TestListenableWorkerBuilder<MonthlyReminderWorker>(context).build()
        assertEquals(ListenableWorker.Result.success(), defaultWorker.doWork())

        val forcedWorker =
            TestListenableWorkerBuilder<MonthlyReminderWorker>(context)
                .setInputData(workDataOf("force_test" to true))
                .build()
        assertEquals(ListenableWorker.Result.success(), forcedWorker.doWork())
    }
}

private class RecordingPdfSession(private val pages: MutableList<Int>) : PdfCanvasSession {
    private var openBitmap: Bitmap? = null

    override fun nextPage(width: Int, height: Int, pageNumber: Int): Canvas {
        pages += pageNumber
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        openBitmap = bmp
        return Canvas(bmp)
    }

    override fun finishCurrentPage() {
        openBitmap?.recycle()
        openBitmap = null
    }

    override fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n% MeterLens Test Packet (${pages.size} pages)\n".toByteArray())
    }

    override fun close() {
        finishCurrentPage()
    }
}

private fun createPortabilityService(context: Context, database: MeterLensDatabase): MeterPortabilityService =
    MeterPortabilityService(
        context = context,
        database = database,
        prefs = UserPreferencesRepository(context),
        photoProofStore = PhotoProofStore(context),
    )
