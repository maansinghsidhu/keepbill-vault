package io.appfactory.keepbill.platform

import android.content.Context
import io.appfactory.keepbill.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 100% offline local backup snapshot writer for FOSS builds (zero Firebase/Play Services).
 */
class PlatformVaultRemoteServices(
    private val context: Context,
) : VaultRemoteServices {
    override suspend fun syncVaultSnapshot(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
    ): Result<VaultSyncOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
            val file = File(dir, "foss-vault-snapshot.json")
            file.writeText(backupJson, Charsets.UTF_8)
            VaultSyncOutcome(
                syncedAtMs = now,
                destinationLabel = context.getString(R.string.sync_dest_foss_snapshot, file.name),
                summary = context.getString(R.string.sync_summary_foss_saved, itemCount),
            )
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshotFile = File(context.filesDir, "snapshots/foss-vault-snapshot.json")
            if (snapshotFile.exists()) {
                snapshotFile.delete()
            }
            Unit
        }
    }

    override suspend fun fetchRemoteConfig(): RemoteConfigSnapshot = RemoteConfigSnapshot(
        sourceLabel = "Offline Local Defaults (FOSS)",
        defaultAlertLeadDays = 30,
        crashlyticsEnabled = false,
    )

    override fun recordNonFatal(
        tag: String,
        error: Throwable,
    ) = Unit
}
