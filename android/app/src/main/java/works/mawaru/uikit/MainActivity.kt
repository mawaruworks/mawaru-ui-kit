package works.mawaru.uikit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import works.mawaru.uikit.containers.PlatformTransitions as T
import works.mawaru.uikit.containers.MawaruBackdrop
import works.mawaru.uikit.containers.ProvideMawaruWindow
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.ui.EditorScreen
import works.mawaru.uikit.ui.HomeScreen
import works.mawaru.uikit.ui.PageScreen
import works.mawaru.uikit.ui.PickersScreen
import works.mawaru.uikit.ui.FormsScreen
import works.mawaru.uikit.ui.SignUpScreen
import works.mawaru.uikit.ui.CheckoutScreen
import works.mawaru.uikit.ui.ComponentPage
import works.mawaru.uikit.ui.BasicsPage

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

/*
 * 遷移は Android 本体の画面切り替えと同じ値（containers/Transitions.kt）。
 * 戻るジェスチャー（予測型戻る）中は、Navigation Compose が pop の動きを指の位置に合わせて進める。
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
              // 全画面のシートの後ろでページを奥へ下げるための包み（containers/Backdrop.kt）
              MawaruBackdrop {
                val nav = rememberNavController()
                NavHost(
                    navController = nav,
                    startDestination = Routes.Home,
                    enterTransition = { T.pageEnter },
                    exitTransition = { T.pageExit },
                    popEnterTransition = { T.pagePopEnter },
                    popExitTransition = { T.pagePopExit },
                ) {
                    composable(
                        Routes.Home,
                        exitTransition = {
                            if (targetState.destination.route == Routes.Editor) ExitTransition.KeepUntilTransitionsFinished else T.pageExit
                        },
                        popEnterTransition = {
                            if (initialState.destination.route == Routes.Editor) EnterTransition.None else T.pagePopEnter
                        },
                    ) {
                        Box(with(T) { pageSurface() }) {
                            HomeScreen(
                                onOpenPage = { nav.navigate(Routes.Page) },
                                onOpenEditor = { nav.navigate(Routes.Editor) },
                                onOpenPickers = { nav.navigate(Routes.Pickers) },
                                onOpenForms = { nav.navigate(Routes.Forms) },
                                onOpenComponent = { key -> nav.navigate("component/$key") },
                                onOpenBasics = { key -> nav.navigate("basics/$key") },
                                useAllo = useAllo,
                                onToggleFont = { useAllo = !useAllo },
                            )
                        }
                    }
                    composable(Routes.Page) {
                        Box(with(T) { pageSurface() }) { PageScreen(onBack = { nav.popBackStack() }) }
                    }
                    composable(Routes.Component) { entry ->
                        val key = entry.arguments?.getString("key").orEmpty()
                        Box(with(T) { pageSurface() }) { ComponentPage(key, onBack = { nav.popBackStack() }) }
                    }
                    composable(Routes.Basics) { entry ->
                        val key = entry.arguments?.getString("key").orEmpty()
                        Box(with(T) { pageSurface() }) { BasicsPage(key, onBack = { nav.popBackStack() }) }
                    }
                    composable(Routes.Pickers) {
                        Box(with(T) { pageSurface() }) { PickersScreen(onBack = { nav.popBackStack() }) }
                    }
                    composable(Routes.Forms) {
                        Box(with(T) { pageSurface() }) {
                            FormsScreen(
                                onBack = { nav.popBackStack() },
                                onOpenSignUp = { nav.navigate(Routes.SignUp) },
                                onOpenCheckout = { nav.navigate(Routes.Checkout) },
                            )
                        }
                    }
                    composable(Routes.SignUp) {
                        Box(with(T) { pageSurface() }) { SignUpScreen(onBack = { nav.popBackStack() }) }
                    }
                    composable(Routes.Checkout) {
                        Box(with(T) { pageSurface() }) { CheckoutScreen(onBack = { nav.popBackStack() }) }
                    }
                    composable(
                        Routes.Editor,
                        enterTransition = { T.sheetEnter },
                        popExitTransition = { T.sheetExit },
                    ) {
                        EditorScreen(onClose = { nav.popBackStack() })
                    }
                }
              }
             }
            }
        }
    }
}
