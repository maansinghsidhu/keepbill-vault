package io.appfactory.keepbill.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope

object PlatformProviders {
    fun createAccountAuthRepository(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") appScope: CoroutineScope,
    ): AccountAuthRepository = PlatformAccountAuthRepository()

    fun createReceiptOcrEngine(): ReceiptOcrEngine = PlatformReceiptOcrEngine()

    fun createRemoteServices(context: Context): VaultRemoteServices = PlatformVaultRemoteServices(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(
        context: Context,
        appScope: CoroutineScope,
    ): EntitlementRepository = LocalPreviewEntitlementRepository(context, appScope)
}
