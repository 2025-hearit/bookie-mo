package read.book.bookie.shared.presentation.common

import androidx.compose.runtime.Composable

/**
 * 상태바(와 Android 내비게이션 바) 아이콘 색을 리더 테마에 맞춘다.
 *
 * 플랫폼마다 API 가 달라서 `expect` 로 선언하고, `androidMain` / `iosMain` 에 `actual` 구현을 둔다.
 *
 * @param dark true 면 어두운 배경 → 밝은 아이콘
 */
@Composable
expect fun SystemBarsAppearance(dark: Boolean)
