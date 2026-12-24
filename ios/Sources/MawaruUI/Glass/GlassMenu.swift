import SwiftUI
import UIKit

/*
 * 長押しのメニュー（自作）。iOS 26 標準のメニューを計った置き方と動きで作る（ios/Tools/MenuProbe/MEASUREMENTS.md）。
 *
 * 使い方：
 *   画面のいちばん外側に .glassMenuHost() を1回付ける
 *   長押しで開きたいものに .glassContextMenu { [GlassMenuItem(...), ...] } を付ける
 *
 * 動き：
 * - 長押しで、押したものが浮き（1.11 倍）、すぐ下（入らなければ上）にメニューが出る
 * - 押した指のまま行へすべらせて離すと選べる。このときメニューは動かない（標準と同じ）
 * - 開いたメニューを新しく触って引っ張ると、指の方へ寄って伸び縮みし、離すと戻る（GlassPull）
 * - メニューの外を押すと閉じる
 */

public struct GlassMenuItem: Identifiable {
    public let id = UUID()
    public var title: String
    public var icon: MawaruIcon?
    public var destructive: Bool
    public var action: () -> Void

    public init(_ title: String, icon: MawaruIcon? = nil, destructive: Bool = false, action: @escaping () -> Void) {
        self.title = title
        self.icon = icon
        self.destructive = destructive
        self.action = action
    }
}

/// 標準のメニューを計った寸法
public enum GlassMenuMetrics {
    public static let width: CGFloat = 250
    public static let rowHeight: CGFloat = 42
    public static let verticalPadding: CGFloat = 10
    public static let iconCenterX: CGFloat = 40
    public static let iconSize: CGFloat = 24
    public static let labelLeading: CGFloat = 64
    public static let labelTrailing: CGFloat = 28
    public static let cornerRadius: CGFloat = 32
    public static let highlightInset: CGFloat = 10
    /// 浮いたものとメニューのすき間
    public static let gap: CGFloat = 16
    /// 画面の端からの余白
    public static let margin: CGFloat = 16
    /// 浮いたものの倍率
    public static let liftScale: CGFloat = 1.11
    /// 背景を暗くする色
    public static let dim = Color(.sRGB, red: 0.086, green: 0.082, blue: 0.165, opacity: 0.21)

    public static func height(rows: Int) -> CGFloat { verticalPadding * 2 + rowHeight * CGFloat(rows) }
}

// MARK: メニューの板

/// メニューの板そのもの（ガラス・行・押している行の帯・光）。置き場所と変形は外で決める
struct GlassMenuPanel: View {
    let items: [GlassMenuItem]
    let highlighted: Int?
    let motion: GlassPullMotion

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: GlassMenuMetrics.cornerRadius, style: .circular)
        ZStack(alignment: .topLeading) {
            // 押している行の帯
            if let highlighted {
                Capsule()
                    .fill(Color.primary.opacity(0.09))
                    .frame(width: GlassMenuMetrics.width - GlassMenuMetrics.highlightInset * 2, height: GlassMenuMetrics.rowHeight)
                    .offset(x: GlassMenuMetrics.highlightInset, y: GlassMenuMetrics.verticalPadding + GlassMenuMetrics.rowHeight * CGFloat(highlighted))
                    .transition(.opacity.animation(.easeOut(duration: 0.25)))
            }
            VStack(spacing: 0) {
                ForEach(items) { item in
                    GlassMenuRow(item: item)
                }
            }
            .padding(.vertical, GlassMenuMetrics.verticalPadding)
            // 触った所の光
            Circle()
                .fill(RadialGradient(colors: [.white.opacity(0.45), .white.opacity(0)], center: .center, startRadius: 0, endRadius: motion.glowDiameter / 2))
                .frame(width: motion.glowDiameter, height: motion.glowDiameter)
                .position(motion.glowCenter)
                .opacity(motion.glowOpacity)
                .blendMode(.plusLighter)
                .allowsHitTesting(false)
        }
        .frame(width: GlassMenuMetrics.width, height: GlassMenuMetrics.height(rows: items.count), alignment: .topLeading)
        .clipShape(shape)
        .glassEffect(.regular, in: shape)
        .animation(.spring(response: 0.2, dampingFraction: 0.85), value: highlighted)
    }
}

struct GlassMenuRow: View {
    let item: GlassMenuItem

    var body: some View {
        let color: Color = item.destructive ? Color(uiColor: .systemRed) : Color(uiColor: .label).opacity(0.96)
        ZStack(alignment: .leading) {
            if let icon = item.icon {
                MawaruIconView(icon, size: GlassMenuMetrics.iconSize)
                    .position(x: GlassMenuMetrics.iconCenterX, y: GlassMenuMetrics.rowHeight / 2)
            }
            Text(item.title)
                .font(.system(size: 17))
                .lineLimit(3)
                .padding(.leading, GlassMenuMetrics.labelLeading)
                .padding(.trailing, GlassMenuMetrics.labelTrailing)
        }
        .foregroundStyle(color)
        .frame(width: GlassMenuMetrics.width, height: GlassMenuMetrics.rowHeight, alignment: .leading)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(item.title)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: 開いているメニュー

@MainActor
@Observable
public final class GlassMenuCenter {
    struct Presentation {
        let id: UUID
        let source: CGRect
        let preview: AnyView
        let items: [GlassMenuItem]
        let bounds: CGRect
        let safe: EdgeInsets
    }

    var presentation: Presentation?
    /// 開いている（閉じかけは false）
    var isOpen = false
    var highlighted: Int?
    /// 長押しの指で吹き出しが指の方へ寄る分
    var previewDrift: CGSize = .zero
    let motion = GlassPullMotion()
    /// いま開いているものを出した部品の id（元の場所のものを隠す）
    var liftedId: UUID? { presentation?.id }

    private let selection = UISelectionFeedbackGenerator()
    private let impact = UIImpactFeedbackGenerator(style: .medium)

    public init() {}

    // MARK: 置き場所

    /// 浮いたものの枠（1.11 倍。画面の余白に収める）
    var liftedFrame: CGRect {
        guard let p = presentation else { return .zero }
        let s = GlassMenuMetrics.liftScale
        var r = CGRect(x: p.source.midX - p.source.width * s / 2, y: p.source.midY - p.source.height * s / 2, width: p.source.width * s, height: p.source.height * s)
        let m = GlassMenuMetrics.margin
        // 標準：端からはみ出さないように、元の端にそろえる
        if r.maxX > p.bounds.maxX - m { r.origin.x = max(p.bounds.minX + m, min(p.source.maxX, p.bounds.maxX - m) - r.width) }
        if r.minX < p.bounds.minX + m { r.origin.x = min(p.bounds.maxX - m - r.width, max(p.source.minX, p.bounds.minX + m)) }
        return r
    }

    /// メニューは下か上か
    var menuBelow: Bool {
        guard let p = presentation else { return true }
        let h = GlassMenuMetrics.height(rows: p.items.count)
        return liftedFrame.maxY + GlassMenuMetrics.gap + h <= p.bounds.maxY - p.safe.bottom - GlassMenuMetrics.margin
    }

    /// 右寄せか（浮いたものが画面の右半分なら右端をそろえる）
    var menuTrailing: Bool { liftedFrame.midX > (presentation?.bounds.midX ?? 0) }

    var menuFrame: CGRect {
        guard let p = presentation else { return .zero }
        let w = GlassMenuMetrics.width, h = GlassMenuMetrics.height(rows: p.items.count)
        let lift = liftedFrame, m = GlassMenuMetrics.margin
        var x = menuTrailing ? lift.maxX - w : lift.minX
        x = min(max(x, p.bounds.minX + m), p.bounds.maxX - m - w)
        var y = menuBelow ? lift.maxY + GlassMenuMetrics.gap : lift.minY - GlassMenuMetrics.gap - h
        y = max(y, p.bounds.minY + p.safe.top + m)
        return CGRect(x: x, y: y, width: w, height: h)
    }

    /// 伸び縮みの基準点：メニューが浮いたものにつく角
    var menuAnchor: UnitPoint {
        UnitPoint(x: menuTrailing ? 1 : 0, y: menuBelow ? 0 : 1)
    }

    // MARK: 開く・閉じる

    func open(id: UUID, source: CGRect, preview: AnyView, items: [GlassMenuItem], bounds: CGRect, safe: EdgeInsets) {
        motion.reset()
        highlighted = nil
        previewDrift = .zero
        presentation = Presentation(id: id, source: source, preview: preview, items: items, bounds: bounds, safe: safe)
        impact.impactOccurred()
        selection.prepare()
        withAnimation(.spring(response: 0.38, dampingFraction: 0.78)) { isOpen = true }
    }

    func close(then action: (() -> Void)? = nil) {
        guard isOpen else { return }
        motion.touchEnded()
        withAnimation(.spring(response: 0.3, dampingFraction: 0.9)) {
            isOpen = false
            highlighted = nil
            previewDrift = .zero
        } completion: { [weak self] in
            guard let self, !self.isOpen else { return }
            self.presentation = nil
        }
        action?()
    }

    // MARK: 行

    /// 指の下の行（止まっているときのメニューの枠で探す）
    func row(at point: CGPoint) -> Int? {
        guard let p = presentation else { return nil }
        let f = menuFrame
        guard f.contains(point) else { return nil }
        let y = point.y - f.minY - GlassMenuMetrics.verticalPadding
        let i = Int(floor(y / GlassMenuMetrics.rowHeight))
        return (0..<p.items.count).contains(i) ? i : nil
    }

    func hover(_ point: CGPoint) {
        let r = row(at: point)
        if r != highlighted {
            if r != nil { selection.selectionChanged() }
            highlighted = r
        }
    }

    func choose(at point: CGPoint) -> Bool {
        guard let p = presentation, let r = row(at: point) else { return false }
        let action = p.items[r].action
        close(then: action)
        return true
    }

    // MARK: 長押しの指のまま

    func pressMoved(to point: CGPoint) {
        guard isOpen else { return }
        hover(point)
        // 浮いたものは、指がその外へ出た分だけ少し寄る（横 6.5%・縦 4.5%）
        let f = liftedFrame
        let bx = point.x < f.minX ? point.x - f.minX : (point.x > f.maxX ? point.x - f.maxX : 0)
        let by = point.y < f.minY ? point.y - f.minY : (point.y > f.maxY ? point.y - f.maxY : 0)
        withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) {
            previewDrift = CGSize(width: bx * 0.065, height: by * 0.045)
        }
    }

    func pressEnded(at point: CGPoint) {
        guard isOpen else { return }
        if choose(at: point) { return }
        withAnimation(.spring(response: 0.45, dampingFraction: 0.7)) { previewDrift = .zero }
        highlighted = nil
    }

    // MARK: 開いたメニューを触る

    func menuTouchBegan(at point: CGPoint) {
        motion.touchBegan(at: point, in: menuFrame)
        hover(point)
    }

    func menuTouchMoved(to point: CGPoint) {
        motion.touchMoved(to: point)
        hover(point)
    }

    func menuTouchEnded(at point: CGPoint) {
        motion.touchEnded()
        if choose(at: point) { return }
        highlighted = nil
    }
}

// MARK: 画面に重ねるもの


struct GlassMenuOverlay: View {
    @Bindable var center: GlassMenuCenter

    var body: some View {
        if let p = center.presentation {
            let menu = center.menuFrame
            ZStack(alignment: .topLeading) {
                // 背景：押すと閉じる
                GlassMenuMetrics.dim
                    .opacity(center.isOpen ? 1 : 0)
                    .contentShape(Rectangle())
                    .onTapGesture { center.close() }

                // 浮いたもの
                let lift = center.isOpen ? center.liftedFrame : p.source
                p.preview
                    .frame(width: p.source.width, height: p.source.height)
                    .scaleEffect(lift.width / max(p.source.width, 1))
                    .shadow(color: .black.opacity(center.isOpen ? 0.3 : 0), radius: 20)
                    .position(x: lift.midX + center.previewDrift.width, y: lift.midY + center.previewDrift.height)
                    .allowsHitTesting(false)

                // メニュー
                GlassMenuPanel(items: p.items, highlighted: center.highlighted, motion: center.motion)
                    .glassPull(center.motion.shape, anchor: center.menuAnchor)
                    .scaleEffect(center.isOpen ? 1 : 0.4, anchor: center.menuAnchor)
                    .opacity(center.isOpen ? 1 : 0)
                    .position(x: menu.midX, y: menu.midY)
                    .gesture(
                        DragGesture(minimumDistance: 0, coordinateSpace: .global)
                            .onChanged { v in
                                if !touching {
                                    touching = true
                                    center.menuTouchBegan(at: v.startLocation)
                                }
                                center.menuTouchMoved(to: v.location)
                            }
                            .onEnded { v in
                                touching = false
                                center.menuTouchEnded(at: v.location)
                            }
                    )
                    .allowsHitTesting(center.isOpen)
            }
            .ignoresSafeArea()
        }
    }

    @State private var touching = false
}

struct GlassMenuHostModifier: ViewModifier {
    @State private var center = GlassMenuCenter()

    func body(content: Content) -> some View {
        content
            .environment(center)
            .overlay { GlassMenuOverlay(center: center) }
    }
}

struct GlassContextMenuModifier: ViewModifier {
    /// 浮かせる写し（ViewModifier の content はほかの場所に置けないので、元の view をもらう）
    let preview: AnyView
    let items: () -> [GlassMenuItem]
    @Environment(GlassMenuCenter.self) private var center: GlassMenuCenter?
    @State private var id = UUID()
    @State private var frame: CGRect = .zero

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame = $0 }
            .opacity(center?.liftedId == id ? 0 : 1)
            .gesture(
                LongPressGesture(minimumDuration: 0.45)
                    .sequenced(before: DragGesture(minimumDistance: 0, coordinateSpace: .global))
                    .onChanged { value in
                        switch value {
                        case .first: break
                        case .second(true, let drag):
                            if center?.presentation == nil || center?.isOpen == false { present() }
                            if let drag { center?.pressMoved(to: drag.location) }
                        default: break
                        }
                    }
                    .onEnded { value in
                        if case .second(true, let drag) = value, let drag { center?.pressEnded(at: drag.location) }
                    }
            )
    }

    private func present() {
        guard let center else { return }
        let window = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.keyWindow }.first
        let bounds = window?.bounds ?? UIScreen.main.bounds
        let insets = window?.safeAreaInsets ?? .zero
        center.open(id: id, source: frame, preview: preview, items: items(), bounds: bounds,
                    safe: EdgeInsets(top: insets.top, leading: insets.left, bottom: insets.bottom, trailing: insets.right))
    }
}

public extension View {
    /// 自作の長押しメニューを出す場所。画面のいちばん外側（全画面の view）に1回付ける
    func glassMenuHost() -> some View { modifier(GlassMenuHostModifier()) }

    /// 長押しで自作のメニューを開く。glassMenuHost の中で使う
    func glassContextMenu(_ items: @escaping () -> [GlassMenuItem]) -> some View {
        modifier(GlassContextMenuModifier(preview: AnyView(self), items: items))
    }
}
