package works.mawaru.uikit.containers

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.ui.R
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * 浮かぶボタン（FAB）。その画面でいちばん大事な操作（新しく作る など）を1つだけ、右下に浮かべる。
 * iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   置き方と動き … M3：右下に浮かべ、文字付きの横長（Extended）で出て、下へスクロールすると丸に縮み、上へ戻すと広がる。
 *                  押すと標準の波紋。影も M3 標準の高さ（浮いていることを見せるための例外）
 *   形と色      … iOS 26：ツールバーの丸いボタン（作成ボタン）と同じく正円・カプセル。角の丸い四角（M3）は使わない。
 *                  色は主ボタンと同じ文字色（ink）の塗りに panel 色のアイコンと文字
 *   大きさ      … M3 の 56（キットの丸いアイコンボタン 44 より一回り大きい）
 * 置く場所：ページの右下から 16（ナビゲーションバーの分は足す）。タブの画面ではドックのすぐ上の右。
 * expanded = false のときは丸だけになるので、読み上げ用に label をいつも説明に入れる。
 * open = true（メニューが開いている）のときは、アイコンが回りながら × に変わり、丸に縮む（[MawaruFabMenu]）。
 */
@Composable
fun MawaruFab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    open: Boolean = false,
) {
    val c = Mw.colors
    val turn by animateFloatAsState(if (open) 1f else 0f, MawaruMotion.spatial(), label = "fabTurn")
    val showLabel = expanded && !open
    ExtendedFloatingActionButton(
        text = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
        icon = {
            // 元のアイコンは回りながら消え、× が回りながら出る（M3 Expressive の FAB メニューと同じ向き）
            Box(Modifier.size(MawaruTokens.Layout.iconButtonIcon)) {
                Icon(
                    icon, contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = turn * 90f; alpha = 1f - turn },
                )
                Icon(
                    MawaruIcons.Close, contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = (turn - 1f) * 90f; alpha = turn },
                )
            }
        },
        onClick = onClick,
        expanded = showLabel,
        // 縮んで丸だけのときも、読み上げでは何のボタンか分かるように
        modifier = if (showLabel) modifier else modifier.semantics { contentDescription = label },
        shape = CircleShape,
        containerColor = c.ink,
        contentColor = c.panel,
        elevation = FloatingActionButtonDefaults.elevation(),
    )
}

/** FAB のメニューの1項目 */
data class FabAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** 1つずつずらす間（ミリ秒）。開くときは FAB に近い順、閉じるときは逆順で、より短く */
private const val StaggerOpenMs = 30L
private const val StaggerCloseMs = 15L

/**
 * FAB のメニュー：FAB を押すと × に変わり、上に操作がカプセルで並んで出る（2〜6個）。
 * iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   動き … M3 Expressive：操作は FAB に近い順に少しずつ遅れてバネで出る（下から伸びて、ふくらむ）。閉じるときは逆順で速く。
 *          iOS のように、FAB を押したまま上へ滑らせ、離した操作を選べる（メニューのなぞりと同じ触覚）
 *   見た目 … 静かに：操作はメニューと同じ面の色（raised）のカプセルに、メニューと同じ大きく薄い影。右端そろえ。
 *            後ろは薄く沈め、外をタップ・戻るで閉じる
 * 画面いっぱいに重ねて置く（Box の中の最後に）。FAB もこの中で右下に描く。
 */
@Composable
fun BoxScope.MawaruFabMenu(
    icon: ImageVector,
    label: String,
    actions: List<FabAction>,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    /** FAB だけを包むもの。アプリの色（テーマカラー）を FAB にだけ当てたいとき用。操作のカプセルには効かない */
    fabWrapper: @Composable (fab: @Composable () -> Unit) -> Unit = { it() },
) {
    require(actions.size in 2..6) { "FAB のメニューは2〜6項目" }
    val c = Mw.colors
    var open by remember { mutableStateOf(false) }
    val slide = rememberMenuSlide()
    val current by rememberUpdatedState(actions)
    SideEffect { slide.select = { i -> open = false; current.getOrNull(i)?.onClick?.invoke() } }

    // 項目ごとの出具合（0 = 隠れている、1 = 出ている）。actions の最後が FAB にいちばん近い
    val progress = remember(actions.size) { List(actions.size) { Animatable(0f) } }
    LaunchedEffect(open, progress) {
        val n = progress.size
        progress.forEachIndexed { i, a ->
            val order = if (open) n - 1 - i else i // 開く：近い順、閉じる：遠い順
            launch {
                delay(order * if (open) StaggerOpenMs else StaggerCloseMs)
                a.animateTo(if (open) 1f else 0f, if (open) MawaruMotion.spatial() else MawaruMotion.spatialFast())
            }
        }
    }
    val scrim by animateFloatAsState(if (open) 1f else 0f, if (open) MawaruMotion.effects() else MawaruMotion.effectsFast(), label = "fabScrim")
    val anyShown = open || progress.any { it.value > 0f }

    BackHandler(enabled = open) { open = false }

    // 後ろを薄く沈める。開いているときだけ触れて、外をタップで閉じる
    if (scrim > 0f) {
        Box(
            Modifier
                .matchParentSize()
                .background(c.scrim.copy(alpha = c.scrim.alpha * scrim))
                .then(
                    if (open) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = false }
                    else Modifier,
                ),
        )
    }

    val closeLabel = stringResource(R.string.close)
    Column(
        modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(MawaruTokens.Space.l),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
    ) {
        if (anyShown) {
            actions.forEachIndexed { i, a ->
                FabMenuItem(
                    a,
                    progress = progress[i].value,
                    highlighted = slide.highlighted == i,
                    onClick = { open = false; a.onClick() },
                    register = { co -> if (co == null) slide.rows.remove(i) else slide.rows[i] = co },
                )
            }
            Box(Modifier.height(MawaruTokens.Space.xs))
        }
        fabWrapper {
            MawaruFab(
                icon,
                if (open) closeLabel else label,
                onClick = { open = !open },
                expanded = expanded,
                open = open,
                modifier = Modifier.slideToSelect(slide, openOnMove = true) { open = true },
            )
        }
    }
}

@Composable
private fun FabMenuItem(
    action: FabAction,
    progress: Float,
    highlighted: Boolean,
    onClick: () -> Unit,
    register: (androidx.compose.ui.layout.LayoutCoordinates?) -> Unit,
) {
    val c = Mw.colors
    val dark = c.raised.luminance() < 0.5f
    DisposableEffect(Unit) { onDispose { register(null) } }
    Row(
        Modifier
            .onGloballyPositioned { register(it) }
            // 右下（FAB の側）から伸びてふくらむ。バネの行き過ぎで少し大きくなっても透明度は 1 で止める
            .graphicsLayer {
                val p = progress
                alpha = p.coerceIn(0f, 1f)
                scaleX = 0.6f + 0.4f * p
                scaleY = 0.6f + 0.4f * p
                translationY = (1f - p) * 24.dp.toPx()
                transformOrigin = TransformOrigin(1f, 1f)
            }
            .dropShadow(
                CircleShape,
                Shadow(radius = 24.dp, color = Color.Black, offset = DpOffset(0.dp, 6.dp), alpha = if (dark) 0.45f else 0.12f),
            )
            .clip(CircleShape)
            .background(if (highlighted) c.fill else c.raised)
            .clickable(role = Role.Button, onClick = onClick)
            .height(MawaruTokens.Layout.fabMenuItem)
            .padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m),
    ) {
        Icon(action.icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
        Text(action.label, style = MaterialTheme.typography.labelLarge, color = c.ink, maxLines = 1)
    }
}
