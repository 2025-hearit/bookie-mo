package com.bookie.app.data.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 이 기기에 저장하는 로그인. 계정은 오프라인에서도 보여 주려고 함께 둔다. */
@Serializable
internal data class StoredSession(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    val user: UserDto? = null,
)

/**
 * 토큰을 두는 곳. 플랫폼마다 암호화 저장소로 구현한다.
 * Android 는 DataStore + Tink(키는 Android Keystore), iOS 는 Keychain 으로 만들 예정이다.
 */
internal interface TokenStorage {
    suspend fun read(): StoredSession?

    suspend fun write(session: StoredSession)

    suspend fun clear()
}

/** 메모리에만 둔다. 테스트와, 암호화 저장소가 아직 없는 플랫폼용 */
internal class InMemoryTokenStorage(
    private var session: StoredSession? = null,
) : TokenStorage {
    override suspend fun read(): StoredSession? = session

    override suspend fun write(session: StoredSession) {
        this.session = session
    }

    override suspend fun clear() {
        session = null
    }
}
