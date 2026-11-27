package works.mawaru.uikit.containers

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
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
 * 「奥へ下がる」見た目（シートとドロワーで共通）：[progress] に合わせて [BACKDROP_SCALE] まで縮み、
 * 角は画面の角の丸さから [MawaruTokens.Radius.backdrop] へ移り（縮み始めに角丸が急に現れない）、[lift] だけ下がる。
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
        shape = RoundedCornerShape(lerpF(screenCorner.value, MawaruTokens.Radius.backdrop.value, p).dp)
        clip = true
    }
}

/**
 * アプリの中身全体を包む：段のあるシートが全画面に近づくほど、中身が縮んで角が丸くなり、奥へ下がって見える（iOS の全画面シート）。
 * 上端はステータスバーの下あたりまで下げ、全画面のシートの上に細い帯（[MawaruTokens.Layout.backdropPeek]）だけのぞかせる。
 * 中身の後ろは黒（奥へ下がったときに左右と上にのぞく）。
 */
@Composable
fun MawaruBackdrop(content: @Composable () -> Unit) {
    val backdrop = remember { Backdrop() }
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val lift = (statusTop - MawaruTokens.Layout.backdropPeek).coerceAtLeast(0.dp)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().recede({ backdrop.progress }, lift = lift)) {
            CompositionLocalProvider(LocalBackdrop provides backdrop) { content() }
        }
    }
}
