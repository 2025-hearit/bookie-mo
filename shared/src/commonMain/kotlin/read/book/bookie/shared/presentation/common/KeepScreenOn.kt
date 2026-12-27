package read.book.bookie.shared.presentation.common

import androidx.compose.runtime.Composable

/** 이 Composable 이 화면에 있는 동안 화면이 꺼지지 않게 한다. 떠나면 원래대로 둔다. */
@Composable
expect fun KeepScreenOn()
