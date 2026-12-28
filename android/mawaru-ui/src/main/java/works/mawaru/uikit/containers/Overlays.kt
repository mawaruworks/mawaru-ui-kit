package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import works.mawaru.ui.R
import androidx.compose.ui.res.stringResource

/** ダイアログ：確認・取り返しのつかない操作だけ。ボタンは「実行」と「キャンセル」の2つまで。横に半分ずつ並べる（iOS 寄り） */
@Composable
fun MawaruDialog(
    title: String,
    /** null なら見出しだけ（「このメモを削除しますか？」のように、ひとことで足りるとき） */
    body: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(R.string.cancel),
    destructive: Boolean = false,
) {
    DialogFrame(
        title = title,
        body = body,
        onDismiss = onDismiss,
        buttons = { DialogButtons(confirmLabel, onConfirm, onDismiss, dismissLabel, destructive) },
    )
}

/**
 * 入力付きダイアログ：名前の変更など、1行だけ入力して決めるとき。開くと入力欄にすぐ文字が打てる。
 * 空のあいだは確定できない。ボタンは確認ダイアログと同じ横並び
 */
@Composable
fun MawaruInputDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    body: String? = null,
    placeholder: String? = null,
    dismissLabel: String = stringResource(R.string.cancel),
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    DialogFrame(
        title = title,
        body = body,
        onDismiss = onDismiss,
        extra = {
            MawaruTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = placeholder,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        buttons = { DialogButtons(confirmLabel, onConfirm, onDismiss, dismissLabel, destructive = false, enabled = value.isNotBlank()) },
    )
}

/** 確認系ダイアログのボタン：左＝キャンセル（灰色）、右＝実行（削除は赤い塗り）。M3 標準の Button / FilledTonalButton */
@Composable
private fun DialogButtons(
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String,
    destructive: Boolean,
    enabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
    ) {
        FilledTonalButton(
            onClick = onDismiss,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Mw.colors.fill, contentColor = Mw.colors.ink),
            modifier = Modifier.weight(1f).heightIn(min = MawaruTokens.Layout.dialogButtonHeight),
        ) { Text(dismissLabel, maxLines = 2) }
        // 削除は赤い塗り（灰色の面に赤い文字だとライトで文字のコントラストが足りないため）
        Button(
            onClick = onConfirm,
            enabled = enabled,
            colors = if (destructive) {
                ButtonDefaults.buttonColors(containerColor = Mw.colors.danger, contentColor = Mw.colors.panel)
            } else {
                ButtonDefaults.buttonColors()
            },
            modifier = Modifier.weight(1f).heightIn(min = MawaruTokens.Layout.dialogButtonHeight),
        ) { Text(confirmLabel, maxLines = 2) }
    }
}

/** ダイアログの台：見出し・本文・（入力欄など）・ボタン。ブックの姿勢では折れ目をまたがない位置に出す */
@Composable
private fun DialogFrame(
    title: String,
    body: String?,
    onDismiss: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
    buttons: @Composable () -> Unit,
) {
    // ブック（縦に半開き）では、折れ目をまたがないよう右半分の中央に出す（spec 8）。
    // 標準の AlertDialog は窓の真ん中に固定されるので、ブックのときだけ窓いっぱいの台に同じ見た目のカードを置く
    val book = LocalMawaruWindow.current.book
    val text: @Composable () -> Unit = {
        Column {
            if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            if (extra != null) {
                if (body != null) Spacer(Modifier.height(16.dp))
                extra()
            }
        }
    }
    if (book != null) {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = book.bounds.right)
                    // 幕を触ったら閉じる（標準のダイアログと同じ）
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
                contentAlignment = Alignment.Center,
            ) {
                // 中身は M3 の AlertDialog と同じ寸法（幅 280〜560、内側 24、見出しと本文のあいだ 16、ボタンの上 24）
                Surface(
                    shape = RoundedCornerShape(MawaruTokens.Radius.dialog),
                    color = Mw.colors.raised,
                    modifier = Modifier
                        .padding(MawaruTokens.Space.xl)
                        .widthIn(min = 280.dp, max = 560.dp)
                        .pointerInput(Unit) { detectTapGestures { } },
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = Mw.colors.ink)
                        Spacer(Modifier.height(16.dp))
                        text()
                        Spacer(Modifier.height(24.dp))
                        buttons()
                    }
                }
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MawaruTokens.Radius.dialog),
        containerColor = Mw.colors.raised,
        tonalElevation = 0.dp,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = if (body != null || extra != null) text else null,
        // iOS 寄り：ボタンは横に半分ずつ並べた塗りのボタン（左＝キャンセル、右＝実行）
        confirmButton = buttons,
    )
}

/** 下から出る選択肢の1行。destructive は赤い文字（削除など） */
data class SheetAction(
    val label: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 下から出る選択肢：「共有・複製・削除」など、いくつかの操作から1つ選ぶ（iOS のアクションシート、Android のボトムシートの一覧）。
 * キットの中身の高さのシートに行を並べる。選ぶと、その操作をしてから閉じる。やめるときは × か、外を触るか、下へ引く
 */
@Composable
fun MawaruActionSheet(
    actions: List<SheetAction>,
    onDismiss: () -> Unit,
    title: String = "",
) {
    val nav = rememberSheetNav(Unit)
    MawaruSheet(nav = nav, title = { title }, onDismiss = onDismiss, halfStep = false) {
        actions.forEach { a ->
            val color = if (a.destructive) Mw.colors.danger else Mw.colors.ink
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MawaruTokens.Space.s)
                    .clip(RoundedCornerShape(MawaruTokens.Radius.menuItem))
                    .clickable(role = Role.Button) {
                        a.onClick()
                        nav.close()
                    }
                    .heightIn(min = MawaruTokens.Layout.rowHeight)
                    .padding(horizontal = MawaruTokens.Space.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m),
            ) {
                if (a.icon != null) Icon(a.icon, contentDescription = null, tint = color, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                Text(a.label, style = MaterialTheme.typography.bodyLarge.action, color = color)
            }
        }
    }
}

/** 古い取り消しバー（M3 Snackbar のまま。横幅いっぱい・操作は決まった青）。新しく使うときは UndoBar.kt の [MawaruUndoBar] にする */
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
