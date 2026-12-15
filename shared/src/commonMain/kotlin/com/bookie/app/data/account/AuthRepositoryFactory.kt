package com.bookie.app.data.account

import io.ktor.client.engine.HttpClientEngine

/** DI 가 없어 손으로 조립한다. #12 의 Koin `authModule` 이 들어오면 거기로 옮긴다. */
internal fun createAuthRepository(
    storage: TokenStorage,
    config: AuthConfig = AuthConfig.Dev,
    engine: HttpClientEngine? = null,
): DefaultAuthRepository =
    DefaultAuthRepository(
        api = AuthApi(plainAuthHttpClient(config, engine)),
        storage = storage,
        config = config,
        createAuthorizedClient = { source -> authorizedHttpClient(config, source, engine) },
    )
