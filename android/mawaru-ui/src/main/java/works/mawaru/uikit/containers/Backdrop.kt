package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens

/**
 * シートの後ろにあるものの状態。
 * - [sheets]：いま開いているシートの重なり（下から順）。シートの上にシートを重ねると、下のシートが上のシートの出具合に
 *   合わせて奥へ下がる（iOS 26 と同じ）。1枚目のシートではページは縮めない
 * - [progress]：ページを奥へ下げる量（0＝そのまま、1＝いちばん奥）。キットのシートはここを動かさない。
 *   アプリ独自の器がページを奥へ下げたいときだけ書く
 *
 * ふつうは [MawaruBackdrop] で包む。重ね描き（メニューやお知らせ）を縮めたくないアプリは、自分で作って [LocalBackdrop] で配り、ページだけに [recede] を付ける。
 */
@Stable
class Backdrop {
    var progress by mutableFloatStateOf(0f)

    private val sheets = mutableStateListOf<SheetLayer>()

    internal fun push(layer: SheetLayer) {
        sheets.add(layer)
    }

    internal fun remove(layer: SheetLayer) {
        sheets.remove(layer)
    }

    /** [layer] のすぐ上に重なったシートの出具合（0＝重なっていない、1＝開ききった） */
    internal fun coverOf(layer: SheetLayer): Float {
        val i = sheets.indexOf(layer)
        return if (i < 0) 0f else sheets.getOrNull(i + 1)?.rise?.invoke() ?: 0f
    }
}

/** 開いているシート1枚。[rise] はそのシートの出具合（0＝画面の下に隠れている、1＝最初に止まる段まで出た。指に追従） */
internal class SheetLayer(val rise: () -> Float)

val LocalBackdrop = staticCompositionLocalOf { Backdrop() }

/** 奥へ下げたときに縮める割合（iOS の全画面シートの後ろのページと同じく、左右に少し黒い余白が見える程度） */
const val BACKDROP_SCALE = 0.92f

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * ページが「奥へ下がる」見た目（ドロワーが使う）：[progress] に合わせて [BACKDROP_SCALE] まで縮み、[lift] だけ下がる。
 * 角は縮んだ見た目で全画面シートの上の角（[MawaruTokens.Radius.sheet] 38dp）と同じ丸さ。画面の角（Pixel 9 Pro は 52dp）より小さく、なめらかな形。
 * 縮む中心は [origin]。progress は指や標準の動きに追従する値をそのまま渡す（自前のアニメーションは足さない）。
 */
@Composable
fun Modifier.recede(
    progress: () -> Float,
    origin: TransformOrigin = TransformOrigin(0.5f, 0f),
    lift: Dp = 0.dp,
): Modifier {
    return graphicsLayer {
        val p = progress().coerceIn(0f, 1f)
        if (p <= 0f) return@graphicsLayer
        val s = lerpF(1f, BACKDROP_SCALE, p)
        scaleX = s
        scaleY = s
        transformOrigin = origin
        translationY = lift.toPx() * p
        // 縮んだ見た目で、全画面シートの上の角（Radius.sheet 38dp）と同じ丸さ。縮むぶんは切り抜く角を大きくして打ち消す
        shape = SmoothRectShape(MawaruTokens.Radius.sheet.toPx() / s)
        clip = true
    }
}

/**
 * 上にシートが重なったとき、下のシートが奥へ下がる見た目：[progress] に合わせて上端の中央を軸に [BACKDROP_SCALE] まで縮み、
 * [MawaruTokens.Layout.backdropPeek] だけ上へずれる。同じ高さのシートを重ねても、下のシートの頭が上のシートの上にのぞく。
 * [top] はこの Modifier の範囲の中でのシートの上端の位置（標準のシートは、範囲の中でずらして置かれる）。
 */
internal fun Modifier.recedeSheet(progress: () -> Float, top: () -> Float): Modifier = graphicsLayer {
    val p = progress().coerceIn(0f, 1f)
    if (p <= 0f) return@graphicsLayer
    val s = lerpF(1f, BACKDROP_SCALE, p)
    scaleX = s
    scaleY = s
    transformOrigin = TransformOrigin(0.5f, 0f)
    // 範囲の上端を軸に縮めるとシートの上端も上へ寄るので、そのぶんを戻してからのぞき分だけ上げる
    translationY = top() * (1f - s) - MawaruTokens.Layout.backdropPeek.toPx() * p
}

/** 4つの角がなめらかな角（画面の角と同じ形）の四角 */
private data class SmoothRectShape(val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = radius.coerceAtMost(minOf(size.width, size.height) / 2f / (1f + CORNER_SMOOTHING))
        val path = Path()
        path.moveTo(0f, size.height / 2f)
        smoothCorner(path, 0f, 0f, r, rotation = 3)
        smoothCorner(path, size.width, 0f, r, rotation = 0)
        smoothCorner(path, size.width, size.height, r, rotation = 1)
        smoothCorner(path, 0f, size.height, r, rotation = 2)
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * アプリの中身全体を包む：シートの重なり（[Backdrop]）を配る。シートを出しても、ここで包んだ中身は縮まない（沈むだけ）。
 * アプリ独自の器が [Backdrop.progress] を動かしたときだけ、中身が縮んで角が丸くなり、ステータスバーの下まで下がる。
 * 中身の後ろは黒（奥へ下がったときに左右と上にのぞく）。
 */
@Composable
fun MawaruBackdrop(content: @Composable () -> Unit) {
    val backdrop = remember { Backdrop() }
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val lift = statusTop
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().recede({ backdrop.progress }, lift = lift)) {
            CompositionLocalProvider(LocalBackdrop provides backdrop) { content() }
        }
    }
}
