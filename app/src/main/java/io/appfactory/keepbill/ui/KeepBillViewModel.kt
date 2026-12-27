package io.appfactory.keepbill.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.appfactory.keepbill.AppContainer
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.PendingAlertCandidate
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultRadarSummary
import io.appfactory.keepbill.domain.model.VaultSettings
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.BillingCatalogState
import io.appfactory.keepbill.platform.BillingPlanOption
import io.appfactory.keepbill.platform.EntitlementSource
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.platform.WarrantyAlertWorker
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class StreamSnapshot(
    val items: List<VaultItem>,
    val tier: AppTier,
    val source: EntitlementSource,
    val settings: VaultSettings,
    val account: AccountState,
    val radarSummary: VaultRadarSummary,
    val pendingAlerts: List<PendingAlertCandidate>,
)

class KeepBillViewModel(
    application: Application,
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    private val _uiState =
        MutableStateFlow(
            VaultSavedStateBinder.restoreUiState(
                savedStateHandle,
                KeepBillUiState(tier = container.entitlementRepository.tier.value),
            ),
        )
    val uiState: StateFlow<KeepBillUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var searchDebounceJob: Job? = null
    private var persistDebounceJob: Job? = null

    private val router =
        VaultActionRouter(
            appContext = appContext,
            scope = viewModelScope,
            container = container,
            uiState = _uiState,
            onRefreshFiltered = ::refreshFilteredItems,
            onPersistState = { debouncedPersist -> persistDraftAndHandle(debouncedPersist) },
        )

    init {
        WarrantyAlertWorker.schedulePeriodicAlerts(appContext)
        observeRepositoryStreams()
        viewModelScope.launch {
            val initialSnapshot = _uiState.value.captureDraft
            val sidecar =
                if (VaultSavedStateBinder.hasSavedDraft(savedStateHandle)) {
                    VaultSavedStateBinder.readSidecarDraft(appContext.filesDir)
                } else {
                    null
                }
            val mergedInitial =
                if (sidecar != null) {
                    val curDraft = _uiState.value.captureDraft
                    if (curDraft == initialSnapshot) {
                        sidecar
                    } else {
                        curDraft.copy(
                            ocrRawText = curDraft.ocrRawText.ifBlank { sidecar.ocrRawText },
                            detectedLines = curDraft.detectedLines.ifEmpty { sidecar.detectedLines },
                            batchQueue = curDraft.batchQueue.ifEmpty { sidecar.batchQueue },
                        )
                    }
                } else {
                    initialSnapshot
                }
            val hasSavedBitmaps =
                mergedInitial.savedReceiptPath != null ||
                    mergedInitial.savedEnhancedPath != null ||
                    mergedInitial.savedProductPath != null
            val reloaded =
                if (hasSavedBitmaps) {
                    VaultSavedStateBinder.reloadDraftBitmaps(mergedInitial)
                } else {
                    mergedInitial
                }
            if (sidecar != null || hasSavedBitmaps) {
                _uiState.update { current ->
                    current.copy(
                        captureDraft =
                        VaultSavedStateBinder.mergeReloadedBitmaps(
                            latest = current.captureDraft,
                            snapshot = initialSnapshot,
                            reloaded = reloaded,
                        ),
                    )
                }
            }
            val rc = runCatching { container.remoteServices.fetchRemoteConfig() }.getOrNull()
            val cacheBytes = ShareFileHelper.exportCacheSizeBytes(appContext)
            _uiState.update { cur ->
                cur.copy(
                    remoteConfig = rc ?: cur.remoteConfig,
                    exportCacheBytes = cacheBytes,
                )
            }
        }
    }

    private fun observeRepositoryStreams() {
        viewModelScope.launch {
            combine(
                container.vaultRepository.itemsFlow,
                container.entitlementRepository.tier,
                container.entitlementRepository.source,
                container.preferencesRepository.settingsFlow,
                container.accountAuthRepository.accountState,
            ) { items, tier, source, settings, account ->
                val today = WarrantyDeadlineCalculator.todayEpochDay()
                StreamSnapshot(
                    items = items,
                    tier = tier,
                    source = source,
                    settings = settings,
                    account = account,
                    radarSummary = WarrantyDeadlineCalculator.summarizeRadar(items, settings.defaultCurrency, today),
                    pendingAlerts =
                    WarrantyDeadlineCalculator.findPendingAlerts(
                        items = items,
                        todayEpochDay = today,
                        enable30d = settings.alerts30dEnabled,
                        enable7d = settings.alerts7dEnabled,
                    ),
                )
            }.flowOn(Dispatchers.Default)
                .retryWhen { cause, attempt ->
                    if (cause is CancellationException) {
                        false
                    } else {
                        _uiState.update {
                            it.withStatus(
                                appContext.getString(
                                    R.string.status_vault_read_warning,
                                    cause.localizedMessage ?: appContext.getString(R.string.status_unexpected_failure),
                                ),
                            )
                        }
                        delay(minOf(2_000L, 250L * (attempt + 1)))
                        true
                    }
                }.collect { snap ->
                    _uiState.update { current ->
                        current.copy(
                            tier = snap.tier,
                            entitlementSource = snap.source,
                            isBillingLive = container.entitlementRepository.isBillingLive,
                            allItems = snap.items,
                            radarSummary = snap.radarSummary,
                            pendingAlerts = snap.pendingAlerts,
                            settings = snap.settings,
                            accountState = snap.account,
                            isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                        )
                    }
                    refreshFilteredItems()
                }
        }
        viewModelScope.launch {
            container.preferencesRepository.lastSyncInfoFlow
                .retryWhen { cause, attempt ->
                    if (cause is CancellationException) {
                        false
                    } else {
                        delay(minOf(2_000L, 250L * (attempt + 1)))
                        true
                    }
                }.collect { (ms, target) ->
                    _uiState.update { it.copy(lastSyncAtMs = ms, lastSyncTarget = target) }
                }
        }
        observeBillingCatalogStreams()
    }

    private fun observeBillingCatalogStreams() {
        viewModelScope.launch {
            combine(
                container.entitlementRepository.selectedPlan,
                container.entitlementRepository.billingCatalog,
            ) { plan: BillingPlanOption, catalog: BillingCatalogState ->
                plan to catalog
            }.collect { (plan, catalog) ->
                _uiState.update { it.copy(selectedBillingPlan = plan, billingCatalog = catalog) }
            }
        }
    }

    fun onAction(action: KeepBillAction) {
        when (action) {
            is KeepBillAction.Navigate -> {
                _uiState.update {
                    it.copy(
                        currentDestination = action.destination,
                        showAuthScreen = false,
                        showProSheet = false,
                    )
                }
                persistDraftAndHandle(debounced = false)
            }
            is KeepBillAction.LaunchMode -> applyLaunchMode(action.mode)
            is KeepBillAction.SetSearchQuery,
            is KeepBillAction.ToggleSemanticSearch,
            is KeepBillAction.SetFilterChip,
            is KeepBillAction.SetCategoryFilter,
            is KeepBillAction.SelectItem,
            is KeepBillAction.SetShowProSheet,
            is KeepBillAction.DismissStatus,
            is KeepBillAction.ShowStatus,
            -> applyVaultUiUpdate(action)
            is KeepBillAction.UpdateDraft,
            is KeepBillAction.LoadDemoSample,
            is KeepBillAction.ProcessCapturedBitmap,
            is KeepBillAction.ImportSharedOrPickedUri,
            is KeepBillAction.ImportBatchUris,
            is KeepBillAction.AttachProductPhotoUri,
            is KeepBillAction.AttachProductBitmap,
            is KeepBillAction.SaveDraft,
            is KeepBillAction.AddDraftToBatchQueue,
            is KeepBillAction.CommitBatchQueue,
            is KeepBillAction.RemoveBatchEntry,
            -> router.handleCaptureAction(action)
            is KeepBillAction.UpdateClaimStatus,
            is KeepBillAction.DeleteItem,
            is KeepBillAction.RestoreDeletedItem,
            is KeepBillAction.DismissUndoDelete,
            is KeepBillAction.GenerateClaimPdf,
            is KeepBillAction.ExportPortableZip,
            is KeepBillAction.ExportCsvRegister,
            is KeepBillAction.ExportJsonBackup,
            is KeepBillAction.ImportJsonBackup,
            is KeepBillAction.ImportJsonUri,
            is KeepBillAction.SetTaxYear,
            is KeepBillAction.ExportTaxCsv,
            is KeepBillAction.ExportTaxPdf,
            is KeepBillAction.TestLocalRadarAlert,
            -> router.handleExportAction(action)
            else -> router.handleSettingsAction(action)
        }
    }

    private fun applyVaultUiUpdate(action: KeepBillAction) {
        when (action) {
            is KeepBillAction.SetSearchQuery -> {
                _uiState.update { it.copy(searchQuery = action.query) }
                searchDebounceJob?.cancel()
                searchDebounceJob =
                    viewModelScope.launch {
                        delay(120L)
                        refreshFilteredItems()
                    }
            }
            is KeepBillAction.ToggleSemanticSearch -> {
                if (_uiState.value.tier != AppTier.PRO) {
                    _uiState.update { it.copy(showProSheet = true) }
                } else {
                    _uiState.update { it.copy(useSemanticSearch = action.enabled) }
                    refreshFilteredItems()
                }
            }
            is KeepBillAction.SetFilterChip -> {
                _uiState.update { it.copy(activeFilterChip = action.chip) }
                refreshFilteredItems()
            }
            is KeepBillAction.SetCategoryFilter -> {
                _uiState.update { it.copy(activeCategoryFilter = action.category) }
                refreshFilteredItems()
            }
            is KeepBillAction.SelectItem -> _uiState.update { it.copy(selectedItemId = action.itemId) }
            is KeepBillAction.SetShowProSheet -> _uiState.update { it.copy(showProSheet = action.show) }
            is KeepBillAction.DismissStatus -> _uiState.update { it.copy(statusMessage = null) }
            is KeepBillAction.ShowStatus -> _uiState.update { it.withStatus(action.message) }
            else -> Unit
        }
        persistDraftAndHandle(debounced = action is KeepBillAction.SetSearchQuery)
    }

    private fun persistDraftAndHandle(debounced: Boolean) {
        persistDebounceJob?.cancel()
        if (debounced) {
            persistDebounceJob =
                viewModelScope.launch {
                    delay(180L)
                    val snapshot = _uiState.value
                    VaultSavedStateBinder.persist(savedStateHandle, snapshot)
                    VaultSavedStateBinder.writeSidecarDraft(appContext.filesDir, snapshot.captureDraft)
                }
        } else {
            val snapshot = _uiState.value
            VaultSavedStateBinder.persist(savedStateHandle, snapshot)
            viewModelScope.launch {
                VaultSavedStateBinder.writeSidecarDraft(appContext.filesDir, snapshot.captureDraft)
            }
        }
    }

    private fun applyLaunchMode(mode: String) {
        val next =
            when (mode) {
                "snap_receipt" ->
                    _uiState.value.copy(
                        currentDestination = KeepBillDestination.CAPTURE,
                        selectedItemId = null,
                        showAuthScreen = false,
                        showProSheet = false,
                        captureDraft = _uiState.value.captureDraft.copy(captureMode = CaptureMode.RECEIPT),
                    )
                "scan_serial" ->
                    _uiState.value.copy(
                        currentDestination = KeepBillDestination.CAPTURE,
                        selectedItemId = null,
                        showAuthScreen = false,
                        showProSheet = false,
                        captureDraft = _uiState.value.captureDraft.copy(captureMode = CaptureMode.SERIAL_PLATE),
                    )
                "expiry_radar" ->
                    _uiState.value.copy(
                        currentDestination = KeepBillDestination.VAULT,
                        selectedItemId = null,
                        searchQuery = "",
                        activeCategoryFilter = null,
                        showAuthScreen = false,
                        showProSheet = false,
                        activeFilterChip = VaultFilterChip.EXPIRING_SOON,
                    )
                else -> _uiState.value
            }
        _uiState.value = next
        persistDraftAndHandle(debounced = false)
        refreshFilteredItems()
    }

    private fun refreshFilteredItems() {
        searchJob?.cancel()
        val snapshot = _uiState.value
        searchJob =
            viewModelScope.launch {
                val (visible, reasons) =
                    withContext(Dispatchers.Default) {
                        VaultSearchFilter.computeVisible(snapshot, container.vaultRepository)
                    }
                _uiState.update { it.copy(visibleItems = visible, semanticMatchReasons = reasons) }
            }
    }
}
