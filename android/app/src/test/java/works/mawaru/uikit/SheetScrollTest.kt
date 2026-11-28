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
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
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
        // 指で弾く（実機の速いスワイプ）：下へ戻す→上へ進める
        repeat(2) { k ->
            rule.onNodeWithTag("list").performTouchInput { swipeDown(startY = top + 200f, endY = top + 900f, durationMillis = 80) }
            rule.mainClock.advanceTimeBy(2000)
            rule.waitForIdle()
            report("flingDown${k + 1}")
        }
        repeat(2) { k ->
            rule.onNodeWithTag("list").performTouchInput { swipeUp(startY = top + 1500f, endY = top + 800f, durationMillis = 80) }
            rule.mainClock.advanceTimeBy(2000)
            rule.waitForIdle()
            report("flingUp${k + 1}")
        }
    }

    @Test
    fun flingFromHalfThenScroll() {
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
            println("sheet-fling $step: list bounds=${n.boundsInRoot} first=${list.firstVisibleItemIndex}/${list.firstVisibleItemScrollOffset}")
        }
        report("open")
        // 半分から短く速く弾いて全画面へ、そのあと短い上スワイプ（画面の中だけ）を何度か
        rule.onNodeWithTag("list").performTouchInput { swipeUp(startY = top + 600f, endY = top + 100f, durationMillis = 80) }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        report("fling1")
        repeat(3) { k ->
            rule.onNodeWithTag("list").performTouchInput { swipeUp(startY = top + 1800f, endY = top + 600f, durationMillis = 300) }
            rule.mainClock.advanceTimeBy(2000)
            rule.waitForIdle()
            report("drag${k + 1}")
        }
        assertTrue("弾いたあと一覧がスクロールしていません（first=${list.firstVisibleItemIndex}）", list.firstVisibleItemIndex > 0)
    }

    /** Kinari の手順：半分から一続きで引き上げて、全画面になったあとも指を止めずに一覧を進め、離す。そのあともう一度スクロール */
    @Test(timeout = 120_000)
    fun oneLongDragThenScrollAgain() {
        val list = LazyListState()
        rule.mainClock.autoAdvance = false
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
        rule.mainClock.advanceTimeBy(2000)
        fun report(step: String) {
            val n = rule.onNodeWithTag("list").fetchSemanticsNode()
            println("sheet-long $step: list top=${n.boundsInRoot.top} first=${list.firstVisibleItemIndex}/${list.firstVisibleItemScrollOffset} scrolling=${list.isScrollInProgress}")
        }
        report("open")
        // 一覧の上端（半分の位置、画面の中）から、画面の上端近くまで一続きで
        rule.onNodeWithTag("list").performTouchInput {
            swipe(start = Offset(centerX, 200f), end = Offset(centerX, 200f - 2400f), durationMillis = 500)
        }
        for (t in 1..6) {
            rule.mainClock.advanceTimeBy(500)
            report("after-long ${t * 500}ms")
        }
        val before = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        rule.onNodeWithTag("list").performTouchInput {
            swipe(start = Offset(centerX, 2000f), end = Offset(centerX, 900f), durationMillis = 400)
        }
        for (t in 1..4) {
            rule.mainClock.advanceTimeBy(500)
            report("second ${t * 500}ms")
        }
        val after = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        assertTrue("2回目のスクロールで一覧が動いていません（$before → $after）", after != before)
    }
}
