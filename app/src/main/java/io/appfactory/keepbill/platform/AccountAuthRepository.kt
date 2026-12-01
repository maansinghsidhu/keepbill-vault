package io.appfactory.keepbill.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthFailureReason {
    CANCELLED,
    NETWORK_OFFLINE,
    INVALID_CREDENTIALS,
    EMAIL_IN_USE,
    WEAK_PASSWORD,
    USER_NOT_FOUND,
    RECENT_LOGIN_REQUIRED,
    OPERATION_NOT_ALLOWED,
    UNCONFIGURED_PREVIEW,
    UNKNOWN,
}

class AuthFlowException(
    val reason: AuthFailureReason,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val hasPasswordProvider: Boolean = false,
        val hasGoogleProvider: Boolean = false,
    ) : AccountState
}

/**
 * Optional account authentication & cloud session abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + Firebase Auth (with preview fallback when unprovisioned).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsEmailPasswordAuth: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): Result<Unit>

    suspend fun signOut()
}
