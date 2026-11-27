// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
package works.mawaru.uikit.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MawaruTokens {
    object Light {
        val frame = Color(0xFFF0F0EE)
        val panel = Color(0xFFFFFFFF)
        val raised = Color(0xFFFFFFFF)
        val fill = Color(0xFFF2F2F0)
        val ink = Color(0xFF111111)
        val inkSub = Color(0xFF6B6B68)
        val inkFaint = Color(0xFFB5B5B0)
        val accent = Color(0xFF2F5BEA)
        val danger = Color(0xFFD8452E)
        val inverse = Color(0xFF111111)
        val onInverse = Color(0xFFFFFFFF)
    }
    object Dark {
        val frame = Color(0xFF0B0B0B)
        val panel = Color(0xFF161616)
        val raised = Color(0xFF1E1E1D)
        val fill = Color(0xFF262625)
        val ink = Color(0xFFF2F2EF)
        val inkSub = Color(0xFF9C9C97)
        val inkFaint = Color(0xFF5A5A57)
        val accent = Color(0xFF7D9BFF)
        val danger = Color(0xFFFF7A62)
        val inverse = Color(0xFFF2F2EF)
        val onInverse = Color(0xFF111111)
    }
    val scrim = Color(0xFF111111)
    const val scrimOpacityLight = 0.16f
    const val scrimOpacityDark = 0.48f
    object Radius {
        val panel = 24.dp
        val sheet = 28.dp
        val dialog = 28.dp
        val menu = 16.dp
        val toast = 16.dp
        val field = 24.dp
        val row = 16.dp
        val full = 999.dp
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
        val displayLine = 34.sp
        const val displayWeight = 400
        val titleSize = 20.sp
        val titleLine = 28.sp
        const val titleWeight = 700
        val bodySize = 16.sp
        val bodyLine = 26.sp
        const val bodyWeight = 400
        val labelSize = 14.sp
        val labelLine = 20.sp
        const val labelWeight = 600
        val captionSize = 13.sp
        val captionLine = 18.sp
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
    }
    object Layout {
        val barHeight = 56.dp
        val drawerWidth = 304.dp
        const val drawerPush = 0.82f
        val dockTabHeight = 56.dp
        val sheetHeaderHeight = 64.dp
    }
}
