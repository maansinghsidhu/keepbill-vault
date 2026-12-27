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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.R
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.DistributionInfo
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
                        text = stringResource(R.string.settings_sub_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BadgePill(
                    text =
                    stringResource(
                        if (tier == AppTier.PRO) R.string.settings_sub_badge_pro else R.string.settings_sub_badge_free,
                    ),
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
                stringResource(
                    if (tier == AppTier.PRO) R.string.settings_sub_desc_pro else R.string.settings_sub_desc_free,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onManagePlan, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_sub_manage_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        stringResource(
                            if (DistributionInfo.IS_FOSS) {
                                R.string.settings_account_title_foss
                            } else {
                                R.string.settings_account_title_play
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val badgeRes =
                    when {
                        DistributionInfo.IS_FOSS -> R.string.settings_account_badge_offline
                        state.accountState is AccountState.SignedIn -> R.string.settings_account_badge_sync_ready
                        else -> R.string.settings_account_badge_optional
                    }
                BadgePill(text = stringResource(badgeRes), mono = true)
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
        stringResource(
            if (DistributionInfo.IS_FOSS) {
                R.string.settings_account_sub_foss
            } else {
                R.string.settings_account_sub_play
            },
        )
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (DistributionInfo.IS_FOSS) {
        Button(onClick = onEnableFossProfile, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                stringResource(R.string.settings_account_btn_foss),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                stringResource(R.string.settings_account_btn_play),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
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
            text = stringResource(R.string.settings_account_last_sync, formatted, lastSyncTarget.orEmpty()),
            style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.secondary,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSyncNow, modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text =
                stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.settings_account_btn_save_snapshot
                    } else {
                        R.string.settings_account_btn_sync_now
                    },
                ),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = onRequestSignOut, modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)) {
            Text(
                stringResource(R.string.settings_account_btn_logout),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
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
            Text(
                stringResource(R.string.settings_account_btn_delete),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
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
