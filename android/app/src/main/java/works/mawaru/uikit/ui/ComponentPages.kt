package works.mawaru.uikit.ui

import works.mawaru.uikit.containers.MawaruFab
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.uikit.R
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.MawaruBadgedIcon
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruEmptyState
import works.mawaru.uikit.containers.MawaruFilterChip
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruInputChip
import works.mawaru.uikit.containers.MawaruProgressBar
import works.mawaru.uikit.containers.MawaruRangeSlider
import works.mawaru.uikit.containers.MawaruSegmented
import works.mawaru.uikit.containers.MawaruSlider
import works.mawaru.uikit.containers.MawaruSpinner
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * 部品ごとのページ（Components タブの一覧の行から開く）。
 * 新しい部品は、Catalog.kt の ComponentGroups に1行、ここの when に1つ足す。
 * 中身はスクロールする1列。大きい見出しは MawaruFrame がスクロールに合わせて縮める。
 */

/** 部品のページ。key は ComponentGroups の行の key */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentPage(key: String, onBack: () -> Unit) {
    val title = ComponentGroups.flatMap { it.rows }.firstOrNull { it.key == key }?.title ?: key
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }

    Box(Modifier.fillMaxSize()) {
        MawaruFrame(
            title = title,
            topBar = { BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack) },
        ) {
            if (key == "loading") {
                LoadingPage(toast)
            } else if (key == "fab") {
                FabPage()
            } else {
                DemoColumn {
                    when (key) {
                        "buttons" -> ButtonsDemo(toast)
                        "icon-buttons" -> IconButtonsDemo(toast)
                        "switches" -> SwitchesDemo()
                        "checkboxes" -> CheckboxesDemo()
                        "radio-buttons" -> RadioButtonsDemo()
                        "segmented" -> SegmentedDemo()
                        "chips" -> ChipsDemo()
                        "sliders" -> SlidersDemo()
                        "text-fields" -> TextFieldsDemo()
                        "list-rows" -> ListRowsDemo()
                        "badges" -> BadgesDemo()
                        "empty" -> EmptyStatesDemo(toast)
                    }
                }
            }
        }
        MawaruUndoHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = MawaruTokens.Space.l),
        )
    }
}

/** ページの中身：縦にスクロールする1列（下に余白） */
@Composable
private fun DemoColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = MawaruTokens.Space.xxxl),
        content = content,
    )
}

private val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
internal fun Gapped(gap: Boolean = true, content: @Composable () -> Unit) {
    Column(if (gap) Modifier.padding(top = MawaruTokens.Layout.groupGap) else Modifier) { content() }
}

/* ---------- Actions ---------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonsDemo(onToast: (String) -> Unit) {
    val res = LocalResources.current
    SectionLabel(stringResource(R.string.buttons))
    Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s), verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
            MawaruButton(stringResource(R.string.save), onClick = { onToast(res.getString(R.string.saved)) })
            MawaruButton(stringResource(R.string.cancel), onClick = {}, kind = ButtonKind.Secondary)
            MawaruButton(stringResource(R.string.learn_more), onClick = {}, kind = ButtonKind.Plain)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s), verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
            MawaruButton(stringResource(R.string.size_small), onClick = {}, size = ButtonSize.Small, kind = ButtonKind.Secondary)
            MawaruButton(stringResource(R.string.add), onClick = {}, icon = MawaruIcons.Add, kind = ButtonKind.Secondary)
            MawaruButton(stringResource(R.string.delete), onClick = { onToast(res.getString(R.string.deleted)) }, kind = ButtonKind.Destructive, icon = MawaruIcons.Trash)
            MawaruButton(stringResource(R.string.disabled), onClick = {}, enabled = false)
        }
        MawaruButton(stringResource(R.string.continue_), onClick = {}, size = ButtonSize.Large, modifier = Modifier.fillMaxWidth())
    }
    SectionFooter(stringResource(R.string.buttons_footer))
}

@Composable
private fun IconButtonsDemo(onToast: (String) -> Unit) {
    val res = LocalResources.current
    // 上部バーと同じく、地（frame）の上に置いて見せる
    SectionLabel(stringResource(R.string.icon_buttons_alone))
    Row(Modifier.padding(horizontal = MawaruTokens.Space.s), verticalAlignment = Alignment.CenterVertically) {
        BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back)) {}
        BarIcon(MawaruIcons.Search, stringResource(R.string.entry_search)) {}
        BarIcon(MawaruIcons.Close, stringResource(R.string.close)) {}
    }
    SectionLabel(stringResource(R.string.icon_buttons_joined))
    Row(verticalAlignment = Alignment.CenterVertically) {
        BarIconGroup {
            BarIcon(MawaruIcons.Search, stringResource(R.string.entry_search), groupIconShape(0, 2)) {}
            BarIcon(MawaruIcons.MoreVert, stringResource(R.string.more), groupIconShape(1, 2)) {}
        }
        BarIconGroup {
            BarIcon(MawaruIcons.Share, stringResource(R.string.share), groupIconShape(0, 3)) {}
            BarIcon(MawaruIcons.Pencil, stringResource(R.string.rename), groupIconShape(1, 3)) {}
            BarIcon(MawaruIcons.Trash, stringResource(R.string.delete), groupIconShape(2, 3)) { onToast(res.getString(R.string.deleted)) }
        }
    }
    SectionLabel(stringResource(R.string.icon_buttons_text))
    Row(verticalAlignment = Alignment.CenterVertically) {
        BarTextButton(stringResource(R.string.done)) { onToast(res.getString(R.string.saved)) }
        BarTextButton(stringResource(R.string.save), enabled = false) {}
    }
    SectionFooter(stringResource(R.string.icon_buttons_footer))
}

/* ---------- Choose ---------- */

@Composable
private fun SwitchesDemo() {
    var wifi by rememberSaveable { mutableStateOf(true) }
    var dark by rememberSaveable { mutableStateOf(false) }
    var sync by rememberSaveable { mutableStateOf(true) }
    SectionLabel(stringResource(R.string.switches))
    SwitchRow("Wi‑Fi", wifi, { wifi = it }, icon = MawaruIcons.Wifi, shape = groupShape(0, 3))
    Gapped { SwitchRow(stringResource(R.string.dark_theme), dark, { dark = it }, supporting = stringResource(R.string.dark_theme_supporting), icon = MawaruIcons.Moon, shape = groupShape(1, 3)) }
    Gapped { SwitchRow(stringResource(R.string.sync), sync, { sync = it }, icon = MawaruIcons.Refresh, shape = groupShape(2, 3), enabled = false) }
    SectionFooter(stringResource(R.string.switches_footer))
}

@Composable
private fun CheckboxesDemo() {
    var photos by rememberSaveable { mutableStateOf(true) }
    var files by rememberSaveable { mutableStateOf(false) }
    SectionLabel(stringResource(R.string.pick_several))
    CheckRow(stringResource(R.string.photos), photos, { photos = it }, shape = groupShape(0, 2))
    Gapped { CheckRow(stringResource(R.string.files), files, { files = it }, shape = groupShape(1, 2)) }
    SectionFooter(stringResource(R.string.checkboxes_footer))
}

@Composable
private fun RadioButtonsDemo() {
    var size by rememberSaveable { mutableIntStateOf(1) }
    val sizes = listOf(stringResource(R.string.size_small), stringResource(R.string.size_default), stringResource(R.string.size_large))
    SectionLabel(stringResource(R.string.pick_one))
    sizes.forEachIndexed { i, s ->
        Gapped(i > 0) { RadioRow(s, size == i, { size = i }, shape = groupShape(i, sizes.size)) }
    }
    SectionFooter(stringResource(R.string.radio_footer))
}

@Composable
private fun SegmentedDemo() {
    var range by rememberSaveable { mutableIntStateOf(0) }
    SectionLabel(stringResource(R.string.segmented))
    MawaruSegmented(listOf(stringResource(R.string.day), stringResource(R.string.week), stringResource(R.string.month)), selected = range, onSelect = { range = it }, modifier = gutter)
    SectionFooter(stringResource(R.string.segmented_footer))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsDemo() {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var starred by rememberSaveable { mutableStateOf(false) }
    var withFiles by rememberSaveable { mutableStateOf(true) }
    // タグは番号で持ち、表示するときだけ訳す（言語を切り替えても残るように）
    val tagNames = listOf(stringResource(R.string.tag_design), stringResource(R.string.tag_android), stringResource(R.string.tag_motion))
    var tags by rememberSaveable { mutableStateOf(listOf(0, 1, 2)) }
    SectionLabel(stringResource(R.string.chips))
    LazyRow(
        contentPadding = PaddingValues(horizontal = MawaruTokens.Space.l),
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
    ) {
        item { MawaruFilterChip(stringResource(R.string.chip_all), selected = filter == 0, onClick = { filter = 0 }) }
        item { MawaruFilterChip(stringResource(R.string.chip_unread), selected = filter == 1, onClick = { filter = 1 }) }
        item { MawaruFilterChip(stringResource(R.string.chip_starred), selected = starred, onClick = { starred = !starred }) }
        item { MawaruFilterChip(stringResource(R.string.chip_has_files), selected = withFiles, onClick = { withFiles = !withFiles }) }
        item { MawaruFilterChip(stringResource(R.string.chip_offline), selected = false, onClick = {}, enabled = false) }
    }
    FlowRow(
        gutter.padding(top = MawaruTokens.Space.m),
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
        verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
    ) {
        tags.forEach { tag -> MawaruInputChip(tagNames[tag], onRemove = { tags = tags - tag }) }
        if (tags.isEmpty()) MawaruFilterChip(stringResource(R.string.add_tags_back), selected = false, icon = MawaruIcons.Add, onClick = { tags = listOf(0, 1, 2) })
    }
    SectionFooter(stringResource(R.string.chips_footer))
}

@Composable
private fun SlidersDemo() {
    var brightness by rememberSaveable { mutableFloatStateOf(0.6f) }
    var textSize by rememberSaveable { mutableFloatStateOf(2f) }
    var priceFrom by rememberSaveable { mutableFloatStateOf(20f) }
    var priceTo by rememberSaveable { mutableFloatStateOf(80f) }
    SectionLabel(stringResource(R.string.sliders))
    Column(gutter) {
        MawaruSlider(brightness, { brightness = it })
        MawaruSlider(textSize, { textSize = it }, valueRange = 0f..4f, steps = 3)
        Text(
            stringResource(R.string.text_size_value, listOf(stringResource(R.string.size_smallest), stringResource(R.string.size_small), stringResource(R.string.size_default), stringResource(R.string.size_large), stringResource(R.string.size_largest))[textSize.roundToInt()]),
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
            stringResource(R.string.price_range, priceFrom.roundToInt(), priceTo.roundToInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = Mw.colors.inkSub,
        )
    }
    SectionFooter(stringResource(R.string.sliders_footer))
}

/* ---------- Type ---------- */

@Composable
private fun TextFieldsDemo() {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("name@") }
    var note by rememberSaveable { mutableStateOf("") }
    val emailError = email.isNotEmpty() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)
    SectionLabel(stringResource(R.string.text_fields))
    Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
        MawaruTextField(name, { name = it }, label = stringResource(R.string.name), placeholder = stringResource(R.string.your_name))
        MawaruTextField(
            email, { email = it },
            label = stringResource(R.string.email),
            placeholder = "name@example.com",
            error = if (emailError) stringResource(R.string.email_error) else null,
            supporting = stringResource(R.string.email_supporting),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        MawaruTextField(note, { note = it }, label = stringResource(R.string.note), placeholder = stringResource(R.string.write_something_ellipsis), singleLine = false, minLines = 3)
    }
}

/* ---------- Lists ---------- */

@Composable
private fun ListRowsDemo() {
    val sizes = listOf(stringResource(R.string.size_small), stringResource(R.string.size_default), stringResource(R.string.size_large))
    SectionLabel(stringResource(R.string.list_rows))
    PlainRow(stringResource(R.string.language), leading = { RowIcon(MawaruIcons.Language) }, trailing = { RowValue(stringResource(R.string.language_name)) }, shape = groupShape(0, 3), onClick = {})
    Gapped { PlainRow(stringResource(R.string.text_size), leading = { RowIcon(MawaruIcons.Typography) }, trailing = { RowValue(sizes[1]) }, shape = groupShape(1, 3), onClick = {}) }
    Gapped { PlainRow(stringResource(R.string.about), supporting = stringResource(R.string.version, "0.1"), leading = { RowIcon(MawaruIcons.Info) }, trailing = { RowValue(null) }, shape = groupShape(2, 3), onClick = {}) }
    SectionFooter(stringResource(R.string.list_rows_footer))
}

/* ---------- Status ---------- */

@Composable
private fun BadgesDemo() {
    SectionLabel(stringResource(R.string.badges))
    Row(gutter, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xl), verticalAlignment = Alignment.CenterVertically) {
        MawaruBadgedIcon(MawaruIcons.Mail, label = stringResource(R.string.mail), count = 3)
        MawaruBadgedIcon(MawaruIcons.Message, label = stringResource(R.string.messages), count = 128)
        MawaruBadgedIcon(MawaruIcons.Bell, label = stringResource(R.string.notifications), count = null)
        MawaruBadgedIcon(MawaruIcons.User, label = stringResource(R.string.account), count = 0)
    }
    SectionFooter(stringResource(R.string.badges_footer))
}

/**
 * 浮かぶボタン（FAB）：このページだけ、一覧の上に本物の FAB を浮かべる。
 * 一番上と、上へスクロールしたときは文字付きの横長、下へスクロールすると丸に縮む（M3 の決まり）。
 * 押すと一覧の先頭にメモが1つ増える（結果が画面に出るので、知らせの札は出さない）。
 */
@Composable
private fun FabPage() {
    val res = LocalResources.current
    val list = rememberLazyListState()
    var notes by rememberSaveable { mutableStateOf(List(18) { i -> res.getString(R.string.fab_note, 18 - i) }) }
    val expanded by remember { derivedStateOf { list.firstVisibleItemIndex == 0 || list.lastScrolledBackward } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl * 2)) {
            item { SectionLabel(stringResource(R.string.fab_sizes)) }
            item {
                Row(gutter, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l), verticalAlignment = Alignment.CenterVertically) {
                    MawaruFab(MawaruIcons.Pencil, stringResource(R.string.fab_new_note), onClick = {}, expanded = true)
                    MawaruFab(MawaruIcons.Pencil, stringResource(R.string.fab_new_note), onClick = {}, expanded = false)
                }
            }
            item { SectionFooter(stringResource(R.string.fab_footer)) }
            item { SectionLabel(stringResource(R.string.fab_notes)) }
            items(notes.size, key = { notes[it] }) { i ->
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    PlainRow(title = notes[i], leading = { RowIcon(MawaruIcons.Pencil) }, shape = groupShape(i, notes.size), onClick = {})
                }
            }
        }
        MawaruFab(
            MawaruIcons.Pencil,
            stringResource(R.string.fab_new_note),
            onClick = { notes = listOf(res.getString(R.string.fab_note, notes.size + 1)) + notes },
            expanded = expanded,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(MawaruTokens.Space.l),
        )
    }
}

/** 読み込み：このページだけ、引っぱって更新（M3 標準の PullToRefresh。色だけキットに合わせる）ができる */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoadingPage(onToast: (String) -> Unit) {
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val download = rememberInfiniteTransition(label = "download")
    val downloaded by download.animateFloat(0.1f, 0.9f, infiniteRepeatable(tween(4000), RepeatMode.Reverse), label = "downloaded")
    val pull = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { delay(1200); refreshing = false; onToast(res.getString(R.string.up_to_date)) }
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
        DemoColumn {
            SectionLabel(stringResource(R.string.loading))
            Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l), verticalAlignment = Alignment.CenterVertically) {
                    MawaruSpinner()
                    MawaruProgressBar(progress = null, modifier = Modifier.weight(1f))
                }
                MawaruProgressBar(progress = { downloaded })
                MawaruButton(
                    if (saving) stringResource(R.string.saving) else stringResource(R.string.save_changes),
                    onClick = {
                        saving = true
                        scope.launch { delay(1500); saving = false; onToast(res.getString(R.string.saved)) }
                    },
                    loading = saving,
                    kind = ButtonKind.Secondary,
                    icon = MawaruIcons.Check,
                )
            }
            SectionFooter(stringResource(R.string.loading_footer))
            // 引っぱれるよう、画面より少し長くしておく
            Spacer(Modifier.height(480.dp))
        }
    }
}

@Composable
private fun EmptyStatesDemo(onToast: (String) -> Unit) {
    val res = LocalResources.current
    var showError by rememberSaveable { mutableStateOf(false) }
    SectionLabel(stringResource(R.string.empty_error))
    MawaruSegmented(listOf(stringResource(R.string.empty), stringResource(R.string.error)), selected = if (showError) 1 else 0, onSelect = { showError = it == 1 }, modifier = gutter)
    Surface(
        color = Mw.colors.card,
        shape = RoundedCornerShape(MawaruTokens.Radius.group),
        modifier = gutter.padding(top = MawaruTokens.Space.m).fillMaxWidth(),
    ) {
        if (showError) {
            MawaruEmptyState(
                MawaruIcons.WifiOff,
                title = stringResource(R.string.cant_connect),
                body = stringResource(R.string.cant_connect_body),
                actionLabel = stringResource(R.string.try_again),
                onAction = { onToast(res.getString(R.string.connected)) },
            )
        } else {
            MawaruEmptyState(
                MawaruIcons.Inbox,
                title = stringResource(R.string.no_messages),
                body = stringResource(R.string.no_messages_body),
                actionLabel = stringResource(R.string.refresh),
                onAction = { onToast(res.getString(R.string.up_to_date)) },
            )
        }
    }
    SectionFooter(stringResource(R.string.empty_footer))
}
