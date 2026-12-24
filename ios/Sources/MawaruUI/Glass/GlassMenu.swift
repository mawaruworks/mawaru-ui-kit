import SwiftUI
import UIKit
import UIKit.UIGestureRecognizerSubclass

/*
 * 長押しのメニュー（自作）。iOS 26 標準のメニューを計った置き方と動きで作る（ios/Tools/MenuProbe/MEASUREMENTS.md）。
 *
 * 使い方：
 *   画面のいちばん外側に .glassMenuHost() を1回付ける。シート・全画面の上に出すものは、そのシートの中身にもう1回付ける
 *   （シートは元の画面の上に重なるので、元の画面の host ではシートの下に出てしまう）
 *   長押しで開きたいものに .glassContextMenu { [GlassMenuItem(...), ...] } を付ける
 *   押して開くボタン（右上の ︙ など、標準の Menu の代わり）は GlassMenuButton(items:) { ラベル }
 *   区切り線は GlassMenuItem の startsSection、選んでいる印は checked（並び順など）
 *
 * 動き：
 * - 長押しで、押したものが浮き（1.11 倍）、すぐ下（入らなければ上）にメニューが出る
 * - 押しているあいだ、押したものがゆっくりふくらみ（1.06 倍）、開くと 1.11 倍へ行き過ぎずに浮く。メニューは吹き出しの真ん中から広がる
 * - 押した指のまま行へすべらせて離すと選べる。指が入ったメニュー（か帯）が指の方へ伸び縮みする（Kinari 2026-12-24。標準は動かない）
 * - 開いたメニューを新しく触って引っ張ると、指の方へ寄って伸び縮みし、離すと戻る（GlassPull）
 * - メニューの外を押すと閉じる
 * - reactions を渡すと、浮いたもののすぐ上に絵文字の帯が出る。帯も同じガラスで、新しく触って引っ張ると伸び縮みする。
 *   押した指のまま帯へすべらせて離しても選べる
 */

/// 長押しで出す絵文字の帯の中身
public struct GlassReactions {
    public var emojis: [String]
    /// もう付けてある絵文字（薄く色を敷く）
    public var selected: Set<String>
    /// 選んだ絵文字。nil は「ほかの絵文字」の＋
    public var onPick: (String?) -> Void

    public init(_ emojis: [String], selected: Set<String> = [], onPick: @escaping (String?) -> Void) {
        self.emojis = emojis
        self.selected = selected
        self.onPick = onPick
    }
}

/// 絵文字の帯の寸法（Nook の帯と同じ）
public enum GlassReactionMetrics {
    public static let dot: CGFloat = 44
    public static let spacing: CGFloat = 2
    public static let padding: CGFloat = 6
    public static let emojiSize: CGFloat = 26
    public static let height: CGFloat = dot + padding * 2
    /// 浮いたものと帯のすき間
    public static let gap: CGFloat = 10
    /// 指の下の絵文字の倍率
    public static let hoverScale: CGFloat = 1.25

    /// 絵文字の数（＋の分は足さない）からの幅
    public static func width(count: Int) -> CGFloat {
        let n = CGFloat(count + 1)
        return n * dot + (n - 1) * spacing + padding * 2
    }
}

public struct GlassMenuItem: Identifiable {
    public let id = UUID()
    public var title: String
    public var icon: MawaruIcon?
    /// キットにないアイコン（アプリ独自のもの）を使うとき。icon より優先
    public var iconView: AnyView?
    public var destructive: Bool
    /// 選んでいる印（✓）。アイコンの場所に出す（並び順の選択など。標準の Picker を入れた Menu と同じ）
    public var checked: Bool
    /// この行の上に区切りを入れる（標準の Menu の Divider・Section）
    public var startsSection: Bool
    public var action: () -> Void

    public init(_ title: String, icon: MawaruIcon? = nil, destructive: Bool = false, checked: Bool = false, startsSection: Bool = false, action: @escaping () -> Void) {
        self.title = title
        self.icon = icon
        self.destructive = destructive
        self.checked = checked
        self.startsSection = startsSection
        self.action = action
    }

    /// アイコンを自分で描く。24pt の枠に入れる
    public init<I: View>(_ title: String, destructive: Bool = false, checked: Bool = false, startsSection: Bool = false, action: @escaping () -> Void, @ViewBuilder icon: () -> I) {
        self.title = title
        self.iconView = AnyView(icon())
        self.destructive = destructive
        self.checked = checked
        self.startsSection = startsSection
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
    /// 押しているあいだ（開くまで）に、ゆっくりふくらむ倍率（標準を録画で計った：0.6 秒かけて 1.06 倍）
    public static let pressScale: CGFloat = 1.06
    public static let pressGrowDuration: Double = 0.6
    /// 開くまでの長押しの長さ（録画では押してから約 0.75 秒で開いた）
    public static let pressDuration: Double = 0.7
    /// 背景を暗くする色
    public static let dim = Color(.sRGB, red: 0.086, green: 0.082, blue: 0.165, opacity: 0.21)

    /// 区切りの高さ（標準と同じく、行のあいだに細い線）
    public static let separator: CGFloat = 13
    /// 押して開くメニュー（GlassMenuButton）と、押したボタンのすき間
    public static let pullDownGap: CGFloat = 8

    public static func height(rows: Int) -> CGFloat { verticalPadding * 2 + rowHeight * CGFloat(rows) }

    /// 区切りも入れた高さ
    public static func height(items: [GlassMenuItem]) -> CGFloat {
        verticalPadding * 2 + rowHeight * CGFloat(items.count) + separator * CGFloat(sections(items))
    }

    /// i 行目の上の端（板の上から）
    static func rowTop(_ i: Int, in items: [GlassMenuItem]) -> CGFloat {
        let seps = items.prefix(i + 1).enumerated().filter { $0.offset > 0 && $0.element.startsSection }.count
        return verticalPadding + rowHeight * CGFloat(i) + separator * CGFloat(seps)
    }

    private static func sections(_ items: [GlassMenuItem]) -> Int {
        items.enumerated().filter { $0.offset > 0 && $0.element.startsSection }.count
    }
}

// MARK: メニューの板

/// メニューの板そのもの（ガラス・行・押している行の帯・光）。置き場所と変形は外で決める
struct GlassMenuPanel: View {
    let items: [GlassMenuItem]
    var labelWeight: Font.Weight = .regular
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
                    .offset(x: GlassMenuMetrics.highlightInset, y: GlassMenuMetrics.rowTop(highlighted, in: items))
                    .transition(.opacity.animation(.easeOut(duration: 0.25)))
            }
            VStack(spacing: 0) {
                ForEach(Array(items.enumerated()), id: \.element.id) { i, item in
                    if i > 0, item.startsSection {
                        Rectangle()
                            .fill(Color(uiColor: .separator))
                            .frame(width: GlassMenuMetrics.width - 40, height: 1 / UIScreen.main.scale)
                            .frame(height: GlassMenuMetrics.separator)
                    }
                    GlassMenuRow(item: item, weight: labelWeight)
                }
            }
            .padding(.vertical, GlassMenuMetrics.verticalPadding)
            GlassPullGlow(motion: motion)
        }
        .frame(width: GlassMenuMetrics.width, height: GlassMenuMetrics.height(items: items), alignment: .topLeading)
        .clipShape(shape)
        .glassEffect(.regular, in: shape)
        .animation(.spring(response: 0.2, dampingFraction: 0.85), value: highlighted)
    }
}

/// 触った所の光（ガラスの中に置き、外で切り抜く）
/// 指の下の光（ガラスの上に重ねる。形で切り抜いて使う）。アプリの自作の面（ドロワーなど）でも使えるように公開
public struct GlassPullGlow: View {
    let motion: GlassPullMotion

    public init(motion: GlassPullMotion) { self.motion = motion }

    public var body: some View {
        Circle()
            .fill(RadialGradient(colors: [.white.opacity(0.45), .white.opacity(0)], center: .center, startRadius: 0, endRadius: motion.glowDiameter / 2))
            .frame(width: motion.glowDiameter, height: motion.glowDiameter)
            .position(motion.glowCenter)
            .opacity(motion.glowOpacity)
            .blendMode(.plusLighter)
            .allowsHitTesting(false)
    }
}

// MARK: 絵文字の帯

/// 帯そのもの（ガラス・絵文字・＋・光）。置き場所と変形は外で決める
struct GlassReactionBar: View {
    let reactions: GlassReactions
    /// 指の下の場所。emojis.count は＋
    let hovered: Int?
    let motion: GlassPullMotion
    let pick: (Int) -> Void
    @Environment(\.mawaruLanguage) private var language

    var body: some View {
        let m = GlassReactionMetrics.self
        ZStack(alignment: .topLeading) {
            HStack(spacing: m.spacing) {
                ForEach(Array(reactions.emojis.enumerated()), id: \.offset) { i, emoji in
                    dot(i, label: emoji, selected: reactions.selected.contains(emoji)) {
                        Text(verbatim: emoji).font(.system(size: m.emojiSize))
                    }
                }
                dot(reactions.emojis.count, label: language == .ja ? "ほかの絵文字" : "More emoji", selected: false) {
                    MawaruIconView(.add, size: 18)
                        .foregroundStyle(Mw.inkSub)
                        .frame(width: 32, height: 32)
                        .background(Mw.fill, in: Circle())
                }
            }
            .padding(m.padding)
            GlassPullGlow(motion: motion)
        }
        .frame(width: m.width(count: reactions.emojis.count), height: m.height, alignment: .topLeading)
        .clipShape(Capsule())
        .glassEffect(.regular, in: Capsule())
    }

    private func dot(_ index: Int, label: String, selected: Bool, @ViewBuilder content: () -> some View) -> some View {
        let on = hovered == index
        return content()
            .frame(width: GlassReactionMetrics.dot, height: GlassReactionMetrics.dot)
            .background(selected ? Mw.accent.opacity(0.18) : Color.clear, in: Circle())
            .scaleEffect(on ? GlassReactionMetrics.hoverScale : 1)
            .animation(MawaruTokens.Spring.spatialFast, value: on)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(label)
            .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
            .accessibilityAction { pick(index) }
    }
}

struct GlassMenuRow: View {
    let item: GlassMenuItem
    var weight: Font.Weight = .regular

    static func number(_ w: Font.Weight) -> Int {
        switch w {
        case .ultraLight, .thin, .light, .regular: 400
        case .medium: 500
        case .semibold: 600
        default: 700
        }
    }

    var body: some View {
        let color: Color = item.destructive ? Color(uiColor: .systemRed) : Color(uiColor: .label).opacity(0.96)
        ZStack(alignment: .leading) {
            if item.checked {
                MawaruIconView(.check, size: GlassMenuMetrics.iconSize)
                    .position(x: GlassMenuMetrics.iconCenterX, y: GlassMenuMetrics.rowHeight / 2)
            } else if let view = item.iconView {
                view
                    .frame(width: GlassMenuMetrics.iconSize, height: GlassMenuMetrics.iconSize)
                    .position(x: GlassMenuMetrics.iconCenterX, y: GlassMenuMetrics.rowHeight / 2)
            } else if let icon = item.icon {
                MawaruIconView(icon, size: GlassMenuMetrics.iconSize)
                    .position(x: GlassMenuMetrics.iconCenterX, y: GlassMenuMetrics.rowHeight / 2)
            }
            Text(item.title)
                // キットの字（日本語はまわるサンズ まる、英語は Allo）。行の高さは決まっているので文字の大きさの設定では大きくしない
                .mawaruFont(MawaruTextStyle(size: 17, line: 22, weight: Self.number(weight)), scales: false)
                .lineLimit(3)
                .padding(.leading, GlassMenuMetrics.labelLeading)
                .padding(.trailing, GlassMenuMetrics.labelTrailing)
        }
        .foregroundStyle(color)
        .frame(width: GlassMenuMetrics.width, height: GlassMenuMetrics.rowHeight, alignment: .leading)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(item.title)
        .accessibilityAddTraits(item.checked ? [.isButton, .isSelected] : .isButton)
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
        let reactions: GlassReactions?
        let bounds: CGRect
        let safe: EdgeInsets
        /// 押して開くメニュー（GlassMenuButton）。押したものは浮かせず、暗くもしない
        var pullDown = false
    }

    var presentation: Presentation?
    /// 開いている（閉じかけは false）
    var isOpen = false
    var highlighted: Int?
    /// 帯で指の下にあるもの（emojis.count は＋）
    var hoveredReaction: Int?
    /// 帯の伸び縮み（メニューとは別に動く）
    let barMotion = GlassPullMotion()
    /// 行の字の太さ。標準は .regular。Nook のように押せる字を太くするアプリは .bold
    var labelWeight: Font.Weight = .regular
    /// 長押しの指で吹き出しが指の方へ寄る分
    var previewDrift: CGSize = .zero
    /// 開く前（と閉じたあと）の浮いたものの倍率。押して沈んだところから浮かせる
    var restScale: CGFloat = 1
    /// 長押しの指がいま引っ張っているもの
    enum PressTarget { case menu, bar }
    @ObservationIgnored var pressTarget: PressTarget?
    /// 開くと決めて、次の描画で開くのを待っているあいだ
    @ObservationIgnored var opening = false
    let motion = GlassPullMotion()
    /// いま開いているものを出した部品の id（元の場所のものを隠す）
    var liftedId: UUID? { presentation?.pullDown == true ? nil : presentation?.id }
    /// 長押しのメニューが出ているか。出ているあいだ、ほかの指の動き（スワイプなど）を止めるのに使う
    public var isPresenting: Bool { presentation != nil }

    private let selection = UISelectionFeedbackGenerator()
    private let impact = UIImpactFeedbackGenerator(style: .medium)

    public init() {}

    // MARK: 置き場所

    /// 浮いたものの枠（1.11 倍。画面の余白に収める）
    var liftedFrame: CGRect {
        guard let p = presentation else { return .zero }
        if p.pullDown { return p.source }
        let s = GlassMenuMetrics.liftScale
        var r = CGRect(x: p.source.midX - p.source.width * s / 2, y: p.source.midY - p.source.height * s / 2, width: p.source.width * s, height: p.source.height * s)
        let m = GlassMenuMetrics.margin
        // 標準：端からはみ出さないように、元の端にそろえる
        if r.maxX > p.bounds.maxX - m { r.origin.x = max(p.bounds.minX + m, min(p.source.maxX, p.bounds.maxX - m) - r.width) }
        if r.minX < p.bounds.minX + m { r.origin.x = min(p.bounds.maxX - m - r.width, max(p.source.minX, p.bounds.minX + m)) }
        // 帯があるときは、上に帯・下にメニューが入るよう、浮いたものを上下にずらす
        if p.reactions != nil {
            let top = p.bounds.minY + p.safe.top + m + GlassReactionMetrics.height + GlassReactionMetrics.gap
            let bottom = p.bounds.maxY - p.safe.bottom - m - GlassMenuMetrics.gap - GlassMenuMetrics.height(items: p.items)
            if r.maxY > bottom { r.origin.y = bottom - r.height }
            if r.minY < top { r.origin.y = top }
        }
        return r
    }

    /// メニューは下か上か
    var menuBelow: Bool {
        guard let p = presentation else { return true }
        let h = GlassMenuMetrics.height(items: p.items)
        return liftedFrame.maxY + gap + h <= p.bounds.maxY - p.safe.bottom - GlassMenuMetrics.margin
    }

    /// 浮いたもの（押したボタン）とメニューのすき間
    private var gap: CGFloat { presentation?.pullDown == true ? GlassMenuMetrics.pullDownGap : GlassMenuMetrics.gap }

    /// 右寄せか（浮いたものが画面の右半分なら右端をそろえる）
    var menuTrailing: Bool { liftedFrame.midX > (presentation?.bounds.midX ?? 0) }

    var menuFrame: CGRect {
        guard let p = presentation else { return .zero }
        let w = GlassMenuMetrics.width, h = GlassMenuMetrics.height(items: p.items)
        let lift = liftedFrame, m = GlassMenuMetrics.margin
        var x = menuTrailing ? lift.maxX - w : lift.minX
        x = min(max(x, p.bounds.minX + m), p.bounds.maxX - m - w)
        var y = menuBelow ? lift.maxY + gap : lift.minY - gap - h
        y = max(y, p.bounds.minY + p.safe.top + m)
        return CGRect(x: x, y: y, width: w, height: h)
    }

    /// 帯の枠：浮いたもののすぐ上。メニューと同じ側の端にそろえ、画面からはみ出さない
    var barFrame: CGRect {
        guard let p = presentation, let reactions = p.reactions else { return .zero }
        let w = GlassReactionMetrics.width(count: reactions.emojis.count), h = GlassReactionMetrics.height
        let lift = liftedFrame, m = GlassMenuMetrics.margin
        var x = menuTrailing ? lift.maxX - w : lift.minX
        x = min(max(x, p.bounds.minX + m), p.bounds.maxX - m - w)
        return CGRect(x: x, y: lift.minY - GlassReactionMetrics.gap - h, width: w, height: h)
    }

    /// 帯の伸び縮みの基準点：浮いたものに近い下の角
    var barAnchor: UnitPoint { UnitPoint(x: menuTrailing ? 1 : 0, y: 1) }

    /// 開くときにメニューが広がり始める点：浮いたものの横の真ん中、浮いたものに近い辺
    var menuOpenAnchor: UnitPoint {
        let m = menuFrame
        guard m.width > 0 else { return menuAnchor }
        return UnitPoint(x: min(max((liftedFrame.midX - m.minX) / m.width, 0), 1), y: menuBelow ? 0 : 1)
    }

    /// 伸び縮みの基準点：メニューが浮いたものにつく角
    var menuAnchor: UnitPoint {
        UnitPoint(x: menuTrailing ? 1 : 0, y: menuBelow ? 0 : 1)
    }

    // MARK: 開く・閉じる

    func open(id: UUID, source: CGRect, preview: AnyView, items: [GlassMenuItem], reactions: GlassReactions?, bounds: CGRect, safe: EdgeInsets, pullDown: Bool = false) {
        motion.reset()
        barMotion.reset()
        highlighted = nil
        hoveredReaction = nil
        previewDrift = .zero
        pressTarget = nil
        restScale = pullDown ? 1 : GlassMenuMetrics.pressScale
        presentation = Presentation(id: id, source: source, preview: preview, items: items, reactions: reactions, bounds: bounds, safe: safe, pullDown: pullDown)
        // 押して開くメニューは標準と同じく触覚なし
        if !pullDown { impact.impactOccurred() }
        selection.prepare()
        // 開く：浮くのと背景が暗くなるのは約 0.18 秒で、行き過ぎない（録画で計った）。
        // 重ねる view が一度「閉じた形」で描かれてから開く（同じ更新で開くと、動かずにいきなり開いた形で出る）。開くのは overlayAppeared
        opening = true
    }

    /// UIKit の部品などから、押して開くメニューを開く（GlassMenuButton と同じ形）。source は窓の座標
    public func presentMenu(items: [GlassMenuItem], from source: CGRect) {
        guard presentation == nil || (!isOpen && !opening) else { return }
        let window = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.keyWindow }.first
        let bounds = window?.bounds ?? UIScreen.main.bounds
        let insets = window?.safeAreaInsets ?? .zero
        open(id: UUID(), source: source, preview: AnyView(EmptyView()), items: items, reactions: nil, bounds: bounds,
             safe: EdgeInsets(top: insets.top, leading: insets.left, bottom: insets.bottom, trailing: insets.right), pullDown: true)
    }

    /// 重ねる view が「閉じた形」で画面に出たところで呼ばれる。ここから開く
    func overlayAppeared(id: UUID) {
        guard opening, presentation?.id == id else { return }
        opening = false
        withAnimation(.spring(response: 0.2, dampingFraction: 1)) { isOpen = true }
    }

    func close(then action: (() -> Void)? = nil) {
        guard isOpen else { return }
        motion.touchEnded()
        barMotion.touchEnded()
        pressTarget = nil
        withAnimation(.spring(response: 0.3, dampingFraction: 0.9)) {
            isOpen = false
            highlighted = nil
            hoveredReaction = nil
            previewDrift = .zero
            restScale = 1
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
        let y = point.y - f.minY
        // 区切りの上は選ばない
        return p.items.indices.first { i in
            let top = GlassMenuMetrics.rowTop(i, in: p.items)
            return y >= top && y < top + GlassMenuMetrics.rowHeight
        }
    }

    /// 指の下の帯の場所（emojis.count は＋）。上下は少し広めに受ける
    func reaction(at point: CGPoint) -> Int? {
        guard let reactions = presentation?.reactions else { return nil }
        let f = barFrame
        guard f.insetBy(dx: -2, dy: -10).contains(point) else { return nil }
        let step = GlassReactionMetrics.dot + GlassReactionMetrics.spacing
        let i = Int(floor((point.x - f.minX - GlassReactionMetrics.padding + GlassReactionMetrics.spacing / 2) / step))
        return min(max(i, 0), reactions.emojis.count)
    }

    func hover(_ point: CGPoint) {
        let r = row(at: point)
        let e = r == nil ? reaction(at: point) : nil
        if r != highlighted || e != hoveredReaction {
            if r != nil || e != nil { selection.selectionChanged() }
            highlighted = r
            hoveredReaction = e
        }
    }

    func choose(at point: CGPoint) -> Bool {
        guard let p = presentation else { return false }
        if let r = row(at: point) {
            close(then: p.items[r].action)
            return true
        }
        if let e = reaction(at: point) {
            pickReaction(e)
            return true
        }
        return false
    }

    func pickReaction(_ index: Int) {
        guard let reactions = presentation?.reactions else { return }
        let emoji = index < reactions.emojis.count ? reactions.emojis[index] : nil
        impact.impactOccurred(intensity: 0.6)
        close { reactions.onPick(emoji) }
    }

    // MARK: 長押しの指のまま

    func pressMoved(to point: CGPoint) {
        guard isOpen else { return }
        hover(point)
        // 指が入ったもの（メニューか帯）が、その指で引っ張られる。外へ出ても、次にどちらかへ入るまでは同じものを引く
        let entered: PressTarget? = menuFrame.contains(point) ? .menu
            : (presentation?.reactions != nil && barFrame.insetBy(dx: -2, dy: -10).contains(point)) ? .bar : nil
        if let entered, entered != pressTarget {
            switch pressTarget {
            case .menu: motion.touchEnded()
            case .bar: barMotion.touchEnded()
            case nil: break
            }
            pressTarget = entered
            switch entered {
            case .menu: motion.touchBegan(at: point, in: menuFrame)
            case .bar: barMotion.touchBegan(at: point, in: barFrame)
            }
        }
        switch pressTarget {
        case .menu: motion.touchMoved(to: point)
        case .bar: barMotion.touchMoved(to: point)
        case nil: break
        }
        // 浮いたものは、指がその外へ出た分だけ少し寄る（横 6.5%・縦 4.5%）。メニューか帯を引き始めたら戻す
        let f = liftedFrame
        let bx = point.x < f.minX ? point.x - f.minX : (point.x > f.maxX ? point.x - f.maxX : 0)
        let by = point.y < f.minY ? point.y - f.minY : (point.y > f.maxY ? point.y - f.maxY : 0)
        let drift = pressTarget == nil ? CGSize(width: bx * 0.065, height: by * 0.045) : .zero
        if drift != previewDrift {
            withAnimation(.spring(response: 0.35, dampingFraction: 0.85)) { previewDrift = drift }
        }
    }

    func pressEnded(at point: CGPoint) {
        guard isOpen else { return }
        switch pressTarget {
        case .menu: motion.touchEnded()
        case .bar: barMotion.touchEnded()
        case nil: break
        }
        pressTarget = nil
        if choose(at: point) { return }
        withAnimation(.spring(response: 0.45, dampingFraction: 0.7)) { previewDrift = .zero }
        highlighted = nil
        hoveredReaction = nil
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

    // MARK: 開いた帯を触る

    func barTouchBegan(at point: CGPoint) {
        barMotion.touchBegan(at: point, in: barFrame)
        hover(point)
    }

    func barTouchMoved(to point: CGPoint) {
        barMotion.touchMoved(to: point)
        hover(point)
    }

    func barTouchEnded(at point: CGPoint) {
        barMotion.touchEnded()
        if choose(at: point) { return }
        hoveredReaction = nil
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
                // 押して開くメニューは暗くしない（標準と同じ）。外を押すと閉じるのは同じ
                (p.pullDown ? Color.black.opacity(0.001) : GlassMenuMetrics.dim)
                    .opacity(center.isOpen ? 1 : 0)
                    .contentShape(Rectangle())
                    .onTapGesture { center.close() }

                // 浮いたもの（押して開くメニューでは浮かせない）
                let lift = center.isOpen ? center.liftedFrame : p.source
                if !p.pullDown {
                p.preview
                    .frame(width: p.source.width, height: p.source.height)
                    .scaleEffect(center.isOpen ? lift.width / max(p.source.width, 1) : center.restScale)
                    .shadow(color: .black.opacity(center.isOpen ? 0.3 : 0), radius: 20)
                    .position(x: lift.midX + center.previewDrift.width, y: lift.midY + center.previewDrift.height)
                    .allowsHitTesting(false)
                }

                // メニュー
                GlassMenuPanel(items: p.items, labelWeight: center.labelWeight, highlighted: center.highlighted, motion: center.motion)
                    .glassPull(center.motion.shape, anchor: center.menuAnchor)
                    // 開くとき：吹き出しの真ん中の下（上）から、小さな形が広がってメニューになる
                    .scaleEffect(center.isOpen ? 1 : 0.1, anchor: center.menuOpenAnchor)
                    .opacity(center.isOpen ? 1 : 0)
                    .animation(.spring(response: 0.26, dampingFraction: 0.86), value: center.isOpen)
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

                // 絵文字の帯
                if let reactions = p.reactions {
                    let bar = center.barFrame
                    GlassReactionBar(reactions: reactions, hovered: center.hoveredReaction, motion: center.barMotion) { center.pickReaction($0) }
                        .glassPull(center.barMotion.shape, anchor: center.barAnchor)
                        .scaleEffect(center.isOpen ? 1 : 0.6, anchor: center.barAnchor)
                        .opacity(center.isOpen ? 1 : 0)
                        .position(x: bar.midX, y: bar.midY)
                        .gesture(
                            DragGesture(minimumDistance: 0, coordinateSpace: .global)
                                .onChanged { v in
                                    if !barTouching {
                                        barTouching = true
                                        center.barTouchBegan(at: v.startLocation)
                                    }
                                    center.barTouchMoved(to: v.location)
                                }
                                .onEnded { v in
                                    barTouching = false
                                    center.barTouchEnded(at: v.location)
                                }
                        )
                        .allowsHitTesting(center.isOpen)
                }
            }
            // 置き場所は窓の座標で決めている。シートの中の host では、シートの左上が窓からずれている分を戻す
            .frame(width: p.bounds.width, height: p.bounds.height, alignment: .topLeading)
            .offset(x: -origin.x, y: -origin.y)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .ignoresSafeArea()
            .id(p.id)
            .onAppear { center.overlayAppeared(id: p.id) }
        }
    }

    /// この重ねる面の左上（窓の座標）
    var origin: CGPoint = .zero

    @State private var touching = false
    @State private var barTouching = false
}

struct GlassMenuHostModifier: ViewModifier {
    let labelWeight: Font.Weight
    @State private var center = GlassMenuCenter()
    /// 重ねる面の左上（窓の座標）。シートの中ではずれている
    @State private var origin: CGPoint = .zero

    func body(content: Content) -> some View {
        content
            .onAppear { center.labelWeight = labelWeight }
            .onChange(of: labelWeight) { _, w in center.labelWeight = w }
            .environment(center)
            .overlay {
                GlassMenuOverlay(center: center, origin: origin)
                    .background {
                        Color.clear
                            .ignoresSafeArea()
                            .onGeometryChange(for: CGPoint.self) { $0.frame(in: .global).origin } action: { origin = $0 }
                    }
            }
    }
}

struct GlassContextMenuModifier: ViewModifier {
    /// 浮かせる写し（ViewModifier の content はほかの場所に置けないので、元の view をもらう）
    let preview: AnyView
    let reactions: () -> GlassReactions?
    let items: () -> [GlassMenuItem]
    @Environment(GlassMenuCenter.self) private var center: GlassMenuCenter?
    @State private var id = UUID()
    @State private var frame: CGRect = .zero
    /// 押しているあいだ（開くまで）
    @State private var pressing = false

    func body(content: Content) -> some View {
        content
            // 押しているあいだ、ゆっくりふくらむ。開く前に離したら、ばねで戻る
            .scaleEffect(pressing ? GlassMenuMetrics.pressScale : 1)
            .animation(pressing ? .easeOut(duration: GlassMenuMetrics.pressGrowDuration) : .spring(response: 0.3, dampingFraction: 0.8), value: pressing)
            // 枠はふくらむ前の大きさで測る（倍率の内側で測ると、浮かせる写しの大きさが変わる）
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame = $0 }
            .opacity(center?.liftedId == id ? 0 : 1)
            // 長押しは UIKit の標準の長押しで受ける。SwiftUI の長押し＋ドラッグだと、吹き出しの上から一覧をスクロールできなくなる。
            // 標準の長押しなら、指が動けばスクロールに譲り、開いたあとは離すまで指の位置を送ってくる
            .gesture(GlassPressRecognizer(
                pressing: { pressing = $0 },
                began: { point in
                    if let center, center.presentation == nil || (!center.isOpen && !center.opening) { present() }
                    center?.pressMoved(to: point)
                },
                moved: { center?.pressMoved(to: $0) },
                ended: { center?.pressEnded(at: $0) }
            ))
    }

    private func present() {
        guard let center else { return }
        let window = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.keyWindow }.first
        let bounds = window?.bounds ?? UIScreen.main.bounds
        let insets = window?.safeAreaInsets ?? .zero
        center.open(id: id, source: frame, preview: preview, items: items(), reactions: reactions(), bounds: bounds,
                    safe: EdgeInsets(top: insets.top, leading: insets.left, bottom: insets.bottom, trailing: insets.right))
    }
}

/// 押すと自作のメニューが開くボタン（標準の Menu の代わり。字をキットのフォントにするため）。
/// ボタン自体は標準の Button なので、ツールバーに置けば標準のガラスのボタンになる。glassMenuHost の中で使う
public struct GlassMenuButton<Label: View>: View {
    let items: () -> [GlassMenuItem]
    let label: Label
    @Environment(GlassMenuCenter.self) private var center: GlassMenuCenter?
    @State private var id = UUID()
    @State private var frame: CGRect = .zero

    public init(items: @escaping () -> [GlassMenuItem], @ViewBuilder label: () -> Label) {
        self.items = items
        self.label = label()
    }

    public var body: some View {
        Button(action: present) { label }
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame = $0 }
    }

    private func present() {
        // 閉じかけ（前のメニューが消えていく途中）でも、すぐ開き直せる
        guard let center, center.presentation == nil || (!center.isOpen && !center.opening) else { return }
        let window = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.keyWindow }.first
        let bounds = window?.bounds ?? UIScreen.main.bounds
        let insets = window?.safeAreaInsets ?? .zero
        center.open(id: id, source: frame, preview: AnyView(EmptyView()), items: items(), reactions: nil, bounds: bounds,
                    safe: EdgeInsets(top: insets.top, leading: insets.left, bottom: insets.bottom, trailing: insets.right), pullDown: true)
    }
}

public extension View {
    /// 自作の長押しメニューを出す場所。画面のいちばん外側（全画面の view）に1回付ける
    /// labelWeight：行の字の太さ（標準は .regular。Android 版の Nook と同じにするなら .bold）
    func glassMenuHost(labelWeight: Font.Weight = .regular) -> some View { modifier(GlassMenuHostModifier(labelWeight: labelWeight)) }

    /// 長押しで自作のメニューを開く。glassMenuHost の中で使う
    func glassContextMenu(_ items: @escaping () -> [GlassMenuItem]) -> some View {
        modifier(GlassContextMenuModifier(preview: AnyView(self), reactions: { nil }, items: items))
    }

    /// 長押しで、絵文字の帯と自作のメニューを開く。glassMenuHost の中で使う
    /// reactions が nil を返すときは帯を出さない
    func glassContextMenu(reactions: @escaping () -> GlassReactions?, _ items: @escaping () -> [GlassMenuItem]) -> some View {
        modifier(GlassContextMenuModifier(preview: AnyView(self), reactions: reactions, items: items))
    }
}


/// 長押し（UIKit の UILongPressGestureRecognizer）。押しはじめと離したときも知らせる（ふくらむ動きのため）
struct GlassPressRecognizer: UIGestureRecognizerRepresentable {
    let pressing: (Bool) -> Void
    let began: (CGPoint) -> Void
    let moved: (CGPoint) -> Void
    let ended: (CGPoint) -> Void

    func makeCoordinator(converter: CoordinateSpaceConverter) -> Coordinator { Coordinator() }

    func makeUIGestureRecognizer(context: Context) -> Recognizer {
        let recognizer = Recognizer()
        recognizer.minimumPressDuration = GlassMenuMetrics.pressDuration
        recognizer.allowableMovement = 10
        // ボタン（NavigationLink など）の上でも長押しを取る。開いたら指はこちらのもの（ボタンの押しは取り消される）
        recognizer.delegate = context.coordinator
        return recognizer
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer,
                               shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer) -> Bool { true }
    }

    func updateUIGestureRecognizer(_ recognizer: Recognizer, context: Context) {
        recognizer.onPressing = pressing
    }

    func handleUIGestureRecognizerAction(_ recognizer: Recognizer, context: Context) {
        // 窓の座標＝SwiftUI の .global
        let point = recognizer.location(in: nil)
        switch recognizer.state {
        case .began: began(point)
        case .changed: moved(point)
        case .ended, .cancelled: ended(point)
        default: break
        }
    }

    final class Recognizer: UILongPressGestureRecognizer {
        var onPressing: ((Bool) -> Void)?
        private var tracked: [UITouch] = []

        /// 長押しが決まったら、同じ指で動いていたほかの操作（ボタンの押し・スクロール）を取り消す。
        /// 取り消さないと、指を離したときにカードのボタンも押されてページが開いてしまう
        override var state: UIGestureRecognizer.State {
            didSet {
                guard state == .began else { return }
                for touch in tracked {
                    for other in touch.gestureRecognizers ?? [] where other !== self && other.isEnabled {
                        other.isEnabled = false
                        other.isEnabled = true
                    }
                }
            }
        }

        override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) {
            tracked = Array(touches)
            super.touchesBegan(touches, with: event)
            onPressing?(true)
        }
        override func reset() {
            super.reset()
            tracked = []
            onPressing?(false)
        }
    }
}
