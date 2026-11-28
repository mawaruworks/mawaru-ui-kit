package works.mawaru.uikit.containers

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import works.mawaru.uikit.R
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import kotlin.math.abs

/**
 * 2枚並べの右側（中身）のいちばん根のページのとき true。そのページの左上の「戻る」は出さない
 * （一覧が左に見えているので、Pixel の設定アプリと同じく戻るは要らない）。ui/Common.kt の BarIcon が読む。
 */
val LocalPaneRoot = compositionLocalOf { false }

/**
 * 一覧と中身を横に並べる（spec 8。幅 720 以上、または縦の折れ目で分かれているとき）。
 *
 *   - 一覧は左に幅 360。あいだのつまみを左右に引くと幅が変わり、離すと「360」か「半分」の近い方に吸い付く
 *     （Material 3 の ListDetailPaneScaffold のつまみと同じ考え方。キットの見た目と吸い付きの値で作っている）
 *   - ブック（縦に半開き）や物理的な隙間がある端末では、境目を折れ目にぴったり合わせ、つまみは出さない。折れ目の上には何も置かない
 *   - 一覧と中身はそれぞれ MawaruFrame を持つ（左は “Components” などの大きい見出し、右は部品の名前）
 */
@Composable
fun MawaruTwoPane(
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val L = MawaruTokens.Layout
    val win = LocalMawaruWindow.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // この並べの左端と幅（窓の左からの位置。折れ目の位置を、この並べの中の位置に直すため）
    var originX by remember { mutableFloatStateOf(0f) }
    var totalPx by remember { mutableFloatStateOf(0f) }
    val handlePx = with(density) { L.paneHandleWidth.toPx() }
    val minList = with(density) { L.listPaneMin.toPx() }
    val minDetail = with(density) { L.detailPaneMin.toPx() }
    // 一覧の幅（dp で保存。回転や開閉をまたいでも、引いた幅を覚えておく）
    var listDp by rememberSaveable { mutableFloatStateOf(L.listPaneWidth.value) }
    val listPx = remember { Animatable(with(density) { listDp.dp.toPx() }) }
    fun clampList(v: Float) = v.coerceIn(minList, (totalPx - handlePx - minDetail).coerceAtLeast(minList))
    LaunchedEffect(totalPx) { if (totalPx > 0f) listPx.snapTo(clampList(with(density) { listDp.dp.toPx() })) }

    val book = win.book
    Row(
        modifier
            .fillMaxSize()
            .background(Mw.colors.frame)
            .onGloballyPositioned {
                originX = it.positionInWindow().x
                totalPx = it.size.width.toFloat()
            },
    ) {
        if (book != null && totalPx > 0f) {
            // 折れ目で分ける：左は折れ目の左端まで、右は折れ目の右端から
            val leftPx = (with(density) { book.bounds.left.toPx() } - originX).coerceIn(0f, totalPx)
            val gapPx = with(density) { (book.bounds.right - book.bounds.left).toPx() }
            Box(Modifier.width(with(density) { leftPx.toDp() }).fillMaxHeight()) { list() }
            Box(Modifier.width(with(density) { gapPx.toDp() }).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
        } else {
            Box(Modifier.width(with(density) { listPx.value.toDp() }).fillMaxHeight()) { list() }
            val interaction = remember { MutableInteractionSource() }
            val dragging by interaction.collectIsDraggedAsState()
            val label = stringResource(R.string.pane_resize)
            Box(
                Modifier
                    .width(L.paneHandleWidth)
                    .fillMaxHeight()
                    .semantics { contentDescription = label }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        interactionSource = interaction,
                        state = rememberDraggableState { d -> scope.launch { listPx.snapTo(clampList(listPx.value + d)) } },
                        onDragStopped = { velocity ->
                            // 近い方（360 か半分）へ吸い付く。はじいた向きがあればその向きの方へ
                            val anchors = listOf(with(density) { L.listPaneWidth.toPx() }, (totalPx - handlePx) / 2f).map(::clampList)
                            val target = when {
                                velocity > 1000f -> anchors.max()
                                velocity < -1000f -> anchors.min()
                                else -> anchors.minBy { abs(it - listPx.value) }
                            }
                            listPx.animateTo(target, MawaruMotion.spatial())
                            listDp = with(density) { target.toDp().value }
                            haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // つまみ：縦長の小さなピル（引いている間は太く濃く）
                Box(
                    Modifier
                        .size(if (dragging) 8.dp else 4.dp, 48.dp)
                        .background(if (dragging) Mw.colors.ink else Mw.colors.inkFaint, CircleShape),
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
        }
    }
}

/**
 * テーブルトップ（折れ目が横、半開き）の形（spec 8）：上半分は「見るもの」、下半分は「触るもの」。
 * 折れ目の位置で上下に分け、折れ目の上には何も置かない。テーブルトップでないときは [touch] だけを出す
 * （ふだんの画面は触るもの＝一覧のまま。見るものは一覧の中の見本が兼ねる）。
 */
@Composable
fun MawaruTabletop(
    look: @Composable () -> Unit,
    touch: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hinge = LocalMawaruWindow.current.tabletop
    if (hinge == null) {
        Box(modifier.fillMaxSize()) { touch() }
        return
    }
    val density = LocalDensity.current
    var originY by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(0f) }
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                originY = it.positionInWindow().y
                heightPx = it.size.height.toFloat()
            },
    ) {
        val topPx = (with(density) { hinge.bounds.top.toPx() } - originY).coerceIn(0f, heightPx)
        val gapPx = with(density) { (hinge.bounds.bottom - hinge.bounds.top).toPx() }
        Box(Modifier.fillMaxWidth().height(with(density) { topPx.toDp() })) { look() }
        Box(Modifier.fillMaxWidth().height(with(density) { gapPx.toDp() }))
        Box(Modifier.fillMaxWidth().weight(1f)) { touch() }
    }
}
