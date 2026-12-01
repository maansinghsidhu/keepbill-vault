package io.appfactory.keepbill.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.WarrantyTimelineSummary
import io.appfactory.keepbill.ui.theme.TabularMonoStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultDetailInspector(
    item: VaultItem,
    timeline: WarrantyTimelineSummary,
    receiptBitmap: Bitmap?,
    productBitmap: Bitmap?,
    onGenerateClaimPdf: (VaultItem) -> Unit,
    onAdvanceClaimStatus: (VaultItem, ClaimStatus) -> Unit,
    onDeleteItem: (VaultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailInspectorHeader(item = item, timeline = timeline)
        WarrantyCountdownPill(timeline = timeline)
        DetailMetadataCard(item = item)
        DetailLineItemsSection(item = item)
        DetailPhotosSection(receiptBitmap = receiptBitmap, productBitmap = productBitmap)

        Text(text = "Claim Progress", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ClaimStatus.entries.forEach { status ->
                FilterChip(
                    selected = item.claimStatus == status,
                    onClick = { onAdvanceClaimStatus(item, status) },
                    label = { Text(status.label) },
                )
            }
        }

        Button(
            onClick = { onGenerateClaimPdf(item) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Generate 1-Tap Claim Packet PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        OutlinedButton(
            onClick = { onDeleteItem(item) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                text = "Remove From Vault",
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailInspectorHeader(
    item: VaultItem,
    timeline: WarrantyTimelineSummary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.merchant.uppercase(),
                style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = timeline.secondaryStatusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = MoneyFormatter.formatMinor(item.totalMinor, item.currencyCode),
            style =
            TabularMonoStyle.copy(
                fontSize = MaterialTheme.typography.titleLarge.fontSize,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun DetailMetadataCard(item: VaultItem) {
    val purchaseDate = WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay)
    val returnDate = item.returnDeadlineEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) } ?: "None"
    val warrantyDate = item.warrantyExpiryEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) } ?: "None"
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DetailRow("Purchase Date", purchaseDate, mono = true)
            DetailRow("Return Deadline", returnDate, mono = true)
            DetailRow("Warranty Expiry", warrantyDate, mono = true)
            DetailRow("Model Number", item.modelNumber.ifBlank { "—" }, mono = true)
            DetailRow("Serial Number", item.serialNumber.ifBlank { "—" }, mono = true)
            DetailRow("SKU / Part", item.sku.ifBlank { "—" }, mono = true)
            DetailRow("Tax Included", MoneyFormatter.formatMinor(item.taxMinor, item.currencyCode), mono = true)
        }
    }
}

@Composable
private fun DetailLineItemsSection(item: VaultItem) {
    if (item.lineItems.isEmpty()) return
    Text(text = "Line Items (${item.lineItems.size})", style = MaterialTheme.typography.titleSmall)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item.lineItems.forEach { line ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${line.quantity}x ${line.name}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = MoneyFormatter.formatMinor(line.totalPriceMinor, item.currencyCode),
                    style = TabularMonoStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                )
            }
        }
    }
}

@Composable
private fun DetailPhotosSection(
    receiptBitmap: Bitmap?,
    productBitmap: Bitmap?,
) {
    if (receiptBitmap == null && productBitmap == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        receiptBitmap?.let { bmp ->
            PhotoPreviewBox(title = "Thermal Receipt", bitmap = bmp, modifier = Modifier.weight(1f))
        }
        productBitmap?.let { bmp ->
            PhotoPreviewBox(title = "Product / Serial", bitmap = bmp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PhotoPreviewBox(
    title: String,
    bitmap: Bitmap,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(MaterialTheme.shapes.small)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            textAlign = TextAlign.End,
            style =
            if (mono) {
                TabularMonoStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize)
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}
