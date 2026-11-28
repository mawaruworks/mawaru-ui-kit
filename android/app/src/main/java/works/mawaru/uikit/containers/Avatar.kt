package works.mawaru.uikit.containers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** アイコン丸の大きさ。Small 32（チップ・小さい行）、Medium 40（一覧の行の左）、Large 56（プロフィール） */
enum class AvatarSize { Small, Medium, Large }

/**
 * 人のアイコン丸（アバター）。iOS も M3 も部品がないので、連絡先アプリで比べた（spec/README.md の「5.5 基本部品」）。
 * 写真があれば丸く切り抜く。なければ灰色（fill）の丸に、文字色で頭文字（iOS と同じく2文字）。色分けはしない。
 * 頭文字：空白で区切れる名前は最初と最後の語の頭（Aiko Kato → AK）、区切れない名前（日本語など）は先頭の1文字。
 */
@Composable
fun MawaruAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    image: Painter? = null,
) {
    val d: Dp = when (size) {
        AvatarSize.Small -> MawaruTokens.Layout.avatarSmall
        AvatarSize.Medium -> MawaruTokens.Layout.avatar
        AvatarSize.Large -> MawaruTokens.Layout.avatarLarge
    }
    val box = modifier.size(d).clip(CircleShape).semantics { contentDescription = name }
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = box)
        return
    }
    Box(box.background(Mw.colors.fill), contentAlignment = Alignment.Center) {
        Text(
            initials(name),
            color = Mw.colors.ink,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (d.value * 0.38f).sp,
                lineHeight = (d.value * 0.38f).sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

/** 頭文字（Aiko Kato → AK、Mika → M、倉本 きなり → 倉き、きなり → き） */
internal fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    val first = words.first().codePointAt(0)
    val firstStr = String(Character.toChars(first)).uppercase()
    if (words.size == 1) return firstStr
    val last = words.last().codePointAt(0)
    return firstStr + String(Character.toChars(last)).uppercase()
}
