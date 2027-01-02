package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_book_title_format
import bookie.shared.generated.resources.conversation_detail_chapter
import bookie.shared.generated.resources.conversation_detail_scene
import bookie.shared.generated.resources.conversation_detail_spoiler_limit
import bookie.shared.generated.resources.reader_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieIcon
import read.book.bookie.designsystem.component.BookieIconButton
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieIllustration
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationRecommendation

@Composable
internal fun ConversationDetailHeader(
    conversation: Conversation,
    characterArtwork: ConversationRecommendation?,
    compact: Boolean,
    showBackRipple: Boolean,
    onBack: () -> Unit,
) {
    val accent = characterArtwork?.color?.let(::conversationAccentColor)
    val startColor = accent ?: Color(0xFF2E8463)
    val endColor = accent?.let { lerp(it, Color.Black, 0.24f) } ?: BookieAccentColors.Green
    val remotePortrait = rememberConversationImage(characterArtwork?.portraitUrl)
    val localPortrait = conversation.bookieIllustration()
    val portrait = remotePortrait?.let { BitmapPainter(it) } ?: localPortrait?.let { painterResource(it.resource) }
    val chapter = conversation.knowsUntil
    val book = stringResource(Res.string.conversation_book_title_format, conversation.bookTitle)
    val bookAndChapter = chapter?.let { stringResource(Res.string.conversation_detail_chapter, book, it.number) } ?: book
    val scene = chapter?.title?.takeIf { it.isNotBlank() }
    val backLabel = stringResource(Res.string.reader_back)

    Box(
        Modifier
            .fillMaxWidth()
            .height(if (compact) 116.dp else 236.dp)
            .clipToBounds()
            .background(Brush.linearGradient(listOf(startColor, endColor))),
    ) {
        Text(
            text = conversation.bookTitle,
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .offset(x = (-10).dp)
                    .clearAndSetSemantics {},
            color = Color.White.copy(alpha = 0.10f),
            fontSize = 170.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 153.sp,
            letterSpacing = (-10.2).sp,
            maxLines = 1,
        )
        if (portrait != null) {
            Image(
                painter = portrait,
                contentDescription = null,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-31).dp, y = 46.dp)
                        .fillMaxWidth(if (compact) 0.28f else 0.434f)
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .aspectRatio(portrait.intrinsicSize.width / portrait.intrinsicSize.height),
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(
                    when {
                        portrait == null -> 1f
                        compact -> 0.68f
                        else -> 0.51f
                    },
                ).padding(start = if (compact) 72.dp else 24.dp, end = 8.dp, bottom = if (compact) 22.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = conversation.name,
                color = Color.White,
                fontSize = if (compact) 22.sp else 32.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = if (compact) 26.sp else 38.sp,
                letterSpacing = (-1.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (scene == null) bookAndChapter else stringResource(Res.string.conversation_detail_scene, bookAndChapter, scene),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (chapter != null && !compact) {
                Text(
                    text = stringResource(Res.string.conversation_detail_spoiler_limit, chapter.number),
                    modifier =
                        Modifier
                            .padding(top = 6.dp)
                            .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(BookieRadius.Small))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 13.sp,
                )
            }
        }
        BookieIconButton(
            icon = BookieIcon.Back,
            label = backLabel,
            onClick = onBack,
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets(top = 46.dp)))
                    .padding(start = 16.dp, top = 4.dp),
            containerColor = Color.Black.copy(alpha = 0.22f),
            contentColor = Color.White,
            indication = if (showBackRipple) LocalIndication.current else null,
        )
    }
}

internal fun Conversation.bookieIllustration(): BookieIllustration? {
    if (characterId == "creature") return BookieIllustration.Creature
    return when (character) {
        ConversationCharacter.KROMER -> BookieIllustration.Kromer
        ConversationCharacter.DEMIAN -> BookieIllustration.Demian
        ConversationCharacter.ELIZABETH -> BookieIllustration.Elizabeth
        ConversationCharacter.GREGOR -> BookieIllustration.Gregor
        ConversationCharacter.DARCY -> BookieIllustration.Darcy
        ConversationCharacter.UNKNOWN -> null
    }
}
