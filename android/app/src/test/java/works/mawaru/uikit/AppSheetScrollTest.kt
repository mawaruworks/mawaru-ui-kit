package works.mawaru.uikit

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.or
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 見本アプリそのもの（MainActivity）で「Resizable sheet」を開き、一覧がスクロールするかを見る */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class AppSheetScrollTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun places(): String {
        val nodes = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        return nodes.mapNotNull { n ->
            val t = n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: return@mapNotNull null
            if (t.startsWith("Place ")) "$t@${n.boundsInRoot.top.toInt()}" else null
        }.joinToString(", ")
    }

    @Test
    fun resizableSheetScrollsInApp() {
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Resizable sheet").fetchSemanticsNodes().isEmpty()) {
            val tab = hasText("Containers") or hasContentDescription("Containers")
            val found = rule.onAllNodes(tab, useUnmergedTree = true).fetchSemanticsNodes()
            println("app-sheet tabs found=${found.size}")
            if (found.isEmpty()) {
                val all = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) or SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true).fetchSemanticsNodes()
                println("app-sheet screen: " + all.joinToString(" | ") { (it.config.getOrNull(SemanticsProperties.Text)?.joinToString { t -> t.text } ?: "") + "/" + (it.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "") })
            }
            rule.onAllNodes(tab, useUnmergedTree = true)[0].performClick()
            rule.mainClock.advanceTimeBy(1000)
            rule.waitForIdle()
        }
        runCatching { rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Resizable sheet")) }
        rule.onNodeWithText("Resizable sheet").performClick()
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        println("app-sheet open: ${places()}")
        repeat(3) { k ->
            rule.onAllNodes(hasText("Place ", substring = true), useUnmergedTree = true)[1].performTouchInput {
                swipeUp(startY = centerY, endY = centerY - 1300f, durationMillis = 300)
            }
            rule.mainClock.advanceTimeBy(2000)
            rule.waitForIdle()
            println("app-sheet swipe${k + 1}: ${places()}")
        }
    }
}
