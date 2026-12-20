package com.bookie.app.data.account

import com.russhwolf.settings.Settings

/**
 * [Settings] 에 로그인을 JSON 한 덩어리로 둔다. iOS 는 Keychain(`KeychainSettings`)을 넘긴다.
 * 읽을 수 없는 값이 있으면 지우고 로그아웃 상태로 본다.
 */
internal class SettingsTokenStorage(
    private val settings: Settings,
) : TokenStorage {
    override suspend fun read(): StoredSession? {
        val json = settings.getStringOrNull(KEY) ?: return null
        return try {
            AuthJson.decodeFromString(StoredSession.serializer(), json)
        } catch (_: IllegalArgumentException) {
            // SerializationException 도 여기로 온다 (IllegalArgumentException 의 하위 클래스)
            settings.remove(KEY)
            null
        }
    }

    override suspend fun write(session: StoredSession) {
        settings.putString(KEY, AuthJson.encodeToString(StoredSession.serializer(), session))
    }

    override suspend fun clear() {
        settings.remove(KEY)
    }

    private companion object {
        const val KEY = "session"
    }
}
