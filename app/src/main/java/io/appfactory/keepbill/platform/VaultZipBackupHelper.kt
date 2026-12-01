package io.appfactory.keepbill.platform

import android.content.Context
import android.net.Uri
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.model.VaultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val MAX_ZIP_BACKUP_JSON_BYTES = 10 * 1024 * 1024

/**
 * Exports a portable offline ZIP archive containing JSON backup, CSV register, and proof photos.
 */
object VaultZipBackupHelper {
    suspend fun createPortableZipArchive(
        context: Context,
        items: List<VaultItem>,
        defaultCurrency: String,
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        ShareFileHelper.pruneOldExports(exportDir)
        val outZip = File(exportDir, "keepbill-vault-archive-${System.currentTimeMillis()}.zip")
        val jsonText = VaultBackupSerializer.encodeJsonBackup(items, defaultCurrency)
        val csvText = VaultBackupSerializer.encodeCsvRegister(items)
        val mediaRoot = File(context.filesDir, "vault_media").canonicalPath
        val mediaRootPrefix = if (mediaRoot.endsWith(File.separator)) mediaRoot else mediaRoot + File.separator

        ZipOutputStream(FileOutputStream(outZip)).use { zip ->
            writeTextEntry(zip, "vault-backup.json", jsonText)
            writeTextEntry(zip, "vault-register.csv", csvText)
            writeMediaEntries(zip, items, mediaRootPrefix)
        }
        outZip
    }

    private fun writeMediaEntries(
        zip: ZipOutputStream,
        items: List<VaultItem>,
        mediaRootPrefix: String,
    ) {
        val seenPaths = mutableSetOf<String>()
        val usedEntryNames = mutableSetOf<String>()
        for (item in items) {
            val paths = listOfNotNull(item.receiptImagePath, item.enhancedReceiptImagePath, item.productImagePath)
            paths.forEachIndexed { idx, path ->
                if (!seenPaths.add(path)) return@forEachIndexed
                val file = File(path)
                val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return@forEachIndexed
                if (canonical.startsWith(mediaRootPrefix) && file.exists() && file.isFile) {
                    val baseName = "media/${file.name}"
                    val entryName =
                        if (usedEntryNames.add(baseName)) {
                            baseName
                        } else {
                            val uniqueName = "media/${item.id}_${idx}_${file.name}"
                            usedEntryNames.add(uniqueName)
                            uniqueName
                        }
                    writeFileEntry(zip, entryName, file)
                }
            }
        }
    }

    private fun writeTextEntry(
        zip: ZipOutputStream,
        entryName: String,
        content: String,
    ) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun writeFileEntry(
        zip: ZipOutputStream,
        entryName: String,
        file: File,
    ) {
        zip.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(FileInputStream(file)).use { input ->
            input.copyTo(zip, bufferSize = 8192)
        }
        zip.closeEntry()
    }

    suspend fun readVaultJsonFromZip(
        context: Context,
        uri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream =
                context.contentResolver.openInputStream(uri)
                    ?: error("Could not open selected ZIP backup.")
            stream.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zip ->
                    var found: String? = null
                    var entry = zip.nextEntry
                    while (entry != null && found == null) {
                        val normalized = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && normalized == "vault-backup.json") {
                            found = readBoundedEntry(zip)
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                    found ?: error("No vault-backup.json found in selected ZIP archive.")
                }
            }
        }
    }

    private fun readBoundedEntry(zip: ZipInputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val count = zip.read(buf)
            if (count <= 0) break
            total += count
            require(total <= MAX_ZIP_BACKUP_JSON_BYTES) { "Backup JSON exceeds 10 MB limit." }
            out.write(buf, 0, count)
        }
        val text = out.toString(Charsets.UTF_8.name())
        require(text.isNotBlank()) { "Backup JSON inside ZIP is empty." }
        return text
    }
}
