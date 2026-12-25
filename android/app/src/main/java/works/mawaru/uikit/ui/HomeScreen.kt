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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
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
import works.mawaru.uikit.containers.SheetAction
import works.mawaru.uikit.containers.MawaruActionSheet
import works.mawaru.uikit.containers.MawaruInputDialog
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MenuItem
import works.mawaru.uikit.containers.rememberMenuSlide
import works.mawaru.uikit.containers.slideToSelect
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.containers.PlatformTransitions
import works.mawaru.uikit.containers.LocalMawaruWindow
import works.mawaru.uikit.containers.MawaruNavScaffold
import works.mawaru.uikit.containers.NavKind
import works.mawaru.uikit.containers.MawaruTwoPane
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.containers.sheetBottomPadding
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.R
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource

private data class Entry(val name: String, val rule: String)

private val entries: List<Entry>
    @Composable get() = listOf(
        Entry(stringResource(R.string.entry_page), stringResource(R.string.entry_page_rule)),
        Entry(stringResource(R.string.entry_editor), stringResource(R.string.entry_editor_rule)),
        Entry(stringResource(R.string.entry_steps), stringResource(R.string.entry_steps_rule)),
        Entry(stringResource(R.string.entry_drawer), stringResource(R.string.entry_drawer_rule)),
        Entry(stringResource(R.string.entry_search_bar), stringResource(R.string.entry_search_rule)),
        Entry(stringResource(R.string.entry_dialog), stringResource(R.string.entry_dialog_rule)),
        Entry(stringResource(R.string.entry_menu), stringResource(R.string.entry_menu_rule)),
        Entry(stringResource(R.string.entry_undo), stringResource(R.string.entry_undo_rule)),
        Entry(stringResource(R.string.entry_detent), stringResource(R.string.entry_detent_rule)),
        Entry(stringResource(R.string.entry_input_dialog), stringResource(R.string.entry_input_dialog_rule)),
        Entry(stringResource(R.string.entry_action_sheet), stringResource(R.string.entry_action_sheet_rule)),
    )

/** Containers タブの並び：軽いもの（その場で変わる）から重いもの（画面ごと移る）へ。数字は entries の番号 */
private data class Section(val label: String, val ids: List<Int>)

private val sections: List<Section>
    @Composable get() = listOf(
        Section(stringResource(R.string.section_in_place), listOf(4, 6)),     // Search, Menu
        Section(stringResource(R.string.section_from_bottom), listOf(8, 2, 1)), // Resizable, Steps, Full-screen editor
        Section(stringResource(R.string.section_from_side), listOf(0, 3)),    // Next page, Drawer
        Section(stringResource(R.string.section_confirm), listOf(5, 9, 10, 7)), // Confirm dialog, Input dialog, Action choices, Undo bar
    )

private sealed interface ExportPage {
    data object Root : ExportPage
    data class Quality(val format: String) : ExportPage
}

/**
 * 2枚並べ（幅 720 以上）の右側。[root] は右に出しているページの根（一覧の行に印を付ける）、
 * [onTab] はタブを開いたとき（右側をそのタブの最初の行にするため）、[content] は右側の中身。
 */
class DetailPane(
    val root: String?,
    val onTab: (Int) -> Unit,
    val content: @Composable () -> Unit,
)

/** 右側の根の行き先から、一覧で印を付ける行の key を出す */
private fun rowKeyOf(route: String?): String? = when {
    route == null -> null
    route.startsWith("component/") -> route.removePrefix("component/")
    route.startsWith("basics/") -> route.removePrefix("basics/")
    route == "signup" || route == "checkout" -> "forms"
    else -> route
}

@Composable
fun HomeScreen(
    onOpenPage: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenPickers: () -> Unit = {},
    onOpenForms: () -> Unit = {},
    onOpenComponent: (String) -> Unit = {},
    onOpenBasics: (String) -> Unit = {},
    useAllo: Boolean = false,
    onToggleFont: () -> Unit = {},
    detail: DetailPane? = null,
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
    var inputDialogOpen by remember { mutableStateOf(false) }
    var actionSheetOpen by remember { mutableStateOf(false) }
    var barMenu by remember { mutableStateOf(false) }
    var rowMenu by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val res = LocalResources.current
    // 部品の一覧の行から：Pickers と Forms は専用のページ、それ以外は部品ごとのページ
    val openComponent: (String) -> Unit = { key ->
        when (key) {
            "pickers" -> onOpenPickers()
            "forms" -> onOpenForms()
            else -> onOpenComponent(key)
        }
    }

    // Containers タブの行（と検索結果）から器を開く。番号は entries の並び
    val openContainer: (Int) -> Unit = { i ->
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
                val r = snackbar.showSnackbar(res.getString(R.string.note_deleted), actionLabel = res.getString(R.string.undo))
                if (r == SnackbarResult.ActionPerformed) snackbar.showSnackbar(res.getString(R.string.restored))
            }
            8 -> detentSheetOpen = true
            9 -> inputDialogOpen = true
            10 -> actionSheetOpen = true
        }
    }

    val closeSearch = {
        searching = false
        query = ""
    }
    // 検索中の戻る操作は、検索をやめて元の上部バーに戻す（アプリは閉じない）
    BackHandler(enabled = searching) { closeSearch() }

    // 窓の幅で、ナビは下のドック → 左のレール → 左のサイドバーに変わる（containers/Navigation.kt、spec 8）
    val win = LocalMawaruWindow.current
    MawaruNavScaffold(
        tabs = CatalogTabs,
        selected = tab,
        onSelect = { tab = it },
        drawerOpen = drawerOpen,
        onDrawerOpenChange = { drawerOpen = it },
        drawer = { inSidebar -> DrawerContent(inSidebar = inSidebar, onPick = { drawerOpen = false }) },
        sidebarTitle = "MAWARU UI Kit",
    ) { dock ->
      // 2枚並べ：タブを開いたら右側をそのタブの最初の行にする（右側に出すものがあるときだけ2枚にする）
      val twoPane = detail != null
      LaunchedEffect(tab, twoPane) { detail?.onTab?.invoke(tab) }
      val selectedKey = rowKeyOf(detail?.root)
      val listPane: @Composable () -> Unit = {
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
                                // レールとサイドバーの形では、ドロワーのボタンはレールの上にある
                                if (win.nav == NavKind.Dock) BarIcon(MawaruIcons.Menu, stringResource(R.string.entry_menu)) { drawerOpen = true }
                                Spacer(Modifier.weight(1f))
                                BarIconGroup {
                                BarIcon(MawaruIcons.Search, stringResource(R.string.entry_search), groupIconShape(0, 2)) { searching = true }
                                val barSlide = rememberMenuSlide()
                                // 押して開く・押したまま下へ滑らせて選ぶ（iOS と同じ）
                                Box(Modifier.slideToSelect(barSlide, openOnMove = true) { barMenu = true }) {
                                    BarIcon(MawaruIcons.MoreVert, stringResource(R.string.more), groupIconShape(1, 2)) { barMenu = true }
                                    MawaruMenu(
                                        expanded = barMenu,
                                        onDismiss = { barMenu = false },
                                        slide = barSlide,
                                        dividers = true,
                                        items = listOf(
                                            MenuItem(stringResource(R.string.menu_sort), MawaruIcons.Sort),
                                            MenuItem(stringResource(R.string.menu_change_view), MawaruIcons.LayoutGrid),
                                            MenuItem(if (useAllo) stringResource(R.string.menu_system_font) else stringResource(R.string.menu_kit_font), MawaruIcons.Typography),
                                            MenuItem(stringResource(R.string.settings), MawaruIcons.Settings, startsGroup = true),
                                        ),
                                        onSelect = { i ->
                                            barMenu = false
                                            if (i == 2) onToggleFont()
                                            if (i == 3) settingsOpen = true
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
                        SearchResults(
                            query = query,
                            containers = entries,
                            components = ComponentGroups,
                            basics = BasicsGroups,
                            onPickContainer = { i -> closeSearch(); tab = 1; if (i != 4 && i != 6) openContainer(i) },
                            onPickComponent = { key -> closeSearch(); openComponent(key) },
                            onPickBasics = { key -> closeSearch(); onOpenBasics(key) },
                        )
                    } else {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = { PlatformTransitions.tabEnter togetherWith PlatformTransitions.tabExit },
                            modifier = Modifier.fillMaxSize(),
                            label = "tab",
                        ) { t ->
                            when (t) {
                                0 -> ComponentsTab(onOpen = openComponent, selectedKey = selectedKey)
                                1 -> ContainersTab(
                                    rowMenuOpen = rowMenu,
                                    onRowMenuDismiss = { rowMenu = false },
                                    onPick = openContainer,
                                )
                                2 -> BasicsTab(onOpen = onOpenBasics, selectedKey = selectedKey)
                                else -> MotionTab(onOpenPage = onOpenPage, onOpenSteps = { sheetOpen = true })
                            }
                        }
                    }
                }
            }
            // 取り消しバー：ドックがあるときはそのすぐ上、広い画面では左下に最大 560 の幅で（Material のスナックバーと同じ）
            MawaruUndoHost(
                snackbar,
                Modifier
                    .align(if (win.compact) Alignment.BottomCenter else Alignment.BottomStart)
                    .navigationBarsPadding()
                    // ドックのすぐ上 8（ドックの高さ＝つまみ 44＋上下 8。Material の Scaffold と同じく下のバーの直上に置く）
                    .padding(
                        bottom = if (dock != null && !searching) {
                            MawaruTokens.Layout.dockIndicatorHeight + MawaruTokens.Layout.dockPadding * 2 + MawaruTokens.Space.s
                        } else MawaruTokens.Space.l,
                    )
                    .widthIn(max = MawaruTokens.Layout.undoMaxWidth),
            )
        }
      }
      if (detail?.root != null) {
          MawaruTwoPane(list = listPane, detail = detail.content)
      } else {
          listPane()
      }
    }

    if (detentSheetOpen) {
        DetentSheet(onDismiss = { detentSheetOpen = false })
    }
    if (settingsOpen) {
        SettingsSheet(onDismiss = { settingsOpen = false })
    }
    if (sheetOpen) {
        ExportSheet(onDismiss = { sheetOpen = false })
    }
    if (dialogOpen) {
        MawaruDialog(
            title = stringResource(R.string.delete_note_title),
            body = stringResource(R.string.delete_note_body),
            confirmLabel = stringResource(R.string.delete),
            destructive = true,
            onConfirm = {
                dialogOpen = false
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                scope.launch { snackbar.showSnackbar(res.getString(R.string.deleted)) }
            },
            onDismiss = { dialogOpen = false },
        )
    }
    if (inputDialogOpen) {
        var name by remember { mutableStateOf(res.getString(R.string.sample_note_name)) }
        MawaruInputDialog(
            title = stringResource(R.string.rename_note_title),
            value = name,
            onValueChange = { name = it },
            confirmLabel = stringResource(R.string.rename),
            onConfirm = {
                inputDialogOpen = false
                scope.launch { snackbar.showSnackbar(res.getString(R.string.renamed)) }
            },
            onDismiss = { inputDialogOpen = false },
        )
    }
    if (actionSheetOpen) {
        // 選んだらその操作をして閉じる。見本なので、結果はバーで知らせるだけ（取り消しなし）
        val done: (Int) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(res.getString(msg)) } }
        MawaruActionSheet(
            title = stringResource(R.string.sample_note_name),
            actions = listOf(
                SheetAction(stringResource(R.string.share), MawaruIcons.Share) { done(R.string.shared) },
                SheetAction(stringResource(R.string.duplicate), MawaruIcons.Copy) { done(R.string.duplicated) },
                SheetAction(stringResource(R.string.delete), MawaruIcons.Trash, destructive = true) { done(R.string.deleted) },
            ),
            onDismiss = { actionSheetOpen = false },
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
    // 文言は言語で変わるので、ここ（描く側）で一度だけ読む
    val entryList = entries
    val sectionList = sections
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MawaruTokens.Space.l)) {
        item {
            Text(
                stringResource(R.string.containers_tip),
                style = MaterialTheme.typography.bodyMedium,
                color = Mw.colors.inkSub,
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs, vertical = MawaruTokens.Space.s),
            )
        }
        sectionList.forEach { section ->
            item(key = "label-${section.label}") { SectionLabel(section.label) }
            items(section.ids.size, key = { section.ids[it] }) { pos ->
                val i = section.ids[pos]
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    // Menu の行だけ：長押しで開き、そのまま滑らせて選べる（タップで開くのも可）
                    val rowModifier = if (i == 6) Modifier.slideToSelect(rowSlide, openOnMove = false) { onPick(6) } else Modifier
                    PlainRow(
                        title = entryList[i].name,
                        supporting = entryList[i].rule,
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
                                MenuItem(stringResource(R.string.share), MawaruIcons.Share),
                                MenuItem(stringResource(R.string.duplicate), MawaruIcons.Copy),
                                MenuItem(stringResource(R.string.rename), MawaruIcons.Pencil),
                                MenuItem(stringResource(R.string.delete), MawaruIcons.Trash, destructive = true, startsGroup = true),
                            ),
                            onSelect = { onRowMenuDismiss() },
                        )
                    }
                }
            }
        }
    }
}

/* ---------- 検索（その場で変形） ---------- */

@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onBack: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack)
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
                if (query.isEmpty()) Text(stringResource(R.string.search_kit), style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkSub)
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

/** 検索の1件：名前と、どのタブのどのまとまりにあるか */
private data class Hit(val key: String, val title: String, val where: String, val open: () -> Unit)

@Composable
private fun SearchResults(
    query: String,
    containers: List<Entry>,
    components: List<CatalogGroup>,
    basics: List<CatalogGroup>,
    onPickContainer: (Int) -> Unit,
    onPickComponent: (String) -> Unit,
    onPickBasics: (String) -> Unit,
) {
    // キット全体（部品・器・基本）から探す。名前か説明に含まれていれば出す
    val tabComponents = stringResource(R.string.tab_components)
    val tabContainers = stringResource(R.string.tab_containers)
    val tabBasics = stringResource(R.string.tab_structure)
    val all = buildList {
        components.forEach { g -> g.rows.forEach { r -> add(Hit("c-${r.key}", r.title, "$tabComponents · ${g.label}", { onPickComponent(r.key) }) to r.supporting) } }
        containers.forEachIndexed { i, e -> add(Hit("k-$i", e.name, tabContainers, { onPickContainer(i) }) to e.rule) }
        basics.forEach { g -> g.rows.forEach { r -> add(Hit("b-${r.key}", r.title, "$tabBasics · ${g.label}", { onPickBasics(r.key) }) to r.supporting) } }
    }
    val hits = all.filter { (h, detail) ->
        query.isBlank() || h.title.contains(query, ignoreCase = true) || detail.contains(query, ignoreCase = true)
    }.map { it.first }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = MawaruTokens.Space.s)) {
        if (hits.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.search_nothing, query),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(MawaruTokens.Space.xl),
                )
            }
        }
        items(hits.size, key = { hits[it].key }) { pos ->
            val h = hits[pos]
            // 一致した部分だけ太くする
            val title = buildAnnotatedString {
                val at = if (query.isBlank()) -1 else h.title.indexOf(query, ignoreCase = true)
                if (at < 0) append(h.title) else {
                    append(h.title.substring(0, at))
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(h.title.substring(at, at + query.length)) }
                    append(h.title.substring(at + query.length))
                }
            }
            Column(
                Modifier
                    .padding(bottom = MawaruTokens.Layout.groupGap)
                    .padding(horizontal = MawaruTokens.Space.l)
                    .fillMaxWidth()
                    .clip(groupShape(pos, hits.size))
                    .background(Mw.colors.card)
                    .clickable { h.open() }
                    .heightIn(min = MawaruTokens.Layout.rowHeightTwoLine)
                    .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.m),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal), color = Mw.colors.ink)
                Text(h.where, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            }
        }
    }
}

/* ---------- ドロワー ---------- */

@Composable
private fun DrawerContent(inSidebar: Boolean = false, onPick: () -> Unit) {
    // サイドバーの中に置くときは、上の余白とアプリ名はサイドバーの側が持つ
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (inSidebar) Modifier else Modifier.statusBarsPadding().padding(top = MawaruTokens.Space.l)),
    ) {
        if (!inSidebar) {
            Text(
                "MAWARU UI Kit",
                style = MaterialTheme.typography.titleLarge,
                color = Mw.colors.ink,
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.s),
            )
            Spacer(Modifier.height(MawaruTokens.Space.s))
        }
        Text(
            stringResource(R.string.drawer_recent),
            style = MaterialTheme.typography.labelMedium,
            color = Mw.colors.inkSub,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.s),
        )
        listOf(stringResource(R.string.recent_traffic), stringResource(R.string.recent_roster), stringResource(R.string.recent_charin), stringResource(R.string.recent_reception)).forEachIndexed { i, s ->
            PlainRow(title = s, selected = i == 0, onClick = onPick)
        }
    }
}

/* ---------- シート内ページの見本 ---------- */

@Composable
private fun DetentSheet(title: String = stringResource(R.string.places), stacked: Boolean = false, onDismiss: () -> Unit) {
    // iOS の medium / large に当たる2段のシート。半分で開き、引き上げるか一覧を上にスクロールすると全画面になる
    // 行を押すと、もう1枚のシートを重ねる（下のシートが縮んで奥へ下がる見本。重ねるのは1枚まで）
    val nav = rememberSheetNav(Unit)
    var opened by remember { mutableStateOf<Int?>(null) }
    MawaruSheet(
        nav = nav,
        title = { title },
        onDismiss = onDismiss,
        detents = true,
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = sheetBottomPadding()) {
            items(24) { i ->
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    PlainRow(
                        title = stringResource(R.string.place_n, i + 1),
                        supporting = stringResource(R.string.meters_away, (i + 1) * 120),
                        shape = groupShape(i, 24),
                        onClick = { if (!stacked) opened = i + 1 },
                    )
                }
            }
        }
        opened?.let { n -> DetentSheet(stringResource(R.string.place_n, n), stacked = true, onDismiss = { opened = null }) }
    }
}

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    val nav = rememberSheetNav<ExportPage>(ExportPage.Root)
    var quality by remember { mutableStateOf(mapOf("PDF" to "Standard", "PNG" to "High", "SVG" to "Standard")) }
    var format by remember { mutableStateOf("PDF") }
    val res = LocalResources.current
    // 品質は英語のキーで持ち、表示するときだけ訳す
    val qualityName = mapOf(
        "Low" to stringResource(R.string.quality_low),
        "Standard" to stringResource(R.string.quality_standard),
        "High" to stringResource(R.string.quality_high),
        "Best" to stringResource(R.string.quality_best),
    )

    MawaruSheet(
        nav = nav,
        title = { p -> if (p is ExportPage.Quality) res.getString(R.string.export_quality, p.format) else res.getString(R.string.export) },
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
                                Text(qualityName.getValue(quality.getValue(f)), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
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
                    stringResource(R.string.export_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
            is ExportPage.Quality -> {
                listOf("Low", "Standard", "High", "Best").forEach { q ->
                    val current = quality.getValue(p.format) == q
                    PlainRow(
                        title = qualityName.getValue(q),
                        selected = current,
                        trailing = {
                            if (current) Icon(MawaruIcons.Check, contentDescription = stringResource(R.string.selected), tint = Mw.colors.ink)
                        },
                        onClick = {
                            quality = quality + (p.format to q)
                            nav.pop()
                        },
                    )
                }
                Text(
                    stringResource(R.string.quality_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
        }
    }
}
