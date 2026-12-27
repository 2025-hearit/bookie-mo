package read.book.bookie.shared.data.auth

import com.russhwolf.settings.Settings

internal data class Tokens(val accessToken: String, val refreshToken: String)

/** 토큰을 두는 곳. iOS 는 Keychain 에 둔다. Android 는 실제 로그인(#7)을 붙일 때 Keystore 구현으로 바꾼다. */
internal interface TokenStore {
    /** 개발용 로그인이 아닌 실제 계정인가. 토큰이 만료돼 [clear] 해도 남는다. */
    var isRealAccount: Boolean

    fun load(): Tokens?

    fun save(tokens: Tokens)

    fun clear()
}

/**
 * [settings] 에 그대로 둔다. iOS 는 Keychain 을 넘긴다.
 * Android 는 아직 일반 설정(SharedPreferences)이라 암호화되지 않는다.
 * Android 는 이 파일을 백업에서 뺀다(androidApp `res/xml/data_extraction_rules.xml`).
 */
internal class SettingsTokenStore(private val settings: Settings) : TokenStore {
    override var isRealAccount: Boolean
        get() = settings.getBoolean(KEY_REAL_ACCOUNT, false)
        set(value) = settings.putBoolean(KEY_REAL_ACCOUNT, value)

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
        const val KEY_REAL_ACCOUNT = "auth.realAccount"
    }
}
