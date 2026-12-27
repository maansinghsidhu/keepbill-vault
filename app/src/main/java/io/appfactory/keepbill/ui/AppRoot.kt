package io.appfactory.keepbill.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.keepbill.R
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.ui.screens.capture.CaptureScreen
import io.appfactory.keepbill.ui.screens.claims.ClaimsTaxScreen
import io.appfactory.keepbill.ui.screens.settings.AuthScreen
import io.appfactory.keepbill.ui.screens.settings.SettingsAccountAndPolicyDialogs
import io.appfactory.keepbill.ui.screens.settings.SettingsScreen
import io.appfactory.keepbill.ui.screens.settings.SubscriptionScreen
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.screens.vault.VaultScreen
import io.appfactory.keepbill.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CancellationException

@Composable
fun KeepBillApp(
    viewModel: KeepBillViewModel,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme =
        when (state.settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(activity, darkTheme) {
        if (activity != null) {
            val barStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            runCatching { activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle) }
        }
        onDispose {}
    }
    AppFactoryTheme(
        darkTheme = darkTheme,
        dynamicColor = state.settings.dynamicColor,
    ) {
        AppRoot(
            state = state,
            widthSizeClass = widthSizeClass,
            onAction = viewModel::onAction,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    state: KeepBillUiState,
    widthSizeClass: WindowWidthSizeClass,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val saveableStateHolder = rememberSaveableStateHolder()
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, state.isBillingLive) {
        if (!state.isBillingLive) return@DisposableEffect onDispose {}
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    onAction(KeepBillAction.RefreshEntitlements)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    UndoDeleteSnackbarEffect(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = onAction,
    )

    AppRootBackHandler(state = state, onAction = onAction)

    Box(modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        when {
            state.showAuthScreen -> AuthScreen(state = state, onAction = onAction)
            state.showProSheet -> SubscriptionScreen(state = state, onAction = onAction)
            else ->
                saveableStateHolder.SaveableStateProvider("main_scaffold") {
                    MainAppScaffold(
                        state = state,
                        useRail = useRail,
                        onAction = onAction,
                    )
                }
        }

        // Top-aligned status banner keeps bottom Capture/Vault CTAs clear of transient feedback,
        // while staying below top app bars on Auth and Subscription screens so Back stays clickable.
        val snackbarTopPadding = if (state.showAuthScreen || state.showProSheet) 64.dp else 8.dp
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(start = 16.dp, top = snackbarTopPadding, end = 16.dp, bottom = 8.dp)
                .widthIn(max = 560.dp),
        )

        SettingsAccountAndPolicyDialogs(state = state, onAction = onAction)
    }
}

@Composable
private fun MainAppScaffold(
    state: KeepBillUiState,
    useRail: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        snackbarHost = {},
        floatingActionButton = {
            if (state.currentDestination == KeepBillDestination.VAULT) {
                FloatingActionButton(
                    onClick = { onAction(KeepBillAction.Navigate(KeepBillDestination.CAPTURE)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        Icons.Outlined.DocumentScanner,
                        contentDescription = stringResource(R.string.cd_quick_snap_receipt),
                    )
                }
            }
        },
        bottomBar = {
            if (!useRail) {
                KeepBillBottomBar(current = state.currentDestination, onNavigate = {
                    onAction(KeepBillAction.Navigate(it))
                })
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useRail) {
                KeepBillNavRail(current = state.currentDestination, onNavigate = {
                    onAction(KeepBillAction.Navigate(it))
                })
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                KeepBillContentPane(state = state, useRail = useRail, onAction = onAction)
            }
        }
    }
}

@Composable
private fun AppRootBackHandler(
    state: KeepBillUiState,
    onAction: (KeepBillAction) -> Unit,
) {
    val backAction = resolveBackAction(state)
    val trapBusyDelete = state.isDeletingAccount && (state.showReauthDialog || state.deleteAccountStep > 0)
    BackHandler(enabled = trapBusyDelete || backAction != null) {
        backAction?.let(onAction)
    }
}

private fun resolveBackAction(state: KeepBillUiState): KeepBillAction? = when {
    state.activePolicyDoc != null -> KeepBillAction.OpenPolicyDocument(null)
    state.showReauthDialog -> if (state.isDeletingAccount) null else KeepBillAction.DismissReauthDialog
    state.deleteAccountStep > 0 -> if (state.isDeletingAccount) null else KeepBillAction.SetDeleteAccountStep(0)
    state.showLogoutConfirm -> KeepBillAction.SetLogoutConfirmOpen(false)
    state.showForgotPasswordDialog -> KeepBillAction.SetForgotPasswordOpen(false)
    state.showAuthScreen -> KeepBillAction.DismissAuthScreen
    state.showProSheet -> KeepBillAction.SetShowProSheet(false)
    state.selectedItemId != null -> KeepBillAction.SelectItem(null)
    state.currentDestination != KeepBillDestination.VAULT -> KeepBillAction.Navigate(KeepBillDestination.VAULT)
    else -> null
}

@Composable
private fun UndoDeleteSnackbarEffect(
    state: KeepBillUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (KeepBillAction) -> Unit,
) {
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(state.statusSequence, state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            val isUndoableDelete = state.lastDeletedItem != null
            try {
                val result =
                    snackbarHostState.showSnackbar(
                        message = msg,
                        actionLabel = if (isUndoableDelete) undoLabel else null,
                    )
                onAction(KeepBillAction.DismissStatus)
                if (result == SnackbarResult.ActionPerformed && isUndoableDelete) {
                    onAction(KeepBillAction.RestoreDeletedItem)
                } else if (isUndoableDelete) {
                    onAction(KeepBillAction.DismissUndoDelete)
                }
            } catch (cancelled: CancellationException) {
                if (isUndoableDelete) {
                    onAction(KeepBillAction.DismissUndoDelete)
                }
                throw cancelled
            }
        }
    }
}

@Composable
private fun KeepBillBottomBar(
    current: KeepBillDestination,
    onNavigate: (KeepBillDestination) -> Unit,
) {
    NavigationBar(
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    ) {
        KeepBillDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = current == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun KeepBillNavRail(
    current: KeepBillDestination,
    onNavigate: (KeepBillDestination) -> Unit,
) {
    NavigationRail(windowInsets = WindowInsets(0)) {
        KeepBillDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationRailItem(
                selected = current == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun KeepBillContentPane(
    state: KeepBillUiState,
    useRail: Boolean,
    onAction: (KeepBillAction) -> Unit,
) {
    Crossfade(targetState = state.currentDestination, label = "destinationCrossfade") { dest ->
        when (dest) {
            KeepBillDestination.VAULT ->
                VaultScreen(state = state, isExpandedWidth = useRail, onAction = onAction)
            KeepBillDestination.CAPTURE ->
                CaptureScreen(state = state, onAction = onAction)
            KeepBillDestination.CLAIMS_TAX ->
                ClaimsTaxScreen(state = state, onAction = onAction)
            KeepBillDestination.SETTINGS ->
                SettingsScreen(state = state, onAction = onAction)
        }
    }
}

private fun iconForDestination(dest: KeepBillDestination): ImageVector = when (dest) {
    KeepBillDestination.VAULT -> Icons.Outlined.Inventory2
    KeepBillDestination.CAPTURE -> Icons.Outlined.DocumentScanner
    KeepBillDestination.CLAIMS_TAX -> Icons.Outlined.PictureAsPdf
    KeepBillDestination.SETTINGS -> Icons.Outlined.Settings
}
