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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruMenu
import works.mawaru.uikit.containers.MawaruSheet
import works.mawaru.uikit.containers.MawaruUndoHost
import works.mawaru.uikit.containers.PushDrawer
import works.mawaru.uikit.containers.rememberSheetNav
import works.mawaru.uikit.theme.MawaruTheme
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.EditorScreen
import works.mawaru.uikit.ui.HomeScreen
import works.mawaru.uikit.ui.PageScreen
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
class ContrastTest(private val scene: String, private val dark: Boolean) {

    companion object {
        /** 普通の文字に求める最低限の比。無効な部品の文字は対象外 */
        const val MIN_RATIO = 4.5

        private val scenes = listOf("home", "page", "editor", "drawer", "sheet", "dialog", "menu", "snackbar")

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = scenes.flatMap { s -> listOf(arrayOf<Any>(s, false), arrayOf<Any>(s, true)) }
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
        when (scene) {
            "home" -> HomeScreen(onOpenPage = {}, onOpenEditor = {})
            "page" -> PageScreen(onBack = {})
            "editor" -> EditorScreen(onClose = {})
            "drawer" -> PushDrawer(open = true, onClose = {}, drawer = { SampleRows() }) {
                HomeScreen(onOpenPage = {}, onOpenEditor = {})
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
                    items = listOf("Share", "Rename", "Delete"),
                    destructiveIndex = 2,
                    onSelect = {},
                )
            }
            "snackbar" -> Box(Modifier.fillMaxSize()) {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { state.showSnackbar("Note deleted", actionLabel = "Undo", duration = SnackbarDuration.Indefinite) }
                MawaruUndoHost(state, Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun textHasEnoughContrast() {
        rule.setContent {
            MawaruTheme(darkTheme = dark) { Scene() }
        }
        rule.waitForIdle()

        val name = "$scene-${if (dark) "dark" else "light"}"
        runCatching { save(rule.onRoot().captureToImage(), name) }

        val matcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
        val all = rule.onAllNodes(matcher, useUnmergedTree = true)
        val nodes = all.fetchSemanticsNodes()
        val problems = mutableListOf<String>()
        var checked = 0
        var worst = Double.MAX_VALUE
        nodes.forEachIndexed { i, node ->
            val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
            if (text.isBlank() || node.size.width < 4 || node.size.height < 4 || isDisabled(node)) return@forEachIndexed
            val image = runCatching { all[i].captureToImage() }.getOrNull() ?: return@forEachIndexed
            val r = measure(image)
            checked++
            worst = min(worst, r)
            if (r < MIN_RATIO) problems += "「$text」 %.2f".format(r)
        }
        println("contrast $name: ${checked} 個の文字を検査、最小 %.2f".format(worst))
        // 1つも調べられなかったら、検査が働いていないので失敗にする
        if (checked == 0) fail("$name: 文字を1つも検査できませんでした")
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
        val r = measure(rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(androidx.compose.ui.text.AnnotatedString("Invisible"))), useUnmergedTree = true).captureToImage())
        if (r >= MIN_RATIO) fail("検査が見えない文字を見逃しました（比 %.2f）".format(r))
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
    private fun measure(image: ImageBitmap): Double {
        val bmp = image.asAndroidBitmap()
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val bg = px.toList().groupingBy { it or 0xFF000000.toInt() }.eachCount().maxByOrNull { it.value }!!.key
        val lb = lum(bg)
        // 1 画素だけの外れ値を避けるため、差の大きい方から 0.5% の位置の値を使う
        val ratios = px.map { contrast(lb, lum(it or 0xFF000000.toInt())) }.sortedDescending()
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

    private fun save(image: ImageBitmap, name: String) {
        val dir = File("build/contrast").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
