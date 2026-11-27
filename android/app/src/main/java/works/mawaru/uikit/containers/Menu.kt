package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/** メニューの1項目。アイコンは iOS と同じく文字の右に置く */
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

    internal fun rowAt(screen: androidx.compose.ui.geometry.Offset): Int =
        rows.entries.firstOrNull { (_, c) ->
            c.isAttached && Rect(c.positionOnScreen(), c.size.toSize()).contains(screen)
        }?.key ?: -1
}

@Composable
fun rememberMenuSlide(): MenuSlide = remember { MenuSlide() }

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
 * 器（位置決め・出入りの動き・外タップで閉じる・読み上げ）は Material 標準の DropdownMenu のまま。
 */
@Composable
fun MawaruMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<MenuItem>,
    onSelect: (Int) -> Unit,
    slide: MenuSlide = rememberMenuSlide(),
    /** true で細い枠線を付ける（初期は付けない。背景と面の色が近い画面で境目をはっきりさせたいとき用） */
    border: Boolean = false,
) {
    require(items.size in 3..7) { "メニューは3〜7項目" }
    val pick by rememberUpdatedState(onSelect)
    SideEffect { slide.select = { i -> pick(i) } }

    // 影：iOS のメニューのように、大きく薄くぼけた影（標準の高さの影は小さく濃いので使わない）。
    // ぼけが切れないよう、器（標準の DropdownMenu の面）は透明にして、まわりに余白 [ShadowRoom] を取り、
    // その内側に見える面を描く。余白のぶん位置をずらして、見える面がボタンの端にそろうようにする
    val shape = RoundedCornerShape(MawaruTokens.Radius.menu)
    val dark = Mw.colors.raised.luminance() < 0.5f
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        // 見える面は、器の上下の余白 8 と Box の余白（32 − 8）の内側にあるので、どちらも 32 ずらす
        offset = DpOffset(-ShadowRoom, MawaruTokens.Space.xs - ShadowRoom),
        shape = RectangleShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            Modifier
                // 余白（影の場所）を押したら閉じる。見た目は外側を押したのと同じ
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .padding(horizontal = ShadowRoom, vertical = ShadowRoom - MenuVerticalPadding),
        ) {
        Column(
            Modifier
                .width(MawaruTokens.Layout.menuWidth)
                .dropShadow(
                    shape,
                    Shadow(
                        radius = 24.dp,
                        color = Color.Black,
                        offset = DpOffset(0.dp, 6.dp),
                        alpha = if (dark) 0.45f else 0.12f,
                    ),
                )
                .clip(shape)
                .background(Mw.colors.raised)
                .then(if (border) Modifier.border(1.dp, Mw.colors.fill, shape) else Modifier)
                .padding(vertical = MenuVerticalPadding)
                .menuScrub(slide),
        ) {
            items.forEachIndexed { i, item ->
                if (item.startsGroup && i > 0) {
                    // まとまりの境目：色の帯や線は引かず、隙間だけで分ける（iOS 26 のメニューも太い帯はない）
                    Spacer(Modifier.fillMaxWidth().height(MawaruTokens.Layout.menuGroupGap))
                }
                MenuRow(item, highlighted = slide.highlighted == i, onClick = { pick(i) }, register = { c ->
                    if (c == null) slide.rows.remove(i) else slide.rows[i] = c
                })
            }
        }
        }
    }
}

/** 影のぼけを切らないために、見える面のまわりに取る透明な余白 */
private val ShadowRoom = 32.dp

/** 標準の DropdownMenu が中身の上下に入れる余白（Material 3 の値）。見える面の上下の余白も同じにする */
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
            .background(if (highlighted) Mw.colors.fill else Mw.colors.raised.copy(alpha = 0f))
            .semantics { role = Role.Button; onClick(label = item.label) { onClick(); true } }
            .heightIn(min = MawaruTokens.Layout.menuItemHeight)
            .padding(horizontal = MawaruTokens.Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
            Text(
                item.label,
                style = MaterialTheme.typography.bodyLarge,
                color = color,
                modifier = Modifier.weight(1f),
            )
            if (item.icon != null) {
                Icon(item.icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
    }
}
