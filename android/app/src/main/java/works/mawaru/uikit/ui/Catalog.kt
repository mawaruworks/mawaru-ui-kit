package works.mawaru.uikit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import works.mawaru.uikit.R
import works.mawaru.uikit.theme.MawaruTokens

/*
 * 見本アプリの分類ツリー（2026-11-27 に Kinari が承認）。
 * 下のタブ：Components / Containers / Basics / Motion。
 * Components と Basics は「まとまりの小見出し → 行」の一覧で、行をタップするとその項目のページに進む。
 * 新しい部品を足すときは、ComponentGroups に1行と ComponentPages.kt にページの中身を足す。
 */

/** 一覧の1行。key はページの行き先（"pickers" と "forms" は専用のページ） */
data class CatalogRow(val key: String, val title: String, val supporting: String)

data class CatalogGroup(val label: String, val rows: List<CatalogRow>)

/** Components タブ：Material 3・Apple HIG と同じく「何をするための部品か」で分ける */
val ComponentGroups: List<CatalogGroup>
    @Composable get() = listOf(
        CatalogGroup(
            stringResource(R.string.group_actions),
            listOf(
                CatalogRow("buttons", stringResource(R.string.buttons), stringResource(R.string.buttons_row)),
                CatalogRow("icon-buttons", stringResource(R.string.icon_buttons), stringResource(R.string.icon_buttons_row)),
                CatalogRow("fab", stringResource(R.string.fab), stringResource(R.string.fab_row)),
                CatalogRow("fab-menu", stringResource(R.string.fab_menu), stringResource(R.string.fab_menu_row)),
                CatalogRow("tooltips", stringResource(R.string.tooltips), stringResource(R.string.tooltips_row)),
            ),
        ),
        CatalogGroup(
            stringResource(R.string.group_choose),
            listOf(
                CatalogRow("switches", stringResource(R.string.switches), stringResource(R.string.switches_row)),
                CatalogRow("checkboxes", stringResource(R.string.checkboxes), stringResource(R.string.checkboxes_row)),
                CatalogRow("radio-buttons", stringResource(R.string.radio_buttons), stringResource(R.string.radio_row)),
                CatalogRow("segmented", stringResource(R.string.segmented), stringResource(R.string.segmented_row)),
                CatalogRow("tabs", stringResource(R.string.tabs), stringResource(R.string.tabs_row)),
                CatalogRow("chips", stringResource(R.string.chips), stringResource(R.string.chips_row)),
                CatalogRow("sliders", stringResource(R.string.sliders), stringResource(R.string.sliders_row)),
                CatalogRow("pickers", stringResource(R.string.pickers), stringResource(R.string.pickers_supporting)),
            ),
        ),
        CatalogGroup(
            stringResource(R.string.group_type),
            listOf(
                CatalogRow("text-fields", stringResource(R.string.text_fields), stringResource(R.string.text_fields_row)),
                CatalogRow("forms", stringResource(R.string.forms), stringResource(R.string.forms_supporting)),
            ),
        ),
        CatalogGroup(
            stringResource(R.string.group_lists),
            listOf(
                CatalogRow("list-rows", stringResource(R.string.list_rows), stringResource(R.string.list_rows_row)),
                CatalogRow("swipe-rows", stringResource(R.string.swipe_rows), stringResource(R.string.swipe_rows_row)),
                CatalogRow("avatars", stringResource(R.string.avatars), stringResource(R.string.avatars_row)),
            ),
        ),
        CatalogGroup(
            stringResource(R.string.group_status),
            listOf(
                CatalogRow("badges", stringResource(R.string.badges), stringResource(R.string.badges_row)),
                CatalogRow("loading", stringResource(R.string.loading), stringResource(R.string.loading_row)),
                CatalogRow("skeleton", stringResource(R.string.skeleton), stringResource(R.string.skeleton_row)),
                CatalogRow("empty", stringResource(R.string.empty_error), stringResource(R.string.empty_row)),
            ),
        ),
    )

/** Basics タブ：画面の組み立て（骨組み）と見た目の土台 */
val BasicsGroups: List<CatalogGroup>
    @Composable get() = listOf(
        CatalogGroup(
            stringResource(R.string.group_screen_layout),
            listOf(
                CatalogRow("layers", stringResource(R.string.basics_layers), stringResource(R.string.basics_layers_row)),
                CatalogRow("large-title", stringResource(R.string.basics_large_title), stringResource(R.string.basics_large_title_row)),
                CatalogRow("tab-bar", stringResource(R.string.basics_tab_bar), stringResource(R.string.basics_tab_bar_row)),
                CatalogRow("floating-dock", stringResource(R.string.basics_floating_dock), stringResource(R.string.basics_floating_dock_row)),
                // 折りたたみ・タブレットのスレッドが中身を作る（それまでは今の画面の大きさだけ出す）
                CatalogRow("screen-sizes", stringResource(R.string.basics_screen_sizes), stringResource(R.string.basics_screen_sizes_row)),
            ),
        ),
        CatalogGroup(
            stringResource(R.string.group_look),
            listOf(
                CatalogRow("colors", stringResource(R.string.basics_colors), stringResource(R.string.basics_colors_row)),
                CatalogRow("type", stringResource(R.string.basics_type), stringResource(R.string.basics_type_row)),
                CatalogRow("icons", stringResource(R.string.basics_icons), stringResource(R.string.basics_icons_row)),
                CatalogRow("shape", stringResource(R.string.basics_shape), stringResource(R.string.basics_shape_row)),
                CatalogRow("shadows", stringResource(R.string.basics_shadows), stringResource(R.string.basics_shadows_row)),
            ),
        ),
    )

/** 「小見出し → カードでまとめた行（右に ›）」の一覧。Components と Basics のタブで使う */
@Composable
fun CatalogList(groups: List<CatalogGroup>, onOpen: (String) -> Unit, startAtEnd: Boolean = false, selectedKey: String? = null) {
    // selectedKey：2枚並べで右に出している行（印を付ける）
    // startAtEnd は色の検査（ContrastTest）で下の方を描くため
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEnd) 999 else 0)
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
        groups.forEach { group ->
            item(key = "label-${group.label}") { SectionLabel(group.label) }
            items(group.rows.size, key = { group.rows[it].key }) { i ->
                val row = group.rows[i]
                Box(Modifier.padding(bottom = MawaruTokens.Layout.groupGap)) {
                    PlainRow(
                        title = row.title,
                        supporting = row.supporting,
                        trailing = { RowValue(null) },
                        shape = groupShape(i, group.rows.size),
                        selected = row.key == selectedKey,
                        onClick = { onOpen(row.key) },
                    )
                }
            }
        }
    }
}
