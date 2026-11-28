package works.mawaru.uikit.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import works.mawaru.uikit.R
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.theme.MawaruIcons

/** 下のタブ（2026-11-27 の分類ツリー）：部品 → 器 → 基本 → 動き。HomeScreen の when と番号をそろえる */
val CatalogTabs: List<DockTab>
    @Composable get() = listOf(
        DockTab(stringResource(R.string.tab_components), MawaruIcons.Widgets, MawaruIcons.WidgetsFilled, stringResource(R.string.search_kit)),
        DockTab(stringResource(R.string.tab_containers), MawaruIcons.Layers, MawaruIcons.LayersFilled, stringResource(R.string.search_kit)),
        DockTab(stringResource(R.string.tab_structure), MawaruIcons.Dashboard, MawaruIcons.DashboardFilled, stringResource(R.string.search_kit)),
        DockTab(stringResource(R.string.tab_motion), MawaruIcons.Animation, MawaruIcons.AnimationFilled, stringResource(R.string.search_kit)),
    )
