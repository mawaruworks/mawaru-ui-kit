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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.uikit.containers.MawaruBadgedIcon
import works.mawaru.uikit.containers.MawaruEmptyState
import works.mawaru.uikit.containers.MawaruFilterChip
import works.mawaru.uikit.containers.MawaruInputChip
import works.mawaru.uikit.containers.MawaruProgressBar
import works.mawaru.uikit.containers.MawaruSegmented
import works.mawaru.uikit.containers.MawaruRangeSlider
import works.mawaru.uikit.containers.MawaruSlider
import works.mawaru.uikit.containers.MawaruSpinner
import works.mawaru.uikit.theme.Mw

/** Components タブ：基本部品（ボタン・入力欄・切り替え・チップ・バッジ・切り替えタブ・スライダー・読み込み・空の状態・一覧の行）の見本 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ComponentsTab(onToast: (String) -> Unit, startAtEnd: Boolean = false, startAt: Int = 0, onOpenPickers: () -> Unit = {}, onOpenForms: () -> Unit = {}) {
    // startAt / startAtEnd は色の検査（ContrastTest）で途中や下の方を描くため
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEnd) 999 else startAt)
    val scope = rememberCoroutineScope()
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
    // 第2弾（チップ・バッジ・切り替えタブ・スライダー・読み込み・空の状態）
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var starred by rememberSaveable { mutableStateOf(false) }
    var withFiles by rememberSaveable { mutableStateOf(true) }
    var tags by rememberSaveable { mutableStateOf(listOf("Design", "Android", "Motion")) }
    var range by rememberSaveable { mutableIntStateOf(0) }
    var brightness by rememberSaveable { mutableFloatStateOf(0.6f) }
    var textSize by rememberSaveable { mutableFloatStateOf(2f) }
    var priceFrom by rememberSaveable { mutableFloatStateOf(20f) }
    var priceTo by rememberSaveable { mutableFloatStateOf(80f) }
    var saving by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }
    val download = rememberInfiniteTransition(label = "download")
    val downloaded by download.animateFloat(0.1f, 0.9f, infiniteRepeatable(tween(4000), RepeatMode.Reverse), label = "downloaded")
    val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)
    val emailError = email.isNotEmpty() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)

    // 引っぱって更新（M3 標準の PullToRefresh。色だけキットに合わせる）
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { delay(1200); refreshing = false; onToast("Up to date") }
        },
        state = pull,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pull,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = Mw.colors.raised,
                color = Mw.colors.ink,
            )
        },
    ) {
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

        // ---------- チップ ----------
        item { SectionLabel("Chips") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = MawaruTokens.Space.l),
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
            ) {
                item { MawaruFilterChip("All", selected = filter == 0, onClick = { filter = 0 }) }
                item { MawaruFilterChip("Unread", selected = filter == 1, onClick = { filter = 1 }) }
                item { MawaruFilterChip("Starred", selected = starred, onClick = { starred = !starred }) }
                item { MawaruFilterChip("Has files", selected = withFiles, onClick = { withFiles = !withFiles }) }
                item { MawaruFilterChip("Offline", selected = false, onClick = {}, enabled = false) }
            }
        }
        item {
            FlowRow(
                gutter.padding(top = MawaruTokens.Space.m),
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
                verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
            ) {
                tags.forEach { tag -> MawaruInputChip(tag, onRemove = { tags = tags - tag }) }
                if (tags.isEmpty()) MawaruFilterChip("Add tags back", selected = false, icon = MawaruIcons.Add, onClick = { tags = listOf("Design", "Android", "Motion") })
            }
        }
        item { SectionFooter("Filled, no outline. Selected chips turn ink with a check. Tap a tag to remove it.") }

        // ---------- バッジ ----------
        item { SectionLabel("Badges") }
        item {
            Row(gutter, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xl), verticalAlignment = Alignment.CenterVertically) {
                MawaruBadgedIcon(MawaruIcons.Mail, label = "Mail", count = 3)
                MawaruBadgedIcon(MawaruIcons.Message, label = "Messages", count = 128)
                MawaruBadgedIcon(MawaruIcons.Bell, label = "Notifications", count = null)
                MawaruBadgedIcon(MawaruIcons.User, label = "Account", count = 0)
            }
        }
        item { SectionFooter("Blue, not red: red is only for deleting. A dot when the number doesn’t matter.") }

        // ---------- 切り替えタブ ----------
        item { SectionLabel("Segmented control") }
        item { MawaruSegmented(listOf("Day", "Week", "Month"), selected = range, onSelect = { range = it }, modifier = gutter) }
        item { SectionFooter("Tap or slide your finger across. A light tick at each step.") }

        // ---------- スライダー ----------
        item { SectionLabel("Sliders") }
        item {
            Column(gutter) {
                MawaruSlider(brightness, { brightness = it })
                MawaruSlider(textSize, { textSize = it }, valueRange = 0f..4f, steps = 3)
                Text(
                    "Text size: ${listOf("Smallest", "Small", "Default", "Large", "Largest")[textSize.roundToInt()]}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mw.colors.inkSub,
                )
                MawaruRangeSlider(
                    priceFrom..priceTo,
                    { r -> priceFrom = r.start; priceTo = r.endInclusive },
                    valueRange = 0f..200f,
                    steps = 19,
                    modifier = Modifier.padding(top = MawaruTokens.Space.m),
                )
                Text(
                    "Price: \$${priceFrom.roundToInt()} – \$${priceTo.roundToInt()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mw.colors.inkSub,
                )
            }
        }
        item { SectionFooter("Same shape as Pixel’s brightness slider. No dots: stepped sliders snap and tick at each step.") }

        // ---------- 読み込み ----------
        item { SectionLabel("Loading") }
        item {
            Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l), verticalAlignment = Alignment.CenterVertically) {
                    MawaruSpinner()
                    MawaruProgressBar(progress = null, modifier = Modifier.weight(1f))
                }
                MawaruProgressBar(progress = { downloaded })
                MawaruButton(
                    if (saving) "Saving" else "Save changes",
                    onClick = {
                        saving = true
                        scope.launch { delay(1500); saving = false; onToast("Saved") }
                    },
                    loading = saving,
                    kind = ButtonKind.Secondary,
                    icon = MawaruIcons.Check,
                )
            }
        }
        item { SectionFooter("Pull down anywhere on this page to refresh.") }

        // ---------- 空の状態 ----------
        item { SectionLabel("Empty and error states") }
        item {
            MawaruSegmented(listOf("Empty", "Error"), selected = if (showError) 1 else 0, onSelect = { showError = it == 1 }, modifier = gutter)
        }
        item {
            Surface(
                color = Mw.colors.card,
                shape = RoundedCornerShape(MawaruTokens.Radius.group),
                modifier = gutter.padding(top = MawaruTokens.Space.m).fillMaxWidth(),
            ) {
                if (showError) {
                    MawaruEmptyState(
                        MawaruIcons.WifiOff,
                        title = "Can’t connect",
                        body = "Check your connection and try again.",
                        actionLabel = "Try again",
                        onAction = { onToast("Connected") },
                    )
                } else {
                    MawaruEmptyState(
                        MawaruIcons.Inbox,
                        title = "No messages yet",
                        body = "New messages will show up here.",
                        actionLabel = "Refresh",
                        onAction = { onToast("Up to date") },
                    )
                }
            }
        }
        item { SectionFooter("Same layout as iOS’s “content unavailable” view. Errors don’t use red.") }

        // ---------- 一覧の行 ----------
        item { SectionLabel("List rows") }
        item { PlainRow("Language", leading = { RowIcon(MawaruIcons.Language) }, trailing = { RowValue("English") }, shape = groupShape(0, 3), onClick = {}) }
        item { Gapped { PlainRow("Text size", leading = { RowIcon(MawaruIcons.Typography) }, trailing = { RowValue(sizes[size]) }, shape = groupShape(1, 3), onClick = {}) } }
        item { Gapped { PlainRow("About", supporting = "Version 0.1", leading = { RowIcon(MawaruIcons.Info) }, trailing = { RowValue(null) }, shape = groupShape(2, 3), onClick = {}) } }
        item { SectionFooter("Value and › on the right, like iOS Settings. Cards grouped like Pixel Settings.") }

        // ---------- ピッカー（別のページ：ui/PickersScreen.kt） ----------
        item { SectionLabel("More") }
        item { PlainRow("Pickers", supporting = "Choose, long lists, date, time, wheel, stepper", trailing = { RowValue(null) }, shape = groupShape(0, 2), onClick = onOpenPickers) }
        // フォーム（用途別の入力欄、別のページ：ui/FormsScreen.kt）
        item { Gapped { PlainRow("Forms", supporting = "Email, password, phone, address, card, code", trailing = { RowValue(null) }, shape = groupShape(1, 2), onClick = onOpenForms) } }
    }
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun Gapped(gap: Boolean = true, content: @Composable () -> Unit) {
    Column(if (gap) Modifier.padding(top = MawaruTokens.Layout.groupGap) else Modifier) { content() }
}
