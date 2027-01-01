package read.book.bookie.shared.presentation.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.library_book_title_and_author
import bookie.shared.generated.resources.library_no_conversation
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.shared.presentation.common.artBounds
import read.book.bookie.shared.presentation.common.artOffset

@Composable
internal fun LibraryBookCard(
    book: LibraryBook,
    darkTheme: Boolean,
    brandFont: FontFamily,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(book.title)
    val author = stringResource(book.author)
    val showAuthorBelowCover = LocalDensity.current.fontScale > 1f
    val titleSemantics =
        if (showAuthorBelowCover) {
            Modifier
        } else {
            val titleAndAuthor = stringResource(Res.string.library_book_title_and_author, title, author)
            Modifier.clearAndSetSemantics { text = AnnotatedString(titleAndAuthor) }
        }
    Column(modifier) {
        LibraryBookCover(book, darkTheme, brandFont)
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).then(titleSemantics),
                color = colors.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 18.sp,
                maxLines = if (showAuthorBelowCover) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
            book.progress?.let { progress ->
                val trackColor = if (darkTheme) Color(0xFF303844) else Color(0xFFE9ECF0)
                Box(
                    Modifier
                        .size(width = 56.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(trackColor)
                        .progressSemantics(progress),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(Color(0xFFF05A28), CircleShape),
                    )
                }
            }
        }
        if (showAuthorBelowCover) {
            Text(
                text = author,
                modifier = Modifier.padding(top = 2.dp),
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (book.portraits.isNotEmpty()) {
                LibraryPortraits(book.portraits)
            }
            Text(
                text = stringResource(book.conversationLabel ?: Res.string.library_no_conversation),
                color = if (book.conversationLabel == null) colors.outline else colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LibraryPortraits(portraits: List<LibraryPortrait>) {
    Box(Modifier.width((24 + 16 * (portraits.size - 1)).dp).height(24.dp)) {
        portraits.forEachIndexed { index, portrait ->
            Box(
                Modifier
                    .artBounds(1f, x = 16f * index, y = 0f, width = 24f, height = 24f)
                    .clip(CircleShape)
                    .background(portrait.background),
            ) {
                Image(
                    painter = painterResource(portrait.image),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier =
                        Modifier.artBounds(
                            1f,
                            portrait.left,
                            portrait.top,
                            portrait.width,
                            portrait.height,
                        ),
                )
            }
        }
    }
}

@Composable
private fun LibraryBookCover(
    book: LibraryBook,
    darkTheme: Boolean,
    brandFont: FontFamily,
) {
    val cover = book.cover
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(186f / 232f).clearAndSetSemantics {}) {
        val scale = maxWidth.value / 186f
        val shape = RoundedCornerShape(cover.cornerRadius.dp * scale)
        Image(
            painter = painterResource(if (darkTheme) cover.glowDark else cover.glowLight),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.artBounds(scale, x = -20f, y = 20f, width = 220f, height = 240f),
        )
        Box(
            Modifier
                .fillMaxSize()
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 28.dp * scale,
                        color = Color.Black.copy(alpha = if (darkTheme) 0.4f else 0.22f),
                        offset = DpOffset(0.dp, 12.dp * scale),
                    ),
                ).clip(shape)
                .background(
                    Brush.verticalGradient(
                        0f to cover.top,
                        0.55f to cover.middle,
                        1f to cover.bottom,
                    ),
                ),
        ) {
            val art = cover.art
            if (art != null) {
                Image(
                    painter = painterResource(art.image),
                    contentDescription = null,
                    modifier =
                        Modifier.artBounds(
                            scale,
                            art.left,
                            art.top,
                            art.diameter,
                            art.diameter,
                        ),
                )
            } else {
                repeat(4) { index ->
                    Box(
                        Modifier
                            .artBounds(
                                scale,
                                x = 26.04f + 35.34f * index,
                                y = 134.56f + 9.28f * index,
                                width = 22.32f,
                                height = 92.8f,
                            ).background(cover.ink, RoundedCornerShape(3.72.dp * scale)),
                    )
                }
            }
            // 표지의 글자와 장식은 같은 비율로 그린다. 읽기용 제목과 작가는 카드에서 글자 크기 설정을 따른다.
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
                Text(
                    text = book.englishTitle,
                    modifier = Modifier.artOffset(scale, x = 15.5f, y = 17.05f),
                    color = cover.ink.copy(alpha = 0.85f),
                    fontFamily = brandFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.3.sp * scale,
                    lineHeight = 10.695.sp * scale,
                    letterSpacing = 0.186.sp * scale,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(book.title),
                    modifier = Modifier.artOffset(scale, x = 15.5f, y = cover.titleTop),
                    color = cover.ink,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = cover.titleSize.sp * scale,
                    lineHeight = (cover.titleSize * 1.18f).sp * scale,
                    letterSpacing = (-cover.titleSize * 0.04f).sp * scale,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(book.author),
                    modifier = Modifier.artOffset(scale, x = 15.5f, y = cover.authorTop),
                    color = cover.ink.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.075.sp * scale,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(116.dp * scale)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.1f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Preview(name = "Library Book Card Light", widthDp = 234, uiMode = 16)
@Preview(name = "Library Book Card Dark", widthDp = 234, uiMode = 32)
@Composable
private fun LibraryBookCardPreview() {
    LibraryComponentPreview(Modifier.padding(24.dp)) { darkTheme, brandFont ->
        LibraryBookCard(LibraryBook.Demian, darkTheme, brandFont)
    }
}

@Preview(name = "Library Book Card Without Progress", widthDp = 180, uiMode = 16)
@Composable
private fun LibraryBookCardWithoutProgressPreview() {
    LibraryComponentPreview(Modifier.padding(16.dp)) { darkTheme, brandFont ->
        LibraryBookCard(LibraryBook.Frankenstein, darkTheme, brandFont)
    }
}

@Preview(name = "Library Book Card Large Text", widthDp = 179, fontScale = 2f, uiMode = 16)
@Composable
private fun LibraryBookCardLargeTextPreview() {
    LibraryComponentPreview(Modifier.padding(24.dp)) { darkTheme, brandFont ->
        LibraryBookCard(LibraryBook.Pride, darkTheme, brandFont)
    }
}

@Preview(name = "Library Book Cover Light", widthDp = 234, uiMode = 16)
@Preview(name = "Library Book Cover Dark", widthDp = 234, uiMode = 32)
@Composable
private fun LibraryBookCoverPreview() {
    LibraryComponentPreview(Modifier.padding(24.dp)) { darkTheme, brandFont ->
        LibraryBookCover(LibraryBook.Metamorphosis, darkTheme, brandFont)
    }
}

@Preview(name = "Library Conversation Portraits Light", uiMode = 16)
@Preview(name = "Library Conversation Portraits Dark", uiMode = 32)
@Composable
private fun LibraryPortraitsPreview() {
    LibraryComponentPreview(Modifier.padding(12.dp)) { _, _ ->
        LibraryPortraits(LibraryBook.Demian.portraits)
    }
}
