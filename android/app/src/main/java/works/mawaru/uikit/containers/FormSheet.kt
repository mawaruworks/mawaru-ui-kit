package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 中央のフォームシート（iPad の form sheet）：幅 600 以上の窓で、全画面シート（作成・編集）の代わりに使う（spec 4）。
 *
 *   - 幅は最大 640、上下は 48 ずつ空ける（高さは最大 880）。角はキットのシートと同じ 38
 *   - 後ろのページは縮めず、薄いグレー（黒 16%）に沈めるだけ
 *   - 外をタップしても閉じない（書きかけを守るため）。戻る操作は中身（書きかけなら破棄の確認）に任せる
 *   - ブック（縦に半開き）では、右半分の中央に出す（折れ目をまたがない）
 */
@Composable
fun MawaruFormSheet(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val win = LocalMawaruWindow.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        // 幕の濃さをキットの値（黒 16%）にそろえる
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dim = Mw.colors.scrim.alpha
        SideEffect { window?.setDimAmount(dim) }
        val L = MawaruTokens.Layout
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(start = win.book?.bounds?.right ?: 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            val h = (maxHeight - L.formSheetMargin * 2).coerceAtMost(880.dp)
            Box(
                Modifier
                    .padding(horizontal = MawaruTokens.Space.l)
                    .widthIn(max = L.sheetMaxWidth)
                    .fillMaxWidth()
                    .height(h)
                    .clip(RoundedCornerShape(MawaruTokens.Radius.sheet)),
            ) { content() }
        }
    }
}
