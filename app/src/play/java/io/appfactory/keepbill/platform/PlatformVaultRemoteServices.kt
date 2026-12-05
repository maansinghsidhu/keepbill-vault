package io.appfactory.keepbill.platform

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import io.appfactory.keepbill.BuildConfig
import io.appfactory.keepbill.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_FIRESTORE_PAYLOAD_BYTES = 524_288
private const val MAX_FIRESTORE_ITEM_COUNT = 100_000

/**
 * Play-flavor Firebase Firestore vault backup, account deletion cleanup, Crashlytics diagnostics,
 * and Remote Config strictly bound to Named Firestore Database `BuildConfig.FIRESTORE_DATABASE_ID`
 * (`keepbill-vault`). Safely degrades to local preview snapshots when unprovisioned or under Robolectric.
 */
class PlatformVaultRemoteServices(
    private val context: Context,
) : VaultRemoteServices {
    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    @SuppressLint("DiscouragedApi")
    private fun hasGoogleAppId(): Boolean {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        return resId != 0 && context.getString(resId).isNotBlank()
    }

    private fun hasLiveFirebase(): Boolean = !isRobolectric &&
        hasGoogleAppId() &&
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)

    private fun vaultFirestore(): FirebaseFirestore {
        val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        check(databaseId.isNotEmpty()) {
            "FIRESTORE_DATABASE_ID must be configured for Play builds."
        }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
    }

    override suspend fun syncVaultSnapshot(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
    ): Result<VaultSyncOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val signedIn = accountState as? AccountState.SignedIn
            if (signedIn != null) {
                require(itemCount in 0..MAX_FIRESTORE_ITEM_COUNT) {
                    "Vault item count exceeds cloud sync capacity."
                }
                val payloadBytes = backupJson.toByteArray(Charsets.UTF_8).size
                require(payloadBytes <= MAX_FIRESTORE_PAYLOAD_BYTES) {
                    "Vault backup exceeds the 512 KB cloud limit. Use Portable ZIP export for large archives."
                }
            }
            if (hasLiveFirebase() && signedIn != null && !signedIn.isPreviewSession) {
                val payload =
                    mapOf(
                        "updatedAtMs" to now,
                        "itemCount" to itemCount,
                        "payloadJson" to backupJson,
                    )
                vaultFirestore()
                    .collection("users")
                    .document(signedIn.uid)
                    .collection("backups")
                    .document("vault")
                    .set(payload)
                    .await()
                VaultSyncOutcome(
                    syncedAtMs = now,
                    destinationLabel = context.getString(R.string.sync_dest_cloud_vault, signedIn.email),
                    summary = context.getString(R.string.sync_summary_cloud_synced, itemCount),
                )
            } else {
                val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
                val file = File(dir, "play-preview-snapshot.json")
                file.writeText(backupJson, Charsets.UTF_8)
                val dest =
                    if (signedIn != null) {
                        context.getString(R.string.sync_dest_local_snapshot, signedIn.email)
                    } else {
                        context.getString(R.string.sync_dest_on_device_snapshot)
                    }
                VaultSyncOutcome(
                    syncedAtMs = now,
                    destinationLabel = dest,
                    summary = context.getString(R.string.sync_summary_local_saved, itemCount),
                )
            }
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            File(context.filesDir, "snapshots/play-preview-snapshot.json").takeIf { it.exists() }?.delete()
            if (hasLiveFirebase() && uid.isNotBlank()) {
                val db = vaultFirestore()
                val userDoc = db.collection("users").document(uid)
                val backupDocs = userDoc.collection("backups").get().await()
                for (doc in backupDocs.documents) {
                    doc.reference.delete().await()
                }
                val prefDocs = userDoc.collection("preferences").get().await()
                for (doc in prefDocs.documents) {
                    doc.reference.delete().await()
                }
                // Clean up any legacy v1 document path cleanly as well.
                runCatching {
                    db.collection("keepbill_vaults").document(uid).delete().await()
                }
            }
            Unit
        }
    }

    override suspend fun fetchRemoteConfig(): RemoteConfigSnapshot = withContext(Dispatchers.IO) {
        if (!hasLiveFirebase()) {
            return@withContext RemoteConfigSnapshot(
                sourceLabel = "On-Device Defaults",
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
            sourceLabel = "Cloud Defaults",
            defaultAlertLeadDays = leadDays,
            crashlyticsEnabled = false,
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
