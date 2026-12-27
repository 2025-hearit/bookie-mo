package read.book.bookie.shared.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import read.book.bookie.shared.domain.auth.AppleSignInProvider
import read.book.bookie.shared.domain.auth.AppleSignInResult
import kotlin.coroutines.resume

/** Swift 가 구현하는 Apple 로그인 (iosApp `AppleSignIn.swift`). 끝나면 callback 의 함수 하나를 부른다. */
interface AppleSignInBridge {
    fun signIn(
        hashedNonce: String,
        callback: AppleSignInCallback,
    )
}

/** Swift 가 결과를 돌려주는 곳. 두 번째 호출부터는 무시한다. */
class AppleSignInCallback internal constructor(
    private val deliver: (AppleSignInResult) -> Unit,
) {
    private var delivered = false

    fun success(
        identityToken: String,
        authorizationCode: String?,
        fullName: String?,
    ) = finish(AppleSignInResult.Success(identityToken, authorizationCode, fullName))

    fun canceled() = finish(AppleSignInResult.Canceled)

    fun failed() = finish(AppleSignInResult.Failed)

    private fun finish(result: AppleSignInResult) {
        if (delivered) return
        delivered = true
        deliver(result)
    }
}

internal class BridgedAppleSignInProvider(
    private val bridge: AppleSignInBridge,
) : AppleSignInProvider {
    override suspend fun requestCredential(hashedNonce: String): AppleSignInResult =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                bridge.signIn(
                    hashedNonce,
                    AppleSignInCallback { if (continuation.isActive) continuation.resume(it) },
                )
            }
        }
}
