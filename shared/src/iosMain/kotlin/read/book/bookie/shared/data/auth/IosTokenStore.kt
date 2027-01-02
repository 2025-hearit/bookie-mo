package read.book.bookie.shared.data.auth

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Swift가 Keychain을 사용해 Bookie 세션을 읽고 쓴다. */
interface IosTokenStorage {
    fun loadSession(): String?

    fun saveSession(serializedSession: String): Boolean

    fun clearSession(): Boolean
}

internal class IosTokenStore(
    private val storage: IosTokenStorage,
) : TokenStore {
    override fun load(): Tokens? {
        val session = storage.loadSession() ?: return null
        return try {
            Json.decodeFromString<Tokens>(session).takeIf { !it.accountId.isNullOrBlank() }
        } catch (_: SerializationException) {
            null
        }
    }

    override fun save(tokens: Tokens) {
        check(storage.saveSession(Json.encodeToString(tokens))) { "Could not save the Bookie session to Keychain" }
    }

    override fun clear() {
        check(storage.clearSession()) { "Could not clear the Bookie session from Keychain" }
    }
}
