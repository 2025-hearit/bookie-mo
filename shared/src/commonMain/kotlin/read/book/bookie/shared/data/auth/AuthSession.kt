package read.book.bookie.shared.data.auth

import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode

/** 저장된 토큰을 주고, 만료되면 갱신한다. 갱신이 거절되면 [authenticator] 로 다시 로그인한다. */
internal class AuthSession(
    private val api: AuthApi,
    private val authenticator: Authenticator,
    private val store: TokenStore,
) {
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

    private suspend fun signIn(): Tokens = authenticator.signIn().also(store::save)
}
