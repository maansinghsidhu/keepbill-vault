package io.appfactory.keepbill.ui

import android.content.Context
import io.appfactory.keepbill.AppContainer
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.AuthFailureReason
import io.appfactory.keepbill.platform.AuthFlowException
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class VaultAccountRouter(
    private val appContext: Context,
    private val container: AppContainer,
    private val exportCoordinator: VaultExportCoordinator,
    private val uiState: MutableStateFlow<KeepBillUiState>,
    private val onRefreshFiltered: () -> Unit,
    private val onPersistState: (Boolean) -> Unit,
) {
    suspend fun handleAction(action: KeepBillAction) {
        if (handleAuthFlowAction(action) ||
            handleAccountDeletionAction(action) ||
            applyPreferenceAction(container.preferencesRepository, action)
        ) {
            return
        }
        when (action) {
            is KeepBillAction.SetPreviewTier -> applyPreviewTier(container, uiState, onRefreshFiltered, action.tier)
            KeepBillAction.RestorePurchases -> restorePurchases(container, uiState)
            KeepBillAction.SyncVaultSnapshot -> syncVaultSnapshot(exportCoordinator, uiState)
            KeepBillAction.ClearExportCache -> clearExportCache(appContext, uiState)
            KeepBillAction.RefreshExportCacheSize ->
                uiState.update { it.copy(exportCacheBytes = ShareFileHelper.exportCacheSizeBytes(appContext)) }
            is KeepBillAction.OpenPolicyDocument -> {
                uiState.update { it.copy(activePolicyDoc = action.doc) }
                onPersistState(false)
            }
            else -> Unit
        }
    }

    private suspend fun handleAuthFlowAction(action: KeepBillAction): Boolean {
        when (action) {
            is KeepBillAction.OpenAuthScreen -> openAuthScreen(uiState, onPersistState, action.isSignUp)
            KeepBillAction.DismissAuthScreen -> {
                uiState.update {
                    it.copy(
                        showAuthScreen = false,
                        isAuthBusy = false,
                        authErrorMessage = null,
                        authNoticeMessage = null,
                        showForgotPasswordDialog = false,
                    )
                }
                onPersistState(false)
            }
            is KeepBillAction.SetAuthMode -> {
                uiState.update {
                    it.copy(authIsSignUp = action.isSignUp, authErrorMessage = null, authNoticeMessage = null)
                }
                onPersistState(false)
            }
            KeepBillAction.ClearAuthMessages ->
                uiState.update { it.copy(authErrorMessage = null, authNoticeMessage = null) }
            is KeepBillAction.SignIn ->
                handleAuthResult(uiState, onPersistState, container.accountAuthRepository.signIn(action.activity))
            is KeepBillAction.SignInWithEmail ->
                handleAuthResult(
                    uiState,
                    onPersistState,
                    container.accountAuthRepository.signInWithEmail(action.email, action.password),
                )
            is KeepBillAction.SignUpWithEmail ->
                handleAuthResult(
                    uiState,
                    onPersistState,
                    container.accountAuthRepository.signUpWithEmail(action.displayName, action.email, action.password),
                )
            is KeepBillAction.SetForgotPasswordOpen ->
                uiState.update { it.copy(showForgotPasswordDialog = action.open, authErrorMessage = null) }
            is KeepBillAction.SendPasswordReset -> sendPasswordReset(action.email)
            else -> return false
        }
        return true
    }

    private suspend fun handleAccountDeletionAction(action: KeepBillAction): Boolean {
        when (action) {
            is KeepBillAction.SetLogoutConfirmOpen -> {
                uiState.update { it.copy(showLogoutConfirm = action.open) }
                onPersistState(false)
            }
            KeepBillAction.SignOut -> performSignOut()
            is KeepBillAction.SetDeleteAccountStep -> {
                uiState.update { it.copy(deleteAccountStep = action.step, reauthErrorMessage = null) }
                onPersistState(false)
            }
            KeepBillAction.ConfirmDeleteAccount -> performDeleteAccount()
            is KeepBillAction.ReauthenticateGoogleAndDelete ->
                reauthAndDelete { container.accountAuthRepository.reauthenticateWithGoogle(action.activity) }
            is KeepBillAction.ReauthenticatePasswordAndDelete ->
                reauthAndDelete { container.accountAuthRepository.reauthenticateWithPassword(action.password) }
            KeepBillAction.DismissReauthDialog -> {
                uiState.update {
                    it.copy(showReauthDialog = false, reauthErrorMessage = null, isDeletingAccount = false)
                }
                onPersistState(false)
            }
            else -> return false
        }
        return true
    }

    private suspend fun sendPasswordReset(email: String) {
        uiState.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        container.accountAuthRepository.sendPasswordReset(email).fold(
            onSuccess = {
                uiState.update {
                    it.copy(
                        isAuthBusy = false,
                        showForgotPasswordDialog = false,
                        authNoticeMessage =
                        "If an account exists for ${email.trim()}, a password reset link has been sent.",
                    )
                }
            },
            onFailure = { err ->
                uiState.update {
                    it.copy(
                        isAuthBusy = false,
                        authErrorMessage = err.message ?: "Could not send password reset email.",
                    )
                }
            },
        )
    }

    private suspend fun performSignOut() {
        container.accountAuthRepository.signOut()
        container.preferencesRepository.clearSyncOutcome()
        uiState.update {
            it
                .copy(
                    showLogoutConfirm = false,
                    deleteAccountStep = 0,
                    showReauthDialog = false,
                ).withStatus("Signed out. Your on-device receipts remain safe offline.")
        }
        onPersistState(false)
    }

    private suspend fun performDeleteAccount() {
        uiState.update { it.copy(isDeletingAccount = true, reauthErrorMessage = null) }
        val res =
            container.accountAuthRepository.deleteAccount { uid ->
                container.remoteServices.deleteUserCloudData(uid)
            }
        res.fold(
            onSuccess = {
                container.preferencesRepository.clearSyncOutcome()
                uiState.update {
                    it
                        .copy(
                            deleteAccountStep = 0,
                            showReauthDialog = false,
                            reauthErrorMessage = null,
                            isDeletingAccount = false,
                        ).withStatus("Cloud account and synced backups deleted. Local receipts stay on this device.")
                }
                onPersistState(false)
            },
            onFailure = { err ->
                val reason = (err as? AuthFlowException)?.reason
                if (reason == AuthFailureReason.RECENT_LOGIN_REQUIRED) {
                    uiState.update {
                        it.copy(
                            deleteAccountStep = 0,
                            showReauthDialog = true,
                            reauthErrorMessage = null,
                            isDeletingAccount = false,
                        )
                    }
                } else {
                    uiState.update {
                        it
                            .copy(
                                deleteAccountStep = 0,
                                isDeletingAccount = false,
                            ).withStatus(err.message ?: "Could not delete account right now.")
                    }
                }
                onPersistState(false)
            },
        )
    }

    private suspend fun reauthAndDelete(reauthCall: suspend () -> Result<Unit>) {
        uiState.update { it.copy(isDeletingAccount = true, reauthErrorMessage = null) }
        reauthCall().fold(
            onSuccess = { performDeleteAccount() },
            onFailure = { err ->
                uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        reauthErrorMessage = err.message ?: "Verification could not be completed.",
                    )
                }
            },
        )
    }
}

private suspend fun applyPreferenceAction(
    preferencesRepository: UserPreferencesRepository,
    action: KeepBillAction,
): Boolean {
    when (action) {
        is KeepBillAction.SetThemeMode -> preferencesRepository.setThemeMode(action.mode)
        is KeepBillAction.SetDynamicColor -> preferencesRepository.setDynamicColor(action.enabled)
        is KeepBillAction.SetDefaultCurrency -> preferencesRepository.setDefaultCurrency(action.currency)
        is KeepBillAction.SetAlerts30d -> preferencesRepository.setAlerts30d(action.enabled)
        is KeepBillAction.SetAlerts7d -> preferencesRepository.setAlerts7d(action.enabled)
        is KeepBillAction.SetHapticFeedback -> preferencesRepository.setHapticFeedback(action.enabled)
        else -> return false
    }
    return true
}

private suspend fun applyPreviewTier(
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
    onRefreshFiltered: () -> Unit,
    tier: AppTier,
) {
    container.entitlementRepository.setPreviewTier(tier)
    onRefreshFiltered()
    val msg =
        if (tier == AppTier.PRO) {
            "KeepBill Pro enabled — structured vision parser & semantic search active"
        } else {
            "Switched to KeepBill Free"
        }
    uiState.update { it.copy(statusMessage = msg) }
}

private suspend fun restorePurchases(
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    container.entitlementRepository.refreshEntitlements()
    val active = container.entitlementRepository.tier.value == AppTier.PRO
    val msg =
        if (active) {
            "KeepBill Pro access is active on this device."
        } else {
            "No active Play Store purchase found on this account."
        }
    uiState.update { it.withStatus(msg) }
}

private fun openAuthScreen(
    uiState: MutableStateFlow<KeepBillUiState>,
    onPersistState: (Boolean) -> Unit,
    isSignUp: Boolean,
) {
    uiState.update {
        it.copy(
            showAuthScreen = true,
            authIsSignUp = isSignUp,
            isAuthBusy = false,
            authErrorMessage = null,
            authNoticeMessage = null,
            showForgotPasswordDialog = false,
        )
    }
    onPersistState(false)
}

private fun handleAuthResult(
    uiState: MutableStateFlow<KeepBillUiState>,
    onPersistState: (Boolean) -> Unit,
    result: Result<AccountState.SignedIn>,
) {
    result.fold(
        onSuccess = { signedIn ->
            uiState.update {
                it
                    .copy(
                        showAuthScreen = false,
                        isAuthBusy = false,
                        authErrorMessage = null,
                        authNoticeMessage = null,
                    ).withStatus("Signed in as ${signedIn.displayName}")
            }
            onPersistState(false)
        },
        onFailure = { err ->
            val reason = (err as? AuthFlowException)?.reason
            val friendly =
                if (reason == AuthFailureReason.CANCELLED) {
                    null
                } else {
                    err.message ?: "Could not sign in right now. Please try again."
                }
            uiState.update { it.copy(isAuthBusy = false, authErrorMessage = friendly) }
        },
    )
}

private suspend fun syncVaultSnapshot(
    exportCoordinator: VaultExportCoordinator,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val s = uiState.value
    val res = exportCoordinator.syncSnapshot(s.accountState, s.allItems, s.settings.defaultCurrency)
    val msg = res.fold(onSuccess = { it }, onFailure = { "Sync failed: ${it.localizedMessage}" })
    uiState.update { it.withStatus(msg) }
}

private suspend fun clearExportCache(
    appContext: Context,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val removed = ShareFileHelper.clearExportCache(appContext)
    val remaining = ShareFileHelper.exportCacheSizeBytes(appContext)
    uiState.update { it.copy(exportCacheBytes = remaining).withStatus("Cleared $removed cached export file(s)") }
}
