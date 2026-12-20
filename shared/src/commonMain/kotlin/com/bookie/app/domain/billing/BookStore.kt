package com.bookie.app.domain.billing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 책 한 권 상품.
 *
 * @param price 스토어 가격. 스토어에서 받지 못했으면 null (그때는 살 수 없다)
 * @param owned 지금 가진 책 (개발 서버의 grant-all 포함)
 * @param pending 결제를 기다리는 구매가 있다
 */
data class BookOffer(
    val book: String,
    val productId: String,
    val title: String,
    val price: String?,
    val owned: Boolean,
    val pending: Boolean,
)

/**
 * @param purchasingBook 구매 창을 열었거나 백엔드에 보내는 중인 책
 * @param storeAvailable 기기 스토어에서 가격을 받았는가. false 면 구매 버튼을 막는다
 */
data class BookStoreState(
    val offers: List<BookOffer> = emptyList(),
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val purchasingBook: String? = null,
    val restoring: Boolean = false,
    val storeAvailable: Boolean = true,
) {
    val ownedBooks: Set<String> get() = offers.filter { it.owned }.mapTo(mutableSetOf()) { it.book }

    fun offer(book: String): BookOffer? = offers.firstOrNull { it.book == book }
}

/** 백엔드(우리 서버) 실패. 문구는 화면이 고른다. */
enum class BillingError {
    /** 서버에 닿지 못했다. */
    Network,

    /** 400: 모르는 상품, Google 에 없는 토큰. 같은 증거를 다시 보내지 않는다. */
    Rejected,

    /** 409: 다른 계정으로 산 구매 */
    OtherAccount,

    /** 503 등 5xx: 서버가 스토어에 닿지 못함. 잠시 뒤 다시(앱을 다시 열 때 복원이 다시 보낸다) */
    ServerUnavailable,

    /** 로그인이 끊겼다. */
    SignedOut,

    /** 이 책을 산 구매가 취소·환불됐다. */
    Revoked,

    /** 받은 응답을 읽지 못했다. */
    InvalidResponse,
}

sealed interface BookStoreEvent {
    /** 샀다. 책이 바로 열린다. */
    data class Purchased(
        val book: String,
    ) : BookStoreEvent

    /** 결제를 기다린다. 결제가 끝나면 열린다. */
    data class Pending(
        val book: String,
    ) : BookStoreEvent

    /** 복원이 끝났다. [restoredBooks] 는 새로 열린 책 */
    data class Restored(
        val restoredBooks: Set<String>,
    ) : BookStoreEvent

    data object Canceled : BookStoreEvent

    data class StoreFailed(
        val failure: StoreFailure,
    ) : BookStoreEvent

    data class ServerFailed(
        val error: BillingError,
    ) : BookStoreEvent
}

/**
 * 책 구매. 상품 목록·가격, 구매, 복원, 내가 가진 책.
 *
 * 구매 흐름 (bookie-backend `docs/api-plan.md` 결제, ADR 0009):
 * 1. `GET /v1/store/products` 의 product_id 로 스토어 가격을 받는다.
 * 2. 구매 창(계정 표시 = `/v1/me` id) → 결제됨·대기 모두 `POST /v1/purchases/google` 로 보낸다. acknowledge 는 서버가 한다.
 * 3. 앱을 열 때·로그인 뒤 스토어의 구매 전부를 `POST /v1/purchases/restore` 로 보낸다.
 * 4. 가진 책은 `GET /v1/store/products` 의 `owned` 가 기준이다 (환불되면 서버가 잠근다).
 */
interface BookStore {
    val state: StateFlow<BookStoreState>

    val events: Flow<BookStoreEvent>

    /** 상품과 가진 책을 서버·스토어에서 다시 받는다. */
    suspend fun refresh()

    /** 구매 창을 연다. 결과는 [events] 와 [state] 로 온다. */
    suspend fun buy(book: String)

    /**
     * 스토어의 구매를 서버에 다시 보내고 가진 책을 맞춘다.
     *
     * @param quiet 앱을 열 때처럼 사용자가 누르지 않았으면 true. 실패를 알리지 않는다
     */
    suspend fun restore(quiet: Boolean = false)
}
