package read.book.bookie.shared.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle
import platform.UIKit.statusBarStyle

/**
 * iOS 는 Info.plist 의 `UIViewControllerBasedStatusBarAppearance = NO` 설정이 있어야
 * 앱 전체 상태바 스타일을 여기서 바꿀 수 있다.
 */
@Suppress("DEPRECATION")
@Composable
actual fun SystemBarsAppearance(
    dark: Boolean,
    navigationBarDark: Boolean,
) {
    DisposableEffect(dark) {
        val app = UIApplication.sharedApplication
        val previous = app.statusBarStyle
        app.setStatusBarStyle(if (dark) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent)
        // 화면을 떠나면 들어오기 전 스타일로 되돌린다.
        onDispose { app.setStatusBarStyle(previous) }
    }
}
