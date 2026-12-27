package read.book.bookie.shared.presentation.splash

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import read.book.bookie.shared.domain.auth.AuthRepository
import read.book.bookie.shared.domain.auth.SignInResult
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.presentation.splash.contract.SignInError
import read.book.bookie.shared.presentation.splash.contract.SplashEffect
import read.book.bookie.shared.presentation.splash.contract.SplashIntent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {
    private class FakeRepository : AuthRepository {
        var signIn: suspend () -> SignInResult = { SignInResult.SignedIn }
        var calls = 0
        override val canSignInWithApple = true
        override val sessionExpired = emptyFlow<Unit>()

        override fun isSignedIn() = false

        override suspend fun signInWithApple(): SignInResult {
            calls++
            return signIn()
        }

        override fun continueAsGuest() = Unit
    }

    private val repository = FakeRepository()
    private val viewModel by lazy { SplashViewModel(repository) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `로그인하면 홈을 연다`() = runTest {
        viewModel.onIntent(SplashIntent.SignInWithApple)
        assertEquals(SplashEffect.OpenHome, viewModel.effects.first())
        assertFalse(viewModel.state.value.isSigningIn)
    }

    @Test
    fun `로그인하는 동안 다시 눌러도 한 번만 요청한다`() = runTest {
        val gate = CompletableDeferred<SignInResult>()
        repository.signIn = { gate.await() }
        repeat(2) { viewModel.onIntent(SplashIntent.SignInWithApple) }
        assertTrue(viewModel.state.value.isSigningIn)
        gate.complete(SignInResult.Canceled)
        assertEquals(1, repository.calls)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isSigningIn)
    }

    @Test
    fun `실패한 이유를 나눠 보여 준다`() = runTest {
        val cases =
            listOf<Pair<suspend () -> SignInResult, SignInError>>(
                suspend { throw DataError.Network() } to SignInError.Network,
                suspend { throw DataError.Http(503) } to SignInError.Server,
                suspend { SignInResult.Failed } to SignInError.Apple,
            )
        cases.forEach { (result, expected) ->
            repository.signIn = result
            viewModel.onIntent(SplashIntent.SignInWithApple)
            assertEquals(expected, viewModel.state.value.error)
        }
        viewModel.onIntent(SplashIntent.DismissError)
        assertNull(viewModel.state.value.error)
    }
}
