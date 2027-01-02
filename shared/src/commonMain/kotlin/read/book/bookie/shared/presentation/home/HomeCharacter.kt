package read.book.bookie.shared.presentation.home

import androidx.compose.ui.graphics.Color
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_creature
import bookie.shared.generated.resources.home_creature_quote
import bookie.shared.generated.resources.home_darcy
import bookie.shared.generated.resources.home_darcy_quote
import bookie.shared.generated.resources.home_demian
import bookie.shared.generated.resources.home_demian_author
import bookie.shared.generated.resources.home_demian_quote
import bookie.shared.generated.resources.home_elizabeth
import bookie.shared.generated.resources.home_elizabeth_quote
import bookie.shared.generated.resources.home_gregor
import bookie.shared.generated.resources.home_gregor_quote
import bookie.shared.generated.resources.home_kromer
import bookie.shared.generated.resources.home_kromer_quote
import bookie.shared.generated.resources.home_sinclair
import bookie.shared.generated.resources.home_sinclair_quote
import bookie.shared.generated.resources.library_frankenstein
import bookie.shared.generated.resources.library_frankenstein_author
import bookie.shared.generated.resources.library_metamorphosis
import bookie.shared.generated.resources.library_metamorphosis_author
import bookie.shared.generated.resources.library_pride
import bookie.shared.generated.resources.library_pride_author
import org.jetbrains.compose.resources.StringResource
import read.book.bookie.designsystem.foundation.BookieIllustration

/**
 * 홈에서 인물과 함께 바뀌는 책 정보와 색
 *
 * @param heroTop 상단 배경의 위쪽 색
 * @param heroBottom 상단 배경의 아래쪽과 대화 버튼 색. 둘 다 흰 글자가 올라간다.
 * @param tint 인물 카드 배경
 */
internal enum class HomeBook(
    val id: String,
    val title: StringResource,
    val author: StringResource,
    val heroTop: Color,
    val heroBottom: Color,
    val tint: Color,
) {
    Demian(
        id = "demian",
        title = Res.string.home_demian,
        author = Res.string.home_demian_author,
        heroTop = Color(0xFF4A8668),
        heroBottom = Color(0xFF305E47),
        tint = Color(0xFFD9E4DC),
    ),
    Pride(
        id = "pride",
        title = Res.string.library_pride,
        author = Res.string.library_pride_author,
        heroTop = Color(0xFFC56A4A),
        heroBottom = Color(0xFF9C472B),
        tint = Color(0xFFF3E1D8),
    ),
    Metamorphosis(
        id = "metamorphosis",
        title = Res.string.library_metamorphosis,
        author = Res.string.library_metamorphosis_author,
        heroTop = Color(0xFFA98733),
        heroBottom = Color(0xFF7A5F1C),
        tint = Color(0xFFF2EBCB),
    ),
    Frankenstein(
        id = "frankenstein",
        title = Res.string.library_frankenstein,
        author = Res.string.library_frankenstein_author,
        heroTop = Color(0xFF7466AE),
        heroBottom = Color(0xFF4B3F80),
        tint = Color(0xFFDFDAEC),
    ),
}

/**
 * 홈 상단과 「책 속 인물들」에 나오는 인물. 선언 순서가 목록 순서다.
 *
 * @param faceCenter 전신 그림 너비에서 얼굴 가운데의 위치(0~1). 카드에서 얼굴을 가운데 둘 때 쓴다.
 */
internal enum class HomeCharacter(
    val displayName: StringResource,
    val quote: StringResource,
    val book: HomeBook,
    val illustration: BookieIllustration,
    val faceCenter: Float,
) {
    Demian(Res.string.home_demian, Res.string.home_demian_quote, HomeBook.Demian, BookieIllustration.Demian, 0.515f),
    Sinclair(Res.string.home_sinclair, Res.string.home_sinclair_quote, HomeBook.Demian, BookieIllustration.Sinclair, 0.51f),
    Darcy(Res.string.home_darcy, Res.string.home_darcy_quote, HomeBook.Pride, BookieIllustration.Darcy, 0.588f),
    Gregor(Res.string.home_gregor, Res.string.home_gregor_quote, HomeBook.Metamorphosis, BookieIllustration.Gregor, 0.758f),
    Creature(Res.string.home_creature, Res.string.home_creature_quote, HomeBook.Frankenstein, BookieIllustration.Creature, 0.659f),
    Elizabeth(Res.string.home_elizabeth, Res.string.home_elizabeth_quote, HomeBook.Pride, BookieIllustration.Elizabeth, 0.45f),
    Kromer(Res.string.home_kromer, Res.string.home_kromer_quote, HomeBook.Demian, BookieIllustration.Kromer, 0.499f),
}

/** 한글 이름이 받침으로 끝나는지. 「과/와」를 고를 때 쓴다. */
internal fun String.endsWithFinalConsonant(): Boolean {
    val last = lastOrNull() ?: return false
    return last in '가'..'힣' && (last - '가') % 28 != 0
}
