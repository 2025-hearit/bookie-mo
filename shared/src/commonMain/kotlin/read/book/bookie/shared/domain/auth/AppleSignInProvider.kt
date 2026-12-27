package read.book.bookie.shared.domain.auth

/** 기기에서 Sign in with Apple 자격 증명을 받는 방법. iOS 만 구현한다. */
internal fun interface AppleSignInProvider {
    /** @param hashedNonce 원본 nonce 의 SHA-256 hex. Apple 요청의 `nonce` 에 그대로 넣는다. */
    suspend fun requestCredential(hashedNonce: String): AppleSignInResult
}

internal sealed interface AppleSignInResult {
    /**
     * @param authorizationCode 서버가 계정 삭제 때 Apple 토큰을 폐기하는 데 쓴다. 5분 안에 한 번만 쓸 수 있다.
     * @param fullName Apple 은 이름을 첫 로그인 때만 준다. 그 뒤로는 null
     */
    class Success(
        val identityToken: String,
        val authorizationCode: String?,
        val fullName: String?,
    ) : AppleSignInResult

    data object Canceled : AppleSignInResult

    data object Failed : AppleSignInResult
}
