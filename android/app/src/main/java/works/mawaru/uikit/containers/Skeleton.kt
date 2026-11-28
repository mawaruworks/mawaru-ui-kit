package works.mawaru.uikit.containers

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.R
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * 骨組み（スケルトン）：読み込み中に、本物と同じ大きさの灰色の帯と丸を置く。
 * 形は iOS の .redacted(reason: .placeholder)（角の丸い灰色の帯）。M3 には標準がない（spec/README.md の「5.5 基本部品」）。
 * 動きは光を流さず、ゆっくり明滅するだけ。端末の「アニメーションを削除」では止める。
 */

private const val PulseMillis = 900

/** 灰色（fill）の面をゆっくり明滅させる。字や写真の場所に、本物と同じ大きさで置く */
fun Modifier.skeleton(shape: Shape = RoundedCornerShape(MawaruTokens.Space.xs)): Modifier = composed {
    val context = LocalContext.current
    val still = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val alpha = if (still) {
        1f
    } else {
        val t = rememberInfiniteTransition(label = "skeleton")
        val a by t.animateFloat(1f, 0.45f, infiniteRepeatable(tween(PulseMillis), RepeatMode.Reverse), label = "skeletonAlpha")
        a
    }
    this
        .graphicsLayer { this.alpha = alpha }
        .clip(shape)
        .background(Mw.colors.fill)
}

/** 一覧の行の骨組み（左の丸と、見出し・補足の2本の帯）。読み上げでは「読み込み中」 */
@Composable
fun MawaruSkeletonRow(modifier: Modifier = Modifier, shape: Shape? = null, avatar: Boolean = true) {
    val loading = stringResource(R.string.loading_now)
    Row(
        modifier
            .fillMaxWidth()
            .then(if (shape != null) Modifier.clip(shape).background(Mw.colors.card) else Modifier)
            .heightIn(min = MawaruTokens.Layout.rowHeightTwoLine)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s + MawaruTokens.Space.xs)
            .clearAndSetSemantics { contentDescription = loading },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
    ) {
        if (avatar) Box(Modifier.size(MawaruTokens.Layout.avatar).skeleton(CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
            Box(Modifier.fillMaxWidth(0.55f).height(14.dp).skeleton())
            Box(Modifier.fillMaxWidth(0.8f).height(12.dp).skeleton())
        }
    }
}

/** 段落の骨組み：lines 本の帯。最後の行だけ短い */
@Composable
fun MawaruSkeletonText(lines: Int, modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.loading_now)
    Column(
        modifier.semantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s),
    ) {
        repeat(lines) { i ->
            Box(Modifier.fillMaxWidth(if (i == lines - 1) 0.6f else 1f).height(12.dp).skeleton())
        }
    }
}
