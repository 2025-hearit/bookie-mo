package read.book.bookie.shared.presentation.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_unread_dot
import bookie.shared.generated.resources.home_unread_dot
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.tab_home
import bookie.shared.generated.resources.tab_library
import bookie.shared.generated.resources.tab_sentences
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieIcon
import read.book.bookie.designsystem.component.BookieTab
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_medium
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

internal enum class BookieTabPage {
    Home,
    Conversation,
    Library,
    Sentences,
}

@Composable
internal fun BookieTabBar(
    selectedPage: BookieTabPage,
    unreadIndicator: DrawableResource?,
    modifier: Modifier = Modifier,
    onHome: (() -> Unit)? = null,
    onConversation: (() -> Unit)? = null,
    onLibrary: (() -> Unit)? = null,
    onSentences: (() -> Unit)? = null,
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val dividerThickness = DividerDefaults.Thickness
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .drawBehind { drawRect(dividerColor, size = Size(size.width, dividerThickness.toPx())) }
                .padding(top = dividerThickness)
                .selectableGroup(),
    ) {
        BookieTabItem(
            Res.string.tab_home,
            BookieTab.Home,
            Modifier.weight(1f),
            selected = selectedPage == BookieTabPage.Home,
            onClick = onHome,
        )
        BookieTabItem(
            Res.string.tab_conversation,
            BookieTab.Chat,
            Modifier.weight(1f),
            selected = selectedPage == BookieTabPage.Conversation,
            unreadIndicator = unreadIndicator,
            onClick = onConversation,
        )
        BookieTabItem(
            Res.string.tab_library,
            BookieTab.Library,
            Modifier.weight(1f),
            selected = selectedPage == BookieTabPage.Library,
            onClick = onLibrary,
        )
        BookieTabItem(
            Res.string.tab_sentences,
            BookieTab.Bookmark,
            Modifier.weight(1f),
            selected = selectedPage == BookieTabPage.Sentences,
            onClick = onSentences,
        )
    }
}

@Composable
private fun BookieTabItem(
    label: StringResource,
    tab: BookieTab,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    unreadIndicator: DrawableResource? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.onBackground else colors.onSurfaceVariant
    Column(
        modifier =
            modifier
                .selectable(selected, enabled = selected || onClick != null, role = Role.Tab, onClick = { onClick?.invoke() })
                .padding(top = 15.dp, bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(24.dp)) {
            BookieIcon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null, tint = contentColor)
            if (unreadIndicator != null) {
                Image(
                    painter = painterResource(unreadIndicator),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-3).dp).size(8.dp),
                )
            }
        }
        Text(
            text = stringResource(label),
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 14.sp,
        )
    }
}

@Preview(name = "Home Selected Light", widthDp = 430, uiMode = 16)
@Preview(name = "Home Selected Dark", widthDp = 430, uiMode = 32)
@Composable
private fun BookieHomeTabBarPreview() {
    BookieTabsPreviewTheme {
        BookieTabBar(selectedPage = BookieTabPage.Home, unreadIndicator = Res.drawable.home_unread_dot, onConversation = {})
    }
}

@Preview(name = "Conversation Selected Light", widthDp = 430, uiMode = 16)
@Preview(name = "Conversation Selected Dark", widthDp = 430, uiMode = 32)
@Composable
private fun BookieConversationTabBarPreview() {
    BookieTabsPreviewTheme {
        BookieTabBar(selectedPage = BookieTabPage.Conversation, unreadIndicator = Res.drawable.conversation_unread_dot, onHome = {})
    }
}

@Preview(name = "Library Selected Light", widthDp = 430, uiMode = 16)
@Preview(name = "Library Selected Dark", widthDp = 430, uiMode = 32)
@Composable
private fun BookieLibraryTabBarPreview() {
    BookieTabsPreviewTheme {
        BookieTabBar(
            selectedPage = BookieTabPage.Library,
            unreadIndicator = Res.drawable.conversation_unread_dot,
            onHome = {},
            onConversation = {},
        )
    }
}

@Preview(name = "Sentences Selected Light", widthDp = 430, uiMode = 16)
@Preview(name = "Sentences Selected Dark", widthDp = 430, uiMode = 32)
@Composable
private fun BookieSentencesTabBarPreview() {
    BookieTabsPreviewTheme {
        BookieTabBar(
            selectedPage = BookieTabPage.Sentences,
            unreadIndicator = Res.drawable.conversation_unread_dot,
            onHome = {},
            onConversation = {},
            onLibrary = {},
        )
    }
}

@Preview(name = "Tabs Light", widthDp = 216, uiMode = 16)
@Preview(name = "Tabs Dark", widthDp = 216, uiMode = 32)
@Composable
private fun BookieTabPreview() {
    BookieTabsPreviewTheme {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            BookieTabItem(Res.string.tab_home, BookieTab.Home, Modifier.weight(1f), onClick = {})
            BookieTabItem(
                Res.string.tab_conversation,
                BookieTab.Chat,
                Modifier.weight(1f),
                selected = true,
                unreadIndicator = Res.drawable.conversation_unread_dot,
            )
        }
    }
}

@Composable
private fun BookieTabsPreviewTheme(content: @Composable () -> Unit) {
    BookieTheme(darkTheme = isSystemInDarkTheme()) {
        val fontFamily =
            FontFamily(
                Font(DesignSystemRes.font.pretendard_medium, FontWeight.Medium),
                Font(DesignSystemRes.font.pretendard_bold, FontWeight.Bold),
            )
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            ProvideTextStyle(TextStyle(fontFamily = fontFamily), content)
        }
    }
}
