package works.mawaru.uikit

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.Mw
import java.util.Locale

/** 一時的な計測：アイコンの中心と文字の墨の中心の上下のずれ（px, xxhdpi） */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class AlignProbeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val center = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

    @Composable
    private fun Probe(tag: String, text: String, style: TextStyle) {
        Row(Modifier.testTag(tag).background(Color.Black).height(48.dp).width(300.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(18.dp).background(Color.White)) }
            Spacer(Modifier.width(16.dp))
            Text(text, style = style, color = Color.White)
        }
    }

    private fun run(ja: Boolean) {
        val text = if (ja) "言語の設定（いま）" else "Language settings"
        val names = listOf("body", "bodyMedium", "titleMedium", "labelLarge", "barTitle", "titleLarge")
        rule.setContent {
            val cfg = Configuration(LocalConfiguration.current).apply { setLocale(if (ja) Locale.JAPANESE else Locale.ENGLISH) }
            val ctx = LocalContext.current.createConfigurationContext(cfg)
            CompositionLocalProvider(LocalConfiguration provides cfg, LocalResources provides ctx.resources) {
                MawaruTheme(darkTheme = true, useAllo = true) {
                    val t = MaterialTheme.typography
                    val styles = listOf(t.bodyLarge, t.bodyMedium, t.titleMedium, t.labelLarge, Mw.barTitle, t.titleLarge)
                    Column {
                        styles.forEachIndexed { i, s ->
                            Probe("d$i", text, s)
                            Probe("c$i", text, s.copy(lineHeightStyle = center))
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        for (i in names.indices) for (v in listOf("d", "c")) {
            val node = rule.onNodeWithTag("$v$i").fetchSemanticsNode()
            val full = rule.runOnIdle {
                val root = rule.activity.window.decorView.findViewById<android.view.View>(android.R.id.content)
                Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
            }
            val pos = node.positionInRoot
            val bmp = Bitmap.createBitmap(full, pos.x.toInt(), pos.y.toInt(), node.size.width, node.size.height)
            fun rows(x0: Int, x1: Int): List<Pair<Int, Int>> = (0 until bmp.height).map { y ->
                y to (x0 until minOf(x1, bmp.width)).count { x -> (bmp.getPixel(x, y) and 0xff) > 128 }
            }.filter { it.second > 0 }
            val icon = rows(0, 72)
            val txt = rows(120, bmp.width)
            val iconMid = (icon.first().first + icon.last().first) / 2.0
            val txtMid = (txt.first().first + txt.last().first) / 2.0
            val mass = txt.sumOf { it.first.toDouble() * it.second } / txt.sumOf { it.second }
            println("ALIGN ${if (ja) "ja" else "en"} ${names[i]} ${if (v == "d") "default" else "center "} iconMid=$iconMid inkMid=$txtMid (${"%+.1f".format(txtMid - iconMid)}px) mass=${"%+.1f".format(mass - iconMid)}px top=${txt.first().first} bottom=${txt.last().first}")
        }
    }

    @Test fun japanese() = run(true)
    @Test fun english() = run(false)
}
