package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.max
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.theme.MawaruShadow
import works.mawaru.uikit.theme.mawaruShadow

/** アイコンを置く側。ふつうは iOS と同じく文字の右（[End]）。Android らしく左に置きたいアプリは [Start] */
enum class MenuIconPosition { Start, End }

/** メニューの1項目。アイコンはふつう文字の右に置く（[MenuIconPosition]） */
data class MenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    /** true のとき、この項目の前に隙間（まとまりの境目）を入れる */
    val startsGroup: Boolean = false,
)

/**
 * 「押したまま滑らせて選ぶ」ための、メニューと呼び出し元のあいだの連絡帳。
 * 呼び出し元のボタン（[slideToSelect]）が指の位置を見て、メニューの行（画面上の位置）と照らし合わせる。
 */
@Stable
class MenuSlide internal constructor() {
    internal var highlighted by mutableIntStateOf(-1)
    internal val rows = mutableMapOf<Int, LayoutCoordinates>()
    internal var select: (Int) -> Unit = {}
    /** [MawaruMenuPanel] の footer に置いた行（[menuFooterRow]）が選ばれたときの処理。番号は [FOOTER_BASE] から */
    internal val footerPicks = mutableMapOf<Int, () -> Unit>()

    internal fun rowAt(screen: androidx.compose.ui.geometry.Offset): Int =
        rows.entries.firstOrNull { (_, c) ->
            c.isAttached && Rect(c.positionOnScreen(), c.size.toSize()).contains(screen)
        }?.key ?: -1

    /**
     * メニューの外で始まった指の動きを、メニューのなぞりにつなぐ（例：吹き出しを長押しした指を離さずにメニューへ滑らせる）。
     * 指の位置を画面の座標で渡すと、その下の行が明るくなる。null は「どの行の上でもない」。
     * 明るい行が別の行に移ったら true（呼び出し側で SegmentFrequentTick を鳴らす目安）
     */
    fun scrubTo(screen: androidx.compose.ui.geometry.Offset?): Boolean {
        val hit = screen?.let(::rowAt) ?: -1
        if (hit == highlighted) return false
        highlighted = hit
        return hit >= 0
    }

    /** [scrubTo] でなぞっていた指を離した。行の上なら、その行を選んで true。行の外なら何もしない */
    fun scrubRelease(): Boolean {
        val picked = highlighted
        highlighted = -1
        if (picked < 0) return false
        select(picked)
        return true
    }
}

@Composable
fun rememberMenuSlide(): MenuSlide = remember { MenuSlide() }

/** 押している・なぞっている行の明るさ。削除など赤い行は、グレーの代わりに薄い赤 */
@Composable
internal fun menuHighlight(destructive: Boolean): Color =
    if (destructive) Mw.colors.danger.copy(alpha = 0.12f) else Mw.colors.fill

/** footer の行の番号の始まり（項目の番号とぶつからないように大きく） */
private const val FOOTER_BASE = 10_000

/** いま描いているメニューの面。footer の行がなぞりに加わるときに使う */
private val LocalMenuSlide = androidx.compose.runtime.staticCompositionLocalOf<MenuSlide?> { null }

/**
 * [MawaruMenuPanel] の footer に置く自由な行を、ふつうの項目と同じ「なぞって選ぶ」に加える。
 * 指が乗ると項目と同じ明るさ（[destructive] なら薄い赤）になり、離すと [onPick]。[n] は footer の中の順番（0 から）。
 * 触れ方は面が受け持つので、この行には clickable を付けない（読み上げ用の onClick は使う側で付ける）。面の外ではふつうのボタン
 */
@Composable
fun Modifier.menuFooterRow(n: Int = 0, destructive: Boolean = false, onPick: () -> Unit): Modifier {
    val pick by rememberUpdatedState(onPick)
    // メニューの面の外に置かれたとき（単独の行）は、ふつうのボタンとして押せるように
    val slide = LocalMenuSlide.current ?: return this.clickable(role = Role.Button) { pick() }
    val index = FOOTER_BASE + n
    DisposableEffect(slide, index) {
        slide.footerPicks[index] = { pick() }
        onDispose { slide.rows.remove(index); slide.footerPicks.remove(index) }
    }
    return this
        .onGloballyPositioned { slide.rows[index] = it }
        .clip(RoundedCornerShape(MawaruTokens.Radius.menuItem))
        .background(if (slide.highlighted == index) menuHighlight(destructive) else Mw.colors.raised.copy(alpha = 0f))
}

/**
 * 呼び出し元に付ける：押したまま少し待つ（または [openOnMove] なら指を動かす）とメニューが開き、
 * そのまま指を滑らせると下の項目が明るくなり、離した項目が選ばれる（iOS のメニューと同じ操作）。
 * ふつうのタップはそのまま呼び出し元の onClick に渡すので、タップで開いてタップで選ぶこともできる。
 *
 * - [openOnMove]：上部バーのボタンのように、押してすぐ滑らせても開く。リストの行は縦スクロールとぶつかるので false（長押しだけ）
 * - 触覚：長押しで開いた瞬間に LongPress、項目をまたぐたびに SegmentFrequentTick（iOS の選択の手応えに相当）
 */
@Composable
fun Modifier.slideToSelect(slide: MenuSlide, openOnMove: Boolean, onOpen: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val open by rememberUpdatedState(onOpen)
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { holder[0] = it }
        .pointerInput(slide, openOnMove) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                // 1) 長押し（または動かす）まで待つ。指を離したらふつうのタップとして何もしない
                val started = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val c = e.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                        if (!c.pressed || c.isConsumed) return@withTimeoutOrNull false
                        if ((c.position - down.position).getDistance() > slop) {
                            return@withTimeoutOrNull openOnMove
                        }
                    }
                    false
                } ?: true // 時間切れ＝長押し
                if (!started) return@awaitEachGesture

                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                open()
                // 2) 開いたあとは指を追いかける。ここから先の動きは呼び出し元のタップ扱いにしない
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val c = e.changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    val origin = holder[0]?.takeIf { it.isAttached }?.positionOnScreen() ?: break
                    val hit = slide.rowAt(origin + c.position)
                    if (hit != slide.highlighted) {
                        if (hit >= 0) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        slide.highlighted = hit
                    }
                    if (!c.pressed) {
                        val picked = slide.highlighted
                        slide.highlighted = -1
                        // 項目の上で離したら選ぶ。何もない所で離したら、メニューは開いたまま（タップで選べる）
                        if (picked >= 0) slide.select(picked)
                        break
                    }
                }
                slide.highlighted = -1
            }
        }
}

/**
 * メニュー：押した場所から出る。3〜7項目。背景は沈めない。
 * 幅・余白は iOS に合わせる（幅 250、行 48、まとまりの間に隙間）。アイコンは文字の右。
 * 器は Popup（外タップ・戻るで閉じる）。ボタンに重ねて角から出す（iOS 26）。出入りの動きは標準の DropdownMenu と同じ形。
 */
@Composable
fun MawaruMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<MenuItem>,
    onSelect: (Int) -> Unit,
    slide: MenuSlide = rememberMenuSlide(),
    /** true でまとまりの境目に細い区切り線を引く（iOS のメニューの区切り線）。false なら隙間だけで分ける */
    dividers: Boolean = false,
    /** アイコンを置く側 */
    iconPosition: MenuIconPosition = MenuIconPosition.End,
    /** true で幅をいちばん長い項目に合わせる（[MawaruTokens.Layout.menuMinWidth]〜[MawaruTokens.Layout.menuWidth]）。false なら 250 固定 */
    fitWidth: Boolean = false,
    /** 文字の太さ。null ならキットの本文の太さ。太いアイコンを使うアプリが文字をそろえるとき用 */
    labelWeight: FontWeight? = null,
    /** アイコンの置き場の大きさ */
    iconSize: Dp = 20.dp,
    /** [fitWidth] のときの幅の下限・上限（[MawaruMenuPanel] と同じ） */
    minWidth: Dp = MawaruTokens.Layout.menuMinWidth,
    maxWidth: Dp = MawaruTokens.Layout.menuWidth,
    endRoom: Dp = 0.dp,
) {
    require(items.size in 3..7) { "メニューは3〜7項目" }
    val pick by rememberUpdatedState(onSelect)

    // 影：iOS のメニューのように、大きく薄くぼけた影。ぼけが切れないよう、まわりに透明な余白 [ShadowRoom] を取る。
    // 出す位置：iOS 26 と同じく、ボタンに重ねてボタンの角から出す（ボタンの上端・画面の中央に近い側の端にそろえる）。
    // 標準の DropdownMenu は「ボタンの下」にしか置けないので、器は Popup（外タップ・戻るで閉じる）にして、
    // 出入りは標準の DropdownMenu と同じ「その角から少し縮んだ所＋透明」からの拡大で描く
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    if (!visible.currentState && !visible.targetState) return

    val density = LocalDensity.current
    var origin by remember { mutableStateOf(TransformOrigin(0f, 0f)) }
    // 折れ目（半開き・隠れる折れ目）にかかるなら、押したボタンの側へずらす（spec 8）
    val hinge = LocalMawaruWindow.current.avoid
    val position = remember(density, hinge) {
        OverlapPosition(
            room = with(density) { ShadowRoom.roundToPx() },
            margin = with(density) { MawaruTokens.Space.s.roundToPx() },
            onOrigin = { origin = it },
            hinge = hinge?.let { h ->
                with(density) { IntRect(h.bounds.left.roundToPx(), h.bounds.top.roundToPx(), h.bounds.right.roundToPx(), h.bounds.bottom.roundToPx()) }
            },
            hingeVertical = hinge?.vertical == true,
        )
    }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(MawaruMotion.effects()) + scaleIn(MawaruMotion.spatial(), initialScale = 0.8f, transformOrigin = origin),
            exit = fadeOut(MawaruMotion.effectsFast()) + scaleOut(MawaruMotion.spatialFast(), targetScale = 0.8f, transformOrigin = origin),
        ) {
        Box(
            Modifier
                // 余白（影の場所）を押したら閉じる。見た目は外側を押したのと同じ
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .padding(ShadowRoom),
        ) {
        MawaruMenuPanel(items = items, onSelect = { i -> pick(i) }, slide = slide, dividers = dividers, iconPosition = iconPosition, fitWidth = fitWidth, labelWeight = labelWeight, iconSize = iconSize, minWidth = minWidth, maxWidth = maxWidth, endRoom = endRoom)
        }
        }
    }
}

/**
 * ボタンに重ねて出す位置決め：見える面（余白 [room] の内側）の上端をボタンの上端に、
 * 横はボタンの端（画面の中央に近い側）にそろえる。下に収まらなければ、下端をボタンの下端にそろえて上へ出す。
 * 画面の端からは [margin] 空ける。広がり始める点（ボタンの角）を [onOrigin] で知らせる
 */
private class OverlapPosition(
    val room: Int,
    val margin: Int,
    val onOrigin: (TransformOrigin) -> Unit,
    /** 避ける折れ目（窓の中の位置、px）。null なら折れ目なし */
    val hinge: IntRect? = null,
    val hingeVertical: Boolean = false,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val face = IntSize(popupContentSize.width - 2 * room, popupContentSize.height - 2 * room)
        val p = menuPlacement(anchorBounds, IntRect(0, 0, windowSize.width, windowSize.height), face, margin, hinge, hingeVertical)
        val px = p.pivot.x + room
        val py = p.pivot.y + room
        onOrigin(
            TransformOrigin(
                (px / popupContentSize.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                (py / popupContentSize.height.coerceAtLeast(1)).coerceIn(0f, 1f),
            ),
        )
        return IntOffset(p.offset.x - room, p.offset.y - room)
    }
}

/** [menuPlacement] の答え。[offset] は見える面の左上、[pivot] は面の中で広がり始める点（ボタンの角） */
data class MenuPlacement(val offset: IntOffset, val pivot: androidx.compose.ui.geometry.Offset) {
    /** 面の大きさ [size] に対する広がり始めの点（graphicsLayer の transformOrigin 用） */
    fun origin(size: IntSize): TransformOrigin = TransformOrigin(
        (pivot.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
        (pivot.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
    )
}

/**
 * メニューの置き場所（[MawaruMenu] と同じ決まり）。Popup を使わず自前の重なりにメニューを描くアプリも、これで同じ位置に出せる。
 * 見える面の上端をボタン [anchor] の上端に、横はボタンの端（画面の中央に近い側）にそろえる（iOS 26：ボタンに重ねて角から出す）。
 * 下に収まらなければ、下端をボタンの下端にそろえて上へ出す。置ける範囲 [bounds]（窓、またはシステムバーを除いた範囲）の端から [margin] 空ける。
 * 折れ目 [hinge] にかかるときは、ボタンのある側に寄せる。[face] は影の余白を含まない、見える面の大きさ
 */
fun menuPlacement(
    anchor: IntRect,
    bounds: IntRect,
    face: IntSize,
    margin: Int,
    hinge: IntRect? = null,
    hingeVertical: Boolean = false,
): MenuPlacement {
    val w = face.width
    val h = face.height
    val alignRight = anchor.center.x > bounds.center.x
    var x = (if (alignRight) anchor.right - w else anchor.left)
        .coerceIn(bounds.left + margin, max(bounds.left + margin, bounds.right - margin - w))
    val growUp = anchor.top + h > bounds.bottom - margin
    var y = (if (growUp) anchor.bottom - h else anchor.top)
        .coerceIn(bounds.top + margin, max(bounds.top + margin, bounds.bottom - margin - h))
    // 折れ目にかかるときは、ボタンのある側の内側に収める
    if (hinge != null) {
        if (hingeVertical && x < hinge.right && x + w > hinge.left) {
            x = if (anchor.center.x < hinge.left) max(bounds.left + margin, hinge.left - margin - w) else hinge.right + margin
        }
        if (!hingeVertical && y < hinge.bottom && y + h > hinge.top) {
            y = if (anchor.center.y < hinge.top) max(bounds.top + margin, hinge.top - margin - h) else hinge.bottom + margin
        }
    }
    val px = ((if (alignRight) anchor.right else anchor.left) - x).toFloat()
    val py = ((if (growUp) anchor.bottom else anchor.top) - y).toFloat()
    return MenuPlacement(IntOffset(x, y), androidx.compose.ui.geometry.Offset(px, py))
}

/** 影のぼけを切らないために、見える面のまわりに取る透明な余白 */
private val ShadowRoom = 32.dp

/** 見える面の上下の余白（Material 3 の DropdownMenu と同じ 8） */
private val MenuVerticalPadding = 8.dp

/**
 * 開いたメニューの上での「スクラブ」（iOS と同じ）：触れた項目がすぐ明るくなり、
 * 指を離さず滑らせると下の項目へ明るさが移り（またぐたびに軽い手応え）、離した項目が選ばれる。
 * 項目の外で離したら何も選ばない。タップもこの流れの一部（触れて離す）。
 */
@Composable
private fun Modifier.menuScrub(slide: MenuSlide): Modifier {
    val haptics = LocalHapticFeedback.current
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { holder[0] = it }
        .pointerInput(slide) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                fun hitOf(p: androidx.compose.ui.geometry.Offset): Int {
                    val origin = holder[0]?.takeIf { it.isAttached }?.positionOnScreen() ?: return -1
                    return slide.rowAt(origin + p)
                }
                down.consume()
                slide.highlighted = hitOf(down.position)
                while (true) {
                    val e = awaitPointerEvent()
                    val c = e.changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    val hit = hitOf(c.position)
                    if (hit != slide.highlighted) {
                        if (hit >= 0) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        slide.highlighted = hit
                    }
                    if (!c.pressed) {
                        val picked = slide.highlighted
                        slide.highlighted = -1
                        if (picked >= 0) slide.select(picked)
                        break
                    }
                }
                slide.highlighted = -1
            }
        }
}

@Composable
private fun MenuRow(
    item: MenuItem,
    iconPosition: MenuIconPosition,
    labelWeight: FontWeight?,
    iconSize: Dp,
    endRoom: Dp,
    highlighted: Boolean,
    onClick: () -> Unit,
    register: (LayoutCoordinates?) -> Unit,
) {
    val color = if (item.destructive) Mw.colors.danger else Mw.colors.ink
    DisposableEffect(Unit) { onDispose { register(null) } }
    // 押した時の明るさは、上下の余白に合わせて左右にも 8 空けた角丸の札（iOS 26 と同じ）。
    // 角丸はメニューと同心円（24 − 8 = 16）。触れ方は親の menuScrub が受け持つので、ここは読み上げ用のクリックだけ持つ
    Row(
        Modifier
            .padding(horizontal = MawaruTokens.Space.s)
            .fillMaxWidth()
            .onGloballyPositioned { register(it) }
            .clip(RoundedCornerShape(MawaruTokens.Radius.menuItem))
            .background(if (highlighted) menuHighlight(item.destructive) else Mw.colors.raised.copy(alpha = 0f))
            .semantics { role = Role.Button; onClick(label = item.label) { onClick(); true } }
            .heightIn(min = MawaruTokens.Layout.menuItemHeight)
            .padding(horizontal = MawaruTokens.Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // アイコンが左のときは、アイコンと文字の間を 16（行の左右の余白と同じ）
        if (item.icon != null && iconPosition == MenuIconPosition.Start) {
            Icon(item.icon, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(MawaruTokens.Space.m))
        }
        Text(
            item.label,
            style = MaterialTheme.typography.bodyLarge.action.let { if (labelWeight != null) it.copy(fontWeight = labelWeight) else it },
            color = color,
            modifier = Modifier.weight(1f).padding(end = endRoom),
        )
        if (item.icon != null && iconPosition == MenuIconPosition.End) {
            Spacer(Modifier.width(MawaruTokens.Space.m - MawaruTokens.Space.xs))
            Icon(item.icon, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
        }
    }
}

/**
 * メニューの見える面だけ（影・角丸・行）。[MawaruMenu] の中身と同じもの。
 * ふつうは [MawaruMenu] を使う。長押しした物を持ち上げて下に出すなど、出す位置を使う側で決めたいときだけ、これを直接置く。
 * [footer] は最後の行のあとに置く自由な行（例：2回押して消す削除）。行の左右の余白は使う側でそろえる
 */
@Composable
fun MawaruMenuPanel(
    items: List<MenuItem>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    slide: MenuSlide = rememberMenuSlide(),
    dividers: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
    iconPosition: MenuIconPosition = MenuIconPosition.End,
    /** true で幅をいちばん長い項目に合わせる（最小 [MawaruTokens.Layout.menuMinWidth]、最大 [MawaruTokens.Layout.menuWidth]） */
    fitWidth: Boolean = false,
    /** 文字の太さ。null ならキットの本文の太さ */
    labelWeight: FontWeight? = null,
    /** アイコンの置き場の大きさ。ふつうは 20。字形が枠いっぱいのアイコンを大きく見せたいアプリ用 */
    iconSize: Dp = 20.dp,
    /** [fitWidth] のときの幅の下限。iOS と同じゆとりを残したいアプリは 250（[MawaruTokens.Layout.menuWidth]） */
    minWidth: Dp = MawaruTokens.Layout.menuMinWidth,
    /** [fitWidth] のときの幅の上限。長い項目を折り返さずに広げたいアプリは大きくする */
    maxWidth: Dp = MawaruTokens.Layout.menuWidth,
    /** [fitWidth] のとき、いちばん長い項目の文字のうしろに足すゆとり。幅を項目に合わせても詰まって見えないように */
    endRoom: Dp = 0.dp,
) {
    val select by rememberUpdatedState(onSelect)
    SideEffect { slide.select = { i -> if (i >= FOOTER_BASE) slide.footerPicks[i]?.invoke() else select(i) } }
    val shape = RoundedCornerShape(MawaruTokens.Radius.menu)
    Column(
        modifier
            .then(
                if (fitWidth) {
                    Modifier
                        .widthIn(min = minWidth, max = maxOf(minWidth, maxWidth))
                        .width(IntrinsicSize.Max)
                } else {
                    Modifier.width(MawaruTokens.Layout.menuWidth)
                },
            )
            .mawaruShadow(MawaruShadow.Overlay, shape)
            .clip(shape)
            .background(Mw.colors.raised)
            .padding(vertical = MenuVerticalPadding)
            .menuScrub(slide),
    ) {
        items.forEachIndexed { i, item ->
            if (item.startsGroup && i > 0) {
                if (dividers) {
                    // まとまりの境目に細い区切り線（iOS と同じ：上下に 8 ずつ隙間、左右は行の文字にそろえて内側から）
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s)
                            .height(0.5.dp)
                            .background(Mw.colors.ink.copy(alpha = 0.12f)),
                    )
                } else {
                    // 隙間だけで分ける
                    Spacer(Modifier.fillMaxWidth().height(MawaruTokens.Layout.menuGroupGap))
                }
            }
            MenuRow(item, iconPosition, labelWeight, iconSize, if (fitWidth) endRoom else 0.dp, highlighted = slide.highlighted == i, onClick = { select(i) }, register = { c ->
                if (c == null) slide.rows.remove(i) else slide.rows[i] = c
            })
        }
        if (footer != null) androidx.compose.runtime.CompositionLocalProvider(LocalMenuSlide provides slide) { footer() }
    }
}
