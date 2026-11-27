package works.mawaru.uikit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.ui.EditorScreen
import works.mawaru.uikit.ui.HomeScreen
import works.mawaru.uikit.ui.PageScreen

private object Routes {
    const val Home = "home"
    const val Page = "page"
    const val Editor = "editor"
}

/** 遷移：ページは横から、全画面シートは下から（下の画面は動かさない） */
private object Transitions {
    val pageEnter: EnterTransition =
        slideInHorizontally(MawaruMotion.spatial<IntOffset>()) { it / 4 } + fadeIn(MawaruMotion.effects())
    val pageExit: ExitTransition =
        slideOutHorizontally(MawaruMotion.spatial<IntOffset>()) { -it / 8 } + fadeOut(MawaruMotion.effectsFast())
    val pagePopEnter: EnterTransition =
        slideInHorizontally(MawaruMotion.spatial<IntOffset>()) { -it / 8 } + fadeIn(MawaruMotion.effects())
    val pagePopExit: ExitTransition =
        slideOutHorizontally(MawaruMotion.spatialFast<IntOffset>()) { it / 4 } + fadeOut(MawaruMotion.effectsFast())
    val sheetEnter: EnterTransition = slideInVertically(MawaruMotion.spatial<IntOffset>()) { it }
    val sheetExit: ExitTransition = slideOutVertically(MawaruMotion.spatialFast<IntOffset>()) { it }
    val stay: ExitTransition = fadeOut(MawaruMotion.effectsSlow(), targetAlpha = 0.999f)
    val stayEnter: EnterTransition = fadeIn(MawaruMotion.effectsSlow(), initialAlpha = 0.999f)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            // 試し：Allo と標準フォントを上部バーの「その他」メニューから切り替えて見比べる
            var useAllo by rememberSaveable { mutableStateOf(true) }
            MawaruTheme(useAllo = useAllo) {
                val nav = rememberNavController()
                NavHost(
                    navController = nav,
                    startDestination = Routes.Home,
                    enterTransition = { Transitions.pageEnter },
                    exitTransition = { Transitions.pageExit },
                    popEnterTransition = { Transitions.pagePopEnter },
                    popExitTransition = { Transitions.pagePopExit },
                ) {
                    composable(
                        Routes.Home,
                        exitTransition = {
                            if (targetState.destination.route == Routes.Editor) Transitions.stay else Transitions.pageExit
                        },
                        popEnterTransition = {
                            if (initialState.destination.route == Routes.Editor) Transitions.stayEnter else Transitions.pagePopEnter
                        },
                    ) {
                        HomeScreen(
                            onOpenPage = { nav.navigate(Routes.Page) },
                            onOpenEditor = { nav.navigate(Routes.Editor) },
                            useAllo = useAllo,
                            onToggleFont = { useAllo = !useAllo },
                        )
                    }
                    composable(Routes.Page) { PageScreen(onBack = { nav.popBackStack() }) }
                    composable(
                        Routes.Editor,
                        enterTransition = { Transitions.sheetEnter },
                        popExitTransition = { Transitions.sheetExit },
                    ) {
                        EditorScreen(onClose = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
