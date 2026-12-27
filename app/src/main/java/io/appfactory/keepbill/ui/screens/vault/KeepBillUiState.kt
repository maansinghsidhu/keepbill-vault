package io.appfactory.keepbill.ui.screens.vault

import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.PendingAlertCandidate
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultRadarSummary
import io.appfactory.keepbill.domain.model.VaultSettings
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.BillingCatalogState
import io.appfactory.keepbill.platform.BillingPlanOption
import io.appfactory.keepbill.platform.EntitlementSource
import io.appfactory.keepbill.platform.RemoteConfigSnapshot
import io.appfactory.keepbill.ui.KeepBillDestination
import io.appfactory.keepbill.ui.VaultFilterChip
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState

enum class PolicyDocumentType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    OPEN_SOURCE_LICENSES,
}

data class KeepBillUiState(
    val currentDestination: KeepBillDestination = KeepBillDestination.VAULT,
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val allItems: List<VaultItem> = emptyList(),
    val visibleItems: List<VaultItem> = emptyList(),
    val semanticMatchReasons: Map<Long, List<String>> = emptyMap(),
    val radarSummary: VaultRadarSummary =
        VaultRadarSummary(0, 0, 0, 0, 0, 0L, 0L, "USD"),
    val pendingAlerts: List<PendingAlertCandidate> = emptyList(),
    val searchQuery: String = "",
    val useSemanticSearch: Boolean = true,
    val activeFilterChip: VaultFilterChip = VaultFilterChip.ALL,
    val activeCategoryFilter: ItemCategory? = null,
    val selectedItemId: Long? = null,
    val taxYearFilter: Int = WarrantyDeadlineCalculator.taxYearOf(WarrantyDeadlineCalculator.todayEpochDay()),
    val settings: VaultSettings = VaultSettings(),
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val lastSyncAtMs: Long? = null,
    val lastSyncTarget: String? = null,
    val remoteConfig: RemoteConfigSnapshot = RemoteConfigSnapshot("On-Device Defaults"),
    val captureDraft: CaptureDraftState = CaptureDraftState(),
    val showProSheet: Boolean = false,
    val showAuthScreen: Boolean = false,
    val authIsSignUp: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val authNoticeMessage: String? = null,
    val showForgotPasswordDialog: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val deleteAccountStep: Int = 0,
    val showReauthDialog: Boolean = false,
    val reauthErrorMessage: String? = null,
    val isDeletingAccount: Boolean = false,
    val exportCacheBytes: Long = 0L,
    val activePolicyDoc: PolicyDocumentType? = null,
    val lastDeletedItem: VaultItem? = null,
    val statusMessage: String? = null,
    val statusSequence: Long = 0L,
) {
    fun withStatus(message: String?): KeepBillUiState = copy(
        statusMessage = message,
        statusSequence = if (message != null) statusSequence + 1L else statusSequence,
    )
}
