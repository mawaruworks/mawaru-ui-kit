import MawaruUI
import SwiftUI

/*
 * 見本アプリの分類ツリー（Android の ui/Catalog.kt と同じ。2026-11-27 Kinari 承認）。
 * 下のタブ：Components / Containers / Basics / Motion。
 * 部品を足すときは、ここに CatalogRow を1行と、CatalogPage.swift のページの中身を足す。
 */
struct CatalogRow: Identifiable, Hashable {
    let key: String
    let title: String
    let supporting: String
    var id: String { key }
}

struct CatalogGroup: Identifiable {
    let label: String
    let rows: [CatalogRow]
    var id: String { label }
}

private func row(_ key: String, _ title: String, _ supporting: String) -> CatalogRow {
    CatalogRow(key: key, title: t(title), supporting: t(supporting))
}

enum Catalog {
    /// Components タブ：Material 3・Apple HIG と同じく「何をするための部品か」で分ける
    static var components: [CatalogGroup] {
        [
            CatalogGroup(label: t("group_actions"), rows: [
                row("buttons", "buttons", "buttons_row"),
                row("icon-buttons", "icon_buttons", "icon_buttons_row"),
                row("fab", "fab", "fab_row"),
                row("fab-menu", "fab_menu", "fab_menu_row"),
                row("tooltips", "tooltips", "tooltips_row"),
            ]),
            CatalogGroup(label: t("group_choose"), rows: [
                row("switches", "switches", "switches_row"),
                row("checkboxes", "checkboxes", "checkboxes_row"),
                row("radio-buttons", "radio_buttons", "radio_row"),
                row("segmented", "segmented", "segmented_row"),
                row("tabs", "tabs", "tabs_row"),
                row("chips", "chips", "chips_row"),
                row("sliders", "sliders", "sliders_row"),
                row("pickers", "pickers", "pickers_supporting"),
            ]),
            CatalogGroup(label: t("group_type"), rows: [
                row("text-fields", "text_fields", "text_fields_row"),
                row("forms", "forms", "forms_supporting"),
            ]),
            CatalogGroup(label: t("group_lists"), rows: [
                row("list-rows", "list_rows", "list_rows_row"),
                row("swipe-rows", "swipe_rows", "swipe_rows_row"),
                row("avatars", "avatars", "avatars_row"),
            ]),
            CatalogGroup(label: t("group_status"), rows: [
                row("badges", "badges", "badges_row"),
                row("loading", "loading", "loading_row"),
                row("skeleton", "skeleton", "skeleton_row"),
                row("empty", "empty_error", "empty_row"),
            ]),
        ]
    }

    /// Containers タブ：軽いもの（その場で変わる）から重いもの（画面ごと移る）へ。小見出しは「どう出てくるか」
    static var containers: [CatalogGroup] {
        [
            CatalogGroup(label: t("section_in_place"), rows: [
                row("k-search", "entry_search_bar", "entry_search_rule"),
                row("k-menu", "entry_menu", "entry_menu_rule"),
            ]),
            CatalogGroup(label: t("section_from_bottom"), rows: [
                row("k-detent", "entry_detent", "entry_detent_rule"),
                row("k-steps", "entry_steps", "entry_steps_rule"),
                row("k-editor", "entry_editor", "entry_editor_rule"),
            ]),
            CatalogGroup(label: t("section_from_side"), rows: [
                row("k-page", "entry_page", "entry_page_rule"),
                row("k-drawer", "entry_drawer", "entry_drawer_rule"),
            ]),
            CatalogGroup(label: t("section_confirm"), rows: [
                row("k-dialog", "entry_dialog", "entry_dialog_rule"),
                row("k-input-dialog", "entry_input_dialog", "entry_input_dialog_rule"),
                row("k-action-sheet", "entry_action_sheet", "entry_action_sheet_rule"),
                row("k-undo", "entry_undo", "entry_undo_rule"),
            ]),
        ]
    }

    /// Basics タブ：画面の組み立て（骨組み）と見た目の土台
    static var basics: [CatalogGroup] {
        [
            CatalogGroup(label: t("group_screen_layout"), rows: [
                row("layers", "basics_layers", "basics_layers_row"),
                row("large-title", "basics_large_title", "basics_large_title_row"),
                row("tab-bar", "basics_tab_bar", "basics_tab_bar_row"),
                row("floating-dock", "basics_floating_dock", "basics_floating_dock_row"),
                row("screen-sizes", "basics_screen_sizes", "basics_screen_sizes_row"),
            ]),
            CatalogGroup(label: t("group_look"), rows: [
                row("colors", "basics_colors", "basics_colors_row"),
                row("type", "basics_type", "basics_type_row"),
                row("icons", "basics_icons", "basics_icons_row"),
                row("shape", "basics_shape", "basics_shape_row"),
                row("shadows", "basics_shadows", "basics_shadows_row"),
            ]),
        ]
    }

    /// Motion タブ：値ごとに試す（段階4で中身を入れる）
    static var motion: [CatalogGroup] {
        [
            CatalogGroup(label: t("motion_speed"), rows: [
                CatalogRow(key: "m-fast", title: t("speed_fast"), supporting: t("spring_spec", 1400, "0.9")),
                CatalogRow(key: "m-default", title: t("speed_default"), supporting: t("spring_spec", 700, "0.9")),
                CatalogRow(key: "m-slow", title: t("speed_slow"), supporting: t("spring_spec", 300, "0.9")),
            ]),
            CatalogGroup(label: t("motion_feel"), rows: [
                row("m-springy", "feel_springy", "feel_springy_row"),
                row("m-smooth", "feel_smooth", "feel_smooth_row"),
            ]),
            CatalogGroup(label: t("motion_open_close"), rows: [
                row("m-open-close", "open_close", "open_close_row"),
            ]),
            CatalogGroup(label: t("motion_between"), rows: [
                row("k-page", "entry_page", "next_page_row"),
                row("k-steps", "entry_steps", "steps_row"),
                row("m-tabs", "switching_tabs", "switching_tabs_row"),
            ]),
            CatalogGroup(label: t("motion_touch"), rows: [
                row("m-confirm", "haptic_confirm", "haptic_confirm_row"),
                row("m-long-press", "haptic_long_press", "haptic_long_press_row"),
                row("m-fine-tick", "haptic_fine_tick", "haptic_fine_tick_row"),
                row("m-scrub", "haptic_scrub", "haptic_scrub_row"),
                row("m-tab-tick", "haptic_tab_tick", "haptic_tab_tick_row"),
            ]),
            CatalogGroup(label: t("motion_reduce"), rows: [
                row("m-reduce", "motion_reduce", "reduce_row"),
            ]),
        ]
    }

    /// キー → 行（ページの見出しに使う）
    static func find(_ key: String) -> CatalogRow? {
        (components + containers + basics + motion).flatMap(\.rows).first { $0.key == key }
    }
}

/// 「小見出し → カードでまとめた行（右に ›）」の一覧。スクロールは MawaruFrame が持つ
struct CatalogList: View {
    let groups: [CatalogGroup]
    let onOpen: (String) -> Void

    var body: some View {
        LazyVStack(spacing: 0) {
            ForEach(groups) { group in
                SectionLabel(group.label)
                ForEach(Array(group.rows.enumerated()), id: \.element.key) { i, row in
                    Group {
                        if row.key == "k-menu" {
                            // メニュー：iOS 標準の Menu（押して開く・押したまま滑らせて離した項目を選ぶ・触覚も標準）。アイコンは文字の右（iOS）
                            Menu {
                                SampleMenuItems()
                            } label: {
                                PlainRow(row.title, supporting: row.supporting, shape: groupShape(i, group.rows.count)) {
                                    EmptyView()
                                } trailing: {
                                    RowValue()
                                }
                            }
                            .buttonStyle(.plain)
                        } else {
                            PlainRow(row.title, supporting: row.supporting, shape: groupShape(i, group.rows.count), action: { onOpen(row.key) }) {
                                EmptyView()
                            } trailing: {
                                RowValue()
                            }
                        }
                    }
                    .accessibilityIdentifier("row-\(row.key)")
                    .padding(.bottom, MawaruTokens.Layout.groupGap)
                }
            }
        }
        .padding(.bottom, MawaruTokens.Space.xxxl)
    }
}

/// メニューの見本の項目：共有・複製・名前を変更｜削除（赤、まとまりを分ける）
struct SampleMenuItems: View {
    var body: some View {
        Section {
            Button { } label: { Label { Text(t("share")) } icon: { MawaruIcon.share.image } }
            Button { } label: { Label { Text(t("duplicate")) } icon: { MawaruIcon.copy.image } }
            Button { } label: { Label { Text(t("rename")) } icon: { MawaruIcon.pencil.image } }
        }
        Section {
            Button(role: .destructive) { } label: { Label { Text(t("delete")) } icon: { MawaruIcon.trash.image } }
        }
    }
}
