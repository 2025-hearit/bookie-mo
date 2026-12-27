package read.book.bookie.shared.presentation.reader.share

/** 카드에서 문장이 차지할 수 있는 자리. 글자는 [min] 까지만 줄이고, 그래도 넘치면 말줄임으로 자른다. */
internal data class TextFit(
    val min: Int,
    val maxHeight: Float,
    val maxLines: Int,
)

internal data class FittedText(
    val size: Int,
    val lines: List<String>,
)

/**
 * 앞에서부터 [fit] 에 다 들어가는 문장까지만 골라 [fitText] 로 맞춘다.
 *
 * 첫 문장부터 넘치면 그 문장만 넣고 말줄임으로 자른다.
 */
internal fun fitSentences(
    sentences: List<String>,
    maxSize: Int,
    fit: TextFit,
    maxWidth: Float,
    lineHeight: Float,
    unitWidth: (String) -> Float,
): FittedText {
    var text = sentences.first()
    for (sentence in sentences.drop(1)) {
        val longer = "$text $sentence"
        if (!fit.holds(wrapWords(longer, maxWidth / fit.min, unitWidth).size, fit.min, lineHeight)) break
        text = longer
    }
    return fitText(text, maxSize, fit, maxWidth, lineHeight, unitWidth)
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
    fit: TextFit,
    maxWidth: Float,
    lineHeight: Float,
    unitWidth: (String) -> Float,
): FittedText {
    for (size in maxSize downTo fit.min) {
        val lines = wrapWords(text, maxWidth / size, unitWidth)
        if (fit.holds(lines.size, size, lineHeight)) return FittedText(size, lines)
    }
    val count = (fit.maxLines downTo 1).firstOrNull { fit.holds(it, fit.min, lineHeight) } ?: 1
    val lines = wrapWords(text, maxWidth / fit.min, unitWidth).take(count)
    return FittedText(fit.min, lines.dropLast(1) + (lines.last().dropLast(1).trimEnd(' ', ',', '.') + "…"))
}

private fun TextFit.holds(
    lineCount: Int,
    size: Int,
    lineHeight: Float,
) = lineCount <= maxLines && lineCount * size * lineHeight <= maxHeight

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
