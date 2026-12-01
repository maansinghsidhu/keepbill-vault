package io.appfactory.keepbill.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.DistributionInfo
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.BadgePill
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.theme.AmberReturnInk
import io.appfactory.keepbill.ui.theme.TabularMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SubscriptionSummaryCard(
    tier: AppTier,
    onManagePlan: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) MaterialTheme.colorScheme.tertiary else AmberReturnInk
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
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = accentTint)
                    Text(
                        text = "Subscription & Plan",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BadgePill(
                    text = if (tier == AppTier.PRO) "KEEPBILL PRO" else "FREE PLAN",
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
                if (tier == AppTier.PRO) {
                    "KeepBill Pro unlocked: structured receipt & serial parsing, semantic vault search, " +
                        "Batch Shoebox scanner, and year-end tax bundles."
                } else {
                    "Unlimited receipts, thermal enhancement, reminders, and Claim PDFs are free forever. " +
                        "Upgrade anytime for on-device vision parsing & tax bundles."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onManagePlan, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Manage Plan & Compare", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun AccountCloudSyncCard(
    state: KeepBillUiState,
    onOpenAuth: () -> Unit,
    onEnableFossProfile: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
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
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text =
                        if (DistributionInfo.IS_FOSS) "Local Profile & Snapshots" else "Account & Cloud Sync",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val badge =
                    when {
                        DistributionInfo.IS_FOSS -> "OFFLINE"
                        state.accountState is AccountState.SignedIn -> "SYNC READY"
                        else -> "OPTIONAL"
                    }
                BadgePill(text = badge, mono = true)
            }

            when (val acc = state.accountState) {
                is AccountState.SignedOut ->
                    SignedOutAccountSection(
                        onOpenAuth = onOpenAuth,
                        onEnableFossProfile = onEnableFossProfile,
                    )
                is AccountState.SignedIn ->
                    SignedInAccountSection(
                        account = acc,
                        lastSyncAtMs = state.lastSyncAtMs,
                        lastSyncTarget = state.lastSyncTarget,
                        onSyncNow = onSyncNow,
                        onRequestSignOut = onRequestSignOut,
                        onRequestDeleteAccount = onRequestDeleteAccount,
                    )
            }
        }
    }
}

@Composable
private fun SignedOutAccountSection(
    onOpenAuth: () -> Unit,
    onEnableFossProfile: () -> Unit,
) {
    val subtitle =
        if (DistributionInfo.IS_FOSS) {
            "Zero internet permission, zero trackers, and zero cloud accounts. " +
                "Enable a local profile to save offline snapshots inside this device."
        } else {
            "Back up your receipt & warranty ledger to your private cloud vault. " +
                "Signing in is completely optional — KeepBill always works offline first."
        }
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (DistributionInfo.IS_FOSS) {
        Button(onClick = onEnableFossProfile, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Enable Local FOSS Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SignedInAccountSection(
    account: AccountState.SignedIn,
    lastSyncAtMs: Long?,
    lastSyncTarget: String?,
    onSyncNow: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    SignedInIdentityHeader(account = account)

    lastSyncAtMs?.let { syncTime ->
        val formatted = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(syncTime))
        Text(
            text = "Last sync: $formatted (${lastSyncTarget.orEmpty()})",
            style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.secondary,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSyncNow, modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (DistributionInfo.IS_FOSS) "Save Snapshot" else "Sync Now",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = onRequestSignOut, modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)) {
            Text("Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    if (!DistributionInfo.IS_FOSS) {
        TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SignedInIdentityHeader(account: AccountState.SignedIn) {
    val initials =
        account.displayName
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { "KB" }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${account.email} • ${account.provider}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
