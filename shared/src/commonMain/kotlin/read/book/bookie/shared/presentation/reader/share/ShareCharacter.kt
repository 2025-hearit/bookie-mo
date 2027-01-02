package read.book.bookie.shared.presentation.reader.share

import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_share_character_demian
import bookie.shared.generated.resources.reader_share_character_kromer
import bookie.shared.generated.resources.reader_share_character_sinclair
import bookie.shared.generated.resources.share_woodcut_demian_dark
import bookie.shared.generated.resources.share_woodcut_demian_light
import bookie.shared.generated.resources.share_woodcut_kromer_dark
import bookie.shared.generated.resources.share_woodcut_kromer_light
import bookie.shared.generated.resources.share_woodcut_sinclair_dark
import bookie.shared.generated.resources.share_woodcut_sinclair_light
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import read.book.bookie.designsystem.foundation.BookieIllustration

/**
 * 문장 카드에 넣을 수 있는 인물
 *
 * @param woodcutDark 밝은 바탕에 찍는 판화 그림. 투명도만 쓰고 색은 카드가 입힌다.
 * @param woodcutLight 어두운 바탕에 밝은 잉크로 찍는 판화 그림
 * @param names 본문에서 이 인물을 부르는 이름. 말하는 인물을 찾을 때 쓴다.
 */
internal enum class ShareCharacter(
    val displayName: StringResource,
    val illustration: BookieIllustration,
    val woodcutDark: DrawableResource,
    val woodcutLight: DrawableResource,
    val names: List<String>,
) {
    Sinclair(
        Res.string.reader_share_character_sinclair,
        BookieIllustration.Sinclair,
        Res.drawable.share_woodcut_sinclair_dark,
        Res.drawable.share_woodcut_sinclair_light,
        listOf("싱클레어"),
    ),
    Demian(
        Res.string.reader_share_character_demian,
        BookieIllustration.Demian,
        Res.drawable.share_woodcut_demian_dark,
        Res.drawable.share_woodcut_demian_light,
        listOf("데미안", "막스"),
    ),
    Kromer(
        Res.string.reader_share_character_kromer,
        BookieIllustration.Kromer,
        Res.drawable.share_woodcut_kromer_dark,
        Res.drawable.share_woodcut_kromer_light,
        listOf("크로머", "프란츠"),
    ),
}

/**
 * 책마다 카드에 넣을 수 있는 인물
 *
 * @param narrator 지문을 말하는 인물. 대사를 누가 말했는지 모를 때도 이 인물을 쓴다.
 * @param others 그림은 없지만 대사를 말하는 인물의 이름. 「그가 말했다」의 「그」가 이 인물일 수 있다.
 */
internal class ShareCast(
    val narrator: ShareCharacter,
    val characters: List<ShareCharacter>,
    val others: List<String>,
) {
    companion object {
        /** 등록하지 않은 책은 null. 인물 없이 그린다. */
        fun of(bookId: String): ShareCast? =
            when (bookId) {
                "demian" -> {
                    ShareCast(
                        narrator = ShareCharacter.Sinclair,
                        characters = listOf(ShareCharacter.Sinclair, ShareCharacter.Demian, ShareCharacter.Kromer),
                        others = listOf("데미안 부인", "에바", "피스토리우스", "베크", "크나우어", "베아트리체", "아버지", "어머니"),
                    )
                }

                else -> {
                    null
                }
            }
    }
}
