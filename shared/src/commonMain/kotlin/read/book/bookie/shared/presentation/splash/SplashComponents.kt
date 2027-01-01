package read.book.bookie.shared.presentation.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.splash_body
import bookie.shared.generated.resources.splash_brand
import bookie.shared.generated.resources.splash_browse_as_guest
import bookie.shared.generated.resources.splash_confirm
import bookie.shared.generated.resources.splash_cool_glow_dark
import bookie.shared.generated.resources.splash_cool_glow_light
import bookie.shared.generated.resources.splash_demian_author
import bookie.shared.generated.resources.splash_demian_avatar
import bookie.shared.generated.resources.splash_demian_ellipse
import bookie.shared.generated.resources.splash_demian_quote
import bookie.shared.generated.resources.splash_demian_title
import bookie.shared.generated.resources.splash_elizabeth_avatar
import bookie.shared.generated.resources.splash_elizabeth_name
import bookie.shared.generated.resources.splash_elizabeth_quote
import bookie.shared.generated.resources.splash_intro_description
import bookie.shared.generated.resources.splash_intro_title
import bookie.shared.generated.resources.splash_pride_author
import bookie.shared.generated.resources.splash_pride_ellipse
import bookie.shared.generated.resources.splash_pride_title
import bookie.shared.generated.resources.splash_sign_in
import bookie.shared.generated.resources.splash_signing_in
import bookie.shared.generated.resources.splash_start_conversation
import bookie.shared.generated.resources.splash_warm_glow_dark
import bookie.shared.generated.resources.splash_warm_glow_light
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.presentation.common.artBounds
import read.book.bookie.shared.presentation.common.artOffset

private val CoverText = Color(0xFFFFF6EC)
private val QuoteText = Color(0xFF242B35)

@Composable
internal fun splashBodyFont(): FontFamily =
    FontFamily(
        Font(Res.font.splash_body, FontWeight.Normal),
        Font(Res.font.splash_body, FontWeight.Medium),
        Font(Res.font.splash_body, FontWeight.Bold),
        Font(Res.font.splash_body, FontWeight.ExtraBold),
    )

@Composable
internal fun splashBrandFont(): FontFamily = FontFamily(Font(Res.font.splash_brand, FontWeight.Bold))

@Composable
internal fun SplashLogo(
    scale: Float,
    brandFont: FontFamily,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.heightIn(min = 40.dp * scale),
        horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(34.dp * scale).background(colors.primary, RoundedCornerShape(8.dp * scale)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "B",
                modifier = Modifier.clearAndSetSemantics { },
                color = colors.onPrimary,
                fontFamily = brandFont,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp * scale,
                lineHeight = 19.sp * scale,
            )
        }
        Text(
            text = "Bookie",
            color = colors.onBackground,
            fontFamily = brandFont,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp * scale,
            lineHeight = 24.sp * scale,
            letterSpacing = (-0.96).sp * scale,
        )
    }
}

@Composable
internal fun SplashIntroduction(
    scale: Float,
    bodyFont: FontFamily,
) {
    val colors = MaterialTheme.colorScheme

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(Res.string.splash_intro_title),
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
            color = colors.onBackground,
            fontFamily = bodyFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 31.sp * scale,
            lineHeight = 41.85.sp * scale,
            letterSpacing = (-0.93).sp * scale,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp * scale))
        Text(
            text = stringResource(Res.string.splash_intro_description),
            modifier = Modifier.padding(horizontal = 20.dp),
            color = colors.onSurfaceVariant,
            fontFamily = bodyFont,
            fontSize = 15.sp * scale,
            lineHeight = 24.sp * scale,
            letterSpacing = 0.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun SplashActions(
    scale: Float,
    darkTheme: Boolean,
    bodyFont: FontFamily,
    onStartConversation: () -> Unit,
    onSignIn: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp * scale),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val shape = RoundedCornerShape(10.dp * scale)
        Button(
            onClick = onStartConversation,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = (58.dp * scale).coerceAtLeast(48.dp))
                    .dropShadow(
                        shape,
                        Shadow(
                            radius = 12.dp * scale,
                            color = Color.Black.copy(alpha = if (darkTheme) 0.30f else 0.12f),
                            offset = DpOffset(0.dp, 8.dp * scale),
                        ),
                    ),
            shape = shape,
        ) {
            Text(
                text = stringResource(Res.string.splash_start_conversation),
                fontFamily = bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp * scale,
            )
        }
        Spacer(Modifier.height(2.dp * scale))
        TextButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                text = stringResource(Res.string.splash_sign_in),
                color = colors.onSurfaceVariant,
                fontFamily = bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp * scale,
                letterSpacing = 0.sp,
            )
        }
    }
}

/** 피그마 「02 로그인 안내」 의 버튼. Apple 로그인을 할 수 있는 기기에서 쓴다. */
@Composable
internal fun AppleSplashActions(
    scale: Float,
    bodyFont: FontFamily,
    isSigningIn: Boolean,
    onSignInWithApple: () -> Unit,
    onBrowse: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp * scale),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppleSignInButton(
            enabled = !isSigningIn,
            onClick = onSignInWithApple,
            modifier = Modifier.fillMaxWidth().height(50.dp),
        )
        Spacer(Modifier.height(8.dp * scale))
        TextButton(onClick = onBrowse, enabled = !isSigningIn, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                text = stringResource(if (isSigningIn) Res.string.splash_signing_in else Res.string.splash_browse_as_guest),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                letterSpacing = 0.sp,
            )
        }
    }
}

@Composable
internal fun NoticeDialog(
    text: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.splash_confirm)) }
        },
    )
}

@Composable
internal fun SplashArtwork(
    scale: Float,
    darkTheme: Boolean,
    bodyFont: FontFamily,
    brandFont: FontFamily,
) {
    // The book covers and quotes form a decorative illustration with fixed proportions.
    CompositionLocalProvider(
        LocalDensity provides Density(LocalDensity.current.density),
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        val coverShadow = if (darkTheme) 0.4f else 0.22f
        Box(Modifier.size(430.dp * scale, 396.dp * scale).clearAndSetSemantics { }) {
            ArtworkImage(
                if (darkTheme) Res.drawable.splash_warm_glow_dark else Res.drawable.splash_warm_glow_light,
                Modifier.artBounds(scale, x = -50f, y = -52f, width = 380f, height = 400f),
            )
            ArtworkImage(
                if (darkTheme) Res.drawable.splash_cool_glow_dark else Res.drawable.splash_cool_glow_light,
                Modifier.artBounds(scale, x = 140f, y = -2f, width = 350f, height = 380f),
            )
            BookCover(
                modifier = Modifier.artBounds(scale, x = 81.09f, y = 69.56f, width = 150f, height = 220f).rotate(-6f),
                cornerRadius = 9f,
                background = Brush.verticalGradient(0f to Color(0xFF23694D), 0.55f to Color(0xFF1F5E45), 1f to Color(0xFF1B513B)),
                shadow = artworkShadow(scale, radius = 13f, y = 11f, alpha = coverShadow),
                scale = scale,
            ) {
                ArtworkImage(Res.drawable.splash_demian_ellipse, Modifier.artBounds(scale, 27f, 118.8f, 96f, 96f))
                ArtworkText(
                    "DEMIAN",
                    Modifier.artOffset(scale, 12.5f, 13.75f),
                    brandFont,
                    FontWeight.Bold,
                    7.5f * scale,
                    CoverText.copy(alpha = 0.85f),
                )
                ArtworkText(
                    stringResource(Res.string.splash_demian_title),
                    Modifier.artOffset(scale, 12.5f, 26.25f),
                    bodyFont,
                    FontWeight.ExtraBold,
                    22.5f * scale,
                    CoverText,
                )
                ArtworkText(
                    stringResource(Res.string.splash_demian_author),
                    Modifier.artOffset(scale, 12.5f, 57f),
                    bodyFont,
                    FontWeight.Medium,
                    8.125f * scale,
                    CoverText.copy(alpha = 0.8f),
                )
            }
            BookCover(
                modifier = Modifier.artBounds(scale, x = 198.92f, y = 113.76f, width = 140f, height = 206f).rotate(7f),
                cornerRadius = 8f,
                background = Brush.verticalGradient(0f to Color(0xFFFF652D), 0.55f to Color(0xFFF05A28), 1f to Color(0xFFCE4D22)),
                shadow = artworkShadow(scale, radius = 12.5f, y = 10f, alpha = coverShadow),
                scale = scale,
            ) {
                ArtworkImage(Res.drawable.splash_pride_ellipse, Modifier.artBounds(scale, 14f, 135.96f, 112f, 112f))
                ArtworkText(
                    "PRIDE & PREJUDICE",
                    Modifier.artOffset(scale, 11.67f, 12.83f),
                    brandFont,
                    FontWeight.Bold,
                    7f * scale,
                    CoverText.copy(alpha = 0.85f),
                )
                ArtworkText(
                    stringResource(Res.string.splash_pride_title),
                    Modifier.artOffset(scale, 11.67f, 31.5f),
                    bodyFont,
                    FontWeight.ExtraBold,
                    17.5f * scale,
                    CoverText,
                )
                ArtworkText(
                    stringResource(Res.string.splash_pride_author),
                    Modifier.artOffset(scale, 11.67f, 56f),
                    bodyFont,
                    FontWeight.Medium,
                    7.583f * scale,
                    CoverText.copy(alpha = 0.8f),
                )
            }
            QuoteBubble(
                modifier = Modifier.artBounds(scale, x = 186f, y = 64f, width = 206f, height = 62f),
                scale = scale,
                character = stringResource(Res.string.splash_demian_title),
                quote = stringResource(Res.string.splash_demian_quote),
                avatarBackground = Color(0xFFC9D2E3),
                font = bodyFont,
            ) {
                ArtworkImage(Res.drawable.splash_demian_avatar, Modifier.artBounds(scale, 4.38f, 8.48f, 27.2448f, 28.5152f))
            }
            QuoteBubble(
                modifier = Modifier.artBounds(scale, x = 30f, y = 280f, width = 236f, height = 62f),
                scale = scale,
                character = stringResource(Res.string.splash_elizabeth_name),
                quote = stringResource(Res.string.splash_elizabeth_quote),
                avatarBackground = Color(0xFFF2D3C2),
                font = bodyFont,
            ) {
                ArtworkImage(Res.drawable.splash_elizabeth_avatar, Modifier.artBounds(scale, 4.69f, 6.81f, 26.6256f, 30.186f))
            }
        }
    }
}

@Composable
private fun BookCover(
    modifier: Modifier,
    cornerRadius: Float,
    background: Brush,
    shadow: Shadow,
    scale: Float,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius.dp * scale)
    Box(modifier.dropShadow(shape, shadow).clip(shape).background(background)) {
        content()
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to Color.White.copy(alpha = 0.1f), 0.5f to Color.Transparent),
            ),
        )
    }
}

@Composable
private fun QuoteBubble(
    modifier: Modifier,
    scale: Float,
    character: String,
    quote: String,
    avatarBackground: Color,
    font: FontFamily,
    avatar: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 6.dp * scale, topEnd = 12.dp * scale, bottomStart = 12.dp * scale, bottomEnd = 12.dp * scale)
    Box(modifier.dropShadow(shape, artworkShadow(scale, radius = 15f, y = 10f, alpha = 0.22f)).background(Color.White, shape)) {
        Box(Modifier.artBounds(scale, 12f, 13f, 36f, 36f).clip(CircleShape).background(avatarBackground)) {
            avatar()
        }
        ArtworkText(character, Modifier.artOffset(scale, 58f, 12f), font, FontWeight.Bold, 12f * scale, QuoteText)
        ArtworkText(quote, Modifier.artOffset(scale, 58f, 30f), font, FontWeight.Medium, 13f * scale, QuoteText)
    }
}

@Composable
private fun ArtworkImage(
    resource: DrawableResource,
    modifier: Modifier,
) {
    Image(painterResource(resource), contentDescription = null, modifier = modifier, contentScale = ContentScale.FillBounds)
}

@Composable
private fun ArtworkText(
    text: String,
    modifier: Modifier,
    font: FontFamily,
    weight: FontWeight,
    size: Float,
    color: Color,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontFamily = font,
        fontWeight = weight,
        lineHeight = (size * 1.2f).sp,
        letterSpacing = 0.sp,
        maxLines = 1,
        softWrap = false,
    )
}

private fun artworkShadow(
    scale: Float,
    radius: Float,
    y: Float,
    alpha: Float,
): Shadow = Shadow(radius.dp * scale, Color.Black.copy(alpha = alpha), offset = DpOffset(0.dp, y.dp * scale))

@Preview(widthDp = 430)
@Composable
private fun SplashLogoPreview() {
    SplashComponentPreview {
        SplashLogo(scale = 1f, brandFont = splashBrandFont())
    }
}

@Preview(widthDp = 430)
@Composable
private fun SplashArtworkPreview() {
    SplashComponentPreview(modifier = Modifier.padding(top = 52.dp)) {
        SplashArtwork(scale = 1f, darkTheme = false, bodyFont = splashBodyFont(), brandFont = splashBrandFont())
    }
}

@Preview(widthDp = 430)
@Composable
private fun SplashIntroductionPreview() {
    SplashComponentPreview {
        SplashIntroduction(scale = 1f, bodyFont = splashBodyFont())
    }
}

@Preview(widthDp = 430)
@Composable
private fun SplashActionsPreview() {
    SplashComponentPreview {
        SplashActions(scale = 1f, darkTheme = false, bodyFont = splashBodyFont(), onStartConversation = {}, onSignIn = {})
    }
}

@Composable
private fun SplashComponentPreview(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BookieTheme(darkTheme = false) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(vertical = 16.dp)
                    .then(modifier),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
