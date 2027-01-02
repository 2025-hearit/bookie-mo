package read.book.bookie.shared.presentation.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_demian_name
import bookie.shared.generated.resources.auth_demian_quote
import bookie.shared.generated.resources.auth_elizabeth_name
import bookie.shared.generated.resources.auth_elizabeth_quote
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieColors
import read.book.bookie.designsystem.foundation.BookieIllustration
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.designsystem.foundation.bookieTextStyles

@Composable
internal fun LoginArtwork(
    darkTheme: Boolean,
    background: Color,
    sky: Color,
    width: Dp,
    scale: Float,
) {
    Box(Modifier.fillMaxWidth().height(592.dp * scale), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to sky,
                        0.606f to if (darkTheme) Color(0xFF1F4569) else Color(0xFF26405E),
                        1f to background,
                    ),
                ),
        )
        // 인물과 말풍선은 430 dp 시안의 같은 좌표계로 배치해 화면 크기가 바뀌어도 겹치는 위치를 유지한다.
        Box(Modifier.width(width).height(592.dp * scale).clipToBounds()) {
            BookieTypography { brandFont ->
                val textStyles = bookieTextStyles()
                Text(
                    text = "BOOKIE",
                    modifier =
                        Modifier
                            .absoluteOffset((-10).dp * scale, 150.dp * scale)
                            .clearAndSetSemantics {},
                    color = Color.White.copy(alpha = 0.07f),
                    style =
                        textStyles.screenTitle.copy(
                            fontSize = (150 * scale).sp,
                            lineHeight = (135 * scale).sp,
                            letterSpacing = (-9 * scale).sp,
                        ),
                    softWrap = false,
                    maxLines = 1,
                )
                LoginIllustration(
                    BookieIllustration.Creature,
                    Modifier.artworkBounds(scale, -29.33f, 196f, 163.78f, 430f),
                )
                LoginIllustration(
                    BookieIllustration.Darcy,
                    Modifier.artworkBounds(scale, 256.7f, 176f, 132.38f, 440f),
                )
                LoginIllustration(
                    BookieIllustration.Demian,
                    Modifier.artworkBounds(scale, 144.28f, 196f, 128.89f, 440f),
                )
                LoginIllustration(
                    BookieIllustration.Elizabeth,
                    Modifier.artworkBounds(scale, 52f, 268f, 166f, 400f),
                )
                LoginIllustration(
                    BookieIllustration.Ishmael,
                    Modifier.artworkBounds(scale, 144.28f, 274f, 245.38f, 400f),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .absoluteOffset(y = 430.dp * scale)
                        .height(162.dp * scale)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    background.copy(alpha = 0f),
                                    background,
                                ),
                            ),
                        ),
                )
                Text(
                    text = "Bookie",
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .absoluteOffset(y = 78.dp * scale),
                    color = Color.White,
                    style =
                        textStyles.brandLogo.copy(
                            fontFamily = brandFont,
                            fontSize = (26 * scale).sp,
                            lineHeight = (32 * scale).sp,
                            letterSpacing = (-scale).sp,
                        ),
                )
            }
            CharacterQuoteBubble(
                name = Res.string.auth_elizabeth_name,
                quote = Res.string.auth_elizabeth_quote,
                avatarBackground = Color(0xFFF5CDB9),
                modifier = Modifier.artworkBounds(scale, 22f, 500f, 232.5f, 56f),
                scale = scale,
                avatar = {
                    LoginIllustration(
                        BookieIllustration.Elizabeth,
                        Modifier.artworkBounds(scale, -16.89f, 3.61f, 66f, 159.52f),
                    )
                },
            )
            CharacterQuoteBubble(
                name = Res.string.auth_demian_name,
                quote = Res.string.auth_demian_quote,
                avatarBackground = Color(0xFFBFD8CB),
                modifier = Modifier.artworkBounds(scale, 221.23f, 132f, 186.77f, 56f),
                scale = scale,
                avatar = {
                    LoginIllustration(
                        BookieIllustration.Demian,
                        Modifier.artworkBounds(scale, -11.97f, 2.27f, 56.45f, 192.75f),
                    )
                },
            )
        }
    }
}

@Composable
private fun CharacterQuoteBubble(
    name: StringResource,
    quote: StringResource,
    avatarBackground: Color,
    modifier: Modifier,
    scale: Float,
    avatar: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp * scale)
    val textStyles = bookieTextStyles()
    Row(
        modifier =
            modifier
                .dropShadow(
                    shape,
                    Shadow(
                        12.dp * scale,
                        Color.Black.copy(alpha = 0.25f),
                        offset = DpOffset(0.dp, 10.dp * scale),
                    ),
                ).background(Color.White, shape)
                .padding(horizontal = 9.dp * scale),
        horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp * scale).clip(CircleShape).background(avatarBackground)) {
            avatar()
        }
        Column {
            Text(
                text = stringResource(name),
                color = BookieColors.Light.text,
                style =
                    textStyles.caption.copy(
                        fontSize = (12 * scale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(quote),
                color = BookieColors.Light.text,
                style =
                    textStyles.supportingText.copy(
                        fontSize = (13 * scale).sp,
                        fontWeight = FontWeight.Medium,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoginIllustration(
    illustration: BookieIllustration,
    modifier: Modifier,
) {
    Image(
        painter = painterResource(illustration.resource),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.FillBounds,
    )
}

private fun Modifier.artworkBounds(
    scale: Float,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
): Modifier =
    absoluteOffset(x.dp * scale, y.dp * scale)
        // 원형 아바타보다 큰 원본을 배치하고, 보이는 범위는 부모의 clip으로 정한다.
        .wrapContentSize(Alignment.TopStart, unbounded = true)
        .requiredSize(width.dp * scale, height.dp * scale)
