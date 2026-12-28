package read.book.bookie.shared.presentation.common

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun SystemBarsAppearance(
    dark: Boolean,
    navigationBarDark: Boolean,
) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, dark, navigationBarDark) {
        activity.enableEdgeToEdge(
            statusBarStyle = transparentSystemBar(dark),
            navigationBarStyle = transparentSystemBar(navigationBarDark),
        )
        // 화면을 떠나면 MainActivity 가 처음 켠 기본 스타일(시스템 테마를 따름)로 돌려 놓는다.
        onDispose { activity.enableEdgeToEdge() }
    }
}

private fun transparentSystemBar(dark: Boolean): SystemBarStyle =
    if (dark) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
