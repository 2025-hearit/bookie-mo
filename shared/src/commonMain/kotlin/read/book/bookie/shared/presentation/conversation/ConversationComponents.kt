package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_darcy
import bookie.shared.generated.resources.conversation_demian
import bookie.shared.generated.resources.conversation_elizabeth
import bookie.shared.generated.resources.conversation_filter_all
import bookie.shared.generated.resources.conversation_gregor
import bookie.shared.generated.resources.conversation_kromer
import bookie.shared.generated.resources.ic_setting
import bookie.shared.generated.resources.settings
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.tab_home
import bookie.shared.generated.resources.tab_library
import bookie.shared.generated.resources.tab_sentences
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieTab
import read.book.bookie.designsystem.component.BookieTabBar
import read.book.bookie.designsystem.generated.resources.unbounded_bold
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.presentation.common.noRippleSelectable
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

@Composable
internal fun ConversationHeader(darkTheme: Boolean) {
    val colors = MaterialTheme.colorScheme
    val wordmarkFont = FontFamily(Font(DesignSystemRes.font.unbounded_bold, FontWeight.Bold))
    val settingsLabel = stringResource(Res.string.settings)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Bookie",
            modifier = Modifier.weight(1f),
            color = colors.onBackground,
            fontFamily = wordmarkFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.8).sp,
        )
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .background(colors.surface, CircleShape)
                    .semantics {
                        contentDescription = settingsLabel
                        role = Role.Button
                        disabled()
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_setting),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (darkTheme) colors.onBackground else Color.Unspecified,
            )
        }
    }
}

@Composable
internal fun ConversationFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val border =
        if (selected) Modifier else Modifier.border(1.dp, colors.outlineVariant, shape)
    Box(
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .noRippleSelectable(
                    selected = selected,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.inverseOnSurface else colors.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            modifier =
                Modifier
                    .background(if (selected) colors.inverseSurface else colors.surface, shape)
                    .then(border)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
        )
    }
}

@Composable
internal fun ConversationTabBar(
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
) {
    val home = stringResource(Res.string.tab_home)
    val chat = stringResource(Res.string.tab_conversation)
    val library = stringResource(Res.string.tab_library)
    val sentences = stringResource(Res.string.tab_sentences)
    BookieTabBar(
        selected = BookieTab.Chat,
        label = { tab ->
            when (tab) {
                BookieTab.Home -> home
                BookieTab.Chat -> chat
                BookieTab.Library -> library
                BookieTab.Bookmark -> sentences
            }
        },
        onSelect = { tab ->
            when (tab) {
                BookieTab.Home -> onHome()
                BookieTab.Chat -> Unit
                BookieTab.Library -> onLibrary()
                BookieTab.Bookmark -> onSentences()
            }
        },
    )
}

private data class AvatarStyle(
    val image: DrawableResource,
    val background: Color,
)

@Composable
internal fun ConversationAvatar(
    character: ConversationCharacter,
    size: Dp = 56.dp,
    name: String = character.displayName,
    avatarUrl: String? = null,
    shape: Shape = CircleShape,
    darkTheme: Boolean = false,
    avatarImage: ImageBitmap? = null,
    showFallback: Boolean = true,
) {
    val avatar =
        when (character) {
            ConversationCharacter.KROMER -> {
                AvatarStyle(
                    Res.drawable.conversation_kromer,
                    Color(0xFFDCCFC2),
                )
            }

            ConversationCharacter.DEMIAN -> {
                AvatarStyle(
                    Res.drawable.conversation_demian,
                    Color(0xFFC9D2E3),
                )
            }

            ConversationCharacter.ELIZABETH -> {
                AvatarStyle(
                    Res.drawable.conversation_elizabeth,
                    Color(0xFFF2D3C2),
                )
            }

            ConversationCharacter.GREGOR -> {
                AvatarStyle(
                    Res.drawable.conversation_gregor,
                    Color(0xFFF3E2A0),
                )
            }

            ConversationCharacter.DARCY -> {
                AvatarStyle(
                    Res.drawable.conversation_darcy,
                    Color(0xFFBFCDE8),
                )
            }

            ConversationCharacter.UNKNOWN -> {
                null
            }
        }
    val remoteAvatar = avatarImage ?: rememberConversationImage(avatarUrl)
    val modifier = Modifier.size(size).clip(shape)
    val colors = MaterialTheme.colorScheme
    val avatarBackground = avatar?.background?.let { if (darkTheme) it.copy(alpha = 0.19f) else it }
    if (remoteAvatar != null) {
        Image(remoteAvatar, null, modifier.background(avatarBackground ?: colors.surface), contentScale = ContentScale.Crop)
    } else if (!showFallback) {
        Box(modifier.background(avatarBackground ?: colors.inverseSurface))
    } else if (avatar != null) {
        ConversationArtwork(avatar.image, modifier.background(avatarBackground ?: colors.surface))
    } else {
        Box(modifier.background(colors.inverseSurface), contentAlignment = Alignment.Center) {
            Text(
                text = name.take(1),
                color = colors.inverseOnSurface,
                fontSize = (size.value / 3).sp,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}

@Composable
internal fun ConversationArtwork(
    resource: DrawableResource,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(resource),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.FillBounds,
    )
}

@Composable
private fun ConversationComponentPreview(content: @Composable (darkTheme: Boolean) -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    ConversationTheme(darkTheme) {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            content(darkTheme)
        }
    }
}

@Preview(name = "Header Light", widthDp = 430, uiMode = 16)
@Preview(name = "Header Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationHeaderPreview() {
    ConversationComponentPreview { darkTheme -> ConversationHeader(darkTheme) }
}

@Preview(name = "Filters Light", widthDp = 430, uiMode = 16)
@Preview(name = "Filters Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationFilterPreview() {
    ConversationComponentPreview {
        var selectedBook by remember { mutableStateOf<String?>(null) }
        Row(
            modifier = Modifier.padding(horizontal = 24.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ConversationFilter(
                stringResource(Res.string.conversation_filter_all),
                selectedBook == null,
            ) {
                selectedBook = null
            }
            persistentListOf("데미안", "오만과 편견", "변신").forEach { bookTitle ->
                ConversationFilter(bookTitle, selectedBook == bookTitle) {
                    selectedBook = bookTitle
                }
            }
        }
    }
}

@Preview(name = "Tab Bar Light", widthDp = 430, uiMode = 16)
@Preview(name = "Tab Bar Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationTabBarPreview() {
    ConversationComponentPreview {
        ConversationTabBar(onHome = {}, onLibrary = {}, onSentences = {})
    }
}

@Preview
@Composable
private fun ConversationAvatarPreview() {
    ConversationComponentPreview {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ConversationCharacter.entries.forEach { ConversationAvatar(it) }
        }
    }
}
