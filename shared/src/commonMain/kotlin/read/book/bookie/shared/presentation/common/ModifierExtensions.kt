package read.book.bookie.shared.presentation.common

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * 삽화 요소의 좌표와 너비·높이에 [scale]을 적용해 화면 크기에 맞춰 배치한다.
 * `unbounded = true`로 배경 빛처럼 부모보다 큰 요소도 지정한 크기로 측정한다.
 */
internal fun Modifier.artBounds(
    scale: Float,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
): Modifier =
    artOffset(scale, x, y)
        .wrapContentSize(Alignment.TopStart, unbounded = true)
        .size(width.dp * scale, height.dp * scale)

/**
 * 요소의 측정 크기는 유지하고 [x]와 [y]에 [scale]을 적용해 위치를 옮긴다.
 * 레이아웃 방향과 관계없이 양수 [x]는 오른쪽, 양수 [y]는 아래쪽이다.
 */
internal fun Modifier.artOffset(
    scale: Float,
    x: Float,
    y: Float,
): Modifier = absoluteOffset(x.dp * scale, y.dp * scale)

internal fun Modifier.noRippleSelectable(
    selected: Boolean,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier =
    selectable(
        selected = selected,
        interactionSource = null,
        indication = null,
        role = role,
        onClick = onClick,
    )
