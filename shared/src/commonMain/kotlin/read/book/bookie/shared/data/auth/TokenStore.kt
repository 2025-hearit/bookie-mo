package read.book.bookie.shared.data.auth

import com.russhwolf.settings.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class Tokens(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("account_id") val accountId: String? = null,
)

internal interface TokenStore {
    fun load(): Tokens?

    fun save(tokens: Tokens)

    fun clear()
}

/**
 * 개발용 세션과 테스트에서 사용하는 암호화되지 않은 저장소.
 */
internal class SettingsTokenStore(
    private val settings: Settings,
) : TokenStore {
    override fun load(): Tokens? {
        val access = settings.getStringOrNull(KEY_ACCESS) ?: return null
        val refresh = settings.getStringOrNull(KEY_REFRESH) ?: return null
        return Tokens(access, refresh, settings.getStringOrNull(KEY_ACCOUNT))
    }

    override fun save(tokens: Tokens) {
        settings.putString(KEY_ACCESS, tokens.accessToken)
        settings.putString(KEY_REFRESH, tokens.refreshToken)
        val accountId = tokens.accountId
        if (accountId == null) settings.remove(KEY_ACCOUNT) else settings.putString(KEY_ACCOUNT, accountId)
    }

    override fun clear() {
        settings.remove(KEY_ACCESS)
        settings.remove(KEY_REFRESH)
        settings.remove(KEY_ACCOUNT)
    }

    private companion object {
        const val KEY_ACCESS = "auth.accessToken"
        const val KEY_REFRESH = "auth.refreshToken"
        const val KEY_ACCOUNT = "auth.accountId"
    }
}
