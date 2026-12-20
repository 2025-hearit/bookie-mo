package com.bookie.app.data.billing

import com.bookie.app.domain.billing.BillingError
import com.bookie.app.domain.billing.BookOffer
import com.bookie.app.domain.billing.BookStore
import com.bookie.app.domain.billing.BookStoreEvent
import com.bookie.app.domain.billing.BookStoreState
import com.bookie.app.domain.billing.StoreBilling
import com.bookie.app.domain.billing.StoreBillingException
import com.bookie.app.domain.billing.StoreFailure
import com.bookie.app.domain.billing.StorePlatform
import com.bookie.app.domain.billing.StorePurchase
import com.bookie.app.domain.billing.StorePurchaseUpdate
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * [BookStore] 구현. 기기 스토어([StoreBilling])와 백엔드([BillingApi])를 잇는다.
 *
 * @param accountId 구매 창에 넣을 우리 사용자 id(`/v1/me` 의 `id`). 로그인하지 않았으면 null
 * @param scope 스토어 알림([StoreBilling.updates])을 받는 동안 살아 있는 범위 (ViewModel 의 scope)
 */
internal class DefaultBookStore(
    private val api: BillingApi,
    private val billing: StoreBilling,
    private val accountId: suspend () -> String?,
    scope: CoroutineScope,
) : BookStore {
    private val mutableState = MutableStateFlow(BookStoreState())
    override val state: StateFlow<BookStoreState> = mutableState.asStateFlow()

    // 화면이 하나만 받는다. 화면이 잠깐 없어도(회전) 버리지 않게 채널에 둔다.
    private val eventChannel = Channel<BookStoreEvent>(Channel.BUFFERED)
    override val events: Flow<BookStoreEvent> = eventChannel.receiveAsFlow()

    private val lock = Mutex()

    /** 지금 서버에 보내는 증거. 같은 구매를 동시에 두 번 보내지 않는다 */
    private val inFlight = mutableSetOf<String>()

    /** 서버가 400 으로 거절한 증거. 이 실행 동안 다시 보내지 않는다 */
    private val rejected = mutableSetOf<String>()

    /** 결제 대기 중인 책. 상품 목록을 다시 받아도 유지한다 */
    private val pendingBooks = MutableStateFlow<Set<String>>(emptySet())

    private var prices: Map<String, String> = emptyMap()

    init {
        scope.launch { billing.updates.collect { onStoreUpdate(it) } }
    }

    override suspend fun refresh() {
        refresh(quiet = false)
    }

    private suspend fun refresh(quiet: Boolean) {
        mutableState.update { it.copy(loading = true) }
        try {
            val products = api.products(billing.platform.apiValue)
            val details =
                try {
                    billing.productDetails(products.map { it.productId })
                } catch (e: StoreBillingException) {
                    null
                }
            if (details != null) prices = details.mapValues { it.value.formattedPrice }
            val owned = products.filter { it.owned }.mapTo(mutableSetOf()) { it.book }
            pendingBooks.update { it - owned }
            val pending = pendingBooks.value
            mutableState.update { current ->
                current.copy(
                    offers =
                        products.map {
                            BookOffer(
                                book = it.book,
                                productId = it.productId,
                                title = it.title,
                                price = prices[it.productId],
                                owned = it.owned,
                                pending = it.book in pending,
                            )
                        },
                    loaded = true,
                    storeAvailable = details != null,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!quiet) send(BookStoreEvent.ServerFailed(e.toBillingError()))
        } finally {
            mutableState.update { it.copy(loading = false) }
        }
    }

    override suspend fun buy(book: String) {
        if (!mutableState.value.loaded) refresh(quiet = false)
        val current = mutableState.value
        val offer = current.offer(book) ?: return
        if (offer.owned || current.purchasingBook != null) return
        val userId =
            try {
                accountId()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send(BookStoreEvent.ServerFailed(e.toBillingError()))
                return
            }
        if (userId == null) {
            send(BookStoreEvent.ServerFailed(BillingError.SignedOut))
            return
        }
        mutableState.update { it.copy(purchasingBook = book) }
        val failure = billing.launchPurchase(offer.productId, userId) ?: return
        mutableState.update { it.copy(purchasingBook = null) }
        onStoreFailure(failure)
    }

    override suspend fun restore(quiet: Boolean) {
        if (mutableState.value.restoring) return
        mutableState.update { it.copy(restoring = true) }
        try {
            val before = mutableState.value.ownedBooks
            val purchases =
                try {
                    billing.ownedPurchases()
                } catch (e: StoreBillingException) {
                    if (!quiet) send(BookStoreEvent.StoreFailed(e.failure))
                    emptyList()
                }
            val toSend = lock.withLock { purchases.filter { it.evidence !in rejected && it.evidence !in inFlight } }
            var otherAccount = false
            toSend.chunked(BillingApi.MAX_RESTORE).forEach { chunk ->
                val result = api.restore(chunk.toRestoreRequest())
                result.purchases
                    .filter { it.state == PurchaseDto.PENDING }
                    .forEach { p -> pendingBooks.update { it + p.book } }
                result.errors.forEach { error ->
                    when (error.status) {
                        400 -> lock.withLock { chunk.filter { it.productId == error.productId }.mapTo(rejected) { it.evidence } }
                        409 -> otherAccount = true
                    }
                }
            }
            refresh(quiet)
            val restored = mutableState.value.ownedBooks - before
            if (otherAccount && !quiet) send(BookStoreEvent.ServerFailed(BillingError.OtherAccount))
            if (!quiet || restored.isNotEmpty()) send(BookStoreEvent.Restored(restored))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!quiet) send(BookStoreEvent.ServerFailed(e.toBillingError()))
        } finally {
            mutableState.update { it.copy(restoring = false) }
        }
    }

    private suspend fun onStoreUpdate(update: StorePurchaseUpdate) {
        when (update) {
            is StorePurchaseUpdate.Purchases -> {
                update.purchases.forEach { submit(it) }
            }

            StorePurchaseUpdate.Canceled -> {
                mutableState.update { it.copy(purchasingBook = null) }
                send(BookStoreEvent.Canceled)
            }

            is StorePurchaseUpdate.Failed -> {
                mutableState.update { it.copy(purchasingBook = null) }
                onStoreFailure(update.failure)
            }
        }
    }

    private suspend fun onStoreFailure(failure: StoreFailure) {
        // 스토어는 가졌다는데 서버가 모르면(보내기 전에 앱이 꺼짐 등) 복원으로 서버에 알린다.
        if (failure == StoreFailure.AlreadyOwned) {
            restore(quiet = false)
        } else {
            send(BookStoreEvent.StoreFailed(failure))
        }
    }

    /** 결제됨·결제 대기 모두 서버에 보낸다. acknowledge 는 서버가 한다(앱은 하지 않는다). */
    private suspend fun submit(purchase: StorePurchase) {
        val fresh =
            lock.withLock {
                purchase.evidence !in rejected && inFlight.add(purchase.evidence)
            }
        if (!fresh) return
        try {
            val result =
                when (billing.platform) {
                    StorePlatform.Android -> api.submitGoogle(purchase.productId, purchase.evidence)
                    StorePlatform.Ios -> api.submitApple(purchase.evidence)
                }
            applyPurchase(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = e.toBillingError()
            if (error == BillingError.Rejected) lock.withLock { rejected += purchase.evidence }
            send(BookStoreEvent.ServerFailed(error))
        } finally {
            lock.withLock { inFlight -= purchase.evidence }
            mutableState.update { state ->
                val purchasing = state.purchasingBook?.let(state::offer)
                if (purchasing == null || purchasing.productId == purchase.productId) state.copy(purchasingBook = null) else state
            }
        }
    }

    private suspend fun applyPurchase(result: PurchaseDto) {
        when {
            result.state == PurchaseDto.PURCHASED && result.owned -> {
                pendingBooks.update { it - result.book }
                markOffer(result.book) { it.copy(owned = true, pending = false) }
                send(BookStoreEvent.Purchased(result.book))
            }

            result.state == PurchaseDto.PENDING -> {
                pendingBooks.update { it + result.book }
                markOffer(result.book) { it.copy(pending = true) }
                send(BookStoreEvent.Pending(result.book))
            }

            else -> {
                // 취소·환불된 구매. 다른 구매로 가졌을 수 있으니 서버 기준으로 다시 맞춘다.
                pendingBooks.update { it - result.book }
                send(BookStoreEvent.ServerFailed(BillingError.Revoked))
                refresh(quiet = true)
            }
        }
    }

    private fun markOffer(
        book: String,
        change: (BookOffer) -> BookOffer,
    ) {
        mutableState.update { state -> state.copy(offers = state.offers.map { if (it.book == book) change(it) else it }) }
    }

    private suspend fun send(event: BookStoreEvent) {
        eventChannel.send(event)
    }

    private fun List<StorePurchase>.toRestoreRequest(): RestoreRequest =
        when (billing.platform) {
            StorePlatform.Android -> RestoreRequest(google = map { GooglePurchaseRequest(it.productId, it.evidence) })
            StorePlatform.Ios -> RestoreRequest(apple = map { it.evidence })
        }
}

/** 통신·응답 예외를 화면이 고를 수 있는 [BillingError] 로. 원래 메시지에는 토큰이 들어갈 수 있어 옮기지 않는다. */
internal fun Throwable.toBillingError(): BillingError =
    when (this) {
        is IOException -> {
            BillingError.Network
        }

        is ClientRequestException -> {
            when (response.status.value) {
                401 -> BillingError.SignedOut
                409 -> BillingError.OtherAccount
                else -> BillingError.Rejected
            }
        }

        is ServerResponseException -> {
            BillingError.ServerUnavailable
        }

        is ResponseException -> {
            BillingError.Rejected
        }

        else -> {
            BillingError.InvalidResponse
        }
    }
