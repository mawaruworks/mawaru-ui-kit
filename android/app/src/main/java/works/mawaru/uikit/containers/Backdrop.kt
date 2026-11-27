package works.mawaru.uikit.containers

import android.os.Build
import android.view.RoundedCorner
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens

/**
 * 後ろのページを奥へ下げる量（0＝そのまま、1＝いちばん奥）。
 * 全画面まで引き上げたシートが、引き上げ具合（指に追従）をここに書く。
 */
@Stable
class Backdrop internal constructor() {
    var progress by mutableFloatStateOf(0f)
}

val LocalBackdrop = staticCompositionLocalOf { Backdrop() }

/** 奥へ下げたときに縮める割合（iOS の全画面シートの後ろのページと同じく、左右に少し黒い余白が見える程度） */
const val BACKDROP_SCALE = 0.92f

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * 「奥へ下がる」見た目（シートとドロワーで共通）：[progress] に合わせて [BACKDROP_SCALE] まで縮み、[lift] だけ下がる。
 * 角は画面の角と同じなめらかな形で、ページと一緒に縮むので画面の角より少しだけ小さくなる（iOS と同じ：0.92 倍で約 48dp）。
 * 画面の角が取れない端末は [MawaruTokens.Radius.backdrop]。
 * 縮む中心は [origin]。progress は指や標準の動きに追従する値をそのまま渡す（自前のアニメーションは足さない）。
 */
@Composable
fun Modifier.recede(
    progress: () -> Float,
    origin: TransformOrigin = TransformOrigin(0.5f, 0f),
    lift: Dp = 0.dp,
): Modifier {
    val density = LocalDensity.current
    val view = LocalView.current
    val screenCorner = with(density) {
        val px = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
        } else 0
        px.toDp()
    }
    return graphicsLayer {
        val p = progress().coerceIn(0f, 1f)
        if (p <= 0f) return@graphicsLayer
        val s = lerpF(1f, BACKDROP_SCALE, p)
        scaleX = s
        scaleY = s
        transformOrigin = origin
        translationY = lift.toPx() * p
        val corner = (if (screenCorner > 0.dp) screenCorner else MawaruTokens.Radius.backdrop).toPx()
        shape = SmoothRectShape(corner)
        clip = true
    }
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
 * アプリの中身全体を包む：段のあるシートが全画面に近づくほど、中身が縮んで角が丸くなり、奥へ下がって見える（iOS の全画面シート）。
 * 上端はステータスバーの下まで下げる。全画面のシートはそこから [MawaruTokens.Layout.backdropPeek] 下で止まるので、そのぶんだけ頭がのぞく。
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
