package works.mawaru.uikit.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

data class DockTab(val label: String, val icon: ImageVector, val placeholder: String)

/** 状態の札：発生元（タブ）の真上に出る */
data class DockStatus(val tabIndex: Int, val title: String, val state: String)

/**
 * 下部ドック：入力欄＋タブのひとまとまり。
 * - 入力欄はタブを切り替えても残り、文言だけ変わる
 * - タブはアイコンのみ。切り替えた瞬間だけ名前を吹き出しで出す
 * - 状態の札は発生元のタブの上に出て、消えたあとそのタブに青い点を残す
 */
@Composable
fun MawaruDock(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    status: DockStatus?,
    badges: Set<Int>,
    showTabs: Boolean = true,
    onSend: (String) -> Unit = {},
) {
    var text by remember { mutableStateOf("") }
    var tooltipFor by remember { mutableStateOf(-1) }
    LaunchedEffect(tooltipFor) {
        if (tooltipFor >= 0) {
            delay(1200)
            tooltipFor = -1
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = MawaruTokens.Space.m)) {
        // ---- 状態の札（発生元の上） ----
        StatusArea(status, ((status?.tabIndex ?: 0) + 0.5f) / tabs.size.coerceAtLeast(1))
        Spacer(Modifier.height(MawaruTokens.Space.s))

        // ---- 入力欄 ----
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(MawaruTokens.Radius.field))
                .background(Mw.colors.fill)
                .padding(horizontal = MawaruTokens.Space.s, vertical = MawaruTokens.Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(MawaruTokens.Space.xxl), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, contentDescription = "Add", tint = Mw.colors.inkSub)
            }
            Box(Modifier.weight(1f).padding(horizontal = MawaruTokens.Space.s)) {
                if (text.isEmpty()) {
                    Crossfade(tabs[selected].placeholder, animationSpec = MawaruMotion.effects(), label = "placeholder") {
                        Text(it, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkFaint)
                    }
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Mw.colors.ink),
                    cursorBrush = SolidColor(Mw.colors.accent),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                Modifier
                    .size(MawaruTokens.Space.xxl)
                    .clip(CircleShape)
                    .background(if (text.isEmpty()) Mw.colors.inkFaint else Mw.colors.ink)
                    .clickable(enabled = text.isNotEmpty()) {
                        onSend(text)
                        text = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Send",
                    tint = Mw.colors.panel,
                    modifier = Modifier.size(MawaruTokens.Space.l + MawaruTokens.Space.xs),
                )
            }
        }

        // ---- タブ（アイコンのみ） ----
        AnimatedVisibility(visible = showTabs) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(MawaruTokens.Layout.dockTabHeight),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { i, tab ->
                    DockTabButton(
                        tab = tab,
                        selected = i == selected,
                        badge = i in badges,
                        showLabel = tooltipFor == i,
                        onClick = {
                            if (i != selected) tooltipFor = i
                            onSelect(i)
                        },
                    )
                }
            }
        }
    }
}

/** 子の中心が、幅の fraction（0..1）の位置に来るように置く。端からははみ出さない */
private fun Modifier.centerAtFraction(fraction: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val width = constraints.maxWidth
    layout(width, placeable.height) {
        val x = (width * fraction - placeable.width / 2f).toInt()
            .coerceIn(0, (width - placeable.width).coerceAtLeast(0))
        placeable.place(x, 0)
    }
}

@Composable
private fun DockTabButton(
    tab: DockTab,
    selected: Boolean,
    badge: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateFloatAsState(if (selected) 1f else 0f, MawaruMotion.effects(), label = "tab-bg")
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width(MawaruTokens.Space.xxxl + MawaruTokens.Space.l)
                .height(MawaruTokens.Space.xxl + MawaruTokens.Space.xs)
                .clip(RoundedCornerShape(MawaruTokens.Radius.full))
                .background(Mw.colors.fill.copy(alpha = bg))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = if (selected) Mw.colors.ink else Mw.colors.inkSub,
            )
            if (badge) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(x = 10.dp, y = (-10).dp)
                        .size(MawaruTokens.Space.s)
                        .clip(CircleShape)
                        .background(Mw.colors.accent),
                )
            }
        }
        // 切り替えた瞬間だけ出る名前の吹き出し
        AnimatedVisibility(
            visible = showLabel,
            enter = fadeIn(MawaruMotion.effects()) + scaleIn(MawaruMotion.spatialFast(), initialScale = 0.8f),
            exit = fadeOut(MawaruMotion.effects()),
            modifier = Modifier.offset(y = -(MawaruTokens.Space.xxl + MawaruTokens.Space.s)),
        ) {
            Text(
                tab.label,
                style = MaterialTheme.typography.labelMedium,
                color = Mw.colors.onInverse,
                modifier = Modifier
                    .clip(RoundedCornerShape(MawaruTokens.Radius.full))
                    .background(Mw.colors.inverse)
                    .padding(horizontal = MawaruTokens.Space.m, vertical = MawaruTokens.Space.xs),
            )
        }
    }
}

/** 状態の札の置き場（ColumnScope の外に出しておく） */
@Composable
private fun StatusArea(status: DockStatus?, fraction: Float) {
    Box(Modifier.fillMaxWidth().centerAtFraction(fraction)) {
        AnimatedVisibility(
            visible = status != null,
            enter = fadeIn(MawaruMotion.effects()) + slideInVertically(MawaruMotion.spatial()) { it / 2 } +
                scaleIn(MawaruMotion.spatial(), initialScale = 0.92f),
            exit = fadeOut(MawaruMotion.effectsFast()) + scaleOut(MawaruMotion.effectsFast(), targetScale = 0.96f),
        ) {
            if (status != null) StatusChip(status.title, status.state)
        }
    }
}

@Composable
private fun StatusChip(title: String, state: String) {
    Column(
        Modifier
            .widthIn(max = 240.dp)
            .clip(RoundedCornerShape(MawaruTokens.Radius.toast))
            .background(Mw.colors.fill)
            .padding(horizontal = MawaruTokens.Space.m, vertical = MawaruTokens.Space.s),
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = Mw.colors.inkSub)
        Text(state, style = MaterialTheme.typography.labelLarge, color = Mw.colors.ink)
    }
}
