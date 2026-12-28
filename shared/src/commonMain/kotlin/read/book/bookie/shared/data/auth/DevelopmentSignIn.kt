package read.book.bookie.shared.data.auth

import read.book.bookie.shared.data.network.ApiConfig

/** 개발용 세션에서 토큰이 없을 때 자동으로 로그인한다. */
internal fun interface DevelopmentSignIn {
    suspend fun signIn(): Tokens
}

/** 개발용 로그인. 모든 기기가 같은 개발 계정을 쓴다. */
internal class BackendDevelopmentSignIn(
    private val authApi: AuthApi,
    private val config: ApiConfig,
) : DevelopmentSignIn {
    override suspend fun signIn(): Tokens = authApi.signInForDevelopment(config.devUserName).toTokens()
}

internal fun TokenResponse.toTokens() = Tokens(accessToken, refreshToken, user?.id)
