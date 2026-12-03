package io.appfactory.keepbill.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.AppContainer
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.platform.AppTier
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
    private val accountRouter =
        VaultAccountRouter(
            appContext = appContext,
            container = container,
            exportCoordinator = exportCoordinator,
            uiState = uiState,
            onRefreshFiltered = onRefreshFiltered,
            onPersistState = onPersistState,
        )

    fun handleCaptureAction(action: KeepBillAction) {
        when (action) {
            is KeepBillAction.UpdateDraft -> {
                uiState.update { it.copy(captureDraft = action.transform(it.captureDraft)) }
                onPersistState(true)
            }
            is KeepBillAction.LoadDemoSample ->
                launchBitmapPipeline("Demo load", action.sampleId) {
                    loadDemoSampleBitmap(captureCoordinator, uiState, action.sampleId)
                }
            is KeepBillAction.ProcessCapturedBitmap ->
                launchBitmapPipeline("Process capture", action.demoHint) { action.bitmap }
            is KeepBillAction.ImportSharedOrPickedUri -> importUri(action.uri, action.mimeType)
            is KeepBillAction.ImportBatchUris -> importBatchUris(action.uris)
            is KeepBillAction.AttachProductPhotoUri ->
                launchSafe("Attach product photo", true) {
                    attachProductPhotoFromUri(
                        deps = VaultActionDeps(appContext, container.vaultRepository, uiState, onPersistState),
                        captureCoordinator = captureCoordinator,
                        uri = action.uri,
                    )
                }
            is KeepBillAction.AttachProductBitmap ->
                launchSafe("Attach product photo", true) {
                    saveProductBitmap(
                        deps = VaultActionDeps(appContext, container.vaultRepository, uiState, onPersistState),
                        bitmap = action.bitmap,
                        statusText = appContext.getString(R.string.status_product_attached_pdf),
                    )
                }
            is KeepBillAction.SaveDraft -> saveDraft(action.splitMultiItems)
            is KeepBillAction.AddDraftToBatchQueue -> queueCurrentDraft()
            is KeepBillAction.CommitBatchQueue -> commitQueue()
            is KeepBillAction.RemoveBatchEntry ->
                removeBatchEntryFromState(
                    entryId = action.entryId,
                    vaultRepository = container.vaultRepository,
                    uiState = uiState,
                    launchSafe = ::launchSafe,
                    onPersistState = onPersistState,
                )
            else -> Unit
        }
    }

    fun handleExportAction(action: KeepBillAction) {
        val deps = VaultActionDeps(appContext, container.vaultRepository, uiState, onPersistState)
        if (handleDeleteAction(action, ::launchSafe, deps)) return
        when (action) {
            is KeepBillAction.UpdateClaimStatus ->
                launchSafe("Update status") {
                    container.vaultRepository.updateClaimStatus(action.item.id, action.status)
                    val statusLabel = appContext.getString(action.status.labelRes)
                    uiState.update {
                        it.withStatus(appContext.getString(R.string.status_claim_updated, statusLabel))
                    }
                }
            is KeepBillAction.SetTaxYear -> {
                uiState.update { it.copy(taxYearFilter = action.year) }
                onPersistState(false)
            }
            is KeepBillAction.TestLocalRadarAlert -> triggerLocalRadarAlert(appContext, uiState)
            else -> launchSafe("Export") { executeExportAction(appContext, exportCoordinator, uiState, action) }
        }
    }

    fun handleSettingsAction(action: KeepBillAction) {
        if (action is KeepBillAction.SignIn ||
            action is KeepBillAction.SignInWithEmail ||
            action is KeepBillAction.SignUpWithEmail
        ) {
            uiState.update { it.copy(isAuthBusy = true, authErrorMessage = null, authNoticeMessage = null) }
        }
        launchSafe("Settings") { accountRouter.handleAction(action) }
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
                pruneReplacedMedia(container.vaultRepository, baselineDraft, uiState.value.captureDraft)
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
                            .withStatus(appContext.getString(R.string.status_shared_decode_error))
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
                    pruneReplacedMedia(container.vaultRepository, baselineDraft, uiState.value.captureDraft)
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
                    .withStatus(appContext.getString(R.string.status_queued_shoebox, added.size))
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
            val msg = appContext.getString(R.string.status_added_shoebox, entry.label)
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
                        .copy(
                            captureDraft = nextDraft,
                            isAuthBusy = false,
                            isDeletingAccount = false,
                        ).withStatus(
                            appContext.getString(
                                R.string.status_op_error,
                                opLabel,
                                err.localizedMessage ?: appContext.getString(R.string.status_unexpected_failure),
                            ),
                        )
                }
            }
        if (isCaptureOp && uiState.value.captureDraft.isProcessing) {
            uiState.update { it.copy(captureDraft = it.captureDraft.copy(isProcessing = false)) }
        }
    }
}
