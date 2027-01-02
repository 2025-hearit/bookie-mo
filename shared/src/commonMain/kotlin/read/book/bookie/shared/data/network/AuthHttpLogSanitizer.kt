package read.book.bookie.shared.data.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal const val AUTH_LOG_MAX_BODY_BYTES = 8_192L

private val authDiagnosticPaths = setOf("/v1/auth/google", "/v1/auth/apple", "/v1/auth/refresh", "/v1/auth/logout")
private val prettyJson = Json { prettyPrint = true }
private val redacted = JsonPrimitive("***")
private val jwtPattern = Regex("\\beyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b")
private val emailPattern = Regex("[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}")

internal fun isAuthDiagnosticRequest(
    method: String,
    path: String,
): Boolean = method == "POST" && path in authDiagnosticPaths

internal fun String?.isJsonLogContent(): Boolean = this != null && (this == "json" || endsWith("+json"))

internal class MaskedAuthRequest(
    val body: String,
    private val requestValues: List<String>,
) {
    fun maskErrorDetail(detail: String): JsonPrimitive {
        // 서버 오류에 원래 요청 값이 포함될 수 있다.
        val masked =
            requestValues
                .sortedByDescending(String::length)
                .fold(detail) { text, value -> text.replace(value, "***") }
        return JsonPrimitive(emailPattern.replace(jwtPattern.replace(masked, "***"), "***"))
    }
}

internal fun maskAuthRequest(body: String): MaskedAuthRequest? {
    val fields = parseObject(body) ?: return null
    val requestValues =
        fields.values.mapNotNull { field ->
            (field as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
        }
    return MaskedAuthRequest(JsonObject(fields.mapValues { redacted }).formatted(), requestValues)
}

internal fun maskAuthResponse(
    body: String,
    isProblemResponse: Boolean,
    request: MaskedAuthRequest?,
): String? {
    val fields = parseObject(body) ?: return null
    return JsonObject(
        fields.mapValues { (key, value) ->
            when {
                key == "status" || key == "expires_in" -> {
                    if (value is JsonPrimitive && !value.isString && value.intOrNull != null) value else redacted
                }

                key == "token_type" && value == JsonPrimitive("Bearer") -> {
                    value
                }

                isProblemResponse && request != null && key == "detail" && value is JsonPrimitive && value.isString -> {
                    request.maskErrorDetail(value.content)
                }

                else -> {
                    redacted
                }
            }
        },
    ).formatted()
}

private fun parseObject(body: String): JsonObject? =
    try {
        prettyJson.parseToJsonElement(body) as? JsonObject
    } catch (_: SerializationException) {
        null
    }

private fun JsonObject.formatted(): String = prettyJson.encodeToString(JsonObject.serializer(), this)
