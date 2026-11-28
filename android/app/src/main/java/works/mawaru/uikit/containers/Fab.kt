package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 浮かぶボタン（FAB）。その画面でいちばん大事な操作（新しく作る など）を1つだけ、右下に浮かべる。
 * iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   置き方と動き … M3：右下に浮かべ、文字付きの横長（Extended）で出て、下へスクロールすると丸に縮み、上へ戻すと広がる。
 *                  押すと標準の波紋。影も M3 標準の高さ（浮いていることを見せるための例外）
 *   形と色      … iOS 26：ツールバーの丸いボタン（作成ボタン）と同じく正円・カプセル。角の丸い四角（M3）は使わない。
 *                  色は主ボタンと同じ文字色（ink）の塗りに panel 色のアイコンと文字
 *   大きさ      … M3 の 56（キットの丸いアイコンボタン 44 より一回り大きい）
 * 置く場所：ページの右下から 16（ナビゲーションバーの分は足す）。タブの画面ではドックのすぐ上の右。
 * expanded = false のときは丸だけになるので、読み上げ用に label をいつも説明に入れる。
 */
@Composable
fun MawaruFab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
) {
    val c = Mw.colors
    ExtendedFloatingActionButton(
        text = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon)) },
        onClick = onClick,
        expanded = expanded,
        // 縮んで丸だけのときも、読み上げでは何のボタンか分かるように
        modifier = if (expanded) modifier else modifier.semantics { contentDescription = label },
        shape = CircleShape,
        containerColor = c.ink,
        contentColor = c.panel,
        elevation = FloatingActionButtonDefaults.elevation(),
    )
}
