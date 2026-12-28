package read.book.bookie.shared.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal class AuthApi(
    private val client: HttpClient,
) {
    suspend fun signInForDevelopment(name: String): TokenResponse =
        client
            .post("v1/auth/dev") {
                contentType(ContentType.Application.Json)
                setBody(DevLoginRequest(name))
            }.body()

    suspend fun exchangeGoogleIdToken(idToken: String): TokenResponse =
        client
            .post("v1/auth/google") {
                contentType(ContentType.Application.Json)
                setBody(GoogleLoginRequest(idToken))
                // Android 엔진의 기본 소켓 제한이 전체 요청 제한(30초)보다 먼저 로그인을 끊지 않도록 맞춘다.
                timeout { socketTimeoutMillis = 30_000 }
            }.body()

    suspend fun refreshTokens(refreshToken: String): TokenResponse =
        client
            .post("v1/auth/refresh") {
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(refreshToken))
            }.body()

    suspend fun revokeRefreshToken(refreshToken: String) {
        client.post("v1/auth/logout") {
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken))
        }
    }
}

@Serializable
internal data class DevLoginRequest(
    val name: String,
)

@Serializable
internal data class GoogleLoginRequest(
    @SerialName("id_token") val idToken: String,
)

@Serializable
internal data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
internal data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    val user: AuthUserResponse? = null,
)

@Serializable
internal data class AuthUserResponse(
    val id: String,
)
