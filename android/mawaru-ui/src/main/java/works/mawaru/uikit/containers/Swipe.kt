package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** スワイプで出す操作。destructive = true は削除（赤）、それ以外は灰色の丸 */
data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onAction: () -> Unit,
)

/** 行の止まる位置 */
private enum class SwipeAnchor { Closed, Open, EndCommit, StartCommit }

/** 丸いボタンの大きさと、まわりの余白（Nook のメモ一覧と同じ組み方：左 16・間 12・右 16） */
private val Button: Dp = 48.dp
private val PadStart: Dp = 16.dp
private val Gap: Dp = 12.dp
private val PadEnd: Dp = 16.dp

/** 開いたあと、さらにこの割合（残りの幅に対して）を越えて引くと「離せば実行」 */
private const val CommitFraction = 0.4f

/*
 * 行のスワイプ操作。「浮かぶ丸ボタン」（2026-11-28 に4案から Kinari が選んだ D）。
 * 組み方は Kinari の Nook（Flutter）のメモ一覧のスワイプを参考にした。
 *   見た目 … 後ろに色の面は敷かない（地の色のまま）。カードは引くほど4つの角が丸くなり、1枚のカードになって動く。
 *            空いたところに丸いボタン（48）が、端に近いものから順にふくらんで出る（Nook と同じずらし）。
 *            削除は薄い赤の丸に赤いアイコン、ほかは灰色の丸に文字色のアイコン
 *   動き   … 左へ：少し引いて離すと開いたまま止まり、丸を押して選ぶ（Nook・iOS）。行を押すと閉じる。
 *            さらに奥まで引くと、ほかの丸は引っ込み、削除の丸が赤く塗られてカードの端に付いてくる。軽い触覚。
 *            そこで離すと実行（iOS のメールの「最後まで引く」）。右へ：境目を越えて離すとアーカイブなど（Gmail）
 *   実行   … カードが外へ流れ、高さが縮んで下の行が詰まってから操作を呼ぶ。消したあとは呼び出し側で取り消しバー
 * 読み上げでは行の「操作」から同じことができる。
 */
@Composable
fun MawaruSwipeRow(
    shape: Shape,
    modifier: Modifier = Modifier,
    /** 左へずらすと出る、いちばん端の操作（ふつうは削除）。最後まで引いたときに実行されるのもこれ */
    endAction: SwipeAction? = null,
    /** 右へずらす（始まり側から）。アーカイブなど。最後まで引いて離すと実行 */
    startAction: SwipeAction? = null,
    /** 左へずらしたときに endAction の手前に並べる操作（ピンなど）。押して選ぶだけで、最後まで引いても実行されない */
    moreActions: List<SwipeAction> = emptyList(),
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val endButtons = remember(endAction, moreActions) { moreActions + listOfNotNull(endAction) }
    val revealDp = if (endButtons.isEmpty()) 0.dp else PadStart + Button * endButtons.size + Gap * (endButtons.size - 1) + PadEnd
    val reveal = with(density) { revealDp.toPx() }
    val hasEnd = endAction != null
    val hasStart = startAction != null

    val state = remember { AnchoredDraggableState(SwipeAnchor.Closed) }
    var width by remember { mutableFloatStateOf(0f) }
    // 実行する操作（行が縮み終わったら呼ぶ）
    var pending by remember { mutableStateOf<SwipeAction?>(null) }
    val shown = remember { MutableTransitionState(true) }
    val end by rememberUpdatedState(endAction)
    val start by rememberUpdatedState(startAction)

    // 「離せば実行」の境目（左：開いた位置から残りの 40%、右：幅の 40%）
    val endArmAt = reveal + (width - reveal) * CommitFraction
    val startArmAt = width * CommitFraction
    val offset by remember { derivedStateOf { state.offset.takeUnless { it.isNaN() } ?: 0f } }
    val endArmed = hasEnd && width > 0f && -offset > endArmAt
    val startArmed = hasStart && width > 0f && offset > startArmAt
    val armedNow by rememberUpdatedState(endArmed || startArmed)

    // 境目を越えた瞬間に GestureThresholdActivate、戻したら軽い SegmentFrequentTick
    LaunchedEffect(Unit) {
        snapshotFlow { armedNow }.drop(1).collect { armed ->
            if (shown.targetState) {
                haptics.performHapticFeedback(if (armed) HapticFeedbackType.GestureThresholdActivate else HapticFeedbackType.SegmentFrequentTick)
            }
        }
    }
    // 最後まで流れたら実行
    LaunchedEffect(state.settledValue) {
        when (state.settledValue) {
            SwipeAnchor.EndCommit -> { pending = end; shown.targetState = false }
            SwipeAnchor.StartCommit -> { pending = start; shown.targetState = false }
            else -> Unit
        }
    }
    // 縮み終わったら操作を呼び、行を閉じた位置に戻しておく（一覧から消えるなら、そのまま消える）
    LaunchedEffect(shown.currentState, shown.isIdle) {
        if (!shown.currentState && shown.isIdle) {
            pending?.onAction?.invoke()
            pending = null
            state.snapTo(SwipeAnchor.Closed)
            shown.targetState = true
        }
    }

    val pick: (SwipeAction) -> Unit = { a ->
        if (a.destructive) {
            pending = a
            shown.targetState = false
        } else {
            scope.launch { state.animateTo(SwipeAnchor.Closed) }
            a.onAction()
        }
    }

    val actions = (endButtons + listOfNotNull(startAction)).map { a ->
        CustomAccessibilityAction(a.label) { a.onAction(); true }
    }
    val fling = AnchoredDraggableDefaults.flingBehavior(
        state,
        positionalThreshold = { d -> d * CommitFraction },
        animationSpec = MawaruMotion.spatial(),
    )

    AnimatedVisibility(
        visibleState = shown,
        enter = EnterTransition.None,
        exit = shrinkVertically(MawaruMotion.spatialFast()) + fadeOut(MawaruMotion.effectsFast()),
        modifier = modifier,
    ) {
        Box(
            Modifier.onSizeChanged { s ->
                val w = s.width.toFloat()
                width = w
                state.updateAnchors(
                    DraggableAnchors {
                        SwipeAnchor.Closed at 0f
                        if (endButtons.isNotEmpty()) SwipeAnchor.Open at -reveal
                        if (hasEnd) SwipeAnchor.EndCommit at -w
                        if (hasStart) SwipeAnchor.StartCommit at w
                    },
                )
            },
        ) {
            // 後ろ：丸いボタン
            val revealed = abs(offset)
            if (offset < 0f && endButtons.isNotEmpty()) {
                EndButtons(endButtons, revealed, reveal, endArmed, onPick = pick, modifier = Modifier.matchParentSize())
            } else if (offset > 0f && startAction != null) {
                StartButton(startAction, revealed, startArmed, Modifier.matchParentSize())
            }
            // 前：カード。引くほど4つの角が丸くなる（元の形と重ねて切るので、外側の大きい角はそのまま）
            val fraction = if (offset < 0f && reveal > 0f) (revealed / reveal).coerceIn(0f, 1f)
            else (revealed / max(1f, width * 0.15f)).coerceIn(0f, 1f)
            val corner = lerpDp(MawaruTokens.Radius.groupInner, MawaruTokens.Radius.group, fraction)
            Box(
                Modifier
                    .offset { IntOffset(offset.roundToInt(), 0) }
                    .anchoredDraggable(state, Orientation.Horizontal, flingBehavior = fling)
                    .clip(shape)
                    .clip(RoundedCornerShape(corner))
                    .semantics { customActions = actions },
            ) {
                content()
                // 開いている間は、行を押すと閉じる（行そのもののタップは届かない）
                if (state.settledValue == SwipeAnchor.Open) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                scope.launch { state.animateTo(SwipeAnchor.Closed) }
                            },
                    )
                }
            }
        }
    }
}

/** 左へずらしたときの丸いボタンの列（右端そろえ）。端に近いものから順にふくらむ */
@Composable
private fun EndButtons(
    buttons: List<SwipeAction>,
    revealed: Float,
    reveal: Float,
    armed: Boolean,
    onPick: (SwipeAction) -> Unit,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val r = (revealed / reveal).coerceIn(0f, 1.2f)
    // 開いた位置を越えて引いた分は、余白と間に配って少し広げる（1.2 倍まで。Nook と同じ）
    val extra = with(density) { (revealed - reveal).coerceIn(0f, reveal * 0.2f).toDp() }
    val stick by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.spatial(), label = "swipeStick")
    // 端の丸は、境目を越えたらカードの端に付いてくる（1.2 倍を越えた分だけ内側へ）
    val follow = with(density) { max(0f, revealed - reveal * 1.2f).toDp() }
    Row(
        modifier.padding(start = PadStart + extra * 0.4f, end = PadEnd + extra * 0.35f),
        horizontalArrangement = Arrangement.spacedBy(Gap + extra * 0.25f, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val n = buttons.size
        buttons.forEachIndexed { i, a ->
            val fromEdge = n - 1 - i // 0 = いちばん端（削除）
            val delay = if (n == 1) 0.2f else 0.2f + 0.45f * fromEdge / (n - 1)
            val t = ((r - delay) / 0.3f).coerceIn(0f, 1f)
            val grow = 1f - (1f - t) * (1f - t) // easeOut
            val isEdge = fromEdge == 0
            // 境目を越えたら、端以外の丸は引っ込み、端の丸は少しふくらんでカードに付いてくる
            val scale = if (isEdge) grow * (1f + 0.1f * stick) else grow * (1f - stick)
            CircleButton(
                a,
                filled = isEdge && armed,
                onClick = { onPick(a) },
                modifier = Modifier
                    .then(if (isEdge) Modifier.offset(x = -follow * stick) else Modifier)
                    .graphicsLayer { scaleX = scale; scaleY = scale; alpha = grow },
            )
        }
    }
}

/** 右へずらしたときの丸（空いたところのまん中に。越えると塗られてふくらむ） */
@Composable
private fun StartButton(action: SwipeAction, revealed: Float, armed: Boolean, modifier: Modifier) {
    val density = LocalDensity.current
    val pop by animateFloatAsState(if (armed) 1f else 0f, MawaruMotion.spatialFast(), label = "swipePop")
    val buttonPx = with(density) { Button.toPx() }
    val appear = (revealed / (buttonPx * 1.6f)).coerceIn(0f, 1f)
    val center = with(density) { max(PadStart.toPx(), (revealed - buttonPx) / 2f).toDp() }
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        CircleButton(
            action,
            filled = armed,
            onClick = null,
            modifier = Modifier
                .offset(x = center)
                .graphicsLayer {
                    val s = (0.6f + 0.4f * appear) * (1f + 0.1f * pop)
                    scaleX = s; scaleY = s; alpha = appear
                },
        )
    }
}

/**
 * 丸いボタン（48）。削除は薄い赤の丸に赤いアイコン（Nook と同じ）、境目を越えると赤く塗られて panel 色のアイコン。
 * ほかは灰色（fill）の丸に文字色のアイコン、越えると溝の灰色（track）に濃くなる
 */
@Composable
private fun CircleButton(action: SwipeAction, filled: Boolean, onClick: (() -> Unit)?, modifier: Modifier) {
    val c = Mw.colors
    val f by animateFloatAsState(if (filled) 1f else 0f, MawaruMotion.effectsFast(), label = "swipeFill")
    val bg = if (action.destructive) lerp(c.danger.copy(alpha = 0.14f), c.danger, f) else lerp(c.fill, c.track, f)
    val fg = if (action.destructive) lerp(c.danger, c.panel, f) else c.ink
    Box(
        modifier
            .size(Button)
            .clip(CircleShape)
            .background(bg)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = action.label }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
    }
}
