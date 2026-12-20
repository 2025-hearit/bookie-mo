package read.book.bookie.shared.data.auth

import com.russhwolf.settings.Settings

internal data class Tokens(val accessToken: String, val refreshToken: String)

/** 토큰을 두는 곳. 실제 로그인(#7)을 붙일 때 Keystore / Keychain 구현으로 바꾼다. */
internal interface TokenStore {
    fun load(): Tokens?

    fun save(tokens: Tokens)

    fun clear()
}

/**
 * 임시 구현: 일반 설정(SharedPreferences / NSUserDefaults)에 그대로 둔다. 암호화되지 않는다.
 * Android 는 이 파일을 백업에서 뺀다(androidApp `res/xml/data_extraction_rules.xml`).
 */
internal class SettingsTokenStore(private val settings: Settings) : TokenStore {
    override fun load(): Tokens? {
        val access = settings.getStringOrNull(KEY_ACCESS) ?: return null
        val refresh = settings.getStringOrNull(KEY_REFRESH) ?: return null
        return Tokens(access, refresh)
    }

    override fun save(tokens: Tokens) {
        settings.putString(KEY_ACCESS, tokens.accessToken)
        settings.putString(KEY_REFRESH, tokens.refreshToken)
    }

    override fun clear() {
        settings.remove(KEY_ACCESS)
        settings.remove(KEY_REFRESH)
    }

    private companion object {
        const val KEY_ACCESS = "auth.accessToken"
        const val KEY_REFRESH = "auth.refreshToken"
    }
}
