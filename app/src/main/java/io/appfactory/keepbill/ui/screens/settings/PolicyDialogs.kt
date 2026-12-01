package io.appfactory.keepbill.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.platform.AccountState
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.screens.vault.PolicyDocumentType

@Composable
fun SettingsAccountAndPolicyDialogs(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
) {
    val activity = LocalContext.current as? Activity

    if (state.showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { onAction(KeepBillAction.SetLogoutConfirmOpen(false)) },
            title = { Text("Log Out of Cloud Sync?") },
            text = {
                Text(
                    "Your receipts, warranty dates, and proof photos remain safely stored offline on this device. " +
                        "Cloud backup sync will pause until you sign in again.",
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(KeepBillAction.SignOut) }) {
                    Text("Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(KeepBillAction.SetLogoutConfirmOpen(false)) }) {
                    Text("Stay Signed In")
                }
            },
        )
    }

    if (state.deleteAccountStep == 1) {
        DeleteAccountStepOneDialog(
            onContinue = { onAction(KeepBillAction.SetDeleteAccountStep(2)) },
            onDismiss = { onAction(KeepBillAction.SetDeleteAccountStep(0)) },
        )
    } else if (state.deleteAccountStep >= 2) {
        DeleteAccountStepTwoDialog(
            isDeleting = state.isDeletingAccount,
            onConfirmDelete = { onAction(KeepBillAction.ConfirmDeleteAccount) },
            onDismiss = { onAction(KeepBillAction.SetDeleteAccountStep(0)) },
        )
    }

    if (state.showReauthDialog) {
        ReauthBeforeDeleteDialog(
            account = state.accountState as? AccountState.SignedIn,
            isDeleting = state.isDeletingAccount,
            errorMessage = state.reauthErrorMessage,
            onVerifyGoogle = { onAction(KeepBillAction.ReauthenticateGoogleAndDelete(activity)) },
            onVerifyPassword = { pw -> onAction(KeepBillAction.ReauthenticatePasswordAndDelete(pw)) },
            onDismiss = { onAction(KeepBillAction.DismissReauthDialog) },
        )
    }

    state.activePolicyDoc?.let { doc ->
        PolicyDocumentSheet(
            doc = doc,
            onDismiss = { onAction(KeepBillAction.OpenPolicyDocument(null)) },
        )
    }
}

@Composable
private fun DeleteAccountStepOneDialog(
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Account?") },
        text = {
            Text(
                "Deleting your account permanently removes your cloud sign-in and all synced cloud vault backups. " +
                    "On-device receipts stay on your phone unless you clear app data or uninstall.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = onContinue,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun DeleteAccountStepTwoDialog(
    isDeleting: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmText by rememberSaveable { mutableStateOf("") }
    val confirmed = confirmText.trim().equals("DELETE", ignoreCase = true)

    ArchivalFormModalOverlay(
        title = "Confirm Permanent Deletion",
        onDismiss = onDismiss,
        dismissOnScrimClick = !isDeleting,
        confirmContent = {
            TextButton(
                onClick = onConfirmDelete,
                enabled = confirmed && !isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(if (isDeleting) "Deleting..." else "Delete Forever")
            }
        },
        dismissContent = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text("Keep Account")
            }
        },
    ) {
        Text(
            "This action cannot be undone. Type DELETE below to permanently remove your cloud account " +
                "and synced cloud vault backups.",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it },
            label = { Text("Type DELETE to confirm") },
            singleLine = true,
            enabled = !isDeleting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ReauthBeforeDeleteDialog(
    account: AccountState.SignedIn?,
    isDeleting: Boolean,
    errorMessage: String?,
    onVerifyGoogle: () -> Unit,
    onVerifyPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val showPasswordOption = account?.hasPasswordProvider == true
    val showGoogleOption = account?.hasGoogleProvider != false

    ArchivalFormModalOverlay(
        title = "Verify Identity to Delete",
        onDismiss = onDismiss,
        dismissOnScrimClick = !isDeleting,
        confirmContent = {},
        dismissContent = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text("Cancel")
            }
        },
    ) {
        Text(
            text =
            "For your security, please re-confirm your sign-in before we delete your cloud backups " +
                "and account.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        if (showGoogleOption) {
            Button(
                onClick = onVerifyGoogle,
                enabled = !isDeleting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Verify with Google")
            }
        }
        if (showPasswordOption) {
            ReauthPasswordSection(
                password = password,
                onPasswordChange = { password = it },
                passwordVisible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
                isDeleting = isDeleting,
                onVerifyPassword = { onVerifyPassword(password) },
            )
        }
    }
}

@Composable
private fun ReauthPasswordSection(
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onToggleVisible: () -> Unit,
    isDeleting: Boolean,
    onVerifyPassword: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text("Current Password") },
        singleLine = true,
        enabled = !isDeleting,
        visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector =
                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(
        onClick = onVerifyPassword,
        enabled = !isDeleting && password.isNotBlank(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(if (isDeleting) "Deleting..." else "Verify Password & Delete")
    }
}

@Composable
internal fun ArchivalFormModalOverlay(
    title: String,
    onDismiss: () -> Unit,
    confirmContent: @Composable () -> Unit,
    dismissContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnScrimClick: Boolean = true,
    bodyContent: @Composable () -> Unit,
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    Box(
        modifier =
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = { if (dismissOnScrimClick) onDismiss() },
            ).statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            shadowElevation = 6.dp,
            modifier =
            Modifier
                .widthIn(min = 280.dp, max = 420.dp)
                .fillMaxWidth()
                .clickable(interactionSource = cardInteraction, indication = null, onClick = {}),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                )
                bodyContent()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissContent()
                    confirmContent()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolicyDocumentSheet(
    doc: PolicyDocumentType,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (title, body) =
        when (doc) {
            PolicyDocumentType.PRIVACY_POLICY ->
                "Privacy Policy" to PRIVACY_POLICY_COPY
            PolicyDocumentType.TERMS_OF_SERVICE ->
                "Terms of Service" to TERMS_OF_SERVICE_COPY
            PolicyDocumentType.OPEN_SOURCE_LICENSES ->
                "Open-Source Licenses" to OPEN_SOURCE_LICENSES_COPY
        }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            HorizontalDivider()
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    }
}

private val PRIVACY_POLICY_COPY =
    """
    KeepBill Vault is built offline-first so your receipts, warranties, serial numbers, and proof photos stay on your device under your control.

    1. Local On-Device Storage
    • All captured receipts, enhanced thermal images, product photos, warranty deadlines, and full-text search indexes are stored locally on your device.
    • On-device thermal image enhancement, PDF Claim Packet generation, and semantic search run completely offline without sending receipt photos to external servers.

    2. FOSS vs. Google Play Builds
    • FOSS builds (F-Droid / IzzyOnDroid / GitHub Releases) include zero analytics, zero advertising SDKs, zero Firebase/Play Services, and zero internet permissions.
    • Google Play builds support optional user-initiated cloud backup using Firebase Authentication and an isolated Cloud Firestore vault database. Cloud sync never activates unless you explicitly sign in and trigger Sync Now.

    3. Account Deletion & Data Portability
    • Export your complete archive anytime as portable ZIP, CSV, or JSON files from Claims & Tax.
    • In Google Play builds, you may delete your cloud account and all synced cloud vault documents directly from Settings -> Account & Cloud Sync -> Delete Account.
    """.trimIndent()

private val TERMS_OF_SERVICE_COPY =
    """
    KeepBill Vault is open-source software licensed under the Apache License, Version 2.0.

    1. Personal Record Keeping
    KeepBill helps organize store receipts, return windows, warranty dates, and claim packets. Always retain original receipts or verify merchant return and warranty terms directly with the seller or manufacturer.

    2. Your Data Responsibility
    Local vaults live on your device. Please keep regular portable backups (ZIP/JSON) or use optional Cloud Sync before resetting or replacing your device.

    3. Pro Capabilities & Subscriptions
    Core receipt storage, thermal enhancement, reminders, Claim Packet PDFs, and portable exports remain unlimited and free. Optional Pro capabilities on Google Play may be offered via Google Play Billing and managed through your Google Play account subscriptions.
    """.trimIndent()

private val OPEN_SOURCE_LICENSES_COPY =
    """
    KeepBill Vault — Apache License 2.0
    https://github.com/maansinghsidhu/keepbill-vault

    Built with open-source libraries & typefaces:
    • Kotlin & Kotlinx Coroutines / Serialization — Apache 2.0
    • AndroidX Jetpack Compose, Material 3, Navigation, Room, DataStore, CameraX, Glance, WorkManager — Apache 2.0
    • DM Serif Display, Inter, and JetBrains Mono typefaces — SIL Open Font License 1.1
    """.trimIndent()
