package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DismissibleDrawerSheet
import androidx.compose.material3.DismissibleNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ドロワー：画面ごと押し出す形（Claude の Android アプリと同じ）。
 *
 * Material 3 標準の DismissibleNavigationDrawer をそのまま使う。
 *   - ドロワーは画面の左端にくっついて一緒に動く（ずれる速さの差はない）。幅 360dp で、右に約 52dp だけ中身が残る
 *   - 押し出された中身は、開き具合に合わせて沈み（最大 25%）、少し縮んで角が丸くなる（iOS の全画面シートの背景と同じ。
 *     縮む割合は tokens の layout.backdropScale でシートと共通、角は端末の画面の角と同じ丸さ）。タップで閉じる
 *   - 開いているときは指に 1:1 で追従して閉じる。離した位置と速さで開閉が決まる（標準のまま）
 *   - 戻る操作でも閉じる。以前は戻るジェスチャー中にドロワーだけが縮んで隙間ができていたので、
 *     その縮む動き（ドロワー単体の予測型戻る）は使わない
 *   - 閉じているときも、中身を右へスワイプすると指に 1:1 でついて開く（Claude と同じ。標準のまま）
 *     タブの中身の横スワイプはなくしたので、ぶつからない
 */
@Composable
fun PushDrawer(
    open: Boolean,
    onClose: () -> Unit,
    onOpen: () -> Unit = {},
    drawer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberDrawerState(if (open) DrawerValue.Open else DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val width = MawaruTokens.Layout.drawerWidth
    val widthPx = with(LocalDensity.current) { width.toPx() }

    // 呼び出し側の open と、標準ドロワーの状態を合わせる
    LaunchedEffect(open) {
        if (open) state.open() else state.close()
    }
    // スワイプ・タップ・戻る操作で閉じたときは、呼び出し側にも伝える
    val isOpen by rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    val opened by rememberUpdatedState(onOpen)
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }.drop(1).collect {
            if (it == DrawerValue.Closed && isOpen) close()
            if (it == DrawerValue.Open && !isOpen) opened()
        }
    }

    DismissibleNavigationDrawer(
        drawerState = state,
        gesturesEnabled = true,
        drawerContent = {
            DismissibleDrawerSheet(
                modifier = Modifier.width(width),
                drawerShape = RectangleShape,
                drawerContainerColor = Mw.colors.frame,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) { drawer() }
        },
    ) {
        // 開き具合（0〜1）。指に追従して、沈み・縮み・角丸も変わる
        val fraction = {
            val o = state.currentOffset
            if (o.isNaN() || widthPx <= 0f) 0f else (1f + o / widthPx).coerceIn(0f, 1f)
        }
        // 押し出された中身は、iOS の全画面シートの背景と同じく少し縮んで角が丸くなる（シートと同じ値）。
        // 左端を軸に縮めるので、ドロワーとのすき間はできない
        val corner = with(LocalDensity.current) { deviceBottomCorners(0.dp, fallback = MawaruTokens.Radius.sheet).first.toPx() }
        val backdrop = MawaruTokens.Layout.backdropScale
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val f = fraction()
                    val s = 1f - (1f - backdrop) * f
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    shape = RoundedCornerShape(corner * f)
                    clip = f > 0f
                },
        ) {
            content()
            if (state.targetValue == DrawerValue.Open || state.currentValue == DrawerValue.Open || fraction() > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fraction() }
                        .background(Mw.colors.scrim.copy(alpha = maxOf(Mw.colors.scrim.alpha, 0.25f)))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { scope.launch { state.close() } },
                )
            }
        }
    }
}
