package read.book.bookie.shared.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Android Keystore의 키로 암호화한 토큰을 백업 대상에서 제외된 폴더에 저장한다. */
internal class AndroidKeystoreTokenStore(
    context: Context,
) : TokenStore {
    private val file = AtomicFile(File(context.noBackupFilesDir, "bookie-session"))

    override fun load(): Tokens? =
        try {
            val encrypted = file.readFully()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val key = keyStore().getKey(KEY_ALIAS, null) as? SecretKey
            if (key == null || encrypted.size <= IV_SIZE) {
                null
            } else {
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, encrypted, 0, IV_SIZE),
                )
                val json =
                    cipher.doFinal(encrypted, IV_SIZE, encrypted.size - IV_SIZE).decodeToString()
                // 리더 데이터를 계정별로 분리할 수 있도록 Bookie 계정 ID까지 저장된 세션만 복원한다.
                Json.decodeFromString<Tokens>(json).takeIf { !it.accountId.isNullOrBlank() }
            }
        } catch (_: FileNotFoundException) {
            null
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: ProviderException) {
            null
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }

    override fun save(tokens: Tokens) {
        val existingKey = keyStore().getKey(KEY_ALIAS, null) as? SecretKey
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, existingKey ?: createKey())
        check(cipher.iv.size == IV_SIZE)
        val json = Json.encodeToString(tokens)
        val encrypted = cipher.iv + cipher.doFinal(json.encodeToByteArray())

        val output = file.startWrite()
        try {
            output.write(encrypted)
            file.finishWrite(output)
        } catch (error: IOException) {
            file.failWrite(output)
            throw error
        }
    }

    override fun clear() {
        file.delete()
        check(!file.baseFile.exists()) { "Could not clear the stored Bookie session" }
    }

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun createKey(): SecretKey =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
            init(
                KeyGenParameterSpec
                    .Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                    ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "bookie-session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
