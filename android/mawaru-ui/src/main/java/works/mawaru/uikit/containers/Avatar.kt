package works.mawaru.uikit.containers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** よく使う大きさ。ほかの大きさもそのまま渡せる（24〜120 くらいまで同じ見え方になる） */
object AvatarSizes {
    val Small: Dp get() = MawaruTokens.Layout.avatarSmall // 32：チップ・小さい行
    val Medium: Dp get() = MawaruTokens.Layout.avatar // 40：一覧の行の左
    val Large: Dp get() = MawaruTokens.Layout.avatarLarge // 56：プロフィールの見出し
}

/** これより小さい丸では、頭文字を1文字にする（2文字だと詰まって読めない） */
private val OneLetterBelow = 28.dp

/**
 * 人のアイコン丸（アバター）。iOS も M3 も部品がないので、連絡先アプリで比べた（spec/README.md の「5.5 基本部品」）。
 * - 写真があれば丸く切り抜く
 * - なければ灰色（fill）の丸に、文字色で頭文字（iOS と同じく2文字。28 より小さい丸と、空白のない名前は1文字）。色分けはしない
 * - 名前もなければ（まだ登録していない人など）、人のアイコン
 * どの大きさでも同じ見え方になるよう、頭文字とアイコンは丸の大きさに比例させる。端末の文字の大きさの設定では大きくしない
 * （丸からはみ出すため。読み上げでは名前をそのまま読む）。頭文字は字の上下の余白を除いて、丸のまん中に置く。
 */
@Composable
fun MawaruAvatar(
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = AvatarSizes.Medium,
    image: Painter? = null,
) {
    val c = Mw.colors
    val label = name?.trim().orEmpty()
    val box = modifier
        .size(size)
        .clip(CircleShape)
        .then(if (label.isNotEmpty()) Modifier.semantics { contentDescription = label } else Modifier)
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = box)
        return
    }
    val letters = initials(label, max = if (size < OneLetterBelow) 1 else 2)
    Box(box.background(c.fill), contentAlignment = Alignment.Center) {
        if (letters.isEmpty()) {
            Icon(MawaruIcons.User, contentDescription = null, tint = c.inkSub, modifier = Modifier.size(size * 0.56f))
        } else {
            // 2文字は丸の 38%、1文字は 44%（見た目の重さをそろえる）。dp から sp に直して、文字の大きさの設定に左右されないようにする
            val fontSize = with(LocalDensity.current) { (size * if (letters.codePointCount(0, letters.length) > 1) 0.38f else 0.44f).toSp() }
            Text(
                letters,
                color = c.ink,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge.merge(TextStyle(
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                )),
            )
        }
    }
}

/** 頭文字（Aiko Kato → AK、Mika → M、倉本 きなり → 倉き、きなり → き）。max = 1 なら最初の1文字だけ */
internal fun initials(name: String, max: Int = 2): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    fun head(w: String) = String(Character.toChars(w.codePointAt(0))).uppercase()
    return if (words.size == 1 || max == 1) head(words.first()) else head(words.first()) + head(words.last())
}
