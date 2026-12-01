package io.appfactory.keepbill.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.AppContainer
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.platform.WarrantyAlertWorker
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class VaultActionRouter(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val container: AppContainer,
    private val uiState: MutableStateFlow<KeepBillUiState>,
    private val onRefreshFiltered: () -> Unit,
    private val onPersistState: (Boolean) -> Unit,
) {
    private var capturePipelineJob: Job? = null
    private val commitMutex = Mutex()
    private val exportCoordinator =
        VaultExportCoordinator(
            context = appContext,
            vaultRepository = container.vaultRepository,
            preferencesRepository = container.preferencesRepository,
            remoteServices = container.remoteServices,
        )
    private val captureCoordinator =
        CaptureCoordinator(
            context = appContext,
            ocrEngine = container.receiptOcrEngine,
            vaultRepository = container.vaultRepository,
        )

    fun handleCaptureAction(action: KeepBillAction) {
        when (action) {
            is KeepBillAction.UpdateDraft -> {
                uiState.update { it.copy(captureDraft = action.transform(it.captureDraft)) }
                onPersistState(true)
            }
            is KeepBillAction.LoadDemoSample ->
                launchBitmapPipeline("Demo load", action.sampleId) {
                    val (sample, bmp) = captureCoordinator.prepareDemoDraft(action.sampleId)
                    uiState.update { cur ->
                        val targetMode = resolveDemoCaptureMode(sample.isSerialPlate, cur.captureDraft.captureMode)
                        cur.copy(
                            currentDestination = KeepBillDestination.CAPTURE,
                            captureDraft =
                            cur.captureDraft.copy(
                                captureMode = targetMode,
                                selectedDemoId = action.sampleId,
                            ),
                        )
                    }
                    bmp
                }
            is KeepBillAction.ProcessCapturedBitmap ->
                launchBitmapPipeline("Process capture", action.demoHint) { action.bitmap }
            is KeepBillAction.ImportSharedOrPickedUri -> importUri(action.uri, action.mimeType)
            is KeepBillAction.ImportBatchUris -> importBatchUris(action.uris)
            is KeepBillAction.AttachProductPhotoUri ->
                launchSafe("Attach product photo", isCaptureOp = true) {
                    val decoded = captureCoordinator.decodeUriToBitmap(action.uri, "image/*")
                    if (decoded == null) {
                        uiState.update {
                            it
                                .copy(captureDraft = it.captureDraft.copy(isProcessing = false))
                                .withStatus("Could not decode selected product image")
                        }
                    } else {
                        val savedPath = ThermalInkEnhancer.saveVaultBitmap(appContext, decoded, "product")
                        uiState.update {
                            val nextDraft =
                                it.captureDraft.copy(
                                    isProcessing = false,
                                    productBitmap = decoded,
                                    savedProductPath = savedPath,
                                )
                            it.copy(captureDraft = nextDraft).withStatus("Product / serial photo attached")
                        }
                        onPersistState(false)
                    }
                }
            is KeepBillAction.AttachProductBitmap ->
                launchSafe("Attach product photo", isCaptureOp = true) {
                    val savedPath = ThermalInkEnhancer.saveVaultBitmap(appContext, action.bitmap, "product")
                    uiState.update {
                        val nextDraft =
                            it.captureDraft.copy(
                                productBitmap = action.bitmap,
                                savedProductPath = savedPath,
                            )
                        it.copy(captureDraft = nextDraft)
                            .withStatus("Product / serial photo attached for Claim Packet PDF")
                    }
                    onPersistState(false)
                }
            is KeepBillAction.SaveDraft -> saveDraft(action.splitMultiItems)
            is KeepBillAction.AddDraftToBatchQueue -> queueCurrentDraft()
            is KeepBillAction.CommitBatchQueue -> commitQueue()
            is KeepBillAction.RemoveBatchEntry -> {
                uiState.update { s ->
                    val filtered = s.captureDraft.batchQueue.filterNot { it.id == action.entryId }
                    s.copy(captureDraft = s.captureDraft.copy(batchQueue = filtered))
                }
                onPersistState(false)
            }
            else -> Unit
        }
    }

    fun handleExportAction(action: KeepBillAction) {
        if (handleDeleteAction(action, ::launchSafe, container, uiState, onPersistState)) return
        when (action) {
            is KeepBillAction.UpdateClaimStatus ->
                launchSafe("Update status") {
                    container.vaultRepository.updateClaimStatus(action.item.id, action.status)
                    uiState.update { it.copy(statusMessage = "Updated claim status to ${action.status.label}") }
                }
            is KeepBillAction.SetTaxYear -> {
                uiState.update { it.copy(taxYearFilter = action.year) }
                onPersistState(false)
            }
            is KeepBillAction.TestLocalRadarAlert -> {
                val alerts = uiState.value.pendingAlerts
                WarrantyAlertWorker.postGroupedAlerts(appContext, alerts)
                WarrantyAlertWorker.runImmediateRadarCheck(appContext)
                val msg =
                    if (alerts.isNotEmpty()) {
                        "Radar checked: ${alerts.size} deadline(s) in 30d/7d alert window"
                    } else {
                        "Radar checked: no deadlines within the 30-day window"
                    }
                uiState.update { it.copy(statusMessage = msg) }
            }
            else ->
                launchSafe("Export") {
                    val s = uiState.value
                    val res =
                        exportCoordinator.handleAction(
                            action = action,
                            items = s.allItems,
                            taxYear = s.taxYearFilter,
                            currency = s.settings.defaultCurrency,
                        ) ?: Result.success("")
                    val msg =
                        res.fold(
                            onSuccess = { m -> m.ifBlank { null } },
                            onFailure = { e -> "Export error: ${e.localizedMessage ?: "failed"}" },
                        )
                    if (msg != null) uiState.update { it.copy(statusMessage = msg) }
                }
        }
    }

    fun handleSettingsAction(action: KeepBillAction) {
        launchSafe("Settings") {
            when (action) {
                is KeepBillAction.SetPreviewTier -> {
                    container.entitlementRepository.setPreviewTier(action.tier)
                    onRefreshFiltered()
                    val msg =
                        if (action.tier == AppTier.PRO) {
                            "Pro Preview enabled — structured AI parser & semantic search active"
                        } else {
                            "Switched to Free Tier"
                        }
                    uiState.update { it.copy(statusMessage = msg) }
                }
                is KeepBillAction.SignIn -> {
                    val res = container.accountAuthRepository.signIn(action.activity)
                    val msg =
                        res.fold(
                            onSuccess = { "Signed in as ${it.displayName} (${it.provider})" },
                            onFailure = { "Sign-in paused: ${it.localizedMessage ?: "cancelled"}" },
                        )
                    uiState.update { it.copy(statusMessage = msg) }
                }
                is KeepBillAction.SignOut -> {
                    container.accountAuthRepository.signOut()
                    uiState.update { it.copy(statusMessage = "Signed out; vault remains 100% accessible offline") }
                }
                is KeepBillAction.SyncVaultSnapshot -> {
                    val s = uiState.value
                    val res = exportCoordinator.syncSnapshot(s.accountState, s.allItems, s.settings.defaultCurrency)
                    val msg = res.fold(onSuccess = { it }, onFailure = { "Sync failed: ${it.localizedMessage}" })
                    uiState.update { it.copy(statusMessage = msg) }
                }
                is KeepBillAction.SetThemeMode -> container.preferencesRepository.setThemeMode(action.mode)
                is KeepBillAction.SetDynamicColor -> container.preferencesRepository.setDynamicColor(action.enabled)
                is KeepBillAction.SetDefaultCurrency ->
                    container.preferencesRepository.setDefaultCurrency(action.currency)
                is KeepBillAction.SetAlerts30d -> container.preferencesRepository.setAlerts30d(action.enabled)
                is KeepBillAction.SetAlerts7d -> container.preferencesRepository.setAlerts7d(action.enabled)
                is KeepBillAction.SetHapticFeedback -> container.preferencesRepository.setHapticFeedback(action.enabled)
                else -> Unit
            }
        }
    }

    private fun launchBitmapPipeline(
        opLabel: String,
        demoHint: DemoDocumentId?,
        bitmapProvider: suspend () -> Bitmap,
    ) {
        capturePipelineJob?.cancel()
        capturePipelineJob =
            launchSafe(opLabel, isCaptureOp = true) {
                uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
                val baselineDraft = uiState.value.captureDraft
                val bitmap = bitmapProvider()
                val s = uiState.value
                val (parsedDraft, message) =
                    captureCoordinator.processBitmapToDraft(
                        draft = s.captureDraft,
                        bitmap = bitmap,
                        demoHint = demoHint,
                        isPro = s.tier == AppTier.PRO,
                        defaultCurrency = s.settings.defaultCurrency,
                    )
                uiState.update { cur ->
                    val merged = mergeConcurrentDraftEdits(baselineDraft, cur.captureDraft, parsedDraft)
                    cur.copy(captureDraft = merged).withStatus(message)
                }
                onPersistState(false)
            }
    }

    private fun saveDraft(splitMultiItems: Boolean) {
        if (commitMutex.isLocked || uiState.value.captureDraft.isProcessing) return
        launchSafe("Save receipt", isCaptureOp = true) {
            commitMutex.withLock {
                val state = uiState.value
                if (!state.captureDraft.canSubmitDraft) return@withLock
                uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
                val isPro = state.tier == AppTier.PRO
                val (id, msg) = captureCoordinator.saveDraft(state.captureDraft, splitMultiItems, isPro)
                uiState.update {
                    it
                        .copy(
                            currentDestination = KeepBillDestination.VAULT,
                            selectedItemId = id,
                            captureDraft = CaptureDraftState(currencyCode = it.settings.defaultCurrency),
                        ).withStatus(msg)
                }
                onPersistState(false)
            }
        }
    }

    private fun importUri(
        uri: Uri,
        mimeType: String?,
    ) {
        capturePipelineJob?.cancel()
        capturePipelineJob =
            launchSafe("Import document", isCaptureOp = true) {
                uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
                val baselineDraft = uiState.value.captureDraft
                val bitmap = captureCoordinator.decodeUriToBitmap(uri, mimeType)
                if (bitmap == null) {
                    uiState.update {
                        it
                            .copy(captureDraft = it.captureDraft.copy(isProcessing = false))
                            .withStatus("Could not decode shared document")
                    }
                } else {
                    uiState.update { it.copy(currentDestination = KeepBillDestination.CAPTURE) }
                    val s = uiState.value
                    val (parsedDraft, message) =
                        captureCoordinator.processBitmapToDraft(
                            draft = s.captureDraft,
                            bitmap = bitmap,
                            demoHint = null,
                            isPro = s.tier == AppTier.PRO,
                            defaultCurrency = s.settings.defaultCurrency,
                        )
                    uiState.update { cur ->
                        val merged = mergeConcurrentDraftEdits(baselineDraft, cur.captureDraft, parsedDraft)
                        cur.copy(captureDraft = merged).withStatus(message)
                    }
                    onPersistState(false)
                }
            }
    }

    private fun importBatchUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        launchSafe("Batch import", isCaptureOp = true) {
            container.entitlementRepository.refreshEntitlements()
            val isPro =
                uiState.value.tier == AppTier.PRO ||
                    container.entitlementRepository.tier.value == AppTier.PRO
            if (!isPro) {
                uiState.update { it.copy(showProSheet = true) }
                return@launchSafe
            }
            uiState.update {
                it.copy(
                    currentDestination = KeepBillDestination.CAPTURE,
                    captureDraft = it.captureDraft.copy(captureMode = CaptureMode.BATCH_SHOEBOX, isProcessing = true),
                )
            }
            val added = captureCoordinator.buildBatchEntries(uris, uiState.value.settings.defaultCurrency)
            uiState.update { s ->
                val nextBatch = s.captureDraft.batchQueue + added
                s
                    .copy(captureDraft = s.captureDraft.copy(isProcessing = false, batchQueue = nextBatch))
                    .withStatus("Queued ${added.size} shoebox document(s)")
            }
            onPersistState(false)
        }
    }

    private fun queueCurrentDraft() {
        val state = uiState.value
        if (state.tier != AppTier.PRO) {
            uiState.update { it.copy(showProSheet = true) }
            return
        }
        if (state.captureDraft.isProcessing) return
        launchSafe("Queue shoebox", isCaptureOp = true) {
            val (nextDraft, entry) = captureCoordinator.appendDraftToQueue(state.captureDraft)
            val msg = "Added ${entry.label} to Batch Shoebox queue"
            uiState.update { it.copy(captureDraft = nextDraft).withStatus(msg) }
            onPersistState(false)
        }
    }

    private fun commitQueue() {
        val state = uiState.value
        when {
            state.tier != AppTier.PRO -> uiState.update { it.copy(showProSheet = true) }
            !commitMutex.isLocked &&
                !state.captureDraft.isProcessing &&
                state.captureDraft.batchQueue.any {
                    it.isSelected
                } ->
                launchSafe("Commit shoebox", isCaptureOp = true) {
                    commitMutex.withLock {
                        val cur = uiState.value
                        if (cur.captureDraft.batchQueue.any { it.isSelected }) {
                            uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = true)) }
                            val (id, msg) = captureCoordinator.commitQueue(cur.captureDraft.batchQueue)
                            uiState.update {
                                it
                                    .copy(
                                        currentDestination = KeepBillDestination.VAULT,
                                        selectedItemId = id,
                                        captureDraft = CaptureDraftState(currencyCode = it.settings.defaultCurrency),
                                    ).withStatus(msg)
                            }
                            onPersistState(false)
                        }
                    }
                }
        }
    }

    private fun launchSafe(
        opLabel: String,
        isCaptureOp: Boolean = false,
        block: suspend () -> Unit,
    ): Job = scope.launch {
        runCatching { block() }
            .onFailure { err ->
                if (err is CancellationException) throw err
                uiState.update { cur ->
                    val nextDraft = if (isCaptureOp) cur.captureDraft.copy(isProcessing = false) else cur.captureDraft
                    cur
                        .copy(captureDraft = nextDraft)
                        .withStatus("$opLabel error: ${err.localizedMessage ?: "unexpected failure"}")
                }
            }
        if (isCaptureOp && uiState.value.captureDraft.isProcessing) {
            uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = false)) }
        }
    }
}

private fun handleDeleteAction(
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
                        .copy(
                            selectedItemId = restoredId,
                            lastDeletedItem = null,
                        ).withStatus("Restored ${itemToRestore.title} to vault")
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

private fun resolveDemoCaptureMode(
    isSerialPlate: Boolean,
    currentMode: CaptureMode,
): CaptureMode = when {
    isSerialPlate -> CaptureMode.SERIAL_PLATE
    currentMode == CaptureMode.BATCH_SHOEBOX -> CaptureMode.BATCH_SHOEBOX
    else -> CaptureMode.RECEIPT
}

private fun mergeConcurrentDraftEdits(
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
