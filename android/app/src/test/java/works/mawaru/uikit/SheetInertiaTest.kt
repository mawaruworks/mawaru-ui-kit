package works.mawaru.uikit

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * シートの慣性（iOS 式）：離した速さで行き先が決まる。
 * 全画面から強く下へ払うと、半分で止まらずに一気に閉じる。そっと少し引いて離すと元の段へ戻る。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class SheetInertiaTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    private fun titleTop(title: String): Float? =
        rule.onAllNodesWithText(title, useUnmergedTree = true).fetchSemanticsNodes().lastOrNull()?.boundsInRoot?.top

    private fun openDetentSheet() {
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Resizable sheet").fetchSemanticsNodes().isEmpty()) {
            val tab = hasText("Containers") or hasContentDescription("Containers")
            rule.onAllNodes(tab, useUnmergedTree = true)[0].performClick()
            settle()
        }
        runCatching { rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Resizable sheet")) }
        rule.onNodeWithText("Resizable sheet").performClick()
        settle()
    }

    @Test
    fun sheetStateExposesDraggableState() {
        // シートの慣性は標準の SheetState の中の段つきドラッグの状態を名前で取り出している。Material の更新で名前が変わったら気づけるように
        val names = Class.forName("androidx.compose.material3.SheetState").declaredMethods.map { it.name }.filter { it.contains("nchored", ignoreCase = true) }
        println("inertia sheet-state methods: $names")
        assertTrue("SheetState should have getAnchoredDraggableState*", names.any { it.startsWith("getAnchoredDraggableState") })
    }

    @Test
    fun hardFlickFromFullDismisses() {
        openDetentSheet()
        val title = rule.activity.getString(R.string.places)
        val half = titleTop(title)
        println("inertia half: $half")
        // ヘッダーをゆっくり上へ引いて全画面へ
        rule.onAllNodesWithText(title, useUnmergedTree = true).onLast().performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 900f, durationMillis = 600)
        }
        settle()
        val full = titleTop(title)
        println("inertia full: $full")
        assertTrue("sheet should expand", full != null && half != null && full < half - 200f)

        // 少しだけそっと引いて離す → 全画面に戻る
        rule.onAllNodesWithText(title, useUnmergedTree = true).onLast().performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 150f, durationMillis = 900)
        }
        settle()
        val back = titleTop(title)
        println("inertia gentle: $back")
        assertTrue("gentle pull should return to full", back != null && abs(back - full!!) < 4f)

        // 強く下へ払う → 半分で止まらず閉じる
        rule.onAllNodesWithText(title, useUnmergedTree = true).onLast().performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 700f, durationMillis = 60)
        }
        settle()
        val after = rule.onAllNodesWithText("Place ", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size
        println("inertia after hard flick: title=${titleTop(title)} places=$after")
        assertTrue("hard flick from full should dismiss the sheet", after == 0)
    }

    @Test
    fun quickFlickUpOnListFromHalfReachesFull() {
        // 半分から中身（一覧）を素早く上へ払う → 全画面で止まる（元の半分へ戻されない）
        openDetentSheet()
        val title = rule.activity.getString(R.string.places)
        val half = titleTop(title)
        rule.onAllNodesWithText("Place ", substring = true, useUnmergedTree = true).onFirst().performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 500f, durationMillis = 120)
        }
        settle()
        val after = titleTop(title)
        println("inertia list flick: half=$half after=$after")
        assertTrue("quick flick up on the list should reach full", after != null && half != null && after < half - 200f)
    }

    @Test
    fun mediumFlickFromFullStopsAtHalf() {
        // 全画面からふつうの速さで下へ払う → 閉じずに半分で止まる（iOS のシートと同じく、まず次の段へ）
        openDetentSheet()
        val title = rule.activity.getString(R.string.places)
        val half = titleTop(title)
        rule.onAllNodesWithText(title, useUnmergedTree = true).onLast().performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 900f, durationMillis = 600)
        }
        settle()
        rule.onAllNodesWithText(title, useUnmergedTree = true).onLast().performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 450f, durationMillis = 110)
        }
        settle()
        val after = titleTop(title)
        println("inertia medium flick: half=$half after=$after")
        assertTrue("medium flick from full should stop at half", after != null && half != null && abs(after - half) < 4f)
    }
}
