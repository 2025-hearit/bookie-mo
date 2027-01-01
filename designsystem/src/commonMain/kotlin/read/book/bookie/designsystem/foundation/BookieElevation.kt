package read.book.bookie.designsystem.foundation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

object BookieElevation {
    val Card = Shadow(radius = 24.dp, color = Color(0x40000000), offset = DpOffset(0.dp, 8.dp))
    val Sheet = Shadow(radius = 40.dp, color = Color(0x70000000), offset = DpOffset(0.dp, (-8).dp))
    val Cover = Shadow(radius = 28.dp, color = Color(0x40000000), offset = DpOffset(0.dp, 12.dp))
}
