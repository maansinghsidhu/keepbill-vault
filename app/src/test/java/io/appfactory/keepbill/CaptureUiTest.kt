package io.appfactory.keepbill

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.CaptureMode
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.KeepBillApp
import io.appfactory.keepbill.ui.KeepBillViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class CaptureUiTest {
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
    fun capture_serialPlateMode_numericValidation_taxSwitch_and_save() {
        launchApp()

        composeRule.onNodeWithText("Snap").performClick()
        composeRule.waitForText("Snap & Extract")

        composeRule.onNodeWithText("Serial Plate").performScrollTo().performClick()
        composeRule.onNodeWithText("Serial Plate").assertIsSelected()

        composeRule.scrollLazyColumnTo("Interactive Demo Receipt & Serial-Plate Bench")
        composeRule.onNodeWithText("Bosch · Serial Plate").performScrollTo().performClick()
        composeRule.waitUntilWithIdle(15_000L) {
            !viewModel.uiState.value.captureDraft.isProcessing &&
                viewModel.uiState.value.captureDraft.productBitmap != null
        }

        composeRule.scrollLazyColumnTo("Date (YYYY-MM-DD)")
        composeRule.onNodeWithText("Date (YYYY-MM-DD)").performTextReplacement("2026-99-99")
        composeRule.waitForText("Use YYYY-MM-DD (1970-2100)")
        composeRule.onNodeWithText("Use YYYY-MM-DD (1970-2100)").assertIsDisplayed()

        composeRule.onNodeWithText("Date (YYYY-MM-DD)").performTextReplacement("2026-11-15")
        composeRule.onNodeWithText("Use YYYY-MM-DD (1970-2100)").assertDoesNotExist()

        composeRule.scrollLazyColumnTo("Return Days")
        composeRule.onNodeWithText("Return Days").performTextReplacement("")
        composeRule.onNodeWithText("Return Days").performTextReplacement("45")
        composeRule.scrollLazyColumnTo("Warranty Months")
        composeRule.onNodeWithText("Warranty Months").performTextReplacement("")
        composeRule.onNodeWithText("Warranty Months").performTextReplacement("24")
        assertEquals(45, viewModel.uiState.value.captureDraft.returnWindowDays)
        assertEquals(24, viewModel.uiState.value.captureDraft.warrantyMonths)

        composeRule.scrollLazyColumnTo("Store / Manufacturer")
        composeRule.onNodeWithText("Store / Manufacturer").performTextReplacement("Bosch")
        composeRule.scrollLazyColumnTo("Product / Receipt Title")
        composeRule.onNodeWithText("Product / Receipt Title").performTextReplacement("800 Series Dishwasher")

        val taxSwitch = hasText("Flag as Tax Deductible") and isToggleable()
        composeRule.scrollLazyColumnTo(taxSwitch)
        composeRule.onNode(taxSwitch).assertIsOff().performClick()
        composeRule.onNode(taxSwitch).assertIsOn()

        composeRule.scrollLazyColumnTo("Seal & Save to Vault")
        composeRule.onNodeWithText("Seal & Save to Vault").performScrollTo().performClick()

        composeRule.waitUntilWithIdle(10_000L) {
            viewModel.uiState.value.currentDestination == io.appfactory.keepbill.ui.KeepBillDestination.VAULT &&
                viewModel.uiState.value.allItems.isNotEmpty()
        }
        composeRule.dismissDetailSheetIfOpen(viewModel)
        composeRule.scrollLazyColumnTo("800 Series Dishwasher")
        composeRule.onAllNodesWithText("800 Series Dishwasher").onFirst().assertIsDisplayed()
        composeRule.scrollLazyColumnTo("TAX DEDUCTIBLE")
        composeRule.onAllNodesWithText("TAX DEDUCTIBLE").onFirst().assertIsDisplayed()
    }

    @Test
    fun capture_serialPlateProcessCapturedBitmap_preservesExistingReceiptPhoto() {
        launchApp()
        val receiptBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val plateBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.LTGRAY) }
        try {
            viewModel.onAction(KeepBillAction.ProcessCapturedBitmap(receiptBmp))
            composeRule.waitUntilWithIdle(10_000L) {
                !viewModel.uiState.value.captureDraft.isProcessing &&
                    viewModel.uiState.value.captureDraft.savedReceiptPath != null
            }
            val originalReceiptPath = viewModel.uiState.value.captureDraft.savedReceiptPath

            viewModel.onAction(KeepBillAction.UpdateDraft { it.copy(captureMode = CaptureMode.SERIAL_PLATE) })
            viewModel.onAction(KeepBillAction.ProcessCapturedBitmap(plateBmp))
            composeRule.waitUntilWithIdle(10_000L) {
                !viewModel.uiState.value.captureDraft.isProcessing &&
                    viewModel.uiState.value.captureDraft.savedProductPath != null
            }

            val draft = viewModel.uiState.value.captureDraft
            assertEquals(originalReceiptPath, draft.savedReceiptPath)
            assertNotNull(draft.originalBitmap)
            assertNotNull(draft.productBitmap)
            assertNotNull(draft.savedProductPath)
        } finally {
            receiptBmp.recycle()
            plateBmp.recycle()
        }
    }

    @Test
    fun capture_proBatchShoebox_queueDemoAndAutoFile() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
        }
        viewModel = viewModelStore.createKeepBillViewModel(app, container)
        launchApp()
        composeRule.waitUntil(5_000L) { viewModel.uiState.value.tier == AppTier.PRO }

        composeRule.onNodeWithText("Snap").performClick()
        composeRule.waitForText("Snap & Extract")

        composeRule.onNodeWithText("Batch Shoebox").performScrollTo().performClick()
        composeRule.waitForText("Pro Batch Shoebox Queue (0)")
        composeRule.onNodeWithText("Pro Batch Shoebox Queue (0)").assertIsDisplayed()

        composeRule.onNodeWithText("Demo Receipt").performClick()
        composeRule.waitUntilWithIdle(15_000L) {
            !viewModel.uiState.value.captureDraft.isProcessing &&
                viewModel.uiState.value.captureDraft.merchant.isNotBlank()
        }

        composeRule.scrollLazyColumnTo("Queue in Batch Shoebox")
        composeRule.onNodeWithText("Queue in Batch Shoebox").performScrollTo().performClick()

        composeRule.waitUntilWithIdle(
            10_000L,
            diagnostics = {
                val s = viewModel.uiState.value
                "tier=${s.tier}, mode=${s.captureDraft.captureMode}, " +
                    "queue=${s.captureDraft.batchQueue.size}, msg=${s.statusMessage}"
            },
        ) { viewModel.uiState.value.captureDraft.batchQueue.size == 1 }
        composeRule.scrollLazyColumnTo("Pro Batch Shoebox Queue (1)")
        composeRule.waitForText("Pro Batch Shoebox Queue (1)")
        composeRule.scrollLazyColumnTo("Auto-File 1 Shoebox Receipts")
        composeRule.onNodeWithText("Auto-File 1 Shoebox Receipts").performScrollTo().performClick()

        composeRule.waitForText("Michelin X-Ice Snow 225/55R17", substring = true, timeoutMs = 10_000L)
        composeRule.dismissDetailSheetIfOpen(viewModel)
        composeRule
            .onAllNodesWithText("Michelin X-Ice Snow 225/55R17", substring = true)
            .onFirst()
            .assertIsDisplayed()
    }

    private fun launchApp() {
        composeRule.setContent {
            KeepBillApp(viewModel = viewModel)
        }
        composeRule.waitForText("KeepBill")
    }
}
