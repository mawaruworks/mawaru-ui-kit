package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
 *   見た目 … 面は敷かない（地の色のまま）。カードは角の丸い1枚のカードになって動き、空いたところのまん中に丸いボタン（44）が出る。
 *            手前は灰色の丸に文字色のアイコンで、出るにつれて濃く大きく。越えると削除だけ丸が赤く塗られ、少しふくらむ。
 *            2行の行では丸の下に小さく操作名。赤は削除だけ、アーカイブなどは灰色の丸のまま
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
            modifier = Modifier.semantics { customActions = actions },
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
            // 動いている間は、カードの4つの角をまとまりの外側と同じ丸さにする（離れた1枚のカードに見せる）
            val moving = state.dismissDirection != SwipeToDismissBoxValue.Settled
            Box(Modifier.clip(if (moving) RoundedCornerShape(MawaruTokens.Radius.group) else shape)) { content() }
        }
    }
}

/**
 * 行の後ろ：面は敷かず（地の色のまま）、カードが空けたところのまん中に丸いボタン（44）を出す。
 * 手前は灰色の丸に文字色のアイコンで、出るにつれて濃く大きく。境目を越えると、削除は丸が赤く塗られ、少しふくらむ。
 * 行の高さに余裕があれば（2行の行）、丸の下に小さく操作名
 */
@Composable
private fun SwipeBackground(
    action: SwipeAction,
    fromEnd: Boolean,
    rtl: Boolean,
    state: androidx.compose.material3.SwipeToDismissBoxState,
) {
    val c = Mw.colors
    val density = LocalDensity.current
    val armed = state.targetValue != SwipeToDismissBoxValue.Settled
    val pop by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.spatialFast(), label = "swipePop")
    val tint by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.effectsFast(), label = "swipeTint")
    val circle = if (action.destructive) lerp(c.track, c.danger, tint) else c.track
    val fg = if (action.destructive) lerp(c.ink, c.panel, tint) else c.ink
    val button = with(density) { MawaruTokens.Layout.iconButton.toPx() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val roomy = maxHeight >= MawaruTokens.Layout.rowHeightTwoLine - MawaruTokens.Space.xs
        Column(
            Modifier
                .align(if (fromEnd) Alignment.CenterEnd else Alignment.CenterStart)
                .graphicsLayer {
                    val revealed = abs(state.requireOffset())
                    // 空いたところのまん中に置く（空きがボタンより狭いうちは、端にそろえて少しずつ出す）
                    val shift = max(0f, (revealed - size.width) / 2f)
                    val toward = if (fromEnd != rtl) -1f else 1f
                    translationX = toward * shift
                    val appear = (revealed / (button * 1.6f)).coerceIn(0f, 1f)
                    alpha = appear
                    val sc = 0.6f + 0.4f * appear + 0.1f * pop
                    scaleX = sc
                    scaleY = sc
                }
                .padding(horizontal = MawaruTokens.Space.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                Modifier.size(MawaruTokens.Layout.iconButton).clip(CircleShape).background(circle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
            }
            if (roomy) Text(action.label, style = MaterialTheme.typography.labelSmall, color = c.inkSub, maxLines = 1)
        }
    }
}
