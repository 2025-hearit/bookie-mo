package com.bookie.app.presentation.store

import com.bookie.app.domain.billing.BillingError
import com.bookie.app.domain.billing.BookStoreEvent
import com.bookie.app.domain.billing.StoreFailure

/** 구매 화면에 한 줄로 보여 줄 안내. 문구는 `strings_store.xml` */
internal enum class StoreMessage {
    Purchased,
    Pending,
    Restored,
    NothingRestored,
    StoreUnavailable,
    StoreNetwork,
    ProductUnavailable,
    StoreMisconfigured,
    StoreUnknown,
    ServerNetwork,
    Rejected,
    OtherAccount,
    ServerUnavailable,
    SignedOut,
    Revoked,
    InvalidResponse,
}

/** 사용자가 창을 닫은 것(취소)은 알리지 않는다. */
internal fun BookStoreEvent.toMessage(): StoreMessage? =
    when (this) {
        is BookStoreEvent.Purchased -> {
            StoreMessage.Purchased
        }

        is BookStoreEvent.Pending -> {
            StoreMessage.Pending
        }

        is BookStoreEvent.Restored -> {
            if (restoredBooks.isEmpty()) StoreMessage.NothingRestored else StoreMessage.Restored
        }

        BookStoreEvent.Canceled -> {
            null
        }

        is BookStoreEvent.StoreFailed -> {
            when (failure) {
                StoreFailure.Unavailable -> StoreMessage.StoreUnavailable

                StoreFailure.Network -> StoreMessage.StoreNetwork

                StoreFailure.ProductUnavailable -> StoreMessage.ProductUnavailable

                StoreFailure.Developer -> StoreMessage.StoreMisconfigured

                // 이미 가진 상품은 저장소가 복원으로 처리하므로 여기까지 오지 않는다.
                StoreFailure.AlreadyOwned, StoreFailure.Unknown -> StoreMessage.StoreUnknown
            }
        }

        is BookStoreEvent.ServerFailed -> {
            when (error) {
                BillingError.Network -> StoreMessage.ServerNetwork
                BillingError.Rejected -> StoreMessage.Rejected
                BillingError.OtherAccount -> StoreMessage.OtherAccount
                BillingError.ServerUnavailable -> StoreMessage.ServerUnavailable
                BillingError.SignedOut -> StoreMessage.SignedOut
                BillingError.Revoked -> StoreMessage.Revoked
                BillingError.InvalidResponse -> StoreMessage.InvalidResponse
            }
        }
    }

/** 성공 안내인가. 화면이 색을 고를 때 쓴다. */
internal val StoreMessage.isSuccess: Boolean
    get() = this == StoreMessage.Purchased || this == StoreMessage.Restored || this == StoreMessage.NothingRestored
