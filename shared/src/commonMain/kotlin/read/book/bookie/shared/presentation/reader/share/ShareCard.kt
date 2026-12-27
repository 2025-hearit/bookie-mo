package read.book.bookie.shared.presentation.reader.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_share_chapter
import bookie.shared.generated.resources.reader_share_prologue
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_medium
import read.book.bookie.designsystem.generated.resources.pretendard_regular
import read.book.bookie.designsystem.generated.resources.unbounded_bold
import read.book.bookie.shared.presentation.reader.ShareCardStyle
import read.book.bookie.shared.presentation.reader.ShareState
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

/** 카드 한 장의 색 */
internal data class ShareCardColors(
    val background: Color,
    val text: Color,
    val subText: Color,
    val accent: Color,
    /** 형광펜 스타일에서 문장 뒤에 칠하는 색. 없으면 칠하지 않는다. */
    val marker: Color? = null,
) {
    companion object {
        fun of(style: ShareCardStyle) =
            when (style) {
                ShareCardStyle.Night -> {
                    ShareCardColors(
                        background = Color(0xFF16181D),
                        text = Color(0xFFEFEBE3),
                        subText = Color(0xFF8A8F98),
                        accent = Color(0xFFE3B34C),
                    )
                }

                ShareCardStyle.Paper -> {
                    ShareCardColors(
                        background = Color(0xFFF1EBDF),
                        text = Color(0xFF1D1C1A),
                        subText = Color(0xFF7D766A),
                        accent = Color(0xFFC4472E),
                    )
                }

                ShareCardStyle.Marker -> {
                    ShareCardColors(
                        background = Color(0xFFFAFAF7),
                        text = Color(0xFF111111),
                        subText = Color(0xFF85868A),
                        accent = Color(0xFF111111),
                        marker = Color(0xFFF5C842).copy(alpha = 0.55f),
                    )
                }
            }
    }
}

/**
 * 공유용 문장 카드. 책갈피를 꽂아 둔 한 페이지처럼 보인다.
 *
 * 위: 장 번호와 책갈피 리본 / 가운데: 큰 따옴표와 문장 / 아래: 작품·작가와 bookie 로고
 */
@Composable
internal fun ShareCard(
    share: ShareState,
    modifier: Modifier = Modifier,
) {
    val colors = ShareCardColors.of(share.style)
    val display = FontFamily(Font(DesignSystemRes.font.unbounded_bold, FontWeight.Bold))
    val body =
        FontFamily(
            Font(DesignSystemRes.font.pretendard_regular, FontWeight.Normal),
            Font(DesignSystemRes.font.pretendard_medium, FontWeight.Medium),
            Font(DesignSystemRes.font.pretendard_bold, FontWeight.Bold),
        )

    Box(
        modifier
            .aspectRatio(4f / 5f)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.background),
    ) {
        Ribbon(
            color = colors.accent,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 26.dp)
                    .size(width = 18.dp, height = 46.dp),
        )

        Column(Modifier.padding(start = 26.dp, end = 26.dp, top = 24.dp, bottom = 22.dp)) {
            Text(
                when (val number = share.chapterNumber) {
                    null -> {
                        share.bookTitle
                    }

                    0 -> {
                        stringResource(Res.string.reader_share_prologue)
                    }

                    else -> {
                        stringResource(
                            Res.string.reader_share_chapter,
                            number.toString().padStart(2, '0'),
                        )
                    }
                }.uppercase(),
                color = colors.subText,
                fontFamily = display,
                fontSize = 9.sp,
                letterSpacing = 0.18.em,
            )

            Spacer(Modifier.height(14.dp))
            // 문장 영역은 남는 높이만 쓴다. 길면 말줄임으로 끝나고 아래 작품 정보는 늘 보인다.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    "“",
                    color = colors.accent,
                    fontFamily = display,
                    fontSize = 48.sp,
                    lineHeight = 48.sp,
                )
                Spacer(Modifier.height(2.dp))
                Sentence(share.text, colors, body)
            }
            Spacer(Modifier.height(14.dp))

            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.text.copy(alpha = 0.18f)))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "『${share.bookTitle}』",
                        color = colors.text,
                        fontFamily = body,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    share.author?.let {
                        Text(
                            it,
                            color = colors.subText,
                            fontFamily = body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                        )
                    }
                }
                Text(
                    "bookie",
                    color = colors.text,
                    fontFamily = display,
                    fontSize = 12.sp,
                    letterSpacing = (-0.02).em,
                )
                Spacer(Modifier.width(3.dp))
                Box(
                    Modifier
                        .padding(bottom = 3.dp)
                        .size(4.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(colors.accent),
                )
            }
        }
    }
}

/** 문장이 길수록 글자를 줄여 카드 안에 들어오게 한다. 형광펜 스타일이면 줄마다 뒤에 칠한다. */
@Composable
private fun Sentence(
    text: String,
    colors: ShareCardColors,
    family: FontFamily,
) {
    val size = sentenceSize(text.length)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        color = colors.text,
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        lineHeight = size * 1.5f,
        letterSpacing = (-0.01).em,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier =
            Modifier.drawBehind {
                val marker = colors.marker ?: return@drawBehind
                val result = layout ?: return@drawBehind
                for (line in 0 until result.lineCount) {
                    val top = result.getLineTop(line)
                    val bottom = result.getLineBottom(line)
                    val left = result.getLineLeft(line)
                    val right = result.getLineRight(line)
                    if (right <= left) continue
                    // 줄의 아래쪽 절반만 칠해 손으로 그은 형광펜처럼 보이게 한다.
                    val markTop = top + (bottom - top) * 0.45f
                    drawRect(
                        marker,
                        Offset(left - 2.dp.toPx(), markTop),
                        Size(right - left + 4.dp.toPx(), bottom - markTop - 3.dp.toPx()),
                    )
                }
            },
    )
}

private fun sentenceSize(length: Int): TextUnit =
    when {
        length <= 40 -> 21.sp
        length <= 90 -> 17.sp
        length <= 160 -> 14.sp
        else -> 12.sp
    }

/** 카드 위 끝에 걸린 책갈피 리본. 아래가 V 자로 파여 있다. */
@Composable
private fun Ribbon(
    color: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val notch = size.height * 0.22f
        val path =
            Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width / 2, size.height - notch)
                lineTo(0f, size.height)
                close()
            }
        drawPath(path, color)
    }
}
