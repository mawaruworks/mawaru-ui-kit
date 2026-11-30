package works.mawaru.uikit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.R
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.containers.MawaruDock
import works.mawaru.uikit.containers.FloatingDockAction
import works.mawaru.uikit.containers.MawaruFloatingDock
import works.mawaru.uikit.containers.MawaruFloatingDockDefaults
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.LocalMawaruWindow
import works.mawaru.uikit.containers.NavKind
import works.mawaru.uikit.containers.Posture
import works.mawaru.uikit.containers.WidthClass
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruShadow
import works.mawaru.uikit.theme.mawaruShadow
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * Basics タブ：画面の組み立て（地とパネル・大きい見出し・タブバー・画面の大きさ）と、
 * 見た目の土台（色・文字・アイコン・角と余白）。値はすべて MawaruTokens から読むので、トークンを変えると見本も変わる。
 */

/** Basics タブ：一覧（Catalog.kt の BasicsGroups） */
@Composable
fun BasicsTab(onOpen: (String) -> Unit, selectedKey: String? = null) {
    CatalogList(BasicsGroups, onOpen, selectedKey = selectedKey)
}

/** Basics のページ。key は BasicsGroups の行の key */
@Composable
fun BasicsPage(key: String, onBack: () -> Unit) {
    val title = BasicsGroups.flatMap { it.rows }.firstOrNull { it.key == key }?.title ?: key
    val back: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack)
    }
    when (key) {
        "large-title" -> LargeTitlePage(title, back)
        "tab-bar" -> TabBarPage(title, back)
        "floating-dock" -> FloatingDockPage(title, back)
        else -> MawaruFrame(title = title, topBar = back) {
            BasicsColumn {
                when (key) {
                    "layers" -> LayersDemo()
                    "screen-sizes" -> ScreenSizesDemo()
                    "colors" -> ColorsDemo()
                    "type" -> TypeDemo()
                    "icons" -> IconsDemo()
                    "shape" -> ShapeDemo()
                    "shadows" -> ShadowsDemo()
                }
            }
        }
    }
}

@Composable
private fun BasicsColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = MawaruTokens.Space.xxxl),
        content = content,
    )
}

private val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)

/** ページ上部の説明文 */
@Composable
private fun Intro(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = Mw.colors.inkSub,
        modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs, vertical = MawaruTokens.Space.s),
    )
}

/** 決まりごとの箇条書き（カードにまとめる） */
@Composable
private fun Rules(rules: List<String>) {
    rules.forEachIndexed { i, r ->
        Box(Modifier.padding(top = if (i > 0) MawaruTokens.Layout.groupGap else 0.dp)) {
            InfoCard(groupShape(i, rules.size)) {
                Text(r, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
            }
        }
    }
}

/** 押せないカード（中身は自由）。PlainRow と同じ余白と高さ */
@Composable
private fun InfoCard(shape: Shape, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = MawaruTokens.Space.l)
            .clip(shape)
            .background(Mw.colors.card)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.m),
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

/** 色の見本の四角。カードと同じ色でも形がわかるよう、細い線で縁どる（見本のためだけの例外） */
@Composable
private fun Swatch(color: Color, size: Dp = 40.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(MawaruTokens.Radius.menuItem))
            .background(color)
            .border(1.dp, Mw.colors.inkFaint.copy(alpha = 0.4f), RoundedCornerShape(MawaruTokens.Radius.menuItem)),
    )
}

private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

/* ---------- Screen layout ---------- */

@Composable
private fun LayersDemo() {
    val c = Mw.colors
    // 小さな画面の図：地の上にカードが並び、下から浮いた面（シート）が重なる。後ろは薄く沈む
    Box(
        gutter
            .padding(top = MawaruTokens.Space.s)
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(MawaruTokens.Radius.sheet))
            .border(1.dp, c.inkFaint.copy(alpha = 0.4f), RoundedCornerShape(MawaruTokens.Radius.sheet))
            .background(c.frame),
    ) {
        Column(Modifier.padding(MawaruTokens.Space.l)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(c.fill))
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(24.dp).clip(CircleShape).background(c.fill))
            }
            Box(Modifier.padding(top = MawaruTokens.Space.m).width(120.dp).height(14.dp).clip(CircleShape).background(c.fill))
            Spacer(Modifier.height(MawaruTokens.Space.m))
            repeat(3) { i ->
                Box(
                    Modifier
                        .padding(top = if (i > 0) 2.dp else 0.dp)
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(groupShape(i, 3))
                        .background(c.card),
                )
            }
        }
        Box(Modifier.fillMaxSize().background(c.scrim.copy(alpha = if (c.frame.luminanceIsDark()) MawaruTokens.scrimOpacityDark else MawaruTokens.scrimOpacityLight)))
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(6.dp)
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(MawaruTokens.Radius.sheet - 6.dp))
                .background(c.raised),
        ) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp).width(28.dp).height(4.dp).clip(CircleShape).background(c.grabber))
        }
    }
    SectionLabel(stringResource(R.string.basics_layers))
    val layers = listOf(
        Triple(c.frame, R.string.layer_ground, R.string.layer_ground_desc),
        Triple(c.card, R.string.layer_card, R.string.layer_card_desc),
        Triple(c.raised, R.string.layer_raised, R.string.layer_raised_desc),
        Triple(c.scrim, R.string.layer_dim, R.string.layer_dim_desc),
    )
    layers.forEachIndexed { i, (color, name, desc) ->
        Gapped(i > 0) {
            PlainRow(stringResource(name), supporting = stringResource(desc), leading = { Swatch(color) }, shape = groupShape(i, layers.size), onClick = {})
        }
    }
    SectionFooter(stringResource(R.string.layers_footer))
}

private fun Color.luminanceIsDark(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

/** 大きい見出しの見本：長いページをスクロールして、見出しが縮むのを見る */
@Composable
private fun LargeTitlePage(title: String, back: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    MawaruFrame(title = title, topBar = back) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
            item { Intro(stringResource(R.string.large_title_intro)) }
            item {
                Rules(listOf(stringResource(R.string.large_title_rule1), stringResource(R.string.large_title_rule2), stringResource(R.string.large_title_rule3)))
            }
            item { Spacer(Modifier.height(MawaruTokens.Space.l)) }
            items(20) { i ->
                Gapped(i > 0) {
                    PlainRow(stringResource(R.string.row_n, i + 1), shape = groupShape(i, 20), onClick = {})
                }
            }
        }
    }
}

/** タブバーの見本：このページにだけ見本のタブバーを出す */
@Composable
private fun TabBarPage(title: String, back: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        DockTab(stringResource(R.string.tab_home), MawaruIcons.Layers, MawaruIcons.LayersFilled, ""),
        DockTab(stringResource(R.string.tab_inbox), MawaruIcons.Inbox, MawaruIcons.Inbox, ""),
        DockTab(stringResource(R.string.tab_alerts), MawaruIcons.Bell, MawaruIcons.Bell, ""),
        DockTab(stringResource(R.string.tab_profile), MawaruIcons.User, MawaruIcons.User, ""),
    )
    MawaruFrame(
        title = title,
        topBar = back,
        bottomDock = { MawaruDock(tabs = tabs, selected = tab, onSelect = { tab = it }) },
    ) {
        BasicsColumn {
            Intro(stringResource(R.string.tab_bar_intro))
            SectionLabel(stringResource(R.string.tab_bar_selected, tabs[tab].label))
            Rules(listOf(stringResource(R.string.tab_bar_rule1), stringResource(R.string.tab_bar_rule2), stringResource(R.string.tab_bar_rule3)))
        }
    }
}

/**
 * 浮かぶドックの見本：アイコンだけの浮かぶカプセルと、右に離した操作ボタン（spec 5.1）。
 * 「聴く」のタブはそれ自体が操作なので、丸いボタンを隠す（Now Playing の録画と同じ）。中身はタブごとにフェードで替わる。
 */
@Composable
private fun FloatingDockPage(title: String, back: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(2) }
    val tabs = listOf(
        DockTab(stringResource(R.string.tab_listen), MawaruIcons.Waveform, MawaruIcons.Waveform),
        DockTab(stringResource(R.string.tab_history), MawaruIcons.History, MawaruIcons.History),
        DockTab(stringResource(R.string.tab_saved), MawaruIcons.Heart, MawaruIcons.Heart),
    )
    val identify = stringResource(R.string.action_identify)
    MawaruFrame(
        title = title,
        topBar = back,
        floatingDock = {
            MawaruFloatingDock(
                tabs = tabs,
                selected = tab,
                onSelect = { tab = it },
                action = if (tab == 0) null else FloatingDockAction(identify, MawaruIcons.Music) { tab = 0 },
            )
        },
    ) {
        androidx.compose.animation.Crossfade(targetState = tab, animationSpec = MawaruMotion.effectsFast(), label = "floatingDockContent") { t ->
            BasicsColumn {
                Intro(stringResource(R.string.floating_dock_intro))
                SectionLabel(stringResource(R.string.tab_bar_selected, tabs[t].label))
                if (t == 0) {
                    Rules(listOf(stringResource(R.string.floating_dock_listen_hint)))
                }
                SectionLabel(stringResource(R.string.floating_dock_when))
                Rules(listOf(stringResource(R.string.floating_dock_use1), stringResource(R.string.floating_dock_use2), stringResource(R.string.floating_dock_use3)))
                SectionLabel(stringResource(R.string.floating_dock_rules))
                Rules(listOf(stringResource(R.string.floating_dock_rule1), stringResource(R.string.floating_dock_rule2), stringResource(R.string.floating_dock_rule3), stringResource(R.string.floating_dock_rule4)))
                Spacer(Modifier.height(MawaruTokens.Space.l))
                // 中身がドックの後ろを通っていくのを見せるための行
                repeat(8) { i ->
                    Gapped(i > 0) {
                        PlainRow(stringResource(R.string.row_n, i + 1), shape = groupShape(i, 8), onClick = {})
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(MawaruFloatingDockDefaults.contentBottom))
            }
        }
    }
}

/**
 * 画面の大きさ（spec 8）：いまの窓の幅・高さ・クラス・ナビの形・並べる枚数・折れ方・折れ目をその場で出す。
 * 折りたたみを開閉したり、回したり、画面を分割したりすると値が変わる。下に、骨組みが変わる幅の帯と決まりを並べる。
 */
@Composable
private fun ScreenSizesDemo() {
    val win = LocalMawaruWindow.current
    val w = win.width.value.toInt()
    val h = win.height.value.toInt()
    val cls = stringResource(
        when (win.widthClass) {
            WidthClass.Compact -> R.string.class_compact
            WidthClass.Medium -> R.string.class_medium
            WidthClass.Expanded -> R.string.class_expanded
            WidthClass.Large -> R.string.class_large
            WidthClass.ExtraLarge -> R.string.class_extra_large
        },
    )
    val navName = stringResource(
        when (win.nav) {
            NavKind.Dock -> R.string.nav_dock
            NavKind.Rail -> R.string.nav_rail
            NavKind.Sidebar -> R.string.nav_sidebar
        },
    )
    val posture = stringResource(
        when (win.posture) {
            Posture.Flat -> R.string.posture_flat
            Posture.Tabletop -> R.string.posture_tabletop
            Posture.Book -> R.string.posture_book
        },
    )
    val hinge = win.avoid?.let { hg ->
        if (hg.vertical) stringResource(R.string.hinge_vertical, hg.bounds.left.value.toInt())
        else stringResource(R.string.hinge_horizontal, hg.bounds.top.value.toInt())
    } ?: stringResource(R.string.hinge_none)
    Intro(stringResource(R.string.screen_sizes_intro))
    SectionLabel(stringResource(R.string.screen_now))
    val rows = listOf(
        stringResource(R.string.screen_width) to "${stringResource(R.string.dp_value, w)} · $cls",
        stringResource(R.string.screen_height) to if (win.low) stringResource(R.string.height_low, h) else stringResource(R.string.dp_value, h),
        stringResource(R.string.screen_nav) to navName,
        stringResource(R.string.screen_panes) to stringResource(if (win.twoPane) R.string.panes_two else R.string.panes_one),
        stringResource(R.string.screen_posture) to posture,
        stringResource(R.string.screen_hinge) to hinge,
    )
    rows.forEachIndexed { i, (label, value) ->
        Gapped(i > 0) {
            InfoCard(groupShape(i, rows.size)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink, modifier = Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkSub, maxLines = 2)
                }
            }
        }
    }
    SectionLabel(stringResource(R.string.screen_breakpoints))
    BreakpointBar(win.width.value)
    SectionLabel(stringResource(R.string.screen_rules))
    Rules(
        listOf(
            stringResource(R.string.screen_rule1),
            stringResource(R.string.screen_rule2),
            stringResource(R.string.screen_rule3),
            stringResource(R.string.screen_rule4),
            stringResource(R.string.screen_rule5),
            stringResource(R.string.screen_rule6),
        ),
    )
}

/** 骨組みが変わる幅（600・720・1200）の帯と、いまの窓の幅の位置 */
@Composable
private fun BreakpointBar(width: Float) {
    val L = MawaruTokens.Layout
    val marks = listOf(0f, L.bpMedium.value, L.bpTwoPane.value, L.bpLarge.value, 1600f)
    val names = listOf(stringResource(R.string.nav_dock), stringResource(R.string.nav_rail), stringResource(R.string.panes_two), stringResource(R.string.nav_sidebar))
    val maxW = marks.last()
    InfoCard(groupShape(0, 1)) {
        Row(Modifier.fillMaxWidth().height(MawaruTokens.Layout.chipHeight).clip(RoundedCornerShape(MawaruTokens.Radius.full))) {
            for (i in 0 until marks.size - 1) {
                // 窓の幅が入っている区間だけ濃くする
                val here = width >= marks[i] && (width < marks[i + 1] || i == marks.size - 2)
                Box(
                    Modifier
                        .weight(marks[i + 1] - marks[i])
                        .fillMaxHeight()
                        .padding(end = if (i < marks.size - 2) MawaruTokens.Layout.groupGap else 0.dp)
                        .background(if (here) Mw.colors.ink else Mw.colors.fill),
                )
            }
        }
        Spacer(Modifier.height(MawaruTokens.Space.s))
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until marks.size - 1) {
                Text(
                    "${marks[i].toInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Mw.colors.inkSub,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(marks[i + 1] - marks[i]),
                )
            }
        }
        Spacer(Modifier.height(MawaruTokens.Space.s))
        val at = marks.indexOfLast { width >= it }.coerceIn(0, names.lastIndex)
        Text(
            "${width.coerceAtMost(maxW * 4).toInt()} dp → ${names[at]}",
            style = MaterialTheme.typography.bodyLarge,
            color = Mw.colors.ink,
        )
    }
}

/* ---------- Look ---------- */

@Composable
private fun ColorsDemo() {
    val c = Mw.colors
    @Composable
    fun group(label: Int, items: List<Triple<String, Color, Int>>) {
        SectionLabel(stringResource(label))
        items.forEachIndexed { i, (name, color, use) ->
            Gapped(i > 0) {
                PlainRow(
                    name,
                    supporting = stringResource(use),
                    leading = { Swatch(color) },
                    trailing = { Text(hex(color), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub) },
                    shape = groupShape(i, items.size),
                    onClick = {},
                )
            }
        }
    }
    group(
        R.string.colors_surfaces,
        listOf(
            Triple("frame", c.frame, R.string.color_frame),
            Triple("card", c.card, R.string.color_card),
            Triple("raised", c.raised, R.string.color_raised),
            Triple("fill", c.fill, R.string.color_fill),
            Triple("track", c.track, R.string.color_track),
        ),
    )
    group(
        R.string.colors_text,
        listOf(
            Triple("ink", c.ink, R.string.color_ink),
            Triple("inkSub", c.inkSub, R.string.color_ink_sub),
            Triple("inkFaint", c.inkFaint, R.string.color_ink_faint),
        ),
    )
    group(
        R.string.colors_signals,
        listOf(
            Triple("accent", c.accent, R.string.color_accent),
            Triple("danger", c.danger, R.string.color_danger),
            Triple("inverse", c.inverse, R.string.color_inverse),
        ),
    )
    SectionFooter(stringResource(R.string.colors_footer))
}

@Composable
private fun TypeDemo() {
    val t = MawaruTokens.Type
    val typo = MaterialTheme.typography
    data class Style(val name: Int, val style: TextStyle, val size: Int, val line: Int, val weight: Int)
    val styles = listOf(
        Style(R.string.type_display, typo.titleLarge.copy(fontSize = t.displaySize, lineHeight = t.displayLine, fontWeight = FontWeight(t.displayWeight)), t.displaySize.value.toInt(), t.displayLine.value.toInt(), t.displayWeight),
        Style(R.string.type_title, typo.titleLarge, t.titleSize.value.toInt(), t.titleLine.value.toInt(), t.titleWeight),
        Style(R.string.type_bar_title, Mw.barTitle, t.barTitleSize.value.toInt(), t.barTitleLine.value.toInt(), t.barTitleWeight),
        Style(R.string.type_body, typo.bodyLarge, t.bodySize.value.toInt(), t.bodyLine.value.toInt(), t.bodyWeight),
        Style(R.string.type_label, typo.labelLarge, t.labelSize.value.toInt(), t.labelLine.value.toInt(), t.labelWeight),
        Style(R.string.type_caption, typo.bodySmall, t.captionSize.value.toInt(), t.captionLine.value.toInt(), t.captionWeight),
    )
    Spacer(Modifier.height(MawaruTokens.Space.s))
    styles.forEachIndexed { i, s ->
        Box(Modifier.padding(top = if (i > 0) MawaruTokens.Layout.groupGap else 0.dp)) {
            InfoCard(groupShape(i, styles.size)) {
                Text(stringResource(s.name), style = s.style, color = Mw.colors.ink)
                Text(stringResource(R.string.type_spec, s.size, s.line, s.weight), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            }
        }
    }
    SectionFooter(stringResource(R.string.type_footer))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsDemo() {
    @Composable
    fun cell(icon: ImageVector, tint: Color = Mw.colors.ink) {
        Box(Modifier.size(MawaruTokens.Layout.iconButton + MawaruTokens.Space.s), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
        }
    }
    val line = with(MawaruIcons) {
        listOf(
            Menu, MoreVert, Search, ArrowBack, ArrowForward, ChevronRight, Add, Check, Close, Share, Copy, Pencil, Trash,
            Sort, LayoutGrid, Typography, Settings, Wifi, WifiOff, Moon, Refresh, Language, Info, Mail, Bell, Message, User, Inbox, SearchOff,
        )
    }
    SectionLabel(stringResource(R.string.icons_line))
    InfoCard(RoundedCornerShape(MawaruTokens.Radius.group)) {
        FlowRow { line.forEach { cell(it) } }
    }
    SectionLabel(stringResource(R.string.icons_filled))
    InfoCard(RoundedCornerShape(MawaruTokens.Radius.group)) {
        FlowRow {
            with(MawaruIcons) {
                listOf(Layers to LayersFilled, Dashboard to DashboardFilled, Animation to AnimationFilled, Widgets to WidgetsFilled).forEach { (a, b) ->
                    cell(a, Mw.colors.inkSub)
                    cell(b)
                }
            }
        }
    }
    SectionFooter(stringResource(R.string.icons_footer))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShadowsDemo() {
    Intro(stringResource(R.string.shadows_intro))
    // 左：Android 標準の elevation（比べるためだけに Material の Surface を直接使う）、右：キットの影
    @Composable
    fun pair(title: Int, use: Int, androidDp: Int, level: MawaruShadow, shape: Shape, w: Dp, h: Dp) {
        SectionLabel(stringResource(title))
        Text(
            stringResource(use),
            style = MaterialTheme.typography.bodyMedium,
            color = Mw.colors.inkSub,
            modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs),
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = MawaruTokens.Space.xl),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.Surface(
                    modifier = Modifier.size(w, h),
                    shape = shape,
                    color = Mw.colors.raised,
                    shadowElevation = androidDp.dp,
                ) {}
                Spacer(Modifier.height(MawaruTokens.Space.l))
                Text(stringResource(R.string.shadow_android, androidDp), style = MaterialTheme.typography.labelLarge, color = Mw.colors.inkSub)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(w, h).mawaruShadow(level, shape).clip(shape).background(Mw.colors.raised))
                Spacer(Modifier.height(MawaruTokens.Space.l))
                Text(stringResource(R.string.shadow_kit), style = MaterialTheme.typography.labelLarge, color = Mw.colors.inkSub)
            }
        }
    }
    pair(R.string.shadow_float, R.string.shadow_float_use, 6, MawaruShadow.Float, CircleShape, MawaruTokens.Layout.floatingDockAction, MawaruTokens.Layout.floatingDockAction)
    pair(R.string.shadow_overlay, R.string.shadow_overlay_use, 3, MawaruShadow.Overlay, RoundedCornerShape(MawaruTokens.Radius.menu), 140.dp, 96.dp)
    Rules(listOf(stringResource(R.string.shadow_rule1), stringResource(R.string.shadow_rule2), stringResource(R.string.shadow_rule3)))
}

@Composable
private fun ShapeDemo() {
    val r = MawaruTokens.Radius
    val corners = listOf(
        Triple(R.string.corner_sheet, r.sheet, false),
        Triple(R.string.corner_dialog, r.dialog, false),
        Triple(R.string.corner_panel, r.panel, false),
        Triple(R.string.corner_group, r.group, false),
        Triple(R.string.corner_menu_item, r.menuItem, false),
        Triple(R.string.corner_inner, r.groupInner, false),
        Triple(R.string.corner_capsule, r.full, true),
    )
    SectionLabel(stringResource(R.string.corners))
    corners.forEachIndexed { i, (name, radius, capsule) ->
        Gapped(i > 0) {
            PlainRow(
                stringResource(name),
                leading = {
                    Box(
                        Modifier
                            .width(72.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(topStart = radius, topEnd = if (capsule) radius else 0.dp, bottomStart = if (capsule) radius else 0.dp))
                            .background(Mw.colors.fill),
                    )
                },
                trailing = {
                    Text(
                        if (capsule) stringResource(R.string.capsule) else stringResource(R.string.dp_value, radius.value.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Mw.colors.inkSub,
                    )
                },
                shape = groupShape(i, corners.size),
                onClick = {},
            )
        }
    }
    val s = MawaruTokens.Space
    val spaces = listOf("xs" to s.xs, "s" to s.s, "m" to s.m, "l" to s.l, "xl" to s.xl, "xxl" to s.xxl, "xxxl" to s.xxxl)
    SectionLabel(stringResource(R.string.spacing))
    spaces.forEachIndexed { i, (name, v) ->
        Gapped(i > 0) {
            PlainRow(
                name,
                leading = {
                    Box(Modifier.width(56.dp).height(24.dp), contentAlignment = Alignment.CenterStart) {
                        Box(Modifier.width(v).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Mw.colors.ink))
                    }
                },
                trailing = { Text(stringResource(R.string.dp_value, v.value.toInt()), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub) },
                shape = groupShape(i, spaces.size),
                onClick = {},
            )
        }
    }
    SectionFooter(stringResource(R.string.shape_footer))
}
