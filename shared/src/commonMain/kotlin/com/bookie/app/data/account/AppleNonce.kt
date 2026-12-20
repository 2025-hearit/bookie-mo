package com.bookie.app.data.account

import com.bookie.app.data.platform.secureRandomBytes
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

/**
 * Apple 로그인 한 번에 쓰는 nonce. 가로챈 ID 토큰을 다시 쓰지 못하게 한다.
 * [hashed] 는 Apple 요청에, [raw] 는 백엔드(`POST /v1/auth/apple` 의 `nonce`)에 보낸다.
 */
internal data class AppleNonce(
    val raw: String,
    val hashed: String,
) {
    companion object {
        /** 32바이트 난수(base64url). */
        fun create(randomBytes: () -> ByteArray = { secureRandomBytes(32) }): AppleNonce =
            from(randomBytes().toByteString().base64Url().trimEnd('='))

        fun from(raw: String): AppleNonce = AppleNonce(raw, raw.encodeUtf8().sha256().hex())
    }
}
