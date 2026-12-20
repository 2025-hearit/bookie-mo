package com.bookie.app.domain.auth

/**
 * 기기에서 Sign in with Apple 자격 증명을 받는 방법. iOS 는 Swift(AuthenticationServices)가
 * [com.bookie.app.data.account.AppleSignInBridge] 로 구현하고, Android 는 구현하지 않는다.
 */
interface AppleSignInProvider {
    /**
     * @param hashedNonce 원본 nonce 의 SHA-256 hex. Apple 요청의 `nonce` 에 그대로 넣는다.
     *   Apple 은 이 값을 ID 토큰의 `nonce` 클레임에 담고, 백엔드는 원본과 맞춰 본다.
     */
    suspend fun requestCredential(hashedNonce: String): AppleSignInResult
}

sealed interface AppleSignInResult {
    /**
     * @param identityToken Apple ID 토큰(JWT, `aud` = 번들 id)
     * @param fullName Apple 은 이름을 **첫 로그인 때만** 준다. 그 뒤로는 null
     */
    data class Success(
        val identityToken: String,
        val fullName: String?,
    ) : AppleSignInResult

    /** 사용자가 Apple 로그인 창을 닫았다. */
    data object Canceled : AppleSignInResult

    /** 그 밖의 실패 (기기에 Apple 계정이 없음, 앱에 Sign in with Apple 권한이 없음 등). */
    data class Failed(
        val cause: Throwable?,
    ) : AppleSignInResult
}
