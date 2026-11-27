package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** ダイアログ：確認・取り返しのつかない操作だけ。ボタンは「実行」と「キャンセル」の2つまで */
@Composable
fun MawaruDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MawaruTokens.Radius.dialog),
        containerColor = Mw.colors.raised,
        tonalElevation = 0.dp,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) Mw.colors.danger else Mw.colors.ink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, color = Mw.colors.inkSub) }
        },
    )
}

/** メニュー：押した場所から出る。3〜7項目。背景は沈めない */
@Composable
fun MawaruMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<String>,
    onSelect: (Int) -> Unit,
    destructiveIndex: Int? = null,
) {
    require(items.size in 3..7) { "メニューは3〜7項目" }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MawaruTokens.Radius.menu),
        containerColor = Mw.colors.raised,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp, // 背景を沈めない器なので、ごく薄い影で境目だけ出す
    ) {
        items.forEachIndexed { i, label ->
            DropdownMenuItem(
                text = {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (i == destructiveIndex) Mw.colors.danger else Mw.colors.ink,
                    )
                },
                onClick = { onSelect(i) },
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.xs),
            )
        }
    }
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
