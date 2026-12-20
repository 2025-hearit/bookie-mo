package com.bookie.app.data.account

import com.bookie.app.domain.auth.AppleSignInResult
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AppleSignInTest {
    @Test
    fun nonceHashIsSha256HexOfRaw() {
        val nonce = AppleNonce.from("abc")

        assertEquals("abc", nonce.raw)
        // FIPS 180-2 의 "abc" 시험값. 백엔드 IdTokenPolicy.sha256Hex 와 같은 소문자 hex
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", nonce.hashed)
    }

    @Test
    fun newNonceIsBase64UrlOfRandomBytes() {
        val nonce = AppleNonce.create { ByteArray(32) }

        assertEquals("A".repeat(43), nonce.raw)
        assertEquals(AppleNonce.from(nonce.raw).hashed, nonce.hashed)
        assertNotEquals(AppleNonce.create { ByteArray(32) { 1 } }.raw, nonce.raw)
    }

    @Test
    fun bridgePassesHashedNonceAndFirstResultWins() =
        runTest {
            val bridge =
                FakeBridge { callback ->
                    callback.success("apple-token", "  Emil Sinclair ")
                    callback.canceled()
                }

            val result = BridgedAppleSignInProvider(bridge).requestCredential("hashed")

            assertEquals(listOf("hashed"), bridge.nonces)
            assertEquals(AppleSignInResult.Success("apple-token", "Emil Sinclair"), result)
        }

    @Test
    fun bridgeResultsAreMapped() =
        runTest {
            assertEquals(
                AppleSignInResult.Success("t", null),
                BridgedAppleSignInProvider(FakeBridge { it.success("t", " ") }).requestCredential("h"),
            )
            assertEquals(AppleSignInResult.Canceled, BridgedAppleSignInProvider(FakeBridge { it.canceled() }).requestCredential("h"))
            assertIs<AppleSignInResult.Failed>(BridgedAppleSignInProvider(FakeBridge { it.failed("no account") }).requestCredential("h"))
        }

    @Test
    fun settingsStorageKeepsSessionAndDropsBrokenValue() =
        runTest {
            val settings = MapSettings()
            val storage = SettingsTokenStorage(settings)
            val session = StoredSession("a", "r", UserDto(id = "u_1", providers = listOf("apple")))

            assertNull(storage.read())
            storage.write(session)
            assertEquals(session, storage.read())
            storage.clear()
            assertNull(storage.read())

            settings.putString("session", "{not json")
            assertNull(storage.read())
            assertNull(settings.getStringOrNull("session"))
        }

    private class FakeBridge(
        private val answer: (AppleSignInCallback) -> Unit,
    ) : AppleSignInBridge {
        val nonces = mutableListOf<String>()

        override fun signIn(
            hashedNonce: String,
            callback: AppleSignInCallback,
        ) {
            nonces += hashedNonce
            answer(callback)
        }
    }
}
