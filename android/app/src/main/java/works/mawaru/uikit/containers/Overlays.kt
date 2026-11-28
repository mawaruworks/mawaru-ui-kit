package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.R
import androidx.compose.ui.res.stringResource

/** ダイアログ：確認・取り返しのつかない操作だけ。ボタンは「実行」と「キャンセル」の2つまで。横に半分ずつ並べる（iOS 寄り） */
@Composable
fun MawaruDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(R.string.cancel),
    destructive: Boolean = false,
) {
    // ブック（縦に半開き）では、折れ目をまたがないよう右半分の中央に出す（spec 8）
    val book = LocalMawaruWindow.current.book
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (book != null) Modifier.offset(x = book.bounds.right / 2) else Modifier,
        // 窓いっぱいの台の上で中身だけをずらすため、ブックのときは標準の幅の窓を使わない
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = book == null),
        shape = RoundedCornerShape(MawaruTokens.Radius.dialog),
        containerColor = Mw.colors.raised,
        tonalElevation = 0.dp,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub) },
        // iOS 寄り：ボタンは横に半分ずつ並べた塗りのボタン（左＝キャンセル、右＝実行）。部品は M3 標準の Button / FilledTonalButton
        confirmButton = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Mw.colors.fill, contentColor = Mw.colors.ink),
                    modifier = Modifier.weight(1f).heightIn(min = MawaruTokens.Layout.dialogButtonHeight),
                ) { Text(dismissLabel, maxLines = 2) }
                if (destructive) {
                    // 削除は赤い塗り（灰色の面に赤い文字だとライトで文字のコントラストが足りないため）
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Mw.colors.danger, contentColor = Mw.colors.panel),
                        modifier = Modifier.weight(1f).heightIn(min = MawaruTokens.Layout.dialogButtonHeight),
                    ) { Text(confirmLabel, maxLines = 2) }
                } else {
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).heightIn(min = MawaruTokens.Layout.dialogButtonHeight),
                    ) { Text(confirmLabel, maxLines = 2) }
                }
            }
        },
    )
}

/** 取り消し札：削除の直後に「元に戻す」付きで出る。アクションだけ青 */
@Composable
fun MawaruUndoHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(MawaruTokens.Radius.toast),
            containerColor = Mw.colors.inverse,
            contentColor = Mw.colors.onInverse,
            actionColor = Mw.colors.inverseAccent,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.l),
        )
    }
}
