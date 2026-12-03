package io.appfactory.keepbill

import android.content.Context
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.platform.AccountAuthRepository
import io.appfactory.keepbill.platform.EntitlementRepository
import io.appfactory.keepbill.platform.InAppReviewHelper
import io.appfactory.keepbill.platform.LocalPreviewEntitlementRepository
import io.appfactory.keepbill.platform.PlatformProviders
import io.appfactory.keepbill.platform.ReceiptOcrEngine
import io.appfactory.keepbill.platform.VaultRemoteServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lightweight manual dependency container anchored to application lifetime.
 */
class AppContainer(
    context: Context,
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val appContext = context.applicationContext

    val database: KeepBillDatabase by lazy { KeepBillDatabase.getInstance(appContext) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val vaultRepository: VaultRepository by lazy { VaultRepository(appContext, database) }
    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext, appScope)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformProviders.createAccountAuthRepository(appContext, appScope)
    }
    val receiptOcrEngine: ReceiptOcrEngine by lazy { PlatformProviders.createReceiptOcrEngine() }
    val remoteServices: VaultRemoteServices by lazy { PlatformProviders.createRemoteServices(appContext) }
    val inAppReviewHelper: InAppReviewHelper by lazy { PlatformProviders.createInAppReviewHelper() }
}
