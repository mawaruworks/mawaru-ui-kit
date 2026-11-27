package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import kotlin.math.abs
import kotlin.math.roundToInt

data class DockTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector, val placeholder: String)

/** スクラブ中に指の下のアイコンが大きくなる割合と、選んだ瞬間につぶれる割合（Claude アプリの動画から） */
private const val LiftScale = 1.14f
private const val SquashScale = 0.83f

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * 下部のタブ：Claude の Android アプリ（動画の分析）と同じ見た目と動き。
 *
 * 見た目（寸法は tokens.json の layout）
 *   - タブの中心は、バーの幅をタブの数 + 1 に等分した境目（4 つなら 1/5・2/5・3/5・4/5）。動画の 412dp 幅では 82dp 間隔
 *   - 選んでいるタブには 68×44dp の太いピルの印。アイコンは 24dp、選んでいると塗りの形
 *   - 名前は普段は出さない
 * タップ
 *   - 指が触れると印の中に Android 標準の波紋。新しいタブの印は中央から広がり（幅 40%→100%、約 90ms）、
 *     古い印はその場で消える。印がタブ間を滑ることはない。アイコンの色は約 200ms で変わる
 * 押したまま横になぞる（スクラブ）
 *   - 押したら（動かす前から）指の上に黒いラベル（反転色のピル）が出て、指に 1:1 でついていく。文字はタブの中間を越えた瞬間に入れ替わる
 *   - 印は「伸びるピル」になる。進む側の端は指に 1:1、後ろの端はバネで遅れてついてくる（最大 1.6 倍）。
 *     指が止まると元の幅に戻って、近いタブに吸い付く。押し始めたタブには薄い残像が残る
 *   - 指の下のタブのアイコンは少し大きくなって浮き上がり（1.14 倍、下端を軸に）、離して選んだ瞬間に縦に少しつぶれて戻る
 *   - タブを越えるたびに軽い手応え（SegmentTick）。スクラブに入ったときにも 1 回（GestureThresholdActivate）
 *   - 中身は指を離したときに初めて切り替わる
 * 読み上げでは、各タブが「タブ」として名前つきで読まれる（selectable + Role.Tab）。
 */
@Composable
fun MawaruDock(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val L = MawaruTokens.Layout
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)

    val half = with(density) { L.dockIndicatorWidth.toPx() } / 2f
    val indH = with(density) { L.dockIndicatorHeight.toPx() }
    val padPx = with(density) { L.dockPadding.toPx() }
    val maxStretch = half * 2f * 1.6f
    val hystPx = with(density) { 8.dp.toPx() }
    val moveSlopPx = with(density) { 3.dp.toPx() }

    var barWidth by remember { mutableFloatStateOf(0f) }
    // 各タブの中心（このバーの左端からの横位置）。バーの幅をタブの数 + 1 に等分した境目に置く
    // （4 つなら幅の 1/5・2/5・3/5・4/5。動画の 412dp 幅ではちょうど 82dp 間隔になる）
    fun center(i: Int): Float = barWidth * (i + 1) / (tabs.size + 1)
    fun nearest(x: Float): Int = tabs.indices.minByOrNull { abs(center(it) - x) } ?: 0

    var scrubbing by remember { mutableStateOf(false) }
    // 指がバーに触れているあいだ（動かす前も）。触れた瞬間から指の上に名前のラベルを出す
    var pressing by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(false) } // 自前の伸びる印を描いているあいだ（離したあと吸い付くまで含む）
    var origin by remember { mutableIntStateOf(0) }
    var hovered by remember { mutableIntStateOf(0) }
    // 指を離して選んだタブ（アイコンが一瞬つぶれて戻る合図に使う）
    var committed by remember { mutableIntStateOf(-1) }
    var commitTick by remember { mutableIntStateOf(0) }
    var fingerX by remember { mutableFloatStateOf(0f) }
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    var trailJob by remember { mutableStateOf<Job?>(null) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    fun settle(to: Int, then: () -> Unit = {}) {
        trailJob?.cancel()
        settleJob?.cancel()
        settleJob = scope.launch {
            val c = center(to)
            launch { left.animateTo(c - half, MawaruMotion.spatialFast()) }
            right.animateTo(c + half, MawaruMotion.spatialFast())
            then()
        }
    }

    val shown = if (scrubbing) hovered else selected

    Box(
        Modifier
            .fillMaxWidth()
            .height(L.dockIndicatorHeight + L.dockPadding * 2)
            .onSizeChanged { barWidth = it.width.toFloat() }
            .pointerInput(tabs.size) {
                awaitEachGesture {
                    // 子（各タブ）より先に指の動きを見る。横に動いたらスクラブとして横取りし、タップは取り消す
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val id = down.id
                    val startX = down.position.x
                    var followX = startX
                    var active = false
                    var finished = false
                    // 触れた瞬間に、そのタブの名前を指の上に出す（長押しを待たない）
                    hovered = nearest(startX)
                    fingerX = startX.coerceIn(center(0), center(tabs.lastIndex))
                    pressing = true
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == id } ?: break
                            if (!ch.pressed) {
                                if (active) {
                                    ch.consume()
                                    finished = true
                                    val to = hovered
                                    scrubbing = false
                                    select(to)
                                    committed = to
                                    commitTick++
                                    settle(to) { overlay = false }
                                }
                                break
                            }
                            val x = ch.position.x.coerceIn(center(0), center(tabs.lastIndex))
                            if (!active && abs(ch.position.x - startX) > viewConfiguration.touchSlop) {
                                active = true
                                origin = nearest(startX)
                                hovered = origin
                                settleJob?.cancel()
                                scope.launch {
                                    left.snapTo(center(origin) - half)
                                    right.snapTo(center(origin) + half)
                                }
                                scrubbing = true
                                overlay = true
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            }
                            if (active) {
                                ch.consume()
                                fingerX = x
                                // タブの中間で指が細かく揺れても行ったり来たりしないよう、中間を少し越えてから切り替える
                                val h = nearest(x)
                                if (h != hovered && abs(x - center(h)) + hystPx < abs(x - center(hovered))) {
                                    hovered = h
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                // 指がほとんど動いていない（揺れているだけ）なら、印は動かさない
                                if (abs(x - followX) < moveSlopPx) continue
                                val dir = x - followX
                                followX = x
                                settleJob?.cancel()
                                trailJob?.cancel()
                                trailJob = scope.launch {
                                    // 進む側の端はごく硬いバネでほぼ指どおりに、後ろの端は柔らかいバネで遅れて追いかける
                                    if (dir >= 0f) {
                                        if (x + half - left.value > maxStretch) left.snapTo(x + half - maxStretch)
                                        launch { right.animateTo(x + half, MawaruMotion.effectsFast()) }
                                        launch { left.animateTo(x - half, MawaruMotion.spatial()) }
                                    } else {
                                        if (right.value - (x - half) > maxStretch) right.snapTo(x - half + maxStretch)
                                        launch { left.animateTo(x - half, MawaruMotion.effectsFast()) }
                                        launch { right.animateTo(x + half, MawaruMotion.spatial()) }
                                    }
                                    // 指が止まったら、近いタブに吸い付く
                                    delay(90)
                                    settle(hovered)
                                }
                            }
                        }
                    } finally {
                        pressing = false
                        // 途中で取り消されたとき（別の指、画面の切り替えなど）は、元のタブに戻す
                        if (active && !finished) {
                            scrubbing = false
                            settle(current) { overlay = false }
                        }
                    }
                }
            },
    ) {
        val pill = Mw.colors.fill
        // 押し始めたタブの残像
        if (scrubbing && hovered != origin) {
            Box(
                Modifier
                    .offset { IntOffset((center(origin) - half).roundToInt(), padPx.roundToInt()) }
                    .size(L.dockIndicatorWidth, L.dockIndicatorHeight)
                    .background(pill.copy(alpha = 0.45f), CircleShape),
            )
        }
        // 伸びる印
        if (overlay) {
            Box(
                Modifier
                    .offset { IntOffset(left.value.roundToInt(), padPx.roundToInt()) }
                    .size(with(density) { (right.value - left.value).coerceAtLeast(0f).toDp() }, L.dockIndicatorHeight)
                    .background(pill, CircleShape),
            )
        }

        // タブ1つ分の幅：バーの幅をタブの数 + 1 に等分した幅。中央寄せで並べると、中心が等分の境目に来る
        val slot = with(density) { (barWidth / (tabs.size + 1)).toDp() }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = L.dockPadding)
                .selectableGroup(),
            horizontalArrangement = Arrangement.Center,
        ) {
            tabs.forEachIndexed { i, tab ->
                DockItem(
                    tab = tab,
                    selected = i == shown,
                    showIndicator = !overlay,
                    fast = scrubbing,
                    lifted = (pressing || scrubbing) && i == hovered,
                    squashKey = if (i == committed) commitTick else 0,
                    width = slot,
                    onClick = { select(i) },
                )
            }
        }

        // 指の上に出る名前のラベル（見た目は M3 のプレーンツールチップと同じ：反転色の小さなピル）
        var labelWidth by remember { mutableFloatStateOf(0f) }
        AnimatedVisibility(
            visible = pressing || scrubbing,
            enter = scaleIn(MawaruMotion.spatialFast(), initialScale = 0.5f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                fadeIn(MawaruMotion.effectsFast()),
            exit = scaleOut(tween(33), targetScale = 0.8f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeOut(tween(33)),
            modifier = Modifier.offset {
                val x = (fingerX - labelWidth / 2f).coerceIn(0f, (barWidth - labelWidth).coerceAtLeast(0f))
                val y = padPx - L.scrubLabelGap.toPx() - L.scrubLabelHeight.toPx()
                IntOffset(x.roundToInt(), y.roundToInt())
            },
        ) {
            Box(
                Modifier
                    .onSizeChanged { labelWidth = it.width.toFloat() }
                    .height(L.scrubLabelHeight)
                    .background(Mw.colors.inverse, CircleShape)
                    .animateContentSize(MawaruMotion.spatialFast())
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tabs[hovered].label, style = MaterialTheme.typography.labelLarge, color = Mw.colors.onInverse, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DockItem(
    tab: DockTab,
    selected: Boolean,
    showIndicator: Boolean,
    fast: Boolean,
    lifted: Boolean,
    squashKey: Int,
    width: Dp,
    onClick: () -> Unit,
) {
    val L = MawaruTokens.Layout
    val interaction = remember { MutableInteractionSource() }
    // 印：選ばれたら中央から広がる（幅 40%→100%）。外れたらその場で消す
    val grow = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) {
        if (selected) {
            grow.snapTo(0.4f)
            grow.animateTo(1f, tween(90, easing = EmphasizedDecelerate))
        } else {
            grow.snapTo(0f)
        }
    }
    // スクラブ中、指の下のタブのアイコンだけ少し大きくなって浮き上がる（Claude アプリの動画：約 1.14 倍、下端は動かない）。
    // 行き過ぎないバネで、上がるのも戻るのも同じなめらかさ
    val lift by animateFloatAsState(if (lifted) 1f else 0f, MawaruMotion.effectsSlow(), label = "lift")
    // 指を離して選んだ瞬間、アイコンが縦に少しつぶれて（0.83）すぐ戻る
    val squash = remember { Animatable(1f) }
    LaunchedEffect(squashKey) {
        if (squashKey > 0) {
            squash.snapTo(SquashScale)
            squash.animateTo(1f, MawaruMotion.effects())
        }
    }
    val tint by animateColorAsState(
        if (selected) Mw.colors.ink else Mw.colors.inkSub,
        tween(if (fast) 50 else 200),
        label = "tint",
    )
    Box(
        Modifier
            .width(width)
            .height(L.dockIndicatorHeight)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
            )
            .semantics { contentDescription = tab.label },
        contentAlignment = Alignment.Center,
    ) {
        // 波紋は印と同じピルの中に出す（Android 標準の波紋）
        Box(
            Modifier
                .size(L.dockIndicatorWidth, L.dockIndicatorHeight)
                .clip(CircleShape)
                .indication(interaction, ripple()),
        ) {
            if (showIndicator && selected) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(L.dockIndicatorWidth * grow.value, L.dockIndicatorHeight)
                        .background(Mw.colors.fill, CircleShape),
                )
            }
        }
        Icon(
            if (selected) tab.selectedIcon else tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    // 下端を軸に大きくするので、上へふわっと浮き上がって見える
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    val l = 1f + (LiftScale - 1f) * lift
                    scaleX = l
                    scaleY = l * squash.value
                },
        )
    }
}
