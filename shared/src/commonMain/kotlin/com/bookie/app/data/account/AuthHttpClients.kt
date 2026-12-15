package com.bookie.app.data.account

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * 서버 설정. #12 의 `ApiConfig` 가 들어오면 그것으로 바꾼다.
 *
 * @param devUserName 개발용 로그인 이름. #12 와 같은 계정을 쓴다.
 */
internal data class AuthConfig(
    val baseUrl: String,
    val devUserName: String,
) {
    companion object {
        val Dev =
            AuthConfig(
                baseUrl = "https://bookie-backend-scivixadeq-du.a.run.app/",
                devUserName = "bookie-mo-dev",
            )
    }
}

/** 토큰을 주고 갱신하는 쪽. [DefaultAuthRepository] 가 구현한다. */
internal interface BearerTokenSource {
    /** 저장한 토큰. 로그인하지 않았으면 null */
    suspend fun loadTokens(): StoredSession?

    /**
     * 401 을 받았을 때 부른다. 새 토큰을 주거나, 갱신이 거절되면 로그아웃하고 null 을 준다.
     *
     * @param rejectedRefreshToken 401 을 받은 요청이 쓰던 refresh token
     */
    suspend fun refreshTokens(rejectedRefreshToken: String?): StoredSession?
}

/** 계약: 같은 버전 안에서 필드가 늘 수 있으므로 모르는 필드는 무시한다. */
internal val AuthJson = Json { ignoreUnknownKeys = true }

/** 토큰을 붙이지 않는 클라이언트. 로그인·갱신·로그아웃에 쓴다. */
internal fun plainAuthHttpClient(
    config: AuthConfig,
    engine: HttpClientEngine? = null,
): HttpClient = httpClient(engine) { common(config) }

/** 토큰을 붙이고, 401 이면 [source] 로 한 번 갱신해 다시 보내는 클라이언트 */
internal fun authorizedHttpClient(
    config: AuthConfig,
    source: BearerTokenSource,
    engine: HttpClientEngine? = null,
): HttpClient =
    httpClient(engine) {
        common(config)
        install(Auth) {
            bearer {
                loadTokens { source.loadTokens()?.toBearerTokens() }
                refreshTokens { source.refreshTokens(oldTokens?.refreshToken)?.toBearerTokens() }
                sendWithoutRequest { true }
            }
        }
    }

private fun StoredSession.toBearerTokens() = BearerTokens(accessToken, refreshToken)

private fun HttpClientConfig<*>.common(config: AuthConfig) {
    expectSuccess = true
    install(ContentNegotiation) { json(AuthJson) }
    // 개발 서버는 요청이 없으면 꺼져 있어 첫 응답이 늦다.
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 30_000
    }
    defaultRequest { url(config.baseUrl) }
}

private fun httpClient(
    engine: HttpClientEngine?,
    config: HttpClientConfig<*>.() -> Unit,
): HttpClient = if (engine == null) HttpClient { config() } else HttpClient(engine) { config() }
