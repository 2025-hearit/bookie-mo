package read.book.bookie.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieIllustration
import read.book.bookie.designsystem.foundation.bookieTextStyles

enum class BookieBookCoverStyle(
    internal val color: Color,
    internal val character: BookieIllustration,
    internal val figureWidth: Int,
    internal val figureStart: Int,
) {
    Demian(BookieAccentColors.Green, BookieIllustration.Demian, 47, 67),
    PrideAndPrejudice(BookieAccentColors.Orange, BookieIllustration.Elizabeth, 67, 48),
    Metamorphosis(BookieAccentColors.Yellow, BookieIllustration.Gregor, 78, 38),
    MobyDick(BookieAccentColors.Blue, BookieIllustration.Ishmael, 99, 19),
}

@Composable
fun BookieBookCover(
    cover: BookieBookCoverStyle,
    title: String,
    author: String,
    watermark: String,
    modifier: Modifier = Modifier,
) {
    val text = bookieTextStyles()
    Box(modifier.size(110.dp, 154.dp).clip(RoundedCornerShape(6.dp)).background(cover.color)) {
        Text(
            watermark,
            Modifier.offset(x = (-6).dp, y = (-6).dp).clearAndSetSemantics {},
            color = Color.White.copy(alpha = 0.16f),
            style = text.brandLogo.copy(fontSize = 64.sp),
            maxLines = 1,
        )
        Image(
            painterResource(cover.character.resource),
            null,
            Modifier
                .offset(x = cover.figureStart.dp, y = 18.dp)
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(cover.figureWidth.dp, 162.dp),
            contentScale = ContentScale.FillBounds,
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.62f),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxHeight()
                .width(4.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.12f),
                        ),
                    ),
                ),
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 10.dp),
        ) {
            Text(
                title,
                color = Color.White,
                style = text.headerTitle.copy(fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                author,
                color = Color.White.copy(alpha = 0.88f),
                style = text.caption.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
