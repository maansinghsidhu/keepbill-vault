package io.appfactory.keepbill.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.R
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.data.repository.pruneOrphanedMediaFor
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.platform.WarrantyAlertWorker
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal data class VaultActionDeps(
    val appContext: Context,
    val vaultRepository: VaultRepository,
    val uiState: MutableStateFlow<KeepBillUiState>,
    val onPersistState: (Boolean) -> Unit,
)

internal suspend fun loadDemoSampleBitmap(
    captureCoordinator: CaptureCoordinator,
    uiState: MutableStateFlow<KeepBillUiState>,
    sampleId: DemoDocumentId,
): Bitmap {
    val (sample, bmp) = captureCoordinator.prepareDemoDraft(sampleId)
    uiState.update { cur ->
        val targetMode = resolveDemoCaptureMode(sample.isSerialPlate, cur.captureDraft.captureMode)
        cur.copy(
            currentDestination = KeepBillDestination.CAPTURE,
            captureDraft = cur.captureDraft.copy(captureMode = targetMode, selectedDemoId = sampleId),
        )
    }
    return bmp
}

internal suspend fun attachProductPhotoFromUri(
    deps: VaultActionDeps,
    captureCoordinator: CaptureCoordinator,
    uri: Uri,
) {
    deps.uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
    val decoded = captureCoordinator.decodeUriToBitmap(uri, "image/*")
    if (decoded == null) {
        deps.uiState.update {
            it
                .copy(captureDraft = it.captureDraft.copy(isProcessing = false))
                .withStatus(deps.appContext.getString(R.string.status_product_decode_error))
        }
        return
    }
    saveProductBitmap(
        deps = deps,
        bitmap = decoded,
        statusText = deps.appContext.getString(R.string.status_product_attached),
    )
}

internal suspend fun saveProductBitmap(
    deps: VaultActionDeps,
    bitmap: Bitmap,
    statusText: String,
) {
    val oldPath = deps.uiState.value.captureDraft.savedProductPath
    val savedPath = ThermalInkEnhancer.saveVaultBitmap(deps.appContext, bitmap, "product")
    deps.uiState.update {
        val nextDraft =
            it.captureDraft.copy(
                isProcessing = false,
                productBitmap = bitmap,
                savedProductPath = savedPath,
            )
        it.copy(captureDraft = nextDraft).withStatus(statusText)
    }
    if (oldPath != null && oldPath != savedPath) {
        deps.vaultRepository.pruneOrphanedMediaPaths(listOf(oldPath))
    }
    deps.onPersistState(false)
}

internal fun triggerLocalRadarAlert(
    appContext: Context,
    uiState: MutableStateFlow<KeepBillUiState>,
) {
    val alerts = uiState.value.pendingAlerts
    val canNotify = WarrantyAlertWorker.canPostNotifications(appContext)
    if (canNotify && alerts.isNotEmpty()) {
        WarrantyAlertWorker.postGroupedAlerts(appContext, alerts)
    }
    val msg =
        when {
            !canNotify && alerts.isNotEmpty() ->
                appContext.getString(R.string.status_radar_blocked_found, alerts.size)
            !canNotify ->
                appContext.getString(R.string.status_radar_blocked_none)
            alerts.isNotEmpty() ->
                appContext.getString(R.string.status_radar_checked_found, alerts.size)
            else ->
                appContext.getString(R.string.status_radar_checked_none)
        }
    uiState.update { it.withStatus(msg) }
}

internal suspend fun executeExportAction(
    appContext: Context,
    exportCoordinator: VaultExportCoordinator,
    uiState: MutableStateFlow<KeepBillUiState>,
    action: KeepBillAction,
) {
    val s = uiState.value
    val res =
        exportCoordinator.handleAction(
            action = action,
            items = s.allItems,
            taxYear = s.taxYearFilter,
            currency = s.settings.defaultCurrency,
        ) ?: Result.success("")
    val cacheBytes = ShareFileHelper.exportCacheSizeBytes(appContext)
    val msg =
        res.fold(
            onSuccess = { m -> m.ifBlank { null } },
            onFailure = { e ->
                appContext.getString(
                    R.string.status_export_error,
                    e.localizedMessage ?: appContext.getString(R.string.status_export_failed),
                )
            },
        )
    uiState.update { cur ->
        val updated = cur.copy(exportCacheBytes = cacheBytes)
        if (msg != null) updated.withStatus(msg) else updated
    }
}

internal suspend fun pruneReplacedMedia(
    vaultRepository: VaultRepository,
    before: CaptureDraftState,
    after: CaptureDraftState,
) {
    val oldPaths =
        listOfNotNull(
            before.savedReceiptPath?.takeIf { it != after.savedReceiptPath },
            before.savedEnhancedPath?.takeIf { it != after.savedEnhancedPath },
            before.savedProductPath?.takeIf { it != after.savedProductPath },
        )
    if (oldPaths.isNotEmpty()) {
        vaultRepository.pruneOrphanedMediaPaths(oldPaths)
    }
}

internal fun removeBatchEntryFromState(
    entryId: String,
    vaultRepository: VaultRepository,
    uiState: MutableStateFlow<KeepBillUiState>,
    launchSafe: (String, Boolean, suspend () -> Unit) -> Job,
    onPersistState: (Boolean) -> Unit,
) {
    val removedEntry = uiState.value.captureDraft.batchQueue.firstOrNull { it.id == entryId }
    uiState.update { s ->
        val filtered = s.captureDraft.batchQueue.filterNot { it.id == entryId }
        s.copy(captureDraft = s.captureDraft.copy(batchQueue = filtered))
    }
    if (removedEntry != null) {
        launchSafe("Prune media", false) {
            vaultRepository.pruneOrphanedMediaPaths(
                listOfNotNull(removedEntry.receiptImagePath, removedEntry.enhancedImagePath),
            )
        }
    }
    onPersistState(false)
}

internal fun handleDeleteAction(
    action: KeepBillAction,
    launchSafe: (String, Boolean, suspend () -> Unit) -> Job,
    deps: VaultActionDeps,
): Boolean {
    when (action) {
        is KeepBillAction.DeleteItem ->
            launchSafe("Delete item", false) {
                val previousDeleted = deps.uiState.value.lastDeletedItem
                if (previousDeleted != null && previousDeleted.id != action.item.id) {
                    deps.vaultRepository.pruneOrphanedMediaFor(previousDeleted)
                }
                deps.vaultRepository.deleteItem(action.item.id, pruneOrphanedMedia = false)
                deps.uiState.update {
                    it
                        .copy(
                            selectedItemId = if (it.selectedItemId == action.item.id) null else it.selectedItemId,
                            lastDeletedItem = action.item,
                        ).withStatus(deps.appContext.getString(R.string.status_removed_item, action.item.title))
                }
                deps.onPersistState(false)
            }
        KeepBillAction.RestoreDeletedItem ->
            launchSafe("Restore item", false) {
                val itemToRestore = deps.uiState.value.lastDeletedItem ?: return@launchSafe
                val restoredId = deps.vaultRepository.upsertItem(itemToRestore)
                deps.uiState.update {
                    it
                        .copy(selectedItemId = restoredId, lastDeletedItem = null)
                        .withStatus(deps.appContext.getString(R.string.status_restored_item, itemToRestore.title))
                }
                deps.onPersistState(false)
            }
        KeepBillAction.DismissUndoDelete ->
            launchSafe("Finalize delete", false) {
                val pending = deps.uiState.value.lastDeletedItem ?: return@launchSafe
                deps.uiState.update { it.copy(lastDeletedItem = null) }
                deps.vaultRepository.pruneOrphanedMediaFor(pending)
            }
        else -> return false
    }
    return true
}

internal fun resolveDemoCaptureMode(
    isSerialPlate: Boolean,
    currentMode: CaptureMode,
): CaptureMode = when {
    isSerialPlate -> CaptureMode.SERIAL_PLATE
    currentMode == CaptureMode.BATCH_SHOEBOX -> CaptureMode.BATCH_SHOEBOX
    else -> CaptureMode.RECEIPT
}

internal fun mergeConcurrentDraftEdits(
    before: CaptureDraftState,
    latest: CaptureDraftState,
    parsed: CaptureDraftState,
): CaptureDraftState = parsed.copy(
    merchant = if (latest.merchant != before.merchant) latest.merchant else parsed.merchant,
    title = if (latest.title != before.title) latest.title else parsed.title,
    purchaseDateIso =
    if (latest.purchaseDateIso != before.purchaseDateIso) latest.purchaseDateIso else parsed.purchaseDateIso,
    totalText = if (latest.totalText != before.totalText) latest.totalText else parsed.totalText,
    modelNumber = if (latest.modelNumber != before.modelNumber) latest.modelNumber else parsed.modelNumber,
    serialNumber = if (latest.serialNumber != before.serialNumber) latest.serialNumber else parsed.serialNumber,
    notes = if (latest.notes != before.notes) latest.notes else parsed.notes,
)
