// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
package works.mawaru.uikit.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MawaruTokens {
    object Light {
        val frame = Color(0xFFF2F2F7)
        val panel = Color(0xFFF2F2F7)
        val card = Color(0xFFFFFFFF)
        val raised = Color(0xFFFFFFFF)
        val fill = Color(0xFFE5E5EA)
        val track = Color(0xFFC7C7CC)
        val field = Color(0xFFE5E5EA)
        val thumb = Color(0xFFFFFFFF)
        val ink = Color(0xFF1E1E21)
        val inkSub = Color(0xFF46464B)
        val inkFaint = Color(0xFF8E8E93)
        val grabber = Color(0xFFC5C5CA)
        val accent = Color(0xFF2F5BEA)
        val danger = Color(0xFFC0392B)
        val inverse = Color(0xFF2F2F33)
        val onInverse = Color(0xFFF2F2F7)
        val inverseAccent = Color(0xFFA8C0FF)
    }
    object Dark {
        val frame = Color(0xFF1C1C1E)
        val panel = Color(0xFF1C1C1E)
        val card = Color(0xFF38383B)
        val raised = Color(0xFF2A2A2D)
        val fill = Color(0xFF353538)
        val track = Color(0xFF5E5E62)
        val field = Color(0xFF414144)
        val thumb = Color(0xFF5E5E62)
        val ink = Color(0xFFE2E2E6)
        val inkSub = Color(0xFFC6C6CB)
        val inkFaint = Color(0xFF8E8E93)
        val grabber = Color(0xFF646467)
        val accent = Color(0xFF7D9BFF)
        val danger = Color(0xFFFF7A62)
        val inverse = Color(0xFFE2E2E6)
        val onInverse = Color(0xFF2F2F33)
        val inverseAccent = Color(0xFF2549C9)
    }
    val scrim = Color(0xFF111111)
    const val scrimOpacityLight = 0.16f
    const val scrimOpacityDark = 0.48f
    object Radius {
        val panel = 24.dp
        val sheet = 38.dp
        val dialog = 28.dp
        val menu = 24.dp
        val menuItem = 16.dp
        val wheelBand = 8.dp
        val toast = 16.dp
        val field = 999.dp
        val row = 16.dp
        val full = 999.dp
        val group = 20.dp
        val groupInner = 8.dp
    }
    object Space {
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 24.dp
        val xxl = 32.dp
        val xxxl = 48.dp
    }
    object Type {
        val displaySize = 28.sp
        val displayLine = 36.sp
        const val displayWeight = 700
        val titleSize = 22.sp
        val titleLine = 28.sp
        const val titleWeight = 600
        val barTitleSize = 18.sp
        val barTitleLine = 24.sp
        const val barTitleWeight = 600
        val bodySize = 16.sp
        val bodyLine = 24.sp
        const val bodyWeight = 400
        val labelSize = 14.sp
        val labelLine = 20.sp
        const val labelWeight = 500
        val captionSize = 12.sp
        val captionLine = 16.sp
        const val captionWeight = 400
    }
    object Spring {
        const val spatialFastDamping = 0.9f
        const val spatialFastStiffness = 1400f
        const val spatialDefaultDamping = 0.9f
        const val spatialDefaultStiffness = 700f
        const val spatialSlowDamping = 0.9f
        const val spatialSlowStiffness = 300f
        const val effectsFastDamping = 1.0f
        const val effectsFastStiffness = 3800f
        const val effectsDefaultDamping = 1.0f
        const val effectsDefaultStiffness = 1600f
        const val effectsSlowDamping = 1.0f
        const val effectsSlowStiffness = 800f
        const val settleSheetDamping = 1.0f
        const val settleSheetStiffness = 400f
    }
    object Layout {
        val barHeight = 64.dp
        val drawerWidth = 360.dp
        const val drawerPush = 0.82f
        val dockTabHeight = 56.dp
        val sheetHeaderHeight = 64.dp
        val sheetInset = 0.dp
        val iconButton = 44.dp
        val iconButtonIcon = 24.dp
        val iconButtonWide = 52.dp
        val bpHeaderActions = 400.dp
        val headerActionsCompactGap = 4.dp
        val dialogButtonHeight = 48.dp
        val menuWidth = 250.dp
        val menuMinWidth = 160.dp
        val menuItemHeight = 48.dp
        val menuGroupGap = 8.dp
        val wheelRow = 36.dp
        val pill = 34.dp
        val groupGap = 2.dp
        val rowHeight = 56.dp
        val rowHeightTwoLine = 72.dp
        val scrubLabelHeight = 32.dp
        val scrubLabelGap = 13.dp
        val dockIndicatorWidth = 68.dp
        val dockIndicatorHeight = 44.dp
        val dockPadding = 8.dp
        val backdropPeek = 12.dp
        val largeTitleHeight = 88.dp
        val buttonSmall = 32.dp
        val buttonMedium = 44.dp
        val buttonLarge = 52.dp
        val fieldHeight = 52.dp
        val buttonIcon = 20.dp
        val fieldBorder = 1.5.dp
        val keyboardGap = 16.dp
        val chipHeight = 32.dp
        val chipIcon = 18.dp
        val segmentedHeight = 40.dp
        val segmentedInset = 3.dp
        val emptyIcon = 48.dp
        val spinner = 32.dp
        val spinnerSmall = 20.dp
        val sliderLabelMin = 44.dp
        val sliderGrab = 48.dp
        val badgeInset = 6.dp
        val badgeDrop = 8.dp
        val avatarSmall = 32.dp
        val avatar = 40.dp
        val avatarLarge = 56.dp
        val tabHeight = 48.dp
        val tabIndicator = 3.dp
        val fabMenuItem = 56.dp
        val floatingDockHeight = 64.dp
        val floatingDockItem = 48.dp
        val floatingDockIndicator = 40.dp
        val floatingDockPadding = 8.dp
        val floatingDockGap = 8.dp
        val floatingDockAction = 56.dp
        val floatingDockMargin = 16.dp
        val railWidth = 96.dp
        val railItemPitch = 64.dp
        val sidebarWidth = 280.dp
        val listPaneWidth = 360.dp
        val listPaneMin = 280.dp
        val detailPaneMin = 320.dp
        val paneHandleWidth = 24.dp
        val sheetMaxWidth = 640.dp
        val formSheetMargin = 48.dp
        val undoMaxWidth = 560.dp
        val feedMaxWidth = 640.dp
        val bpMedium = 600.dp
        val bpTwoPane = 720.dp
        val bpExpanded = 840.dp
        val bpLarge = 1200.dp
        val bpExtraLarge = 1600.dp
        val bpLowHeight = 480.dp
    }
    /** 影の層（y・blur・spread は dp、不透明度はライトとダーク）。描くのは theme/Shadow.kt の mawaruShadow */
    object Shadow {
        val float = listOf(ShadowLayer(1.dp, 3.dp, 0.dp, 0.08f, 0.4f), ShadowLayer(6.dp, 20.dp, 0.dp, 0.1f, 0.45f))
        val overlay = listOf(ShadowLayer(2.dp, 6.dp, 0.dp, 0.05f, 0.35f), ShadowLayer(12.dp, 36.dp, 0.dp, 0.14f, 0.55f))
    }
}

data class ShadowLayer(val y: Dp, val blur: Dp, val spread: Dp, val light: Float, val dark: Float)
