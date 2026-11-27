package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.Mw

data class DockTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector, val placeholder: String)

/**
 * 下部のタブ：Material 3 標準のナビゲーションバー。
 * - 選んだタブだけ名前がアイコンの下に出る（alwaysShowLabel = false）
 * - 名前は各項目の枠の中に収まるので、名前の幅でタブの位置がずれることはない
 * - 入力欄（チャットバー）は別の部品として後で作る
 */
@Composable
fun MawaruDock(
    tabs: List<DockTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        tabs.forEachIndexed { i, tab ->
            NavigationBarItem(
                selected = i == selected,
                onClick = { onSelect(i) },
                icon = { Icon(if (i == selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(tab.label, maxLines = 1) },
                alwaysShowLabel = false,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Mw.colors.ink,
                    selectedTextColor = Mw.colors.ink,
                    indicatorColor = Mw.colors.fill,
                    unselectedIconColor = Mw.colors.inkSub,
                    unselectedTextColor = Mw.colors.inkSub,
                ),
            )
        }
    }
}
