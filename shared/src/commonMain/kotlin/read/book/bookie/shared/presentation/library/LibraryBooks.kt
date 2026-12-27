package read.book.bookie.shared.presentation.library

import androidx.compose.ui.graphics.Color
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_demian
import bookie.shared.generated.resources.home_demian_author
import bookie.shared.generated.resources.library_demian
import bookie.shared.generated.resources.library_demian_circle
import bookie.shared.generated.resources.library_demian_conversations
import bookie.shared.generated.resources.library_demian_glow_dark
import bookie.shared.generated.resources.library_demian_glow_light
import bookie.shared.generated.resources.library_elizabeth
import bookie.shared.generated.resources.library_frankenstein
import bookie.shared.generated.resources.library_frankenstein_author
import bookie.shared.generated.resources.library_frankenstein_glow_dark
import bookie.shared.generated.resources.library_frankenstein_glow_light
import bookie.shared.generated.resources.library_frankenstein_ring
import bookie.shared.generated.resources.library_kromer
import bookie.shared.generated.resources.library_metamorphosis
import bookie.shared.generated.resources.library_metamorphosis_author
import bookie.shared.generated.resources.library_metamorphosis_glow_dark
import bookie.shared.generated.resources.library_metamorphosis_glow_light
import bookie.shared.generated.resources.library_pride
import bookie.shared.generated.resources.library_pride_author
import bookie.shared.generated.resources.library_pride_circle
import bookie.shared.generated.resources.library_pride_conversations
import bookie.shared.generated.resources.library_pride_glow_dark
import bookie.shared.generated.resources.library_pride_glow_light
import bookie.shared.generated.resources.library_sinclair
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

internal data class LibraryCover(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glowLight: DrawableResource,
    val glowDark: DrawableResource,
    val art: CoverArt? = null,
    val cornerRadius: Int = 6,
    val titleSize: Float = 27.9f,
    val titleTop: Float = 41.85f,
    val authorTop: Float = 79.5f,
    val ink: Color = Color(0xFFFFF6EC),
)

internal data class CoverArt(
    val image: DrawableResource,
    val left: Float,
    val top: Float,
    val diameter: Float,
)

internal enum class LibraryPortrait(
    val image: DrawableResource,
    val background: Color,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    Sinclair(Res.drawable.library_sinclair, Color(0xFFCFDCCB), 2.92f, 6.21f, 18.1632f, 18.7824f),
    Kromer(Res.drawable.library_kromer, Color(0xFFDCCFC2), 2.09f, 6.01f, 19.8144f, 18.9888f),
    Demian(Res.drawable.library_demian, Color(0xFFC9D2E3), 2.92f, 5.99f, 18.1632f, 19.0101f),
    Elizabeth(Res.drawable.library_elizabeth, Color(0xFFF2D3C2), 3.12f, 4.87f, 17.7504f, 20.124f),
}

internal enum class LibraryBook(
    val title: StringResource,
    val author: StringResource,
    val englishTitle: String,
    val cover: LibraryCover,
    val progress: Float? = null,
    val conversationLabel: StringResource? = null,
    val portraits: List<LibraryPortrait> = emptyList(),
) {
    Demian(
        title = Res.string.home_demian,
        author = Res.string.home_demian_author,
        englishTitle = "DEMIAN",
        cover =
            LibraryCover(
                top = Color(0xFF23694D),
                middle = Color(0xFF1F5E45),
                bottom = Color(0xFF1B513B),
                glowLight = Res.drawable.library_demian_glow_light,
                glowDark = Res.drawable.library_demian_glow_dark,
                art = CoverArt(Res.drawable.library_demian_circle, left = 33.48f, top = 125.28f, diameter = 119.04f),
                titleTop = 32.55f,
                authorTop = 70.2f,
            ),
        progress = 0.6f,
        conversationLabel = Res.string.library_demian_conversations,
        portraits = listOf(LibraryPortrait.Sinclair, LibraryPortrait.Kromer, LibraryPortrait.Demian),
    ),
    Pride(
        title = Res.string.library_pride,
        author = Res.string.library_pride_author,
        englishTitle = "PRIDE & PREJUDICE",
        cover =
            LibraryCover(
                top = Color(0xFFFF652D),
                middle = Color(0xFFF05A28),
                bottom = Color(0xFFCE4D22),
                glowLight = Res.drawable.library_pride_glow_light,
                glowDark = Res.drawable.library_pride_glow_dark,
                art = CoverArt(Res.drawable.library_pride_circle, left = 18.6f, top = 153.12f, diameter = 148.8f),
                cornerRadius = 11,
                titleSize = 23.25f,
                authorTop = 73.5f,
            ),
        progress = 0.2f,
        conversationLabel = Res.string.library_pride_conversations,
        portraits = listOf(LibraryPortrait.Elizabeth),
    ),
    Metamorphosis(
        title = Res.string.library_metamorphosis,
        author = Res.string.library_metamorphosis_author,
        englishTitle = "THE METAMORPHOSIS",
        cover =
            LibraryCover(
                top = Color(0xFFFFDE35),
                middle = Color(0xFFF2C62F),
                bottom = Color(0xFFD0AA28),
                glowLight = Res.drawable.library_metamorphosis_glow_light,
                glowDark = Res.drawable.library_metamorphosis_glow_dark,
                ink = Color(0xFF242B35),
            ),
    ),
    Frankenstein(
        title = Res.string.library_frankenstein,
        author = Res.string.library_frankenstein_author,
        englishTitle = "FRANKENSTEIN",
        cover =
            LibraryCover(
                top = Color(0xFF54419D),
                middle = Color(0xFF4B3A8C),
                bottom = Color(0xFF413278),
                glowLight = Res.drawable.library_frankenstein_glow_light,
                glowDark = Res.drawable.library_frankenstein_glow_dark,
                art = CoverArt(Res.drawable.library_frankenstein_ring, left = 37.2f, top = 120.64f, diameter = 111.6f),
                cornerRadius = 11,
                titleSize = 23.25f,
                titleTop = 32.55f,
                authorTop = 64.2f,
            ),
    ),
}
