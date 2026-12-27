package read.book.bookie.shared.data.auth

import kotlinx.coroutines.flow.Flow
import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.auth.AppleSignInProvider
import read.book.bookie.shared.domain.auth.AppleSignInResult
import read.book.bookie.shared.domain.auth.AuthRepository
import read.book.bookie.shared.domain.auth.SignInResult

/** @param clearCachedTokens API 클라이언트가 메모리에 들고 있는 토큰을 버린다. 계정이 바뀔 때 부른다. */
internal class DefaultAuthRepository(
    private val api: AuthApi,
    private val session: AuthSession,
    private val appleSignIn: AppleSignInProvider?,
    private val clearCachedTokens: () -> Unit,
) : AuthRepository {
    override val canSignInWithApple: Boolean = appleSignIn != null

    override val sessionExpired: Flow<Unit> = session.expired

    override fun isSignedIn(): Boolean = session.isSignedIn()

    override suspend fun signInWithApple(): SignInResult {
        val provider = appleSignIn ?: return SignInResult.Failed
        return mapDataErrors {
            val nonce = AppleNonce.create()
            when (val result = provider.requestCredential(nonce.hashed)) {
                is AppleSignInResult.Success -> {
                    val response =
                        api.appleLogin(
                            AppleLoginRequest(
                                idToken = result.identityToken,
                                nonce = nonce.raw,
                                name = result.fullName,
                                authorizationCode = result.authorizationCode,
                            ),
                        )
                    session.start(response.toTokens())
                    clearCachedTokens()
                    SignInResult.SignedIn
                }

                AppleSignInResult.Canceled -> SignInResult.Canceled

                AppleSignInResult.Failed -> SignInResult.Failed
            }
        }
    }

    override fun continueAsGuest() {
        if (session.endAccount()) clearCachedTokens()
    }
}
