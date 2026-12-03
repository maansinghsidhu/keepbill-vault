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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.R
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
            title = { Text(stringResource(R.string.dialog_logout_title)) },
            text = {
                Text(stringResource(R.string.dialog_logout_body))
            },
            confirmButton = {
                TextButton(onClick = { onAction(KeepBillAction.SignOut) }) {
                    Text(stringResource(R.string.dialog_logout_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(KeepBillAction.SetLogoutConfirmOpen(false)) }) {
                    Text(stringResource(R.string.dialog_logout_dismiss))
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
        title = { Text(stringResource(R.string.dialog_delete_step1_title)) },
        text = {
            Text(stringResource(R.string.dialog_delete_step1_body))
        },
        confirmButton = {
            TextButton(
                onClick = onContinue,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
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
        title = stringResource(R.string.dialog_delete_step2_title),
        onDismiss = onDismiss,
        dismissOnScrimClick = !isDeleting,
        confirmContent = {
            TextButton(
                onClick = onConfirmDelete,
                enabled = confirmed && !isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(
                    stringResource(
                        if (isDeleting) R.string.dialog_delete_step2_deleting else R.string.dialog_delete_step2_confirm,
                    ),
                )
            }
        },
        dismissContent = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text(stringResource(R.string.dialog_delete_step2_keep))
            }
        },
    ) {
        Text(
            stringResource(R.string.dialog_delete_step2_body),
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it },
            label = { Text(stringResource(R.string.dialog_delete_step2_label)) },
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
        title = stringResource(R.string.dialog_reauth_title),
        onDismiss = onDismiss,
        dismissOnScrimClick = !isDeleting,
        confirmContent = {},
        dismissContent = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        Text(
            text = stringResource(R.string.dialog_reauth_body),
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
                Text(stringResource(R.string.dialog_reauth_google))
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
        label = { Text(stringResource(R.string.dialog_reauth_password_label)) },
        singleLine = true,
        enabled = !isDeleting,
        visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector =
                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (passwordVisible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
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
        Text(
            stringResource(
                if (isDeleting) R.string.dialog_delete_step2_deleting else R.string.dialog_reauth_password_btn,
            ),
        )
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
    val (titleRes, bodyRes) =
        when (doc) {
            PolicyDocumentType.PRIVACY_POLICY ->
                R.string.settings_privacy_policy_title to R.string.policy_privacy_body
            PolicyDocumentType.TERMS_OF_SERVICE ->
                R.string.settings_terms_title to R.string.policy_terms_body
            PolicyDocumentType.OPEN_SOURCE_LICENSES ->
                R.string.settings_licenses_title to R.string.policy_licenses_body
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
            Text(stringResource(titleRes), style = MaterialTheme.typography.headlineSmall)
            HorizontalDivider()
            Text(
                stringResource(bodyRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}
