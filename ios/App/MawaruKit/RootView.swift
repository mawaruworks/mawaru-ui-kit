import MawaruUI
import SwiftUI

/// 見本アプリの骨組み：ドロワーの中に4つのタブ（それぞれ自分のページの積み重ねを持つ）と下のドック
struct RootView: View {
    @State private var tab = 0
    @State private var paths: [NavigationPath] = Array(repeating: NavigationPath(), count: 4)
    @State private var settingsOpen = false
    @State private var drawerOpen = false
    @State private var demo: ContainerDemo? = nil
    @State private var undo = UndoCenter()
    /// キーボードが出ている間はドックを隠す（iOS のタブバーと同じく、キーボードの下に隠れる。上に乗って浮かない）
    @State private var keyboardUp = false

    private var tabs: [DockTab] {
        [
            DockTab(id: 0, label: t("tab_components"), icon: .widgets, selectedIcon: .widgetsFilled),
            DockTab(id: 1, label: t("tab_containers"), icon: .layers, selectedIcon: .layersFilled),
            DockTab(id: 2, label: t("tab_structure"), icon: .dashboard, selectedIcon: .dashboardFilled),
            DockTab(id: 3, label: t("tab_motion"), icon: .animation, selectedIcon: .animationFilled),
        ]
    }

    var body: some View {
        MawaruDrawer(isOpen: $drawerOpen, edgeSwipe: paths[tab].isEmpty) {
            DrawerContent { drawerOpen = false }
        } content: {
            VStack(spacing: 0) {
                ZStack {
                    ForEach(0..<4, id: \.self) { i in
                        TabStack(
                            tab: i,
                            title: tabs[i].label,
                            path: $paths[i],
                            onMenu: { drawerOpen = true },
                            onSettings: { settingsOpen = true },
                            onDemo: { demo = $0 },
                            onPick: { t, key in openFromSearch(tab: t, key: key) }
                        )
                        .opacity(tab == i ? 1 : 0)
                        // 見えているタブをいちばん手前に（透明なタブが上にあると、読み上げやテストの「押せるか」の判定を横取りする）
                        .zIndex(tab == i ? 1 : 0)
                        .allowsHitTesting(tab == i)
                        .accessibilityHidden(tab != i)
                    }
                }
                // 中身は約 100ms のフェードで切り替わる（spec 5）
                .animation(.easeInOut(duration: 0.1), value: tab)
                // ページに入ったらタブは隠す
                if paths[tab].isEmpty && !keyboardUp {
                    MawaruDock(tabs: tabs, selected: $tab)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .background(Mw.frame.ignoresSafeArea())
            .animation(MawaruTokens.Spring.spatialDefault, value: paths[tab].isEmpty)
            .animation(MawaruTokens.Spring.spatialFast, value: keyboardUp)
            .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillShowNotification)) { _ in keyboardUp = true }
            .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in keyboardUp = false }
            .mawaruUndoHost(undo)
        }
        .sheet(isPresented: $settingsOpen) { SettingsSheet() }
        .containerDemos($demo, undo: undo, openPage: { paths[1].append("k-page") }, openDrawer: { drawerOpen = true })
    }

    private func openFromSearch(tab t: Int, key: String) {
        tab = t
        if key.hasPrefix("k-") && key != "k-page" {
            demo = ContainerDemo(rawValue: key)
        } else {
            paths[t].append(key)
        }
    }
}

/// 1つのタブ：トップの一覧と、そこから進むページ
private struct TabStack: View {
    let tab: Int
    let title: String
    @Binding var path: NavigationPath
    let onMenu: () -> Void
    let onSettings: () -> Void
    let onDemo: (ContainerDemo) -> Void
    let onPick: (Int, String) -> Void
    @State private var searching = false
    @State private var query = ""

    var body: some View {
        NavigationStack(path: $path) {
            MawaruFrame(title: title, searching: $searching, query: $query, searchPrompt: t("search_kit")) {
                BarIcon(.menu, label: t("entry_drawer"), action: onMenu)
            } trailing: {
                BarIcon(.search, label: t("search_kit")) { searching = true }
                    .accessibilityIdentifier("bar-search")
                BarIcon(.moreVert, label: t("settings"), action: onSettings)
                    .accessibilityIdentifier("bar-settings")
            } content: {
                if searching {
                    SearchResults(query: query) { t, key in
                        searching = false
                        query = ""
                        onPick(t, key)
                    }
                } else {
                    CatalogList(groups: groups, onOpen: open)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: String.self) { key in
                CatalogPage(key: key)
            }
        }
    }

    private func open(_ key: String) {
        if key == "k-search" { searching = true }
        else if let demo = ContainerDemo(rawValue: key) { onDemo(demo) }
        else { path.append(key) }
    }

    private var groups: [CatalogGroup] {
        switch tab {
        case 0: Catalog.components
        case 1: Catalog.containers
        case 2: Catalog.basics
        default: Catalog.motion
        }
    }
}

/// 検索（上部バーがその場で検索欄になり、パネルの中身が結果に入れ替わる）。キット全体（部品・器・基本）から探す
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
        LazyVStack(spacing: 0) {
            if hits.isEmpty {
                Text(t("search_nothing", q))
                    .mawaruFont(.supporting)
                    .foregroundStyle(Mw.inkSub)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(MawaruTokens.Space.xl)
            }
            ForEach(Array(hits.enumerated()), id: \.element.id) { i, h in
                PlainRow(h.row.title, supporting: h.where_, shape: groupShape(i, hits.count), action: { onPick(h.tab, h.row.key) })
                    .padding(.bottom, MawaruTokens.Layout.groupGap)
            }
        }
        .padding(.top, MawaruTokens.Space.s)
        .padding(.bottom, MawaruTokens.Space.xxxl)
    }
}

/// ドロワーの中身：アプリ名と最近の項目
private struct DrawerContent: View {
    let onPick: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("MAWARU UI Kit")
                .mawaruFont(.title)
                .padding(.horizontal, MawaruTokens.Space.xl)
                .padding(.vertical, MawaruTokens.Space.s)
                .padding(.top, MawaruTokens.Space.l)
            Text(t("drawer_recent"))
                .mawaruFont(.captionStrong)
                .foregroundStyle(Mw.inkSub)
                .padding(.horizontal, MawaruTokens.Space.xl)
                .padding(.vertical, MawaruTokens.Space.s)
                .padding(.top, MawaruTokens.Space.s)
            ForEach(Array(["recent_traffic", "recent_roster", "recent_charin", "recent_reception"].enumerated()), id: \.offset) { i, key in
                PlainRow(t(key), selected: i == 0, action: onPick)
            }
            Spacer()
        }
    }
}
