package io.appfactory.keepbill.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.keepbill.R
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.components.ArchivalPerforatedRule
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState

@Composable
fun AuthScreen(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AuthTopBar(onBack = { onAction(KeepBillAction.DismissAuthScreen) })
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AuthScreenBody(
                        state = state,
                        activity = activity,
                        displayName = displayName,
                        onDisplayNameChange = { displayName = it },
                        email = email,
                        onEmailChange = { email = it },
                        password = password,
                        onPasswordChange = { password = it },
                        passwordVisible = passwordVisible,
                        onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                        onAction = onAction,
                    )
                }
            }
        }

        if (state.showForgotPasswordDialog) {
            ForgotPasswordDialog(
                initialEmail = email,
                isBusy = state.isAuthBusy,
                onDismiss = { onAction(KeepBillAction.SetForgotPasswordOpen(false)) },
                onSubmit = { targetEmail -> onAction(KeepBillAction.SendPasswordReset(targetEmail)) },
            )
        }
    }
}

@Composable
private fun AuthScreenBody(
    state: KeepBillUiState,
    activity: Activity?,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    onAction: (KeepBillAction) -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthBrandHero(isSignUp = state.authIsSignUp, isCloudLive = state.isFirebaseConfigured)
        AuthModeSelector(
            isSignUp = state.authIsSignUp,
            onSelectMode = { signUp -> onAction(KeepBillAction.SetAuthMode(signUp)) },
        )
        AuthStatusBanners(errorMessage = state.authErrorMessage, noticeMessage = state.authNoticeMessage)
        Button(
            onClick = { onAction(KeepBillAction.SignIn(activity)) },
            enabled = !state.isAuthBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            if (state.isAuthBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                stringResource(R.string.auth_continue_google),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AuthOrDivider()
        AuthEmailPasswordForm(
            isSignUp = state.authIsSignUp,
            isBusy = state.isAuthBusy,
            displayName = displayName,
            onDisplayNameChange = onDisplayNameChange,
            email = email,
            onEmailChange = {
                onEmailChange(it)
                if (state.authErrorMessage != null) onAction(KeepBillAction.ClearAuthMessages)
            },
            password = password,
            onPasswordChange = {
                onPasswordChange(it)
                if (state.authErrorMessage != null) onAction(KeepBillAction.ClearAuthMessages)
            },
            passwordVisible = passwordVisible,
            onTogglePasswordVisible = onTogglePasswordVisible,
            onForgotPassword = { onAction(KeepBillAction.SetForgotPasswordOpen(true)) },
            onSubmit = {
                if (state.authIsSignUp) {
                    onAction(KeepBillAction.SignUpWithEmail(displayName, email, password))
                } else {
                    onAction(KeepBillAction.SignInWithEmail(email, password))
                }
            },
        )
        OutlinedButton(
            onClick = { onAction(KeepBillAction.DismissAuthScreen) },
            enabled = !state.isAuthBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(R.string.auth_continue_without_account),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.auth_cd_back))
        }
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.auth_continue_offline))
        }
    }
}

@Composable
private fun AuthBrandHero(
    isSignUp: Boolean,
    isCloudLive: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArchivalVaultSealCanvas()
        Text(
            text =
            stringResource(
                if (isSignUp) R.string.auth_hero_title_signup else R.string.auth_hero_title_signin,
            ),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        val subtitle =
            stringResource(
                if (isCloudLive) R.string.auth_hero_sub_live else R.string.auth_hero_sub_preview,
            )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ArchivalVaultSealCanvas() {
    val trayColor = MaterialTheme.colorScheme.surfaceContainerLow
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val sealColor = MaterialTheme.colorScheme.secondary
    val amberColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = Modifier.size(width = 128.dp, height = 84.dp)) {
        val w = size.width
        val h = size.height
        // Archival cabinet folder base
        drawRoundRect(
            color = trayColor,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.84f, h * 0.72f),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        )
        // Thermal receipt card tucked into vault
        drawRoundRect(
            color = cardColor,
            topLeft = Offset(w * 0.16f, h * 0.08f),
            size = Size(w * 0.68f, h * 0.62f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(w * 0.16f, h * 0.08f),
            size = Size(w * 0.68f, h * 0.62f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        // Ledger lines on receipt
        for (lineFrac in listOf(0.24f, 0.37f, 0.50f)) {
            drawLine(
                color = borderColor,
                start = Offset(w * 0.24f, h * lineFrac),
                end = Offset(w * 0.62f, h * lineFrac),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        // Embossed Forest-Teal & Amber Vault Seal
        val sealCenter = Offset(w * 0.66f, h * 0.60f)
        drawCircle(color = amberColor.copy(alpha = 0.25f), radius = 18.dp.toPx(), center = sealCenter)
        drawCircle(color = primaryColor, radius = 14.dp.toPx(), center = sealCenter)
        val checkPath =
            Path().apply {
                moveTo(sealCenter.x - 5.dp.toPx(), sealCenter.y)
                lineTo(sealCenter.x - 1.dp.toPx(), sealCenter.y + 4.dp.toPx())
                lineTo(sealCenter.x + 6.dp.toPx(), sealCenter.y - 4.dp.toPx())
            }
        drawPath(
            path = checkPath,
            color = sealColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun AuthModeSelector(
    isSignUp: Boolean,
    onSelectMode: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = !isSignUp,
            onClick = { onSelectMode(false) },
            label = {
                Text(stringResource(R.string.auth_tab_signin), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f),
        )
        FilterChip(
            selected = isSignUp,
            onClick = { onSelectMode(true) },
            label = {
                Text(stringResource(R.string.auth_tab_signup), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AuthStatusBanners(
    errorMessage: String?,
    noticeMessage: String?,
) {
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    if (!noticeMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = noticeMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AuthOrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArchivalPerforatedRule(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ArchivalPerforatedRule(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AuthEmailPasswordForm(
    isSignUp: Boolean,
    isBusy: Boolean,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier =
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isSignUp) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text(stringResource(R.string.auth_field_display_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.auth_field_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.auth_field_password)) },
                supportingText = if (isSignUp) {
                    { Text(stringResource(R.string.auth_password_hint)) }
                } else {
                    null
                },
                singleLine = true,
                visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisible) {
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isSignUp) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onForgotPassword, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.auth_forgot_password))
                    }
                }
            }
            OutlinedButton(
                onClick = onSubmit,
                enabled = !isBusy && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (isSignUp) R.string.auth_submit_signup else R.string.auth_submit_signin,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    ArchivalFormModalOverlay(
        title = stringResource(R.string.auth_reset_title),
        onDismiss = onDismiss,
        confirmContent = {
            TextButton(
                onClick = { onSubmit(resetEmail) },
                enabled = !isBusy && resetEmail.isNotBlank(),
            ) {
                Text(stringResource(R.string.auth_reset_send))
            }
        },
        dismissContent = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        Text(
            text = stringResource(R.string.auth_reset_desc),
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = resetEmail,
            onValueChange = { resetEmail = it },
            label = { Text(stringResource(R.string.auth_field_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
