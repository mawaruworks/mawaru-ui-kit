package works.mawaru.uikit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.containers.BACKDROP_SCALE
import works.mawaru.uikit.containers.MawaruBackdrop
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.ProvideMawaruWindow
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 奥を縮めるのは、シートを重ねたときだけ（spec 7 のシート）。
 * 1枚目では後ろのページは等倍のまま。2枚目を重ねると下のシートが縮んで頭がのぞき、指で下げるのに追従し、閉じると元に戻る。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class SheetStackTest {
    @get:Rule
    val rule = createComposeRule()

    private var first by mutableStateOf(false)
    private var second by mutableStateOf(false)

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun SemanticsNodeInteraction.pullToFull() = performTouchInput {
        swipeUp(startY = centerY, endY = centerY - 900f, durationMillis = 600)
    }

    private fun show(tallSecond: Boolean) {
        rule.setContent {
            MawaruTheme {
                ProvideMawaruWindow {
                    MawaruBackdrop {
                        Box(Modifier.fillMaxSize().background(Mw.colors.panel).testTag("page")) { Text("Page") }
                        if (first) {
                            MawaruSheet(nav = rememberSheetNav(Unit), title = { "First" }, onDismiss = { first = false }, detents = true) {
                                Box(Modifier.fillMaxWidth().height(400.dp).testTag("below"))
                                if (second) {
                                    MawaruSheet(
                                        nav = rememberSheetNav(Unit),
                                        title = { "Second" },
                                        onDismiss = { second = false },
                                        detents = tallSecond,
                                        halfStep = false,
                                    ) { Box(Modifier.fillMaxWidth().height(300.dp).testTag("above")) }
                                }
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    @Test
    fun onlyStackedSheetRecedes() {
        show(tallSecond = true)
        val page = bounds("page")
        first = true
        settle()
        rule.onNodeWithText("First").pullToFull()
        settle()
        shot("first-full")
        assertEquals("1枚目のシートでページが縮んだ", page, bounds("page"))
        val alone = bounds("below")

        second = true
        settle()
        shot("second-half")
        rule.onNodeWithText("Second").pullToFull()
        settle()
        shot("second-full")
        val receded = bounds("below")
        assertEquals("下のシートの縮み", alone.width * BACKDROP_SCALE, receded.width, 2f)
        assertEquals("ページは縮まないまま", page, bounds("page"))
        // 同じ高さまで上げても、下のシートの頭が上のシートの上に 12dp のぞく
        val peek = with(rule.density) { MawaruTokens.Layout.backdropPeek.toPx() }
        // 中身の上端までの距離も 0.92 倍になるので、シートの上端に直して比べる
        val aloneTop = alone.top - headerPx
        val recededTop = receded.top - headerPx * BACKDROP_SCALE
        assertEquals("下のシートののぞき", aloneTop - peek, recededTop, 2f)

        second = false
        settle()
        assertEquals("閉じたら元に戻る", alone, bounds("below"))
    }

    @Test
    fun recedeFollowsFinger() {
        first = true
        show(tallSecond = false)
        val alone = bounds("below").width
        second = true
        settle()
        shot("second-short")
        val receded = bounds("below").width
        assertEquals("低いシートでも下のシートは縮みきる", alone * BACKDROP_SCALE, receded, 2f)

        // 上のシートを半分くらい下げて指を止める → 下のシートも途中まで戻る
        rule.onNodeWithText("Second").performTouchInput {
            down(center)
            repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(0f, 60f)) }
        }
        rule.waitForIdle()
        shot("second-dragged")
        val mid = bounds("below").width
        println("sheet-stack alone=$alone receded=$receded mid=$mid")
        assertTrue("指に追従していません（$mid）", mid > receded + 10f && mid < alone - 10f)
        rule.onNodeWithText("Second").performTouchInput { up() }
        settle()
    }

    /** シートの上端から中身の上端まで（つまみの帯 12 ＋ ヘッダー 4 + 44 + 16） */
    private val headerPx: Float
        get() = with(rule.density) { (12.dp + MawaruTokens.Space.xs + MawaruTokens.Layout.iconButton + MawaruTokens.Space.l).toPx() }

    /** 開いている窓を下から順に重ねて描き、build/contrast/ に残す（CI の成果物で見られる） */
    private fun shot(name: String) = rule.runOnIdle {
        val global = Class.forName("android.view.WindowManagerGlobal")
        val wm = global.getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val views = (global.getDeclaredField("mViews").apply { isAccessible = true }.get(wm) as List<View>).filter { it.width > 0 }
        val base = views.first()
        val out = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        views.forEach { v ->
            val lp = v.layoutParams as? WindowManager.LayoutParams
            if (v !== base && lp != null && lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) {
                canvas.drawColor(android.graphics.Color.argb((lp.dimAmount * 255).toInt(), 0, 0, 0))
            }
            v.draw(canvas)
        }
        val dir = File("build/contrast").apply { mkdirs() }
        File(dir, "sheet-stack-$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
