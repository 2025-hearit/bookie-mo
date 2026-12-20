package com.bookie.app.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.bookie.app.domain.billing.StoreBilling
import com.bookie.app.domain.billing.StoreBillingException
import com.bookie.app.domain.billing.StoreFailure
import com.bookie.app.domain.billing.StorePlatform
import com.bookie.app.domain.billing.StoreProductDetails
import com.bookie.app.domain.billing.StorePurchase
import com.bookie.app.domain.billing.StorePurchaseUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Google Play 결제 (Play Billing Library). 앱 전체에서 하나만 두고 연결을 계속 쓴다([get]).
 *
 * - 연결: 처음 쓸 때 [BillingClient.startConnection]. 끊기면 다음 호출에서 다시 연결한다.
 * - 결제 대기(PENDING) 구매를 받도록 `enablePendingPurchases(enableOneTimeProducts)` 를 켠다.
 * - acknowledge 는 하지 않는다. 서버(`POST /v1/purchases/google`)가 Play Developer API 로 확인하며 한다.
 *   서버가 3일 안에 acknowledge 하지 못하면 Google 이 자동 환불하므로, 앱은 열릴 때마다 복원으로 다시 보낸다.
 * - 구매 창은 Activity 가 있어야 열려서 [attach] 로 지금 Activity 를 약하게 잡는다.
 */
internal class PlayStoreBilling private constructor(
    context: Context,
) : StoreBilling,
    PurchasesUpdatedListener {
    override val platform: StorePlatform = StorePlatform.Android

    // 받는 쪽(로그인한 뒤의 BookStoreViewModel)이 느려도 버리지 않게 버퍼를 둔다.
    // 받는 쪽이 아예 없을 때(로그아웃 상태) 온 알림은 버려지지만, 다음 로그인·앱 시작의 복원이 다시 보낸다.
    private val mutableUpdates = MutableSharedFlow<StorePurchaseUpdate>(extraBufferCapacity = 16)
    override val updates: Flow<StorePurchaseUpdate> = mutableUpdates.asSharedFlow()

    private val client: BillingClient =
        BillingClient
            .newBuilder(context.applicationContext)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()

    private val connectLock = Mutex()

    /** 구매 창을 열려면 [ProductDetails] 가 있어야 한다. [productDetails] 에서 받은 것을 둔다 */
    private val detailsCache = mutableMapOf<String, ProductDetails>()

    @Volatile
    private var activity: WeakReference<Activity>? = null

    fun attach(activity: Activity) {
        this.activity = WeakReference(activity)
    }

    override fun onPurchasesUpdated(
        result: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        val update =
            when (result.responseCode) {
                BillingResponseCode.OK -> StorePurchaseUpdate.Purchases(purchases.orEmpty().flatMap { it.toStorePurchases() })
                BillingResponseCode.USER_CANCELED -> StorePurchaseUpdate.Canceled
                else -> StorePurchaseUpdate.Failed(result.responseCode.toStoreFailure())
            }
        mutableUpdates.tryEmit(update)
    }

    override suspend fun productDetails(productIds: List<String>): Map<String, StoreProductDetails> {
        if (productIds.isEmpty()) return emptyMap()
        connect()
        val params =
            QueryProductDetailsParams
                .newBuilder()
                .setProductList(
                    productIds.map {
                        QueryProductDetailsParams.Product
                            .newBuilder()
                            .setProductId(it)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build()
                    },
                ).build()
        val details =
            suspendCancellableCoroutine { cont ->
                // Billing 8: 두 번째 인자는 QueryProductDetailsResult (가져온 것 + 가져오지 못한 것)
                client.queryProductDetailsAsync(params) { result, queried ->
                    if (!cont.isActive) return@queryProductDetailsAsync
                    if (result.responseCode == BillingResponseCode.OK) {
                        cont.resume(queried.productDetailsList)
                    } else {
                        cont.resumeWithException(StoreBillingException(result.responseCode.toStoreFailure()))
                    }
                }
            }
        synchronized(detailsCache) { details.forEach { detailsCache[it.productId] = it } }
        return details
            .mapNotNull { d -> d.oneTimePurchaseOfferDetails?.let { StoreProductDetails(d.productId, it.formattedPrice) } }
            .associateBy { it.productId }
    }

    override suspend fun launchPurchase(
        productId: String,
        accountId: String,
    ): StoreFailure? {
        val host = activity?.get()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return StoreFailure.Unavailable
        val details =
            try {
                cachedDetails(productId) ?: productDetails(listOf(productId)).let { cachedDetails(productId) }
            } catch (e: StoreBillingException) {
                return e.failure
            } ?: return StoreFailure.ProductUnavailable
        try {
            connect()
        } catch (e: StoreBillingException) {
            return e.failure
        }
        val params =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(
                    listOf(
                        BillingFlowParams.ProductDetailsParams
                            .newBuilder()
                            .setProductDetails(details)
                            .build(),
                    ),
                )
                // 서버가 구매의 obfuscatedExternalAccountId 와 보내는 사용자가 같은지 본다 (다르면 409).
                .setObfuscatedAccountId(accountId)
                .build()
        val result = withContext(Dispatchers.Main) { client.launchBillingFlow(host, params) }
        return if (result.responseCode == BillingResponseCode.OK) null else result.responseCode.toStoreFailure()
    }

    private fun cachedDetails(productId: String): ProductDetails? = synchronized(detailsCache) { detailsCache[productId] }

    override suspend fun ownedPurchases(): List<StorePurchase> {
        connect()
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        val purchases =
            suspendCancellableCoroutine { cont ->
                client.queryPurchasesAsync(params) { result, list ->
                    if (!cont.isActive) return@queryPurchasesAsync
                    if (result.responseCode == BillingResponseCode.OK) {
                        cont.resume(list)
                    } else {
                        cont.resumeWithException(StoreBillingException(result.responseCode.toStoreFailure()))
                    }
                }
            }
        return purchases.flatMap { it.toStorePurchases() }
    }

    private suspend fun connect() {
        connectLock.withLock {
            if (client.isReady) return
            suspendCancellableCoroutine { cont ->
                client.startConnection(
                    object : BillingClientStateListener {
                        override fun onBillingSetupFinished(result: BillingResult) {
                            if (!cont.isActive) return
                            if (result.responseCode == BillingResponseCode.OK) {
                                cont.resume(Unit)
                            } else {
                                cont.resumeWithException(StoreBillingException(result.responseCode.toStoreFailure()))
                            }
                        }

                        override fun onBillingServiceDisconnected() {
                            // 다음 호출의 connect() 가 다시 연결한다 (isReady == false).
                        }
                    },
                )
            }
        }
    }

    companion object {
        @Volatile
        private var instance: PlayStoreBilling? = null

        fun get(context: Context): PlayStoreBilling =
            instance ?: synchronized(this) {
                instance ?: PlayStoreBilling(context.applicationContext).also { instance = it }
            }
    }
}

/** 상품이 여럿인 구매는 없지만(책 한 권씩), 계약상 products 는 목록이라 상품마다 나눈다. 상태를 모르면 버린다 */
private fun Purchase.toStorePurchases(): List<StorePurchase> {
    val state =
        when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> StorePurchase.State.Purchased
            Purchase.PurchaseState.PENDING -> StorePurchase.State.Pending
            else -> return emptyList()
        }
    return products.map { StorePurchase(productId = it, evidence = purchaseToken, state = state) }
}

private fun Int.toStoreFailure(): StoreFailure =
    when (this) {
        BillingResponseCode.BILLING_UNAVAILABLE,
        BillingResponseCode.FEATURE_NOT_SUPPORTED,
        -> StoreFailure.Unavailable

        BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingResponseCode.SERVICE_DISCONNECTED,
        BillingResponseCode.NETWORK_ERROR,
        -> StoreFailure.Network

        BillingResponseCode.ITEM_ALREADY_OWNED -> StoreFailure.AlreadyOwned

        BillingResponseCode.ITEM_UNAVAILABLE -> StoreFailure.ProductUnavailable

        BillingResponseCode.DEVELOPER_ERROR -> StoreFailure.Developer

        else -> StoreFailure.Unknown
    }
