package works.mawaru.uikit.containers

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset

/**
 * 画面と画面のあいだの動き（Android の作法）。
 *
 * ここはキット独自の「バネ」ではなく、Android 本体が画面（Activity）を切り替えるときと
 * 同じ値を使う。Pixel で他のアプリと並べても違和感が出ないようにするため。
 *   - 進む：新しい画面が 10% 右から入り、前の画面は 10% 左へ下がる（450ms、強調イージング）
 *   - 戻る：今の画面が少し縮みながら薄くなり、後ろから前の画面が戻ってくる
 *     （Android の予測型戻ると同じ見え方。戻るジェスチャー中は、この動きが指の位置に合わせて途中まで進む）
 *     ※ 動きの始めで消える作りにすると、ジェスチャー中に画面が一瞬で消えてしまうので、薄くなるのは後半だけ
 * 全画面シートは Material の「全画面ダイアログ」と同じく、下から入って下へ抜ける。
 */
object PlatformTransitions {
    /** Android の fast_out_extra_slow_in（Material の強調イージング）に近い曲線 */
    private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    private const val PageMs = 450
    private fun <T> page(): FiniteAnimationSpec<T> = tween(PageMs, easing = Emphasized)

    // ---- ページ（横から） ----
    val pageEnter: EnterTransition =
        slideInHorizontally(page<IntOffset>()) { it / 10 } +
            fadeIn(tween(83, delayMillis = 50, easing = LinearEasing))
    val pageExit: ExitTransition =
        slideOutHorizontally(page<IntOffset>()) { -it / 10 }
    val pagePopEnter: EnterTransition =
        slideInHorizontally(page<IntOffset>()) { -it / 10 }
    val pagePopExit: ExitTransition =
        scaleOut(page(), targetScale = 0.9f) +
            fadeOut(tween(PageMs / 2, delayMillis = PageMs / 2, easing = LinearEasing))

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
}
