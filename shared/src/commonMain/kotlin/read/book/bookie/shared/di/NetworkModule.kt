package read.book.bookie.shared.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import read.book.bookie.shared.data.book.BookApi
import read.book.bookie.shared.data.conversation.api.ConversationApi
import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.apiHttpClient
import read.book.bookie.shared.data.network.plainHttpClient

/** 토큰을 붙이지 않는 클라이언트 (로그인, 장 파일) */
internal val PlainClient = named("plain")

/** 토큰을 붙이는 `/v1` API 클라이언트 */
internal val ApiClient = named("api")

/** 통신: 서버 설정, HTTP 클라이언트, API */
internal fun networkModule(
    httpClientFactory: HttpClientFactory,
    authenticateConversations: Boolean,
) = module {
    val conversationClient = if (authenticateConversations) ApiClient else PlainClient

    single { ApiConfig.Dev }
    single(PlainClient) { plainHttpClient(get(), factory = httpClientFactory) }
    single(ApiClient) { apiHttpClient(get(), get(), factory = httpClientFactory) }
    single { BookApi(client = get(ApiClient), fileClient = get(PlainClient)) }
    single { ConversationApi(client = get(conversationClient)) }
}
