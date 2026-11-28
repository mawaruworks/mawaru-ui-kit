package works.mawaru.uikit.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.R
import works.mawaru.uikit.containers.MawaruTabletop
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * Motion タブ：動きの値（tokens の Spring・画面の切り替え）を、行をタップして試す。
 * 器そのものの見本は Containers タブにあるので、ここでは値と決まりだけを見せ、画面の切り替えは実物を開く。
 */
@Composable
fun MotionTab(onOpenPage: () -> Unit, onOpenSteps: () -> Unit, startAtEnd: Boolean = false) {
    // startAtEnd は色の検査（ContrastTest）で下の方を描くため
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEnd) 999 else 0)
    val S = MawaruTokens.Spring
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    // 端末の「アニメーションを削除」（アニメーションの速さ 0）。開いたときに読むだけ
    val animationsOff = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

    // テーブルトップ（半開き）では、上半分の舞台で最後に試した動きを大きく見せ、下半分の一覧で選ぶ（spec 8）
    var stageSpec by remember { mutableStateOf<FiniteAnimationSpec<Float>>(MawaruMotion.spatial()) }
    var stageRight by remember { mutableStateOf(false) }
    var stageName by remember { mutableStateOf("") }
    val play: (String, FiniteAnimationSpec<Float>, Boolean) -> Unit = { name, spec, right ->
        stageName = name
        stageSpec = spec
        stageRight = right
    }
    MawaruTabletop(look = { MotionStage(stageName, stageSpec, stageRight) }, touch = {
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
        item {
            Text(
                stringResource(R.string.motion_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = Mw.colors.inkSub,
                modifier = Modifier.padding(horizontal = MawaruTokens.Space.l + MawaruTokens.Space.xs, vertical = MawaruTokens.Space.s),
            )
        }

        // ---------- 速さ：位置の動き（spatial）の3段階 ----------
        item { SectionLabel(stringResource(R.string.motion_speed)) }
        val speeds = listOf(
            Triple(R.string.speed_fast, S.spatialFastStiffness, S.spatialFastDamping),
            Triple(R.string.speed_default, S.spatialDefaultStiffness, S.spatialDefaultDamping),
            Triple(R.string.speed_slow, S.spatialSlowStiffness, S.spatialSlowDamping),
        )
        speeds.forEachIndexed { i, (name, stiffness, damping) ->
            item {
                Gapped(i > 0) {
                    SlideDemo(
                        title = stringResource(name),
                        supporting = stringResource(R.string.spring_spec, stiffness.toInt(), damping.toString()),
                        spec = spring(damping, stiffness),
                        shape = groupShape(i, speeds.size),
                        onPlay = play,
                    )
                }
            }
        }

        // ---------- 動きの質：位置は弾む（spatial）、色と透明度は弾まない（effects） ----------
        item { SectionLabel(stringResource(R.string.motion_feel)) }
        item {
            SlideDemo(
                title = stringResource(R.string.feel_springy),
                supporting = stringResource(R.string.feel_springy_row),
                spec = MawaruMotion.spatial(),
                shape = groupShape(0, 2),
                onPlay = play,
            )
        }
        item { Gapped { FadeDemo(shape = groupShape(1, 2)) } }

        // ---------- 開くと閉じる：開くときは default、閉じるときは fast ----------
        item { SectionLabel(stringResource(R.string.motion_open_close)) }
        item { OpenCloseDemo() }

        // ---------- 画面と画面のあいだ：OS の動き（実物を開く） ----------
        item { SectionLabel(stringResource(R.string.motion_between)) }
        item { PlainRow(stringResource(R.string.entry_page), supporting = stringResource(R.string.next_page_row), trailing = { RowValue(null) }, shape = groupShape(0, 3), onClick = onOpenPage) }
        item { Gapped { PlainRow(stringResource(R.string.entry_steps), supporting = stringResource(R.string.steps_row), trailing = { RowValue(null) }, shape = groupShape(1, 3), onClick = onOpenSteps) } }
        item { Gapped { PlainRow(stringResource(R.string.switching_tabs), supporting = stringResource(R.string.switching_tabs_row), shape = groupShape(2, 3), onClick = {}) } }

        // ---------- 触れたとき：標準の波紋と、キットが使う触覚の種類 ----------
        item { SectionLabel(stringResource(R.string.motion_touch)) }
        val feels = listOf(
            Triple(R.string.haptic_confirm, R.string.haptic_confirm_row, HapticFeedbackType.Confirm),
            Triple(R.string.haptic_long_press, R.string.haptic_long_press_row, HapticFeedbackType.LongPress),
            Triple(R.string.haptic_scrub, R.string.haptic_scrub_row, HapticFeedbackType.GestureThresholdActivate),
            Triple(R.string.haptic_tab_tick, R.string.haptic_tab_tick_row, HapticFeedbackType.SegmentTick),
            Triple(R.string.haptic_fine_tick, R.string.haptic_fine_tick_row, HapticFeedbackType.SegmentFrequentTick),
        )
        val touchCount = feels.size + 1
        item { PlainRow(stringResource(R.string.ripple), supporting = stringResource(R.string.ripple_row), shape = groupShape(0, touchCount), onClick = {}) }
        feels.forEachIndexed { i, (name, use, type) ->
            item {
                Gapped {
                    PlainRow(stringResource(name), supporting = stringResource(use), shape = groupShape(i + 1, touchCount), onClick = { haptics.performHapticFeedback(type) })
                }
            }
        }
        item { SectionFooter(stringResource(R.string.haptics_footer)) }

        // ---------- 動きを減らす ----------
        item { SectionLabel(stringResource(R.string.motion_reduce)) }
        item {
            PlainRow(
                stringResource(if (animationsOff) R.string.reduce_on else R.string.reduce_off),
                supporting = stringResource(R.string.reduce_row),
                shape = groupShape(0, 1),
                onClick = {},
            )
        }
    }
    })
}

/** テーブルトップの上半分の舞台：最後に試した動きで、大きな丸が端から端へ動く */
@Composable
private fun MotionStage(name: String, spec: FiniteAnimationSpec<Float>, right: Boolean) {
    val at by animateFloatAsState(if (right) 1f else 0f, spec, label = "stage")
    Column(
        Modifier
            .fillMaxSize()
            .padding(MawaruTokens.Space.xl),
    ) {
        Text(name.ifEmpty { stringResource(R.string.motion_stage_hint) }, style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
        Box(Modifier.weight(1f))
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(CircleShape)
                .background(Mw.colors.fill),
        ) {
            val dot = 48.dp
            val travel = maxWidth - dot - 16.dp
            Box(
                Modifier
                    .padding(8.dp)
                    .offset(x = travel * at)
                    .size(dot)
                    .clip(CircleShape)
                    .background(Mw.colors.ink),
            )
        }
        Box(Modifier.weight(1f))
    }
}

/** 見本の行：上に名前と値、下に動く見本。行のどこをタップしても動く（標準の波紋） */
@Composable
private fun DemoCard(title: String, supporting: String, shape: Shape, onClick: () -> Unit, demo: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = MawaruTokens.Space.l)
            .clip(shape)
            .background(Mw.colors.card)
            .clickable(onClick = onClick)
            .heightIn(min = MawaruTokens.Layout.rowHeightTwoLine)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.m),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
        Text(supporting, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
        Box(Modifier.padding(top = MawaruTokens.Space.m)) { demo() }
    }
}

/** 溝の上の丸が、タップするたびに端から端へ動く */
@Composable
private fun SlideDemo(
    title: String,
    supporting: String,
    spec: FiniteAnimationSpec<Float>,
    shape: Shape,
    onPlay: (String, FiniteAnimationSpec<Float>, Boolean) -> Unit = { _, _, _ -> },
) {
    var right by remember { mutableStateOf(false) }
    val at by animateFloatAsState(if (right) 1f else 0f, spec, label = "slide")
    DemoCard(title, supporting, shape, onClick = { right = !right; onPlay(title, spec, right) }) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(CircleShape)
                .background(Mw.colors.fill),
        ) {
            val dot = 20.dp
            val travel = maxWidth - dot - 8.dp
            Box(
                Modifier
                    .padding(4.dp)
                    .offset(x = travel * at)
                    .size(dot)
                    .clip(CircleShape)
                    .background(Mw.colors.ink),
            )
        }
    }
}

/** 色と透明度：丸が薄くなったり濃くなったりする（effects、弾まない） */
@Composable
private fun FadeDemo(shape: Shape) {
    var on by remember { mutableStateOf(true) }
    val color by animateColorAsState(if (on) Mw.colors.ink else Mw.colors.fill, MawaruMotion.effects(), label = "fade")
    DemoCard(stringResource(R.string.feel_smooth), stringResource(R.string.feel_smooth_row), shape, onClick = { on = !on }) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** 開くときは default、閉じるときは fast（spec 6） */
@Composable
private fun OpenCloseDemo() {
    var open by remember { mutableStateOf(false) }
    val height by animateDpAsState(
        if (open) 96.dp else 0.dp,
        if (open) MawaruMotion.spatial() else MawaruMotion.spatialFast(),
        label = "openClose",
    )
    DemoCard(stringResource(R.string.open_close), stringResource(R.string.open_close_row), groupShape(0, 1), onClick = { open = !open }) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height.coerceAtLeast(0.dp)) // 弾んで 0 を下回っても高さはマイナスにしない
                .clip(RoundedCornerShape(MawaruTokens.Radius.menuItem))
                .background(Mw.colors.fill),
        )
    }
}
