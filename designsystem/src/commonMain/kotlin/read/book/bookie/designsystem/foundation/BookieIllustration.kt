package read.book.bookie.designsystem.foundation

import org.jetbrains.compose.resources.DrawableResource
import read.book.bookie.designsystem.generated.resources.Res
import read.book.bookie.designsystem.generated.resources.illustration_alice
import read.book.bookie.designsystem.generated.resources.illustration_anna
import read.book.bookie.designsystem.generated.resources.illustration_creature
import read.book.bookie.designsystem.generated.resources.illustration_darcy
import read.book.bookie.designsystem.generated.resources.illustration_demian
import read.book.bookie.designsystem.generated.resources.illustration_elizabeth
import read.book.bookie.designsystem.generated.resources.illustration_gatsby
import read.book.bookie.designsystem.generated.resources.illustration_gregor
import read.book.bookie.designsystem.generated.resources.illustration_hamlet
import read.book.bookie.designsystem.generated.resources.illustration_heathcliff
import read.book.bookie.designsystem.generated.resources.illustration_holden
import read.book.bookie.designsystem.generated.resources.illustration_holmes
import read.book.bookie.designsystem.generated.resources.illustration_ishmael
import read.book.bookie.designsystem.generated.resources.illustration_jane
import read.book.bookie.designsystem.generated.resources.illustration_juliet
import read.book.bookie.designsystem.generated.resources.illustration_kromer
import read.book.bookie.designsystem.generated.resources.illustration_prince
import read.book.bookie.designsystem.generated.resources.illustration_quixote
import read.book.bookie.designsystem.generated.resources.illustration_raskolnikov
import read.book.bookie.designsystem.generated.resources.illustration_santiago
import read.book.bookie.designsystem.generated.resources.illustration_sinclair
import read.book.bookie.designsystem.generated.resources.illustration_valjean

enum class BookieIllustration(
    val resource: DrawableResource,
) {
    Demian(Res.drawable.illustration_demian),
    Sinclair(Res.drawable.illustration_sinclair),
    Kromer(Res.drawable.illustration_kromer),
    Elizabeth(Res.drawable.illustration_elizabeth),
    Darcy(Res.drawable.illustration_darcy),
    Gregor(Res.drawable.illustration_gregor),
    Creature(Res.drawable.illustration_creature),
    Ishmael(Res.drawable.illustration_ishmael),
    Holmes(Res.drawable.illustration_holmes),
    JaneEyre(Res.drawable.illustration_jane),
    Alice(Res.drawable.illustration_alice),
    DonQuixote(Res.drawable.illustration_quixote),
    Raskolnikov(Res.drawable.illustration_raskolnikov),
    Hamlet(Res.drawable.illustration_hamlet),
    Anna(Res.drawable.illustration_anna),
    Gatsby(Res.drawable.illustration_gatsby),
    Holden(Res.drawable.illustration_holden),
    Heathcliff(Res.drawable.illustration_heathcliff),
    Juliet(Res.drawable.illustration_juliet),
    JeanValjean(Res.drawable.illustration_valjean),
    LittlePrince(Res.drawable.illustration_prince),
    Santiago(Res.drawable.illustration_santiago),
    ;

    companion object {
        const val EMPTY_STATE_SCALE = 0.65f
    }
}
