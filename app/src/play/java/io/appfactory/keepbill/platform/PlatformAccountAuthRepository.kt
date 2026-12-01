package io.appfactory.keepbill.platform

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import io.appfactory.keepbill.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

private val Context.playAuthStore by preferencesDataStore(name = "keepbill_play_auth")

/**
 * Play-flavor Google OAuth (Credential Manager) + Firebase Auth repository.
 * Auto-resolves `default_web_client_id` from `src/play/google-services.json`, and cleanly
 * falls back to Local Google OAuth Preview when unprovisioned or running under Robolectric.
 */
class PlatformAccountAuthRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val uidKey = stringPreferencesKey("uid")
    private val nameKey = stringPreferencesKey("display_name")
    private val emailKey = stringPreferencesKey("email")
    private val providerKey = stringPreferencesKey("provider")
    private val previewKey = booleanPreferencesKey("is_preview")

    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val authMutex = Mutex()
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    override val isFirebaseConfigured: Boolean
        get() =
            !isRobolectric &&
                resolveWebClientId().isNotBlank() &&
                ensureFirebaseApp()

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    init {
        if (!isRobolectric && ensureFirebaseApp()) {
            runCatching { tenantAuth().currentUser }.getOrNull()?.let { user ->
                _accountState.value =
                    AccountState.SignedIn(
                        uid = user.uid,
                        displayName = user.displayName ?: "Google User",
                        email = user.email ?: "",
                        provider = "Google + Firebase",
                        isPreviewSession = false,
                    )
            }
        }
        scope.launch { restorePreviewSessionIfSignedOut() }
    }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> = authMutex.withLock {
        if (!isFirebaseConfigured || activity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Google Preview User",
                    email = "preview@appfactory.local",
                    provider = "Google OAuth (Preview)",
                    isPreviewSession = true,
                )
            persistSession(preview)
            _accountState.value = preview
            return@withLock Result.success(preview)
        }

        return@withLock runCatching {
            val googleIdOption =
                GetGoogleIdOption
                    .Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(resolveWebClientId())
                    .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val custom = response.credential as? CustomCredential
            require(custom?.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                "Unsupported credential type returned."
            }
            val googleCred = GoogleIdTokenCredential.createFrom(custom.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
            val signedIn =
                AccountState.SignedIn(
                    uid = user.uid,
                    displayName = user.displayName ?: googleCred.displayName ?: "Google User",
                    email = user.email ?: googleCred.id,
                    provider = "Google + Firebase",
                    isPreviewSession = false,
                )
            persistSession(signedIn)
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun signOut(): Unit = authMutex.withLock {
        if (!isRobolectric && runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)) {
            runCatching { tenantAuth().signOut() }
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        }
        context.playAuthStore.edit { it.clear() }
        _accountState.value = AccountState.SignedOut
    }

    private fun ensureFirebaseApp(): Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }.getOrDefault(false)

    private suspend fun persistSession(session: AccountState.SignedIn) {
        context.playAuthStore.edit { prefs ->
            prefs[uidKey] = session.uid
            prefs[nameKey] = session.displayName
            prefs[emailKey] = session.email
            prefs[providerKey] = session.provider
            prefs[previewKey] = session.isPreviewSession
        }
    }

    private suspend fun restorePreviewSessionIfSignedOut() = authMutex.withLock {
        if (_accountState.value is AccountState.SignedIn) return@withLock
        val prefs = context.playAuthStore.data.first()
        val uid = prefs[uidKey] ?: return@withLock
        val name = prefs[nameKey] ?: return@withLock
        _accountState.value =
            AccountState.SignedIn(
                uid = uid,
                displayName = name,
                email = prefs[emailKey] ?: "",
                provider = prefs[providerKey] ?: "Google OAuth (Preview)",
                isPreviewSession = prefs[previewKey] ?: true,
            )
    }
}
