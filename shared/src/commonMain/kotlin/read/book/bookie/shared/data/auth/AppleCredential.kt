package read.book.bookie.shared.data.auth

/**
 * 기기가 Sign in with Apple로 받은 자격 증명
 *
 * @param authorizationCode 서버가 계정 삭제 때 Apple 토큰을 폐기하는 데 쓴다. 5분 안에 한 번만 쓸 수 있다.
 * @param fullName Apple은 이름을 첫 로그인 때만 준다. 그 뒤로는 null
 */
class AppleCredential(
    val identityToken: String,
    val authorizationCode: String?,
    val fullName: String?,
)
