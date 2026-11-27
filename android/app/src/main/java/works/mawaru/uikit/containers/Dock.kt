package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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

/** M3 のナビゲーションバーの印（アクティブインジケーター）の大きさ */
private val IndicatorWidth = 64.dp
private val IndicatorHeight = 32.dp

/**
 * 下部のタブ：Material 3 標準のナビゲーションバー ＋ 押したままなぞって選ぶ操作（スクラブ）。
 *
 * タップは M3 標準のまま（ラベルは出ない。印が中央から広がり、波紋も標準）。
 * 押したまま指を横に滑らせると（Claude の Android アプリと同じ）：
 *   - 指の上に黒いラベルが出て、指に 1:1 でついていく。文字はタブとタブの中間を越えた瞬間に入れ替わる
 *   - 印は「伸びるピル」になる。進む側の端は指に 1:1、後ろの端はバネで遅れてついてくる（最大 1.6 倍）。
 *     指が止まると元の幅に戻って、近いタブに吸い付く
 *   - 押し始めたタブには薄い残像の印が残る
 *   - タブを越えるたびに軽い手応え（SegmentTick）。スクラブに入ったときにも 1 回（GestureThresholdActivate）
 *   - 中身は指を離したときに初めて切り替わる
 * 中身の横スワイプでタブを切り替える操作は付けない（Claude にもなく、M3 も勧めていない）。
 */
@Composable
fun MawaruDock(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)
    val half = with(density) { IndicatorWidth.toPx() } / 2f
    val maxStretch = half * 2f * 1.6f

    // 各タブの中心（このバーの左端からの横位置）と、アイコンの中心の高さ
    val centers = remember(tabs.size) { mutableStateListOf<Float>().apply { repeat(tabs.size) { add(0f) } } }
    var iconY by remember { mutableFloatStateOf(0f) }
    var barCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    var scrubbing by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(false) } // 自前の印を描いているあいだ（離したあと吸い付くまで含む）
    var origin by remember { mutableIntStateOf(0) }
    var hovered by remember { mutableIntStateOf(0) }
    var fingerX by remember { mutableFloatStateOf(0f) }
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    var trailJob by remember { mutableStateOf<Job?>(null) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    fun nearest(x: Float): Int = centers.indices.minByOrNull { abs(centers[it] - x) } ?: 0
    fun settle(to: Int, then: () -> Unit = {}) {
        trailJob?.cancel()
        settleJob?.cancel()
        settleJob = scope.launch {
            val c = centers[to]
            launch { left.animateTo(c - half, MawaruMotion.spatialFast()) }
            right.animateTo(c + half, MawaruMotion.spatialFast())
            then()
        }
    }

    val shown = if (scrubbing) hovered else selected

    Box(
        Modifier
            .onGloballyPositioned { barCoords = it }
            .pointerInput(tabs.size) {
                awaitEachGesture {
                    // 子（各タブ）より先に指の動きを見る。横に動いたらスクラブとして横取りし、タップは取り消す
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val id = down.id
                    val startX = down.position.x
                    var lastX = startX
                    var active = false
                    var finished = false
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
                                    settle(to) { overlay = false }
                                }
                                break
                            }
                            val x = ch.position.x.coerceIn(centers.first(), centers.last())
                            if (!active && abs(ch.position.x - startX) > viewConfiguration.touchSlop) {
                                active = true
                                origin = nearest(startX)
                                hovered = origin
                                settleJob?.cancel()
                                scope.launch {
                                    left.snapTo(centers[origin] - half)
                                    right.snapTo(centers[origin] + half)
                                }
                                scrubbing = true
                                overlay = true
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            }
                            if (active) {
                                ch.consume()
                                fingerX = x
                                val h = nearest(x)
                                if (h != hovered) {
                                    hovered = h
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                val dir = x - lastX
                                lastX = x
                                settleJob?.cancel()
                                trailJob?.cancel()
                                trailJob = scope.launch {
                                    // 進む側の端は指に 1:1、後ろの端はバネで追いかける
                                    if (dir >= 0f) {
                                        right.snapTo(x + half)
                                        if (right.value - left.value > maxStretch) left.snapTo(right.value - maxStretch)
                                        if (left.value > x - half) left.snapTo(x - half)
                                        launch { left.animateTo(x - half, MawaruMotion.spatial()) }
                                    } else {
                                        left.snapTo(x - half)
                                        if (right.value - left.value > maxStretch) right.snapTo(left.value + maxStretch)
                                        if (right.value < x + half) right.snapTo(x + half)
                                        launch { right.animateTo(x + half, MawaruMotion.spatial()) }
                                    }
                                    // 指が止まったら、近いタブに吸い付く
                                    delay(90)
                                    settle(hovered)
                                }
                            }
                        }
                    } finally {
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
                    .offset { IntOffset((centers[origin] - half).roundToInt(), (iconY - with(density) { IndicatorHeight.toPx() } / 2f).roundToInt()) }
                    .size(IndicatorWidth, IndicatorHeight)
                    .background(pill.copy(alpha = 0.45f), CircleShape),
            )
        }
        // 伸びる印
        if (overlay) {
            Box(
                Modifier
                    .offset { IntOffset(left.value.roundToInt(), (iconY - IndicatorHeight.toPx() / 2f).roundToInt()) }
                    .size(with(density) { (right.value - left.value).coerceAtLeast(0f).toDp() }, IndicatorHeight)
                    .background(pill, CircleShape),
            )
        }

        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            tabs.forEachIndexed { i, tab ->
                NavigationBarItem(
                    selected = i == shown,
                    onClick = { select(i) },
                    modifier = Modifier.onGloballyPositioned { c ->
                        val bar = barCoords ?: return@onGloballyPositioned
                        if (i < centers.size) centers[i] = c.positionInRoot().x - bar.positionInRoot().x + c.size.width / 2f
                    },
                    icon = {
                        Icon(
                            if (i == shown) tab.selectedIcon else tab.icon,
                            contentDescription = null,
                            modifier = if (i == 0) {
                                Modifier.onGloballyPositioned { c ->
                                    val bar = barCoords ?: return@onGloballyPositioned
                                    iconY = c.positionInRoot().y - bar.positionInRoot().y + c.size.height / 2f
                                }
                            } else Modifier,
                        )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    alwaysShowLabel = false,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Mw.colors.ink,
                        selectedTextColor = Mw.colors.ink,
                        // スクラブ中は自前の伸びる印を描くので、標準の印は隠す
                        indicatorColor = if (overlay) Color.Transparent else Mw.colors.fill,
                        unselectedIconColor = Mw.colors.inkSub,
                        unselectedTextColor = Mw.colors.inkSub,
                    ),
                )
            }
        }

        // 指の上に出る名前のラベル（見た目は M3 のプレーンツールチップと同じ：反転色の小さなピル）
        var labelWidth by remember { mutableFloatStateOf(0f) }
        val labelH = MawaruTokens.Layout.scrubLabelHeight
        val gap = MawaruTokens.Layout.scrubLabelGap
        AnimatedVisibility(
            visible = scrubbing,
            enter = scaleIn(MawaruMotion.spatialFast(), initialScale = 0.5f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                fadeIn(MawaruMotion.effectsFast()),
            exit = scaleOut(tween(33), targetScale = 0.8f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeOut(tween(33)),
            modifier = Modifier.offset {
                val barW = barCoords?.size?.width?.toFloat() ?: 0f
                val x = (fingerX - labelWidth / 2f).coerceIn(0f, (barW - labelWidth).coerceAtLeast(0f))
                val y = iconY - IndicatorHeight.toPx() / 2f - gap.toPx() - labelH.toPx()
                IntOffset(x.roundToInt(), y.roundToInt())
            },
        ) {
            Box(
                Modifier
                    .onSizeChanged { labelWidth = it.width.toFloat() }
                    .height(labelH)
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
