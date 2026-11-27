package works.mawaru.uikit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

val CatalogTabs = listOf(
    DockTab("Containers", Icons.Outlined.Layers, "Search containers"),
    DockTab("Structure", Icons.Outlined.Dashboard, "Note on structure"),
    DockTab("Motion", Icons.Outlined.Animation, "Note on motion"),
    DockTab("Components", Icons.Outlined.Widgets, "Note on components"),
)

/** 上部バーのアイコン：枠（グレー）の上に白い丸で置く */
@Composable
fun BarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Mw.colors.panel,
            contentColor = Mw.colors.ink,
        ),
        modifier = Modifier
            .padding(horizontal = MawaruTokens.Space.xs)
            .size(MawaruTokens.Space.xxl + MawaruTokens.Space.s),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(MawaruTokens.Space.l + MawaruTokens.Space.xs))
    }
}

/** タブのトップ画面の見出し（パネルの中に置く。大きすぎない） */
@Composable
fun PanelHeading(title: String, hint: String? = null) {
    Column(Modifier.padding(start = MawaruTokens.Space.xl, end = MawaruTokens.Space.xl, top = MawaruTokens.Space.xl, bottom = MawaruTokens.Space.s)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Mw.colors.ink)
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = Mw.colors.inkSub,
                modifier = Modifier.padding(top = MawaruTokens.Space.xs),
            )
        }
    }
}

/** 一覧の行：枠線なし。押したときだけ面が出る */
@Composable
fun PlainRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MawaruTokens.Space.s)
            .clip(RoundedCornerShape(MawaruTokens.Radius.row))
            .background(if (selected) Mw.colors.fill else Mw.colors.panel.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            }
        }
        if (trailing != null) trailing()
    }
}
