package works.mawaru.uikit.containers

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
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
 *   - 進む：新しい画面が右から 10% 分すべり込みながら、すぐ（50ms 後から 83ms で）不透明になって前に重なる。
 *     前の画面は薄くならずに、後ろで左へ 10% ずれるだけ（activity_open_enter / activity_open_exit）。
 *     以前の「フェードスルー」は、両方が半透明になる瞬間に背景の色が透けてちらついたのでやめた
 *   - 戻る：今の画面が縮みながら角が丸くなり（端末の画面の角と同じ丸さ）、後半で薄くなる。
 *     後ろの前の画面はわずかに大きくなって戻ってくる。Android の予測型戻る（画面どうし）と同じ見え方。
 *     戻るジェスチャー中は指の位置に合わせて途中まで進む。始めで消える作りだとジェスチャー中に一瞬で消えるので、薄くなるのは後半だけ
 * 全画面シートは Material の「全画面ダイアログ」と同じく、下から入って下へ抜ける。
 */
object PlatformTransitions {
    /** Android の fast_out_extra_slow_in（Material の強調イージング）に近い曲線 */
    private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    private const val PageMs = 450
    private const val BackMs = 400
    /** Material の標準イージング（fast_out_slow_in） */
    private val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    /** AOSP の activity_open_enter：不透明になるまで 83ms、始まりは 50ms 後 */
    private const val EnterFadeMs = 83
    private const val EnterFadeDelayMs = 50
    /** AOSP の画面切り替えの横移動（画面幅の 10%） */
    private const val SlideFraction = 0.10f
    private fun <T> page(): FiniteAnimationSpec<T> = tween(PageMs, easing = Emphasized)
    private fun slide(width: Int) = (width * SlideFraction).toInt()

    // ---- ページ（横から） ----
    val pageEnter: EnterTransition =
        slideInHorizontally(page<IntOffset>()) { slide(it) } +
            fadeIn(tween(EnterFadeMs, delayMillis = EnterFadeDelayMs, easing = LinearEasing))
    // 前の画面は薄くしない（新しい画面が上に重なるので、背景が透けない）
    val pageExit: ExitTransition =
        slideOutHorizontally(page<IntOffset>()) { -slide(it) }
    // 戻る：Android の予測型戻る（画面どうし）と同じ見え方。
    //   今の画面は縮みながら後半で薄くなり、後ろの前の画面は少し小さい状態から元の大きさに戻る（横には動かない）。
    //   戻るジェスチャー中はこの動きが指の位置に合わせて進むので、指より先に進みすぎない穏やかな曲線にする
    private fun <T> back(): FiniteAnimationSpec<T> = tween(BackMs, easing = Standard)
    val pagePopEnter: EnterTransition =
        scaleIn(back(), initialScale = 0.95f)
    val pagePopExit: ExitTransition =
        scaleOut(back(), targetScale = 0.9f) +
            fadeOut(tween(BackMs / 2, delayMillis = BackMs / 2, easing = LinearEasing))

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
        val radius by transition.animateDp(transitionSpec = { back() }, label = "pageCorner") {
            if (it == EnterExitState.PostExit) corner else 0.dp
        }
        return Modifier.graphicsLayer {
            shape = RoundedCornerShape(radius)
            clip = radius > 0.dp
        }
    }
}
