package io.appfactory.keepbill

import android.app.Application
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.KeepBillApp
import io.appfactory.keepbill.ui.KeepBillDestination
import io.appfactory.keepbill.ui.KeepBillViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-420dpi")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var testScope: CoroutineScope
    private lateinit var container: AppContainer
    private val viewModelStore = ViewModelStore()
    private lateinit var viewModel: KeepBillViewModel

    private val signInMatcher: SemanticsMatcher =
        hasText("Enable Local FOSS Profile") or
            hasText("Sign In / Create Account")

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
    fun freeTier_vaultEmptyState_hidesRadarAndFilters_untilItemSaved() {
        launchApp()

        composeRule.onNodeWithText("KeepBill").assertIsDisplayed()
        composeRule.scrollLazyColumnTo("Your Archival Vault Is Empty")
        composeRule.onNodeWithText("Your Archival Vault Is Empty").assertIsDisplayed()
        composeRule.onNodeWithText("Snap First Receipt").assertIsDisplayed()
        composeRule.onNodeWithText("Try Sample").assertIsDisplayed()
        composeRule.onNodeWithText("Import PDF").assertIsDisplayed()
        composeRule.onNodeWithText("PROTECTED VAULT VALUE").assertDoesNotExist()
        composeRule.onNodeWithText("All Categories").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Search receipts, serials, or concepts").assertDoesNotExist()

        composeRule.onNodeWithText("Snap").performClick()
        composeRule.waitForText("Snap & Extract")
        composeRule.onNodeWithText("Claims & Tax").performClick()
        composeRule.waitForText("Claims, Radar & Tax")
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForText("Vault Settings")
        composeRule.onNodeWithText("Vault").performClick()
        composeRule.waitForText("Try Sample")

        composeRule.onNodeWithText("Try Sample").performClick()
        composeRule.waitUntilWithIdle(15_000L) {
            !viewModel.uiState.value.captureDraft.isProcessing &&
                viewModel.uiState.value.captureDraft.enhancedBitmap != null
        }
        composeRule.scrollLazyColumnTo("Store / Manufacturer")
        composeRule.onNodeWithText("Store / Manufacturer").performTextReplacement("Best Buy")
        composeRule.scrollLazyColumnTo("Product / Receipt Title")
        composeRule.onNodeWithText("Product / Receipt Title").performTextReplacement("KitchenAid Stand Mixer")
        composeRule.scrollLazyColumnTo("Seal & Save to Vault")
        composeRule.onNodeWithText("Seal & Save to Vault").performScrollTo().performClick()

        composeRule.waitUntilWithIdle(10_000L) {
            viewModel.uiState.value.currentDestination == KeepBillDestination.VAULT &&
                viewModel.uiState.value.allItems.isNotEmpty()
        }
        composeRule.dismissDetailSheetIfOpen(viewModel)
        composeRule.scrollLazyColumnTo("PROTECTED VAULT VALUE")
        composeRule.onNodeWithText("PROTECTED VAULT VALUE").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search receipts, serials, or concepts").assertIsDisplayed()
        composeRule.onNodeWithText("All Categories").assertIsDisplayed()

        // First tap on Semantic (Pro) while on Free tier must open Plans & Pro immediately
        composeRule.onNodeWithText("Semantic (Pro)").performScrollTo().performClick()
        composeRule.waitForText("KeepBill Plans & Pro")
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForText("PROTECTED VAULT VALUE")
    }

    @Test
    fun vault_filters_noMatchesClear_and_detailClaimStatusPdfAndDelete() {
        seedMixerAndPrinter()
        launchApp()
        composeRule.waitForText("KitchenAid Mixer")
        composeRule.waitForText("Office Laser Printer")

        composeRule.onNodeWithText("Return Open").performScrollTo().performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Office Laser Printer").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("KitchenAid Mixer").assertIsDisplayed()

        composeRule.onNodeWithText("Expiring <=30d").performScrollTo().performClick()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("KitchenAid Mixer").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Office Laser Printer").assertIsDisplayed()

        composeRule.onNodeWithText("Tax Deductible").performScrollTo().performClick()
        composeRule.onNodeWithText("Office Laser Printer").assertIsDisplayed()

        composeRule.onNodeWithText("All").performScrollTo().performClick()
        composeRule.onNode(hasText("Kitchen & Appliances") and isSelectable()).performScrollTo().performClick()
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText("Office Laser Printer").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("All Categories").performScrollTo().performClick()
        composeRule
            .onNodeWithContentDescription("Search receipts, serials, or concepts")
            .performTextReplacement("zzzz-unmatched-query")
        composeRule.waitForText("No vaulted receipts match this filter.")
        composeRule.scrollLazyColumnTo("Clear Search & Filters")
        composeRule.onNodeWithText("Clear Search & Filters").performClick()
        composeRule.waitForText("Office Laser Printer")

        composeRule.scrollLazyColumnTo("KitchenAid Mixer")
        composeRule.onNodeWithText("KitchenAid Mixer").performClick()
        composeRule.waitForText("Generate 1-Tap Claim Packet PDF")
        composeRule.waitForIdle()
        // Material 3 ModalBottomSheet renders inside a Dialog window where Robolectric pointer injection
        // can drop Dialog touch events; assert visibility then invoke the node's OnClick semantics action.
        composeRule.onNodeWithText("Claim Ready").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntilWithIdle(
            5_000L,
            diagnostics = {
                val s = viewModel.uiState.value
                "sel=${s.selectedItemId}, msg=${s.statusMessage}, statuses=${s.allItems.map { it.claimStatus }}"
            },
        ) {
            composeRule.onAllNodesWithText("CLAIM READY").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Claim Ready").assertIsSelected()
        composeRule
            .onNodeWithText("Generate 1-Tap Claim Packet PDF")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule
            .onNodeWithText("Remove From Vault")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForText("Remove From Vault?")
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText("KitchenAid Mixer").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForText("Undo")
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText("KitchenAid Mixer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.dismissDetailSheetIfOpen(viewModel)
        composeRule.onAllNodesWithText("KitchenAid Mixer").onFirst().assertIsDisplayed()

        // Confirm permanent delete when confirmation dialog is confirmed and not undone
        composeRule.onAllNodesWithText("KitchenAid Mixer").onFirst().performClick()
        composeRule.waitForText("Remove From Vault")
        composeRule
            .onNodeWithText("Remove From Vault")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForText("Remove From Vault?")
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText("KitchenAid Mixer").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun proPreview_structuredParser_multiItemSplit_and_semanticSearch() {
        launchApp()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForText("Vault Settings")
        composeRule.scrollLazyColumnTo("Developer & Preview Options")
        composeRule.onNodeWithText("Developer & Preview Options").performClick()
        composeRule.waitForText("Pro Preview")
        composeRule.scrollLazyColumnTo("Pro Preview")
        composeRule.onNodeWithText("Pro Preview").performClick()
        composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.tier == AppTier.PRO }
        composeRule.scrollLazyColumnTo("KEEPBILL PRO")
        composeRule.onNodeWithText("KEEPBILL PRO").assertIsDisplayed()

        composeRule.onNodeWithText("Snap").performClick()
        composeRule.waitForText("Snap & Extract")
        composeRule.scrollLazyColumnTo("Interactive Demo Receipt & Serial-Plate Bench")
        composeRule.onNodeWithText("Home Depot · Multi-Tool").performScrollTo().performClick()

        composeRule.waitUntilWithIdle(15_000L) {
            !viewModel.uiState.value.captureDraft.isProcessing &&
                viewModel.uiState.value.captureDraft.detectedLines.size > 1
        }
        composeRule.scrollLazyColumnTo("Pro Multi-Item Receipt Splitter", substring = true)
        composeRule.onNodeWithText("Pro Multi-Item Receipt Splitter", substring = true).assertIsDisplayed()
        composeRule.scrollLazyColumnTo("Split Into 3 Individual Warranties")
        composeRule.onNodeWithText("Split Into 3 Individual Warranties").performScrollTo().performClick()

        composeRule.waitUntilWithIdle(
            15_000L,
            diagnostics = {
                val s = viewModel.uiState.value
                "dest=${s.currentDestination}, items=${s.allItems.size}, " +
                    "split=${s.captureDraft.selectedSplitIndices}, msg=${s.statusMessage}"
            },
        ) {
            viewModel.uiState.value.allItems.size == 3 &&
                viewModel.uiState.value.currentDestination == KeepBillDestination.VAULT
        }
        composeRule.dismissDetailSheetIfOpen(viewModel)
        composeRule.scrollLazyColumnTo("DeWalt 20V MAX Brushless Drill Kit")
        composeRule.waitForText("DeWalt 20V MAX Brushless Drill Kit", timeoutMs = 10_000L)

        composeRule.onNodeWithText("Semantic AI").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("Search receipts, serials, or concepts")
            .performTextReplacement("power tools")
        composeRule.waitUntilWithIdle(5_000L) {
            viewModel.uiState.value.searchQuery == "power tools" &&
                viewModel.uiState.value.semanticMatchReasons.isNotEmpty()
        }
        composeRule.onAllNodesWithText("DeWalt 20V MAX Brushless Drill Kit").onFirst().assertIsDisplayed()
    }

    @Test
    fun claimsTax_and_settings_allInteractiveControls() {
        val today = WarrantyDeadlineCalculator.todayEpochDay()
        val thisYear = WarrantyDeadlineCalculator.taxYearOf(today)
        runBlocking {
            container.vaultRepository.upsertItem(
                VaultItem(
                    title = "MacBook Workstation",
                    merchant = "Apple Store",
                    category = ItemCategory.OFFICE_DEDUCTIBLE,
                    totalMinor = 173092L,
                    taxMinor = 13192L,
                    purchaseEpochDay = today,
                    isTaxDeductible = true,
                ),
            )
        }
        launchApp()

        composeRule.onNodeWithText("Claims & Tax").performClick()
        composeRule.waitForText("Claims, Radar & Tax")
        composeRule.scrollLazyColumnTo("Run Offline Radar Alert Check Now")
        composeRule.onNodeWithText("Run Offline Radar Alert Check Now").assertIsDisplayed().performClick()
        composeRule.scrollLazyColumnTo("Export Complete ZIP (JSON + CSV + Photos)")
        composeRule.onNodeWithText("CSV Register").assertIsDisplayed()
        composeRule.onNodeWithText("JSON Backup").assertIsDisplayed()
        composeRule.scrollLazyColumnTo("Year-End Deductible Tax Bundle (Pro)")
        composeRule.onNodeWithText((thisYear - 1).toString()).performScrollTo().performClick()
        composeRule.onNodeWithText(thisYear.toString()).performScrollTo().performClick()
        composeRule.onNodeWithText("Preview Pro for Tax Bundle Exports").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForText("Vault Settings")
        composeRule.scrollLazyColumnTo("Developer & Preview Options")
        composeRule.onNodeWithText("Developer & Preview Options").performClick()
        composeRule.waitForText("Pro Preview")
        composeRule.scrollLazyColumnTo("Pro Preview")
        composeRule.onNodeWithText("Pro Preview").performClick()
        composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.tier == AppTier.PRO }
        composeRule.scrollLazyColumnTo("KEEPBILL PRO")
        composeRule.onNodeWithText("KEEPBILL PRO").assertIsDisplayed()
        composeRule.scrollLazyColumnTo("App Preferences")
        composeRule.onNodeWithText("Vault Obsidian").performScrollTo().performClick()
        composeRule.onNodeWithText("EUR").performScrollTo().performClick()

        val dynamicSwitch = hasText("Material You Dynamic Palette") and isToggleable()
        composeRule.scrollLazyColumnTo(dynamicSwitch)
        composeRule.onNode(dynamicSwitch).assertIsOff().performClick()
        composeRule.waitUntilWithIdle(5_000L) { viewModel.uiState.value.settings.dynamicColor }
        composeRule.onNode(dynamicSwitch).assertIsOn()

        val alert30Switch = hasText("30-Day Return & Warranty Alerts") and isToggleable()
        composeRule.scrollLazyColumnTo(alert30Switch)
        composeRule.onNode(alert30Switch).assertIsOn().performClick()
        composeRule.waitUntilWithIdle(5_000L) { !viewModel.uiState.value.settings.alerts30dEnabled }
        composeRule.onNode(alert30Switch).assertIsOff()

        exerciseSettingsAccountSyncAndLogout()

        composeRule.onNodeWithText("Claims & Tax").performClick()
        composeRule.waitForText("Claims, Radar & Tax")
        composeRule.scrollLazyColumnTo("Tax Bundle PDF")
        composeRule.onNodeWithText("Tax Bundle PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Tax CSV").assertIsDisplayed()
    }

    @Test
    fun darkThemeAndExpandedWidth_rendersCleanlyWithoutErrors() {
        runBlocking {
            container.preferencesRepository.setThemeMode(ThemeMode.DARK)
        }
        viewModel = viewModelStore.createKeepBillViewModel(app, container)
        launchApp(widthSizeClass = WindowWidthSizeClass.Expanded)

        composeRule.waitUntilWithIdle(5_000L) {
            viewModel.uiState.value.settings.themeMode == ThemeMode.DARK
        }
        composeRule.onNodeWithText("KeepBill").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Select a receipt or snap your first item to inspect warranty coverage and generate Claim PDFs.",
            ).assertIsDisplayed()
    }

    private fun seedMixerAndPrinter() {
        val today = WarrantyDeadlineCalculator.todayEpochDay()
        runBlocking {
            container.vaultRepository.upsertItem(
                VaultItem(
                    title = "KitchenAid Mixer",
                    merchant = "Best Buy",
                    category = ItemCategory.KITCHEN_APPLIANCE,
                    totalMinor = 39900L,
                    purchaseEpochDay = today,
                    returnDeadlineEpochDay = today + 15L,
                    warrantyExpiryEpochDay = today + 365L,
                ),
            )
            container.vaultRepository.upsertItem(
                VaultItem(
                    title = "Office Laser Printer",
                    merchant = "Staples",
                    category = ItemCategory.OFFICE_DEDUCTIBLE,
                    totalMinor = 24900L,
                    purchaseEpochDay = today - 20L,
                    returnDeadlineEpochDay = today - 5L,
                    warrantyExpiryEpochDay = today + 5L,
                    isTaxDeductible = true,
                ),
            )
        }
    }

    private fun exerciseSettingsAccountSyncAndLogout() {
        val accountHeader = hasText("Local Profile & Snapshots") or hasText("Account & Cloud Sync")
        composeRule.scrollLazyColumnTo(accountHeader)
        composeRule.scrollLazyColumnTo(signInMatcher)
        composeRule.onNode(signInMatcher).performClick()

        val postSignInAction = hasText("Save Snapshot") or hasText("Continue with Google")
        composeRule.waitForNode(postSignInAction)
        if (composeRule.onAllNodesWithText("Continue with Google").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Continue with Google").performScrollTo().performClick()
        }

        val syncAction = hasText("Save Snapshot") or hasText("Sync Now")
        composeRule.waitForNode(syncAction)
        composeRule.scrollLazyColumnTo(syncAction)
        composeRule.onNode(syncAction).performClick()
        composeRule.waitForText("Last sync:", substring = true)

        composeRule.scrollLazyColumnTo("Log Out")
        composeRule.onNodeWithText("Log Out").performClick()
        composeRule.waitForText("Log Out of Cloud Sync?")
        composeRule.onAllNodesWithText("Log Out").onLast().performClick()
        composeRule.waitForNode(signInMatcher)
    }

    private fun launchApp(widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact) {
        composeRule.setContent {
            KeepBillApp(
                viewModel = viewModel,
                widthSizeClass = widthSizeClass,
            )
        }
        composeRule.waitForText("KeepBill")
    }
}
