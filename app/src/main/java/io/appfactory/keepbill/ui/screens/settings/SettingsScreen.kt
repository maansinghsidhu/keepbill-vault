package io.appfactory.keepbill.ui.screens.settings

import android.app.Activity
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.DistributionInfo
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.BadgePill
import io.appfactory.keepbill.ui.components.tickIfEnabled
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.theme.TabularMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = state.settings.hapticFeedbackEnabled

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Vault Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Distribution: ${DistributionInfo.CHANNEL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            EntitlementSwitcherCard(
                tier = state.tier,
                isBillingLive = state.isBillingLive,
                onSwitch = { nextTier ->
                    haptics.tickIfEnabled(hapticsEnabled)
                    onAction(KeepBillAction.SetPreviewTier(nextTier))
                },
                onOpenDetails = { onAction(KeepBillAction.SetShowProSheet(true)) },
            )
        }
        item {
            OptionalAccountSyncCard(
                state = state,
                onSignIn = { onAction(KeepBillAction.SignIn(activity)) },
                onSignOut = { onAction(KeepBillAction.SignOut) },
                onSyncNow = { onAction(KeepBillAction.SyncVaultSnapshot) },
            )
        }
        item { AppearanceAndPrefsCard(state = state, onAction = onAction) }
        item { PrivacyAndBuildCard(state = state) }
    }
}

@Composable
private fun EntitlementSwitcherCard(
    tier: AppTier,
    isBillingLive: Boolean,
    onSwitch: (AppTier) -> Unit,
    onOpenDetails: () -> Unit,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Text("Free <-> Pro Preview", style = MaterialTheme.typography.titleMedium)
                }
                BadgePill(
                    text = if (tier == AppTier.PRO) "PRO UNLOCKED" else "FREE TIER",
                    bg =
                    if (tier == AppTier.PRO) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    fg =
                    if (tier == AppTier.PRO) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    mono = true,
                )
            }
            Text(
                text =
                if (isBillingLive) {
                    "Google Play Billing active."
                } else {
                    "Pre-launch preview mode (BILLING_ENABLED = false). Toggle freely between Free and Pro."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tier == AppTier.FREE,
                    onClick = { onSwitch(AppTier.FREE) },
                    label = { Text("Free Tier") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = tier == AppTier.PRO,
                    onClick = { onSwitch(AppTier.PRO) },
                    label = { Text("Pro Preview") },
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedButton(onClick = onOpenDetails, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Compare Free vs Pro Features")
            }
        }
    }
}

@Composable
private fun OptionalAccountSyncCard(
    state: KeepBillUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Optional Account & Vault Sync", style = MaterialTheme.typography.titleMedium)
                }
                BadgePill(text = if (DistributionInfo.IS_FOSS) "FOSS OFFLINE" else "PLAY AUTH", mono = true)
            }
            val accountSubtitle =
                if (DistributionInfo.IS_FOSS) {
                    "Zero Play Services or trackers. Optionally create a local profile and save offline snapshots."
                } else {
                    "Optional Google Sign-In via Credential Manager + Firebase Auth. Core vault works 100% offline."
                }
            Text(
                text = accountSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (val acc = state.accountState) {
                is AccountState.SignedOut ->
                    SignedOutAccountButton(isFirebaseConfigured = state.isFirebaseConfigured, onSignIn = onSignIn)
                is AccountState.SignedIn ->
                    SignedInAccountPanel(account = acc, onSyncNow = onSyncNow, onSignOut = onSignOut)
            }

            state.lastSyncAtMs?.let { syncTime ->
                val formatted = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(syncTime))
                Text(
                    text = "Last sync: $formatted (${state.lastSyncTarget.orEmpty()})",
                    style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun SignedOutAccountButton(
    isFirebaseConfigured: Boolean,
    onSignIn: () -> Unit,
) {
    val label =
        when {
            DistributionInfo.IS_FOSS -> "Enable Local FOSS Profile"
            isFirebaseConfigured -> "Sign In With Google"
            else -> "Sign In (Google OAuth Preview)"
        }
    Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label)
    }
}

@Composable
private fun SignedInAccountPanel(
    account: AccountState.SignedIn,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(account.displayName, style = MaterialTheme.typography.titleSmall)
            Text(
                "${account.email} • ${account.provider}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSyncNow, modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sync Snapshot")
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)) {
            Text("Sign Out")
        }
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
            Text("Theme, Currency & Alerts", style = MaterialTheme.typography.titleMedium)
            Text("Appearance", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.themeMode == mode,
                        onClick = {
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.SetThemeMode(mode))
                        },
                        label = { Text(mode.label) },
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
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MoneyFormatter.supportedCurrencies().forEach { code ->
                    FilterChip(
                        selected = s.defaultCurrency == code,
                        onClick = {
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.SetDefaultCurrency(code))
                        },
                        label = { Text(code) },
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
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun PrivacyAndBuildCard(state: KeepBillUiState) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Privacy & Engine Integrity", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text =
                if (DistributionInfo.IS_FOSS) {
                    "FOSS build: zero internet permission, zero trackers, zero proprietary SDKs. All OCR, " +
                        "thermal enhancement, semantic search, and PDF generation run 100% locally."
                } else {
                    "Play build: offline-first local Room vault with bundled ML Kit Text v2 & optional " +
                        "Google OAuth/Firebase sync (${state.remoteConfig.sourceLabel})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
