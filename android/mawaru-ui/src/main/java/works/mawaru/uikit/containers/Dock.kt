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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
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

/**
 * 下のタブ1つ分。[content] を渡すと、アイコンの代わりにそれを 24dp の枠に描く（利用者のアバター画像など）。
 * 引数の selected は選んでいるかどうか。浮き上がり・つぶれる動きはアイコンと同じようにかかる
 */
data class DockTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val placeholder: String = "",
    val content: (@Composable (selected: Boolean) -> Unit)? = null,
)

/** スクラブ中に指の下のアイコンが大きくなる割合と、選んだ瞬間につぶれる割合（Claude アプリの動画から） */
private const val LiftScale = 1.14f
private const val SquashScale = 0.83f

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * 下部のタブ：Claude の Android アプリ（動画の分析）と同じ見た目と動き。
 * [originColor] は、なぞっているあいだ押し始めたタブに残る薄い残像の色（null なら印と同じ fill）。
 * 印をアプリの色にしたときも、残像だけは元のグレーにしたい、という使い方のため。
 * [iconSize] はアイコンの大きさ（標準 24）。[spread] を渡すと、タブの中心を「バーの幅の spread 割をタブの数で等分した
 * それぞれの真ん中」に置く（例：0.87。タブが少ないときに左右へ広がる）。null なら幅をタブの数 + 1 に等分した境目。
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
    originColor: Color? = null,
    iconSize: Dp = 24.dp,
    spread: Float? = null,
) = MawaruTabStrip(tabs, selected, onSelect, vertical = false, originColor = originColor, iconSize = iconSize, spread = spread)

/**
 * ドックとレールで共通のタブの列。[vertical] = true でレール（縦に並べ、縦になぞって選ぶ。名前の札は指の右に出す）。
 * レールではタブを上から [MawaruTokens.Layout.railItemPitch] 間隔で並べる。
 */
@Composable
internal fun MawaruTabStrip(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    vertical: Boolean,
    originColor: Color? = null,
    iconSize: Dp = 24.dp,
    spread: Float? = null,
) {
    val L = MawaruTokens.Layout
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)

    // 進む向き（ドックは横、レールは縦）の印の半分の長さ
    val half = with(density) { (if (vertical) L.dockIndicatorHeight else L.dockIndicatorWidth).toPx() } / 2f
    // 印の、進む向きと直角の位置（ドックは上からの余白、レールは左右の中央）
    val padPx = with(density) { (if (vertical) (L.railWidth - L.dockIndicatorWidth) / 2 else L.dockPadding).toPx() }
    val pitchPx = with(density) { L.railItemPitch.toPx() }
    val maxStretch = half * 2f * 1.6f
    val hystPx = with(density) { 8.dp.toPx() }
    val moveSlopPx = with(density) { 3.dp.toPx() }

    var barWidth by remember { mutableFloatStateOf(0f) }
    // 各タブの中心（このバーの左端からの横位置）。バーの幅をタブの数 + 1 に等分した境目に置く
    // （4 つなら幅の 1/5・2/5・3/5・4/5。動画の 412dp 幅ではちょうど 82dp 間隔になる）
    fun center(i: Int): Float = when {
        vertical -> pitchPx * i + pitchPx / 2f
        spread != null -> barWidth * (1f - spread) / 2f + barWidth * spread * (i + 0.5f) / tabs.size
        else -> barWidth * (i + 1) / (tabs.size + 1)
    }
    fun IntOffset.Companion.along(main: Float, cross: Float) =
        if (vertical) IntOffset(cross.roundToInt(), main.roundToInt()) else IntOffset(main.roundToInt(), cross.roundToInt())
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
            .then(
                if (vertical) Modifier.width(L.railWidth).height(L.railItemPitch * tabs.size)
                else Modifier.fillMaxWidth().height(L.dockIndicatorHeight + L.dockPadding * 2),
            )
            .onSizeChanged { barWidth = (if (vertical) it.height else it.width).toFloat() }
            .pointerInput(tabs.size) {
                awaitEachGesture {
                    // 子（各タブ）より先に指の動きを見る。横に動いたらスクラブとして横取りし、タップは取り消す
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val id = down.id
                    fun along(p: androidx.compose.ui.geometry.Offset) = if (vertical) p.y else p.x
                    val startX = along(down.position)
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
                            val x = along(ch.position).coerceIn(center(0), center(tabs.lastIndex))
                            if (!active && abs(along(ch.position) - startX) > viewConfiguration.touchSlop) {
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
                    .offset { IntOffset.along(center(origin) - half, padPx) }
                    .size(L.dockIndicatorWidth, L.dockIndicatorHeight)
                    .background((originColor ?: pill).copy(alpha = 0.45f), CircleShape),
            )
        }
        // 伸びる印
        if (overlay) {
            Box(
                Modifier
                    .offset { IntOffset.along(left.value, padPx) }
                    .then(
                        with(density) {
                            val len = (right.value - left.value).coerceAtLeast(0f).toDp()
                            if (vertical) Modifier.size(L.dockIndicatorWidth, len) else Modifier.size(len, L.dockIndicatorHeight)
                        },
                    )
                    .background(pill, CircleShape),
            )
        }

        // タブ1つ分の幅：バーの幅をタブの数 + 1 に等分した幅。中央寄せで並べると、中心が等分の境目に来る
        val slot = with(density) { (if (spread != null) barWidth * spread / tabs.size else barWidth / (tabs.size + 1)).toDp() }
        val item: @Composable (Int, DockTab) -> Unit = { i, tab ->
            DockItem(
                tab = tab,
                selected = i == shown,
                showIndicator = !overlay,
                fast = scrubbing,
                lifted = (pressing || scrubbing) && i == hovered,
                squashKey = if (i == committed) commitTick else 0,
                iconSize = iconSize,
                size = if (vertical) Modifier.width(L.railWidth).height(L.railItemPitch) else Modifier.width(slot).height(L.dockIndicatorHeight),
                onClick = { select(i) },
            )
        }
        if (vertical) {
            Column(Modifier.selectableGroup()) { tabs.forEachIndexed { i, tab -> item(i, tab) } }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = L.dockPadding)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.Center,
            ) { tabs.forEachIndexed { i, tab -> item(i, tab) } }
        }

        // 指の上に出る名前のラベル（見た目は M3 のプレーンツールチップと同じ：反転色の小さなピル）
        var labelWidth by remember { mutableFloatStateOf(0f) }
        // ドックは指の上（下端を軸に広がる）、レールは印の右（左端を軸に広がる）
        val labelOrigin = if (vertical) TransformOrigin(0f, 0.5f) else TransformOrigin(0.5f, 1f)
        AnimatedVisibility(
            visible = pressing || scrubbing,
            enter = scaleIn(MawaruMotion.spatialFast(), initialScale = 0.5f, transformOrigin = labelOrigin) +
                fadeIn(MawaruMotion.effectsFast()),
            exit = scaleOut(tween(33), targetScale = 0.8f, transformOrigin = labelOrigin) + fadeOut(tween(33)),
            modifier = Modifier.offset {
                if (vertical) {
                    val x = padPx + L.dockIndicatorWidth.toPx() + L.scrubLabelGap.toPx()
                    val y = fingerX - L.scrubLabelHeight.toPx() / 2f
                    IntOffset(x.roundToInt(), y.roundToInt())
                } else {
                    val x = (fingerX - labelWidth / 2f).coerceIn(0f, (barWidth - labelWidth).coerceAtLeast(0f))
                    val y = padPx - L.scrubLabelGap.toPx() - L.scrubLabelHeight.toPx()
                    IntOffset(x.roundToInt(), y.roundToInt())
                }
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
    size: Modifier,
    onClick: () -> Unit,
    iconSize: Dp = 24.dp,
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
        size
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
        val iconModifier = Modifier
            .size(iconSize)
            .graphicsLayer {
                // 下端を軸に大きくするので、上へふわっと浮き上がって見える
                transformOrigin = TransformOrigin(0.5f, 1f)
                val l = 1f + (LiftScale - 1f) * lift
                scaleX = l
                scaleY = l * squash.value
            }
        val custom = tab.content
        if (custom != null) {
            Box(iconModifier, contentAlignment = Alignment.Center) { custom(selected) }
        } else {
            Icon(
                if (selected) tab.selectedIcon else tab.icon,
                contentDescription = null,
                tint = tint,
                modifier = iconModifier,
            )
        }
    }
}
