package io.appfactory.keepbill.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultRadarSummary
import io.appfactory.keepbill.domain.model.WarrantyTimelineSummary
import io.appfactory.keepbill.ui.theme.AmberReturnInk
import io.appfactory.keepbill.ui.theme.tabularMono

fun HapticFeedback.tickIfEnabled(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

fun HapticFeedback.stampIfEnabled(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun ArchivalPerforatedRule(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
        val y = size.height / 2f
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }
}

data class UrgencyPalette(
    val barFill: Color,
    val inkText: Color,
    val container: Color,
)

@Composable
fun urgencyPalette(urgency: DeadlineUrgency): UrgencyPalette {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val amberInk = if (isDark) MaterialTheme.colorScheme.tertiary else AmberReturnInk
    return when (urgency) {
        DeadlineUrgency.RETURN_OPEN ->
            UrgencyPalette(MaterialTheme.colorScheme.tertiary, amberInk, MaterialTheme.colorScheme.tertiaryContainer)
        DeadlineUrgency.URGENT_7D ->
            UrgencyPalette(
                MaterialTheme.colorScheme.error,
                MaterialTheme.colorScheme.onErrorContainer,
                MaterialTheme.colorScheme.errorContainer,
            )
        DeadlineUrgency.EXPIRING_30D ->
            UrgencyPalette(MaterialTheme.colorScheme.tertiary, amberInk, MaterialTheme.colorScheme.tertiaryContainer)
        DeadlineUrgency.PROTECTED ->
            UrgencyPalette(
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.onSecondaryContainer,
                MaterialTheme.colorScheme.secondaryContainer,
            )
        DeadlineUrgency.EXPIRED ->
            UrgencyPalette(
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.surfaceContainerHigh,
            )
    }
}

@Composable
fun localizedPrimaryStatusLabel(timeline: WarrantyTimelineSummary): String {
    val daysToReturn = timeline.daysUntilReturn
    val daysToWarranty = timeline.daysUntilWarrantyExpiry
    return when {
        daysToReturn != null && daysToReturn in 0L..7L ->
            stringResource(R.string.status_return_ends_in_days, daysToReturn)
        daysToReturn != null && daysToReturn > 7 ->
            stringResource(R.string.status_return_open_days_left, daysToReturn)
        daysToWarranty != null && daysToWarranty < 0 ->
            stringResource(R.string.status_warranty_ended_days_ago, -daysToWarranty)
        daysToWarranty == 0L ->
            stringResource(R.string.status_warranty_expires_today)
        daysToWarranty != null && daysToWarranty in 1L..30L ->
            stringResource(R.string.status_warranty_ends_in_days, daysToWarranty)
        daysToWarranty != null ->
            stringResource(R.string.status_warranty_days_left, daysToWarranty)
        else ->
            stringResource(R.string.status_archived_receipt)
    }
}

@Composable
fun localizedSecondaryStatusLabel(
    item: VaultItem,
    timeline: WarrantyTimelineSummary,
): String {
    val daysToReturn = timeline.daysUntilReturn
    val daysToWarranty = timeline.daysUntilWarrantyExpiry
    return when {
        daysToWarranty != null && daysToReturn != null && daysToReturn >= 0 ->
            stringResource(
                R.string.status_secondary_warranty,
                WarrantyDeadlineCalculator.formatEpochDay(item.warrantyExpiryEpochDay!!),
            )
        daysToReturn != null && daysToReturn < 0 ->
            stringResource(
                R.string.status_secondary_return_closed,
                WarrantyDeadlineCalculator.formatEpochDay(item.returnDeadlineEpochDay!!),
            )
        item.warrantyExpiryEpochDay != null ->
            stringResource(
                R.string.status_secondary_expires,
                WarrantyDeadlineCalculator.formatEpochDay(item.warrantyExpiryEpochDay),
            )
        else ->
            stringResource(
                R.string.status_secondary_purchased,
                WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay),
            )
    }
}

@Composable
fun WarrantyCountdownPill(
    timeline: WarrantyTimelineSummary,
    modifier: Modifier = Modifier,
) {
    val palette = urgencyPalette(timeline.urgency)
    val animatedBar by animateColorAsState(targetValue = palette.barFill, label = "urgencyBar")
    val targetFraction =
        when (timeline.urgency) {
            DeadlineUrgency.RETURN_OPEN -> timeline.returnFractionRemaining
            else -> timeline.warrantyFractionRemaining
        }.coerceIn(0.04f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (timeline.urgency == DeadlineUrgency.EXPIRED) 0f else targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "countdownFraction",
    )
    val urgencyLabel = stringResource(timeline.urgency.labelRes)
    val primaryLabel = localizedPrimaryStatusLabel(timeline)
    val pillCd = stringResource(R.string.urgency_pill_cd, urgencyLabel, primaryLabel)

    Surface(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = pillCd
            },
        shape = MaterialTheme.shapes.small,
        color = palette.container.copy(alpha = 0.78f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(timeline.urgency.glyphRes),
                    style = tabularMono(MaterialTheme.typography.labelSmall),
                    color = palette.inkText,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Text(
                    text = primaryLabel,
                    style = tabularMono(MaterialTheme.typography.labelSmall),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            CountdownTrackCanvas(animatedFraction = animatedFraction, animatedAccent = animatedBar)
        }
    }
}

@Composable
private fun CountdownTrackCanvas(
    animatedFraction: Float,
    animatedAccent: Color,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val tickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    Canvas(modifier = Modifier.fillMaxWidth().height(7.dp)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        if (animatedFraction > 0f) {
            drawRoundRect(
                color = animatedAccent,
                size = Size(width = size.width * animatedFraction, height = size.height),
                cornerRadius = radius,
            )
        }
        for (tick in listOf(0.25f, 0.5f, 0.75f)) {
            val x = size.width * tick
            drawLine(color = tickColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1.5f)
        }
    }
}

@Composable
fun RadarSummaryBanner(
    radar: VaultRadarSummary,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier =
            Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .padding(14.dp),
        ) {
            RadarHeaderRow(radar = radar)
            Spacer(modifier = Modifier.height(10.dp))
            ArchivalPerforatedRule()
            Spacer(modifier = Modifier.height(8.dp))
            RadarMetricsRow(radar = radar)
        }
    }
}

@Composable
private fun RadarHeaderRow(radar: VaultRadarSummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.radar_protected_vault_value),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = MoneyFormatter.formatMinor(radar.protectedTotalMinor, radar.currencyCode),
                style = tabularMono(MaterialTheme.typography.headlineSmall).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                text = stringResource(R.string.radar_filed_count, radar.totalItems),
                style = tabularMono(MaterialTheme.typography.labelSmall),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun RadarMetricsRow(radar: VaultRadarSummary) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val amberText = if (isDark) MaterialTheme.colorScheme.tertiary else AmberReturnInk
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RadarMiniChip(
            label = stringResource(R.string.radar_returns_open),
            value = "${radar.openReturnsCount}",
            accent = amberText,
            modifier = Modifier.weight(1f),
        )
        RadarMiniChip(
            label = stringResource(R.string.radar_due_30d),
            value = "${radar.urgent7dCount + radar.expiring30dCount}",
            accent =
            if (radar.urgent7dCount > 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.secondary
            },
            modifier = Modifier.weight(1f),
        )
        RadarMiniChip(
            label = stringResource(R.string.radar_deductible),
            value = MoneyFormatter.formatMinor(radar.deductibleTotalMinor, radar.currencyCode),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1.25f),
        )
    }
}

@Composable
private fun RadarMiniChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = tabularMono(MaterialTheme.typography.labelLarge),
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThermalInkComparisonCard(
    originalBitmap: Bitmap?,
    enhancedBitmap: Bitmap?,
    showEnhanced: Boolean,
    onToggleEnhanced: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Contrast, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.thermal_filter_title), style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showEnhanced,
                        onClick = { onToggleEnhanced(false) },
                        label = { Text(stringResource(R.string.thermal_original)) },
                    )
                    FilterChip(
                        selected = showEnhanced,
                        onClick = { onToggleEnhanced(true) },
                        label = { Text(stringResource(R.string.thermal_enhanced)) },
                    )
                }
            }
            Crossfade(targetState = showEnhanced, label = "thermalCrossfade") { useEnhanced ->
                val bmp = if (useEnhanced) enhancedBitmap ?: originalBitmap else originalBitmap ?: enhancedBitmap
                if (bmp != null) {
                    val desc =
                        stringResource(
                            if (useEnhanced) R.string.thermal_cd_enhanced else R.string.thermal_cd_original,
                        )
                    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    Box(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 240.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = desc,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
                        )
                        Canvas(modifier = Modifier.matchParentSize()) {
                            for (frac in listOf(0.33f, 0.66f)) {
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, size.height * frac),
                                    end = Offset(size.width, size.height * frac),
                                    strokeWidth = 1f,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultProofCard(
    item: VaultItem,
    timeline: WarrantyTimelineSummary,
    isSelected: Boolean,
    matchReasons: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Card(
        modifier =
        modifier
            .fillMaxWidth()
            .border(if (isSelected) 2.dp else 1.dp, borderColor, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            VaultProofHeader(item = item)
            Spacer(modifier = Modifier.height(10.dp))
            WarrantyCountdownPill(timeline = timeline)
            Spacer(modifier = Modifier.height(8.dp))
            VaultProofBadges(item = item, matchReasons = matchReasons)
        }
    }
}

@Composable
private fun VaultProofHeader(item: VaultItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = item.merchant.uppercase(),
                style = tabularMono(MaterialTheme.typography.labelSmall),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = MoneyFormatter.formatMinor(item.totalMinor, item.currencyCode),
                style = tabularMono(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay),
                style = tabularMono(MaterialTheme.typography.labelSmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultProofBadges(
    item: VaultItem,
    matchReasons: List<String>,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BadgePill(text = stringResource(item.category.displayNameRes))
        if (item.modelNumber.isNotBlank()) {
            val modelCd = stringResource(R.string.cd_model_number, item.modelNumber)
            BadgePill(
                text = stringResource(R.string.badge_model_number, item.modelNumber),
                mono = true,
                modifier = Modifier.semantics { contentDescription = modelCd },
            )
        }
        if (item.serialNumber.isNotBlank()) {
            val serialCd = stringResource(R.string.cd_serial_number, item.serialNumber)
            BadgePill(
                text = stringResource(R.string.badge_serial_number, item.serialNumber),
                mono = true,
                modifier = Modifier.semantics { contentDescription = serialCd },
            )
        }
        if (item.isTaxDeductible) {
            BadgePill(
                text = stringResource(R.string.badge_tax_deductible),
                bg = MaterialTheme.colorScheme.tertiaryContainer,
                fg = MaterialTheme.colorScheme.onTertiaryContainer,
                mono = true,
            )
        }
        if (item.claimStatus != ClaimStatus.NONE) {
            BadgePill(
                text = stringResource(item.claimStatus.labelRes).uppercase(),
                bg = MaterialTheme.colorScheme.primaryContainer,
                fg = MaterialTheme.colorScheme.onPrimaryContainer,
                mono = true,
            )
        }
        matchReasons.forEach { reason ->
            BadgePill(
                text = stringResource(R.string.badge_ai_match, reason),
                bg = MaterialTheme.colorScheme.secondaryContainer,
                fg = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun BadgePill(
    text: String,
    modifier: Modifier = Modifier,
    bg: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    fg: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    mono: Boolean = false,
) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg, modifier = modifier) {
        val style = if (mono) tabularMono(MaterialTheme.typography.labelSmall) else MaterialTheme.typography.labelSmall
        Text(
            text = text,
            style = style,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun VaultEmptyStateCard(
    onQuickSnap: () -> Unit,
    onLoadSample: () -> Unit,
    onImportDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier =
            Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(stringResource(R.string.empty_vault_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.empty_vault_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onQuickSnap, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.empty_vault_snap_first), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            EmptyVaultSecondaryActions(
                onLoadSample = onLoadSample,
                onImportDocument = onImportDocument,
            )
        }
    }
}

@Composable
private fun EmptyVaultSecondaryActions(
    onLoadSample: () -> Unit,
    onImportDocument: () -> Unit,
) {
    val compactPad = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onLoadSample,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.empty_vault_try_sample),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onImportDocument,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.empty_vault_import_pdf),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
