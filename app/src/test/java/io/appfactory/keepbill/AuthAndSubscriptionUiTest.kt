package io.appfactory.keepbill

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ParsedSerialPlateResult
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultLineItem
import io.appfactory.keepbill.domain.parser.ReceiptFieldExtractors
import io.appfactory.keepbill.domain.parser.StructuredReceiptParser
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.KeepBillApp
import io.appfactory.keepbill.ui.KeepBillViewModel
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftMapper
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class AuthAndSubscriptionUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var testScope: CoroutineScope
    private lateinit var container: AppContainer
    private val viewModelStore = ViewModelStore()
    private lateinit var viewModel: KeepBillViewModel

    @Before
    fun setUp() {
        KeepBillDatabase.closeAndResetForTests()
        app = ApplicationProvider.getApplicationContext()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        container = AppContainer(app, testScope)
        resetTestEnvironment(container)
        viewModel = viewModelStore.createKeepBillViewModel(app, container)
    }

    @After
    fun tearDown() {
        tearDownTestEnvironment(container, testScope, viewModelStore)
    }

    @Test
    fun subscriptionScreen_selectLifetimePlan_unlocksProPreview_and_opensPolicySheets() {
        launchApp()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForText("Vault Settings")
        composeRule.scrollLazyColumnTo("Manage Plan & Compare")
        composeRule.onNodeWithText("Manage Plan & Compare").performClick()

        composeRule.waitForText("KeepBill Plans & Pro")
        composeRule.onNodeWithText("Free vs. KeepBill Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime Vault").performScrollTo().performClick()
        composeRule.onNodeWithText("Unlock Pro Preview (Lifetime Vault)").performScrollTo().performClick()

        composeRule.waitForText("Vault Settings")
        composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.tier == AppTier.PRO }
        composeRule.scrollLazyColumnTo("KEEPBILL PRO")
        composeRule.onNodeWithText("KEEPBILL PRO").assertIsDisplayed()
        assertEquals(AppTier.PRO, viewModel.uiState.value.tier)

        composeRule.scrollLazyColumnTo("Manage Plan & Compare")
        composeRule.onNodeWithText("Manage Plan & Compare").performClick()
        composeRule.waitForText("KeepBill Pro Active")

        openAndClosePolicySheet(buttonLabel = "Privacy Policy", bodyMarker = "Local On-Device Storage")
        openAndClosePolicySheet(buttonLabel = "Terms of Service", bodyMarker = "Personal Record Keeping")

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntilWithIdle(5_000L) { !viewModel.uiState.value.showProSheet }
        composeRule.scrollLazyColumnTo("Vault Settings")
        composeRule.onNodeWithText("Vault Settings").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_clearExportCache_confirmationDialog_clearsCacheOnConfirm() {
        val exportsDir = File(app.cacheDir, "exports").apply { mkdirs() }
        val dummyExport = File(exportsDir, "test_claim_packet.pdf").apply { writeText("pdf-stub") }
        try {
            launchApp()
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.waitForText("Vault Settings")
            composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.exportCacheBytes > 0L }

            composeRule.scrollLazyColumnTo("Clear Export Cache", substring = true)
            composeRule.onNode(hasText("Clear Export Cache", substring = true)).performClick()
            composeRule.waitForText("Clear Export Cache?")

            composeRule.onNodeWithText("Cancel").performClick()
            composeRule.waitUntilWithIdle(5_000L) {
                composeRule.onAllNodesWithText("Clear Export Cache?").fetchSemanticsNodes().isEmpty()
            }
            assertTrue(dummyExport.exists())

            composeRule.onNode(hasText("Clear Export Cache", substring = true)).performClick()
            composeRule.waitForText("Clear Export Cache?")
            composeRule.onNodeWithText("Clear Cache").performClick()

            composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.exportCacheBytes == 0L }
            assertFalse(dummyExport.exists())
        } finally {
            dummyExport.delete()
        }
    }

    @Test
    fun settingsAndSubscription_darkThemeAndLargeFontScale_rendersCleanly() {
        runBlocking {
            container.preferencesRepository.setThemeMode(ThemeMode.DARK)
        }
        viewModel = viewModelStore.createKeepBillViewModel(app, container)
        launchApp(fontScale = 1.5f)
        composeRule.waitUntilWithIdle(5_000L) {
            viewModel.uiState.value.settings.themeMode == ThemeMode.DARK
        }

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForText("Vault Settings")
        composeRule.scrollLazyColumnTo("Developer & Preview Options")
        composeRule.onNodeWithText("Developer & Preview Options").performClick()
        composeRule.waitForText("Pro Preview")

        composeRule.scrollLazyColumnTo("Manage Plan & Compare")
        composeRule.onNodeWithText("Manage Plan & Compare").performClick()
        composeRule.waitForText("KeepBill Plans & Pro")
        composeRule.onNodeWithText("Free vs. KeepBill Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Unlock Pro Preview (Annual)").performScrollTo().assertIsDisplayed()
    }

    private fun openAndClosePolicySheet(
        buttonLabel: String,
        bodyMarker: String,
    ) {
        composeRule.onNodeWithText(buttonLabel).performScrollTo().performClick()
        composeRule.waitForText(bodyMarker, substring = true)
        composeRule
            .onAllNodesWithText("Close")
            .onLast()
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText(bodyMarker, substring = true).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun launchApp(fontScale: Float = 1f) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                KeepBillApp(viewModel = viewModel)
            }
        }
        composeRule.waitForText("KeepBill")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KeepBillRegressionTest {
    @Test
    fun daoSearchFallback_findsReceiptByLineItemNameAndSkuWithNonAsciiAndPunctuation() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val database = Room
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
        try {
            val repository = VaultRepository(context, database)
            val purchaseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-11-12")!!
            runBlocking {
                val savedId =
                    repository.upsertItem(
                        VaultItem(
                            title = "Workshop Hardware Order",
                            merchant = "Tokyo Tools",
                            category = ItemCategory.TOOLS_HARDWARE,
                            totalMinor = 18900L,
                            purchaseEpochDay = purchaseDay,
                            lineItems =
                            listOf(
                                VaultLineItem(
                                    name = "電気_ドリル",
                                    quantity = 1,
                                    totalPriceMinor = 18900L,
                                    category = ItemCategory.TOOLS_HARDWARE,
                                    sku = "№-8842",
                                ),
                            ),
                        ),
                    )

                val daoNameHits = database.keepBillDao().searchIdsFallback("電気_ドリル")
                val daoSkuHits = database.keepBillDao().searchIdsFallback("№-8842")
                val repoNameHits = repository.searchFtsKeywords("電気_ドリル")
                val repoPunctHits = repository.searchFtsKeywords("№-")

                assertEquals(listOf(savedId), daoNameHits)
                assertEquals(listOf(savedId), daoSkuHits)
                assertEquals(1, repoNameHits.size)
                assertEquals(savedId, repoNameHits.first().id)
                assertEquals(1, repoPunctHits.size)
                assertEquals(savedId, repoPunctHits.first().id)
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun receiptFieldExtractors_ignoresSubTotalWhenExtractingTotal() {
        val linesWithTrailingSubtotal =
            listOf(
                "KitchenAid Stand Mixer $419.99",
                "Total $454.64",
                "Sub-Total $419.99",
                "Tax $34.65",
            )
        val totalMinor = ReceiptFieldExtractors.extractLabeledAmount(linesWithTrailingSubtotal, listOf("total"))
        val subtotalOnlyMinor =
            ReceiptFieldExtractors.extractLabeledAmount(listOf("Sub-Total $419.99"), listOf("total"))
        val parsed =
            StructuredReceiptParser.parseReceipt(
                """
                Best Buy
                KitchenAid Stand Mixer $419.99
                Sub-Total $419.99
                Tax $34.65
                Total $454.64
                """.trimIndent(),
            )

        assertEquals(45464L, totalMinor)
        assertEquals(0L, subtotalOnlyMinor)
        assertEquals(45464L, parsed.totalMinor)
    }

    @Test
    fun captureDraftMapper_applySerialPlate_preservesExistingTitleAndCategory() {
        val existingDraft =
            CaptureDraftState(
                merchant = "Home Depot",
                title = "DeWalt 20V Brushless Drill",
                category = ItemCategory.TOOLS_HARDWARE,
                warrantyMonthsText = "36",
            )
        val plate =
            ParsedSerialPlateResult(
                manufacturer = "Bosch",
                productHint = "Dishwasher",
                modelNumber = "DCD791",
                serialNumber = "SN-998877",
                partOrSku = "SKU-441",
                manufactureYear = 2025,
                inferredCategory = ItemCategory.KITCHEN_APPLIANCE,
                confidence = 0.92f,
                rawText = "Bosch Dishwasher Model: DCD791 S/N: SN-998877 2025",
            )

        val updated = CaptureDraftMapper.applySerialPlate(existingDraft, plate)

        assertEquals("Home Depot", updated.merchant)
        assertEquals("DeWalt 20V Brushless Drill", updated.title)
        assertEquals(ItemCategory.TOOLS_HARDWARE, updated.category)
        assertEquals("DCD791", updated.modelNumber)
        assertEquals("SN-998877", updated.serialNumber)
        assertEquals("SKU-441", updated.sku)
        assertEquals("36", updated.warrantyMonthsText)
        assertTrue(updated.notes.contains("Mfg Year: 2025"))
    }
}
