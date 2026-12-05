package io.appfactory.keepbill.ui.screens.vault

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.KeepBillDestination
import io.appfactory.keepbill.ui.VaultFilterChip
import io.appfactory.keepbill.ui.components.RadarSummaryBanner
import io.appfactory.keepbill.ui.components.VaultDetailInspector
import io.appfactory.keepbill.ui.components.VaultEmptyStateCard
import io.appfactory.keepbill.ui.components.VaultProofCard
import io.appfactory.keepbill.ui.components.stampIfEnabled
import io.appfactory.keepbill.ui.components.tickIfEnabled

@Composable
fun VaultScreen(
    state: KeepBillUiState,
    isExpandedWidth: Boolean,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedItem = state.allItems.firstOrNull { it.id == state.selectedItemId }
    var receiptBmp by remember { mutableStateOf<Bitmap?>(null) }
    var productBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pendingDeleteItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    val pendingDeleteItem = pendingDeleteItemId?.let { id -> state.allItems.firstOrNull { it.id == id } }

    LaunchedEffect(
        selectedItem?.id,
        selectedItem?.receiptImagePath,
        selectedItem?.enhancedReceiptImagePath,
        selectedItem?.productImagePath,
    ) {
        val receiptPath = selectedItem?.enhancedReceiptImagePath ?: selectedItem?.receiptImagePath
        receiptBmp = ThermalInkEnhancer.loadBitmap(receiptPath)
        productBmp = ThermalInkEnhancer.loadBitmap(selectedItem?.productImagePath)
    }

    if (isExpandedWidth) {
        VaultTwoPaneLayout(
            state = state,
            selectedItem = selectedItem,
            receiptBmp = receiptBmp,
            productBmp = productBmp,
            onRequestDelete = { pendingDeleteItemId = it.id },
            onAction = onAction,
            modifier = modifier,
        )
    } else {
        VaultCompactLayout(
            state = state,
            selectedItem = selectedItem,
            receiptBmp = receiptBmp,
            productBmp = productBmp,
            onRequestDelete = { pendingDeleteItemId = it.id },
            onAction = onAction,
            modifier = modifier,
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItemId = null },
            title = { Text(stringResource(R.string.dialog_remove_title)) },
            text = {
                Text(stringResource(R.string.dialog_remove_body, item.title))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteItemId = null
                        onAction(KeepBillAction.DeleteItem(item))
                        onAction(KeepBillAction.SelectItem(null))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItemId = null }) {
                    Text(stringResource(R.string.action_keep))
                }
            },
        )
    }
}

@Composable
private fun VaultTwoPaneLayout(
    state: KeepBillUiState,
    selectedItem: VaultItem?,
    receiptBmp: Bitmap?,
    productBmp: Bitmap?,
    onRequestDelete: (VaultItem) -> Unit,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled
    Row(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        VaultListPane(
            state = state,
            onAction = onAction,
            onSelectItem = { item ->
                haptics.tickIfEnabled(hapticsEnabled)
                onAction(KeepBillAction.SelectItem(item.id))
            },
            modifier = Modifier.weight(1.1f).fillMaxHeight(),
        )
        Surface(
            modifier = Modifier.weight(0.9f).fillMaxHeight().padding(vertical = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Box(
                modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            ) {
                val detailItem = selectedItem ?: state.visibleItems.firstOrNull()
                if (detailItem == null) {
                    Text(
                        text = stringResource(R.string.vault_two_pane_empty_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    VaultDetailInspector(
                        item = detailItem,
                        timeline = WarrantyDeadlineCalculator.summarize(detailItem),
                        receiptBitmap = receiptBmp,
                        productBitmap = productBmp,
                        onGenerateClaimPdf = {
                            haptics.stampIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.GenerateClaimPdf(it))
                        },
                        onAdvanceClaimStatus = { target, status ->
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.UpdateClaimStatus(target, status))
                        },
                        onDeleteItem = onRequestDelete,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultCompactLayout(
    state: KeepBillUiState,
    selectedItem: VaultItem?,
    receiptBmp: Bitmap?,
    productBmp: Bitmap?,
    onRequestDelete: (VaultItem) -> Unit,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled
    VaultListPane(
        state = state,
        onAction = onAction,
        onSelectItem = { item ->
            haptics.tickIfEnabled(hapticsEnabled)
            onAction(KeepBillAction.SelectItem(item.id))
        },
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    )
    if (selectedItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onAction(KeepBillAction.SelectItem(null)) },
            sheetState = sheetState,
        ) {
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                VaultDetailInspector(
                    item = selectedItem,
                    timeline = WarrantyDeadlineCalculator.summarize(selectedItem),
                    receiptBitmap = receiptBmp,
                    productBitmap = productBmp,
                    onGenerateClaimPdf = {
                        haptics.stampIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.GenerateClaimPdf(it))
                    },
                    onAdvanceClaimStatus = { target, status ->
                        haptics.tickIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.UpdateClaimStatus(target, status))
                    },
                    onDeleteItem = onRequestDelete,
                )
            }
        }
    }
}

@Composable
private fun VaultListPane(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    onSelectItem: (VaultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled
    val importDocLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { onAction(KeepBillAction.ImportSharedOrPickedUri(it, null)) }
        }

    LazyColumn(
        modifier = modifier.imePadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { VaultHeaderRow(tier = state.tier, onOpenPro = { onAction(KeepBillAction.SetShowProSheet(true)) }) }
        if (state.allItems.isNotEmpty()) {
            item { RadarSummaryBanner(radar = state.radarSummary) }
            item {
                SearchAndSemanticBar(
                    query = state.searchQuery,
                    tier = state.tier,
                    semanticEnabled = state.useSemanticSearch,
                    onQueryChange = { onAction(KeepBillAction.SetSearchQuery(it)) },
                    onToggleSemantic = {
                        haptics.tickIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.ToggleSemanticSearch(it))
                    },
                )
            }
            item {
                FilterChipsStrip(
                    activeChip = state.activeFilterChip,
                    activeCategory = state.activeCategoryFilter,
                    onSelectChip = { chip ->
                        haptics.tickIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.SetFilterChip(chip))
                    },
                    onSelectCategory = { cat ->
                        haptics.tickIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.SetCategoryFilter(cat))
                    },
                )
            }
        }

        if (state.allItems.isEmpty()) {
            item {
                VaultEmptyStateCard(
                    onQuickSnap = { onAction(KeepBillAction.Navigate(KeepBillDestination.CAPTURE)) },
                    onLoadSample = { onAction(KeepBillAction.LoadDemoSample(DemoDocumentId.BEST_BUY_MIXER)) },
                    onImportDocument = { importDocLauncher.launch(arrayOf("application/pdf", "image/*")) },
                )
            }
        } else if (state.visibleItems.isEmpty()) {
            item {
                NoMatchesCard(onClear = {
                    onAction(KeepBillAction.SetSearchQuery(""))
                    onAction(KeepBillAction.SetFilterChip(VaultFilterChip.ALL))
                    onAction(KeepBillAction.SetCategoryFilter(null))
                })
            }
        } else {
            items(state.visibleItems, key = { it.id }) { item ->
                VaultProofCard(
                    item = item,
                    timeline = WarrantyDeadlineCalculator.summarize(item),
                    isSelected = item.id == state.selectedItemId,
                    matchReasons = state.semanticMatchReasons[item.id].orEmpty(),
                    onClick = { onSelectItem(item) },
                )
            }
        }
    }
}

@Composable
private fun NoMatchesCard(onClear: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.vault_no_matches), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.vault_clear_filters))
            }
        }
    }
}

@Composable
private fun VaultHeaderRow(
    tier: AppTier,
    onOpenPro: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(R.string.vault_header_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilterChip(
            selected = tier == AppTier.PRO,
            onClick = onOpenPro,
            leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
            label = {
                Text(
                    text =
                    stringResource(
                        if (tier == AppTier.PRO) R.string.tier_pro_active_chip else R.string.tier_free_try_pro_chip,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
    }
}

@Composable
private fun SearchAndSemanticBar(
    query: String,
    tier: AppTier,
    semanticEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleSemantic: (Boolean) -> Unit,
) {
    val searchCd = stringResource(R.string.search_cd)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = searchCd },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.search_clear_cd))
                    }
                }
            },
            placeholder = {
                Text(
                    stringResource(
                        if (tier == AppTier.PRO && semanticEnabled) {
                            R.string.search_placeholder_semantic
                        } else {
                            R.string.search_placeholder_keyword
                        },
                    ),
                )
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                stringResource(
                    if (tier == AppTier.PRO && semanticEnabled) {
                        R.string.search_mode_semantic
                    } else {
                        R.string.search_mode_keyword
                    },
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            val isSemanticActive = tier == AppTier.PRO && semanticEnabled
            FilterChip(
                selected = isSemanticActive,
                onClick = { onToggleSemantic(!isSemanticActive) },
                label = {
                    Text(
                        text =
                        stringResource(
                            if (tier == AppTier.PRO) {
                                R.string.search_chip_semantic_pro
                            } else {
                                R.string.search_chip_semantic_free
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun FilterChipsStrip(
    activeChip: VaultFilterChip,
    activeCategory: ItemCategory?,
    onSelectChip: (VaultFilterChip) -> Unit,
    onSelectCategory: (ItemCategory?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VaultFilterChip.entries.forEach { chip ->
                FilterChip(
                    selected = activeChip == chip,
                    onClick = { onSelectChip(chip) },
                    label = { Text(stringResource(chip.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = activeCategory == null,
                onClick = { onSelectCategory(null) },
                label = {
                    Text(
                        stringResource(R.string.filter_all_categories),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            ItemCategory.entries.forEach { cat ->
                FilterChip(
                    selected = activeCategory == cat,
                    onClick = { onSelectCategory(if (activeCategory == cat) null else cat) },
                    label = {
                        Text(
                            stringResource(cat.displayNameRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}
