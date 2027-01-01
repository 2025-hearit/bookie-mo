package read.book.bookie.shared.data.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import read.book.bookie.shared.data.auth.AuthSession

/** 계약: 같은 버전 안에서 필드가 늘 수 있으므로 모르는 필드는 무시한다. */
internal val BookieJson = Json { ignoreUnknownKeys = true }

internal typealias HttpClientFactory = (ApiConfig, HttpClientConfig<*>.() -> Unit) -> HttpClient

internal val defaultHttpClientFactory: HttpClientFactory = { _, configure -> HttpClient(configure) }

internal fun engineHttpClientFactory(engine: HttpClientEngineFactory<*>): HttpClientFactory = { _, configure ->
    HttpClient(engine, configure)
}

/**
 * 토큰을 붙이지 않는 클라이언트. 로그인과 장 파일(서명 URL)에 쓴다.
 * 장 파일은 다른 호스트에 있으므로 우리 토큰이 나가면 안 된다.
 */
internal fun plainHttpClient(
    config: ApiConfig,
    engine: HttpClientEngine? = null,
    factory: HttpClientFactory = defaultHttpClientFactory,
): HttpClient = httpClient(config, engine, factory) { common(config) }

/** `/v1` API 클라이언트. 토큰을 붙이고, 401 이면 토큰을 새로 받아 한 번 더 보낸다. */
internal fun apiHttpClient(
    config: ApiConfig,
    session: AuthSession,
    engine: HttpClientEngine? = null,
    factory: HttpClientFactory = defaultHttpClientFactory,
): HttpClient =
    httpClient(config, engine, factory) {
        common(config)
        install(Auth) {
            bearer {
                loadTokens { session.load().let { BearerTokens(it.accessToken, it.refreshToken) } }
                refreshTokens {
                    session
                        .refresh(oldTokens?.refreshToken)
                        .let { BearerTokens(it.accessToken, it.refreshToken) }
                }
                sendWithoutRequest { true }
            }
        }
    }

private fun HttpClientConfig<*>.common(config: ApiConfig) {
    expectSuccess = true
    install(ContentNegotiation) { json(BookieJson) }
    // 개발 서버는 요청이 없으면 꺼져 있어 첫 응답이 늦다.
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 30_000
    }
    defaultRequest { url(config.baseUrl) }
}

private fun httpClient(
    config: ApiConfig,
    engine: HttpClientEngine?,
    factory: HttpClientFactory,
    configure: HttpClientConfig<*>.() -> Unit,
): HttpClient = if (engine == null) factory(config, configure) else HttpClient(engine, configure)
