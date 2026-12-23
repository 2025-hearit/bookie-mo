package read.book.bookie.shared.data.auth

import read.book.bookie.shared.data.network.ApiConfig

/** 저장된 토큰이 없거나 갱신이 거절됐을 때 새 토큰을 받는 방법. Google·Apple 로그인(#7)은 구현을 하나 더 둔다. */
internal fun interface Authenticator {
    suspend fun signIn(): Tokens
}

/** 개발용 로그인. 모든 기기가 같은 개발 계정을 쓴다. */
internal class DevAuthenticator(
    private val api: AuthApi,
    private val config: ApiConfig,
) : Authenticator {
    override suspend fun signIn(): Tokens = api.devLogin(config.devUserName).toTokens()
}

internal fun TokenResponse.toTokens() = Tokens(accessToken, refreshToken)
