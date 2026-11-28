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
import works.mawaru.uikit.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource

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
    val res = LocalResources.current
    val sizes = listOf(stringResource(R.string.size_small), stringResource(R.string.size_default), stringResource(R.string.size_large))
    // 第2弾（チップ・バッジ・切り替えタブ・スライダー・読み込み・空の状態）
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var starred by rememberSaveable { mutableStateOf(false) }
    var withFiles by rememberSaveable { mutableStateOf(true) }
    // タグは番号で持ち、表示するときだけ訳す（言語を切り替えても残るように）
    val tagNames = listOf(stringResource(R.string.tag_design), stringResource(R.string.tag_android), stringResource(R.string.tag_motion))
    var tags by rememberSaveable { mutableStateOf(listOf(0, 1, 2)) }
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
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
        // ---------- ボタン ----------
        item { SectionLabel(stringResource(R.string.buttons)) }
        item {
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
        }
        item { SectionFooter(stringResource(R.string.buttons_footer)) }

        // ---------- 入力欄 ----------
        item { SectionLabel(stringResource(R.string.text_fields)) }
        item {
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

        // ---------- 切り替え ----------
        item { SectionLabel(stringResource(R.string.switches)) }
        item { SwitchRow("Wi‑Fi", wifi, { wifi = it }, icon = MawaruIcons.Wifi, shape = groupShape(0, 3)) }
        item { Gapped { SwitchRow(stringResource(R.string.dark_theme), dark, { dark = it }, supporting = stringResource(R.string.dark_theme_supporting), icon = MawaruIcons.Moon, shape = groupShape(1, 3)) } }
        item { Gapped { SwitchRow(stringResource(R.string.sync), sync, { sync = it }, icon = MawaruIcons.Refresh, shape = groupShape(2, 3), enabled = false) } }
        item { SectionFooter(stringResource(R.string.switches_footer)) }

        item { SectionLabel(stringResource(R.string.pick_several)) }
        item { CheckRow(stringResource(R.string.photos), photos, { photos = it }, shape = groupShape(0, 2)) }
        item { Gapped { CheckRow(stringResource(R.string.files), files, { files = it }, shape = groupShape(1, 2)) } }

        item { SectionLabel(stringResource(R.string.pick_one)) }
        sizes.forEachIndexed { i, s ->
            item { Gapped(i > 0) { RadioRow(s, size == i, { size = i }, shape = groupShape(i, sizes.size)) } }
        }

        // ---------- チップ ----------
        item { SectionLabel(stringResource(R.string.chips)) }
        item {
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
        }
        item {
            FlowRow(
                gutter.padding(top = MawaruTokens.Space.m),
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
                verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
            ) {
                tags.forEach { tag -> MawaruInputChip(tagNames[tag], onRemove = { tags = tags - tag }) }
                if (tags.isEmpty()) MawaruFilterChip(stringResource(R.string.add_tags_back), selected = false, icon = MawaruIcons.Add, onClick = { tags = listOf(0, 1, 2) })
            }
        }
        item { SectionFooter(stringResource(R.string.chips_footer)) }

        // ---------- バッジ ----------
        item { SectionLabel(stringResource(R.string.badges)) }
        item {
            Row(gutter, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xl), verticalAlignment = Alignment.CenterVertically) {
                MawaruBadgedIcon(MawaruIcons.Mail, label = stringResource(R.string.mail), count = 3)
                MawaruBadgedIcon(MawaruIcons.Message, label = stringResource(R.string.messages), count = 128)
                MawaruBadgedIcon(MawaruIcons.Bell, label = stringResource(R.string.notifications), count = null)
                MawaruBadgedIcon(MawaruIcons.User, label = stringResource(R.string.account), count = 0)
            }
        }
        item { SectionFooter(stringResource(R.string.badges_footer)) }

        // ---------- 切り替えタブ ----------
        item { SectionLabel(stringResource(R.string.segmented)) }
        item { MawaruSegmented(listOf(stringResource(R.string.day), stringResource(R.string.week), stringResource(R.string.month)), selected = range, onSelect = { range = it }, modifier = gutter) }
        item { SectionFooter(stringResource(R.string.segmented_footer)) }

        // ---------- スライダー ----------
        item { SectionLabel(stringResource(R.string.sliders)) }
        item {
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
        }
        item { SectionFooter(stringResource(R.string.sliders_footer)) }

        // ---------- 読み込み ----------
        item { SectionLabel(stringResource(R.string.loading)) }
        item {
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
        }
        item { SectionFooter(stringResource(R.string.loading_footer)) }

        // ---------- 空の状態 ----------
        item { SectionLabel(stringResource(R.string.empty_error)) }
        item {
            MawaruSegmented(listOf(stringResource(R.string.empty), stringResource(R.string.error)), selected = if (showError) 1 else 0, onSelect = { showError = it == 1 }, modifier = gutter)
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
        }
        item { SectionFooter(stringResource(R.string.empty_footer)) }

        // ---------- 一覧の行 ----------
        item { SectionLabel(stringResource(R.string.list_rows)) }
        item { PlainRow(stringResource(R.string.language), leading = { RowIcon(MawaruIcons.Language) }, trailing = { RowValue(stringResource(R.string.language_name)) }, shape = groupShape(0, 3), onClick = {}) }
        item { Gapped { PlainRow(stringResource(R.string.text_size), leading = { RowIcon(MawaruIcons.Typography) }, trailing = { RowValue(sizes[size]) }, shape = groupShape(1, 3), onClick = {}) } }
        item { Gapped { PlainRow(stringResource(R.string.about), supporting = stringResource(R.string.version, "0.1"), leading = { RowIcon(MawaruIcons.Info) }, trailing = { RowValue(null) }, shape = groupShape(2, 3), onClick = {}) } }
        item { SectionFooter(stringResource(R.string.list_rows_footer)) }

        // ---------- ピッカー（別のページ：ui/PickersScreen.kt） ----------
        item { SectionLabel(stringResource(R.string.more_section)) }
        item { PlainRow(stringResource(R.string.pickers), supporting = stringResource(R.string.pickers_supporting), trailing = { RowValue(null) }, shape = groupShape(0, 2), onClick = onOpenPickers) }
        // フォーム（用途別の入力欄、別のページ：ui/FormsScreen.kt）
        item { Gapped { PlainRow(stringResource(R.string.forms), supporting = stringResource(R.string.forms_supporting), trailing = { RowValue(null) }, shape = groupShape(1, 2), onClick = onOpenForms) } }
    }
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun Gapped(gap: Boolean = true, content: @Composable () -> Unit) {
    Column(if (gap) Modifier.padding(top = MawaruTokens.Layout.groupGap) else Modifier) { content() }
}
