package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ドロワー：Material 3 標準の ModalNavigationDrawer（Gmail などと同じ、画面の上に重なって出る形）。
 *
 * 以前は「画面ごと押し出す」形だったが、標準の押し出し型は戻るジェスチャー中にドロワーだけが縮んで
 * 隙間ができ、不自然に見えた。ネイティブを優先して重なる形にする。次の挙動は Android 標準のまま：
 *   - 背景の沈み・タップで閉じる
 *   - 開いているときは指に追従して閉じる（横スワイプ）
 *   - 戻るジェスチャー中は、ドロワーが指に合わせて縮む（予測型戻る）
 * 閉じているときのスワイプで開く操作は切ってある（タブのページの横スワイプとぶつかるため）。開くのはボタンから。
 */
@Composable
fun PushDrawer(
    open: Boolean,
    onClose: () -> Unit,
    drawer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberDrawerState(if (open) DrawerValue.Open else DrawerValue.Closed)

    // 呼び出し側の open と、標準ドロワーの状態を合わせる
    LaunchedEffect(open) {
        if (open) state.open() else state.close()
    }
    // スワイプ・背景タップ・戻る操作で閉じたときは、呼び出し側にも伝える
    val isOpen by rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }.drop(1).collect { if (it == DrawerValue.Closed && isOpen) close() }
    }

    ModalNavigationDrawer(
        drawerState = state,
        gesturesEnabled = state.isOpen,
        scrimColor = Mw.colors.scrim,
        drawerContent = {
            ModalDrawerSheet(
                drawerState = state,
                modifier = Modifier.width(MawaruTokens.Layout.drawerWidth),
                drawerContainerColor = Mw.colors.raised,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) { drawer() }
        },
        content = content,
    )
}
