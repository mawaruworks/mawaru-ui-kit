import MawaruUI
import SwiftUI

/// 見本アプリの骨組み：4つのタブ（それぞれ自分のページの積み重ねを持つ）と下のドック
struct RootView: View {
    @State private var tab = 0
    @State private var paths: [NavigationPath] = Array(repeating: NavigationPath(), count: 4)
    @State private var settingsOpen = false

    private var tabs: [DockTab] {
        [
            DockTab(id: 0, label: t("tab_components"), icon: .widgets, selectedIcon: .widgetsFilled),
            DockTab(id: 1, label: t("tab_containers"), icon: .layers, selectedIcon: .layersFilled),
            DockTab(id: 2, label: t("tab_structure"), icon: .dashboard, selectedIcon: .dashboardFilled),
            DockTab(id: 3, label: t("tab_motion"), icon: .animation, selectedIcon: .animationFilled),
        ]
    }

    var body: some View {
        VStack(spacing: 0) {
            ZStack {
                ForEach(0..<4, id: \.self) { i in
                    TabStack(tab: i, title: tabs[i].label, path: $paths[i], onSettings: { settingsOpen = true })
                        .opacity(tab == i ? 1 : 0)
                        .allowsHitTesting(tab == i)
                        .accessibilityHidden(tab != i)
                }
            }
            // 中身は約 100ms のフェードで切り替わる（spec 5）
            .animation(.easeInOut(duration: 0.1), value: tab)
            // ページに入ったらタブは隠す
            if paths[tab].isEmpty {
                MawaruDock(tabs: tabs, selected: $tab)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .background(Mw.frame.ignoresSafeArea())
        .animation(MawaruTokens.Spring.spatialDefault, value: paths[tab].isEmpty)
        .sheet(isPresented: $settingsOpen) {
            SettingsSheet()
        }
    }
}

/// 1つのタブ：トップの一覧と、そこから進むページ
private struct TabStack: View {
    let tab: Int
    let title: String
    @Binding var path: NavigationPath
    let onSettings: () -> Void

    var body: some View {
        NavigationStack(path: $path) {
            MawaruFrame(title: title) {
                BarIcon(.menu, label: t("entry_drawer")) {}
            } trailing: {
                BarIcon(.search, label: t("search_kit")) {}
                BarIcon(.moreVert, label: t("settings"), action: onSettings)
            } content: {
                CatalogList(groups: groups, onOpen: { path.append($0) }) {
                    LargeTitle(title)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: String.self) { key in
                CatalogPage(key: key)
            }
        }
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
