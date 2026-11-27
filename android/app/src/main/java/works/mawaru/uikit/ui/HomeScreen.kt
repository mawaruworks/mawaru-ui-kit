package works.mawaru.uikit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruDock
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MenuItem
import works.mawaru.uikit.containers.rememberMenuSlide
import works.mawaru.uikit.containers.slideToSelect
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.containers.PlatformTransitions
import works.mawaru.uikit.containers.PushDrawer
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

private data class Entry(val name: String, val rule: String)

private val entries = listOf(
    Entry("Page", "Go one level deeper. Enters from the side, predictive back returns"),
    Entry("Full-screen sheet", "Create and edit. Rises from below; the screen behind stays put"),
    Entry("Page in sheet", "Go one level deeper inside a sheet. × turns into ←"),
    Entry("Drawer", "Slides in over the screen. Tap outside or use the back gesture to close"),
    Entry("Search", "No new screen. The top bar turns into a search field in place"),
    Entry("Dialog", "Only for confirmations and irreversible actions. Two buttons max"),
    Entry("Menu", "Pick from 3–7 items in place. No dimmed background"),
    Entry("Undo bar", "Shows right after a delete, with “Undo”"),
    Entry("Half & full sheet", "Opens at half height. Drag up for full screen, where it meets the edges"),
)

/** Containers タブの並び：軽いもの（その場で変わる）から重いもの（画面ごと移る）へ。数字は entries の番号 */
private data class Section(val label: String, val ids: List<Int>)

private val sections = listOf(
    Section("Stay on this screen", listOf(4, 6)),        // Search, Menu
    Section("Rise from the bottom", listOf(8, 2, 1)),       // Half & full, Page in sheet, Full-screen
    Section("Come in from the side", listOf(0, 3)),           // Page, Drawer
    Section("Confirm or undo", listOf(7, 5)),        // Undo bar, Dialog
)

private sealed interface ExportPage {
    data object Root : ExportPage
    data class Quality(val format: String) : ExportPage
}

@Composable
fun HomeScreen(
    onOpenPage: () -> Unit,
    onOpenEditor: () -> Unit,
    useAllo: Boolean = false,
    onToggleFont: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    // 触覚：Android 標準の種類だけを使う。削除の「結果が出た瞬間」に軽く1回（spec 7）
    val haptics = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }

    var drawerOpen by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // 下のタブで選んでいるページ。中身の横スワイプでは切り替えない（バーをタップするか、なぞって選ぶ）
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var sheetOpen by remember { mutableStateOf(false) }
    var detentSheetOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var barMenu by remember { mutableStateOf(false) }
    var rowMenu by remember { mutableStateOf(false) }

    val closeSearch = {
        searching = false
        query = ""
    }
    // 検索中の戻る操作は、検索をやめて元の上部バーに戻す（アプリは閉じない）
    BackHandler(enabled = searching) { closeSearch() }

    val dock: @Composable () -> Unit = {
        MawaruDock(
            tabs = CatalogTabs,
            selected = tab,
            onSelect = { tab = it },
        )
    }

    PushDrawer(
        open = drawerOpen,
        onClose = { drawerOpen = false },
        onOpen = { drawerOpen = true },
        drawer = { DrawerContent(onPick = { drawerOpen = false }) },
    ) {
        Box(Modifier.fillMaxSize()) {
            MawaruFrame(
                topBar = {
                    // 上部バーは画面を移らず、その場で検索欄に変形する
                    AnimatedContent(
                        targetState = searching,
                        transitionSpec = {
                            (fadeIn(MawaruMotion.effects()) + scaleIn(MawaruMotion.spatial(), initialScale = 0.96f)) togetherWith
                                fadeOut(MawaruMotion.effectsFast()) using SizeTransform(clip = false)
                        },
                        modifier = Modifier.weight(1f),
                        label = "bar",
                    ) { s ->
                        if (s) {
                            SearchBar(query = query, onQuery = { query = it }, onBack = closeSearch)
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                BarIcon(MawaruIcons.Menu, "Menu") { drawerOpen = true }
                                Spacer(Modifier.weight(1f))
                                BarIconGroup {
                                BarIcon(MawaruIcons.Search, "Search", groupIconShape(0, 2)) { searching = true }
                                val barSlide = rememberMenuSlide()
                                // 押して開く・押したまま下へ滑らせて選ぶ（iOS と同じ）
                                Box(Modifier.slideToSelect(barSlide, openOnMove = true) { barMenu = true }) {
                                    BarIcon(MawaruIcons.MoreVert, "More", groupIconShape(1, 2)) { barMenu = true }
                                    MawaruMenu(
                                        expanded = barMenu,
                                        onDismiss = { barMenu = false },
                                        slide = barSlide,
                                        dividers = true,
                                        items = listOf(
                                            MenuItem("Sort", MawaruIcons.Sort),
                                            MenuItem("Change view", MawaruIcons.LayoutGrid),
                                            MenuItem(if (useAllo) "Use system font" else "Use Allo font", MawaruIcons.Typography),
                                            MenuItem("Settings", MawaruIcons.Settings, startsGroup = true),
                                        ),
                                        onSelect = { i ->
                                            barMenu = false
                                            if (i == 2) onToggleFont()
                                        },
                                    )
                                }
                                }
                            }
                        }
                    }
                },
                title = if (searching) null else CatalogTabs[tab].label,
                bottomDock = if (searching) null else dock,
            ) {
                // パネルの中身も、画面を移らずに入れ替える（検索中は検索結果、それ以外はタブのページ）
                AnimatedContent(
                    targetState = searching,
                    transitionSpec = { fadeIn(MawaruMotion.effects()) togetherWith fadeOut(MawaruMotion.effectsFast()) },
                    label = "panel",
                ) { isSearching ->
                    if (isSearching) {
                        SearchResults(query) { closeSearch() }
                    } else {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = { PlatformTransitions.tabEnter togetherWith PlatformTransitions.tabExit },
                            modifier = Modifier.fillMaxSize(),
                            label = "tab",
                        ) { t ->
                            when (t) {
                                0 -> ContainersTab(
                                    rowMenuOpen = rowMenu,
                                    onRowMenuDismiss = { rowMenu = false },
                                    onPick = { i ->
                                        when (i) {
                                            0 -> onOpenPage()
                                            1 -> onOpenEditor()
                                            2 -> sheetOpen = true
                                            3 -> drawerOpen = true
                                            4 -> searching = true
                                            5 -> dialogOpen = true
                                            6 -> rowMenu = true
                                            7 -> scope.launch {
                                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                                val r = snackbar.showSnackbar("Note deleted", actionLabel = "Undo")
                                                if (r == SnackbarResult.ActionPerformed) snackbar.showSnackbar("Restored")
                                            }
                                            8 -> detentSheetOpen = true
                                        }
                                    },
                                )
                                else -> PlaceholderTab(CatalogTabs[t].label)
                            }
                        }
                    }
                }
            }
            MawaruUndoHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp),
            )
        }
    }

    if (detentSheetOpen) {
        DetentSheet(onDismiss = { detentSheetOpen = false })
    }
    if (sheetOpen) {
        ExportSheet(onDismiss = { sheetOpen = false })
    }
    if (dialogOpen) {
        MawaruDialog(
            title = "Delete this note?",
            body = "This can’t be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                dialogOpen = false
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                scope.launch { snackbar.showSnackbar("Deleted") }
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

@Composable
private fun ContainersTab(
    rowMenuOpen: Boolean,
    onRowMenuDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val rowSlide = rememberMenuSlide()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MawaruTokens.Space.l)) {
        item {
            Text(
                "When unsure: transform in place → page in sheet → sheet → page",
                style = MaterialTheme.typography.bodyMedium,
                color = Mw.colors.inkSub,
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs, vertical = MawaruTokens.Space.s),
            )
        }
        sections.forEach { section ->
            item(key = "label-${section.label}") { SectionLabel(section.label) }
            items(section.ids.size, key = { section.ids[it] }) { pos ->
                val i = section.ids[pos]
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    // Menu の行だけ：長押しで開き、そのまま滑らせて選べる（タップで開くのも可）
                    val rowModifier = if (i == 6) Modifier.slideToSelect(rowSlide, openOnMove = false) { onPick(6) } else Modifier
                    PlainRow(
                        title = entries[i].name,
                        supporting = entries[i].rule,
                        modifier = rowModifier,
                        shape = groupShape(pos, section.ids.size),
                        trailing = {
                            Icon(MawaruIcons.ChevronRight, contentDescription = null, tint = Mw.colors.inkFaint)
                        },
                        onClick = { onPick(i) },
                    )
                    if (i == 6) {
                        MawaruMenu(
                            expanded = rowMenuOpen,
                            onDismiss = onRowMenuDismiss,
                            slide = rowSlide,
                            dividers = true,
                            items = listOf(
                                MenuItem("Share", MawaruIcons.Share),
                                MenuItem("Duplicate", MawaruIcons.Copy),
                                MenuItem("Rename", MawaruIcons.Pencil),
                                MenuItem("Delete", MawaruIcons.Trash, destructive = true, startsGroup = true),
                            ),
                            onSelect = { onRowMenuDismiss() },
                        )
                    }
                }
            }
        }
    }
}

/** まとまりの見出し（設定アプリと同じく、小さめの文字でカードの上に置く） */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = Mw.colors.inkSub,
        modifier = Modifier.padding(
            start = MawaruTokens.Space.l + MawaruTokens.Space.xs,
            end = MawaruTokens.Space.l,
            top = MawaruTokens.Space.l,
            bottom = MawaruTokens.Space.s,
        ),
    )
}

@Composable
private fun PlaceholderTab(label: String) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "Coming in a later step",
            style = MaterialTheme.typography.bodyMedium,
            color = Mw.colors.inkSub,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs, vertical = MawaruTokens.Space.s),
        )
    }
}

/* ---------- 検索（その場で変形） ---------- */

@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onBack: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack)
        Row(
            Modifier
                .weight(1f)
                .padding(end = MawaruTokens.Space.s)
                .clip(RoundedCornerShape(MawaruTokens.Radius.full))
                .background(Mw.colors.panel)
                .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s + MawaruTokens.Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(MawaruIcons.Search, contentDescription = null, tint = Mw.colors.inkSub, modifier = Modifier.size(24.dp))
            Box(Modifier.weight(1f).padding(start = MawaruTokens.Space.s)) {
                if (query.isEmpty()) Text("Search containers", style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkSub)
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Mw.colors.ink),
                    cursorBrush = SolidColor(Mw.colors.accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
        }
    }
}

@Composable
private fun SearchResults(query: String, onPick: (Int) -> Unit) {
    val hits = entries.withIndex().filter { (_, e) ->
        query.isBlank() || e.name.contains(query, ignoreCase = true) || e.rule.contains(query, ignoreCase = true)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = MawaruTokens.Space.s)) {
        if (hits.isEmpty()) {
            item {
                Text(
                    "No containers match “$query”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(MawaruTokens.Space.xl),
                )
            }
        }
        items(hits, key = { it.index }) { (i, e) ->
            // 一致した部分だけ太くする
            val title = buildAnnotatedString {
                val at = if (query.isBlank()) -1 else e.name.indexOf(query, ignoreCase = true)
                if (at < 0) append(e.name) else {
                    append(e.name.substring(0, at))
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(e.name.substring(at, at + query.length)) }
                    append(e.name.substring(at + query.length))
                }
            }
            val n = hits.size
            val pos = hits.indexOfFirst { it.index == i }
            Row(
                Modifier
                    .padding(bottom = MawaruTokens.Layout.groupGap)
                    .padding(horizontal = MawaruTokens.Space.l)
                    .fillMaxWidth()
                    .clip(groupShape(pos, n))
                    .background(Mw.colors.card)
                    .clickable { onPick(i) }
                    .heightIn(min = MawaruTokens.Layout.rowHeight)
                    .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal), color = Mw.colors.ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

/* ---------- ドロワー ---------- */

@Composable
private fun DrawerContent(onPick: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = MawaruTokens.Space.l),
    ) {
        Text(
            "MAWARU UI Kit",
            style = MaterialTheme.typography.titleLarge,
            color = Mw.colors.ink,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.s),
        )
        Spacer(Modifier.height(MawaruTokens.Space.s))
        Text(
            "Recent",
            style = MaterialTheme.typography.labelMedium,
            color = Mw.colors.inkSub,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.s),
        )
        listOf("Traffic Counter", "Duty Roster", "Charin", "Mawaru Reception").forEachIndexed { i, s ->
            PlainRow(title = s, selected = i == 0, onClick = onPick)
        }
    }
}

/* ---------- シート内ページの見本 ---------- */

@Composable
private fun DetentSheet(onDismiss: () -> Unit) {
    // iOS の medium / large に当たる2段のシート。半分で開き、引き上げるか一覧を上にスクロールすると全画面になる
    val nav = rememberSheetNav(Unit)
    MawaruSheet(
        nav = nav,
        title = { "Places" },
        onDismiss = onDismiss,
        detents = true,
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MawaruTokens.Space.xl)) {
            items(24) { i ->
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    PlainRow(
                        title = "Place ${i + 1}",
                        supporting = "${(i + 1) * 120} m away",
                        shape = groupShape(i, 24),
                        onClick = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    val nav = rememberSheetNav<ExportPage>(ExportPage.Root)
    var quality by remember { mutableStateOf(mapOf("PDF" to "Standard", "PNG" to "High", "SVG" to "Standard")) }
    var format by remember { mutableStateOf("PDF") }

    MawaruSheet(
        nav = nav,
        title = { p -> if (p is ExportPage.Quality) "${p.format} quality" else "Export" },
        onDismiss = onDismiss,
        // 最初のページだけ右上に ✓（書き出して閉じる）。品質のページは選ぶと戻るので確定なし
        confirm = { p -> if (p is ExportPage.Root) ({ /* 見本なので書き出しはしない */ }) else null },
    ) { p ->
        when (p) {
            ExportPage.Root -> {
                listOf("PDF", "PNG", "SVG").forEach { f ->
                    PlainRow(
                        title = f,
                        selected = f == format,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(quality.getValue(f), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
                                Icon(MawaruIcons.ChevronRight, contentDescription = null, tint = Mw.colors.inkFaint)
                            }
                        },
                        onClick = {
                            format = f
                            nav.push(ExportPage.Quality(f))
                        },
                    )
                }
                Text(
                    "Pick a format to set its quality",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
            is ExportPage.Quality -> {
                listOf("Low", "Standard", "High", "Best").forEach { q ->
                    val current = quality.getValue(p.format) == q
                    PlainRow(
                        title = q,
                        selected = current,
                        trailing = {
                            if (current) Icon(MawaruIcons.Check, contentDescription = "Selected", tint = Mw.colors.ink)
                        },
                        onClick = {
                            quality = quality + (p.format to q)
                            nav.pop()
                        },
                    )
                }
                Text(
                    "Higher quality means larger files",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
        }
    }
}
