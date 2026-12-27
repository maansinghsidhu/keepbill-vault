package io.appfactory.keepbill.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope

object PlatformProviders {
    fun createAccountAuthRepository(
        context: Context,
        appScope: CoroutineScope,
    ): AccountAuthRepository = PlatformAccountAuthRepository(context, appScope)

    fun createReceiptOcrEngine(): ReceiptOcrEngine = PlatformReceiptOcrEngine()

    fun createRemoteServices(context: Context): VaultRemoteServices = PlatformVaultRemoteServices(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(
        context: Context,
        appScope: CoroutineScope,
    ): EntitlementRepository = PlatformEntitlementRepository(context, appScope)
}
