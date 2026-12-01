package io.appfactory.keepbill

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class MainActivityIntentUiTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var app: KeepBillApplication

    @Before
    fun setUp() {
        KeepBillDatabase.closeAndResetForTests()
        app = ApplicationProvider.getApplicationContext()
        resetTestEnvironment(app.appContainer)
    }

    @After
    fun tearDown() {
        tearDownTestEnvironment(app.appContainer, app.applicationScope)
    }

    @Test
    fun launchMode_snapReceipt_opensCaptureInReceiptMode() {
        launchWithMode(MainActivity.MODE_SNAP_RECEIPT).use {
            composeRule.waitForText("Snap & Extract")
            composeRule.onNodeWithText("Snap & Extract").assertIsDisplayed()
            composeRule.onNodeWithText("Receipt / Invoice").assertIsSelected()
        }
    }

    @Test
    fun launchMode_scanSerial_opensCaptureInSerialPlateMode() {
        launchWithMode(MainActivity.MODE_SCAN_SERIAL).use {
            composeRule.waitForText("Snap & Extract")
            composeRule.onNodeWithText("Snap & Extract").assertIsDisplayed()
            composeRule.onNodeWithText("Serial Plate").assertIsSelected()
        }
    }

    @Test
    fun launchMode_expiryRadar_opensVaultWithExpiringFilterSelected() {
        val today = WarrantyDeadlineCalculator.todayEpochDay()
        runBlocking {
            app.appContainer.vaultRepository.upsertItem(
                VaultItem(
                    title = "Expiring Router",
                    merchant = "Micro Center",
                    category = ItemCategory.ELECTRONICS,
                    totalMinor = 19900L,
                    purchaseEpochDay = today - 20L,
                    returnDeadlineEpochDay = today - 5L,
                    warrantyExpiryEpochDay = today + 5L,
                ),
            )
        }
        launchWithMode(MainActivity.MODE_EXPIRY_RADAR).use {
            composeRule.waitForText("KeepBill")
            composeRule.waitForText("Expiring Router")
            composeRule.onNodeWithText("Expiring <=30d").performScrollTo().assertIsSelected()
            composeRule.onNodeWithText("Expiring Router").assertIsDisplayed()
        }
    }

    @Test
    fun actionSend_and_recreate_preservesDraftWithoutDuplicatingImport() {
        val sharedUri = createTempPngUri(app, "shared_receipt.png")
        val sendIntent =
            Intent(app, MainActivity::class.java).apply {
                action = Intent.ACTION_SEND
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, sharedUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        ActivityScenario.launch<MainActivity>(sendIntent).use { scenario ->
            composeRule.waitForText("Snap & Extract")
            composeRule.waitForText("Thermal-Ink Contrast Filter", timeoutMs = 10_000L)
            val mediaCountBeforeRecreate = vaultMediaFileCount(app)

            composeRule.scrollLazyColumnTo("Store / Manufacturer")
            composeRule.onNodeWithText("Store / Manufacturer").performTextReplacement("Preserved Store")
            composeRule.waitForText("Preserved Store")

            scenario.recreate()

            composeRule.scrollLazyColumnTo("Store / Manufacturer")
            composeRule.waitForText("Preserved Store")
            composeRule.onNodeWithText("Preserved Store").assertIsDisplayed()
            composeRule.scrollLazyColumnTo("Thermal-Ink Contrast Filter")
            composeRule.waitForText("Thermal-Ink Contrast Filter", timeoutMs = 10_000L)
            composeRule.scrollLazyColumnTo("Snap & Extract")
            composeRule.waitForText("Snap & Extract")
            assertEquals(mediaCountBeforeRecreate, vaultMediaFileCount(app))
        }
    }

    @Test
    fun actionSendMultiple_proTier_queuesTwoSharedImagesInBatchShoebox() {
        runBlocking {
            app.appContainer.entitlementRepository.setPreviewTier(AppTier.PRO)
        }
        val uri1 = createTempPngUri(app, "batch_1.png")
        val uri2 = createTempPngUri(app, "batch_2.png")
        val multiIntent =
            Intent(app, MainActivity::class.java).apply {
                action = Intent.ACTION_SEND_MULTIPLE
                type = "image/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(uri1, uri2))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        ActivityScenario.launch<MainActivity>(multiIntent).use {
            composeRule.waitForText("Snap & Extract")
            composeRule.waitForText("Pro Batch Shoebox Queue (2)", timeoutMs = 10_000L)
            composeRule.onNodeWithText("Pro Batch Shoebox Queue (2)").assertIsDisplayed()
            composeRule.scrollLazyColumnTo("Auto-File 2 Shoebox Receipts")
            composeRule.onNodeWithText("Auto-File 2 Shoebox Receipts").assertIsDisplayed()
        }
    }

    private fun launchWithMode(mode: String): ActivityScenario<MainActivity> {
        val intent =
            Intent(app, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_LAUNCH_MODE, mode)
            }
        return ActivityScenario.launch(intent)
    }
}
