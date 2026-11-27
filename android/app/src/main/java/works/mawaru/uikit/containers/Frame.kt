package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 面の2層構造。
 *   frame（薄いグレー）… ステータスバーと上部バー
 *   panel（白・上角丸）… 中身。下部ドックもパネルの中に置く
 */
@Composable
fun MawaruFrame(
    topBar: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    bottomDock: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(Mw.colors.frame)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(MawaruTokens.Layout.barHeight)
                .padding(horizontal = MawaruTokens.Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = topBar,
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(
                    RoundedCornerShape(
                        topStart = MawaruTokens.Radius.panel,
                        topEnd = MawaruTokens.Radius.panel,
                    ),
                )
                .background(Mw.colors.panel),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize(), content = content)
            }
            if (bottomDock != null) {
                Box(Modifier.navigationBarsPadding()) { bottomDock() }
            }
        }
    }
}

/** 上部バーのタイトル：小さく、左寄せ */
@Composable
fun RowScope.BarTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = Mw.colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = MawaruTokens.Space.s),
    )
}
