package works.mawaru.uikit.containers

import androidx.compose.ui.unit.Dp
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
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
 * [floatingDock] を渡すと、中身の上に重ねて下中央に浮かべる（[MawaruFloatingDock]）。bottomDock とはどちらか一方
 *
 * [title] を渡すと、上部バーは Pixel の設定アプリと同じ「縮む見出し」になる（Material 3 の大きい上部バーと同じ動き）：
 *   - いちばん上では、左上のアイコンの段の下に大きいタイトル
 *   - 中身を上へスクロールすると、大きいタイトルの段が指に合わせて縮みながら薄くなり、
 *     縮みきる手前で左上のアイコンの横に小さいタイトルが現れる
 *   - 下へスクロールしていちばん上に戻ると、大きいタイトルがまた出てくる
 *   縮み方・指を離したあとの吸い付き・はじいたときの勢いは、標準の exitUntilCollapsedScrollBehavior のまま
 * [leadingIcon] は上部バーの左端にアイコン（戻るなど）があるか。false なら小さいタイトルはアイコン分を空けず、大きいタイトルと同じ左端に出る
 * [titleStart] は大きいタイトルの左端。既定は一覧の行の文字の左端（32）。中身がカードや絵の並びで左端が違う画面では、その左端に合わせて渡す
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawaruFrame(
    topBar: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    leadingIcon: Boolean = true,
    titleStart: Dp = MawaruTokens.Space.l * 2,
    bottomDock: (@Composable () -> Unit)? = null,
    floatingDock: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val L = MawaruTokens.Layout
    val density = LocalDensity.current
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state = behavior.state
    val largePx = with(density) { L.largeTitleHeight.toPx() }
    SideEffect { if (state.heightOffsetLimit != -largePx) state.heightOffsetLimit = -largePx }
    // 高さが低い窓（スマホの横向き・Flip の外画面・テーブルトップの半分）では、大きいタイトルを最初から縮めておく。
    // いちばん上までスクロールで戻せば、いつも通り大きいタイトルが出る（spec 8）
    val low = LocalMawaruWindow.current.low
    LaunchedEffect(low, title != null) {
        if (low && title != null) {
            state.heightOffsetLimit = -largePx
            state.heightOffset = -largePx
        }
    }
    // 0 = 大きいタイトルが出ている、1 = 縮みきった
    val collapsed = { if (title == null) 1f else state.collapsedFraction }
    // 見えないとき（透明）は文字そのものを置かない（読み上げや文字の検査に、見えない文字が混ざらないように）
    val showSmall by remember(title) { derivedStateOf { title != null && collapsed() > 0.5f } }
    val showLarge by remember(title) { derivedStateOf { title != null && collapsed() < 0.6f } }

    Column(
        modifier
            .fillMaxSize()
            .background(Mw.colors.frame)
            .statusBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(L.barHeight)) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = MawaruTokens.Space.s),
                verticalAlignment = Alignment.CenterVertically,
                content = topBar,
            )
            if (title != null && showSmall) {
                // 縮みきる手前（後半）で、左上のアイコンの横に小さいタイトルが現れる
                Text(
                    title,
                    style = Mw.barTitle,
                    color = Mw.colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        // 左にアイコンがあれば、その右から 16 空ける（入力画面の BarTitle と同じ位置）。
                        // 左にアイコンがない画面（タブのトップなど）では、アイコン分を空けずに大きいタイトルと同じ左端（32）にそろえる
                        .padding(
                            start = if (leadingIcon) MawaruTokens.Space.s * 2 + L.iconButton + MawaruTokens.Space.l else titleStart,
                            end = L.iconButton * 2 + MawaruTokens.Space.l,
                        )
                        .graphicsLayer { alpha = ((collapsed() - 0.5f) / 0.5f).coerceIn(0f, 1f) },
                )
            }
        }
        if (title != null) {
            // 大きいタイトルの段：スクロールに合わせて高さが縮み、前半で薄くなる
            Box(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val h = (largePx + state.heightOffset).coerceAtLeast(0f).roundToInt()
                        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = largePx.roundToInt()))
                        layout(placeable.width, h) { placeable.place(0, h - placeable.height) }
                    }
                    .clipToBounds(),
            ) {
                Box(Modifier.fillMaxWidth().height(L.largeTitleHeight)) {
                    if (showLarge) Text(
                        title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = MawaruTokens.Type.displaySize,
                            lineHeight = MawaruTokens.Type.displayLine,
                        ),
                        color = Mw.colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            // 一覧の行の文字の左端（カードの外 16 ＋ 中 16）にそろえる
                            .padding(start = titleStart, end = MawaruTokens.Space.xl, bottom = MawaruTokens.Space.l)
                            .graphicsLayer { alpha = (1f - collapsed() / 0.6f).coerceIn(0f, 1f) },
                    )
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (title != null) Modifier.nestedScroll(behavior.nestedScrollConnection) else Modifier)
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
                if (floatingDock != null) {
                    // 浮かぶドック：中身の上に重ねて、下中央（ナビゲーションバーの上 16）に浮かべる
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = L.floatingDockMargin),
                    ) { floatingDock() }
                }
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
        style = Mw.barTitle,
        color = Mw.colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = MawaruTokens.Space.s),
    )
}
