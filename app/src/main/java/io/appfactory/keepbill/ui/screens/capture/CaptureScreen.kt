package io.appfactory.keepbill.ui.screens.capture

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.demo.DemoReceiptBench
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.CaptureMode
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.ThermalInkComparisonCard
import io.appfactory.keepbill.ui.components.stampIfEnabled
import io.appfactory.keepbill.ui.components.tickIfEnabled
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.theme.TabularMonoStyle

@Composable
fun CaptureScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val receiptPhotoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { onAction(KeepBillAction.ImportSharedOrPickedUri(it, "image/*")) }
        }
    val pdfPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { onAction(KeepBillAction.ImportSharedOrPickedUri(it, "application/pdf")) }
        }
    val productPhotoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { onAction(KeepBillAction.AttachProductPhotoUri(it)) }
        }
    val batchPhotosPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
            if (uris.isNotEmpty()) {
                onAction(KeepBillAction.ImportBatchUris(uris))
            }
        }

    CaptureScreenBody(
        state = state,
        onPickPhoto = { receiptPhotoPicker.launch("image/*") },
        onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
        onPickProduct = { productPhotoPicker.launch("image/*") },
        onPickBatchPhotos = { batchPhotosPicker.launch("image/*") },
        onAction = onAction,
        modifier = modifier,
    )
}

@Composable
private fun CaptureScreenBody(
    state: KeepBillUiState,
    onPickPhoto: () -> Unit,
    onPickPdf: () -> Unit,
    onPickProduct: () -> Unit,
    onPickBatchPhotos: () -> Unit,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled
    val draft = state.captureDraft

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CaptureHeaderAndModes(
                draft = draft,
                isPro = state.tier == AppTier.PRO,
                hapticsEnabled = hapticsEnabled,
                onAction = onAction,
            )
        }
        if (draft.isProcessing) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        if (draft.captureMode == CaptureMode.BATCH_SHOEBOX) {
            item {
                BatchShoeboxSection(
                    draft = draft,
                    hapticsEnabled = hapticsEnabled,
                    onPickBatchPhotos = onPickBatchPhotos,
                    onDemoAdd = { sampleId -> onAction(KeepBillAction.LoadDemoSample(sampleId)) },
                    onAction = onAction,
                )
            }
        }
        item {
            CaptureCameraAndBenchSection(
                state = state,
                hapticsEnabled = hapticsEnabled,
                onPickPhoto = onPickPhoto,
                onPickPdf = onPickPdf,
                onPickProduct = onPickProduct,
                onAction = onAction,
            )
        }
        if (draft.originalBitmap != null || draft.enhancedBitmap != null) {
            item {
                ThermalInkComparisonCard(
                    originalBitmap = draft.originalBitmap,
                    enhancedBitmap = draft.enhancedBitmap,
                    showEnhanced = draft.showEnhancedPreview,
                    onToggleEnhanced = { show ->
                        haptics.tickIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.UpdateDraft { it.copy(showEnhancedPreview = show) })
                    },
                )
            }
        }
        if (draft.productBitmap != null) {
            item { ProductPlatePreviewCard(productBmp = draft.productBitmap) }
        }
        if (state.tier == AppTier.PRO && draft.detectedLines.size > 1) {
            item { MultiItemSplitterCard(draft = draft, hapticsEnabled = hapticsEnabled, onAction = onAction) }
        }
        item {
            CaptureDraftActionsSection(
                draft = draft,
                tier = state.tier,
                hapticsEnabled = hapticsEnabled,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun CaptureDraftActionsSection(
    draft: CaptureDraftState,
    tier: AppTier,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ReceiptMetadataEditor(
            draft = draft,
            tier = tier,
            hapticsEnabled = hapticsEnabled,
            onAction = onAction,
        )
        ReceiptSubmitCard(
            tier = tier,
            enabled = draft.canSubmitDraft,
            hapticsEnabled = hapticsEnabled,
            onAction = onAction,
        )
    }
}

@Composable
private fun ProductPlatePreviewCard(productBmp: android.graphics.Bitmap) {
    val imageBitmap: ImageBitmap = productBmp.asImageBitmap()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Product / Serial Plate Attached", style = MaterialTheme.typography.titleSmall)
            Image(
                bitmap = imageBitmap,
                contentDescription = "Product or serial plate preview",
                contentScale = ContentScale.Fit,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.small),
            )
        }
    }
}

@Composable
private fun CaptureCameraAndBenchSection(
    state: KeepBillUiState,
    hapticsEnabled: Boolean,
    onPickPhoto: () -> Unit,
    onPickPdf: () -> Unit,
    onPickProduct: () -> Unit,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val draft = state.captureDraft
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CameraPreviewPane(
            isSerialPlateMode = draft.captureMode == CaptureMode.SERIAL_PLATE,
            onBitmapCaptured = { bmp ->
                haptics.stampIfEnabled(hapticsEnabled)
                onAction(KeepBillAction.ProcessCapturedBitmap(bmp))
            },
            onError = { message -> onAction(KeepBillAction.ShowStatus(message)) },
        )
        CaptureImportButtonsRow(onPickPhoto = onPickPhoto, onPickPdf = onPickPdf, onPickProduct = onPickProduct)
        DemoBenchStrip(
            selectedId = draft.selectedDemoId,
            onSelectSample = { id ->
                haptics.tickIfEnabled(hapticsEnabled)
                onAction(KeepBillAction.LoadDemoSample(id))
            },
        )
    }
}

@Composable
private fun CaptureHeaderAndModes(
    draft: CaptureDraftState,
    isPro: Boolean,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text("Snap & Extract", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Thermal-ink archival capture, serial-plate reading & Pro structured parsing",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CaptureMode.entries.forEach { mode ->
                val isProLocked = mode == CaptureMode.BATCH_SHOEBOX && !isPro
                val label = if (isProLocked) "${mode.label} (Pro)" else mode.label
                FilterChip(
                    selected = draft.captureMode == mode,
                    onClick = {
                        haptics.tickIfEnabled(hapticsEnabled)
                        if (isProLocked) {
                            onAction(KeepBillAction.SetShowProSheet(true))
                        } else {
                            onAction(KeepBillAction.UpdateDraft { it.copy(captureMode = mode) })
                        }
                    },
                    label = { Text(label) },
                )
            }
        }
    }
}

@Composable
private fun CaptureImportButtonsRow(
    onPickPhoto: () -> Unit,
    onPickPdf: () -> Unit,
    onPickProduct: () -> Unit,
) {
    val compactPad = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onPickPhoto,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onPickPdf,
            contentPadding = compactPad,
            modifier = Modifier.weight(1.1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("PDF Invoice", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onPickProduct,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Product", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DemoBenchStrip(
    selectedId: DemoDocumentId?,
    onSelectSample: (DemoDocumentId) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Interactive Demo Receipt & Serial-Plate Bench", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DemoReceiptBench.samples.forEach { sample ->
                    FilterChip(
                        selected = selectedId == sample.id,
                        onClick = { onSelectSample(sample.id) },
                        label = { Text(sample.label) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiItemSplitterCard(
    draft: CaptureDraftState,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.CallSplit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    "Pro Multi-Item Receipt Splitter (${draft.detectedLines.size} items detected)",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            draft.detectedLines.forEachIndexed { idx, line ->
                val isChecked = idx in draft.selectedSplitIndices
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = isChecked,
                            role = Role.Checkbox,
                            onValueChange = { checked ->
                                haptics.tickIfEnabled(hapticsEnabled)
                                onAction(
                                    KeepBillAction.UpdateDraft { d ->
                                        val next =
                                            if (checked) {
                                                d.selectedSplitIndices + idx
                                            } else {
                                                d.selectedSplitIndices - idx
                                            }
                                        d.copy(selectedSplitIndices = next)
                                    },
                                )
                            },
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = null,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${line.quantity}x ${line.name}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${line.inferredCategory.displayName} • ${line.inferredWarrantyMonths}mo warranty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        MoneyFormatter.formatMinor(line.totalPriceMinor, draft.currencyCode),
                        style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                    )
                }
            }
            Button(
                onClick = {
                    haptics.stampIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.SaveDraft(splitMultiItems = true))
                },
                enabled = draft.selectedSplitIndices.isNotEmpty() && draft.canSubmitDraft,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Split Into ${draft.selectedSplitIndices.size} Individual Warranties")
            }
        }
    }
}

@Composable
private fun BatchShoeboxSection(
    draft: CaptureDraftState,
    hapticsEnabled: Boolean,
    onPickBatchPhotos: () -> Unit,
    onDemoAdd: (DemoDocumentId) -> Unit,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pro Batch Shoebox Queue (${draft.batchQueue.size})", style = MaterialTheme.typography.titleSmall)
            Text(
                "Queue multiple snapped/shared receipts and auto-file them into your vault at once.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickBatchPhotos, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Queue Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onDemoAdd(DemoDocumentId.DISCOUNT_TIRE_WINTER) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Demo Receipt", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            draft.batchQueue.forEach { entry ->
                BatchShoeboxRow(
                    entry = entry,
                    hapticsEnabled = hapticsEnabled,
                    onToggle = { checked ->
                        onAction(
                            KeepBillAction.UpdateDraft { d ->
                                val updated =
                                    d.batchQueue.map { e ->
                                        if (e.id == entry.id) e.copy(isSelected = checked) else e
                                    }
                                d.copy(batchQueue = updated)
                            },
                        )
                    },
                    onRemove = { onAction(KeepBillAction.RemoveBatchEntry(entry.id)) },
                )
            }
            if (draft.batchQueue.isNotEmpty()) {
                Button(
                    onClick = {
                        haptics.stampIfEnabled(hapticsEnabled)
                        onAction(KeepBillAction.CommitBatchQueue)
                    },
                    enabled = !draft.isProcessing && draft.batchQueue.any { it.isSelected },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Auto-File ${draft.batchQueue.count { it.isSelected }} Shoebox Receipts")
                }
            }
        }
    }
}

@Composable
private fun BatchShoeboxRow(
    entry: BatchShoeboxEntry,
    hapticsEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier =
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .toggleable(
                    value = entry.isSelected,
                    role = Role.Checkbox,
                    onValueChange = { checked ->
                        haptics.tickIfEnabled(hapticsEnabled)
                        onToggle(checked)
                    },
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = entry.isSelected, onCheckedChange = null)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val totalTxt = MoneyFormatter.formatMinor(entry.parsed.totalMinor, entry.parsed.currencyCode)
                Text(entry.label, style = MaterialTheme.typography.bodySmall)
                Text(
                    "${entry.parsed.merchant} • $totalTxt",
                    style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove queued item")
        }
    }
}

@Composable
private fun ReceiptMetadataEditor(
    draft: CaptureDraftState,
    tier: AppTier,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Archival Record Fields",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (tier != AppTier.PRO) {
                    FilterChip(
                        selected = false,
                        onClick = { onAction(KeepBillAction.SetShowProSheet(true)) },
                        leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                        label = { Text("Pro Auto-Parse", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            OutlinedTextField(
                value = draft.merchant,
                onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(merchant = v) }) },
                label = { Text("Store / Manufacturer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(title = v) }) },
                label = { Text("Product / Receipt Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ReceiptNumericFields(draft = draft, onAction = onAction)
            ReceiptCategoryAndNotes(
                draft = draft,
                hapticsEnabled = hapticsEnabled,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun ReceiptNumericFields(
    draft: CaptureDraftState,
    onAction: (KeepBillAction) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft.purchaseDateIso,
            onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(purchaseDateIso = v) }) },
            label = { Text("Date (YYYY-MM-DD)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            isError = !draft.isPurchaseDateValid,
            supportingText =
            if (!draft.isPurchaseDateValid) {
                { Text("Use YYYY-MM-DD (1970-2100)") }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
        )
        OutlinedTextField(
            value = draft.totalText,
            onValueChange = { v ->
                onAction(KeepBillAction.UpdateDraft { it.copy(totalText = v, subtotalText = "") })
            },
            label = { Text("Total (${draft.currencyCode})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            isError = !draft.isTotalValid,
            supportingText =
            if (!draft.isTotalValid) {
                { Text("Enter valid amount (e.g. 129.99)") }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft.returnWindowDaysText,
            onValueChange = { v ->
                val filtered = v.filter { c -> c.isDigit() }.take(4)
                onAction(KeepBillAction.UpdateDraft { it.copy(returnWindowDaysText = filtered) })
            },
            label = { Text("Return Days", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.warrantyMonthsText,
            onValueChange = { v ->
                val filtered = v.filter { c -> c.isDigit() }.take(3)
                onAction(KeepBillAction.UpdateDraft { it.copy(warrantyMonthsText = filtered) })
            },
            label = { Text("Warranty Months", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft.modelNumber,
            onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(modelNumber = v) }) },
            label = { Text("Model #", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.serialNumber,
            onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(serialNumber = v) }) },
            label = { Text("Serial #", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptCategoryAndNotes(
    draft: CaptureDraftState,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Text("Category", style = MaterialTheme.typography.labelLarge)
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ItemCategory.entries.forEach { cat ->
            FilterChip(
                selected = draft.category == cat,
                onClick = {
                    haptics.tickIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.UpdateDraft { it.copy(category = cat) })
                },
                label = { Text(cat.displayName) },
            )
        }
    }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = draft.isTaxDeductible,
                role = Role.Switch,
                onValueChange = { checked ->
                    haptics.tickIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.UpdateDraft { it.copy(isTaxDeductible = checked) })
                },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Flag as Tax Deductible", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = draft.isTaxDeductible,
            onCheckedChange = null,
        )
    }
    OutlinedTextField(
        value = draft.notes,
        onValueChange = { v -> onAction(KeepBillAction.UpdateDraft { it.copy(notes = v) }) },
        label = { Text("Warranty Policy / Claim Notes") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ReceiptSubmitCard(
    tier: AppTier,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                haptics.stampIfEnabled(hapticsEnabled)
                onAction(KeepBillAction.SaveDraft(splitMultiItems = false))
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Seal & Save to Vault")
        }
        if (tier == AppTier.PRO) {
            OutlinedButton(
                onClick = {
                    haptics.tickIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.AddDraftToBatchQueue)
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Queue in Batch Shoebox")
            }
        }
    }
}
