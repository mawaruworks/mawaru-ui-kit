import SwiftUI

/*
 * 下部のタブ（ドック。spec 5）。アイコンだけ、中心はバーの幅をタブの数 + 1 に等分した境目、
 * 選んでいるタブに 68×44 の太いピルの印。選んだタブのアイコンは塗りの字形。
 *
 * 段階1：タップで切り替えるところまで。バーを押したままなぞって選ぶ（スクラブ）・指の上の名前の札・
 * 伸びる印は段階2で入れる。
 */
public struct DockTab: Identifiable, Sendable {
    public let id: Int
    public let label: String
    public let icon: MawaruIcon
    public let selectedIcon: MawaruIcon

    public init(id: Int, label: String, icon: MawaruIcon, selectedIcon: MawaruIcon) {
        self.id = id; self.label = label; self.icon = icon; self.selectedIcon = selectedIcon
    }
}

public struct MawaruDock: View {
    let tabs: [DockTab]
    @Binding var selected: Int

    public init(tabs: [DockTab], selected: Binding<Int>) {
        self.tabs = tabs
        self._selected = selected
    }

    public var body: some View {
        GeometryReader { geo in
            let pitch = geo.size.width / CGFloat(tabs.count + 1)
            ZStack(alignment: .topLeading) {
                Capsule()
                    .fill(Mw.fill)
                    .frame(width: MawaruTokens.Layout.dockIndicatorWidth, height: MawaruTokens.Layout.dockIndicatorHeight)
                    .position(x: pitch * CGFloat(selected + 1), y: geo.size.height / 2)
                    .animation(MawaruTokens.Spring.spatialFast, value: selected)
                ForEach(tabs) { tab in
                    let on = tab.id == selected
                    Button {
                        selected = tab.id
                    } label: {
                        MawaruIconView(on ? tab.selectedIcon : tab.icon)
                            .foregroundStyle(on ? Mw.ink : Mw.inkSub)
                            .frame(width: MawaruTokens.Layout.dockIndicatorWidth, height: MawaruTokens.Layout.dockIndicatorHeight)
                            .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                    .position(x: pitch * CGFloat(tab.id + 1), y: geo.size.height / 2)
                    .accessibilityLabel(tab.label)
                    .accessibilityIdentifier("dock-tab-\(tab.id)")
                    .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
                }
            }
        }
        .frame(height: MawaruTokens.Layout.dockIndicatorHeight + MawaruTokens.Layout.dockPadding * 2)
        .background(Mw.frame.ignoresSafeArea(edges: .bottom))
    }
}
