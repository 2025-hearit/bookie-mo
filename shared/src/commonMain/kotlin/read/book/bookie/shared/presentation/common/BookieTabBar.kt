package read.book.bookie.shared.presentation.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_unread
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.tab_home
import bookie.shared.generated.resources.tab_library
import bookie.shared.generated.resources.tab_sentences
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieTab
import read.book.bookie.designsystem.component.BookieTabBar as DesignSystemTabBar

@Composable
internal fun BookieTabBar(
    selected: BookieTab,
    unreadIndicator: DrawableResource?,
    onHome: (() -> Unit)? = null,
    onConversation: (() -> Unit)? = null,
    onLibrary: (() -> Unit)? = null,
    onSentences: (() -> Unit)? = null,
) {
    val homeLabel = stringResource(Res.string.tab_home)
    val conversationLabel = stringResource(Res.string.tab_conversation)
    val libraryLabel = stringResource(Res.string.tab_library)
    val sentencesLabel = stringResource(Res.string.tab_sentences)
    DesignSystemTabBar(
        selected = selected,
        label = { tab ->
            when (tab) {
                BookieTab.Home -> homeLabel
                BookieTab.Chat -> conversationLabel
                BookieTab.Library -> libraryLabel
                BookieTab.Bookmark -> sentencesLabel
            }
        },
        onSelect = { tab ->
            when (tab) {
                BookieTab.Home -> onHome?.invoke()
                BookieTab.Chat -> onConversation?.invoke()
                BookieTab.Library -> onLibrary?.invoke()
                BookieTab.Bookmark -> onSentences?.invoke()
            }
        },
        modifier = Modifier.widthIn(max = 430.dp),
        iconBadge = { tab ->
            if (tab == BookieTab.Chat && unreadIndicator != null) {
                Image(
                    painter = painterResource(unreadIndicator),
                    contentDescription = stringResource(Res.string.home_unread),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-3).dp).size(8.dp),
                )
            }
        },
    )
}
