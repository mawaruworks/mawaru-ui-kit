package works.mawaru.uikit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import works.mawaru.uikit.containers.BarTitle
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.R
import androidx.compose.ui.res.stringResource

/* ---------- ページ：タブは隠し、入力欄だけ残す ---------- */

@Composable
fun PageScreen(onBack: () -> Unit) {
    MawaruFrame(
        title = stringResource(R.string.page),
        topBar = {
            BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack)
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.xl),
        ) {
            Text(stringResource(R.string.page_heading), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(MawaruTokens.Space.m))
            Text(
                stringResource(R.string.page_body),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(MawaruTokens.Space.xl))
            listOf(
                stringResource(R.string.page_rule_1),
                stringResource(R.string.page_rule_2),
                stringResource(R.string.page_rule_3),
                stringResource(R.string.page_rule_4),
                stringResource(R.string.page_rule_5),
            ).forEach {
                Text(
                    "• $it",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(vertical = MawaruTokens.Space.xs),
                )
            }
        }
    }
}

/* ---------- 全画面シート ---------- */

/**
 * 書きかけの中身。画面の外（MainActivity）で持つと、折りたたみを開いて全画面シートが中央のフォームシートに
 * 変わっても（またはその逆でも）、書きかけが消えない（spec 4）
 */
class EditorDraft {
    val title = mutableStateOf("")
    val body = mutableStateOf("")
    fun clear() {
        title.value = ""
        body.value = ""
    }
}

@Composable
fun EditorScreen(onClose: () -> Unit, draft: EditorDraft = remember { EditorDraft() }) {
    var title by draft.title
    var body by draft.body
    var confirmDiscard by remember { mutableStateOf(false) }
    val dirty = title.isNotEmpty() || body.isNotEmpty()
    val requestClose: () -> Unit = {
        if (dirty) {
            confirmDiscard = true
        } else {
            onClose()
        }
    }
    BackHandler(enabled = dirty) { confirmDiscard = true }

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.Close, stringResource(R.string.close), onClick = requestClose)
            BarTitle(stringResource(R.string.new_note))
            BarTextButton(stringResource(R.string.save), enabled = dirty, onClick = onClose)
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.l),
        ) {
            BareField(title, { title = it }, stringResource(R.string.title), MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(MawaruTokens.Space.m))
            BareField(body, { body = it }, stringResource(R.string.write_something), MaterialTheme.typography.bodyLarge)
        }
    }

    if (confirmDiscard) {
        // 全画面シートの上のダイアログ＝重ねてよい唯一の例外
        MawaruDialog(
            title = stringResource(R.string.discard_title),
            body = stringResource(R.string.discard_body),
            confirmLabel = stringResource(R.string.discard),
            destructive = true,
            onConfirm = {
                confirmDiscard = false
                onClose()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

/** 枠も下線もない入力欄 */
@Composable
private fun BareField(value: String, onChange: (String) -> Unit, placeholder: String, style: TextStyle) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
        if (value.isEmpty()) Text(placeholder, style = style, color = Mw.colors.inkSub)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = style.copy(color = Mw.colors.ink),
            cursorBrush = SolidColor(Mw.colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
