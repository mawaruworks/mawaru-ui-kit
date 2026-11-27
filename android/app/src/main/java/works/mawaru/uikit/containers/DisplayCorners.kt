package works.mawaru.uikit.containers

import android.graphics.PathMeasure
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.LocalView
import kotlin.math.hypot

/** 画面の外形の線上の1点と、そこから画面の内側へ向かう向き（長さ1） */
@Immutable
internal data class EdgePoint(val x: Float, val y: Float, val nx: Float, val ny: Float)

/**
 * 端末の本当の画面の外形（Android 14 の DisplayShape。メーカーがパネルの形そのものを登録している）から取り出した、
 * 下の2つの角の曲線。座標はウィンドウ（＝画面）の左上が原点。
 * RoundedCorner の半径は「円で近似した値」なので、円でない角（Pixel など）とは形が合わない。こちらは形そのもの。
 */
@Immutable
internal class DisplayCorners(
    val width: Float,
    val height: Float,
    /** 左下の角：下の辺の側から左の辺の側へ（時計回りの順） */
    val bottomLeft: List<EdgePoint>,
    /** 右下の角：右の辺の側から下の辺の側へ（時計回りの順） */
    val bottomRight: List<EdgePoint>,
)

/** 角の曲線を内側へ [d] だけずらした線（＝同心の角）。点の順番はそのまま */
internal fun List<EdgePoint>.inset(d: Float): List<Offset> = map { Offset(it.x + it.nx * d, it.y + it.ny * d) }

/**
 * 画面の下の角の線を返す。
 * 1) Android 14 以上で、メーカーが画面の外形そのもの（DisplayShape）を登録していれば、それ
 * 2) なければ、端末が報告する角の半径（RoundedCorner）と、なめらかさ [CORNER_SMOOTHING] から画面の角の線を作る
 *    （Pixel 9 Pro は 2。Corner check で、52.3dp・60% が実機のガラスの角に均一に沿うことを確かめた）
 * どちらも取れなければ null。
 */
@Composable
internal fun rememberDisplayCorners(): DisplayCorners? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val view = LocalView.current
    var corners by remember(view) { mutableStateOf<DisplayCorners?>(null) }
    // 画面に付いたあとでないと読めないので、最初の描画のあとに読む
    LaunchedEffect(view) {
        corners = runCatching {
            (if (Build.VERSION.SDK_INT >= 34) readDisplayShape(view) else null) ?: syntheticCorners(view)
        }.getOrNull()
    }
    return corners
}

@RequiresApi(34)
private fun readDisplayShape(view: View): DisplayCorners? {
    val shape = view.rootWindowInsets?.displayShape ?: return null
    val path = shape.path
    if (path.isEmpty) return null
    return sampleCorners(path, view.rootView.width.toFloat(), view.rootView.height.toFloat())
}

/** 報告された角の半径から、画面の角の線（なめらかな角）を作る */
@RequiresApi(Build.VERSION_CODES.S)
private fun syntheticCorners(view: View): DisplayCorners? {
    val insets = view.rootWindowInsets ?: return null
    val w = view.rootView.width.toFloat()
    val h = view.rootView.height.toFloat()
    val bl = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat() ?: return null
    val br = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat() ?: return null
    if (bl <= 0f || br <= 0f) return null
    val path = Path()
    path.moveTo(0f, 0f)
    path.lineTo(w, 0f)
    smoothCorner(path, w, h, br, rotation = 1)
    smoothCorner(path, 0f, h, bl, rotation = 2)
    path.close()
    return sampleCorners(path.asAndroidPath(), w, h)
}

/** 画面の外形の線を 1px ごとに歩いて、下の2つの角の曲線の点と内向きの向きを集める */
private fun sampleCorners(path: android.graphics.Path, w: Float, h: Float): DisplayCorners? {
    if (w <= 0f || h <= 0f) return null

    // 外形を 1px ごとに歩いて、点と向きを集める
    val all = ArrayList<EdgePoint>()
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    val pm = PathMeasure(path, true)
    do {
        val len = pm.length
        var s = 0f
        while (s <= len) {
            pm.getPosTan(s, pos, tan)
            val tl = hypot(tan[0], tan[1]).coerceAtLeast(1e-4f)
            var nx = -tan[1] / tl
            var ny = tan[0] / tl
            // 画面の中心へ向く側を「内側」にする
            if ((w / 2 - pos[0]) * nx + (h / 2 - pos[1]) * ny < 0) { nx = -nx; ny = -ny }
            all += EdgePoint(pos[0], pos[1], nx, ny)
            s += 1f
        }
    } while (pm.nextContour())

    // 角の曲線だけ残す（まっすぐな辺の上の点は除く）
    val e = 0.75f
    // 角のまわり（短い辺の 3 割以内）だけを見る。広く拾うと、辺の途中の点まで混ざって線がはみ出す
    val reach = minOf(w, h) * 0.3f
    val bl = all.filter { it.x < reach && it.y > h - reach && it.x > e && it.y < h - e }.sortedByDescending { it.x }
    val br = all.filter { it.x > w - reach && it.y > h - reach && it.x < w - e && it.y < h - e }.sortedBy { it.y }
    if (bl.size < 4 || br.size < 4) return null
    return DisplayCorners(w, h, bl, br)
}
