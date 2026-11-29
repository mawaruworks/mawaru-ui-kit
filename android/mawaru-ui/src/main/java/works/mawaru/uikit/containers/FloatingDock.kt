package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import kotlin.math.abs

/** 浮かぶドックの右に離して置く、いまの画面の主な操作（1つだけ） */
@Immutable
data class FloatingDockAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * 浮かぶドック（アイコンだけの、浮いたカプセルの下部ナビ）。
 * Kinari の録画（Pixel の Now Playing の履歴画面）を分析し、Material 3 Expressive の「Floating toolbar（FAB つき）」と
 * iOS 26 の浮かぶタブバー（右に離れた検索の丸）を見比べて決めた（spec/README.md の「5.1 浮かぶドック」）。
 *
 * 見た目（寸法は tokens.json の layout.floatingDock*）
 *   - 画面の下中央に浮かぶカプセル。高さ 64、左右の内側 8、タブ 1 つの幅 48（動画は約 46）。面は fill
 *   - 影はカプセルと操作ボタンで同じ、大きく薄い影（メニュー・FAB メニューと同じ値）。ドック全体を「浮いた1つのもの」に見せる
 *   - 選んでいるタブには直径 40 の丸い印（ink の塗り）。その上のアイコンは panel 色に反転。ほかのアイコンは inkSub
 *   - 名前は出さない。[action] を渡すと、カプセルの右に 8 空けて 56 の丸いボタン（card 色）
 * 動き
 *   - 指が触れると、そのタブに直径 40 の丸い波紋（Android 標準）。離すと印が新しいタブへ滑る（spatialFast のバネ。動画は約 170ms で減速）
 *   - アイコンの色は印の位置から決める（印が重なったぶんだけ反転する）ので、印より先に色だけ変わることはない
 *   - [action] が null になると、ボタンは縮みながら右へしぼんで消え、カプセルは中央へ寄り直す（出るときは逆）
 *   - 長押しで名前のヒント（[MawaruTooltip]。M3 標準の触覚つき）。タップでは触覚なし（M3 のナビゲーションバーと同じ）
 * 読み上げでは、各タブが「タブ」として名前つきで読まれる（selectable + Role.Tab）。
 *
 * 置き方：[MawaruFrame] の floatingDock に渡すと、中身の上に重ねて下中央（ナビゲーションバーの上 16）に浮かぶ。
 * 中身のいちばん下には [MawaruFloatingDockDefaults.contentBottom] だけ余白を足して、最後の行が隠れないようにする。
 */
@Composable
fun MawaruFloatingDock(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    action: FloatingDockAction? = null,
) {
    require(tabs.size in 2..5) { "浮かぶドックのタブは2〜5個" }
    val L = MawaruTokens.Layout
    val c = Mw.colors
    val item = L.floatingDockItem
    val dot = L.floatingDockIndicator
    // カプセルとボタンで共通の影（Kinari 2026-11-29：影はそろえる）
    val shadow = Shadow(radius = 24.dp, color = Color.Black, offset = DpOffset(0.dp, 6.dp), alpha = if (c.raised.luminance() < 0.5f) 0.45f else 0.12f)
    val indicatorX by animateDpAsState(
        targetValue = item * selected + (item - dot) / 2,
        animationSpec = MawaruMotion.spatialFast(),
        label = "floatingDockIndicator",
    )

    Row(
        modifier.height(L.floatingDockAction.coerceAtLeast(L.floatingDockHeight)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // カプセル
        Box(
            Modifier
                .height(L.floatingDockHeight)
                .dropShadow(CircleShape, shadow)
                .clip(CircleShape)
                .background(c.fill)
                .padding(horizontal = L.floatingDockPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            // 選んでいるタブの丸い印（タブの後ろに描く）
            Box(
                Modifier
                    .offset(x = indicatorX)
                    .size(dot)
                    .clip(CircleShape)
                    .background(c.ink),
            )
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, tab ->
                    // 印がこのタブにどれだけ重なっているか（0〜1）
                    val center = item * i + (item - dot) / 2
                    val overlap = (1f - abs((indicatorX - center) / item)).coerceIn(0f, 1f)
                    FloatingDockItem(
                        tab = tab,
                        selected = i == selected,
                        overlap = overlap,
                        size = item,
                        onClick = { if (i != selected) onSelect(i) },
                    )
                }
            }
        }
        // 右に離した操作ボタン。消えるときは幅ごと縮むので、カプセルは中央へ寄り直す
        AnimatedVisibility(
            visible = action != null,
            enter = expandHorizontally(MawaruMotion.spatial(), expandFrom = Alignment.Start, clip = false) +
                scaleIn(MawaruMotion.spatial(), initialScale = 0.6f) + fadeIn(MawaruMotion.effectsFast()),
            exit = shrinkHorizontally(MawaruMotion.spatialFast(), shrinkTowards = Alignment.Start, clip = false) +
                scaleOut(MawaruMotion.spatialFast(), targetScale = 0.6f) + fadeOut(MawaruMotion.effectsFast()),
            label = "floatingDockAction",
        ) {
            // 消えていく間も中身を描けるよう、最後に渡された action を覚えておく
            val last = remember { arrayOfNulls<FloatingDockAction>(1) }
            if (action != null) last[0] = action
            val a = last[0] ?: return@AnimatedVisibility
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(L.floatingDockGap))
                MawaruTooltip(a.label) {
                    FloatingActionButton(
                        onClick = a.onClick,
                        modifier = Modifier
                            .size(L.floatingDockAction)
                            .dropShadow(CircleShape, shadow)
                            .semantics { contentDescription = a.label },
                        shape = CircleShape,
                        containerColor = c.card,
                        contentColor = c.ink,
                        // 影はカプセルと同じ dropShadow で付けるので、FAB 自身の影は消す
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                    ) {
                        Icon(a.icon, contentDescription = null, modifier = Modifier.size(L.iconButtonIcon))
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingDockItem(
    tab: DockTab,
    selected: Boolean,
    overlap: Float,
    size: Dp,
    onClick: () -> Unit,
) {
    val c = Mw.colors
    val tint = lerp(c.inkSub, c.panel, overlap)
    val interaction = remember { MutableInteractionSource() }
    MawaruTooltip(tab.label) {
        Box(
            Modifier
                .size(size)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = interaction,
                    // 印と同じ直径 40 の丸い波紋
                    indication = ripple(bounded = false, radius = MawaruTokens.Layout.floatingDockIndicator / 2),
                )
                .semantics { contentDescription = tab.label },
            contentAlignment = Alignment.Center,
        ) {
            val content = tab.content
            if (content != null) {
                Box(Modifier.size(MawaruTokens.Layout.iconButtonIcon)) { content(selected) }
            } else {
                Icon(
                    if (selected) tab.selectedIcon else tab.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon),
                )
            }
        }
    }
}

object MawaruFloatingDockDefaults {
    /** 浮かぶドックの下に隠れないよう、中身のいちばん下に足す余白（ナビゲーションバーの分は別） */
    val contentBottom: Dp
        get() = MawaruTokens.Layout.floatingDockAction + MawaruTokens.Layout.floatingDockMargin * 2
}
