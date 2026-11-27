package works.mawaru.uikit.containers

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * ドロワー：上に重ねず、画面ごと押し出して下から出す。
 * 押し出された側は沈み、タップか戻る操作で閉じる。
 */
@Composable
fun PushDrawer(
    open: Boolean,
    onClose: () -> Unit,
    drawer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val width = MawaruTokens.Layout.drawerWidth
    val widthPx = with(LocalDensity.current) { width.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val progress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (open) MawaruMotion.spatial() else MawaruMotion.spatialFast(),
        label = "drawer",
    )

    BackHandler(enabled = open) { onClose() }

    Box(Modifier.fillMaxSize().background(Mw.colors.frame)) {
        // 下に敷いてあるドロワー
        Box(
            Modifier
                .fillMaxHeight()
                .width(width)
                .graphicsLayer { alpha = 0.4f + 0.6f * progress },
        ) { drawer() }

        // 押し出される画面
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = widthPx * MawaruTokens.Layout.drawerPush * progress * (if (rtl) -1 else 1)
                },
        ) {
            content()
            if (progress > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress }
                        .background(Mw.colors.scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClose,
                        ),
                )
            }
        }
    }
}
