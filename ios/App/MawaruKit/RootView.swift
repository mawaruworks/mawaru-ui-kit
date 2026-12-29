import MawaruUI
import SwiftUI

/*
 * 見本アプリの骨組み。すべて iOS 標準：
 * - TabView（iOS 26 の Liquid Glass のタブバー。下へスクロールすると小さくなる）
 * - 検索は TabView の検索タブ（role: .search。右に離れた丸いガラスのボタンになる）＋ .searchable
 * - 各タブは NavigationStack（大きいタイトルが縮む・左端スワイプで戻る・ツールバーのガラスのボタン）
 * キットから持ち込むのは色・フォント・アイコンだけ。
 */
struct RootView: View {
    @State private var tab = 0
    @State private var paths: [NavigationPath] = Array(repeating: NavigationPath(), count: 4)
    @State private var query = ""
    @State private var settingsOpen = false
    @State private var demo: ContainerDemo? = nil
    @State private var undo = UndoCenter()
    private var settings: AppSettings { AppSettings.shared }

    static let searchTab = 4

    private struct TabInfo { let title: String; let icon: MawaruIcon; let selected: MawaruIcon }
    private var tabs: [TabInfo] {
        [
            TabInfo(title: t("tab_components"), icon: .widgets, selected: .widgetsFilled),
            TabInfo(title: t("tab_containers"), icon: .layers, selected: .layersFilled),
            TabInfo(title: t("tab_structure"), icon: .dashboard, selected: .dashboardFilled),
            TabInfo(title: t("tab_motion"), icon: .animation, selected: .animationFilled),
        ]
    }

    var body: some View {
        TabView(selection: $tab) {
            Tab(value: 0) { stack(0) } label: { label(0) }
            Tab(value: 1) { stack(1) } label: { label(1) }
            Tab(value: 2) { stack(2) } label: { label(2) }
            Tab(value: 3) { stack(3) } label: { label(3) }
            Tab(value: Self.searchTab, role: .search) {
                NavigationStack {
                    SearchResults(query: query, onPick: openFromSearch)
                        .navigationTitle(t("search"))
                }
                .searchable(text: $query, prompt: t("search_kit"))
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        // 選んでいるときの絵（塗り）。なぞっているあいだ、レンズにかかった部分だけ塗りになる
        .mawaruTabSelectedImages(tabs.map { $0.selected.uiImage() }, selection: tab)
        // 言語・フォントを変えたら、バーの文字をキットのフォントで作り直す
        .id("\(settings.language.rawValue)-\(settings.kitFonts)")
        .sheet(isPresented: $settingsOpen) { SettingsSheet() }
        .containerDemos($demo, undo: undo)
    }

    private func label(_ i: Int) -> some View {
        // ラベルには線の絵。塗りの絵は mawaruTabSelectedImages で渡す
        Label { Text(tabs[i].title) } icon: { tabs[i].icon.image }
    }

    private func stack(_ i: Int) -> some View {
        NavigationStack(path: $paths[i]) {
            Group {
                // Motion はページに進まず、その場で試す一覧（Android と同じ）
                if i == 3 {
                    MotionList(onDemo: { demo = $0 })
                } else {
                    CatalogList(groups: groups(i), onDemo: { demo = $0 }, onSearch: { tab = Self.searchTab })
                }
            }
                .navigationTitle(tabs[i].title)
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        Button { settingsOpen = true } label: {
                            Label { Text(t("settings")) } icon: { MawaruIcon.settings.image }
                        }
                        .accessibilityIdentifier("bar-settings")
                    }
                }
                .navigationDestination(for: String.self) { CatalogPage(key: $0) }
        }
        // タブの中に置くと、取り消し札がタブバーの上に出る（タブバーに重ならない）
        .mawaruUndoHost(undo)
    }

    private func groups(_ i: Int) -> [CatalogGroup] {
        switch i {
        case 0: Catalog.components
        case 1: Catalog.containers
        case 2: Catalog.basics
        default: Catalog.motion
        }
    }

    private func openFromSearch(tab t: Int, key: String) {
        query = ""
        tab = t
        if let d = ContainerDemo(rawValue: key) {
            demo = d
        } else if key != "k-search" && key != "k-menu" {
            paths[t].append(key)
        }
    }
}

/// 検索の結果：キット全体（部品・器・基本）から探す。何も打っていないときは全部
private struct SearchResults: View {
    let query: String
    let onPick: (Int, String) -> Void

    private struct Hit: Identifiable {
        let tab: Int
        let row: CatalogRow
        let where_: String
        var id: String { "\(tab)-\(row.key)" }
    }

    var body: some View {
        let all: [Hit] =
            Catalog.components.flatMap { g in g.rows.map { Hit(tab: 0, row: $0, where_: "\(t("tab_components")) · \(g.label)") } } +
            Catalog.containers.flatMap { g in g.rows.map { Hit(tab: 1, row: $0, where_: t("tab_containers")) } } +
            Catalog.basics.flatMap { g in g.rows.map { Hit(tab: 2, row: $0, where_: "\(t("tab_structure")) · \(g.label)") } }
        let q = query.trimmingCharacters(in: .whitespaces)
        let hits = all.filter { q.isEmpty || $0.row.title.localizedCaseInsensitiveContains(q) || $0.row.supporting.localizedCaseInsensitiveContains(q) }
        List {
            ForEach(hits) { h in
                Button { onPick(h.tab, h.row.key) } label: {
                    RowText(row: CatalogRow(key: h.row.key, title: h.row.title, supporting: h.where_))
                }
            }
        }
        .overlay {
            if hits.isEmpty { ContentUnavailableView.search(text: q) }
        }
    }
}
