package io.appfactory.keepbill.ui.screens.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.BuildConfig
import io.appfactory.keepbill.R
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.BillingPlanOption
import io.appfactory.keepbill.platform.BillingProductOffer
import io.appfactory.keepbill.platform.DistributionInfo
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.BadgePill
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.screens.vault.PolicyDocumentType
import io.appfactory.keepbill.ui.theme.AmberReturnInk
import io.appfactory.keepbill.ui.theme.TabularMonoStyle

@Composable
fun SubscriptionScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val selectedPlan = state.selectedBillingPlan

    Surface(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SubscriptionTopBar(onBack = { onAction(KeepBillAction.SetShowProSheet(false)) })
            Column(
                modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PlanStatusHeroCard(tier = state.tier, isBillingLive = state.isBillingLive)
                FeatureComparisonCard()
                PlanPricingGrid(
                    selectedPlan = selectedPlan,
                    offers = state.billingCatalog.offers,
                    onSelect = { onAction(KeepBillAction.SelectBillingPlan(it)) },
                )
                SubscriptionActionButtons(
                    state = state,
                    selectedPlan = selectedPlan,
                    context = context,
                    onAction = onAction,
                )
                SubscriptionLegalLinks(
                    onOpenPrivacy = { onAction(KeepBillAction.OpenPolicyDocument(PolicyDocumentType.PRIVACY_POLICY)) },
                    onOpenTerms = { onAction(KeepBillAction.OpenPolicyDocument(PolicyDocumentType.TERMS_OF_SERVICE)) },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("subscription_back_button"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Text(
            text = stringResource(R.string.sub_top_title),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlanStatusHeroCard(
    tier: AppTier,
    isBillingLive: Boolean,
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text =
                        stringResource(
                            if (tier == AppTier.PRO) R.string.sub_hero_pro_title else R.string.sub_hero_free_title,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BadgePill(
                    text = stringResource(if (tier == AppTier.PRO) R.string.sub_badge_pro else R.string.sub_badge_free),
                    bg =
                    if (tier == AppTier.PRO) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    fg =
                    if (tier == AppTier.PRO) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    mono = true,
                )
            }
            val descRes =
                when {
                    tier == AppTier.PRO -> R.string.sub_desc_pro
                    isBillingLive -> R.string.sub_desc_live
                    else -> R.string.sub_desc_preview
                }
            Text(
                text = stringResource(descRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeatureComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.sub_compare_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.sub_compare_free_header), style = MaterialTheme.typography.labelSmall)
            ComparisonBullet(text = stringResource(R.string.sub_compare_free_1), isPro = false)
            ComparisonBullet(text = stringResource(R.string.sub_compare_free_2), isPro = false)
            ComparisonBullet(text = stringResource(R.string.sub_compare_free_3), isPro = false)
            ComparisonBullet(text = stringResource(R.string.sub_compare_free_4), isPro = false)
            ComparisonBullet(text = stringResource(R.string.sub_compare_free_5), isPro = false)
            HorizontalDivider()
            Text(stringResource(R.string.sub_compare_pro_header), style = MaterialTheme.typography.labelSmall)
            ComparisonBullet(text = stringResource(R.string.sub_compare_pro_1), isPro = true)
            ComparisonBullet(text = stringResource(R.string.sub_compare_pro_2), isPro = true)
            ComparisonBullet(text = stringResource(R.string.sub_compare_pro_3), isPro = true)
            ComparisonBullet(text = stringResource(R.string.sub_compare_pro_4), isPro = true)
            ComparisonBullet(text = stringResource(R.string.sub_compare_pro_5), isPro = true)
        }
    }
}

@Composable
private fun ComparisonBullet(
    text: String,
    isPro: Boolean,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val proTint = if (isDark) MaterialTheme.colorScheme.tertiary else AmberReturnInk
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (isPro) Icons.Outlined.AutoAwesome else Icons.Outlined.Shield,
            contentDescription = null,
            tint = if (isPro) proTint else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PlanPricingGrid(
    selectedPlan: BillingPlanOption,
    offers: Map<BillingPlanOption, BillingProductOffer>,
    onSelect: (BillingPlanOption) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.sub_plan_options_title), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { option ->
            val selected = selectedPlan == option
            val offer = offers[option]
            val priceText = offer?.formattedPrice ?: option.fallbackPrice
            val subtitleText =
                if (offer?.hasIntroOffer == true) {
                    stringResource(
                        R.string.plan_intro_then_cycle,
                        offer.introFormattedPrice.orEmpty(),
                        formatOfferCyclePrice(option, offer.formattedPrice),
                    )
                } else {
                    stringResource(option.cadenceRes)
                }
            val borderColor =
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Surface(
                shape = MaterialTheme.shapes.medium,
                color =
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .border(if (selected) 2.dp else 1.dp, borderColor, MaterialTheme.shapes.medium)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .testTag(option.tag),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(option.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            option.badgeRes?.let { badgeRes ->
                                BadgePill(
                                    text = stringResource(badgeRes),
                                    bg = MaterialTheme.colorScheme.tertiaryContainer,
                                    fg = MaterialTheme.colorScheme.onTertiaryContainer,
                                    mono = true,
                                )
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = priceText,
                        style = TabularMonoStyle.copy(
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionActionButtons(
    state: KeepBillUiState,
    selectedPlan: BillingPlanOption,
    context: Context,
    onAction: (KeepBillAction) -> Unit,
) {
    val isPro = state.tier == AppTier.PRO
    val selectedOffer = state.billingCatalog.offers[selectedPlan]
    val priceLabel = selectedOffer?.formattedPrice ?: selectedPlan.fallbackPrice
    val activity = context.findActivity()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (BuildConfig.DEBUG || DistributionInfo.IS_FOSS || state.isBillingLive) {
            if (!isPro) {
                val planTitle = stringResource(selectedPlan.titleRes)
                val ctaText =
                    when {
                        state.isBillingLive && selectedOffer?.hasIntroOffer == true ->
                            stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
                        state.isBillingLive -> stringResource(R.string.sub_cta_upgrade, planTitle, priceLabel)
                        else -> stringResource(R.string.sub_cta_unlock_preview, planTitle)
                    }
                Button(
                    onClick = { onAction(KeepBillAction.PurchasePlan(selectedPlan, activity)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscription_upgrade_button"),
                ) {
                    Icon(imageVector = Icons.Outlined.Verified, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ctaText,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else if (!state.isBillingLive) {
                OutlinedButton(
                    onClick = { onAction(KeepBillAction.SetPreviewTier(AppTier.FREE)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscription_downgrade_button"),
                ) {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sub_cta_switch_free),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        PlanDisclosureNotice(
            isPro = isPro,
            isBillingLive = state.isBillingLive,
            hasPendingPurchase = state.billingCatalog.hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
        )
        if (!DistributionInfo.IS_FOSS) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onAction(KeepBillAction.RestorePurchases) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_purchases_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sub_restore_purchases),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val manageUrl = DistributionInfo.MANAGE_SUBSCRIPTION_URL
                if (!manageUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, manageUrl) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("manage_subscription_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.sub_manage_plan),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_pending_notice"),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: selectedPlan.fallbackPrice
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    }
}

@Composable
private fun formatOfferCyclePrice(
    plan: BillingPlanOption,
    formattedPrice: String,
): String = when (plan) {
    BillingPlanOption.MONTHLY -> formattedPrice + stringResource(R.string.cycle_short_monthly)
    BillingPlanOption.YEARLY -> formattedPrice + stringResource(R.string.cycle_short_yearly)
    BillingPlanOption.LIFETIME -> formattedPrice
}

@Composable
private fun SubscriptionLegalLinks(
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp).testTag("sub_terms_button")) {
            Text(stringResource(R.string.settings_terms_title), maxLines = 2, textAlign = TextAlign.Center)
        }
        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp).testTag("sub_privacy_button")) {
            Text(stringResource(R.string.settings_privacy_policy_title), maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun openExternalUrl(
    context: Context,
    url: String,
) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Safe no-op on devices without a browser or Play Store client.
    }
}
