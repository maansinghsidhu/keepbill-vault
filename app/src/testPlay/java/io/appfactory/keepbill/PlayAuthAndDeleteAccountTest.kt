package io.appfactory.keepbill

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AuthFailureReason
import io.appfactory.keepbill.platform.AuthFlowException
import io.appfactory.keepbill.platform.PlatformAccountAuthRepository
import io.appfactory.keepbill.platform.PlatformVaultRemoteServices
import io.appfactory.keepbill.ui.KeepBillApp
import io.appfactory.keepbill.ui.KeepBillViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class PlayAuthAndDeleteAccountTest {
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
    fun authScreen_toggleModes_forgotPassword_emailSignUp_syncAndLogoutDialog() {
        launchApp()
        openAuthScreenFromSettings()

        composeRule.onNodeWithText("Continue Without Account (Offline Mode)").performScrollTo().performClick()
        composeRule.waitForText("Vault Settings")

        openAuthScreenFromSettings()
        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()
        composeRule.waitForText("Create Your Cloud Vault")
        composeRule.onNodeWithText("Display Name (Optional)").assertIsDisplayed()

        composeRule.onNodeWithText("Sign In").performScrollTo().performClick()
        composeRule.waitForText("Sign In to KeepBill")
        composeRule.onNodeWithText("Forgot Password?").performScrollTo().performClick()
        composeRule.waitForText("Reset Password")
        composeRule.onAllNodesWithText("Email Address").onLast().performTextReplacement("alex.mercer@keepbill.app")
        composeRule.onNodeWithText("Send Reset Link").performClick()
        composeRule.waitForText("password reset link has been sent", substring = true)

        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()
        composeRule.onNodeWithText("Display Name (Optional)").performScrollTo().performTextReplacement("Alex Mercer")
        composeRule.onNodeWithText("Email Address").performScrollTo().performTextReplacement("alex.mercer@keepbill.app")
        composeRule.onNodeWithText("Password").performScrollTo().performTextReplacement("VaultPass123")
        composeRule.onNodeWithText("Create Account with Email").performScrollTo().performClick()

        composeRule.waitForText("Sync Now")
        composeRule.onNodeWithText("AM").assertIsDisplayed()
        composeRule.onNodeWithText("Alex Mercer").assertIsDisplayed()
        composeRule.onNodeWithText("alex.mercer@keepbill.app", substring = true).assertIsDisplayed()

        composeRule.scrollLazyColumnTo("Sync Now")
        composeRule.onNodeWithText("Sync Now").performClick()
        composeRule.waitForText("Last sync:", substring = true)

        verifyLogoutStayAndConfirm()
    }

    @Test
    fun deleteAccount_twoStepConfirmation_clearsCloudSessionAndKeepsLocalVaultItems() {
        val today = WarrantyDeadlineCalculator.todayEpochDay()
        runBlocking {
            container.vaultRepository.upsertItem(
                VaultItem(
                    title = "Bosch 800 Dishwasher",
                    merchant = "Bosch",
                    category = ItemCategory.KITCHEN_APPLIANCE,
                    totalMinor = 109900L,
                    purchaseEpochDay = today,
                    warrantyExpiryEpochDay = today + 365L,
                ),
            )
        }
        launchApp()
        openAuthScreenFromSettings()

        composeRule.onNodeWithText("Email Address").performScrollTo().performTextReplacement("alex@keepbill.app")
        composeRule.onNodeWithText("Password").performScrollTo().performTextReplacement("VaultPass123")
        composeRule.onNodeWithText("Sign In with Email").performScrollTo().performClick()
        composeRule.waitForText("Sync Now")

        composeRule.scrollLazyColumnTo("Delete Account")
        composeRule.onNodeWithText("Delete Account").performClick()
        composeRule.waitForText("Delete Account?")
        composeRule.onAllNodesWithText("Continue").onLast().performClick()

        composeRule.waitForText("Confirm Permanent Deletion")
        composeRule.onAllNodesWithText("Type DELETE to confirm").onLast().performTextReplacement("DELETE")
        composeRule.onAllNodesWithText("Delete Forever").onLast().performClick()

        composeRule.waitForText("Sign In / Create Account")
        assertEquals(AccountState.SignedOut, viewModel.uiState.value.accountState)
        val remaining = runBlocking { container.vaultRepository.getAllItemsSync() }
        assertEquals(1, remaining.size)
        assertEquals("Bosch 800 Dishwasher", remaining.first().title)

        composeRule.onNodeWithText("Vault").performClick()
        composeRule.waitForText("Bosch 800 Dishwasher")
        composeRule.onNodeWithText("Bosch 800 Dishwasher").assertIsDisplayed()
    }

    private fun openAuthScreenFromSettings() {
        if (composeRule.onAllNodesWithText("Vault Settings").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.waitForText("Vault Settings")
        }
        composeRule.scrollLazyColumnTo("Sign In / Create Account")
        composeRule.onNodeWithText("Sign In / Create Account").performClick()
        composeRule.waitForText("Sign In to KeepBill")
    }

    private fun verifyLogoutStayAndConfirm() {
        composeRule.scrollLazyColumnTo("Log Out")
        composeRule.onNodeWithText("Log Out").performClick()
        composeRule.waitForText("Log Out of Cloud Sync?")
        composeRule.onAllNodesWithText("Stay Signed In").onLast().performClick()
        composeRule.waitUntilWithIdle(5_000L) {
            composeRule.onAllNodesWithText("Log Out of Cloud Sync?").fetchSemanticsNodes().isEmpty()
        }
        assertTrue(viewModel.uiState.value.accountState is AccountState.SignedIn)

        composeRule.scrollLazyColumnTo("Log Out")
        composeRule.onNodeWithText("Log Out").performClick()
        composeRule.waitForText("Log Out of Cloud Sync?")
        composeRule.onAllNodesWithText("Log Out").onLast().performClick()
        composeRule.waitForText("Sign In / Create Account")
    }

    private fun launchApp() {
        composeRule.setContent {
            KeepBillApp(viewModel = viewModel)
        }
        composeRule.waitForText("KeepBill")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayPlatformAuthAndRemoteContractTest {
    @Test
    fun platformAccountAuthRepository_validationResetAndDeleteOrder_enforced() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repo = PlatformAccountAuthRepository(context, scope)
            runBlocking {
                repo.signOut()

                val badEmailRes = repo.signInWithEmail("not-an-email", "VaultPass123")
                assertTrue(badEmailRes.isFailure)
                assertEquals(
                    AuthFailureReason.INVALID_CREDENTIALS,
                    (badEmailRes.exceptionOrNull() as AuthFlowException).reason,
                )

                val weakPwRes = repo.signUpWithEmail("Alex", "alex@keepbill.app", "short7")
                assertTrue(weakPwRes.isFailure)
                assertEquals(
                    AuthFailureReason.WEAK_PASSWORD,
                    (weakPwRes.exceptionOrNull() as AuthFlowException).reason,
                )

                assertTrue(repo.sendPasswordReset("invalid-email").isFailure)
                assertTrue(repo.sendPasswordReset("alex@keepbill.app").isSuccess)

                val signedIn = repo.signUpWithEmail("Alex Mercer", "alex@keepbill.app", "VaultPass123").getOrThrow()
                assertTrue(repo.accountState.value is AccountState.SignedIn)

                val failingDelete = repo.deleteAccount { Result.failure(IllegalStateException("network down")) }
                assertTrue(failingDelete.isFailure)
                assertTrue(repo.accountState.value is AccountState.SignedIn)

                var deletedUid: String? = null
                var stateDuringCloudCleanup: AccountState? = null
                val deleteResult =
                    repo.deleteAccount { uid ->
                        deletedUid = uid
                        stateDuringCloudCleanup = repo.accountState.value
                        Result.success(Unit)
                    }

                assertTrue(deleteResult.isSuccess)
                assertEquals(signedIn.uid, deletedUid)
                assertTrue(stateDuringCloudCleanup is AccountState.SignedIn)
                assertEquals(AccountState.SignedOut, repo.accountState.value)
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun platformVaultRemoteServices_rejectsPayloadExceeding512Kb() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val remoteServices = PlatformVaultRemoteServices(context)
        val signedIn =
            AccountState.SignedIn(
                uid = "user-123",
                displayName = "Alex Mercer",
                email = "alex@keepbill.app",
                provider = "Email & Password",
                isPreviewSession = false,
            )
        val oversizedJson = "{\"payload\":\"" + "x".repeat(524_289) + "\"}"
        val smallJson = "{\"schemaVersion\":1,\"items\":[]}"

        runBlocking {
            val rejected = remoteServices.syncVaultSnapshot(signedIn, oversizedJson, itemCount = 1)
            assertTrue(rejected.isFailure)
            val message = rejected.exceptionOrNull()?.message.orEmpty()
            assertTrue("Expected 512 KB error message, got: $message", message.contains("512 KB"))

            val accepted = remoteServices.syncVaultSnapshot(signedIn, smallJson, itemCount = 0)
            assertTrue(accepted.isSuccess)
        }
    }
}
