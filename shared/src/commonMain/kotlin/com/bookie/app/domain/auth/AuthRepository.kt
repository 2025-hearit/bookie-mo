package com.bookie.app.domain.auth

import kotlinx.coroutines.flow.StateFlow

/** 백엔드 계정. `GET /v1/me` 와 로그인 응답의 `user` */
data class Account(
    val id: String,
    val displayName: String?,
    val email: String?,
    val providers: List<String>,
)

sealed interface AuthState {
    /** 저장소를 아직 읽지 않았다. 앱이 막 시작했을 때만 */
    data object Unknown : AuthState

    /** @param expired 갱신이 거절돼 로그인이 끊겼다 (사용자가 직접 로그아웃한 것이 아님) */
    data class SignedOut(
        val expired: Boolean = false,
    ) : AuthState

    /** @param account 저장해 둔 계정. 예전 버전에서 저장해 계정이 없으면 null */
    data class SignedIn(
        val account: Account?,
    ) : AuthState
}

/**
 * 로그인과 백엔드 토큰.
 *
 * 공급자(Google·Apple)의 ID 토큰을 백엔드 토큰으로 바꾸고, access token 이 만료되면(401) 한 번 갱신한다.
 * 갱신이 거절되면 저장한 토큰을 지우고 [AuthState.SignedOut] 이 된다.
 * 실패는 모두 [AuthError] 로 던진다.
 */
interface AuthRepository {
    val authState: StateFlow<AuthState>

    /** 저장한 토큰을 읽어 [authState] 를 정한다. 통신하지 않는다. */
    suspend fun restore()

    /** Google ID 토큰(`aud` = 웹 클라이언트 id)을 백엔드 토큰으로 바꾼다. `POST /v1/auth/google` */
    suspend fun signInWithGoogle(idToken: String): Account

    /**
     * Apple ID 토큰(`aud` = 번들 id)을 백엔드 토큰으로 바꾼다. `POST /v1/auth/apple`
     *
     * @param rawNonce Apple 요청에 넣은 nonce 의 원본 (Apple 에는 SHA-256 hex 를 넣었다)
     * @param fullName Apple 이 첫 로그인 때만 주는 이름. 백엔드가 표시 이름으로 남긴다
     */
    suspend fun signInWithApple(
        identityToken: String,
        rawNonce: String,
        fullName: String?,
    ): Account

    /** 개발용 로그인. 서버에서 켠 경우만 된다. `POST /v1/auth/dev` */
    suspend fun signInForDevelopment(): Account

    /** 내 계정을 서버에서 다시 받는다. `GET /v1/me` */
    suspend fun fetchAccount(): Account

    /** 서버의 refresh token 을 폐기하고(실패해도 진행) 이 기기의 토큰을 지운다. */
    suspend fun signOut()
}
