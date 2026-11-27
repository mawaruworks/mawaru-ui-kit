package works.mawaru.uikit.containers

import android.os.Build
import android.view.RoundedCorner
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * 角の確認（調べもの用）：画面のふちから少し内側に白い線を引き、角の大きさ（半径）となめらかさを指で変えられる。
 * 線が画面の角に沿って、どこも同じ幅のすき間で回り込む値が、その端末の本当の画面の角。
 * 端末が報告する値（RoundedCorner）と見比べて、シートの角の合わせ方を決めるのに使う。
 */
@Composable
fun CornerCheck(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val view = LocalView.current
    val density = LocalDensity.current
    val reported = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
        } else 0
    }
    val reportedDp = with(density) { reported.toDp().value }
    var radius by remember { mutableFloatStateOf(if (reportedDp > 0f) reportedDp else 50f) }
    var smoothing by remember { mutableFloatStateOf(CORNER_SMOOTHING) }
    val display = rememberDisplayCorners()
    val gap = 3.dp

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val e = gap.toPx()
            val r = (radius.dp.toPx() - e).coerceAtLeast(0f)
            val l = e; val t = e; val rt = size.width - e; val b = size.height - e
            val path = Path()
            path.moveTo(l, t + r)
            smoothCorner(path, l, t, r, rotation = 3, smoothing = smoothing)
            smoothCorner(path, rt, t, r, rotation = 0, smoothing = smoothing)
            smoothCorner(path, rt, b, r, rotation = 1, smoothing = smoothing)
            smoothCorner(path, l, b, r, rotation = 2, smoothing = smoothing)
            path.close()
            drawPath(path, Color.White, style = Stroke(width = 1.5.dp.toPx()))
            // 端末が登録している本当の画面の外形（あれば赤）。少し内側にずらして、ふちに沿って見えるようにする
            display?.let { d ->
                val inner = Path()
                for (c in listOf(d.bottomLeft, d.bottomRight)) {
                    val pts = c.inset(e)
                    pts.firstOrNull()?.let { inner.moveTo(it.x, it.y) }
                    pts.drop(1).forEach { inner.lineTo(it.x, it.y) }
                }
                drawPath(inner, Color(0xFFFF5A4F), style = Stroke(width = 1.5.dp.toPx()))
            }
        }
        Column(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF555555),
            )
            Text(
                "Device reports ${"%.1f".format(reportedDp)} dp ($reported px)",
                color = Color(0xFFAAAAAA), fontSize = 14.sp,
            )
            Text(
                if (display != null) "Red: the screen outline the device registers" else "This device registers no screen outline",
                color = Color(0xFFAAAAAA), fontSize = 14.sp,
            )
            Text("Radius ${"%.1f".format(radius)} dp", color = Color.White, fontSize = 18.sp)
            Slider(radius, { radius = it }, valueRange = 20f..90f, colors = colors)
            Text("Smoothing ${(smoothing * 100).roundToInt()}%", color = Color.White, fontSize = 18.sp)
            Slider(smoothing, { smoothing = it }, valueRange = 0f..1f, colors = colors)
            Text(
                "Adjust until the white line runs evenly along the curved screen corners",
                color = Color(0xFFAAAAAA), fontSize = 14.sp,
            )
            TextButton(onClick = onClose) { Text("Close", color = Color.White, fontSize = 16.sp) }
        }
    }
}
