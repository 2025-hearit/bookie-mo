package com.bookie.app

import com.bookie.app.data.account.DefaultAuthRepository
import com.bookie.app.data.billing.BillingApi
import com.bookie.app.data.billing.DefaultBookStore
import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthState
import com.bookie.app.domain.billing.BookStore
import com.bookie.app.domain.billing.StoreBilling
import kotlinx.coroutines.CoroutineScope
import kotlinx.io.IOException

/**
 * 책 구매에 필요한 것. 플랫폼 진입점이 만든다 (Android: `createAndroidAppBilling`). iOS 는 아직 없다(StoreKit 2 예정).
 */
class AppBilling internal constructor(
    internal val createStore: (CoroutineScope) -> BookStore,
)

/** [auth] 의 토큰 클라이언트로 서버를, [billing] 으로 기기 스토어를 쓰는 [AppBilling] */
internal fun createAppBilling(
    auth: DefaultAuthRepository,
    billing: StoreBilling,
): AppBilling =
    AppBilling { scope ->
        DefaultBookStore(
            api = BillingApi(auth.authorizedClient),
            billing = billing,
            accountId = { auth.currentUserId() },
            scope = scope,
        )
    }

/**
 * 구매 창에 넣을 우리 사용자 id (`GET /v1/me` 의 `id`). 저장한 계정에 없으면 서버에서 받는다.
 * 로그인이 끊겼으면 null, 서버에 닿지 못하면 [IOException] (저장소가 '연결 안 됨'으로 알린다).
 */
private suspend fun DefaultAuthRepository.currentUserId(): String? {
    (authState.value as? AuthState.SignedIn)?.account?.id?.let { return it }
    return try {
        fetchAccount().id
    } catch (e: AuthError.Network) {
        throw IOException("계정을 확인하지 못했어요", e)
    } catch (_: AuthError) {
        null
    }
}
