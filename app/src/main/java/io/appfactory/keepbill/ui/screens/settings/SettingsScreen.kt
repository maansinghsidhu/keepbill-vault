package io.appfactory.keepbill.ui.screens.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.BuildConfig
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.platform.AppLocaleManager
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
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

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
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = stringResource(R.string.settings_subtitle),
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
        item { LanguageSectionCard(onOpenLanguagePicker = { showLanguageDialog = true }) }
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
        ClearExportCacheDialog(
            onConfirm = {
                showClearCacheConfirm = false
                onAction(KeepBillAction.ClearExportCache)
            },
            onDismiss = { showClearCacheConfirm = false },
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = { showLanguageDialog = false })
    }
}

@Composable
private fun ClearExportCacheDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_clear_cache_title)) },
        text = {
            Text(stringResource(R.string.settings_clear_cache_body))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.settings_clear_cache_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun LanguageSectionCard(
    onOpenLanguagePicker: () -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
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
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = s.themeMode == mode,
                        onClick = {
                            haptics.tickIfEnabled(hapticsEnabled)
                            onAction(KeepBillAction.SetThemeMode(mode))
                        },
                        label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            ToggleRow(stringResource(R.string.settings_dynamic_color), s.dynamicColor, hapticsEnabled) {
                onAction(KeepBillAction.SetDynamicColor(it))
            }
            ToggleRow(stringResource(R.string.settings_alerts_30d), s.alerts30dEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetAlerts30d(it))
            }
            ToggleRow(stringResource(R.string.settings_alerts_7d), s.alerts7dEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetAlerts7d(it))
            }
            ToggleRow(stringResource(R.string.settings_haptics), s.hapticFeedbackEnabled, hapticsEnabled) {
                onAction(KeepBillAction.SetHapticFeedback(it))
            }
            Text(stringResource(R.string.settings_currency_label), style = MaterialTheme.typography.labelLarge)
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
                text = stringResource(R.string.settings_data_privacy_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsLinkRow(
                icon = Icons.Outlined.Archive,
                title = stringResource(R.string.settings_export_restore_title),
                subtitle = stringResource(R.string.settings_export_restore_sub),
                onClick = onOpenBackups,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.CleaningServices,
                title = stringResource(R.string.settings_clear_cache_row_title, cacheFormatted),
                subtitle = stringResource(R.string.settings_clear_cache_row_sub),
                onClick = onRequestClearCache,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Policy,
                title = stringResource(R.string.settings_privacy_policy_title),
                subtitle =
                stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.settings_privacy_foss_sub
                    } else {
                        R.string.settings_privacy_play_sub
                    },
                ),
                onClick = onOpenPrivacy,
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.settings_terms_title),
                subtitle = stringResource(R.string.settings_terms_sub),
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
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsLinkRow(
                icon = Icons.Outlined.StarOutline,
                title = stringResource(R.string.settings_rate_title),
                subtitle = stringResource(R.string.settings_rate_sub),
                onClick = { openExternalUrl(context, DistributionInfo.RATE_APP_URL) },
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_sub),
                onClick = { shareKeepBillApp(context) },
            )
            HorizontalDivider()
            SettingsLinkRow(
                icon = Icons.Outlined.Feedback,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_sub),
                onClick = { sendFeedbackEmail(context) },
            )
            HorizontalDivider()
            val versionSub =
                stringResource(
                    R.string.settings_version_sub,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                    DistributionInfo.CHANNEL,
                )
            SettingsLinkRow(
                icon = Icons.Outlined.Shield,
                title = stringResource(R.string.settings_licenses_title),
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
    if (!BuildConfig.DEBUG) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { expanded = !expanded },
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
                        text = stringResource(R.string.settings_dev_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.settings_dev_cd_collapse else R.string.settings_dev_cd_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                DeveloperPreviewContent(
                    tier = tier,
                    entitlementSource = entitlementSource,
                    hapticsEnabled = hapticsEnabled,
                    onSwitchTier = onSwitchTier,
                )
            }
        }
    }
}

@Composable
private fun DeveloperPreviewContent(
    tier: AppTier,
    entitlementSource: String,
    hapticsEnabled: Boolean,
    onSwitchTier: (AppTier) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_dev_desc, entitlementSource),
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
                label = {
                    Text(
                        stringResource(R.string.settings_dev_free_chip),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = tier == AppTier.PRO,
                onClick = {
                    haptics.tickIfEnabled(hapticsEnabled)
                    onSwitchTier(AppTier.PRO)
                },
                label = {
                    Text(
                        stringResource(R.string.settings_dev_pro_chip),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(
            onClick = { onSwitchTier(if (tier == AppTier.PRO) AppTier.FREE else AppTier.PRO) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (tier == AppTier.PRO) R.string.settings_dev_reset_free else R.string.settings_dev_activate_pro,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun shareKeepBillApp(context: Context) {
    val shareText = context.getString(R.string.settings_share_app_text, DistributionInfo.RATE_APP_URL)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    val chooser =
        Intent.createChooser(intent, context.getString(R.string.settings_share_app_chooser)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        // Safe no-op if no share handler exists.
    }
}

private fun sendFeedbackEmail(context: Context) {
    val subject = context.getString(R.string.settings_feedback_subject, BuildConfig.VERSION_NAME)
    val mailto =
        "mailto:${DistributionInfo.FEEDBACK_EMAIL}" +
            "?subject=${Uri.encode(subject)}"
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
