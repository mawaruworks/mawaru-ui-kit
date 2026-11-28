package works.mawaru.uikit

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.ProvideMawaruWindow
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.containers.sheetBottomPadding
import works.mawaru.uikit.theme.MawaruTheme

/**
 * 段のあるシートの中の一覧が、全画面まで引き上げたあとにスクロールできるかの検査。
 * 1回目の上スワイプでシートが全画面になり、2回目で一覧が進むはず。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class SheetScrollTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun listScrollsInFullDetentSheet() {
        val list = LazyListState()
        rule.setContent {
            MawaruTheme {
                ProvideMawaruWindow {
                    MawaruSheet(nav = rememberSheetNav(Unit), title = { "Places" }, onDismiss = {}, detents = true) {
                        LazyColumn(Modifier.fillMaxSize().testTag("list"), state = list, contentPadding = sheetBottomPadding()) {
                            items((0 until 40).toList()) { i -> Text("Row $i", Modifier.fillMaxWidth().height(72.dp)) }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        fun report(step: String) {
            val n = rule.onNodeWithTag("list").fetchSemanticsNode()
            println("sheet-scroll $step: list bounds=${n.boundsInRoot} first=${list.firstVisibleItemIndex}/${list.firstVisibleItemScrollOffset} canFwd=${list.canScrollForward} visible=${list.layoutInfo.visibleItemsInfo.size} viewport=${list.layoutInfo.viewportSize}")
        }
        report("open")
        repeat(3) { k ->
            rule.onNodeWithTag("list").performTouchInput { swipeUp(startY = bottom - 20f, endY = top + 20f, durationMillis = 600) }
            rule.mainClock.advanceTimeBy(1500)
            rule.waitForIdle()
            report("swipe${k + 1}")
        }
        assertTrue("一覧がスクロールしていません（first=${list.firstVisibleItemIndex}）", list.firstVisibleItemIndex > 0)
    }
}
