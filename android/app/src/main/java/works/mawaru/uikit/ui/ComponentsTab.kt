package works.mawaru.uikit.ui

import androidx.compose.runtime.Composable

/**
 * Components タブ：部品の一覧（Catalog.kt の ComponentGroups）。行をタップすると部品のページ（ComponentPages.kt）へ。
 * Pickers と Forms は専用のページ（PickersScreen.kt・FormsScreen.kt）に進む。
 */
@Composable
fun ComponentsTab(onOpen: (String) -> Unit, startAtEnd: Boolean = false, selectedKey: String? = null) {
    CatalogList(ComponentGroups, onOpen, startAtEnd, selectedKey)
}
