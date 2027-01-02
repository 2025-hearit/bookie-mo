package read.book.bookie.shared.presentation.reader.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.pow
import kotlin.math.sin
import org.jetbrains.compose.resources.painterResource
import read.book.bookie.shared.presentation.reader.ShareCardTone

// Figma 「세계문학」 20-1 카드 · 판화, 20-2 스토리 · 판화 기준

/**
 * 판화 카드의 색
 *
 * @param lightInk 어두운 바탕에 밝은 잉크로 찍는지. 인물 그림이 달라진다.
 */
internal data class WoodcutColors(
    val background: Color,
    val ink: Color,
    val lightInk: Boolean,
)

internal fun ShareCardTheme.woodcut(tone: ShareCardTone): WoodcutColors =
    when (tone) {
        ShareCardTone.Paper -> WoodcutColors(Color(0xFFF6F4EE), Color(0xFF17211C), lightInk = false)
        ShareCardTone.Ink -> WoodcutColors(Color(0xFF14171B), Color(0xFFF3EFE6), lightInk = true)
        ShareCardTone.Book -> WoodcutColors(base, Color(0xFFFFF6EC), lightInk = true)
    }

/** 판화 인물. 그림마다 폭이 달라서 배율을 맞추고 오른쪽 끝을 [right] 에 놓는다. */
@Composable
internal fun BoxScope.WoodcutCharacter(
    character: ShareCharacter?,
    colors: WoodcutColors,
    right: Dp,
    y: Dp,
    height: Dp,
) {
    val art = character ?: return
    val painter = painterResource(if (colors.lightInk) art.woodcutLight else art.woodcutDark)
    val width = height * (painter.intrinsicSize.width / painter.intrinsicSize.height)
    Image(
        painter,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(colors.ink),
        modifier =
            Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(right - width, y)
                .size(width, height),
    )
}

/** 판화 스토리 배경: 아래로 갈수록 굵어지는 물결무늬. 책 제목이 있는 곳은 줄이 더 굵어서 글자가 드러난다. */
@Composable
internal fun WoodcutStoryBackground(
    title: String,
    theme: ShareCardTheme,
    tone: ShareCardTone,
    modifier: Modifier = Modifier,
) {
    // 카드가 잘 보이게 밝은 카드에는 책 색, 어두운 카드에는 종이색을 깐다.
    val onBook = tone == ShareCardTone.Paper
    val background = if (onBook) theme.base else Color(0xFFE6E2D6)
    val ink = if (onBook) theme.light.copy(alpha = 0.8f) else Color(0xFFC9C4B4)
    val style = TextStyle(fontFamily = cardFonts(), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em)
    val measurer = rememberTextMeasurer(cacheSize = 0)
    Box(
        modifier.fillMaxSize().background(background).drawWithCache {
            val lines = wavePath(size, density, extra = 0f)
            val titleLines = wavePath(size, density, extra = TITLE_EXTRA_THICKNESS)
            // 긴 제목은 너비에 맞춰 줄인다.
            val widest = measurer.measure(title, style.copy(fontSize = TITLE_MAX_SIZE.sp), softWrap = false, maxLines = 1)
            val scale = (size.width * TITLE_WIDTH_RATIO / widest.size.width).coerceAtMost(1f)
            val text = measurer.measure(title, style.copy(fontSize = (TITLE_MAX_SIZE * scale).sp), softWrap = false, maxLines = 1)
            val topLeft = Offset((size.width - text.size.width) / 2, TITLE_CENTER_Y.dp.toPx() - text.size.height / 2f)
            val bounds = Rect(Offset.Zero, size)
            val mask = Paint().apply { blendMode = BlendMode.DstIn }
            onDrawBehind {
                drawPath(lines, ink)
                // 굵은 줄을 제목 모양으로 오려 낸다.
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(bounds, Paint())
                    drawPath(titleLines, ink)
                    canvas.saveLayer(bounds, mask)
                    drawText(text, color = Color.Black, topLeft = topLeft)
                    canvas.restore()
                    canvas.restore()
                }
            }
        },
    )
}

private const val TITLE_MAX_SIZE = 159
private const val TITLE_WIDTH_RATIO = 0.95f
private const val TITLE_CENTER_Y = 172
private const val TITLE_EXTRA_THICKNESS = 0.42f

private const val WAVE_PERIOD = 7f
private const val WAVE_STEP = 4f

/** 물결 줄을 모두 담은 길. [extra] 는 줄 간격에 대해 더 굵게 할 비율이다. */
private fun wavePath(
    size: Size,
    density: Float,
    extra: Float,
): Path {
    val width = size.width / density
    val height = size.height / density
    val steps = (width / WAVE_STEP).toInt() + 1
    val path = Path()
    var base = -WAVE_MARGIN
    while (base < height + WAVE_MARGIN) {
        val centers = FloatArray(steps + 1) { waveY(it * WAVE_STEP, base) }

        fun half(y: Float): Float {
            val down = (y / height).coerceIn(0f, 1f)
            return (0.16f + 0.30f * down.pow(1.3f) + extra * (1 - 0.25f * down)) * WAVE_PERIOD / 2
        }
        for (i in 0..steps) {
            val y = (centers[i] - half(centers[i])) * density
            if (i == 0) path.moveTo(0f, y) else path.lineTo(i * WAVE_STEP * density, y)
        }
        for (i in steps downTo 0) path.lineTo(i * WAVE_STEP * density, (centers[i] + half(centers[i])) * density)
        path.close()
        base += WAVE_PERIOD
    }
    return path
}

/** 물결이 위아래로 움직이는 폭보다 넉넉한 여백 */
private const val WAVE_MARGIN = 21f

/** y + 8·sin(x/75 + y/210) + 4.5·sin(x/33.5 − y/130) = [base] 를 만족하는 y. 기울기가 작아 몇 번만 되풀이하면 맞는다. */
private fun waveY(
    x: Float,
    base: Float,
): Float {
    var y = base
    repeat(6) { y = base - 8f * sin(x / 75f + y / 210f) - 4.5f * sin(x / 33.5f - y / 130f) }
    return y
}
