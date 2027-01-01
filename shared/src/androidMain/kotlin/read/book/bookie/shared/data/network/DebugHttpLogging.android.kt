package read.book.bookie.shared.data.network

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import kotlin.time.TimeSource

private const val LOG_TAG = "BookieHttp"

internal fun createDebugLoggingHttpClient(
    config: ApiConfig,
    configure: HttpClientConfig<*>.() -> Unit,
): HttpClient =
    HttpClient(OkHttp) {
        configure(this)
        engine {
            addInterceptor(
                DebugHttpLoggingInterceptor(config.baseUrl.toHttpUrl()) {
                    Log.d(
                        LOG_TAG,
                        it,
                    )
                },
            )
        }
    }

internal class DebugHttpLoggingInterceptor(
    private val apiUrl: HttpUrl,
    private val log: (String) -> Unit,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isBookieApi(request.url)) return chain.proceed(request)

        val call = "${request.method} ${request.url.encodedPath}"
        val start = TimeSource.Monotonic.markNow()
        val logAuthBody = isAuthDiagnosticRequest(request.method, request.url.encodedPath)
        log("--> $call")
        val maskedRequest =
            if (logAuthBody) {
                readLogBody {
                    val body = request.body ?: return@readLogBody null
                    if (!body.contentType()?.subtype.isJsonLogContent() || body.isDuplex() || body.isOneShot()) {
                        return@readLogBody null
                    }
                    if (body.contentLength() !in 1..AUTH_LOG_MAX_BODY_BYTES) return@readLogBody null
                    maskAuthRequest(Buffer().also(body::writeTo).readUtf8())
                }
            } else {
                null
            }
        maskedRequest?.let { logBody("--> $call", it.body) }

        val response =
            try {
                chain.proceed(request)
            } catch (error: IOException) {
                log("<-- $call ${error.javaClass.simpleName} (${start.elapsedNow().inWholeMilliseconds}ms)")
                throw error
            }
        log("<-- ${response.code} $call (${start.elapsedNow().inWholeMilliseconds}ms)")
        if (logAuthBody && isBookieApi(response.request.url) && response.request.url.encodedPath == request.url.encodedPath) {
            val body = response.body
            val subtype = body.contentType()?.subtype
            if (subtype.isJsonLogContent() && body.contentLength() <= AUTH_LOG_MAX_BODY_BYTES) {
                val maskedResponse =
                    readLogBody {
                        response.peekBody(AUTH_LOG_MAX_BODY_BYTES + 1).use { preview ->
                            if (preview.contentLength() > AUTH_LOG_MAX_BODY_BYTES) return@readLogBody null
                            maskAuthResponse(
                                preview.string(),
                                response.code in 400..599 && subtype == "problem+json",
                                maskedRequest,
                            )
                        }
                    }
                maskedResponse?.let { logBody("<-- $call", it) }
            }
        }
        return response
    }

    private fun isBookieApi(url: HttpUrl): Boolean =
        url.scheme == apiUrl.scheme && url.host == apiUrl.host && url.port == apiUrl.port &&
            url.encodedPath.startsWith(
                "/v1/",
            )

    private fun logBody(
        label: String,
        body: String,
    ) {
        log("$label body")
        body.chunked(1_000).forEach(log)
    }

    private inline fun <T> readLogBody(read: () -> T?): T? =
        try {
            read()
        } catch (_: IOException) {
            null
        }
}
