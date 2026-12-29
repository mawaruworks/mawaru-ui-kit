package works.mawaru.uikit

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.ui.BarIcon
import works.mawaru.uikit.ui.BarIconGroup
import works.mawaru.uikit.ui.groupIconShape
import works.mawaru.uikit.ui.headerIconGroupMetrics

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w427dp-h915dp-xxhdpi")
class HeaderIconGroupTest {
    @get:Rule val rule = createComposeRule()

    @Test fun threshold() {
        assertEquals(44.dp, headerIconGroupMetrics(320.dp).buttonWidth)
        assertEquals(44.dp, headerIconGroupMetrics(399.dp).buttonWidth)
        assertEquals(52.dp, headerIconGroupMetrics(400.dp).buttonWidth)
    }

    @Test fun compactGroup() = checkGroup(360, 44, 4)
    @Test fun regularGroup() = checkGroup(427, 52, 2)

    private fun checkGroup(window: Int, button: Int, gap: Int) {
        val clicks = mutableListOf<String>()
        rule.setContent {
            val config = Configuration(LocalConfiguration.current).apply { screenWidthDp = window }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MawaruTheme {
                    Box(Modifier.testTag("actions")) {
                        BarIconGroup {
                            BarIcon(MawaruIcons.Search, "Search", groupIconShape(0, 2)) { clicks += "search" }
                            BarIcon(MawaruIcons.MoreVert, "More", groupIconShape(1, 2)) { clicks += "more" }
                        }
                    }
                }
            }
        }
        rule.onNodeWithTag("actions").assertWidthIsEqualTo((button * 2 + gap).dp + MawaruTokens.Space.s * 2)
        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.runOnIdle { assertEquals(listOf("search", "more"), clicks) }
    }
}
