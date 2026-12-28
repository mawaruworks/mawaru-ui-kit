package works.mawaru.uikit.containers

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.theme.action
import kotlin.math.max

/*
 * 取り消しバー（spec 5.5「取り消し札」）。iOS 版の UndoCenter と同じ決めごと：
 * - 幅は中身（文字と操作）の分だけで、まん中に置く。高さ 44 のカプセル。反転色（inverse / onInverse）
 * - 右に操作を1つ置ける（「戻す」など）。操作はカプセルの端から 4 内側の小さなカプセル（角は同心円 22 / 18）
 * - 文言の中の {name} は名前に置きかわり、長いときは名前の部分だけ「…」で切る（「を消しました」はいつも見える）
 * - 操作なしは 4 秒、操作付きは 8 秒で消える。指で触れているあいだは止まり、下へはらうと消える
 * - 次のが来たら入れ替わる（順番待ちにしない）
 */

/** 取り消しバーに出すもの。[show] で出す。置き場所は [MawaruUndoBar] */
@Stable
class MawaruUndoState {
    class Item internal constructor(
        val message: String,
        val name: String?,
        val actionLabel: String?,
        val actionIcon: ImageVector?,
        val actionIconAtEnd: Boolean,
        val durationMillis: Long,
        internal val onAction: (() -> Unit)?,
    )

    var current: Item? by mutableStateOf(null)
        private set

    /**
     * バーを出す（出ているものとは入れ替わる）。
     * @param message 文言。`{name}` を入れると [name] に置きかわり、長いときは名前の部分だけ切る
     * @param actionLabel 右の操作の文字（「戻す」「設定」など）。null なら操作なし
     * @param actionIcon 操作に付けるアイコン（戻すは MawaruIcons.Undo を文字の前、よそへ移るのは MawaruIcons.OpenOutside を文字の後ろ）
     * @param durationMillis 消えるまでの時間。null なら操作なし 4 秒・操作付き 8 秒
     */
    fun show(
        message: String,
        name: String? = null,
        actionLabel: String? = null,
        actionIcon: ImageVector? = null,
        actionIconAtEnd: Boolean = false,
        durationMillis: Long? = null,
        onAction: (() -> Unit)? = null,
    ) {
        current = Item(
            message = message,
            name = name,
            actionLabel = actionLabel,
            actionIcon = actionIcon,
            actionIconAtEnd = actionIconAtEnd,
            durationMillis = durationMillis ?: if (actionLabel != null) ACTION_MILLIS else PLAIN_MILLIS,
            onAction = onAction,
        )
    }

    /** 出ているバーを消す */
    fun hide() { current = null }

    internal fun hide(item: Item) { if (current === item) current = null }

    internal fun perform(item: Item) {
        if (current !== item) return
        current = null
        item.onAction?.invoke()
    }

    companion object {
        const val PLAIN_MILLIS = 4_000L
        const val ACTION_MILLIS = 8_000L
    }
}

@Composable
fun rememberMawaruUndoState(): MawaruUndoState = remember { MawaruUndoState() }

/**
 * 取り消しバーを置く。画面の下（タブがある画面ならタブの上）に重ね、[modifier] で下の余白を渡す。
 * @param actionColor 操作の色（アプリのテーマカラーなど）。反転色の面の上で読める濃さ（4.5:1）まで自動で寄せる
 */
@Composable
fun MawaruUndoBar(
    state: MawaruUndoState,
    modifier: Modifier = Modifier,
    actionColor: Color = Mw.colors.inverseAccent,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AnimatedContent(
            targetState = state.current,
            transitionSpec = {
                (slideInVertically(MawaruMotion.spatialFast()) { it / 2 } + fadeIn(MawaruMotion.effectsFast())) togetherWith
                    (slideOutVertically(MawaruMotion.spatialFast()) { it / 2 } + fadeOut(MawaruMotion.effectsFast()))
            },
            contentAlignment = Alignment.BottomCenter,
            label = "undo-bar",
        ) { item ->
            if (item != null) UndoBarContent(state, item, actionColor)
            else Spacer(Modifier.width(0.dp))
        }
    }
}

@Composable
private fun UndoBarContent(state: MawaruUndoState, item: MawaruUndoState.Item, actionColor: Color) {
    var held by remember(item) { mutableStateOf(false) }
    var remaining by remember(item) { mutableLongStateOf(item.durationMillis) }
    LaunchedEffect(item, held) {
        if (held) return@LaunchedEffect
        val start = SystemClock.uptimeMillis()
        try {
            delay(remaining)
            state.hide(item)
        } finally {
            remaining = max(MIN_AFTER_RELEASE, remaining - (SystemClock.uptimeMillis() - start))
        }
    }
    val drag = remember(item) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dismissPx = with(LocalDensity.current) { 40.dp.toPx() }
    val ground = Mw.colors.inverse
    val ink = Mw.colors.onInverse
    val accent = remember(actionColor, ground) { readableOn(actionColor, ground) }
    Row(
        Modifier
            .padding(horizontal = MawaruTokens.Space.l)
            .widthIn(max = MawaruTokens.Layout.undoMaxWidth)
            .graphicsLayer { translationY = drag.value }
            .pointerInput(item) {
                // 触れているあいだは止める。下へはらうと消える（操作のタップは邪魔しない）
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    held = true
                    var dy = 0f
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        dy = max(0f, dy + change.positionChange().y)
                        scope.launch { drag.snapTo(dy) }
                    } while (event.changes.any { it.pressed })
                    held = false
                    if (dy > dismissPx) state.hide(item)
                    else scope.launch { drag.animateTo(0f, MawaruMotion.spatialFast()) }
                }
            }
            .clip(CircleShape)
            .background(ground)
            .heightIn(min = BAR_HEIGHT)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 20.dp, end = if (item.actionLabel != null) ACTION_INSET else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val text = MaterialTheme.typography.bodyMedium
        Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
            val at = item.message.indexOf(NAME)
            if (item.name != null && at >= 0) {
                // 名前だけを切って1つの文にする（3つに分けると、切った名前のうしろに隙間が残る）
                val before = item.message.substring(0, at)
                val after = item.message.substring(at + NAME.length)
                val measurer = rememberTextMeasurer()
                BoxWithConstraints {
                    val shown = remember(item, constraints.maxWidth, text) {
                        fitName(before, item.name, after, constraints.maxWidth) { candidate ->
                            measurer.measure(candidate, text, maxLines = 1, softWrap = false).size.width
                        }
                    }
                    Text(shown, style = text, color = ink, maxLines = 1, softWrap = false)
                }
            } else {
                Text(item.message, style = text, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        val label = item.actionLabel
        if (label != null) {
            Spacer(Modifier.width(MawaruTokens.Space.s))
            Row(
                Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = BAR_HEIGHT - ACTION_INSET * 2)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { state.perform(item) }
                    .padding(horizontal = MawaruTokens.Space.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs),
            ) {
                val icon = item.actionIcon
                if (icon != null && !item.actionIconAtEnd) Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelLarge.action, color = accent, maxLines = 1, softWrap = false)
                if (icon != null && item.actionIconAtEnd) Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** before＋name＋after が [maxWidth] に入るよう、name の後ろだけを「…」で切る（前後の文言はいつも残す） */
internal fun fitName(before: String, name: String, after: String, maxWidth: Int, widthOf: (String) -> Int): String {
    val full = before + name + after
    if (maxWidth == Constraints.Infinity || widthOf(full) <= maxWidth) return full
    fun cut(k: Int): String {
        var end = k
        if (end in 1 until name.length && Character.isLowSurrogate(name[end])) end-- // 絵文字などを半分で切らない
        return before + name.substring(0, end).trimEnd() + "…" + after
    }
    var lo = 0
    var hi = name.length - 1
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (widthOf(cut(mid)) <= maxWidth) lo = mid else hi = mid - 1
    }
    return cut(lo)
}

/** [color] を [ground] の上で文字として読める濃さ（コントラスト 4.5:1）まで、白か黒に寄せる */
internal fun readableOn(color: Color, ground: Color): Color {
    fun ratio(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return if (la > lb) la / lb else lb / la
    }
    if (ratio(color, ground) >= 4.5f) return color
    val toward = if (ground.luminance() < 0.5f) Color.White else Color.Black
    var t = 0f
    var c = color
    while (t < 1f && ratio(c, ground) < 4.5f) {
        t += 0.05f
        c = Color(
            red = color.red + (toward.red - color.red) * t,
            green = color.green + (toward.green - color.green) * t,
            blue = color.blue + (toward.blue - color.blue) * t,
        )
    }
    return c
}

private const val NAME = "{name}"
private const val MIN_AFTER_RELEASE = 1_500L
private val BAR_HEIGHT = 44.dp
private val ACTION_INSET = 4.dp
