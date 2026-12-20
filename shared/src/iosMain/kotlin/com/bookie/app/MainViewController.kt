package com.bookie.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bookie.app.data.account.AppleSignInBridge
import com.bookie.app.di.createIosAppAuth
import platform.UIKit.UIViewController

/**
 * iOS 진입점. 로그인하지 않았으면 Sign in with Apple 화면, 로그인했으면 홈.
 *
 * @param appleSignIn Swift 의 `AppleSignInController` (iosApp `AppleSignIn.swift`)
 * @param devLoginEnabled 디버그 빌드에서만 true
 */
fun MainViewController(
    appleSignIn: AppleSignInBridge,
    devLoginEnabled: Boolean,
): UIViewController {
    val auth = createIosAppAuth(appleSignIn, devLoginEnabled)
    return ComposeUIViewController { BookieApp(auth) }
}
