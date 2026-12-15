package com.bookie.app.data.account

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplate
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException

/**
 * 토큰을 DataStore 파일에 Tink AEAD(AES-256-GCM)로 암호화해 둔다. Tink 키셋은 Android Keystore 의 키로 감싼다.
 * (EncryptedSharedPreferences 는 deprecated 라 쓰지 않는다.)
 *
 * 백업에서 복원돼 Keystore 키가 없으면 복호화가 안 되므로, 그때는 키셋과 파일을 지우고 로그아웃 상태로 시작한다.
 * 한 파일에 DataStore 는 하나만 있어야 하므로 앱 전체에서 한 인스턴스만 만든다.
 */
internal class EncryptedTokenStorage(
    context: Context,
) : TokenStorage {
    private val appContext = context.applicationContext

    /** Keystore 작업이 느려 처음 쓸 때 IO 스레드에서 만든다. */
    private val dataStore: DataStore<StoredAuth> by lazy { createDataStore() }

    override suspend fun read(): StoredSession? = io { dataStore.data.first().session }

    override suspend fun write(session: StoredSession) {
        io { dataStore.updateData { StoredAuth(session) } }
    }

    override suspend fun clear() {
        io { dataStore.updateData { StoredAuth() } }
    }

    /** Keystore·Tink 실패는 [IllegalStateException] 으로 바꿔, 저장소 쪽에서 [com.bookie.app.domain.auth.AuthError] 로 다루게 한다. */
    private suspend fun <T> io(block: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: GeneralSecurityException) {
                throw IllegalStateException("토큰 저장소를 열 수 없음", e)
            }
        }

    private fun createDataStore(): DataStore<StoredAuth> =
        DataStoreFactory.create(
            serializer =
                AeadSerializer(
                    aead = createAead(),
                    wrappedSerializer = StoredAuthSerializer,
                    associatedData = FILE_NAME.encodeToByteArray(),
                ),
            // 복호화·파싱에 실패하면(백업 복원, 키 분실) 로그아웃 상태로 다시 시작한다.
            corruptionHandler = ReplaceFileCorruptionHandler { StoredAuth() },
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { appContext.dataStoreFile(FILE_NAME) },
        )

    private fun createAead(): Aead {
        AeadConfig.register()
        val keysetHandle =
            try {
                buildKeysetManager().keysetHandle
            } catch (_: GeneralSecurityException) {
                resetKeyset()
            } catch (_: IOException) {
                resetKeyset()
            }
        return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    /** 키셋을 풀 수 없으면 새 키셋을 만든다. 예전 키로 암호화한 파일은 쓸 수 없으므로 함께 지운다. */
    private fun resetKeyset(): KeysetHandle {
        appContext
            .getSharedPreferences(KEYSET_PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        appContext.dataStoreFile(FILE_NAME).delete()
        return buildKeysetManager().keysetHandle
    }

    private fun buildKeysetManager(): AndroidKeysetManager =
        AndroidKeysetManager
            .Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_PREFS)
            .withKeyTemplate(KeyTemplate.createFrom(PredefinedAeadParameters.AES256_GCM))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()

    private companion object {
        const val FILE_NAME = "auth_session.pb"
        const val KEYSET_NAME = "auth_session_keyset"
        const val KEYSET_PREFS = "auth_session_keyset_prefs"
        const val MASTER_KEY_URI = "android-keystore://bookie_auth_session_master_key"
    }
}

/** DataStore 는 null 을 담지 못해 한 겹 감싼다. 로그인하지 않았으면 [session] 이 null */
@Serializable
internal data class StoredAuth(
    val session: StoredSession? = null,
)

private object StoredAuthSerializer : Serializer<StoredAuth> {
    override val defaultValue: StoredAuth = StoredAuth()

    override suspend fun readFrom(input: InputStream): StoredAuth =
        try {
            AuthJson.decodeFromString(StoredAuth.serializer(), input.readBytes().decodeToString())
        } catch (e: SerializationException) {
            throw CorruptionException("저장한 로그인 정보를 읽을 수 없음", e)
        }

    override suspend fun writeTo(
        t: StoredAuth,
        output: OutputStream,
    ) {
        output.write(AuthJson.encodeToString(StoredAuth.serializer(), t).encodeToByteArray())
    }
}
