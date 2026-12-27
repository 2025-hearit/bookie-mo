package read.book.bookie.shared.presentation.splash

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.auth.AuthRepository
import read.book.bookie.shared.domain.auth.SignInResult
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.splash.contract.SignInError
import read.book.bookie.shared.presentation.splash.contract.SplashEffect
import read.book.bookie.shared.presentation.splash.contract.SplashIntent
import read.book.bookie.shared.presentation.splash.contract.SplashUiState

internal class SplashViewModel(
    private val repository: AuthRepository,
) : MviViewModel<SplashUiState, SplashIntent, SplashEffect>(SplashUiState(repository.canSignInWithApple)) {
    override fun onIntent(intent: SplashIntent) {
        when (intent) {
            SplashIntent.SignInWithApple -> {
                if (!currentState.isSigningIn) signInWithApple()
            }

            SplashIntent.ContinueAsGuest -> {
                if (currentState.isSigningIn) return
                repository.continueAsGuest()
                sendEffect(SplashEffect.OpenHome)
            }

            SplashIntent.DismissError -> {
                setState { copy(error = null) }
            }
        }
    }

    private fun signInWithApple() {
        setState { copy(isSigningIn = true, error = null) }
        viewModelScope.launch {
            var error: SignInError? = null
            try {
                when (repository.signInWithApple()) {
                    SignInResult.SignedIn -> sendEffect(SplashEffect.OpenHome)
                    SignInResult.Canceled -> Unit
                    SignInResult.Failed -> error = SignInError.Apple
                }
            } catch (_: DataError.Network) {
                error = SignInError.Network
            } catch (_: DataError) {
                error = SignInError.Server
            }
            setState { copy(isSigningIn = false, error = error) }
        }
    }
}
