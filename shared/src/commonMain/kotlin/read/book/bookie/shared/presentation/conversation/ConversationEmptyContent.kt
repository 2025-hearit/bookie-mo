package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_empty
import bookie.shared.generated.resources.conversation_empty_all_characters
import bookie.shared.generated.resources.conversation_empty_less_characters
import bookie.shared.generated.resources.conversation_empty_other_characters
import bookie.shared.generated.resources.conversation_empty_reading_book
import bookie.shared.generated.resources.conversation_empty_reading_hint
import bookie.shared.generated.resources.conversation_empty_start
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieButton
import read.book.bookie.designsystem.component.BookieButtonStyle
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieIllustration
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.foundation.bookieTextStyles
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

@Composable
internal fun ConversationEmptyContent(
    state: ConversationUiState.Success,
    onIntent: (ConversationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val hero = state.readingCharacter
    val others = state.candidates.filterNot { it == hero }.sortedBy { it.bookId == hero?.bookId }
    val styles = bookieTextStyles()
    val start: (ConversationRecommendation) -> Unit = {
        onIntent(ConversationIntent.StartConversationWith(it.bookId, it.characterId))
    }
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = BookieSpacing.Space24, vertical = BookieSpacing.Space12),
        verticalArrangement = Arrangement.spacedBy(BookieSpacing.Space8),
    ) {
        if (hero != null) {
            item(key = "reading-book") {
                ConversationReadingCard(hero, state.readingBook?.author, !state.isMutating) { start(hero) }
            }
        }
        if (others.isNotEmpty()) {
            item(key = "other-characters-title") {
                Row(
                    Modifier.fillMaxWidth().padding(top = BookieSpacing.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(Res.string.conversation_empty_other_characters),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = styles.headerTitle,
                    )
                    if (others.size > 3) {
                        val label =
                            if (showAll) {
                                Res.string.conversation_empty_less_characters
                            } else {
                                Res.string.conversation_empty_all_characters
                            }
                        BookieButton(
                            stringResource(label),
                            onClick = { showAll = !showAll },
                            style = BookieButtonStyle.Text,
                            minHeight = 36.dp,
                        )
                    }
                }
            }
            items((if (showAll) others else others.take(3)).chunked(3)) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookieSpacing.Space8)) {
                    row.forEach { character ->
                        ConversationDiscoveryCard(
                            character,
                            enabled = character.owned && !state.isMutating,
                            onClick = { start(character) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item(key = "reading-hint") {
                Text(
                    stringResource(Res.string.conversation_empty_reading_hint),
                    Modifier.padding(top = BookieSpacing.Space16),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = styles.caption,
                )
            }
        } else if (hero == null) {
            item(key = "no-characters") {
                Text(
                    stringResource(Res.string.conversation_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = styles.supportingText,
                )
            }
        }
    }
}

@Composable
private fun ConversationReadingCard(
    character: ConversationRecommendation,
    author: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val styles = bookieTextStyles()
    val accent = character.discoveryColor()
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 334.dp)
            .clip(RoundedCornerShape(BookieRadius.Medium))
            .background(Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.30f)))),
    ) {
        Text(
            character.bookTitle,
            Modifier.align(Alignment.CenterStart).clearAndSetSemantics {},
            color = Color.White.copy(alpha = 0.12f),
            fontSize = 106.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
        )
        ConversationDiscoveryPortrait(
            character,
            Modifier.align(Alignment.BottomEnd).fillMaxWidth(0.51f).aspectRatio(0.68f),
        )
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxWidth(0.61f).padding(BookieSpacing.Space20),
            verticalArrangement = Arrangement.spacedBy(BookieSpacing.Space12),
        ) {
            Text(
                stringResource(Res.string.conversation_empty_reading_book),
                Modifier
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(BookieRadius.Small))
                    .padding(horizontal = BookieSpacing.Space8, vertical = BookieSpacing.Space4),
                color = Color.White,
                style = styles.tabOrBadgeLabel,
            )
            Text(character.bookTitle, color = Color.White, style = styles.screenTitle)
            author?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color.White.copy(alpha = 0.8f), style = styles.caption)
            }
            character.tagline?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color.White, style = styles.headerTitle.copy(lineHeight = 23.sp))
            }
            BookieButton(
                stringResource(
                    Res.string.conversation_empty_start,
                    character.name,
                    if (character.name.hasFinalConsonant()) "과" else "와",
                ),
                onClick,
                style = BookieButtonStyle.Secondary,
                enabled = enabled,
                minHeight = 48.dp,
            )
        }
    }
}

@Composable
private fun ConversationDiscoveryCard(
    character: ConversationRecommendation,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val styles = bookieTextStyles()
    Column(
        modifier
            .clip(RoundedCornerShape(BookieRadius.Small))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(BookieSpacing.Space4),
    ) {
        ConversationDiscoveryPortrait(
            character,
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .clip(RoundedCornerShape(BookieRadius.Medium))
                .background(character.discoveryColor()),
        )
        Text(
            character.name,
            color = MaterialTheme.colorScheme.onBackground,
            style = styles.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            character.bookTitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = styles.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConversationDiscoveryPortrait(
    character: ConversationRecommendation,
    modifier: Modifier = Modifier,
) {
    val image = rememberConversationImage(character.portraitUrl)
    val illustration = BookieIllustration.entries.firstOrNull { it.name.equals(character.characterId, ignoreCase = true) }
    val portrait = image?.let { BitmapPainter(it) } ?: illustration?.let { painterResource(it.resource) }
    Box(modifier.clipToBounds()) {
        if (portrait != null) {
            Image(
                portrait,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .aspectRatio(portrait.intrinsicSize.width / portrait.intrinsicSize.height),
            )
        }
    }
}

private fun ConversationRecommendation.discoveryColor(): Color =
    color?.let(::conversationAccentColor)
        ?: when (bookId) {
            "demian" -> BookieAccentColors.Green
            "pride-and-prejudice" -> BookieAccentColors.Orange
            "metamorphosis" -> BookieAccentColors.Yellow
            "moby-dick" -> BookieAccentColors.Blue
            else -> BookieAccentColors.Purple
        }

private fun String.hasFinalConsonant(): Boolean = lastOrNull()?.let { it in '가'..'힣' && (it - '가') % 28 != 0 } == true
