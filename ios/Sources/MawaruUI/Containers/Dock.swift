import SwiftUI

/*
 * 下部のタブ（ドック。spec 5。Android の containers/Dock.kt と同じ決まり）。
 * - アイコンだけ。中心はバーの幅をタブの数 + 1 に等分した境目（4 つなら 1/5・2/5・3/5・4/5）
 * - 選んでいるタブに 68×44 の太いピルの印。選ばれたら中央から広がる（40%→100%、90ms）。印がタブ間を滑ることはない
 * - 選んだタブのアイコンは塗りの字形。色は約 200ms で変わる
 * 押したまま横になぞる（スクラブ）
 * - 触れた瞬間に（長押しを待たずに）指の上に名前の札（反転色のピル）。札は指に 1:1 でついていく
 * - 印は伸びるピルになる。進む側の端はほぼ指どおり、後ろの端はバネで遅れて追いかける（最大 1.6 倍）。
 *   指が止まると元の幅に戻って近いタブに吸い付く。押し始めたタブには薄い残像
 * - 指の下のアイコンは 1.14 倍に浮き上がり（下端を軸に）、離して選んだ瞬間に縦に少しつぶれて戻る
 * - タブを越えるたびに軽い手応え、スクラブに入ったときにも1回（iOS の UIFeedbackGenerator）
 * - 中身は指を離したときに初めて切り替わる
 * 読み上げでは、各タブが名前つきのボタンとして読まれ、選んでいるものは「選択中」。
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

    private typealias L = MawaruTokens.Layout
    private let half = L.dockIndicatorWidth / 2
    private let touchSlop: CGFloat = 10
    private let hysteresis: CGFloat = 8

    @State private var width: CGFloat = 0
    @State private var pressing = false
    @State private var scrubbing = false
    @State private var overlay = false
    @State private var started = false
    @State private var startX: CGFloat = 0
    @State private var followX: CGFloat = 0
    @State private var origin = 0
    @State private var hovered = 0
    @State private var fingerX: CGFloat = 0
    @State private var left: CGFloat = 0
    @State private var right: CGFloat = 0
    @State private var settleTask: Task<Void, Never>?
    @State private var committed = -1
    @State private var squash: CGFloat = 1
    @State private var labelWidth: CGFloat = 0

    private func center(_ i: Int) -> CGFloat { width * CGFloat(i + 1) / CGFloat(tabs.count + 1) }
    private func nearest(_ x: CGFloat) -> Int {
        tabs.indices.min { abs(center($0) - x) < abs(center($1) - x) } ?? 0
    }
    private func clampX(_ x: CGFloat) -> CGFloat {
        guard !tabs.isEmpty else { return x }
        return min(max(x, center(0)), center(tabs.count - 1))
    }

    public var body: some View {
        let shown = scrubbing ? hovered : selected
        let barHeight = L.dockIndicatorHeight + L.dockPadding * 2
        ZStack(alignment: .topLeading) {
            // 押し始めたタブの残像
            if scrubbing && hovered != origin {
                Capsule().fill(Mw.fill.opacity(0.45))
                    .frame(width: L.dockIndicatorWidth, height: L.dockIndicatorHeight)
                    .offset(x: center(origin) - half, y: L.dockPadding)
            }
            // 伸びる印
            if overlay {
                Capsule().fill(Mw.fill)
                    .frame(width: max(0, right - left), height: L.dockIndicatorHeight)
                    .offset(x: left, y: L.dockPadding)
            }
            ForEach(tabs) { tab in
                DockItem(
                    tab: tab,
                    selected: tab.id == shown,
                    showIndicator: !overlay,
                    fast: scrubbing,
                    lifted: (pressing || scrubbing) && tab.id == hovered,
                    squash: tab.id == committed ? squash : 1
                )
                .frame(width: L.dockIndicatorWidth, height: L.dockIndicatorHeight)
                .offset(x: center(tab.id) - half, y: L.dockPadding)
                .accessibilityElement()
                .accessibilityLabel(tab.label)
                .accessibilityIdentifier("dock-tab-\(tab.id)")
                .accessibilityAddTraits(tab.id == selected ? [.isButton, .isSelected] : .isButton)
                .accessibilityAction { selected = tab.id }
            }
            // 指の上に出る名前の札
            if pressing || scrubbing, tabs.indices.contains(hovered) {
                Text(tabs[hovered].label)
                    .mawaruFont(.label)
                    .foregroundStyle(Mw.onInverse)
                    .lineLimit(1)
                    .fixedSize()
                    .padding(.horizontal, 12)
                    .frame(height: L.scrubLabelHeight)
                    .background(Capsule().fill(Mw.inverse))
                    .background(GeometryReader { g in Color.clear.preference(key: LabelWidthKey.self, value: g.size.width) })
                    .animation(MawaruTokens.Spring.spatialFast, value: hovered)
                    .offset(
                        x: min(max(fingerX - labelWidth / 2, 0), max(0, width - labelWidth)),
                        y: L.dockPadding - L.scrubLabelGap - L.scrubLabelHeight
                    )
                    .transition(.asymmetric(
                        insertion: .scale(scale: 0.5, anchor: .bottom).combined(with: .opacity)
                            .animation(MawaruTokens.Spring.spatialFast),
                        removal: .scale(scale: 0.8, anchor: .bottom).combined(with: .opacity)
                            .animation(.linear(duration: 0.033))
                    ))
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }
        }
        .frame(maxWidth: .infinity, minHeight: barHeight, maxHeight: barHeight, alignment: .topLeading)
        .contentShape(Rectangle())
        .background(GeometryReader { g in Color.clear.preference(key: DockWidthKey.self, value: g.size.width) })
        .onPreferenceChange(DockWidthKey.self) { width = $0 }
        .onPreferenceChange(LabelWidthKey.self) { labelWidth = $0 }
        .gesture(scrub)
        .background(Mw.frame.ignoresSafeArea(edges: .bottom))
    }

    private var scrub: some Gesture {
        DragGesture(minimumDistance: 0, coordinateSpace: .local)
            .onChanged { v in
                if !started {
                    started = true
                    startX = v.startLocation.x
                    followX = startX
                    hovered = nearest(startX)
                    fingerX = clampX(startX)
                    withAnimation(MawaruTokens.Spring.spatialFast) { pressing = true }
                    MawaruHaptics.prepare()
                }
                let x = clampX(v.location.x)
                if !scrubbing && abs(v.location.x - startX) > touchSlop {
                    origin = nearest(startX)
                    hovered = origin
                    settleTask?.cancel()
                    left = center(origin) - half
                    right = center(origin) + half
                    scrubbing = true
                    overlay = true
                    MawaruHaptics.soft()
                }
                guard scrubbing else { return }
                fingerX = x
                // タブの中間で指が揺れても行ったり来たりしないよう、中間を少し越えてから切り替える
                let h = nearest(x)
                if h != hovered && abs(x - center(h)) + hysteresis < abs(x - center(hovered)) {
                    hovered = h
                    MawaruHaptics.tick()
                }
                if abs(x - followX) < 3 { return }
                let forward = x >= followX
                followX = x
                let maxStretch = half * 2 * 1.6
                // 進む側の端はほぼ指どおり（硬いバネ）、後ろの端は柔らかいバネで遅れてついてくる
                if forward {
                    if x + half - left > maxStretch { left = x + half - maxStretch }
                    withAnimation(MawaruTokens.Spring.effectsFast) { right = x + half }
                    withAnimation(MawaruTokens.Spring.spatialDefault) { left = x - half }
                } else {
                    if right - (x - half) > maxStretch { right = x - half + maxStretch }
                    withAnimation(MawaruTokens.Spring.effectsFast) { left = x - half }
                    withAnimation(MawaruTokens.Spring.spatialDefault) { right = x + half }
                }
                // 指が止まったら、近いタブに吸い付く
                settleTask?.cancel()
                settleTask = Task { @MainActor in
                    try? await Task.sleep(for: .milliseconds(90))
                    guard !Task.isCancelled else { return }
                    settle(to: hovered)
                }
            }
            .onEnded { v in
                started = false
                withAnimation(.linear(duration: 0.033)) { pressing = false }
                if scrubbing {
                    let to = hovered
                    scrubbing = false
                    selected = to
                    commit(to)
                    settle(to: to, thenHide: true)
                } else {
                    // ただのタップ
                    selected = nearest(v.startLocation.x)
                }
            }
    }

    private func settle(to i: Int, thenHide: Bool = false) {
        settleTask?.cancel()
        withAnimation(MawaruTokens.Spring.spatialFast) {
            left = center(i) - half
            right = center(i) + half
        } completion: {
            if thenHide && !scrubbing { overlay = false }
        }
    }

    /// 指を離して選んだ瞬間、アイコンが縦に少しつぶれて（0.83）すぐ戻る
    private func commit(_ i: Int) {
        committed = i
        squash = 0.83
        Task { @MainActor in
            withAnimation(MawaruTokens.Spring.effectsDefault) { squash = 1 }
        }
    }
}

private struct DockItem: View {
    let tab: DockTab
    let selected: Bool
    let showIndicator: Bool
    let fast: Bool
    let lifted: Bool
    let squash: CGFloat
    @State private var grow: CGFloat = 0

    var body: some View {
        let lift: CGFloat = lifted ? 1.14 : 1
        ZStack {
            if showIndicator && selected {
                Capsule().fill(Mw.fill)
                    .frame(width: MawaruTokens.Layout.dockIndicatorWidth * grow, height: MawaruTokens.Layout.dockIndicatorHeight)
            }
            MawaruIconView(selected ? tab.selectedIcon : tab.icon)
                .foregroundStyle(selected ? Mw.ink : Mw.inkSub)
                .animation(.easeInOut(duration: fast ? 0.05 : 0.2), value: selected)
                // 下端を軸に大きくするので、上へふわっと浮き上がって見える
                .scaleEffect(x: lift, y: lift * squash, anchor: .bottom)
                .animation(MawaruTokens.Spring.effectsSlow, value: lifted)
        }
        .onAppear { grow = selected ? 1 : 0 }
        .onChange(of: selected) { _, on in
            if on {
                grow = 0.4
                withAnimation(.timingCurve(0.05, 0.7, 0.1, 1, duration: 0.09)) { grow = 1 }
            } else {
                grow = 0
            }
        }
    }
}

private struct DockWidthKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

private struct LabelWidthKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}
