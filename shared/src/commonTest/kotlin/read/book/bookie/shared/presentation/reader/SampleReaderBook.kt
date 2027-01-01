package read.book.bookie.shared.presentation.reader

private fun paragraph(
    id: String,
    text: String,
) = ReaderBlock.Paragraph(id, text, listOf(SentenceRange("$id-s1", 0, text.length)), epigraph = false)

// 1장: 본문 600자 + 400자, 2장: 본문 1000자. 장 번호·제목은 읽는 양에 넣지 않는다.
/** 진행률·검색·책갈피 테스트가 같이 쓰는 책 */
internal val sampleReaderBook =
    ReaderBook(
        id = "tale",
        title = "이야기",
        author = "",
        chapters =
            listOf(
                ReaderChapter(
                    0,
                    1,
                    "첫 장",
                    listOf(
                        ReaderBlock.Label("1장"),
                        ReaderBlock.Title("첫 장"),
                        paragraph("c1-p001", "가".repeat(600)),
                        paragraph("c1-p002", "나".repeat(392) + "데미안을 만났다"),
                    ),
                ),
                ReaderChapter(
                    1,
                    2,
                    "둘째 장",
                    listOf(
                        ReaderBlock.Label("2장"),
                        ReaderBlock.Title("둘째 장"),
                        ReaderBlock.SectionBreak,
                        paragraph("c2-p001", "다".repeat(991) + "Demian\n이다"),
                    ),
                ),
            ),
    )
