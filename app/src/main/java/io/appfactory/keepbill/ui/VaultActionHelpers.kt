package io.appfactory.keepbill.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.AppContainer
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
    appContext: Context,
    captureCoordinator: CaptureCoordinator,
    vaultRepository: VaultRepository,
    uiState: MutableStateFlow<KeepBillUiState>,
    uri: Uri,
    onPersistState: (Boolean) -> Unit,
) {
    uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
    val decoded = captureCoordinator.decodeUriToBitmap(uri, "image/*")
    if (decoded == null) {
        uiState.update {
            it
                .copy(captureDraft = it.captureDraft.copy(isProcessing = false))
                .withStatus("Could not decode selected product image")
        }
        return
    }
    saveProductBitmap(
        appContext = appContext,
        vaultRepository = vaultRepository,
        uiState = uiState,
        bitmap = decoded,
        statusText = "Product / serial photo attached",
        onPersistState = onPersistState,
    )
}

internal suspend fun saveProductBitmap(
    appContext: Context,
    vaultRepository: VaultRepository,
    uiState: MutableStateFlow<KeepBillUiState>,
    bitmap: Bitmap,
    statusText: String,
    onPersistState: (Boolean) -> Unit,
) {
    val oldPath = uiState.value.captureDraft.savedProductPath
    val savedPath = ThermalInkEnhancer.saveVaultBitmap(appContext, bitmap, "product")
    uiState.update {
        val nextDraft =
            it.captureDraft.copy(
                isProcessing = false,
                productBitmap = bitmap,
                savedProductPath = savedPath,
            )
        it.copy(captureDraft = nextDraft).withStatus(statusText)
    }
    if (oldPath != null && oldPath != savedPath) {
        vaultRepository.pruneOrphanedMediaPaths(listOf(oldPath))
    }
    onPersistState(false)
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
                "Notifications blocked in system settings — ${alerts.size} deadline(s) found in Radar"
            !canNotify ->
                "Notifications blocked in system settings — no deadlines in the 30-day window"
            alerts.isNotEmpty() ->
                "Radar checked: ${alerts.size} deadline(s) in 30d/7d alert window"
            else ->
                "Radar checked: no deadlines within the 30-day window"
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
            onFailure = { e -> "Export error: ${e.localizedMessage ?: "failed"}" },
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
    container: AppContainer,
    uiState: MutableStateFlow<KeepBillUiState>,
    onPersistState: (Boolean) -> Unit,
): Boolean {
    when (action) {
        is KeepBillAction.DeleteItem ->
            launchSafe("Delete item", false) {
                val previousDeleted = uiState.value.lastDeletedItem
                if (previousDeleted != null && previousDeleted.id != action.item.id) {
                    container.vaultRepository.pruneOrphanedMediaFor(previousDeleted)
                }
                container.vaultRepository.deleteItem(action.item.id, pruneOrphanedMedia = false)
                uiState.update {
                    it
                        .copy(
                            selectedItemId = if (it.selectedItemId == action.item.id) null else it.selectedItemId,
                            lastDeletedItem = action.item,
                        ).withStatus("Removed ${action.item.title} from vault")
                }
                onPersistState(false)
            }
        KeepBillAction.RestoreDeletedItem ->
            launchSafe("Restore item", false) {
                val itemToRestore = uiState.value.lastDeletedItem ?: return@launchSafe
                val restoredId = container.vaultRepository.upsertItem(itemToRestore)
                uiState.update {
                    it
                        .copy(selectedItemId = restoredId, lastDeletedItem = null)
                        .withStatus("Restored ${itemToRestore.title} to vault")
                }
                onPersistState(false)
            }
        KeepBillAction.DismissUndoDelete ->
            launchSafe("Finalize delete", false) {
                val pending = uiState.value.lastDeletedItem ?: return@launchSafe
                uiState.update { it.copy(lastDeletedItem = null) }
                container.vaultRepository.pruneOrphanedMediaFor(pending)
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
