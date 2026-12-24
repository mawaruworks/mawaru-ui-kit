import SwiftUI
import UIKit

/*
 * 自作ガラスの部品。どれも同じ素材（glassEffect ＋ GlassPull の伸び縮みと光）でできている。
 *
 * 自作するのは「標準にない形の浮いた部品」だけ（Kinari 2026-12-24）。
 * ボタン・タブバー・スイッチ・スライダー・切り替え・ナビゲーションバー・シートなどは iOS 26 標準を使う
 * （標準もガラスで、押したときの動き・読み上げ・文字の大きさの設定が最初から正しく動くため）。
 *
 * - .glassPullable(shape)：どんな view にも付けられる。触ると光り、引っ張ると指の方へ寄って伸び縮みし、離すとばねで戻る
 * - GlassCard：ガラスのカード
 * - GlassToolbar：アイコンを並べた帯（メモの書式バーなど）
 * - GlassComposer：入力欄まわり（＋・入力欄・送る）
 * - .glassDrawer：横から出るガラスの引き出し。引っ張ると伸び、左へ払うと閉じる
 * 長押しのメニューと絵文字の帯は GlassMenu.swift。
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
            // 中のボタンや入力欄も使えるよう、ほかの指の動きと同時に受ける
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

// MARK: カード

/// ガラスのカード。触ると光り、引っ張ると伸びる。onTap があれば押せる
public struct GlassCard<Content: View>: View {
    let cornerRadius: CGFloat
    let onTap: (() -> Void)?
    let content: Content

    public init(cornerRadius: CGFloat = 28, onTap: (() -> Void)? = nil, @ViewBuilder content: () -> Content) {
        self.cornerRadius = cornerRadius
        self.onTap = onTap
        self.content = content()
    }

    public var body: some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        content
            .padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .glassEffect(.regular, in: shape)
            .glassPullable(shape, pressScale: onTap == nil ? 1 : 0.98, onTap: onTap)
    }
}

// MARK: アイコンの帯（書式バー）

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

/// アイコンを並べたガラスの帯。帯ごと引っ張れ、アイコンは押せる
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
                        .foregroundStyle(item.isOn ? Color.accentColor : Color(uiColor: .label))
                        .frame(width: 44, height: 44)
                        .background(item.isOn ? Color.accentColor.opacity(0.14) : .clear, in: Circle())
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

// MARK: 入力欄まわり

/// ＋（添付）・入力欄・送る。入力欄のガラスは引っ張れる。＋と送るは標準のガラスのボタン
public struct GlassComposer: View {
    @Binding var text: String
    let placeholder: String
    let onAttach: () -> Void
    let onSend: () -> Void
    @FocusState private var focused: Bool

    public init(text: Binding<String>, placeholder: String, onAttach: @escaping () -> Void, onSend: @escaping () -> Void) {
        _text = text
        self.placeholder = placeholder
        self.onAttach = onAttach
        self.onSend = onSend
    }

    private var canSend: Bool { !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    public var body: some View {
        let field = RoundedRectangle(cornerRadius: 22, style: .continuous)
        HStack(alignment: .bottom, spacing: 8) {
            Button(action: onAttach) {
                MawaruIconView(.add, size: 22).frame(width: 30, height: 30)
            }
            .buttonStyle(.glass)
            .buttonBorderShape(.circle)
            .accessibilityLabel("添付")

            HStack(alignment: .bottom, spacing: 4) {
                TextField(placeholder, text: $text, axis: .vertical)
                    .lineLimit(1...5)
                    .focused($focused)
                    .padding(.vertical, 11)
                    .padding(.leading, 16)
                if canSend {
                    Button {
                        onSend()
                    } label: {
                        MawaruIconView(.arrowForward, size: 20)
                            .rotationEffect(.degrees(-90))
                            .frame(width: 26, height: 26)
                    }
                    .buttonStyle(.glassProminent)
                    .buttonBorderShape(.circle)
                    .padding(4)
                    .transition(.scale.combined(with: .opacity))
                    .accessibilityLabel("送る")
                }
            }
            .frame(minHeight: 44)
            .padding(.trailing, canSend ? 0 : 12)
            .glassEffect(.regular, in: field)
            .glassPullable(field, anchor: .bottom)
            .animation(.spring(response: 0.3, dampingFraction: 0.8), value: canSend)
        }
    }
}

// MARK: 引き出し（ドロワー）

struct GlassDrawerModifier<Panel: View>: ViewModifier {
    @Binding var isPresented: Bool
    let width: CGFloat
    let panel: Panel

    @State private var drag: CGFloat = 0
    @State private var motion = GlassPullMotion()
    @State private var frame: CGRect = .zero
    @State private var touching = false

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: 34, style: .continuous)
        // 右へ引くとゴムのように伸びる（左端を基準）。左へは指について動く
        let pullRight = max(drag, 0)
        let stretch = 1 + GlassPullMath.soften(pullRight, 160) / width * 0.12
        let follow = min(drag, 0)
        content
            .overlay {
                ZStack(alignment: .leading) {
                    Color.black.opacity(isPresented ? 0.22 * (1 + follow / width) : 0)
                        .ignoresSafeArea()
                        .contentShape(Rectangle())
                        .onTapGesture { close() }
                        .allowsHitTesting(isPresented)

                    panel
                        .frame(width: width)
                        .frame(maxHeight: .infinity, alignment: .top)
                        .overlay { GlassPullGlow(motion: motion).clipShape(shape).allowsHitTesting(false) }
                        .glassEffect(.regular, in: shape)
                        .scaleEffect(x: stretch, y: 1 / sqrt(stretch), anchor: .leading)
                        .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { frame = $0 }
                        .padding(8)
                        .offset(x: isPresented ? follow : -(width + 24))
                        .simultaneousGesture(
                            DragGesture(minimumDistance: 6, coordinateSpace: .global)
                                .onChanged { v in
                                    if !touching {
                                        touching = true
                                        motion.touchBegan(at: v.startLocation, in: frame)
                                    }
                                    motion.touchMoved(to: v.location)
                                    drag = v.translation.width
                                }
                                .onEnded { v in
                                    touching = false
                                    motion.touchEnded()
                                    if v.translation.width < -width / 3 || v.velocity.width < -600 {
                                        close()
                                    } else {
                                        withAnimation(.spring(response: 0.45, dampingFraction: 0.6)) { drag = 0 }
                                    }
                                }
                        )
                        .accessibilityAddTraits(.isModal)
                        .accessibilityAction(.escape) { close() }
                }
                .animation(.spring(response: 0.42, dampingFraction: 0.82), value: isPresented)
            }
    }

    private func close() {
        withAnimation(.spring(response: 0.42, dampingFraction: 0.82)) {
            isPresented = false
            drag = 0
        }
    }
}

public extension View {
    /// 左から出るガラスの引き出し。右へ引くと伸び、左へ払うか外を押すと閉じる
    func glassDrawer<Panel: View>(isPresented: Binding<Bool>, width: CGFloat = 300, @ViewBuilder panel: () -> Panel) -> some View {
        modifier(GlassDrawerModifier(isPresented: isPresented, width: width, panel: panel()))
    }
}
