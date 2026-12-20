package com.bookie.app.domain.billing

import kotlinx.coroutines.flow.Flow

/** 어느 스토어인가. 백엔드 `GET /v1/store/products?platform=` 값과 같다. */
enum class StorePlatform(
    val apiValue: String,
) {
    /** Google Play 결제 (Play Billing Library) */
    Android("android"),

    /** App Store 인앱 결제 (StoreKit 2). 아직 구현하지 않았다. */
    Ios("ios"),
}

/**
 * 기기 스토어의 구매 하나.
 *
 * @param evidence 백엔드에 보내는 구매 증거. Google 은 purchase token, Apple 은 거래 JWS(`jwsRepresentation`)
 */
data class StorePurchase(
    val productId: String,
    val evidence: String,
    val state: State,
) {
    enum class State {
        /** 결제됨. 백엔드가 확인(acknowledge)하면 책이 열린다. */
        Purchased,

        /** 결제 대기 (현금·편의점 결제 등). 백엔드에 보내 두면 결제가 끝날 때 열린다. */
        Pending,
    }
}

/** 스토어가 구매 창 밖에서 알려 오는 것. Android 는 `PurchasesUpdatedListener` */
sealed interface StorePurchaseUpdate {
    /** 새로 샀거나, 대기 중이던 구매가 결제됐다. */
    data class Purchases(
        val purchases: List<StorePurchase>,
    ) : StorePurchaseUpdate

    /** 사용자가 구매 창을 닫았다. */
    data object Canceled : StorePurchaseUpdate

    data class Failed(
        val failure: StoreFailure,
    ) : StorePurchaseUpdate
}

/** 스토어(기기 쪽) 실패. 백엔드 실패는 [BillingError] */
enum class StoreFailure {
    /** 이 기기에서 결제를 쓸 수 없다 (Play 스토어 없음·로그인 안 됨·지원하지 않는 플랫폼). */
    Unavailable,

    /** 스토어에 닿지 못했다. */
    Network,

    /** 스토어 기준으로 이미 가진 상품이다. 복원하면 열린다. */
    AlreadyOwned,

    /** 스토어에 이 상품이 없다 (Play Console 에서 활성화하지 않음, 다른 국가 등). */
    ProductUnavailable,

    /** 앱 설정이 틀렸다 (서명·패키지 이름·상품 id). 개발팀이 고친다. */
    Developer,

    Unknown,
}

class StoreBillingException(
    val failure: StoreFailure,
    cause: Throwable? = null,
) : Exception(failure.name, cause)

/** 스토어에서 받은 상품 정보. 가격은 스토어 값만 쓴다(서버는 가격을 주지 않는다). */
data class StoreProductDetails(
    val productId: String,
    val formattedPrice: String,
)

/**
 * 기기의 스토어 결제. Android 는 `PlayStoreBilling`, iOS 는 StoreKit 2 로 만들 예정이다([UnavailableStoreBilling]).
 *
 * 구매 결과는 [launchPurchase] 의 반환이 아니라 [updates] 로 온다(스토어가 그렇게 알려 준다).
 * acknowledge·finish 는 앱이 하지 않는다. 백엔드가 검증하면서 한다(bookie-backend `docs/api-plan.md` 결제).
 */
interface StoreBilling {
    val platform: StorePlatform

    val updates: Flow<StorePurchaseUpdate>

    /**
     * 상품 정보(가격). 스토어에 없는 상품은 결과에서 빠진다.
     *
     * @throws StoreBillingException
     */
    suspend fun productDetails(productIds: List<String>): Map<String, StoreProductDetails>

    /**
     * 구매 창을 연다. 열었으면 null, 열지 못했으면 그 이유.
     *
     * @param accountId 우리 사용자 id(`GET /v1/me` 의 `id`). Google `obfuscatedAccountId`, Apple `appAccountToken`
     */
    suspend fun launchPurchase(
        productId: String,
        accountId: String,
    ): StoreFailure?

    /**
     * 이 스토어 계정이 가진 구매 전부(결제 대기 포함). 복원에 쓴다.
     *
     * @throws StoreBillingException
     */
    suspend fun ownedPurchases(): List<StorePurchase>
}
