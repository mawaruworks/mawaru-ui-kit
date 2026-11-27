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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ドロワー：上に重ねず、画面ごと押し出す。
 *
 * Material 3 の DismissibleNavigationDrawer（押し出し型の標準ドロワー）をそのまま使う。
 * そのため次の挙動は Android 標準のまま：
 *   - 指に追従して開く・閉じる（横スワイプ、途中で離すと速さと位置で開閉が決まる）
 *   - 戻るジェスチャー中は、ドロワーが指に合わせて縮む（予測型戻る）
 *   - TalkBack では「閉じる」操作が付く
 * キットで足しているのは、押し出された側を薄く沈めて、タップで閉じられるようにすることだけ。
 */
@Composable
fun PushDrawer(
    open: Boolean,
    onClose: () -> Unit,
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
    // スワイプや戻る操作で閉じたときは、呼び出し側にも伝える
    val isOpen by rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }.drop(1).collect { if (it == DrawerValue.Closed && isOpen) close() }
    }

    DismissibleNavigationDrawer(
        drawerState = state,
        drawerContent = {
            DismissibleDrawerSheet(
                drawerState = state,
                modifier = Modifier.width(width),
                drawerShape = RectangleShape,
                drawerContainerColor = Mw.colors.frame,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) { drawer() }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            content()
            // 開き具合（0〜1）。指に追従して沈みも変わる
            val fraction = {
                val o = state.currentOffset
                if (o.isNaN() || widthPx <= 0f) 0f else (1f + o / widthPx).coerceIn(0f, 1f)
            }
            if (state.targetValue == DrawerValue.Open || state.currentValue == DrawerValue.Open || fraction() > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fraction() }
                        .background(Mw.colors.scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { scope.launch { state.close() } },
                )
            }
        }
    }
}
