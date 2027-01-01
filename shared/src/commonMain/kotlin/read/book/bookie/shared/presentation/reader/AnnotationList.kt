package read.book.bookie.shared.presentation.reader

/** 「내 문장」 목록의 필터 */
enum class AnnotationFilter { All, Liked, Memo }

/** 「내 문장」 목록: [filter] 에 맞는 것만 책 순서로, 각자의 위치와 함께. */
fun List<Annotation>.inBookOrder(
    book: ReaderBook,
    filter: AnnotationFilter,
): List<Pair<Annotation, ReadingPosition>> =
    filter {
        when (filter) {
            AnnotationFilter.All -> true
            AnnotationFilter.Liked -> it.liked
            AnnotationFilter.Memo -> !it.memo.isNullOrBlank()
        }
    }.map { it to book.positionOfSentence(it.paragraphId, it.sentenceId) }
        .sortedBy { it.second }
