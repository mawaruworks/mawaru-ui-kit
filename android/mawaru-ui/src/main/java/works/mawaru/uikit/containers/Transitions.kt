package works.mawaru.uikit.containers

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens

/**
 * 画面と画面のあいだの動き（Android の作法）。
 *
 * キット独自の「バネ」ではなく、Android 本体（AOSP 14 以降）が画面を移るときの標準の動きを使う。
 *   - 進む：その場で入れ替わる「ズームしながらのフェード」（2026-12-02 の録画を 120fps でコマ送りして測った値）。
 *     前の画面は 0.97 倍へわずかに沈みながら約 120ms で消え、新しい画面は 1.15 倍の大きさから
 *     1 倍へ吸い付くように縮みながら現れる（全体 280ms。大きさは 210ms でほぼ止まり、濃さは最後まで）。
 *     横には動かない。途中で一瞬背景の色が見えるのは録画どおり
 *   - 戻る：今の画面が右へすべりながら少し縮み、早めに消える（角は端末の画面の角の丸さへ）。
 *     前の画面は少し左から、縮んで薄い状態でのぞき、指を離すと元の大きさ・濃さに戻る。
 *     Claude アプリの戻る（2026-11-30 の動画を 120fps で測った値）に合わせた。Android 本体のアプリどうしの
 *     予測型戻る（前の画面が縮んで暗くのぞく）とも同じ考え方。戻るジェスチャー中は指の位置に合わせて進む
 * 全画面シートは Material の「全画面ダイアログ」と同じく、下から入って下へ抜ける。
 */
object PlatformTransitions {
    /** Android の fast_out_extra_slow_in（Material の強調イージング）に近い曲線 */
    private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    // ---- ページ（進む：その場でズームしながらフェード） ----
    //   録画（5.02 秒〜5.30 秒）の各コマを「前の画面×濃さ×大きさ ＋ 新しい画面×濃さ×大きさ」に当てはめて測った。
    //   [Curve] の点は (時間の割合, 進み具合)。時間の割合 1 = PageMs
    private const val PageMs = 280
    private fun <T> page(curve: Easing): FiniteAnimationSpec<T> = tween(PageMs, easing = curve)

    /** 新しい画面の大きさ（1.15 → 1。始めはゆっくり、真ん中はほぼ一定の速さ、210ms でほぼ 1 倍） */
    private val PushInScale = Curve(0f to 0f, 0.11f to 0.07f, 0.23f to 0.33f, 0.35f to 0.60f, 0.5f to 0.80f, 0.64f to 0.93f, 0.76f to 1f, 1f to 1f)
    /** 新しい画面の濃さ（少し遅れて始まり、280ms で 100%） */
    private val PushInFade = Curve(0f to 0f, 0.05f to 0f, 0.17f to 0.10f, 0.29f to 0.33f, 0.38f to 0.50f, 0.46f to 0.65f, 0.57f to 0.78f, 0.71f to 0.87f, 0.86f to 0.95f, 1f to 1f)
    /** 前の画面の消え方（すぐ消え始めて、約 120ms でほぼ 0） */
    private val PushOutFade = Curve(0f to 0f, 0.02f to 0.04f, 0.08f to 0.11f, 0.17f to 0.29f, 0.23f to 0.52f, 0.29f to 0.70f, 0.35f to 0.81f, 0.44f to 0.91f, 0.5f to 0.95f, 0.64f to 0.98f, 0.8f to 1f, 1f to 1f)
    /** 前の画面の沈み（1 → 0.97、約 110ms で止まる） */
    private val PushOutScale = Curve(0f to 0f, 0.17f to 0.33f, 0.3f to 0.66f, 0.4f to 1f, 1f to 1f)

    val pageEnter: EnterTransition =
        scaleIn(page(PushInScale), initialScale = 1.15f) + fadeIn(page(PushInFade))
    val pageExit: ExitTransition =
        scaleOut(page(PushOutScale), targetScale = 0.97f) + fadeOut(page(PushOutFade))

    // 戻る：Claude アプリの戻ると同じ見え方（spec「ページ遷移」）。
    //   NavHost は戻るジェスチャーの進み具合をこの動きの「時間の割合」として当てはめる。
    //   そこで 0〜60% を「引いているあいだ」、60〜100% を「指を離したあとの確定」にして、
    //   各値の進み方を [Curve] で割合ごとに決める（ボタンで戻るときは 0〜100% を通しで再生）。
    //   引いているあいだ：今の画面は右へ画面幅の 47% まで・0.90 倍まで縮み・45% あたりで消える。
    //                     前の画面は左 13% → 4%、0.92 倍のまま、濃さ 0 → 60%
    //   確定：前の画面が 1 倍・ずれ 0・濃さ 100% へ（約 140ms）
    private const val BackMs = 360
    private const val PeekAt = 0.6f
    private fun <T> back(curve: Easing): FiniteAnimationSpec<T> = tween(BackMs, easing = curve)

    /** 今の画面の横ずれ（右へ。最後は画面幅の 50%） */
    private val OutSlide = Curve(0f to 0f, 0.2f to 0.36f, 0.33f to 0.72f, 0.45f to 0.88f, PeekAt to 0.95f, 1f to 1f)
    /** 今の画面の縮み（1 → 0.88。0.6 の時点で 0.90） */
    private val OutScale = Curve(0f to 0f, 0.2f to 0.30f, 0.33f to 0.50f, PeekAt to 0.83f, 1f to 1f)
    /** 今の画面の消え方（早めに消える：0.2 で 6 割、0.33 で 2 割、0.5 でほぼ 0） */
    private val OutFade = Curve(0f to 0f, 0.1f to 0.12f, 0.2f to 0.40f, 0.33f to 0.78f, 0.45f to 0.93f, 0.55f to 1f, 1f to 1f)
    /** 前の画面の横ずれ（左 13% → 0.6 で 4% → 0） */
    private val InSlide = Curve(0f to 0f, 0.2f to 0.30f, 0.4f to 0.55f, PeekAt to 0.69f, 1f to 1f)
    /** 前の画面の大きさ（0.92 のまま、確定で 1 倍へ） */
    private val InScale = Curve(0f to 0f, PeekAt to 0f, 0.8f to 0.75f, 1f to 1f)
    /** 前の画面の濃さ（0.6 で 6 割、確定で 100%） */
    private val InFade = Curve(0f to 0f, 0.15f to 0.04f, 0.33f to 0.30f, 0.45f to 0.50f, PeekAt to 0.60f, 0.8f to 0.92f, 1f to 1f)

    val pagePopEnter: EnterTransition =
        slideInHorizontally(back<IntOffset>(InSlide)) { -(it * 0.13f).toInt() } +
            scaleIn(back(InScale), initialScale = 0.92f) +
            fadeIn(back(InFade))
    val pagePopExit: ExitTransition =
        slideOutHorizontally(back<IntOffset>(OutSlide)) { it / 2 } +
            scaleOut(back(OutScale), targetScale = 0.88f) +
            fadeOut(back(OutFade))

    /** 戻る動きの長さ（ms）。アプリが自分で重ねた画面を、キットの戻ると同じ時間で動かすとき用 */
    const val BACK_MS = BackMs

    /** 戻るジェスチャーの指の進み（0〜1）を、戻る動きの時間の割合に直したもの（引いているあいだは 0〜0.6） */
    fun backGestureFraction(gesture: Float): Float = gesture.coerceIn(0f, 1f) * PeekAt

    /**
     * 戻るときの前の画面の見え方（[pagePopEnter] と同じ値）。アプリが自分で重ねた画面の下の画面を動かすとき用。
     * [fraction] は戻る動きの時間の割合（0 = 戻り始め、1 = 戻り終わり）。
     */
    fun popUnder(fraction: Float): PopUnder {
        val f = fraction.coerceIn(0f, 1f)
        return PopUnder(
            slide = -0.13f * (1f - InSlide.transform(f)),
            scale = 0.92f + 0.08f * InScale.transform(f),
            alpha = InFade.transform(f),
        )
    }

    /** 戻るときの今の画面の濃さ（[pagePopExit] と同じ。1 = 見えている） */
    fun popOutAlpha(fraction: Float): Float = 1f - OutFade.transform(fraction.coerceIn(0f, 1f))

    // ---- 下のタブの切り替え（M3 のタブ切り替えと同じくその場のフェード。横には動かない）----
    // 古い中身はすぐ消え（約33ms）、新しい中身が少し遅れて現れる（約70ms）。合計およそ100ms
    val tabEnter: EnterTransition = fadeIn(tween(70, delayMillis = 30, easing = LinearEasing))
    val tabExit: ExitTransition = fadeOut(tween(33, easing = LinearEasing))

    // ---- 全画面シート（下から。下の画面は動かさない） ----
    val sheetEnter: EnterTransition =
        slideInVertically(tween(400, easing = EmphasizedDecelerate)) { it }
    // 戻るジェスチャー中も指に素直についてくるよう、閉じるときは強調イージング
    val sheetExit: ExitTransition =
        slideOutVertically(tween(300, easing = Emphasized)) { it }

    // ---- シート内ページ（Material の「共有軸 X」：30dp 横に動きながら入れ替わる） ----
    // 戻るジェスチャーで途中まで進めても中身が空にならないよう、消える側と出る側の透明度を重ねる
    private const val AxisMs = 300
    fun axisEnter(forward: Boolean, slidePx: Int): EnterTransition =
        slideInHorizontally(tween(AxisMs, easing = Emphasized)) { if (forward) slidePx else -slidePx } +
            fadeIn(tween(AxisMs * 4 / 5, delayMillis = AxisMs / 5, easing = LinearEasing))
    fun axisExit(forward: Boolean, slidePx: Int): ExitTransition =
        slideOutHorizontally(tween(AxisMs, easing = Emphasized)) { if (forward) -slidePx else slidePx } +
            fadeOut(tween(AxisMs * 3 / 5, easing = LinearEasing))

    /**
     * ページ全体にかける角丸。戻るときに縮んでいく画面の角を、端末の画面の角と同じ丸さにする
     * （Android の予測型戻るで、縮んだ画面の角が丸くなるのと同じ）。戻るジェスチャー中は指の位置に合わせて丸くなる。
     * NavHost の composable の中身のいちばん外側で使う。
     */
    @Composable
    fun AnimatedContentScope.pageSurface(): Modifier {
        val corner = deviceBottomCorners(0.dp, fallback = MawaruTokens.Radius.sheet).first
        val radius by transition.animateDp(transitionSpec = { back(OutScale) }, label = "pageCorner") {
            if (it == EnterExitState.PostExit) corner else 0.dp
        }
        return Modifier.graphicsLayer {
            shape = RoundedCornerShape(radius)
            clip = radius > 0.dp
        }
    }
}

/**
 * 割合ごとの点（入力の割合 to 進み具合）を、なめらかにつなぐ曲線（単調な 3 次エルミート補間）。
 * 点と点のあいだで行き過ぎたり戻ったりしないので、指に合わせて前後に動かしても値が暴れない。
 */
internal class Curve(vararg points: Pair<Float, Float>) : Easing {
    private val x = FloatArray(points.size) { points[it].first }
    private val y = FloatArray(points.size) { points[it].second }
    private val m: FloatArray

    init {
        val n = x.size
        val d = FloatArray(n - 1) { (y[it + 1] - y[it]) / (x[it + 1] - x[it]) }
        m = FloatArray(n) { i ->
            when (i) {
                0 -> d[0]
                n - 1 -> d[n - 2]
                else -> if (d[i - 1] * d[i] <= 0f) 0f else (d[i - 1] + d[i]) / 2f
            }
        }
        // Fritsch–Carlson：行き過ぎないように傾きを抑える
        for (i in 0 until n - 1) {
            if (d[i] == 0f) { m[i] = 0f; m[i + 1] = 0f; continue }
            val a = m[i] / d[i]; val b = m[i + 1] / d[i]
            val h = a * a + b * b
            if (h > 9f) { val t = 3f / kotlin.math.sqrt(h); m[i] = t * a * d[i]; m[i + 1] = t * b * d[i] }
        }
    }

    override fun transform(fraction: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        var i = 0
        while (i < x.size - 2 && f > x[i + 1]) i++
        val h = x[i + 1] - x[i]
        val t = (f - x[i]) / h
        val t2 = t * t; val t3 = t2 * t
        return (2 * t3 - 3 * t2 + 1) * y[i] + (t3 - 2 * t2 + t) * h * m[i] +
            (-2 * t3 + 3 * t2) * y[i + 1] + (t3 - t2) * h * m[i + 1]
    }
}

/** 戻るときの前の画面：横ずれ（画面幅に対する割合、左がマイナス）・大きさ・濃さ */
class PopUnder(val slide: Float, val scale: Float, val alpha: Float)
