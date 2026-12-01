package io.appfactory.keepbill.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): AuthFlowException {
        if (error is AuthFlowException) return error
        return when (error) {
            is GetCredentialCancellationException ->
                AuthFlowException(
                    AuthFailureReason.CANCELLED,
                    "Sign-in was cancelled. You can continue using KeepBill offline anytime.",
                    error,
                )
            is NoCredentialException ->
                AuthFlowException(
                    AuthFailureReason.USER_NOT_FOUND,
                    "No Google account was found on this device. Try Email & Password or continue offline.",
                    error,
                )
            is GetCredentialException ->
                AuthFlowException(
                    AuthFailureReason.UNKNOWN,
                    "Google Sign-In could not complete right now. Please try again or use Email & Password.",
                    error,
                )
            is FirebaseAuthRecentLoginRequiredException ->
                AuthFlowException(
                    AuthFailureReason.RECENT_LOGIN_REQUIRED,
                    "For your security, please verify your identity again before deleting your account.",
                    error,
                )
            is FirebaseAuthWeakPasswordException ->
                AuthFlowException(
                    AuthFailureReason.WEAK_PASSWORD,
                    "Choose a stronger password with at least 8 characters.",
                    error,
                )
            is FirebaseAuthUserCollisionException ->
                AuthFlowException(
                    AuthFailureReason.EMAIL_IN_USE,
                    "An account with this email already exists. Try signing in instead.",
                    error,
                )
            is FirebaseAuthInvalidUserException ->
                AuthFlowException(
                    AuthFailureReason.USER_NOT_FOUND,
                    "No account found for that email address.",
                    error,
                )
            is FirebaseAuthInvalidCredentialsException ->
                AuthFlowException(
                    AuthFailureReason.INVALID_CREDENTIALS,
                    "The email or password doesn't match our records.",
                    error,
                )
            is FirebaseNetworkException ->
                AuthFlowException(
                    AuthFailureReason.NETWORK_OFFLINE,
                    "You appear to be offline. Connect to the internet to manage your cloud account.",
                    error,
                )
            is FirebaseAuthException -> mapFirebaseCode(error)
            else ->
                AuthFlowException(
                    AuthFailureReason.UNKNOWN,
                    "We couldn't complete that account request right now. Please try again.",
                    error,
                )
        }
    }

    private fun mapFirebaseCode(error: FirebaseAuthException): AuthFlowException = when (error.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            AuthFlowException(
                AuthFailureReason.OPERATION_NOT_ALLOWED,
                "This sign-in method isn't enabled yet. Try Google Sign-In or continue offline.",
                error,
            )
        "ERROR_TOO_MANY_REQUESTS" ->
            AuthFlowException(
                AuthFailureReason.UNKNOWN,
                "Too many attempts in a short time. Please wait a minute and try again.",
                error,
            )
        "ERROR_REQUIRES_RECENT_LOGIN" ->
            AuthFlowException(
                AuthFailureReason.RECENT_LOGIN_REQUIRED,
                "For your security, please verify your identity again before deleting your account.",
                error,
            )
        else ->
            AuthFlowException(
                AuthFailureReason.UNKNOWN,
                "Authentication could not be completed. Please try again.",
                error,
            )
    }
}
