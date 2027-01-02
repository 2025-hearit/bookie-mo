package read.book.bookie.shared.data.network

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal const val AUTH_LOG_MAX_BODY_BYTES = 8_192L

private val redacted = JsonPrimitive("***")
private val jwtPattern = Regex("\\beyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b")
private val emailPattern = Regex("[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}")

internal fun String.isAuthLogPath(): Boolean = startsWith("/v1/auth/")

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
    val fields = parseLogJson(body) as? JsonObject ?: return null
    val requestValues =
        fields.values.mapNotNull { field ->
            (field as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
        }
    return MaskedAuthRequest(JsonObject(fields.mapValues { redacted }).formatForLog(), requestValues)
}

internal fun maskAuthResponse(
    body: String,
    isProblemResponse: Boolean,
    request: MaskedAuthRequest?,
): String? {
    val fields = parseLogJson(body) as? JsonObject ?: return null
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
    ).formatForLog()
}
