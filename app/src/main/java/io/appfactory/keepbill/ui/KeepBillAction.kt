package io.appfactory.keepbill.ui

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.BillingPlanOption
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import io.appfactory.keepbill.ui.screens.vault.PolicyDocumentType

sealed interface KeepBillAction {
    data class Navigate(val destination: KeepBillDestination) : KeepBillAction

    data class LaunchMode(val mode: String) : KeepBillAction

    data class SetSearchQuery(val query: String) : KeepBillAction

    data class ToggleSemanticSearch(val enabled: Boolean) : KeepBillAction

    data class SetFilterChip(val chip: VaultFilterChip) : KeepBillAction

    data class SetCategoryFilter(val category: ItemCategory?) : KeepBillAction

    data class SelectItem(val itemId: Long?) : KeepBillAction

    data class SetShowProSheet(val show: Boolean) : KeepBillAction

    data object DismissStatus : KeepBillAction

    data class ShowStatus(val message: String) : KeepBillAction

    data class UpdateDraft(val transform: (CaptureDraftState) -> CaptureDraftState) : KeepBillAction

    data class LoadDemoSample(val sampleId: DemoDocumentId) : KeepBillAction

    data class ProcessCapturedBitmap(
        val bitmap: Bitmap,
        val demoHint: DemoDocumentId? = null,
    ) : KeepBillAction

    data class ImportSharedOrPickedUri(
        val uri: Uri,
        val mimeType: String? = null,
    ) : KeepBillAction

    data class ImportBatchUris(val uris: List<Uri>) : KeepBillAction

    data class AttachProductPhotoUri(val uri: Uri) : KeepBillAction

    data class AttachProductBitmap(val bitmap: Bitmap) : KeepBillAction

    data class SaveDraft(val splitMultiItems: Boolean) : KeepBillAction

    data object AddDraftToBatchQueue : KeepBillAction

    data object CommitBatchQueue : KeepBillAction

    data class RemoveBatchEntry(val entryId: String) : KeepBillAction

    data class UpdateClaimStatus(
        val item: VaultItem,
        val status: ClaimStatus,
    ) : KeepBillAction

    data class DeleteItem(val item: VaultItem) : KeepBillAction

    data object RestoreDeletedItem : KeepBillAction

    data object DismissUndoDelete : KeepBillAction

    data class GenerateClaimPdf(val item: VaultItem) : KeepBillAction

    data object ExportPortableZip : KeepBillAction

    data object ExportCsvRegister : KeepBillAction

    data object ExportJsonBackup : KeepBillAction

    data class ImportJsonBackup(
        val rawJson: String,
        val replaceExisting: Boolean = false,
    ) : KeepBillAction

    data class ImportJsonUri(
        val uri: Uri,
        val replaceExisting: Boolean = false,
    ) : KeepBillAction

    data class SetTaxYear(val year: Int) : KeepBillAction

    data object ExportTaxCsv : KeepBillAction

    data object ExportTaxPdf : KeepBillAction

    data object TestLocalRadarAlert : KeepBillAction

    data class SetPreviewTier(val tier: AppTier) : KeepBillAction

    data class SelectBillingPlan(val plan: BillingPlanOption) : KeepBillAction

    data class PurchasePlan(
        val plan: BillingPlanOption,
        val activity: Activity?,
    ) : KeepBillAction

    data object RefreshEntitlements : KeepBillAction

    data object RestorePurchases : KeepBillAction

    data class OpenAuthScreen(val isSignUp: Boolean = false) : KeepBillAction

    data object DismissAuthScreen : KeepBillAction

    data class SetAuthMode(val isSignUp: Boolean) : KeepBillAction

    data object ClearAuthMessages : KeepBillAction

    data class SignIn(val activity: Activity?) : KeepBillAction

    data class SignInWithEmail(
        val email: String,
        val password: String,
    ) : KeepBillAction

    data class SignUpWithEmail(
        val displayName: String,
        val email: String,
        val password: String,
    ) : KeepBillAction

    data class SetForgotPasswordOpen(val open: Boolean) : KeepBillAction

    data class SendPasswordReset(val email: String) : KeepBillAction

    data class SetLogoutConfirmOpen(val open: Boolean) : KeepBillAction

    data object SignOut : KeepBillAction

    data class SetDeleteAccountStep(val step: Int) : KeepBillAction

    data object ConfirmDeleteAccount : KeepBillAction

    data class ReauthenticateGoogleAndDelete(val activity: Activity?) : KeepBillAction

    data class ReauthenticatePasswordAndDelete(val password: String) : KeepBillAction

    data object DismissReauthDialog : KeepBillAction

    data object SyncVaultSnapshot : KeepBillAction

    data object ClearExportCache : KeepBillAction

    data object RefreshExportCacheSize : KeepBillAction

    data class OpenPolicyDocument(val doc: PolicyDocumentType?) : KeepBillAction

    data class SetThemeMode(val mode: ThemeMode) : KeepBillAction

    data class SetDynamicColor(val enabled: Boolean) : KeepBillAction

    data class SetDefaultCurrency(val currency: String) : KeepBillAction

    data class SetAlerts30d(val enabled: Boolean) : KeepBillAction

    data class SetAlerts7d(val enabled: Boolean) : KeepBillAction

    data class SetHapticFeedback(val enabled: Boolean) : KeepBillAction
}
