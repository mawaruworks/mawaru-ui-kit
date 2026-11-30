import SwiftUI

/*
 * 面の2層構造（spec 2）：薄いグレーの地（frame）の上にステータスバーと上部バー、
 * 中身は上の角が丸い（24）パネル（panel）に載せる。
 *
 * 縮む見出し（spec 2。Pixel の設定アプリと同じ見え方）：largeTitle = true なら
 * - いちばん上では、左上のアイコンの段の下に大きいタイトル（高さ 88 の段、28/36・700、左端 32）
 * - 上へスクロールすると段が指に合わせて上へ抜けながら薄くなり、抜けきる手前で左上のアイコンの横に小さいタイトル（18/24・600、左 76）
 * - 途中で離したら、近いほう（出しきり／抜けきり）に吸い付く（iOS の大きいタイトルと同じ）。はじいたときの勢い・端の弾みは iOS 標準
 * ページ（largeTitle = false）は最初から小さいタイトルだけ。
 */
public struct MawaruFrame<Leading: View, Trailing: View, Content: View>: View {
    let title: String?
    let largeTitle: Bool
    let scrolls: Bool
    let leading: Leading
    let trailing: Trailing
    let content: Content

    @State private var collapse: CGFloat = 0
    private let space = "mawaru-frame"

    /// scrolls：true なら中身をスクロールの中に入れる（大きいタイトルもいっしょにスクロールする）。false なら中身が自分でスクロールを持つ
    public init(
        title: String? = nil,
        largeTitle: Bool = true,
        scrolls: Bool = true,
        @ViewBuilder leading: () -> Leading = { EmptyView() },
        @ViewBuilder trailing: () -> Trailing = { EmptyView() },
        @ViewBuilder content: () -> Content
    ) {
        self.title = title; self.largeTitle = largeTitle; self.scrolls = scrolls
        self.leading = leading(); self.trailing = trailing(); self.content = content()
    }

    private var hasLarge: Bool { largeTitle && title != nil && scrolls }
    private var showSmall: Bool { !hasLarge || collapse > 0.8 }

    public var body: some View {
        VStack(spacing: 0) {
            bar
            ZStack(alignment: .top) {
                UnevenRoundedRectangle(topLeadingRadius: MawaruTokens.Radius.panel, topTrailingRadius: MawaruTokens.Radius.panel, style: .continuous)
                    .fill(Mw.panel)
                    .ignoresSafeArea(edges: .bottom)
                Group {
                    if scrolls { scroller } else { content }
                }
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: MawaruTokens.Radius.panel, topTrailingRadius: MawaruTokens.Radius.panel, style: .continuous))
            }
        }
        .background(Mw.frame.ignoresSafeArea())
    }

    private var bar: some View {
        HStack(spacing: 0) {
            HStack(spacing: 0) { leading }
                .padding(.leading, MawaruTokens.Space.l)
            if let title {
                Text(title)
                    .mawaruFont(.barTitle)
                    .lineLimit(1)
                    .padding(.leading, MawaruTokens.Space.l)
                    .opacity(showSmall ? 1 : 0)
                    .offset(y: showSmall ? 0 : 6)
                    .animation(MawaruTokens.Spring.effectsDefault, value: showSmall)
                    .accessibilityAddTraits(.isHeader)
                    .accessibilityHidden(!showSmall)
            }
            Spacer(minLength: MawaruTokens.Space.s)
            HStack(spacing: MawaruTokens.Space.xs) { trailing }
                .padding(.trailing, MawaruTokens.Space.l)
        }
        .frame(height: MawaruTokens.Layout.barHeight)
    }

    private var scroller: some View {
        let h = MawaruTokens.Layout.largeTitleHeight
        return ScrollView {
            VStack(spacing: 0) {
                if hasLarge, let title {
                    LargeTitle(title)
                        .opacity(Double(max(0, 1 - collapse * 1.25)))
                        .background(GeometryReader { g in
                            Color.clear.preference(key: TitleOffsetKey.self, value: g.frame(in: .named(space)).minY)
                        })
                        .accessibilityHidden(showSmall)
                }
                content
            }
        }
        .coordinateSpace(name: space)
        .onPreferenceChange(TitleOffsetKey.self) { y in
            collapse = min(max(-y / h, 0), 1)
        }
        .scrollTargetBehavior(LargeTitleSnap(height: hasLarge ? h : 0))
    }
}

/// 大きいタイトルの段の途中で止まらないようにする（近いほうへ吸い付く）
struct LargeTitleSnap: ScrollTargetBehavior {
    let height: CGFloat
    func updateTarget(_ target: inout ScrollTarget, context: TargetContext) {
        guard height > 0 else { return }
        let y = target.rect.minY
        if y > 0 && y < height { target.rect.origin.y = y < height / 2 ? 0 : height }
    }
}

private struct TitleOffsetKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

/// 上部バーの丸いボタン（44・アイコン 24）。押すと iOS と同じく薄い丸のハイライト
public struct BarIcon: View {
    let icon: MawaruIcon
    let label: String
    let action: () -> Void

    public init(_ icon: MawaruIcon, label: String, action: @escaping () -> Void) {
        self.icon = icon; self.label = label; self.action = action
    }

    public var body: some View {
        Button(action: action) {
            MawaruIconView(icon, size: MawaruTokens.Layout.iconButtonIcon)
                .frame(width: MawaruTokens.Layout.iconButton, height: MawaruTokens.Layout.iconButton)
                .contentShape(Circle())
        }
        .buttonStyle(CirclePressStyle())
        .accessibilityLabel(label)
    }
}

/// 丸いボタンの押した反応：押している間だけ fill の丸が出る
public struct CirclePressStyle: ButtonStyle {
    public init() {}
    public func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .background(Circle().fill(Mw.fill).opacity(configuration.isPressed ? 1 : 0))
            .animation(configuration.isPressed ? nil : MawaruTokens.Spring.effectsDefault, value: configuration.isPressed)
    }
}

/// タブのトップの大きいタイトル（28/36・700、高さ 88 の段。左端は一覧の行の文字にそろえて 32）
public struct LargeTitle: View {
    let text: String
    public init(_ text: String) { self.text = text }
    public var body: some View {
        Text(text)
            .mawaruFont(MawaruTextStyle(size: MawaruTokens.TypeScale.display.size, line: MawaruTokens.TypeScale.display.line, weight: MawaruTokens.TypeScale.display.weight))
            .lineLimit(1)
            .padding(.leading, MawaruTokens.Space.xxl)
            .padding(.trailing, MawaruTokens.Space.l)
            .padding(.bottom, MawaruTokens.Space.s)
            .frame(maxWidth: .infinity, minHeight: MawaruTokens.Layout.largeTitleHeight, maxHeight: MawaruTokens.Layout.largeTitleHeight, alignment: .bottomLeading)
            .accessibilityAddTraits(.isHeader)
    }
}
