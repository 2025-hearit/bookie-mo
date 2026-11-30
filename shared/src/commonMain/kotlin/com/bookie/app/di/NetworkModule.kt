package com.bookie.app.di

import com.bookie.app.data.auth.AuthApi
import com.bookie.app.data.auth.AuthSession
import com.bookie.app.data.book.BookApi
import com.bookie.app.data.network.apiHttpClient
import com.bookie.app.data.network.plainHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** 토큰을 붙이지 않는 클라이언트 (로그인, 장 파일) */
internal val PlainClient = named("plain")

/** 토큰을 붙이는 `/v1` API 클라이언트 */
internal val ApiClient = named("api")

/** 통신: HTTP 클라이언트, 로그인, API */
internal val networkModule =
    module {
        single(PlainClient) { plainHttpClient() }
        single { AuthApi(get(PlainClient)) }
        single { AuthSession(get(), get()) }
        single(ApiClient) { apiHttpClient(get()) }
        single { BookApi(client = get(ApiClient), fileClient = get(PlainClient)) }
    }
