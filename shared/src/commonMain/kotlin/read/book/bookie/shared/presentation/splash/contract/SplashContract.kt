package read.book.bookie.shared.presentation.splash.contract

internal data class SplashUiState(
    val canSignInWithApple: Boolean,
    val isSigningIn: Boolean = false,
    val error: SignInError? = null,
)

internal enum class SignInError { Network, Server, Apple }

internal sealed interface SplashIntent {
    data object SignInWithApple : SplashIntent

    data object ContinueAsGuest : SplashIntent

    data object DismissError : SplashIntent
}

internal sealed interface SplashEffect {
    data object OpenHome : SplashEffect
}
