package io.appfactory.keepbill

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.platform.BillingPlanOption
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.KeepBillViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

internal fun resetTestEnvironment(container: AppContainer) {
    runBlocking {
        container.database.keepBillDao().deleteAllItems()
        container.entitlementRepository.selectPlan(BillingPlanOption.YEARLY)
        container.entitlementRepository.setPreviewTier(AppTier.FREE)
        container.accountAuthRepository.signOut()
        container.preferencesRepository.setThemeMode(ThemeMode.SYSTEM)
        container.preferencesRepository.setDynamicColor(false)
        container.preferencesRepository.setDefaultCurrency("USD")
        container.preferencesRepository.setAlerts30d(true)
        container.preferencesRepository.setAlerts7d(true)
        container.preferencesRepository.setHapticFeedback(true)
    }
}

internal fun ViewModelStore.createKeepBillViewModel(
    app: Application,
    container: AppContainer,
): KeepBillViewModel {
    clear()
    val factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = KeepBillViewModel(app, container) as T
        }
    return ViewModelProvider(this, factory)["keepbill_test_vm", KeepBillViewModel::class.java]
}

internal fun tearDownTestEnvironment(
    container: AppContainer,
    scope: CoroutineScope? = null,
    viewModelStore: ViewModelStore? = null,
) {
    runCatching { viewModelStore?.clear() }
    runCatching { scope?.cancel() }
    runCatching { Shadows.shadowOf(Looper.getMainLooper()).idle() }
    awaitExecutorIdle(container.database.transactionExecutor)
    awaitExecutorIdle(container.database.queryExecutor)
    runCatching { Shadows.shadowOf(Looper.getMainLooper()).idle() }
    runCatching { container.database.close() }
    KeepBillDatabase.closeAndResetForTests()
}

private fun awaitExecutorIdle(executor: Executor) {
    val latch = CountDownLatch(1)
    runCatching {
        executor.execute { latch.countDown() }
        latch.await(2, TimeUnit.SECONDS)
    }
}

internal fun ComposeTestRule.scrollLazyColumnTo(
    text: String,
    substring: Boolean = false,
) {
    onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text, substring = substring))
}

internal fun ComposeTestRule.scrollLazyColumnTo(matcher: SemanticsMatcher) {
    onNode(hasScrollToIndexAction()).performScrollToNode(matcher)
}

internal fun ComposeTestRule.waitUntilWithIdle(
    timeoutMs: Long = 10_000L,
    diagnostics: (() -> String)? = null,
    condition: () -> Boolean,
) {
    val deadlineNs = System.nanoTime() + timeoutMs * 1_000_000L
    while (true) {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(20L, TimeUnit.MILLISECONDS)
        mainClock.advanceTimeByFrame()
        waitForIdle()
        if (condition()) return
        if (System.nanoTime() >= deadlineNs) {
            val roots = onAllNodes(isRoot())
            val count = runCatching { roots.fetchSemanticsNodes().size }.getOrDefault(0)
            val tree =
                (0 until count).joinToString("\n--- ROOT ---\n") { idx ->
                    runCatching { roots[idx].printToString() }.getOrDefault("<err>")
                }
            val extra = diagnostics?.invoke()?.let { "\nState: $it" }.orEmpty()
            throw AssertionError("Condition still not satisfied after ${timeoutMs}ms$extra\nRoots:\n$tree")
        }
        Thread.sleep(20L)
    }
}

internal fun ComposeTestRule.waitForNode(
    matcher: SemanticsMatcher,
    timeoutMs: Long = 8_000L,
) {
    waitUntilWithIdle(timeoutMs) {
        onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }
}

internal fun ComposeTestRule.waitForText(
    text: String,
    substring: Boolean = false,
    timeoutMs: Long = 8_000L,
) {
    waitUntilWithIdle(timeoutMs) {
        onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
    }
}

internal fun ComposeTestRule.dismissDetailSheetIfOpen(viewModel: KeepBillViewModel) {
    if (viewModel.uiState.value.selectedItemId != null) {
        runOnUiThread {
            viewModel.onAction(KeepBillAction.SelectItem(null))
        }
        waitUntilWithIdle(5_000L) {
            viewModel.uiState.value.selectedItemId == null &&
                onAllNodesWithText("Generate 1-Tap Claim Packet PDF")
                    .fetchSemanticsNodes()
                    .isEmpty()
        }
    }
}

internal fun createTempPngUri(
    context: Context,
    fileName: String,
): Uri {
    val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportsDir, fileName)
    val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
    Canvas(bmp).drawColor(Color.WHITE)
    FileOutputStream(outFile).use { stream ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bmp.recycle()
    return Uri.fromFile(outFile)
}

internal fun vaultMediaFileCount(app: Application): Int {
    val dir = File(app.filesDir, "vault_media")
    return dir.listFiles()?.size ?: 0
}
