package com.bookie.app.presentation.login

import com.bookie.app.data.account.AppleNonce
import com.bookie.app.domain.auth.Account
import com.bookie.app.domain.auth.AppleSignInProvider
import com.bookie.app.domain.auth.AppleSignInResult
import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthRepository
import com.bookie.app.domain.auth.AuthState
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.domain.auth.GoogleIdTokenResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun googleTokenIsSentToBackend() =
        runTest {
            val repository = FakeAuthRepository()
            val viewModel = LoginViewModel(repository)

            viewModel.signInWithGoogle(FakeGoogle(GoogleIdTokenResult.Success("id-token")))

            assertEquals(listOf("id-token"), repository.googleTokens)
            assertEquals(LoginUiState(), viewModel.uiState.value)
        }

    @Test
    fun googleResultsBecomeErrors() =
        runTest {
            val repository = FakeAuthRepository()
            val viewModel = LoginViewModel(repository)
            val cases =
                mapOf(
                    GoogleIdTokenResult.Canceled to LoginError.Canceled,
                    GoogleIdTokenResult.NoAccount to LoginError.NoGoogleAccount,
                    GoogleIdTokenResult.NotConfigured to LoginError.NotConfigured,
                    GoogleIdTokenResult.Failed(null) to LoginError.GoogleUnavailable,
                )

            cases.forEach { (result, error) ->
                viewModel.signInWithGoogle(FakeGoogle(result))
                assertEquals(LoginUiState(error = error), viewModel.uiState.value)
            }
            assertEquals(emptyList(), repository.googleTokens)
        }

    @Test
    fun serverErrorsBecomeErrors() =
        runTest {
            val repository = FakeAuthRepository()
            val viewModel = LoginViewModel(repository)
            val google = FakeGoogle(GoogleIdTokenResult.Success("t"))

            repository.failure = AuthError.Network()
            viewModel.signInWithGoogle(google)
            assertEquals(LoginError.Network, viewModel.uiState.value.error)

            repository.failure = AuthError.Rejected(401)
            viewModel.signInWithGoogle(google)
            assertEquals(LoginError.Rejected, viewModel.uiState.value.error)

            repository.failure = AuthError.ServerUnavailable(503)
            viewModel.signInWithGoogle(google)
            assertEquals(LoginError.ServerUnavailable, viewModel.uiState.value.error)

            repository.failure = AuthError.Rejected(404)
            viewModel.signInForDevelopment()
            assertEquals(LoginError.DevLoginDisabled, viewModel.uiState.value.error)
        }

    @Test
    fun appleSendsHashedNonceToAppleAndRawNonceToBackend() =
        runTest {
            val repository = FakeAuthRepository()
            val apple = FakeApple(AppleSignInResult.Success("apple-token", "싱클레어"))
            val viewModel = LoginViewModel(repository, newAppleNonce = { AppleNonce.from("raw-1") })

            viewModel.signInWithApple(apple)

            assertEquals(listOf(AppleNonce.from("raw-1").hashed), apple.nonces)
            assertEquals(listOf(Triple("apple-token", "raw-1", "싱클레어")), repository.appleSignIns)
            assertEquals(LoginUiState(), viewModel.uiState.value)
        }

    @Test
    fun appleResultsBecomeErrors() =
        runTest {
            val repository = FakeAuthRepository()
            val viewModel = LoginViewModel(repository, newAppleNonce = { AppleNonce.from("raw") })

            viewModel.signInWithApple(FakeApple(AppleSignInResult.Canceled))
            assertEquals(LoginError.Canceled, viewModel.uiState.value.error)

            viewModel.signInWithApple(FakeApple(AppleSignInResult.Failed(null)))
            assertEquals(LoginError.AppleUnavailable, viewModel.uiState.value.error)

            repository.failure = AuthError.Rejected(401)
            viewModel.signInWithApple(FakeApple(AppleSignInResult.Success("t", null)))
            assertEquals(LoginError.Rejected, viewModel.uiState.value.error)

            val noRandom = LoginViewModel(FakeAuthRepository(), newAppleNonce = { error("no random") })
            noRandom.signInWithApple(FakeApple(AppleSignInResult.Success("t", null)))
            assertEquals(LoginError.AppleUnavailable, noRandom.uiState.value.error)
            assertEquals(emptyList(), repository.appleSignIns)
        }

    @Test
    fun expiredSessionShowsNoticeFirst() {
        val viewModel = LoginViewModel(FakeAuthRepository(), sessionExpired = true)

        assertEquals(LoginError.SessionExpired, viewModel.uiState.value.error)
    }

    private class FakeGoogle(
        private val result: GoogleIdTokenResult,
    ) : GoogleIdTokenProvider {
        override suspend fun requestIdToken() = result

        override suspend fun clearCredentialState() = Unit
    }

    private class FakeApple(
        private val result: AppleSignInResult,
    ) : AppleSignInProvider {
        val nonces = mutableListOf<String>()

        override suspend fun requestCredential(hashedNonce: String): AppleSignInResult {
            nonces += hashedNonce
            return result
        }
    }

    private class FakeAuthRepository : AuthRepository {
        private val account = Account("u_1", null, null, listOf("google"))
        override val authState: StateFlow<AuthState> = MutableStateFlow(AuthState.SignedOut())
        val googleTokens = mutableListOf<String>()
        var failure: AuthError? = null

        override suspend fun restore() = Unit

        override suspend fun signInWithGoogle(idToken: String): Account {
            failure?.let { throw it }
            googleTokens += idToken
            return account
        }

        val appleSignIns = mutableListOf<Triple<String, String, String?>>()

        override suspend fun signInWithApple(
            identityToken: String,
            rawNonce: String,
            fullName: String?,
        ): Account {
            failure?.let { throw it }
            appleSignIns += Triple(identityToken, rawNonce, fullName)
            return account
        }

        override suspend fun signInForDevelopment(): Account {
            failure?.let { throw it }
            return account
        }

        override suspend fun fetchAccount(): Account = account

        override suspend fun signOut() = Unit
    }
}
