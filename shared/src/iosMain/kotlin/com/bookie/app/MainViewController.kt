package com.bookie.app

import androidx.compose.ui.window.ComposeUIViewController

// TODO(#7): iOS 로그인은 Sign in with Apple(POST /v1/auth/apple)로 붙인다. 그때 Keychain TokenStorage 와
//  AppleIdTokenProvider 를 만들어 BookieApp(auth) 로 바꾼다. 지금은 로그인 없이 바로 홈을 보여 준다.
// TODO(#10): 책 구매는 StoreKit 2 로 StoreBilling 을 구현해 BookieApp(auth, billing) 으로 넘긴다
//  (UnavailableStoreBilling 의 주석 참고). 그 전까지 iOS 에는 '책 사기'가 보이지 않는다.
fun MainViewController() = ComposeUIViewController { App() }
