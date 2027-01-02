package read.book.bookie.shared.presentation.reader.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_share_chapter
import bookie.shared.generated.resources.reader_share_prologue
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_extra_bold
import read.book.bookie.designsystem.generated.resources.pretendard_regular
import read.book.bookie.designsystem.generated.resources.unbounded_bold
import read.book.bookie.shared.presentation.reader.ShareCardStyle
import read.book.bookie.shared.presentation.reader.ShareCardTone
import read.book.bookie.shared.presentation.reader.ShareState

// Figma 「세계문학」 17~20 화면 기준. 카드 이미지는 라이트·다크와 상관없이 같고, 책마다 다른 색은 ShareCardTheme 에 있다.
private val Cream = Color(0xFFFFF6EC)
private val MarkerInk = Color(0xFFFFFBF5)
private val PaperInk = Color(0xFF1D2128)
private val PaperBottom = Color(0xFFF6F7F9)

internal val CARD_WIDTH = 296.dp
internal val CARD_HEIGHT = 426.dp
private val CardShape = RoundedCornerShape(18.dp)
private val CardShadow = Shadow(44.dp, color = Color.Black.copy(alpha = 0.38f), offset = DpOffset(0.dp, 20.dp))

/** 내보내는 이미지의 너비. 카드도 스토리도 기기 화면과 상관없이 이 크기로 만든다. */
private const val EXPORT_WIDTH_PX = 1080
private const val STORY_WIDTH_DP = 430f

internal val CardExportSize = IntSize(EXPORT_WIDTH_PX, (EXPORT_WIDTH_PX * (CARD_HEIGHT / CARD_WIDTH)).toInt())

/** 인스타그램 스토리 크기 (9:16) */
internal val StoryExportSize = IntSize(EXPORT_WIDTH_PX, 1920)

/** 공유용 문장 카드. 디자인 크기(296×426)를 [width] 에 맞춰 통째로 늘리거나 줄인다. */
@Composable
internal fun ShareCard(
    share: ShareState,
    modifier: Modifier = Modifier,
    width: Dp = CARD_WIDTH,
) {
    // 받는 사람이 보는 이미지라서 기기의 글자 크기 설정은 따르지 않는다.
    val density = Density(LocalDensity.current.density * (width / CARD_WIDTH), fontScale = 1f)
    CompositionLocalProvider(LocalDensity provides density) {
        Box(modifier.size(CARD_WIDTH, CARD_HEIGHT).clip(CardShape)) {
            when (share.style) {
                ShareCardStyle.Night -> NightCard(share)
                ShareCardStyle.Marker -> MarkerCard(share)
                ShareCardStyle.Woodcut -> WoodcutCard(share)
            }
        }
    }
}

/** 카드가 떠 있는 것처럼 보이는 그림자. 이미지에는 넣지 않으므로 카드 바깥에서 그린다. */
internal fun Modifier.shareCardShadow(): Modifier = dropShadow(CardShape, CardShadow)

/** 스토리에 올릴 이미지. 책 표지 색(판화는 물결무늬) 배경 가운데에 카드를 놓는다. */
@Composable
internal fun ShareStory(
    share: ShareState,
    modifier: Modifier = Modifier,
) {
    val theme = ShareCardTheme.of(share.bookId)
    CompositionLocalProvider(LocalDensity provides Density(EXPORT_WIDTH_PX / STORY_WIDTH_DP, fontScale = 1f)) {
        Box(
            modifier.fillMaxSize().background(Brush.verticalGradient(0f to theme.light, 0.55f to theme.base, 1f to theme.storyBottom)),
            contentAlignment = Alignment.Center,
        ) {
            if (share.style == ShareCardStyle.Woodcut) {
                WoodcutStoryBackground(share.bookTitle, theme, share.tone)
            } else {
                Watermark(share.bookTitle, size = 190, x = (-10).dp, y = 33.dp)
            }
            ShareCard(share, Modifier.shareCardShadow())
        }
    }
}

/** 밤: 표지 색 배경에 인물, 아래쪽 어두운 곳에 문장 */
@Composable
private fun NightCard(share: ShareState) {
    val theme = ShareCardTheme.of(share.bookId)
    val fonts = cardFonts()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to theme.light, 0.78f to theme.nightBottom))) {
        Watermark(share.bookTitle, size = 176, x = (-10).dp, y = 52.dp)
        Character(share.character, centerX = 161.9.dp, y = 44.dp, height = 757.6.dp)

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(min = 250.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(theme.nightScrim.copy(alpha = 0f), theme.nightScrim),
                        endY = with(LocalDensity.current) { 145.dp.toPx() },
                    ),
                ).padding(start = 22.dp, end = 22.dp, top = 60.dp, bottom = 26.5.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            val fitted =
                rememberFittedText(
                    share.sentences,
                    fonts,
                    maxSize = 27,
                    fit = TextFit(min = 18, maxHeight = 110f, maxLines = 4),
                    maxWidth = 252f,
                    lineHeight = 36f / 27f,
                    letterSpacing = -1f / 27f,
                )
            Text(
                fitted.lines.joinToString("\n"),
                color = Cream,
                fontFamily = fonts,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fitted.size.sp,
                lineHeight = (fitted.size * 36f / 27f).sp,
                letterSpacing = (-1f / 27f).em,
                softWrap = false,
            )
            Spacer(Modifier.height(24.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Cream.copy(alpha = 0.25f)))
            Spacer(Modifier.height(12.5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardText("『${share.bookTitle}』", Cream, fonts, 13, FontWeight.Bold, Modifier.weight(1f))
                CardText(sourceOf(share), Cream.copy(alpha = 0.8f), fonts, 12)
            }
        }
        Brand(Cream)
    }
}

/** 형광펜: 흰 종이에 줄마다 표지 색을 칠한 문장, 오른쪽 아래에 인물 */
@Composable
private fun MarkerCard(share: ShareState) {
    val theme = ShareCardTheme.of(share.bookId)
    val fonts = cardFonts()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White, PaperBottom)))) {
        Character(share.character, centerX = 198.2.dp, y = 204.dp, height = 549.dp)

        val fitted =
            rememberFittedText(
                share.sentences,
                fonts,
                maxSize = 34,
                // 인물 얼굴(위에서 212dp)을 가리지 않는 크기로 맞춘다.
                fit = TextFit(min = 18, maxHeight = 150f, maxLines = 4),
                maxWidth = 242f,
                lineHeight = 50f / 34f,
                letterSpacing = -1.5f / 34f,
            )
        val scale = fitted.size / 34f
        Column(
            Modifier.padding(start = 20.dp, top = 62.dp),
            verticalArrangement = Arrangement.spacedBy((3 * scale).dp),
        ) {
            fitted.lines.forEach { line ->
                Text(
                    line,
                    color = MarkerInk,
                    fontFamily = fonts,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fitted.size.sp,
                    lineHeight = (47 * scale).sp,
                    letterSpacing = (-1.5f / 34f).em,
                    softWrap = false,
                    modifier = Modifier.background(theme.light, RoundedCornerShape((5 * scale).dp)).padding(horizontal = 7.dp),
                )
            }
        }

        Brand(PaperInk)
        BookInfo(share, PaperInk, fonts)
    }
}

/** 판화: 한 가지 잉크로 찍은 것처럼 줄 아래에 문장, 오른쪽 아래에 인물 */
@Composable
private fun WoodcutCard(share: ShareState) {
    val colors = ShareCardTheme.of(share.bookId).woodcut(share.tone)
    val fonts = cardFonts()
    Box(Modifier.fillMaxSize().background(colors.background)) {
        WoodcutCharacter(share.character, colors, right = 308.dp, y = 186.dp, height = 254.5.dp)

        Brand(colors.ink)
        BookInfo(share, colors.ink, fonts)
        Box(Modifier.offset(22.dp, 58.dp).size(252.dp, 1.dp).background(colors.ink.copy(alpha = 0.9f)))

        val fitted =
            rememberFittedText(
                share.sentences,
                fonts,
                maxSize = 29,
                // 인물 얼굴(위에서 200dp)을 가리지 않는 크기로 맞춘다.
                fit = TextFit(min = 18, maxHeight = 120f, maxLines = 4),
                maxWidth = 252f,
                lineHeight = 39f / 29f,
                letterSpacing = -0.9f / 29f,
            )
        Text(
            fitted.lines.joinToString("\n"),
            color = colors.ink,
            fontFamily = fonts,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fitted.size.sp,
            lineHeight = (fitted.size * 39f / 29f).sp,
            letterSpacing = (-0.9f / 29f).em,
            softWrap = false,
            modifier = Modifier.padding(start = 22.dp, top = 76.dp),
        )
    }
}

/** 카드 오른쪽 위의 책 제목과 작가 · 장 */
@Composable
private fun BoxScope.BookInfo(
    share: ShareState,
    color: Color,
    fonts: FontFamily,
) {
    Column(Modifier.align(Alignment.TopEnd).padding(end = 21.dp, top = 16.dp), horizontalAlignment = Alignment.End) {
        CardText("『${share.bookTitle}』", color, fonts, 12, FontWeight.Bold)
        CardText(sourceOf(share), color.copy(alpha = 0.65f), fonts, 11)
    }
}

/** 스타일 고르기에 쓰는 작은 카드 (56×76) */
@Composable
internal fun ShareCardThumbnail(
    bookId: String,
    character: ShareCharacter?,
    style: ShareCardStyle,
    modifier: Modifier = Modifier,
) {
    val theme = ShareCardTheme.of(bookId)
    Box(modifier.size(56.dp, 76.dp).clip(RoundedCornerShape(9.dp))) {
        when (style) {
            ShareCardStyle.Night -> {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.light, theme.nightBottom))))
                Character(character, centerX = 28.7.dp, y = 12.dp, height = 130.dp)
            }
            ShareCardStyle.Marker -> {
                Box(Modifier.fillMaxSize().background(Color.White))
                Box(Modifier.offset(7.dp, 9.dp).size(36.dp, 8.dp).background(theme.light, RoundedCornerShape(2.dp)))
                Box(Modifier.offset(7.dp, 20.dp).size(26.dp, 8.dp).background(theme.light, RoundedCornerShape(2.dp)))
                Character(character, centerX = 36.dp, y = 28.dp, height = 86.dp)
            }
            ShareCardStyle.Woodcut -> {
                val colors = theme.woodcut(ShareCardTone.Paper)
                Box(Modifier.fillMaxSize().background(colors.background))
                Box(Modifier.offset(7.dp, 10.dp).size(30.dp, 4.dp).background(colors.ink))
                Box(Modifier.offset(7.dp, 18.dp).size(20.dp, 4.dp).background(colors.ink))
                WoodcutCharacter(character, colors, right = 58.dp, y = 30.dp, height = 52.dp)
            }
        }
    }
}

/** 카드에 넣을 인물. 없으면 그리지 않는다. 그림마다 폭이 달라서 키를 맞추고 [centerX] 를 가운데로 놓는다. */
@Composable
private fun BoxScope.Character(
    character: ShareCharacter?,
    centerX: Dp,
    y: Dp,
    height: Dp,
) {
    val painter = painterResource((character ?: return).illustration.resource)
    val size = painter.intrinsicSize
    val width = height * (size.width / size.height)
    Image(
        painter,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        // 카드보다 길어서 아래가 잘린다.
        modifier =
            Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(centerX - width / 2, y)
                .size(width, height),
    )
}

/** 배경에 크게 깔리는 책 제목 */
@Composable
private fun BoxScope.Watermark(
    title: String,
    size: Int,
    x: Dp,
    y: Dp,
) {
    Text(
        title,
        color = Color.White.copy(alpha = 0.1f),
        fontFamily = cardFonts(),
        fontWeight = FontWeight.ExtraBold,
        fontSize = size.sp,
        lineHeight = (size * 0.9f).sp,
        letterSpacing = (-0.06).em,
        softWrap = false,
        maxLines = 1,
        modifier = Modifier.matchParentSize().wrapContentSize(Alignment.TopStart, unbounded = true).offset(x, y),
    )
}

@Composable
private fun Brand(color: Color) {
    Text(
        "Bookie",
        color = color,
        fontFamily = FontFamily(Font(DesignSystemRes.font.unbounded_bold, FontWeight.Bold)),
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.6).sp,
        modifier = Modifier.padding(start = 22.dp, top = 19.5.dp),
    )
}

@Composable
private fun CardText(
    text: String,
    color: Color,
    fonts: FontFamily,
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        color = color,
        fontFamily = fonts,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (size + 4).sp,
        letterSpacing = 0.sp,
        textAlign = TextAlign.Start,
        maxLines = 1,
        modifier = modifier,
    )
}

/** 예) 헤르만 헤세 · 1장 */
@Composable
private fun sourceOf(share: ShareState): String {
    val chapter =
        when (val number = share.chapterNumber) {
            null -> null
            0 -> stringResource(Res.string.reader_share_prologue)
            else -> stringResource(Res.string.reader_share_chapter, number.toString())
        }
    return listOfNotNull(share.author, chapter).joinToString(" · ")
}

@Composable
private fun rememberFittedText(
    sentences: List<String>,
    fonts: FontFamily,
    maxSize: Int,
    fit: TextFit,
    maxWidth: Float,
    lineHeight: Float,
    letterSpacing: Float,
): FittedText {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(sentences, fonts, measurer) {
        val style = TextStyle(fontFamily = fonts, fontWeight = FontWeight.ExtraBold, fontSize = 100.sp, letterSpacing = letterSpacing.em)
        val widths = mutableMapOf<String, Float>()
        fitSentences(sentences, maxSize, fit, maxWidth, lineHeight) { part ->
            widths.getOrPut(part) {
                // 밀도를 고정해 미리보기와 내보내는 이미지의 줄바꿈이 똑같게 한다.
                measurer.measure(part, style, softWrap = false, maxLines = 1, density = Density(1f)).size.width / 100f
            }
        }
    }
}

@Composable
internal fun cardFonts() =
    FontFamily(
        Font(DesignSystemRes.font.pretendard_regular, FontWeight.Normal),
        Font(DesignSystemRes.font.pretendard_bold, FontWeight.Bold),
        Font(DesignSystemRes.font.pretendard_extra_bold, FontWeight.ExtraBold),
    )
