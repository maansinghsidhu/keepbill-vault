package io.appfactory.keepbill.ui

import android.content.Context
import io.appfactory.keepbill.AppContainer
import io.appfactory.keepbill.R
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
            is KeepBillAction.SetPreviewTier ->
                applyPreviewTier(appContext, container, uiState, onRefreshFiltered, action.tier)
            is KeepBillAction.SelectBillingPlan ->
                container.entitlementRepository.selectPlan(action.plan)
            is KeepBillAction.PurchasePlan ->
                purchaseOrPreviewUpgrade(appContext, container, uiState, onRefreshFiltered, action)
            KeepBillAction.RefreshEntitlements ->
                container.entitlementRepository.refreshEntitlements()
            KeepBillAction.RestorePurchases -> restorePurchases(appContext, container, uiState)
            KeepBillAction.SyncVaultSnapshot -> syncVaultSnapshot(appContext, exportCoordinator, uiState)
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
                handleAuthResult(
                    appContext,
                    uiState,
                    onPersistState,
                    container.accountAuthRepository.signIn(action.activity),
                )
            is KeepBillAction.SignInWithEmail ->
                handleAuthResult(
                    appContext,
                    uiState,
                    onPersistState,
                    container.accountAuthRepository.signInWithEmail(action.email, action.password),
                )
            is KeepBillAction.SignUpWithEmail ->
                handleAuthResult(
                    appContext,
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
                        authNoticeMessage = appContext.getString(R.string.status_reset_link_sent, email.trim()),
                    )
                }
            },
            onFailure = { err ->
                uiState.update {
                    it.copy(
                        isAuthBusy = false,
                        authErrorMessage = err.message ?: appContext.getString(R.string.status_reset_link_error),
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
                ).withStatus(appContext.getString(R.string.status_signed_out))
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
                        ).withStatus(appContext.getString(R.string.status_account_deleted))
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
                            ).withStatus(err.message ?: appContext.getString(R.string.status_account_delete_error))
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
                        reauthErrorMessage = err.message ?: appContext.getString(R.string.status_reauth_error),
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
    appContext: Context,
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
    onRefreshFiltered: () -> Unit,
    tier: AppTier,
) {
    container.entitlementRepository.setPreviewTier(tier)
    onRefreshFiltered()
    val msg =
        appContext.getString(
            if (tier == AppTier.PRO) R.string.status_pro_enabled else R.string.status_switched_free,
        )
    uiState.update { it.copy(statusMessage = msg) }
}

private suspend fun purchaseOrPreviewUpgrade(
    appContext: Context,
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
    onRefreshFiltered: () -> Unit,
    action: KeepBillAction.PurchasePlan,
) {
    val wasBillingLive = container.entitlementRepository.isBillingLive
    container.entitlementRepository.purchaseOrPreviewUpgrade(action.plan, action.activity).fold(
        onSuccess = { newTier ->
            onRefreshFiltered()
            if (!wasBillingLive && newTier == AppTier.PRO) {
                uiState.update {
                    it
                        .copy(showProSheet = false)
                        .withStatus(appContext.getString(R.string.status_pro_enabled))
                }
            }
        },
        onFailure = { err ->
            val msg = err.message
            if (!msg.isNullOrBlank() && !msg.contains("canceled", ignoreCase = true)) {
                uiState.update { it.withStatus(msg) }
            }
        },
    )
}

private suspend fun restorePurchases(
    appContext: Context,
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val result = container.entitlementRepository.restorePurchases()
    val msg =
        result.fold(
            onSuccess = { restoredTier ->
                appContext.getString(
                    if (restoredTier == AppTier.PRO) R.string.status_restore_active else R.string.status_restore_none,
                )
            },
            onFailure = { err ->
                err.message ?: appContext.getString(R.string.status_restore_none)
            },
        )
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
    appContext: Context,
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
                    ).withStatus(appContext.getString(R.string.status_signed_in_as, signedIn.displayName))
            }
            onPersistState(false)
        },
        onFailure = { err ->
            val reason = (err as? AuthFlowException)?.reason
            val friendly =
                if (reason == AuthFailureReason.CANCELLED) {
                    null
                } else {
                    err.message ?: appContext.getString(R.string.status_sign_in_error)
                }
            uiState.update { it.copy(isAuthBusy = false, authErrorMessage = friendly) }
        },
    )
}

private suspend fun syncVaultSnapshot(
    appContext: Context,
    exportCoordinator: VaultExportCoordinator,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val s = uiState.value
    val res = exportCoordinator.syncSnapshot(s.accountState, s.allItems, s.settings.defaultCurrency)
    val msg =
        res.fold(
            onSuccess = { it },
            onFailure = {
                appContext.getString(
                    R.string.status_sync_failed,
                    it.localizedMessage ?: appContext.getString(R.string.status_unexpected_failure),
                )
            },
        )
    uiState.update { it.withStatus(msg) }
}

private suspend fun clearExportCache(
    appContext: Context,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val removed = ShareFileHelper.clearExportCache(appContext)
    val remaining = ShareFileHelper.exportCacheSizeBytes(appContext)
    uiState.update {
        it.copy(exportCacheBytes = remaining).withStatus(appContext.getString(R.string.status_cleared_cache, removed))
    }
}
