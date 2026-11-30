package works.mawaru.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import android.content.res.Configuration
import java.util.Locale
import works.mawaru.uikit.ui.SettingsSheet
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MenuItem
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.containers.PushDrawer
import works.mawaru.uikit.containers.Hinge
import works.mawaru.uikit.containers.ProvideMawaruWindow
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.ComponentsTab
import works.mawaru.uikit.ui.ComponentPage
import works.mawaru.uikit.ui.BasicsPage
import works.mawaru.uikit.ui.BasicsTab
import works.mawaru.uikit.ui.MotionTab
import works.mawaru.uikit.ui.EditorScreen
import works.mawaru.uikit.ui.HomeScreen
import works.mawaru.uikit.ui.DetailPane
import works.mawaru.uikit.containers.LocalPaneRoot
import works.mawaru.uikit.ui.PageScreen
import works.mawaru.uikit.ui.DatePickerSheet
import works.mawaru.uikit.ui.DateRangePickerSheet
import works.mawaru.uikit.ui.ListPickerSheet
import works.mawaru.uikit.ui.SampleLanguages
import works.mawaru.uikit.ui.TimePickerSheet
import java.time.LocalDate
import java.time.LocalTime
import works.mawaru.uikit.ui.PickersScreen
import works.mawaru.uikit.ui.FormsScreen
import works.mawaru.uikit.ui.SignUpScreen
import works.mawaru.uikit.ui.CheckoutScreen
import works.mawaru.uikit.ui.PlainRow
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 画面を実際に描いて、文字が背景に溶けていないかを機械的に調べる検査。
 * ライト・ダークの両方で、画面に出ているすべての文字について
 * 「文字の色」と「その下の色」のコントラスト比（WCAG）を画素から測り、足りなければ失敗させる。
 * 描いた画面は build/contrast/ に PNG で残す（CI の成果物として見られる）。
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
open class ContrastTest(private val scene: String, private val dark: Boolean) {

    /** 画面の大きさごとの検査（AdaptiveContrastTest.kt）で、保存する PNG の名前の頭に付ける */
    protected open val sizeTag: String = ""

    /** 折れ目のある端末を作るとき（テーブルトップ・ブック）に渡す折れ目。null なら折れ目なし */
    protected open val hinge: Hinge? = null

    companion object {
        /** 普通の文字に求める最低限の比。無効な部品の文字は対象外 */
        const val MIN_RATIO = 4.5

        // 日本語（まわるサンズ）でも同じ画面を描いて調べる。長くなりがちな文言で崩れていないかも PNG で見る
        private val japaneseScenes = listOf("home", "page", "editor", "components", "components2", "c-buttons", "c-fab", "c-fab-menu", "c-tabs", "c-swipe-rows", "c-sliders", "c-empty", "basics", "b-floating-dock", "b-colors", "b-type", "motion", "motion2", "pickers", "pickers2", "forms", "forms2", "forms3", "forms4", "signup-errors", "checkout-errors", "settings").map { "$it-ja" }
        private val scenes = listOf("home", "page", "editor", "drawer", "sheet", "dialog", "menu", "snackbar", "components", "components2", "c-buttons", "c-icon-buttons", "c-fab", "c-fab-menu", "c-tooltips", "c-switches", "c-checkboxes", "c-radio-buttons", "c-segmented", "c-tabs", "c-chips", "c-sliders", "c-text-fields", "c-list-rows", "c-swipe-rows", "c-avatars", "c-badges", "c-loading", "c-skeleton", "c-empty", "basics", "b-layers", "b-large-title", "b-tab-bar", "b-floating-dock", "b-screen-sizes", "b-colors", "b-type", "b-icons", "b-shape", "b-shadows", "motion", "motion2", "pickers", "pickers2", "picker-list", "picker-date", "picker-time", "picker-range", "forms", "forms2", "forms3", "forms4", "signup-errors", "checkout-errors", "settings")

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = (scenes + japaneseScenes).flatMap { s -> listOf(arrayOf<Any>(s, false), arrayOf<Any>(s, true)) }
    }

    @get:Rule
    val rule = createComposeRule()

    @Composable
    private fun SampleRows() {
        Column {
            PlainRow(title = "Selected row", supporting = "Supporting text", selected = true, onClick = {})
            PlainRow(title = "Row", supporting = "Supporting text", onClick = {})
        }
    }

    @Composable
    private fun Scene() {
        val s = scene.removeSuffix("-ja")
        if (s.startsWith("c-")) { ComponentPage(s.removePrefix("c-"), onBack = {}); return }
        if (s.startsWith("b-")) { BasicsPage(s.removePrefix("b-"), onBack = {}); return }
        when (s) {
            "home" -> HomeScreen(onOpenPage = {}, onOpenEditor = {})
            // 2枚並べ（幅 720 以上）：左に Components の一覧、右に Buttons のページ
            "split" -> HomeScreen(
                onOpenPage = {},
                onOpenEditor = {},
                detail = DetailPane(root = "component/buttons", onTab = {}) {
                    CompositionLocalProvider(LocalPaneRoot provides true) { ComponentPage("buttons", onBack = {}) }
                },
            )
            "page" -> PageScreen(onBack = {})
            "editor" -> EditorScreen(onClose = {})
            // 押し出された側は沈んでいて読む対象ではないので、文字のない面にする
            "drawer" -> PushDrawer(open = true, onClose = {}, drawer = { SampleRows() }) {
                Box(Modifier.fillMaxSize().background(Mw.colors.panel))
            }
            "sheet" -> {
                val nav = rememberSheetNav("root")
                MawaruSheet(nav = nav, title = { "Sheet title" }, onDismiss = {}) { SampleRows() }
            }
            "dialog" -> MawaruDialog(
                title = "Delete this note?",
                body = "This can't be undone.",
                confirmLabel = "Delete",
                destructive = true,
                onConfirm = {},
                onDismiss = {},
            )
            "menu" -> Box(Modifier.fillMaxSize()) {
                MawaruMenu(
                    expanded = true,
                    onDismiss = {},
                    items = listOf(MenuItem("Share"), MenuItem("Rename"), MenuItem("Delete", destructive = true, startsGroup = true)),
                    onSelect = {},
                )
            }
            // 部品の一覧（上と下）と、部品ごとのページ（c-<key>：ui/Catalog.kt の行の key）
            "components" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) { ComponentsTab(onOpen = {}) }
            "components2" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) { ComponentsTab(onOpen = {}, startAtEnd = true) }
            // Basics の一覧と、そのページ（b-<key>）。Motion のタブ（上と下）
            "basics" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) { BasicsTab(onOpen = {}) }
            "motion" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) { MotionTab(onOpenPage = {}, onOpenSteps = {}) }
            "motion2" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) { MotionTab(onOpenPage = {}, onOpenSteps = {}, startAtEnd = true) }
            "settings" -> SettingsSheet(onDismiss = {})
            // ピッカー（ページの上半分・下半分と、開いたシート）
            "pickers" -> PickersScreen(onBack = {})
            "pickers2" -> PickersScreen(onBack = {}, startAtEnd = true)
            // 開いたシートは、奥のページを文字のない面にして調べる（奥は沈んでいて読む対象ではない）
            "picker-list" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) {
                ListPickerSheet("Language", SampleLanguages, 6, {}, onDismiss = {})
            }
            "picker-date" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) {
                DatePickerSheet("Date", LocalDate.of(2026, 11, 30), {}, onDismiss = {})
            }
            "picker-time" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) {
                TimePickerSheet("Time", LocalTime.of(9, 30), {}, onDismiss = {})
            }
            "picker-range" -> Box(Modifier.fillMaxSize().background(Mw.colors.panel)) {
                DateRangePickerSheet(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 11), { _, _ -> }, onDismiss = {})
            }
            // 用途別の入力欄（ページを4か所に分けて）と、送ってエラーを出した見本
            "forms" -> FormsScreen(onBack = {})
            "forms2" -> FormsScreen(onBack = {}, startAt = 10)
            "forms3" -> FormsScreen(onBack = {}, startAt = 18)
            "forms4" -> FormsScreen(onBack = {}, startAt = 24)
            "signup-errors" -> SignUpScreen(onBack = {}, showErrorsAtStart = true)
            "checkout-errors" -> CheckoutScreen(onBack = {}, showErrorsAtStart = true)
            "snackbar" -> Box(Modifier.fillMaxSize()) {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { state.showSnackbar("Note deleted", actionLabel = "Undo", duration = SnackbarDuration.Indefinite) }
                MawaruUndoHost(state, Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun textHasEnoughContrast() {
        // 日付の書き方（ui/Pickers.kt）は端末の言語を見るので、日本語の画面ではそちらも日本語にする
        val defaultLocale = Locale.getDefault()
        if (scene.endsWith("-ja")) Locale.setDefault(Locale.JAPANESE)
        try { checkScene() } finally { Locale.setDefault(defaultLocale) }
    }

    private fun checkScene() {
        rule.setContent {
            if (scene.endsWith("-ja")) {
                // 表示の言語だけ日本語にする（文言は values-ja、フォントはまわるサンズになる）
                val cfg = Configuration(LocalConfiguration.current).apply { setLocale(Locale.JAPANESE) }
                val ctx = LocalContext.current.createConfigurationContext(cfg)
                CompositionLocalProvider(LocalConfiguration provides cfg, LocalResources provides ctx.resources) {
                    MawaruTheme(darkTheme = dark, useAllo = true) { ProvideMawaruWindow(hinge, fakeHinge = true) { Scene() } }
                }
            } else {
                MawaruTheme(darkTheme = dark) { ProvideMawaruWindow(hinge, fakeHinge = true) { Scene() } }
            }
        }
        rule.waitForIdle()

        val name = "$sizeTag$scene-${if (dark) "dark" else "light"}"
        val shot = rule.runOnIdle { screenshot() }
        save(shot, name)

        val matcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
        val nodes = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
        val problems = mutableListOf<String>()
        var checked = 0
        var worst = Double.MAX_VALUE
        nodes.forEach { node ->
            val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
            if (text.isBlank() || node.size.width < 4 || node.size.height < 4 || isDisabled(node)) return@forEach
            // 選ばれていないタブの名前は、仕様で隠している（ナビゲーションバーの alwaysShowLabel = false）
            if (isHiddenTabLabel(node)) return@forEach
            // 画面の外に押し出されている文字（開いたドロワーの奥など）は見えないので対象外
            val p = node.layoutInfo.coordinates.positionOnScreen()
            if (p.x < 0 || p.y < 0 || p.x + node.size.width > shot.width || p.y + node.size.height > shot.height) return@forEach
            val crop = rule.runOnIdle { crop(shot, node) } ?: return@forEach
            val r = measure(crop)
            checked++
            worst = min(worst, r)
            if (r < MIN_RATIO) {
                problems += "「$text」 %.2f at %s".format(r, node.layoutInfo.coordinates.positionOnScreen().toString())
                // 足りなかった文字の切り抜きも残す（どこを測ったかを見て直すため）
                save(crop, "ng-$name-${problems.size}")
            }
        }
        println("contrast $name: ${checked} 個の文字を検査、最小 %.2f".format(worst))
        // 1つも調べられなかったら、検査が働いていないので失敗にする
        if (checked == 0) fail("$name: 文字を1つも検査できませんでした")
        problems.forEach { println("  NG $name $it") }
        if (problems.isNotEmpty()) {
            fail("$name: 文字と背景のコントラストが ${MIN_RATIO} 未満です\n" + problems.joinToString("\n"))
        }
    }

    /** 検査そのものが働くことの確認：背景と同じ色の文字は必ず弾かれる */
    @Test
    fun detectorCatchesInvisibleText() {
        rule.setContent {
            MawaruTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(Mw.colors.panel)) {
                    Text("Invisible", color = Mw.colors.panel, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        rule.waitForIdle()
        val shot = rule.runOnIdle { screenshot() }
        val node = rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(androidx.compose.ui.text.AnnotatedString("Invisible"))), useUnmergedTree = true).fetchSemanticsNode()
        val r = measure(rule.runOnIdle { crop(shot, node) }!!)
        if (r >= MIN_RATIO) fail("検査が見えない文字を見逃しました（比 %.2f）".format(r))
    }

    private fun isHiddenTabLabel(node: SemanticsNode): Boolean {
        var n: SemanticsNode? = node
        while (n != null) {
            if (n.config.getOrNull(SemanticsProperties.Role) == androidx.compose.ui.semantics.Role.Tab) {
                return n.config.getOrNull(SemanticsProperties.Selected) == false
            }
            n = n.parent
        }
        return false
    }

    private fun isDisabled(node: SemanticsNode): Boolean {
        var n: SemanticsNode? = node
        while (n != null) {
            if (n.config.contains(SemanticsProperties.Disabled)) return true
            n = n.parent
        }
        return false
    }

    /** 文字の範囲の画素から「下の色（最も多い色）」と「文字の色（下の色と最も差がある色）」を取り、比を返す */
    private fun measure(bmp: Bitmap): Double {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val bg = px.toList().groupingBy { it or 0xFF000000.toInt() }.eachCount().maxByOrNull { it.value }!!.key
        val lb = lum(bg)
        // 文字の部品が横に広い（行いっぱい）と、文字の画素が 0.5% に届かず薄く測れてしまう。
        // 下の色と違う画素の入っている範囲（文字そのものの箱）に絞ってから測る
        var x0 = w; var y0 = h; var x1 = -1; var y1 = -1
        for (y in 0 until h) for (x in 0 until w) {
            if (contrast(lb, lum(px[y * w + x] or 0xFF000000.toInt())) > 1.1) {
                if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
            }
        }
        val area = if (x1 < 0) px.toList() else (y0..y1).flatMap { y -> (x0..x1).map { x -> px[y * w + x] } }
        // 1 画素だけの外れ値を避けるため、差の大きい方から 0.5% の位置の値を使う
        val ratios = area.map { contrast(lb, lum(it or 0xFF000000.toInt())) }.sortedDescending()
        return ratios[(ratios.size * 0.005).toInt().coerceAtMost(ratios.lastIndex)]
    }

    private fun lum(c: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch((c shr 16) and 255) + 0.7152 * ch((c shr 8) and 255) + 0.0722 * ch(c and 255)
    }

    private fun contrast(a: Double, b: Double) = (max(a, b) + 0.05) / (min(a, b) + 0.05)

    private fun save(bmp: Bitmap, name: String) {
        val dir = File("build/contrast").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** 画面に出ているすべての窓（本体・ダイアログ・メニュー・シート）を、重なり順に1枚へ描く */
    private fun windowRoots(): List<View> {
        val cls = Class.forName("android.view.WindowManagerGlobal")
        val inst = cls.getMethod("getInstance").invoke(null)
        val field = cls.getDeclaredField("mViews").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        return (field.get(inst) as List<View>).toList().filter { it.isShown && it.width > 0 && it.height > 0 }
    }

    private fun screenshot(): Bitmap {
        val roots = windowRoots()
        check(roots.isNotEmpty()) { "窓が見つかりません" }
        val dm = roots.first().resources.displayMetrics
        val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.BLACK)
        val loc = IntArray(2)
        roots.forEach { v ->
            v.getLocationOnScreen(loc)
            canvas.save()
            canvas.translate(loc[0].toFloat(), loc[1].toFloat())
            v.draw(canvas)
            canvas.restore()
        }
        return bmp
    }

    /** 文字の範囲を切り出す（画面の外にはみ出す部分は切り詰める） */
    private fun crop(shot: Bitmap, node: SemanticsNode): Bitmap? {
        // 実際に見えている範囲（親の切り抜きで隠れた部分を除く）。スクロールして上部バーの下に隠れた文字の、
        // 隠れた側の画素を「文字の下の色」として測ってしまわないため
        val c = node.layoutInfo.coordinates
        val shift = c.positionOnScreen() - c.positionInWindow()
        val b = c.boundsInWindow().translate(shift)
        val x0 = b.left.toInt().coerceIn(0, shot.width)
        val y0 = b.top.toInt().coerceIn(0, shot.height)
        val x1 = b.right.toInt().coerceIn(0, shot.width)
        val y1 = b.bottom.toInt().coerceIn(0, shot.height)
        if (x1 - x0 < 4 || y1 - y0 < 4) return null
        // 半分以上隠れた文字は対象外。残った細い帯が行の上の余白だけだと、背景しか写らず比が 1 になってしまう
        // （日本語は行の上下の余白が英語と違うので、スクロールで切れる位置によって起きる）
        if ((y1 - y0) < node.size.height / 2 || (x1 - x0) < node.size.width / 2) return null
        return Bitmap.createBitmap(shot, x0, y0, x1 - x0, y1 - y0)
    }
}
