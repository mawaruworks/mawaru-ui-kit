package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.flow.drop
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** スワイプで出す操作。destructive = true は削除（離せる所まで来ると赤）、それ以外は灰色のまま */
data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onAction: () -> Unit,
)

/** 行の幅のこの割合を越えて離すと実行（Gmail と同じくらい。M3 の初期値 56dp は軽すぎて誤操作しやすい） */
private const val CommitFraction = 0.35f

/*
 * 行のスワイプ操作。iOS 26 のメール と Android の Gmail を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   追従   … M3 の SwipeToDismissBox：行が指にそのまま付いてくる。速くはじいても実行（M3 標準）
 *   境目   … 行の幅の 35%。越えた瞬間に GestureThresholdActivate の触覚、戻すと軽い SegmentFrequentTick
 *   見た目 … 境目の手前は灰色の面に、端から 24 の所でアイコンと操作名がだんだん濃くなる（Gmail）。
 *            越えると、削除は面が赤に変わり、アイコンと操作名が行の端に吸い付いて一緒に動く（iOS のメールの「最後まで引く」）。
 *            戻すと元の場所へバネで戻る。赤は削除だけ、アーカイブなどは灰色のまま
 *   実行   … 離すと行が外へ流れ、続けて行の高さが縮んで詰まる（下の行が上がってくる）。縮み終わってから操作を呼ぶ
 * 消したあとは呼び出し側で取り消しバー（MawaruUndoHost）を出す。読み上げでは行の「操作」から同じことができる。
 */
@Composable
fun MawaruSwipeRow(
    shape: Shape,
    modifier: Modifier = Modifier,
    /** 左へずらす（終わり側から）。ふつうは削除 */
    endAction: SwipeAction? = null,
    /** 右へずらす（始まり側から）。アーカイブ・ピンなど */
    startAction: SwipeAction? = null,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { width -> width * CommitFraction })
    val end by rememberUpdatedState(endAction)
    val start by rememberUpdatedState(startAction)
    // 行そのものの見え隠れ。実行したら縮めて隠し、隠れ終わったら操作を呼ぶ
    val shown = remember { MutableTransitionState(true) }

    // 境目を越えた瞬間に GestureThresholdActivate、戻したら軽い SegmentFrequentTick（Compose には Deactivate がない）
    LaunchedEffect(state) {
        snapshotFlow { state.targetValue }.drop(1).collect { v ->
            if (!shown.targetState) return@collect
            haptics.performHapticFeedback(
                if (v == SwipeToDismissBoxValue.Settled) HapticFeedbackType.SegmentFrequentTick
                else HapticFeedbackType.GestureThresholdActivate,
            )
        }
    }
    // 離して外まで流れたら、行を縮める
    LaunchedEffect(state.currentValue) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) shown.targetState = false
    }
    // 縮み終わったら操作を呼び、行を元の位置に戻しておく（一覧から消えるなら、そのまま消える）
    LaunchedEffect(shown.currentState, shown.isIdle) {
        if (!shown.currentState && shown.isIdle) {
            when (state.currentValue) {
                SwipeToDismissBoxValue.EndToStart -> end?.onAction?.invoke()
                SwipeToDismissBoxValue.StartToEnd -> start?.onAction?.invoke()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            state.snapTo(SwipeToDismissBoxValue.Settled)
            shown.targetState = true
        }
    }

    val actions = listOfNotNull(endAction, startAction).map { a ->
        CustomAccessibilityAction(a.label) { a.onAction(); true }
    }
    AnimatedVisibility(
        visibleState = shown,
        enter = androidx.compose.animation.EnterTransition.None,
        exit = shrinkVertically(MawaruMotion.spatialFast()) + fadeOut(MawaruMotion.effectsFast()),
        modifier = modifier,
    ) {
        SwipeToDismissBox(
            state = state,
            modifier = Modifier.clip(shape).semantics { customActions = actions },
            enableDismissFromStartToEnd = startAction != null,
            enableDismissFromEndToStart = endAction != null,
            backgroundContent = {
                val dir = state.dismissDirection
                val action = when (dir) {
                    SwipeToDismissBoxValue.EndToStart -> endAction
                    SwipeToDismissBoxValue.StartToEnd -> startAction
                    SwipeToDismissBoxValue.Settled -> null
                }
                if (action != null) SwipeBackground(action, fromEnd = dir == SwipeToDismissBoxValue.EndToStart, rtl = rtl, state = state)
            },
        ) {
            content()
        }
    }
}

/** 行の後ろの面。境目の手前は灰色に薄いアイコン、越えると（削除は赤に）色が変わり、アイコンが行の端に付いて動く */
@Composable
private fun SwipeBackground(
    action: SwipeAction,
    fromEnd: Boolean,
    rtl: Boolean,
    state: androidx.compose.material3.SwipeToDismissBoxState,
) {
    val c = Mw.colors
    val density = LocalDensity.current
    val inset = with(density) { MawaruTokens.Space.xl.toPx() }
    val armed = state.targetValue != SwipeToDismissBoxValue.Settled
    // 0 = 境目の手前（端に置いたまま）、1 = 越えた（行の端に吸い付く）。バネで行き来する
    val stick by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.spatial(), label = "swipeStick")
    val tint by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.effects(), label = "swipeTint")
    var contentWidth by remember { mutableIntStateOf(0) }

    val bg = if (action.destructive) lerp(c.track, c.danger, tint) else c.track
    val fg = if (action.destructive) lerp(c.ink, c.panel, tint) else c.ink
    Box(
        Modifier.fillMaxSize().background(bg),
        contentAlignment = if (fromEnd) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Row(
            Modifier
                .onSizeChanged { contentWidth = it.width }
                .graphicsLayer {
                    val revealed = abs(state.requireOffset())
                    // 端から inset の所に置く。越えたら、行の端から inset 離れた所までずらして一緒に動かす
                    val follow = max(0f, revealed - inset * 2 - contentWidth)
                    val along = inset + stick * follow
                    // 終わり側から出るときは内側（始まりの方向）へ、始まり側からは終わりの方向へずらす。右から左の言語では逆
                    val toward = if (fromEnd != rtl) -1f else 1f
                    translationX = toward * along
                    // 出始めはだんだん濃く・大きく（Gmail）。越えたら少しふくらむ
                    val appear = (revealed / (inset * 2 + contentWidth).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    alpha = 0.35f + 0.65f * appear
                    val s = 0.8f + 0.15f * appear + 0.05f * stick
                    scaleX = s
                    scaleY = s
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
        ) {
            Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
            Text(action.label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}
