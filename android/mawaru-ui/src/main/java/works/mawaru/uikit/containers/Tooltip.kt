package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ヒント表示（ツールチップ）。アイコンだけのボタンを長押しすると、上に短い名前の札が出る。
 * iOS の iPhone には標準がないので、Android の標準（M3 の PlainTooltip）のふるまいのまま（spec/README.md の「5.5 基本部品」）。
 * 見た目は取り消しバーと同じ反転色のカプセル。長い説明のリッチ版は使わない（説明はフッターに書く）。
 * 長押しで出たときの触覚も M3 標準のまま（TooltipBox が LongPress を鳴らす）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawaruTooltip(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Mw.colors
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                shape = CircleShape,
                containerColor = c.inverse,
                contentColor = c.onInverse,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xs),
                )
            }
        },
        state = rememberTooltipState(),
        modifier = modifier,
    ) {
        content()
    }
}
