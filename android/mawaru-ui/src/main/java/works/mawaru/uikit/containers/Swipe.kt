package works.mawaru.uikit.containers

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.drop
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** スワイプで出す操作。destructive = true は削除（赤）、それ以外は灰色 */
data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onAction: () -> Unit,
)

/*
 * 行のスワイプ操作。iOS 26 と Material 3 を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   動き … M3 の SwipeToDismissBox：行が指に追従し、境目を越えた瞬間に軽い触覚、離すと実行。戻すともう一度軽い触覚
 *   見た目 … iOS：後ろの面に操作名とアイコン。左へ＝削除（赤）、右へ＝アーカイブなど（灰色の溝の色）。カードの角はそのまま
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
    val state = rememberSwipeToDismissBoxState()
    val end by rememberUpdatedState(endAction)
    val start by rememberUpdatedState(startAction)

    // 境目を越えた瞬間に GestureThresholdActivate、戻したら軽い SegmentFrequentTick（Compose には Deactivate がない）
    LaunchedEffect(state) {
        snapshotFlow { state.targetValue }.drop(1).collect { v ->
            haptics.performHapticFeedback(
                if (v == SwipeToDismissBoxValue.Settled) HapticFeedbackType.SegmentFrequentTick
                else HapticFeedbackType.GestureThresholdActivate,
            )
        }
    }
    // 離して実行されたら、操作を呼んで行を元の位置に戻す（行が一覧から消えるなら、そのまま消える）
    LaunchedEffect(state.currentValue) {
        when (state.currentValue) {
            SwipeToDismissBoxValue.EndToStart -> { end?.onAction?.invoke(); state.snapTo(SwipeToDismissBoxValue.Settled) }
            SwipeToDismissBoxValue.StartToEnd -> { start?.onAction?.invoke(); state.snapTo(SwipeToDismissBoxValue.Settled) }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    val actions = listOfNotNull(endAction, startAction).map { a ->
        CustomAccessibilityAction(a.label) { a.onAction(); true }
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier.clip(shape).semantics { customActions = actions },
        enableDismissFromStartToEnd = startAction != null,
        enableDismissFromEndToStart = endAction != null,
        backgroundContent = {
            val dir = state.dismissDirection
            val action = when (dir) {
                SwipeToDismissBoxValue.EndToStart -> endAction
                SwipeToDismissBoxValue.StartToEnd -> startAction
                SwipeToDismissBoxValue.Settled -> null
            }
            if (action != null) {
                val c = Mw.colors
                val bg = if (action.destructive) c.danger else c.track
                val fg = if (action.destructive) c.panel else c.ink
                // 境目を越えたら、アイコンと文字が少しふくらむ（離せば実行されることを見せる）
                val armed = state.targetValue != SwipeToDismissBoxValue.Settled
                val scale by animateFloatAsState(if (armed) 1f else 0.85f, MawaruMotion.spatialFast(), label = "swipeScale")
                Box(
                    Modifier.fillMaxSize().background(bg).padding(horizontal = MawaruTokens.Space.xl),
                    contentAlignment = if (dir == SwipeToDismissBoxValue.EndToStart) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Row(
                        Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
                    ) {
                        Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                        Text(action.label, style = MaterialTheme.typography.labelLarge, color = fg)
                    }
                }
            }
        },
    ) {
        content()
    }
}
