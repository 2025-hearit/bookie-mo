package read.book.bookie.shared.presentation.common

import androidx.compose.runtime.Composable

/**
 * 배경 대비에 맞춰 상태바와 Android 내비게이션 바의 아이콘 색을 정한다.
 *
 * 플랫폼마다 API 가 달라서 `expect` 로 선언하고, `androidMain` / `iosMain` 에 `actual` 구현을 둔다.
 *
 * @param dark 상태바 배경이 어두우면 밝은 아이콘을 사용한다.
 * @param navigationBarDark Android 내비게이션 바 배경이 어두우면 밝은 아이콘을 사용한다.
 */
@Composable
expect fun SystemBarsAppearance(
    dark: Boolean,
    navigationBarDark: Boolean = dark,
)
