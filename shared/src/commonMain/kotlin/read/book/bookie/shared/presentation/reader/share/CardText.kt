package read.book.bookie.shared.presentation.reader.share

/** 카드 문장의 크기 후보. [min] 까지 줄여도 [maxHeight] 를 넘으면 다음 후보로 넘어간다. */
internal data class TextFit(
    val min: Int,
    val maxHeight: Float,
)

internal data class FittedText(
    val size: Int,
    val lines: List<String>,
)

/**
 * 앞에서부터 첫 번째 후보([fits] 의 첫 항목) 크기로 다 보이는 문장까지만 골라 [fitText] 로 맞춘다.
 *
 * 문장 중간에서 끊지 않는다. 첫 문장부터 넘치면 그 문장만 더 작은 글자로 넣는다.
 */
internal fun fitSentences(
    sentences: List<String>,
    maxSize: Int,
    fits: List<TextFit>,
    maxWidth: Float,
    lineHeight: Float,
    unitWidth: (String) -> Float,
): FittedText {
    val readable = fits.first()
    var text = sentences.first()
    for (sentence in sentences.drop(1)) {
        val longer = "$text $sentence"
        val lines = wrapWords(longer, maxWidth / readable.min, unitWidth)
        if (lines.size * readable.min * lineHeight > readable.maxHeight) break
        text = longer
    }
    return fitText(text, maxSize, fits, maxWidth, lineHeight, unitWidth)
}

/**
 * 문장이 카드에 들어가는 가장 큰 글자 크기와 줄을 찾는다. 끝까지 안 들어가면 말줄임으로 자른다.
 *
 * @param lineHeight 글자 크기에 대한 줄 높이의 비율
 * @param unitWidth 글자 크기가 1 일 때의 너비
 */
internal fun fitText(
    text: String,
    maxSize: Int,
    fits: List<TextFit>,
    maxWidth: Float,
    lineHeight: Float,
    unitWidth: (String) -> Float,
): FittedText {
    var size = maxSize
    for (fit in fits) {
        while (size >= fit.min) {
            val lines = wrapWords(text, maxWidth / size, unitWidth)
            if (lines.size * size * lineHeight <= fit.maxHeight) return FittedText(size, lines)
            size--
        }
    }
    val last = fits.last()
    val count = (last.maxHeight / (last.min * lineHeight)).toInt().coerceAtLeast(1)
    val lines = wrapWords(text, maxWidth / last.min, unitWidth).take(count)
    return FittedText(last.min, lines.dropLast(1) + (lines.last().dropLast(1).trimEnd() + "…"))
}

/** 한글이 단어 중간에서 끊기지 않게 띄어쓰기에서만 줄을 바꾼다. 한 줄보다 긴 단어만 글자 단위로 자른다. */
internal fun wrapWords(
    text: String,
    maxWidth: Float,
    widthOf: (String) -> Float,
): List<String> {
    val lines = mutableListOf<String>()
    var line = ""
    for (word in text.split(' ').filter { it.isNotEmpty() }) {
        val joined = if (line.isEmpty()) word else "$line $word"
        if (widthOf(joined) <= maxWidth) {
            line = joined
            continue
        }
        if (line.isNotEmpty()) lines += line
        line = word
        while (line.length > 1 && widthOf(line) > maxWidth) {
            val count = (line.length - 1 downTo 1).firstOrNull { widthOf(line.take(it)) <= maxWidth } ?: 1
            lines += line.take(count)
            line = line.drop(count)
        }
    }
    if (line.isNotEmpty()) lines += line
    return lines
}
