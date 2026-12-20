package read.book.bookie.shared.presentation.reader.layout

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import read.book.bookie.shared.presentation.reader.ReadingPosition
import read.book.bookie.shared.presentation.reader.ReaderBlock
import read.book.bookie.shared.presentation.reader.ReaderBook
import kotlin.math.max

/**
 * 레이아웃 기준값.
 * @param baseSp 본문 기본 글자 크기(sp) = 1em
 * @param emPx 1em 의 픽셀 값
 */
data class ReaderMetrics(
    val baseSp: Float,
    val emPx: Float,
    val density: Float,
    val defaultLineHeight: Float,
)

/** 블록 스타일 → Compose TextStyle */
fun ReaderBlock.textStyle(metrics: ReaderMetrics, color: Color): TextStyle {
    val s = style
    return TextStyle(
        color = color.copy(alpha = color.alpha * s.opacity),
        fontSize = (metrics.baseSp * s.fontSizeEm).sp,
        fontWeight = if (s.medium) FontWeight.Medium else FontWeight.Normal,
        textAlign = if (s.centered) TextAlign.Center else TextAlign.Start,
        letterSpacing = (s.letterSpacingEm / s.fontSizeEm).em,
        lineHeight = (s.lineHeight ?: metrics.defaultLineHeight).em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}

/** 블록 사이 간격(px): 위 블록 margin-bottom 과 아래 블록 margin-top 중 큰 값 (margin collapse). */
fun gapPx(prev: ReaderBlock?, next: ReaderBlock, metrics: ReaderMetrics): Float =
    if (prev == null) 0f else max(prev.style.marginBottom, next.style.marginTop) * metrics.emPx

/**
 * 페이지 한 장에 들어가는 조각.
 * 텍스트 블록이 페이지 경계에 걸리면 줄 단위로 잘라 [start]~[end] 글자 범위만 담는다.
 */
data class PageItem(
    val chapter: Int,
    val block: Int,
    val start: Int,
    val end: Int,
    val gapPx: Float,
)

data class Page(val chapter: Int, val items: List<PageItem>) {
    val position: ReadingPosition
        get() = items.firstOrNull()?.let { ReadingPosition(it.chapter, it.block, it.start) } ?: ReadingPosition(chapter)
}

fun List<Page>.indexOf(position: ReadingPosition): Int =
    indexOfLast { it.position <= position }.coerceAtLeast(0)

/**
 * 페이지를 직접 나눈다.
 * 블록마다 [TextMeasurer] 로 줄 배치를 측정하고, 남은 높이에 들어가는 줄까지만 현재 페이지에 넣는다.
 * 장마다 새 페이지에서 시작한다.
 */
object Paginator {

    fun paginate(
        book: ReaderBook,
        measurer: TextMeasurer,
        pageWidthPx: Int,
        pageHeightPx: Int,
        metrics: ReaderMetrics,
    ): List<Page> {
        val pages = mutableListOf<Page>()
        // 측정 오차로 마지막 줄이 잘리지 않게 약간의 여유를 둔다.
        val pageHeight = pageHeightPx - 2f * metrics.density

        for (chapter in book.chapters) {
            val items = mutableListOf<PageItem>()
            var y = 0f
            fun flush() {
                pages += Page(chapter.index, items.toList())
                items.clear()
                y = 0f
            }

            chapter.blocks.forEachIndexed { b, block ->
                val gap = gapPx(chapter.blocks.getOrNull(b - 1), block, metrics)
                val contentWidth = (pageWidthPx - block.style.marginHorizontal * 2 * metrics.emPx)
                    .coerceAtLeast(metrics.emPx * 4)
                val layout = measurer.measure(
                    text = block.text,
                    style = block.textStyle(metrics, Color.Unspecified),
                    constraints = Constraints(maxWidth = contentWidth.toInt()),
                )
                var line = 0
                while (line < layout.lineCount) {
                    val usedGap = if (items.isEmpty()) 0f else gap
                    val top = layout.getLineTop(line)
                    val available = pageHeight - y - usedGap
                    var last = line - 1
                    while (last + 1 < layout.lineCount && layout.getLineBottom(last + 1) - top <= available) last++
                    if (last < line) {
                        if (items.isNotEmpty()) {
                            flush()
                            continue
                        }
                        last = line // 한 줄이 페이지보다 큰 경우에도 최소 한 줄은 넣는다.
                    }
                    val end = if (last == layout.lineCount - 1) block.text.length else layout.getLineStart(last + 1)
                    items += PageItem(chapter.index, b, layout.getLineStart(line), end, usedGap)
                    y += usedGap + layout.getLineBottom(last) - top
                    line = last + 1
                    if (line < layout.lineCount) flush()
                }
            }
            if (items.isNotEmpty() || pages.none { it.chapter == chapter.index }) flush()
        }
        return pages
    }
}
