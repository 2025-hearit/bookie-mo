package read.book.bookie.shared.presentation.sentences

import androidx.compose.ui.graphics.Color
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.sentence_demian_circle
import bookie.shared.generated.resources.sentence_demian_glow_dark
import bookie.shared.generated.resources.sentence_demian_glow_light
import bookie.shared.generated.resources.sentence_frankenstein_glow_dark
import bookie.shared.generated.resources.sentence_frankenstein_glow_light
import bookie.shared.generated.resources.sentence_frankenstein_ring
import bookie.shared.generated.resources.sentence_pride_circle
import bookie.shared.generated.resources.sentence_small_glow_dark
import bookie.shared.generated.resources.sentence_small_glow_light
import bookie.shared.generated.resources.sentences_quote_demian
import bookie.shared.generated.resources.sentences_quote_frankenstein
import bookie.shared.generated.resources.sentences_quote_metamorphosis
import bookie.shared.generated.resources.sentences_quote_pride
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import read.book.bookie.shared.presentation.library.LibraryBook

internal data class SentenceGlow(
    val light: DrawableResource,
    val dark: DrawableResource,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

internal data class SentenceCoverArt(
    val image: DrawableResource,
    val left: Float,
    val top: Float,
    val diameter: Float,
)

private val smallGlow =
    SentenceGlow(
        Res.drawable.sentence_small_glow_light,
        Res.drawable.sentence_small_glow_dark,
        left = 15.6f,
        top = -135f,
        width = 271.2f,
        height = 320f,
    )

internal enum class SavedSentence(
    val book: LibraryBook,
    val quote: StringResource,
    val glow: SentenceGlow,
    val gradientStart: Color,
    val gradientEnd: Color,
    val cornerRadius: Int,
    val quoteSize: Int,
    val fullWidth: Boolean = false,
    val cardHeight: Int = 250,
    val coverArt: SentenceCoverArt? = null,
    val liked: Boolean = false,
    val memoCount: Int = 0,
    val fromConversation: Boolean = false,
) {
    Demian(
        book = LibraryBook.Demian,
        quote = Res.string.sentences_quote_demian,
        glow =
            SentenceGlow(
                Res.drawable.sentence_demian_glow_light,
                Res.drawable.sentence_demian_glow_dark,
                left = 96f,
                top = -135f,
                width = 432f,
                height = 320f,
            ),
        gradientStart = Color(0xFF277656),
        gradientEnd = Color(0xFF194B37),
        cornerRadius = 6,
        quoteSize = 20,
        fullWidth = true,
        coverArt =
            SentenceCoverArt(
                Res.drawable.sentence_demian_circle,
                left = 5.04f,
                top = 21.6f,
                diameter = 17.92f,
            ),
        memoCount = 1,
    ),
    Pride(
        book = LibraryBook.Pride,
        quote = Res.string.sentences_quote_pride,
        glow = smallGlow,
        gradientStart = Color(0xFFFF7132),
        gradientEnd = Color(0xFFC04820),
        cornerRadius = 6,
        quoteSize = 17,
        coverArt =
            SentenceCoverArt(
                Res.drawable.sentence_pride_circle,
                left = 2.8f,
                top = 26.4f,
                diameter = 22.4f,
            ),
        fromConversation = true,
    ),
    Metamorphosis(
        book = LibraryBook.Metamorphosis,
        quote = Res.string.sentences_quote_metamorphosis,
        glow = smallGlow,
        gradientStart = Color(0xFFFFF83B),
        gradientEnd = Color(0xFFC29E26),
        cornerRadius = 12,
        quoteSize = 17,
        liked = true,
    ),
    Frankenstein(
        book = LibraryBook.Frankenstein,
        quote = Res.string.sentences_quote_frankenstein,
        glow =
            SentenceGlow(
                Res.drawable.sentence_frankenstein_glow_light,
                Res.drawable.sentence_frankenstein_glow_dark,
                left = 96f,
                top = -102f,
                width = 432f,
                height = 232f,
            ),
        gradientStart = Color(0xFF5E49AF),
        gradientEnd = Color(0xFF3C2E70),
        cornerRadius = 12,
        quoteSize = 18,
        fullWidth = true,
        cardHeight = 140,
        coverArt =
            SentenceCoverArt(
                Res.drawable.sentence_frankenstein_ring,
                left = 5.6f,
                top = 20.8f,
                diameter = 16.8f,
            ),
        liked = true,
    ),
}
