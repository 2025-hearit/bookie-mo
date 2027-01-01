package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.bookieTextStyles

@Composable
fun BookieIconButton(
    icon: BookieIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).background(componentColors.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BookieIcon(
                icon,
                label,
                Modifier.size(20.dp),
                if (enabled) componentColors.text else componentColors.textMuted,
            )
        }
    }
}

@Composable
fun BookieHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    BookieHeader(modifier = modifier) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { leading() }
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp),
            color = componentColors.text,
            style = bookieTextStyles().headerTitle,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { trailing() }
    }
}

@Composable
fun BookieHeader(
    modifier: Modifier = Modifier,
    containerColor: Color = componentColors.background,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(containerColor)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

enum class BookieTab(
    internal val icon: BookieIcon,
    internal val selectedIcon: BookieIcon,
) {
    Home(BookieIcon.TabHome, BookieIcon.TabHomeSelected),
    Chat(BookieIcon.TabChat, BookieIcon.TabChatSelected),
    Library(BookieIcon.TabLibrary, BookieIcon.TabLibrarySelected),
    Bookmark(BookieIcon.TabBookmark, BookieIcon.TabBookmarkSelected),
}

@Composable
fun BookieTabBar(
    selected: BookieTab,
    label: (BookieTab) -> String,
    onSelect: (BookieTab) -> Unit,
    modifier: Modifier = Modifier,
    iconBadge: @Composable BoxScope.(BookieTab) -> Unit = {},
) {
    val colors = componentColors
    Column(modifier.fillMaxWidth().background(colors.background)) {
        HorizontalDivider(color = colors.line)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 85.dp)
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .selectableGroup(),
        ) {
            BookieTab.entries.forEach { tab ->
                val active = tab == selected
                val tint = if (active) colors.text else colors.textSub
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(active, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(24.dp)) {
                        BookieIcon(if (active) tab.selectedIcon else tab.icon, null, tint = tint)
                        iconBadge(tab)
                    }
                    Text(
                        label(tab),
                        color = tint,
                        style = bookieTextStyles().tabOrBadgeLabel.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun BookieListRow(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = componentColors
    val action =
        if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Column(modifier.fillMaxWidth().background(colors.surface).then(action)) {
        HorizontalDivider(color = colors.line)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 53.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                Modifier.weight(1f).padding(vertical = 8.dp),
                color = colors.text,
                style = bookieTextStyles().listItem,
            )
            trailing()
        }
    }
}
