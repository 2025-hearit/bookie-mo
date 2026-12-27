package read.book.bookie.shared.presentation.reader.share

import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource
import read.book.bookie.designsystem.generated.resources.Res
import read.book.bookie.designsystem.generated.resources.illustration_sinclair

/**
 * 책마다 다른 카드의 색과 인물. 새 책은 [of] 에 한 줄을 더하면 된다.
 *
 * @param light 배경 위쪽과 형광펜 색
 * @param base 표지 색. 어두운 색은 모두 여기서 만든다.
 * @param character 전신 인물 그림(배경 투명). 없으면 인물 없이 그린다.
 */
internal data class ShareCardTheme(
    val light: Color,
    val base: Color,
    val character: DrawableResource? = null,
) {
    val nightBottom = base.shade(0.42f)
    val nightScrim = base.shade(0.3f)
    val storyBottom = base.shade(0.45f)

    companion object {
        /** 등록하지 않은 책에 쓰는 앱 기본색 */
        private val Default = ShareCardTheme(light = Color(0xFF5E7596), base = Color(0xFF43536B))

        fun of(bookId: String): ShareCardTheme =
            when (bookId) {
                "demian" -> ShareCardTheme(Color(0xFF2E8463), Color(0xFF1F5E45), Res.drawable.illustration_sinclair)
                else -> Default
            }
    }
}

/** 피그마의 어두운 색처럼 RGB 값에 [ratio] 를 곱한다. (lerp 는 Oklab 으로 섞어 훨씬 검게 나온다) */
private fun Color.shade(ratio: Float) = Color(red * ratio, green * ratio, blue * ratio)
