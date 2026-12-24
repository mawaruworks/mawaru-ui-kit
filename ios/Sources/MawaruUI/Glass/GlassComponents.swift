import SwiftUI
import UIKit

/*
 * 自作ガラスの部品集。どれも同じ素材（glassEffect ＋ GlassPull の伸び縮みと光）でできている。
 *
 * - .glassPullable(shape)：どんな view にも付けられる。触ると光り、引っ張ると指の方へ寄って伸び縮みし、離すとばねで戻る
 * - GlassButton / GlassIconButton：押すと少しふくらむボタン
 * - GlassToolbar：アイコンを並べた帯（メモの書式バーなど）
 * - GlassToggle / GlassSlider：つまみを押すと、つまみがガラスのレンズになり、動かす速さで伸びる（iOS 26 標準と同じ考え方）
 * - GlassSegmented / GlassTabBar：選んでいる印がガラスのレンズで、指でなぞると指について伸び縮みし、離すと近い項目に吸い付く
 */

// MARK: どんなものでも引っ張れるように

struct GlassPullableModifier<S: Shape>: ViewModifier {
    let shape: S
    let anchor: UnitPoint
    /// 押しているあいだの倍率
    let pressScale: CGFloat
    let onTap: (() -> Void)?

    @State private var motion = GlassPullMotion()
    @State private var frame: CGRect = .zero
    @State private var touching = false

    func body(content: Content) -> some View {
        content
            .overlay { GlassPullGlow(motion: motion).clipShape(shape).allowsHitTesting(false) }
            .glassPull(motion.shape, anchor: anchor)
            .scaleEffect(touching ? pressScale : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.65), value: touching)
            // 枠は伸び縮みの外側で測る（内側で測ると、変形した枠になる）
            .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame = $0 }
            .contentShape(shape)
            // 中のボタンなども押せるよう、ほかの指の動きと同時に受ける
            .simultaneousGesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .global)
                    .onChanged { v in
                        if !touching {
                            touching = true
                            motion.touchBegan(at: v.startLocation, in: frame)
                        }
                        motion.touchMoved(to: v.location)
                    }
                    .onEnded { v in
                        touching = false
                        motion.touchEnded()
                        // 標準のボタンと同じく、少し外でも離せば押したことにする
                        if frame.insetBy(dx: -24, dy: -24).contains(v.location) { onTap?() }
                    }
            )
    }
}

public extension View {
    /// 触ると光り、引っ張ると伸び縮みする。shape はガラスの形。anchor は伸び縮みの基準点
    func glassPullable<S: Shape>(_ shape: S, anchor: UnitPoint = .center, pressScale: CGFloat = 1, onTap: (() -> Void)? = nil) -> some View {
        modifier(GlassPullableModifier(shape: shape, anchor: anchor, pressScale: pressScale, onTap: onTap))
    }
}

// MARK: ボタン

public struct GlassButton: View {
    public enum Style { case regular, prominent }
    let title: String
    let icon: MawaruIcon?
    let style: Style
    let action: () -> Void

    public init(_ title: String, icon: MawaruIcon? = nil, style: Style = .regular, action: @escaping () -> Void) {
        self.title = title
        self.icon = icon
        self.style = style
        self.action = action
    }

    public var body: some View {
        HStack(spacing: 8) {
            if let icon { MawaruIconView(icon, size: 20) }
            Text(title).font(.system(size: 17, weight: .semibold))
        }
        .foregroundStyle(style == .prominent ? Color.white : Color(uiColor: .label))
        .padding(.horizontal, 20)
        .frame(height: 48)
        .glassEffect(style == .prominent ? .regular.tint(Color(uiColor: .systemBlue)) : .regular, in: Capsule())
        .glassPullable(Capsule(), pressScale: 1.06) {
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
            action()
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { action() }
    }
}

public struct GlassIconButton: View {
    let icon: MawaruIcon
    let label: String
    let size: CGFloat
    let action: () -> Void

    public init(_ icon: MawaruIcon, label: String, size: CGFloat = 48, action: @escaping () -> Void) {
        self.icon = icon
        self.label = label
        self.size = size
        self.action = action
    }

    public var body: some View {
        MawaruIconView(icon, size: 22)
            .foregroundStyle(Color(uiColor: .label))
            .frame(width: size, height: size)
            .glassEffect(.regular, in: Circle())
            .glassPullable(Circle(), pressScale: 1.1) {
                UIImpactFeedbackGenerator(style: .light).impactOccurred()
                action()
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(label)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { action() }
    }
}

// MARK: アイコンの帯

public struct GlassToolbarItem: Identifiable {
    public let id = UUID()
    public var icon: MawaruIcon
    public var label: String
    public var isOn: Bool
    public var action: () -> Void

    public init(_ icon: MawaruIcon, label: String, isOn: Bool = false, action: @escaping () -> Void) {
        self.icon = icon
        self.label = label
        self.isOn = isOn
        self.action = action
    }
}

/// アイコンを並べたガラスの帯。帯ごと引っ張れ、指の下のアイコンが押せる
public struct GlassToolbar: View {
    let items: [GlassToolbarItem]

    public init(_ items: [GlassToolbarItem]) { self.items = items }

    public var body: some View {
        HStack(spacing: 2) {
            ForEach(items) { item in
                Button {
                    UISelectionFeedbackGenerator().selectionChanged()
                    item.action()
                } label: {
                    MawaruIconView(item.icon, size: 22)
                        .foregroundStyle(item.isOn ? Color(uiColor: .systemBlue) : Color(uiColor: .label))
                        .frame(width: 44, height: 44)
                        .background(item.isOn ? Color(uiColor: .systemBlue).opacity(0.14) : .clear, in: Circle())
                        .contentShape(Circle())
                }
                .buttonStyle(GlassToolbarButtonStyle())
                .accessibilityLabel(item.label)
                .accessibilityAddTraits(item.isOn ? .isSelected : [])
            }
        }
        .padding(6)
        .glassEffect(.regular, in: Capsule())
        .glassPullable(Capsule())
    }
}

/// 押しているあいだ、アイコンが少しふくらむ
struct GlassToolbarButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 1.2 : 1)
            .animation(.spring(response: 0.2, dampingFraction: 0.6), value: configuration.isPressed)
    }
}

// MARK: スイッチ

/// つまみを押すと、つまみが少し大きなガラスのレンズになり、横に動かす速さで伸びる
public struct GlassToggle: View {
    @Binding var isOn: Bool
    let label: String
    @State private var pressing = false
    @State private var dragX: CGFloat?
    @State private var stretch: CGFloat = 0

    private let width: CGFloat = 64, height: CGFloat = 28
    private let thumbWidth: CGFloat = 38, thumbHeight: CGFloat = 24
    private var travel: CGFloat { width - thumbWidth - 4 }

    public init(isOn: Binding<Bool>, label: String) {
        _isOn = isOn
        self.label = label
    }

    public var body: some View {
        let x = dragX ?? (isOn ? travel : 0)
        let grow: CGFloat = pressing ? 1.4 : 1
        ZStack(alignment: .leading) {
            Capsule()
                .fill(isOn ? Color(uiColor: .systemGreen) : Color(uiColor: .systemGray5))
                .frame(width: width, height: height)
            ZStack {
                Capsule().fill(.white).opacity(pressing ? 0 : 1)
                    .shadow(color: .black.opacity(0.18), radius: 3, y: 1)
            }
            .frame(width: thumbWidth, height: thumbHeight)
            .glassEffect(pressing ? .clear : .identity, in: Capsule())
            .scaleEffect(x: grow * (1 + stretch), y: grow * (1 - stretch * 0.5))
            .offset(x: 2 + x)
        }
        .frame(width: width, height: height)
        .contentShape(Capsule())
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { v in
                    if !pressing { withAnimation(.spring(response: 0.25, dampingFraction: 0.7)) { pressing = true } }
                    guard abs(v.translation.width) > 3 else { return }
                    let base = isOn ? travel : 0
                    dragX = min(max(base + v.translation.width, 0), travel)
                    withAnimation(.spring(response: 0.18, dampingFraction: 0.5)) {
                        stretch = min(abs(v.velocity.width) / 2500, 0.25)
                    }
                }
                .onEnded { v in
                    let moved = abs(v.translation.width) > 3
                    withAnimation(.spring(response: 0.35, dampingFraction: 0.68)) {
                        if moved { isOn = (dragX ?? 0) > travel / 2 } else { isOn.toggle() }
                        dragX = nil
                        pressing = false
                        stretch = 0
                    }
                }
        )
        .sensoryFeedback(.selection, trigger: isOn)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityValue(isOn ? "オン" : "オフ")
        .accessibilityAddTraits(.isToggle)
        .accessibilityAction { isOn.toggle() }
    }
}

// MARK: スライダー

/// つまみを押すとガラスのレンズになり、動かす速さで横に伸びる
public struct GlassSlider: View {
    @Binding var value: Double
    let label: String
    @State private var pressing = false
    @State private var stretch: CGFloat = 0
    @State private var startValue: Double = 0

    private let thumbWidth: CGFloat = 38, thumbHeight: CGFloat = 24

    public init(value: Binding<Double>, label: String) {
        _value = value
        self.label = label
    }

    public var body: some View {
        GeometryReader { proxy in
            let usable = max(proxy.size.width - thumbWidth, 1)
            let x = usable * CGFloat(value)
            let grow: CGFloat = pressing ? 1.4 : 1
            ZStack(alignment: .leading) {
                Capsule().fill(Color(uiColor: .systemGray5)).frame(height: 6)
                Capsule().fill(Color(uiColor: .systemBlue)).frame(width: x + thumbWidth / 2, height: 6)
                ZStack {
                    Capsule().fill(.white).opacity(pressing ? 0 : 1)
                        .shadow(color: .black.opacity(0.18), radius: 3, y: 1)
                }
                .frame(width: thumbWidth, height: thumbHeight)
                .glassEffect(pressing ? .clear : .identity, in: Capsule())
                .scaleEffect(x: grow * (1 + stretch), y: grow * (1 - stretch * 0.5))
                .offset(x: x)
            }
            .frame(height: proxy.size.height)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        if !pressing {
                            startValue = value
                            withAnimation(.spring(response: 0.25, dampingFraction: 0.7)) { pressing = true }
                        }
                        value = min(max(startValue + Double(v.translation.width / usable), 0), 1)
                        withAnimation(.spring(response: 0.18, dampingFraction: 0.5)) {
                            stretch = min(abs(v.velocity.width) / 2500, 0.3)
                        }
                    }
                    .onEnded { _ in
                        withAnimation(.spring(response: 0.35, dampingFraction: 0.6)) {
                            pressing = false
                            stretch = 0
                        }
                    }
            )
        }
        .frame(height: 34)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityValue("\(Int(value * 100))%")
        .accessibilityAdjustableAction { direction in
            switch direction {
            case .increment: value = min(value + 0.1, 1)
            case .decrement: value = max(value - 0.1, 0)
            @unknown default: break
            }
        }
    }
}

// MARK: 選ぶ印がレンズになるもの（切り替え・タブバー）

/// 項目を等しく並べ、選んでいる印をガラスのレンズで描く。指でなぞると印が指について伸び、離すと近い項目へ吸い付く
struct GlassLensSelector<Item: View>: View {
    let count: Int
    @Binding var selection: Int
    let height: CGFloat
    let inset: CGFloat
    let item: (Int, Bool) -> Item

    @State private var dragX: CGFloat?
    @State private var pressing = false
    @State private var stretch: CGFloat = 0

    var body: some View {
        GeometryReader { proxy in
            let slot = (proxy.size.width - inset * 2) / CGFloat(max(count, 1))
            let restX = inset + slot * CGFloat(selection)
            let x = dragX.map { min(max($0 - slot / 2, inset), proxy.size.width - inset - slot) } ?? restX
            // いま印の下にある項目（なぞっているあいだは、そちらの字を濃くする）
            let under = min(max(Int(((x + slot / 2) - inset) / slot), 0), count - 1)
            let grow: CGFloat = pressing ? 1.12 : 1
            ZStack(alignment: .leading) {
                // 印：止まっているときはうすい面、押すとガラスのレンズになる
                Capsule()
                    .fill(Color.primary.opacity(pressing ? 0 : 0.09))
                    .frame(width: slot, height: proxy.size.height - inset * 2)
                    .glassEffect(pressing ? .clear : .identity, in: Capsule())
                    .scaleEffect(x: grow * (1 + stretch), y: grow * (1 - stretch * 0.4))
                    .offset(x: x)
                HStack(spacing: 0) {
                    ForEach(0..<count, id: \.self) { i in
                        item(i, i == under)
                            .frame(width: slot, height: proxy.size.height - inset * 2)
                    }
                }
                .padding(.horizontal, inset)
                .allowsHitTesting(false)
            }
            .frame(height: proxy.size.height)
            .contentShape(Capsule())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        if !pressing { withAnimation(.spring(response: 0.25, dampingFraction: 0.7)) { pressing = true } }
                        // 押した所が印の上ならなぞって動かす。ほかの所は、離したときにそこへ移る
                        let startedOnLens = abs(v.startLocation.x - (restX + slot / 2)) < slot / 2
                        if startedOnLens || abs(v.translation.width) > 8 {
                            let newX = v.location.x
                            if dragX == nil { UISelectionFeedbackGenerator().prepare() }
                            withAnimation(.spring(response: 0.22, dampingFraction: 0.75)) {
                                dragX = newX
                                stretch = min(abs(v.velocity.width) / 3000, 0.22)
                            }
                        }
                    }
                    .onEnded { v in
                        let target = min(max(Int((v.location.x - inset) / slot), 0), count - 1)
                        if target != selection { UISelectionFeedbackGenerator().selectionChanged() }
                        withAnimation(.spring(response: 0.38, dampingFraction: 0.68)) {
                            selection = target
                            dragX = nil
                            pressing = false
                            stretch = 0
                        }
                    }
            )
        }
        .frame(height: height)
    }
}

public struct GlassSegmented: View {
    let options: [String]
    @Binding var selection: Int

    public init(_ options: [String], selection: Binding<Int>) {
        self.options = options
        _selection = selection
    }

    public var body: some View {
        GlassLensSelector(count: options.count, selection: $selection, height: 40, inset: 3) { i, on in
            Text(options[i])
                .font(.system(size: 15, weight: on ? .semibold : .regular))
                .foregroundStyle(Color(uiColor: .label))
        }
        .glassEffect(.regular, in: Capsule())
        .accessibilityRepresentation {
            Picker("", selection: $selection) {
                ForEach(options.indices, id: \.self) { Text(options[$0]).tag($0) }
            }
            .pickerStyle(.segmented)
        }
    }
}

public struct GlassTabItem {
    public var icon: MawaruIcon
    public var title: String
    public init(_ icon: MawaruIcon, _ title: String) {
        self.icon = icon
        self.title = title
    }
}

/// 浮いたガラスのタブバー。選んでいる印をなぞって動かせる
public struct GlassTabBar: View {
    let items: [GlassTabItem]
    @Binding var selection: Int

    public init(_ items: [GlassTabItem], selection: Binding<Int>) {
        self.items = items
        _selection = selection
    }

    public var body: some View {
        GlassLensSelector(count: items.count, selection: $selection, height: 62, inset: 4) { i, on in
            VStack(spacing: 2) {
                MawaruIconView(items[i].icon, size: 24)
                Text(items[i].title).font(.system(size: 10, weight: .semibold))
            }
            .foregroundStyle(on ? Color(uiColor: .systemBlue) : Color(uiColor: .label))
        }
        .glassEffect(.regular, in: Capsule())
        .accessibilityElement(children: .contain)
        .accessibilityRepresentation {
            HStack {
                ForEach(items.indices, id: \.self) { i in
                    Button(items[i].title) { selection = i }
                        .accessibilityAddTraits(i == selection ? [.isSelected] : [])
                }
            }
        }
    }
}
