package io.appfactory.keepbill.ui

import android.content.Context
import android.net.Uri
import io.appfactory.keepbill.R
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.platform.ClaimPacketPdfPrinter
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.platform.VaultRemoteServices
import io.appfactory.keepbill.platform.VaultZipBackupHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Coordinates Claim PDF generation, ZIP/CSV/JSON exports, bounded JSON/ZIP URI imports, and snapshot sync.
 */
class VaultExportCoordinator(
    private val context: Context,
    private val vaultRepository: VaultRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val remoteServices: VaultRemoteServices,
) {
    suspend fun handleAction(
        action: KeepBillAction,
        items: List<VaultItem>,
        taxYear: Int,
        currency: String,
    ): Result<String>? = when (action) {
        is KeepBillAction.GenerateClaimPdf ->
            generateAndShareClaimPdf(action.item).map { context.getString(R.string.status_claim_pdf_ready, it.name) }
        is KeepBillAction.ExportPortableZip ->
            exportPortableZip(items, currency).map { context.getString(R.string.status_zip_exported, it.name) }
        is KeepBillAction.ExportCsvRegister ->
            exportCsvRegister(items).map { context.getString(R.string.status_csv_exported, it.name) }
        is KeepBillAction.ExportJsonBackup ->
            exportJsonBackup(items, currency).map { context.getString(R.string.status_json_saved, it.name) }
        is KeepBillAction.ImportJsonBackup ->
            importJson(action.rawJson, action.replaceExisting).map { count ->
                context.getString(R.string.status_imported_items, count)
            }
        is KeepBillAction.ImportJsonUri ->
            importJsonFromUri(action.uri, action.replaceExisting).map { count ->
                context.getString(R.string.status_imported_items, count)
            }
        is KeepBillAction.ExportTaxCsv ->
            exportTaxBundleCsv(items, taxYear, currency).map {
                context.getString(R.string.status_tax_csv_exported, it.name)
            }
        is KeepBillAction.ExportTaxPdf ->
            exportTaxBundlePdf(items, taxYear, currency).map {
                context.getString(R.string.status_tax_pdf_exported, it.name)
            }
        else -> null
    }

    suspend fun generateAndShareClaimPdf(item: VaultItem): Result<File> = runCatching {
        val file = ClaimPacketPdfPrinter.writeClaimPacketPdf(context, item)
        ShareFileHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = context.getString(R.string.share_claim_pdf),
        )
        file
    }.onFailure { err ->
        remoteServices.recordNonFatal("claim_pdf_export", err)
    }

    suspend fun exportPortableZip(
        items: List<VaultItem>,
        currency: String,
    ): Result<File> = runCatching {
        val zipFile = VaultZipBackupHelper.createPortableZipArchive(context, items, currency)
        ShareFileHelper.shareFile(
            context,
            zipFile,
            "application/zip",
            context.getString(R.string.share_zip_backup),
        )
        zipFile
    }

    suspend fun exportCsvRegister(items: List<VaultItem>): Result<File> = runCatching {
        val csv = withContext(Dispatchers.Default) { VaultBackupSerializer.encodeCsvRegister(items) }
        val file = ShareFileHelper.writeTextExport(context, "keepbill-vault-register.csv", csv)
        ShareFileHelper.shareFile(context, file, "text/csv", context.getString(R.string.share_csv_export))
        file
    }

    suspend fun exportJsonBackup(
        items: List<VaultItem>,
        currency: String,
    ): Result<File> = runCatching {
        val json = withContext(Dispatchers.Default) { VaultBackupSerializer.encodeJsonBackup(items, currency) }
        val file = ShareFileHelper.writeTextExport(context, "keepbill-vault-backup.json", json)
        ShareFileHelper.shareFile(context, file, "application/json", context.getString(R.string.share_json_export))
        file
    }

    suspend fun exportTaxBundleCsv(
        items: List<VaultItem>,
        taxYear: Int,
        currency: String,
    ): Result<File> = runCatching {
        val csv =
            withContext(Dispatchers.Default) {
                val bundle = VaultBackupSerializer.buildTaxYearBundle(items, taxYear, currency)
                VaultBackupSerializer.encodeTaxYearCsv(bundle)
            }
        val file = ShareFileHelper.writeTextExport(context, "keepbill-tax-$taxYear.csv", csv)
        ShareFileHelper.shareFile(context, file, "text/csv", context.getString(R.string.share_tax_csv, taxYear))
        file
    }

    suspend fun exportTaxBundlePdf(
        items: List<VaultItem>,
        taxYear: Int,
        currency: String,
    ): Result<File> = runCatching {
        val bundle =
            withContext(Dispatchers.Default) {
                VaultBackupSerializer.buildTaxYearBundle(items, taxYear, currency)
            }
        val file = ClaimPacketPdfPrinter.writeTaxYearBundlePdf(context, bundle)
        ShareFileHelper.shareFile(context, file, "application/pdf", context.getString(R.string.share_tax_pdf, taxYear))
        file
    }

    suspend fun importJson(
        rawJson: String,
        replaceExisting: Boolean,
    ): Result<Int> = vaultRepository.importJsonBackup(rawJson, replaceExisting)

    suspend fun importJsonFromUri(
        uri: Uri,
        replaceExisting: Boolean,
    ): Result<Int> {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val isZip =
            mime?.contains("zip", ignoreCase = true) == true ||
                uri.toString().lowercase().endsWith(".zip")
        val textResult =
            if (isZip) {
                VaultZipBackupHelper.readVaultJsonFromZip(context, uri)
            } else {
                ShareFileHelper.readBoundedTextFromUri(context, uri)
            }
        val text = textResult.getOrElse { return Result.failure(it) }
        return vaultRepository.importJsonBackup(text, replaceExisting)
    }

    suspend fun syncSnapshot(
        accountState: AccountState,
        items: List<VaultItem>,
        currency: String,
    ): Result<String> {
        val json = withContext(Dispatchers.Default) { VaultBackupSerializer.encodeJsonBackup(items, currency) }
        val result = remoteServices.syncVaultSnapshot(accountState, json, items.size)
        return result.map { outcome ->
            preferencesRepository.recordSyncOutcome(outcome.syncedAtMs, outcome.destinationLabel)
            "${outcome.summary} (${outcome.destinationLabel})"
        }
    }
}
