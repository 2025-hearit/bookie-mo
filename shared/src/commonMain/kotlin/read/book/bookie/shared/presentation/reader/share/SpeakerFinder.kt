package read.book.bookie.shared.presentation.reader.share

import read.book.bookie.shared.presentation.reader.ReaderBlock
import read.book.bookie.shared.presentation.reader.ReaderBook

// 장 파일(chapter/v1)에는 문장을 누가 말했는지가 없어서 본문 표현으로 짐작한다. 틀릴 수 있으므로 사용자가 바꿀 수 있어야 한다.

/** [sentenceId] 를 말한 인물. 지문이거나 누가 말했는지 알 수 없으면 화자. 등록하지 않은 책이면 null */
internal fun ReaderBook.speakerOf(
    paragraphId: String,
    sentenceId: String,
): ShareCharacter? {
    val cast = ShareCast.of(id) ?: return null
    val blocks = chapters.firstOrNull { chapter -> chapter.blocks.any { it.paragraphId == paragraphId } }?.blocks.orEmpty()
    val index = blocks.indexOfFirst { it.paragraphId == paragraphId }
    val paragraph = blocks.getOrNull(index) as? ReaderBlock.Paragraph ?: return cast.narrator
    val sentence = paragraph.sentences.firstOrNull { it.id == sentenceId } ?: return cast.narrator

    val text = paragraph.text
    val quotes = quotesIn(text)
    val current = quotes.indexOfFirst { it.first < sentence.end && it.last >= sentence.start }
    if (current < 0) return cast.narrator

    val quote = quotes[current]
    val after = text.substring(quote.last + 1, quotes.getOrNull(current + 1)?.first ?: text.length)
    val before = text.substring(quotes.getOrNull(current - 1)?.let { it.last + 1 } ?: 0, quote.first)
    // 구분선을 넘으면 다른 장면이다.
    val previous =
        blocks
            .subList(0, index)
            .takeLastWhile { it is ReaderBlock.Paragraph }
            .takeLast(PRONOUN_LOOKBACK)
            .map { it.text }
    // 앞 문단이 「데미안이 말했다:」처럼 끝나면 이 문단의 대사를 이끈다.
    val lead = previous.lastOrNull()?.takeIf { it.trimEnd().endsWith(':') }?.let { it.substring(quotesIn(it).lastOrNull()?.let { q -> q.last + 1 } ?: 0) }

    val context = (previous + text.substring(0, quote.first)).joinToString("\n")
    return listOfNotNull(after, before, lead).firstNotNullOfOrNull { cast.attributedSpeaker(it, context) }?.character ?: cast.narrator
}

/** 찾은 인물. 그림이 없는 인물이면 [character] 가 null */
private class Attribution(
    val character: ShareCharacter?,
)

/** 「데미안이 말했다」처럼 말하는 동사 바로 앞의 주어를 찾는다. */
private fun ShareCast.attributedSpeaker(
    narration: String,
    context: String,
): Attribution? {
    val verb = SPEECH_VERB.find(narration) ?: return null
    val subject = SUBJECT.findAll(narration.substring(0, verb.range.first)).lastOrNull { nameOf(it) != null } ?: return null
    return when (val name = nameOf(subject)) {
        in FIRST_PERSON -> Attribution(narrator)
        in THIRD_PERSON -> lastMentioned(context + "\n" + narration.substring(0, subject.range.first))
        else -> characters.firstOrNull { name in it.names }?.let(::Attribution) ?: Attribution(null)
    }
}

private fun ShareCast.nameOf(subject: MatchResult): String? {
    val word = subject.groupValues[1]
    // 「하고 그가 말했다」처럼 앞말이 함께 잡히면 마지막 낱말만 본다.
    listOf(word, word.substringAfterLast(' ')).firstOrNull { it in FIRST_PERSON || it in THIRD_PERSON }?.let { return it }
    // 「막스 데미안」, 「에바 부인」처럼 앞뒤에 다른 말이 붙을 수 있다.
    return others.firstOrNull { it in word } ?: characters.flatMap { it.names }.firstOrNull { word.endsWith(it) }
}

/** 「그」가 가리키는 인물: 바로 앞에서 마지막으로 나온, 화자가 아닌 인물 */
private fun ShareCast.lastMentioned(context: String): Attribution? {
    val candidates =
        characters.filter { it != narrator }.flatMap { character -> character.names.map { it to character } } +
            others.map { it to null }
    val last =
        candidates
            .map { (name, character) -> Triple(context.lastIndexOf(name), name.length, character) }
            .filter { it.first >= 0 }
            // 「데미안 부인」은 「데미안」보다 먼저 고른다.
            .maxWithOrNull(compareBy({ it.first }, { it.second }))
            ?: return null
    return Attribution(last.third)
}

/** 큰따옴표로 묶인 대사의 범위(따옴표 포함). 닫는 따옴표가 없으면 문단 끝까지 이어진 대사로 본다. */
private fun quotesIn(text: String): List<IntRange> =
    buildList {
        var start = -1
        text.forEachIndexed { i, char ->
            when {
                start < 0 && char in OPENING_QUOTES -> {
                    start = i
                }

                start >= 0 && char in CLOSING_QUOTES -> {
                    add(start..i)
                    start = -1
                }
            }
        }
        if (start >= 0) add(start..text.lastIndex)
    }

private const val PRONOUN_LOOKBACK = 3
private const val OPENING_QUOTES = "“\"„"
private const val CLOSING_QUOTES = "”\""
private val FIRST_PERSON = setOf("나", "내", "난")
private val THIRD_PERSON = setOf("그", "그 애", "그 아이", "녀석")

/** 이름(앞말이 붙을 수 있음) + 주격 조사. 「나는 · 내가 · 난」도 함께 찾는다. */
private val SUBJECT = Regex("""(?<![가-힣])(난(?=\s)|(?:[가-힣]+ )?[가-힣]+?(?=(?:이|가|은|는|도)(?![가-힣])))""")
private val SPEECH_VERB = Regex("말했|말하|말을|물었|묻|대답|외쳤|외치|소리쳤|소리치|속삭|중얼|되물|덧붙|이야기했|설명했|명령했|대꾸|웃")
