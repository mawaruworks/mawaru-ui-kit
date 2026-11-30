import SwiftUI

/*
 * 浮かぶドック（spec 5.1。Android の containers/FloatingDock.kt と同じ決まり）。
 * - 画面の下中央に浮かぶカプセル（高さ 64・内側 8・タブ1つの幅 48）。面は fill、枠線なし、影は Float
 * - 選んでいるタブに直径 40 の丸い印（ink）。印の上のアイコンは反転（panel）、ほかは inkSub
 * - 名前は出さない。操作ボタンを渡すと、カプセルの右に 8 空けて 56 の丸（card 色、同じ Float の影）
 * - 離すと印が新しいタブへ滑る（spatialFast）。アイコンの色は印の位置から決める（重なったぶんだけ反転）
 * - 操作ボタンが要らないタブでは、ボタンが縮みながらしぼんで消え、カプセルは中央へ寄り直す
 * - タップでは触覚なし。iPhone には長押しのヒントがないので出さない（読み上げでは名前つきで読まれる）
 * 中身のいちばん下には MawaruFloatingDock.contentBottom の余白を足して、最後の行が隠れないようにする。
 */
public struct FloatingDockAction {
    public let label: String
    public let icon: MawaruIcon
    public let action: () -> Void
    public init(label: String, icon: MawaruIcon, action: @escaping () -> Void) {
        self.label = label; self.icon = icon; self.action = action
    }
}

public struct MawaruFloatingDock: View {
    let tabs: [DockTab]
    @Binding var selected: Int
    let action: FloatingDockAction?

    private typealias L = MawaruTokens.Layout
    /// 浮かぶドックの下に隠れないよう、中身のいちばん下に足す余白
    public static let contentBottom = L.floatingDockAction + L.floatingDockMargin * 2

    public init(tabs: [DockTab], selected: Binding<Int>, action: FloatingDockAction? = nil) {
        self.tabs = tabs
        self._selected = selected
        self.action = action
    }

    public var body: some View {
        HStack(spacing: 0) {
            DockTrack(tabs: tabs, position: CGFloat(selected)) { i in
                if i != selected { selected = i }
            }
            .animation(MawaruTokens.Spring.spatialFast, value: selected)
            .padding(.horizontal, L.floatingDockPadding)
            .frame(height: L.floatingDockHeight)
            .background(Capsule().fill(Mw.fill).mawaruShadow(.float))

            if let action {
                Button(action: action.action) {
                    MawaruIconView(action.icon, size: L.iconButtonIcon)
                        .foregroundStyle(Mw.ink)
                        .frame(width: L.floatingDockAction, height: L.floatingDockAction)
                        .background(Circle().fill(Mw.card).mawaruShadow(.float))
                }
                .buttonStyle(.plain)
                .padding(.leading, L.floatingDockGap)
                .accessibilityLabel(action.label)
                .transition(.scale(scale: 0.6, anchor: .leading).combined(with: .opacity))
            }
        }
        .animation(MawaruTokens.Spring.spatialDefault, value: action == nil)
        .frame(height: max(L.floatingDockAction, L.floatingDockHeight))
    }
}

/// タブの列と丸い印。印の位置（position）をアニメーションさせ、その途中の位置からアイコンの色を決める
private struct DockTrack: View, Animatable {
    let tabs: [DockTab]
    var position: CGFloat
    let onSelect: (Int) -> Void

    var animatableData: CGFloat {
        get { position }
        set { position = newValue }
    }

    private typealias L = MawaruTokens.Layout

    var body: some View {
        let item = L.floatingDockItem, dot = L.floatingDockIndicator
        ZStack(alignment: .leading) {
            Circle().fill(Mw.ink)
                .frame(width: dot, height: dot)
                .offset(x: item * position + (item - dot) / 2)
            HStack(spacing: 0) {
                ForEach(Array(tabs.enumerated()), id: \.element.id) { i, tab in
                    let overlap = max(0, 1 - abs(position - CGFloat(i)))
                    let on = Int(position.rounded()) == i
                    Button { onSelect(i) } label: {
                        ZStack {
                            MawaruIconView(on ? tab.selectedIcon : tab.icon).foregroundStyle(Mw.inkSub)
                            MawaruIconView(on ? tab.selectedIcon : tab.icon).foregroundStyle(Mw.panel).opacity(overlap)
                        }
                        .frame(width: item, height: item)
                        .contentShape(Circle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(tab.label)
                    .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
                }
            }
        }
    }
}
