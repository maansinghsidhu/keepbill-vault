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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultRadarSummary
import io.appfactory.keepbill.domain.model.WarrantyTimelineSummary
import io.appfactory.keepbill.platform.AppTier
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

    Surface(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${timeline.urgency.label}: ${timeline.primaryStatusLabel}"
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
                    text = timeline.urgency.glyph,
                    style = tabularMono(MaterialTheme.typography.labelSmall),
                    color = palette.inkText,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Text(
                    text = timeline.primaryStatusLabel,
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
                text = "PROTECTED VAULT VALUE",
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
                text = "${radar.totalItems} FILED",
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
            label = "Returns Open",
            value = "${radar.openReturnsCount}",
            accent = amberText,
            modifier = Modifier.weight(1f),
        )
        RadarMiniChip(
            label = "Due <=30d",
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
            label = "Deductible",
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
                    Text("Thermal-Ink Contrast Filter", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showEnhanced,
                        onClick = { onToggleEnhanced(false) },
                        label = { Text("Original") },
                    )
                    FilterChip(
                        selected = showEnhanced,
                        onClick = { onToggleEnhanced(true) },
                        label = { Text("Enhanced") },
                    )
                }
            }
            Crossfade(targetState = showEnhanced, label = "thermalCrossfade") { useEnhanced ->
                val bmp = if (useEnhanced) enhancedBitmap ?: originalBitmap else originalBitmap ?: enhancedBitmap
                if (bmp != null) {
                    val desc =
                        if (useEnhanced) "Thermal-ink enhanced receipt preview" else "Original receipt photo preview"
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
        BadgePill(text = item.category.displayName)
        if (item.modelNumber.isNotBlank()) BadgePill(text = "M/N ${item.modelNumber}", mono = true)
        if (item.serialNumber.isNotBlank()) BadgePill(text = "S/N ${item.serialNumber}", mono = true)
        if (item.isTaxDeductible) {
            BadgePill(
                text = "TAX DEDUCTIBLE",
                bg = MaterialTheme.colorScheme.tertiaryContainer,
                fg = MaterialTheme.colorScheme.onTertiaryContainer,
                mono = true,
            )
        }
        if (item.claimStatus != ClaimStatus.NONE) {
            BadgePill(
                text = item.claimStatus.label.uppercase(),
                bg = MaterialTheme.colorScheme.primaryContainer,
                fg = MaterialTheme.colorScheme.onPrimaryContainer,
                mono = true,
            )
        }
        matchReasons.forEach { reason ->
            BadgePill(
                text = "AI match: $reason",
                bg = MaterialTheme.colorScheme.secondaryContainer,
                fg = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun BadgePill(
    text: String,
    bg: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    fg: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    mono: Boolean = false,
) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPreviewSheet(
    currentTier: AppTier,
    isBillingLive: Boolean,
    onToggleTier: (AppTier) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text("KeepBill Pro — On-Device Vision & AI", style = MaterialTheme.typography.headlineSmall)
            }
            val desc =
                if (isBillingLive) {
                    "Unlock local AI receipt & serial parsing, semantic vault search, and tax bundles."
                } else {
                    "Billing is disabled during pre-launch preview — switch Free <-> Pro freely anytime."
                }
            Text(
                text = desc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            ProFeatureBullet("Structured Receipt & Serial-Plate OCR Parser + Multi-Item Splitter")
            ProFeatureBullet("On-Device Semantic Vault Search (find 'kitchen appliance' or 'winter tires')")
            ProFeatureBullet("Batch Shoebox Scanner & Year-End Deductible Tax CSV/PDF Export")

            val targetTier = if (currentTier == AppTier.PRO) AppTier.FREE else AppTier.PRO
            Button(
                onClick = {
                    onToggleTier(targetTier)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Verified, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (currentTier == AppTier.PRO) {
                        "Switch Back to Free Tier"
                    } else {
                        "Enable Pro Preview (Free Until Play Launch)"
                    },
                )
            }
        }
    }
}

@Composable
private fun ProFeatureBullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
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
            Text("Your Archival Vault Is Empty", style = MaterialTheme.typography.headlineSmall)
            Text(
                text =
                "Snap thermal receipts, appliance serial plates, or email PDFs. " +
                    "Unlimited offline items with automatic return & warranty alerts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onQuickSnap, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Snap First Receipt")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onLoadSample, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Inventory2, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Try Sample")
                }
                OutlinedButton(onClick = onImportDocument, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import PDF")
                }
            }
        }
    }
}
