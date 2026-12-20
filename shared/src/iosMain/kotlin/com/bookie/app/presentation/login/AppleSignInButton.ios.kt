package com.bookie.app.presentation.login

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.AuthenticationServices.ASAuthorizationAppleIDButton
import platform.AuthenticationServices.ASAuthorizationAppleIDButtonStyleBlack
import platform.AuthenticationServices.ASAuthorizationAppleIDButtonStyleWhite
import platform.AuthenticationServices.ASAuthorizationAppleIDButtonTypeContinue
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIControlEventTouchUpInside
import platform.darwin.NSObject

/** 버튼을 눌렀을 때 Compose 쪽 [onClick] 을 부른다. UIKit 의 target-action 은 약한 참조라 remember 로 붙잡아 둔다. */
@OptIn(BetaInteropApi::class)
private class AppleButtonTarget(
    var onClick: () -> Unit,
) : NSObject() {
    @ObjCAction
    fun tapped() = onClick()
}

/** 밝은 화면은 검은 버튼, 어두운 화면은 흰 버튼 (HIG). 화면 모드가 바뀌면 버튼을 새로 만든다. */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun AppleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val target = remember { AppleButtonTarget(onClick) }
    SideEffect { target.onClick = onClick }
    val dark = isSystemInDarkTheme()
    key(dark) {
        UIKitView(
            factory = {
                ASAuthorizationAppleIDButton(
                    authorizationButtonType = ASAuthorizationAppleIDButtonTypeContinue,
                    authorizationButtonStyle = if (dark) ASAuthorizationAppleIDButtonStyleWhite else ASAuthorizationAppleIDButtonStyleBlack,
                ).apply {
                    cornerRadius = 12.0
                    addTarget(target, NSSelectorFromString("tapped"), UIControlEventTouchUpInside)
                }
            },
            modifier = modifier,
        )
    }
}
