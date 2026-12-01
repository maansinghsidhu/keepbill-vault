package io.appfactory.keepbill.ui

import androidx.lifecycle.SavedStateHandle
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftMapper
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import io.appfactory.keepbill.ui.screens.capture.PersistableCaptureDraft
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

internal object VaultSavedStateBinder {
    private const val KEY_DEST = "kb_dest"
    private const val KEY_SELECTED_ID = "kb_selected_id"
    private const val KEY_QUERY = "kb_query"
    private const val KEY_SEMANTIC = "kb_semantic"
    private const val KEY_FILTER_CHIP = "kb_filter_chip"
    private const val KEY_CATEGORY = "kb_category"
    private const val KEY_TAX_YEAR = "kb_tax_year"
    private const val KEY_SHOW_PRO = "kb_show_pro"
    private const val KEY_DRAFT_JSON = "kb_draft_json"
    private const val MAX_BINDER_DRAFT_CHARS = 16_384
    private const val SIDECAR_FILENAME = "keepbill_draft_sidecar.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun restoreUiState(
        handle: SavedStateHandle,
        base: KeepBillUiState,
    ): KeepBillUiState {
        val dest =
            handle
                .get<String>(KEY_DEST)
                ?.let { runCatching { KeepBillDestination.valueOf(it) }.getOrNull() }
                ?: base.currentDestination
        val chip =
            handle
                .get<String>(KEY_FILTER_CHIP)
                ?.let { runCatching { VaultFilterChip.valueOf(it) }.getOrNull() }
                ?: base.activeFilterChip
        val cat =
            handle
                .get<String>(KEY_CATEGORY)
                ?.let { runCatching { ItemCategory.valueOf(it) }.getOrNull() }
        val draft =
            handle
                .get<String>(KEY_DRAFT_JSON)
                ?.let { raw -> runCatching { json.decodeFromString<PersistableCaptureDraft>(raw) }.getOrNull() }
                ?.let { CaptureDraftMapper.fromPersistable(it) }
                ?: base.captureDraft

        return base.copy(
            currentDestination = dest,
            selectedItemId = handle.get<Long>(KEY_SELECTED_ID),
            searchQuery = handle.get<String>(KEY_QUERY) ?: base.searchQuery,
            useSemanticSearch = handle.get<Boolean>(KEY_SEMANTIC) ?: base.useSemanticSearch,
            activeFilterChip = chip,
            activeCategoryFilter = cat,
            taxYearFilter = handle.get<Int>(KEY_TAX_YEAR) ?: base.taxYearFilter,
            showProSheet = handle.get<Boolean>(KEY_SHOW_PRO) ?: base.showProSheet,
            captureDraft = draft,
        )
    }

    fun persist(
        handle: SavedStateHandle,
        state: KeepBillUiState,
    ) {
        handle[KEY_DEST] = state.currentDestination.name
        handle[KEY_SELECTED_ID] = state.selectedItemId
        handle[KEY_QUERY] = state.searchQuery.take(200)
        handle[KEY_SEMANTIC] = state.useSemanticSearch
        handle[KEY_FILTER_CHIP] = state.activeFilterChip.name
        handle[KEY_CATEGORY] = state.activeCategoryFilter?.name
        handle[KEY_TAX_YEAR] = state.taxYearFilter
        handle[KEY_SHOW_PRO] = state.showProSheet
        val compact = CaptureDraftMapper.toPersistable(state.captureDraft, boundedForBinder = true)
        val encoded =
            runCatching { json.encodeToString(compact) }.getOrNull()?.let { raw ->
                if (raw.length <= MAX_BINDER_DRAFT_CHARS) {
                    raw
                } else {
                    val minimal =
                        compact.copy(
                            ocrRawText = "",
                            detectedLines = emptyList(),
                            batchQueue = emptyList(),
                        )
                    runCatching { json.encodeToString(minimal) }.getOrNull()
                }
            }
        if (encoded != null) {
            handle[KEY_DRAFT_JSON] = encoded
        }
    }

    fun hasSavedDraft(handle: SavedStateHandle): Boolean = handle.contains(KEY_DRAFT_JSON)

    suspend fun writeSidecarDraft(
        filesDir: File,
        draft: CaptureDraftState,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filesDir, SIDECAR_FILENAME)
            val full = CaptureDraftMapper.toPersistable(draft, boundedForBinder = false)
            file.writeText(json.encodeToString(full), Charsets.UTF_8)
        }
    }

    suspend fun readSidecarDraft(filesDir: File): CaptureDraftState? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filesDir, SIDECAR_FILENAME)
            if (!file.exists() || !file.isFile) return@withContext null
            val decoded = json.decodeFromString<PersistableCaptureDraft>(file.readText(Charsets.UTF_8))
            CaptureDraftMapper.fromPersistable(decoded)
        }.getOrNull()
    }

    suspend fun reloadDraftBitmaps(draft: CaptureDraftState): CaptureDraftState {
        val orig = if (draft.originalBitmap == null) ThermalInkEnhancer.loadBitmap(draft.savedReceiptPath) else null
        val enh = if (draft.enhancedBitmap == null) ThermalInkEnhancer.loadBitmap(draft.savedEnhancedPath) else null
        val prod = if (draft.productBitmap == null) ThermalInkEnhancer.loadBitmap(draft.savedProductPath) else null
        return draft.copy(
            originalBitmap = draft.originalBitmap ?: orig,
            enhancedBitmap = draft.enhancedBitmap ?: enh,
            productBitmap = draft.productBitmap ?: prod,
        )
    }

    fun mergeReloadedBitmaps(
        latest: CaptureDraftState,
        snapshot: CaptureDraftState,
        reloaded: CaptureDraftState,
    ): CaptureDraftState = latest.copy(
        originalBitmap =
        latest.originalBitmap
            ?: if (latest.savedReceiptPath == snapshot.savedReceiptPath) reloaded.originalBitmap else null,
        enhancedBitmap =
        latest.enhancedBitmap
            ?: if (latest.savedEnhancedPath == snapshot.savedEnhancedPath) reloaded.enhancedBitmap else null,
        productBitmap =
        latest.productBitmap
            ?: if (latest.savedProductPath == snapshot.savedProductPath) reloaded.productBitmap else null,
    )
}
