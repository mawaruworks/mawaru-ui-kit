package works.mawaru.uikit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.Calendar
import works.mawaru.uikit.theme.Clock
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.theme.World
import java.time.LocalDate
import java.time.LocalTime
import works.mawaru.uikit.R
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource

/** 見本アプリで開いているシート */
enum class PickerSheet { Language, TimeZone, Date, Time, Range }

// 見本の一覧（res/values*/strings.xml の string-array。日本語では日本語の名前になる）
val SampleLanguages: List<String>
    @Composable get() = stringArrayResource(R.array.sample_languages).toList()
val SampleTimeZones: List<String>
    @Composable get() = stringArrayResource(R.array.sample_time_zones).toList()

/** Pickers のページ：選ぶ部品の見本（Components タブの最後の行から開く） */
@Composable
fun PickersScreen(onBack: () -> Unit, startAtEnd: Boolean = false, initialSheet: PickerSheet? = null) {
    var sheet by remember { mutableStateOf(initialSheet) }
    var sort by rememberSaveable { mutableIntStateOf(1) }
    var repeat by rememberSaveable { mutableIntStateOf(0) }
    var language by rememberSaveable { mutableIntStateOf(6) }
    var zone by rememberSaveable { mutableIntStateOf(13) }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(3)) }
    var time by remember { mutableStateOf(LocalTime.of(9, 30)) }
    var rangeStart by remember { mutableStateOf(LocalDate.now().plusDays(10)) }
    var rangeEnd by remember { mutableStateOf(LocalDate.now().plusDays(14)) }
    var hours by rememberSaveable { mutableIntStateOf(1) }
    var minutes by rememberSaveable { mutableIntStateOf(30) }
    var guests by rememberSaveable { mutableIntStateOf(2) }
    var rooms by rememberSaveable { mutableIntStateOf(1) }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEnd) 14 else 0)
    val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)

    MawaruFrame(
        title = stringResource(R.string.pickers),
        topBar = { BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack) },
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
            // ---------- 選ぶ（3〜7個） ----------
            item { SectionLabel(stringResource(R.string.choose_one)) }
            item {
                SelectRow(stringResource(R.string.sort_by), listOf(stringResource(R.string.sort_name), stringResource(R.string.sort_date_modified), stringResource(R.string.sort_size), stringResource(R.string.sort_kind)), sort, { sort = it }, icon = MawaruIcons.Sort, shape = groupShape(0, 1))
            }
            item {
                Column(gutter.padding(top = MawaruTokens.Space.l)) {
                    SelectField(listOf(stringResource(R.string.repeat_never), stringResource(R.string.repeat_daily), stringResource(R.string.repeat_weekly), stringResource(R.string.repeat_monthly), stringResource(R.string.repeat_yearly)), repeat, { repeat = it }, label = stringResource(R.string.repeat))
                }
            }
            item { SectionFooter(stringResource(R.string.choose_footer)) }

            // ---------- 長い一覧 ----------
            item { SectionLabel(stringResource(R.string.long_lists)) }
            item { ListPickerRow(stringResource(R.string.language), SampleLanguages[language], { sheet = PickerSheet.Language }, icon = MawaruIcons.Language, shape = groupShape(0, 2)) }
            item { GapItem { ListPickerRow(stringResource(R.string.time_zone), SampleTimeZones[zone], { sheet = PickerSheet.TimeZone }, icon = MawaruIcons.World, shape = groupShape(1, 2)) } }
            item { SectionFooter(stringResource(R.string.long_lists_footer)) }

            // ---------- 日付と時刻 ----------
            item { SectionLabel(stringResource(R.string.date_and_time)) }
            item {
                PlainRow(stringResource(R.string.date), leading = { RowIcon(MawaruIcons.Calendar) }, trailing = { ValuePill(date.formatted()) }, shape = groupShape(0, 3), onClick = { sheet = PickerSheet.Date })
            }
            item {
                GapItem { PlainRow(stringResource(R.string.time), leading = { RowIcon(MawaruIcons.Clock) }, trailing = { ValuePill(time.formatted()) }, shape = groupShape(1, 3), onClick = { sheet = PickerSheet.Time }) }
            }
            item {
                GapItem {
                    PlainRow(
                        stringResource(R.string.trip),
                        supporting = formatRange(rangeStart, rangeEnd),
                        leading = { RowIcon(MawaruIcons.Calendar) },
                        trailing = { RowValue(null) },
                        shape = groupShape(2, 3),
                        onClick = { sheet = PickerSheet.Range },
                    )
                }
            }
            item { SectionFooter(stringResource(R.string.date_footer)) }

            // ---------- ホイール ----------
            item { SectionLabel(stringResource(R.string.wheel)) }
            item {
                Box(
                    gutter
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MawaruTokens.Radius.group))
                        .background(Mw.colors.card)
                        .padding(vertical = MawaruTokens.Space.s),
                ) {
                    MawaruWheels {
                        WheelColumn((0..23).map { stringResource(R.string.wheel_hours, it) }, hours, { hours = it }, label = stringResource(R.string.hours), loop = true, textAlign = TextAlign.End)
                        WheelColumn((0..59).map { stringResource(R.string.wheel_minutes, twoDigits(it)) }, minutes, { minutes = it }, label = stringResource(R.string.minutes), loop = true, textAlign = TextAlign.Start)
                    }
                }
            }
            item { SectionFooter(stringResource(R.string.wheel_footer, hours, twoDigits(minutes))) }

            // ---------- ステッパー ----------
            item { SectionLabel(stringResource(R.string.stepper)) }
            item { PlainRow(stringResource(R.string.guests), trailing = { MawaruStepper(guests, { guests = it }, 1..12, label = stringResource(R.string.guests_label)) }, shape = groupShape(0, 2), onClick = null) }
            item { GapItem { PlainRow(stringResource(R.string.rooms), trailing = { MawaruStepper(rooms, { rooms = it }, 1..5, label = stringResource(R.string.rooms_label)) }, shape = groupShape(1, 2), onClick = null) } }
            item { SectionFooter(stringResource(R.string.stepper_footer)) }
        }
    }

    when (sheet) {
        PickerSheet.Language -> ListPickerSheet(stringResource(R.string.language), SampleLanguages, language, { language = it }, onDismiss = { sheet = null })
        PickerSheet.TimeZone -> ListPickerSheet(stringResource(R.string.time_zone), SampleTimeZones, zone, { zone = it }, onDismiss = { sheet = null }, searchable = false)
        PickerSheet.Date -> DatePickerSheet(stringResource(R.string.date), date, { date = it }, onDismiss = { sheet = null })
        PickerSheet.Time -> TimePickerSheet(stringResource(R.string.time), time, { time = it }, onDismiss = { sheet = null })
        PickerSheet.Range -> DateRangePickerSheet(rangeStart, rangeEnd, { s, e -> rangeStart = s; rangeEnd = e }, onDismiss = { sheet = null })
        null -> Unit
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun GapItem(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = MawaruTokens.Layout.groupGap)) { content() }
}
