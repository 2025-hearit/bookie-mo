package com.bookie.app.domain.billing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * 결제를 아직 붙이지 않은 플랫폼용. 상품은 보이지만 살 수 없다.
 *
 * TODO(#10): iOS 는 StoreKit 2 로 [StoreBilling] 을 구현한다.
 *  `Product.products(for:)` → `purchase(options: [.appAccountToken(UUID(userId))])` →
 *  `.verified(transaction)` 의 `jwsRepresentation` 을 [StorePurchase.evidence] 로, 서버에 보낸 뒤 `transaction.finish()`.
 *  복원은 `Transaction.currentEntitlements`. 서버 쪽(`POST /v1/purchases/apple`)은 이미 있다.
 */
class UnavailableStoreBilling(
    override val platform: StorePlatform,
) : StoreBilling {
    override val updates: Flow<StorePurchaseUpdate> = emptyFlow()

    override suspend fun productDetails(productIds: List<String>): Map<String, StoreProductDetails> =
        throw StoreBillingException(StoreFailure.Unavailable)

    override suspend fun launchPurchase(
        productId: String,
        accountId: String,
    ): StoreFailure = StoreFailure.Unavailable

    override suspend fun ownedPurchases(): List<StorePurchase> = emptyList()
}
