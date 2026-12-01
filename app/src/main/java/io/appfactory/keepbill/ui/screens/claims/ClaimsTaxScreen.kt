package io.appfactory.keepbill.ui.screens.claims

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.BadgePill
import io.appfactory.keepbill.ui.components.stampIfEnabled
import io.appfactory.keepbill.ui.components.tickIfEnabled
import io.appfactory.keepbill.ui.components.urgencyPalette
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.theme.AmberReturnInk
import io.appfactory.keepbill.ui.theme.TabularMonoStyle

@Composable
fun ClaimsTaxScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            onAction(KeepBillAction.TestLocalRadarAlert)
        }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    val jsonImportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            uri?.let { pendingRestoreUri = it }
        }

    ClaimsTaxList(
        state = state,
        hapticsEnabled = hapticsEnabled,
        onCheckAlerts = {
            haptics.tickIfEnabled(hapticsEnabled)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onAction(KeepBillAction.TestLocalRadarAlert)
            }
        },
        onImportJson = {
            jsonImportLauncher.launch(
                arrayOf("application/json", "application/zip", "application/octet-stream", "text/*"),
            )
        },
        onAction = onAction,
        modifier = modifier,
    )

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Backup") },
            text = {
                Text(
                    "Merge imported receipts alongside your existing vault, or replace your current vault " +
                        "with this backup?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        onAction(KeepBillAction.ImportJsonUri(uri, replaceExisting = false))
                    },
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        onAction(KeepBillAction.ImportJsonUri(uri, replaceExisting = true))
                    },
                ) {
                    Text("Replace Vault")
                }
            },
        )
    }
}

@Composable
private fun ClaimsTaxList(
    state: KeepBillUiState,
    hapticsEnabled: Boolean,
    onCheckAlerts: () -> Unit,
    onImportJson: () -> Unit,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Claims, Radar & Tax", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "30d/7d deadline alerts, 1-Tap Claim PDFs, ZIP backups & Tax Bundles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { DeadlineRadarCard(state = state, onCheckAlerts = onCheckAlerts) }
        item {
            ClaimPacketSection(
                state = state,
                onGeneratePdf = { item ->
                    haptics.stampIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.GenerateClaimPdf(item))
                },
            )
        }
        item {
            PortableBackupSection(
                itemCount = state.allItems.size,
                onExportZip = {
                    haptics.stampIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.ExportPortableZip)
                },
                onExportCsv = { onAction(KeepBillAction.ExportCsvRegister) },
                onExportJson = { onAction(KeepBillAction.ExportJsonBackup) },
                onImportJson = onImportJson,
            )
        }
        item { YearEndTaxBundleCard(state = state, onAction = onAction, hapticsEnabled = hapticsEnabled) }
    }
}

@Composable
private fun DeadlineRadarCard(
    state: KeepBillUiState,
    onCheckAlerts: () -> Unit,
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
                    text = "Return & Warranty Alerts (30d / 7d)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                BadgePill(text = "${state.pendingAlerts.size} ACTIVE", mono = true)
            }
            if (state.pendingAlerts.isEmpty()) {
                Text(
                    text = "No returns or warranties expiring within the next 30 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.pendingAlerts.take(5).forEach { alert ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${alert.merchant} • ${alert.alertKind}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val alertPalette = urgencyPalette(DeadlineUrgency.RETURN_OPEN)
                            Text(
                                text = "${alert.daysRemaining}d left",
                                style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                color =
                                if (alert.daysRemaining <= 7L) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    alertPalette.inkText
                                },
                            )
                        }
                    }
                }
            }
            OutlinedButton(onClick = onCheckAlerts, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run Offline Radar Alert Check Now")
            }
        }
    }
}

@Composable
private fun ClaimPacketSection(
    state: KeepBillUiState,
    onGeneratePdf: (VaultItem) -> Unit,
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
            Text("1-Tap Claim Packet PDF Generator", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Bundles receipt photo, product photo, model/serial number, and store details into one PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.allItems.isEmpty()) {
                Text(
                    text = "Save a receipt or appliance serial plate first to build a Claim Packet PDF.",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                state.allItems.take(4).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${item.merchant} • S/N: ${item.serialNumber.ifBlank { "—" }}",
                                style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { onGeneratePdf(item) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Claim PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortableBackupSection(
    itemCount: Int,
    onExportZip: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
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
            Text("Portable Offline Backups ($itemCount items)", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onExportZip, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Archive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Complete ZIP (JSON + CSV + Photos)")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("CSV Register", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("JSON Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(onClick = onImportJson, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.FileOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Restore / Merge Backup (JSON / ZIP)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun YearEndTaxBundleCard(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    hapticsEnabled: Boolean,
) {
    val haptics = LocalHapticFeedback.current
    val currentYear = WarrantyDeadlineCalculator.taxYearOf(WarrantyDeadlineCalculator.todayEpochDay())
    val years =
        (
            listOf(currentYear, currentYear - 1) +
                state.allItems.map { WarrantyDeadlineCalculator.taxYearOf(it.purchaseEpochDay) }
            )
            .distinct()
            .sortedDescending()
    val bundle =
        remember(state.allItems, state.taxYearFilter, state.settings.defaultCurrency) {
            VaultBackupSerializer.buildTaxYearBundle(
                items = state.allItems,
                taxYear = state.taxYearFilter,
                defaultCurrency = state.settings.defaultCurrency,
            )
        }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val taxTint = if (isDark) MaterialTheme.colorScheme.tertiary else AmberReturnInk
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = taxTint,
                )
                Text("Year-End Deductible Tax Bundle (Pro)", style = MaterialTheme.typography.titleMedium)
            }
            TaxYearSelectorStrip(years = years, selectedYear = state.taxYearFilter) { year ->
                haptics.tickIfEnabled(hapticsEnabled)
                onAction(KeepBillAction.SetTaxYear(year))
            }
            Text(
                text =
                "Deductible Items (${state.taxYearFilter}): ${bundle.items.size}  •  " +
                    "Total: ${MoneyFormatter.formatMinor(bundle.totalSpendMinor, bundle.currencyCode)}  •  " +
                    "Tax: ${MoneyFormatter.formatMinor(bundle.totalTaxMinor, bundle.currencyCode)}",
                style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                color = MaterialTheme.colorScheme.primary,
            )
            TaxBundleActionsRow(isPro = state.tier == AppTier.PRO, hapticsEnabled = hapticsEnabled, onAction = onAction)
        }
    }
}

@Composable
private fun TaxYearSelectorStrip(
    years: List<Int>,
    selectedYear: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        years.forEach { year ->
            FilterChip(
                selected = selectedYear == year,
                onClick = { onSelect(year) },
                label = { Text(year.toString()) },
            )
        }
    }
}

@Composable
private fun TaxBundleActionsRow(
    isPro: Boolean,
    hapticsEnabled: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    if (isPro) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    haptics.stampIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.ExportTaxPdf)
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("Tax Bundle PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    haptics.stampIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.ExportTaxCsv)
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("Tax CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        OutlinedButton(
            onClick = { onAction(KeepBillAction.SetShowProSheet(true)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Preview Pro for Tax Bundle Exports")
        }
    }
}
