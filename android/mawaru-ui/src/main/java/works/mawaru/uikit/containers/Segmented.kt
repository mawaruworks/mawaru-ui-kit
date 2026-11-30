package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 切り替えタブ（segmented control）。同じ画面の中身を 2〜5 通りに切り替える。
 * iOS 26 と Material 3 を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   見た目 … iOS：灰色の溝（fill）の中で、選んだところにカード色の札（thumb）が乗る。枠線と ✓ はなし。高さは M3 の 40（溝の内側 3）
 *   動き   … 札はキットのバネ（spatial default）ですべる。指でなぞって移せて（iOS）、区切りをまたぐたびに軽い触覚
 *            （SegmentFrequentTick。メニューやタブのなぞりと同じ）。離したところで決まる
 *   押した反応 … Android 標準の波紋を、札の形（カプセル）に切り抜いて出す。普通のタップでは触覚なし
 */
@Composable
fun MawaruSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Mw.colors
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val n = options.size
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selected)
    // なぞっている間だけ使う「仮に選んでいるところ」
    var dragging by remember { mutableStateOf<Int?>(null) }
    val shown = dragging ?: selected

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(MawaruTokens.Layout.segmentedHeight)
            .clip(CircleShape)
            .background(c.fill)
            .padding(MawaruTokens.Layout.segmentedInset),
    ) {
        val segment = maxWidth / n
        val x by animateDpAsState(
            targetValue = segment * shown,
            animationSpec = MawaruMotion.spatial(),
            label = "segmentThumb",
        )
        // 札
        Box(
            Modifier
                .offset(x = x)
                .width(segment)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.thumb),
        )
        Row(
            Modifier
                .fillMaxSize()
                .selectableGroup()
                .pointerInput(n) {
                    val w = size.width.toFloat()
                    fun indexAt(px: Float): Int {
                        val i = ((px / w) * n).toInt().coerceIn(0, n - 1)
                        return if (rtl) n - 1 - i else i
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { o ->
                            val i = indexAt(o.x)
                            if (i != currentSelected) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            dragging = i
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val i = indexAt(change.position.x)
                            if (i != dragging) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                dragging = i
                            }
                        },
                        onDragEnd = {
                            dragging?.let { if (it != currentSelected) currentOnSelect(it) }
                            dragging = null
                        },
                        onDragCancel = { dragging = null },
                    )
                },
        ) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(
                            selected = i == selected,
                            onClick = { if (i != selected) onSelect(i) },
                            role = Role.RadioButton,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge.action,
                        color = if (i == shown) c.ink else c.inkSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = MawaruTokens.Space.s),
                    )
                }
            }
        }
    }
}
