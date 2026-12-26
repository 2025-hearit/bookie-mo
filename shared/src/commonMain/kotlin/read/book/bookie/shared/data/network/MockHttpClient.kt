package read.book.bookie.shared.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode

internal val mockHttpClientFactory: HttpClientFactory = { _, configure ->
    HttpClient(MockEngine) {
        configure(this)
        engine {
            addHandler { request ->
                respondError(
                    HttpStatusCode.NotFound,
                    "No mock response configured for ${request.method.value} ${request.url.encodedPath}",
                )
            }
        }
    }
}
