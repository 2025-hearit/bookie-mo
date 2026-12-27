package read.book.bookie.shared.presentation.splash

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.AuthenticationServices.ASAuthorizationAppleIDButton
import platform.AuthenticationServices.ASAuthorizationAppleIDButtonStyle
import platform.AuthenticationServices.ASAuthorizationAppleIDButtonTypeContinue
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIControlEventTouchUpInside
import platform.darwin.NSObject

private const val CORNER_RADIUS = 12.0

/** UIKit 의 target-action 은 약한 참조라 remember 로 붙잡아 둔다. */
@OptIn(BetaInteropApi::class)
private class ButtonTarget(
    var onClick: () -> Unit,
) : NSObject() {
    @ObjCAction
    fun tapped() = onClick()
}

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun AppleSignInButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val target = remember { ButtonTarget(onClick) }
    SideEffect { target.onClick = onClick }
    val darkTheme = isSystemInDarkTheme()
    // 버튼 색은 만들 때만 정할 수 있어 화면 모드가 바뀌면 새로 만든다.
    key(darkTheme) {
        UIKitView(
            factory = {
                ASAuthorizationAppleIDButton(
                    authorizationButtonType = ASAuthorizationAppleIDButtonTypeContinue,
                    authorizationButtonStyle =
                        if (darkTheme) {
                            ASAuthorizationAppleIDButtonStyle.ASAuthorizationAppleIDButtonStyleWhite
                        } else {
                            ASAuthorizationAppleIDButtonStyle.ASAuthorizationAppleIDButtonStyleBlack
                        },
                ).apply {
                    cornerRadius = CORNER_RADIUS
                    addTarget(target, NSSelectorFromString("tapped"), UIControlEventTouchUpInside)
                }
            },
            // 네이티브 뷰의 바탕이 둥근 모서리 밖으로 보이지 않게 자른다.
            modifier = modifier.clip(RoundedCornerShape(CORNER_RADIUS.dp)),
            update = { it.enabled = enabled },
        )
    }
}
