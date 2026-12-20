package com.bookie.app.data.account

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * bookie-backend `contracts/openapi.yaml` 의 auth·account 부분.
 *
 * @param client 토큰을 붙이지 않는 클라이언트 (로그인, 갱신, 로그아웃)
 */
internal class AuthApi(
    private val client: HttpClient,
) {
    suspend fun google(idToken: String): TokenResponse = post("v1/auth/google", GoogleLoginRequest(idToken))

    /**
     * @param nonce 원본 nonce (토큰의 `nonce` 는 그 SHA-256 hex)
     * @param name Apple 이 첫 로그인 때만 주는 이름. 없으면 보내지 않는다
     */
    suspend fun apple(
        identityToken: String,
        nonce: String,
        name: String?,
    ): TokenResponse = post("v1/auth/apple", AppleLoginRequest(identityToken, nonce, name))

    suspend fun dev(name: String): TokenResponse = post("v1/auth/dev", DevLoginRequest(name))

    /** refresh token 은 한 번 쓰면 바뀐다. 응답의 새 토큰을 바로 저장해야 한다. */
    suspend fun refresh(refreshToken: String): TokenResponse = post("v1/auth/refresh", RefreshRequest(refreshToken))

    /** 이 기기의 refresh token 을 폐기한다. 응답 본문 없음 (204) */
    suspend fun logout(refreshToken: String) {
        client.post("v1/auth/logout") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }
    }

    private suspend inline fun <reified T> post(
        path: String,
        body: T,
    ): TokenResponse =
        client
            .post(path) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }.body()
}

/** `GET /v1/me`. [client] 는 토큰을 붙이고 401 이면 한 번 갱신하는 클라이언트 */
internal suspend fun fetchMe(client: HttpClient): UserDto = client.get("v1/me").body()

@Serializable
internal data class GoogleLoginRequest(
    @SerialName("id_token") val idToken: String,
)

/** null 인 필드는 보내지 않는다 (기본값은 JSON 에 쓰지 않음) */
@Serializable
internal data class AppleLoginRequest(
    @SerialName("id_token") val idToken: String,
    val nonce: String? = null,
    val name: String? = null,
)

@Serializable
internal data class DevLoginRequest(
    val name: String,
)

@Serializable
internal data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
internal data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    val user: UserDto,
)

@Serializable
internal data class UserDto(
    val id: String,
    @SerialName("display_name") val displayName: String? = null,
    val email: String? = null,
    val providers: List<String> = emptyList(),
)
