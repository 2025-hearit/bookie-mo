package read.book.bookie.shared.presentation.splash

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Apple 이 정한 모양의 시스템 버튼. Android 에는 없으므로 아무것도 그리지 않는다. */
@Composable
internal expect fun AppleSignInButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
)
