package io.appfactory.keepbill.platform

data class VaultSyncOutcome(
    val syncedAtMs: Long,
    val destinationLabel: String,
    val summary: String,
)

data class RemoteConfigSnapshot(
    val sourceLabel: String,
    val defaultAlertLeadDays: Int = 30,
    val crashlyticsEnabled: Boolean = false,
)

/**
 * Flavor-isolated remote backup, cleanup, diagnostics, and remote config interface.
 * `foss` keeps everything 100% offline with zero Play Services or proprietary SDK dependencies.
 * `play` optionally integrates cloud backup, diagnostics, and remote configuration.
 */
interface VaultRemoteServices {
    suspend fun syncVaultSnapshot(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
    ): Result<VaultSyncOutcome>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    suspend fun fetchRemoteConfig(): RemoteConfigSnapshot

    fun recordNonFatal(
        tag: String,
        error: Throwable,
    )
}
