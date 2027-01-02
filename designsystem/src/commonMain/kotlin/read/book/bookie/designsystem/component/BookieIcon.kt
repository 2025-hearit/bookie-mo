package read.book.bookie.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import read.book.bookie.designsystem.generated.resources.Res
import read.book.bookie.designsystem.generated.resources.bookie_icon_alert
import read.book.bookie.designsystem.generated.resources.bookie_icon_back
import read.book.bookie.designsystem.generated.resources.bookie_icon_book
import read.book.bookie.designsystem.generated.resources.bookie_icon_bookmark
import read.book.bookie.designsystem.generated.resources.bookie_icon_card
import read.book.bookie.designsystem.generated.resources.bookie_icon_chat
import read.book.bookie.designsystem.generated.resources.bookie_icon_check
import read.book.bookie.designsystem.generated.resources.bookie_icon_checkboxcheck
import read.book.bookie.designsystem.generated.resources.bookie_icon_chevron
import read.book.bookie.designsystem.generated.resources.bookie_icon_close
import read.book.bookie.designsystem.generated.resources.bookie_icon_home
import read.book.bookie.designsystem.generated.resources.bookie_icon_library
import read.book.bookie.designsystem.generated.resources.bookie_icon_plus
import read.book.bookie.designsystem.generated.resources.bookie_icon_search
import read.book.bookie.designsystem.generated.resources.bookie_icon_settings
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabbookmark
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabbookmarkselected
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabchat
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabchatselected
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabhome
import read.book.bookie.designsystem.generated.resources.bookie_icon_tabhomeselected
import read.book.bookie.designsystem.generated.resources.bookie_icon_tablibrary
import read.book.bookie.designsystem.generated.resources.bookie_icon_tablibraryselected

enum class BookieIcon(
    internal val resource: DrawableResource,
) {
    Home(Res.drawable.bookie_icon_home),
    Chat(Res.drawable.bookie_icon_chat),
    Library(Res.drawable.bookie_icon_library),
    Bookmark(Res.drawable.bookie_icon_bookmark),
    Book(Res.drawable.bookie_icon_book),
    Settings(Res.drawable.bookie_icon_settings),
    Search(Res.drawable.bookie_icon_search),
    Chevron(Res.drawable.bookie_icon_chevron),
    Back(Res.drawable.bookie_icon_back),
    Close(Res.drawable.bookie_icon_close),
    Plus(Res.drawable.bookie_icon_plus),
    Card(Res.drawable.bookie_icon_card),
    Check(Res.drawable.bookie_icon_check),
    CheckboxCheck(Res.drawable.bookie_icon_checkboxcheck),
    Alert(Res.drawable.bookie_icon_alert),
    TabHome(Res.drawable.bookie_icon_tabhome),
    TabChat(Res.drawable.bookie_icon_tabchat),
    TabLibrary(Res.drawable.bookie_icon_tablibrary),
    TabBookmark(Res.drawable.bookie_icon_tabbookmark),
    TabHomeSelected(Res.drawable.bookie_icon_tabhomeselected),
    TabChatSelected(Res.drawable.bookie_icon_tabchatselected),
    TabLibrarySelected(Res.drawable.bookie_icon_tablibraryselected),
    TabBookmarkSelected(Res.drawable.bookie_icon_tabbookmarkselected),
}

@Composable
fun BookieIcon(
    icon: BookieIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = componentColors.text,
) {
    Icon(painterResource(icon.resource), contentDescription, modifier.size(24.dp), tint)
}
