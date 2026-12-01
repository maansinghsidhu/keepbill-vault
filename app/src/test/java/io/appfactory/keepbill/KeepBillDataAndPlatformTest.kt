package io.appfactory.keepbill

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.demo.DemoReceiptBench
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultLineItem
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.ClaimPacketPdfPrinter
import io.appfactory.keepbill.platform.EntitlementSource
import io.appfactory.keepbill.platform.KeepBillWidget
import io.appfactory.keepbill.platform.KeepBillWidgetReceiver
import io.appfactory.keepbill.platform.KeepBillWidgetState
import io.appfactory.keepbill.platform.KeepBillWidgetUpdater
import io.appfactory.keepbill.platform.LocalPreviewEntitlementRepository
import io.appfactory.keepbill.platform.PlatformProviders
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.platform.VaultZipBackupHelper
import io.appfactory.keepbill.platform.WarrantyAlertWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

private fun createInMemoryDb(context: Context): KeepBillDatabase = Room
    .inMemoryDatabaseBuilder(context, KeepBillDatabase::class.java)
    .allowMainThreadQueries()
    .addCallback(
        object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                runCatching { KeepBillDatabase.ensureFts5Table(db) }
            }
        },
    ).build()

private fun buildSampleVaultItem(
    id: Long = 0L,
    title: String = "Apple MacBook Pro 14",
    merchant: String = "Apple Store",
    category: ItemCategory = ItemCategory.KITCHEN_APPLIANCE,
    isTaxDeductible: Boolean = false,
): VaultItem {
    val purchaseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-11-12")!!
    return VaultItem(
        id = id,
        title = title,
        merchant = merchant,
        category = category,
        subtotalMinor = 41999L,
        taxMinor = 3465L,
        totalMinor = 45464L,
        purchaseEpochDay = purchaseDay,
        returnDeadlineEpochDay = purchaseDay + 30L,
        warrantyExpiryEpochDay = purchaseDay + 365L,
        modelNumber = "KSM150PSER",
        serialNumber = "WB94827104",
        sku = "6412890",
        notes = "Stored archival proof",
        isTaxDeductible = isTaxDeductible,
        lineItems =
        listOf(
            VaultLineItem(
                name = title,
                quantity = 1,
                totalPriceMinor = 41999L,
                category = category,
            ),
        ),
    )
}

private fun assertStartsWithPdfMagic(file: File) {
    assertTrue(file.exists())
    assertTrue("Expected PDF > 1000 bytes, got ${file.length()}", file.length() > 1000L)
    val header = ByteArray(4)
    FileInputStream(file).use { input ->
        assertEquals(4, input.read(header))
    }
    assertEquals("%PDF", String(header, Charsets.US_ASCII))
}

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    shadows = [
        ShadowPdfDocumentStub::class,
        ShadowPdfRendererStub::class,
        ShadowPdfRendererPageStub::class,
    ],
)
class KeepBillDataAndPlatformTest {
    private lateinit var context: Context
    private lateinit var database: KeepBillDatabase
    private lateinit var repository: VaultRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = createInMemoryDb(context)
        repository = VaultRepository(context, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun vaultRepository_crudSearchClaimAndImport_worksEndToEnd() {
        runBlocking {
            val mixer = buildSampleVaultItem(title = "KitchenAid KSM150 Mixer", merchant = "Best Buy")
            val mixerId = repository.upsertItem(mixer)
            assertTrue(mixerId > 0L)

            val multi =
                listOf(
                    buildSampleVaultItem(
                        title = "Michelin X-Ice 225/55R17",
                        merchant = "Discount Tire",
                        category = ItemCategory.AUTO_TIRES,
                    ).copy(notes = "Cold weather tires for sedan"),
                    buildSampleVaultItem(
                        title = "DeWalt 20V Brushless Drill",
                        merchant = "Home Depot",
                        category = ItemCategory.TOOLS_HARDWARE,
                        isTaxDeductible = true,
                    ),
                )
            val insertedIds = repository.upsertMultipleItems(multi)
            assertEquals(2, insertedIds.size)
            assertEquals(3, repository.getAllItemsSync().size)

            val keywordHits = repository.searchFtsKeywords("KitchenAid")
            assertEquals(1, keywordHits.size)
            assertEquals("Best Buy", keywordHits.first().merchant)

            val semanticHits = repository.searchSemantic("winter tires")
            assertTrue(semanticHits.isNotEmpty())
            assertEquals("Discount Tire", semanticHits.first().item.merchant)

            repository.updateClaimStatus(mixerId, ClaimStatus.CLAIM_PACKET_READY)
            val updated = repository.getAllItemsSync().first { it.id == mixerId }
            assertEquals(ClaimStatus.CLAIM_PACKET_READY, updated.claimStatus)

            val jsonBackup =
                VaultBackupSerializer.encodeJsonBackup(
                    listOf(buildSampleVaultItem(title = "Bosch 800 Dishwasher", merchant = "Bosch")),
                )
            val importResult = repository.importJsonBackup(jsonBackup, replaceExisting = false)
            assertTrue(importResult.isSuccess)
            assertEquals(1, importResult.getOrNull())
            assertEquals(4, repository.getAllItemsSync().size)
        }
    }

    @Test
    fun vaultRepository_nonAsciiFtsAndLikeFallbackSearch_returnsMatches() {
        runBlocking {
            repository.upsertMultipleItems(
                listOf(
                    buildSampleVaultItem(title = "Café Espresso Machine", merchant = "Roastery"),
                    buildSampleVaultItem(title = "東京 Camera Lens", merchant = "Shinjuku Camera"),
                ),
            )

            val accentHits = repository.searchFtsKeywords("Café")
            val fallbackHits = repository.searchFtsKeywords("東京")

            assertEquals(1, accentHits.size)
            assertEquals("Roastery", accentHits.first().merchant)
            assertEquals(1, fallbackHits.size)
            assertEquals("Shinjuku Camera", fallbackHits.first().merchant)
        }
    }

    @Test
    fun vaultRepository_replaceImportAndPathSanitization_dropsTraversalPaths() {
        runBlocking {
            repository.upsertItem(buildSampleVaultItem(title = "Prior Vault Item", merchant = "Old Shop"))

            val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            val validMediaPath = ThermalInkEnhancer.saveVaultBitmap(context, bmp, "valid")
            bmp.recycle()

            val traversalEscape = File(context.filesDir, "vault_media/../outside.jpg").path
            val incoming =
                buildSampleVaultItem(id = 10L, title = "Sanitized Import", merchant = "New Shop").copy(
                    receiptImagePath = "../outside/secret.jpg",
                    enhancedReceiptImagePath = traversalEscape,
                    productImagePath = validMediaPath,
                )
            val json = VaultBackupSerializer.encodeJsonBackup(listOf(incoming))

            val result = repository.importJsonBackup(json, replaceExisting = true)
            assertTrue(result.isSuccess)
            assertEquals(1, result.getOrNull())

            val items = repository.getAllItemsSync()
            assertEquals(1, items.size)
            val restored = items.first()
            assertEquals("Sanitized Import", restored.title)
            assertNull(restored.receiptImagePath)
            assertNull(restored.enhancedReceiptImagePath)
            assertEquals(File(validMediaPath).canonicalPath, restored.productImagePath)
            File(validMediaPath).delete()
        }
    }

    @Test
    fun userPreferencesRepository_roundtripAndEntitlementTierPersistence() {
        runBlocking {
            val prefsRepo = UserPreferencesRepository(context)
            prefsRepo.setThemeMode(ThemeMode.DARK)
            prefsRepo.setDynamicColor(true)
            prefsRepo.setAlerts30d(false)
            prefsRepo.setAlerts7d(false)
            prefsRepo.setHapticFeedback(false)
            prefsRepo.setDefaultCurrency("eur")
            prefsRepo.recordSyncOutcome(1700000000000L, "Play Snapshot")

            val settings = prefsRepo.getSettingsSync()
            val syncInfo = prefsRepo.lastSyncInfoFlow.first()
            assertEquals(ThemeMode.DARK, settings.themeMode)
            assertTrue(settings.dynamicColor)
            assertFalse(settings.alerts30dEnabled)
            assertFalse(settings.alerts7dEnabled)
            assertFalse(settings.hapticFeedbackEnabled)
            assertEquals("EUR", settings.defaultCurrency)
            assertEquals(1700000000000L, syncInfo.first)
            assertEquals("Play Snapshot", syncInfo.second)

            val tierScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val tierRepo = LocalPreviewEntitlementRepository(context, scope = tierScope)
                tierRepo.setPreviewTier(AppTier.PRO)
                val reloadedRepo = LocalPreviewEntitlementRepository(context, scope = tierScope)
                reloadedRepo.refreshEntitlements()
                assertEquals(AppTier.PRO, reloadedRepo.tier.value)
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, reloadedRepo.source.value)

                reloadedRepo.setPreviewTier(AppTier.FREE)
                assertEquals(AppTier.FREE, reloadedRepo.tier.value)
                assertEquals(EntitlementSource.DEFAULT_FREE, reloadedRepo.source.value)
            } finally {
                tierScope.cancel()
            }
        }
    }

    @Test
    fun thermalInkEnhancer_renderAndEnhance_preservesAspectAndImprovesPixels() {
        runBlocking {
            val sample = DemoReceiptBench.find(DemoDocumentId.BEST_BUY_MIXER)
            val source = ThermalInkEnhancer.renderSyntheticDocumentBitmap(sample)
            val enhanced = ThermalInkEnhancer.enhanceThermalBitmap(source)

            assertTrue(source.width > 0 && source.height > 0)
            assertEquals(source.width, enhanced.width)
            assertEquals(source.height, enhanced.height)

            val pixels = IntArray(enhanced.width * enhanced.height)
            enhanced.getPixels(pixels, 0, enhanced.width, 0, 0, enhanced.width, enhanced.height)
            val distinctSampledColors = pixels.asSequence().filterIndexed { idx, _ -> idx % 37 == 0 }.toSet()
            assertTrue(distinctSampledColors.size > 1)

            source.recycle()
            enhanced.recycle()
        }
    }

    @Test
    fun claimPacketPdfPrinter_writesValidClaimAndTaxPdfs() {
        runBlocking {
            val receiptBmp =
                ThermalInkEnhancer.renderSyntheticDocumentBitmap(
                    DemoReceiptBench.find(DemoDocumentId.BEST_BUY_MIXER),
                )
            val plateBmp =
                ThermalInkEnhancer.renderSyntheticDocumentBitmap(
                    DemoReceiptBench.find(DemoDocumentId.BOSCH_SERIAL_PLATE),
                )
            val enhancedBmp = ThermalInkEnhancer.enhanceThermalBitmap(receiptBmp)

            val receiptPath = ThermalInkEnhancer.saveVaultBitmap(context, enhancedBmp, "receipt")
            val productPath = ThermalInkEnhancer.saveVaultBitmap(context, plateBmp, "product")
            receiptBmp.recycle()
            plateBmp.recycle()
            enhancedBmp.recycle()

            val item =
                buildSampleVaultItem(
                    id = 42L,
                    title = "KitchenAid Artisan Stand Mixer",
                    merchant = "Best Buy",
                    isTaxDeductible = true,
                ).copy(
                    enhancedReceiptImagePath = receiptPath,
                    productImagePath = productPath,
                )

            val claimPdf = ClaimPacketPdfPrinter.writeClaimPacketPdf(context, item)
            assertStartsWithPdfMagic(claimPdf)

            val taxBundle = VaultBackupSerializer.buildTaxYearBundle(listOf(item), taxYear = 2026)
            val taxPdf = ClaimPacketPdfPrinter.writeTaxYearBundlePdf(context, taxBundle)
            assertStartsWithPdfMagic(taxPdf)
        }
    }

    @Test
    fun platformAuthAndRemoteServices_signInSyncAndSignOut_succeedAcrossFlavors() {
        runBlocking {
            val authScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val authRepo = PlatformProviders.createAccountAuthRepository(context, authScope)
                val remoteServices = PlatformProviders.createRemoteServices(context)

                val signInResult = authRepo.signIn(null)
                assertTrue(signInResult.isSuccess)
                val signedInState = authRepo.accountState.value
                assertTrue(signedInState is AccountState.SignedIn)

                val backupJson = VaultBackupSerializer.encodeJsonBackup(listOf(buildSampleVaultItem(id = 1L)))
                val syncResult = remoteServices.syncVaultSnapshot(signedInState, backupJson, itemCount = 1)
                assertTrue(syncResult.isSuccess)
                val outcome = syncResult.getOrThrow()
                assertTrue(outcome.destinationLabel.isNotBlank())
                assertTrue(outcome.summary.isNotBlank())

                authRepo.signOut()
                assertEquals(AccountState.SignedOut, authRepo.accountState.value)
            } finally {
                authScope.cancel()
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    shadows = [
        ShadowPdfDocumentStub::class,
        ShadowPdfRendererStub::class,
        ShadowPdfRendererPageStub::class,
    ],
)
class KeepBillPlatformHardeningTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun shareFileHelper_readBoundedTextFromUri_readsSmallAndRejectsOversized() {
        runBlocking {
            val smallFile = File(context.cacheDir, "small_backup.json")
            val hugeFile = File(context.cacheDir, "huge_backup.json")
            try {
                smallFile.writeText("{\"schemaVersion\":1}", Charsets.UTF_8)
                val validResult = ShareFileHelper.readBoundedTextFromUri(context, Uri.fromFile(smallFile))
                assertTrue(validResult.isSuccess)
                assertEquals("{\"schemaVersion\":1}", validResult.getOrNull())

                FileOutputStream(hugeFile).use { out ->
                    val chunk = ByteArray(8192) { 'A'.code.toByte() }
                    repeat(1281) { out.write(chunk) }
                }
                val hugeResult = ShareFileHelper.readBoundedTextFromUri(context, Uri.fromFile(hugeFile))
                assertTrue(hugeResult.isFailure)
            } finally {
                smallFile.delete()
                hugeFile.delete()
            }
        }
    }

    @Test
    fun vaultZipBackupHelper_disambiguatesDuplicateMediaFilenames() {
        runBlocking {
            val mediaRoot = File(context.filesDir, "vault_media")
            val dirA = File(mediaRoot, "sub_a").apply { mkdirs() }
            val dirB = File(mediaRoot, "sub_b").apply { mkdirs() }
            val fileA = File(dirA, "proof.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val fileB = File(dirB, "proof.jpg").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }

            val items =
                listOf(
                    buildSampleVaultItem(id = 1L, title = "Item One").copy(
                        enhancedReceiptImagePath = fileA.absolutePath,
                    ),
                    buildSampleVaultItem(id = 2L, title = "Item Two").copy(
                        enhancedReceiptImagePath = fileB.absolutePath,
                    ),
                )
            val zipFile = VaultZipBackupHelper.createPortableZipArchive(context, items, "USD")

            val entryNames = mutableListOf<String>()
            var restoredJson = ""
            ZipInputStream(FileInputStream(zipFile)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    entryNames += entry.name
                    if (entry.name == "vault-backup.json") {
                        restoredJson = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            assertTrue("vault-backup.json" in entryNames)
            assertTrue("vault-register.csv" in entryNames)
            assertTrue("media/proof.jpg" in entryNames)
            assertTrue("media/2_0_proof.jpg" in entryNames)
            assertEquals(2, VaultBackupSerializer.decodeJsonBackup(restoredJson).getOrThrow().items.size)
            fileA.delete()
            fileB.delete()
        }
    }

    @Test
    fun receiptOcrEngine_renderPdfFirstPage_rendersBitmapFromPdfUri() {
        runBlocking {
            val pdfFile = File(context.cacheDir, "ocr_render_test.pdf")
            try {
                val doc = PdfDocument()
                val page = doc.startPage(PdfDocument.PageInfo.Builder(300, 400, 1).create())
                val paint =
                    Paint().apply {
                        color = Color.BLACK
                        textSize = 16f
                    }
                page.canvas.drawText("BEST BUY RECEIPT", 24f, 60f, paint)
                doc.finishPage(page)
                FileOutputStream(pdfFile).use { doc.writeTo(it) }
                doc.close()

                val engine = PlatformProviders.createReceiptOcrEngine()
                val bitmap = engine.renderPdfFirstPage(context, Uri.fromFile(pdfFile))
                assertNotNull(bitmap)
                assertTrue(bitmap!!.width > 0 && bitmap.height > 0)
                bitmap.recycle()
            } finally {
                pdfFile.delete()
            }
        }
    }

    @Test
    fun warrantyAlertWorkerAndWidget_pendingAlertsAndStateSmokeTest() {
        runBlocking {
            val baseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-01-01")!!
            val today = baseDay + 100L
            val items =
                listOf(
                    buildSampleVaultItem(id = 1L, title = "Stand Mixer").copy(
                        purchaseEpochDay = baseDay,
                        returnDeadlineEpochDay = today + 5L,
                        warrantyExpiryEpochDay = today + 20L,
                    ),
                )

            val alerts = WarrantyDeadlineCalculator.findPendingAlerts(items, today, enable30d = true, enable7d = true)
            assertEquals(2, alerts.size)

            WarrantyAlertWorker.ensureChannel(context)
            WarrantyAlertWorker.canPostNotifications(context)
            WarrantyAlertWorker.postGroupedAlerts(context, alerts)

            KeepBillWidgetUpdater.refreshAll(context)
            val radar = WarrantyDeadlineCalculator.summarizeRadar(items, "USD", today)
            val state =
                KeepBillWidgetState(
                    protectedTotalFormatted = "$454.64",
                    totalItemsCount = radar.totalItems,
                    openReturnsCount = radar.openReturnsCount,
                    urgentOrExpiringCount = radar.urgent7dCount + radar.expiring30dCount,
                    nextDeadlineLabel = "Stand Mixer • 5d",
                )
            assertTrue(KeepBillWidgetReceiver().glanceAppWidget is KeepBillWidget)
            assertEquals(1, state.totalItemsCount)
            assertEquals(1, state.urgentOrExpiringCount)
        }
    }
}
