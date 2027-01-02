package read.book.bookie.shared.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_all
import bookie.shared.generated.resources.home_book_title
import bookie.shared.generated.resources.home_characters
import bookie.shared.generated.resources.home_continue
import bookie.shared.generated.resources.home_elizabeth_excerpt
import bookie.shared.generated.resources.home_elizabeth_time
import bookie.shared.generated.resources.home_kromer_excerpt
import bookie.shared.generated.resources.home_kromer_time
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing

internal val HomeMaxWidth = 430.dp

private enum class HomeConversation(
    val character: HomeCharacter,
    val excerpt: StringResource,
    val time: StringResource,
) {
    Kromer(HomeCharacter.Kromer, Res.string.home_kromer_excerpt, Res.string.home_kromer_time),
    Elizabeth(HomeCharacter.Elizabeth, Res.string.home_elizabeth_excerpt, Res.string.home_elizabeth_time),
}

@Composable
internal fun HomeCharacters(characters: ImmutableList<HomeCharacter>) {
    HomeSectionTitle(Res.string.home_characters, Modifier.padding(horizontal = BookieSpacing.ScreenHorizontalPadding))
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = BookieSpacing.ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        characters.forEach { character ->
            Column(
                modifier = Modifier.width(86.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HomePortrait(character, size = 86.dp, overflow = 12.dp, cornerRadius = BookieRadius.Medium)
                Text(
                    text = stringResource(character.displayName),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 색 카드 위로 머리가 [overflow] 만큼 나오는 상반신 그림. 전체 높이는 [size] + [overflow] 다. */
@Composable
private fun HomePortrait(
    character: HomeCharacter,
    size: Dp,
    overflow: Dp,
    cornerRadius: Dp,
) {
    val painter = painterResource(character.illustration.resource)
    val height = size * PORTRAIT_BODY_SCALE
    val width = height * (painter.intrinsicSize.width / painter.intrinsicSize.height)
    Box(
        Modifier
            .size(size, size + overflow)
            .clip(RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .size(size)
                .background(character.book.tint, RoundedCornerShape(cornerRadius)),
        )
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier =
                Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .offset(x = size / 2 - width * character.faceCenter)
                    .size(width, height),
        )
    }
}

/** 카드 한 변에 대한 전신 그림 높이의 비율. 가슴까지 보인다. */
private const val PORTRAIT_BODY_SCALE = 3.4f

@Composable
internal fun HomeRecentConversations(onConversations: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = BookieSpacing.ScreenHorizontalPadding).heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeSectionTitle(Res.string.home_continue)
        Text(
            text = stringResource(Res.string.home_all),
            modifier =
                Modifier
                    .clickable(role = Role.Button, onClick = onConversations)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeConversation.entries.forEach { HomeConversationCard(it) }
    }
}

@Composable
private fun HomeConversationCard(conversation: HomeConversation) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(BookieRadius.Medium)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 16.dp,
                        color = Color.Black.copy(alpha = 0.05f),
                        offset = DpOffset(0.dp, 4.dp),
                    ),
                ).clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(start = 16.dp, top = 6.dp, end = 18.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomePortrait(conversation.character, size = 52.dp, overflow = 6.dp, cornerRadius = BookieRadius.Medium)
        Column(Modifier.weight(1f).padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(conversation.character.displayName),
                    color = colors.onBackground,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.home_book_title, stringResource(conversation.character.book.title)),
                    modifier = Modifier.weight(1f),
                    color = colors.outline,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(conversation.time),
                    color = colors.outline,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Text(
                text = stringResource(conversation.excerpt),
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeSectionTitle(
    title: StringResource,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(title),
        modifier = modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.02).em,
    )
}
