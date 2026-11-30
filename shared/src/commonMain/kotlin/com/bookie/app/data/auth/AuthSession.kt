package com.bookie.app.data.auth

import com.bookie.app.data.network.ApiConfig
import com.russhwolf.settings.Settings
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode

internal data class Tokens(val accessToken: String, val refreshToken: String)

/**
 * 토큰을 저장하고 갱신한다. 지금은 개발용 로그인만 한다(Google·Apple 로그인은 따로).
 *
 * 토큰을 일반 설정에 그대로 둔다. 실제 로그인을 붙일 때 Keystore / Keychain 으로 옮겨야 한다.
 */
internal class AuthSession(
    private val api: AuthApi,
    private val settings: Settings,
) {
    suspend fun load(): Tokens {
        val access = settings.getStringOrNull(KEY_ACCESS)
        val refresh = settings.getStringOrNull(KEY_REFRESH)
        return if (access != null && refresh != null) Tokens(access, refresh) else login()
    }

    /** refresh token 은 한 번 쓰면 바뀌므로 응답의 새 토큰을 바로 저장한다. 거절되면 다시 로그인한다. */
    suspend fun refresh(refreshToken: String?): Tokens {
        if (refreshToken == null) return login()
        return try {
            api.refresh(refreshToken).save()
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.Unauthorized) throw e
            login()
        }
    }

    private suspend fun login(): Tokens = api.devLogin(ApiConfig.DEV_USER_NAME).save()

    private fun TokenResponse.save(): Tokens {
        settings.putString(KEY_ACCESS, accessToken)
        settings.putString(KEY_REFRESH, refreshToken)
        return Tokens(accessToken, refreshToken)
    }

    private companion object {
        const val KEY_ACCESS = "auth.accessToken"
        const val KEY_REFRESH = "auth.refreshToken"
    }
}
