package read.book.bookie.shared.data.auth

import read.book.bookie.shared.data.network.ApiConfig

/** 로그인하지 않은 사람의 토큰을 받는 방법. 실제 계정은 [DefaultAuthRepository] 로 로그인한다. */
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
