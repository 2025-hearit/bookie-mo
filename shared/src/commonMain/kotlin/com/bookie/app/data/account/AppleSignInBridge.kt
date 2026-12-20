package com.bookie.app.data.account

import com.bookie.app.domain.auth.AppleSignInProvider
import com.bookie.app.domain.auth.AppleSignInResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Swift 가 구현하는 Apple 로그인 (iosApp `AppleSignIn.swift`).
 * Swift 에서 Kotlin suspend 함수를 구현하기 어려워 콜백으로 받는다.
 */
interface AppleSignInBridge {
    /**
     * `ASAuthorizationAppleIDProvider` 요청을 띄운다. 끝나면 [callback] 의 함수 하나를 **한 번** 부른다.
     *
     * @param hashedNonce 요청의 `nonce` 에 그대로 넣는다 (원본 nonce 의 SHA-256 hex)
     */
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

    /** @param fullName `PersonNameComponents` 를 문자열로. 첫 로그인이 아니면 null */
    fun success(
        identityToken: String,
        fullName: String?,
    ) = finish(AppleSignInResult.Success(identityToken, fullName?.trim()?.takeIf { it.isNotEmpty() }))

    /** `ASAuthorizationError.canceled` */
    fun canceled() = finish(AppleSignInResult.Canceled)

    /** 그 밖의 오류. [message] 에는 토큰을 넣지 않는다. */
    fun failed(message: String?) = finish(AppleSignInResult.Failed(message?.let { IllegalStateException(it) }))

    private fun finish(result: AppleSignInResult) {
        if (delivered) return
        delivered = true
        deliver(result)
    }
}

/** [AppleSignInBridge] 를 suspend 로 감싼다. 메인 스레드에서 부른다 (Swift 가 화면을 띄운다). */
internal class BridgedAppleSignInProvider(
    private val bridge: AppleSignInBridge,
) : AppleSignInProvider {
    override suspend fun requestCredential(hashedNonce: String): AppleSignInResult =
        suspendCancellableCoroutine { continuation ->
            bridge.signIn(
                hashedNonce,
                AppleSignInCallback { result -> if (continuation.isActive) continuation.resume(result) },
            )
        }
}
