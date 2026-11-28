package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.Arrangement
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

/** 段の番号（0〜steps+1）。段なしなら 0 のまま */
private fun stepIndex(v: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Int {
    val span = range.endInclusive - range.start
    return if (steps <= 0 || span == 0f) 0 else (((v - range.start) / span) * (steps + 1)).roundToInt()
}

/**
 * スライダー。steps は「両端のあいだの段の数」（M3 と同じ数え方。0 なら段なし）。
 * 途中の目盛りの点と、終点の点は描かない（Kinari の決め：段で止まる見た目と触覚で伝わる）。
 * 段があるときは段をまたぐたびに SegmentFrequentTick の軽い触覚（Pixel の音量・明るさの段と同じ手応え）。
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
) {
    val haptics = LocalHapticFeedback.current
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
) {
    val haptics = LocalHapticFeedback.current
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
