package read.book.bookie.shared.data.auth

import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import read.book.bookie.shared.domain.common.DataError

/**
 * 저장된 토큰을 주고, 만료되면 갱신한다.
 * 갱신이 거절되면 개발용 로그인은 [authenticator] 로 다시 로그인하고, 실제 계정은 [expired] 로 알린다.
 */
internal class AuthSession(
    private val api: AuthApi,
    private val authenticator: Authenticator,
    private val store: TokenStore,
) {
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    fun isSignedIn(): Boolean = store.isRealAccount && store.load() != null

    suspend fun load(): Tokens = store.load() ?: signIn()

    /** refresh token 은 한 번 쓰면 바뀌므로 응답의 새 토큰을 바로 저장한다. */
    suspend fun refresh(refreshToken: String?): Tokens {
        if (refreshToken == null) return signIn()
        return try {
            api.refresh(refreshToken).toTokens().also(store::save)
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.Unauthorized) throw e
            store.clear()
            signIn()
        }
    }

    /** 실제 계정(Apple 등)으로 로그인한 토큰을 저장한다. */
    fun start(tokens: Tokens) {
        store.save(tokens)
        store.isRealAccount = true
    }

    /** 실제 계정의 흔적을 지운다. 지울 것이 있었으면 true */
    fun endAccount(): Boolean {
        if (!store.isRealAccount) return false
        store.clear()
        store.isRealAccount = false
        return true
    }

    private suspend fun signIn(): Tokens {
        // 실제 계정을 쓰던 사람을 모두가 함께 쓰는 개발 계정으로 바꾸면 안 된다.
        if (store.isRealAccount) {
            _expired.tryEmit(Unit)
            throw DataError.Http(HttpStatusCode.Unauthorized.value)
        }
        return authenticator.signIn().also(store::save)
    }
}
