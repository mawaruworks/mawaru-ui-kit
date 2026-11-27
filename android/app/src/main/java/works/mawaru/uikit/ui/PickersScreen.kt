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

/** 見本アプリで開いているシート */
enum class PickerSheet { Language, TimeZone, Date, Time, Range }

val SampleLanguages = listOf(
    "Arabic", "Chinese (Simplified)", "Chinese (Traditional)", "Danish", "Dutch", "English (UK)", "English (US)",
    "Finnish", "French", "German", "Hindi", "Indonesian", "Italian", "Japanese", "Korean", "Norwegian",
    "Polish", "Portuguese", "Spanish", "Swedish", "Thai", "Turkish", "Vietnamese",
)
val SampleTimeZones = listOf(
    "Honolulu", "Los Angeles", "Denver", "Chicago", "New York", "São Paulo", "London", "Paris",
    "Cairo", "Dubai", "Delhi", "Bangkok", "Singapore", "Tokyo", "Sydney",
)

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
        title = "Pickers",
        topBar = { BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack) },
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
            // ---------- 選ぶ（3〜7個） ----------
            item { SectionLabel("Choose one") }
            item {
                SelectRow("Sort by", listOf("Name", "Date modified", "Size", "Kind"), sort, { sort = it }, icon = MawaruIcons.Sort, shape = groupShape(0, 1))
            }
            item {
                Column(gutter.padding(top = MawaruTokens.Space.l)) {
                    SelectField(listOf("Never", "Every day", "Every week", "Every month", "Every year"), repeat, { repeat = it }, label = "Repeat")
                }
            }
            item { SectionFooter("Up to 7 options. Opens the menu over the value, with a check on the current one. Press and slide to pick in one go.") }

            // ---------- 長い一覧 ----------
            item { SectionLabel("Long lists") }
            item { ListPickerRow("Language", SampleLanguages[language], { sheet = PickerSheet.Language }, icon = MawaruIcons.Language, shape = groupShape(0, 2)) }
            item { GapItem { ListPickerRow("Time zone", SampleTimeZones[zone], { sheet = PickerSheet.TimeZone }, icon = MawaruIcons.World, shape = groupShape(1, 2)) } }
            item { SectionFooter("8 or more options open a sheet. Picking closes it. Long lists get a search field.") }

            // ---------- 日付と時刻 ----------
            item { SectionLabel("Date and time") }
            item {
                PlainRow("Date", leading = { RowIcon(MawaruIcons.Calendar) }, trailing = { ValuePill(date.formatted()) }, shape = groupShape(0, 3), onClick = { sheet = PickerSheet.Date })
            }
            item {
                GapItem { PlainRow("Time", leading = { RowIcon(MawaruIcons.Clock) }, trailing = { ValuePill(time.formatted()) }, shape = groupShape(1, 3), onClick = { sheet = PickerSheet.Time }) }
            }
            item {
                GapItem {
                    PlainRow(
                        "Trip",
                        supporting = formatRange(rangeStart, rangeEnd),
                        leading = { RowIcon(MawaruIcons.Calendar) },
                        trailing = { RowValue(null) },
                        shape = groupShape(2, 3),
                        onClick = { sheet = PickerSheet.Range },
                    )
                }
            }
            item { SectionFooter("Calendar and clock are Android’s own. The sheet’s × and ✓ replace Cancel and OK.") }

            // ---------- ホイール ----------
            item { SectionLabel("Wheel") }
            item {
                Box(
                    gutter
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MawaruTokens.Radius.group))
                        .background(Mw.colors.card)
                        .padding(vertical = MawaruTokens.Space.s),
                ) {
                    MawaruWheels {
                        WheelColumn((0..23).map { "$it h" }, hours, { hours = it }, label = "Hours", loop = true, textAlign = TextAlign.End)
                        WheelColumn((0..59).map { "${twoDigits(it)} min" }, minutes, { minutes = it }, label = "Minutes", loop = true, textAlign = TextAlign.Start)
                    }
                }
            }
            item { SectionFooter("Duration: ${hours} h ${twoDigits(minutes)} min. Each row you pass gives a light tick.") }

            // ---------- ステッパー ----------
            item { SectionLabel("Stepper") }
            item { PlainRow("Guests", trailing = { MawaruStepper(guests, { guests = it }, 1..12, label = "guests") }, shape = groupShape(0, 2), onClick = {}) }
            item { GapItem { PlainRow("Rooms", trailing = { MawaruStepper(rooms, { rooms = it }, 1..5, label = "rooms") }, shape = groupShape(1, 2), onClick = {}) } }
            item { SectionFooter("Hold − or + to keep counting. The button turns off at the limit.") }
        }
    }

    when (sheet) {
        PickerSheet.Language -> ListPickerSheet("Language", SampleLanguages, language, { language = it }, onDismiss = { sheet = null })
        PickerSheet.TimeZone -> ListPickerSheet("Time zone", SampleTimeZones, zone, { zone = it }, onDismiss = { sheet = null }, searchable = false)
        PickerSheet.Date -> DatePickerSheet("Date", date, { date = it }, onDismiss = { sheet = null })
        PickerSheet.Time -> TimePickerSheet("Time", time, { time = it }, onDismiss = { sheet = null })
        PickerSheet.Range -> DateRangePickerSheet(rangeStart, rangeEnd, { s, e -> rangeStart = s; rangeEnd = e }, onDismiss = { sheet = null })
        null -> Unit
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun GapItem(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = MawaruTokens.Layout.groupGap)) { content() }
}
