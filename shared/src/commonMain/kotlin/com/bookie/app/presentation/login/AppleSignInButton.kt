package com.bookie.app.presentation.login

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * "Apple로 계속하기" 버튼. iOS 는 시스템 버튼(`ASAuthorizationAppleIDButton`)이라 로고·문구·색이 Apple HIG 그대로다.
 * Android 는 Apple 로그인을 붙이지 않아 화면에 나오지 않는다 (대체 버튼만 둔다).
 */
@Composable
internal expect fun AppleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier,
)
