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
 * Flavor-isolated remote backup, crash reporting, and remote config interface.
 * `foss` keeps everything 100% offline with zero Play Services or Firebase dependencies.
 * `play` optionally integrates Firebase Firestore, Crashlytics, and Remote Config.
 */
interface VaultRemoteServices {
    suspend fun syncVaultSnapshot(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
    ): Result<VaultSyncOutcome>

    suspend fun fetchRemoteConfig(): RemoteConfigSnapshot

    fun recordNonFatal(
        tag: String,
        error: Throwable,
    )
}
