package works.mawaru.uikit.ui

import works.mawaru.uikit.theme.action
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ripple
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DisplayMode
import androidx.compose.animation.Crossfade
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.SheetCircleButton
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.containers.MenuItem
import works.mawaru.uikit.containers.MenuSlide
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.rememberMenuSlide
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.containers.slideToSelect
import works.mawaru.uikit.theme.Clock
import works.mawaru.uikit.theme.Keyboard
import works.mawaru.uikit.theme.Calendar
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Minus
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.theme.Selector
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import works.mawaru.ui.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import works.mawaru.uikit.theme.MawaruMotion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import kotlin.math.sin
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/*
 * ピッカー（選ぶ部品）。iOS 26 と Material 3 Expressive の見比べ（spec/README.md の 5.6）から決めた形。
 *   選ぶ（3〜7個）… 「値 ⇅」を押すとキットのメニュー（iOS 26 式）。今の値に ✓
 *   長い一覧    … 「値 ›」を押すとシートの中にラジオの行。選んだらすぐ閉じる。16個以上は検索欄つき
 *   日付・期間・時刻 … 中身は Material 3 の部品そのもの（月の横スワイプ・年の一覧・キーボード入力は Android のまま）。
 *                  見出しと Cancel / OK は外し、シートのヘッダーの × と ✓ に任せる
 *   ホイール    … iOS の形（5行・真ん中の帯）。吸い付きは Compose 標準のスナップ、行をまたぐと軽い触覚
 *   ステッパー  … − と ＋ のつながったボタングループ。長押しで連続
 */

// 表示の言語（アプリごとの言語を切り替えると Locale.getDefault() も変わる）に合わせた書き方
private val japanese get() = Locale.getDefault().language == "ja"
private val EnDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
private val EnShortDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val EnTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val JaDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.JAPANESE)
private val JaShortDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.JAPANESE)
private val JaTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm", Locale.JAPANESE)
private val DateFormat get() = if (japanese) JaDateFormat else EnDateFormat
private val ShortDateFormat get() = if (japanese) JaShortDateFormat else EnShortDateFormat
private val TimeFormat get() = if (japanese) JaTimeFormat else EnTimeFormat

/** M3 の日付ピッカーが使う「UTC のその日の 0 時」のミリ秒 */
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
fun LocalDate.formatted(): String = format(DateFormat)
fun LocalTime.formatted(): String = format(TimeFormat)

/** 期間の表示。同じ年なら年は終わりにだけ付ける（Jul 1 – Jul 17, 2026） */
fun formatRange(start: LocalDate, end: LocalDate): String =
    if (start.year == end.year) "${start.format(ShortDateFormat)} – ${end.formatted()}" else "${start.formatted()} – ${end.formatted()}"

/* ---------- 選ぶ（3〜7個）：iOS のポップアップボタン ＋ キットのメニュー ---------- */

/** 行の右：今の値と ⇅（押すとメニューで選び直せる印。iOS のポップアップボタン） */
@Composable
fun SelectValue(value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs)) {
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkSub, maxLines = 1)
        Icon(MawaruIcons.Selector, contentDescription = null, tint = Mw.colors.inkSub, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
    }
}

/**
 * 選ぶためのメニュー。中身はキットのメニュー（ボタンに重ねて開く・押したまま滑らせて選べる）で、
 * 今の値の項目にだけ右に ✓ を付ける（メニューのアイコンは右、の決まりのまま）。3〜7個まで
 */
@Composable
fun SelectMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    slide: MenuSlide = rememberMenuSlide(),
) {
    MawaruMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        slide = slide,
        items = options.mapIndexed { i, o -> MenuItem(o, icon = if (i == selected) MawaruIcons.Check else null) },
        onSelect = onSelect,
    )
}

/**
 * 一覧の行の形の「選ぶ」。行のどこを押してもメニューが開き、メニューは右の値に重ねて出る。
 * 値の上は長押しのまま滑らせて選ぶこともできる
 */
@Composable
fun SelectRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    icon: ImageVector? = null,
    shape: Shape? = null,
) {
    var open by remember { mutableStateOf(false) }
    val slide = rememberMenuSlide()
    PlainRow(
        title = title,
        leading = icon?.let { { RowIcon(it) } },
        trailing = {
            Box(Modifier.slideToSelect(slide, openOnMove = false) { open = true }) {
                SelectValue(options[selected])
                SelectMenu(open, { open = false }, options, selected, { i -> onSelect(i); open = false }, slide)
            }
        },
        shape = shape,
        onClick = { open = true },
    )
}

/**
 * 入力欄の形の「選ぶ」（フォームの中で使う）。見た目はキットの入力欄と同じ面・高さで、右に ⇅。
 * Android の Exposed dropdown に当たるが、メニューは欄の下ではなく欄に重ねて出す（キットのメニューの決まり）
 */
@Composable
fun SelectField(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    val slide = rememberMenuSlide()
    val c = Mw.colors
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.action,
                color = c.inkSub,
                modifier = Modifier.padding(start = MawaruTokens.Space.l, bottom = MawaruTokens.Space.s),
            )
        }
        Box(Modifier.slideToSelect(slide, openOnMove = false) { open = true }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MawaruTokens.Layout.fieldHeight)
                    .clip(RoundedCornerShape(MawaruTokens.Radius.field))
                    .background(c.field)
                    .clickable(role = Role.DropdownList, onClickLabel = label) { open = true }
                    .padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(options[selected], style = MaterialTheme.typography.bodyLarge.action, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1)
                Icon(MawaruIcons.Selector, contentDescription = null, tint = c.inkSub, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
            }
            SelectMenu(open, { open = false }, options, selected, { i -> onSelect(i); open = false }, slide)
        }
    }
}

/* ---------- 値のピル（iOS の compact 形の日付・時刻） ---------- */

/** 行の右に置く、今の値の小さな面。押すと（行ごと）シートで選び直す */
@Composable
fun ValuePill(text: String) {
    Box(
        Modifier
            .heightIn(min = MawaruTokens.Layout.pill)
            .clip(CircleShape)
            .background(Mw.colors.fill)
            .padding(horizontal = MawaruTokens.Space.m),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge.action, color = Mw.colors.ink, maxLines = 1)
    }
}

/* ---------- 長い一覧から選ぶ：シートの中のラジオの行 ---------- */

/**
 * 8個以上から1つ選ぶシート。行を押すと選んで、そのまま閉じる（iOS と同じく確定ボタンなし）。
 * ふだんは中身の高さのシート（8行を超えたら中でスクロール）。[searchable]（初期は16個以上）なら上に検索欄を置き、
 * そのときだけ「半分・全画面」の2段のシート
 */
@Composable
fun ListPickerSheet(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    searchable: Boolean = options.size >= 16,
) {
    val nav = rememberSheetNav(Unit)
    var query by remember { mutableStateOf("") }
    val pick: (Int) -> Unit = { i ->
        onSelect(i)
        nav.close()
    }
    // 検索のある長い一覧だけ「半分・全画面」の2段のシート。それ以外は中身の高さのシートで、長ければ中でスクロール
    MawaruSheet(nav = nav, title = { title }, onDismiss = onDismiss, detents = searchable, halfStep = false) {
        if (!searchable) {
            LazyColumn(Modifier.heightIn(max = MawaruTokens.Layout.rowHeight * 8)) {
                itemsIndexed(options) { i, o -> RadioRow(o, i == selected, { pick(i) }) }
            }
        } else {
            val shown = remember(query, options) {
                options.withIndex().filter { query.isBlank() || it.value.contains(query.trim(), ignoreCase = true) }
            }
            Column(Modifier.fillMaxSize()) {
                MawaruTextField(
                    query, { query = it },
                    placeholder = stringResource(R.string.search),
                    modifier = Modifier.padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.l, bottom = MawaruTokens.Space.s),
                )
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = MawaruTokens.Space.xl)) {
                    itemsIndexed(shown, key = { _, it -> it.index }) { _, o ->
                        RadioRow(o.value, o.index == selected, { pick(o.index) })
                    }
                    if (shown.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.no_results),
                                style = MaterialTheme.typography.bodyLarge.action,
                                color = Mw.colors.inkSub,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = MawaruTokens.Space.xl),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 行の形の入口：右に「値 ›」。押したら [ListPickerSheet] を開く */
@Composable
fun ListPickerRow(title: String, value: String, onClick: () -> Unit, icon: ImageVector? = null, shape: Shape? = null) {
    PlainRow(
        title = title,
        leading = icon?.let { { RowIcon(it) } },
        trailing = { RowValue(value) },
        shape = shape,
        onClick = onClick,
    )
}

/* ---------- 日付・期間・時刻：中身は Material 3、器はキットのシート ---------- */

/** 日付・期間の色。選んだ日は文字色の丸、今日は細い輪、期間の帯は fill。青は使わない */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun pickerDateColors(): DatePickerColors {
    val c = Mw.colors
    return DatePickerDefaults.colors(
        containerColor = c.raised,
        titleContentColor = c.inkSub,
        headlineContentColor = c.ink,
        weekdayContentColor = c.inkSub,
        subheadContentColor = c.inkSub,
        navigationContentColor = c.ink,
        yearContentColor = c.ink,
        currentYearContentColor = c.ink,
        selectedYearContentColor = c.panel,
        selectedYearContainerColor = c.ink,
        dayContentColor = c.ink,
        selectedDayContentColor = c.panel,
        selectedDayContainerColor = c.ink,
        todayContentColor = c.ink,
        todayDateBorderColor = c.ink,
        dayInSelectionRangeContainerColor = c.fill,
        dayInSelectionRangeContentColor = c.ink,
        dividerColor = c.fill,
    )
}

/**
 * 日付を1つ選ぶシート。中身は M3 の DatePicker（月の横スワイプ・年の一覧は標準のまま）。
 * 確定ボタンはなく、日を押したらそれで決まり、そのままシートが閉じる（長い一覧の [ListPickerSheet] と同じ）。
 * 右上の確定の場所には「カレンダー ⇔ 数字で入力」の切り替えを置く。入力のときは、日付を打ち終えて正しい日になった時点で閉じる。
 * 上の大きな見出しと Cancel / OK、M3 の見出しの中の切り替えは外す。
 * [latest]：これより後の日は薄くして選べなくする（付き合った日など、もう来た日だけを聞くとき）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerSheet(
    title: String,
    selected: LocalDate?,
    onConfirm: (LocalDate) -> Unit,
    latest: LocalDate? = null,
    onDismiss: () -> Unit,
) {
    val nav = rememberSheetNav(Unit)
    val selectable = remember(latest) {
        if (latest == null) DatePickerDefaults.AllDates else object : SelectableDates {
            private val last = latest.toPickerMillis()
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= last
            override fun isSelectableYear(year: Int) = year <= latest.year
        }
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = selected?.toPickerMillis(), selectableDates = selectable)
    val pick by rememberUpdatedState(onConfirm)
    // 選んだ日が変わったら（最初の値は除く）決めて閉じる。押した丸が塗られるのを一瞬見せてから閉じる
    LaunchedEffect(state) {
        snapshotFlow { state.selectedDateMillis }
            .drop(1)
            .filterNotNull()
            .collect { ms ->
                pick(ms.toPickerDate())
                delay(DatePickCloseDelayMs)
                nav.close()
            }
    }
    val input = state.displayMode == DisplayMode.Input
    MawaruSheet(
        nav = nav,
        title = { title },
        onDismiss = onDismiss,
        halfStep = false,
        trailing = {
            {
                SheetCircleButton(
                    onClick = { state.displayMode = if (input) DisplayMode.Picker else DisplayMode.Input },
                ) {
                    Crossfade(input, animationSpec = MawaruMotion.effects(), label = "date-mode-icon") { typing ->
                        Icon(
                            if (typing) MawaruIcons.Calendar else MawaruIcons.Keyboard,
                            contentDescription = stringResource(if (typing) R.string.use_calendar else R.string.type_date),
                            modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon),
                        )
                    }
                }
            }
        },
    ) {
        DatePicker(
            state = state,
            colors = pickerDateColors(),
            title = null,
            headline = null,
            showModeToggle = false,
        )
    }
}

/** 日を押してから閉じ始めるまで。選んだ丸が塗られるのが見える長さ（短いエフェクトの動き 1 つぶん） */
private const val DatePickCloseDelayMs = 150L

/**
 * 期間（始まりと終わり）を選ぶシート。M3 の DateRangePicker（月が縦に続く）を、
 * 決まった高さのシートに入れ、月はその中でスクロールする。ヘッダーの真ん中に選んでいる期間、✓ は両方決まってから
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerSheet(
    start: LocalDate?,
    end: LocalDate?,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val res = LocalResources.current
    val nav = rememberSheetNav(Unit)
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = start?.toPickerMillis(),
        initialSelectedEndDateMillis = end?.toPickerMillis(),
    )
    MawaruSheet(
        nav = nav,
        title = {
            val s = state.selectedStartDateMillis?.toPickerDate()
            val e = state.selectedEndDateMillis?.toPickerDate()
            when {
                s != null && e != null -> formatRange(s, e)
                s != null -> "${s.formatted()} – …"
                else -> res.getString(R.string.select_dates)
            }
        },
        onDismiss = onDismiss,
        halfStep = false,
        confirm = {
            val s = state.selectedStartDateMillis
            val e = state.selectedEndDateMillis
            if (s != null && e != null) ({ onConfirm(s.toPickerDate(), e.toPickerDate()) }) else null
        },
    ) {
        DateRangePicker(
            state = state,
            colors = pickerDateColors(),
            title = null,
            headline = null,
            showModeToggle = false,
            // 月は中で縦にスクロールする。シートはこの高さで止まる（2か月ほど見える）
            modifier = Modifier.height(MawaruTokens.Layout.rowHeight * 8),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun pickerTimeColors(): TimePickerColors {
    val c = Mw.colors
    return TimePickerDefaults.colors(
        clockDialColor = c.fill,
        clockDialSelectedContentColor = c.panel,
        clockDialUnselectedContentColor = c.ink,
        selectorColor = c.ink,
        containerColor = c.raised,
        periodSelectorBorderColor = c.track,
        periodSelectorSelectedContainerColor = c.ink,
        periodSelectorUnselectedContainerColor = Color.Transparent,
        periodSelectorSelectedContentColor = c.panel,
        periodSelectorUnselectedContentColor = c.inkSub,
        timeSelectorSelectedContainerColor = c.ink,
        timeSelectorUnselectedContainerColor = c.fill,
        timeSelectorSelectedContentColor = c.panel,
        timeSelectorUnselectedContentColor = c.ink,
    )
}

/**
 * 時刻を選ぶシート。中身は M3 の TimePicker（文字盤）で、下のボタンで数字を打つ形（TimeInput）に切り替えられる。
 * 確定 ✓ はシートのヘッダー
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerSheet(
    title: String,
    selected: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val nav = rememberSheetNav(Unit)
    val state = rememberTimePickerState(initialHour = selected.hour, initialMinute = selected.minute, is24Hour = false)
    var typing by remember { mutableStateOf(false) }
    MawaruSheet(
        nav = nav,
        title = { title },
        onDismiss = onDismiss,
        halfStep = false,
        confirm = { { onConfirm(LocalTime.of(state.hour, state.minute)) } },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = MawaruTokens.Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
        ) {
            if (typing) {
                TimeInput(state = state, colors = pickerTimeColors())
            } else {
                TimePicker(state = state, colors = pickerTimeColors())
            }
            MawaruButton(
                if (typing) stringResource(R.string.use_dial) else stringResource(R.string.type_time),
                onClick = { typing = !typing },
                kind = ButtonKind.Secondary,
                size = ButtonSize.Small,
                icon = if (typing) MawaruIcons.Clock else MawaruIcons.Keyboard,
            )
        }
    }
}

/* ---------- ホイール：iOS の円筒、Android の吸い付き ---------- */

/*
 * 寸法は iOS の UIPickerView に合わせる：高さ 216・行 36（文字 22、普通の太さ）・行の間 18°。
 * 円筒の半径は約 115 で、枠の上下の端では行が約 70° まで回り込み、ほとんど真横に寝て見える。
 * 一覧は円筒の真横（90°）まで行を置き、枠からはみ出た分は枠で切る。
 */
/** 隣り合う行が円筒の上で何度ずつ離れているか。18° なら真ん中から上下 5 行で真横（90°）になる */
private const val WheelStepDegrees = 18f
/** 枠の高さ（行数）。iOS と同じ 216（行 36 の 6 行ぶん） */
private const val WheelHeightRows = 6f
/** 一覧をまっすぐ並べたときの行数：真ん中の上下に、円筒の真横まで届く 5 行ずつ */
private const val WheelLinearRows = 11
/** はじいたあとの減り方（指数の減速）。0.5 で、iOS のスクロールの標準の減速（1 ミリ秒ごとに 0.998 倍）とほぼ同じ長さで回る */
private const val WheelFriction = 0.5f
private const val WheelLoopRepeat = 1000
private val WheelStepRadians = Math.toRadians(WheelStepDegrees.toDouble()).toFloat()

/** 円筒の半径：1 行ぶんの弧の長さが行の高さになる半径 */
private val wheelRadius get() = MawaruTokens.Layout.wheelRow / WheelStepRadians
private val wheelHeight get() = MawaruTokens.Layout.wheelRow * WheelHeightRows

/**
 * ホイールの枠。真ん中の行に fill の角丸の帯を敷き、
 * 中に [WheelColumn] を横に並べる（所要時間なら 時間・分）。帯はすべての列をまたぐ（iOS と同じ）
 */
@Composable
fun MawaruWheels(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val rowH = MawaruTokens.Layout.wheelRow
    Box(modifier.fillMaxWidth().height(wheelHeight).clipToBounds(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MawaruTokens.Space.s)
                .height(rowH)
                .clip(RoundedCornerShape(MawaruTokens.Radius.wheelBand))
                .background(Mw.colors.fill),
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = MawaruTokens.Space.l),
            horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * ホイールの1列。iOS の UIPickerView と同じく、行は円筒の表面に貼ってあり、真ん中から離れるほど
 * 奥へ回り込んで（X 軸で傾き、遠近で縮む）上下の端へ向かって詰まっていく。
 * 指で回すと指についてきて、はじくと iOS と同じくらい長く惰性で回り、摩擦で止まりながら弾まずに行へ吸い付く。
 * 行が真ん中を通るたびに軽い触覚（SegmentFrequentTick）。止まったら [onSelect]。[loop] で端がつながる（時・分）。
 * 文字は真ん中ほど濃く（ink）、離れるほど補足の文字色（inkSub）。どちらも背景に対して 4.5 以上。
 * 読み上げでは列が1つの「調整できる値」になり、次・前の操作で1つずつ動く（iOS のホイールと同じ扱い）。
 */
@Composable
fun RowScope.WheelColumn(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    weight: Float = 1f,
    loop: Boolean = false,
    textAlign: TextAlign = TextAlign.Center,
) {
    val n = items.size
    val count = if (loop) n * WheelLoopRepeat else n
    val base = if (loop) (WheelLoopRepeat / 2) * n else 0
    val state = rememberLazyListState(initialFirstVisibleItemIndex = base + selected)
    // はじいたあとは iOS と同じくらい長く惰性で回り、摩擦で止まりながら最後の行へ弾まずに吸い付く
    val effects = MawaruMotion.effects<Float>()
    val fling = remember(state) {
        snapFlingBehavior(
            snapLayoutInfoProvider = SnapLayoutInfoProvider(state, SnapPosition.Start),
            decayAnimationSpec = exponentialDecay(frictionMultiplier = WheelFriction),
            snapAnimationSpec = effects,
        )
    }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val rowH = MawaruTokens.Layout.wheelRow
    val rowPx = with(density) { rowH.toPx() }
    val radiusPx = with(density) { wheelRadius.toPx() }
    val center by remember { derivedStateOf { state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0 } }
    val current by rememberUpdatedState(selected)
    val ink = Mw.colors.ink
    val inkSub = Mw.colors.inkSub
    val nextLabel = stringResource(R.string.next)
    val previousLabel = stringResource(R.string.previous)
    // その行が真ん中から何行ぶん上（−）・下（＋）にあるか。描くときに読むので、回してもその行は作り直さない
    val rowOffset: (Int) -> Float = { index -> index - (state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / rowPx) }
    val report by rememberUpdatedState(onSelect)

    // 行が真ん中を通るたびに軽い触覚（指で回しているあいだと、離したあとの勢いの間だけ）
    LaunchedEffect(state) {
        snapshotFlow { center }.drop(1).collect { if (state.isScrollInProgress) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
    }
    // 止まったら選んだ値を知らせる
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.drop(1).collect { scrolling ->
            if (!scrolling) {
                val i = center.mod(n)
                if (i != current) report(i)
            }
        }
    }
    // 外から値が変わったら（ステッパーなど）、近い方の行へ回す
    LaunchedEffect(selected) {
        if (!state.isScrollInProgress && center.mod(n) != selected) {
            val diff = (selected - center.mod(n)).let { d -> if (loop && abs(d) > n / 2) d - n * Integer.signum(d) else d }
            state.animateScrollToItem((center + diff).coerceIn(0, count - 1))
        }
    }

    val step: (Int) -> Boolean = { d ->
        val target = center + d
        if (target in 0 until count) {
            scope.launch { state.animateScrollToItem(target); report(target.mod(n)) }
            true
        } else false
    }
    // まっすぐ並べた一覧（スクロール・はじき・吸い付きはこちらが受け持つ）の各行を、
    // 円筒の上の高さへ置き直して（offset：置く位置ごと動かすので、読み上げや色の検査も実際の位置を見る）傾ける
    LazyColumn(
        state = state,
        flingBehavior = fling,
        contentPadding = PaddingValues(vertical = rowH * (WheelLinearRows / 2)),
        modifier = modifier
            .weight(weight)
            .requiredHeight(rowH * WheelLinearRows)
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = items[selected]
                customActions = listOf(
                    CustomAccessibilityAction(nextLabel) { step(1) },
                    CustomAccessibilityAction(previousLabel) { step(-1) },
                )
            },
    ) {
        items(count) { index ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(rowH)
                    // 行ごとの文字は読み上げに出さない（列全体が1つの値として読まれる）
                    .clearAndSetSemantics {}
                    // 円筒の上の高さへ置き直す（まっすぐ並べた位置との差だけずらす）
                    .offset {
                        val d = rowOffset(index)
                        val theta = (d * WheelStepRadians).coerceIn(-HalfPi, HalfPi)
                        IntOffset(0, (radiusPx * sin(theta) - d * rowPx).roundToInt())
                    }
                    .graphicsLayer {
                        val theta = (rowOffset(index) * WheelStepRadians).coerceIn(-HalfPi, HalfPi)
                        // 上の行は上の辺が、下の行は下の辺が奥へ倒れる
                        rotationX = -Math.toDegrees(theta.toDouble()).toFloat()
                        // 遠近は強めに（iOS のように、倒れた行は横幅も縮む）
                        cameraDistance = 3f * radiusPx
                    },
                contentAlignment = when (textAlign) {
                    TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
                    TextAlign.Start, TextAlign.Left -> Alignment.CenterStart
                    else -> Alignment.Center
                },
            ) {
                BasicText(
                    items[index.mod(n)],
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal, textAlign = textAlign),
                    color = { lerp(ink, inkSub, abs(rowOffset(index)).coerceAtMost(1f)) },
                    maxLines = 1,
                )
            }
        }
    }
}

private const val HalfPi = (Math.PI / 2).toFloat()

/* ---------- ステッパー：− 値 ＋ ---------- */

/** 長押しで連続して動き始めるまで（Android の長押しと同じ 0.4 秒） */
private const val StepperRepeatDelayMs = 400L

/** 連続の間隔：はじめはゆっくり、押し続けるほど速く（iOS の UIStepper と同じ考え方） */
private fun stepperInterval(steps: Int): Long = when {
    steps < 5 -> 160L
    steps < 15 -> 90L
    else -> 45L
}

/**
 * 1ずつ増やす・減らす。− 値 ＋ を、つながったボタングループ（上部バーのボタンと同じ高さ 44）に並べ、値は真ん中。
 * - 押す：離したときに1つ動く（ふつうのボタンと同じ）。指が動いたら取り消し（一覧のスクロールで値が変わらない）
 * - 長押し：0.4 秒後から連続して動き、押し続けるほど速くなる。連続中は1つごとに軽い触覚、端に当たったら Reject の触覚で止まる
 * - 端：その向きのボタンは淡くなって押せない（もう片方は押せる）
 * - 値：増えると下から、減ると上から入れ替わる。幅は一番大きい値に合わせて固定（桁が増えてもボタンが動かない）
 */
@Composable
fun MawaruStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    label: String = "",
) {
    // 連続中は再描画を待たずに次の値を出せるよう、いまの値を手元にも持つ
    val current = remember { intArrayOf(value) }
    current[0] = value
    val change by rememberUpdatedState(onValueChange)
    val first by rememberUpdatedState(range.first)
    val last by rememberUpdatedState(range.last)
    fun step(delta: Int): StepResult {
        val next = current[0] + delta
        if (next < first || next > last) return StepResult.Blocked
        current[0] = next
        change(next)
        return if (next == first || next == last) StepResult.ReachedEnd else StepResult.Moved
    }
    val digits = maxOf(range.first.toString().length, range.last.toString().length)
    // − 値 ＋ を1つのつながったボタングループに（外側だけ丸く、内側は小さく丸める）。値は真ん中の面に
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Layout.groupGap)) {
        RepeatButton(MawaruIcons.Minus, stringResource(R.string.decrease, label).trim(), enabled = value > range.first, shape = groupIconShape(0, 3)) { step(-1) }
        Box(
            Modifier
                .height(MawaruTokens.Layout.iconButton)
                .width(MawaruTokens.Layout.iconButton + MawaruTokens.Space.s + MawaruTokens.Space.s * (digits - 2).coerceAtLeast(0))
                .clip(groupIconShape(1, 3))
                .background(Mw.colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically(MawaruMotion.spatialFast()) { if (up) it else -it } + fadeIn(MawaruMotion.effectsFast())) togetherWith
                        (slideOutVertically(MawaruMotion.spatialFast()) { if (up) -it else it } + fadeOut(MawaruMotion.effectsFast())) using
                        SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "stepper value",
            ) { shown ->
                Text(
                    shown.toString(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    color = Mw.colors.ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
        RepeatButton(MawaruIcons.Add, stringResource(R.string.increase, label).trim(), enabled = value < range.last, shape = groupIconShape(2, 3)) { step(+1) }
    }
}

private enum class StepResult { Moved, ReachedEnd, Blocked }

@Composable
private fun RepeatButton(icon: ImageVector, description: String, enabled: Boolean, shape: Shape, onStep: () -> StepResult) {
    val interaction = remember { MutableInteractionSource() }
    val step by rememberUpdatedState(onStep)
    val isEnabled by rememberUpdatedState(enabled)
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(MawaruTokens.Layout.iconButton)
            .clip(shape)
            .background(Mw.colors.fill)
            .indication(interaction, ripple())
            .semantics {
                role = Role.Button
                contentDescription = description
                if (!enabled) disabled()
                onClick { if (isEnabled) step(); true }
            }
            // 端に来てボタンが淡くなっても、押している途中の指は最後まで見届ける（鍵にしない）
            .pointerInput(Unit) {
                coroutineScope {
                    val scope = this
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!isEnabled) return@awaitEachGesture
                        down.consume()
                        val press = PressInteraction.Press(down.position)
                        interaction.tryEmit(press)
                        var repeating = false
                        val repeat = scope.launch {
                            delay(StepperRepeatDelayMs)
                            repeating = true
                            var n = 0
                            while (true) {
                                when (step()) {
                                    StepResult.Moved -> haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    StepResult.ReachedEnd, StepResult.Blocked -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.Reject)
                                        break
                                    }
                                }
                                delay(stepperInterval(n++))
                            }
                        }
                        var released = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    released = true
                                    break
                                }
                                val moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                val outside = change.position.x < 0 || change.position.y < 0 ||
                                    change.position.x > size.width || change.position.y > size.height
                                if (repeating) {
                                    if (outside) break
                                    change.consume() // 連続中は一覧をスクロールさせない
                                } else if (moved || change.isConsumed) {
                                    break // スクロールが始まった・指がずれた → 取り消し
                                }
                            }
                        } finally {
                            repeat.cancel()
                            if (released) {
                                if (!repeating && isEnabled) step()
                                interaction.tryEmit(PressInteraction.Release(press))
                            } else {
                                interaction.tryEmit(PressInteraction.Cancel(press))
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) Mw.colors.ink else Mw.colors.inkFaint,
            modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon),
        )
    }
}

/** 分の表示（05 のように2桁） */
fun twoDigits(i: Int): String = i.toString().padStart(2, '0')
