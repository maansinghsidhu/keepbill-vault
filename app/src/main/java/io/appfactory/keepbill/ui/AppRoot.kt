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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.ui.components.ProPreviewSheet
import io.appfactory.keepbill.ui.screens.capture.CaptureScreen
import io.appfactory.keepbill.ui.screens.claims.ClaimsTaxScreen
import io.appfactory.keepbill.ui.screens.settings.SettingsScreen
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState
import io.appfactory.keepbill.ui.screens.vault.VaultScreen
import io.appfactory.keepbill.ui.theme.AppFactoryTheme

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

@Composable
fun AppRoot(
    state: KeepBillUiState,
    widthSizeClass: WindowWidthSizeClass,
    onAction: (KeepBillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    UndoDeleteSnackbarEffect(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = onAction,
    )

    BackHandler(enabled = state.selectedItemId != null || state.currentDestination != KeepBillDestination.VAULT) {
        if (state.selectedItemId != null) {
            onAction(KeepBillAction.SelectItem(null))
        } else {
            onAction(KeepBillAction.Navigate(KeepBillDestination.VAULT))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {},
            floatingActionButton = {
                if (state.currentDestination == KeepBillDestination.VAULT) {
                    FloatingActionButton(
                        onClick = { onAction(KeepBillAction.Navigate(KeepBillDestination.CAPTURE)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = "Quick Snap Receipt")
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

        // Top-aligned status banner keeps bottom Capture/Vault CTAs clear of transient feedback.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 560.dp),
        )
    }

    if (state.showProSheet) {
        ProPreviewSheet(
            currentTier = state.tier,
            isBillingLive = state.isBillingLive,
            onToggleTier = { next -> onAction(KeepBillAction.SetPreviewTier(next)) },
            onDismiss = { onAction(KeepBillAction.SetShowProSheet(false)) },
        )
    }
}

@Composable
private fun UndoDeleteSnackbarEffect(
    state: KeepBillUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (KeepBillAction) -> Unit,
) {
    LaunchedEffect(state.statusSequence, state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            val isUndoableDelete = state.lastDeletedItem != null
            val result =
                snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = if (isUndoableDelete) "Undo" else null,
                )
            onAction(KeepBillAction.DismissStatus)
            if (result == SnackbarResult.ActionPerformed && isUndoableDelete) {
                onAction(KeepBillAction.RestoreDeletedItem)
            } else if (isUndoableDelete) {
                onAction(KeepBillAction.DismissUndoDelete)
            }
        }
    }
}

@Composable
private fun KeepBillBottomBar(
    current: KeepBillDestination,
    onNavigate: (KeepBillDestination) -> Unit,
) {
    NavigationBar {
        KeepBillDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = current == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                label = { Text(dest.label) },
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
            NavigationRailItem(
                selected = current == dest,
                onClick = { onNavigate(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                label = { Text(dest.label) },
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
