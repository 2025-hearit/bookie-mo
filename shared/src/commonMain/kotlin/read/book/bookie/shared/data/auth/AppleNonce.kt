package read.book.bookie.shared.data.auth

import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

/**
 * Apple 로그인 한 번에 쓰는 nonce. 가로챈 ID 토큰을 다시 쓰지 못하게 한다.
 * [hashed] 는 Apple 요청에, [raw] 는 우리 서버에 보낸다.
 */
internal class AppleNonce(
    val raw: String,
) {
    val hashed: String = raw.encodeUtf8().sha256().hex()

    companion object {
        fun create() = AppleNonce(secureRandomBytes(32).toByteString().base64Url().trimEnd('='))
    }
}

/** 암호학적으로 안전한 난수 */
internal expect fun secureRandomBytes(size: Int): ByteArray
