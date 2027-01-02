package read.book.bookie.shared.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_logout
import bookie.shared.generated.resources.auth_sign_in
import bookie.shared.generated.resources.home_book_and_author
import bookie.shared.generated.resources.home_read_book
import bookie.shared.generated.resources.home_search
import bookie.shared.generated.resources.home_talk_with_final_consonant
import bookie.shared.generated.resources.home_talk_with_vowel
import bookie.shared.generated.resources.home_title
import bookie.shared.generated.resources.settings
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieIcon
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing

// 시안(430 × 932)에서 상태바(46) 아래부터 잰 값
private val ArtworkHeight = 456.dp
private val CharacterTop = 76.dp
private val CharacterHeight = 474.dp
private val CharacterFadeStart = 344.dp
private val BackgroundNameTop = 117.dp
private val BackgroundNameSize = 200.dp
private val IntroductionTop = 418.dp

/** 시안에서 인물 가운데의 x 위치를 화면 너비로 나눈 값 */
private const val CHARACTER_CENTER = 0.695f

/** 홈 상단: 인물 그림과 이름, 한마디, 대화·읽기 버튼 */
@Composable
internal fun HomeHero(
    character: HomeCharacter,
    brandFont: FontFamily,
    topInset: Dp,
    onConversation: () -> Unit,
    onOpenBook: () -> Unit,
    onLogout: (() -> Unit)?,
    onSignIn: (() -> Unit)?,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        HeroArtwork(character, topInset)
        Column(Modifier.widthIn(max = HomeMaxWidth).fillMaxWidth()) {
            // 글자를 크게 쓰면 이름이 길어지는 만큼 아래 소개가 밀려난다.
            Column(Modifier.heightIn(min = topInset + IntroductionTop).padding(top = topInset)) {
                HeroHeader(brandFont, onLogout, onSignIn)
                HeroTitle(stringResource(character.displayName))
            }
            HeroIntroduction(character, onConversation, onOpenBook)
        }
    }
}

@Composable
private fun HeroArtwork(
    character: HomeCharacter,
    topInset: Dp,
) {
    val background = MaterialTheme.colorScheme.background
    val book = character.book
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(topInset + ArtworkHeight)
                .clipToBounds()
                .background(
                    Brush.verticalGradient(
                        0f to book.heroTop,
                        0.65f to book.heroBottom,
                        0.95f to background,
                    ),
                ).clearAndSetSemantics {},
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(Modifier.padding(top = topInset).widthIn(max = HomeMaxWidth).fillMaxWidth()) {
            val fontSize = with(LocalDensity.current) { BackgroundNameSize.toSp() }
            Text(
                text = stringResource(character.displayName),
                modifier =
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset(x = (-12).dp, y = BackgroundNameTop),
                color = Color.White.copy(alpha = 0.1f),
                fontSize = fontSize,
                lineHeight = fontSize,
                letterSpacing = (-0.03).em,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            val painter = painterResource(character.illustration.resource)
            val width = CharacterHeight * (painter.intrinsicSize.width / painter.intrinsicSize.height)
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier =
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset(x = maxWidth * CHARACTER_CENTER - width / 2, y = CharacterTop)
                        .size(width, CharacterHeight)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(Color.Black, Color.Transparent),
                                    startY = (CharacterFadeStart - CharacterTop).toPx(),
                                    endY = (ArtworkHeight - CharacterTop).toPx(),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
            )
        }
    }
}

@Composable
private fun HeroHeader(
    brandFont: FontFamily,
    onLogout: (() -> Unit)?,
    onSignIn: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, top = 2.dp, end = 20.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Bookie",
            modifier = Modifier.weight(1f),
            color = Color.White,
            fontFamily = brandFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.04).em,
        )
        // 홈 검색은 아직 없다.
        HeroIconButton(BookieIcon.Search, stringResource(Res.string.home_search), onClick = null)
        SettingsButton(onLogout, onSignIn)
    }
}

/** 설정 화면(#56)이 생기기 전까지 로그인·로그아웃을 메뉴로 연다. */
@Composable
private fun SettingsButton(
    onLogout: (() -> Unit)?,
    onSignIn: (() -> Unit)?,
) {
    val action = onLogout ?: onSignIn
    var expanded by remember { mutableStateOf(false) }
    Box {
        HeroIconButton(
            BookieIcon.Settings,
            stringResource(Res.string.settings),
            onClick = if (action == null) null else ({ expanded = true }),
        )
        if (action != null) {
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (onLogout != null) Res.string.auth_logout else Res.string.auth_sign_in)) },
                    onClick = {
                        expanded = false
                        action()
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroIconButton(
    icon: BookieIcon,
    label: String,
    onClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .size(width = 44.dp, height = 48.dp)
                .clip(CircleShape)
                .clickable(enabled = onClick != null, role = Role.Button, onClick = { onClick?.invoke() })
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(36.dp).background(colors.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BookieIcon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onBackground)
        }
    }
}

@Composable
private fun HeroTitle(name: String) {
    Column(Modifier.padding(start = 24.dp, top = 9.dp, end = 24.dp)) {
        Text(
            text = stringResource(Res.string.home_title),
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = name,
            modifier = Modifier.semantics { heading() },
            color = Color.White,
            fontSize = 44.sp,
            lineHeight = 56.sp,
            letterSpacing = (-0.03).em,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun HeroIntroduction(
    character: HomeCharacter,
    onConversation: () -> Unit,
    onOpenBook: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(character.displayName)
    Column(Modifier.padding(horizontal = BookieSpacing.ScreenHorizontalPadding)) {
        Text(
            text =
                stringResource(
                    Res.string.home_book_and_author,
                    stringResource(character.book.title),
                    stringResource(character.book.author),
                ),
            color = colors.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = stringResource(character.quote),
            modifier = Modifier.padding(top = 2.dp),
            color = colors.onBackground,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.02).em,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroButton(
                label =
                    stringResource(
                        if (name.endsWithFinalConsonant()) {
                            Res.string.home_talk_with_final_consonant
                        } else {
                            Res.string.home_talk_with_vowel
                        },
                        name,
                    ),
                contentColor = Color.White,
                onClick = onConversation,
                modifier = Modifier.weight(222f),
                background = character.book.heroBottom,
            )
            HeroButton(
                label = stringResource(Res.string.home_read_book),
                contentColor = colors.onBackground,
                onClick = onOpenBook,
                modifier = Modifier.weight(150f),
                background = colors.surface,
                borderColor = colors.outlineVariant,
                icon = BookieIcon.Book,
            )
        }
    }
}

@Composable
private fun HeroButton(
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier,
    background: Color,
    borderColor: Color = Color.Transparent,
    icon: BookieIcon? = null,
) {
    val shape = RoundedCornerShape(BookieRadius.Medium)
    Row(
        modifier =
            modifier
                .heightIn(min = BookieSpacing.ButtonHeight - 4.dp)
                .clip(shape)
                .background(background)
                .border(1.dp, borderColor, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) BookieIcon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = contentColor)
        Text(
            text = label,
            color = contentColor,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}
