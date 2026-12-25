package works.mawaru.uikit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import works.mawaru.uikit.containers.PlatformTransitions as T
import works.mawaru.uikit.containers.LocalMawaruWindow
import works.mawaru.uikit.containers.LocalPaneRoot
import works.mawaru.uikit.containers.MawaruBackdrop
import works.mawaru.uikit.containers.MawaruFormSheet
import works.mawaru.uikit.containers.ProvideMawaruWindow
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.ui.BasicsPage
import works.mawaru.uikit.ui.CheckoutScreen
import works.mawaru.uikit.ui.ComponentPage
import works.mawaru.uikit.ui.DetailPane
import works.mawaru.uikit.ui.EditorDraft
import works.mawaru.uikit.ui.EditorScreen
import works.mawaru.uikit.ui.FormsScreen
import works.mawaru.uikit.ui.HomeScreen
import works.mawaru.uikit.ui.PageScreen
import works.mawaru.uikit.ui.PickersScreen
import works.mawaru.uikit.ui.SignUpScreen

private object Routes {
    const val Home = "home"
    const val Page = "page"
    const val Editor = "editor"
    const val Pickers = "pickers"
    const val Forms = "forms"
    const val SignUp = "signup"
    const val Checkout = "checkout"
    // 部品のページと Basics のページ（key は ui/Catalog.kt の行）
    const val Component = "component/{key}"
    const val Basics = "basics/{key}"
}

/** 行き先の実際の文字列（"component/buttons" など）。NavHost の行き先の型（"component/{key}"）に引数を入れる */
private fun NavBackStackEntry.realRoute(): String? {
    val r = destination.route ?: return null
    val key = arguments?.getString("key")
    return if (key != null) r.replace("{key}", key) else r
}

/** その行き先が、どのタブの一覧から開いたものか（2枚並べで、タブを切り替えたときに右側を残すかどうかに使う） */
private fun belongsToTab(route: String, tab: Int): Boolean = when (tab) {
    0 -> route.startsWith("component/") || route in setOf(Routes.Pickers, Routes.Forms, Routes.SignUp, Routes.Checkout)
    2 -> route.startsWith("basics/")
    else -> route == Routes.Page
}

/** 2枚並べのとき、タブを開いたら最初から右に出しておく行（Pixel の設定アプリと同じく、いつも何かを選んでおく） */
private fun firstOfTab(tab: Int): String? = when (tab) {
    0 -> "component/buttons"
    2 -> "basics/layers"
    else -> null
}

/** 1枚のページ。スマホでは NavHost の行き先として、2枚並べでは右側に出す */
@Composable
private fun RoutePage(route: String, onBack: () -> Unit, push: (String) -> Unit) {
    when {
        route == Routes.Page -> PageScreen(onBack = onBack)
        route == Routes.Pickers -> PickersScreen(onBack = onBack)
        route == Routes.Forms -> FormsScreen(
            onBack = onBack,
            onOpenSignUp = { push(Routes.SignUp) },
            onOpenCheckout = { push(Routes.Checkout) },
        )
        route == Routes.SignUp -> SignUpScreen(onBack = onBack)
        route == Routes.Checkout -> CheckoutScreen(onBack = onBack)
        route.startsWith("component/") -> ComponentPage(route.removePrefix("component/"), onBack = onBack)
        route.startsWith("basics/") -> BasicsPage(route.removePrefix("basics/"), onBack = onBack)
    }
}

/**
 * 2枚並べの右側：ページの積み重ね（[stack] の下が根）。根を選び直すとフェードで入れ替わり（Material の一覧と中身と同じ）、
 * 中で一段進む（Forms → Sign up など）と、スマホと同じ横からの切り替えになる。戻る操作は右側の中で戻る。
 */
@Composable
private fun DetailStack(stack: SnapshotStateList<String>, push: (String) -> Unit) {
    if (stack.isEmpty()) return
    val pop: () -> Unit = { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = stack.size > 1) { pop() }
    AnimatedContent(
        targetState = stack.toList(),
        transitionSpec = {
            when {
                targetState.size > initialState.size -> T.pageEnter togetherWith T.pageExit
                // 戻るときは消えていく今の画面を上に重ねる（NavHost と同じ）
                targetState.size < initialState.size ->
                    (T.pagePopEnter togetherWith T.pagePopExit).apply { targetContentZIndex = -1f }
                else -> fadeIn(MawaruMotion.effects()) togetherWith fadeOut(MawaruMotion.effectsFast())
            }
        },
        contentKey = { "${it.size}:${it.lastOrNull()}" },
        label = "detail",
    ) { s ->
        val route = s.lastOrNull() ?: return@AnimatedContent
        // 根のページでは左上の「戻る」を出さない（一覧が左に見えているため）
        CompositionLocalProvider(LocalPaneRoot provides (s.size == 1)) {
            Box(with(T) { pageSurface() }) { RoutePage(route, onBack = pop, push = push) }
        }
    }
}

/*
 * 遷移は Android 本体の画面切り替えと同じ値（containers/Transitions.kt）。
 * 戻るジェスチャー（予測型戻る）中は、Navigation Compose が pop の動きを指の位置に合わせて進める。
 *
 * 画面の大きさ（spec 8）：
 *   - 幅 720 以上（または縦の折れ目）では、一覧の行で開くページを NavHost に積まず、右側（DetailStack）に出す
 *   - 幅 600 以上では、全画面シート（新規作成）を中央のフォームシートで出す
 *   - 開いたり閉じたりして幅が変わったら、開いていたページとシートを、もう一方の形へ動きなしで移す（続きから使える）
 */
@OptIn(ExperimentalAnimationApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            // 試し：Allo と標準フォントを上部バーの「その他」メニューから切り替えて見比べる
            var useAllo by rememberSaveable { mutableStateOf(true) }
            MawaruTheme(useAllo = useAllo) {
             // 窓の幅・高さと折れ方を測って配る（containers/Adaptive.kt）。骨組みはこれで切り替わる
             ProvideMawaruWindow {
              // シートの重なりを配る包み（重ねたとき下のシートが奥へ下がる）（containers/Backdrop.kt）
              MawaruBackdrop {
                val win = LocalMawaruWindow.current
                val nav = rememberNavController()
                // 2枚並べの右側に出しているページ（下が根）
                val detail = rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>({ it.toList() }, { it.toMutableStateList() })) {
                    mutableStateListOf()
                }
                // 右側の根を自分で選んだか。タブを開いたときに自動で出した最初の行は、閉じたときにスマホのページとして持ち越さない
                var detailChosen by rememberSaveable { mutableStateOf(false) }
                // 開閉で並べ替える間は、画面の切り替えの動きを付けない
                var instant by remember { mutableStateOf(false) }
                val draft = remember { EditorDraft() }
                var formSheet by rememberSaveable { mutableStateOf(false) }

                val open: (String) -> Unit = { route ->
                    if (win.twoPane) {
                        detail.clear()
                        detail.add(route)
                        detailChosen = true
                    } else {
                        nav.navigate(route)
                    }
                }
                val push: (String) -> Unit = { route -> if (win.twoPane && detail.isNotEmpty()) detail.add(route) else nav.navigate(route) }
                val openEditor: () -> Unit = { if (win.compact) nav.navigate(Routes.Editor) else formSheet = true }
                val closeEditor: () -> Unit = {
                    draft.clear()
                    if (formSheet) formSheet = false else nav.popBackStack()
                }

                // 開閉・回転・分割で幅が変わったら、開いていたものをもう一方の形へ移す
                LaunchedEffect(win.twoPane, win.compact) {
                    var moved = false
                    val top = nav.currentBackStackEntry?.destination?.route
                    if (!win.compact && top == Routes.Editor) {
                        // 全画面シート → 中央のフォームシート（書きかけはそのまま）
                        instant = true; moved = true
                        nav.popBackStack()
                        formSheet = true
                    } else if (win.compact && formSheet) {
                        formSheet = false
                        instant = true; moved = true
                        nav.navigate(Routes.Editor)
                    }
                    if (win.twoPane) {
                        // スマホで開いていたページ → 右側。左に一覧が出て、そのページが選ばれた状態になる
                        val pages = nav.currentBackStack.value.mapNotNull { it.realRoute() }
                            .filter { it != Routes.Home && it != Routes.Editor }
                        if (pages.isNotEmpty()) {
                            instant = true; moved = true
                            detail.clear()
                            detail.addAll(pages)
                            detailChosen = true
                            nav.popBackStack(Routes.Home, inclusive = false)
                        }
                    } else if (detail.isNotEmpty()) {
                        // 右側 → スマホのページ。戻る操作で一覧に戻れる
                        val pages = detail.toList()
                        val keep = detailChosen
                        detail.clear()
                        detailChosen = false
                        if (keep) {
                            instant = true; moved = true
                            pages.forEach { nav.navigate(it) }
                        }
                    }
                    if (moved) {
                        withFrameNanos { }
                        withFrameNanos { }
                        instant = false
                    }
                }

                NavHost(
                    navController = nav,
                    startDestination = Routes.Home,
                    enterTransition = { if (instant) EnterTransition.None else T.pageEnter },
                    exitTransition = { if (instant) ExitTransition.None else T.pageExit },
                    popEnterTransition = { if (instant) EnterTransition.None else T.pagePopEnter },
                    popExitTransition = { if (instant) ExitTransition.None else T.pagePopExit },
                ) {
                    composable(
                        Routes.Home,
                        exitTransition = {
                            when {
                                instant -> ExitTransition.None
                                targetState.destination.route == Routes.Editor -> ExitTransition.KeepUntilTransitionsFinished
                                else -> T.pageExit
                            }
                        },
                        popEnterTransition = {
                            if (instant || initialState.destination.route == Routes.Editor) EnterTransition.None else T.pagePopEnter
                        },
                    ) {
                        Box(with(T) { pageSurface() }) {
                            HomeScreen(
                                onOpenPage = { open(Routes.Page) },
                                onOpenEditor = openEditor,
                                onOpenPickers = { open(Routes.Pickers) },
                                onOpenForms = { open(Routes.Forms) },
                                onOpenComponent = { key -> open("component/$key") },
                                onOpenBasics = { key -> open("basics/$key") },
                                useAllo = useAllo,
                                onToggleFont = { useAllo = !useAllo },
                                detail = if (!win.twoPane) null else DetailPane(
                                    root = detail.firstOrNull(),
                                    onTab = { t ->
                                        // タブを切り替えたら、右側をそのタブの最初の行にする（そのタブのページを出していれば残す）
                                        if (detail.firstOrNull()?.let { belongsToTab(it, t) } != true) {
                                            detail.clear()
                                            detailChosen = false
                                            firstOfTab(t)?.let { detail.add(it) }
                                        }
                                    },
                                    content = { DetailStack(detail, push) },
                                ),
                            )
                        }
                    }
                    composable(Routes.Page) {
                        Box(with(T) { pageSurface() }) { RoutePage(Routes.Page, onBack = { nav.popBackStack() }, push = push) }
                    }
                    composable(Routes.Component) { entry ->
                        val key = entry.arguments?.getString("key").orEmpty()
                        Box(with(T) { pageSurface() }) { RoutePage("component/$key", onBack = { nav.popBackStack() }, push = push) }
                    }
                    composable(Routes.Basics) { entry ->
                        val key = entry.arguments?.getString("key").orEmpty()
                        Box(with(T) { pageSurface() }) { RoutePage("basics/$key", onBack = { nav.popBackStack() }, push = push) }
                    }
                    for (r in listOf(Routes.Pickers, Routes.Forms, Routes.SignUp, Routes.Checkout)) {
                        composable(r) {
                            Box(with(T) { pageSurface() }) { RoutePage(r, onBack = { nav.popBackStack() }, push = push) }
                        }
                    }
                    composable(
                        Routes.Editor,
                        enterTransition = { if (instant) EnterTransition.None else T.sheetEnter },
                        popExitTransition = { if (instant) ExitTransition.None else T.sheetExit },
                    ) {
                        EditorScreen(onClose = closeEditor, draft = draft)
                    }
                }

                if (formSheet) {
                    MawaruFormSheet(onDismissRequest = closeEditor) {
                        EditorScreen(onClose = closeEditor, draft = draft)
                    }
                }
              }
             }
            }
        }
    }
}
