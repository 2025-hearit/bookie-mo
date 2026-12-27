package read.book.bookie.shared.domain.auth

import kotlinx.coroutines.flow.Flow
import read.book.bookie.shared.domain.common.DataError

internal interface AuthRepository {
    /** 이 기기에서 Apple 로그인을 할 수 있는가 (iOS 만) */
    val canSignInWithApple: Boolean

    /** 로그인이 만료돼 다시 로그인해야 할 때 알린다. */
    val sessionExpired: Flow<Unit>

    /** 실제 계정으로 로그인해 두었는가. 개발용 자동 로그인은 세지 않는다. */
    fun isSignedIn(): Boolean

    /** @throws DataError 서버에 닿지 못했거나 서버가 로그인을 거절했을 때 */
    suspend fun signInWithApple(): SignInResult

    /** 가입 없이 둘러본다. 만료된 로그인이 남아 있으면 지운다. */
    fun continueAsGuest()
}

internal enum class SignInResult {
    SignedIn,

    /** 사용자가 로그인 창을 닫았다. */
    Canceled,

    /** Apple 이 자격 증명을 주지 않았다 (기기에 Apple 계정이 없음 등). */
    Failed,
}
