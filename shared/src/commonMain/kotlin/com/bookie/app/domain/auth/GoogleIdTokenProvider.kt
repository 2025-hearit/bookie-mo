package com.bookie.app.domain.auth

/**
 * 기기에서 Google ID 토큰을 받는 방법. Android 는 Credential Manager 로 구현한다.
 * iOS 는 Apple 로그인으로 갈 예정이라 구현이 없다.
 */
interface GoogleIdTokenProvider {
    suspend fun requestIdToken(): GoogleIdTokenResult

    /** 로그아웃할 때 부른다. 다음 로그인에서 계정을 다시 고를 수 있게 공급자의 로그인 상태를 지운다. */
    suspend fun clearCredentialState()
}

sealed interface GoogleIdTokenResult {
    data class Success(
        val idToken: String,
    ) : GoogleIdTokenResult

    /** 사용자가 계정 선택 창을 닫았다. */
    data object Canceled : GoogleIdTokenResult

    /** 기기에 쓸 수 있는 Google 계정이 없다. */
    data object NoAccount : GoogleIdTokenResult

    /** 이 빌드에 서버(웹) 클라이언트 id 가 없다. */
    data object NotConfigured : GoogleIdTokenResult

    /** 그 밖의 실패 (Play 서비스 없음, 콘솔에 앱 서명 SHA-1 이 없음 등). */
    data class Failed(
        val cause: Throwable?,
    ) : GoogleIdTokenResult
}
