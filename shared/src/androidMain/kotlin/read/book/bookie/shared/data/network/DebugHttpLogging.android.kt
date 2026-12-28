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
import kotlinx.serialization.json.intOrNull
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
private val redacted = JsonPrimitive("***")
private val jwtPattern = Regex("\\beyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b")
private val emailPattern = Regex("[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}")

internal fun debugHttpClient(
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
        val isAuthRequest = request.url.isAuthPath()
        var authRequestValues = emptyList<String>()
        log("--> $call")
        logBody(
            label = "--> $call body",
            sanitize = { json ->
                if (isAuthRequest) {
                    val fields = json as? JsonObject ?: return@logBody null
                    authRequestValues =
                        fields.values.mapNotNull { field ->
                            (field as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
                        }
                    JsonObject(fields.mapValues { redacted })
                } else {
                    json.redactSecrets()
                }
            },
        ) {
            val body = request.body ?: return@logBody null
            if (!body.contentType().isJson() || body.isDuplex() || body.isOneShot()) {
                return@logBody null
            }
            if (body.contentLength() !in 1..MAX_BODY_BYTES) return@logBody null
            Buffer().also(body::writeTo).readUtf8()
        }

        val response =
            try {
                chain.proceed(request)
            } catch (error: IOException) {
                log("<-- $call ${error.javaClass.simpleName} (${start.elapsedNow().inWholeMilliseconds}ms)")
                throw error
            }
        log("<-- ${response.code} $call (${start.elapsedNow().inWholeMilliseconds}ms)")
        if (isBookieApi(response.request.url)) {
            val isAuthResponse = isAuthRequest || response.request.url.isAuthPath()
            val isProblemResponse =
                response.code in 400..599 && response.body.contentType()?.subtype == "problem+json"
            logBody(
                label = "<-- $call body",
                sanitize = { json ->
                    if (isAuthResponse) {
                        json.redactAuthResponse(
                            isProblemResponse,
                            authRequestValues,
                        )
                    } else {
                        json.redactSecrets()
                    }
                },
            ) {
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

    private inline fun logBody(
        label: String,
        sanitize: (JsonElement) -> JsonElement?,
        read: () -> String?,
    ) {
        val formatted =
            try {
                val body = read() ?: return
                val json = sanitize(prettyJson.parseToJsonElement(body)) ?: return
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

private fun HttpUrl.isAuthPath(): Boolean = pathSegments.getOrNull(1) == "auth"

private fun JsonElement.redactAuthResponse(
    isProblemResponse: Boolean,
    requestValues: List<String>,
): JsonObject? {
    val fields = this as? JsonObject ?: return null
    return JsonObject(
        fields.mapValues { (key, value) ->
            when {
                key == "status" || key == "expires_in" -> {
                    if (value is JsonPrimitive && !value.isString && value.intOrNull != null) value else redacted
                }

                key == "token_type" && value == JsonPrimitive("Bearer") -> {
                    value
                }

                isProblemResponse && key == "detail" && value is JsonPrimitive && value.isString -> {
                    // 오류 문구에 포함된 요청 값도 로그에 남기기 전에 가린다.
                    val detail =
                        requestValues
                            .sortedByDescending(String::length)
                            .fold(value.content) { message, field ->
                                message.replace(field, "***")
                            }
                    JsonPrimitive(emailPattern.replace(jwtPattern.replace(detail, "***"), "***"))
                }

                else -> {
                    redacted
                }
            }
        },
    )
}

private fun JsonElement.redactSecrets(): JsonElement =
    when (this) {
        is JsonObject -> {
            JsonObject(
                mapValues { (key, value) ->
                    if (key.isSensitiveKey()) {
                        redacted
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
