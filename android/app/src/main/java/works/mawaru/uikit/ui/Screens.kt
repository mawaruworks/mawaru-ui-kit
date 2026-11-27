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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import works.mawaru.uikit.containers.MawaruDock
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/* ---------- ページ：タブは隠し、入力欄だけ残す ---------- */

@Composable
fun PageScreen(onBack: () -> Unit) {
    MawaruFrame(
        topBar = {
            BarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            BarTitle("Page")
        },
        bottomDock = {
            MawaruDock(tabs = CatalogTabs, selected = 0, onSelect = {}, status = null, badges = emptySet(), showTabs = false)
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.xl),
        ) {
            Text("For going one level deeper", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(MawaruTokens.Space.m))
            Text(
                "Swipe in from the screen edge and the previous screen peeks out under your finger (predictive back)." +
                    "Let go halfway to stay, or pull all the way to go back.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(MawaruTokens.Space.xl))
            listOf(
                "Pages enter from the side. Only full-screen sheets come from below",
                "Top left is always “Back”. Never ×",
                "Inside a page, hide the tabs and keep only the input field",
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

@Composable
fun EditorScreen(onClose: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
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
            BarIcon(Icons.Filled.Close, "Close", requestClose)
            BarTitle("New note")
            TextButton(onClick = onClose, enabled = dirty) {
                Text("Save", color = if (dirty) Mw.colors.ink else Mw.colors.inkFaint)
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.l),
        ) {
            BareField(title, { title = it }, "Title", MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(MawaruTokens.Space.m))
            BareField(body, { body = it }, "Write something", MaterialTheme.typography.bodyLarge)
        }
    }

    if (confirmDiscard) {
        // 全画面シートの上のダイアログ＝重ねてよい唯一の例外
        MawaruDialog(
            title = "Discard this draft?",
            body = "Unsaved changes will be lost.",
            confirmLabel = "Discard",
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
        if (value.isEmpty()) Text(placeholder, style = style, color = Mw.colors.inkFaint)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = style.copy(color = Mw.colors.ink),
            cursorBrush = SolidColor(Mw.colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
