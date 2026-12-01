package io.appfactory.keepbill.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.BuildConfig
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.DistributionInfo
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.KeepBillDestination
import io.appfactory.keepbill.ui.components.tickIfEnabled
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.screens.vault.PolicyDocumentType

@Composable
fun SettingsScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onAction(KeepBillAction.RefreshExportCacheSize)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Vault Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Account, plan, appearance, backups & privacy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            AccountCloudSyncCard(
                state = state,
                onOpenAuth = { onAction(KeepBillAction.OpenAuthScreen(isSignUp = false)) },
                onEnableFossProfile = { onAction(KeepBillAction.SignIn(null)) },
                onSyncNow = { onAction(KeepBillAction.SyncVaultSnapshot) },
                onRequestSignOut = { onAction(KeepBillAction.SetLogoutConfirmOpen(true)) },
                onRequestDeleteAccount = { onAction(KeepBillAction.SetDeleteAccountStep(1)) },
            )
        }
        item {
            SubscriptionSummaryCard(
                tier = state.tier,
                onManagePlan = { onAction(KeepBillAction.SetShowProSheet(true)) },
            )
        }
        item { AppearanceAndPrefsCard(state = state, onAction = onAction) }
        item {
            DataAndPrivacyCard(
                exportCacheBytes = state.exportCacheBytes,
                onOpenBackups = { onAction(KeepBillAction.Navigate(KeepBillDestination.CLAIMS_TAX)) },
                onRequestClearCache = { showClearCacheConfirm = true },
                onOpenPrivacy = { onAction(KeepBillAction.OpenPolicyDocument(PolicyDocumentType.PRIVACY_POLICY)) },
                onOpenTerms = { onAction(KeepBillAction.OpenPolicyDocument(PolicyDocumentType.TERMS_OF_SERVICE)) },
            )
        }
        item {
            AboutAndGrowthCard(
                context = context,
                onOpenLicenses = {
                    onAction(KeepBillAction.OpenPolicyDocument(PolicyDocumentType.OPEN_SOURCE_LICENSES))
                },
            )
        }
        item {
            DeveloperPreviewSection(
                tier = state.tier,
                entitlementSource = state.entitlementSource.name,
                hapticsEnabled = state.settings.hapticFeedbackEnabled,
                onSwitchTier = { onAction(KeepBillAction.SetPreviewTier(it)) },
            )
        }
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            title = { Text("Clear Export Cache?") },
            text = {
                Text(
                    "Removes temporary PDF, CSV, and ZIP share files from cache. Your vaulted receipts, " +
                        "serials, and proof photos are not affected.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheConfirm = false
                        onAction(KeepBillAction.ClearExportCache)
                    },
                ) {
                    Text("Clear Cache")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun AppearanceAndPrefsCard(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
) {
    val s = state.settings
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = s.hapticFeedbackEnabled
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("App Preferences", style = MaterialTheme.typography.titleMedium)
            Text("Theme", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.themeMode == mode,
                        onClick = {
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.SetThemeMode(mode))
                        },
                        label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            ToggleRow("Material You Dynamic Palette", s.dynamicColor, hapticsEnabled) {
                onAction(KeepBillAction.SetDynamicColor(it))
            }
            ToggleRow("30-Day Return & Warranty Alerts", s.alerts30dEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetAlerts30d(it))
            }
            ToggleRow("7-Day Critical Deadline Alerts", s.alerts7dEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetAlerts7d(it))
            }
            ToggleRow("Archival Tactile Haptics", s.hapticFeedbackEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetHapticFeedback(it))
            }
            Text("Default Currency", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MoneyFormatter.supportedCurrencies().forEach { code ->
                    FilterChip(
                        selected = s.defaultCurrency == code,
                        onClick = {
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.SetDefaultCurrency(code))
                        },
                        label = { Text(code, maxLines = 1) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    hapticsEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { next ->
                    haptics.tickIfEnabled(hapticsEnabled)
                    onToggle(next)
                },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun DataAndPrivacyCard(
    exportCacheBytes: Long,
    onOpenBackups: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val context = LocalContext.current
    val cacheFormatted = Formatter.formatShortFileSize(context, exportCacheBytes)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Data & Privacy",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsLinkRow(
                icon = Icons.Outlined.Archive,
                title = "Export & Restore Backups",
                subtitle = "ZIP archives, CSV registers, and JSON backups",
                onClick = onOpenBackups,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.CleaningServices,
                title = "Clear Export Cache ($cacheFormatted)",
                subtitle = "Remove temporary shared PDF and archive files",
                onClick = onRequestClearCache,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Policy,
                title = "Privacy Policy",
                subtitle =
                if (DistributionInfo.IS_FOSS) {
                    "Zero trackers, zero analytics, zero internet permission"
                } else {
                    "Offline-first local vault with optional user-initiated cloud sync"
                },
                onClick = onOpenPrivacy,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Description,
                title = "Terms of Service",
                subtitle = "Apache 2.0 license & personal record terms",
                onClick = onOpenTerms,
            )
        }
    }
}

@Composable
private fun AboutAndGrowthCard(
    context: Context,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "About KeepBill",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsLinkRow(
                icon = Icons.Outlined.StarOutline,
                title = "Rate KeepBill",
                subtitle = "Support open-source development",
                onClick = { openExternalUrl(context, DistributionInfo.RATE_APP_URL) },
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Share,
                title = "Share KeepBill",
                subtitle = "Recommend an offline receipt & warranty vault",
                onClick = { shareKeepBillApp(context) },
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Feedback,
                title = "Send Feedback",
                subtitle = "Report a bug or suggest a feature",
                onClick = { sendFeedbackEmail(context) },
            )
            HorizontalDivider()
            val versionSub =
                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • " +
                    DistributionInfo.CHANNEL
            SettingsLinkRow(
                icon = Icons.Outlined.Shield,
                title = "Open-Source Licenses",
                subtitle = versionSub,
                onClick = onOpenLicenses,
            )
        }
    }
}

@Composable
private fun DeveloperPreviewSection(
    tier: AppTier,
    entitlementSource: String,
    hapticsEnabled: Boolean,
    onSwitchTier: (AppTier) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Developer & Preview Options",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse developer options" else "Expand developer options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Test Free and Pro capabilities locally without billing ($entitlementSource).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = tier == AppTier.FREE,
                            onClick = {
                                haptics.tickIfEnabled(hapticsEnabled)
                                onSwitchTier(AppTier.FREE)
                            },
                            label = { Text("Free Tier", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = tier == AppTier.PRO,
                            onClick = {
                                haptics.tickIfEnabled(hapticsEnabled)
                                onSwitchTier(AppTier.PRO)
                            },
                            label = { Text("Pro Preview", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onSwitchTier(if (tier == AppTier.PRO) AppTier.FREE else AppTier.PRO)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            if (tier == AppTier.PRO) "Reset to Free Tier" else "Activate Pro Preview",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun shareKeepBillApp(context: Context) {
    val shareText =
        "Track receipts, appliance serials, and warranty return deadlines offline with KeepBill Vault: " +
            DistributionInfo.RATE_APP_URL
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    val chooser =
        Intent.createChooser(intent, "Share KeepBill Vault").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        // Safe no-op if no share handler exists.
    }
}

private fun sendFeedbackEmail(context: Context) {
    val mailto =
        "mailto:${DistributionInfo.FEEDBACK_EMAIL}" +
            "?subject=${Uri.encode("KeepBill Vault v${BuildConfig.VERSION_NAME} Feedback")}"
    val intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Safe no-op if device has no email client installed.
    }
}
