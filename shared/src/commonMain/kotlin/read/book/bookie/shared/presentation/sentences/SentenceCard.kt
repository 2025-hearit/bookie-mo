package read.book.bookie.shared.presentation.sentences

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.sentences_author_memo
import bookie.shared.generated.resources.sentences_pride_conversation
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.generated.resources.pretendard_semi_bold
import read.book.bookie.shared.presentation.common.artBounds
import read.book.bookie.shared.presentation.common.artOffset
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

@Composable
internal fun SentenceCard(
    sentence: SavedSentence,
    darkTheme: Boolean,
    brandFont: FontFamily,
) {
    val shape = RoundedCornerShape(sentence.cornerRadius.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .dropShadow(
                shape,
                Shadow(
                    24.dp,
                    color = Color.Black.copy(alpha = if (darkTheme) 0.3f else 0.15f),
                    offset = DpOffset(0.dp, 8.dp),
                ),
            ).clip(shape)
            .drawWithCache {
                val direction = Offset(size.height, size.width)
                val length = (size.width * size.width + size.height * size.height).coerceAtLeast(1f)
                val gradientEnd = direction * (2f * size.width * size.height / length)
                val gradient =
                    Brush.linearGradient(
                        0f to sentence.gradientStart,
                        3f / 7f to sentence.book.cover.middle,
                        5f / 7f to sentence.gradientEnd,
                        start = Offset.Zero,
                        end = gradientEnd,
                    )
                onDrawBehind { drawRect(gradient) }
            },
    ) {
        val glow = sentence.glow
        val referenceWidth = if (sentence.fullWidth) 390f else 189f
        val glowScale = maxWidth.value / referenceWidth
        Box(Modifier.matchParentSize()) {
            Image(
                painter = painterResource(if (darkTheme) glow.dark else glow.light),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier =
                    Modifier.artBounds(
                        glowScale,
                        glow.left,
                        glow.top,
                        glow.width,
                        glow.height,
                    ),
            )
        }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = sentence.cardHeight.dp)
                    .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(sentence.quote),
                modifier = Modifier.padding(bottom = 16.dp),
                color = sentence.book.cover.ink,
                fontSize = sentence.quoteSize.sp,
                fontFamily = FontFamily(Font(DesignSystemRes.font.pretendard_semi_bold, FontWeight.SemiBold)),
                fontWeight = FontWeight.SemiBold,
                lineHeight = (sentence.quoteSize * 1.45f).sp,
                letterSpacing = (-sentence.quoteSize * 0.02f).sp,
            )
            SentenceCardFooter(sentence, brandFont)
        }
    }
}

@Composable
private fun SentenceCardFooter(
    sentence: SavedSentence,
    brandFont: FontFamily,
) {
    val title = stringResource(sentence.book.title)
    val author = stringResource(sentence.book.author)
    val source =
        when {
            sentence.memoCount > 0 -> {
                stringResource(
                    Res.string.sentences_author_memo,
                    author,
                    sentence.memoCount,
                )
            }

            sentence.fromConversation -> {
                stringResource(Res.string.sentences_pride_conversation)
            }

            else -> {
                author
            }
        }
    val ink = sentence.book.cover.ink
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SentenceCover(sentence, brandFont, title)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
            )
            Text(
                text = source,
                color = ink.copy(alpha = 0.75f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp,
            )
        }
    }
}

@Composable
private fun SentenceCover(
    sentence: SavedSentence,
    brandFont: FontFamily,
    title: String,
) {
    val cover = sentence.book.cover
    Box(
        Modifier
            .size(width = 28.dp, height = 40.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
                Brush.verticalGradient(
                    0f to cover.top,
                    0.55f to cover.middle,
                    1f to cover.bottom,
                ),
            ).clearAndSetSemantics {},
    ) {
        val art = sentence.coverArt
        if (art != null) {
            Image(
                painter = painterResource(art.image),
                contentDescription = null,
                modifier = Modifier.artBounds(1f, art.left, art.top, art.diameter, art.diameter),
            )
        } else {
            repeat(4) { index ->
                Box(
                    Modifier
                        .artBounds(
                            1f,
                            x = 3.92f + 5.32f * index,
                            y = 23.2f + 1.6f * index,
                            width = 3.36f,
                            height = 16f,
                        ).background(cover.ink, RoundedCornerShape(0.56.dp)),
                )
            }
        }
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            Text(
                text = sentence.book.englishTitle,
                modifier = Modifier.artOffset(1f, x = 2.33f, y = 2.57f),
                color = cover.ink.copy(alpha = 0.85f),
                fontFamily = brandFont,
                fontSize = 1.4.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 1.61.sp,
                letterSpacing = 0.028.sp,
                maxLines = 1,
                softWrap = false,
            )
            val titleSize =
                if (sentence == SavedSentence.Pride || sentence == SavedSentence.Frankenstein) 3.5f else 4.2f
            Text(
                text = title,
                modifier =
                    Modifier.artOffset(
                        1f,
                        x = 2.33f,
                        y = if (sentence == SavedSentence.Demian) 4.9f else 6.3f,
                    ),
                color = cover.ink,
                fontSize = titleSize.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = (titleSize * 1.18f).sp,
                letterSpacing = (-titleSize * 0.04f).sp,
                maxLines = 1,
                softWrap = false,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(20.dp)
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

@Preview(name = "Sentence Card Light", widthDp = 430, uiMode = 16)
@Preview(name = "Sentence Card Dark", widthDp = 430, uiMode = 32)
@Composable
private fun SentenceCardPreview() {
    SentencesComponentPreview(Modifier.padding(20.dp)) { darkTheme, brandFont ->
        SentenceCard(SavedSentence.Demian, darkTheme, brandFont)
    }
}

@Preview(name = "Sentence Card Compact", widthDp = 229, uiMode = 16)
@Composable
private fun SentenceCardCompactPreview() {
    SentencesComponentPreview(Modifier.padding(20.dp)) { darkTheme, brandFont ->
        SentenceCard(SavedSentence.Pride, darkTheme, brandFont)
    }
}

@Preview(name = "Sentence Cover and Source", widthDp = 200, uiMode = 32)
@Composable
private fun SentenceCardFooterPreview() {
    SentencesComponentPreview(
        Modifier.background(SavedSentence.Metamorphosis.gradientEnd).padding(20.dp),
    ) { _, brandFont ->
        SentenceCardFooter(SavedSentence.Metamorphosis, brandFont)
    }
}

@Preview(name = "Sentence Mini Covers", uiMode = 16)
@Composable
private fun SentenceCoverPreview() {
    SentencesComponentPreview(Modifier.padding(12.dp)) { _, brandFont ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (sentence in SavedSentence.entries) {
                SentenceCover(sentence, brandFont, title = stringResource(sentence.book.title))
            }
        }
    }
}
