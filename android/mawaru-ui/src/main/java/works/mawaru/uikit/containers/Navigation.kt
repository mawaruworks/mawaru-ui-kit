package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import works.mawaru.ui.R
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ナビの骨組み：窓の幅で、下のドック → 左のレール → 左のサイドバーに変わる（spec 8）。
 *
 *   600 未満  … 下のドック（今まで通り。アイコンだけ、触れている間だけ名前、なぞって選ぶ）。ドロワーはページに重なり、奥のページが縮む
 *   600〜1199 … 左のレール（幅 96）。ドックと同じくアイコンだけで、触れた瞬間に指の右へ名前の札、縦になぞって選ぶ。
 *               いちばん上のメニューボタンでドロワーがレールの上に重なって出る（奥は縮めず、幕で暗くするだけ）
 *   1200 以上 … 左のサイドバー（幅 280）。タブの名前とドロワーの中身を常に出す（iPad のサイドバー）。左上のボタンでレールに畳める
 *
 * 窓の幅が変わっても選んでいるタブはそのまま。ドロワーを開いたまま 1200 以上に広げると、サイドバーとして開いたままになる。
 *
 * [content] には、ドックの形のときだけ下に置くドックが渡される（MawaruFrame の bottomDock にそのまま渡す）。
 * [drawer] の引数は、サイドバーの中に置くとき true（上の余白とアプリ名は要らない）。
 */
@Composable
fun MawaruNavScaffold(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    drawerOpen: Boolean,
    onDrawerOpenChange: (Boolean) -> Unit,
    drawer: @Composable ColumnScope.(inSidebar: Boolean) -> Unit,
    sidebarTitle: String,
    content: @Composable (dock: (@Composable () -> Unit)?) -> Unit,
) {
    val win = LocalMawaruWindow.current
    var sidebarShown by rememberSaveable { mutableStateOf(true) }
    // 開いていたドロワーは、サイドバーの幅になったらサイドバーとして開いたままにする
    // サイドバーの幅でドロワーを開こうとしたとき（Containers の Drawer の行など）も、サイドバーを出す
    LaunchedEffect(win.nav, drawerOpen) {
        if (win.nav == NavKind.Sidebar && drawerOpen) {
            sidebarShown = true
            onDrawerOpenChange(false)
        }
    }
    when (win.nav) {
        NavKind.Dock -> PushDrawer(
            open = drawerOpen,
            onClose = { onDrawerOpenChange(false) },
            onOpen = { onDrawerOpenChange(true) },
            drawer = { Column(Modifier.fillMaxSize()) { drawer(false) } },
        ) {
            content { MawaruDock(tabs, selected, onSelect) }
        }
        NavKind.Rail -> PushDrawer(
            open = drawerOpen,
            onClose = { onDrawerOpenChange(false) },
            onOpen = { onDrawerOpenChange(true) },
            recede = false,
            drawer = { Column(Modifier.fillMaxSize()) { drawer(false) } },
        ) {
            Row(Modifier.fillMaxSize().background(Mw.colors.frame)) {
                // 名前の札がレールの外（右の中身の上）にはみ出して見えるよう、レールを手前に描く
                MawaruRail(tabs, selected, onSelect, onMenu = { onDrawerOpenChange(true) }, Modifier.zIndex(1f))
                Box(Modifier.weight(1f).fillMaxHeight()) { content(null) }
            }
        }
        NavKind.Sidebar -> Row(Modifier.fillMaxSize().background(Mw.colors.frame)) {
            Box(Modifier.zIndex(1f).animateContentSize(MawaruMotion.spatial())) {
                if (sidebarShown) {
                    MawaruSidebar(tabs, selected, onSelect, title = sidebarTitle, onCollapse = { sidebarShown = false }) { drawer(true) }
                } else {
                    MawaruRail(tabs, selected, onSelect, onMenu = { sidebarShown = true }, menuIcon = true)
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) { content(null) }
        }
    }
}

/**
 * レール：左に縦に並ぶタブ。ドックと同じ見た目と動き（アイコンだけ、触れている間だけ名前、なぞって選ぶ）を縦にしたもの。
 * いちばん上はドロワー（サイドバーの幅では、サイドバーを出す）ボタン。
 */
@Composable
fun MawaruRail(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onMenu: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** true：ボタンをサイドバーの形のアイコンにする（サイドバーを畳んだとき） */
    menuIcon: Boolean = false,
) {
    val L = MawaruTokens.Layout
    Column(
        modifier
            .fillMaxHeight()
            .width(L.railWidth)
            .background(Mw.colors.frame)
            // 横向きのスマホでは、カメラの切り欠きやナビゲーションバーが左に来ることがあるので、その分を空ける
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top))
            .padding(top = (L.barHeight - L.iconButton) / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (onMenu != null) {
            IconButton(onClick = onMenu, modifier = Modifier.size(L.iconButton)) {
                Icon(
                    if (menuIcon) MawaruIcons.LayoutSidebar else MawaruIcons.Menu,
                    contentDescription = stringResource(if (menuIcon) R.string.nav_show_sidebar else R.string.entry_menu),
                    tint = Mw.colors.ink,
                    modifier = Modifier.size(L.iconButtonIcon),
                )
            }
            Spacer(Modifier.height(MawaruTokens.Space.xl))
        }
        MawaruTabStrip(tabs, selected, onSelect, vertical = true)
    }
}

/**
 * サイドバー：タブの名前と、ドロワーの中身（履歴など）を常に出す。iPad のサイドバーと Material の広いナビゲーションのいいとこ取り。
 * 行は Material 標準の NavigationDrawerItem（波紋・読み上げも標準）。選んでいる行は、ドックの印と同じ色の太いピル。
 */
@Composable
fun MawaruSidebar(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    title: String,
    onCollapse: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit,
) {
    val L = MawaruTokens.Layout
    Column(
        Modifier
            .fillMaxHeight()
            .width(L.sidebarWidth)
            .background(Mw.colors.frame)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top))
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            Modifier.fillMaxWidth().height(L.barHeight).padding(horizontal = MawaruTokens.Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
        ) {
            // レールの左上のボタンと同じ位置（左から 26）に来るよう、16 + 44 のボタン
            IconButton(onClick = onCollapse, modifier = Modifier.padding(start = (L.railWidth - L.iconButton) / 2 - MawaruTokens.Space.l).size(L.iconButton)) {
                Icon(MawaruIcons.LayoutSidebar, contentDescription = stringResource(R.string.nav_hide_sidebar), tint = Mw.colors.ink, modifier = Modifier.size(L.iconButtonIcon))
            }
            Text(title, style = Mw.barTitle, color = Mw.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(MawaruTokens.Space.s))
        tabs.forEachIndexed { i, tab ->
            NavigationDrawerItem(
                label = { Text(tab.label, style = MaterialTheme.typography.labelLarge.action, maxLines = 1) },
                icon = { Icon(if (i == selected) tab.selectedIcon else tab.icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                selected = i == selected,
                onClick = { onSelect(i) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = Mw.colors.fill,
                    unselectedContainerColor = Color.Transparent,
                    selectedIconColor = Mw.colors.ink,
                    unselectedIconColor = Mw.colors.inkSub,
                    selectedTextColor = Mw.colors.ink,
                    unselectedTextColor = Mw.colors.inkSub,
                ),
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.m).height(L.dockIndicatorHeight + MawaruTokens.Space.s),
            )
        }
        Spacer(Modifier.height(MawaruTokens.Space.l))
        extra()
    }
}
