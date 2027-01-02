package read.book.bookie.shared.data.network

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

private val okHttpClientFactory: HttpClientFactory = { _, configure -> HttpClient(OkHttp, configure) }

internal val createDebugLoggingHttpClient: HttpClientFactory =
    okHttpClientFactory.withApiRequestLogging { message ->
        Log.d("BookieHttp", message.removePrefix("BookieHttp "))
    }
