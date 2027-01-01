package read.book.bookie.shared.presentation.reader

/** 책 안 검색 결과 하나. [snippet] 안에서 찾은 글자는 [matchStart] 부터 [matchEnd] 전까지다. */
data class SearchHit(
    val position: ReadingPosition,
    val paragraphId: String,
    val snippet: String,
    val matchStart: Int,
    val matchEnd: Int,
)

/** 검색 결과를 이 개수까지만 보여 준다. 흔한 글자 하나로 찾아도 목록이 끝없이 길어지지 않게. */
internal const val MAX_SEARCH_HITS = 200

/** 결과 문맥에서 찾은 글자 앞뒤로 보여 줄 글자 수 */
private const val SNIPPET_CONTEXT = 24

/** 본문 문단에서 [query] 를 찾는다. 대소문자는 가리지 않는다. 앞뒤 공백만 있거나 비어 있으면 결과가 없다. */
fun ReaderBook.search(query: String): List<SearchHit> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    val hits = mutableListOf<SearchHit>()
    for (chapter in chapters) {
        chapter.blocks.forEachIndexed { blockIndex, block ->
            if (block !is ReaderBlock.Paragraph) return@forEachIndexed
            var from = 0
            while (hits.size < MAX_SEARCH_HITS) {
                val at = block.text.indexOf(needle, from, ignoreCase = true)
                if (at < 0) break
                hits += block.hitAt(ReadingPosition(chapter.index, blockIndex, at), at, needle.length)
                from = at + needle.length
            }
            if (hits.size >= MAX_SEARCH_HITS) return hits
        }
    }
    return hits
}

private fun ReaderBlock.Paragraph.hitAt(
    position: ReadingPosition,
    at: Int,
    length: Int,
): SearchHit {
    val start = (at - SNIPPET_CONTEXT).coerceAtLeast(0)
    val end = (at + length + SNIPPET_CONTEXT).coerceAtMost(text.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < text.length) "…" else ""
    // 줄바꿈은 결과 한 줄에 담기 위해 공백으로 바꾼다. 글자 수가 같아서 위치는 그대로다.
    val body = text.substring(start, end).replace('\n', ' ')
    val matchStart = prefix.length + (at - start)
    return SearchHit(
        position = position,
        paragraphId = paragraphId,
        snippet = prefix + body + suffix,
        matchStart = matchStart,
        matchEnd = matchStart + length,
    )
}
