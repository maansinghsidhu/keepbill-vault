package io.appfactory.keepbill.platform

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import io.appfactory.keepbill.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Play-flavor Firebase Firestore vault backup, Crashlytics diagnostics, and Remote Config.
 * Safely degrades to local preview snapshots when unprovisioned or under Robolectric.
 */
class PlatformVaultRemoteServices(
    private val context: Context,
) : VaultRemoteServices {
    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private fun hasLiveFirebase(): Boolean = !isRobolectric &&
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)

    override suspend fun syncVaultSnapshot(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
    ): Result<VaultSyncOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val signedIn = accountState as? AccountState.SignedIn
            if (hasLiveFirebase() && signedIn != null && !signedIn.isPreviewSession) {
                val payload =
                    mapOf(
                        "updatedAtMs" to now,
                        "itemCount" to itemCount,
                        "payloadJson" to backupJson,
                    )
                val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
                val firestore =
                    if (databaseId.isNotEmpty()) {
                        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
                    } else {
                        FirebaseFirestore.getInstance()
                    }
                firestore
                    .collection("keepbill_vaults")
                    .document(signedIn.uid)
                    .set(payload)
                    .await()
                VaultSyncOutcome(
                    syncedAtMs = now,
                    destinationLabel = "Firebase Firestore (${signedIn.email})",
                    summary = "Synced $itemCount vaulted item(s) to Firebase",
                )
            } else {
                val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
                val file = File(dir, "play-preview-snapshot.json")
                file.writeText(backupJson, Charsets.UTF_8)
                val dest =
                    if (signedIn != null) {
                        "Google OAuth Preview (${signedIn.email})"
                    } else {
                        "Local Play Snapshot"
                    }
                VaultSyncOutcome(
                    syncedAtMs = now,
                    destinationLabel = dest,
                    summary = "Preview synced $itemCount vaulted item(s)",
                )
            }
        }
    }

    override suspend fun fetchRemoteConfig(): RemoteConfigSnapshot = withContext(Dispatchers.IO) {
        if (!hasLiveFirebase()) {
            return@withContext RemoteConfigSnapshot(
                sourceLabel = "Play Local Defaults",
                defaultAlertLeadDays = 30,
                crashlyticsEnabled = false,
            )
        }
        val leadDays =
            runCatching {
                val rc = FirebaseRemoteConfig.getInstance()
                rc.fetchAndActivate().await()
                rc.getLong("default_alert_lead_days").toInt().takeIf { it in 7..90 } ?: 30
            }.getOrDefault(30)
        RemoteConfigSnapshot(
            sourceLabel = "Firebase Remote Config",
            defaultAlertLeadDays = leadDays,
            crashlyticsEnabled = true,
        )
    }

    override fun recordNonFatal(
        tag: String,
        error: Throwable,
    ) {
        if (!hasLiveFirebase()) return
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey("keepbill_tag", tag)
            crashlytics.recordException(error)
        }
    }
}
