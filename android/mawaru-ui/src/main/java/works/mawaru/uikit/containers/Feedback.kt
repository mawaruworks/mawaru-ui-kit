package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * スライダー・読み込み表示・空の状態。iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   スライダー … 形と動きは M3 Expressive のまま（太い溝・縦長のつまみ・押すと細くなる。Pixel の明るさと同じ）。
 *                色だけ静かに：つまみと入っている側は文字色、残りは灰色の溝。目盛りと終点の点は描かない。
 *                段のあるものは段をまたぐたびに軽い触覚。範囲選択（つまみ2つ）も同じ決め
 *                ドラッグ中の吹き出し（label）… M3 Expressive の「値の表示（value indicator）」のふるまいのまま：
 *                つまみか溝に触れた瞬間につまみの真上に出て、指に合わせて動き、離すと消える（M3 の Label と同じ出方。
 *                ただし別ウィンドウにはせず、つまみと同じコマで動かす＝速く動かしても遅れない）。
 *                iOS には標準がないので、見た目はキットのヒント表示（ツールチップ）と同じ反転色のカプセル。
 *                中身は自由（数字・単位・アイコン・小さな見本など、Row に並べる）。影は付けない（反転色で十分浮く。ツールチップと同じ）
 *                つまみが端にあるときは、吹き出しは画面の端から 8dp（Space.s）はなれて止まる
 *   読み込み   … M3 の弧のくるくると横棒（波打つ版は使わない）。くるくるは補足の文字色、横棒は文字色と灰色の溝
 *   空の状態   … Android に標準がないので iOS の ContentUnavailableView の形：アイコン 48・太字の見出し・説明・副ボタン1つ。
 *                エラーも同じ形で、赤は使わない（削除ではないので）
 */

/** スライダーの色（つまみと入っている側は文字色、残りは灰色の溝）。点は描かないので点の色は透明 */
@Composable
private fun mawaruSliderColors(): SliderColors {
    val c = Mw.colors
    return SliderDefaults.colors(
        thumbColor = c.ink,
        activeTrackColor = c.ink,
        inactiveTrackColor = c.track,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = c.inkFaint,
        disabledActiveTrackColor = c.inkFaint,
        disabledInactiveTrackColor = c.fill,
        disabledActiveTickColor = Color.Transparent,
        disabledInactiveTickColor = Color.Transparent,
    )
}

/**
 * スライダーの吹き出しの器。反転色のカプセル、高さ 44 以上（M3 Expressive の value indicator と同じ高さ）。
 * 中の文字は labelLarge（数字は等幅にして、値が変わっても幅がぶれないように）。アイコンは 18 で置くと揃う。
 */
@Composable
private fun SliderLabelBubble(content: @Composable RowScope.() -> Unit) {
    val c = Mw.colors
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = MawaruTokens.Layout.sliderLabelMin, minHeight = MawaruTokens.Layout.sliderLabelMin)
            .background(c.inverse, CircleShape)
            .padding(horizontal = MawaruTokens.Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs, Alignment.CenterHorizontally),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides c.onInverse,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.merge(TextStyle(fontFeatureSettings = "tnum")),
        ) { content() }
    }
}

/** 押している・ドラッグしているあいだだけ true（M3 の Label が吹き出しを出す条件と同じ） */
@Composable
private fun rememberHeld(interactionSource: MutableInteractionSource): Boolean {
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        val active = mutableListOf<Interaction>()
        interactionSource.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> active.add(i)
                is PressInteraction.Release -> active.remove(i.press)
                is PressInteraction.Cancel -> active.remove(i.press)
                is DragInteraction.Start -> active.add(i)
                is DragInteraction.Stop -> active.remove(i.start)
                is DragInteraction.Cancel -> active.remove(i.start)
            }
            held = active.isNotEmpty()
        }
    }
    return held
}

/**
 * つまみ。label があれば、押している・ドラッグしているあいだだけ真上に吹き出しを出す。
 * 吹き出しはつまみと同じ画面の中に、つまみの子として置く（M3 の Label は別ウィンドウ＝Popup なので、
 * 速く動かすと位置の更新が1〜2コマ遅れて置いていかれた。2026-12-08 Kinari）。
 * つまみと同じコマで並べ直すので、どれだけ速く動かしてもぴったりついてくる。画面の端では内側に寄る（Label と同じ）。
 */
@Composable
private fun SliderThumb(
    interactionSource: MutableInteractionSource,
    colors: SliderColors,
    enabled: Boolean,
    value: () -> Float,
    label: (@Composable RowScope.(Float) -> Unit)?,
) {
    val density = LocalDensity.current
    // 画面の端の「戻る」ジェスチャーにつまみを取られないよう、つまみのまわり 48 幅だけを除外する。
    // Android の標準スライダー（SeekBar）が Android 10 から自動でやっているのと同じ（Compose の Slider はやらないので足す）
    val half = with(density) { (MawaruTokens.Layout.sliderGrab / 2).toPx() }
    val thumb = @Composable {
        SliderDefaults.Thumb(
            interactionSource = interactionSource,
            colors = colors,
            enabled = enabled,
            modifier = Modifier.systemGestureExclusion { c ->
                val cx = c.size.width / 2f
                Rect(cx - half, 0f, cx + half, c.size.height.toFloat())
            },
        )
    }
    if (label == null) {
        thumb()
        return
    }
    val held = rememberHeld(interactionSource)
    val gap = with(density) { MawaruTokens.Space.xs.roundToPx() }
    val edge = with(density) { MawaruTokens.Space.s.roundToPx() }
    // 出入りは M3 Expressive の速いばね（キットの Spring トークン＝MotionScheme の fast と同じ値）
    val spatial = spring<Float>(MawaruTokens.Spring.spatialFastDamping, MawaruTokens.Spring.spatialFastStiffness)
    val effects = spring<Float>(MawaruTokens.Spring.effectsFastDamping, MawaruTokens.Spring.effectsFastStiffness)
    Layout(
        content = {
            thumb()
            AnimatedVisibility(
                visible = held,
                enter = fadeIn(effects) + scaleIn(spatial, initialScale = 0.8f, transformOrigin = TransformOrigin(0.5f, 1f)),
                exit = fadeOut(effects) + scaleOut(spatial, targetScale = 0.8f, transformOrigin = TransformOrigin(0.5f, 1f)),
            ) {
                val v = value()
                SliderLabelBubble { label(v) }
            }
        },
    ) { measurables, constraints ->
        val t = measurables[0].measure(constraints)
        val b = measurables.getOrNull(1)?.measure(Constraints())
        layout(t.width, t.height) {
            t.place(0, 0)
            if (b != null) {
                value() // 値が変わるたびにこの並べ直しをやり直す（端での寄せを今の位置で計算するため）
                var x = (t.width - b.width) / 2
                val coords = coordinates
                if (coords != null) {
                    val left = coords.positionInWindow().x.roundToInt()
                    val root = coords.findRootCoordinates().size.width
                    val minX = edge - left
                    val maxX = root - edge - b.width - left
                    if (maxX >= minX) x = x.coerceIn(minX, maxX)
                }
                b.place(x, -gap - b.height, zIndex = 1f)
            }
        }
    }
}

/** 段の番号（0〜steps+1）。段なしなら 0 のまま */
private fun stepIndex(v: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Int {
    val span = range.endInclusive - range.start
    return if (steps <= 0 || span == 0f) 0 else (((v - range.start) / span) * (steps + 1)).roundToInt()
}

/**
 * スライダー。steps は「両端のあいだの段の数」（M3 と同じ数え方。0 なら段なし）。
 * 途中の目盛りの点と、終点の点は描かない（Kinari の決め：段で止まる見た目と触覚で伝わる）。
 * 段があるときは段をまたぐたびに SegmentFrequentTick の軽い触覚（Pixel の音量・明るさの段と同じ手応え）。
 * label を渡すと、触れているあいだだけつまみの上に吹き出しが出る。中身は自由（例：`{ v -> Text("${(v * 100).roundToInt()}%") }`、
 * アイコン＋数字、小さな見本など）。渡す値は今のつまみの位置（段があれば段に吸い付いた値）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawaruSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    label: (@Composable RowScope.(value: Float) -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    var lastStep by remember { mutableIntStateOf(stepIndex(value, valueRange, steps)) }
    val currentChange by rememberUpdatedState(onValueChange)
    val colors = mawaruSliderColors()
    Slider(
        value = value,
        onValueChange = { v ->
            if (steps > 0) {
                val s = stepIndex(v, valueRange, steps)
                if (s != lastStep) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    lastStep = s
                }
            }
            currentChange(v)
        },
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = { state -> SliderThumb(interactionSource, colors, enabled, { state.value }, label) },
        track = { state ->
            SliderDefaults.Track(
                sliderState = state,
                enabled = enabled,
                colors = colors,
                drawStopIndicator = null,
                drawTick = { _, _ -> },
            )
        },
    )
}

/**
 * 範囲選択のスライダー（つまみが2つ）。中身は M3 の RangeSlider で、見た目と触覚の決めは MawaruSlider と同じ：
 * 点は描かない、段があるときはどちらかのつまみが段をまたぐたびに軽い触覚。
 * label は触れているつまみの上にだけ出る（それぞれのつまみの値で呼ばれる）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawaruRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    label: (@Composable RowScope.(value: Float) -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val startSource = remember { MutableInteractionSource() }
    val endSource = remember { MutableInteractionSource() }
    var lastStart by remember { mutableIntStateOf(stepIndex(value.start, valueRange, steps)) }
    var lastEnd by remember { mutableIntStateOf(stepIndex(value.endInclusive, valueRange, steps)) }
    val currentChange by rememberUpdatedState(onValueChange)
    val colors = mawaruSliderColors()
    RangeSlider(
        value = value,
        onValueChange = { r ->
            if (steps > 0) {
                val s = stepIndex(r.start, valueRange, steps)
                val e = stepIndex(r.endInclusive, valueRange, steps)
                if (s != lastStart || e != lastEnd) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    lastStart = s
                    lastEnd = e
                }
            }
            currentChange(r)
        },
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        startInteractionSource = startSource,
        endInteractionSource = endSource,
        startThumb = { state -> SliderThumb(startSource, colors, enabled, { state.activeRangeStart }, label) },
        endThumb = { state -> SliderThumb(endSource, colors, enabled, { state.activeRangeEnd }, label) },
        track = { state ->
            SliderDefaults.Track(
                rangeSliderState = state,
                enabled = enabled,
                colors = colors,
                drawStopIndicator = null,
                drawTick = { _, _ -> },
            )
        },
    )
}

/** 終わりの分からない読み込み（くるくる）。大きさは 32、ボタンや行の中では small = true で 20 */
@Composable
fun MawaruSpinner(modifier: Modifier = Modifier, small: Boolean = false, color: Color = Mw.colors.inkSub) {
    val s: Dp = if (small) MawaruTokens.Layout.spinnerSmall else MawaruTokens.Layout.spinner
    CircularProgressIndicator(
        modifier = modifier.size(s),
        color = color,
        trackColor = Color.Transparent,
        strokeWidth = s / 10,
    )
}

/** 進み具合の横棒。progress が null なら終わりの分からない読み込み（流れる棒） */
@Composable
fun MawaruProgressBar(progress: (() -> Float)?, modifier: Modifier = Modifier) {
    val c = Mw.colors
    if (progress != null) {
        LinearProgressIndicator(
            progress = progress,
            modifier = modifier.fillMaxWidth(),
            color = c.ink,
            trackColor = c.track,
            drawStopIndicator = {},
        )
    } else {
        LinearProgressIndicator(modifier = modifier.fillMaxWidth(), color = c.ink, trackColor = c.track)
    }
}

/**
 * 空の状態・エラーの状態。真ん中にアイコン（線、48）、太字の見出し、説明、必要なら副ボタンを1つ。
 * 置く場所の広さに合わせて縦の余白をとる（カードの中なら modifier で余白を足す）。
 */
@Composable
fun MawaruEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = Mw.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = MawaruTokens.Space.xl, vertical = MawaruTokens.Space.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = c.inkSub, modifier = Modifier.size(MawaruTokens.Layout.emptyIcon))
        Spacer(Modifier.height(MawaruTokens.Space.l))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(MawaruTokens.Space.xs))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = c.inkSub, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(MawaruTokens.Space.l))
            MawaruButton(actionLabel, onClick = onAction, kind = ButtonKind.Secondary, size = ButtonSize.Small)
        }
    }
}
