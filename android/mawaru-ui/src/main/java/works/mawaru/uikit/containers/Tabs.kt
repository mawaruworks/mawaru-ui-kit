package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * 上のタブ。iOS 26 と Material 3 を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   動き … M3：中身を横にスワイプでき、下の線が指に合わせて動く。タップは標準の波紋で、そのタブまでバネで送る
 *   見た目 … 静かに：文字だけのタブ、選んだタブは文字色・ほかは補足の文字色。線は文字色の 3 で角丸。列の下の区切り線はなし
 * 使い分け：同じ一覧の絞り込みは切り替えタブ（MawaruSegmented）、別々の中身（概要・履歴・ファイル）はこのタブ。
 * タブは同じ幅で並べる（2〜4個。それより多い・長いときは別の画面に分ける）。
 */

/** タブの列だけ。下の線は pagerState のページ位置（指で動かしている途中も）に合わせて動く */
@Composable
fun MawaruTabRow(titles: List<String>, pagerState: PagerState, modifier: Modifier = Modifier) {
    require(titles.size in 2..4) { "タブは2〜4個" }
    val scope = rememberCoroutineScope()
    val c = Mw.colors
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / titles.size
        val inset = MawaruTokens.Space.l
        Row(Modifier.fillMaxWidth().semantics { selectableGroup() }) {
            titles.forEachIndexed { i, title ->
                Tab(
                    selected = pagerState.currentPage == i,
                    onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                    modifier = Modifier.weight(1f).height(MawaruTokens.Layout.tabHeight).semantics { role = Role.Tab },
                    selectedContentColor = c.ink,
                    unselectedContentColor = c.inkSub,
                    text = {
                        Text(title, style = MaterialTheme.typography.titleSmall.action, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                )
            }
        }
        // 下の線：ページの位置（currentPage + 途中の割合）をそのまま横の位置にする＝指に追従する
        val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (titles.size - 1).toFloat())
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = tabWidth * position + inset)
                .width(tabWidth - inset * 2)
                .height(MawaruTokens.Layout.tabIndicator)
                .clip(CircleShape)
                .background(c.ink),
        )
    }
}

/** タブの列と、その下の横にスワイプできる中身 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MawaruTabs(
    titles: List<String>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    page: @Composable ColumnScope.(Int) -> Unit,
) {
    Column(modifier) {
        MawaruTabRow(titles, pagerState, Modifier.padding(horizontal = MawaruTokens.Space.s))
        HorizontalPager(pagerState, Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.Top) { i ->
            Column(Modifier.fillMaxWidth()) { page(i) }
        }
    }
}
