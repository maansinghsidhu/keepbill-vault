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
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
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
import java.security.MessageDigest
import java.util.UUID

private val Context.playAuthStore by preferencesDataStore(name = "keepbill_play_auth")
private val EMAIL_REGEX = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
private const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L

/**
 * Play-flavor Google Credential Manager + Email/Password + Identity Platform Tenant Auth repository.
 * Strictly pinned to `BuildConfig.FIREBASE_TENANT_ID` (`keepbill-vault-u66kv`) and cleanly falls
 * back to Local Cloud Preview when `google-services.json` is absent in public CI or Robolectric.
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
    private val passwordProviderKey = booleanPreferencesKey("has_password")
    private val googleProviderKey = booleanPreferencesKey("has_google")

    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val authMutex = Mutex()
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsEmailPasswordAuth: Boolean = true

    @Volatile
    private var lastReauthenticatedAtMs: Long = 0L

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    @SuppressLint("DiscouragedApi")
    private fun hasGoogleAppId(): Boolean {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        return resId != 0 && context.getString(resId).isNotBlank()
    }

    override val isFirebaseConfigured: Boolean
        get() = !isRobolectric && hasGoogleAppId() && ensureFirebaseApp()

    private fun tenantAuth(): FirebaseAuth {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        check(configuredTenantId.isNotEmpty()) {
            "FIREBASE_TENANT_ID must be configured for Play builds."
        }
        return FirebaseAuth.getInstance().apply {
            if (tenantId != configuredTenantId) {
                setTenantId(configuredTenantId)
            }
        }
    }

    init {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().currentUser }.getOrNull()?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
        scope.launch { restorePreviewSessionIfSignedOut() }
    }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> = authMutex.withLock {
        when {
            !isFirebaseConfigured -> {
                val preview =
                    AccountState.SignedIn(
                        uid = "preview-cloud-user",
                        displayName = "KeepBill Preview",
                        email = "preview@keepbill.app",
                        provider = "Cloud Sync Preview",
                        isPreviewSession = true,
                        hasGoogleProvider = true,
                        hasPasswordProvider = true,
                    )
                activatePreviewSession(preview)
                Result.success(preview)
            }
            activity == null ->
                Result.failure(
                    AuthFlowException(AuthFailureReason.UNKNOWN, "Google Sign-In requires an active screen."),
                )
            else ->
                runCatching {
                    val cred = requestGoogleFirebaseCredential(activity)
                    val authResult = tenantAuth().signInWithCredential(cred).await()
                    val user = checkNotNull(authResult.user) { "Missing authenticated user." }
                    activateLiveSession(user.toSignedInState(fallbackName = "Google User"))
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = authMutex.withLock {
        val cleanEmail = email.trim()
        val validationError = validateEmailPasswordInput(cleanEmail, password, requireStrongPassword = false)
        when {
            validationError != null -> Result.failure(validationError)
            !isFirebaseConfigured -> {
                val preview =
                    AccountState.SignedIn(
                        uid = "preview-${cleanEmail.hashCode().toUInt()}",
                        displayName = cleanEmail.substringBefore('@').ifBlank { "Vault Member" },
                        email = cleanEmail,
                        provider = "Cloud Sync Preview",
                        isPreviewSession = true,
                        hasPasswordProvider = true,
                    )
                activatePreviewSession(preview)
                Result.success(preview)
            }
            else ->
                runCatching {
                    val res = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
                    val user = checkNotNull(res.user) { "Missing authenticated user." }
                    activateLiveSession(user.toSignedInState())
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = authMutex.withLock {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore('@').ifBlank { "Vault Member" } }
        val validationError = validateEmailPasswordInput(cleanEmail, password, requireStrongPassword = true)
        when {
            validationError != null -> Result.failure(validationError)
            !isFirebaseConfigured -> {
                val preview =
                    AccountState.SignedIn(
                        uid = "preview-${cleanEmail.hashCode().toUInt()}",
                        displayName = cleanName,
                        email = cleanEmail,
                        provider = "Cloud Sync Preview",
                        isPreviewSession = true,
                        hasPasswordProvider = true,
                    )
                activatePreviewSession(preview)
                Result.success(preview)
            }
            else ->
                runCatching {
                    val res = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
                    val user = checkNotNull(res.user) { "Missing newly created user." }
                    runCatching {
                        user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
                    }
                    activateLiveSession(user.toSignedInState(fallbackName = cleanName))
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !EMAIL_REGEX.matches(cleanEmail) ->
                Result.failure(
                    AuthFlowException(AuthFailureReason.INVALID_CREDENTIALS, "Enter a valid email address first."),
                )
            !isFirebaseConfigured -> Result.success(Unit)
            else ->
                runCatching {
                    tenantAuth().sendPasswordResetEmail(cleanEmail).await()
                    Unit
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = authMutex.withLock {
        when {
            !isFirebaseConfigured -> {
                lastReauthenticatedAtMs = System.currentTimeMillis()
                Result.success(Unit)
            }
            activity == null ->
                Result.failure(
                    AuthFlowException(AuthFailureReason.UNKNOWN, "Verification requires an active screen."),
                )
            else ->
                runCatching {
                    val user = tenantAuth().currentUser ?: throw AuthFlowException(
                        AuthFailureReason.USER_NOT_FOUND,
                        "Please sign in again to continue.",
                    )
                    user.reauthenticate(requestGoogleFirebaseCredential(activity)).await()
                    lastReauthenticatedAtMs = System.currentTimeMillis()
                    Unit
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = authMutex.withLock {
        when {
            password.isBlank() ->
                Result.failure(
                    AuthFlowException(AuthFailureReason.INVALID_CREDENTIALS, "Enter your password to confirm."),
                )
            !isFirebaseConfigured -> {
                lastReauthenticatedAtMs = System.currentTimeMillis()
                Result.success(Unit)
            }
            else ->
                runCatching {
                    val user = tenantAuth().currentUser ?: throw AuthFlowException(
                        AuthFailureReason.USER_NOT_FOUND,
                        "Please sign in again to continue.",
                    )
                    val email = user.email?.takeIf { it.isNotBlank() } ?: throw AuthFlowException(
                        AuthFailureReason.INVALID_CREDENTIALS,
                        "No email is associated with this account. Verify using Google instead.",
                    )
                    user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
                    lastReauthenticatedAtMs = System.currentTimeMillis()
                    Unit
                }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
        }
    }

    override suspend fun deleteAccount(
        onDeleteCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<Unit> = authMutex.withLock {
        val current = _accountState.value as? AccountState.SignedIn
        if (!isFirebaseConfigured || current?.isPreviewSession == true) {
            val uid = current?.uid ?: "preview-cloud-user"
            onDeleteCloudData(uid).fold(
                onSuccess = {
                    clearStoredPreview()
                    lastReauthenticatedAtMs = 0L
                    _accountState.value = AccountState.SignedOut
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) },
            )
        } else {
            executeLiveAccountDeletion(onDeleteCloudData)
        }
    }

    override suspend fun signOut(): Unit = authMutex.withLock {
        if (!isRobolectric && runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)) {
            runCatching { tenantAuth().signOut() }
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        }
        clearStoredPreview()
        lastReauthenticatedAtMs = 0L
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun executeLiveAccountDeletion(
        onDeleteCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<Unit> {
        val user = tenantAuth().currentUser
        if (user == null) {
            clearStoredPreview()
            _accountState.value = AccountState.SignedOut
            return Result.failure(
                AuthFlowException(
                    AuthFailureReason.RECENT_LOGIN_REQUIRED,
                    "Please sign in again to confirm account deletion.",
                ),
            )
        }
        // Step 1: Verify recent login BEFORE touching Firestore documents.
        val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
        val latestAuthMs = maxOf(lastSignInMs, lastReauthenticatedAtMs)
        val isRecent = latestAuthMs > 0L && (System.currentTimeMillis() - latestAuthMs) <= RECENT_LOGIN_WINDOW_MS
        val reloadResult = if (isRecent) runCatching { user.reload().await() } else null
        return when {
            !isRecent ->
                Result.failure(
                    AuthFlowException(
                        AuthFailureReason.RECENT_LOGIN_REQUIRED,
                        "For your security, please verify your identity before deleting your account.",
                    ),
                )
            reloadResult?.isFailure == true ->
                Result.failure(PlayAuthErrorMapper.map(reloadResult.exceptionOrNull()!!))
            else -> wipeCloudThenDeleteAuthUser(user, onDeleteCloudData)
        }
    }

    private suspend fun wipeCloudThenDeleteAuthUser(
        user: FirebaseUser,
        onDeleteCloudData: suspend (uid: String) -> Result<Unit>,
    ): Result<Unit> {
        // Step 2: Wipe isolated Named Firestore DB data for this user first.
        val cloudCleanup = onDeleteCloudData(user.uid)
        if (cloudCleanup.isFailure) {
            return Result.failure(
                AuthFlowException(
                    AuthFailureReason.NETWORK_OFFLINE,
                    "Could not remove your cloud backup before deleting your account. Check your connection.",
                    cloudCleanup.exceptionOrNull(),
                ),
            )
        }
        // Step 3: Delete Firebase Auth user.
        return runCatching {
            user.delete().await()
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
            clearStoredPreview()
            lastReauthenticatedAtMs = 0L
            _accountState.value = AccountState.SignedOut
            Unit
        }.recoverCatching { throw PlayAuthErrorMapper.map(it) }
    }

    private suspend fun activatePreviewSession(preview: AccountState.SignedIn) {
        context.playAuthStore.edit { prefs ->
            prefs[uidKey] = preview.uid
            prefs[nameKey] = preview.displayName
            prefs[emailKey] = preview.email
            prefs[providerKey] = preview.provider
            prefs[previewKey] = preview.isPreviewSession
            prefs[passwordProviderKey] = preview.hasPasswordProvider
            prefs[googleProviderKey] = preview.hasGoogleProvider
        }
        _accountState.value = preview
        lastReauthenticatedAtMs = System.currentTimeMillis()
    }

    private suspend fun activateLiveSession(signedIn: AccountState.SignedIn): AccountState.SignedIn {
        clearStoredPreview()
        lastReauthenticatedAtMs = System.currentTimeMillis()
        _accountState.value = signedIn
        return signedIn
    }

    private suspend fun requestGoogleFirebaseCredential(activity: Activity): AuthCredential {
        val serverClientId = resolveWebClientId()
        if (serverClientId.isBlank()) {
            throw AuthFlowException(
                AuthFailureReason.OPERATION_NOT_ALLOWED,
                "Google Sign-In is unavailable in this build. Sign in with Email & Password or continue offline.",
            )
        }
        val hashedNonce = sha256Hex(UUID.randomUUID().toString())
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .setNonce(hashedNonce)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = CredentialManager.create(activity).getCredential(activity, request)
        val custom = response.credential as? CustomCredential
        require(custom?.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unsupported credential type returned."
        }
        val googleCred = GoogleIdTokenCredential.createFrom(custom.data)
        return GoogleAuthProvider.getCredential(googleCred.idToken, null)
    }

    private fun ensureFirebaseApp(): Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }.getOrDefault(false)

    private suspend fun clearStoredPreview() {
        context.playAuthStore.edit { it.clear() }
    }

    private suspend fun restorePreviewSessionIfSignedOut() = authMutex.withLock {
        if (_accountState.value is AccountState.SignedIn) return@withLock
        val prefs = context.playAuthStore.data.first()
        val isPreview = prefs[previewKey] ?: false
        if (!isPreview) {
            if (prefs.asMap().isNotEmpty()) context.playAuthStore.edit { it.clear() }
            return@withLock
        }
        val uid = prefs[uidKey]
        val name = prefs[nameKey]
        if (uid != null && name != null) {
            _accountState.value =
                AccountState.SignedIn(
                    uid = uid,
                    displayName = name,
                    email = prefs[emailKey] ?: "",
                    provider = prefs[providerKey] ?: "Cloud Sync Preview",
                    isPreviewSession = true,
                    hasPasswordProvider = prefs[passwordProviderKey] ?: false,
                    hasGoogleProvider = prefs[googleProviderKey] ?: true,
                )
        }
    }
}

private fun FirebaseUser.toSignedInState(fallbackName: String = "KeepBill Member"): AccountState.SignedIn {
    val providers = providerData.map { it.providerId }.toSet()
    val hasGoogle = GoogleAuthProvider.PROVIDER_ID in providers
    val hasPassword = EmailAuthProvider.PROVIDER_ID in providers
    val providerLabel =
        when {
            hasGoogle && hasPassword -> "Google & Email"
            hasGoogle -> "Google Account"
            hasPassword -> "Email & Password"
            else -> "Cloud Account"
        }
    val resolvedName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@') ?: fallbackName
    return AccountState.SignedIn(
        uid = uid,
        displayName = resolvedName,
        email = email.orEmpty(),
        provider = providerLabel,
        isPreviewSession = false,
        hasPasswordProvider = hasPassword,
        hasGoogleProvider = hasGoogle,
    )
}

private fun validateEmailPasswordInput(
    email: String,
    password: String,
    requireStrongPassword: Boolean,
): AuthFlowException? = when {
    !EMAIL_REGEX.matches(email) ->
        AuthFlowException(AuthFailureReason.INVALID_CREDENTIALS, "Enter a valid email address.")
    requireStrongPassword && password.length < 8 ->
        AuthFlowException(AuthFailureReason.WEAK_PASSWORD, "Password must be at least 8 characters.")
    password.isBlank() ->
        AuthFlowException(AuthFailureReason.INVALID_CREDENTIALS, "Enter your password.")
    else -> null
}

private fun sha256Hex(raw: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { byte -> "%02x".format(byte) }
}
