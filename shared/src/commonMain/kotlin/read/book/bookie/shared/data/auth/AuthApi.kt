package read.book.bookie.shared.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal class AuthApi(private val client: HttpClient) {
    suspend fun devLogin(name: String): TokenResponse =
        client
            .post("v1/auth/dev") {
                contentType(ContentType.Application.Json)
                setBody(DevLoginRequest(name))
            }.body()

    suspend fun appleLogin(request: AppleLoginRequest): TokenResponse =
        client
            .post("v1/auth/apple") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()

    suspend fun refresh(refreshToken: String): TokenResponse =
        client
            .post("v1/auth/refresh") {
                contentType(ContentType.Application.Json)
                setBody(RefreshRequest(refreshToken))
            }.body()
}

@Serializable
internal data class DevLoginRequest(val name: String)

/** @param nonce 원본 nonce. Apple 에는 이 값의 SHA-256 hex 를 보냈다. */
@Serializable
internal class AppleLoginRequest(
    @SerialName("id_token") val idToken: String,
    val nonce: String,
    val name: String? = null,
    @SerialName("authorization_code") val authorizationCode: String? = null,
)

@Serializable
internal data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
internal data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
)
