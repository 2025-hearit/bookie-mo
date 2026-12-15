package com.bookie.app

import androidx.compose.ui.window.ComposeUIViewController

// TODO(#7): iOS 로그인은 Sign in with Apple(POST /v1/auth/apple)로 붙인다. 그때 Keychain TokenStorage 와
//  AppleIdTokenProvider 를 만들어 BookieApp(auth) 로 바꾼다. 지금은 로그인 없이 바로 홈을 보여 준다.
fun MainViewController() = ComposeUIViewController { App() }
