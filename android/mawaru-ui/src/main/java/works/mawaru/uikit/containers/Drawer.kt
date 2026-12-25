package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ドロワー：ページの上に重なって出る形（Claude の Android アプリの最新版と同じ）。
 *
 * Material 3 標準の ModalNavigationDrawer をそのまま使う。
 *   - ドロワーは左から重なって入ってくる。幅 360dp で、右に少しだけ後ろのページがのぞく
 *   - ドロワーの右端の上下の角は、端末の画面の角と同じ丸さ（左端は画面の端にくっつくので角なし）
 *   - 後ろのページは、開き具合に合わせて奥へ下がる：少し縮んで角が丸くなる（Backdrop.kt の recede。中心を軸に縮める）。
 *     暗さは標準の幕（最大 25%）。幕のタップで閉じる
 *   - 勢いよく開いて行き過ぎた分は、左端を付けたまま横に引き伸ばす（はがれて見えないように）
 *   - 指に 1:1 で追従して開閉する。離した位置と速さで開閉が決まる（標準のまま）。戻る操作でも閉じる
 *   - 戻るジェスチャー中にドロワーだけが縮む動き（ドロワー単体の予測型戻る）は使わない（隙間ができて見えるため）
 */
@Composable
fun PushDrawer(
    open: Boolean,
    onClose: () -> Unit,
    onOpen: () -> Unit = {},
    /** 後ろのページを奥へ下げるか。スマホの幅だけ（広い画面では幕で暗くするだけ。spec 8） */
    recede: Boolean = true,
    drawer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberDrawerState(if (open) DrawerValue.Open else DrawerValue.Closed)
    val width = MawaruTokens.Layout.drawerWidth
    val widthPx = with(LocalDensity.current) { width.toPx() }

    // 呼び出し側の open と、標準ドロワーの状態を合わせる
    LaunchedEffect(open) {
        if (open) state.open() else state.close()
    }
    // スワイプ・タップ・戻る操作で開閉したときは、呼び出し側にも伝える
    val isOpen by rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    val opened by rememberUpdatedState(onOpen)
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }.drop(1).collect {
            if (it == DrawerValue.Closed && isOpen) close()
            if (it == DrawerValue.Open && !isOpen) opened()
        }
    }

    // 開き具合（0〜1）。指に追従して、後ろのページの縮みと角丸も変わる
    val fraction = {
        val o = state.currentOffset
        if (o.isNaN() || widthPx <= 0f) 0f else (1f + o / widthPx).coerceIn(0f, 1f)
    }
    val corner = deviceBottomCorners(0.dp, fallback = MawaruTokens.Radius.sheet).second

    ModalNavigationDrawer(
        drawerState = state,
        gesturesEnabled = true,
        scrimColor = Mw.colors.scrim.copy(alpha = maxOf(Mw.colors.scrim.alpha, 0.25f)),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(width)
                    // 勢いよく開いて行き過ぎた分は、ドロワーが右へずれて左端がはがれる（めくれて見える）のではなく、
                    // 左端を画面の端に付けたまま、その分だけ横に引き伸ばす（M3 の標準ドロワーと同じ考え方）
                    .graphicsLayer {
                        val o = state.currentOffset
                        val over = if (o.isNaN() || widthPx <= 0f) 0f else o.coerceAtLeast(0f)
                        translationX = -over
                        scaleX = 1f + over / widthPx
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
                drawerShape = RoundedCornerShape(topEnd = corner, bottomEnd = corner),
                drawerContainerColor = Mw.colors.frame,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) { drawer() }
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .recede({ if (recede) fraction() else 0f }, origin = TransformOrigin(0.5f, 0.5f)),
        ) { content() }
    }
}
