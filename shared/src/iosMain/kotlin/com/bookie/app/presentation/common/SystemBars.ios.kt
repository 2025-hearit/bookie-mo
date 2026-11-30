package com.bookie.app.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

/**
 * iOS 는 Info.plist 의 `UIViewControllerBasedStatusBarAppearance = NO` 설정이 있어야
 * 앱 전체 상태바 스타일을 여기서 바꿀 수 있다.
 */
@Suppress("DEPRECATION")
@Composable
actual fun SystemBarsAppearance(dark: Boolean) {
    LaunchedEffect(dark) {
        UIApplication.sharedApplication.setStatusBarStyle(
            if (dark) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent,
        )
    }
}
