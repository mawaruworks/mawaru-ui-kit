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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import works.mawaru.uikit.containers.DockStatus
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruDock
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.containers.PushDrawer
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

private data class Entry(val name: String, val rule: String)

private val entries = listOf(
    Entry("ページ", "一段深く進む。横から入り、予測型戻るで戻る"),
    Entry("全画面シート", "作成・編集。下から出て、下の画面は動かない"),
    Entry("シート内ページ", "シートの中で一段進む。× が ← に変わる"),
    Entry("ドロワー", "画面ごと押し出す。指に追従し、戻るジェスチャーで閉じる"),
    Entry("検索", "画面を移らず、上部バーがその場で検索欄になる"),
    Entry("ダイアログ", "確認・取り返しのつかない操作だけ。ボタンは2つまで"),
    Entry("メニュー", "その場で3〜7個から選ぶ。背景は沈めない"),
    Entry("状態の札", "発生元の近くに出て、消えたあと青い点を残す"),
    Entry("取り消し札", "削除の直後に「元に戻す」付きで出る"),
)

private sealed interface ExportPage {
    data object Root : ExportPage
    data class Quality(val format: String) : ExportPage
}

@Composable
fun HomeScreen(
    onOpenPage: () -> Unit,
    onOpenEditor: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // 触覚：Android 標準の種類だけを使う。完了・削除の「結果が出た瞬間」に軽く1回（spec 7）
    val haptics = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }

    var drawerOpen by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var badges by remember { mutableStateOf(setOf<Int>()) }
    var status by remember { mutableStateOf<DockStatus?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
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
            onSelect = {
                tab = it
                badges = badges - it
            },
            status = status,
            badges = badges,
        )
    }

    PushDrawer(
        open = drawerOpen,
        onClose = { drawerOpen = false },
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
                                BarIcon(Icons.Filled.Menu, "メニュー") { drawerOpen = true }
                                Spacer(Modifier.weight(1f))
                                BarIcon(Icons.Filled.Search, "検索") { searching = true }
                                Box {
                                    BarIcon(Icons.Filled.MoreVert, "その他") { barMenu = true }
                                    MawaruMenu(
                                        expanded = barMenu,
                                        onDismiss = { barMenu = false },
                                        items = listOf("並べ替え", "表示を切り替え", "設定"),
                                        onSelect = { barMenu = false },
                                    )
                                }
                            }
                        }
                    }
                },
                bottomDock = if (searching) null else dock,
            ) {
                // パネルの中身も、画面を移らずに入れ替える
                AnimatedContent(
                    targetState = if (searching) -1 else tab,
                    transitionSpec = { fadeIn(MawaruMotion.effects()) togetherWith fadeOut(MawaruMotion.effectsFast()) },
                    label = "panel",
                ) { t ->
                    when (t) {
                        -1 -> SearchResults(query) { closeSearch() }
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
                                        // 「動き」タブで起きた処理が終わった、という想定
                                        delay(800)
                                        status = DockStatus(2, "書き出し", "完了しました")
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                        delay(2600)
                                        status = null
                                        if (tab != 2) badges = badges + 2
                                    }
                                    8 -> scope.launch {
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                        val r = snackbar.showSnackbar("メモを削除しました", actionLabel = "元に戻す")
                                        if (r == SnackbarResult.ActionPerformed) snackbar.showSnackbar("元に戻しました")
                                    }
                                }
                            },
                        )
                        else -> PlaceholderTab(CatalogTabs[t].label)
                    }
                }
            }
            MawaruUndoHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 132.dp),
            )
        }
    }

    if (sheetOpen) {
        ExportSheet(onDismiss = { sheetOpen = false })
    }
    if (dialogOpen) {
        MawaruDialog(
            title = "このメモを削除しますか？",
            body = "削除すると元に戻せません。",
            confirmLabel = "削除",
            destructive = true,
            onConfirm = {
                dialogOpen = false
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                scope.launch { snackbar.showSnackbar("削除しました") }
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MawaruTokens.Space.l)) {
        item { PanelHeading("画面の器", "迷ったら：その場で変形 → シート内ページ → シート → ページ の順に考える") }
        items(entries.size) { i ->
            Box {
                PlainRow(
                    title = entries[i].name,
                    supporting = entries[i].rule,
                    trailing = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Mw.colors.inkFaint)
                    },
                    onClick = { onPick(i) },
                )
                if (i == 6) {
                    MawaruMenu(
                        expanded = rowMenuOpen,
                        onDismiss = onRowMenuDismiss,
                        items = listOf("共有", "複製", "名前を変更", "削除"),
                        destructiveIndex = 3,
                        onSelect = { onRowMenuDismiss() },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderTab(label: String) {
    Column(Modifier.fillMaxSize()) {
        PanelHeading(label, "次の段階で作ります")
    }
}

/* ---------- 検索（その場で変形） ---------- */

@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onBack: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BarIcon(Icons.AutoMirrored.Filled.ArrowBack, "戻る", onBack)
        Row(
            Modifier
                .weight(1f)
                .padding(end = MawaruTokens.Space.s)
                .clip(RoundedCornerShape(MawaruTokens.Radius.full))
                .background(Mw.colors.panel)
                .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s + MawaruTokens.Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Mw.colors.inkSub, modifier = Modifier.size(MawaruTokens.Space.l + MawaruTokens.Space.xs))
            Box(Modifier.weight(1f).padding(start = MawaruTokens.Space.s)) {
                if (query.isEmpty()) Text("器を探す", style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkFaint)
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
                    "「$query」に一致する器はありません",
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
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(i) }
                    .padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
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
            "最近",
            style = MaterialTheme.typography.labelMedium,
            color = Mw.colors.inkSub,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.s),
        )
        listOf("交通量調査アプリ", "当番表メーカー", "チャリン", "まわる電話受付").forEachIndexed { i, s ->
            PlainRow(title = s, selected = i == 0, onClick = onPick)
        }
    }
}

/* ---------- シート内ページの見本 ---------- */

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    val nav = rememberSheetNav<ExportPage>(ExportPage.Root)
    var quality by remember { mutableStateOf(mapOf("PDF" to "標準", "PNG" to "高", "SVG" to "標準")) }
    var format by remember { mutableStateOf("PDF") }

    MawaruSheet(
        nav = nav,
        title = { p -> if (p is ExportPage.Quality) "${p.format} の品質" else "書き出し" },
        onDismiss = onDismiss,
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
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Mw.colors.inkFaint)
                            }
                        },
                        onClick = {
                            format = f
                            nav.push(ExportPage.Quality(f))
                        },
                    )
                }
                Text(
                    "形式を選ぶと、その中で品質を決められます",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
            is ExportPage.Quality -> {
                listOf("低", "標準", "高", "最高").forEach { q ->
                    val current = quality.getValue(p.format) == q
                    PlainRow(
                        title = q,
                        selected = current,
                        trailing = {
                            if (current) Icon(Icons.Filled.Check, contentDescription = "選択中", tint = Mw.colors.ink)
                        },
                        onClick = {
                            quality = quality + (p.format to q)
                            nav.pop()
                        },
                    )
                }
                Text(
                    "品質を上げるほどファイルは大きくなります",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mw.colors.inkSub,
                    modifier = Modifier.padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.m),
                )
            }
        }
    }
}
