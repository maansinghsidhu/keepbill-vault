package io.appfactory.keepbill.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsEmailPasswordAuth: Boolean = false

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Profile",
                email = "offline@local.device",
                provider = "Local (FOSS)",
                isPreviewSession = true,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(
        AuthFlowException(
            AuthFailureReason.OPERATION_NOT_ALLOWED,
            "Cloud accounts are disabled in the 100% offline FOSS build.",
        ),
    )

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = signInWithEmail(email, password)

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.failure(
        AuthFlowException(
            AuthFailureReason.OPERATION_NOT_ALLOWED,
            "Password reset is unavailable in the offline FOSS build.",
        ),
    )

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): Result<Unit> {
        val uid = (_accountState.value as? AccountState.SignedIn)?.uid ?: "foss-local"
        onDeleteCloudData(uid).onFailure { return Result.failure(it) }
        _accountState.value = AccountState.SignedOut
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
