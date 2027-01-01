package read.book.bookie.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import read.book.bookie.designsystem.foundation.BookieIllustration
import kotlin.math.roundToInt

@Composable
fun BookieCharacter(
    illustration: BookieIllustration,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val painter = painterResource(illustration.resource)
    val size = painter.intrinsicSize
    Image(
        painter,
        contentDescription,
        modifier.height(240.dp).aspectRatio(size.width / size.height),
        contentScale = ContentScale.Fit,
    )
}

@Composable
fun BookieAvatar(
    illustration: BookieIllustration,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val image = imageResource(illustration.resource)
    val painter =
        remember(image, illustration) {
            val crop = illustration.avatarCrop()
            val left = (image.width * crop.left).roundToInt().coerceIn(0, image.width - 1)
            val top = (image.height * crop.top).roundToInt().coerceIn(0, image.height - 1)
            val width = (image.width * crop.width).roundToInt().coerceIn(1, image.width - left)
            val height = (image.height * crop.height).roundToInt().coerceIn(1, image.height - top)
            BitmapPainter(image, IntOffset(left, top), IntSize(width, height))
        }
    Image(
        painter,
        contentDescription,
        modifier.size(56.dp).clip(CircleShape).background(componentColors.surface2),
        contentScale = ContentScale.Crop,
    )
}

// Figma Avatar components use fractional crop bounds on the full-body source images.
private data class AvatarCrop(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

private fun BookieIllustration.avatarCrop(): AvatarCrop =
    when (this) {
        BookieIllustration.Demian -> AvatarCrop(0.2594f, 0.0f, 0.5119f, 0.15f)
        BookieIllustration.Sinclair -> AvatarCrop(0.2447f, 0.0f, 0.5319f, 0.15f)
        BookieIllustration.Kromer -> AvatarCrop(0.3098f, 0.0f, 0.3778f, 0.15f)
        BookieIllustration.Darcy -> AvatarCrop(0.3389f, 0.0f, 0.4983f, 0.15f)
        BookieIllustration.Gregor -> AvatarCrop(0.6033f, 0.0f, 0.3099f, 0.15f)
        BookieIllustration.Creature -> AvatarCrop(0.4619f, 0.0f, 0.3937f, 0.15f)
        BookieIllustration.Ishmael -> AvatarCrop(0.54f, 0.0f, 0.2447f, 0.15f)
        BookieIllustration.Holmes -> AvatarCrop(0.1655f, 0.0f, 0.3401f, 0.15f)
        BookieIllustration.JaneEyre -> AvatarCrop(0.3101f, 0.0f, 0.3606f, 0.15f)
        BookieIllustration.Alice -> AvatarCrop(0.2113f, 0.0f, 0.3521f, 0.15f)
        BookieIllustration.DonQuixote -> AvatarCrop(0.4055f, 0.0f, 0.2924f, 0.15f)
        BookieIllustration.Raskolnikov -> AvatarCrop(0.4795f, 0.0f, 0.4732f, 0.15f)
        BookieIllustration.Hamlet -> AvatarCrop(0.49f, 0.0f, 0.3731f, 0.15f)
        BookieIllustration.Elizabeth -> AvatarCrop(0.2692f, 0.0f, 0.3606f, 0.15f)
        BookieIllustration.Anna -> AvatarCrop(0.301f, 0.0f, 0.3641f, 0.15f)
        BookieIllustration.Gatsby -> AvatarCrop(0.236f, 0.0f, 0.5618f, 0.15f)
        BookieIllustration.Holden -> AvatarCrop(0.2375f, 0.0f, 0.5747f, 0.15f)
        BookieIllustration.Heathcliff -> AvatarCrop(0.3318f, 0.0f, 0.3529f, 0.15f)
        BookieIllustration.Juliet -> AvatarCrop(0.2534f, 0.0f, 0.4132f, 0.15f)
        BookieIllustration.JeanValjean -> AvatarCrop(0.3149f, 0.0f, 0.4144f, 0.15f)
        BookieIllustration.LittlePrince -> AvatarCrop(0.1278f, 0.0f, 0.3759f, 0.15f)
        BookieIllustration.Santiago -> AvatarCrop(0.2932f, 0.0f, 0.4886f, 0.15f)
    }
