package read.book.bookie.shared.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_all
import bookie.shared.generated.resources.home_card_glow_dark
import bookie.shared.generated.resources.home_card_glow_light
import bookie.shared.generated.resources.home_characters
import bookie.shared.generated.resources.home_continue
import bookie.shared.generated.resources.home_cover_circle
import bookie.shared.generated.resources.home_creature
import bookie.shared.generated.resources.home_darcy
import bookie.shared.generated.resources.home_demian
import bookie.shared.generated.resources.home_demian_author
import bookie.shared.generated.resources.home_demian_book
import bookie.shared.generated.resources.home_elizabeth
import bookie.shared.generated.resources.home_elizabeth_excerpt
import bookie.shared.generated.resources.home_elizabeth_time
import bookie.shared.generated.resources.home_featured
import bookie.shared.generated.resources.home_featured_description
import bookie.shared.generated.resources.home_featured_quote
import bookie.shared.generated.resources.home_gregor
import bookie.shared.generated.resources.home_header_glow_dark
import bookie.shared.generated.resources.home_header_glow_light
import bookie.shared.generated.resources.home_kromer
import bookie.shared.generated.resources.home_kromer_excerpt
import bookie.shared.generated.resources.home_kromer_time
import bookie.shared.generated.resources.home_open_book
import bookie.shared.generated.resources.home_pride_book
import bookie.shared.generated.resources.home_recent_elizabeth
import bookie.shared.generated.resources.home_search
import bookie.shared.generated.resources.home_search_dark
import bookie.shared.generated.resources.home_search_light
import bookie.shared.generated.resources.home_sinclair
import bookie.shared.generated.resources.home_title
import bookie.shared.generated.resources.home_unread
import bookie.shared.generated.resources.home_unread_dot
import bookie.shared.generated.resources.pretendard_bold
import bookie.shared.generated.resources.pretendard_extra_bold
import bookie.shared.generated.resources.pretendard_medium
import bookie.shared.generated.resources.pretendard_regular
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.unbounded_bold
import read.book.bookie.shared.BookieTheme
import read.book.bookie.shared.presentation.common.BookieTabBar
import read.book.bookie.shared.presentation.common.artBounds
import read.book.bookie.shared.presentation.common.artOffset
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val Cream = Color(0xFFFFF6EC)
private val CoverGreen = Color(0xFF1F5E45)

private data class HomePortrait(
    val silhouette: DrawableResource,
    val background: Color,
    val diameter: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

private val DemianPortrait = HomePortrait(Res.drawable.home_demian, Color(0xFFC9D2E3), 56, 6.81f, 12.64f, 42.38f, 44.36f)
private val KromerPortrait = HomePortrait(Res.drawable.home_kromer, Color(0xFFDCCFC2), 48, 4.19f, 11.02f, 39.63f, 37.98f)
private val RecentElizabethPortrait = HomePortrait(Res.drawable.home_recent_elizabeth, Color(0xFFF2D3C2), 48, 6.25f, 8.75f, 35.50f, 40.25f)
private val SinclairPortrait = HomePortrait(Res.drawable.home_sinclair, Color(0xFFCFDCCB), 62, 7.54f, 14.48f, 46.92f, 48.52f)
private val DarcyPortrait = HomePortrait(Res.drawable.home_darcy, Color(0xFFBFCDE8), 62, 7.54f, 12.28f, 46.92f, 50.72f)
private val GregorPortrait = HomePortrait(Res.drawable.home_gregor, Color(0xFFF3E2A0), 62, 8.07f, 14.48f, 45.86f, 47.99f)
private val CreaturePortrait = HomePortrait(Res.drawable.home_creature, Color(0xFFCFC6E6), 62, 5.41f, 15.55f, 51.19f, 47.45f)
private val ElizabethPortrait = HomePortrait(Res.drawable.home_elizabeth, Color(0xFFF2D3C2), 62, 8.07f, 11.02f, 45.86f, 51.99f)

private data class HomeConversation(
    val name: StringResource,
    val book: StringResource,
    val excerpt: StringResource,
    val time: StringResource,
    val portrait: HomePortrait,
    val unread: Boolean = false,
)

private val recentConversations =
    listOf(
        HomeConversation(
            name = Res.string.home_kromer,
            book = Res.string.home_demian_book,
            excerpt = Res.string.home_kromer_excerpt,
            time = Res.string.home_kromer_time,
            portrait = KromerPortrait,
            unread = true,
        ),
        HomeConversation(
            name = Res.string.home_elizabeth,
            book = Res.string.home_pride_book,
            excerpt = Res.string.home_elizabeth_excerpt,
            time = Res.string.home_elizabeth_time,
            portrait = RecentElizabethPortrait,
        ),
    )

private val characters =
    listOf(
        Res.string.home_sinclair to SinclairPortrait,
        Res.string.home_darcy to DarcyPortrait,
        Res.string.home_gregor to GregorPortrait,
        Res.string.home_creature to CreaturePortrait,
        Res.string.home_elizabeth to ElizabethPortrait,
    )

@Composable
internal fun HomeTypography(content: @Composable (brandFont: FontFamily) -> Unit) {
    val bodyFont =
        FontFamily(
            Font(Res.font.pretendard_regular, FontWeight.Normal),
            Font(Res.font.pretendard_medium, FontWeight.Medium),
            Font(Res.font.pretendard_bold, FontWeight.Bold),
            Font(Res.font.pretendard_extra_bold, FontWeight.ExtraBold),
        )
    val brandFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))

    ProvideTextStyle(TextStyle(fontFamily = bodyFont)) {
        content(brandFont)
    }
}

@Composable
internal fun HomeHeaderGlow(darkTheme: Boolean) {
    Box(Modifier.widthIn(max = 430.dp).fillMaxWidth()) {
        Image(
            painter = painterResource(if (darkTheme) Res.drawable.home_header_glow_dark else Res.drawable.home_header_glow_light),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 150.dp, y = (-160).dp)
                    .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    .size(480.dp, 420.dp),
        )
    }
}

@Composable
internal fun HomeGreeting() {
    Text(
        text = stringResource(Res.string.home_title),
        modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.81).sp,
    )
}

@Composable
internal fun HomeHeader(
    darkTheme: Boolean,
    brandFont: FontFamily,
) {
    val colors = MaterialTheme.colorScheme
    val searchDescription = stringResource(Res.string.home_search)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 18.dp).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(28.dp).background(colors.primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "B",
                    modifier = Modifier.clearAndSetSemantics {},
                    color = colors.onPrimary,
                    fontFamily = brandFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Text(
                text = "Bookie",
                color = colors.onBackground,
                fontFamily = brandFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.72).sp,
            )
        }
        Box(
            modifier =
                Modifier.size(48.dp).semantics {
                    role = Role.Button
                    contentDescription = searchDescription
                    disabled()
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(if (darkTheme) Res.drawable.home_search_dark else Res.drawable.home_search_light),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
internal fun HomeRecentConversations(onConversations: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp).heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeSectionTitle(Res.string.home_continue)
        Text(
            text = stringResource(Res.string.home_all),
            modifier = Modifier.clickable(role = Role.Button, onClick = onConversations).padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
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
        recentConversations.forEach { conversation ->
            HomeConversationCard(conversation)
        }
    }
}

@Composable
private fun HomeConversationCard(conversation: HomeConversation) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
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
                )
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(start = 15.dp, top = 10.dp, end = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(conversation.portrait)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(conversation.name),
                    color = colors.onBackground,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(conversation.book),
                    color = colors.outline,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
        Column(
            modifier = Modifier.align(Alignment.Top).widthIn(min = 36.dp).padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(conversation.time),
                color = colors.outline,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (conversation.unread) {
                Image(
                    painter = painterResource(Res.drawable.home_unread_dot),
                    contentDescription = stringResource(Res.string.home_unread),
                    modifier = Modifier.padding(start = 20.dp).size(8.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
internal fun HomeCharacters() {
    HomeSectionTitle(Res.string.home_characters, Modifier.padding(horizontal = 24.dp))
    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        characters.forEach { (name, portrait) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Portrait(portrait)
                Text(
                    text = stringResource(name),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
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
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.36).sp,
    )
}

@Composable
internal fun HomeTabBar(onConversations: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        BookieTabBar(
            homeSelected = true,
            unreadIndicator = Res.drawable.home_unread_dot,
            modifier = Modifier.widthIn(max = 430.dp),
            onConversation = onConversations,
        )
    }
}

@Composable
private fun Portrait(portrait: HomePortrait) {
    Box(Modifier.size(portrait.diameter.dp).clip(CircleShape).background(portrait.background)) {
        Image(
            painter = painterResource(portrait.silhouette),
            contentDescription = null,
            modifier = Modifier.offset(portrait.x.dp, portrait.y.dp).size(portrait.width.dp, portrait.height.dp),
            contentScale = ContentScale.FillBounds,
        )
    }
}

@Composable
internal fun FeaturedCharacter(
    darkTheme: Boolean,
    brandFont: FontFamily,
    onConversation: () -> Unit,
    onOpenBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 32.dp,
                        color = Color.Black.copy(alpha = if (darkTheme) 0.35f else 0.18f),
                        offset = DpOffset(0.dp, 12.dp),
                    ),
                )
                .clip(shape)
                .drawWithCache {
                    val direction = Offset(0.518f, 0.855f)
                    val halfLength = (size.width * direction.x + size.height * direction.y) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val brush =
                        Brush.linearGradient(
                            0f to Color(0xFF2A7F5D),
                            0.39286f to CoverGreen,
                            0.71429f to Color(0xFF143D2D),
                            start = center - direction * halfLength,
                            end = center + direction * halfLength,
                        )
                    onDrawBehind { drawRect(brush) }
                },
    ) {
        val scale = (maxWidth / 390.dp).coerceAtMost(1f)
        Box(Modifier.matchParentSize()) {
            Image(
                painter = painterResource(if (darkTheme) Res.drawable.home_card_glow_dark else Res.drawable.home_card_glow_light),
                contentDescription = null,
                modifier = Modifier.artBounds(scale, x = 150f, y = -110f, width = 360f, height = 360f),
                contentScale = ContentScale.FillBounds,
            )
            DemianCover(
                darkTheme = darkTheme,
                brandFont = brandFont,
                scale = scale,
                modifier = Modifier.artBounds(scale, x = 264.42f, y = 28.63f, width = 96f, height = 140f).rotate(6f),
                onClick = onOpenBook,
            )
        }

        Column(Modifier.fillMaxWidth().padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 16.dp)) {
            Box(
                modifier =
                    Modifier
                        .widthIn(min = 92.dp)
                        .heightIn(min = 26.dp)
                        .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(Res.string.home_featured),
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = Cream,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(14.dp))
            Portrait(DemianPortrait)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.home_demian),
                color = Cream,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                letterSpacing = (-0.72).sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(Res.string.home_featured_description),
                color = Cream.copy(alpha = 0.75f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.home_featured_quote),
                    modifier = Modifier.weight(1f),
                    color = Cream,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                )
                Box(
                    modifier =
                        Modifier
                            .widthIn(min = 54.dp)
                            .heightIn(min = 40.dp)
                            .clip(shape)
                            .background(Cream)
                            .clickable(role = Role.Button, onClick = onConversation),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.tab_conversation),
                        modifier = Modifier.padding(horizontal = 10.dp),
                        color = CoverGreen,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DemianCover(
    darkTheme: Boolean,
    brandFont: FontFamily,
    scale: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val shape = RoundedCornerShape(6.dp * scale)
    val openBook = stringResource(Res.string.home_open_book)
    Box(
        modifier =
            modifier
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 17.dp * scale,
                        color = Color.Black.copy(alpha = if (darkTheme) 0.4f else 0.22f),
                        offset = DpOffset(0.dp, 7.dp * scale),
                    ),
                )
                .clip(shape)
                .background(Brush.verticalGradient(0f to Color(0xFF23694D), 0.55f to CoverGreen, 1f to Color(0xFF1B513B)))
                .clickable(onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = openBook
                    role = Role.Button
                    this.onClick(action = {
                        onClick()
                        true
                    })
                },
    ) {
        Image(
            painter = painterResource(Res.drawable.home_cover_circle),
            contentDescription = null,
            modifier = Modifier.artBounds(scale, x = 17.28f, y = 75.6f, width = 61.44f, height = 61.44f),
        )
        Text(
            text = "DEMIAN",
            modifier = Modifier.artOffset(scale, 8f, 8.8f),
            color = Cream.copy(alpha = 0.85f),
            fontFamily = brandFont,
            fontSize = 4.8.sp * scale,
            lineHeight = 5.52.sp * scale,
            letterSpacing = 0.096.sp * scale,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = stringResource(Res.string.home_demian),
            modifier = Modifier.artOffset(scale, 8f, 16.8f),
            color = Cream,
            fontSize = 14.4.sp * scale,
            lineHeight = 17.sp * scale,
            letterSpacing = (-0.576).sp * scale,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = stringResource(Res.string.home_demian_author),
            modifier = Modifier.artOffset(scale, 8f, 36.2f),
            color = Cream.copy(alpha = 0.8f),
            fontSize = 5.2.sp * scale,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
        Box(
            Modifier.fillMaxWidth().height(70.dp * scale)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.Transparent))),
        )
    }
}

@Composable
private fun HomeComponentPreview(
    modifier: Modifier = Modifier,
    content: @Composable (darkTheme: Boolean, brandFont: FontFamily) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    BookieTheme(darkTheme) {
        HomeTypography { brandFont ->
            Column(Modifier.background(MaterialTheme.colorScheme.background).then(modifier)) {
                content(darkTheme, brandFont)
            }
        }
    }
}

@Preview(name = "Header Glow Light", widthDp = 430, uiMode = 16)
@Preview(name = "Header Glow Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeHeaderGlowPreview() {
    HomeComponentPreview { darkTheme, _ ->
        Box(Modifier.fillMaxWidth().height(220.dp).clipToBounds()) {
            HomeHeaderGlow(darkTheme)
        }
    }
}

@Preview(name = "Header Light", widthDp = 430, uiMode = 16)
@Preview(name = "Header Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeHeaderPreview() {
    HomeComponentPreview { darkTheme, brandFont -> HomeHeader(darkTheme, brandFont) }
}

@Preview(name = "Greeting Light", widthDp = 430, uiMode = 16)
@Preview(name = "Greeting Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeGreetingPreview() {
    HomeComponentPreview { _, _ -> HomeGreeting() }
}

@Preview(name = "Featured Character Light", widthDp = 430, uiMode = 16)
@Preview(name = "Featured Character Dark", widthDp = 430, uiMode = 32)
@Composable
private fun FeaturedCharacterPreview() {
    HomeComponentPreview(Modifier.padding(vertical = 24.dp)) { darkTheme, brandFont ->
        FeaturedCharacter(
            darkTheme = darkTheme,
            brandFont = brandFont,
            onConversation = {},
            onOpenBook = {},
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Preview(name = "Recent Conversations Light", widthDp = 430, uiMode = 16)
@Preview(name = "Recent Conversations Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeRecentConversationsPreview() {
    HomeComponentPreview(Modifier.padding(vertical = 16.dp)) { _, _ ->
        HomeRecentConversations(onConversations = {})
    }
}

@Preview(name = "Conversation Card Light", widthDp = 430, uiMode = 16)
@Preview(name = "Conversation Card Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeConversationCardPreview() {
    HomeComponentPreview(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) { _, _ ->
        HomeConversationCard(recentConversations.first())
    }
}

@Preview(name = "Characters Light", widthDp = 430, uiMode = 16)
@Preview(name = "Characters Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeCharactersPreview() {
    HomeComponentPreview(Modifier.padding(vertical = 16.dp)) { _, _ -> HomeCharacters() }
}

@Preview(name = "Section Title Light", widthDp = 220, uiMode = 16)
@Preview(name = "Section Title Dark", widthDp = 220, uiMode = 32)
@Composable
private fun HomeSectionTitlePreview() {
    HomeComponentPreview(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) { _, _ ->
        HomeSectionTitle(Res.string.home_characters)
    }
}

@Preview(name = "Home Tab Bar Light", widthDp = 430, uiMode = 16)
@Preview(name = "Home Tab Bar Dark", widthDp = 430, uiMode = 32)
@Composable
private fun HomeTabBarPreview() {
    HomeComponentPreview { _, _ -> HomeTabBar(onConversations = {}) }
}

@Preview(name = "Character Portraits")
@Composable
private fun PortraitPreview() {
    HomeComponentPreview(Modifier.padding(16.dp)) { _, _ ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Portrait(KromerPortrait)
            Portrait(DemianPortrait)
            Portrait(ElizabethPortrait)
        }
    }
}

@Preview(name = "Demian Cover Light", uiMode = 16)
@Preview(name = "Demian Cover Dark", uiMode = 32)
@Composable
private fun DemianCoverPreview() {
    HomeComponentPreview(Modifier.padding(24.dp)) { darkTheme, brandFont ->
        DemianCover(darkTheme, brandFont, scale = 1f, modifier = Modifier.size(96.dp, 140.dp).rotate(6f))
    }
}
