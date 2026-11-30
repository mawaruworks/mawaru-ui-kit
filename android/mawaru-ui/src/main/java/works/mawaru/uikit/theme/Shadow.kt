package works.mawaru.uikit.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * キットの影は2段だけ（tokens.json の shadow、spec/README.md の「5.9 影」）。
 *   Float   … 画面に浮いて常に出ているもの（FAB・浮かぶドック）
 *   Overlay … 操作で一時的に重なるもの（メニュー・FAB メニュー・ポップアップ）
 * シート・ダイアログ・カードには付けない（シートとダイアログは背景の沈みで、カードは面の色の差で見せる）。
 */
enum class MawaruShadow { Float, Overlay }

/**
 * iOS と同じ考えの影：ふちの近くの濃い影と、ぼかしの大きい薄い影の2層を、真下へずらして重ねる。
 * Android 標準の elevation（Surface の shadowElevation・FAB の elevation）は使わない。
 * 光源が画面の上に固定されていて置く場所で影の形が変わり、ぼかしも小さくふちが硬く見えるため。
 * ダークモードでは同じ形のまま濃くする（暗い地では薄い影は見えないので）。
 * [shape] は描く面と同じ形を渡す。clip や background より前（外側）に付ける。
 */
@Composable
fun Modifier.mawaruShadow(level: MawaruShadow, shape: Shape): Modifier {
    val dark = Mw.colors.raised.luminance() < 0.5f
    val layers = when (level) {
        MawaruShadow.Float -> MawaruTokens.Shadow.float
        MawaruShadow.Overlay -> MawaruTokens.Shadow.overlay
    }
    return layers.fold(this) { m, l ->
        m.dropShadow(
            shape,
            Shadow(
                radius = l.blur,
                spread = l.spread,
                color = Color.Black,
                offset = DpOffset(0.dp, l.y),
                alpha = if (dark) l.dark else l.light,
            ),
        )
    }
}
