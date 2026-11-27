package works.mawaru.uikit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens

/** Components タブ：基本部品（ボタン・入力欄・切り替え・一覧の行）の見本 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComponentsTab(onToast: (String) -> Unit, startAtEnd: Boolean = false, onOpenPickers: () -> Unit = {}) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEnd) 12 else 0)
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("name@") }
    var note by rememberSaveable { mutableStateOf("") }
    var wifi by rememberSaveable { mutableStateOf(true) }
    var dark by rememberSaveable { mutableStateOf(false) }
    var sync by rememberSaveable { mutableStateOf(true) }
    var photos by rememberSaveable { mutableStateOf(true) }
    var files by rememberSaveable { mutableStateOf(false) }
    var size by rememberSaveable { mutableIntStateOf(1) }
    val sizes = listOf("Small", "Default", "Large")
    val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)
    val emailError = email.isNotEmpty() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
        // ---------- ボタン ----------
        item { SectionLabel("Buttons") }
        item {
            Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s), verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
                    MawaruButton("Save", onClick = { onToast("Saved") })
                    MawaruButton("Cancel", onClick = {}, kind = ButtonKind.Secondary)
                    MawaruButton("Learn more", onClick = {}, kind = ButtonKind.Plain)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s), verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
                    MawaruButton("Small", onClick = {}, size = ButtonSize.Small, kind = ButtonKind.Secondary)
                    MawaruButton("Add", onClick = {}, icon = MawaruIcons.Add, kind = ButtonKind.Secondary)
                    MawaruButton("Delete", onClick = { onToast("Deleted") }, kind = ButtonKind.Destructive, icon = MawaruIcons.Trash)
                    MawaruButton("Disabled", onClick = {}, enabled = false)
                }
                MawaruButton("Continue", onClick = {}, size = ButtonSize.Large, modifier = Modifier.fillMaxWidth())
            }
        }
        item { SectionFooter("Capsule shape on both platforms. 44 tall by default, 52 for the main action at the bottom.") }

        // ---------- 入力欄 ----------
        item { SectionLabel("Text fields") }
        item {
            Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                MawaruTextField(name, { name = it }, label = "Name", placeholder = "Your name")
                MawaruTextField(
                    email, { email = it },
                    label = "Email",
                    placeholder = "name@example.com",
                    error = if (emailError) "Enter a full email address" else null,
                    supporting = "We only use this to sign in",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                MawaruTextField(note, { note = it }, label = "Note", placeholder = "Write something…", singleLine = false, minLines = 3)
            }
        }

        // ---------- 切り替え ----------
        item { SectionLabel("Switches") }
        item { SwitchRow("Wi‑Fi", wifi, { wifi = it }, icon = MawaruIcons.Wifi, shape = groupShape(0, 3)) }
        item { Gapped { SwitchRow("Dark theme", dark, { dark = it }, supporting = "Follows the system when off", icon = MawaruIcons.Moon, shape = groupShape(1, 3)) } }
        item { Gapped { SwitchRow("Sync", sync, { sync = it }, icon = MawaruIcons.Refresh, shape = groupShape(2, 3), enabled = false) } }
        item { SectionFooter("Tap anywhere on the row. The switch itself keeps Android’s motion.") }

        item { SectionLabel("Pick several") }
        item { CheckRow("Photos", photos, { photos = it }, shape = groupShape(0, 2)) }
        item { Gapped { CheckRow("Files", files, { files = it }, shape = groupShape(1, 2)) } }

        item { SectionLabel("Pick one") }
        sizes.forEachIndexed { i, s ->
            item { Gapped(i > 0) { RadioRow(s, size == i, { size = i }, shape = groupShape(i, sizes.size)) } }
        }

        // ---------- 一覧の行 ----------
        item { SectionLabel("List rows") }
        item { PlainRow("Language", leading = { RowIcon(MawaruIcons.Language) }, trailing = { RowValue("English") }, shape = groupShape(0, 3), onClick = {}) }
        item { Gapped { PlainRow("Text size", leading = { RowIcon(MawaruIcons.Typography) }, trailing = { RowValue(sizes[size]) }, shape = groupShape(1, 3), onClick = {}) } }
        item { Gapped { PlainRow("About", supporting = "Version 0.1", leading = { RowIcon(MawaruIcons.Info) }, trailing = { RowValue(null) }, shape = groupShape(2, 3), onClick = {}) } }
        item { SectionFooter("Value and › on the right, like iOS Settings. Cards grouped like Pixel Settings.") }

        // ---------- ピッカー（別のページ：ui/PickersScreen.kt） ----------
        item { SectionLabel("More") }
        item { PlainRow("Pickers", supporting = "Choose, long lists, date, time, wheel, stepper", trailing = { RowValue(null) }, shape = groupShape(0, 1), onClick = onOpenPickers) }
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun Gapped(gap: Boolean = true, content: @Composable () -> Unit) {
    Column(if (gap) Modifier.padding(top = MawaruTokens.Layout.groupGap) else Modifier) { content() }
}
