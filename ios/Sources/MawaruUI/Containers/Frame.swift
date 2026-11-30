import SwiftUI

/*
 * 面の2層構造（spec 2）：薄いグレーの地（frame）の上にステータスバーと上部バー、
 * 中身は上の角が丸い（24）パネル（panel）に載せる。
 *
 * 段階1：上部バー（左のボタン・小さいタイトル・右のボタン）とパネルまで。
 * 大きいタイトルがスクロールで左上の小さいタイトルに縮む動きは段階2で入れる（それまでは中身の先頭に大きいタイトルを置く）。
 */
public struct MawaruFrame<Leading: View, Trailing: View, Content: View>: View {
    let title: String?
    let largeTitle: Bool
    let leading: Leading
    let trailing: Trailing
    let content: Content

    /// largeTitle：true ならタブのトップ（大きいタイトル）、false ならバーに小さいタイトル（ページ・入力画面）
    public init(
        title: String? = nil,
        largeTitle: Bool = true,
        @ViewBuilder leading: () -> Leading = { EmptyView() },
        @ViewBuilder trailing: () -> Trailing = { EmptyView() },
        @ViewBuilder content: () -> Content
    ) {
        self.title = title; self.largeTitle = largeTitle
        self.leading = leading(); self.trailing = trailing(); self.content = content()
    }

    public var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                HStack(spacing: 0) { leading }
                    .padding(.leading, MawaruTokens.Space.l)
                if let title, !largeTitle {
                    Text(title)
                        .mawaruFont(.barTitle)
                        .lineLimit(1)
                        .padding(.leading, MawaruTokens.Space.l)
                        .accessibilityAddTraits(.isHeader)
                }
                Spacer(minLength: MawaruTokens.Space.s)
                HStack(spacing: MawaruTokens.Space.xs) { trailing }
                    .padding(.trailing, MawaruTokens.Space.l)
            }
            .frame(height: MawaruTokens.Layout.barHeight)

            ZStack(alignment: .top) {
                UnevenRoundedRectangle(topLeadingRadius: MawaruTokens.Radius.panel, topTrailingRadius: MawaruTokens.Radius.panel, style: .continuous)
                    .fill(Mw.panel)
                    .ignoresSafeArea(edges: .bottom)
                content
                    .clipShape(UnevenRoundedRectangle(topLeadingRadius: MawaruTokens.Radius.panel, topTrailingRadius: MawaruTokens.Radius.panel, style: .continuous))
            }
        }
        .background(Mw.frame.ignoresSafeArea())
    }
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

/// タブのトップの大きいタイトル（28/36・700、高さ 88 の段。左端は一覧の行の文字にそろえて 32）。段階2で上部バーの小さいタイトルと連動させる
public struct LargeTitle: View {
    let text: String
    public init(_ text: String) { self.text = text }
    public var body: some View {
        Text(text)
            .mawaruFont(MawaruTextStyle(size: 28, line: 36, weight: 700))
            .frame(maxWidth: .infinity, minHeight: MawaruTokens.Layout.largeTitleHeight, alignment: .bottomLeading)
            .padding(.leading, MawaruTokens.Space.xxl)
            .padding(.bottom, MawaruTokens.Space.s)
            .accessibilityAddTraits(.isHeader)
    }
}
