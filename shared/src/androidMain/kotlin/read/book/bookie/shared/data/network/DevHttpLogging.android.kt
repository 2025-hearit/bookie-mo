package read.book.bookie.shared.data.network

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import kotlin.time.TimeSource

private const val LOG_TAG = "BookieHttp"
private const val MAX_BODY_BYTES = 8_192L
private val prettyJson = Json { prettyPrint = true }

internal fun devHttpClient(
    config: ApiConfig,
    configure: HttpClientConfig<*>.() -> Unit,
): HttpClient =
    HttpClient(OkHttp) {
        configure(this)
        engine {
            addInterceptor(
                DevHttpLoggingInterceptor(config.baseUrl.toHttpUrl()) {
                    Log.d(
                        LOG_TAG,
                        it,
                    )
                },
            )
        }
    }

internal class DevHttpLoggingInterceptor(
    private val apiUrl: HttpUrl,
    private val log: (String) -> Unit,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isBookieApi(request.url)) return chain.proceed(request)

        val call = "${request.method} ${request.url.encodedPath}"
        val start = TimeSource.Monotonic.markNow()
        val logPayload = canLogBody(request.url)
        log("--> $call")
        if (logPayload) {
            logBody("--> $call body") {
                val body = request.body ?: return@logBody null
                if (!body
                        .contentType()
                        .isJson() || body.isDuplex() || body.isOneShot()
                ) {
                    return@logBody null
                }
                if (body.contentLength() !in 1..MAX_BODY_BYTES) return@logBody null
                Buffer().also(body::writeTo).readUtf8()
            }
        }

        val response =
            try {
                chain.proceed(request)
            } catch (error: IOException) {
                log("<-- $call ${error.javaClass.simpleName} (${start.elapsedNow().inWholeMilliseconds}ms)")
                throw error
            }
        log("<-- ${response.code} $call (${start.elapsedNow().inWholeMilliseconds}ms)")
        if (logPayload && canLogBody(response.request.url)) {
            logBody("<-- $call body") {
                val body = response.body
                if (!body
                        .contentType()
                        .isJson() || body.contentLength() > MAX_BODY_BYTES
                ) {
                    return@logBody null
                }
                response.peekBody(MAX_BODY_BYTES + 1).use { preview ->
                    if (preview.contentLength() <= MAX_BODY_BYTES) preview.string() else null
                }
            }
        }
        return response
    }

    private fun isBookieApi(url: HttpUrl): Boolean =
        url.scheme == apiUrl.scheme && url.host == apiUrl.host && url.port == apiUrl.port &&
            url.encodedPath.startsWith(
                "/v1/",
            )

    private fun canLogBody(url: HttpUrl): Boolean = isBookieApi(url) && url.pathSegments.getOrNull(1) != "auth"

    private inline fun logBody(
        label: String,
        read: () -> String?,
    ) {
        val formatted =
            try {
                val body = read() ?: return
                val json = prettyJson.parseToJsonElement(body).redactSecrets()
                prettyJson.encodeToString(JsonElement.serializer(), json)
            } catch (_: IOException) {
                return
            } catch (_: SerializationException) {
                return
            }
        log(label)
        formatted.chunked(1_000).forEach(log)
    }
}

private fun MediaType?.isJson(): Boolean = this != null && (subtype == "json" || subtype.endsWith("+json"))

private fun JsonElement.redactSecrets(): JsonElement =
    when (this) {
        is JsonObject -> {
            JsonObject(
                mapValues { (key, value) ->
                    if (key.isSensitiveKey()) {
                        JsonPrimitive(
                            "***",
                        )
                    } else {
                        value.redactSecrets()
                    }
                },
            )
        }

        is JsonArray -> {
            JsonArray(map { it.redactSecrets() })
        }

        is JsonPrimitive -> {
            this
        }
    }

private fun String.isSensitiveKey(): Boolean {
    val key = lowercase().replace("_", "").replace("-", "")
    return key.endsWith("url") ||
        key.contains("token") ||
        key.contains("password") ||
        key.contains("secret") ||
        key.contains("credential") ||
        key in setOf("authorization", "cookie", "setcookie")
}
